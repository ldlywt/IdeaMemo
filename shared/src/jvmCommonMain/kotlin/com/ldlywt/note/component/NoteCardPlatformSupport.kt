package com.ldlywt.note.component

// NoteCard 的平台侧公共能力（Android / 桌面共用）。
//
// 阶段 5 页面层搬进 shared 后，原 Android NoteCard 薄包装（负责注入相对时间文案和
// 「...」浮动菜单）被删除，各页面直接调用 commonMain 版 NoteCard：
// createTimeText 默认空串、menuContent 默认空实现，导致卡片底部时间变空白、
// 点「...」毫无反应。本文件把这两件事补成公共实现，供各列表页复用。

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import com.ldlywt.note.bean.Note
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.shared.resources.Res
import com.ldlywt.note.shared.resources.note_time_days_ago
import com.ldlywt.note.shared.resources.note_time_today
import com.ldlywt.note.shared.resources.note_time_yesterday
import com.ldlywt.note.shared.resources.updated_at
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.utils.toMinute
import com.ldlywt.note.utils.toTime
import org.jetbrains.compose.resources.stringResource
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** 卡片底部左侧：今天 / 昨天 / x 天前 + 时分，超过 30 天或未来时间回退完整日期。 */
@Composable
fun noteCreateTimeText(note: Note): String = relativeNoteTime(note.createTime)

/** 卡片底部第二行：「最后编辑于 …」，仅在确实编辑过时返回文案。 */
@Composable
fun noteUpdateTimeText(note: Note): String? =
    if (note.updateTime - note.createTime > 1000) {
        stringResource(Res.string.updated_at, relativeNoteTime(note.updateTime))
    } else {
        null
    }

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

/**
 * 列表页通用笔记卡片：相对时间文案 + 「...」浮动菜单 + 点卡片进详情 + 点正文标签跳标签页。
 *
 * 只读列表页（搜索 / 标签 / 年份 / 日期范围 / 地点）没有评论输入框，
 * 因此默认把「评论」项从菜单里裁掉，避免出现点了没反应的菜单项。
 */
@Composable
fun NoteCardWithMenu(
    noteShowBean: NoteShowBean,
    navHostController: NavHostController,
    from: NoteCardFrom = NoteCardFrom.COMMON,
    highlightText: String = "",
    actions: Set<NoteSheetAction> = NoteSheetAction.All - NoteSheetAction.Comment,
) {
    NoteCard(
        noteShowBean = noteShowBean,
        from = from,
        highlightText = highlightText,
        createTimeText = noteCreateTimeText(noteShowBean.note),
        updateTimeText = noteUpdateTimeText(noteShowBean.note),
        onNoteClick = { navHostController.navigate(Screen.MemoPreview(it)) },
        onTagClick = { navHostController.navigate(Screen.TagDetail(it)) },
        menuContent = { expanded, anchorX, anchorY, onDismissRequest ->
            NoteActionMenu(
                expanded = expanded,
                navHostController = navHostController,
                noteShowBean = noteShowBean,
                anchorX = anchorX,
                anchorY = anchorY,
                onDismissRequest = onDismissRequest,
                actions = actions,
            )
        },
    )
}
