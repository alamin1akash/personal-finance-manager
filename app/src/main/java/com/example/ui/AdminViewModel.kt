package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cloud.AdminAuditRecord
import com.example.cloud.AdminAuthManager
import com.example.cloud.AdminAuthState
import com.example.cloud.AdminFamilyOverview
import com.example.cloud.AdminFamilySummary
import com.example.cloud.AdminGateway
import com.example.cloud.AdminSessionStore
import com.example.cloud.AdminSystemStatus
import com.example.cloud.AdminUserRecord
import com.example.cloud.SupabaseAdminGateway
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel for the dedicated SUPER_ADMIN console.
 * All operations execute through server-verified Supabase RPCs and write immutable admin audit logs.
 */
class AdminViewModel(application: Application) : AndroidViewModel(application) {
    private val sessionStore = AdminSessionStore(application)
    private val familySessionStore = com.example.cloud.SecureSessionStore(application)
    private val gateway: AdminGateway = SupabaseAdminGateway()
    val authManager = AdminAuthManager(sessionStore, gateway)
    private val unifiedCoordinator = com.example.cloud.UnifiedAuthCoordinator(
        gateway = gateway,
        adminAuthManager = authManager,
        familySessionStore = familySessionStore
    )

    val authState: StateFlow<AdminAuthState> = authManager.state

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _loginError = MutableStateFlow<String?>(null)
    val loginError: StateFlow<String?> = _loginError.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _systemStatus = MutableStateFlow<AdminSystemStatus?>(null)
    val systemStatus: StateFlow<AdminSystemStatus?> = _systemStatus.asStateFlow()

    private val _families = MutableStateFlow<List<AdminFamilySummary>>(emptyList())
    val families: StateFlow<List<AdminFamilySummary>> = _families.asStateFlow()

    private val _selectedOverview = MutableStateFlow<AdminFamilyOverview?>(null)
    val selectedOverview: StateFlow<AdminFamilyOverview?> = _selectedOverview.asStateFlow()

    private val _auditLogs = MutableStateFlow<List<AdminAuditRecord>>(emptyList())
    val auditLogs: StateFlow<List<AdminAuditRecord>> = _auditLogs.asStateFlow()

    private val _users = MutableStateFlow<List<AdminUserRecord>>(emptyList())
    val users: StateFlow<List<AdminUserRecord>> = _users.asStateFlow()

    private val _latestInviteCode = MutableStateFlow<Pair<String, String>?>(null)
    val latestInviteCode: StateFlow<Pair<String, String>?> = _latestInviteCode.asStateFlow()

    fun clearMessage() {
        _statusMessage.value = null
    }

    fun clearLoginError() {
        _loginError.value = null
    }

    fun clearSelectedFamily() {
        _selectedOverview.value = null
        _latestInviteCode.value = null
    }

    fun clearLatestInviteCode() {
        _latestInviteCode.value = null
    }

    fun pushGlobalTheme(themeManager: com.example.ui.theme.ThemeStudioManager) {
        if (!com.example.cloud.SupabaseConfig.isConfigured) return
        viewModelScope.launch {
            val token = authManager.getValidAccessToken() ?: return@launch
            themeManager.pushGlobalToCloud(com.example.cloud.SupabaseClient(), token)
        }
    }

    fun refreshSessionIfNeeded() {
        if (!com.example.cloud.SupabaseConfig.isConfigured) return
        viewModelScope.launch {
            authManager.getValidAccessToken()
        }
    }

    fun signInUnified(
        email: String,
        password: String,
        onSuccess: (com.example.cloud.CloudSession, com.example.cloud.VerifiedRoleInfo) -> Unit
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            _loginError.value = null
            unifiedCoordinator.signIn(email, password).fold(
                onSuccess = { result ->
                    if (result.roleInfo.role == com.example.cloud.AppAccessRole.SUPER_ADMIN) {
                        _statusMessage.value = "Verified SUPER_ADMIN session active. All access is logged."
                        refreshDashboardInternal()
                    } else {
                        clearData()
                    }
                    onSuccess(result.session, result.roleInfo)
                },
                onFailure = { err ->
                    val msg = err.message ?: "Invalid email or password."
                    _loginError.value = msg
                    _statusMessage.value = msg
                }
            )
            _isLoading.value = false
        }
    }

    fun signIn(email: String, password: String, onAuthorized: () -> Unit = {}) {
        viewModelScope.launch {
            _isLoading.value = true
            authManager.signInAsAdmin(email, password).fold(
                onSuccess = {
                    _statusMessage.value = "Verified SUPER_ADMIN session active. All access is logged."
                    refreshDashboardInternal()
                    onAuthorized()
                },
                onFailure = { err ->
                    _statusMessage.value = err.message ?: "Admin login failed."
                }
            )
            _isLoading.value = false
        }
    }

    fun refreshDashboard() {
        viewModelScope.launch {
            _isLoading.value = true
            val verified = authManager.restoreAndVerifySession()
            if (verified.isSuccess) {
                refreshDashboardInternal()
            } else {
                clearData()
                _statusMessage.value = verified.exceptionOrNull()?.message ?: "Admin session expired."
            }
            _isLoading.value = false
        }
    }

    private suspend fun refreshDashboardInternal() {
        val token = authManager.getValidAccessToken() ?: return
        gateway.getSystemStatus(token).onSuccess { _systemStatus.value = it }
            .onFailure { _statusMessage.value = it.message }
        gateway.listFamilies(token).onSuccess { _families.value = it }
            .onFailure { _statusMessage.value = it.message }
        gateway.listUsers(token).onSuccess { _users.value = it }
        gateway.getAuditLogs(token).onSuccess { _auditLogs.value = it }
            .onFailure { _statusMessage.value = it.message }
    }

    fun createFamily(name: String, currency: String = "BDT", onSuccess: (AdminFamilySummary) -> Unit = {}) {
        val cleanName = name.trim()
        if (cleanName.length < 2) {
            _statusMessage.value = "Family name must be at least 2 characters."
            return
        }
        viewModelScope.launch {
            _isLoading.value = true
            val token = authManager.getValidAccessToken()
            if (token == null) {
                _statusMessage.value = "Admin session expired. Please sign in again."
                _isLoading.value = false
                return@launch
            }
            gateway.createFamily(token, cleanName, currency).fold(
                onSuccess = { created ->
                    _statusMessage.value = "Created family '${created.name}' (logged)."
                    refreshDashboardInternal()
                    onSuccess(created)
                },
                onFailure = { err ->
                    _statusMessage.value = err.message ?: "Failed to create family."
                }
            )
            _isLoading.value = false
        }
    }

    fun openFamilyOverview(familyId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            val token = authManager.getValidAccessToken()
            if (token == null) {
                _statusMessage.value = "Admin session expired."
                _isLoading.value = false
                return@launch
            }
            gateway.getFamilyOverview(token, familyId).fold(
                onSuccess = {
                    _selectedOverview.value = it
                    // Refresh audit log so the newly recorded ADMIN_VIEW_FAMILY event is visible immediately
                    gateway.getAuditLogs(token).onSuccess { logs -> _auditLogs.value = logs }
                },
                onFailure = { _statusMessage.value = it.message ?: "Could not load family overview." }
            )
            _isLoading.value = false
        }
    }

    fun updateMemberRole(familyId: String, targetUserId: String, newRole: String) {
        viewModelScope.launch {
            val token = authManager.getValidAccessToken() ?: return@launch
            gateway.setMemberRole(token, familyId, targetUserId, newRole).fold(
                onSuccess = {
                    _statusMessage.value = "Updated member role to $newRole (logged)."
                    openFamilyOverview(familyId)
                },
                onFailure = { _statusMessage.value = it.message ?: "Role update failed." }
            )
        }
    }

    fun removeMember(familyId: String, targetUserId: String) {
        viewModelScope.launch {
            val token = authManager.getValidAccessToken() ?: return@launch
            gateway.removeFamilyMember(token, familyId, targetUserId).fold(
                onSuccess = {
                    _statusMessage.value = "Member removed from family (logged)."
                    openFamilyOverview(familyId)
                    refreshDashboardInternal()
                },
                onFailure = { _statusMessage.value = it.message ?: "Member removal failed." }
            )
        }
    }

    fun setUserRestriction(familyId: String, targetUserId: String, restricted: Boolean, reason: String) {
        viewModelScope.launch {
            val token = authManager.getValidAccessToken() ?: return@launch
            gateway.setUserRestriction(token, targetUserId, restricted, reason).fold(
                onSuccess = {
                    _statusMessage.value = if (restricted) {
                        "User account restricted (logged)."
                    } else {
                        "User account restored (logged)."
                    }
                    openFamilyOverview(familyId)
                    refreshDashboardInternal()
                },
                onFailure = { _statusMessage.value = it.message ?: "Restriction update failed." }
            )
        }
    }

    fun createFamilyInvite(familyId: String, role: String = "OWNER", expiresInHours: Int = 48) {
        viewModelScope.launch {
            _isLoading.value = true
            val token = authManager.getValidAccessToken()
            if (token == null) {
                _statusMessage.value = "Admin session expired. Please sign in again."
                _isLoading.value = false
                return@launch
            }
            gateway.createFamilyInvitation(token, familyId, role, expiresInHours).fold(
                onSuccess = { code ->
                    _latestInviteCode.value = role to code
                    _statusMessage.value = "Generated single-use $role invite code (expires in ${expiresInHours}h)."
                    refreshDashboardInternal()
                },
                onFailure = { err ->
                    _statusMessage.value = err.message ?: "Failed to generate invite code."
                }
            )
            _isLoading.value = false
        }
    }

    fun updateUserAppRole(targetUserId: String, newRole: String) {
        viewModelScope.launch {
            _isLoading.value = true
            val token = authManager.getValidAccessToken()
            if (token == null) {
                _statusMessage.value = "Admin session expired. Please sign in again."
                _isLoading.value = false
                return@launch
            }
            gateway.setAppRole(token, targetUserId, newRole).fold(
                onSuccess = {
                    _statusMessage.value = "Updated user role to $newRole (logged)."
                    refreshDashboardInternal()
                },
                onFailure = { err ->
                    _statusMessage.value = err.message ?: "App role update failed."
                }
            )
            _isLoading.value = false
        }
    }

    fun setAccountRestriction(targetUserId: String, restricted: Boolean, reason: String) {
        viewModelScope.launch {
            _isLoading.value = true
            val token = authManager.getValidAccessToken()
            if (token == null) {
                _statusMessage.value = "Admin session expired."
                _isLoading.value = false
                return@launch
            }
            gateway.setUserRestriction(token, targetUserId, restricted, reason).fold(
                onSuccess = {
                    _statusMessage.value = if (restricted) {
                        "User account restricted (logged)."
                    } else {
                        "User account restored (logged)."
                    }
                    refreshDashboardInternal()
                },
                onFailure = { err ->
                    _statusMessage.value = err.message ?: "Restriction update failed."
                }
            )
            _isLoading.value = false
        }
    }

    fun signOut(onSignedOut: () -> Unit = {}) {
        viewModelScope.launch {
            authManager.signOut()
            clearData()
            _statusMessage.value = "Admin signed out."
            onSignedOut()
        }
    }

    private fun clearData() {
        _systemStatus.value = null
        _families.value = emptyList()
        _selectedOverview.value = null
        _auditLogs.value = emptyList()
        _users.value = emptyList()
        _latestInviteCode.value = null
    }
}
