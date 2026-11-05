package com.lifequest.app
import com.lifequest.app.domain.PlayerProgression
import com.lifequest.app.domain.AchievementEngine
import com.lifequest.app.data.HabitEntity
import com.lifequest.app.data.PlayerProfileEntity
import com.lifequest.app.data.QuestEntity
import org.junit.Assert.assertEquals
import org.junit.Test
class PlayerProgressionTest {
    @Test fun levelStartsAtOne() { assertEquals(1, PlayerProgression.level(0)) }
    @Test fun levelAdvancesEveryHundredXp() {
        assertEquals(1, PlayerProgression.level(99))
        assertEquals(2, PlayerProgression.level(100))
        assertEquals(3, PlayerProgression.level(200))
    }
    @Test fun xpIntoLevelWrapsAtHundred() {
        assertEquals(0, PlayerProgression.xpIntoLevel(100))
        assertEquals(42, PlayerProgression.xpIntoLevel(242))
    }
    @Test fun streakContinuesOnlyOnConsecutiveLocalDays() {
        assertEquals(4, PlayerProgression.nextStreak(3, "2026-11-04", "2026-11-05"))
        assertEquals(3, PlayerProgression.nextStreak(3, "2026-11-05", "2026-11-05"))
        assertEquals(1, PlayerProgression.nextStreak(3, "2026-11-02", "2026-11-05"))
    }

    @Test fun habitRewardsAreSmallerThanOneTimeQuestRewards() {
        assertEquals(10, PlayerProgression.habitXpFor("Здоровье"))
        assertEquals(12, PlayerProgression.habitXpFor("Интеллект"))
        assertEquals(8, PlayerProgression.habitXpFor("Порядок"))
    }

    @Test fun categoryRewardsAreDefined() {
        assertEquals(20, PlayerProgression.xpFor("Здоровье"))
        assertEquals(30, PlayerProgression.xpFor("Мастерство"))
    }
}
