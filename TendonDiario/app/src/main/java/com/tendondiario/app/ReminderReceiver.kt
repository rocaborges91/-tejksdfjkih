package com.tendondiario.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!Store.doneToday(context)) {
            Reminder.notifyNow(context)
        }
        Reminder.schedule(context)
        StreakWidget.updateAll(context)
    }
}
