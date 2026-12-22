package com.dnsguard.core.network

import com.dnsguard.core.DomainNormalizer
import com.dnsguard.core.RdapInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Public HTTPS RDAP client (rdap.org) with clear source attribution and rate-limit handling.
 * Does not fabricate registration details or expose private PII.
 */
class RdapLookupClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    suspend fun lookup(rawDomain: String): RdapInfo = withContext(Dispatchers.IO) {
        val domain = DomainNormalizer.normalize(rawDomain)
            ?: return@withContext RdapInfo(rawDomain, null, emptyList(), emptyList(), null, null, error = "Invalid domain name.")

        val url = "https://rdap.org/domain/$domain"
        val req = Request.Builder().url(url).header("Accept", "application/rdap+json").build()

        try {
            client.newCall(req).execute().use { resp ->
                if (resp.code == 429) {
                    return@withContext RdapInfo(domain, null, emptyList(), emptyList(), null, null,
                        error = "RDAP rate limit reached. Try again later.")
                }
                if (!resp.isSuccessful) {
                    return@withContext RdapInfo(domain, null, emptyList(), emptyList(), null, null,
                        error = "Registration record unavailable (HTTP ${resp.code}).")
                }
                val body = resp.body?.string().orEmpty()
                val nameservers = Regex("\"ldhName\"\\s*:\\s*\"([^\"]+)\"")
                    .findAll(body).map { it.groupValues[1] }.distinct().toList()
                val statuses = Regex("\"status\"\\s*:\\s*\\[([^\\]]+)\\]")
                    .find(body)?.groupValues?.get(1)
                    ?.let { Regex("\"([^\"]+)\"").findAll(it).map { m -> m.groupValues[1] }.toList() }
                    .orEmpty()

                RdapInfo(
                    domain = domain,
                    registrar = null,
                    status = statuses,
                    nameservers = nameservers,
                    registeredDate = Regex("\"eventAction\"\\s*:\\s*\"registration\"[^}]*\"eventDate\"\\s*:\\s*\"([^\"]+)\"")
                        .find(body)?.groupValues?.get(1),
                    expirationDate = Regex("\"eventAction\"\\s*:\\s*\"expiration\"[^}]*\"eventDate\"\\s*:\\s*\"([^\"]+)\"")
                        .find(body)?.groupValues?.get(1),
                    note = "Private contact fields are omitted. Some TLDs restrict public RDAP data."
                )
            }
        } catch (e: IOException) {
            RdapInfo(domain, null, emptyList(), emptyList(), null, null, error = e.message ?: "RDAP lookup failed.")
        }
    }
}
