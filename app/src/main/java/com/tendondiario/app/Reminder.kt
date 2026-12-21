package com.tendondiario.app

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.time.LocalDateTime
import java.time.ZoneId

object Reminder {
    private const val CHANNEL = "daily_reminder"

    fun createChannel(c: Context) {
        val nm = c.getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL,
            "Recordatorio diario",
            NotificationManager.IMPORTANCE_HIGH
        )
        nm.createNotificationChannel(channel)
    }

    private fun alarmIntent(c: Context): PendingIntent =
        PendingIntent.getBroadcast(
            c,
            1,
            Intent(c, ReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    /** Programa la próxima alarma (hoy o mañana a la hora elegida). */
    fun schedule(c: Context) {
        val am = c.getSystemService(AlarmManager::class.java)
        val pi = alarmIntent(c)
        am.cancel(pi)
        if (!Store.enabled(c)) return

        val now = LocalDateTime.now()
        var next = now.toLocalDate().atTime(Store.hour(c), Store.minute(c))
        if (!next.isAfter(now)) next = next.plusDays(1)
        val millis = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
    }

    fun notifyNow(c: Context) {
        createChannel(c)
        val open = PendingIntent.getActivity(
            c,
            0,
            Intent(c, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val streak = Store.currentStreak(c)
        val text = when {
            streak == 0 -> "Es hora de tu sesión de hoy. ¡Empieza tu racha!"
            streak == 1 -> "Llevas 1 día seguido. ¡Sigue así!"
            else -> "Llevas $streak días seguidos. ¡No rompas la racha!"
        }
        val n = Notification.Builder(c, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat)
            .setContentTitle("Hora de cuidar tus tendones")
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        c.getSystemService(NotificationManager::class.java).notify(1, n)
    }
}
