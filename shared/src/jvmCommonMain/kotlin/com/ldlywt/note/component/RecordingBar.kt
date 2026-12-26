package com.ldlywt.note.component

import com.ldlywt.note.ui.theme.AppTheme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ldlywt.note.utils.formatDuration
import com.ldlywt.note.shared.resources.*
import kotlin.math.sin

/**
 * 与底部输入卡片同款圆角投影录音卡片：脉动红点 + 计时 + 动态声波 + 取消/完成。
 */
@Composable
fun RecordingBar(
    elapsedMs: Long,
    modifier: Modifier = Modifier,
    onCancel: () -> Unit,
    onFinish: () -> Unit,
) {
    val transition = rememberInfiniteTransition(label = "recording_dot")
    val dotAlpha by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot_alpha"
    )

    val cardShape = RoundedCornerShape(24.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 14.dp, bottom = 10.dp)
    ) {
        // 与输入卡片一致的柔和外扩阴影
        Box(
            modifier = Modifier
                .matchParentSize()
                .blur(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 10.dp, bottom = 14.dp)
                    .clip(cardShape)
                    .background(Color.Black.copy(alpha = 0.42f))
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 12.dp,
                    shape = cardShape,
                    ambientColor = Color.Black.copy(alpha = 0.20f),
                    spotColor = Color.Black.copy(alpha = 0.16f)
                )
                .clip(cardShape)
                .background(AppTheme.colors.subBackground)
                .border(
                    width = 0.6.dp,
                    color = AppTheme.colors.subText.copy(alpha = 0.06f),
                    shape = cardShape
                )
                .padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE53935).copy(alpha = dotAlpha))
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = formatDuration(elapsedMs),
                color = AppTheme.colors.text,
                fontSize = 15.sp,
                fontFamily = FontFamily.Monospace
            )
            Spacer(modifier = Modifier.width(12.dp))
            RecordingWaveform(
                modifier = Modifier
                    .weight(1f)
                    .height(26.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(AppTheme.colors.subText.copy(alpha = 0.10f))
                    .clickable(onClick = onCancel),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(Res.string.record_cancel),
                    tint = AppTheme.colors.text,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(AppTheme.colors.text)
                    .clickable(onClick = onFinish),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = stringResource(Res.string.record_finish),
                    tint = AppTheme.colors.background,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun RecordingWaveform(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "recording_wave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    val color = AppTheme.colors.text

    Canvas(modifier = modifier) {
        val barCount = 20
        val gap = size.width / (barCount * 2f)
        val barWidth = gap
        val centerY = size.height / 2f
        val maxBarHeight = size.height * 0.88f
        repeat(barCount) { index ->
            val wave = (sin(phase + index * 0.55f) + 1f) / 2f
            val barHeight = (maxBarHeight * (0.18f + 0.82f * wave)).coerceAtMost(size.height)
            val left = index * (barWidth + gap)
            drawRoundRect(
                color = color.copy(alpha = 0.35f + 0.55f * wave),
                topLeft = Offset(left, centerY - barHeight / 2f),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}
