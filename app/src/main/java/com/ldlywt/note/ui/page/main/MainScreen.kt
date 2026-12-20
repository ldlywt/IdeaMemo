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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Photo
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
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
import com.ldlywt.note.component.ConfirmDialog
import com.ldlywt.note.ui.page.home.AllNotePage
import com.ldlywt.note.ui.page.home.CalenderPage
import com.ldlywt.note.ui.page.router.NO_TAG_KEY
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.page.share.ShareDraftHolder
import com.ldlywt.note.ui.page.settings.HeatContent
import com.ldlywt.note.ui.page.settings.SettingsHeadLayout
import com.ldlywt.note.ui.page.settings.SettingsPage
import com.ldlywt.note.ui.page.tag.TagListPage
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.str
import com.moriafly.salt.ui.SaltTheme
import kotlinx.coroutines.launch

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
                modifier = Modifier.width(drawerWidth),
                drawerContainerColor = SaltTheme.colors.background,
                drawerContentColor = SaltTheme.colors.text
            ) {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    item { Spacer(Modifier.height(24.dp)) }

                    // IdeaMemo Pro 入口挪到侧边栏最上面，做成带背景的圆角卡片
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(SaltTheme.colors.subBackground)
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    scope.launch {
                                        drawerState.close()
                                        navController.navigate(Screen.DonatePage)
                                    }
                                }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = SaltTheme.colors.highlight,
                                modifier = Modifier.size(30.dp)
                            )
                            Spacer(Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.pro_title),
                                    fontSize = 16.sp,
                                    color = SaltTheme.colors.text
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.pro_subtitle),
                                    fontSize = 12.sp,
                                    color = SaltTheme.colors.subText
                                )
                            }
                        }
                    }
                    item { Spacer(Modifier.height(12.dp)) }

                    item { SettingsHeadLayout() }
                    item { Spacer(Modifier.height(12.dp)) }
                    item { HeatContent() }
                    item { Spacer(Modifier.height(12.dp)) }

                    // 第一个主入口
                    item {
                        DrawerNavDestination(
                            destination = destinations[0],
                            selected = destinations[0].route == currentDestination,
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                currentDestination = destinations[0].route
                                scope.launch {
                                    pagerState.scrollToPage(0)
                                    drawerState.close()
                                }
                            },
                        )
                    }

                    // AI 入口固定在侧边栏第二个位置，仅 Plus 激活后显示
                    if (proActivated) {
                        item {
                            DrawerLinkItem(
                                title = stringResource(R.string.ai_summary),
                                icon = Icons.Outlined.AutoAwesome,
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    scope.launch {
                                        drawerState.close()
                                        navController.navigate(Screen.AiSummary)
                                    }
                                },
                            )
                        }
                    }

                    // 其余主入口，pager 页面从 1 开始
                    itemsIndexed(destinations.drop(1)) { offset, destination ->
                        val index = offset + 1
                        DrawerNavDestination(
                            destination = destination,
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

                    item { Spacer(Modifier.height(12.dp)) }

                    val extraItems = listOf(
                        Triple(R.string.random_walk, Icons.Outlined.Explore, Screen.RandomWalk),
                        Triple(R.string.gallery, Icons.Outlined.Photo, Screen.Gallery),
                        Triple(R.string.statistics, Icons.Outlined.BarChart, Screen.Statistics),
                        Triple(R.string.recycle_bin, Icons.Outlined.DeleteOutline, Screen.RecycleBin)
                    )

                    items(extraItems) { (titleRes, icon, screen) ->
                        DrawerLinkItem(
                            title = titleRes.str,
                            icon = icon,
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                scope.launch {
                                    drawerState.close()
                                    navController.navigate(screen)
                                }
                            },
                        )
                    }

                    item { Spacer(Modifier.height(8.dp)) }

                    // 标签 / 二级标签（flomo 风格）放在侧边栏最下面，点击进入标签详情页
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

                    item { Spacer(Modifier.height(24.dp)) }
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
            unselectedIconColor = SaltTheme.colors.text,
            unselectedTextColor = SaltTheme.colors.text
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
        label = { Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = SaltTheme.colors.text) },
        selected = false,
        onClick = onClick,
        icon = { Icon(imageVector = icon, contentDescription = null) },
        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
        shape = RoundedCornerShape(4.dp),
        colors = NavigationDrawerItemDefaults.colors(
            unselectedContainerColor = Color.Transparent,
            unselectedIconColor = SaltTheme.colors.text,
            unselectedTextColor = SaltTheme.colors.text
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
