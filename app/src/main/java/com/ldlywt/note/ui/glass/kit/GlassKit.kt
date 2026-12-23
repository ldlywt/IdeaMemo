package com.ldlywt.note.ui.glass.kit

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ldlywt.note.component.GlassBouncySpring
import com.ldlywt.note.component.glassSurface
import com.ldlywt.note.ui.glass.GlassTheme

/**
 * 自研液态玻璃组件库（替代 SaltUI）。
 *
 * 保留与旧组件同名的 API 与参数，页面层只需把 import 指向本包，业务调用点零改动。
 * 所有表面使用 glassSurface / glassPanel 玻璃材质，交互回弹统一用物理弹簧。
 */

@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    style: TextStyle = GlassTheme.textStyles.main,
) {
    androidx.compose.material3.Text(
        text = text,
        modifier = modifier,
        color = if (color == Color.Unspecified) style.color else color,
        fontSize = fontSize,
        fontStyle = fontStyle,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        letterSpacing = letterSpacing,
        textDecoration = textDecoration,
        textAlign = textAlign,
        lineHeight = lineHeight,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines,
        onTextLayout = onTextLayout,
        style = style,
    )
}

@Composable
fun TextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    text: String,
    textColor: Color = GlassTheme.colors.highlight,
    backgroundColor: Color = GlassTheme.colors.highlight.copy(alpha = 0.12f),
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = GlassBouncySpring,
        label = "textButtonPress",
    )
    Box(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(14.dp))
            .background(backgroundColor)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick)
            .heightIn(min = 44.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, color = textColor, fontSize = 15.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
    }
}

@Composable
fun TitleBar(
    onBack: () -> Unit,
    text: String,
    showBackBtn: Boolean = true,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showBackBtn) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    tint = GlassTheme.colors.text,
                )
            }
        } else {
            Spacer(Modifier.width(12.dp))
        }
        Text(text = text, fontSize = 21.sp, fontWeight = FontWeight.SemiBold, color = GlassTheme.colors.text)
    }
}

@Composable
fun RoundedColumn(
    modifier: Modifier = Modifier,
    backgroundColor: Color = GlassTheme.colors.subBackground,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .glassSurface(RoundedCornerShape(20.dp))
            .padding(vertical = 4.dp),
        content = content,
    )
}

enum class ItemArrowType { None, Arrow, Link }

@Composable
fun ItemTitle(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = GlassTheme.colors.subText,
    )
}

@Composable
fun ItemText(text: String) {
    Text(text = text, color = GlassTheme.colors.subText, fontSize = 13.sp)
}

@Composable
fun Item(
    onClick: () -> Unit,
    enabled: Boolean = true,
    iconPainter: Painter? = null,
    iconPaddingValues: PaddingValues = PaddingValues(0.dp),
    iconColor: Color? = null,
    text: String,
    sub: String? = null,
    subColor: Color = GlassTheme.colors.subText,
    arrowType: ItemArrowType = ItemArrowType.None,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.985f else 1f,
        animationSpec = GlassBouncySpring,
        label = "itemPress",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .heightIn(min = 52.dp)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        iconPainter?.let {
            Image(
                painter = it,
                contentDescription = null,
                modifier = Modifier.size(22.dp).padding(iconPaddingValues),
                colorFilter = iconColor?.let { c -> ColorFilter.tint(c) },
            )
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(text = text, color = if (enabled) GlassTheme.colors.text else GlassTheme.colors.subText)
            if (!sub.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(text = sub, color = subColor, style = GlassTheme.textStyles.sub)
            }
        }
    }
}

@Composable
fun ItemSwitcher(
    state: Boolean,
    onChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    iconPainter: Painter? = null,
    iconPaddingValues: PaddingValues = PaddingValues(0.dp),
    iconColor: Color? = null,
    text: String,
    sub: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(enabled = enabled) { onChange(!state) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        iconPainter?.let {
            Image(
                painter = it, contentDescription = null,
                modifier = Modifier.size(22.dp).padding(iconPaddingValues),
                colorFilter = iconColor?.let { c -> ColorFilter.tint(c) },
            )
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(text = text, color = GlassTheme.colors.text)
            if (!sub.isNullOrBlank()) Text(text = sub, style = GlassTheme.textStyles.sub)
        }
        Box(
            modifier = Modifier
                .size(width = 40.dp, height = 22.dp)
                .clip(CircleShape)
                .background(if (state) GlassTheme.colors.highlight else GlassTheme.colors.stroke),
            contentAlignment = if (state) Alignment.CenterEnd else Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .padding(horizontal = 3.dp)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(Color.White),
            )
        }
    }
}

@Composable
fun ItemEdit(
    text: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: Color = GlassTheme.colors.subBackground,
    hint: String = "",
    hintColor: Color = GlassTheme.colors.subText,
    readOnly: Boolean = false,
    paddingValues: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .glassSurface(RoundedCornerShape(14.dp))
            .padding(paddingValues),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f)) {
            BasicTextField(
                value = text,
                onValueChange = onChange,
                modifier = Modifier.fillMaxWidth(),
                textStyle = GlassTheme.textStyles.main,
                cursorBrush = SolidColor(GlassTheme.colors.highlight),
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                visualTransformation = visualTransformation,
                readOnly = readOnly,
                singleLine = true,
            )
            if (text.isEmpty() && hint.isNotEmpty()) {
                Text(text = hint, color = hintColor, fontSize = 15.sp)
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun ItemEditPassword(
    text: String,
    onChange: (String) -> Unit,
    backgroundColor: Color = GlassTheme.colors.subBackground,
    hint: String = "",
    hintColor: Color = GlassTheme.colors.subText,
    readOnly: Boolean = false,
    paddingValues: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    keyboardOptions: KeyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    ItemEdit(
        text = text,
        onChange = onChange,
        backgroundColor = backgroundColor,
        hint = hint,
        hintColor = hintColor,
        readOnly = readOnly,
        paddingValues = paddingValues,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        visualTransformation = PasswordVisualTransformation(),
    )
}

@Composable
fun ItemOutSpacer() = Spacer(Modifier.height(16.dp))

@Composable
fun ItemOutHalfSpacer() = Spacer(Modifier.height(8.dp))

@Composable
fun ItemSpacer() = Spacer(Modifier.height(8.dp))

@Composable
fun ItemDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(1.dp)
            .background(GlassTheme.colors.stroke.copy(alpha = 0.5f))
    )
}

@Composable
fun ItemContainer(content: @Composable BoxScopeMarker.() -> Unit) {
    Box(modifier = Modifier.fillMaxWidth(), content = content)
}

typealias BoxScopeMarker = androidx.compose.foundation.layout.BoxScope
