package com.dnsguard.app

import android.content.Intent
import android.net.VpnService
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.dnsguard.feature.dashboard.GameModePreset
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.dnsguard.blocklists.BlocklistDownloader
import com.dnsguard.core.BlocklistSource
import com.dnsguard.core.DashboardSnapshot
import com.dnsguard.core.DefaultCatalog
import com.dnsguard.core.DomainRule
import com.dnsguard.core.ProtectionState
import com.dnsguard.core.RuleType
import com.dnsguard.core.database.BlocklistEntity
import com.dnsguard.core.database.DnsGuardDatabase
import com.dnsguard.core.database.DomainRuleEntity
import com.dnsguard.core.network.DohClient
import com.dnsguard.core.preferences.SettingsRepository
import com.dnsguard.feature.activity.ActivityScreen
import com.dnsguard.feature.blocklists.BlocklistsScreen
import com.dnsguard.feature.dashboard.DashboardScreen
import com.dnsguard.feature.dashboard.OnboardingScreen
import com.dnsguard.feature.dashboard.PrivacyDisclosureScreen
import com.dnsguard.feature.providers.ProvidersScreen
import com.dnsguard.feature.settings.AboutPrivacyScreen
import com.dnsguard.feature.settings.SettingsScreen
import com.dnsguard.statistics.ActivityWindow
import com.dnsguard.statistics.StatisticsRepository
import com.dnsguard.vpn.DnsGuardVpnService
import com.dnsguard.vpn.DnsGuardVpnState
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val vpnConsentLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            startVpnService()
        } else {
            DnsGuardVpnState.updateState(ProtectionState.PERMISSION_REQUIRED, "VPN permission was declined.")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val db = DnsGuardDatabase.getInstance(this)
        val settingsRepo = SettingsRepository(this)
        val statsRepo = StatisticsRepository(db.dnsEventDao())
        val dohClient = DohClient()
        val downloader = BlocklistDownloader()

        setContent {
            val scope = rememberCoroutineScope()
            val settings by settingsRepo.settings.collectAsStateWithLifecycle(initialValue = com.dnsguard.core.preferences.UserSettings())
            val vpnState by DnsGuardVpnState.state.collectAsStateWithLifecycle()
            val vpnError by DnsGuardVpnState.lastError.collectAsStateWithLifecycle()
            val vpnLatency by DnsGuardVpnState.lastLatencyMs.collectAsStateWithLifecycle()

            val blocklists by db.blocklistDao().observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
            val domainRules by db.domainRuleDao().observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
            var selectedWindow by remember { mutableStateOf(ActivityWindow.DAY) }
            val activitySummary by statsRepo.observeSummary(selectedWindow).collectAsStateWithLifecycle(
                initialValue = com.dnsguard.statistics.ActivitySummary()
            )
            var testResults by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
            var isRefreshingLists by remember { mutableStateOf(false) }

            // Seed built-in blocklist definitions once
            LaunchedEffect(Unit) {
                db.blocklistDao().insertAllIgnore(
                    DefaultCatalog.defaultBlocklists.map {
                        BlocklistEntity(
                            it.id, it.name, it.url, it.description, it.license,
                            it.attribution, it.enabled, it.domainCount,
                            it.lastUpdatedEpochMs, it.lastError, it.isBuiltIn
                        )
                    }
                )
            }

            val allProviders = DefaultCatalog.defaultProviders + settings.customProviders
            val activeProvider = allProviders.firstOrNull { it.id == settings.activeProviderId }
                ?: DefaultCatalog.defaultProviders.first()

            DnsGuardTheme(themeMode = settings.themeMode) {
                val nav = rememberNavController()
                val startRoute = when {
                    !settings.onboardingCompleted -> "onboarding"
                    !settings.vpnConsentAccepted -> "disclosure"
                    else -> "dashboard"
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(androidx.compose.material3.MaterialTheme.colorScheme.background)
                        .statusBarsPadding()
                ) {
                NavHost(navController = nav, startDestination = startRoute) {
                    composable("onboarding") {
                        OnboardingScreen(onContinue = {
                            scope.launch {
                                settingsRepo.completeOnboarding()
                                nav.navigate("disclosure") { popUpTo("onboarding") { inclusive = true } }
                            }
                        })
                    }
                    composable("disclosure") {
                        PrivacyDisclosureScreen(
                            onAccept = {
                                scope.launch {
                                    settingsRepo.setVpnConsent(true)
                                    nav.navigate("dashboard") { popUpTo("disclosure") { inclusive = true } }
                                }
                            },
                            onDecline = {
                                nav.navigate("dashboard") { popUpTo("disclosure") { inclusive = true } }
                            }
                        )
                    }
                    composable("dashboard") {
                        val snapshot = DashboardSnapshot(
                            protectionState = vpnState,
                            activeProvider = activeProvider,
                            networkLabel = if (vpnState == ProtectionState.NETWORK_UNAVAILABLE) "Offline" else "Connected",
                            totalBlocked = activitySummary.blockedCount,
                            totalAllowed = activitySummary.allowedCount,
                            activeBlocklistCount = blocklists.count { it.enabled },
                            totalBlockedDomainRules = blocklists.filter { it.enabled }.sumOf { it.domainCount },
                            lastActivatedEpochMs = settings.lastActivatedEpochMs,
                            averageLatencyMs = vpnLatency,
                            lastErrorMessage = vpnError
                        )
                        DashboardScreen(
                            snapshot = snapshot,
                            shieldLogo = painterResource(R.drawable.ic_launcher_foreground),
                            heroBackground = painterResource(R.drawable.hero_crystal_shield),
                            modeBackgrounds = mapOf(
                                GameModePreset.OPEN_WORLD to painterResource(R.drawable.bg_mode_open_world),
                                GameModePreset.COMPETITIVE_FPS to painterResource(R.drawable.bg_mode_fps),
                                GameModePreset.CLOUD_GAMING to painterResource(R.drawable.bg_mode_cloud)
                            ),
                            onToggleProtection = {
                                if (vpnState == ProtectionState.PROTECTED || vpnState == ProtectionState.CONNECTING) {
                                    stopVpnService()
                                } else if (!settings.vpnConsentAccepted) {
                                    nav.navigate("disclosure")
                                } else {
                                    requestAndStartVpn()
                                }
                            },
                            onOpenProviders = { nav.navigate("providers") },
                            onOpenBlocklists = { nav.navigate("blocklists") },
                            onOpenActivity = { nav.navigate("activity") },
                            onOpenSettings = { nav.navigate("settings") }
                        )
                    }
                    composable("providers") {
                        ProvidersScreen(
                            providers = allProviders,
                            activeProviderId = activeProvider.id,
                            testResults = testResults,
                            onSelect = { id -> scope.launch { settingsRepo.setActiveProvider(id) } },
                            onTest = { provider ->
                                scope.launch {
                                    val res = dohClient.testProvider(provider)
                                    val msg = res.error ?: "Reachable (${res.latencyMs} ms)"
                                    testResults = testResults + (provider.id to msg)
                                }
                            },
                            onAddCustom = { name, proto, endpoint, filtering ->
                                scope.launch {
                                    val custom = com.dnsguard.core.DnsProvider(
                                        id = "custom-${System.currentTimeMillis()}",
                                        name = name,
                                        protocol = proto,
                                        endpoint = endpoint,
                                        supportsFiltering = filtering,
                                        description = "User-configured encrypted DNS provider.",
                                        isCustom = true
                                    )
                                    settingsRepo.saveCustomProviders(settings.customProviders + custom)
                                    settingsRepo.setActiveProvider(custom.id)
                                }
                            },
                            onRemoveCustom = { id ->
                                scope.launch {
                                    settingsRepo.saveCustomProviders(settings.customProviders.filterNot { it.id == id })
                                }
                            },
                            onBack = { nav.popBackStack() }
                        )
                    }
                    composable("blocklists") {
                        BlocklistsScreen(
                            blocklists = blocklists.map {
                                BlocklistSource(
                                    it.id, it.name, it.url, it.description, it.license,
                                    it.attribution, it.enabled, it.domainCount,
                                    it.lastUpdatedEpochMs, it.lastError, it.isBuiltIn
                                )
                            },
                            rules = domainRules.map {
                                DomainRule(it.id, it.domain, RuleType.valueOf(it.type), it.note, it.source, it.createdAtEpochMs)
                            },
                            isRefreshing = isRefreshingLists,
                            onToggleBlocklist = { id, enabled ->
                                scope.launch { db.blocklistDao().setEnabled(id, enabled) }
                            },
                            onRefreshAll = {
                                scope.launch {
                                    isRefreshingLists = true
                                    db.blocklistDao().getEnabled().forEach { list ->
                                        val res = downloader.fetchAndParse(list.url)
                                        if (res.error == null) {
                                            db.blocklistDao().replaceDomains(list.id, res.domains, System.currentTimeMillis())
                                        } else {
                                            db.blocklistDao().updateMetadata(list.id, list.domainCount, System.currentTimeMillis(), res.error)
                                        }
                                    }
                                    isRefreshingLists = false
                                }
                            },
                            onAddBlocklist = { name, url ->
                                scope.launch {
                                    db.blocklistDao().upsert(
                                        BlocklistEntity(
                                            id = "custom-${System.currentTimeMillis()}",
                                            name = name, url = url,
                                            description = "Custom HTTPS blocklist",
                                            license = "User-supplied source",
                                            attribution = url,
                                            enabled = true, domainCount = 0,
                                            lastUpdatedEpochMs = null, lastError = null,
                                            isBuiltIn = false
                                        )
                                    )
                                }
                            },
                            onRemoveBlocklist = { id -> scope.launch { db.blocklistDao().deleteById(id) } },
                            onAddRule = { domain, type, note ->
                                scope.launch {
                                    db.domainRuleDao().upsert(
                                        DomainRuleEntity(
                                            domain = domain.lowercase(),
                                            type = type.name,
                                            note = note,
                                            source = if (type == RuleType.WHITELIST) "User whitelist" else "User blacklist",
                                            createdAtEpochMs = System.currentTimeMillis()
                                        )
                                    )
                                }
                            },
                            onDeleteRule = { id -> scope.launch { db.domainRuleDao().deleteById(id) } },
                            onBack = { nav.popBackStack() }
                        )
                    }
                    composable("activity") {
                        ActivityScreen(
                            window = selectedWindow,
                            summary = activitySummary,
                            onSelectWindow = { selectedWindow = it },
                            onClearHistory = { scope.launch { statsRepo.clearHistory() } },
                            onBack = { nav.popBackStack() }
                        )
                    }
                    composable("settings") {
                        SettingsScreen(
                            settings = settings,
                            onThemeChange = { scope.launch { settingsRepo.setThemeMode(it) } },
                            onIpv6Change = { scope.launch { settingsRepo.setIpv6Enabled(it) } },
                            onCacheChange = { scope.launch { settingsRepo.setCacheEnabled(it) } },
                            onAutoStartChange = { scope.launch { settingsRepo.setAutoStartOnBoot(it) } },
                            onOpenAbout = { nav.navigate("about") },
                            onResetAll = { scope.launch { settingsRepo.resetAll() } },
                            onBack = { nav.popBackStack() }
                        )
                    }
                    composable("about") {
                        AboutPrivacyScreen(onBack = { nav.popBackStack() })
                    }
                }
                }
            }
        }
    }

    private fun requestAndStartVpn() {
        val intent = VpnService.prepare(this)
        if (intent != null) {
            vpnConsentLauncher.launch(intent)
        } else {
            startVpnService()
        }
    }

    private fun startVpnService() {
        val intent = Intent(this, DnsGuardVpnService::class.java).apply {
            action = DnsGuardVpnService.ACTION_START
        }
        startForegroundService(intent)
    }

    private fun stopVpnService() {
        val intent = Intent(this, DnsGuardVpnService::class.java).apply {
            action = DnsGuardVpnService.ACTION_STOP
        }
        startService(intent)
    }
}
