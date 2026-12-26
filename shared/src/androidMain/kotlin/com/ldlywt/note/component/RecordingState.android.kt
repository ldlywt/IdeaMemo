package com.ldlywt.note.component

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.platform.AudioPlayback
import com.ldlywt.note.utils.AudioRecorder
import kotlinx.coroutines.delay

@Composable
actual fun rememberAudioRecorderState(
    onRecorded: (Attachment) -> Unit,
    onError: () -> Unit,
    onPermissionDenied: () -> Unit,
): AudioRecorderState {
    val context = LocalContext.current
    val recorder = remember(context) { AudioRecorder(context) }
    val recordingState = remember { mutableStateOf(false) }
    val elapsedState = remember { mutableLongStateOf(0L) }
    val currentOnRecorded by rememberUpdatedState(onRecorded)
    val currentOnError by rememberUpdatedState(onError)
    val currentOnPermissionDenied by rememberUpdatedState(onPermissionDenied)

    fun startRecording() {
        // 录音前先停止正在播放的音频，避免把外放声音录进去
        AudioPlayback.stop()
        if (recorder.start()) {
            recordingState.value = true
            elapsedState.longValue = 0L
        } else {
            currentOnError()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startRecording() else currentOnPermissionDenied()
    }

    LaunchedEffect(recordingState.value) {
        while (recordingState.value) {
            elapsedState.longValue = recorder.elapsedMs
            delay(100L)
        }
    }

    DisposableEffect(recorder) {
        onDispose {
            recorder.cancel()
            recordingState.value = false
            elapsedState.longValue = 0L
        }
    }

    return remember(recorder) {
        AudioRecorderState(
            recordingState = recordingState,
            elapsedState = elapsedState,
            start = {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) {
                    startRecording()
                } else {
                    permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            },
            cancel = {
                recorder.cancel()
                recordingState.value = false
                elapsedState.longValue = 0L
            },
            finish = {
                val attachment = recorder.stop()
                recordingState.value = false
                elapsedState.longValue = 0L
                if (attachment != null) {
                    currentOnRecorded(attachment)
                } else {
                    currentOnError()
                }
            }
        )
    }
}
