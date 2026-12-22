package com.dnsguard.vpn

import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.dnsguard.core.ProtectionState

/**
 * Native Android Quick Settings tile to view & toggle DNS Guard protection.
 */
class DnsGuardTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        syncTileState()
    }

    override fun onClick() {
        super.onClick()
        val current = DnsGuardVpnState.state.value
        if (current == ProtectionState.PROTECTED || current == ProtectionState.CONNECTING) {
            val stop = Intent(this, DnsGuardVpnService::class.java).apply {
                action = DnsGuardVpnService.ACTION_STOP
            }
            startService(stop)
        } else {
            val prepareIntent = VpnService.prepare(this)
            if (prepareIntent != null) {
                // Must launch app UI for system VPN consent
                val launch = packageManager.getLaunchIntentForPackage(packageName)
                if (launch != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        startActivityAndCollapse(
                            android.app.PendingIntent.getActivity(
                                this, 0, launch, android.app.PendingIntent.FLAG_IMMUTABLE
                            )
                        )
                    } else {
                        @Suppress("DEPRECATION")
                        startActivityAndCollapse(launch)
                    }
                }
            } else {
                val start = Intent(this, DnsGuardVpnService::class.java).apply {
                    action = DnsGuardVpnService.ACTION_START
                }
                startForegroundService(start)
            }
        }
        syncTileState()
    }

    private fun syncTileState() {
        val tile = qsTile ?: return
        val active = DnsGuardVpnState.state.value == ProtectionState.PROTECTED
        tile.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = "DNS Guard"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = if (active) "Protected" else "Off"
        }
        tile.updateTile()
    }
}
