package com.ldlywt.note.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.ldlywt.note.bean.Attachment

/** 桌面首版不支持录音：入口已按 supportsRecording 隐藏，此处为空实现兜底。 */
@Composable
actual fun rememberAudioRecorderState(
    onRecorded: (Attachment) -> Unit,
    onError: () -> Unit,
    onPermissionDenied: () -> Unit,
): AudioRecorderState {
    val recordingState = remember { mutableStateOf(false) }
    val elapsedState = remember { mutableLongStateOf(0L) }
    return remember {
        AudioRecorderState(
            recordingState = recordingState,
            elapsedState = elapsedState,
            start = { onError() },
            cancel = {},
            finish = {},
        )
    }
}
