package com.example.shalatku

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

@Entity(tableName = "prayer_log")
data class PrayerLogEntry(
    @PrimaryKey val id: Int,
    val prayerName: String,
    val date: String,
    val isDone: Boolean
)

@Entity(tableName = "tasbih_history")
data class TasbihRoundHistory(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val roundSize: Int,
    val completedAt: String
)

@Dao
interface PrayerLogDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: PrayerLogEntry)

    @Query("SELECT * FROM prayer_log WHERE date = :date")
    fun observeByDate(date: String): Flow<List<PrayerLogEntry>>

    @Query("DELETE FROM prayer_log WHERE date = :date")
    suspend fun clearDate(date: String)
}

@Dao
interface TasbihHistoryDao {
    @Insert
    suspend fun insertRound(round: TasbihRoundHistory)

    @Query("SELECT * FROM tasbih_history ORDER BY id DESC LIMIT 5")
    fun observeLastFive(): Flow<List<TasbihRoundHistory>>
}

@Database(
    entities = [PrayerLogEntry::class, TasbihRoundHistory::class],
    version = 2,
    exportSchema = false
)
abstract class SalatKuDatabase : RoomDatabase() {
    abstract fun prayerLogDao(): PrayerLogDao
    abstract fun tasbihHistoryDao(): TasbihHistoryDao
}

object DatabaseProvider {
    @Volatile private var INSTANCE: SalatKuDatabase? = null

    fun getDatabase(context: Context): SalatKuDatabase =
        INSTANCE ?: synchronized(this) {
            Room.databaseBuilder(
                context.applicationContext,
                SalatKuDatabase::class.java,
                "salatku-db"
            )
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
                .also { INSTANCE = it }
        }
}