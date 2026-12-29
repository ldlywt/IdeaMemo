@file:OptIn(UnstableSaltApi::class, ExperimentalFoundationApi::class)

package com.ldlywt.note.ui.page.settings

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.kizitonwose.calendar.core.yearMonth
import com.ldlywt.note.R
import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.component.DesignMono
import com.ldlywt.note.component.LONG_IMAGE_MAX_ASPECT
import com.ldlywt.note.component.LongImageBadge
import com.ldlywt.note.component.TitleBar
import com.ldlywt.note.component.fillFromDrawable
import com.ldlywt.note.component.rememberImageAspectRatio
import com.ldlywt.note.ui.page.LocalMemosState
import com.ldlywt.note.ui.page.home.clickable
import com.ldlywt.note.ui.motion.Motion
import com.ldlywt.note.ui.motion.MotionEnterKind
import com.ldlywt.note.ui.motion.motionClickable
import com.ldlywt.note.ui.motion.motionEnter
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.UnstableSaltApi
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class GalleryItem(val note: NoteShowBean, val path: String, val localDate: LocalDate)

private data class GalleryPalette(
    val card: Color,
    val brand: Color,
    val shadow: Color,
    val placeholder: Color,
    val text: Color,
    val subText: Color,
    val soft: Color,
    val onBrand: Color,
)

@Composable
private fun rememberGalleryPalette(): GalleryPalette {
    val appPalette = LocalAppPalette.current
    return GalleryPalette(
        card = SaltTheme.colors.subBackground,
        brand = appPalette.strong,
        shadow = Color.Transparent,
        placeholder = SaltTheme.colors.subBackground,
        text = SaltTheme.colors.text,
        subText = SaltTheme.colors.subText,
        soft = appPalette.soft,
        onBrand = appPalette.onStrong,
    )
}

private fun formatGalleryMonth(month: String): String {
    val parts = month.split("-")
    return if (parts.size == 2) {
        "${parts[0]} 年 ${parts[1].toIntOrNull() ?: parts[1]} 月"
    } else {
        month
    }
}

@Composable
fun GalleryPage(
    navHostController: NavHostController
) {
    val tokens = LocalDensityTokens.current
    val noteState = LocalMemosState.current
    val memos = remember { mutableStateMapOf<String, List<GalleryItem>>() }
    val palette = rememberGalleryPalette()
    // 相册列数：3 / 4 列可切，旋转与进程重建后保持；默认 4 列
    // （2K 大屏一屏多看），用户手动切换后以用户选择为准
    var columns by rememberSaveable { mutableIntStateOf(tokens.galleryDefaultColumns) }

    LaunchedEffect(Unit) {
        val galleryList = mutableListOf<GalleryItem>()
        noteState.notes.forEach { noteShowBean ->
            val localDate =
                Instant.ofEpochMilli(noteShowBean.note.createTime).atZone(ZoneId.systemDefault())
                    .toLocalDate()
            noteShowBean.note.attachments
                .filter { it.type == Attachment.Type.IMAGE }
                .forEach { attach ->
                    galleryList.add(GalleryItem(noteShowBean, attach.path, localDate))
                }
        }
        val map: Map<String, List<GalleryItem>> =
            galleryList.groupBy { it.localDate.yearMonth.toString() }
        memos.clear()
        memos.putAll(map)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SaltTheme.colors.background)
            .statusBarsPadding(),
    ) {
        // 全 App 统一的二级页返回栏（与统计页一致）
        TitleBar(
            onBack = {
                navHostController.debouncedPopBackStack()
            },
            text = stringResource(R.string.gallery),
            actions = {
                if (memos.isNotEmpty()) {
                    GalleryDensityToggle(
                        columns = columns,
                        palette = palette,
                        onColumnsChange = { columns = it }
                    )
                }
            }
        )

        if (memos.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = tokens.spaceL, vertical = tokens.spaceS)
                    .navigationBarsPadding(),
            ) {
                GalleryCard(palette = palette) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.dp, SaltTheme.colors.stroke, RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Image,
                                contentDescription = null,
                                tint = palette.subText,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(tokens.spaceM))
                        Text(
                            text = stringResource(R.string.gallery_empty_title),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.text
                        )
                        Text(
                            text = stringResource(R.string.gallery_empty_sub),
                            fontSize = 13.sp,
                            color = palette.subText,
                            modifier = Modifier.padding(top = tokens.spaceS),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            val sortedMonths = memos.toSortedMap(compareByDescending { it })
            val totalPhotos = sortedMonths.values.sumOf { it.size }
            val latestDate = sortedMonths.values.flatten().maxByOrNull { it.localDate }?.localDate
            val latestText = latestDate?.let { "${it.monthValue} 月 ${it.dayOfMonth} 日" } ?: "—"

            // 月份分组 + 吸顶分组头；横向边距放在各 item 内部，
            // 保证吸顶头背景能铺满整行、照片不会从两侧边距里透出来
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(top = tokens.spaceXs, bottom = tokens.space2Xl),
            ) {
                item(key = "overview") {
                    Box(modifier = Modifier.padding(horizontal = tokens.spaceL)) {
                        GalleryCard(palette = palette) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(tokens.spaceL),
                                verticalArrangement = Arrangement.spacedBy(tokens.spaceS),
                            ) {
                                Text(
                                    text = stringResource(R.string.gallery_overview),
                                    fontSize = 11.sp,
                                    fontFamily = DesignMono,
                                    letterSpacing = 1.6.sp,
                                    color = palette.subText
                                )
                                Text(
                                    text = stringResource(R.string.gallery_photos_count, totalPhotos),
                                    fontSize = 24.sp,
                                    fontFamily = DesignMono,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.text
                                )
                                Text(
                                    text = stringResource(
                                        R.string.gallery_overview_sub,
                                        sortedMonths.size,
                                        latestText,
                                    ),
                                    fontSize = 12.sp,
                                    color = palette.subText
                                )
                            }
                        }
                    }
                }

                sortedMonths.forEach { (month, list) ->
                    stickyHeader(key = "header-$month") {
                        GalleryMonthHeader(
                            month = formatGalleryMonth(month),
                            count = list.size,
                            palette = palette
                        )
                    }
                    // 统一 1:1 格子；末行用等宽占位补齐，不再拉满整行
                    val rows = list.chunked(columns)
                    items(
                        count = rows.size,
                        key = { rowIndex -> "row-$month-$columns-$rowIndex" }
                    ) { rowIndex ->
                        val rowItems = rows[rowIndex]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = tokens.spaceL)
                                .padding(bottom = tokens.galleryGap),
                            horizontalArrangement = Arrangement.spacedBy(tokens.galleryGap),
                        ) {
                            rowItems.forEachIndexed { columnIndex, photo ->
                                val absoluteIndex = rowIndex * columns + columnIndex
                                GalleryPhotoCell(
                                    path = photo.path,
                                    palette = palette,
                                    // 相册格子首屏错峰浮现 350ms（仅前 12 格）
                                    modifier = Modifier
                                        .weight(1f)
                                        .motionEnter(
                                            index = absoluteIndex,
                                            kind = MotionEnterKind.Pop,
                                            durationMs = Motion.Viewer,
                                            enabled = absoluteIndex < 12,
                                        ),
                                    onClick = {
                                        val monthImageList = list.map { it.path }
                                        val timestamps = list.map { it.note.note.createTime }
                                        navHostController.navigate(
                                            route = Screen.PictureDisplay(
                                                monthImageList,
                                                absoluteIndex,
                                                timestamps
                                            )
                                        )
                                    }
                                )
                            }
                            repeat(columns - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GalleryCard(
    palette: GalleryPalette,
    content: @Composable ColumnScope.() -> Unit,
) {
    val tokens = LocalDensityTokens.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 1.dp, shape = RoundedCornerShape(16.dp), clip = false)
            .clip(RoundedCornerShape(16.dp))
            .background(palette.card)
            .border(1.dp, SaltTheme.colors.stroke, RoundedCornerShape(16.dp)),
        content = content,
    )
}

/** 吸顶月份分组头：页面底色铺满整行，滚动时照片从其下方穿过不透出。 */
@Composable
private fun GalleryMonthHeader(
    month: String,
    count: Int,
    palette: GalleryPalette,
) {
    val tokens = LocalDensityTokens.current
    Row(
        modifier = Modifier
            // 月份吸顶头淡入
            .motionEnter(kind = MotionEnterKind.Fade, durationMs = Motion.Viewer)
            .fillMaxWidth()
            .background(SaltTheme.colors.background)
            .padding(horizontal = tokens.spaceL)
            .padding(top = tokens.spaceL, bottom = tokens.spaceS),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = month,
            fontSize = 11.sp,
            fontFamily = DesignMono,
            letterSpacing = 1.2.sp,
            fontWeight = FontWeight.Bold,
            color = palette.text,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = stringResource(R.string.gallery_month_count, count),
            fontSize = 11.sp,
            fontFamily = DesignMono,
            color = palette.subText,
        )
    }
}

/** 3 / 4 列密度切换：主题色胶囊分段控件，放在标题栏右侧。 */
@Composable
private fun GalleryDensityToggle(
    columns: Int,
    palette: GalleryPalette,
    onColumnsChange: (Int) -> Unit,
) {
    val tokens = LocalDensityTokens.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(palette.soft)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        listOf(3, 4).forEach { option ->
            val selected = columns == option
            Text(
                text = stringResource(
                    if (option == 3) R.string.gallery_columns_3 else R.string.gallery_columns_4
                ),
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) palette.onBrand else palette.subText,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (selected) palette.brand else Color.Transparent)
                    .clickable { onColumnsChange(option) }
                    .padding(horizontal = tokens.spaceM, vertical = tokens.spaceS)
            )
        }
    }
}

/** 相册格子：统一 1:1 裁切；长图锚定顶部并带长图角标。 */
@Composable
private fun GalleryPhotoCell(
    path: String,
    palette: GalleryPalette,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val tokens = LocalDensityTokens.current
    val aspectState = rememberImageAspectRatio(path)
    val isLong = aspectState.value?.let { it < LONG_IMAGE_MAX_ASPECT } == true
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(12.dp))
            .background(palette.placeholder)
            .clickable { onClick() },
    ) {
        AsyncImage(
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alignment = if (isLong) Alignment.TopCenter else Alignment.Center,
            model = path,
            contentDescription = null,
            onSuccess = { state ->
                aspectState.fillFromDrawable(
                    state.result.drawable.intrinsicWidth,
                    state.result.drawable.intrinsicHeight,
                    path
                )
            }
        )
        if (isLong) {
            LongImageBadge(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(tokens.spaceS)
            )
        }
    }
}
