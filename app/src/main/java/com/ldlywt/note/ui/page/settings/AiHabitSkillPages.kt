package com.ldlywt.note.ui.page.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.LinearProgressIndicator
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
import com.ldlywt.note.ai.skill.CustomSkill
import com.ldlywt.note.ai.skill.displaySkillTag
import com.ldlywt.note.ai.skill.normalizeTagBase
import com.ldlywt.note.bean.Note
import com.ldlywt.note.ui.page.LocalMemosState
import com.ldlywt.note.ui.page.LocalMemosViewModel
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.utils.toast
import com.moriafly.salt.ui.SaltTheme
import dev.jeziellago.compose.markdowntext.MarkdownText
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * 07 每日回声：本地排期 3 卡（那年今日/复习/近主题）依次呈现，
 * AI 一卡一问（无 Key 模板问题），回复生成新卡并关联旧卡；
 * 跳过/少推这类进排期权重；连续天数与完成记录存本机；通知默认关。
 */
@Composable
fun AiDailyEchoPage(navController: NavHostController) {
    val notes = LocalMemosState.current.notes
    val memosViewModel = LocalMemosViewModel.current
    val palette = LocalAppPalette.current
    val templates = listOf(
        stringResource(R.string.ai_skill_echo_template_q1),
        stringResource(R.string.ai_skill_echo_template_q2),
        stringResource(R.string.ai_skill_echo_template_q3),
    )
    var picks by remember { mutableStateOf<List<AiSkillService.EchoPick>>(emptyList()) }
    var index by remember { mutableStateOf(0) }
    var reply by remember { mutableStateOf("") }
    var showReply by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var notifyOn by remember { mutableStateOf(AiSkillStore.echoState().notifyEnabled) }
    val today = remember { LocalDate.now().toString() }
    var streak by remember { mutableStateOf(AiSkillStore.echoState().streak) }

    LaunchedEffect(notes.size) {
        if (picks.isNotEmpty()) return@LaunchedEffect
        val local = AiSkillService.echoPicks(notes)
        picks = AiSkillService.echoQuestions(local, templates)
        loading = false
        if (picks.isNotEmpty()) {
            val state = AiSkillStore.echoState()
            val shown = state.shownByDate.toMutableMap()
            shown[today] = picks.map { it.bean.note.noteId }
            AiSkillStore.saveEchoState(
                state.copy(
                    lastDate = today,
                    shownByDate = shown.entries
                        .sortedByDescending { it.key }.take(30)
                        .associate { it.key to it.value },
                ),
            )
        }
    }

    fun finishIfDone(nextIndex: Int) {
        index = nextIndex
        reply = ""
        showReply = false
        if (nextIndex >= picks.size && picks.isNotEmpty()) {
            val state = AiSkillStore.echoState()
            if (today !in state.completedDates) {
                val yesterday = LocalDate.now().minusDays(1).toString()
                val newStreak = if (yesterday in state.completedDates) state.streak + 1 else 1
                streak = newStreak
                AiSkillStore.saveEchoState(
                    state.copy(
                        streak = newStreak,
                        completedDates = (state.completedDates + today).takeLast(90),
                    ),
                )
            }
        }
    }

    AiSkillScaffold(
        navController = navController,
        title = stringResource(R.string.ai_skill_echo_title),
        subtitle = stringResource(R.string.ai_skill_echo_sub),
        help = AiHelpKind.Echo,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 34.dp),
        ) {
            when {
                loading -> AiSkillLoading()
                picks.isEmpty() -> AiDesignCard {
                    Text(
                        text = stringResource(R.string.ai_skill_empty_notes),
                        fontSize = 14.sp,
                        color = SaltTheme.colors.subText,
                    )
                }
                index >= picks.size -> {
                    AiDesignCard {
                        Text(
                            text = stringResource(R.string.ai_skill_echo_done),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = SaltTheme.colors.text,
                        )
                        Text(
                            text = stringResource(
                                R.string.ai_skill_echo_progress,
                                streak.coerceAtLeast(1), picks.size, picks.size,
                            ),
                            fontSize = 13.sp,
                            color = SaltTheme.colors.subText,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
                else -> {
                    val pick = picks[index]
                    Text(
                        text = stringResource(
                            R.string.ai_skill_echo_progress,
                            streak.coerceAtLeast(1), index + 1, picks.size,
                        ),
                        fontSize = 12.5.sp,
                        color = SaltTheme.colors.subText,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { (index + 1).toFloat() / picks.size },
                        modifier = Modifier.fillMaxWidth().height(6.dp)
                            .clip(RoundedCornerShape(6.dp)),
                        color = palette.primary,
                        trackColor = palette.track,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    AiDesignCard {
                        Text(
                            text = stringResource(
                                when (pick.reason) {
                                    "on_this_day" -> R.string.ai_skill_echo_reason_today
                                    "recent_theme" -> R.string.ai_skill_echo_reason_theme
                                    else -> R.string.ai_skill_echo_reason_review
                                },
                            ),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primary,
                        )
                        Text(
                            text = pick.bean.note.content,
                            fontSize = 15.sp,
                            lineHeight = 23.sp,
                            color = SaltTheme.colors.text,
                            modifier = Modifier.padding(top = 8.dp)
                                .clickable {
                                    navController.navigate(
                                        Screen.MemoPreview(pick.bean.note.noteId),
                                    )
                                },
                        )
                        val tags = pick.bean.tagList.map { displaySkillTag(it.tag) }
                            .filter { it.isNotBlank() }.distinct()
                        if (tags.isNotEmpty()) {
                            Text(
                                text = tags.joinToString(" "),
                                fontSize = 12.5.sp,
                                color = palette.primary,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    AiSuggestionCard {
                        Text(
                            text = pick.question,
                            fontSize = 14.5.sp,
                            lineHeight = 22.sp,
                            color = SaltTheme.colors.text,
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    if (showReply) {
                        OutlinedTextField(
                            value = reply,
                            onValueChange = { reply = it },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.ai_skill_echo_reply_hint),
                                    color = SaltTheme.colors.subText,
                                    fontSize = 14.sp,
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            minLines = 3,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        AiDesignPrimaryButton(
                            text = stringResource(R.string.ai_skill_echo_send_reply),
                            enabled = reply.isNotBlank(),
                        ) {
                            // 回复生成新卡并关联旧卡（追记关系），AI 不代写
                            memosViewModel.insertOrUpdate(
                                Note(
                                    content = reply.trim() + "\n#每日回声",
                                    parentNoteId = pick.bean.note.noteId,
                                ),
                            )
                            finishIfDone(index + 1)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!showReply) {
                            AiDesignPrimaryButton(
                                text = stringResource(R.string.ai_skill_echo_reply),
                                modifier = Modifier.weight(1f),
                            ) { showReply = true }
                        }
                        AiDesignGhostButton(
                            text = stringResource(R.string.ai_skill_echo_skip),
                            modifier = Modifier.weight(0.7f),
                        ) { finishIfDone(index + 1) }
                        AiDesignGhostButton(
                            text = stringResource(R.string.ai_skill_echo_less),
                            modifier = Modifier.weight(0.9f),
                        ) {
                            val state = AiSkillStore.echoState()
                            val weights = state.tagWeights.toMutableMap()
                            pick.bean.tagList.forEach { tag ->
                                val base = normalizeTagBase(tag.tag)
                                if (base.isNotBlank()) weights[base] = (weights[base] ?: 0) - 1
                            }
                            AiSkillStore.saveEchoState(state.copy(tagWeights = weights))
                            finishIfDone(index + 1)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
            AiDesignCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.ai_skill_echo_notify),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = SaltTheme.colors.text,
                        )
                        Text(
                            text = stringResource(R.string.ai_skill_echo_notify_desc),
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = SaltTheme.colors.subText,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    Switch(
                        checked = notifyOn,
                        onCheckedChange = {
                            notifyOn = it
                            val state = AiSkillStore.echoState()
                            AiSkillStore.saveEchoState(state.copy(notifyEnabled = it))
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = palette.onStrong,
                            checkedTrackColor = palette.primary,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
internal fun skillScopeLabel(skill: CustomSkill): String = when (skill.scope) {
    "week" -> stringResource(R.string.ai_skill_studio_scope_week)
    "month" -> stringResource(R.string.ai_skill_studio_scope_month)
    "tag" -> displaySkillTag(skill.scopeTag)
    else -> stringResource(R.string.ai_skill_studio_scope_all)
}

@Composable
internal fun skillOutputLabel(skill: CustomSkill): String = stringResource(
    when (skill.output) {
        "checklist" -> R.string.ai_skill_studio_output_checklist
        "share_text" -> R.string.ai_skill_studio_output_share
        else -> R.string.ai_skill_studio_output_card
    },
)

/**
 * 08 Skill 工坊：我的 Skill + 6 内置模板，运行/编辑/新建/导入导出；
 * 导入先预览范围与权限声明，护栏不可覆盖。
 */
@Composable
fun AiSkillStudioPage(navController: NavHostController) {
    var version by remember { mutableStateOf(0) }
    val skills = remember(version) { AiSkillService.allSkills() }
    val clipboard = LocalClipboardManager.current
    var importText by remember { mutableStateOf("") }
    var importPreview by remember { mutableStateOf<CustomSkill?>(null) }
    var importError by remember { mutableStateOf<String?>(null) }
    val exportedLabel = stringResource(R.string.ai_skill_studio_exported)
    val savedLabel = stringResource(R.string.ai_skill_studio_saved)

    AiSkillScaffold(
        navController = navController,
        title = stringResource(R.string.ai_skill_studio_title),
        subtitle = stringResource(R.string.ai_skill_studio_sub),
        help = AiHelpKind.Studio,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 34.dp),
        ) {
            AiDesignPrimaryButton(
                text = stringResource(R.string.ai_skill_studio_new),
                showPlus = true,
            ) {
                navController.navigate(Screen.AiSkillEdit(""))
            }
            val mine = skills.filter { !it.builtIn }
            if (mine.isNotEmpty()) {
                AiSkillSectionTitle(stringResource(R.string.ai_skill_studio_mine))
                mine.forEach { skill ->
                    SkillRow(
                        skill = skill,
                        onRun = { navController.navigate(Screen.AiSkillRun(skill.id)) },
                        onEdit = { navController.navigate(Screen.AiSkillEdit(skill.id)) },
                        onExport = {
                            clipboard.setText(AnnotatedString(AiSkillService.exportSkill(skill)))
                            toast(exportedLabel)
                        },
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
            AiSkillSectionTitle(stringResource(R.string.ai_skill_studio_builtin))
            skills.filter { it.builtIn }.forEach { skill ->
                SkillRow(
                    skill = skill,
                    onRun = { navController.navigate(Screen.AiSkillRun(skill.id)) },
                    onEdit = { navController.navigate(Screen.AiSkillEdit(skill.id)) },
                    onExport = {
                        clipboard.setText(AnnotatedString(AiSkillService.exportSkill(skill)))
                        toast(exportedLabel)
                    },
                )
                Spacer(modifier = Modifier.height(10.dp))
            }
            AiSkillSectionTitle(stringResource(R.string.ai_skill_studio_import))
            OutlinedTextField(
                value = importText,
                onValueChange = { importText = it; importPreview = null; importError = null },
                placeholder = {
                    Text(
                        text = stringResource(R.string.ai_skill_studio_import_hint),
                        color = SaltTheme.colors.subText,
                        fontSize = 13.sp,
                    )
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 90.dp),
                shape = RoundedCornerShape(12.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            AiDesignGhostButton(
                text = stringResource(R.string.ai_skill_studio_import_preview),
                enabled = importText.isNotBlank(),
            ) {
                runCatching { AiSkillService.parseImportedSkill(importText) }
                    .onSuccess { importPreview = it }
                    .onFailure { e -> importError = e.message }
            }
            if (importError != null) {
                Text(
                    text = stringResource(R.string.ai_skill_studio_import_invalid) +
                        "：" + importError,
                    fontSize = 13.sp,
                    color = SaltTheme.colors.subText,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            val preview = importPreview
            if (preview != null) {
                Spacer(modifier = Modifier.height(12.dp))
                AiDesignCard {
                    Text(
                        text = preview.name,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = SaltTheme.colors.text,
                    )
                    Text(
                        text = skillScopeLabel(preview) + " · " + skillOutputLabel(preview),
                        fontSize = 12.5.sp,
                        color = SaltTheme.colors.subText,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    Text(
                        text = preview.instruction,
                        fontSize = 13.5.sp,
                        lineHeight = 20.sp,
                        color = SaltTheme.colors.text,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    Text(
                        text = stringResource(R.string.ai_skill_studio_permission),
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = SaltTheme.colors.subText,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    AiDesignPrimaryButton(
                        text = stringResource(R.string.ai_skill_studio_import_confirm),
                    ) {
                        AiSkillStore.saveCustomSkills(
                            AiSkillStore.customSkills() + preview,
                        )
                        importText = ""
                        importPreview = null
                        version++
                        toast(savedLabel)
                    }
                }
            }
        }
    }
}

@Composable
private fun SkillRow(
    skill: CustomSkill,
    onRun: () -> Unit,
    onEdit: () -> Unit,
    onExport: () -> Unit,
) {
    AiDesignCard {
        Text(
            text = skill.name,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = SaltTheme.colors.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = skillScopeLabel(skill) + " · " + skillOutputLabel(skill),
            fontSize = 12.5.sp,
            color = SaltTheme.colors.subText,
            modifier = Modifier.padding(top = 3.dp),
        )
        Text(
            text = skill.instruction,
            fontSize = 13.sp,
            lineHeight = 19.sp,
            color = SaltTheme.colors.subText,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp),
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AiDesignPrimaryButton(
                text = stringResource(R.string.ai_skill_studio_run),
                modifier = Modifier.weight(1f),
                onClick = onRun,
            )
            AiDesignGhostButton(
                text = stringResource(R.string.ai_skill_studio_edit),
                modifier = Modifier.weight(0.8f),
                onClick = onEdit,
            )
            AiDesignGhostButton(
                text = stringResource(R.string.ai_skill_studio_export),
                modifier = Modifier.weight(1.2f),
                onClick = onExport,
            )
        }
    }
}

/** Skill 编辑：起名 → 范围 → 指令 → 输出；内置模板编辑存为自己的副本。 */
@Composable
fun AiSkillEditPage(navController: NavHostController, skillId: String) {
    val existing = remember(skillId) {
        if (skillId.isBlank()) null else AiSkillService.skillById(skillId)
    }
    var name by remember(skillId) { mutableStateOf(existing?.name.orEmpty()) }
    var instruction by remember(skillId) { mutableStateOf(existing?.instruction.orEmpty()) }
    var scopeIndex by remember(skillId) {
        mutableStateOf(
            listOf("all", "week", "month", "tag").indexOf(existing?.scope ?: "week")
                .coerceAtLeast(0),
        )
    }
    var scopeTag by remember(skillId) { mutableStateOf(existing?.scopeTag.orEmpty()) }
    var outputIndex by remember(skillId) {
        mutableStateOf(
            listOf("new_card", "checklist", "share_text")
                .indexOf(existing?.output ?: "new_card").coerceAtLeast(0),
        )
    }
    val savedLabel = stringResource(R.string.ai_skill_studio_saved)
    val scopes = listOf("all", "week", "month", "tag")
    val outputs = listOf("new_card", "checklist", "share_text")

    AiSkillScaffold(
        navController = navController,
        title = stringResource(R.string.ai_skill_studio_edit),
        subtitle = stringResource(R.string.ai_skill_studio_permission),
        help = AiHelpKind.Studio,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 34.dp),
        ) {
            AiSkillSectionTitle(stringResource(R.string.ai_skill_studio_name))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                singleLine = true,
            )
            AiSkillSectionTitle(stringResource(R.string.ai_skill_studio_scope))
            AiSkillChips(
                labels = listOf(
                    stringResource(R.string.ai_skill_studio_scope_all),
                    stringResource(R.string.ai_skill_studio_scope_week),
                    stringResource(R.string.ai_skill_studio_scope_month),
                    stringResource(R.string.ai_skill_studio_scope_tag),
                ),
                selected = setOf(scopeIndex),
            ) { scopeIndex = it }
            if (scopes[scopeIndex] == "tag") {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = scopeTag,
                    onValueChange = { scopeTag = it },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.ai_skill_studio_scope_tag_hint),
                            color = SaltTheme.colors.subText,
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true,
                )
            }
            AiSkillSectionTitle(stringResource(R.string.ai_skill_studio_instruction))
            OutlinedTextField(
                value = instruction,
                onValueChange = { instruction = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.ai_skill_studio_instruction_hint),
                        color = SaltTheme.colors.subText,
                        fontSize = 13.5.sp,
                    )
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
                shape = RoundedCornerShape(12.dp),
            )
            AiSkillSectionTitle(stringResource(R.string.ai_skill_studio_output))
            AiSkillChips(
                labels = listOf(
                    stringResource(R.string.ai_skill_studio_output_card),
                    stringResource(R.string.ai_skill_studio_output_checklist),
                    stringResource(R.string.ai_skill_studio_output_share),
                ),
                selected = setOf(outputIndex),
            ) { outputIndex = it }
            Spacer(modifier = Modifier.height(20.dp))
            AiDesignPrimaryButton(
                text = stringResource(R.string.ai_skill_studio_save),
                enabled = name.isNotBlank() && instruction.isNotBlank(),
            ) {
                val isCopy = existing == null || existing.builtIn
                val skill = CustomSkill(
                    id = if (isCopy) "custom-" + System.currentTimeMillis() else existing!!.id,
                    name = name.trim().take(40),
                    instruction = instruction.trim().take(2000),
                    scope = scopes[scopeIndex],
                    scopeTag = normalizeTagBase(scopeTag),
                    output = outputs[outputIndex],
                    builtIn = false,
                )
                val current = AiSkillStore.customSkills()
                AiSkillStore.saveCustomSkills(
                    if (isCopy) current + skill
                    else current.map { if (it.id == skill.id) skill else it },
                )
                toast(savedLabel)
                navController.debouncedPopBackStack()
            }
            if (existing != null && !existing.builtIn) {
                Spacer(modifier = Modifier.height(10.dp))
                AiDesignGhostButton(text = stringResource(R.string.ai_skill_studio_delete)) {
                    AiSkillStore.saveCustomSkills(
                        AiSkillStore.customSkills().filter { it.id != existing.id },
                    )
                    navController.debouncedPopBackStack()
                }
            }
        }
    }
}

/** Skill 运行：发送清单预览 → 确认运行 → 结果预览 → 落卡/复制。 */
@Composable
fun AiSkillRunPage(navController: NavHostController, skillId: String) {
    val notes = LocalMemosState.current.notes
    val memosViewModel = LocalMemosViewModel.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val skill = remember(skillId) { AiSkillService.skillById(skillId) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<String?>(null) }
    val savedLabel = stringResource(R.string.ai_skill_saved_note)
    val copiedLabel = stringResource(R.string.ai_skill_studio_copied)

    AiSkillScaffold(
        navController = navController,
        title = skill?.name ?: stringResource(R.string.ai_skill_studio_title),
        subtitle = skill?.let { skillScopeLabel(it) + " · " + skillOutputLabel(it) },
        help = AiHelpKind.Studio,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 34.dp),
        ) {
            if (skill == null) {
                AiDesignCard {
                    Text(
                        text = stringResource(R.string.ai_skill_studio_import_invalid),
                        fontSize = 14.sp,
                        color = SaltTheme.colors.subText,
                    )
                }
                return@Column
            }
            val scopeNotes = remember(skill, notes) {
                AiSkillService.skillScopeNotes(skill, notes)
            }
            AiDesignCard {
                Text(
                    text = skill.instruction,
                    fontSize = 14.sp,
                    lineHeight = 21.sp,
                    color = SaltTheme.colors.text,
                )
                Text(
                    text = stringResource(R.string.ai_skill_studio_permission),
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = SaltTheme.colors.subText,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            AiSkillSectionTitle(
                stringResource(R.string.ai_skill_send_preview) + " · " +
                    stringResource(R.string.ai_skill_send_preview_notes, scopeNotes.size),
            )
            if (scopeNotes.isEmpty()) {
                Text(
                    text = stringResource(R.string.ai_skill_studio_empty_scope),
                    fontSize = 13.5.sp,
                    color = SaltTheme.colors.subText,
                )
            } else {
                Text(
                    text = stringResource(R.string.ai_skill_studio_run_preview),
                    fontSize = 12.5.sp,
                    color = SaltTheme.colors.subText,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    scopeNotes.take(20).forEachIndexed { index, bean ->
                        AiCitationCard(index + 1, bean) {
                            navController.navigate(Screen.MemoPreview(bean.note.noteId))
                        }
                    }
                    if (scopeNotes.size > 20) {
                        Text(
                            text = stringResource(
                                R.string.ai_skill_studio_too_many, scopeNotes.size,
                            ),
                            fontSize = 12.sp,
                            color = SaltTheme.colors.subText,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                if (loading) {
                    AiSkillLoading()
                } else if (result == null) {
                    AiDesignPrimaryButton(
                        text = stringResource(R.string.ai_skill_studio_run_confirm),
                    ) {
                        loading = true; error = null
                        scope.launch {
                            runCatching { AiSkillService.runCustomSkill(skill, scopeNotes) }
                                .onSuccess { result = it }
                                .onFailure { e -> error = e.message ?: e.toString() }
                            loading = false
                        }
                    }
                }
                if (error != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    AiSkillError(error!!) { error = null }
                }
                val output = result
                if (output != null) {
                    AiSkillSectionTitle(stringResource(R.string.ai_skill_studio_result))
                    AiDesignCard {
                        // 结果是 Markdown 原文（# 标题/**加粗**/列表），用现有渲染组件展示，不露源码
                        MarkdownText(
                            markdown = output,
                            // 生成长文不吞触摸，外层页面可上下滑动
                            disableLinkMovementMethod = true,
                            style = SaltTheme.textStyles.paragraph.copy(
                                fontSize = 14.5.sp,
                                lineHeight = 24.sp,
                                color = SaltTheme.colors.text,
                            ),
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AiDesignPrimaryButton(
                            text = stringResource(R.string.ai_skill_save_as_note),
                            modifier = Modifier.weight(1f),
                        ) {
                            val refs = scopeNotes.take(20).joinToString("\n") { bean ->
                                "> [${bean.note.noteId}] " +
                                    bean.note.content.replace("\n", " ").take(60)
                            }
                            memosViewModel.insertOrUpdate(
                                Note(content = output + "\n\n" + refs + "\n#AI"),
                            )
                            toast(savedLabel)
                        }
                        AiDesignGhostButton(
                            text = stringResource(R.string.ai_skill_studio_copy),
                            modifier = Modifier.weight(0.8f),
                        ) {
                            clipboard.setText(AnnotatedString(output))
                            toast(copiedLabel)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    AiDesignGhostButton(text = stringResource(R.string.ai_skill_image_retry)) {
                        result = null
                    }
                }
            }
        }
    }
}
