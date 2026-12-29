package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.cloud.PhoneAuthManager
import com.example.cloud.SupabaseConfig
import com.example.data.database.AppDatabase
import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.data.model.AllowanceRequestStatus
import com.example.data.model.FamilyRole
import com.example.data.model.MoneyRequestStatus
import com.example.data.model.SyncOutboxItem
import com.example.data.model.SyncStatus
import com.example.data.model.TransactionType
import com.example.data.model.WalletGranularPermission
import com.example.data.model.WalletOwnershipMode
import com.example.data.repository.ConflictResolution
import com.example.data.repository.FamilyAndSyncRepository
import com.example.data.repository.FinanceRepository
import com.example.data.repository.OutboxPushOutcome
import com.example.data.repository.SupabaseSyncGateway
import com.example.data.repository.WalletPermissionFlag
import com.example.domain.LedgerEngine
import com.example.domain.Money
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.util.Base64
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
class Phase4SyncAndFamilyTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var financeRepo: FinanceRepository
    private lateinit var familyRepo: FamilyAndSyncRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        financeRepo = FinanceRepository(db.financeDao(), db.ledgerDao(), db)
        familyRepo = FamilyAndSyncRepository(db.ledgerDao(), database = db, deviceIdProvider = { "dev-test-1" })
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun phoneNormalizationAndMasking_handlesBangladeshAndInternational() {
        assertEquals("+8801712345678", PhoneAuthManager.normalizePhoneE164("01712345678"))
        assertEquals("+8801712345678", PhoneAuthManager.normalizePhoneE164("8801712345678"))
        assertEquals("+8801712345678", PhoneAuthManager.normalizePhoneE164("+880 1712-345678"))
        assertEquals("+14155551234", PhoneAuthManager.normalizePhoneE164("+1 (415) 555-1234"))
        assertNull(PhoneAuthManager.normalizePhoneE164("123"))

        assertEquals("+880 •••• 5678", PhoneAuthManager.maskPhone("+8801712345678"))
        assertTrue(PhoneAuthManager.maskPhone("+14155551234").endsWith("1234"))
    }

    @Test
    fun supabaseConfig_rejectsPlaceholderHttpAndServiceRoleKey() {
        assertFalse(SupabaseConfig.validate("YOUR_SUPABASE_URL", "YOUR_SUPABASE_ANON_KEY").isConfigured)
        assertFalse(SupabaseConfig.validate("http://example.supabase.co", "anon-key-123").isConfigured)

        val header = Base64.getUrlEncoder().withoutPadding().encodeToString("""{"alg":"HS256","typ":"JWT"}""".toByteArray())
        val srPayload = Base64.getUrlEncoder().withoutPadding().encodeToString("""{"role":"service_role"}""".toByteArray())
        val anonPayload = Base64.getUrlEncoder().withoutPadding().encodeToString("""{"role":"anon"}""".toByteArray())

        val fakeServiceRoleJwt = "$header.$srPayload.sig"
        val fakeAnonJwt = "$header.$anonPayload.sig"

        assertFalse(SupabaseConfig.validate("https://proj.supabase.co", fakeServiceRoleJwt).isConfigured)
        assertFalse(SupabaseConfig.validate("https://proj.supabase.co", "sb_secret_test_value_123").isConfigured)
        assertTrue(SupabaseConfig.validate("https://proj.supabase.co", "sb_publishable_test_value_123").isConfigured)
        assertTrue(SupabaseConfig.validate("https://proj.supabase.co", fakeAnonJwt).isConfigured)

        assertTrue(PhoneAuthManager.isValidEmail("user@example.com"))
        assertFalse(PhoneAuthManager.isValidEmail("not-an-email"))
        assertEquals("us•••@example.com", PhoneAuthManager.maskEmail("user@example.com"))
    }

    @Test
    fun migration5To6_preservesLegacyDataAndBackfillsOutboxOperationId() {
        val dbFile = File(context.cacheDir, "migration_5_6_test.db")
        if (dbFile.exists()) dbFile.delete()

        // Create a minimal v5 schema with real data
        val sqlite = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        sqlite.execSQL(
            """
            CREATE TABLE accounts (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                name TEXT NOT NULL, nameBn TEXT NOT NULL, type TEXT NOT NULL,
                initialBalance REAL NOT NULL, iconName TEXT NOT NULL, colorHex TEXT NOT NULL,
                isArchived INTEGER NOT NULL, openingBalanceDate INTEGER NOT NULL,
                createdAt INTEGER NOT NULL, last4Digits TEXT NOT NULL, senderKeywords TEXT NOT NULL
            )
            """.trimIndent()
        )
        sqlite.execSQL(
            "INSERT INTO accounts (name, nameBn, type, initialBalance, iconName, colorHex, isArchived, openingBalanceDate, createdAt, last4Digits, senderKeywords) VALUES ('bKash Main', 'বিকাশ', 'BKASH', 1250.50, 'phone', '#D12053', 0, 1000, 1000, '4321', 'bKash')"
        )
        sqlite.execSQL(
            """
            CREATE TABLE sync_outbox (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                entityType TEXT NOT NULL, entityId INTEGER NOT NULL, operation TEXT NOT NULL,
                payloadJson TEXT NOT NULL, syncStatus TEXT NOT NULL, retryCount INTEGER NOT NULL,
                lastError TEXT, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL
            )
            """.trimIndent()
        )
        sqlite.execSQL(
            "INSERT INTO sync_outbox (entityType, entityId, operation, payloadJson, syncStatus, retryCount, lastError, createdAt, updatedAt) VALUES ('ACCOUNT', 1, 'UPSERT', '{}', 'LOCAL_ONLY', 0, NULL, 1000, 1000)"
        )
        sqlite.execSQL(
            """
            CREATE TABLE allowance_requests (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                familyGroupId INTEGER NOT NULL, fromMemberId INTEGER NOT NULL, toMemberId INTEGER NOT NULL,
                amountPoysha INTEGER NOT NULL, note TEXT NOT NULL, status TEXT NOT NULL,
                createdAt INTEGER NOT NULL, resolvedAt INTEGER
            )
            """.trimIndent()
        )
        sqlite.version = 5
        sqlite.close()

        // Execute real MIGRATION_5_6 through SupportSQLiteOpenHelper
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbFile.absolutePath)
                .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(6) {
                    override fun onCreate(db: SupportSQLiteDatabase) {}
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                        AppDatabase.MIGRATION_5_6.migrate(db)
                    }
                })
                .build()
        )
        val migrated = helper.writableDatabase
        val accCursor = migrated.query("SELECT name, initialBalance, ownershipMode FROM accounts")
        assertTrue(accCursor.moveToFirst())
        assertEquals("bKash Main", accCursor.getString(0))
        assertEquals(1250.50, accCursor.getDouble(1), 0.001)
        assertEquals("PRIVATE", accCursor.getString(2))
        accCursor.close()

        val outboxCursor = migrated.query("SELECT operationId FROM sync_outbox WHERE id = 1")
        assertTrue(outboxCursor.moveToFirst())
        assertEquals("legacy-1", outboxCursor.getString(0))
        outboxCursor.close()

        // Verify newly created tables exist
        listOf(
            "wallet_granular_permissions",
            "permission_audit_logs",
            "money_requests",
            "family_invitations",
            "sync_cursors",
            "registered_devices"
        ).forEach { tbl ->
            val c = migrated.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$tbl'")
            assertTrue("Missing table $tbl after MIGRATION_5_6", c.moveToFirst())
            c.close()
        }

        helper.close()
        dbFile.delete()
    }

    @Test
    fun familyInvitations_singleUseExpiryAndRevokeEnforced() = runBlocking {
        val groupId = familyRepo.createFamilyGroup("Rahman Family", "Karim", "+880 •••• 1111")
        val members = db.ledgerDao().getMembersForGroupSnapshot(groupId)
        val ownerId = members.first().id

        // Valid single-use invite
        val inv = familyRepo.createInvitation(groupId, ownerId, FamilyRole.MEMBER, expiresInHours = 24, singleUse = true).getOrThrow()
        assertTrue(inv.qrPayload.contains("code=${inv.code}"))

        val joined = familyRepo.acceptInvitation(inv.qrPayload, "Ayesha", "+880 •••• 2222").getOrThrow()
        assertEquals(FamilyRole.MEMBER, joined.role)

        // Replay MUST fail
        assertTrue(familyRepo.acceptInvitation(inv.code, "Intruder").isFailure)

        // Expired invite MUST fail
        val expiredInv = familyRepo.createInvitation(groupId, ownerId, FamilyRole.MEMBER, expiresInHours = 1, singleUse = true).getOrThrow()
        assertTrue(familyRepo.acceptInvitation(expiredInv.code, "Late", nowMs = expiredInv.expiresAt + 10_000L).isFailure)

        // Revoked invite MUST fail
        val revokedInv = familyRepo.createInvitation(groupId, ownerId, FamilyRole.MEMBER, expiresInHours = 24, singleUse = true).getOrThrow()
        familyRepo.revokeInvitation(revokedInv.id).getOrThrow()
        assertTrue(familyRepo.acceptInvitation(revokedInv.code, "RevokedUser").isFailure)

        // Member cannot remove Owner
        assertTrue(familyRepo.removeMember(groupId, joined.id, ownerId).isFailure)
        // Owner removes member -> member inactive
        familyRepo.removeMember(groupId, ownerId, joined.id).getOrThrow()
        assertFalse(db.ledgerDao().getMemberById(joined.id)!!.isActive)
    }

    @Test
    fun granular8FlagPermissions_independentAndPrivateWalletIsolatedEvenFromOwner() = runBlocking {
        val groupId = familyRepo.createFamilyGroup("Test House", "OwnerUser")
        val owner = db.ledgerDao().getMembersForGroupSnapshot(groupId).first()
        val memberId = familyRepo.addMember(groupId, "MemberUser", role = FamilyRole.MEMBER)
        val member = db.ledgerDao().getMemberById(memberId)!!

        val privateAccId = financeRepo.insertAccount(
            Account(name = "Private Vault", type = AccountType.BANK, ownershipMode = WalletOwnershipMode.PRIVATE)
        )
        val sharedAccId = financeRepo.insertAccount(
            Account(name = "Household Cash", type = AccountType.CASH, ownershipMode = WalletOwnershipMode.SHARED)
        )
        val privateAcc = db.financeDao().getAccountById(privateAccId)!!
        val sharedAcc = db.financeDao().getAccountById(sharedAccId)!!

        // Even family OWNER gets ZERO access to another user's PRIVATE wallet
        assertFalse(familyRepo.canMemberAccessWallet(privateAcc, owner, isWalletOwner = false, permission = null, flag = WalletPermissionFlag.VIEW_BALANCE))
        assertTrue(familyRepo.canMemberAccessWallet(privateAcc, owner, isWalletOwner = true, permission = null, flag = WalletPermissionFlag.VIEW_BALANCE))

        // Grant ONLY viewBalance + addTransactions (NO spend, NO approve, NO transfer, NO manageSharing)
        val perm = WalletGranularPermission(
            walletAccountId = sharedAccId,
            memberId = memberId,
            viewBalance = true,
            viewTransactions = false,
            addTransactions = true,
            editTransactions = false,
            approveTransactions = false,
            spend = false,
            transfer = false,
            manageSharing = false
        )
        // Sharing a PRIVATE wallet MUST fail
        assertTrue(familyRepo.setGranularWalletPermission(perm.copy(walletAccountId = privateAccId), WalletOwnershipMode.PRIVATE, "OwnerUser", groupId).isFailure)
        familyRepo.setGranularWalletPermission(perm, WalletOwnershipMode.SHARED, "OwnerUser", groupId).getOrThrow()

        val saved = db.ledgerDao().getGranularPermission(sharedAccId, memberId)!!
        assertTrue(familyRepo.canMemberAccessWallet(sharedAcc, member, false, saved, WalletPermissionFlag.VIEW_BALANCE))
        assertTrue(familyRepo.canMemberAccessWallet(sharedAcc, member, false, saved, WalletPermissionFlag.ADD_TRANSACTIONS))
        assertFalse(familyRepo.canMemberAccessWallet(sharedAcc, member, false, saved, WalletPermissionFlag.SPEND))
        assertFalse(familyRepo.canMemberAccessWallet(sharedAcc, member, false, saved, WalletPermissionFlag.APPROVE_TRANSACTIONS))
        assertFalse(familyRepo.canMemberAccessWallet(sharedAcc, member, false, saved, WalletPermissionFlag.TRANSFER))
        assertFalse(familyRepo.canMemberAccessWallet(sharedAcc, member, false, saved, WalletPermissionFlag.MANAGE_SHARING))

        // Audit log recorded
        val logs = db.ledgerDao().getAllPermissionAuditLogs().first()
        assertTrue(logs.any { it.action == "WALLET_PERMS_UPDATED" })
    }

    @Test
    fun allowanceWorkflow_pendingZeroChange_acceptAtomicIdempotent_excludedFromIncomeExpense() = runBlocking {
        val groupId = familyRepo.createFamilyGroup("Allowance Family", "Parent")
        val parent = db.ledgerDao().getMembersForGroupSnapshot(groupId).first()
        val childId = familyRepo.addMember(groupId, "Child")

        val parentWallet = financeRepo.insertAccount(Account(name = "Parent Bank", type = AccountType.BANK, initialBalance = 10000.0))
        val childWallet = financeRepo.insertAccount(Account(name = "Child bKash", type = AccountType.BKASH, initialBalance = 0.0))

        // Send ৳3,000 pending allowance
        val allowanceId = familyRepo.createAllowanceRequest(
            groupId = groupId,
            fromMemberId = parent.id,
            toMemberId = childId,
            amountPoysha = Money.toPoysha(3000.0),
            note = "Weekly pocket money",
            sourceWalletId = parentWallet,
            destinationWalletId = childWallet
        )

        // While PENDING: ZERO balance movement
        assertEquals(Money.toPoysha(10000.0), financeRepo.calculateAccountBalancePoysha(parentWallet))
        assertEquals(0L, financeRepo.calculateAccountBalancePoysha(childWallet))

        // Accept atomically
        val txId1 = familyRepo.acceptAllowanceAtomic(allowanceId, financeRepo).getOrThrow()
        assertEquals(Money.toPoysha(7000.0), financeRepo.calculateAccountBalancePoysha(parentWallet))
        assertEquals(Money.toPoysha(3000.0), financeRepo.calculateAccountBalancePoysha(childWallet))

        // Duplicate accept MUST be idempotent (same txId, no double debit/credit!)
        val txId2 = familyRepo.acceptAllowanceAtomic(allowanceId, financeRepo).getOrThrow()
        assertEquals(txId1, txId2)
        assertEquals(Money.toPoysha(7000.0), financeRepo.calculateAccountBalancePoysha(parentWallet))
        assertEquals(Money.toPoysha(3000.0), financeRepo.calculateAccountBalancePoysha(childWallet))

        // Verify strictly excluded from income & expense totals and double-entry balanced!
        val allTx = db.financeDao().getAllTransactionsSnapshot()
        assertEquals(1, allTx.size)
        assertEquals(TransactionType.TRANSFER, allTx.first().type)
        val totals = LedgerEngine.calculatePeriodTotalsPoysha(allTx)
        assertEquals(0L, totals.incomePoysha)
        assertEquals(0L, totals.expensePoysha)
        assertEquals(Money.toPoysha(3000.0), totals.transferVolumePoysha)

        val lines = db.ledgerDao().getAllJournalLinesSnapshot()
        assertEquals(lines.sumOf { it.debitPoysha }, lines.sumOf { it.creditPoysha })
    }

    @Test
    fun moneyRequest_supportsPartialApprovalAndAccurateRemainingAmount() = runBlocking {
        val groupId = familyRepo.createFamilyGroup("Req Family", "Dad")
        val dad = db.ledgerDao().getMembersForGroupSnapshot(groupId).first()
        val sonId = familyRepo.addMember(groupId, "Son")

        val req = familyRepo.createMoneyRequest(groupId, sonId, dad.id, Money.toPoysha(5000.0), note = "Books").getOrThrow()
        assertEquals(MoneyRequestStatus.PENDING, req.status)
        assertEquals(Money.toPoysha(5000.0), req.remainingAmountPoysha)

        // Partial approve ৳2,000 -> remaining ৳3,000
        val partial = familyRepo.respondToMoneyRequest(req.id, Money.toPoysha(2000.0)).getOrThrow()
        assertEquals(MoneyRequestStatus.PARTIALLY_APPROVED, partial.status)
        assertEquals(Money.toPoysha(2000.0), partial.approvedAmountPoysha)
        assertEquals(Money.toPoysha(3000.0), partial.remainingAmountPoysha)

        // Cannot over-approve remaining amount
        assertTrue(familyRepo.respondToMoneyRequest(req.id, Money.toPoysha(3500.0)).isFailure)

        // Approve remaining ৳3,000 -> fully APPROVED
        val done = familyRepo.respondToMoneyRequest(req.id, Money.toPoysha(3000.0)).getOrThrow()
        assertEquals(MoneyRequestStatus.APPROVED, done.status)
        assertEquals(0L, done.remainingAmountPoysha)
        assertNotNull(done.resolvedAt)

        // Unfulfilled/fulfilled money requests never mutate transaction income
        assertEquals(0, db.financeDao().getAllTransactionsSnapshot().size)
    }

    @Test
    fun syncOutbox_detectsConflictsAndDeviceRevocationBlocksFutureSync() = runBlocking {
        val fakeGateway = object : SupabaseSyncGateway {
            override val isEnabled: Boolean = true
            override suspend fun pushOutboxBatch(items: List<SyncOutboxItem>) = Result.success(emptyList<Long>())
            override suspend fun pushOutboxDetailed(deviceId: String, items: List<SyncOutboxItem>): Result<List<OutboxPushOutcome>> {
                return Result.success(
                    items.mapIndexed { idx, it ->
                        if (idx == 0) {
                            OutboxPushOutcome(it.operationId, SyncStatus.SYNCED, serverVersion = 2)
                        } else {
                            OutboxPushOutcome(it.operationId, SyncStatus.CONFLICT, serverVersion = 5, conflictJson = """{"amount":999}""", error = "Version mismatch")
                        }
                    }
                )
            }
            override suspend fun pullRemoteChanges(sinceEpochMs: Long) = Result.success(1)
        }

        val syncRepo = FamilyAndSyncRepository(db.ledgerDao(), syncGateway = fakeGateway, database = db)
        syncRepo.ensureCurrentDeviceRegistered("dev-1", "Pixel Test")

        val op1 = db.ledgerDao().insertOutboxItem(
            SyncOutboxItem(entityType = "ACCOUNT", entityId = 1, operation = "UPSERT", payloadJson = "{}", syncStatus = SyncStatus.PENDING_SYNC, operationId = UUID.randomUUID().toString(), deviceId = "dev-1")
        )
        val op2 = db.ledgerDao().insertOutboxItem(
            SyncOutboxItem(entityType = "TRANSACTION", entityId = 2, operation = "UPSERT", payloadJson = "{}", syncStatus = SyncStatus.PENDING_SYNC, operationId = UUID.randomUUID().toString(), deviceId = "dev-1")
        )

        syncRepo.processOutboxSync("dev-1").getOrThrow()

        assertEquals(SyncStatus.SYNCED, db.ledgerDao().getOutboxById(op1)!!.syncStatus)
        assertEquals(SyncStatus.CONFLICT, db.ledgerDao().getOutboxById(op2)!!.syncStatus)
        assertEquals("""{"amount":999}""", db.ledgerDao().getOutboxById(op2)!!.conflictJson)

        // Explicit conflict resolution: keep local -> re-queued with bumped version
        syncRepo.resolveConflict(op2, ConflictResolution.KEEP_LOCAL).getOrThrow()
        val resolved = db.ledgerDao().getOutboxById(op2)!!
        assertEquals(SyncStatus.PENDING_SYNC, resolved.syncStatus)
        assertEquals(2, resolved.localVersion)

        // Revoking device blocks future sync without deleting records
        syncRepo.revokeDevice("dev-1").getOrThrow()
        val blockedResult = syncRepo.processOutboxSync("dev-1")
        assertTrue(blockedResult.isFailure)
        assertTrue(blockedResult.exceptionOrNull()!!.message!!.contains("DEVICE_REVOKED"))
        assertNotNull(db.ledgerDao().getOutboxById(op1))
        assertNotNull(db.ledgerDao().getOutboxById(op2))
    }
}
