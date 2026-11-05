package com.lifequest.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lifequest.app.data.HabitEntity
import com.lifequest.app.data.HabitCheckInEntity
import com.lifequest.app.data.PlayerProfileEntity
import com.lifequest.app.data.QuestEntity
import com.lifequest.app.data.QuestRepository
import com.lifequest.app.domain.PlayerProgression
import com.lifequest.app.domain.Achievement
import com.lifequest.app.domain.AchievementEngine
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val quests: List<QuestEntity> = emptyList(),
    val habits: List<HabitEntity> = emptyList(),
    val archivedHabits: List<HabitEntity> = emptyList(),
    val player: PlayerProfileEntity = PlayerProfileEntity(),
    val isLoading: Boolean = true,
    val habitCheckIns: List<HabitCheckInEntity> = emptyList()
) {
    val completedCount get() = quests.count { it.completedAt != null }
    val activeCount get() = quests.size - completedCount
    val level get() = PlayerProgression.level(player.totalXp)
    val xpInLevel get() = PlayerProgression.xpIntoLevel(player.totalXp)
    val habitsDoneToday get() = habits.count { it.lastCompletedDate == java.time.LocalDate.now().toString() }
    val achievements: List<Achievement>
        get() = AchievementEngine.evaluate(player, quests, habits, habitsDoneToday)
    val unlockedAchievements get() = achievements.count { it.unlocked }
}

class QuestViewModel(private val repository: QuestRepository) : ViewModel() {
    val uiState = combine(
        repository.observeQuests(),
        repository.observePlayer(),
        repository.observeHabits(),
        repository.observeArchivedHabits(),
        repository.observeHabitCheckIns()
    ) { quests, player, habits, archivedHabits, habitCheckIns ->
        HomeUiState(quests, habits, archivedHabits, player ?: PlayerProfileEntity(), false, habitCheckIns)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    init {
        viewModelScope.launch { repository.seedStarterQuests() }
    }

    fun exportBackup(onResult: (Result<String>) -> Unit) {
        viewModelScope.launch { onResult(runCatching { repository.exportBackup() }) }
    }

    fun importBackup(json: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch { onResult(runCatching { repository.importBackup(json) }) }
    }

    fun addQuest(title: String, category: String) {
        viewModelScope.launch { repository.addQuest(title, category) }
    }

    fun updateQuest(id: Long, title: String, category: String) {
        viewModelScope.launch { repository.updateQuest(id, title, category) }
    }

    fun addHabit(title: String, category: String) {
        viewModelScope.launch { repository.addHabit(title, category) }
    }

    fun updateHabit(id: Long, title: String, category: String) {
        viewModelScope.launch { repository.updateHabit(id, title, category) }
    }

    fun archiveHabit(id: Long) {
        viewModelScope.launch { repository.archiveHabit(id) }
    }

    fun unarchiveHabit(id: Long) {
        viewModelScope.launch { repository.unarchiveHabit(id) }
    }

    fun deleteHabit(id: Long) {
        viewModelScope.launch { repository.deleteHabit(id) }
    }

    fun completeHabit(id: Long) {
        viewModelScope.launch { repository.completeHabit(id) }
    }

    fun completeQuest(id: Long) {
        viewModelScope.launch { repository.completeQuest(id) }
    }

    fun deleteQuest(id: Long) {
        viewModelScope.launch { repository.deleteQuest(id) }
    }

    class Factory(private val repository: QuestRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(QuestViewModel::class.java)) {
                return QuestViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
