package com.ldlywt.note.ui.page.router

import android.annotation.SuppressLint
import android.os.Build
import android.util.Log
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.ldlywt.note.component.GlassBackdrop
import com.ldlywt.note.component.GlassOffsetSpring
import com.ldlywt.note.component.GlassSpring
import com.ldlywt.note.ui.page.PictureDisplayPage
import com.ldlywt.note.ui.page.WelcomePage
import com.ldlywt.note.ui.page.data.DataManagerPage
import com.ldlywt.note.ui.page.input.MemoInputPage
import com.ldlywt.note.ui.page.input.MemoPreviewPage
import com.ldlywt.note.ui.page.main.MainScreen
import com.ldlywt.note.ui.page.search.SearchPage
import com.ldlywt.note.ui.page.settings.AiSummaryPage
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
import com.ldlywt.note.utils.SettingsPreferences
import com.ldlywt.note.utils.lunchMain
import com.ldlywt.note.ui.glass.darkGlassColors
import com.ldlywt.note.ui.glass.lightGlassColors
import com.ldlywt.note.ui.glass.glassColorsByColorScheme
import com.ldlywt.note.ui.glass.glassConfigs
import com.ldlywt.note.ui.glass.ProvideGlassTheme
import com.ldlywt.note.ui.glass.rememberGlassQuality
import dev.chrisbanes.haze.HazeState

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
@Composable
fun App() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val themeModeState by SettingsPreferences.themeMode.collectAsState(SettingsPreferences.ThemeMode.SYSTEM)
    val dynamicColor by SettingsPreferences.dynamicColor.collectAsState(false)
    val fontScalePercent by SettingsPreferences.fontScale.collectAsState(100)
    val systemDark by SettingsPreferences.systemDark.collectAsState()
    val currentDensity = LocalDensity.current

    val darkTheme = when (themeModeState) {
        SettingsPreferences.ThemeMode.SYSTEM -> systemDark
        SettingsPreferences.ThemeMode.DARK -> true
        else -> false
    }

    val colors = when (themeModeState) {
        SettingsPreferences.ThemeMode.LIGHT -> if (dynamicColor) if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            glassColorsByColorScheme(dynamicLightColorScheme(context), false)
        } else {
            TODO("VERSION.SDK_INT < S")
        } else lightGlassColors()

        SettingsPreferences.ThemeMode.DARK -> if (dynamicColor) glassColorsByColorScheme(dynamicDarkColorScheme(context), true) else darkGlassColors()

        SettingsPreferences.ThemeMode.SYSTEM -> {
            if (systemDark)
                if (dynamicColor) glassColorsByColorScheme(dynamicDarkColorScheme(context), true) else darkGlassColors()
            else
                if (dynamicColor) glassColorsByColorScheme(dynamicLightColorScheme(context), false) else lightGlassColors()
        }
    }


    // 全局唯一的 Haze 采样源；GlassBackdrop 会把它作为 hazeSource，
    // 顶栏/浮层/弹窗共享同一个 state，避免多层重复采样。
    val hazeState = remember { HazeState() }
    val glassQuality = rememberGlassQuality()

    val scaledDensity = Density(
        density = currentDensity.density,
        fontScale = currentDensity.fontScale * (fontScalePercent / 100f)
    )

    CompositionLocalProvider(
        LocalRootNavController provides navController,
        LocalDensity provides scaledDensity
    ) {
        ProvideGlassTheme(
            colors = colors,
            configs = glassConfigs(isDarkTheme = darkTheme),
            hazeState = hazeState,
            quality = glassQuality,
        ) {
            GlassBackdrop {
                NavHostContainer(navController = navController)
            }
        }
    }
}

val LocalRootNavController = compositionLocalOf<NavHostController> { error("Not find") }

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
        // 物理弹簧驱动的克制位移 + 淡入淡出；navigation-compose 类型安全路由下
        // 不做真正的 SharedTransitionLayout，用 spring 过渡保持一致的连续手感。
        enterTransition = {
            fadeIn(GlassSpring) + slideIntoContainer(
                AnimatedContentTransitionScope.SlideDirection.Start,
                animationSpec = GlassOffsetSpring,
            ) { it / 8 }
        },
        exitTransition = { fadeOut(GlassSpring) },
        popEnterTransition = { fadeIn(GlassSpring) },
        popExitTransition = {
            fadeOut(GlassSpring) + slideOutOfContainer(
                AnimatedContentTransitionScope.SlideDirection.End,
                animationSpec = GlassOffsetSpring,
            ) { it / 8 }
        },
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