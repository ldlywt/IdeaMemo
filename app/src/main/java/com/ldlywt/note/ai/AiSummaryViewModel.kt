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
import javax.inject.Inject

/** 可选的总结时间范围。days 为自然天数（-1 表示全部），label 用于发给模型的提示词。 */
enum class SummaryRange(val days: Long, val labelRes: Int) {
    DAYS_7(7, com.ldlywt.note.R.string.ai_range_7_days),
    MONTH_1(30, com.ldlywt.note.R.string.ai_range_month_1),
    MONTHS_3(90, com.ldlywt.note.R.string.ai_range_months_3),
    HALF_YEAR(180, com.ldlywt.note.R.string.ai_range_half_year),
    YEAR_1(365, com.ldlywt.note.R.string.ai_range_year_1),
    ALL(-1, com.ldlywt.note.R.string.ai_range_all),
}

data class AiSummaryUiState(
    val summary: String? = null,
    val isGenerating: Boolean = false,
    val error: String? = null,
    val noteCount: Int = 0,
    val range: SummaryRange = SummaryRange.DAYS_7,
    /** 用户自己输入的问题，会结合所选时间范围内的笔记一起发给 AI */
    val userInput: String = "",
    /** 当前结果来自用户提问而不是笔记总结 */
    val isUserAsk: Boolean = false,
    /** 所选时间范围内可用于总结的笔记数 */
    val rangeNoteCount: Int = 0,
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

    init {
        refreshRangeNoteCount()
    }

    fun setRange(range: SummaryRange) {
        _uiState.value = _uiState.value.copy(range = range)
        refreshRangeNoteCount()
    }

    private fun refreshRangeNoteCount() {
        viewModelScope.launch {
            val count = withContext(Dispatchers.IO) { loadNotes(_uiState.value.range).size }
            _uiState.value = _uiState.value.copy(rangeNoteCount = count)
        }
    }

    fun setUserInput(input: String) {
        _uiState.value = _uiState.value.copy(userInput = input)
    }

    /** 按时间范围总结笔记。 */
    fun generate() {
        if (_uiState.value.isGenerating) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isGenerating = true, error = null, isUserAsk = false)
            try {
                val range = _uiState.value.range
                val notes = loadNotes(range)
                if (notes.isEmpty()) {
                    _uiState.value = _uiState.value.copy(
                        isGenerating = false,
                        summary = null,
                        noteCount = 0,
                        error = "该时间段内没有可总结的笔记",
                        isUserAsk = false,
                    )
                    return@launch
                }
                val source = buildNotesSource(notes)
                val summary = repository.summarize(source, rangeLabel(range))
                _uiState.value = _uiState.value.copy(
                    isGenerating = false,
                    summary = summary,
                    noteCount = notes.size,
                    error = null,
                    isUserAsk = false,
                )
            } catch (t: Throwable) {
                _uiState.value = _uiState.value.copy(
                    isGenerating = false,
                    error = t.message?.takeIf { it.isNotBlank() } ?: "生成失败，请稍后重试",
                )
            }
        }
    }

    /** 用户自己输入问题：结合所选时间范围内的笔记一起交给 AI 回答。 */
    fun ask() {
        if (_uiState.value.isGenerating) return
        val input = _uiState.value.userInput.trim()
        if (input.isBlank()) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isGenerating = true, error = null, isUserAsk = true)
            try {
                val range = _uiState.value.range
                val notes = loadNotes(range)
                if (notes.isEmpty()) {
                    _uiState.value = _uiState.value.copy(
                        isGenerating = false,
                        summary = null,
                        noteCount = 0,
                        error = "该时间段内没有可供参考的笔记",
                        isUserAsk = true,
                    )
                    return@launch
                }
                val source = buildNotesSource(notes)
                val answer = repository.ask(input, source, rangeLabel(range))
                _uiState.value = _uiState.value.copy(
                    isGenerating = false,
                    summary = answer,
                    noteCount = notes.size,
                    error = null,
                    isUserAsk = true,
                )
            } catch (t: Throwable) {
                _uiState.value = _uiState.value.copy(
                    isGenerating = false,
                    error = t.message?.takeIf { it.isNotBlank() } ?: "请求失败，请稍后重试",
                    isUserAsk = true,
                )
            }
        }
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
    }
}
