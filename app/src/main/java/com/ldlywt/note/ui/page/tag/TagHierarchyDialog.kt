package com.ldlywt.note.ui.page.tag

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ldlywt.note.R
import com.ldlywt.note.component.RYDialog
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.moriafly.salt.ui.ItemEdit
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.TextButton
import com.moriafly.salt.ui.UnstableSaltApi
import kotlinx.coroutines.delay

private val segmentPattern = Regex("^[\\u4e00-\\u9fa5a-zA-Z0-9]+$")

/**
 * 标签层级调整弹框：把父标签与子标签拆成两个输入框，实时拼出 `#父/子`。
 *
 * 覆盖两种典型场景（与底层 [com.ldlywt.note.db.repo.TagNoteRepo.renameTag] 的批量迁移配合）：
 * - 改父级：#读书/小说 → #阅读/小说（只改父输入框：读书 → 阅读）；
 * - 加层级：#阅读 → #阅读/小说（保留父输入框，填子输入框：小说）。
 *
 * 确认后由调用方执行全局批量调整，所有笔记中的该标签及子标签都会同步更新。
 */
@OptIn(UnstableSaltApi::class)
@Composable
fun TagHierarchyDialog(
    tagName: String,
    visible: Boolean,
    onDismissRequest: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val tokens = LocalDensityTokens.current
    val current = tagName.removePrefix("#").trim()
    val pathParts = current.split("/").filter { it.isNotBlank() }
    val initialParent = pathParts.firstOrNull() ?: ""
    val initialChild = pathParts.drop(1).joinToString("/")

    var parent by remember { mutableStateOf(initialParent) }
    var child by remember { mutableStateOf(initialChild) }
    var touched by remember { mutableStateOf(false) }

    LaunchedEffect(visible, tagName) {
        if (visible) {
            val parts = current.split("/").filter { it.isNotBlank() }
            parent = parts.firstOrNull() ?: ""
            child = parts.drop(1).joinToString("/")
            touched = false
            delay(150)
        }
    }

    val normalizedParent = parent.trim()
    val normalizedChild = child.trim().trim('/')
    val parentValid = segmentPattern.matches(normalizedParent)
    val childValid = normalizedChild.isBlank() ||
        normalizedChild.split("/").all { segmentPattern.matches(it) }
    val finalPath = buildString {
        append(normalizedParent)
        if (normalizedChild.isNotBlank()) append('/').append(normalizedChild)
    }
    val isValid = parentValid && childValid && finalPath.isNotBlank()
    val isChanged = finalPath != current
    val canConfirm = isValid && isChanged
    val errorText = when {
        !parentValid || !childValid -> stringResource(R.string.tag_rename_invalid)
        else -> null
    }

    fun submit() {
        if (canConfirm) onConfirm(finalPath)
    }

    RYDialog(
        visible = visible,
        onDismissRequest = onDismissRequest,
        title = {
            Text(
                text = stringResource(R.string.tag_hierarchy),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = SaltTheme.colors.text
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.tag_hierarchy_hint),
                    style = SaltTheme.textStyles.sub.copy(fontSize = 13.sp),
                    color = SaltTheme.colors.subText
                )
                Spacer(modifier = Modifier.height(tokens.sectionGap))

                Text(
                    text = stringResource(R.string.tag_hierarchy_parent),
                    style = SaltTheme.textStyles.sub.copy(fontSize = 12.sp),
                    color = SaltTheme.colors.subText
                )
                ItemEdit(
                    text = parent,
                    onChange = {
                        touched = true
                        parent = it.replace("#", "").replace("\n", "")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    hint = stringResource(R.string.tag_hierarchy_parent_hint),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                )

                Spacer(modifier = Modifier.height(tokens.spaceS))
                Text(
                    text = stringResource(R.string.tag_hierarchy_child),
                    style = SaltTheme.textStyles.sub.copy(fontSize = 12.sp),
                    color = SaltTheme.colors.subText
                )
                ItemEdit(
                    text = child,
                    onChange = {
                        touched = true
                        child = it.replace("#", "").replace("\n", "")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    hint = stringResource(R.string.tag_hierarchy_child_hint),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() })
                )

                Spacer(modifier = Modifier.height(tokens.spaceM))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.tag_hierarchy_preview),
                        style = SaltTheme.textStyles.sub.copy(fontSize = 12.sp),
                        color = SaltTheme.colors.subText
                    )
                    Text(
                        text = if (finalPath.isBlank()) "#" else "#$finalPath",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isValid) SaltTheme.colors.highlight else Color(0xFFD34242)
                    )
                }

                Spacer(modifier = Modifier.height(tokens.sectionGap))
                Text(
                    text = stringResource(R.string.tag_hierarchy_desc),
                    style = SaltTheme.textStyles.sub.copy(fontSize = 13.sp),
                    color = SaltTheme.colors.subText
                )
                if (touched && errorText != null) {
                    Spacer(modifier = Modifier.height(tokens.spaceS - 2.dp))
                    Text(
                        text = errorText,
                        style = SaltTheme.textStyles.sub.copy(fontSize = 12.sp),
                        color = Color(0xFFD34242)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { submit() },
                modifier = Modifier.fillMaxWidth(),
                enabled = canConfirm,
                text = stringResource(R.string.tag_hierarchy_confirm)
            )
        },
        dismissButton = {
            TextButton(
                onClick = onDismissRequest,
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(R.string.cancel),
                textColor = SaltTheme.colors.subText,
                backgroundColor = SaltTheme.colors.subBackground
            )
        },
    )
}
