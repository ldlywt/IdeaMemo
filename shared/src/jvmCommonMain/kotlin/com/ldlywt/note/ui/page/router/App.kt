package com.ldlywt.note.ui.page.router


import com.ldlywt.note.ui.theme.AppColors
import com.ldlywt.note.ui.theme.AppTheme
import com.ldlywt.note.ui.theme.darkAppColors
import com.ldlywt.note.ui.theme.lightAppColors

import com.ldlywt.note.platform.logWarn
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ldlywt.note.platform.DesktopShortcut
import com.ldlywt.note.platform.DesktopShortcutBus
import com.ldlywt.note.platform.ToastBus
import com.ldlywt.note.platform.isDesktop
import com.ldlywt.note.state.NoteState
import com.ldlywt.note.ui.page.LocalMemosState
import com.ldlywt.note.ui.page.LocalMemosViewModel
import com.ldlywt.note.ui.page.LocalTags
import com.ldlywt.note.ui.page.NoteViewModel
import kotlinx.coroutines.Dispatchers
import org.koin.compose.viewmodel.koinViewModel
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.ldlywt.note.ui.page.PictureDisplayPage
import com.ldlywt.note.ui.page.WelcomePage
import com.ldlywt.note.ui.page.data.DataManagerPage
import com.ldlywt.note.ui.page.data.S3ConfigPage
import com.ldlywt.note.ui.page.input.MemoInputPage
import com.ldlywt.note.ui.page.input.MemoPreviewPage
import com.ldlywt.note.ui.page.main.MainScreen
import com.ldlywt.note.ui.page.search.SearchPage
import com.ldlywt.note.ui.page.settings.AiChatPage
import com.ldlywt.note.ui.page.settings.AiSummaryPage
import com.ldlywt.note.ui.page.settings.AiTagOrganizePage
import com.ldlywt.note.ui.page.settings.DonatePage
import com.ldlywt.note.ui.page.settings.ExplorePage
import com.ldlywt.note.ui.page.settings.GalleryPage
import com.ldlywt.note.ui.page.settings.MoreInfoPage
import com.ldlywt.note.ui.page.settings.RecycleBinPage
import com.ldlywt.note.ui.page.settings.StatisticsPage
import com.ldlywt.note.ui.page.share.AiShareHolder
import com.ldlywt.note.ui.page.share.ShareDraftHolder
import com.ldlywt.note.ui.page.share.SharePage
import com.ldlywt.note.ui.page.tag.DateRangePage
import com.ldlywt.note.ui.page.tag.LocationDetailPage
import com.ldlywt.note.ui.page.tag.TagDetailPage
import com.ldlywt.note.ui.page.tag.TagListPage
import com.ldlywt.note.ui.page.tag.YearDetailPage
import com.ldlywt.note.ui.theme.AccentColor
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.ui.theme.LocalStyleTheme
import com.ldlywt.note.ui.theme.StyleTheme
import com.ldlywt.note.ui.theme.paletteFor
import com.ldlywt.note.ui.theme.styleColorsFor
import com.ldlywt.note.utils.SettingsPreferences
import com.ldlywt.note.utils.lunchMain

fun NavHostController.debouncedPopBackStack() {
    val currentRoute = this.currentBackStackEntry?.destination?.route
    val previousRoute = this.previousBackStackEntry?.destination?.route

    if (currentRoute != null && previousRoute != null) {
        this.popBackStack()
    } else {
        logWarn("Navigation", "Attempted to pop empty back stack")
    }
}

/**
 * 应用根布局。Android 走默认 [mainContent] = null 的原移动路径（MainScreen）；
 * 桌面入口传入独立 DesktopShell（shared jvmMain，Android 不编译该文件），
 * 主题 / 状态注入 / 二级页面导航 / Toast 仍共用本文件，不复制。
 */
@Composable
fun App(
    mainContent: (@Composable (NavHostController) -> Unit)? = null,
) {
    val navController = rememberNavController()
    val themeModeState by SettingsPreferences.themeMode.collectAsState(SettingsPreferences.ThemeMode.SYSTEM)
    val accentColor by SettingsPreferences.accentColor.collectAsState(AccentColor.GREEN)
    val styleTheme by SettingsPreferences.styleTheme.collectAsState(StyleTheme.DEFAULT)
    val fontScalePercent by SettingsPreferences.fontScale.collectAsState(100)
    val systemDarkFlow by SettingsPreferences.systemDark.collectAsState()
    // Android 系统深色由 Application 监听 uiMode 写入 Flow（兼容国产 ROM）；
    // 桌面无此监听，改用 Compose 的系统深色探测。
    val composeSystemDark = isSystemInDarkTheme()
    val systemDark = if (isDesktop) composeSystemDark else systemDarkFlow
    val currentDensity = LocalDensity.current

    // 风格主题自带固定背景与深浅设定；DEFAULT 走原有「深浅模式 + 强调色」管线
    val styleColors = styleColorsFor(styleTheme)
    val darkTheme = styleColors?.palette?.isDark ?: when (themeModeState) {
        SettingsPreferences.ThemeMode.SYSTEM -> systemDark
        SettingsPreferences.ThemeMode.DARK -> true
        else -> false
    }

    val palette = styleColors?.palette ?: paletteFor(accentColor, darkTheme)
    val colors = if (styleColors != null) {
        AppColors(
            highlight = palette.primary,
            text = styleColors.text,
            subText = styleColors.subText,
            background = styleColors.background,
            subBackground = styleColors.subBackground,
            popup = styleColors.popup,
            stroke = styleColors.stroke,
            onHighlight = palette.onStrong,
        )
    } else if (darkTheme) {
        darkAppColors(highlight = palette.primary)
    } else {
        lightAppColors(highlight = palette.primary)
    }

    val scaledDensity = Density(
        density = currentDensity.density,
        fontScale = currentDensity.fontScale * (fontScalePercent / 100f)
    )

    CompositionLocalProvider(
        LocalRootNavController provides navController,
        LocalDensity provides scaledDensity,
        LocalAppPalette provides palette,
        LocalStyleTheme provides styleTheme,
    ) {
        // 阶段 4：SaltTheme -> shared AppTheme（语义令牌 + Material3 映射）
        AppTheme(colors = colors, isDarkTheme = darkTheme) {
            SettingsProvider {
                Box(modifier = Modifier.fillMaxSize()) {
                    NavHostContainer(navController = navController, mainContent = mainContent)
                    // 桌面 Toast 走 Snackbar 总线（Android 直接系统 Toast，不进总线）
                    // 桌面 Esc 返回上一页（在主页时无上一页则忽略）
                    LaunchedEffect(navController) {
                        DesktopShortcutBus.events.collect { shortcut ->
                            if (shortcut == DesktopShortcut.ESCAPE) {
                                navController.debouncedPopBackStack()
                            }
                        }
                    }
                    val snackbarHostState = remember { SnackbarHostState() }
                    LaunchedEffect(snackbarHostState) {
                        ToastBus.messages.collect { message ->
                            snackbarHostState.showSnackbar(message)
                        }
                    }
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 24.dp)
                    )
                }
            }
        }
    }
}

/**
 * 全局笔记状态注入（原 MainActivity.SettingsProvider，阶段 5 迁入 shared，
 * Android 与桌面共用同一 NoteViewModel/状态/标签流）。
 */
@Composable
fun SettingsProvider(
    noteViewModel: NoteViewModel = koinViewModel(),
    content: @Composable () -> Unit
) {
    val state: NoteState by noteViewModel.state.collectAsState(Dispatchers.IO)
    val tags by noteViewModel.tags.collectAsState(Dispatchers.IO)

    CompositionLocalProvider(
        LocalMemosViewModel provides noteViewModel,
        LocalMemosState provides state,
        LocalTags provides tags,
    ) {
        content()
    }
}

val LocalRootNavController = compositionLocalOf<NavHostController> { error("Not find") }

// ---- 全局页面转场（详情弹出式） ----

/** 模态转场时长（毫秒）。 */
private const val MODAL_MS = 280
/** 转场缓动曲线：标准缓出。 */
private val EASE = androidx.compose.animation.core.FastOutSlowInEasing

/** 页面进入：从底部整屏上滑。 */
private fun modalEnter(): EnterTransition =
    slideInVertically(tween(MODAL_MS, easing = EASE)) { it }

/** 页面退出（返回）：向下滑走。 */
private fun modalExit(): ExitTransition =
    slideOutVertically(tween(MODAL_MS, easing = EASE)) { it }

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun NavHostContainer(
    navController: NavHostController,
    mainContent: (@Composable (NavHostController) -> Unit)? = null,
) {
    val firstLaunch by SettingsPreferences.firstLaunch.collectAsState(null)
    if (firstLaunch == null) return

    val pendingShareDraft by ShareDraftHolder.pending.collectAsState()

    // 从系统分享进入时，如果当前不在首页（例如停留在详情页），先回到首页；
    // 输入框的预填由 MainScreen / ChatInputDialog 完成。
    LaunchedEffect(pendingShareDraft, firstLaunch) {
        if (pendingShareDraft.isNullOrBlank() || firstLaunch != false) return@LaunchedEffect
        val destination = navController.currentBackStackEntry?.destination ?: return@LaunchedEffect
        if (destination.hasRoute<Screen.Welcome>()) return@LaunchedEffect
        if (!destination.hasRoute<Screen.Main>()) {
            navController.navigate(Screen.Main) {
                popUpTo(navController.graph.id) { inclusive = true }
            }
        }
    }

    NavHost(
        navController,
        startDestination = if (firstLaunch == true) Screen.Welcome else Screen.Main,
        // 全局页面转场：全部统一为「详情页弹出」效果 ——
        // 新页从底部 280ms 上滑盖上来，底页原地不动；返回时当前页下滑关闭、底页露出。
        enterTransition = { modalEnter() },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { modalExit() },
    ) {
        composable<Screen.Welcome> {
            WelcomePage(onAgree = {
                lunchMain {
                    SettingsPreferences.changeFirstLaunch(false)
                    navController.navigate(Screen.Main) {
                        popUpTo(Screen.Welcome) { inclusive = true }
                    }
                }
            })
        }
        composable<Screen.Explore> {
            ExplorePage(navHostController = navController)
        }
        composable<Screen.TagList> {
            TagListPage(navController = navController)
        }

        composable<Screen.Main> {
            // 桌面注入 DesktopShell 三栏骨架；Android 为 null，走原 MainScreen
            if (mainContent != null) {
                mainContent(navController)
            } else {
                MainScreen(navController = navController)
            }
        }

        composable<Screen.RandomWalk> {
            ExplorePage(navHostController = navController)
        }
        composable<Screen.Gallery> {
            GalleryPage(navHostController = navController)
        }
        composable<Screen.Search> {
            SearchPage(navController = navController)
        }
        composable<Screen.DataManager> {
            DataManagerPage(navController = navController)
        }
        composable<Screen.S3Config> {
            S3ConfigPage(navController = navController)
        }
        composable<Screen.Statistics> {
            StatisticsPage(navController = navController)
        }
        composable<Screen.MoreInfo> {
            MoreInfoPage(navController = navController)
        }
        composable<Screen.RecycleBin> {
            RecycleBinPage(navController = navController)
        }

        composable<Screen.AiSummary> {
            AiSummaryPage(navController = navController)
        }

        composable<Screen.AiTagOrganize> {
            AiTagOrganizePage(navController = navController)
        }

        composable<Screen.AiChat> { navBackStackEntry ->
            val args = navBackStackEntry.toRoute<Screen.AiChat>()
            AiChatPage(
                navController = navController,
                sessionId = args.sessionId,
                initialPrompt = args.initialPrompt,
                newChat = args.newChat,
                rangeName = args.rangeName,
                tag = args.tag,
                pinnedNoteIds = args.pinnedNoteIds,
                pinnedOnly = args.pinnedOnly,
                showPresets = args.showPresets,
            )
        }

        composable<Screen.TagDetail> { navBackStackEntry ->
            val args = navBackStackEntry.toRoute<Screen.TagDetail>()
            TagDetailPage(tag = args.tag, navController = navController)
        }

        composable<Screen.YearDetail> { navBackStackEntry ->
            val args = navBackStackEntry.toRoute<Screen.YearDetail>()
            YearDetailPage(year = args.year, navController = navController)
        }

        composable<Screen.DateRangePage> { navBackStackEntry ->
            val args = navBackStackEntry.toRoute<Screen.DateRangePage>()
            DateRangePage(startTime = args.startTime, endTime = args.endTime, navController = navController)
        }

        composable<Screen.LocationDetail> { navBackStackEntry ->
            val args = navBackStackEntry.toRoute<Screen.LocationDetail>()
            LocationDetailPage(location = args.location, navController = navController)
        }

        composable<Screen.PictureDisplay> { navBackStackEntry ->
            val args = navBackStackEntry.toRoute<Screen.PictureDisplay>()
            PictureDisplayPage(pathList = args.pathList, curIndex = args.curIndex, timestamps = args.timestamps, navController = navController)
        }

        composable<Screen.InputDetail> { navBackStackEntry ->
            val args = navBackStackEntry.toRoute<Screen.InputDetail>()
            MemoInputPage(args.id)
        }

        composable<Screen.MemoPreview> { navBackStackEntry ->
            val args = navBackStackEntry.toRoute<Screen.MemoPreview>()
            MemoPreviewPage(args.id)
        }

        composable<Screen.Share> { navBackStackEntry ->
            val args = navBackStackEntry.toRoute<Screen.Share>()
            SharePage(args.id, navController)
        }

        composable<Screen.ShareAi> {
            val aiContent by AiShareHolder.pending.collectAsState()
            SharePage(noteId = -1L, navController = navController, aiContent = aiContent)
        }

        composable<Screen.DonatePage> {
            DonatePage(navController = navController)
        }

    }
}