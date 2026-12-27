package com.ldlywt.note.component

// 卡片图片优化（移植 master 4e25f41）：宽高比分类常量、进程内缓存、长图角标
// 放 commonMain 两端共用；只读文件头的解码是平台能力，expect/actual 分别在
// androidMain（BitmapFactory + ExifInterface）与 jvmMain（ImageIO 文件头 +
// 手写 JPEG EXIF 方向解析）实现，见 ImageAspect.android.kt / ImageAspect.jvm.kt。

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ldlywt.note.shared.resources.*
import com.ldlywt.note.ui.theme.LocalAppPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource

/** 长图判定：宽高比（宽/高）小于 0.5，即高度超过宽度的 2 倍（长截图等）。 */
const val LONG_IMAGE_MAX_ASPECT = 0.5f

/** 全景图判定：宽高比大于等于 1.9（约 17:9 以上，含 21:9 及更宽的接片）。 */
const val PANORAMA_MIN_ASPECT = 1.9f

/** 首页卡片图片区高度封顶（单图与多图网格一致）。 */
val CARD_IMAGE_MAX_HEIGHT = 240.dp

/**
 * 图片宽高比的进程内缓存：列表滚动时同一张图不重复读文件头。
 * 只存 Float，条目数随浏览过的图片增长，量级可忽略。
 * 读写都发生在主线程（remember / LaunchedEffect 回主线程后 / AsyncImage
 * onSuccess），故 commonMain 用普通 HashMap 即可，不需要并发容器。
 */
private val aspectCache = mutableMapOf<String, Float>()

/**
 * 读取图片宽高比（宽/高，含 EXIF 旋转修正），未知时为 null。
 *
 * 本地文件 / content:// 只解码文件头，在 IO 线程完成（平台 actual 实现）；
 * 远程图片返回 null，调用方可在 AsyncImage 的 onSuccess 里用解码后尺寸回填
 * 返回的 state。回填后同样写入缓存。
 */
@Composable
fun rememberImageAspectRatio(path: String): MutableState<Float?> {
    val state = remember(path) { mutableStateOf(aspectCache[path]) }
    LaunchedEffect(path) {
        if (state.value == null) {
            val aspect = withContext(Dispatchers.IO) { decodeImageAspectRatio(path) }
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
fun MutableState<Float?>.fillFromImageSize(width: Int, height: Int, path: String) {
    if (value == null && width > 0 && height > 0) {
        val aspect = width.toFloat() / height.toFloat()
        aspectCache[path] = aspect
        value = aspect
    }
}

/**
 * 只读文件头解码宽高比（宽/高，含 EXIF 旋转修正），失败/远程图返回 null。
 * 阻塞 IO，调用方须在 IO 线程调用。
 */
expect fun decodeImageAspectRatio(path: String): Float?

/** 长图角标：主题色胶囊，压在图片角落（单图卡片与相册格子共用）。 */
@Composable
fun LongImageBadge(modifier: Modifier = Modifier) {
    val palette = LocalAppPalette.current
    Text(
        text = stringResource(Res.string.image_long_badge),
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold,
        color = palette.onStrong,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(palette.primary)
            .padding(horizontal = 7.dp, vertical = 2.dp)
    )
}
