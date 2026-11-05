package com.lifequest.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lifequest.app.data.PlayerProfileEntity
import com.lifequest.app.data.QuestEntity
import com.lifequest.app.data.QuestRepository
import com.lifequest.app.domain.PlayerProgression
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val quests: List<QuestEntity> = emptyList(),
    val player: PlayerProfileEntity = PlayerProfileEntity(),
    val isLoading: Boolean = true
) {
    val completedCount get() = quests.count { it.completedAt != null }
    val activeCount get() = quests.size - completedCount
    val level get() = PlayerProgression.level(player.totalXp)
    val xpInLevel get() = PlayerProgression.xpIntoLevel(player.totalXp)
}

class QuestViewModel(private val repository: QuestRepository) : ViewModel() {
    val uiState = combine(repository.observeQuests(), repository.observePlayer()) { quests, player ->
        HomeUiState(quests, player ?: PlayerProfileEntity(), false)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    init {
        viewModelScope.launch { repository.seedStarterQuests() }
    }

    fun addQuest(title: String, category: String) {
        viewModelScope.launch { repository.addQuest(title, category) }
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
