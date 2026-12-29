package com.ldlywt.note.ui.page.main

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ldlywt.note.R
import com.ldlywt.note.ui.motion.Motion
import com.ldlywt.note.ui.motion.motionClickable
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.moriafly.salt.ui.SaltTheme

/**
 * 首页统一顶栏（全 APP 重新设计单行顶栏）：左菜单 + 三 tab 软底轨道（12dp 圆角、
 * 主题色滑块 8dp 圆角弹性滑动）；只有列表 tab 右侧保留搜索 / ⋮，
 * 聊天与 AI tab 右侧留空呼吸。
 * 同步状态不再常驻顶栏，移入 ⋮ 分组菜单与抽屉同步卡；
 * 未同步（未配置/失败/冲突）时 ⋮ 右上角带主题色小点提醒。
 * 更多按钮的弹框内容由所在页面通过 [moreMenu] 传入。
 */
@Composable
fun WorkBuddyTopBar(
    selectedTab: Int,
    onOpenDrawer: () -> Unit,
    onSelectTab: (Int) -> Unit,
    onSearch: (() -> Unit)? = null,
    showActions: Boolean = true,
    showMoreDot: Boolean = false,
    moreMenu: @Composable (expanded: Boolean, onDismissRequest: () -> Unit) -> Unit,
) {
    var moreExpanded by remember { mutableStateOf(false) }
    val density = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SaltTheme.colors.background)
            .statusBarsPadding()
            .height(56.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 左：侧边栏菜单（无底色圆圈，40dp 热区 / 23dp 图标）
        TopPlainButton(onClick = onOpenDrawer) {
            Icon(
                imageVector = Icons.Rounded.Menu,
                contentDescription = stringResource(R.string.more),
                tint = SaltTheme.colors.text,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(Modifier.width(8.dp))
        // 中：「聊天 / 列表 / AI」软底轨道 + 主题色滑块（设计稿 tabs）
        BoxWithConstraints(modifier = Modifier.weight(1f)) {
            val segmentWidth = (maxWidth - density.tabContainerPadding * 2) / 3
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.soft)
                    .padding(density.tabContainerPadding),
            ) {
                val pillAnimatable = remember(segmentWidth) {
                    Animatable(
                        segmentWidth * (TabPillMemory.lastTab ?: selectedTab).coerceIn(0, 2),
                        androidx.compose.ui.unit.Dp.VectorConverter,
                    )
                }
                LaunchedEffect(selectedTab, segmentWidth) {
                    pillAnimatable.animateTo(
                        segmentWidth * selectedTab.coerceIn(0, 2),
                        tween(Motion.Tab, easing = Motion.EaseOut),
                    )
                    TabPillMemory.lastTab = selectedTab
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset(x = pillAnimatable.value)
                        .width(segmentWidth)
                        .height(36.dp)
                        .shadow(
                            elevation = 1.dp,
                            shape = RoundedCornerShape(8.dp),
                            ambientColor = Color.Black.copy(alpha = 0.10f),
                            spotColor = Color.Black.copy(alpha = 0.08f)
                        )
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.strong)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SegmentTab(
                        text = stringResource(R.string.home_tab_chat),
                        selected = selectedTab == 0,
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectTab(0) }
                    )
                    SegmentTab(
                        text = stringResource(R.string.home_tab_list),
                        selected = selectedTab == 1,
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectTab(1) }
                    )
                    SegmentTab(
                        text = stringResource(R.string.home_tab_ai),
                        selected = selectedTab == 2,
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectTab(2) }
                    )
                }
            }
        }

        // 右：搜索 + ⋮ 仅列表 tab 显示；聊天/AI 右侧留空（设计稿呼吸感）
        if (showActions && onSearch != null) {
            TopPlainButton(onClick = onSearch) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = stringResource(R.string.search_hint),
                    tint = SaltTheme.colors.text,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // 右：更多 ⋮ + 页面弹框；未同步时右上角主题色小点
        if (showActions) Box {
            TopPlainButton(onClick = { moreExpanded = true }) {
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
                                .border(2.dp, SaltTheme.colors.background, CircleShape)
                        )
                    }
                }
            }
            moreMenu(moreExpanded) { moreExpanded = false }
        }
    }
}

/** 顶栏平面图标按钮：44dp 热区、8dp 圆角、无底色（设计稿 iconbtn）。 */
@Composable
private fun TopPlainButton(
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(8.dp))
            .motionClickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

/** 分段控件单个选项：选中主题色加粗，未选中次级文字色；滑块由上层绘制。 */
@Composable
private fun SegmentTab(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val palette = LocalAppPalette.current
    val textColor by animateColorAsState(
        targetValue = if (selected) palette.onStrong else SaltTheme.colors.subText,
        animationSpec = tween(Motion.Tab, easing = Motion.StandardEasing),
        label = "tabTextColor",
    )
    Box(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(8.dp))
            .motionClickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = textColor
        )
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

/** 跨页顶栏重组时保留滑块上一位置，保证滑动连续。 */
private object TabPillMemory {
    var lastTab: Int? = null
}
