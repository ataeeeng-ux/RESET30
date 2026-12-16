package com.reset30.app

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "tasks")
data class TaskE(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val note: String = "",
    val dateKey: String,
    val priority: Int = 1,
    val done: Boolean = false
)

@Entity(tableName = "habits")
data class HabitE(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val note: String = ""
)

@Entity(tableName = "habit_logs", primaryKeys = ["habitId", "dateKey"])
data class HabitLogE(
    val habitId: Long,
    val dateKey: String,
    val done: Boolean
)

@Entity(tableName = "trades")
data class TradeE(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateKey: String,
    val time: String,
    val type: String,
    val entryPrice: Double? = null,
    val exitPrice: Double? = null,
    val slUsd: Double = 0.0,
    val tpUsd: Double = 0.0,
    val lot: Double = 0.0,
    val resultUsd: Double = 0.0,
    val reason: String = "",
    val emotion: String = "",
    val rulesOk: Boolean = true
)

@Entity(tableName = "moods")
data class MoodE(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateKey: String,
    val time: String,
    val level: Int,
    val cause: String = "",
    val reaction: String = "",
    val better: String = "",
    val success: Int = 3,
    val note: String = ""
)

@Dao
interface AppDao {
    @Query("SELECT * FROM tasks ORDER BY done, priority DESC, id")
    fun tasks(): Flow<List<TaskE>>

    @Insert
    suspend fun insertTask(t: TaskE): Long

    @Update
    suspend fun updateTask(t: TaskE)

    @Delete
    suspend fun deleteTask(t: TaskE)

    @Query("SELECT * FROM habits ORDER BY id")
    fun habits(): Flow<List<HabitE>>

    @Insert
    suspend fun insertHabit(h: HabitE): Long

    @Update
    suspend fun updateHabit(h: HabitE)

    @Delete
    suspend fun deleteHabit(h: HabitE)

    @Query("DELETE FROM habit_logs WHERE habitId = :id")
    suspend fun deleteHabitLogs(id: Long)

    @Query("SELECT * FROM habit_logs")
    fun habitLogs(): Flow<List<HabitLogE>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setLog(l: HabitLogE)

    @Query("SELECT * FROM trades ORDER BY dateKey DESC, time DESC")
    fun trades(): Flow<List<TradeE>>

    @Insert
    suspend fun insertTrade(t: TradeE): Long

    @Delete
    suspend fun deleteTrade(t: TradeE)

    @Query("SELECT * FROM moods ORDER BY dateKey DESC, time DESC")
    fun moods(): Flow<List<MoodE>>

    @Insert
    suspend fun insertMood(m: MoodE): Long

    @Delete
    suspend fun deleteMood(m: MoodE)
}

@Database(
    entities = [TaskE::class, HabitE::class, HabitLogE::class, TradeE::class, MoodE::class],
    version = 1,
    exportSchema = false
)
abstract class AppDb : RoomDatabase() {
    abstract fun dao(): AppDao

    companion object {
        @Volatile
        private var instance: AppDb? = null

        fun get(ctx: Context): AppDb {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(ctx.applicationContext, AppDb::class.java, "reset30.db")
                    .build()
                    .also { instance = it }
            }
        }
    }
}
