package com.ldlywt.note.ui.page.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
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
import com.ldlywt.note.ai.AiSummaryViewModel
import com.ldlywt.note.ai.AiTagAction
import com.ldlywt.note.ai.AiTagStats
import com.ldlywt.note.ai.AiTagUiState
import com.ldlywt.note.ai.AiTagViewModel
import com.ldlywt.note.ai.ChatMessage
import com.ldlywt.note.ai.ChatSession
import com.ldlywt.note.ai.SummaryRange
import com.ldlywt.note.component.RYScaffold
import com.ldlywt.note.ui.page.home.MoreMenuItem
import com.ldlywt.note.ui.page.main.WorkBuddyTopBar
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
import com.ldlywt.note.ui.page.share.AiShareHolder
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.toDate
import com.moriafly.salt.ui.ItemEditPassword
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.TextButton
import com.moriafly.salt.ui.UnstableSaltApi
import com.moriafly.salt.ui.popup.PopupMenu
import dev.jeziellago.compose.markdowntext.MarkdownText
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * AI 页（架构二 · 智能仪表盘）：洞察优先的单页信息架构。
 * - 顶部统计卡：本周笔记 / 现有标签 / 待处理（无标签）；
 * - AI 洞察：写作趋势与无标签提醒，点击直达对应动作；
 * - 快捷生成：月度回顾 / 每周小结 / 待办梳理 / 标签清理 2×2 网格；
 * - 标签任务中心：三个批量操作以任务行卡聚合，进度与结果就地展开；
 * - 底部输入区常驻：发送后进入对话视图，左上角可返回洞察。
 */
@OptIn(UnstableSaltApi::class)
@Composable
fun AiSummaryPage(
    navController: NavHostController,
    onOpenDrawer: () -> Unit = { navController.debouncedPopBackStack() },
    onSwitchToNotes: () -> Unit = { navController.debouncedPopBackStack() },
    isEmbedded: Boolean = false,
) {
    val viewModel: AiSummaryViewModel = hiltViewModel()
    val keyViewModel: AiSettingsViewModel = hiltViewModel()
    val tagViewModel: AiTagViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsState()
    val tagState by tagViewModel.uiState.collectAsState()
    val tagStats by tagViewModel.stats.collectAsState()
    val isConfigured by viewModel.isConfigured.collectAsState()
    var showKeyDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var showRangeDialog by remember { mutableStateOf(false) }
    // 对话视图开关：仪表盘为默认主页，发送消息 / 打开历史后进入对话
    var chatOpen by remember { mutableStateOf(false) }

    // Plus 守卫：DataStore 是异步的，不能用 collectAsState(false) 的初始值判断，
    // 否则从侧边栏正常进入（已激活）时首帧仍为 false，会被误弹回导致跳不过去。
    // 主页内嵌（底部 AI tab / 顶栏切换）时不弹出导航栈。
    LaunchedEffect(Unit) {
        if (!isEmbedded && !SharedPreferencesUtils.proActivated.first()) {
            navController.debouncedPopBackStack()
        }
    }

    RYScaffold(
        navController = null,
        // 参考图风格顶栏：左菜单 + 笔记/AI 分段胶囊 + 右更多（操作收进弹框），无返回键
        customTopBar = {
            WorkBuddyTopBar(
                selectedTab = 1,
                onOpenDrawer = onOpenDrawer,
                onSelectTab = { if (it == 0) onSwitchToNotes() },
                moreMenu = { expanded, onDismissRequest ->
                    PopupMenu(
                        expanded = expanded,
                        onDismissRequest = onDismissRequest,
                        modifier = Modifier.width(200.dp),
                        offset = DpOffset((-8).dp, 8.dp)
                    ) {
                        MoreMenuItem(
                            text = stringResource(uiState.range.labelRes),
                            icon = Icons.Outlined.DateRange,
                        ) {
                            onDismissRequest()
                            showRangeDialog = true
                        }
                        MoreMenuItem(
                            text = stringResource(R.string.ai_chat_history),
                            icon = Icons.Outlined.History,
                        ) {
                            onDismissRequest()
                            showHistoryDialog = true
                        }
                        MoreMenuItem(
                            text = stringResource(R.string.ai_key_title),
                            icon = Icons.Outlined.VpnKey,
                            selected = isConfigured,
                        ) {
                            onDismissRequest()
                            showKeyDialog = true
                        }
                    }
                }
            )
        },
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            val inChat = chatOpen && uiState.messages.isNotEmpty()
            if (inChat) {
                ChatView(
                    uiState = uiState,
                    onBack = { chatOpen = false },
                    onOpenRange = { showRangeDialog = true },
                    onShare = { title, markdown ->
                        AiShareHolder.set(title, markdown)
                        navController.navigate(Screen.ShareAi)
                    },
                )
            } else {
                Dashboard(
                    summaryState = uiState,
                    tagState = tagState,
                    tagStats = tagStats,
                    onQuickPrompt = { prompt ->
                        viewModel.send(prompt)
                        chatOpen = true
                    },
                    onRunGenerate = tagViewModel::generateMissingTags,
                    onRunOptimize = tagViewModel::regenerateAllTags,
                    onRunSimplify = tagViewModel::previewSimplifyTags,
                    onApplyPending = tagViewModel::applyPending,
                )
            }

            // 底部输入区常驻：白色「＋」新对话 + 白色圆角输入条 + 主题色发送键
            AiBottomInput(
                text = uiState.userInput,
                onTextChange = viewModel::setUserInput,
                isGenerating = uiState.isGenerating,
                onNewChat = {
                    viewModel.newChat()
                    chatOpen = false
                },
                onSend = { input ->
                    viewModel.send(input)
                    chatOpen = true
                },
            )
        }
    }

    if (showHistoryDialog) {
        ChatHistoryDialog(
            sessions = uiState.sessions,
            currentSessionId = uiState.currentSessionId,
            onSelect = { sessionId ->
                viewModel.selectSession(sessionId)
                showHistoryDialog = false
                chatOpen = true
            },
            onDelete = viewModel::deleteSession,
            onClearAll = {
                viewModel.clearAllSessions()
                showHistoryDialog = false
            },
            onNewChat = {
                viewModel.newChat()
                showHistoryDialog = false
                chatOpen = false
            },
            onDismiss = { showHistoryDialog = false },
        )
    }

    if (showRangeDialog) {
        RangePickerDialog(
            current = uiState.range,
            rangeCounts = uiState.rangeCounts,
            onSelect = viewModel::setRange,
            onDismiss = { showRangeDialog = false },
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

/** 仪表盘主体：统计卡 + AI 洞察 + 快捷生成 + 标签任务中心 + 自动标签开关。 */
@Composable
private fun Dashboard(
    summaryState: AiSummaryUiState,
    tagState: AiTagUiState,
    tagStats: AiTagStats,
    onQuickPrompt: (String) -> Unit,
    onRunGenerate: () -> Unit,
    onRunOptimize: () -> Unit,
    onRunSimplify: () -> Unit,
    onApplyPending: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SaltTheme.colors.background),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // 顶部统计卡：本周笔记 / 现有标签 / 待处理
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard(
                    count = summaryState.weeklyNoteCount,
                    label = stringResource(R.string.ai_dash_week_notes),
                    modifier = Modifier.weight(1f),
                )
                StatCard(
                    count = tagStats.totalTags,
                    label = stringResource(R.string.ai_tag_stat_total),
                    modifier = Modifier.weight(1f),
                )
                StatCard(
                    count = tagStats.untaggedNotes,
                    label = stringResource(R.string.ai_dash_pending),
                    warn = tagStats.untaggedNotes > 0,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // AI 洞察
        item {
            SectionLabel(title = stringResource(R.string.ai_dash_insight_title))
            Spacer(modifier = Modifier.height(8.dp))
            val weeklyPrompt = stringResource(R.string.ai_quick_weekly_prompt)
            InsightCard(
                icon = Icons.Outlined.TrendingUp,
                text = stringResource(
                    R.string.ai_insight_trend,
                    summaryState.weeklyNoteCount,
                    summaryState.lastWeekNoteCount,
                ),
                onClick = { onQuickPrompt(weeklyPrompt) },
            )
            Spacer(modifier = Modifier.height(8.dp))
            // 无标签笔记为 0 时不展示提醒，也不提供生成标签入口
            if (tagStats.untaggedNotes > 0) {
                InsightCard(
                    icon = Icons.Outlined.LocalOffer,
                    warn = true,
                    text = stringResource(R.string.ai_insight_untagged, tagStats.untaggedNotes),
                    onClick = onRunGenerate,
                )
            }
        }

        // 快捷生成 2×2
        item {
            SectionLabel(title = stringResource(R.string.ai_quick_title))
            Spacer(modifier = Modifier.height(8.dp))
            val monthlyPrompt = stringResource(R.string.ai_quick_monthly_prompt)
            val weeklyPrompt = stringResource(R.string.ai_quick_weekly_prompt)
            val todoPrompt = stringResource(R.string.ai_chat_prompt_todo)
            val quickItems = listOf(
                Triple(R.string.ai_quick_monthly, monthlyPrompt, Icons.AutoMirrored.Outlined.EventNote),
                Triple(R.string.ai_quick_weekly, weeklyPrompt, Icons.Outlined.DateRange),
                Triple(R.string.ai_quick_todo, todoPrompt, Icons.Outlined.CheckCircleOutline),
                Triple(R.string.ai_quick_tag, "", Icons.Outlined.LocalOffer),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickCard(
                    icon = quickItems[0].third,
                    label = stringResource(quickItems[0].first),
                    modifier = Modifier.weight(1f),
                    onClick = { onQuickPrompt(quickItems[0].second) },
                )
                QuickCard(
                    icon = quickItems[1].third,
                    label = stringResource(quickItems[1].first),
                    modifier = Modifier.weight(1f),
                    onClick = { onQuickPrompt(quickItems[1].second) },
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickCard(
                    icon = quickItems[2].third,
                    label = stringResource(quickItems[2].first),
                    modifier = Modifier.weight(1f),
                    onClick = { onQuickPrompt(quickItems[2].second) },
                )
                QuickCard(
                    icon = quickItems[3].third,
                    label = stringResource(quickItems[3].first),
                    modifier = Modifier.weight(1f),
                    onClick = onRunSimplify,
                )
            }
        }

        // 标签任务中心
        item {
            TagTaskCenter(
                tagState = tagState,
                tagStats = tagStats,
                onRunGenerate = onRunGenerate,
                onRunOptimize = onRunOptimize,
                onRunSimplify = onRunSimplify,
                onApplyPending = onApplyPending,
            )
        }

        // 自动标签开关
        item { AutoTagSettingCard() }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

/** 统计卡：大数字 + 小标签；待处理 > 0 时橙色警示。 */
@Composable
private fun StatCard(
    count: Int,
    label: String,
    modifier: Modifier = Modifier,
    warn: Boolean = false,
) {
    val palette = LocalAppPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (warn) Color(0xFFC77742).copy(alpha = 0.10f)
                else SaltTheme.colors.subBackground
            )
            .padding(horizontal = 12.dp, vertical = 13.dp),
    ) {
        Text(
            text = count.toString(),
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
            color = if (warn) Color(0xFFC77742) else palette.primary,
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            fontSize = 10.5.sp,
            color = SaltTheme.colors.subText,
        )
    }
}

/** 区块标题（AI 洞察 / 快捷生成）。 */
@Composable
private fun SectionLabel(title: String) {
    Text(
        text = title,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        color = SaltTheme.colors.text,
        modifier = Modifier.padding(start = 2.dp),
    )
}

/** 洞察行卡：左侧圆形图标 + 一句话洞察 + 右箭头，整行点击直达动作。 */
@Composable
private fun InsightCard(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit,
    warn: Boolean = false,
) {
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SaltTheme.colors.subBackground)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (warn) Color(0xFFC77742).copy(alpha = 0.12f) else palette.soft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (warn) Color(0xFFC77742) else palette.primary,
                modifier = Modifier.size(17.dp),
            )
        }
        Text(
            text = text,
            fontSize = 12.5.sp,
            color = SaltTheme.colors.text,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = Icons.Outlined.KeyboardArrowDown,
            contentDescription = null,
            tint = SaltTheme.colors.subText,
            modifier = Modifier
                .size(15.dp)
                .rotate(-90f),
        )
    }
}

/** 快捷生成卡：绿色图标 + 名称，2×2 网格单元。 */
@Composable
private fun QuickCard(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val palette = LocalAppPalette.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(SaltTheme.colors.subBackground)
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.primary,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = SaltTheme.colors.text,
            maxLines = 1,
        )
    }
}

/** 标签任务中心：三个批量操作聚合为任务行卡，进度与结果就地展开。 */
@Composable
private fun TagTaskCenter(
    tagState: AiTagUiState,
    tagStats: AiTagStats,
    onRunGenerate: () -> Unit,
    onRunOptimize: () -> Unit,
    onRunSimplify: () -> Unit,
    onApplyPending: () -> Unit,
) {
    val palette = LocalAppPalette.current
    val enabled = !tagState.isRunning && !tagState.isApplying
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(SaltTheme.colors.subBackground)
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.ai_task_center_title),
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = SaltTheme.colors.text,
                modifier = Modifier.weight(1f),
            )
            if (tagState.isRunning) {
                Text(
                    text = stringResource(R.string.ai_task_running_badge),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(palette.soft)
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        // 无标签笔记为 0 时该任务没有执行意义，直接隐藏
        if (tagStats.untaggedNotes > 0) {
            TaskRow(
                title = stringResource(R.string.ai_task_generate, tagStats.untaggedNotes),
                running = tagState.isRunning && tagState.lastAction == AiTagAction.GENERATE_MISSING,
                enabled = enabled,
                accent = true,
                onClick = onRunGenerate,
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
        TaskRow(
            title = stringResource(R.string.ai_task_optimize),
            running = tagState.isRunning && tagState.lastAction == AiTagAction.REGENERATE_ALL,
            enabled = enabled,
            accent = false,
            onClick = onRunOptimize,
        )
        Spacer(modifier = Modifier.height(8.dp))
        TaskRow(
            title = stringResource(R.string.ai_task_simplify),
            running = tagState.isRunning && tagState.lastAction == AiTagAction.SIMPLIFY_TAGS,
            enabled = enabled,
            accent = false,
            onClick = onRunSimplify,
        )

        if (tagState.lastAction != null) {
            Spacer(modifier = Modifier.height(12.dp))
            TagActionFeedback(
                state = tagState,
                showChangeList = true,
                onApply = onApplyPending,
                reasonLabel = AiTagViewModel::reasonLabel,
            )
        }
    }
}

/** 任务行卡：状态圆点 + 任务标题 + 开始按钮（运行中显示进度圈）。 */
@Composable
private fun TaskRow(
    title: String,
    running: Boolean,
    enabled: Boolean,
    accent: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SaltTheme.colors.background)
            .clickable(enabled = enabled && !running, onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(if (accent) palette.primary else SaltTheme.colors.subText.copy(alpha = 0.4f)),
        )
        Spacer(modifier = Modifier.width(9.dp))
        Text(
            text = title,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            color = SaltTheme.colors.text,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.width(8.dp))
        if (running) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = palette.primary,
                strokeWidth = 2.dp,
            )
        } else {
            Text(
                text = stringResource(R.string.ai_task_start),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (accent) Color.White else SaltTheme.colors.subText,
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(if (accent) palette.primary else Color.Transparent)
                    .let { m ->
                        if (accent) m else m.border(
                            width = 1.dp,
                            color = SaltTheme.colors.subText.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(99.dp),
                        )
                    }
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .clickable(enabled = enabled, onClick = onClick),
            )
        }
    }
}

/** 对话视图：顶部返回洞察 + 时间范围胶囊，下方为持续对话气泡流。 */
@Composable
private fun ChatView(
    uiState: AiSummaryUiState,
    onBack: () -> Unit,
    onOpenRange: () -> Unit,
    onShare: (String, String) -> Unit,
) {
    val listState = rememberLazyListState()

    LaunchedEffect(uiState.messages.size, uiState.isGenerating) {
        if (uiState.messages.isNotEmpty() || uiState.isGenerating) {
            val target = uiState.messages.size.coerceAtLeast(1) +
                (if (uiState.isGenerating) 1 else 0) - 1
            listState.animateScrollToItem(target)
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(SaltTheme.colors.background)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .clickable(onClick = onBack)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = null,
                    tint = SaltTheme.colors.subText,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = stringResource(R.string.ai_back_dashboard),
                    fontSize = 12.5.sp,
                    color = SaltTheme.colors.subText,
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            RangeTrigger(
                label = stringResource(uiState.range.labelRes),
                noteCount = uiState.rangeNoteCount,
                onClick = onOpenRange,
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(uiState.messages, key = { it.id }) { message ->
                ChatBubble(message = message, onShare = onShare)
            }
            if (uiState.isGenerating) {
                item { ChatThinkingRow() }
            }
        }
    }
}

/** AI 功能开关：保存笔记时按内容自动生成简短标签（≤4 字、贴合内容、优先复用现有标签）。 */
@Composable
private fun AutoTagSettingCard() {
    val palette = LocalAppPalette.current
    val enabled by SharedPreferencesUtils.aiAutoTag.collectAsState(false)
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(SaltTheme.colors.subBackground)
            .padding(16.dp),
    ) {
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

/** 底部输入区：白色圆形「＋」新对话 + 白色圆角输入条 + 主题色发送键。 */
@Composable
private fun AiBottomInput(
    text: String,
    onTextChange: (String) -> Unit,
    isGenerating: Boolean,
    onNewChat: () -> Unit,
    onSend: (String) -> Unit,
) {
    val palette = LocalAppPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SaltTheme.colors.background)
            .imePadding()
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(SaltTheme.colors.subBackground)
                    .border(
                        width = 1.dp,
                        color = SaltTheme.colors.subText.copy(alpha = 0.18f),
                        shape = CircleShape,
                    )
                    .clickable(onClick = onNewChat),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    tint = SaltTheme.colors.text,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedTextField(
                value = text,
                onValueChange = onTextChange,
                placeholder = {
                    Text(
                        text = stringResource(R.string.ai_chat_input_hint),
                        fontSize = 13.sp,
                        color = SaltTheme.colors.subText,
                    )
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(24.dp),
                minLines = 1,
                maxLines = 4,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = SaltTheme.colors.subBackground,
                    unfocusedContainerColor = SaltTheme.colors.subBackground,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent,
                ),
            )
            Spacer(modifier = Modifier.width(8.dp))
            val canSend = text.isNotBlank() && !isGenerating
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (canSend) palette.primary else palette.soft)
                    .clickable(enabled = canSend) { onSend(text) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Send,
                    contentDescription = stringResource(R.string.ai_chat_send),
                    tint = if (canSend) Color.White else palette.primary,
                    modifier = Modifier.size(20.dp),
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

/** 时间范围选择弹框：AI 仅依据所选时间段内的笔记回答，逐行显示该范围笔记计数。 */
@Composable
private fun RangePickerDialog(
    current: SummaryRange,
    rangeCounts: Map<SummaryRange, Int>,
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
                    rangeCounts[range]?.let { count ->
                        Text(
                            text = stringResource(R.string.ai_range_note_count, count),
                            fontSize = 11.sp,
                            color = SaltTheme.colors.subText,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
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

/** 通用卡片头部：图标 + 标题 + 副标题，供弹框使用。 */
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

/** 标签操作进度与结果反馈：进度条 + 汇总 + 明细 + 应用按钮。 */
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
