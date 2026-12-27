package com.ldlywt.note.ui.page.main

import com.ldlywt.note.component.AppPopupMenu
import com.ldlywt.note.component.AppPopupMenuItem
import com.ldlywt.note.ui.theme.AppTheme

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.ldlywt.note.platform.AppPointerButton
import com.ldlywt.note.platform.appPointerButton
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.toSize
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ldlywt.note.bean.Tag
import com.ldlywt.note.component.ConfirmDialog
import com.ldlywt.note.component.LocalDesktopNoteInteractions
import com.ldlywt.note.ui.page.LocalMemosViewModel
import com.ldlywt.note.ui.page.LocalTags
import com.ldlywt.note.ui.page.NoteViewModel
import com.ldlywt.note.ui.page.tag.TagHierarchyDialog
import com.ldlywt.note.ui.page.tag.TagRenameDialog
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.shared.resources.*
import kotlinx.coroutines.launch

/**
 * 侧边栏标签卡片：参考 flomo / 参考图的胶囊标签布局，平铺显示 #标签 与数量。
 * 保留置顶 / 重命名 / 层级调整 / 删除操作（长按胶囊弹出菜单）。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DrawerTagSection(
    onTagClick: (Tag) -> Unit,
    onNoTagClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tagList = LocalTags.current.filter { it.tag.isNotBlank() && !it.isCityTag }
    val noteViewModel: NoteViewModel = LocalMemosViewModel.current
    val noTagNotes by noteViewModel.getNotesWithoutTagFlow().collectAsState(initial = emptyList())
    val noTagCount = noTagNotes.size
    val scope = rememberCoroutineScope()
    var renamingTag by remember { mutableStateOf<Tag?>(null) }
    var hierarchyTag by remember { mutableStateOf<Tag?>(null) }
    var deletingTag by remember { mutableStateOf<Tag?>(null) }
    var expanded by remember { mutableStateOf(false) }

    // 置顶优先，其次按数量从多到少，最后按名称
    val sortedTags = remember(tagList) {
        tagList.sortedWith(
            compareByDescending<Tag> { it.isCollected }
                .thenByDescending { it.count }
                .thenBy { it.tag }
        )
    }
    val visibleTags = if (expanded) sortedTags else sortedTags.take(INITIAL_TAG_COUNT)

    if (sortedTags.isEmpty() && noTagCount == 0) return

    DrawerCard(modifier = modifier) {
        DrawerGroupTitle(
            title = stringResource(Res.string.tag),
            count = sortedTags.size,
            trailingIcon = if (sortedTags.size > INITIAL_TAG_COUNT) {
                if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore
            } else null,
            onTrailingClick = { expanded = !expanded },
        )

        FlowRow(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 10.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
        ) {
            if (noTagCount > 0) {
                TagPillChip(
                    label = stringResource(Res.string.no_tag),
                    count = noTagCount,
                    dotColor = AppTheme.colors.subText.copy(alpha = 0.5f),
                    onClick = onNoTagClick,
                )
            }
            visibleTags.forEach { tag ->
                TagPillChip(
                    label = displayTagName(tag),
                    tagKey = tag.tag,
                    count = tag.count,
                    dotColor = tagDotColor(tag.tag),
                    highlighted = tag.isCollected,
                    onClick = { onTagClick(tag) },
                    onPin = { scope.launch { noteViewModel.setTagPinned(tag.tag, !tag.isCollected) } },
                    onRename = { renamingTag = tag },
                    onAdjustHierarchy = { hierarchyTag = tag },
                    onDelete = { deletingTag = tag },
                )
            }
        }
    }

    renamingTag?.let { tag ->
        TagRenameDialog(
            tagName = tag.tag,
            visible = true,
            onDismissRequest = { renamingTag = null },
            onConfirm = { newName ->
                renamingTag = null
                scope.launch { noteViewModel.renameTag(tag.tag, newName) }
            }
        )
    }

    hierarchyTag?.let { tag ->
        TagHierarchyDialog(
            tagName = tag.tag,
            visible = true,
            onDismissRequest = { hierarchyTag = null },
            onConfirm = { newName ->
                hierarchyTag = null
                scope.launch { noteViewModel.renameTag(tag.tag, newName) }
            }
        )
    }

    deletingTag?.let { tag ->
        ConfirmDialog(
            visible = true,
            title = stringResource(Res.string.tag_delete),
            content = stringResource(Res.string.tag_delete_confirm, tag.tag.removePrefix("#")),
            onDismissRequest = { deletingTag = null },
            onConfirmRequest = {
                deletingTag = null
                scope.launch { noteViewModel.deleteTag(tag.tag) }
            }
        )
    }
}

private const val INITIAL_TAG_COUNT = 12

/** 胶囊标签展示：彩色小圆点 + #标签 + 计数灰字；置顶标签用主题色强调，长按弹出操作菜单。 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
@Composable
private fun TagPillChip(
    label: String,
    count: Int,
    // 桌面三栏：真实标签的 key（拖拽打标落点登记 / 过滤与悬停高亮）；无标签胶囊为 null
    tagKey: String? = null,
    dotColor: Color,
    highlighted: Boolean = false,
    onClick: () -> Unit,
    onPin: (() -> Unit)? = null,
    onRename: (() -> Unit)? = null,
    onAdjustHierarchy: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
) {
    val hasMenu = onPin != null
    var menuExpanded by remember { mutableStateOf(false) }
    // 桌面三栏（holder 非 null）：登记落点范围、拖拽悬停/当前过滤高亮、右键菜单。
    // 手机端 holder 为 null，以下全部不生效，长按菜单与点击行为不变。
    val interactions = LocalDesktopNoteInteractions.current
    val isDropHover = interactions != null && tagKey != null && interactions.hoverTag == tagKey
    val isFilterActive = interactions != null && tagKey != null && interactions.filterTag == tagKey
    if (interactions != null && tagKey != null) {
        DisposableEffect(tagKey) {
            onDispose { interactions.unregisterTagBounds(tagKey) }
        }
    }
    Box(contentAlignment = Alignment.CenterStart) {
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(
                    when {
                        isDropHover -> DrawerBrandColor.copy(alpha = 0.28f)
                        highlighted || isFilterActive -> DrawerBrandColor.copy(alpha = 0.12f)
                        else -> AppTheme.colors.background
                    }
                )
                .border(
                    width = if (isDropHover || isFilterActive) 1.dp else 0.5.dp,
                    color = if (isDropHover || isFilterActive) DrawerBrandColor
                    else AppTheme.colors.subText.copy(alpha = 0.12f),
                    shape = CircleShape,
                )
                .then(
                    if (interactions != null && tagKey != null) {
                        Modifier.onGloballyPositioned { coords ->
                            interactions.registerTagBounds(
                                tagKey,
                                Rect(coords.positionInRoot(), coords.size.toSize())
                            )
                        }
                    } else Modifier
                )
                .then(
                    if (interactions != null && hasMenu) {
                        // 右键菜单（桌面）：Initial pass 拦截次按钮按下，避免触发点击/长按
                        Modifier.pointerInput(tagKey) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    if (event.type == PointerEventType.Press &&
                                        event.appPointerButton() == AppPointerButton.Secondary
                                    ) {
                                        event.changes.forEach { it.consume() }
                                        menuExpanded = true
                                    }
                                }
                            }
                        }
                    } else Modifier
                )
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = if (hasMenu) { { menuExpanded = true } } else null,
                )
                .padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(Modifier.width(6.dp))
            if (highlighted) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = null,
                    tint = DrawerBrandColor,
                    modifier = Modifier.size(12.dp),
                )
                Spacer(Modifier.width(3.dp))
            }
            Text(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = if (highlighted) DrawerBrandColor else AppTheme.colors.text,
            )
            if (count > 0) {
                Spacer(Modifier.width(5.dp))
                Text(
                    text = count.toString(),
                    maxLines = 1,
                    softWrap = false,
                    fontSize = 11.sp,
                    color = AppTheme.colors.subText,
                )
            }
        }
        if (hasMenu) {
            TagActionsMenu(
                expanded = menuExpanded,
                onExpandChange = { menuExpanded = it },
                pinned = highlighted,
                onFilter = if (interactions != null) onClick else null,
                onPin = onPin,
                onRename = onRename,
                onAdjustHierarchy = onAdjustHierarchy,
                onDelete = onDelete,
            )
        }
    }
}

/** 标签圆点色：一组固定语义色（明暗适配），按标签名哈希稳定取色。 */
@Composable
private fun tagDotColor(tag: String): Color {
    val isDark = LocalAppPalette.current.isDark
    val colors = if (isDark) {
        listOf(
            Color(0xFF5AB0E6), Color(0xFF3CC9D1), Color(0xFFA986FF), Color(0xFFF29BC0),
            Color(0xFFF2C14E), Color(0xFF6FA8FF), Color(0xFFE08A8A), Color(0xFF4CCB93),
        )
    } else {
        listOf(
            Color(0xFF1E7FB8), Color(0xFF0E8E96), Color(0xFF7B4FD6), Color(0xFFD64B7D),
            Color(0xFFB97A0F), Color(0xFF2F6FDE), Color(0xFFA85D5D), Color(0xFF0B8A5B),
        )
    }
    return colors[(tag.hashCode() and Int.MAX_VALUE) % colors.size]
}

/** 标签名：去掉 # 前缀，一级标签显示名称，二级标签显示 父/子。 */
private fun displayTagName(tag: Tag): String = tag.tag.removePrefix("#").let { "#$it" }

@Composable
private fun TagActionsMenu(
    expanded: Boolean,
    onExpandChange: (Boolean) -> Unit,
    pinned: Boolean,
    onFilter: (() -> Unit)? = null,
    onPin: (() -> Unit)?,
    onRename: (() -> Unit)?,
    onAdjustHierarchy: (() -> Unit)?,
    onDelete: (() -> Unit)?,
) {
    AppPopupMenu(
        expanded = expanded,
        onDismissRequest = { onExpandChange(false) },
    ) {
        // 桌面右键菜单首项：在中栏内按此标签过滤（与点击胶囊同一入口）
        if (onFilter != null) {
            AppPopupMenuItem(
                onClick = { onExpandChange(false); onFilter.invoke() },
                text = stringResource(Res.string.desktop_filter_by_tag),
                iconPainter = rememberVectorPainter(Icons.Outlined.FilterList),
            )
        }
        AppPopupMenuItem(
            onClick = { onExpandChange(false); onPin?.invoke() },
            text = stringResource(if (pinned) Res.string.tag_unpin else Res.string.tag_pin),
            iconPainter = rememberVectorPainter(Icons.Rounded.PushPin),
        )
        AppPopupMenuItem(
            onClick = { onExpandChange(false); onRename?.invoke() },
            text = stringResource(Res.string.tag_rename),
            iconPainter = rememberVectorPainter(Icons.Rounded.Edit),
        )
        AppPopupMenuItem(
            onClick = { onExpandChange(false); onAdjustHierarchy?.invoke() },
            text = stringResource(Res.string.tag_hierarchy),
            iconPainter = rememberVectorPainter(Icons.Rounded.AccountTree),
        )
        AppPopupMenuItem(
            onClick = { onExpandChange(false); onDelete?.invoke() },
            text = stringResource(Res.string.tag_delete),
            iconPainter = rememberVectorPainter(Icons.Rounded.DeleteOutline),
            iconColor = Color(0xFFD34242),
        )
    }
}
