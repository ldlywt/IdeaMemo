package com.ldlywt.note.ai

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ldlywt.note.db.repo.TagNoteRepo
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.TopicUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class AiTagUiState(
    val isRunning: Boolean = false,
    val done: Int = 0,
    val total: Int = 0,
    /** 已完成的说明文案（成功时展示） */
    val message: String? = null,
    val error: String? = null,
    /** 最近一次全库标签优化产生的映射，供结果预览 */
    val mapping: Map<String, String> = emptyMap(),
    /** 进度/结果归属于哪个操作卡 */
    val lastAction: AiTagAction? = null,
)

/** 标签优化工作区的实时概览数据。 */
data class AiTagStats(
    val untaggedNotes: Int = 0,
    val totalTags: Int = 0,
    /** 字数偏长、可能被归并的标签数 */
    val longTags: Int = 0,
)

/** 当前正在执行或刚刚完成的标签操作，用于把进度/结果归属到对应操作卡。 */
enum class AiTagAction { GENERATE_MISSING, OPTIMIZE_ALL }

/**
 * AI 标签优化：
 * - 逐条为「尚无 #标签」的笔记生成简短标签（已有 #标签 的笔记不动）；
 * - 一次优化全库现有标签：简短、复用、贴合内容，并批量写回正文与关联表。
 *
 * 标签始终以 #标签 形式内嵌于笔记正文，写回走 TagNoteRepo.updateNoteContent /
 * applyTagMapping，不触碰评论、提醒等关联数据。
 */
@HiltViewModel
class AiTagViewModel @Inject constructor(
    private val repository: DeepSeekSummaryRepository,
    private val tagNoteRepo: TagNoteRepo,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AiTagUiState())
    val uiState: StateFlow<AiTagUiState> = _uiState.asStateFlow()

    private val _stats = MutableStateFlow(AiTagStats())
    val stats: StateFlow<AiTagStats> = _stats.asStateFlow()

    val isConfigured: StateFlow<Boolean> = SharedPreferencesUtils.deepSeekApiKey
        .map { !it.isNullOrBlank() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    init {
        refreshStats()
    }

    /** 统计无标签笔记、现有标签与偏长标签数量，供工作区概览展示。 */
    fun refreshStats() {
        viewModelScope.launch {
            _stats.value = withContext(Dispatchers.IO) {
                val untagged = tagNoteRepo.queryAllNoteList()
                    .asSequence()
                    .filter { !it.isDeleted && !it.content.isBlank() && !TopicUtils.pattern.matcher(it.content).find() }
                    .count()
                val tags = tagNoteRepo.queryAllTagList()
                    .filter { it.tag.isNotBlank() && !it.isCityTag }
                    .map { it.tag.removePrefix("#").trim() }
                AiTagStats(
                    untaggedNotes = untagged,
                    totalTags = tags.size,
                    longTags = tags.count { it.length > 4 },
                )
            }
        }
    }

    /** 逐条为所有无 #标签 的未删除笔记生成简短标签，逐条复用已生成标签，单条失败不中断整体。 */
    fun generateMissingTags() {
        if (_uiState.value.isRunning) return
        val action = AiTagAction.GENERATE_MISSING
        viewModelScope.launch {
            _uiState.value = AiTagUiState(isRunning = true, lastAction = action)
            try {
                val result = withContext(Dispatchers.IO) {
                    val notes = tagNoteRepo.queryAllNoteList()
                        .asSequence()
                        .filter { !it.isDeleted && !it.content.isBlank() && !TopicUtils.pattern.matcher(it.content).find() }
                        .sortedByDescending { it.createTime }
                        .take(MAX_SINGLE_RUN)
                        .toList()
                    val existing = existingTagNames().toMutableList()
                    var generated = 0
                    var failed = 0
                    notes.forEachIndexed { index, note ->
                        runCatching {
                            val suggested = repository.suggestTag(note.content.trim(), existing)
                            val clean = suggested.removePrefix("#").trim().trim('/')
                            if (clean.isBlank()) error("空标签")
                            tagNoteRepo.updateNoteContent(note, "#$clean ${note.content}")
                            if (clean !in existing) existing.add(clean)
                            generated++
                        }.onFailure { failed++ }
                        _uiState.value = AiTagUiState(
                            isRunning = true,
                            done = index + 1,
                            total = notes.size,
                            lastAction = action,
                        )
                    }
                    Triple(notes.size, generated, failed)
                }
                val (total, generated, failed) = result
                _uiState.value = AiTagUiState(
                    done = total,
                    total = total,
                    message = buildString {
                        append("已处理 $total 条无标签笔记，生成 $generated 个标签")
                        if (failed > 0) append("，$failed 条失败")
                        if (total >= MAX_SINGLE_RUN) append("（单次最多 $MAX_SINGLE_RUN 条）")
                    },
                    lastAction = action,
                )
                refreshStats()
            } catch (t: Throwable) {
                _uiState.value = AiTagUiState(
                    error = t.message?.takeIf { it.isNotBlank() } ?: "生成标签失败",
                    lastAction = action,
                )
            }
        }
    }

    /** 收集全库现有标签与笔记摘录，交给 AI 归一化映射后批量应用。 */
    fun optimizeExistingTags() {
        if (_uiState.value.isRunning) return
        val action = AiTagAction.OPTIMIZE_ALL
        viewModelScope.launch {
            _uiState.value = AiTagUiState(isRunning = true, lastAction = action)
            try {
                val summary = withContext(Dispatchers.IO) {
                    val tags = tagNoteRepo.queryAllTagList()
                        .filter { it.tag.isNotBlank() && !it.isCityTag }
                    if (tags.isEmpty()) return@withContext null

                    _uiState.value = AiTagUiState(isRunning = true, done = 0, total = tags.size, lastAction = action)
                    val samples = tags.mapIndexed { index, tag ->
                        val excerpts = runCatching {
                            tagNoteRepo.getNoteListWithByTag(tag.tag).first()
                                .asSequence()
                                .take(EXCERPT_NOTES_PER_TAG)
                                .map { it.note.content }
                                .map { it.replace(Regex("\\s+"), " ").trim().take(EXCERPT_CHARS) }
                                .filter { it.isNotBlank() }
                                .toList()
                        }.getOrDefault(emptyList())
                        _uiState.value = AiTagUiState(isRunning = true, done = index + 1, total = tags.size, lastAction = action)
                        TagSample(tag = tag.tag, excerpts = excerpts)
                    }

                    val mapping = repository.optimizeTagMapping(samples)
                    if (mapping.isEmpty()) {
                        return@withContext Pair(emptyMap<String, String>(), 0)
                    }
                    tagNoteRepo.applyTagMapping(mapping) { progress ->
                        _uiState.value = AiTagUiState(
                            isRunning = true,
                            done = (progress * 100).toInt(),
                            total = 100,
                            lastAction = action,
                        )
                    }
                    mapping to tags.size
                }
                if (summary == null) {
                    _uiState.value = AiTagUiState(message = "当前还没有可优化的标签", lastAction = action)
                } else {
                    val (mapping, tagCount) = summary
                    _uiState.value = AiTagUiState(
                        done = tagCount,
                        total = tagCount,
                        mapping = mapping,
                        message = if (mapping.isEmpty()) {
                            "现有 $tagCount 个标签已足够简短，无需调整"
                        } else {
                            "已优化 $tagCount 个标签中的 ${mapping.size} 项，并同步更新笔记正文"
                        },
                        lastAction = action,
                    )
                }
                refreshStats()
            } catch (t: Throwable) {
                _uiState.value = AiTagUiState(
                    error = t.message?.takeIf { it.isNotBlank() } ?: "优化标签失败",
                    lastAction = action,
                )
            }
        }
    }

    private fun existingTagNames(): List<String> = tagNoteRepo.queryAllTagList()
        .filter { !it.isCityTag }
        .map { it.tag.removePrefix("#").trim().trim('/') }
        .filter { it.isNotBlank() }

    private companion object {
        const val MAX_SINGLE_RUN = 100
        const val EXCERPT_NOTES_PER_TAG = 3
        const val EXCERPT_CHARS = 180
    }
}
