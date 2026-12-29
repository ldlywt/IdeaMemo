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
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowRight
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
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastSumBy
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.component.DefaultTagDialog
import com.ldlywt.note.component.DesignMono
import com.ldlywt.note.component.LineIcon
import com.ldlywt.note.component.LineIconKind
import com.ldlywt.note.component.LoadingComponent
import com.ldlywt.note.component.RYScaffold
import com.ldlywt.note.ui.page.LocalMemosState
import com.ldlywt.note.ui.page.LocalTags
import com.ldlywt.note.ui.page.data.DataManagerViewModel
import com.ldlywt.note.ui.page.floating.FloatingBallManager
import com.ldlywt.note.ui.page.main.MainActivity
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.motion.Motion
import com.ldlywt.note.ui.motion.MotionEnterKind
import com.ldlywt.note.ui.motion.motionClickable
import com.ldlywt.note.ui.motion.motionEnter
import com.ldlywt.note.ui.motion.rememberMotionHaptics
import com.ldlywt.note.ui.theme.AppColorMode
import com.ldlywt.note.ui.theme.AppTheme
import com.ldlywt.note.ui.theme.AppThemeTokens
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.ldlywt.note.ui.theme.LocalThemeTokens
import com.ldlywt.note.ui.theme.themeTokensFor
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
// 设置页设计语言（底部导航设计稿）：白卡、统一线条图标无彩底、
// 每项只保留一个标题（行高 56，右侧当前值 / chevron / 开关）、组内分隔线、开关走
// 主题色，深色模式走主题。尺寸全部走 LocalDensityTokens（单一中间档，
// 36dp 图标块 / 56dp 行高下限，按 2K 大屏调，无密度切换）。
// ---------------------------------------------------------------------------

@Composable
private fun settingsCardColor(): Color = SaltTheme.colors.subBackground

/** 条目图标：统一线条图标集，底衬/线宽随主题（A 浅橙底 / B 无底细线 / C 便签双色 / D 深橙底 / E 青蓝描边）。 */
@Composable
private fun SettingsRowIcon(
    icon: LineIconKind? = null,
    painter: Painter? = null,
) {
    val tokens = LocalThemeTokens.current
    Box(
        modifier = Modifier.size(28.dp),
        contentAlignment = Alignment.Center
    ) {
        when {
            icon != null -> LineIcon(
                kind = icon,
                color = SaltTheme.colors.text,
                modifier = Modifier.size(26.dp)
            )
            painter != null -> Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(tokens.iconBackdropCorner))
                    .background(tokens.iconBackdrop)
                    .border(
                        width = if (tokens.iconStyle ==
                            com.ldlywt.note.ui.theme.ThemeIconStyle.TECH_OUTLINE
                        ) 1.dp else 0.dp,
                        color = if (tokens.iconStyle ==
                            com.ldlywt.note.ui.theme.ThemeIconStyle.TECH_OUTLINE
                        ) tokens.iconAccent.copy(alpha = 0.75f) else Color.Transparent,
                        shape = RoundedCornerShape(tokens.iconBackdropCorner),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painter,
                    contentDescription = null,
                    tint = SaltTheme.colors.text,
                    modifier = Modifier.size(19.dp)
                )
            }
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
            .height(1.dp)
            .background(SaltTheme.colors.stroke)
    )
}

/** 分组标题：卡片外部的灰色小字（与数据管理页一致）。 */
@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        fontSize = 13.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = SaltTheme.colors.subText,
        modifier = Modifier.padding(horizontal = 22.dp, vertical = 4.dp)
    )
}

/** 分组白卡：28dp 圆角、无描边，落在浅灰底上。 */
@Composable
private fun SettingsGroupCard(content: @Composable ColumnScope.() -> Unit) {
    val density = LocalDensityTokens.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = density.pagePaddingH)
            .clip(RoundedCornerShape(LocalThemeTokens.current.groupCorner))
            .background(settingsCardColor())
            .padding(vertical = density.groupCardPaddingV),
        content = content
    )
}

/** 行内只保留一个标题（设计稿：去掉小标题），右侧留当前值 / 箭头 / 开关。 */
@Composable
private fun SettingsRowTexts(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        fontSize = 16.5.sp,
        fontWeight = FontWeight.Normal,
        color = SaltTheme.colors.text,
        modifier = modifier,
    )
}

/** 普通条目行：线条图标 + 单标题 + 可选尾随值 + 弱化 chevron。 */
@Composable
private fun SettingsRow(
    title: String,
    onClick: () -> Unit,
    icon: LineIconKind? = null,
    painter: Painter? = null,
    trailingText: String? = null,
    showDivider: Boolean = false,
) {
    val density = LocalDensityTokens.current
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clickable { onClick() }
                .padding(horizontal = density.rowPaddingH, vertical = density.rowPaddingV),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SettingsRowIcon(icon = icon, painter = painter)
            Spacer(modifier = Modifier.width(density.rowIconGap))
            SettingsRowTexts(title = title, modifier = Modifier.weight(1f))
            if (!trailingText.isNullOrBlank()) {
                Text(
                    text = trailingText,
                    maxLines = 1,
                    softWrap = false,
                    fontSize = 14.5.sp,
                    color = SaltTheme.colors.subText
                )
                Spacer(modifier = Modifier.width(density.spaceXs))
            }
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = Color(0xFFC4C4C9),
                modifier = Modifier.size(18.dp)
            )
        }
        if (showDivider) SettingsRowDivider()
    }
}

/** 开关条目行：整行可点，开关走主题色。 */
@Composable
private fun SettingsSwitchRow(
    title: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    icon: LineIconKind? = null,
    trailingText: String? = null,
    painter: Painter? = null,
    showDivider: Boolean = false,
) {
    val palette = LocalAppPalette.current
    val density = LocalDensityTokens.current
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .motionClickable(haptic = true) { onChange(!checked) }
                .padding(horizontal = density.rowPaddingH, vertical = density.rowPaddingV),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SettingsRowIcon(icon = icon, painter = painter)
            Spacer(modifier = Modifier.width(density.rowIconGap))
            SettingsRowTexts(title = title, modifier = Modifier.weight(1f))
            if (!trailingText.isNullOrBlank()) {
                Text(
                    text = trailingText,
                    maxLines = 1,
                    softWrap = false,
                    fontSize = 13.sp,
                    color = SaltTheme.colors.subText
                )
                Spacer(modifier = Modifier.width(density.spaceS))
            }
            Switch(
                checked = checked,
                onCheckedChange = { onChange(it) },
                colors = SwitchDefaults.colors(
                    checkedTrackColor = palette.strong,
                    checkedThumbColor = palette.onStrong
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
    selectedItem: String,
    popupWidth: Int = 160,
    icon: LineIconKind? = null,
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
                    .heightIn(min = 56.dp)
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
                SettingsRowIcon(icon = icon, painter = painter)
                Spacer(modifier = Modifier.width(density.rowIconGap))
                SettingsRowTexts(title = title, modifier = Modifier.weight(1f))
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
                    modifier = Modifier.size(18.dp)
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
 * 配色模式三卡（参考 T3 Code）：跟随系统 / 浅色 / 深色并排可选，
 * 决定当前主题用浅色面还是深色面，与主题选择互不锁死。
 * 卡面预览取当前主题的浅/深两面：跟随系统为左右拼半，浅/深为整面。
 */
@Composable
private fun ColorModeCards(
    selected: AppColorMode,
    theme: AppTheme,
    onSelect: (AppColorMode) -> Unit,
    showDivider: Boolean = false,
) {
    val density = LocalDensityTokens.current
    val light = themeTokensFor(theme, dark = false)
    val dark = themeTokensFor(theme, dark = true)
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
                SettingsRowIcon(icon = LineIconKind.Appearance)
                Spacer(modifier = Modifier.width(density.rowIconGap))
                SettingsRowTexts(
                    title = stringResource(R.string.app_color_mode_title),
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(selected.labelRes),
                    maxLines = 1,
                    softWrap = false,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = LocalAppPalette.current.primary,
                )
            }
            Spacer(modifier = Modifier.height(density.blockSpacer))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(density.spaceS),
            ) {
                AppColorMode.entries.forEach { mode ->
                    val isSelected = mode == selected
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(LocalThemeTokens.current.rowCorner))
                            .background(if (isSelected) LocalAppPalette.current.soft else Color.Transparent)
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) LocalAppPalette.current.primary
                                else SaltTheme.colors.stroke,
                                shape = RoundedCornerShape(LocalThemeTokens.current.rowCorner),
                            )
                            .motionClickable(haptic = true) { onSelect(mode) }
                            .padding(vertical = density.spaceM),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // 预览：跟随=浅深拼半，浅色=浅面，深色=深面；内含气泡点示意配色
                        Box(
                            modifier = Modifier
                                .size(width = 52.dp, height = 36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, SaltTheme.colors.stroke, RoundedCornerShape(10.dp)),
                        ) {
                            when (mode) {
                                AppColorMode.SYSTEM -> Row(modifier = Modifier.fillMaxWidth()) {
                                    ModePreviewFace(light, Modifier.weight(1f))
                                    ModePreviewFace(dark, Modifier.weight(1f))
                                }
                                AppColorMode.LIGHT -> ModePreviewFace(light, Modifier.fillMaxWidth())
                                AppColorMode.DARK -> ModePreviewFace(dark, Modifier.fillMaxWidth())
                            }
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(3.dp)
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(LocalAppPalette.current.strong),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = LocalAppPalette.current.onStrong,
                                        modifier = Modifier.size(11.dp),
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(density.spaceS))
                        Text(
                            text = stringResource(mode.labelRes),
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) SaltTheme.colors.text else SaltTheme.colors.subText,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
        if (showDivider) SettingsRowDivider()
    }
}

/** 配色模式卡的一面预览：底色 + 气泡条 + 主色点。 */
@Composable
private fun ModePreviewFace(tokens: AppThemeTokens, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .height(36.dp)
            .background(tokens.base.background)
            .padding(5.dp),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(tokens.bubbleMe),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(tokens.palette.primary),
            )
        }
    }
}

/**
 * 主题双圆浅深预览网格（参考 T3 Code）：每套主题一个网格项，
 * 两个圆并排叠放展示浅色面与深色面（圆底=页面底、内点=主色、条=气泡），
 * 下方主题名；选中描边 + 右上勾选。双圆取 themeTokensFor 两面，与实际生效一致。
 */
@Composable
private fun AppThemeGrid(
    selected: AppTheme,
    onSelect: (AppTheme) -> Unit,
    showDivider: Boolean = false,
) {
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
                SettingsRowIcon(icon = LineIconKind.Palette)
                Spacer(modifier = Modifier.width(density.rowIconGap))
                SettingsRowTexts(
                    title = stringResource(R.string.app_theme_title),
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(selected.labelRes),
                    maxLines = 1,
                    softWrap = false,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = LocalAppPalette.current.primary,
                )
            }
            Spacer(modifier = Modifier.height(density.blockSpacer))
            AppTheme.entries.chunked(2).forEachIndexed { rowIndex, rowThemes ->
                if (rowIndex > 0) Spacer(modifier = Modifier.height(density.spaceS))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(density.spaceS),
                ) {
                    rowThemes.forEach { theme ->
                        ThemeGridItem(
                            theme = theme,
                            isSelected = theme == selected,
                            onClick = { onSelect(theme) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (rowThemes.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
        if (showDivider) SettingsRowDivider()
    }
}

@Composable
private fun ThemeGridItem(
    theme: AppTheme,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensityTokens.current
    val light = themeTokensFor(theme, dark = false)
    val dark = themeTokensFor(theme, dark = true)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(LocalThemeTokens.current.rowCorner))
            .background(if (isSelected) LocalAppPalette.current.soft else Color.Transparent)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) LocalAppPalette.current.primary else SaltTheme.colors.stroke,
                shape = RoundedCornerShape(LocalThemeTokens.current.rowCorner),
            )
            .motionClickable(haptic = true) { onClick() }
            .padding(vertical = density.spaceM),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 双圆：浅色圆左、深色圆右叠放
            Box(modifier = Modifier.size(width = 72.dp, height = 44.dp)) {
                ThemeFaceCircle(
                    tokens = light,
                    modifier = Modifier.align(Alignment.CenterStart),
                )
                ThemeFaceCircle(
                    tokens = dark,
                    modifier = Modifier.align(Alignment.CenterEnd),
                )
            }
            Spacer(modifier = Modifier.height(density.spaceS))
            Text(
                text = stringResource(theme.labelRes),
                fontSize = 13.5.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isSelected) SaltTheme.colors.text else SaltTheme.colors.subText,
                maxLines = 1,
                softWrap = false,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(theme.descRes),
                fontSize = 11.sp,
                color = SaltTheme.colors.subText,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = density.spaceS),
            )
        }
        if (isSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(density.spaceS)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(LocalAppPalette.current.strong),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = LocalAppPalette.current.onStrong,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
    }
}

/** 双圆中的一圆：页面底色圆 + 气泡条 + 主色点，描边用该面 stroke。 */
@Composable
private fun ThemeFaceCircle(tokens: AppThemeTokens, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(tokens.base.background)
            .border(1.dp, tokens.base.stroke, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .width(20.dp)
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(tokens.bubbleMe),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(tokens.palette.primary),
            )
        }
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
    val languagePopupMenuState = rememberPopupState()
    val fontScalePopupMenuState = rememberPopupState()
    val tagSortPopupMenuState = rememberPopupState()
    val settingsViewModel = hiltViewModel<SettingsViewModel>()
    val biometricAuthState by settingsViewModel.biometricAuthState.collectAsState()
    val appTheme by SettingsPreferences.appTheme.collectAsState(AppTheme.WARM_ORANGE)
    val colorMode by SettingsPreferences.colorMode.collectAsState(AppColorMode.SYSTEM)
    val fontScale by SettingsPreferences.fontScale.collectAsState(100)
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

            item { SectionHeader(text = stringResource(R.string.settings_section_appearance)) }
            item {
                SettingsGroupCard {
                    ColorModeCards(
                        selected = colorMode,
                        theme = appTheme,
                        onSelect = { mode ->
                            scope.launch {
                                SettingsPreferences.changeColorMode(mode)
                            }
                        },
                        showDivider = true,
                    )
                    AppThemeGrid(
                        selected = appTheme,
                        onSelect = { theme ->
                            scope.launch {
                                SettingsPreferences.changeAppTheme(theme)
                            }
                        },
                        showDivider = true,
                    )

                    SettingsPopupRow(
                        state = fontScalePopupMenuState,
                        icon = LineIconKind.Font,
                        title = stringResource(R.string.font_scale),
                        selectedItem = fontScaleLabel(fontScale),
                        popupWidth = 160,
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
                        icon = LineIconKind.Language,
                        title = stringResource(R.string.language_switcher_text),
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
                        icon = LineIconKind.Tag,
                        title = stringResource(R.string.tag_sort),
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
                        icon = LineIconKind.Link,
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
                        icon = LineIconKind.Chat,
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
                        icon = LineIconKind.Ball,
                        showDivider = true,
                    )

                    SettingsRow(
                        onClick = { showDefaultTagDialog = true },
                        title = stringResource(R.string.default_tag),
                        trailingText = if (defaultTag.isBlank()) null
                        else TopicUtils.displayTag(defaultTag),
                        icon = LineIconKind.Tag,
                    )
                }
            }

            item { SectionHeader(text = stringResource(R.string.safe)) }
            item {
                SettingsGroupCard {
                    SettingsSwitchRow(
                        checked = biometricAuthState,
                        icon = LineIconKind.Fingerprint,
                        onChange = {
                            settingsViewModel.showBiometricPrompt(context as MainActivity)
                        },
                        title = R.string.biometric.str,
                        showDivider = true,
                    )
                    SettingsRow(
                        onClick = {
                            navController.navigate(Screen.DataManager)
                        },
                        title = R.string.local_data_manager.str,
                        icon = LineIconKind.Database,
                        showDivider = true,
                    )

                    SettingsRow(
                        onClick = {
                            navController.navigate(Screen.RecycleBin)
                        },
                        title = R.string.recycle_bin.str,
                        icon = LineIconKind.Trash,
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
                        icon = LineIconKind.Tag,
                        showDivider = true,
                    )

                    SettingsSwitchRow(
                        title = R.string.lan_share.str,
                        trailingText = if (isHttpServerRunning) "http://$serverIp:8080" else null,
                        checked = isHttpServerRunning,
                        icon = LineIconKind.Wifi,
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
                        icon = LineIconKind.Download,
                        showDivider = true,
                    )
                    SettingsRow(
                        onClick = {
                            context.openUrl("https://xhslink.com/m/6eJ9xE368Ja")
                        },
                        title = R.string.xiaohongshu.str,
                        painter = painterResource(id = R.drawable.ic_xiaohongshu),
                        showDivider = true,
                    )
                    SettingsRow(
                        onClick = {
                            navController.navigate(Screen.MoreInfo) { launchSingleTop = true }
                        },
                        title = stringResource(id = R.string.other),
                        icon = LineIconKind.Info,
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
            .background(SaltTheme.colors.subBackground, RoundedCornerShape(12.dp))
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
