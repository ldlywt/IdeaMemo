package com.ldlywt.note.ui.page.main

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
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
import com.moriafly.salt.ui.SaltTheme
import java.util.Locale

/**
 * 黑白极简侧边栏组件集合。
 * 只使用 text / subText / 中性灰细线，不使用渐层、品牌色或彩色徽章，
 * 与设置页的大标题 + 细线分组保持同一套视觉语言，深浅色模式自动反转。
 */
@Composable
private fun drawerHairline(): Color = SaltTheme.colors.subText.copy(alpha = 0.22f)

/** 细线分组容器：1px 中性灰描边，不填充色块。 */
@Composable
internal fun DrawerCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, drawerHairline(), RoundedCornerShape(12.dp))
            .padding(vertical = 4.dp),
        content = content,
    )
}

/**
 * 极简头部：大标题 + 细线圆环设置入口 + 一行三栏统计与 1px 分隔线。
 * PRO 入口保留，改为灰字描边胶囊。
 */
@Composable
internal fun DrawerHeroHeader(
    noteCount: Int,
    monthCount: Int,
    streakDays: Int,
    totalChars: Int,
    proActivated: Boolean,
    onOpenSettings: () -> Unit,
    onOpenPro: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .padding(top = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.app_name),
                        fontSize = 25.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.6).sp,
                        color = SaltTheme.colors.text,
                    )
                    if (proActivated) {
                        ProBadge(onClick = onOpenPro)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.drawer_recorded_notes, noteCount),
                    fontSize = 12.sp,
                    color = SaltTheme.colors.subText,
                )
            }
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .border(1.dp, drawerHairline(), CircleShape)
                    .clickable(onClick = onOpenSettings),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.nav_settings),
                    tint = SaltTheme.colors.text,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        Spacer(Modifier.height(22.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DrawerStatCell(monthCount.toString(), stringResource(R.string.drawer_stat_month), Modifier.weight(1f))
            DrawerStatCell(streakDays.toString(), stringResource(R.string.drawer_stat_streak), Modifier.weight(1f))
            DrawerStatCell(formatCharCount(totalChars), stringResource(R.string.drawer_stat_chars), Modifier.weight(1f))
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(drawerHairline())
        )
    }
}

private fun formatCharCount(chars: Int): String = if (chars >= 10000) {
    String.format(Locale.US, "%.1fk", chars / 1000f)
} else {
    chars.toString()
}

@Composable
private fun DrawerStatCell(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = value,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.5).sp,
            color = SaltTheme.colors.text,
        )
        Spacer(Modifier.height(3.dp))
        Text(text = label, fontSize = 10.sp, color = SaltTheme.colors.subText)
    }
}

/** PRO 徽章：灰字细线描边，不使用金色渐层。 */
@Composable
private fun ProBadge(onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .padding(start = 8.dp)
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, drawerHairline(), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Icon(
            imageVector = Icons.Filled.Star,
            contentDescription = null,
            tint = SaltTheme.colors.subText,
            modifier = Modifier.size(10.dp),
        )
        Spacer(Modifier.width(3.dp))
        Text(
            text = "PRO",
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.8.sp,
            color = SaltTheme.colors.subText,
        )
    }
}

/** 小号字距分组标签，可带右侧操作文字。 */
@Composable
internal fun DrawerSectionLabel(
    title: String,
    trailing: String? = null,
    onTrailingClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.8.sp,
            color = SaltTheme.colors.subText,
        )
        if (trailing != null) {
            Spacer(Modifier.weight(1f))
            Text(
                text = trailing,
                fontSize = 10.sp,
                color = SaltTheme.colors.subText.copy(alpha = 0.72f),
                modifier = if (onTrailingClick != null) Modifier.clickable(onClick = onTrailingClick) else Modifier,
            )
        }
    }
}

/** 侧边栏列表项：选中时用极淡灰底 + 加粗文字，无彩色药丸。 */
internal data class DrawerNavItem(
    val label: String,
    val icon: ImageVector,
    val count: Int? = null,
    val selected: Boolean = false,
    val highlight: Boolean = false,
    val onClick: () -> Unit,
)

@Composable
internal fun DrawerNavGroup(items: List<DrawerNavItem>) {
    Column {
        items.forEach { item -> DrawerNavRow(item = item) }
    }
}

@Composable
private fun DrawerNavRow(item: DrawerNavItem) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 1.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (item.selected) SaltTheme.colors.subText.copy(alpha = 0.12f)
                else Color.Transparent
            )
            .clickable(onClick = item.onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = item.icon,
            contentDescription = null,
            tint = if (item.selected) SaltTheme.colors.text else SaltTheme.colors.subText,
            modifier = Modifier.size(19.dp),
        )
        Spacer(Modifier.width(11.dp))
        Text(
            text = item.label,
            modifier = Modifier.weight(1f),
            fontSize = 14.sp,
            fontWeight = if (item.selected) FontWeight.Bold else FontWeight.Medium,
            color = SaltTheme.colors.text,
        )
        if (item.count != null && item.count > 0) {
            Text(
                text = item.count.toString(),
                fontSize = 12.sp,
                color = SaltTheme.colors.subText,
            )
        }
    }
}

/** 2 列网格工具区：细线框替代色块，highlight 仅用深色描边与加粗区分。 */
@Composable
internal fun DrawerToolGrid(items: List<DrawerNavItem>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowItems.forEach { item ->
                    DrawerToolTile(item = item, modifier = Modifier.weight(1f))
                }
                if (rowItems.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun DrawerToolTile(item: DrawerNavItem, modifier: Modifier = Modifier) {
    val borderColor = if (item.highlight) {
        SaltTheme.colors.text.copy(alpha = 0.55f)
    } else {
        drawerHairline()
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .border(width = 1.dp, color = borderColor, shape = RoundedCornerShape(10.dp))
            .clickable(onClick = item.onClick)
            .padding(horizontal = 10.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = item.icon,
            contentDescription = null,
            tint = if (item.highlight) SaltTheme.colors.text else SaltTheme.colors.subText,
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(9.dp))
        Text(
            text = item.label,
            fontSize = 12.5.sp,
            fontWeight = if (item.highlight) FontWeight.Bold else FontWeight.Medium,
            color = SaltTheme.colors.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 分组标题行（标签区使用），带可选的操作图标。 */
@Composable
internal fun DrawerGroupTitle(
    title: String,
    count: Int? = null,
    trailingIcon: ImageVector? = null,
    onTrailingClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = SaltTheme.colors.subText,
        )
        if (count != null) {
            Spacer(Modifier.width(6.dp))
            Text(text = count.toString(), fontSize = 12.sp, color = SaltTheme.colors.subText)
        }
        Spacer(Modifier.weight(1f))
        if (trailingIcon != null && onTrailingClick != null) {
            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                tint = SaltTheme.colors.subText,
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onTrailingClick)
                    .padding(3.dp),
            )
        }
    }
}
