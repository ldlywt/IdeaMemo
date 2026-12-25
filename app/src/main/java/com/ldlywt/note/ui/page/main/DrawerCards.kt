package com.ldlywt.note.ui.page.main

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ldlywt.note.R
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.moriafly.salt.ui.SaltTheme

/** 侧边栏导航高亮色：跟随用户选择的全 App 主题主色。 */
internal val DrawerBrandGreen: Color
    @Composable get() = LocalAppPalette.current.primary

/** 白色圆角分组卡片容器：浅灰页面底 + 白色卡片，对应参考图的分组卡片视觉。 */
@Composable
internal fun DrawerCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(SaltTheme.colors.subBackground)
            .padding(vertical = 6.dp),
        content = content,
    )
}

/** 用户头部卡片：应用名 + PRO 状态徽章（未激活灰色 / 已激活金色）+ 已记录笔记数 + 设置入口。 */
@Composable
internal fun DrawerProfileCard(
    noteCount: Int,
    proActivated: Boolean,
    onOpenSettings: () -> Unit,
    onOpenPro: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(SaltTheme.colors.subBackground)
            .clickable(onClick = onOpenPro)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.app_name),
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = SaltTheme.colors.text,
                )
                Spacer(Modifier.width(8.dp))
                if (proActivated) {
                    // 已激活：高贵金色渐变胶囊 + 星标 + 细高光边框
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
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
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(11.dp),
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "PRO",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                        )
                    }
                } else {
                    // 未激活：灰色磨砂胶囊 + 灰色星标，低调提示可升级
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(SaltTheme.colors.subText.copy(alpha = 0.16f))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = SaltTheme.colors.subText,
                            modifier = Modifier.size(11.dp),
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "PRO",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = SaltTheme.colors.subText,
                        )
                    }
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = stringResource(R.string.drawer_recorded_notes, noteCount),
                fontSize = 13.sp,
                color = SaltTheme.colors.subText,
            )
        }
        Spacer(Modifier.width(6.dp))
        IconButton(onClick = onOpenSettings) {
            Icon(
                imageVector = Icons.Outlined.Settings,
                contentDescription = stringResource(R.string.nav_settings),
                tint = SaltTheme.colors.subText,
            )
        }
    }
}

/** 侧边栏列表项：选中时用品牌绿药丸高亮，右侧可显示计数。 */
internal data class DrawerNavItem(
    val label: String,
    val icon: ImageVector,
    val count: Int? = null,
    val selected: Boolean = false,
    val onClick: () -> Unit,
)

/** 一组导航项，主导航与快捷功能共用。 */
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 1.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (item.selected) DrawerBrandGreen else Color.Transparent)
            .clickable(onClick = item.onClick)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val foreground = if (item.selected) Color.White else SaltTheme.colors.text
        // 紧凑底托：保留品牌绿小圆角块，但尺寸收小，避免每行过高。
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(
                    if (item.selected) Color.White.copy(alpha = 0.20f)
                    else DrawerBrandGreen.copy(alpha = 0.10f)
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = if (item.selected) Color.White else DrawerBrandGreen,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = item.label,
            modifier = Modifier.weight(1f),
            fontSize = 15.sp,
            fontWeight = if (item.selected) FontWeight.Bold else FontWeight.Medium,
            color = foreground,
        )
        if (item.count != null && item.count > 0) {
            // 右侧数量徽章：胶囊造型，选中态反白
            Text(
                text = item.count.toString(),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (item.selected) Color.White else SaltTheme.colors.subText,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (item.selected) Color.White.copy(alpha = 0.25f)
                        else SaltTheme.colors.subText.copy(alpha = 0.10f)
                    )
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}

/** 分组标题行（如「文件夹」「标签」），带可选的操作图标。 */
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
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = SaltTheme.colors.subText,
        )
        if (count != null) {
            Spacer(Modifier.width(6.dp))
            Text(
                text = count.toString(),
                fontSize = 13.sp,
                color = SaltTheme.colors.subText,
            )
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
