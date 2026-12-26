package com.ldlywt.note.ai

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ldlywt.note.App
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private const val AI_CHAT_HISTORY_DATASTORE = "AI_CHAT_HISTORY_DATASTORE"
private val Context.aiChatHistoryDataStore by preferencesDataStore(name = AI_CHAT_HISTORY_DATASTORE)

/** 一段可恢复、可继续的对话会话。 */
@Serializable
data class ChatSession(
    val id: Long,
    val title: String,
    val updatedAt: Long,
    val range: SummaryRange,
    /** 该会话的标签范围（null = 全部标签）；旧版本历史无此字段，默认 null 兼容。 */
    val tag: String? = null,
    val messages: List<ChatMessage> = emptyList(),
)

/** 对话历史本地持久化：使用独立 DataStore 保存会话 JSON，退出 App 后依然可查看。 */
object AiChatHistoryStore {

    private object Keys {
        val SESSIONS = stringPreferencesKey("chat_sessions_json")
    }

    private val json = Json { ignoreUnknownKeys = true }
    private val dataStore: DataStore<Preferences> = App.instance.aiChatHistoryDataStore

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
