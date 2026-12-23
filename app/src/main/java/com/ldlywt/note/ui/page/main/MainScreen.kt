package com.ldlywt.note.ui.page.main

import android.app.Activity
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Photo
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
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
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.component.glassPanel
import com.ldlywt.note.component.ConfirmDialog
import com.ldlywt.note.ui.page.LocalMemosState
import com.ldlywt.note.ui.page.home.AllNotePage
import com.ldlywt.note.ui.page.home.CalenderPage
import com.ldlywt.note.ui.page.router.COLLECTED_KEY
import com.ldlywt.note.ui.page.router.NO_TAG_KEY
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.page.share.ShareDraftHolder
import com.ldlywt.note.ui.page.settings.HeatContent
import com.ldlywt.note.ui.page.settings.SettingsPage
import com.ldlywt.note.ui.page.tag.TagListPage
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.str
import com.ldlywt.note.ui.glass.GlassTheme
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** 侧边栏头部数据速览所需的三项统计。 */
private data class DrawerStats(val monthCount: Int, val streakDays: Int, val totalChars: Int)

private fun buildDrawerStats(notes: List<NoteShowBean>): DrawerStats {
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now()
    val monthStart = today.withDayOfMonth(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val activeDates = HashSet<LocalDate>()
    var monthCount = 0
    var totalChars = 0
    notes.forEach { bean ->
        val note = bean.note
        if (note.isDeleted) return@forEach
        totalChars += note.content.length
        val date = Instant.ofEpochMilli(note.createTime).atZone(zone).toLocalDate()
        activeDates.add(date)
        if (note.createTime >= monthStart) monthCount++
    }
    var streakDays = 0
    var cursor = today
    while (activeDates.contains(cursor)) {
        streakDays++
        cursor = cursor.minusDays(1)
    }
    return DrawerStats(monthCount, streakDays, totalChars)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MainScreen(navController: NavHostController) {
    val destinations = NavigationBarPath.entries
    var currentDestination by rememberSaveable { mutableStateOf(destinations[0].route) }
    val pagerState = rememberPagerState(initialPage = 0) { destinations.size }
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
            currentDestination = destinations[0].route
            pagerState.scrollToPage(0)
            showInputDialog = true
        }
    }

    BackHandler(enabled = true) {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else if (currentDestination == NavigationBarPath.Settings.route) {
            currentDestination = destinations[0].route
            scope.launch { pagerState.scrollToPage(0) }
        } else {
            showExitDialog = true
        }
    }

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

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            val configuration = LocalConfiguration.current
            val drawerWidth = (configuration.screenWidthDp * 0.8f).dp
            ModalDrawerSheet(
                modifier = Modifier
                    .width(drawerWidth)
                    .glassPanel(RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp), strength = 1.1f),
                drawerContainerColor = Color.Transparent,
                drawerContentColor = GlassTheme.colors.text
            ) {
                val notes = LocalMemosState.current.notes
                val noteCount = notes.size
                val collectedCount = notes.count { it.note.isCollected }
                val drawerStats = remember(notes) { buildDrawerStats(notes) }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        horizontal = 12.dp, vertical = 0.dp
                    ),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
                ) {
                    // 1. 极简头部 + 细线统计行
                    item {
                        DrawerHeroHeader(
                            noteCount = noteCount,
                            monthCount = drawerStats.monthCount,
                            streakDays = drawerStats.streakDays,
                            totalChars = drawerStats.totalChars,
                            proActivated = proActivated,
                            onOpenSettings = {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                scope.launch {
                                    currentDestination = NavigationBarPath.Settings.route
                                    pagerState.scrollToPage(3)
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

                    // 2. 主导航：选中态极淡灰底 + 加粗文字
                    item {
                        Column {
                            DrawerSectionLabel(title = stringResource(R.string.drawer_section_navigation))
                            Spacer(Modifier.height(6.dp))
                            DrawerCard {
                                DrawerNavGroup(
                                    items = destinations.withIndex()
                                        .filter { it.value != NavigationBarPath.Settings }
                                        .map { (index, destination) ->
                                            DrawerNavItem(
                                                label = destination.route,
                                                icon = destination.selectedIcon,
                                                count = noteCount.takeIf { index == 0 },
                                                selected = destination.route == currentDestination,
                                                onClick = {
                                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                                    currentDestination = destinations[index].route
                                                    scope.launch {
                                                        pagerState.scrollToPage(index)
                                                        drawerState.close()
                                                    }
                                                },
                                            )
                                        }
                                )
                            }
                        }
                    }

                    // 3. 发现与工具：2 列网格，纵向占用减半
                    item {
                        Column {
                            DrawerSectionLabel(title = stringResource(R.string.drawer_section_discover))
                            Spacer(Modifier.height(6.dp))
                            DrawerToolGrid(
                                items = buildList {
                                    // 收藏入口：集中查看所有收藏笔记，收藏不再置顶首页
                                    add(
                                        DrawerNavItem(
                                            label = stringResource(R.string.nav_favorite),
                                            icon = Icons.Outlined.Star,
                                            count = collectedCount,
                                            highlight = true,
                                            onClick = {
                                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                                scope.launch {
                                                    drawerState.close()
                                                    navController.navigate(Screen.TagDetail(COLLECTED_KEY))
                                                }
                                            },
                                        )
                                    )
                                    if (proActivated) {
                                        add(
                                            DrawerNavItem(
                                                label = stringResource(R.string.ai_summary),
                                                icon = Icons.Rounded.AutoAwesome,
                                                highlight = true,
                                                onClick = {
                                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                                    scope.launch {
                                                        drawerState.close()
                                                        navController.navigate(Screen.AiSummary)
                                                    }
                                                },
                                            )
                                        )
                                    }
                                    listOf(
                                        Triple(R.string.random_walk, Icons.Rounded.Explore, Screen.RandomWalk),
                                        Triple(R.string.gallery, Icons.Rounded.Photo, Screen.Gallery),
                                        Triple(R.string.statistics, Icons.Rounded.BarChart, Screen.Statistics),
                                        Triple(R.string.recycle_bin, Icons.Rounded.Delete, Screen.RecycleBin)
                                    ).forEach { (titleRes, icon, screen) ->
                                        add(
                                            DrawerNavItem(
                                                label = titleRes.str,
                                                icon = icon,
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

                    // 4. 标签胶囊（轻量描边风格）
                    item {
                        DrawerTagSection(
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

                    // 5. 热力图收敛到底部，作为轻量装饰
                    item {
                        DrawerCard {
                            HeatContent()
                        }
                    }

                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .displayCutoutPadding()
        ) {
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

/**
 * 侧边栏主入口。字体 16.sp 加粗，比底部标签模块（13.sp）更醒目。
 */
@Composable
private fun DrawerNavDestination(
    destination: NavigationBarPath,
    selected: Boolean,
    onClick: () -> Unit,
) {
    NavigationDrawerItem(
        label = { Text(destination.route, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
        selected = selected,
        onClick = onClick,
        icon = {
            Icon(
                imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                contentDescription = null
            )
        },
        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
        shape = RoundedCornerShape(4.dp),
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = Color(0xFF0ECF66),
            selectedIconColor = Color.White,
            selectedTextColor = Color.White,
            unselectedContainerColor = Color.Transparent,
            unselectedIconColor = GlassTheme.colors.text,
            unselectedTextColor = GlassTheme.colors.text
        )
    )
}

/** 侧边栏里跳转到独立页面的入口（AI、随便看看、相册等）。 */
@Composable
private fun DrawerLinkItem(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    NavigationDrawerItem(
        label = { Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = GlassTheme.colors.text) },
        selected = false,
        onClick = onClick,
        icon = { Icon(imageVector = icon, contentDescription = null) },
        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
        shape = RoundedCornerShape(4.dp),
        colors = NavigationDrawerItemDefaults.colors(
            unselectedContainerColor = Color.Transparent,
            unselectedIconColor = GlassTheme.colors.text,
            unselectedTextColor = GlassTheme.colors.text
        )
    )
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
    HorizontalPager(
        state = pagerState,
        userScrollEnabled = false,
        modifier = modifier
    ) { page ->
        when (page) {
            0 -> AllNotePage(
                navController = navController,
                onOpenDrawer = onOpenDrawer,
                externalShowInputDialog = showInputDialog,
                onExternalShowInputDialogChange = onShowInputDialogChange,
                externalShareDraft = shareDraft,
                onExternalShareDraftConsumed = onShareDraftConsumed
            )

            1 -> TagListPage(navController = navController, onOpenDrawer = onOpenDrawer)
            2 -> CalenderPage(navController = navController, onOpenDrawer = onOpenDrawer)
            3 -> SettingsPage(navController = navController, onOpenDrawer = onOpenDrawer)
        }
    }
}

enum class NavigationBarPath(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    AllNote(
        route = R.string.nav_home.str,
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home
    ),
    Tag(
        route = R.string.nav_tag.str,
        selectedIcon = Icons.AutoMirrored.Rounded.Label,
        unselectedIcon = Icons.AutoMirrored.Outlined.Label
    ),
    Calendar(
        route = R.string.nav_calendar.str,
        selectedIcon = Icons.Rounded.Event,
        unselectedIcon = Icons.Outlined.Event
    ),
    Settings(
        route = R.string.nav_settings.str,
        selectedIcon = Icons.Rounded.Person,
        unselectedIcon = Icons.Outlined.Person
    )
}
