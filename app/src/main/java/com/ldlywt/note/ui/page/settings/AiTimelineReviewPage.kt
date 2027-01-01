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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.ai.skill.AiSkillService
import com.ldlywt.note.ai.skill.AiSkillStore
import com.ldlywt.note.ai.skill.TimelineReviewResult
import com.ldlywt.note.bean.Note
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.component.ConfirmDialog
import com.ldlywt.note.component.EmptyComponent
import com.ldlywt.note.ui.page.LocalMemosState
import com.ldlywt.note.ui.page.LocalMemosViewModel
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.page.share.AiShareHolder
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.str
import com.ldlywt.note.utils.toast
import com.moriafly.salt.ui.SaltTheme
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * 时间线梳理：AI 把最近一周/一个月的笔记梳理成定调、主题主线、转折、
 * 未闭环与重复想法，不是流水账罗列；原始笔记只在底部可展开。
 * 结果本地缓存（AiSkillStore JSON），重新梳理才重新生成；笔记 <5 条不调用 AI。
 * 薪火门控由 AiSkillScaffold 承担，未配 Key 生成时跳 AI 配置页。
 */
@Composable
fun AiTimelineReviewPage(navController: NavHostController) {
    val allNotes = LocalMemosState.current.notes
    val memosViewModel = LocalMemosViewModel.current
    val scope = rememberCoroutineScope()
    val palette = LocalAppPalette.current
    var period by remember { mutableStateOf("week") }
    // 生成中的周期单独记：生成中切页签不串结果、不误显 loading
    var loadingPeriod by remember { mutableStateOf<String?>(null) }
    val loading = loadingPeriod == period
    var error by remember { mutableStateOf<String?>(null) }
    var rawExpanded by remember { mutableStateOf(false) }
    var doneVersion by remember { mutableStateOf(0) }
    val weekLabel = stringResource(R.string.ai_timeline_period_week)
    val monthLabel = stringResource(R.string.ai_timeline_period_month)

    val days = if (period == "week") 7 else 30
    val startOfToday = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val rangeStart = startOfToday - (days - 1) * 86_400_000L
    val prevStart = rangeStart - days * 86_400_000L
    val periodKey = remember(period) {
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(rangeStart)
    }
    val periodNotes = remember(allNotes, period) {
        allNotes.filter {
            !it.note.isDeleted && it.note.parentNoteId == null &&
                it.note.content.isNotBlank() && it.note.createTime >= rangeStart
        }.sortedByDescending { it.note.createTime }
    }
    val prevCount = remember(allNotes, period) {
        allNotes.count {
            !it.note.isDeleted && it.note.parentNoteId == null &&
                it.note.content.isNotBlank() &&
                it.note.createTime in prevStart until rangeStart
        }
    }
    // 缓存按周期存最近一次，命中校验 periodKey 与当前周期一致，
    // 上一周期结果不冒充本期（不一致按无缓存，重新梳理生成）
    var result by remember(period, periodKey) {
        mutableStateOf(AiSkillStore.timelineReview(period, periodKey))
    }
    // 本次梳理里已合并的重复想法（防连点生成多份草稿）
    var mergedKeys by remember(period, result?.generatedAt) {
        mutableStateOf<Set<String>>(emptySet())
    }
    // 合并生成草稿后待确认删除的原笔记（null = 不弹框）
    var pendingDelete by remember { mutableStateOf<List<NoteShowBean>?>(null) }
    val deletedLabel = stringResource(R.string.ai_timeline_merge_deleted, pendingDelete?.size ?: 0)
    val doneLoops = remember(doneVersion) { AiSkillStore.timelineDoneLoops() }
    val byId = remember(allNotes) { allNotes.associateBy { it.note.noteId } }

    fun generate() {
        if (loadingPeriod != null || periodNotes.size < 5) return
        // 捕获生成时的周期与数据快照，完成时校验一致才上屏
        val genPeriod = period
        val genPeriodKey = periodKey
        val genNotes = periodNotes
        val genPrevCount = prevCount
        loadingPeriod = genPeriod; error = null
        scope.launch {
            if (!SharedPreferencesUtils.aiChannelReadyNow()) {
                loadingPeriod = null
                navController.navigate(Screen.AiSettings) { launchSingleTop = true }
                return@launch
            }
            runCatching {
                AiSkillService.timelineReview(
                    period = genPeriod,
                    periodKey = genPeriodKey,
                    periodLabel = if (genPeriod == "week") weekLabel else monthLabel,
                    notes = genNotes,
                    prevNoteCount = genPrevCount,
                )
            }.onSuccess {
                AiSkillStore.saveTimelineReview(it)
                if (period == genPeriod && periodKey == genPeriodKey) result = it
            }.onFailure { e ->
                if (period == genPeriod) error = e.message ?: e.toString()
            }
            if (loadingPeriod == genPeriod) loadingPeriod = null
        }
    }

    AiSkillScaffold(
        navController = navController,
        title = stringResource(R.string.ai_timeline_title),
        subtitle = stringResource(R.string.ai_timeline_sub),
        help = AiHelpKind.Timeline,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 34.dp),
        ) {
            // 一周 / 一个月切换 + 上次梳理时间
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(SaltTheme.colors.subBackground)
                        .padding(4.dp),
                ) {
                    listOf("week" to weekLabel, "month" to monthLabel).forEach { (key, label) ->
                        val selected = period == key
                        Text(
                            text = label,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) palette.onStrong else SaltTheme.colors.subText,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (selected) palette.strong
                                    else SaltTheme.colors.subBackground,
                                )
                                .clickable {
                                    period = key; error = null; rawExpanded = false
                                }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                val current = result
                if (current != null) {
                    Text(
                        text = stringResource(
                            R.string.ai_timeline_last_at,
                            SimpleDateFormat("M月d日 HH:mm", Locale.getDefault())
                                .format(current.generatedAt),
                        ),
                        fontSize = 12.sp,
                        color = SaltTheme.colors.subText,
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))

            when {
                periodNotes.size < 5 -> {
                    AiDesignCard {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            EmptyComponent(modifier = Modifier.size(160.dp), illustrationSize = 150.dp)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = stringResource(
                                    R.string.ai_timeline_too_few, periodNotes.size,
                                ),
                                fontSize = 14.sp,
                                lineHeight = 21.sp,
                                color = SaltTheme.colors.subText,
                            )
                        }
                    }
                }
                loading -> AiDesignCard { AiSkillLoading() }
                result == null -> {
                    AiDesignCard {
                        Text(
                            text = stringResource(
                                R.string.ai_timeline_intro, periodNotes.size,
                            ),
                            fontSize = 14.sp,
                            lineHeight = 21.sp,
                            color = SaltTheme.colors.text,
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        AiDesignPrimaryButton(
                            text = stringResource(R.string.ai_timeline_generate),
                        ) { generate() }
                    }
                    if (error != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        AiSkillError(error!!) { generate() }
                    }
                }
                else -> {
                    val review = result!!
                    // AI 定调 + 要点
                    AiDesignCard {
                        if (review.headline.isNotBlank()) {
                            Text(
                                text = review.headline,
                                fontSize = 17.sp,
                                lineHeight = 25.sp,
                                fontWeight = FontWeight.Bold,
                                color = SaltTheme.colors.text,
                            )
                        }
                        review.points.forEach { point ->
                            Row(modifier = Modifier.padding(top = 10.dp)) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 7.dp)
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(palette.primary),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = point,
                                    fontSize = 14.sp,
                                    lineHeight = 21.sp,
                                    color = SaltTheme.colors.text,
                                )
                            }
                        }
                        Text(
                            text = stringResource(
                                R.string.ai_timeline_based_on, review.noteCount,
                            ),
                            fontSize = 12.sp,
                            color = SaltTheme.colors.subText,
                            modifier = Modifier.padding(top = 14.dp),
                        )
                    }

                    // 主题脉络：主线只挂关键节点
                    if (review.threads.isNotEmpty()) {
                        AiSkillSectionTitle(stringResource(R.string.ai_timeline_threads))
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            review.threads.forEach { thread ->
                                AiDesignCard {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = thread.name,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SaltTheme.colors.text,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (thread.status.isNotBlank()) {
                                            Text(
                                                text = thread.status,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = palette.primary,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(SaltTheme.colors.background)
                                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                            )
                                        }
                                    }
                                    if (thread.summary.isNotBlank()) {
                                        Text(
                                            text = thread.summary,
                                            fontSize = 13.sp,
                                            lineHeight = 19.sp,
                                            color = SaltTheme.colors.subText,
                                            modifier = Modifier.padding(top = 6.dp),
                                        )
                                    }
                                    thread.nodes.forEachIndexed { index, node ->
                                        val bean = byId[node.noteId]
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable(enabled = bean != null) {
                                                    navController.navigate(
                                                        Screen.MemoPreview(node.noteId),
                                                    )
                                                }
                                                .padding(top = 12.dp),
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(10.dp)
                                                        .clip(CircleShape)
                                                        .background(palette.primary),
                                                )
                                                if (index < thread.nodes.lastIndex) {
                                                    Box(
                                                        modifier = Modifier
                                                            .width(2.dp)
                                                            .height(28.dp)
                                                            .background(SaltTheme.colors.background),
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = node.label.ifBlank {
                                                        bean?.note?.content
                                                            ?.replace("\n", " ")?.take(60)
                                                            .orEmpty()
                                                    },
                                                    fontSize = 14.sp,
                                                    lineHeight = 20.sp,
                                                    color = SaltTheme.colors.text,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                if (bean != null) {
                                                    Text(
                                                        text = SimpleDateFormat(
                                                            "M月d日", Locale.getDefault(),
                                                        ).format(bean.note.createTime),
                                                        fontSize = 12.sp,
                                                        color = SaltTheme.colors.subText,
                                                        modifier = Modifier.padding(top = 2.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 转折与变化
                    if (review.turning.isNotEmpty()) {
                        AiSkillSectionTitle(stringResource(R.string.ai_timeline_turning))
                        AiDesignCard {
                            review.turning.forEachIndexed { index, text ->
                                Text(
                                    text = text,
                                    fontSize = 14.sp,
                                    lineHeight = 21.sp,
                                    color = SaltTheme.colors.text,
                                    modifier = Modifier.padding(
                                        top = if (index == 0) 0.dp else 10.dp,
                                    ),
                                )
                            }
                        }
                    }

                    // 未闭环：可勾选了结，状态本地持久化
                    if (review.openLoops.isNotEmpty()) {
                        AiSkillSectionTitle(stringResource(R.string.ai_timeline_open_loops))
                        AiDesignCard {
                            review.openLoops.forEachIndexed { index, loop ->
                                val done = loop.text in doneLoops
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = if (index == 0) 0.dp else 12.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (done) palette.strong
                                                else SaltTheme.colors.background,
                                            )
                                            .clickable {
                                                AiSkillStore.setTimelineLoopDone(
                                                    loop.text, !done,
                                                )
                                                doneVersion++
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (done) {
                                            Icon(
                                                imageVector = Icons.Outlined.Check,
                                                contentDescription = null,
                                                tint = palette.onStrong,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = loop.text,
                                        fontSize = 14.sp,
                                        lineHeight = 20.sp,
                                        color = if (done) SaltTheme.colors.subText
                                        else SaltTheme.colors.text,
                                        textDecoration = if (done) {
                                            TextDecoration.LineThrough
                                        } else {
                                            null
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable(enabled = loop.noteId != null) {
                                                loop.noteId?.let {
                                                    navController.navigate(
                                                        Screen.MemoPreview(it),
                                                    )
                                                }
                                            },
                                    )
                                }
                            }
                        }
                    }

                    // 重复想法：合并成一篇草稿（不删原文）
                    if (review.repeats.isNotEmpty()) {
                        AiSkillSectionTitle(stringResource(R.string.ai_timeline_repeats))
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            review.repeats.forEach { repeat ->
                                AiDesignCard {
                                    Text(
                                        text = repeat.topic,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SaltTheme.colors.text,
                                    )
                                    if (repeat.suggestion.isNotBlank()) {
                                        Text(
                                            text = repeat.suggestion,
                                            fontSize = 13.sp,
                                            lineHeight = 19.sp,
                                            color = SaltTheme.colors.subText,
                                            modifier = Modifier.padding(top = 6.dp),
                                        )
                                    }
                                    if (repeat.noteIds.isNotEmpty()) {
                                        val mergeKey = repeat.topic +
                                            repeat.noteIds.joinToString(",")
                                        val merged = mergeKey in mergedKeys
                                        Spacer(modifier = Modifier.height(12.dp))
                                        AiDesignGhostButton(
                                            text = if (merged) {
                                                stringResource(R.string.ai_timeline_merged)
                                            } else {
                                                stringResource(
                                                    R.string.ai_timeline_merge,
                                                    repeat.noteIds.size,
                                                )
                                            },
                                            enabled = !merged,
                                        ) {
                                            if (merged) return@AiDesignGhostButton
                                            val sources = repeat.noteIds
                                                .mapNotNull { byId[it] }
                                                .sortedBy { it.note.createTime }
                                            if (sources.isEmpty()) return@AiDesignGhostButton
                                            // 先占位防连点，落库失败时移除占位
                                            // 恢复按钮可重试（P1-20），成功才算已合并
                                            mergedKeys = mergedKeys + mergeKey
                                            // 原笔记的标签：正文里已有的随全文保留，
                                            // 只挂在关联表上的显式标签补到末尾标签行，不丢
                                            val sourceTags = sources
                                                .flatMap { it.tagList }
                                                .map { it.tag.trim() }
                                                .filter { it.isNotBlank() }
                                                .map { if (it.startsWith("#")) it else "#$it" }
                                                .distinct()
                                            val tagLine = (sourceTags + "#AI")
                                                .distinct().joinToString(" ")
                                            // 合并稿：按日期分段保留全文，不露内部 id、不截断
                                            val body = buildString {
                                                append(repeat.topic).append("\n")
                                                sources
                                                    .forEach { bean ->
                                                        append("\n")
                                                            .append(
                                                                SimpleDateFormat(
                                                                    "M月d日",
                                                                    Locale.getDefault(),
                                                                ).format(bean.note.createTime),
                                                            )
                                                            .append("\n")
                                                            .append(bean.note.content.trim())
                                                            .append("\n")
                                                    }
                                                append("\n").append(tagLine)
                                            }
                                            // 附件一并带到合并稿（同路径去重）；删原笔记时
                                            // 文件仍被合并稿引用，不会被当孤儿清理
                                            val attachments = sources
                                                .flatMap { it.note.attachments }
                                                .distinctBy { it.path }
                                            memosViewModel.insertOrUpdate(
                                                Note(content = body, attachments = attachments),
                                                onInserted = {
                                                    // 草稿落库成功后才询问是否删除原笔记，
                                                    // 落库失败不弹框、不误删原文
                                                    pendingDelete = sources
                                                },
                                                onError = {
                                                    mergedKeys = mergedKeys - mergeKey
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 与上期对比（本地真实统计）+ 重新梳理 / 分享长图
                    Spacer(modifier = Modifier.height(24.dp))
                    AiDesignCard {
                        Text(
                            text = stringResource(
                                R.string.ai_timeline_compare,
                                review.noteCount, review.prevNoteCount,
                            ),
                            fontSize = 14.sp,
                            lineHeight = 21.sp,
                            color = SaltTheme.colors.text,
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            AiDesignGhostButton(
                                text = stringResource(R.string.ai_timeline_regenerate),
                                modifier = Modifier.weight(1f),
                            ) { generate() }
                            AiDesignPrimaryButton(
                                text = stringResource(R.string.ai_timeline_share),
                                modifier = Modifier.weight(1f),
                            ) {
                                AiShareHolder.set(
                                    title = review.headline.ifBlank { weekLabel },
                                    markdown = timelineShareMarkdown(review),
                                )
                                navController.navigate(Screen.ShareAi)
                            }
                        }
                    }
                    if (error != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        AiSkillError(error!!) { generate() }
                    }
                }
            }

            // 全部原始笔记：底部一行可展开，不占主版面
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = stringResource(
                    if (rawExpanded) R.string.ai_timeline_raw_hide
                    else R.string.ai_timeline_raw_show,
                    periodNotes.size,
                ),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = SaltTheme.colors.subText,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(999.dp))
                    .background(SaltTheme.colors.subBackground)
                    .clickable { rawExpanded = !rawExpanded }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            )
            if (rawExpanded) {
                Spacer(modifier = Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    periodNotes.forEachIndexed { index, bean ->
                        AiCitationCard(index + 1, bean) {
                            navController.navigate(Screen.MemoPreview(bean.note.noteId))
                        }
                    }
                }
            }
        }

        // 合并后确认：删除原笔记（进回收站可恢复）或保留
        ConfirmDialog(
            visible = pendingDelete != null,
            title = stringResource(R.string.ai_timeline_merge_delete_title),
            content = stringResource(
                R.string.ai_timeline_merge_delete_content,
                pendingDelete?.size ?: 0,
            ),
            confirmText = stringResource(R.string.ai_timeline_merge_delete),
            dismissText = stringResource(R.string.ai_timeline_merge_keep),
            onDismissRequest = { pendingDelete = null },
            onConfirmRequest = {
                val targets = pendingDelete.orEmpty()
                pendingDelete = null
                scope.launch {
                    runCatching { memosViewModel.moveNotesToTrash(targets) }
                        .onSuccess { toast(deletedLabel) }
                        .onFailure {
                            toast(R.string.note_operation_failed.str)
                        }
                }
            },
        )
    }
}

/** 分享长图文本：复用现有 AiShareHolder → ShareAi 长图渲染。 */
private fun timelineShareMarkdown(review: TimelineReviewResult): String = buildString {
    if (review.headline.isNotBlank()) append(review.headline).append("\n\n")
    review.points.forEach { append("- ").append(it).append("\n") }
    review.threads.forEach { thread ->
        append("\n## ").append(thread.name)
        if (thread.status.isNotBlank()) append(" · ").append(thread.status)
        append("\n")
        if (thread.summary.isNotBlank()) append(thread.summary).append("\n")
        thread.nodes.forEach { node ->
            if (node.label.isNotBlank()) append("- ").append(node.label).append("\n")
        }
    }
    if (review.turning.isNotEmpty()) {
        append("\n## 变化\n")
        review.turning.forEach { append("- ").append(it).append("\n") }
    }
    if (review.openLoops.isNotEmpty()) {
        append("\n## 未闭环\n")
        review.openLoops.forEach { append("- ").append(it.text).append("\n") }
    }
}
