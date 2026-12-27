package com.ldlywt.note.ui.page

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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.input.pointer.pointerInput
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import coil3.compose.AsyncImage
import coil3.request.crossfade
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
import com.ldlywt.note.platform.saveImageFileToGallery
import com.ldlywt.note.utils.str
import com.ldlywt.note.utils.toast
import com.ldlywt.note.shared.resources.*
import com.ldlywt.note.utils.coilImageModel
import kotlinx.coroutines.launch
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
    val pagerState = rememberPagerState(pageCount = { pathList.size }, initialPage = curIndex)
    val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
    val coroutineScope = rememberCoroutineScope()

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
                        ZoomableImage(imgUrl = pathList[page], onZoomChanged = { zoomed = it })
                    }
                )
            }
        }
        IconButton(
            onClick = { navController.debouncedPopBackStack() },
            modifier = Modifier
                .padding(start = 10.dp, top = 24.dp)
                .size(40.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(Res.string.back),
                tint = Color(0xFFFFFFFF)
            )
        }
        // Page indicator in top right corner
        Box(
            modifier = Modifier
                .padding(top = 24.dp, end = 12.dp)
                .align(Alignment.TopEnd)
                .wrapContentSize()
        ) {
            Text(
                text = "${pagerState.currentPage + 1}/${pathList.size}",
                color = Color(0xFFFFFFFF),
                fontSize = 16.sp,
                modifier = Modifier.padding(8.dp)
            )
        }
        // Bottom bar containing time display (left) and save button (right)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp, start = 12.dp, end = 12.dp)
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
                    .padding(8.dp)
            )

            IconButton(
                onClick = {
                    val currentPath = pathList.getOrNull(pagerState.currentPage) ?: return@IconButton
                    coroutineScope.launch {
                        val success = saveImageFileToGallery(currentPath)
                        if (success) {
                            toast(Res.string.save_image_success.str)
                        } else {
                            toast(Res.string.save_image_failed.str)
                        }
                    }
                },
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Download,
                    contentDescription = stringResource(Res.string.save_image),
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
    Surface {
        AsyncImage(
            // 阶段 4 Coil 3：背景模糊由 RenderScript BlurTransformation 改
            // Compose Modifier.blur（视觉等价，跨平台可用）
            model = coil3.request.ImageRequest.Builder(coil3.compose.LocalPlatformContext.current)
                .data(coilImageModel(imgUrl))
                .crossfade(true)
                .build(),
            contentDescription = null,
            modifier = modifier.fillMaxWidth().blur(25.dp),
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
    onZoomChanged: (Boolean) -> Unit,
) {
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var intrinsic by remember { mutableStateOf<IntSize?>(null) }
    val coroutineScope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .onSizeChanged { containerSize = it }
    ) {
        AsyncImage(
            model = coil3.request.ImageRequest.Builder(coil3.compose.LocalPlatformContext.current)
                .data(coilImageModel(imgUrl))
                .crossfade(true)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            onSuccess = { state ->
                // Coil 3：SuccessResult.drawable -> image（width/height）
                val image = state.result.image
                if (image.width > 0 && image.height > 0) {
                    intrinsic = IntSize(image.width, image.height)
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                    transformOrigin = TransformOrigin(0f, 0f)
                }
                .pointerInput(Unit) {
                    detectTransformGestures { centroid, pan, zoom, _ ->
                        val oldScale = scale
                        val newScale = (oldScale * zoom).coerceIn(1f, MAX_SCALE)
                        scale = newScale
                        if (newScale <= 1f) {
                            offset = Offset.Zero
                            onZoomChanged(false)
                        } else {
                            // 缩放时锚定双指中心点：让 centroid 位置保持不动
                            val anchored = offset + centroid * (oldScale - newScale) + pan
                            offset = clampOffset(anchored, newScale, containerSize, intrinsic)
                            onZoomChanged(true)
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = { tap ->
                            val targetScale = if (scale > 1f) 1f else DOUBLE_TAP_SCALE
                            val targetOffset = if (targetScale == 1f) {
                                Offset.Zero
                            } else {
                                // 以双击点为锚放大
                                clampOffset(
                                    offset + tap * (scale - targetScale),
                                    targetScale, containerSize, intrinsic
                                )
                            }
                            onZoomChanged(targetScale > 1f)
                            coroutineScope.launch {
                                val startX = offset.x
                                val startY = offset.y
                                launch {
                                    animate(scale, targetScale, animationSpec = tween(220)) { value, _ ->
                                        scale = value
                                    }
                                }
                                launch {
                                    animate(startX, targetOffset.x, animationSpec = tween(220)) { value, _ ->
                                        offset = Offset(value, offset.y)
                                    }
                                }
                                launch {
                                    animate(startY, targetOffset.y, animationSpec = tween(220)) { value, _ ->
                                        offset = Offset(offset.x, value)
                                    }
                                }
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
