package com.Oiokart.Dev.ui.studio

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/**
 * The page. Touch positions are converted to page units, so a drawing keeps its shape when the phone rotates,
 * the window resizes or the page format changes. Paper, photos and guides are underneath; ink and text
 * share an offscreen layer so the eraser removes ink only.
 */
@Composable
fun SketchSurface(state: StudioState, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val margin = with(density) { 18.dp.toPx() }
    val shadowOffset = with(density) { 6.dp.toPx() }
    val frameWidth = with(density) { 2.dp.toPx() }
    val dashWidth = with(density) { 2.dp.toPx() }
    val moving = state.tool == Tool.Photo
    val editingText = state.tool == Tool.Text
    val frameColor = cs.onSurface
    val shadowColor = cs.outline
    val selectionColor = cs.primary

    Box(
        modifier
            .background(cs.surfaceVariant)
            .clipToBounds()
            .pointerInput(moving, editingText) {
                if (editingText) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        val fit = fitPage(
                            Size(size.width.toFloat(), size.height.toFloat()),
                            state.format.w, state.format.h, margin,
                        )
                        val selected = state.selectTextAt((down.position - fit.origin) / fit.scale)
                        if (selected != null) {
                            var last = down.position
                            drag(down.id) { change ->
                                change.consume()
                                selected.center += (change.position - last) / fit.scale
                                last = change.position
                            }
                        }
                    }
                } else if (!moving) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        // measured after the touch, so a rotation or page-size change since the last stroke is honoured
                        val fit = fitPage(
                            Size(size.width.toFloat(), size.height.toFloat()),
                            state.format.w, state.format.h, margin,
                        )
                        val freehand = state.tool.freehand
                        val start = (down.position - fit.origin) / fit.scale
                        val pts = ArrayList<Offset>()
                        pts.add(start)
                        state.draft = state.makeInk(pts.toList())
                        drag(down.id) { change ->
                            change.consume()
                            val p = (change.position - fit.origin) / fit.scale
                            if (freehand) {
                                pts.add(p)
                            } else {
                                pts.clear()
                                pts.add(start)
                                pts.add(p)
                            }
                            state.draft = state.makeInk(pts.toList())
                        }
                        state.commitDraft()
                    }
                }
            }
            .pointerInput(moving, editingText) {
                if (moving) {
                    detectTapGestures { pos ->
                        val fit = fitPage(
                            Size(size.width.toFloat(), size.height.toFloat()),
                            state.format.w, state.format.h, margin,
                        )
                        state.selectPhotoAt((pos - fit.origin) / fit.scale)
                    }
                }
            }
            .pointerInput(moving, editingText) {
                if (moving) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val photo = state.selectedPhoto ?: return@detectTransformGestures
                        val fit = fitPage(
                            Size(size.width.toFloat(), size.height.toFloat()),
                            state.format.w, state.format.h, margin,
                        )
                        photo.center = photo.center + pan / fit.scale
                        photo.scale = (photo.scale * zoom).coerceIn(0.03f, 30f)
                    }
                }
            },
    ) {
        // layer 1: paper, photos, guides, frame
        Canvas(Modifier.fillMaxSize()) {
            val fmt = state.format
            val fit = fitPage(size, fmt.w, fmt.h, margin)
            val pageSize = Size(fmt.w * fit.scale, fmt.h * fit.scale)
            drawRect(shadowColor, fit.origin + Offset(shadowOffset, shadowOffset), pageSize)
            drawRect(state.paper.color, fit.origin, pageSize)
            withTransform({
                translate(fit.origin.x, fit.origin.y)
                scale(fit.scale, fit.scale, Offset.Zero)
            }) {
                clipRect(0f, 0f, fmt.w, fmt.h) {
                    for (l in state.layers) if (l is PhotoLayer) drawPhotoLayer(l)
                    drawGuides(state.guide, fmt, state.guideColor)
                }
            }
            drawRect(frameColor, fit.origin, pageSize, style = Stroke(frameWidth))

            val sel = state.selectedPhoto
            if (moving && sel != null) {
                val topLeft = fit.origin + Offset(
                    (sel.center.x - sel.width / 2f) * fit.scale,
                    (sel.center.y - sel.height / 2f) * fit.scale,
                )
                drawRect(
                    color = selectionColor,
                    topLeft = topLeft,
                    size = Size(sel.width * fit.scale, sel.height * fit.scale),
                    style = Stroke(width = dashWidth, pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 10f))),
                )
            }
        }

        // layer 2: erasable ink
        Canvas(
            Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
        ) {
            val fmt = state.format
            val fit = fitPage(size, fmt.w, fmt.h, margin)
            withTransform({
                translate(fit.origin.x, fit.origin.y)
                scale(fit.scale, fit.scale, Offset.Zero)
            }) {
                clipRect(0f, 0f, fmt.w, fmt.h) {
                    for (l in state.layers) {
                        when (l) {
                            is Ink -> drawInk(l)
                            is TextLayer -> Unit
                            is PhotoLayer -> Unit
                        }
                    }
                    state.draft?.let { drawInk(it) }
                }
            }
        }

        // Text stays editable and is not affected by the ink eraser.
        Canvas(Modifier.fillMaxSize()) {
            val fmt = state.format
            val fit = fitPage(size, fmt.w, fmt.h, margin)
            withTransform({
                translate(fit.origin.x, fit.origin.y)
                scale(fit.scale, fit.scale, Offset.Zero)
            }) {
                clipRect(0f, 0f, fmt.w, fmt.h) {
                    for (layer in state.layers) {
                        if (layer !is TextLayer) continue
                        drawTextLayer(layer)
                        if (editingText && layer === state.selectedText) {
                            val bounds = layer.bounds()
                            drawRect(
                                color = selectionColor,
                                topLeft = Offset(bounds.left, bounds.top),
                                size = Size(bounds.width, bounds.height),
                                style = Stroke(
                                    width = dashWidth / fit.scale,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 10f)),
                                ),
                            )
                        }
                    }
                }
            }
        }

        // empty state: an invitation, not a blank slab
        AnimatedVisibility(
            visible = state.isEmpty && state.draft == null,
            modifier = Modifier.align(Alignment.Center),
            enter = fadeIn(tween(300)),
            exit = fadeOut(tween(200)),
        ) {
            val onPaper = if (state.paper.color.luminance() > 0.5f) Color(0x66000000) else Color(0x80FFFFFF)
            Text(
                text = "Draw anywhere on the page,\nor add text or a photo to start.",
                color = onPaper,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}
