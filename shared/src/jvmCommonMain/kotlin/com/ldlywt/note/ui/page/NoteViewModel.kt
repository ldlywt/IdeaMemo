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
import com.ldlywt.note.utils.SortTime
import com.ldlywt.note.utils.TopicUtils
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
import com.ldlywt.note.platform.logError
import com.ldlywt.note.utils.toKotlinxDate
import kotlinx.datetime.LocalDate
import java.time.ZoneId

class NoteViewModel constructor(
    private val tagNoteRepo: TagNoteRepo,
    private val deepSeekRepo: DeepSeekSummaryRepository,
) : ViewModel() {

    init {
        // 启动时合并历史遗留的「无 # 标签」重复行（如「深圳」+「#深圳」），
        // 修复导入/备份恢复造成的标签重复，并防止标签树/Lazy 列表 key 冲突。
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { tagNoteRepo.normalizeLegacyTags() }
                .onFailure { logError("NoteViewModel", "normalizeLegacyTags failed", it) }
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
            val localDate = Instant.ofEpochMilli(showTime).atZone(ZoneId.systemDefault()).toLocalDate().toKotlinxDate()
            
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


    /**
     * 新建一条空笔记并返回 id（桌面 Ctrl+N / 工具栏「新建」进右栏原地编辑）。
     * 空笔记与编辑页 isNew 语义一致；放弃编辑时由 DesktopShell 清理空卡片。
     */
    suspend fun createEmptyNote(): Long = withContext(Dispatchers.IO) {
        tagNoteRepo.insertOrUpdate(Note(content = ""))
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


    fun getNotesOnSelectedDate(selectedDate: LocalDate): List<NoteShowBean> {
        val formattedDate = "%04d-%02d-%02d".format(
            selectedDate.year, selectedDate.monthNumber, selectedDate.dayOfMonth
        )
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
        if (TopicUtils.pattern.containsMatchIn(note.content)) return@withContext null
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
            .onFailure { logError("TagRename", "rename failed: $oldTagName -> $newTagName", it) }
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

    /**
     * 给一批笔记打上 [tagName]（桌面拖拽到左栏标签 / 批量加标签）。
     * 标签的事实来源是正文里的 #标签 token，因此在正文前补 `#标签 ` 并经
     * updateNoteContent 重建关联；已有该标签（含作为父标签）则跳过。
     * 返回实际新打标的条数。
     */
    suspend fun addTagToNotes(noteIds: Collection<Long>, tagName: String): Int =
        withContext(Dispatchers.IO) {
            val name = tagName.removePrefix("#").trim().trim('/')
            if (name.isBlank()) return@withContext 0
            var applied = 0
            noteIds.forEach { id ->
                val bean = tagNoteRepo.getNoteShowBeanById(id) ?: return@forEach
                val already = bean.tagList.any { it.tag.removePrefix("#") == name }
                if (!already) {
                    val body = bean.note.content
                    val newContent = if (body.isBlank()) "#$name" else "#$name $body"
                    tagNoteRepo.updateNoteContent(bean.note, newContent)
                    applied++
                }
            }
            applied
        }

    /** 批量收藏 / 取消收藏（桌面多选批量条）。 */
    suspend fun setNotesCollected(noteIds: Collection<Long>, collected: Boolean) =
        withContext(Dispatchers.IO) {
            noteIds.forEach { id ->
                val bean = tagNoteRepo.getNoteShowBeanById(id) ?: return@forEach
                if (bean.note.isCollected != collected) {
                    tagNoteRepo.insertOrUpdate(bean.note.copy(isCollected = collected))
                }
            }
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
