package com.dnsguard.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.system.OsConstants
import androidx.core.app.NotificationCompat
import com.dnsguard.core.BlockResponseMode
import com.dnsguard.core.DefaultCatalog
import com.dnsguard.core.DnsActivityRecord
import com.dnsguard.core.DnsProtocol
import com.dnsguard.core.ProtectionState
import com.dnsguard.core.RuleType
import com.dnsguard.core.database.DnsGuardDatabase
import com.dnsguard.core.network.DohClient
import com.dnsguard.core.preferences.SettingsRepository
import com.dnsguard.core.preferences.UserSettings
import com.dnsguard.dns.DnsCache
import com.dnsguard.dns.DnsPacketCodec
import com.dnsguard.dns.DomainFilterEngine
import com.dnsguard.statistics.StatisticsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * DNS-only local VpnService.
 *
 * Adds ONLY /32 (IPv4) and /128 (IPv6) host routes for the virtual DNS servers so
 * non-DNS user traffic bypasses the TUN interface entirely and never breaks.
 */
class DnsGuardVpnService : VpnService() {

    companion object {
        const val ACTION_START = "com.dnsguard.action.START_VPN"
        const val ACTION_STOP = "com.dnsguard.action.STOP_VPN"
        const val ACTION_RELOAD_RULES = "com.dnsguard.action.RELOAD_RULES"

        private const val CHANNEL_ID = "dnsguard_protection"
        private const val NOTIFICATION_ID = 1001

        private const val TUN_IPV4_CLIENT = "10.255.255.1"
        private const val TUN_IPV4_DNS = "10.255.255.2"
        private const val TUN_IPV6_CLIENT = "fd00:1::1"
        private const val TUN_IPV6_DNS = "fd00:1::2"
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var tunInterface: ParcelFileDescriptor? = null
    private var packetLoopJob: Job? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    private lateinit var db: DnsGuardDatabase
    private lateinit var settingsRepo: SettingsRepository
    private lateinit var statsRepo: StatisticsRepository
    private val filterEngine = DomainFilterEngine()
    private val dnsCache = DnsCache()

    private var activeSettings: UserSettings = UserSettings()
    private var dohClient: DohClient? = null

    override fun onCreate() {
        super.onCreate()
        db = DnsGuardDatabase.getInstance(this)
        settingsRepo = SettingsRepository(this)
        statsRepo = StatisticsRepository(db.dnsEventDao())
        createNotificationChannel()
        registerNetworkCallback()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopProtection()
                return START_NOT_STICKY
            }
            ACTION_RELOAD_RULES -> {
                serviceScope.launch { reloadFilterRules() }
                return START_STICKY
            }
            else -> {
                startProtection()
                return START_STICKY
            }
        }
    }

    private fun startProtection() {
        DnsGuardVpnState.updateState(ProtectionState.CONNECTING)
        startForegroundCompat(buildNotification("Connecting DNS protection…"))

        serviceScope.launch {
            try {
                activeSettings = settingsRepo.settings.first()
                if (!hasActiveNetwork()) {
                    DnsGuardVpnState.updateState(
                        ProtectionState.NETWORK_UNAVAILABLE,
                        "No active internet connection detected."
                    )
                    updateNotification("Waiting for network…")
                    return@launch
                }

                reloadFilterRules()
                dnsCache.clear()
                dohClient = DohClient(
                    timeoutSeconds = activeSettings.connectionTimeoutSeconds.toLong(),
                    protectSocket = { socket -> protect(socket) }
                )

                establishTunInterface(activeSettings)
                settingsRepo.recordActivation(System.currentTimeMillis())
                DnsGuardVpnState.updateState(ProtectionState.PROTECTED)
                updateNotification("Protection active — DNS-only filter")
                startPacketLoop()
            } catch (e: Exception) {
                DnsGuardVpnState.updateState(
                    ProtectionState.ERROR,
                    e.message ?: "Failed to establish local DNS VPN"
                )
                stopSelf()
            }
        }
    }

    private fun establishTunInterface(settings: UserSettings) {
        tunInterface?.close()

        val builder = Builder()
            .setSession("DNS Guard")
            .setMtu(1500)
            .addAddress(TUN_IPV4_CLIENT, 32)
            .addDnsServer(TUN_IPV4_DNS)
            .addRoute(TUN_IPV4_DNS, 32)
            .allowFamily(OsConstants.AF_INET)
            .setBlocking(true)

        if (settings.ipv6Enabled) {
            builder
                .addAddress(TUN_IPV6_CLIENT, 128)
                .addDnsServer(TUN_IPV6_DNS)
                .addRoute(TUN_IPV6_DNS, 128)
                .allowFamily(OsConstants.AF_INET6)
        }

        // Prevent self-interception & honor user app exclusions
        runCatching { builder.addDisallowedApplication(packageName) }
        settings.excludedPackages.forEach { pkg ->
            runCatching { builder.addDisallowedApplication(pkg) }
        }

        tunInterface = builder.establish()
            ?: throw IllegalStateException("Android denied VPN interface creation.")
    }

    private fun startPacketLoop() {
        packetLoopJob?.cancel()
        val pfd = tunInterface ?: return

        packetLoopJob = serviceScope.launch {
            val input = FileInputStream(pfd.fileDescriptor)
            val output = FileOutputStream(pfd.fileDescriptor)
            val buffer = ByteArray(32767)

            val allProviders = DefaultCatalog.defaultProviders + activeSettings.customProviders
            val provider = allProviders.firstOrNull { it.id == activeSettings.activeProviderId }
                ?: DefaultCatalog.defaultProviders.first()

            val dohEndpoint = if (provider.protocol == DnsProtocol.DOH) {
                provider.endpoint
            } else {
                DefaultCatalog.defaultProviders.first().endpoint
            }

            while (isActive) {
                val readLen = try {
                    input.read(buffer)
                } catch (_: Exception) {
                    break
                }
                if (readLen <= 0) continue

                val request = DnsPacketCodec.parseUdpDnsRequest(buffer, readLen) ?: continue
                val decision = filterEngine.evaluate(request.qname)

                if (decision.isBlocked) {
                    val dnsResp = DnsPacketCodec.buildBlockedDnsPayload(
                        request,
                        activeSettings.blockResponseMode
                    )
                    val ipResp = DnsPacketCodec.wrapDnsResponseInIpUdp(request, dnsResp)
                    runCatching { synchronized(output) { output.write(ipResp) } }
                    statsRepo.recordEvent(
                        DnsActivityRecord(
                            domain = decision.normalizedDomain,
                            queryType = request.qtypeLabel,
                            decision = decision.type,
                            reason = decision.reason,
                            sourceName = decision.sourceName,
                            latencyMs = 0L,
                            timestampEpochMs = System.currentTimeMillis()
                        ),
                        isBlocked = true
                    )
                } else {
                    val cached = if (activeSettings.cacheEnabled) {
                        dnsCache.get(request.cacheKey, request.dnsPayload[0], request.dnsPayload[1])
                    } else null

                    if (cached != null) {
                        val ipResp = DnsPacketCodec.wrapDnsResponseInIpUdp(request, cached)
                        runCatching { synchronized(output) { output.write(ipResp) } }
                        statsRepo.recordEvent(
                            DnsActivityRecord(
                                domain = decision.normalizedDomain,
                                queryType = request.qtypeLabel,
                                decision = decision.type,
                                reason = "${decision.reason} (cached)",
                                sourceName = decision.sourceName,
                                latencyMs = 0L,
                                timestampEpochMs = System.currentTimeMillis()
                            ),
                            isBlocked = false
                        )
                    } else {
                        launch {
                            val result = dohClient?.query(dohEndpoint, request.dnsPayload)
                            val respBytes = result?.responseBytes
                            if (respBytes != null) {
                                if (activeSettings.cacheEnabled) {
                                    dnsCache.put(request.cacheKey, respBytes)
                                }
                                DnsGuardVpnState.updateLatency(result.latencyMs)
                                val ipResp = DnsPacketCodec.wrapDnsResponseInIpUdp(request, respBytes)
                                runCatching { synchronized(output) { output.write(ipResp) } }
                                statsRepo.recordEvent(
                                    DnsActivityRecord(
                                        domain = decision.normalizedDomain,
                                        queryType = request.qtypeLabel,
                                        decision = decision.type,
                                        reason = decision.reason,
                                        sourceName = provider.name,
                                        latencyMs = result.latencyMs,
                                        timestampEpochMs = System.currentTimeMillis()
                                    ),
                                    isBlocked = false
                                )
                            } else {
                                DnsGuardVpnState.updateState(
                                    ProtectionState.DNS_PROVIDER_UNAVAILABLE,
                                    result?.error ?: "Upstream DNS timeout"
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private suspend fun reloadFilterRules() {
        val rules = db.domainRuleDao().getAll()
        val whitelist = rules
            .filter { it.type == RuleType.WHITELIST.name }
            .associate { it.domain to it.source }
        val blacklist = rules
            .filter { it.type == RuleType.BLACKLIST.name }
            .associate { it.domain to it.source }

        val blocklistRows = db.blocklistDao().getAllActiveDomainsWithSource()
        val blocklistMap = HashMap<String, String>(blocklistRows.size)
        for (row in blocklistRows) {
            blocklistMap.putIfAbsent(row.domain, row.blocklistName)
        }
        filterEngine.updateSnapshot(whitelist, blacklist, blocklistMap)
    }

    private fun stopProtection() {
        packetLoopJob?.cancel()
        packetLoopJob = null
        runCatching { tunInterface?.close() }
        tunInterface = null
        DnsGuardVpnState.updateState(ProtectionState.DISCONNECTED)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onRevoke() {
        stopProtection()
        super.onRevoke()
    }

    override fun onDestroy() {
        networkCallback?.let { cb ->
            val cm = getSystemService(ConnectivityManager::class.java)
            runCatching { cm?.unregisterNetworkCallback(cb) }
        }
        runCatching { tunInterface?.close() }
        serviceScope.cancel()
        DnsGuardVpnState.updateState(ProtectionState.DISCONNECTED)
        super.onDestroy()
    }

    private fun hasActiveNetwork(): Boolean {
        val cm = getSystemService(ConnectivityManager::class.java) ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun registerNetworkCallback() {
        val cm = getSystemService(ConnectivityManager::class.java) ?: return
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        networkCallback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                if (DnsGuardVpnState.state.value == ProtectionState.NETWORK_UNAVAILABLE ||
                    DnsGuardVpnState.state.value == ProtectionState.DNS_PROVIDER_UNAVAILABLE
                ) {
                    DnsGuardVpnState.updateState(ProtectionState.PROTECTED)
                    updateNotification("Protection active — DNS-only filter")
                }
            }

            override fun onLost(network: Network) {
                if (!hasActiveNetwork() && tunInterface != null) {
                    DnsGuardVpnState.updateState(
                        ProtectionState.NETWORK_UNAVAILABLE,
                        "Connection lost."
                    )
                    updateNotification("Waiting for network…")
                }
            }
        }
        runCatching { cm.registerNetworkCallback(request, networkCallback!!) }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "DNS Protection Status",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Persistent status while DNS Guard filtering is active."
            }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(text: String): Notification {
        val stopIntent = Intent(this, DnsGuardVpnService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("DNS Guard")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setOngoing(true)
            .setSilent(true)
            .addAction(0, "Turn Off", stopPendingIntent)
            .build()
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(text: String) {
        getSystemService(NotificationManager::class.java)?.notify(
            NOTIFICATION_ID,
            buildNotification(text)
        )
    }
}
