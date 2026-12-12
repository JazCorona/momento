package com.jazcorona.momento.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Dirección visual v0.2.0 (aprobada por Jaz, propuesta de ChatGPT): negro neutro, blanco
 * y un acento arena que solo aparece cuando el tiempo importa. Tipografía del sistema.
 */
object MomentoColors {
    val Carbon = Color(0xFF101012)     // fondo principal
    val Graphite = Color(0xFF29292D)   // controles secundarios
    val Mist = Color(0xFFB6B6BD)       // información secundaria
    val Porcelain = Color(0xFFF5F5F6)  // texto y disparador
    val Sand = Color(0xFFF2C98B)       // tiempo y selección
    val Coral = Color(0xFFFF9999)      // errores y acciones destructivas

    /** Controles sobre el visor o la foto: translúcidos para no tapar el contenido. */
    val Scrim = Color(0x66000000)
    val Hairline = Color(0x1FFFFFFF)
}

@Composable
fun MomentoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = MomentoColors.Porcelain,
            onPrimary = MomentoColors.Carbon,
            background = MomentoColors.Carbon,
            onBackground = MomentoColors.Porcelain,
            surface = MomentoColors.Graphite,
            onSurface = MomentoColors.Porcelain,
            onSurfaceVariant = MomentoColors.Mist,
            error = MomentoColors.Coral,
        ),
        content = content,
    )
}
