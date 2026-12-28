package com.ldlywt.note.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.bean.Note
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.moriafly.salt.ui.SaltTheme

/**
 * 首页卡片图片区（设计稿：卡片图片优化）。
 *
 * - 单图按宽高比分类限高裁切，图片区封顶 [CARD_IMAGE_MAX_HEIGHT]：
 *   长图只露顶部 + 底部渐隐 + 长图角标；竖图定高 240dp 按比例收窄宽度；
 *   横图满宽按比例、超高裁切；全景图满宽限高裁切（显示比例封顶 2.1:1）。
 * - 多图静态网格（不再横滑）：2 张双列、3 张左大右双、4 张宫格、
 *   5 张上二下三拼图、6 张以上露 6 格且末格 +N（N 为未露出的张数）。
 * - 点任意一格进查看器，定位到该图（与旧横滑行为一致）。
 */
@Composable
fun ImageCard(note: Note, navHostController: NavHostController?) {
    val images = note.attachments.filter { it.type == Attachment.Type.IMAGE }
    if (images.isEmpty()) return

    val paths = images.map { it.path }
    val onImageClick: (Int) -> Unit = { index ->
        navHostController?.navigate(
            Screen.PictureDisplay(paths, index, listOf(note.createTime))
        )
    }

    if (images.size == 1) {
        SingleImage(path = paths[0], onClick = { onImageClick(0) })
    } else {
        ImageGrid(paths = paths, onImageClick = onImageClick)
    }
}

@Composable
private fun SingleImage(path: String, onClick: () -> Unit) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    val aspectState = rememberImageAspectRatio(path)
    val aspect = aspectState.value
    val isLong = aspect != null && aspect < LONG_IMAGE_MAX_ASPECT

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val containerWidth = maxWidth
        // 按分类算显示尺寸；宽高比未知（加载中/远程图）先按 4:3 占位，拿到比例后修正
        val displayWidth: Dp
        val displayHeight: Dp
        when {
            aspect == null -> {
                displayWidth = containerWidth
                displayHeight = minOf(containerWidth * 3f / 4f, CARD_IMAGE_MAX_HEIGHT)
            }
            // 长图：满宽只露顶部，高度封顶
            isLong -> {
                displayWidth = containerWidth
                displayHeight = CARD_IMAGE_MAX_HEIGHT
            }
            // 竖图（含近方图）：定高封顶，宽度按比例收窄、不拉满整行；
            // 过窄时宽度下限 160dp，超出部分裁切，避免变成一条细缝
            aspect < 1.15f -> {
                displayHeight = CARD_IMAGE_MAX_HEIGHT
                displayWidth = (CARD_IMAGE_MAX_HEIGHT * aspect)
                    .coerceIn(minOf(160.dp, containerWidth), containerWidth)
            }
            // 全景图：满宽限高，显示比例封顶 2.1:1，左右裁切
            aspect >= PANORAMA_MIN_ASPECT -> {
                displayWidth = containerWidth
                displayHeight = minOf(containerWidth / 2.1f, 180.dp)
            }
            // 横图：满宽按比例，超高封顶裁切
            else -> {
                displayWidth = containerWidth
                displayHeight = minOf(containerWidth / aspect, CARD_IMAGE_MAX_HEIGHT)
            }
        }

        Box(
            modifier = Modifier
                .width(displayWidth)
                .height(displayHeight)
                .clip(RoundedCornerShape(tokens.iconBoxCorner))
                .clickable { onClick() }
        ) {
            AsyncImage(
                model = path,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                // 长图锚定顶部，只露截图开头；其余居中裁切
                alignment = if (isLong) Alignment.TopCenter else Alignment.Center,
                onSuccess = { state ->
                    aspectState.fillFromDrawable(
                        state.result.drawable.intrinsicWidth,
                        state.result.drawable.intrinsicHeight,
                        path
                    )
                }
            )
            if (isLong) {
                // 底部渐隐到卡片底色（与 NoteCard 容器色一致），暗示下方还有内容
                val cardColor =
                    if (palette.isDark) SaltTheme.colors.subBackground else Color.White
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(56.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, cardColor)
                            )
                        )
                )
                LongImageBadge(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(tokens.spaceS)
                )
            }
        }
    }
}

@Composable
private fun ImageGrid(paths: List<String>, onImageClick: (Int) -> Unit) {
    val gap = 6.dp
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val width = maxWidth
        when {
            paths.size == 2 -> {
                // 双列：方格，高度随列宽但封顶
                val cellHeight = minOf((width - gap) / 2, CARD_IMAGE_MAX_HEIGHT)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gap)
                ) {
                    GridCell(
                        path = paths[0],
                        shape = gridShape(topStart = true, bottomStart = true),
                        modifier = Modifier.weight(1f).height(cellHeight),
                        onClick = { onImageClick(0) }
                    )
                    GridCell(
                        path = paths[1],
                        shape = gridShape(topEnd = true, bottomEnd = true),
                        modifier = Modifier.weight(1f).height(cellHeight),
                        onClick = { onImageClick(1) }
                    )
                }
            }
            paths.size == 3 -> {
                // 左大右双：左图占 62% 宽满高，右两图平分高度
                val totalHeight = 216.dp
                val rightCellHeight = (totalHeight - gap) / 2
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gap)
                ) {
                    GridCell(
                        path = paths[0],
                        shape = gridShape(topStart = true, bottomStart = true),
                        modifier = Modifier.weight(1.63f).height(totalHeight),
                        onClick = { onImageClick(0) }
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(gap)
                    ) {
                        GridCell(
                            path = paths[1],
                            shape = gridShape(topEnd = true),
                            modifier = Modifier.fillMaxWidth().height(rightCellHeight),
                            onClick = { onImageClick(1) }
                        )
                        GridCell(
                            path = paths[2],
                            shape = gridShape(bottomEnd = true),
                            modifier = Modifier.fillMaxWidth().height(rightCellHeight),
                            onClick = { onImageClick(2) }
                        )
                    }
                }
            }
            paths.size == 4 -> {
                // 四宫格：2x2，总高封顶
                val cellHeight = (CARD_IMAGE_MAX_HEIGHT - gap) / 2
                Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(gap)
                    ) {
                        GridCell(
                            path = paths[0],
                            shape = gridShape(topStart = true),
                            modifier = Modifier.weight(1f).height(cellHeight),
                            onClick = { onImageClick(0) }
                        )
                        GridCell(
                            path = paths[1],
                            shape = gridShape(topEnd = true),
                            modifier = Modifier.weight(1f).height(cellHeight),
                            onClick = { onImageClick(1) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(gap)
                    ) {
                        GridCell(
                            path = paths[2],
                            shape = gridShape(bottomStart = true),
                            modifier = Modifier.weight(1f).height(cellHeight),
                            onClick = { onImageClick(2) }
                        )
                        GridCell(
                            path = paths[3],
                            shape = gridShape(bottomEnd = true),
                            modifier = Modifier.weight(1f).height(cellHeight),
                            onClick = { onImageClick(3) }
                        )
                    }
                }
            }
            paths.size == 5 -> {
                // 五张拼图：上二（高 132dp）下三（高 102dp），总高封顶
                Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(gap)
                    ) {
                        GridCell(
                            path = paths[0],
                            shape = gridShape(topStart = true),
                            modifier = Modifier.weight(1f).height(132.dp),
                            onClick = { onImageClick(0) }
                        )
                        GridCell(
                            path = paths[1],
                            shape = gridShape(topEnd = true),
                            modifier = Modifier.weight(1f).height(132.dp),
                            onClick = { onImageClick(1) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(gap)
                    ) {
                        GridCell(
                            path = paths[2],
                            shape = gridShape(bottomStart = true),
                            modifier = Modifier.weight(1f).height(102.dp),
                            onClick = { onImageClick(2) }
                        )
                        GridCell(
                            path = paths[3],
                            shape = gridShape(),
                            modifier = Modifier.weight(1f).height(102.dp),
                            onClick = { onImageClick(3) }
                        )
                        GridCell(
                            path = paths[4],
                            shape = gridShape(bottomEnd = true),
                            modifier = Modifier.weight(1f).height(102.dp),
                            onClick = { onImageClick(4) }
                        )
                    }
                }
            }
            else -> {
                // 6 张以上：3x2 露 6 格，总高封顶；末格 +N（N = 未露出的张数）
                val cellHeight = (CARD_IMAGE_MAX_HEIGHT - gap) / 2
                val overflow = paths.size - 6
                Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                    for (row in 0..1) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(gap)
                        ) {
                            for (column in 0..2) {
                                val index = row * 3 + column
                                GridCell(
                                    path = paths[index],
                                    shape = gridShape(
                                        topStart = row == 0 && column == 0,
                                        topEnd = row == 0 && column == 2,
                                        bottomStart = row == 1 && column == 0,
                                        bottomEnd = row == 1 && column == 2
                                    ),
                                    modifier = Modifier.weight(1f).height(cellHeight),
                                    overflowCount = if (index == 5) overflow else 0,
                                    onClick = { onImageClick(index) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GridCell(
    path: String,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier,
    overflowCount: Int = 0,
    onClick: () -> Unit,
) {
    val palette = LocalAppPalette.current
    val aspectState = rememberImageAspectRatio(path)
    val isLong = aspectState.value?.let { it < LONG_IMAGE_MAX_ASPECT } == true
    Box(
        modifier = modifier
            .clip(shape)
            .background(SaltTheme.colors.subBackground)
            .clickable { onClick() }
    ) {
        AsyncImage(
            model = path,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            // 网格里的长图同样锚定顶部，避免只看到截图中段
            alignment = if (isLong) Alignment.TopCenter else Alignment.Center,
            onSuccess = { state ->
                aspectState.fillFromDrawable(
                    state.result.drawable.intrinsicWidth,
                    state.result.drawable.intrinsicHeight,
                    path
                )
            }
        )
        if (overflowCount > 0) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.primary.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "+$overflowCount",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.onStrong
                )
            }
        }
    }
}

/** 网格外角 12dp、内角 4dp，与单图圆角呼应。 */
@Composable
private fun gridShape(
    topStart: Boolean = false,
    topEnd: Boolean = false,
    bottomEnd: Boolean = false,
    bottomStart: Boolean = false,
): RoundedCornerShape {
    val tokens = LocalDensityTokens.current
    return RoundedCornerShape(
        topStart = if (topStart) tokens.iconBoxCorner else 4.dp,
        topEnd = if (topEnd) tokens.iconBoxCorner else 4.dp,
        bottomEnd = if (bottomEnd) tokens.iconBoxCorner else 4.dp,
        bottomStart = if (bottomStart) tokens.iconBoxCorner else 4.dp
    )
}
