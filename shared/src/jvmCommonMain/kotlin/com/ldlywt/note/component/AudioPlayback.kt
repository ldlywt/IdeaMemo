package com.ldlywt.note.component

import com.ldlywt.note.ui.theme.AppTheme

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.platform.AudioPlayback
import com.ldlywt.note.platform.getAudioDurationMs
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.utils.formatDuration
import com.ldlywt.note.shared.resources.*
import kotlin.random.Random

/**
 * 录音附件播放条，点击即可播放/暂停。
 */
@Composable
fun AudioPlayerCard(
    attachment: Attachment,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    val duration = remember(attachment.path) { getAudioDurationMs(attachment.path) }
    val isCurrent = AudioPlayback.playingPath == attachment.path
    val position = if (isCurrent) AudioPlayback.positionMs else 0L
    val progress = if (duration > 0L) {
        (position.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val palette = LocalAppPalette.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(AppTheme.colors.background)
            .clickable { AudioPlayback.toggle(attachment.path) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(palette.primary),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isCurrent) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = stringResource(
                    if (isCurrent) Res.string.pause_audio else Res.string.play_audio
                ),
                tint = palette.onStrong,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(Res.string.voice_note),
                    color = AppTheme.colors.text,
                    fontSize = 13.sp,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = if (isCurrent) {
                        "${formatDuration(position)} / ${formatDuration(duration)}"
                    } else {
                        formatDuration(duration)
                    },
                    color = AppTheme.colors.subText,
                    fontSize = 11.sp
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            // 波形条：高度按文件路径确定性生成（同一录音每次一致），已播放部分主题色实色
            val barHeights = remember(attachment.path) {
                val random = Random(attachment.path.hashCode())
                List(28) { 6 + random.nextInt(15) }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp),
                horizontalArrangement = Arrangement.spacedBy(2.5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                barHeights.forEachIndexed { index, barHeight ->
                    val played = isCurrent && index.toFloat() / barHeights.size <= progress
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(barHeight.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(
                                when {
                                    played -> palette.primary
                                    isCurrent -> palette.primary.copy(alpha = 0.18f)
                                    else -> palette.primary.copy(alpha = 0.35f)
                                }
                            )
                    )
                }
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(4.dp))
            trailing()
        }
    }
}
