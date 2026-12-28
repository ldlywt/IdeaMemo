package com.ldlywt.note.component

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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ldlywt.note.R
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.moriafly.salt.ui.ItemEdit
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.TextButton
import com.moriafly.salt.ui.UnstableSaltApi
import kotlinx.coroutines.delay

/**
 * 设置默认标签的输入弹框。用户可输入例如 inbox，留空表示关闭自动添加。
 */
@OptIn(UnstableSaltApi::class)
@Composable
fun DefaultTagDialog(
    current: String,
    visible: Boolean,
    onDismissRequest: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val tokens = LocalDensityTokens.current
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
            Text(
                text = stringResource(R.string.default_tag),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = SaltTheme.colors.text
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.default_tag_desc),
                    style = SaltTheme.textStyles.sub.copy(fontSize = 13.sp),
                    color = SaltTheme.colors.subText
                )
                Spacer(modifier = Modifier.height(tokens.sectionGap))
                ItemEdit(
                    text = input,
                    onChange = { input = it.replace("#", "").replace("\n", "") },
                    modifier = Modifier.fillMaxWidth(),
                    hint = stringResource(R.string.default_tag_hint),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(input.trim())
                    onDismissRequest()
                },
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(R.string.ok)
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
