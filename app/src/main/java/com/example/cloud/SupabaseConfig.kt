package com.example.cloud

import android.util.Base64
import com.example.BuildConfig
import org.json.JSONObject

/**
 * Validated runtime configuration for Supabase Cloud Sync & Family Finance.
 * Credentials are injected exclusively via AI Studio Secrets -> BuildConfig (.env / .env.example).
 *
 * Security rules:
 *  - Only HTTPS Supabase project URLs are accepted.
 *  - Placeholder values are rejected honestly (app runs in offline-safe mode).
 *  - A `service_role` JWT is strictly refused on the client side.
 */
object SupabaseConfig {
    private val PLACEHOLDER_MARKERS = listOf(
        "YOUR_SUPABASE",
        "REPLACE_ME",
        "EXAMPLE",
        "TODO"
    )

    data class ConfigValidation(
        val isConfigured: Boolean,
        val url: String,
        val anonKey: String,
        val reason: String? = null
    )

    val current: ConfigValidation
        get() = validate(
            rawUrl = BuildConfig.SUPABASE_URL,
            rawAnonKey = BuildConfig.SUPABASE_ANON_KEY
        )

    val isConfigured: Boolean
        get() = current.isConfigured

    fun validate(rawUrl: String, rawAnonKey: String): ConfigValidation {
        val url = rawUrl
            .trim()
            .trim('"', '\'')
            .trimEnd('/')
            .replace(Regex("/(rest|auth|realtime)/v1$", RegexOption.IGNORE_CASE), "")
            .trimEnd('/')
        val key = rawAnonKey.trim().trim('"', '\'')

        if (url.isBlank() || key.isBlank()) {
            return ConfigValidation(
                isConfigured = false,
                url = "",
                anonKey = "",
                reason = "Supabase URL or anon key is not configured."
            )
        }

        if (PLACEHOLDER_MARKERS.any { url.contains(it, ignoreCase = true) || key.contains(it, ignoreCase = true) }) {
            return ConfigValidation(
                isConfigured = false,
                url = "",
                anonKey = "",
                reason = "Placeholder credentials detected. Add SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets."
            )
        }

        if (!url.startsWith("https://", ignoreCase = true)) {
            return ConfigValidation(
                isConfigured = false,
                url = "",
                anonKey = "",
                reason = "SUPABASE_URL must use https://."
            )
        }

        if (isServiceRoleKey(key)) {
            return ConfigValidation(
                isConfigured = false,
                url = "",
                anonKey = "",
                reason = "Security violation: service_role / secret keys are strictly forbidden in the Android app."
            )
        }

        return ConfigValidation(
            isConfigured = true,
            url = url,
            anonKey = key
        )
    }

    /**
     * Best-effort check to refuse accidental embedding of a Supabase `service_role` JWT
     * or `sb_secret_...` secret API key.
     */
    fun isServiceRoleKey(key: String): Boolean {
        if (key.startsWith("sb_secret_", ignoreCase = true)) return true
        if (key.contains("service_role", ignoreCase = true)) return true
        val parts = key.split(".")
        if (parts.size != 3) return false
        return try {
            val decoded = decodeBase64Url(parts[1])
            val role = JSONObject(decoded).optString("role", "")
            role.equals("service_role", ignoreCase = true)
        } catch (_: Exception) {
            false
        }
    }

    private fun decodeBase64Url(segment: String): String {
        val padded = segment + "=".repeat((4 - segment.length % 4) % 4)
        val bytes = try {
            Base64.decode(padded, Base64.URL_SAFE or Base64.NO_WRAP)
        } catch (_: Throwable) {
            // Pure JVM fallback for unit tests where android.util.Base64 may not be mocked
            java.util.Base64.getUrlDecoder().decode(padded)
        }
        return String(bytes, Charsets.UTF_8)
    }

    fun realtimeWebSocketUrl(baseUrl: String): String {
        val wssBase = baseUrl
            .trim()
            .trimEnd('/')
            .replaceFirst(Regex("^https://", RegexOption.IGNORE_CASE), "wss://")
        return "$wssBase/realtime/v1/websocket?apikey=${current.anonKey}&vsn=1.0.0"
    }
}
