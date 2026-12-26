package com.ldlywt.note.ui.theme

// 阶段 3：主题/调色板迁入 shared commonMain，包名不变，Android 引用零改动；
// labelRes 改 CMP StringResource（Res.string.*），桌面与 Android 共用。

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.ldlywt.note.shared.resources.*
import org.jetbrains.compose.resources.StringResource

/**
 * 全局风格主题：在「深浅模式 + 强调色」之上的一层整包配色。
 *
 * - DEFAULT：跟随现有系统（深浅模式 + AccentColor 强调色），不干预背景。
 * - 其余三套为 Ardot 设计稿落地的整包主题，背景与强调色固定，不受系统深浅模式影响：
 *   - NIGHT_GLOW「暗夜萤光」：近黑底 + 荧光黄绿强调
 *   - DEEP_SEA「深海极光」：深藏青底 + 晴蓝强调
 *   - SOFT_MIST「柔雾晨光」：浅紫雾底 + 紫罗兰强调
 */
enum class StyleTheme(
    val labelRes: StringResource,
    val swatch: Color,
    val swatchBackground: Color,
) {
    DEFAULT(Res.string.style_theme_default, Color(0xFF0ECF66), Color(0xFFF7F9FA)),
    NIGHT_GLOW(Res.string.style_theme_night_glow, Color(0xFFD6F94C), Color(0xFF0B0E09)),
    DEEP_SEA(Res.string.style_theme_deep_sea, Color(0xFF58A6FF), Color(0xFF0A1226)),
    SOFT_MIST(Res.string.style_theme_soft_mist, Color(0xFF6D5AE6), Color(0xFFE8E2F4)),
}

/**
 * 一套风格主题的完整颜色定义。
 * palette 覆盖 App 内所有强调色引用；background 系列覆盖 SaltTheme 基础色。
 */
data class StyleThemeColors(
    val palette: AppPalette,
    val background: Color,
    val subBackground: Color,
    val popup: Color,
    val text: Color,
    val subText: Color,
    val stroke: Color,
)

/** DEFAULT 返回 null，表示走原有「深浅模式 + 强调色」管线。 */
fun styleColorsFor(theme: StyleTheme): StyleThemeColors? = when (theme) {
    StyleTheme.DEFAULT -> null

    // 方案一「暗夜萤光」：近黑 #0B0E09 底 + lime #D6F94C 强调
    StyleTheme.NIGHT_GLOW -> StyleThemeColors(
        palette = AppPalette(
            primary = Color(0xFFD6F94C),
            strong = Color(0xFFD6F94C),
            muted = Color(0xFFA6C93B),
            soft = Color(0xFF242D15),
            track = Color(0xFF252D19),
            heat = listOf(Color(0xFF2E3A16), Color(0xFF6E8A22), Color(0xFFA6C93B), Color(0xFFD6F94C)),
            isDark = true,
            onStrong = Color(0xFF12150A),
        ),
        background = Color(0xFF0B0E09),
        subBackground = Color(0xFF161A11),
        popup = Color(0xFF1D2216),
        text = Color(0xFFEDEFE6),
        subText = Color(0xFFA3AA97),
        stroke = Color(0xFFA3AA97).copy(alpha = 0.12f),
    )

    // 方案二「深海极光」：深藏青 #0A1226 底 + 晴蓝 #58A6FF 强调
    StyleTheme.DEEP_SEA -> StyleThemeColors(
        palette = AppPalette(
            primary = Color(0xFF58A6FF),
            strong = Color(0xFF4E97F5),
            muted = Color(0xFF4D84F7),
            soft = Color(0xFF16233B),
            track = Color(0xFF16233B),
            heat = listOf(Color(0xFF1B3557), Color(0xFF25568F), Color(0xFF3B7FDF), Color(0xFF58A6FF)),
            isDark = true,
            onStrong = Color.White,
        ),
        background = Color(0xFF0A1226),
        subBackground = Color(0xFF121D33),
        popup = Color(0xFF18243C),
        text = Color(0xFFE8EEF9),
        subText = Color(0xFF9AA8C2),
        stroke = Color(0xFF9AA8C2).copy(alpha = 0.12f),
    )

    // 方案三「柔雾晨光」：浅紫雾 #E8E2F4 底 + 紫罗兰 #6D5AE6 强调
    StyleTheme.SOFT_MIST -> StyleThemeColors(
        palette = AppPalette(
            primary = Color(0xFF6D5AE6),
            strong = Color(0xFF6D5AE6),
            muted = Color(0xFF9A8BE8),
            soft = Color(0xFFE2DCF6),
            track = Color(0xFFE4DEF6),
            heat = listOf(Color(0xFFD9CEFA), Color(0xFFB39DF2), Color(0xFF8E76EC), Color(0xFF6D5AE6)),
            isDark = false,
            onStrong = Color.White,
        ),
        background = Color(0xFFE8E2F4),
        subBackground = Color(0xFFFDFCFF),
        popup = Color(0xFFFFFFFF),
        text = Color(0xFF2B2440),
        subText = Color(0xFF8B8499),
        stroke = Color(0xFF6D5AE6).copy(alpha = 0.10f),
    )
}

val LocalStyleTheme = staticCompositionLocalOf { StyleTheme.DEFAULT }
