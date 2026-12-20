package com.Oiokart.Dev.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** The three colours of the Oiokart logo. Everything in the app chrome is built from these. */
object Brand {
    val Black = Color(0xFF000000)
    val White = Color(0xFFFFFFFF)
    val Gray = Color(0xFFB3B3B3)
}

/** Colours of the four layers of the logo mark, so it can flip for dark mode. */
@Immutable
data class MarkColors(val ring: Color, val body: Color, val core: Color)

val LocalMarkColors = staticCompositionLocalOf { MarkColors(Brand.Gray, Brand.Black, Brand.White) }

private val LightColors = lightColorScheme(
    primary = Brand.Black,
    onPrimary = Brand.White,
    secondary = Brand.Gray,
    onSecondary = Brand.Black,
    background = Brand.White,
    onBackground = Brand.Black,
    surface = Brand.White,
    onSurface = Brand.Black,
    surfaceVariant = Color(0xFFEFEFEF),
    onSurfaceVariant = Color(0xFF474747),
    outline = Brand.Gray,
    outlineVariant = Color(0xFFDCDCDC),
    error = Color(0xFFC62828),
    onError = Brand.White,
)

private val DarkColors = darkColorScheme(
    primary = Brand.White,
    onPrimary = Brand.Black,
    secondary = Color(0xFF5C5C5C),
    onSecondary = Brand.White,
    background = Brand.Black,
    onBackground = Brand.White,
    surface = Color(0xFF151515),
    onSurface = Brand.White,
    surfaceVariant = Color(0xFF242424),
    onSurfaceVariant = Color(0xFFBDBDBD),
    outline = Color(0xFF707070),
    outlineVariant = Color(0xFF353535),
    error = Color(0xFFFF8A80),
    onError = Brand.Black,
)

private val OiokartTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Black, fontSize = 28.sp, lineHeight = 32.sp, letterSpacing = (-0.4).sp,
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.2.sp),
)

@Composable
fun OiokartTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val marks = if (darkTheme) {
        MarkColors(ring = Color(0xFF707070), body = Brand.White, core = Brand.Black)
    } else {
        MarkColors(ring = Brand.Gray, body = Brand.Black, core = Brand.White)
    }
    CompositionLocalProvider(LocalMarkColors provides marks) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = OiokartTypography,
            content = content,
        )
    }
}
