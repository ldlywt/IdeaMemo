package com.ldlywt.note.ui.page.share

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 暂存从系统分享 / 文本处理进入的纯文本草稿。
 *
 * 只做内存暂存，不直接落库：等编辑框真正展示并填入文本后才算消费，
 * 用户不保存就返回不会产生任何笔记。
 */
object ShareDraftHolder {

    private val _pending = MutableStateFlow<String?>(null)
    val pending: StateFlow<String?> = _pending.asStateFlow()

    fun set(text: String) {
        val trimmed = text.trim()
        if (trimmed.isNotEmpty()) {
            _pending.value = trimmed
        }
    }

    /** 取出后立即清空，避免页面重组或旋转屏幕时重复填入。 */
    fun consume(): String? = _pending.value?.also { _pending.value = null }
}

/**
 * 暂存 AI 摘要页生成的结果文本，供分享页以「虚拟笔记」方式渲染成长图。
 *
 * 只在内存暂存，不落库，避免污染用户的笔记列表；下一次分享会覆盖旧内容。
 */
object AiShareHolder {

    data class Content(val title: String, val markdown: String)

    private val _pending = MutableStateFlow<Content?>(null)
    val pending: StateFlow<Content?> = _pending.asStateFlow()

    fun set(title: String, markdown: String) {
        val trimmed = markdown.trim()
        if (trimmed.isNotEmpty()) {
            _pending.value = Content(title.trim(), trimmed)
        }
    }

    fun clear() {
        _pending.value = null
    }
}
