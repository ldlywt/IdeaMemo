package com.ldlywt.note.component

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.bean.Note
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.utils.SettingsPreferences
import com.ldlywt.note.utils.toMinute
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.moriafly.salt.ui.SaltTheme
import dev.jeziellago.compose.markdowntext.MarkdownText


@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun CardCalender(
    noteShowBean: NoteShowBean,
    navHostController: NavHostController,
    modifier: Modifier = Modifier,
    onNoteDeleted: (NoteShowBean) -> Unit = {},
) {
    val tokens = LocalDensityTokens.current

    val palette = LocalAppPalette.current
    var openBottomSheet by rememberSaveable { mutableStateOf(false) }
    val note = noteShowBean.note
    val autoLinkEnabled by SettingsPreferences.autoLinkEnabled.collectAsState(true)

    Card(
        shape = RoundedCornerShape(tokens.groupCardCorner),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (palette.isDark) SaltTheme.colors.subBackground else Color.White
        ),
        modifier = modifier
            .padding(horizontal = 13.dp, vertical = tokens.spaceXs + 1.dp)
            .fillMaxWidth()
            .combinedClickable(
                onClick = {
                    navHostController.navigate(route = Screen.MemoPreview(noteShowBean.note.noteId))
                },
                onLongClick = {
                    openBottomSheet = true
                },
            ),
    ) {

        Column(
            modifier = Modifier.padding(15.dp)
        ) {
            Text(
                text = note.createTime.toMinute(),
                style = SaltTheme.textStyles.paragraph.copy(fontSize = 14.5.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
            )
            Spacer(modifier = Modifier.height(9.dp))
            if (!note.noteTitle.isNullOrEmpty()) {
                Text(
                    text = note.noteTitle ?: "",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold),
                    color = palette.primary,
                )
                Spacer(modifier = Modifier.height(tokens.spaceXs))
            }
            
            MarkdownText(
                markdown = note.content, 
                style = SaltTheme.textStyles.paragraph.copy(fontSize = 15.sp, lineHeight = 22.sp),
                maxLines = 5, 
                onTagClick = {
                    navHostController.navigate(Screen.TagDetail(it))
                },
                autoLink = autoLinkEnabled,
            )
            
            if (note.attachments.any { it.type == Attachment.Type.IMAGE }) {
                Spacer(modifier = Modifier.height(tokens.spaceS))
                CalenderImageCard(note, navHostController)
            }

            // 录音附件：与首页 NoteCard 保持一致，点击即可播放/暂停
            val audioAttachments = note.attachments.filter { it.type == Attachment.Type.AUDIO }
            if (audioAttachments.isNotEmpty()) {
                Spacer(modifier = Modifier.height(tokens.spaceS))
                Column(verticalArrangement = Arrangement.spacedBy(tokens.spaceS - 2.dp)) {
                    audioAttachments.forEach { attachment ->
                        AudioPlayerCard(
                            attachment = attachment,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(tokens.spaceXs))
        }
    }

    // 日历页长按只保留「复制 / 分享 / 删除」，删除后数据进回收站并从当前列表移除
    ActionBottomSheet(
        navHostController = navHostController,
        noteShowBean = noteShowBean,
        show = openBottomSheet,
        onNoteDeleted = { onNoteDeleted(noteShowBean) },
        actions = CalendarSheetActions,
        onDismissRequest = {
            openBottomSheet = false
        }
    )
}

private val CalendarSheetActions = setOf(
    NoteSheetAction.Copy,
    NoteSheetAction.Share,
    NoteSheetAction.Delete,
)

@Composable
fun CalenderImageCard(note: Note, navHostController: NavHostController?) {
    val tokens = LocalDensityTokens.current
    val images = note.attachments.filter { it.type == Attachment.Type.IMAGE }
    if (images.isEmpty()) return

    if (images.size == 1) {
        Box(
            modifier = Modifier
                .size(66.dp)
                .clip(RoundedCornerShape(tokens.iconBoxCorner))
                .clickable {
                    navHostController?.navigate(Screen.PictureDisplay(arrayListOf(images[0].path), 0, listOf(note.createTime)))
                }
        ) {
            AsyncImage(
                model = images[0].path,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    } else {
        LazyRow(
            modifier = Modifier.height(48.dp),
            horizontalArrangement = Arrangement.spacedBy(tokens.spaceS - 2.dp)
        ) {
            itemsIndexed(items = images, key = { _, attachment -> attachment.path }) { index, attachment ->
                AsyncImage(
                    model = attachment.path,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(tokens.iconBoxCorner))
                        .clickable {
                            navHostController?.navigate(Screen.PictureDisplay(images.map { it.path }, index, listOf(note.createTime)))
                        },
                    contentScale = ContentScale.Crop
                )
            }
        }
    }
}
