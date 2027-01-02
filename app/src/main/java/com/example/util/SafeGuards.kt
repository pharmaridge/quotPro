// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.util

import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * Pure Kotlin zero-dependency security, input-validation, and operational-error helpers.
 * Implements allowlist principles from:
 *  - OWASP/CheatSheetSeries (Input Validation & URL safety)
 *  - OWASP/owasp-mastg (MASTG-TEST-0002 Intent/URI boundary checks)
 *  - OWASP/ASVS (Bounded numeric parsing & fail-closed defaults)
 *  - goldbergyoni/nodebestpractices (Operational vs. programmer error redaction)
 */
object SafeGuards {

    private val CONTROL_CHARS = Regex("[\\u0000-\\u001F\\u007F]")
    private val NON_DIGITS = Regex("[^0-9]")
    private val ALLOWED_DIAL_CHARS = Regex("[^0-9+()\\-\\s]")
    private val UNSAFE_FILE_CHARS = Regex("[^A-Za-z0-9._-]")
    private val ALLOWED_WEB_SCHEMES = setOf("https", "http")
    private val SENSITIVE_ERROR_PATTERN = Regex(
        "(?i)(service_role|sb_secret_|bearer\\s+[a-z0-9._-]+|eyJ[a-zA-Z0-9._-]{10,}|sqlstate|exception:|at\\s+com\\.|postgres://|libsql://)"
    )

    /**
     * Strips ASCII control characters, collapses outer whitespace, and caps length
     * so user-entered search terms, notes, and labels stay bounded and safe.
     */
    fun sanitizePlainText(raw: String?, maxLength: Int = 160): String {
        if (raw.isNullOrEmpty() || maxLength <= 0) return ""
        val normalized = raw.replace('\r', ' ').replace('\n', ' ')
        val cleaned = CONTROL_CHARS.replace(normalized, "")
        return if (cleaned.length > maxLength) cleaned.substring(0, maxLength) else cleaned
    }

    /**
     * Returns digits only (bounded to E.164 max 15 digits) for safe WhatsApp deep links.
     * Converts leading local Nigerian `0` (11 digits) to `234` country code automatically.
     */
    fun sanitizeWhatsAppDigits(raw: String?): String {
        val digits = NON_DIGITS.replace(raw.orEmpty(), "")
        if (digits.isEmpty()) return ""
        val normalized = when {
            digits.length == 11 && digits.startsWith("0") -> "234" + digits.substring(1)
            digits.length == 10 -> "234$digits"
            else -> digits
        }
        return normalized.take(15)
    }

    /**
     * Returns a dial-safe phone string containing only digits, `+`, `-`, spaces, and parentheses.
     */
    fun sanitizeDialNumber(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty() || CONTROL_CHARS.containsMatchIn(trimmed)) return ""
        val withoutTelPrefix = if (trimmed.startsWith("tel:", ignoreCase = true)) trimmed.substring(4) else trimmed
        // Reject scheme payloads (e.g. javascript:alert(1)) or alphabetic injection
        if (withoutTelPrefix.any { it.isLetter() } || withoutTelPrefix.contains(':')) return ""
        val cleaned = ALLOWED_DIAL_CHARS.replace(withoutTelPrefix, "").trim()
        val digitCount = cleaned.count { it.isDigit() }
        return if (digitCount >= 3) cleaned.take(24) else ""
    }

    /**
     * Builds a validated `tel:` URI string or returns null if the input has no dialable digits.
     */
    fun buildSafeTelUri(raw: String?): String? {
        val safe = sanitizeDialNumber(raw)
        if (safe.isEmpty()) return null
        return "tel:${safe.replace(" ", "")}"
    }

    /**
     * Validates an external web URL against an explicit `https`/`http` allowlist
     * with a non-blank host, blocking `javascript:`, `data:`, `file:`, and `intent:` schemes.
     */
    fun validateSafeWebUrl(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty() || CONTROL_CHARS.containsMatchIn(trimmed)) return null
        val parsed = runCatching { URI(trimmed) }.getOrNull() ?: return null
        val scheme = parsed.scheme?.lowercase().orEmpty()
        val host = parsed.host.orEmpty()
        if (scheme !in ALLOWED_WEB_SCHEMES || host.isBlank()) return null
        return trimmed
    }

    /**
     * Builds a validated `https://wa.me/<digits>?text=<encoded>` URL or returns null if invalid.
     */
    fun buildSafeWhatsAppUrl(phone: String?, message: String? = null): String? {
        val digits = sanitizeWhatsAppDigits(phone)
        if (digits.length < 7) return null
        val safeMsg = sanitizePlainText(message, maxLength = 500).trim()
        return if (safeMsg.isEmpty()) {
            "https://wa.me/$digits"
        } else {
            val encoded = URLEncoder.encode(safeMsg, StandardCharsets.UTF_8.name())
            "https://wa.me/$digits?text=$encoded"
        }
    }

    /**
     * Parses a non-negative finite double bounded by [maxValue], returning null on invalid input.
     */
    fun parseNonNegativeFinite(raw: String?, maxValue: Double = 1_000_000_000_000.0): Double? {
        val normalized = raw?.trim()?.replace(",", "")?.takeIf { it.isNotEmpty() } ?: return null
        val value = normalized.toDoubleOrNull() ?: return null
        if (!value.isFinite() || value < 0.0 || value > maxValue) return null
        return value
    }

    /**
     * Produces a filesystem-safe export filename preventing path traversal segments.
     */
    fun sanitizeFilename(raw: String?, fallback: String = "sitesabi-export"): String {
        val base = raw.orEmpty()
            .replace("..", "")
            .replace('/', '_')
            .replace('\\', '_')
        val safe = UNSAFE_FILE_CHARS.replace(base, "_").trim('_', '.')
        return safe.ifEmpty { fallback }.take(80)
    }

    /**
     * Converts raw throwables/backend messages into calm, user-safe operational messages
     * without exposing JWTs, secret keys, SQL internals, or stack traces.
     */
    fun friendlyOperationalError(rawMessage: String?, fallback: String = "Something went wrong. Please try again."): String {
        val cleaned = sanitizePlainText(rawMessage, maxLength = 220).trim()
        if (cleaned.isEmpty()) return fallback
        if (SENSITIVE_ERROR_PATTERN.containsMatchIn(cleaned)) return fallback
        return cleaned
    }
}
