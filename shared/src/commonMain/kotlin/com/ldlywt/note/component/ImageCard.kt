package com.ldlywt.note.component

// 卡片图片优化（移植 master 4e25f41，阶段 4 迁入 shared 的版本在此基础上重写）：
// 图片经 Coil 3 KMP 加载，点击以回调注入，平台层决定打开图片查看页的方式。
//
// - 单图按宽高比分类限高裁切，图片区封顶 [CARD_IMAGE_MAX_HEIGHT]：
//   长图只露顶部 + 底部渐隐 + 长图角标；竖图定高 240dp 按比例收窄宽度；
//   横图满宽按比例、超高裁切；全景图满宽限高裁切（显示比例封顶 2.1:1）。
// - 多图静态网格（不再横滑）：2 张双列、3 张左大右双、4 张宫格、
//   5 张上二下三拼图、6 张以上露 6 格且末格 +N（N 为未露出的张数）。
// - 点任意一格进查看器，定位到该图（与旧横滑行为一致）。
// - 桌面中栏宽度可变（最窄约 366dp，卡片内容区约 300dp 起）：所有尺寸都按
//   BoxWithConstraints 的可用宽度计算，网格总高按宽度等比缩放、封顶与
//   master 一致（240dp / 3 图 216dp），不写死手机宽度。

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
import androidx.compose.foundation.layout.widthIn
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
import coil3.compose.AsyncImage
import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.bean.Note
import com.ldlywt.note.ui.theme.AppTheme
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.utils.coilImageModel

/**
 * @param maxImageHeight 单图高度封顶。默认 240dp（手机/通用卡片）；
 *   桌面时间线卡片传 180dp，让 item 图片更克制、不抢正文。
 * @param maxImageWidth 图片区宽度封顶，null 为不限制（拉满卡片内容区）；
 *   桌面中栏较宽时传 420dp，避免单图/网格横向拉满整卡。
 * @param maxGridHeight 多图网格总高封顶，默认跟随 [maxImageHeight]
 *   （手机端行为不变）；桌面时间线单独传 104dp，网格压成一条缩略带，
 *   6 张以上仍只露 6 格、末格 +N（N 为未露出的张数）。
 */
@Composable
fun ImageCard(
    note: Note,
    onImageClick: (paths: List<String>, index: Int) -> Unit = { _, _ -> },
    maxImageHeight: Dp = CARD_IMAGE_MAX_HEIGHT,
    maxImageWidth: Dp? = null,
    maxGridHeight: Dp = maxImageHeight,
) {
    val images = note.attachments.filter { it.type == Attachment.Type.IMAGE }
    if (images.isEmpty()) return

    val paths = images.map { it.path }
    val onClick: (Int) -> Unit = { index -> onImageClick(paths, index) }

    if (images.size == 1) {
        SingleImage(path = paths[0], maxHeight = maxImageHeight, maxWidth = maxImageWidth, onClick = { onClick(0) })
    } else {
        ImageGrid(paths = paths, maxHeight = maxGridHeight, maxWidth = maxImageWidth, onImageClick = onClick)
    }
}

@Composable
private fun SingleImage(path: String, maxHeight: Dp, maxWidth: Dp?, onClick: () -> Unit) {
    val palette = LocalAppPalette.current
    val aspectState = rememberImageAspectRatio(path)
    val aspect = aspectState.value
    val isLong = aspect != null && aspect < LONG_IMAGE_MAX_ASPECT

    BoxWithConstraints(
        modifier = Modifier
            .then(if (maxWidth != null) Modifier.widthIn(max = maxWidth) else Modifier)
            .fillMaxWidth()
    ) {
        val containerWidth = this.maxWidth
        // 按分类算显示尺寸；宽高比未知（加载中/远程图）先按 4:3 占位，拿到比例后修正
        val displayWidth: Dp
        val displayHeight: Dp
        when {
            aspect == null -> {
                displayWidth = containerWidth
                displayHeight = minOf(containerWidth * 3f / 4f, maxHeight)
            }
            // 长图：满宽只露顶部，高度封顶
            isLong -> {
                displayWidth = containerWidth
                displayHeight = maxHeight
            }
            // 竖图（含近方图）：定高封顶，宽度按比例收窄、不拉满整行；
            // 过窄时宽度下限随封顶等比缩放（默认 160dp），超出部分裁切，避免细缝
            aspect < 1.15f -> {
                displayHeight = maxHeight
                displayWidth = (maxHeight * aspect)
                    .coerceIn(minOf(160.dp * (maxHeight / CARD_IMAGE_MAX_HEIGHT), containerWidth), containerWidth)
            }
            // 全景图：满宽限高，显示比例封顶 2.1:1，左右裁切
            aspect >= PANORAMA_MIN_ASPECT -> {
                displayWidth = containerWidth
                displayHeight = minOf(containerWidth / 2.1f, minOf(180.dp, maxHeight))
            }
            // 横图：满宽按比例，超高封顶裁切
            else -> {
                displayWidth = containerWidth
                displayHeight = minOf(containerWidth / aspect, maxHeight)
            }
        }

        Box(
            modifier = Modifier
                .width(displayWidth)
                .height(displayHeight)
                .clip(RoundedCornerShape(12.dp))
                .clickable { onClick() }
        ) {
            AsyncImage(
                model = coilImageModel(path),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                // 长图锚定顶部，只露截图开头；其余居中裁切
                alignment = if (isLong) Alignment.TopCenter else Alignment.Center,
                onSuccess = { state ->
                    // Coil 3：SuccessResult.image 的宽高即解码后尺寸
                    aspectState.fillFromImageSize(
                        state.result.image.width,
                        state.result.image.height,
                        path
                    )
                }
            )
            if (isLong) {
                // 底部渐隐到卡片底色（与 NoteCard 容器色一致），暗示下方还有内容
                val cardColor =
                    if (palette.isDark) AppTheme.colors.subBackground else Color.White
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
                        .padding(8.dp)
                )
            }
        }
    }
}

@Composable
private fun ImageGrid(paths: List<String>, maxHeight: Dp, maxWidth: Dp?, onImageClick: (Int) -> Unit) {
    val gap = 6.dp
    BoxWithConstraints(
        modifier = Modifier
            .then(if (maxWidth != null) Modifier.widthIn(max = maxWidth) else Modifier)
            .fillMaxWidth()
    ) {
        val width = this.maxWidth
        // 网格总高按可用宽度等比缩放（以 320dp 内容宽为参考宽度），封顶为
        // maxHeight：默认 240dp 与 master 一致；桌面时间线经 maxGridHeight
        // 单独传 104dp，2/3/4/5/6+ 各布局总高都封顶在该值内（3 图按
        // 216/240 比例缩放后更低），6 张以上末格 +N 不变。
        val gridHeight = minOf(maxHeight, width * (maxHeight / 320.dp))
        when {
            paths.size == 2 -> {
                // 双列：方格，高度随列宽但封顶
                val cellHeight = minOf((width - gap) / 2, maxHeight)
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
                val totalHeight = minOf(216.dp * (maxHeight / CARD_IMAGE_MAX_HEIGHT), width * (216f / 320f) * (maxHeight / CARD_IMAGE_MAX_HEIGHT))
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
                val cellHeight = (gridHeight - gap) / 2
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
                // 五张拼图：上二下三，上下行高按 master 的 132:102 比例随总高缩放
                val topHeight = (gridHeight - gap) * (132f / 234f)
                val bottomHeight = (gridHeight - gap) * (102f / 234f)
                Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(gap)
                    ) {
                        GridCell(
                            path = paths[0],
                            shape = gridShape(topStart = true),
                            modifier = Modifier.weight(1f).height(topHeight),
                            onClick = { onImageClick(0) }
                        )
                        GridCell(
                            path = paths[1],
                            shape = gridShape(topEnd = true),
                            modifier = Modifier.weight(1f).height(topHeight),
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
                            modifier = Modifier.weight(1f).height(bottomHeight),
                            onClick = { onImageClick(2) }
                        )
                        GridCell(
                            path = paths[3],
                            shape = gridShape(),
                            modifier = Modifier.weight(1f).height(bottomHeight),
                            onClick = { onImageClick(3) }
                        )
                        GridCell(
                            path = paths[4],
                            shape = gridShape(bottomEnd = true),
                            modifier = Modifier.weight(1f).height(bottomHeight),
                            onClick = { onImageClick(4) }
                        )
                    }
                }
            }
            else -> {
                // 6 张以上：3x2 露 6 格，总高封顶；末格 +N（N = 未露出的张数）
                val cellHeight = (gridHeight - gap) / 2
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
            .background(AppTheme.colors.subBackground)
            .clickable { onClick() }
    ) {
        AsyncImage(
            model = coilImageModel(path),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            // 网格里的长图同样锚定顶部，避免只看到截图中段
            alignment = if (isLong) Alignment.TopCenter else Alignment.Center,
            onSuccess = { state ->
                aspectState.fillFromImageSize(
                    state.result.image.width,
                    state.result.image.height,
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
private fun gridShape(
    topStart: Boolean = false,
    topEnd: Boolean = false,
    bottomEnd: Boolean = false,
    bottomStart: Boolean = false,
): RoundedCornerShape = RoundedCornerShape(
    topStart = if (topStart) 12.dp else 4.dp,
    topEnd = if (topEnd) 12.dp else 4.dp,
    bottomEnd = if (bottomEnd) 12.dp else 4.dp,
    bottomStart = if (bottomStart) 12.dp else 4.dp
)
