package com.ldlywt.note.ui.page.main

import android.app.Activity
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.component.ConfirmDialog
import com.ldlywt.note.ui.page.LocalMemosState
import com.ldlywt.note.ui.page.LocalTags
import com.ldlywt.note.ui.page.data.SyncConflictDialog
import com.ldlywt.note.ui.page.data.SyncViewModel
import androidx.hilt.navigation.compose.hiltViewModel
import kotlinx.coroutines.flow.first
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
import com.ldlywt.note.ui.motion.Motion
import com.ldlywt.note.ui.motion.MotionEnterKind
import com.ldlywt.note.ui.motion.motionEnter
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.str
import com.moriafly.salt.ui.SaltTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MainScreen(navController: NavHostController) {
    // 主 pager 共 6 页：0 笔记 / 1 标签 / 2 日历 / 3 回顾 / 4 AI / 5 设置
    val pagerState = rememberPagerState(initialPage = 0) { 6 }
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val view = LocalView.current
    val activity = LocalContext.current as? Activity

    var showInputDialog by rememberSaveable { mutableStateOf(false) }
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

    // 抽屉完全打开时极轻一震（动效设计）
    LaunchedEffect(drawerState.isOpen) {
        if (drawerState.isOpen) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }

    BackHandler(enabled = true) {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else if (pagerState.currentPage != 0) {
            scope.launch { pagerState.scrollToPage(0) }
        } else {
            showExitDialog = true
        }
    }

    // 双端同步冲突全局弹窗：启动自动拉取/退出推送撞到冲突时在主页直接弹出处理
    SyncConflictDialog()

    ConfirmDialog(
        visible = showExitDialog,
        title = stringResource(R.string.exit_confirm_title),
        content = stringResource(R.string.exit_confirm_message),
        onDismissRequest = { showExitDialog = false },
        onConfirmRequest = {
            showExitDialog = false
            activity?.finish()
        }
    )

    // 入场动画以 targetValue 为准：抽屉开始滑入时同步播放。
    // 若等 isOpen（完全打开）才播，卡片会再横移一遍，看起来像侧边栏抖了两下。
    val drawerOpening = drawerState.targetValue == DrawerValue.Open
    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            val configuration = LocalConfiguration.current
            val drawerWidth = (configuration.screenWidthDp * 0.8f).dp
            ModalDrawerSheet(
                modifier = Modifier.width(drawerWidth),
                drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
                drawerContainerColor = SaltTheme.colors.subBackground,
                drawerContentColor = SaltTheme.colors.text
            ) {
                val noteCount = LocalMemosState.current.notes.size
                val collectedCount = LocalMemosState.current.notes.count { it.note.isCollected }
                // 「标签」入口右侧显示标签总数（排除空标签与城市标签）
                val tagCount = LocalTags.current.count { it.tag.isNotBlank() && !it.isCityTag }
                // 连续记录天数：按笔记创建日期现算（今天没记则从昨天起数，不中断 streak）
                val notes = LocalMemosState.current.notes
                val streakDays = remember(notes) { computeStreakDays(notes.map { it.note.createTime }) }
                val syncViewModel: SyncViewModel = hiltViewModel()
                val syncState by syncViewModel.syncState.collectAsState()
                val density = LocalDensityTokens.current
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        horizontal = density.drawerPadding, vertical = density.drawerPadding
                    ),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(density.drawerGap),
                ) {
                    // 1. 用户头部卡片：头像 + 应用名 + 已记录笔记数 + 设置入口
                    item {
                        DrawerProfileCard(
                            modifier = Modifier.motionEnter(index = 0, kind = MotionEnterKind.Fade, durationMs = Motion.Standard, delayMs = 0L, staggerStepMs = 35, enabled = drawerOpening),
                            noteCount = noteCount,
                            tagCount = tagCount,
                            streakDays = streakDays,
                            proActivated = proActivated,
                            onOpenSettings = {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                scope.launch {
                                    pagerState.scrollToPage(5)
                                    drawerState.close()
                                }
                            },
                            onOpenPro = {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                scope.launch {
                                    drawerState.close()
                                    navController.navigate(Screen.DonatePage)
                                }
                            },
                        )
                    }

                    // 2. 同步卡（设计稿：抽屉顶部，状态一眼可见；薪火门控）
                    item {
                        DrawerSyncCard(
                            modifier = Modifier.motionEnter(index = 1, kind = MotionEnterKind.Fade, durationMs = Motion.Standard, delayMs = 0L, staggerStepMs = 35, enabled = drawerOpening),
                            syncState = syncState,
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                scope.launch {
                                    drawerState.close()
                                    if (SharedPreferencesUtils.proActivated.first()) {
                                        navController.navigate(Screen.SyncSettings)
                                    } else {
                                        navController.navigate(Screen.DonatePage)
                                    }
                                }
                            },
                        )
                    }

                    // 3. 热力图卡片
                    item {
                        DrawerCard(surface = true, modifier = Modifier.motionEnter(index = 2, kind = MotionEnterKind.Fade, durationMs = Motion.Standard, delayMs = 0L, staggerStepMs = 35, enabled = drawerOpening)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = density.spaceL, end = density.spaceL, top = density.spaceS),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.drawer_heat_title),
                                    fontSize = 16.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SaltTheme.colors.text,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = stringResource(R.string.drawer_heat_range),
                                    fontSize = 12.sp,
                                    color = SaltTheme.colors.subText,
                                )
                            }
                            HeatContent()
                        }
                    }

                    // 4. 主导航卡片（全部笔记 / 标签 / 日历；标签与日历从底部 tab 移入此处，设置入口已在头部齿轮）
                    item {
                        DrawerCard(modifier = Modifier.motionEnter(index = 3, kind = MotionEnterKind.Fade, durationMs = Motion.Standard, delayMs = 0L, staggerStepMs = 35, enabled = drawerOpening)) {
                            DrawerNavGroup(
                                items = buildList {
                                    listOf(
                                        DrawerPageItem(stringResource(R.string.nav_home), Icons.Outlined.Home, DrawerBrandColor, noteCount, 0),
                                        DrawerPageItem(stringResource(R.string.nav_tag), Icons.AutoMirrored.Outlined.Label, DrawerAccentLakeBlue, tagCount, 1),
                                        DrawerPageItem(stringResource(R.string.nav_calendar), Icons.Outlined.Event, DrawerAccentTeal, null, 2),
                                    ).forEach { (label, icon, accent, count, page) ->
                                        add(
                                            DrawerNavItem(
                                                label = label,
                                                icon = icon,
                                                accent = accent,
                                                count = count,
                                                selected = pagerState.currentPage == page,
                                                onClick = {
                                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                                    scope.launch {
                                                        pagerState.scrollToPage(page)
                                                        drawerState.close()
                                                    }
                                                },
                                            )
                                        )
                                    }
                                }
                            )
                        }
                    }

                    // 5. 发现与工具卡片（回顾 / 收藏 / 洞察 / 回收站 / 相册）
                    item {
                        DrawerCard(modifier = Modifier.motionEnter(index = 4, kind = MotionEnterKind.Fade, durationMs = Motion.Standard, delayMs = 0L, staggerStepMs = 35, enabled = drawerOpening)) {
                            DrawerGroupTitle(title = stringResource(R.string.drawer_discover))
                            DrawerNavGroup(
                                items = buildList {
                                    // 回顾（发现页）作为首项，其余为独立页面入口
                                    add(
                                        DrawerNavItem(
                                            label = stringResource(R.string.tab_review),
                                            icon = Icons.Outlined.Explore,
                                            accent = DrawerAccentPurple,
                                            selected = pagerState.currentPage == 3,
                                            onClick = {
                                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                                scope.launch {
                                                    pagerState.scrollToPage(3)
                                                    drawerState.close()
                                                }
                                            },
                                        )
                                    )
                                    // 收藏入口：集中查看所有收藏笔记，收藏不再置顶首页
                                    add(
                                        DrawerNavItem(
                                            label = stringResource(R.string.nav_favorite),
                                            icon = Icons.Outlined.Star,
                                            accent = DrawerAccentGold,
                                            count = collectedCount,
                                            onClick = {
                                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                                scope.launch {
                                                    drawerState.close()
                                                    navController.navigate(Screen.TagDetail(COLLECTED_KEY))
                                                }
                                            },
                                        )
                                    )
                                    listOf(
                                        DrawerToolItem(R.string.home_tab_statistics, Icons.Outlined.BarChart, DrawerAccentBlue, Screen.Statistics),
                                        DrawerToolItem(R.string.recycle_bin, Icons.Outlined.DeleteOutline, DrawerAccentGrayRed, Screen.RecycleBin),
                                        DrawerToolItem(R.string.gallery, Icons.Outlined.Photo, DrawerAccentPink, Screen.Gallery),
                                    ).forEach { (titleRes, icon, accent, screen) ->
                                        add(
                                            DrawerNavItem(
                                                label = titleRes.str,
                                                icon = icon,
                                                accent = accent,
                                                onClick = {
                                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                                    scope.launch {
                                                        drawerState.close()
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

                    // 6. 标签胶囊卡片
                    item {
                        DrawerTagSection(
                            modifier = Modifier.motionEnter(index = 5, kind = MotionEnterKind.Fade, durationMs = Motion.Standard, delayMs = 0L, staggerStepMs = 35, enabled = drawerOpening),
                            drawerOpen = drawerOpening,
                            onTagClick = { tag ->
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                scope.launch {
                                    drawerState.close()
                                    navController.navigate(Screen.TagDetail(tag.tag))
                                }
                            },
                            onNoTagClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                scope.launch {
                                    drawerState.close()
                                    navController.navigate(Screen.TagDetail(NO_TAG_KEY))
                                }
                            }
                        )
                    }

                    item { Spacer(Modifier.height(density.spaceL)) }
                }
            }
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SaltTheme.colors.background)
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

private data class DrawerPageItem(
    val label: String,
    val icon: ImageVector,
    val accent: Color,
    val count: Int?,
    val page: Int,
)

private data class DrawerToolItem(
    @androidx.annotation.StringRes val titleRes: Int,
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
    // 首页三 tab（聊天/列表/AI）状态提升到此，抽屉 AI 页顶栏点 tab 可落到对应 tab
    var homeTab by rememberSaveable { mutableStateOf(0) }
    HorizontalPager(
        state = pagerState,
        userScrollEnabled = false,
        modifier = modifier
    ) { page ->
        when (page) {
            0 -> MaskHomePage(
                navController = navController,
                onOpenDrawer = onOpenDrawer,
                selectedTab = homeTab,
                onSelectedTabChange = { homeTab = it },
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
                // 点当前「AI」不跳；点「聊天/列表」回首页并落到对应 tab
                onSelectTab = { tab ->
                    if (tab != 2) {
                        homeTab = tab
                        scope.launch { pagerState.scrollToPage(0) }
                    }
                },
                isEmbedded = true
            )
            5 -> SettingsPage(navController = navController, onOpenDrawer = onOpenDrawer)
        }
    }
}
