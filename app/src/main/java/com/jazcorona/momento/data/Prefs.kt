package com.jazcorona.momento.data

import android.content.Context
import com.jazcorona.momento.R

enum class Duration(val shortLabel: Int, val extendLabel: Int, val millis: Long) {
    OneHour(R.string.momento_duration_short_1h, R.string.momento_extend_1h, 60L * 60 * 1000),
    OneDay(R.string.momento_duration_short_24h, R.string.momento_extend_24h, 24L * 60 * 60 * 1000),
    OneWeek(R.string.momento_duration_short_7d, R.string.momento_extend_7d, 7L * 24 * 60 * 60 * 1000),
}

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("momento", Context.MODE_PRIVATE)

    var defaultDuration: Duration
        get() = Duration.entries.firstOrNull { it.name == sp.getString("duration", null) } ?: Duration.OneDay
        set(value) = sp.edit().putString("duration", value.name).apply()
}
