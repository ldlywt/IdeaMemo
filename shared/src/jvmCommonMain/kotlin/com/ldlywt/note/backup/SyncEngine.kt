package com.ldlywt.note.backup

import com.ldlywt.note.backup.model.DavData
import com.ldlywt.note.db.repo.TagNoteRepo
import com.ldlywt.note.platform.PlatformDirs
import com.ldlywt.note.platform.logError
import com.ldlywt.note.platform.logInfo
import com.ldlywt.note.utils.BackUp
import com.ldlywt.note.utils.SharedPreferencesUtils
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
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
 * 双端同步引擎（阶段 1，shared jvmCommon，桌面先行、Android 可复用）。
 *
 * 模型是「整库备份式 + 版本时间戳冲突检测」，不做逐条合并协议：
 * - 远端版本 = S3 索引 `sync/index.json` 的 updatedAt，
 *   或 WebDAV `IdeaMemo/` 目录下最新备份 ZIP 的修改时间；
 * - 本地版本 = 本地笔记最大 updateTime；
 * - 上次同步成功时把两边版本记为基线（SharedPreferencesUtils.recordSyncBaseline）。
 *   之后远端版本变大 = 手机端有新数据，本地版本变大 = 本机有新修改，
 *   两边同时变大 = 冲突，交给用户选择（默认两份都留）。
 *
 * 实际搬运全部复用现有备份代码，不新造格式：
 * - S3 拉取 = [S3BackupManager.restoreIncremental]（按 noteId+updateTime 合并），
 *   推送 = [S3BackupManager.syncIncremental]（增量上传）；
 * - WebDAV 拉取 = 下载最新 ZIP 后 [BackUp.importFromHtmlZip] 去重导入
 *   （同款笔记跳过、两端都改过的同条笔记两份都留），
 *   推送 = 整库导出 ZIP 上传为 `IdeaMemoSync-yyyyMMddHHmmss.zip`
 *   （秒级时间戳文件名，手机端现有恢复列表可直接看到并导入）。
 *
 * 已知边界（阶段 1）：删除不跨端传播（回收站笔记不参与备份，与现有备份一致）；
 * WebDAV 格式不带 updateTime/收藏状态，拉取合并以创建时间+正文判重。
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

/** 冲突时并排展示的两边概况：手机版（远端）与电脑版（本地）。 */
data class SyncConflictInfo(
    val provider: SyncProvider,
    /** 远端版本时间戳（手机端最近一次备份/同步时间）。 */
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
    /** 未配置任何同步通道。 */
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

class SyncEngine(
    private val tagNoteRepo: TagNoteRepo,
    private val syncManager: SyncManager,
    private val s3BackupManager: S3BackupManager,
) {
    private val _state = MutableStateFlow<SyncState>(SyncState.NotConfigured)
    val state: StateFlow<SyncState> = _state.asStateFlow()

    private val _history = MutableStateFlow<List<SyncHistoryEntry>>(emptyList())
    val history: StateFlow<List<SyncHistoryEntry>> = _history.asStateFlow()

    /** 串行化所有同步动作：启动拉取、手动同步、关闭推送、冲突处理互斥。 */
    private val mutex = Mutex()

    private data class RemoteVersion(
        val versionAt: Long,
        val noteCount: Int?,
        val label: String,
        val davData: DavData? = null,
    )

    private data class LocalVersion(val versionAt: Long, val noteCount: Int)

    // ---- 配置 ----

    suspend fun isConfigured(provider: SyncProvider): Boolean = when (provider) {
        SyncProvider.WEBDAV -> SharedPreferencesUtils.davLoginSuccess.first()
        SyncProvider.S3 -> SharedPreferencesUtils.s3Configured.first()
    }

    /**
     * 当前生效通道：优先用户在同步引导里选的；没选过时按已配置情况推断
     * （老用户在数据管理页配过哪边就用哪边，两边都配过看上次备份服务）。
     */
    suspend fun configuredProvider(): SyncProvider? {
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

    suspend fun isAutoSyncEnabled(): Boolean = SharedPreferencesUtils.syncAutoEnabled.first()

    suspend fun setAutoSyncEnabled(enabled: Boolean) {
        SharedPreferencesUtils.updateSyncAutoEnabled(enabled)
    }

    /** 启动/打开历史时刷新状态与历史（不触发同步）。 */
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
     * 启动自动拉取与手动「立即同步」都走这里（本地独有修改顺带推送，
     * 不必等关闭）；冲突时只置状态等用户选择，绝不自动覆盖任一边。
     */
    suspend fun syncNow(): Unit = mutex.withLock {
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
                    direction = SyncDirection.PUSH
                    push(provider)
                }
                // 首次同步且本机基本是空的（只有引导笔记）：直接拉手机端数据
                lastSyncAt == 0L && local.noteCount <= 1 -> pull(provider, remote)
                // 首次同步但两边都有数据、没有共同基线：按冲突处理，默认两份都留
                lastSyncAt == 0L -> enterConflict(provider, remote, local)
                remote.versionAt > lastRemote && local.versionAt > lastLocal ->
                    enterConflict(provider, remote, local)
                remote.versionAt > lastRemote -> pull(provider, remote)
                local.versionAt > lastLocal -> {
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

    /**
     * 关闭时自动推送：只推不拉（关窗时没法弹冲突窗）。
     * 若远端也有新数据（冲突），不覆盖远端：本地另存副本、记历史、
     * 置冲突状态，下次启动由冲突弹窗处理。
     */
    suspend fun pushOnClose(): Unit = mutex.withLock {
        val provider = configuredProvider() ?: return
        if (!isAutoSyncEnabled()) return
        runCatching {
            val local = localVersion()
            val lastLocal = SharedPreferencesUtils.syncLastLocalVersion.first()
            if (local.versionAt <= lastLocal) return // 本机没改过，无需推送
            _state.value = SyncState.Syncing(SyncStage.CHECKING, null)
            val remote = probeRemote(provider)
            val lastRemote = SharedPreferencesUtils.syncLastRemoteVersion.first()
            val lastSyncAt = SharedPreferencesUtils.syncLastSyncAt.first()
            if (remote != null && lastSyncAt != 0L && remote.versionAt > lastRemote) {
                val copy = saveLocalConflictCopy()
                appendHistory(
                    SyncDirection.CONFLICT, provider, success = false,
                    detail = "close-conflict copy=${copy.name}",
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
                    // 手机版为准：仍先另存本地副本再拉取；本地独有笔记不删除，
                    // 基线推进到当前本地版本，避免下次启动重复报冲突。
                    val copy = saveLocalConflictCopy()
                    val remote = probeRemote(provider)
                        ?: throw IOException("Remote data disappeared")
                    pull(provider, remote, recordHistory = false)
                    SharedPreferencesUtils.recordSyncBaseline(
                        remoteVersion = remote.versionAt,
                        localVersion = localVersion().versionAt,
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
                    // 电脑版为准：直接推送覆盖远端版本基线；
                    // S3 远端独有笔记仍留在云端，下次手机推送后会再拉回来。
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

    // ---- 拉取 / 推送 ----

    private suspend fun pull(
        provider: SyncProvider,
        remote: RemoteVersion,
        recordHistory: Boolean = true,
    ) {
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
                val dir = File(PlatformDirs.importCacheDir(), "sync").apply { mkdirs() }
                val localPath = syncManager.downloadFileByPath(
                    "IdeaMemo/${davData.name}", dir.absolutePath
                ) ?: throw IOException("Download failed: ${davData.name}")
                val file = File(localPath)
                try {
                    val result = file.inputStream().use { input ->
                        BackUp.importFromHtmlZip(
                            input, tagNoteRepo,
                            onProgress = { p ->
                                _state.value = SyncState.Syncing(SyncStage.PULLING, p)
                            },
                            dedupeExisting = true,
                        )
                    }
                    "file=${davData.name} notes=${result.getOrThrow()}"
                } finally {
                    file.delete()
                }
            }
        }
        SharedPreferencesUtils.recordSyncBaseline(
            remoteVersion = remote.versionAt,
            localVersion = localVersion().versionAt,
        )
        SharedPreferencesUtils.recordLastBackup(backupServiceKey(provider))
        if (recordHistory) {
            appendHistory(SyncDirection.PULL, provider, success = true, detail = detail)
        }
        logInfo(TAG, "pull done provider=$provider $detail")
        _state.value = SyncState.Idle(provider, SharedPreferencesUtils.syncLastSyncAt.first())
    }

    private suspend fun push(provider: SyncProvider, recordHistory: Boolean = true) {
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
                val file = File(PlatformDirs.importCacheDir(), fileName)
                try {
                    BackUp.exportHtmlZip(notes, file.outputStream(), onProgress = { p ->
                        _state.value = SyncState.Syncing(SyncStage.PUSHING, p * 0.7f)
                    })
                    _state.value = SyncState.Syncing(SyncStage.PUSHING, 0.8f)
                    val result = syncManager.uploadFile(fileName, "IdeaMemo", file)
                    if (!result.startsWith("Success")) throw IOException(result)
                    "file=$fileName notes=${notes.size}"
                } finally {
                    file.delete()
                }
            }
        }
        // 推送后重新探远端版本作为新基线（S3 索引 updatedAt / WebDAV 文件修改时间，
        // 都是服务端时钟，与下次探到的远端版本同口径比较）；探不到时用当前时间兜底。
        val remoteAfter = runCatching { probeRemote(provider) }.getOrNull()
        SharedPreferencesUtils.recordSyncBaseline(
            remoteVersion = remoteAfter?.versionAt ?: System.currentTimeMillis(),
            localVersion = localVersion().versionAt,
        )
        SharedPreferencesUtils.recordLastBackup(backupServiceKey(provider))
        if (recordHistory) {
            appendHistory(SyncDirection.PUSH, provider, success = true, detail = detail)
        }
        logInfo(TAG, "push done provider=$provider $detail")
        _state.value = SyncState.Idle(provider, SharedPreferencesUtils.syncLastSyncAt.first())
    }

    // ---- 版本探针 ----

    private suspend fun probeRemote(provider: SyncProvider): RemoteVersion? = when (provider) {
        SyncProvider.S3 -> s3BackupManager.remoteSyncVersion()?.let {
            RemoteVersion(versionAt = it.updatedAt, noteCount = it.noteCount, label = "")
        }
        SyncProvider.WEBDAV -> {
            // listAllFile 失败时返回空表（现有行为）：此时按「云端为空」走推送，
            // 推送用秒级时间戳新文件名不会覆盖已有备份，连不上时上传本身会失败报错。
            val latest = syncManager.listAllFile("IdeaMemo/")
                .filterNotNull()
                .filter { it.name?.endsWith(".zip") == true }
                .maxByOrNull { it.modified?.time ?: parseBackupNameTime(it.name) }
            latest?.let {
                RemoteVersion(
                    versionAt = it.modified?.time ?: parseBackupNameTime(it.name),
                    noteCount = null,
                    label = it.name.orEmpty(),
                    davData = it,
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
     * 本地另存副本：整库导出 ZIP 到数据目录 sync-conflicts/ 下
     * （importCacheDir 的同级目录，桌面即 %APPDATA%\IdeaMemo\sync-conflicts），
     * 冲突处理前兜底，事后可在数据管理页手动导入找回任一版本。
     */
    private suspend fun saveLocalConflictCopy(): File {
        _state.value = SyncState.Syncing(SyncStage.SAVING_COPY, null)
        val cacheDir = File(PlatformDirs.importCacheDir())
        val dir = File(cacheDir.parentFile ?: cacheDir, "sync-conflicts").apply { mkdirs() }
        val file = File(dir, "IdeaMemo-local-${timestamp()}.zip")
        val notes = withContext(Dispatchers.IO) { tagNoteRepo.queryAllNoteShowBeanList() }
        BackUp.exportHtmlZip(notes, file.outputStream())
        logInfo(TAG, "local conflict copy saved: ${file.absolutePath}")
        return file
    }

    // ---- 历史与失败 ----

    private suspend fun appendHistory(
        direction: SyncDirection,
        provider: SyncProvider?,
        success: Boolean,
        detail: String,
    ) {
        val cleanDetail = detail.replace('|', ' ').replace('\n', ' ').take(160)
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
        logError(TAG, "sync failed provider=$provider direction=$direction", error)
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
    }
}
