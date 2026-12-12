package com.jazcorona.momento.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.jazcorona.momento.MainActivity
import com.jazcorona.momento.R
import com.jazcorona.momento.data.Duration

/** Widget de captura rápida: 1 h · 24 h · 7 días. Sin estado, sin actualizaciones periódicas. */
class CaptureWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val views = RemoteViews(context.packageName, R.layout.widget_capture).apply {
            setOnClickPendingIntent(R.id.widget_root, launch(context, null, 0))
            setOnClickPendingIntent(R.id.widget_icon, launch(context, null, 0))
            setOnClickPendingIntent(R.id.widget_1h, launch(context, Duration.OneHour, 1))
            setOnClickPendingIntent(R.id.widget_24h, launch(context, Duration.OneDay, 2))
            setOnClickPendingIntent(R.id.widget_7d, launch(context, Duration.OneWeek, 3))
        }
        manager.updateAppWidget(ids, views)
    }

    private fun launch(context: Context, duration: Duration?, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(MainActivity.EXTRA_SOURCE, "widget")
        if (duration != null) intent.putExtra(MainActivity.EXTRA_DURATION, duration.name)
        return PendingIntent.getActivity(
            context, requestCode, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }
}
