package com.lifequest.app.domain

import com.lifequest.app.data.HabitEntity
import com.lifequest.app.data.PlayerProfileEntity
import com.lifequest.app.data.QuestEntity

data class Achievement(
    val id: String,
    val title: String,
    val description: String,
    val progress: Int,
    val target: Int,
    val unlocked: Boolean
) {
    val progressLabel: String get() = "${progress.coerceIn(0, target)} / $target"
}

object AchievementEngine {
    fun evaluate(
        player: PlayerProfileEntity,
        quests: List<QuestEntity>,
        habits: List<HabitEntity>,
        habitsDoneToday: Int
    ): List<Achievement> {
        val completedQuests = quests.count { it.completedAt != null }
        val level = PlayerProgression.level(player.totalXp)
        return listOf(
            achievement("first-step", "Первый шаг", "Заверши своё первое задание", completedQuests, 1),
            achievement("ten-quests", "Вошёл во вкус", "Заверши 10 заданий", completedQuests, 10),
            achievement("quarter-century", "На своём пути", "Заверши 25 заданий", completedQuests, 25),
            achievement("level-five", "Опытный игрок", "Достигни 5 уровня", level, 5),
            achievement("week-streak", "Неделя силы", "Сохраняй активность 7 дней подряд", player.streak, 7),
            achievement("habit-builder", "Архитектор привычек", "Создай 3 активные привычки", habits.size, 3),
            achievement("daily-rhythm", "Ритм дня", "Выполни 3 привычки за день", habitsDoneToday, 3)
        )
    }

    private fun achievement(id: String, title: String, description: String, progress: Int, target: Int) =
        Achievement(id, title, description, progress.coerceAtLeast(0), target, progress >= target)
}
