package com.ldlywt.note.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ldlywt.note.ui.motion.motionClickable
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.ui.theme.LocalThemeTokens
import com.moriafly.salt.ui.SaltTheme

/**
 * 设计令牌：五个主题色共用同一骨架，只换颜色（读 LocalThemeTokens）；
 * 图标只保留极简一套无底衬纯线条，圆角分档不随主题色变。
 * 胶囊形只留给输入框、搜索框与主按钮。间距只用 4/8/12/16/24/32/48，组内 < 组间。
 */
object DesignSpace {
    val Xs = 4.dp
    val S = 8.dp
    val M = 12.dp
    val L = 16.dp
    val Xl = 24.dp
    val Xxl = 32.dp
    val Xxxl = 48.dp
}

/** 展示体：Muse 原版全程无衬线，标题靠字号与字重分层（保留名字兼容旧调用）。 */
val DesignSerif: FontFamily = FontFamily.SansSerif

/** 元信息体：同无衬线，数字靠 tabular 排版（保留名字兼容旧调用）。 */
val DesignMono: FontFamily = FontFamily.SansSerif

/**
 * 数字字体：五种主题色统一无衬线（保留名字兼容旧调用）。
 * 统计/画像等数字处用这个，靠 tabular 排版对齐。
 */
@Composable
fun themeNumberFont(): FontFamily = FontFamily.SansSerif

/** 页面底：主题背景色（浅 #F2F2F4 / 深 #17181D），不铺点阵。 */
@Composable
fun Modifier.themeBackground(): Modifier = background(LocalThemeTokens.current.base.background)

/**
 * 统一图标位：28dp 位 + 24dp 图标，无底衬无描边框（极简一套），
 * 与 LineIcon 同一规则，保证 Material 图标与自绘线条图标长得一致。
 * [tint] 默认正文色；未选中/次要场景由调用方传辅助灰。
 */
@Composable
fun DesignIconTile(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tint: Color = SaltTheme.colors.text,
) {
    Box(
        modifier = modifier.size(28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
    }
}

/** 分区小标签：13.5sp 半粗、辅助灰（Muse 原版 section-label）。组间间距由调用方给 24。 */
@Composable
fun DesignSectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier.padding(horizontal = 6.dp),
        fontSize = 13.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = SaltTheme.colors.subText,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * 唯一主按钮：主题色 strong 实心、无渐变、无发光。页面内至多一个。
 */
@Composable
fun DesignPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val palette = LocalAppPalette.current
    var box = modifier
        .fillMaxWidth()
        .heightIn(min = 56.dp)
        .clip(RoundedCornerShape(LocalThemeTokens.current.buttonCorner))
        .background(if (enabled) palette.strong else palette.track)
    if (enabled) box = box.motionClickable(haptic = true) { onClick() }
    Box(
        modifier = box
            .padding(horizontal = DesignSpace.L, vertical = DesignSpace.M),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) palette.onStrong else SaltTheme.colors.subText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 次按钮：主题输入框底色，与输入框同底。 */
@Composable
fun DesignGhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(LocalThemeTokens.current.buttonCorner))
            .background(LocalThemeTokens.current.inputBackground)
            .motionClickable(haptic = true) { onClick() }
            .padding(horizontal = DesignSpace.L, vertical = DesignSpace.M),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = SaltTheme.colors.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 标签 chip：浅底小片 + 辅助灰字；选中变主题 strong 实心。 */
@Composable
fun DesignTagChip(
    text: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val palette = LocalAppPalette.current
    var box = modifier
        .clip(RoundedCornerShape(LocalThemeTokens.current.tagCorner))
        .background(if (selected) palette.strong else SaltTheme.colors.background)
    if (onClick != null) box = box.motionClickable(haptic = true) { onClick() }
    Box(modifier = box.padding(horizontal = 10.dp, vertical = 5.dp)) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Normal,
            color = if (selected) palette.onStrong else SaltTheme.colors.subText,
            maxLines = 1,
        )
    }
}

/**
 * 分组行（设置 / 薪火 / 标签 / 抽屉共用骨架）：
 * 白卡 24dp 圆角、无描边（落在浅灰底上靠底色分层），内边距 20/16、行高下限 64，
 * 黑色线条图标 + 标题/副题 + 尾部。行间距由调用方给（组内 12、组间 24）。
 */
@Composable
fun DesignRow(
    icon: ImageVector?,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    endText: String? = null,
    endColor: Color = SaltTheme.colors.subText,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val palette = LocalAppPalette.current
    var row = modifier
        .fillMaxWidth()
        .heightIn(min = 64.dp)
        .clip(RoundedCornerShape(LocalThemeTokens.current.cardCorner))
        .background(if (highlighted) palette.soft else SaltTheme.colors.subBackground)
    if (onClick != null) row = row.motionClickable(haptic = true) { onClick() }
    Row(
        modifier = row.padding(horizontal = 20.dp, vertical = DesignSpace.L),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            DesignIconTile(icon = icon, tint = SaltTheme.colors.text)
            Spacer(Modifier.width(DesignSpace.L))
        }
        androidx.compose.foundation.layout.Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 16.5.sp,
                fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Normal,
                color = SaltTheme.colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    color = SaltTheme.colors.subText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(DesignSpace.S))
            trailing()
        } else if (!endText.isNullOrBlank()) {
            Spacer(Modifier.width(DesignSpace.S))
            Text(
                text = endText,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Normal,
                color = endColor,
                maxLines = 1,
            )
        }
    }
}

/** 页面标题块：无衬线 25sp 粗 + 13sp 次题，左对齐。 */
@Composable
fun DesignPageTitle(title: String, subtitle: String? = null, modifier: Modifier = Modifier) {
    androidx.compose.foundation.layout.Column(modifier = modifier) {
        Text(
            text = title,
            fontSize = 25.sp,
            lineHeight = 32.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.02).sp,
            color = SaltTheme.colors.text,
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(DesignSpace.Xs))
            Text(
                text = subtitle,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = SaltTheme.colors.subText,
            )
        }
    }
}

/** 卡片内边距统一 16；页面左右边距统一 16。 */
val DesignPagePadding = PaddingValues(horizontal = DesignSpace.L)
