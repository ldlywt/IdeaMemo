package com.ldlywt.note.ui.page.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.ai.skill.AiSkillService
import com.ldlywt.note.ai.skill.AiSkillStore
import com.ldlywt.note.ai.skill.MemoryItem
import com.ldlywt.note.bean.Note
import com.ldlywt.note.ui.page.LocalMemosState
import com.ldlywt.note.ui.page.LocalMemosViewModel
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.utils.toast
import com.moriafly.salt.ui.SaltTheme
import dev.jeziellago.compose.markdowntext.MarkdownText
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * 09 主题脉络 · 成文：本地聚类主题线 → 时间线/转折引用/未决问题 →
 * 合并/拆分（移出）/改名 → 编成带引用草稿进编辑页，或存为脉络卡。
 */
@Composable
fun AiThemeThreadsPage(navController: NavHostController) {
    val notes = LocalMemosState.current.notes
    val memosViewModel = LocalMemosViewModel.current
    val scope = rememberCoroutineScope()
    val palette = LocalAppPalette.current
    var version by remember { mutableStateOf(0) }
    val threads = remember(notes, version) { AiSkillService.themeThreads(notes) }
    var expandedKey by remember { mutableStateOf<String?>(null) }
    var narrative by remember { mutableStateOf<AiSkillService.ThreadNarrative?>(null) }
    var draft by remember { mutableStateOf<String?>(null) }
    var toneIndex by remember { mutableStateOf(0) }
    var lengthIndex by remember { mutableStateOf(0) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var renameText by remember { mutableStateOf("") }
    val savedLabel = stringResource(R.string.ai_skill_saved_note)
    val tones = listOf(
        stringResource(R.string.ai_skill_thread_tone_calm),
        stringResource(R.string.ai_skill_thread_tone_warm),
        stringResource(R.string.ai_skill_thread_tone_sharp),
    )

    AiSkillScaffold(
        navController = navController,
        title = stringResource(R.string.ai_skill_thread_title),
        subtitle = stringResource(R.string.ai_skill_thread_sub),
        help = AiHelpKind.Threads,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 34.dp),
        ) {
            if (threads.isEmpty()) {
                AiDesignCard {
                    Text(
                        text = stringResource(R.string.ai_skill_thread_empty),
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        color = SaltTheme.colors.subText,
                    )
                }
            }
            threads.forEach { thread ->
                val expanded = expandedKey == thread.key
                val span = if (thread.cards.isEmpty()) "" else {
                    val fmt = SimpleDateFormat("yyyy-MM", Locale.getDefault())
                    fmt.format(thread.cards.first().note.createTime) + " → " +
                        fmt.format(thread.cards.last().note.createTime)
                }
                AiDesignCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().clickable {
                            expandedKey = if (expanded) null else thread.key
                            narrative = null; draft = null; error = null
                            renameText = thread.name
                        },
                    ) {
                        Text(
                            text = thread.name,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = SaltTheme.colors.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(
                                R.string.ai_skill_thread_cards, thread.cards.size, span,
                            ),
                            fontSize = 12.5.sp,
                            color = SaltTheme.colors.subText,
                            modifier = Modifier.padding(top = 3.dp),
                        )
                    }
                    if (expanded) {
                        AiSkillSectionTitle(stringResource(R.string.ai_skill_thread_timeline))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            thread.cards.take(12).forEachIndexed { index, bean ->
                                Column {
                                    AiCitationCard(index + 1, bean) {
                                        navController.navigate(
                                            Screen.MemoPreview(bean.note.noteId),
                                        )
                                    }
                                    Text(
                                        text = stringResource(
                                            R.string.ai_skill_thread_split_out,
                                        ),
                                        fontSize = 12.sp,
                                        color = SaltTheme.colors.subText,
                                        modifier = Modifier
                                            .padding(start = 34.dp, top = 4.dp)
                                            .clickable {
                                                AiSkillStore.excludeFromThread(
                                                    thread.key, bean.note.noteId,
                                                )
                                                version++
                                            },
                                    )
                                }
                            }
                        }
                        // 改名 / 合并
                        AiSkillSectionTitle(stringResource(R.string.ai_skill_thread_rename))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = renameText,
                                onValueChange = { renameText = it },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                singleLine = true,
                            )
                            AiDesignGhostButton(
                                text = stringResource(R.string.ai_skill_thread_rename),
                                modifier = Modifier.width(90.dp),
                                enabled = renameText.isNotBlank(),
                            ) {
                                AiSkillStore.saveThreadRename(
                                    thread.key, renameText.trim().take(30),
                                )
                                version++
                            }
                        }
                        val others = threads.filter { it.key != thread.key }
                        if (others.isNotEmpty()) {
                            AiSkillSectionTitle(stringResource(R.string.ai_skill_thread_merge))
                            AiSkillChips(
                                labels = others.map { it.name },
                                selected = emptySet(),
                            ) { index ->
                                AiSkillStore.saveThreadMerge(thread.key, others[index].key)
                                expandedKey = others[index].key
                                version++
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        if (loading) {
                            AiSkillLoading()
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AiDesignPrimaryButton(
                                    text = stringResource(R.string.ai_skill_thread_generate),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    loading = true; error = null
                                    scope.launch {
                                        runCatching {
                                            AiSkillService.threadNarrative(thread)
                                        }.onSuccess { narrative = it }
                                            .onFailure { e -> error = e.message ?: e.toString() }
                                        loading = false
                                    }
                                }
                                AiDesignGhostButton(
                                    text = stringResource(R.string.ai_skill_thread_save_card),
                                    modifier = Modifier.weight(0.9f),
                                ) {
                                    val body = buildString {
                                        append(thread.name).append("\n\n")
                                        thread.cards.forEach { bean ->
                                            append("- [").append(bean.note.noteId).append("] ")
                                                .append(
                                                    bean.note.content
                                                        .replace("\n", " ").take(80),
                                                ).append("\n")
                                        }
                                        append("\n#AI")
                                    }
                                    memosViewModel.insertOrUpdate(Note(content = body))
                                    toast(savedLabel)
                                }
                            }
                        }
                        if (error != null) {
                            Spacer(modifier = Modifier.height(12.dp))
                            AiSkillError(error!!) { error = null }
                        }
                        val result = narrative
                        if (result != null) {
                            if (result.turningPoints.isNotEmpty()) {
                                AiSkillSectionTitle(
                                    stringResource(R.string.ai_skill_thread_turning),
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    result.turningPoints.forEachIndexed { index, (id, note) ->
                                        thread.cards.firstOrNull { it.note.noteId == id }
                                            ?.let { bean ->
                                                AiCitationCard(index + 1, bean, note = note) {
                                                    navController.navigate(
                                                        Screen.MemoPreview(id),
                                                    )
                                                }
                                            }
                                    }
                                }
                            }
                            if (result.openQuestions.isNotEmpty()) {
                                AiSkillSectionTitle(
                                    stringResource(R.string.ai_skill_thread_open_q),
                                )
                                AiSuggestionCard {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        result.openQuestions.forEach { question ->
                                            Text(
                                                text = question,
                                                fontSize = 14.sp,
                                                lineHeight = 21.sp,
                                                color = SaltTheme.colors.text,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        // 编成文章：语气/长度 → 草稿 → 存为笔记进编辑
                        AiSkillSectionTitle(stringResource(R.string.ai_skill_thread_compose))
                        AiSkillChips(
                            labels = tones,
                            selected = setOf(toneIndex),
                        ) { toneIndex = it }
                        Spacer(modifier = Modifier.height(8.dp))
                        AiSkillChips(
                            labels = listOf(
                                stringResource(R.string.ai_skill_thread_length_short),
                                stringResource(R.string.ai_skill_thread_length_long),
                            ),
                            selected = setOf(lengthIndex),
                        ) { lengthIndex = it }
                        Spacer(modifier = Modifier.height(12.dp))
                        if (!loading) {
                            AiDesignPrimaryButton(
                                text = stringResource(R.string.ai_skill_thread_compose),
                            ) {
                                loading = true; error = null
                                scope.launch {
                                    runCatching {
                                        AiSkillService.composeThreadArticle(
                                            thread, tones[toneIndex], lengthIndex == 1,
                                        )
                                    }.onSuccess { draft = it }
                                        .onFailure { e -> error = e.message ?: e.toString() }
                                    loading = false
                                }
                            }
                        }
                        val article = draft
                        if (article != null) {
                            AiSkillSectionTitle(stringResource(R.string.ai_skill_thread_draft))
                            AiDesignCard {
                                // 成文草稿是 Markdown 原文，用现有渲染组件展示，不露源码
                                MarkdownText(
                                    markdown = article,
                                    disableLinkMovementMethod = true,
                                    style = SaltTheme.textStyles.paragraph.copy(
                                        fontSize = 14.5.sp,
                                        lineHeight = 24.sp,
                                        color = SaltTheme.colors.text,
                                    ),
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            AiDesignPrimaryButton(
                                text = stringResource(R.string.ai_skill_thread_open_editor),
                            ) {
                                memosViewModel.insertChatNote(
                                    Note(content = article + "\n\n#AI"),
                                ) { noteId ->
                                    navController.navigate(Screen.InputDetail(noteId))
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

/**
 * 10 记忆档案：默认关，开启说明存什么/存哪；候选逐条确认入档；
 * 分组偏好/人物/项目/忌讳逐条可改可删；暂停/一键清空/导出；只存本机。
 */
@Composable
fun AiMemoryProfilePage(navController: NavHostController) {
    val notes = LocalMemosState.current.notes
    val scope = rememberCoroutineScope()
    val palette = LocalAppPalette.current
    val clipboard = LocalClipboardManager.current
    var enabled by remember { mutableStateOf(AiSkillStore.memoryEnabled()) }
    var paused by remember { mutableStateOf(AiSkillStore.memoryPaused()) }
    var version by remember { mutableStateOf(0) }
    val items = remember(version) { AiSkillStore.memoryItems() }
    var kindIndex by remember { mutableStateOf(0) }
    var newText by remember { mutableStateOf("") }
    var editingId by remember { mutableStateOf<String?>(null) }
    var editText by remember { mutableStateOf("") }
    var candidates by remember {
        mutableStateOf<List<AiSkillService.MemoryCandidate>>(emptyList())
    }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val clearedLabel = stringResource(R.string.ai_skill_memory_cleared)
    val copiedLabel = stringResource(R.string.ai_skill_studio_copied)
    val kinds = listOf("preference", "person", "project", "taboo")
    val kindLabels = listOf(
        stringResource(R.string.ai_skill_memory_kind_preference),
        stringResource(R.string.ai_skill_memory_kind_person),
        stringResource(R.string.ai_skill_memory_kind_project),
        stringResource(R.string.ai_skill_memory_kind_taboo),
    )

    AiSkillScaffold(
        navController = navController,
        title = stringResource(R.string.ai_skill_memory_title),
        subtitle = stringResource(R.string.ai_skill_memory_sub),
        help = AiHelpKind.Memory,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 34.dp),
        ) {
            AiDesignCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.ai_skill_memory_enable),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = SaltTheme.colors.text,
                        )
                        Text(
                            text = stringResource(R.string.ai_skill_memory_enable_desc),
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp,
                            color = SaltTheme.colors.subText,
                            modifier = Modifier.padding(top = 3.dp),
                        )
                    }
                    Switch(
                        checked = enabled,
                        onCheckedChange = {
                            enabled = it
                            AiSkillStore.setMemoryEnabled(it)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = palette.onStrong,
                            checkedTrackColor = palette.primary,
                        ),
                    )
                }
                if (enabled) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.ai_skill_memory_pause),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = SaltTheme.colors.text,
                            )
                            Text(
                                text = stringResource(R.string.ai_skill_memory_pause_desc),
                                fontSize = 12.sp,
                                color = SaltTheme.colors.subText,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                        Switch(
                            checked = paused,
                            onCheckedChange = {
                                paused = it
                                AiSkillStore.setMemoryPaused(it)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = palette.onStrong,
                                checkedTrackColor = palette.primary,
                            ),
                        )
                    }
                    Text(
                        text = stringResource(R.string.ai_skill_memory_call_note),
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = SaltTheme.colors.subText,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
            }

            if (enabled) {
                Spacer(modifier = Modifier.height(14.dp))
                if (loading) {
                    AiSkillLoading()
                } else {
                    AiDesignPrimaryButton(
                        text = stringResource(R.string.ai_skill_memory_candidates),
                    ) {
                        loading = true; error = null
                        val recent = notes.sortedByDescending { it.note.createTime }.take(30)
                        scope.launch {
                            runCatching { AiSkillService.memoryCandidates(recent) }
                                .onSuccess { candidates = it }
                                .onFailure { e -> error = e.message ?: e.toString() }
                            loading = false
                        }
                    }
                }
                if (error != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    AiSkillError(error!!) { error = null }
                }
                if (candidates.isNotEmpty()) {
                    AiSkillSectionTitle(
                        stringResource(R.string.ai_skill_memory_candidate_title),
                    )
                    candidates.forEach { candidate ->
                        AiSuggestionCard {
                            Text(
                                text = kindLabels[kinds.indexOf(candidate.kind).coerceAtLeast(0)],
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.primary,
                            )
                            Text(
                                text = candidate.text,
                                fontSize = 14.5.sp,
                                lineHeight = 21.sp,
                                color = SaltTheme.colors.text,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                            if (candidate.sourceRef.isNotBlank()) {
                                Text(
                                    text = stringResource(
                                        R.string.ai_skill_memory_source, candidate.sourceRef,
                                    ),
                                    fontSize = 12.sp,
                                    color = SaltTheme.colors.subText,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AiDesignPrimaryButton(
                                    text = stringResource(R.string.ai_skill_memory_accept),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    AiSkillStore.saveMemoryItems(
                                        AiSkillStore.memoryItems() + MemoryItem(
                                            id = "mem-" + System.currentTimeMillis(),
                                            kind = candidate.kind,
                                            text = candidate.text,
                                            sourceRef = candidate.sourceRef,
                                        ),
                                    )
                                    candidates = candidates - candidate
                                    version++
                                }
                                AiDesignGhostButton(
                                    text = stringResource(R.string.ai_skill_memory_reject),
                                    modifier = Modifier.weight(0.8f),
                                ) {
                                    candidates = candidates - candidate
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }
            }

            // 分组展示，逐条改/删
            if (items.isEmpty()) {
                AiSkillSectionTitle(stringResource(R.string.ai_skill_memory_empty))
            }
            kinds.forEachIndexed { kindIdx, kind ->
                val group = items.filter { it.kind == kind }
                if (group.isEmpty()) return@forEachIndexed
                AiSkillSectionTitle(kindLabels[kindIdx])
                AiDesignCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        group.forEach { item ->
                            Column {
                                if (editingId == item.id) {
                                    OutlinedTextField(
                                        value = editText,
                                        onValueChange = { editText = it },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp),
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        AiDesignPrimaryButton(
                                            text = stringResource(
                                                R.string.ai_skill_studio_save,
                                            ),
                                            modifier = Modifier.weight(1f),
                                            enabled = editText.isNotBlank(),
                                        ) {
                                            AiSkillStore.saveMemoryItems(
                                                AiSkillStore.memoryItems().map {
                                                    if (it.id == item.id) {
                                                        it.copy(text = editText.trim())
                                                    } else it
                                                },
                                            )
                                            editingId = null
                                            version++
                                        }
                                        AiDesignGhostButton(
                                            text = stringResource(
                                                R.string.ai_skill_triage_ignore,
                                            ),
                                            modifier = Modifier.weight(0.8f),
                                        ) { editingId = null }
                                    }
                                } else {
                                    Text(
                                        text = item.text,
                                        fontSize = 14.5.sp,
                                        lineHeight = 21.sp,
                                        color = SaltTheme.colors.text,
                                    )
                                    val source = buildString {
                                        append(
                                            SimpleDateFormat(
                                                "yyyy-MM-dd", Locale.getDefault(),
                                            ).format(item.createdAt),
                                        )
                                        if (item.sourceRef.isNotBlank()) {
                                            append(" · ").append(item.sourceRef)
                                        }
                                    }
                                    Text(
                                        text = stringResource(
                                            R.string.ai_skill_memory_source, source,
                                        ),
                                        fontSize = 12.sp,
                                        color = SaltTheme.colors.subText,
                                        modifier = Modifier.padding(top = 2.dp),
                                    )
                                    Row(
                                        modifier = Modifier.padding(top = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.ai_skill_studio_edit),
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.primary,
                                            modifier = Modifier.clickable {
                                                editingId = item.id
                                                editText = item.text
                                            },
                                        )
                                        Text(
                                            text = stringResource(R.string.delete),
                                            fontSize = 12.5.sp,
                                            color = SaltTheme.colors.subText,
                                            modifier = Modifier.clickable {
                                                AiSkillStore.saveMemoryItems(
                                                    AiSkillStore.memoryItems()
                                                        .filter { it.id != item.id },
                                                )
                                                version++
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 手动添加
            AiSkillSectionTitle(stringResource(R.string.ai_skill_memory_add))
            AiSkillChips(labels = kindLabels, selected = setOf(kindIndex)) {
                kindIndex = it
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = newText,
                onValueChange = { newText = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.ai_skill_memory_add_hint),
                        color = SaltTheme.colors.subText,
                        fontSize = 13.5.sp,
                    )
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 70.dp),
                shape = RoundedCornerShape(16.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            AiDesignGhostButton(
                text = stringResource(R.string.ai_skill_memory_add),
                enabled = newText.isNotBlank(),
            ) {
                AiSkillStore.saveMemoryItems(
                    AiSkillStore.memoryItems() + MemoryItem(
                        id = "mem-" + System.currentTimeMillis(),
                        kind = kinds[kindIndex],
                        text = newText.trim().take(200),
                        sourceRef = "manual",
                    ),
                )
                newText = ""
                if (!enabled) {
                    enabled = true
                    AiSkillStore.setMemoryEnabled(true)
                }
                version++
            }
            if (items.isNotEmpty()) {
                Spacer(modifier = Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AiDesignGhostButton(
                        text = stringResource(R.string.ai_skill_memory_export),
                        modifier = Modifier.weight(1f),
                    ) {
                        val json = items.joinToString(
                            prefix = "[", postfix = "]", separator = ",",
                        ) { item ->
                            "{\"kind\":\"${item.kind}\",\"text\":\"" +
                                item.text.replace("\\", "\\\\").replace("\"", "\\\"") +
                                "\",\"sourceRef\":\"${item.sourceRef}\"}"
                        }
                        clipboard.setText(AnnotatedString(json))
                        toast(copiedLabel)
                    }
                    AiDesignGhostButton(
                        text = stringResource(R.string.ai_skill_memory_clear),
                        modifier = Modifier.weight(1f),
                    ) {
                        AiSkillStore.saveMemoryItems(emptyList())
                        version++
                        toast(clearedLabel)
                    }
                }
            }
        }
    }
}
