package com.dnsguard.core.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "blocklists")
data class BlocklistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val url: String,
    val description: String,
    val license: String,
    val attribution: String,
    val enabled: Boolean,
    val domainCount: Int,
    val lastUpdatedEpochMs: Long?,
    val lastError: String?,
    val isBuiltIn: Boolean
)

@Entity(
    tableName = "blocklist_domains",
    primaryKeys = ["blocklistId", "domain"],
    indices = [Index(value = ["domain"])]
)
data class BlocklistDomainEntity(
    val blocklistId: String,
    val domain: String
)

@Entity(
    tableName = "domain_rules",
    indices = [Index(value = ["domain", "type"], unique = true)]
)
data class DomainRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val domain: String,
    val type: String, // "WHITELIST" or "BLACKLIST"
    val note: String,
    val source: String,
    val createdAtEpochMs: Long
)

@Entity(
    tableName = "dns_events",
    indices = [Index(value = ["timestampEpochMs"]), Index(value = ["domain"])]
)
data class DnsEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val domain: String,
    val queryType: String,
    val decision: String,
    val isBlocked: Boolean,
    val reason: String,
    val sourceName: String?,
    val latencyMs: Long,
    val timestampEpochMs: Long
)
