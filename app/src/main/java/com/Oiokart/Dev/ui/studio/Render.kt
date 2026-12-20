package com.Oiokart.Dev.ui.studio

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import kotlin.math.abs
import kotlin.math.min

/** Smooths a list of touch points into a path through their midpoints. */
fun smoothPath(pts: List<Offset>): Path {
    val path = Path()
    if (pts.isEmpty()) return path
    path.moveTo(pts[0].x, pts[0].y)
    if (pts.size == 1) {
        // a tap becomes a dot (round caps draw a zero-length segment as a circle)
        path.lineTo(pts[0].x + 0.01f, pts[0].y)
        return path
    }
    for (i in 1 until pts.size - 1) {
        val mx = (pts[i].x + pts[i + 1].x) / 2f
        val my = (pts[i].y + pts[i + 1].y) / 2f
        path.quadraticBezierTo(pts[i].x, pts[i].y, mx, my)
    }
    path.lineTo(pts.last().x, pts.last().y)
    return path
}

/** Where the page sits inside the drawing area: a uniform scale plus the top-left corner. */
class PageFit(val scale: Float, val origin: Offset)

fun fitPage(avail: Size, pageW: Float, pageH: Float, margin: Float): PageFit {
    val aw = (avail.width - 2f * margin).coerceAtLeast(1f)
    val ah = (avail.height - 2f * margin).coerceAtLeast(1f)
    val s = min(aw / pageW, ah / pageH)
    return PageFit(s, Offset((avail.width - pageW * s) / 2f, (avail.height - pageH * s) / 2f))
}

/** Draws one stroke or shape in page units. */
fun DrawScope.drawInk(ink: Ink) {
    val stroke = Stroke(width = ink.width, cap = StrokeCap.Round, join = StrokeJoin.Round)
    when (ink.tool) {
        Tool.Pen -> drawPath(ink.path, ink.color, style = stroke)
        Tool.Marker -> drawPath(ink.path, ink.color.copy(alpha = 0.45f), style = stroke)
        Tool.Eraser -> drawPath(ink.path, Color.Black, style = stroke, blendMode = BlendMode.Clear)
        Tool.Line -> if (ink.points.size >= 2) {
            drawLine(ink.color, ink.points.first(), ink.points.last(), strokeWidth = ink.width, cap = StrokeCap.Round)
        }
        Tool.Rectangle -> if (ink.points.size >= 2) {
            val a = ink.points.first()
            val b = ink.points.last()
            drawRect(
                color = ink.color,
                topLeft = Offset(min(a.x, b.x), min(a.y, b.y)),
                size = Size(abs(a.x - b.x), abs(a.y - b.y)),
                style = Stroke(width = ink.width, join = StrokeJoin.Round),
            )
        }
        Tool.Oval -> if (ink.points.size >= 2) {
            val a = ink.points.first()
            val b = ink.points.last()
            drawOval(
                color = ink.color,
                topLeft = Offset(min(a.x, b.x), min(a.y, b.y)),
                size = Size(abs(a.x - b.x), abs(a.y - b.y)),
                style = Stroke(width = ink.width),
            )
        }
        Tool.Photo, Tool.Text -> Unit
    }
}

/** Draws a photo centred on its position, in page units. */
fun DrawScope.drawPhotoLayer(p: PhotoLayer) {
    withTransform({
        translate(p.center.x, p.center.y)
        scale(p.scale, p.scale, Offset.Zero)
        translate(-p.image.width / 2f, -p.image.height / 2f)
    }) {
        drawImage(p.image)
    }
}

/** Draws editable text using the same Android typeface on-screen and in exported images. */
fun DrawScope.drawTextLayer(layer: TextLayer) {
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = layer.color.toArgb()
        textSize = layer.size
        textAlign = android.graphics.Paint.Align.CENTER
        typeface = layer.font?.typeface ?: android.graphics.Typeface.DEFAULT
    }
    val lines = layer.text.split('\n')
    val metrics = paint.fontMetrics
    val lineHeight = (metrics.descent - metrics.ascent) * 1.15f
    val firstBaseline = layer.center.y - (lines.size - 1) * lineHeight / 2f - (metrics.ascent + metrics.descent) / 2f
    val canvas = drawContext.canvas.nativeCanvas
    lines.forEachIndexed { index, line ->
        canvas.drawText(line, layer.center.x, firstBaseline + index * lineHeight, paint)
    }
}

/** Helper lines for sketching. They are shown on screen but never exported. Page units. */
fun DrawScope.drawGuides(guide: Guide, fmt: PageFormat, color: Color) {
    val step = 50f
    when (guide) {
        Guide.None -> Unit
        Guide.Grid -> {
            var x = step
            while (x < fmt.w) {
                drawLine(color, Offset(x, 0f), Offset(x, fmt.h), strokeWidth = 3f)
                x += step
            }
            var y = step
            while (y < fmt.h) {
                drawLine(color, Offset(0f, y), Offset(fmt.w, y), strokeWidth = 3f)
                y += step
            }
        }
        Guide.Dots -> {
            var y = step
            while (y < fmt.h) {
                var x = step
                while (x < fmt.w) {
                    drawCircle(color, radius = 4.5f, center = Offset(x, y))
                    x += step
                }
                y += step
            }
        }
        Guide.Lines -> {
            var y = step
            while (y < fmt.h) {
                drawLine(color, Offset(0f, y), Offset(fmt.w, y), strokeWidth = 3f)
                y += step
            }
        }
    }
}
