package com.ldlywt.note.ui.page.tag

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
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

private val tagNamePattern = Regex("^[\\u4e00-\\u9fa5a-zA-Z0-9]+(?:/[\\u4e00-\\u9fa5a-zA-Z0-9]+)*$")

/**
 * 标签重命名弹框。确认后由调用方执行全局批量重命名。
 * 输入框使用 SaltUI 的 [ItemEdit]，与项目其它弹框保持统一风格。
 */
@OptIn(UnstableSaltApi::class)
@Composable
fun TagRenameDialog(
    tagName: String,
    visible: Boolean,
    onDismissRequest: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val tokens = LocalDensityTokens.current
    val currentName = tagName.removePrefix("#")
    var input by remember { mutableStateOf(currentName) }
    var touched by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(visible, tagName) {
        if (visible) {
            input = currentName
            touched = false
            delay(150)
            focusRequester.requestFocus()
        }
    }

    val normalized = input.trim().removePrefix("#").trim('/')
    val isBlank = normalized.isBlank()
    val isValid = !isBlank && tagNamePattern.matches(normalized)
    val isChanged = normalized != currentName
    val canConfirm = isValid && isChanged
    val errorText = when {
        isBlank -> stringResource(R.string.tag_rename_empty)
        !isValid -> stringResource(R.string.tag_rename_invalid)
        else -> null
    }

    fun submit() {
        if (canConfirm) onConfirm(normalized)
    }

    RYDialog(
        visible = visible,
        onDismissRequest = onDismissRequest,
        title = {
            Text(
                text = stringResource(R.string.tag_rename),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = SaltTheme.colors.text
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.tag_rename_hint),
                    style = SaltTheme.textStyles.sub.copy(fontSize = 13.sp),
                    color = SaltTheme.colors.subText
                )
                Spacer(modifier = Modifier.height(tokens.spaceS - 2.dp))
                ItemEdit(
                    text = input,
                    onChange = {
                        touched = true
                        input = it.replace("#", "").replace("\n", "")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    hint = stringResource(R.string.tag_rename_hint),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() })
                )
                Spacer(modifier = Modifier.height(tokens.sectionGap))
                Text(
                    text = stringResource(R.string.tag_rename_desc),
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
                text = stringResource(R.string.tag_rename_confirm)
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
