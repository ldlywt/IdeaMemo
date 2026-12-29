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

/**
 * 旧版参考时间范围，仅保留给历史会话 JSON 兼容（ChatSession.range）；
 * 现在范围由提问意图解析（AiScopeIntentParser），默认全部笔记，不再有范围选择 UI。
 */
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
    val userInput: String = "",
    /** 本地持久化的全部对话会话，按最后更新时间倒序 */
    val sessions: List<ChatSession> = emptyList(),
    /** 当前正在进行的会话；为空表示尚未发送任何消息的新对话 */
    val currentSessionId: Long? = null,
    /** 历史会话是否已从本地存储读完；聊天页据此再执行自动发送/打开指定会话，避免与恢复竞态。 */
    val historyLoaded: Boolean = false,
    /** 最近笔记（供「＋选上下文」手选纳入下次发送）。 */
    val recentNotes: List<NoteReference> = emptyList(),
    /** 手选纳入下次发送的笔记 id；发送后自动清空。 */
    val pinnedNoteIds: List<Long> = emptyList(),
    /** 已「存为笔记」的 AI 消息 id，用于操作行反馈（避免重复存）。 */
    val savedMessageIds: Set<Long> = emptySet(),
    /** 深聊模式：只参考手选的洞察引用笔记，不叠加意图解析出的范围。 */
    val pinnedOnly: Boolean = false,
)

@HiltViewModel
class AiSummaryViewModel @Inject constructor(
    private val repository: DeepSeekSummaryRepository,
    private val tagNoteRepo: TagNoteRepo,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AiSummaryUiState())
    val uiState: StateFlow<AiSummaryUiState> = _uiState.asStateFlow()

    /** 当前所选 AI 通道是否可直接发送（智谱/DeepSeek 需已填 Key）。 */
    val isConfigured: StateFlow<Boolean> = SharedPreferencesUtils.aiChannelReady
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    /** 当前生效的 AI 通道，供顶栏状态展示。 */
    val aiChannel: StateFlow<AiChannel> = SharedPreferencesUtils.aiChannel
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AiChannel.ZHIPU)

    private val messageId = AtomicLong(1L)
    private var restored = false

    /** 当前生成任务；停止按钮取消它。底层 OkHttp 阻塞调用无法被协程取消打断，
     *  但取消后结果会被丢弃、不再追加到对话，界面立即恢复可输入。 */
    private var generationJob: Job? = null
    private var generationToken = 0L

    /** 串行化会话持久化，避免停止生成时迟到的写入覆盖更新的消息列表。 */
    private val persistMutex = Mutex()

    init {
        refreshContextOptions()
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
                            // 范围不持久化：每条提问按输入意图现解析，默认全部笔记。
                        )
                        refreshContextOptions()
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

    /**
     * 开启新对话（快捷提问/深聊/首屏输入进对话页时用）。
     * [pinnedOnly] 为 true 时只参考 [pinnedIds]（洞察深聊）；
     * 否则每条提问按输入意图解析时间/标签范围，默认全部笔记。
     */
    fun startFreshChat(
        pinnedIds: List<Long> = emptyList(),
        pinnedOnly: Boolean = false,
    ) {
        if (_uiState.value.isGenerating) return
        _uiState.value = _uiState.value.copy(
            messages = emptyList(),
            currentSessionId = null,
            userInput = "",
            pinnedNoteIds = pinnedIds,
            pinnedOnly = pinnedOnly,
        )
        refreshContextOptions()
    }

    /** 手选/取消手选一篇笔记纳入下次发送（不受时间/标签范围限制）。 */
    fun togglePinnedNote(noteId: Long) {
        val current = _uiState.value.pinnedNoteIds
        _uiState.value = _uiState.value.copy(
            pinnedNoteIds = if (noteId in current) current - noteId else current + noteId,
        )
    }

    fun clearPinnedNotes() {
        if (_uiState.value.pinnedNoteIds.isEmpty()) return
        // 深聊清掉引用后回到默认全部笔记（按提问意图再收窄）
        _uiState.value = _uiState.value.copy(
            pinnedNoteIds = emptyList(),
            pinnedOnly = false,
        )
    }

    /** 刷新「＋选上下文」的最近笔记列表。 */
    fun refreshContextOptions() {
        viewModelScope.launch {
            val recentNotes = withContext(Dispatchers.IO) {
                loadBeans().take(RECENT_NOTES_LIMIT).map { it.toReference() }
            }
            _uiState.value = _uiState.value.copy(recentNotes = recentNotes)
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
            pinnedNoteIds = emptyList(),
            pinnedOnly = false,
        )
        refreshContextOptions()
    }

    /** 打开历史中的某段对话并继续提问。 */
    fun selectSession(sessionId: Long) {
        if (_uiState.value.isGenerating) return
        val session = _uiState.value.sessions.firstOrNull { it.id == sessionId } ?: return
        syncMessageId(session.messages)
        _uiState.value = _uiState.value.copy(
            messages = session.messages,
            currentSessionId = session.id,
            userInput = "",
            pinnedNoteIds = emptyList(),
            pinnedOnly = false,
        )
        refreshContextOptions()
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

    /** 发送一条用户消息：默认参考全部笔记，提问里提到时间/标签时按意图收窄。 */
    fun send(text: String) {
        val input = text.trim()
        if (input.isBlank() || _uiState.value.isGenerating) return
        dispatch(input, previous = _uiState.value.messages)
    }

    /**
     * 重新生成上一条 AI 回答：截掉最后一问之后的回答，用同一问题重新解析范围重发，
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
                refreshContextOptions()
            }
            onResult(saved)
        }
    }

    private fun dispatch(input: String, previous: List<ChatMessage>) {
        val state = _uiState.value
        val pinnedIds = state.pinnedNoteIds
        val pinnedOnly = state.pinnedOnly
        // 来源标签先按手选/默认写，意图解析出真实范围后在下方校正
        val initialLabel = if (pinnedOnly) {
            "洞察引用笔记 · 手选 ${pinnedIds.size} 篇"
        } else {
            "全部笔记"
        }
        val userMessage = ChatMessage(
            id = messageId.getAndIncrement(),
            isUser = true,
            content = input,
            rangeLabel = initialLabel,
            noteCount = 0,
        )
        val updatedMessages = previous + userMessage
        val sessionId = state.currentSessionId
        val token = ++generationToken
        _uiState.value = state.copy(
            messages = updatedMessages,
            userInput = "",
            isGenerating = true,
            // 手选笔记只纳入这一次发送，发出后清空（深聊模式随之结束，
            // 后续追问回到默认全部笔记 + 意图解析）
            pinnedNoteIds = emptyList(),
            pinnedOnly = false,
        )
        generationJob = viewModelScope.launch {
            try {
                val savedId = persist(updatedMessages, sessionId)
                if (token == generationToken) {
                    _uiState.value = _uiState.value.copy(currentSessionId = savedId)
                }
                if (!isConfigured.value) {
                    if (token == generationToken) {
                        appendAssistant("请先在 AI 设置里填入智谱免费 Key，之后即可结合你的笔记持续对话。")
                    }
                    return@launch
                }
                // 解析提问意图：提到最近7天/一个月/半年/#标签等才收窄，否则全部笔记
                val (intent, beans) = loadContextNotes(input, pinnedIds, pinnedOnly)
                val label = if (pinnedOnly) {
                    initialLabel
                } else if (pinnedIds.isNotEmpty()) {
                    intent.label + " · 手选 ${pinnedIds.size} 篇"
                } else {
                    intent.label
                }
                if (token == generationToken) {
                    // 用实际解析出的范围与纳入篇数校正用户消息的来源行
                    _uiState.value = _uiState.value.copy(
                        messages = _uiState.value.messages.map { message ->
                            if (message.id == userMessage.id) {
                                message.copy(rangeLabel = label, noteCount = beans.size)
                            } else {
                                message
                            }
                        },
                    )
                }
                if (beans.isEmpty()) {
                    if (token == generationToken) {
                        appendAssistant(
                            if (intent.isNarrowed && !pinnedOnly) {
                                "按「${intent.label}」没有找到可参考的笔记。换个说法、去掉时间或标签再问，我默认会看全部笔记。"
                            } else {
                                "还没有可参考的笔记，先记录几条再来问我吧。"
                            },
                        )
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
            persist(updated, _uiState.value.currentSessionId)
        }
    }

    /** 将当前消息写入会话列表并持久化；返回会话 id。 */
    private suspend fun persist(
        messages: List<ChatMessage>,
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
            // range/tag 为旧版字段，保留默认值兼容历史 JSON；范围现按提问意图解析
            range = SummaryRange.ALL,
            tag = null,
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
     * 本次发送实际纳入上下文的笔记：先按提问意图解析范围（默认全部笔记，
     * 提到时间/标签才收窄，父标签含子标签），手选笔记不受范围限制、排在最前。
     * 超过 MAX_NOTES 时取最近一半 + 与问题最相关一半，避免全部笔记时只看最近的。
     * 返回解析出的意图与实际纳入的笔记，来源行据此如实展示。
     */
    private suspend fun loadContextNotes(
        question: String,
        pinnedIds: List<Long>,
        pinnedOnly: Boolean = false,
    ): Pair<AiScopeIntent, List<NoteShowBean>> = withContext(Dispatchers.IO) {
        val beans = loadBeans()
        if (pinnedOnly) {
            val byId = beans.associateBy { it.note.noteId }
            val pinned = pinnedIds.mapNotNull { byId[it] }
                .distinctBy { it.note.noteId }.take(MAX_NOTES)
            return@withContext AiScopeIntent() to pinned
        }
        val availableTags = beans.flatMap { bean ->
            bean.tagList.map { it.tag }.filter { it.isNotBlank() }
        }.distinct()
        val intent = AiScopeIntentParser.parse(question, availableTags)
        val scoped = beans.filter { bean ->
            (intent.startMillis == null || bean.note.createTime >= intent.startMillis) &&
                (intent.endMillis == null || bean.note.createTime < intent.endMillis) &&
                (intent.tags.isEmpty() || bean.tagList.any { noteTag ->
                    intent.tags.any { matchesTagScope(noteTag.tag, it) }
                })
        }
        val pinned = if (pinnedIds.isEmpty()) {
            emptyList()
        } else {
            val byId = beans.associateBy { it.note.noteId }
            pinnedIds.mapNotNull { byId[it] }
        }
        val merged = (pinned + scoped).distinctBy { it.note.noteId }
        val limited = if (merged.size <= MAX_NOTES) {
            merged
        } else {
            // 手选笔记先占位、永不被截断：先选满剩余名额再按时间排序展示，
            // 不能先排序再 take，否则手选的旧笔记会被挤到 120 名外丢掉
            val pinnedDistinct = pinned.distinctBy { it.note.noteId }
            if (pinnedDistinct.size >= MAX_NOTES) {
                pinnedDistinct.take(MAX_NOTES)
            } else {
                val pinnedIdsSet = pinnedDistinct.mapTo(mutableSetOf()) { it.note.noteId }
                val candidates = merged.filter { it.note.noteId !in pinnedIdsSet }
                val remaining = MAX_NOTES - pinnedDistinct.size
                val keywords = extractKeywords(question)
                val relevant = candidates
                    .map { bean ->
                        val text = "${bean.note.noteTitle.orEmpty()} ${bean.note.content}"
                        bean to keywords.count { text.contains(it, ignoreCase = true) }
                    }
                    .filter { it.second > 0 }
                    .sortedWith(
                        compareByDescending<Pair<NoteShowBean, Int>> { it.second }
                            .thenByDescending { it.first.note.createTime },
                    )
                    .take(remaining / 2)
                    .map { it.first }
                // 最近一半 + 相关一半，相关不足时用更近的笔记补满名额
                val selected = (pinnedDistinct + candidates.take(remaining / 2) + relevant + candidates)
                    .distinctBy { it.note.noteId }
                    .take(MAX_NOTES)
                selected.sortedByDescending { it.note.createTime }
            }
        }
        intent to limited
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

    private companion object {
        const val MAX_NOTES = 120
        const val MAX_NOTE_CHARS = 800
        const val MAX_HISTORY_TURNS = 16
        const val MAX_REFERENCES = 3
        const val RECENT_NOTES_LIMIT = 30
        const val PINNED_SCORE_BOOST = 1000
    }
}
