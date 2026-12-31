package com.ldlywt.note.ui.page.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.ai.skill.AiSkillService
import com.ldlywt.note.ai.skill.AiSkillStore
import com.ldlywt.note.ai.skill.LocalRetrieval
import com.ldlywt.note.ai.skill.displaySkillTag
import com.ldlywt.note.ai.skill.normalizeTagBase
import com.ldlywt.note.bean.Note
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.ui.page.LocalMemosState
import com.ldlywt.note.ui.page.LocalMemosViewModel
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.utils.toast
import com.moriafly.salt.ui.SaltTheme
import dev.jeziellago.compose.markdowntext.MarkdownText
import kotlinx.coroutines.launch

/**
 * 04 语义找一找：本地混合召回（全文+标签+时间，含 OCR 索引）Top 12 →
 * 发送预览确认 → 带引用回答逐段挂引用卡；找不到明说 + 最接近 3 张；
 * 无 Key 降级本地关键词召回并明示；智谱向量重排默认关、单独开启。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiSemanticSearchPage(navController: NavHostController) {
    val notes = LocalMemosState.current.notes
    val memosViewModel = LocalMemosViewModel.current
    val scope = rememberCoroutineScope()
    val palette = LocalAppPalette.current
    var question by remember { mutableStateOf("") }
    var scopeIndex by remember { mutableStateOf(0) } // 0全部 1近30天 2近一年 3+标签
    var recalled by remember { mutableStateOf<List<NoteShowBean>>(emptyList()) }
    var previewing by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var answer by remember { mutableStateOf<AiSkillService.SemanticAnswer?>(null) }
    var keyReady by remember { mutableStateOf<Boolean?>(null) }
    var vectorOn by remember { mutableStateOf(AiSkillStore.semanticVectorEnabled()) }
    var vectorUsed by remember { mutableStateOf(false) }
    var vectorError by remember { mutableStateOf<String?>(null) }
    val savedLabel = stringResource(R.string.ai_skill_saved_note)
    val topTags = remember(notes) {
        notes.flatMap { it.tagList }.map { normalizeTagBase(it.tag) }
            .filter { it.isNotBlank() }.groupingBy { it }.eachCount()
            .entries.sortedByDescending { it.value }.take(6).map { it.key }
    }

    LaunchedEffect(Unit) { keyReady = AiSkillService.channelReady() }

    fun scopedNotes(): List<NoteShowBean> {
        val now = System.currentTimeMillis()
        return when {
            scopeIndex == 1 -> notes.filter { now - it.note.createTime <= 30L * 86_400_000 }
            scopeIndex == 2 -> notes.filter { now - it.note.createTime <= 365L * 86_400_000 }
            scopeIndex >= 3 -> {
                val tag = topTags.getOrNull(scopeIndex - 3) ?: return notes
                notes.filter { bean ->
                    bean.tagList.any { normalizeTagBase(it.tag) == tag }
                }
            }
            else -> notes
        }
    }

    fun recall() {
        val q = question.trim()
        if (q.isBlank()) return
        answer = null; error = null; vectorUsed = false; vectorError = null
        val results = LocalRetrieval.search(
            query = q,
            notes = scopedNotes(),
            ocrTexts = AiSkillStore.ocrTexts(),
            limit = 12,
        )
        recalled = results.map { it.bean }
        previewing = true
        if (vectorOn && recalled.size > 1) {
            loading = true
            scope.launch {
                runCatching { AiSkillService.vectorRerank(q, recalled) }
                    .onSuccess { reranked ->
                        recalled = reranked
                        vectorUsed = true
                    }
                    .onFailure { e -> vectorError = e.message }
                loading = false
            }
        }
    }

    AiSkillScaffold(
        navController = navController,
        title = stringResource(R.string.ai_skill_semantic_title),
        subtitle = stringResource(R.string.ai_skill_semantic_sub),
        help = AiHelpKind.Semantic,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 34.dp),
        ) {
            if (keyReady == false) {
                AiDesignCard {
                    Text(
                        text = stringResource(R.string.ai_skill_local_mode),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = SaltTheme.colors.text,
                    )
                    Text(
                        text = stringResource(R.string.ai_skill_semantic_local_banner),
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                        color = SaltTheme.colors.subText,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    AiDesignGhostButton(text = stringResource(R.string.ai_hub_key_action)) {
                        navController.navigate(Screen.AiSettings) { launchSingleTop = true }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
            OutlinedTextField(
                value = question,
                onValueChange = { question = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.ai_skill_semantic_hint),
                        color = SaltTheme.colors.subText,
                        fontSize = 14.sp,
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                minLines = 2,
            )
            Spacer(modifier = Modifier.height(10.dp))
            val scopeLabels = listOf(
                stringResource(R.string.ai_skill_semantic_scope_all),
                stringResource(R.string.ai_skill_semantic_scope_30),
                stringResource(R.string.ai_skill_semantic_scope_year),
            ) + topTags.map { displaySkillTag(it) }
            AiSkillChips(
                labels = scopeLabels,
                selected = setOf(scopeIndex),
            ) { scopeIndex = it }
            Spacer(modifier = Modifier.height(12.dp))
            AiDesignPrimaryButton(
                text = stringResource(R.string.ai_skill_semantic_ask),
                enabled = question.isNotBlank() && !loading,
            ) { recall() }

            // 向量重排：付费明示、默认关
            Spacer(modifier = Modifier.height(14.dp))
            AiDesignCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.ai_skill_semantic_vector),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = SaltTheme.colors.text,
                        )
                        Text(
                            text = stringResource(R.string.ai_skill_semantic_vector_desc),
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = SaltTheme.colors.subText,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    Switch(
                        checked = vectorOn,
                        onCheckedChange = {
                            vectorOn = it
                            AiSkillStore.setSemanticVectorEnabled(it)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = palette.onStrong,
                            checkedTrackColor = palette.primary,
                        ),
                    )
                }
                if (vectorUsed) {
                    Text(
                        text = stringResource(R.string.ai_skill_semantic_vector_used),
                        fontSize = 12.sp,
                        color = palette.primary,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
                if (vectorError != null) {
                    Text(
                        text = vectorError!!,
                        fontSize = 12.sp,
                        color = SaltTheme.colors.subText,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }

            if (loading) AiSkillLoading()

            if (previewing && !loading) {
                if (recalled.isEmpty()) {
                    AiSkillSectionTitle(stringResource(R.string.ai_skill_not_found))
                    Text(
                        text = stringResource(R.string.ai_skill_empty_notes),
                        fontSize = 13.5.sp,
                        color = SaltTheme.colors.subText,
                    )
                } else if (answer == null) {
                    AiSkillSectionTitle(
                        stringResource(R.string.ai_skill_send_preview) + " · " +
                            stringResource(R.string.ai_skill_send_preview_notes, recalled.size),
                    )
                    Text(
                        text = stringResource(R.string.ai_skill_semantic_preview),
                        fontSize = 12.5.sp,
                        color = SaltTheme.colors.subText,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        recalled.forEachIndexed { index, bean ->
                            AiCitationCard(index + 1, bean) {
                                navController.navigate(Screen.MemoPreview(bean.note.noteId))
                            }
                        }
                    }
                    if (keyReady == true) {
                        Spacer(modifier = Modifier.height(14.dp))
                        AiDesignPrimaryButton(
                            text = stringResource(R.string.ai_skill_semantic_generate),
                        ) {
                            loading = true; error = null
                            scope.launch {
                                runCatching {
                                    AiSkillService.semanticAnswer(question.trim(), recalled)
                                }.onSuccess { answer = it }
                                    .onFailure { e -> error = e.message ?: e.toString() }
                                loading = false
                            }
                        }
                    }
                    if (error != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        AiSkillError(error!!) { error = null }
                    }
                }
            }

            val result = answer
            if (result != null) {
                AiSkillSectionTitle(stringResource(R.string.ai_skill_answer_title))
                if (result.notFound) {
                    AiDesignCard {
                        Text(
                            text = stringResource(R.string.ai_skill_not_found),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = SaltTheme.colors.text,
                        )
                    }
                    AiSkillSectionTitle(stringResource(R.string.ai_skill_closest))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        result.closestIds.mapNotNull { id ->
                            recalled.firstOrNull { it.note.noteId == id }
                        }.forEachIndexed { index, bean ->
                            AiCitationCard(index + 1, bean) {
                                navController.navigate(Screen.MemoPreview(bean.note.noteId))
                            }
                        }
                    }
                } else {
                    val byId = recalled.associateBy { it.note.noteId }
                    result.segments.forEach { segment ->
                        AiSuggestionCard {
                            // AI 回答可能带 Markdown 记号，用现有渲染组件展示，不露源码
                            MarkdownText(
                                markdown = segment.text,
                                disableLinkMovementMethod = true,
                                style = SaltTheme.textStyles.paragraph.copy(
                                    fontSize = 14.5.sp,
                                    lineHeight = 24.sp,
                                    color = SaltTheme.colors.text,
                                ),
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                segment.citationIds.mapNotNull { byId[it] }
                                    .forEachIndexed { index, bean ->
                                        AiCitationCard(index + 1, bean) {
                                            navController.navigate(
                                                Screen.MemoPreview(bean.note.noteId),
                                            )
                                        }
                                    }
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    AiDesignGhostButton(text = stringResource(R.string.ai_skill_save_as_note)) {
                        val body = buildString {
                            append(question.trim()).append("\n\n")
                            result.segments.forEach { segment ->
                                append(segment.text).append("\n")
                                segment.citationIds.forEach { id ->
                                    byId[id]?.let { bean ->
                                        append("> [").append(id).append("] ")
                                            .append(bean.note.content.replace("\n", " ").take(80))
                                            .append("\n")
                                    }
                                }
                                append("\n")
                            }
                            append("#AI")
                        }
                        memosViewModel.insertOrUpdate(Note(content = body))
                        toast(savedLabel)
                    }
                }
            }
        }
    }
}

/**
 * 05 相关笔记：详情底部最多 3 条，关系标注 + 理由，引用可点；
 * 建立关联（双向固定）/ 不相关（降权隐藏）；无相关整块隐藏。
 */
@Composable
fun RelatedNotesSection(
    bean: NoteShowBean,
    allNotes: List<NoteShowBean>,
    onOpenNote: (Long) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val palette = LocalAppPalette.current
    var dismissedVersion by remember(bean.note.noteId) { mutableStateOf(0) }
    var pinsVersion by remember(bean.note.noteId) { mutableStateOf(0) }
    val candidates = remember(bean.note.noteId, allNotes, dismissedVersion, pinsVersion) {
        val pins = AiSkillStore.relatedPins()[bean.note.noteId].orEmpty()
        val pinnedBeans = pins.mapNotNull { id -> allNotes.firstOrNull { it.note.noteId == id } }
        // 多取候选再去重：库里可能有同内容多条（重复导入），
        // 去重后不足 3 条就只显示实际条数，不拿重复笔记凑数。
        val similar = LocalRetrieval.similarTo(
            target = bean,
            notes = allNotes,
            ocrTexts = AiSkillStore.ocrTexts(),
            limit = 12,
            excludePairs = AiSkillStore.relatedDismissed(),
        ).filter { it.score >= 12.0 || it.sharedTags.isNotEmpty() }
        val similarIds = similar.map { it.bean.note.noteId }.toSet()
        val pinnedScored = pinnedBeans.filter { it.note.noteId !in similarIds }.map { pinned ->
            LocalRetrieval.Scored(
                bean = pinned,
                score = 999.0,
                sharedTags = pinned.tagList.map { normalizeTagBase(it.tag) }
                    .filter { tag ->
                        bean.tagList.any { normalizeTagBase(it.tag) == tag }
                    },
            )
        }
        // 去重：同一 noteId、或标题+正文归一化后完全相同，只保留第一条
        // （已关联优先，其次分数高者）；最多 3 条，有几条显示几条。
        val seenIds = mutableSetOf<Long>()
        val seenTexts = mutableSetOf<String>()
        (pinnedScored + similar).filter { scored ->
            val note = scored.bean.note
            if (!seenIds.add(note.noteId)) return@filter false
            val textKey = listOf(note.noteTitle.orEmpty(), note.content)
                .joinToString("\n").trim().lowercase()
                .replace(Regex("\\s+"), " ")
            textKey.isEmpty() || seenTexts.add(textKey)
        }.take(3)
    }
    var labels by remember(bean.note.noteId) {
        mutableStateOf<Map<Long, AiSkillService.RelatedLabel>>(emptyMap())
    }
    LaunchedEffect(bean.note.noteId, candidates.map { it.bean.note.noteId }) {
        if (candidates.isNotEmpty()) {
            labels = AiSkillService.relatedLabels(bean, candidates)
        }
    }
    if (candidates.isEmpty()) return
    val pins = AiSkillStore.relatedPins()[bean.note.noteId].orEmpty().toSet()

    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
        Text(
            text = stringResource(R.string.ai_skill_related_title),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = SaltTheme.colors.text,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            candidates.forEachIndexed { index, scored ->
                val candidate = scored.bean
                val label = labels[candidate.note.noteId]
                    ?: AiSkillService.localRelatedLabel(
                        bean, candidate, scored.sharedTags, scored.score,
                    )
                val relationLabel = stringResource(
                    when (label.relation) {
                        "follow_up" -> R.string.ai_skill_related_follow_up
                        "opposite" -> R.string.ai_skill_related_opposite
                        "same_thing" -> R.string.ai_skill_related_same_thing
                        else -> R.string.ai_skill_related_same_topic
                    },
                )
                val reason = when {
                    label.reason.isNotBlank() -> label.reason
                    scored.sharedTags.isNotEmpty() -> stringResource(
                        R.string.ai_skill_related_reason_tags,
                        scored.sharedTags.joinToString(" ") { displaySkillTag(it) },
                    )
                    else -> stringResource(R.string.ai_skill_related_reason_similar)
                }
                Column {
                    AiCitationCard(
                        index = index + 1,
                        bean = candidate,
                        note = "$relationLabel · $reason",
                    ) { onOpenNote(candidate.note.noteId) }
                    Row(
                        modifier = Modifier.padding(start = 34.dp, top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        val pinned = candidate.note.noteId in pins
                        Text(
                            text = stringResource(
                                if (pinned) R.string.ai_skill_related_unpin
                                else R.string.ai_skill_related_pin,
                            ),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primary,
                            modifier = Modifier.clickable {
                                AiSkillStore.setRelatedPin(
                                    bean.note.noteId, candidate.note.noteId, !pinned,
                                )
                                pinsVersion++
                            },
                        )
                        if (pinned) {
                            Text(
                                text = stringResource(R.string.ai_skill_related_pinned),
                                fontSize = 12.sp,
                                color = SaltTheme.colors.subText,
                            )
                        }
                        Text(
                            text = stringResource(R.string.ai_skill_related_dismiss),
                            fontSize = 12.sp,
                            color = SaltTheme.colors.subText,
                            modifier = Modifier.clickable {
                                AiSkillStore.dismissRelated(
                                    bean.note.noteId, candidate.note.noteId,
                                )
                                dismissedVersion++
                            },
                        )
                    }
                }
            }
        }
    }
}
