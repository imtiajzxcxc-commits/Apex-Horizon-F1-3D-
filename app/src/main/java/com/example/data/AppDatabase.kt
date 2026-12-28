package com.example.data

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

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val userId: String,
    val displayName: String,
    val providerLabel: String,
    val coins: Int,
    val xp: Int,
    val wins: Int,
    val podiums: Int,
    val racesCompleted: Int,
    val highestUnlockedLevel: Int,
    val selectedCarId: String,
    val unlockedCarIdsCsv: String,
    val bestLapOverallMs: Long?,
    val graphicsQuality: String,
    val soundEnabled: Boolean,
    val cameraMode: String
)

@Entity(tableName = "car_configs")
data class CarConfigEntity(
    @PrimaryKey val carId: String,
    val bodyColor: Long,
    val accentColor: Long,
    val wingColor: Long,
    val rimColor: Long,
    val finishStyle: String,
    val trailStyle: String,
    val driverNumber: Int,
    val powerLevel: Int,
    val aeroLevel: Int,
    val ersLevel: Int,
    val tireCompound: String,
    val ownedTiresCsv: String
)

@Entity(tableName = "level_records")
data class LevelRecordEntity(
    @PrimaryKey val levelNumber: Int,
    val stars: Int,
    val bestTimeMs: Long,
    val bestLapMs: Long,
    val completedCount: Int
)

@Entity(tableName = "control_layouts")
data class ControlLayoutEntity(
    @PrimaryKey val buttonId: String,
    val xFraction: Float,
    val yFraction: Float,
    val scale: Float,
    val opacity: Float
)

@Entity(tableName = "pending_sync_queue")
data class SyncQueueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val eventType: String,
    val payloadJson: String,
    val createdAtMs: Long
)

@Dao
interface ApexDao {
    @Query("SELECT * FROM player_profile WHERE id = 1")
    fun observeProfile(): Flow<PlayerProfileEntity?>

    @Query("SELECT * FROM player_profile WHERE id = 1")
    suspend fun getProfileOnce(): PlayerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: PlayerProfileEntity)

    @Query("SELECT * FROM car_configs")
    fun observeCarConfigs(): Flow<List<CarConfigEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCarConfig(config: CarConfigEntity)

    @Query("SELECT * FROM level_records")
    fun observeLevelRecords(): Flow<List<LevelRecordEntity>>

    @Query("SELECT * FROM level_records WHERE levelNumber = :level")
    suspend fun getLevelRecord(level: Int): LevelRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLevelRecord(record: LevelRecordEntity)

    @Query("SELECT * FROM control_layouts")
    fun observeControlLayouts(): Flow<List<ControlLayoutEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertControlLayouts(items: List<ControlLayoutEntity>)

    @Query("DELETE FROM control_layouts")
    suspend fun clearControlLayouts()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueueSyncEvent(event: SyncQueueEntity)

    @Query("SELECT COUNT(*) FROM pending_sync_queue")
    fun observePendingSyncCount(): Flow<Int>

    @Query("DELETE FROM pending_sync_queue")
    suspend fun clearSyncQueue()

    @Query("DELETE FROM level_records")
    suspend fun clearLevelRecords()

    @Query("DELETE FROM car_configs")
    suspend fun clearCarConfigs()
}

@Database(
    entities = [
        PlayerProfileEntity::class,
        CarConfigEntity::class,
        LevelRecordEntity::class,
        ControlLayoutEntity::class,
        SyncQueueEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ApexDatabase : RoomDatabase() {
    abstract fun dao(): ApexDao

    companion object {
        @Volatile
        private var INSTANCE: ApexDatabase? = null

        fun getInstance(context: Context): ApexDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ApexDatabase::class.java,
                    "apex_horizon_f1.db"
                ).build().also { INSTANCE = it }
            }
    }
}
