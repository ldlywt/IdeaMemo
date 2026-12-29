package com.ldlywt.note.ui.page.main

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.component.AudioPlayerCard
import com.ldlywt.note.component.ImageCard
import com.ldlywt.note.ui.page.LocalMemosState
import com.ldlywt.note.ui.page.LocalMemosViewModel
import com.ldlywt.note.backup.SyncState
import com.ldlywt.note.ui.page.SortTime
import com.ldlywt.note.ui.page.data.SyncViewModel
import com.ldlywt.note.ui.page.home.AllNotePage
import com.ldlywt.note.ui.page.home.MoreMenuItem
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.page.settings.AiSummaryPage
import com.ldlywt.note.ui.page.settings.TriageSuggestionRow
import com.ldlywt.note.ui.motion.Motion
import com.ldlywt.note.ui.motion.MotionEnterKind
import com.ldlywt.note.ui.motion.motionEnter
import com.ldlywt.note.ui.motion.tabEnterTransition
import com.ldlywt.note.ui.motion.tabExitTransition
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.ldlywt.note.utils.SettingsPreferences
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.TopicUtils
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.UnstableSaltApi
import com.moriafly.salt.ui.popup.PopupMenu
import dev.jeziellago.compose.markdowntext.MarkdownText
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date
import java.util.Locale

/**
 * 首页整体重构（设计稿 A 单行顶栏 + 统一输入坞）：
 * 顶栏提升到三 tab 之上共用一条，输入坞聊天/列表共用、AI tab 不显示，
 * 只有中间内容换——聊天 = 气泡流，列表 = 卡片/瀑布，AI = 功能入口页。
 * 同步状态收进 ⋮ 分组菜单（视图 / 整理 / 数据）与抽屉同步卡，顶栏只留
 * 菜单 / 三 tab 分段 / 搜索 / ⋮；未同步时 ⋮ 带小点。
 * 薪火门控：未开启点 AI tab / 同步入口都跳薪火计划页。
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
    // AI 自动标签状态提升到三 tab 之上，切 tab 不丢：生成中的 noteId、已生成的 noteId -> 标签
    val aiTagGenerating = remember { mutableStateListOf<Long>() }
    // 01 速记分诊：本会话刚发送的卡，气泡下方出分诊建议卡（非阻塞）
    val triageNoteIds = remember { mutableStateListOf<Long>() }
    val aiTagResults = remember { mutableStateMapOf<Long, String>() }
    // 提醒条「去开启」：切到 AI tab 并直接打开 AI 设置页
    var openAiSettingsRequest by rememberSaveable { mutableStateOf(0) }
    val scope = rememberCoroutineScope()
    val syncViewModel: SyncViewModel = hiltViewModel()
    val syncState by syncViewModel.syncState.collectAsState()

    // 列表视图状态提升到首页层：⋮ 菜单在任意 tab 都能切视图/排序/时间区间/批量删除
    var galleryMode by rememberSaveable { mutableStateOf(false) }
    var dateRangeRequest by rememberSaveable { mutableStateOf(0) }
    var batchDeleteRequest by rememberSaveable { mutableStateOf(0) }
    var selectionActive by rememberSaveable { mutableStateOf(false) }
    // 引用回复：列表点评论后挂到输入坞上方附件，发送时挂到原笔记下
    var parentNote by remember { mutableStateOf<NoteShowBean?>(null) }
    // 聚焦信号不做 saveable：冷启动恢复出旧信号会误弹键盘；处理完由输入坞回调清零
    var dockFocusSignal by remember { mutableStateOf(0) }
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

    // 首页 AI 是薪火计划权益：未开启时点 AI tab 不进 AI 页，改跳薪火计划页。
    // DataStore 异步读取，用 first() 取真实值，避免 collectAsState 初始 false 误判已开启用户。
    fun selectTab(tab: Int, onAiAllowed: () -> Unit = {}) {
        if (tab != 2) {
            onSelectedTabChange(tab)
            return
        }
        scope.launch {
            if (SharedPreferencesUtils.proActivated.first()) {
                onAiAllowed()
                onSelectedTabChange(2)
            } else {
                navController.navigate(Screen.DonatePage) { launchSingleTop = true }
            }
        }
    }

    // 桌面端数据同步是薪火计划权益：未开启时点同步入口改跳薪火计划页。
    fun openSync() {
        scope.launch {
            if (SharedPreferencesUtils.proActivated.first()) {
                navController.navigate(Screen.SyncSettings) { launchSingleTop = true }
            } else {
                navController.navigate(Screen.DonatePage) { launchSingleTop = true }
            }
        }
    }

    // 状态恢复后若停在 AI tab 但薪火未开启（例如开启后又被重置），同样跳薪火计划页并回聊天 tab
    LaunchedEffect(selectedTab) {
        if (selectedTab == 2 && !SharedPreferencesUtils.proActivated.first()) {
            onSelectedTabChange(0)
            navController.navigate(Screen.DonatePage) { launchSingleTop = true }
        }
    }

    // 系统分享文本进来：切到聊天 tab，文本填入统一输入坞并聚焦
    LaunchedEffect(externalShareDraft) {
        if (!externalShareDraft.isNullOrBlank()) {
            onSelectedTabChange(0)
            dockFocusSignal++
        }
    }
    LaunchedEffect(externalShowInputDialog) {
        if (externalShowInputDialog) {
            dockFocusSignal++
            onExternalShowInputDialogChange(false)
        }
    }
    // 非聊天 tab 按返回先回聊天（列表多选态的 BackHandler 注册更晚，优先退出多选）
    BackHandler(enabled = selectedTab != 0) { onSelectedTabChange(0) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SaltTheme.colors.background)
            .imePadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 统一顶栏：三 tab 同一条，去浮岛；搜索 / ⋮ 只有列表 tab 保留
            WorkBuddyTopBar(
                selectedTab = selectedTab,
                onOpenDrawer = onOpenDrawer,
                onSelectTab = { selectTab(it) },
                showActions = selectedTab == 1,
                onXinhuo = if (selectedTab == 0) {
                    { navController.navigate(Screen.DonatePage) { launchSingleTop = true } }
                } else null,
                onSearch = { navController.navigate(Screen.Search) { launchSingleTop = true } },
                showMoreDot = syncState !is SyncState.Idle,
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

            // 中间内容：交叉淡入 + 轻横移 320ms（方向随 Tab 顺序）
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
                        )
                        2 -> AiSummaryPage(
                            navController = navController,
                            onOpenDrawer = onOpenDrawer,
                            onSelectTab = { selectTab(it) },
                            isEmbedded = true,
                            showTopBar = false,
                            openSettingsRequest = openAiSettingsRequest,
                            onOpenSettingsRequestConsumed = { openAiSettingsRequest = 0 },
                        )
                        else -> ChatHomeTab(
                            navController = navController,
                            aiTagGenerating = aiTagGenerating,
                            aiTagResults = aiTagResults,
                            triageNoteIds = triageNoteIds,
                        )
                    }
                }
            }
        }

        // 统一输入坞：悬浮在内容之上，聊天/列表共用一条，AI tab 不显示（功能入口页）；
        // 批量选择时收起让位选择工具栏。草稿与附件状态在首页层保留，切回聊天/列表不丢
        if (selectedTab != 2 && (!selectionActive || selectedTab != 1)) {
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
                onAutoTagPending = { noteId ->
                    if (noteId !in aiTagGenerating) aiTagGenerating.add(noteId)
                },
                onNoteSent = { noteId ->
                    if (noteId !in triageNoteIds) triageNoteIds.add(noteId)
                },
                onOpenAiSettings = {
                    selectTab(2) { openAiSettingsRequest++ }
                },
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
                modifier = Modifier.align(Alignment.BottomCenter),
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
        modifier = Modifier.width(256.dp),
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
                    .clip(RoundedCornerShape(12.dp))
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
            Spacer(Modifier.height(8.dp))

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
        fontSize = 11.sp,
        fontFamily = com.ldlywt.note.component.DesignMono,
        letterSpacing = 1.6.sp,
        color = SaltTheme.colors.subText,
        modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 4.dp),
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
            .heightIn(min = 36.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) palette.strong else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) palette.onStrong else SaltTheme.colors.subText,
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
    is SyncState.Idle -> if (state.lastSyncAt > 0L) {
        stringResource(
            R.string.sync_last_at,
            SimpleDateFormat("MM/dd HH:mm", Locale.getDefault()).format(Date(state.lastSyncAt)),
        )
    } else {
        stringResource(R.string.sync_status_never)
    }
}

@OptIn(UnstableSaltApi::class)
@Composable
private fun ChatHomeTab(
    navController: NavHostController,
    aiTagGenerating: MutableList<Long>,
    aiTagResults: MutableMap<Long, String>,
    triageNoteIds: List<Long> = emptyList(),
) {
    val notes = LocalMemosState.current.notes
    // 气泡流按创建时间正序展示（最新在底部）；reverseLayout 列表里用倒序喂数据
    val chatNotes = remember(notes) { notes.sortedByDescending { it.note.createTime } }
    val existingTagNames = remember(chatNotes) {
        chatNotes.flatMap { it.tagList }.map { it.tag.trimStart('#') }
            .filter { it.isNotBlank() }.distinct()
    }
    val listState = rememberLazyListState()
    val palette = LocalAppPalette.current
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

    // AI 自动标签写回正文后（TagNoteRepo.autoTagIfNeeded），把「生成中」转成结果 chip；
    // 标签取正文里第一个 #标签（自动标签写在正文开头），无标签占位 tag="" 不算。
    LaunchedEffect(chatNotes, aiTagGenerating.toList()) {
        aiTagGenerating.toList().forEach { noteId ->
            val bean = chatNotes.firstOrNull { it.note.noteId == noteId } ?: return@forEach
            val tag = TopicUtils.getTopicListByString(bean.note.content)
                .firstOrNull { it.tag.isNotBlank() }?.tag
            if (tag != null) {
                aiTagResults[noteId] = tag
                aiTagGenerating.remove(noteId)
            }
        }
    }
    // 生成超时兜底：AI 失败且本地规则也没给出标签时，30 秒后收起「生成中」，不一直转圈
    LaunchedEffect(aiTagGenerating.toList()) {
        val pending = aiTagGenerating.toList()
        if (pending.isNotEmpty()) {
            delay(30_000)
            aiTagGenerating.removeAll(pending.toSet())
        }
    }
    val memosViewModel = LocalMemosViewModel.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SaltTheme.colors.background)
    ) {
        if (chatNotes.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = density.space3Xl)
                    .padding(bottom = 110.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                val palette = LocalAppPalette.current
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, SaltTheme.colors.stroke, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EditNote,
                        contentDescription = null,
                        tint = SaltTheme.colors.subText,
                        modifier = Modifier.size(28.dp),
                    )
                }
                Spacer(Modifier.height(density.rowPaddingH))
                Text(
                    text = stringResource(R.string.chat_empty_hint),
                    color = SaltTheme.colors.subText,
                    fontSize = 14.sp,
                )
            }
        } else {
            LazyColumn(
                state = listState,
                reverseLayout = true,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = density.chatListPaddingH,
                    end = density.chatListPaddingH,
                    top = density.chatListPaddingV,
                    // 底部留出统一输入坞高度，最新气泡不被坞遮住
                    bottom = 112.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(density.chatListGap),
            ) {
                itemsIndexed(chatNotes, key = { _, bean -> bean.note.noteId }) { index, bean ->
                    // 时间分隔：与上一条（时间上更早一条）跨天或间隔超过 5 分钟时显示
                    val older = chatNotes.getOrNull(index + 1)
                    val showTime = older == null ||
                        bean.note.createTime - older.note.createTime > 5 * 60 * 1000L ||
                        !isSameDay(bean.note.createTime, older.note.createTime)
                    // 气泡入场：首屏错峰弹起落位（380ms 弹簧，35ms/条、最多 8 条），
                    // 滚动区不播；新发送气泡在 index 0 弹起
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .motionEnter(
                                index = index,
                                kind = MotionEnterKind.Bubble,
                                durationMs = Motion.Bubble,
                                enabled = index < Motion.StaggerMax,
                            )
                    ) {
                        if (showTime) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = density.chatTimeGap),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(Modifier.weight(1f).height(1.dp).background(SaltTheme.colors.stroke))
                                Text(
                                    text = chatTimeLabel(bean.note.createTime, yesterdayLabel),
                                    color = SaltTheme.colors.subText,
                                    fontSize = 11.sp,
                                    fontFamily = com.ldlywt.note.component.DesignMono,
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                )
                                Box(Modifier.weight(1f).height(1.dp).background(SaltTheme.colors.stroke))
                            }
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
                        // AI 自动标签：生成中状态 / 结果 chip（可删，删则去掉正文里的标签）
                        val aiTag = aiTagResults[bean.note.noteId]
                        when {
                            aiTag != null -> AiTagChipRow(
                                tag = aiTag,
                                onTagClick = { navController.navigate(Screen.TagDetail(aiTag)) },
                                onDelete = {
                                    aiTagResults.remove(bean.note.noteId)
                                    memosViewModel.removeTagFromNote(bean.note, aiTag)
                                },
                            )
                            bean.note.noteId in aiTagGenerating -> AiTagGeneratingRow()
                        }
                        // 01 速记分诊建议卡（刚发送的卡，类型/日期/标签/疑似重复）
                        if (bean.note.noteId in triageNoteIds) {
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

/** 聊天卡片流（重新设计）：全宽白卡 16dp 圆角 + 描边，不是气泡流；#标签高亮可点，图片/语音在卡内，点卡进详情。 */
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

    Box(modifier = Modifier.fillMaxWidth()) {
        BoxWithConstraints {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(SaltTheme.colors.subBackground)
                    .border(1.dp, SaltTheme.colors.stroke, RoundedCornerShape(16.dp))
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
                            .border(1.dp, SaltTheme.colors.stroke, RoundedCornerShape(12.dp))
                            .padding(horizontal = density.spaceM, vertical = density.spaceS),
                    )
                    Spacer(Modifier.height(density.noteCardBlockGap))
                }
                if (!note.noteTitle.isNullOrBlank()) {
                    Text(
                        text = note.noteTitle!!,
                        color = SaltTheme.colors.text,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    if (note.content.isNotBlank()) Spacer(Modifier.height(density.spaceXs))
                }
                if (note.content.isNotBlank()) {
                    // 正文 Markdown 渲染，#标签由 MarkdownText 高亮并可点击跳标签页
                    MarkdownText(
                        markdown = note.content,
                        style = SaltTheme.textStyles.paragraph.copy(
                            fontSize = 15.sp,
                            lineHeight = 25.sp,
                            color = SaltTheme.colors.text,
                        ),
                        linkColor = palette.primary,
                        onTagClick = onTagClick,
                        autoLink = autoLink,
                    )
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

/** 气泡下方 AI 标签生成中状态（右对齐到气泡边缘）。 */
@Composable
private fun AiTagGeneratingRow() {
    val palette = LocalAppPalette.current
    val density = LocalDensityTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .motionEnter(kind = MotionEnterKind.Fade, durationMs = Motion.Standard)
            .padding(top = density.spaceS),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(12.dp),
            color = palette.primary,
            strokeWidth = 1.5.dp,
        )
        Spacer(Modifier.width(density.spaceS))
        Text(
            text = stringResource(R.string.chat_ai_tag_generating),
            color = SaltTheme.colors.subText,
            fontSize = 12.sp,
        )
    }
}

/** 气泡下方 AI 自动标签 chip：点标签进标签页，点 ✕ 删除（同步去掉正文标签）。 */
@Composable
private fun AiTagChipRow(
    tag: String,
    onTagClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val palette = LocalAppPalette.current
    val density = LocalDensityTokens.current
    // AI 标签 chip 延迟 260ms「啪」地贴上（pop 弹性过冲）
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .motionEnter(kind = MotionEnterKind.Pop, durationMs = Motion.Chip, delayMs = 260L)
            .padding(top = density.spaceS),
        horizontalArrangement = Arrangement.Start,
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(palette.soft)
                .padding(start = 10.dp, end = density.spaceXs, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size(13.dp),
            )
            Spacer(Modifier.width(density.spaceXs))
            Text(
                text = if (tag.startsWith("#")) tag else "#$tag",
                color = palette.primary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onTagClick)
                    .padding(horizontal = 2.dp, vertical = 2.dp),
            )
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onDelete),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.delete),
                    tint = SaltTheme.colors.subText,
                    modifier = Modifier.size(13.dp),
                )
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
