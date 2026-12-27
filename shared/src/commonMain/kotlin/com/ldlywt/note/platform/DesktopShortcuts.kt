package com.ldlywt.note.platform

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

/**
 * 桌面键盘快捷键：desktopApp 窗口层捕获后经总线分发。
 * SAVE 由右栏嵌入编辑页消费；QUICK_FIND（Ctrl+K 快速查找）与
 * NEXT/PREV/DELETE 由 DesktopShell 消费
 * （文本框聚焦时方向键/Delete 被输入框消费，不会到达窗口层，见 Main.kt）。
 */
enum class DesktopShortcut {
    NEW_NOTE, SEARCH, QUICK_FIND, ESCAPE, SAVE, NEXT_NOTE, PREV_NOTE, DELETE_NOTE
}

object DesktopShortcutBus {
    private val _events = MutableSharedFlow<DesktopShortcut>(extraBufferCapacity = 8)
    val events: SharedFlow<DesktopShortcut> = _events

    fun emit(shortcut: DesktopShortcut) {
        _events.tryEmit(shortcut)
    }
}
