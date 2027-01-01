@file:JvmName("SettingsPageKt")

package com.ldlywt.note.ui.page.settings

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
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
import com.ldlywt.note.ui.motion.motionClickable
import com.ldlywt.note.ui.theme.AppColorMode
import com.ldlywt.note.ui.theme.AppTheme
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.ldlywt.note.ui.theme.LocalThemeTokens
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
import com.ldlywt.note.utils.toast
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

/** 条目图标：极简一套无底衬纯线条，换主题色只换选中色，形状不变。 */
@Composable
private fun SettingsRowIcon(
    icon: LineIconKind? = null,
    painter: Painter? = null,
) {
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
            painter != null -> Icon(
                painter = painter,
                contentDescription = null,
                tint = SaltTheme.colors.text,
                modifier = Modifier.size(22.dp)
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
 * 外观区（设计稿 ideamemo-wai-guan-she-zhi-xiao-yuan-dian）：不用大卡片，
 * 深浅模式一条分段控件 + 主题色一行 32dp 小圆点，整个外观区约 164dp，
 * 下面的设置不用滚动就能看到。图标固定极简一套，不再有图标样式选择。
 */

/** 外观区小标签行：左标题、右当前值（主题色 ink）。 */
@Composable
private fun AppearanceLabelRow(title: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
            color = SaltTheme.colors.subText,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = LocalAppPalette.current.primary,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/**
 * 深浅模式分段控件：跟随系统 / 浅色 / 深色一条，高 52dp
 * （外框圆角 18、内边距 4，选中滑块圆角 14 带轻阴影，滑动切换）。
 */
@Composable
private fun ColorModeSegmented(
    selected: AppColorMode,
    systemDark: Boolean,
    onSelect: (AppColorMode) -> Unit,
    showDivider: Boolean = false,
) {
    val density = LocalDensityTokens.current
    val tokens = LocalThemeTokens.current
    val valueText = when (selected) {
        AppColorMode.SYSTEM -> stringResource(
            if (systemDark) R.string.app_color_mode_system_dark
            else R.string.app_color_mode_system_light
        )
        else -> stringResource(selected.labelRes)
    }
    Column {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = density.rowPaddingH, vertical = density.rowPaddingV),
        ) {
            AppearanceLabelRow(
                title = stringResource(R.string.app_color_mode_title),
                value = valueText,
            )
            Spacer(modifier = Modifier.height(density.spaceS))
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(tokens.inputBackground)
                    .padding(4.dp),
            ) {
                val segmentWidth = maxWidth / AppColorMode.entries.size
                val thumbOffset by animateDpAsState(
                    targetValue = segmentWidth * selected.ordinal,
                    animationSpec = tween(320, easing = CubicBezierEasing(0.3f, 1.2f, 0.4f, 1f)),
                    label = "colorModeThumb",
                )
                Box(
                    modifier = Modifier
                        .offset(x = thumbOffset)
                        .width(segmentWidth)
                        .height(44.dp)
                        .shadow(2.dp, RoundedCornerShape(14.dp))
                        .clip(RoundedCornerShape(14.dp))
                        .background(tokens.base.popup),
                )
                Row(modifier = Modifier.fillMaxWidth()) {
                    AppColorMode.entries.forEach { mode ->
                        val isSelected = mode == selected
                        val contentColor =
                            if (isSelected) SaltTheme.colors.text else SaltTheme.colors.subText
                        val modeLabel = stringResource(mode.labelRes)
                        Row(
                            modifier = Modifier
                                .width(segmentWidth)
                                .height(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .semantics {
                                    contentDescription = modeLabel
                                    role = Role.RadioButton
                                    this.selected = isSelected
                                }
                                .motionClickable(haptic = true) { onSelect(mode) },
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            LineIcon(
                                kind = when (mode) {
                                    AppColorMode.SYSTEM -> LineIconKind.Appearance
                                    AppColorMode.LIGHT -> LineIconKind.Sun
                                    AppColorMode.DARK -> LineIconKind.Moon
                                },
                                color = contentColor,
                                modifier = Modifier.size(17.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = modeLabel,
                                fontSize = 14.5.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold
                                else FontWeight.Normal,
                                color = contentColor,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }
        if (showDivider) SettingsRowDivider()
    }
}

/**
 * 主题色小圆点行：5 个 32dp 圆点一行，圆点下带色名；
 * 选中同色描边环（卡面色间隔 + 主题色环）+ 白色对勾，色名加粗变正文色。
 * 默认暖橙在右上角当前值里标「· 默认」。
 */
@Composable
private fun ThemeColorDots(
    selected: AppTheme,
    onSelect: (AppTheme) -> Unit,
    showDivider: Boolean = false,
) {
    val density = LocalDensityTokens.current
    val valueText = if (selected == AppTheme.WARM_ORANGE) {
        stringResource(selected.labelRes) + " · " + stringResource(R.string.app_theme_default)
    } else {
        stringResource(selected.labelRes)
    }
    Column {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = density.rowPaddingH, vertical = density.rowPaddingV),
        ) {
            AppearanceLabelRow(
                title = stringResource(R.string.app_theme_title),
                value = valueText,
            )
            Spacer(modifier = Modifier.height(density.spaceS))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                AppTheme.entries.forEach { theme ->
                    ThemeColorDot(
                        theme = theme,
                        isSelected = theme == selected,
                        onClick = { onSelect(theme) },
                    )
                }
            }
        }
        if (showDivider) SettingsRowDivider()
    }
}

@Composable
private fun ThemeColorDot(
    theme: AppTheme,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val label = stringResource(theme.labelRes)
    Column(
        modifier = Modifier
            .width(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .semantics {
                contentDescription = label
                role = Role.RadioButton
                this.selected = isSelected
            }
            .motionClickable(haptic = true) { onClick() }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // 描边环：外圈 41dp 主题色环，中间留卡面色间隔，内 32dp 实心圆点
        Box(
            modifier = Modifier
                .size(41.dp)
                .clip(CircleShape)
                .border(
                    width = 2.dp,
                    color = if (isSelected) theme.swatch else Color.Transparent,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(theme.swatch),
                contentAlignment = Alignment.Center,
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (isSelected) SaltTheme.colors.text else SaltTheme.colors.subText,
            maxLines = 1,
            softWrap = false,
        )
    }
}


@SuppressLint("StateFlowValueCalledInComposition")
@OptIn(UnstableSaltApi::class)
@Composable
fun SettingsPreferenceScreen(navController: NavHostController) {
    val dataViewModel = hiltViewModel<DataManagerViewModel>()

    val context = LocalContext.current
    val languagePopupMenuState = rememberPopupState()
    val fontScalePopupMenuState = rememberPopupState()
    val tagSortPopupMenuState = rememberPopupState()
    val settingsViewModel = hiltViewModel<SettingsViewModel>()
    val biometricAuthState by settingsViewModel.biometricAuthState.collectAsState()
    val appTheme by SettingsPreferences.appTheme.collectAsState(AppTheme.WARM_ORANGE)
    val colorMode by SettingsPreferences.colorMode.collectAsState(AppColorMode.SYSTEM)
    val systemDark by SettingsPreferences.systemDark.collectAsState()
    val fontScale by SettingsPreferences.fontScale.collectAsState(100)
    val autoLinkEnabled by SettingsPreferences.autoLinkEnabled.collectAsState(true)
    val floatingBallEnabled by SettingsPreferences.floatingBallEnabled.collectAsState(false)
    val showCommentCard by SettingsPreferences.showCommentCard.collectAsState(true)
    val showChatTab by SettingsPreferences.showChatTab.collectAsState(true)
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

    // 局域网分享 30 分钟到期自动停止：页面开着时定期同步开关真实状态
    LaunchedEffect(isHttpServerRunning) {
        while (isHttpServerRunning) {
            delay(5_000)
            if (!HttpServer.isRunning()) {
                isHttpServerRunning = false
            }
        }
    }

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

    // item key 带主题：SaltTheme 是 staticCompositionLocal，换色/深浅时
    // 已组合的可见 item 不会自己重组（要滑动才刷新），换 key 强制立即重组。
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(LocalDensityTokens.current.sectionGap),
        content = {

            item(key = "settings-1-$appTheme-$colorMode-$systemDark") { SectionHeader(text = stringResource(R.string.settings_section_appearance)) }
            item(key = "settings-2-$appTheme-$colorMode-$systemDark") {
                SettingsGroupCard {
                    ColorModeSegmented(
                        selected = colorMode,
                        systemDark = systemDark,
                        onSelect = { mode ->
                            scope.launch {
                                SettingsPreferences.changeColorMode(mode)
                            }
                        },
                        showDivider = true,
                    )
                    ThemeColorDots(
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

            item(key = "settings-3-$appTheme-$colorMode-$systemDark") { SectionHeader(text = stringResource(R.string.settings_section_general)) }
            item(key = "settings-4-$appTheme-$colorMode-$systemDark") {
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
                        showDivider = true,
                    )

                    // 关闭后首页底栏只剩列表/AI/同步，首页默认进列表
                    SettingsSwitchRow(
                        checked = showChatTab,
                        onChange = { checked ->
                            scope.launch {
                                SettingsPreferences.changeShowChatTab(checked)
                            }
                        },
                        title = stringResource(R.string.settings_show_chat_tab),
                        icon = LineIconKind.Chat,
                    )
                }
            }

            item(key = "settings-5-$appTheme-$colorMode-$systemDark") { SectionHeader(text = stringResource(R.string.settings_section_capture)) }
            item(key = "settings-6-$appTheme-$colorMode-$systemDark") {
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

            item(key = "settings-7-$appTheme-$colorMode-$systemDark") { SectionHeader(text = stringResource(R.string.safe)) }
            item(key = "settings-8-$appTheme-$colorMode-$systemDark") {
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
                        checked = isHttpServerRunning,
                        icon = LineIconKind.Wifi,
                        onChange = {
                            // Ktor 在主线程启停：端口被占等异常此前直接崩 App。
                            // 包裹后失败给提示并复位状态，开关回到真实状态。
                            try {
                                if (it) {
                                    HttpServer.start()
                                    serverIp = HttpServer.getIpAddress()
                                } else {
                                    HttpServer.stop()
                                }
                            } catch (e: Exception) {
                                runCatching { HttpServer.stop() }
                                toast(R.string.lan_share_failed.str)
                            }
                            isHttpServerRunning = HttpServer.isRunning()
                        }
                    )
                    // 带 token 的完整链接单独一行展示（可长按复制），
                    // 无 token 的地址打开只会得到 401。
                    if (isHttpServerRunning) {
                        val shareUrl = HttpServer.shareUrl(serverIp)
                        if (!shareUrl.isNullOrBlank()) {
                            SelectionContainer {
                                Text(
                                    text = shareUrl + "\n" + R.string.lan_share_expires.str,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                    color = SaltTheme.colors.subText,
                                    modifier = Modifier.padding(
                                        horizontal = 16.dp,
                                        vertical = 8.dp,
                                    ),
                                )
                            }
                        }
                    }

                }
            }

            item(key = "settings-9-$appTheme-$colorMode-$systemDark") { SectionHeader(text = stringResource(R.string.other)) }
            item(key = "settings-10-$appTheme-$colorMode-$systemDark") {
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
                            navController.navigate(Screen.About) { launchSingleTop = true }
                        },
                        title = stringResource(id = R.string.about),
                        icon = LineIconKind.Info,
                    )
                }
            }

            item(key = "settings-11-$appTheme-$colorMode-$systemDark") {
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

            item(key = "settings-12-$appTheme-$colorMode-$systemDark") {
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
