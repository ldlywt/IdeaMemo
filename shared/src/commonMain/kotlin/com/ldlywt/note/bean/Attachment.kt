package com.ldlywt.note.bean

import kotlinx.serialization.Serializable

@Serializable
data class Attachment(
    val type: Type = Type.IMAGE,
    val path: String = "",
    val description: String = "",
    val fileName: String = "",
) {
    enum class Type { AUDIO, IMAGE, VIDEO, GENERIC, FILE }

    fun isMedia(): Boolean {
        return type == Attachment.Type.IMAGE || type == Attachment.Type.VIDEO
    }

    fun isEmpty() = path.isEmpty() && description.isEmpty() && fileName.isEmpty()
}

data class NoteIdWithPath(
    val noteId: Long,
    val path: String
)
