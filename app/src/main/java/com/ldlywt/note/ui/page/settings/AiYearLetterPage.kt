package com.ldlywt.note.ui.page.settings

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.ai.AiInsightViewModel
import com.ldlywt.note.ai.YearLetter
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
import com.ldlywt.note.ui.motion.Motion
import com.ldlywt.note.ui.motion.MotionEnterKind
import com.ldlywt.note.ui.motion.motionEnter
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.ldlywt.note.utils.toast
import com.moriafly.salt.ui.SaltTheme
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class LetterPhase { IDLE, LOADING, OPENING, OPEN, ERROR }

/**
 * 「写给过去一年自己的一封信」独立页：生成时信封浮动等待，生成完封口翻开、
 * 信纸升起展开成可上下滑动的信纸；可分享整封信长图（带 IdeaMemo 标志）、
 * 存为笔记、重新写。整个功能仍在薪火计划内（AiProGate）。
 */
@Composable
fun AiYearLetterPage(navController: NavHostController) {
    AiProGate(navController = navController) {
        AiYearLetterContent(navController = navController)
    }
}

@Composable
private fun AiYearLetterContent(navController: NavHostController) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val viewModel: AiInsightViewModel = hiltViewModel()
    val state by viewModel.uiState.collectAsState()
    var phase by remember { mutableStateOf(LetterPhase.IDLE) }
    var sharing by remember { mutableStateOf(false) }
    val openProgress = remember { Animatable(0f) }
    val title = stringResource(R.string.ai_year_letter_title)
    val slogan = stringResource(R.string.share_image_slogan)
    val basisText = state.yearLetter?.let {
        stringResource(R.string.ai_year_letter_basis, it.monthCount, it.sampledCount, it.totalCount)
    }.orEmpty()
    val savedText = stringResource(R.string.ai_chat_saved_note)
    val saveFailedText = stringResource(R.string.ai_chat_save_failed)
    val shareFailedText = stringResource(R.string.ai_year_letter_share_failed)

    // 设计交互：进页先展示信封，点「生成这封信」才生成；离开取消未完成请求

    DisposableEffect(Unit) {
        onDispose { viewModel.clearYearLetter() }
    }
    // 生成完：信封开启 -> 信纸展开；失败进错误态；重新写回信封等待
    LaunchedEffect(state.yearLetterLoading, state.yearLetter, state.yearLetterError) {
        when {
            state.yearLetterLoading -> {
                phase = LetterPhase.LOADING
                openProgress.snapTo(0f)
            }
            state.yearLetter != null &&
                (phase == LetterPhase.LOADING || phase == LetterPhase.IDLE) -> {
                phase = LetterPhase.OPENING
                // 信件仪式总长 2.8s：浮现→封印破→封盖翻起→信纸升起展开
                openProgress.animateTo(1f, tween(durationMillis = Motion.LetterReveal, easing = FastOutSlowInEasing))
                phase = LetterPhase.OPEN
            }
            state.yearLetterError != null -> phase = LetterPhase.ERROR
        }
    }

    fun shareLetter() {
        val letter = state.yearLetter ?: return
        if (sharing) return
        sharing = true
        scope.launch {
            val uri = withContext(Dispatchers.IO) {
                runCatching {
                    val bitmap = renderLetterBitmap(
                        context = context,
                        title = title,
                        slogan = slogan,
                        basis = basisText,
                        body = letter.text,
                        accent = palette.primary,
                    )
                    val dir = File(context.cacheDir, "shared_images").apply { mkdirs() }
                    val file = File(dir, "IdeaMemo-letter-${System.currentTimeMillis()}.png")
                    FileOutputStream(file).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                    FileProvider.getUriForFile(context, context.packageName + ".provider", file)
                }.getOrNull()
            }
            sharing = false
            if (uri != null) {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/*"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, title)
                    putExtra(Intent.EXTRA_TEXT, "$title\n\n${cleanLetterText(letter.text)}\n\n— IdeaMemo · $slogan")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, context.getString(R.string.share)))
            } else {
                // 长图渲染失败兜底：分享整封信文本 + IdeaMemo 标志行
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, title)
                    putExtra(Intent.EXTRA_TEXT, "$title\n\n${cleanLetterText(letter.text)}\n\n— IdeaMemo · $slogan")
                }
                runCatching {
                    context.startActivity(Intent.createChooser(intent, context.getString(R.string.share)))
                }.onFailure { toast(shareFailedText) }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SaltTheme.colors.background),
    ) {
        // 顶栏置顶（设计 .d-head：46dp 白圆返回 + 标题/副标题），不随信纸滑动
        AiDesignTopBar(
            navController = navController,
            title = title,
            subtitle = stringResource(R.string.ai_year_letter_desc),
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                // 仪式动画点任意处跳过
                .clickable(enabled = phase == LetterPhase.OPENING) {
                    scope.launch {
                        openProgress.snapTo(1f)
                        phase = LetterPhase.OPEN
                    }
                }
        ) {
            when (phase) {
                LetterPhase.IDLE -> EnvelopeScene(
                    opening = false,
                    openProgress = 0f,
                    accent = AiDesign.orange,
                    soft = aiPeach2(),
                    title = stringResource(R.string.ai_letter_idle_desc),
                    subtitle = "",
                    still = true,
                )
                LetterPhase.LOADING, LetterPhase.OPENING -> EnvelopeScene(
                    opening = phase == LetterPhase.OPENING,
                    openProgress = openProgress.value,
                    accent = AiDesign.orange,
                    soft = aiPeach2(),
                    title = stringResource(R.string.ai_year_letter_loading),
                    subtitle = "",
                )
                LetterPhase.ERROR -> EnvelopeScene(
                    opening = false,
                    openProgress = 0f,
                    accent = SaltTheme.colors.subText,
                    soft = palette.soft,
                    title = state.yearLetterError.orEmpty(),
                    subtitle = stringResource(R.string.ai_year_letter_subtitle),
                    still = true,
                )
                LetterPhase.OPEN -> state.yearLetter?.let { letter ->
                    LetterPaper(
                        letter = letter,
                        title = title,
                        slogan = slogan,
                        basis = basisText,
                    )
                }
            }
        }

        // 底部操作区（设计：橙色主按钮 + 蜜桃次按钮纵向排布）
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 18.dp),
        ) {
            when (phase) {
                LetterPhase.IDLE -> AiDesignPrimaryButton(
                    text = stringResource(R.string.ai_letter_generate),
                    onClick = viewModel::generateYearLetter,
                )
                LetterPhase.OPEN -> {
                    AiDesignPrimaryButton(
                        text = stringResource(R.string.ai_year_letter_share),
                        enabled = !sharing,
                        onClick = ::shareLetter,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    AiDesignGhostButton(
                        text = stringResource(
                            if (state.yearLetterSaved) R.string.ai_year_letter_saved
                            else R.string.ai_year_letter_save,
                        ),
                        enabled = !state.yearLetterSaved,
                    ) {
                        viewModel.saveYearLetter { saved ->
                            toast(if (saved) savedText else saveFailedText)
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.ai_year_letter_again),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AiDesign.orange,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .clip(RoundedCornerShape(99.dp))
                            .clickable(onClick = viewModel::generateYearLetter)
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                    )
                }
                LetterPhase.ERROR -> AiDesignPrimaryButton(
                    text = stringResource(R.string.ai_random_insight_retry),
                    onClick = viewModel::generateYearLetter,
                )
                else -> Text(
                    text = stringResource(R.string.ai_year_letter_wait_hint),
                    fontSize = 12.sp,
                    color = SaltTheme.colors.subText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                )
            }
        }
    }
}

/**
 * 信封场景：生成中上下浮动 + 轻微摇摆、火漆呼吸、省略号跳动；
 * 开启时封口绕顶边翻开（rotationX），信纸从信封里升起并放大，
 * 信封随之淡出下沉，随后切到可滚动信纸页。
 */
@Composable
private fun EnvelopeScene(
    opening: Boolean,
    openProgress: Float,
    accent: Color,
    soft: Color,
    title: String,
    subtitle: String,
    still: Boolean = false,
) {
    val transition = rememberInfiniteTransition(label = "envelope")
    val bob by transition.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bob",
    )
    val sway by transition.animateFloat(
        initialValue = -1.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "sway",
    )
    val sealPulse by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "seal",
    )
    var dots by remember { mutableStateOf(0) }
    LaunchedEffect(opening, still) {
        if (!opening && !still) {
            while (true) {
                delay(450)
                dots = (dots + 1) % 4
            }
        }
    }
    val flapProgress = (openProgress / 0.45f).coerceIn(0f, 1f)
    val paperProgress = ((openProgress - 0.3f) / 0.7f).coerceIn(0f, 1f)
    val envelopeAlpha = 1f - ((openProgress - 0.55f) / 0.45f).coerceIn(0f, 1f)

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = 260.dp, height = 240.dp)
                .offset(y = if (still || opening) 0.dp else bob.dp)
                .rotate(if (still || opening) 0f else sway),
            contentAlignment = Alignment.Center,
        ) {
            // 光晕
            Box(
                modifier = Modifier
                    .size(210.dp)
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(soft, Color.Transparent))),
            )
            // 升起的信纸（在信封口上方）
            if (paperProgress > 0f) {
                Column(
                    modifier = Modifier
                        .width((200 + 64 * paperProgress).dp)
                        .height((120 + 150 * paperProgress).dp)
                        .offset(y = (-30 - 46 * paperProgress).dp)
                        .alpha(paperProgress)
                        .shadow(10.dp, RoundedCornerShape(8.dp))
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFFFFBF2))
                        .padding(18.dp),
                ) {
                    repeat(6) { i ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(if (i == 5) 0.55f else 1f)
                                .height(7.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(accent.copy(alpha = 0.22f)),
                        )
                        Spacer(modifier = Modifier.height(13.dp))
                    }
                }
            }
            // 信封本体
            Box(
                modifier = Modifier
                    .width(190.dp)
                    .height(132.dp)
                    .offset(y = (26 + 34 * paperProgress).dp)
                    .alpha(envelopeAlpha),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val body = lerp(Color.White, accent, 0.10f)
                    val fold = lerp(Color.White, accent, 0.22f)
                    val edge = accent.copy(alpha = 0.45f)
                    // 本体
                    drawRoundRect(color = body, cornerRadius = androidx.compose.ui.geometry.CornerRadius(14f, 14f))
                    // 左右下折页
                    drawPath(
                        path = Path().apply {
                            moveTo(0f, 0f); lineTo(w * 0.52f, h * 0.58f); lineTo(0f, h); close()
                        },
                        color = fold,
                    )
                    drawPath(
                        path = Path().apply {
                            moveTo(w, 0f); lineTo(w * 0.48f, h * 0.58f); lineTo(w, h); close()
                        },
                        color = fold,
                    )
                    drawPath(
                        path = Path().apply {
                            moveTo(0f, h); lineTo(w * 0.5f, h * 0.42f); lineTo(w, h); close()
                        },
                        color = lerp(Color.White, accent, 0.16f),
                    )
                    drawRoundRect(
                        color = edge,
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(14f, 14f),
                        style = Stroke(width = 2f),
                    )
                    drawLine(edge, Offset(0f, 0f), Offset(w * 0.5f, h * 0.56f), strokeWidth = 2f)
                    drawLine(edge, Offset(w, 0f), Offset(w * 0.5f, h * 0.56f), strokeWidth = 2f)
                }
                // 封口：绕顶边翻开
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(74.dp)
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(0.5f, 0f)
                            rotationX = -172f * flapProgress
                            cameraDistance = 14f * density
                            alpha = if (flapProgress > 0.55f) 0.35f else 1f
                        },
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        drawPath(
                            path = Path().apply {
                                moveTo(0f, 0f); lineTo(w, 0f); lineTo(w * 0.5f, h); close()
                            },
                            color = lerp(Color.White, accent, 0.30f),
                        )
                        drawLine(
                            accent.copy(alpha = 0.5f),
                            Offset(0f, 0f), Offset(w * 0.5f, h), strokeWidth = 2f,
                        )
                        drawLine(
                            accent.copy(alpha = 0.5f),
                            Offset(w, 0f), Offset(w * 0.5f, h), strokeWidth = 2f,
                        )
                    }
                }
                // 火漆：主题色圆章 + 灯泡标志，生成中呼吸，开启时随封口淡出
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = 58.dp)
                        .size(40.dp)
                        .graphicsLayer {
                            val s = if (still) 1f else sealPulse
                            scaleX = s
                            scaleY = s
                            alpha = 1f - flapProgress
                        }
                        .shadow(6.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Brush.radialGradient(listOf(lerp(accent, Color.White, 0.25f), accent))),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "信",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(28.dp))
        Text(
            text = title + if (!opening && !still) "·".repeat(dots) else "",
            fontSize = 14.5.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.SemiBold,
            color = SaltTheme.colors.text,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = subtitle,
            fontSize = 13.sp,
            color = SaltTheme.colors.subText,
            textAlign = TextAlign.Center,
        )
    }
}

/** 展开后的信纸（设计 .letter-paper）：暖纸渐变、圆角 8/8/26/26、称呼 + 正文 + 落款。 */
@Composable
private fun LetterPaper(
    letter: YearLetter,
    title: String,
    slogan: String,
    basis: String,
) {
    val isDark = LocalAppPalette.current.isDark
    val ink = if (isDark) Color(0xFFE8DCC8) else Color(0xFF4D4438)
    val dateText = remember {
        java.text.SimpleDateFormat("yyyy 年 M 月 d 日", java.util.Locale.getDefault())
            .format(System.currentTimeMillis())
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 18.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    14.dp,
                    RoundedCornerShape(
                        topStart = 8.dp, topEnd = 8.dp,
                        bottomStart = 26.dp, bottomEnd = 26.dp,
                    ),
                    clip = false,
                )
                .clip(
                    RoundedCornerShape(
                        topStart = 8.dp, topEnd = 8.dp,
                        bottomStart = 26.dp, bottomEnd = 26.dp,
                    ),
                )
                .background(
                    if (isDark) {
                        Brush.verticalGradient(listOf(Color(0xFF33291C), Color(0xFF2A2115)))
                    } else {
                        Brush.verticalGradient(listOf(Color(0xFFFFFDF8), Color(0xFFFDF6EA)))
                    },
                )
                .padding(horizontal = 22.dp, vertical = 26.dp),
        ) {
            Text(
                text = stringResource(R.string.ai_letter_dear),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = ink,
            )
            Spacer(modifier = Modifier.height(14.dp))
            cleanLetterText(letter.text)
                .split(Regex("""\n\s*\n"""))
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .forEachIndexed { index, paragraph ->
                    if (index > 0) Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        modifier = Modifier.motionEnter(
                            index = index,
                            kind = MotionEnterKind.Up,
                            durationMs = Motion.Card,
                            staggerStepMs = 120,
                        ),
                        text = paragraph,
                        fontSize = 15.sp,
                        lineHeight = 30.sp,
                        color = ink,
                    )
                }
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = stringResource(R.string.ai_letter_sign) + "\n" + dateText,
                fontSize = 13.5.sp,
                lineHeight = 20.sp,
                color = AiDesign.letterSub,
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (basis.isNotBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = basis,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = SaltTheme.colors.subText,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

/** 去掉信件里的 Markdown 记号，信纸/分享都只呈现干净正文。 */
private fun cleanLetterText(raw: String): String = raw
    .lineSequence()
    .joinToString("\n") { line ->
        line.trim()
            .removePrefix("###").removePrefix("##").removePrefix("#")
            .removePrefix(">").trim()
            .replace("**", "").replace("__", "")
    }
    .trim()

/**
 * 把整封信渲染成长图：顶部应用图标 + IdeaMemo 标志、标题、正文、依据、落款。
 * 正文再长也整封在一张图里（高度上限防 OOM，超长按上限截断绘制）。
 */
private fun renderLetterBitmap(
    context: Context,
    title: String,
    slogan: String,
    basis: String,
    body: String,
    accent: Color,
): Bitmap {
    val width = 1080
    val padding = 84
    val contentWidth = width - padding * 2
    val paperColor = android.graphics.Color.rgb(255, 251, 242)
    val inkColor = android.graphics.Color.rgb(58, 46, 34)
    val softInk = android.graphics.Color.argb(150, 58, 46, 34)

    val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkColor
        textSize = 56f
        typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }
    val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkColor
        textSize = 43f
        typeface = Typeface.SERIF
    }
    val smallPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = softInk
        textSize = 32f
    }
    fun layout(text: String, paint: TextPaint, spacing: Float): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, contentWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(0f, spacing)
            .setIncludePad(false)
            .build()

    val titleLayout = layout(title, titlePaint, 1.25f)
    val bodyLayout = layout(cleanLetterText(body), bodyPaint, 1.65f)
    val basisLayout = if (basis.isBlank()) null else layout(basis, smallPaint, 1.4f)

    val headerHeight = 150
    val footerHeight = 130
    val totalHeight = (padding + headerHeight + 36 + titleLayout.height + 54 +
        bodyLayout.height + 64 + (basisLayout?.height ?: 0) + footerHeight + padding)
        .coerceAtMost(16000)
    val bitmap = Bitmap.createBitmap(width, totalHeight, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    canvas.drawColor(paperColor)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    var y = padding.toFloat()
    // IdeaMemo 标志：应用图标 + 名称 + 标语
    runCatching {
        val icon = context.packageManager.getApplicationIcon(context.packageName)
        icon.setBounds(padding, y.toInt(), padding + 108, y.toInt() + 108)
        icon.draw(canvas)
    }.onFailure {
        paint.color = accent.toArgb()
        canvas.drawRoundRect(
            RectF(padding.toFloat(), y, padding + 108f, y + 108f), 28f, 28f, paint,
        )
    }
    paint.color = inkColor
    paint.textSize = 48f
    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    canvas.drawText("IdeaMemo", padding + 136f, y + 52f, paint)
    paint.color = softInk
    paint.textSize = 32f
    paint.typeface = Typeface.DEFAULT
    canvas.drawText(slogan, padding + 136f, y + 100f, paint)
    y += headerHeight + 36

    canvas.save()
    canvas.translate(padding.toFloat(), y)
    titleLayout.draw(canvas)
    canvas.restore()
    y += titleLayout.height + 30
    paint.color = accent.toArgb()
    canvas.drawRoundRect(RectF(padding.toFloat(), y, padding + 120f, y + 8f), 4f, 4f, paint)
    y += 54

    canvas.save()
    canvas.translate(padding.toFloat(), y)
    bodyLayout.draw(canvas)
    canvas.restore()
    y += bodyLayout.height + 64

    basisLayout?.let {
        canvas.save()
        canvas.translate(padding.toFloat(), y)
        it.draw(canvas)
        canvas.restore()
        y += it.height
    }

    // 落款
    val footerY = totalHeight - padding - 20f
    paint.color = accent.toArgb()
    canvas.drawCircle(width / 2f - 190f, footerY - 11f, 9f, paint)
    paint.color = softInk
    paint.textSize = 32f
    paint.textAlign = Paint.Align.CENTER
    canvas.drawText("By IdeaMemo · $slogan", width / 2f + 16f, footerY, paint)
    return bitmap
}
