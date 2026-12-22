package com.dnsguard.vpn

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.provider.Settings
import com.dnsguard.core.NetworkDiagnosticsSnapshot
import java.net.Inet4Address
import java.net.Inet6Address

object NetworkDiagnosticsHelper {
    fun inspect(context: Context): NetworkDiagnosticsSnapshot {
        val cm = context.getSystemService(ConnectivityManager::class.java)
        val activeNet = cm?.activeNetwork
        val caps = activeNet?.let { cm.getNetworkCapabilities(it) }
        val links = activeNet?.let { cm.getLinkProperties(it) }

        val connected = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        val transport = when {
            caps == null -> "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile data"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN tunnel"
            else -> "Connected"
        }

        val addrs = links?.linkAddresses?.map { it.address }.orEmpty()
        val hasV4 = addrs.any { it is Inet4Address }
        val hasV6 = addrs.any { it is Inet6Address }

        val privateDnsMode = runCatching {
            Settings.Global.getString(context.contentResolver, "private_dns_mode") ?: "opportunistic"
        }.getOrDefault("unknown")
        val privateDnsStrict = privateDnsMode.equals("hostname", ignoreCase = true)

        val externalVpn = caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true &&
            DnsGuardVpnState.state.value == com.dnsguard.core.ProtectionState.DISCONNECTED

        val advisory = when {
            externalVpn -> "Another VPN app appears active. Android allows only one VPN at a time."
            privateDnsStrict -> "Android Private DNS (Strict hostname) may bypass DNS Guard's local filter."
            !connected -> "No internet connection detected."
            else -> null
        }

        return NetworkDiagnosticsSnapshot(
            isConnected = connected,
            transportLabel = transport,
            hasIpv4 = hasV4,
            hasIpv6 = hasV6,
            isPrivateDnsActive = privateDnsStrict,
            privateDnsMode = privateDnsMode,
            hasExternalVpnConflict = externalVpn,
            advisory = advisory
        )
    }
}
