package com.ldlywt.note.ui.theme

// 阶段 4：SaltUI 主题令牌的 Material3 复刻（commonMain）。
//
// 原 Android 版由 SaltUI 2.0 的 SaltTheme 提供 colors / textStyles / dimens，
// 49 个文件直接引用 SaltTheme.*。本文件以同名语义的自有令牌等价替代：
// - [AppColors] 字段与 SaltColors 一一对应，light/dark 默认值取 SaltUI 默认色
//   （浅色背景 #F7F9FA / 白卡 / 文字 #1E1715 / 次级 #8C8C8C；
//    深色背景 #0C0C0C / 卡片 #191919 / 文字 #EBEEF1 / 次级 #BFE1E6EB），
//   highlight 仍由强调色调色板（AppPalette.primary，含橙色主题）注入，
//   风格主题（StyleThemeColors）整包覆盖的语义不变。
// - [AppTextStyles] main 16sp / sub 12sp（次级色）/ paragraph 16sp·1.5 倍行高，
//   与 SaltUI 默认排印一致。
// - [AppDimens] 外边距 16/8、内边距 16/12、内容间距 8，与 SaltUI 默认一致。
// [AppTheme] 同时把令牌映射为 Material3 ColorScheme + AppTypography，
// 使 Material3 组件（卡片、弹窗、菜单、输入框）与自有组件视觉一致，
// Android 与桌面共用同一套主题管线。

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 语义色令牌（原 SaltColors 的等价物）。 */
data class AppColors(
    /** 强调色：选中态、主要按钮、链接与语义图标 */
    val highlight: Color,
    /** 主文字 */
    val text: Color,
    /** 次级文字 / 图标 */
    val subText: Color,
    /** 页面背景 */
    val background: Color,
    /** 卡片 / 分组背景（圆角卡片语言的底色） */
    val subBackground: Color,
    /** 弹窗 / 菜单背景 */
    val popup: Color,
    /** 描边 / 分隔线 */
    val stroke: Color,
    /** 强调色之上的文字与图标 */
    val onHighlight: Color = Color.White,
    /** 错误 / 删除等危险语义色 */
    val error: Color = Color(0xFFD34242),
)

/** 浅色默认（原 lightSaltColors）。 */
fun lightAppColors(highlight: Color = Color(0xFF0470E6)): AppColors {
    val background = Color(0xFFF7F9FA)
    val subBackground = Color.White
    val subText = Color(0xFF8C8C8C)
    return AppColors(
        highlight = highlight,
        text = Color(0xFF1E1715),
        subText = subText,
        background = background,
        subBackground = subBackground,
        popup = subBackground.compositeOver(background),
        stroke = subText.copy(alpha = 0.15f),
    )
}

/** 深色默认（原 darkSaltColors）。 */
fun darkAppColors(highlight: Color = Color(0xFF0088FF)): AppColors {
    val background = Color(0xFF0C0C0C)
    val subBackground = Color(0xFF191919)
    val subText = Color(0xBFE1E6EB)
    return AppColors(
        highlight = highlight,
        text = Color(0xFFEBEEF1),
        subText = subText,
        background = background,
        subBackground = subBackground,
        popup = subBackground.compositeOver(background),
        stroke = subText.copy(alpha = 0.1f),
    )
}

/** 间距令牌（原 SaltDimens 的等价物）。 */
data class AppDimens(
    val outerHorizontalPadding: Dp = 16.dp,
    val outerVerticalPadding: Dp = 8.dp,
    val innerHorizontalPadding: Dp = 16.dp,
    val innerVerticalPadding: Dp = 12.dp,
    val contentPadding: Dp = 8.dp,
)

/** 文字样式令牌（原 SaltTextStyles 的等价物），颜色随 [AppColors] 生成。 */
data class AppTextStyles(
    val main: TextStyle,
    val sub: TextStyle,
    val paragraph: TextStyle,
)

fun appTextStyles(colors: AppColors): AppTextStyles = AppTextStyles(
    main = TextStyle(fontSize = 16.sp, color = colors.text),
    sub = TextStyle(fontSize = 12.sp, color = colors.subText),
    paragraph = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, color = colors.text),
)

val LocalAppColors = staticCompositionLocalOf { lightAppColors() }
val LocalAppDimens = staticCompositionLocalOf { AppDimens() }
val LocalAppTextStyles = staticCompositionLocalOf { appTextStyles(lightAppColors()) }
val LocalAppDarkTheme = staticCompositionLocalOf { false }

/**
 * 主题令牌访问入口（原 SaltTheme.colors / textStyles / dimens 的等价物）。
 * 与同名 [AppTheme] composable 并存，模式同 MaterialTheme。
 */
object AppTheme {
    val colors: AppColors
        @Composable @ReadOnlyComposable get() = LocalAppColors.current
    val textStyles: AppTextStyles
        @Composable @ReadOnlyComposable get() = LocalAppTextStyles.current
    val dimens: AppDimens
        @Composable @ReadOnlyComposable get() = LocalAppDimens.current
    val isDarkTheme: Boolean
        @Composable @ReadOnlyComposable get() = LocalAppDarkTheme.current
}

/**
 * 全 App 主题入口：provide 语义令牌并套 Material3 主题。
 * [LocalAppPalette] 由调用方（Android 路由层 / 桌面 IdeaMemoTheme）先行 provide，
 * 用于把强调色层次（soft/muted/strong）映射进 Material3 ColorScheme。
 */
@Composable
fun AppTheme(
    colors: AppColors,
    isDarkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    val palette = LocalAppPalette.current
    val base = if (isDarkTheme) darkColorScheme() else lightColorScheme()
    val colorScheme = base.copy(
        primary = colors.highlight,
        onPrimary = colors.onHighlight,
        primaryContainer = palette.soft,
        onPrimaryContainer = colors.highlight,
        secondary = palette.muted,
        onSecondary = palette.onStrong,
        secondaryContainer = palette.soft,
        onSecondaryContainer = colors.highlight,
        tertiary = palette.strong,
        onTertiary = palette.onStrong,
        background = colors.background,
        onBackground = colors.text,
        surface = colors.subBackground,
        onSurface = colors.text,
        surfaceVariant = colors.popup,
        onSurfaceVariant = colors.subText,
        outline = colors.stroke,
        outlineVariant = colors.stroke,
        error = colors.error,
    )
    CompositionLocalProvider(
        LocalAppColors provides colors,
        LocalAppDimens provides AppDimens(),
        LocalAppTextStyles provides appTextStyles(colors),
        LocalAppDarkTheme provides isDarkTheme,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            content = content,
        )
    }
}
