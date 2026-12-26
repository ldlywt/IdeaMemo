package com.ldlywt.note.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.bean.Note
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.moriafly.salt.ui.SaltTheme

@Composable
fun ImageCard(note: Note, navHostController: NavHostController?) {
    val images = note.attachments.filter { it.type == Attachment.Type.IMAGE }
    if (images.isEmpty()) return

    if (images.size == 1) {
        // 单图满卡宽（卡片内边距内），圆角 12，固定 4:3 裁切避免长图撑爆卡片
        AsyncImage(
            model = images[0].path,
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f)
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                    navHostController?.navigate(Screen.PictureDisplay(arrayListOf(images[0].path), 0, listOf(note.createTime)))
                },
            contentScale = ContentScale.Crop
        )
    } else {
        // 多图保持横滑逻辑，仅调样式：间距 8、圆角 12、底部指示点
        val listState = rememberLazyListState()
        val activeIndex by remember {
            derivedStateOf { listState.firstVisibleItemIndex.coerceIn(0, images.lastIndex) }
        }
        val palette = LocalAppPalette.current
        Column {
            LazyRow(
                state = listState,
                modifier = Modifier.height(96.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(count = images.size, key = { index -> images[index].path }) { index ->
                    val path: String = images[index].path
                    AsyncImage(
                        model = path,
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxHeight()
                            .aspectRatio(1f)
                            .zIndex(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                navHostController?.navigate(Screen.PictureDisplay(images.map { it.path }, index, listOf(note.createTime)))
                            },
                        contentScale = ContentScale.Crop
                    )
                }
            }
            // 图片过多时指示点会挤成一排，超过 9 张不再展示
            if (images.size <= 9) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    images.forEachIndexed { index, _ ->
                        Box(
                            modifier = Modifier
                                .size(if (index == activeIndex) 6.dp else 5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (index == activeIndex) palette.primary
                                    else SaltTheme.colors.subText.copy(alpha = 0.3f)
                                )
                        )
                    }
                }
            }
        }
    }
}
