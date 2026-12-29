package com.ldlywt.note.ui.page.main

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
 * 首页统一顶栏（设计稿 A 单行顶栏）：一条平面、无白色圆圈浮岛。
 * 左菜单 / 中「聊天·列表·AI」分段控件（204dp）；只有列表 tab 右侧保留搜索 / ⋮，
 * 聊天与 AI tab 不显示（右侧留等宽占位，分段位置不跳动）。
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
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 左：侧边栏菜单（无底色圆圈，40dp 热区 / 23dp 图标）
        TopPlainButton(onClick = onOpenDrawer) {
            Icon(
                imageVector = Icons.Rounded.Menu,
                contentDescription = stringResource(R.string.more),
                tint = SaltTheme.colors.text,
                modifier = Modifier.size(23.dp)
            )
        }

        // 中：「聊天 / 列表 / AI」分段控件，视觉中心
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.Center
        ) {
            Box(contentAlignment = Alignment.Center) {
                // 轨道：主题色浅轨全圆角，高 42dp（热区由分段行撑到 44dp）
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .padding(
                            vertical = ((density.tabTouchHeight - density.tabPillHeight) / 2)
                                .coerceAtLeast(0.dp)
                        )
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.track)
                )
                // 选中滑块：白底（深色为卡片色）+ 轻阴影，240ms 滑动；
                // 三个 Tab 共用同一条顶栏时滑块连续移动，跨页重组时从上一位置滑来
                val pillAnimatable = remember {
                    Animatable(
                        density.tabContainerPadding +
                            density.tabSegmentWidth * (TabPillMemory.lastTab ?: selectedTab).coerceIn(0, 2),
                        androidx.compose.ui.unit.Dp.VectorConverter,
                    )
                }
                LaunchedEffect(selectedTab) {
                    pillAnimatable.animateTo(
                        density.tabContainerPadding +
                            density.tabSegmentWidth * selectedTab.coerceIn(0, 2),
                        tween(240, easing = Motion.StandardEasing),
                    )
                    TabPillMemory.lastTab = selectedTab
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset(x = pillAnimatable.value)
                        .width(density.tabSegmentWidth)
                        .height(density.tabPillHeight - density.tabContainerPadding * 2)
                        .shadow(
                            elevation = 3.dp,
                            shape = RoundedCornerShape(999.dp),
                            ambientColor = Color.Black.copy(alpha = 0.10f),
                            spotColor = Color.Black.copy(alpha = 0.08f)
                        )
                        .clip(RoundedCornerShape(999.dp))
                        .background(SaltTheme.colors.subBackground)
                )
                Row(
                    modifier = Modifier.padding(horizontal = density.tabContainerPadding),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SegmentTab(
                        text = stringResource(R.string.home_tab_chat),
                        selected = selectedTab == 0,
                        onClick = { onSelectTab(0) }
                    )
                    SegmentTab(
                        text = stringResource(R.string.home_tab_list),
                        selected = selectedTab == 1,
                        onClick = { onSelectTab(1) }
                    )
                    SegmentTab(
                        text = stringResource(R.string.home_tab_ai),
                        selected = selectedTab == 2,
                        onClick = { onSelectTab(2) }
                    )
                }
            }
        }

        // 右：搜索 + ⋮ 仅列表 tab 显示；聊天/AI 留等宽占位，分段不跳位
        if (!showActions) {
            Box(modifier = Modifier.width(80.dp))
        }
        if (showActions && onSearch != null) {
            TopPlainButton(onClick = onSearch) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = stringResource(R.string.search_hint),
                    tint = SaltTheme.colors.text,
                    modifier = Modifier.size(23.dp)
                )
            }
        }

        // 右：更多 ⋮ + 页面弹框；未同步时右上角主题色小点
        if (showActions) Box {
            TopPlainButton(onClick = { moreExpanded = true }) {
                Box(contentAlignment = Alignment.Center) {
                    MoreDotsIcon(
                        color = SaltTheme.colors.text,
                        modifier = Modifier.size(23.dp)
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

/** 顶栏平面图标按钮：40dp 热区、无底色，按下浅灰圆形水波纹由 motionClickable 提供。 */
@Composable
private fun TopPlainButton(
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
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
    onClick: () -> Unit,
) {
    val palette = LocalAppPalette.current
    val density = LocalDensityTokens.current
    val textColor by animateColorAsState(
        targetValue = if (selected) palette.primary else SaltTheme.colors.subText,
        animationSpec = tween(240, easing = Motion.StandardEasing),
        label = "tabTextColor",
    )
    Box(
        modifier = Modifier
            .width(density.tabSegmentWidth)
            .height(density.tabTouchHeight)
            .clip(RoundedCornerShape(999.dp))
            .motionClickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            fontSize = 15.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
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
