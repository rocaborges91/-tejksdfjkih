package com.tendondiario.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Reprograma el recordatorio al reiniciar el teléfono o actualizar la app. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Reminder.schedule(context)
        StreakWidget.updateAll(context)
    }
}
