package com.example.ui

import android.app.Application
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cloud.AuthUiState
import com.example.cloud.EmailSignUpResult
import com.example.cloud.PhoneAuthManager
import com.example.cloud.SecureSessionStore
import com.example.cloud.SupabaseClient
import com.example.cloud.SupabaseConfig
import com.example.data.database.AppDatabase
import com.example.data.model.AllowanceRequest
import com.example.data.model.FamilyGroup
import com.example.data.model.FamilyInvitation
import com.example.data.model.FamilyMember
import com.example.data.model.FamilyRole
import com.example.data.model.MoneyRequest
import com.example.data.model.PermissionAuditLog
import com.example.data.model.RegisteredDevice
import com.example.data.model.SyncCursor
import com.example.data.model.SyncOutboxItem
import com.example.data.model.SyncStatus
import com.example.data.model.WalletGranularPermission
import com.example.data.model.WalletOwnershipMode
import com.example.data.repository.ConflictResolution
import com.example.data.repository.FamilyAndSyncRepository
import com.example.data.repository.FinanceRepository
import com.example.sync.CloudSyncScheduler
import com.example.sync.SupabaseSyncGatewayImpl
import com.example.sync.SyncUiBadgeState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Dedicated ViewModel for Phase 4: Family & Cloud Sync.
 * Keeps FinanceViewModel untouched while exposing real Supabase Phone OTP state,
 * Room-backed offline-first family workflows, granular 8-flag wallet permissions,
 * atomic allowances, partial money requests, device revocation, and conflict review.
 */
class FamilySyncViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application, viewModelScope)
    private val sessionStore = SecureSessionStore(application)
    private val supabaseClient = SupabaseClient()
    val authManager = PhoneAuthManager(sessionStore, supabaseClient)
    private val syncGateway = SupabaseSyncGatewayImpl(
        authManager = authManager,
        client = supabaseClient,
        financeDao = database.financeDao(),
        ledgerDao = database.ledgerDao()
    )
    private val deviceId = sessionStore.getOrCreateDeviceId()

    val financeRepository = FinanceRepository(
        dao = database.financeDao(),
        ledgerDao = database.ledgerDao(),
        database = database
    ).apply {
        isCloudSyncEnabledProvider = { syncGateway.isEnabled && authManager.getCurrentSession() != null }
    }

    val familyRepository = FamilyAndSyncRepository(
        ledgerDao = database.ledgerDao(),
        syncGateway = syncGateway,
        database = database,
        deviceIdProvider = { deviceId }
    )

    val authState: StateFlow<AuthUiState> = authManager.authState

    val isBackendConfigured: Boolean
        get() = SupabaseConfig.isConfigured

    private val _isCloudSyncEnabled = MutableStateFlow(
        SupabaseConfig.isConfigured && authManager.getCurrentSession() != null
    )
    val isCloudSyncEnabled: StateFlow<Boolean> = _isCloudSyncEnabled.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _verifiedRole = MutableStateFlow(
        sessionStore.loadSession()
            ?.takeIf { !it.isExpired() || it.refreshToken.isNotBlank() }
            ?.let { sessionStore.loadVerifiedRole(it.userId) }
    )
    val verifiedRole: StateFlow<com.example.cloud.AppAccessRole?> = _verifiedRole.asStateFlow()

    private val _promotedAdminSession =
        MutableStateFlow<Pair<com.example.cloud.CloudSession, com.example.cloud.VerifiedRoleInfo>?>(null)
    val promotedAdminSession: StateFlow<Pair<com.example.cloud.CloudSession, com.example.cloud.VerifiedRoleInfo>?> =
        _promotedAdminSession.asStateFlow()

    fun consumePromotedAdminSession() {
        _promotedAdminSession.value = null
    }

    private fun startAutoSyncInBackground() {
        if (!SupabaseConfig.isConfigured || authManager.getCurrentSession() == null) return
        sessionStore.setSyncEnabled(true)
        _isCloudSyncEnabled.value = true
        CloudSyncScheduler.schedulePeriodicSync(getApplication())
        CloudSyncScheduler.triggerImmediateSync(getApplication())
    }

    fun refreshSessionIfNeeded() {
        if (!SupabaseConfig.isConfigured) return
        viewModelScope.launch {
            val token = authManager.getValidAccessToken() ?: return@launch
            val roleResult = supabaseClient.callRpcJson("get_my_access_role", token, org.json.JSONObject())
            roleResult.onSuccess { raw ->
                val obj = runCatching { org.json.JSONObject(raw) }.getOrNull() ?: return@onSuccess
                val role = com.example.cloud.AppAccessRole.fromServerString(
                    obj.optString("role", "FAMILY_MEMBER")
                )
                val isRestricted = obj.optBoolean("isRestricted", false)
                val reason = obj.optString("restrictionReason", "")
                val session = authManager.getCurrentSession()

                if (isRestricted) {
                    signOut()
                    _statusMessage.value = reason.ifBlank { "This account is currently restricted." }
                    return@launch
                }

                if (role == com.example.cloud.AppAccessRole.SUPER_ADMIN && session != null) {
                    // Promote session cleanly into isolated Admin vault and clear Family session store.
                    val info = com.example.cloud.VerifiedRoleInfo(
                        userId = session.userId,
                        role = role,
                        isRestricted = false,
                        restrictionReason = reason
                    )
                    CloudSyncScheduler.cancelAll(getApplication())
                    authManager.clearLocalSessionState()
                    sessionStore.clearVerifiedRole()
                    _verifiedRole.value = role
                    _isCloudSyncEnabled.value = false
                    _promotedAdminSession.value = session to info
                    return@launch
                }

                _verifiedRole.value = role
                if (session != null) {
                    sessionStore.saveVerifiedRole(session.userId, role)
                }
            }
            startAutoSyncInBackground()
        }
    }

    fun saveCredentialSecurity(
        passwordForHash: String?,
        sshPublicKey: String?,
        onResult: (Result<com.example.security.CredentialVaultSummary>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val localResult = com.example.security.CredentialSecurityHelper.saveEncryptedCredentialMetadata(
                context = getApplication(),
                passwordForHash = passwordForHash,
                sshPublicKey = sshPublicKey
            )
            localResult.onSuccess { summary ->
                val token = authManager.getValidAccessToken()
                if (token != null && SupabaseConfig.isConfigured) {
                    supabaseClient.saveMyCredentialSecurity(
                        accessToken = token,
                        sshPublicKey = sshPublicKey?.trim().orEmpty(),
                        sshFingerprintSha256 = summary.sshFingerprintSha256,
                        passphraseVerifier = passwordForHash?.takeIf { it.length >= 6 }.orEmpty()
                    )
                }
                _statusMessage.value = "Security credentials hashed & stored safely."
            }.onFailure { err ->
                _statusMessage.value = err.message ?: "Failed to save security credentials."
            }
            onResult(localResult)
        }
    }

    private val _selectedGroupId = MutableStateFlow<Long?>(null)
    val selectedGroupId: StateFlow<Long?> = _selectedGroupId.asStateFlow()

    val familyGroups: StateFlow<List<FamilyGroup>> = familyRepository.familyGroups
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val outboxItems: StateFlow<List<SyncOutboxItem>> = familyRepository.outboxItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingOutboxCount: StateFlow<Int> = familyRepository.pendingOutboxCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val conflictOutboxItems: StateFlow<List<SyncOutboxItem>> = familyRepository.conflictOutboxItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val granularPermissions: StateFlow<List<WalletGranularPermission>> = familyRepository.allGranularPermissions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditLogs: StateFlow<List<PermissionAuditLog>> = familyRepository.permissionAuditLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allAllowances: StateFlow<List<AllowanceRequest>> = familyRepository.allAllowanceRequests
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allMoneyRequests: StateFlow<List<MoneyRequest>> = familyRepository.allMoneyRequests
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allInvitations: StateFlow<List<FamilyInvitation>> = familyRepository.allInvitations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val registeredDevices: StateFlow<List<RegisteredDevice>> = familyRepository.registeredDevices
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val syncCursors: StateFlow<List<SyncCursor>> = familyRepository.syncCursors
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val syncBadgeState: StateFlow<SyncUiBadgeState> = combine(
        outboxItems,
        _isSyncing,
        _isCloudSyncEnabled
    ) { items, syncing, _ ->
        val conflictCount = items.count { it.syncStatus == SyncStatus.CONFLICT }
        val failedCount = items.count { it.syncStatus == SyncStatus.FAILED }
        val pendingCount = items.count { it.syncStatus == SyncStatus.PENDING_SYNC }
        CloudSyncScheduler.resolveBadgeState(
            isBackendConfigured = SupabaseConfig.isConfigured,
            isOnline = CloudSyncScheduler.isNetworkConnected(getApplication()),
            isSyncing = syncing,
            conflictCount = conflictCount,
            failedCount = failedCount,
            pendingCount = pendingCount
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        if (SupabaseConfig.isConfigured) SyncUiBadgeState.OFFLINE else SyncUiBadgeState.NOT_CONFIGURED
    )

    init {
        viewModelScope.launch {
            val deviceName = "${Build.MANUFACTURER} ${Build.MODEL}".trim().ifBlank { "Android Device" }
            familyRepository.ensureCurrentDeviceRegistered(deviceId, deviceName)
        }
        viewModelScope.launch {
            familyGroups.collect { groups ->
                if (_selectedGroupId.value == null && groups.isNotEmpty()) {
                    _selectedGroupId.value = groups.first().id
                }
            }
        }
    }

    fun getMembers(groupId: Long): Flow<List<FamilyMember>> = familyRepository.getMembers(groupId)

    fun selectGroup(groupId: Long) {
        _selectedGroupId.value = groupId
    }

    fun clearMessage() {
        _statusMessage.value = null
    }

    // --- Phone OTP Auth ---
    fun sendOtp(phoneInput: String) {
        viewModelScope.launch {
            authManager.sendOtp(phoneInput).fold(
                onSuccess = { _statusMessage.value = "OTP sent successfully." },
                onFailure = { _statusMessage.value = it.message ?: "Failed to send OTP." }
            )
        }
    }

    fun verifyOtp(phoneInput: String, code: String) {
        viewModelScope.launch {
            authManager.verifyOtp(phoneInput, code).fold(
                onSuccess = {
                    _statusMessage.value = "Signed in securely."
                    startAutoSyncInBackground()
                },
                onFailure = { _statusMessage.value = it.message ?: "OTP verification failed." }
            )
        }
    }

    // --- Email Auth ---
    fun signInWithEmail(email: String, password: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            authManager.signInWithEmail(email, password).fold(
                onSuccess = {
                    _statusMessage.value = "Signed in securely."
                    startAutoSyncInBackground()
                    onSuccess()
                },
                onFailure = { _statusMessage.value = it.message ?: "Sign in failed." }
            )
        }
    }

    fun signUpWithEmail(email: String, password: String) {
        viewModelScope.launch {
            authManager.signUpWithEmail(email, password).fold(
                onSuccess = { result ->
                    when (result) {
                        is EmailSignUpResult.SignedIn -> {
                            _statusMessage.value = "Account created and signed in."
                            startAutoSyncInBackground()
                        }
                        is EmailSignUpResult.ConfirmationRequired -> {
                            _statusMessage.value = "Check your email to confirm your account, then sign in."
                        }
                    }
                },
                onFailure = { _statusMessage.value = it.message ?: "Sign up failed." }
            )
        }
    }

    fun applyUnifiedLogin(
        session: com.example.cloud.CloudSession,
        roleInfo: com.example.cloud.VerifiedRoleInfo
    ) {
        _verifiedRole.value = roleInfo.role
        if (roleInfo.role != com.example.cloud.AppAccessRole.SUPER_ADMIN) {
            authManager.applyVerifiedSession(session)
            sessionStore.saveVerifiedRole(session.userId, roleInfo.role)
            startAutoSyncInBackground()
        } else {
            // Admin session stays isolated in AdminSessionStore.
            authManager.clearLocalSessionState()
            sessionStore.clearVerifiedRole()
            _isCloudSyncEnabled.value = false
        }
    }

    fun setVerifiedRole(role: com.example.cloud.AppAccessRole?) {
        _verifiedRole.value = role
        val session = authManager.getCurrentSession()
        if (role != null && session != null && role != com.example.cloud.AppAccessRole.SUPER_ADMIN) {
            sessionStore.saveVerifiedRole(session.userId, role)
        } else {
            sessionStore.clearVerifiedRole()
        }
    }

    fun pullUserThemeFromCloud(themeManager: com.example.ui.theme.ThemeStudioManager) {
        if (!SupabaseConfig.isConfigured) return
        val session = authManager.getCurrentSession() ?: return
        viewModelScope.launch {
            themeManager.pullUserPrefsFromCloud(supabaseClient, session.accessToken, session.userId)
        }
    }

    fun pushUserThemeToCloud(themeManager: com.example.ui.theme.ThemeStudioManager) {
        if (!SupabaseConfig.isConfigured) return
        val session = authManager.getCurrentSession() ?: return
        viewModelScope.launch {
            themeManager.pushUserPrefsToCloud(supabaseClient, session.accessToken, session.userId)
        }
    }

    fun signOut() {
        viewModelScope.launch {
            CloudSyncScheduler.cancelAll(getApplication())
            authManager.signOut()
            sessionStore.clearVerifiedRole()
            _verifiedRole.value = null
            _isCloudSyncEnabled.value = false
            _statusMessage.value = "Signed out. Local data remains safe on device."
        }
    }

    fun setCloudSyncEnabled(enabled: Boolean) {
        if (enabled && (!SupabaseConfig.isConfigured || authManager.getCurrentSession() == null)) {
            _statusMessage.value = "Configure Supabase Secrets and sign in first to enable cloud sync."
            return
        }
        sessionStore.setSyncEnabled(enabled)
        _isCloudSyncEnabled.value = enabled
        if (enabled) {
            CloudSyncScheduler.schedulePeriodicSync(getApplication())
            syncNow()
        } else {
            CloudSyncScheduler.cancelAll(getApplication())
            _statusMessage.value = "Cloud sync paused. Changes continue saving locally."
        }
    }

    fun syncNow() {
        if (!SupabaseConfig.isConfigured) {
            _statusMessage.value = "Cloud backend not configured. Add SUPABASE_URL & SUPABASE_ANON_KEY in AI Studio Secrets."
            return
        }
        if (authManager.getCurrentSession() == null) {
            _statusMessage.value = "Sign in with Email to sync with cloud."
            return
        }
        viewModelScope.launch {
            _isSyncing.value = true
            familyRepository.processOutboxSync(deviceId).fold(
                onSuccess = { count ->
                    _statusMessage.value = "Sync complete ($count item(s) processed)."
                },
                onFailure = { err ->
                    _statusMessage.value = err.message ?: "Sync failed — will retry automatically."
                }
            )
            _isSyncing.value = false
        }
    }

    // --- Family & Invitations ---
    fun createFamily(name: String, ownerName: String, isSuperAdmin: Boolean = false) {
        if (!isSuperAdmin) {
            _statusMessage.value = "Only Super Admin can create new families."
            return
        }
        viewModelScope.launch {
            runCatching {
                val phoneMasked = (authState.value as? AuthUiState.SignedIn)?.phoneMasked.orEmpty()
                val groupId = familyRepository.createFamilyGroup(name, ownerName, phoneMasked)
                _selectedGroupId.value = groupId
            }.onSuccess {
                _statusMessage.value = "Family created."
            }.onFailure {
                _statusMessage.value = it.message ?: "Could not create family."
            }
        }
    }

    fun createInvitation(groupId: Long, createdByMemberId: Long?, role: FamilyRole, hours: Int = 48, onCreated: (FamilyInvitation) -> Unit = {}) {
        viewModelScope.launch {
            familyRepository.createInvitation(groupId, createdByMemberId, role, hours, singleUse = true).fold(
                onSuccess = {
                    _statusMessage.value = "Invitation generated (single-use, expires in ${hours}h)."
                    onCreated(it)
                },
                onFailure = { _statusMessage.value = it.message ?: "Failed to create invitation." }
            )
        }
    }

    fun acceptInvitation(codeOrQr: String, displayName: String) {
        viewModelScope.launch {
            val phoneMasked = (authState.value as? AuthUiState.SignedIn)?.phoneMasked.orEmpty()
            familyRepository.acceptInvitation(codeOrQr, displayName, phoneMasked).fold(
                onSuccess = {
                    _selectedGroupId.value = it.familyGroupId
                    _statusMessage.value = "Joined family as ${it.role.name}."
                },
                onFailure = { _statusMessage.value = it.message ?: "Invalid invitation." }
            )
        }
    }

    fun revokeInvitation(invitationId: Long) {
        viewModelScope.launch {
            familyRepository.revokeInvitation(invitationId).fold(
                onSuccess = { _statusMessage.value = "Invitation revoked." },
                onFailure = { _statusMessage.value = it.message ?: "Could not revoke invitation." }
            )
        }
    }

    fun removeMember(groupId: Long, actorMemberId: Long, targetMemberId: Long) {
        viewModelScope.launch {
            familyRepository.removeMember(groupId, actorMemberId, targetMemberId).fold(
                onSuccess = { _statusMessage.value = "Member removed; wallet access revoked immediately." },
                onFailure = { _statusMessage.value = it.message ?: "Could not remove member." }
            )
        }
    }

    fun leaveFamily(groupId: Long, memberId: Long) {
        viewModelScope.launch {
            familyRepository.leaveFamily(groupId, memberId).fold(
                onSuccess = { _statusMessage.value = "Left family; local financial history preserved." },
                onFailure = { _statusMessage.value = it.message ?: "Could not leave family." }
            )
        }
    }

    // --- Wallet Ownership & Granular 8-Flag Permissions ---
    fun updateWalletOwnershipMode(account: com.example.data.model.Account, mode: WalletOwnershipMode) {
        viewModelScope.launch {
            financeRepository.updateAccount(account.copy(ownershipMode = mode))
            _statusMessage.value = "'${account.name}' set to ${mode.name}."
        }
    }

    fun saveGranularPermission(
        permission: WalletGranularPermission,
        walletOwnershipMode: WalletOwnershipMode,
        actorName: String,
        familyGroupId: Long?
    ) {
        viewModelScope.launch {
            familyRepository.setGranularWalletPermission(permission, walletOwnershipMode, actorName, familyGroupId).fold(
                onSuccess = { _statusMessage.value = "Granular permissions saved & logged." },
                onFailure = { _statusMessage.value = it.message ?: "Could not save permissions." }
            )
        }
    }

    // --- Allowances ---
    fun sendAllowance(
        groupId: Long,
        fromMemberId: Long,
        toMemberId: Long,
        amountPoysha: Long,
        note: String,
        sourceWalletId: Long?,
        destWalletId: Long?
    ) {
        viewModelScope.launch {
            runCatching {
                familyRepository.createAllowanceRequest(
                    groupId = groupId,
                    fromMemberId = fromMemberId,
                    toMemberId = toMemberId,
                    amountPoysha = amountPoysha,
                    note = note,
                    sourceWalletId = sourceWalletId,
                    destinationWalletId = destWalletId
                )
            }.onSuccess {
                _statusMessage.value = "Allowance sent as PENDING (no balance changed yet)."
            }.onFailure {
                _statusMessage.value = it.message ?: "Could not create allowance."
            }
        }
    }

    fun acceptAllowance(allowanceId: Long, sourceWalletId: Long?, destWalletId: Long?) {
        viewModelScope.launch {
            familyRepository.acceptAllowanceAtomic(allowanceId, financeRepository, sourceWalletId, destWalletId).fold(
                onSuccess = { txId ->
                    _statusMessage.value = "Allowance accepted atomically (transfer #$txId). Excluded from income/expense."
                },
                onFailure = { _statusMessage.value = it.message ?: "Failed to accept allowance." }
            )
        }
    }

    fun rejectAllowance(request: AllowanceRequest) {
        viewModelScope.launch {
            familyRepository.resolveAllowanceRequest(request, approved = false)
            _statusMessage.value = "Allowance declined (no balance changed)."
        }
    }

    // --- Money Requests (full / partial / reject) ---
    fun createMoneyRequest(
        groupId: Long,
        requesterMemberId: Long,
        payerMemberId: Long,
        amountPoysha: Long,
        targetWalletId: Long?,
        note: String
    ) {
        viewModelScope.launch {
            familyRepository.createMoneyRequest(groupId, requesterMemberId, payerMemberId, amountPoysha, targetWalletId, note).fold(
                onSuccess = { _statusMessage.value = "Money request submitted (not counted as income)." },
                onFailure = { _statusMessage.value = it.message ?: "Could not submit request." }
            )
        }
    }

    fun respondMoneyRequest(requestId: Long, approveAmountPoysha: Long, reject: Boolean) {
        viewModelScope.launch {
            familyRepository.respondToMoneyRequest(requestId, approveAmountPoysha, reject).fold(
                onSuccess = { updated ->
                    _statusMessage.value = when {
                        reject -> "Money request rejected."
                        updated.remainingAmountPoysha == 0L -> "Request fully approved."
                        else -> "Partially approved. Remaining balance updated."
                    }
                },
                onFailure = { _statusMessage.value = it.message ?: "Could not update money request." }
            )
        }
    }

    // --- Devices & Conflicts ---
    fun revokeDevice(deviceId: String) {
        viewModelScope.launch {
            familyRepository.revokeDevice(deviceId).fold(
                onSuccess = { _statusMessage.value = "Device revoked. Future sync blocked; history preserved." },
                onFailure = { _statusMessage.value = it.message ?: "Could not revoke device." }
            )
        }
    }

    fun resolveConflict(outboxId: Long, resolution: ConflictResolution) {
        viewModelScope.launch {
            familyRepository.resolveConflict(outboxId, resolution).fold(
                onSuccess = { _statusMessage.value = "Conflict marked as ${resolution.name}." },
                onFailure = { _statusMessage.value = it.message ?: "Could not resolve conflict." }
            )
        }
    }
}
