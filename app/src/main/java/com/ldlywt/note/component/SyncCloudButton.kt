package com.ldlywt.note.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ldlywt.note.R
import com.ldlywt.note.backup.SyncState
import com.ldlywt.note.ui.motion.Motion
import com.ldlywt.note.ui.motion.MotionEnterKind
import com.ldlywt.note.ui.motion.motionClickable
import com.ldlywt.note.ui.motion.motionEnter
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.moriafly.salt.ui.SaltTheme

/**
 * 首页顶栏云朵同步状态角标：与顶栏其他圆形按钮同规格（柔和阴影，
 * 视觉直径由 [size] 决定，点按热区保持 ≥44dp）。
 * - 未配置：灰色云朵加斜杠；已同步：主题色云朵 + 绿点；
 * - 同步中：旋转的同步图标；冲突/失败：云朵 + 红点。
 * 点击进入双端同步设置页（冲突时在主页已先弹冲突弹窗，这里是入口兜底）。
 */
@Composable
fun SyncCloudButton(
    state: SyncState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
) {
    val palette = LocalAppPalette.current
    val syncing = state is SyncState.Syncing
    // 同步成功变对勾 1.5s 后淡出回云朵
    var wasSyncing by remember { mutableStateOf(false) }
    var showSuccessCheck by remember { mutableStateOf(false) }
    LaunchedEffect(state) {
        if (syncing) {
            wasSyncing = true
            showSuccessCheck = false
        } else if (wasSyncing && state is SyncState.Idle) {
            wasSyncing = false
            showSuccessCheck = true
            kotlinx.coroutines.delay(1500)
            showSuccessCheck = false
        } else {
            wasSyncing = false
        }
    }
    val rotation = if (syncing) {
        val transition = rememberInfiniteTransition(label = "syncRotation")
        val angle by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing)),
            label = "syncAngle",
        )
        angle
    } else {
        0f
    }
    val icon = when {
        showSuccessCheck -> Icons.Outlined.Check
        state is SyncState.NotConfigured -> Icons.Outlined.CloudOff
        state is SyncState.Syncing -> Icons.Outlined.Sync
        else -> Icons.Outlined.Cloud
    }
    val tint = when (state) {
        is SyncState.NotConfigured -> SaltTheme.colors.subText
        is SyncState.Conflict, is SyncState.Failed -> Color(0xFFE5484D)
        else -> palette.primary
    }
    val badgeColor = when (state) {
        is SyncState.Idle -> if (state.lastSyncAt == 0L) null else Color(0xFF30CF79)
        is SyncState.Conflict, is SyncState.Failed -> Color(0xFFE5484D)
        else -> null
    }
    // 外框热区 ≥44dp，内圈为视觉圆（37dp）
    Box(
        modifier = modifier
            .size(maxOf(size, 44.dp))
            .clip(CircleShape)
            .motionClickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box {
            Box(
                modifier = Modifier
                    .size(size)
                    .shadow(
                        elevation = 6.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = 0.08f),
                        spotColor = Color.Black.copy(alpha = 0.06f)
                    )
                    .clip(CircleShape)
                    .background(SaltTheme.colors.subBackground),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = stringResource(R.string.sync_badge_desc),
                    tint = tint,
                    modifier = Modifier
                        .motionEnter(
                            kind = MotionEnterKind.Pop,
                            durationMs = Motion.Chip,
                            enabled = showSuccessCheck,
                        )
                        .size(size * 0.575f)
                        .rotate(rotation)
                )
            }
            if (badgeColor != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-2).dp, y = 2.dp)
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(badgeColor)
                )
            }
        }
    }
}
