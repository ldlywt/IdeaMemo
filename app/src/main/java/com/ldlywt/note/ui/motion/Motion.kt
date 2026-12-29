package com.ldlywt.note.ui.motion

import android.provider.Settings
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/**
 * IdeaMemo 全局动效语言（设计空间 ideamemo-quan-ju-dong-xiao-she-ji）。
 *
 * 四档时长：微反馈 120 / 常规过渡 280 / 页面·共享元素 420 / 仪式 ≤2.8s；
 * 中间规格（220/260/300/320/350/380/400/450/460/500/600/800/900）全部收在这里，
 * 任何页面不许自创时长。错峰每张 55ms、最多 8 张，之后同批出现。
 * 曲线：标准 FastOutSlowIn、退场 LinearOutSlowIn、弹性 spring ζ=0.72；
 * 设计稿演示曲线 cubic-bezier(.22,1,.36,1) 与回弹 cubic-bezier(.34,1.56,.64,1)
 * 分别对应 [Motion.EaseOut] 与弹簧过冲。
 */
object Motion {
    // 时长 token（ms）
    const val Micro = 120
    const val Chip = 220
    const val Panel = 260
    const val Standard = 280
    const val Search = 300
    const val Tab = 320
    const val Sheet = 320
    const val Viewer = 350
    const val Delete = 350
    const val Bubble = 380
    const val Drawer = 380
    const val AlphaIndex = 400
    const val Page = 420
    const val Card = 420
    const val Merge = 450
    const val HubCard = 460
    const val Flip = 500
    const val Ball = 500
    const val Share = 500
    const val Reunion = 600
    const val Count = 800
    const val Heat = 900
    const val Welcome = 1200
    const val InsightReveal = 2400
    const val LetterReveal = 2800

    /** 错峰间隔与上限：每张差 55ms，最多错 8 张。 */
    const val StaggerMs = 55
    const val StaggerMax = 8

    /** 按压缩放。 */
    const val PressScale = 0.97f

    /** 设计稿演示曲线 cubic-bezier(.22,1,.36,1)。 */
    val EaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

    /** 标准曲线。 */
    val StandardEasing = FastOutSlowInEasing

    /** 退场曲线：干脆利落不回头。 */
    val ExitEasing = LinearOutSlowInEasing

    // 弹簧 token（stiffness / dampingRatio ζ）
    /** 卡片 / 气泡入场：380 · ζ0.72，带一点过冲。 */
    fun <T> cardSpring() = spring<T>(dampingRatio = 0.72f, stiffness = 380f)

    /** Tab 胶囊滑动：500 · ζ0.80。 */
    fun <T> tabSpring() = spring<T>(dampingRatio = 0.80f, stiffness = 500f)

    /** 抽屉 / 底栏弹出：300 · ζ0.86，不过冲太多。 */
    fun <T> sheetSpring() = spring<T>(dampingRatio = 0.86f, stiffness = 300f)

    /** 图片查看器回弹：ζ0.80。 */
    fun <T> viewerSpring() = spring<T>(dampingRatio = 0.80f, stiffness = 380f)

    fun staggerDelay(index: Int, stepMs: Int = StaggerMs): Long =
        (index.coerceIn(0, StaggerMax - 1) * stepMs).toLong()
}

/** 系统「减弱动效 / 动画缩放关闭」时为 true，全部动效降级为淡入。 */
val LocalReducedMotion = compositionLocalOf { false }

@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            val resolver = context.contentResolver
            val animator = Settings.Global.getFloat(
                resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f
            )
            val transition = Settings.Global.getFloat(
                resolver, Settings.Global.TRANSITION_ANIMATION_SCALE, 1f
            )
            animator == 0f || transition == 0f
        }.getOrDefault(false)
    }
}

/** 入场形态，与设计稿演示类一一对应：up / pop / left / fade / hero / bubble。 */
enum class MotionEnterKind { Up, Pop, Left, Fade, Hero, Bubble, Heat }

/**
 * 统一入场：按设计稿规格做位移 / 缩放 / 透明度。
 * - Up：translateY 26dp → 0，opacity 0 → 1（a-up）
 * - Pop：scale 0.72 → 1 弹性过冲，opacity 0 → 1（a-pop）
 * - Left：translateX -42dp → 0，opacity 0 → 1（a-left，抽屉行）
 * - Fade：opacity 0 → 1（a-fade）
 * - Hero：scale 0.86→1 + translateY 30dp→0，opacity 0.4→1（详情头图 heroZoom）
 * - Bubble：从输入框上方弹起落位，scale 0.92→1 + translateY 28dp→0，锚点右下
 *
 * [index] 决定错峰（35ms/张、最多 8 张）；[enabled]=false 时直接落位，
 * 供列表滚动区使用（滚动中不播入场，只在首屏 / 筛选后播）。
 * 减弱动效时全部降级为 120ms 淡入。
 */
@Composable
fun Modifier.motionEnter(
    index: Int = 0,
    kind: MotionEnterKind = MotionEnterKind.Up,
    durationMs: Int = Motion.Card,
    delayMs: Long = 0L,
    staggerStepMs: Int = Motion.StaggerMs,
    enabled: Boolean = true,
): Modifier {
    val reduced = LocalReducedMotion.current
    // 用 Animatable 并在 enabled 翻转时 snapTo 起点：旧写法 animateFloatAsState
    // 会先把 progress 从 1 动画回 0、再动画到 1，入场等于播两遍（抽屉抖两下）。
    val progressAnim = remember { Animatable(if (enabled) 0f else 1f) }
    LaunchedEffect(enabled, index, delayMs, staggerStepMs, durationMs, kind, reduced) {
        if (!enabled) {
            progressAnim.snapTo(1f)
        } else {
            progressAnim.snapTo(0f)
            val wait = delayMs + if (reduced) 0L else Motion.staggerDelay(index, staggerStepMs)
            if (wait > 0) delay(wait)
            progressAnim.animateTo(
                targetValue = 1f,
                animationSpec = when {
                    reduced -> tween(Motion.Micro, easing = Motion.StandardEasing)
                    kind == MotionEnterKind.Pop || kind == MotionEnterKind.Bubble ||
                        kind == MotionEnterKind.Heat ->
                        Motion.cardSpring()
                    else -> tween(durationMs, easing = Motion.EaseOut)
                },
            )
        }
    }
    val progress = progressAnim.value
    val density = LocalDensity.current
    if (!enabled) return this
    return this.graphicsLayer {
        val p = progress
        alpha = when {
            reduced -> p.coerceIn(0f, 1f)
            kind == MotionEnterKind.Hero -> (0.4f + 0.6f * p).coerceIn(0f, 1f)
            else -> p.coerceIn(0f, 1f)
        }
        if (!reduced) {
            val remain = 1f - p
            when (kind) {
                MotionEnterKind.Up ->
                    translationY = with(density) { 26.dp.toPx() } * remain
                MotionEnterKind.Left ->
                    translationX = with(density) { (-42).dp.toPx() } * remain
                MotionEnterKind.Pop -> {
                    val s = 0.72f + 0.28f * p
                    scaleX = s; scaleY = s
                }
                MotionEnterKind.Hero -> {
                    val s = 0.86f + 0.14f * p
                    scaleX = s; scaleY = s
                    translationY = with(density) { 30.dp.toPx() } * remain
                }
                MotionEnterKind.Bubble -> {
                    val s = 0.92f + 0.08f * p
                    scaleX = s; scaleY = s
                    translationY = with(density) { 28.dp.toPx() } * remain
                    transformOrigin = TransformOrigin(1f, 1f)
                }
                MotionEnterKind.Heat -> {
                    // 热力图格子点亮：scale 0.2 → 1 弹性过冲（heatPop）
                    val s = 0.2f + 0.8f * p
                    scaleX = s; scaleY = s
                }
                MotionEnterKind.Fade -> Unit
            }
        }
    }
}

/** 按压缩放 0.96 · 120ms（手指有回音）。 */
@Composable
fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = Motion.PressScale,
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val reduced = LocalReducedMotion.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduced) pressedScale else 1f,
        animationSpec = tween(Motion.Micro, easing = Motion.StandardEasing),
        label = "pressScale",
    )
    return this.graphicsLayer { scaleX = scale; scaleY = scale }
}

/** 震动分级：发送 / 收藏轻震，删除中震。 */
class MotionHaptics(private val view: android.view.View) {
    fun light() = view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    fun medium() = view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
    fun longPress() = view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
}

@Composable
fun rememberMotionHaptics(): MotionHaptics {
    val view = LocalView.current
    return remember(view) { MotionHaptics(view) }
}

/**
 * 带按压缩放（+可选轻震）的点击。全局可点卡片 / chip / 图标按钮统一走这里，
 * 保证 0.96 · 120ms 规格一致。
 */
@Composable
fun Modifier.motionClickable(
    haptic: Boolean = false,
    pressedScale: Float = Motion.PressScale,
    onClick: () -> Unit,
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val haptics = rememberMotionHaptics()
    return this
        .pressScale(interactionSource, pressedScale)
        .clickable(interactionSource = interactionSource, indication = null) {
            if (haptic) haptics.light()
            onClick()
        }
}

/** AnimatedVisibility 统一规格：上浮淡入（常规 280ms / 页面 420ms）。 */
fun motionEnterTransition(durationMs: Int = Motion.Standard): EnterTransition =
    fadeIn(tween(durationMs, easing = Motion.StandardEasing)) +
        slideInVertically(tween(durationMs, easing = Motion.EaseOut)) { it / 6 }

fun motionExitTransition(durationMs: Int = Motion.Standard): ExitTransition =
    fadeOut(tween(durationMs, easing = Motion.ExitEasing)) +
        slideOutVertically(tween(durationMs, easing = Motion.ExitEasing)) { it / 6 }

/** 底栏 / 弹窗升起：弹簧 ζ0.86 + 遮罩淡入由调用方配合。 */
fun sheetEnterTransition(): EnterTransition =
    fadeIn(tween(Motion.Sheet, easing = Motion.StandardEasing)) +
        slideInVertically(Motion.sheetSpring()) { it }

fun sheetExitTransition(): ExitTransition =
    fadeOut(tween(Motion.Sheet, easing = Motion.ExitEasing)) +
        slideOutVertically(tween(Motion.Sheet, easing = Motion.ExitEasing)) { it }

/** Tab 内容交叉淡入 + 轻横移（方向随 Tab 顺序）。 */
fun tabEnterTransition(forward: Boolean): EnterTransition =
    fadeIn(tween(Motion.Tab, easing = Motion.StandardEasing)) +
        slideInHorizontally(tween(Motion.Tab, easing = Motion.EaseOut)) {
            if (forward) it / 10 else -it / 10
        }

fun tabExitTransition(forward: Boolean): ExitTransition =
    fadeOut(tween(Motion.Tab, easing = Motion.ExitEasing)) +
        slideOutHorizontally(tween(Motion.Tab, easing = Motion.ExitEasing)) {
            if (forward) -it / 10 else it / 10
        }

/** 弹窗缩放淡入（未保存确认等）：scale 0.92 → 1 弹簧 + 淡入。 */
fun dialogEnterTransition(): EnterTransition =
    fadeIn(tween(Motion.Sheet, easing = Motion.StandardEasing)) +
        scaleIn(Motion.sheetSpring(), initialScale = 0.92f)

fun dialogExitTransition(): ExitTransition =
    fadeOut(tween(Motion.Standard, easing = Motion.ExitEasing)) +
        scaleOut(tween(Motion.Standard, easing = Motion.ExitEasing), targetScale = 0.94f)

/** 统计大数字滚动计数 800ms。 */
@Composable
fun AnimatedCountText(
    value: Int,
    modifier: Modifier = Modifier,
    color: Color,
    fontSize: TextUnit = 28.sp,
    fontWeight: FontWeight = FontWeight.Bold,
    fontFamily: androidx.compose.ui.text.font.FontFamily? = null,
    format: (Int) -> String = { "%,d".format(it) },
) {
    val reduced = LocalReducedMotion.current
    val animated by animateIntAsState(
        targetValue = value,
        animationSpec = if (reduced) tween(0)
        else tween(Motion.Count, easing = Motion.EaseOut),
        label = "animatedCount",
    )
    Text(
        text = format(animated),
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        maxLines = 1,
        softWrap = false,
    )
}

/**
 * 真实进度条：进度跟随真实进度动画到目标值（280ms），不倒退由调用方保证
 * 单调递增传入；[progress] 为 null 时为不确定微光扫过。
 */
@Composable
fun MotionProgressBar(
    progress: Float?,
    modifier: Modifier = Modifier,
    trackColor: Color,
    fillColor: Color,
    height: Dp = 6.dp,
) {
    val reduced = LocalReducedMotion.current
    val animated by animateFloatAsState(
        targetValue = (progress ?: 0f).coerceIn(0f, 1f),
        animationSpec = tween(if (reduced) 0 else Motion.Standard, easing = Motion.EaseOut),
        label = "motionProgress",
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(6.dp))
            .background(trackColor)
    ) {
        if (progress != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animated)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(6.dp))
                    .background(fillColor)
            )
        } else {
            val transition = rememberInfiniteTransition(label = "progressShimmer")
            val offset by transition.animateFloat(
                initialValue = -0.4f,
                targetValue = 1.4f,
                animationSpec = infiniteRepeatable(
                    tween(1200, easing = LinearEasing), RepeatMode.Restart
                ),
                label = "progressShimmerOffset",
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent, fillColor, Color.Transparent
                            ),
                            startX = offset * 600f - 240f,
                            endX = offset * 600f,
                        )
                    )
            )
        }
    }
}

/** 骨架屏微光块（shimmer 1.3s 线性循环，减弱动效时静止）。 */
@Composable
fun SkeletonBlock(
    modifier: Modifier = Modifier,
    baseColor: Color,
    highlightColor: Color,
    corner: Dp = 8.dp,
) {
    val reduced = LocalReducedMotion.current
    val transition = rememberInfiniteTransition(label = "skeleton")
    val offset by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(1300, easing = LinearEasing), RepeatMode.Restart
        ),
        label = "skeletonOffset",
    )
    val brush = if (reduced) {
        Brush.horizontalGradient(listOf(baseColor, baseColor))
    } else {
        Brush.horizontalGradient(
            colors = listOf(baseColor, highlightColor, baseColor),
            startX = (offset * 2f - 1f) * 500f,
            endX = (offset * 2f) * 500f,
        )
    }
    Box(modifier = modifier.clip(RoundedCornerShape(corner)).background(brush))
}

/** 空状态插画轻浮：上下 6dp、2.4s 往返，克制循环。 */
@Composable
fun Modifier.gentleFloat(amplitudeDp: Float = 6f): Modifier {
    val reduced = LocalReducedMotion.current
    if (reduced) return this
    val transition = rememberInfiniteTransition(label = "gentleFloat")
    val offset by transition.animateFloat(
        initialValue = 0f,
        targetValue = -amplitudeDp,
        animationSpec = infiniteRepeatable(
            tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse
        ),
        label = "gentleFloatOffset",
    )
    val density = LocalDensity.current
    return this.graphicsLayer {
        translationY = with(density) { offset.dp.toPx() }
    }
}

/** 呼吸光晕：scale 1↔1.04、alpha 呼吸（洞察卡 / 今天光点 / 引导按钮）。 */
@Composable
fun Modifier.breathing(scaleTo: Float = 1.04f, periodMs: Int = 2600): Modifier {
    val reduced = LocalReducedMotion.current
    if (reduced) return this
    val transition = rememberInfiniteTransition(label = "breathing")
    val scale by transition.animateFloat(
        initialValue = 1f,
        targetValue = scaleTo,
        animationSpec = infiniteRepeatable(
            tween(periodMs, easing = FastOutSlowInEasing), RepeatMode.Reverse
        ),
        label = "breathingScale",
    )
    return this.graphicsLayer { scaleX = scale; scaleY = scale }
}

/** 完成对勾弹跳：pop 入场（scale 0.72 弹性过冲）。 */
@Composable
fun CheckPop(
    modifier: Modifier = Modifier,
    containerColor: Color,
    contentColor: Color = Color.White,
    size: Dp = 56.dp,
) {
    Box(
        modifier = modifier
            .motionEnter(kind = MotionEnterKind.Pop, durationMs = Motion.Sheet)
            .size(size)
            .clip(CircleShape)
            .background(containerColor),
        contentAlignment = androidx.compose.ui.Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(size * 0.55f),
        )
    }
}

/**
 * 搜索关键词高亮逐个亮起：每个命中处背景 alpha 依次浮现（300ms，间隔 80ms）。
 */
@Composable
fun MotionHighlightedText(
    text: String,
    query: String,
    modifier: Modifier = Modifier,
    color: Color,
    highlightColor: Color,
    fontSize: TextUnit = 15.sp,
    fontWeight: FontWeight = FontWeight.Normal,
    maxLines: Int = Int.MAX_VALUE,
) {
    val reduced = LocalReducedMotion.current
    var lit by remember(text, query) { mutableStateOf(reduced) }
    LaunchedEffect(text, query) {
        if (!lit) {
            delay(60)
            lit = true
        }
    }
    val alpha by animateFloatAsState(
        targetValue = if (lit) 1f else 0f,
        animationSpec = tween(Motion.Search, easing = Motion.StandardEasing),
        label = "highlightAlpha",
    )
    val annotated = remember(text, query, alpha, highlightColor, color) {
        buildAnnotatedString {
            if (query.isBlank()) {
                append(text)
            } else {
                var start = 0
                while (true) {
                    val hit = text.indexOf(query, start, ignoreCase = true)
                    if (hit < 0) {
                        append(text.substring(start))
                        break
                    }
                    append(text.substring(start, hit))
                    withStyle(
                        SpanStyle(
                            background = highlightColor.copy(alpha = 0.35f * alpha),
                            color = color,
                            fontWeight = FontWeight.SemiBold,
                        )
                    ) { append(text.substring(hit, hit + query.length)) }
                    start = hit + query.length
                }
            }
        }
    }
    Text(
        text = annotated,
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        maxLines = maxLines,
    )
}

/** 翻牌进度修饰：rotationY 0→180 的前半程（随机漫步揭晓用）。 */
@Composable
fun Modifier.flipY(progress: Float): Modifier {
    val density = LocalDensity.current
    return this.graphicsLayer {
        rotationY = progress * 180f
        cameraDistance = 12f * density.density
        alpha = if (progress > 0.5f) 0f else 1f
    }
}

/** 翻牌入场：rotationY -90°→0 + 淡入（随机漫步/欢迎示例卡/分享落版）。 */
@Composable
fun Modifier.flipYEnter(durationMs: Int = Motion.Flip, delayMs: Long = 0L): Modifier {
    val reduced = LocalReducedMotion.current
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (delayMs > 0) kotlinx.coroutines.delay(delayMs)
        started = true
    }
    val progress by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(
            if (reduced) Motion.Micro else durationMs, easing = Motion.EaseOut
        ),
        label = "flipYEnter",
    )
    val density = LocalDensity.current
    return this.graphicsLayer {
        rotationY = if (reduced) 0f else -90f * (1f - progress)
        alpha = progress
        cameraDistance = 12f * density.density
    }
}

/** 信封图标轻晃：rotationZ -3°↔3° 缓慢往返，暗示可拆。 */
@Composable
fun Modifier.gentleSway(degrees: Float = 3f, periodMs: Int = 2200): Modifier {
    val reduced = LocalReducedMotion.current
    if (reduced) return this
    val transition = rememberInfiniteTransition(label = "gentleSway")
    val rotation by transition.animateFloat(
        initialValue = -degrees,
        targetValue = degrees,
        animationSpec = infiniteRepeatable(
            tween(periodMs, easing = FastOutSlowInEasing), RepeatMode.Reverse
        ),
        label = "gentleSwayRotation",
    )
    return this.graphicsLayer { rotationZ = rotation }
}

/** 共享元素作用域（导航根部提供）；为空时卡片退化为普通转场。 */
@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

/** 当前导航目的地的作用域（Main / 详情路由提供）。 */
val LocalNavAnimatedScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/**
 * 卡片 → 详情共享元素：卡面 bounds 420ms 标准曲线长成详情页，返回逆向缩回。
 * 无图卡片同样共享卡面（兜底规格）。
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedNoteBounds(noteId: Long): Modifier {
    val sharedScope = LocalSharedTransitionScope.current ?: return this
    val animatedScope = LocalNavAnimatedScope.current ?: return this
    return with(sharedScope) {
        this@sharedNoteBounds.sharedBounds(
            rememberSharedContentState(key = "note-card-$noteId"),
            animatedVisibilityScope = animatedScope,
            boundsTransform = { _, _ ->
                tween(Motion.Page, easing = Motion.StandardEasing)
            },
            resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
        )
    }
}

/** 笔记列表骨架屏：卡片形微光块错峰浮现（首屏加载）。 */
@Composable
fun NoteListSkeleton(
    modifier: Modifier = Modifier,
    baseColor: Color,
    highlightColor: Color,
    cardColor: Color,
) {
    androidx.compose.foundation.layout.Column(
        modifier = modifier,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
    ) {
        repeat(4) { index ->
            androidx.compose.foundation.layout.Column(
                modifier = Modifier
                    .motionEnter(index = index, kind = MotionEnterKind.Up, durationMs = Motion.Standard)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(cardColor)
                    .padding(18.dp),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
            ) {
                SkeletonBlock(
                    modifier = Modifier.fillMaxWidth(0.55f).height(18.dp),
                    baseColor = baseColor,
                    highlightColor = highlightColor,
                )
                SkeletonBlock(
                    modifier = Modifier.fillMaxWidth(0.9f).height(14.dp),
                    baseColor = baseColor,
                    highlightColor = highlightColor,
                )
                SkeletonBlock(
                    modifier = Modifier.fillMaxWidth(0.4f).height(14.dp),
                    baseColor = baseColor,
                    highlightColor = highlightColor,
                )
            }
        }
    }
}
