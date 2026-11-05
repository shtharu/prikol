package com.lifequest.app.domain

import com.lifequest.app.data.HabitEntity
import com.lifequest.app.data.PlayerProfileEntity
import com.lifequest.app.data.QuestEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerProgressionTest {
    @Test
    fun levelProgressUsesHundredXpSteps() {
        assertEquals(1, PlayerProgression.level(0))
        assertEquals(1, PlayerProgression.level(99))
        assertEquals(2, PlayerProgression.level(100))
        assertEquals(3, PlayerProgression.level(200))
        assertEquals(0, PlayerProgression.xpIntoLevel(100))
        assertEquals(42, PlayerProgression.xpIntoLevel(242))
    }

    @Test
    fun negativeExperienceIsTreatedAsZero() {
        assertEquals(1, PlayerProgression.level(-10))
        assertEquals(0, PlayerProgression.xpIntoLevel(-10))
    }

    @Test
    fun streakContinuesOnlyOnConsecutiveDays() {
        assertEquals(5, PlayerProgression.nextStreak(4, "2026-11-05", "2026-11-06"))
        assertEquals(1, PlayerProgression.nextStreak(4, "2026-11-04", "2026-11-06"))
        assertEquals(1, PlayerProgression.nextStreak(0, "", "2026-11-06"))
    }

    @Test
    fun completingTwiceOnSameDayDoesNotIncreaseStreak() {
        assertEquals(4, PlayerProgression.nextStreak(4, "2026-11-06", "2026-11-06"))
    }

    @Test
    fun categoryRewardsAreStable() {
        assertEquals(30, PlayerProgression.xpFor("Мастерство"))
        assertEquals(8, PlayerProgression.habitXpFor("Порядок"))
        assertEquals(20, PlayerProgression.xpFor("Неизвестная категория"))
    }

    @Test
    fun achievementsReflectCompletedProgress() {
        val player = PlayerProfileEntity(totalXp = 400, streak = 7)
        val quests = (1..10).map {
            QuestEntity(id = it.toLong(), title = "Задание $it", category = "Личное",
                xp = 20, completedAt = 1_000L)
        }
        val habits = (1..3).map {
            HabitEntity(id = it.toLong(), title = "Привычка $it", category = "Здоровье", xp = 10)
        }

        val achievements = AchievementEngine.evaluate(player, quests, habits, habitsDoneToday = 3)
        assertTrue(achievements.first { it.id == "first-step" }.unlocked)
        assertTrue(achievements.first { it.id == "ten-quests" }.unlocked)
        assertTrue(achievements.first { it.id == "level-five" }.unlocked)
        assertTrue(achievements.first { it.id == "week-streak" }.unlocked)
        assertTrue(achievements.first { it.id == "habit-builder" }.unlocked)
        assertTrue(achievements.first { it.id == "daily-rhythm" }.unlocked)
    }
}
