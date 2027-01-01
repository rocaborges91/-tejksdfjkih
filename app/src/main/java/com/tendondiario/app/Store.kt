package com.tendondiario.app

import android.content.Context
import java.time.LocalDate

/** Guarda la racha, el historial por zona, la zona principal y la hora del recordatorio. */
object Store {
    private fun sp(c: Context) = c.getSharedPreferences("rehab", Context.MODE_PRIVATE)

    private fun lastDone(c: Context): LocalDate? =
        sp(c).getString("last", null)?.let { LocalDate.parse(it) }

    private fun rawStreak(c: Context): Int = sp(c).getInt("streak", 0)

    /** Racha vigente: si pasó más de un día sin entrenar, vuelve a 0. */
    fun currentStreak(c: Context): Int {
        val last = lastDone(c) ?: return 0
        val limit = LocalDate.now().minusDays(1)
        return if (!last.isBefore(limit)) rawStreak(c) else 0
    }

    fun bestStreak(c: Context): Int = maxOf(sp(c).getInt("best", 0), currentStreak(c))

    fun doneToday(c: Context): Boolean = lastDone(c) == LocalDate.now()

    /** Todos los días en que se completó al menos una sesión. */
    fun allDays(c: Context): Set<LocalDate> {
        val result = HashSet<LocalDate>()
        val stored = sp(c).getStringSet("days", null)
        if (stored != null) {
            for (s in stored) result.add(LocalDate.parse(s))
        }
        val last = lastDone(c)
        if (last != null) result.add(last)
        return result
    }

    fun totalSessions(c: Context): Int = allDays(c).size

    private fun zoneLog(c: Context): Set<String> =
        sp(c).getStringSet("zlog", null) ?: emptySet()

    fun doneZoneToday(c: Context, zone: Int): Boolean =
        zoneLog(c).contains("${LocalDate.now()}:$zone")

    /** Registra la sesión de una zona hoy. Devuelve false si ya estaba registrada. */
    fun complete(c: Context, zone: Int, done: Int = 0, total: Int = 0, secs: Int = 0): Boolean {
        val today = LocalDate.now()
        val key = "$today:$zone"
        val log = HashSet<String>(zoneLog(c))
        if (log.contains(key)) return false
        log.add(key)

        val editor = sp(c).edit()
        val last = lastDone(c)
        if (last != today) {
            val newStreak = if (last == today.minusDays(1)) rawStreak(c) + 1 else 1
            val best = maxOf(sp(c).getInt("best", 0), newStreak)
            val days = HashSet<String>()
            val stored = sp(c).getStringSet("days", null)
            if (stored != null) days.addAll(stored)
            days.add(today.toString())
            editor.putString("last", today.toString())
                .putInt("streak", newStreak)
                .putInt("best", best)
                .putStringSet("days", days)
        }
        editor.putStringSet("zlog", log)
            .putString("det_$key", "$done,$total,$secs")
            .putInt("lastZone", zone)
            .putLong("lastTs", System.currentTimeMillis())
            .apply()
        return true
    }

    /** Zonas entrenadas en una fecha. */
    fun zonesOn(c: Context, date: LocalDate): List<Int> {
        val prefix = "$date:"
        val result = ArrayList<Int>()
        for (entry in zoneLog(c)) {
            if (entry.startsWith(prefix)) {
                val z = entry.substring(prefix.length).toIntOrNull()
                if (z != null) result.add(z)
            }
        }
        result.sort()
        return result
    }

    /** Detalle de una sesión: (ejercicios hechos, total, segundos) o null si no hay. */
    fun detail(c: Context, date: LocalDate, zone: Int): Triple<Int, Int, Int>? {
        val raw = sp(c).getString("det_$date:$zone", null) ?: return null
        val p = raw.split(",")
        if (p.size != 3) return null
        val a = p[0].toIntOrNull()
        val b = p[1].toIntOrNull()
        val d = p[2].toIntOrNull()
        if (a == null || b == null || d == null) return null
        return Triple(a, b, d)
    }

    fun lastZone(c: Context): Int = sp(c).getInt("lastZone", -1)
    fun lastTs(c: Context): Long = sp(c).getLong("lastTs", 0L)

    /** Últimas sesiones (fecha, zona), de la más reciente a la más antigua. */
    fun recentSessions(c: Context, limit: Int): List<Pair<LocalDate, Int>> {
        val list = ArrayList<Pair<LocalDate, Int>>()
        for (entry in zoneLog(c)) {
            val parts = entry.split(":")
            if (parts.size == 2) {
                val zone = parts[1].toIntOrNull()
                if (zone != null) list.add(Pair(LocalDate.parse(parts[0]), zone))
            }
        }
        return list.sortedByDescending { it.first.toEpochDay() * 100 + it.second }.take(limit)
    }

    fun mainZone(c: Context): Int =
        sp(c).getInt("mainZone", Routines.defaultMain).coerceIn(0, Routines.all.size - 1)

    fun setMainZone(c: Context, value: Int) {
        sp(c).edit().putInt("mainZone", value).apply()
    }

    /** Reto diario: type = "push" (flexiones) o "plyo" (pliometría). */
    fun challengeDays(c: Context, type: String): Set<LocalDate> {
        val result = HashSet<LocalDate>()
        val stored = sp(c).getStringSet("chal_$type", null)
        if (stored != null) {
            for (s in stored) result.add(LocalDate.parse(s))
        }
        return result
    }

    fun challengeDoneToday(c: Context, type: String): Boolean =
        challengeDays(c, type).contains(LocalDate.now())

    /** Marca un día del reto. Devuelve false si ya estaba marcado. */
    fun markChallenge(c: Context, type: String, date: LocalDate = LocalDate.now()): Boolean {
        val set = HashSet<String>()
        val stored = sp(c).getStringSet("chal_$type", null)
        if (stored != null) set.addAll(stored)
        val isNew = set.add(date.toString())
        if (isNew) sp(c).edit().putStringSet("chal_$type", set).apply()
        return isNew
    }

    /** Quita la marca de un día del reto. */
    fun unmarkChallenge(c: Context, type: String, date: LocalDate = LocalDate.now()) {
        val set = HashSet<String>()
        val stored = sp(c).getStringSet("chal_$type", null)
        if (stored != null) set.addAll(stored)
        if (set.remove(date.toString())) {
            sp(c).edit().putStringSet("chal_$type", set).apply()
        }
    }

    /** Días seguidos con al menos un reto (flexiones o pliometría). */
    fun challengeStreak(c: Context): Int {
        val days = HashSet<LocalDate>()
        days.addAll(challengeDays(c, "push"))
        days.addAll(challengeDays(c, "plyo"))
        var d = LocalDate.now()
        if (!days.contains(d)) d = d.minusDays(1)
        var n = 0
        while (days.contains(d)) {
            n++
            d = d.minusDays(1)
        }
        return n
    }

    fun hour(c: Context): Int = sp(c).getInt("hour", 19)
    fun minute(c: Context): Int = sp(c).getInt("minute", 0)
    fun setTime(c: Context, h: Int, m: Int) {
        sp(c).edit().putInt("hour", h).putInt("minute", m).apply()
    }

    fun enabled(c: Context): Boolean = sp(c).getBoolean("enabled", true)
    fun setEnabled(c: Context, value: Boolean) {
        sp(c).edit().putBoolean("enabled", value).apply()
    }
}
