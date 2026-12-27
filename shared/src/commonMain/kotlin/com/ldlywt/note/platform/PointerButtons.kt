package com.ldlywt.note.platform

import androidx.compose.ui.input.pointer.PointerEvent

/**
 * 指针事件的鼠标按键（阶段 5 跨平台）：jvmCommonMain 里既跑桌面也编进 Android，
 * 而 `PointerEvent.button` / `PointerButton` 只有桌面 Compose 提供（Android 触摸没有按键概念），
 * 所以统一经由这里取，Android 侧恒为 null。
 */
enum class AppPointerButton { Primary, Secondary, Other }

expect fun PointerEvent.appPointerButton(): AppPointerButton?
