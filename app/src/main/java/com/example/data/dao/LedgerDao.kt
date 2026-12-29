package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.model.AllowanceRequest
import com.example.data.model.FamilyGroup
import com.example.data.model.FamilyInvitation
import com.example.data.model.FamilyMember
import com.example.data.model.JournalEntry
import com.example.data.model.JournalLine
import com.example.data.model.MoneyRequest
import com.example.data.model.PermissionAuditLog
import com.example.data.model.RegisteredDevice
import com.example.data.model.SharedWalletPermission
import com.example.data.model.SubCategory
import com.example.data.model.SyncCursor
import com.example.data.model.SyncOutboxItem
import com.example.data.model.SyncStatus
import com.example.data.model.TransactionRevision
import com.example.data.model.WalletGranularPermission
import kotlinx.coroutines.flow.Flow

@Dao
interface LedgerDao {

    // --- Double-Entry Journal ---
    @Query("SELECT * FROM journal_entries ORDER BY date DESC, id DESC")
    fun getAllJournalEntries(): Flow<List<JournalEntry>>

    @Query("SELECT * FROM journal_entries ORDER BY date DESC, id DESC")
    suspend fun getAllJournalEntriesSnapshot(): List<JournalEntry>

    @Query("SELECT * FROM journal_lines ORDER BY id ASC")
    suspend fun getAllJournalLinesSnapshot(): List<JournalLine>

    @Query("SELECT * FROM journal_lines WHERE journalEntryId = :entryId ORDER BY id ASC")
    suspend fun getLinesForEntry(entryId: Long): List<JournalLine>

    @Query(
        "SELECT * FROM journal_entries WHERE referenceType = :refType AND referenceId = :refId AND entryType != 'REVERSAL' ORDER BY id DESC LIMIT 1"
    )
    suspend fun getLatestActiveEntry(refType: String, refId: Long): JournalEntry?

    @Query("SELECT * FROM journal_entries WHERE reversalOfEntryId = :originalEntryId LIMIT 1")
    suspend fun getReversalForEntry(originalEntryId: Long): JournalEntry?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJournalEntry(entry: JournalEntry): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJournalEntries(entries: List<JournalEntry>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJournalLines(lines: List<JournalLine>)

    @Query("DELETE FROM journal_lines")
    suspend fun deleteAllJournalLines()

    @Query("DELETE FROM journal_entries")
    suspend fun deleteAllJournalEntries()

    @Transaction
    suspend fun insertJournalWithLines(entry: JournalEntry, lines: List<JournalLine>): Long {
        val entryId = insertJournalEntry(entry)
        val stampedLines = lines.map { it.copy(journalEntryId = entryId) }
        insertJournalLines(stampedLines)
        return entryId
    }

    // --- Audit Trail / Revisions ---
    @Query("SELECT * FROM transaction_revisions ORDER BY createdAt DESC, id DESC")
    fun getAllRevisions(): Flow<List<TransactionRevision>>

    @Query("SELECT * FROM transaction_revisions WHERE transactionId = :txId ORDER BY createdAt DESC, id DESC")
    fun getRevisionsForTransaction(txId: Long): Flow<List<TransactionRevision>>

    @Query("SELECT * FROM transaction_revisions ORDER BY createdAt DESC, id DESC")
    suspend fun getAllRevisionsSnapshot(): List<TransactionRevision>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRevision(revision: TransactionRevision): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRevisions(revisions: List<TransactionRevision>)

    @Query("DELETE FROM transaction_revisions")
    suspend fun deleteAllRevisions()

    // --- Subcategories ---
    @Query("SELECT * FROM subcategories ORDER BY name ASC")
    fun getAllSubCategories(): Flow<List<SubCategory>>

    @Query("SELECT * FROM subcategories WHERE categoryId = :categoryId ORDER BY name ASC")
    fun getSubCategoriesForCategory(categoryId: Long): Flow<List<SubCategory>>

    @Query("SELECT * FROM subcategories ORDER BY name ASC")
    suspend fun getAllSubCategoriesSnapshot(): List<SubCategory>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubCategory(subCategory: SubCategory): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubCategories(subCategories: List<SubCategory>)

    @Query("DELETE FROM subcategories WHERE id = :id")
    suspend fun deleteSubCategoryById(id: Long)

    @Query("DELETE FROM subcategories")
    suspend fun deleteAllSubCategories()

    // --- Sync Outbox (Offline-first Supabase cloud sync) ---
    @Query("SELECT * FROM sync_outbox ORDER BY createdAt DESC, id DESC")
    fun getAllOutboxItems(): Flow<List<SyncOutboxItem>>

    @Query("SELECT COUNT(*) FROM sync_outbox WHERE syncStatus IN ('LOCAL_ONLY', 'PENDING_SYNC')")
    fun getPendingOutboxCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM sync_outbox WHERE syncStatus = 'CONFLICT'")
    fun getConflictOutboxCount(): Flow<Int>

    @Query("SELECT * FROM sync_outbox WHERE syncStatus = 'CONFLICT' ORDER BY updatedAt DESC")
    fun getConflictOutboxItems(): Flow<List<SyncOutboxItem>>

    @Query("SELECT * FROM sync_outbox WHERE syncStatus = :status ORDER BY id ASC LIMIT :limit")
    suspend fun getOutboxByStatus(status: SyncStatus, limit: Int = 50): List<SyncOutboxItem>

    @Query("SELECT * FROM sync_outbox WHERE syncStatus IN ('PENDING_SYNC', 'FAILED') AND retryCount < :maxRetries ORDER BY id ASC LIMIT :limit")
    suspend fun getRetryableOutboxItems(maxRetries: Int = 5, limit: Int = 50): List<SyncOutboxItem>

    @Query("SELECT * FROM sync_outbox WHERE operationId = :operationId LIMIT 1")
    suspend fun getOutboxByOperationId(operationId: String): SyncOutboxItem?

    @Query("SELECT * FROM sync_outbox WHERE id = :id LIMIT 1")
    suspend fun getOutboxById(id: Long): SyncOutboxItem?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertOutboxItem(item: SyncOutboxItem): Long

    @Update
    suspend fun updateOutboxItem(item: SyncOutboxItem)

    @Query("DELETE FROM sync_outbox")
    suspend fun deleteAllOutboxItems()

    // --- Family Finance Architecture ---
    @Query("SELECT * FROM family_groups ORDER BY createdAt DESC")
    fun getAllFamilyGroups(): Flow<List<FamilyGroup>>

    @Query("SELECT * FROM family_groups WHERE id = :groupId LIMIT 1")
    suspend fun getFamilyGroupById(groupId: Long): FamilyGroup?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFamilyGroup(group: FamilyGroup): Long

    @Update
    suspend fun updateFamilyGroup(group: FamilyGroup)

    @Query("SELECT * FROM family_members WHERE familyGroupId = :groupId ORDER BY joinedAt ASC")
    fun getMembersForGroup(groupId: Long): Flow<List<FamilyMember>>

    @Query("SELECT * FROM family_members WHERE familyGroupId = :groupId ORDER BY joinedAt ASC")
    suspend fun getMembersForGroupSnapshot(groupId: Long): List<FamilyMember>

    @Query("SELECT * FROM family_members WHERE id = :memberId LIMIT 1")
    suspend fun getMemberById(memberId: Long): FamilyMember?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFamilyMember(member: FamilyMember): Long

    @Update
    suspend fun updateFamilyMember(member: FamilyMember)

    // Legacy wallet permissions (preserved)
    @Query("SELECT * FROM shared_wallet_permissions WHERE walletAccountId = :walletAccountId")
    fun getPermissionsForWallet(walletAccountId: Long): Flow<List<SharedWalletPermission>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWalletPermission(permission: SharedWalletPermission): Long

    // Phase 4 granular 8-flag wallet permissions
    @Query("SELECT * FROM wallet_granular_permissions ORDER BY updatedAt DESC")
    fun getAllGranularPermissions(): Flow<List<WalletGranularPermission>>

    @Query("SELECT * FROM wallet_granular_permissions WHERE walletAccountId = :walletAccountId")
    fun getGranularPermissionsForWallet(walletAccountId: Long): Flow<List<WalletGranularPermission>>

    @Query("SELECT * FROM wallet_granular_permissions WHERE walletAccountId = :walletAccountId AND memberId = :memberId LIMIT 1")
    suspend fun getGranularPermission(walletAccountId: Long, memberId: Long): WalletGranularPermission?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGranularPermission(permission: WalletGranularPermission): Long

    @Query("UPDATE wallet_granular_permissions SET isActive = 0, updatedAt = :timestamp WHERE memberId = :memberId")
    suspend fun deactivatePermissionsForMember(memberId: Long, timestamp: Long = System.currentTimeMillis())

    // Immutable permission / membership audit logs
    @Query("SELECT * FROM permission_audit_logs ORDER BY createdAt DESC, id DESC")
    fun getAllPermissionAuditLogs(): Flow<List<PermissionAuditLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPermissionAuditLog(log: PermissionAuditLog): Long

    // Allowance requests
    @Query("SELECT * FROM allowance_requests WHERE familyGroupId = :groupId ORDER BY createdAt DESC")
    fun getAllowanceRequestsForGroup(groupId: Long): Flow<List<AllowanceRequest>>

    @Query("SELECT * FROM allowance_requests ORDER BY createdAt DESC")
    fun getAllAllowanceRequests(): Flow<List<AllowanceRequest>>

    @Query("SELECT * FROM allowance_requests WHERE id = :id LIMIT 1")
    suspend fun getAllowanceRequestById(id: Long): AllowanceRequest?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllowanceRequest(request: AllowanceRequest): Long

    @Update
    suspend fun updateAllowanceRequest(request: AllowanceRequest)

    // Money requests (full / partial approval)
    @Query("SELECT * FROM money_requests ORDER BY createdAt DESC")
    fun getAllMoneyRequests(): Flow<List<MoneyRequest>>

    @Query("SELECT * FROM money_requests WHERE familyGroupId = :groupId ORDER BY createdAt DESC")
    fun getMoneyRequestsForGroup(groupId: Long): Flow<List<MoneyRequest>>

    @Query("SELECT * FROM money_requests WHERE id = :id LIMIT 1")
    suspend fun getMoneyRequestById(id: Long): MoneyRequest?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMoneyRequest(request: MoneyRequest): Long

    @Update
    suspend fun updateMoneyRequest(request: MoneyRequest)

    // Family invitations (code + QR + expiry + single-use)
    @Query("SELECT * FROM family_invitations ORDER BY createdAt DESC")
    fun getAllInvitations(): Flow<List<FamilyInvitation>>

    @Query("SELECT * FROM family_invitations WHERE familyGroupId = :groupId ORDER BY createdAt DESC")
    fun getInvitationsForGroup(groupId: Long): Flow<List<FamilyInvitation>>

    @Query("SELECT * FROM family_invitations WHERE code = :code LIMIT 1")
    suspend fun getInvitationByCode(code: String): FamilyInvitation?

    @Query("SELECT * FROM family_invitations WHERE id = :id LIMIT 1")
    suspend fun getInvitationById(id: Long): FamilyInvitation?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvitation(invitation: FamilyInvitation): Long

    @Update
    suspend fun updateInvitation(invitation: FamilyInvitation)

    // Sync cursors
    @Query("SELECT * FROM sync_cursors WHERE resourceName = :resourceName LIMIT 1")
    suspend fun getSyncCursor(resourceName: String): SyncCursor?

    @Query("SELECT * FROM sync_cursors")
    fun getAllSyncCursors(): Flow<List<SyncCursor>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSyncCursor(cursor: SyncCursor)

    // Registered sync devices
    @Query("SELECT * FROM registered_devices ORDER BY isCurrentDevice DESC, lastActiveAt DESC")
    fun getAllRegisteredDevices(): Flow<List<RegisteredDevice>>

    @Query("SELECT * FROM registered_devices WHERE deviceId = :deviceId LIMIT 1")
    suspend fun getRegisteredDevice(deviceId: String): RegisteredDevice?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRegisteredDevice(device: RegisteredDevice)

    @Update
    suspend fun updateRegisteredDevice(device: RegisteredDevice)
}
