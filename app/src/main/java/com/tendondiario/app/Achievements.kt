package com.tendondiario.app

data class Badge(
    val emoji: String,
    val title: String,
    val desc: String,
    val streakNeeded: Int = 0,
    val totalNeeded: Int = 0
) {
    fun isUnlocked(bestStreak: Int, totalSessions: Int): Boolean =
        (streakNeeded > 0 && bestStreak >= streakNeeded) ||
            (totalNeeded > 0 && totalSessions >= totalNeeded)
}

object Achievements {
    val all = listOf(
        Badge("🌱", "Primer paso", "Completa tu primera sesión", totalNeeded = 1),
        Badge("🔥", "Constante", "Racha de 3 días", streakNeeded = 3),
        Badge("⭐", "Una semana", "Racha de 7 días", streakNeeded = 7),
        Badge("💪", "Dos semanas", "Racha de 14 días", streakNeeded = 14),
        Badge("🏅", "Un mes", "Racha de 30 días", streakNeeded = 30),
        Badge("🏆", "Dos meses", "Racha de 60 días", streakNeeded = 60),
        Badge("👑", "Cien días", "Racha de 100 días", streakNeeded = 100),
        Badge("📅", "10 sesiones", "Completa 10 sesiones en total", totalNeeded = 10),
        Badge("🎯", "25 sesiones", "Completa 25 sesiones en total", totalNeeded = 25),
        Badge("🥇", "50 sesiones", "Completa 50 sesiones en total", totalNeeded = 50)
    )

    fun unlocked(best: Int, total: Int): List<Badge> =
        all.filter { it.isUnlocked(best, total) }
}
