package com.lifequest.app.data

import androidx.room.withTransaction
import com.lifequest.app.domain.PlayerProgression

class QuestRepository(private val database: LifeQuestDatabase) {
    private val dao = database.questDao()

    fun observeQuests() = dao.observeQuests()
    fun observePlayer() = dao.observePlayer()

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

    suspend fun completeQuest(id: Long): Boolean = database.withTransaction {
        val quest = dao.getQuest(id) ?: return@withTransaction false
        if (quest.completedAt != null) return@withTransaction false
        val today = java.time.LocalDate.now().toString()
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
