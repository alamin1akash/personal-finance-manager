package com.example.cloud

import android.content.Context
import android.content.SharedPreferences
import com.example.security.KeystoreCryptoHelper
import org.json.JSONObject
import java.util.UUID

data class CloudSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val phoneMasked: String,
    val expiresAtEpochSec: Long
) {
    fun isExpired(nowEpochSec: Long = System.currentTimeMillis() / 1000L, skewSec: Long = 30L): Boolean {
        return expiresAtEpochSec <= (nowEpochSec + skewSec)
    }
}

/**
 * Stores Supabase auth session encrypted at rest with Android Keystore AES-256-GCM.
 * OTP codes are NEVER stored anywhere.
 * Uses a randomly generated app-scoped UUID as deviceId (never IMEI / hardware serial).
 */
class SecureSessionStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getOrCreateDeviceId(): String {
        val existing = prefs.getString(KEY_DEVICE_ID, null)
        if (!existing.isNullOrBlank()) return existing
        val created = "fm-" + UUID.randomUUID().toString()
        prefs.edit().putString(KEY_DEVICE_ID, created).apply()
        return created
    }

    fun saveSession(session: CloudSession): Boolean {
        val json = JSONObject().apply {
            put("accessToken", session.accessToken)
            put("refreshToken", session.refreshToken)
            put("userId", session.userId)
            put("phoneMasked", session.phoneMasked)
            put("expiresAtEpochSec", session.expiresAtEpochSec)
        }.toString()

        val encrypted = KeystoreCryptoHelper.encryptString(json)
        return if (encrypted != null) {
            prefs.edit()
                .putString(KEY_SESSION_ENC, encrypted)
                .remove(KEY_SESSION_LEGACY_CHECK)
                .apply()
            true
        } else {
            // Do NOT persist unencrypted bearer tokens on disk when Keystore is unavailable.
            // Session stays in memory only for JVM/test or keystore-less environments.
            inMemoryFallback = session
            false
        }
    }

    fun loadSession(): CloudSession? {
        val encrypted = prefs.getString(KEY_SESSION_ENC, null)
        if (encrypted.isNullOrBlank()) return inMemoryFallback
        val decrypted = KeystoreCryptoHelper.decryptString(encrypted) ?: return null
        return try {
            val obj = JSONObject(decrypted)
            CloudSession(
                accessToken = obj.optString("accessToken", ""),
                refreshToken = obj.optString("refreshToken", ""),
                userId = obj.optString("userId", ""),
                phoneMasked = obj.optString("phoneMasked", ""),
                expiresAtEpochSec = obj.optLong("expiresAtEpochSec", 0L)
            ).takeIf { it.accessToken.isNotBlank() && it.userId.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    fun saveVerifiedRole(userId: String, role: AppAccessRole) {
        if (userId.isBlank()) return
        inMemoryVerifiedRole = userId to role
        val payload = JSONObject().apply {
            put("userId", userId)
            put("role", role.name)
        }.toString()
        val encrypted = KeystoreCryptoHelper.encryptString(payload)
        if (encrypted != null) {
            prefs.edit().putString(KEY_VERIFIED_ROLE_ENC, encrypted).apply()
        }
    }

    fun loadVerifiedRole(userId: String): AppAccessRole? {
        if (userId.isBlank()) return null
        val encrypted = prefs.getString(KEY_VERIFIED_ROLE_ENC, null)
        if (encrypted.isNullOrBlank()) {
            return inMemoryVerifiedRole?.takeIf { it.first == userId }?.second
        }
        val decrypted = KeystoreCryptoHelper.decryptString(encrypted) ?: return null
        return try {
            val obj = JSONObject(decrypted)
            if (obj.optString("userId") != userId) return null
            AppAccessRole.fromServerString(obj.optString("role", "FAMILY_MEMBER"))
        } catch (_: Exception) {
            null
        }
    }

    fun clearVerifiedRole() {
        inMemoryVerifiedRole = null
        prefs.edit().remove(KEY_VERIFIED_ROLE_ENC).apply()
    }

    fun clearSession() {
        inMemoryFallback = null
        inMemoryVerifiedRole = null
        prefs.edit()
            .remove(KEY_SESSION_ENC)
            .remove(KEY_SESSION_LEGACY_CHECK)
            .remove(KEY_VERIFIED_ROLE_ENC)
            .apply()
    }

    fun getLastSyncEnabled(): Boolean = prefs.getBoolean(KEY_SYNC_ENABLED, false)

    fun setSyncEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SYNC_ENABLED, enabled).apply()
    }

    companion object {
        private const val PREFS_NAME = "finance_manager_auth_vault"
        private const val KEY_DEVICE_ID = "device_uuid"
        private const val KEY_SESSION_ENC = "session_ks1"
        private const val KEY_VERIFIED_ROLE_ENC = "verified_role_ks1"
        private const val KEY_SESSION_LEGACY_CHECK = "session_plain"
        private const val KEY_SYNC_ENABLED = "cloud_sync_enabled"

        @Volatile
        private var inMemoryFallback: CloudSession? = null

        @Volatile
        private var inMemoryVerifiedRole: Pair<String, AppAccessRole>? = null
    }
}
