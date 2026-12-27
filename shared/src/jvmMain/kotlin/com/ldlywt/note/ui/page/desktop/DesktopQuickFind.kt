package com.ldlywt.note.ui.page.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.shared.resources.*
import com.ldlywt.note.ui.theme.AppTheme
import com.ldlywt.note.ui.theme.LocalAppPalette
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import org.jetbrains.compose.resources.stringResource

/**
 * 快速查找浮层（Memos 式改版阶段 1，Ctrl+K / 左栏「快速查找」打开）。
 *
 * 位置：shared 的 jvmMain——只参与桌面 target 编译，手机端全屏 SearchPage 不变。
 * 数据为 Shell 传入的 LocalMemosState 全量笔记（不含回收站），本地即时过滤
 * 标题/正文/#标签，空查询展示最近笔记；↑/↓ 移动高亮、Enter 打开进右栏、
 * Esc 或点击遮罩关闭。完整搜索（历史/高亮）仍走 Ctrl+F 的 SearchPage。
 */
private const val QUICK_FIND_MAX_RESULTS = 12

@Composable
internal fun DesktopQuickFind(
    notes: List<NoteShowBean>,
    onDismiss: () -> Unit,
    onOpenNote: (Long) -> Unit,
) {
    val palette = LocalAppPalette.current
    var query by remember { mutableStateOf("") }
    var highlighted by remember { mutableIntStateOf(0) }
    val focusRequester = remember { FocusRequester() }
    val listState = rememberLazyListState()

    val results = remember(notes, query) {
        val keyword = query.trim().removePrefix("#")
        val matched = if (keyword.isEmpty()) {
            notes
        } else {
            notes.filter { bean ->
                bean.doesMatchSearchQuery(keyword) ||
                    bean.tagList.any {
                        it.tag.removePrefix("#").contains(keyword, ignoreCase = true)
                    }
            }
        }
        matched.take(QUICK_FIND_MAX_RESULTS)
    }
    // 查询变化后高亮回到第一条，避免 Enter 打开已不在列表里的旧位置
    LaunchedEffect(query) { highlighted = 0 }
    LaunchedEffect(highlighted) {
        if (results.isNotEmpty()) {
            listState.animateScrollToItem(highlighted.coerceIn(0, results.lastIndex))
        }
    }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    fun openHighlighted() {
        val bean = results.getOrNull(highlighted) ?: return
        onOpenNote(bean.note.noteId)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.32f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            )
            .padding(top = 72.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(AppTheme.colors.popup)
                .border(0.5.dp, AppTheme.colors.stroke, RoundedCornerShape(16.dp))
                // 卡片内点击不穿透到遮罩关闭
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = stringResource(Res.string.desktop_quick_find),
                    tint = palette.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester)
                        .onPreviewKeyEvent { event ->
                            if (event.type != KeyEventType.KeyDown) {
                                false
                            } else when (event.key) {
                                Key.DirectionDown -> {
                                    if (results.isNotEmpty()) {
                                        highlighted = (highlighted + 1)
                                            .coerceAtMost(results.lastIndex)
                                    }
                                    true
                                }
                                Key.DirectionUp -> {
                                    highlighted = (highlighted - 1).coerceAtLeast(0)
                                    true
                                }
                                Key.Enter, Key.NumPadEnter -> {
                                    openHighlighted()
                                    true
                                }
                                Key.Escape -> {
                                    onDismiss()
                                    true
                                }
                                else -> false
                            }
                        },
                    textStyle = AppTheme.textStyles.paragraph.copy(
                        fontSize = 15.sp,
                        color = AppTheme.colors.text,
                    ),
                    cursorBrush = SolidColor(palette.primary),
                    decorationBox = { innerTextField ->
                        Box {
                            if (query.isEmpty()) {
                                Text(
                                    text = stringResource(Res.string.desktop_quick_find_hint),
                                    fontSize = 15.sp,
                                    color = AppTheme.colors.subText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            innerTextField()
                        }
                    },
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Esc",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.colors.subText,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(AppTheme.colors.subText.copy(alpha = 0.10f))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                )
            }
            HorizontalDivider(color = AppTheme.colors.stroke)
            if (query.isBlank() && results.isNotEmpty()) {
                Text(
                    text = stringResource(Res.string.desktop_quick_find_recent),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.colors.subText,
                    modifier = Modifier.padding(start = 14.dp, top = 10.dp, bottom = 2.dp),
                )
            }
            if (results.isEmpty()) {
                Text(
                    text = stringResource(Res.string.desktop_quick_find_empty),
                    fontSize = 13.5.sp,
                    color = AppTheme.colors.subText,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 18.dp),
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .padding(vertical = 6.dp),
                ) {
                    itemsIndexed(
                        results,
                        key = { _, bean -> bean.note.noteId },
                    ) { index, bean ->
                        QuickFindRow(
                            bean = bean,
                            highlighted = index == highlighted,
                            onHover = { highlighted = index },
                            onClick = { onOpenNote(bean.note.noteId) },
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@Composable
private fun QuickFindRow(
    bean: NoteShowBean,
    highlighted: Boolean,
    onHover: () -> Unit,
    onClick: () -> Unit,
) {
    val palette = LocalAppPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    LaunchedEffect(hovered) { if (hovered) onHover() }

    val title = bean.note.noteTitle?.takeIf { it.isNotBlank() }
        ?: bean.note.content.lineSequence().firstOrNull { it.isNotBlank() }?.trim()
        ?: ""
    val tags = bean.tagList.filter { it.tag.isNotBlank() && !it.isCityTag }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 1.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (highlighted) palette.soft else Color.Transparent)
            .hoverable(interactionSource)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium,
                color = AppTheme.colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (tags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = tags.take(3).joinToString("  ") {
                        "#${it.tag.removePrefix("#")}"
                    },
                    fontSize = 11.5.sp,
                    color = palette.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (bean.note.isCollected) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Outlined.Star,
                contentDescription = stringResource(Res.string.nav_favorite),
                tint = palette.primary,
                modifier = Modifier.size(15.dp),
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = remember(bean.note.createTime) {
                formatQuickFindDate(bean.note.createTime)
            },
            fontSize = 11.5.sp,
            color = AppTheme.colors.subText,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** 结果日期：今天只显时间，今年 MM-dd，跨年 yyyy-MM-dd。 */
private fun formatQuickFindDate(millis: Long): String {
    val zone = ZoneId.systemDefault()
    val dateTime = Instant.ofEpochMilli(millis).atZone(zone)
    val today = LocalDate.now(zone)
    val pattern = when {
        dateTime.toLocalDate() == today -> "HH:mm"
        dateTime.year == today.year -> "MM-dd"
        else -> "yyyy-MM-dd"
    }
    return dateTime.format(DateTimeFormatter.ofPattern(pattern))
}
