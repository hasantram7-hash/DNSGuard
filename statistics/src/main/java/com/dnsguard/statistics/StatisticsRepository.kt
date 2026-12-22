package com.dnsguard.statistics

import com.dnsguard.core.DnsActivityRecord
import com.dnsguard.core.FilterDecisionType
import com.dnsguard.core.database.DnsEventDao
import com.dnsguard.core.database.DnsEventEntity
import com.dnsguard.core.database.TopDomainCount
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

enum class ActivityWindow(val label: String, val durationMs: Long) {
    DAY("24h", 24L * 60L * 60L * 1000L),
    WEEK("7d", 7L * 24L * 60L * 60L * 1000L),
    MONTH("30d", 30L * 24L * 60L * 60L * 1000L)
}

data class ActivitySummary(
    val blockedCount: Long = 0L,
    val allowedCount: Long = 0L,
    val topBlocked: List<TopDomainCount> = emptyList(),
    val recentEvents: List<DnsActivityRecord> = emptyList()
) {
    val totalCount: Long get() = blockedCount + allowedCount
    val blockRatePercent: Int
        get() = if (totalCount == 0L) 0 else ((blockedCount * 100L) / totalCount).toInt()
}

class StatisticsRepository(private val eventDao: DnsEventDao) {

    fun observeSummary(window: ActivityWindow): Flow<ActivitySummary> {
        val sinceMs = System.currentTimeMillis() - window.durationMs
        return combine(
            eventDao.observeBlockedCountSince(sinceMs),
            eventDao.observeAllowedCountSince(sinceMs),
            eventDao.observeTopBlocked(sinceMs, limit = 8),
            eventDao.observeSince(sinceMs, limit = 100)
        ) { blocked, allowed, top, events ->
            ActivitySummary(
                blockedCount = blocked,
                allowedCount = allowed,
                topBlocked = top,
                recentEvents = events.map { it.toModel() }
            )
        }
    }

    suspend fun recordEvent(record: DnsActivityRecord, isBlocked: Boolean) {
        eventDao.insert(
            DnsEventEntity(
                domain = record.domain,
                queryType = record.queryType,
                decision = record.decision.name,
                isBlocked = isBlocked,
                reason = record.reason,
                sourceName = record.sourceName,
                latencyMs = record.latencyMs,
                timestampEpochMs = record.timestampEpochMs
            )
        )
    }

    suspend fun pruneOlderThanDays(days: Int) {
        val cutoff = System.currentTimeMillis() - (days.toLong() * 24L * 60L * 60L * 1000L)
        eventDao.deleteOlderThan(cutoff)
    }

    suspend fun clearHistory() {
        eventDao.clearAll()
    }

    private fun DnsEventEntity.toModel() = DnsActivityRecord(
        id = id,
        domain = domain,
        queryType = queryType,
        decision = runCatching { FilterDecisionType.valueOf(decision) }
            .getOrDefault(if (isBlocked) FilterDecisionType.BLOCKED_BY_BLOCKLIST else FilterDecisionType.ALLOWED),
        reason = reason,
        sourceName = sourceName,
        latencyMs = latencyMs,
        timestampEpochMs = timestampEpochMs
    )
}
