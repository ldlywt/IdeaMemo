package com.ldlywt.note.backup

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.util.Log
import com.ldlywt.note.backup.model.DavData
import com.ldlywt.note.db.repo.TagNoteRepo
import com.ldlywt.note.utils.BackUp
import com.ldlywt.note.utils.SharedPreferencesUtils
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/**
 * 双端同步引擎（per-note 基线版）。
 *
 * 判定模型：每条笔记在本地/远端/基线三处各有一个状态
 * （updateTime + 内容哈希 + 删除态，基线存 SyncIdentityStore）。
 * - 只有远端变了的条目 -> 拉取；只有本地变了 -> 推送；
 * - 两边改的是不同条目 -> 自动合并（先拉后推），不弹窗；
 * - 同一条两边都改且结果不同 -> 真冲突，弹窗由用户选：
 *   两份都留（本地版落成冲突副本笔记再应用远端）、用电脑版、用手机版，
 *   三种处理后都再推送一轮收敛，独有笔记互不删除。
 * 远端 per-note 状态来源：S3 合并索引（主+设备分片）的 notes/noteHashes/
 * deleted；WebDAV 同步包同名 manifest 小文件。旧远端无哈希/manifest 时
 * 回退整库时间戳判定（兼容旧版/桌面旧协议，但桌面须升级后才有 per-note）。
 *
 * 删除靠墓碑传播且纳入本地版本：只删不编辑也会触发同步。
 * 示例笔记不推云、不参与判定。手动备份与引擎共用 SyncGate 互斥。
 * 坏条目隔离记录在身份库，成功条目逐条推进基线，下轮自动重试并提示。
 */
enum class SyncProvider(val key: String) {
    WEBDAV("webdav"),
    S3("s3");

    companion object {
        fun fromKey(key: String): SyncProvider? = entries.firstOrNull { it.key == key }
    }
}

enum class SyncDirection { PULL, PUSH, MERGE, CONFLICT }

enum class SyncStage { CHECKING, PULLING, PUSHING, SAVING_COPY, MERGING }

enum class ConflictResolution { KEEP_BOTH, USE_REMOTE, USE_LOCAL }

data class SyncConflictInfo(
    val provider: SyncProvider,
    val remoteVersionAt: Long,
    val remoteNoteCount: Int?,
    val remoteLabel: String,
    val localVersionAt: Long,
    val localNoteCount: Int,
    /** 同条双改的真冲突条数（旧协议回退时为 0 表示整库冲突）。 */
    val conflictNoteCount: Int = 0,
)

sealed interface SyncState {
    data object NotConfigured : SyncState

    /** 已同步/待同步；[pendingChanges] 为本地未推送变更条数（未推送提示）。 */
    data class Idle(
        val provider: SyncProvider,
        val lastSyncAt: Long,
        val pendingChanges: Int = 0,
    ) : SyncState

    data class Syncing(val stage: SyncStage, val progress: Float?) : SyncState

    data class Conflict(val info: SyncConflictInfo) : SyncState

    data class Failed(
        val provider: SyncProvider?,
        val message: String,
        val lastSyncAt: Long,
    ) : SyncState
}

data class SyncHistoryEntry(
    val time: Long,
    val direction: SyncDirection,
    val provider: SyncProvider?,
    val success: Boolean,
    val detail: String,
)

@Singleton
class SyncEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    private val tagNoteRepo: TagNoteRepo,
    private val syncManager: SyncManager,
    private val s3BackupManager: S3BackupManager,
) {
    private val _state = MutableStateFlow<SyncState>(SyncState.NotConfigured)
    val state: StateFlow<SyncState> = _state.asStateFlow()

    private val _history = MutableStateFlow<List<SyncHistoryEntry>>(emptyList())
    val history: StateFlow<List<SyncHistoryEntry>> = _history.asStateFlow()

    /** 与手动备份/恢复共用的全局互斥（SyncGate）。 */
    private val mutex = SyncGate.mutex

    private val identity = SyncIdentityStore(context)
    private val json = Json { ignoreUnknownKeys = true }

    @Volatile
    private var lastAutoCheckAt: Long = 0L

    private data class RemoteVersion(
        val versionAt: Long,
        val noteCount: Int?,
        val label: String,
        val davData: DavData? = null,
        val davFiles: List<DavData> = emptyList(),
        /** per-note 远端状态；null 表示旧协议探不到，回退整库判定。 */
        val states: Map<String, NoteSyncState>? = null,
        val libraryId: String = "",
    )

    private data class LocalSnapshot(
        val states: Map<String, NoteSyncState>,
        val versionAt: Long,
        val noteCount: Int,
    )

    private data class Analysis(
        val localChanged: Set<String>,
        val remoteChanged: Set<String>,
        val conflicts: Set<String>,
        /** true 表示远端状态未知、按整库时间戳回退判定。 */
        val fallback: Boolean,
    )

    // ---- 配置 ----

    suspend fun isConfigured(provider: SyncProvider): Boolean = when (provider) {
        SyncProvider.WEBDAV -> SharedPreferencesUtils.davLoginSuccess.first()
        SyncProvider.S3 -> SharedPreferencesUtils.s3Configured.first()
    }

    /**
     * 当前生效通道：手机电脑同步是薪火权益，未开启恒为 null（引擎层门控）；
     * 已断开同样恒为 null；否则优先用户选的，没选过按已配置推断。
     * 数据同步 tab 的手动备份不经本引擎，不受薪火影响。
     */
    suspend fun configuredProvider(): SyncProvider? {
        if (!SharedPreferencesUtils.proActivated.first()) return null
        if (SharedPreferencesUtils.syncDisconnected.first()) return null
        val selected = SyncProvider.fromKey(SharedPreferencesUtils.syncProvider.first())
        if (selected != null && isConfigured(selected)) return selected
        val webDav = isConfigured(SyncProvider.WEBDAV)
        val s3 = isConfigured(SyncProvider.S3)
        return when {
            webDav && s3 ->
                if (SharedPreferencesUtils.lastBackupService.first().startsWith("webdav")) {
                    SyncProvider.WEBDAV
                } else {
                    SyncProvider.S3
                }
            s3 -> SyncProvider.S3
            webDav -> SyncProvider.WEBDAV
            else -> null
        }
    }

    suspend fun selectProvider(provider: SyncProvider) {
        val current = SyncProvider.fromKey(SharedPreferencesUtils.syncProvider.first())
        SharedPreferencesUtils.updateSyncDisconnected(false)
        if (current != provider) {
            SharedPreferencesUtils.updateSyncProvider(provider.key)
            SharedPreferencesUtils.resetSyncBaseline()
            withContext(Dispatchers.IO) { identity.clearBaselines() }
        }
        refresh()
    }

    suspend fun disconnect() {
        SharedPreferencesUtils.updateSyncDisconnected(true)
        SharedPreferencesUtils.resetSyncBaseline()
        withContext(Dispatchers.IO) { identity.clearBaselines() }
        appendHistory(SyncDirection.PUSH, null, success = true, detail = "disconnected")
        _state.value = SyncState.NotConfigured
    }

    suspend fun isAutoPullEnabled(): Boolean = SharedPreferencesUtils.syncAutoPull.first()

    suspend fun isAutoPushEnabled(): Boolean = SharedPreferencesUtils.syncAutoPush.first()

    suspend fun deviceName(): String =
        SharedPreferencesUtils.syncDeviceName.first().ifBlank {
            Build.MODEL?.takeIf { it.isNotBlank() } ?: "Android"
        }

    suspend fun refresh() {
        loadHistory()
        if (_state.value is SyncState.Syncing || _state.value is SyncState.Conflict) return
        val provider = configuredProvider()
        _state.value = if (provider == null) {
            SyncState.NotConfigured
        } else {
            SyncState.Idle(
                provider,
                SharedPreferencesUtils.syncLastSyncAt.first(),
                pendingChanges = runCatching { pendingChangeCount() }.getOrDefault(0),
            )
        }
    }

    /** 本地相对基线的未推送变更数（含删除/墓碑/隔离待重试），供未推送提示。 */
    private suspend fun pendingChangeCount(): Int = withContext(Dispatchers.IO) {
        val local = localSnapshot()
        val baselines = identity.baselines()
        if (baselines.isEmpty()) {
            if (SharedPreferencesUtils.syncLastSyncAt.first() == 0L) {
                local.states.values.count { !it.deleted }
            } else {
                local.states.size
            }
        } else {
            val changed = (local.states.keys + baselines.keys).count { uuid ->
                val state = local.states[uuid]
                    ?: NoteSyncState(uuid, baselines[uuid]?.updateTime ?: 0L, deleted = true)
                !state.sameAsBaseline(baselines[uuid])
            }
            changed + identity.failures().keys.count { it in local.states } +
                identity.dirtyUuids().count { it in local.states }
        }
    }

    // ---- 配置指纹 / 库 id ----

    private fun hashOf(raw: String): String =
        MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }.take(16)

    /** 云端配置指纹：换账号/桶/服务器/prefix 即变化，基线随之重置。 */
    private suspend fun configFingerprint(provider: SyncProvider): String =
        when (provider) {
            SyncProvider.S3 -> "s3|" + listOf(
                SharedPreferencesUtils.s3Endpoint.first().trim().lowercase(),
                SharedPreferencesUtils.s3Bucket.first().trim(),
                SharedPreferencesUtils.s3Prefix.first().trim().trim('/'),
                hashOf(SharedPreferencesUtils.s3AccessKey.first().trim()),
            ).joinToString("|")
            SyncProvider.WEBDAV -> "webdav|" + listOf(
                SharedPreferencesUtils.davServerUrl.first().orEmpty()
                    .trim().lowercase().trimEnd('/'),
                SharedPreferencesUtils.davUserName.first().orEmpty().trim(),
            ).joinToString("|")
        }

    private suspend fun ensureConfigBaseline(provider: SyncProvider) {
        val fingerprint = configFingerprint(provider)
        val changed = withContext(Dispatchers.IO) {
            identity.checkConfigFingerprint(fingerprint)
        }
        if (changed) {
            SharedPreferencesUtils.resetSyncBaseline()
            appendHistory(
                SyncDirection.CONFLICT, provider, success = true,
                detail = "cloud config changed, baseline reset",
            )
        }
    }

    /**
     * 远端库 id 与已知不一致（云端被另一库替换/换到已有数据的云端）：
     * 重置基线按首次同步 per-note 比对，并采纳远端库 id。
     */
    private suspend fun ensureLibraryBaseline(provider: SyncProvider, remote: RemoteVersion?) {
        val remoteLibrary = remote?.libraryId.orEmpty()
        if (remoteLibrary.isBlank()) return
        withContext(Dispatchers.IO) {
            val known = identity.peekLibraryId()
            when {
                known.isBlank() -> identity.adoptLibraryId(remoteLibrary)
                known != remoteLibrary -> {
                    Log.w(TAG, "remote library changed, baselines reset")
                    identity.clearBaselines()
                    identity.adoptLibraryId(remoteLibrary)
                }
            }
        }
    }

    // ---- 入口 ----

    suspend fun syncNow(allowPush: Boolean = true): Unit = mutex.withLock {
        val provider = configuredProvider()
        if (provider == null) {
            _state.value = SyncState.NotConfigured
            return
        }
        var direction = SyncDirection.PULL
        runCatching {
            ensureConfigBaseline(provider)
            _state.value = SyncState.Syncing(SyncStage.CHECKING, null)
            val remote = probeRemote(provider)
            ensureLibraryBaseline(provider, remote)
            val local = localSnapshot()
            val lastSyncAt = SharedPreferencesUtils.syncLastSyncAt.first()

            if (remote == null) {
                if (allowPush) {
                    direction = SyncDirection.PUSH
                    finishWithPartial(provider, push(provider))
                } else {
                    _state.value = SyncState.Idle(
                        provider, lastSyncAt, pendingChangeCount(),
                    )
                }
                return@runCatching
            }
            val analysis = analyze(provider, local, remote)
            when {
                analysis.conflicts.isNotEmpty() ||
                    (analysis.fallback && fallbackConflict(local, remote)) ->
                    enterConflict(provider, remote, local, analysis.conflicts.size)
                analysis.remoteChanged.isNotEmpty() &&
                    analysis.localChanged.isNotEmpty() -> {
                    // 异条各改：自动合并，不弹窗
                    direction = SyncDirection.MERGE
                    val pullPartial = pull(provider, remote, SyncMergeMode.PULL_ONLY)
                    val pushPartial = if (allowPush) push(provider) else null
                    finishWithPartial(provider, pullPartial ?: pushPartial)
                }
                analysis.remoteChanged.isNotEmpty() -> {
                    val partial = pull(
                        provider, remote, SyncMergeMode.PULL_ONLY,
                        keepLocalScalar = analysis.localChanged.isNotEmpty(),
                    )
                    finishWithPartial(provider, partial)
                }
                analysis.localChanged.isNotEmpty() && allowPush -> {
                    direction = SyncDirection.PUSH
                    finishWithPartial(provider, push(provider))
                }
                else -> {
                    // 无变更：把当前状态确立为基线（首次相同库/升级迁移）
                    establishBaselineIfNeeded(local, remote)
                    _state.value = SyncState.Idle(
                        provider,
                        SharedPreferencesUtils.syncLastSyncAt.first(),
                        pendingChangeCount(),
                    )
                }
            }
        }.onFailure { e ->
            if (e is CancellationException) throw e
            onSyncFailed(provider, direction, e)
        }
    }

    suspend fun autoPullOnLaunch() {
        if (!isAutoPullEnabled() || !autoNetworkAllowed()) return
        if (configuredProvider() == null) {
            refresh()
            return
        }
        lastAutoCheckAt = System.currentTimeMillis()
        syncNow(allowPush = isAutoPushEnabled())
    }

    /**
     * 后台回前台时自动检查（P1-15）：有隔离失败时 5 分钟节流，
     * 正常情况 30 分钟节流，避免频繁切前台反复探云端。
     */
    suspend fun autoPullOnResume() {
        if (!isAutoPullEnabled() || !autoNetworkAllowed()) return
        if (_state.value is SyncState.Syncing || _state.value is SyncState.Conflict) return
        val now = System.currentTimeMillis()
        val hasFailures = withContext(Dispatchers.IO) {
            runCatching { identity.failures().isNotEmpty() }.getOrDefault(false)
        }
        val interval = if (hasFailures || _state.value is SyncState.Failed) {
            5L * 60 * 1000
        } else {
            30L * 60 * 1000
        }
        if (now - lastAutoCheckAt < interval) return
        if (configuredProvider() == null) return
        lastAutoCheckAt = now
        syncNow(allowPush = isAutoPushEnabled())
    }

    /** 手动拉取：同条双改仍弹窗，异条本地修改保留待推不被冲掉。 */
    suspend fun pullNow(): Unit = mutex.withLock {
        val provider = configuredProvider()
        if (provider == null) {
            _state.value = SyncState.NotConfigured
            return
        }
        runCatching {
            ensureConfigBaseline(provider)
            _state.value = SyncState.Syncing(SyncStage.CHECKING, null)
            val remote = probeRemote(provider)
                ?: throw IOException("Cloud is empty, nothing to pull")
            ensureLibraryBaseline(provider, remote)
            val local = localSnapshot()
            val analysis = analyze(provider, local, remote)
            if (analysis.conflicts.isNotEmpty() ||
                (analysis.fallback && fallbackConflict(local, remote))
            ) {
                enterConflict(provider, remote, local, analysis.conflicts.size)
            } else {
                val partial = pull(
                    provider, remote, SyncMergeMode.PULL_ONLY,
                    keepLocalScalar = analysis.localChanged.isNotEmpty(),
                )
                finishWithPartial(provider, partial)
            }
        }.onFailure { e ->
            if (e is CancellationException) throw e
            onSyncFailed(provider, SyncDirection.PULL, e)
        }
    }

    /**
     * 手动推送：远端有未拉取的异条变更时先拉后推自动合并，
     * 不再直接推送推进基线把远端独有笔记吞掉（P1-8）；同条双改弹窗。
     */
    suspend fun pushNow(): Unit = mutex.withLock {
        val provider = configuredProvider()
        if (provider == null) {
            _state.value = SyncState.NotConfigured
            return
        }
        runCatching {
            ensureConfigBaseline(provider)
            _state.value = SyncState.Syncing(SyncStage.CHECKING, null)
            val remote = probeRemote(provider)
            ensureLibraryBaseline(provider, remote)
            val local = localSnapshot()
            if (remote == null) {
                finishWithPartial(provider, push(provider))
                return@runCatching
            }
            val analysis = analyze(provider, local, remote)
            when {
                analysis.conflicts.isNotEmpty() ||
                    (analysis.fallback && fallbackConflict(local, remote)) ->
                    enterConflict(provider, remote, local, analysis.conflicts.size)
                analysis.remoteChanged.isNotEmpty() -> {
                    val pullPartial = pull(provider, remote, SyncMergeMode.PULL_ONLY)
                    val pushPartial = push(provider)
                    finishWithPartial(provider, pullPartial ?: pushPartial)
                }
                else -> finishWithPartial(provider, push(provider))
            }
        }.onFailure { e ->
            if (e is CancellationException) throw e
            onSyncFailed(provider, SyncDirection.PUSH, e)
        }
    }

    /**
     * 退出自动推送：异条各改直接自动合并；同条真冲突不覆盖远端，
     * 本地另存整库副本并置冲突状态，下次启动弹窗处理。
     */
    suspend fun pushOnExit(): Unit = mutex.withLock {
        val provider = configuredProvider() ?: return
        if (!isAutoPushEnabled() || !autoNetworkAllowed()) return
        runCatching {
            ensureConfigBaseline(provider)
            val local = localSnapshot()
            val remote = probeRemote(provider)
            ensureLibraryBaseline(provider, remote)
            if (remote == null) {
                if (local.states.values.any { !it.deleted }) push(provider)
                return@runCatching
            }
            val analysis = analyze(provider, local, remote)
            when {
                analysis.conflicts.isNotEmpty() ||
                    (analysis.fallback && fallbackConflict(local, remote)) -> {
                    val copy = saveLocalConflictCopy()
                    appendHistory(
                        SyncDirection.CONFLICT, provider, success = false,
                        detail = "exit-conflict copy=${copy.name}",
                    )
                    _state.value = SyncState.Conflict(
                        conflictInfo(provider, remote, local, analysis.conflicts.size)
                    )
                }
                analysis.localChanged.isEmpty() &&
                    analysis.remoteChanged.isEmpty() -> Unit
                analysis.remoteChanged.isNotEmpty() -> {
                    pull(provider, remote, SyncMergeMode.PULL_ONLY)
                    push(provider)
                }
                else -> push(provider)
            }
        }.onFailure { e ->
            if (e is CancellationException) throw e
            onSyncFailed(provider, SyncDirection.PUSH, e)
        }
    }

    /** 冲突弹窗确认后执行；三种方案最终都推送一轮收敛，独有笔记保留。 */
    suspend fun resolveConflict(resolution: ConflictResolution): Unit = mutex.withLock {
        val conflict = (_state.value as? SyncState.Conflict)?.info ?: return
        val provider = conflict.provider
        if (!SharedPreferencesUtils.proActivated.first() ||
            configuredProvider() != provider
        ) {
            _state.value = SyncState.NotConfigured
            return
        }
        runCatching {
            ensureConfigBaseline(provider)
            val copy = saveLocalConflictCopy()
            val remote = probeRemote(provider)
                ?: throw IOException("Remote data disappeared")
            ensureLibraryBaseline(provider, remote)
            val local = localSnapshot()
            val analysis = analyze(provider, local, remote)
            _state.value = SyncState.Syncing(SyncStage.MERGING, null)
            val partial = when (resolution) {
                ConflictResolution.KEEP_BOTH -> {
                    // 同条双改：本地版落冲突副本笔记，远端版进原笔记，再推送
                    val pullPartial = pull(
                        provider, remote, SyncMergeMode.KEEP_BOTH,
                        recordHistory = false,
                    )
                    val pushPartial = push(provider, recordHistory = false)
                    pullPartial ?: pushPartial
                }
                ConflictResolution.USE_REMOTE -> {
                    val pullPartial = pull(
                        provider, remote, SyncMergeMode.USE_REMOTE,
                        recordHistory = false,
                    )
                    val pushPartial = push(provider, recordHistory = false)
                    pullPartial ?: pushPartial
                }
                ConflictResolution.USE_LOCAL -> {
                    // 先拉远端独有/异条（同条跳过），再强制推送本地版收敛
                    val pullPartial = pull(
                        provider, remote, SyncMergeMode.USE_LOCAL,
                        recordHistory = false,
                    )
                    val pushPartial = push(
                        provider, recordHistory = false,
                        forceUuids = analysis.conflicts,
                    )
                    pullPartial ?: pushPartial
                }
            }
            appendHistory(
                SyncDirection.MERGE, provider,
                success = partial == null,
                detail = "${resolution.name.lowercase()} copy=${copy.name}" +
                    (partial?.let { " partial=$it" } ?: ""),
            )
            finishWithPartial(provider, partial)
        }.onFailure { e ->
            if (e is CancellationException) throw e
            onSyncFailed(provider, SyncDirection.MERGE, e)
        }
    }

    suspend fun dismissConflict() {
        val conflict = (_state.value as? SyncState.Conflict)?.info ?: return
        _state.value = SyncState.Failed(
            provider = conflict.provider,
            message = "conflict-pending",
            lastSyncAt = SharedPreferencesUtils.syncLastSyncAt.first(),
        )
    }

    // ---- 分析 ----

    private suspend fun analyze(
        provider: SyncProvider,
        local: LocalSnapshot,
        remote: RemoteVersion,
    ): Analysis = withContext(Dispatchers.IO) {
        val remoteStates = remote.states
        if (remoteStates == null) {
            // 旧协议回退：整库时间戳判定（冲突在 fallbackConflict 里算）
            val lastRemote = SharedPreferencesUtils.syncLastRemoteVersion.first()
            val lastLocal = SharedPreferencesUtils.syncLastLocalVersion.first()
            val lastSyncAt = SharedPreferencesUtils.syncLastSyncAt.first()
            val remoteChanged = if (lastSyncAt == 0L) {
                remoteStatesFallbackRemoteChanged(remote, local)
            } else {
                remote.versionAt > lastRemote
            }
            val localChanged = lastSyncAt == 0L && local.noteCount > 0 ||
                local.versionAt > lastLocal ||
                identity.failures().isNotEmpty() ||
                identity.dirtyUuids().isNotEmpty()
            return@withContext Analysis(
                localChanged = if (localChanged) setOf(FALLBACK_KEY) else emptySet(),
                remoteChanged = if (remoteChanged) setOf(FALLBACK_KEY) else emptySet(),
                conflicts = emptySet(),
                fallback = true,
            )
        }
        val baselines = identity.baselines()
        val failures = identity.failures().keys
        // 脏标记（P1-7）：置顶等不改 updateTime 的变更强制算本地变更，
        // 旧基线无哈希时哈希比对发现不了也不能漏
        val dirty = identity.dirtyUuids()
        val uuids = local.states.keys + remoteStates.keys + baselines.keys + dirty
        val localChanged = mutableSetOf<String>()
        val remoteChanged = mutableSetOf<String>()
        val conflicts = mutableSetOf<String>()
        uuids.forEach { uuid ->
            val baseline = baselines[uuid]
            val localState = local.states[uuid]
                ?: NoteSyncState(uuid, baseline?.updateTime ?: 0L, deleted = true)
            val remoteState = remoteStates[uuid]
                ?: NoteSyncState(uuid, baseline?.updateTime ?: 0L, deleted = true)
            val localDiff = baseline == null && uuid in local.states ||
                baseline != null && !localState.sameAsBaseline(baseline) ||
                uuid in dirty && uuid in local.states
            val remoteDiff = baseline == null && uuid in remoteStates ||
                baseline != null && !remoteState.sameAsBaseline(baseline)
            // 无基线时两边都有且内容一致 = 共同状态，不算变更
            val identicalNoBaseline = baseline == null &&
                uuid in local.states && uuid in remoteStates &&
                localState.sameContentAs(remoteState)
            if (localDiff && !identicalNoBaseline) localChanged.add(uuid)
            if (remoteDiff && !identicalNoBaseline) remoteChanged.add(uuid)
            if (localDiff && remoteDiff && !identicalNoBaseline &&
                !localState.sameContentAs(remoteState)
            ) {
                conflicts.add(uuid)
            }
            // 隔离失败条目强制重试对应方向
            if (uuid in failures) {
                if (uuid in local.states) localChanged.add(uuid)
                if (uuid in remoteStates) remoteChanged.add(uuid)
                conflicts.remove(uuid)
            }
        }
        Analysis(localChanged, remoteChanged, conflicts, fallback = false)
    }

    private fun remoteStatesFallbackRemoteChanged(
        remote: RemoteVersion,
        local: LocalSnapshot,
    ): Boolean = (remote.noteCount ?: 0) > 0 || remote.versionAt > 0L

    /** 整库回退冲突：首次两边都有数据，或两边版本都越过基线。 */
    private suspend fun fallbackConflict(
        local: LocalSnapshot,
        remote: RemoteVersion,
    ): Boolean {
        val lastSyncAt = SharedPreferencesUtils.syncLastSyncAt.first()
        if (lastSyncAt == 0L) {
            // 本机只有示例/空库时不冲突，直接拉（示例已排除在 noteCount 外）
            return local.noteCount > 0 && (remote.noteCount ?: 1) > 0
        }
        val lastRemote = SharedPreferencesUtils.syncLastRemoteVersion.first()
        val lastLocal = SharedPreferencesUtils.syncLastLocalVersion.first()
        return remote.versionAt > lastRemote && local.versionAt > lastLocal
    }

    private suspend fun establishBaselineIfNeeded(
        local: LocalSnapshot,
        remote: RemoteVersion,
    ) {
        val remoteStates = remote.states ?: return
        withContext(Dispatchers.IO) {
            val baselines = identity.baselines()
            val updates = mutableMapOf<String, SyncIdentityStore.NoteBaseline>()
            (local.states.keys intersect remoteStates.keys).forEach { uuid ->
                val state = local.states.getValue(uuid)
                if (state.sameContentAs(remoteStates[uuid]) &&
                    !state.sameAsBaseline(baselines[uuid])
                ) {
                    updates[uuid] = state.toBaseline()
                }
            }
            if (updates.isNotEmpty()) identity.mergeBaselines(updates)
        }
        SharedPreferencesUtils.recordSyncBaseline(
            remoteVersion = remote.versionAt,
            localVersion = local.versionAt,
        )
    }

    private suspend fun finishWithPartial(provider: SyncProvider, partial: String?) {
        if (partial == null) {
            _state.value = SyncState.Idle(
                provider,
                SharedPreferencesUtils.syncLastSyncAt.first(),
                pendingChangeCount(),
            )
        } else {
            _state.value = SyncState.Failed(
                provider = provider,
                message = partial,
                lastSyncAt = SharedPreferencesUtils.syncLastSyncAt.first(),
            )
        }
    }

    // ---- 拉取 / 推送 ----

    /**
     * 拉取并推进基线，返回隔离失败说明（null 表示完全成功）。
     * 成功条目逐条推进 per-note 基线；坏条目隔离，下轮重试。
     */
    private suspend fun pull(
        provider: SyncProvider,
        remote: RemoteVersion,
        mode: SyncMergeMode,
        recordHistory: Boolean = true,
        keepLocalScalar: Boolean = false,
    ): String? {
        val snapshotLocalVersion = localSnapshot().versionAt
        _state.value = SyncState.Syncing(SyncStage.PULLING, 0f)
        var partial: String? = null
        val detail = when (provider) {
            SyncProvider.S3 -> {
                val result = s3BackupManager.restoreIncremental(
                    onProgress = { p ->
                        _state.value = SyncState.Syncing(SyncStage.PULLING, p)
                    },
                    mode = mode,
                    lockedByEngine = true,
                )
                result.fold(
                    onSuccess = { imported -> "notes=$imported" },
                    onFailure = { e ->
                        if (isIsolatedFailure(e)) {
                            partial = e.message
                            "partial: ${e.message}"
                        } else {
                            throw e
                        }
                    },
                )
            }
            SyncProvider.WEBDAV -> pullWebDav(remote, mode) { message ->
                partial = message
            }
        }
        val baselineLocal = if (keepLocalScalar) {
            SharedPreferencesUtils.syncLastLocalVersion.first()
        } else {
            maxOf(
                snapshotLocalVersion,
                minOf(localSnapshot().versionAt, remote.versionAt),
            )
        }
        SharedPreferencesUtils.recordSyncBaseline(
            remoteVersion = remote.versionAt,
            localVersion = baselineLocal,
        )
        SharedPreferencesUtils.recordLastBackup(backupServiceKey(provider))
        if (remote.libraryId.isNotBlank()) {
            withContext(Dispatchers.IO) { identity.adoptLibraryId(remote.libraryId) }
        }
        if (recordHistory) {
            appendHistory(
                SyncDirection.PULL, provider,
                success = partial == null, detail = detail,
            )
        }
        Log.i(TAG, "pull done provider=$provider $detail")
        return partial
    }

    private suspend fun pullWebDav(
        remote: RemoteVersion,
        mode: SyncMergeMode,
        onPartial: (String) -> Unit,
    ): String {
        val latest = remote.davData
            ?: throw IOException("Remote backup file not found")
        val lastRemote = SharedPreferencesUtils.syncLastRemoteVersion.first()
        val quarantined = withContext(Dispatchers.IO) { identity.quarantinedZips() }
        // 基线之后的同步包全部导入（分批处理，不再 takeLast 截断跳过旧包）；
        // 最新包始终导入（整库快照，时钟偏斜时也不漏当前状态）。
        val syncZips = remote.davFiles.filter { file ->
            file.name?.startsWith("IdeaMemoSync-") == true &&
                file.name !in quarantined &&
                (zipVersion(file) > lastRemote || file.name == latest.name)
        }.sortedBy { zipVersion(it) }
        val dir = File(context.cacheDir, "sync").apply { mkdirs() }
        var importedNotes = 0
        val zipFailures = mutableListOf<String>()
        // 分批拉完积压包：每批 20 个，批间上报进度，全部处理不跳过
        syncZips.chunked(MAX_PULL_ZIPS_PER_BATCH).forEach { batch ->
            batch.forEach { zip ->
                runCatching {
                    val localPath = syncManager.downloadFileByPath(
                        "IdeaMemo/${zip.name}", dir.absolutePath, quiet = true,
                    ) ?: throw IOException("Download failed: ${zip.name}")
                    val file = File(localPath)
                    try {
                        val result = file.inputStream().use { input ->
                            BackUp.importFromHtmlZip(
                                context, input, tagNoteRepo,
                                onProgress = { p ->
                                    _state.value =
                                        SyncState.Syncing(SyncStage.PULLING, p)
                                },
                                dedupeExisting = true,
                                mode = mode,
                            )
                        }
                        result.fold(
                            onSuccess = { importedNotes += it },
                            onFailure = { e ->
                                if (isIsolatedFailure(e)) {
                                    zipFailures.add("${zip.name}: ${e.message}")
                                } else {
                                    throw e
                                }
                            },
                        )
                    } finally {
                        file.delete()
                    }
                }.onFailure { e ->
                    if (e is CancellationException) throw e
                    // 损坏包隔离：记录后跳过，不堵死后续包与整轮同步
                    Log.e(TAG, "webdav zip quarantined: ${zip.name}", e)
                    withContext(Dispatchers.IO) {
                        identity.quarantineZip(zip.name.orEmpty())
                        identity.recordFailures(
                            mapOf("zip:${zip.name}" to (e.message ?: "corrupt zip"))
                        )
                    }
                    zipFailures.add("${zip.name}: ${e.message}")
                }
            }
        }
        if (zipFailures.isNotEmpty()) {
            onPartial(
                "Some items were isolated and will retry next sync: " +
                    zipFailures.take(3).joinToString("; ")
            )
        }
        return "files=${syncZips.size} latest=${latest.name} notes=$importedNotes"
    }

    private fun isIsolatedFailure(e: Throwable): Boolean =
        e.message?.contains("isolated") == true ||
            e.message?.contains("import failed") == true

    private suspend fun push(
        provider: SyncProvider,
        recordHistory: Boolean = true,
        forceUuids: Set<String> = emptySet(),
    ): String? {
        val snapshot = localSnapshot()
        _state.value = SyncState.Syncing(SyncStage.PUSHING, 0f)
        var partial: String? = null
        val detail = when (provider) {
            SyncProvider.S3 -> {
                val result = s3BackupManager.syncIncremental(
                    onProgress = { p ->
                        _state.value = SyncState.Syncing(SyncStage.PUSHING, p)
                    },
                    forceUuids = forceUuids,
                    lockedByEngine = true,
                )
                result.fold(
                    onSuccess = { synced ->
                        "notes=${synced.noteCount} attachments=${synced.attachmentCount}"
                    },
                    onFailure = { e ->
                        if (isIsolatedFailure(e)) {
                            partial = e.message
                            "partial: ${e.message}"
                        } else {
                            throw e
                        }
                    },
                )
            }
            SyncProvider.WEBDAV -> pushWebDav(snapshot) { message ->
                partial = message
            }
        }
        val pushFinishedAt = System.currentTimeMillis()
        val remoteAfter = runCatching { probeRemote(provider) }.getOrNull()
        SharedPreferencesUtils.recordSyncBaseline(
            remoteVersion = minOf(remoteAfter?.versionAt ?: pushFinishedAt, pushFinishedAt),
            localVersion = snapshot.versionAt,
        )
        SharedPreferencesUtils.recordLastBackup(backupServiceKey(provider))
        if (recordHistory) {
            appendHistory(
                SyncDirection.PUSH, provider,
                success = partial == null, detail = detail,
            )
        }
        Log.i(TAG, "push done provider=$provider $detail")
        return partial
    }

    private suspend fun pushWebDav(
        snapshot: LocalSnapshot,
        onPartial: (String) -> Unit,
    ): String {
        val notes = withContext(Dispatchers.IO) {
            val sampleIds = BackUp.sampleNoteIds()
            tagNoteRepo.queryAllNoteShowBeanList()
                .filter { it.note.noteId !in sampleIds }
        }
        // 本地附件缺失降级：照常推送正文，缺失条目隔离待重试
        val missingByUuid = withContext(Dispatchers.IO) {
            val mappings = identity.allMappings()
            notes.flatMap { bean ->
                bean.note.attachments
                    .filter { it.path.isNotBlank() && !File(it.path).isFile }
                    .map { mappings[bean.note.noteId] to it.path }
            }.filter { it.first != null }
                .groupBy({ it.first!! }, { it.second })
        }
        if (missingByUuid.isNotEmpty()) {
            withContext(Dispatchers.IO) {
                identity.recordFailures(
                    missingByUuid.mapValues { (_, paths) ->
                        "local attachment missing: ${paths.first()}"
                    }
                )
            }
            onPartial(
                "${missingByUuid.size} note(s) pushed without missing " +
                    "attachments, will retry next sync"
            )
        }
        val deviceShort = withContext(Dispatchers.IO) {
            identity.deviceId().take(8)
        }
        val randomSuffix = (1000..9999).random()
        val baseName = "IdeaMemoSync-${timestampMillis()}-$deviceShort-$randomSuffix"
        val fileName = "$baseName.zip"
        val file = File(context.cacheDir, fileName)
        try {
            file.outputStream().use { output ->
                BackUp.exportHtmlZip(
                    notes, output,
                    onProgress = { p ->
                        _state.value = SyncState.Syncing(SyncStage.PUSHING, p * 0.7f)
                    },
                    failOnMissingAttachments = false,
                )
            }
            _state.value = SyncState.Syncing(SyncStage.PUSHING, 0.8f)
            val result = syncManager.uploadFile(
                fileName, "IdeaMemo", file, overwrite = false,
            )
            if (!result.startsWith("Success")) throw IOException(result)
            // 同名 manifest：per-note 状态供其他设备判定，失败降级为整库判定
            runCatching {
                val manifest = WebDavSyncManifest(
                    libraryId = withContext(Dispatchers.IO) { identity.libraryId() },
                    deviceId = withContext(Dispatchers.IO) { identity.deviceId() },
                    createdAt = System.currentTimeMillis(),
                    notes = snapshot.states.filterValues { !it.deleted }
                        .mapValues { it.value.updateTime },
                    noteHashes = snapshot.states.filterValues { !it.deleted }
                        .mapValues { it.value.hash },
                    deleted = snapshot.states.filterValues { it.deleted }
                        .mapValues { it.value.updateTime },
                    zipName = fileName,
                )
                syncManager.uploadBytes(
                    "$baseName.json", "IdeaMemo",
                    json.encodeToString(WebDavSyncManifest.serializer(), manifest)
                        .toByteArray(Charsets.UTF_8),
                )
            }.onFailure { e ->
                Log.w(TAG, "manifest upload degraded: ${e.message}")
            }
            // per-note 基线推进（缺附件条目除外）
            withContext(Dispatchers.IO) {
                val updates = snapshot.states
                    .filterKeys { it !in missingByUuid }
                    .mapValues { it.value.toBaseline() }
                identity.mergeBaselines(updates)
                identity.clearFailures(updates.keys)
                identity.clearDirty(updates.keys)
                identity.gc()
            }
            cleanupWebDavSyncPackages()
            return "file=$fileName notes=${notes.size}"
        } finally {
            file.delete()
        }
    }

    /** WebDAV 同步包保留清理：只留最新 10 个同步包+清单，手动备份不动。 */
    private suspend fun cleanupWebDavSyncPackages() {
        runCatching {
            val files = syncManager.listAllFileStrict("IdeaMemo/")
            val syncZips = files
                .filter { it.name?.startsWith("IdeaMemoSync-") == true &&
                    it.name.endsWith(".zip") }
                .sortedByDescending { zipVersion(it) }
            syncZips.drop(MAX_KEPT_SYNC_PACKAGES).forEach { zip ->
                runCatching { syncManager.deleteFileByPath("IdeaMemo/${zip.name}") }
                val manifestName = zip.name.removeSuffix(".zip") + ".json"
                runCatching { syncManager.deleteFileByPath("IdeaMemo/$manifestName") }
            }
        }.onFailure { e ->
            Log.w(TAG, "webdav retention cleanup degraded: ${e.message}")
        }
    }

    // ---- 版本探针 ----

    private suspend fun probeRemote(provider: SyncProvider): RemoteVersion? =
        when (provider) {
            SyncProvider.S3 -> s3BackupManager.remoteSyncVersion()?.let { remote ->
                RemoteVersion(
                    versionAt = remote.updatedAt,
                    noteCount = remote.noteCount,
                    label = "",
                    states = remote.states.takeIf {
                        it.isNotEmpty() || remote.noteCount == 0
                    },
                    libraryId = remote.libraryId,
                )
            }
            SyncProvider.WEBDAV -> probeWebDav()
        }

    private suspend fun probeWebDav(): RemoteVersion? {
        val files = syncManager.listAllFileStrict("IdeaMemo/")
        // 只认同步包：手动备份包（IdeaMemoHtml*）不算远端同步数据，
        // 不会被当作新数据拉回，也不再影响基线判定
        val zips = files
            .filter {
                it.name?.startsWith("IdeaMemoSync-") == true &&
                    it.name.endsWith(".zip")
            }
            .sortedBy { zipVersion(it) }
        val latest = zips.lastOrNull() ?: return null
        val manifestName = latest.name.removeSuffix(".zip") + ".json"
        var states: Map<String, NoteSyncState>? = null
        var libraryId = ""
        if (files.any { it.name == manifestName }) {
            val manifest = runCatching {
                val dir = File(context.cacheDir, "sync").apply { mkdirs() }
                val path = syncManager.downloadFileByPath(
                    "IdeaMemo/$manifestName", dir.absolutePath, quiet = true,
                ) ?: throw IOException("manifest download failed")
                val file = File(path)
                try {
                    json.decodeFromString<WebDavSyncManifest>(
                        file.readText(Charsets.UTF_8)
                    )
                } finally {
                    file.delete()
                }
            }.onFailure { e ->
                Log.w(TAG, "manifest unavailable, fallback: ${e.message}")
            }.getOrNull()
            if (manifest != null) {
                if (manifest.version > WebDavSyncManifest.MAX_SUPPORTED_VERSION) {
                    throw IOException(
                        "Cloud sync data was written by a newer IdeaMemo " +
                            "version; please upgrade the app before syncing."
                    )
                }
                libraryId = manifest.libraryId
                val merged = mutableMapOf<String, NoteSyncState>()
                manifest.notes.forEach { (uuid, time) ->
                    merged[uuid] = NoteSyncState(
                        uuid, SyncIdentityStore.clampFuture(time),
                        manifest.noteHashes[uuid].orEmpty(),
                    )
                }
                manifest.deleted.forEach { (uuid, deletedAt) ->
                    val existing = merged[uuid]
                    if (existing == null || deletedAt >= existing.updateTime) {
                        merged[uuid] = NoteSyncState(
                            uuid, SyncIdentityStore.clampFuture(deletedAt),
                            existing?.hash.orEmpty(), deleted = true,
                        )
                    }
                }
                states = merged
            }
        }
        return RemoteVersion(
            versionAt = zipVersion(latest),
            noteCount = states?.values?.count { !it.deleted },
            label = latest.name.orEmpty(),
            davData = latest,
            davFiles = zips,
            states = states,
            libraryId = libraryId,
        )
    }

    /**
     * 同步包版本：优先文件名时间戳（写入者时钟），不用服务器 mtime，
     * 服务器时钟偏斜不再制造假冲突。新名含毫秒，旧名秒级兼容。
     */
    private fun zipVersion(file: DavData): Long {
        val parsed = parseBackupNameTime(file.name)
        return if (parsed > 0L) parsed else file.modified?.time ?: 0L
    }

    private fun parseBackupNameTime(name: String?): Long {
        val digits = name.orEmpty().filter { it.isDigit() }
        val patterns = listOf(
            "yyyyMMddHHmmssSSS", "yyyyMMddHHmmss", "yyyyMMddHHmm", "yyyyMMddHH",
        )
        for (pattern in patterns) {
            if (digits.length < pattern.length) continue
            runCatching {
                return SimpleDateFormat(pattern, Locale.ENGLISH)
                    .parse(digits.take(pattern.length))!!.time
            }
        }
        return 0L
    }

    // ---- 本地快照 ----

    private suspend fun localSnapshot(): LocalSnapshot = withContext(Dispatchers.IO) {
        val sampleIds = BackUp.sampleNoteIds()
        val liveBeans = tagNoteRepo.queryAllNoteShowBeanList()
            .filter { it.note.noteId !in sampleIds }
        val deletedBeans = tagNoteRepo.queryDeletedMemosFlow().first()
            .filter { it.note.noteId !in sampleIds }
        val mappings = identity.allMappings().toMutableMap()
        val newBindings = mutableMapOf<Long, String>()
        (liveBeans + deletedBeans).forEach { bean ->
            if (bean.note.noteId !in mappings) {
                // 升级前旧笔记首次同步派生收敛；新笔记创建时已有随机 UUID
                val uuid = SyncIdentityStore.legacyUuid(
                    bean.note.noteId, bean.note.createTime,
                )
                mappings[bean.note.noteId] = uuid
                newBindings[bean.note.noteId] = uuid
            }
        }
        identity.bindAll(newBindings)
        val states = mutableMapOf<String, NoteSyncState>()
        liveBeans.forEach { bean ->
            val uuid = mappings.getValue(bean.note.noteId)
            states[uuid] = NoteSyncState(
                uuid,
                SyncIdentityStore.clampFuture(bean.note.updateTime),
                BackUp.beanHash(bean, mappings),
            )
        }
        deletedBeans.forEach { bean ->
            val uuid = mappings.getValue(bean.note.noteId)
            val deletedAt = SyncIdentityStore.clampFuture(bean.note.updateTime)
            val existing = states[uuid]
            if (existing == null || deletedAt >= existing.updateTime) {
                states[uuid] = NoteSyncState(
                    uuid, deletedAt,
                    BackUp.beanHash(bean, mappings), deleted = true,
                )
            }
        }
        // 彻底删除只剩墓碑：同样计入本地状态与版本，只删也能触发同步
        identity.tombstones().forEach { (uuid, deletedAt) ->
            if (uuid !in states) {
                states[uuid] = NoteSyncState(
                    uuid, SyncIdentityStore.clampFuture(deletedAt),
                    deleted = true,
                )
            }
        }
        LocalSnapshot(
            states = states,
            versionAt = states.values.maxOfOrNull { it.updateTime } ?: 0L,
            noteCount = liveBeans.size,
        )
    }

    // ---- 网络条件 ----

    private suspend fun autoNetworkAllowed(): Boolean {
        if (!SharedPreferencesUtils.syncWifiOnly.first()) return true
        val manager = context.getSystemService(ConnectivityManager::class.java)
            ?: return false
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }

    // ---- 冲突与副本 ----

    private fun conflictInfo(
        provider: SyncProvider,
        remote: RemoteVersion,
        local: LocalSnapshot,
        conflictCount: Int,
    ) = SyncConflictInfo(
        provider = provider,
        remoteVersionAt = remote.versionAt,
        remoteNoteCount = remote.noteCount,
        remoteLabel = remote.label,
        localVersionAt = local.versionAt,
        localNoteCount = local.noteCount,
        conflictNoteCount = conflictCount,
    )

    private suspend fun enterConflict(
        provider: SyncProvider,
        remote: RemoteVersion,
        local: LocalSnapshot,
        conflictCount: Int,
    ) {
        appendHistory(
            SyncDirection.CONFLICT, provider, success = false,
            detail = "remote=${remote.versionAt} local=${local.versionAt} " +
                "conflicts=$conflictCount",
        )
        _state.value = SyncState.Conflict(
            conflictInfo(provider, remote, local, conflictCount)
        )
    }

    private suspend fun saveLocalConflictCopy(): File {
        _state.value = SyncState.Syncing(SyncStage.SAVING_COPY, null)
        val dir = File(context.filesDir, "sync-conflicts").apply { mkdirs() }
        val file = File(dir, "IdeaMemo-local-${timestamp()}.zip")
        val notes = withContext(Dispatchers.IO) {
            tagNoteRepo.queryAllNoteShowBeanList()
        }
        file.outputStream().use { output -> BackUp.exportHtmlZip(notes, output) }
        // 冲突副本整库 zip 只保留最近 5 份，避免无限增长
        dir.listFiles()
            ?.filter { it.name.startsWith("IdeaMemo-local-") }
            ?.sortedByDescending { it.lastModified() }
            ?.drop(5)
            ?.forEach { it.delete() }
        Log.i(TAG, "local conflict copy saved: ${file.absolutePath}")
        return file
    }

    // ---- 历史与失败 ----

    private suspend fun appendHistory(
        direction: SyncDirection,
        provider: SyncProvider?,
        success: Boolean,
        detail: String,
    ) {
        val withDevice = "$detail device=${deviceName()}"
        val cleanDetail = withDevice.replace('|', ' ').replace('\n', ' ').take(160)
        val entry = listOf(
            System.currentTimeMillis().toString(),
            direction.name,
            provider?.key.orEmpty(),
            if (success) "1" else "0",
            cleanDetail,
        ).joinToString("|")
        SharedPreferencesUtils.appendSyncHistory(entry)
        loadHistory()
    }

    private suspend fun loadHistory() {
        _history.value = SharedPreferencesUtils.syncHistoryRaw.first()
            .lines()
            .filter { it.isNotBlank() }
            .mapNotNull { line ->
                val parts = line.split("|", limit = 5)
                if (parts.size < 4) return@mapNotNull null
                SyncHistoryEntry(
                    time = parts[0].toLongOrNull() ?: return@mapNotNull null,
                    direction = runCatching { SyncDirection.valueOf(parts[1]) }
                        .getOrDefault(SyncDirection.PULL),
                    provider = SyncProvider.fromKey(parts[2]),
                    success = parts[3] == "1",
                    detail = parts.getOrNull(4).orEmpty(),
                )
            }
    }

    private suspend fun onSyncFailed(
        provider: SyncProvider?,
        direction: SyncDirection,
        error: Throwable,
    ) {
        Log.e(TAG, "sync failed provider=$provider direction=$direction", error)
        val message = error.message?.take(200).orEmpty()
            .ifBlank { error.javaClass.simpleName }
        appendHistory(direction, provider, success = false, detail = message)
        _state.value = SyncState.Failed(
            provider = provider,
            message = message,
            lastSyncAt = SharedPreferencesUtils.syncLastSyncAt.first(),
        )
    }

    private suspend fun backupServiceKey(provider: SyncProvider): String =
        if (provider == SyncProvider.WEBDAV &&
            SharedPreferencesUtils.davServerUrl.first().orEmpty()
                .contains("jianguoyun")
        ) {
            "webdav_jianguoyun"
        } else {
            provider.key
        }

    private fun timestamp(): String =
        SimpleDateFormat("yyyyMMddHHmmss", Locale.ENGLISH).format(Date())

    private fun timestampMillis(): String =
        SimpleDateFormat("yyyyMMddHHmmssSSS", Locale.ENGLISH).format(Date())

    private companion object {
        const val TAG = "SyncEngine"
        const val FALLBACK_KEY = "__fallback__"

        /** WebDAV 拉取每批导入的同步包数（分批拉完积压，不截断跳过）。 */
        const val MAX_PULL_ZIPS_PER_BATCH = 20

        /** WebDAV 云端保留的最新同步包数。 */
        const val MAX_KEPT_SYNC_PACKAGES = 10
    }
}
