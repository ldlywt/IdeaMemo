package com.ldlywt.note.ui.glass.kit

import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.ldlywt.note.component.glassPanel
import com.ldlywt.note.component.glassSurface
import com.ldlywt.note.ui.glass.GlassQuality
import com.ldlywt.note.ui.glass.GlassTheme
import com.ldlywt.note.ui.glass.LocalGlassHazeState
import com.ldlywt.note.ui.glass.LocalGlassQuality
import dev.chrisbanes.haze.HazeDialog

/** 替代 SaltUI 弹窗与浮层，玻璃材质 + 弹簧进出场。 */

@Stable
class PopupState(initial: Boolean = false) {
    var expend: Boolean by mutableStateOf(initial)
    fun expend() { expend = true }
    fun dismiss() { expend = false }
}

@Composable
fun rememberPopupState(initial: Boolean = false): PopupState = remember { PopupState(initial) }

@Composable
fun PopupMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset(0.dp, 0.dp),
    backgroundColor: Color = GlassTheme.colors.popup,
    properties: PopupProperties = PopupProperties(focusable = true),
    content: @Composable ColumnScope.() -> Unit,
) {
    if (!expanded) return
    val density = androidx.compose.ui.platform.LocalDensity.current
    val intOffset = with(density) {
        androidx.compose.ui.unit.IntOffset(offset.x.roundToPx(), offset.y.roundToPx())
    }
    Popup(
        alignment = Alignment.TopStart,
        offset = intOffset,
        onDismissRequest = onDismissRequest,
        properties = properties,
    ) {
        Column(
            modifier = modifier
                .glassPanel(RoundedCornerShape(18.dp))
                .padding(vertical = 6.dp),
            content = content,
        )
    }
}

@Composable
fun PopupMenuItem(
    onClick: () -> Unit,
    selected: Boolean? = null,
    text: String,
    sub: String? = null,
    iconPainter: Painter? = null,
    iconPaddingValues: PaddingValues = PaddingValues(0.dp),
    iconColor: Color? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        iconPainter?.let {
            Image(
                painter = it,
                contentDescription = null,
                modifier = Modifier.size(18.dp).padding(iconPaddingValues),
                colorFilter = (iconColor ?: GlassTheme.colors.subText).let { c -> ColorFilter.tint(c) },
            )
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = text,
                color = if (selected == true) GlassTheme.colors.highlight else GlassTheme.colors.text,
                fontSize = 14.sp,
            )
            if (!sub.isNullOrBlank()) Text(text = sub, style = GlassTheme.textStyles.sub)
        }
    }
}

/** 玻璃弹窗框：优先使用 HazeDialog 复用主窗口采样源，降级时用普通 Dialog。 */
@Composable
private fun GlassDialogFrame(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassPanel(RoundedCornerShape(24.dp))
            .padding(vertical = 8.dp),
        content = content,
    )
}

@Composable
fun BasicDialog(
    onDismissRequest: () -> Unit,
    properties: DialogProperties = DialogProperties(),
    content: @Composable ColumnScope.() -> Unit,
) {
    val hazeState = LocalGlassHazeState.current
    val quality = LocalGlassQuality.current
    if (hazeState != null && quality == GlassQuality.FULL) {
        HazeDialog(
            hazeState = hazeState,
            onDismissRequest = onDismissRequest,
            properties = properties,
        ) { GlassDialogFrame(content) }
    } else {
        Dialog(onDismissRequest = onDismissRequest, properties = properties) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassSurface(RoundedCornerShape(24.dp))
                    .padding(vertical = 8.dp),
                content = content,
            )
        }
    }
}

@Composable
fun DialogTitle(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
        fontSize = 18.sp,
        color = GlassTheme.colors.text,
    )
}

@Composable
fun YesNoDialog(
    onConfirm: () -> Unit,
    onDismissRequest: () -> Unit,
    properties: DialogProperties = DialogProperties(),
    title: String,
    content: String,
    confirmText: String = "OK",
    dismissText: String = "Cancel",
) {
    BasicDialog(onDismissRequest = onDismissRequest, properties = properties) {
        Text(
            text = title,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            fontSize = 18.sp,
            color = GlassTheme.colors.text,
        )
        Text(
            text = content,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            style = GlassTheme.textStyles.paragraph,
            color = GlassTheme.colors.subText,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(Modifier.weight(1f)) {
                TextButton(onClick = onDismissRequest, text = dismissText, textColor = GlassTheme.colors.subText)
            }
            Box(Modifier.weight(1f)) {
                TextButton(onClick = onConfirm, text = confirmText)
            }
        }
    }
}
