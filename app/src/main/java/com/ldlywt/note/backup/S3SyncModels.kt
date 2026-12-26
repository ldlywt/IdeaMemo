package com.ldlywt.note.backup

import kotlinx.serialization.Serializable

/**
 * S3 增量同步的数据模型：每条笔记一个 JSON 对象（含标签与附件信息），
 * 外加一个 sync/index.json 索引记录 noteId -> updateTime，用于增量判断。
 */

/** 单条笔记的云端快照。 */
@Serializable
data class S3NoteDto(
    val noteId: Long,
    val title: String? = null,
    val content: String = "",
    val locationInfo: String? = null,
    val weatherInfo: String? = null,
    val city: String? = null,
    val createTime: Long = 0L,
    val updateTime: Long = 0L,
    val isCollected: Boolean = false,
    val parentNoteId: Long? = null,
    val attachments: List<S3AttachmentDto> = emptyList(),
    val tags: List<String> = emptyList(),
)

/** 笔记附件的云端描述：实际文件按 attachments/file/{date}/{noteId}/{fileName} 存放。 */
@Serializable
data class S3AttachmentDto(
    val type: String,
    val fileName: String,
    val description: String = "",
)

/**
 * 云端同步索引：记录每条笔记已同步的 updateTime，以及每个附件已同步时的本地 lastModified。
 * 附件通过云端 size + 本地 lastModified 双重比对跳过未变更文件，避免每次全量同步都重读几百 MB 文件计算哈希。
 */
@Serializable
data class S3SyncIndex(
    val version: Int = 2,
    val updatedAt: Long = 0L,
    val notes: Map<String, Long> = emptyMap(),
    val attachments: Map<String, Long> = emptyMap(),
)

/** 全量笔记打包快照（gzip 压缩后存为 sync/snapshot.json.gz），恢复时一次请求下载全部笔记，避免上千次小 GET。 */
@Serializable
data class S3NoteSnapshot(
    val notes: List<S3NoteDto> = emptyList(),
)
