package com.Oiokart.Dev.ui.theme

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * A rectangle with one square notch cut from every corner: the silhouette of the Oiokart logo's body.
 * It replaces rounded corners everywhere in the app so the brand shows up in the UI itself.
 */
data class PixelShape(val notch: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val w = size.width
        val h = size.height
        val n = with(density) { notch.toPx() }.coerceAtMost(minOf(w, h) / 3f)
        val path = Path().apply {
            moveTo(n, 0f)
            lineTo(w - n, 0f)
            lineTo(w - n, n)
            lineTo(w, n)
            lineTo(w, h - n)
            lineTo(w - n, h - n)
            lineTo(w - n, h)
            lineTo(n, h)
            lineTo(n, h - n)
            lineTo(0f, h - n)
            lineTo(0f, n)
            lineTo(n, n)
            close()
        }
        return Outline.Generic(path)
    }
}

val PixelS = PixelShape(3.dp)
val PixelM = PixelShape(6.dp)
val PixelL = PixelShape(10.dp)
