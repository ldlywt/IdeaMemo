package com.ldlywt.note.component

// 阶段 4：CardCalender 迁入 shared commonMain（日历页笔记卡，圆角 20dp 白卡、
// Markdown 正文、图片横滑）。导航/长按菜单/音频以回调与 slot 注入，
// 时间文案与 autoLink 由调用方传入；Android 包装见 app component/CardCalender.kt。

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.bean.Note
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.ui.theme.AppTheme
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.utils.coilImageModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun CardCalender(
    noteShowBean: NoteShowBean,
    modifier: Modifier = Modifier,
    onNoteDeleted: (NoteShowBean) -> Unit = {},
    createTimeText: String = "",
    autoLink: Boolean = true,
    onNoteClick: (Long) -> Unit = {},
    onTagClick: (String) -> Unit = {},
    onImageClick: (paths: List<String>, index: Int) -> Unit = { _, _ -> },
    audioContent: @Composable (Attachment) -> Unit = {},
    menuContent: @Composable (
        expanded: Boolean,
        onNoteDeleted: () -> Unit,
        onDismissRequest: () -> Unit,
    ) -> Unit = { _, _, _ -> },
) {

    val palette = LocalAppPalette.current
    var openBottomSheet by rememberSaveable { mutableStateOf(false) }
    val note = noteShowBean.note

    Card(
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (palette.isDark) AppTheme.colors.subBackground else Color.White
        ),
        modifier = modifier
            .padding(horizontal = 16.dp, vertical = 5.dp)
            .fillMaxWidth()
            .combinedClickable(
                onClick = {
                    onNoteClick(noteShowBean.note.noteId)
                },
                onLongClick = {
                    openBottomSheet = true
                },
            ),
    ) {

        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            Text(
                text = createTimeText,
                style = AppTheme.textStyles.paragraph.copy(fontWeight = FontWeight.SemiBold),
            )
            Spacer(modifier = Modifier.height(10.dp))
            if (!note.noteTitle.isNullOrEmpty()) {
                Text(
                    text = note.noteTitle ?: "",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.primary,
                )
                Spacer(modifier = Modifier.height(4.dp))
            }
            
            MarkdownText(
                markdown = note.content, 
                style = AppTheme.textStyles.paragraph.copy(fontSize = 15.sp, lineHeight = 24.sp),
                maxLines = 5, 
                onTagClick = {
                    onTagClick(it)
                },
                autoLink = autoLink,
            )
            
            if (note.attachments.any { it.type == Attachment.Type.IMAGE }) {
                Spacer(modifier = Modifier.height(8.dp))
                CalenderImageCard(note, onImageClick)
            }

            // 录音附件：与首页 NoteCard 保持一致，点击即可播放/暂停
            val audioAttachments = note.attachments.filter { it.type == Attachment.Type.AUDIO }
            if (audioAttachments.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    audioAttachments.forEach { attachment ->
                        audioContent(attachment)
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }

    // 日历页长按菜单（复制/分享/删除）由平台层注入
    menuContent(openBottomSheet, { onNoteDeleted(noteShowBean) }) { openBottomSheet = false }
}

@Composable
fun CalenderImageCard(note: Note, onImageClick: (paths: List<String>, index: Int) -> Unit = { _, _ -> }) {
    val images = note.attachments.filter { it.type == Attachment.Type.IMAGE }
    if (images.isEmpty()) return

    if (images.size == 1) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                    onImageClick(listOf(images[0].path), 0)
                }
        ) {
            AsyncImage(
                model = coilImageModel(images[0].path),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    } else {
        LazyRow(
            modifier = Modifier.height(60.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            itemsIndexed(items = images, key = { _, attachment -> attachment.path }) { index, attachment ->
                AsyncImage(
                    model = coilImageModel(attachment.path),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            onImageClick(images.map { it.path }, index)
                        },
                    contentScale = ContentScale.Crop
                )
            }
        }
    }
}
