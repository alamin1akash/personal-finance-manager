package com.example.cloud

import android.content.Context
import android.content.SharedPreferences
import com.example.security.KeystoreCryptoHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Server-verified application access roles.
 * Never trusted from client preferences — verified exclusively via Supabase RPC `get_my_access_role`.
 */
enum class AppAccessRole {
    SUPER_ADMIN,
    FAMILY_OWNER,
    FAMILY_MEMBER;

    companion object {
        fun fromServerString(value: String): AppAccessRole = when (value.uppercase()) {
            "SUPER_ADMIN" -> SUPER_ADMIN
            "FAMILY_OWNER" -> FAMILY_OWNER
            else -> FAMILY_MEMBER
        }
    }
}

data class VerifiedRoleInfo(
    val userId: String,
    val role: AppAccessRole,
    val isRestricted: Boolean = false,
    val restrictionReason: String = ""
)

data class AdminFamilySummary(
    val id: String,
    val name: String,
    val currency: String,
    val isArchived: Boolean,
    val ownerUserId: String,
    val ownerName: String,
    val activeMemberCount: Long,
    val sharedWalletCount: Long,
    val sharedBalancePoysha: Long,
    val createdAt: String
)

data class AdminMemberSummary(
    val memberId: String,
    val userId: String,
    val displayName: String,
    val phoneMasked: String,
    val role: String,
    val status: String,
    val isRestricted: Boolean
)

data class AdminWalletSummary(
    val id: String,
    val name: String,
    val accountType: String,
    val ownershipMode: String,
    val balancePoysha: Long,
    val isArchived: Boolean
)

data class AdminFamilyOverview(
    val familyId: String,
    val familyName: String,
    val currency: String,
    val members: List<AdminMemberSummary>,
    val wallets: List<AdminWalletSummary>,
    val transactionCount: Long,
    val pendingAllowances: Long,
    val pendingRequests: Long
)

data class AdminSystemStatus(
    val totalFamilies: Long,
    val totalProfiles: Long,
    val activeDevices: Long,
    val revokedDevices: Long,
    val pendingAllowances: Long,
    val pendingRequests: Long,
    val adminAuditCount: Long,
    val serverTime: String
)

data class AdminAuditRecord(
    val id: String,
    val adminUserId: String,
    val adminName: String,
    val action: String,
    val targetFamilyId: String,
    val targetFamilyName: String,
    val targetUserId: String,
    val summary: String,
    val createdAt: String
)

data class AdminUserRecord(
    val userId: String,
    val email: String,
    val displayName: String,
    val role: String,
    val isRestricted: Boolean,
    val hasPasswordHash: Boolean,
    val passwordAlgo: String,
    val sshFingerprintSha256: String,
    val createdAt: String,
    val lastSignInAt: String
)

sealed interface AdminAuthState {
    data class NotConfigured(val reason: String) : AdminAuthState
    data object SignedOut : AdminAuthState
    data object Verifying : AdminAuthState
    data class Authorized(
        val userId: String,
        val emailMasked: String,
        val role: AppAccessRole,
        val expiresAtEpochSec: Long
    ) : AdminAuthState
    data class Denied(val message: String) : AdminAuthState
}

/**
 * Separate hardware-backed Android Keystore AES-256-GCM session vault exclusively for SUPER_ADMIN.
 * Completely isolated from the ordinary Family session vault (`finance_manager_auth_vault`)
 * and excluded from Android Auto Backup & device-to-device transfer.
 */
class AdminSessionStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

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
            prefs.edit().putString(KEY_ADMIN_SESSION_ENC, encrypted).apply()
            true
        } else {
            // Never persist unencrypted admin bearer tokens on disk.
            inMemoryFallback = session
            false
        }
    }

    fun loadSession(): CloudSession? {
        val encrypted = prefs.getString(KEY_ADMIN_SESSION_ENC, null)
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

    fun clearSession() {
        inMemoryFallback = null
        prefs.edit().remove(KEY_ADMIN_SESSION_ENC).apply()
    }

    companion object {
        const val PREFS_NAME = "finance_manager_admin_vault"
        private const val KEY_ADMIN_SESSION_ENC = "admin_session_ks1"

        @Volatile
        private var inMemoryFallback: CloudSession? = null
    }
}

/**
 * Abstraction for server-side Admin operations so authorization logic can be thoroughly unit-tested.
 */
interface AdminGateway {
    val isConfigured: Boolean
    suspend fun signInAdmin(email: String, password: String): Result<CloudSession>
    suspend fun refreshSession(refreshToken: String, maskedIdentity: String): Result<CloudSession>
    suspend fun logout(accessToken: String): Result<Unit>
    suspend fun fetchMyAccessRole(accessToken: String): Result<VerifiedRoleInfo>
    suspend fun listFamilies(accessToken: String): Result<List<AdminFamilySummary>>
    suspend fun createFamily(accessToken: String, name: String, currency: String = "BDT"): Result<AdminFamilySummary>
    suspend fun getFamilyOverview(accessToken: String, familyId: String): Result<AdminFamilyOverview>
    suspend fun setMemberRole(accessToken: String, familyId: String, targetUserId: String, newRole: String): Result<Unit>
    suspend fun removeFamilyMember(accessToken: String, familyId: String, targetUserId: String): Result<Unit>
    suspend fun setUserRestriction(accessToken: String, targetUserId: String, restricted: Boolean, reason: String): Result<Unit>
    suspend fun getSystemStatus(accessToken: String): Result<AdminSystemStatus>
    suspend fun getAuditLogs(accessToken: String, limit: Int = 100): Result<List<AdminAuditRecord>>
    suspend fun createFamilyInvitation(
        accessToken: String,
        familyId: String,
        role: String = "OWNER",
        expiresInHours: Int = 48
    ): Result<String> = Result.failure(UnsupportedOperationException("Invitations not implemented for this gateway."))
    suspend fun listUsers(accessToken: String): Result<List<AdminUserRecord>> = Result.success(emptyList())
    suspend fun setAppRole(accessToken: String, targetUserId: String, newRole: String): Result<Unit> =
        Result.failure(UnsupportedOperationException("Role updates not implemented for this gateway."))
}

class SupabaseAdminGateway(
    private val client: SupabaseClient = SupabaseClient()
) : AdminGateway {
    override val isConfigured: Boolean
        get() = client.isConfigured

    override suspend fun signInAdmin(email: String, password: String): Result<CloudSession> =
        client.signInWithEmail(email, password)

    override suspend fun refreshSession(refreshToken: String, maskedIdentity: String): Result<CloudSession> =
        client.refreshSession(refreshToken, maskedIdentity)

    override suspend fun logout(accessToken: String): Result<Unit> =
        client.logout(accessToken)

    override suspend fun fetchMyAccessRole(accessToken: String): Result<VerifiedRoleInfo> =
        client.callRpcJson("get_my_access_role", accessToken, JSONObject()).mapCatching { raw ->
            val obj = JSONObject(raw)
            VerifiedRoleInfo(
                userId = obj.optString("userId", ""),
                role = AppAccessRole.fromServerString(obj.optString("role", "FAMILY_MEMBER")),
                isRestricted = obj.optBoolean("isRestricted", false),
                restrictionReason = obj.optString("restrictionReason", "")
            )
        }

    override suspend fun listFamilies(accessToken: String): Result<List<AdminFamilySummary>> =
        client.callRpcJson("admin_list_families", accessToken, JSONObject()).mapCatching { raw ->
            val arr = JSONObject(raw).optJSONArray("families") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        AdminFamilySummary(
                            id = o.optString("id"),
                            name = o.optString("name"),
                            currency = o.optString("currency", "BDT"),
                            isArchived = o.optBoolean("isArchived", false),
                            ownerUserId = o.optString("ownerUserId"),
                            ownerName = o.optString("ownerName", "Owner"),
                            activeMemberCount = o.optLong("activeMemberCount", 0L),
                            sharedWalletCount = o.optLong("sharedWalletCount", 0L),
                            sharedBalancePoysha = o.optLong("sharedBalancePoysha", 0L),
                            createdAt = o.optString("createdAt")
                        )
                    )
                }
            }
        }

    override suspend fun createFamily(
        accessToken: String,
        name: String,
        currency: String
    ): Result<AdminFamilySummary> =
        client.callRpcJson(
            "admin_create_family",
            accessToken,
            JSONObject()
                .put("p_name", name.trim())
                .put("p_currency", currency.trim().uppercase().ifBlank { "BDT" })
        ).mapCatching { raw ->
            val o = JSONObject(raw)
            AdminFamilySummary(
                id = o.optString("id"),
                name = o.optString("name"),
                currency = o.optString("currency", "BDT"),
                isArchived = o.optBoolean("isArchived", false),
                ownerUserId = o.optString("ownerUserId"),
                ownerName = o.optString("ownerName", "Admin"),
                activeMemberCount = o.optLong("activeMemberCount", 1L),
                sharedWalletCount = o.optLong("sharedWalletCount", 0L),
                sharedBalancePoysha = o.optLong("sharedBalancePoysha", 0L),
                createdAt = o.optString("createdAt")
            )
        }

    override suspend fun getFamilyOverview(accessToken: String, familyId: String): Result<AdminFamilyOverview> =
        client.callRpcJson(
            "admin_get_family_overview",
            accessToken,
            JSONObject().put("p_family_id", familyId)
        ).mapCatching { raw ->
            val obj = JSONObject(raw)
            val membersArr = obj.optJSONArray("members") ?: JSONArray()
            val walletsArr = obj.optJSONArray("wallets") ?: JSONArray()
            AdminFamilyOverview(
                familyId = obj.optString("familyId"),
                familyName = obj.optString("familyName"),
                currency = obj.optString("currency", "BDT"),
                members = buildList {
                    for (i in 0 until membersArr.length()) {
                        val m = membersArr.optJSONObject(i) ?: continue
                        add(
                            AdminMemberSummary(
                                memberId = m.optString("memberId"),
                                userId = m.optString("userId"),
                                displayName = m.optString("displayName"),
                                phoneMasked = m.optString("phoneMasked"),
                                role = m.optString("role", "MEMBER"),
                                status = m.optString("status", "ACTIVE"),
                                isRestricted = m.optBoolean("isRestricted", false)
                            )
                        )
                    }
                },
                wallets = buildList {
                    for (i in 0 until walletsArr.length()) {
                        val w = walletsArr.optJSONObject(i) ?: continue
                        add(
                            AdminWalletSummary(
                                id = w.optString("id"),
                                name = w.optString("name"),
                                accountType = w.optString("accountType", "BANK"),
                                ownershipMode = w.optString("ownershipMode", "SHARED"),
                                balancePoysha = w.optLong("balancePoysha", 0L),
                                isArchived = w.optBoolean("isArchived", false)
                            )
                        )
                    }
                },
                transactionCount = obj.optLong("transactionCount", 0L),
                pendingAllowances = obj.optLong("pendingAllowances", 0L),
                pendingRequests = obj.optLong("pendingRequests", 0L)
            )
        }

    override suspend fun setMemberRole(
        accessToken: String,
        familyId: String,
        targetUserId: String,
        newRole: String
    ): Result<Unit> = client.callRpcJson(
        "admin_set_member_role",
        accessToken,
        JSONObject()
            .put("p_family_id", familyId)
            .put("p_target_user_id", targetUserId)
            .put("p_new_role", newRole)
    ).map { Unit }

    override suspend fun removeFamilyMember(
        accessToken: String,
        familyId: String,
        targetUserId: String
    ): Result<Unit> = client.callRpcJson(
        "admin_remove_family_member",
        accessToken,
        JSONObject()
            .put("p_family_id", familyId)
            .put("p_target_user_id", targetUserId)
    ).map { Unit }

    override suspend fun setUserRestriction(
        accessToken: String,
        targetUserId: String,
        restricted: Boolean,
        reason: String
    ): Result<Unit> = client.callRpcJson(
        "admin_set_user_restriction",
        accessToken,
        JSONObject()
            .put("p_target_user_id", targetUserId)
            .put("p_restricted", restricted)
            .put("p_reason", reason)
    ).map { Unit }

    override suspend fun getSystemStatus(accessToken: String): Result<AdminSystemStatus> =
        client.callRpcJson("admin_get_system_status", accessToken, JSONObject()).mapCatching { raw ->
            val obj = JSONObject(raw)
            AdminSystemStatus(
                totalFamilies = obj.optLong("totalFamilies", 0L),
                totalProfiles = obj.optLong("totalProfiles", 0L),
                activeDevices = obj.optLong("activeDevices", 0L),
                revokedDevices = obj.optLong("revokedDevices", 0L),
                pendingAllowances = obj.optLong("pendingAllowances", 0L),
                pendingRequests = obj.optLong("pendingRequests", 0L),
                adminAuditCount = obj.optLong("adminAuditCount", 0L),
                serverTime = obj.optString("serverTime")
            )
        }

    override suspend fun getAuditLogs(accessToken: String, limit: Int): Result<List<AdminAuditRecord>> =
        client.callRpcJson(
            "admin_get_audit_logs",
            accessToken,
            JSONObject().put("p_limit", limit)
        ).mapCatching { raw ->
            val arr = JSONObject(raw).optJSONArray("logs") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        AdminAuditRecord(
                            id = o.optString("id"),
                            adminUserId = o.optString("adminUserId"),
                            adminName = o.optString("adminName", "Admin"),
                            action = o.optString("action"),
                            targetFamilyId = o.optString("targetFamilyId"),
                            targetFamilyName = o.optString("targetFamilyName"),
                            targetUserId = o.optString("targetUserId"),
                            summary = o.optString("summary"),
                            createdAt = o.optString("createdAt")
                        )
                    )
                }
            }
        }

    override suspend fun createFamilyInvitation(
        accessToken: String,
        familyId: String,
        role: String,
        expiresInHours: Int
    ): Result<String> = client.callRpcJson(
        "create_family_invitation",
        accessToken,
        JSONObject()
            .put("p_family_id", familyId)
            .put("p_role", role.uppercase().takeIf { it in setOf("OWNER", "ADMIN", "MEMBER") } ?: "MEMBER")
            .put("p_expires_in_hours", expiresInHours.coerceIn(1, 168))
            .put("p_single_use", true)
    ).mapCatching { raw ->
        val obj = JSONObject(raw)
        obj.optString("code").ifBlank { throw IllegalStateException("Server did not return an invite code.") }
    }

    override suspend fun listUsers(accessToken: String): Result<List<AdminUserRecord>> =
        client.callRpcJson("admin_list_users", accessToken, JSONObject()).mapCatching { raw ->
            val arr = JSONObject(raw).optJSONArray("users") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        AdminUserRecord(
                            userId = o.optString("userId"),
                            email = o.optString("email"),
                            displayName = o.optString("displayName").ifBlank { "User" },
                            role = o.optString("role", "FAMILY_MEMBER"),
                            isRestricted = o.optBoolean("isRestricted", false),
                            hasPasswordHash = o.optBoolean("hasPasswordHash", false),
                            passwordAlgo = o.optString("passwordAlgo", "bcrypt"),
                            sshFingerprintSha256 = o.optString("sshFingerprintSha256"),
                            createdAt = o.optString("createdAt"),
                            lastSignInAt = o.optString("lastSignInAt")
                        )
                    )
                }
            }
        }

    override suspend fun setAppRole(
        accessToken: String,
        targetUserId: String,
        newRole: String
    ): Result<Unit> = client.callRpcJson(
        "admin_set_app_role",
        accessToken,
        JSONObject()
            .put("p_target_user_id", targetUserId)
            .put("p_new_role", newRole.trim().uppercase())
    ).map { Unit }
}

/**
 * Manages separate SUPER_ADMIN authentication with mandatory server-side role verification.
 * Any user whose server-verified role is not SUPER_ADMIN (or is restricted) is rejected
 * immediately and their admin session is wiped.
 */
class AdminAuthManager(
    private val sessionStore: AdminSessionStore,
    private val gateway: AdminGateway = SupabaseAdminGateway()
) {
    private val _state = MutableStateFlow<AdminAuthState>(initialState())
    val state: StateFlow<AdminAuthState> = _state.asStateFlow()

    private fun initialState(): AdminAuthState {
        if (!gateway.isConfigured) {
            return AdminAuthState.NotConfigured("Supabase backend is not configured.")
        }
        val restored = sessionStore.loadSession() ?: return AdminAuthState.SignedOut
        return if (restored.isExpired() && restored.refreshToken.isBlank()) {
            AdminAuthState.SignedOut
        } else {
            // Re-verification / silent refresh happens on launch via getValidAccessToken() or restoreAndVerifySession().
            AdminAuthState.Authorized(
                userId = restored.userId,
                emailMasked = restored.phoneMasked,
                role = AppAccessRole.SUPER_ADMIN,
                expiresAtEpochSec = restored.expiresAtEpochSec
            )
        }
    }

    fun hasRestorableSession(): Boolean =
        gateway.isConfigured && sessionStore.loadSession()?.let { !it.isExpired() } == true

    suspend fun getValidAccessToken(): String? {
        if (!gateway.isConfigured) return null
        val current = sessionStore.loadSession() ?: return null
        if (!current.isExpired()) return current.accessToken
        if (current.refreshToken.isBlank()) {
            signOut()
            return null
        }
        return gateway.refreshSession(current.refreshToken, current.phoneMasked).fold(
            onSuccess = { next ->
                val verified = gateway.fetchMyAccessRole(next.accessToken).getOrNull()
                if (verified == null || verified.role != AppAccessRole.SUPER_ADMIN || verified.isRestricted) {
                    sessionStore.clearSession()
                    _state.value = AdminAuthState.Denied("Admin privileges revoked or expired.")
                    null
                } else {
                    sessionStore.saveSession(next)
                    _state.value = AdminAuthState.Authorized(
                        userId = next.userId,
                        emailMasked = next.phoneMasked,
                        role = verified.role,
                        expiresAtEpochSec = next.expiresAtEpochSec
                    )
                    next.accessToken
                }
            },
            onFailure = { err ->
                // Preserve stored session on transient network failure; clear on real auth/revocation errors.
                if (err !is java.io.IOException && err.cause !is java.io.IOException) {
                    sessionStore.clearSession()
                    _state.value = AdminAuthState.SignedOut
                }
                null
            }
        )
    }

    suspend fun restoreAndVerifySession(): Result<VerifiedRoleInfo> {
        val token = getValidAccessToken()
            ?: return Result.failure(IllegalStateException("Admin session expired. Please sign in again."))
        return gateway.fetchMyAccessRole(token).fold(
            onSuccess = { info ->
                if (info.role != AppAccessRole.SUPER_ADMIN || info.isRestricted) {
                    sessionStore.clearSession()
                    val msg = if (info.isRestricted) "This admin account is restricted." else "Access denied: SUPER_ADMIN role required."
                    _state.value = AdminAuthState.Denied(msg)
                    Result.failure(SecurityException(msg))
                } else {
                    Result.success(info)
                }
            },
            onFailure = { err ->
                if (err !is java.io.IOException && err.cause !is java.io.IOException) {
                    sessionStore.clearSession()
                    _state.value = AdminAuthState.Denied(err.message ?: "Unable to verify admin role.")
                }
                Result.failure(err)
            }
        )
    }

    suspend fun signInAsAdmin(rawEmail: String, password: String): Result<VerifiedRoleInfo> {
        if (!gateway.isConfigured) {
            val err = IllegalStateException("Supabase backend is not configured.")
            _state.value = AdminAuthState.NotConfigured(err.message.orEmpty())
            return Result.failure(err)
        }
        val email = rawEmail.trim()
        if (!PhoneAuthManager.isValidEmail(email)) {
            return Result.failure(IllegalArgumentException("Enter a valid admin email address."))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
        }

        _state.value = AdminAuthState.Verifying
        val session = gateway.signInAdmin(email, password).getOrElse { err ->
            val msg = err.message ?: "Invalid admin credentials."
            _state.value = AdminAuthState.Denied(msg)
            return Result.failure(err)
        }

        val roleInfo = gateway.fetchMyAccessRole(session.accessToken).getOrElse { err ->
            // Always revoke & clear session if server role check fails
            gateway.logout(session.accessToken)
            sessionStore.clearSession()
            val msg = err.message ?: "Could not verify SUPER_ADMIN privileges on server."
            _state.value = AdminAuthState.Denied(msg)
            return Result.failure(err)
        }

        if (roleInfo.role != AppAccessRole.SUPER_ADMIN || roleInfo.isRestricted) {
            gateway.logout(session.accessToken)
            sessionStore.clearSession()
            val msg = if (roleInfo.isRestricted) {
                "Access denied: this account is currently restricted."
            } else {
                "Access denied: ${roleInfo.role.name} accounts cannot use Admin Login."
            }
            _state.value = AdminAuthState.Denied(msg)
            return Result.failure(SecurityException(msg))
        }

        sessionStore.saveSession(session)
        _state.value = AdminAuthState.Authorized(
            userId = session.userId,
            emailMasked = session.phoneMasked,
            role = roleInfo.role,
            expiresAtEpochSec = session.expiresAtEpochSec
        )
        return Result.success(roleInfo)
    }

    fun authorizeVerifiedSession(session: CloudSession, roleInfo: VerifiedRoleInfo) {
        require(roleInfo.role == AppAccessRole.SUPER_ADMIN && !roleInfo.isRestricted) {
            "Only unrestricted SUPER_ADMIN sessions can be stored in the admin vault."
        }
        sessionStore.saveSession(session)
        _state.value = AdminAuthState.Authorized(
            userId = session.userId,
            emailMasked = session.phoneMasked,
            role = roleInfo.role,
            expiresAtEpochSec = session.expiresAtEpochSec
        )
    }

    fun clearLocalState(deniedMessage: String? = null) {
        sessionStore.clearSession()
        _state.value = when {
            !deniedMessage.isNullOrBlank() -> AdminAuthState.Denied(deniedMessage)
            gateway.isConfigured -> AdminAuthState.SignedOut
            else -> AdminAuthState.NotConfigured("Supabase backend is not configured.")
        }
    }

    suspend fun signOut() {
        val session = sessionStore.loadSession()
        if (session != null && gateway.isConfigured) {
            gateway.logout(session.accessToken)
        }
        sessionStore.clearSession()
        _state.value = if (gateway.isConfigured) {
            AdminAuthState.SignedOut
        } else {
            AdminAuthState.NotConfigured("Supabase backend is not configured.")
        }
    }
}

data class UnifiedLoginSuccess(
    val session: CloudSession,
    val roleInfo: VerifiedRoleInfo
)

/**
 * Single-form login coordinator that authenticates once via Supabase Auth, verifies the user's
 * role server-side (`get_my_access_role`), blocks restricted accounts, and stores the session
 * strictly in the isolated vault matching that role (Admin vault vs Family/Member vault).
 */
class UnifiedAuthCoordinator(
    private val gateway: AdminGateway,
    private val adminAuthManager: AdminAuthManager,
    private val familySessionStore: SecureSessionStore
) {
    suspend fun signIn(rawEmail: String, password: String): Result<UnifiedLoginSuccess> {
        if (!gateway.isConfigured) {
            val err = IllegalStateException("Supabase backend is not configured.")
            adminAuthManager.clearLocalState()
            return Result.failure(err)
        }
        val email = rawEmail.trim()
        if (!PhoneAuthManager.isValidEmail(email)) {
            return Result.failure(IllegalArgumentException("Enter a valid email address."))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
        }

        val session = gateway.signInAdmin(email, password).getOrElse { err ->
            return Result.failure(err)
        }

        val roleInfo = gateway.fetchMyAccessRole(session.accessToken).getOrElse { err ->
            gateway.logout(session.accessToken)
            adminAuthManager.clearLocalState()
            familySessionStore.clearSession()
            return Result.failure(err)
        }

        if (roleInfo.isRestricted) {
            gateway.logout(session.accessToken)
            adminAuthManager.clearLocalState("This account is currently restricted.")
            familySessionStore.clearSession()
            return Result.failure(SecurityException("Access denied: this account is currently restricted."))
        }

        return if (roleInfo.role == AppAccessRole.SUPER_ADMIN) {
            // Strict isolation: SUPER_ADMIN token lives exclusively in AdminSessionStore.
            familySessionStore.clearSession()
            adminAuthManager.authorizeVerifiedSession(session, roleInfo)
            Result.success(UnifiedLoginSuccess(session, roleInfo))
        } else {
            // Strict isolation: non-admin tokens NEVER enter AdminSessionStore.
            adminAuthManager.clearLocalState()
            familySessionStore.saveSession(session)
            Result.success(UnifiedLoginSuccess(session, roleInfo))
        }
    }
}
