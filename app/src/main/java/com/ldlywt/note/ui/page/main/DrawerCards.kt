package com.ldlywt.note.ui.page.main

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material.icons.outlined.Settings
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
import com.ldlywt.note.component.DesignMono
import com.ldlywt.note.component.DesignRadius
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.moriafly.salt.ui.SaltTheme

/** 侧边栏强调色：跟随用户选择的全 App 主题主色，禁止写死。 */
internal val DrawerBrandColor: Color
    @Composable get() = LocalAppPalette.current.primary

/** 旧名别名：ExplorePage 等既有引用保持不变。 */
internal val DrawerBrandGreen: Color
    @Composable get() = DrawerBrandColor

// 语义分色（固定色，明暗适配；与数据管理页同源色值优先复用）
internal val DrawerAccentLakeBlue: Color
    @Composable get() = if (LocalAppPalette.current.isDark) Color(0xFF5AB0E6) else Color(0xFF1E7FB8)

internal val DrawerAccentTeal: Color
    @Composable get() = if (LocalAppPalette.current.isDark) Color(0xFF3CC9D1) else Color(0xFF0E8E96)

internal val DrawerAccentGold: Color
    @Composable get() = if (LocalAppPalette.current.isDark) Color(0xFFF2C14E) else Color(0xFFB97A0F)

internal val DrawerAccentPurple: Color
    @Composable get() = if (LocalAppPalette.current.isDark) Color(0xFFA986FF) else Color(0xFF7B4FD6)

internal val DrawerAccentBlue: Color
    @Composable get() = if (LocalAppPalette.current.isDark) Color(0xFF6FA8FF) else Color(0xFF2F6FDE)

internal val DrawerAccentGrayRed: Color
    @Composable get() = if (LocalAppPalette.current.isDark) Color(0xFFD98E8E) else Color(0xFFA85D5D)

internal val DrawerAccentPink: Color
    @Composable get() = if (LocalAppPalette.current.isDark) Color(0xFFF29BC0) else Color(0xFFD64B7D)

/** 卡片底色：浅色白卡、深色走主题次级底（与数据管理页一致）。 */
@Composable
private fun drawerCardColor(): Color =
    if (LocalAppPalette.current.isDark) SaltTheme.colors.subBackground else Color.White

/**
 * 抽屉分组容器（重新设计：减少卡套卡）。默认透明，行本身是白卡；
 * 热力图等整块内容传 [surface]=true 得到 16dp 圆角白卡 + 描边。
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
            .clip(RoundedCornerShape(DesignRadius.Card))
            .background(drawerCardColor())
            .border(1.dp, SaltTheme.colors.stroke, RoundedCornerShape(DesignRadius.Card))
            .padding(vertical = 8.dp)
    }
    Column(modifier = column, content = content)
}

/** 统一图标位：36dp、8dp 圆角描边框、不上彩底；选中态图标转主题色。 */
@Composable
internal fun DrawerIconBox(icon: ImageVector, accent: Color, emphasized: Boolean = false) {
    val density = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    Box(
        modifier = Modifier
            .size(density.iconBox)
            .clip(RoundedCornerShape(DesignRadius.Icon))
            .border(1.dp, SaltTheme.colors.stroke, RoundedCornerShape(DesignRadius.Icon)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (emphasized) palette.primary else SaltTheme.colors.subText,
            modifier = Modifier.size(density.iconGlyph),
        )
    }
}

/**
 * 头部卡片：火焰渐变标记 + 薪火计划 + PRO 金色徽章（仅已激活显示）
 * + 三项小统计（笔记数 · 标签数 · 连续记录天数）+ 设置齿轮。
 * 整卡点击进 Pro 页、齿轮进设置的逻辑与改版前一致。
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
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(DesignRadius.Card))
            .background(drawerCardColor())
            .border(1.dp, SaltTheme.colors.stroke, RoundedCornerShape(DesignRadius.Card))
            .clickable(onClick = onOpenPro)
            .padding(horizontal = density.drawerHeaderPadding, vertical = density.drawerHeaderPadding),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // 薪火计划火焰标记：橙红渐变圆角方形 + Whatshot 图标，点击进薪火计划页
            Box(
                modifier = Modifier
                    .size(density.logoBox)
                    .clip(RoundedCornerShape(DesignRadius.Icon))
                    .background(palette.strong),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Whatshot,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(density.logoGlyph),
                )
            }
            Spacer(Modifier.width(density.spaceM))
            // 标题占剩余宽度可省略，PRO 徽章固定不压缩，避免竖排挤压
            Text(
                text = stringResource(R.string.xinhuo_plan_title),
                modifier = Modifier.weight(1f),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = SaltTheme.colors.text,
            )
            if (proActivated) {
                Spacer(Modifier.width(density.spaceS))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .wrapContentWidth()
                        .clip(RoundedCornerShape(DesignRadius.Tag))
                        .background(palette.soft)
                        .padding(horizontal = density.spaceS, vertical = 3.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(11.dp),
                    )
                    Spacer(Modifier.width(density.spaceXs - 1.dp))
                    Text(
                        text = stringResource(R.string.hub_pro_badge),
                        maxLines = 1,
                        softWrap = false,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.primary,
                    )
                }
            }
            Spacer(Modifier.width(density.spaceS))
            // 设置齿轮：浅底圆形按钮，视觉随密度收一档，点按热区保持 44dp
            Box(
                modifier = Modifier
                    .size(density.touchTargetMin)
                    .clip(RoundedCornerShape(DesignRadius.Icon))
                    .clickable(onClick = onOpenSettings),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(density.drawerGear)
                        .clip(RoundedCornerShape(DesignRadius.Icon))
                        .border(1.dp, SaltTheme.colors.stroke, RoundedCornerShape(DesignRadius.Icon)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = stringResource(R.string.nav_settings),
                        tint = SaltTheme.colors.subText,
                        modifier = Modifier.size(density.iconGlyph),
                    )
                }
            }
        }
        Spacer(Modifier.height(density.blockSpacer))
        // 三项小统计整行三列：数字粗体 + 标签小字，不再一句话折行
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(density.spaceS),
        ) {
            DrawerHeaderStat(noteCount, stringResource(R.string.drawer_stat_notes))
            DrawerHeaderStat(tagCount, stringResource(R.string.drawer_stat_tags))
            DrawerHeaderStat(streakDays, stringResource(R.string.drawer_stat_streak))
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
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = DesignMono,
            color = SaltTheme.colors.text,
        )
        Text(
            text = label,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            fontSize = 11.sp,
            color = SaltTheme.colors.subText,
        )
    }
}

/** 侧边栏列表项：语义分色图标 + 右侧计数胶囊；选中态为主题色浅底。 */
internal data class DrawerNavItem(
    val label: String,
    val icon: ImageVector,
    val accent: Color,
    val count: Int? = null,
    val selected: Boolean = false,
    val onClick: () -> Unit,
)

/** 一组导航项，主导航与发现工具共用，行高统一。 */
@Composable
internal fun DrawerNavGroup(items: List<DrawerNavItem>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { item ->
            DrawerNavRow(item = item)
        }
    }
}

@Composable
private fun DrawerNavRow(item: DrawerNavItem) {
    val palette = LocalAppPalette.current
    val density = LocalDensityTokens.current
    val primary = palette.primary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = density.rowMinHeight)
            .clip(RoundedCornerShape(DesignRadius.Row))
            .background(drawerCardColor())
            .border(
                1.dp,
                if (item.selected) primary else SaltTheme.colors.stroke,
                RoundedCornerShape(DesignRadius.Row),
            )
            .clickable(onClick = item.onClick)
            .padding(horizontal = density.spaceL, vertical = density.spaceM),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DrawerIconBox(
            icon = item.icon,
            accent = if (item.selected) primary else item.accent,
            emphasized = item.selected,
        )
        Spacer(Modifier.width(density.spaceM))
        Text(
            text = item.label,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.weight(1f),
            fontSize = 14.sp,
            fontWeight = if (item.selected) FontWeight.Bold else FontWeight.Medium,
            color = if (item.selected) primary else SaltTheme.colors.text,
        )
        if (item.count != null && item.count > 0) {
            // 右侧计数：浅灰胶囊徽章，选中态转主题色
            Text(
                text = item.count.toString(),
                maxLines = 1,
                softWrap = false,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (item.selected) primary else SaltTheme.colors.subText,
                modifier = Modifier
                    .clip(RoundedCornerShape(DesignRadius.Tag))
                    .background(if (item.selected) palette.soft else SaltTheme.colors.background)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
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
            fontSize = 11.sp,
            fontFamily = DesignMono,
            letterSpacing = 1.6.sp,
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
                    .clip(RoundedCornerShape(DesignRadius.Tag))
                    .background(SaltTheme.colors.background)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
        Spacer(Modifier.weight(1f))
        if (trailingIcon != null && onTrailingClick != null) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(DesignRadius.Icon))
                    .border(1.dp, SaltTheme.colors.stroke, RoundedCornerShape(DesignRadius.Icon))
                    .clickable(onClick = onTrailingClick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = SaltTheme.colors.subText,
                    modifier = Modifier.size(density.iconGlyph - 2.dp),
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
            .clip(RoundedCornerShape(DesignRadius.Row))
            .background(drawerCardColor())
            .border(1.dp, SaltTheme.colors.stroke, RoundedCornerShape(DesignRadius.Row))
            .clickable(onClick = onClick)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Outlined.CloudUpload,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.sync_title),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = palette.primary,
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
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            color = palette.onStrong,
            modifier = Modifier
                .clip(RoundedCornerShape(DesignRadius.Row))
                .background(palette.strong)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}
