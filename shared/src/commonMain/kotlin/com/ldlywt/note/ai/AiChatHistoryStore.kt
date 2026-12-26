package com.ldlywt.note.ai

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.ldlywt.note.platform.createPreferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** 存储名与 key 不变：Android 仍打开原 AI_CHAT_HISTORY_DATASTORE 文件。 */
private const val AI_CHAT_HISTORY_DATASTORE = "AI_CHAT_HISTORY_DATASTORE"

/** 对话历史本地持久化：使用独立 DataStore 保存会话 JSON，退出 App 后依然可查看。 */
object AiChatHistoryStore {

    private object Keys {
        val SESSIONS = stringPreferencesKey("chat_sessions_json")
    }

    private val json = Json { ignoreUnknownKeys = true }
    private val dataStore: DataStore<Preferences> = createPreferencesDataStore(AI_CHAT_HISTORY_DATASTORE)

    val sessions: Flow<List<ChatSession>> = dataStore.data.map { prefs ->
        val raw = prefs[Keys.SESSIONS] ?: return@map emptyList()
        runCatching { json.decodeFromString<List<ChatSession>>(raw) }
            .getOrDefault(emptyList())
            .sortedByDescending { it.updatedAt }
    }

    suspend fun save(sessions: List<ChatSession>) {
        val sorted = sessions.sortedByDescending { it.updatedAt }
        dataStore.edit { it[Keys.SESSIONS] = json.encodeToString(sorted) }
    }
}
