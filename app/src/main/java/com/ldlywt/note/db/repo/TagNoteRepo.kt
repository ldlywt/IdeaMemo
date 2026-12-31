package com.ldlywt.note.db.repo

import androidx.room.Query
import androidx.room.Transaction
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
import com.ldlywt.note.utils.CityRegexUtils
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.TopicUtils
import com.ldlywt.note.utils.deleteAttachmentFile
import com.ldlywt.note.ui.page.SortTime
import com.ldlywt.note.ai.DeepSeekSummaryRepository
import com.ldlywt.note.ai.LocalTagOptimizer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.zeroturnaround.zip.FileSource.pair
import java.util.regex.Matcher

class TagNoteRepo(
    private val database: AppDatabase,
    private val noteDao: NoteDao,
    private val tagNoteDao: TagNoteDao,
    private val tagDao: TagDao,
    private val noteTagCrossRefDao: NoteTagCrossRefDao
) {

    /** 自动补标签使用的 AI 能力（无状态、无注入依赖，直接创建）。 */
    private val autoTagAi by lazy { DeepSeekSummaryRepository() }
    private val autoTagScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun queryAllNoteList(): List<Note> {
        return noteDao.queryAllData()
    }

    fun queryAllTagList(): List<Tag> {
        return tagDao.queryAllTagList().filterNot { it.tag.isBlank() }
    }

    /**
     * 标签列表流。历史/导入数据可能同时存在「#碎碎记」与「碎碎记」两条同名记录，
     * 展示层先按规范名合并成一条（计数取最大值，避免同一批笔记被重复计数），
     * 数据库里的重复记录由 [mergeDuplicateTags] 在启动时真正合并删除。
     */
    fun queryAllTagFlow(): Flow<List<Tag>> = tagDao.queryAll().map { tags ->
        tags.groupBy { canonicalTagName(it.tag) }.values.map { group ->
            val canonical = canonicalTagName(group.first().tag)
            val preferred = group.firstOrNull { it.tag == canonical } ?: group.first()
            if (group.size == 1) {
                preferred
            } else {
                preferred.copy(
                    tag = canonical,
                    isCollected = group.any { it.isCollected },
                    count = group.maxOf { it.count },
                )
            }
        }
    }

    /** 标签规范名：统一为单个前导 #（无标签占位保持空字符串）。 */
    private fun canonicalTagName(raw: String): String {
        val base = raw.trim().trimStart('#').trim().trim('/')
        return if (base.isBlank()) "" else "#$base"
    }

    /**
     * 根治同名重复标签：把「碎碎记」「##碎碎记」「 #碎碎记 」等变体
     * 全部合并到规范名「#碎碎记」一条记录。
     *
     * - 笔记关联先迁移到规范名，同一笔记已有关联的重复关联直接删除，不丢笔记；
     * - 置顶状态取任一变体的置顶，创建时间取最早、更新时间取最晚；
     * - 合并后按实际关联的未删除笔记数重算计数，计数为 0 的标签行删除
     *   （与删笔记时的既有语义一致，回收站恢复时会按正文重建）。
     *
     * 幂等：没有重复时不做任何写入。启动时调用一次，导入/同步恢复带回
     * 的重复标签也会在下次启动被合并。
     */
    fun mergeDuplicateTags() {
        database.runInTransaction {
            val groups = tagDao.queryAllTagList().groupBy { canonicalTagName(it.tag) }
            groups.forEach { (canonical, tags) ->
                if (tags.size == 1 && tags.first().tag == canonical) return@forEach

                val existing = tags.firstOrNull { it.tag == canonical }
                val merged = Tag(
                    tag = canonical,
                    createTime = tags.minOf { it.createTime },
                    updateTime = tags.maxOf { it.updateTime },
                    isCollected = tags.any { it.isCollected },
                    isDeleted = tags.all { it.isDeleted },
                    isCityTag = tags.all { it.isCityTag },
                    count = existing?.count ?: tags.maxOf { it.count },
                )
                if (existing == null) {
                    tagDao.insert(merged)
                } else {
                    tagDao.update(merged)
                }

                tags.filter { it.tag != canonical }.forEach { old ->
                    // 先把关联迁到规范名；目标关联已存在的行被 IGNORE 保留下来，
                    // 随后整批删除，避免删标签行时级联误删已迁移的关联
                    noteTagCrossRefDao.updateCrossRefTag(old.tag, canonical)
                    noteTagCrossRefDao.deleteCrossRefsByTag(old.tag)
                    tagDao.delete(old)
                }

                recountAndCleanupTags(listOf(canonical))
            }
        }
    }

    fun updateTag(tag: Tag) {
        tagDao.update(tag)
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

        database.runInTransaction {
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
            if (mapping.isEmpty()) return@runInTransaction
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
        }
    }

    /**
     * 仅更新单条笔记正文并按新正文重建标签关联与计数。
     * 用 noteDao.update 而非 insert(REPLACE)，避免级联删除该笔记的评论/提醒等关联数据。
     */
    @Query("")
    @Transaction
    fun updateNoteContent(note: Note, newContent: String) {
        val oldTagNames = noteTagCrossRefDao.queryTagNamesByNoteId(note.noteId)
        note.content = newContent
        note.updateTime = System.currentTimeMillis()
        noteDao.update(note)
        noteTagCrossRefDao.deleteCrossRefsByNoteId(note.noteId)
        val newTags = TopicUtils.getTopicListByString(newContent)
        if (newTags.isEmpty()) {
            val tempTag = Tag(tag = "")
            tagDao.insertOrUpdate(tempTag)
            noteTagCrossRefDao.insertNoteTagCrossRef(NoteTagCrossRef(noteId = note.noteId, tag = ""))
            recountAndCleanupTags(oldTagNames + "")
        } else {
            newTags.forEach {
                tagDao.insertOrUpdate(it)
                noteTagCrossRefDao.insertNoteTagCrossRef(NoteTagCrossRef(noteId = note.noteId, tag = it.tag))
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
    @Query("")
    @Transaction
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
                noteTagCrossRefDao.queryNoteIdsByTag("#$base") +
                    noteDao.queryNotesContaining(base).map { it.noteId }
            }
            .toMutableSet()

        val total = affectedIds.size.coerceAtLeast(1)
        val touchedTags = mutableSetOf<String>()
        affectedIds.forEachIndexed { index, noteId ->
            val note = noteDao.queryAnyById(noteId) ?: return@forEachIndexed
            val oldTagNames = noteTagCrossRefDao.queryTagNamesByNoteId(noteId)
            val newContent = replaceTagTokensByMap(note.content, normalized)
            if (newContent != note.content) {
                note.content = newContent
                note.updateTime = System.currentTimeMillis()
                noteDao.update(note)
                noteTagCrossRefDao.deleteCrossRefsByNoteId(noteId)
                val newTags = TopicUtils.getTopicListByString(newContent)
                if (newTags.isEmpty()) {
                    val tempTag = Tag(tag = "")
                    tagDao.insertOrUpdate(tempTag)
                    noteTagCrossRefDao.insertNoteTagCrossRef(NoteTagCrossRef(noteId = noteId, tag = ""))
                    touchedTags += ""
                } else {
                    newTags.forEach { t ->
                        tagDao.insertOrUpdate(t)
                        noteTagCrossRefDao.insertNoteTagCrossRef(NoteTagCrossRef(noteId = noteId, tag = t.tag))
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
    @Query("")
    @Transaction
    fun remapOrphanTagCrossRefs(mapping: Map<String, String>) {
        mapping.forEach { (oldBase, newBase) ->
            val oldName = if (oldBase.startsWith("#")) oldBase else "#$oldBase"
            val newName = if (newBase.startsWith("#")) newBase else "#$newBase"
            noteTagCrossRefDao.updateCrossRefTag(oldName, newName)
            tagDao.queryAllTagList()
                .filter { it.tag.startsWith("$oldName/") }
                .forEach { child ->
                    noteTagCrossRefDao.updateCrossRefTag(child.tag, newName + child.tag.removePrefix(oldName))
                }
            noteTagCrossRefDao.deleteCrossRefsByTag(oldName)
        }
    }

    /** 单遍按映射替换正文中的 #标签 token，并迁移命中的子标签路径。 */
    private fun replaceTagTokensByMap(text: String, mapping: Map<String, String>): String {
        val matcher = TopicUtils.pattern.matcher(text)
        val builder = StringBuffer()
        var changed = false
        while (matcher.find()) {
            val token = matcher.group()
            val stripped = token.removePrefix("#")
            val replacement = when {
                mapping.containsKey(stripped) -> "#${mapping[stripped]}"
                else -> mapping.entries.firstOrNull { (old, _) -> stripped.startsWith("$old/") }
                    ?.let { (old, new) -> "#$new${stripped.removePrefix(old)}" }
            }
            if (replacement != null && replacement != token) {
                changed = true
                matcher.appendReplacement(builder, Matcher.quoteReplacement(replacement))
            } else {
                matcher.appendReplacement(builder, Matcher.quoteReplacement(token))
            }
        }
        if (!changed) return text
        matcher.appendTail(builder)
        return builder.toString()
    }

    /**
     * 删除标签（含子标签）：从所有笔记正文中移除对应标签，笔记本身保留。
     */
    fun deleteTag(tagName: String) {
        val base = tagName.removePrefix("#").trim().trim('/')
        if (base.isBlank()) return

        database.runInTransaction {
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
        }
    }

    /**
     * 置顶 / 取消置顶标签。置顶状态复用 Tag.isCollected 字段。
     */
    fun setTagPinned(tagName: String, pinned: Boolean) {
        val tag = tagDao.getByName(canonicalTagName(tagName)) ?: return
        if (tag.isCollected == pinned) return
        tag.isCollected = pinned
        tagDao.update(tag)
    }

    /**
     * 仅替换正文中匹配 [oldBase] 的标签 token，保留子标签路径与其它文本。
     */
    private fun replaceTagTokens(text: String, oldBase: String, newBase: String): String {
        val matcher = TopicUtils.pattern.matcher(text)
        val builder = StringBuffer()
        var changed = false
        while (matcher.find()) {
            val token = matcher.group()
            val stripped = token.removePrefix("#")
            val replacement = if (stripped == oldBase || stripped.startsWith("$oldBase/")) {
                changed = true
                "#$newBase${stripped.removePrefix(oldBase)}"
            } else {
                token
            }
            matcher.appendReplacement(builder, Matcher.quoteReplacement(replacement))
        }
        if (!changed) return text
        matcher.appendTail(builder)
        return builder.toString()
    }

    /**
     * 从正文中移除匹配 [base] 的标签 token（含子标签）。
     */
    private fun removeTagTokens(text: String, base: String): String {
        val matcher = TopicUtils.pattern.matcher(text)
        val builder = StringBuffer()
        var changed = false
        while (matcher.find()) {
            val token = matcher.group()
            val stripped = token.removePrefix("#")
            if (stripped == base || stripped.startsWith("$base/")) {
                changed = true
                matcher.appendReplacement(builder, "")
            } else {
                matcher.appendReplacement(builder, Matcher.quoteReplacement(token))
            }
        }
        if (!changed) return text
        matcher.appendTail(builder)
        return builder.toString()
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

    fun queryAllNoteShowBeanList(): List<NoteShowBean> = tagNoteDao.getAllNoteWithTagList()

    fun countNoteListWithByTag(tagName: String): Int {
        return tagNoteDao.countNoteListWithByTag(canonicalTagName(tagName))
    }

    fun getNoteListWithByTag(tagName: String): Flow<List<NoteShowBean>> {
        return tagNoteDao.getNoteListWithByTag(canonicalTagName(tagName))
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

    /** 保存笔记并返回 noteId（新建时为自增 id），供聊天式首页追踪刚发送的卡（本地模式分诊）。 */
    @Query("")
    @Transaction
    fun insertOrUpdate(card: Note): Long {
        val tagList = TopicUtils.getTopicListByString(card.content)
        // REPLACE 插入会让 Room 删除旧笔记行并级联删除旧标签关联，先记录旧标签用于修正计数
        val oldTagNames = if (card.noteId == 0L) emptyList() else noteTagCrossRefDao.queryTagNamesByNoteId(card.noteId)
//        if (card.locationInfo.isNullOrBlank()) {
//            val pair = CityRegexUtils.getCityByString(card.content.trim())
//            card.locationInfo = pair?.second
//            if (card.locationInfo != null) {
//                card.content = pair?.first ?: ""
//            }
//        }
        val isNewNote = card.noteId == 0L
        val noteId = noteDao.insert(card)
        if (tagList.isEmpty()) {
            val tempTag = Tag(tag = "")
            tagDao.insertOrUpdate(tempTag)
            noteTagCrossRefDao.insertNoteTagCrossRef(NoteTagCrossRef(noteId = noteId, tag = tempTag.tag))
            // 双流程：只有新建笔记才静默打标签，编辑/收藏旧笔记不被打扰
            if (isNewNote) autoTagIfNeeded(noteId)
        } else {
            tagList.forEach {
                tagDao.insertOrUpdate(it)
                noteTagCrossRefDao.insertNoteTagCrossRef(NoteTagCrossRef(noteId = noteId, tag = it.tag))
            }
        }
        recountAndCleanupTags(oldTagNames + tagList.map { it.tag } + (if (tagList.isEmpty()) listOf("") else emptyList()))
        return noteId
    }

    /**
     * 聊天双流程之 AI 不打断模式（一切为了快速记录）：
     * 已开启薪火且所选 AI 通道已填 Key 时，新建的无标签笔记由 AI 静默
     * 补一个不超过 4 字、贴合内容、优先复用现有标签的标签，直接写进
     * 正文最后一行，不弹分诊卡、不出单独 chip，用户无感知。
     * AI 失败静默降级本地规则直接打标签（同样不弹卡）。
     * 本地模式（没开薪火、没配 Key 或手动切到本地）这里什么都不做：聊天页出分诊建议卡，
     * 由用户选几个加几个。已有标签（用户自己打的）不重复打。
     * 语音笔记无正文（未转文字）时 body 为空直接跳过，有配文/转写文本则照常打。
     * 不阻塞保存主流程。
     */
    private fun autoTagIfNeeded(noteId: Long) {
        autoTagScope.launch {
            runCatching {
                // 手动切到本地模式（false）时不静默打标签，走聊天页分诊卡；
                // 未选过（null）保持旧行为：薪火+Key 即 AI 模式
                val aiMode = SharedPreferencesUtils.proActivated.first() &&
                    SharedPreferencesUtils.aiChannelReadyNow() &&
                    SharedPreferencesUtils.chatAiModeSelected.first() != false
                if (!aiMode) return@launch
                val fresh = noteDao.queryAnyById(noteId) ?: return@launch
                if (fresh.isDeleted) return@launch
                if (TopicUtils.getTopicListByString(fresh.content).isNotEmpty()) return@launch
                val body = LocalTagOptimizer.stripTags(fresh.content)
                if (body.isBlank()) return@launch
                val existing = queryAllTagList().map { it.tag.removePrefix("#").trim() }.filter { it.isNotBlank() }
                val tag = runCatching { autoTagAi.suggestTag(body, existing) }.getOrNull()
                    ?: LocalTagOptimizer.generateFromBody(body, existing).first
                val short = tag.trim().removePrefix("#").trim('/').take(4)
                if (short.isBlank()) return@launch
                val latest = noteDao.queryAnyById(noteId) ?: return@launch
                if (TopicUtils.getTopicListByString(latest.content).isNotEmpty()) return@launch
                // AI 标签加在最后一行，紧跟正文换行，不空行、不挤在正文开头
                updateNoteContent(latest, "${latest.content.trim()}\n#$short")
            }
        }
    }

    /**
     * 批量标签修正专用：按正文重建单条笔记的标签关联，但不逐条 recount。
     * [fixTagAll] 会在所有笔记处理完后统一重算一次标签计数，避免 O(笔记x标签) 的重复查询。
     */
    @Query("")
    @Transaction
    fun rebuildTagsForNote(card: Note) {
        val tagList = TopicUtils.getTopicListByString(card.content)
        val noteId = noteDao.insert(card)
        if (tagList.isEmpty()) {
            val tempTag = Tag(tag = "")
            tagDao.insertOrUpdate(tempTag)
            noteTagCrossRefDao.insertNoteTagCrossRef(NoteTagCrossRef(noteId = noteId, tag = tempTag.tag))
        } else {
            tagList.forEach {
                tagDao.insertOrUpdate(it)
                noteTagCrossRefDao.insertNoteTagCrossRef(NoteTagCrossRef(noteId = noteId, tag = it.tag))
            }
        }
    }

    /** 一次性重建全库标签：先按正文重建每条笔记的关联，再统一重算计数并清理 0 计数标签。 */
    @Query("")
    @Transaction
    fun fixTagAll(notes: List<Note>, onProgress: (Float) -> Unit = {}) {
        // 先合并同名重复标签（带 # / 不带 # 两条记录），再按正文重建关联
        mergeDuplicateTags()
        val total = notes.size.coerceAtLeast(1)
        notes.forEachIndexed { index, note ->
            rebuildTagsForNote(note)
            onProgress((index + 1).toFloat() / total * 0.9f)
        }
        // 统一重算一次：修正计数并删除 count=0 的标签
        queryAllTagList().forEach { tag ->
            val liveCount = tagNoteDao.countNoteListWithByTag(tag.tag)
            if (liveCount <= 0) {
                tagDao.delete(tag)
            } else if (tag.count != liveCount) {
                tag.count = liveCount
                tagDao.update(tag)
            }
        }
        onProgress(1f)
    }

    /**
     * Inserts a note together with an explicit tag list, merging tags detected in
     * the content. Used by imports so that tags stored outside the content
     * (for example the HTML backup's `data-tags` attribute) survive a round trip.
     */
    @Query("")
    @Transaction
    fun insertWithExplicitTags(card: Note, explicitTags: List<Tag>) {
        // REPLACE 插入会级联删除旧标签关联，先记录旧标签用于修正计数
        val oldTagNames = if (card.noteId == 0L) emptyList() else noteTagCrossRefDao.queryTagNamesByNoteId(card.noteId)
        val noteId = noteDao.insert(card)
        // 导入的显式标签可能不带 #（如 HTML data-tags、S3 tags），统一补齐前导 #，
        // 否则会与正文解析出的同名标签在库里形成两条记录、卡片上重复显示。
        val normalizedExplicitTags = explicitTags.mapNotNull { tag ->
            val name = canonicalTagName(tag.tag)
            if (name.isBlank()) null else tag.copy(tag = name)
        }
        val allTags = (TopicUtils.getTopicListByString(card.content) + normalizedExplicitTags)
            .filter { it.tag.isNotBlank() }
            .distinctBy { it.tag }
        if (allTags.isEmpty()) {
            val tempTag = Tag(tag = "")
            tagDao.insertOrUpdate(tempTag)
            noteTagCrossRefDao.insertNoteTagCrossRef(NoteTagCrossRef(noteId = noteId, tag = tempTag.tag))
        } else {
            allTags.forEach {
                tagDao.insertOrUpdate(it)
                noteTagCrossRefDao.insertNoteTagCrossRef(NoteTagCrossRef(noteId = noteId, tag = it.tag))
            }
        }
        recountAndCleanupTags(oldTagNames + allTags.map { it.tag } + (if (allTags.isEmpty()) listOf("") else emptyList()))
    }

    fun queryDeletedMemosFlow(): Flow<List<NoteShowBean>> = tagNoteDao.getDeletedNotes()

    /**
     * Moves a note to the recycle bin without dropping its tag relations, so that
     * the note can be restored afterwards. If a tag's live note count drops to 0
     * the tag row is deleted; a later restore rebuilds it from the note content.
     */
    @Query("")
    @Transaction
    fun deleteNote(card: Note, tags: List<Tag>) {
        card.isDeleted = true
        card.updateTime = System.currentTimeMillis()
        noteDao.update(card)
        recountAndCleanupTags(tags.map { it.tag })
    }

    /**
     * Restores a note from the recycle bin and rebuilds any tag rows (and cross
     * references) that were deleted while the note was in the trash.
     */
    @Query("")
    @Transaction
    fun restoreNote(card: Note) {
        card.isDeleted = false
        card.updateTime = System.currentTimeMillis()
        noteDao.update(card)
        val tagNames = (noteTagCrossRefDao.queryTagNamesByNoteId(card.noteId) +
                TopicUtils.getTopicListByString(card.content).map { it.tag })
            // 历史关联可能不带 # 或带多个 #，统一规范名，避免恢复时再补一条同名重复关联
            .map { canonicalTagName(it) }
            .filter { it.isNotBlank() }
            .distinct()
        // 先补齐被级联删除的标签行，否则关联记录会因外键约束插入失败
        tagNames.forEach { tagName ->
            if (tagDao.getByName(tagName) == null) {
                tagDao.insert(Tag(tag = tagName))
            }
        }
        tagNames.forEach { tagName ->
            noteTagCrossRefDao.insertNoteTagCrossRef(NoteTagCrossRef(noteId = card.noteId, tag = tagName))
        }
        recountAndCleanupTags(tagNames)
    }

    @Query("")
    @Transaction
    fun deleteNotePermanently(card: Note, tags: List<Tag>) {
        noteDao.delete(card)
        tags.forEach {
            noteTagCrossRefDao.deleteCrossRef(NoteTagCrossRef(noteId = card.noteId, tag = it.tag))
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
            val oldTag = tagDao.getByName(tagName) ?: return@forEach
            val liveCount = tagNoteDao.countNoteListWithByTag(tagName)
            if (liveCount <= 0) {
                tagDao.delete(oldTag)
            } else if (oldTag.count != liveCount) {
                oldTag.count = liveCount
                tagDao.update(oldTag)
            }
        }
    }

    /**
     * 重建全库标签计数，并把计数为 0 的标签删掉，用于手动修复数据。
     */
    fun recountAllTagsAndCleanup() {
        mergeDuplicateTags()
        queryAllTagList().forEach { tag ->
            recountAndCleanupTags(listOf(tag.tag))
        }
    }

    /**
     * 删除不再被任何笔记引用的附件文件，避免留下孤儿文件。
     */
    fun deleteUnreferencedAttachmentFiles(attachments: Collection<Attachment>) {
        if (attachments.isEmpty()) return
        val referencedPaths = noteDao.queryAllData()
            .asSequence()
            .flatMap { it.attachments.asSequence() }
            .map { it.path }
            .toSet()
        attachments
            .filter { it.path.isNotBlank() && it.path !in referencedPaths }
            .forEach { deleteAttachmentFile(it.path) }
    }

    @Query("")
    @Transaction
    fun emptyRecycleBin(cards: List<NoteShowBean>) {
        cards.forEach { bean ->
            deleteNotePermanently(bean.note, bean.tagList)
        }
    }

    fun queryNoteById(noteId: Int): Note = noteDao.queryById(noteId)

    fun getNoteShowBeanById(noteId: Long): NoteShowBean? = tagNoteDao.getNoteShowBeanById(noteId)

    fun getNoteShowBeanByIdFlow(noteId: Long): Flow<NoteShowBean?> = tagNoteDao.getNoteShowBeanByIdFlow(noteId)

    fun getNotesOnSelectedDate(selectedDate: String): List<NoteShowBean> = tagNoteDao.getNoteShowOnDate(selectedDate)

    suspend fun getAllDistinctYears(): List<String> {
        return tagNoteDao.getAllDistinctYears()
    }

    fun getNotesByYear(year: String): Flow<List<NoteShowBean>> = tagNoteDao.getNotesByYear(year)

    fun getNotesByCreateTimeRange(startTime: Long, endTime: Long): Flow<List<NoteShowBean>> = tagNoteDao.getNotesByCreateTimeRange(startTime, endTime)


    fun getAllLocationInfo(): Flow<List<String>> = noteDao.getAllLocationInfo()

    fun getNotesByLocationInfo(targetInfo: String): Flow<List<NoteShowBean>> = noteDao.getNotesByLocationInfo(targetInfo)

    fun clearLocationInfo(locationInfo: String) {
        noteDao.clearLocationInfo(locationInfo)
    }

    fun getCommentsByParentId(parentNoteId: Long): Flow<List<NoteShowBean>> = tagNoteDao.getCommentsByParentId(parentNoteId)

}