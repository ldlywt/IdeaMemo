package com.ldlywt.note.component

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.ui.page.LocalMemosViewModel
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.utils.BackUp
import com.ldlywt.note.utils.ExportMarkDownContract
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.TopicUtils
import com.ldlywt.note.utils.copy
import com.ldlywt.note.utils.lunchIo
import com.ldlywt.note.utils.str
import com.ldlywt.note.utils.toTime
import com.ldlywt.note.utils.toast
import com.ldlywt.note.utils.withIO
import com.ldlywt.note.ui.motion.Motion
import com.ldlywt.note.ui.motion.MotionEnterKind
import com.ldlywt.note.ui.motion.MotionFeedbackCenter
import com.ldlywt.note.ui.motion.motionClickable
import com.ldlywt.note.ui.motion.motionEnter
import com.ldlywt.note.ui.motion.rememberMotionHaptics
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.moriafly.salt.ui.SaltTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * 笔记卡片「...」按钮弹出的浮动菜单（参考图风格）：带图标的操作项 + 底部字数/时间信息。
 * 复用 [NoteSheetAction] 控制不同页面可见的操作，长按与「...」按钮共用同一套逻辑。
 */
@Composable
fun NoteActionMenu(
    expanded: Boolean,
    navHostController: NavHostController,
    noteShowBean: NoteShowBean,
    onDismissRequest: () -> Unit,
    anchorX: Int = 0,
    anchorY: Int = 0,
    onCommentClick: ((NoteShowBean) -> Unit)? = null,
    onNoteDeleted: (() -> Unit)? = null,
    actions: Set<NoteSheetAction> = NoteSheetAction.All,
) {
    val tokens = LocalDensityTokens.current
    val motionHaptics = rememberMotionHaptics()
    val viewModel = LocalMemosViewModel.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var aiTagBusy by remember { mutableStateOf(false) }
    val note = noteShowBean.note
    val isCollected = note.isCollected
    val hasTag = TopicUtils.pattern.matcher(note.content).find()
    val fileName = if (note.content.length > 4) note.content.take(4) else note.content

    val exportLauncher = rememberLauncherForActivityResult(ExportMarkDownContract(fileName)) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        lunchIo {
            BackUp.exportMarkDownFile(list = arrayListOf(noteShowBean), uri)
            toast(R.string.excute_success.str)
        }
    }

    // 飞书菜单规格：宽184dp/行高44dp/字14/20/图标20/左右16，右侧 padding 8dp，高度按内容自适应；锚点为「...」按钮的屏幕坐标。
    val density = androidx.compose.ui.platform.LocalDensity.current
    val positionProvider = object : PopupPositionProvider {
        override fun calculatePosition(
            anchorBounds: IntRect,
            windowSize: IntSize,
            layoutDirection: LayoutDirection,
            popupContentSize: IntSize
        ): IntOffset {
            val menuWidthPx = with(density) { 192.dp.toPx() }.toInt()
            val margin = with(density) { 8.dp.toPx() }.toInt()
            // 水平：右边缘对齐按钮右边缘，超出屏幕则贴右/贴左
            var x = anchorX + 28 - menuWidthPx
            x = x.coerceAtLeast(margin).coerceAtMost(windowSize.width - menuWidthPx - margin)
            // 垂直：优先在按钮下方弹出；下方空间不足则翻到按钮上方
            var y = anchorY + 28 + 4
            if (y + popupContentSize.height > windowSize.height - margin) {
                y = anchorY - popupContentSize.height - 4
            }
            y = y.coerceAtLeast(margin).coerceAtMost(windowSize.height - popupContentSize.height - margin)
            return IntOffset(x, y)
        }
    }

    // 菜单展开状态与删除确认框状态相互独立：点击「删除」时会先关闭菜单
    // （expanded=false），确认框必须仍能组合显示，因此用 `if (expanded)` 只包裹 Popup，
    // 不能用 `if (!expanded) return` 提前退出整个函数，否则确认框永远不显示。
    if (expanded) Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = true, dismissOnBackPress = true, dismissOnClickOutside = true)
    ) {
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = SaltTheme.colors.popup),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            modifier = Modifier
                // 弹窗统一弹簧升起 320ms（pop 过冲）
                .motionEnter(kind = MotionEnterKind.Pop, durationMs = Motion.Sheet)
                .padding(end = tokens.spaceS)
                .width(184.dp)
        ) {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                if (NoteSheetAction.Share in actions) {
                    MenuRow(
                        icon = Icons.Outlined.Share,
                        text = stringResource(R.string.share),
                        onClick = {
                            onDismissRequest()
                            navHostController.navigate(Screen.Share(note.noteId))
                        }
                    )
                }
                if (NoteSheetAction.Export in actions) {
                    MenuRow(
                        icon = Icons.Outlined.FileDownload,
                        text = stringResource(R.string.export),
                        onClick = {
                            onDismissRequest()
                            scope.launch {
                                withIO { exportLauncher.launch(null) }
                            }
                        }
                    )
                }
                // 收藏 / 取消收藏：复用 Note.isCollected 字段
                val collectLabel = stringResource(if (isCollected) R.string.note_uncollect else R.string.note_collect)
                MenuRow(
                    icon = if (isCollected) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                    text = collectLabel,
                    onClick = {
                        motionHaptics.light()
                        onDismissRequest()
                        val updated = note.copy(isCollected = !isCollected)
                        viewModel.insertOrUpdate(updated)
                        toast(collectLabel)
                    }
                )
                // AI 生成标签：仅对尚无 #标签 的笔记显示；已有标签则跳过，不改动原内容
                if (!hasTag) {
                    MenuRow(
                        icon = Icons.Outlined.AutoAwesome,
                        text = stringResource(if (aiTagBusy) R.string.ai_generating else R.string.ai_tag_item),
                        onClick = {
                            onDismissRequest()
                            if (aiTagBusy) return@MenuRow
                            scope.launch {
                                // AI 生成标签在薪火计划内：未开启跳薪火计划页，不直接生成
                                if (!SharedPreferencesUtils.proActivated.first()) {
                                    navHostController.navigate(Screen.DonatePage) {
                                        launchSingleTop = true
                                    }
                                    return@launch
                                }
                                if (!SharedPreferencesUtils.aiChannelReadyNow()) {
                                    toast(R.string.ai_key_missing_hint.str)
                                    return@launch
                                }
                                aiTagBusy = true
                                val result = runCatching { viewModel.generateAiTag(note) }
                                aiTagBusy = false
                                result.onSuccess { tag ->
                                    if (tag != null) {
                                        toast(context.getString(R.string.ai_tag_item_done, tag))
                                    } else {
                                        toast(R.string.ai_tag_item_skip.str)
                                    }
                                }.onFailure { t ->
                                    toast(context.getString(R.string.ai_tag_item_failed, t.message ?: ""))
                                }
                            }
                        }
                    )
                }
                if (NoteSheetAction.Comment in actions) {
                    MenuRow(
                        icon = Icons.Outlined.Edit,
                        text = stringResource(R.string.comment),
                        onClick = {
                            onDismissRequest()
                            onCommentClick?.invoke(noteShowBean)
                        }
                    )
                }
                if (NoteSheetAction.Copy in actions) {
                    MenuRow(
                        icon = Icons.Outlined.ContentCopy,
                        text = stringResource(R.string.copy),
                        onClick = {
                            onDismissRequest()
                            copy(note)
                        }
                    )
                }
                if (NoteSheetAction.Delete in actions) {
                    MenuRow(
                        icon = Icons.Outlined.DeleteOutline,
                        text = stringResource(R.string.delete),
                        danger = true,
                        onClick = {
                            onDismissRequest()
                            showDeleteConfirm = true
                        }
                    )
                }

                // 底部：字数 / 创建时间 / 最后编辑时间
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .height(1.dp)
                        .background(SaltTheme.colors.stroke)
                )
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    val isChinese = LocalConfiguration.current.locales[0].language == "zh"
                    val count = remember(note.content, isChinese) {
                        if (isChinese) note.content.length else Regex("""\S+""").findAll(note.content).count()
                    }
                    Text(
                        text = stringResource(R.string.note_word_count, count),
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = SaltTheme.colors.subText
                    )
                    Text(
                        text = stringResource(R.string.note_created_at, note.createTime.toTime()),
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = SaltTheme.colors.subText
                    )
                    if (note.updateTime - note.createTime > 1000) {
                        Text(
                            text = stringResource(R.string.note_last_edited, note.updateTime.toTime()),
                            fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = SaltTheme.colors.subText
                        )
                    }
                }
            }
        }
    }

    ConfirmDialog(
        visible = showDeleteConfirm,
        title = stringResource(R.string.delete_to_trash_title),
        content = stringResource(R.string.delete_to_trash_message),
        onDismissRequest = { showDeleteConfirm = false },
        onConfirmRequest = {
            showDeleteConfirm = false
            motionHaptics.medium()
            scope.launch {
                viewModel.deleteNote(note, noteShowBean.tagList)
                MotionFeedbackCenter.showUndo(listOf(note))
                onNoteDeleted?.invoke()
            }
        }
    )
}

@Composable
private fun MenuRow(
    icon: ImageVector,
    text: String,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    val tokens = LocalDensityTokens.current
    val tint = if (danger) Color(0xFFD34242) else SaltTheme.colors.text
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .motionClickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = text,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Normal,
            color = tint
        )
    }
}
