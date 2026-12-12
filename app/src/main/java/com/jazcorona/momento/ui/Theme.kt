package com.jazcorona.momento.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Paleta v0.1.2 (verde pino + lima), definida por ChatGPT con Jaz. Reemplaza al azul original.
 * Cámara y visor usan los tokens oscuros para no competir con la foto.
 * TextMuted es provisional: el valor "muted" no llegó completo en la entrega.
 */
object MomentoColors {
    val Pine = Color(0xFF06483B)
    val Lime = Color(0xFFD4F879)
    val Ink = Color(0xFF0C1512)        // canvas oscuro
    val Surface = Color(0xFF16231E)    // surface oscuro
    val SurfaceHigh = Color(0xFF23342D) // raised oscuro
    val Text = Color(0xFFF7F7EF)       // ink oscuro
    val TextMuted = Color(0xFF9FB0A8)
    val Amber = Color(0xFFF5A524)
    val Red = Color(0xFFF0524B)
}

@Composable
fun MomentoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = MomentoColors.Lime,
            onPrimary = MomentoColors.Pine,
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
