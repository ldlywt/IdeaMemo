package com.ldlywt.note.backup

import android.content.Context
import android.util.Log
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.security.MessageDigest
import java.util.UUID

/**
 * 同步身份映射（本地 JSON 文件，不改 Room schema）。
 *
 * 本地 noteId 是自增主键，两台设备各自新建会拿到相同 id，不能做跨端身份；
 * 这里维护 noteId <-> UUID 映射，云端（S3 key / WebDAV HTML data-uuid）
 * 一律用 UUID 标识笔记，恢复时先经映射落回本地 id，查不到才新建。
 *
 * 同时维护删除墓碑（uuid -> 删除时间）：回收站/彻底删除的笔记靠墓碑阻止
 * 云端旧副本在下次同步时复活，墓碑随 S3 索引 / WebDAV 导出一起传播。
 *
 * 文件存应用私有目录 sync-identity.json，原子写（临时文件 + rename）；
 * 所有读写在同一把锁内串行，S3 / WebDAV / 引擎多入口并发安全。
 */
class SyncIdentityStore(context: Context) {

    @Serializable
    private data class StoreData(
        /** 本地 noteId（字符串） -> UUID。 */
        val noteUuids: Map<String, String> = emptyMap(),
        /** UUID -> 删除时间（毫秒）。 */
        val tombstones: Map<String, Long> = emptyMap(),
    )

    private val file = File(context.filesDir, FILE_NAME)
    private val json = Json { ignoreUnknownKeys = true }

    private fun load(): StoreData {
        if (!file.exists()) return StoreData()
        return runCatching {
            json.decodeFromString(StoreData.serializer(), file.readText(Charsets.UTF_8))
        }.onFailure { Log.e(TAG, "identity store corrupt, starting empty", it) }
            .getOrDefault(StoreData())
    }

    private fun save(data: StoreData) {
        val tmp = File(file.parentFile, "$FILE_NAME.tmp")
        tmp.writeText(json.encodeToString(StoreData.serializer(), data), Charsets.UTF_8)
        if (!tmp.renameTo(file)) {
            tmp.copyTo(file, overwrite = true)
            tmp.delete()
        }
    }

    /** 取笔记的 UUID，没有则生成并落盘。笔记仍存活时调用会顺带清掉它的旧墓碑。 */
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

    /** 只查不生成：没有映射返回 null。 */
    fun peekUuid(noteId: Long): String? = synchronized(LOCK) {
        load().noteUuids[noteId.toString()]
    }

    /** UUID 对应的本地 noteId，没有映射返回 null。 */
    fun noteIdFor(uuid: String): Long? = synchronized(LOCK) {
        load().noteUuids.entries.firstOrNull { it.value == uuid }?.key?.toLongOrNull()
    }

    /** 批量快照：noteId -> UUID（同步一轮开始时取一次，避免逐条读文件）。 */
    fun allMappings(): Map<Long, String> = synchronized(LOCK) {
        load().noteUuids.mapNotNull { (id, uuid) ->
            id.toLongOrNull()?.let { it to uuid }
        }.toMap()
    }

    /**
     * 把 UUID 绑到本地 noteId（恢复新建/认领旧笔记时）。
     * 同一 UUID 旧绑定指向别的 id 时以新绑定为准并移除旧条目，
     * 避免一个 UUID 同时对应两条本地笔记。
     */
    fun bind(noteId: Long, uuid: String) {
        if (uuid.isBlank() || noteId <= 0L) return
        synchronized(LOCK) {
            val data = load()
            val cleaned = data.noteUuids.filterValues { it != uuid }
            // 不顺带清墓碑：存活笔记是否晚于删除由调用方按 updateTime 判断后显式清
            save(data.copy(noteUuids = cleaned + (noteId.toString() to uuid)))
        }
    }

    /** 批量绑定（整轮恢复/导出后一次性落盘，避免逐条读写文件）。 */
    fun bindAll(bindings: Map<Long, String>) {
        if (bindings.isEmpty()) return
        synchronized(LOCK) {
            val data = load()
            val uuids = bindings.values.toSet()
            val cleaned = data.noteUuids.filterValues { it !in uuids }
            save(data.copy(noteUuids = cleaned + bindings.mapKeys { it.key.toString() }))
        }
    }

    /** 全部墓碑快照：UUID -> 删除时间。 */
    fun tombstones(): Map<String, Long> = synchronized(LOCK) { load().tombstones }

    fun tombstoneAt(uuid: String): Long? = synchronized(LOCK) { load().tombstones[uuid] }

    /**
     * 记墓碑（取较晚的删除时间）。[unbindNoteId] 非空时同时解除该本地 id 的
     * 映射（彻底删除后 id 可能被复用给新笔记，不能再指向旧 UUID）。
     */
    fun addTombstone(uuid: String, deletedAt: Long, unbindNoteId: Long? = null) {
        if (uuid.isBlank()) return
        synchronized(LOCK) {
            val data = load()
            val merged = maxOf(data.tombstones[uuid] ?: 0L, deletedAt)
            save(
                data.copy(
                    noteUuids = if (unbindNoteId != null) {
                        data.noteUuids - unbindNoteId.toString()
                    } else {
                        data.noteUuids
                    },
                    tombstones = data.tombstones + (uuid to merged),
                )
            )
        }
    }

    /** 批量合并墓碑（拉取远端索引/导出包时），逐条取较晚时间。 */
    fun mergeTombstones(remote: Map<String, Long>) {
        if (remote.isEmpty()) return
        synchronized(LOCK) {
            val data = load()
            val merged = data.tombstones.toMutableMap()
            remote.forEach { (uuid, at) ->
                if (uuid.isNotBlank()) merged[uuid] = maxOf(merged[uuid] ?: 0L, at)
            }
            save(data.copy(tombstones = merged))
        }
    }

    /** 笔记恢复存活（回收站还原/远端更新晚于删除）时清墓碑。 */
    fun clearTombstone(uuid: String) {
        synchronized(LOCK) {
            val data = load()
            if (uuid in data.tombstones) {
                save(data.copy(tombstones = data.tombstones - uuid))
            }
        }
    }

    companion object {
        private const val TAG = "SyncIdentity"
        private const val FILE_NAME = "sync-identity.json"
        private val LOCK = Any()

        /**
         * 旧格式（无 UUID）笔记的确定性 UUID：由旧 noteId + createTime 派生。
         * 同一条旧笔记在两台设备上迁移得到同一 UUID 并收敛；两台设备撞号的
         * 不同笔记 createTime 不同，得到不同 UUID，不再互相覆盖。
         * 不含正文，编辑正文不会改变身份。
         */
        fun legacyUuid(noteId: Long, createTime: Long): String {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest("ideamemo-legacy-note:$noteId:$createTime".toByteArray(Charsets.UTF_8))
            val bytes = digest.copyOf(16)
            bytes[6] = ((bytes[6].toInt() and 0x0f) or 0x50).toByte() // version 5
            bytes[8] = ((bytes[8].toInt() and 0x3f) or 0x80).toByte() // variant
            var msb = 0L
            var lsb = 0L
            for (i in 0 until 8) msb = (msb shl 8) or (bytes[i].toLong() and 0xff)
            for (i in 8 until 16) lsb = (lsb shl 8) or (bytes[i].toLong() and 0xff)
            return UUID(msb, lsb).toString()
        }

        /** 是否形如 UUID（区分索引里新格式 UUID key 与旧格式数字 noteId key）。 */
        fun isUuid(raw: String): Boolean =
            runCatching { UUID.fromString(raw) }.isSuccess && raw.length == 36
    }
}
