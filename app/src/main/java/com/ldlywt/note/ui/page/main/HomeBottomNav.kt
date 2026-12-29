package com.ldlywt.note.ui.page.main

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ldlywt.note.R
import com.ldlywt.note.component.LineIcon
import com.ldlywt.note.component.LineIconKind
import com.ldlywt.note.ui.motion.motionClickable
import com.ldlywt.note.component.themeBackground
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.ui.theme.LocalThemeTokens
import com.moriafly.salt.ui.SaltTheme

/**
 * 底部导航（设计稿）：聊天 / 列表 / AI / 数据同步四个图标横贯底栏、没有文字。
 * 设置里关掉聊天页后只剩列表 / AI / 数据同步三个图标（tab 编号不变：1/2/3）。
 * 主题色浅底胶囊在图标之间滑动（420ms、轻微过冲），选中图标变主题色，
 * 极简图标形状/线宽不变（AI 星芒常驻实心）；图标自身弹跳（scale .78 → 1.16 → 1），AI 星光旋转缩放，
 * 同步箭头转 180°，同步进行中持续旋转。
 */
@Composable
fun HomeBottomNav(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    showChatTab: Boolean = true,
    syncing: Boolean = false,
    showSyncDot: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val palette = LocalAppPalette.current
    val themeTokens = LocalThemeTokens.current
    // tab 编号固定（0聊天/1列表/2AI/3同步），隐藏聊天时只少渲染一项
    val items = buildList {
        if (showChatTab) add(Triple(0, LineIconKind.Chat, R.string.home_tab_chat))
        add(Triple(1, LineIconKind.List, R.string.home_tab_list))
        add(Triple(2, LineIconKind.Ai, R.string.home_tab_ai))
        add(Triple(3, LineIconKind.Sync, R.string.home_tab_sync))
    }
    val selectedIndex = items.indexOfFirst { it.first == selectedTab }.coerceAtLeast(0)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .themeBackground()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        val itemWidth = maxWidth / items.size
        val pillWidth = 60.dp
        fun pillOffset(index: Int): Dp =
            itemWidth * index.coerceIn(0, items.lastIndex) + (itemWidth - pillWidth) / 2

        val pillAnimatable = remember(itemWidth, showChatTab) {
            Animatable(
                pillOffset(BottomNavMemory.lastIndex ?: selectedIndex),
                Dp.VectorConverter,
            )
        }
        LaunchedEffect(selectedIndex, itemWidth, showChatTab) {
            pillAnimatable.animateTo(
                pillOffset(selectedIndex),
                tween(420, easing = CubicBezierEasing(0.34f, 1.3f, 0.4f, 1f)),
            )
            BottomNavMemory.lastIndex = selectedIndex
        }
        // 主题色选中胶囊：跟随选中图标滑动
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = pillAnimatable.value)
                .width(pillWidth)
                .height(44.dp)
                .clip(RoundedCornerShape(themeTokens.buttonCorner))
                .background(themeTokens.selectedPill),
        )
        Row(modifier = Modifier.fillMaxWidth()) {
            items.forEach { (tab, kind, labelRes) ->
                BottomNavItem(
                    kind = kind,
                    label = stringResource(labelRes),
                    selected = selectedTab == tab,
                    syncing = syncing && kind == LineIconKind.Sync,
                    showDot = showSyncDot && kind == LineIconKind.Sync,
                    modifier = Modifier.width(itemWidth),
                    onClick = { onSelectTab(tab) },
                )
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    kind: LineIconKind,
    label: String,
    selected: Boolean,
    syncing: Boolean,
    showDot: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val palette = LocalAppPalette.current
    val color by animateColorAsState(
        targetValue = if (selected) palette.strong
        else SaltTheme.colors.subText.copy(alpha = 0.55f),
        animationSpec = tween(250),
        label = "bottomNavColor",
    )
    // 图标自身动效：选中时弹跳 / 旋转缩放 / 转半圈（设计稿参数）
    val scale = remember { Animatable(1f) }
    val rotation = remember { Animatable(0f) }
    LaunchedEffect(selected) {
        if (!selected) return@LaunchedEffect
        when (kind) {
            LineIconKind.Sync -> rotation.animateTo(
                rotation.value + 180f,
                tween(550, easing = CubicBezierEasing(0.32f, 0.72f, 0.24f, 1f)),
            )
            LineIconKind.Ai -> {
                rotation.snapTo(-14f)
                scale.snapTo(0.7f)
                scale.animateTo(1f, keyframes {
                    durationMillis = 500
                    1.2f at 275 using CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)
                    1f at 500
                })
                rotation.animateTo(0f, tween(500, easing = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)))
            }
            else -> {
                scale.snapTo(0.78f)
                scale.animateTo(1f, keyframes {
                    durationMillis = 420
                    1.16f at 231 using CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)
                    1f at 420
                })
            }
        }
    }
    // 同步进行中：同步图标持续旋转，停下时回到正位
    val spin = remember { Animatable(0f) }
    LaunchedEffect(syncing) {
        if (syncing) {
            while (true) {
                spin.animateTo(spin.value + 360f, tween(1000, easing = LinearEasing))
            }
        } else {
            spin.snapTo(0f)
        }
    }
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(LocalThemeTokens.current.buttonCorner))
            .semantics {
                contentDescription = label
                role = Role.Tab
                this.selected = selected
            }
            .motionClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(contentAlignment = Alignment.Center) {
            LineIcon(
                kind = kind,
                color = color,
                filled = selected,
                modifier = Modifier
                    .size(27.dp)
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                        rotationZ = rotation.value + spin.value
                    },
            )
            if (showDot) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 5.dp, y = (-3).dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(palette.primary)
                        .border(2.dp, SaltTheme.colors.background, CircleShape),
                )
            }
        }
    }
}

/** 跨页重组时保留胶囊上一位置，保证滑动连续。 */
private object BottomNavMemory {
    var lastIndex: Int? = null
}
