package com.ldlywt.note.utils

/**
 * 标签在「添加标签」弹窗中的排序方式。偏好里以 name 持久化，取值不变。
 * 拼音排序实现（Collator）是 JVM 专有，留在 jvmCommon 的 TagSort.kt。
 *
 * - [RECENT]：按最近使用排序（数据库查询默认按 update_time desc），保持原始顺序；
 * - [PINYIN]：按中文拼音排序，方便用户形成肌肉记忆，快速定位标签。
 */
enum class TagSortMode {
    RECENT, PINYIN
}
