package com.dnsguard.core.database

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "timeline_events",
    indices = [Index(value = ["timestampEpochMs"]), Index(value = ["eventType"])]
)
data class TimelineEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val eventType: String,
    val summary: String,
    val detail: String,
    val timestampEpochMs: Long
)

@Entity(tableName = "protection_profiles")
data class ProtectionProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val providerId: String,
    val blocklistIdsCsv: String,
    val categoriesCsv: String,
    val cacheEnabled: Boolean,
    val ipv6Enabled: Boolean,
    val isBuiltIn: Boolean
)

@Dao
interface TimelineDao {
    @Insert
    suspend fun insert(event: TimelineEventEntity)

    @Query("SELECT * FROM timeline_events ORDER BY timestampEpochMs DESC LIMIT :limit")
    fun observeRecent(limit: Int = 150): Flow<List<TimelineEventEntity>>

    @Query("DELETE FROM timeline_events")
    suspend fun clearAll()
}

@Dao
interface ProfileDao {
    @Query("SELECT * FROM protection_profiles ORDER BY isBuiltIn DESC, name ASC")
    fun observeAll(): Flow<List<ProtectionProfileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: ProtectionProfileEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(profiles: List<ProtectionProfileEntity>)

    @Query("DELETE FROM protection_profiles WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustom(id: String)
}
