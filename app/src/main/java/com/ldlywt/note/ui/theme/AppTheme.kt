package com.ldlywt.note.ui.theme

import androidx.annotation.StringRes
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ldlywt.note.R

/**
 * 五套整包主题（设计稿 ideamemo-wu-tao-zhu-ti-she-ji）。
 *
 * 设置里只有一个「外观 → 主题」五选一，旧的「页面风格 / 主题色 / 深浅模式」
 * 三个设置已合并进来：一套主题同时定好配色、图标底衬与线宽、卡片圆角、
 * 聊天气泡、选中胶囊与数字字体，不只是换主色。
 *
 * - [WARM_ORANGE] A 暖橙圆润（默认）：主橙 #F96D16 / 深橙 #E85D04 / 浅橙 #FFF0E2，
 *   暖橙圆润图标（浅橙底衬 + 粗圆线条），选中胶囊 / 开关 / 增幅标签 / 薪火走暖橙。
 * - [INK_MINIMAL] B 墨黑极简：Muse 原版风，浅灰底白卡、浅蓝气泡、细线图标无彩底。
 * - [STICKY_DUO] C 便签双色：便签黄纸面 + 青绿强调，便签双色图标（黄底 + 青绿错位影）。
 * - [DARK] D 暗色模式：深灰分层 + 提亮橙，图标深橙底衬。
 * - [BLUE_TECH] E 蓝色科技：深蓝点阵底 + 青蓝描边图标 + 等宽数字 + 收紧圆角。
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
 * 一套主题的全部令牌。页面只读 [LocalThemeTokens] / [LocalAppPalette] 与
 * SaltTheme 基础色，不写死颜色、圆角与图标样式。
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

fun themeTokensFor(theme: AppTheme): AppThemeTokens = when (theme) {
    // A 暖橙圆润（默认）
    AppTheme.WARM_ORANGE -> AppThemeTokens(
        theme = theme,
        palette = AppPalette(
            primary = Color(0xFFF96D16),
            strong = Color(0xFFE85D04),
            muted = Color(0xFFF59A52),
            soft = Color(0xFFFFF0E2),
            track = Color(0xFFFFE3CC),
            heat = listOf(Color(0xFFFFD9B8), Color(0xFFFFB877), Color(0xFFF96D16), Color(0xFFC24E02)),
            isDark = false,
        ),
        base = AppBaseColors(
            background = Color(0xFFFFF8F1), surface = Color(0xFFFFFFFF), popup = Color(0xFFFFFFFF),
            text = Color(0xFF2B1A10), subText = Color(0xFF8A6F5F), stroke = Color(0xFFF3E2D3),
        ),
        bubbleMe = Color(0xFFFFE3CC), bubbleMeText = Color(0xFF7A2E00),
        bubbleReply = Color(0xFFF7EDE4), inputBackground = Color(0xFFFFF0E2),
        groupCorner = 28.dp, cardCorner = 24.dp, rowCorner = 16.dp,
        tagCorner = 12.dp, bubbleCorner = 24.dp, buttonCorner = 999.dp,
        selectedPill = Color(0xFFFFF0E2),
        iconStyle = ThemeIconStyle.ROUNDED_SOFT,
        iconStroke = 2.0f, iconStrokeFilled = 2.3f,
        iconBackdrop = Color(0xFFFFF0E2), iconAccent = Color(0xFFE85D04),
        iconBackdropCorner = 9.dp,
    )

    // B 墨黑极简（Muse 原版）
    AppTheme.INK_MINIMAL -> AppThemeTokens(
        theme = theme,
        palette = AppPalette(
            primary = Color(0xFF111113),
            strong = Color(0xFF111113),
            muted = Color(0xFF6E6E73),
            soft = Color(0xFFE9EAED),
            track = Color(0xFFE9EAED),
            heat = listOf(Color(0xFFC9DCF2), Color(0xFF93BCE8), Color(0xFF4A90D9), Color(0xFF1663B8)),
            isDark = false,
        ),
        base = AppBaseColors(
            background = Color(0xFFF1F1F3), surface = Color(0xFFFFFFFF), popup = Color(0xFFFFFFFF),
            text = Color(0xFF111113), subText = Color(0xFF8A8A8E), stroke = Color(0xFFE6E6E9),
        ),
        bubbleMe = Color(0xFFB7D8F8), bubbleMeText = Color(0xFF0B2A4A),
        bubbleReply = Color(0xFFE9EAED), inputBackground = Color(0xFFE9EAED),
        groupCorner = 28.dp, cardCorner = 24.dp, rowCorner = 16.dp,
        tagCorner = 12.dp, bubbleCorner = 24.dp, buttonCorner = 999.dp,
        selectedPill = Color(0xFFE9EAED),
        iconStyle = ThemeIconStyle.THIN_LINE,
        iconStroke = 1.6f, iconStrokeFilled = 2.0f,
        iconBackdrop = Color.Transparent, iconAccent = Color(0xFF111113),
        iconBackdropCorner = 9.dp,
    )

    // C 便签双色：便签黄 + 青绿
    AppTheme.STICKY_DUO -> AppThemeTokens(
        theme = theme,
        palette = AppPalette(
            primary = Color(0xFF0F766E),
            strong = Color(0xFF0B6B64),
            muted = Color(0xFF14B8A6),
            soft = Color(0xFFFEF3C7),
            track = Color(0xFFFDE68A),
            heat = listOf(Color(0xFFFDE68A), Color(0xFFFACC15), Color(0xFF14B8A6), Color(0xFF0F766E)),
            isDark = false,
        ),
        base = AppBaseColors(
            background = Color(0xFFFFF6DC), surface = Color(0xFFFFFDF4), popup = Color(0xFFFFFDF4),
            text = Color(0xFF33301F), subText = Color(0xFF8A8262), stroke = Color(0xFFEFE3B8),
        ),
        bubbleMe = Color(0xFFFEF08A), bubbleMeText = Color(0xFF713F12),
        bubbleReply = Color(0xFFCCFBF1), inputBackground = Color(0xFFFEF3C7),
        groupCorner = 22.dp, cardCorner = 18.dp, rowCorner = 14.dp,
        tagCorner = 10.dp, bubbleCorner = 18.dp, buttonCorner = 999.dp,
        selectedPill = Color(0xFFFEF3C7),
        iconStyle = ThemeIconStyle.STICKY_DUO,
        iconStroke = 2.0f, iconStrokeFilled = 2.3f,
        iconBackdrop = Color(0xFFFEF08A), iconAccent = Color(0xFF14B8A6),
        iconBackdropCorner = 7.dp,
    )

    // D 暗色模式：深灰分层 + 提亮橙
    AppTheme.DARK -> AppThemeTokens(
        theme = theme,
        palette = AppPalette(
            primary = Color(0xFFFF8A3D),
            strong = Color(0xFFF96D16),
            muted = Color(0xFFFFB877),
            soft = Color(0xFF3A2415),
            track = Color(0xFF33231A),
            heat = listOf(Color(0xFF4A2A12), Color(0xFF8A4A16), Color(0xFFF96D16), Color(0xFFFFB877)),
            isDark = true,
        ),
        base = AppBaseColors(
            background = Color(0xFF17181A), surface = Color(0xFF232428), popup = Color(0xFF2A2B2E),
            text = Color(0xFFF2F2F3), subText = Color(0xFFA8A8AE), stroke = Color(0xFF333438),
        ),
        bubbleMe = Color(0xFF8A3D08), bubbleMeText = Color(0xFFFFE8D6),
        bubbleReply = Color(0xFF2A2B2E), inputBackground = Color(0xFF2A2B2E),
        groupCorner = 28.dp, cardCorner = 24.dp, rowCorner = 16.dp,
        tagCorner = 12.dp, bubbleCorner = 24.dp, buttonCorner = 999.dp,
        selectedPill = Color(0xFF3A2415),
        iconStyle = ThemeIconStyle.DARK_SOFT,
        iconStroke = 2.0f, iconStrokeFilled = 2.3f,
        iconBackdrop = Color(0xFF3A2415), iconAccent = Color(0xFFFF8A3D),
        iconBackdropCorner = 9.dp,
    )

    // E 蓝色科技：深蓝点阵 + 青蓝描边 + 等宽数字 + 收紧圆角
    AppTheme.BLUE_TECH -> AppThemeTokens(
        theme = theme,
        palette = AppPalette(
            primary = Color(0xFF22D3EE),
            strong = Color(0xFF22B8E6),
            muted = Color(0xFF38BDF8),
            soft = Color(0xFF12314D),
            track = Color(0xFF16324F),
            heat = listOf(Color(0xFF12314D), Color(0xFF155E7A), Color(0xFF0891B2), Color(0xFF22D3EE)),
            isDark = true,
            onStrong = Color(0xFF03202E),
        ),
        base = AppBaseColors(
            background = Color(0xFF0A1628), surface = Color(0xFF101E33), popup = Color(0xFF14263F),
            text = Color(0xFFE6F2FF), subText = Color(0xFF8FB3D9), stroke = Color(0xFF1E3A5C),
        ),
        bubbleMe = Color(0xFF0E4A66), bubbleMeText = Color(0xFFD9F4FF),
        bubbleReply = Color(0xFF14263F), inputBackground = Color(0xFF101E33),
        groupCorner = 16.dp, cardCorner = 12.dp, rowCorner = 10.dp,
        tagCorner = 8.dp, bubbleCorner = 14.dp, buttonCorner = 14.dp,
        selectedPill = Color(0xFF12314D),
        iconStyle = ThemeIconStyle.TECH_OUTLINE,
        iconStroke = 1.7f, iconStrokeFilled = 2.1f,
        iconBackdrop = Color.Transparent, iconAccent = Color(0xFF22D3EE),
        iconBackdropCorner = 6.dp,
        monoNumbers = true,
        dotGrid = true,
        dotColor = Color(0xFF1E3A5C),
    )
}

val LocalAppTheme = staticCompositionLocalOf { AppTheme.WARM_ORANGE }

val LocalThemeTokens = staticCompositionLocalOf { themeTokensFor(AppTheme.WARM_ORANGE) }

val LocalAppPalette = staticCompositionLocalOf { themeTokensFor(AppTheme.WARM_ORANGE).palette }

/**
 * 老用户迁移：旧「页面风格 style_theme / 主题色 accent_color / 深浅 theme_mode」
 * 三个偏好映射到最接近的新主题。任一旧键都没存过（新用户或从未改过外观）
 * 返回默认 A 暖橙；旧键保留不删，回退旧版本不丢设置。
 *
 * 映射表：
 * - 页面风格：暗夜萤光→D 暗色，深海极光→E 蓝色科技，柔雾晨光→C 便签双色（彩色浅色）。
 * - 深浅=深色：主题色蓝→E 蓝色科技，其余→D 暗色。
 * - 主题色：蓝→E，青碧/绿/紫/粉→C 便签双色（彩色浅色），
 *   「Muse 原版」(旧枚举名 ORANGE)→B 墨黑极简（保持 muse 分支原样）。
 * - 只存了深浅=跟随系统且系统当前深色→D 暗色；浅色/跟随浅色→A 暖橙。
 */
fun migrateLegacyTheme(
    styleTheme: String?,
    accentColor: String?,
    themeMode: String?,
    systemDark: Boolean,
): AppTheme {
    when (styleTheme) {
        "NIGHT_GLOW" -> return AppTheme.DARK
        "DEEP_SEA" -> return AppTheme.BLUE_TECH
        "SOFT_MIST" -> return AppTheme.STICKY_DUO
        // DEFAULT / 未知值：继续看主题色与深浅
    }
    if (themeMode == "DARK") {
        return if (accentColor == "BLUE") AppTheme.BLUE_TECH else AppTheme.DARK
    }
    when (accentColor) {
        "BLUE" -> return AppTheme.BLUE_TECH
        "TEAL", "GREEN", "PURPLE", "ROSE" -> return AppTheme.STICKY_DUO
        "ORANGE" -> return AppTheme.INK_MINIMAL
    }
    if (themeMode == "SYSTEM" && systemDark) return AppTheme.DARK
    return AppTheme.WARM_ORANGE
}
