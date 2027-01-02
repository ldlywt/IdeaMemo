package com.ldlywt.note.ui.page.router

import android.annotation.SuppressLint
import android.util.Log
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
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
import com.ldlywt.note.ui.motion.LocalNavAnimatedScope
import com.ldlywt.note.ui.motion.LocalReducedMotion
import com.ldlywt.note.ui.motion.LocalSharedTransitionScope
import com.ldlywt.note.ui.motion.Motion
import com.ldlywt.note.ui.motion.MotionFeedbackHost
import com.ldlywt.note.ui.motion.rememberReducedMotion
import com.ldlywt.note.ui.page.LocalMemosViewModel
import com.ldlywt.note.ui.page.PictureDisplayPage
import com.ldlywt.note.ui.page.WelcomePage
import com.ldlywt.note.ui.page.data.DataManagerPage
import com.ldlywt.note.ui.page.data.S3ConfigPage
import com.ldlywt.note.ui.page.data.SyncSettingsPage
import com.ldlywt.note.ui.page.input.MemoInputPage
import com.ldlywt.note.ui.page.input.MemoPreviewPage
import com.ldlywt.note.ui.page.main.MainScreen
import com.ldlywt.note.ui.page.search.SearchPage
import com.ldlywt.note.ui.page.settings.AiAnnualReportPage
import com.ldlywt.note.ui.page.settings.AiChatPage
import com.ldlywt.note.ui.page.settings.AiChatListPage
import com.ldlywt.note.ui.page.settings.AiFeaturePage
import com.ldlywt.note.ui.page.settings.AiImageCardPage
import com.ldlywt.note.ui.page.settings.AiDailyEchoPage
import com.ldlywt.note.ui.page.settings.AiMemoryProfilePage
import com.ldlywt.note.ui.page.settings.AiThemeThreadsPage
import com.ldlywt.note.ui.page.settings.AiTimelineReviewPage
import com.ldlywt.note.ui.page.settings.AiSemanticSearchPage
import com.ldlywt.note.ui.page.settings.AiSkillEditPage
import com.ldlywt.note.ui.page.settings.AiSkillRunPage
import com.ldlywt.note.ui.page.settings.AiSkillStudioPage
import com.ldlywt.note.ui.page.settings.AiInsightPage
import com.ldlywt.note.ui.page.settings.AiSettingsPage
import com.ldlywt.note.ui.page.settings.AiSummaryPage
import com.ldlywt.note.ui.page.settings.AiTagOrganizePage
import com.ldlywt.note.ui.page.settings.AiUsagePage
import com.ldlywt.note.ui.page.settings.AiYearLetterPage
import com.ldlywt.note.ui.page.settings.CampfirePage
import com.ldlywt.note.ui.page.settings.DonatePage
import com.ldlywt.note.ui.page.settings.ProPage
import com.ldlywt.note.ui.page.settings.ShareRecommendPage
import com.ldlywt.note.ui.page.settings.ExplorePage
import com.ldlywt.note.ui.page.settings.GalleryPage
import com.ldlywt.note.ui.page.settings.AboutPage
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
import com.ldlywt.note.ui.theme.AppColorMode
import com.ldlywt.note.ui.theme.AppTheme
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.ui.theme.LocalAppTheme
import com.ldlywt.note.ui.theme.LocalThemeTokens
import com.ldlywt.note.ui.theme.themeTokensFor
import com.ldlywt.note.utils.SettingsPreferences
import com.ldlywt.note.utils.lunchMain
import kotlinx.coroutines.launch
import com.moriafly.salt.ui.SaltColors
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.UnstableSaltApi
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
    val resolved by SettingsPreferences.resolvedTheme.collectAsState(
        SettingsPreferences.ResolvedTheme(
            AppTheme.WARM_ORANGE, AppColorMode.SYSTEM, dark = false,
            themeTokensFor(AppTheme.WARM_ORANGE, dark = false),
        )
    )
    val appTheme = resolved.theme
    val fontScalePercent by SettingsPreferences.fontScale.collectAsState(100)
    val currentDensity = LocalDensity.current

    // 五个主题色 × 深浅模式：只换颜色令牌，极简图标与圆角不变，见 AppTheme.kt
    val tokens = resolved.tokens
    val darkTheme = resolved.dark
    val targetPalette = tokens.palette
    // 设置/主题：全局颜色 300ms 平滑过渡，换主题像换衣服不像刷新
    val colorSpec = tween<androidx.compose.ui.graphics.Color>(
        Motion.Search, easing = Motion.StandardEasing
    )
    val palette = targetPalette.copy(
        primary = animateColorAsState(targetPalette.primary, colorSpec, label = "palettePrimary").value,
        strong = animateColorAsState(targetPalette.strong, colorSpec, label = "paletteStrong").value,
        muted = animateColorAsState(targetPalette.muted, colorSpec, label = "paletteMuted").value,
        soft = animateColorAsState(targetPalette.soft, colorSpec, label = "paletteSoft").value,
        track = animateColorAsState(targetPalette.track, colorSpec, label = "paletteTrack").value,
        heat = targetPalette.heat.mapIndexed { index, color ->
            animateColorAsState(color, colorSpec, label = "paletteHeat$index").value
        },
        onStrong = animateColorAsState(targetPalette.onStrong, colorSpec, label = "paletteOnStrong").value,
    )
    val colors = SaltColors(
        highlight = palette.primary,
        text = tokens.base.text,
        subText = tokens.base.subText,
        background = tokens.base.background,
        subBackground = tokens.base.surface,
        popup = tokens.base.popup,
        stroke = tokens.base.stroke,
    )

    val animatedColors = SaltColors(
        highlight = animateColorAsState(colors.highlight, colorSpec, label = "saltHighlight").value,
        text = animateColorAsState(colors.text, colorSpec, label = "saltText").value,
        subText = animateColorAsState(colors.subText, colorSpec, label = "saltSubText").value,
        background = animateColorAsState(colors.background, colorSpec, label = "saltBackground").value,
        subBackground = animateColorAsState(colors.subBackground, colorSpec, label = "saltSubBackground").value,
        popup = animateColorAsState(colors.popup, colorSpec, label = "saltPopup").value,
        stroke = animateColorAsState(colors.stroke, colorSpec, label = "saltStroke").value,
    )

    val scaledDensity = Density(
        density = currentDensity.density,
        fontScale = currentDensity.fontScale * (fontScalePercent / 100f)
    )

    CompositionLocalProvider(
        LocalReducedMotion provides rememberReducedMotion(),
        LocalRootNavController provides navController,
        LocalDensity provides scaledDensity,
        LocalAppPalette provides palette,
        LocalAppTheme provides appTheme,
        LocalThemeTokens provides tokens,
    ) {
        SaltTheme(
            colors = animatedColors,
            configs = saltConfigs(isDarkTheme = darkTheme),
        ) {
            NavHostContainer(navController = navController)
        }
    }
}

val LocalRootNavController = compositionLocalOf<NavHostController> { error("Not find") }

// ---- 全局页面转场（动效设计：常规 280ms / 页面·共享 420ms） ----

/**
 * 页面进入：交叉淡入 + 轻上浮（位移为屏高 1/10，transform/opacity），
 * 标准曲线 FastOutSlowIn；详情类页面用 420ms，常规页 280ms。
 * 减弱动效时由系统动画缩放统一降级。
 */
private fun pageEnter(durationMs: Int = Motion.Standard): EnterTransition =
    fadeIn(tween(durationMs, easing = Motion.StandardEasing)) +
        slideInVertically(tween(durationMs, easing = Motion.EaseOut)) { it / 10 }

/** 底页退出：轻微下沉淡出，让新页「长」上来而不是硬切。 */
private fun pageExit(durationMs: Int = Motion.Standard): ExitTransition =
    fadeOut(tween(durationMs, easing = Motion.ExitEasing)) +
        slideOutVertically(tween(durationMs, easing = Motion.ExitEasing)) { it / 14 }

/** 返回时底页重新浮现。 */
private fun pagePopEnter(durationMs: Int = Motion.Standard): EnterTransition =
    fadeIn(tween(durationMs, easing = Motion.StandardEasing)) +
        slideInVertically(tween(durationMs, easing = Motion.EaseOut)) { it / 14 }

/** 页面退出（返回）：向下滑走 + 淡出，退场曲线 LinearOutSlowIn 不回头。 */
private fun pagePopExit(durationMs: Int = Motion.Standard): ExitTransition =
    fadeOut(tween(durationMs, easing = Motion.ExitEasing)) +
        slideOutVertically(tween(durationMs, easing = Motion.ExitEasing)) { it / 10 }

@OptIn(ExperimentalComposeUiApi::class, ExperimentalSharedTransitionApi::class)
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

    val memosViewModel = LocalMemosViewModel.current
    val feedbackScope = androidx.compose.runtime.rememberCoroutineScope()
    Box(modifier = Modifier.fillMaxSize()) {
    // 卡片 → 详情共享元素作用域（420ms，见 Motion.sharedNoteBounds）
    SharedTransitionLayout {
    CompositionLocalProvider(LocalSharedTransitionScope provides this) {
    NavHost(
        navController,
        startDestination = if (firstLaunch == true) Screen.Welcome else Screen.Main,
        // 全局页面转场（动效设计）：常规页 280ms 交叉淡入+轻上浮，
        // 详情/编辑/图片页在各自路由上覆盖为 420ms 页面档。
        enterTransition = { pageEnter() },
        exitTransition = { pageExit() },
        popEnterTransition = { pagePopEnter() },
        popExitTransition = { pagePopExit() },
    ) {
        composable<Screen.Welcome> {
            WelcomePage(onAgree = {
                // 全新安装走完引导：先写三条海边旅行示例笔记，再进首页
                com.ldlywt.note.utils.FirstTimeManager.seedFromWelcome()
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

        // 返回首页（含 AI tab）时底页静止浮现：不淡入、不上浮，
        // 子页自身的退场动画保留，避免 AI 页返回时整页渐隐重播
        composable<Screen.Main>(
            popEnterTransition = { EnterTransition.None },
        ) {
            CompositionLocalProvider(LocalNavAnimatedScope provides this) {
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
        composable<Screen.SyncSettings> {
            SyncSettingsPage(navController = navController)
        }
        composable<Screen.Statistics> {
            StatisticsPage(navController = navController)
        }
        composable<Screen.About> {
            AboutPage(navController = navController)
        }
        composable<Screen.RecycleBin> {
            RecycleBinPage(navController = navController)
        }

        composable<Screen.AiSummary>(
            popEnterTransition = { EnterTransition.None },
        ) {
            AiSummaryPage(navController = navController)
        }

        composable<Screen.AiTagOrganize> {
            AiTagOrganizePage(navController = navController)
        }

        composable<Screen.AiAnnualReport> {
            AiAnnualReportPage(navController = navController)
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

        composable<Screen.AiUsage> {
            AiUsagePage(navController = navController)
        }

        composable<Screen.AiInsight> {
            AiInsightPage(navController = navController)
        }

        composable<Screen.AiThemeThreads> {
            AiThemeThreadsPage(navController = navController)
        }

        composable<Screen.AiTimelineReview> {
            AiTimelineReviewPage(navController = navController)
        }

        composable<Screen.AiMemoryProfile> {
            AiMemoryProfilePage(navController = navController)
        }

        composable<Screen.AiDailyEcho> {
            AiDailyEchoPage(navController = navController)
        }

        composable<Screen.AiSkillStudio> {
            AiSkillStudioPage(navController = navController)
        }

        composable<Screen.AiSkillEdit> { navBackStackEntry ->
            val args = navBackStackEntry.toRoute<Screen.AiSkillEdit>()
            AiSkillEditPage(navController = navController, skillId = args.skillId)
        }

        composable<Screen.AiSkillRun> { navBackStackEntry ->
            val args = navBackStackEntry.toRoute<Screen.AiSkillRun>()
            AiSkillRunPage(navController = navController, skillId = args.skillId)
        }

        composable<Screen.AiSemanticSearch> {
            AiSemanticSearchPage(navController = navController)
        }

        composable<Screen.AiImageCard> { navBackStackEntry ->
            val args = navBackStackEntry.toRoute<Screen.AiImageCard>()
            AiImageCardPage(navController = navController, noteId = args.noteId)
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

        composable<Screen.PictureDisplay>(
            enterTransition = { pageEnter(Motion.Viewer) },
            exitTransition = { pageExit(Motion.Viewer) },
            popEnterTransition = { pagePopEnter(Motion.Viewer) },
            popExitTransition = { pagePopExit(Motion.Viewer) },
        ) { navBackStackEntry ->
            val args = navBackStackEntry.toRoute<Screen.PictureDisplay>()
            PictureDisplayPage(pathList = args.pathList, curIndex = args.curIndex, timestamps = args.timestamps, navController = navController)
        }

        composable<Screen.InputDetail>(
            enterTransition = { pageEnter(Motion.Page) },
            exitTransition = { pageExit(Motion.Page) },
            popEnterTransition = { pagePopEnter(Motion.Page) },
            popExitTransition = { pagePopExit(Motion.Page) },
        ) { navBackStackEntry ->
            val args = navBackStackEntry.toRoute<Screen.InputDetail>()
            MemoInputPage(args.id)
        }

        composable<Screen.MemoPreview>(
            enterTransition = { pageEnter(Motion.Page) },
            exitTransition = { pageExit(Motion.Page) },
            popEnterTransition = { pagePopEnter(Motion.Page) },
            popExitTransition = { pagePopExit(Motion.Page) },
        ) { navBackStackEntry ->
            val args = navBackStackEntry.toRoute<Screen.MemoPreview>()
            CompositionLocalProvider(LocalNavAnimatedScope provides this) {
                MemoPreviewPage(args.id, highlight = args.highlight)
            }
        }

        composable<Screen.Share>(
            enterTransition = { pageEnter(Motion.Page) },
            exitTransition = { pageExit(Motion.Page) },
            popEnterTransition = { pagePopEnter(Motion.Page) },
            popExitTransition = { pagePopExit(Motion.Page) },
        ) { navBackStackEntry ->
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
    }
    // 全局 Toast / 删除撤销条宿主（底部浮起，统一弹簧规格）
    MotionFeedbackHost(
        onUndoRestore = { notes ->
            feedbackScope.launch {
                notes.forEach { memosViewModel.restoreNote(it) }
            }
        }
    )
    }
}
