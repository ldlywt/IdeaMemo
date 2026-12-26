package com.ldlywt.note.component

// 阶段 4：CardCalender 本体已迁 shared commonMain，本文件是 Android 薄包装：
// 注入导航、长按菜单（复制/分享/删除）、音频播放、时间文案与 autoLink 设置。

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import com.ldlywt.note.bean.Note
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.utils.SettingsPreferences
import com.ldlywt.note.utils.toMinute

private val CalendarSheetActions = setOf(
    NoteSheetAction.Copy,
    NoteSheetAction.Share,
    NoteSheetAction.Delete,
)

@Composable
fun CardCalender(
    noteShowBean: NoteShowBean,
    navHostController: NavHostController,
    modifier: Modifier = Modifier,
    onNoteDeleted: (NoteShowBean) -> Unit = {},
) {
    val autoLinkEnabled by SettingsPreferences.autoLinkEnabled.collectAsState(true)
    val detailHandler = LocalNoteDetailHandler.current
    CardCalender(
        noteShowBean = noteShowBean,
        modifier = modifier,
        onNoteDeleted = onNoteDeleted,
        createTimeText = noteShowBean.note.createTime.toMinute(),
        autoLink = autoLinkEnabled,
        onNoteClick = { noteId ->
            if (detailHandler?.invoke(noteId) != true) {
                navHostController.navigate(route = Screen.MemoPreview(noteId))
            }
        },
        onTagClick = { tag ->
            navHostController.navigate(Screen.TagDetail(tag))
        },
        onImageClick = { paths, index ->
            navHostController.navigate(
                Screen.PictureDisplay(ArrayList(paths), index, listOf(noteShowBean.note.createTime))
            )
        },
        audioContent = { attachment ->
            AudioPlayerCard(
                attachment = attachment,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        menuContent = { expanded, onDeleted, onDismissRequest ->
            ActionBottomSheet(
                navHostController = navHostController,
                noteShowBean = noteShowBean,
                show = expanded,
                onNoteDeleted = onDeleted,
                actions = CalendarSheetActions,
                onDismissRequest = onDismissRequest,
            )
        },
    )
}

@Composable
fun CalenderImageCard(note: Note, navHostController: NavHostController?) {
    CalenderImageCard(note) { paths, index ->
        navHostController?.navigate(
            Screen.PictureDisplay(ArrayList(paths), index, listOf(note.createTime))
        )
    }
}
