package com.jazcorona.momento.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import com.jazcorona.momento.R
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val es = Locale("es", "MX")
private const val MIN = 60_000L
private const val HOUR = 60 * MIN
private const val DAY = 24 * HOUR

fun clock(t: Long): String = SimpleDateFormat("HH:mm", es).format(Date(t))

/** "hoy a las 18:30", "mañana a las 10:30", "el jue 18 a las 09:00" */
fun expiryPhrase(context: Context, expiresAt: Long, now: Long = System.currentTimeMillis()): String {
    val time = clock(expiresAt)
    return when (dayDiff(now, expiresAt)) {
        0 -> context.getString(R.string.momento_when_today, time)
        1 -> context.getString(R.string.momento_when_tomorrow, time)
        else -> context.getString(R.string.momento_when_date, SimpleDateFormat("EEE d", es).format(Date(expiresAt)), time)
    }
}

/** Encabezado del detalle: "Hoy", "Ayer" o "jue 18". */
fun dayLabel(context: Context, t: Long, now: Long = System.currentTimeMillis()): String = when (dayDiff(t, now)) {
    0 -> context.getString(R.string.momento_gallery_today)
    1 -> context.getString(R.string.momento_gallery_yesterday)
    else -> SimpleDateFormat("EEE d MMM", es).format(Date(t))
}

/** Compacto para miniaturas y para "Vence en …": "< 1 min", "42 min", "8 h", "1 día". */
fun remainingShort(context: Context, expiresAt: Long, now: Long = System.currentTimeMillis()): String {
    val ms = (expiresAt - now).coerceAtLeast(0)
    val res = context.resources
    return when {
        ms < MIN -> context.getString(R.string.momento_remaining_badge_less_minute)
        ms < HOUR -> context.getString(R.string.momento_remaining_badge_minutes, (ms / MIN).toInt())
        ms < 22 * HOUR -> context.getString(R.string.momento_remaining_badge_hours, (ms / HOUR).toInt())
        else -> {
            val d = (ms.toDouble() / DAY).roundToInt().coerceAtLeast(1)
            res.getQuantityString(R.plurals.momento_remaining_days, d, d)
        }
    }
}

/** Frase completa del detalle: "Quedan 42 minutos", "Queda 1 día". */
fun remainingLong(context: Context, expiresAt: Long, now: Long = System.currentTimeMillis()): String {
    val ms = (expiresAt - now).coerceAtLeast(0)
    val res = context.resources
    return when {
        ms < MIN -> context.getString(R.string.momento_remaining_less_minute)
        ms < HOUR -> (ms / MIN).toInt().let { res.getQuantityString(R.plurals.momento_remaining_minutes, it, it) }
        ms < 22 * HOUR -> (ms / HOUR).toInt().let { res.getQuantityString(R.plurals.momento_remaining_hours, it, it) }
        else -> (ms.toDouble() / DAY).roundToInt().coerceAtLeast(1)
            .let { res.getQuantityString(R.plurals.momento_remaining_days_long, it, it) }
    }
}

/** El arena aparece solo cuando el tiempo importa: menos de una hora. */
fun timeColor(expiresAt: Long, now: Long = System.currentTimeMillis()): Color =
    if (expiresAt - now < HOUR) MomentoColors.Sand else MomentoColors.Porcelain

private fun dayDiff(from: Long, to: Long): Int {
    fun startOfDay(t: Long) = Calendar.getInstance().apply {
        timeInMillis = t
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    return ((startOfDay(to) - startOfDay(from)) / DAY).toInt()
}

/** Reloj que se actualiza cada 30 s: la expiración lógica se aplica en pantalla aunque el borrado físico no haya corrido. */
@Composable
fun rememberNow(periodMs: Long = 30_000): Long {
    val state = produceState(System.currentTimeMillis()) {
        while (true) {
            delay(periodMs)
            value = System.currentTimeMillis()
        }
    }
    return state.value
}
