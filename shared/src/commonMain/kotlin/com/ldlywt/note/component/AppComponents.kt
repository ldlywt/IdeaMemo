package com.ldlywt.note.component

// 阶段 4：SaltUI 组件的 Material3 复刻（commonMain），收敛原 SaltUI 用法。
//
// 盘点结论：全项目实际用到的 SaltUI 组件只有 Text / TextButton / Item /
// ItemTitle / ItemEdit / ItemEditPassword / RoundedColumn / ItemOutSpacer /
// ItemOutHalfSpacer / BasicDialog / YesNoDialog / PopupMenu / PopupMenuItem /
// PopupState，主题令牌见 ui/theme/AppUiTheme.kt。本文件以 App* 前缀逐一复刻，
// 保持原视觉语言：强调色（橙色主题等）填充按钮、语义色图标、圆角卡片分组、
// 56dp 设置行、弹窗 popup 底色。Android 调用点仅改名，参数语义不变；
// 桌面端直接复用同一套组件。

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.PopupProperties
import com.ldlywt.note.shared.resources.*
import com.ldlywt.note.ui.theme.AppTheme
import org.jetbrains.compose.resources.stringResource

/** 原 SaltUI Text：默认 main 样式，显式参数覆盖样式对应字段。 */
@Composable
fun AppText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    style: TextStyle = AppTheme.textStyles.main,
) {
    Text(
        text = text,
        modifier = modifier,
        color = color.takeOrElse { style.color.takeOrElse { AppTheme.colors.text } },
        fontSize = fontSize,
        fontStyle = fontStyle,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        textAlign = textAlign,
        lineHeight = lineHeight,
        maxLines = maxLines,
        overflow = overflow,
        softWrap = softWrap,
        style = style,
    )
}

/**
 * 原 SaltUI TextButton：强调色填充、圆角的整行按钮。
 * 取消类按钮由调用方传 textColor=subText / backgroundColor=subBackground。
 */
@Composable
fun AppTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    text: String,
    textColor: Color = AppTheme.colors.onHighlight,
    backgroundColor: Color = AppTheme.colors.highlight,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = backgroundColor,
            contentColor = textColor,
            disabledContainerColor = backgroundColor.copy(alpha = 0.4f),
            disabledContentColor = textColor.copy(alpha = 0.6f),
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
    ) {
        Text(text = text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** 原 SaltUI Item：56dp 设置行，语义色图标 + 文字 + 右箭头。 */
@Composable
fun AppItem(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    text: String,
    sub: String? = null,
    iconPainter: Painter? = null,
    iconColor: Color? = null,
    enabled: Boolean = true,
    showArrow: Boolean = true,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .alpha(if (enabled) 1f else 0.5f)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(
                horizontal = AppTheme.dimens.innerHorizontalPadding,
                vertical = AppTheme.dimens.innerVerticalPadding,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        iconPainter?.let {
            Image(
                painter = it,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                colorFilter = iconColor?.let { c -> ColorFilter.tint(c) },
            )
            Spacer(modifier = Modifier.width(AppTheme.dimens.contentPadding))
        }
        Column(modifier = Modifier.weight(1f)) {
            AppText(
                text = text,
                color = if (enabled) AppTheme.colors.text else AppTheme.colors.subText,
            )
            if (sub != null) {
                Spacer(modifier = Modifier.height(2.dp))
                AppText(text = sub, style = AppTheme.textStyles.sub)
            }
        }
        if (showArrow) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = AppTheme.colors.subText,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** 原 SaltUI ItemTitle：分组小标题。 */
@Composable
fun AppItemTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    AppText(
        text = text,
        modifier = modifier.padding(
            horizontal = AppTheme.dimens.outerHorizontalPadding,
            vertical = AppTheme.dimens.outerVerticalPadding,
        ),
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = AppTheme.colors.subText,
    )
}

/** 原 SaltUI ItemEdit：圆角浅底输入行，hint 为占位文字。 */
@Composable
fun AppItemEdit(
    text: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    hint: String = "",
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions(),
) {
    AppItemEditField(
        text = text,
        onChange = onChange,
        modifier = modifier,
        hint = hint,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        isPassword = false,
    )
}

/** 原 SaltUI ItemEditPassword：密码输入行，带可见性切换。 */
@Composable
fun AppItemEditPassword(
    text: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    hint: String = "",
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions(),
) {
    AppItemEditField(
        text = text,
        onChange = onChange,
        modifier = modifier,
        hint = hint,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        isPassword = true,
    )
}

@Composable
private fun AppItemEditField(
    text: String,
    onChange: (String) -> Unit,
    modifier: Modifier,
    hint: String,
    keyboardOptions: KeyboardOptions,
    keyboardActions: KeyboardActions,
    isPassword: Boolean,
) {
    var passwordVisible by remember { mutableStateOf(false) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(AppTheme.colors.background)
            .padding(horizontal = AppTheme.dimens.innerHorizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicTextField(
            value = text,
            onValueChange = onChange,
            modifier = Modifier.weight(1f),
            textStyle = AppTheme.textStyles.main,
            cursorBrush = SolidColor(AppTheme.colors.highlight),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            singleLine = true,
            visualTransformation = if (isPassword && !passwordVisible) {
                PasswordVisualTransformation()
            } else {
                VisualTransformation.None
            },
            decorationBox = { innerTextField ->
                Box {
                    if (text.isEmpty()) {
                        AppText(text = hint, color = AppTheme.colors.subText)
                    }
                    innerTextField()
                }
            },
        )
        if (isPassword) {
            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                Icon(
                    imageVector = if (passwordVisible) {
                        Icons.Rounded.Visibility
                    } else {
                        Icons.Rounded.VisibilityOff
                    },
                    contentDescription = stringResource(Res.string.password),
                    tint = AppTheme.colors.subText,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/**
 * 原 SaltUI RoundedColumn：圆角卡片分组容器。
 * 外边距与 SaltUI 一致（左右 outerHorizontalPadding、上下 outerVerticalPadding），
 * 底色 subBackground，圆角 16dp。
 */
@Composable
fun AppRoundedColumn(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = AppTheme.dimens.outerHorizontalPadding,
                vertical = AppTheme.dimens.outerVerticalPadding,
            )
            .clip(RoundedCornerShape(16.dp))
            .background(AppTheme.colors.subBackground),
        content = content,
    )
}

/** 原 SaltUI ItemOutSpacer：弹窗/分组外侧留白。 */
@Composable
fun AppItemOutSpacer() {
    Spacer(modifier = Modifier.height(AppTheme.dimens.outerVerticalPadding * 2))
}

/** 原 SaltUI ItemOutHalfSpacer：半份外侧留白。 */
@Composable
fun AppItemOutHalfSpacer() {
    Spacer(modifier = Modifier.height(AppTheme.dimens.outerVerticalPadding))
}

/** 原 SaltUI BasicDialog：popup 底色圆角弹窗，内容自带内边距。 */
@Composable
fun AppBasicDialog(
    onDismissRequest: () -> Unit,
    properties: DialogProperties = DialogProperties(),
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(onDismissRequest = onDismissRequest, properties = properties) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = AppTheme.colors.popup,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(content = content)
        }
    }
}

/** 原 SaltUI YesNoDialog：标题 + 内容 + 取消/确定双按钮。 */
@Composable
fun AppYesNoDialog(
    title: String,
    content: String,
    onConfirm: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    AppBasicDialog(onDismissRequest = onDismissRequest) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppTheme.dimens.outerHorizontalPadding)
        ) {
            AppItemOutSpacer()
            AppText(
                text = title,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = AppTheme.colors.text,
            )
            Spacer(modifier = Modifier.height(AppTheme.dimens.innerVerticalPadding))
            AppText(
                text = content,
                style = AppTheme.textStyles.paragraph,
                color = AppTheme.colors.subText,
            )
            AppItemOutSpacer()
            Row(modifier = Modifier.fillMaxWidth()) {
                AppTextButton(
                    onClick = onDismissRequest,
                    modifier = Modifier.weight(1f),
                    text = stringResource(Res.string.cancel),
                    textColor = AppTheme.colors.subText,
                    backgroundColor = AppTheme.colors.subBackground,
                )
                Spacer(modifier = Modifier.width(AppTheme.dimens.contentPadding))
                AppTextButton(
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f),
                    text = stringResource(Res.string.ok),
                )
            }
            AppItemOutSpacer()
        }
    }
}

/** 原 SaltUI PopupState：菜单展开状态（expend 属性与 expend() 方法同名，沿用原 API）。 */
class AppPopupState {
    var expend: Boolean by mutableStateOf(false)
        private set

    fun expend() {
        expend = true
    }

    fun dismiss() {
        expend = false
    }
}

@Composable
fun rememberAppPopupState(): AppPopupState = remember { AppPopupState() }

/** 原 SaltUI PopupMenu：popup 底色圆角下拉菜单。 */
@Composable
fun AppPopupMenu(
    modifier: Modifier = Modifier,
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    offset: DpOffset = DpOffset.Zero,
    properties: PopupProperties = PopupProperties(focusable = true),
    content: @Composable ColumnScope.() -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        offset = offset,
        properties = properties,
        shape = RoundedCornerShape(16.dp),
        containerColor = AppTheme.colors.popup,
        content = content,
    )
}

/** 原 SaltUI PopupMenuItem：图标 + 文字，选中态强调色 + 对勾。 */
@Composable
fun AppPopupMenuItem(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    text: String,
    selected: Boolean = false,
    iconPainter: Painter? = null,
    iconColor: Color? = null,
) {
    DropdownMenuItem(
        text = {
            AppText(
                text = text,
                color = if (selected) AppTheme.colors.highlight else AppTheme.colors.text,
            )
        },
        onClick = onClick,
        modifier = modifier,
        leadingIcon = iconPainter?.let { painter ->
            {
                Image(
                    painter = painter,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    colorFilter = ColorFilter.tint(iconColor ?: AppTheme.colors.text),
                )
            }
        },
        trailingIcon = if (selected) {
            {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = AppTheme.colors.highlight,
                    modifier = Modifier.size(18.dp),
                )
            }
        } else {
            null
        },
        colors = MenuDefaults.itemColors(
            textColor = if (selected) AppTheme.colors.highlight else AppTheme.colors.text,
        ),
    )
}
