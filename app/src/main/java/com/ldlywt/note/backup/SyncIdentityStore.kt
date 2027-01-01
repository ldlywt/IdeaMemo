package com.ldlywt.note.backup

import android.content.Context
import android.util.Log
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.UUID

/**
 * 同步身份与 per-note 基线（本地 JSON 文件，不改 Room schema）。
 *
 * - noteId <-> UUID 映射：云端一律用 UUID 标识笔记。新笔记在创建时即生成
 *   随机 UUID 落库（TagNoteRepo），legacyUuid 派生只用于升级前已存在、
 *   从未映射的旧笔记首次同步时两端收敛。
 * - 删除墓碑（uuid -> 删除时间）：阻止云端旧副本复活，随索引/导出传播。
 * - per-note 基线（uuid -> 上次成功同步时的 updateTime+内容哈希+删除态）：
 *   冲突判定以此区分「同条双改」（真冲突）与「异条各改」（自动合并），
 *   不再用单个整库时间戳代表全库状态。
 * - deviceId / libraryId / 配置指纹 / 示例笔记标记 / 冲突副本登记 /
 *   失败隔离清单，同样存这里，进程重启不丢。
 *
 * 损坏防护：写入走 tmp + fsync + rename，并保留上一份有效文件为 .bak；
 * 主文件解析失败先隔离留档（.corrupt-<hash>）再回退 .bak，两者都坏时
 * 抛错拒绝读写，绝不静默清零后覆盖原文件（UUID 映射与墓碑全丢会造成
 * 重复笔记与已删复活）。
 */
class SyncIdentityStore(context: Context) {

    @Serializable
    data class NoteBaseline(
        val updateTime: Long = 0L,
        /** 内容哈希（SyncHash），空表示旧基线/未知，只按时间与删除态比对。 */
        val hash: String = "",
        /** 基线时该笔记是否已删除（墓碑态）。 */
        val deleted: Boolean = false,
        val syncedAt: Long = 0L,
    )

    @Serializable
    data class FailureRecord(
        val message: String = "",
        val count: Int = 1,
        val lastAt: Long = 0L,
    )

    @Serializable
    private data class StoreData(
        val version: Int = 2,
        val noteUuids: Map<String, String> = emptyMap(),
        val tombstones: Map<String, Long> = emptyMap(),
        val baselines: Map<String, NoteBaseline> = emptyMap(),
        val deviceId: String = "",
        val libraryId: String = "",
        /** 上次同步所用云端配置指纹（provider+endpoint/bucket/prefix/账号哈希）。 */
        val configFingerprint: String = "",
        /** 首次引导示例笔记的本地 id：不推云、不参与冲突判定。 */
        val sampleNoteIds: List<Long> = emptyList(),
        /** 冲突副本登记：originUuid|loserHash -> 副本 uuid，防重试重复建副本。 */
        val conflictCopies: Map<String, String> = emptyMap(),
        /** 隔离的坏条目：uuid 或 zip 名 -> 失败记录，下轮同步重试并提示。 */
        val failures: Map<String, FailureRecord> = emptyMap(),
        /** 已隔离的损坏 WebDAV 同步包名，不再反复下载堵死同步。 */
        val quarantinedZips: List<String> = emptyList(),
        /**
         * 脏标记（P1-7）：不改 updateTime 的变更（标签置顶等）靠它让
         * 同步可见；旧基线无哈希时哈希比对也发现不了，必须有显式标记。
         * 基线推进（推送/拉取成功应用）时清除对应 uuid。
         */
        val dirtyUuids: List<String> = emptyList(),
    )

    private val file = File(context.filesDir, FILE_NAME)
    private val backupFile = File(context.filesDir, "$FILE_NAME.bak")
    private val json = Json { ignoreUnknownKeys = true }

    private fun decode(text: String): StoreData =
        json.decodeFromString(StoreData.serializer(), text)

    /**
     * 读取身份库。主文件损坏时隔离留档并回退 .bak（成功则用 .bak 内容
     * 修复主文件）；无可用备份时抛错，调用方据此中止同步而不是清零重来。
     */
    private fun load(): StoreData {
        cached?.let { (stamp, data) ->
            if (stamp == fileStamp()) return data
        }
        if (!file.exists()) {
            val fromBackup = readValid(backupFile)
            if (fromBackup != null) {
                Log.w(TAG, "identity store missing, restored from backup")
                save(fromBackup)
                return fromBackup
            }
            return StoreData().also { cache(it) }
        }
        val main = readValid(file)
        if (main != null) return main.also { cache(it) }
        quarantine(file)
        val fromBackup = readValid(backupFile)
        if (fromBackup != null) {
            Log.e(TAG, "identity store corrupt, restored from backup")
            save(fromBackup)
            return fromBackup
        }
        throw IllegalStateException(
            "Sync identity store is corrupt and no valid backup exists; " +
                "sync aborted to avoid losing note identities and tombstones. " +
                "Corrupt copy quarantined next to $FILE_NAME."
        )
    }

    private fun readValid(target: File): StoreData? {
        if (!target.exists() || target.length() == 0L) return null
        return runCatching { decode(target.readText(Charsets.UTF_8)) }
            .onFailure { Log.e(TAG, "identity file unreadable: ${target.name}", it) }
            .getOrNull()
    }

    /** 损坏文件隔离留档：按内容哈希命名，同一份坏文件只留一份。 */
    private fun quarantine(target: File) {
        runCatching {
            val bytes = target.readBytes()
            val hash = MessageDigest.getInstance("SHA-256").digest(bytes)
                .joinToString("") { "%02x".format(it) }.take(12)
            val dest = File(target.parentFile, "$FILE_NAME.corrupt-$hash")
            if (!dest.exists()) target.copyTo(dest)
            Log.e(TAG, "identity store quarantined: ${dest.name}")
        }
    }

    private fun fileStamp(): Long =
        if (file.exists()) file.lastModified() * 1_000_003L + file.length() else 0L

    private fun cache(data: StoreData) {
        cached = fileStamp() to data
    }

    /** 原子写 + fsync：先把当前有效主文件轮转为 .bak，再 rename 新文件。 */
    private fun save(data: StoreData) {
        val tmp = File(file.parentFile, "$FILE_NAME.tmp")
        FileOutputStream(tmp).use { out ->
            out.write(json.encodeToString(StoreData.serializer(), data).toByteArray(Charsets.UTF_8))
            out.flush()
            out.fd.sync()
        }
        if (file.exists() && readValid(file) != null) {
            runCatching {
                val bakTmp = File(file.parentFile, "$FILE_NAME.bak.tmp")
                file.inputStream().use { input ->
                    FileOutputStream(bakTmp).use { out ->
                        input.copyTo(out)
                        out.flush()
                        out.fd.sync()
                    }
                }
                if (!bakTmp.renameTo(backupFile)) {
                    bakTmp.copyTo(backupFile, overwrite = true)
                    bakTmp.delete()
                }
            }
        }
        if (!tmp.renameTo(file)) {
            tmp.copyTo(file, overwrite = true)
            tmp.delete()
        }
        // 目录 fsync（best effort，部分文件系统不支持）
        runCatching {
            java.io.RandomAccessFile(file.parentFile, "r").use { it.fd.sync() }
        }
        cache(data)
    }

    private fun update(transform: (StoreData) -> StoreData) {
        synchronized(LOCK) {
            val current = load()
            val next = transform(current)
            if (next != current) save(next)
        }
    }

    // ---- 身份映射 ----

    /** 取笔记的 UUID，没有则生成随机 UUID 并落盘。存活笔记顺带清旧墓碑。 */
    fun uuidFor(noteId: Long): String = synchronized(LOCK) {
        val data = load()
        val existing = data.noteUuids[noteId.toString()]
        if (existing != null) {
            if (existing in data.tombstones) {
                save(data.copy(tombstones = data.tombstones - existing))
            }
            return@synchronized existing
        }
        val uuid = UUID.randomUUID().toString()
        save(
            data.copy(
                noteUuids = data.noteUuids + (noteId.toString() to uuid),
                tombstones = data.tombstones - uuid,
            )
        )
        uuid
    }

    fun peekUuid(noteId: Long): String? = synchronized(LOCK) {
        load().noteUuids[noteId.toString()]
    }

    fun noteIdFor(uuid: String): Long? = synchronized(LOCK) {
        load().noteUuids.entries.firstOrNull { it.value == uuid }?.key?.toLongOrNull()
    }

    fun allMappings(): Map<Long, String> = synchronized(LOCK) {
        load().noteUuids.mapNotNull { (id, uuid) ->
            id.toLongOrNull()?.let { it to uuid }
        }.toMap()
    }

    fun bind(noteId: Long, uuid: String) {
        if (uuid.isBlank() || noteId <= 0L) return
        update { data ->
            val cleaned = data.noteUuids.filterValues { it != uuid }
            data.copy(noteUuids = cleaned + (noteId.toString() to uuid))
        }
    }

    fun bindAll(bindings: Map<Long, String>) {
        if (bindings.isEmpty()) return
        update { data ->
            val uuids = bindings.values.toSet()
            val cleaned = data.noteUuids.filterValues { it !in uuids }
            data.copy(noteUuids = cleaned + bindings.mapKeys { it.key.toString() })
        }
    }

    // ---- 墓碑 ----

    fun tombstones(): Map<String, Long> = synchronized(LOCK) { load().tombstones }

    fun tombstoneAt(uuid: String): Long? = synchronized(LOCK) { load().tombstones[uuid] }

    fun addTombstone(uuid: String, deletedAt: Long, unbindNoteId: Long? = null) {
        if (uuid.isBlank()) return
        val clamped = clampFuture(deletedAt)
        update { data ->
            val merged = maxOf(data.tombstones[uuid] ?: 0L, clamped)
            data.copy(
                noteUuids = if (unbindNoteId != null) {
                    data.noteUuids - unbindNoteId.toString()
                } else {
                    data.noteUuids
                },
                tombstones = data.tombstones + (uuid to merged),
            )
        }
    }

    fun mergeTombstones(remote: Map<String, Long>) {
        if (remote.isEmpty()) return
        update { data ->
            val merged = data.tombstones.toMutableMap()
            remote.forEach { (uuid, at) ->
                if (uuid.isNotBlank()) {
                    merged[uuid] = maxOf(merged[uuid] ?: 0L, clampFuture(at))
                }
            }
            data.copy(tombstones = merged)
        }
    }

    fun clearTombstone(uuid: String) {
        update { data ->
            if (uuid in data.tombstones) {
                data.copy(tombstones = data.tombstones - uuid)
            } else {
                data
            }
        }
    }

    // ---- per-note 基线 ----

    fun baselines(): Map<String, NoteBaseline> = synchronized(LOCK) { load().baselines }

    fun baseline(uuid: String): NoteBaseline? = synchronized(LOCK) { load().baselines[uuid] }

    /**
     * 合并写入基线（只更新给定的 uuid，其余保留）。
     * 注意不在这里清脏标记：拉取时「远端未变」分支也会推进基线，
     * 那时本地脏变更（置顶等）还没推送，清掉就永远发不出去。
     * 脏标记只在推送成功 / 拉取真正应用远端版时由调用方显式清除。
     */
    fun mergeBaselines(entries: Map<String, NoteBaseline>) {
        if (entries.isEmpty()) return
        update { data -> data.copy(baselines = data.baselines + entries) }
    }

    // ---- 脏标记 ----

    fun dirtyUuids(): Set<String> = synchronized(LOCK) { load().dirtyUuids.toSet() }

    /** 标记这些 uuid 有未推送变更（标签置顶/改名/收藏等不靠 updateTime 的变更）。 */
    fun markDirty(uuids: Collection<String>) {
        val valid = uuids.filter { it.isNotBlank() }
        if (valid.isEmpty()) return
        update { data ->
            val next = (data.dirtyUuids + valid).distinct()
            if (next == data.dirtyUuids) data else data.copy(dirtyUuids = next)
        }
    }

    fun clearDirty(uuids: Collection<String>) {
        if (uuids.isEmpty()) return
        update { data ->
            val next = data.dirtyUuids - uuids.toSet()
            if (next.size == data.dirtyUuids.size) data
            else data.copy(dirtyUuids = next)
        }
    }

    fun clearBaselines() {
        update { data ->
            if (data.baselines.isEmpty()) data else data.copy(baselines = emptyMap())
        }
    }

    // ---- 设备 / 库 / 配置指纹 ----

    /** 本机设备 id：首次生成随机 UUID 并持久化，用于索引分片与包名去重。 */
    fun deviceId(): String = synchronized(LOCK) {
        val data = load()
        if (data.deviceId.isNotBlank()) return@synchronized data.deviceId
        val id = UUID.randomUUID().toString()
        save(data.copy(deviceId = id))
        id
    }

    /** 已知库 id：首次随机生成，拉到远端库 id 后采纳远端的（见 adoptLibraryId）。 */
    fun libraryId(): String = synchronized(LOCK) {
        val data = load()
        if (data.libraryId.isNotBlank()) return@synchronized data.libraryId
        val id = UUID.randomUUID().toString()
        save(data.copy(libraryId = id))
        id
    }

    fun peekLibraryId(): String = synchronized(LOCK) { load().libraryId }

    fun adoptLibraryId(remoteLibraryId: String) {
        if (remoteLibraryId.isBlank()) return
        update { data ->
            if (data.libraryId == remoteLibraryId) data
            else data.copy(libraryId = remoteLibraryId)
        }
    }

    /**
     * 记录当前云端配置指纹。指纹变化（换账号/桶/服务器/prefix）时清空
     * per-note 基线并返回 true，调用方据此重置整库基线按首次同步判定，
     * 避免拿旧云端的基线比对新云端数据。墓碑与身份映射保留：UUID 身份
     * 属于笔记本身，换云端后仍是同一批笔记，删除传播不应失效。
     */
    fun checkConfigFingerprint(fingerprint: String): Boolean = synchronized(LOCK) {
        val data = load()
        when {
            data.configFingerprint == fingerprint -> false
            data.configFingerprint.isBlank() -> {
                save(data.copy(configFingerprint = fingerprint))
                false
            }
            else -> {
                Log.w(TAG, "sync config fingerprint changed, baselines reset")
                save(data.copy(configFingerprint = fingerprint, baselines = emptyMap()))
                true
            }
        }
    }

    // ---- 示例笔记 ----

    fun sampleNoteIds(): Set<Long> = synchronized(LOCK) { load().sampleNoteIds.toSet() }

    /** 以 SettingsPreferences 的示例标记为准同步（用户答完清/留后标记清除）。 */
    fun setSampleNoteIds(ids: Collection<Long>) {
        update { data ->
            val next = ids.distinct().sorted()
            if (data.sampleNoteIds == next) data else data.copy(sampleNoteIds = next)
        }
    }

    // ---- 冲突副本登记 ----

    fun conflictCopyFor(originUuid: String, loserHash: String): String? =
        synchronized(LOCK) { load().conflictCopies["$originUuid|$loserHash"] }

    fun registerConflictCopy(originUuid: String, loserHash: String, copyUuid: String) {
        update { data ->
            data.copy(
                conflictCopies = data.conflictCopies + ("$originUuid|$loserHash" to copyUuid)
            )
        }
    }

    // ---- 失败隔离 ----

    fun failures(): Map<String, FailureRecord> = synchronized(LOCK) { load().failures }

    fun recordFailures(failures: Map<String, String>) {
        if (failures.isEmpty()) return
        val now = System.currentTimeMillis()
        update { data ->
            val merged = data.failures.toMutableMap()
            failures.forEach { (key, message) ->
                val old = merged[key]
                merged[key] = FailureRecord(
                    message = message.take(200),
                    count = (old?.count ?: 0) + 1,
                    lastAt = now,
                )
            }
            data.copy(failures = merged)
        }
    }

    fun clearFailures(keys: Collection<String>) {
        if (keys.isEmpty()) return
        update { data ->
            val remaining = data.failures - keys.toSet()
            if (remaining.size == data.failures.size) data
            else data.copy(failures = remaining)
        }
    }

    fun quarantinedZips(): Set<String> = synchronized(LOCK) { load().quarantinedZips.toSet() }

    fun quarantineZip(name: String) {
        update { data ->
            if (name in data.quarantinedZips) data
            else data.copy(quarantinedZips = (data.quarantinedZips + name).takeLast(200))
        }
    }

    /**
     * GC：过老墓碑/基线/冲突登记清理。墓碑保留一年——离线超过一年的设备
     * 再同步时已删笔记可能复活，这是保留期与无限增长之间的取舍；
     * 失败隔离记录保留 90 天（期间每轮同步都会重试并刷新时间）。
     */
    fun gc(now: Long = System.currentTimeMillis()) {
        update { data ->
            val tombstoneCutoff = now - TOMBSTONE_RETENTION_MS
            val failureCutoff = now - FAILURE_RETENTION_MS
            data.copy(
                tombstones = data.tombstones.filterValues { it >= tombstoneCutoff },
                baselines = data.baselines.filterValues { baseline ->
                    !baseline.deleted || baseline.updateTime >= tombstoneCutoff
                },
                failures = data.failures.filterValues { it.lastAt >= failureCutoff },
                conflictCopies = data.conflictCopies.entries
                    .toList().takeLast(500).associate { it.key to it.value },
            )
        }
    }

    companion object {
        private const val TAG = "SyncIdentity"
        private const val FILE_NAME = "sync-identity.json"
        private val LOCK = Any()

        /** 进程内缓存（stamp=mtime+length），避免逐条读写整文件 O(n²)。 */
        @Volatile
        private var cached: Pair<Long, StoreData>? = null

        private const val TOMBSTONE_RETENTION_MS = 365L * 24 * 3600 * 1000
        private const val FAILURE_RETENTION_MS = 90L * 24 * 3600 * 1000

        /** 允许的时钟偏斜：远端时间超过本机此时长视为对方时钟过快并钳制。 */
        const val MAX_CLOCK_SKEW_MS = 5L * 60 * 1000

        /**
         * 钳制未来时间戳：对方时钟快一年时，其墓碑/updateTime 若原样采纳，
         * 会压制本端此后一年的真实编辑。超过偏斜容忍的时间按本机当前时刻记，
         * 内容本身不丢，只是 LWW 排序不再被未来时间绑架。
         */
        fun clampFuture(time: Long, now: Long = System.currentTimeMillis()): Long =
            if (time > now + MAX_CLOCK_SKEW_MS) now else time

        /**
         * 旧格式（无 UUID）笔记的确定性 UUID：仅用于升级前已存在且从未
         * 映射的笔记首次同步收敛；新笔记一律随机 UUID（uuidFor/创建时落库）。
         */
        fun legacyUuid(noteId: Long, createTime: Long): String {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest("ideamemo-legacy-note:$noteId:$createTime".toByteArray(Charsets.UTF_8))
            val bytes = digest.copyOf(16)
            bytes[6] = ((bytes[6].toInt() and 0x0f) or 0x50).toByte()
            bytes[8] = ((bytes[8].toInt() and 0x3f) or 0x80).toByte()
            var msb = 0L
            var lsb = 0L
            for (i in 0 until 8) msb = (msb shl 8) or (bytes[i].toLong() and 0xff)
            for (i in 8 until 16) lsb = (lsb shl 8) or (bytes[i].toLong() and 0xff)
            return UUID(msb, lsb).toString()
        }

        fun isUuid(raw: String): Boolean =
            runCatching { UUID.fromString(raw) }.isSuccess && raw.length == 36
    }
}
