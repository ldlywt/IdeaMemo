package com.ldlywt.note.component

import com.ldlywt.note.ui.theme.AppTheme

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ldlywt.note.shared.resources.*
import kotlinx.coroutines.delay

/**
 * 设置默认标签的输入弹框。用户可输入例如 inbox，留空表示关闭自动添加。
 */
@Composable
fun DefaultTagDialog(
    current: String,
    visible: Boolean,
    onDismissRequest: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var input by remember { mutableStateOf(current.removePrefix("#")) }

    LaunchedEffect(visible, current) {
        if (visible) {
            input = current.removePrefix("#")
            delay(150)
        }
    }

    RYDialog(
        visible = visible,
        onDismissRequest = onDismissRequest,
        title = {
            AppText(
                text = stringResource(Res.string.default_tag),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = AppTheme.colors.text
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                AppText(
                    text = stringResource(Res.string.default_tag_desc),
                    style = AppTheme.textStyles.sub.copy(fontSize = 13.sp),
                    color = AppTheme.colors.subText
                )
                Spacer(modifier = Modifier.height(10.dp))
                AppItemEdit(
                    text = input,
                    onChange = { input = it.replace("#", "").replace("\n", "") },
                    modifier = Modifier.fillMaxWidth(),
                    hint = stringResource(Res.string.default_tag_hint),
                )
            }
        },
        confirmButton = {
            AppTextButton(
                onClick = {
                    onConfirm(input.trim())
                    onDismissRequest()
                },
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.ok)
            )
        },
        dismissButton = {
            AppTextButton(
                onClick = onDismissRequest,
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.cancel),
                textColor = AppTheme.colors.subText,
                backgroundColor = AppTheme.colors.subBackground
            )
        },
    )
}
