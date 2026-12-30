package com.ldlywt.note.ui.page.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.ai.skill.AiSkillStore
import com.ldlywt.note.db.repo.TagNoteRepo
import com.ldlywt.note.utils.SharedPreferencesUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SearchViewModel @Inject constructor(private val tagNoteRepo: TagNoteRepo) : ViewModel() {

    private val _query: MutableStateFlow<String> = MutableStateFlow(value = "")
    val query: StateFlow<String>
        get() = _query

    /** Saved search keywords, newest first. */
    private val _searchHistory = MutableStateFlow<List<String>>(emptyList())
    val searchHistory: StateFlow<List<String>>
        get() = _searchHistory

    lateinit var notes: List<NoteShowBean>

    val dataFlow: MutableStateFlow<List<NoteShowBean>> = MutableStateFlow(value = emptyList())

    init {

        viewModelScope.launch(Dispatchers.IO) {
            // 持续订阅笔记流（已排除回收站）：删除/编辑/撤销后自动刷新结果，
            // 不再是进页面时的一次性快照——否则删完卡片还留在搜索页。
            tagNoteRepo.queryAllMemosFlow("UPDATE_TIME_DESC").collect { latest ->
                notes = latest
                val pendingQuery = _query.value
                if (pendingQuery.isNotBlank()) {
                    dataFlow.value = getSearchResults(pendingQuery, notes)
                }
            }
        }
        viewModelScope.launch {
            SharedPreferencesUtils.searchHistory.collect { history ->
                _searchHistory.value = history
            }
        }
    }

    fun clearSearchQuery() {
        _query.value = ""
        dataFlow.value = emptyList()
    }

    fun onQuery(query: String) {
        _query.value = query
        // 输入即搜（设计稿搜索状态）：实时出结果，历史只在提交时记录
        dataFlow.value = if (query.isBlank() || !::notes.isInitialized) {
            emptyList()
        } else {
            getSearchResults(query, notes)
        }
    }

    private fun getSearchResults(
        searchKey: String,
        notes: List<NoteShowBean>,
    ): List<NoteShowBean> = notes.filter { note ->
        fun String.matches(): Boolean = contains(searchKey.trim(), true)
        // 03 截图识卡：OCR 全文进搜索索引，截图里的文字也能搜到
        val ocr = AiSkillStore.ocrTexts()[note.note.noteId].orEmpty()
        note.note.content.matches() || ocr.matches() ||
            note.note.attachments.any { it.description.matches() } ||
            note.tagList.any { it.tag.matches() }
    }

    fun onSearch(str: String) {
        // 笔记还没加载完就点搜索历史/提交搜索时 notes 尚未初始化，
        // 直接访问会闪退；先给空结果，加载完成后 init 里会按当前关键词补算
        dataFlow.value = if (::notes.isInitialized) {
            getSearchResults(str, notes)
        } else {
            emptyList()
        }
        if (str.isNotBlank()) {
            recordSearchHistory(str)
        }
    }

    /** Saves a search keyword, newest first, de-duplicated and capped. */
    fun recordSearchHistory(keyword: String) {
        viewModelScope.launch {
            val updated = (listOf(keyword.trim()) + _searchHistory.value)
                .distinct()
                .take(HISTORY_MAX)
            _searchHistory.value = updated
            SharedPreferencesUtils.updateSearchHistory(updated)
        }
    }

    fun removeSearchHistory(keyword: String) {
        viewModelScope.launch {
            val updated = _searchHistory.value.filterNot { it == keyword }
            _searchHistory.value = updated
            SharedPreferencesUtils.updateSearchHistory(updated)
        }
    }

    fun clearSearchHistory() {
        viewModelScope.launch {
            _searchHistory.value = emptyList()
            SharedPreferencesUtils.updateSearchHistory(emptyList())
        }
    }

    companion object {
        private const val HISTORY_MAX = 20
    }
}
