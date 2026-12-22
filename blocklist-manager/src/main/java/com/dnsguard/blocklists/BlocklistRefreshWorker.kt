package com.dnsguard.blocklists

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.dnsguard.core.database.DnsGuardDatabase

/**
 * Battery-conscious periodic blocklist refresh worker.
 * Uses HTTPS-only fetching, 15 MB cap, and BlocklistIntelligence analysis.
 */
class BlocklistRefreshWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val db = DnsGuardDatabase.getInstance(applicationContext)
        val downloader = BlocklistDownloader()
        val enabled = db.blocklistDao().getEnabled()
        if (enabled.isEmpty()) return Result.success()

        var anyFailed = false
        for (list in enabled) {
            val result = downloader.fetchAndParse(list.url)
            if (result.error == null) {
                db.blocklistDao().replaceDomains(list.id, result.domains, System.currentTimeMillis())
            } else {
                anyFailed = true
                db.blocklistDao().updateMetadata(list.id, list.domainCount, System.currentTimeMillis(), result.error)
            }
        }
        return if (anyFailed) Result.retry() else Result.success()
    }
}
