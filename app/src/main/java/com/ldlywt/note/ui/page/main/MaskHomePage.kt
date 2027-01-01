package com.ldlywt.note.ui.page.main

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.ai.AiChannel
import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.component.AudioPlayerCard
import com.ldlywt.note.component.EmptyComponent
import com.ldlywt.note.component.ImageCard
import com.ldlywt.note.ui.page.LocalMemosState
import com.ldlywt.note.backup.SyncState
import com.ldlywt.note.ui.page.SortTime
import com.ldlywt.note.ui.page.data.DataManagerPage
import com.ldlywt.note.ui.page.data.SyncViewModel
import com.ldlywt.note.ui.page.home.AllNotePage
import com.ldlywt.note.ui.page.home.MoreMenuItem
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.page.settings.AiSummaryPage
import com.ldlywt.note.ui.page.settings.TriageSuggestionRow
import com.ldlywt.note.ui.motion.Motion
import com.ldlywt.note.ui.motion.tabEnterTransition
import com.ldlywt.note.ui.motion.tabExitTransition
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.ui.theme.LocalThemeTokens
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.ldlywt.note.utils.SettingsPreferences
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.UnstableSaltApi
import com.moriafly.salt.ui.popup.PopupMenu
import dev.jeziellago.compose.markdowntext.MarkdownText
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date
import java.util.Locale

/**
 * 首页整体重构（底部导航设计稿）：聊天 / 列表 / AI / 数据同步四个图标在底栏
 * （设置关掉聊天页后底栏只剩列表/AI/同步，首页默认列表），
 * 无文字、灰胶囊滑动选中；顶栏只留左汉堡 + 居中标题，搜索与 ⋮ 只在列表页
 * 右上角（列表内容区不加搜索胶囊）。输入坞在底栏上方，聊天/列表共用，
 * AI / 数据同步不显示；数据同步为内嵌数据管理页（备份/导入导出/WebDAV/S3 对所有人开放）。
 * 薪火门控：只有 AI 与「手机电脑同步」在薪火计划内，数据同步 tab 本身不门控。
 */
@OptIn(UnstableSaltApi::class)
@Composable
fun MaskHomePage(
    navController: NavHostController,
    onOpenDrawer: () -> Unit,
    // 三 tab 状态由 MainPager 持有，抽屉 AI 页点「聊天/列表」能落到对应 tab
    selectedTab: Int,
    onSelectedTabChange: (Int) -> Unit,
    externalShowInputDialog: Boolean = false,
    onExternalShowInputDialogChange: (Boolean) -> Unit = {},
    externalShareDraft: String? = null,
    onExternalShareDraftConsumed: () -> Unit = {},
) {
    // 双流程（一切为了快速记录）：本会话刚发送的卡，本地模式气泡下方出分诊建议卡；
    // AI 模式不出卡，标签由 TagNoteRepo 静默打进卡片正文
    val triageNoteIds = remember { mutableStateListOf<Long>() }
    // 模式判定：用户可在首页胶囊弹层手动切换并持久化；未选过时按旧行为
    // 自动判定（薪火开启 + 所选通道已填 Key = AI 不打断模式，否则本地模式）。
    // 手动切到本地就走本地；选了 AI 但资格不足（没开薪火/没配 Key）仍是本地，
    // 不假装已开。null 表示 DataStore 尚未读到，先不显示胶囊/分诊卡，避免闪错模式
    val proActivated by remember {
        SharedPreferencesUtils.proActivated.map<Boolean, Boolean?> { it }
    }.collectAsState(initial = null)
    val aiKeyReady by remember {
        SharedPreferencesUtils.aiChannelReady.map<Boolean, Boolean?> { it }
    }.collectAsState(initial = null)
    // 手动选择本身可为 null（未选过），编码成 Int 区分「还没读到」(null)
    val chatAiModeSelected by remember {
        SharedPreferencesUtils.chatAiModeSelected
            .map<Boolean?, Int?> { if (it == null) -1 else if (it) 1 else 0 }
    }.collectAsState(initial = null)
    val aiChannel by SharedPreferencesUtils.aiChannel.collectAsState(AiChannel.ZHIPU)
    val aiEligible = proActivated == true && aiKeyReady == true
    val aiMode: Boolean? =
        if (proActivated == null || aiKeyReady == null || chatAiModeSelected == null) null
        else aiEligible && chatAiModeSelected != 0
    var showModeInfo by rememberSaveable { mutableStateOf(false) }
    // 模式弹层「切换/配置 AI」：切到 AI tab 并直接打开 AI 设置页
    var openAiSettingsRequest by rememberSaveable { mutableStateOf(0) }
    val scope = rememberCoroutineScope()
    val syncViewModel: SyncViewModel = hiltViewModel()
    val syncState by syncViewModel.syncState.collectAsState()
    // 聊天页显隐（设置开关，默认开）；关掉后首页默认 tab 是列表
    val showChatTab by SettingsPreferences.showChatTab.collectAsState(true)
    val homeTab = if (showChatTab) 0 else 1

    // 列表视图状态提升到首页层：⋮ 菜单在任意 tab 都能切视图/排序/时间区间/批量删除
    var galleryMode by rememberSaveable { mutableStateOf(false) }
    var dateRangeRequest by rememberSaveable { mutableStateOf(0) }
    var batchDeleteRequest by rememberSaveable { mutableStateOf(0) }
    var selectionActive by rememberSaveable { mutableStateOf(false) }
    // 引用回复：列表点评论后挂到输入坞上方附件，发送时挂到原笔记下
    var parentNote by remember { mutableStateOf<NoteShowBean?>(null) }
    // 聚焦信号不做 saveable：冷启动恢复出旧信号会误弹键盘；处理完由输入坞回调清零
    var dockFocusSignal by remember { mutableStateOf(0) }
    // 滚动让位：聊天/列表离开顶部（聊天离开最新端）时收起标签行与输入坞、
    // 顶栏收紧 padding，内容区变大；滚回自动恢复。普通 remember 即可，
    // 切 tab 重置为展开。控件尺寸本身不变，只收起整行。
    var chromeCollapsed by remember { mutableStateOf(false) }
    // 输入坞草稿与待发送附件提升到首页层持有：批量选择时输入坞收起（离开组合）、
    // 从 AI tab 跳对话页再回来，草稿与附件都保留；saveable 保证导航返回/进程恢复不丢
    val dockTextState = rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(""))
    }
    val dockPendingAttachments = rememberSaveable(
        saver = listSaver<SnapshotStateList<Attachment>, Attachment>(
            save = { it.toList() },
            restore = { saved ->
                mutableStateListOf<Attachment>().apply { addAll(saved) }
            },
        )
    ) { mutableStateListOf<Attachment>() }

    // 首次引导示例笔记：用户第一次新增（点＋/发送/速记）时弹框问是否清掉默认示例，
    // 只问一次；答完（清或留）标记落盘，之后新增直接放行，不打扰快速记录。
    val memosViewModel = com.ldlywt.note.ui.page.LocalMemosViewModel.current
    val samplePending by SettingsPreferences.sampleNotesPending.collectAsState(false)
    var showSampleDialog by rememberSaveable { mutableStateOf(false) }
    var pendingAddAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    fun gateSamplePrompt(action: () -> Unit) {
        if (samplePending) {
            pendingAddAction = action
            showSampleDialog = true
        } else {
            action()
        }
    }
    fun answerSamplePrompt(clear: Boolean) {
        showSampleDialog = false
        scope.launch {
            if (clear) {
                memosViewModel.clearSampleNotes(SettingsPreferences.sampleNoteIds.first())
            } else {
                // 保留示例 = 转为普通笔记，清除同步排除标记
                runCatching {
                    com.ldlywt.note.backup.SyncIdentityStore(
                        com.ldlywt.note.App.instance
                    ).setSampleNoteIds(emptyList())
                }
            }
            SettingsPreferences.finishSamplePrompt()
        }
        pendingAddAction?.invoke()
        pendingAddAction = null
    }

    // 只有首页 AI 是薪火计划权益：未开启时点底栏 AI 图标不进对应页，
    // 改跳薪火计划页。数据同步 tab 对所有人开放（基础备份/导入导出/WebDAV/S3），
    // 仅页内的「手机电脑同步」入口门控。DataStore 异步读取，用 first() 取真实值，
    // 避免 collectAsState 初始 false 误判已开启用户。
    fun selectTab(tab: Int, onAiAllowed: () -> Unit = {}) {
        // 聊天页已隐藏时，任何落到聊天 tab 的入口都改落列表
        val target = if (tab == 0 && !showChatTab) 1 else tab
        if (target != 2) {
            onSelectedTabChange(target)
            return
        }
        val tab = target
        scope.launch {
            if (SharedPreferencesUtils.proActivated.first()) {
                onAiAllowed()
                onSelectedTabChange(tab)
            } else {
                navController.navigate(Screen.DonatePage) { launchSingleTop = true }
            }
        }
    }

    // ⋮ 菜单的「手机电脑同步」入口：双端同步是薪火权益，未开启跳薪火计划页，
    // 与侧边栏入口、数据同步页内入口门控一致（数据同步 tab 本身不门控）
    fun openSync() {
        scope.launch {
            if (SharedPreferencesUtils.proActivated.first()) {
                navController.navigate(Screen.SyncSettings) { launchSingleTop = true }
            } else {
                navController.navigate(Screen.DonatePage) { launchSingleTop = true }
            }
        }
    }

    // 状态恢复后若停在 AI 但薪火未开启（例如开启后又被重置），同样跳薪火计划页并回首页 tab
    LaunchedEffect(selectedTab) {
        // 切到聊天/列表先展开顶/底，落点页若停在滚动中部会由其滚动上报再收起；
        // 切到 AI/同步不重置：输入坞收起状态下切过去，外层只淡出，
        // 若在此展开，内层会先长高再淡出、顶一下内容区
        if (selectedTab == 0 || selectedTab == 1) chromeCollapsed = false
        if (selectedTab == 2 && !SharedPreferencesUtils.proActivated.first()) {
            onSelectedTabChange(homeTab)
            navController.navigate(Screen.DonatePage) { launchSingleTop = true }
        }
    }

    // 聊天页被关掉（或恢复状态停在聊天）时落到列表，不停在已隐藏的页上
    LaunchedEffect(showChatTab, selectedTab) {
        if (!showChatTab && selectedTab == 0) {
            onSelectedTabChange(1)
        }
    }

    // 系统分享文本进来：切到首页 tab（聊天隐藏时为列表，输入坞共用），文本填入并聚焦
    LaunchedEffect(externalShareDraft) {
        if (!externalShareDraft.isNullOrBlank()) {
            onSelectedTabChange(homeTab)
            dockFocusSignal++
        }
    }
    LaunchedEffect(externalShowInputDialog) {
        if (externalShowInputDialog) {
            dockFocusSignal++
            onExternalShowInputDialogChange(false)
        }
    }
    // 非首页 tab 按返回先回首页 tab（聊天隐藏时回列表；列表多选态的 BackHandler 注册更晚，优先退出多选）
    BackHandler(enabled = selectedTab != homeTab) { onSelectedTabChange(homeTab) }

    // 滚动让位的守卫：键盘弹起、输入坞有草稿/附件/引用回复时不收起；
    // AI/同步 tab 本来就无输入坞，批量选择时也不收（选择工具栏逻辑不变）
    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val dockHasContent = dockTextState.value.text.isNotBlank() ||
        dockPendingAttachments.isNotEmpty() || parentNote != null
    // 滚动收起本身（键盘/草稿/附件/引用守卫期间视觉上不收，但原始状态照常
    // 随滚动更新，守卫解除时人在顶部不会误收）；tab/批量选择是另一层显隐，
    // 只交给输入坞外层淡入淡出，不混进内层高度伸缩
    val scrollCollapsed = chromeCollapsed && !imeVisible && !dockHasContent
    val dockOuterVisible = selectedTab != 2 && selectedTab != 3 &&
        (!selectionActive || selectedTab != 1)
    val chromeEffectivelyCollapsed = scrollCollapsed && dockOuterVisible

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SaltTheme.colors.background)
            .imePadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 统一顶栏：左汉堡 + 居中标题；搜索 / ⋮ 只在列表页右上角
            WorkBuddyTopBar(
                title = stringResource(
                    when (selectedTab) {
                        1 -> R.string.home_tab_list
                        2 -> R.string.home_tab_ai
                        3 -> R.string.home_tab_sync
                        else -> R.string.home_tab_chat
                    }
                ),
                onOpenDrawer = onOpenDrawer,
                showActions = selectedTab == 1,
                compact = chromeEffectivelyCollapsed,
                // 聊天页右上角常驻模式胶囊：本地模式 / AI·通道名，点开告知弹层
                trailing = if (selectedTab == 0 && aiMode != null) {
                    {
                        ChatModeCapsule(
                            aiMode = aiMode,
                            channel = aiChannel,
                            onClick = { showModeInfo = true },
                        )
                    }
                } else {
                    null
                },
                onSearch = { navController.navigate(Screen.Search) { launchSingleTop = true } },
                moreMenu = { expanded, onDismissRequest ->
                    HomeGroupedMenu(
                        expanded = expanded,
                        onDismissRequest = onDismissRequest,
                        galleryMode = galleryMode,
                        syncState = syncState,
                        onSelectView = { gallery ->
                            galleryMode = gallery
                            onSelectedTabChange(1)
                        },
                        onSortPicked = { onSelectedTabChange(1) },
                        onDateRange = {
                            onSelectedTabChange(1)
                            dateRangeRequest++
                        },
                        onSync = { openSync() },
                        onDataManager = {
                            navController.navigate(Screen.DataManager) { launchSingleTop = true }
                        },
                        onBatchDelete = {
                            galleryMode = false
                            onSelectedTabChange(1)
                            batchDeleteRequest++
                        },
                    )
                }
            )

            // 中间内容：无位移交叉淡入 320ms（横移会让切入页内容位置跳，见 Motion.tabEnterTransition）
            Box(modifier = Modifier.weight(1f)) {
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        tabEnterTransition(targetState > initialState) togetherWith
                            tabExitTransition(targetState > initialState)
                    },
                    label = "homeTabContent",
                ) { tab ->
                    when (tab) {
                        1 -> AllNotePage(
                            navController = navController,
                            isGalleryMode = galleryMode,
                            dateRangeRequest = dateRangeRequest,
                            onDateRangeConsumed = { dateRangeRequest = 0 },
                            batchDeleteRequest = batchDeleteRequest,
                            onBatchDeleteConsumed = { batchDeleteRequest = 0 },
                            onSelectionModeChange = { selectionActive = it },
                            onCommentClick = { bean ->
                                parentNote = bean
                                dockFocusSignal++
                            },
                            // 迟滞判断用原始状态、标签行视觉用 effective，拆开传：
                            // 守卫期间滚回顶部能把原始状态清零，不会解除守卫后误收
                            chromeCollapsed = chromeCollapsed,
                            chromeEffectivelyCollapsed = chromeEffectivelyCollapsed,
                            onChromeCollapsedChange = { chromeCollapsed = it },
                        )
                        3 -> DataManagerPage(
                            navController = navController,
                            embedded = true,
                        )
                        2 -> AiSummaryPage(
                            navController = navController,
                            onOpenDrawer = onOpenDrawer,
                            onSelectTab = { selectTab(it) },
                            isEmbedded = true,
                            showTopBar = false,
                            openSettingsRequest = openAiSettingsRequest,
                            onOpenSettingsRequestConsumed = { openAiSettingsRequest = 0 },
                            // 首页层已读到薪火状态，切入 AI 首帧直接渲染不闪空白
                            knownProActivated = proActivated,
                        )
                        else -> ChatHomeTab(
                            navController = navController,
                            aiMode = aiMode,
                            triageNoteIds = triageNoteIds,
                            // 同列表：迟滞判断用原始状态，守卫期间滚回最新端能清零
                            chromeCollapsed = chromeCollapsed,
                            onChromeCollapsedChange = { chromeCollapsed = it },
                        )
                    }
                }
            }

            // 统一输入坞：底栏上方一条，聊天/列表共用，AI / 数据同步不显示；
            // 批量选择时收起让位选择工具栏。草稿与附件状态在首页层保留，切回聊天/列表不丢。
            // 滚动让位（lex 定版，聊天与列表一致）：滑动离开顶部/最新端时输入坞隐藏，
            // 右下角浮出「+」速记，点它或滚回恢复；有草稿/附件/引用、键盘弹起时不收。
            // 两层 AnimatedVisibility 分工：
            // 外层管切 tab/批量选择，高度伸缩 + 淡入淡出（与 tab 淡入同为 Motion.Tab）——
            // 旧版外层只淡入淡出：淡出期间高度整段占位、动画结束一帧整段消失，
            // 内容区视口与底栏瞬间跳一截（lex 录屏切 AI 页跳动的主因之一）；
            // 淡入时反之高度一帧整段出现。高度逐帧伸缩后无跳变，
            // tab 内容已改无位移淡入，也不会被顶着走斜线（#89）。
            // 内层只看滚动收起本身（scrollCollapsed，不含 tab/选择），收起状态下
            // 切 tab/进批量选择时内层保持收起、由外层直接伸缩淡出，不先长高再淡出；
            // 内层管滚动收起，同样带高度伸缩——只有淡入淡出时高度一帧整段消失，
            // 聊天 reverseLayout 底部锚定被瞬间重锚，滑到最上面一条整页闪一下；
            // 列表正向布局顶部锚定、视口变高只在底部多露内容，所以列表一直不闪。
            AnimatedVisibility(
                visible = dockOuterVisible,
                enter = expandVertically(
                    tween(Motion.Tab, easing = Motion.EaseOut),
                    expandFrom = Alignment.Bottom,
                ) + fadeIn(tween(Motion.Tab, easing = Motion.EaseOut)),
                exit = shrinkVertically(
                    tween(Motion.Tab, easing = Motion.EaseOut),
                    shrinkTowards = Alignment.Bottom,
                ) + fadeOut(tween(Motion.Tab, easing = Motion.EaseOut)),
            ) {
                AnimatedVisibility(
                    visible = !scrollCollapsed,
                    enter = expandVertically(
                        tween(Motion.Panel, easing = Motion.EaseOut),
                        expandFrom = Alignment.Bottom,
                    ) + fadeIn(tween(Motion.Panel, easing = Motion.EaseOut)),
                    exit = shrinkVertically(
                        tween(Motion.Panel, easing = Motion.EaseOut),
                        shrinkTowards = Alignment.Bottom,
                    ) + fadeOut(tween(Motion.Panel, easing = Motion.EaseOut)),
                ) {
                    HomeInputDock(
                        selectedTab = selectedTab,
                        textState = dockTextState,
                        pendingAttachments = dockPendingAttachments,
                        shareDraft = externalShareDraft,
                        onShareDraftConsumed = onExternalShareDraftConsumed,
                        focusRequestSignal = dockFocusSignal,
                        onFocusRequestConsumed = { dockFocusSignal = 0 },
                        parentNote = parentNote,
                        onClearParentNote = { parentNote = null },
                        onNoteSent = { noteId ->
                            if (noteId !in triageNoteIds) triageNoteIds.add(noteId)
                        },
                        onBeforeAdd = { action -> gateSamplePrompt(action) },
                        onSendToAi = { question, onConsumed ->
                            scope.launch {
                                if (SharedPreferencesUtils.aiChannelReadyNow()) {
                                    onConsumed()
                                    navController.navigate(Screen.AiChat(initialPrompt = question)) {
                                        launchSingleTop = true
                                    }
                                } else {
                                    // 未配 Key 先跳配置页，草稿保留在坞里
                                    navController.navigate(Screen.AiSettings) { launchSingleTop = true }
                                }
                            }
                        },
                    )
                }
            }

            // 底部导航：四图标无文字；键盘弹起时收起，给输入坞让位
            AnimatedVisibility(
                visible = !imeVisible,
                enter = expandVertically(),
                exit = shrinkVertically(),
            ) {
                HomeBottomNav(
                    selectedTab = selectedTab,
                    onSelectTab = { selectTab(it) },
                    showChatTab = showChatTab,
                    syncing = syncState is SyncState.Syncing,
                    showSyncDot = syncState is SyncState.Failed || syncState is SyncState.Conflict ||
                    (syncState is SyncState.Idle && syncState.pendingChanges > 0),
                )
            }
        }

        // 滚动让位时的速记入口：输入坞收起后右下角浮出主题色圆形「+」（聊天/列表一致），
        // 点它展开输入坞并聚焦弹键盘；滚回顶部/最新端输入坞自动恢复时它随之隐藏。
        val palette = LocalAppPalette.current
        AnimatedVisibility(
            visible = chromeEffectivelyCollapsed,
            enter = scaleIn(tween(Motion.Panel, easing = Motion.EaseOut)) +
                fadeIn(tween(Motion.Panel, easing = Motion.EaseOut)),
            exit = scaleOut(tween(Motion.Panel, easing = Motion.EaseOut)) +
                fadeOut(tween(Motion.Panel, easing = Motion.EaseOut)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 16.dp, bottom = 76.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .shadow(
                        elevation = 10.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = 0.12f),
                        spotColor = Color.Black.copy(alpha = 0.08f),
                    )
                    .clip(CircleShape)
                    .background(palette.primary)
                    .clickable {
                        gateSamplePrompt {
                            chromeCollapsed = false
                            dockFocusSignal++
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.quick_memo_title),
                    tint = Color.White,
                    modifier = Modifier.size(26.dp),
                )
            }
        }

        // 是否清掉默认示例数据（只问一次，清掉进回收站可恢复）
        com.ldlywt.note.component.ConfirmDialog(
            visible = showSampleDialog,
            title = stringResource(R.string.sample_dialog_title),
            content = stringResource(R.string.sample_dialog_content),
            confirmText = stringResource(R.string.sample_dialog_clear),
            dismissText = stringResource(R.string.sample_dialog_keep),
            onDismissRequest = { answerSamplePrompt(clear = false) },
            onConfirmRequest = { answerSamplePrompt(clear = true) },
        )

        if (showModeInfo && aiMode != null) {
            ChatModeInfoDialog(
                aiMode = aiMode,
                proActivated = proActivated == true,
                aiKeyReady = aiKeyReady == true,
                onSelectMode = { wantAi ->
                    scope.launch { SharedPreferencesUtils.updateChatAiMode(wantAi) }
                },
                onDismiss = { showModeInfo = false },
                onOpenKindling = {
                    showModeInfo = false
                    navController.navigate(Screen.DonatePage) { launchSingleTop = true }
                },
                onConfigAi = {
                    showModeInfo = false
                    if (proActivated == true) {
                        selectTab(2) { openAiSettingsRequest++ }
                    } else {
                        navController.navigate(Screen.AiSettings) { launchSingleTop = true }
                    }
                },
            )
        }
    }
}

/**
 * ⋮ 分组菜单（设计稿）：视图分段（列表/瀑布）/ 整理（排序、时间区间）/
 * 数据（双端同步带状态副标题、数据管理、批量删除）。
 * 任意 tab 打开都是同一份菜单；选视图/排序/时间/批量删除自动落到列表 tab。
 */
@OptIn(UnstableSaltApi::class)
@Composable
private fun HomeGroupedMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    galleryMode: Boolean,
    syncState: SyncState,
    onSelectView: (Boolean) -> Unit,
    onSortPicked: () -> Unit,
    onDateRange: () -> Unit,
    onSync: () -> Unit,
    onDataManager: () -> Unit,
    onBatchDelete: () -> Unit,
) {
    var showSort by remember { mutableStateOf(false) }
    val palette = LocalAppPalette.current
    PopupMenu(
        expanded = expanded,
        onDismissRequest = { onDismissRequest(); showSort = false },
        modifier = Modifier.width(224.dp),
        offset = DpOffset((-8).dp, 8.dp)
    ) {
        if (showSort) {
            MoreMenuItem(
                text = stringResource(R.string.home_sort),
                icon = Icons.Rounded.ArrowBack,
                onClick = { showSort = false }
            )
            HomeSortListContent(onPick = {
                onDismissRequest()
                showSort = false
                onSortPicked()
            })
        } else {
            // 视图组：菜单内分段控件，选完即生效
            MenuGroupTitle(stringResource(R.string.home_view_style))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.soft)
                    .padding(4.dp),
            ) {
                MenuViewSegment(
                    text = stringResource(R.string.home_tab_list),
                    selected = !galleryMode,
                    modifier = Modifier.weight(1f),
                ) {
                    onDismissRequest()
                    onSelectView(false)
                }
                MenuViewSegment(
                    text = stringResource(R.string.home_menu_view_waterfall),
                    selected = galleryMode,
                    modifier = Modifier.weight(1f),
                ) {
                    onDismissRequest()
                    onSelectView(true)
                }
            }
            Spacer(Modifier.height(4.dp))

            MenuGroupTitle(stringResource(R.string.home_menu_group_organize))
            MoreMenuItem(
                text = stringResource(R.string.home_sort),
                icon = Icons.Rounded.Sort,
                onClick = { showSort = true }
            )
            MoreMenuItem(
                text = stringResource(R.string.date_range),
                icon = Icons.Outlined.CalendarMonth,
                onClick = { onDismissRequest(); onDateRange() }
            )

            MenuGroupTitle(stringResource(R.string.home_tab_data))
            MoreMenuItem(
                text = stringResource(R.string.sync_title),
                icon = Icons.Outlined.Sync,
                subtitle = syncStatusSubtitle(syncState),
                onClick = { onDismissRequest(); onSync() }
            )
            MoreMenuItem(
                text = stringResource(R.string.local_data_manager),
                icon = Icons.Outlined.Storage,
                subtitle = stringResource(R.string.settings_data_manager_sub),
                onClick = { onDismissRequest(); onDataManager() }
            )
            MoreMenuItem(
                text = stringResource(R.string.batch_delete),
                icon = Icons.Outlined.Delete,
                danger = true,
                onClick = { onDismissRequest(); onBatchDelete() }
            )
        }
    }
}

@Composable
private fun MenuGroupTitle(text: String) {
    Text(
        text = text,
        fontSize = 12.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.SemiBold,
        color = SaltTheme.colors.subText,
        modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 2.dp),
    )
}

@Composable
private fun MenuViewSegment(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val palette = LocalAppPalette.current
    Box(
        modifier = modifier
            .heightIn(min = 32.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) SaltTheme.colors.subBackground else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = 13.sp,
            lineHeight = 20.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) SaltTheme.colors.text else SaltTheme.colors.subText,
        )
    }
}

/** 排序方式二级列表：4 种排序，当前项高亮，点击即写入设置并回调。 */
@Composable
private fun HomeSortListContent(onPick: () -> Unit) {
    val sortTime by SharedPreferencesUtils.sortTime.collectAsState(SortTime.UPDATE_TIME_DESC)
    val scope = rememberCoroutineScope()
    val options = listOf(
        SortTime.UPDATE_TIME_DESC to R.string.update_time_desc,
        SortTime.UPDATE_TIME_ASC to R.string.update_time_asc,
        SortTime.CREATE_TIME_DESC to R.string.create_time_desc,
        SortTime.CREATE_TIME_ASC to R.string.create_time_asc,
    )
    options.forEach { (value, labelRes) ->
        MoreMenuItem(
            text = stringResource(labelRes),
            icon = if (value == SortTime.UPDATE_TIME_DESC || value == SortTime.UPDATE_TIME_ASC) {
                Icons.Rounded.Update
            } else {
                Icons.Rounded.Event
            },
            selected = sortTime == value,
            onClick = {
                scope.launch {
                    SharedPreferencesUtils.updateSortTime(value)
                    onPick()
                }
            }
        )
    }
}

/** 同步状态副标题：菜单数据组与抽屉同步卡共用，一眼看清状态。 */
@Composable
internal fun syncStatusSubtitle(state: SyncState): String = when (state) {
    is SyncState.NotConfigured -> stringResource(R.string.sync_menu_not_configured_sub)
    is SyncState.Syncing -> stringResource(R.string.sync_status_syncing)
    is SyncState.Conflict -> stringResource(R.string.sync_conflict_pending)
    is SyncState.Failed -> stringResource(R.string.sync_status_failed)
    is SyncState.Idle -> when {
        state.pendingChanges > 0 -> stringResource(
            R.string.sync_pending_changes, state.pendingChanges,
        )
        state.lastSyncAt > 0L -> stringResource(
            R.string.sync_last_at,
            SimpleDateFormat("MM/dd HH:mm", Locale.getDefault()).format(Date(state.lastSyncAt)),
        )
        else -> stringResource(R.string.sync_status_never)
    }
}

@OptIn(UnstableSaltApi::class)
@Composable
private fun ChatHomeTab(
    navController: NavHostController,
    // 双流程模式：true=AI 不打断（不出分诊卡），false=本地（出分诊卡），null=未读到先不出
    aiMode: Boolean?,
    triageNoteIds: List<Long> = emptyList(),
    // 滚动让位：离开最新消息端上报收起输入坞（与列表一致），滚回最新端恢复
    chromeCollapsed: Boolean = false,
    onChromeCollapsedChange: (Boolean) -> Unit = {},
) {
    val notes = LocalMemosState.current.notes
    // 气泡流按创建时间正序展示（最新在底部）；reverseLayout 列表里用倒序喂数据
    val chatNotes = remember(notes) { notes.sortedByDescending { it.note.createTime } }
    val existingTagNames = remember(chatNotes) {
        chatNotes.flatMap { it.tagList }.map { it.tag.trimStart('#') }
            .filter { it.isNotBlank() }.distinct()
    }
    val listState = rememberLazyListState()
    val autoLink by SettingsPreferences.autoLinkEnabled.collectAsState(true)
    val yesterdayLabel = stringResource(R.string.chat_yesterday)
    val density = LocalDensityTokens.current

    // 新消息到达且用户正停在底部附近时滚到底部（reverseLayout 下 index 0 即底部）
    val latestNoteId = chatNotes.firstOrNull()?.note?.noteId
    LaunchedEffect(latestNoteId) {
        if (latestNoteId != null && listState.firstVisibleItemIndex <= 2) {
            listState.animateScrollToItem(0)
        }
    }

    // 滚动让位上报：reverseLayout 下 index 0 是最新消息（底部），
    // 离开最新端（翻看历史）收起输入坞，滚回最新端恢复。带迟滞防横跳：
    // 离开 index>=2（或 index==1 且 offset>48）才收、回到 index==0 才展。
    val chromeCollapsedState = rememberUpdatedState(chromeCollapsed)
    val chromeCallback = rememberUpdatedState(onChromeCollapsedChange)
    LaunchedEffect(listState) {
        snapshotFlow {
            listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
        }.distinctUntilChanged().collect { (index, offset) ->
            val collapsed = chromeCollapsedState.value
            if (!collapsed && (index >= 2 || (index == 1 && offset > 48))) {
                chromeCallback.value(true)
            } else if (collapsed && index == 0) {
                chromeCallback.value(false)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SaltTheme.colors.background)
    ) {
        if (chatNotes.isEmpty()) {
            EmptyComponent()
        } else {
            LazyColumn(
                state = listState,
                reverseLayout = true,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = density.chatListPaddingH,
                    end = density.chatListPaddingH,
                    top = density.chatListPaddingV,
                    // 底部留白，最新气泡不贴输入坞
                    bottom = 16.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(density.chatListGap),
            ) {
                itemsIndexed(chatNotes, key = { _, bean -> bean.note.noteId }) { index, bean ->
                    // 时间分隔：与上一条（时间上更早一条）跨天或间隔超过 5 分钟时显示
                    val older = chatNotes.getOrNull(index + 1)
                    val showTime = older == null ||
                        bean.note.createTime - older.note.createTime > 5 * 60 * 1000L ||
                        !isSameDay(bean.note.createTime, older.note.createTime)
                    // 聊天列表上下滑动不播气泡入场动效，正常滚动
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (showTime) {
                            Text(
                                text = chatTimeLabel(bean.note.createTime, yesterdayLabel),
                                color = SaltTheme.colors.subText,
                                fontSize = 12.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = density.chatTimeGap, top = density.spaceS),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                        }
                        ChatBubble(
                            bean = bean,
                            autoLink = autoLink,
                            onClick = {
                                navController.navigate(
                                    Screen.MemoPreview(bean.note.parentNoteId ?: bean.note.noteId)
                                )
                            },
                            onTagClick = { tag ->
                                navController.navigate(Screen.TagDetail(tag))
                            },
                            navController = navController,
                        )
                        // 双流程：本地模式刚发送的卡出分诊建议卡（分诊+标签融合）；
                        // AI 模式不出卡、不出单独 chip，标签静默写进卡片正文最后一行
                        if (aiMode == false && bean.note.noteId in triageNoteIds) {
                            TriageSuggestionRow(
                                bean = bean,
                                allNotes = chatNotes,
                                existingTags = existingTagNames,
                                onOpenNote = { id ->
                                    navController.navigate(Screen.MemoPreview(id))
                                },
                            )
                        }
                    }
                }
            }
        }

    }
}

/**
 * 聊天气泡（Muse 原版）：纯文字笔记 = 右对齐浅蓝气泡（max 92%、圆角 24/尾 8）；
 * 带图/语音/引用 = 左对齐白色笔记卡（max 92%）。#标签可点，点气泡进详情。
 */
@Composable
private fun ChatBubble(
    bean: NoteShowBean,
    autoLink: Boolean,
    onClick: () -> Unit,
    onTagClick: (String) -> Unit,
    navController: NavHostController,
) {
    val palette = LocalAppPalette.current
    val density = LocalDensityTokens.current
    val note = bean.note
    val images = note.attachments.filter { it.type == Attachment.Type.IMAGE }
    val audios = note.attachments.filter { it.type == Attachment.Type.AUDIO }
    val hasText = !note.noteTitle.isNullOrBlank() || note.content.isNotBlank()

    // 正文最多 12 行，超过显示「全文/收起」（与列表卡片一致）
    var isExpanded by rememberSaveable(note.noteId) { mutableStateOf(false) }
    val textOnly = images.isEmpty() && audios.isEmpty() && bean.parentNote == null
    val themeTokens = LocalThemeTokens.current
    val bubbleColor = if (textOnly) themeTokens.bubbleMe else SaltTheme.colors.subBackground
    val bubbleText = if (textOnly) themeTokens.bubbleMeText else SaltTheme.colors.text
    Box(modifier = Modifier.fillMaxWidth()) {
        BoxWithConstraints {
            Column(
                modifier = Modifier
                    .align(if (textOnly) Alignment.CenterEnd else Alignment.CenterStart)
                    .widthIn(max = maxWidth * 0.92f)
                    .clip(
                        if (textOnly) RoundedCornerShape(themeTokens.bubbleCorner, themeTokens.bubbleCorner, 8.dp, themeTokens.bubbleCorner)
                        else RoundedCornerShape(themeTokens.cardCorner, themeTokens.cardCorner, themeTokens.cardCorner, 8.dp)
                    )
                    .background(bubbleColor)
                    .clickable(onClick = onClick)
                    .padding(horizontal = density.bubblePaddingH, vertical = density.bubblePaddingV),
            ) {
                if (bean.parentNote != null) {
                    Text(
                        text = bean.parentNote.content,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = SaltTheme.colors.subText,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(SaltTheme.colors.background)
                            .padding(horizontal = density.spaceM, vertical = density.spaceS),
                    )
                    Spacer(Modifier.height(density.noteCardBlockGap))
                }
                if (!note.noteTitle.isNullOrBlank()) {
                    Text(
                        text = note.noteTitle!!,
                        color = bubbleText,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (note.content.isNotBlank()) Spacer(Modifier.height(density.spaceXs))
                }
                if (note.content.isNotBlank()) {
                    // 正文 Markdown 渲染，#标签由 MarkdownText 高亮并可点击跳标签页
                    // key(isExpanded)：展开/收起时重建底层 TextView，
                    // 否则只改 maxLines 真机上收起不生效
                    key(isExpanded) {
                        MarkdownText(
                            markdown = note.content,
                            maxLines = if (isExpanded) Int.MAX_VALUE else 12,
                            style = SaltTheme.textStyles.paragraph.copy(
                                fontSize = 15.sp,
                                lineHeight = 22.sp,
                                color = bubbleText,
                            ),
                            linkColor = bubbleText,
                            onTagClick = onTagClick,
                            autoLink = autoLink,
                        )
                    }
                    // 只提供「全文」展开，不提供收起（真机收起无反应，直接去掉）
                    if (!isExpanded && (note.content.length > 190 ||
                        note.content.count { it == '\n' } >= 12)
                    ) {
                        Spacer(Modifier.height(density.spaceXs))
                        Text(
                            text = stringResource(R.string.read_more),
                            modifier = Modifier
                                .clickable { isExpanded = true }
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                            color = palette.primary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                if (images.isNotEmpty()) {
                    if (hasText) Spacer(Modifier.height(density.noteCardBlockGap))
                    // 复用卡片图片区（单图限高/多图网格/+N，点击看大图）
                    Box(modifier = Modifier.widthIn(min = 180.dp)) {
                        ImageCard(note, navController)
                    }
                }
                if (audios.isNotEmpty()) {
                    if (hasText || images.isNotEmpty()) Spacer(Modifier.height(density.noteCardBlockGap))
                    Column(verticalArrangement = Arrangement.spacedBy(density.spaceS)) {
                        audios.forEach { attachment ->
                            AudioPlayerCard(
                                attachment = attachment,
                                modifier = Modifier.widthIn(min = 220.dp),
                            )
                        }
                    }
                }
            }
        }

    }
}

private fun isSameDay(a: Long, b: Long): Boolean {
    val zone = ZoneId.systemDefault()
    return Instant.ofEpochMilli(a).atZone(zone).toLocalDate() ==
        Instant.ofEpochMilli(b).atZone(zone).toLocalDate()
}

/** 微信式时间分隔文案：今天 HH:mm / 昨天 HH:mm / MM/dd HH:mm（跨年带年份）。 */
private fun chatTimeLabel(timeMs: Long, yesterdayLabel: String): String {
    val zone = ZoneId.systemDefault()
    val date = Instant.ofEpochMilli(timeMs).atZone(zone).toLocalDate()
    val today = LocalDate.now(zone)
    val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timeMs))
    return when {
        date == today -> time
        date == today.minusDays(1) -> "$yesterdayLabel $time"
        date.year == today.year ->
            SimpleDateFormat("MM/dd HH:mm", Locale.getDefault()).format(Date(timeMs))
        else ->
            SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault()).format(Date(timeMs))
    }
}

/**
 * 聊天页右上角模式胶囊（双流程告知入口，常驻）：
 * 本地模式灰胶囊 / AI 模式主题色软底胶囊「AI · 通道名」，点开告知弹层。
 */
@Composable
private fun ChatModeCapsule(
    aiMode: Boolean,
    channel: AiChannel,
    onClick: () -> Unit,
) {
    val palette = LocalAppPalette.current
    val label = if (aiMode) {
        stringResource(
            R.string.chat_mode_ai,
            stringResource(
                if (channel == AiChannel.ZHIPU) R.string.ai_provider_zhipu
                else R.string.ai_provider_deepseek
            ),
        )
    } else {
        stringResource(R.string.chat_mode_local)
    }
    Row(
        modifier = Modifier
            .heightIn(min = 36.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (aiMode) palette.soft else SaltTheme.colors.subBackground)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (aiMode) palette.primary else SaltTheme.colors.subText),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (aiMode) palette.primary else SaltTheme.colors.subText,
            maxLines = 1,
        )
    }
}

/**
 * 双流程模式弹层（一切为了快速记录）：可手动切换本地 / AI 模式，切换立刻
 * 生效并持久化。没开薪火/没配 Key 时点 AI 不切换，展开两步引导（已有
 * 哪步只剩缺的那步）。内容精简：一句当前模式、两种模式各一行对比、
 * 通道说明一句。
 */
@Composable
private fun ChatModeInfoDialog(
    aiMode: Boolean,
    proActivated: Boolean,
    aiKeyReady: Boolean,
    onSelectMode: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onOpenKindling: () -> Unit,
    onConfigAi: () -> Unit,
) {
    val palette = LocalAppPalette.current
    val aiEligible = proActivated && aiKeyReady
    var showGuide by remember { mutableStateOf(false) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(SaltTheme.colors.subBackground)
                .padding(horizontal = 20.dp, vertical = 18.dp),
        ) {
            Text(
                text = stringResource(R.string.chat_mode_title),
                fontSize = 16.sp,
                lineHeight = 23.sp,
                fontWeight = FontWeight.SemiBold,
                color = SaltTheme.colors.text,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(
                    if (aiMode) R.string.chat_mode_current_ai
                    else R.string.chat_mode_current_local
                ),
                fontSize = 13.5.sp,
                lineHeight = 20.sp,
                color = SaltTheme.colors.subText,
            )
            Spacer(Modifier.height(14.dp))
            // 本地 / AI 分段切换
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(999.dp))
                    .background(SaltTheme.colors.background)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ChatModeSegment(
                    text = stringResource(R.string.chat_mode_local),
                    selected = !aiMode,
                    modifier = Modifier.weight(1f),
                ) {
                    showGuide = false
                    onSelectMode(false)
                }
                ChatModeSegment(
                    text = stringResource(R.string.chat_mode_ai_label),
                    selected = aiMode,
                    modifier = Modifier.weight(1f),
                ) {
                    if (aiEligible) {
                        showGuide = false
                        onSelectMode(true)
                    } else {
                        // 资格不足不切换、不假装已开，展开引导
                        showGuide = true
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.chat_mode_compare_local),
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = if (aiMode) SaltTheme.colors.subText else SaltTheme.colors.text,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.chat_mode_compare_ai),
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = if (aiMode) SaltTheme.colors.text else SaltTheme.colors.subText,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.chat_mode_channel),
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = SaltTheme.colors.subText,
            )
            if (showGuide && !aiEligible) {
                Spacer(Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.chat_mode_ai_locked),
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SaltTheme.colors.text,
                )
                Spacer(Modifier.height(10.dp))
                if (!proActivated) {
                    ChatModeDialogButton(
                        text = stringResource(R.string.chat_mode_open_kindling),
                        primary = true,
                        onClick = onOpenKindling,
                    )
                    Spacer(Modifier.height(8.dp))
                }
                if (!aiKeyReady) {
                    ChatModeDialogButton(
                        text = stringResource(R.string.chat_mode_config_ai),
                        primary = proActivated,
                        onClick = onConfigAi,
                    )
                    Spacer(Modifier.height(8.dp))
                }
            } else if (aiMode) {
                Spacer(Modifier.height(14.dp))
                ChatModeDialogButton(
                    text = stringResource(R.string.chat_mode_ai_settings),
                    primary = false,
                    onClick = onConfigAi,
                )
                Spacer(Modifier.height(8.dp))
            } else {
                Spacer(Modifier.height(14.dp))
            }
            ChatModeDialogButton(
                text = stringResource(R.string.ok),
                primary = true,
                onClick = onDismiss,
            )
        }
    }
}

@Composable
private fun ChatModeSegment(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val palette = LocalAppPalette.current
    Box(
        modifier = modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) palette.strong else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) palette.onStrong else SaltTheme.colors.subText,
            maxLines = 1,
        )
    }
}

@Composable
private fun ChatModeDialogButton(
    text: String,
    primary: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalAppPalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 46.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (primary) palette.strong else SaltTheme.colors.background)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (primary) palette.onStrong else SaltTheme.colors.text,
            maxLines = 1,
        )
    }
}
