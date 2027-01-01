package com.ldlywt.note.backup

import kotlinx.serialization.Serializable

/**
 * S3 增量同步的数据模型：每条笔记一个 JSON 对象（含标签与附件信息），
 * 外加一个 sync/index.json 索引记录 UUID -> updateTime，用于增量判断。
 *
 * 身份（v3 起）：跨端主键是 [S3NoteDto.uuid]，云端 key 为 notes/{uuid}.json；
 * 本地自增 noteId 只作旧格式兼容字段保留。旧远端（notes/{noteId}.json、
 * 索引 key 为数字、DTO 无 uuid）仍可读，迁移时按
 * [SyncIdentityStore.legacyUuid] 派生确定性 UUID 收敛，旧数据不丢。
 */

/** 单条笔记的云端快照。 */
@Serializable
data class S3NoteDto(
    /** 跨端同步身份；旧格式数据为空，恢复时按 legacyUuid 派生。 */
    val uuid: String = "",
    /** 旧格式本地 id，仅兼容读取，绝不作为跨端主键写入本地库。 */
    val noteId: Long = 0L,
    val title: String? = null,
    val content: String = "",
    val locationInfo: String? = null,
    val weatherInfo: String? = null,
    val city: String? = null,
    val createTime: Long = 0L,
    val updateTime: Long = 0L,
    val isCollected: Boolean = false,
    /** 追记父笔记的 UUID；旧格式只有 [parentNoteId] 时恢复端尽力映射。 */
    val parentUuid: String? = null,
    val parentNoteId: Long? = null,
    val attachments: List<S3AttachmentDto> = emptyList(),
    val tags: List<String> = emptyList(),
    /**
     * 本笔记标签中被置顶的（P1-7）：置顶是全局标签状态，借 per-note
     * 通道传播——置顶/取消置顶会改变所有带该标签笔记的哈希，触发
     * 推送/拉取，恢复端按此设置标签置顶。null 表示旧版数据未带此
     * 字段，恢复端不触碰本地置顶状态；新版恒写列表（可为空）。
     */
    val pinnedTags: List<String>? = null,
    /** DTO 格式版本：读到高于本机支持的版本拒绝覆盖并提示升级（P1-12）。 */
    val schemaVersion: Int = 2,
    /** 内容哈希（SyncHash），per-note 基线比对用；旧数据为空时恢复端现算。 */
    val hash: String = "",
) {
    /** 有效同步身份：新格式用 uuid，旧格式派生确定性 UUID。 */
    val effectiveUuid: String
        get() = uuid.ifBlank { SyncIdentityStore.legacyUuid(noteId, createTime) }
}

/** 笔记附件的云端描述：实际文件按 attachments/file/{date}/{uuid}/{cloudFileName} 存放。 */
@Serializable
data class S3AttachmentDto(
    val type: String,
    val fileName: String,
    val description: String = "",
    /** 云端对象文件名（同笔记同名附件去重后可能带哈希后缀）；旧格式为空即等于 fileName。 */
    val cloudFileName: String = "",
    /** 文件大小；旧格式为 0 表示未知。 */
    val size: Long = 0L,
    /** 内容 SHA-256（hex）；旧格式/未计算时为空，复用本地文件时有则必校验。 */
    val sha256: String = "",
)

/**
 * 云端同步索引：记录每条笔记已同步的 updateTime（key 为 UUID，
 * 迁移期可能混有旧数字 noteId key），每个附件已同步时的本地
 * lastModified 与内容哈希，以及删除墓碑（UUID -> 删除时间）。
 * 附件通过云端 size + 本地 lastModified/哈希比对跳过未变更文件，
 * 避免每次全量同步都重读几百 MB 文件计算哈希。
 */
@Serializable
data class S3SyncIndex(
    val version: Int = CURRENT_INDEX_VERSION,
    val updatedAt: Long = 0L,
    val notes: Map<String, Long> = emptyMap(),
    val attachments: Map<String, Long> = emptyMap(),
    /** 附件 key -> 内容 SHA-256（hex），复用判定不只比大小。 */
    val attachmentHashes: Map<String, String> = emptyMap(),
    /** 删除墓碑：UUID -> 删除时间。带墓碑的笔记不再从云端导入。 */
    val deleted: Map<String, Long> = emptyMap(),
    /** 库标识：换桶/云端被另一库替换时据此发现并重置基线。旧索引为空。 */
    val libraryId: String = "",
    /** 最后写入设备 id（分片索引 sync/index-<deviceId>.json 的来源）。 */
    val deviceId: String = "",
    /** UUID -> 内容哈希，与 notes 的 updateTime 一起做 per-note 比对。 */
    val noteHashes: Map<String, String> = emptyMap(),
) {
    companion object {
        /** 本机写出的索引版本。v2=旧版（无墓碑），v3=墓碑/附件哈希，v4=库/设备/笔记哈希+分片。 */
        const val CURRENT_INDEX_VERSION = 4

        /** 本机能安全读写的最高索引版本；读到更高版本拒绝推送覆盖。 */
        const val MAX_SUPPORTED_INDEX_VERSION = 4
    }
}

/** 全量笔记打包快照（gzip 压缩后存为 sync/snapshot.json.gz），恢复时一次请求下载全部笔记，避免上千次小 GET。 */
@Serializable
data class S3NoteSnapshot(
    val notes: List<S3NoteDto> = emptyList(),
    val version: Int = 2,
    val libraryId: String = "",
    val updatedAt: Long = 0L,
)

/**
 * WebDAV 同步包清单（与 IdeaMemoSync-*.zip 同名 .json 小文件）：
 * 让引擎不下载整库 zip 就能做 per-note 冲突判定。旧包无清单时回退整库判定。
 */
@Serializable
data class WebDavSyncManifest(
    val version: Int = CURRENT_VERSION,
    val libraryId: String = "",
    val deviceId: String = "",
    val createdAt: Long = 0L,
    /** UUID -> 该笔记在包内的 updateTime。 */
    val notes: Map<String, Long> = emptyMap(),
    /** UUID -> 内容哈希。 */
    val noteHashes: Map<String, String> = emptyMap(),
    /** 删除墓碑：UUID -> 删除时间。 */
    val deleted: Map<String, Long> = emptyMap(),
    /** 对应 zip 文件名。 */
    val zipName: String = "",
) {
    companion object {
        const val CURRENT_VERSION = 1
        const val MAX_SUPPORTED_VERSION = 1
    }
}

/** 一条笔记在某一侧（本地/远端/基线）的同步状态，per-note 比对的统一口径。 */
data class NoteSyncState(
    val uuid: String,
    val updateTime: Long,
    val hash: String = "",
    val deleted: Boolean = false,
) {
    /** 与基线是否等价：删除态一致，且哈希（双方都有时）或时间一致。 */
    fun sameAsBaseline(baseline: SyncIdentityStore.NoteBaseline?): Boolean {
        if (baseline == null) return false
        if (deleted != baseline.deleted) return false
        if (hash.isNotBlank() && baseline.hash.isNotBlank()) return hash == baseline.hash
        return updateTime == baseline.updateTime
    }

    fun sameContentAs(other: NoteSyncState?): Boolean {
        if (other == null) return false
        if (deleted != other.deleted) return false
        if (hash.isNotBlank() && other.hash.isNotBlank()) return hash == other.hash
        return updateTime == other.updateTime
    }

    fun toBaseline(now: Long = System.currentTimeMillis()) =
        SyncIdentityStore.NoteBaseline(
            updateTime = updateTime, hash = hash, deleted = deleted, syncedAt = now,
        )
}

/**
 * 拉取合并模式（冲突语义）：
 * - PULL_ONLY：普通拉取/自动合并，本地已改的同条不覆盖（异条照常合并）；
 * - KEEP_BOTH：同条双改时本地版先落成可识别的副本笔记，再应用远端版；
 * - USE_REMOTE：同条以远端为准（含复活/删除），本地独有保留；
 * - USE_LOCAL：同条以本地为准（拉取只补远端独有/异条），随后强制推送收敛。
 */
enum class SyncMergeMode { PULL_ONLY, KEEP_BOTH, USE_REMOTE, USE_LOCAL }

/**
 * 内容哈希：本地 bean / S3 DTO / WebDAV 解析结果三处共用同一规范形，
 * 否则 per-note 基线会因格式归一化差异（逐行 trim、标签 # 前缀）误报变更。
 * 附件只计文件名（WebDAV 包内无大小/哈希口径），附件内容变化靠
 * updateTime 与附件指纹另行发现。
 */
object SyncHash {
    fun of(
        title: String?,
        content: String,
        tags: Collection<String>,
        isCollected: Boolean,
        locationInfo: String?,
        weatherInfo: String?,
        city: String?,
        parentUuid: String?,
        attachmentNames: Collection<String>,
        pinnedTags: Collection<String> = emptyList(),
    ): String {
        val normalizedContent = content.replace("\r\n", "\n").lines()
            .map { it.trim() }
            .fold(mutableListOf<String>()) { acc, line ->
                if (line.isEmpty() && acc.lastOrNull()?.isEmpty() == true) acc
                else acc.apply { add(line) }
            }
            .joinToString("\n").trim()
        val fields = mutableListOf(
            title?.trim().orEmpty(),
            normalizedContent,
            tags.map { it.trim().trimStart('#').trim() }.filter { it.isNotBlank() }
                .distinct().sorted().joinToString(","),
            if (isCollected) "1" else "0",
            locationInfo?.trim().orEmpty(),
            weatherInfo?.trim().orEmpty(),
            city?.trim().orEmpty(),
            parentUuid.orEmpty(),
            attachmentNames.map { it.substringAfterLast('/').substringAfterLast('\\') }
                .sorted().joinToString(","),
        )
        // 置顶标签只在非空时追加字段：无置顶笔记哈希与旧版完全一致，
        // 升级后不会全库误报变更；置顶/取消置顶都会改变哈希（P1-7）
        val pinned = pinnedTags.map { it.trim().trimStart('#').trim() }
            .filter { it.isNotBlank() }.distinct().sorted().joinToString(",")
        if (pinned.isNotEmpty()) fields.add("pinned:$pinned")
        val canonical = fields.joinToString("\u001F")
        val digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest(canonical.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(32)
    }
}

/**
 * 全局同步互斥：引擎同步、手动备份/恢复、清空云端共用同一把锁，
 * 手动操作与自动同步不再并发写同一索引/目录（P1-11）。
 * 引擎内部调用传输层时传 lockedByEngine=true 跳过重复加锁。
 */
object SyncGate {
    val mutex = kotlinx.coroutines.sync.Mutex()
}
