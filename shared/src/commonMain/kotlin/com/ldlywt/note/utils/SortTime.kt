package com.ldlywt.note.utils

/** 首页笔记排序方式。阶段 2 从 NoteViewModel 迁入 shared commonMain，偏好里以 name 持久化，取值不变。 */
enum class SortTime {
    UPDATE_TIME_DESC, UPDATE_TIME_ASC, CREATE_TIME_DESC, CREATE_TIME_ASC
}
