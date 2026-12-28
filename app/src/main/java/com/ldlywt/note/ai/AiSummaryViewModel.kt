package com.ldlywt.note.ai

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ldlywt.note.bean.Note
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.db.repo.TagNoteRepo
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.toDate
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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

/**
 * AI 回答实际参考过的一篇笔记的轻量引用（随消息持久化）。
 * 只记录本次发送真正纳入上下文的笔记，界面据此展示「参考笔记」小卡并可跳转详情；
 * 历史旧消息没有此字段时为空列表，界面不展示，不编造引用。
 */
@Serializable
data class NoteReference(
    val noteId: Long,
    val title: String,
    val createTime: Long,
    val tags: List<String> = emptyList(),
    /** 正文摘录，仅供「＋选上下文」的最近笔记列表展示；引用卡不使用。 */
    val excerpt: String = "",
)

/** 标签范围选项：标签名（带 #）与该标签下未删除、有正文的笔记数。 */
data class TagScopeOption(
    val tag: String,
    val noteCount: Int,
)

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
    /** AI 回答实际参考的笔记（最多 3 篇）；用户消息与历史旧消息为空。 */
    val references: List<NoteReference> = emptyList(),
)

data class AiSummaryUiState(
    val messages: List<ChatMessage> = emptyList(),
    val isGenerating: Boolean = false,
    val range: SummaryRange = SummaryRange.MONTH_1,
    val userInput: String = "",
    /** 当前上下文（时间范围 + 标签范围 + 手选笔记）实际会纳入发送的笔记数 */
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
    /** 标签范围：null 表示全部标签；非空时发送只纳入该标签（含子标签）下的笔记。 */
    val selectedTag: String? = null,
    /** 可选标签范围列表（按笔记数倒序），供范围弹层与「＋选上下文」展示。 */
    val availableTags: List<TagScopeOption> = emptyList(),
    /** 最近笔记（供「＋选上下文」手选纳入下次发送）。 */
    val recentNotes: List<NoteReference> = emptyList(),
    /** 手选纳入下次发送的笔记 id；发送后自动清空。 */
    val pinnedNoteIds: List<Long> = emptyList(),
    /** 已「存为笔记」的 AI 消息 id，用于操作行反馈（避免重复存）。 */
    val savedMessageIds: Set<Long> = emptySet(),
    /**
     * 各档时间范围 × 标签范围的真实篇数（key 为标签名，null 键 = 全部标签），
     * 供范围弹层实时预览；口径与发送一致（父标签含子标签）。
     */
    val scopeCounts: Map<SummaryRange, Map<String?, Int>> = emptyMap(),
    /** 深聊模式：只参考手选的洞察引用笔记，不叠加时间/标签范围。 */
    val pinnedOnly: Boolean = false,
)

@HiltViewModel
class AiSummaryViewModel @Inject constructor(
    private val repository: DeepSeekSummaryRepository,
    private val tagNoteRepo: TagNoteRepo,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AiSummaryUiState())
    val uiState: StateFlow<AiSummaryUiState> = _uiState.asStateFlow()

    /** 当前所选 AI 通道是否可直接发送（体验通道免 Key 恒可发，智谱/DeepSeek 需已填 Key）。 */
    val isConfigured: StateFlow<Boolean> = SharedPreferencesUtils.aiChannelReady
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    /** 当前生效的 AI 通道，供顶栏状态与限速条展示。 */
    val aiChannel: StateFlow<AiChannel> = SharedPreferencesUtils.aiChannel
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AiChannel.POLLINATIONS)

    private val messageId = AtomicLong(1L)
    private var restored = false

    /** 当前生成任务；停止按钮取消它。底层 OkHttp 阻塞调用无法被协程取消打断，
     *  但取消后结果会被丢弃、不再追加到对话，界面立即恢复可输入。 */
    private var generationJob: Job? = null
    private var generationToken = 0L

    /** 串行化会话持久化，避免停止生成时迟到的写入覆盖更新的消息列表。 */
    private val persistMutex = Mutex()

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
                            // 不恢复会话的范围：首屏默认「最近一个月 + 全部标签」，
                            // 避免历史标签叠加到新提问（曾出现 7 天+#标签=0 篇）；
                            // 对话页打开指定会话时由 selectSession 恢复其范围。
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
                    } else if (state.currentSessionId != null && !state.isGenerating) {
                        // 当前会话被删除，切回空对话（生成中不打断，生成结束会重新持久化）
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

    /** 设置标签范围（null = 全部标签）；真实影响下次发送纳入的笔记。 */
    fun setTagScope(tag: String?) {
        _uiState.value = _uiState.value.copy(selectedTag = tag)
        refreshRangeNoteCount()
    }

    /** 原子设置时间+标签范围（范围弹层确认时用）；改范围即退出深聊手选模式。 */
    fun setScope(range: SummaryRange, tag: String?) {
        _uiState.value = _uiState.value.copy(range = range, selectedTag = tag, pinnedOnly = false)
        refreshRangeNoteCount()
    }

    /**
     * 以指定范围开启新对话（快捷提问/深聊/首屏输入进对话页时用）。
     * [pinnedOnly] 为 true 时只参考 [pinnedIds]（洞察深聊），不叠加范围。
     */
    fun startFreshChat(
        range: SummaryRange,
        tag: String?,
        pinnedIds: List<Long> = emptyList(),
        pinnedOnly: Boolean = false,
    ) {
        if (_uiState.value.isGenerating) return
        _uiState.value = _uiState.value.copy(
            messages = emptyList(),
            currentSessionId = null,
            userInput = "",
            range = range,
            selectedTag = tag,
            pinnedNoteIds = pinnedIds,
            pinnedOnly = pinnedOnly,
        )
        refreshRangeNoteCount()
    }

    /** 按指定范围发送（预设问题自带范围，如总结本周=最近7天+全部标签）。 */
    fun sendWithScope(text: String, range: SummaryRange, tag: String?) {
        val input = text.trim()
        if (input.isBlank() || _uiState.value.isGenerating) return
        _uiState.value = _uiState.value.copy(range = range, selectedTag = tag, pinnedOnly = false)
        dispatch(input, previous = _uiState.value.messages)
    }

    /** 手选/取消手选一篇笔记纳入下次发送（不受时间/标签范围限制）。 */
    fun togglePinnedNote(noteId: Long) {
        val current = _uiState.value.pinnedNoteIds
        _uiState.value = _uiState.value.copy(
            pinnedNoteIds = if (noteId in current) current - noteId else current + noteId,
        )
        refreshRangeNoteCount()
    }

    fun clearPinnedNotes() {
        if (_uiState.value.pinnedNoteIds.isEmpty()) return
        val state = _uiState.value
        _uiState.value = if (state.pinnedOnly) {
            // 深聊清掉引用后回到默认范围，避免落入「全部时间」的大上下文
            state.copy(
                pinnedNoteIds = emptyList(),
                pinnedOnly = false,
                range = SummaryRange.MONTH_1,
                selectedTag = null,
            )
        } else {
            state.copy(pinnedNoteIds = emptyList())
        }
        refreshRangeNoteCount()
    }

    /** 进入聊天页/打开弹层前刷新标签与最近笔记等上下文选项。 */
    fun refreshContextOptions() {
        refreshRangeNoteCount()
    }

    private fun refreshRangeNoteCount() {
        val state = _uiState.value
        val requestedRange = state.range
        val requestedTag = state.selectedTag
        val requestedPinned = state.pinnedNoteIds
        val requestedPinnedOnly = state.pinnedOnly
        viewModelScope.launch {
            val count = withContext(Dispatchers.IO) {
                loadContextNotes(requestedRange, requestedTag, requestedPinned, requestedPinnedOnly).size
            }
            val latest = _uiState.value
            if (latest.range == requestedRange &&
                latest.selectedTag == requestedTag &&
                latest.pinnedNoteIds == requestedPinned &&
                latest.pinnedOnly == requestedPinnedOnly
            ) {
                _uiState.value = latest.copy(rangeNoteCount = count)
            }
        }
        refreshAllRangeCounts()
    }

    /** 一次加载笔记，按各档天数统计计数，并计算本周/上周新增、标签范围与最近笔记。 */
    private fun refreshAllRangeCounts() {
        viewModelScope.launch {
            val snapshot = withContext(Dispatchers.IO) {
                val beans = loadBeans()
                val notes = beans.map { it.note }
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
                // 标签范围选项：按标签统计未删除、有正文的笔记数（父标签含子标签笔记）
                val tagCounts = mutableMapOf<String, Int>()
                beans.forEach { bean ->
                    bean.tagList.map { it.tag }.filter { it.isNotBlank() }.distinct()
                        .forEach { raw ->
                            val tag = if (raw.startsWith("#")) raw else "#$raw"
                            tagCounts[tag] = (tagCounts[tag] ?: 0) + 1
                        }
                }
                val availableTags = tagCounts.entries
                    .map { TagScopeOption(it.key, it.value) }
                    .sortedWith(compareByDescending<TagScopeOption> { it.noteCount }.thenBy { it.tag })
                val recentNotes = beans.take(RECENT_NOTES_LIMIT).map { it.toReference() }
                // 范围弹层预览矩阵：每档时间下全部标签与各标签的篇数。
                // 标签按祖先展开计数（#工作/项目 同时计入 #工作），与发送匹配口径一致。
                val scopeCounts = SummaryRange.entries.associateWith { range ->
                    val cutoff = if (range.days > 0) now - range.days * day else Long.MIN_VALUE
                    val inRange = beans.filter { it.note.createTime >= cutoff }
                    val counts = mutableMapOf<String?, Int>(null to inRange.size)
                    inRange.forEach { bean ->
                        val ancestors = mutableSetOf<String>()
                        bean.tagList.map { it.tag }.filter { it.isNotBlank() }.forEach { raw ->
                            val base = raw.removePrefix("#").trim().trim('/')
                            if (base.isNotBlank()) {
                                val parts = base.split("/")
                                for (i in 1..parts.size) {
                                    ancestors += "#" + parts.take(i).joinToString("/")
                                }
                            }
                        }
                        ancestors.forEach { tag -> counts[tag] = (counts[tag] ?: 0) + 1 }
                    }
                    counts.toMap()
                }
                Snapshot(rangeCounts, weekly, lastWeek, availableTags, recentNotes, scopeCounts)
            }
            _uiState.value = _uiState.value.copy(
                rangeCounts = snapshot.rangeCounts,
                weeklyNoteCount = snapshot.weekly,
                lastWeekNoteCount = snapshot.lastWeek,
                availableTags = snapshot.availableTags,
                recentNotes = snapshot.recentNotes,
                scopeCounts = snapshot.scopeCounts,
            )
        }
    }

    private data class Snapshot(
        val rangeCounts: Map<SummaryRange, Int>,
        val weekly: Int,
        val lastWeek: Int,
        val availableTags: List<TagScopeOption>,
        val recentNotes: List<NoteReference>,
        val scopeCounts: Map<SummaryRange, Map<String?, Int>>,
    )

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
            pinnedNoteIds = emptyList(),
            pinnedOnly = false,
            // 新对话默认「最近一个月 + 全部标签」，不继承上一段的标签范围
            range = SummaryRange.MONTH_1,
            selectedTag = null,
        )
        refreshRangeNoteCount()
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
            selectedTag = session.tag,
            userInput = "",
            pinnedNoteIds = emptyList(),
            pinnedOnly = false,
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

    /** 发送一条用户消息：保存历史并仅依据当前上下文（时间/标签范围 + 手选笔记）连续对话。 */
    fun send(text: String) {
        val input = text.trim()
        if (input.isBlank() || _uiState.value.isGenerating) return
        dispatch(input, previous = _uiState.value.messages)
    }

    /**
     * 重新生成上一条 AI 回答：截掉最后一问之后的回答，用同一问题按当前上下文重发，
     * 不重复追加用户消息。没有可重发的提问时不做任何事。
     */
    fun regenerateLast() {
        val state = _uiState.value
        if (state.isGenerating) return
        val lastUserIndex = state.messages.indexOfLast { it.isUser }
        if (lastUserIndex < 0) return
        val question = state.messages[lastUserIndex].content
        dispatch(question, previous = state.messages.take(lastUserIndex))
    }

    /**
     * 停止生成：取消生成任务并立即恢复输入；对话中留一条「已停止」说明，
     * 迟到的网络结果因任务取消被丢弃，不会再追加。
     */
    fun stopGenerating(stoppedText: String) {
        if (!_uiState.value.isGenerating) return
        generationToken++
        generationJob?.cancel()
        generationJob = null
        appendAssistant(stoppedText)
    }

    /**
     * 把一条 AI 回答存为新笔记（带 #AI 标签，走现有 insertOrUpdate 落库与标签关联）。
     * 成功后记入 savedMessageIds 防重复存，并回调界面提示。
     */
    fun saveAnswerAsNote(message: ChatMessage, onResult: (Boolean) -> Unit) {
        if (message.isUser || message.isError || message.content.isBlank()) {
            onResult(false)
            return
        }
        if (message.id in _uiState.value.savedMessageIds) {
            onResult(true)
            return
        }
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    val body = message.content.trim()
                    val content = if (body.contains("#AI")) body else "#AI\n\n$body"
                    tagNoteRepo.insertOrUpdate(Note(content = content))
                }.isSuccess
            }
            if (saved) {
                _uiState.value = _uiState.value.copy(
                    savedMessageIds = _uiState.value.savedMessageIds + message.id,
                )
                refreshRangeNoteCount()
            }
            onResult(saved)
        }
    }

    private fun dispatch(input: String, previous: List<ChatMessage>) {
        val state = _uiState.value
        val currentRange = state.range
        val currentTag = state.selectedTag
        val pinnedIds = state.pinnedNoteIds
        val pinnedOnly = state.pinnedOnly
        val label = if (pinnedOnly) {
            "洞察引用笔记 · 手选 ${pinnedIds.size} 篇"
        } else {
            contextLabel(currentRange, currentTag, pinnedIds.size)
        }
        val userMessage = ChatMessage(
            id = messageId.getAndIncrement(),
            isUser = true,
            content = input,
            rangeLabel = label,
            noteCount = state.rangeNoteCount,
        )
        val updatedMessages = previous + userMessage
        val sessionId = state.currentSessionId
        val token = ++generationToken
        _uiState.value = state.copy(
            messages = updatedMessages,
            userInput = "",
            isGenerating = true,
            // 手选笔记只纳入这一次发送，发出后清空（深聊模式随之结束，
            // 后续追问回到时间/标签范围，用户可在上下文条调整）
            pinnedNoteIds = emptyList(),
            pinnedOnly = false,
            // 深聊首问后范围回到默认一个月，避免追问落入全部时间的上下文
            range = if (pinnedOnly) SummaryRange.MONTH_1 else currentRange,
        )
        generationJob = viewModelScope.launch {
            try {
                val savedId = persist(
                    updatedMessages,
                    if (pinnedOnly) SummaryRange.MONTH_1 else currentRange,
                    currentTag,
                    sessionId,
                )
                if (token == generationToken) {
                    _uiState.value = _uiState.value.copy(currentSessionId = savedId)
                }
                if (!isConfigured.value) {
                    if (token == generationToken) {
                        appendAssistant("请先在 AI 设置里填入智谱免费 Key，或切换到免注册体验通道，之后即可结合所选时间段的笔记持续对话。")
                    }
                    return@launch
                }
                val beans = loadContextNotes(currentRange, currentTag, pinnedIds, pinnedOnly)
                if (token == generationToken) {
                    // 用实际纳入篇数校正用户消息的来源计数（范围刚切换时计数可能未刷新）
                    _uiState.value = _uiState.value.copy(
                        messages = _uiState.value.messages.map { message ->
                            if (message.id == userMessage.id) {
                                message.copy(noteCount = beans.size)
                            } else {
                                message
                            }
                        },
                        rangeNoteCount = if (pinnedOnly) {
                            _uiState.value.rangeNoteCount
                        } else {
                            beans.size
                        },
                    )
                }
                if (beans.isEmpty()) {
                    if (token == generationToken) {
                        appendAssistant("当前上下文内没有可参考的笔记，请点击输入框上方的上下文条切换范围后再试。")
                    }
                    return@launch
                }
                val turns = previous.filter { !it.isError }.takeLast(MAX_HISTORY_TURNS)
                    .map { DeepSeekSummaryRepository.ChatTurn(it.isUser, it.content) }
                val answer = repository.chatWithContext(
                    turns, input, buildNotesSource(beans.map { it.note }), label,
                )
                if (token == generationToken) {
                    appendAssistant(
                        answer,
                        rangeLabel = label,
                        noteCount = beans.size,
                        references = pickReferences(beans, input, pinnedIds),
                    )
                }
            } catch (e: CancellationException) {
                // 停止生成：说明消息已由 stopGenerating 追加，这里只结束任务
                throw e
            } catch (t: Throwable) {
                if (token == generationToken) {
                    appendAssistant(
                        t.message?.takeIf { it.isNotBlank() } ?: "请求失败，请稍后重试",
                        isError = true,
                    )
                }
            } finally {
                if (token == generationToken) {
                    generationJob = null
                }
            }
        }
    }

    private fun appendAssistant(
        content: String,
        rangeLabel: String? = null,
        noteCount: Int = 0,
        isError: Boolean = false,
        references: List<NoteReference> = emptyList(),
    ) {
        val updated = _uiState.value.messages + ChatMessage(
            id = messageId.getAndIncrement(),
            isUser = false,
            content = content,
            rangeLabel = rangeLabel,
            noteCount = noteCount,
            isError = isError,
            references = references,
        )
        _uiState.value = _uiState.value.copy(isGenerating = false, messages = updated)
        viewModelScope.launch {
            persist(updated, _uiState.value.range, _uiState.value.selectedTag, _uiState.value.currentSessionId)
        }
    }

    /** 将当前消息写入会话列表并持久化；返回会话 id。 */
    private suspend fun persist(
        messages: List<ChatMessage>,
        range: SummaryRange,
        tag: String?,
        sessionId: Long?,
    ): Long = persistMutex.withLock { withContext(Dispatchers.IO) {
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
            tag = tag,
            messages = messages,
        )
        if (existingIndex >= 0) current[existingIndex] = session else current.add(0, session)
        val sorted = current.sortedByDescending { it.updatedAt }
        AiChatHistoryStore.save(sorted)
        withContext(Dispatchers.Main) {
            _uiState.value = _uiState.value.copy(sessions = sorted, currentSessionId = id)
        }
        id
    } }

    private fun syncMessageId(messages: List<ChatMessage>) {
        val maxId = messages.maxOfOrNull { it.id } ?: 0L
        messageId.set(maxOf(messageId.get(), maxId + 1L))
    }

    /** 全部未删除、有正文的笔记（含标签），按创建时间倒序。 */
    private fun loadBeans(): List<NoteShowBean> =
        tagNoteRepo.queryAllNoteShowBeanList()
            .asSequence()
            .filter { !it.note.isDeleted && !it.note.content.isBlank() }
            .sortedByDescending { it.note.createTime }
            .toList()

    /**
     * 本次发送实际纳入上下文的笔记：时间范围 ∩ 标签范围（父标签含子标签），
     * 手选笔记不受范围限制、排在最前；去重后最多 MAX_NOTES 条。
     * 上下文条计数与发送共用此口径，保证显示数 = 实际发送数。
     */
    private suspend fun loadContextNotes(
        range: SummaryRange,
        tag: String?,
        pinnedIds: List<Long>,
        pinnedOnly: Boolean = false,
    ): List<NoteShowBean> = withContext(Dispatchers.IO) {
        val cutoff = if (range.days > 0) {
            System.currentTimeMillis() - range.days * 24 * 60 * 60 * 1000L
        } else {
            Long.MIN_VALUE // ALL：不按时间裁剪
        }
        val beans = loadBeans()
        if (pinnedOnly) {
            val byId = beans.associateBy { it.note.noteId }
            return@withContext pinnedIds.mapNotNull { byId[it] }
                .distinctBy { it.note.noteId }.take(MAX_NOTES)
        }
        val scoped = beans.filter { bean ->
            bean.note.createTime >= cutoff &&
                (tag == null || bean.tagList.any { matchesTagScope(it.tag, tag) })
        }
        val pinned = if (pinnedIds.isEmpty()) {
            emptyList()
        } else {
            val byId = beans.associateBy { it.note.noteId }
            pinnedIds.mapNotNull { byId[it] }
        }
        (pinned + scoped).distinctBy { it.note.noteId }.take(MAX_NOTES)
    }

    /** 标签范围匹配：选中 #工作 时，#工作 与 #工作/项目 都算命中。 */
    private fun matchesTagScope(noteTag: String, scopeTag: String): Boolean {
        val tag = noteTag.trim().removePrefix("#")
        val scope = scopeTag.trim().removePrefix("#")
        return tag == scope || tag.startsWith("$scope/")
    }

    /**
     * 从实际纳入上下文的笔记中挑最多 3 篇作为引用展示：
     * 手选笔记优先，其次按与问题关键词的匹配度，匹配不上时取最近的。
     * 全部来自本次发送的真实上下文，不编造。
     */
    private fun pickReferences(
        beans: List<NoteShowBean>,
        question: String,
        pinnedIds: List<Long>,
    ): List<NoteReference> {
        val keywords = extractKeywords(question)
        return beans
            .map { bean ->
                val text = "${bean.note.noteTitle.orEmpty()} ${bean.note.content}"
                var score = keywords.count { text.contains(it, ignoreCase = true) }
                if (bean.note.noteId in pinnedIds) score += PINNED_SCORE_BOOST
                bean to score
            }
            .sortedWith(
                compareByDescending<Pair<NoteShowBean, Int>> { it.second }
                    .thenByDescending { it.first.note.createTime },
            )
            .take(MAX_REFERENCES)
            .map { it.first.toReference() }
    }

    /** 问题关键词：英文/数字词 + 中文二元组，去掉过短与纯标点片段。 */
    private fun extractKeywords(question: String): List<String> {
        val keywords = mutableSetOf<String>()
        Regex("[A-Za-z0-9]{2,}").findAll(question).forEach { keywords += it.value }
        Regex("[\\u4e00-\\u9fa5]{2,}").findAll(question).forEach { match ->
            val run = match.value
            for (i in 0 until run.length - 1) {
                keywords += run.substring(i, i + 2)
            }
        }
        return keywords.toList()
    }

    private fun NoteShowBean.toReference(): NoteReference {
        val body = note.content.replace(Regex("\\s+"), " ").trim()
        val title = note.noteTitle?.takeIf { it.isNotBlank() }
            ?: body.removePrefix("#AI").trim().lineSequence().firstOrNull { it.isNotBlank() }
                ?.trim()?.trimStart('#')?.trim()?.take(40)
            ?: ""
        return NoteReference(
            noteId = note.noteId,
            title = title,
            createTime = note.createTime,
            tags = tagList.map { it.tag }.filter { it.isNotBlank() }
                .map { if (it.startsWith("#")) it else "#$it" }
                .distinct().take(3),
            excerpt = body.take(80),
        )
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

    /** 发送给 AI 与消息来源行共用的上下文说明（时间 + 标签 + 手选）。 */
    private fun contextLabel(range: SummaryRange, tag: String?, pinnedCount: Int): String = buildString {
        append(rangeLabel(range))
        if (tag != null) append(" · ").append(tag)
        if (pinnedCount > 0) append(" · 手选 ").append(pinnedCount).append(" 篇")
    }

    private companion object {
        const val MAX_NOTES = 120
        const val MAX_NOTE_CHARS = 800
        const val MAX_HISTORY_TURNS = 16
        const val MAX_REFERENCES = 3
        const val RECENT_NOTES_LIMIT = 30
        const val PINNED_SCORE_BOOST = 1000
    }
}
