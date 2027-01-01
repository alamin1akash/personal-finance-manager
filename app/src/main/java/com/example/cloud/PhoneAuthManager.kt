package com.example.cloud

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface AuthUiState {
    data class NotConfigured(val reason: String) : AuthUiState
    data object SignedOut : AuthUiState
    data class OtpSent(val phoneE164: String, val phoneMasked: String) : AuthUiState
    data class ConfirmationSent(val emailMasked: String) : AuthUiState
    data class SignedIn(
        val userId: String,
        val phoneMasked: String,
        val expiresAtEpochSec: Long
    ) : AuthUiState
    data class Error(val message: String) : AuthUiState
}

/**
 * Manages Phone OTP Authentication (+880 default + international E.164),
 * session restore/expiry/refresh, and secure Keystore token lifecycle.
 *
 * Strictly zero fake login fallback: if Supabase credentials are missing,
 * state stays honestly at [AuthUiState.NotConfigured].
 */
class PhoneAuthManager(
    private val sessionStore: SecureSessionStore,
    private val client: SupabaseClient = SupabaseClient()
) {
    private val _authState = MutableStateFlow<AuthUiState>(initialState())
    val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

    private fun initialState(): AuthUiState {
        val cfg = SupabaseConfig.current
        if (!cfg.isConfigured) {
            return AuthUiState.NotConfigured(
                cfg.reason ?: "Supabase backend is not configured yet."
            )
        }
        val restored = sessionStore.loadSession() ?: return AuthUiState.SignedOut
        return if (restored.isExpired() && restored.refreshToken.isBlank()) {
            AuthUiState.SignedOut
        } else {
            AuthUiState.SignedIn(
                userId = restored.userId,
                phoneMasked = restored.phoneMasked,
                expiresAtEpochSec = restored.expiresAtEpochSec
            )
        }
    }

    fun getCurrentSession(): CloudSession? = sessionStore.loadSession()

    suspend fun getValidAccessToken(): String? {
        if (!SupabaseConfig.isConfigured) return null
        val current = sessionStore.loadSession() ?: return null
        if (!current.isExpired()) return current.accessToken
        if (current.refreshToken.isBlank()) {
            sessionStore.clearSession()
            _authState.value = AuthUiState.SignedOut
            return null
        }
        val refreshed = client.refreshSession(current.refreshToken, current.phoneMasked)
        return refreshed.fold(
            onSuccess = { next ->
                sessionStore.saveSession(next)
                _authState.value = AuthUiState.SignedIn(
                    userId = next.userId,
                    phoneMasked = next.phoneMasked,
                    expiresAtEpochSec = next.expiresAtEpochSec
                )
                next.accessToken
            },
            onFailure = { err ->
                // Preserve stored session when temporarily offline so users stay logged in.
                if (err !is java.io.IOException && err.cause !is java.io.IOException) {
                    sessionStore.clearSession()
                    _authState.value = AuthUiState.SignedOut
                }
                null
            }
        )
    }

    suspend fun sendOtp(rawPhoneInput: String): Result<String> {
        val cfg = SupabaseConfig.current
        if (!cfg.isConfigured) {
            val err = IllegalStateException(cfg.reason ?: "Supabase backend not configured.")
            _authState.value = AuthUiState.NotConfigured(err.message.orEmpty())
            return Result.failure(err)
        }
        val normalized = normalizePhoneE164(rawPhoneInput)
            ?: return Result.failure(
                IllegalArgumentException("Enter a valid phone number (e.g. +8801712345678 or 01712345678).")
            )

        return client.sendPhoneOtp(normalized).fold(
            onSuccess = {
                _authState.value = AuthUiState.OtpSent(
                    phoneE164 = normalized,
                    phoneMasked = maskPhone(normalized)
                )
                Result.success(normalized)
            },
            onFailure = { err ->
                _authState.value = AuthUiState.Error(err.message ?: "Failed to send OTP.")
                Result.failure(err)
            }
        )
    }

    suspend fun verifyOtp(rawPhoneInput: String, otpCode: String): Result<CloudSession> {
        val cfg = SupabaseConfig.current
        if (!cfg.isConfigured) {
            val err = IllegalStateException(cfg.reason ?: "Supabase backend not configured.")
            _authState.value = AuthUiState.NotConfigured(err.message.orEmpty())
            return Result.failure(err)
        }
        val normalized = normalizePhoneE164(rawPhoneInput)
            ?: return Result.failure(IllegalArgumentException("Invalid phone number."))
        val trimmedOtp = otpCode.trim()
        if (!trimmedOtp.matches(Regex("^\\d{6}$"))) {
            return Result.failure(IllegalArgumentException("Enter the 6-digit OTP code."))
        }

        // OTP code is passed directly over HTTPS and never persisted or logged.
        return client.verifyPhoneOtp(normalized, trimmedOtp).fold(
            onSuccess = { session ->
                sessionStore.saveSession(session)
                _authState.value = AuthUiState.SignedIn(
                    userId = session.userId,
                    phoneMasked = session.phoneMasked,
                    expiresAtEpochSec = session.expiresAtEpochSec
                )
                Result.success(session)
            },
            onFailure = { err ->
                _authState.value = AuthUiState.Error(err.message ?: "Invalid or expired OTP.")
                Result.failure(err)
            }
        )
    }

    suspend fun signInWithEmail(rawEmail: String, password: String): Result<CloudSession> {
        val cfg = SupabaseConfig.current
        if (!cfg.isConfigured) {
            val err = IllegalStateException(cfg.reason ?: "Supabase backend not configured.")
            _authState.value = AuthUiState.NotConfigured(err.message.orEmpty())
            return Result.failure(err)
        }
        val email = rawEmail.trim()
        if (!isValidEmail(email)) {
            return Result.failure(IllegalArgumentException("Enter a valid email address."))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
        }

        // Password is sent directly over HTTPS and never stored or logged.
        return client.signInWithEmail(email, password).fold(
            onSuccess = { session ->
                sessionStore.saveSession(session)
                _authState.value = AuthUiState.SignedIn(
                    userId = session.userId,
                    phoneMasked = session.phoneMasked,
                    expiresAtEpochSec = session.expiresAtEpochSec
                )
                Result.success(session)
            },
            onFailure = { err ->
                _authState.value = AuthUiState.Error(err.message ?: "Invalid email or password.")
                Result.failure(err)
            }
        )
    }

    suspend fun signUpWithEmail(rawEmail: String, password: String): Result<EmailSignUpResult> {
        val cfg = SupabaseConfig.current
        if (!cfg.isConfigured) {
            val err = IllegalStateException(cfg.reason ?: "Supabase backend not configured.")
            _authState.value = AuthUiState.NotConfigured(err.message.orEmpty())
            return Result.failure(err)
        }
        val email = rawEmail.trim()
        if (!isValidEmail(email)) {
            return Result.failure(IllegalArgumentException("Enter a valid email address."))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
        }

        return client.signUpWithEmail(email, password).fold(
            onSuccess = { result ->
                when (result) {
                    is EmailSignUpResult.SignedIn -> {
                        sessionStore.saveSession(result.session)
                        _authState.value = AuthUiState.SignedIn(
                            userId = result.session.userId,
                            phoneMasked = result.session.phoneMasked,
                            expiresAtEpochSec = result.session.expiresAtEpochSec
                        )
                    }
                    is EmailSignUpResult.ConfirmationRequired -> {
                        _authState.value = AuthUiState.ConfirmationSent(result.emailMasked)
                    }
                }
                Result.success(result)
            },
            onFailure = { err ->
                _authState.value = AuthUiState.Error(err.message ?: "Could not create account.")
                Result.failure(err)
            }
        )
    }

    suspend fun signOut() {
        val session = sessionStore.loadSession()
        if (session != null && SupabaseConfig.isConfigured) {
            // Best-effort remote revoke; always clear local vault regardless of network.
            client.logout(session.accessToken)
        }
        sessionStore.clearSession()
        sessionStore.setSyncEnabled(false)
        _authState.value = if (SupabaseConfig.isConfigured) {
            AuthUiState.SignedOut
        } else {
            AuthUiState.NotConfigured(SupabaseConfig.current.reason ?: "Not configured")
        }
    }

    fun applyVerifiedSession(session: CloudSession) {
        sessionStore.saveSession(session)
        _authState.value = AuthUiState.SignedIn(
            userId = session.userId,
            phoneMasked = session.phoneMasked,
            expiresAtEpochSec = session.expiresAtEpochSec
        )
    }

    fun clearLocalSessionState() {
        sessionStore.clearSession()
        sessionStore.setSyncEnabled(false)
        _authState.value = if (SupabaseConfig.isConfigured) {
            AuthUiState.SignedOut
        } else {
            AuthUiState.NotConfigured(SupabaseConfig.current.reason ?: "Not configured")
        }
    }

    companion object {
        /**
         * Normalizes Bangladesh local numbers (01XXXXXXXXX -> +8801XXXXXXXXX)
         * and international E.164 numbers (+XXXXXXXX...). Returns null if invalid.
         */
        fun normalizePhoneE164(input: String, defaultCountryCode: String = "+880"): String? {
            val cleaned = input.replace(Regex("[\\s\\-()]"), "")
            if (cleaned.isBlank()) return null

            val candidate = when {
                cleaned.startsWith("+") -> cleaned
                cleaned.startsWith("00") -> "+" + cleaned.drop(2)
                defaultCountryCode == "+880" && cleaned.startsWith("01") && cleaned.length == 11 ->
                    "+880" + cleaned.drop(1)
                defaultCountryCode == "+880" && cleaned.startsWith("8801") && cleaned.length == 13 ->
                    "+$cleaned"
                cleaned.all { it.isDigit() } && cleaned.length in 8..15 ->
                    "$defaultCountryCode${cleaned.trimStart('0')}"
                else -> return null
            }

            return if (candidate.matches(Regex("^\\+[1-9]\\d{7,14}$"))) candidate else null
        }

        /**
         * Masks a phone number for privacy in UI & family member listings (e.g., "+880 •••• 5678").
         */
        fun maskPhone(e164: String): String {
            val digits = e164.filter { it.isDigit() }
            if (digits.length < 4) return "••••"
            val last4 = digits.takeLast(4)
            return if (e164.startsWith("+880")) {
                "+880 •••• $last4"
            } else if (e164.startsWith("+")) {
                val cc = e164.take(minOf(4, e164.length - 4))
                "$cc •••• $last4"
            } else {
                "•••• $last4"
            }
        }

        fun isValidEmail(email: String): Boolean =
            email.trim().matches(Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))

        fun maskEmail(email: String): String {
            val trimmed = email.trim()
            val at = trimmed.indexOf('@')
            if (at <= 0 || at == trimmed.lastIndex) return "••••"
            val local = trimmed.substring(0, at)
            val domain = trimmed.substring(at)
            val prefix = local.take(minOf(2, local.length))
            return "$prefix•••$domain"
        }
    }
}
