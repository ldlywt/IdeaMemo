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
 * 首页统一顶栏（Muse 原版零件）：左悬浮白色圆形菜单键 + 中间灰胶囊三 tab
 * （选中为白色 pill + 黑字，黑色只做选中态）；只有列表 tab 右侧保留
 * 白色圆形搜索 / ⋮，聊天 tab 右侧为白色「薪火」胶囊，AI tab 右侧留空。
 * 同步状态收进 ⋮ 菜单与抽屉；未同步时 ⋮ 右上角带小点提醒。
 * 更多按钮的弹框内容由所在页面通过 [moreMenu] 传入。
 */
@Composable
fun WorkBuddyTopBar(
    selectedTab: Int,
    onOpenDrawer: () -> Unit,
    onSelectTab: (Int) -> Unit,
    onSearch: (() -> Unit)? = null,
    onXinhuo: (() -> Unit)? = null,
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
            .height(68.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 左：悬浮白色圆形菜单键（Muse 原版 circle-btn，柔和投影）
        TopCircleButton(onClick = onOpenDrawer) {
            Icon(
                imageVector = Icons.Rounded.Menu,
                contentDescription = stringResource(R.string.more),
                tint = SaltTheme.colors.text,
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(Modifier.width(12.dp))
        // 中：「聊天 / 列表 / AI」灰胶囊轨道 + 白色选中 pill
        BoxWithConstraints(modifier = Modifier.weight(1f)) {
            val segmentWidth = (maxWidth - density.tabContainerPadding * 2) / 3
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(999.dp))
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
                            elevation = 4.dp,
                            shape = RoundedCornerShape(999.dp),
                            ambientColor = Color.Black.copy(alpha = 0.08f),
                            spotColor = Color.Black.copy(alpha = 0.05f)
                        )
                        .clip(RoundedCornerShape(999.dp))
                        .background(SaltTheme.colors.subBackground)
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

        Spacer(Modifier.width(12.dp))
        // 右：搜索 + ⋮ 仅列表 tab 显示（白色圆形按钮）；聊天 tab 为「薪火」白胶囊
        if (showActions && onSearch != null) {
            TopCircleButton(onClick = onSearch) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = stringResource(R.string.search_hint),
                    tint = SaltTheme.colors.text,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(Modifier.width(8.dp))
        } else if (!showActions && onXinhuo != null) {
            Box(
                modifier = Modifier
                    .height(48.dp)
                    .shadow(
                        elevation = 8.dp,
                        shape = RoundedCornerShape(999.dp),
                        ambientColor = Color.Black.copy(alpha = 0.08f),
                        spotColor = Color.Black.copy(alpha = 0.05f),
                    )
                    .clip(RoundedCornerShape(999.dp))
                    .background(SaltTheme.colors.subBackground)
                    .motionClickable(onClick = onXinhuo)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.hub_pro_badge),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SaltTheme.colors.text,
                    maxLines = 1,
                )
            }
        }

        // 右：更多 ⋮ + 页面弹框（仅列表）；未同步时右上角小点
        if (showActions) Box {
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

/** 分段控件单个选项：选中黑字半粗（白 pill 之上），未选中辅助灰；pill 由上层绘制。 */
@Composable
private fun SegmentTab(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val palette = LocalAppPalette.current
    val textColor by animateColorAsState(
        targetValue = if (selected) SaltTheme.colors.text else SaltTheme.colors.subText,
        animationSpec = tween(Motion.Tab, easing = Motion.StandardEasing),
        label = "tabTextColor",
    )
    Box(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(999.dp))
            .motionClickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            fontSize = 14.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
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
