package com.lifequest.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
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

@Dao
interface QuestDao {
    @Query("SELECT * FROM quests ORDER BY completedAt IS NOT NULL, createdAt DESC")
    fun observeQuests(): Flow<List<QuestEntity>>

    @Query("SELECT * FROM player_profile WHERE id = 1")
    fun observePlayer(): Flow<PlayerProfileEntity?>

    @Query("SELECT * FROM quests WHERE id = :id LIMIT 1")
    suspend fun getQuest(id: Long): QuestEntity?

    @Query("SELECT * FROM player_profile WHERE id = 1 LIMIT 1")
    suspend fun getPlayer(): PlayerProfileEntity?

    @Query("SELECT COUNT(*) FROM quests")
    suspend fun questCount(): Int

    @Insert
    suspend fun insertQuest(quest: QuestEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun savePlayer(player: PlayerProfileEntity)

    @Query("UPDATE quests SET completedAt = :completedAt WHERE id = :id AND completedAt IS NULL")
    suspend fun markQuestComplete(id: Long, completedAt: Long): Int

    @Query("DELETE FROM quests WHERE id = :id")
    suspend fun deleteQuest(id: Long): Int
}

@Database(entities = [QuestEntity::class, PlayerProfileEntity::class], version = 1, exportSchema = true)
abstract class LifeQuestDatabase : RoomDatabase() {
    abstract fun questDao(): QuestDao

    companion object {
        @Volatile private var INSTANCE: LifeQuestDatabase? = null

        fun getInstance(context: Context): LifeQuestDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                context.applicationContext,
                LifeQuestDatabase::class.java,
                "lifequest.db"
            ).build().also { INSTANCE = it }
        }
    }
}
