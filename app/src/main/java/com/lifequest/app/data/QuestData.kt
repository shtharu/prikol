package com.lifequest.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "quests")
data class QuestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String,
    val xp: Int,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null
)

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val totalXp: Int = 0,
    val streak: Int = 0,
    val lastActiveDate: String = ""
)

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String,
    val xp: Int,
    val createdAt: Long = System.currentTimeMillis(),
    val streak: Int = 0,
    val lastCompletedDate: String? = null,
    val isArchived: Boolean = false
)

@Entity(
    tableName = "habit_checkins",
    indices = [Index(value = ["habitId", "date"], unique = true)]
)
data class HabitCheckInEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long,
    val date: String,
    val xpAwarded: Int
)

@Dao
interface QuestDao {
    @Query("SELECT * FROM quests ORDER BY completedAt IS NOT NULL, createdAt DESC")
    fun observeQuests(): Flow<List<QuestEntity>>

    @Query("SELECT * FROM player_profile WHERE id = 1")
    fun observePlayer(): Flow<PlayerProfileEntity?>

    @Query("SELECT * FROM habits WHERE isArchived = 0 ORDER BY createdAt DESC")
    fun observeHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits WHERE isArchived = 1 ORDER BY createdAt DESC")
    fun observeArchivedHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM quests WHERE id = :id LIMIT 1")
    suspend fun getQuest(id: Long): QuestEntity?

    @Query("SELECT * FROM habits WHERE id = :id LIMIT 1")
    suspend fun getHabit(id: Long): HabitEntity?

    @Query("UPDATE habits SET isArchived = 0 WHERE id = :id AND isArchived = 1")
    suspend fun unarchiveHabit(id: Long): Int

    @Query("SELECT * FROM player_profile WHERE id = 1 LIMIT 1")
    suspend fun getPlayer(): PlayerProfileEntity?

    @Query("SELECT COUNT(*) FROM quests")
    suspend fun questCount(): Int

    @Query("SELECT * FROM quests")
    suspend fun getAllQuests(): List<QuestEntity>

    @Query("SELECT * FROM habits")
    suspend fun getAllHabits(): List<HabitEntity>

    @Query("SELECT * FROM habit_checkins")
    suspend fun getAllHabitCheckIns(): List<HabitCheckInEntity>

    @Query("SELECT * FROM habit_checkins ORDER BY date DESC, id DESC")
    fun observeHabitCheckIns(): Flow<List<HabitCheckInEntity>>

    @Query("DELETE FROM quests")
    suspend fun clearQuests()

    @Query("DELETE FROM habits")
    suspend fun clearHabits()

    @Query("DELETE FROM habit_checkins")
    suspend fun clearHabitCheckIns()

    @Query("DELETE FROM player_profile")
    suspend fun clearPlayer()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuests(quests: List<QuestEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabits(habits: List<HabitEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabitCheckIns(checkIns: List<HabitCheckInEntity>)

    @Insert
    suspend fun insertQuest(quest: QuestEntity)

    @Insert
    suspend fun insertHabit(habit: HabitEntity)

    @androidx.room.Update
    suspend fun updateHabit(habit: HabitEntity): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertHabitCheckIn(checkIn: HabitCheckInEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun savePlayer(player: PlayerProfileEntity)

    @androidx.room.Update
    suspend fun updateQuest(quest: QuestEntity): Int

    @Query("UPDATE quests SET completedAt = :completedAt WHERE id = :id AND completedAt IS NULL")
    suspend fun markQuestComplete(id: Long, completedAt: Long): Int

    @Query("UPDATE habits SET streak = :streak, lastCompletedDate = :date WHERE id = :id AND isArchived = 0")
    suspend fun updateHabitProgress(id: Long, streak: Int, date: String): Int

    @Query("DELETE FROM quests WHERE id = :id")
    suspend fun deleteQuest(id: Long): Int

    @Query("DELETE FROM habit_checkins WHERE habitId = :id")
    suspend fun deleteHabitCheckIns(id: Long): Int

    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun deleteHabit(id: Long): Int
}

@Database(
    entities = [QuestEntity::class, PlayerProfileEntity::class, HabitEntity::class, HabitCheckInEntity::class],
    version = 2,
    exportSchema = true
)
abstract class LifeQuestDatabase : RoomDatabase() {
    abstract fun questDao(): QuestDao

    companion object {
        @Volatile private var INSTANCE: LifeQuestDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS habits (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        category TEXT NOT NULL,
                        xp INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL,
                        streak INTEGER NOT NULL,
                        lastCompletedDate TEXT,
                        isArchived INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS habit_checkins (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        habitId INTEGER NOT NULL,
                        date TEXT NOT NULL,
                        xpAwarded INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_habit_checkins_habitId_date ON habit_checkins(habitId, date)")
            }
        }

        fun getInstance(context: Context): LifeQuestDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                context.applicationContext,
                LifeQuestDatabase::class.java,
                "lifequest.db"
            ).addMigrations(MIGRATION_1_2).build().also { INSTANCE = it }
        }
    }
}
