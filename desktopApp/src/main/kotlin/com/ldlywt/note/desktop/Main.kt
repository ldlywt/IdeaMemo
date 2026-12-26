package com.ldlywt.note.desktop

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.ldlywt.note.shared.SharedInfo
import com.ldlywt.note.shared.SharedPlaceholder

fun main() = application {
    val state = rememberWindowState(size = DpSize(1100.dp, 750.dp))
    Window(
        onCloseRequest = ::exitApplication,
        state = state,
        title = SharedInfo.APP_NAME,
    ) {
        SharedPlaceholder()
    }
}
