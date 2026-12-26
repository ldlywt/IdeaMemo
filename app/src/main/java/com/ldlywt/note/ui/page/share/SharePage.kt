package com.ldlywt.note.ui.page.share

import com.ldlywt.note.ui.page.router.debouncedPopBackStack

import com.ldlywt.note.component.MarkdownText
import com.ldlywt.note.ui.theme.AppTheme

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.DisplayMetrics
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import androidx.navigation.NavHostController
import coil3.BitmapImage
import coil3.SingletonImageLoader
import coil3.request.allowHardware
import coil3.request.bitmapConfig
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import com.ldlywt.note.R
import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.bean.Note
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.component.RYScaffold
import com.ldlywt.note.ui.page.LocalMemosViewModel
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.utils.SettingsPreferences
import com.ldlywt.note.utils.TopicUtils
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.lunchIo
import com.ldlywt.note.utils.lunchMain
import com.ldlywt.note.utils.str
import org.jetbrains.compose.resources.stringResource
import com.ldlywt.note.utils.toTime
import com.ldlywt.note.utils.toast
import com.ldlywt.note.shared.resources.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import org.jetbrains.compose.resources.StringResource

/** 分享长图配色方案 */
private data class SharePalette(
    val background: Color,
    val card: Color,
    val ink: Color,
    val inkSoft: Color,
    val accent: Color,
    val divider: Color,
    val tagBackground: Color,
    val serif: Boolean = false,
    val solidBrand: Boolean = true,
    val brandGlyph: String = "✦"
)

/** 分享长图风格 —— 每种风格使用不同的版式结构；纸张免费，其余为 Pro 专属 */
private enum class ShareStyle(val labelRes: StringResource, val proOnly: Boolean, val palette: SharePalette) {
    PAPER(
        Res.string.share_style_paper,
        false,
        SharePalette(
            background = Color(0xFFF4F1EA),
            card = Color(0xFFFFFFFF),
            ink = Color(0xFF2E2B28),
            inkSoft = Color(0xFF6E6862),
            accent = Color(0xFF3F8F6B),
            divider = Color(0xFFEDE8DE),
            tagBackground = Color(0xFFEFE6D8)
        )
    ),
    POSTER(
        Res.string.share_style_poster,
        true,
        SharePalette(
            background = Color(0xFF141B2D),
            card = Color(0xFF1D2740),
            ink = Color(0xFFF5F2EA),
            inkSoft = Color(0xFF9BA6BF),
            accent = Color(0xFFD9B27C),
            divider = Color(0xFF2E3A52),
            tagBackground = Color(0xFF2A3550),
            serif = true
        )
    ),
    MINIMAL(
        Res.string.share_style_minimal,
        true,
        SharePalette(
            background = Color(0xFFFFFFFF),
            card = Color(0xFFFFFFFF),
            ink = Color(0xFF1C1C1E),
            inkSoft = Color(0xFF8E8E93),
            accent = Color(0xFF2F80ED),
            divider = Color(0xFFE5E5EA),
            tagBackground = Color(0xFFF0F3F8),
            solidBrand = false
        )
    ),
    NIGHT(
        Res.string.share_style_night,
        true,
        SharePalette(
            background = Color(0xFF17181B),
            card = Color(0xFF24262B),
            ink = Color(0xFFF2F3F5),
            inkSoft = Color(0xFF9B9FA8),
            accent = Color(0xFF5AC8B0),
            divider = Color(0xFF35383E),
            tagBackground = Color(0xFF333840)
        )
    ),
    INK(
        Res.string.share_style_ink,
        true,
        SharePalette(
            background = Color(0xFFF3EFE6),
            card = Color(0xFFFCFAF5),
            ink = Color(0xFF1F1B17),
            inkSoft = Color(0xFF7C7468),
            accent = Color(0xFF9C3B2E),
            divider = Color(0xFFDED7C8),
            tagBackground = Color(0xFFECE5D6),
            serif = true,
            brandGlyph = "念"
        )
    );
}

/** 拆分日期，供海报等突出时间的版式使用 */
private data class DateParts(val day: String, val month: String, val year: String, val full: String, val dotted: String)

private fun datePartsOf(timeMillis: Long): DateParts {
    val locale = Locale.getDefault()
    val date = Date(timeMillis)
    val day = SimpleDateFormat("dd", locale).format(date)
    val month = SimpleDateFormat("MM", locale).format(date)
    val year = SimpleDateFormat("yyyy", locale).format(date)
    return DateParts(day, month, year, timeMillis.toTime(), "$year · $month · $day")
}

@ExperimentalComposeUiApi
@Composable
fun SharePage(
    noteId: Long,
    navController: NavHostController,
    aiContent: AiShareHolder.Content? = null,
) {
    val context = LocalContext.current
    val noteViewModel = LocalMemosViewModel.current
    val autoLinkEnabled by SettingsPreferences.autoLinkEnabled.collectAsState(true)

    val noteShowBean = remember { mutableStateOf<NoteShowBean?>(null) }
    val imageBitmaps = remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    val imagesReady = remember { mutableStateOf(false) }
    val captureView = remember { mutableStateOf<View?>(null) }
    val bitmap = remember { mutableStateOf<Bitmap?>(null) }
    val isCapturing = remember { mutableStateOf(false) }
    var shareStyle by remember { mutableStateOf(ShareStyle.PAPER) }
    val scrollState = remember { ScrollState(0) }

    // Pro 专属风格：未开通则直接跳转 Pro 页，不再弹框；已开通则执行动作
    val requireProAllowed: (suspend () -> Unit) -> Unit = { action ->
        lunchIo {
            if (!shareStyle.proOnly || SharedPreferencesUtils.proActivated.first()) {
                action()
            } else {
                lunchMain { navController.navigate(Screen.DonatePage) }
            }
        }
    }

    // 点击风格图标：Pro 专属风格未开通时直接跳 Pro 页，已开通才切换预览
    val selectStyle: (ShareStyle) -> Unit = { style ->
        if (!style.proOnly) {
            shareStyle = style
        } else {
            lunchIo {
                val allowed = SharedPreferencesUtils.proActivated.first()
                lunchMain {
                    if (allowed) shareStyle = style
                    else navController.navigate(Screen.DonatePage)
                }
            }
        }
    }

    // 加载笔记，并在 IO 线程把图片同步解码为软件位图，避免截图时异步竞态。
    // 若传入 AI 摘要文本，则构造一条不落库的「虚拟笔记」，复用同一套长图样式与保存/分享逻辑。
    LaunchedEffect(noteId, aiContent) {
        lunchIo {
            if (aiContent != null) {
                val virtualNote = Note(
                    noteId = -1L,
                    noteTitle = aiContent.title,
                    content = aiContent.markdown,
                    createTime = System.currentTimeMillis(),
                    updateTime = System.currentTimeMillis(),
                )
                val bean = NoteShowBean(note = virtualNote, tagList = emptyList())
                lunchMain {
                    noteShowBean.value = bean
                    imageBitmaps.value = emptyList()
                    imagesReady.value = true
                }
            } else {
                val bean = noteViewModel.getNoteShowBeanById(noteId)
                val paths = bean?.note?.attachments
                    ?.filter { it.type == Attachment.Type.IMAGE }
                    ?.map { it.path }
                    ?: emptyList()
                val bitmaps = paths.mapNotNull { path -> decodeBitmap(context, path) }
                lunchMain {
                    noteShowBean.value = bean
                    imageBitmaps.value = bitmaps
                    imagesReady.value = true
                }
            }
        }
    }

    RYScaffold(
        title = R.string.share.str,
        onBack = { navController.debouncedPopBackStack() },
        actions = {
            IconButton(onClick = {
                requireProAllowed {
                    val bmp = bitmap.value ?: return@requireProAllowed
                    val ok = saveBitmapToGallery(context, bmp)
                    lunchMain {
                        toast(context.getString(if (ok) R.string.save_image_success else R.string.save_image_failed))
                    }
                }
            }) {
                Icon(
                    imageVector = Icons.Outlined.Download,
                    tint = AppTheme.colors.text,
                    contentDescription = R.string.save_image.str
                )
            }
            IconButton(onClick = {
                if (isCapturing.value) return@IconButton
                requireProAllowed {
                    val bmp = bitmap.value ?: captureView.value?.let { captureFullView(it, context) }
                    if (bmp == null) {
                        lunchMain { toast(R.string.share_image_failed.str) }
                        return@requireProAllowed
                    }
                    bitmap.value = bmp
                    val uri = saveBitmapToFile(context, bmp)
                    lunchMain { shareImage(context, uri) }
                }
            }) {
                Icon(
                    imageVector = Icons.Outlined.Share,
                    tint = AppTheme.colors.text,
                    contentDescription = R.string.share.str
                )
            }
        },
        bottomBar = {
            ShareStyleBar(current = shareStyle, onSelect = selectStyle)
        }
    ) {
        Column(modifier = Modifier.verticalScroll(scrollState)) {
            AndroidView(
                modifier = Modifier.fillMaxWidth(),
                factory = { ctx ->
                    ComposeView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        )
                        setContent {
                            val bean = noteShowBean.value
                            val images = imageBitmaps.value
                            val style = shareStyle
                            if (bean != null && imagesReady.value) {
                                ShareCard(
                                    note = bean.note,
                                    tags = bean.tagList.map { it.tag.trim().removePrefix("#") }
                                        .filter { it.isNotBlank() },
                                    images = images,
                                    autoLink = autoLinkEnabled,
                                    style = style
                                )
                                // 内层组合完成（含新风格）后，下一帧再截图
                                LaunchedEffect(style) {
                                    val view = captureView.value
                                    if (view != null) {
                                        view.post {
                                            isCapturing.value = true
                                            bitmap.value = captureFullView(view, context)
                                            isCapturing.value = false
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                update = { captureView.value = it }
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

/** 页面底部的风格切换条 */
@Composable
private fun ShareStyleBar(current: ShareStyle, onSelect: (ShareStyle) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppTheme.colors.background)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Text(
            text = R.string.share_style_title.str,
            color = AppTheme.colors.subText,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ShareStyle.entries.forEach { style ->
                val selected = style == current
                val palette = style.palette
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) AppTheme.colors.highlight.copy(alpha = 0.12f) else AppTheme.colors.subBackground)
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) AppTheme.colors.highlight else AppTheme.colors.stroke,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { onSelect(style) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box {
                        Row(
                            modifier = Modifier
                                .size(width = 46.dp, height = 20.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(palette.background)
                                .padding(3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Spacer(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(palette.card)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Spacer(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(palette.accent)
                            )
                        }
                        if (style.proOnly) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 4.dp, y = (-6).dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFFC9A063))
                                    .padding(horizontal = 3.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = R.string.share_plus_badge.str,
                                    color = Color.White,
                                    fontSize = 7.sp,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 8.sp
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(style.labelRes),
                        color = if (selected) AppTheme.colors.highlight else AppTheme.colors.text,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 五种差异化版式
// ---------------------------------------------------------------------------

@Composable
private fun ShareCard(note: Note, tags: List<String>, images: List<Bitmap>, autoLink: Boolean, style: ShareStyle) {
    val date = datePartsOf(note.createTime)
    when (style) {
        ShareStyle.PAPER -> PaperLayout(note, tags, images, autoLink, date)
        ShareStyle.POSTER -> PosterLayout(note, tags, images, autoLink, date)
        ShareStyle.MINIMAL -> MinimalLayout(note, tags, images, autoLink, date)
        ShareStyle.NIGHT -> NightLayout(note, tags, images, autoLink, date)
        ShareStyle.INK -> InkLayout(note, tags, images, autoLink, date)
    }
}

/** 纸张：品牌抬头 → 日期/标签 → 标题 → 正文 → 图片 → 页脚（经典杂志排版） */
@Composable
private fun PaperLayout(note: Note, tags: List<String>, images: List<Bitmap>, autoLink: Boolean, date: DateParts) {
    val p = ShareStyle.PAPER.palette
    val font = FontFamily.Default
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(p.background)
            .padding(horizontal = 16.dp, vertical = 18.dp)
    ) {
        BrandHeader(p, font, solid = true)
        Spacer(modifier = Modifier.height(16.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(p.card)
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = date.full, color = p.inkSoft, fontSize = 12.sp, fontFamily = font)
                ShareTags(tags, p, font)
            }
            ShareTitle(note, p, font, 22.sp, 30.sp)
            ShareBody(note, p, font, autoLink, topSpace = 12.dp)
            ShareImages(images)
        }
        Spacer(modifier = Modifier.height(16.dp))
        ShareFooter(p, font)
    }
}

/** 海报：深蓝底 + 细金框的杂志封面式排版，衬线标题、优雅日期，内敛不浮夸 */
@Composable
private fun PosterLayout(note: Note, tags: List<String>, images: List<Bitmap>, autoLink: Boolean, date: DateParts) {
    val p = ShareStyle.POSTER.palette
    val font = FontFamily.Serif
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(p.background)
            .padding(20.dp)
    ) {
        // 双层细金框
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, p.accent.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                .padding(7.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, p.accent.copy(alpha = 0.55f), RoundedCornerShape(3.dp))
                    .padding(horizontal = 20.dp, vertical = 26.dp)
            ) {
                // 报头
                Text(
                    text = "I D E A M E M O",
                    color = p.accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = font,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                Box(modifier = Modifier.size(width = 36.dp, height = 1.dp).background(p.accent).align(Alignment.CenterHorizontally))
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = R.string.share_image_slogan.str,
                    color = p.inkSoft,
                    fontSize = 11.sp,
                    fontFamily = font,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(22.dp))

                // 日期：优雅的衬线日期，居中
                Text(
                    text = date.dotted,
                    color = p.accent,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = font,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(18.dp))
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(p.divider))

                // 标题：衬线、居中
                if (!note.noteTitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(20.dp))
                    Text(
                        text = note.noteTitle!!,
                        color = p.ink,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = font,
                        lineHeight = 32.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (tags.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) { ShareTags(tags, p, font) }
                }

                if (note.content.isNotBlank()) {
                    Spacer(modifier = Modifier.height(20.dp))
                    ShareBody(note, p, font, autoLink, topSpace = 0.dp)
                }
                ShareImages(images)

                Spacer(modifier = Modifier.height(24.dp))
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(p.divider))
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "—  By IdeaMemo  —",
                    color = p.inkSoft,
                    fontSize = 11.sp,
                    fontFamily = font,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/** 简约：白底细线卡片，克制的字号与间距，日期低调置于标题下 */
@Composable
private fun MinimalLayout(note: Note, tags: List<String>, images: List<Bitmap>, autoLink: Boolean, date: DateParts) {
    val p = ShareStyle.MINIMAL.palette
    val font = FontFamily.Default
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(p.background)
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, p.divider, RoundedCornerShape(14.dp))
                .padding(horizontal = 22.dp, vertical = 22.dp)
        ) {
            // 低调品牌行
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "IdeaMemo", color = p.inkSoft, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = font)
                Box(modifier = Modifier.size(7.dp).clip(RoundedCornerShape(50)).background(p.accent))
            }
            Spacer(modifier = Modifier.height(18.dp))

            ShareTitle(note, p, font, 21.sp, 29.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = date.full, color = p.inkSoft, fontSize = 11.sp, fontFamily = font)
            if (tags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                ShareTags(tags, p, font)
            }
            Spacer(modifier = Modifier.height(16.dp))
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(p.divider))
            Spacer(modifier = Modifier.height(16.dp))

            ShareBody(note, p, font, autoLink, topSpace = 0.dp)
            ShareImages(images, corner = 8.dp)

            Spacer(modifier = Modifier.height(22.dp))
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(p.divider))
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "By IdeaMemo · ${R.string.share_image_slogan.str}",
                color = p.inkSoft,
                fontSize = 10.sp,
                fontFamily = font
            )
        }
    }
}

/** 夜读：深色卡片 + 左侧青绿竖线的阅读式排版，克制、好读 */
@Composable
private fun NightLayout(note: Note, tags: List<String>, images: List<Bitmap>, autoLink: Boolean, date: DateParts) {
    val p = ShareStyle.NIGHT.palette
    val font = FontFamily.Default
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(p.background)
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(p.card)
                .padding(horizontal = 22.dp, vertical = 22.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "☾", color = p.accent, fontSize = 15.sp, fontFamily = font)
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(text = "IdeaMemo", color = p.ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = font)
                }
                Text(text = date.dotted, color = p.inkSoft, fontSize = 11.sp, fontFamily = font)
            }
            Spacer(modifier = Modifier.height(18.dp))
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(p.divider))
            Spacer(modifier = Modifier.height(20.dp))

            if (!note.noteTitle.isNullOrBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(width = 3.dp, height = 26.dp).background(p.accent))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = note.noteTitle!!,
                        color = p.ink,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = font,
                        lineHeight = 29.sp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            if (tags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                ShareTags(tags, p, font)
            }
            Spacer(modifier = Modifier.height(16.dp))

            ShareBody(note, p, font, autoLink, topSpace = 0.dp)
            ShareImages(images)

            Spacer(modifier = Modifier.height(24.dp))
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(p.divider))
            Spacer(modifier = Modifier.height(12.dp))
            ShareFooter(p, font)
        }
    }
}

/** 水墨：宣纸底 + 朱红印章 + 衬线字体 + 竖线题头 + 落款 */
@Composable
private fun InkLayout(note: Note, tags: List<String>, images: List<Bitmap>, autoLink: Boolean, date: DateParts) {
    val p = ShareStyle.INK.palette
    val font = FontFamily.Serif
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(p.background)
            .padding(horizontal = 20.dp, vertical = 22.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(text = "IdeaMemo", color = p.ink, fontSize = 16.sp, fontWeight = FontWeight.Bold, fontFamily = font)
                Spacer(modifier = Modifier.height(2.dp))
                Text(text = R.string.share_image_slogan.str, color = p.inkSoft, fontSize = 11.sp, fontFamily = font)
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(p.accent),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "念", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, fontFamily = font)
            }
        }
        Spacer(modifier = Modifier.height(18.dp))
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(p.divider))
        Spacer(modifier = Modifier.height(20.dp))

        if (!note.noteTitle.isNullOrBlank()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(width = 4.dp, height = 30.dp).background(p.accent))
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = note.noteTitle!!,
                    color = p.ink,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = font,
                    lineHeight = 34.sp
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(text = date.dotted, color = p.inkSoft, fontSize = 12.sp, fontFamily = font)
        if (tags.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            ShareTags(tags, p, font)
        }
        ShareBody(note, p, font, autoLink, topSpace = 18.dp)
        ShareImages(images, corner = 6.dp)

        Spacer(modifier = Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(text = "—  IdeaMemo  —", color = p.inkSoft, fontSize = 12.sp, fontFamily = font)
        }
    }
}

// ---------------------------------------------------------------------------
// 共用版式组件
// ---------------------------------------------------------------------------

@Composable
private fun BrandHeader(p: SharePalette, font: FontFamily, solid: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (solid) p.accent else Color.Transparent)
                .then(if (solid) Modifier else Modifier.border(1.5.dp, p.accent, RoundedCornerShape(10.dp))),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = p.brandGlyph,
                color = if (solid) Color.White else p.accent,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = font
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(text = "IdeaMemo", color = p.ink, fontSize = 17.sp, fontWeight = FontWeight.Bold, fontFamily = font)
            Text(text = R.string.share_image_slogan.str, color = p.inkSoft, fontSize = 11.sp, fontFamily = font)
        }
    }
}

@Composable
private fun ShareTitle(note: Note, p: SharePalette, font: FontFamily, size: androidx.compose.ui.unit.TextUnit, line: androidx.compose.ui.unit.TextUnit) {
    if (!note.noteTitle.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = note.noteTitle!!,
            color = p.ink,
            fontSize = size,
            fontWeight = FontWeight.Bold,
            fontFamily = font,
            lineHeight = line
        )
    }
}

@Composable
private fun ShareTags(tags: List<String>, p: SharePalette, font: FontFamily, onAccent: Boolean = false) {
    if (tags.isEmpty()) return
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        tags.take(4).forEach { tag ->
            Text(
                text = TopicUtils.displayTag(tag),
                color = if (onAccent) Color.White else p.accent,
                fontSize = 11.sp,
                fontFamily = font,
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (onAccent) Color.White.copy(alpha = 0.18f) else p.tagBackground)
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun ShareBody(note: Note, p: SharePalette, font: FontFamily, autoLink: Boolean, topSpace: Dp) {
    if (note.content.isNotBlank()) {
        if (topSpace > 0.dp) Spacer(modifier = Modifier.height(topSpace))
        MarkdownText(
            markdown = note.content,
            style = TextStyle(color = p.ink, fontSize = 15.sp, lineHeight = 24.sp, fontFamily = font),
            modifier = Modifier.fillMaxWidth(),
            autoLink = autoLink
        )
    }
}

@Composable
private fun ShareImages(images: List<Bitmap>, corner: Dp = 12.dp) {
    if (images.isNotEmpty()) {
        Spacer(modifier = Modifier.height(14.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            images.forEach { bmp ->
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(corner)),
                    contentScale = ContentScale.FillWidth
                )
            }
        }
    }
}

@Composable
private fun ShareFooter(p: SharePalette, font: FontFamily) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(modifier = Modifier.size(6.dp).clip(RoundedCornerShape(50)).background(p.accent))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "By IdeaMemo · ${R.string.share_image_slogan.str}",
            color = p.inkSoft,
            fontSize = 11.sp,
            fontFamily = font
        )
    }
}

// ---------------------------------------------------------------------------
// 图片解码 / 截图 / 保存 / 分享
// ---------------------------------------------------------------------------

private suspend fun decodeBitmap(context: Context, path: String): Bitmap? = withContext(Dispatchers.IO) {
    try {
        val request = ImageRequest.Builder(context)
            .data(path)
            .allowHardware(false)
            .bitmapConfig(Bitmap.Config.ARGB_8888)
            .build()
        val result = SingletonImageLoader.get(context).execute(request)
        if (result is SuccessResult) {
            (result.image as? BitmapImage)?.bitmap
        } else {
            null
        }
    } catch (e: OutOfMemoryError) {
        null
    } catch (e: Exception) {
        null
    }
}

private fun captureFullView(view: View, context: Context): Bitmap? {
    val contentWidth = getScreenWidth(context)
    return try {
        view.measure(
            View.MeasureSpec.makeMeasureSpec(contentWidth, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        view.layout(0, 0, view.measuredWidth, view.measuredHeight)
        if (view.measuredWidth <= 0 || view.measuredHeight <= 0) return null
        val bitmap = Bitmap.createBitmap(view.measuredWidth, view.measuredHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        view.draw(canvas)
        bitmap
    } catch (e: OutOfMemoryError) {
        null
    } catch (e: IllegalArgumentException) {
        null
    } catch (e: Exception) {
        null
    }
}

private fun getScreenWidth(context: Context): Int {
    val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    val displayMetrics = DisplayMetrics()
    @Suppress("DEPRECATION")
    windowManager.defaultDisplay.getMetrics(displayMetrics)
    return displayMetrics.widthPixels
}

private suspend fun saveBitmapToGallery(context: Context, bitmap: Bitmap): Boolean = withContext(Dispatchers.IO) {
    try {
        val resolver = context.contentResolver
        val fileName = "IdeaMemo_${System.currentTimeMillis()}.png"
        val contentValues = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/IdeaMemo")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val imageUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
            ?: return@withContext false
        var success = false
        resolver.openOutputStream(imageUri)?.use { out ->
            success = bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        if (success && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            contentValues.clear()
            contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(imageUri, contentValues, null, null)
        } else if (!success) {
            resolver.delete(imageUri, null, null)
        }
        success
    } catch (e: Exception) {
        e.printStackTrace()
        false
        }
}

private fun saveBitmapToFile(context: Context, bitmap: Bitmap): Uri {
    val imagesFolder = File(context.cacheDir, "shared_images")
    if (!imagesFolder.exists()) imagesFolder.mkdirs()
    val file = File(imagesFolder, "${System.currentTimeMillis()}.png")
    val uri = FileProvider.getUriForFile(context, context.packageName + ".provider", file)
    val stream: OutputStream = FileOutputStream(file)
    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
    stream.flush()
    stream.close()
    return uri
}

private fun shareImage(context: Context, imageUri: Uri) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/*"
        putExtra(Intent.EXTRA_STREAM, imageUri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, context.getString(R.string.share)))
}
