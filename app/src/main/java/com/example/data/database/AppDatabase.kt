package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.dao.FinanceDao
import com.example.data.dao.LedgerDao
import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.data.model.AllowanceRequest
import com.example.data.model.Budget
import com.example.data.model.Category
import com.example.data.model.CategoryType
import com.example.data.model.FamilyGroup
import com.example.data.model.FamilyInvitation
import com.example.data.model.FamilyMember
import com.example.data.model.InvoiceRecord
import com.example.data.model.JournalEntry
import com.example.data.model.JournalLine
import com.example.data.model.Loan
import com.example.data.model.LoanPayment
import com.example.data.model.MoneyRequest
import com.example.data.model.P2pPaymentRequest
import com.example.data.model.PendingTransaction
import com.example.data.model.PermissionAuditLog
import com.example.data.model.RecurringBill
import com.example.data.model.RegisteredDevice
import com.example.data.model.SavingsGoal
import com.example.data.model.SharedWalletPermission
import com.example.data.model.SubCategory
import com.example.data.model.SyncCursor
import com.example.data.model.SyncOutboxItem
import com.example.data.model.Transaction
import com.example.data.model.TransactionRevision
import com.example.data.model.WalletGranularPermission
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        Account::class,
        Category::class,
        Transaction::class,
        Loan::class,
        LoanPayment::class,
        Budget::class,
        SavingsGoal::class,
        PendingTransaction::class,
        JournalEntry::class,
        JournalLine::class,
        TransactionRevision::class,
        SubCategory::class,
        SyncOutboxItem::class,
        FamilyGroup::class,
        FamilyMember::class,
        SharedWalletPermission::class,
        AllowanceRequest::class,
        WalletGranularPermission::class,
        PermissionAuditLog::class,
        MoneyRequest::class,
        FamilyInvitation::class,
        SyncCursor::class,
        RegisteredDevice::class,
        RecurringBill::class,
        InvoiceRecord::class,
        P2pPaymentRequest::class
    ],
    version = 8,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun financeDao(): FinanceDao
    abstract fun ledgerDao(): LedgerDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Safely add date to loans table and migrate existing records
                db.execSQL("ALTER TABLE loans ADD COLUMN date INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE loans SET date = createdAt WHERE date = 0 AND createdAt > 0")

                // Safely add openingBalanceDate to accounts table and migrate existing records
                db.execSQL("ALTER TABLE accounts ADD COLUMN openingBalanceDate INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE accounts SET openingBalanceDate = createdAt WHERE openingBalanceDate = 0 AND createdAt > 0")

                // Transparent migration for transactions: any transaction with 0 or null date
                // is safely updated from any fallback timestamp or explicit valid epoch
                db.execSQL("UPDATE transactions SET date = (strftime('%s', 'now') * 1000) WHERE date IS NULL OR date <= 0")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE accounts ADD COLUMN last4Digits TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE accounts ADD COLUMN senderKeywords TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `pending_transactions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `sourceApp` TEXT NOT NULL,
                        `senderTitle` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `amount` REAL NOT NULL,
                        `fee` REAL NOT NULL DEFAULT 0.0,
                        `matchedAccountId` INTEGER,
                        `matchedToAccountId` INTEGER,
                        `suggestedCategoryId` INTEGER,
                        `accountLast4` TEXT NOT NULL DEFAULT '',
                        `trxId` TEXT NOT NULL DEFAULT '',
                        `reportedBalance` REAL,
                        `note` TEXT NOT NULL DEFAULT '',
                        `snippet` TEXT NOT NULL DEFAULT '',
                        `confidence` INTEGER NOT NULL DEFAULT 80,
                        `status` TEXT NOT NULL DEFAULT 'PENDING',
                        `dedupKey` TEXT NOT NULL,
                        `detectedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_pending_transactions_dedupKey` ON `pending_transactions` (`dedupKey`)"
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE pending_transactions ADD COLUMN merchantKey TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE pending_transactions ADD COLUMN postedTransactionId INTEGER")
                db.execSQL("ALTER TABLE pending_transactions ADD COLUMN feeTransactionId INTEGER")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `journal_entries` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `entryType` TEXT NOT NULL,
                        `referenceType` TEXT NOT NULL,
                        `referenceId` INTEGER NOT NULL,
                        `description` TEXT NOT NULL,
                        `date` INTEGER NOT NULL,
                        `reversalOfEntryId` INTEGER,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_journal_entries_referenceType_referenceId` ON `journal_entries` (`referenceType`, `referenceId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_journal_entries_date` ON `journal_entries` (`date`)"
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `journal_lines` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `journalEntryId` INTEGER NOT NULL,
                        `ledgerAccountCode` TEXT NOT NULL,
                        `walletAccountId` INTEGER,
                        `debitPoysha` INTEGER NOT NULL,
                        `creditPoysha` INTEGER NOT NULL,
                        `memo` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_journal_lines_journalEntryId` ON `journal_lines` (`journalEntryId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_journal_lines_ledgerAccountCode` ON `journal_lines` (`ledgerAccountCode`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_journal_lines_walletAccountId` ON `journal_lines` (`walletAccountId`)"
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `transaction_revisions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `transactionId` INTEGER NOT NULL,
                        `action` TEXT NOT NULL,
                        `previousType` TEXT NOT NULL,
                        `previousAmountPoysha` INTEGER NOT NULL,
                        `previousAccountId` INTEGER NOT NULL,
                        `previousToAccountId` INTEGER,
                        `previousCategoryId` INTEGER,
                        `previousNote` TEXT NOT NULL,
                        `newAmountPoysha` INTEGER,
                        `newNote` TEXT,
                        `journalReversalEntryId` INTEGER,
                        `reason` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_transaction_revisions_transactionId` ON `transaction_revisions` (`transactionId`)"
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `subcategories` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `categoryId` INTEGER NOT NULL,
                        `name` TEXT NOT NULL,
                        `nameBn` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_subcategories_categoryId` ON `subcategories` (`categoryId`)"
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sync_outbox` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `entityType` TEXT NOT NULL,
                        `entityId` INTEGER NOT NULL,
                        `operation` TEXT NOT NULL,
                        `payloadJson` TEXT NOT NULL,
                        `syncStatus` TEXT NOT NULL,
                        `retryCount` INTEGER NOT NULL,
                        `lastError` TEXT,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_sync_outbox_syncStatus` ON `sync_outbox` (`syncStatus`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_sync_outbox_entityType_entityId` ON `sync_outbox` (`entityType`, `entityId`)"
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `family_groups` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `remoteId` TEXT,
                        `name` TEXT NOT NULL,
                        `inviteCode` TEXT NOT NULL,
                        `currency` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `family_members` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `familyGroupId` INTEGER NOT NULL,
                        `remoteUserId` TEXT,
                        `displayName` TEXT NOT NULL,
                        `phoneMasked` TEXT NOT NULL,
                        `role` TEXT NOT NULL,
                        `isActive` INTEGER NOT NULL,
                        `joinedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_family_members_familyGroupId` ON `family_members` (`familyGroupId`)"
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `shared_wallet_permissions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `walletAccountId` INTEGER NOT NULL,
                        `memberId` INTEGER NOT NULL,
                        `accessLevel` TEXT NOT NULL,
                        `monthlyAllowanceLimitPoysha` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_shared_wallet_permissions_walletAccountId` ON `shared_wallet_permissions` (`walletAccountId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_shared_wallet_permissions_memberId` ON `shared_wallet_permissions` (`memberId`)"
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `allowance_requests` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `familyGroupId` INTEGER NOT NULL,
                        `fromMemberId` INTEGER NOT NULL,
                        `toMemberId` INTEGER NOT NULL,
                        `amountPoysha` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `resolvedAt` INTEGER
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_allowance_requests_familyGroupId` ON `allowance_requests` (`familyGroupId`)"
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Safely extend accounts for PRIVATE / SHARED / FAMILY ownership metadata
                db.execSQL("ALTER TABLE accounts ADD COLUMN ownershipMode TEXT NOT NULL DEFAULT 'PRIVATE'")
                db.execSQL("ALTER TABLE accounts ADD COLUMN remoteId TEXT")
                db.execSQL("ALTER TABLE accounts ADD COLUMN ownerUserId TEXT")

                // Safely extend sync_outbox for idempotency, device attribution & conflict tracking
                db.execSQL("ALTER TABLE sync_outbox ADD COLUMN operationId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE sync_outbox ADD COLUMN userId TEXT")
                db.execSQL("ALTER TABLE sync_outbox ADD COLUMN deviceId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE sync_outbox ADD COLUMN localVersion INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE sync_outbox ADD COLUMN serverVersion INTEGER")
                db.execSQL("ALTER TABLE sync_outbox ADD COLUMN conflictJson TEXT")
                // Backfill unique operationId for any pre-existing v5 outbox rows
                db.execSQL("UPDATE sync_outbox SET operationId = 'legacy-' || id WHERE operationId = ''")
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_sync_outbox_operationId` ON `sync_outbox` (`operationId`)"
                )

                // Safely extend allowance_requests for atomic double-entry posting linkage
                db.execSQL("ALTER TABLE allowance_requests ADD COLUMN remoteId TEXT")
                db.execSQL("ALTER TABLE allowance_requests ADD COLUMN sourceWalletId INTEGER")
                db.execSQL("ALTER TABLE allowance_requests ADD COLUMN destinationWalletId INTEGER")
                db.execSQL("ALTER TABLE allowance_requests ADD COLUMN postedTransactionId INTEGER")

                // Granular 8-flag independent wallet permissions
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `wallet_granular_permissions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `walletAccountId` INTEGER NOT NULL,
                        `memberId` INTEGER NOT NULL,
                        `viewBalance` INTEGER NOT NULL,
                        `viewTransactions` INTEGER NOT NULL,
                        `addTransactions` INTEGER NOT NULL,
                        `editTransactions` INTEGER NOT NULL,
                        `approveTransactions` INTEGER NOT NULL,
                        `spend` INTEGER NOT NULL,
                        `transfer` INTEGER NOT NULL,
                        `manageSharing` INTEGER NOT NULL,
                        `monthlyLimitPoysha` INTEGER NOT NULL,
                        `isActive` INTEGER NOT NULL,
                        `grantedByMemberId` INTEGER,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_wallet_granular_permissions_walletAccountId_memberId` ON `wallet_granular_permissions` (`walletAccountId`, `memberId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_wallet_granular_permissions_memberId` ON `wallet_granular_permissions` (`memberId`)"
                )

                // Immutable permission / membership / device audit log
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `permission_audit_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `familyGroupId` INTEGER,
                        `actorName` TEXT NOT NULL,
                        `action` TEXT NOT NULL,
                        `targetType` TEXT NOT NULL,
                        `targetId` INTEGER,
                        `summary` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_permission_audit_logs_familyGroupId` ON `permission_audit_logs` (`familyGroupId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_permission_audit_logs_createdAt` ON `permission_audit_logs` (`createdAt`)"
                )

                // Money / transfer requests with partial approval support
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `money_requests` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `familyGroupId` INTEGER NOT NULL,
                        `requesterMemberId` INTEGER NOT NULL,
                        `payerMemberId` INTEGER NOT NULL,
                        `targetWalletId` INTEGER,
                        `requestedAmountPoysha` INTEGER NOT NULL,
                        `approvedAmountPoysha` INTEGER NOT NULL,
                        `remainingAmountPoysha` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `remoteId` TEXT,
                        `createdAt` INTEGER NOT NULL,
                        `resolvedAt` INTEGER,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_money_requests_familyGroupId` ON `money_requests` (`familyGroupId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_money_requests_status` ON `money_requests` (`status`)"
                )

                // Family invitations (unique code + QR + expiry + single-use)
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `family_invitations` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `familyGroupId` INTEGER NOT NULL,
                        `code` TEXT NOT NULL,
                        `qrPayload` TEXT NOT NULL,
                        `role` TEXT NOT NULL,
                        `createdByMemberId` INTEGER,
                        `singleUse` INTEGER NOT NULL,
                        `expiresAt` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `acceptedByName` TEXT,
                        `createdAt` INTEGER NOT NULL,
                        `resolvedAt` INTEGER
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_family_invitations_familyGroupId` ON `family_invitations` (`familyGroupId`)"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_family_invitations_code` ON `family_invitations` (`code`)"
                )

                // Delta sync cursors
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sync_cursors` (
                        `resourceName` TEXT NOT NULL PRIMARY KEY,
                        `cursorEpochMs` INTEGER NOT NULL,
                        `cursorToken` TEXT NOT NULL,
                        `lastSyncedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                // Registered sync devices
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `registered_devices` (
                        `deviceId` TEXT NOT NULL PRIMARY KEY,
                        `deviceName` TEXT NOT NULL,
                        `lastSyncAt` INTEGER NOT NULL,
                        `lastActiveAt` INTEGER NOT NULL,
                        `isRevoked` INTEGER NOT NULL,
                        `isCurrentDevice` INTEGER NOT NULL,
                        `revokedAt` INTEGER
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recurring_bills` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `titleBn` TEXT NOT NULL,
                        `amount` REAL NOT NULL,
                        `accountId` INTEGER NOT NULL,
                        `categoryId` INTEGER,
                        `frequency` TEXT NOT NULL,
                        `nextDueDateMillis` INTEGER NOT NULL,
                        `reminderDaysBefore` INTEGER NOT NULL,
                        `isActive` INTEGER NOT NULL,
                        `lastPaidAt` INTEGER,
                        `note` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_recurring_bills_nextDueDateMillis` ON `recurring_bills` (`nextDueDateMillis`)"
                )
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `invoices` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `invoiceNumber` TEXT NOT NULL,
                        `transactionId` INTEGER,
                        `userId` TEXT,
                        `type` TEXT NOT NULL,
                        `amountPoysha` INTEGER NOT NULL,
                        `date` INTEGER NOT NULL,
                        `categoryName` TEXT NOT NULL,
                        `accountName` TEXT NOT NULL,
                        `toAccountName` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        `pdfFilePath` TEXT,
                        `status` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_invoices_invoiceNumber` ON `invoices` (`invoiceNumber`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_invoices_transactionId` ON `invoices` (`transactionId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_invoices_date` ON `invoices` (`date`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `p2p_payment_requests` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `requestId` TEXT NOT NULL,
                        `requesterUserId` TEXT NOT NULL,
                        `requesterName` TEXT NOT NULL,
                        `payerUserId` TEXT NOT NULL,
                        `payerName` TEXT NOT NULL,
                        `amountPoysha` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `qrPayload` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `requesterAccountId` INTEGER,
                        `payerAccountId` INTEGER,
                        `settledTransactionId` INTEGER,
                        `invoiceNumber` TEXT,
                        `failureReason` TEXT,
                        `createdAt` INTEGER NOT NULL,
                        `resolvedAt` INTEGER
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_p2p_payment_requests_requestId` ON `p2p_payment_requests` (`requestId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_p2p_payment_requests_payerUserId` ON `p2p_payment_requests` (`payerUserId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_p2p_payment_requests_requesterUserId` ON `p2p_payment_requests` (`requesterUserId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_p2p_payment_requests_status` ON `p2p_payment_requests` (`status`)")
            }
        }

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "personal_finance_manager.db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8
                    )
                    .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
                    .addCallback(DatabaseCallback(scope))
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabaseCallback(
            private val scope: CoroutineScope
        ) : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    scope.launch(Dispatchers.IO) {
                        prepopulateDatabase(database.financeDao())
                    }
                }
            }
        }

        suspend fun prepopulateDatabase(dao: FinanceDao) {
            // Check if already populated
            if (dao.getAccountCount() == 0) {
                val defaultAccounts = listOf(
                    Account(
                        name = "Cash",
                        nameBn = "ক্যাশ (নগদ)",
                        type = AccountType.CASH,
                        initialBalance = 0.0,
                        colorHex = "#2E7D32",
                        iconName = "payments"
                    ),
                    Account(
                        name = "Bank",
                        nameBn = "ব্যাংক একাউন্ট",
                        type = AccountType.BANK,
                        initialBalance = 0.0,
                        colorHex = "#1565C0",
                        iconName = "account_balance",
                        senderKeywords = "DBBL,City Bank,BRAC,EBL,Islami Bank,UCB,MTB,SCB"
                    ),
                    Account(
                        name = "bKash",
                        nameBn = "বিকাশ",
                        type = AccountType.BKASH,
                        initialBalance = 0.0,
                        colorHex = "#D12053",
                        iconName = "phone_android",
                        senderKeywords = "bKash,বিকাশ"
                    ),
                    Account(
                        name = "Nagad",
                        nameBn = "নগদ ওয়ালেট",
                        type = AccountType.NAGAD,
                        initialBalance = 0.0,
                        colorHex = "#E65100",
                        iconName = "account_balance_wallet",
                        senderKeywords = "Nagad,নগদ"
                    )
                )
                dao.insertAccounts(defaultAccounts)
            }

            if (dao.getCategoryCount() == 0) {
                val defaultCategories = listOf(
                    // Income
                    Category(name = "Salary", nameBn = "বেতন", type = CategoryType.INCOME, iconName = "payments", colorHex = "#2E7D32", isDefault = true),
                    Category(name = "Business", nameBn = "ব্যবসা", type = CategoryType.INCOME, iconName = "storefront", colorHex = "#00838F", isDefault = true),
                    Category(name = "Freelancing", nameBn = "ফ্রিল্যান্সিং", type = CategoryType.INCOME, iconName = "laptop_mac", colorHex = "#4527A0", isDefault = true),
                    Category(name = "Investment", nameBn = "বিনিয়োগ", type = CategoryType.INCOME, iconName = "trending_up", colorHex = "#283593", isDefault = true),
                    Category(name = "Gift & Bonus", nameBn = "উপহার ও বোনাস", type = CategoryType.INCOME, iconName = "card_giftcard", colorHex = "#AD1457", isDefault = true),
                    Category(name = "Other Income", nameBn = "অন্যান্য আয়", type = CategoryType.INCOME, iconName = "attach_money", colorHex = "#37474F", isDefault = true),

                    // Expenses
                    Category(name = "Food & Dining", nameBn = "খাবার ও রেস্তোরাঁ", type = CategoryType.EXPENSE, iconName = "restaurant", colorHex = "#E65100", isDefault = true),
                    Category(name = "Groceries / Bazar", nameBn = "বাজার ও সদাই", type = CategoryType.EXPENSE, iconName = "shopping_cart", colorHex = "#F57F17", isDefault = true),
                    Category(name = "Housing & Rent", nameBn = "বাড়ি ভাড়া", type = CategoryType.EXPENSE, iconName = "home", colorHex = "#C2185B", isDefault = true),
                    Category(name = "Utilities & Bills", nameBn = "বিল ও বিদ্যুৎ", type = CategoryType.EXPENSE, iconName = "receipt_long", colorHex = "#00695C", isDefault = true),
                    Category(name = "Transport", nameBn = "যাতায়াত ও ভাড়া", type = CategoryType.EXPENSE, iconName = "directions_bus", colorHex = "#0277BD", isDefault = true),
                    Category(name = "Shopping", nameBn = "কেনাকাটা", type = CategoryType.EXPENSE, iconName = "local_mall", colorHex = "#8E24AA", isDefault = true),
                    Category(name = "Healthcare", nameBn = "চিকিৎসা ও ওষুধ", type = CategoryType.EXPENSE, iconName = "local_hospital", colorHex = "#C62828", isDefault = true),
                    Category(name = "Education", nameBn = "শিক্ষা ও পড়াশোনা", type = CategoryType.EXPENSE, iconName = "school", colorHex = "#1565C0", isDefault = true),
                    Category(name = "Entertainment", nameBn = "বিনোদন", type = CategoryType.EXPENSE, iconName = "movie", colorHex = "#6A1B9A", isDefault = true),
                    Category(name = "Family & Personal", nameBn = "পরিবার ও সাহায্য", type = CategoryType.EXPENSE, iconName = "group", colorHex = "#00897B", isDefault = true),
                    Category(name = "Other Expense", nameBn = "অন্যান্য খরচ", type = CategoryType.EXPENSE, iconName = "more_horiz", colorHex = "#4E342E", isDefault = true)
                )
                dao.insertCategories(defaultCategories)
            }
        }
    }
}
