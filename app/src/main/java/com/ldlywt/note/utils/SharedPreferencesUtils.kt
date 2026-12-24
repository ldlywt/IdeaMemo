package com.ldlywt.note.utils

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ldlywt.note.App
import com.ldlywt.note.ui.page.SortTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private const val SHARED_PREFERENCES_STORE_NAME = "SHARED_PREFERENCES"
private val Context.sharedDataStore by preferencesDataStore(name = SHARED_PREFERENCES_STORE_NAME)

/** DeepSeek Key 单独存放，便于通过 backup_rules 排除，不参与任何备份。 */
private const val DEEPSEEK_STORE_NAME = "deepseek_secure_prefs"
private val Context.deepSeekDataStore by preferencesDataStore(name = DEEPSEEK_STORE_NAME)

/** 搜索历史按换行符分隔保存，搜索关键词里几乎不会出现换行。 */
private const val SEARCH_HISTORY_DELIMITER = "\n"

/** 最多保留多少条搜索历史。 */
private const val SEARCH_HISTORY_MAX = 20

object SharedPreferencesUtils {
    private object PreferencesKeys {
        val SORT_TIME = stringPreferencesKey("sort_time")
        val USE_SAFE = booleanPreferencesKey("use_safe")
        val LOCAL_AUTO_BACKUP = booleanPreferencesKey("local_auto_backup")
        val LOCAL_BACKUP_URI = stringPreferencesKey("local_backup_uri")
        val DAV_LOGIN_SUCCESS = booleanPreferencesKey("dav_login_success")
        val DAV_SERVER_URL = stringPreferencesKey("dav_server_url")
        val DAV_USER_NAME = stringPreferencesKey("dav_user_name")
        val DAV_PASSWORD = stringPreferencesKey("dav_password")
        val SEARCH_HISTORY = stringPreferencesKey("search_history")
        val TAG_SORT_MODE = stringPreferencesKey("tag_sort_mode")
        val DEFAULT_TAG = stringPreferencesKey("default_tag")
        val PLUS_ACTIVATED = booleanPreferencesKey("plus_activated")
        val AI_AUTO_TAG = booleanPreferencesKey("ai_auto_tag")
    }

    private object DeepSeekKeys {
        val DEEPSEEK_API_KEY = stringPreferencesKey("deepseek_api_key")
    }

    private val sharedPreferences = App.instance.sharedDataStore
    private val deepSeekPreferences = App.instance.deepSeekDataStore


    val sortTime: Flow<SortTime> = sharedPreferences.getEnum(PreferencesKeys.SORT_TIME, SortTime.UPDATE_TIME_DESC)
    val useSafe: Flow<Boolean> = sharedPreferences.getBoolean(PreferencesKeys.USE_SAFE, false)

    /** IdeaMemo Plus 是否已激活；未激活时全局隐藏 AI 功能入口。 */
    val proActivated: Flow<Boolean> = sharedPreferences.getBoolean(PreferencesKeys.PLUS_ACTIVATED, false)

    /** AI 功能开关：保存笔记时是否按内容自动生成标签。 */
    val aiAutoTag: Flow<Boolean> = sharedPreferences.getBoolean(PreferencesKeys.AI_AUTO_TAG, false)

    suspend fun updateAiAutoTag(enabled: Boolean) {
        updatePreference(PreferencesKeys.AI_AUTO_TAG, enabled)
    }

    suspend fun updatePlusActivated(activated: Boolean) {
        updatePreference(PreferencesKeys.PLUS_ACTIVATED, activated)
    }

    /** 添加标签弹窗中的排序方式，默认按最近使用。 */
    val tagSortMode: Flow<TagSortMode> = sharedPreferences
        .getEnum(PreferencesKeys.TAG_SORT_MODE, TagSortMode.RECENT)

    /** 新建笔记时自动附加的默认标签，例如 inbox；空字符串表示未启用。 */
    val defaultTag: Flow<String> = sharedPreferences
        .getString(PreferencesKeys.DEFAULT_TAG, "")
        .map { it.orEmpty() }


    val localAutoBackup: Flow<Boolean> = sharedPreferences.getBoolean(PreferencesKeys.LOCAL_AUTO_BACKUP, false)

    // content://com.android.externalstorage.documents/tree/primary%3ADocuments
    val localBackupUri: Flow<String?> = sharedPreferences.getString(PreferencesKeys.LOCAL_BACKUP_URI, null)
    val davLoginSuccess: Flow<Boolean>  = sharedPreferences.getBoolean(PreferencesKeys.DAV_LOGIN_SUCCESS, false)
    val davServerUrl: Flow<String?> = sharedPreferences.getString(PreferencesKeys.DAV_SERVER_URL, "https://dav.jianguoyun.com/dav/")
    val davUserName: Flow<String?> = sharedPreferences.getString(PreferencesKeys.DAV_USER_NAME, null)
    val davPassword: Flow<String?> = sharedPreferences.getString(PreferencesKeys.DAV_PASSWORD, null)

    /** Saved search keywords, newest first. */
    val searchHistory: Flow<List<String>> =
        sharedPreferences.getString(PreferencesKeys.SEARCH_HISTORY, null).map { saved ->
            saved?.split(SEARCH_HISTORY_DELIMITER)
                ?.filter { it.isNotBlank() }
                ?.take(SEARCH_HISTORY_MAX)
                ?: emptyList()
        }

    /**
     * DeepSeek API Key：仅保存在本机的 DataStore 中，不参与云端备份。
     * 读取时剔除粘贴带来的空白字符，避免进入 Authorization 头后 OkHttp 抛异常。
     */
    val deepSeekApiKey: Flow<String?> =
        deepSeekPreferences.getString(DeepSeekKeys.DEEPSEEK_API_KEY, null)
            .map { it?.filterNot(Char::isWhitespace)?.ifBlank { null } }

    suspend fun updateDeepSeekApiKey(key: String?) {
        val cleaned = key?.filterNot(Char::isWhitespace)?.ifBlank { null }
        deepSeekPreferences.edit { preferences ->
            if (cleaned != null) {
                preferences[DeepSeekKeys.DEEPSEEK_API_KEY] = cleaned
            } else {
                preferences.remove(DeepSeekKeys.DEEPSEEK_API_KEY)
            }
        }
    }

    suspend fun clearDavConfig() {
        sharedPreferences.edit { preferences ->
            preferences[PreferencesKeys.DAV_LOGIN_SUCCESS] = false
            preferences.remove(PreferencesKeys.DAV_SERVER_URL)
            preferences.remove(PreferencesKeys.DAV_USER_NAME)
            preferences.remove(PreferencesKeys.DAV_PASSWORD)

        }
    }

    private suspend fun <T> updatePreference(key: Preferences.Key<T>, value: T?) {
        sharedPreferences.edit { preferences ->
            if(value!=null) {
                preferences[key] = value
            }else{
                preferences.remove(key)
            }
        }
    }

    suspend fun updateLocalBackUri(uri: String?){
        updatePreference(PreferencesKeys.LOCAL_BACKUP_URI,uri)
    }
    suspend fun updateLocalAutoBackup(use: Boolean) {
        updatePreference(PreferencesKeys.LOCAL_AUTO_BACKUP, use)
    }
    suspend fun updateDavLoginSuccess(success: Boolean) {
        updatePreference(PreferencesKeys.DAV_LOGIN_SUCCESS, success)
    }

    suspend fun updateDavServerUrl(uri: String) {
        updatePreference(PreferencesKeys.DAV_SERVER_URL, uri)
    }

    suspend fun updateDavUserName(name:String? ) {
        updatePreference(PreferencesKeys.DAV_USER_NAME, name)
    }
    suspend fun updateDavPassword(password:String? ) {
        updatePreference(PreferencesKeys.DAV_PASSWORD, password)
    }

    suspend fun updateSortTime(sortTime: SortTime) {
        updatePreference(PreferencesKeys.SORT_TIME, sortTime.name)
    }
    suspend fun updateUseSafe(use: Boolean) {
        updatePreference(PreferencesKeys.USE_SAFE, use)
    }

    suspend fun updateTagSortMode(mode: TagSortMode) {
        updatePreference(PreferencesKeys.TAG_SORT_MODE, mode.name)
    }

    /** 保存默认标签；传入 null 或空字符串会清除该偏好。 */
    suspend fun updateDefaultTag(tag: String?) {
        val normalized = tag?.trim()?.removePrefix("#")?.trim().orEmpty()
        updatePreference(PreferencesKeys.DEFAULT_TAG, normalized.ifBlank { null })
    }

    suspend fun updateSearchHistory(history: List<String>) {
        val saved = history
            .filter { it.isNotBlank() }
            .take(SEARCH_HISTORY_MAX)
            .joinToString(SEARCH_HISTORY_DELIMITER)
        updatePreference(PreferencesKeys.SEARCH_HISTORY, saved.ifBlank { null })
    }



}