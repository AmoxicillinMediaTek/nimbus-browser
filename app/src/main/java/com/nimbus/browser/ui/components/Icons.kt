package com.nimbus.browser.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Every glyph Nimbus needs, drawn on a 24x24 grid so nothing depends on Material icons. */
enum class IconKind {
    Home,
    Menu,
    Back,
    Forward,
    Reload,
    Stop,
    Close,
    Plus,
    Star,
    StarFilled,
    Search,
    Lock,
    Globe,
    History,
    Bookmark,
    Download,
    Settings,
    Share,
    Desktop,
    Find,
    Incognito,
    Check,
    Trash,
    Edit,
    Folder,
    ChevronRight,
    ArrowLeft,
    Sun,
    Moon,
    System,
    More,
    Warning,
    External,
}

@Composable
fun NimbusIcon(
    kind: IconKind,
    tint: Color,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 1.7.dp,
) {
    Canvas(modifier = modifier) {
        drawNimbusIcon(kind, tint, strokeWidth.toPx())
    }
}

fun DrawScope.drawNimbusIcon(kind: IconKind, color: Color, stroke: Float) {
    val u = size.minDimension / 24f
    fun p(x: Float, y: Float) = Offset(x * u, y * u)
    fun line(x1: Float, y1: Float, x2: Float, y2: Float, width: Float = stroke) {
        drawLine(color, p(x1, y1), p(x2, y2), strokeWidth = width, cap = StrokeCap.Round)
    }
    fun shape(filled: Boolean = false, build: Path.() -> Unit) {
        val path = Path().apply(build)
        drawPath(
            path = path,
            color = color,
            style = if (filled) Fill else Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
    fun circle(cx: Float, cy: Float, r: Float, filled: Boolean = false) {
        drawCircle(
            color = color,
            radius = r * u,
            center = p(cx, cy),
            style = if (filled) Fill else Stroke(width = stroke),
        )
    }
    fun dot(cx: Float, cy: Float, r: Float) {
        drawCircle(color = color, radius = r * u, center = p(cx, cy))
    }

    when (kind) {
        IconKind.Home -> {
            shape { moveTo(3.2f, 11.2f); lineTo(12f, 3.4f); lineTo(20.8f, 11.2f) }
            shape {
                moveTo(5.6f, 9.6f); lineTo(5.6f, 20.4f); lineTo(18.4f, 20.4f); lineTo(18.4f, 9.6f)
            }
            shape { moveTo(10f, 20.4f); lineTo(10f, 14.2f); lineTo(14f, 14.2f); lineTo(14f, 20.4f) }
        }

        IconKind.Menu -> {
            line(4f, 7f, 20f, 7f)
            line(4f, 12f, 20f, 12f)
            line(4f, 17f, 20f, 17f)
        }

        IconKind.Back -> {
            line(20f, 12f, 5f, 12f)
            shape { moveTo(11f, 6f); lineTo(5f, 12f); lineTo(11f, 18f) }
        }

        IconKind.Forward -> {
            line(4f, 12f, 19f, 12f)
            shape { moveTo(13f, 6f); lineTo(19f, 12f); lineTo(13f, 18f) }
        }

        IconKind.Reload -> {
            drawArc(
                color = color,
                startAngle = -40f,
                sweepAngle = 285f,
                useCenter = false,
                topLeft = p(3.6f, 3.6f),
                size = Size(16.8f * u, 16.8f * u),
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            shape(filled = true) {
                moveTo(15.4f, 2.4f); lineTo(21.4f, 4.6f); lineTo(17.4f, 9.2f); close()
            }
        }

        IconKind.Stop -> {
            shape(filled = true) {
                moveTo(6.5f, 6.5f); lineTo(17.5f, 6.5f); lineTo(17.5f, 17.5f); lineTo(6.5f, 17.5f); close()
            }
        }

        IconKind.Close -> {
            line(6f, 6f, 18f, 18f)
            line(18f, 6f, 6f, 18f)
        }

        IconKind.Plus -> {
            line(12f, 5f, 12f, 19f)
            line(5f, 12f, 19f, 12f)
        }

        IconKind.Star, IconKind.StarFilled -> {
            val filled = kind == IconKind.StarFilled
            val outer = 8.8f
            val inner = 3.9f
            shape(filled = filled) {
                for (i in 0 until 10) {
                    val radius = if (i % 2 == 0) outer else inner
                    val angle = (-90f + i * 36f) * (PI / 180.0)
                    val x = (12f + radius * cos(angle)).toFloat()
                    val y = (12.2f + radius * sin(angle)).toFloat()
                    if (i == 0) moveTo(x * u, y * u) else lineTo(x * u, y * u)
                }
                close()
            }
        }

        IconKind.Search -> {
            circle(10.6f, 10.6f, 6.2f)
            line(15.2f, 15.2f, 20f, 20f)
        }

        IconKind.Lock -> {
            drawArc(
                color = color,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = p(8f, 4.2f),
                size = Size(8f * u, 8f * u),
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            line(8.4f, 8.2f, 8.4f, 10.6f)
            line(15.6f, 8.2f, 15.6f, 10.6f)
            shape {
                moveTo(6f, 10.4f); lineTo(18f, 10.4f); lineTo(18f, 20.4f); lineTo(6f, 20.4f); close()
            }
            dot(12f, 15f, 1.3f)
        }

        IconKind.Globe -> {
            circle(12f, 12f, 8.6f)
            drawOval(
                color = color,
                topLeft = p(8.2f, 3.4f),
                size = Size(7.6f * u, 17.2f * u),
                style = Stroke(width = stroke),
            )
            line(3.4f, 12f, 20.6f, 12f)
        }

        IconKind.History -> {
            circle(12f, 12f, 8.6f)
            line(12f, 6.6f, 12f, 12f)
            line(12f, 12f, 15.8f, 14f)
        }

        IconKind.Bookmark -> {
            shape {
                moveTo(6.6f, 3.4f); lineTo(17.4f, 3.4f); lineTo(17.4f, 20.6f)
                lineTo(12f, 16.2f); lineTo(6.6f, 20.6f); close()
            }
        }

        IconKind.Download -> {
            line(12f, 3.4f, 12f, 15f)
            shape { moveTo(7.4f, 10.4f); lineTo(12f, 15f); lineTo(16.6f, 10.4f) }
            line(5f, 20.2f, 19f, 20.2f)
        }

        IconKind.Settings -> {
            line(3.6f, 7f, 20.4f, 7f)
            dot(15.4f, 7f, 2.1f)
            line(3.6f, 12f, 20.4f, 12f)
            dot(8.4f, 12f, 2.1f)
            line(3.6f, 17f, 20.4f, 17f)
            dot(14.2f, 17f, 2.1f)
        }

        IconKind.Share -> {
            line(9.3f, 10.8f, 14.7f, 7.2f)
            line(9.3f, 13.2f, 14.7f, 16.8f)
            circle(17f, 6f, 2.4f)
            circle(7f, 12f, 2.4f)
            circle(17f, 18f, 2.4f)
        }

        IconKind.Desktop, IconKind.System -> {
            shape {
                moveTo(3.4f, 4.8f); lineTo(20.6f, 4.8f); lineTo(20.6f, 16f)
                lineTo(3.4f, 16f); close()
            }
            line(9f, 20.2f, 15f, 20.2f)
            line(12f, 16f, 12f, 20.2f)
        }

        IconKind.Find -> {
            circle(10.6f, 10.6f, 6.2f)
            line(15.2f, 15.2f, 20f, 20f)
            line(7.8f, 8.6f, 13.4f, 8.6f)
            line(7.8f, 12.6f, 11.6f, 12.6f)
        }

        IconKind.Incognito -> {
            circle(7.4f, 13.4f, 3.6f)
            circle(16.6f, 13.4f, 3.6f)
            line(11f, 13.4f, 13f, 13.4f)
            line(4f, 13f, 2.4f, 10f)
            line(20f, 13f, 21.6f, 10f)
        }

        IconKind.Check -> {
            shape { moveTo(4.8f, 12.6f); lineTo(9.8f, 17.6f); lineTo(19.2f, 6.4f) }
        }

        IconKind.Trash -> {
            line(4f, 7f, 20f, 7f)
            shape {
                moveTo(6.6f, 7f); lineTo(7.6f, 20.4f); lineTo(16.4f, 20.4f); lineTo(17.4f, 7f)
            }
            shape { moveTo(9.4f, 4.4f); lineTo(14.6f, 4.4f) }
            line(10.3f, 11f, 10.3f, 16.8f)
            line(13.7f, 11f, 13.7f, 16.8f)
        }

        IconKind.Edit -> {
            shape {
                moveTo(4f, 20.4f); lineTo(5.3f, 15.4f); lineTo(15.7f, 5f); lineTo(19f, 8.3f)
                lineTo(8.6f, 18.7f); close()
            }
            line(13.2f, 7.5f, 16.5f, 10.8f)
        }

        IconKind.Folder -> {
            shape {
                moveTo(3.4f, 6.4f); lineTo(9.4f, 6.4f); lineTo(11.4f, 9f); lineTo(20.6f, 9f)
                lineTo(20.6f, 19.2f); lineTo(3.4f, 19.2f); close()
            }
        }

        IconKind.ChevronRight -> {
            shape { moveTo(9f, 5f); lineTo(16f, 12f); lineTo(9f, 19f) }
        }

        IconKind.ArrowLeft -> {
            line(20f, 12f, 4.4f, 12f)
            shape { moveTo(10.4f, 6f); lineTo(4.4f, 12f); lineTo(10.4f, 18f) }
        }

        IconKind.Sun -> {
            circle(12f, 12f, 4.2f)
            for (i in 0 until 8) {
                val angle = i * (PI / 4.0)
                val x1 = (12f + 6.4f * cos(angle)).toFloat()
                val y1 = (12f + 6.4f * sin(angle)).toFloat()
                val x2 = (12f + 9.2f * cos(angle)).toFloat()
                val y2 = (12f + 9.2f * sin(angle)).toFloat()
                line(x1, y1, x2, y2)
            }
        }

        IconKind.Moon -> {
            shape(filled = true) {
                moveTo(13.4f * u, 2.6f * u)
                cubicTo(7.4f * u, 4.2f * u, 3.4f * u, 9.2f * u, 3.4f * u, 14.2f * u)
                cubicTo(3.4f * u, 18.4f * u, 6.9f * u, 21.6f * u, 11.2f * u, 21.6f * u)
                cubicTo(15.2f * u, 21.6f * u, 18.9f * u, 19.2f * u, 20.6f * u, 15.4f * u)
                cubicTo(18.9f * u, 16.4f * u, 17f * u, 17f * u, 15.1f * u, 17f * u)
                cubicTo(9.6f * u, 17f * u, 5.2f * u, 12.6f * u, 5.2f * u, 7.1f * u)
                cubicTo(5.2f * u, 4.8f * u, 6f * u, 2.7f * u, 7.4f * u, 1f * u)
                close()
            }
        }

        IconKind.More -> {
            dot(12f, 5f, 1.7f)
            dot(12f, 12f, 1.7f)
            dot(12f, 19f, 1.7f)
        }

        IconKind.Warning -> {
            shape {
                moveTo(12f, 3.4f); lineTo(21.2f, 20.2f); lineTo(2.8f, 20.2f); close()
            }
            line(12f, 9f, 12f, 14.4f)
            dot(12f, 17.2f, 1.1f)
        }

        IconKind.External -> {
            shape { moveTo(14f, 3.6f); lineTo(20.4f, 3.6f); lineTo(20.4f, 10f) }
            line(20.4f, 3.6f, 11f, 13f)
            shape { moveTo(18f, 14f); lineTo(18f, 20.4f); lineTo(4f, 20.4f); lineTo(4f, 6.4f); lineTo(10f, 6.4f) }
        }
    }
}
