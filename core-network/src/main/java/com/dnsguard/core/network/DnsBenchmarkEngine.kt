package com.dnsguard.core.network

import com.dnsguard.core.BenchmarkResult
import com.dnsguard.core.DnsProtocol
import com.dnsguard.core.DnsProvider

/**
 * Benchmarks DoH providers by issuing repeated minimal RFC 8484 probe queries
 * and measuring latency + success rate.
 */
class DnsBenchmarkEngine(private val dohClient: DohClient = DohClient()) {

    suspend fun runBenchmark(
        providers: List<DnsProvider>,
        rounds: Int = 3
    ): List<BenchmarkResult> {
        val safeRounds = rounds.coerceIn(1, 5)
        return providers.map { provider ->
            if (provider.protocol != DnsProtocol.DOH) {
                BenchmarkResult(
                    providerId = provider.id,
                    providerName = provider.name,
                    protocol = provider.protocol,
                    avgLatencyMs = null,
                    minLatencyMs = null,
                    successRatePercent = 0,
                    error = "DoT hostname reference is not probed via RFC 8484 DoH."
                )
            } else {
                val latencies = mutableListOf<Long>()
                var lastErr: String? = null
                repeat(safeRounds) {
                    val res = dohClient.testProvider(provider)
                    if (res.responseBytes != null) {
                        latencies.add(res.latencyMs)
                    } else {
                        lastErr = res.error
                    }
                }
                val rate = (latencies.size * 100) / safeRounds
                BenchmarkResult(
                    providerId = provider.id,
                    providerName = provider.name,
                    protocol = provider.protocol,
                    avgLatencyMs = if (latencies.isNotEmpty()) latencies.average().toLong() else null,
                    minLatencyMs = latencies.minOrNull(),
                    successRatePercent = rate,
                    error = if (latencies.isEmpty()) lastErr else null
                )
            }
        }.sortedBy { it.avgLatencyMs ?: Long.MAX_VALUE }
    }
}
