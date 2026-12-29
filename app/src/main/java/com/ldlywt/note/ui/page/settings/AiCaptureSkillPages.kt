package com.ldlywt.note.ui.page.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.ldlywt.note.R
import com.ldlywt.note.ai.skill.AiSkillId
import com.ldlywt.note.ai.skill.AiSkillService
import com.ldlywt.note.ai.skill.AiSkillStore
import com.ldlywt.note.ai.skill.ImageCardResult
import com.ldlywt.note.ai.skill.TriageMeta
import com.ldlywt.note.ai.skill.TriageSuggestion
import com.ldlywt.note.ai.skill.TriageType
import com.ldlywt.note.ai.skill.UndoEntry
import com.ldlywt.note.ai.skill.displaySkillTag
import com.ldlywt.note.ai.skill.normalizeTagBase
import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.bean.Note
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.ui.page.LocalMemosState
import com.ldlywt.note.ui.page.LocalMemosViewModel
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.utils.toast
import com.moriafly.salt.ui.SaltTheme
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Locale

@Composable
internal fun triageTypeLabel(type: TriageType): String = stringResource(
    when (type) {
        TriageType.IDEA -> R.string.ai_skill_type_idea
        TriageType.TODO -> R.string.ai_skill_type_todo
        TriageType.DIARY -> R.string.ai_skill_type_diary
        TriageType.QUOTE -> R.string.ai_skill_type_quote
        TriageType.QUESTION -> R.string.ai_skill_type_question
    },
)

/**
 * 01 速记分诊建议行：发送落库后非阻塞出现（气泡下方）。
 * 就这样一键采纳 / 逐项点选 chip / 合并到旧卡 / 忽略（当天同类不再推）；
 * confidence<0.6 不预选；采纳进撤销日志并可当场撤销；失败静默降级本地规则。
 * 未开启薪火不出现（不打扰记录）；无 Key 用本地规则并明示。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TriageSuggestionRow(
    bean: NoteShowBean,
    allNotes: List<NoteShowBean>,
    existingTags: List<String>,
    onOpenNote: (Long) -> Unit,
) {
    val memosViewModel = LocalMemosViewModel.current
    val scope = rememberCoroutineScope()
    val palette = LocalAppPalette.current
    var suggestion by remember(bean.note.noteId) { mutableStateOf<TriageSuggestion?>(null) }
    var hidden by remember(bean.note.noteId) { mutableStateOf(false) }
    var selected by remember(bean.note.noteId) { mutableStateOf<Set<Int>>(emptySet()) }
    var doneText by remember(bean.note.noteId) { mutableStateOf<String?>(null) }
    var undoAction by remember(bean.note.noteId) { mutableStateOf<(() -> Unit)?>(null) }
    val doneLabel = stringResource(R.string.ai_skill_triage_done)
    val undoneLabel = stringResource(R.string.ai_skill_undone)

    LaunchedEffect(bean.note.noteId) {
        if (bean.note.content.isBlank()) { hidden = true; return@LaunchedEffect }
        if (!AiSkillService.proActivated()) { hidden = true; return@LaunchedEffect }
        if (AiSkillStore.triageMeta().containsKey(bean.note.noteId)) {
            hidden = true; return@LaunchedEffect
        }
        val local = AiSkillService.localTriage(bean.note.content, existingTags)
        if (AiSkillStore.isTriageDismissedToday(local.type, LocalDate.now().toString())) {
            hidden = true; return@LaunchedEffect
        }
        val result = runCatching {
            AiSkillService.triage(bean, allNotes, existingTags)
        }.getOrElse { local }
        if (AiSkillStore.isTriageDismissedToday(result.type, LocalDate.now().toString())) {
            hidden = true; return@LaunchedEffect
        }
        suggestion = result
        // chip 顺序：0=类型，1=日期（有才有），其后标签；低置信不预选
        val chipCount = 1 + (if (result.dueAt != null) 1 else 0) + result.tags.size
        selected = if (result.confidence >= 0.6f) (0 until chipCount).toSet() else emptySet()
    }

    if (hidden) return
    val result = suggestion ?: return

    Column(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
        if (doneText != null) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(palette.soft)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = doneText!!,
                    fontSize = 12.5.sp,
                    color = palette.primary,
                    fontWeight = FontWeight.Medium,
                )
                if (undoAction != null) {
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.ai_skill_undo),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.primary,
                        modifier = Modifier.clickable {
                            undoAction?.invoke()
                            undoAction = null
                            doneText = undoneLabel
                        },
                    )
                }
            }
            return@Column
        }

        // 紧凑版：不复用 AiDesignCard(20dp内边距)/56dp大按钮，聊天流里只占一小块
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(aiCardColor())
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.ai_skill_triage_title),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = SaltTheme.colors.text,
                )
                val hint = when {
                    result.confidence < 0.6f ->
                        stringResource(R.string.ai_skill_triage_low_conf)
                    result.fromLocalRules ->
                        stringResource(R.string.ai_skill_triage_local)
                    else -> null
                }
                if (hint != null) {
                    Text(
                        text = hint,
                        fontSize = 11.sp,
                        color = SaltTheme.colors.subText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(start = 8.dp),
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(SaltTheme.colors.background)
                        .clickable {
                            AiSkillStore.dismissTriageToday(
                                result.type, LocalDate.now().toString(),
                            )
                            hidden = true
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.close),
                        tint = SaltTheme.colors.subText,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
            val dueLabel = result.dueAt?.let {
                stringResource(
                    R.string.ai_skill_triage_due,
                    SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(it),
                )
            }
            val chipLabels = buildList {
                add(triageTypeLabel(result.type))
                if (dueLabel != null) add(dueLabel)
                result.tags.forEach { add(displaySkillTag(it)) }
            }
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                chipLabels.forEachIndexed { index, label ->
                    val on = index in selected
                    Text(
                        text = label,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (on) palette.onStrong else SaltTheme.colors.text,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (on) palette.strong else palette.track)
                            .clickable {
                                selected =
                                    if (index in selected) selected - index else selected + index
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            val candidate = result.mergeCandidateId?.let { id ->
                allNotes.firstOrNull { it.note.noteId == id }
            }
            if (candidate != null) {
                Text(
                    text = stringResource(R.string.ai_skill_triage_duplicate) + "：" +
                        candidate.note.content.replace("\n", " ").take(40),
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    color = SaltTheme.colors.subText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .clickable { onOpenNote(candidate.note.noteId) },
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TriageCompactButton(
                    text = stringResource(R.string.ai_skill_triage_accept),
                    modifier = Modifier.weight(1f),
                    primary = true,
                    enabled = selected.isNotEmpty(),
                ) {
                    val before = bean.note.content
                    val tagStart = 1 + if (result.dueAt != null) 1 else 0
                    val chosenTags = result.tags.filterIndexed { i, _ -> (tagStart + i) in selected }
                    val missingTags = chosenTags.map { normalizeTagBase(it) }
                        .filter { base ->
                            base.isNotBlank() &&
                                !before.contains("#$base") && !before.contains("##$base")
                        }
                    if (missingTags.isNotEmpty()) {
                        val suffix = missingTags.joinToString(" ") { "#$it" }
                        memosViewModel.insertOrUpdate(
                            bean.note.copy(
                                content = if (before.isBlank()) suffix else "$before\n$suffix",
                                updateTime = System.currentTimeMillis(),
                            ),
                        )
                    }
                    val typeChosen = 0 in selected
                    val dueChosen = result.dueAt != null && 1 in selected
                    if (typeChosen || dueChosen) {
                        AiSkillStore.saveTriageMeta(
                            bean.note.noteId,
                            TriageMeta(
                                type = if (typeChosen) result.type.name else TriageType.IDEA.name,
                                dueAt = if (dueChosen) result.dueAt else null,
                            ),
                        )
                    }
                    AiSkillStore.addUndo(
                        UndoEntry(AiSkillId.CAPTURE_TRIAGE.slug, bean.note.noteId, before, "triage"),
                    )
                    undoAction = {
                        memosViewModel.insertOrUpdate(
                            bean.note.copy(content = before, updateTime = System.currentTimeMillis()),
                        )
                        AiSkillStore.removeTriageMeta(bean.note.noteId)
                    }
                    doneText = doneLabel
                }
                if (candidate != null) {
                    TriageCompactButton(
                        text = stringResource(R.string.ai_skill_triage_merge),
                        modifier = Modifier.weight(1.25f),
                    ) {
                        val original = bean.note
                        memosViewModel.insertChatNote(
                            Note(content = original.content, parentNoteId = candidate.note.noteId),
                        ) { followupId ->
                            scope.launch {
                                memosViewModel.moveNoteToTrash(original)
                                undoAction = {
                                    scope.launch {
                                        memosViewModel.restoreNote(original)
                                        memosViewModel.moveNoteToTrash(Note(noteId = followupId))
                                    }
                                }
                                doneText = doneLabel
                            }
                        }
                    }
                }
                TriageCompactButton(
                    text = stringResource(R.string.ai_skill_triage_ignore),
                    modifier = Modifier.weight(0.75f),
                ) {
                    AiSkillStore.dismissTriageToday(result.type, LocalDate.now().toString())
                    hidden = true
                }
            }
        }
    }
}

/** 分诊紧凑按钮：38dp 高、13sp，避免聊天流里三颗大胶囊占屏。 */
@Composable
private fun TriageCompactButton(
    text: String,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val palette = LocalAppPalette.current
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                when {
                    primary && enabled -> palette.strong
                    primary -> palette.strong.copy(alpha = 0.45f)
                    else -> SaltTheme.colors.background
                },
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (primary) palette.onStrong else SaltTheme.colors.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * 03 截图识卡页：选图预览 → 手动识别（发送范围可见、付费明示）→
 * 摘要/待办/日期/金额/链接/标签逐项点选确认；OCR 全文只进搜索索引不改正文；
 * 采纳 / 只存文字 / 忽略，采纳可撤销。DeepSeek 不支持视觉时明确提示。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiImageCardPage(navController: NavHostController, noteId: Long) {
    val notes = LocalMemosState.current.notes
    val memosViewModel = LocalMemosViewModel.current
    val scope = rememberCoroutineScope()
    val bean = notes.firstOrNull { it.note.noteId == noteId }
    val images = bean?.note?.attachments?.filter { it.type == Attachment.Type.IMAGE }.orEmpty()
    var imageIndex by remember(noteId) { mutableStateOf(0) }
    var loading by remember(noteId) { mutableStateOf(false) }
    var error by remember(noteId) { mutableStateOf<String?>(null) }
    var result by remember(noteId) { mutableStateOf<ImageCardResult?>(null) }
    var selected by remember(noteId) { mutableStateOf<Set<String>>(emptySet()) }
    var applied by remember(noteId) { mutableStateOf(false) }
    var undoAction by remember(noteId) { mutableStateOf<(() -> Unit)?>(null) }
    val savedLabel = stringResource(R.string.ai_skill_image_saved)
    val appliedLabel = stringResource(R.string.ai_skill_image_applied)
    val undoneLabel = stringResource(R.string.ai_skill_undone)

    AiSkillScaffold(
        navController = navController,
        title = stringResource(R.string.ai_skill_image_title),
        subtitle = stringResource(R.string.ai_skill_image_sub),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 34.dp),
        ) {
            if (bean == null || images.isEmpty()) {
                AiDesignCard {
                    Text(
                        text = stringResource(R.string.ai_skill_image_no_text),
                        fontSize = 14.sp,
                        color = SaltTheme.colors.subText,
                    )
                }
                return@Column
            }
            val image = images[imageIndex.coerceIn(0, images.lastIndex)]
            AsyncImage(
                model = image.path,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(SaltTheme.colors.subBackground),
            )
            if (images.size > 1) {
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    images.forEachIndexed { index, _ ->
                        val palette = LocalAppPalette.current
                        Text(
                            text = (index + 1).toString(),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (index == imageIndex) palette.onStrong else palette.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (index == imageIndex) palette.primary else palette.soft)
                                .clickable {
                                    imageIndex = index
                                    result = null; error = null; applied = false
                                }
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            AiDesignCard {
                Text(
                    text = stringResource(R.string.ai_skill_send_preview),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = SaltTheme.colors.text,
                )
                Text(
                    text = stringResource(R.string.ai_skill_image_preview_will_send),
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    color = SaltTheme.colors.subText,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            Spacer(modifier = Modifier.height(14.dp))

            when {
                loading -> AiSkillLoading(stringResource(R.string.ai_skill_image_recognizing))
                error != null -> {
                    AiDesignCard {
                        Text(
                            text = stringResource(R.string.ai_skill_image_failed),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = SaltTheme.colors.text,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        AiSkillError(error!!) { error = null }
                        Spacer(modifier = Modifier.height(10.dp))
                        AiDesignGhostButton(text = stringResource(R.string.ai_settings_title)) {
                            navController.navigate(Screen.AiSettings) { launchSingleTop = true }
                        }
                    }
                }
                result == null -> {
                    AiDesignPrimaryButton(text = stringResource(R.string.ai_skill_image_start)) {
                        loading = true; error = null
                        val existingTags = notes.flatMap { it.tagList }
                            .map { normalizeTagBase(it.tag) }.filter { it.isNotBlank() }.distinct()
                        scope.launch {
                            runCatching {
                                AiSkillService.recognizeImageCard(image.path, existingTags)
                            }.onSuccess { recognized ->
                                result = recognized
                                selected = buildSet {
                                    if (recognized.summary.isNotBlank()) add("summary")
                                    recognized.todos.indices.forEach { add("todo:$it") }
                                    recognized.tags.indices.forEach { add("tag:$it") }
                                }
                            }.onFailure { e ->
                                error = e.message ?: e.toString()
                            }
                            loading = false
                        }
                    }
                }
                else -> {
                    val recognized = result!!
                    if (recognized.ocrText.isBlank() && recognized.summary.isBlank()) {
                        AiDesignCard {
                            Text(
                                text = stringResource(R.string.ai_skill_image_no_text),
                                fontSize = 14.sp,
                                color = SaltTheme.colors.subText,
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    fun toggle(key: String) {
                        selected = if (key in selected) selected - key else selected + key
                    }
                    if (recognized.summary.isNotBlank()) {
                        AiSkillSectionTitle(stringResource(R.string.ai_skill_image_summary))
                        AiSkillChips(
                            labels = listOf(recognized.summary),
                            selected = if ("summary" in selected) setOf(0) else emptySet(),
                        ) { toggle("summary") }
                    }
                    ImageChipGroup(R.string.ai_skill_image_todos, "todo", recognized.todos, selected) { toggle(it) }
                    ImageChipGroup(R.string.ai_skill_image_dates, "date", recognized.dates, selected) { toggle(it) }
                    ImageChipGroup(R.string.ai_skill_image_amounts, "amount", recognized.amounts, selected) { toggle(it) }
                    ImageChipGroup(R.string.ai_skill_image_links, "link", recognized.links, selected) { toggle(it) }
                    ImageChipGroup(
                        R.string.ai_skill_tags, "tag",
                        recognized.tags.map { displaySkillTag(it) },
                        selected,
                    ) { toggle(it) }
                    if (recognized.ocrText.isNotBlank()) {
                        AiSkillSectionTitle(stringResource(R.string.ai_skill_image_ocr_text))
                        AiDesignCard {
                            Text(
                                text = recognized.ocrText,
                                fontSize = 13.5.sp,
                                lineHeight = 20.sp,
                                color = SaltTheme.colors.text,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                    if (applied) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = appliedLabel,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = LocalAppPalette.current.primary,
                                modifier = Modifier.weight(1f),
                            )
                            if (undoAction != null) {
                                AiDesignGhostButton(
                                    text = stringResource(R.string.ai_skill_undo),
                                    modifier = Modifier.width(110.dp),
                                ) {
                                    undoAction?.invoke()
                                    undoAction = null
                                    applied = false
                                    toast(undoneLabel)
                                }
                            }
                        }
                    } else {
                        AiDesignPrimaryButton(text = stringResource(R.string.ai_skill_image_accept)) {
                            val before = bean.note.content
                            val lines = buildList {
                                if ("summary" in selected && recognized.summary.isNotBlank()) {
                                    add(recognized.summary)
                                }
                                recognized.todos.forEachIndexed { i, todo ->
                                    if ("todo:$i" in selected) add("- [ ] $todo")
                                }
                                recognized.dates.forEachIndexed { i, date ->
                                    if ("date:$i" in selected) add(date)
                                }
                                recognized.amounts.forEachIndexed { i, amount ->
                                    if ("amount:$i" in selected) add(amount)
                                }
                                recognized.links.forEachIndexed { i, link ->
                                    if ("link:$i" in selected) add(link)
                                }
                                val chosenTags = recognized.tags.filterIndexed { i, _ ->
                                    "tag:$i" in selected
                                }.map { normalizeTagBase(it) }
                                    .filter { it.isNotBlank() && !before.contains("#$it") }
                                if (chosenTags.isNotEmpty()) {
                                    add(chosenTags.joinToString(" ") { "#$it" })
                                }
                            }
                            if (lines.isNotEmpty()) {
                                memosViewModel.insertOrUpdate(
                                    bean.note.copy(
                                        content = (before + "\n" + lines.joinToString("\n")).trim(),
                                        updateTime = System.currentTimeMillis(),
                                    ),
                                )
                            }
                            // OCR 全文只进搜索索引，不改正文
                            AiSkillStore.saveOcrText(noteId, recognized.ocrText)
                            AiSkillStore.addUndo(
                                UndoEntry(AiSkillId.IMAGE_TO_CARD.slug, noteId, before, "image"),
                            )
                            undoAction = {
                                memosViewModel.insertOrUpdate(
                                    bean.note.copy(
                                        content = before,
                                        updateTime = System.currentTimeMillis(),
                                    ),
                                )
                                AiSkillStore.saveOcrText(noteId, "")
                            }
                            applied = true
                            toast(appliedLabel)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AiDesignGhostButton(
                                text = stringResource(R.string.ai_skill_image_text_only),
                                modifier = Modifier.weight(1f),
                            ) {
                                AiSkillStore.saveOcrText(noteId, recognized.ocrText)
                                applied = true
                                undoAction = { AiSkillStore.saveOcrText(noteId, "") }
                                toast(savedLabel)
                            }
                            AiDesignGhostButton(
                                text = stringResource(R.string.ai_skill_triage_ignore),
                                modifier = Modifier.weight(1f),
                            ) {
                                navController.debouncedPopBackStack()
                            }
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun ImageChipGroup(
    titleRes: Int,
    prefix: String,
    items: List<String>,
    selected: Set<String>,
    onToggle: (String) -> Unit,
) {
    if (items.isEmpty()) return
    AiSkillSectionTitle(stringResource(titleRes))
    AiSkillChips(
        labels = items,
        selected = items.indices.filter { "$prefix:$it" in selected }.toSet(),
    ) { onToggle("$prefix:$it") }
}
