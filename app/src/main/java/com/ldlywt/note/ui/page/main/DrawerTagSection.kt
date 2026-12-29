package com.ldlywt.note.ui.page.main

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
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
import com.ldlywt.note.ui.motion.Motion
import com.ldlywt.note.ui.motion.MotionEnterKind
import com.ldlywt.note.ui.motion.motionEnter
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.ui.theme.LocalDensityTokens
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
    drawerOpen: Boolean = false,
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
    val density = LocalDensityTokens.current

    if (sortedTags.isEmpty() && noTagCount == 0) return

    DrawerCard(modifier = modifier) {
        DrawerGroupTitle(
            title = stringResource(R.string.tag),
            count = sortedTags.size,
            trailingIcon = if (sortedTags.size > INITIAL_TAG_COUNT) {
                if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore
            } else null,
            onTrailingClick = { expanded = !expanded },
        )

        FlowRow(
            modifier = Modifier.padding(
                start = 2.dp, end = 2.dp, top = density.spaceS,
                bottom = density.spaceXs
            ),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(density.drawerChipGap),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(density.drawerChipGap),
        ) {
            if (noTagCount > 0) {
                TagPillChip(
                    label = stringResource(R.string.no_tag),
                    count = noTagCount,
                    dotColor = SaltTheme.colors.subText.copy(alpha = 0.5f),
                    onClick = onNoTagClick,
                )
            }
            visibleTags.forEachIndexed { chipIndex, tag ->
                TagPillChip(
                    enterIndex = chipIndex,
                    drawerOpen = drawerOpen,
                    label = displayTagName(tag),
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

/** 胶囊标签展示：彩色小圆点 + #标签 + 计数灰字；置顶标签用主题色强调，长按弹出操作菜单。 */
@OptIn(ExperimentalFoundationApi::class, UnstableSaltApi::class)
@Composable
private fun TagPillChip(
    enterIndex: Int = -1,
    drawerOpen: Boolean = false,
    label: String,
    count: Int,
    dotColor: Color,
    highlighted: Boolean = false,
    onClick: () -> Unit,
    onPin: (() -> Unit)? = null,
    onRename: (() -> Unit)? = null,
    onAdjustHierarchy: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
) {
    val hasMenu = onPin != null
    val density = LocalDensityTokens.current
    var menuExpanded by remember { mutableStateOf(false) }
    // 标签 chip 随抽屉滑入同步淡入（不再延迟 pop，避免打开后再抖一遍）
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = Modifier.motionEnter(
            index = enterIndex.coerceAtLeast(0),
            kind = MotionEnterKind.Fade,
            durationMs = Motion.Standard,
            delayMs = 80L,
            staggerStepMs = 35,
            enabled = drawerOpen && enterIndex >= 0,
        ),
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(
                    if (highlighted) LocalAppPalette.current.soft
                    else SaltTheme.colors.subBackground
                )
                .border(
                    width = 1.dp,
                    color = SaltTheme.colors.stroke,
                    shape = RoundedCornerShape(6.dp),
                )
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = if (hasMenu) { { menuExpanded = true } } else null,
                )
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(Modifier.width(density.spaceS))
            if (highlighted) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = null,
                    tint = DrawerBrandColor,
                    modifier = Modifier.size(12.dp),
                )
                Spacer(Modifier.width(density.spaceXs))
            }
            Text(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = if (highlighted) DrawerBrandColor else SaltTheme.colors.text,
            )
            if (count > 0) {
                Spacer(Modifier.width(density.spaceXs))
                Text(
                    text = count.toString(),
                    maxLines = 1,
                    softWrap = false,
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

/** 标签圆点色：只用主题色，不给每个标签上彩（重新设计图标/颜色纪律）。 */
@Composable
private fun tagDotColor(tag: String): Color = LocalAppPalette.current.primary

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
            iconColor = Color(0xFFD34242),
        )
    }
}
