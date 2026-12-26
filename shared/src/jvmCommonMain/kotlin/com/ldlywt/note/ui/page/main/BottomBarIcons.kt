package com.ldlywt.note.ui.page.main

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke

/** 参考图底部输入胶囊左侧的「点 + 两道声波」语音图标。 */
@Composable
fun VoiceWaveIcon(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier) {
        val s = size.minDimension / 24f
        drawCircle(
            color = color,
            radius = 1.7f * s,
            center = Offset(3.8f * s, 12f * s)
        )
        drawPath(
            path = Path().apply {
                moveTo(8.4f * s, 7.3f * s)
                cubicTo(11.2f * s, 9.4f * s, 11.2f * s, 14.6f * s, 8.4f * s, 16.7f * s)
            },
            color = color,
            style = Stroke(width = 2.1f * s, cap = StrokeCap.Round)
        )
        drawPath(
            path = Path().apply {
                moveTo(13.0f * s, 4.6f * s)
                cubicTo(17.8f * s, 8.2f * s, 17.8f * s, 15.8f * s, 13.0f * s, 19.4f * s)
            },
            color = color,
            style = Stroke(width = 2.3f * s, cap = StrokeCap.Round)
        )
    }
}

/** 参考图首个 tab 的「气泡 + 竖线 + 左箭头」图标；选中为实心气泡配镂空符号。 */
@Composable
fun TaskBubbleIcon(
    selected: Boolean,
    color: Color,
    cutoutColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier) {
        val s = size.minDimension / 24f
        val bubble = Path().apply {
            moveTo(8.2f * s, 3.5f * s)
            lineTo(16.8f * s, 3.5f * s)
            cubicTo(19.6f * s, 3.5f * s, 21.5f * s, 5.5f * s, 21.5f * s, 8.3f * s)
            lineTo(21.5f * s, 13.6f * s)
            cubicTo(21.5f * s, 16.4f * s, 19.6f * s, 18.4f * s, 16.8f * s, 18.4f * s)
            lineTo(10.2f * s, 18.4f * s)
            lineTo(6.8f * s, 21.0f * s)
            cubicTo(6.1f * s, 21.5f * s, 5.2f * s, 21.0f * s, 5.4f * s, 20.2f * s)
            lineTo(6.0f * s, 17.3f * s)
            cubicTo(3.6f * s, 16.6f * s, 2.0f * s, 14.6f * s, 2.0f * s, 12.0f * s)
            lineTo(2.0f * s, 8.3f * s)
            cubicTo(2.0f * s, 5.5f * s, 4.2f * s, 3.5f * s, 8.2f * s, 3.5f * s)
            close()
        }
        if (selected) {
            drawPath(bubble, color)
        } else {
            drawPath(
                bubble,
                color,
                style = Stroke(width = 1.8f * s, join = StrokeJoin.Round)
            )
        }
        val markColor = if (selected) cutoutColor else color
        drawLine(
            color = markColor,
            start = Offset(7.6f * s, 9.2f * s),
            end = Offset(7.6f * s, 13.4f * s),
            strokeWidth = 1.9f * s,
            cap = StrokeCap.Round
        )
        drawPath(
            path = Path().apply {
                moveTo(14.0f * s, 9.5f * s)
                lineTo(11.4f * s, 11.3f * s)
                lineTo(14.0f * s, 13.1f * s)
            },
            color = markColor,
            style = Stroke(
                width = 1.9f * s,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

/** 参考图「闹钟 + 对勾」图标。 */
@Composable
fun AlarmCheckIcon(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier) {
        val s = size.minDimension / 24f
        val stroke = Stroke(
            width = 1.8f * s,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
        drawCircle(
            color = color,
            radius = 6.8f * s,
            center = Offset(12f * s, 13.2f * s),
            style = stroke
        )
        drawLine(color, Offset(4.5f * s, 5.3f * s), Offset(6.8f * s, 7.4f * s), 1.8f * s, StrokeCap.Round)
        drawLine(color, Offset(19.5f * s, 5.3f * s), Offset(17.2f * s, 7.4f * s), 1.8f * s, StrokeCap.Round)
        drawLine(color, Offset(6.2f * s, 20.2f * s), Offset(7.9f * s, 18.3f * s), 1.8f * s, StrokeCap.Round)
        drawLine(color, Offset(17.8f * s, 20.2f * s), Offset(16.1f * s, 18.3f * s), 1.8f * s, StrokeCap.Round)
        drawPath(
            path = Path().apply {
                moveTo(9.3f * s, 13.3f * s)
                lineTo(11.2f * s, 15.2f * s)
                lineTo(15.0f * s, 11.2f * s)
            },
            color = color,
            style = stroke
        )
    }
}

/** 参考图「指南针」图标，圆环右下留缺口。 */
@Composable
fun CompassIcon(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier) {
        val s = size.minDimension / 24f
        val stroke = Stroke(
            width = 1.8f * s,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
        drawArc(
            color = color,
            startAngle = 42f,
            sweepAngle = 285f,
            useCenter = false,
            topLeft = Offset(3.6f * s, 3.6f * s),
            size = Size(16.8f * s, 16.8f * s),
            style = stroke
        )
        drawPath(
            path = Path().apply {
                moveTo(15.8f * s, 8.0f * s)
                lineTo(17.2f * s, 9.4f * s)
                lineTo(9.6f * s, 16.0f * s)
                lineTo(8.4f * s, 14.8f * s)
                close()
            },
            color = color,
            style = stroke
        )
        drawLine(
            color = color,
            start = Offset(8.4f * s, 14.8f * s),
            end = Offset(15.8f * s, 8.0f * s),
            strokeWidth = 1.5f * s,
            cap = StrokeCap.Round
        )
    }
}

/** 参考图「我的」人像轮廓图标。 */
@Composable
fun PersonOutlineIcon(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier) {
        val s = size.minDimension / 24f
        val stroke = Stroke(
            width = 1.8f * s,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
        drawCircle(
            color = color,
            radius = 3.4f * s,
            center = Offset(12f * s, 7.8f * s),
            style = stroke
        )
        drawPath(
            path = Path().apply {
                moveTo(4.8f * s, 19.4f * s)
                cubicTo(5.3f * s, 16.0f * s, 8.1f * s, 14.4f * s, 12f * s, 14.4f * s)
                cubicTo(15.9f * s, 14.4f * s, 18.7f * s, 16.0f * s, 19.2f * s, 19.4f * s)
                close()
            },
            color = color,
            style = stroke
        )
    }
}

/** 用户提供 SVG 的标签吊牌：细线描边 + 实心圆点孔（左上头部），尖角朝右下（48 网格换算为 24）。 */
@Composable
fun SlantedTagIcon(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier) {
        val s = size.minDimension / 24f
        drawPath(
            path = Path().apply {
                moveTo(21.0845f * s, 14.6226f * s)
                lineTo(14.6316f * s, 21.0756f * s)
                cubicTo(
                    14.294f * s, 21.4136f * s,
                    13.8358f * s, 21.6035f * s,
                    13.358f * s, 21.6035f * s
                )
                cubicTo(
                    12.8803f * s, 21.6035f * s,
                    12.4222f * s, 21.4136f * s,
                    12.0846f * s, 21.0756f * s
                )
                lineTo(4f * s, 13f * s)
                lineTo(4f * s, 4f * s)
                lineTo(13f * s, 4f * s)
                lineTo(21.0845f * s, 12.0846f * s)
                cubicTo(
                    21.7825f * s, 12.7866f * s,
                    21.7825f * s, 13.9205f * s,
                    21.0845f * s, 14.6226f * s
                )
                close()
            },
            color = color,
            style = Stroke(width = 2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawCircle(
            color = color,
            radius = 1.25f * s,
            center = Offset(9.25f * s, 9.25f * s)
        )
    }
}
