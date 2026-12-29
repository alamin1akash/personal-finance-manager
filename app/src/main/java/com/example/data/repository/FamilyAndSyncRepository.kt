package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.dao.LedgerDao
import com.example.data.database.AppDatabase
import com.example.data.model.Account
import com.example.data.model.AllowanceRequest
import com.example.data.model.AllowanceRequestStatus
import com.example.data.model.FamilyGroup
import com.example.data.model.FamilyInvitation
import com.example.data.model.FamilyMember
import com.example.data.model.FamilyRole
import com.example.data.model.InvitationStatus
import com.example.data.model.MoneyRequest
import com.example.data.model.MoneyRequestStatus
import com.example.data.model.PermissionAuditLog
import com.example.data.model.RegisteredDevice
import com.example.data.model.SharedWalletPermission
import com.example.data.model.SyncCursor
import com.example.data.model.SyncOutboxItem
import com.example.data.model.SyncStatus
import com.example.data.model.WalletAccessLevel
import com.example.data.model.WalletGranularPermission
import com.example.data.model.WalletOwnershipMode
import com.example.domain.Money
import kotlinx.coroutines.flow.Flow
import java.security.SecureRandom
import java.util.UUID

enum class WalletPermissionFlag {
    VIEW_BALANCE,
    VIEW_TRANSACTIONS,
    ADD_TRANSACTIONS,
    EDIT_TRANSACTIONS,
    APPROVE_TRANSACTIONS,
    SPEND,
    TRANSFER,
    MANAGE_SHARING
}

enum class ConflictResolution {
    KEEP_LOCAL,
    ACCEPT_SERVER,
    MARK_RESOLVED
}

data class OutboxPushOutcome(
    val operationId: String,
    val status: SyncStatus,
    val serverVersion: Int? = null,
    val conflictJson: String? = null,
    val error: String? = null
)

/**
 * Contract for Supabase cloud synchronization (Phase 4).
 */
interface SupabaseSyncGateway {
    val isEnabled: Boolean
    suspend fun pushOutboxBatch(items: List<SyncOutboxItem>): Result<List<Long>>
    suspend fun pushOutboxDetailed(deviceId: String, items: List<SyncOutboxItem>): Result<List<OutboxPushOutcome>> {
        return pushOutboxBatch(items).map { ids ->
            items.filter { it.id in ids }.map {
                OutboxPushOutcome(
                    operationId = it.operationId,
                    status = SyncStatus.SYNCED,
                    serverVersion = it.localVersion
                )
            }
        }
    }
    suspend fun pullRemoteChanges(sinceEpochMs: Long): Result<Int>
    suspend fun revokeDeviceRemote(deviceId: String): Result<Unit> = Result.success(Unit)
}

/**
 * Honest no-op gateway used while Supabase credentials are not configured.
 */
object DisabledSupabaseSyncGateway : SupabaseSyncGateway {
    override val isEnabled: Boolean = false

    override suspend fun pushOutboxBatch(items: List<SyncOutboxItem>): Result<List<Long>> =
        Result.success(emptyList())

    override suspend fun pullRemoteChanges(sinceEpochMs: Long): Result<Int> =
        Result.success(0)
}

/**
 * Phase 4 offline-first Family Finance & Sync repository backed by Room.
 * Works fully offline without fake cloud state, and routes real network operations
 * through [syncGateway] when Supabase credentials and a valid session are present.
 */
class FamilyAndSyncRepository(
    private val ledgerDao: LedgerDao,
    val syncGateway: SupabaseSyncGateway = DisabledSupabaseSyncGateway,
    private val database: AppDatabase? = null,
    private val deviceIdProvider: () -> String = { "local-device" }
) {
    val familyGroups: Flow<List<FamilyGroup>> = ledgerDao.getAllFamilyGroups()
    val outboxItems: Flow<List<SyncOutboxItem>> = ledgerDao.getAllOutboxItems()
    val pendingOutboxCount: Flow<Int> = ledgerDao.getPendingOutboxCount()
    val conflictOutboxCount: Flow<Int> = ledgerDao.getConflictOutboxCount()
    val conflictOutboxItems: Flow<List<SyncOutboxItem>> = ledgerDao.getConflictOutboxItems()
    val allGranularPermissions: Flow<List<WalletGranularPermission>> = ledgerDao.getAllGranularPermissions()
    val permissionAuditLogs: Flow<List<PermissionAuditLog>> = ledgerDao.getAllPermissionAuditLogs()
    val allAllowanceRequests: Flow<List<AllowanceRequest>> = ledgerDao.getAllAllowanceRequests()
    val allMoneyRequests: Flow<List<MoneyRequest>> = ledgerDao.getAllMoneyRequests()
    val allInvitations: Flow<List<FamilyInvitation>> = ledgerDao.getAllInvitations()
    val syncCursors: Flow<List<SyncCursor>> = ledgerDao.getAllSyncCursors()
    val registeredDevices: Flow<List<RegisteredDevice>> = ledgerDao.getAllRegisteredDevices()

    private suspend fun <T> runAtomic(block: suspend () -> T): T {
        return if (database != null) database.withTransaction { block() } else block()
    }

    fun getMembers(groupId: Long): Flow<List<FamilyMember>> =
        ledgerDao.getMembersForGroup(groupId)

    fun getWalletPermissions(walletAccountId: Long): Flow<List<SharedWalletPermission>> =
        ledgerDao.getPermissionsForWallet(walletAccountId)

    fun getGranularPermissionsForWallet(walletAccountId: Long): Flow<List<WalletGranularPermission>> =
        ledgerDao.getGranularPermissionsForWallet(walletAccountId)

    fun getAllowanceRequests(groupId: Long): Flow<List<AllowanceRequest>> =
        ledgerDao.getAllowanceRequestsForGroup(groupId)

    fun getMoneyRequests(groupId: Long): Flow<List<MoneyRequest>> =
        ledgerDao.getMoneyRequestsForGroup(groupId)

    fun getInvitations(groupId: Long): Flow<List<FamilyInvitation>> =
        ledgerDao.getInvitationsForGroup(groupId)

    // -------------------------------------------------------------------------
    // Family Lifecycle
    // -------------------------------------------------------------------------
    suspend fun createFamilyGroup(name: String, ownerDisplayName: String, ownerPhoneMasked: String = ""): Long =
        runAtomic {
            val cleanName = name.trim()
            require(cleanName.isNotEmpty()) { "Family name cannot be empty" }
            val inviteCode = generateInviteCode()
            val groupId = ledgerDao.insertFamilyGroup(
                FamilyGroup(
                    name = cleanName,
                    inviteCode = inviteCode,
                    currency = "BDT"
                )
            )
            val ownerName = ownerDisplayName.trim().ifBlank { "Owner" }
            val ownerId = ledgerDao.insertFamilyMember(
                FamilyMember(
                    familyGroupId = groupId,
                    displayName = ownerName,
                    phoneMasked = ownerPhoneMasked.trim(),
                    role = FamilyRole.OWNER
                )
            )
            ledgerDao.insertPermissionAuditLog(
                PermissionAuditLog(
                    familyGroupId = groupId,
                    actorName = ownerName,
                    action = "FAMILY_CREATED",
                    targetType = "FAMILY",
                    targetId = groupId,
                    summary = "Created family '$cleanName' as OWNER"
                )
            )
            enqueueOutboxInternal("FAMILY_GROUP", groupId, "UPSERT", """{"id":$groupId,"name":"${escapeJson(cleanName)}","ownerId":$ownerId}""")
            groupId
        }

    suspend fun addMember(
        groupId: Long,
        displayName: String,
        phoneMasked: String = "",
        role: FamilyRole = FamilyRole.MEMBER
    ): Long {
        return ledgerDao.insertFamilyMember(
            FamilyMember(
                familyGroupId = groupId,
                displayName = displayName.trim(),
                phoneMasked = phoneMasked.trim(),
                role = role
            )
        )
    }

    suspend fun removeMember(
        groupId: Long,
        actorMemberId: Long,
        targetMemberId: Long
    ): Result<Unit> = runCatching {
        runAtomic {
            val actor = ledgerDao.getMemberById(actorMemberId)
                ?: throw IllegalStateException("Acting member not found.")
            val target = ledgerDao.getMemberById(targetMemberId)
                ?: throw IllegalStateException("Target member not found.")
            require(actor.familyGroupId == groupId && target.familyGroupId == groupId) {
                "Members must belong to the same family."
            }
            require(actor.isActive && (actor.role == FamilyRole.OWNER || actor.role == FamilyRole.ADMIN)) {
                "Only active OWNER or ADMIN can remove members."
            }
            require(target.role != FamilyRole.OWNER) {
                "Cannot remove the family OWNER."
            }

            // Soft-revoke member & immediately deactivate shared wallet permissions;
            // all historical financial records remain intact.
            ledgerDao.updateFamilyMember(target.copy(isActive = false))
            ledgerDao.deactivatePermissionsForMember(target.id)
            ledgerDao.insertPermissionAuditLog(
                PermissionAuditLog(
                    familyGroupId = groupId,
                    actorName = actor.displayName,
                    action = "MEMBER_REMOVED",
                    targetType = "MEMBER",
                    targetId = target.id,
                    summary = "Removed '${target.displayName}' and revoked all wallet permissions"
                )
            )
            enqueueOutboxInternal("FAMILY_MEMBER_REVOKE", target.id, "UPSERT", """{"memberId":${target.id},"isActive":false}""")
        }
    }

    suspend fun leaveFamily(groupId: Long, memberId: Long): Result<Unit> = runCatching {
        runAtomic {
            val member = ledgerDao.getMemberById(memberId)
                ?: throw IllegalStateException("Member not found.")
            require(member.familyGroupId == groupId && member.isActive) {
                "Member is not active in this family."
            }
            require(member.role != FamilyRole.OWNER) {
                "Owner cannot leave without transferring ownership first."
            }
            ledgerDao.updateFamilyMember(member.copy(isActive = false))
            ledgerDao.deactivatePermissionsForMember(member.id)
            ledgerDao.insertPermissionAuditLog(
                PermissionAuditLog(
                    familyGroupId = groupId,
                    actorName = member.displayName,
                    action = "MEMBER_LEFT",
                    targetType = "MEMBER",
                    targetId = member.id,
                    summary = "'${member.displayName}' left family; historical records preserved"
                )
            )
            enqueueOutboxInternal("FAMILY_MEMBER_LEAVE", member.id, "UPSERT", """{"memberId":${member.id},"isActive":false}""")
        }
    }

    // -------------------------------------------------------------------------
    // Invitations (unique code + QR payload + expiry + single-use + revoke)
    // -------------------------------------------------------------------------
    suspend fun createInvitation(
        groupId: Long,
        createdByMemberId: Long?,
        role: FamilyRole = FamilyRole.MEMBER,
        expiresInHours: Int = 48,
        singleUse: Boolean = true
    ): Result<FamilyInvitation> = runCatching {
        require(role == FamilyRole.ADMIN || role == FamilyRole.MEMBER) {
            "Invitations can only assign ADMIN or MEMBER role."
        }
        val group = ledgerDao.getFamilyGroupById(groupId)
            ?: throw IllegalStateException("Family group not found.")
        val code = generateInviteCode()
        val expiresAt = System.currentTimeMillis() + (expiresInHours.coerceIn(1, 168) * 3_600_000L)
        val qrPayload = "financemanager://invite?code=$code&family=${escapeJson(group.name)}&exp=$expiresAt"
        val invitation = FamilyInvitation(
            familyGroupId = groupId,
            code = code,
            qrPayload = qrPayload,
            role = role,
            createdByMemberId = createdByMemberId,
            singleUse = singleUse,
            expiresAt = expiresAt,
            status = InvitationStatus.PENDING
        )
        val id = ledgerDao.insertInvitation(invitation)
        ledgerDao.insertPermissionAuditLog(
            PermissionAuditLog(
                familyGroupId = groupId,
                actorName = createdByMemberId?.let { ledgerDao.getMemberById(it)?.displayName } ?: "Owner",
                action = "INVITE_CREATED",
                targetType = "INVITATION",
                targetId = id,
                summary = "Created ${if (singleUse) "single-use" else "multi-use"} invite $code (${role.name})"
            )
        )
        invitation.copy(id = id)
    }

    suspend fun acceptInvitation(
        rawCode: String,
        displayName: String,
        phoneMasked: String = "",
        nowMs: Long = System.currentTimeMillis()
    ): Result<FamilyMember> = runCatching {
        val code = extractCodeFromQrOrInput(rawCode)
        runAtomic {
            val inv = ledgerDao.getInvitationByCode(code)
                ?: throw IllegalArgumentException("Invitation code not found.")
            if (inv.status != InvitationStatus.PENDING) {
                throw IllegalStateException("Invitation is no longer active (${inv.status.name}).")
            }
            if (inv.expiresAt < nowMs) {
                ledgerDao.updateInvitation(inv.copy(status = InvitationStatus.EXPIRED, resolvedAt = nowMs))
                throw IllegalStateException("Invitation has expired.")
            }
            val cleanName = displayName.trim().ifBlank { "Member" }
            val member = FamilyMember(
                familyGroupId = inv.familyGroupId,
                displayName = cleanName,
                phoneMasked = phoneMasked.trim(),
                role = inv.role,
                isActive = true,
                joinedAt = nowMs
            )
            val memberId = ledgerDao.insertFamilyMember(member)
            if (inv.singleUse) {
                ledgerDao.updateInvitation(
                    inv.copy(
                        status = InvitationStatus.ACCEPTED,
                        acceptedByName = cleanName,
                        resolvedAt = nowMs
                    )
                )
            }
            ledgerDao.insertPermissionAuditLog(
                PermissionAuditLog(
                    familyGroupId = inv.familyGroupId,
                    actorName = cleanName,
                    action = "INVITE_ACCEPTED",
                    targetType = "INVITATION",
                    targetId = inv.id,
                    summary = "'$cleanName' joined via invite $code as ${inv.role.name}"
                )
            )
            member.copy(id = memberId)
        }
    }

    suspend fun rejectInvitation(invitationId: Long, nowMs: Long = System.currentTimeMillis()): Result<Unit> = runCatching {
        val inv = ledgerDao.getInvitationById(invitationId)
            ?: throw IllegalArgumentException("Invitation not found.")
        require(inv.status == InvitationStatus.PENDING) { "Only pending invitations can be rejected." }
        ledgerDao.updateInvitation(inv.copy(status = InvitationStatus.REJECTED, resolvedAt = nowMs))
    }

    suspend fun revokeInvitation(invitationId: Long, actorName: String = "Owner", nowMs: Long = System.currentTimeMillis()): Result<Unit> = runCatching {
        val inv = ledgerDao.getInvitationById(invitationId)
            ?: throw IllegalArgumentException("Invitation not found.")
        require(inv.status == InvitationStatus.PENDING) { "Only pending invitations can be revoked." }
        ledgerDao.updateInvitation(inv.copy(status = InvitationStatus.REVOKED, resolvedAt = nowMs))
        ledgerDao.insertPermissionAuditLog(
            PermissionAuditLog(
                familyGroupId = inv.familyGroupId,
                actorName = actorName,
                action = "INVITE_REVOKED",
                targetType = "INVITATION",
                targetId = inv.id,
                summary = "Revoked invite code ${inv.code}"
            )
        )
    }

    // -------------------------------------------------------------------------
    // Granular 8-Flag Wallet Permissions (all flags strictly independent)
    // -------------------------------------------------------------------------
    suspend fun setWalletPermission(
        walletAccountId: Long,
        memberId: Long,
        accessLevel: WalletAccessLevel,
        monthlyAllowanceLimitPoysha: Long = 0L
    ): Long {
        return ledgerDao.insertWalletPermission(
            SharedWalletPermission(
                walletAccountId = walletAccountId,
                memberId = memberId,
                accessLevel = accessLevel,
                monthlyAllowanceLimitPoysha = monthlyAllowanceLimitPoysha.coerceAtLeast(0L)
            )
        )
    }

    suspend fun setGranularWalletPermission(
        permission: WalletGranularPermission,
        walletOwnershipMode: WalletOwnershipMode,
        actorName: String,
        familyGroupId: Long?
    ): Result<Long> = runCatching {
        require(walletOwnershipMode != WalletOwnershipMode.PRIVATE) {
            "Cannot grant member permissions on a PRIVATE wallet. Switch to SHARED or FAMILY first."
        }
        val member = ledgerDao.getMemberById(permission.memberId)
            ?: throw IllegalStateException("Member not found.")
        require(member.isActive) { "Cannot grant permissions to an inactive/removed member." }

        val existing = ledgerDao.getGranularPermission(permission.walletAccountId, permission.memberId)
        val normalized = permission.copy(
            id = existing?.id ?: 0L,
            monthlyLimitPoysha = permission.monthlyLimitPoysha.coerceAtLeast(0L),
            updatedAt = System.currentTimeMillis()
        )
        val id = ledgerDao.upsertGranularPermission(normalized)
        val enabledFlags = buildList {
            if (normalized.viewBalance) add("viewBalance")
            if (normalized.viewTransactions) add("viewTx")
            if (normalized.addTransactions) add("addTx")
            if (normalized.editTransactions) add("editTx")
            if (normalized.approveTransactions) add("approveTx")
            if (normalized.spend) add("spend")
            if (normalized.transfer) add("transfer")
            if (normalized.manageSharing) add("manageSharing")
        }.joinToString(", ").ifEmpty { "NONE" }

        ledgerDao.insertPermissionAuditLog(
            PermissionAuditLog(
                familyGroupId = familyGroupId,
                actorName = actorName,
                action = "WALLET_PERMS_UPDATED",
                targetType = "WALLET",
                targetId = permission.walletAccountId,
                summary = "Set perms for '${member.displayName}': [$enabledFlags]"
            )
        )
        enqueueOutboxInternal(
            "WALLET_PERMISSION",
            id,
            "UPSERT",
            """{"walletId":${permission.walletAccountId},"memberId":${permission.memberId},"flags":"$enabledFlags"}"""
        )
        id
    }

    /**
     * Authoritative pure permission evaluator enforcing:
     *  - Owner always has full control of their own wallet.
     *  - PRIVATE wallets NEVER grant access to any other user (not even Family OWNER/ADMIN!).
     *  - Removed/inactive members ALWAYS return false.
     *  - All 8 flags are strictly independent (no flag implies any other).
     */
    fun canMemberAccessWallet(
        account: Account,
        member: FamilyMember,
        isWalletOwner: Boolean,
        permission: WalletGranularPermission?,
        flag: WalletPermissionFlag
    ): Boolean {
        if (isWalletOwner) return true
        if (!member.isActive) return false
        if (account.ownershipMode == WalletOwnershipMode.PRIVATE) return false
        if (permission == null || !permission.isActive) return false
        if (permission.walletAccountId != account.id || permission.memberId != member.id) return false

        return when (flag) {
            WalletPermissionFlag.VIEW_BALANCE -> permission.viewBalance
            WalletPermissionFlag.VIEW_TRANSACTIONS -> permission.viewTransactions
            WalletPermissionFlag.ADD_TRANSACTIONS -> permission.addTransactions
            WalletPermissionFlag.EDIT_TRANSACTIONS -> permission.editTransactions
            WalletPermissionFlag.APPROVE_TRANSACTIONS -> permission.approveTransactions
            WalletPermissionFlag.SPEND -> permission.spend
            WalletPermissionFlag.TRANSFER -> permission.transfer
            WalletPermissionFlag.MANAGE_SHARING -> permission.manageSharing
        }
    }

    // -------------------------------------------------------------------------
    // Allowance Workflow (Pending/Rejected = 0 balance change; Accepted = atomic once)
    // -------------------------------------------------------------------------
    suspend fun createAllowanceRequest(
        groupId: Long,
        fromMemberId: Long,
        toMemberId: Long,
        amountPoysha: Long,
        note: String = "",
        sourceWalletId: Long? = null,
        destinationWalletId: Long? = null
    ): Long {
        require(amountPoysha > 0L) { "Allowance amount must be positive" }
        if (sourceWalletId != null && destinationWalletId != null) {
            require(sourceWalletId != destinationWalletId) {
                "Allowance source and destination wallets must differ."
            }
        }
        return ledgerDao.insertAllowanceRequest(
            AllowanceRequest(
                familyGroupId = groupId,
                fromMemberId = fromMemberId,
                toMemberId = toMemberId,
                amountPoysha = amountPoysha,
                note = note.trim(),
                status = AllowanceRequestStatus.PENDING,
                sourceWalletId = sourceWalletId,
                destinationWalletId = destinationWalletId
            )
        )
    }

    suspend fun resolveAllowanceRequest(request: AllowanceRequest, approved: Boolean) {
        ledgerDao.updateAllowanceRequest(
            request.copy(
                status = if (approved) AllowanceRequestStatus.APPROVED else AllowanceRequestStatus.DECLINED,
                resolvedAt = System.currentTimeMillis()
            )
        )
    }

    /**
     * Atomically & idempotently accepts a PENDING allowance request by posting a balanced
     * double-entry TRANSFER between source & destination wallets.
     * Strictly excluded from income & expense totals!
     */
    suspend fun acceptAllowanceAtomic(
        allowanceId: Long,
        financeRepository: FinanceRepository,
        sourceWalletIdOverride: Long? = null,
        destinationWalletIdOverride: Long? = null
    ): Result<Long> = runCatching {
        runAtomic {
            val req = ledgerDao.getAllowanceRequestById(allowanceId)
                ?: throw IllegalArgumentException("Allowance request not found.")

            // Idempotency guard: if already accepted & posted, return existing txId without double-posting!
            val existingTxId = req.postedTransactionId
            if (req.status == AllowanceRequestStatus.APPROVED && existingTxId != null) {
                return@runAtomic existingTxId
            }
            require(req.status == AllowanceRequestStatus.PENDING) {
                "Only pending allowance requests can be accepted (current=${req.status.name})."
            }

            val srcId = sourceWalletIdOverride ?: req.sourceWalletId
                ?: throw IllegalArgumentException("Select a source wallet to send this allowance.")
            val dstId = destinationWalletIdOverride ?: req.destinationWalletId
                ?: throw IllegalArgumentException("Select a destination wallet to receive this allowance.")
            require(srcId != dstId) { "Source and destination wallets must be different." }

            val txResult = financeRepository.executeTransfer(
                fromAccountId = srcId,
                toAccountId = dstId,
                amount = Money.fromPoysha(req.amountPoysha),
                date = System.currentTimeMillis(),
                note = "Allowance: ${req.note}".trimEnd(':', ' ')
            )
            when (txResult) {
                is TransactionOperationResult.Success -> {
                    ledgerDao.updateAllowanceRequest(
                        req.copy(
                            status = AllowanceRequestStatus.APPROVED,
                            sourceWalletId = srcId,
                            destinationWalletId = dstId,
                            postedTransactionId = txResult.id,
                            resolvedAt = System.currentTimeMillis()
                        )
                    )
                    ledgerDao.insertPermissionAuditLog(
                        PermissionAuditLog(
                            familyGroupId = req.familyGroupId,
                            actorName = "System",
                            action = "ALLOWANCE_ACCEPTED",
                            targetType = "ALLOWANCE",
                            targetId = req.id,
                            summary = "Posted balanced allowance transfer tx #${txResult.id} (${req.amountPoysha} poysha)"
                        )
                    )
                    txResult.id
                }
                is TransactionOperationResult.InsufficientFunds -> {
                    throw IllegalStateException("Insufficient funds in '${txResult.accountName}'.")
                }
                is TransactionOperationResult.Error -> {
                    throw IllegalStateException(txResult.message)
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // Money / Transfer Request Workflow (full, partial, reject)
    // -------------------------------------------------------------------------
    suspend fun createMoneyRequest(
        groupId: Long,
        requesterMemberId: Long,
        payerMemberId: Long,
        requestedAmountPoysha: Long,
        targetWalletId: Long? = null,
        note: String = ""
    ): Result<MoneyRequest> = runCatching {
        require(requestedAmountPoysha > 0L) { "Requested amount must be positive." }
        val req = MoneyRequest(
            familyGroupId = groupId,
            requesterMemberId = requesterMemberId,
            payerMemberId = payerMemberId,
            targetWalletId = targetWalletId,
            requestedAmountPoysha = requestedAmountPoysha,
            approvedAmountPoysha = 0L,
            remainingAmountPoysha = requestedAmountPoysha,
            note = note.trim(),
            status = MoneyRequestStatus.PENDING
        )
        val id = ledgerDao.insertMoneyRequest(req)
        req.copy(id = id)
    }

    suspend fun respondToMoneyRequest(
        requestId: Long,
        approveAmountPoysha: Long,
        reject: Boolean = false
    ): Result<MoneyRequest> = runCatching {
        runAtomic {
            val req = ledgerDao.getMoneyRequestById(requestId)
                ?: throw IllegalArgumentException("Money request not found.")
            require(req.status == MoneyRequestStatus.PENDING || req.status == MoneyRequestStatus.PARTIALLY_APPROVED) {
                "Money request is already finalized (${req.status.name})."
            }

            val now = System.currentTimeMillis()
            val updated = if (reject) {
                req.copy(
                    status = MoneyRequestStatus.REJECTED,
                    resolvedAt = now,
                    updatedAt = now
                )
            } else {
                require(approveAmountPoysha > 0L && approveAmountPoysha <= req.remainingAmountPoysha) {
                    "Approval amount must be between 1 poysha and remaining ${req.remainingAmountPoysha} poysha."
                }
                val newApproved = Money.add(req.approvedAmountPoysha, approveAmountPoysha)
                val newRemaining = Money.subtract(req.requestedAmountPoysha, newApproved)
                val newStatus = if (newRemaining == 0L) {
                    MoneyRequestStatus.APPROVED
                } else {
                    MoneyRequestStatus.PARTIALLY_APPROVED
                }
                req.copy(
                    approvedAmountPoysha = newApproved,
                    remainingAmountPoysha = newRemaining,
                    status = newStatus,
                    resolvedAt = if (newRemaining == 0L) now else null,
                    updatedAt = now
                )
            }
            ledgerDao.updateMoneyRequest(updated)
            updated
        }
    }

    // -------------------------------------------------------------------------
    // Device Management & Revocation
    // -------------------------------------------------------------------------
    suspend fun ensureCurrentDeviceRegistered(deviceId: String, deviceName: String) {
        val existing = ledgerDao.getRegisteredDevice(deviceId)
        val now = System.currentTimeMillis()
        if (existing == null) {
            ledgerDao.upsertRegisteredDevice(
                RegisteredDevice(
                    deviceId = deviceId,
                    deviceName = deviceName,
                    lastActiveAt = now,
                    isCurrentDevice = true,
                    isRevoked = false
                )
            )
        } else {
            ledgerDao.updateRegisteredDevice(
                existing.copy(lastActiveAt = now, isCurrentDevice = true)
            )
        }
    }

    suspend fun revokeDevice(deviceId: String, actorName: String = "User"): Result<Unit> = runCatching {
        val device = ledgerDao.getRegisteredDevice(deviceId)
            ?: throw IllegalArgumentException("Device not found.")
        val now = System.currentTimeMillis()
        ledgerDao.updateRegisteredDevice(
            device.copy(isRevoked = true, revokedAt = now)
        )
        ledgerDao.insertPermissionAuditLog(
            PermissionAuditLog(
                actorName = actorName,
                action = "DEVICE_REVOKED",
                targetType = "DEVICE",
                summary = "Revoked device '${device.deviceName}'; future sync blocked, local history preserved"
            )
        )
        if (syncGateway.isEnabled) {
            syncGateway.revokeDeviceRemote(deviceId)
        }
    }

    // -------------------------------------------------------------------------
    // Offline-First Outbox Sync & Explicit Conflict Resolution
    // -------------------------------------------------------------------------
    suspend fun processOutboxSync(deviceId: String, maxBatch: Int = 50): Result<Int> = runCatching {
        if (!syncGateway.isEnabled) return@runCatching 0

        val device = ledgerDao.getRegisteredDevice(deviceId)
        if (device?.isRevoked == true) {
            throw IllegalStateException("DEVICE_REVOKED: This device has been revoked and cannot sync.")
        }

        val items = ledgerDao.getRetryableOutboxItems(maxRetries = 5, limit = maxBatch)
            .filter { it.entityType != "PENDING_TRANSACTION" && it.entityType != "RAW_SMS" }
        if (items.isEmpty()) return@runCatching 0

        val outcomes = syncGateway.pushOutboxDetailed(deviceId, items).getOrThrow()
        val outcomeByOp = outcomes.associateBy { it.operationId }
        val now = System.currentTimeMillis()
        var syncedCount = 0

        for (item in items) {
            val outcome = outcomeByOp[item.operationId]
            if (outcome == null) {
                ledgerDao.updateOutboxItem(
                    item.copy(
                        syncStatus = SyncStatus.FAILED,
                        retryCount = item.retryCount + 1,
                        lastError = "No acknowledgement returned by server",
                        updatedAt = now
                    )
                )
            } else {
                when (outcome.status) {
                    SyncStatus.SYNCED -> {
                        syncedCount++
                        ledgerDao.updateOutboxItem(
                            item.copy(
                                syncStatus = SyncStatus.SYNCED,
                                serverVersion = outcome.serverVersion,
                                lastError = null,
                                conflictJson = null,
                                updatedAt = now
                            )
                        )
                    }
                    SyncStatus.CONFLICT -> {
                        // NEVER silently overwrite — flag for explicit user review!
                        ledgerDao.updateOutboxItem(
                            item.copy(
                                syncStatus = SyncStatus.CONFLICT,
                                serverVersion = outcome.serverVersion,
                                conflictJson = outcome.conflictJson,
                                lastError = outcome.error ?: "Server version conflicts with local change",
                                updatedAt = now
                            )
                        )
                    }
                    else -> {
                        ledgerDao.updateOutboxItem(
                            item.copy(
                                syncStatus = SyncStatus.FAILED,
                                retryCount = item.retryCount + 1,
                                lastError = outcome.error ?: "Sync failed",
                                updatedAt = now
                            )
                        )
                    }
                }
            }
        }

        if (device != null) {
            ledgerDao.updateRegisteredDevice(device.copy(lastSyncAt = now, lastActiveAt = now))
        }
        val prevCursor = ledgerDao.getSyncCursor("global")?.cursorEpochMs ?: 0L
        val pulled = syncGateway.pullRemoteChanges(prevCursor).getOrDefault(0)
        ledgerDao.upsertSyncCursor(
            SyncCursor(
                resourceName = "global",
                cursorEpochMs = now,
                cursorToken = now.toString(),
                lastSyncedAt = now
            )
        )
        syncedCount + pulled
    }

    suspend fun resolveConflict(outboxId: Long, resolution: ConflictResolution): Result<Unit> = runCatching {
        val item = ledgerDao.getOutboxById(outboxId)
            ?: throw IllegalArgumentException("Outbox item not found.")
        require(item.syncStatus == SyncStatus.CONFLICT) { "Item is not in CONFLICT state." }
        val now = System.currentTimeMillis()
        when (resolution) {
            ConflictResolution.KEEP_LOCAL -> {
                ledgerDao.updateOutboxItem(
                    item.copy(
                        syncStatus = SyncStatus.PENDING_SYNC,
                        localVersion = item.localVersion + 1,
                        conflictJson = null,
                        lastError = null,
                        retryCount = 0,
                        updatedAt = now
                    )
                )
            }
            ConflictResolution.ACCEPT_SERVER, ConflictResolution.MARK_RESOLVED -> {
                ledgerDao.updateOutboxItem(
                    item.copy(
                        syncStatus = SyncStatus.SYNCED,
                        conflictJson = null,
                        lastError = null,
                        updatedAt = now
                    )
                )
            }
        }
    }

    private suspend fun enqueueOutboxInternal(
        entityType: String,
        entityId: Long,
        operation: String,
        payloadJson: String
    ) {
        val status = if (syncGateway.isEnabled) SyncStatus.PENDING_SYNC else SyncStatus.LOCAL_ONLY
        ledgerDao.insertOutboxItem(
            SyncOutboxItem(
                entityType = entityType,
                entityId = entityId,
                operation = operation,
                payloadJson = payloadJson,
                syncStatus = status,
                operationId = UUID.randomUUID().toString(),
                deviceId = deviceIdProvider(),
                localVersion = 1
            )
        )
    }

    fun extractCodeFromQrOrInput(input: String): String {
        val trimmed = input.trim()
        val match = Regex("[?&]code=([A-Za-z0-9]+)").find(trimmed)
        return (match?.groupValues?.get(1) ?: trimmed).uppercase()
    }

    private fun generateInviteCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val random = SecureRandom()
        return buildString(8) {
            repeat(8) { append(alphabet[random.nextInt(alphabet.length)]) }
        }
    }

    private fun escapeJson(value: String): String =
        value.replace("\\", "\\\\").replace("\"", "\\\"")
}
