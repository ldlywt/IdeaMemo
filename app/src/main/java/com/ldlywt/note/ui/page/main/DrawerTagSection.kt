package com.ldlywt.note.ui.page.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
 * 侧边栏底部的标签区域，参考 flomo 的层级标签样式：
 * 一级标签使用 `#标签` 展示，使用 `/` 分隔的二级标签缩进显示为 `#标签/二级标签`。
 * 每条标签右侧提供「置顶 / 重命名 / 删除」操作。
 */
@Composable
fun DrawerTagSection(
    onTagClick: (Tag) -> Unit,
    onNoTagClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tagList = LocalTags.current.filter { it.tag.isNotBlank() && !it.isCityTag }
    val noteViewModel: NoteViewModel = LocalMemosViewModel.current
    // 「无标签」= 没有任何有效标签（空标签关联不算）。与详情页共用同一查询，数量严格一致。
    val noTagNotes by noteViewModel.getNotesWithoutTagFlow().collectAsState(initial = emptyList())
    val noTagCount = noTagNotes.size
    val scope = rememberCoroutineScope()
    var renamingTag by remember { mutableStateOf<Tag?>(null) }
    var hierarchyTag by remember { mutableStateOf<Tag?>(null) }
    var deletingTag by remember { mutableStateOf<Tag?>(null) }

    // 置顶标签所在分组优先，其次按标签数量从多到少排序，数量相同再按名称排序
    val groupedTags = remember(tagList) {
        tagList.groupBy { it.tag.removePrefix("#").substringBefore("/") }
            .toList()
            .sortedWith(
                compareByDescending<Pair<String, List<Tag>>> { (_, tags) -> tags.any { it.isCollected } }
                    .thenByDescending { (_, tags) -> tags.sumOf { it.count } }
                    .thenBy { (name, _) -> name }
            )
    }
    // 分类较少时默认展开二级标签，分类很多时默认收起，避免侧边栏过长。
    val expanded = remember(groupedTags) {
        mutableStateMapOf<String, Boolean>().apply {
            if (groupedTags.size <= 5) {
                groupedTags.forEach { (name, _) -> put(name, true) }
            }
        }
    }

    if (groupedTags.isEmpty() && noTagCount == 0) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.tag),
                style = SaltTheme.textStyles.main.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Normal,
                    color = SaltTheme.colors.subText,
                ),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = (groupedTags.size + if (noTagCount > 0) 1 else 0).toString(),
                style = SaltTheme.textStyles.sub.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Normal,
                    color = SaltTheme.colors.subText,
                ),
            )
        }

        // 置顶的「无标签」入口：没有无标签笔记时不显示
        if (noTagCount > 0) {
            NoTagRow(count = noTagCount, onClick = onNoTagClick)
        }

        groupedTags.forEach { (parentName, tags) ->
            val parentTag = tags.firstOrNull { it.tag.removePrefix("#") == parentName }
            val menuTag = parentTag ?: Tag(tag = "#$parentName")
            val childTags = tags
                .filter { it.tag.removePrefix("#") != parentName }
                .sortedWith(compareByDescending<Tag> { it.isCollected }.thenByDescending { it.count })
            val hasChildren = childTags.isNotEmpty()
            val isExpanded = expanded[parentName] == true
            val totalCount = tags.sumOf { it.count }

            ParentTagRow(
                name = parentName,
                count = totalCount,
                pinned = parentTag?.isCollected == true,
                hasChildren = hasChildren,
                expanded = isExpanded,
                onClick = {
                    when {
                        parentTag != null -> onTagClick(parentTag)
                        hasChildren -> expanded[parentName] = !isExpanded
                    }
                },
                onToggle = { expanded[parentName] = !isExpanded },
                onPin = {
                    scope.launch { noteViewModel.setTagPinned(menuTag.tag, !menuTag.isCollected) }
                },
                onRename = { renamingTag = menuTag },
                onAdjustHierarchy = { hierarchyTag = menuTag },
                onDelete = { deletingTag = menuTag },
            )

            AnimatedVisibility(
                visible = hasChildren && isExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                ) {
                    // 层级参考线
                    Box(
                        modifier = Modifier
                            .padding(start = 8.dp, top = 2.dp, bottom = 6.dp)
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(SaltTheme.colors.subText.copy(alpha = 0.25f)),
                    )
                    Column(modifier = Modifier.padding(start = 10.dp)) {
                        childTags.forEach { tag ->
                            ChildTagRow(
                                tag = tag,
                                onClick = { onTagClick(tag) },
                                onPin = {
                                    scope.launch { noteViewModel.setTagPinned(tag.tag, !tag.isCollected) }
                                },
                                onRename = { renamingTag = tag },
                                onAdjustHierarchy = { hierarchyTag = tag },
                                onDelete = { deletingTag = tag },
                            )
                        }
                    }
                }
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

/** 置顶的「无标签」入口，样式与下方普通一级标签（ParentTagRow）完全一致。 */
@Composable
private fun NoTagRow(
    count: Int,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(start = 4.dp, top = 6.dp, bottom = 6.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.no_tag),
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = SaltTheme.textStyles.main.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal,
            ),
        )
        if (count > 0) {
            Text(
                text = count.toString(),
                style = SaltTheme.textStyles.sub.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Normal,
                    color = SaltTheme.colors.subText,
                ),
            )
        }
    }
}

@Composable
private fun ParentTagRow(
    name: String,
    count: Int,
    pinned: Boolean,
    hasChildren: Boolean,
    expanded: Boolean,
    onClick: () -> Unit,
    onToggle: () -> Unit,
    onPin: () -> Unit,
    onRename: () -> Unit,
    onAdjustHierarchy: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(start = 4.dp, top = 6.dp, bottom = 6.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "#$name",
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = SaltTheme.textStyles.main.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal,
            ),
        )
        if (pinned) {
            Icon(
                imageVector = Icons.Rounded.PushPin,
                contentDescription = null,
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .size(14.dp),
                tint = SaltTheme.colors.highlight,
            )
        }
        if (count > 0) {
            Text(
                text = count.toString(),
                style = SaltTheme.textStyles.sub.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Normal,
                    color = SaltTheme.colors.subText,
                ),
            )
        }
        if (hasChildren) {
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggle),
                tint = SaltTheme.colors.subText,
            )
        }
        TagActionsMenu(
            pinned = pinned,
            onPin = onPin,
            onRename = onRename,
            onAdjustHierarchy = onAdjustHierarchy,
            onDelete = onDelete,
        )
    }
}

@Composable
private fun ChildTagRow(
    tag: Tag,
    onClick: () -> Unit,
    onPin: () -> Unit,
    onRename: () -> Unit,
    onAdjustHierarchy: () -> Unit,
    onDelete: () -> Unit,
) {
    val fullName = tag.tag.let { if (it.startsWith("#")) it else "#$it" }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(start = 4.dp, top = 4.dp, bottom = 4.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = fullName,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = SaltTheme.textStyles.main.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal,
                color = SaltTheme.colors.text,
            ),
        )
        if (tag.isCollected) {
            Icon(
                imageVector = Icons.Rounded.PushPin,
                contentDescription = null,
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .size(13.dp),
                tint = SaltTheme.colors.highlight,
            )
        }
        if (tag.count > 0) {
            Text(
                text = tag.count.toString(),
                style = SaltTheme.textStyles.sub.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Normal,
                    color = SaltTheme.colors.subText,
                ),
            )
        }
        TagActionsMenu(
            pinned = tag.isCollected,
            onPin = onPin,
            onRename = onRename,
            onAdjustHierarchy = onAdjustHierarchy,
            onDelete = onDelete,
        )
    }
}

@OptIn(UnstableSaltApi::class)
@Composable
private fun TagActionsMenu(
    pinned: Boolean,
    onPin: () -> Unit,
    onRename: () -> Unit,
    onAdjustHierarchy: () -> Unit,
    onDelete: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    Box(contentAlignment = Alignment.Center) {
        Icon(
            imageVector = Icons.Rounded.MoreHoriz,
            contentDescription = stringResource(R.string.tag_more),
            modifier = Modifier
                .padding(start = 2.dp)
                .size(28.dp)
                .clip(CircleShape)
                .clickable { expanded = true }
                .padding(4.dp),
            tint = SaltTheme.colors.subText,
        )
        PopupMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            PopupMenuItem(
                onClick = {
                    expanded = false
                    onPin()
                },
                text = stringResource(if (pinned) R.string.tag_unpin else R.string.tag_pin),
                iconPainter = rememberVectorPainter(Icons.Rounded.PushPin),
            )
            PopupMenuItem(
                onClick = {
                    expanded = false
                    onRename()
                },
                text = stringResource(R.string.tag_rename),
                iconPainter = rememberVectorPainter(Icons.Rounded.Edit),
            )
            PopupMenuItem(
                onClick = {
                    expanded = false
                    onAdjustHierarchy()
                },
                text = stringResource(R.string.tag_hierarchy),
                iconPainter = rememberVectorPainter(Icons.Rounded.AccountTree),
            )
            PopupMenuItem(
                onClick = {
                    expanded = false
                    onDelete()
                },
                text = stringResource(R.string.tag_delete),
                iconPainter = rememberVectorPainter(Icons.Rounded.DeleteOutline),
                iconColor = Color(0xFFD34242),
            )
        }
    }
}
