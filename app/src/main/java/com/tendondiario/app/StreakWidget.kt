package com.tendondiario.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class StreakWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (id in appWidgetIds) {
            update(context, appWidgetManager, id)
        }
    }

    companion object {
        fun update(context: Context, manager: AppWidgetManager, id: Int) {
            val streak = Store.currentStreak(context)
            val views = RemoteViews(context.packageName, R.layout.widget_streak)
            views.setTextViewText(R.id.w_days, streak.toString())
            views.setTextViewText(
                R.id.w_label,
                if (streak == 1) "día seguido" else "días seguidos"
            )
            views.setTextViewText(
                R.id.w_status,
                if (Store.doneToday(context)) "Hoy: listo ✓" else "Hoy: pendiente"
            )
            val open = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.w_root, open)
            manager.updateAppWidget(id, views)
        }

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, StreakWidget::class.java))
            for (id in ids) {
                update(context, manager, id)
            }
        }
    }
}
