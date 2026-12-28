package com.ldlywt.note.ai

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ldlywt.note.App
import com.ldlywt.note.bean.Note
import com.ldlywt.note.db.repo.TagNoteRepo
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.TopicUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject

data class AiTagUiState(
    val isRunning: Boolean = false,
    val done: Int = 0,
    val total: Int = 0,
    /** 已完成的说明文案（成功时展示） */
    val message: String? = null,
    val error: String? = null,
    /** 结果汇总，例如「按内容检查 1352 条笔记：重新生成 86 条」 */
    val summary: String? = null,
    /** 逐条「原标签 → 按正文新生成的标签」明细，供页面完整列出 */
    val changes: List<TagChange> = emptyList(),
    /** 待应用的标签变更条数；点击「是否应用」后才会真正覆盖原笔记标签 */
    val pendingCount: Int = 0,
    /** 是否正在把新标签写回笔记 */
    val isApplying: Boolean = false,
    /** 当前预览结果是否已经应用 */
    val applied: Boolean = false,
    /** 进度/结果归属于哪个操作卡 */
    val lastAction: AiTagAction? = null,
    /** 本次是否使用 AI 通道按内容生成（体验通道批量禁用，走本地规则） */
    val usingAi: Boolean = false,
)

/** 标签优化工作区的实时概览数据。 */
data class AiTagStats(
    val untaggedNotes: Int = 0,
    val totalTags: Int = 0,
    val totalNotes: Int = 0,
)

/** 当前正在执行或刚刚完成的标签操作，用于把进度/结果归属到对应操作卡。 */
enum class AiTagAction { GENERATE_MISSING, REGENERATE_ALL, SIMPLIFY_TAGS }

private data class NoteWork(
    val noteId: Long,
    val oldTags: List<String>,
    val body: String,
    val newTag: String,
    val newContent: String,
    val reason: TagChangeReason,
    val usedAi: Boolean = false,
)

/** 一条待应用的标签覆盖操作：仅在用户点击「是否应用」后才写回数据库。 */
private data class PendingTagEdit(
    val noteId: Long,
    val newContent: String,
    val change: TagChange,
    val usedAi: Boolean = false,
)

/** 改前备份：应用标签变更前快照受影响笔记的原文，仅保留最近一次，可一键恢复。 */
@Serializable
data class AiTagBackup(
    val createdAt: Long,
    /** noteId -> 应用前原文 */
    val originalContents: Map<Long, String>,
)

private const val AI_TAG_BACKUP_DATASTORE = "AI_TAG_BACKUP_DATASTORE"
private val Context.aiTagBackupDataStore by preferencesDataStore(name = AI_TAG_BACKUP_DATASTORE)

object AiTagBackupStore {
    private val key = stringPreferencesKey("tag_backup_json")
    private val json = Json { ignoreUnknownKeys = true }
    private val dataStore: DataStore<Preferences> = App.instance.aiTagBackupDataStore

    val backup: kotlinx.coroutines.flow.Flow<AiTagBackup?> = dataStore.data.map { prefs ->
        prefs[key]?.let { runCatching { json.decodeFromString<AiTagBackup>(it) }.getOrNull() }
    }

    suspend fun save(backup: AiTagBackup) {
        dataStore.edit { it[key] = json.encodeToString(backup) }
    }

    suspend fun clear() {
        dataStore.edit { it.remove(key) }
    }
}

/**
 * 按笔记内容重新生成标签：
 *
 * - 操作一：逐条读取「尚无 #标签」笔记的正文，按内容生成 1 个短标签建议；
 * - 操作二：逐条读取所有笔记的正文（先剥离原标签），按内容重新生成标签建议，
 *   并把每条「原标签 → 新标签 + 依据 + 正文摘录」完整列出；
 * - 生成阶段只做预览、不写库；点击「是否应用」后才由 applyPending 覆盖原笔记标签；
 * - 所选通道为智谱 / DeepSeek 且已填 Key 时优先由 AI 依据正文生成，否则使用本地内容规则引擎；
 * - Pollinations 体验通道 45 秒一次，批量整理基本不可用，故在此禁用 AI 部分并引导换通道；
 * - 写回走 TagNoteRepo.updateNoteContent，不触碰评论、提醒等关联数据。
 */
@HiltViewModel
class AiTagViewModel @Inject constructor(
    private val tagNoteRepo: TagNoteRepo,
    private val deepSeekRepo: DeepSeekSummaryRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AiTagUiState())
    val uiState: StateFlow<AiTagUiState> = _uiState.asStateFlow()

    private val _stats = MutableStateFlow(AiTagStats())
    val stats: StateFlow<AiTagStats> = _stats.asStateFlow()

    /** 上次应用前的标签备份（改前快照）；非空时标签整理页提供一键恢复。 */
    private val _tagBackup = MutableStateFlow<AiTagBackup?>(null)
    val tagBackup: StateFlow<AiTagBackup?> = _tagBackup.asStateFlow()

    /** 当前预览结果对应的待应用变更；用户点击「是否应用」时才写回。 */
    private var pendingEdits: List<PendingTagEdit> = emptyList()
    /** 精简标签预览对应的「旧标签 → 复用标签」映射。 */
    private var pendingMapping: Map<String, String> = emptyMap()

    init {
        refreshStats()
        viewModelScope.launch {
            AiTagBackupStore.backup.collect { _tagBackup.value = it }
        }
    }

    /** 应用前快照受影响笔记原文（只保留最近一次备份）。 */
    private suspend fun backupBeforeApply(originals: Map<Long, String>) {
        if (originals.isEmpty()) return
        runCatching {
            AiTagBackupStore.save(
                AiTagBackup(createdAt = System.currentTimeMillis(), originalContents = originals),
            )
        }
    }

    /** 恢复上次改前备份：把快照原文逐条写回（标签关联随正文重建），恢复后清备份。 */
    fun restoreTagBackup() {
        if (_uiState.value.isRunning || _uiState.value.isApplying) return
        val backup = _tagBackup.value ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isApplying = true)
            val restored = withContext(Dispatchers.IO) {
                val notesById = tagNoteRepo.queryAllNoteList()
                    .filter { !it.isDeleted }
                    .associateBy { it.noteId }
                var count = 0
                backup.originalContents.forEach { (noteId, content) ->
                    val note = notesById[noteId] ?: return@forEach
                    runCatching { tagNoteRepo.updateNoteContent(note, content) }
                        .onSuccess { count++ }
                }
                count
            }
            AiTagBackupStore.clear()
            _uiState.value = _uiState.value.copy(
                isApplying = false,
                applied = false,
                pendingCount = 0,
                changes = emptyList(),
                summary = null,
                message = "已恢复改前备份：$restored 条笔记回到应用标签变更前的原文",
            )
            refreshStats()
        }
    }

    /** 统计无标签笔记、现有标签与有效笔记总数，供工作区概览展示。 */
    fun refreshStats() {
        viewModelScope.launch {
            _stats.value = withContext(Dispatchers.IO) {
                val notes = tagNoteRepo.queryAllNoteList().filter { !it.isDeleted && it.content.isNotBlank() }
                AiTagStats(
                    untaggedNotes = notes.count { !TopicUtils.pattern.matcher(it.content).find() },
                    totalTags = tagNoteRepo.queryAllTagList()
                        .filter { it.tag.isNotBlank() && !it.isCityTag }
                        .map { it.tag.removePrefix("#").trim() }
                        .distinct().size,
                    totalNotes = notes.size,
                )
            }
        }
    }

    /** 逐条为所有无 #标签 的未删除笔记，按正文内容生成简短标签并记录每条结果。 */
    fun generateMissingTags() {
        if (_uiState.value.isRunning) return
        val action = AiTagAction.GENERATE_MISSING
        viewModelScope.launch {
            _uiState.value = AiTagUiState(isRunning = true, lastAction = action)
            try {
                val result = withContext(Dispatchers.IO) {
                    val useAi = aiAvailable()
                    _uiState.value = AiTagUiState(isRunning = true, lastAction = action, usingAi = useAi)
                    val notes = tagNoteRepo.queryAllNoteList()
                        .asSequence()
                        .filter { !it.isDeleted && it.content.isNotBlank() && !TopicUtils.pattern.matcher(it.content).find() }
                        .sortedByDescending { it.createTime }
                        .take(if (useAi) MAX_AI_RUN else MAX_SINGLE_RUN)
                        .toList()
                    val existing = existingTagNames().toMutableList()
                    val edits = mutableListOf<PendingTagEdit>()
                    var aiUsed = 0
                    notes.forEachIndexed { index, note ->
                        val body = LocalTagOptimizer.stripTags(note.content)
                        val (tag, reason, byAi) = propose(body, existing, useAi)
                        if (tag !in existing) existing.add(tag)
                        if (byAi) aiUsed++
                        edits += PendingTagEdit(
                            noteId = note.noteId,
                            newContent = "#$tag ${note.content.trim()}",
                            change = TagChange(
                                from = null,
                                to = tag,
                                reason = reason,
                                sample = excerpt(body),
                            ),
                            usedAi = byAi,
                        )
                        _uiState.value = AiTagUiState(
                            isRunning = true,
                            done = index + 1,
                            total = notes.size,
                            lastAction = action,
                            usingAi = useAi,
                        )
                    }
                    ResultBundle(notes.size, notes.size, 0, 0, aiUsed, useAi, edits)
                }
                applyResult(result, action, "补标签")
            } catch (t: Throwable) {
                _uiState.value = AiTagUiState(
                    error = t.message?.takeIf { it.isNotBlank() } ?: "生成标签失败",
                    lastAction = action,
                )
            }
        }
    }

    /**
     * 逐条读取每条笔记的正文内容，重新生成该条笔记的标签并替换原标签，
     * 完整列出「原标签 → 新标签 + 依据 + 正文摘录」，不截断。
     */
    fun regenerateAllTags() {
        if (_uiState.value.isRunning) return
        val action = AiTagAction.REGENERATE_ALL
        viewModelScope.launch {
            _uiState.value = AiTagUiState(isRunning = true, lastAction = action)
            try {
                val result = withContext(Dispatchers.IO) {
                    val useAi = aiAvailable()
                    _uiState.value = AiTagUiState(isRunning = true, lastAction = action, usingAi = useAi)
                    val notes = tagNoteRepo.queryAllNoteList()
                        .asSequence()
                        .filter { !it.isDeleted && it.content.isNotBlank() }
                        .sortedByDescending { it.createTime }
                        .toList()
                    val existing = existingTagNames()
                    val scanned = notes.mapNotNull { note ->
                        val body = LocalTagOptimizer.stripTags(note.content)
                        if (body.isBlank()) null else Triple(note, LocalTagOptimizer.extractTags(note.content), body)
                    }
                    // 本地模式先算出全部差异，只处理真正需要调整的笔记；AI 模式逐条请求，限制单次条数
                    val work = if (useAi) {
                        scanned.take(MAX_AI_RUN).mapNotNull { (note, oldTags, body) ->
                            val (tag, reason, byAi) = propose(body, existing, true)
                            if (oldTags.size == 1 && oldTags.first() == tag) null
                            else NoteWork(
                                noteId = note.noteId,
                                oldTags = oldTags,
                                body = body,
                                newTag = tag,
                                newContent = LocalTagOptimizer.rebuildContent(note.content, tag),
                                reason = reason,
                                usedAi = byAi,
                            )
                        }
                    } else {
                        scanned.mapNotNull { (note, oldTags, body) ->
                            val (tag, reason) = LocalTagOptimizer.generateFromBody(body, existing)
                            if (oldTags.size == 1 && oldTags.first() == tag) null
                            else NoteWork(
                                noteId = note.noteId,
                                oldTags = oldTags,
                                body = body,
                                newTag = tag,
                                newContent = LocalTagOptimizer.rebuildContent(note.content, tag),
                                reason = reason,
                            )
                        }.take(MAX_SINGLE_RUN)
                    }
                    val totalChecked = if (useAi) work.size else scanned.size
                    val remaining = if (useAi) {
                        (scanned.size - MAX_AI_RUN).coerceAtLeast(0)
                    } else {
                        (scanned.size - work.size).coerceAtLeast(0)
                    }
                    _uiState.value = AiTagUiState(
                        isRunning = true,
                        done = 0,
                        total = totalChecked,
                        lastAction = action,
                        usingAi = useAi,
                    )
                    val edits = mutableListOf<PendingTagEdit>()
                    var aiUsed = 0
                    work.forEachIndexed { index, item ->
                        if (item.usedAi) aiUsed++
                        edits += PendingTagEdit(
                            noteId = item.noteId,
                            newContent = item.newContent,
                            change = TagChange(
                                from = item.oldTags.joinToString("、").takeIf { it.isNotBlank() },
                                to = item.newTag,
                                reason = item.reason,
                                sample = excerpt(item.body),
                            ),
                            usedAi = item.usedAi,
                        )
                        _uiState.value = AiTagUiState(
                            isRunning = true,
                            done = index + 1,
                            total = totalChecked,
                            lastAction = action,
                            usingAi = useAi,
                        )
                    }
                    ResultBundle(totalChecked, work.size, remaining, 0, aiUsed, useAi, edits)
                }
                applyResult(result, action, "按内容重生成")
            } catch (t: Throwable) {
                _uiState.value = AiTagUiState(
                    error = t.message?.takeIf { it.isNotBlank() } ?: "按内容重生成标签失败",
                    lastAction = action,
                )
            }
        }
    }

    private fun applyResult(result: ResultBundle, action: AiTagAction, verb: String) {
        val changes = result.edits.map { it.change }
        pendingEdits = result.edits
        pendingMapping = emptyMap()
        val breakdown = changes.groupingBy { it.reason }.eachCount()
            .entries.sortedByDescending { it.value }
            .joinToString("、") { "${reasonLabel(it.key)} ${it.value} 条" }
        val limitNote = if (result.remaining > 0) "，剩余 ${result.remaining} 条可再次点击继续" else ""
        val fallbackNote = if (result.usingAi && result.aiUsed < changes.size) {
            "；${changes.size - result.aiUsed} 条由本地内容规则兜底"
        } else ""
        _uiState.value = AiTagUiState(
            done = result.checked,
            total = result.checked,
            summary = if (action == AiTagAction.GENERATE_MISSING) {
                "按内容检查 ${result.checked} 条无标签笔记 → 生成 ${changes.size} 个标签建议$limitNote"
            } else {
                "按内容检查 ${result.checked} 条笔记 → $verb ${changes.size} 条标签建议$limitNote"
            },
            message = when {
                changes.isEmpty() -> "当前笔记的标签都已贴合正文内容，无需调整"
                else -> "变更依据：$breakdown" + fallbackNote
            },
            changes = changes,
            pendingCount = changes.size,
            isApplying = false,
            applied = false,
            lastAction = action,
            usingAi = result.usingAi,
        )
    }

    /**
     * 精简标签预览：把不足 SMALL_TAG_LIMIT 条笔记的小尽量复用已有标签，
     * 同时找出所有空标签，列出建议等待用户确认，不直接改库。
     */
    fun previewSimplifyTags() {
        if (_uiState.value.isRunning || _uiState.value.isApplying) return
        val action = AiTagAction.SIMPLIFY_TAGS
        viewModelScope.launch {
            _uiState.value = AiTagUiState(isRunning = true, lastAction = action)
            try {
                val bundle = withContext(Dispatchers.IO) { computeSimplify() }
                pendingEdits = emptyList()
                pendingMapping = bundle.mapping
                val totalPending = bundle.changes.size + bundle.emptyTags
                _uiState.value = AiTagUiState(
                    done = bundle.totalTags,
                    total = bundle.totalTags,
                    summary = "检查 ${bundle.totalTags} 个标签：建议合并 ${bundle.changes.size} 个小标签，清理 ${bundle.emptyTags} 个空标签",
                    message = if (totalPending == 0) {
                        "标签已足够精简，无需调整"
                    } else {
                        "仅合并正文内容与已有标签相符、且笔记数少于 $SMALL_TAG_LIMIT 的小标签，并清理无笔记引用的空标签"
                    },
                    changes = bundle.changes,
                    pendingCount = totalPending,
                    isApplying = false,
                    applied = false,
                    lastAction = action,
                )
            } catch (t: Throwable) {
                _uiState.value = AiTagUiState(
                    error = t.message?.takeIf { it.isNotBlank() } ?: "精简标签失败",
                    lastAction = action,
                )
            }
        }
    }

    private data class SimplifyBundle(
        val totalTags: Int,
        val emptyTags: Int,
        val mapping: Map<String, String>,
        val changes: List<TagChange>,
    )

    private fun computeSimplify(): SimplifyBundle {
        val allTags = tagNoteRepo.queryAllTagList().filterNot { it.isCityTag }
        val notes = tagNoteRepo.queryAllNoteList().filter { !it.isDeleted && it.content.isNotBlank() }
        val noteTagMap = notes.associate { note ->
            note.noteId to TopicUtils.getTopicListByString(note.content).map { tagBase(it.tag) }.distinct()
        }
        val counts = allTags.associate { tag ->
            tagBase(tag.tag) to noteTagMap.values.count { tagBase(tag.tag) in it }
        }
        val emptyTags = counts.count { (name, count) -> name.isBlank() || count <= 0 }
        val ranked = counts.filter { (name, count) -> name.isNotBlank() && count > 0 }
            .toList().sortedByDescending { it.second }
        // 复用池：只保留笔记数已达 10 的既有标签，让所有 <10 的小标签都有明确归属；
        // 仅在全库没有任何 ≥10 标签时，退化为 ≥3 的常用标签或出现最多的前 6 个
        val big = ranked.filter { it.second >= SMALL_TAG_LIMIT }.map { it.first }.toSet()
        val medium = ranked.filter { it.second >= 3 }.map { it.first }.toSet()
        val targets = when {
            big.isNotEmpty() -> big
            medium.isNotEmpty() -> medium
            else -> ranked.take(6).map { it.first }.toSet()
        }.toList()
        val smallTags = counts.filter { (name, count) ->
            name.isNotBlank() && count in 1 until SMALL_TAG_LIMIT && name !in targets
        }.keys.toList()

        val mapping = linkedMapOf<String, String>()
        val changes = mutableListOf<TagChange>()
        smallTags.forEach { small ->
            val smallNotes = notes.filter { small in noteTagMap.getValue(it.noteId) }
            val corpus = smallNotes.joinToString(" ") { LocalTagOptimizer.stripTags(it.content).take(200) }.take(1200)
            val target = findContentTarget(small, corpus, targets)
            if (target != null && target != small) {
                mapping[small] = target
                // 把该小标签下的多级子路径一并扁平化到目标，避免合并后产生新的长尾子标签
                counts.keys.filter { it.startsWith("$small/") }.forEach { child ->
                    mapping[child] = target
                }
                changes += TagChange(
                    from = small,
                    to = target,
                    reason = TagChangeReason.MERGED,
                    sample = "${smallNotes.size} 条笔记" + excerpt(corpus).takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty(),
                )
            }
        }
        return SimplifyBundle(allTags.size, emptyTags, mapping, changes)
    }

    /**
     * 以正文内容为主判断是否复用已有标签：
     * - 正文命中的最强主题若正好是复用池中已有标签，才合并；
     * - 若正文主题明确但复用池没有对应标签，保留原标签，不硬塞到其它高频标签；
     * - 未命中主题词时，仅在正文明确多次提到某个已有标签名、或存在父子结构时才合并。
     */
    private fun findContentTarget(
        small: String,
        corpus: String,
        targets: List<String>,
    ): String? {
        if (targets.isEmpty() || corpus.isBlank()) return null
        val topTopic = LocalTagOptimizer.topicScores(corpus).maxByOrNull { it.value }
        if (topTopic != null) return topTopic.key.takeIf { it in targets }

        val byMention = targets
            .map { it to LocalTagOptimizer.mentionScore(corpus, it) }
            .filter { it.second >= 6 }
            .maxByOrNull { it.second }
        if (byMention != null) return byMention.first
        return targets.firstOrNull { small.startsWith("$it/") }
    }

    private fun tagBase(raw: String): String = raw.removePrefix("#").trim().trim('/')

    /** 用户确认「是否应用」后执行：按当前操作类型写回标签变更。 */
    fun applyPending() {
        if (_uiState.value.isApplying || _uiState.value.applied) return
        when (_uiState.value.lastAction) {
            AiTagAction.SIMPLIFY_TAGS -> applySimplify()
            else -> applyNoteTagEdits()
        }
    }

    private fun applyNoteTagEdits() {
        val edits = pendingEdits
        if (edits.isEmpty()) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isApplying = true)
            val notesById = withContext(Dispatchers.IO) {
                tagNoteRepo.queryAllNoteList()
                    .filter { !it.isDeleted }
                    .associateBy { it.noteId }
            }
            // 改前备份：先快照将被覆盖的原文，确认后仍可一键恢复
            backupBeforeApply(
                edits.mapNotNull { edit ->
                    notesById[edit.noteId]?.let { edit.noteId to it.content }
                }.toMap(),
            )
            val applied = withContext(Dispatchers.IO) {
                var count = 0
                edits.forEach { edit ->
                    val note = notesById[edit.noteId] ?: return@forEach
                    runCatching { tagNoteRepo.updateNoteContent(note, edit.newContent) }
                        .onSuccess { count++ }
                }
                count
            }
            pendingEdits = emptyList()
            val suffix = if (applied == edits.size) {
                "已应用 $applied 条新标签，覆盖原笔记标签"
            } else {
                "已应用 $applied 条，${edits.size - applied} 条应用失败"
            }
            val previous = _uiState.value.message
            _uiState.value = _uiState.value.copy(
                isApplying = false,
                applied = true,
                message = listOfNotNull(previous?.takeIf { it.isNotBlank() }, suffix).joinToString("；"),
            )
            refreshStats()
        }
    }

    /** 执行精简：批量复用小标签到已有标签，并删掉所有空标签。 */
    private fun applySimplify() {
        val mapping = pendingMapping
        if (mapping.isEmpty() && _uiState.value.pendingCount == 0) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isApplying = true)
            // 改前备份：快照含待合并标签的笔记原文（空标签清理不改正文，无需备份）
            val originals = withContext(Dispatchers.IO) {
                if (mapping.isEmpty()) {
                    emptyMap()
                } else {
                    tagNoteRepo.queryAllNoteList()
                        .filter { note ->
                            !note.isDeleted && TopicUtils.getTopicListByString(note.content)
                                .any { it.tag.removePrefix("#").trim().trim('/') in mapping }
                        }
                        .associate { it.noteId to it.content }
                }
            }
            backupBeforeApply(originals)
            val merged = withContext(Dispatchers.IO) {
                if (mapping.isNotEmpty()) {
                    tagNoteRepo.applyTagMapping(mapping)
                    tagNoteRepo.remapOrphanTagCrossRefs(mapping)
                }
                tagNoteRepo.recountAllTagsAndCleanup()
                mapping.size
            }
            pendingMapping = emptyMap()
            val previous = _uiState.value.message
            _uiState.value = _uiState.value.copy(
                isApplying = false,
                applied = true,
                message = listOfNotNull(previous?.takeIf { it.isNotBlank() }, "已合并 $merged 个小标签并清理空标签").joinToString("；"),
            )
            refreshStats()
        }
    }

    /** 依据单条笔记正文提议标签：优先所选 AI 通道，失败或不可用时使用本地内容规则。 */
    private suspend fun propose(
        body: String,
        existingTags: List<String>,
        useAi: Boolean,
    ): Triple<String, TagChangeReason, Boolean> {
        if (useAi) {
            val aiTag = runCatching { deepSeekRepo.suggestTag(body, existingTags) }.getOrNull()
                ?.let { sanitizeTag(it) }
            if (aiTag != null) return Triple(aiTag, TagChangeReason.AI_CONTENT, true)
        }
        val (tag, reason) = LocalTagOptimizer.generateFromBody(body, existingTags)
        return Triple(tag, reason, false)
    }

    /**
     * 批量标签整理能否走 AI：须已开启薪火、所选通道非体验通道且 Key 已填。
     * 体验通道 45 秒一条，整理几十条要排队半小时以上，直接禁用并由页面引导换智谱。
     */
    private suspend fun aiAvailable(): Boolean = runCatching {
        SharedPreferencesUtils.proActivated.first() &&
            SharedPreferencesUtils.aiChannelNow() != AiChannel.POLLINATIONS &&
            SharedPreferencesUtils.aiChannelReadyNow()
    }.getOrDefault(false)

    private fun sanitizeTag(raw: String): String? {
        val allowed = raw.trim().trim('#').replace(Regex("\\s+"), "")
            .filter { it in '\u4e00'..'\u9fa5' || it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' }
        return allowed.takeIf { it.isNotBlank() && it.length <= 10 }
    }

    private fun existingTagNames(): List<String> = tagNoteRepo.queryAllTagList()
        .filter { !it.isCityTag }
        .map { it.tag.removePrefix("#").trim().trim('/') }
        .filter { it.isNotBlank() }

    private fun excerpt(body: String): String = body.replace(Regex("\\s+"), " ").trim().take(48)

    private data class ResultBundle(
        val checked: Int,
        val processed: Int,
        val remaining: Int,
        val failed: Int,
        val aiUsed: Int,
        val usingAi: Boolean,
        val edits: List<PendingTagEdit>,
    )

    companion object {
        const val MAX_SINGLE_RUN = 300
        const val MAX_AI_RUN = 50
        /** 少于该笔记数的标签视为小标签，精简时优先复用已有标签 */
        const val SMALL_TAG_LIMIT = 10
        fun reasonLabel(reason: TagChangeReason): String = when (reason) {
            TagChangeReason.AI_CONTENT -> "AI 按正文生成"
            TagChangeReason.REUSED -> "复用已有标签"
            TagChangeReason.KEYWORD -> "正文主题关键词"
            TagChangeReason.EXTRACTED -> "正文提取"
            TagChangeReason.FALLBACK -> "兜底标签"
            TagChangeReason.MERGED -> "精简复用已有标签"
        }
    }
}
