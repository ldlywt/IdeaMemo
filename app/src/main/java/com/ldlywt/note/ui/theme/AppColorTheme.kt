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
    ORANGE(R.string.accent_orange, Color(0xFF111113)),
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

    // Muse 原版（默认）：浅灰底白卡、浅蓝气泡、灰胶囊；黑色只做选中态与发送键。
    // primary/strong=墨黑（选中/发送/主按钮），soft/track=回复气泡与输入框灰，
    // muted=辅助灰；热力图为气泡浅蓝同色系加深的单色阶。枚举名 ORANGE 保留兼容已存偏好。
    AccentColor.ORANGE -> if (dark) AppPalette(
        primary = Color(0xFFF2F2F3),
        strong = Color(0xFFF2F2F3),
        muted = Color(0xFFA8A8AE),
        soft = Color(0xFF2A2B2E),
        track = Color(0xFF2A2B2E),
        heat = listOf(Color(0xFF1E3A57), Color(0xFF25568F), Color(0xFF3B7FDF), Color(0xFF93BCE8)),
        isDark = true,
        onStrong = Color(0xFF111113),
    ) else AppPalette(
        primary = Color(0xFF111113),
        strong = Color(0xFF111113),
        muted = Color(0xFF6E6E73),
        soft = Color(0xFFE9EAED),
        track = Color(0xFFE9EAED),
        heat = listOf(Color(0xFFC9DCF2), Color(0xFF93BCE8), Color(0xFF4A90D9), Color(0xFF1663B8)),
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
 * 基础色令牌（背景/卡片/文字/次文字/描边）：Muse 原版浅灰底 + 白卡。
 * 颜色只在这里定义，页面不写死。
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
    // Muse 原版深色对应：深灰底（不用纯黑）+ 灰卡，选中/发送反转为白底黑字
    dark -> AppBaseColors(
        background = Color(0xFF17181A), surface = Color(0xFF232428), popup = Color(0xFF2A2B2E),
        text = Color(0xFFF2F2F3), subText = Color(0xFFA8A8AE), stroke = Color(0xFF333438),
    )
    // Muse 原版浅色：页面底 #F1F1F3 / 白卡 / 墨黑字 / 辅助灰 / 发丝线。
    // 其它强调色也共用这套中性底，只换选中色，避免彩色底。
    else -> AppBaseColors(
        background = Color(0xFFF1F1F3), surface = Color(0xFFFFFFFF), popup = Color(0xFFFFFFFF),
        text = Color(0xFF111113), subText = Color(0xFF8A8A8E), stroke = Color(0xFFE6E6E9),
    )
}

/**
 * Muse 原版气泡色（设计稿 ideamemo-museyuan-ban-feng-ge）：
 * 我发的 = 浅蓝 #B7D8F8 + 深蓝字 #0B2A4A；回复 = 浅灰 #E9EAED；
 * 输入框/搜索框与回复同灰。深色下蓝气泡加深、灰气泡转深灰，关系不变。
 */
object MuseBubble {
    fun me(dark: Boolean): Color = if (dark) Color(0xFF2E5F8F) else Color(0xFFB7D8F8)
    fun meText(dark: Boolean): Color = if (dark) Color(0xFFEAF3FD) else Color(0xFF0B2A4A)
    fun reply(dark: Boolean): Color = if (dark) Color(0xFF2A2B2E) else Color(0xFFE9EAED)
    /** 灰胶囊输入框 / 搜索框底。 */
    fun input(dark: Boolean): Color = reply(dark)
}
