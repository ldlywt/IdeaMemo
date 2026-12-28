package com.ldlywt.note.ui.page.main

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.ldlywt.note.ui.theme.LocalAppPalette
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 左：侧边栏菜单圆形按钮
        TopCircleButton(onClick = onOpenDrawer) {
            Icon(
                imageVector = Icons.Rounded.Menu,
                contentDescription = stringResource(R.string.more),
                tint = SaltTheme.colors.text,
                modifier = Modifier.size(22.dp)
            )
        }

        // 中：「聊天 / 列表 / AI」三段胶囊
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .shadow(
                        elevation = 6.dp,
                        shape = RoundedCornerShape(26.dp),
                        ambientColor = Color.Black.copy(alpha = 0.08f),
                        spotColor = Color.Black.copy(alpha = 0.06f)
                    )
                    .clip(RoundedCornerShape(26.dp))
                    .background(SaltTheme.colors.subBackground)
                    .padding(4.dp),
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

        // 右：云朵同步状态角标（页面提供状态时展示）
        if (syncState != null && onSyncClick != null) {
            SyncCloudButton(state = syncState, onClick = onSyncClick, size = 40.dp)
        }

        // 右：搜索圆形按钮（页面提供回调时展示）
        if (onSearch != null) {
            TopCircleButton(onClick = onSearch) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = stringResource(R.string.search_hint),
                    tint = SaltTheme.colors.text,
                    modifier = Modifier.size(21.dp)
                )
            }
        }

        // 右：更多按钮 + 页面各自弹框
        Box {
            TopCircleButton(onClick = { moreExpanded = true }) {
                MoreDotsIcon(
                    color = SaltTheme.colors.text,
                    modifier = Modifier.size(22.dp)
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
    Box(
        modifier = Modifier
            .size(40.dp)
            .shadow(
                elevation = 6.dp,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = 0.08f),
                spotColor = Color.Black.copy(alpha = 0.06f)
            )
            .clip(CircleShape)
            .background(SaltTheme.colors.subBackground)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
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
    Box(
        modifier = Modifier
            .width(46.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(if (selected) palette.soft else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            fontSize = 15.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) palette.primary else SaltTheme.colors.subText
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
