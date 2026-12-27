package com.ldlywt.note.db.repo

import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.bean.Note
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.bean.NoteTagCrossRef
import com.ldlywt.note.bean.Tag
import com.ldlywt.note.db.AppDatabase
import com.ldlywt.note.db.dao.NoteDao
import com.ldlywt.note.db.dao.NoteTagCrossRefDao
import com.ldlywt.note.db.dao.TagDao
import com.ldlywt.note.db.dao.TagNoteDao
import com.ldlywt.note.ai.DeepSeekSummaryRepository
import com.ldlywt.note.ai.LocalTagOptimizer
import com.ldlywt.note.platform.PlatformDirs
import com.ldlywt.note.platform.currentTimeMillis
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.SortTime
import com.ldlywt.note.utils.TopicUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * 笔记/标签业务核心。阶段 2 迁入 shared commonMain：
 * 附件文件删除走 [PlatformDirs] 平台抽象，自动补标签走 shared 的
 * DeepSeek 仓库（Ktor）与本地标签引擎，偏好走 DataStore KMP。
 * 原方法上的 @Query("")/@Transaction 注解在非 DAO 类上不生效，已移除；
 * 真正的事务仍由 renameTag/deleteTag 内的 runInTransaction 保证。
 */
class TagNoteRepo(
    private val database: AppDatabase,
    private val noteDao: NoteDao,
    private val tagNoteDao: TagNoteDao,
    private val tagDao: TagDao,
    private val noteTagCrossRefDao: NoteTagCrossRefDao,
    /** 自动补标签使用的 AI 仓库；由 DI 注入单例，默认新建以兼容旧构造方式。 */
    private val autoTagAi: DeepSeekSummaryRepository = DeepSeekSummaryRepository(),
) {

    private val autoTagScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun queryAllNoteList(): List<Note> {
        return runBlocking { noteDao.queryAllData() }
    }

    fun queryAllTagList(): List<Tag> {
        return runBlocking { tagDao.queryAllTagList() }.filterNot { it.tag.isBlank() }
    }

    fun queryAllTagFlow(): Flow<List<Tag>> = tagDao.queryAll()

    fun updateTag(tag: Tag) {
        runBlocking { tagDao.update(tag) }
    }

    /**
     * 全局重命名标签，行为与 flomo 一致：只改一次，所有笔记同步更新。
     *
     * - 重命名父标签时，它的所有子标签（old/xxx）会一起移动到新父标签下；
     * - 同步改写笔记正文中的标签、标签表和标签关联，回收站中的笔记也会更新；
     * - 目标标签已存在时自动合并，最后重新统计标签计数。
     */
    fun renameTag(oldTagName: String, newTagName: String) {
        val oldBase = oldTagName.removePrefix("#").trim().trim('/')
        val newBase = newTagName.removePrefix("#").trim().trim('/')
        if (oldBase.isBlank() || newBase.isBlank() || oldBase == newBase) return

        runBlocking { database.useWriterConnection { transactor -> transactor.immediateTransaction {
            // 1. 计算旧标签 -> 新标签的映射，兼容历史备份中不带 # 的标签
            val allTags = tagDao.queryAllTagList()
            val mapping = allTags
                .mapNotNull { tag ->
                    val stripped = tag.tag.removePrefix("#")
                    if (stripped == oldBase || stripped.startsWith("$oldBase/")) {
                        val suffix = stripped.removePrefix(oldBase)
                        val newName = "#$newBase$suffix"
                        if (tag.tag == newName) null else tag.tag to newName
                    } else {
                        null
                    }
                }
                .toMap()
            if (mapping.isEmpty()) return@immediateTransaction
            val tagByName = allTags.associateBy { it.tag }

            // 2. 先补齐目标标签行；已存在的目标标签直接合并，并继承旧标签的置顶状态
            mapping.values.distinct().forEach { newName ->
                if (tagDao.getByName(newName) == null) {
                    val pinned = mapping.entries
                        .firstOrNull { it.value == newName }
                        ?.key
                        ?.let { tagByName[it]?.isCollected } == true
                    tagDao.insert(Tag(tag = newName, isCollected = pinned))
                }
            }

            // 3. 改写正文里的标签。除了关联记录，也扫描一遍正文，
            //    兼容历史数据中「正文有标签、关联记录缺失」的情况。
            val affectedNoteIds = mapping.keys
                .flatMap { noteTagCrossRefDao.queryNoteIdsByTag(it) }
                .toMutableSet()
            affectedNoteIds += noteDao.queryNotesContaining(oldBase).map { it.noteId }

            affectedNoteIds.forEach { noteId ->
                val note = noteDao.queryAnyById(noteId) ?: return@forEach
                val newContent = replaceTagTokens(note.content, oldBase, newBase)
                if (newContent != note.content) {
                    note.content = newContent
                    noteDao.update(note)
                }
                // 补全正文中已出现、但缺少关联记录的（新）标签
                val contentTags = TopicUtils.getTopicListByString(note.content).map { it.tag }
                mapping.values.filter { it in contentTags }.forEach { newTag ->
                    noteTagCrossRefDao.insertNoteTagCrossRef(NoteTagCrossRef(noteId = noteId, tag = newTag))
                }
            }

            // 4. 原地更新关联记录，避免「先删后插」在新旧标签重叠时丢数据，
            //    也不会再触发历史遗留的删除触发器；剩余的同名重复关联直接清理
            mapping.forEach { (oldName, newName) ->
                noteTagCrossRefDao.updateCrossRefTag(oldName, newName)
                noteTagCrossRefDao.deleteCrossRefsByTag(oldName)
            }

            // 5. 删除不再使用的旧标签行；与目标同名的旧标签保留下来作为合并后的标签
            val targetNames = mapping.values.toSet()
            mapping.keys.filter { it !in targetNames }.forEach { oldName ->
                tagDao.getByName(oldName)?.let { tagDao.delete(it) }
            }

            // 6. 重新统计新旧标签的笔记数量，并清理空标签
            recountAndCleanupTags(mapping.keys + mapping.values)
        } } }
    }

    /**
     * 仅更新单条笔记正文并按新正文重建标签关联与计数。
     * 用 noteDao.update 而非 insert(REPLACE)，避免级联删除该笔记的评论/提醒等关联数据。
     */
    fun updateNoteContent(note: Note, newContent: String) {
        val oldTagNames = runBlocking { noteTagCrossRefDao.queryTagNamesByNoteId(note.noteId) }
        note.content = newContent
        note.updateTime = currentTimeMillis()
        runBlocking { noteDao.update(note) }
        runBlocking { noteTagCrossRefDao.deleteCrossRefsByNoteId(note.noteId) }
        val newTags = TopicUtils.getTopicListByString(newContent)
        if (newTags.isEmpty()) {
            val tempTag = Tag(tag = "")
            runBlocking { tagDao.insertOrUpdate(tempTag) }
            runBlocking { noteTagCrossRefDao.insertNoteTagCrossRef(NoteTagCrossRef(noteId = note.noteId, tag = "")) }
            recountAndCleanupTags(oldTagNames + "")
        } else {
            newTags.forEach {
                runBlocking { tagDao.insertOrUpdate(it) }
                runBlocking { noteTagCrossRefDao.insertNoteTagCrossRef(NoteTagCrossRef(noteId = note.noteId, tag = it.tag)) }
            }
            recountAndCleanupTags(oldTagNames + newTags.map { it.tag })
        }
    }

    /**
     * 批量应用「旧标签 -> 新标签」映射，供 AI 优化全库标签使用。
     *
     * - 单遍扫描正文 token 做替换，天然规避 A→B、B→C 同时存在时的链式误替换；
     * - 支持多个旧标签合并到同一个新标签；父标签映射时子标签路径一并迁移（旧/子 → 新/子）；
     * - 事务内改写正文（含回收站）、重建受影响笔记的关联，最后统一重算计数并清理空标签；
     * - 用 noteDao.update 而非 insert(REPLACE)，不触碰评论/提醒等关联数据。
     */
    fun applyTagMapping(mapping: Map<String, String>, onProgress: (Float) -> Unit = {}) {
        val normalized = mapping.mapNotNull { (k, v) ->
            val oldBase = k.removePrefix("#").trim().trim('/')
            val newBase = v.removePrefix("#").trim().trim('/')
            if (oldBase.isBlank() || newBase.isBlank() || oldBase == newBase) null else oldBase to newBase
        }.toMap()
        if (normalized.isEmpty()) {
            onProgress(1f)
            return
        }

        // 通过关联表 + 正文粗筛收集所有可能受影响的笔记（含回收站，与 renameTag 保持一致）
        val affectedIds = normalized.keys
            .flatMap { base ->
                runBlocking { noteTagCrossRefDao.queryNoteIdsByTag("#$base") } +
                    runBlocking { noteDao.queryNotesContaining(base) }.map { it.noteId }
            }
            .toMutableSet()

        val total = affectedIds.size.coerceAtLeast(1)
        val touchedTags = mutableSetOf<String>()
        affectedIds.forEachIndexed { index, noteId ->
            val note = runBlocking { noteDao.queryAnyById(noteId) } ?: return@forEachIndexed
            val oldTagNames = runBlocking { noteTagCrossRefDao.queryTagNamesByNoteId(noteId) }
            val newContent = replaceTagTokensByMap(note.content, normalized)
            if (newContent != note.content) {
                note.content = newContent
                note.updateTime = currentTimeMillis()
                runBlocking { noteDao.update(note) }
                runBlocking { noteTagCrossRefDao.deleteCrossRefsByNoteId(noteId) }
                val newTags = TopicUtils.getTopicListByString(newContent)
                if (newTags.isEmpty()) {
                    val tempTag = Tag(tag = "")
                    runBlocking { tagDao.insertOrUpdate(tempTag) }
                    runBlocking { noteTagCrossRefDao.insertNoteTagCrossRef(NoteTagCrossRef(noteId = noteId, tag = "")) }
                    touchedTags += ""
                } else {
                    newTags.forEach { t ->
                        runBlocking { tagDao.insertOrUpdate(t) }
                        runBlocking { noteTagCrossRefDao.insertNoteTagCrossRef(NoteTagCrossRef(noteId = noteId, tag = t.tag)) }
                        touchedTags += t.tag
                    }
                }
                touchedTags += oldTagNames
            }
            onProgress((index + 1).toFloat() / total * 0.9f)
        }
        recountAndCleanupTags(touchedTags + normalized.values.map { "#$it" })
        onProgress(1f)
    }

    /**
     * 兜底迁移关联表里残留的旧标签（历史数据中正文可能没有对应 #标签 token）。
     * 先就地改名，再删除未能迁移的旧关联，保证精简后不再残留旧标签。
     */
    fun remapOrphanTagCrossRefs(mapping: Map<String, String>) {
        mapping.forEach { (oldBase, newBase) ->
            val oldName = if (oldBase.startsWith("#")) oldBase else "#$oldBase"
            val newName = if (newBase.startsWith("#")) newBase else "#$newBase"
            runBlocking { noteTagCrossRefDao.updateCrossRefTag(oldName, newName) }
            runBlocking { tagDao.queryAllTagList() }
                .filter { it.tag.startsWith("$oldName/") }
                .forEach { child ->
                    runBlocking { noteTagCrossRefDao.updateCrossRefTag(child.tag, newName + child.tag.removePrefix(oldName)) }
                }
            runBlocking { noteTagCrossRefDao.deleteCrossRefsByTag(oldName) }
        }
    }

    /** 单遍按映射替换正文中的 #标签 token，并迁移命中的子标签路径。 */
    private fun replaceTagTokensByMap(text: String, mapping: Map<String, String>): String {
        return TopicUtils.pattern.replace(text) { match ->
            val token = match.value
            val stripped = token.removePrefix("#")
            when {
                mapping.containsKey(stripped) -> "#${mapping[stripped]}"
                else -> mapping.entries.firstOrNull { (old, _) -> stripped.startsWith("$old/") }
                    ?.let { (old, new) -> "#$new${stripped.removePrefix(old)}" }
                    ?: token
            }
        }
    }

    /**
     * 删除标签（含子标签）：从所有笔记正文中移除对应标签，笔记本身保留。
     */
    fun deleteTag(tagName: String) {
        val base = tagName.removePrefix("#").trim().trim('/')
        if (base.isBlank()) return

        runBlocking { database.useWriterConnection { transactor -> transactor.immediateTransaction {
            val tagsToDelete = tagDao.queryAllTagList().filter { tag ->
                val stripped = tag.tag.removePrefix("#")
                stripped == base || stripped.startsWith("$base/")
            }
            val targetTags = tagsToDelete.map { it.tag }.toSet()

            // 除了关联记录，也扫描正文，兼容历史数据中关联记录缺失的情况
            val noteIds = targetTags
                .flatMap { noteTagCrossRefDao.queryNoteIdsByTag(it) }
                .toMutableSet()
            noteIds += noteDao.queryNotesContaining(base).map { it.noteId }

            noteIds.forEach { noteId ->
                val note = noteDao.queryAnyById(noteId) ?: return@forEach
                val newContent = removeTagTokens(note.content, base)
                if (newContent != note.content) {
                    note.content = newContent
                    noteDao.update(note)
                }
            }

            // 先清理关联记录，再删除标签行，笔记本身不会被删除
            targetTags.forEach { noteTagCrossRefDao.deleteCrossRefsByTag(it) }
            tagsToDelete.forEach { tag -> tagDao.getByName(tag.tag)?.let { tagDao.delete(it) } }
        } } }
    }

    /**
     * 置顶 / 取消置顶标签。置顶状态复用 Tag.isCollected 字段。
     */
    fun setTagPinned(tagName: String, pinned: Boolean) {
        val tag = runBlocking { tagDao.getByName(tagName) } ?: return
        if (tag.isCollected == pinned) return
        tag.isCollected = pinned
        runBlocking { tagDao.update(tag) }
    }

    /**
     * 仅替换正文中匹配 [oldBase] 的标签 token，保留子标签路径与其它文本。
     */
    private fun replaceTagTokens(text: String, oldBase: String, newBase: String): String {
        return TopicUtils.pattern.replace(text) { match ->
            val token = match.value
            val stripped = token.removePrefix("#")
            if (stripped == oldBase || stripped.startsWith("$oldBase/")) {
                "#$newBase${stripped.removePrefix(oldBase)}"
            } else {
                token
            }
        }
    }

    /**
     * 从正文中移除匹配 [base] 的标签 token（含子标签）。
     */
    private fun removeTagTokens(text: String, base: String): String {
        return TopicUtils.pattern.replace(text) { match ->
            val stripped = match.value.removePrefix("#")
            if (stripped == base || stripped.startsWith("$base/")) "" else match.value
        }
    }

    fun queryAllMemosFlow(sortTime: String): Flow<List<NoteShowBean>> {
        return when (sortTime) {
            SortTime.UPDATE_TIME_DESC.name -> {
                tagNoteDao.getAll("update_time", "desc")
            }

            SortTime.UPDATE_TIME_ASC.name -> {
                tagNoteDao.getAll("update_time", "asc")
            }

            SortTime.CREATE_TIME_DESC.name -> {
                tagNoteDao.getAll("create_time", "desc")
            }

            SortTime.CREATE_TIME_ASC.name -> {
                tagNoteDao.getAll("create_time", "asc")
            }

            else -> {
                tagNoteDao.getAll("update_time", "desc")
            }
        }
    }

    fun getAllRandom(): Flow<List<NoteShowBean>> = tagNoteDao.getAllRandom()

    fun queryAllNoteShowBeanList(): List<NoteShowBean> = runBlocking { tagNoteDao.getAllNoteWithTagList() }

    fun countNoteListWithByTag(tagName: String): Int {
        return runBlocking { tagNoteDao.countNoteListWithByTag(tagName) }
    }

    fun getNoteListWithByTag(tagName: String): Flow<List<NoteShowBean>> {
        return tagNoteDao.getNoteListWithByTag(tagName)
    }

    /** 未关联任何标签的笔记（侧边栏「无标签」入口使用）。 */
    fun getNotesWithoutTag(): Flow<List<NoteShowBean>> {
        return tagNoteDao.getNotesWithoutTag()
    }

    /** 已收藏的笔记（侧边栏「收藏」入口使用）。 */
    fun getCollectedNotes(): Flow<List<NoteShowBean>> {
        return tagNoteDao.getCollectedNotes()
    }

    fun getTagListByNoteId(noteId: Long): Flow<List<Tag>> {
        return tagNoteDao.getTagListByNoteId(noteId)
    }

    /** 插入或更新笔记，返回笔记 id（新建时为自增 id，桌面新建进右栏编辑用）。 */
    fun insertOrUpdate(card: Note): Long {
        val tagList = TopicUtils.getTopicListByString(card.content)
        // REPLACE 插入会让 Room 删除旧笔记行并级联删除旧标签关联，先记录旧标签用于修正计数
        val oldTagNames = if (card.noteId == 0L) emptyList() else runBlocking { noteTagCrossRefDao.queryTagNamesByNoteId(card.noteId) }
//        if (card.locationInfo.isNullOrBlank()) {
//            val pair = CityRegexUtils.getCityByString(card.content.trim())
//            card.locationInfo = pair?.second
//            if (card.locationInfo != null) {
//                card.content = pair?.first ?: ""
//            }
//        }
        val noteId = runBlocking { noteDao.insert(card) }
        if (tagList.isEmpty()) {
            val tempTag = Tag(tag = "")
            runBlocking { tagDao.insertOrUpdate(tempTag) }
            runBlocking { noteTagCrossRefDao.insertNoteTagCrossRef(NoteTagCrossRef(noteId = noteId, tag = tempTag.tag)) }
            autoTagIfNeeded(noteId)
        } else {
            tagList.forEach {
                runBlocking { tagDao.insertOrUpdate(it) }
                runBlocking { noteTagCrossRefDao.insertNoteTagCrossRef(NoteTagCrossRef(noteId = noteId, tag = it.tag)) }
            }
        }
        recountAndCleanupTags(oldTagNames + tagList.map { it.tag } + (if (tagList.isEmpty()) listOf("") else emptyList()))
        return noteId
    }

    /**
     * 「根据内容自动生成标签」开关打开时：保存的无标签笔记异步补一个
     * 不超过 4 字、贴合内容、优先复用现有标签的标签。配置了 DeepSeek Key
     * 时由 AI 生成，否则用本地内容规则引擎。不阻塞保存主流程。
     */
    private fun autoTagIfNeeded(noteId: Long) {
        autoTagScope.launch {
            runCatching {
                if (!SharedPreferencesUtils.aiAutoTag.first()) return@launch
                val fresh = runBlocking { noteDao.queryAnyById(noteId) } ?: return@launch
                if (fresh.isDeleted) return@launch
                if (TopicUtils.getTopicListByString(fresh.content).isNotEmpty()) return@launch
                val body = LocalTagOptimizer.stripTags(fresh.content)
                if (body.isBlank()) return@launch
                val existing = queryAllTagList().map { it.tag.removePrefix("#").trim() }.filter { it.isNotBlank() }
                val aiKey = SharedPreferencesUtils.deepSeekApiKey.first()
                val tag = (if (!aiKey.isNullOrBlank()) {
                    runCatching { autoTagAi.suggestTag(body, existing) }.getOrNull()
                } else {
                    null
                }) ?: LocalTagOptimizer.generateFromBody(body, existing).first
                val short = tag.trim().removePrefix("#").trim('/').take(4)
                if (short.isBlank()) return@launch
                val latest = runBlocking { noteDao.queryAnyById(noteId) } ?: return@launch
                if (TopicUtils.getTopicListByString(latest.content).isNotEmpty()) return@launch
                updateNoteContent(latest, "#$short ${latest.content.trim()}")
            }
        }
    }

    /**
     * 批量标签修正专用：按正文重建单条笔记的标签关联，但不逐条 recount。
     * [fixTagAll] 会在所有笔记处理完后统一重算一次标签计数，避免 O(笔记x标签) 的重复查询。
     */
    fun rebuildTagsForNote(card: Note) {
        val tagList = TopicUtils.getTopicListByString(card.content)
        val noteId = runBlocking { noteDao.insert(card) }
        if (tagList.isEmpty()) {
            val tempTag = Tag(tag = "")
            runBlocking { tagDao.insertOrUpdate(tempTag) }
            runBlocking { noteTagCrossRefDao.insertNoteTagCrossRef(NoteTagCrossRef(noteId = noteId, tag = tempTag.tag)) }
        } else {
            tagList.forEach {
                runBlocking { tagDao.insertOrUpdate(it) }
                runBlocking { noteTagCrossRefDao.insertNoteTagCrossRef(NoteTagCrossRef(noteId = noteId, tag = it.tag)) }
            }
        }
    }

    /** 一次性重建全库标签：先按正文重建每条笔记的关联，再统一重算计数并清理 0 计数标签。 */
    fun fixTagAll(notes: List<Note>, onProgress: (Float) -> Unit = {}) {
        val total = notes.size.coerceAtLeast(1)
        notes.forEachIndexed { index, note ->
            rebuildTagsForNote(note)
            onProgress((index + 1).toFloat() / total * 0.9f)
        }
        // 统一重算一次：修正计数并删除 count=0 的标签
        queryAllTagList().forEach { tag ->
            val liveCount = runBlocking { tagNoteDao.countNoteListWithByTag(tag.tag) }
            if (liveCount <= 0) {
                runBlocking { tagDao.delete(tag) }
            } else if (tag.count != liveCount) {
                tag.count = liveCount
                runBlocking { tagDao.update(tag) }
            }
        }
        onProgress(1f)
    }

    /**
     * Inserts a note together with an explicit tag list, merging tags detected in
     * the content. Used by imports so that tags stored outside the content
     * (for example the HTML backup's `data-tags` attribute) survive a round trip.
     */
    fun insertWithExplicitTags(card: Note, explicitTags: List<Tag>): Long {
        // REPLACE 插入会级联删除旧标签关联，先记录旧标签用于修正计数
        val oldTagNames = if (card.noteId == 0L) emptyList() else runBlocking { noteTagCrossRefDao.queryTagNamesByNoteId(card.noteId) }
        val noteId = runBlocking { noteDao.insert(card) }
        // 显式标签来自 HTML 备份 data-tags / S3 DTO / SnapNote，可能不带 #；
        // 先规范化再与正文标签一起按规范名去重，否则会同时建出「深圳」和「#深圳」两行。
        val allTags = (TopicUtils.getTopicListByString(card.content) +
            explicitTags.map { tag ->
                if (tag.isCityTag) tag else tag.copy(tag = TopicUtils.canonicalTag(tag.tag))
            })
            .filter { it.tag.isNotBlank() }
            .distinctBy { it.tag }
        if (allTags.isEmpty()) {
            val tempTag = Tag(tag = "")
            runBlocking { tagDao.insertOrUpdate(tempTag) }
            runBlocking { noteTagCrossRefDao.insertNoteTagCrossRef(NoteTagCrossRef(noteId = noteId, tag = tempTag.tag)) }
        } else {
            allTags.forEach {
                runBlocking { tagDao.insertOrUpdate(it) }
                runBlocking { noteTagCrossRefDao.insertNoteTagCrossRef(NoteTagCrossRef(noteId = noteId, tag = it.tag)) }
            }
        }
        recountAndCleanupTags(oldTagNames + allTags.map { it.tag } + (if (allTags.isEmpty()) listOf("") else emptyList()))
        return noteId
    }

    /** 回填某条笔记的追记父笔记（HTML/WebDAV 导入还原评论关系用）。 */
    fun updateParentNoteId(noteId: Long, parentNoteId: Long?) {
        runBlocking { noteDao.updateParentNoteId(noteId, parentNoteId) }
    }

    fun queryDeletedMemosFlow(): Flow<List<NoteShowBean>> = tagNoteDao.getDeletedNotes()

    /**
     * Moves a note to the recycle bin without dropping its tag relations, so that
     * the note can be restored afterwards. If a tag's live note count drops to 0
     * the tag row is deleted; a later restore rebuilds it from the note content.
     */
    fun deleteNote(card: Note, tags: List<Tag>) {
        card.isDeleted = true
        card.updateTime = currentTimeMillis()
        runBlocking { noteDao.update(card) }
        recountAndCleanupTags(tags.map { it.tag })
    }

    /**
     * Restores a note from the recycle bin and rebuilds any tag rows (and cross
     * references) that were deleted while the note was in the trash.
     */
    fun restoreNote(card: Note) {
        card.isDeleted = false
        card.updateTime = currentTimeMillis()
        runBlocking { noteDao.update(card) }
        val tagNames = (runBlocking { noteTagCrossRefDao.queryTagNamesByNoteId(card.noteId) } +
                TopicUtils.getTopicListByString(card.content).map { it.tag })
            .map { TopicUtils.canonicalTag(it) }
            .filter { it.isNotBlank() }
            .distinct()
        // 先补齐被级联删除的标签行，否则关联记录会因外键约束插入失败
        tagNames.forEach { tagName ->
            if (runBlocking { tagDao.getByName(tagName) } == null) {
                runBlocking { tagDao.insert(Tag(tag = tagName)) }
            }
        }
        tagNames.forEach { tagName ->
            runBlocking { noteTagCrossRefDao.insertNoteTagCrossRef(NoteTagCrossRef(noteId = card.noteId, tag = tagName)) }
        }
        recountAndCleanupTags(tagNames)
    }

    fun deleteNotePermanently(card: Note, tags: List<Tag>) {
        runBlocking { noteDao.delete(card) }
        tags.forEach {
            runBlocking { noteTagCrossRefDao.deleteCrossRef(NoteTagCrossRef(noteId = card.noteId, tag = it.tag)) }
        }
        // 笔记被彻底删除后，若某个标签不再被任何有效笔记引用则直接删除该标签
        recountAndCleanupTags(tags.map { it.tag })
        deleteUnreferencedAttachmentFiles(card.attachments)
    }

    /**
     * 把一批标签的冗余计数同步为实际引用它们的有效（未删除）笔记数，
     * 计数为 0 的标签直接删除（关联记录随 Tag 外键级联清除）。
     */
    private fun recountAndCleanupTags(tagNames: Collection<String>) {
        tagNames.distinct().forEach { tagName ->
            val oldTag = runBlocking { tagDao.getByName(tagName) } ?: return@forEach
            val liveCount = runBlocking { tagNoteDao.countNoteListWithByTag(tagName) }
            if (liveCount <= 0) {
                runBlocking { tagDao.delete(oldTag) }
            } else if (oldTag.count != liveCount) {
                oldTag.count = liveCount
                runBlocking { tagDao.update(oldTag) }
            }
        }
    }

    /**
     * 重建全库标签计数，并把计数为 0 的标签删掉，用于手动修复数据。
     */
    fun recountAllTagsAndCleanup() {
        queryAllTagList().forEach { tag ->
            recountAndCleanupTags(listOf(tag.tag))
        }
    }

    /**
     * 把历史遗留/导入产生的不带 # 标签行合并进规范行（`深圳` → `#深圳`）：
     * - 规范行已存在：关联记录改挂过去（重复的忽略），继承置顶状态，删除旧行；
     * - 规范行不存在：用规范名重建行并保留置顶与计数；
     * - 最后统一重算计数、清理空标签。
     * 成对的 `#x`/`x` 重复会让界面把同一个标签显示两次，桌面标签树还会因 Lazy key 冲突崩溃。
     */
    fun normalizeLegacyTags() {
        runBlocking {
            database.useWriterConnection { transactor -> transactor.immediateTransaction {
                val allTags = tagDao.queryAllTagList()
                val dirty = allTags.filter { old ->
                    old.tag.isNotBlank() && !old.isCityTag &&
                        TopicUtils.canonicalTag(old.tag) != old.tag
                }
                if (dirty.isEmpty()) return@immediateTransaction
                val byName = allTags.associateBy { it.tag }.toMutableMap()
                dirty.forEach { oldTag ->
                    val newName = TopicUtils.canonicalTag(oldTag.tag)
                    // 先保证规范行存在，再迁移关联（外键约束要求关联标签已在 Tag 表）
                    val existing = byName[newName]
                    if (existing == null) {
                        val renamed = Tag(
                            tag = newName,
                            createTime = oldTag.createTime,
                            updateTime = currentTimeMillis(),
                            isCollected = oldTag.isCollected,
                            isDeleted = oldTag.isDeleted,
                            isCityTag = oldTag.isCityTag,
                            count = oldTag.count,
                        )
                        tagDao.insert(renamed)
                        byName[newName] = renamed
                    } else if (oldTag.isCollected && !existing.isCollected) {
                        existing.isCollected = true
                        tagDao.update(existing)
                    }
                    noteTagCrossRefDao.updateCrossRefTag(oldTag.tag, newName)
                    noteTagCrossRefDao.deleteCrossRefsByTag(oldTag.tag)
                    tagDao.getByName(oldTag.tag)?.let { tagDao.delete(it) }
                    byName.remove(oldTag.tag)
                }
                // 合并后重新计数并清理空标签
                tagDao.queryAllTagList().forEach { tag ->
                    val liveCount = tagNoteDao.countNoteListWithByTag(tag.tag)
                    if (liveCount <= 0) {
                        tagDao.delete(tag)
                    } else if (tag.count != liveCount) {
                        tag.count = liveCount
                        tagDao.update(tag)
                    }
                }
            } }
        }
    }

    /**
     * 删除不再被任何笔记引用的附件文件，避免留下孤儿文件。
     */
    fun deleteUnreferencedAttachmentFiles(attachments: Collection<Attachment>) {
        if (attachments.isEmpty()) return
        val referencedPaths = runBlocking { noteDao.queryAllData() }
            .asSequence()
            .flatMap { it.attachments.asSequence() }
            .map { it.path }
            .toSet()
        attachments
            .filter { it.path.isNotBlank() && it.path !in referencedPaths }
            .forEach { PlatformDirs.deleteAttachmentFile(it.path) }
    }

    fun emptyRecycleBin(cards: List<NoteShowBean>) {
        cards.forEach { bean ->
            deleteNotePermanently(bean.note, bean.tagList)
        }
    }

    /**
     * 清空本地数据库：删除全部笔记、标签、标签关联、评论与提醒，并清理本地附件文件。
     * 桌面端设置页「清除数据库」使用；不可恢复。
     */
    fun clearDatabase() {
        runBlocking {
            database.useWriterConnection { transactor -> transactor.immediateTransaction {
                // 先清子表再清主表（外键关闭时也能删干净，开启时级联不会漏）
                noteTagCrossRefDao.deleteAll()
                noteDao.deleteAllComments()
                noteDao.deleteAllReminders()
                tagDao.deleteAll()
                noteDao.deleteAll()
            } }
        }
        PlatformDirs.clearAllAttachmentFiles()
    }

    fun queryNoteById(noteId: Int): Note = runBlocking { noteDao.queryById(noteId) }

    fun getNoteShowBeanById(noteId: Long): NoteShowBean? = runBlocking { tagNoteDao.getNoteShowBeanById(noteId) }

    fun getNoteShowBeanByIdFlow(noteId: Long): Flow<NoteShowBean?> = tagNoteDao.getNoteShowBeanByIdFlow(noteId)

    fun getNotesOnSelectedDate(selectedDate: String): List<NoteShowBean> = runBlocking { tagNoteDao.getNoteShowOnDate(selectedDate) }

    suspend fun getAllDistinctYears(): List<String> {
        return runBlocking { tagNoteDao.getAllDistinctYears() }
    }

    fun getNotesByYear(year: String): Flow<List<NoteShowBean>> = tagNoteDao.getNotesByYear(year)

    fun getNotesByCreateTimeRange(startTime: Long, endTime: Long): Flow<List<NoteShowBean>> = tagNoteDao.getNotesByCreateTimeRange(startTime, endTime)


    fun getAllLocationInfo(): Flow<List<String>> = noteDao.getAllLocationInfo()

    fun getNotesByLocationInfo(targetInfo: String): Flow<List<NoteShowBean>> = noteDao.getNotesByLocationInfo(targetInfo)

    fun clearLocationInfo(locationInfo: String) {
        runBlocking { noteDao.clearLocationInfo(locationInfo) }
    }

    fun getCommentsByParentId(parentNoteId: Long): Flow<List<NoteShowBean>> = tagNoteDao.getCommentsByParentId(parentNoteId)

}