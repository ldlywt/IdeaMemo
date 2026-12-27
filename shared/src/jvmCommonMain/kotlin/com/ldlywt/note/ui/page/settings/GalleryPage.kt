
package com.ldlywt.note.ui.page.settings

import com.ldlywt.note.ui.theme.AppTheme

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import coil3.compose.AsyncImage
import com.kizitonwose.calendar.core.yearMonth
import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.component.LONG_IMAGE_MAX_ASPECT
import com.ldlywt.note.component.LongImageBadge
import com.ldlywt.note.component.TitleBar
import com.ldlywt.note.component.fillFromImageSize
import com.ldlywt.note.component.rememberImageAspectRatio
import com.ldlywt.note.ui.page.LocalMemosState
import com.ldlywt.note.ui.page.home.clickable
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
import com.ldlywt.note.shared.resources.*
import java.time.Instant
import com.ldlywt.note.utils.toKotlinxDate
import com.ldlywt.note.utils.coilImageModel
import kotlinx.datetime.LocalDate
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
    val dark = appPalette.isDark
    return if (dark) {
        GalleryPalette(
            card = AppTheme.colors.subBackground,
            brand = appPalette.primary,
            shadow = Color.Transparent,
            placeholder = AppTheme.colors.subBackground,
            text = AppTheme.colors.text,
            subText = AppTheme.colors.subText,
            soft = appPalette.soft,
            onBrand = appPalette.onStrong,
        )
    } else {
        GalleryPalette(
            card = Color.White,
            brand = appPalette.primary,
            shadow = Color(0x0D1F2329),
            placeholder = Color(0xFFE8E6E1),
            text = AppTheme.colors.text,
            subText = Color(0xFF6B7280),
            soft = appPalette.soft,
            onBrand = appPalette.onStrong,
        )
    }
}

private fun formatGalleryMonth(month: String): String {
    val parts = month.split("-")
    return if (parts.size == 2) {
        "${parts[0]} 年 ${parts[1].toIntOrNull() ?: parts[1]} 月"
    } else {
        month
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GalleryPage(
    navHostController: NavHostController
) {
    val noteState = LocalMemosState.current
    val memos = remember { mutableStateMapOf<String, List<GalleryItem>>() }
    val palette = rememberGalleryPalette()
    // 相册密度：3 / 4 列可切，旋转与进程重建后保持
    var columns by rememberSaveable { mutableIntStateOf(3) }

    LaunchedEffect(Unit) {
        val galleryList = mutableListOf<GalleryItem>()
        noteState.notes.forEach { noteShowBean ->
            val localDate =
                Instant.ofEpochMilli(noteShowBean.note.createTime).atZone(ZoneId.systemDefault())
                    .toLocalDate().toKotlinxDate()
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
            .background(AppTheme.colors.background)
            .statusBarsPadding(),
    ) {
        // 全 App 统一的二级页返回栏（与统计页一致）
        TitleBar(
            onBack = {
                navHostController.debouncedPopBackStack()
            },
            text = stringResource(Res.string.gallery),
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
                    .padding(horizontal = 16.dp, vertical = 8.dp)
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
                        Text(
                            text = "🖼️",
                            style = AppTheme.textStyles.main.copy(fontSize = 56.sp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "暂无图片",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.text
                        )
                        Text(
                            text = "添加笔记时上传图片即可在画廊中查看",
                            fontSize = 13.sp,
                            color = palette.subText,
                            modifier = Modifier.padding(top = 6.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            val sortedMonths = memos.toSortedMap(compareByDescending { it })
            val totalPhotos = sortedMonths.values.sumOf { it.size }
            val latestDate = sortedMonths.values.flatten().maxByOrNull { it.localDate }?.localDate
            val latestText = latestDate?.let { "${it.monthNumber} 月 ${it.dayOfMonth} 日" } ?: "—"

            // 月份分组 + 吸顶分组头；横向边距放在各 item 内部，
            // 保证吸顶头背景能铺满整行、照片不会从两侧边距里透出来
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
            ) {
                item(key = "overview") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        GalleryCard(palette = palette) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "记忆速览",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.brand
                                )
                                Text(
                                    text = "$totalPhotos 张照片",
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.text
                                )
                                Text(
                                    text = "跨越 ${sortedMonths.size} 个月 · 最近更新 $latestText",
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
                                .padding(horizontal = 16.dp)
                                .padding(bottom = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            rowItems.forEachIndexed { columnIndex, photo ->
                                val absoluteIndex = rowIndex * columns + columnIndex
                                GalleryPhotoCell(
                                    path = photo.path,
                                    palette = palette,
                                    modifier = Modifier.weight(1f),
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
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 4.dp,
                shape = RoundedCornerShape(16.dp),
                spotColor = palette.shadow,
                ambientColor = palette.shadow,
            )
            .background(palette.card, RoundedCornerShape(16.dp)),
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppTheme.colors.background)
            .padding(horizontal = 16.dp)
            .padding(top = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = month,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = palette.text,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = "$count 张",
            fontSize = 12.sp,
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
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(palette.soft)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        listOf(3, 4).forEach { option ->
            val selected = columns == option
            Text(
                text = stringResource(
                    if (option == 3) Res.string.gallery_columns_3 else Res.string.gallery_columns_4
                ),
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) palette.onBrand else palette.subText,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (selected) palette.brand else Color.Transparent)
                    .clickable { onColumnsChange(option) }
                    .padding(horizontal = 10.dp, vertical = 4.dp)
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
    val aspectState = rememberImageAspectRatio(path)
    val isLong = aspectState.value?.let { it < LONG_IMAGE_MAX_ASPECT } == true
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(10.dp))
            .background(palette.placeholder)
            .clickable { onClick() },
    ) {
        AsyncImage(
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alignment = if (isLong) Alignment.TopCenter else Alignment.Center,
            model = coilImageModel(path),
            contentDescription = null,
            onSuccess = { state ->
                aspectState.fillFromImageSize(
                    state.result.image.width,
                    state.result.image.height,
                    path
                )
            }
        )
        if (isLong) {
            LongImageBadge(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
            )
        }
    }
}
