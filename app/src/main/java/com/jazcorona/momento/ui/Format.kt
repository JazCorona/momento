package com.jazcorona.momento.ui

import androidx.compose.ui.graphics.Color
import com.jazcorona.momento.R
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val es = Locale("es", "MX")

/** "hoy a las 18:30", "mañana a las 10:30", "el jue 18 a las 09:00" */
fun expiryPhrase(context: android.content.Context, expiresAt: Long, now: Long = System.currentTimeMillis()): String {
    val time = SimpleDateFormat("HH:mm", es).format(Date(expiresAt))
    return when (dayDiff(now, expiresAt)) {
        0 -> context.getString(R.string.momento_when_today, time)
        1 -> context.getString(R.string.momento_when_tomorrow, time)
        else -> context.getString(R.string.momento_when_date, SimpleDateFormat("EEE d", es).format(Date(expiresAt)), time)
    }
}

/** Compacto para las miniaturas: "45 min", "5 h", "3 d". */
fun remainingShort(expiresAt: Long, now: Long = System.currentTimeMillis()): String {
    val ms = (expiresAt - now).coerceAtLeast(0)
    val min = ms / 60_000
    return when {
        min < 60 -> "${min.coerceAtLeast(1)} min"
        min < 48 * 60 -> "${min / 60} h"
        else -> "${min / (24 * 60)} d"
    }
}

/** Color por urgencia: el tiempo restante se lee en texto, el color solo refuerza. */
fun urgencyColor(expiresAt: Long, now: Long = System.currentTimeMillis()): Color {
    val left = expiresAt - now
    return when {
        left < 60 * 60 * 1000 -> MomentoColors.Red
        left < 6 * 60 * 60 * 1000 -> MomentoColors.Amber
        else -> MomentoColors.Text
    }
}

private fun dayDiff(from: Long, to: Long): Int {
    fun startOfDay(t: Long) = Calendar.getInstance().apply {
        timeInMillis = t
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    return ((startOfDay(to) - startOfDay(from)) / (24L * 60 * 60 * 1000)).toInt()
}

/** Reloj que se actualiza cada 30 s: la expiración lógica se aplica en pantalla aunque el borrado físico no haya corrido. */
@androidx.compose.runtime.Composable
fun rememberNow(periodMs: Long = 30_000): Long {
    val state = androidx.compose.runtime.produceState(System.currentTimeMillis()) {
        while (true) {
            kotlinx.coroutines.delay(periodMs)
            value = System.currentTimeMillis()
        }
    }
    return state.value
}
