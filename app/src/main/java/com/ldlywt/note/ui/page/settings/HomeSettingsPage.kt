@file:JvmName("SettingsPageKt")

package com.ldlywt.note.ui.page.settings

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Comment
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.FormatLineSpacing
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastSumBy
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.component.DefaultTagDialog
import com.ldlywt.note.component.LoadingComponent
import com.ldlywt.note.component.RYScaffold
import com.ldlywt.note.ui.page.LocalMemosState
import com.ldlywt.note.ui.page.LocalTags
import com.ldlywt.note.ui.page.data.DataManagerViewModel
import com.ldlywt.note.ui.page.floating.FloatingBallManager
import com.ldlywt.note.ui.page.main.MainActivity
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.theme.AccentColor
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.ldlywt.note.ui.theme.StyleTheme
import com.ldlywt.note.ui.theme.UiDensity
import com.ldlywt.note.ui.theme.styleColorsFor
import com.ldlywt.note.utils.DonateUtils
import com.ldlywt.note.utils.HttpServer
import com.ldlywt.note.utils.LanguageUtils
import com.ldlywt.note.utils.SettingsPreferences
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.TagSortMode
import com.ldlywt.note.utils.Tools
import com.ldlywt.note.utils.TopicUtils
import com.ldlywt.note.utils.openUrl
import com.ldlywt.note.utils.str
import com.ldlywt.note.utils.toYYMMDD
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.UnstableSaltApi
import com.moriafly.salt.ui.popup.PopupMenu
import com.moriafly.salt.ui.popup.PopupMenuItem
import com.moriafly.salt.ui.popup.PopupState
import com.moriafly.salt.ui.popup.rememberPopupState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale


@Composable
fun SettingsPage(
    navController: NavHostController,
    onOpenDrawer: () -> Unit
) {
    RYScaffold(
        title = R.string.settings.str,
        navigationIcon = {
            IconButton(onClick = onOpenDrawer) {
                Icon(
                    imageVector = Icons.Rounded.Menu,
                    contentDescription = "Menu",
                    tint = SaltTheme.colors.text
                )
            }
        },
        content = {
            SettingsPreferenceScreen(navController)
        }
    )
}

// ---------------------------------------------------------------------------
// 设置页设计语言（与数据管理页一致）：白卡柔和阴影、圆角方形浅底分色图标、
// 标题 16sp SemiBold + 副标题 13sp、组内缩进分隔线、chevron 弱化、开关走
// 主题色，深色模式走主题。尺寸全部走 LocalDensityTokens（标准/紧凑两档，
// 标准档 = 原 40dp 图标块 / 68dp 行高，紧凑档 = 32dp / 44dp 下限）。
// ---------------------------------------------------------------------------

/** 语义分色：湖蓝（深色模式下提亮）。 */
@Composable
private fun settingsBlue(): Color =
    if (LocalAppPalette.current.isDark) Color(0xFF5AB0E6) else Color(0xFF1E7FB8)

/** 语义分色：紫罗兰（深色模式下提亮）。 */
@Composable
private fun settingsViolet(): Color =
    if (LocalAppPalette.current.isDark) Color(0xFFA986FF) else Color(0xFF7B4FD6)

/** 语义分色：青绿（深色模式下提亮）。 */
@Composable
private fun settingsTeal(): Color =
    if (LocalAppPalette.current.isDark) Color(0xFF3CC9D1) else Color(0xFF0E8E96)

/** 语义分色：玫红（深色模式下提亮）。 */
@Composable
private fun settingsRose(): Color =
    if (LocalAppPalette.current.isDark) Color(0xFFF08BB4) else Color(0xFFD6336C)

/** 语义分色：琥珀（深色模式下提亮）。 */
@Composable
private fun settingsAmber(): Color =
    if (LocalAppPalette.current.isDark) Color(0xFFF2B04E) else Color(0xFFB7791F)

/** 语义分色：靛蓝（深色模式下提亮）。 */
@Composable
private fun settingsIndigo(): Color =
    if (LocalAppPalette.current.isDark) Color(0xFF8E9BFF) else Color(0xFF4C5BD4)

/** 语义分色：砖红（深色模式下提亮）。 */
@Composable
private fun settingsRed(): Color =
    if (LocalAppPalette.current.isDark) Color(0xFFF08A80) else Color(0xFFC0392B)

@Composable
private fun settingsCardColor(): Color {
    val palette = LocalAppPalette.current
    return if (palette.isDark) SaltTheme.colors.subBackground else Color.White
}

/** 条目图标：圆角方形浅 tint 底 + 同色线性图标（矢量 / drawable 二选一，尺寸走密度 token）。 */
@Composable
private fun SettingsRowIcon(
    accent: Color,
    icon: ImageVector? = null,
    painter: Painter? = null,
) {
    val isDark = LocalAppPalette.current.isDark
    val density = LocalDensityTokens.current
    Box(
        modifier = Modifier
            .size(density.iconBox)
            .clip(RoundedCornerShape(density.iconBoxCorner))
            .background(accent.copy(alpha = if (isDark) 0.18f else 0.10f)),
        contentAlignment = Alignment.Center
    ) {
        when {
            icon != null -> Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(density.iconGlyph)
            )
            painter != null -> Icon(
                painter = painter,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(density.iconGlyph)
            )
        }
    }
}

/** 组内分隔线：左缩进与文字对齐。 */
@Composable
private fun SettingsRowDivider() {
    val density = LocalDensityTokens.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = density.rowDividerIndent, end = density.rowPaddingH)
            .height(0.5.dp)
            .background(SaltTheme.colors.subText.copy(alpha = 0.15f))
    )
}

/** 分组标题：卡片外部的灰色小字（与数据管理页一致）。 */
@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = SaltTheme.colors.subText,
        modifier = Modifier.padding(horizontal = LocalDensityTokens.current.sectionHeaderPaddingH, vertical = 2.dp)
    )
}

/** 分组白卡：柔和阴影，深色走主题底色，圆角/边距走密度 token。 */
@Composable
private fun SettingsGroupCard(content: @Composable ColumnScope.() -> Unit) {
    val density = LocalDensityTokens.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = density.pagePaddingH)
            .shadow(elevation = 2.dp, shape = RoundedCornerShape(density.groupCardCorner), clip = false)
            .clip(RoundedCornerShape(density.groupCardCorner))
            .background(settingsCardColor())
            .padding(vertical = density.groupCardPaddingV),
        content = content
    )
}

/** 行内标题 + 副标题（当前值或说明文案）。 */
@Composable
private fun SettingsRowTexts(title: String, desc: String?, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = title,
            maxLines = 1,
            softWrap = false,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = SaltTheme.colors.text
        )
        if (!desc.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = desc,
                fontSize = 13.sp,
                lineHeight = 17.sp,
                color = SaltTheme.colors.subText
            )
        }
    }
}

/** 普通条目行：分色图标 + 标题/副标题 + 可选尾随值 + 弱化 chevron。 */
@Composable
private fun SettingsRow(
    title: String,
    desc: String?,
    accent: Color,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    painter: Painter? = null,
    trailingText: String? = null,
    showDivider: Boolean = false,
) {
    val density = LocalDensityTokens.current
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = density.rowMinHeight)
                .clickable { onClick() }
                .padding(horizontal = density.rowPaddingH, vertical = density.rowPaddingV),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SettingsRowIcon(accent = accent, icon = icon, painter = painter)
            Spacer(modifier = Modifier.width(density.rowIconGap))
            SettingsRowTexts(title = title, desc = desc, modifier = Modifier.weight(1f))
            if (!trailingText.isNullOrBlank()) {
                Text(
                    text = trailingText,
                    maxLines = 1,
                    softWrap = false,
                    fontSize = 13.sp,
                    color = SaltTheme.colors.subText
                )
                Spacer(modifier = Modifier.width(density.spaceXs))
            }
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = SaltTheme.colors.subText.copy(alpha = 0.6f),
                modifier = Modifier.size(density.iconGlyph - 2.dp)
            )
        }
        if (showDivider) SettingsRowDivider()
    }
}

/** 开关条目行：整行可点，开关走主题色。 */
@Composable
private fun SettingsSwitchRow(
    title: String,
    desc: String?,
    accent: Color,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    icon: ImageVector? = null,
    painter: Painter? = null,
    showDivider: Boolean = false,
) {
    val palette = LocalAppPalette.current
    val density = LocalDensityTokens.current
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = density.rowMinHeight)
                .clickable { onChange(!checked) }
                .padding(horizontal = density.rowPaddingH, vertical = density.rowPaddingV),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SettingsRowIcon(accent = accent, icon = icon, painter = painter)
            Spacer(modifier = Modifier.width(density.rowIconGap))
            SettingsRowTexts(title = title, desc = desc, modifier = Modifier.weight(1f))
            Switch(
                checked = checked,
                onCheckedChange = { onChange(it) },
                colors = SwitchDefaults.colors(
                    checkedTrackColor = palette.primary,
                    checkedThumbColor = Color.White
                )
            )
        }
        if (showDivider) SettingsRowDivider()
    }
}

/**
 * 弹出菜单条目行：呈现与普通行一致，尾随当前值 + 弱化下拉箭头；
 * 弹窗展开/定位逻辑与原 ItemPopup 相同（点击位置决定弹窗横向偏移）。
 */
@OptIn(UnstableSaltApi::class)
@Composable
private fun SettingsPopupRow(
    state: PopupState,
    title: String,
    desc: String?,
    selectedItem: String,
    accent: Color,
    popupWidth: Int = 160,
    icon: ImageVector? = null,
    painter: Painter? = null,
    showDivider: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensityTokens.current
    Column {
        Box {
            val clickOffsetX = remember { mutableFloatStateOf(0f) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = density.rowMinHeight)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { offset ->
                                clickOffsetX.floatValue = offset.x
                                state.expend()
                            }
                        )
                    }
                    .padding(horizontal = density.rowPaddingH, vertical = density.rowPaddingV),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SettingsRowIcon(accent = accent, icon = icon, painter = painter)
                Spacer(modifier = Modifier.width(density.rowIconGap))
                SettingsRowTexts(title = title, desc = desc, modifier = Modifier.weight(1f))
                if (selectedItem.isNotBlank()) {
                    Text(
                        text = selectedItem,
                        maxLines = 1,
                        softWrap = false,
                        fontSize = 13.sp,
                        color = SaltTheme.colors.subText
                    )
                    Spacer(modifier = Modifier.width(density.spaceXs))
                }
                Icon(
                    imageVector = Icons.Outlined.KeyboardArrowDown,
                    contentDescription = null,
                    tint = SaltTheme.colors.subText.copy(alpha = 0.6f),
                    modifier = Modifier.size(density.iconGlyph - 2.dp)
                )
            }
            PopupMenu(
                modifier = Modifier.width(popupWidth.dp),
                expanded = state.expend,
                onDismissRequest = {
                    state.dismiss()
                },
                offset = DpOffset(
                    Tools().calPopupLocation(
                        context.resources.displayMetrics.density,
                        clickOffsetX.floatValue,
                        popupWidth,
                        LocalConfiguration.current.screenWidthDp
                    ).dp,
                    0.dp
                ),
            ) {
                content()
            }
        }
        if (showDivider) SettingsRowDivider()
    }
}

/**
 * 顶部 Pro 卡：主题色渐变 + 半透明圆装饰，圆角 24。
 * 已开通显示已激活徽章与权益文案（无到期字段，不编造）；未开通显示开通引导。
 * 整卡点击进 Pro 页，与抽屉入口逻辑一致。
 */
@Composable
private fun SettingsProCard(
    proActivated: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalAppPalette.current
    val density = LocalDensityTokens.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = density.pagePaddingH)
            .shadow(elevation = 6.dp, shape = RoundedCornerShape(density.groupCardCorner + 4.dp), clip = false)
            .clip(RoundedCornerShape(density.groupCardCorner + 4.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(lerp(palette.primary, Color.Black, 0.28f), palette.primary)
                )
            )
            .clickable { onClick() }
    ) {
        // 半透明圆装饰（裁剪在卡内）
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 60.dp, y = (-80).dp)
                .size(200.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.10f))
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 30.dp, y = 90.dp)
                .size(180.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
        )
        Row(
            modifier = Modifier.padding(horizontal = density.bannerPaddingH, vertical = density.bannerPaddingV),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(density.logoBox)
                    .clip(RoundedCornerShape(density.groupCardCorner - 6.dp))
                    .background(Color.White.copy(alpha = 0.16f))
                    .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(density.groupCardCorner - 6.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(density.logoGlyph)
                )
            }
            Spacer(modifier = Modifier.width(density.spaceM))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.pro_title),
                        fontSize = 17.sp,
                        maxLines = 1,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    if (proActivated) {
                        Spacer(modifier = Modifier.width(density.spaceS))
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f))
                                .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                                .padding(horizontal = density.spaceS - 1.dp, vertical = density.spaceXs - 1.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(density.spaceXs - 1.dp))
                            Text(
                                text = stringResource(R.string.pro_activated),
                                fontSize = 10.sp,
                                maxLines = 1,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(density.spaceXs))
                Text(
                    text = stringResource(
                        if (proActivated) R.string.settings_pro_activated_sub
                        else R.string.settings_pro_sub
                    ),
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
            Spacer(modifier = Modifier.width(density.spaceS))
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.8f),
                modifier = Modifier.size(density.iconGlyph)
            )
        }
    }
}

/** 6 种全 App 主题色选择：点击即切换全局配色，色板圆点选中描边。 */
@Composable
private fun AccentColorPicker(
    selected: AccentColor,
    onSelect: (AccentColor) -> Unit,
    showDivider: Boolean = false,
) {
    val palette = LocalAppPalette.current
    val density = LocalDensityTokens.current
    Column {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = density.rowPaddingH, vertical = density.rowPaddingV),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SettingsRowIcon(
                    accent = palette.primary,
                    painter = painterResource(id = R.drawable.color),
                )
                Spacer(modifier = Modifier.width(density.rowIconGap))
                SettingsRowTexts(
                    title = stringResource(R.string.accent_color_title),
                    desc = stringResource(R.string.accent_color_sub),
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(selected.labelRes),
                    maxLines = 1,
                    softWrap = false,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.primary,
                )
            }
            Spacer(modifier = Modifier.height(density.blockSpacer))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AccentColor.entries.forEach { color ->
                    val isSelected = color == selected
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) palette.soft else Color.Transparent)
                            .border(
                                width = if (isSelected) 2.dp else 0.dp,
                                color = if (isSelected) color.swatch else Color.Transparent,
                                shape = CircleShape,
                            )
                            .clickable { onSelect(color) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(density.pickerDot)
                                .clip(CircleShape)
                                .background(color.swatch),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(density.iconGlyph - 2.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
        if (showDivider) SettingsRowDivider()
    }
}

/** 4 套全局风格主题选择：默认 / 暗夜萤光 / 深海极光 / 柔雾晨光，点击即切换整包配色。 */
@Composable
private fun StyleThemePicker(
    selected: StyleTheme,
    onSelect: (StyleTheme) -> Unit,
    showDivider: Boolean = false,
) {
    val accent = settingsViolet()
    val density = LocalDensityTokens.current
    Column {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = density.rowPaddingH, vertical = density.rowPaddingV),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SettingsRowIcon(
                    accent = accent,
                    painter = painterResource(id = R.drawable.app_theme),
                )
                Spacer(modifier = Modifier.width(density.rowIconGap))
                SettingsRowTexts(
                    title = stringResource(R.string.style_theme_title),
                    desc = null,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(selected.labelRes),
                    maxLines = 1,
                    softWrap = false,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = styleColorsFor(selected)?.palette?.primary ?: LocalAppPalette.current.primary,
                )
            }
            Spacer(modifier = Modifier.height(density.blockSpacer))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                StyleTheme.entries.forEach { theme ->
                    val colors = styleColorsFor(theme)
                    val bg = colors?.background ?: theme.swatchBackground
                    val themeAccent = colors?.palette?.primary ?: theme.swatch
                    val isSelected = theme == selected
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = density.spaceXs - 1.dp)
                            .clip(RoundedCornerShape(density.groupCardCorner - 6.dp))
                            .background(if (isSelected) themeAccent.copy(alpha = 0.10f) else Color.Transparent)
                            .border(
                                width = if (isSelected) 1.5.dp else 0.dp,
                                color = if (isSelected) themeAccent else Color.Transparent,
                                shape = RoundedCornerShape(density.groupCardCorner - 6.dp),
                            )
                            .clickable { onSelect(theme) }
                            .padding(vertical = density.spaceS),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // 迷你预览：主题底色 + 强调色圆点，选中时右上角小勾
                        Box(
                            modifier = Modifier
                                .size(width = density.stylePreviewWidth, height = density.stylePreviewHeight)
                                .clip(RoundedCornerShape(density.iconBoxCorner - 2.dp))
                                .background(bg)
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) themeAccent else SaltTheme.colors.stroke,
                                    shape = RoundedCornerShape(density.iconBoxCorner - 2.dp),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(themeAccent),
                            )
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(density.spaceXs - 1.dp)
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(themeAccent),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(10.dp),
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(density.spaceS - 2.dp))
                        Text(
                            text = stringResource(theme.labelRes),
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) themeAccent else SaltTheme.colors.subText,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        if (showDivider) SettingsRowDivider()
    }
}

data class SettingsBean(val title: Int, val imageVector: ImageVector, val onClick: () -> Unit)

@SuppressLint("StateFlowValueCalledInComposition")
@OptIn(UnstableSaltApi::class)
@Composable
fun SettingsPreferenceScreen(navController: NavHostController) {
    val noteState = LocalMemosState.current
    val dataViewModel = hiltViewModel<DataManagerViewModel>()

    val context = LocalContext.current
    val themeModePopupMenuState = rememberPopupState()
    val languagePopupMenuState = rememberPopupState()
    val fontScalePopupMenuState = rememberPopupState()
    val densityPopupMenuState = rememberPopupState()
    val tagSortPopupMenuState = rememberPopupState()
    val settingsViewModel = hiltViewModel<SettingsViewModel>()
    val biometricAuthState by settingsViewModel.biometricAuthState.collectAsState()
    val proActivated by SharedPreferencesUtils.proActivated.collectAsState(false)
    val accentColor by SettingsPreferences.accentColor.collectAsState(AccentColor.GREEN)
    val styleTheme by SettingsPreferences.styleTheme.collectAsState(StyleTheme.DEFAULT)
    val themeMode by SettingsPreferences.themeMode.collectAsState(SettingsPreferences.ThemeMode.SYSTEM)
    val fontScale by SettingsPreferences.fontScale.collectAsState(100)
    val uiDensity by SettingsPreferences.uiDensity.collectAsState(UiDensity.COMPACT)
    val autoLinkEnabled by SettingsPreferences.autoLinkEnabled.collectAsState(true)
    val floatingBallEnabled by SettingsPreferences.floatingBallEnabled.collectAsState(false)
    val showCommentCard by SettingsPreferences.showCommentCard.collectAsState(true)
    val tagSortMode by SharedPreferencesUtils.tagSortMode.collectAsState(TagSortMode.RECENT)
    val defaultTag by SharedPreferencesUtils.defaultTag.collectAsState("")
    var showDefaultTagDialog by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val versionName = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty()
    }

    // 从系统悬浮窗权限页返回后，只有真正获得权限才打开悬浮球
    val overlayPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        val granted = FloatingBallManager.canDrawOverlays(context)
        scope.launch {
            SettingsPreferences.changeFloatingBallEnabled(granted)
        }
        if (granted) {
            FloatingBallManager.start(context)
        } else {
            FloatingBallManager.stop(context)
        }
    }

    var isLoading by remember { mutableStateOf(false) }
    var isSuccess by remember { mutableStateOf(false) }
    var fixTagProgress by remember { mutableStateOf<Float?>(null) }

    var isHttpServerRunning by remember { mutableStateOf(HttpServer.isRunning()) }
    var serverIp by remember { mutableStateOf(HttpServer.getIpAddress()) }

    LoadingComponent(
        isLoading = isLoading,
        isSuccess = isSuccess,
        progress = fixTagProgress,
        onFinished = {
            isLoading = false
            isSuccess = false
            fixTagProgress = null
        }
    )

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(LocalDensityTokens.current.sectionGap),
        content = {

            item {
                SettingsProCard(
                    proActivated = proActivated,
                    onClick = { navController.navigate(Screen.DonatePage) }
                )
            }

            item { SectionHeader(text = stringResource(R.string.settings_section_appearance)) }
            item {
                SettingsGroupCard {
                    StyleThemePicker(
                        selected = styleTheme,
                        onSelect = { theme ->
                            scope.launch {
                                SettingsPreferences.changeStyleTheme(theme)
                            }
                        },
                        showDivider = true,
                    )
                    // 风格主题接管整包配色时，强调色与深浅模式不再生效，隐藏避免误导
                    if (styleTheme == StyleTheme.DEFAULT) {
                        AccentColorPicker(
                            selected = accentColor,
                            onSelect = { color ->
                                scope.launch {
                                    SettingsPreferences.changeAccentColor(color)
                                }
                            },
                            showDivider = true,
                        )
                        SettingsPopupRow(
                            state = themeModePopupMenuState,
                            painter = painterResource(id = R.drawable.app_theme),
                            accent = settingsIndigo(),
                            title = stringResource(R.string.theme_mode_switcher_text),
                            desc = null,
                            selectedItem = stringResource(id = themeMode.resId),
                            popupWidth = 140,
                            showDivider = true,
                        ) {

                            val options =
                                SettingsPreferences.ThemeMode.entries.map { stringResource(id = it.resId) }
                            val selectedIndex = SettingsPreferences.ThemeMode.entries.indexOf(themeMode)

                            options.forEachIndexed { index, label ->
                                PopupMenuItem(
                                    onClick = {
                                        scope.launch {
                                            SettingsPreferences.changeThemeMode(SettingsPreferences.ThemeMode.entries[index])
                                        }
                                        themeModePopupMenuState.dismiss()
                                    },
                                    selected = selectedIndex == index,
                                    text = label,
                                    iconColor = SaltTheme.colors.text
                                )
                            }
                        }
                    }

                    SettingsPopupRow(
                        state = fontScalePopupMenuState,
                        icon = Icons.Outlined.FormatSize,
                        accent = settingsTeal(),
                        title = stringResource(R.string.font_scale),
                        desc = null,
                        selectedItem = fontScaleLabel(fontScale),
                        popupWidth = 160,
                        showDivider = true,
                    ) {
                        SettingsPreferences.fontScaleOptions.forEach { option ->
                            PopupMenuItem(
                                onClick = {
                                    scope.launch {
                                        SettingsPreferences.changeFontScale(option)
                                    }
                                    fontScalePopupMenuState.dismiss()
                                },
                                selected = fontScale == option,
                                text = fontScaleLabel(option),
                                iconColor = SaltTheme.colors.text
                            )
                        }
                    }

                    // 界面密度：独立于正文字号，默认紧凑，可切回标准
                    SettingsPopupRow(
                        state = densityPopupMenuState,
                        icon = Icons.Outlined.FormatLineSpacing,
                        accent = settingsBlue(),
                        title = stringResource(R.string.ui_density),
                        desc = stringResource(R.string.ui_density_sub),
                        selectedItem = stringResource(uiDensity.labelRes),
                        popupWidth = 160
                    ) {
                        UiDensity.entries.forEach { option ->
                            PopupMenuItem(
                                onClick = {
                                    scope.launch {
                                        SettingsPreferences.changeUiDensity(option)
                                    }
                                    densityPopupMenuState.dismiss()
                                },
                                selected = uiDensity == option,
                                text = stringResource(option.labelRes),
                                iconColor = SaltTheme.colors.text
                            )
                        }
                    }
                }
            }

            item { SectionHeader(text = stringResource(R.string.settings_section_general)) }
            item {
                SettingsGroupCard {

                    // 语言切换 Item
                    val currentLocale = LanguageUtils.getAppLocale(context)
                    val languageOptions = listOf(
                        stringResource(R.string.language_chinese) to Locale.SIMPLIFIED_CHINESE,
                        stringResource(R.string.language_english) to Locale.ENGLISH,
                        stringResource(R.string.language_traditional_chinese) to Locale.TRADITIONAL_CHINESE
                    )

                    val currentLanguageName = when (currentLocale.language) {
                        "zh" -> if (currentLocale.country == "TW" || currentLocale.country == "HK") stringResource(R.string.language_traditional_chinese) else stringResource(R.string.language_chinese)
                        "en" -> stringResource(R.string.language_english)
                        else -> stringResource(R.string.language_english)
                    }

                    SettingsPopupRow(
                        state = languagePopupMenuState,
                        icon = Icons.Outlined.Translate,
                        accent = settingsBlue(),
                        title = stringResource(R.string.language_switcher_text),
                        desc = null,
                        selectedItem = currentLanguageName,
                        popupWidth = 160,
                        showDivider = true,
                    ) {
                        languageOptions.forEach { (name, locale) ->
                            PopupMenuItem(
                                onClick = {
                                    LanguageUtils.setLanguage(context, locale)
                                    languagePopupMenuState.dismiss()
                                },
                                selected = currentLocale.language == locale.language &&
                                        (if (locale.language == "zh") currentLocale.country == locale.country else true),
                                text = name,
                                iconColor = SaltTheme.colors.text
                            )
                        }
                    }

                    SettingsPopupRow(
                        state = tagSortPopupMenuState,
                        icon = Icons.Outlined.Label,
                        accent = settingsAmber(),
                        title = stringResource(R.string.tag_sort),
                        desc = stringResource(R.string.tag_sort_sub),
                        selectedItem = stringResource(
                            if (tagSortMode == TagSortMode.PINYIN) R.string.tag_sort_pinyin
                            else R.string.tag_sort_recent
                        ),
                        popupWidth = 160,
                        showDivider = true,
                    ) {
                        val sortLabels = listOf(
                            TagSortMode.RECENT to stringResource(R.string.tag_sort_recent),
                            TagSortMode.PINYIN to stringResource(R.string.tag_sort_pinyin)
                        )
                        sortLabels.forEach { (mode, label) ->
                            PopupMenuItem(
                                onClick = {
                                    scope.launch {
                                        SharedPreferencesUtils.updateTagSortMode(mode)
                                    }
                                    tagSortPopupMenuState.dismiss()
                                },
                                selected = mode == tagSortMode,
                                text = label,
                                iconColor = SaltTheme.colors.text
                            )
                        }
                    }

                    SettingsSwitchRow(
                        checked = autoLinkEnabled,
                        onChange = { checked ->
                            scope.launch {
                                SettingsPreferences.changeAutoLink(checked)
                            }
                        },
                        title = stringResource(R.string.auto_link_switcher_text),
                        desc = stringResource(R.string.auto_link_switcher_sub),
                        icon = Icons.Outlined.Link,
                        accent = settingsTeal(),
                        showDivider = true,
                    )

                    SettingsSwitchRow(
                        checked = showCommentCard,
                        onChange = { checked ->
                            scope.launch {
                                SettingsPreferences.changeShowCommentCard(checked)
                            }
                        },
                        title = stringResource(R.string.show_comment_card),
                        desc = stringResource(R.string.show_comment_card_sub),
                        icon = Icons.Outlined.Comment,
                        accent = settingsRose(),
                    )
                }
            }

            item { SectionHeader(text = stringResource(R.string.settings_section_capture)) }
            item {
                SettingsGroupCard {
                    SettingsSwitchRow(
                        checked = floatingBallEnabled,
                        onChange = { checked ->
                            if (checked) {
                                if (FloatingBallManager.canDrawOverlays(context)) {
                                    scope.launch {
                                        SettingsPreferences.changeFloatingBallEnabled(true)
                                    }
                                    FloatingBallManager.start(context)
                                } else {
                                    overlayPermissionLauncher.launch(
                                        Intent(
                                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                            Uri.parse("package:${context.packageName}")
                                        )
                                    )
                                }
                            } else {
                                scope.launch {
                                    SettingsPreferences.changeFloatingBallEnabled(false)
                                }
                                FloatingBallManager.stop(context)
                            }
                        },
                        title = stringResource(R.string.floating_ball),
                        desc = stringResource(R.string.floating_ball_sub),
                        icon = Icons.Outlined.TouchApp,
                        accent = settingsViolet(),
                        showDivider = true,
                    )

                    SettingsRow(
                        onClick = { showDefaultTagDialog = true },
                        title = stringResource(R.string.default_tag),
                        desc = if (defaultTag.isBlank()) {
                            stringResource(R.string.default_tag_sub)
                        } else {
                            TopicUtils.displayTag(defaultTag)
                        },
                        icon = Icons.Outlined.Label,
                        accent = settingsAmber(),
                    )
                }
            }

            item { SectionHeader(text = stringResource(R.string.safe)) }
            item {
                SettingsGroupCard {
                    SettingsSwitchRow(
                        checked = biometricAuthState,
                        icon = Icons.Outlined.Fingerprint,
                        accent = settingsIndigo(),
                        onChange = {
                            settingsViewModel.showBiometricPrompt(context as MainActivity)
                        },
                        title = R.string.biometric.str,
                        desc = stringResource(R.string.settings_biometric_sub),
                        showDivider = true,
                    )
                    SettingsRow(
                        onClick = {
                            navController.navigate(Screen.DataManager)
                        },
                        title = R.string.local_data_manager.str,
                        desc = stringResource(R.string.settings_data_manager_sub),
                        painter = painterResource(id = R.drawable.ic_database),
                        accent = settingsBlue(),
                        showDivider = true,
                    )

                    SettingsRow(
                        onClick = {
                            navController.navigate(Screen.RecycleBin)
                        },
                        title = R.string.recycle_bin.str,
                        desc = stringResource(R.string.recycle_bin_empty_hint),
                        icon = Icons.Outlined.DeleteOutline,
                        accent = settingsRed(),
                        showDivider = true,
                    )

                    SettingsRow(
                        onClick = {
                            scope.launch {
                                isLoading = true
                                isSuccess = false
                                fixTagProgress = 0f
                                val start = System.currentTimeMillis()
                                dataViewModel.fixTag { progress ->
                                    fixTagProgress = progress
                                }
                                // 保证进度条至少可见约 600ms，避免瞬间完成看不到进度
                                val elapsed = System.currentTimeMillis() - start
                                if (elapsed < 600) delay(600 - elapsed)
                                fixTagProgress = 1f
                                isSuccess = true
                                isLoading = false
                            }
                        },
                        title = R.string.tag_fix.str,
                        desc = stringResource(R.string.settings_tag_fix_sub),
                        icon = Icons.Outlined.Label,
                        accent = settingsAmber(),
                        showDivider = true,
                    )

                    SettingsSwitchRow(
                        title = R.string.lan_share.str,
                        desc = if (isHttpServerRunning) "http://$serverIp:8080" else R.string.lan_share_sub.str,
                        checked = isHttpServerRunning,
                        icon = Icons.Outlined.Wifi,
                        accent = settingsTeal(),
                        onChange = {
                            if (it) {
                                HttpServer.start(noteState.notes)
                                serverIp = HttpServer.getIpAddress()
                            } else {
                                HttpServer.stop()
                            }
                            isHttpServerRunning = HttpServer.isRunning()
                        }
                    )

                }
            }

            item { SectionHeader(text = stringResource(R.string.other)) }
            item {
                SettingsGroupCard {
                    SettingsRow(
                        onClick = {
                            DonateUtils.openGooglePlay(
                                context
                            )
                        },
                        title = R.string.new_version.str,
                        desc = stringResource(R.string.settings_new_version_sub),
                        icon = Icons.Outlined.Download,
                        accent = settingsBlue(),
                        showDivider = true,
                    )
                    SettingsRow(
                        onClick = {
                            context.openUrl("https://xhslink.com/m/6eJ9xE368Ja")
                        },
                        title = R.string.xiaohongshu.str,
                        desc = stringResource(R.string.settings_xiaohongshu_sub),
                        painter = painterResource(id = R.drawable.ic_xiaohongshu),
                        accent = settingsRose(),
                        showDivider = true,
                    )
                    SettingsRow(
                        onClick = {
                            navController.navigate(Screen.MoreInfo) { launchSingleTop = true }
                        },
                        title = stringResource(id = R.string.other),
                        desc = stringResource(R.string.settings_more_sub),
                        icon = Icons.Outlined.Info,
                        accent = SaltTheme.colors.subText,
                    )
                }
            }

            item {
                // 底部版本信息：居中灰字，版本号取真实 versionName
                Text(
                    text = if (versionName.isBlank()) "IdeaMemo" else "IdeaMemo $versionName",
                    fontSize = 12.sp,
                    color = SaltTheme.colors.subText.copy(alpha = 0.7f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = LocalDensityTokens.current.sectionGap),
                    textAlign = TextAlign.Center
                )
            }

            item {
                Spacer(modifier = Modifier.height(120.dp))
            }
        })

    DefaultTagDialog(
        current = defaultTag,
        visible = showDefaultTagDialog,
        onDismissRequest = { showDefaultTagDialog = false },
        onConfirm = { newTag ->
            scope.launch { SharedPreferencesUtils.updateDefaultTag(newTag) }
        }
    )
}

@Composable
private fun fontScaleLabel(percent: Int): String = when (percent) {
    85 -> stringResource(R.string.font_scale_small)
    115 -> stringResource(R.string.font_scale_large)
    130 -> stringResource(R.string.font_scale_extra_large)
    else -> stringResource(R.string.font_scale_standard)
}

@Composable
fun SettingsHeadLayout() {
    val density = LocalDensityTokens.current
    val noteState = LocalMemosState.current
    val memos = noteState.notes
    val tags = LocalTags.current.filter { it.tag.isNotBlank() && !it.isCityTag }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = density.spaceL)
            .background(SaltTheme.colors.subBackground, RoundedCornerShape(density.groupCardCorner - 4.dp))
            .padding(vertical = density.spaceL)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val daysCount = memos.map { it.note.createTime.toYYMMDD() }.toSet().size
            val notesCount = memos.size
            val charactersCount = memos.fastSumBy { it.note.noteTitle?.length ?: 0 + it.note.content.length }
            val mediaCount = memos.fastSumBy { it.note.attachments.size }

            StatItem(R.string.dyas.str, daysCount.toString(), Modifier.weight(1f))
            StatItem(R.string.all_note.str, notesCount.toString(), Modifier.weight(1f))
            StatItem(R.string.characters.str, charactersCount.toString(), Modifier.weight(1f))
            StatItem(R.string.picture.str, mediaCount.toString(), Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(density.spaceM))

        // 标签统计：标签总数与一级分类数
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatItem(R.string.tag.str, tags.size.toString(), Modifier.weight(1f))
            StatItem(
                R.string.tag_category.str,
                tags.map { it.tag.substringBefore("/") }.toSet().size.toString(),
                Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StatItem(label: String, value: String, modifier: Modifier = Modifier) {
    val density = LocalDensityTokens.current
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = label,
            style = SaltTheme.textStyles.sub.copy(
                fontSize = 12.sp,
                color = SaltTheme.colors.subText,
                fontWeight = FontWeight.Normal
            )
        )
        Spacer(modifier = Modifier.height(density.spaceXs))
        Text(
            text = value,
            style = SaltTheme.textStyles.main.copy(
                fontSize = 18.sp,
                color = SaltTheme.colors.text,
                fontWeight = FontWeight.Bold
            )
        )
    }
}
