package com.Oiokart.Dev.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.Oiokart.Dev.ui.components.OiokartMark
import com.Oiokart.Dev.ui.components.OiokartWordmark
import kotlinx.coroutines.delay

/** The mark builds itself layer by layer, then the wordmark rises in. Roughly 2 seconds, then hands over. */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val build = remember { Animatable(0f) }
    val words = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        build.animateTo(1f, tween(900, easing = LinearEasing))
        words.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
        delay(550)
        onFinished()
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            OiokartMark(Modifier.size(132.dp), progress = build.value)
            Spacer(Modifier.height(20.dp))
            OiokartWordmark(
                Modifier
                    .width(210.dp)
                    .graphicsLayer {
                        alpha = words.value
                        translationY = (1f - words.value) * 16.dp.toPx()
                    },
            )
        }
    }
}
