package com.ldlywt.note.component

// 阶段 4：原 MySaltUi（ItemPopup/AppDragHandle/ConfirmDialog）迁入 shared，
// 去 Android 依赖：屏幕宽度改 BoxWithConstraints，密度改 LocalDensity，
// 弹窗定位算法自 Tools.calPopupLocation 内联，默认文案改 CMP Resources。

import com.ldlywt.note.ui.theme.AppTheme

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.ldlywt.note.shared.resources.*


@Composable
fun ItemPopup(  //TODO 根据文字长度自动调整宽度
    state: AppPopupState,
    enabled: Boolean = true,
    iconPainter: Painter? = null,
    iconPaddingValues: PaddingValues = PaddingValues(0.dp),
    iconColor: Color? = null,
    text: String,
    sub: String? = null,
    selectedItem: String = "",
    popupWidth: Int = 160,
    rightSubWeight: Float = 0.5f,
    content: @Composable ColumnScope.() -> Unit
) {
    val density = LocalDensity.current.density
    BoxWithConstraints {
        val screenWidthDp = maxWidth.value.toInt()
        val boxWidth = remember { mutableFloatStateOf(0f) }
        val clickOffsetX = remember { mutableFloatStateOf(0f) }
        val interactionSource = remember { MutableInteractionSource() }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .alpha(if (enabled) 1f else 0.5f)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { offset ->
                            clickOffsetX.floatValue = offset.x
                            state.expend()
                        },
                        onPress = { offset ->
                            val press = PressInteraction.Press(offset)
                            interactionSource.emit(press)
                            tryAwaitRelease()
                            interactionSource.emit(PressInteraction.Release(press))
                        })
                }
                .onGloballyPositioned { layoutCoordinates ->
                    boxWidth.floatValue = layoutCoordinates.size.width.toFloat()
                }
                .padding(
                    horizontal = AppTheme.dimens.innerHorizontalPadding,
                    vertical = AppTheme.dimens.innerVerticalPadding
                ),
            verticalAlignment = Alignment.CenterVertically
        )
        {
            iconPainter?.let {
                Image(
                    modifier = Modifier
                        .size(24.dp)
                        .padding(iconPaddingValues),
                    painter = iconPainter,
                    contentDescription = null,
                    colorFilter = iconColor?.let { ColorFilter.tint(iconColor) }
                )
                Spacer(modifier = Modifier.width(AppTheme.dimens.contentPadding))
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                AppText(
                    text = text,
                    color = if (enabled) AppTheme.colors.text else AppTheme.colors.subText
                )
                if (sub != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    AppText(
                        text = sub,
                        style = AppTheme.textStyles.sub
                    )
                }
            }
            Spacer(modifier = Modifier.width(AppTheme.dimens.contentPadding))
            AppText(
                modifier = Modifier
                    .weight(if (selectedItem.isEmpty()) 0.001f else rightSubWeight),
                text = selectedItem,
                color = AppTheme.colors.subText,
                fontSize = 14.sp,
                textAlign = TextAlign.End
            )
            Icon(
                modifier = Modifier
                    .size(20.dp),
                painter = painterResource(Res.drawable.ic_arrow_drop_down),
                contentDescription = null,
                tint = AppTheme.colors.subText
            )
        }
        AppPopupMenu(
            modifier = Modifier.width(popupWidth.dp),  //TODO 宽度
            expanded = state.expend,
            onDismissRequest = {
                state.dismiss()
            },
            offset = DpOffset(
                calPopupLocation(
                    density,
                    clickOffsetX.floatValue,
                    popupWidth,
                    screenWidthDp
                ).dp,
                0.dp
            ),
        ) {
            content()
        }
    }
}


/**
 * 项目统一风格的底部面板拖拽把手，替代 Material 默认的 DragHandle。
 */
@Composable
fun AppDragHandle() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = 32.dp, height = 4.dp)
                .background(AppTheme.colors.subText.copy(alpha = 0.4f), RoundedCornerShape(2.dp))
        )
    }
}

@Composable
fun ConfirmDialog(
    onDismissRequest: () -> Unit,
    properties: DialogProperties = DialogProperties(),
    title: String? = null,
    confirmText: String? = null,
    content: @Composable () -> Unit
) {
    AppBasicDialog(
        onDismissRequest = onDismissRequest,
        properties = properties
    ) {
        title?.let {
            AppText(
                text = title,
                modifier = Modifier.padding(horizontal = AppTheme.dimens.outerHorizontalPadding),
                fontSize = 18.sp,
                color = AppTheme.colors.text,
                fontWeight = FontWeight.Bold
            )
        }
        AppItemOutSpacer()
        Box(modifier = Modifier.padding(horizontal = AppTheme.dimens.outerHorizontalPadding)) {
            content()
        }
        AppItemOutSpacer()
        AppTextButton(
            onClick = {
                onDismissRequest()
            },
            modifier = Modifier
                .padding(horizontal = AppTheme.dimens.outerHorizontalPadding),
            text = confirmText ?: stringResource(Res.string.sure)
        )
        AppItemOutSpacer()
    }
}
/** 弹窗横向定位（原 Tools.calPopupLocation，算法不变）。 */
private fun calPopupLocation(
    density: Float,
    clickOffsetX: Float,
    popupWidth: Int,
    screenWidthDp: Int,
): Float {
    val temp = (clickOffsetX / (density + 0.245f))
    return if (temp < 42 + popupWidth / 2) {
        16f
    } else if (temp > (screenWidthDp - popupWidth)) {
        (screenWidthDp - popupWidth - 42).toFloat()
    } else {
        temp - popupWidth + 84
    }
}
