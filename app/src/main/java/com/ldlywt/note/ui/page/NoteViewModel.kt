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
import com.ldlywt.note.R
import com.ldlywt.note.db.repo.TagNoteRepo
import com.ldlywt.note.state.NoteState
import com.ldlywt.note.ui.page.settings.Level
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.TopicUtils
import com.ldlywt.note.utils.str
import com.ldlywt.note.utils.toast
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
import kotlinx.coroutines.CancellationException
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

    /**
     * 保存笔记（P1-20）：异常不再直达崩溃——提示保存失败并回调
     * [onError]，调用方据此保留/恢复草稿（如时间线合并按钮重新可用）。
     */
    fun insertOrUpdate(
        note: Note,
        removedAttachments: List<Attachment> = emptyList(),
        onError: ((Throwable) -> Unit)? = null,
        // onInserted 放最后：已有调用方的尾随 lambda 仍绑到它
        onInserted: ((Long) -> Unit)? = null,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val noteId = tagNoteRepo.insertOrUpdate(note)
                // 笔记保存成功后再清理被移除的附件文件
                tagNoteRepo.deleteUnreferencedAttachmentFiles(removedAttachments)
                // 落库成功后才回调（如时间线合并稿落库后再弹删原笔记确认框）
                if (onInserted != null) withContext(Dispatchers.Main) { onInserted(noteId) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e("NoteSave", "insertOrUpdate failed", e)
                withContext(Dispatchers.Main) {
                    toast(R.string.note_save_failed.str)
                    onError?.invoke(e)
                }
            }
        }
    }

    /** 清理不再被引用的附件文件（编辑页保存成功后调用）。 */
    suspend fun deleteUnreferencedAttachments(attachments: List<Attachment>) =
        withContext(Dispatchers.IO) {
            runCatching { tagNoteRepo.deleteUnreferencedAttachmentFiles(attachments) }
                .onFailure {
                    android.util.Log.e("NoteSave", "attachment cleanup failed", it)
                }
        }

    /** 按 id 直查笔记行（含回收站），编辑页加载用（P1-18）。 */
    suspend fun queryAnyNoteById(noteId: Long): Note? = withContext(Dispatchers.IO) {
        tagNoteRepo.queryAnyNoteById(noteId)
    }

    /** 编辑页守卫保存（P1-18）；失败抛异常由页面提示并保留草稿。 */
    suspend fun updateNoteGuarded(
        noteId: Long,
        newContent: String,
        newTitle: String?,
        newAttachments: List<Attachment>,
        expectedContent: String,
        expectedTitle: String?,
        expectedAttachmentPaths: List<String>,
        forceOverwrite: Boolean = false,
    ): TagNoteRepo.GuardedSaveResult = withContext(Dispatchers.IO) {
        tagNoteRepo.updateNoteGuarded(
            noteId, newContent, newTitle, newAttachments,
            expectedContent, expectedTitle, expectedAttachmentPaths,
            forceOverwrite,
        )
    }

    /** 收藏 / 取消收藏（bump updateTime + 脏标记，P1-7）。 */
    fun setNoteCollected(noteId: Long, collected: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                tagNoteRepo.setNoteCollected(noteId, collected)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e("NoteSave", "setNoteCollected failed", e)
                withContext(Dispatchers.Main) {
                    toast(R.string.note_operation_failed.str)
                }
            }
        }
    }

    /**
     * 聊天式首页发送：落库后把 noteId 回给 UI，本地模式用于出分诊建议卡。
     * 只有这条路径标记为聊天快速记录，AI 不打断模式的静默打标签只对它触发。
     */
    fun insertChatNote(
        note: Note,
        onError: ((Throwable) -> Unit)? = null,
        // onInserted 放最后：已有调用方的尾随 lambda 仍绑到它
        onInserted: (Long) -> Unit,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val noteId = tagNoteRepo.insertOrUpdate(note, fromChatQuickCapture = true)
                withContext(Dispatchers.Main) { onInserted(noteId) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e("NoteSave", "insertChatNote failed", e)
                withContext(Dispatchers.Main) {
                    toast(R.string.note_save_failed.str)
                    onError?.invoke(e)
                }
            }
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

    /** 批量移入回收站：整批单事务，失败整体回滚并抛给调用方提示（P1-20）。 */
    suspend fun moveNotesToTrash(notes: List<NoteShowBean>) = withContext(Dispatchers.IO) {
        tagNoteRepo.deleteNotesBatch(notes)
    }

    /** 清掉首次引导的示例笔记（进回收站可恢复）；已被用户删掉的跳过。 */
    suspend fun clearSampleNotes(ids: List<Long>) = withContext(Dispatchers.IO) {
        ids.forEach { id ->
            val bean = tagNoteRepo.getNoteShowBeanById(id)
            if (bean != null && !bean.note.isDeleted) {
                tagNoteRepo.deleteNote(bean.note, bean.tagList)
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
            try {
                tagNoteRepo.clearLocationInfo(locationInfo)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e("NoteSave", "clearLocationInfo failed", e)
                withContext(Dispatchers.Main) {
                    toast(R.string.note_operation_failed.str)
                }
            }
        }
    }

    fun getCommentsByParentId(parentNoteId: Long): Flow<List<NoteShowBean>> = tagNoteRepo.getCommentsByParentId(parentNoteId)

}

val LocalMemosViewModel = compositionLocalOf<NoteViewModel> { error("Not Found") }

val LocalMemosState = compositionLocalOf<NoteState> { error("Not Found") }

val LocalTags = compositionLocalOf<List<Tag>> { error("Not Found") }
