package com.ldlywt.note.ui.page.main

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ldlywt.note.component.LineIcon
import com.ldlywt.note.component.LineIconKind
import com.ldlywt.note.ui.motion.Motion
import com.ldlywt.note.ui.motion.motionClickable
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.moriafly.salt.ui.SaltTheme

/**
 * 首页统一顶栏（底部导航设计稿）：左悬浮白色圆形汉堡键（打开侧边栏），
 * 中间居中标题随底栏 tab 切换（淡换），右侧只在列表页出现
 * 白色圆形搜索 / ⋮——搜索只放右上角，列表内容区不再加搜索胶囊。
 * 聊天页右侧放双流程模式胶囊（[trailing]，本地模式 / AI·通道名）；
 * AI / 数据同步页右侧留空，标题保持居中。
 * 更多按钮的弹框内容由所在页面通过 [moreMenu] 传入。
 */
@Composable
fun WorkBuddyTopBar(
    title: String,
    onOpenDrawer: () -> Unit,
    onSearch: (() -> Unit)? = null,
    showActions: Boolean = true,
    showMore: Boolean = showActions,
    showMoreDot: Boolean = false,
    // 滚动让位：内容滚动时顶栏只收紧上下 padding（按钮 48dp 不变），给内容区让高
    compact: Boolean = false,
    // 右上角自定义槽位（聊天页模式胶囊）；非空时替代右侧占位
    trailing: (@Composable () -> Unit)? = null,
    moreMenu: @Composable (expanded: Boolean, onDismissRequest: () -> Unit) -> Unit,
) {
    var moreExpanded by remember { mutableStateOf(false) }
    val palette = LocalAppPalette.current
    // 切 tab（标题变化）时顶栏高度瞬时到位：上一页滚动收紧的 56dp 切到 AI/同步
    // 变回 68dp，若动画过渡会把切入页内容整段顶下去跳一下；页内滚动收紧仍平滑动画。
    var prevTitle by remember { mutableStateOf(title) }
    val titleChanged = prevTitle != title
    androidx.compose.runtime.SideEffect { prevTitle = title }
    val barHeight by animateDpAsState(
        targetValue = if (compact) 56.dp else 68.dp,
        animationSpec = if (titleChanged) tween(0)
        else tween(Motion.Panel, easing = Motion.EaseOut),
        label = "topBarCompactHeight",
    )
    // 标题绝对居中（issue #89）：用 Box 叠层，标题按整栏宽度居中，
    // 不被右侧搜索/更多按钮或模式胶囊挤偏；左右按钮各自贴边。
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(SaltTheme.colors.background)
            .statusBarsPadding()
            .height(barHeight)
            .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 左：悬浮白色圆形汉堡键（统一线条图标，柔和投影）
        TopCircleButton(onClick = onOpenDrawer) {
            LineIcon(
                kind = LineIconKind.Menu,
                color = SaltTheme.colors.text,
                modifier = Modifier.size(22.dp),
            )
        }

        Spacer(Modifier.weight(1f))

        // 右：搜索只在列表页右上角；⋮ 同理（AI 独立页可单独开启）
        if (showActions && onSearch != null) {
            TopCircleButton(onClick = onSearch) {
                LineIcon(
                    kind = LineIconKind.Search,
                    color = SaltTheme.colors.text,
                    modifier = Modifier.size(21.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
        }
        if (showMore) {
            Box {
                TopCircleButton(onClick = { moreExpanded = true }) {
                    Box(contentAlignment = Alignment.Center) {
                        MoreDotsIcon(
                            color = SaltTheme.colors.text,
                            modifier = Modifier.size(20.dp)
                        )
                        if (showMoreDot) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 7.dp, y = (-7).dp)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(palette.primary)
                                    .border(2.dp, SaltTheme.colors.subBackground, CircleShape)
                            )
                        }
                    }
                }
                moreMenu(moreExpanded) { moreExpanded = false }
            }
        }
        if (trailing != null) {
            trailing()
        }
      }
      // 居中标题层：整栏居中，切 tab 时只淡换不上下滑（与 tab 内容无位移淡入一致，
      // 避免标题跳动）；左右留白避开按钮区
      AnimatedContent(
            targetState = title,
            transitionSpec = {
                fadeIn(tween(220, easing = Motion.EaseOut)) togetherWith
                    fadeOut(tween(160, easing = Motion.EaseOut))
            },
            label = "topBarTitle",
            modifier = Modifier.align(Alignment.Center).padding(horizontal = 64.dp),
        ) { text ->
            Text(
                text = text,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = SaltTheme.colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** 顶栏悬浮白色圆形按钮：48dp、白底、柔和投影（Muse 原版 circle-btn）。 */
@Composable
private fun TopCircleButton(
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .shadow(
                elevation = 8.dp,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = 0.08f),
                spotColor = Color.Black.copy(alpha = 0.05f),
            )
            .clip(CircleShape)
            .background(SaltTheme.colors.subBackground)
            .motionClickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

/** 「更多」图标：三枚竖排圆点（⋮）。 */
@Composable
fun MoreDotsIcon(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier) {
        val radius = size.minDimension * 0.085f
        val cx = size.width / 2f
        val cy = size.height / 2f
        val gap = size.minDimension * 0.30f
        drawCircle(color = color, radius = radius, center = Offset(cx, cy - gap))
        drawCircle(color = color, radius = radius, center = Offset(cx, cy))
        drawCircle(color = color, radius = radius, center = Offset(cx, cy + gap))
    }
}
