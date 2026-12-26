package com.ldlywt.note.component

import com.ldlywt.note.ui.theme.AppTheme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.ldlywt.note.shared.resources.*

/**
 * 项目统一风格的弹框：基于 SaltUI [AppBasicDialog]，与设置页、欢迎页等保持一致。
 */
@Composable
fun RYDialog(
    modifier: Modifier = Modifier,
    visible: Boolean,
    properties: DialogProperties = DialogProperties(),
    onDismissRequest: () -> Unit = {},
    icon: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable (() -> Unit)? = null,
) {
    if (!visible) return
    AppBasicDialog(
        onDismissRequest = onDismissRequest,
        properties = properties
    ) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(
                    horizontal = AppTheme.dimens.outerHorizontalPadding,
                    vertical = AppTheme.dimens.outerVerticalPadding
                )
        ) {
            icon?.let {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { it() }
                Spacer(modifier = Modifier.height(AppTheme.dimens.contentPadding))
            }
            title?.let {
                it()
                Spacer(modifier = Modifier.height(AppTheme.dimens.innerVerticalPadding))
            }
            text?.let {
                it()
                Spacer(modifier = Modifier.height(AppTheme.dimens.innerVerticalPadding))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppTheme.dimens.contentPadding)
            ) {
                dismissButton?.let {
                    Box(Modifier.weight(1f)) { it() }
                }
                Box(Modifier.weight(1f)) { confirmButton() }
            }
        }
    }
}

@Composable
fun ConfirmDialog(
    visible: Boolean,
    title: String,
    content: String,
    onDismissRequest: () -> Unit,
    onConfirmRequest: () -> Unit
) {
    RYDialog(
        visible = visible,
        title = {
            AppText(
                text = title,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = AppTheme.colors.text
            )
        },
        text = {
            AppText(
                text = content,
                style = AppTheme.textStyles.paragraph,
                color = AppTheme.colors.subText
            )
        },
        confirmButton = {
            AppTextButton(
                onClick = onConfirmRequest,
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
