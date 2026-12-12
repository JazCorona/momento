package com.jazcorona.momento.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Instrumentación local para la prueba de 7 días.
 * Solo tipo de evento, hora y duraciones: nada de contenido de fotos ni ubicación.
 */
class EventLog(private val dao: EventDao, private val scope: CoroutineScope) {
    fun log(type: String, detail: String = "", durationMs: Long? = null) {
        scope.launch { dao.insert(Event(at = System.currentTimeMillis(), type = type, detail = detail, durationMs = durationMs)) }
    }

    suspend fun toCsv(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        return buildString {
            appendLine("at,type,detail,duration_ms")
            dao.all().forEach { e ->
                appendLine("${fmt.format(Date(e.at))},${e.type},${e.detail.replace(',', ';')},${e.durationMs ?: ""}")
            }
        }
    }
}
