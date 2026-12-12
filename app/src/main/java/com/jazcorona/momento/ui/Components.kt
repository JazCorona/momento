package com.jazcorona.momento.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Botón circular translúcido, como los controles de Cámara de iPhone y Halide. */
@Composable
fun CircleIconButton(
    icon: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    background: Color = MomentoColors.Scrim,
    tint: Color = MomentoColors.Porcelain,
) {
    Box(
        modifier.size(size).clip(CircleShape).background(background).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), contentDescription, tint = tint, modifier = Modifier.size(size * 0.48f))
    }
}

/** Cápsula translúcida con ícono opcional: "⏱ Vence en 24 h", "📷 Tomar foto". */
@Composable
fun GlassPill(
    text: String,
    modifier: Modifier = Modifier,
    icon: Int? = null,
    color: Color = MomentoColors.Porcelain,
    background: Color = MomentoColors.Scrim,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(background)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(painterResource(icon), null, tint = color, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(7.dp))
        }
        Text(text, color = color, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

class SheetOption(val label: String, val destructive: Boolean = false, val onClick: () -> Unit)

/** Hoja de acciones estilo iOS: tarjeta con opciones y "Cancelar" aparte. Sin Material. */
@Composable
fun BoxScope.ActionSheet(
    visible: Boolean,
    title: String,
    body: String? = null,
    options: List<SheetOption>,
    cancelLabel: String,
    onDismiss: () -> Unit,
) {
    BackHandler(enabled = visible, onBack = onDismiss)
    AnimatedVisibility(visible, enter = fadeIn(tween(180)), exit = fadeOut(tween(180))) {
        Box(
            Modifier.fillMaxSize().background(Color(0x99000000))
                .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
        )
    }
    AnimatedVisibility(
        visible,
        modifier = Modifier.align(Alignment.BottomCenter),
        enter = slideInVertically(tween(240)) { it } + fadeIn(),
        exit = slideOutVertically(tween(200)) { it } + fadeOut(),
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(10.dp)) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MomentoColors.Graphite)) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(title, color = MomentoColors.Porcelain, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                    if (body != null) {
                        Spacer(Modifier.height(4.dp))
                        Text(body, color = MomentoColors.Mist, fontSize = 13.sp, textAlign = TextAlign.Center)
                    }
                }
                options.forEach { o ->
                    HorizontalDivider(color = MomentoColors.Hairline, thickness = 0.5.dp)
                    Text(
                        o.label,
                        color = if (o.destructive) MomentoColors.Coral else MomentoColors.Porcelain,
                        fontSize = 17.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().clickable(onClick = o.onClick).padding(vertical = 16.dp),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                cancelLabel,
                color = MomentoColors.Porcelain,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MomentoColors.Graphite)
                    .clickable(onClick = onDismiss).padding(vertical = 16.dp),
            )
        }
    }
}

/** Aviso breve y discreto (confirmaciones, errores). */
@Composable
fun Toast(text: String?, modifier: Modifier = Modifier) {
    // Conserva el último texto para que no se vacíe durante la animación de salida.
    val last = remember { arrayOf<String?>(null) }
    if (text != null) last[0] = text
    AnimatedVisibility(
        text != null,
        modifier = modifier,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
    ) {
        Text(
            last[0] ?: "",
            color = MomentoColors.Porcelain,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xCC1C1C1F))
                .padding(horizontal = 14.dp, vertical = 9.dp),
        )
    }
}
