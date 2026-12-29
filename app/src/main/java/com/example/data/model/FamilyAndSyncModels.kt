package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class SyncStatus {
    LOCAL_ONLY,
    PENDING_SYNC,
    SYNCED,
    FAILED
}

/**
 * Outbox table prepared for future Supabase cloud synchronization (Family Finance phase).
 * Remains LOCAL_ONLY while the app runs strictly offline.
 */
@Entity(
    tableName = "sync_outbox",
    indices = [
        Index(value = ["syncStatus"]),
        Index(value = ["entityType", "entityId"])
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
    val updatedAt: Long = System.currentTimeMillis()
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
    val resolvedAt: Long? = null
)
