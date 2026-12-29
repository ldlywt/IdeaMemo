package com.ldlywt.note.component

import android.content.Context
import android.graphics.BitmapFactory
import android.media.ExifInterface
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ldlywt.note.R
import com.ldlywt.note.ui.theme.LocalAppPalette
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 长图判定：宽高比（宽/高）小于 0.5，即高度超过宽度的 2 倍（长截图等）。 */
const val LONG_IMAGE_MAX_ASPECT = 0.5f

/** 全景图判定：宽高比大于等于 1.9（约 17:9 以上，含 21:9 及更宽的接片）。 */
const val PANORAMA_MIN_ASPECT = 1.9f

/** 首页卡片图片区高度封顶（单图与多图网格一致）。 */
val CARD_IMAGE_MAX_HEIGHT = 240.dp

/**
 * 图片宽高比的进程内缓存：列表滚动时同一张图不重复读文件头。
 * 只存 Float，条目数随浏览过的图片增长，量级可忽略。
 */
private val aspectCache = ConcurrentHashMap<String, Float>()

/**
 * 读取图片宽高比（宽/高，含 EXIF 旋转修正），未知时为 null。
 *
 * 本地文件 / content:// 只解码文件头（inJustDecodeBounds），在 IO 线程完成；
 * 远程图片返回 null，调用方可在 AsyncImage 的 onSuccess 里用 drawable 尺寸回填
 * 返回的 state。回填后同样写入缓存。
 */
@Composable
fun rememberImageAspectRatio(path: String): MutableState<Float?> {
    val context = LocalContext.current
    val state = remember(path) { mutableStateOf(aspectCache[path]) }
    LaunchedEffect(path) {
        if (state.value == null) {
            val aspect = withContext(Dispatchers.IO) { decodeImageAspect(context, path) }
            if (aspect != null) {
                aspectCache[path] = aspect
                // 期间可能已被 onSuccess 回填，不覆盖
                if (state.value == null) state.value = aspect
            }
        }
    }
    return state
}

/** AsyncImage 加载成功后回填宽高比（主要兜底远程图与文件头读取失败的情况）。 */
fun MutableState<Float?>.fillFromDrawable(width: Int, height: Int, path: String) {
    if (value == null && width > 0 && height > 0) {
        val aspect = width.toFloat() / height.toFloat()
        aspectCache[path] = aspect
        value = aspect
    }
}

private fun decodeImageAspect(context: Context, path: String): Float? {
    if (path.isBlank() || path.startsWith("http://") || path.startsWith("https://")) return null
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        var orientation = ExifInterface.ORIENTATION_NORMAL
        when {
            path.startsWith("content://") -> {
                val uri = Uri.parse(path)
                context.contentResolver.openInputStream(uri)?.use { input ->
                    BitmapFactory.decodeStream(input, null, bounds)
                }
                context.contentResolver.openInputStream(uri)?.use { input ->
                    orientation = ExifInterface(input)
                        .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                }
            }
            else -> {
                val filePath = if (path.startsWith("file://")) Uri.parse(path).path ?: path else path
                if (!File(filePath).exists()) return null
                BitmapFactory.decodeFile(filePath, bounds)
                orientation = ExifInterface(filePath)
                    .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            }
        }
        val width = bounds.outWidth
        val height = bounds.outHeight
        if (width <= 0 || height <= 0) return null
        // EXIF 方向 5~8 表示宽高互换（竖拍照片常见），与 Coil 显示方向保持一致
        val swapped = orientation in ExifInterface.ORIENTATION_TRANSPOSE..ExifInterface.ORIENTATION_ROTATE_270
        if (swapped) height.toFloat() / width.toFloat() else width.toFloat() / height.toFloat()
    } catch (e: Exception) {
        null
    }
}

/** 长图角标：主题色胶囊，压在图片角落（单图卡片与相册格子共用）。 */
@Composable
fun LongImageBadge(modifier: Modifier = Modifier) {
    val palette = LocalAppPalette.current
    Text(
        text = stringResource(R.string.image_long_badge),
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold,
        color = palette.onStrong,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(palette.primary)
            .padding(horizontal = 7.dp, vertical = 2.dp)
    )
}
