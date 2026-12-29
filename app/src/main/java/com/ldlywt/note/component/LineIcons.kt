package com.ldlywt.note.component

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.ldlywt.note.ui.theme.LocalThemeTokens
import com.ldlywt.note.ui.theme.ThemeIconStyle

/**
 * 全 App 统一线条图标：24 网格、圆角端点与转角，底栏 / 侧边栏 / 设置 /
 * 编辑操作 / AI 功能 / 同步与统计共用同一套路径。底衬与线宽随五套主题切换
 * （图标三套设计稿）：A 暖橙圆润=浅橙底衬+2.0 粗线，B 墨黑极简=无底衬 1.6 细线，
 * C 便签双色=便签黄底+青绿错位影，D 暗色=深橙底衬，E 蓝色科技=青蓝方形描边框。
 * 选中态线条加粗，聊天 / AI 主形填实。深色实心底上（如薪火卡）传 backdrop=false。
 */
enum class LineIconKind {
    Chat, List, Ai, Sync,
    Note, Tag, Calendar, Photo, Insight, Wander, Flame, Trash, Gear, Search, Star, Pen, Menu,
    Appearance, Cloud, Lock, Bell, Database, Transfer, Key, Info, Heart,
    Font, Language, Link, Ball, Fingerprint, Wifi, Download, Upload, Phone, Alert, Palette, Layers,
}

@Composable
fun LineIcon(
    kind: LineIconKind,
    color: Color,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    strokeWidth: Float? = null,
    backdrop: Boolean = true,
) {
    val tokens = LocalThemeTokens.current
    val effectiveStroke = strokeWidth
        ?: if (filled) tokens.iconStrokeFilled else tokens.iconStroke
    Canvas(modifier) {
        val s = size.minDimension / 24f
        val stroke = Stroke(width = effectiveStroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        // 在 24 单位坐标系里绘制，线宽随图标尺寸等比缩放
        withTransform({ scale(scaleX = s, scaleY = s, pivot = Offset.Zero) }) {
            // 主题图标底衬：字形占 3.5–20.5，底衬铺满 24 网格不压字形
            if (backdrop) {
                when (tokens.iconStyle) {
                    ThemeIconStyle.ROUNDED_SOFT, ThemeIconStyle.DARK_SOFT -> drawRoundRect(
                        color = tokens.iconBackdrop,
                        topLeft = Offset(0.4f, 0.4f),
                        size = Size(23.2f, 23.2f),
                        cornerRadius = CornerRadius(7f, 7f),
                    )
                    ThemeIconStyle.STICKY_DUO -> {
                        // 青绿错位影 + 便签黄底，双色便签感
                        drawRoundRect(
                            color = tokens.iconAccent,
                            topLeft = Offset(2.2f, 2.2f),
                            size = Size(21.4f, 21.4f),
                            cornerRadius = CornerRadius(5f, 5f),
                        )
                        drawRoundRect(
                            color = tokens.iconBackdrop,
                            topLeft = Offset(0.4f, 0.4f),
                            size = Size(21.4f, 21.4f),
                            cornerRadius = CornerRadius(5f, 5f),
                        )
                    }
                    ThemeIconStyle.TECH_OUTLINE -> drawRoundRect(
                        color = tokens.iconAccent.copy(alpha = 0.75f),
                        topLeft = Offset(0.7f, 0.7f),
                        size = Size(22.6f, 22.6f),
                        cornerRadius = CornerRadius(4f, 4f),
                        style = Stroke(width = 1.1f),
                    )
                    ThemeIconStyle.THIN_LINE -> Unit
                }
            }
            fun path(block: Path.() -> Unit): Path = Path().apply(block)
            fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
                drawLine(color, Offset(x1, y1), Offset(x2, y2), effectiveStroke, StrokeCap.Round)
            fun circle(cx: Float, cy: Float, r: Float, fill: Boolean = false) =
                drawCircle(color, r, Offset(cx, cy), style = if (fill) androidx.compose.ui.graphics.drawscope.Fill else stroke)
            fun arc(left: Float, top: Float, size: Float, start: Float, sweep: Float) =
                drawArc(color, start, sweep, false, Offset(left, top), Size(size, size), style = stroke)
            fun draw(p: Path, fill: Boolean = false) =
                drawPath(p, color, style = if (fill) androidx.compose.ui.graphics.drawscope.Fill else stroke)

            when (kind) {
                LineIconKind.Chat -> draw(path {
                    moveTo(12f, 3.5f)
                    cubicTo(17f, 3.5f, 20.5f, 7.1f, 20.5f, 11.6f)
                    cubicTo(20.5f, 16.1f, 17f, 19.7f, 12f, 19.7f)
                    cubicTo(11f, 19.7f, 10f, 19.55f, 9.1f, 19.26f)
                    lineTo(4.6f, 20.6f)
                    lineTo(5.95f, 16.7f)
                    cubicTo(4.72f, 15.3f, 4f, 13.55f, 4f, 11.6f)
                    cubicTo(4f, 7.1f, 7f, 3.5f, 12f, 3.5f)
                    close()
                }, fill = filled)
                LineIconKind.List, LineIconKind.Note -> {
                    draw(path {
                        moveTo(6f, 3.5f); lineTo(15.5f, 3.5f); lineTo(19f, 7f)
                        lineTo(19f, 20.5f); lineTo(6f, 20.5f); close()
                    })
                    draw(path { moveTo(15.5f, 3.5f); lineTo(15.5f, 7f); lineTo(19f, 7f) })
                    if (kind == LineIconKind.List) {
                        line(9f, 11.5f, 15f, 11.5f); line(9f, 15f, 15f, 15f)
                    } else {
                        line(9f, 12f, 15f, 12f); line(9f, 15.5f, 13f, 15.5f)
                    }
                }
                LineIconKind.Ai -> {
                    draw(path {
                        moveTo(11f, 3.5f)
                        cubicTo(11.35f, 7.4f, 12.6f, 8.65f, 16.5f, 9f)
                        cubicTo(12.6f, 9.35f, 11.35f, 10.6f, 11f, 14.5f)
                        cubicTo(10.65f, 10.6f, 9.4f, 9.35f, 5.5f, 9f)
                        cubicTo(9.4f, 8.65f, 10.65f, 7.4f, 11f, 3.5f)
                        close()
                    }, fill = filled)
                    draw(path {
                        moveTo(18.5f, 14.5f)
                        cubicTo(18.68f, 16.5f, 19.3f, 17.12f, 21.3f, 17.3f)
                        cubicTo(19.3f, 17.48f, 18.68f, 18.1f, 18.5f, 20.1f)
                        cubicTo(18.32f, 18.1f, 17.7f, 17.48f, 15.7f, 17.3f)
                        cubicTo(17.7f, 17.12f, 18.32f, 16.5f, 18.5f, 14.5f)
                        close()
                    })
                }
                LineIconKind.Sync -> {
                    arc(4f, 4f, 16f, 0f, 137.5f)
                    arc(4f, 4f, 16f, 180f, 137.5f)
                    draw(path { moveTo(18.2f, 3.6f); lineTo(18.2f, 6.8f); lineTo(15f, 6.8f) })
                    draw(path { moveTo(5.8f, 20.4f); lineTo(5.8f, 17.2f); lineTo(9f, 17.2f) })
                }
                LineIconKind.Tag -> {
                    draw(path {
                        moveTo(3.5f, 12.2f); lineTo(3.5f, 5.2f)
                        quadraticBezierTo(3.5f, 3.5f, 5.2f, 3.5f)
                        lineTo(12.2f, 3.5f); lineTo(20.5f, 12f); lineTo(12.2f, 20.3f)
                        quadraticBezierTo(11f, 21.5f, 9.7f, 20.3f)
                        lineTo(3.5f, 14.1f)
                        quadraticBezierTo(2.7f, 13.3f, 3.5f, 12.2f)
                        close()
                    })
                    circle(8f, 8f, 1.4f)
                }
                LineIconKind.Calendar -> {
                    drawRoundRect(color, Offset(3.5f, 5f), Size(17f, 16f), CornerRadius(3f, 3f), style = stroke)
                    line(3.5f, 10f, 20.5f, 10f)
                    line(8f, 3f, 8f, 7f); line(16f, 3f, 16f, 7f)
                    circle(8.2f, 14.2f, 0.9f, fill = true)
                    circle(12f, 14.2f, 0.9f, fill = true)
                    circle(15.8f, 14.2f, 0.9f, fill = true)
                }
                LineIconKind.Photo -> {
                    drawRoundRect(color, Offset(3.5f, 4.5f), Size(17f, 15f), CornerRadius(3f, 3f), style = stroke)
                    circle(9f, 9.5f, 1.6f)
                    draw(path {
                        moveTo(4.5f, 17.5f); lineTo(9.3f, 13.2f); lineTo(12.5f, 16f)
                        lineTo(15.5f, 13.4f); lineTo(19.5f, 17f)
                    })
                }
                LineIconKind.Insight -> {
                    line(4f, 20.5f, 20.5f, 20.5f)
                    line(7f, 20.5f, 7f, 14.5f); line(12f, 20.5f, 12f, 8f); line(17f, 20.5f, 17f, 11f)
                }
                LineIconKind.Wander -> {
                    circle(12f, 12f, 8.5f)
                    draw(path {
                        moveTo(15.5f, 8.5f); lineTo(13.5f, 13.5f); lineTo(8.5f, 15.5f)
                        lineTo(10.5f, 10.5f); close()
                    })
                }
                LineIconKind.Flame -> draw(path {
                    moveTo(12f, 21f)
                    cubicTo(16.4f, 21f, 19f, 18.1f, 19f, 14.4f)
                    cubicTo(19f, 11.4f, 17.1f, 9.4f, 15.6f, 7.5f)
                    cubicTo(14.2f, 5.7f, 13f, 4f, 12.8f, 2.5f)
                    cubicTo(10.2f, 4.1f, 8.5f, 6.5f, 8.3f, 9.2f)
                    cubicTo(7.4f, 8.6f, 6.7f, 7.7f, 6.3f, 6.5f)
                    cubicTo(5.4f, 8f, 5f, 10f, 5f, 12.2f)
                    cubicTo(5f, 17.1f, 7.6f, 21f, 12f, 21f)
                    close()
                }, fill = filled)
                LineIconKind.Trash -> {
                    line(4.5f, 6.5f, 19.5f, 6.5f)
                    draw(path {
                        moveTo(9.5f, 6f); lineTo(9.5f, 4.8f)
                        quadraticBezierTo(9.5f, 4f, 10.3f, 4f); lineTo(13.7f, 4f)
                        quadraticBezierTo(14.5f, 4f, 14.5f, 4.8f); lineTo(14.5f, 6f)
                    })
                    draw(path {
                        moveTo(6.5f, 6.5f); lineTo(7.4f, 19f)
                        quadraticBezierTo(7.5f, 20.5f, 9f, 20.5f); lineTo(15f, 20.5f)
                        quadraticBezierTo(16.5f, 20.5f, 16.6f, 19f); lineTo(17.5f, 6.5f)
                    })
                    line(10f, 11f, 10f, 16.5f); line(14f, 11f, 14f, 16.5f)
                }
                LineIconKind.Gear -> {
                    circle(12f, 12f, 3.2f)
                    line(12f, 2.8f, 12f, 5.8f); line(12f, 18.2f, 12f, 21.2f)
                    line(2.8f, 12f, 5.8f, 12f); line(18.2f, 12f, 21.2f, 12f)
                    line(5.5f, 5.5f, 7.6f, 7.6f); line(16.4f, 16.4f, 18.5f, 18.5f)
                    line(18.5f, 5.5f, 16.4f, 7.6f); line(7.6f, 16.4f, 5.5f, 18.5f)
                }
                LineIconKind.Search -> {
                    circle(11f, 11f, 7f)
                    line(15.9f, 15.9f, 20.5f, 20.5f)
                }
                LineIconKind.Star -> draw(path {
                    moveTo(12f, 3.8f); lineTo(14.5f, 9f); lineTo(20.2f, 9.7f)
                    lineTo(16f, 13.6f); lineTo(17.2f, 19.2f); lineTo(12f, 16.4f)
                    lineTo(6.8f, 19.2f); lineTo(8f, 13.6f); lineTo(3.8f, 9.7f)
                    lineTo(9.5f, 9f); close()
                }, fill = filled)
                LineIconKind.Pen -> {
                    draw(path {
                        moveTo(16.5f, 4.5f)
                        quadraticBezierTo(18f, 3f, 19.5f, 4.5f)
                        quadraticBezierTo(21f, 6f, 19.5f, 7.5f)
                        lineTo(8f, 19f); lineTo(3.8f, 20.2f); lineTo(5f, 16f); close()
                    })
                    line(14.5f, 6.5f, 17.5f, 9.5f)
                }
                LineIconKind.Menu -> {
                    line(4f, 8f, 20f, 8f); line(4f, 16f, 20f, 16f)
                }
                LineIconKind.Appearance -> draw(path {
                    arcTo(Rect(3.5f, 3.5f, 20.5f, 20.5f), 16.4f, 237.2f, false)
                    arcTo(Rect(7.22f, 1.22f, 22.78f, 16.78f), -135f, 180f, false)
                    close()
                })
                LineIconKind.Cloud -> draw(path {
                    moveTo(7f, 19.5f); lineTo(17.2f, 19.5f)
                    cubicTo(20.6f, 19.5f, 21.6f, 14.9f, 18f, 11f)
                    cubicTo(16.6f, 7.4f, 11.4f, 6.2f, 6.4f, 12f)
                    cubicTo(3.9f, 12.9f, 3.8f, 18.4f, 7f, 19.5f)
                    close()
                })
                LineIconKind.Lock -> {
                    draw(path {
                        moveTo(5f, 10.5f); lineTo(12f, 4f); lineTo(19f, 10.5f)
                        lineTo(19f, 19f)
                        quadraticBezierTo(19f, 20.6f, 17.4f, 20.6f); lineTo(6.6f, 20.6f)
                        quadraticBezierTo(5f, 20.6f, 5f, 19f); close()
                    })
                    circle(12f, 14.5f, 1.7f)
                    line(12f, 16.2f, 12f, 17.8f)
                }
                LineIconKind.Bell -> {
                    draw(path {
                        moveTo(6f, 16.5f); lineTo(6f, 11.5f)
                        cubicTo(6f, 8.2f, 8.7f, 5.5f, 12f, 5.5f)
                        cubicTo(15.3f, 5.5f, 18f, 8.2f, 18f, 11.5f)
                        lineTo(18f, 16.5f); lineTo(19.4f, 19.5f); lineTo(4.6f, 19.5f); close()
                    })
                    arc(9.8f, 18.8f, 4.4f, 0f, 180f)
                }
                LineIconKind.Database -> {
                    drawOval(color, Offset(4.5f, 2.7f), Size(15f, 5.6f), style = stroke)
                    draw(path {
                        moveTo(4.5f, 5.5f); lineTo(4.5f, 18.5f)
                        cubicTo(4.5f, 20.05f, 7.86f, 21.3f, 12f, 21.3f)
                        cubicTo(16.14f, 21.3f, 19.5f, 20.05f, 19.5f, 18.5f)
                        lineTo(19.5f, 5.5f)
                    })
                    draw(path {
                        moveTo(4.5f, 12f)
                        cubicTo(4.5f, 13.55f, 7.86f, 14.8f, 12f, 14.8f)
                        cubicTo(16.14f, 14.8f, 19.5f, 13.55f, 19.5f, 12f)
                    })
                }
                LineIconKind.Transfer -> {
                    draw(path { moveTo(8f, 4f); lineTo(8f, 15f) })
                    draw(path { moveTo(4.8f, 11.8f); lineTo(8f, 15f); lineTo(11.2f, 11.8f) })
                    draw(path { moveTo(16f, 20f); lineTo(16f, 9f) })
                    draw(path { moveTo(12.8f, 12.2f); lineTo(16f, 9f); lineTo(19.2f, 12.2f) })
                }
                LineIconKind.Key -> {
                    circle(8f, 15.5f, 4.5f)
                    line(11.2f, 12.3f, 19.5f, 4f)
                    line(16.5f, 7f, 19.5f, 10f)
                    line(13.8f, 9.7f, 16.2f, 12.1f)
                }
                LineIconKind.Info -> {
                    circle(12f, 12f, 8.5f)
                    line(12f, 11f, 12f, 16.5f)
                    circle(12f, 7.8f, 1f, fill = true)
                }
                LineIconKind.Heart -> draw(path {
                    moveTo(12f, 20.3f)
                    cubicTo(6.4f, 16.6f, 3.5f, 13.4f, 3.5f, 9.9f)
                    cubicTo(3.5f, 7.35f, 5.55f, 5.3f, 8.1f, 5.3f)
                    cubicTo(9.7f, 5.3f, 11.2f, 6.1f, 12f, 7.4f)
                    cubicTo(12.8f, 6.1f, 14.3f, 5.3f, 15.9f, 5.3f)
                    cubicTo(18.45f, 5.3f, 20.5f, 7.35f, 20.5f, 9.9f)
                    cubicTo(20.5f, 13.4f, 17.6f, 16.6f, 12f, 20.3f)
                    close()
                }, fill = filled)
                LineIconKind.Font -> {
                    draw(path { moveTo(4.5f, 19.5f); lineTo(9.5f, 5f); lineTo(14.5f, 19.5f) })
                    line(6.2f, 14.5f, 12.8f, 14.5f)
                    draw(path { moveTo(15.5f, 19.5f); lineTo(18f, 12.5f); lineTo(20.5f, 19.5f) })
                    line(16.4f, 17f, 19.6f, 17f)
                }
                LineIconKind.Language -> {
                    circle(12f, 12f, 8.5f)
                    drawOval(color, Offset(8f, 3.5f), Size(8f, 17f), style = stroke)
                    line(3.5f, 12f, 20.5f, 12f)
                }
                LineIconKind.Link -> {
                    line(9.5f, 14.5f, 14.5f, 9.5f)
                    draw(path {
                        moveTo(11f, 6.5f); lineTo(13.5f, 4f)
                        cubicTo(15.4f, 2.1f, 18.4f, 2.1f, 20f, 4f)
                        cubicTo(21.6f, 5.9f, 21.4f, 8.9f, 19.5f, 10.5f)
                        lineTo(17f, 13f)
                    })
                    draw(path {
                        moveTo(13f, 17.5f); lineTo(10.5f, 20f)
                        cubicTo(8.6f, 21.9f, 5.6f, 21.9f, 4f, 20f)
                        cubicTo(2.4f, 18.1f, 2.6f, 15.1f, 4.5f, 13.5f)
                        lineTo(7f, 11f)
                    })
                }
                LineIconKind.Ball -> {
                    circle(12f, 12f, 7.5f)
                    circle(12f, 12f, 2.2f, fill = true)
                    arc(7f, 7f, 10f, -60f, 90f)
                }
                LineIconKind.Fingerprint -> {
                    arc(4.5f, 4.5f, 15f, 180f, 180f)
                    arc(7f, 7f, 10f, 180f, 180f)
                    arc(9.5f, 9.5f, 5f, 180f, 180f)
                    line(4.5f, 12f, 4.5f, 16f); line(19.5f, 12f, 19.5f, 15f)
                    line(7f, 12f, 7f, 18.5f); line(17f, 12f, 17f, 17.5f)
                    line(12f, 12f, 12f, 19.5f)
                }
                LineIconKind.Wifi -> {
                    arc(3f, 5f, 18f, 210f, 120f)
                    arc(6.5f, 8.5f, 11f, 210f, 120f)
                    circle(12f, 18.5f, 1.3f, fill = true)
                }
                LineIconKind.Download -> {
                    line(12f, 4f, 12f, 15f)
                    draw(path { moveTo(6.5f, 10.5f); lineTo(12f, 16f); lineTo(17.5f, 10.5f) })
                    line(5f, 20.5f, 19f, 20.5f)
                }
                LineIconKind.Upload -> {
                    line(12f, 15f, 12f, 4f)
                    draw(path { moveTo(6.5f, 8.5f); lineTo(12f, 3f); lineTo(17.5f, 8.5f) })
                    line(5f, 20.5f, 19f, 20.5f)
                }
                LineIconKind.Phone -> {
                    drawRoundRect(color, Offset(7f, 3f), Size(10f, 18f), CornerRadius(2.5f, 2.5f), style = stroke)
                    line(10.5f, 18f, 13.5f, 18f)
                }
                LineIconKind.Palette -> {
                    circle(12f, 12f, 8.5f)
                    circle(8.5f, 9.5f, 1.1f, fill = true)
                    circle(15.5f, 9f, 1.1f, fill = true)
                    circle(9f, 15f, 1.1f, fill = true)
                    circle(15.8f, 15.2f, 1.6f)
                }
                LineIconKind.Layers -> {
                    draw(path {
                        moveTo(12f, 3.5f); lineTo(20.5f, 8f); lineTo(12f, 12.5f)
                        lineTo(3.5f, 8f); close()
                    })
                    draw(path { moveTo(4.5f, 12.5f); lineTo(12f, 16.5f); lineTo(19.5f, 12.5f) })
                    draw(path { moveTo(4.5f, 16.5f); lineTo(12f, 20.5f); lineTo(19.5f, 16.5f) })
                }
                LineIconKind.Alert -> {
                    circle(12f, 12f, 8.5f)
                    line(12f, 7.5f, 12f, 13f)
                    circle(12f, 16.5f, 1f, fill = true)
                }
            }
        }
    }
}
