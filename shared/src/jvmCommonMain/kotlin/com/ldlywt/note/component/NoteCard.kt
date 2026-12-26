package com.ldlywt.note.component

// 阶段 4：NoteCard 本体已迁 shared commonMain（回调/slot 解耦），
// 本文件是 Android 薄包装：注入导航、浮动菜单、音频播放与相对时间文案，
// 保持原签名，页面调用点零改动。阶段 5 页面迁移后删除本包装。

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.shared.resources.*
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.utils.toMinute
import com.ldlywt.note.utils.toTime
import org.jetbrains.compose.resources.stringResource
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

@Composable
fun NoteCard(
    noteShowBean: NoteShowBean,
    navHostController: NavHostController,
    from: NoteCardFrom = NoteCardFrom.COMMON,
    onCommentClick: ((NoteShowBean) -> Unit)? = null,
    isCanNavigate: Boolean = true,
    highlightText: String = "",
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onSelectedChange: ((Boolean) -> Unit)? = null,
    autoLink: Boolean = true,
    commentCount: Int = 0,
) {
    val note = noteShowBean.note
    val detailHandler = LocalNoteDetailHandler.current
    NoteCard(
        noteShowBean = noteShowBean,
        from = from,
        onCommentClick = onCommentClick,
        isCanNavigate = isCanNavigate,
        highlightText = highlightText,
        selectionMode = selectionMode,
        selected = selected,
        onSelectedChange = onSelectedChange,
        autoLink = autoLink,
        commentCount = commentCount,
        createTimeText = relativeNoteTime(note.createTime),
        updateTimeText = if (note.updateTime - note.createTime > 1000) {
            stringResource(Res.string.updated_at, relativeNoteTime(note.updateTime))
        } else {
            null
        },
        onNoteClick = { targetId ->
            if (detailHandler?.invoke(targetId) != true) {
                navHostController.navigate(route = Screen.MemoPreview(targetId))
            }
        },
        onTagClick = { tag ->
            navHostController.navigate(Screen.TagDetail(tag))
        },
        imageContent = { imageNote ->
            ImageCard(imageNote, navHostController)
        },
        audioContent = { attachment ->
            AudioPlayerCard(
                attachment = attachment,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        menuContent = { expanded, anchorX, anchorY, onDismissRequest ->
            NoteActionMenu(
                expanded = expanded,
                navHostController = navHostController,
                noteShowBean = noteShowBean,
                anchorX = anchorX,
                anchorY = anchorY,
                onCommentClick = onCommentClick,
                onDismissRequest = onDismissRequest,
            )
        },
    )
}

/** 相对时间：今天 / 昨天 / x 天前 + 时分；超过 30 天或未来时间回退完整日期。 */
@Composable
private fun relativeNoteTime(timeMillis: Long): String {
    val zone = ZoneId.systemDefault()
    val date = Instant.ofEpochMilli(timeMillis).atZone(zone).toLocalDate()
    val days = ChronoUnit.DAYS.between(date, LocalDate.now(zone))
    val hourMinute = timeMillis.toMinute()
    return when {
        days == 0L -> stringResource(Res.string.note_time_today, hourMinute)
        days == 1L -> stringResource(Res.string.note_time_yesterday, hourMinute)
        days in 2L..30L -> stringResource(Res.string.note_time_days_ago, days.toInt(), hourMinute)
        else -> timeMillis.toTime()
    }
}
