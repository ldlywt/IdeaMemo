package com.ldlywt.note.ui.page.router

import android.annotation.SuppressLint
import android.util.Log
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.navigation.NavDestination.Companion.hasRoute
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
import com.ldlywt.note.ui.page.data.SyncSettingsPage
import com.ldlywt.note.ui.page.input.MemoInputPage
import com.ldlywt.note.ui.page.input.MemoPreviewPage
import com.ldlywt.note.ui.page.main.MainScreen
import com.ldlywt.note.ui.page.search.SearchPage
import com.ldlywt.note.ui.page.settings.AiChatPage
import com.ldlywt.note.ui.page.settings.AiChatListPage
import com.ldlywt.note.ui.page.settings.AiFeaturePage
import com.ldlywt.note.ui.page.settings.AiInsightPage
import com.ldlywt.note.ui.page.settings.AiSettingsPage
import com.ldlywt.note.ui.page.settings.AiSummaryPage
import com.ldlywt.note.ui.page.settings.AiTagOrganizePage
import com.ldlywt.note.ui.page.settings.AiYearLetterPage
import com.ldlywt.note.ui.page.settings.CampfirePage
import com.ldlywt.note.ui.page.settings.DonatePage
import com.ldlywt.note.ui.page.settings.ProPage
import com.ldlywt.note.ui.page.settings.ShareRecommendPage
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
import com.moriafly.salt.ui.SaltColors
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.UnstableSaltApi
import com.moriafly.salt.ui.darkSaltColors
import com.moriafly.salt.ui.lightSaltColors
import com.moriafly.salt.ui.saltConfigs

fun NavHostController.debouncedPopBackStack() {
    val currentRoute = this.currentBackStackEntry?.destination?.route
    val previousRoute = this.previousBackStackEntry?.destination?.route

    if (currentRoute != null && previousRoute != null) {
        this.popBackStack()
    } else {
        Log.w("Navigation", "Attempted to pop empty back stack")
    }
}

@SuppressLint("UnrememberedMutableState")
@OptIn(UnstableSaltApi::class)
@Composable
fun App() {
    val navController = rememberNavController()
    val themeModeState by SettingsPreferences.themeMode.collectAsState(SettingsPreferences.ThemeMode.SYSTEM)
    val accentColor by SettingsPreferences.accentColor.collectAsState(AccentColor.GREEN)
    val styleTheme by SettingsPreferences.styleTheme.collectAsState(StyleTheme.DEFAULT)
    val fontScalePercent by SettingsPreferences.fontScale.collectAsState(100)
    val systemDark by SettingsPreferences.systemDark.collectAsState()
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
        SaltColors(
            highlight = palette.primary,
            text = styleColors.text,
            subText = styleColors.subText,
            background = styleColors.background,
            subBackground = styleColors.subBackground,
            popup = styleColors.popup,
            stroke = styleColors.stroke,
        )
    } else if (darkTheme) {
        darkSaltColors(highlight = palette.primary)
    } else {
        lightSaltColors(highlight = palette.primary)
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
        SaltTheme(
            colors = colors,
            configs = saltConfigs(isDarkTheme = darkTheme),
        ) {
            NavHostContainer(navController = navController)
        }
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
            MainScreen(navController = navController)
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
        composable<Screen.SyncSettings> {
            SyncSettingsPage(navController = navController)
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

        composable<Screen.AiYearLetter> {
            AiYearLetterPage(navController = navController)
        }

        composable<Screen.AiChatList> {
            AiChatListPage(navController = navController)
        }

        composable<Screen.AiSettings> {
            AiSettingsPage(navController = navController)
        }

        composable<Screen.AiInsight> {
            AiInsightPage(navController = navController)
        }

        composable<Screen.AiFeature> { navBackStackEntry ->
            val args = navBackStackEntry.toRoute<Screen.AiFeature>()
            AiFeaturePage(navController = navController, feature = args.feature)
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

        composable<Screen.ProPage> {
            ProPage(navController = navController)
        }

        composable<Screen.CampfirePage> {
            CampfirePage(navController = navController)
        }

        composable<Screen.ShareRecommendPage> {
            ShareRecommendPage(navController = navController)
        }

    }
}