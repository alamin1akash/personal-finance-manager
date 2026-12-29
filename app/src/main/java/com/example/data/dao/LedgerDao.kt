package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.model.AllowanceRequest
import com.example.data.model.FamilyGroup
import com.example.data.model.FamilyMember
import com.example.data.model.JournalEntry
import com.example.data.model.JournalLine
import com.example.data.model.SharedWalletPermission
import com.example.data.model.SubCategory
import com.example.data.model.SyncOutboxItem
import com.example.data.model.SyncStatus
import com.example.data.model.TransactionRevision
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

    // --- Sync Outbox (prepared for future Supabase cloud sync) ---
    @Query("SELECT * FROM sync_outbox ORDER BY createdAt DESC, id DESC")
    fun getAllOutboxItems(): Flow<List<SyncOutboxItem>>

    @Query("SELECT COUNT(*) FROM sync_outbox WHERE syncStatus IN ('LOCAL_ONLY', 'PENDING_SYNC')")
    fun getPendingOutboxCount(): Flow<Int>

    @Query("SELECT * FROM sync_outbox WHERE syncStatus = :status ORDER BY id ASC LIMIT :limit")
    suspend fun getOutboxByStatus(status: SyncStatus, limit: Int = 50): List<SyncOutboxItem>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOutboxItem(item: SyncOutboxItem): Long

    @Update
    suspend fun updateOutboxItem(item: SyncOutboxItem)

    @Query("DELETE FROM sync_outbox")
    suspend fun deleteAllOutboxItems()

    // --- Family Finance Architecture (Local-only preparation) ---
    @Query("SELECT * FROM family_groups ORDER BY createdAt DESC")
    fun getAllFamilyGroups(): Flow<List<FamilyGroup>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFamilyGroup(group: FamilyGroup): Long

    @Update
    suspend fun updateFamilyGroup(group: FamilyGroup)

    @Query("SELECT * FROM family_members WHERE familyGroupId = :groupId ORDER BY joinedAt ASC")
    fun getMembersForGroup(groupId: Long): Flow<List<FamilyMember>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFamilyMember(member: FamilyMember): Long

    @Update
    suspend fun updateFamilyMember(member: FamilyMember)

    @Query("SELECT * FROM shared_wallet_permissions WHERE walletAccountId = :walletAccountId")
    fun getPermissionsForWallet(walletAccountId: Long): Flow<List<SharedWalletPermission>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWalletPermission(permission: SharedWalletPermission): Long

    @Query("SELECT * FROM allowance_requests WHERE familyGroupId = :groupId ORDER BY createdAt DESC")
    fun getAllowanceRequestsForGroup(groupId: Long): Flow<List<AllowanceRequest>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllowanceRequest(request: AllowanceRequest): Long

    @Update
    suspend fun updateAllowanceRequest(request: AllowanceRequest)
}
