package com.ldlywt.note.ui.page.main

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ldlywt.note.R
import com.ldlywt.note.backup.SyncState
import com.ldlywt.note.component.themeNumberFont
import com.ldlywt.note.component.LineIcon
import com.ldlywt.note.component.LineIconKind
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.ldlywt.note.ui.theme.LocalThemeTokens
import com.moriafly.salt.ui.SaltTheme

/** 侧边栏强调色：跟随用户选择的全 App 主题主色，禁止写死。 */
internal val DrawerBrandColor: Color
    @Composable get() = LocalAppPalette.current.primary

// 抽屉图标统一走 LineIcon 线条集（黑色描边、无彩底），不再有分色强调色。

/** 抽屉内卡片底：抽屉本身白底，卡片用浅灰 #F1F1F3 分层。 */
@Composable
private fun drawerCardColor(): Color = SaltTheme.colors.background

/**
 * 抽屉分组容器：默认透明（行本身选中才有浅灰块）；
 * 热力图等整块内容传 [surface]=true 得到 28dp 圆角浅灰卡。
 */
@Composable
internal fun DrawerCard(
    modifier: Modifier = Modifier,
    surface: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    var column = modifier.fillMaxWidth()
    if (surface) {
        column = column
            .clip(RoundedCornerShape(LocalThemeTokens.current.groupCorner))
            .background(drawerCardColor())
            .padding(vertical = 8.dp)
    }
    Column(modifier = column, content = content)
}

/** 统一图标位：32dp 黑色线条图标（统一图标集），无框无彩底。 */
@Composable
internal fun DrawerIconBox(kind: LineIconKind) {
    Box(
        modifier = Modifier.size(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        LineIcon(
            kind = kind,
            color = SaltTheme.colors.text,
            modifier = Modifier.size(24.dp),
        )
    }
}

/**
 * 侧边栏最顶部：薪火计划卡（左上角、最显眼）——黑底白字整卡可点进薪火页，
 * 已开启显示 PRO 徽章；下方一行三项小统计 + 设置齿轮。
 */
@Composable
internal fun DrawerProfileCard(
    modifier: Modifier = Modifier,
    noteCount: Int,
    tagCount: Int,
    streakDays: Int,
    proActivated: Boolean,
    onOpenSettings: () -> Unit,
    onOpenPro: () -> Unit,
) {
    val palette = LocalAppPalette.current
    val density = LocalDensityTokens.current
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(LocalThemeTokens.current.groupCorner))
                .background(palette.strong)
                .clickable(onClick = onOpenPro)
                .padding(horizontal = density.drawerHeaderPadding, vertical = density.drawerHeaderPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LineIcon(
                kind = LineIconKind.Flame,
                color = palette.onStrong,
                filled = true,
                backdrop = false,
                modifier = Modifier.size(30.dp),
            )
            Spacer(Modifier.width(density.spaceM))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.xinhuo_plan_title),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.onStrong,
                )
                Text(
                    text = stringResource(
                        if (proActivated) R.string.drawer_xinhuo_active_sub
                        else R.string.drawer_xinhuo_sub
                    ),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 12.5.sp,
                    color = palette.onStrong.copy(alpha = 0.72f),
                )
            }
            if (proActivated) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .wrapContentWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.onStrong.copy(alpha = 0.16f))
                        .padding(horizontal = density.spaceS, vertical = 3.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = palette.onStrong,
                        modifier = Modifier.size(11.dp),
                    )
                    Spacer(Modifier.width(density.spaceXs - 1.dp))
                    Text(
                        text = stringResource(R.string.hub_pro_badge),
                        maxLines = 1,
                        softWrap = false,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onStrong,
                    )
                }
            }
        }
        Spacer(Modifier.height(density.blockSpacer))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(density.spaceS),
            ) {
                DrawerHeaderStat(noteCount, stringResource(R.string.drawer_stat_notes))
                DrawerHeaderStat(tagCount, stringResource(R.string.drawer_stat_tags))
                DrawerHeaderStat(streakDays, stringResource(R.string.drawer_stat_streak))
            }
            // 设置齿轮：灰底圆形按钮，统一线条图标
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(SaltTheme.colors.background)
                    .clickable(onClick = onOpenSettings),
                contentAlignment = Alignment.Center,
            ) {
                LineIcon(
                    kind = LineIconKind.Gear,
                    color = SaltTheme.colors.text,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

/** 抽屉头部单项统计：等宽列，数字与标签均单行不挤压。 */
@Composable
private fun RowScope.DrawerHeaderStat(value: Int, label: String) {
    val density = LocalDensityTokens.current
    Column(
        modifier = Modifier
            .weight(1f)
            .padding(horizontal = density.spaceXs, vertical = density.drawerStatPaddingV),
    ) {
        Text(
            text = value.toString(),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            fontSize = 18.sp,
            fontFamily = themeNumberFont(),
            fontWeight = FontWeight.Bold,
            color = SaltTheme.colors.text,
        )
        Text(
            text = label,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            fontSize = 12.sp,
            color = SaltTheme.colors.subText,
        )
    }
}

/** 侧边栏列表项：主题图标 + 右侧计数；选中态主题浅底。 */
internal data class DrawerNavItem(
    val label: String,
    val icon: LineIconKind,
    val count: Int? = null,
    val selected: Boolean = false,
    val onClick: () -> Unit,
)

/** 一组导航项，主导航与发现工具共用，行高统一。 */
@Composable
internal fun DrawerNavGroup(items: List<DrawerNavItem>) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        items.forEach { item ->
            DrawerNavRow(item = item)
        }
    }
}

@Composable
private fun DrawerNavRow(item: DrawerNavItem) {
    val density = LocalDensityTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(LocalThemeTokens.current.rowCorner))
            .background(if (item.selected) LocalAppPalette.current.soft else Color.Transparent)
            .clickable(onClick = item.onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DrawerIconBox(kind = item.icon)
        Spacer(Modifier.width(density.spaceL))
        Text(
            text = item.label,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.weight(1f),
            fontSize = 17.sp,
            fontWeight = if (item.selected) FontWeight.SemiBold else FontWeight.Normal,
            color = SaltTheme.colors.text,
        )
        if (item.count != null && item.count > 0) {
            // 右侧计数：浅灰胶囊徽章，选中态转主题色
            Text(
                text = item.count.toString(),
                maxLines = 1,
                softWrap = false,
                fontSize = 13.sp,
                color = SaltTheme.colors.subText,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

/** 分组标题行（如「发现与工具」「标签」）：标题 + 计数胶囊 + 可选展开箭头。 */
@Composable
internal fun DrawerGroupTitle(
    title: String,
    count: Int? = null,
    trailingIcon: ImageVector? = null,
    onTrailingClick: (() -> Unit)? = null,
) {
    val density = LocalDensityTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = 2.dp, end = 2.dp,
                top = density.drawerGroupTitleTop, bottom = density.drawerGroupTitleBottom
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            maxLines = 1,
            softWrap = false,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = SaltTheme.colors.subText,
        )
        if (count != null) {
            Spacer(Modifier.width(density.spaceS))
            Text(
                text = count.toString(),
                maxLines = 1,
                softWrap = false,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = SaltTheme.colors.subText,
                modifier = Modifier
                    .padding(horizontal = 2.dp)
            )
        }
        Spacer(Modifier.weight(1f))
        if (trailingIcon != null && onTrailingClick != null) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(SaltTheme.colors.background)
                    .clickable(onClick = onTrailingClick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = SaltTheme.colors.text,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/**
 * 抽屉顶部同步卡（设计稿）：主题色浅底圆角卡，同步状态一眼可见，
 * 按钮进双端同步设置（薪火门控由调用方处理，未开启跳薪火计划页）。
 * 同步状态从顶栏移入此处与 ⋮ 菜单数据组，顶栏不再常驻云图标。
 */
@Composable
internal fun DrawerSyncCard(
    modifier: Modifier = Modifier,
    syncState: SyncState,
    onClick: () -> Unit,
) {
    val palette = LocalAppPalette.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(LocalThemeTokens.current.cardCorner))
            .background(drawerCardColor())
            .clickable(onClick = onClick)
            .padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LineIcon(
                kind = LineIconKind.Sync,
                color = SaltTheme.colors.text,
                modifier = Modifier.size(24.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.sync_title),
                fontSize = 16.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = SaltTheme.colors.text,
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (syncState is SyncState.NotConfigured) {
                stringResource(R.string.drawer_sync_desc)
            } else {
                syncStatusSubtitle(syncState)
            },
            fontSize = 13.5.sp,
            lineHeight = 19.sp,
            color = SaltTheme.colors.text,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(
                if (syncState is SyncState.NotConfigured) R.string.chat_ai_reminder_enable
                else R.string.drawer_sync_action_view
            ),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.onStrong,
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(palette.strong)
                .padding(horizontal = 18.dp, vertical = 10.dp),
        )
    }
}
