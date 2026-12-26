package com.ldlywt.note.ai

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ldlywt.note.bean.Note
import com.ldlywt.note.db.repo.TagNoteRepo
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.toDate
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject

/** 可选的参考时间范围。days 为自然天数（-1 表示全部），labelRes 用于界面显示。 */
@Serializable
enum class SummaryRange(val days: Long, val labelRes: Int) {
    DAYS_7(7, com.ldlywt.note.R.string.ai_range_7_days),
    MONTH_1(30, com.ldlywt.note.R.string.ai_range_month_1),
    MONTHS_3(90, com.ldlywt.note.R.string.ai_range_months_3),
    HALF_YEAR(180, com.ldlywt.note.R.string.ai_range_half_year),
    YEAR_1(365, com.ldlywt.note.R.string.ai_range_year_1),
    ALL(-1, com.ldlywt.note.R.string.ai_range_all),
}

/** 对话流中的一条消息：用户输入与 AI 回复都会持续保留。 */
@Serializable
data class ChatMessage(
    val id: Long,
    val isUser: Boolean,
    val content: String,
    /** 发送这条消息时参考的时间范围标签 */
    val rangeLabel: String? = null,
    val noteCount: Int = 0,
    val isError: Boolean = false,
)

data class AiSummaryUiState(
    val messages: List<ChatMessage> = emptyList(),
    val isGenerating: Boolean = false,
    val range: SummaryRange = SummaryRange.DAYS_7,
    val userInput: String = "",
    /** 当前所选时间范围内可用于回答的笔记数 */
    val rangeNoteCount: Int = 0,
    /** 各档时间范围的笔记计数，用于范围弹框逐行展示 */
    val rangeCounts: Map<SummaryRange, Int> = emptyMap(),
    /** 本周（最近 7 天）新增笔记数，供仪表盘统计卡与洞察展示 */
    val weeklyNoteCount: Int = 0,
    /** 上一个完整 7 天的笔记数，供趋势洞察对比 */
    val lastWeekNoteCount: Int = 0,
    /** 本地持久化的全部对话会话，按最后更新时间倒序 */
    val sessions: List<ChatSession> = emptyList(),
    /** 当前正在进行的会话；为空表示尚未发送任何消息的新对话 */
    val currentSessionId: Long? = null,
    /** 历史会话是否已从本地存储读完；聊天页据此再执行自动发送/打开指定会话，避免与恢复竞态。 */
    val historyLoaded: Boolean = false,
)

@HiltViewModel
class AiSummaryViewModel @Inject constructor(
    private val repository: DeepSeekSummaryRepository,
    private val tagNoteRepo: TagNoteRepo,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AiSummaryUiState())
    val uiState: StateFlow<AiSummaryUiState> = _uiState.asStateFlow()

    val isConfigured: StateFlow<Boolean> = SharedPreferencesUtils.deepSeekApiKey
        .map { !it.isNullOrBlank() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val messageId = AtomicLong(1L)
    private var restored = false

    init {
        refreshRangeNoteCount()
        viewModelScope.launch {
            AiChatHistoryStore.sessions.collect { stored ->
                val state = _uiState.value
                if (!restored) {
                    restored = true
                    val latest = stored.firstOrNull()
                    if (latest != null) {
                        syncMessageId(latest.messages)
                        _uiState.value = state.copy(
                            historyLoaded = true,
                            sessions = stored,
                            currentSessionId = latest.id,
                            messages = latest.messages,
                            range = latest.range,
                        )
                        refreshRangeNoteCount()
                    } else {
                        _uiState.value = state.copy(sessions = stored, historyLoaded = true)
                    }
                } else {
                    val stillExists = state.currentSessionId != null &&
                        stored.any { it.id == state.currentSessionId }
                    _uiState.value = if (stillExists) {
                        state.copy(sessions = stored)
                    } else if (state.currentSessionId != null) {
                        // 当前会话被删除，切回空对话
                        state.copy(sessions = stored, currentSessionId = null, messages = emptyList())
                    } else {
                        state.copy(sessions = stored)
                    }
                }
            }
        }
    }

    fun setRange(range: SummaryRange) {
        _uiState.value = _uiState.value.copy(range = range)
        refreshRangeNoteCount()
    }

    private fun refreshRangeNoteCount() {
        val requested = _uiState.value.range
        viewModelScope.launch {
            val count = withContext(Dispatchers.IO) { loadNotes(requested).size }
            if (_uiState.value.range == requested) {
                _uiState.value = _uiState.value.copy(rangeNoteCount = count)
            }
        }
        refreshAllRangeCounts()
    }

    /** 一次加载笔记，按各档天数统计计数，并计算本周/上周新增，供仪表盘展示。 */
    private fun refreshAllRangeCounts() {
        viewModelScope.launch {
            val counts = withContext(Dispatchers.IO) {
                val notes = tagNoteRepo.queryAllNoteList()
                    .asSequence()
                    .filter { !it.isDeleted && !it.content.isBlank() }
                    .toList()
                val now = System.currentTimeMillis()
                val day = 24 * 60 * 60 * 1000L
                val weekCutoff = now - 7 * day
                val lastWeekCutoff = now - 14 * day
                val weekly = notes.count { it.createTime >= weekCutoff }
                val lastWeek = notes.count { it.createTime >= lastWeekCutoff && it.createTime < weekCutoff }
                val rangeCounts = SummaryRange.entries.associateWith { range ->
                    if (range.days > 0) {
                        val cutoff = now - range.days * day
                        notes.count { it.createTime >= cutoff }
                    } else {
                        notes.size
                    }
                }
                Triple(rangeCounts, weekly, lastWeek)
            }
            val (rangeCounts, weekly, lastWeek) = counts
            _uiState.value = _uiState.value.copy(
                rangeCounts = rangeCounts,
                weeklyNoteCount = weekly,
                lastWeekNoteCount = lastWeek,
            )
        }
    }

    fun setUserInput(input: String) {
        _uiState.value = _uiState.value.copy(userInput = input)
    }

    /** 开启一段新对话：保留全部历史，直到发出第一条消息才会创建新会话。 */
    fun newChat() {
        if (_uiState.value.isGenerating) return
        _uiState.value = _uiState.value.copy(
            messages = emptyList(),
            currentSessionId = null,
            userInput = "",
        )
    }

    /** 打开历史中的某段对话并继续提问。 */
    fun selectSession(sessionId: Long) {
        if (_uiState.value.isGenerating) return
        val session = _uiState.value.sessions.firstOrNull { it.id == sessionId } ?: return
        syncMessageId(session.messages)
        _uiState.value = _uiState.value.copy(
            messages = session.messages,
            currentSessionId = session.id,
            range = session.range,
            userInput = "",
        )
        refreshRangeNoteCount()
    }

    /** 删除指定历史会话；若删除的是当前会话则回到新对话。 */
    fun deleteSession(sessionId: Long) {
        viewModelScope.launch {
            val remaining = _uiState.value.sessions.filterNot { it.id == sessionId }
            AiChatHistoryStore.save(remaining)
            if (_uiState.value.currentSessionId == sessionId) {
                _uiState.value = _uiState.value.copy(
                    sessions = remaining,
                    currentSessionId = null,
                    messages = emptyList(),
                )
            } else {
                _uiState.value = _uiState.value.copy(sessions = remaining)
            }
        }
    }

    /** 清空全部对话历史并回到新对话。 */
    fun clearAllSessions() {
        viewModelScope.launch {
            AiChatHistoryStore.save(emptyList())
            _uiState.value = _uiState.value.copy(
                sessions = emptyList(),
                currentSessionId = null,
                messages = emptyList(),
            )
        }
    }

    /** 发送一条用户消息：保存历史并仅依据当前所选时间范围的笔记连续对话。 */
    fun send(text: String) {
        val input = text.trim()
        if (input.isBlank() || _uiState.value.isGenerating) return
        val currentRange = _uiState.value.range
        val label = rangeLabel(currentRange)
        val previous = _uiState.value.messages
        val userMessage = ChatMessage(
            id = messageId.getAndIncrement(),
            isUser = true,
            content = input,
            rangeLabel = label,
            noteCount = _uiState.value.rangeNoteCount,
        )
        val updatedMessages = previous + userMessage
        val sessionId = _uiState.value.currentSessionId
        _uiState.value = _uiState.value.copy(
            messages = updatedMessages,
            userInput = "",
            isGenerating = true,
        )
        viewModelScope.launch {
            val savedId = persist(updatedMessages, currentRange, sessionId)
            _uiState.value = _uiState.value.copy(currentSessionId = savedId)
            if (!isConfigured.value) {
                appendAssistant("请先在右上角配置 DeepSeek API Key，之后即可结合所选时间段的笔记持续对话。")
                return@launch
            }
            try {
                val notes = loadNotes(currentRange)
                val answer = if (notes.isEmpty()) {
                    "该时间段内没有可参考的笔记，请点击输入框上方的时间范围切换后再试。"
                } else {
                    val turns = previous.filter { !it.isError }.takeLast(MAX_HISTORY_TURNS)
                        .map { DeepSeekSummaryRepository.ChatTurn(it.isUser, it.content) }
                    repository.chatWithContext(turns, input, buildNotesSource(notes), label)
                }
                appendAssistant(answer, rangeLabel = label, noteCount = notes.size)
            } catch (t: Throwable) {
                appendAssistant(
                    t.message?.takeIf { it.isNotBlank() } ?: "请求失败，请稍后重试",
                    isError = true,
                )
            }
        }
    }

    private fun appendAssistant(content: String, rangeLabel: String? = null, noteCount: Int = 0, isError: Boolean = false) {
        val updated = _uiState.value.messages + ChatMessage(
            id = messageId.getAndIncrement(),
            isUser = false,
            content = content,
            rangeLabel = rangeLabel,
            noteCount = noteCount,
            isError = isError,
        )
        _uiState.value = _uiState.value.copy(isGenerating = false, messages = updated)
        viewModelScope.launch {
            persist(updated, _uiState.value.range, _uiState.value.currentSessionId)
        }
    }

    /** 将当前消息写入会话列表并持久化；返回会话 id。 */
    private suspend fun persist(
        messages: List<ChatMessage>,
        range: SummaryRange,
        sessionId: Long?,
    ): Long = withContext(Dispatchers.IO) {
        val current = _uiState.value.sessions.toMutableList()
        val existingIndex = if (sessionId != null) current.indexOfFirst { it.id == sessionId } else -1
        val id = if (existingIndex >= 0) {
            sessionId!!
        } else {
            maxOf(System.currentTimeMillis(), (current.maxOfOrNull { it.id } ?: 0L) + 1L)
        }
        val title = messages.firstOrNull { it.isUser }?.content?.take(42) ?: "新对话"
        val session = ChatSession(
            id = id,
            title = title,
            updatedAt = System.currentTimeMillis(),
            range = range,
            messages = messages,
        )
        if (existingIndex >= 0) current[existingIndex] = session else current.add(0, session)
        val sorted = current.sortedByDescending { it.updatedAt }
        AiChatHistoryStore.save(sorted)
        withContext(Dispatchers.Main) {
            _uiState.value = _uiState.value.copy(sessions = sorted, currentSessionId = id)
        }
        id
    }

    private fun syncMessageId(messages: List<ChatMessage>) {
        val maxId = messages.maxOfOrNull { it.id } ?: 0L
        messageId.set(maxOf(messageId.get(), maxId + 1L))
    }

    /** 读取所选时间范围内未删除、有正文的笔记，按时间倒序，最多 MAX_NOTES 条。 */
    private suspend fun loadNotes(range: SummaryRange): List<Note> = withContext(Dispatchers.IO) {
        val cutoff = if (range.days > 0) {
            System.currentTimeMillis() - range.days * 24 * 60 * 60 * 1000L
        } else {
            Long.MIN_VALUE // ALL：不按时间裁剪
        }
        tagNoteRepo.queryAllNoteList()
            .asSequence()
            .filter { !it.isDeleted && it.createTime >= cutoff && !it.content.isBlank() }
            .sortedByDescending { it.createTime }
            .take(MAX_NOTES)
            .toList()
    }

    private fun buildNotesSource(notes: List<Note>): String = buildString {
        notes.forEachIndexed { index, note ->
            if (index > 0) append("\n\n")
            append("【").append(note.createTime.toDate()).append("】")
            note.noteTitle?.takeIf { it.isNotBlank() }?.let { append(" ").append(it) }
            append("\n")
            append(note.content.take(MAX_NOTE_CHARS))
        }
    }

    private fun rangeLabel(range: SummaryRange): String = when (range) {
        SummaryRange.DAYS_7 -> "最近 7 天"
        SummaryRange.MONTH_1 -> "最近一个月"
        SummaryRange.MONTHS_3 -> "最近三个月"
        SummaryRange.HALF_YEAR -> "最近半年"
        SummaryRange.YEAR_1 -> "最近一年"
        SummaryRange.ALL -> "全部"
    }

    private companion object {
        const val MAX_NOTES = 120
        const val MAX_NOTE_CHARS = 800
        const val MAX_HISTORY_TURNS = 16
    }
}
