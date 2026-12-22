package com.dnsguard.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface BlocklistDao {
    @Query("SELECT * FROM blocklists ORDER BY isBuiltIn DESC, name ASC")
    fun observeAll(): Flow<List<BlocklistEntity>>

    @Query("SELECT * FROM blocklists WHERE enabled = 1")
    suspend fun getEnabled(): List<BlocklistEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: BlocklistEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(items: List<BlocklistEntity>)

    @Query("UPDATE blocklists SET enabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: String, enabled: Boolean)

    @Query("DELETE FROM blocklists WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM blocklist_domains WHERE blocklistId = :blocklistId")
    suspend fun clearDomains(blocklistId: String)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDomains(items: List<BlocklistDomainEntity>)

    @Transaction
    suspend fun replaceDomains(blocklistId: String, domains: List<String>, updatedAtMs: Long) {
        clearDomains(blocklistId)
        domains.chunked(500).forEach { chunk ->
            insertDomains(chunk.map { BlocklistDomainEntity(blocklistId, it) })
        }
        updateMetadata(blocklistId, domains.size, updatedAtMs, null)
    }

    @Query("UPDATE blocklists SET domainCount = :count, lastUpdatedEpochMs = :updatedAt, lastError = :error WHERE id = :id")
    suspend fun updateMetadata(id: String, count: Int, updatedAt: Long, error: String?)

    @Query("""
        SELECT bd.blocklistId, bd.domain, b.name AS blocklistName
        FROM blocklist_domains bd
        INNER JOIN blocklists b ON b.id = bd.blocklistId
        WHERE b.enabled = 1
    """)
    suspend fun getAllActiveDomainsWithSource(): List<ActiveDomainRow>
}

data class ActiveDomainRow(
    val blocklistId: String,
    val domain: String,
    val blocklistName: String
)

@Dao
interface DomainRuleDao {
    @Query("SELECT * FROM domain_rules ORDER BY createdAtEpochMs DESC")
    fun observeAll(): Flow<List<DomainRuleEntity>>

    @Query("SELECT * FROM domain_rules")
    suspend fun getAll(): List<DomainRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rule: DomainRuleEntity): Long

    @Query("DELETE FROM domain_rules WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM domain_rules")
    suspend fun clearAll()
}

data class TopDomainCount(
    val domain: String,
    val hitCount: Int
)

@Dao
interface DnsEventDao {
    @Insert
    suspend fun insert(event: DnsEventEntity)

    @Query("SELECT * FROM dns_events ORDER BY timestampEpochMs DESC LIMIT :limit")
    fun observeRecent(limit: Int = 100): Flow<List<DnsEventEntity>>

    @Query("SELECT * FROM dns_events WHERE timestampEpochMs >= :sinceMs ORDER BY timestampEpochMs DESC LIMIT :limit")
    fun observeSince(sinceMs: Long, limit: Int = 200): Flow<List<DnsEventEntity>>

    @Query("SELECT COUNT(*) FROM dns_events WHERE isBlocked = 1 AND timestampEpochMs >= :sinceMs")
    fun observeBlockedCountSince(sinceMs: Long): Flow<Long>

    @Query("SELECT COUNT(*) FROM dns_events WHERE isBlocked = 0 AND timestampEpochMs >= :sinceMs")
    fun observeAllowedCountSince(sinceMs: Long): Flow<Long>

    @Query("""
        SELECT domain, COUNT(*) AS hitCount
        FROM dns_events
        WHERE isBlocked = 1 AND timestampEpochMs >= :sinceMs
        GROUP BY domain
        ORDER BY hitCount DESC
        LIMIT :limit
    """)
    fun observeTopBlocked(sinceMs: Long, limit: Int = 10): Flow<List<TopDomainCount>>

    @Query("DELETE FROM dns_events WHERE timestampEpochMs < :olderThanMs")
    suspend fun deleteOlderThan(olderThanMs: Long)

    @Query("DELETE FROM dns_events")
    suspend fun clearAll()
}
