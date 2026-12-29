package com.ldlywt.note.component

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.ldlywt.note.ui.motion.Motion
import com.ldlywt.note.ui.motion.MotionEnterKind
import com.ldlywt.note.ui.motion.motionEnter
import com.ldlywt.note.ui.motion.pressScale
import com.ldlywt.note.ui.motion.rememberMotionHaptics
import com.ldlywt.note.ui.motion.sharedNoteBounds
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.ldlywt.note.utils.toMinute
import com.ldlywt.note.utils.toTime
import com.moriafly.salt.ui.SaltTheme
import dev.jeziellago.compose.markdowntext.MarkdownText
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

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
    /** 首屏错峰入场序号（0..7 播，-1 不播；滚动区传 -1 防重播）。 */
    enterIndex: Int = -1,
) {

    var openBottomSheet by rememberSaveable { mutableStateOf(false) }
    // 「...」按钮在屏幕内的坐标，用于把菜单精确锚定到按钮位置（而非屏幕底部）
    var menuAnchorX by rememberSaveable { mutableStateOf(0) }
    var menuAnchorY by rememberSaveable { mutableStateOf(0) }
    // 搜索结果默认展开全文，便于右侧位置指示器按全文定位命中位置
    var isExpanded by rememberSaveable { mutableStateOf(from != NoteCardFrom.SEARCH) }
    val note = noteShowBean.note
    val palette = LocalAppPalette.current
    val density = LocalDensityTokens.current
    // 卡片总高封顶约 470dp：有图时图片区最高 240dp，正文收紧限行
    // （有标题 3 行 / 无标题 4 行）；无图保持原 8 行。展开后不限行（用户主动操作）。
    val hasImage = note.attachments.any { it.type == Attachment.Type.IMAGE }
    val collapsedMaxLines = when {
        !hasImage -> 8
        note.noteTitle.isNullOrBlank() -> 4
        else -> 3
    }
    val pressInteraction = remember { MutableInteractionSource() }
    val motionHaptics = rememberMotionHaptics()
    Card(
        shape = RoundedCornerShape(density.noteCardCorner),
        // 浅灰底白卡（与数据管理 / 日历页一致）；深色与风格主题走主题色
        colors = CardDefaults.cardColors(
            containerColor = SaltTheme.colors.subBackground
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, SaltTheme.colors.stroke),
        modifier = Modifier
            // 首屏错峰浮起 420ms/卡、35ms 间隔最多 8 张；按压缩放 0.96·120ms
            .motionEnter(
                index = enterIndex.coerceAtLeast(0),
                kind = MotionEnterKind.Up,
                durationMs = Motion.Card,
                enabled = enterIndex in 0 until Motion.StaggerMax,
            )
            .pressScale(pressInteraction)
            .sharedNoteBounds(note.noteId)
            .padding(horizontal = density.noteCardOuterH, vertical = density.noteCardOuterV)
            .clip(RoundedCornerShape(density.noteCardCorner))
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
                    motionHaptics.longPress()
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
                .padding(horizontal = density.noteCardPaddingH, vertical = density.noteCardPaddingV)
        ) {
            if (!note.noteTitle.isNullOrBlank()) {
                Text(
                    text = note.noteTitle!!,
                    style = SaltTheme.textStyles.paragraph.copy(
                        fontSize = 16.sp,
                        lineHeight = 23.sp,
                        fontWeight = FontWeight.Bold,
                        color = SaltTheme.colors.text
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(density.noteCardSmallGap))
            }
            Box(modifier = Modifier.fillMaxWidth()) {
                MarkdownText(
                    markdown = note.content,
                    maxLines = if (isExpanded) collapsedMaxLines else Int.MAX_VALUE,
                    style = SaltTheme.textStyles.paragraph.copy(
                        fontSize = 15.sp,
                        lineHeight = 25.sp,
                        color = SaltTheme.colors.text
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
            // 添加展开/收起按钮（有图限行更紧，阈值相应放宽，避免正文被截断却无入口）
            if (note.content.length > (if (hasImage) 120 else 200) ||
                note.content.count { it == '\n' } >= collapsedMaxLines
            ) {
                Spacer(modifier = Modifier.height(density.noteCardSmallGap))
                Text(
                    text = if (isExpanded) stringResource(R.string.read_more) else stringResource(R.string.collapse),
                    modifier = Modifier
                        .clickable { isExpanded = !isExpanded }
                        .padding(vertical = 2.dp),
                    color = palette.primary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            if (noteShowBean.parentNote != null) {
                Spacer(modifier = Modifier.height(density.noteCardBlockGap))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SaltTheme.colors.background, RoundedCornerShape(12.dp))
                        .border(1.dp, SaltTheme.colors.stroke, RoundedCornerShape(12.dp))
//                        .border(1.dp, SaltTheme.colors.subText.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
//                        .clickable {
//                            navHostController.navigate(route = Screen.InputDetail(noteShowBean.parentNote.noteId))
//                        }
                        .padding(density.spaceM)
                ) {
                    Text(
                        text = noteShowBean.parentNote.content,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        style = SaltTheme.textStyles.paragraph.copy(
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = SaltTheme.colors.subText
                        )
                    )
                }
            }

            if (hasImage) {
                Spacer(modifier = Modifier.height(density.noteCardBlockGap))
                ImageCard(note, navHostController)
            }

            val audioAttachments = note.attachments.filter { it.type == Attachment.Type.AUDIO }
            if (audioAttachments.isNotEmpty()) {
                Spacer(modifier = Modifier.height(density.noteCardBlockGap))
                Column(verticalArrangement = Arrangement.spacedBy(density.spaceS)) {
                    audioAttachments.forEach { attachment ->
                        AudioPlayerCard(
                            attachment = attachment,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(density.noteCardFooterGap))
            // 卡片底部一行：相对时间 + 标签胶囊（仅展示，正文内 #标签仍可点击跳转）+ 评论数 / 收藏标记 / 更多
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = relativeNoteTime(note.createTime),
                    fontSize = 11.sp,
                    fontFamily = DesignMono,
                    color = SaltTheme.colors.subText,
                    maxLines = 1
                )
                // 历史数据里同一标签可能同时以「#碎碎记」和「碎碎记」两种形式关联，
                // 展示时按去掉前导 # 的规范名去重，避免底部出现两个相同胶囊。
                val displayTags = noteShowBean.tagList
                    .filter { it.tag.isNotBlank() && !it.isCityTag }
                    .distinctBy { it.tag.trim().removePrefix("#") }
                if (displayTags.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(density.spaceS))
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(density.spaceS),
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
                    Spacer(modifier = Modifier.width(density.sectionGap))
                    Icon(
                        imageVector = Icons.Outlined.Comment,
                        contentDescription = stringResource(R.string.comment_count, commentCount),
                        tint = SaltTheme.colors.subText,
                        modifier = Modifier.size(density.iconGlyph - 4.dp)
                    )
                    Spacer(modifier = Modifier.width(density.spaceXs - 1.dp))
                    Text(
                        text = commentCount.toString(),
                        maxLines = 1,
                        softWrap = false,
                        fontSize = 12.sp,
                        color = SaltTheme.colors.subText
                    )
                }
                if (note.isCollected) {
                    Spacer(modifier = Modifier.width(density.sectionGap))
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = stringResource(R.string.note_collect),
                        tint = palette.primary,
                        // 收藏星标点亮弹跳 220ms
                        modifier = Modifier
                            .motionEnter(kind = MotionEnterKind.Pop, durationMs = Motion.Chip)
                            .size(17.dp)
                    )
                }
                if (selectionMode) {
                    Spacer(modifier = Modifier.width(density.sectionGap))
                    Icon(
                        imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (selected) palette.primary else SaltTheme.colors.subText,
                        modifier = Modifier
                            .motionEnter(kind = MotionEnterKind.Pop, durationMs = Motion.Chip, enabled = selected)
                            .size(density.iconGlyph + 2.dp)
                    )
                } else {
                    Spacer(modifier = Modifier.width(density.spaceS))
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
                            contentDescription = stringResource(R.string.more),
                            tint = SaltTheme.colors.subText,
                            modifier = Modifier.size(density.iconGlyph)
                        )
                    }
                }
            }
            if (note.updateTime - note.createTime > 1000) {
                Text(
                    modifier = Modifier.padding(top = density.spaceXs),
                    text = stringResource(
                        R.string.updated_at,
                        relativeNoteTime(note.updateTime)
                    ),
                    fontSize = 11.sp,
                    color = SaltTheme.colors.subText.copy(alpha = 0.8f),
                    maxLines = 1
                )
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

/** 底部标签胶囊：主题色浅底 + 主题色字，仅展示（跳转仍走正文内 #标签）。 */
@Composable
private fun NoteTagChip(text: String, modifier: Modifier = Modifier) {
    val density = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    Text(
        text = text,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = palette.primary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .clip(RoundedCornerShape(DesignRadius.Tag))
            .background(palette.soft)
            .padding(horizontal = 9.dp, vertical = 3.dp)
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
        days == 0L -> stringResource(R.string.note_time_today, hourMinute)
        days == 1L -> stringResource(R.string.note_time_yesterday, hourMinute)
        days in 2L..30L -> stringResource(R.string.note_time_days_ago, days.toInt(), hourMinute)
        else -> timeMillis.toTime()
    }
}
