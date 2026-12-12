package com.jazcorona.momento.data

import android.content.Context

enum class Duration(val label: String, val millis: Long) {
    OneHour("1 h", 60L * 60 * 1000),
    OneDay("24 h", 24L * 60 * 60 * 1000),
    OneWeek("7 días", 7L * 24 * 60 * 60 * 1000),
}

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("momento", Context.MODE_PRIVATE)

    var defaultDuration: Duration
        get() = Duration.entries.firstOrNull { it.name == sp.getString("duration", null) } ?: Duration.OneDay
        set(value) = sp.edit().putString("duration", value.name).apply()
}
