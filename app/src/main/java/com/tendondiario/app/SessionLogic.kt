package com.tendondiario.app

import android.app.Activity
import android.app.AlertDialog
import android.widget.Toast

data class SessionItem(val zone: Int, val exIndex: Int, val ex: Exercise)

object SessionLogic {

    fun buildItems(zones: IntArray): List<SessionItem> {
        val list = ArrayList<SessionItem>()
        for (z in zones) {
            if (z !in Routines.all.indices) continue
            for ((i, ex) in Routines.all[z].exercises.withIndex()) {
                list.add(SessionItem(z, i, ex))
            }
        }
        return list
    }

    fun minutesLabel(seconds: Int): String {
        val m = maxOf(1, (seconds + 59) / 60)
        return "~$m min"
    }

    /** Guarda la sesión por zona. Devuelve cuántas zonas tenían al menos un ejercicio marcado. */
    fun save(activity: Activity, items: List<SessionItem>, ticked: BooleanArray, secs: Int): Int {
        val before = Achievements.unlocked(Store.bestStreak(activity), Store.totalSessions(activity))
            .map { it.title }.toSet()

        val zones = items.map { it.zone }.distinct()
        var registered = 0
        for (z in zones) {
            var done = 0
            var total = 0
            for ((i, item) in items.withIndex()) {
                if (item.zone == z) {
                    total++
                    if (ticked[i]) done++
                }
            }
            if (done > 0) {
                Store.complete(activity, z, done, total, secs / zones.size)
                registered++
            }
        }

        if (registered == 0) {
            Toast.makeText(
                activity,
                "No marcaste ningún ejercicio, así que no se registró la sesión.",
                Toast.LENGTH_LONG
            ).show()
            return 0
        }

        Toast.makeText(activity, "¡Sesión registrada! 💪", Toast.LENGTH_SHORT).show()
        val after = Achievements.unlocked(Store.bestStreak(activity), Store.totalSessions(activity))
        for (badge in after) {
            if (badge.title !in before) {
                Toast.makeText(
                    activity,
                    "${badge.emoji} Nuevo logro: ${badge.title}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
        StreakWidget.updateAll(activity)
        return registered
    }

    /** Cuadro para marcar qué ejercicios se cumplieron y cerrar la sesión. */
    fun showSummary(
        activity: Activity,
        items: List<SessionItem>,
        ticked: BooleanArray,
        secs: Int,
        negativeLabel: String,
        onNegative: () -> Unit,
        onSaved: () -> Unit
    ) {
        val labels = Array(items.size) { i ->
            Routines.all[items[i].zone].emoji + "  " + items[i].ex.name
        }
        AlertDialog.Builder(activity, android.R.style.Theme_Material_Dialog_Alert)
            .setTitle("¿Qué ejercicios completaste?")
            .setMultiChoiceItems(labels, ticked) { _, which, checked ->
                ticked[which] = checked
            }
            .setPositiveButton("Registrar sesión") { _, _ ->
                if (save(activity, items, ticked, secs) > 0) onSaved()
            }
            .setNegativeButton(negativeLabel) { _, _ -> onNegative() }
            .setCancelable(false)
            .show()
    }
}
