package com.ldlywt.note.ui.page.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.StringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.koin.compose.viewmodel.koinViewModel
import androidx.navigation.NavHostController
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
import com.ldlywt.note.ai.NoteReference
import com.ldlywt.note.ai.TagScopeOption
import com.ldlywt.note.ai.SummaryRange
import com.ldlywt.note.component.RYScaffold
import com.ldlywt.note.ui.page.home.MoreMenuItem
import com.ldlywt.note.ui.page.main.WorkBuddyTopBar
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
import com.ldlywt.note.ui.page.share.AiShareHolder
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.toast
import com.ldlywt.note.shared.resources.*
import com.moriafly.salt.ui.ItemEditPassword
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.TextButton

/** SummaryRange 已迁 shared（不带 R），界面文案在此映射，取值与原枚举一致。 */
private val SummaryRange.labelRes: StringResource
    get() = when (this) {
        SummaryRange.DAYS_7 -> Res.string.ai_range_7_days
        SummaryRange.MONTH_1 -> Res.string.ai_range_month_1
        SummaryRange.MONTHS_3 -> Res.string.ai_range_months_3
        SummaryRange.HALF_YEAR -> Res.string.ai_range_half_year
        SummaryRange.YEAR_1 -> Res.string.ai_range_year_1
        SummaryRange.ALL -> Res.string.ai_range_all
    }
import com.moriafly.salt.ui.UnstableSaltApi
import com.moriafly.salt.ui.popup.PopupMenu
import dev.jeziellago.compose.markdowntext.MarkdownText
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * AI 页（架构二 · 智能仪表盘）：洞察优先的单页信息架构。
 * - 顶部主题色渐变概览卡：本周笔记 / 现有标签 / 待处理（无标签）+ AI 洞察行
 *   （写作趋势与无标签提醒，点击直达对应动作）+「问 AI」进独立聊天页；
 * - 快捷生成：月度回顾 / 每周小结 / 待办梳理 / 标签清理 2×2 网格
 *   （前三项进聊天页自动发送，标签清理就地展开预览）；
 * - 标签任务中心：三个批量操作以任务行卡聚合，进度与结果就地展开。
 * 对话本身在独立聊天页 [AiChatPage]，仪表盘不再塞对话区与输入框。
 */
@OptIn(UnstableSaltApi::class)
@Composable
fun AiSummaryPage(
    navController: NavHostController,
    onOpenDrawer: () -> Unit = { navController.debouncedPopBackStack() },
    onSwitchToNotes: () -> Unit = { navController.debouncedPopBackStack() },
    isEmbedded: Boolean = false,
) {
    val viewModel: AiSummaryViewModel = koinViewModel()
    val keyViewModel: AiSettingsViewModel = koinViewModel()
    val tagViewModel: AiTagViewModel = koinViewModel()
    val uiState by viewModel.uiState.collectAsState()
    val tagState by tagViewModel.uiState.collectAsState()
    val tagStats by tagViewModel.stats.collectAsState()
    val isConfigured by viewModel.isConfigured.collectAsState()
    var showKeyDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var showRangeDialog by remember { mutableStateOf(false) }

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
                            text = stringResource(Res.string.ai_chat_history),
                            icon = Icons.Outlined.History,
                        ) {
                            onDismissRequest()
                            showHistoryDialog = true
                        }
                        MoreMenuItem(
                            text = stringResource(Res.string.ai_key_title),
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
        // 仪表盘只放概览/快捷/任务/开关；对话与输入框在独立聊天页。
        // （此前 Dashboard 的 LazyColumn fillMaxSize 与底部输入框同 Column 又没给 weight，
        // 输入框被挤出屏幕——这次直接拆页，不再共存。）
        Dashboard(
            summaryState = uiState,
            tagState = tagState,
            tagStats = tagStats,
            onQuickPrompt = { prompt ->
                navController.navigate(Screen.AiChat(initialPrompt = prompt))
            },
            onAskAi = { navController.navigate(Screen.AiChat()) },
            onRunGenerate = tagViewModel::generateMissingTags,
            onRunOptimize = tagViewModel::regenerateAllTags,
            onRunSimplify = tagViewModel::previewSimplifyTags,
            onApplyPending = tagViewModel::applyPending,
        )
    }

    if (showHistoryDialog) {
        ChatHistoryDialog(
            sessions = uiState.sessions,
            currentSessionId = uiState.currentSessionId,
            onSelect = { sessionId ->
                showHistoryDialog = false
                navController.navigate(Screen.AiChat(sessionId = sessionId))
            },
            onDelete = viewModel::deleteSession,
            onClearAll = {
                viewModel.clearAllSessions()
                showHistoryDialog = false
            },
            onNewChat = {
                showHistoryDialog = false
                navController.navigate(Screen.AiChat(newChat = true))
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


/**
 * AI 聊天页（独立全屏页）：点「问 AI」/ 快捷生成 / 历史会话进入。
 * 顶栏：返回 + 渐变头像 +「AI 助手」+ 状态小字 + 历史抽屉 / 新对话 / 更多菜单
 * （Key 设置 / 参考范围 / 自动标签 / AI 洞察，复用仪表盘弹框与逻辑）；
 * 输入框上方常驻上下文条（时间范围 + 标签范围 + 手选笔记，真实影响发送）；
 * 空状态能力卡 2×2 + 示例问题；对话气泡带参考笔记卡与操作行。
 * 状态与发送逻辑全部复用 [AiSummaryViewModel]，会话经 AiChatHistoryStore 持久化。
 *
 * 入口动作（newChat / sessionId / initialPrompt）等 historyLoaded 后再执行一次，
 * 避免与 ViewModel 恢复最近会话的异步竞态（自动发送被恢复覆盖、历史被空列表写掉）。
 */
@OptIn(UnstableSaltApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AiChatPage(
    navController: NavHostController,
    sessionId: Long? = null,
    initialPrompt: String? = null,
    newChat: Boolean = false,
) {
    val viewModel: AiSummaryViewModel = koinViewModel()
    val keyViewModel: AiSettingsViewModel = koinViewModel()
    val tagViewModel: AiTagViewModel = koinViewModel()
    val uiState by viewModel.uiState.collectAsState()
    val tagState by tagViewModel.uiState.collectAsState()
    val tagStats by tagViewModel.stats.collectAsState()
    val isConfigured by viewModel.isConfigured.collectAsState()
    val autoTagEnabled by SharedPreferencesUtils.aiAutoTag.collectAsState(false)
    var showKeyDialog by remember { mutableStateOf(false) }
    var showScopeDialog by remember { mutableStateOf(false) }
    var showAddContextDialog by remember { mutableStateOf(false) }
    var showInsightDialog by remember { mutableStateOf(false) }
    var showTagCleanupDialog by remember { mutableStateOf(false) }
    val inputFocusRequester = remember { FocusRequester() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val savedText = stringResource(Res.string.ai_chat_saved_note)
    val saveFailedText = stringResource(Res.string.ai_chat_save_failed)
    val stoppedText = stringResource(Res.string.ai_chat_stopped)
    val weeklyPrompt = stringResource(Res.string.ai_quick_weekly_prompt)

    var entryActionApplied by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(uiState.historyLoaded) {
        if (!uiState.historyLoaded || entryActionApplied) return@LaunchedEffect
        entryActionApplied = true
        when {
            newChat -> viewModel.newChat()
            sessionId != null -> viewModel.selectSession(sessionId)
            !initialPrompt.isNullOrBlank() -> viewModel.send(initialPrompt)
        }
        if (initialPrompt.isNullOrBlank()) {
            runCatching { inputFocusRequester.requestFocus() }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            AiChatHistoryDrawer(
                sessions = uiState.sessions,
                currentSessionId = uiState.currentSessionId,
                onSelect = { selectedId ->
                    viewModel.selectSession(selectedId)
                    scope.launch { drawerState.close() }
                },
                onDelete = viewModel::deleteSession,
                onClearAll = {
                    viewModel.clearAllSessions()
                    scope.launch { drawerState.close() }
                },
                onNewChat = {
                    viewModel.newChat()
                    scope.launch { drawerState.close() }
                },
            )
        },
    ) {
        RYScaffold(
            navController = null,
            customTopBar = {
                AiChatTopBar(
                    isConfigured = isConfigured,
                    autoTagEnabled = autoTagEnabled,
                    onBack = { navController.debouncedPopBackStack() },
                    onOpenHistory = { scope.launch { drawerState.open() } },
                    onNewChat = { viewModel.newChat() },
                    onOpenKey = { showKeyDialog = true },
                    onOpenScope = {
                        viewModel.refreshContextOptions()
                        showScopeDialog = true
                    },
                    onToggleAutoTag = { checked ->
                        scope.launch { SharedPreferencesUtils.updateAiAutoTag(checked) }
                    },
                    onOpenInsight = { showInsightDialog = true },
                )
            },
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // 气泡流占剩余高度，上下文条 + 输入框固定底部——weight 不能省，
                // 否则 fillMaxSize 的列表会把输入框挤出屏幕（仪表盘旧 bug）。
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    ChatView(
                        uiState = uiState,
                        onSendPrompt = { viewModel.send(it) },
                        onTagCleanup = {
                            tagViewModel.previewSimplifyTags()
                            showTagCleanupDialog = true
                        },
                        onShare = { title, markdown ->
                            AiShareHolder.set(title, markdown)
                            navController.navigate(Screen.ShareAi)
                        },
                        onOpenNote = { noteId ->
                            navController.navigate(Screen.MemoPreview(noteId))
                        },
                        onSaveNote = { message ->
                            viewModel.saveAnswerAsNote(message) { saved ->
                                toast(if (saved) savedText else saveFailedText)
                            }
                        },
                        onRegenerate = { viewModel.regenerateLast() },
                        onStop = { viewModel.stopGenerating(stoppedText) },
                    )
                }
                Column(modifier = Modifier.imePadding()) {
                    AiContextBar(
                        uiState = uiState,
                        onClick = {
                            viewModel.refreshContextOptions()
                            showScopeDialog = true
                        },
                        onClearPinned = { viewModel.clearPinnedNotes() },
                    )
                    AiBottomInput(
                        focusRequester = inputFocusRequester,
                        text = uiState.userInput,
                        onTextChange = viewModel::setUserInput,
                        isGenerating = uiState.isGenerating,
                        onAddContext = {
                            viewModel.refreshContextOptions()
                            showAddContextDialog = true
                        },
                        onSend = { input -> viewModel.send(input) },
                        onStop = { viewModel.stopGenerating(stoppedText) },
                    )
                }
            }
        }
    }

    if (showScopeDialog) {
        AiContextScopeDialog(
            uiState = uiState,
            onSelectRange = viewModel::setRange,
            onSelectTag = viewModel::setTagScope,
            onDismiss = { showScopeDialog = false },
        )
    }

    if (showAddContextDialog) {
        AiAddContextDialog(
            uiState = uiState,
            onSelectTag = viewModel::setTagScope,
            onTogglePinned = viewModel::togglePinnedNote,
            onDismiss = { showAddContextDialog = false },
        )
    }

    if (showInsightDialog) {
        AiInsightDialog(
            weeklyNoteCount = uiState.weeklyNoteCount,
            lastWeekNoteCount = uiState.lastWeekNoteCount,
            untaggedNotes = tagStats.untaggedNotes,
            tagState = tagState,
            onAskWeekly = {
                showInsightDialog = false
                viewModel.send(weeklyPrompt)
            },
            onGenerateTags = tagViewModel::generateMissingTags,
            onApplyPending = tagViewModel::applyPending,
            onDismiss = { showInsightDialog = false },
        )
    }

    if (showTagCleanupDialog) {
        AiTagCleanupDialog(
            tagState = tagState,
            onApplyPending = tagViewModel::applyPending,
            onDismiss = { showTagCleanupDialog = false },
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

/**
 * 聊天页顶栏：返回 + 渐变头像 +「AI 助手」+ 状态小字（Key 配置情况如实显示）
 * + 历史抽屉 / 新对话 / 更多菜单（Key 设置、参考范围、自动标签开关、AI 洞察）。
 */
@OptIn(UnstableSaltApi::class)
@Composable
private fun AiChatTopBar(
    isConfigured: Boolean,
    autoTagEnabled: Boolean,
    onBack: () -> Unit,
    onOpenHistory: () -> Unit,
    onNewChat: () -> Unit,
    onOpenKey: () -> Unit,
    onOpenScope: () -> Unit,
    onToggleAutoTag: (Boolean) -> Unit,
    onOpenInsight: () -> Unit,
) {
    val palette = LocalAppPalette.current
    var moreExpanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SaltTheme.colors.background)
            .statusBarsPadding()
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(Res.string.back),
                tint = SaltTheme.colors.text,
            )
        }
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(lerp(palette.primary, Color.Black, 0.28f), palette.primary),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .clickable(enabled = !isConfigured, onClick = onOpenKey),
        ) {
            Text(
                text = stringResource(Res.string.ai_dash_title),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = SaltTheme.colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = stringResource(
                    if (isConfigured) Res.string.ai_chat_status_configured
                    else Res.string.ai_chat_status_unconfigured,
                ),
                fontSize = 11.sp,
                color = if (isConfigured) SaltTheme.colors.subText else Color(0xFFD96A1B),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onOpenHistory, modifier = Modifier.size(40.dp)) {
            Icon(
                imageVector = Icons.Outlined.History,
                contentDescription = stringResource(Res.string.ai_chat_history),
                tint = SaltTheme.colors.text,
                modifier = Modifier.size(21.dp),
            )
        }
        IconButton(onClick = onNewChat, modifier = Modifier.size(40.dp)) {
            Icon(
                imageVector = Icons.Outlined.EditNote,
                contentDescription = stringResource(Res.string.ai_chat_new),
                tint = SaltTheme.colors.text,
                modifier = Modifier.size(22.dp),
            )
        }
        Box {
            IconButton(onClick = { moreExpanded = true }, modifier = Modifier.size(40.dp)) {
                Icon(
                    imageVector = Icons.Outlined.MoreVert,
                    contentDescription = stringResource(Res.string.more),
                    tint = SaltTheme.colors.text,
                    modifier = Modifier.size(21.dp),
                )
            }
            PopupMenu(
                expanded = moreExpanded,
                onDismissRequest = { moreExpanded = false },
                modifier = Modifier.width(230.dp),
                offset = DpOffset((-8).dp, 8.dp),
            ) {
                MoreMenuItem(
                    text = stringResource(Res.string.ai_key_title),
                    icon = Icons.Outlined.VpnKey,
                    selected = isConfigured,
                ) {
                    moreExpanded = false
                    onOpenKey()
                }
                MoreMenuItem(
                    text = stringResource(Res.string.ai_chat_context_title),
                    icon = Icons.Outlined.DateRange,
                ) {
                    moreExpanded = false
                    onOpenScope()
                }
                // 自动标签：菜单内直接开关，复用仪表盘同一偏好
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleAutoTag(!autoTagEnabled) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(SaltTheme.colors.subText.copy(alpha = 0.10f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = SaltTheme.colors.text,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(Res.string.ai_auto_tag_title),
                        color = SaltTheme.colors.text,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = autoTagEnabled,
                        onCheckedChange = onToggleAutoTag,
                        colors = SwitchDefaults.colors(
                            checkedTrackColor = palette.primary,
                            checkedThumbColor = Color.White,
                            uncheckedTrackColor = SaltTheme.colors.subText.copy(alpha = 0.25f),
                            uncheckedThumbColor = Color.White,
                            uncheckedBorderColor = Color.Transparent,
                        ),
                    )
                }
                MoreMenuItem(
                    text = stringResource(Res.string.ai_dash_insight_title),
                    icon = Icons.Outlined.Lightbulb,
                ) {
                    moreExpanded = false
                    onOpenInsight()
                }
            }
        }
    }
}

/**
 * 输入框上方常驻上下文条：「正在参考：{时间范围}笔记 · N篇」+ 标签范围 + 手选数，
 * N 为当前上下文实际会纳入发送的笔记数（与发送同一口径）。点击打开范围弹层。
 */
@Composable
private fun AiContextBar(
    uiState: AiSummaryUiState,
    onClick: () -> Unit,
    onClearPinned: () -> Unit,
) {
    val palette = LocalAppPalette.current
    val pinnedText = if (uiState.pinnedNoteIds.isNotEmpty()) {
        stringResource(Res.string.ai_chat_context_pinned, uiState.pinnedNoteIds.size)
    } else {
        ""
    }
    val label = stringResource(
        Res.string.ai_chat_context_ref,
        stringResource(uiState.range.labelRes),
        uiState.rangeNoteCount,
    ) + (uiState.selectedTag?.let { " · $it" } ?: "") + pinnedText
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SaltTheme.colors.background)
            .padding(horizontal = 14.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(99.dp))
                .background(palette.soft)
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.DateRange,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (uiState.pinnedNoteIds.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(Res.string.cancel),
                    tint = palette.primary,
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onClearPinned),
                )
                Spacer(modifier = Modifier.width(2.dp))
            }
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

/** 卡片底色：浅灰底上的白卡；深色模式走主题次级底。 */
@Composable
private fun aiCardColor(): Color =
    if (LocalAppPalette.current.isDark) SaltTheme.colors.subBackground else Color.White

/** 语义分色：快捷生成 / 任务行图标用，深色模式下提亮（主题色本身走 palette.primary）。 */
@Composable
private fun aiTealAccent(): Color =
    if (LocalAppPalette.current.isDark) Color(0xFF3CC9D1) else Color(0xFF0E8E96)

@Composable
private fun aiOrangeAccent(): Color =
    if (LocalAppPalette.current.isDark) Color(0xFFF0A35E) else Color(0xFFD96A1B)

@Composable
private fun aiPurpleAccent(): Color =
    if (LocalAppPalette.current.isDark) Color(0xFFA986FF) else Color(0xFF7B4FD6)

/** 条目图标：40dp 圆角方形浅 tint 底 + 同色线性图标。 */
@Composable
private fun AiIconBox(icon: ImageVector, accent: Color) {
    val isDark = LocalAppPalette.current.isDark
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = if (isDark) 0.18f else 0.10f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(20.dp),
        )
    }
}

/** 仪表盘主体：渐变概览卡（含 AI 洞察）+ 快捷生成 + 标签任务中心 + 自动标签开关。 */
@Composable
private fun Dashboard(
    summaryState: AiSummaryUiState,
    tagState: AiTagUiState,
    tagStats: AiTagStats,
    onQuickPrompt: (String) -> Unit,
    onAskAi: () -> Unit,
    onRunGenerate: () -> Unit,
    onRunOptimize: () -> Unit,
    onRunSimplify: () -> Unit,
    onApplyPending: () -> Unit,
) {
    val palette = LocalAppPalette.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SaltTheme.colors.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 顶部渐变概览卡：三项真实统计 + AI 洞察（点击直达对应动作）
        item {
            val weeklyPrompt = stringResource(Res.string.ai_quick_weekly_prompt)
            AiOverviewCard(
                weeklyNoteCount = summaryState.weeklyNoteCount,
                totalTags = tagStats.totalTags,
                untaggedNotes = tagStats.untaggedNotes,
                insightTrend = stringResource(
                    Res.string.ai_insight_trend,
                    summaryState.weeklyNoteCount,
                    summaryState.lastWeekNoteCount,
                ),
                // 无标签笔记为 0 时不展示提醒，也不提供生成标签入口
                insightUntagged = if (tagStats.untaggedNotes > 0) {
                    stringResource(Res.string.ai_insight_untagged, tagStats.untaggedNotes)
                } else {
                    null
                },
                onInsightTrendClick = { onQuickPrompt(weeklyPrompt) },
                onInsightUntaggedClick = onRunGenerate,
                onAskAi = onAskAi,
            )
        }

        // 快捷生成 2×2 语义分色大卡
        item {
            SectionLabel(title = stringResource(Res.string.ai_quick_title))
            Spacer(modifier = Modifier.height(10.dp))
            val monthlyPrompt = stringResource(Res.string.ai_quick_monthly_prompt)
            val weeklyPrompt = stringResource(Res.string.ai_quick_weekly_prompt)
            val todoPrompt = stringResource(Res.string.ai_chat_prompt_todo)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickCard(
                    icon = Icons.AutoMirrored.Outlined.EventNote,
                    label = stringResource(Res.string.ai_quick_monthly),
                    desc = stringResource(Res.string.ai_quick_monthly_desc),
                    accent = palette.primary,
                    modifier = Modifier.weight(1f),
                    onClick = { onQuickPrompt(monthlyPrompt) },
                )
                QuickCard(
                    icon = Icons.Outlined.DateRange,
                    label = stringResource(Res.string.ai_quick_weekly),
                    desc = stringResource(Res.string.ai_quick_weekly_desc),
                    accent = aiTealAccent(),
                    modifier = Modifier.weight(1f),
                    onClick = { onQuickPrompt(weeklyPrompt) },
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickCard(
                    icon = Icons.Outlined.CheckCircleOutline,
                    label = stringResource(Res.string.ai_quick_todo),
                    desc = stringResource(Res.string.ai_quick_todo_desc),
                    accent = aiOrangeAccent(),
                    modifier = Modifier.weight(1f),
                    onClick = { onQuickPrompt(todoPrompt) },
                )
                QuickCard(
                    icon = Icons.Outlined.LocalOffer,
                    label = stringResource(Res.string.ai_quick_tag),
                    desc = stringResource(Res.string.ai_quick_tag_desc),
                    accent = aiPurpleAccent(),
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

/**
 * 顶部概览卡：主题色对角渐变（深一号 → primary）+ 半透明圆装饰，圆角 24。
 * 三列真实数据（本周笔记 / 现有标签 / 待处理）+ AI 洞察行 +「问 AI」按钮（进独立聊天页）。
 */
@Composable
private fun AiOverviewCard(
    weeklyNoteCount: Int,
    totalTags: Int,
    untaggedNotes: Int,
    insightTrend: String,
    insightUntagged: String?,
    onInsightTrendClick: () -> Unit,
    onInsightUntaggedClick: () -> Unit,
    onAskAi: () -> Unit,
) {
    val palette = LocalAppPalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 6.dp, shape = RoundedCornerShape(24.dp), clip = false)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(lerp(palette.primary, Color.Black, 0.28f), palette.primary)
                )
            ),
    ) {
        // 半透明圆装饰（裁剪在卡内）
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 60.dp, y = (-80).dp)
                .size(200.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.10f)),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 30.dp, y = 90.dp)
                .size(180.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f)),
        )
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(Res.string.ai_dash_title),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.weight(1f),
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(Color.White)
                        .clickable(onClick = onAskAi)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Send,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = stringResource(Res.string.ai_dash_ask),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primary,
                    )
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                AiOverviewStat(
                    count = weeklyNoteCount,
                    label = stringResource(Res.string.ai_dash_week_notes),
                    modifier = Modifier.weight(1f),
                )
                AiOverviewDivider()
                AiOverviewStat(
                    count = totalTags,
                    label = stringResource(Res.string.ai_tag_stat_total),
                    modifier = Modifier.weight(1f).padding(start = 16.dp),
                )
                AiOverviewDivider()
                AiOverviewStat(
                    count = untaggedNotes,
                    label = stringResource(Res.string.ai_dash_pending),
                    modifier = Modifier.weight(1f).padding(start = 16.dp),
                )
            }
            Spacer(modifier = Modifier.height(18.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.18f)),
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(Res.string.ai_dash_insight_title),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.75f),
            )
            Spacer(modifier = Modifier.height(8.dp))
            AiInsightLine(
                icon = Icons.Outlined.TrendingUp,
                text = insightTrend,
                onClick = onInsightTrendClick,
            )
            if (insightUntagged != null) {
                Spacer(modifier = Modifier.height(10.dp))
                AiInsightLine(
                    icon = Icons.Outlined.LocalOffer,
                    text = insightUntagged,
                    onClick = onInsightUntaggedClick,
                )
            }
        }
    }
}

/** 概览卡单列数据：白字大数字 + 半透明标签。 */
@Composable
private fun AiOverviewStat(count: Int, label: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = count.toString(),
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 13.sp,
            color = Color.White.copy(alpha = 0.75f),
            maxLines = 1,
        )
    }
}

/** 概览卡列间竖分隔线。 */
@Composable
private fun AiOverviewDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(44.dp)
            .background(Color.White.copy(alpha = 0.25f)),
    )
}

/** 概览卡内洞察行：图标 + 一句话 + 右箭头，整行点击直达动作。 */
@Composable
private fun AiInsightLine(icon: ImageVector, text: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            color = Color.White.copy(alpha = 0.92f),
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            imageVector = Icons.Outlined.KeyboardArrowDown,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.6f),
            modifier = Modifier
                .size(15.dp)
                .rotate(-90f),
        )
    }
}

/** 区块标题（快捷生成）。 */
@Composable
private fun SectionLabel(title: String) {
    Text(
        text = title,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        color = SaltTheme.colors.text,
        modifier = Modifier.padding(start = 2.dp),
    )
}

/** 快捷生成大卡：白卡圆角 20 + 语义分色图标 + 标题 + 一行副标题。 */
@Composable
private fun QuickCard(
    icon: ImageVector,
    label: String,
    desc: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .shadow(elevation = 2.dp, shape = RoundedCornerShape(20.dp), clip = false)
            .clip(RoundedCornerShape(20.dp))
            .background(aiCardColor())
            .clickable(onClick = onClick)
            .padding(16.dp),
    ) {
        AiIconBox(icon = icon, accent = accent)
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = SaltTheme.colors.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = desc,
            fontSize = 12.sp,
            color = SaltTheme.colors.subText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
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
            .shadow(elevation = 2.dp, shape = RoundedCornerShape(20.dp), clip = false)
            .clip(RoundedCornerShape(20.dp))
            .background(aiCardColor())
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(Res.string.ai_task_center_title),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = SaltTheme.colors.text,
                modifier = Modifier.weight(1f),
            )
            if (tagState.isRunning) {
                Text(
                    text = stringResource(Res.string.ai_task_running_badge),
                    maxLines = 1,
                    softWrap = false,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(palette.soft)
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        // 无标签笔记为 0 时该任务没有执行意义，直接隐藏
        if (tagStats.untaggedNotes > 0) {
            TaskRow(
                icon = Icons.Outlined.AutoAwesome,
                accent = palette.primary,
                title = stringResource(Res.string.ai_task_generate, tagStats.untaggedNotes),
                running = tagState.isRunning && tagState.lastAction == AiTagAction.GENERATE_MISSING,
                done = tagState.done,
                total = tagState.total,
                enabled = enabled,
                onClick = onRunGenerate,
            )
            Spacer(modifier = Modifier.height(10.dp))
        }
        TaskRow(
            icon = Icons.Outlined.TrendingUp,
            accent = aiTealAccent(),
            title = stringResource(Res.string.ai_task_optimize),
            running = tagState.isRunning && tagState.lastAction == AiTagAction.REGENERATE_ALL,
            done = tagState.done,
            total = tagState.total,
            enabled = enabled,
            onClick = onRunOptimize,
        )
        Spacer(modifier = Modifier.height(10.dp))
        TaskRow(
            icon = Icons.Outlined.LocalOffer,
            accent = aiPurpleAccent(),
            title = stringResource(Res.string.ai_task_simplify),
            running = tagState.isRunning && tagState.lastAction == AiTagAction.SIMPLIFY_TAGS,
            done = tagState.done,
            total = tagState.total,
            enabled = enabled,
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

/**
 * 任务行卡：语义分色图标 + 标题 + 状态（待开始 / 进行中），
 * 运行中且有真实进度（done/total）时显示进度条与计数，不编百分比；
 * 「开始」为主题色浅底胶囊。
 */
@Composable
private fun TaskRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    running: Boolean,
    done: Int,
    total: Int,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalAppPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SaltTheme.colors.background)
            .clickable(enabled = enabled && !running, onClick = onClick)
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AiIconBox(icon = icon, accent = accent)
            Spacer(modifier = Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SaltTheme.colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = when {
                        running && total > 0 -> stringResource(Res.string.ai_task_running_badge) +
                            " · " + stringResource(Res.string.ai_tag_progress, done, total)
                        running -> stringResource(Res.string.ai_task_running_badge)
                        else -> stringResource(Res.string.ai_task_pending)
                    },
                    fontSize = 11.5.sp,
                    color = if (running) palette.primary else SaltTheme.colors.subText,
                    maxLines = 1,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (running) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = palette.primary,
                    strokeWidth = 2.dp,
                )
            } else {
                Text(
                    text = stringResource(Res.string.ai_task_start),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.primary.copy(alpha = if (enabled) 1f else 0.4f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(palette.soft.copy(alpha = if (enabled) 1f else 0.5f))
                        .clickable(enabled = enabled, onClick = onClick)
                        .padding(horizontal = 16.dp, vertical = 7.dp),
                )
            }
        }
        if (running && total > 0) {
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { done.toFloat() / total.coerceAtLeast(1) },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(99.dp)),
                color = palette.primary,
                trackColor = palette.track,
            )
        }
    }
}

/**
 * 对话气泡流：无消息时欢迎语 + 能力卡 2×2 + 示例问题 chip；
 * 有消息时用户气泡 / AI 全宽卡片，生成中显示思考状态与停止按钮。
 */
@Composable
private fun ChatView(
    uiState: AiSummaryUiState,
    onSendPrompt: (String) -> Unit,
    onTagCleanup: () -> Unit,
    onShare: (String, String) -> Unit,
    onOpenNote: (Long) -> Unit,
    onSaveNote: (ChatMessage) -> Unit,
    onRegenerate: () -> Unit,
    onStop: () -> Unit,
) {
    val listState = rememberLazyListState()
    val lastAssistantId = uiState.messages.lastOrNull { !it.isUser }?.id

    LaunchedEffect(uiState.messages.size, uiState.isGenerating) {
        if (uiState.messages.isNotEmpty() || uiState.isGenerating) {
            val itemCount = uiState.messages.size + if (uiState.isGenerating) 1 else 0
            val target = (itemCount - 1).coerceAtLeast(0)
            listState.animateScrollToItem(target)
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().background(SaltTheme.colors.background),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (uiState.messages.isEmpty() && !uiState.isGenerating) {
            item {
                AiChatEmptyState(
                    onSendPrompt = onSendPrompt,
                    onTagCleanup = onTagCleanup,
                )
            }
        }
        items(uiState.messages, key = { it.id }) { message ->
            ChatBubble(
                message = message,
                isLastAssistant = message.id == lastAssistantId,
                isGenerating = uiState.isGenerating,
                isSaved = message.id in uiState.savedMessageIds,
                onShare = onShare,
                onOpenNote = onOpenNote,
                onSaveNote = onSaveNote,
                onRegenerate = onRegenerate,
                onFollowUp = onSendPrompt,
            )
        }
        if (uiState.isGenerating) {
            item { ChatThinkingRow(onStop = onStop) }
        }
    }
}

/**
 * 聊天空状态：欢迎语 + 能力卡 2×2 分色（逻辑同仪表盘快捷生成：
 * 月度回顾 / 每周小结 / 待办梳理发送对应提问，标签清理就地预览）+ 示例问题 chip。
 */
@Composable
private fun AiChatEmptyState(
    onSendPrompt: (String) -> Unit,
    onTagCleanup: () -> Unit,
) {
    val palette = LocalAppPalette.current
    val monthlyPrompt = stringResource(Res.string.ai_quick_monthly_prompt)
    val weeklyPrompt = stringResource(Res.string.ai_quick_weekly_prompt)
    val todoPrompt = stringResource(Res.string.ai_chat_prompt_todo)
    val examples = listOf(
        stringResource(Res.string.ai_chat_prompt_summary),
        stringResource(Res.string.ai_chat_prompt_focus),
        stringResource(Res.string.ai_chat_prompt_todo),
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(lerp(palette.primary, Color.Black, 0.28f), palette.primary),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(28.dp),
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(Res.string.ai_chat_welcome_title),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = SaltTheme.colors.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(Res.string.ai_chat_welcome_sub),
            fontSize = 13.sp,
            lineHeight = 19.sp,
            color = SaltTheme.colors.subText,
        )
        Spacer(modifier = Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickCard(
                icon = Icons.AutoMirrored.Outlined.EventNote,
                label = stringResource(Res.string.ai_quick_monthly),
                desc = stringResource(Res.string.ai_quick_monthly_desc),
                accent = palette.primary,
                modifier = Modifier.weight(1f),
                onClick = { onSendPrompt(monthlyPrompt) },
            )
            QuickCard(
                icon = Icons.Outlined.DateRange,
                label = stringResource(Res.string.ai_quick_weekly),
                desc = stringResource(Res.string.ai_quick_weekly_desc),
                accent = aiTealAccent(),
                modifier = Modifier.weight(1f),
                onClick = { onSendPrompt(weeklyPrompt) },
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickCard(
                icon = Icons.Outlined.CheckCircleOutline,
                label = stringResource(Res.string.ai_quick_todo),
                desc = stringResource(Res.string.ai_quick_todo_desc),
                accent = aiOrangeAccent(),
                modifier = Modifier.weight(1f),
                onClick = { onSendPrompt(todoPrompt) },
            )
            QuickCard(
                icon = Icons.Outlined.LocalOffer,
                label = stringResource(Res.string.ai_quick_tag),
                desc = stringResource(Res.string.ai_quick_tag_desc),
                accent = aiPurpleAccent(),
                modifier = Modifier.weight(1f),
                onClick = onTagCleanup,
            )
        }
        Spacer(modifier = Modifier.height(18.dp))
        examples.forEach { example ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(elevation = 1.dp, shape = RoundedCornerShape(99.dp), clip = false)
                    .clip(RoundedCornerShape(99.dp))
                    .background(aiCardColor())
                    .clickable { onSendPrompt(example) }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = example,
                    fontSize = 14.sp,
                    color = SaltTheme.colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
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
            .shadow(elevation = 2.dp, shape = RoundedCornerShape(20.dp), clip = false)
            .clip(RoundedCornerShape(20.dp))
            .background(aiCardColor())
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AiIconBox(icon = Icons.Outlined.AutoAwesome, accent = palette.primary)
            Spacer(modifier = Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.ai_auto_tag_title),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SaltTheme.colors.text,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(Res.string.ai_auto_tag_desc),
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
                    checkedTrackColor = palette.primary,
                    checkedThumbColor = Color.White,
                    uncheckedTrackColor = SaltTheme.colors.subText.copy(alpha = 0.25f),
                    uncheckedThumbColor = Color.White,
                    uncheckedBorderColor = Color.Transparent,
                ),
            )
        }
    }
}

/**
 * 底部输入区：「＋」选上下文（标签范围 / 手选最近笔记）+ 胶囊多行自适应输入框
 * + 主题色圆形发送键；生成中发送键变为停止键。键盘避让由外层 imePadding 处理。
 * 现有语音能力只有录音附件、没有语音转文字，故不设语音按钮，避免假入口。
 */
@Composable
private fun AiBottomInput(
    focusRequester: FocusRequester,
    text: String,
    onTextChange: (String) -> Unit,
    isGenerating: Boolean,
    onAddContext: () -> Unit,
    onSend: (String) -> Unit,
    onStop: () -> Unit,
) {
    val palette = LocalAppPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SaltTheme.colors.background)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .shadow(elevation = 2.dp, shape = CircleShape, clip = false)
                    .clip(CircleShape)
                    .background(aiCardColor())
                    .border(
                        width = 1.dp,
                        color = SaltTheme.colors.subText.copy(alpha = 0.18f),
                        shape = CircleShape,
                    )
                    .clickable(onClick = onAddContext),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = stringResource(Res.string.ai_chat_add_context),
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
                        text = stringResource(Res.string.ai_chat_input_hint),
                        fontSize = 13.sp,
                        color = SaltTheme.colors.subText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                modifier = Modifier.weight(1f).focusRequester(focusRequester),
                shape = RoundedCornerShape(24.dp),
                minLines = 1,
                maxLines = 4,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = aiCardColor(),
                    unfocusedContainerColor = aiCardColor(),
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent,
                ),
            )
            Spacer(modifier = Modifier.width(8.dp))
            if (isGenerating) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(palette.primary)
                        .clickable(onClick = onStop),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Stop,
                        contentDescription = stringResource(Res.string.ai_chat_stop),
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            } else {
                val canSend = text.isNotBlank()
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
                        contentDescription = stringResource(Res.string.ai_chat_send),
                        tint = if (canSend) Color.White else palette.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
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
                .clip(RoundedCornerShape(24.dp))
                .background(aiCardColor())
                .padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionHeader(
                    icon = Icons.Outlined.VpnKey,
                    title = stringResource(Res.string.ai_key_title),
                    subtitle = stringResource(if (configured) Res.string.ai_key_saved else Res.string.ai_key_sub),
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(Res.string.back),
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
                hint = if (configured) stringResource(Res.string.ai_key_replace_hint) else stringResource(Res.string.ai_key_placeholder),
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
                    text = if (configured) stringResource(Res.string.ai_key_update) else stringResource(Res.string.ai_key_save),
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
                        text = stringResource(Res.string.ai_key_remove),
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
                text = stringResource(if (isTesting) Res.string.ai_key_testing else Res.string.ai_key_test),
                textColor = Color.White,
                backgroundColor = LocalAppPalette.current.primary,
            )

            when (val result = testState) {
                is AiConnectionTest.Success -> Text(
                    text = stringResource(Res.string.ai_key_test_success),
                    style = SaltTheme.textStyles.sub.copy(fontSize = 12.sp),
                    color = LocalAppPalette.current.primary,
                    modifier = Modifier.padding(top = 10.dp),
                )
                is AiConnectionTest.Failure -> Text(
                    text = stringResource(Res.string.ai_key_test_failure, result.message),
                    style = SaltTheme.textStyles.sub.copy(fontSize = 12.sp),
                    color = Color(0xFFD34242),
                    modifier = Modifier.padding(top = 10.dp),
                )
                else -> Unit
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(Res.string.ai_key_privacy),
                style = SaltTheme.textStyles.sub.copy(fontSize = 11.sp),
                color = SaltTheme.colors.subText,
            )
        }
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
                .clip(RoundedCornerShape(24.dp))
                .background(aiCardColor())
                .padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionHeader(
                    icon = Icons.Outlined.DateRange,
                    title = stringResource(Res.string.ai_chat_range_dialog_title),
                    subtitle = stringResource(Res.string.ai_chat_range_dialog_sub),
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(Res.string.back),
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
                        .clip(RoundedCornerShape(16.dp))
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
                            text = stringResource(Res.string.ai_range_note_count, count),
                            maxLines = 1,
                            softWrap = false,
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
                .clip(RoundedCornerShape(24.dp))
                .background(aiCardColor())
                .padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionHeader(
                    icon = Icons.Outlined.History,
                    title = stringResource(Res.string.ai_chat_history),
                    subtitle = stringResource(Res.string.ai_chat_history_sub),
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(Res.string.back),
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
                        text = stringResource(Res.string.ai_chat_history_empty),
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
                                .clip(RoundedCornerShape(16.dp))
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
                                        stringResource(Res.string.ai_chat_session_messages, session.messages.size),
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
                                    contentDescription = stringResource(Res.string.ai_chat_delete_session),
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
                    text = stringResource(Res.string.ai_chat_new),
                    textColor = Color.White,
                    backgroundColor = palette.primary,
                )
                if (sessions.isNotEmpty()) {
                    TextButton(
                        onClick = onClearAll,
                        modifier = Modifier.weight(1f),
                        text = stringResource(Res.string.ai_chat_clear_all_history),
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
        AiIconBox(icon = icon, accent = LocalAppPalette.current.primary)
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
 * 单条对话：用户右侧主题色气泡；AI 全宽白卡 Markdown，
 * 卡底展示本次实际参考的笔记小卡（最多 3 张，点击跳笔记详情），
 * 卡下操作行：存为笔记 / 复制 / 重新生成（仅最后一条）/ 分享，
 * 最后一条 AI 回答下另有本地模板追问建议 chip（点击直接发送，不额外调 AI）。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChatBubble(
    message: ChatMessage,
    isLastAssistant: Boolean,
    isGenerating: Boolean,
    isSaved: Boolean,
    onShare: (String, String) -> Unit,
    onOpenNote: (Long) -> Unit,
    onSaveNote: (ChatMessage) -> Unit,
    onRegenerate: () -> Unit,
    onFollowUp: (String) -> Unit,
) {
    val palette = LocalAppPalette.current
    val shareTitle = stringResource(Res.string.ai_summary)
    if (message.isUser) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Column(horizontalAlignment = Alignment.End, modifier = Modifier.fillMaxWidth(0.86f)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp, 20.dp, 4.dp, 20.dp))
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
                        text = stringResource(Res.string.ai_chat_source, it, message.noteCount),
                        fontSize = 10.5.sp,
                        color = SaltTheme.colors.subText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    } else {
        val clipboard = LocalClipboardManager.current
        val copiedText = stringResource(Res.string.ai_chat_copied)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(lerp(palette.primary, Color.Black, 0.28f), palette.primary),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(17.dp),
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 2.dp,
                            shape = RoundedCornerShape(4.dp, 20.dp, 20.dp, 20.dp),
                            clip = false,
                        )
                        .clip(RoundedCornerShape(4.dp, 20.dp, 20.dp, 20.dp))
                        .background(
                            if (message.isError) Color(0xFFD34242).copy(alpha = 0.10f)
                            else aiCardColor(),
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp),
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
                        // 参考笔记：只展示本次发送实际纳入上下文并记录下来的笔记，
                        // 历史旧消息无引用数据时整段不显示。
                        if (message.references.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(SaltTheme.colors.subText.copy(alpha = 0.14f)),
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = stringResource(Res.string.ai_chat_references),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SaltTheme.colors.subText,
                                maxLines = 1,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            message.references.take(3).forEach { reference ->
                                AiReferenceNoteCard(
                                    reference = reference,
                                    onClick = { onOpenNote(reference.noteId) },
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        }
                    }
                }
                if (message.rangeLabel != null && message.noteCount > 0) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(Res.string.ai_chat_source, message.rangeLabel, message.noteCount),
                        fontSize = 10.5.sp,
                        color = SaltTheme.colors.subText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!message.isError && message.content.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AiChatActionPill(
                            icon = if (isSaved) Icons.Filled.Check else Icons.Outlined.BookmarkAdd,
                            label = stringResource(
                                if (isSaved) Res.string.ai_chat_saved_note else Res.string.ai_chat_save_note,
                            ),
                            highlighted = isSaved,
                            onClick = { onSaveNote(message) },
                        )
                        AiChatActionPill(
                            icon = Icons.Outlined.ContentCopy,
                            label = stringResource(Res.string.copy),
                            onClick = {
                                clipboard.setText(AnnotatedString(message.content))
                                toast(copiedText)
                            },
                        )
                        if (isLastAssistant && !isGenerating) {
                            AiChatActionPill(
                                icon = Icons.Outlined.Refresh,
                                label = stringResource(Res.string.ai_chat_regenerate),
                                onClick = onRegenerate,
                            )
                        }
                        AiChatActionPill(
                            icon = Icons.Outlined.Share,
                            label = stringResource(Res.string.share),
                            onClick = { onShare(shareTitle, message.content) },
                        )
                    }
                    if (isLastAssistant && !isGenerating) {
                        Spacer(modifier = Modifier.height(10.dp))
                        val followUps = listOf(
                            stringResource(Res.string.ai_chat_followup_expand),
                            stringResource(Res.string.ai_chat_followup_angle),
                            stringResource(Res.string.ai_chat_followup_list),
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            followUps.forEach { followUp ->
                                Text(
                                    text = followUp,
                                    fontSize = 12.5.sp,
                                    color = palette.primary,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(palette.soft)
                                        .clickable { onFollowUp(followUp) }
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** AI 回答卡底的参考笔记小卡：标题 / 日期 / 标签，点击跳笔记详情。 */
@Composable
private fun AiReferenceNoteCard(reference: NoteReference, onClick: () -> Unit) {
    val palette = LocalAppPalette.current
    val formatter = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SaltTheme.colors.background)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(
            text = reference.title.ifBlank { stringResource(Res.string.ai_chat_untitled_note) },
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = SaltTheme.colors.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(3.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = formatter.format(reference.createTime),
                fontSize = 11.sp,
                color = SaltTheme.colors.subText,
                maxLines = 1,
                softWrap = false,
            )
            if (reference.tags.isNotEmpty()) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = reference.tags.joinToString(" "),
                    fontSize = 11.sp,
                    color = palette.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** AI 回答操作行小胶囊：图标 + 文字。 */
@Composable
private fun AiChatActionPill(
    icon: ImageVector,
    label: String,
    highlighted: Boolean = false,
    onClick: () -> Unit,
) {
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(if (highlighted) palette.soft else aiCardColor())
            .border(
                width = 1.dp,
                color = if (highlighted) palette.primary.copy(alpha = 0.35f)
                else SaltTheme.colors.subText.copy(alpha = 0.18f),
                shape = RoundedCornerShape(99.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (highlighted) palette.primary else SaltTheme.colors.subText,
            modifier = Modifier.size(14.dp),
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            color = if (highlighted) palette.primary else SaltTheme.colors.text,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** AI 生成中状态：思考提示 + 停止按钮（取消生成任务，迟到结果丢弃）。 */
@Composable
private fun ChatThinkingRow(onStop: () -> Unit) {
    val palette = LocalAppPalette.current
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(lerp(palette.primary, Color.Black, 0.28f), palette.primary),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(17.dp),
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Row(
            modifier = Modifier
                .shadow(
                    elevation = 2.dp,
                    shape = RoundedCornerShape(4.dp, 20.dp, 20.dp, 20.dp),
                    clip = false,
                )
                .clip(RoundedCornerShape(4.dp, 20.dp, 20.dp, 20.dp))
                .background(aiCardColor())
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                color = palette.primary,
                strokeWidth = 2.dp,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(Res.string.ai_chat_thinking),
                fontSize = 12.5.sp,
                color = SaltTheme.colors.subText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(palette.soft)
                    .clickable(onClick = onStop)
                    .padding(horizontal = 11.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Filled.Stop,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(12.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(Res.string.ai_chat_stop),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.primary,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

/**
 * 参考范围弹层：时间范围六档（逐行真实计数）+ 标签范围（全部 / 选标签）。
 * 两维选择都真实影响下次发送纳入的笔记；选完点「完成」关闭，可连续调整两维。
 */
@OptIn(UnstableSaltApi::class)
@Composable
private fun AiContextScopeDialog(
    uiState: AiSummaryUiState,
    onSelectRange: (SummaryRange) -> Unit,
    onSelectTag: (String?) -> Unit,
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
                .clip(RoundedCornerShape(24.dp))
                .background(aiCardColor())
                .padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionHeader(
                    icon = Icons.Outlined.DateRange,
                    title = stringResource(Res.string.ai_chat_context_title),
                    subtitle = stringResource(Res.string.ai_chat_context_sub),
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(Res.string.back),
                        tint = SaltTheme.colors.subText,
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = stringResource(Res.string.ai_range_title),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SaltTheme.colors.text,
                )
                Spacer(modifier = Modifier.height(8.dp))
                SummaryRange.entries.forEach { range ->
                    val selected = range == uiState.range
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) palette.soft else Color.Transparent)
                            .clickable { onSelectRange(range) }
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(range.labelRes),
                            fontSize = 14.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected) palette.primary else SaltTheme.colors.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        uiState.rangeCounts[range]?.let { count ->
                            Text(
                                text = stringResource(Res.string.ai_range_note_count, count),
                                maxLines = 1,
                                softWrap = false,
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
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(Res.string.ai_chat_tag_scope),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SaltTheme.colors.text,
                )
                Spacer(modifier = Modifier.height(8.dp))
                AiTagScopeChips(
                    tags = uiState.availableTags,
                    selectedTag = uiState.selectedTag,
                    onSelectTag = onSelectTag,
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.ai_chat_done),
                textColor = Color.White,
                backgroundColor = palette.primary,
            )
        }
    }
}

/** 标签范围 chips：全部标签 + 各标签（带真实笔记数），选中态主题色。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiTagScopeChips(
    tags: List<TagScopeOption>,
    selectedTag: String?,
    onSelectTag: (String?) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AiScopeChip(
            label = stringResource(Res.string.ai_chat_tag_all),
            selected = selectedTag == null,
            onClick = { onSelectTag(null) },
        )
        tags.take(30).forEach { option ->
            AiScopeChip(
                label = "${option.tag} · ${option.noteCount}",
                selected = option.tag == selectedTag,
                onClick = { onSelectTag(option.tag) },
            )
        }
    }
}

@Composable
private fun AiScopeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalAppPalette.current
    Text(
        text = label,
        fontSize = 12.5.sp,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        color = if (selected) Color.White else SaltTheme.colors.text,
        maxLines = 1,
        softWrap = false,
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(if (selected) palette.primary else SaltTheme.colors.background)
            .border(
                width = 1.dp,
                color = if (selected) palette.primary
                else SaltTheme.colors.subText.copy(alpha = 0.18f),
                shape = RoundedCornerShape(99.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
    )
}

/**
 * 「＋选上下文」弹层：选标签范围，或手选最近笔记纳入下一条发送
 * （手选不受时间/标签范围限制，选中后显示在上下文条，发送后自动清空）。
 */
@OptIn(UnstableSaltApi::class)
@Composable
private fun AiAddContextDialog(
    uiState: AiSummaryUiState,
    onSelectTag: (String?) -> Unit,
    onTogglePinned: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalAppPalette.current
    val formatter = remember { SimpleDateFormat("MM-dd", Locale.getDefault()) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(aiCardColor())
                .padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionHeader(
                    icon = Icons.Outlined.Add,
                    title = stringResource(Res.string.ai_chat_add_context_title),
                    subtitle = stringResource(Res.string.ai_chat_add_context_sub),
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(Res.string.back),
                        tint = SaltTheme.colors.subText,
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(Res.string.ai_chat_tag_scope),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = SaltTheme.colors.text,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 132.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                AiTagScopeChips(
                    tags = uiState.availableTags,
                    selectedTag = uiState.selectedTag,
                    onSelectTag = onSelectTag,
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(Res.string.ai_chat_recent_notes),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SaltTheme.colors.text,
                    modifier = Modifier.weight(1f),
                )
                if (uiState.pinnedNoteIds.isNotEmpty()) {
                    Text(
                        text = stringResource(
                            Res.string.ai_chat_pinned_selected,
                            uiState.pinnedNoteIds.size,
                        ),
                        fontSize = 11.5.sp,
                        color = palette.primary,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(uiState.recentNotes, key = { it.noteId }) { note ->
                    val pinned = note.noteId in uiState.pinnedNoteIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (pinned) palette.soft else SaltTheme.colors.background)
                            .clickable { onTogglePinned(note.noteId) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(if (pinned) palette.primary else Color.Transparent)
                                .border(
                                    width = 1.dp,
                                    color = if (pinned) palette.primary
                                    else SaltTheme.colors.subText.copy(alpha = 0.4f),
                                    shape = CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (pinned) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = note.title.ifBlank {
                                    stringResource(Res.string.ai_chat_untitled_note)
                                },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SaltTheme.colors.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = note.excerpt,
                                fontSize = 11.5.sp,
                                color = SaltTheme.colors.subText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = formatter.format(note.createTime),
                            fontSize = 11.sp,
                            color = SaltTheme.colors.subText,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.ai_chat_done),
                textColor = Color.White,
                backgroundColor = palette.primary,
            )
        }
    }
}

/**
 * AI 洞察弹层（更多菜单入口）：本周/上周写作趋势 + 无标签提醒，
 * 动作复用仪表盘逻辑：让 AI 分析本周（发送每周小结提问）、为无标签笔记生成标签。
 */
@OptIn(UnstableSaltApi::class)
@Composable
private fun AiInsightDialog(
    weeklyNoteCount: Int,
    lastWeekNoteCount: Int,
    untaggedNotes: Int,
    tagState: AiTagUiState,
    onAskWeekly: () -> Unit,
    onGenerateTags: () -> Unit,
    onApplyPending: () -> Unit,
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
                .clip(RoundedCornerShape(24.dp))
                .background(aiCardColor())
                .padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionHeader(
                    icon = Icons.Outlined.Lightbulb,
                    title = stringResource(Res.string.ai_dash_insight_title),
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(Res.string.back),
                        tint = SaltTheme.colors.subText,
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                AiInsightRow(
                    icon = Icons.Outlined.TrendingUp,
                    accent = palette.primary,
                    text = stringResource(
                        Res.string.ai_insight_trend,
                        weeklyNoteCount,
                        lastWeekNoteCount,
                    ),
                )
                if (untaggedNotes > 0) {
                    Spacer(modifier = Modifier.height(10.dp))
                    AiInsightRow(
                        icon = Icons.Outlined.LocalOffer,
                        accent = aiPurpleAccent(),
                        text = stringResource(Res.string.ai_insight_untagged, untaggedNotes),
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                TextButton(
                    onClick = onAskWeekly,
                    modifier = Modifier.fillMaxWidth(),
                    text = stringResource(Res.string.ai_chat_insight_ask),
                    textColor = Color.White,
                    backgroundColor = palette.primary,
                )
                if (untaggedNotes > 0) {
                    Spacer(modifier = Modifier.height(10.dp))
                    TextButton(
                        onClick = onGenerateTags,
                        enabled = !tagState.isRunning && !tagState.isApplying,
                        modifier = Modifier.fillMaxWidth(),
                        text = stringResource(Res.string.ai_task_generate, untaggedNotes),
                        textColor = palette.primary,
                        backgroundColor = palette.soft,
                    )
                }
                if (tagState.lastAction != null) {
                    TagActionFeedback(
                        state = tagState,
                        showChangeList = true,
                        onApply = onApplyPending,
                        reasonLabel = AiTagViewModel::reasonLabel,
                    )
                }
            }
        }
    }
}

@Composable
private fun AiInsightRow(icon: ImageVector, accent: Color, text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SaltTheme.colors.background)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AiIconBox(icon = icon, accent = accent)
        Spacer(modifier = Modifier.width(11.dp))
        Text(
            text = text,
            fontSize = 13.5.sp,
            lineHeight = 19.sp,
            color = SaltTheme.colors.text,
            modifier = Modifier.weight(1f),
        )
    }
}

/**
 * 标签清理弹层（空状态能力卡入口）：逻辑同仪表盘——先预览合并小标签/清理空标签，
 * 进度与变更明细就地展开，确认后应用。
 */
@OptIn(UnstableSaltApi::class)
@Composable
private fun AiTagCleanupDialog(
    tagState: AiTagUiState,
    onApplyPending: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(aiCardColor())
                .padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionHeader(
                    icon = Icons.Outlined.LocalOffer,
                    title = stringResource(Res.string.ai_quick_tag),
                    subtitle = stringResource(Res.string.ai_tag_simplify_desc),
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(Res.string.back),
                        tint = SaltTheme.colors.subText,
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                TagActionFeedback(
                    state = tagState,
                    showChangeList = true,
                    onApply = onApplyPending,
                    reasonLabel = AiTagViewModel::reasonLabel,
                    applyHintRes = Res.string.ai_tag_simplify_apply_hint,
                    appliedRes = Res.string.ai_tag_simplify_applied,
                )
            }
        }
    }
}

/**
 * 历史会话左侧抽屉：搜索 + 新对话 + 会话列表（标题 / 时间 / 条数），
 * 左滑或点删除图标删除单条（复用现有删除逻辑），底部可清空全部。
 */
@OptIn(UnstableSaltApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun AiChatHistoryDrawer(
    sessions: List<ChatSession>,
    currentSessionId: Long?,
    onSelect: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onClearAll: () -> Unit,
    onNewChat: () -> Unit,
) {
    val palette = LocalAppPalette.current
    var query by remember { mutableStateOf("") }
    val filtered = remember(sessions, query) {
        val keyword = query.trim()
        if (keyword.isEmpty()) {
            sessions
        } else {
            sessions.filter { session ->
                session.title.contains(keyword, ignoreCase = true) ||
                    session.messages.any { it.content.contains(keyword, ignoreCase = true) }
            }
        }
    }
    ModalDrawerSheet(
        modifier = Modifier.width(320.dp),
        drawerContainerColor = SaltTheme.colors.background,
        drawerContentColor = SaltTheme.colors.text,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(Res.string.ai_chat_history),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = SaltTheme.colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onNewChat, modifier = Modifier.size(38.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.EditNote,
                        contentDescription = stringResource(Res.string.ai_chat_new),
                        tint = palette.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(Res.string.ai_chat_history_sub),
                fontSize = 12.sp,
                color = SaltTheme.colors.subText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = {
                    Text(
                        text = stringResource(Res.string.ai_chat_search_history),
                        fontSize = 13.sp,
                        color = SaltTheme.colors.subText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = SaltTheme.colors.subText,
                        modifier = Modifier.size(18.dp),
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(99.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = aiCardColor(),
                    unfocusedContainerColor = aiCardColor(),
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent,
                ),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(99.dp))
                    .background(palette.primary)
                    .clickable(onClick = onNewChat)
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(17.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(Res.string.ai_chat_new),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(
                            if (sessions.isEmpty()) Res.string.ai_chat_history_empty
                            else Res.string.ai_chat_history_no_result,
                        ),
                        fontSize = 13.sp,
                        color = SaltTheme.colors.subText,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(filtered, key = { it.id }) { session ->
                        AiHistorySessionRow(
                            session = session,
                            active = session.id == currentSessionId,
                            onSelect = { onSelect(session.id) },
                            onDelete = { onDelete(session.id) },
                        )
                    }
                }
            }
            if (sessions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(Res.string.ai_chat_clear_all_history),
                    fontSize = 13.sp,
                    color = SaltTheme.colors.subText,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .clickable(onClick = onClearAll)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
    }
}

/** 历史会话行：左滑删除（背景露出删除图标），也可点行内删除图标。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AiHistorySessionRow(
    session: ChatSession,
    active: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
) {
    val palette = LocalAppPalette.current
    val formatter = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onDelete()
                true
            } else {
                false
            }
        },
    )
    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFFD34242).copy(alpha = 0.14f))
                    .padding(end = 16.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = stringResource(Res.string.ai_chat_delete_session),
                    tint = Color(0xFFD34242),
                    modifier = Modifier.size(19.dp),
                )
            }
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(if (active) palette.soft else aiCardColor())
                .clickable(onClick = onSelect)
                .padding(horizontal = 12.dp, vertical = 11.dp),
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
                        stringResource(Res.string.ai_chat_session_messages, session.messages.size),
                    fontSize = 11.sp,
                    color = SaltTheme.colors.subText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = stringResource(Res.string.ai_chat_delete_session),
                    tint = SaltTheme.colors.subText,
                    modifier = Modifier.size(16.dp),
                )
            }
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
    applyHintRes: Int = Res.string.ai_tag_apply_hint,
    appliedRes: Int = Res.string.ai_tag_applied,
) {
    val palette = LocalAppPalette.current
    if (state.isRunning) {
        Spacer(modifier = Modifier.height(12.dp))
        if (state.total > 0) {
            LinearProgressIndicator(
                progress = { state.done.toFloat() / state.total.coerceAtLeast(1) },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(99.dp)),
                color = palette.primary,
                trackColor = palette.track,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(Res.string.ai_tag_progress, state.done, state.total),
                style = SaltTheme.textStyles.sub,
                fontSize = 12.sp,
                color = SaltTheme.colors.subText,
            )
        } else {
            Text(
                text = stringResource(Res.string.ai_generating_hint),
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
            color = palette.primary,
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
            text = stringResource(Res.string.ai_tag_result_title, state.changes.size),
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
                .clip(RoundedCornerShape(16.dp))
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
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.soft)
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(appliedRes),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.primary,
                )
            }
        } else {
            TextButton(
                onClick = onApply,
                enabled = !state.isApplying,
                modifier = Modifier.fillMaxWidth(),
                text = if (state.isApplying) {
                    stringResource(Res.string.ai_tag_applying)
                } else {
                    stringResource(Res.string.ai_tag_apply, state.pendingCount)
                },
                textColor = Color.White,
                backgroundColor = palette.primary,
            )
        }
    }
}
