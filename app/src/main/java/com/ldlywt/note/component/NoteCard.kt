package com.ldlywt.note.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Comment
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.utils.toTime
import com.ldlywt.note.ui.glass.GlassTheme
import dev.jeziellago.compose.markdowntext.MarkdownText

enum class NoteCardFrom {
    SEARCH, TAG_DETAIL, COMMON,
}

@OptIn(ExperimentalFoundationApi::class)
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

    var openBottomSheet by rememberSaveable { mutableStateOf(false) }
    // 「...」按钮在屏幕内的坐标，用于把菜单精确锚定到按钮位置（而非屏幕底部）
    var menuAnchorX by rememberSaveable { mutableStateOf(0) }
    var menuAnchorY by rememberSaveable { mutableStateOf(0) }
    // 搜索结果默认展开全文，便于右侧位置指示器按全文定位命中位置
    var isExpanded by rememberSaveable { mutableStateOf(from != NoteCardFrom.SEARCH) }
    val note = noteShowBean.note
    val pressInteraction = remember { MutableInteractionSource() }
    val pressed by pressInteraction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = GlassBouncySpring,
        label = "noteCardPress",
    )
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .graphicsLayer { scaleX = pressScale; scaleY = pressScale }
            .glassSurface(RoundedCornerShape(20.dp))
            .combinedClickable(
                interactionSource = pressInteraction,
                indication = null,
                enabled = selectionMode || isCanNavigate,
                onClick = {
                    if (selectionMode) {
                        onSelectedChange?.invoke(!selected)
                    } else {
                        // 普通笔记跳自身详情；评论跳所属原笔记详情，评论就在正文下方
                        val targetId = note.parentNoteId ?: note.noteId
                        navHostController.navigate(route = Screen.MemoPreview(targetId))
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
                .padding(12.dp)
        ) {
            if (!note.noteTitle.isNullOrBlank()) {
                Text(
                    text = note.noteTitle!!,
                    style = GlassTheme.textStyles.paragraph.copy(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = GlassTheme.colors.text
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
            }
            Box(modifier = Modifier.fillMaxWidth()) {
                MarkdownText(
                    markdown = note.content,
                    maxLines = if (isExpanded) 8 else Int.MAX_VALUE,
                    style = GlassTheme.textStyles.paragraph.copy(
                        fontSize = 16.sp,
                        lineHeight = 26.sp,
                        color = GlassTheme.colors.text
                    ), onTagClick = {
                        if (from == NoteCardFrom.COMMON && isCanNavigate) {
                            navHostController.navigate(Screen.TagDetail(it))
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
            // 添加展开/收起按钮
            if (note.content.length > 200) {
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = if (isExpanded) stringResource(R.string.read_more) else stringResource(R.string.collapse),
                    modifier = Modifier
                        .clickable { isExpanded = !isExpanded },
                    color = Color.Blue.copy(alpha = 0.5f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            if (noteShowBean.parentNote != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Gray.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
//                        .border(1.dp, GlassTheme.colors.subText.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
//                        .clickable {
//                            navHostController.navigate(route = Screen.InputDetail(noteShowBean.parentNote.noteId))
//                        }
                        .padding(8.dp)
                ) {
                    Text(
                        text = noteShowBean.parentNote.content,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        style = GlassTheme.textStyles.paragraph.copy(
                            fontSize = 13.sp,
                            color = GlassTheme.colors.subText
                        )
                    )
                }
            }

            if (note.attachments.any { it.type == Attachment.Type.IMAGE }) {
                Spacer(modifier = Modifier.height(8.dp))
                ImageCard(note, navHostController)
            }

            val audioAttachments = note.attachments.filter { it.type == Attachment.Type.AUDIO }
            if (audioAttachments.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    audioAttachments.forEach { attachment ->
                        AudioPlayerCard(
                            attachment = attachment,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        modifier = Modifier.padding(start = 2.dp),
                        text = note.createTime.toTime(),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.outline,
                    )
                    if (note.updateTime - note.createTime > 1000) {
                        Text(
                            modifier = Modifier.padding(start = 2.dp),
                            text = stringResource(
                                R.string.updated_at,
                                note.updateTime.toTime()
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.outline,
                        )
                    }
                    if (commentCount > 0) {
                        Row(
                            modifier = Modifier.padding(start = 2.dp, top = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Comment,
                                contentDescription = null,
                                tint = GlassTheme.colors.highlight,
                                modifier = Modifier.size(12.dp),
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = stringResource(R.string.comment_count, commentCount),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = GlassTheme.colors.highlight,
                            )
                        }
                    }
                }
                if (selectionMode) {
                    Icon(
                        imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (selected) GlassTheme.colors.highlight else GlassTheme.colors.subText,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                } else {
                    // 卡片内「...」按钮：点击弹出带图标的浮动菜单
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .onGloballyPositioned { coords ->
                                // 取按钮右下角在屏幕中的坐标作为菜单锚点
                                val p = coords.localToScreen(
                                    androidx.compose.ui.geometry.Offset(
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
                            contentDescription = stringResource(com.ldlywt.note.R.string.more),
                            tint = GlassTheme.colors.subText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
    // 浮动菜单：长按与「...」按钮共用，精确锚定在「...」按钮位置
    NoteActionMenu(
        expanded = openBottomSheet,
        navHostController = navHostController,
        noteShowBean = noteShowBean,
        anchorX = menuAnchorX,
        anchorY = menuAnchorY,
        onCommentClick = onCommentClick,
        onDismissRequest = { openBottomSheet = false }
    )

}