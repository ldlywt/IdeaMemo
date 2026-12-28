package com.ldlywt.note.ui.page

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.size.Size
import com.ldlywt.note.R
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
import com.ldlywt.note.utils.BlurTransformation
import com.ldlywt.note.utils.toast
import com.ldlywt.note.ui.theme.LocalDensityTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.min

/** 缩放上限：最大 5 倍，双击放大固定 2.5 倍。 */
private const val MAX_SCALE = 5f
private const val DOUBLE_TAP_SCALE = 2.5f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PictureDisplayPage(
    pathList: List<String>, curIndex: Int, timestamps: List<Long>,
    navController: NavHostController
) {
    val tokens = LocalDensityTokens.current
    val pagerState = rememberPagerState(pageCount = { pathList.size }, initialPage = curIndex)
    val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    // 当前页是否处于放大状态：放大时锁定左右翻页，把横向手势让给图片拖动
    var zoomed by remember { mutableStateOf(false) }
    LaunchedEffect(pagerState.currentPage) { zoomed = false }

    Box {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = !zoomed,
        ) { page ->
            Surface(modifier = Modifier.fillMaxSize()) {
                DetailContent(
                    imgUrl = pathList[page],
                    requestImage = {
                        ZoomableImage(imgUrl = pathList[page], page = page, onZoomChanged = { zoomed = it })
                    }
                )
            }
        }
        IconButton(
            onClick = { navController.debouncedPopBackStack() },
            modifier = Modifier
                .padding(start = tokens.sectionGap, top = tokens.space2Xl)
                .size(maxOf(tokens.topCircleButton, tokens.touchTargetMin))
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back),
                tint = Color(0xFFFFFFFF)
            )
        }
        // Page indicator in top right corner
        Box(
            modifier = Modifier
                .padding(top = tokens.space2Xl, end = tokens.spaceM)
                .align(Alignment.TopEnd)
                .wrapContentSize()
        ) {
            Text(
                text = "${pagerState.currentPage + 1}/${pathList.size}",
                color = Color(0xFFFFFFFF),
                fontSize = 16.sp,
                modifier = Modifier.padding(tokens.spaceS)
            )
        }
        // Bottom bar containing time display (left) and save button (right)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = tokens.space2Xl, start = tokens.spaceM, end = tokens.spaceM)
                .align(Alignment.BottomStart)
        ) {
            val safeIndex = min(pagerState.currentPage, timestamps.size - 1)
            val timestamp = if (timestamps.isNotEmpty()) timestamps[safeIndex] else System.currentTimeMillis()
            Text(
                text = dateFormat.format(Date(timestamp)),
                color = Color(0xFFFFFFFF),
                fontSize = 16.sp,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(tokens.spaceS)
            )

            IconButton(
                onClick = {
                    val currentPath = pathList.getOrNull(pagerState.currentPage) ?: return@IconButton
                    coroutineScope.launch {
                        val success = saveImageToGallery(context, currentPath)
                        if (success) {
                            toast(context.getString(R.string.save_image_success))
                        } else {
                            toast(context.getString(R.string.save_image_failed))
                        }
                    }
                },
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Download,
                    contentDescription = stringResource(R.string.save_image),
                    tint = Color(0xFFFFFFFF)
                )
            }
        }
    }
}

@Composable
private fun DetailContent(
    imgUrl: String?,
    modifier: Modifier = Modifier,
    requestImage: @Composable () -> Unit
) {
    val context = LocalContext.current
    val blurRequest = remember(imgUrl) {
        ImageRequest.Builder(context)
            .data(imgUrl)
            // 背景只是模糊衬底，解码小图即可，避免全屏大图模糊层拖慢拖动帧率
            .size(Size(360, 640))
            .transformations(BlurTransformation(context, radius = 25f, sampling = 5f))
            .crossfade(true)
            .build()
    }
    Surface {
        AsyncImage(
            model = blurRequest,
            contentDescription = null,
            modifier = modifier.fillMaxWidth(),
            contentScale = ContentScale.Crop,
        )

        requestImage()
    }
}

/**
 * 支持双指缩放 / 单指拖动 / 双击放大还原的图片。
 * scale 为 1 时把横滑手势还给 Pager 翻页；放大期间由外层锁定翻页。
 */
@Composable
private fun ZoomableImage(
    imgUrl: String,
    page: Int,
    onZoomChanged: (Boolean) -> Unit,
) {
    // 按页保存缩放状态，翻到别的图不串状态
    var scale by remember(page, imgUrl) { mutableFloatStateOf(1f) }
    var offset by remember(page, imgUrl) { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var intrinsic by remember(page, imgUrl) { mutableStateOf<IntSize?>(null) }
    var reportedZoomed by remember(page, imgUrl) { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val imageRequest = remember(imgUrl) {
        ImageRequest.Builder(context).data(imgUrl).crossfade(true).build()
    }
    fun reportZoomed(zoomed: Boolean) {
        // 只在状态翻转时通知外层，避免手势每帧触发整页重组/翻页锁定切换
        if (reportedZoomed != zoomed) {
            reportedZoomed = zoomed
            onZoomChanged(zoomed)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .onSizeChanged { containerSize = it }
    ) {
        AsyncImage(
            model = imageRequest,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            onSuccess = { state ->
                val drawable = state.result.drawable
                if (drawable.intrinsicWidth > 0 && drawable.intrinsicHeight > 0) {
                    intrinsic = IntSize(drawable.intrinsicWidth, drawable.intrinsicHeight)
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                    transformOrigin = TransformOrigin(0.5f, 0.5f)
                }
                .pointerInput(page, imgUrl) {
                    // panZoomLock：双指缩放时不串入平移，单指拖动更跟手
                    detectTransformGestures(panZoomLock = true) { centroid, pan, zoom, _ ->
                        val oldScale = scale
                        var newScale = (oldScale * zoom).coerceIn(1f, MAX_SCALE)
                        // 缩回接近 1 倍时直接吸附还原并解锁翻页，
                        // 否则停在 1.0x 时翻页被锁、拖动范围又极小，看起来像滑不动
                        if (zoom < 1f && newScale < 1.08f) newScale = 1f
                        if (newScale <= 1f) {
                            scale = 1f
                            offset = Offset.Zero
                            reportZoomed(false)
                        } else {
                            scale = newScale
                            // 中心原点下锚定双指中心：centroid 下的图片点保持不动，再叠加平移
                            val center = Offset(
                                containerSize.width / 2f,
                                containerSize.height / 2f
                            )
                            val ratio = newScale / oldScale
                            val anchored = (centroid - center) * (1f - ratio) +
                                offset * ratio + pan
                            offset = clampOffset(anchored, newScale, containerSize, intrinsic)
                            reportZoomed(true)
                        }
                    }
                }
                .pointerInput(page, imgUrl) {
                    detectTapGestures(
                        onDoubleTap = { tap ->
                            val startScale = scale
                            val startOffset = offset
                            val targetScale = if (startScale > 1f) 1f else DOUBLE_TAP_SCALE
                            val targetOffset = if (targetScale == 1f) {
                                Offset.Zero
                            } else {
                                // 中心原点下以双击点为锚放大
                                val center = Offset(
                                    containerSize.width / 2f,
                                    containerSize.height / 2f
                                )
                                val ratio = targetScale / startScale
                                clampOffset(
                                    (tap - center) * (1f - ratio) + startOffset * ratio,
                                    targetScale, containerSize, intrinsic
                                )
                            }
                            reportZoomed(targetScale > 1f)
                            coroutineScope.launch {
                                // 单个进度同时插值缩放与偏移，避免多个动画互相覆盖
                                animate(0f, 1f, animationSpec = tween(220)) { fraction, _ ->
                                    scale = startScale + (targetScale - startScale) * fraction
                                    offset = startOffset + (targetOffset - startOffset) * fraction
                                }
                                scale = targetScale
                                offset = targetOffset
                            }
                        }
                    )
                }
        )
    }
}

/**
 * 把偏移限制在「放大后的图片与容器重叠范围」内，避免图片被拖出屏幕。
 * 根据 ContentScale.Fit 的实际绘制尺寸计算每轴的允许偏移。
 */
private fun clampOffset(offset: Offset, scale: Float, container: IntSize, intrinsic: IntSize?): Offset {
    if (container == IntSize.Zero) return Offset.Zero
    val cw = container.width.toFloat()
    val ch = container.height.toFloat()
    val (drawWidth, drawHeight) = if (intrinsic != null) {
        val aspect = intrinsic.width.toFloat() / intrinsic.height.toFloat()
        if (cw / ch > aspect) ch * aspect to ch else cw to cw / aspect
    } else {
        cw to ch
    }
    val maxX = ((drawWidth * scale - cw) / 2f).coerceAtLeast(0f)
    val maxY = ((drawHeight * scale - ch) / 2f).coerceAtLeast(0f)
    return Offset(
        offset.x.coerceIn(-maxX, maxX),
        offset.y.coerceIn(-maxY, maxY)
    )
}

private suspend fun saveImageToGallery(context: Context, imgUrl: String): Boolean = withContext(Dispatchers.IO) {
    try {
        val resolver = context.contentResolver
        val fileName = "IdeaMemo_${System.currentTimeMillis()}.jpg"

        val contentValues = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/IdeaMemo")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }

        val imageUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
            ?: return@withContext false

        var success = false

        val localFile = File(imgUrl)
        if (localFile.exists()) {
            resolver.openOutputStream(imageUri)?.use { output ->
                localFile.inputStream().use { input ->
                    input.copyTo(output)
                }
            }
            success = true
        } else {
            val inputUri = try {
                Uri.parse(imgUrl)
            } catch (e: Exception) {
                null
            }
            if (inputUri != null && (inputUri.scheme == "content" || inputUri.scheme == "file")) {
                try {
                    resolver.openInputStream(inputUri)?.use { input ->
                        resolver.openOutputStream(imageUri)?.use { output ->
                            input.copyTo(output)
                        }
                    }
                    success = true
                } catch (e: Exception) {
                    success = false
                }
            }

            if (!success) {
                val imageLoader = context.imageLoader
                val request = ImageRequest.Builder(context)
                    .data(imgUrl)
                    .allowHardware(false)
                    .build()
                val result = imageLoader.execute(request)
                if (result is SuccessResult) {
                    val bitmap = (result.drawable as? BitmapDrawable)?.bitmap
                        ?: result.drawable.toBitmap()
                    resolver.openOutputStream(imageUri)?.use { output ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 100, output)
                    }
                    success = true
                }
            }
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
