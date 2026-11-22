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
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ldlywt.note.R
import com.ldlywt.note.bean.Tag
import com.ldlywt.note.ui.page.LocalTags
import com.moriafly.salt.ui.SaltTheme

/**
 * 侧边栏底部的标签区域，参考 flomo 的层级标签样式：
 * 一级标签使用 `#标签` 展示，使用 `/` 分隔的二级标签缩进显示为 `#标签/二级标签`。
 */
@Composable
fun DrawerTagSection(
    onTagClick: (Tag) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tagList = LocalTags.current.filter { it.tag.isNotBlank() && !it.isCityTag }
    // 按标签数量从多到少排序，数量相同再按名称排序
    val groupedTags = remember(tagList) {
        tagList.groupBy { it.tag.removePrefix("#").substringBefore("/") }
            .toList()
            .sortedWith(
                compareByDescending<Pair<String, List<Tag>>> { (_, tags) -> tags.sumOf { it.count } }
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

    if (groupedTags.isEmpty()) return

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
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SaltTheme.colors.subText,
                ),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = groupedTags.size.toString(),
                style = SaltTheme.textStyles.sub.copy(
                    fontSize = 12.sp,
                    color = SaltTheme.colors.subText,
                ),
            )
        }

        groupedTags.forEach { (parentName, tags) ->
            val parentTag = tags.firstOrNull { it.tag.removePrefix("#") == parentName }
            val childTags = tags
                .filter { it.tag.removePrefix("#") != parentName }
                .sortedByDescending { it.count }
            val hasChildren = childTags.isNotEmpty()
            val isExpanded = expanded[parentName] == true
            val totalCount = tags.sumOf { it.count }

            ParentTagRow(
                name = parentName,
                count = totalCount,
                hasChildren = hasChildren,
                expanded = isExpanded,
                onClick = {
                    when {
                        parentTag != null -> onTagClick(parentTag)
                        hasChildren -> expanded[parentName] = !isExpanded
                    }
                },
                onToggle = { expanded[parentName] = !isExpanded },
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
                            ChildTagRow(tag = tag, onClick = { onTagClick(tag) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ParentTagRow(
    name: String,
    count: Int,
    hasChildren: Boolean,
    expanded: Boolean,
    onClick: () -> Unit,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "#$name",
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = SaltTheme.textStyles.main.copy(
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
            ),
        )
        if (count > 0) {
            Text(
                text = count.toString(),
                style = SaltTheme.textStyles.sub.copy(
                    fontSize = 12.sp,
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
    }
}

@Composable
private fun ChildTagRow(tag: Tag, onClick: () -> Unit) {
    val fullName = tag.tag.let { if (it.startsWith("#")) it else "#$it" }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = fullName,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = SaltTheme.textStyles.main.copy(
                fontSize = 15.sp,
                color = SaltTheme.colors.text,
            ),
        )
        if (tag.count > 0) {
            Text(
                text = tag.count.toString(),
                style = SaltTheme.textStyles.sub.copy(
                    fontSize = 12.sp,
                    color = SaltTheme.colors.subText,
                ),
            )
        }
    }
}
