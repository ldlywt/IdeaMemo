package com.ldlywt.note.utils

import android.content.Context
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ldlywt.note.App
import com.ldlywt.note.ui.theme.AppTheme
import com.ldlywt.note.ui.theme.migrateLegacyTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private const val THEME_PREFERENCES = "THEME_PREFERENCES"
private val Context.themePreferences by preferencesDataStore(name = THEME_PREFERENCES)


object SettingsPreferences {
    private object PreferencesKeys {
        /** 五套整包主题（新键）。旧三键只读作迁移来源，不再写入、也不删除。 */
        val APP_THEME = stringPreferencesKey("app_theme")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val STYLE_THEME = stringPreferencesKey("style_theme")
        val FIRST_LAUNCH = booleanPreferencesKey("first_launch")
        val FONT_SCALE = intPreferencesKey("font_scale")
        val AUTO_LINK = booleanPreferencesKey("auto_link")
        val FLOATING_BALL = booleanPreferencesKey("floating_ball")
        val SHOW_COMMENT_CARD = booleanPreferencesKey("show_comment_card")
    }

    /** Available text scale percentages applied to the whole app. */
    val fontScaleOptions = listOf(85, 100, 115, 130)


    private val themePreferences = App.instance.themePreferences

    // ---- 系统深色模式实时状态 ----
    // 部分国产 ROM 上 AppCompatDelegate / isSystemInDarkTheme() 无法感知运行时的 uiMode 变化，
    // 因此由 Application 注册 ComponentCallbacks 主动监听并写入此 Flow，Compose 收集后重组主题。
    private val _systemDark = MutableStateFlow(false)
    val systemDark: StateFlow<Boolean> = _systemDark


    /**
     * 当前主题：存过新键就用新键；没存过按旧三键迁移映射（见 migrateLegacyTheme），
     * 全都没存过默认 A 暖橙。迁移结果不回写，用户在设置里选过一次才落新键，
     * 这样回退旧版本时旧设置还在。
     */
    // combine 系统深色：旧「跟随系统」用户在系统切换深浅时迁移结果随之更新；
    // 一旦在设置里选过新主题（落了新键），系统深浅不再影响。
    val appTheme: Flow<AppTheme> =
        combine(themePreferences.data, _systemDark) { preferences, systemDark ->
            preferences[PreferencesKeys.APP_THEME]
                ?.let { runCatching { enumValueOf<AppTheme>(it) }.getOrNull() }
                ?: migrateLegacyTheme(
                    styleTheme = preferences[PreferencesKeys.STYLE_THEME],
                    accentColor = preferences[PreferencesKeys.ACCENT_COLOR],
                    themeMode = preferences[PreferencesKeys.THEME_MODE],
                    systemDark = systemDark,
                )
        }
    val firstLaunch = themePreferences.getBoolean(PreferencesKeys.FIRST_LAUNCH, true)

    /** Text scale in percent, e.g. 100 means the system font scale. */
    val fontScale = themePreferences.getInt(PreferencesKeys.FONT_SCALE, 100)

    val autoLinkEnabled = themePreferences.getBoolean(PreferencesKeys.AUTO_LINK, true)

    /** 是否开启悬浮球快速记录。 */
    val floatingBallEnabled = themePreferences.getBoolean(PreferencesKeys.FLOATING_BALL, false)

    /** 是否在首页把评论作为独立卡片单独展示（默认开启，与历史行为一致）。 */
    val showCommentCard = themePreferences.getBoolean(PreferencesKeys.SHOW_COMMENT_CARD, true)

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

    /** AppCompat 深浅跟随所选主题（暗色/蓝色科技为深色，其余浅色），不再单独设置。 */
    fun applyAppCompatTheme(theme: AppTheme) {
        val dark = theme == AppTheme.DARK || theme == AppTheme.BLUE_TECH
        AppCompatDelegate.setDefaultNightMode(
            if (dark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
    }

    suspend fun changeAppTheme(theme: AppTheme) {
        updatePreference(PreferencesKeys.APP_THEME, theme.name)
        withContext(Dispatchers.Main) {
            applyAppCompatTheme(theme)
        }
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

