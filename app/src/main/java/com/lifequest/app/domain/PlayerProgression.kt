package com.lifequest.app.domain
object PlayerProgression {
    fun level(totalXp: Int): Int = totalXp.coerceAtLeast(0) / 100 + 1
    fun xpIntoLevel(totalXp: Int): Int = totalXp.coerceAtLeast(0) % 100
    fun nextStreak(currentStreak: Int, lastActiveDate: String, today: String): Int {
        if (lastActiveDate == today) return currentStreak.coerceAtLeast(0)
        val yesterday = java.time.LocalDate.parse(today).minusDays(1).toString()
        return if (lastActiveDate == yesterday) currentStreak.coerceAtLeast(0) + 1 else 1
    }

    fun habitXpFor(category: String): Int = when (category) {
        "Здоровье" -> 10
        "Интеллект" -> 12
        "Мастерство" -> 12
        "Отношения" -> 10
        "Порядок" -> 8
        else -> 10
    }

    fun xpFor(category: String): Int = when (category) {
        "Здоровье" -> 20
        "Интеллект" -> 25
        "Мастерство" -> 30
        "Отношения" -> 20
        "Порядок" -> 15
        else -> 20
    }
}
