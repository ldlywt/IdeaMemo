package com.ldlywt.note.utils

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.ldlywt.note.platform.applyPlatformThemeMode
import com.ldlywt.note.platform.createPreferencesDataStore
import com.ldlywt.note.platform.isSystemDarkNow
import com.ldlywt.note.ui.theme.AccentColor
import com.ldlywt.note.ui.theme.StyleTheme
import com.ldlywt.note.shared.resources.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.StringResource

private const val THEME_PREFERENCES = "THEME_PREFERENCES"


object SettingsPreferences {
    enum class ThemeMode(val resId: StringResource) {
        LIGHT(Res.string.light_mode), DARK(Res.string.dark_mode), SYSTEM(Res.string.use_device_theme),
    }

    private object PreferencesKeys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val STYLE_THEME = stringPreferencesKey("style_theme")
        val FIRST_LAUNCH = booleanPreferencesKey("first_launch")
        val FONT_SCALE = intPreferencesKey("font_scale")
        val AUTO_LINK = booleanPreferencesKey("auto_link")
        val FLOATING_BALL = booleanPreferencesKey("floating_ball")
        val SHOW_COMMENT_CARD = booleanPreferencesKey("show_comment_card")
        val DESKTOP_TIMELINE_COLUMNS = intPreferencesKey("desktop_timeline_columns")
        val DESKTOP_COMPACT_CARDS = booleanPreferencesKey("desktop_compact_cards")
    }

    /** Available text scale percentages applied to the whole app. */
    val fontScaleOptions = listOf(85, 100, 115, 130)


    // 阶段 2：底层换 shared 的 DataStore KMP 工厂，存储名/文件位置不变
    // （filesDir/datastore/THEME_PREFERENCES.preferences_pb），老设置原地打开。
    // 阶段 5：本对象进 commonMain，Android/桌面共用同一套主题设置；
    // AppCompat 夜模式与系统深色探测走 platform expect/actual。
    private val themePreferences = createPreferencesDataStore(THEME_PREFERENCES)

    val themeMode = themePreferences.getEnum(PreferencesKeys.THEME_MODE, ThemeMode.SYSTEM)
    val accentColor = themePreferences.getEnum(PreferencesKeys.ACCENT_COLOR, AccentColor.GREEN)

    /** 全局风格主题（默认 / 暗夜萤光 / 深海极光 / 柔雾晨光）。 */
    val styleTheme = themePreferences.getEnum(PreferencesKeys.STYLE_THEME, StyleTheme.DEFAULT)
    val firstLaunch = themePreferences.getBoolean(PreferencesKeys.FIRST_LAUNCH, true)

    /** Text scale in percent, e.g. 100 means the system font scale. */
    val fontScale = themePreferences.getInt(PreferencesKeys.FONT_SCALE, 100)
    val autoLinkEnabled = themePreferences.getBoolean(PreferencesKeys.AUTO_LINK, true)

    /** 是否开启悬浮球快速记录。 */
    val floatingBallEnabled = themePreferences.getBoolean(PreferencesKeys.FLOATING_BALL, false)

    /** 是否在首页把评论作为独立卡片单独展示（默认开启，与历史行为一致）。 */
    val showCommentCard = themePreferences.getBoolean(PreferencesKeys.SHOW_COMMENT_CARD, true)

    /**
     * 桌面时间线列数（Memos 式改版阶段 3）：1 单列 / 2 双列 / 3 三列，
     * 默认单列。仅桌面中栏读取，手机端不读此键、行为不变；写入时钳制 1..3。
     */
    val desktopTimelineColumns =
        themePreferences.getInt(PreferencesKeys.DESKTOP_TIMELINE_COLUMNS, 1)
            .map { it.coerceIn(1, 3) }

    /** 桌面时间线紧凑卡片模式（阶段 3）：收紧内边距/限行/图片高，默认关闭。 */
    val desktopCompactCards =
        themePreferences.getBoolean(PreferencesKeys.DESKTOP_COMPACT_CARDS, false)

    // ---- 系统深色模式实时状态 ----
    // 部分国产 ROM 上 AppCompatDelegate / isSystemInDarkTheme() 无法感知运行时的 uiMode 变化，
    // 因此由 Application 注册 ComponentCallbacks 主动监听并写入此 Flow，Compose 收集后重组主题。
    private val _systemDark = MutableStateFlow(false)
    val systemDark: StateFlow<Boolean> = _systemDark

    fun isSystemDarkNow(): Boolean = com.ldlywt.note.platform.isSystemDarkNow()

    fun updateSystemDark(isDark: Boolean) {
        if (_systemDark.value != isDark) _systemDark.value = isDark
    }

    private suspend fun <T> updatePreference(key: Preferences.Key<T>, value: T) {
        themePreferences.edit { preferences ->
            preferences[key] = value
        }
    }

    fun applyAppCompatThemeMode(themeMode: ThemeMode) {
        applyPlatformThemeMode(themeMode.name)
    }

    suspend fun changeThemeMode(themeMode: ThemeMode) {
        updatePreference(PreferencesKeys.THEME_MODE, themeMode.name)
        withContext(Dispatchers.Main) {
            applyAppCompatThemeMode(themeMode)
        }
    }


    suspend fun changeAccentColor(accent: AccentColor) {
        updatePreference(PreferencesKeys.ACCENT_COLOR, accent.name)
    }

    suspend fun changeStyleTheme(theme: StyleTheme) {
        updatePreference(PreferencesKeys.STYLE_THEME, theme.name)
    }

    suspend fun changeFirstLaunch(isFirst: Boolean) {
        updatePreference(PreferencesKeys.FIRST_LAUNCH, isFirst)
    }

    suspend fun changeFontScale(scalePercent: Int) {
        updatePreference(PreferencesKeys.FONT_SCALE, scalePercent)
    }

    suspend fun changeAutoLink(enabled: Boolean) {
        updatePreference(PreferencesKeys.AUTO_LINK, enabled)
    }

    suspend fun changeFloatingBallEnabled(enabled: Boolean) {
        updatePreference(PreferencesKeys.FLOATING_BALL, enabled)
    }

    suspend fun changeShowCommentCard(enabled: Boolean) {
        updatePreference(PreferencesKeys.SHOW_COMMENT_CARD, enabled)
    }

    suspend fun changeDesktopTimelineColumns(columns: Int) {
        updatePreference(PreferencesKeys.DESKTOP_TIMELINE_COLUMNS, columns.coerceIn(1, 3))
    }

    suspend fun changeDesktopCompactCards(enabled: Boolean) {
        updatePreference(PreferencesKeys.DESKTOP_COMPACT_CARDS, enabled)
    }
}


