package com.ldlywt.note.ui.page.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.ai.AiConnectionTest
import com.ldlywt.note.ai.AiSettingsViewModel
import com.ldlywt.note.ai.AiSummaryUiState
import com.ldlywt.note.ai.ChatMessage
import com.ldlywt.note.ai.AiSummaryViewModel
import com.ldlywt.note.ai.AiTagAction
import com.ldlywt.note.ai.AiTagStats
import com.ldlywt.note.ai.AiTagUiState
import com.ldlywt.note.ai.AiTagViewModel
import com.ldlywt.note.ai.ChatSession
import com.ldlywt.note.ai.SummaryRange
import com.ldlywt.note.component.RYScaffold
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
import com.ldlywt.note.ui.page.share.AiShareHolder
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.moriafly.salt.ui.ItemEditPassword
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.TextButton
import com.moriafly.salt.ui.UnstableSaltApi
import dev.jeziellago.compose.markdowntext.MarkdownText
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * AI 页：顶部双工作区——「笔记总结」与「标签优化」相互独立。
 * - 笔记总结：紧凑单行范围条 + 生成总结 + 大输入框自定义提问 + Markdown 结果；
 * - 标签优化：规则与实时概览 + 两个独立批量操作卡；
 * - API Key 配置收进右上角弹框，两个工作区共用。
 */
@OptIn(UnstableSaltApi::class)
@Composable
fun AiSummaryPage(navController: NavHostController) {
    val viewModel: AiSummaryViewModel = hiltViewModel()
    val keyViewModel: AiSettingsViewModel = hiltViewModel()
    val tagViewModel: AiTagViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsState()
    val isConfigured by viewModel.isConfigured.collectAsState()
    var showKeyDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }

    // Plus 守卫：DataStore 是异步的，不能用 collectAsState(false) 的初始值判断，
    // 否则从侧边栏正常进入（已激活）时首帧仍为 false，会被误弹回导致跳不过去。
    LaunchedEffect(Unit) {
        if (!SharedPreferencesUtils.proActivated.first()) {
            navController.debouncedPopBackStack()
        }
    }

    RYScaffold(
        title = stringResource(R.string.ai_summary),
        navController = navController,
        actions = {
            if (selectedTab == 0) {
                AiTopActionButton(
                    icon = Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.ai_chat_new),
                ) { viewModel.newChat() }
                AiTopActionButton(
                    icon = Icons.Outlined.History,
                    contentDescription = stringResource(R.string.ai_chat_history),
                    tint = if (uiState.sessions.isNotEmpty()) {
                        LocalAppPalette.current.primary
                    } else {
                        SaltTheme.colors.text
                    },
                ) { showHistoryDialog = true }
            }
            AiTopActionButton(
                icon = Icons.Outlined.VpnKey,
                contentDescription = stringResource(R.string.ai_key_title),
                tint = if (isConfigured) LocalAppPalette.current.primary else SaltTheme.colors.text,
            ) { showKeyDialog = true }
        },
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            AiWorkTabs(selectedTab = selectedTab, onSelect = { selectedTab = it })
            when (selectedTab) {
                0 -> SummaryWorkspace(
                    viewModel = viewModel,
                    uiState = uiState,
                    onOpenHistory = { showHistoryDialog = true },
                    onShare = { title, markdown ->
                        AiShareHolder.set(title, markdown)
                        navController.navigate(Screen.ShareAi)
                    },
                )
                1 -> TagOptimizeWorkspace(viewModel = tagViewModel)
            }
        }
    }

    if (showHistoryDialog) {
        ChatHistoryDialog(
            sessions = uiState.sessions,
            currentSessionId = uiState.currentSessionId,
            onSelect = { sessionId ->
                viewModel.selectSession(sessionId)
                showHistoryDialog = false
            },
            onDelete = viewModel::deleteSession,
            onClearAll = {
                viewModel.clearAllSessions()
                showHistoryDialog = false
            },
            onNewChat = {
                viewModel.newChat()
                showHistoryDialog = false
            },
            onDismiss = { showHistoryDialog = false },
        )
    }

    if (showKeyDialog) {
        ApiKeyDialog(
            viewModel = keyViewModel,
            configured = isConfigured,
            onDismiss = { showKeyDialog = false },
        )
    }
}

/** 顶部右上角圆形操作按钮：浅灰圆底 + 清晰深色图标（参考元宝 / 豆包）。 */
@Composable
private fun AiTopActionButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color = SaltTheme.colors.text,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .padding(start = 2.dp)
            .size(36.dp)
            .clip(CircleShape)
            .background(SaltTheme.colors.subBackground)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(18.dp),
        )
    }
}

/** AI 功能开关：保存笔记时按内容自动生成简短标签（≤4 字、贴合内容、优先复用现有标签）。 */
@Composable
private fun AutoTagSettingCard() {
    val palette = LocalAppPalette.current
    val enabled by SharedPreferencesUtils.aiAutoTag.collectAsState(false)
    val scope = rememberCoroutineScope()

    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(palette.soft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(modifier = Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.ai_auto_tag_title),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SaltTheme.colors.text,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.ai_auto_tag_desc),
                    fontSize = 11.5.sp,
                    color = SaltTheme.colors.subText,
                )
            }
            Switch(
                checked = enabled,
                onCheckedChange = { checked ->
                    scope.launch { SharedPreferencesUtils.updateAiAutoTag(checked) }
                },
                colors = SwitchDefaults.colors(
                    checkedTrackColor = palette.strong,
                    checkedThumbColor = Color.White,
                ),
            )
        }
    }
}

/** 顶部双工作区分段 Tab：灰底胶囊容器 + 白色浮起选中块（参考元宝 / 豆包）。 */
@Composable
private fun AiWorkTabs(selectedTab: Int, onSelect: (Int) -> Unit) {
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .height(44.dp)
            .clip(RoundedCornerShape(50))
            .background(SaltTheme.colors.subBackground)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        val tabs = listOf(
            Icons.Outlined.AutoAwesome to R.string.ai_tab_summary,
            Icons.Outlined.LocalOffer to R.string.ai_tab_tag,
        )
        tabs.forEachIndexed { index, (icon, labelRes) ->
            val selected = selectedTab == index
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .shadow(if (selected) 3.dp else 0.dp, RoundedCornerShape(50))
                    .clip(RoundedCornerShape(50))
                    .background(if (selected) SaltTheme.colors.background else Color.Transparent)
                    .clickable { onSelect(index) },
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) palette.primary else SaltTheme.colors.subText,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(labelRes),
                        fontSize = 13.5.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) SaltTheme.colors.text else SaltTheme.colors.subText,
                    )
                }
            }
        }
    }
}

/** 工作区一：ChatGPT / 元宝风格持续对话，保留全部历史，底部选择参考时间范围。 */
@OptIn(UnstableSaltApi::class)
@Composable
private fun SummaryWorkspace(
    viewModel: AiSummaryViewModel,
    uiState: AiSummaryUiState,
    onOpenHistory: () -> Unit,
    onShare: (String, String) -> Unit,
) {
    var showRangeDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(uiState.messages.size, uiState.isGenerating) {
        if (uiState.messages.isNotEmpty() || uiState.isGenerating) {
            val target = uiState.messages.size.coerceAtLeast(1) +
                (if (uiState.isGenerating) 1 else 0) - 1
            listState.animateScrollToItem(target)
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(SaltTheme.colors.background)) {
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (uiState.messages.isEmpty()) {
                item {
                    ChatWelcome(
                        onPrompt = viewModel::send,
                        historyCount = uiState.sessions.size,
                        onOpenHistory = onOpenHistory,
                    )
                }
            }
            items(uiState.messages, key = { it.id }) { message ->
                ChatBubble(message = message, onShare = onShare)
            }
            if (uiState.isGenerating) {
                item { ChatThinkingRow() }
            }
        }

        // 底部输入区：时间选择胶囊 + 输入框，点击胶囊弹出时间范围选择框
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SaltTheme.colors.subBackground)
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RangeTrigger(
                    label = stringResource(uiState.range.labelRes),
                    noteCount = uiState.rangeNoteCount,
                    onClick = { showRangeDialog = true },
                )
                Spacer(modifier = Modifier.weight(1f))
                if (uiState.messages.isNotEmpty()) {
                    IconButton(
                        onClick = viewModel::newChat,
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = stringResource(R.string.ai_chat_new),
                            tint = SaltTheme.colors.subText,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                OutlinedTextField(
                    value = uiState.userInput,
                    onValueChange = viewModel::setUserInput,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.ai_chat_input_hint),
                            fontSize = 13.sp,
                            color = SaltTheme.colors.subText,
                        )
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(20.dp),
                    minLines = 1,
                    maxLines = 4,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = SaltTheme.colors.background,
                        unfocusedContainerColor = SaltTheme.colors.background,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent,
                    ),
                )
                Spacer(modifier = Modifier.width(8.dp))
                val canSend = uiState.userInput.isNotBlank() && !uiState.isGenerating
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (canSend) LocalAppPalette.current.primary else SaltTheme.colors.background)
                        .clickable(enabled = canSend) { viewModel.send(uiState.userInput) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Send,
                        contentDescription = stringResource(R.string.ai_chat_send),
                        tint = if (canSend) Color.White else SaltTheme.colors.subText,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }

    if (showRangeDialog) {
        RangePickerDialog(
            current = uiState.range,
            onSelect = viewModel::setRange,
            onDismiss = { showRangeDialog = false },
        )
    }
}

/** 工作区二：标签优化（规则与统计 + 两个独立操作卡），本地规则即时执行，无需 API Key。 */
@OptIn(UnstableSaltApi::class)
@Composable
private fun TagOptimizeWorkspace(viewModel: AiTagViewModel) {
    val state by viewModel.uiState.collectAsState()
    val stats by viewModel.stats.collectAsState()
    val enabled = !state.isRunning && !state.isApplying

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SaltTheme.colors.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // AI 功能开关：保存笔记时按内容自动生成标签
        item { AutoTagSettingCard() }

        // 概览与规则
        item {
            SectionCard {
                SectionHeader(
                    icon = Icons.Outlined.AutoAwesome,
                    title = stringResource(R.string.ai_tag_title),
                    subtitle = stringResource(R.string.ai_tag_overview_sub),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(if (state.usingAi) R.string.ai_tag_mode_ai else R.string.ai_tag_mode_local),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = LocalAppPalette.current.primary,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(R.string.ai_tag_rule_short, R.string.ai_tag_rule_reuse, R.string.ai_tag_rule_relevant)
                        .forEach { res ->
                            RulePill(label = stringResource(res))
                        }
                }
                Spacer(modifier = Modifier.height(12.dp))
                TagStatsRow(stats = stats)
            }
        }

        // 独立操作一：为无标签笔记生成
        item {
            SectionCard {
                SectionHeader(
                    icon = Icons.Outlined.LocalOffer,
                    title = stringResource(R.string.ai_tag_generate_missing),
                    subtitle = stringResource(R.string.ai_tag_generate_desc),
                )
                Spacer(modifier = Modifier.height(12.dp))
                TextButton(
                    onClick = viewModel::generateMissingTags,
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth(),
                    text = when {
                        state.isRunning && state.lastAction == AiTagAction.GENERATE_MISSING ->
                            stringResource(R.string.ai_generating)
                        state.lastAction == AiTagAction.GENERATE_MISSING && state.message != null ->
                            stringResource(R.string.ai_tag_generate_again)
                        else -> stringResource(R.string.ai_tag_generate_start)
                    },
                )
                if (state.lastAction == AiTagAction.GENERATE_MISSING) {
                    TagActionFeedback(
                        state = state,
                        showChangeList = true,
                        onApply = viewModel::applyPending,
                        reasonLabel = AiTagViewModel::reasonLabel,
                    )
                }
            }
        }

        // 独立操作二：优化所有现有标签
        item {
            SectionCard {
                SectionHeader(
                    icon = Icons.Outlined.AutoAwesome,
                    title = stringResource(R.string.ai_tag_optimize_all),
                    subtitle = stringResource(R.string.ai_tag_optimize_desc),
                )
                Spacer(modifier = Modifier.height(12.dp))
                TextButton(
                    onClick = viewModel::regenerateAllTags,
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth(),
                    text = when {
                        state.isRunning && state.lastAction == AiTagAction.REGENERATE_ALL ->
                            stringResource(R.string.ai_generating)
                        state.lastAction == AiTagAction.REGENERATE_ALL && state.message != null ->
                            stringResource(R.string.ai_tag_optimize_again)
                        else -> stringResource(R.string.ai_tag_optimize_start)
                    },
                )
                if (state.lastAction == AiTagAction.REGENERATE_ALL) {
                    TagActionFeedback(
                        state = state,
                        showChangeList = true,
                        onApply = viewModel::applyPending,
                        reasonLabel = AiTagViewModel::reasonLabel,
                    )
                }
            }
        }

        // 独立操作三：精简小标签并清理空标签
        item {
            SectionCard {
                SectionHeader(
                    icon = Icons.Outlined.FilterList,
                    title = stringResource(R.string.ai_tag_simplify),
                    subtitle = stringResource(R.string.ai_tag_simplify_desc),
                )
                Spacer(modifier = Modifier.height(12.dp))
                TextButton(
                    onClick = viewModel::previewSimplifyTags,
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth(),
                    text = when {
                        state.isRunning && state.lastAction == AiTagAction.SIMPLIFY_TAGS ->
                            stringResource(R.string.ai_generating)
                        state.lastAction == AiTagAction.SIMPLIFY_TAGS && state.message != null ->
                            stringResource(R.string.ai_tag_simplify_again)
                        else -> stringResource(R.string.ai_tag_simplify_start)
                    },
                )
                if (state.lastAction == AiTagAction.SIMPLIFY_TAGS) {
                    TagActionFeedback(
                        state = state,
                        showChangeList = true,
                        onApply = viewModel::applyPending,
                        reasonLabel = AiTagViewModel::reasonLabel,
                        applyHintRes = R.string.ai_tag_simplify_apply_hint,
                        appliedRes = R.string.ai_tag_simplify_applied,
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
private fun RulePill(label: String) {
    val palette = LocalAppPalette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(palette.soft)
            .padding(horizontal = 11.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.primary,
        )
    }
}

@Composable
private fun TagStatsRow(stats: AiTagStats) {
    val palette = LocalAppPalette.current
    val items = listOf(
        stats.untaggedNotes to R.string.ai_tag_stat_untagged,
        stats.totalTags to R.string.ai_tag_stat_total,
        stats.totalNotes to R.string.ai_tag_stat_notes,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { (count, labelRes) ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SaltTheme.colors.background)
                    .padding(vertical = 11.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = count.toString(),
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.primary,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = stringResource(labelRes),
                    fontSize = 10.5.sp,
                    color = SaltTheme.colors.subText,
                )
            }
        }
    }
}

@Composable
private fun TagActionFeedback(
    state: AiTagUiState,
    showChangeList: Boolean,
    onApply: () -> Unit,
    reasonLabel: (com.ldlywt.note.ai.TagChangeReason) -> String,
    applyHintRes: Int = R.string.ai_tag_apply_hint,
    appliedRes: Int = R.string.ai_tag_applied,
) {
    if (state.isRunning) {
        Spacer(modifier = Modifier.height(12.dp))
        if (state.total > 0) {
            LinearProgressIndicator(
                progress = { state.done.toFloat() / state.total.coerceAtLeast(1) },
                modifier = Modifier.fillMaxWidth(),
                color = SaltTheme.colors.highlight,
                trackColor = SaltTheme.colors.background,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.ai_tag_progress, state.done, state.total),
                style = SaltTheme.textStyles.sub,
                fontSize = 12.sp,
                color = SaltTheme.colors.subText,
            )
        } else {
            Text(
                text = stringResource(R.string.ai_generating_hint),
                style = SaltTheme.textStyles.sub,
                fontSize = 12.sp,
                color = SaltTheme.colors.subText,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
    }

    state.summary?.let { summary ->
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = summary,
            style = SaltTheme.textStyles.sub,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            color = SaltTheme.colors.highlight,
        )
    }
    state.message?.let { msg ->
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = msg,
            style = SaltTheme.textStyles.sub,
            fontSize = 12.sp,
            color = SaltTheme.colors.subText,
        )
    }
    state.error?.let { err ->
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = err,
            style = SaltTheme.textStyles.sub,
            fontSize = 12.sp,
            color = Color(0xFFD34242),
        )
    }

    if (showChangeList && state.changes.isNotEmpty()) {
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.ai_tag_result_title, state.changes.size),
            style = SaltTheme.textStyles.sub,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = SaltTheme.colors.text,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 320.dp)
                .verticalScroll(rememberScrollState())
                .clip(RoundedCornerShape(12.dp))
                .background(SaltTheme.colors.background)
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            state.changes.forEachIndexed { index, change ->
                Text(
                    text = "${index + 1}. 原 ${change.from?.let { "#$it" } ?: "无标签"}  →  新 #${change.to}",
                    style = SaltTheme.textStyles.sub,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SaltTheme.colors.text,
                )
                Text(
                    text = "    原因：${reasonLabel(change.reason)}" +
                        if (change.sample.isNotBlank()) " ｜ ${change.sample}" else "",
                    style = SaltTheme.textStyles.sub,
                    fontSize = 11.sp,
                    color = SaltTheme.colors.subText,
                )
                if (index != state.changes.lastIndex) {
                    Spacer(modifier = Modifier.height(7.dp))
                }
            }
        }
    }

    if (showChangeList && state.pendingCount > 0) {
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = stringResource(applyHintRes),
            fontSize = 11.5.sp,
            color = SaltTheme.colors.subText,
        )
        Spacer(modifier = Modifier.height(8.dp))
        if (state.applied) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(LocalAppPalette.current.soft)
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(appliedRes),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = LocalAppPalette.current.primary,
                )
            }
        } else {
            TextButton(
                onClick = onApply,
                enabled = !state.isApplying,
                modifier = Modifier.fillMaxWidth(),
                text = if (state.isApplying) {
                    stringResource(R.string.ai_tag_applying)
                } else {
                    stringResource(R.string.ai_tag_apply, state.pendingCount)
                },
                textColor = Color.White,
                backgroundColor = LocalAppPalette.current.primary,
            )
        }
    }
}

/** 通用内容卡片：统一圆角、背景与内边距，让各区块视觉节奏一致。 */
@Composable
private fun SectionCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(SaltTheme.colors.subBackground)
            .padding(16.dp),
        content = content,
    )
}

@Composable
private fun SectionHeader(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(SaltTheme.colors.highlight.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = SaltTheme.colors.highlight,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(
                text = title,
                style = SaltTheme.textStyles.main,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = SaltTheme.colors.text,
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = SaltTheme.textStyles.sub,
                    fontSize = 12.sp,
                    color = SaltTheme.colors.subText,
                )
            }
        }
    }
}

/**
 * DeepSeek API Key 配置弹框：从右上角 Key 按钮触发，保存/替换/移除 Key 并测试连通性。
 */
@OptIn(UnstableSaltApi::class)
@Composable
private fun ApiKeyDialog(
    viewModel: AiSettingsViewModel,
    configured: Boolean,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val testState by viewModel.testState.collectAsState()
    var draft by remember { mutableStateOf("") }
    val isTesting = testState is AiConnectionTest.Testing

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(SaltTheme.colors.subBackground)
                .padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionHeader(
                    icon = Icons.Outlined.VpnKey,
                    title = stringResource(R.string.ai_key_title),
                    subtitle = stringResource(if (configured) R.string.ai_key_saved else R.string.ai_key_sub),
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.back),
                        tint = SaltTheme.colors.subText,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            ItemEditPassword(
                text = draft,
                onChange = {
                    draft = it
                    viewModel.clearTestResult()
                },
                hint = if (configured) stringResource(R.string.ai_key_replace_hint) else stringResource(R.string.ai_key_placeholder),
            )

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TextButton(
                    onClick = {
                        scope.launch {
                            SharedPreferencesUtils.updateDeepSeekApiKey(draft)
                            draft = ""
                        }
                    },
                    enabled = draft.isNotBlank(),
                    modifier = Modifier.weight(1f),
                    text = if (configured) stringResource(R.string.ai_key_update) else stringResource(R.string.ai_key_save),
                )
                if (configured) {
                    TextButton(
                        onClick = {
                            scope.launch {
                                SharedPreferencesUtils.updateDeepSeekApiKey(null)
                                draft = ""
                            }
                        },
                        modifier = Modifier.weight(1f),
                        text = stringResource(R.string.ai_key_remove),
                        textColor = SaltTheme.colors.subText,
                        backgroundColor = SaltTheme.colors.background,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            TextButton(
                onClick = { viewModel.testConnection(draft) },
                enabled = !isTesting && (draft.isNotBlank() || configured),
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(if (isTesting) R.string.ai_key_testing else R.string.ai_key_test),
                textColor = Color.White,
                backgroundColor = LocalAppPalette.current.primary,
            )

            when (val result = testState) {
                is AiConnectionTest.Success -> Text(
                    text = stringResource(R.string.ai_key_test_success),
                    style = SaltTheme.textStyles.sub.copy(fontSize = 12.sp),
                    color = SaltTheme.colors.highlight,
                    modifier = Modifier.padding(top = 10.dp),
                )
                is AiConnectionTest.Failure -> Text(
                    text = stringResource(R.string.ai_key_test_failure, result.message),
                    style = SaltTheme.textStyles.sub.copy(fontSize = 12.sp),
                    color = Color(0xFFD34242),
                    modifier = Modifier.padding(top = 10.dp),
                )
                else -> Unit
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.ai_key_privacy),
                style = SaltTheme.textStyles.sub.copy(fontSize = 11.sp),
                color = SaltTheme.colors.subText,
            )
        }
    }
}

/** 输入框上方的时间范围入口，点击弹出选择弹框。 */
@Composable
private fun RangeTrigger(
    label: String,
    noteCount: Int,
    onClick: () -> Unit,
) {
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(99.dp))
            .background(palette.soft)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Outlined.DateRange,
            contentDescription = null,
            tint = palette.primary,
            modifier = Modifier.size(15.dp),
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            color = palette.primary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = stringResource(R.string.ai_range_note_count, noteCount),
            color = palette.primary.copy(alpha = 0.85f),
            fontSize = 10.5.sp,
        )
        Spacer(modifier = Modifier.width(2.dp))
        Icon(
            imageVector = Icons.Outlined.KeyboardArrowDown,
            contentDescription = null,
            tint = palette.primary,
            modifier = Modifier.size(15.dp),
        )
    }
}

/** 时间范围选择弹框：AI 仅依据所选时间段内的笔记回答。 */
@Composable
private fun RangePickerDialog(
    current: SummaryRange,
    onSelect: (SummaryRange) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalAppPalette.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(SaltTheme.colors.subBackground)
                .padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionHeader(
                    icon = Icons.Outlined.DateRange,
                    title = stringResource(R.string.ai_chat_range_dialog_title),
                    subtitle = stringResource(R.string.ai_chat_range_dialog_sub),
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.back),
                        tint = SaltTheme.colors.subText,
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            SummaryRange.entries.forEach { range ->
                val selected = range == current
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) palette.soft else Color.Transparent)
                        .clickable {
                            onSelect(range)
                            onDismiss()
                        }
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(range.labelRes),
                        fontSize = 14.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        color = if (selected) palette.primary else SaltTheme.colors.text,
                        modifier = Modifier.weight(1f),
                    )
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(palette.primary),
                        )
                    }
                }
            }
        }
    }
}

/** 空对话时的欢迎态与快捷提问。 */
@Composable
private fun ChatWelcome(
    onPrompt: (String) -> Unit,
    historyCount: Int = 0,
    onOpenHistory: () -> Unit = {},
) {
    val palette = LocalAppPalette.current
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(palette.soft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size(26.dp),
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.ai_chat_welcome_title),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = SaltTheme.colors.text,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = stringResource(R.string.ai_chat_welcome_sub),
            fontSize = 12.5.sp,
            color = SaltTheme.colors.subText,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(18.dp))
        listOf(
            R.string.ai_chat_prompt_summary,
            R.string.ai_chat_prompt_focus,
            R.string.ai_chat_prompt_todo,
        ).forEach { res ->
            val label = stringResource(res)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(SaltTheme.colors.subBackground)
                    .clickable { onPrompt(label) }
                    .padding(horizontal = 14.dp, vertical = 11.dp),
            ) {
                Text(
                    text = label,
                    fontSize = 13.sp,
                    color = SaltTheme.colors.text,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
        if (historyCount > 0) {
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.soft)
                    .clickable(onClick = onOpenHistory)
                    .padding(horizontal = 14.dp, vertical = 11.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.History,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${stringResource(R.string.ai_chat_history)}  ($historyCount)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primary,
                    )
                }
            }
        }
    }
}

/** 对话历史弹框：列出本机保存的全部会话，支持继续提问、删除单条与清空全部。 */
@OptIn(UnstableSaltApi::class)
@Composable
private fun ChatHistoryDialog(
    sessions: List<ChatSession>,
    currentSessionId: Long?,
    onSelect: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onClearAll: () -> Unit,
    onNewChat: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalAppPalette.current
    val formatter = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(SaltTheme.colors.subBackground)
                .padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionHeader(
                    icon = Icons.Outlined.History,
                    title = stringResource(R.string.ai_chat_history),
                    subtitle = stringResource(R.string.ai_chat_history_sub),
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.back),
                        tint = SaltTheme.colors.subText,
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            if (sessions.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(88.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.ai_chat_history_empty),
                        fontSize = 13.sp,
                        color = SaltTheme.colors.subText,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(sessions, key = { it.id }) { session ->
                        val active = session.id == currentSessionId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) palette.soft else SaltTheme.colors.background)
                                .clickable { onSelect(session.id) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = session.title,
                                    fontSize = 13.5.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                    color = if (active) palette.primary else SaltTheme.colors.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "${formatter.format(session.updatedAt)}  ·  " +
                                        stringResource(R.string.ai_chat_session_messages, session.messages.size),
                                    fontSize = 11.sp,
                                    color = SaltTheme.colors.subText,
                                )
                            }
                            IconButton(
                                onClick = { onDelete(session.id) },
                                modifier = Modifier.size(30.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = stringResource(R.string.ai_chat_delete_session),
                                    tint = SaltTheme.colors.subText,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(
                    onClick = onNewChat,
                    modifier = Modifier.weight(1f),
                    text = stringResource(R.string.ai_chat_new),
                    textColor = Color.White,
                    backgroundColor = palette.primary,
                )
                if (sessions.isNotEmpty()) {
                    TextButton(
                        onClick = onClearAll,
                        modifier = Modifier.weight(1f),
                        text = stringResource(R.string.ai_chat_clear_all_history),
                        textColor = SaltTheme.colors.subText,
                        backgroundColor = SaltTheme.colors.background,
                    )
                }
            }
        }
    }
}

/** 单条对话气泡：用户右侧主题色气泡，AI 左侧带头像与 Markdown 内容。 */
@Composable
private fun ChatBubble(
    message: ChatMessage,
    onShare: (String, String) -> Unit,
) {
    val palette = LocalAppPalette.current
    val shareTitle = stringResource(R.string.ai_summary)
    if (message.isUser) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Column(horizontalAlignment = Alignment.End, modifier = Modifier.fillMaxWidth(0.86f)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp))
                        .background(palette.primary)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = message.content,
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        color = Color.White,
                    )
                }
                message.rangeLabel?.let {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.ai_chat_source, it, message.noteCount),
                        fontSize = 10.5.sp,
                        color = SaltTheme.colors.subText,
                    )
                }
            }
        }
    } else {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(palette.soft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(16.dp),
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp, 18.dp, 18.dp, 18.dp))
                        .background(
                            if (message.isError) Color(0xFFD34242).copy(alpha = 0.10f)
                            else SaltTheme.colors.subBackground,
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Column {
                        MarkdownText(
                            markdown = message.content,
                            style = SaltTheme.textStyles.paragraph.copy(
                                fontSize = 14.sp,
                                lineHeight = 22.sp,
                                color = if (message.isError) Color(0xFFD34242) else SaltTheme.colors.text,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (!message.isError && message.content.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                IconButton(
                                    onClick = { onShare(shareTitle, message.content) },
                                    modifier = Modifier.size(26.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Share,
                                        contentDescription = stringResource(R.string.share),
                                        tint = SaltTheme.colors.subText,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                if (message.rangeLabel != null && message.noteCount > 0) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.ai_chat_source, message.rangeLabel, message.noteCount),
                        fontSize = 10.5.sp,
                        color = SaltTheme.colors.subText,
                    )
                }
            }
        }
    }
}

/** AI 生成中的气泡。 */
@Composable
private fun ChatThinkingRow() {
    val palette = LocalAppPalette.current
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(palette.soft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp, 18.dp, 18.dp, 18.dp))
                .background(SaltTheme.colors.subBackground)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                color = palette.primary,
                strokeWidth = 2.dp,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.ai_chat_thinking),
                fontSize = 12.5.sp,
                color = SaltTheme.colors.subText,
            )
        }
    }
}
