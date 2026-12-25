package com.ldlywt.note.ui.page.main

import android.app.Activity
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.ChatBubble
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Photo
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Photo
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
import androidx.compose.ui.platform.LocalDensity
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
import com.ldlywt.note.ui.theme.LocalAppPalette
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

    BackHandler(enabled = true) {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else if (pagerState.currentPage == 4 || pagerState.currentPage == 5) {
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
                modifier = Modifier.width(drawerWidth),
                drawerContainerColor = SaltTheme.colors.background,
                drawerContentColor = SaltTheme.colors.text
            ) {
                val noteCount = LocalMemosState.current.notes.size
                val collectedCount = LocalMemosState.current.notes.count { it.note.isCollected }
                // 「标签」入口右侧显示标签总数（排除空标签与城市标签）
                val tagCount = LocalTags.current.count { it.tag.isNotBlank() && !it.isCityTag }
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

                    // 2. 热力图卡片
                    item {
                        DrawerCard {
                            HeatContent()
                        }
                    }

                    // 3. 主导航卡片（全部笔记 / 标签 / 日历 / 收藏；标签与日历从底部 tab 移入此处，设置入口已在头部齿轮）
                    item {
                        DrawerCard {
                            DrawerNavGroup(
                                items = buildList {
                                    listOf(
                                        DrawerPageItem(stringResource(R.string.nav_home), Icons.Outlined.Home, noteCount, 0),
                                        DrawerPageItem(stringResource(R.string.nav_tag), Icons.AutoMirrored.Outlined.Label, tagCount, 1),
                                        DrawerPageItem(stringResource(R.string.nav_calendar), Icons.Outlined.Event, null, 2),
                                    ).forEach { (label, icon, count, page) ->
                                        add(
                                            DrawerNavItem(
                                                label = label,
                                                icon = icon,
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
                                    // 收藏入口：集中查看所有收藏笔记，收藏不再置顶首页
                                    add(
                                        DrawerNavItem(
                                            label = stringResource(R.string.nav_favorite),
                                            icon = Icons.Outlined.Star,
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
                                }
                            )
                        }
                    }

                    // 4. 发现与工具卡片（回收站 / 随机漫步 / 相册）
                    item {
                        DrawerCard {
                            DrawerGroupTitle(title = stringResource(R.string.drawer_discover))
                            DrawerNavGroup(
                                items = buildList {
                                    // 回顾（发现页）作为首项，其余为独立页面入口
                                    add(
                                        DrawerNavItem(
                                            label = stringResource(R.string.tab_review),
                                            icon = Icons.Outlined.Explore,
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
                                    listOf(
                                        Triple(R.string.home_tab_statistics, Icons.Outlined.BarChart, Screen.Statistics),
                                        Triple(R.string.recycle_bin, Icons.Rounded.Delete, Screen.RecycleBin),
                                        Triple(R.string.gallery, Icons.Rounded.Photo, Screen.Gallery),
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

                    // 5. 标签胶囊卡片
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

                    item { Spacer(Modifier.height(16.dp)) }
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
    val count: Int?,
    val page: Int,
)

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
            3 -> ExplorePage(navHostController = navController)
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
