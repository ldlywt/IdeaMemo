package com.ldlywt.note.utils

import android.content.Context
import android.util.Log
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ldlywt.note.App
import com.ldlywt.note.ai.AiChannel
import com.ldlywt.note.ui.page.SortTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * DataStore 文件损坏兜底：没有 corruptionHandler 时，文件一旦损坏
 * （断电写一半、存储异常等）每次读都会抛 CorruptionException，
 * 启动即崩、清数据前无限崩溃循环。损坏时以空偏好重建，代价是该 store
 * 的设置回默认，但 App 能正常打开、用户可重新配置。
 */
private fun preferencesCorruptionHandler(storeName: String) =
    ReplaceFileCorruptionHandler<Preferences> { exception ->
        Log.e("SharedPreferencesUtils", "DataStore $storeName corrupted, resetting to empty", exception)
        emptyPreferences()
    }

private const val SHARED_PREFERENCES_STORE_NAME = "SHARED_PREFERENCES"
private val Context.sharedDataStore by preferencesDataStore(
    name = SHARED_PREFERENCES_STORE_NAME,
    corruptionHandler = preferencesCorruptionHandler(SHARED_PREFERENCES_STORE_NAME),
)

/**
 * AI 通道的 Key（智谱 / DeepSeek）单独存放，便于通过 backup_rules 排除，
 * 不参与任何备份。文件名沿用旧名 deepseek_secure_prefs，避免老用户已存 Key 丢失。
 */
private const val DEEPSEEK_STORE_NAME = "deepseek_secure_prefs"
private val Context.deepSeekDataStore by preferencesDataStore(
    name = DEEPSEEK_STORE_NAME,
    corruptionHandler = preferencesCorruptionHandler(DEEPSEEK_STORE_NAME),
)

/**
 * WebDAV / S3 同步凭据（DAV 密码、S3 AccessKey / SecretKey）单独存放，
 * 与 AI Key 同一做法：通过 backup_rules / data_extraction_rules 排除，
 * 不随系统云备份 / 设备迁移带出。此前它们在 SHARED_PREFERENCES 里，
 * 会被 Auto Backup 一并备份。旧位置的值在首次启动时迁移过来并删除
 * （见 [SharedPreferencesUtils] 的 migrateSyncCredentials），迁移完成前
 * 读取自动回退旧位置，老用户已存凭据不丢。
 */
private const val SYNC_CREDENTIALS_STORE_NAME = "sync_secure_prefs"
private val Context.syncCredentialsDataStore by preferencesDataStore(
    name = SYNC_CREDENTIALS_STORE_NAME,
    corruptionHandler = preferencesCorruptionHandler(SYNC_CREDENTIALS_STORE_NAME),
)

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
        // 聊天双流程手动选择：true=AI 模式，false=本地模式；缺失=未选过，按薪火+Key 自动判定
        val CHAT_AI_MODE = booleanPreferencesKey("chat_ai_mode")
        // AI 通道选择（AiChannel.name）；缺失/旧已移除通道 = 按已有 Key 推断、无 Key 默认智谱
        val AI_CHANNEL = stringPreferencesKey("ai_channel")
        // S3 对象存储
        val S3_ENDPOINT = stringPreferencesKey("s3_endpoint")
        val S3_REGION = stringPreferencesKey("s3_region")
        val S3_BUCKET = stringPreferencesKey("s3_bucket")
        val S3_PREFIX = stringPreferencesKey("s3_prefix")
        val S3_ACCESS_KEY = stringPreferencesKey("s3_access_key")
        val S3_SECRET_KEY = stringPreferencesKey("s3_secret_key")
        val S3_PATH_STYLE = booleanPreferencesKey("s3_path_style")
        val S3_CONFIGURED = booleanPreferencesKey("s3_configured")
        val S3_AUTO_BACKUP = booleanPreferencesKey("s3_auto_backup")
        val S3_DAILY_LIMIT = intPreferencesKey("s3_daily_limit")
        val S3_BACKUP_ATTACHMENTS = booleanPreferencesKey("s3_backup_attachments")
        val S3_AUTO_DATE = stringPreferencesKey("s3_auto_date")
        val S3_AUTO_COUNT = intPreferencesKey("s3_auto_count")
        val LAST_BACKUP_TIME = longPreferencesKey("last_backup_time")
        val LAST_BACKUP_SERVICE = stringPreferencesKey("last_backup_service")
        // 双端同步引擎（SyncEngine）：通道选择、自动拉取/推送、仅 Wi-Fi、设备名、
        // 断开标记、上次同步的远端/本地版本基线与同步历史。key 名与桌面端
        // （shared SharedPreferencesUtils）保持一致，两端语义相同；
        // 全部为新增 key，老用户无此数据时走默认值，不影响既有 WebDAV/S3 配置。
        val SYNC_PROVIDER = stringPreferencesKey("sync_provider")
        val SYNC_AUTO_PULL = booleanPreferencesKey("sync_auto_pull")
        val SYNC_AUTO_PUSH = booleanPreferencesKey("sync_auto_push")
        val SYNC_WIFI_ONLY = booleanPreferencesKey("sync_wifi_only")
        val SYNC_DEVICE_NAME = stringPreferencesKey("sync_device_name")
        val SYNC_DISCONNECTED = booleanPreferencesKey("sync_disconnected")
        val SYNC_LAST_SYNC_AT = longPreferencesKey("sync_last_sync_at")
        val SYNC_LAST_REMOTE_VERSION = longPreferencesKey("sync_last_remote_version")
        val SYNC_LAST_LOCAL_VERSION = longPreferencesKey("sync_last_local_version")
        val SYNC_HISTORY = stringPreferencesKey("sync_history")
    }

    private object DeepSeekKeys {
        val DEEPSEEK_API_KEY = stringPreferencesKey("deepseek_api_key")
        val ZHIPU_API_KEY = stringPreferencesKey("zhipu_api_key")
    }

    /**
     * 同步凭据在 sync_secure_prefs 中的 key，key 名与旧位置
     * （SHARED_PREFERENCES 里的同名 key）一致，迁移即同名搬运。
     * PreferencesKeys 里的 DAV_PASSWORD / S3_ACCESS_KEY / S3_SECRET_KEY
     * 自此只作旧位置的迁移来源与读取回退，不再写入。
     */
    private object SyncCredentialKeys {
        val DAV_PASSWORD = stringPreferencesKey("dav_password")
        val S3_ACCESS_KEY = stringPreferencesKey("s3_access_key")
        val S3_SECRET_KEY = stringPreferencesKey("s3_secret_key")
    }

    private val sharedPreferences = App.instance.sharedDataStore
    private val deepSeekPreferences = App.instance.deepSeekDataStore
    private val syncCredentials = App.instance.syncCredentialsDataStore

    /** 凭据迁移与凭据写入/清除互斥，避免迁移把刚清除/刚更新的凭据写回旧值。 */
    private val credentialMutex = Mutex()

    init {
        // 首次触达本对象时在 IO 线程把旧位置的同步凭据搬到排除备份的
        // sync_secure_prefs 并删旧值；失败只记日志，下次启动再试，
        // 期间读取走 credentialFlow 的旧位置回退，不影响使用。
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching { migrateSyncCredentials() }
                .onFailure { Log.e("SharedPreferencesUtils", "Sync credential migration failed", it) }
        }
    }

    private suspend fun migrateSyncCredentials() {
        val pairs = listOf(
            PreferencesKeys.DAV_PASSWORD to SyncCredentialKeys.DAV_PASSWORD,
            PreferencesKeys.S3_ACCESS_KEY to SyncCredentialKeys.S3_ACCESS_KEY,
            PreferencesKeys.S3_SECRET_KEY to SyncCredentialKeys.S3_SECRET_KEY,
        )
        credentialMutex.withLock {
            val legacy = sharedPreferences.data.first()
            if (pairs.none { (legacyKey, _) -> legacy[legacyKey] != null }) return
            syncCredentials.edit { preferences ->
                pairs.forEach { (legacyKey, newKey) ->
                    // 新位置已有值说明用户已重新配置，以新值为准，不覆盖
                    if (preferences[newKey] == null) {
                        legacy[legacyKey]?.let { preferences[newKey] = it }
                    }
                }
            }
            sharedPreferences.edit { preferences ->
                pairs.forEach { (legacyKey, _) -> preferences.remove(legacyKey) }
            }
        }
    }

    /**
     * 读同步凭据：新位置（sync_secure_prefs）优先，迁移完成前回退旧位置
     * （SHARED_PREFERENCES）。写入/清除都会同时清旧位置，回退不会复活旧值。
     */
    private fun credentialFlow(
        newKey: Preferences.Key<String>,
        legacyKey: Preferences.Key<String>,
    ): Flow<String?> = combine(syncCredentials.data, sharedPreferences.data) { current, legacy ->
        current[newKey] ?: legacy[legacyKey]
    }


    val sortTime: Flow<SortTime> = sharedPreferences.getEnum(PreferencesKeys.SORT_TIME, SortTime.UPDATE_TIME_DESC)
    val useSafe: Flow<Boolean> = sharedPreferences.getBoolean(PreferencesKeys.USE_SAFE, false)

    /** IdeaMemo Plus 是否已激活；未激活时全局隐藏 AI 功能入口。 */
    val proActivated: Flow<Boolean> = sharedPreferences.getBoolean(PreferencesKeys.PLUS_ACTIVATED, false)

    suspend fun updatePlusActivated(activated: Boolean) {
        updatePreference(PreferencesKeys.PLUS_ACTIVATED, activated)
    }

    /** 聊天双流程手动选择（首页胶囊弹层切换）：null=未选过。 */
    val chatAiModeSelected: Flow<Boolean?> =
        sharedPreferences.data.map { it[PreferencesKeys.CHAT_AI_MODE] }

    suspend fun updateChatAiMode(aiMode: Boolean) {
        updatePreference(PreferencesKeys.CHAT_AI_MODE, aiMode)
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
    /** WebDAV 密码：存 sync_secure_prefs（已排除系统备份），迁移前回退旧位置。 */
    val davPassword: Flow<String?> =
        credentialFlow(SyncCredentialKeys.DAV_PASSWORD, PreferencesKeys.DAV_PASSWORD)

    /** 上次成功备份的时间戳（毫秒），0 表示从未备份。 */
    val lastBackupTime: Flow<Long> = sharedPreferences.data.map { it[PreferencesKeys.LAST_BACKUP_TIME] ?: 0L }

    /** 上次成功备份的服务标识：webdav_jianguoyun / webdav / s3。 */
    val lastBackupService: Flow<String> = sharedPreferences
        .getString(PreferencesKeys.LAST_BACKUP_SERVICE, "").map { it.orEmpty() }

    /** 备份成功后记录时间与服务，供数据管理页概览卡展示。 */
    suspend fun recordLastBackup(service: String) {
        sharedPreferences.edit { preferences ->
            preferences[PreferencesKeys.LAST_BACKUP_TIME] = System.currentTimeMillis()
            preferences[PreferencesKeys.LAST_BACKUP_SERVICE] = service
        }
    }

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

    /**
     * 智谱 GLM 免费 Key：与 DeepSeek Key 同存本机 DataStore（已排除备份），
     * 读取时同样剔除粘贴带来的空白字符。
     */
    val zhipuApiKey: Flow<String?> =
        deepSeekPreferences.getString(DeepSeekKeys.ZHIPU_API_KEY, null)
            .map { it?.filterNot(Char::isWhitespace)?.ifBlank { null } }

    suspend fun updateZhipuApiKey(key: String?) {
        val cleaned = key?.filterNot(Char::isWhitespace)?.ifBlank { null }
        deepSeekPreferences.edit { preferences ->
            if (cleaned != null) {
                preferences[DeepSeekKeys.ZHIPU_API_KEY] = cleaned
            } else {
                preferences.remove(DeepSeekKeys.ZHIPU_API_KEY)
            }
        }
    }

    /** 用户显式选过的 AI 通道；null 表示从未选过（走 [aiChannel] 的推断/兜底）。 */
    val aiChannelSelected: Flow<AiChannel?> =
        sharedPreferences.getString(PreferencesKeys.AI_CHANNEL, null)
            .map { AiChannel.fromName(it) }

    /**
     * 当前生效的 AI 通道：显式选择优先且严格按所选发送，不偷偷换服务商；
     * 从未选过（或旧版本保存的是已移除通道）时有智谱 Key 用智谱、
     * 有 DeepSeek Key 用 DeepSeek，都没有则默认智谱等待填免费 Key。
     */
    val aiChannel: Flow<AiChannel> =
        combine(aiChannelSelected, zhipuApiKey, deepSeekApiKey) { selected, zhipu, deepSeek ->
            selected ?: when {
                !zhipu.isNullOrBlank() -> AiChannel.ZHIPU
                !deepSeek.isNullOrBlank() -> AiChannel.DEEPSEEK
                else -> AiChannel.ZHIPU
            }
        }

    suspend fun updateAiChannel(channel: AiChannel) {
        updatePreference(PreferencesKeys.AI_CHANNEL, channel.name)
    }

    /**
     * 当前通道是否可直接发送：智谱 / DeepSeek 均需已填对应 Key。
     * 薪火门控不在这里判断，调用方另查 [proActivated]。
     */
    val aiChannelReady: Flow<Boolean> =
        combine(aiChannel, zhipuApiKey, deepSeekApiKey) { channel, zhipu, deepSeek ->
            when (channel) {
                AiChannel.ZHIPU -> !zhipu.isNullOrBlank()
                AiChannel.DEEPSEEK -> !deepSeek.isNullOrBlank()
            }
        }

    suspend fun aiChannelNow(): AiChannel = aiChannel.first()

    suspend fun aiChannelReadyNow(): Boolean = aiChannelReady.first()

    /**
     * 智谱 / DeepSeek 是否任一已填 Key（读真实持久化值，避免首帧误判）。
     * AI 入口门控用：两者都没填才跳配置页，任一已填放行。
     */
    suspend fun hasAnyAiKeyNow(): Boolean =
        !zhipuApiKey.first().isNullOrBlank() || !deepSeekApiKey.first().isNullOrBlank()

    suspend fun clearDavConfig() {
        credentialMutex.withLock {
            sharedPreferences.edit { preferences ->
                preferences[PreferencesKeys.DAV_LOGIN_SUCCESS] = false
                preferences.remove(PreferencesKeys.DAV_SERVER_URL)
                preferences.remove(PreferencesKeys.DAV_USER_NAME)
                // 旧位置残留一并清掉，避免 credentialFlow 回退复活
                preferences.remove(PreferencesKeys.DAV_PASSWORD)
            }
            syncCredentials.edit { preferences ->
                preferences.remove(SyncCredentialKeys.DAV_PASSWORD)
            }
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
        credentialMutex.withLock {
            syncCredentials.edit { preferences ->
                if (password != null) {
                    preferences[SyncCredentialKeys.DAV_PASSWORD] = password
                } else {
                    preferences.remove(SyncCredentialKeys.DAV_PASSWORD)
                }
            }
            // 清旧位置残留，避免 credentialFlow 回退到旧密码
            sharedPreferences.edit { preferences ->
                preferences.remove(PreferencesKeys.DAV_PASSWORD)
            }
        }
    }

    // ---- S3 对象存储 ----
    val s3Endpoint: Flow<String> = sharedPreferences.getString(PreferencesKeys.S3_ENDPOINT, "").map { it.orEmpty() }
    val s3Region: Flow<String> = sharedPreferences.getString(PreferencesKeys.S3_REGION, "").map { it.orEmpty() }
    val s3Bucket: Flow<String> = sharedPreferences.getString(PreferencesKeys.S3_BUCKET, "").map { it.orEmpty() }
    val s3Prefix: Flow<String> = sharedPreferences.getString(PreferencesKeys.S3_PREFIX, "").map { it.orEmpty() }
    /** S3 AccessKey / SecretKey：存 sync_secure_prefs（已排除系统备份），迁移前回退旧位置。 */
    val s3AccessKey: Flow<String> =
        credentialFlow(SyncCredentialKeys.S3_ACCESS_KEY, PreferencesKeys.S3_ACCESS_KEY).map { it.orEmpty() }
    val s3SecretKey: Flow<String> =
        credentialFlow(SyncCredentialKeys.S3_SECRET_KEY, PreferencesKeys.S3_SECRET_KEY).map { it.orEmpty() }
    val s3PathStyle: Flow<Boolean> = sharedPreferences.getBoolean(PreferencesKeys.S3_PATH_STYLE, false)

    /** S3 存储参数是否已配置成功（保存并测试通过后为 true）。 */
    val s3Configured: Flow<Boolean> = sharedPreferences.getBoolean(PreferencesKeys.S3_CONFIGURED, false)

    /** 自动备份：应用正常退出时上传一次。 */
    val s3AutoBackup: Flow<Boolean> = sharedPreferences.getBoolean(PreferencesKeys.S3_AUTO_BACKUP, false)

    /** 每日自动备份次数上限，-1 表示无限制。 */
    val s3DailyLimit: Flow<Int> = sharedPreferences.getInt(PreferencesKeys.S3_DAILY_LIMIT, -1)

    /** 备份附件：图片、音视频按文件增量上传，只传新增的。默认开启，避免只备份文字。 */
    val s3BackupAttachments: Flow<Boolean> = sharedPreferences.getBoolean(PreferencesKeys.S3_BACKUP_ATTACHMENTS, true)

    suspend fun updateS3Config(endpoint: String, region: String, bucket: String, prefix: String, accessKey: String, secretKey: String, pathStyle: Boolean) {
        credentialMutex.withLock {
            sharedPreferences.edit { preferences ->
                preferences[PreferencesKeys.S3_ENDPOINT] = endpoint
                preferences[PreferencesKeys.S3_REGION] = region
                preferences[PreferencesKeys.S3_BUCKET] = bucket
                preferences[PreferencesKeys.S3_PREFIX] = prefix
                preferences[PreferencesKeys.S3_PATH_STYLE] = pathStyle
                preferences[PreferencesKeys.S3_CONFIGURED] = true
                // 凭据不再写这里，旧位置残留一并清掉，避免回退复活
                preferences.remove(PreferencesKeys.S3_ACCESS_KEY)
                preferences.remove(PreferencesKeys.S3_SECRET_KEY)
            }
            // AccessKey / SecretKey 存排除系统备份的 sync_secure_prefs
            syncCredentials.edit { preferences ->
                preferences[SyncCredentialKeys.S3_ACCESS_KEY] = accessKey
                preferences[SyncCredentialKeys.S3_SECRET_KEY] = secretKey
            }
        }
    }

    suspend fun clearS3Config() {
        sharedPreferences.edit { preferences ->
            preferences[PreferencesKeys.S3_CONFIGURED] = false
        }
    }

    suspend fun updateS3AutoBackup(enabled: Boolean) {
        updatePreference(PreferencesKeys.S3_AUTO_BACKUP, enabled)
    }

    suspend fun updateS3DailyLimit(limit: Int) {
        updatePreference(PreferencesKeys.S3_DAILY_LIMIT, limit)
    }

    suspend fun updateS3BackupAttachments(enabled: Boolean) {
        updatePreference(PreferencesKeys.S3_BACKUP_ATTACHMENTS, enabled)
    }

    /** 记录当天自动备份次数：key 为 yyyy-MM-dd，value 为已备份次数。 */
    suspend fun recordS3AutoBackup() {
        val today = java.time.LocalDate.now().toString()
        sharedPreferences.edit { preferences ->
            val current = preferences[PreferencesKeys.S3_AUTO_DATE]
            val count = if (current == today) (preferences[PreferencesKeys.S3_AUTO_COUNT] ?: 0) else 0
            preferences[PreferencesKeys.S3_AUTO_DATE] = today
            preferences[PreferencesKeys.S3_AUTO_COUNT] = count + 1
            preferences[PreferencesKeys.LAST_BACKUP_TIME] = System.currentTimeMillis()
            preferences[PreferencesKeys.LAST_BACKUP_SERVICE] = "s3"
        }
    }

    /** 当天已自动备份的次数（跨天自动归零）。 */
    suspend fun s3AutoBackupCountToday(): Int {
        val today = java.time.LocalDate.now().toString()
        var count = 0
        sharedPreferences.edit { preferences ->
            count = if (preferences[PreferencesKeys.S3_AUTO_DATE] == today) {
                preferences[PreferencesKeys.S3_AUTO_COUNT] ?: 0
            } else {
                preferences[PreferencesKeys.S3_AUTO_DATE] = today
                preferences[PreferencesKeys.S3_AUTO_COUNT] = 0
                0
            }
        }
        return count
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

    // ---- 双端同步引擎 ----

    /** 同步通道：webdav / s3；空字符串表示未选（引擎按已配置通道推断）。 */
    val syncProvider: Flow<String> = sharedPreferences
        .getString(PreferencesKeys.SYNC_PROVIDER, "").map { it.orEmpty() }

    /** 自动拉取：App 启动（解锁后）自动检查并拉取远端新数据。默认开启。 */
    val syncAutoPull: Flow<Boolean> =
        sharedPreferences.getBoolean(PreferencesKeys.SYNC_AUTO_PULL, true)

    /** 自动推送：App 正常退出时把本地修改推送到云端。默认开启。 */
    val syncAutoPush: Flow<Boolean> =
        sharedPreferences.getBoolean(PreferencesKeys.SYNC_AUTO_PUSH, true)

    /** 仅 Wi-Fi 下自动同步（手动同步不受限）。默认关闭。 */
    val syncWifiOnly: Flow<Boolean> =
        sharedPreferences.getBoolean(PreferencesKeys.SYNC_WIFI_ONLY, false)

    /** 本机设备名：同步设置页展示并记入同步历史；空表示用机型名。 */
    val syncDeviceName: Flow<String> = sharedPreferences
        .getString(PreferencesKeys.SYNC_DEVICE_NAME, "").map { it.orEmpty() }

    /**
     * 是否已断开同步：断开后即使 WebDAV/S3 仍有配置也不自动/手动同步，
     * 直到用户在同步设置页重新选择通道。避免「断开」被通道推断绕过。
     */
    val syncDisconnected: Flow<Boolean> =
        sharedPreferences.getBoolean(PreferencesKeys.SYNC_DISCONNECTED, false)

    /** 上次同步成功的时间戳（毫秒），0 表示从未同步。 */
    val syncLastSyncAt: Flow<Long> =
        sharedPreferences.data.map { it[PreferencesKeys.SYNC_LAST_SYNC_AT] ?: 0L }

    /**
     * 上次同步完成时的远端版本时间戳（S3 索引 updatedAt / WebDAV 最新备份文件
     * 修改时间）。远端版本大于它 = 电脑端在上次同步后有新数据。
     */
    val syncLastRemoteVersion: Flow<Long> =
        sharedPreferences.data.map { it[PreferencesKeys.SYNC_LAST_REMOTE_VERSION] ?: 0L }

    /**
     * 上次同步完成时的本地版本（本地笔记最大 updateTime）。
     * 本地版本大于它 = 本机在上次同步后有新修改；两边同时变大即冲突。
     */
    val syncLastLocalVersion: Flow<Long> =
        sharedPreferences.data.map { it[PreferencesKeys.SYNC_LAST_LOCAL_VERSION] ?: 0L }

    /** 同步历史原始文本：一行一条 `时间|方向|通道|结果|详情`，最新在前，最多 50 条。 */
    val syncHistoryRaw: Flow<String> = sharedPreferences
        .getString(PreferencesKeys.SYNC_HISTORY, "").map { it.orEmpty() }

    suspend fun updateSyncProvider(provider: String) {
        updatePreference(PreferencesKeys.SYNC_PROVIDER, provider)
    }

    suspend fun updateSyncAutoPull(enabled: Boolean) {
        updatePreference(PreferencesKeys.SYNC_AUTO_PULL, enabled)
    }

    suspend fun updateSyncAutoPush(enabled: Boolean) {
        updatePreference(PreferencesKeys.SYNC_AUTO_PUSH, enabled)
    }

    suspend fun updateSyncWifiOnly(enabled: Boolean) {
        updatePreference(PreferencesKeys.SYNC_WIFI_ONLY, enabled)
    }

    suspend fun updateSyncDeviceName(name: String) {
        updatePreference(PreferencesKeys.SYNC_DEVICE_NAME, name.trim().ifBlank { null })
    }

    suspend fun updateSyncDisconnected(disconnected: Boolean) {
        updatePreference(PreferencesKeys.SYNC_DISCONNECTED, disconnected)
    }

    /** 同步成功后推进版本基线：远端/本地版本与同步时间一次写入，避免半更新。 */
    suspend fun recordSyncBaseline(remoteVersion: Long, localVersion: Long) {
        sharedPreferences.edit { preferences ->
            preferences[PreferencesKeys.SYNC_LAST_SYNC_AT] = System.currentTimeMillis()
            preferences[PreferencesKeys.SYNC_LAST_REMOTE_VERSION] = remoteVersion
            preferences[PreferencesKeys.SYNC_LAST_LOCAL_VERSION] = localVersion
        }
    }

    /** 切换同步通道或断开时重置版本基线：新通道按首次同步逻辑重新判定拉取/冲突。 */
    suspend fun resetSyncBaseline() {
        sharedPreferences.edit { preferences ->
            preferences[PreferencesKeys.SYNC_LAST_SYNC_AT] = 0L
            preferences[PreferencesKeys.SYNC_LAST_REMOTE_VERSION] = 0L
            preferences[PreferencesKeys.SYNC_LAST_LOCAL_VERSION] = 0L
        }
    }

    /** 追加一条同步历史（最新在前，截断到 50 条）。详情中的分隔符由调用方清洗。 */
    suspend fun appendSyncHistory(entry: String) {
        sharedPreferences.edit { preferences ->
            val existing = preferences[PreferencesKeys.SYNC_HISTORY]
                ?.lines()?.filter { it.isNotBlank() }.orEmpty()
            preferences[PreferencesKeys.SYNC_HISTORY] =
                (listOf(entry) + existing).take(50).joinToString("\n")
        }
    }

    suspend fun updateSearchHistory(history: List<String>) {
        val saved = history
            .filter { it.isNotBlank() }
            .take(SEARCH_HISTORY_MAX)
            .joinToString(SEARCH_HISTORY_DELIMITER)
        updatePreference(PreferencesKeys.SEARCH_HISTORY, saved.ifBlank { null })
    }



}