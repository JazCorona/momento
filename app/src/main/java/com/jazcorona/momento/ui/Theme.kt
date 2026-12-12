package com.jazcorona.momento.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Del design system original: azul #4A6CF7. Cámara y visor van en superficies oscuras para no competir con la foto. */
object MomentoColors {
    val Blue = Color(0xFF4A6CF7)
    val Ink = Color(0xFF0B0B0D)
    val Surface = Color(0xFF16171A)
    val SurfaceHigh = Color(0xFF222429)
    val Text = Color(0xFFF5F6FA)
    val TextMuted = Color(0xFF9A9CA5)
    val Amber = Color(0xFFF5A524)
    val Red = Color(0xFFF0524B)
}

@Composable
fun MomentoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = MomentoColors.Blue,
            onPrimary = Color.White,
            background = MomentoColors.Ink,
            onBackground = MomentoColors.Text,
            surface = MomentoColors.Surface,
            onSurface = MomentoColors.Text,
            surfaceVariant = MomentoColors.SurfaceHigh,
            onSurfaceVariant = MomentoColors.TextMuted,
            error = MomentoColors.Red,
        ),
        content = content,
    )
}
