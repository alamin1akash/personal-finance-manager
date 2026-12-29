package com.example.util

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.example.security.KeystoreCryptoHelper
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

enum class BiometricCapability {
    AVAILABLE,
    NOT_ENROLLED,
    NO_HARDWARE,
    HW_UNAVAILABLE
}

sealed interface PinVerifyResult {
    data object Success : PinVerifyResult
    data object NotConfigured : PinVerifyResult
    data class Invalid(val remainingAttempts: Int) : PinVerifyResult
    data class LockedOut(val remainingSeconds: Long) : PinVerifyResult
}

object BiometricAuthManager {

    // Preserved preferences name so existing user settings remain intact
    private const val PREFS_NAME = "takatracker_security_prefs"
    private const val KEY_BIOMETRIC_ENABLED = "key_biometric_security_enabled"
    private const val KEY_PIN_VERIFIER = "key_pin_verifier_v1"
    private const val KEY_PIN_FAILED_COUNT = "key_pin_failed_count"
    private const val KEY_PIN_LOCKOUT_UNTIL = "key_pin_lockout_until"

    private const val PIN_PBKDF2_ITERATIONS = 100_000
    private const val PIN_SALT_BYTES = 16
    private const val PIN_HASH_BITS = 256
    private const val MAX_FAILED_ATTEMPTS = 5
    private const val LOCKOUT_DURATION_MS = 30_000L

    fun checkCapability(context: Context): BiometricCapability {
        val biometricManager = BiometricManager.from(context)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK
        return when (biometricManager.canAuthenticate(authenticators)) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricCapability.AVAILABLE
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricCapability.NOT_ENROLLED
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> BiometricCapability.NO_HARDWARE
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> BiometricCapability.HW_UNAVAILABLE
            else -> BiometricCapability.NO_HARDWARE
        }
    }

    fun isBiometricSecurityEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false)
    }

    fun setBiometricSecurityEnabled(context: Context, enabled: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled).apply()
    }

    fun isAppLockConfigured(context: Context): Boolean =
        isBiometricSecurityEnabled(context) || isPinEnabled(context)

    // ---- Salted PBKDF2 PIN Lock (wrapped in Android Keystore AES-256-GCM when available) ----

    fun isPinEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return !prefs.getString(KEY_PIN_VERIFIER, null).isNullOrBlank()
    }

    fun setPin(context: Context, pin: String): Boolean {
        if (pin.length < 4 || pin.length > 8 || !pin.all { it.isDigit() }) return false
        val salt = ByteArray(PIN_SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val hash = hashPin(pin, salt)
        val rawRecord = "${Base64.encodeToString(salt, Base64.NO_WRAP)}:${Base64.encodeToString(hash, Base64.NO_WRAP)}"
        val storedRecord = KeystoreCryptoHelper.encryptString(rawRecord) ?: rawRecord

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_PIN_VERIFIER, storedRecord)
            .putInt(KEY_PIN_FAILED_COUNT, 0)
            .putLong(KEY_PIN_LOCKOUT_UNTIL, 0L)
            .apply()
        return true
    }

    fun clearPin(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .remove(KEY_PIN_VERIFIER)
            .putInt(KEY_PIN_FAILED_COUNT, 0)
            .putLong(KEY_PIN_LOCKOUT_UNTIL, 0L)
            .apply()
    }

    fun verifyPin(
        context: Context,
        pin: String,
        nowMs: Long = System.currentTimeMillis()
    ): PinVerifyResult {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val encoded = prefs.getString(KEY_PIN_VERIFIER, null) ?: return PinVerifyResult.NotConfigured

        val lockoutUntil = prefs.getLong(KEY_PIN_LOCKOUT_UNTIL, 0L)
        if (nowMs < lockoutUntil) {
            val secs = ((lockoutUntil - nowMs) + 999L) / 1000L
            return PinVerifyResult.LockedOut(secs)
        }

        val record = if (encoded.startsWith("KS1:")) {
            KeystoreCryptoHelper.decryptString(encoded) ?: return PinVerifyResult.NotConfigured
        } else {
            encoded
        }

        val parts = record.split(":")
        if (parts.size != 2) return PinVerifyResult.NotConfigured

        val salt = Base64.decode(parts[0], Base64.NO_WRAP)
        val expectedHash = Base64.decode(parts[1], Base64.NO_WRAP)
        val actualHash = hashPin(pin, salt)

        return if (MessageDigest.isEqual(expectedHash, actualHash)) {
            prefs.edit()
                .putInt(KEY_PIN_FAILED_COUNT, 0)
                .putLong(KEY_PIN_LOCKOUT_UNTIL, 0L)
                .apply()
            PinVerifyResult.Success
        } else {
            val failed = prefs.getInt(KEY_PIN_FAILED_COUNT, 0) + 1
            if (failed >= MAX_FAILED_ATTEMPTS) {
                prefs.edit()
                    .putInt(KEY_PIN_FAILED_COUNT, 0)
                    .putLong(KEY_PIN_LOCKOUT_UNTIL, nowMs + LOCKOUT_DURATION_MS)
                    .apply()
                PinVerifyResult.LockedOut(LOCKOUT_DURATION_MS / 1000L)
            } else {
                prefs.edit().putInt(KEY_PIN_FAILED_COUNT, failed).apply()
                PinVerifyResult.Invalid(MAX_FAILED_ATTEMPTS - failed)
            }
        }
    }

    private fun hashPin(pin: String, salt: ByteArray): ByteArray {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(pin.toCharArray(), salt, PIN_PBKDF2_ITERATIONS, PIN_HASH_BITS)
        return try {
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    fun showBiometricPrompt(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        negativeButtonText: String,
        onSuccess: () -> Unit,
        onError: (errorCode: Int, errString: CharSequence) -> Unit = { _, _ -> },
        onFailed: () -> Unit = {}
    ) {
        try {
            val executor = ContextCompat.getMainExecutor(activity)
            val biometricPrompt = BiometricPrompt(
                activity,
                executor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        super.onAuthenticationSucceeded(result)
                        onSuccess()
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        super.onAuthenticationError(errorCode, errString)
                        onError(errorCode, errString)
                    }

                    override fun onAuthenticationFailed() {
                        super.onAuthenticationFailed()
                        onFailed()
                    }
                }
            )

            val promptInfo = BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setNegativeButtonText(negativeButtonText)
                .setConfirmationRequired(false)
                .build()

            biometricPrompt.authenticate(promptInfo)
        } catch (e: Exception) {
            e.printStackTrace()
            onError(-1, e.localizedMessage ?: "Biometric prompt error")
        }
    }
}
