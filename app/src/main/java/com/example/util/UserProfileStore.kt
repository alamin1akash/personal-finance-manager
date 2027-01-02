package com.example.util

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class UserRoleBadge(val id: String, val labelEn: String, val labelBn: String) {
    ADMIN("admin", "Admin", "অ্যাডমিন"),
    MEMBER("member", "Member", "সদস্য"),
    FAMILY("family", "Family", "পরিবার");

    companion object {
        fun fromId(id: String?): UserRoleBadge = entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: MEMBER
    }
}

data class UserProfile(
    val userId: String = DEFAULT_USER_ID,
    val fullName: String = "My Finance User",
    val username: String = "myfinance",
    val email: String = "",
    val phone: String = "",
    val avatarPath: String? = null,
    val role: UserRoleBadge = UserRoleBadge.MEMBER,
    val createdAtEpochMs: Long = System.currentTimeMillis()
) {
    val initials: String
        get() {
            val parts = fullName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            return when {
                parts.size >= 2 -> "${parts[0].first()}${parts[1].first()}".uppercase(Locale.US)
                parts.size == 1 -> parts[0].take(2).uppercase(Locale.US)
                else -> "MF"
            }
        }

    fun formattedMemberSince(isBn: Boolean): String {
        val pattern = "MMM yyyy"
        val formatted = SimpleDateFormat(pattern, Locale.US).format(Date(createdAtEpochMs))
        return if (isBn) CurrencyFormatter.toBengaliDigits(formatted) else formatted
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("userId", userId)
        put("fullName", fullName)
        put("username", username)
        put("email", email)
        put("phone", phone)
        put("avatarPath", avatarPath ?: "")
        put("role", role.id)
        put("createdAtEpochMs", createdAtEpochMs)
    }

    companion object {
        const val DEFAULT_USER_ID = "local_default"

        fun fromJson(raw: String?, fallbackUserId: String = DEFAULT_USER_ID): UserProfile {
            if (raw.isNullOrBlank()) return UserProfile(userId = fallbackUserId)
            return runCatching {
                val obj = JSONObject(raw)
                val avatar = obj.optString("avatarPath", "").takeIf { it.isNotBlank() }
                val (cleanEmail, cleanPhone) = sanitizeContactPair(
                    rawEmail = obj.optString("email", ""),
                    rawPhone = obj.optString("phone", "")
                )
                UserProfile(
                    userId = obj.optString("userId", fallbackUserId).ifBlank { fallbackUserId },
                    fullName = obj.optString("fullName", "My Finance User").ifBlank { "My Finance User" },
                    username = obj.optString("username", "myfinance").ifBlank { "myfinance" },
                    email = cleanEmail,
                    phone = cleanPhone,
                    avatarPath = avatar,
                    role = UserRoleBadge.fromId(obj.optString("role")),
                    createdAtEpochMs = obj.optLong("createdAtEpochMs", System.currentTimeMillis())
                )
            }.getOrDefault(UserProfile(userId = fallbackUserId))
        }

        fun isValidEmailAddress(raw: String): Boolean {
            val trimmed = raw.trim()
            return trimmed.matches(Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))
        }

        fun isValidPhoneNumber(raw: String): Boolean {
            val trimmed = raw.trim()
            if (trimmed.isEmpty() || trimmed.contains("@") || trimmed.any { it.isLetter() }) return false
            if (!trimmed.matches(Regex("^[+0-9\\s()\\-•*]+$"))) return false
            val digitCount = trimmed.count { it.isDigit() }
            return digitCount in 4..18
        }

        fun sanitizeContactPair(rawEmail: String, rawPhone: String): Pair<String, String> {
            val trimmedEmail = rawEmail.trim()
            val trimmedPhone = rawPhone.trim()
            val emailHasAt = trimmedEmail.contains("@")
            val phoneHasAt = trimmedPhone.contains("@")
            val emailLooksPhone = trimmedEmail.isNotBlank() && !emailHasAt && isValidPhoneNumber(trimmedEmail)
            val phoneLooksPhone = trimmedPhone.isNotBlank() && !phoneHasAt && isValidPhoneNumber(trimmedPhone)

            val resolvedEmail = when {
                emailHasAt -> trimmedEmail
                phoneHasAt -> trimmedPhone
                !emailLooksPhone -> trimmedEmail
                else -> ""
            }
            val resolvedPhone = when {
                phoneLooksPhone -> trimmedPhone
                emailLooksPhone -> trimmedEmail
                !phoneHasAt -> trimmedPhone
                else -> ""
            }
            return resolvedEmail to resolvedPhone
        }
    }
}

/**
 * Per-user isolated profile storage backed by SharedPreferences and app-internal avatar files.
 * Survives logout/login and keeps each authenticated user's profile strictly isolated.
 */
class UserProfileStore(private val context: Context) {
    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getActiveUserId(): String =
        prefs.getString(KEY_ACTIVE_USER_ID, UserProfile.DEFAULT_USER_ID)
            ?.takeIf { it.isNotBlank() } ?: UserProfile.DEFAULT_USER_ID

    fun setActiveUserId(userId: String) {
        val safe = sanitizeUserId(userId)
        prefs.edit().putString(KEY_ACTIVE_USER_ID, safe).apply()
    }

    fun loadProfile(userId: String = getActiveUserId()): UserProfile {
        val safe = sanitizeUserId(userId)
        val raw = prefs.getString(profileKey(safe), null)
        return UserProfile.fromJson(raw, fallbackUserId = safe)
    }

    fun saveProfile(profile: UserProfile) {
        val safe = sanitizeUserId(profile.userId)
        val sanitized = profile.copy(userId = safe)
        prefs.edit().putString(profileKey(safe), sanitized.toJson().toString()).apply()
    }

    fun getUserLanguage(userId: String = getActiveUserId()): AppLanguage {
        val safe = sanitizeUserId(userId)
        val raw = prefs.getString(langKey(safe), AppLanguage.EN.name)
        return AppLanguage.fromCodeOrName(raw)
    }

    fun setUserLanguage(lang: AppLanguage, userId: String = getActiveUserId()) {
        val safe = sanitizeUserId(userId)
        prefs.edit().putString(langKey(safe), lang.name).apply()
    }

    /**
     * Copies a picked Photo Picker image URI safely into internal per-user avatar storage.
     * No broad storage permissions required.
     */
    fun saveAvatarFromUri(uri: Uri, userId: String = getActiveUserId()): String? {
        val safe = sanitizeUserId(userId)
        return runCatching {
            val dir = File(appContext.filesDir, "avatars").apply { mkdirs() }
            val dest = File(dir, "avatar_${safe}.jpg")
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: return null
            // Update stored timestamped reference by removing old cached copies? File path stays deterministic
            dest.absolutePath
        }.getOrNull()
    }

    fun removeAvatar(userId: String = getActiveUserId()) {
        val safe = sanitizeUserId(userId)
        runCatching {
            File(appContext.filesDir, "avatars/avatar_${safe}.jpg").delete()
        }
        val current = loadProfile(safe)
        saveProfile(current.copy(avatarPath = null))
    }

    private fun profileKey(userId: String) = "profile_$userId"
    private fun langKey(userId: String) = "lang_$userId"

    companion object {
        private const val PREFS_NAME = "my_finance_user_profiles"
        private const val KEY_ACTIVE_USER_ID = "active_user_id"

        fun sanitizeUserId(raw: String): String {
            val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_")
            return cleaned.ifBlank { UserProfile.DEFAULT_USER_ID }
        }
    }
}

/**
 * Reactive controller for active user profile state with strict user switching support.
 */
class UserProfileManager(val store: UserProfileStore) {
    private val _activeUserId = MutableStateFlow(store.getActiveUserId())
    val activeUserId: StateFlow<String> = _activeUserId.asStateFlow()

    private val _profile = MutableStateFlow(store.loadProfile(_activeUserId.value))
    val profile: StateFlow<UserProfile> = _profile.asStateFlow()

    fun switchUser(
        userId: String,
        role: UserRoleBadge = UserRoleBadge.MEMBER,
        emailHint: String = "",
        phoneHint: String = "",
        displayNameHint: String = ""
    ): UserProfile {
        val safe = UserProfileStore.sanitizeUserId(userId)
        store.setActiveUserId(safe)
        _activeUserId.value = safe
        val existing = store.loadProfile(safe)
        val (cleanHintEmail, cleanHintPhone) = UserProfile.sanitizeContactPair(emailHint, phoneHint)
        val (mergedEmail, mergedPhone) = UserProfile.sanitizeContactPair(
            rawEmail = existing.email.ifBlank { cleanHintEmail },
            rawPhone = existing.phone.ifBlank { cleanHintPhone }
        )
        val merged = existing.copy(
            userId = safe,
            role = role,
            email = mergedEmail,
            phone = mergedPhone,
            fullName = if (existing.fullName == "My Finance User" && displayNameHint.isNotBlank()) displayNameHint else existing.fullName
        )
        store.saveProfile(merged)
        _profile.value = merged
        return merged
    }

    fun updateProfile(
        fullName: String,
        username: String,
        email: String,
        phone: String,
        avatarPath: String? = _profile.value.avatarPath
    ): UserProfile {
        val (cleanEmail, cleanPhone) = UserProfile.sanitizeContactPair(email, phone)
        val next = _profile.value.copy(
            fullName = fullName.trim().ifBlank { _profile.value.fullName },
            username = username.trim().removePrefix("@").ifBlank { _profile.value.username },
            email = cleanEmail,
            phone = cleanPhone,
            avatarPath = avatarPath
        )
        store.saveProfile(next)
        _profile.value = next
        return next
    }

    fun updateAvatarFromUri(uri: Uri): String? {
        val savedPath = store.saveAvatarFromUri(uri, _activeUserId.value) ?: return null
        val next = _profile.value.copy(avatarPath = savedPath)
        store.saveProfile(next)
        _profile.value = next
        return savedPath
    }

    fun clearAvatar() {
        store.removeAvatar(_activeUserId.value)
        _profile.value = store.loadProfile(_activeUserId.value)
    }

    fun updateRole(role: UserRoleBadge) {
        val next = _profile.value.copy(role = role)
        store.saveProfile(next)
        _profile.value = next
    }
}
