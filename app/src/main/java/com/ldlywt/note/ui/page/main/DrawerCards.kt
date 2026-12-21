package com.ldlywt.note.ui.page.main

import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ldlywt.note.R
import com.moriafly.salt.ui.SaltTheme

/** 侧边栏导航高亮色：IdeaMemo 品牌绿，区别于参考图的纯黑，保持自身辨识度。 */
internal val DrawerBrandGreen = Color(0xFF0B8A5B)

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
            .padding(vertical = 8.dp),
        content = content,
    )
}

/** 用户头部卡片：圆形头像 + 应用名 + 已记录笔记数 + 设置入口。 */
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
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(DrawerBrandGreen.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.mipmap.ic_launcher),
                contentDescription = null,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.app_name),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = SaltTheme.colors.text,
                )
                if (proActivated) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "PRO",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(DrawerBrandGreen)
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.drawer_recorded_notes, noteCount),
                fontSize = 13.sp,
                color = SaltTheme.colors.subText,
            )
        }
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
            .padding(horizontal = 10.dp, vertical = 3.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (item.selected) DrawerBrandGreen else Color.Transparent)
            .clickable(onClick = item.onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val foreground = if (item.selected) Color.White else SaltTheme.colors.text
        Icon(
            imageVector = item.icon,
            contentDescription = null,
            tint = foreground,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(14.dp))
        Text(
            text = item.label,
            modifier = Modifier.weight(1f),
            fontSize = 15.sp,
            fontWeight = if (item.selected) FontWeight.Bold else FontWeight.Medium,
            color = foreground,
        )
        if (item.count != null && item.count > 0) {
            Text(
                text = item.count.toString(),
                fontSize = 13.sp,
                color = if (item.selected) Color.White.copy(alpha = 0.9f) else SaltTheme.colors.subText,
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
            .padding(horizontal = 20.dp, vertical = 8.dp),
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
