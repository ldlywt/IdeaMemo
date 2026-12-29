package com.ldlywt.note.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ldlywt.note.R
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.moriafly.salt.ui.SaltTheme

/**
 * 悬浮白色圆形按钮（Muse 原版 circle-btn）：视觉 34dp、白底、柔和投影；
 * 外框 40dp 为点按热区（C 档 ≥40dp，视觉小、热区补足）。
 * 菜单 / 返回 / 更多等顶栏动作统一用它，浮在浅灰底之上。
 */
@Composable
fun MuseCircleButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .shadow(
                    elevation = 6.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.08f),
                    spotColor = Color.Black.copy(alpha = 0.05f),
                )
                .clip(CircleShape)
                .background(SaltTheme.colors.subBackground),
            contentAlignment = Alignment.Center,
        ) { content() }
    }
}

/** 主页/侧边栏一级页菜单按钮：悬浮白色圆形。 */
@Composable
fun DrawerMenuButton(onClick: () -> Unit) {
    MuseCircleButton(onClick = onClick) {
        Icon(
            imageVector = Icons.Rounded.Menu,
            contentDescription = "Menu",
            tint = SaltTheme.colors.text,
            modifier = Modifier.size(16.dp)
        )
    }
}

/**
 * 全 App 统一的二级页顶部栏（Muse 原版）：高 48dp，左悬浮白圆返回 + 居中 15sp 标题 + 右动作。
 * 传入 menuOnClick 时左侧改为菜单按钮（侧边栏一级页）。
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
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(horizontal = tokens.pagePaddingH, vertical = 4.dp), // 48-2x4=40，正好容纳圆钮热区外框
    ) {
        Box(modifier = Modifier.align(Alignment.CenterStart)) {
            if (menuOnClick != null) {
                DrawerMenuButton(onClick = menuOnClick)
            } else if (showBackBtn) {
                MuseCircleButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.back),
                        tint = SaltTheme.colors.text,
                        modifier = Modifier.size(16.dp),
                    )
                }
            } else {
                Spacer(Modifier.size(40.dp))
            }
        }
        Text(
            text = text,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = SaltTheme.colors.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 48.dp),
        )
        Row(
            modifier = Modifier.align(Alignment.CenterEnd),
            verticalAlignment = Alignment.CenterVertically,
        ) { actions() }
    }
}
