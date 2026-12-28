package com.ldlywt.note.ui.page

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ldlywt.note.ai.DeepSeekSummaryRepository
import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.bean.Note
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.bean.Tag
import com.ldlywt.note.db.repo.TagNoteRepo
import com.ldlywt.note.state.NoteState
import com.ldlywt.note.ui.page.settings.Level
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.TopicUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject

enum class SortTime {
    UPDATE_TIME_DESC, UPDATE_TIME_ASC, CREATE_TIME_DESC, CREATE_TIME_ASC
}

@HiltViewModel
class NoteViewModel @Inject constructor(
    private val tagNoteRepo: TagNoteRepo,
    private val deepSeekRepo: DeepSeekSummaryRepository,
) : ViewModel() {

    init {
        // 启动时合并历史/导入产生的同名重复标签（带 # 与不带 # 两条记录），
        // 侧边栏/标签页不再成对重复；幂等，无重复时不写库
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { tagNoteRepo.mergeDuplicateTags() }
                .onFailure { android.util.Log.e("TagMerge", "merge duplicate tags failed", it) }
        }
    }

    val sortTime = SharedPreferencesUtils.sortTime

    @OptIn(ExperimentalCoroutinesApi::class)
    private val _notes: StateFlow<List<NoteShowBean>> = sortTime.flatMapLatest { newSortTime ->
        tagNoteRepo.queryAllMemosFlow(newSortTime.name)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(),
        emptyList()
    )

    private val _state = MutableStateFlow(NoteState())


    val state = combine(_state, _notes) { state, notes ->
        // 收藏笔记不再置顶：统一按所选时间排序，收藏集中到侧边栏「收藏」入口查看
        val filteredNotes = if (state.searchQuery.isBlank()) {
            notes
        } else {
            notes.filter { it.doesMatchSearchQuery(state.searchQuery) }
        }
        getLocalDateMap(notes)
        state.copy(
            notes = filteredNotes
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NoteState())

    val tags: StateFlow<List<Tag>> = tagNoteRepo.queryAllTagFlow().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(),
        emptyList()
    )

    val deletedNotes: StateFlow<List<NoteShowBean>> = tagNoteRepo.queryDeletedMemosFlow().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    var levelMemosMap = mutableStateMapOf<LocalDate, Level>()
        private set

    var dateFirstImageMap = mutableStateMapOf<LocalDate, String?>()
        private set

    private suspend fun getLocalDateMap(notes: List<NoteShowBean>) = withContext(Dispatchers.IO) {
        val sortTime = SharedPreferencesUtils.sortTime.first()
        val countMap: MutableMap<LocalDate, Int> = mutableMapOf()
        val imageMap: MutableMap<LocalDate, String?> = mutableMapOf()
        
        notes.forEach { noteShow ->
            val showTime = if (sortTime == SortTime.UPDATE_TIME_DESC || sortTime == SortTime.UPDATE_TIME_ASC) 
                noteShow.note.updateTime else noteShow.note.createTime
            val localDate = Instant.ofEpochMilli(showTime).atZone(ZoneId.systemDefault()).toLocalDate()
            
            countMap[localDate] = countMap.getOrElse(localDate) { 0 } + 1
            
            // 如果当天还没记录图片，且当前笔记有图片，记录第一张
            if (!imageMap.containsKey(localDate)) {
                val firstImage = noteShow.note.attachments.firstOrNull {
                    it.type == Attachment.Type.IMAGE && it.path.isNotBlank()
                }
                if (firstImage != null) {
                    imageMap[localDate] = firstImage.path
                }
            }
        }
        
        withContext(Dispatchers.Main) {
            levelMemosMap.clear()
            levelMemosMap.putAll(convertToLevelMap(countMap))
            dateFirstImageMap.clear()
            dateFirstImageMap.putAll(imageMap)
        }
    }

    private fun convertToLevelMap(inputMap: Map<LocalDate, Int>): Map<LocalDate, Level> {
        return inputMap.mapValues { (_, value) ->
            when (value) {
                in 0 until 1 -> Level.Zero
                in 1 until 3 -> Level.One
                in 3 until 5 -> Level.Two
                in 5 until 8 -> Level.Three
                else -> Level.Four
            }
        }
    }


    fun getNoteListByTagFlow(tagName: String): Flow<List<NoteShowBean>> = tagNoteRepo.getNoteListWithByTag(tagName)

    /** 侧边栏「无标签」入口：查询没有任何标签的笔记。 */
    fun getNotesWithoutTagFlow(): Flow<List<NoteShowBean>> = tagNoteRepo.getNotesWithoutTag()

    /** 侧边栏「收藏」入口：查询所有已收藏的笔记。 */
    fun getCollectedNotesFlow(): Flow<List<NoteShowBean>> = tagNoteRepo.getCollectedNotes()

    fun queryNoteById(noteId: Int): Note = tagNoteRepo.queryNoteById(noteId)

    fun getNoteShowBeanById(noteId: Long): NoteShowBean? = tagNoteRepo.getNoteShowBeanById(noteId)

    fun getNoteShowBeanByIdFlow(noteId: Long): Flow<NoteShowBean?> = tagNoteRepo.getNoteShowBeanByIdFlow(noteId)

    fun insertOrUpdate(note: Note, removedAttachments: List<Attachment> = emptyList()) {
        viewModelScope.launch(Dispatchers.IO) {
            tagNoteRepo.insertOrUpdate(note)
            // 笔记保存成功后再清理被移除的附件文件
            tagNoteRepo.deleteUnreferencedAttachmentFiles(removedAttachments)
        }
    }

    /** 聊天式首页发送：落库后把 noteId 回给 UI，用于显示 AI 标签生成中 / 生成结果 chip。 */
    fun insertChatNote(note: Note, onInserted: (Long) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val noteId = tagNoteRepo.insertOrUpdate(note)
            withContext(Dispatchers.Main) { onInserted(noteId) }
        }
    }

    /**
     * 从单条笔记正文中去掉指定 #标签（聊天页删 AI 标签 chip 用）。
     * 走 updateNoteContent 而非 insertOrUpdate，避免删完又被自动打标逻辑补回来。
     */
    fun removeTagFromNote(note: Note, tagName: String) {
        val base = tagName.removePrefix("#").trim().trim('/')
        if (base.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val matcher = TopicUtils.pattern.matcher(note.content)
            val builder = StringBuffer()
            var changed = false
            while (matcher.find()) {
                val token = matcher.group()
                val stripped = token.removePrefix("#")
                if (stripped == base || stripped.startsWith("$base/")) {
                    changed = true
                    matcher.appendReplacement(builder, "")
                } else {
                    matcher.appendReplacement(builder, java.util.regex.Matcher.quoteReplacement(token))
                }
            }
            if (!changed) return@launch
            matcher.appendTail(builder)
            // 清掉删标签后留下的多余空格/空行，正文其余格式不动
            val cleaned = builder.toString()
                .replace(Regex("[ \\t]{2,}"), " ")
                .replace(Regex("(?m)^[ \\t]+"), "")
                .replace(Regex("\\n{3,}"), "\n\n")
                .trim()
            tagNoteRepo.updateNoteContent(note, cleaned)
        }
    }


    fun getNotesOnSelectedDate(selectedDate: LocalDate): List<NoteShowBean> {
        val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
        val formattedDate = selectedDate.format(formatter)
        return tagNoteRepo.getNotesOnSelectedDate(formattedDate)
    }

    suspend fun deleteNote(card: Note, tags: List<Tag>) = withContext(Dispatchers.IO) {
        tagNoteRepo.deleteNote(card, tags)
    }

    /**
     * 单条笔记 AI 生成简短标签并写回；正文已存在 #标签 时直接跳过返回 null。
     * 供笔记卡片操作菜单调用，复用已有标签列表保证简短、复用、贴合内容。
     */
    suspend fun generateAiTag(note: Note): String? = withContext(Dispatchers.IO) {
        if (TopicUtils.pattern.matcher(note.content).find()) return@withContext null
        val content = note.content.trim()
        if (content.isBlank()) return@withContext null
        val existing = tagNoteRepo.queryAllTagList()
            .filter { !it.isCityTag }
            .map { it.tag.removePrefix("#").trim().trim('/') }
            .filter { it.isNotBlank() }
        val suggested = deepSeekRepo.suggestTag(content, existing)
        val clean = suggested.removePrefix("#").trim().trim('/')
        if (clean.isBlank()) error("AI 未返回有效标签")
        tagNoteRepo.updateNoteContent(note, "#$clean ${note.content}")
        clean
    }

    /** 全局重命名标签，所有笔记中的该标签及子标签会同步更新。 */
    suspend fun renameTag(oldTagName: String, newTagName: String) = withContext(Dispatchers.IO) {
        runCatching { tagNoteRepo.renameTag(oldTagName, newTagName) }
            .onFailure { android.util.Log.e("TagRename", "rename failed: $oldTagName -> $newTagName", it) }
    }

    /** 删除标签及其子标签，笔记本身保留。 */
    suspend fun deleteTag(tagName: String) = withContext(Dispatchers.IO) {
        tagNoteRepo.deleteTag(tagName)
    }

    /** 置顶 / 取消置顶标签。 */
    suspend fun setTagPinned(tagName: String, pinned: Boolean) = withContext(Dispatchers.IO) {
        tagNoteRepo.setTagPinned(tagName, pinned)
    }

    /** Moves a single note (from anywhere in the app) to the recycle bin. */
    suspend fun moveNoteToTrash(note: Note) = withContext(Dispatchers.IO) {
        val bean = tagNoteRepo.getNoteShowBeanById(note.noteId)
        if (bean != null) {
            tagNoteRepo.deleteNote(bean.note, bean.tagList)
        }
    }

    suspend fun moveNotesToTrash(notes: List<NoteShowBean>) = withContext(Dispatchers.IO) {
        notes.forEach { tagNoteRepo.deleteNote(it.note, it.tagList) }
    }

    suspend fun restoreNote(note: Note) = withContext(Dispatchers.IO) {
        tagNoteRepo.restoreNote(note)
    }

    suspend fun deleteNotePermanently(note: Note, tags: List<Tag>) = withContext(Dispatchers.IO) {
        tagNoteRepo.deleteNotePermanently(note, tags)
    }

    suspend fun emptyRecycleBin(notes: List<NoteShowBean>) = withContext(Dispatchers.IO) {
        tagNoteRepo.emptyRecycleBin(notes)
    }

    suspend fun getAllDistinctYears(): List<String> = withContext(Dispatchers.IO) {
        tagNoteRepo.getAllDistinctYears()
    }

    fun getNotesByYear(year: String): Flow<List<NoteShowBean>> = tagNoteRepo.getNotesByYear(year)
    fun getNotesByCreateTimeRange(startTime: Long, endTime: Long): Flow<List<NoteShowBean>> = tagNoteRepo.getNotesByCreateTimeRange(startTime, endTime)

    fun getAllLocationInfo(): Flow<List<String>> = tagNoteRepo.getAllLocationInfo()

    fun getNotesByLocationInfo(targetInfo: String): Flow<List<NoteShowBean>> = tagNoteRepo.getNotesByLocationInfo(targetInfo)

    fun clearLocationInfo(locationInfo: String) {
        viewModelScope.launch(Dispatchers.IO) {
            tagNoteRepo.clearLocationInfo(locationInfo)
        }
    }

    fun getCommentsByParentId(parentNoteId: Long): Flow<List<NoteShowBean>> = tagNoteRepo.getCommentsByParentId(parentNoteId)

}

val LocalMemosViewModel = compositionLocalOf<NoteViewModel> { error("Not Found") }

val LocalMemosState = compositionLocalOf<NoteState> { error("Not Found") }

val LocalTags = compositionLocalOf<List<Tag>> { error("Not Found") }
