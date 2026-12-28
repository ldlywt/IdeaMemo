package com.ldlywt.note.utils

import android.content.Context
import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ldlywt.note.App
import com.ldlywt.note.R
import com.ldlywt.note.ui.theme.AccentColor
import com.ldlywt.note.ui.theme.StyleTheme
import com.ldlywt.note.ui.theme.UiDensity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private const val THEME_PREFERENCES = "THEME_PREFERENCES"
private val Context.themePreferences by preferencesDataStore(name = THEME_PREFERENCES)


object SettingsPreferences {
    enum class ThemeMode(@StringRes val resId: Int) {
        LIGHT(R.string.light_mode), DARK(R.string.dark_mode), SYSTEM(R.string.use_device_theme),
    }

    private object PreferencesKeys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val STYLE_THEME = stringPreferencesKey("style_theme")
        val FIRST_LAUNCH = booleanPreferencesKey("first_launch")
        val FONT_SCALE = intPreferencesKey("font_scale")
        val UI_DENSITY = stringPreferencesKey("ui_density")
        val AUTO_LINK = booleanPreferencesKey("auto_link")
        val FLOATING_BALL = booleanPreferencesKey("floating_ball")
        val SHOW_COMMENT_CARD = booleanPreferencesKey("show_comment_card")
    }

    /** Available text scale percentages applied to the whole app. */
    val fontScaleOptions = listOf(85, 100, 115, 130)


    private val themePreferences = App.instance.themePreferences

    val themeMode = themePreferences.getEnum(PreferencesKeys.THEME_MODE, ThemeMode.SYSTEM)
    val accentColor = themePreferences.getEnum(PreferencesKeys.ACCENT_COLOR, AccentColor.GREEN)

    /** 全局风格主题（默认 / 暗夜萤光 / 深海极光 / 柔雾晨光）。 */
    val styleTheme = themePreferences.getEnum(PreferencesKeys.STYLE_THEME, StyleTheme.DEFAULT)
    val firstLaunch = themePreferences.getBoolean(PreferencesKeys.FIRST_LAUNCH, true)

    /** Text scale in percent, e.g. 100 means the system font scale. */
    val fontScale = themePreferences.getInt(PreferencesKeys.FONT_SCALE, 100)

    /** 界面密度（标准 / 紧凑），独立于正文字号；默认紧凑。 */
    val uiDensity = themePreferences.getEnum(PreferencesKeys.UI_DENSITY, UiDensity.COMPACT)
    val autoLinkEnabled = themePreferences.getBoolean(PreferencesKeys.AUTO_LINK, true)

    /** 是否开启悬浮球快速记录。 */
    val floatingBallEnabled = themePreferences.getBoolean(PreferencesKeys.FLOATING_BALL, false)

    /** 是否在首页把评论作为独立卡片单独展示（默认开启，与历史行为一致）。 */
    val showCommentCard = themePreferences.getBoolean(PreferencesKeys.SHOW_COMMENT_CARD, true)

    // ---- 系统深色模式实时状态 ----
    // 部分国产 ROM 上 AppCompatDelegate / isSystemInDarkTheme() 无法感知运行时的 uiMode 变化，
    // 因此由 Application 注册 ComponentCallbacks 主动监听并写入此 Flow，Compose 收集后重组主题。
    private val _systemDark = MutableStateFlow(false)
    val systemDark: StateFlow<Boolean> = _systemDark

    fun isSystemDarkNow(context: Context): Boolean {
        val uiMode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return uiMode == Configuration.UI_MODE_NIGHT_YES
    }

    fun updateSystemDark(isDark: Boolean) {
        if (_systemDark.value != isDark) _systemDark.value = isDark
    }

    private suspend fun <T> updatePreference(key: Preferences.Key<T>, value: T) {
        themePreferences.edit { preferences ->
            preferences[key] = value
        }
    }

    fun applyAppCompatThemeMode(themeMode: ThemeMode) {
        val appCompatMode = when (themeMode) {
            ThemeMode.DARK -> AppCompatDelegate.MODE_NIGHT_YES
            ThemeMode.LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
            ThemeMode.SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        }
        AppCompatDelegate.setDefaultNightMode(appCompatMode)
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

    suspend fun changeUiDensity(density: UiDensity) {
        updatePreference(PreferencesKeys.UI_DENSITY, density.name)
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
}


inline fun <reified T : Enum<T>> DataStore<Preferences>.getEnum(key: Preferences.Key<String>, defaultValue: T): Flow<T> {
    return this.data.map { preferences ->
        preferences[key]?.let {
            try {
                enumValueOf<T>(it)
            } catch (e: IllegalArgumentException) {
                defaultValue
            }
        } ?: defaultValue
    }
}


fun DataStore<Preferences>.getBoolean(key: Preferences.Key<Boolean>, defaultValue: Boolean): Flow<Boolean> {
    return this.data.map { preferences ->
        preferences[key] ?: defaultValue
    }
}

fun DataStore<Preferences>.getInt(key: Preferences.Key<Int>, defaultValue: Int): Flow<Int> {
    return this.data.map { preferences ->
        preferences[key] ?: defaultValue
    }
}

fun DataStore<Preferences>.getString(key: Preferences.Key<String>, defaultValue: String?): Flow<String?> {
    return this.data.map { preferences ->
        preferences[key] ?: defaultValue
    }
}

