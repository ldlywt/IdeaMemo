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
    val version: Int = 3,
    val updatedAt: Long = 0L,
    val notes: Map<String, Long> = emptyMap(),
    val attachments: Map<String, Long> = emptyMap(),
    /** 附件 key -> 内容 SHA-256（hex），复用判定不只比大小。 */
    val attachmentHashes: Map<String, String> = emptyMap(),
    /** 删除墓碑：UUID -> 删除时间。带墓碑的笔记不再从云端导入。 */
    val deleted: Map<String, Long> = emptyMap(),
)

/** 全量笔记打包快照（gzip 压缩后存为 sync/snapshot.json.gz），恢复时一次请求下载全部笔记，避免上千次小 GET。 */
@Serializable
data class S3NoteSnapshot(
    val notes: List<S3NoteDto> = emptyList(),
)
