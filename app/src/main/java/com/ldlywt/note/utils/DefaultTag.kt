package com.ldlywt.note.utils

/**
 * 把用户设定的默认标签自动插入到速记内容开头，用于「新建即进入收件箱」之类的场景。
 *
 * 设计要点：
 * - 默认标签在偏好里保存时已去除 # 与首尾空白，这里再次规范化保证安全；
 * - 支持层级标签（如 inbox/work），交给 [TopicUtils] 解析时会自动补全父标签；
 * - 若内容中已出现该标签（忽略大小写），则不重复插入，避免编辑/重复提交时叠加；
 * - 空内容也能插入（用户设定了默认标签但只输入图片等场景）。
 */
fun String.withDefaultTag(defaultTag: String): String {
    val normalized = defaultTag.trim().removePrefix("#").trim().trim('/')
    if (normalized.isBlank()) return this

    val token = "#$normalized"
    // 已包含该标签（含其作为父标签出现的情形）则不再重复插入
    if (contains(token, ignoreCase = true)) return this

    return if (isBlank()) {
        "$token "
    } else {
        "$token $this"
    }
}
