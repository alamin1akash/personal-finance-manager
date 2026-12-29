package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class SyncStatus {
    LOCAL_ONLY,
    PENDING_SYNC,
    SYNCED,
    FAILED,
    CONFLICT
}

/**
 * Outbox table powering offline-first Supabase cloud synchronization.
 * Remains LOCAL_ONLY when the cloud backend is not configured or the user is signed out.
 */
@Entity(
    tableName = "sync_outbox",
    indices = [
        Index(value = ["syncStatus"]),
        Index(value = ["entityType", "entityId"]),
        Index(value = ["operationId"], unique = true)
    ]
)
data class SyncOutboxItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entityType: String,
    val entityId: Long,
    val operation: String, // "UPSERT", "DELETE"
    val payloadJson: String,
    val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY,
    val retryCount: Int = 0,
    val lastError: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val operationId: String = "",
    val userId: String? = null,
    val deviceId: String = "",
    val localVersion: Int = 1,
    val serverVersion: Int? = null,
    val conflictJson: String? = null
)

enum class FamilyRole {
    OWNER,
    ADMIN,
    MEMBER,
    VIEWER
}

enum class WalletAccessLevel {
    VIEW_ONLY,
    ADD_EXPENSE,
    FULL_CONTROL
}

enum class AllowanceRequestStatus {
    PENDING,
    APPROVED,
    DECLINED
}

enum class InvitationStatus {
    PENDING,
    ACCEPTED,
    REJECTED,
    REVOKED,
    EXPIRED
}

enum class MoneyRequestStatus {
    PENDING,
    PARTIALLY_APPROVED,
    APPROVED,
    REJECTED
}

@Entity(tableName = "family_groups")
data class FamilyGroup(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val remoteId: String? = null,
    val name: String,
    val inviteCode: String = "",
    val currency: String = "BDT",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "family_members",
    indices = [Index(value = ["familyGroupId"])]
)
data class FamilyMember(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val familyGroupId: Long,
    val remoteUserId: String? = null,
    val displayName: String,
    val phoneMasked: String = "",
    val role: FamilyRole = FamilyRole.MEMBER,
    val isActive: Boolean = true,
    val joinedAt: Long = System.currentTimeMillis()
)

/**
 * Legacy simple wallet permission entity (preserved untouched for DB migration safety).
 */
@Entity(
    tableName = "shared_wallet_permissions",
    indices = [
        Index(value = ["walletAccountId"]),
        Index(value = ["memberId"])
    ]
)
data class SharedWalletPermission(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val walletAccountId: Long,
    val memberId: Long,
    val accessLevel: WalletAccessLevel = WalletAccessLevel.VIEW_ONLY,
    val monthlyAllowanceLimitPoysha: Long = 0L
)

/**
 * Phase 4 granular 8-flag wallet permissions.
 * Every single flag is strictly independent (e.g., viewBalance != spend, addTransactions != approveTransactions).
 * Family OWNER/ADMIN never automatically gain access to another member's PRIVATE wallet.
 */
@Entity(
    tableName = "wallet_granular_permissions",
    indices = [
        Index(value = ["walletAccountId", "memberId"], unique = true),
        Index(value = ["memberId"])
    ]
)
data class WalletGranularPermission(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val walletAccountId: Long,
    val memberId: Long,
    val viewBalance: Boolean = false,
    val viewTransactions: Boolean = false,
    val addTransactions: Boolean = false,
    val editTransactions: Boolean = false,
    val approveTransactions: Boolean = false,
    val spend: Boolean = false,
    val transfer: Boolean = false,
    val manageSharing: Boolean = false,
    val monthlyLimitPoysha: Long = 0L,
    val isActive: Boolean = true,
    val grantedByMemberId: Long? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Immutable local audit log of permission, membership, and sync revocation events.
 */
@Entity(
    tableName = "permission_audit_logs",
    indices = [Index(value = ["familyGroupId"]), Index(value = ["createdAt"])]
)
data class PermissionAuditLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val familyGroupId: Long? = null,
    val actorName: String,
    val action: String,
    val targetType: String,
    val targetId: Long? = null,
    val summary: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "allowance_requests",
    indices = [Index(value = ["familyGroupId"])]
)
data class AllowanceRequest(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val familyGroupId: Long,
    val fromMemberId: Long,
    val toMemberId: Long,
    val amountPoysha: Long,
    val note: String = "",
    val status: AllowanceRequestStatus = AllowanceRequestStatus.PENDING,
    val createdAt: Long = System.currentTimeMillis(),
    val resolvedAt: Long? = null,
    val remoteId: String? = null,
    val sourceWalletId: Long? = null,
    val destinationWalletId: Long? = null,
    val postedTransactionId: Long? = null
)

/**
 * Request Money workflow supporting full approval, partial approval, accurate remaining amount,
 * and rejection. Unfulfilled requests are NEVER counted as income.
 */
@Entity(
    tableName = "money_requests",
    indices = [Index(value = ["familyGroupId"]), Index(value = ["status"])]
)
data class MoneyRequest(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val familyGroupId: Long,
    val requesterMemberId: Long,
    val payerMemberId: Long,
    val targetWalletId: Long? = null,
    val requestedAmountPoysha: Long,
    val approvedAmountPoysha: Long = 0L,
    val remainingAmountPoysha: Long = requestedAmountPoysha,
    val note: String = "",
    val status: MoneyRequestStatus = MoneyRequestStatus.PENDING,
    val remoteId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val resolvedAt: Long? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Family Invitation with unique code, scannable QR payload, expiry, and single-use flag.
 */
@Entity(
    tableName = "family_invitations",
    indices = [
        Index(value = ["familyGroupId"]),
        Index(value = ["code"], unique = true)
    ]
)
data class FamilyInvitation(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val familyGroupId: Long,
    val code: String,
    val qrPayload: String,
    val role: FamilyRole = FamilyRole.MEMBER,
    val createdByMemberId: Long? = null,
    val singleUse: Boolean = true,
    val expiresAt: Long,
    val status: InvitationStatus = InvitationStatus.PENDING,
    val acceptedByName: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val resolvedAt: Long? = null
)

/**
 * Per-resource delta sync cursor for incremental cloud pulls.
 */
@Entity(tableName = "sync_cursors")
data class SyncCursor(
    @PrimaryKey val resourceName: String,
    val cursorEpochMs: Long = 0L,
    val cursorToken: String = "",
    val lastSyncedAt: Long = 0L
)

/**
 * Registered sync devices allowing users to inspect & revoke devices without losing history.
 */
@Entity(tableName = "registered_devices")
data class RegisteredDevice(
    @PrimaryKey val deviceId: String,
    val deviceName: String,
    val lastSyncAt: Long = 0L,
    val lastActiveAt: Long = System.currentTimeMillis(),
    val isRevoked: Boolean = false,
    val isCurrentDevice: Boolean = false,
    val revokedAt: Long? = null
)
