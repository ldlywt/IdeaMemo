package com.ldlywt.note.component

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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ldlywt.note.R
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.moriafly.salt.ui.SaltTheme

/**
 * 主页/侧边栏一级页统一使用的 3 横线菜单按钮：
 * 圆形浅色背景（直径随密度，热区 ≥44dp）+ 菜单图标，点击打开侧边栏。
 */
@Composable
fun DrawerMenuButton(onClick: () -> Unit) {
    val tokens = LocalDensityTokens.current
    Box(
        modifier = Modifier
            .padding(start = 2.dp)
            .size(maxOf(tokens.topCircleButton, tokens.touchTargetMin))
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(tokens.topCircleButton)
                .clip(CircleShape)
                .background(SaltTheme.colors.subBackground),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Menu,
                contentDescription = "Menu",
                tint = SaltTheme.colors.text,
                modifier = Modifier.size(tokens.iconGlyph + 2.dp)
            )
        }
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
) {
    val tokens = LocalDensityTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (menuOnClick != null) tokens.spaceL else tokens.sectionGap, vertical = tokens.toolbarPaddingV),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (menuOnClick != null) {
            DrawerMenuButton(onClick = menuOnClick)
        } else if (showBackBtn) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(maxOf(tokens.topCircleButton, tokens.touchTargetMin)),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = SaltTheme.colors.text,
                )
            }
        } else {
            Spacer(Modifier.size(maxOf(tokens.topCircleButton, tokens.touchTargetMin)))
        }
        Spacer(Modifier.width(tokens.spaceXs))
        Text(
            text = text,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = SaltTheme.colors.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        actions()
    }
}
