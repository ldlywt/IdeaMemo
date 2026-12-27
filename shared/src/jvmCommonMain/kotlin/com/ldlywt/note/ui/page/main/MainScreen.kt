package com.ldlywt.note.ui.page.main


import com.ldlywt.note.ui.theme.AppTheme

import com.ldlywt.note.platform.PlatformBackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Photo
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.StringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.ldlywt.note.component.ConfirmDialog
import com.ldlywt.note.component.LocalNoteDetailHandler
import com.ldlywt.note.platform.DesktopShortcut
import com.ldlywt.note.platform.DesktopShortcutBus
import com.ldlywt.note.platform.isDesktop
import com.ldlywt.note.ui.page.input.MemoPreviewPage
import com.ldlywt.note.ui.page.LocalMemosState
import com.ldlywt.note.ui.page.LocalTags
import com.ldlywt.note.ui.page.home.AllNotePage
import com.ldlywt.note.ui.page.home.CalenderPage
import com.ldlywt.note.ui.page.router.COLLECTED_KEY
import com.ldlywt.note.ui.page.router.NO_TAG_KEY
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.page.share.ShareDraftHolder
import com.ldlywt.note.ui.page.settings.AiSummaryPage
import com.ldlywt.note.ui.page.settings.ExplorePage
import com.ldlywt.note.ui.page.settings.HeatContent
import com.ldlywt.note.ui.page.settings.SettingsPage
import com.ldlywt.note.ui.page.tag.TagListPage
import com.ldlywt.note.platform.exitApp
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.shared.resources.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MainScreen(navController: NavHostController) {
    // 主 pager 共 6 页：0 笔记 / 1 标签 / 2 日历 / 3 回顾 / 4 AI / 5 设置
    val pagerState = rememberPagerState(initialPage = 0) { 6 }
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val haptic = LocalHapticFeedback.current

    var showInputDialog by rememberSaveable { mutableStateOf(false) }
    // 桌面三栏右栏当前详情（阶段 5b）
    var selectedNoteId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showExitDialog by rememberSaveable { mutableStateOf(false) }

    val pendingShareDraft by ShareDraftHolder.pending.collectAsState()
    val proActivated by SharedPreferencesUtils.proActivated.collectAsState(false)

    // 收到系统分享的文本：切回首页并打开输入框，文本由 ChatInputDialog 填入
    LaunchedEffect(pendingShareDraft) {
        if (!pendingShareDraft.isNullOrBlank()) {
            pagerState.scrollToPage(0)
            showInputDialog = true
        }
    }

    // 桌面快捷键：Ctrl+N 新建 / Ctrl+F 搜索（Esc 在 App 根布局处理返回）
    LaunchedEffect(Unit) {
        DesktopShortcutBus.events.collect { shortcut ->
            when (shortcut) {
                DesktopShortcut.NEW_NOTE -> {
                    pagerState.scrollToPage(0)
                    showInputDialog = true
                }
                DesktopShortcut.SEARCH -> navController.navigate(Screen.Search)
                // 其余快捷键（SAVE/方向键/Delete）由 DesktopShell/编辑页消费
                else -> Unit
            }
        }
    }

    PlatformBackHandler(enabled = true) {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else if (pagerState.currentPage != 0) {
            scope.launch { pagerState.scrollToPage(0) }
        } else {
            showExitDialog = true
        }
    }

    ConfirmDialog(
        visible = showExitDialog,
        title = stringResource(Res.string.exit_confirm_title),
        content = stringResource(Res.string.exit_confirm_message),
        onDismissRequest = { showExitDialog = false },
        onConfirmRequest = {
            showExitDialog = false
            exitApp()
        }
    )

    // 桌面宽屏三栏（阶段 5b）：左常驻侧边栏 + 中列表 + 右详情；
    // Android 与桌面窄屏回退模态抽屉的原移动布局。
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val wideLayout = isDesktop && maxWidth >= 1100.dp
        if (wideLayout) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AppTheme.colors.background)
            ) {
                Box(
                    modifier = Modifier
                        .width(300.dp)
                        .fillMaxHeight()
                ) {
                    DrawerContent(
                        navController = navController,
                        pagerState = pagerState,
                        proActivated = proActivated,
                        onCloseDrawer = {},
                    )
                }
                VerticalDivider(color = AppTheme.colors.stroke)
                CompositionLocalProvider(
                    LocalNoteDetailHandler provides { noteId ->
                        selectedNoteId = noteId
                        true
                    }
                ) {
                    Box(modifier = Modifier.weight(1.15f).fillMaxHeight()) {
                        MainPager(
                            pagerState = pagerState,
                            navController = navController,
                            onOpenDrawer = {},
                            showInputDialog = showInputDialog,
                            onShowInputDialogChange = { showInputDialog = it },
                            shareDraft = pendingShareDraft,
                            onShareDraftConsumed = { ShareDraftHolder.consume() },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                VerticalDivider(color = AppTheme.colors.stroke)
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    val detailId = selectedNoteId
                    if (detailId != null) {
                        key(detailId) {
                            MemoPreviewPage(
                                memoId = detailId,
                                embedded = true,
                                onClose = { selectedNoteId = null },
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(Res.string.desktop_select_note_hint),
                                fontSize = 14.sp,
                                color = AppTheme.colors.subText,
                            )
                        }
                    }
                }
            }
        } else {
    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            // 抽屉宽度：屏宽 80%，桌面宽屏封顶 360dp（三栏适配见阶段 5b）
            val drawerWidth = 320.dp
            ModalDrawerSheet(
                modifier = Modifier.width(drawerWidth),
                drawerContainerColor = AppTheme.colors.background,
                drawerContentColor = AppTheme.colors.text
            ) {
                DrawerContent(
                    navController = navController,
                    pagerState = pagerState,
                    proActivated = proActivated,
                    onCloseDrawer = { scope.launch { drawerState.close() } },
                )
            }
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AppTheme.colors.background)
                .displayCutoutPadding()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                MainPager(
                    pagerState = pagerState,
                    navController = navController,
                    onOpenDrawer = { scope.launch { drawerState.open() } },
                    showInputDialog = showInputDialog,
                    onShowInputDialogChange = { showInputDialog = it },
                    shareDraft = pendingShareDraft,
                    onShareDraftConsumed = { ShareDraftHolder.consume() },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
        }
    }
}



/**
 * 抽屉/侧边栏内容（阶段 5b 抽取）：Android 与桌面窄屏作模态抽屉，
 * 桌面宽屏作常驻左栏，同一份内容不复制。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerContent(
    navController: NavHostController,
    pagerState: PagerState,
    proActivated: Boolean,
    onCloseDrawer: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val noteCount = LocalMemosState.current.notes.size
    val collectedCount = LocalMemosState.current.notes.count { it.note.isCollected }
    // 「标签」入口右侧显示标签总数（排除空标签与城市标签）
    val tagCount = LocalTags.current.count { it.tag.isNotBlank() && !it.isCityTag }
    // 连续记录天数：按笔记创建日期现算（今天没记则从昨天起数，不中断 streak）
    val notes = LocalMemosState.current.notes
    val streakDays = remember(notes) { computeStreakDays(notes.map { it.note.createTime }) }
    val lastBackupTime by SharedPreferencesUtils.lastBackupTime.collectAsState(0L)
    val lastBackupService by SharedPreferencesUtils.lastBackupService.collectAsState("")
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            horizontal = 12.dp, vertical = 12.dp
        ),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
    ) {
        // 1. 用户头部卡片：头像 + 应用名 + 已记录笔记数 + 设置入口
        item {
            DrawerProfileCard(
                noteCount = noteCount,
                tagCount = tagCount,
                streakDays = streakDays,
                proActivated = proActivated,
                onOpenSettings = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.launch {
                        pagerState.scrollToPage(5)
                        onCloseDrawer()
                    }
                },
                onOpenPro = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.launch {
                        onCloseDrawer()
                        navController.navigate(Screen.DonatePage)
                    }
                },
            )
        }

        // 2. 热力图卡片
        item {
            DrawerCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(Res.string.drawer_heat_title),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppTheme.colors.text,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = stringResource(Res.string.drawer_heat_range),
                        fontSize = 12.sp,
                        color = AppTheme.colors.subText,
                    )
                }
                HeatContent()
            }
        }

        // 3. 主导航卡片（全部笔记 / 标签 / 日历；标签与日历从底部 tab 移入此处，设置入口已在头部齿轮）
        item {
            DrawerCard {
                DrawerNavGroup(
                    items = buildList {
                        listOf(
                            DrawerPageItem(stringResource(Res.string.nav_home), Icons.Outlined.Home, DrawerBrandColor, noteCount, 0),
                            DrawerPageItem(stringResource(Res.string.nav_tag), Icons.AutoMirrored.Outlined.Label, DrawerAccentLakeBlue, tagCount, 1),
                            DrawerPageItem(stringResource(Res.string.nav_calendar), Icons.Outlined.Event, DrawerAccentTeal, null, 2),
                        ).forEach { (label, icon, accent, count, page) ->
                            add(
                                DrawerNavItem(
                                    label = label,
                                    icon = icon,
                                    accent = accent,
                                    count = count,
                                    selected = pagerState.currentPage == page,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        scope.launch {
                                            pagerState.scrollToPage(page)
                                            onCloseDrawer()
                                        }
                                    },
                                )
                            )
                        }
                    }
                )
            }
        }

        // 4. 发现与工具卡片（回顾 / 收藏 / 统计 / 回收站 / 相册）
        item {
            DrawerCard {
                DrawerGroupTitle(title = stringResource(Res.string.drawer_discover))
                DrawerNavGroup(
                    items = buildList {
                        // 回顾（发现页）作为首项，其余为独立页面入口
                        add(
                            DrawerNavItem(
                                label = stringResource(Res.string.tab_review),
                                icon = Icons.Outlined.Explore,
                                accent = DrawerAccentPurple,
                                selected = pagerState.currentPage == 3,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    scope.launch {
                                        pagerState.scrollToPage(3)
                                        onCloseDrawer()
                                    }
                                },
                            )
                        )
                        // 收藏入口：集中查看所有收藏笔记，收藏不再置顶首页
                        add(
                            DrawerNavItem(
                                label = stringResource(Res.string.nav_favorite),
                                icon = Icons.Outlined.Star,
                                accent = DrawerAccentGold,
                                count = collectedCount,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    scope.launch {
                                        onCloseDrawer()
                                        navController.navigate(Screen.TagDetail(COLLECTED_KEY))
                                    }
                                },
                            )
                        )
                        listOf(
                            DrawerToolItem(Res.string.home_tab_statistics, Icons.Outlined.BarChart, DrawerAccentBlue, Screen.Statistics),
                            DrawerToolItem(Res.string.recycle_bin, Icons.Outlined.DeleteOutline, DrawerAccentGrayRed, Screen.RecycleBin),
                            DrawerToolItem(Res.string.gallery, Icons.Outlined.Photo, DrawerAccentPink, Screen.Gallery),
                        ).forEach { (titleRes, icon, accent, screen) ->
                            add(
                                DrawerNavItem(
                                    label = stringResource(titleRes),
                                    icon = icon,
                                    accent = accent,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        scope.launch {
                                            onCloseDrawer()
                                            navController.navigate(screen)
                                        }
                                    },
                                )
                            )
                        }
                    }
                )
            }
        }

        // 5. 标签胶囊卡片
        item {
            DrawerTagSection(
                onTagClick = { tag ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.launch {
                        onCloseDrawer()
                        navController.navigate(Screen.TagDetail(tag.tag))
                    }
                },
                onNoTagClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.launch {
                        onCloseDrawer()
                        navController.navigate(Screen.TagDetail(NO_TAG_KEY))
                    }
                }
            )
        }

        // 6. 底部备份状态卡：点击跳数据管理页
        item {
            DrawerBackupCard(
                lastBackupTime = lastBackupTime,
                lastBackupService = lastBackupService,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.launch {
                        onCloseDrawer()
                        navController.navigate(Screen.DataManager)
                    }
                },
            )
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

private data class DrawerPageItem(
    val label: String,
    val icon: ImageVector,
    val accent: Color,
    val count: Int?,
    val page: Int,
)

private data class DrawerToolItem(
    val titleRes: StringResource,
    val icon: ImageVector,
    val accent: Color,
    val screen: Screen,
)

/**
 * 连续记录天数：取所有笔记创建日期的集合，从今天（今天未记则从昨天）往前数连续有笔记的天数。
 */
private fun computeStreakDays(createTimes: List<Long>): Int {
    if (createTimes.isEmpty()) return 0
    val zone = java.time.ZoneId.systemDefault()
    val days = createTimes
        .map { java.time.Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
        .toHashSet()
    val today = java.time.LocalDate.now(zone)
    var cursor = if (today in days) today else today.minusDays(1)
    var streak = 0
    while (cursor in days) {
        streak++
        cursor = cursor.minusDays(1)
    }
    return streak
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MainPager(
    pagerState: PagerState,
    navController: NavHostController,
    onOpenDrawer: () -> Unit,
    showInputDialog: Boolean,
    onShowInputDialogChange: (Boolean) -> Unit,
    shareDraft: String?,
    onShareDraftConsumed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    HorizontalPager(
        state = pagerState,
        userScrollEnabled = false,
        modifier = modifier
    ) { page ->
        when (page) {
            0 -> AllNotePage(
                navController = navController,
                onOpenDrawer = onOpenDrawer,
                onSwitchToAi = { scope.launch { pagerState.scrollToPage(4) } },
                externalShowInputDialog = showInputDialog,
                onExternalShowInputDialogChange = onShowInputDialogChange,
                externalShareDraft = shareDraft,
                onExternalShareDraftConsumed = onShareDraftConsumed
            )

            1 -> TagListPage(navController = navController, onOpenDrawer = onOpenDrawer)
            2 -> CalenderPage(navController = navController, onOpenDrawer = onOpenDrawer)
            3 -> ExplorePage(
                navHostController = navController,
                onBack = { scope.launch { pagerState.scrollToPage(0) } }
            )
            4 -> AiSummaryPage(
                navController = navController,
                onOpenDrawer = onOpenDrawer,
                onSwitchToNotes = { scope.launch { pagerState.scrollToPage(0) } },
                isEmbedded = true
            )
            5 -> SettingsPage(navController = navController, onOpenDrawer = onOpenDrawer)
        }
    }
}
