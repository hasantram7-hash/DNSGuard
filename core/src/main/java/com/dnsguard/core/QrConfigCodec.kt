package com.dnsguard.core

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

sealed class QrImportValidation {
    data class Valid(val payload: QrConfigPayload, val duplicateCount: Int) : QrImportValidation()
    data class Invalid(val reason: String) : QrImportValidation()
}

/**
 * Safe, non-executable QR configuration serializer and validator.
 * Rejects secrets, passwords, scripts, oversized payloads, and malformed domains.
 */
object QrConfigCodec {
    private const val MAX_QR_CHARS = 4096
    private val json = Json { ignoreUnknownKeys = false; prettyPrint = false }
    private val FORBIDDEN_MARKERS = listOf("<script", "javascript:", "private_key", "password", "api_key", "bearer ")

    fun encode(payload: QrConfigPayload): String {
        val clean = payload.copy(
            whitelist = payload.whitelist.mapNotNull { DomainNormalizer.normalize(it) }.distinct().sorted(),
            blacklist = payload.blacklist.mapNotNull { DomainNormalizer.normalize(it) }.distinct().sorted()
        )
        return json.encodeToString(clean)
    }

    fun validateAndDecode(raw: String): QrImportValidation {
        if (raw.isBlank()) return QrImportValidation.Invalid("QR payload is empty.")
        if (raw.length > MAX_QR_CHARS) return QrImportValidation.Invalid("QR payload exceeds safe 4 KB limit.")

        val lower = raw.lowercase()
        FORBIDDEN_MARKERS.firstOrNull { lower.contains(it) }?.let {
            return QrImportValidation.Invalid("Rejected: payload contains forbidden marker ($it).")
        }

        val decoded = try {
            json.decodeFromString<QrConfigPayload>(raw)
        } catch (e: Exception) {
            return QrImportValidation.Invalid("Malformed configuration JSON: ${e.message}")
        }

        if (decoded.version != 1) {
            return QrImportValidation.Invalid("Unsupported config schema version: ${decoded.version}")
        }
        if (decoded.profileName.isBlank() || decoded.providerId.isBlank()) {
            return QrImportValidation.Invalid("Profile name and DNS provider ID are required.")
        }

        val seen = HashSet<String>()
        var dupes = 0
        val cleanWhite = mutableListOf<String>()
        val cleanBlack = mutableListOf<String>()

        decoded.whitelist.forEach { d ->
            val norm = DomainNormalizer.normalize(d)
                ?: return QrImportValidation.Invalid("Invalid whitelist domain: $d")
            if (!seen.add("W:$norm")) dupes++ else cleanWhite.add(norm)
        }
        decoded.blacklist.forEach { d ->
            val norm = DomainNormalizer.normalize(d)
                ?: return QrImportValidation.Invalid("Invalid blacklist domain: $d")
            if (!seen.add("B:$norm")) dupes++ else cleanBlack.add(norm)
        }

        return QrImportValidation.Valid(
            payload = decoded.copy(whitelist = cleanWhite, blacklist = cleanBlack),
            duplicateCount = dupes
        )
    }
}
