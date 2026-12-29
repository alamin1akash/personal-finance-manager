package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.dao.FinanceDao
import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.data.model.Budget
import com.example.data.model.Category
import com.example.data.model.CategoryType
import com.example.data.model.Loan
import com.example.data.model.LoanPayment
import com.example.data.model.PendingTransaction
import com.example.data.model.SavingsGoal
import com.example.data.model.Transaction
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
        PendingTransaction::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun financeDao(): FinanceDao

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

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "personal_finance_manager.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .fallbackToDestructiveMigrationOnDowngrade()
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
