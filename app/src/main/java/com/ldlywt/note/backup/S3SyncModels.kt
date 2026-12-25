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

/** 云端同步索引：记录每条笔记已同步的 updateTime，增量上传时只比较本地是否更新。 */
@Serializable
data class S3SyncIndex(
    val version: Int = 1,
    val updatedAt: Long = 0L,
    val notes: Map<String, Long> = emptyMap(),
)
