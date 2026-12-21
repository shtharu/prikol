package com.lifequest.app.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lifequest.app.domain.Achievement
import com.lifequest.app.data.HabitEntity
import com.lifequest.app.data.HabitCheckInEntity
import com.lifequest.app.data.QuestEntity
import com.lifequest.app.viewmodel.HomeUiState
import com.lifequest.app.viewmodel.QuestViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val Categories = listOf("Здоровье", "Интеллект", "Мастерство", "Отношения", "Порядок", "Личное")
private val QuestFilters = listOf("Все", "Активные", "Выполненные")

@Composable
fun HomeScreen(viewModel: QuestViewModel) {
    val state by viewModel.uiState.collectAsState()
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }
    var showCreateHabitDialog by rememberSaveable { mutableStateOf(false) }
    var selectedFilter by rememberSaveable { mutableStateOf("Активные") }
    var questToDelete by rememberSaveable { mutableStateOf<Long?>(null) }
    var questToEdit by remember { mutableStateOf<QuestEntity?>(null) }
    var habitToEdit by remember { mutableStateOf<HabitEntity?>(null) }
    var habitToDelete by rememberSaveable { mutableStateOf<Long?>(null) }
    var showArchivedHabits by rememberSaveable { mutableStateOf(false) }
    var pendingBackupImport by rememberSaveable { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) viewModel.exportBackup { result ->
            result.onSuccess { json ->
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                        ?: error("write failed")
                }.onSuccess { Toast.makeText(context, "Резервная копия сохранена", Toast.LENGTH_SHORT).show() }
                 .onFailure { Toast.makeText(context, "Ошибка сохранения файла", Toast.LENGTH_LONG).show() }
            }.onFailure { Toast.makeText(context, "Не удалось подготовить копию", Toast.LENGTH_LONG).show() }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                ?: error("read failed")
        }.onSuccess { pendingBackupImport = it }
         .onFailure { Toast.makeText(context, "Не удалось прочитать файл", Toast.LENGTH_LONG).show() }
    }

    val visibleQuests = when (selectedFilter) {
        "Активные" -> state.quests.filter { it.completedAt == null }
        "Выполненные" -> state.quests.filter { it.completedAt != null }
        else -> state.quests
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { scaffoldPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(scaffoldPadding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("LIFEQUEST", fontSize = 13.sp, letterSpacing = 3.sp,
                            color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                        Text("Твоя жизнь — твоя игра.", fontSize = 25.sp,
                            fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                    }
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(46.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("L", color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        }
                    }
                }
            }
            item { PlayerCard(state) }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { exportLauncher.launch("lifequest-backup.json") }) { Text("Экспорт прогресса") }
                    TextButton(onClick = { importLauncher.launch(arrayOf("application/json", "text/*")) }) { Text("Восстановить") }
                }
            }
            item { HabitsSection(state, showArchived = showArchivedHabits, onToggleArchived = { showArchivedHabits = !showArchivedHabits }, onAdd = { showCreateHabitDialog = true }, onComplete = viewModel::completeHabit, onArchive = viewModel::archiveHabit, onUnarchive = viewModel::unarchiveHabit, onDelete = { habitToDelete = it }, onEdit = { id -> habitToEdit = (state.habits + state.archivedHabits).firstOrNull { it.id == id } }) }
            item { AchievementsSection(state.achievements, state.unlockedAchievements) }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Твои задания", fontSize = 21.sp, fontWeight = FontWeight.Bold)
                        Text("${state.activeCount} активных · ${state.completedCount} выполнено",
                            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    }
                    Button(onClick = { showCreateDialog = true }, shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp)) {
                        Text("+ Задание", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuestFilters.forEach { filter ->
                        FilterChip(selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter }, label = { Text(filter) })
                    }
                }
            }
            if (visibleQuests.isEmpty() && !state.isLoading) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(20.dp)) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                when (selectedFilter) {
                                    "Активные" -> "Все задачи выполнены"
                                    "Выполненные" -> "История пока пуста"
                                    else -> "Начни с малого"
                                },
                                fontWeight = FontWeight.Bold, fontSize = 18.sp
                            )
                            Text(
                                when (selectedFilter) {
                                    "Активные" -> "Отличная работа. Добавь новое задание, когда будешь готов."
                                    "Выполненные" -> "Здесь появятся задания, которые ты завершишь."
                                    else -> "Добавь первое задание. Даже небольшой шаг — это прогресс."
                                },
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            items(visibleQuests, key = { it.id }) { quest ->
                QuestCard(
                    quest = quest,
                    onComplete = { viewModel.completeQuest(quest.id) },
                    onDelete = { questToDelete = quest.id },
                    onEdit = { questToEdit = quest }
                )
            }
            item { ActivitySummary(state) }
            item { ActivityHistorySection(state) }
        }
    }

    if (pendingBackupImport != null) {
        AlertDialog(
            onDismissRequest = { pendingBackupImport = null },
            title = { Text("Восстановить прогресс?") },
            text = { Text("Текущие задания, привычки и профиль будут заменены данными из выбранной копии. Это действие нельзя отменить.") },
            confirmButton = {
                Button(onClick = {
                    val json = pendingBackupImport!!
                    pendingBackupImport = null
                    viewModel.importBackup(json) { result ->
                        result.onSuccess { Toast.makeText(context, "Прогресс восстановлен", Toast.LENGTH_SHORT).show() }
                            .onFailure { Toast.makeText(context, "Не удалось восстановить копию", Toast.LENGTH_LONG).show() }
                    }
                }) { Text("Заменить данные") }
            },
            dismissButton = { TextButton(onClick = { pendingBackupImport = null }) { Text("Отмена") } }
        )
    }

    val editingHabit = habitToEdit
    if (editingHabit != null) {
        EditHabitDialog(habit = editingHabit, onDismiss = { habitToEdit = null }, onSave = { title, category ->
            viewModel.updateHabit(editingHabit.id, title, category)
            habitToEdit = null
        })
    }

    val editingQuest = questToEdit
    if (editingQuest != null) {
        EditQuestDialog(quest = editingQuest, onDismiss = { questToEdit = null }, onSave = { title, category ->
            viewModel.updateQuest(editingQuest.id, title, category)
            questToEdit = null
        })
    }

    if (showCreateHabitDialog) {
        CreateHabitDialog(
            onDismiss = { showCreateHabitDialog = false },
            onCreate = { title, category ->
                viewModel.addHabit(title, category)
                showCreateHabitDialog = false
            }
        )
    }

    if (showCreateDialog) {
        CreateQuestDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { title, category ->
                viewModel.addQuest(title, category)
                showCreateDialog = false
            }
        )
    }

    val deletingHabit = (state.habits + state.archivedHabits).firstOrNull { it.id == habitToDelete }
    if (deletingHabit != null) {
        AlertDialog(
            onDismissRequest = { habitToDelete = null },
            title = { Text("Удалить привычку?") },
            text = { Text("«${deletingHabit.title}» и её историю отметок будут удалены. Уже полученный опыт останется.") },
            confirmButton = {
                Button(onClick = {
                    viewModel.deleteHabit(deletingHabit.id)
                    habitToDelete = null
                }) { Text("Удалить") }
            },
            dismissButton = { TextButton(onClick = { habitToDelete = null }) { Text("Отмена") } }
        )
    }

    val deletingQuest = state.quests.firstOrNull { it.id == questToDelete }
    if (deletingQuest != null) {
        AlertDialog(
            onDismissRequest = { questToDelete = null },
            title = { Text("Удалить задание?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("«${deletingQuest.title}» будет удалено из списка.")
                    if (deletingQuest.completedAt != null) {
                        Text("Уже полученный опыт останется у персонажа.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.deleteQuest(deletingQuest.id)
                    questToDelete = null
                }) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { questToDelete = null }) { Text("Отмена") }
            }
        )
    }
}

@Composable
private fun PlayerCard(state: HomeUiState) {
    Card(shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        modifier = Modifier.fillMaxWidth()) {
        Box(Modifier.background(Brush.linearGradient(
            listOf(Color(0xFF34265D), Color(0xFF172E3B), Color(0xFF171426))
        )).padding(20.dp)) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("ТВОЙ УРОВЕНЬ", color = Color(0xFFD5C9FF), fontSize = 11.sp, letterSpacing = 2.sp)
                        Text("${state.level}", color = Color.White, fontSize = 42.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("ОПЫТ", color = Color(0xFFB9B3D0), fontSize = 11.sp, letterSpacing = 1.5.sp)
                        Text("${state.player.totalXp} XP", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(18.dp))
                LinearProgressIndicator(
                    progress = { state.xpInLevel / 100f },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                    color = Color(0xFF9E83FF), trackColor = Color(0x55FFFFFF)
                )
                Spacer(Modifier.height(8.dp))
                Text("${state.xpInLevel} / 100 XP до следующего уровня",
                    color = Color(0xFFD0C9E7), fontSize = 12.sp)
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatPill("ЗАДАНИЯ", "${state.completedCount}")
                    StatPill("СЕРИЯ", "${state.player.streak} дн.")
                }
            }
        }
    }
}


@Composable
private fun HabitsSection(
    state: HomeUiState,
    showArchived: Boolean,
    onToggleArchived: () -> Unit,
    onAdd: () -> Unit,
    onComplete: (Long) -> Unit,
    onArchive: (Long) -> Unit,
    onUnarchive: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onEdit: (Long) -> Unit
) {
    val today = java.time.LocalDate.now().toString()
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Привычки", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "${state.habitsDoneToday} из ${state.habits.size} выполнено сегодня",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    TextButton(onClick = onAdd) { Text("+ Добавить") }
                    TextButton(onClick = onToggleArchived) {
                        Text(if (showArchived) "Скрыть архив" else "Архив (${state.archivedHabits.size})")
                    }
                }
            }
            if (state.habits.isEmpty()) {
                Text(
                    "Создай повторяющиеся действия — отмечай их каждый день и получай опыт за регулярность.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp
                )
            } else {
                state.habits.forEach { habit ->
                    HabitRow(
                        habit = habit,
                        isDoneToday = habit.lastCompletedDate == today,
                        onComplete = { onComplete(habit.id) },
                        onArchive = { onArchive(habit.id) },
                        onDelete = { onDelete(habit.id) },
                        onEdit = { onEdit(habit.id) }
                    )
                }
            }
            if (showArchived) {
                if (state.archivedHabits.isEmpty()) {
                    Text("Архив пуст", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                } else {
                    state.archivedHabits.forEach { habit ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(habit.title, fontWeight = FontWeight.SemiBold)
                                Text("${habit.category} · архив", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                            }
                            TextButton(onClick = { onUnarchive(habit.id) }) { Text("Вернуть") }
                            TextButton(onClick = { onDelete(habit.id) }) {
                                Text("×", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}
@Composable
private fun AchievementsSection(achievements: List<Achievement>, unlockedCount: Int) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Достижения", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("$unlockedCount из ${achievements.size} открыто",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                }
                Text("✦", color = MaterialTheme.colorScheme.primary, fontSize = 24.sp)
            }
            achievements.forEach { achievement ->
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(
                            if (achievement.unlocked) Color(0xFF21443F)
                            else MaterialTheme.colorScheme.surfaceVariant
                        ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (achievement.unlocked) "✓" else "◇",
                            color = if (achievement.unlocked) Color(0xFF77E1C8)
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(achievement.title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text(achievement.description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                        LinearProgressIndicator(
                            progress = { (achievement.progress.toFloat() / achievement.target).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                            color = if (achievement.unlocked) Color(0xFF68E0D0) else MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                    Text(
                        achievement.progressLabel,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun HabitRow(
    habit: HabitEntity,
    isDoneToday: Boolean,
    onComplete: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
    onEdit: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            Modifier.size(38.dp).clip(RoundedCornerShape(12.dp))
                .background(if (isDoneToday) Color(0xFF21443F) else MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Text(
                if (isDoneToday) "✓" else categoryMark(habit.category),
                color = if (isDoneToday) Color(0xFF77E1C8) else MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(habit.title, fontWeight = FontWeight.SemiBold)
            Text(
                "${habit.category} · серия ${habit.streak} дн. · +${habit.xp} XP",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp
            )
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(0.dp)) {
            if (isDoneToday) {
                Text("ГОТОВО", color = Color(0xFF77E1C8), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            } else {
                TextButton(onClick = onComplete, contentPadding = PaddingValues(horizontal = 6.dp)) {
                    Text("Отметить", fontSize = 11.sp)
                }
            }
            Row {
                TextButton(onClick = onEdit, contentPadding = PaddingValues(horizontal = 3.dp)) { Text("Изм.", fontSize = 10.sp) }
                TextButton(onClick = onArchive, contentPadding = PaddingValues(horizontal = 3.dp)) {
                    Text("Архив", fontSize = 10.sp)
                }
                TextButton(onClick = onDelete, contentPadding = PaddingValues(horizontal = 3.dp)) {
                    Text("×", fontSize = 16.sp, color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun CreateHabitDialog(onDismiss: () -> Unit, onCreate: (String, String) -> Unit) {
    var title by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(Categories.first()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Новая привычка", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(60) },
                    label = { Text("Что повторять каждый день?") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                )
                Text("Направление", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(Categories) { item ->
                        FilterChip(
                            selected = category == item,
                            onClick = { category = item },
                            label = { Text(item, fontSize = 11.sp) }
                        )
                    }
                }
                Text(
                    "За ежедневную отметку начисляется меньше опыта, чем за отдельное задание. Повторно отметить привычку сегодня нельзя.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )
            }
        },
        confirmButton = {
            Button(onClick = { onCreate(title, category) }, enabled = title.isNotBlank()) {
                Text("Создать")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
        shape = RoundedCornerShape(24.dp)
    )
}

@Composable
private fun ActivitySummary(state: HomeUiState) {
    Card(shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Твой прогресс", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SummaryValue("Выполнено", state.completedCount.toString(), Modifier.weight(1f))
                SummaryValue("В ожидании", state.activeCount.toString(), Modifier.weight(1f))
                SummaryValue("Серия", "${state.player.streak} дн.", Modifier.weight(1f))
            }
            Text("Каждое выполненное задание приближает тебя к следующему уровню.",
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        }
    }
}

private data class ActivityEntry(
    val key: String,
    val title: String,
    val dateLabel: String,
    val xp: Int,
    val sortTime: Long
)

private fun buildActivityEntries(state: HomeUiState): List<ActivityEntry> {
    val zone = ZoneId.systemDefault()
    val formatter = DateTimeFormatter.ofPattern("d MMM", Locale("ru"))
    val habitNames = (state.habits + state.archivedHabits).associateBy { it.id }
    val questEntries = state.quests.mapNotNull { quest ->
        val completedAt = quest.completedAt ?: return@mapNotNull null
        val date = Instant.ofEpochMilli(completedAt).atZone(zone).toLocalDate()
        ActivityEntry(
            key = "quest-${quest.id}",
            title = quest.title,
            dateLabel = date.format(formatter),
            xp = quest.xp,
            sortTime = completedAt
        )
    }
    val habitEntries = state.habitCheckIns.map { checkIn ->
        val date = runCatching { LocalDate.parse(checkIn.date) }.getOrNull()
        ActivityEntry(
            key = "habit-${checkIn.id}",
            title = habitNames[checkIn.habitId]?.title ?: "Привычка",
            dateLabel = date?.format(formatter) ?: checkIn.date,
            xp = checkIn.xpAwarded,
            sortTime = date?.atStartOfDay(zone)?.toInstant()?.toEpochMilli() ?: 0L
        )
    }
    return (questEntries + habitEntries).sortedByDescending { it.sortTime }
}

@Composable
private fun ActivityHistorySection(state: HomeUiState) {
    val entries = buildActivityEntries(state)
    val today = LocalDate.now()
    val zone = ZoneId.systemDefault()
    val weekStart = today.minusDays(6)
    val dailyXp = (0L..6L).map { offset ->
        val date = weekStart.plusDays(offset)
        val questXp = state.quests.sumOf { quest ->
            val completedAt = quest.completedAt ?: return@sumOf 0
            val completedDate = Instant.ofEpochMilli(completedAt).atZone(zone).toLocalDate()
            if (completedDate == date) quest.xp else 0
        }
        val habitXp = state.habitCheckIns.sumOf { checkIn ->
            if (checkIn.date == date.toString()) checkIn.xpAwarded else 0
        }
        date to (questXp + habitXp)
    }
    val weekTotal = dailyXp.sumOf { it.second }
    val weekQuestCount = state.quests.count { quest ->
        val completedAt = quest.completedAt ?: return@count false
        Instant.ofEpochMilli(completedAt).atZone(zone).toLocalDate() >= weekStart
    }
    val weekHabitCount = state.habitCheckIns.count { checkIn ->
        runCatching { LocalDate.parse(checkIn.date) }.getOrNull()?.let { it >= weekStart } == true
    }
    val maxDailyXp = dailyXp.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
    val dayFormatter = DateTimeFormatter.ofPattern("EE", Locale("ru"))
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("История активности", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("Последние выполненные действия", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                }
                Text("+$weekTotal XP", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
            Text("Опыт за последние 7 дней", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            Row(
                Modifier.fillMaxWidth().height(112.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                dailyXp.forEach { (date, xp) ->
                    Column(
                        Modifier.weight(1f).fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Text(if (xp == 0) "·" else xp.toString(), fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        Box(
                            Modifier.weight(1f).fillMaxWidth(),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                Modifier.width(13.dp)
                                    .height((xp.toFloat() / maxDailyXp * 66f).coerceAtLeast(if (xp == 0) 3f else 7f).dp)
                                    .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                    .background(if (date == today) Color(0xFF77E1C8) else MaterialTheme.colorScheme.primary)
                            )
                        }
                        Text(
                            if (date == today) "сег." else date.format(dayFormatter).lowercase(Locale("ru")),
                            fontSize = 9.sp,
                            color = if (date == today) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Выполнено за неделю", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                Text("$weekTotal XP", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Задания: $weekQuestCount", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                Text("Привычки: $weekHabitCount", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            }
            if (entries.isEmpty()) {
                Text("Здесь появятся выполненные задания и отметки привычек.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            } else {
                entries.take(10).forEach { entry ->
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            Modifier.size(30.dp).clip(RoundedCornerShape(9.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("✓", color = Color(0xFF77E1C8), fontWeight = FontWeight.Bold)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(entry.title, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                            Text(entry.dateLabel, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("+${entry.xp} XP", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                if (entries.size > 10) {
                    Text("Показаны последние 10 из ${entries.size} событий", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
private fun SummaryValue(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun StatPill(label: String, value: String) {
    Surface(color = Color(0x33211B38), shape = RoundedCornerShape(12.dp)) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(label, color = Color(0xFFBDB4D8), fontSize = 9.sp, letterSpacing = 1.sp)
            Text(value, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
    }
}

@Composable
private fun QuestCard(quest: QuestEntity, onComplete: () -> Unit, onDelete: () -> Unit, onEdit: () -> Unit) {
    val done = quest.completedAt != null
    Card(shape = RoundedCornerShape(19.dp),
        colors = CardDefaults.cardColors(containerColor =
            if (done) MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.surface)) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp))
                .background(if (done) Color(0xFF21443F) else MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center) {
                Text(if (done) "✓" else categoryMark(quest.category),
                    color = if (done) Color(0xFF77E1C8) else MaterialTheme.colorScheme.primary,
                    fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            Column(Modifier.weight(1f)) {
                Text(quest.title, fontWeight = FontWeight.SemiBold,
                    color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
                Text("${quest.category} · +${quest.xp} XP",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
            if (done) {
                Text("ГОТОВО", color = Color(0xFF77E1C8), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            } else {
                TextButton(onClick = onComplete, contentPadding = PaddingValues(horizontal = 5.dp)) {
                    Text("Готово", fontSize = 12.sp)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                TextButton(onClick = onEdit, contentPadding = PaddingValues(horizontal = 3.dp)) { Text("Изм.", fontSize = 10.sp) }
                TextButton(onClick = onDelete, contentPadding = PaddingValues(horizontal = 4.dp)) {
                Text("⋮", fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

private fun categoryMark(category: String) = when (category) {
    "Здоровье" -> "+"
    "Интеллект" -> "✦"
    "Мастерство" -> "◆"
    "Отношения" -> "♡"
    "Порядок" -> "⌂"
    else -> "•"
}

@Composable
private fun CreateQuestDialog(onDismiss: () -> Unit, onCreate: (String, String) -> Unit) {
    var title by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(Categories.first()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Новое задание", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it.take(70) },
                    label = { Text("Что хочешь сделать?") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
                Text("Направление", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(Categories) { item ->
                        FilterChip(selected = category == item, onClick = { category = item },
                            label = { Text(item, fontSize = 11.sp) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onCreate(title, category) }, enabled = title.isNotBlank()) { Text("Добавить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
        shape = RoundedCornerShape(24.dp)
    )
}

@Composable
private fun EditQuestDialog(quest: QuestEntity, onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var title by rememberSaveable(quest.id) { mutableStateOf(quest.title) }
    var category by rememberSaveable(quest.id) { mutableStateOf(quest.category) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Изменить задание") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(value = title, onValueChange = { title = it.take(70) }, label = { Text("Название") }, singleLine = true)
            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(Categories) { item -> FilterChip(selected = category == item, onClick = { category = item }, label = { Text(item, fontSize = 11.sp) }) }
            }
        } },
        confirmButton = { Button(onClick = { onSave(title, category) }, enabled = title.isNotBlank()) { Text("Сохранить") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } })
}

@Composable
private fun EditHabitDialog(habit: HabitEntity, onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var title by rememberSaveable(habit.id) { mutableStateOf(habit.title) }
    var category by rememberSaveable(habit.id) { mutableStateOf(habit.category) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Изменить привычку") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(value = title, onValueChange = { title = it.take(60) }, label = { Text("Название") }, singleLine = true)
            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(Categories) { item -> FilterChip(selected = category == item, onClick = { category = item }, label = { Text(item, fontSize = 11.sp) }) }
            }
        } },
        confirmButton = { Button(onClick = { onSave(title, category) }, enabled = title.isNotBlank()) { Text("Сохранить") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } })
}
