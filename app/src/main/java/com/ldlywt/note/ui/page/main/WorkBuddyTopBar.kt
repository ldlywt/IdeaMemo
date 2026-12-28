package com.ldlywt.note.ui.page.main

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ldlywt.note.R
import com.ldlywt.note.backup.SyncState
import com.ldlywt.note.component.SyncCloudButton
import com.ldlywt.note.ui.motion.Motion
import com.ldlywt.note.ui.motion.motionClickable
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.moriafly.salt.ui.SaltTheme

/**
 * 参考图风格顶部栏：左圆形菜单按钮 + 中间「聊天 / 列表 / AI」三段胶囊 + 右圆形搜索（可选）/ 更多按钮。
 * [selectedTab]：0 聊天 / 1 列表 / 2 AI（mask 分支聊天式首页三 tab）。
 * 更多按钮的弹框内容由所在页面通过 [moreMenu] 传入（不同页面内容不同）；
 * [onSearch] 为空时不展示搜索按钮（如 AI 页）。
 * [syncState] 非空时在搜索左侧展示云朵同步状态角标，点击走 [onSyncClick] 进同步设置页。
 */
@Composable
fun WorkBuddyTopBar(
    selectedTab: Int,
    onOpenDrawer: () -> Unit,
    onSelectTab: (Int) -> Unit,
    onSearch: (() -> Unit)? = null,
    syncState: SyncState? = null,
    onSyncClick: (() -> Unit)? = null,
    moreMenu: @Composable (expanded: Boolean, onDismissRequest: () -> Unit) -> Unit,
) {
    var moreExpanded by remember { mutableStateOf(false) }
    val density = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = density.sectionGap, vertical = density.topBarPaddingV),
        horizontalArrangement = Arrangement.spacedBy(density.spaceXs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 左：侧边栏菜单圆形按钮
        TopCircleButton(onClick = onOpenDrawer) {
            Icon(
                imageVector = Icons.Rounded.Menu,
                contentDescription = stringResource(R.string.more),
                tint = SaltTheme.colors.text,
                modifier = Modifier.size(density.iconGlyph + 2.dp)
            )
        }

        // 中：「聊天 / 列表 / AI」三段胶囊
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.Center
        ) {
            // 胶囊视觉高约 42dp，分段热区高保持 ≥44dp：
            // 背景层按视觉高居中绘制，分段行本身撑满热区高
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .padding(
                            vertical = ((density.tabTouchHeight - density.tabPillHeight) / 2)
                                .coerceAtLeast(0.dp)
                        )
                        .shadow(
                            elevation = 6.dp,
                            shape = RoundedCornerShape(26.dp),
                            ambientColor = Color.Black.copy(alpha = 0.08f),
                            spotColor = Color.Black.copy(alpha = 0.06f)
                        )
                        .clip(RoundedCornerShape(26.dp))
                        .background(SaltTheme.colors.subBackground)
                )
                // 选中胶囊弹性滑动（动效设计：320ms 弹簧 stiffness 500 · ζ0.80），
                // 在三段之间连续移动，而不是各段背景硬切
                // 三个 Tab 各自持有顶栏，切换时顶栏重组：记住上一个 Tab，
                // 新顶栏的胶囊从旧位置弹性滑到新位置（320ms 弹簧 500·ζ0.80）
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
                        Motion.tabSpring(),
                    )
                    TabPillMemory.lastTab = selectedTab
                }
                val pillOffset = pillAnimatable.value
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset(x = pillOffset)
                        .width(density.tabSegmentWidth)
                        .height(density.tabPillHeight - density.tabContainerPadding * 2)
                        .clip(RoundedCornerShape(density.groupCardCorner + 2.dp))
                        .background(palette.soft)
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

        // 右：云朵同步状态角标（页面提供状态时展示）
        if (syncState != null && onSyncClick != null) {
            SyncCloudButton(state = syncState, onClick = onSyncClick, size = density.topCircleButton)
        }

        // 右：搜索圆形按钮（页面提供回调时展示）
        if (onSearch != null) {
            TopCircleButton(onClick = onSearch) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = stringResource(R.string.search_hint),
                    tint = SaltTheme.colors.text,
                    modifier = Modifier.size(density.iconGlyph + 1.dp)
                )
            }
        }

        // 右：更多按钮 + 页面各自弹框
        Box {
            TopCircleButton(onClick = { moreExpanded = true }) {
                MoreDotsIcon(
                    color = SaltTheme.colors.text,
                    modifier = Modifier.size(density.iconGlyph + 2.dp)
                )
            }
            moreMenu(moreExpanded) { moreExpanded = false }
        }
    }
}

/** 参考图白色圆形按钮：柔和阴影 + 纯色填充。 */
@Composable
private fun TopCircleButton(
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val density = LocalDensityTokens.current
    // 外框热区 ≥44dp，内圈视觉直径随密度收一档
    Box(
        modifier = Modifier
            .size(maxOf(density.topCircleButton, density.touchTargetMin))
            .clip(CircleShape)
            .motionClickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(density.topCircleButton)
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
            content()
        }
    }
}

/** 分段胶囊的单个选项：选中时主题色浅底 + 主题色粗体，未选中为次级文字色。 */
@Composable
private fun SegmentTab(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalAppPalette.current
    val density = LocalDensityTokens.current
    // 选中底由上层滑动胶囊绘制；这里只做文字颜色 320ms 过渡 + 按压缩放
    val textColor by animateColorAsState(
        targetValue = if (selected) palette.primary else SaltTheme.colors.subText,
        animationSpec = tween(Motion.Tab, easing = Motion.StandardEasing),
        label = "tabTextColor",
    )
    Box(
        modifier = Modifier
            .width(density.tabSegmentWidth)
            .heightIn(min = density.tabTouchHeight)
            .clip(RoundedCornerShape(density.groupCardCorner + 2.dp))
            .motionClickable(onClick = onClick)
            .padding(horizontal = density.spaceXs, vertical = density.tabSegmentPaddingV),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            fontSize = 15.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = textColor
        )
    }
}

/** 参考图「更多」图标：两枚竖排圆点。 */
@Composable
fun MoreDotsIcon(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier) {
        val radius = size.minDimension * 0.115f
        val cx = size.width / 2f
        val cy = size.height / 2f
        val gap = size.minDimension * 0.24f
        drawCircle(color = color, radius = radius, center = Offset(cx, cy - gap))
        drawCircle(color = color, radius = radius, center = Offset(cx, cy + gap))
    }
}

/** 跨 Tab 顶栏重组时保留胶囊上一位置，保证滑动连续。 */
private object TabPillMemory {
    var lastTab: Int? = null
}
