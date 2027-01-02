package com.example.security

import android.content.Context
import android.util.Base64
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class CredentialVaultSummary(
    val hasCredentialVerifierHash: Boolean = false,
    val credentialVerifierPreview: String = "",
    val sshKeyType: String = "",
    val sshFingerprintSha256: String = "",
    val updatedAtEpochMs: Long = 0L
)

/**
 * Cryptographic credential helper for real salted PBKDF2-HMAC-SHA256 password verification hashes
 * and OpenSSH SHA-256 public key fingerprints, stored strictly encrypted inside Android Keystore.
 *
 * Security guarantee: Plaintext passwords or raw private keys are NEVER persisted on disk.
 */
object CredentialSecurityHelper {
    private const val PREFS_NAME = "my_finance_cred_vault"
    private const val KEY_CRED_SUMMARY_ENC = "cred_summary_ks1"
    private const val PBKDF2_ITERATIONS = 120_000
    private const val HASH_BITS = 256
    private const val SALT_BYTES = 16

    private val SSH_KEY_REGEX = Regex(
        """^(ssh-ed25519|ssh-rsa|ecdsa-sha2-nistp256|ecdsa-sha2-nistp384|ecdsa-sha2-nistp521|sk-ssh-ed25519@openssh\.com)\s+([A-Za-z0-9+/=]+)(?:\s+.*)?$"""
    )

    fun computeOpenSshFingerprintSha256(rawPublicKey: String): Pair<String, String>? {
        val trimmed = rawPublicKey.trim()
        val match = SSH_KEY_REGEX.matchEntire(trimmed) ?: return null
        val keyType = match.groupValues[1]
        val base64Body = match.groupValues[2]
        val keyBytes = try {
            decodeBase64Strict(base64Body)
        } catch (_: Exception) {
            return null
        }
        if (keyBytes.isEmpty()) return null
        val digest = MessageDigest.getInstance("SHA-256").digest(keyBytes)
        val fpBody = encodeBase64NoPadding(digest)
        return keyType to "SHA256:$fpBody"
    }

    fun hashPasswordSaltedPbkdf2(password: String, salt: ByteArray = generateSalt()): String {
        val spec = PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, HASH_BITS)
        val derived = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        val saltHex = salt.joinToString("") { "%02x".format(it) }
        val hashHex = derived.joinToString("") { "%02x".format(it) }
        return "pbkdf2_sha256\$$PBKDF2_ITERATIONS\$$saltHex\$$hashHex"
    }

    fun verifyPasswordSaltedPbkdf2(password: String, encodedVerifier: String): Boolean {
        val parts = encodedVerifier.split('$')
        if (parts.size != 4 || parts[0] != "pbkdf2_sha256") return false
        val iterations = parts[1].toIntOrNull() ?: return false
        val salt = hexToBytes(parts[2]) ?: return false
        val expected = hexToBytes(parts[3]) ?: return false
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, expected.size * 8)
        val actual = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return MessageDigest.isEqual(expected, actual)
    }

    fun saveEncryptedCredentialMetadata(
        context: Context,
        passwordForHash: String?,
        sshPublicKey: String?
    ): Result<CredentialVaultSummary> = runCatching {
        val current = loadSummary(context)

        var verifierHash = readRawStoredVerifier(context)
        var preview = current.credentialVerifierPreview
        if (!passwordForHash.isNullOrBlank()) {
            require(passwordForHash.length >= 6) { "Password must be at least 6 characters." }
            verifierHash = hashPasswordSaltedPbkdf2(passwordForHash)
            preview = "PBKDF2-SHA256 (${verifierHash.substringAfterLast('$').take(12)}…)"
        }

        var sshType = current.sshKeyType
        var sshFp = current.sshFingerprintSha256
        val cleanSsh = sshPublicKey?.trim().orEmpty()
        if (cleanSsh.isNotEmpty()) {
            val parsed = computeOpenSshFingerprintSha256(cleanSsh)
                ?: throw IllegalArgumentException("Enter a valid OpenSSH public key (ssh-ed25519 or ssh-rsa).")
            sshType = parsed.first
            sshFp = parsed.second
        }

        val now = System.currentTimeMillis()
        val payload = JSONObject().apply {
            put("verifierHash", verifierHash)
            put("preview", preview)
            put("sshKeyType", sshType)
            put("sshFingerprintSha256", sshFp)
            put("updatedAtEpochMs", now)
        }.toString()

        val encrypted = KeystoreCryptoHelper.encryptString(payload)
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (encrypted != null) {
            prefs.edit().putString(KEY_CRED_SUMMARY_ENC, encrypted).apply()
        } else {
            // Never store raw verifier unencrypted if Keystore is unavailable; keep summary only in memory.
            inMemorySummary = CredentialVaultSummary(
                hasCredentialVerifierHash = verifierHash.isNotBlank(),
                credentialVerifierPreview = preview,
                sshKeyType = sshType,
                sshFingerprintSha256 = sshFp,
                updatedAtEpochMs = now
            )
            inMemoryVerifier = verifierHash
        }

        CredentialVaultSummary(
            hasCredentialVerifierHash = verifierHash.isNotBlank(),
            credentialVerifierPreview = preview,
            sshKeyType = sshType,
            sshFingerprintSha256 = sshFp,
            updatedAtEpochMs = now
        )
    }

    fun verifyStoredCredentialPassword(context: Context, candidatePassword: String): Boolean {
        val stored = readRawStoredVerifier(context)
        if (stored.isBlank()) return false
        return verifyPasswordSaltedPbkdf2(candidatePassword, stored)
    }

    fun loadSummary(context: Context): CredentialVaultSummary {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val encrypted = prefs.getString(KEY_CRED_SUMMARY_ENC, null)
        if (encrypted.isNullOrBlank()) return inMemorySummary
        val decrypted = KeystoreCryptoHelper.decryptString(encrypted) ?: return CredentialVaultSummary()
        return try {
            val obj = JSONObject(decrypted)
            val hash = obj.optString("verifierHash", "")
            CredentialVaultSummary(
                hasCredentialVerifierHash = hash.isNotBlank(),
                credentialVerifierPreview = obj.optString("preview", ""),
                sshKeyType = obj.optString("sshKeyType", ""),
                sshFingerprintSha256 = obj.optString("sshFingerprintSha256", ""),
                updatedAtEpochMs = obj.optLong("updatedAtEpochMs", 0L)
            )
        } catch (_: Exception) {
            CredentialVaultSummary()
        }
    }

    private fun readRawStoredVerifier(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val encrypted = prefs.getString(KEY_CRED_SUMMARY_ENC, null)
        if (encrypted.isNullOrBlank()) return inMemoryVerifier
        val decrypted = KeystoreCryptoHelper.decryptString(encrypted) ?: return ""
        return runCatching { JSONObject(decrypted).optString("verifierHash", "") }.getOrDefault("")
    }

    private fun generateSalt(): ByteArray {
        val bytes = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(bytes)
        return bytes
    }

    private fun hexToBytes(hex: String): ByteArray? {
        if (hex.isEmpty() || hex.length % 2 != 0) return null
        return try {
            ByteArray(hex.length / 2) { i ->
                hex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun decodeBase64Strict(input: String): ByteArray = try {
        Base64.decode(input, Base64.DEFAULT)
    } catch (_: Throwable) {
        java.util.Base64.getDecoder().decode(input)
    }

    private fun encodeBase64NoPadding(bytes: ByteArray): String = try {
        Base64.encodeToString(bytes, Base64.NO_WRAP or Base64.NO_PADDING)
    } catch (_: Throwable) {
        java.util.Base64.getEncoder().withoutPadding().encodeToString(bytes)
    }

    @Volatile
    private var inMemorySummary = CredentialVaultSummary()

    @Volatile
    private var inMemoryVerifier = ""
}
