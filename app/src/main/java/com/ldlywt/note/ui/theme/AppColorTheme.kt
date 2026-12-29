package com.ldlywt.note.ui.theme

import androidx.annotation.StringRes
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.ldlywt.note.R

/**
 * 全 App 可选的 6 种主题色。
 * 每种颜色提供一组层次色值（primary / strong / muted / soft / track / heat），
 * 保证同一色系下不同控件有深浅差异，同时切换后整体风格统一。
 */
enum class AccentColor(
    @StringRes val labelRes: Int,
    val swatch: Color,
) {
    GREEN(R.string.accent_green, Color(0xFF0B8A5B)),
    BLUE(R.string.accent_blue, Color(0xFF1E6FD9)),
    ORANGE(R.string.accent_orange, Color(0xFFE85D1F)),
    PURPLE(R.string.accent_purple, Color(0xFF7B4FD6)),
    ROSE(R.string.accent_rose, Color(0xFFD64B7D)),
    TEAL(R.string.accent_teal, Color(0xFF0E8E96)),
}

data class AppPalette(
    /** 主强调色：SaltTheme.highlight、选中态、主要图标与文字强调 */
    val primary: Color,
    /** 饱和强调色：主按钮、底部导航选中、悬浮球 */
    val strong: Color,
    /** 次级强调色：图表渐变、进度条、柔和图标 */
    val muted: Color,
    /** 浅底强调色：标签底、选中背景 */
    val soft: Color,
    /** 轨道底色：进度条与图表轨道 */
    val track: Color,
    /** 热力图 4 级由浅到深色阶 */
    val heat: List<Color>,
    val isDark: Boolean,
    /** 强调色底（主按钮/选中导航）之上的文字与图标颜色，默认白色 */
    val onStrong: Color = Color.White,
)

fun paletteFor(accent: AccentColor, dark: Boolean): AppPalette = when (accent) {
    AccentColor.GREEN -> if (dark) AppPalette(
        primary = Color(0xFF34C98A),
        strong = Color(0xFF0ECF66),
        muted = Color(0xFF3DA87A),
        soft = Color(0xFF1D3629),
        track = Color(0xFF2E3A33),
        heat = listOf(Color(0xFF1E4D35), Color(0xFF2A7C50), Color(0xFF3DA87A), Color(0xFF4CCB93)),
        isDark = true,
    ) else AppPalette(
        primary = Color(0xFF0B8A5B),
        strong = Color(0xFF0ECF66),
        muted = Color(0xFF3DA87A),
        soft = Color(0xFFE8F1EB),
        track = Color(0xFFE8F1EB),
        heat = listOf(Color(0xFF9BE9A8), Color(0xFF40C463), Color(0xFF30A14E), Color(0xFF216E3A)),
        isDark = false,
    )

    AccentColor.BLUE -> if (dark) AppPalette(
        primary = Color(0xFF5AA3FF),
        strong = Color(0xFF4D9BFF),
        muted = Color(0xFF4D84F7),
        soft = Color(0xFF1C2E47),
        track = Color(0xFF233349),
        heat = listOf(Color(0xFF1B3557), Color(0xFF25568F), Color(0xFF3B7FDF), Color(0xFF5AA3FF)),
        isDark = true,
    ) else AppPalette(
        primary = Color(0xFF1E6FD9),
        strong = Color(0xFF2F80ED),
        muted = Color(0xFF4D84F7),
        soft = Color(0xFFE7F0FD),
        track = Color(0xFFE4EDFA),
        heat = listOf(Color(0xFFA9C9F8), Color(0xFF66A0F0), Color(0xFF3B7FDF), Color(0xFF1E5AB0)),
        isDark = false,
    )

    // 设计稿 A「纸上火光」/ C「夜信笺」：主色 #E85D1F、软底 #FFE7D3；深色主色 #FF8A3D、软底 #3A2415
    AccentColor.ORANGE -> if (dark) AppPalette(
        primary = Color(0xFFFF8A3D),
        strong = Color(0xFFE85D1F),
        muted = Color(0xFFFF8A3D),
        soft = Color(0xFF3A2415),
        track = Color(0xFF33291F),
        heat = listOf(Color(0xFF3A2415), Color(0xFF7A3A12), Color(0xFFC75112), Color(0xFFFF8A3D)),
        isDark = true,
    ) else AppPalette(
        primary = Color(0xFFE85D1F),
        strong = Color(0xFFE85D1F),
        muted = Color(0xFFF08434),
        soft = Color(0xFFFFE7D3),
        track = Color(0xFFF0E2D2),
        heat = listOf(Color(0xFFFFD2A6), Color(0xFFFFA963), Color(0xFFF08434), Color(0xFFE85D1F)),
        isDark = false,
    )

    AccentColor.PURPLE -> if (dark) AppPalette(
        primary = Color(0xFFA986FF),
        strong = Color(0xFF9468E8),
        muted = Color(0xFF9A75E0),
        soft = Color(0xFF2D2245),
        track = Color(0xFF302642),
        heat = listOf(Color(0xFF35244F), Color(0xFF57368F), Color(0xFF8257D6), Color(0xFFA986FF)),
        isDark = true,
    ) else AppPalette(
        primary = Color(0xFF7B4FD6),
        strong = Color(0xFF9468E8),
        muted = Color(0xFF9A75E0),
        soft = Color(0xFFF0E9FC),
        track = Color(0xFFEBE3F9),
        heat = listOf(Color(0xFFD8C2FA), Color(0xFFB391F0), Color(0xFF8F62E0), Color(0xFF6533B8)),
        isDark = false,
    )

    AccentColor.ROSE -> if (dark) AppPalette(
        primary = Color(0xFFFF85AE),
        strong = Color(0xFFEC6B99),
        muted = Color(0xFFE6719B),
        soft = Color(0xFF3F2130),
        track = Color(0xFF3B2430),
        heat = listOf(Color(0xFF4A2234), Color(0xFF8A3458), Color(0xFFCF5183), Color(0xFFFF85AE)),
        isDark = true,
    ) else AppPalette(
        primary = Color(0xFFD64B7D),
        strong = Color(0xFFEC6B99),
        muted = Color(0xFFE6719B),
        soft = Color(0xFFFDEAF1),
        track = Color(0xFFF9E6EE),
        heat = listOf(Color(0xFFF9BDD2), Color(0xFFF48CAC), Color(0xFFE46695), Color(0xFFB83266)),
        isDark = false,
    )

    AccentColor.TEAL -> if (dark) AppPalette(
        primary = Color(0xFF3CC9D1),
        strong = Color(0xFF12AAB3),
        muted = Color(0xFF38A5AD),
        soft = Color(0xFF173438),
        track = Color(0xFF1D3639),
        heat = listOf(Color(0xFF173A3E), Color(0xFF1C6870), Color(0xFF229BA4), Color(0xFF3CC9D1)),
        isDark = true,
    ) else AppPalette(
        primary = Color(0xFF0E8E96),
        strong = Color(0xFF12AAB3),
        muted = Color(0xFF38A5AD),
        soft = Color(0xFFE3F5F6),
        track = Color(0xFFE0F1F3),
        heat = listOf(Color(0xFFA6E1E5), Color(0xFF66C4CB), Color(0xFF2FA6B0), Color(0xFF0C7580)),
        isDark = false,
    )
}

val LocalAppPalette = staticCompositionLocalOf { paletteFor(AccentColor.ORANGE, dark = false) }

/**
 * 基础色令牌（背景/卡片/文字/次文字/描边），与强调色配套：
 * 橙 = A 纸上火光（深色 C 夜信笺），蓝 = B 冷灰工作台，其余强调色用中性纸面，
 * 避免暖底配冷强调。颜色只在这里定义，页面不写死。
 */
data class AppBaseColors(
    val background: Color,
    val surface: Color,
    val popup: Color,
    val text: Color,
    val subText: Color,
    val stroke: Color,
)

fun baseColorsFor(accent: AccentColor, dark: Boolean): AppBaseColors = when {
    dark && accent == AccentColor.ORANGE -> AppBaseColors(
        background = Color(0xFF171310), surface = Color(0xFF221C17), popup = Color(0xFF241D17),
        text = Color(0xFFF3E8D8), subText = Color(0xFFA08B74), stroke = Color(0xFF33291F),
    )
    dark -> AppBaseColors(
        background = Color(0xFF14161A), surface = Color(0xFF1E2126), popup = Color(0xFF23262D),
        text = Color(0xFFEDEFF2), subText = Color(0xFF9AA3AE), stroke = Color(0xFF2C3038),
    )
    accent == AccentColor.ORANGE -> AppBaseColors(
        background = Color(0xFFFFF8F0), surface = Color(0xFFFFFFFF), popup = Color(0xFFFFFFFF),
        text = Color(0xFF221712), subText = Color(0xFF8A7663), stroke = Color(0xFFF0E2D2),
    )
    accent == AccentColor.BLUE -> AppBaseColors(
        background = Color(0xFFF1F4F8), surface = Color(0xFFFFFFFF), popup = Color(0xFFFFFFFF),
        text = Color(0xFF16212E), subText = Color(0xFF71808F), stroke = Color(0xFFDDE5EE),
    )
    else -> AppBaseColors(
        background = Color(0xFFF7F8F7), surface = Color(0xFFFFFFFF), popup = Color(0xFFFFFFFF),
        text = Color(0xFF1C211E), subText = Color(0xFF77807A), stroke = Color(0xFFE3E8E4),
    )
}
