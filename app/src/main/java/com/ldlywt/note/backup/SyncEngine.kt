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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * 双端同步引擎（阶段 2，手机端；与桌面阶段 1 同协议、同基线语义）。
 *
 * 模型是「整库备份式 + 版本时间戳冲突检测」，不做逐条合并协议：
 * - 远端版本 = S3 索引 `sync/index.json` 的 updatedAt，
 *   或 WebDAV `IdeaMemo/` 目录下最新备份 ZIP 的修改时间；
 * - 本地版本 = 本地笔记最大 updateTime；
 * - 上次同步成功时把两边版本记为基线（SharedPreferencesUtils.recordSyncBaseline）。
 *   之后远端版本变大 = 电脑端有新数据，本地版本变大 = 本机有新修改，
 *   两边同时变大 = 冲突，交给用户选择（默认两份都留）。
 *
 * 实际搬运全部复用现有备份代码，不新造格式：
 * - S3 拉取 = [S3BackupManager.restoreIncremental]（按 noteId+updateTime 合并），
 *   推送 = [S3BackupManager.syncIncremental]（增量上传）；
 * - WebDAV 拉取 = 下载最新 ZIP 后 [BackUp.importFromHtmlZip] 去重导入
 *   （同款笔记跳过、两端都改过的同条笔记两份都留），
 *   推送 = 整库导出 ZIP 上传为 `IdeaMemoSync-yyyyMMddHHmmss.zip`
 *   （秒级时间戳文件名，桌面端探针与手机端现有恢复列表都能直接识别）。
 *
 * 手机端特有：自动拉取（启动解锁后）/ 自动推送（正常退出）分开开关，
 * 可选仅 Wi-Fi 下自动同步（手动同步不受限）；设备名记入同步历史；
 * 断开同步后即使通道仍有配置也不再同步，直到重新选择通道。
 *
 * 删除靠墓碑传播（回收站/彻底删除记墓碑，拉取端移入回收站、不复活）；
 * WebDAV 格式带 UUID/updateTime/收藏/位置/追记关系，旧包以创建时间+正文判重。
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

/** 冲突时并排展示的两边概况：电脑版（远端）与手机版（本地）。 */
data class SyncConflictInfo(
    val provider: SyncProvider,
    /** 远端版本时间戳（电脑端最近一次备份/同步时间）。 */
    val remoteVersionAt: Long,
    /** 远端笔记数；WebDAV 整包格式探不到时为 null。 */
    val remoteNoteCount: Int?,
    /** 远端标识：WebDAV 为备份文件名，S3 为空。 */
    val remoteLabel: String,
    /** 本地版本（最近一次修改时间）。 */
    val localVersionAt: Long,
    val localNoteCount: Int,
)

sealed interface SyncState {
    /** 未配置任何同步通道（或已断开同步）。 */
    data object NotConfigured : SyncState

    /** 已同步（或已配置待同步）；[lastSyncAt] 为 0 表示从未同步。 */
    data class Idle(val provider: SyncProvider, val lastSyncAt: Long) : SyncState

    /** 同步进行中；[progress] 为 null 表示阶段未知总量。 */
    data class Syncing(val stage: SyncStage, val progress: Float?) : SyncState

    /** 两边都改过，等待用户在冲突弹窗里选择。 */
    data class Conflict(val info: SyncConflictInfo) : SyncState

    /** 同步失败，可点击重试。 */
    data class Failed(val provider: SyncProvider?, val message: String, val lastSyncAt: Long) : SyncState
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

    /** 串行化所有同步动作：启动拉取、手动同步、退出推送、冲突处理互斥。 */
    private val mutex = Mutex()

    private data class RemoteVersion(
        val versionAt: Long,
        val noteCount: Int?,
        val label: String,
        val davData: DavData? = null,
        /** WebDAV 全部备份 ZIP（按版本升序），拉取时导入基线之后的同步包。 */
        val davFiles: List<DavData> = emptyList(),
    )

    private data class LocalVersion(val versionAt: Long, val noteCount: Int)

    // ---- 配置 ----

    suspend fun isConfigured(provider: SyncProvider): Boolean = when (provider) {
        SyncProvider.WEBDAV -> SharedPreferencesUtils.davLoginSuccess.first()
        SyncProvider.S3 -> SharedPreferencesUtils.s3Configured.first()
    }

    /**
     * 当前生效通道：手机电脑同步是薪火权益，未开启薪火时恒为 null——
     * 引擎层门控，所有入口（启动自动拉取/退出推送/手动同步/冲突）都先经
     * 这里取通道，未开启直接不跑；数据同步 tab 的 WebDAV/S3 手动备份
     * 走各自的备份代码，不经本引擎，不受影响。已断开同步时同样恒为 null；
     * 否则优先用户在同步设置页选的，没选过时按已配置情况推断
     * （老用户在数据管理页配过哪边就用哪边，两边都配过看上次备份服务）。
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

    /** 在同步设置页选择通道：清除断开标记；换通道时重置基线按首次同步判定。 */
    suspend fun selectProvider(provider: SyncProvider) {
        val current = SyncProvider.fromKey(SharedPreferencesUtils.syncProvider.first())
        SharedPreferencesUtils.updateSyncDisconnected(false)
        if (current != provider) {
            SharedPreferencesUtils.updateSyncProvider(provider.key)
            SharedPreferencesUtils.resetSyncBaseline()
        }
        refresh()
    }

    /**
     * 断开同步：不再自动/手动同步并重置基线，但保留 WebDAV/S3 账号配置
     * （数据管理页的手动备份不受影响），重新选择通道即可恢复同步。
     */
    suspend fun disconnect() {
        SharedPreferencesUtils.updateSyncDisconnected(true)
        SharedPreferencesUtils.resetSyncBaseline()
        appendHistory(SyncDirection.PUSH, null, success = true, detail = "disconnected")
        _state.value = SyncState.NotConfigured
    }

    suspend fun isAutoPullEnabled(): Boolean = SharedPreferencesUtils.syncAutoPull.first()

    suspend fun isAutoPushEnabled(): Boolean = SharedPreferencesUtils.syncAutoPush.first()

    /** 本机设备名：用户自定义优先，否则用机型名。 */
    suspend fun deviceName(): String =
        SharedPreferencesUtils.syncDeviceName.first().ifBlank {
            Build.MODEL?.takeIf { it.isNotBlank() } ?: "Android"
        }

    /** 启动/打开设置页时刷新状态与历史（不触发同步）。 */
    suspend fun refresh() {
        loadHistory()
        if (_state.value is SyncState.Syncing || _state.value is SyncState.Conflict) return
        val provider = configuredProvider()
        _state.value = if (provider == null) {
            SyncState.NotConfigured
        } else {
            SyncState.Idle(provider, SharedPreferencesUtils.syncLastSyncAt.first())
        }
    }

    // ---- 入口 ----

    /**
     * 完整同步一轮：查远端版本 → 按基线决定拉取 / 推送 / 冲突 / 已同步。
     * 手动「立即同步」与启动自动拉取都走这里；[allowPush] 为 false 时
     * （自动推送关闭的启动拉取）本地独有修改只保留待推、不顺带推送。
     * 冲突时只置状态等用户选择，绝不自动覆盖任一边。
     */
    suspend fun syncNow(allowPush: Boolean = true): Unit = mutex.withLock {
        val provider = configuredProvider()
        if (provider == null) {
            _state.value = SyncState.NotConfigured
            return
        }
        var direction = SyncDirection.PULL
        runCatching {
            _state.value = SyncState.Syncing(SyncStage.CHECKING, null)
            val remote = probeRemote(provider)
            val local = localVersion()
            val lastSyncAt = SharedPreferencesUtils.syncLastSyncAt.first()
            val lastRemote = SharedPreferencesUtils.syncLastRemoteVersion.first()
            val lastLocal = SharedPreferencesUtils.syncLastLocalVersion.first()

            when {
                // 云端还没有任何数据：把本机整库推上去作为第一份
                remote == null -> {
                    if (allowPush) {
                        direction = SyncDirection.PUSH
                        push(provider)
                    } else {
                        _state.value = SyncState.Idle(provider, lastSyncAt)
                    }
                }
                // 首次同步且本机基本是空的（只有引导笔记）：直接拉电脑端数据
                lastSyncAt == 0L && local.noteCount <= 1 -> pull(provider, remote)
                // 首次同步但两边都有数据、没有共同基线：按冲突处理，默认两份都留
                lastSyncAt == 0L -> enterConflict(provider, remote, local)
                remote.versionAt > lastRemote && local.versionAt > lastLocal ->
                    enterConflict(provider, remote, local)
                remote.versionAt > lastRemote -> pull(provider, remote)
                local.versionAt > lastLocal && allowPush -> {
                    direction = SyncDirection.PUSH
                    push(provider)
                }
                else -> {
                    _state.value = SyncState.Idle(provider, lastSyncAt)
                }
            }
        }.onFailure { e ->
            if (e is CancellationException) throw e
            onSyncFailed(provider, direction, e)
        }
    }

    /** 启动自动拉取：开关与仅 Wi-Fi 条件满足时跑一轮（推送受自动推送开关约束）。 */
    suspend fun autoPullOnLaunch() {
        if (!isAutoPullEnabled() || !autoNetworkAllowed()) return
        if (configuredProvider() == null) {
            refresh()
            return
        }
        syncNow(allowPush = isAutoPushEnabled())
    }

    /**
     * 手动拉取：强制把远端数据合并进来。两边都改过时仍先弹冲突，
     * 不因「手动」就覆盖；本地独有修改不被误记为已同步（基线保留待推）。
     */
    suspend fun pullNow(): Unit = mutex.withLock {
        val provider = configuredProvider()
        if (provider == null) {
            _state.value = SyncState.NotConfigured
            return
        }
        runCatching {
            _state.value = SyncState.Syncing(SyncStage.CHECKING, null)
            val remote = probeRemote(provider)
                ?: throw IOException("Cloud is empty, nothing to pull")
            val local = localVersion()
            val lastSyncAt = SharedPreferencesUtils.syncLastSyncAt.first()
            val lastRemote = SharedPreferencesUtils.syncLastRemoteVersion.first()
            val lastLocal = SharedPreferencesUtils.syncLastLocalVersion.first()
            if (lastSyncAt != 0L && remote.versionAt > lastRemote && local.versionAt > lastLocal) {
                enterConflict(provider, remote, local)
            } else {
                val keepPendingPush = lastSyncAt != 0L && local.versionAt > lastLocal
                pull(
                    provider, remote,
                    localBaseline = if (keepPendingPush) lastLocal else null,
                )
            }
        }.onFailure { e ->
            if (e is CancellationException) throw e
            onSyncFailed(provider, SyncDirection.PULL, e)
        }
    }

    /** 手动推送：强制把本地整库推上去；两边都改过时仍先弹冲突。 */
    suspend fun pushNow(): Unit = mutex.withLock {
        val provider = configuredProvider()
        if (provider == null) {
            _state.value = SyncState.NotConfigured
            return
        }
        runCatching {
            _state.value = SyncState.Syncing(SyncStage.CHECKING, null)
            val remote = probeRemote(provider)
            val local = localVersion()
            val lastSyncAt = SharedPreferencesUtils.syncLastSyncAt.first()
            val lastRemote = SharedPreferencesUtils.syncLastRemoteVersion.first()
            val lastLocal = SharedPreferencesUtils.syncLastLocalVersion.first()
            if (remote != null &&
                ((lastSyncAt == 0L && local.noteCount > 1) ||
                    (lastSyncAt != 0L && remote.versionAt > lastRemote &&
                        local.versionAt > lastLocal))
            ) {
                // 首次同步两边都有数据也走冲突，手动推送不绕过覆盖云端
                enterConflict(provider, remote, local)
            } else {
                push(provider)
            }
        }.onFailure { e ->
            if (e is CancellationException) throw e
            onSyncFailed(provider, SyncDirection.PUSH, e)
        }
    }

    /**
     * 退出时自动推送：只推不拉（退出时没法弹冲突窗）。
     * 若远端也有新数据（冲突），不覆盖远端：本地另存副本、记历史、
     * 置冲突状态，下次启动由冲突弹窗处理。
     */
    suspend fun pushOnExit(): Unit = mutex.withLock {
        val provider = configuredProvider() ?: return
        if (!isAutoPushEnabled() || !autoNetworkAllowed()) return
        runCatching {
            val local = localVersion()
            val lastLocal = SharedPreferencesUtils.syncLastLocalVersion.first()
            if (local.versionAt <= lastLocal) return // 本机没改过，无需推送
            _state.value = SyncState.Syncing(SyncStage.CHECKING, null)
            val remote = probeRemote(provider)
            val lastRemote = SharedPreferencesUtils.syncLastRemoteVersion.first()
            val lastSyncAt = SharedPreferencesUtils.syncLastSyncAt.first()
            if (remote != null &&
                ((lastSyncAt == 0L && local.noteCount > 1) ||
                    (lastSyncAt != 0L && remote.versionAt > lastRemote))
            ) {
                // 远端有新数据（含首次同步两边都有数据）：退出推送不覆盖云端
                val copy = saveLocalConflictCopy()
                appendHistory(
                    SyncDirection.CONFLICT, provider, success = false,
                    detail = "exit-conflict copy=${copy.name}",
                )
                _state.value = SyncState.Conflict(conflictInfo(provider, remote, local))
            } else {
                push(provider)
            }
        }.onFailure { e ->
            if (e is CancellationException) throw e
            onSyncFailed(provider, SyncDirection.PUSH, e)
        }
    }

    /** 冲突弹窗确认后执行所选方案；默认（UI 预选）为两份都留。 */
    suspend fun resolveConflict(resolution: ConflictResolution): Unit = mutex.withLock {
        val conflict = (_state.value as? SyncState.Conflict)?.info ?: return
        val provider = conflict.provider
        // 冲突生成后薪火可能被重置/通道被断开，执行前必须复查门控
        if (!SharedPreferencesUtils.proActivated.first() ||
            configuredProvider() != provider
        ) {
            _state.value = SyncState.NotConfigured
            return
        }
        runCatching {
            when (resolution) {
                ConflictResolution.KEEP_BOTH -> {
                    // 先把本地整库另存副本兜底，再拉远端合并，最后把合并结果推回去，
                    // 两边最终一致；同条笔记两端都改过时两份正文都会保留。
                    val copy = saveLocalConflictCopy()
                    val remote = probeRemote(provider)
                        ?: throw IOException("Remote data disappeared")
                    pull(provider, remote, recordHistory = false)
                    push(provider, recordHistory = false)
                    appendHistory(
                        SyncDirection.MERGE, provider, success = true,
                        detail = "keep-both copy=${copy.name}",
                    )
                }
                ConflictResolution.USE_REMOTE -> {
                    // 电脑版为准：仍先另存本地副本再拉取；本地独有笔记不删除，
                    // 基线推进到当前本地版本，避免下次启动重复报冲突。
                    val copy = saveLocalConflictCopy()
                    val remote = probeRemote(provider)
                        ?: throw IOException("Remote data disappeared")
                    val baselineLocal = pull(provider, remote, recordHistory = false)
                    SharedPreferencesUtils.recordSyncBaseline(
                        remoteVersion = remote.versionAt,
                        localVersion = baselineLocal,
                    )
                    appendHistory(
                        SyncDirection.PULL, provider, success = true,
                        detail = "use-remote copy=${copy.name}",
                    )
                    _state.value = SyncState.Idle(
                        provider, SharedPreferencesUtils.syncLastSyncAt.first()
                    )
                }
                ConflictResolution.USE_LOCAL -> {
                    // 手机版为准：直接推送覆盖远端版本基线；
                    // S3 远端独有笔记仍留在云端，下次电脑推送后会再拉回来。
                    push(provider, recordHistory = false)
                    appendHistory(
                        SyncDirection.PUSH, provider, success = true,
                        detail = "use-local",
                    )
                }
            }
        }.onFailure { e ->
            if (e is CancellationException) throw e
            onSyncFailed(provider, SyncDirection.MERGE, e)
        }
    }

    /** 用户在冲突弹窗里选「稍后处理」：保留冲突待下次启动再弹，状态回到失败提示可点开。 */
    suspend fun dismissConflict() {
        val conflict = (_state.value as? SyncState.Conflict)?.info ?: return
        _state.value = SyncState.Failed(
            provider = conflict.provider,
            message = "conflict-pending",
            lastSyncAt = SharedPreferencesUtils.syncLastSyncAt.first(),
        )
    }

    // ---- 拉取 / 推送 ----

    /**
     * 拉取并推进基线，返回记入基线的本地版本。
     * 基线本地版本取拉取开始时的快照（与导入笔记的 updateTime 取大但不超过
     * 远端版本），同步期间的新编辑 updateTime 更大，不会被误记为已同步。
     * 任一失败向上抛，基线不推进。
     */
    private suspend fun pull(
        provider: SyncProvider,
        remote: RemoteVersion,
        recordHistory: Boolean = true,
        localBaseline: Long? = null,
    ): Long {
        val snapshotLocalVersion = localVersion().versionAt
        _state.value = SyncState.Syncing(SyncStage.PULLING, 0f)
        val detail = when (provider) {
            SyncProvider.S3 -> {
                val result = s3BackupManager.restoreIncremental(
                    onProgress = { p -> _state.value = SyncState.Syncing(SyncStage.PULLING, p) },
                )
                val imported = result.getOrThrow()
                "notes=$imported"
            }
            SyncProvider.WEBDAV -> {
                val davData = remote.davData
                    ?: throw IOException("Remote backup file not found")
                // 不只认最新 zip：基线之后的同步包按时间顺序逐个导入（去重合并），
                // 电脑端基于旧库推送的新包不会吞掉中间包里的笔记。
                // 手动备份包（非 IdeaMemoSync- 前缀）只在它就是最新包时导入。
                val lastRemote = SharedPreferencesUtils.syncLastRemoteVersion.first()
                val syncZips = remote.davFiles.filter { file ->
                    file.name?.startsWith("IdeaMemoSync-") == true &&
                        (file.modified?.time ?: parseBackupNameTime(file.name)) > lastRemote
                }
                val toImport = (syncZips.ifEmpty { listOf(davData) })
                    .takeLast(MAX_PULL_ZIPS)
                val dir = File(context.cacheDir, "sync").apply { mkdirs() }
                var importedNotes = 0
                val zipFailures = mutableListOf<String>()
                toImport.forEach { zip ->
                    // 逐个导入收集失败：旧包失败不挡新包，最后统一抛错不推进基线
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
                                )
                            }
                            importedNotes += result.getOrThrow()
                        } finally {
                            file.delete()
                        }
                    }.onFailure { e ->
                        if (e is CancellationException) throw e
                        zipFailures.add("${zip.name}: ${e.message}")
                    }
                }
                if (zipFailures.isNotEmpty()) {
                    throw IOException(
                        "WebDAV pull failed (${zipFailures.size}): " +
                            zipFailures.take(5).joinToString("; ")
                    )
                }
                "files=${toImport.size} latest=${davData.name} notes=$importedNotes"
            }
        }
        val baselineLocal = localBaseline ?: maxOf(
            snapshotLocalVersion,
            minOf(localVersion().versionAt, remote.versionAt),
        )
        SharedPreferencesUtils.recordSyncBaseline(
            remoteVersion = remote.versionAt,
            localVersion = baselineLocal,
        )
        SharedPreferencesUtils.recordLastBackup(backupServiceKey(provider))
        if (recordHistory) {
            appendHistory(SyncDirection.PULL, provider, success = true, detail = detail)
        }
        Log.i(TAG, "pull done provider=$provider $detail")
        _state.value = SyncState.Idle(provider, SharedPreferencesUtils.syncLastSyncAt.first())
        return baselineLocal
    }

    private suspend fun push(provider: SyncProvider, recordHistory: Boolean = true) {
        // 基线本地版本取推送开始快照：同步期间的新编辑不算已同步
        val snapshotLocalVersion = localVersion().versionAt
        _state.value = SyncState.Syncing(SyncStage.PUSHING, 0f)
        val detail = when (provider) {
            SyncProvider.S3 -> {
                val result = s3BackupManager.syncIncremental(
                    onProgress = { p -> _state.value = SyncState.Syncing(SyncStage.PUSHING, p) },
                )
                val synced = result.getOrThrow()
                "notes=${synced.noteCount} attachments=${synced.attachmentCount}"
            }
            SyncProvider.WEBDAV -> {
                val notes = withContext(Dispatchers.IO) {
                    tagNoteRepo.queryAllNoteShowBeanList()
                }
                val fileName = "IdeaMemoSync-${timestamp()}.zip"
                val file = File(context.cacheDir, fileName)
                try {
                    file.outputStream().use { output ->
                        BackUp.exportHtmlZip(
                            notes, output,
                            onProgress = { p ->
                                _state.value = SyncState.Syncing(SyncStage.PUSHING, p * 0.7f)
                            },
                            failOnMissingAttachments = true,
                        )
                    }
                    _state.value = SyncState.Syncing(SyncStage.PUSHING, 0.8f)
                    val result = syncManager.uploadFile(fileName, "IdeaMemo", file)
                    if (!result.startsWith("Success")) throw IOException(result)
                    "file=$fileName notes=${notes.size}"
                } finally {
                    file.delete()
                }
            }
        }
        // 推送后重新探远端版本作为新基线，但不超过推送完成时刻：
        // 若探到的版本更新，说明另一端在我们推送后又推了，不能把没拉过的数据
        // 记成已同步基线；探不到时用推送完成时刻兜底，下次拉取去重合并无害。
        val pushFinishedAt = System.currentTimeMillis()
        val remoteAfter = runCatching { probeRemote(provider) }.getOrNull()
        SharedPreferencesUtils.recordSyncBaseline(
            remoteVersion = minOf(remoteAfter?.versionAt ?: pushFinishedAt, pushFinishedAt),
            localVersion = snapshotLocalVersion,
        )
        SharedPreferencesUtils.recordLastBackup(backupServiceKey(provider))
        if (recordHistory) {
            appendHistory(SyncDirection.PUSH, provider, success = true, detail = detail)
        }
        Log.i(TAG, "push done provider=$provider $detail")
        _state.value = SyncState.Idle(provider, SharedPreferencesUtils.syncLastSyncAt.first())
    }

    // ---- 版本探针 ----

    private suspend fun probeRemote(provider: SyncProvider): RemoteVersion? = when (provider) {
        SyncProvider.S3 -> s3BackupManager.remoteSyncVersion()?.let {
            RemoteVersion(versionAt = it.updatedAt, noteCount = it.noteCount, label = "")
        }
        SyncProvider.WEBDAV -> {
            // 严格版列目录：连不上向上抛（置失败状态），目录不存在视为空；
            // 推送用秒级时间戳新文件名不会覆盖已有备份。
            val zips = syncManager.listAllFileStrict("IdeaMemo/")
                .filter { it.name?.endsWith(".zip") == true }
                .sortedBy { it.modified?.time ?: parseBackupNameTime(it.name) }
            zips.lastOrNull()?.let {
                RemoteVersion(
                    versionAt = it.modified?.time ?: parseBackupNameTime(it.name),
                    noteCount = null,
                    label = it.name.orEmpty(),
                    davData = it,
                    davFiles = zips,
                )
            }
        }
    }

    private suspend fun localVersion(): LocalVersion = withContext(Dispatchers.IO) {
        val notes = tagNoteRepo.queryAllNoteList()
        LocalVersion(
            versionAt = notes.maxOfOrNull { it.updateTime } ?: 0L,
            noteCount = notes.size,
        )
    }

    /** 从备份文件名解析时间戳兜底：IdeaMemoSync-yyyyMMddHHmmss / IdeaMemoHtmlYYYYMMDDHH。 */
    private fun parseBackupNameTime(name: String?): Long {
        val digits = name.orEmpty().filter { it.isDigit() }
        val patterns = listOf("yyyyMMddHHmmss", "yyyyMMddHHmm", "yyyyMMddHH")
        for (pattern in patterns) {
            if (digits.length < pattern.length) continue
            runCatching {
                return SimpleDateFormat(pattern, Locale.ENGLISH)
                    .parse(digits.take(pattern.length))!!.time
            }
        }
        return 0L
    }

    // ---- 网络条件 ----

    /**
     * 自动同步的网络门槛：未开仅 Wi-Fi 时恒允许；开启时要求当前网络
     * 走 Wi-Fi 或有线（以太网）。手动同步不查此项。
     */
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
        local: LocalVersion,
    ) = SyncConflictInfo(
        provider = provider,
        remoteVersionAt = remote.versionAt,
        remoteNoteCount = remote.noteCount,
        remoteLabel = remote.label,
        localVersionAt = local.versionAt,
        localNoteCount = local.noteCount,
    )

    private suspend fun enterConflict(
        provider: SyncProvider,
        remote: RemoteVersion,
        local: LocalVersion,
    ) {
        appendHistory(
            SyncDirection.CONFLICT, provider, success = false,
            detail = "remote=${remote.versionAt} local=${local.versionAt}",
        )
        _state.value = SyncState.Conflict(conflictInfo(provider, remote, local))
    }

    /**
     * 本地另存副本：整库导出 ZIP 到应用私有目录 sync-conflicts/ 下，
     * 冲突处理前兜底，事后可在数据管理页手动导入找回任一版本。
     */
    private suspend fun saveLocalConflictCopy(): File {
        _state.value = SyncState.Syncing(SyncStage.SAVING_COPY, null)
        val dir = File(context.filesDir, "sync-conflicts").apply { mkdirs() }
        val file = File(dir, "IdeaMemo-local-${timestamp()}.zip")
        val notes = withContext(Dispatchers.IO) { tagNoteRepo.queryAllNoteShowBeanList() }
        file.outputStream().use { output -> BackUp.exportHtmlZip(notes, output) }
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
        val message = error.message?.take(200).orEmpty().ifBlank { error.javaClass.simpleName }
        appendHistory(direction, provider, success = false, detail = message)
        _state.value = SyncState.Failed(
            provider = provider,
            message = message,
            lastSyncAt = SharedPreferencesUtils.syncLastSyncAt.first(),
        )
    }

    /** 数据管理概览的服务标识：坚果云单独标出，与手动备份记录口径一致。 */
    private suspend fun backupServiceKey(provider: SyncProvider): String =
        if (provider == SyncProvider.WEBDAV &&
            SharedPreferencesUtils.davServerUrl.first().orEmpty().contains("jianguoyun")
        ) {
            "webdav_jianguoyun"
        } else {
            provider.key
        }

    private fun timestamp(): String =
        SimpleDateFormat("yyyyMMddHHmmss", Locale.ENGLISH).format(Date())

    private companion object {
        const val TAG = "SyncEngine"

        /** 单次拉取最多导入的同步包数（防首次同步导入多年积压的整库包）。 */
        const val MAX_PULL_ZIPS = 20
    }
}
