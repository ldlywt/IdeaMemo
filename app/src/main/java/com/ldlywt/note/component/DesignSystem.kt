package com.ldlywt.note.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import com.moriafly.salt.ui.SaltTheme

/**
 * 全 APP 重新设计令牌（设计空间 ideamemo-quan-appzhong-xin-she-ji）。
 *
 * 圆角分级，不全胶囊：标签 6 / 图标 8 / 行与功能卡 12 / 主按钮 14 /
 * 卡片与输入坞 16 / 抽屉 20。间距只用 4/8/12/16/24/32/48，组内 < 组间。
 * 图标统一 36dp 描边框、不上彩底；颜色只留给主动作与选中态。
 * 衬线只出现在情感时刻（欢迎 / 一封信 / 详情标题），元信息用等宽。
 */
object DesignRadius {
    val Tag = 6.dp
    val Icon = 8.dp
    val Row = 12.dp
    val Button = 14.dp
    val Card = 16.dp
    val Drawer = 20.dp
}

object DesignSpace {
    val Xs = 4.dp
    val S = 8.dp
    val M = 12.dp
    val L = 16.dp
    val Xl = 24.dp
    val Xxl = 32.dp
    val Xxxl = 48.dp
}

/** 衬线展示体：欢迎页 / 一封信 / 详情标题等情感时刻。 */
val DesignSerif: FontFamily = FontFamily.Serif

/** 等宽元信息体：日期 / 字数 / 计数。 */
val DesignMono: FontFamily = FontFamily.Monospace

/**
 * 统一图标位：36dp、8dp 圆角、1dp 描边、无彩色底。
 * [tint] 默认次文字色；主动作/选中态才传主题色。
 */
@Composable
fun DesignIconTile(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tint: Color = SaltTheme.colors.subText,
    borderColor: Color = SaltTheme.colors.stroke,
) {
    Box(
        modifier = modifier
            .size(36.dp)
            .clip(RoundedCornerShape(DesignRadius.Icon))
            .border(1.dp, borderColor, RoundedCornerShape(DesignRadius.Icon)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
    }
}

/** 分区小标签：11sp 等宽、字距拉开、次文字色。组间间距由调用方给 24。 */
@Composable
fun DesignSectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier.padding(horizontal = 2.dp),
        fontSize = 11.sp,
        fontFamily = DesignMono,
        letterSpacing = 1.6.sp,
        color = SaltTheme.colors.subText,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * 唯一主按钮：14dp 圆角、主题色实底、无渐变、无发光，
 * 轻柔中性投影由调用方需要时另加。页面内至多一个。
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
        .heightIn(min = 52.dp)
        .clip(RoundedCornerShape(DesignRadius.Button))
        .background(if (enabled) palette.strong else palette.track)
    if (enabled) box = box.motionClickable(haptic = true) { onClick() }
    Box(
        modifier = box
            .padding(horizontal = DesignSpace.L, vertical = DesignSpace.M),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = if (enabled) palette.onStrong else SaltTheme.colors.subText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 次按钮：描边、无底色，12dp 圆角。 */
@Composable
fun DesignGhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(DesignRadius.Row))
            .border(1.dp, SaltTheme.colors.stroke, RoundedCornerShape(DesignRadius.Row))
            .motionClickable(haptic = true) { onClick() }
            .padding(horizontal = DesignSpace.L, vertical = DesignSpace.M),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = SaltTheme.colors.subText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 标签 chip：6dp 圆角、软底 + 主题色字（选中态反白）。 */
@Composable
fun DesignTagChip(
    text: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val palette = LocalAppPalette.current
    var box = modifier
        .clip(RoundedCornerShape(DesignRadius.Tag))
        .background(if (selected) palette.strong else palette.soft)
    if (onClick != null) box = box.motionClickable(haptic = true) { onClick() }
    Box(modifier = box.padding(horizontal = 10.dp, vertical = 5.dp)) {
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) palette.onStrong else palette.primary,
            maxLines = 1,
        )
    }
}

/**
 * 分组行（设置 / 薪火 / 标签 / 抽屉共用骨架）：
 * 白卡 12dp 圆角 + 1dp 描边，内边距 16/12，图标位 + 标题/副题 + 尾部。
 * 行与行之间由调用方给 8dp（组内），分组之间给 24dp（组间）。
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
        .heightIn(min = 56.dp)
        .clip(RoundedCornerShape(DesignRadius.Row))
        .background(SaltTheme.colors.subBackground)
        .border(
            1.dp,
            if (highlighted) palette.primary else SaltTheme.colors.stroke,
            RoundedCornerShape(DesignRadius.Row),
        )
    if (onClick != null) row = row.motionClickable(haptic = true) { onClick() }
    Row(
        modifier = row.padding(horizontal = DesignSpace.L, vertical = DesignSpace.M),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            DesignIconTile(icon = icon, tint = if (highlighted) palette.primary else SaltTheme.colors.subText)
            Spacer(Modifier.width(DesignSpace.M))
        }
        androidx.compose.foundation.layout.Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
                color = SaltTheme.colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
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
                fontSize = 12.sp,
                fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Normal,
                color = if (highlighted) palette.primary else endColor,
                maxLines = 1,
            )
        }
    }
}

/** 页面标题块：衬线 25sp + 12sp 次题，左对齐。 */
@Composable
fun DesignPageTitle(title: String, subtitle: String? = null, modifier: Modifier = Modifier) {
    androidx.compose.foundation.layout.Column(modifier = modifier) {
        Text(
            text = title,
            fontSize = 25.sp,
            lineHeight = 32.sp,
            fontWeight = FontWeight.Black,
            fontFamily = DesignSerif,
            color = SaltTheme.colors.text,
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(DesignSpace.Xs))
            Text(
                text = subtitle,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = SaltTheme.colors.subText,
            )
        }
    }
}

/** 卡片内边距统一 16；页面左右边距统一 16。 */
val DesignPagePadding = PaddingValues(horizontal = DesignSpace.L)
