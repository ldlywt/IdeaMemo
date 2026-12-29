package com.ldlywt.note.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.ldlywt.note.R
import com.ldlywt.note.ui.motion.Motion
import com.ldlywt.note.ui.motion.MotionEnterKind
import com.ldlywt.note.ui.motion.motionEnter
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.TextButton
import com.moriafly.salt.ui.dialog.BasicDialog

/**
 * 项目统一风格的弹框：基于 SaltUI [BasicDialog]，与设置页、欢迎页等保持一致。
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
    BasicDialog(
        onDismissRequest = onDismissRequest,
        properties = properties
    ) {
        Column(
            modifier = modifier
                // 弹窗统一弹簧升起 320ms（scale 0.72→1 过冲 + 淡入），遮罩由 Dialog 淡入
                .motionEnter(kind = MotionEnterKind.Pop, durationMs = Motion.Sheet)
                .fillMaxWidth()
                .padding(horizontal = 15.dp, vertical = 12.dp)
        ) {
            icon?.let {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { it() }
                Spacer(modifier = Modifier.height(9.dp))
            }
            title?.let {
                it()
                Spacer(modifier = Modifier.height(7.dp))
            }
            text?.let {
                it()
                Spacer(modifier = Modifier.height(7.dp))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(9.dp)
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
    onConfirmRequest: () -> Unit,
    confirmText: String? = null,
    dismissText: String? = null,
) {
    RYDialog(
        visible = visible,
        title = {
            Text(
                text = title,
                fontSize = 16.sp,
                lineHeight = 23.sp,
                fontWeight = FontWeight.SemiBold,
                color = SaltTheme.colors.text
            )
        },
        text = {
            Text(
                text = content,
                fontSize = 14.5.sp,
                lineHeight = 21.sp,
                color = SaltTheme.colors.subText
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirmRequest,
                modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                text = confirmText ?: stringResource(R.string.ok)
            )
        },
        dismissButton = {
            TextButton(
                onClick = onDismissRequest,
                modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                text = dismissText ?: stringResource(R.string.cancel),
                textColor = SaltTheme.colors.subText,
                backgroundColor = SaltTheme.colors.subBackground
            )
        },
    )
}
