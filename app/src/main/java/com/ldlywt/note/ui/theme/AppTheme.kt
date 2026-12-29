package com.ldlywt.note.ui.theme

import androidx.annotation.StringRes
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ldlywt.note.R

/**
 * 五套整包主题 + 配色模式（设计稿 ideamemo-wu-tao-zhu-ti-she-ji，
 * 切换方式参考 T3 Code：配色模式三卡 + 主题双圆浅深预览网格）。
 *
 * 两个维度互不锁死：
 * - [AppTheme] 决定配色与风格（图标底衬/线宽、卡片圆角、气泡、选中胶囊、数字字体），
 *   每套都有浅色面与深色面，双圆预览展示的就是这两面，实际生效与预览一致。
 * - [AppColorMode] 决定用哪一面：跟随系统 / 浅色 / 深色。
 * D「暗色模式」主题的本体是深色面（深灰分层 + 提亮橙），浅色面为中性灰 + 橙，
 * 所以选 D 再选浅色/跟随系统不会被锁死在深色。
 *
 * - [AppTheme.WARM_ORANGE] A 暖橙圆润（默认）：主橙 #F96D16 / 深橙 #E85D04 / 浅橙 #FFF0E2。
 * - [AppTheme.INK_MINIMAL] B 墨黑极简：Muse 原版风，细线图标无彩底。
 * - [AppTheme.STICKY_DUO] C 便签双色：便签黄 + 青绿，便签双色图标。
 * - [AppTheme.DARK] D 暗色模式：深灰分层 + 提亮橙（浅色面中性灰橙）。
 * - [AppTheme.BLUE_TECH] E 蓝色科技：点阵底 + 青蓝描边 + 等宽数字 + 收紧圆角。
 */
enum class AppTheme(
    @StringRes val labelRes: Int,
    @StringRes val descRes: Int,
) {
    WARM_ORANGE(R.string.app_theme_warm_orange, R.string.app_theme_warm_orange_desc),
    INK_MINIMAL(R.string.app_theme_ink_minimal, R.string.app_theme_ink_minimal_desc),
    STICKY_DUO(R.string.app_theme_sticky_duo, R.string.app_theme_sticky_duo_desc),
    DARK(R.string.app_theme_dark, R.string.app_theme_dark_desc),
    BLUE_TECH(R.string.app_theme_blue_tech, R.string.app_theme_blue_tech_desc),
}

/** 配色模式（T3 Code 三卡）：决定当前主题用浅色面还是深色面。 */
enum class AppColorMode(@StringRes val labelRes: Int) {
    SYSTEM(R.string.app_color_mode_system),
    LIGHT(R.string.app_color_mode_light),
    DARK(R.string.app_color_mode_dark),
}

/** 图标风格（图标三套设计稿 ideamemo-tu-biao-san-tao-she-ji + 暗色/科技变体）。 */
enum class ThemeIconStyle {
    /** A 暖橙圆润：浅色圆润底衬 + 2.0 粗圆线条。 */
    ROUNDED_SOFT,

    /** B 墨黑极简：无底衬、1.6 细线。 */
    THIN_LINE,

    /** C 便签双色：便签黄底 + 青绿错位影 + 2.0 线条。 */
    STICKY_DUO,

    /** D 暗色：深橙低透明底衬 + 2.0 线条。 */
    DARK_SOFT,

    /** E 蓝色科技：方形青蓝描边框、无填充 + 1.7 线条。 */
    TECH_OUTLINE,
}

/**
 * 强调色阶：一套主题内不同控件的深浅层次。
 * primary=选中/强调文字，strong=主按钮/开关/选中胶囊实心，muted=图表/次级，
 * soft=浅底（标签底/选中背景/图标底衬），track=轨道底，heat=热力图 4 级色阶。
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

/** 基础色：页面底 / 卡片 / 弹窗 / 正文 / 次文字 / 描边。 */
data class AppBaseColors(
    val background: Color,
    val surface: Color,
    val popup: Color,
    val text: Color,
    val subText: Color,
    val stroke: Color,
)

/**
 * 一套主题某一面（浅/深）的全部令牌。页面只读 [LocalThemeTokens] /
 * [LocalAppPalette] 与 SaltTheme 基础色，不写死颜色、圆角与图标样式。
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
    val groupCorner: Dp,
    val cardCorner: Dp,
    val rowCorner: Dp,
    val tagCorner: Dp,
    val bubbleCorner: Dp,
    val buttonCorner: Dp,
    /** 选中胶囊底（底栏滑动胶囊 / 分段选中底的浅色形态）。 */
    val selectedPill: Color,
    val iconStyle: ThemeIconStyle,
    /** 图标线宽（24 网格单位）：未选中 / 选中填实。 */
    val iconStroke: Float,
    val iconStrokeFilled: Float,
    /** 图标底衬色（无底衬主题为透明）与第二色（便签错位影 / 科技描边）。 */
    val iconBackdrop: Color,
    val iconAccent: Color,
    /** 图标底衬圆角（科技主题收紧为方框）。 */
    val iconBackdropCorner: Dp,
    /** 数字是否等宽（蓝色科技）。 */
    val monoNumbers: Boolean = false,
    /** 页面底是否铺点阵（蓝色科技）。 */
    val dotGrid: Boolean = false,
    /** 点阵点色（dotGrid 时有效）。 */
    val dotColor: Color = Color.Transparent,
) {
    val isDark: Boolean get() = palette.isDark
}

/** 圆角/图标等风格面：同一主题浅深两面共用，只换颜色。 */
private data class ThemeShape(
    val groupCorner: Dp, val cardCorner: Dp, val rowCorner: Dp,
    val tagCorner: Dp, val bubbleCorner: Dp, val buttonCorner: Dp,
    val iconStyle: ThemeIconStyle, val iconStroke: Float, val iconStrokeFilled: Float,
    val iconBackdropCorner: Dp, val monoNumbers: Boolean = false, val dotGrid: Boolean = false,
)

private fun shapeFor(theme: AppTheme, dark: Boolean): ThemeShape = when (theme) {
    AppTheme.WARM_ORANGE -> ThemeShape(
        28.dp, 24.dp, 16.dp, 12.dp, 24.dp, 999.dp,
        if (dark) ThemeIconStyle.DARK_SOFT else ThemeIconStyle.ROUNDED_SOFT,
        2.0f, 2.3f, 9.dp,
    )
    AppTheme.INK_MINIMAL -> ThemeShape(
        28.dp, 24.dp, 16.dp, 12.dp, 24.dp, 999.dp,
        ThemeIconStyle.THIN_LINE, 1.6f, 2.0f, 9.dp,
    )
    AppTheme.STICKY_DUO -> ThemeShape(
        22.dp, 18.dp, 14.dp, 10.dp, 18.dp, 999.dp,
        ThemeIconStyle.STICKY_DUO, 2.0f, 2.3f, 7.dp,
    )
    AppTheme.DARK -> ThemeShape(
        28.dp, 24.dp, 16.dp, 12.dp, 24.dp, 999.dp,
        if (dark) ThemeIconStyle.DARK_SOFT else ThemeIconStyle.ROUNDED_SOFT,
        2.0f, 2.3f, 9.dp,
    )
    AppTheme.BLUE_TECH -> ThemeShape(
        16.dp, 12.dp, 10.dp, 8.dp, 14.dp, 14.dp,
        ThemeIconStyle.TECH_OUTLINE, 1.7f, 2.1f, 6.dp,
        monoNumbers = true, dotGrid = true,
    )
}

private fun tokens(
    theme: AppTheme, dark: Boolean, palette: AppPalette, base: AppBaseColors,
    bubbleMe: Color, bubbleMeText: Color, bubbleReply: Color, inputBackground: Color,
    selectedPill: Color, iconBackdrop: Color, iconAccent: Color,
    dotColor: Color = Color.Transparent,
): AppThemeTokens {
    val shape = shapeFor(theme, dark)
    return AppThemeTokens(
        theme = theme, palette = palette, base = base,
        bubbleMe = bubbleMe, bubbleMeText = bubbleMeText,
        bubbleReply = bubbleReply, inputBackground = inputBackground,
        groupCorner = shape.groupCorner, cardCorner = shape.cardCorner,
        rowCorner = shape.rowCorner, tagCorner = shape.tagCorner,
        bubbleCorner = shape.bubbleCorner, buttonCorner = shape.buttonCorner,
        selectedPill = selectedPill, iconStyle = shape.iconStyle,
        iconStroke = shape.iconStroke, iconStrokeFilled = shape.iconStrokeFilled,
        iconBackdrop = iconBackdrop, iconAccent = iconAccent,
        iconBackdropCorner = shape.iconBackdropCorner,
        monoNumbers = shape.monoNumbers, dotGrid = shape.dotGrid, dotColor = dotColor,
    )
}

private fun c(hex: Long) = Color(hex)

/** 某套主题在指定深浅面下的全部令牌。双圆预览与实际生效都取这里，保证一致。 */
fun themeTokensFor(theme: AppTheme, dark: Boolean): AppThemeTokens = when (theme) {

    // A 暖橙圆润（默认）
    AppTheme.WARM_ORANGE -> if (dark) tokens(
        theme, true,
        palette = AppPalette(c(0xFFFF8A3D), c(0xFFF96D16), c(0xFFFFB877), c(0xFF3A2415), c(0xFF33231A),
            listOf(c(0xFF4A2A12), c(0xFF8A4A16), c(0xFFF96D16), c(0xFFFFB877)), isDark = true),
        base = AppBaseColors(c(0xFF1D130C), c(0xFF2A1D14), c(0xFF33241A), c(0xFFFFF3E8), c(0xFFC4A68F), c(0xFF3D2A1E)),
        bubbleMe = c(0xFF8A3D08), bubbleMeText = c(0xFFFFE8D6),
        bubbleReply = c(0xFF33241A), inputBackground = c(0xFF33241A),
        selectedPill = c(0xFF3A2415), iconBackdrop = c(0xFF3A2415), iconAccent = c(0xFFFF8A3D),
    ) else tokens(
        theme, false,
        palette = AppPalette(c(0xFFF96D16), c(0xFFE85D04), c(0xFFF59A52), c(0xFFFFF0E2), c(0xFFFFE3CC),
            listOf(c(0xFFFFD9B8), c(0xFFFFB877), c(0xFFF96D16), c(0xFFC24E02)), isDark = false),
        base = AppBaseColors(c(0xFFFFF8F1), c(0xFFFFFFFF), c(0xFFFFFFFF), c(0xFF2B1A10), c(0xFF8A6F5F), c(0xFFF3E2D3)),
        bubbleMe = c(0xFFFFE3CC), bubbleMeText = c(0xFF7A2E00),
        bubbleReply = c(0xFFF7EDE4), inputBackground = c(0xFFFFF0E2),
        selectedPill = c(0xFFFFF0E2), iconBackdrop = c(0xFFFFF0E2), iconAccent = c(0xFFE85D04),
    )

    // B 墨黑极简（Muse 原版：浅灰底白卡浅蓝气泡 / 深灰底灰卡深蓝气泡）
    AppTheme.INK_MINIMAL -> if (dark) tokens(
        theme, true,
        palette = AppPalette(c(0xFFF2F2F3), c(0xFFF2F2F3), c(0xFFA8A8AE), c(0xFF2A2B2E), c(0xFF2A2B2E),
            listOf(c(0xFF1E3A57), c(0xFF25568F), c(0xFF3B7FDF), c(0xFF93BCE8)), isDark = true,
            onStrong = c(0xFF111113)),
        base = AppBaseColors(c(0xFF17181A), c(0xFF232428), c(0xFF2A2B2E), c(0xFFF2F2F3), c(0xFFA8A8AE), c(0xFF333438)),
        bubbleMe = c(0xFF2E5F8F), bubbleMeText = c(0xFFEAF3FD),
        bubbleReply = c(0xFF2A2B2E), inputBackground = c(0xFF2A2B2E),
        selectedPill = c(0xFF2A2B2E), iconBackdrop = Color.Transparent, iconAccent = c(0xFFF2F2F3),
    ) else tokens(
        theme, false,
        palette = AppPalette(c(0xFF111113), c(0xFF111113), c(0xFF6E6E73), c(0xFFE9EAED), c(0xFFE9EAED),
            listOf(c(0xFFC9DCF2), c(0xFF93BCE8), c(0xFF4A90D9), c(0xFF1663B8)), isDark = false),
        base = AppBaseColors(c(0xFFF1F1F3), c(0xFFFFFFFF), c(0xFFFFFFFF), c(0xFF111113), c(0xFF8A8A8E), c(0xFFE6E6E9)),
        bubbleMe = c(0xFFB7D8F8), bubbleMeText = c(0xFF0B2A4A),
        bubbleReply = c(0xFFE9EAED), inputBackground = c(0xFFE9EAED),
        selectedPill = c(0xFFE9EAED), iconBackdrop = Color.Transparent, iconAccent = c(0xFF111113),
    )

    // C 便签双色：便签黄 + 青绿
    AppTheme.STICKY_DUO -> if (dark) tokens(
        theme, true,
        palette = AppPalette(c(0xFF2DD4BF), c(0xFF14B8A6), c(0xFFFACC15), c(0xFF3A3312), c(0xFF332E14),
            listOf(c(0xFF4A3F10), c(0xFF8A6D12), c(0xFF14B8A6), c(0xFF2DD4BF)), isDark = true,
            onStrong = c(0xFF04211D)),
        base = AppBaseColors(c(0xFF1F1B0E), c(0xFF2A2413), c(0xFF332C17), c(0xFFF5EFD8), c(0xFFB8AD85), c(0xFF3D3520)),
        bubbleMe = c(0xFF713F12), bubbleMeText = c(0xFFFEF3C7),
        bubbleReply = c(0xFF134E4A), inputBackground = c(0xFF2A2413),
        selectedPill = c(0xFF3A3312), iconBackdrop = c(0xFF713F12), iconAccent = c(0xFF14B8A6),
    ) else tokens(
        theme, false,
        palette = AppPalette(c(0xFF0F766E), c(0xFF0B6B64), c(0xFF14B8A6), c(0xFFFEF3C7), c(0xFFFDE68A),
            listOf(c(0xFFFDE68A), c(0xFFFACC15), c(0xFF14B8A6), c(0xFF0F766E)), isDark = false),
        base = AppBaseColors(c(0xFFFFF6DC), c(0xFFFFFDF4), c(0xFFFFFDF4), c(0xFF33301F), c(0xFF8A8262), c(0xFFEFE3B8)),
        bubbleMe = c(0xFFFEF08A), bubbleMeText = c(0xFF713F12),
        bubbleReply = c(0xFFCCFBF1), inputBackground = c(0xFFFEF3C7),
        selectedPill = c(0xFFFEF3C7), iconBackdrop = c(0xFFFEF08A), iconAccent = c(0xFF14B8A6),
    )

    // D 暗色模式：本体深灰分层 + 提亮橙；浅色面中性灰 + 橙（不锁死深色）
    AppTheme.DARK -> if (dark) tokens(
        theme, true,
        palette = AppPalette(c(0xFFFF8A3D), c(0xFFF96D16), c(0xFFFFB877), c(0xFF3A2415), c(0xFF33231A),
            listOf(c(0xFF4A2A12), c(0xFF8A4A16), c(0xFFF96D16), c(0xFFFFB877)), isDark = true),
        base = AppBaseColors(c(0xFF17181A), c(0xFF232428), c(0xFF2A2B2E), c(0xFFF2F2F3), c(0xFFA8A8AE), c(0xFF333438)),
        bubbleMe = c(0xFF8A3D08), bubbleMeText = c(0xFFFFE8D6),
        bubbleReply = c(0xFF2A2B2E), inputBackground = c(0xFF2A2B2E),
        selectedPill = c(0xFF3A2415), iconBackdrop = c(0xFF3A2415), iconAccent = c(0xFFFF8A3D),
    ) else tokens(
        theme, false,
        palette = AppPalette(c(0xFFF96D16), c(0xFFE85D04), c(0xFFF59A52), c(0xFFFFF0E2), c(0xFFE5E7EB),
            listOf(c(0xFFFFD9B8), c(0xFFFFB877), c(0xFFF96D16), c(0xFFC24E02)), isDark = false),
        base = AppBaseColors(c(0xFFF3F4F6), c(0xFFFFFFFF), c(0xFFFFFFFF), c(0xFF1F2430), c(0xFF6B7280), c(0xFFE5E7EB)),
        bubbleMe = c(0xFFFFE3CC), bubbleMeText = c(0xFF7A2E00),
        bubbleReply = c(0xFFE9EAED), inputBackground = c(0xFFE9EAED),
        selectedPill = c(0xFFFFF0E2), iconBackdrop = c(0xFFFFF0E2), iconAccent = c(0xFFE85D04),
    )

    // E 蓝色科技：点阵 + 青蓝描边 + 等宽数字 + 收紧圆角（浅面浅蓝点阵 / 深面深蓝点阵）
    AppTheme.BLUE_TECH -> if (dark) tokens(
        theme, true,
        palette = AppPalette(c(0xFF22D3EE), c(0xFF22B8E6), c(0xFF38BDF8), c(0xFF12314D), c(0xFF16324F),
            listOf(c(0xFF12314D), c(0xFF155E7A), c(0xFF0891B2), c(0xFF22D3EE)), isDark = true,
            onStrong = c(0xFF03202E)),
        base = AppBaseColors(c(0xFF0A1628), c(0xFF101E33), c(0xFF14263F), c(0xFFE6F2FF), c(0xFF8FB3D9), c(0xFF1E3A5C)),
        bubbleMe = c(0xFF0E4A66), bubbleMeText = c(0xFFD9F4FF),
        bubbleReply = c(0xFF14263F), inputBackground = c(0xFF101E33),
        selectedPill = c(0xFF12314D), iconBackdrop = Color.Transparent, iconAccent = c(0xFF22D3EE),
        dotColor = c(0xFF1E3A5C),
    ) else tokens(
        theme, false,
        palette = AppPalette(c(0xFF0284C7), c(0xFF0891B2), c(0xFF38BDF8), c(0xFFE0F2FE), c(0xFFBAE6FD),
            listOf(c(0xFFBAE6FD), c(0xFF7DD3FC), c(0xFF0284C7), c(0xFF075985)), isDark = false),
        base = AppBaseColors(c(0xFFEEF6FF), c(0xFFFFFFFF), c(0xFFFFFFFF), c(0xFF0B2A4A), c(0xFF5B7A99), c(0xFFCFE3F5)),
        bubbleMe = c(0xFFBAE6FD), bubbleMeText = c(0xFF075985),
        bubbleReply = c(0xFFE0F2FE), inputBackground = c(0xFFE0F2FE),
        selectedPill = c(0xFFE0F2FE), iconBackdrop = Color.Transparent, iconAccent = c(0xFF0891B2),
        dotColor = c(0xFFB9D6F2),
    )
}

val LocalAppTheme = staticCompositionLocalOf { AppTheme.WARM_ORANGE }

val LocalThemeTokens = staticCompositionLocalOf { themeTokensFor(AppTheme.WARM_ORANGE, dark = false) }

val LocalAppPalette = staticCompositionLocalOf { themeTokensFor(AppTheme.WARM_ORANGE, dark = false).palette }

/**
 * 老用户迁移：旧「页面风格 style_theme / 主题色 accent_color / 深浅 theme_mode」
 * 映射到 (新主题, 配色模式)。全都没存过（新用户/从未改外观）= A 暖橙 + 跟随系统。
 * 旧键保留不删，回退旧版本不丢设置。
 *
 * - 页面风格：暗夜萤光→D+深色，深海极光→E+深色，柔雾晨光→C+浅色。
 * - 主题色：蓝→E，青碧/绿/紫/粉→C，「Muse 原版」(旧枚举名 ORANGE)→B；
 *   配色模式取旧深浅设置（浅/深/跟随），没存过为跟随系统。
 * - 只存了深浅：主题回默认 A，配色模式取旧深浅（深色即 A 的深色面暖橙暗色）。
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
        "NIGHT_GLOW" -> AppTheme.DARK to AppColorMode.DARK
        "DEEP_SEA" -> AppTheme.BLUE_TECH to AppColorMode.DARK
        "SOFT_MIST" -> AppTheme.STICKY_DUO to AppColorMode.LIGHT
        else -> when (accentColor) {
            "BLUE" -> AppTheme.BLUE_TECH to legacyMode
            "TEAL", "GREEN", "PURPLE", "ROSE" -> AppTheme.STICKY_DUO to legacyMode
            "ORANGE" -> AppTheme.INK_MINIMAL to legacyMode
            else -> AppTheme.WARM_ORANGE to legacyMode
        }
    }
}
