package com.lifequest.app.data

import androidx.room.withTransaction
import org.json.JSONException
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeParseException

/** User-triggered JSON backup with validated, atomic restore. */
class BackupManager(private val database: LifeQuestDatabase) {
    private val dao = database.questDao()

    suspend fun exportJson(): String {
        val quests = dao.getAllQuests()
        val habits = dao.getAllHabits()
        val checkIns = dao.getAllHabitCheckIns()
        val player = dao.getPlayer() ?: PlayerProfileEntity()
        return JSONObject().apply {
            put("format", "lifequest-backup")
            put("version", 1)
            put("exportedAt", System.currentTimeMillis())
            put("player", JSONObject().apply {
                put("id", player.id); put("totalXp", player.totalXp)
                put("streak", player.streak); put("lastActiveDate", player.lastActiveDate)
            })
            put("quests", JSONArray().apply { quests.forEach { q -> put(JSONObject().apply {
                put("id", q.id); put("title", q.title); put("category", q.category)
                put("xp", q.xp); put("createdAt", q.createdAt)
                put("completedAt", q.completedAt ?: JSONObject.NULL)
            }) } })
            put("habits", JSONArray().apply { habits.forEach { h -> put(JSONObject().apply {
                put("id", h.id); put("title", h.title); put("category", h.category)
                put("xp", h.xp); put("createdAt", h.createdAt); put("streak", h.streak)
                put("lastCompletedDate", h.lastCompletedDate ?: JSONObject.NULL)
                put("isArchived", h.isArchived)
            }) } })
            put("checkIns", JSONArray().apply { checkIns.forEach { x -> put(JSONObject().apply {
                put("id", x.id); put("habitId", x.habitId); put("date", x.date)
                put("xpAwarded", x.xpAwarded)
            }) } })
        }.toString(2)
    }

    suspend fun importJson(json: String) {
        val snapshot = parseAndValidate(json)
        database.withTransaction {
            dao.clearHabitCheckIns()
            dao.clearQuests()
            dao.clearHabits()
            dao.clearPlayer()
            dao.savePlayer(snapshot.player)
            dao.insertQuests(snapshot.quests)
            dao.insertHabits(snapshot.habits)
            dao.insertHabitCheckIns(snapshot.checkIns)
        }
    }

    private fun parseAndValidate(json: String): Snapshot {
        require(json.length <= MAX_BACKUP_CHARS) { "Файл резервной копии слишком большой." }
        val root = try { JSONObject(json) } catch (_: JSONException) {
            throw IllegalArgumentException("Файл не является корректным JSON.")
        }
        require(root.optString("format") == "lifequest-backup") { "Это не резервная копия LifeQuest." }
        require(root.optInt("version", -1) == 1) { "Версия резервной копии не поддерживается." }

        val p = root.getJSONObject("player")
        val player = PlayerProfileEntity(
            id = p.getInt("id"), totalXp = p.getInt("totalXp"),
            streak = p.getInt("streak"), lastActiveDate = p.getString("lastActiveDate")
        )
        require(player.id == 1 && player.totalXp >= 0 && player.streak >= 0 &&
            (player.lastActiveDate.isEmpty() || isValidDate(player.lastActiveDate))) {
            "Некорректные данные профиля."
        }

        val quests = root.getJSONArray("quests").let { a -> (0 until a.length()).map { i ->
            val q = a.getJSONObject(i)
            QuestEntity(q.getLong("id"), q.getString("title"), q.getString("category"),
                q.getInt("xp"), q.getLong("createdAt"), q.optLongOrNull("completedAt"))
                .also { require(it.id > 0 && it.title.isNotBlank() && it.xp >= 0 && it.createdAt >= 0 &&
                    (it.completedAt == null || it.completedAt >= it.createdAt)) }
        } }
        val habits = root.getJSONArray("habits").let { a -> (0 until a.length()).map { i ->
            val h = a.getJSONObject(i)
            HabitEntity(h.getLong("id"), h.getString("title"), h.getString("category"),
                h.getInt("xp"), h.getLong("createdAt"), h.getInt("streak"),
                h.optStringOrNull("lastCompletedDate"), h.getBoolean("isArchived"))
                .also { require(it.id > 0 && it.title.isNotBlank() && it.xp >= 0 && it.streak >= 0 &&
                    it.createdAt >= 0 && (it.lastCompletedDate == null || isValidDate(it.lastCompletedDate))) }
        } }
        val habitIds = habits.map { it.id }.toSet()
        val checkIns = root.getJSONArray("checkIns").let { a -> (0 until a.length()).map { i ->
            val x = a.getJSONObject(i)
            HabitCheckInEntity(x.getLong("id"), x.getLong("habitId"),
                x.getString("date"), x.getInt("xpAwarded"))
                .also { require(it.id > 0 && it.habitId in habitIds &&
                    isValidDate(it.date) && it.xpAwarded >= 0) }
        } }
        require(quests.map { it.id }.distinct().size == quests.size) { "Повторяются ID заданий." }
        require(habits.map { it.id }.distinct().size == habits.size) { "Повторяются ID привычек." }
        require(checkIns.map { it.id }.distinct().size == checkIns.size) { "Повторяются ID отметок." }
        require(checkIns.map { it.habitId to it.date }.distinct().size == checkIns.size) {
            "Повторяется отметка привычки за день."
        }
        return Snapshot(player, quests, habits, checkIns)
    }

    private fun isValidDate(value: String): Boolean = try {\n        LocalDate.parse(value)\n        true\n    } catch (_: DateTimeParseException) {\n        false\n    }\n\n    private fun JSONObject.optLongOrNull(key: String): Long? =
        if (!has(key) || isNull(key)) null else getLong(key)
    private fun JSONObject.optStringOrNull(key: String): String? =
        if (!has(key) || isNull(key)) null else getString(key)

    private data class Snapshot(
        val player: PlayerProfileEntity,
        val quests: List<QuestEntity>,
        val habits: List<HabitEntity>,
        val checkIns: List<HabitCheckInEntity>
    )

    companion object { private const val MAX_BACKUP_CHARS = 10_000_000 }
}