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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Whatshot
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.ai.AiChannel
import com.ldlywt.note.ai.AiConnectionTest
import com.ldlywt.note.ai.AiInsight
import com.ldlywt.note.ai.AiInsightFrequency
import com.ldlywt.note.ai.AiInsightType
import com.ldlywt.note.ai.AiInsightUiState
import com.ldlywt.note.ai.AiInsightViewModel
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
import com.ldlywt.note.utils.openUrl
import com.ldlywt.note.utils.toast
import com.ldlywt.note.ui.theme.LocalDensityTokens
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
import java.util.Calendar
import java.util.Locale

/**
 * 薪火门控：整个 AI 模块在薪火计划内。未开启时独立页直接换成薪火计划页
 * （不留 AI 页在返回栈里），内嵌页（首页 AI tab / 抽屉 pager）显示锁定引导卡，
 * 点按钮跳薪火计划页。DataStore 异步读，首帧未知时只显示背景不闪 AI 内容。
 */
@Composable
private fun AiProGate(
    navController: NavHostController,
    isEmbedded: Boolean = false,
    content: @Composable () -> Unit,
) {
    var proActivated by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(Unit) {
        proActivated = SharedPreferencesUtils.proActivated.first()
    }
    when (proActivated) {
        null -> Box(
            modifier = Modifier.fillMaxSize().background(SaltTheme.colors.background),
        )
        true -> content()
        false -> if (isEmbedded) {
            AiProLockedCard(
                onOpenXinhuo = {
                    navController.navigate(Screen.DonatePage) { launchSingleTop = true }
                },
            )
        } else {
            LaunchedEffect(Unit) {
                navController.navigate(Screen.DonatePage) {
                    launchSingleTop = true
                    navController.currentDestination?.id?.let { currentId ->
                        popUpTo(currentId) { inclusive = true }
                    }
                }
            }
            Box(modifier = Modifier.fillMaxSize().background(SaltTheme.colors.background))
        }
    }
}

/** 内嵌 AI 页未开启薪火时的锁定引导：说明 AI 在薪火计划内，按钮跳薪火计划页。 */
@Composable
private fun AiProLockedCard(onOpenXinhuo: () -> Unit) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SaltTheme.colors.background)
            .statusBarsPadding()
            .padding(tokens.spaceL),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        AiIconBox(icon = Icons.Outlined.Whatshot, accent = palette.primary)
        Spacer(modifier = Modifier.height(tokens.spaceM))
        Text(
            text = stringResource(R.string.ai_pro_locked_title),
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = SaltTheme.colors.text,
        )
        Spacer(modifier = Modifier.height(tokens.spaceS))
        Text(
            text = stringResource(R.string.ai_pro_locked_desc),
            fontSize = 13.sp,
            lineHeight = 19.sp,
            color = SaltTheme.colors.subText,
        )
        Spacer(modifier = Modifier.height(tokens.spaceL))
        Text(
            text = stringResource(R.string.ai_pro_locked_action),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            modifier = Modifier
                .clip(RoundedCornerShape(99.dp))
                .background(palette.primary)
                .clickable(onClick = onOpenXinhuo)
                .padding(horizontal = tokens.spaceL + 4.dp, vertical = tokens.spaceM - 2.dp),
        )
    }
}

/**
 * AI 首屏 v3 极简版：问候语 + AI 洞察卡 + 参考范围行 + 三个快捷提问 + 输入框。
 * 统计横幅、快捷生成四卡、标签任务中心、自动标签开关已移走：
 * 标签整理走快捷提问进二级页，自动标签与洞察频率进右上角 AI 设置。
 * 参考范围默认「最近一个月 + 全部标签」，不叠加历史会话的标签。
 * 通道：智谱免费主通道 / DeepSeek 自备 Key，整个 AI 模块在薪火计划内。
 */
@Composable
fun AiSummaryPage(
    navController: NavHostController,
    onOpenDrawer: () -> Unit = { navController.debouncedPopBackStack() },
    onSelectTab: (Int) -> Unit = { navController.debouncedPopBackStack() },
    isEmbedded: Boolean = false,
    openSettingsRequest: Int = 0,
    onOpenSettingsRequestConsumed: () -> Unit = {},
) {
    AiProGate(navController = navController, isEmbedded = isEmbedded) {
        AiSummaryContent(
            navController = navController,
            onOpenDrawer = onOpenDrawer,
            onSelectTab = onSelectTab,
            openSettingsRequest = openSettingsRequest,
            onOpenSettingsRequestConsumed = onOpenSettingsRequestConsumed,
        )
    }
}

@OptIn(UnstableSaltApi::class)
@Composable
private fun AiSummaryContent(
    navController: NavHostController,
    onOpenDrawer: () -> Unit,
    onSelectTab: (Int) -> Unit,
    // 聊天首页提醒条「去开启」：>0 时直接打开 AI 设置弹框（含通道选择与自动标签开关），打开后回调清零
    openSettingsRequest: Int,
    onOpenSettingsRequestConsumed: () -> Unit,
) {
    val tokens = LocalDensityTokens.current
    val viewModel: AiSummaryViewModel = hiltViewModel()
    val keyViewModel: AiSettingsViewModel = hiltViewModel()
    val insightViewModel: AiInsightViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsState()
    val insightState by insightViewModel.uiState.collectAsState()
    val isConfigured by viewModel.isConfigured.collectAsState()
    var keyDialogChannel by remember { mutableStateOf<AiChannel?>(null) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var showScopeDialog by remember { mutableStateOf(false) }
    var showRandomInsightDialog by remember { mutableStateOf(false) }
    var showYearLetterDialog by remember { mutableStateOf(false) }
    var homeInput by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(openSettingsRequest) {
        if (openSettingsRequest > 0) {
            showSettingsDialog = true
            onOpenSettingsRequestConsumed()
        }
    }
    // 通道就绪状态首帧未知时不闪现未配置引导，读到真实值后再决定
    var keyKnownConfigured by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(Unit) {
        keyKnownConfigured = SharedPreferencesUtils.aiChannelReadyNow()
    }
    val aiChannel by viewModel.aiChannel.collectAsState()
    val weeklyPrompt = stringResource(R.string.ai_quick_weekly_prompt)

    // 薪火守卫在 AiProGate；Key 刚配置好时把本地洞察文案升级为 AI 文案（同日缓存/失败不重复请求）
    LaunchedEffect(isConfigured) {
        if (isConfigured) insightViewModel.refresh(force = true)
    }

    RYScaffold(
        navController = null,
        // 参考图风格顶栏：左菜单 + 笔记/AI 分段胶囊 + 右更多（历史 / AI 设置）
        customTopBar = {
            WorkBuddyTopBar(
                selectedTab = 2,
                onOpenDrawer = onOpenDrawer,
                onSelectTab = onSelectTab,
                moreMenu = { expanded, onDismissRequest ->
                    PopupMenu(
                        expanded = expanded,
                        onDismissRequest = onDismissRequest,
                        modifier = Modifier.width(200.dp),
                        offset = DpOffset((-8).dp, 8.dp)
                    ) {
                        MoreMenuItem(
                            text = stringResource(R.string.ai_chat_history),
                            icon = Icons.Outlined.History,
                        ) {
                            onDismissRequest()
                            showHistoryDialog = true
                        }
                        MoreMenuItem(
                            text = stringResource(R.string.ai_settings_title),
                            icon = Icons.Outlined.Settings,
                            selected = isConfigured,
                        ) {
                            onDismissRequest()
                            showSettingsDialog = true
                        }
                    }
                }
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(SaltTheme.colors.background),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = tokens.spaceL, vertical = tokens.spaceL),
            ) {
                // 问候语（按本地时段）
                val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
                Text(
                    text = stringResource(
                        when (hour) {
                            in 5..11 -> R.string.ai_v3_greeting_morning
                            in 12..17 -> R.string.ai_v3_greeting_afternoon
                            else -> R.string.ai_v3_greeting_evening
                        },
                    ),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = SaltTheme.colors.text,
                )
                Spacer(modifier = Modifier.height(tokens.spaceXs))
                Text(
                    text = stringResource(R.string.ai_v3_greeting_sub),
                    fontSize = 13.sp,
                    color = SaltTheme.colors.subText,
                )

                // 所选通道需 Key 但还没填时引导配置（洞察卡此时只显示本地规则文案）。
                if (keyKnownConfigured == false && !isConfigured) {
                    Spacer(modifier = Modifier.height(tokens.spaceL))
                    AiChannelSetupCard(
                        channel = aiChannel,
                        onSetupKey = { keyDialogChannel = it },
                    )
                }

                // AI 洞察卡（关闭频率/当天不感兴趣/素材不足时整张不显示）
                insightState.insight?.let { insight ->
                    Spacer(modifier = Modifier.height(tokens.spaceL))
                    AiInsightCard(
                        insight = insight,
                        onDeepChat = { question ->
                            navController.navigate(
                                Screen.AiChat(
                                    initialPrompt = question,
                                    newChat = true,
                                    rangeName = SummaryRange.ALL.name,
                                    pinnedNoteIds = insight.references.map { it.noteId },
                                    pinnedOnly = true,
                                ),
                            )
                        },
                        onDismiss = { insightViewModel.dismissToday() },
                        onOpenNote = { noteId ->
                            navController.navigate(Screen.MemoPreview(noteId))
                        },
                    )
                }

                // 参考范围行：默认最近一个月 + 全部标签，点击改范围（弹层实时预览篇数）
                Spacer(modifier = Modifier.height(tokens.spaceL))
                AiContextBar(
                    uiState = uiState,
                    horizontalPadding = 0,
                    onClick = {
                        viewModel.refreshContextOptions()
                        showScopeDialog = true
                    },
                    onClearPinned = { viewModel.clearPinnedNotes() },
                )

                // 快捷入口：AI 洞察点击后随机抽 2~4 条不同时间笔记即时生成；
                // 其余三个快捷提问各自带范围，标签整理唯一入口在这里。
                Spacer(modifier = Modifier.height(tokens.rowPaddingH))
                AiQuickQuestionRow(
                    icon = Icons.Outlined.Lightbulb,
                    label = stringResource(R.string.ai_random_insight_title),
                    desc = stringResource(R.string.ai_random_insight_desc),
                    onClick = {
                        if (keyKnownConfigured == false && !isConfigured) {
                            keyDialogChannel = aiChannel
                        } else {
                            showRandomInsightDialog = true
                            insightViewModel.generateRandomInsight()
                        }
                    },
                )
                Spacer(modifier = Modifier.height(tokens.sectionGap))
                AiQuickQuestionRow(
                    icon = Icons.Outlined.MailOutline,
                    label = stringResource(R.string.ai_year_letter_title),
                    desc = stringResource(R.string.ai_year_letter_desc),
                    onClick = {
                        if (keyKnownConfigured == false && !isConfigured) {
                            keyDialogChannel = aiChannel
                        } else {
                            showYearLetterDialog = true
                            insightViewModel.generateYearLetter()
                        }
                    },
                )
                Spacer(modifier = Modifier.height(tokens.sectionGap))
                AiQuickQuestionRow(
                    icon = Icons.Outlined.DateRange,
                    label = stringResource(R.string.ai_v3_quick_weekly),
                    desc = stringResource(R.string.ai_v3_quick_weekly_desc),
                    onClick = {
                        navController.navigate(
                            Screen.AiChat(
                                initialPrompt = weeklyPrompt,
                                newChat = true,
                                rangeName = SummaryRange.DAYS_7.name,
                                tag = null,
                            ),
                        )
                    },
                )
                Spacer(modifier = Modifier.height(tokens.sectionGap))
                AiQuickQuestionRow(
                    icon = Icons.Outlined.AutoAwesome,
                    label = stringResource(R.string.ai_v3_quick_ask),
                    desc = stringResource(R.string.ai_v3_quick_ask_desc),
                    onClick = {
                        navController.navigate(
                            Screen.AiChat(
                                newChat = true,
                                rangeName = uiState.range.name,
                                tag = uiState.selectedTag,
                                showPresets = true,
                            ),
                        )
                    },
                )
                Spacer(modifier = Modifier.height(tokens.sectionGap))
                AiQuickQuestionRow(
                    icon = Icons.Outlined.LocalOffer,
                    label = stringResource(R.string.ai_v3_quick_tag),
                    desc = stringResource(R.string.ai_v3_quick_tag_desc),
                    onClick = { navController.navigate(Screen.AiTagOrganize) },
                )
                Spacer(modifier = Modifier.height(tokens.spaceS))
            }
            // 首屏输入框：发送后进对话页（带当前参考范围），对话能力都在对话页
            Column(modifier = Modifier.imePadding()) {
                AiBottomInput(
                    focusRequester = remember { FocusRequester() },
                    text = homeInput,
                    onTextChange = { homeInput = it },
                    isGenerating = false,
                    onAddContext = {
                        viewModel.refreshContextOptions()
                        showScopeDialog = true
                    },
                    onSend = { input ->
                        homeInput = ""
                        navController.navigate(
                            Screen.AiChat(
                                initialPrompt = input,
                                newChat = true,
                                rangeName = uiState.range.name,
                                tag = uiState.selectedTag,
                            ),
                        )
                    },
                    onStop = {},
                )
            }
        }
    }

    if (showRandomInsightDialog) {
        AiRandomInsightDialog(
            state = insightState,
            onRegenerate = insightViewModel::generateRandomInsight,
            onOpenNote = { noteId ->
                showRandomInsightDialog = false
                insightViewModel.clearRandomInsight()
                navController.navigate(Screen.MemoPreview(noteId))
            },
            onDismiss = {
                showRandomInsightDialog = false
                insightViewModel.clearRandomInsight()
            },
        )
    }

    if (showYearLetterDialog) {
        AiYearLetterDialog(
            state = insightState,
            onRegenerate = insightViewModel::generateYearLetter,
            onSave = insightViewModel::saveYearLetter,
            onDismiss = {
                showYearLetterDialog = false
                insightViewModel.clearYearLetter()
            },
        )
    }

    if (showScopeDialog) {
        AiContextScopeDialog(
            uiState = uiState,
            onConfirmScope = viewModel::setScope,
            onDismiss = { showScopeDialog = false },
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

    if (showSettingsDialog) {
        AiSettingsDialog(
            insightFrequency = insightState.frequency,
            onFrequencyChange = insightViewModel::setFrequency,
            onOpenKey = { channel ->
                showSettingsDialog = false
                keyDialogChannel = channel
            },
            onDismiss = { showSettingsDialog = false },
        )
    }

    keyDialogChannel?.let { channel ->
        ApiKeyDialog(
            viewModel = keyViewModel,
            channel = channel,
            onDismiss = { keyDialogChannel = null },
        )
    }
}

/**
 * 点击「AI 洞察」后的极简结果弹窗：本地跨时间段随机抽 2~4 条真实笔记，
 * AI 按 💡标题 + 一段洞察 + 🧭反思问题输出；可换一条重新抽样，
 * 引用笔记可点开核对原文。关闭时取消未完成请求。
 */
@Composable
private fun AiRandomInsightDialog(
    state: AiInsightUiState,
    onRegenerate: () -> Unit,
    onOpenNote: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .clip(RoundedCornerShape(tokens.groupCardCorner + 4.dp))
                .background(aiCardColor())
                .verticalScroll(rememberScrollState())
                .padding(tokens.spaceL + 2.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AiIconBox(icon = Icons.Outlined.Lightbulb, accent = palette.primary)
                Spacer(modifier = Modifier.width(tokens.rowIconGap))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.ai_random_insight_title),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = SaltTheme.colors.text,
                    )
                    Text(
                        text = stringResource(R.string.ai_random_insight_subtitle),
                        fontSize = 12.sp,
                        color = SaltTheme.colors.subText,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.back),
                        tint = SaltTheme.colors.subText,
                    )
                }
            }
            Spacer(modifier = Modifier.height(tokens.spaceL))
            when {
                state.randomInsightLoading -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = palette.primary,
                            strokeWidth = 2.5.dp,
                        )
                        Spacer(modifier = Modifier.width(tokens.spaceM))
                        Text(
                            text = stringResource(R.string.ai_random_insight_loading),
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = SaltTheme.colors.subText,
                        )
                    }
                }
                state.randomInsightError != null -> {
                    Text(
                        text = state.randomInsightError.orEmpty(),
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        color = SaltTheme.colors.text,
                    )
                }
                state.randomInsight != null -> {
                    val insight = checkNotNull(state.randomInsight)
                    val lines = insight.text.lineSequence()
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                        .toList()
                    lines.forEachIndexed { index, line ->
                        when {
                            line.contains("💡") -> Text(
                                text = line.removePrefix("###").trim(),
                                fontSize = 18.sp,
                                lineHeight = 25.sp,
                                fontWeight = FontWeight.Bold,
                                color = SaltTheme.colors.text,
                            )
                            line.contains("🧭") -> Text(
                                text = line.removePrefix(">").trim(),
                                fontSize = 14.sp,
                                lineHeight = 21.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.primary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(tokens.iconBoxCorner))
                                    .background(palette.soft)
                                    .padding(tokens.spaceM),
                            )
                            else -> Text(
                                text = line,
                                fontSize = 15.sp,
                                lineHeight = 23.sp,
                                color = SaltTheme.colors.text,
                            )
                        }
                        if (index < lines.lastIndex) {
                            Spacer(modifier = Modifier.height(tokens.spaceM))
                        }
                    }
                    if (insight.references.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(tokens.spaceL))
                        Text(
                            text = stringResource(R.string.ai_random_insight_references),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SaltTheme.colors.subText,
                        )
                        Spacer(modifier = Modifier.height(tokens.spaceS))
                        insight.references.forEach { reference ->
                            AiReferenceNoteCard(
                                reference = reference,
                                onClick = { onOpenNote(reference.noteId) },
                            )
                            Spacer(modifier = Modifier.height(tokens.spaceS))
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(tokens.spaceL))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.ai_random_insight_close),
                    fontSize = 13.sp,
                    color = SaltTheme.colors.subText,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = tokens.spaceM, vertical = tokens.spaceS + 1.dp),
                )
                Spacer(modifier = Modifier.width(tokens.sectionGap))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(
                            if (state.randomInsightLoading) {
                                palette.primary.copy(alpha = 0.45f)
                            } else {
                                palette.primary
                            },
                        )
                        .clickable(enabled = !state.randomInsightLoading, onClick = onRegenerate)
                        .padding(horizontal = tokens.spaceL, vertical = tokens.spaceS + 1.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(tokens.spaceXs + 1.dp))
                    Text(
                        text = stringResource(
                            if (state.randomInsightError != null) {
                                R.string.ai_random_insight_retry
                            } else {
                                R.string.ai_random_insight_again
                            },
                        ),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

/**
 * 「写给过去一年自己的一封信」弹窗：本地按月抽样过去 365 天真实笔记，
 * AI 按用户提示词写信；可复制、存为笔记、重新写一封。关闭时取消未完成请求。
 */
@Composable
private fun AiYearLetterDialog(
    state: AiInsightUiState,
    onRegenerate: () -> Unit,
    onSave: ((Boolean) -> Unit) -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    val clipboard = LocalClipboardManager.current
    val copiedText = stringResource(R.string.ai_year_letter_copied)
    val savedText = stringResource(R.string.ai_chat_saved_note)
    val saveFailedText = stringResource(R.string.ai_chat_save_failed)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 680.dp)
                .clip(RoundedCornerShape(tokens.groupCardCorner + 4.dp))
                .background(aiCardColor())
                .verticalScroll(rememberScrollState())
                .padding(tokens.spaceL + 2.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AiIconBox(icon = Icons.Outlined.MailOutline, accent = palette.primary)
                Spacer(modifier = Modifier.width(tokens.rowIconGap))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.ai_year_letter_title),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = SaltTheme.colors.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.ai_year_letter_subtitle),
                        fontSize = 12.sp,
                        color = SaltTheme.colors.subText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.back),
                        tint = SaltTheme.colors.subText,
                    )
                }
            }
            Spacer(modifier = Modifier.height(tokens.spaceL))
            when {
                state.yearLetterLoading -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = palette.primary,
                            strokeWidth = 2.5.dp,
                        )
                        Spacer(modifier = Modifier.width(tokens.spaceM))
                        Text(
                            text = stringResource(R.string.ai_year_letter_loading),
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = SaltTheme.colors.subText,
                        )
                    }
                }
                state.yearLetterError != null -> {
                    Text(
                        text = state.yearLetterError.orEmpty(),
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        color = SaltTheme.colors.text,
                    )
                }
                state.yearLetter != null -> {
                    val letter = checkNotNull(state.yearLetter)
                    letter.text.split(Regex("\\n\\s*\\n"))
                        .map { it.trim() }.filter { it.isNotBlank() }
                        .forEachIndexed { index, paragraph ->
                            if (index > 0) Spacer(modifier = Modifier.height(tokens.spaceM))
                            Text(
                                text = paragraph.removePrefix("#").trim(),
                                fontSize = 15.sp,
                                lineHeight = 25.sp,
                                color = SaltTheme.colors.text,
                            )
                        }
                    Spacer(modifier = Modifier.height(tokens.spaceL))
                    Text(
                        text = stringResource(
                            R.string.ai_year_letter_basis,
                            letter.monthCount,
                            letter.sampledCount,
                            letter.totalCount,
                        ),
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = SaltTheme.colors.subText,
                    )
                }
            }
            Spacer(modifier = Modifier.height(tokens.spaceL))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (state.yearLetter != null) {
                    Text(
                        text = stringResource(R.string.ai_year_letter_copy),
                        fontSize = 13.sp,
                        color = SaltTheme.colors.subText,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .clickable {
                                clipboard.setText(AnnotatedString(state.yearLetter.text))
                                toast(copiedText)
                            }
                            .padding(horizontal = tokens.spaceM, vertical = tokens.spaceS + 1.dp),
                    )
                    Text(
                        text = stringResource(
                            if (state.yearLetterSaved) R.string.ai_year_letter_saved
                            else R.string.ai_year_letter_save,
                        ),
                        fontSize = 13.sp,
                        color = if (state.yearLetterSaved) palette.primary else SaltTheme.colors.subText,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .clickable(enabled = !state.yearLetterSaved) {
                                onSave { saved -> toast(if (saved) savedText else saveFailedText) }
                            }
                            .padding(horizontal = tokens.spaceM, vertical = tokens.spaceS + 1.dp),
                    )
                }
                Spacer(modifier = Modifier.width(tokens.sectionGap))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(
                            if (state.yearLetterLoading) palette.primary.copy(alpha = 0.45f)
                            else palette.primary,
                        )
                        .clickable(enabled = !state.yearLetterLoading, onClick = onRegenerate)
                        .padding(horizontal = tokens.spaceL, vertical = tokens.spaceS + 1.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(tokens.spaceXs + 1.dp))
                    Text(
                        text = stringResource(
                            if (state.yearLetterError != null) R.string.ai_random_insight_retry
                            else R.string.ai_year_letter_again,
                        ),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

/** 所选通道需 Key 但还没填时的引导卡：填对应 Key 即可使用。 */
@Composable
private fun AiChannelSetupCard(
    channel: AiChannel,
    onSetupKey: (AiChannel) -> Unit,
) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 2.dp, shape = RoundedCornerShape(tokens.groupCardCorner), clip = false)
            .clip(RoundedCornerShape(tokens.groupCardCorner))
            .background(aiCardColor())
            .padding(tokens.spaceL),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AiIconBox(icon = Icons.Outlined.VpnKey, accent = palette.primary)
            Spacer(modifier = Modifier.width(tokens.rowIconGap))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.ai_v3_no_key_title),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SaltTheme.colors.text,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(
                        if (channel == AiChannel.DEEPSEEK) R.string.ai_no_key_desc_deepseek
                        else R.string.ai_no_key_desc_zhipu,
                    ),
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = SaltTheme.colors.subText,
                )
            }
        }
        Spacer(modifier = Modifier.height(tokens.spaceM))
        Row(horizontalArrangement = Arrangement.spacedBy(tokens.sectionGap)) {
            Text(
                text = stringResource(
                    if (channel == AiChannel.DEEPSEEK) R.string.ai_no_key_action_deepseek
                    else R.string.ai_no_key_action_zhipu,
                ),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(palette.primary)
                    .clickable { onSetupKey(channel) }
                    .padding(horizontal = tokens.spaceL, vertical = tokens.spaceS + 1.dp),
            )
        }
    }
}

/**
 * AI 洞察卡：类型标签 + 一句发现 + 证据（本地真实统计）+ 引用笔记 + 反问；
 * 「深聊」以引用笔记为上下文进对话，「不感兴趣」收起且当天不再推。
 * headline/question 为空时用本地规则三语文案（无 Key/请求失败兜底）。
 */
@Composable
private fun AiInsightCard(
    insight: AiInsight,
    onDeepChat: (String) -> Unit,
    onDismiss: () -> Unit,
    onOpenNote: (Long) -> Unit,
) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    val bucketLabel = stringResource(
        when (insight.bucket) {
            0 -> R.string.ai_insight_bucket_morning
            1 -> R.string.ai_insight_bucket_afternoon
            3 -> R.string.ai_insight_bucket_night
            else -> R.string.ai_insight_bucket_evening
        },
    )
    val dateLabel = remember(insight.oldestTime) {
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(insight.oldestTime)
    }
    val headline = insight.headline.ifBlank {
        stringResource(
            when (insight.type) {
                AiInsightType.HABIT -> R.string.ai_insight_local_habit
                AiInsightType.THEME -> R.string.ai_insight_local_theme
                AiInsightType.REUNION -> R.string.ai_insight_local_reunion
                AiInsightType.FOLLOW_UP -> R.string.ai_insight_local_follow_up
            },
            when (insight.type) {
                AiInsightType.HABIT -> bucketLabel
                AiInsightType.THEME -> insight.tag.orEmpty()
                AiInsightType.REUNION -> dateLabel
                AiInsightType.FOLLOW_UP -> ""
            },
        )
    }
    val evidence = when (insight.type) {
        AiInsightType.HABIT -> stringResource(
            R.string.ai_insight_evidence_habit,
            insight.noteCount, insight.itemCount, bucketLabel,
        )
        AiInsightType.THEME -> stringResource(
            R.string.ai_insight_evidence_theme,
            insight.noteCount, insight.tag.orEmpty(),
        )
        AiInsightType.REUNION -> stringResource(
            R.string.ai_insight_evidence_reunion, dateLabel,
        )
        AiInsightType.FOLLOW_UP -> stringResource(
            R.string.ai_insight_evidence_follow_up,
            insight.itemCount, insight.noteCount, dateLabel,
        )
    }
    val question = insight.question.ifBlank {
        stringResource(
            when (insight.type) {
                AiInsightType.HABIT -> R.string.ai_insight_question_habit
                AiInsightType.THEME -> R.string.ai_insight_question_theme
                AiInsightType.REUNION -> R.string.ai_insight_question_reunion
                AiInsightType.FOLLOW_UP -> R.string.ai_insight_question_follow_up
            },
        )
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 2.dp, shape = RoundedCornerShape(tokens.groupCardCorner), clip = false)
            .clip(RoundedCornerShape(tokens.groupCardCorner))
            .background(aiCardColor())
            .padding(tokens.spaceL),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Outlined.Lightbulb,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size(tokens.iconGlyph - 4.dp),
            )
            Spacer(modifier = Modifier.width(tokens.spaceS - 2.dp))
            Text(
                text = stringResource(
                    when (insight.type) {
                        AiInsightType.HABIT -> R.string.ai_insight_type_habit
                        AiInsightType.THEME -> R.string.ai_insight_type_theme
                        AiInsightType.REUNION -> R.string.ai_insight_type_reunion
                        AiInsightType.FOLLOW_UP -> R.string.ai_insight_type_follow_up
                    },
                ),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(palette.soft)
                    .padding(horizontal = tokens.sectionGap, vertical = tokens.spaceXs),
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = stringResource(R.string.ai_insight_local_badge),
                fontSize = 11.sp,
                color = SaltTheme.colors.subText,
                maxLines = 1,
            )
        }
        Spacer(modifier = Modifier.height(tokens.spaceM))
        Text(
            text = headline,
            fontSize = 16.sp,
            lineHeight = 23.sp,
            fontWeight = FontWeight.SemiBold,
            color = SaltTheme.colors.text,
        )
        Spacer(modifier = Modifier.height(tokens.spaceS - 2.dp))
        Text(
            text = evidence,
            fontSize = 12.5.sp,
            lineHeight = 18.sp,
            color = SaltTheme.colors.subText,
        )
        if (insight.references.isNotEmpty()) {
            Spacer(modifier = Modifier.height(tokens.spaceM))
            insight.references.take(3).forEach { reference ->
                AiReferenceNoteCard(
                    reference = reference,
                    onClick = { onOpenNote(reference.noteId) },
                )
                Spacer(modifier = Modifier.height(tokens.spaceS))
            }
        }
        Text(
            text = question,
            fontSize = 13.5.sp,
            lineHeight = 20.sp,
            color = palette.primary,
        )
        Spacer(modifier = Modifier.height(tokens.rowPaddingH))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.ai_insight_deep_chat),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(palette.primary)
                    .clickable { onDeepChat(question) }
                    .padding(horizontal = tokens.spaceL + 2.dp, vertical = tokens.spaceS + 1.dp),
            )
            Spacer(modifier = Modifier.width(tokens.sectionGap))
            Text(
                text = stringResource(R.string.ai_insight_not_interested),
                fontSize = 13.sp,
                color = SaltTheme.colors.subText,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = tokens.spaceM, vertical = tokens.spaceS + 1.dp),
            )
        }
    }
}

/** 快捷提问行：图标 + 标题 + 一行说明，整行点击。 */
@Composable
private fun AiQuickQuestionRow(
    icon: ImageVector,
    label: String,
    desc: String,
    onClick: () -> Unit,
) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 2.dp, shape = RoundedCornerShape(tokens.groupCardCorner), clip = false)
            .clip(RoundedCornerShape(tokens.groupCardCorner))
            .background(aiCardColor())
            .clickable(onClick = onClick)
            .padding(tokens.spaceL),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AiIconBox(icon = icon, accent = palette.primary)
        Spacer(modifier = Modifier.width(tokens.rowIconGap))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = SaltTheme.colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = desc,
                fontSize = 12.sp,
                color = SaltTheme.colors.subText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.Outlined.KeyboardArrowDown,
            contentDescription = null,
            tint = SaltTheme.colors.subText,
            modifier = Modifier
                .size(tokens.iconGlyph - 2.dp)
                .rotate(-90f),
        )
    }
}

/**
 * AI 设置弹层（右上角入口）：AI 通道选择（智谱免费主通道 / DeepSeek 自备 Key）
 * + 对应 Key 引导与隐私说明 + 自动生成标签开关 + 洞察频率。
 * 通道显式选择后严格按所选发送；整个 AI 模块在薪火计划内（入口已门控）。
 */
@OptIn(UnstableSaltApi::class)
@Composable
private fun AiSettingsDialog(
    insightFrequency: AiInsightFrequency,
    onFrequencyChange: (AiInsightFrequency) -> Unit,
    onOpenKey: (AiChannel) -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    val scope = rememberCoroutineScope()
    val channel by SharedPreferencesUtils.aiChannel.collectAsState(AiChannel.ZHIPU)
    val zhipuKey by SharedPreferencesUtils.zhipuApiKey.collectAsState(null)
    val deepSeekKey by SharedPreferencesUtils.deepSeekApiKey.collectAsState(null)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(tokens.groupCardCorner + 4.dp))
                .background(aiCardColor())
                .padding(tokens.spaceL + 2.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionHeader(
                    icon = Icons.Outlined.Settings,
                    title = stringResource(R.string.ai_settings_title),
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(R.string.ai_channel_xinhuo_badge),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.primary,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(palette.soft)
                        .padding(horizontal = tokens.sectionGap, vertical = tokens.spaceXs),
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.back),
                        tint = SaltTheme.colors.subText,
                    )
                }
            }
            Spacer(modifier = Modifier.height(tokens.rowPaddingH))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                // 通道选择：智谱推荐为主通道，DeepSeek 为进阶选项
                Text(
                    text = stringResource(R.string.ai_channel_title),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SaltTheme.colors.text,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.ai_channel_sub),
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = SaltTheme.colors.subText,
                )
                Spacer(modifier = Modifier.height(tokens.sectionGap))
                AiChannelOption(
                    title = stringResource(R.string.ai_channel_zhipu_title),
                    badge = stringResource(R.string.ai_channel_badge_recommended),
                    desc = stringResource(R.string.ai_channel_zhipu_desc),
                    selected = channel == AiChannel.ZHIPU,
                    onClick = {
                        scope.launch { SharedPreferencesUtils.updateAiChannel(AiChannel.ZHIPU) }
                    },
                )
                Spacer(modifier = Modifier.height(tokens.spaceS))
                AiChannelOption(
                    title = stringResource(R.string.ai_channel_deepseek_title),
                    badge = stringResource(R.string.ai_channel_badge_advanced),
                    desc = stringResource(R.string.ai_channel_deepseek_desc),
                    selected = channel == AiChannel.DEEPSEEK,
                    onClick = {
                        scope.launch {
                            SharedPreferencesUtils.updateAiChannel(AiChannel.DEEPSEEK)
                        }
                    },
                )
                Spacer(modifier = Modifier.height(tokens.spaceM))
                // 所选通道的下一步：填 Key，并明示隐私去向
                when (channel) {
                    AiChannel.ZHIPU -> {
                        AiChannelKeyRow(
                            configured = !zhipuKey.isNullOrBlank(),
                            actionText = stringResource(
                                if (!zhipuKey.isNullOrBlank()) R.string.ai_channel_key_change
                                else R.string.ai_no_key_action_zhipu,
                            ),
                            onClick = { onOpenKey(AiChannel.ZHIPU) },
                        )
                        Spacer(modifier = Modifier.height(tokens.spaceS))
                        Text(
                            text = stringResource(R.string.ai_privacy_zhipu),
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            color = SaltTheme.colors.subText,
                        )
                    }
                    AiChannel.DEEPSEEK -> {
                        AiChannelKeyRow(
                            configured = !deepSeekKey.isNullOrBlank(),
                            actionText = stringResource(
                                if (!deepSeekKey.isNullOrBlank()) R.string.ai_channel_key_change
                                else R.string.ai_no_key_action_deepseek,
                            ),
                            onClick = { onOpenKey(AiChannel.DEEPSEEK) },
                        )
                        Spacer(modifier = Modifier.height(tokens.spaceS))
                        Text(
                            text = stringResource(R.string.ai_privacy_deepseek),
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            color = SaltTheme.colors.subText,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(tokens.spaceM))
                // 自动生成标签开关（原首屏卡片搬家至此）
                AutoTagSettingCard()
                Spacer(modifier = Modifier.height(tokens.spaceL))
                // 洞察频率：每天一条 / 仅重要时 / 关闭
                Text(
                    text = stringResource(R.string.ai_insight_freq_title),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SaltTheme.colors.text,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.ai_insight_freq_desc),
                    fontSize = 12.sp,
                    color = SaltTheme.colors.subText,
                )
                Spacer(modifier = Modifier.height(tokens.sectionGap))
                Row(horizontalArrangement = Arrangement.spacedBy(tokens.spaceS)) {
                    AiScopeChip(
                        label = stringResource(R.string.ai_insight_freq_daily),
                        selected = insightFrequency == AiInsightFrequency.DAILY,
                        onClick = { onFrequencyChange(AiInsightFrequency.DAILY) },
                    )
                    AiScopeChip(
                        label = stringResource(R.string.ai_insight_freq_important),
                        selected = insightFrequency == AiInsightFrequency.IMPORTANT_ONLY,
                        onClick = { onFrequencyChange(AiInsightFrequency.IMPORTANT_ONLY) },
                    )
                    AiScopeChip(
                        label = stringResource(R.string.ai_insight_freq_off),
                        selected = insightFrequency == AiInsightFrequency.OFF,
                        onClick = { onFrequencyChange(AiInsightFrequency.OFF) },
                    )
                }
            }
        }
    }
}

/** 通道选择卡：标题 + 徽章（推荐/有限额/进阶）+ 一行说明，选中描边 + 对勾。 */
@Composable
private fun AiChannelOption(
    title: String,
    badge: String,
    desc: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(tokens.groupCardCorner - 4.dp))
            .background(if (selected) palette.soft else SaltTheme.colors.background)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) palette.primary
                else SaltTheme.colors.subText.copy(alpha = 0.18f),
                shape = RoundedCornerShape(tokens.groupCardCorner - 4.dp),
            )
            .clickable(onClick = onClick)
            .padding(tokens.rowPaddingH),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SaltTheme.colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(modifier = Modifier.width(tokens.spaceS))
                Text(
                    text = badge,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.primary,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(aiCardColor())
                        .padding(horizontal = tokens.spaceS, vertical = 2.dp),
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = desc,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = SaltTheme.colors.subText,
            )
        }
        if (selected) {
            Spacer(modifier = Modifier.width(tokens.spaceS))
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size(tokens.iconGlyph),
            )
        }
    }
}

/** 所选 Key 通道的 Key 状态行：已保存/本机保存说明 + 去获取/更换按钮。 */
@Composable
private fun AiChannelKeyRow(
    configured: Boolean,
    actionText: String,
    onClick: () -> Unit,
) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(tokens.groupCardCorner - 4.dp))
            .background(SaltTheme.colors.background)
            .clickable(onClick = onClick)
            .padding(tokens.rowPaddingH),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AiIconBox(icon = Icons.Outlined.VpnKey, accent = palette.primary)
        Spacer(modifier = Modifier.width(tokens.rowIconGap))
        Text(
            text = stringResource(
                if (configured) R.string.ai_key_saved else R.string.ai_channel_key_missing,
            ),
            fontSize = 13.sp,
            color = SaltTheme.colors.text,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = actionText,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.primary,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/**
 * 标签整理二级页（首屏快捷提问唯一入口）：优化所有标签 / 精简小标签清理空标签 /
 * 为无标签笔记补标签，复用 AiTagViewModel 原逻辑——先逐条列出建议，确认后才应用，
 * 应用前本机备份原文且可一键恢复。
 */
@Composable
fun AiTagOrganizePage(navController: NavHostController) {
    AiProGate(navController = navController) {
        AiTagOrganizeContent(navController = navController)
    }
}

@OptIn(UnstableSaltApi::class)
@Composable
private fun AiTagOrganizeContent(navController: NavHostController) {
    val tokens = LocalDensityTokens.current
    val tagViewModel: AiTagViewModel = hiltViewModel()
    val tagState by tagViewModel.uiState.collectAsState()
    val tagStats by tagViewModel.stats.collectAsState()
    val tagBackup by tagViewModel.tagBackup.collectAsState()
    val palette = LocalAppPalette.current

    LaunchedEffect(Unit) { tagViewModel.refreshStats() }

    RYScaffold(
        navController = null,
        customTopBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SaltTheme.colors.background)
                    .statusBarsPadding()
                    .padding(horizontal = tokens.spaceS - 2.dp, vertical = tokens.spaceS),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = { navController.debouncedPopBackStack() },
                    modifier = Modifier.size(maxOf(tokens.topCircleButton, tokens.touchTargetMin)),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.back),
                        tint = SaltTheme.colors.text,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.ai_tag_organize_title),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = SaltTheme.colors.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(
                            R.string.ai_tag_stat_total,
                        ) + " ${tagStats.totalTags} · " +
                            stringResource(R.string.ai_tag_stat_untagged) +
                            " ${tagStats.untaggedNotes} · " +
                            stringResource(R.string.ai_tag_stat_notes) +
                            " ${tagStats.totalNotes}",
                        fontSize = 11.sp,
                        color = SaltTheme.colors.subText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(SaltTheme.colors.background)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = tokens.spaceL, vertical = tokens.spaceM),
        ) {
            Text(
                text = stringResource(R.string.ai_tag_organize_desc),
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = SaltTheme.colors.subText,
            )
            Spacer(modifier = Modifier.height(tokens.rowPaddingH))
            TagTaskCenter(
                tagState = tagState,
                tagStats = tagStats,
                onRunGenerate = tagViewModel::generateMissingTags,
                onRunOptimize = tagViewModel::regenerateAllTags,
                onRunSimplify = tagViewModel::previewSimplifyTags,
                onApplyPending = tagViewModel::applyPending,
            )
            // 改前备份恢复（应用标签变更前自动快照，仅保留最近一次）
            tagBackup?.let { backup ->
                Spacer(modifier = Modifier.height(tokens.spaceM))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(elevation = 2.dp, shape = RoundedCornerShape(tokens.groupCardCorner), clip = false)
                        .clip(RoundedCornerShape(tokens.groupCardCorner))
                        .background(aiCardColor())
                        .padding(tokens.spaceL),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AiIconBox(icon = Icons.Outlined.History, accent = palette.primary)
                    Spacer(modifier = Modifier.width(tokens.rowIconGap))
                    Text(
                        text = stringResource(
                            R.string.ai_tag_backup_note,
                            remember(backup.createdAt) {
                                SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
                                    .format(backup.createdAt)
                            },
                        ),
                        fontSize = 13.sp,
                        color = SaltTheme.colors.text,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(tokens.sectionGap))
                    Text(
                        text = stringResource(R.string.ai_tag_restore_backup),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(palette.soft)
                            .clickable(
                                enabled = !tagState.isRunning && !tagState.isApplying,
                                onClick = tagViewModel::restoreTagBackup,
                            )
                            .padding(horizontal = tokens.rowPaddingH, vertical = tokens.spaceS),
                    )
                }
            }
            Spacer(modifier = Modifier.height(tokens.spaceL))
        }
    }
}

/**
 * AI 聊天页（独立全屏页）：首屏输入/快捷提问/洞察深聊/历史会话都进这里。
 * 顶栏：返回 + 渐变头像 +「AI 助手」+ 通道状态小字 + 历史抽屉 / 新对话 / 更多菜单
 * （参考范围 / AI 设置含通道选择；标签整理不在这里，唯一入口是首屏快捷提问）；
 * 输入框上方常驻上下文条（时间范围 + 标签范围 + 手选笔记，真实影响发送）；
 * 空状态给预设问题 chips（月度回顾/待办梳理等，各自带范围）；对话气泡带参考笔记卡与操作行。
 * 状态与发送逻辑全部复用 [AiSummaryViewModel]，会话经 AiChatHistoryStore 持久化。
 *
 * 入口动作等 historyLoaded 后再执行一次，避免与 ViewModel 恢复最近会话的异步竞态。
 * 快捷提问/深聊带范围参数开新对话（不叠加历史标签）；无参数进入则继续最近会话。
 */
@Composable
fun AiChatPage(
    navController: NavHostController,
    sessionId: Long? = null,
    initialPrompt: String? = null,
    newChat: Boolean = false,
    rangeName: String? = null,
    tag: String? = null,
    pinnedNoteIds: List<Long> = emptyList(),
    pinnedOnly: Boolean = false,
    showPresets: Boolean = false,
) {
    AiProGate(navController = navController) {
        AiChatContent(
            navController = navController,
            sessionId = sessionId,
            initialPrompt = initialPrompt,
            newChat = newChat,
            rangeName = rangeName,
            tag = tag,
            pinnedNoteIds = pinnedNoteIds,
            pinnedOnly = pinnedOnly,
            showPresets = showPresets,
        )
    }
}

@OptIn(UnstableSaltApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun AiChatContent(
    navController: NavHostController,
    sessionId: Long?,
    initialPrompt: String?,
    newChat: Boolean,
    rangeName: String?,
    tag: String?,
    pinnedNoteIds: List<Long>,
    pinnedOnly: Boolean,
    showPresets: Boolean,
) {
    val viewModel: AiSummaryViewModel = hiltViewModel()
    val keyViewModel: AiSettingsViewModel = hiltViewModel()
    val insightViewModel: AiInsightViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsState()
    val insightState by insightViewModel.uiState.collectAsState()
    val isConfigured by viewModel.isConfigured.collectAsState()
    val aiChannel by viewModel.aiChannel.collectAsState()
    var keyDialogChannel by remember { mutableStateOf<AiChannel?>(null) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showScopeDialog by remember { mutableStateOf(false) }
    var showAddContextDialog by remember { mutableStateOf(false) }
    val inputFocusRequester = remember { FocusRequester() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val savedText = stringResource(R.string.ai_chat_saved_note)
    val saveFailedText = stringResource(R.string.ai_chat_save_failed)
    val stoppedText = stringResource(R.string.ai_chat_stopped)

    var entryActionApplied by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(uiState.historyLoaded) {
        if (!uiState.historyLoaded || entryActionApplied) return@LaunchedEffect
        entryActionApplied = true
        val entryRange = rangeName?.let {
            runCatching { SummaryRange.valueOf(it) }.getOrNull()
        }
        when {
            sessionId != null -> viewModel.selectSession(sessionId)
            newChat || showPresets || entryRange != null || pinnedNoteIds.isNotEmpty() ||
                !initialPrompt.isNullOrBlank() -> {
                // 快捷提问/深聊/首屏输入：开新对话并应用自带范围，
                // 标签为 null 即全部标签，绝不继承历史会话的标签范围
                viewModel.startFreshChat(
                    range = entryRange ?: SummaryRange.MONTH_1,
                    tag = tag,
                    pinnedIds = pinnedNoteIds,
                    pinnedOnly = pinnedOnly,
                )
                if (!initialPrompt.isNullOrBlank()) {
                    viewModel.send(initialPrompt)
                }
            }
            else -> {
                // 无参数进入：继续最近一段会话（恢复其范围）；没有历史则默认范围新对话
                uiState.sessions.firstOrNull()?.let { viewModel.selectSession(it.id) }
            }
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
                    channel = aiChannel,
                    onBack = { navController.debouncedPopBackStack() },
                    onOpenHistory = { scope.launch { drawerState.open() } },
                    onNewChat = { viewModel.newChat() },
                    onOpenScope = {
                        viewModel.refreshContextOptions()
                        showScopeDialog = true
                    },
                    onOpenSettings = { showSettingsDialog = true },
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
                        onSendPreset = { prompt, range ->
                            viewModel.sendWithScope(prompt, range, null)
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
            onConfirmScope = viewModel::setScope,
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

    if (showSettingsDialog) {
        AiSettingsDialog(
            insightFrequency = insightState.frequency,
            onFrequencyChange = insightViewModel::setFrequency,
            onOpenKey = { channel ->
                showSettingsDialog = false
                keyDialogChannel = channel
            },
            onDismiss = { showSettingsDialog = false },
        )
    }

    keyDialogChannel?.let { channel ->
        ApiKeyDialog(
            viewModel = keyViewModel,
            channel = channel,
            onDismiss = { keyDialogChannel = null },
        )
    }
}

/**
 * 聊天页顶栏：返回 + 渐变头像 +「AI 助手」+ 状态小字（当前通道如实显示）
 * + 历史抽屉 / 新对话 / 更多菜单（参考范围、AI 设置含通道选择）。
 * 自动标签开关与洞察频率已移入 AI 设置；标签整理不在菜单里重复出现。
 */
@OptIn(UnstableSaltApi::class)
@Composable
private fun AiChatTopBar(
    isConfigured: Boolean,
    channel: AiChannel,
    onBack: () -> Unit,
    onOpenHistory: () -> Unit,
    onNewChat: () -> Unit,
    onOpenScope: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    var moreExpanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SaltTheme.colors.background)
            .statusBarsPadding()
            .padding(horizontal = tokens.spaceS - 2.dp, vertical = tokens.spaceS),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(maxOf(tokens.topCircleButton, tokens.touchTargetMin))) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back),
                tint = SaltTheme.colors.text,
            )
        }
        Box(
            modifier = Modifier
                .size(tokens.iconBox - 2.dp)
                .clip(RoundedCornerShape(tokens.iconBoxCorner))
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
                modifier = Modifier.size(tokens.iconGlyph),
            )
        }
        Spacer(modifier = Modifier.width(tokens.sectionGap))
        Column(
            modifier = Modifier
                .weight(1f)
                .clickable(enabled = !isConfigured, onClick = onOpenSettings),
        ) {
            Text(
                text = stringResource(R.string.ai_dash_title),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = SaltTheme.colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = stringResource(
                    when {
                        channel == AiChannel.ZHIPU && isConfigured ->
                            R.string.ai_chat_status_zhipu
                        channel == AiChannel.DEEPSEEK && isConfigured ->
                            R.string.ai_chat_status_configured
                        else -> R.string.ai_chat_status_unconfigured
                    },
                ),
                fontSize = 11.sp,
                color = if (isConfigured) SaltTheme.colors.subText else Color(0xFFD96A1B),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onOpenHistory, modifier = Modifier.size(maxOf(tokens.topCircleButton, tokens.touchTargetMin))) {
            Icon(
                imageVector = Icons.Outlined.History,
                contentDescription = stringResource(R.string.ai_chat_history),
                tint = SaltTheme.colors.text,
                modifier = Modifier.size(21.dp),
            )
        }
        IconButton(onClick = onNewChat, modifier = Modifier.size(maxOf(tokens.topCircleButton, tokens.touchTargetMin))) {
            Icon(
                imageVector = Icons.Outlined.EditNote,
                contentDescription = stringResource(R.string.ai_chat_new),
                tint = SaltTheme.colors.text,
                modifier = Modifier.size(tokens.iconGlyph + 2.dp),
            )
        }
        Box {
            IconButton(onClick = { moreExpanded = true }, modifier = Modifier.size(maxOf(tokens.topCircleButton, tokens.touchTargetMin))) {
                Icon(
                    imageVector = Icons.Outlined.MoreVert,
                    contentDescription = stringResource(R.string.more),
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
                    text = stringResource(R.string.ai_chat_context_title),
                    icon = Icons.Outlined.DateRange,
                ) {
                    moreExpanded = false
                    onOpenScope()
                }
                MoreMenuItem(
                    text = stringResource(R.string.ai_settings_title),
                    icon = Icons.Outlined.Settings,
                ) {
                    moreExpanded = false
                    onOpenSettings()
                }
            }
        }
    }
}

/**
 * 参考范围行：「正在参考：{时间范围}笔记 · N篇 · {标签/全部标签}」+ 手选数，
 * N 为当前上下文实际会纳入发送的笔记数（与发送同一口径）。点击打开范围弹层。
 * 深聊模式只显示洞察引用篇数。
 */
@Composable
private fun AiContextBar(
    uiState: AiSummaryUiState,
    onClick: () -> Unit,
    onClearPinned: () -> Unit,
    horizontalPadding: Int = 14,
) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    val label = if (uiState.pinnedOnly) {
        stringResource(R.string.ai_scope_pinned_only, uiState.pinnedNoteIds.size)
    } else {
        val pinnedText = if (uiState.pinnedNoteIds.isNotEmpty()) {
            stringResource(R.string.ai_chat_context_pinned, uiState.pinnedNoteIds.size)
        } else {
            ""
        }
        stringResource(
            R.string.ai_chat_context_ref,
            stringResource(uiState.range.labelRes),
            uiState.rangeNoteCount,
        ) + " · " + (uiState.selectedTag ?: stringResource(R.string.ai_chat_tag_all)) + pinnedText
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SaltTheme.colors.background)
            .padding(horizontal = horizontalPadding.dp, vertical = tokens.spaceXs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(99.dp))
                .background(palette.soft)
                .clickable(onClick = onClick)
                .padding(horizontal = tokens.spaceM, vertical = tokens.spaceS),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.DateRange,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(tokens.spaceS - 2.dp))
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
                    contentDescription = stringResource(R.string.cancel),
                    tint = palette.primary,
                    modifier = Modifier
                        .size(tokens.iconGlyph - 4.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onClearPinned),
                )
                Spacer(modifier = Modifier.width(2.dp))
            }
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size(tokens.iconGlyph - 4.dp),
            )
        }
    }
}

@Composable
private fun aiCardColor(): Color =
    if (LocalAppPalette.current.isDark) SaltTheme.colors.subBackground else Color.White


@Composable
private fun aiTealAccent(): Color =
    if (LocalAppPalette.current.isDark) Color(0xFF3CC9D1) else Color(0xFF0E8E96)

@Composable
private fun aiOrangeAccent(): Color =
    if (LocalAppPalette.current.isDark) Color(0xFFF0A35E) else Color(0xFFD96A1B)

@Composable
private fun aiPurpleAccent(): Color =
    if (LocalAppPalette.current.isDark) Color(0xFFA986FF) else Color(0xFF7B4FD6)


@Composable
private fun AiIconBox(icon: ImageVector, accent: Color) {
    val tokens = LocalDensityTokens.current
    val isDark = LocalAppPalette.current.isDark
    Box(
        modifier = Modifier
            .size(tokens.iconBox)
            .clip(RoundedCornerShape(tokens.iconBoxCorner))
            .background(accent.copy(alpha = if (isDark) 0.18f else 0.10f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(tokens.iconGlyph),
        )
    }
}


@Composable
private fun TagTaskCenter(
    tagState: AiTagUiState,
    tagStats: AiTagStats,
    onRunGenerate: () -> Unit,
    onRunOptimize: () -> Unit,
    onRunSimplify: () -> Unit,
    onApplyPending: () -> Unit,
) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    val enabled = !tagState.isRunning && !tagState.isApplying
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 2.dp, shape = RoundedCornerShape(tokens.groupCardCorner), clip = false)
            .clip(RoundedCornerShape(tokens.groupCardCorner))
            .background(aiCardColor())
            .padding(tokens.spaceL),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.ai_task_center_title),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = SaltTheme.colors.text,
                modifier = Modifier.weight(1f),
            )
            if (tagState.isRunning) {
                Text(
                    text = stringResource(R.string.ai_task_running_badge),
                    maxLines = 1,
                    softWrap = false,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(palette.soft)
                        .padding(horizontal = tokens.spaceS + 1.dp, vertical = tokens.spaceXs),
                )
            }
        }
        Spacer(modifier = Modifier.height(tokens.spaceM))

        // 无标签笔记为 0 时该任务没有执行意义，直接隐藏
        if (tagStats.untaggedNotes > 0) {
            TaskRow(
                icon = Icons.Outlined.AutoAwesome,
                accent = palette.primary,
                title = stringResource(R.string.ai_task_generate, tagStats.untaggedNotes),
                running = tagState.isRunning && tagState.lastAction == AiTagAction.GENERATE_MISSING,
                done = tagState.done,
                total = tagState.total,
                enabled = enabled,
                onClick = onRunGenerate,
            )
            Spacer(modifier = Modifier.height(tokens.sectionGap))
        }
        TaskRow(
            icon = Icons.Outlined.TrendingUp,
            accent = aiTealAccent(),
            title = stringResource(R.string.ai_task_optimize),
            running = tagState.isRunning && tagState.lastAction == AiTagAction.REGENERATE_ALL,
            done = tagState.done,
            total = tagState.total,
            enabled = enabled,
            onClick = onRunOptimize,
        )
        Spacer(modifier = Modifier.height(tokens.sectionGap))
        TaskRow(
            icon = Icons.Outlined.LocalOffer,
            accent = aiPurpleAccent(),
            title = stringResource(R.string.ai_task_simplify),
            running = tagState.isRunning && tagState.lastAction == AiTagAction.SIMPLIFY_TAGS,
            done = tagState.done,
            total = tagState.total,
            enabled = enabled,
            onClick = onRunSimplify,
        )

        if (tagState.lastAction != null) {
            Spacer(modifier = Modifier.height(tokens.spaceM))
            TagActionFeedback(
                state = tagState,
                showChangeList = true,
                onApply = onApplyPending,
                reasonLabel = AiTagViewModel::reasonLabel,
            )
        }
    }
}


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
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(tokens.groupCardCorner - 4.dp))
            .background(SaltTheme.colors.background)
            .clickable(enabled = enabled && !running, onClick = onClick)
            .padding(tokens.spaceM),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AiIconBox(icon = icon, accent = accent)
            Spacer(modifier = Modifier.width(tokens.rowIconGap))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SaltTheme.colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(tokens.spaceXs - 1.dp))
                Text(
                    text = when {
                        running && total > 0 -> stringResource(R.string.ai_task_running_badge) +
                            " · " + stringResource(R.string.ai_tag_progress, done, total)
                        running -> stringResource(R.string.ai_task_running_badge)
                        else -> stringResource(R.string.ai_task_pending)
                    },
                    fontSize = 11.5.sp,
                    color = if (running) palette.primary else SaltTheme.colors.subText,
                    maxLines = 1,
                )
            }
            Spacer(modifier = Modifier.width(tokens.spaceS))
            if (running) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = palette.primary,
                    strokeWidth = 2.dp,
                )
            } else {
                Text(
                    text = stringResource(R.string.ai_task_start),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.primary.copy(alpha = if (enabled) 1f else 0.4f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(palette.soft.copy(alpha = if (enabled) 1f else 0.5f))
                        .clickable(enabled = enabled, onClick = onClick)
                        .padding(horizontal = tokens.spaceL, vertical = tokens.spaceS - 1.dp),
                )
            }
        }
        if (running && total > 0) {
            Spacer(modifier = Modifier.height(tokens.sectionGap))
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
 * 对话气泡流：无消息时欢迎语 + 预设问题 chips；
 * 有消息时用户气泡 / AI 全宽卡片，生成中显示思考状态与停止按钮。
 */
@Composable
private fun ChatView(
    uiState: AiSummaryUiState,
    onSendPrompt: (String) -> Unit,
    onSendPreset: (String, SummaryRange) -> Unit,
    onShare: (String, String) -> Unit,
    onOpenNote: (Long) -> Unit,
    onSaveNote: (ChatMessage) -> Unit,
    onRegenerate: () -> Unit,
    onStop: () -> Unit,
) {
    val tokens = LocalDensityTokens.current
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
        contentPadding = PaddingValues(horizontal = tokens.rowPaddingH, vertical = tokens.sectionGap),
        verticalArrangement = Arrangement.spacedBy(tokens.rowPaddingH),
    ) {
        if (uiState.messages.isEmpty() && !uiState.isGenerating) {
            item {
                AiChatEmptyState(onSendPreset = onSendPreset)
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
 * 聊天空状态：欢迎语 + 预设问题（提问梳理的预设在这里：月度回顾/每周小结/
 * 待办梳理/近期关注，每个自带时间范围+全部标签，点击按其范围发送）。
 * 标签整理不在这里出现，唯一入口是首屏快捷提问。
 */
@Composable
private fun AiChatEmptyState(
    onSendPreset: (String, SummaryRange) -> Unit,
) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    val presets = listOf(
        Triple(
            stringResource(R.string.ai_quick_monthly),
            stringResource(R.string.ai_quick_monthly_prompt),
            SummaryRange.MONTH_1,
        ),
        Triple(
            stringResource(R.string.ai_quick_weekly),
            stringResource(R.string.ai_quick_weekly_prompt),
            SummaryRange.DAYS_7,
        ),
        Triple(
            stringResource(R.string.ai_quick_todo),
            stringResource(R.string.ai_chat_prompt_todo),
            SummaryRange.MONTHS_3,
        ),
        Triple(
            stringResource(R.string.ai_chat_prompt_focus),
            stringResource(R.string.ai_chat_prompt_focus),
            SummaryRange.MONTH_1,
        ),
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = tokens.spaceXl),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(tokens.listRowMinHeight)
                .clip(RoundedCornerShape(tokens.groupCardCorner - 2.dp))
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
                modifier = Modifier.size(tokens.pickerDot),
            )
        }
        Spacer(modifier = Modifier.height(tokens.spaceL))
        Text(
            text = stringResource(R.string.ai_chat_welcome_title),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = SaltTheme.colors.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(tokens.spaceS - 2.dp))
        Text(
            text = stringResource(R.string.ai_chat_welcome_sub),
            fontSize = 13.sp,
            lineHeight = 19.sp,
            color = SaltTheme.colors.subText,
        )
        Spacer(modifier = Modifier.height(tokens.spaceXl))
        Text(
            text = stringResource(R.string.ai_chat_preset_title),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = SaltTheme.colors.subText,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(tokens.sectionGap))
        presets.forEach { (label, prompt, range) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(elevation = 1.dp, shape = RoundedCornerShape(99.dp), clip = false)
                    .clip(RoundedCornerShape(99.dp))
                    .background(aiCardColor())
                    .clickable { onSendPreset(prompt, range) }
                    .padding(horizontal = tokens.spaceL, vertical = tokens.spaceM),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.width(tokens.spaceS))
                Text(
                    text = label,
                    fontSize = 14.sp,
                    color = SaltTheme.colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(range.labelRes) + " · " +
                        stringResource(R.string.ai_chat_tag_all),
                    fontSize = 11.sp,
                    color = SaltTheme.colors.subText,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            Spacer(modifier = Modifier.height(tokens.sectionGap))
        }
    }
}

/**
 * 参考范围弹层：时间范围 + 标签范围先在弹层内选（草稿），实时预览篇数；
 * 选出 0 篇时拦截确认并给一键放宽（去掉标签 / 放宽到全部时间），
 * 确认后才真正应用到发送上下文。首屏与对话页共用同一规则。
 */
@OptIn(UnstableSaltApi::class)
@Composable
private fun AiContextScopeDialog(
    uiState: AiSummaryUiState,
    onConfirmScope: (SummaryRange, String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    var draftRange by remember { mutableStateOf(uiState.range) }
    var draftTag by remember { mutableStateOf(uiState.selectedTag) }
    val previewCount = uiState.scopeCounts[draftRange]?.get(draftTag)
        ?: uiState.rangeCounts[draftRange]
        ?: 0
    val hasPinned = uiState.pinnedNoteIds.isNotEmpty() && !uiState.pinnedOnly
    val isEmptyScope = previewCount == 0 && !hasPinned
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(tokens.groupCardCorner + 4.dp))
                .background(aiCardColor())
                .padding(tokens.spaceL + 2.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionHeader(
                    icon = Icons.Outlined.DateRange,
                    title = stringResource(R.string.ai_chat_context_title),
                    subtitle = stringResource(R.string.ai_chat_context_sub),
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
            Spacer(modifier = Modifier.height(tokens.rowPaddingH))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = stringResource(R.string.ai_range_title),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SaltTheme.colors.text,
                )
                Spacer(modifier = Modifier.height(tokens.spaceS))
                SummaryRange.entries.forEach { range ->
                    val selected = range == draftRange
                    val count = uiState.scopeCounts[range]?.get(draftTag)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(tokens.groupCardCorner - 4.dp))
                            .background(if (selected) palette.soft else Color.Transparent)
                            .clickable { draftRange = range }
                            .padding(horizontal = tokens.spaceM, vertical = tokens.rowIconGap),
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
                        count?.let {
                            Text(
                                text = stringResource(R.string.ai_range_note_count, it),
                                maxLines = 1,
                                softWrap = false,
                                fontSize = 11.sp,
                                color = SaltTheme.colors.subText,
                            )
                            Spacer(modifier = Modifier.width(tokens.spaceS))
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
                Spacer(modifier = Modifier.height(tokens.spaceL))
                Text(
                    text = stringResource(R.string.ai_chat_tag_scope),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SaltTheme.colors.text,
                )
                Spacer(modifier = Modifier.height(tokens.spaceS))
                AiTagScopeChips(
                    tags = uiState.availableTags,
                    selectedTag = draftTag,
                    countsInRange = uiState.scopeCounts[draftRange].orEmpty(),
                    onSelectTag = { draftTag = it },
                )
            }
            Spacer(modifier = Modifier.height(tokens.rowPaddingH))
            // 实时预览 + 0 篇拦截：一键放宽，不让 0 篇范围被确认进发送上下文
            if (isEmptyScope) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(tokens.groupCardCorner - 4.dp))
                        .background(Color(0xFFD96A1B).copy(alpha = 0.10f))
                        .padding(tokens.rowPaddingH),
                ) {
                    Text(
                        text = stringResource(R.string.ai_scope_empty_title),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFD96A1B),
                    )
                    Spacer(modifier = Modifier.height(tokens.spaceXs - 1.dp))
                    Text(
                        text = stringResource(R.string.ai_scope_empty_desc),
                        fontSize = 12.sp,
                        color = SaltTheme.colors.subText,
                    )
                    Spacer(modifier = Modifier.height(tokens.sectionGap))
                    Row(horizontalArrangement = Arrangement.spacedBy(tokens.spaceS)) {
                        if (draftTag != null) {
                            AiScopeChip(
                                label = stringResource(R.string.ai_scope_relax_tag),
                                selected = false,
                                onClick = { draftTag = null },
                            )
                        }
                        if (draftRange != SummaryRange.ALL) {
                            AiScopeChip(
                                label = stringResource(R.string.ai_scope_relax_time),
                                selected = false,
                                onClick = { draftRange = SummaryRange.ALL },
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(tokens.spaceM))
            } else {
                Text(
                    text = stringResource(R.string.ai_scope_preview, previewCount) +
                        if (hasPinned) {
                            stringResource(
                                R.string.ai_chat_context_pinned,
                                uiState.pinnedNoteIds.size,
                            )
                        } else {
                            ""
                        },
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.primary,
                )
                Spacer(modifier = Modifier.height(tokens.spaceM))
            }
            TextButton(
                onClick = {
                    onConfirmScope(draftRange, draftTag)
                    onDismiss()
                },
                enabled = !isEmptyScope,
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(R.string.ai_scope_confirm),
                textColor = Color.White,
                backgroundColor = palette.primary,
            )
        }
    }
}

/**
 * 标签范围 chips：全部标签 + 各标签（计数为当前所选时间范围内的真实篇数）；
 * 该范围内 0 篇的标签禁用，避免选出 0 篇范围。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiTagScopeChips(
    tags: List<TagScopeOption>,
    selectedTag: String?,
    countsInRange: Map<String?, Int>,
    onSelectTag: (String?) -> Unit,
) {
    val tokens = LocalDensityTokens.current
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(tokens.spaceS),
        verticalArrangement = Arrangement.spacedBy(tokens.spaceS),
    ) {
        AiScopeChip(
            label = stringResource(R.string.ai_chat_tag_all) +
                (countsInRange[null]?.let { " · $it" } ?: ""),
            selected = selectedTag == null,
            onClick = { onSelectTag(null) },
        )
        tags.take(30).forEach { option ->
            val count = countsInRange[option.tag] ?: 0
            AiScopeChip(
                label = "${option.tag} · $count",
                selected = option.tag == selectedTag,
                enabled = count > 0 || option.tag == selectedTag,
                onClick = { onSelectTag(option.tag) },
            )
        }
    }
}

@Composable
private fun AiScopeChip(
    label: String,
    selected: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    Text(
        text = label,
        fontSize = 12.5.sp,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        color = when {
            selected -> Color.White
            enabled -> SaltTheme.colors.text
            else -> SaltTheme.colors.subText.copy(alpha = 0.45f)
        },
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
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = tokens.spaceM, vertical = tokens.spaceS - 1.dp),
    )
}

@Composable
private fun AutoTagSettingCard() {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    val enabled by SharedPreferencesUtils.aiAutoTag.collectAsState(false)
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 2.dp, shape = RoundedCornerShape(tokens.groupCardCorner), clip = false)
            .clip(RoundedCornerShape(tokens.groupCardCorner))
            .background(aiCardColor())
            .padding(tokens.spaceL),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AiIconBox(icon = Icons.Outlined.AutoAwesome, accent = palette.primary)
            Spacer(modifier = Modifier.width(tokens.rowIconGap))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.ai_auto_tag_title),
                    fontSize = 15.sp,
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
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SaltTheme.colors.background)
            .padding(horizontal = tokens.rowPaddingH, vertical = tokens.spaceS),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(tokens.touchTargetMin)
                    .clip(CircleShape)
                    .clickable(onClick = onAddContext),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(tokens.topCircleButton + 4.dp)
                        .shadow(elevation = 2.dp, shape = CircleShape, clip = false)
                        .clip(CircleShape)
                        .background(aiCardColor())
                        .border(
                            width = 1.dp,
                            color = SaltTheme.colors.subText.copy(alpha = 0.18f),
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = stringResource(R.string.ai_chat_add_context),
                        tint = SaltTheme.colors.text,
                        modifier = Modifier.size(tokens.iconGlyph - 2.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(tokens.spaceS))
            OutlinedTextField(
                value = text,
                onValueChange = onTextChange,
                placeholder = {
                    Text(
                        text = stringResource(R.string.ai_chat_input_hint),
                        fontSize = 13.sp,
                        color = SaltTheme.colors.subText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                modifier = Modifier.weight(1f).focusRequester(focusRequester),
                shape = RoundedCornerShape(tokens.groupCardCorner + 4.dp),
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
            Spacer(modifier = Modifier.width(tokens.spaceS))
            if (isGenerating) {
                Box(
                    modifier = Modifier
                        .size(tokens.touchTargetMin)
                        .clip(CircleShape)
                        .clickable(onClick = onStop),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(tokens.topCircleButton + 4.dp)
                            .clip(CircleShape)
                            .background(palette.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Stop,
                            contentDescription = stringResource(R.string.ai_chat_stop),
                            tint = Color.White,
                            modifier = Modifier.size(tokens.iconGlyph - 2.dp),
                        )
                    }
                }
            } else {
                val canSend = text.isNotBlank()
                Box(
                    modifier = Modifier
                        .size(tokens.touchTargetMin)
                        .clip(CircleShape)
                        .clickable(enabled = canSend) { onSend(text) },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(tokens.topCircleButton + 4.dp)
                            .clip(CircleShape)
                            .background(if (canSend) palette.primary else palette.soft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Send,
                            contentDescription = stringResource(R.string.ai_chat_send),
                            tint = if (canSend) Color.White else palette.primary,
                            modifier = Modifier.size(tokens.iconGlyph),
                        )
                    }
                }
            }
        }
    }
}


/**
 * Key 配置弹框（智谱 / DeepSeek 共用）：智谱带三步引导 + 打开 bigmodel.cn 注册；
 * 保存或「测试连接并启用」成功都会把该通道设为当前所选通道。
 * Key 只存本机（已排除备份），隐私去向在弹框内明示。
 */
@OptIn(UnstableSaltApi::class)
@Composable
private fun ApiKeyDialog(
    viewModel: AiSettingsViewModel,
    channel: AiChannel,
    onDismiss: () -> Unit,
) {
    val tokens = LocalDensityTokens.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val testState by viewModel.testState.collectAsState()
    var draft by remember(channel) { mutableStateOf("") }
    val isTesting = testState is AiConnectionTest.Testing
    val zhipuKey by SharedPreferencesUtils.zhipuApiKey.collectAsState(null)
    val deepSeekKey by SharedPreferencesUtils.deepSeekApiKey.collectAsState(null)
    val configured = when (channel) {
        AiChannel.ZHIPU -> !zhipuKey.isNullOrBlank()
        AiChannel.DEEPSEEK -> !deepSeekKey.isNullOrBlank()
    }
    // 换通道打开时清掉上一通道的测试结果，避免误判「测试成功」自动保存
    LaunchedEffect(channel) { viewModel.clearTestResult() }
    // 测试连接并启用：草稿 Key 测试成功后自动保存并切换到该通道
    LaunchedEffect(testState) {
        if (testState is AiConnectionTest.Success && draft.isNotBlank()) {
            val keyToSave = draft
            draft = ""
            if (channel == AiChannel.ZHIPU) {
                SharedPreferencesUtils.updateZhipuApiKey(keyToSave)
            } else {
                SharedPreferencesUtils.updateDeepSeekApiKey(keyToSave)
            }
            SharedPreferencesUtils.updateAiChannel(channel)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(tokens.groupCardCorner + 4.dp))
                .background(aiCardColor())
                .padding(tokens.spaceL + 2.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionHeader(
                    icon = Icons.Outlined.VpnKey,
                    title = stringResource(
                        if (channel == AiChannel.ZHIPU) R.string.ai_zhipu_key_title
                        else R.string.ai_key_title,
                    ),
                    subtitle = stringResource(
                        if (configured) R.string.ai_key_saved else R.string.ai_key_sub,
                    ),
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

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                if (channel == AiChannel.ZHIPU) {
                    // 智谱免费 Key 三步引导（方案效果图②）
                    Spacer(modifier = Modifier.height(tokens.rowPaddingH))
                    AiGuideStep(1, stringResource(R.string.ai_zhipu_step1))
                    AiGuideStep(2, stringResource(R.string.ai_zhipu_step2))
                    AiGuideStep(3, stringResource(R.string.ai_zhipu_step3))
                    Spacer(modifier = Modifier.height(tokens.spaceS))
                    TextButton(
                        onClick = { context.openUrl("https://bigmodel.cn") },
                        modifier = Modifier.fillMaxWidth(),
                        text = stringResource(R.string.ai_zhipu_open_site),
                        textColor = LocalAppPalette.current.primary,
                        backgroundColor = LocalAppPalette.current.soft,
                    )
                }

                Spacer(modifier = Modifier.height(tokens.rowPaddingH))
                ItemEditPassword(
                    text = draft,
                    onChange = {
                        draft = it
                        viewModel.clearTestResult()
                    },
                    hint = if (configured) {
                        stringResource(R.string.ai_key_replace_hint)
                    } else if (channel == AiChannel.ZHIPU) {
                        stringResource(R.string.ai_zhipu_key_placeholder)
                    } else {
                        stringResource(R.string.ai_key_placeholder)
                    },
                )

                Spacer(modifier = Modifier.height(tokens.spaceM))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(tokens.sectionGap),
                ) {
                    TextButton(
                        onClick = {
                            scope.launch {
                                if (channel == AiChannel.ZHIPU) {
                                    SharedPreferencesUtils.updateZhipuApiKey(draft)
                                } else {
                                    SharedPreferencesUtils.updateDeepSeekApiKey(draft)
                                }
                                SharedPreferencesUtils.updateAiChannel(channel)
                                draft = ""
                            }
                        },
                        enabled = draft.isNotBlank(),
                        modifier = Modifier.weight(1f),
                        text = if (configured) stringResource(R.string.ai_key_update)
                        else stringResource(R.string.ai_key_save),
                    )
                    if (configured) {
                        TextButton(
                            onClick = {
                                scope.launch {
                                    if (channel == AiChannel.ZHIPU) {
                                        SharedPreferencesUtils.updateZhipuApiKey(null)
                                    } else {
                                        SharedPreferencesUtils.updateDeepSeekApiKey(null)
                                    }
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

                Spacer(modifier = Modifier.height(tokens.sectionGap))
                TextButton(
                    onClick = { viewModel.testConnection(draft, channel) },
                    enabled = !isTesting && (draft.isNotBlank() || configured),
                    modifier = Modifier.fillMaxWidth(),
                    text = stringResource(
                        when {
                            isTesting -> R.string.ai_key_testing
                            draft.isNotBlank() -> R.string.ai_key_test_enable
                            else -> R.string.ai_key_test
                        },
                    ),
                    textColor = Color.White,
                    backgroundColor = LocalAppPalette.current.primary,
                )

                when (val result = testState) {
                    is AiConnectionTest.Success -> Text(
                        text = stringResource(R.string.ai_key_test_success),
                        style = SaltTheme.textStyles.sub.copy(fontSize = 12.sp),
                        color = LocalAppPalette.current.primary,
                        modifier = Modifier.padding(top = tokens.sectionGap),
                    )
                    is AiConnectionTest.Failure -> Text(
                        text = stringResource(R.string.ai_key_test_failure, result.message),
                        style = SaltTheme.textStyles.sub.copy(fontSize = 12.sp),
                        color = Color(0xFFD34242),
                        modifier = Modifier.padding(top = tokens.sectionGap),
                    )
                    else -> Unit
                }

                Spacer(modifier = Modifier.height(tokens.sectionGap))
                Text(
                    text = stringResource(
                        if (channel == AiChannel.ZHIPU) R.string.ai_privacy_zhipu
                        else R.string.ai_privacy_deepseek,
                    ),
                    style = SaltTheme.textStyles.sub.copy(fontSize = 11.sp),
                    color = SaltTheme.colors.subText,
                )
            }
        }
    }
}

/** 智谱 Key 引导的一步：序号圆点 + 说明。 */
@Composable
private fun AiGuideStep(index: Int, text: String) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier.padding(vertical = tokens.spaceXs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(palette.primary),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = index.toString(),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
        }
        Spacer(modifier = Modifier.width(tokens.spaceS))
        Text(
            text = text,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            color = SaltTheme.colors.text,
            modifier = Modifier.weight(1f),
        )
    }
}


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
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    val formatter = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(tokens.groupCardCorner + 4.dp))
                .background(aiCardColor())
                .padding(tokens.spaceL + 2.dp),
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
            Spacer(modifier = Modifier.height(tokens.spaceM))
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
                    verticalArrangement = Arrangement.spacedBy(tokens.spaceS),
                ) {
                    items(sessions, key = { it.id }) { session ->
                        val active = session.id == currentSessionId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(tokens.groupCardCorner - 4.dp))
                                .background(if (active) palette.soft else SaltTheme.colors.background)
                                .clickable { onSelect(session.id) }
                                .padding(horizontal = tokens.spaceM, vertical = tokens.sectionGap),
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
                                Spacer(modifier = Modifier.height(tokens.spaceXs - 1.dp))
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
                                    modifier = Modifier.size(tokens.iconGlyph - 4.dp),
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(tokens.spaceM))
            Row(horizontalArrangement = Arrangement.spacedBy(tokens.sectionGap)) {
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


@Composable
private fun SectionHeader(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalDensityTokens.current
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        AiIconBox(icon = icon, accent = LocalAppPalette.current.primary)
        Spacer(modifier = Modifier.width(tokens.sectionGap))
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
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    val shareTitle = stringResource(R.string.ai_summary)
    if (message.isUser) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Column(horizontalAlignment = Alignment.End, modifier = Modifier.fillMaxWidth(0.86f)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(tokens.groupCardCorner, tokens.groupCardCorner, 4.dp, tokens.groupCardCorner))
                        .background(palette.primary)
                        .padding(horizontal = tokens.rowPaddingH, vertical = tokens.sectionGap),
                ) {
                    Text(
                        text = message.content,
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        color = Color.White,
                    )
                }
                message.rangeLabel?.let {
                    Spacer(modifier = Modifier.height(tokens.spaceXs))
                    Text(
                        text = stringResource(R.string.ai_chat_source, it, message.noteCount),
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
        val copiedText = stringResource(R.string.ai_chat_copied)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
            Box(
                modifier = Modifier
                    .size(tokens.bubbleAvatar - 6.dp)
                    .clip(RoundedCornerShape(tokens.iconBoxCorner - 2.dp))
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
                    modifier = Modifier.size(tokens.iconGlyph - 3.dp),
                )
            }
            Spacer(modifier = Modifier.width(tokens.spaceS))
            Column(modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 2.dp,
                            shape = RoundedCornerShape(4.dp, tokens.groupCardCorner, tokens.groupCardCorner, tokens.groupCardCorner),
                            clip = false,
                        )
                        .clip(RoundedCornerShape(4.dp, tokens.groupCardCorner, tokens.groupCardCorner, tokens.groupCardCorner))
                        .background(
                            if (message.isError) Color(0xFFD34242).copy(alpha = 0.10f)
                            else aiCardColor(),
                        )
                        .padding(horizontal = tokens.rowPaddingH, vertical = tokens.spaceM),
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
                            Spacer(modifier = Modifier.height(tokens.spaceM))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(SaltTheme.colors.subText.copy(alpha = 0.14f)),
                            )
                            Spacer(modifier = Modifier.height(tokens.sectionGap))
                            Text(
                                text = stringResource(R.string.ai_chat_references),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SaltTheme.colors.subText,
                                maxLines = 1,
                            )
                            Spacer(modifier = Modifier.height(tokens.spaceS))
                            message.references.take(3).forEach { reference ->
                                AiReferenceNoteCard(
                                    reference = reference,
                                    onClick = { onOpenNote(reference.noteId) },
                                )
                                Spacer(modifier = Modifier.height(tokens.spaceS))
                            }
                        }
                    }
                }
                if (message.rangeLabel != null && message.noteCount > 0) {
                    Spacer(modifier = Modifier.height(tokens.spaceXs))
                    Text(
                        text = stringResource(R.string.ai_chat_source, message.rangeLabel, message.noteCount),
                        fontSize = 10.5.sp,
                        color = SaltTheme.colors.subText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!message.isError && message.content.isNotBlank()) {
                    Spacer(modifier = Modifier.height(tokens.spaceS))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(tokens.spaceS),
                        verticalArrangement = Arrangement.spacedBy(tokens.spaceS),
                    ) {
                        AiChatActionPill(
                            icon = if (isSaved) Icons.Filled.Check else Icons.Outlined.BookmarkAdd,
                            label = stringResource(
                                if (isSaved) R.string.ai_chat_saved_note else R.string.ai_chat_save_note,
                            ),
                            highlighted = isSaved,
                            onClick = { onSaveNote(message) },
                        )
                        AiChatActionPill(
                            icon = Icons.Outlined.ContentCopy,
                            label = stringResource(R.string.copy),
                            onClick = {
                                clipboard.setText(AnnotatedString(message.content))
                                toast(copiedText)
                            },
                        )
                        if (isLastAssistant && !isGenerating) {
                            AiChatActionPill(
                                icon = Icons.Outlined.Refresh,
                                label = stringResource(R.string.ai_chat_regenerate),
                                onClick = onRegenerate,
                            )
                        }
                        AiChatActionPill(
                            icon = Icons.Outlined.Share,
                            label = stringResource(R.string.share),
                            onClick = { onShare(shareTitle, message.content) },
                        )
                    }
                    if (isLastAssistant && !isGenerating) {
                        Spacer(modifier = Modifier.height(tokens.sectionGap))
                        val followUps = listOf(
                            stringResource(R.string.ai_chat_followup_expand),
                            stringResource(R.string.ai_chat_followup_angle),
                            stringResource(R.string.ai_chat_followup_list),
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(tokens.spaceS),
                            verticalArrangement = Arrangement.spacedBy(tokens.spaceS),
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
                                        .padding(horizontal = tokens.spaceM, vertical = tokens.spaceS - 1.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun AiReferenceNoteCard(reference: NoteReference, onClick: () -> Unit) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    val formatter = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(tokens.iconBoxCorner))
            .background(SaltTheme.colors.background)
            .clickable(onClick = onClick)
            .padding(horizontal = tokens.spaceM, vertical = tokens.sectionGap),
    ) {
        Text(
            text = reference.title.ifBlank { stringResource(R.string.ai_chat_untitled_note) },
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = SaltTheme.colors.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(tokens.spaceXs - 1.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = formatter.format(reference.createTime),
                fontSize = 11.sp,
                color = SaltTheme.colors.subText,
                maxLines = 1,
                softWrap = false,
            )
            if (reference.tags.isNotEmpty()) {
                Spacer(modifier = Modifier.width(tokens.spaceS))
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


@Composable
private fun AiChatActionPill(
    icon: ImageVector,
    label: String,
    highlighted: Boolean = false,
    onClick: () -> Unit,
) {
    val tokens = LocalDensityTokens.current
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
            .padding(horizontal = tokens.rowIconGap, vertical = tokens.spaceS - 1.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (highlighted) palette.primary else SaltTheme.colors.subText,
            modifier = Modifier.size(14.dp),
        )
        Spacer(modifier = Modifier.width(tokens.spaceXs + 1.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            color = if (highlighted) palette.primary else SaltTheme.colors.text,
            maxLines = 1,
            softWrap = false,
        )
    }
}


@Composable
private fun ChatThinkingRow(onStop: () -> Unit) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
        Box(
            modifier = Modifier
                .size(tokens.bubbleAvatar - 6.dp)
                .clip(RoundedCornerShape(tokens.iconBoxCorner - 2.dp))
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
                modifier = Modifier.size(tokens.iconGlyph - 3.dp),
            )
        }
        Spacer(modifier = Modifier.width(tokens.spaceS))
        Row(
            modifier = Modifier
                .shadow(
                    elevation = 2.dp,
                    shape = RoundedCornerShape(4.dp, tokens.groupCardCorner, tokens.groupCardCorner, tokens.groupCardCorner),
                    clip = false,
                )
                .clip(RoundedCornerShape(4.dp, tokens.groupCardCorner, tokens.groupCardCorner, tokens.groupCardCorner))
                .background(aiCardColor())
                .padding(horizontal = tokens.rowPaddingH, vertical = tokens.sectionGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                color = palette.primary,
                strokeWidth = 2.dp,
            )
            Spacer(modifier = Modifier.width(tokens.sectionGap))
            Text(
                text = stringResource(R.string.ai_chat_thinking),
                fontSize = 12.5.sp,
                color = SaltTheme.colors.subText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.width(tokens.spaceM))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(palette.soft)
                    .clickable(onClick = onStop)
                    .padding(horizontal = tokens.rowIconGap, vertical = tokens.spaceS - 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Filled.Stop,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(12.dp),
                )
                Spacer(modifier = Modifier.width(tokens.spaceXs))
                Text(
                    text = stringResource(R.string.ai_chat_stop),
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


@OptIn(UnstableSaltApi::class)
@Composable
private fun AiAddContextDialog(
    uiState: AiSummaryUiState,
    onSelectTag: (String?) -> Unit,
    onTogglePinned: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    val formatter = remember { SimpleDateFormat("MM-dd", Locale.getDefault()) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(tokens.groupCardCorner + 4.dp))
                .background(aiCardColor())
                .padding(tokens.spaceL + 2.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionHeader(
                    icon = Icons.Outlined.Add,
                    title = stringResource(R.string.ai_chat_add_context_title),
                    subtitle = stringResource(R.string.ai_chat_add_context_sub),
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
            Spacer(modifier = Modifier.height(tokens.rowPaddingH))
            Text(
                text = stringResource(R.string.ai_chat_tag_scope),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = SaltTheme.colors.text,
            )
            Spacer(modifier = Modifier.height(tokens.spaceS))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 132.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                AiTagScopeChips(
                    tags = uiState.availableTags,
                    selectedTag = uiState.selectedTag,
                    countsInRange = uiState.scopeCounts[uiState.range].orEmpty(),
                    onSelectTag = onSelectTag,
                )
            }
            Spacer(modifier = Modifier.height(tokens.spaceL))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.ai_chat_recent_notes),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SaltTheme.colors.text,
                    modifier = Modifier.weight(1f),
                )
                if (uiState.pinnedNoteIds.isNotEmpty()) {
                    Text(
                        text = stringResource(
                            R.string.ai_chat_pinned_selected,
                            uiState.pinnedNoteIds.size,
                        ),
                        fontSize = 11.5.sp,
                        color = palette.primary,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            Spacer(modifier = Modifier.height(tokens.spaceS))
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp),
                verticalArrangement = Arrangement.spacedBy(tokens.spaceS),
            ) {
                items(uiState.recentNotes, key = { it.noteId }) { note ->
                    val pinned = note.noteId in uiState.pinnedNoteIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(tokens.groupCardCorner - 6.dp))
                            .background(if (pinned) palette.soft else SaltTheme.colors.background)
                            .clickable { onTogglePinned(note.noteId) }
                            .padding(horizontal = tokens.spaceM, vertical = tokens.sectionGap),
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
                        Spacer(modifier = Modifier.width(tokens.sectionGap))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = note.title.ifBlank {
                                    stringResource(R.string.ai_chat_untitled_note)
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
                        Spacer(modifier = Modifier.width(tokens.spaceS))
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
            Spacer(modifier = Modifier.height(tokens.rowPaddingH))
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(R.string.ai_chat_done),
                textColor = Color.White,
                backgroundColor = palette.primary,
            )
        }
    }
}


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
    val tokens = LocalDensityTokens.current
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
                .padding(horizontal = tokens.spaceL, vertical = tokens.rowPaddingH),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.ai_chat_history),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = SaltTheme.colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onNewChat, modifier = Modifier.size(maxOf(tokens.topCircleButton - 2.dp, tokens.touchTargetMin))) {
                    Icon(
                        imageVector = Icons.Outlined.EditNote,
                        contentDescription = stringResource(R.string.ai_chat_new),
                        tint = palette.primary,
                        modifier = Modifier.size(tokens.iconGlyph + 2.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(tokens.spaceXs))
            Text(
                text = stringResource(R.string.ai_chat_history_sub),
                fontSize = 12.sp,
                color = SaltTheme.colors.subText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(tokens.rowPaddingH))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.ai_chat_search_history),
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
                        modifier = Modifier.size(tokens.iconGlyph - 2.dp),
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
            Spacer(modifier = Modifier.height(tokens.spaceM))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(99.dp))
                    .background(palette.primary)
                    .clickable(onClick = onNewChat)
                    .padding(vertical = tokens.spaceM),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(tokens.iconGlyph - 3.dp),
                )
                Spacer(modifier = Modifier.width(tokens.spaceS - 2.dp))
                Text(
                    text = stringResource(R.string.ai_chat_new),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            Spacer(modifier = Modifier.height(tokens.rowPaddingH))
            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(
                            if (sessions.isEmpty()) R.string.ai_chat_history_empty
                            else R.string.ai_chat_history_no_result,
                        ),
                        fontSize = 13.sp,
                        color = SaltTheme.colors.subText,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(tokens.spaceS),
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
                Spacer(modifier = Modifier.height(tokens.sectionGap))
                Text(
                    text = stringResource(R.string.ai_chat_clear_all_history),
                    fontSize = 13.sp,
                    color = SaltTheme.colors.subText,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .clickable(onClick = onClearAll)
                        .padding(horizontal = tokens.spaceM, vertical = tokens.spaceS),
                )
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AiHistorySessionRow(
    session: ChatSession,
    active: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
) {
    val tokens = LocalDensityTokens.current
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
                    .clip(RoundedCornerShape(tokens.groupCardCorner - 4.dp))
                    .background(Color(0xFFD34242).copy(alpha = 0.14f))
                    .padding(end = tokens.spaceL),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = stringResource(R.string.ai_chat_delete_session),
                    tint = Color(0xFFD34242),
                    modifier = Modifier.size(19.dp),
                )
            }
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(tokens.groupCardCorner - 4.dp))
                .background(if (active) palette.soft else aiCardColor())
                .clickable(onClick = onSelect)
                .padding(horizontal = tokens.spaceM, vertical = tokens.rowIconGap),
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
                Spacer(modifier = Modifier.height(tokens.spaceXs - 1.dp))
                Text(
                    text = "${formatter.format(session.updatedAt)}  ·  " +
                        stringResource(R.string.ai_chat_session_messages, session.messages.size),
                    fontSize = 11.sp,
                    color = SaltTheme.colors.subText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = stringResource(R.string.ai_chat_delete_session),
                    tint = SaltTheme.colors.subText,
                    modifier = Modifier.size(tokens.iconGlyph - 4.dp),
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
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    if (state.isRunning) {
        Spacer(modifier = Modifier.height(tokens.spaceM))
        if (state.total > 0) {
            LinearProgressIndicator(
                progress = { state.done.toFloat() / state.total.coerceAtLeast(1) },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(99.dp)),
                color = palette.primary,
                trackColor = palette.track,
            )
            Spacer(modifier = Modifier.height(tokens.spaceS - 2.dp))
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
                modifier = Modifier.padding(top = tokens.sectionGap),
            )
        }
    }

    state.summary?.let { summary ->
        Spacer(modifier = Modifier.height(tokens.sectionGap))
        Text(
            text = summary,
            style = SaltTheme.textStyles.sub,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            color = palette.primary,
        )
    }
    state.message?.let { msg ->
        Spacer(modifier = Modifier.height(tokens.spaceS - 2.dp))
        Text(
            text = msg,
            style = SaltTheme.textStyles.sub,
            fontSize = 12.sp,
            color = SaltTheme.colors.subText,
        )
    }
    state.error?.let { err ->
        Spacer(modifier = Modifier.height(tokens.sectionGap))
        Text(
            text = err,
            style = SaltTheme.textStyles.sub,
            fontSize = 12.sp,
            color = Color(0xFFD34242),
        )
    }

    if (showChangeList && state.changes.isNotEmpty()) {
        Spacer(modifier = Modifier.height(tokens.spaceM))
        Text(
            text = stringResource(R.string.ai_tag_result_title, state.changes.size),
            style = SaltTheme.textStyles.sub,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = SaltTheme.colors.text,
        )
        Spacer(modifier = Modifier.height(tokens.spaceS - 2.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 320.dp)
                .verticalScroll(rememberScrollState())
                .clip(RoundedCornerShape(tokens.groupCardCorner - 4.dp))
                .background(SaltTheme.colors.background)
                .padding(horizontal = tokens.spaceM, vertical = tokens.sectionGap),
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
                    Spacer(modifier = Modifier.height(tokens.spaceS - 1.dp))
                }
            }
        }
    }

    if (showChangeList && state.pendingCount > 0) {
        Spacer(modifier = Modifier.height(tokens.sectionGap))
        Text(
            text = stringResource(applyHintRes),
            fontSize = 11.5.sp,
            color = SaltTheme.colors.subText,
        )
        Spacer(modifier = Modifier.height(tokens.spaceS))
        if (state.applied) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(tokens.groupCardCorner - 4.dp))
                    .background(palette.soft)
                    .padding(vertical = tokens.rowIconGap),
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
                    stringResource(R.string.ai_tag_applying)
                } else {
                    stringResource(R.string.ai_tag_apply, state.pendingCount)
                },
                textColor = Color.White,
                backgroundColor = palette.primary,
            )
        }
    }
}

