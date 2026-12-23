package com.ldlywt.note.ui.glass

import android.content.Context
import android.os.Build
import android.os.PowerManager
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState

/**
 * 液态玻璃设计系统：主题与材质原语。
 *
 * 本包是自研的 UI 基础层，完整替代原 SaltUI 主题（SaltTheme / SaltColors / saltConfigs）。
 * 颜色只提供中性灰阶 + 一处低饱和强调色，玻璃质感由 [com.ldlywt.note.component.glassPanel]
 * 通过 Haze 的真实背景采样产生，不依赖静态半透明色冒充。
 */

@Stable
data class GlassColors(
    val highlight: Color,
    val text: Color,
    val subText: Color,
    val background: Color,
    val subBackground: Color,
    val popup: Color,
    val stroke: Color,
)

@Stable
data class GlassDimens(
    val innerHorizontalPadding: Dp = 16.dp,
    val innerVerticalPadding: Dp = 12.dp,
    val outerHorizontalPadding: Dp = 20.dp,
    val outerVerticalPadding: Dp = 20.dp,
    val contentPadding: Dp = 12.dp,
    val corner: Dp = 20.dp,
)

@Stable
data class GlassTextStyles(
    val main: TextStyle,
    val sub: TextStyle,
    val paragraph: TextStyle,
)

@Stable
data class GlassConfigs(val isDarkTheme: Boolean)

/** 玻璃质量档位，用于低端机 / 省电模式降级。 */
enum class GlassQuality { FULL, REDUCED, OFF }

private val LightText = Color(0xFF16181D)
private val LightSubText = Color(0xFF6B7280)
private val LightBackground = Color(0xFFF3F5F8)
private val LightStroke = Color(0xFFDDE2EA)

private val DarkText = Color(0xFFECEEF3)
private val DarkSubText = Color(0xFF9BA3AF)
private val DarkBackground = Color(0xFF101318)
private val DarkStroke = Color(0xFF2B313B)

fun lightGlassColors(): GlassColors = GlassColors(
    highlight = Color(0xFF2D63C8),
    text = LightText,
    subText = LightSubText,
    background = LightBackground,
    // 玻璃表面底色保持半透明，让 Haze 采样层与背景光斑透出
    subBackground = Color.White.copy(alpha = 0.55f),
    popup = Color.White.copy(alpha = 0.86f),
    stroke = LightStroke,
)

fun darkGlassColors(): GlassColors = GlassColors(
    highlight = Color(0xFF89A9E8),
    text = DarkText,
    subText = DarkSubText,
    background = DarkBackground,
    subBackground = Color(0xFF1D222B).copy(alpha = 0.62f),
    popup = Color(0xFF1B2029).copy(alpha = 0.92f),
    stroke = DarkStroke,
)

/** 动态取色跟随系统 ColorScheme，但压低饱和、保证正文对比度。 */
fun glassColorsByColorScheme(scheme: ColorScheme, isDark: Boolean): GlassColors {
    val base = if (isDark) darkGlassColors() else lightGlassColors()
    return base.copy(
        highlight = scheme.primary,
        background = scheme.surface,
        subBackground = scheme.surfaceVariant.copy(alpha = if (isDark) 0.55f else 0.52f),
        popup = scheme.surface.copy(alpha = if (isDark) 0.92f else 0.86f),
        stroke = scheme.outlineVariant,
    )
}

fun glassConfigs(isDarkTheme: Boolean): GlassConfigs = GlassConfigs(isDarkTheme)

private fun glassTextStyles(colors: GlassColors): GlassTextStyles = GlassTextStyles(
    main = TextStyle(color = colors.text, fontSize = 16.sp, fontWeight = FontWeight.Medium),
    sub = TextStyle(color = colors.subText, fontSize = 13.sp),
    paragraph = TextStyle(color = colors.text, fontSize = 15.sp, lineHeight = 22.sp),
)

val LocalGlassColors = compositionLocalOf { lightGlassColors() }
val LocalGlassDimens = compositionLocalOf { GlassDimens() }
val LocalGlassTextStyles = compositionLocalOf { glassTextStyles(lightGlassColors()) }
val LocalGlassConfigs = compositionLocalOf { GlassConfigs(false) }

/** 全局唯一的 Haze 采样源；所有 glassPanel / glassTopBar 共享它。 */
val LocalGlassHazeState = compositionLocalOf<HazeState?> { null }

val LocalGlassQuality = compositionLocalOf { GlassQuality.FULL }

/** 与旧 SaltTheme 同名成员的读取入口，页面层无需改动调用点。 */
object GlassTheme {
    val colors: GlassColors
        @Composable get() = LocalGlassColors.current
    val dimens: GlassDimens
        @Composable get() = LocalGlassDimens.current
    val textStyles: GlassTextStyles
        @Composable get() = LocalGlassTextStyles.current
    val configs: GlassConfigs
        @Composable get() = LocalGlassConfigs.current
}

@Composable
fun ProvideGlassTheme(
    colors: GlassColors,
    configs: GlassConfigs,
    hazeState: HazeState? = null,
    quality: GlassQuality = GlassQuality.FULL,
    content: @Composable () -> Unit,
) {
    androidx.compose.runtime.CompositionLocalProvider(
        LocalGlassColors provides colors,
        LocalGlassDimens provides GlassDimens(),
        LocalGlassTextStyles provides glassTextStyles(colors),
        LocalGlassConfigs provides configs,
        LocalGlassHazeState provides hazeState,
        LocalGlassQuality provides quality,
        content = content,
    )
}

/**
 * 降级策略：省电模式 / 低内存设备 / API 31（Haze 官方排除的 RenderNode 问题版本）→ 关闭采样，
 * API < 31 由 Haze 自身回退到 scrim，此处统一按 REDUCED 处理。
 */
@Composable
fun rememberGlassQuality(): GlassQuality {
    val context = LocalContext.current
    return remember(context) {
        val power = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val activity = context.getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
        when {
            power?.isPowerSaveMode == true -> GlassQuality.OFF
            activity?.isLowRamDevice == true -> GlassQuality.OFF
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S -> GlassQuality.REDUCED
            Build.VERSION.SDK_INT == Build.VERSION_CODES.S -> GlassQuality.REDUCED
            else -> GlassQuality.FULL
        }
    }
}
