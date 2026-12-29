package com.ldlywt.note.utils

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import androidx.appcompat.app.AppCompatDelegate
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ldlywt.note.App
import com.ldlywt.note.ui.theme.AppColorMode
import com.ldlywt.note.ui.theme.AppTheme
import com.ldlywt.note.ui.theme.AppThemeTokens
import com.ldlywt.note.ui.theme.migrateLegacyTheme
import com.ldlywt.note.ui.theme.parseAppTheme
import com.ldlywt.note.ui.theme.themeTokensFor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

private const val THEME_PREFERENCES = "THEME_PREFERENCES"
private val Context.themePreferences by preferencesDataStore(name = THEME_PREFERENCES)


object SettingsPreferences {
    private object PreferencesKeys {
        /** 主题色五选一（新键）。旧三键只读作迁移来源，不再写入、也不删除。 */
        val APP_THEME = stringPreferencesKey("app_theme")
        val COLOR_MODE = stringPreferencesKey("color_mode")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val STYLE_THEME = stringPreferencesKey("style_theme")
        val FIRST_LAUNCH = booleanPreferencesKey("first_launch")
        val FONT_SCALE = intPreferencesKey("font_scale")
        val AUTO_LINK = booleanPreferencesKey("auto_link")
        val FLOATING_BALL = booleanPreferencesKey("floating_ball")
        val SHOW_COMMENT_CARD = booleanPreferencesKey("show_comment_card")
        val SHOW_CHAT_TAB = booleanPreferencesKey("show_chat_tab")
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
     * 当前主题与配色模式：存过新键就用新键；没存过按旧三键迁移映射
     * （见 migrateLegacyTheme），全都没存过默认暖橙 + 跟随系统。
     * 迁移结果不回写，用户在设置里选过一次才落新键，回退旧版本旧设置还在。
     */
    private val legacyMigration: Flow<Pair<AppTheme, AppColorMode>> =
        themePreferences.data.map { preferences ->
            migrateLegacyTheme(
                styleTheme = preferences[PreferencesKeys.STYLE_THEME],
                accentColor = preferences[PreferencesKeys.ACCENT_COLOR],
                themeMode = preferences[PreferencesKeys.THEME_MODE],
            )
        }

    // 点击主题色/深浅先写内存立即生效，DataStore 在后台落盘；
    // 只等 DataStore 回读会有可感延迟，且与 LazyColumn 旧 item 叠加像没生效。
    private val _appThemeOverride = MutableStateFlow<AppTheme?>(null)
    private val _colorModeOverride = MutableStateFlow<AppColorMode?>(null)

    val appTheme: Flow<AppTheme> = combine(
        themePreferences.data, legacyMigration, _appThemeOverride,
    ) { preferences, migrated, override ->
        override ?: parseAppTheme(preferences[PreferencesKeys.APP_THEME]) ?: migrated.first
    }

    val colorMode: Flow<AppColorMode> = combine(
        themePreferences.data, legacyMigration, _colorModeOverride,
    ) { preferences, migrated, override ->
        override ?: preferences[PreferencesKeys.COLOR_MODE]
            ?.let { runCatching { enumValueOf<AppColorMode>(it) }.getOrNull() }
            ?: migrated.second
    }

    /** 主题 + 配色模式 + 系统深浅合成后的生效结果，UI 层只读这个。 */
    data class ResolvedTheme(
        val theme: AppTheme,
        val colorMode: AppColorMode,
        val dark: Boolean,
        val tokens: AppThemeTokens,
    )

    val resolvedTheme: Flow<ResolvedTheme> =
        combine(appTheme, colorMode, _systemDark) { theme, mode, systemDark ->
            val dark = when (mode) {
                AppColorMode.SYSTEM -> systemDark
                AppColorMode.LIGHT -> false
                AppColorMode.DARK -> true
            }
            ResolvedTheme(theme, mode, dark, themeTokensFor(theme, dark))
        }

    val firstLaunch = themePreferences.getBoolean(PreferencesKeys.FIRST_LAUNCH, true)

    /** Text scale in percent, e.g. 100 means the system font scale. */
    val fontScale = themePreferences.getInt(PreferencesKeys.FONT_SCALE, 100)

    val autoLinkEnabled = themePreferences.getBoolean(PreferencesKeys.AUTO_LINK, true)

    /** 是否开启悬浮球快速记录。 */
    val floatingBallEnabled = themePreferences.getBoolean(PreferencesKeys.FLOATING_BALL, false)

    /** 是否在首页把评论作为独立卡片单独展示（默认开启，与历史行为一致）。 */
    val showCommentCard = themePreferences.getBoolean(PreferencesKeys.SHOW_COMMENT_CARD, true)

    /** 是否在首页底栏显示聊天页（默认开启；关闭后底栏只剩列表/AI/同步，首页默认列表）。 */
    val showChatTab = themePreferences.getBoolean(PreferencesKeys.SHOW_CHAT_TAB, true)

    fun isSystemDarkNow(context: Context): Boolean {
        // 读系统 Resources 而非 App 的：App 强制浅/深后自身 configuration 已被
        // AppCompat 改写，再读它会把强制值当成系统值，切回「跟随系统」就卡住。
        val uiMode = runCatching {
            Resources.getSystem().configuration.uiMode
        }.getOrElse { context.resources.configuration.uiMode } and Configuration.UI_MODE_NIGHT_MASK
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

    /**
     * AppCompat 深浅跟随配色模式，由 Application 收集 resolvedTheme 调用。
     * 「跟随系统」必须发 MODE_NIGHT_FOLLOW_SYSTEM：只发 YES/NO 的话，
     * 系统深色时选过浅色再切回跟随，AppCompat 仍停在强制浅色，
     * 要等系统下次切换深浅才恢复。
     */
    fun applyAppCompatMode(mode: AppColorMode) {
        AppCompatDelegate.setDefaultNightMode(
            when (mode) {
                AppColorMode.SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                AppColorMode.LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
                AppColorMode.DARK -> AppCompatDelegate.MODE_NIGHT_YES
            }
        )
    }

    suspend fun changeAppTheme(theme: AppTheme) {
        _appThemeOverride.value = theme
        updatePreference(PreferencesKeys.APP_THEME, theme.name)
    }

    suspend fun changeColorMode(mode: AppColorMode) {
        _colorModeOverride.value = mode
        updatePreference(PreferencesKeys.COLOR_MODE, mode.name)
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

    suspend fun changeShowChatTab(enabled: Boolean) {
        updatePreference(PreferencesKeys.SHOW_CHAT_TAB, enabled)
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

