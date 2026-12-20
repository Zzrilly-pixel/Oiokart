package com.Oiokart.Dev.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.Oiokart.Dev.R
import com.Oiokart.Dev.ui.theme.LocalMarkColors
import com.Oiokart.Dev.ui.theme.MarkColors

/** Width / height of the two wordmark bitmaps in res/drawable-nodpi. */
const val WORDMARK_RATIO = 753f / 250f
const val TITLE_RATIO = 753f / 167f

/**
 * The Oiokart mark, drawn from its 624-unit design grid.
 * [progress] 0..1 builds it layer by layer (ring, body, inner square, core) for the splash and welcome screens.
 * Give it a square size.
 */
@Composable
fun OiokartMark(
    modifier: Modifier = Modifier,
    progress: Float = 1f,
    colors: MarkColors = LocalMarkColors.current,
) {
    Canvas(modifier) {
        val u = size.minDimension / 624f

        fun layer(i: Int): Float {
            val t = (progress * 1.7f - i * 0.2f).coerceIn(0f, 1f)
            val inv = 1f - t
            return 1f - inv * inv * inv
        }

        fun pop(t: Float): Float {
            val k = t - 1f
            return 1f + 2.70158f * k * k * k + 1.70158f * k * k
        }

        fun rr(x: Float, y: Float, w: Float, h: Float, r: Float, c: Color) {
            drawRoundRect(c, Offset(x * u, y * u), Size(w * u, h * u), CornerRadius(r * u))
        }

        val ring = layer(0)
        if (ring > 0.001f) {
            scale(ring) {
                rr(62f, 0f, 500f, 624f, 62f, colors.ring)
                rr(0f, 63f, 624f, 500f, 62f, colors.ring)
            }
        }
        val body = layer(1)
        if (body > 0.001f) {
            scale(body) {
                rr(125f, 63f, 374f, 499f, 3f, colors.body)
                rr(62f, 126f, 500f, 374f, 3f, colors.body)
            }
        }
        val inner = layer(2)
        if (inner > 0.001f) {
            scale(inner) { rr(188f, 189f, 248f, 248f, 6f, colors.ring) }
        }
        val core = pop(layer(3))
        if (core > 0.001f) {
            scale(core) { rr(250f, 251f, 124f, 124f, 3f, colors.core) }
        }
    }
}

/** "Oiokart" plus the tagline, tinted to the current text colour. */
@Composable
fun OiokartWordmark(modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurface) {
    Image(
        painter = painterResource(R.drawable.oiokart_wordmark),
        contentDescription = stringResource(R.string.wordmark_description),
        modifier = modifier.aspectRatio(WORDMARK_RATIO),
        contentScale = ContentScale.Fit,
        colorFilter = ColorFilter.tint(color),
    )
}

/** Just "Oiokart", for compact headers. Set a height and it keeps its proportions. */
@Composable
fun OiokartTitle(modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurface) {
    Image(
        painter = painterResource(R.drawable.oiokart_title),
        contentDescription = stringResource(R.string.app_name),
        modifier = modifier.aspectRatio(TITLE_RATIO),
        contentScale = ContentScale.Fit,
        colorFilter = ColorFilter.tint(color),
    )
}
