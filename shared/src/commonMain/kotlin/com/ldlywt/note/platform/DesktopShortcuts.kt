package com.ldlywt.note.platform

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

/** 桌面键盘快捷键（阶段 5b）：desktopApp 窗口层捕获后经总线分发。 */
enum class DesktopShortcut { NEW_NOTE, SEARCH, ESCAPE }

object DesktopShortcutBus {
    private val _events = MutableSharedFlow<DesktopShortcut>(extraBufferCapacity = 8)
    val events: SharedFlow<DesktopShortcut> = _events

    fun emit(shortcut: DesktopShortcut) {
        _events.tryEmit(shortcut)
    }
}
