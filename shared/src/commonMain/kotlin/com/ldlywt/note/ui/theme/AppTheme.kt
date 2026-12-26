package com.ldlywt.note.ui.theme

// 阶段 3：shared 主题入口。调色板（AppColorTheme/StyleTheme）已进 commonMain，
// 这里补上字体排印与 Material3 ColorScheme 映射，供桌面与阶段 4 的
// SaltUI -> Material3 组件复刻共用。
//
// 注意：Android 现仍由 SaltTheme 提供基础色与 textStyles（router/App.kt
// 只额外 provide LocalAppPalette），本文件暂不改变 Android 视觉；
// 仓库内没有自定义字体文件，字体用系统默认（FontFamily.Default），
// 与 Android 现状一致，字号梯度按现有页面常用尺寸取基线。

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** 全 App 共用排印基线（无自定义字体文件，两端系统字体）。 */
val AppTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 30.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 15.sp,
    ),
)

/**
 * 把 [AppPalette]（及可选的整包风格主题）映射为 Material3 [ColorScheme]。
 * [styleColors] 非空时背景/文字/描边以整包主题为准，与 Android 上
 * StyleTheme 覆盖 SaltTheme 基础色的语义一致。
 */
fun appColorScheme(palette: AppPalette, styleColors: StyleThemeColors? = null): ColorScheme {
    val base = if (palette.isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = palette.primary,
        onPrimary = palette.onStrong,
        primaryContainer = palette.soft,
        onPrimaryContainer = palette.primary,
        secondary = palette.muted,
        onSecondary = palette.onStrong,
        secondaryContainer = palette.soft,
        onSecondaryContainer = palette.primary,
        tertiary = palette.strong,
        onTertiary = palette.onStrong,
        background = styleColors?.background
            ?: if (palette.isDark) Color(0xFF121212) else Color(0xFFF7F9FA),
        onBackground = styleColors?.text
            ?: if (palette.isDark) Color(0xFFEDEFE6) else Color(0xFF1A1D1B),
        surface = styleColors?.subBackground
            ?: if (palette.isDark) Color(0xFF1C1C1C) else Color.White,
        onSurface = styleColors?.text
            ?: if (palette.isDark) Color(0xFFEDEFE6) else Color(0xFF1A1D1B),
        surfaceVariant = styleColors?.popup ?: palette.soft,
        onSurfaceVariant = styleColors?.subText
            ?: if (palette.isDark) Color(0xFFA3AA97) else Color(0xFF6B7268),
        outline = styleColors?.stroke ?: palette.track,
        outlineVariant = palette.track,
    )
}

/**
 * shared 主题入口：provide [LocalAppPalette]/[LocalStyleTheme] 并套
 * 阶段 4 的 [AppTheme]（语义令牌 + Material3 映射，见 AppUiTheme.kt）。
 * 桌面端直接用；Android 路由层以同样的颜色组装逻辑调用 [AppTheme]，
 * 两端视觉管线一致。风格主题整包覆盖背景/文字/描边，DEFAULT 走
 * 「深浅模式 + 强调色」。
 */
@Composable
fun IdeaMemoTheme(
    accent: AccentColor = AccentColor.GREEN,
    styleTheme: StyleTheme = StyleTheme.DEFAULT,
    dark: Boolean = false,
    content: @Composable () -> Unit,
) {
    val styleColors = styleColorsFor(styleTheme)
    val palette = styleColors?.palette ?: paletteFor(accent, dark)
    val darkTheme = styleColors?.palette?.isDark ?: dark
    val colors = if (styleColors != null) {
        AppColors(
            highlight = palette.primary,
            text = styleColors.text,
            subText = styleColors.subText,
            background = styleColors.background,
            subBackground = styleColors.subBackground,
            popup = styleColors.popup,
            stroke = styleColors.stroke,
            onHighlight = palette.onStrong,
        )
    } else if (darkTheme) {
        darkAppColors(highlight = palette.primary)
    } else {
        lightAppColors(highlight = palette.primary)
    }
    CompositionLocalProvider(
        LocalAppPalette provides palette,
        LocalStyleTheme provides styleTheme,
    ) {
        AppTheme(colors = colors, isDarkTheme = darkTheme, content = content)
    }
}
