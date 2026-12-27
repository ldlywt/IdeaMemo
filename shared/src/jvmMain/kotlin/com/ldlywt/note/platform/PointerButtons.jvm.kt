package com.ldlywt.note.platform

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerEvent

@OptIn(ExperimentalComposeUiApi::class)
actual fun PointerEvent.appPointerButton(): AppPointerButton? =
    when (button) {
        PointerButton.Primary -> AppPointerButton.Primary
        PointerButton.Secondary -> AppPointerButton.Secondary
        null -> null
        else -> AppPointerButton.Other
    }
