package com.lifequest.app.domain
object PlayerProgression {
    fun level(totalXp: Int): Int = totalXp.coerceAtLeast(0) / 100 + 1
    fun xpIntoLevel(totalXp: Int): Int = totalXp.coerceAtLeast(0) % 100
    fun xpFor(category: String): Int = when (category) {
        "Здоровье" -> 20
        "Интеллект" -> 25
        "Мастерство" -> 30
        "Отношения" -> 20
        "Порядок" -> 15
        else -> 20
    }
}
