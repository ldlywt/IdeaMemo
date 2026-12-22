package com.ldlywt.note.ui.page.main

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ldlywt.note.R
import com.ldlywt.note.bean.Tag
import com.ldlywt.note.component.ConfirmDialog
import com.ldlywt.note.ui.page.LocalMemosViewModel
import com.ldlywt.note.ui.page.LocalTags
import com.ldlywt.note.ui.page.NoteViewModel
import com.ldlywt.note.ui.page.tag.TagHierarchyDialog
import com.ldlywt.note.ui.page.tag.TagRenameDialog
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.UnstableSaltApi
import com.moriafly.salt.ui.popup.PopupMenu
import com.moriafly.salt.ui.popup.PopupMenuItem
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

    Column(modifier = modifier) {
        DrawerSectionLabel(
            title = stringResource(R.string.drawer_section_tags),
            trailing = if (sortedTags.size > INITIAL_TAG_COUNT) {
                if (expanded) stringResource(R.string.tag_collapse) else stringResource(R.string.tag_expand, sortedTags.size)
            } else sortedTags.size.toString(),
            onTrailingClick = if (sortedTags.size > INITIAL_TAG_COUNT) {
                { expanded = !expanded }
            } else null,
        )

        FlowRow(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
        ) {
            if (noTagCount > 0) {
                TagPillChip(
                    label = stringResource(R.string.no_tag),
                    count = noTagCount,
                    onClick = onNoTagClick,
                )
            }
            visibleTags.forEach { tag ->
                TagPillChip(
                    label = displayTagName(tag),
                    count = tag.count,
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
            title = stringResource(R.string.tag_delete),
            content = stringResource(R.string.tag_delete_confirm, tag.tag.removePrefix("#")),
            onDismissRequest = { deletingTag = null },
            onConfirmRequest = {
                deletingTag = null
                scope.launch { noteViewModel.deleteTag(tag.tag) }
            }
        )
    }
}

private const val INITIAL_TAG_COUNT = 12

/** 胶囊标签展示：#标签 (数量)，置顶标签用品牌绿强调；长按胶囊弹出操作菜单。 */
@OptIn(ExperimentalFoundationApi::class, UnstableSaltApi::class)
@Composable
private fun TagPillChip(
    label: String,
    count: Int,
    highlighted: Boolean = false,
    onClick: () -> Unit,
    onPin: (() -> Unit)? = null,
    onRename: (() -> Unit)? = null,
    onAdjustHierarchy: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
) {
    val hasMenu = onPin != null
    var menuExpanded by remember { mutableStateOf(false) }
    Box(contentAlignment = Alignment.CenterStart) {
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(
                    if (highlighted) SaltTheme.colors.subText.copy(alpha = 0.10f)
                    else Color.Transparent
                )
                .border(
                    width = 1.dp,
                    color = if (highlighted) SaltTheme.colors.text else SaltTheme.colors.subText.copy(alpha = 0.32f),
                    shape = CircleShape,
                )
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = if (hasMenu) { { menuExpanded = true } } else null,
                )
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (highlighted) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = null,
                    tint = SaltTheme.colors.text,
                    modifier = Modifier.size(12.dp),
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontSize = 12.5.sp,
                fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
                color = SaltTheme.colors.text,
            )
            if (count > 0) {
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "($count)",
                    fontSize = 11.sp,
                    color = SaltTheme.colors.subText,
                )
            }
        }
        if (hasMenu) {
            TagActionsMenu(
                expanded = menuExpanded,
                onExpandChange = { menuExpanded = it },
                pinned = highlighted,
                onPin = onPin,
                onRename = onRename,
                onAdjustHierarchy = onAdjustHierarchy,
                onDelete = onDelete,
            )
        }
    }
}

/** 标签名：去掉 # 前缀，一级标签显示名称，二级标签显示 父/子。 */
private fun displayTagName(tag: Tag): String = tag.tag.removePrefix("#").let { "#$it" }

@OptIn(UnstableSaltApi::class)
@Composable
private fun TagActionsMenu(
    expanded: Boolean,
    onExpandChange: (Boolean) -> Unit,
    pinned: Boolean,
    onPin: (() -> Unit)?,
    onRename: (() -> Unit)?,
    onAdjustHierarchy: (() -> Unit)?,
    onDelete: (() -> Unit)?,
) {
    PopupMenu(
        expanded = expanded,
        onDismissRequest = { onExpandChange(false) },
    ) {
        PopupMenuItem(
            onClick = { onExpandChange(false); onPin?.invoke() },
            text = stringResource(if (pinned) R.string.tag_unpin else R.string.tag_pin),
            iconPainter = rememberVectorPainter(Icons.Rounded.PushPin),
        )
        PopupMenuItem(
            onClick = { onExpandChange(false); onRename?.invoke() },
            text = stringResource(R.string.tag_rename),
            iconPainter = rememberVectorPainter(Icons.Rounded.Edit),
        )
        PopupMenuItem(
            onClick = { onExpandChange(false); onAdjustHierarchy?.invoke() },
            text = stringResource(R.string.tag_hierarchy),
            iconPainter = rememberVectorPainter(Icons.Rounded.AccountTree),
        )
        PopupMenuItem(
            onClick = { onExpandChange(false); onDelete?.invoke() },
            text = stringResource(R.string.tag_delete),
            iconPainter = rememberVectorPainter(Icons.Rounded.DeleteOutline),
            iconColor = SaltTheme.colors.text,
        )
    }
}
