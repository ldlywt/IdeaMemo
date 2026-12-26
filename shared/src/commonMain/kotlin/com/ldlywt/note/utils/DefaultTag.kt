package com.ldlywt.note.utils

/**
 * 把用户设定的默认标签自动插入到速记内容开头，用于「新建即进入收件箱」之类的场景。
 *
 * 设计要点：
 * - 默认标签在偏好里保存时已去除 # 与首尾空白，这里再次规范化保证安全；
 * - 支持层级标签（如 inbox/work），交给 [TopicUtils] 解析时会自动补全父标签；
 * - 用户已手动输入任意 #标签时不再插入默认标签，尊重用户自己的分类；
 * - 空内容也能插入（用户设定了默认标签但只输入图片等场景）。
 */
fun String.withDefaultTag(defaultTag: String): String {
    val normalized = defaultTag.trim().removePrefix("#").trim().trim('/')
    if (normalized.isBlank()) return this

    // 用户自己写了任意 #标签（含多级标签），就不再添加默认标签
    if (TopicUtils.pattern.containsMatchIn(this)) return this

    val token = "#$normalized"
    // 已包含该标签（含其作为父标签出现的情形）则不再重复插入
    if (contains(token, ignoreCase = true)) return this

    return if (isBlank()) {
        "$token "
    } else {
        "$token $this"
    }
}
