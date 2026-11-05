package com.lifequest.app.data

import androidx.room.withTransaction
import com.lifequest.app.domain.PlayerProgression
import java.time.LocalDate

class QuestRepository(private val database: LifeQuestDatabase) {
    private val dao = database.questDao()
    private val backupManager = BackupManager(database)

    suspend fun exportBackup(): String = backupManager.exportJson()
    suspend fun importBackup(json: String) = backupManager.importJson(json)

    fun observeQuests() = dao.observeQuests()
    fun observePlayer() = dao.observePlayer()
    fun observeHabits() = dao.observeHabits()
    fun observeArchivedHabits() = dao.observeArchivedHabits()
    fun observeHabitCheckIns() = dao.observeHabitCheckIns()

    suspend fun addQuest(title: String, category: String) {
        val cleanTitle = title.trim().take(70)
        if (cleanTitle.isBlank()) return
        dao.insertQuest(
            QuestEntity(
                title = cleanTitle,
                category = category,
                xp = PlayerProgression.xpFor(category)
            )
        )
    }

    suspend fun updateQuest(id: Long, title: String, category: String): Boolean = database.withTransaction {
        val quest = dao.getQuest(id) ?: return@withTransaction false
        val cleanTitle = title.trim().take(70)
        if (cleanTitle.isBlank()) return@withTransaction false
        dao.updateQuest(quest.copy(title = cleanTitle, category = category)) == 1
    }

    suspend fun addHabit(title: String, category: String) {
        val cleanTitle = title.trim().take(60)
        if (cleanTitle.isBlank()) return
        dao.insertHabit(
            HabitEntity(
                title = cleanTitle,
                category = category,
                xp = PlayerProgression.habitXpFor(category)
            )
        )
    }

    suspend fun updateHabit(id: Long, title: String, category: String): Boolean = database.withTransaction {
        val habit = dao.getHabit(id) ?: return@withTransaction false
        val cleanTitle = title.trim().take(60)
        if (cleanTitle.isBlank()) return@withTransaction false
        dao.updateHabit(habit.copy(title = cleanTitle, category = category, xp = PlayerProgression.habitXpFor(category))) == 1
    }

    suspend fun archiveHabit(id: Long): Boolean = database.withTransaction {
        val habit = dao.getHabit(id) ?: return@withTransaction false
        if (habit.isArchived) return@withTransaction false
        dao.updateHabit(habit.copy(isArchived = true)) == 1
    }

    suspend fun unarchiveHabit(id: Long): Boolean = database.withTransaction {
        dao.unarchiveHabit(id) == 1
    }

    suspend fun deleteHabit(id: Long): Boolean = database.withTransaction {
        dao.deleteHabitCheckIns(id)
        dao.deleteHabit(id) == 1
    }

    suspend fun completeHabit(id: Long): Boolean = database.withTransaction {
        val habit = dao.getHabit(id) ?: return@withTransaction false
        if (habit.isArchived) return@withTransaction false
        val today = LocalDate.now().toString()
        if (habit.lastCompletedDate == today) return@withTransaction false

        val inserted = dao.insertHabitCheckIn(
            HabitCheckInEntity(habitId = id, date = today, xpAwarded = habit.xp)
        )
        if (inserted == -1L) return@withTransaction false

        val nextHabitStreak = if (habit.lastCompletedDate == null) 1
            else PlayerProgression.nextStreak(habit.streak, habit.lastCompletedDate, today)
        dao.updateHabitProgress(id, nextHabitStreak, today)

        val player = dao.getPlayer() ?: PlayerProfileEntity()
        val globalStreak = PlayerProgression.nextStreak(player.streak, player.lastActiveDate, today)
        dao.savePlayer(
            player.copy(
                totalXp = player.totalXp + habit.xp,
                streak = globalStreak,
                lastActiveDate = today
            )
        )
        true
    }

    suspend fun completeQuest(id: Long): Boolean = database.withTransaction {
        val quest = dao.getQuest(id) ?: return@withTransaction false
        if (quest.completedAt != null) return@withTransaction false
        val today = LocalDate.now().toString()
        val player = dao.getPlayer() ?: PlayerProfileEntity()
        val changed = dao.markQuestComplete(id, System.currentTimeMillis())
        if (changed != 1) return@withTransaction false
        val streak = PlayerProgression.nextStreak(player.streak, player.lastActiveDate, today)
        dao.savePlayer(
            player.copy(
                totalXp = player.totalXp + quest.xp,
                streak = streak,
                lastActiveDate = today
            )
        )
        true
    }

    suspend fun deleteQuest(id: Long): Boolean = database.withTransaction {
        dao.deleteQuest(id) == 1
    }

    suspend fun seedStarterQuests() {
        if (dao.questCount() > 0) return
        listOf(
            "Выпить стакан воды" to "Здоровье",
            "Прочитать 10 страниц" to "Интеллект",
            "Разобрать одну небольшую вещь" to "Порядок"
        ).forEach { (title, category) ->
            dao.insertQuest(
                QuestEntity(
                    title = title,
                    category = category,
                    xp = PlayerProgression.xpFor(category)
                )
            )
        }
        if (dao.getPlayer() == null) dao.savePlayer(PlayerProfileEntity())
    }
}
