package com.example.data.repository

import com.example.data.dao.LedgerDao
import com.example.data.model.AllowanceRequest
import com.example.data.model.AllowanceRequestStatus
import com.example.data.model.FamilyGroup
import com.example.data.model.FamilyMember
import com.example.data.model.FamilyRole
import com.example.data.model.SharedWalletPermission
import com.example.data.model.SyncOutboxItem
import com.example.data.model.SyncStatus
import com.example.data.model.WalletAccessLevel
import kotlinx.coroutines.flow.Flow
import java.security.SecureRandom

/**
 * Contract for future Supabase cloud synchronization (Family Finance phase).
 * Cloud sync remains DISABLED until explicitly approved and configured.
 */
interface SupabaseSyncGateway {
    val isEnabled: Boolean
    suspend fun pushOutboxBatch(items: List<SyncOutboxItem>): Result<List<Long>>
    suspend fun pullRemoteChanges(sinceEpochMs: Long): Result<Int>
}

/**
 * Local-only no-op gateway used until Supabase credentials & Family Finance phase are enabled.
 */
object DisabledSupabaseSyncGateway : SupabaseSyncGateway {
    override val isEnabled: Boolean = false

    override suspend fun pushOutboxBatch(items: List<SyncOutboxItem>): Result<List<Long>> {
        return Result.success(emptyList())
    }

    override suspend fun pullRemoteChanges(sinceEpochMs: Long): Result<Int> {
        return Result.success(0)
    }
}

/**
 * Local Room repository preparing Family Finance & Outbox sync architecture.
 * Zero network calls are performed; all records stay strictly on-device with SyncStatus.LOCAL_ONLY.
 */
class FamilyAndSyncRepository(
    private val ledgerDao: LedgerDao,
    val syncGateway: SupabaseSyncGateway = DisabledSupabaseSyncGateway
) {
    val familyGroups: Flow<List<FamilyGroup>> = ledgerDao.getAllFamilyGroups()
    val outboxItems: Flow<List<SyncOutboxItem>> = ledgerDao.getAllOutboxItems()
    val pendingOutboxCount: Flow<Int> = ledgerDao.getPendingOutboxCount()

    fun getMembers(groupId: Long): Flow<List<FamilyMember>> =
        ledgerDao.getMembersForGroup(groupId)

    fun getWalletPermissions(walletAccountId: Long): Flow<List<SharedWalletPermission>> =
        ledgerDao.getPermissionsForWallet(walletAccountId)

    fun getAllowanceRequests(groupId: Long): Flow<List<AllowanceRequest>> =
        ledgerDao.getAllowanceRequestsForGroup(groupId)

    suspend fun createFamilyGroup(name: String, ownerDisplayName: String): Long {
        val inviteCode = generateInviteCode()
        val groupId = ledgerDao.insertFamilyGroup(
            FamilyGroup(
                name = name.trim(),
                inviteCode = inviteCode,
                currency = "BDT"
            )
        )
        ledgerDao.insertFamilyMember(
            FamilyMember(
                familyGroupId = groupId,
                displayName = ownerDisplayName.trim().ifBlank { "Owner" },
                role = FamilyRole.OWNER
            )
        )
        ledgerDao.insertOutboxItem(
            SyncOutboxItem(
                entityType = "FAMILY_GROUP",
                entityId = groupId,
                operation = "UPSERT",
                payloadJson = """{"id":$groupId,"name":"${escapeJson(name.trim())}","inviteCode":"$inviteCode"}""",
                syncStatus = SyncStatus.LOCAL_ONLY
            )
        )
        return groupId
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

    suspend fun createAllowanceRequest(
        groupId: Long,
        fromMemberId: Long,
        toMemberId: Long,
        amountPoysha: Long,
        note: String = ""
    ): Long {
        require(amountPoysha > 0L) { "Allowance amount must be positive" }
        return ledgerDao.insertAllowanceRequest(
            AllowanceRequest(
                familyGroupId = groupId,
                fromMemberId = fromMemberId,
                toMemberId = toMemberId,
                amountPoysha = amountPoysha,
                note = note.trim(),
                status = AllowanceRequestStatus.PENDING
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

    private fun generateInviteCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val random = SecureRandom()
        return buildString(8) {
            repeat(8) {
                append(alphabet[random.nextInt(alphabet.length)])
            }
        }
    }

    private fun escapeJson(value: String): String =
        value.replace("\\", "\\\\").replace("\"", "\\\"")
}
