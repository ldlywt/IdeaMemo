package com.ldlywt.note.component

import com.ldlywt.note.ui.theme.AppTheme

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ldlywt.note.shared.resources.*

/**
 * 主页/侧边栏一级页统一使用的 3 横线菜单按钮：
 * 40dp 圆形浅色背景 + 22dp 菜单图标，点击打开侧边栏。
 */
@Composable
fun DrawerMenuButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .padding(start = 2.dp)
            .size(40.dp)
            .clip(CircleShape)
            .background(AppTheme.colors.subBackground)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Menu,
            contentDescription = "Menu",
            tint = AppTheme.colors.text,
            modifier = Modifier.size(22.dp)
        )
    }
}

/**
 * 全 App 统一的二级页顶部栏：与统计页一致——
 * 左侧 40dp 圆角返回箭头，右侧 24sp 加粗标题。
 * 传入 menuOnClick 时左侧改为全部笔记页的 3 横线菜单按钮（用于侧边栏一级页）。
 * 签名兼容原 Salt UI TitleBar，便于各页面统一替换。
 */
@Composable
fun TitleBar(
    text: String,
    onBack: () -> Unit,
    showBackBtn: Boolean = true,
    actions: @Composable RowScope.() -> Unit = {},
    menuOnClick: (() -> Unit)? = null,
    // 桌面三栏隐藏左侧图标时连 40dp 占位一起去掉；默认保留，手机端不变
    reserveLeadingSpace: Boolean = true,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (menuOnClick != null) 16.dp else 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (menuOnClick != null) {
            DrawerMenuButton(onClick = menuOnClick)
        } else if (showBackBtn) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(40.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(Res.string.back),
                    tint = AppTheme.colors.text,
                )
            }
        } else if (reserveLeadingSpace) {
            Spacer(Modifier.size(40.dp))
        }
        Spacer(Modifier.width(4.dp))
        Text(
            text = text,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = AppTheme.colors.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        actions()
    }
}
