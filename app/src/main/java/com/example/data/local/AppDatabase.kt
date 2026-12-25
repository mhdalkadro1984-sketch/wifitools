package com.example.data.local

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

@Entity(tableName = "speed_test_history")
data class SpeedTestRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val downloadMbps: Double,
    val uploadMbps: Double,
    val pingMs: Double,
    val jitterMs: Double,
    val networkLabel: String
)

@Entity(tableName = "device_aliases")
data class DeviceAliasEntity(
    @PrimaryKey val ip: String,
    val alias: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_routers")
data class SavedRouterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val brandId: String,
    val label: String,
    val gatewayIp: String,
    val adminUsername: String,
    val note: String = "",
    val savedAt: Long = System.currentTimeMillis()
)

@Dao
interface SpeedTestDao {
    @Query("SELECT * FROM speed_test_history ORDER BY timestamp DESC LIMIT 50")
    fun observeHistory(): Flow<List<SpeedTestRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: SpeedTestRecord)

    @Query("DELETE FROM speed_test_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM speed_test_history")
    suspend fun clearAll()
}

@Dao
interface DeviceAliasDao {
    @Query("SELECT * FROM device_aliases")
    fun observeAliases(): Flow<List<DeviceAliasEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlias(entity: DeviceAliasEntity)

    @Query("DELETE FROM device_aliases WHERE ip = :ip")
    suspend fun deleteAlias(ip: String)
}

@Dao
interface SavedRouterDao {
    @Query("SELECT * FROM saved_routers ORDER BY savedAt DESC")
    fun observeSavedRouters(): Flow<List<SavedRouterEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SavedRouterEntity)

    @Query("DELETE FROM saved_routers WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Database(
    entities = [SpeedTestRecord::class, DeviceAliasEntity::class, SavedRouterEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun speedTestDao(): SpeedTestDao
    abstract fun deviceAliasDao(): DeviceAliasDao
    abstract fun savedRouterDao(): SavedRouterDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "nettools_mk.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
