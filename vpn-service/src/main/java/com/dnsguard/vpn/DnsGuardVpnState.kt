package com.dnsguard.vpn

import com.dnsguard.core.ProtectionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object DnsGuardVpnState {
    private val _state = MutableStateFlow(ProtectionState.DISCONNECTED)
    val state: StateFlow<ProtectionState> = _state.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    private val _lastLatencyMs = MutableStateFlow<Long?>(null)
    val lastLatencyMs: StateFlow<Long?> = _lastLatencyMs.asStateFlow()

    fun updateState(newState: ProtectionState, error: String? = null) {
        _state.value = newState
        _lastError.value = error
    }

    fun updateLatency(latencyMs: Long) {
        _lastLatencyMs.value = latencyMs
    }
}
