package com.ldlywt.note.component

import com.ldlywt.note.ui.theme.AppTheme

import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PIconButton(
    modifier: Modifier = Modifier,
    containerModifier: Modifier = Modifier,
    imageVector: ImageVector,
    contentDescription: String?,
    tint: Color = AppTheme.colors.text,
    showBadge: Boolean = false,
    badgeColor: Color = AppTheme.colors.stroke,
    isHaptic: Boolean? = false,
    isSound: Boolean? = false,
    onClick: () -> Unit = {},
) {
    val haptic = LocalHapticFeedback.current

    IconButton(
        modifier = containerModifier,
        onClick = {
            // 阶段 4：触感改 CMP LocalHapticFeedback；isSound 系统点击音无跨平台
            // 等价物，桌面/Android 均不再播放（原调用点默认关闭）。
            if (isHaptic == true) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
    ) {
        if (showBadge) {
            BadgedBox(
                badge = {
                    Badge(
                        modifier =
                        Modifier
                            .size(8.dp)
                            .offset(x = (-1).dp, y = 0.dp)
                            .clip(CircleShape),
                        containerColor = badgeColor,
                    )
                },
            ) {
                Icon(
                    modifier = modifier,
                    imageVector = imageVector,
                    contentDescription = contentDescription,
                    tint = tint,
                )
            }
        } else {
            Icon(
                modifier = modifier,
                imageVector = imageVector,
                contentDescription = contentDescription,
                tint = tint,
            )
        }
    }
}
