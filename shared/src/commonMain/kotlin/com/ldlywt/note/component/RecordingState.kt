package com.ldlywt.note.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.MutableState
import com.ldlywt.note.bean.Attachment

/**
 * 录音状态控制器，封装权限申请、开始/取消/完成录音。
 * Android actual 用 MediaRecorder + RECORD_AUDIO 权限；
 * 桌面首版不支持录音（supportsRecording=false，入口隐藏），actual 为空实现。
 */
class AudioRecorderState internal constructor(
    private val recordingState: MutableState<Boolean>,
    private val elapsedState: MutableLongState,
    val start: () -> Unit,
    val cancel: () -> Unit,
    val finish: () -> Unit,
) {
    val isRecording: Boolean
        get() = recordingState.value

    val elapsedMs: Long
        get() = elapsedState.value
}

@Composable
expect fun rememberAudioRecorderState(
    onRecorded: (Attachment) -> Unit,
    onError: () -> Unit = {},
    onPermissionDenied: () -> Unit = onError,
): AudioRecorderState
