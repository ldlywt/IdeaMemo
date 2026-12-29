package com.ldlywt.note.ui.theme

import androidx.annotation.StringRes
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ldlywt.note.R

/**
 * 五个主题色 + 深浅模式（设计稿 ideamemo-ji-jian-tu-biao-wu-zhu-ti-se +
 * ideamemo-wai-guan-she-zhi-xiao-yuan-dian）。
 *
 * 图标只保留极简一套（无底衬纯线条、线宽统一，见 LineIcons），卡片圆角、
 * 字体、图标形状五种主题色全一致，切换主题色只换颜色 token：
 * 主色 / 浅色底 / 气泡 / 选中胶囊 / 开关 / 热力图色阶。
 * 基础色（页面底 / 卡片 / 文字）只随深浅模式变，不随主题色变：
 * 浅色底 #F2F2F4 白卡，深色底 #17181D、卡片 #22242B（非纯黑），
 * 主题色在深色下用提亮的 inkD 作文字/选中色、softD 作浅底。
 *
 * - [AppTheme.WARM_ORANGE] 暖橙（默认）：#F26A12。
 * - [AppTheme.TECH_BLUE] 科技蓝：#2478E8。
 * - [AppTheme.PINE_GREEN] 松柏绿：#1F9D6C。
 * - [AppTheme.GRAPE_PURPLE] 葡萄紫：#7C4DE0。
 * - [AppTheme.SAKURA_PINK] 樱粉：#E84E7E。
 */
enum class AppTheme(
    @StringRes val labelRes: Int,
    /** 小圆点 / 主按钮 / 开关的主色（深浅两面同值）。 */
    val swatch: Color,
    /** 浅色面文字版主色（标签 / 选中文字），保证浅底上可读。 */
    val ink: Color,
    /** 浅色面浅底（气泡 / 选中胶囊 / 标签底）。 */
    val soft: Color,
    /** 深色面提亮主色（标签 / 选中文字）。 */
    val inkDark: Color,
    /** 深色面同色系深底（气泡 / 选中胶囊 / 标签底）。 */
    val softDark: Color,
) {
    WARM_ORANGE(
        R.string.app_theme_warm_orange,
        Color(0xFFF26A12), Color(0xFFC2520A), Color(0xFFFFEAD9),
        Color(0xFFFFB27A), Color(0xFF3D2A1C),
    ),
    TECH_BLUE(
        R.string.app_theme_tech_blue,
        Color(0xFF2478E8), Color(0xFF1A5FC0), Color(0xFFE2EEFF),
        Color(0xFF8FC0FF), Color(0xFF1D2C44),
    ),
    PINE_GREEN(
        R.string.app_theme_pine_green,
        Color(0xFF1F9D6C), Color(0xFF147A52), Color(0xFFDCF3E8),
        Color(0xFF7FD9B2), Color(0xFF18362A),
    ),
    GRAPE_PURPLE(
        R.string.app_theme_grape_purple,
        Color(0xFF7C4DE0), Color(0xFF5F35BD), Color(0xFFECE4FD),
        Color(0xFFBDA3F7), Color(0xFF2C2347),
    ),
    SAKURA_PINK(
        R.string.app_theme_sakura_pink,
        Color(0xFFE84E7E), Color(0xFFC23362), Color(0xFFFDE3EC),
        Color(0xFFF7A3BF), Color(0xFF40202E),
    ),
}

/** 深浅模式：决定当前主题色用浅色面还是深色面，与主题色互不锁死。 */
enum class AppColorMode(@StringRes val labelRes: Int) {
    SYSTEM(R.string.app_color_mode_system),
    LIGHT(R.string.app_color_mode_light),
    DARK(R.string.app_color_mode_dark),
}

/**
 * 强调色阶：primary=选中/强调文字，strong=主按钮/开关/小圆点实心，
 * muted=图表/次级，soft=浅底（标签底/选中背景），track=轨道底，
 * heat=热力图 4 级色阶。
 */
data class AppPalette(
    val primary: Color,
    val strong: Color,
    val muted: Color,
    val soft: Color,
    val track: Color,
    val heat: List<Color>,
    val isDark: Boolean,
    /** strong 底（主按钮/选中胶囊）之上的文字与图标颜色。 */
    val onStrong: Color = Color.White,
)

/** 基础色：页面底 / 卡片 / 弹窗 / 正文 / 次文字 / 描边。只随深浅变。 */
data class AppBaseColors(
    val background: Color,
    val surface: Color,
    val popup: Color,
    val text: Color,
    val subText: Color,
    val stroke: Color,
)

/**
 * 某个主题色在某一面（浅/深）的全部令牌。页面只读 [LocalThemeTokens] /
 * [LocalAppPalette] 与 SaltTheme 基础色，不写死颜色。
 * 圆角分档五种主题色共用同一组常量，换色不换形状。
 */
data class AppThemeTokens(
    val theme: AppTheme,
    val palette: AppPalette,
    val base: AppBaseColors,
    /** 我发的气泡底 / 字色；回复气泡底；输入框与搜索框底。 */
    val bubbleMe: Color,
    val bubbleMeText: Color,
    val bubbleReply: Color,
    val inputBackground: Color,
    /** 圆角分档：分组卡 / 笔记与功能卡 / 列表行 / 标签 / 气泡 / 主按钮。 */
    val groupCorner: Dp = 28.dp,
    val cardCorner: Dp = 24.dp,
    val rowCorner: Dp = 16.dp,
    val tagCorner: Dp = 12.dp,
    val bubbleCorner: Dp = 24.dp,
    val buttonCorner: Dp = 999.dp,
    /** 选中胶囊底（底栏滑动胶囊 / 分段选中底的浅色形态）。 */
    val selectedPill: Color,
) {
    val isDark: Boolean get() = palette.isDark
}

private fun c(hex: Long) = Color(hex)

/** 某主题色在指定深浅面下的全部令牌。设置页小圆点与实际生效都取这里，保证一致。 */
fun themeTokensFor(theme: AppTheme, dark: Boolean): AppThemeTokens =
    if (dark) AppThemeTokens(
        theme = theme,
        palette = AppPalette(
            primary = theme.inkDark, strong = theme.swatch, muted = theme.inkDark,
            soft = theme.softDark, track = c(0xFF2B2D35),
            heat = listOf(theme.softDark, theme.ink, theme.swatch, theme.inkDark),
            isDark = true,
        ),
        base = AppBaseColors(
            background = c(0xFF17181D), surface = c(0xFF22242B), popup = c(0xFF3A3C46),
            text = c(0xFFF2F2F4), subText = c(0xFF8E9099), stroke = c(0xFF2E3038),
        ),
        bubbleMe = theme.softDark, bubbleMeText = c(0xFFF2F2F4),
        bubbleReply = c(0xFF2B2D35), inputBackground = c(0xFF2B2D35),
        selectedPill = theme.softDark,
    ) else AppThemeTokens(
        theme = theme,
        palette = AppPalette(
            primary = theme.ink, strong = theme.swatch, muted = theme.swatch,
            soft = theme.soft, track = theme.soft,
            heat = listOf(theme.soft, theme.inkDark, theme.swatch, theme.ink),
            isDark = false,
        ),
        base = AppBaseColors(
            background = c(0xFFF2F2F4), surface = c(0xFFFFFFFF), popup = c(0xFFFFFFFF),
            text = c(0xFF17181C), subText = c(0xFF8A8C94), stroke = c(0xFFEEEEF0),
        ),
        bubbleMe = theme.soft, bubbleMeText = c(0xFF17181C),
        bubbleReply = c(0xFFECECEF), inputBackground = c(0xFFECECEF),
        selectedPill = theme.soft,
    )

// 必须用动态 compositionLocalOf：static 版变化时 LazyColumn 已组合的可见 item
// 不会重组，换主题色/深浅要滑动才刷新（真机已复现）。
val LocalAppTheme = compositionLocalOf { AppTheme.WARM_ORANGE }

val LocalThemeTokens = compositionLocalOf { themeTokensFor(AppTheme.WARM_ORANGE, dark = false) }

val LocalAppPalette = compositionLocalOf { themeTokensFor(AppTheme.WARM_ORANGE, dark = false).palette }

/**
 * 解析存过的 app_theme：新五色直接命中；上一版五套整包主题的旧枚举名
 * 映射到最接近的主题色（墨黑/暗色无对应色，回默认暖橙；便签双色→松柏绿；
 * 蓝色科技→科技蓝），解析不出返回 null 走旧键迁移。
 */
fun parseAppTheme(name: String?): AppTheme? = when (name) {
    null -> null
    "INK_MINIMAL", "DARK" -> AppTheme.WARM_ORANGE
    "STICKY_DUO" -> AppTheme.PINE_GREEN
    "BLUE_TECH" -> AppTheme.TECH_BLUE
    else -> runCatching { enumValueOf<AppTheme>(name) }.getOrNull()
}

/**
 * 老用户迁移：旧「页面风格 style_theme / 主题色 accent_color / 深浅 theme_mode」
 * 映射到 (主题色, 深浅模式)。全都没存过（新用户/从未改外观）= 暖橙 + 跟随系统。
 * 旧键保留不删，回退旧版本不丢设置。
 *
 * - 页面风格：暗夜萤光→暖橙+深色，深海极光→科技蓝+深色，柔雾晨光→松柏绿+浅色。
 * - 主题色：蓝→科技蓝，青碧/绿→松柏绿，紫→葡萄紫，粉→樱粉，橙→暖橙；
 *   深浅模式取旧深浅设置（浅/深/跟随），没存过为跟随系统。
 * - 只存了深浅：主题色回默认暖橙，深浅模式取旧深浅。
 */
fun migrateLegacyTheme(
    styleTheme: String?,
    accentColor: String?,
    themeMode: String?,
): Pair<AppTheme, AppColorMode> {
    val legacyMode = when (themeMode) {
        "LIGHT" -> AppColorMode.LIGHT
        "DARK" -> AppColorMode.DARK
        else -> AppColorMode.SYSTEM
    }
    return when (styleTheme) {
        "NIGHT_GLOW" -> AppTheme.WARM_ORANGE to AppColorMode.DARK
        "DEEP_SEA" -> AppTheme.TECH_BLUE to AppColorMode.DARK
        "SOFT_MIST" -> AppTheme.PINE_GREEN to AppColorMode.LIGHT
        else -> when (accentColor) {
            "BLUE" -> AppTheme.TECH_BLUE to legacyMode
            "TEAL", "GREEN" -> AppTheme.PINE_GREEN to legacyMode
            "PURPLE" -> AppTheme.GRAPE_PURPLE to legacyMode
            "ROSE" -> AppTheme.SAKURA_PINK to legacyMode
            else -> AppTheme.WARM_ORANGE to legacyMode
        }
    }
}
