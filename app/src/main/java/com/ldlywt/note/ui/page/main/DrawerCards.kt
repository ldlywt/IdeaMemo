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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ldlywt.note.R
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.moriafly.salt.ui.SaltTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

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

/** 白卡 + 柔和阴影的分组卡片容器（圆角/边距走密度 token）。 */
@Composable
internal fun DrawerCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val density = LocalDensityTokens.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = 2.dp, shape = RoundedCornerShape(density.groupCardCorner), clip = false)
            .clip(RoundedCornerShape(density.groupCardCorner))
            .background(drawerCardColor())
            .padding(vertical = density.groupCardPaddingV),
        content = content,
    )
}

/** 圆角方形浅底 + 同色线性图标（统一设计语言，尺寸走密度 token）。 */
@Composable
internal fun DrawerIconBox(icon: ImageVector, accent: Color, emphasized: Boolean = false) {
    val isDark = LocalAppPalette.current.isDark
    val density = LocalDensityTokens.current
    Box(
        modifier = Modifier
            .size(density.iconBox)
            .clip(RoundedCornerShape(density.iconBoxCorner))
            .background(
                accent.copy(
                    alpha = when {
                        emphasized && isDark -> 0.28f
                        emphasized -> 0.18f
                        isDark -> 0.18f
                        else -> 0.10f
                    }
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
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
            .shadow(elevation = 2.dp, shape = RoundedCornerShape(density.groupCardCorner), clip = false)
            .clip(RoundedCornerShape(density.groupCardCorner))
            .background(drawerCardColor())
            .clickable(onClick = onOpenPro)
            .padding(horizontal = density.drawerHeaderPadding, vertical = density.drawerHeaderPadding),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // 薪火计划火焰标记：橙红渐变圆角方形 + Whatshot 图标，点击进薪火计划页
            Box(
                modifier = Modifier
                    .size(density.logoBox)
                    .clip(RoundedCornerShape(density.groupCardCorner - 6.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFFD94F04), Color(0xFFF59E0B))
                        )
                    ),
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
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFFFFD98A),
                                    Color(0xFFF5B942),
                                    Color(0xFFD98E1B),
                                )
                            )
                        )
                        .padding(horizontal = density.spaceS, vertical = density.spaceXs - 1.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(11.dp),
                    )
                    Spacer(Modifier.width(density.spaceXs - 1.dp))
                    Text(
                        text = stringResource(R.string.hub_pro_badge),
                        maxLines = 1,
                        softWrap = false,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                    )
                }
            }
            Spacer(Modifier.width(density.spaceS))
            // 设置齿轮：浅底圆形按钮，视觉随密度收一档，点按热区保持 44dp
            Box(
                modifier = Modifier
                    .size(density.touchTargetMin)
                    .clip(CircleShape)
                    .clickable(onClick = onOpenSettings),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(density.drawerGear)
                        .clip(CircleShape)
                        .background(SaltTheme.colors.subText.copy(alpha = 0.10f)),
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
            .clip(RoundedCornerShape(density.iconBoxCorner))
            .background(SaltTheme.colors.subText.copy(alpha = 0.06f))
            .padding(horizontal = density.spaceS, vertical = density.drawerStatPaddingV),
    ) {
        Text(
            text = value.toString(),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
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
    Column {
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
            .heightIn(min = density.touchTargetMin)
            .padding(horizontal = density.spaceS, vertical = 1.dp)
            .clip(RoundedCornerShape(density.groupCardCorner - 6.dp))
            .background(
                if (item.selected) {
                    primary.copy(alpha = if (palette.isDark) 0.16f else 0.10f)
                } else {
                    Color.Transparent
                }
            )
            .clickable(onClick = item.onClick)
            .padding(start = density.spaceS - 2.dp, end = density.spaceM, top = density.drawerNavPaddingV, bottom = density.drawerNavPaddingV),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 选中态左侧小竖条（未选中占位透明，保证图标对齐）
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(density.iconGlyph + 2.dp)
                .clip(RoundedCornerShape(50))
                .background(if (item.selected) primary else Color.Transparent)
        )
        Spacer(Modifier.width(density.spaceS - 1.dp))
        DrawerIconBox(
            icon = item.icon,
            accent = if (item.selected) primary else item.accent,
            emphasized = item.selected,
        )
        Spacer(Modifier.width(density.rowIconGap))
        Text(
            text = item.label,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.weight(1f),
            fontSize = 15.sp,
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
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (item.selected) primary.copy(alpha = 0.14f)
                        else SaltTheme.colors.subText.copy(alpha = 0.10f)
                    )
                    .padding(horizontal = density.spaceS, vertical = 2.dp)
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
                start = density.spaceL, end = density.spaceM,
                top = density.drawerGroupTitleTop, bottom = density.drawerGroupTitleBottom
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            maxLines = 1,
            softWrap = false,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = SaltTheme.colors.subText,
        )
        if (count != null) {
            Spacer(Modifier.width(density.spaceS - 2.dp))
            Text(
                text = count.toString(),
                maxLines = 1,
                softWrap = false,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = SaltTheme.colors.subText,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(SaltTheme.colors.subText.copy(alpha = 0.10f))
                    .padding(horizontal = density.spaceS - 1.dp, vertical = 1.dp)
            )
        }
        Spacer(Modifier.weight(1f))
        if (trailingIcon != null && onTrailingClick != null) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(SaltTheme.colors.subText.copy(alpha = 0.10f))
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
 * 底部备份状态卡：读 lastBackupTime/lastBackupService（数据管理概览卡同源），
 * 文案复用数据管理页字符串；点击跳数据管理页。
 */
@Composable
internal fun DrawerBackupCard(
    modifier: Modifier = Modifier,
    lastBackupTime: Long,
    lastBackupService: String,
    onClick: () -> Unit,
) {
    val density = LocalDensityTokens.current
    DrawerCard(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = density.touchTargetMin)
                .clickable(onClick = onClick)
                .padding(horizontal = density.rowPaddingH, vertical = density.drawerNavPaddingV + 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DrawerIconBox(icon = Icons.Outlined.CloudUpload, accent = DrawerBrandColor)
            Spacer(Modifier.width(density.rowIconGap))
            Text(
                text = drawerLastBackupText(lastBackupTime, lastBackupService),
                maxLines = 1,
                softWrap = false,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = SaltTheme.colors.text,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = SaltTheme.colors.subText.copy(alpha = 0.6f),
                modifier = Modifier.size(density.iconGlyph - 2.dp),
            )
        }
    }
}

/** 上次备份文案：无记录「尚未备份」，有记录 今天/昨天/日期 + 时间 · 服务名（与数据管理页一致）。 */
@Composable
private fun drawerLastBackupText(timeMillis: Long, service: String): String {
    if (timeMillis <= 0L) return stringResource(R.string.data_overview_never_backup)
    val dateTime = Instant.ofEpochMilli(timeMillis).atZone(ZoneId.systemDefault())
    val today = LocalDate.now()
    val dayText = when (dateTime.toLocalDate()) {
        today -> stringResource(R.string.calendar_today)
        today.minusDays(1) -> stringResource(R.string.data_overview_yesterday)
        else -> dateTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
    }
    val timeText = dateTime.format(DateTimeFormatter.ofPattern("HH:mm"))
    val serviceText = when (service) {
        "webdav_jianguoyun" -> stringResource(R.string.data_overview_service_jianguoyun)
        "webdav" -> "WebDAV"
        "s3" -> "S3"
        else -> ""
    }
    val detail = if (serviceText.isEmpty()) {
        "$dayText $timeText"
    } else {
        "$dayText $timeText · $serviceText"
    }
    return stringResource(R.string.data_overview_last_backup, detail)
}
