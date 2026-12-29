package com.ldlywt.note.ui.motion

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ldlywt.note.R
import com.ldlywt.note.bean.Note
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.moriafly.salt.ui.SaltTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 全局反馈动效宿主：Toast 底部浮起自动收（320ms 弹簧升起）+
 * 删除撤销条从底部浮起（350ms 规格内的升起，停留 5s 可撤销）。
 * 宿主挂在导航根部，任何页面删除 / toast 都走同一套规格；
 * 宿主未挂载时（如悬浮速记独立 Activity）toast 回退系统 Toast。
 */
object MotionFeedbackCenter {
    data class ToastRequest(val id: Long, val text: String)
    data class UndoRequest(val id: Long, val notes: List<Note>, val count: Int)

    private val _toast = MutableStateFlow<ToastRequest?>(null)
    val toast: StateFlow<ToastRequest?> = _toast.asStateFlow()

    private val _undo = MutableStateFlow<UndoRequest?>(null)
    val undo: StateFlow<UndoRequest?> = _undo.asStateFlow()

    @Volatile
    var hostMounted: Boolean = false
        private set

    fun setHostMounted(mounted: Boolean) {
        hostMounted = mounted
    }

    /** @return true 表示已由动效宿主接管，false 需回退系统 Toast。 */
    fun showToast(text: String): Boolean {
        if (!hostMounted || text.isBlank()) return false
        _toast.value = ToastRequest(System.nanoTime(), text)
        return true
    }

    fun dismissToast(id: Long) {
        if (_toast.value?.id == id) _toast.value = null
    }

    /** 删除后调用：撤销条浮起，点「撤销」恢复这些笔记。 */
    fun showUndo(notes: List<Note>) {
        if (notes.isEmpty()) return
        _undo.value = UndoRequest(System.nanoTime(), notes, notes.size)
    }

    fun dismissUndo(id: Long) {
        if (_undo.value?.id == id) _undo.value = null
    }
}

@Composable
fun MotionFeedbackHost(
    onUndoRestore: (List<Note>) -> Unit,
    modifier: Modifier = Modifier,
) {
    DisposableEffect(Unit) {
        MotionFeedbackCenter.setHostMounted(true)
        onDispose { MotionFeedbackCenter.setHostMounted(false) }
    }
    val toast by MotionFeedbackCenter.toast.collectAsState()
    val undo by MotionFeedbackCenter.undo.collectAsState()
    val palette = LocalAppPalette.current

    LaunchedEffect(toast?.id) {
        val current = toast ?: return@LaunchedEffect
        delay(2200)
        MotionFeedbackCenter.dismissToast(current.id)
    }
    LaunchedEffect(undo?.id) {
        val current = undo ?: return@LaunchedEffect
        delay(5000)
        MotionFeedbackCenter.dismissUndo(current.id)
    }

    Box(modifier = modifier.fillMaxSize()) {
        // 撤销条优先于 Toast 展示（同一时刻只出现一条底部反馈）
        AnimatedVisibility(
            visible = undo != null,
            enter = sheetEnterTransition(),
            exit = sheetExitTransition(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 84.dp),
        ) {
            val request = undo
            if (request != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(2.dp, RoundedCornerShape(16.dp), clip = false)
                        .clip(RoundedCornerShape(16.dp))
                        .background(SaltTheme.colors.text)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (request.count > 1) {
                            stringResource(R.string.motion_deleted_count, request.count)
                        } else {
                            stringResource(R.string.motion_deleted)
                        },
                        color = SaltTheme.colors.background,
                        fontSize = 14.sp,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.motion_undo),
                        color = palette.primary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                onUndoRestore(request.notes)
                                MotionFeedbackCenter.dismissUndo(request.id)
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }
        AnimatedVisibility(
            visible = toast != null && undo == null,
            enter = sheetEnterTransition(),
            exit = sheetExitTransition(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 96.dp),
        ) {
            val request = toast
            if (request != null) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 340.dp)
                        .shadow(2.dp, RoundedCornerShape(12.dp), clip = false)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.82f))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = request.text,
                        color = Color.White,
                        fontSize = 13.5.sp,
                    )
                }
            }
        }
    }
}
