package com.ldlywt.note.component

// 阶段 4：NoteCard 迁入 shared commonMain。导航/菜单/音频等平台能力以回调与
// slot 注入（onNoteClick/onTagClick/menuContent/audioContent/imageContent），
// 卡片本身（圆角 20dp 白卡、标题、正文 Markdown、标签胶囊、语义色图标、
// 相对时间行）两端共用，视觉与原 Android 版一致。
// 相对时间文案由调用方格式化传入（createTimeText/updateTimeText），
// commonMain 不依赖 java.time；Android 包装层见 app component/NoteCard.kt。

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Comment
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.bean.Note
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.shared.resources.*
import com.ldlywt.note.ui.theme.AppTheme
import com.ldlywt.note.ui.theme.LocalAppPalette
import org.jetbrains.compose.resources.stringResource

enum class NoteCardFrom {
    SEARCH, TAG_DETAIL, COMMON,
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NoteCard(
    noteShowBean: NoteShowBean,
    from: NoteCardFrom = NoteCardFrom.COMMON,
    onCommentClick: ((NoteShowBean) -> Unit)? = null,
    isCanNavigate: Boolean = true,
    highlightText: String = "",
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onSelectedChange: ((Boolean) -> Unit)? = null,
    autoLink: Boolean = true,
    commentCount: Int = 0,
    createTimeText: String = "",
    updateTimeText: String? = null,
    onNoteClick: (Long) -> Unit = {},
    onTagClick: (String) -> Unit = {},
    imageContent: @Composable (Note) -> Unit = { ImageCard(it) },
    audioContent: @Composable (Attachment) -> Unit = {},
    menuContent: @Composable (
        expanded: Boolean,
        anchorX: Int,
        anchorY: Int,
        onDismissRequest: () -> Unit,
    ) -> Unit = { _, _, _, _ -> },
) {

    var openBottomSheet by rememberSaveable { mutableStateOf(false) }
    // 「...」按钮在屏幕内的坐标，用于把菜单精确锚定到按钮位置（而非屏幕底部）
    var menuAnchorX by rememberSaveable { mutableStateOf(0) }
    var menuAnchorY by rememberSaveable { mutableStateOf(0) }
    // 搜索结果默认展开全文，便于右侧位置指示器按全文定位命中位置
    var isExpanded by rememberSaveable { mutableStateOf(from != NoteCardFrom.SEARCH) }
    val note = noteShowBean.note
    val palette = LocalAppPalette.current
    // 卡片总高封顶约 470dp：有图时图片区最高 240dp，正文收紧限行
    // （有标题 3 行 / 无标题 4 行）；无图保持原 8 行。展开后不限行（用户主动操作）。
    val hasImage = note.attachments.any { it.type == Attachment.Type.IMAGE }
    val collapsedMaxLines = when {
        !hasImage -> 8
        note.noteTitle.isNullOrBlank() -> 4
        else -> 3
    }
    Card(
        shape = RoundedCornerShape(20.dp),
        // 浅灰底白卡（与数据管理 / 日历页一致）；深色与风格主题走主题色
        colors = CardDefaults.cardColors(
            containerColor = if (palette.isDark) AppTheme.colors.subBackground else Color.White
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(20.dp))
            .combinedClickable(
                enabled = selectionMode || isCanNavigate,
                onClick = {
                    if (selectionMode) {
                        onSelectedChange?.invoke(!selected)
                    } else {
                        // 普通笔记跳自身详情；评论跳所属原笔记详情，评论就在正文下方
                        onNoteClick(note.parentNoteId ?: note.noteId)
                    }
                },
                onLongClick = {
                    if (selectionMode) {
                        onSelectedChange?.invoke(!selected)
                    } else {
                        openBottomSheet = true
                    }
                },
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            if (!note.noteTitle.isNullOrBlank()) {
                Text(
                    text = note.noteTitle!!,
                    style = AppTheme.textStyles.paragraph.copy(
                        fontSize = 17.sp,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppTheme.colors.text
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
            }
            Box(modifier = Modifier.fillMaxWidth()) {
                MarkdownText(
                    markdown = note.content,
                    maxLines = if (isExpanded) collapsedMaxLines else Int.MAX_VALUE,
                    style = AppTheme.textStyles.paragraph.copy(
                        fontSize = 15.sp,
                        lineHeight = 24.sp,
                        color = AppTheme.colors.text
                    ), onTagClick = {
                        if (from == NoteCardFrom.COMMON && isCanNavigate) {
                            onTagClick(it)
                        }
                    },
                    highlightText = highlightText,
                    autoLink = autoLink
                )
                // 搜索长文时，在正文右侧绘制关键词命中位置标记
                if (from == NoteCardFrom.SEARCH && highlightText.isNotBlank()) {
                    SearchMatchIndicator(
                        text = note.content,
                        keyword = highlightText,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight()
                            .width(6.dp)
                            .padding(end = 2.dp)
                    )
                }
            }
            // 添加展开/收起按钮（有图限行更紧，阈值相应放宽，避免正文被截断却无入口）
            if (note.content.length > (if (hasImage) 120 else 200) ||
                note.content.count { it == '\n' } >= collapsedMaxLines
            ) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isExpanded) stringResource(Res.string.read_more) else stringResource(Res.string.collapse),
                    modifier = Modifier
                        .clickable { isExpanded = !isExpanded }
                        .padding(vertical = 2.dp),
                    color = palette.primary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            if (noteShowBean.parentNote != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AppTheme.colors.background, RoundedCornerShape(12.dp))
//                        .border(1.dp, AppTheme.colors.subText.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = noteShowBean.parentNote.content,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        style = AppTheme.textStyles.paragraph.copy(
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = AppTheme.colors.subText
                        )
                    )
                }
            }

            if (hasImage) {
                Spacer(modifier = Modifier.height(10.dp))
                imageContent(note)
            }

            val audioAttachments = note.attachments.filter { it.type == Attachment.Type.AUDIO }
            if (audioAttachments.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    audioAttachments.forEach { attachment ->
audioContent(attachment)
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            // 卡片底部一行：相对时间 + 标签胶囊（仅展示，正文内 #标签仍可点击跳转）+ 评论数 / 收藏标记 / 更多
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = createTimeText,
                    fontSize = 12.sp,
                    color = AppTheme.colors.subText,
                    maxLines = 1
                )
                val displayTags = noteShowBean.tagList.filter { it.tag.isNotBlank() && !it.isCityTag }
                if (displayTags.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        displayTags.take(2).forEach { tag ->
                            NoteTagChip(
                                text = "#${tag.tag.removePrefix("#")}",
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                        if (displayTags.size > 2) {
                            NoteTagChip(text = "+${displayTags.size - 2}")
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
                if (commentCount > 0) {
                    Spacer(modifier = Modifier.width(10.dp))
                    Icon(
                        imageVector = Icons.Outlined.Comment,
                        contentDescription = stringResource(Res.string.comment_count, commentCount),
                        tint = AppTheme.colors.subText,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = commentCount.toString(),
                        maxLines = 1,
                        softWrap = false,
                        fontSize = 12.sp,
                        color = AppTheme.colors.subText
                    )
                }
                if (note.isCollected) {
                    Spacer(modifier = Modifier.width(10.dp))
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = stringResource(Res.string.note_collect),
                        tint = palette.primary,
                        modifier = Modifier.size(17.dp)
                    )
                }
                if (selectionMode) {
                    Spacer(modifier = Modifier.width(10.dp))
                    Icon(
                        imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (selected) palette.primary else AppTheme.colors.subText,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Spacer(modifier = Modifier.width(6.dp))
                    // 卡片内「...」按钮：点击弹出带图标的浮动菜单
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .onGloballyPositioned { coords ->
                                // 取按钮右下角在屏幕中的坐标作为菜单锚点
                                val p = coords.localToScreen(
                                    Offset(
                                        coords.size.width.toFloat(),
                                        coords.size.height.toFloat()
                                    )
                                )
                                menuAnchorX = p.x.toInt()
                                menuAnchorY = p.y.toInt()
                            }
                            .clickable { openBottomSheet = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreHoriz,
                            contentDescription = stringResource(Res.string.more),
                            tint = AppTheme.colors.subText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            if (updateTimeText != null) {
                Text(
                    modifier = Modifier.padding(top = 4.dp),
                    text = updateTimeText,
                    fontSize = 11.sp,
                    color = AppTheme.colors.subText.copy(alpha = 0.8f),
                    maxLines = 1
                )
            }
        }
    }
    // 浮动菜单：长按与「...」按钮共用，精确锚定在「...」按钮位置（平台层注入）
    menuContent(openBottomSheet, menuAnchorX, menuAnchorY) { openBottomSheet = false }

}

/** 底部标签胶囊：主题色浅底 + 主题色字，仅展示（跳转仍走正文内 #标签）。 */
@Composable
private fun NoteTagChip(text: String, modifier: Modifier = Modifier) {
    val palette = LocalAppPalette.current
    Text(
        text = text,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        color = palette.primary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(palette.soft)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}
