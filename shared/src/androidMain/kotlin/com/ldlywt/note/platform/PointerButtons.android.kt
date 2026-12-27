package com.ldlywt.note.platform

import androidx.compose.ui.input.pointer.PointerEvent

/** Android 只有触摸，没有鼠标按键信息，恒返回 null。 */
actual fun PointerEvent.appPointerButton(): AppPointerButton? = null
