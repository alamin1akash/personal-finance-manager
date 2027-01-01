package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.data.model.Transaction
import com.example.data.model.TransactionType
import com.example.ui.components.WalletCategory
import com.example.ui.components.WalletHierarchyHelper
import com.example.util.AppThemeMode
import com.example.util.ThemePreferenceManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Phase 3 UI/UX logic regression tests:
 * Verifies hierarchical wallet classification, provider subtotals, account masking,
 * honest crypto last-updated timestamps, and persistent Light/Dark/System theme preferences.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase3DesignLogicTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("finance_manager_ui_prefs", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Test
    fun walletHierarchy_classifiesCashBanksMfsAndCrypto() {
        val cash = Account(id = 1, name = "Cash Wallet", type = AccountType.CASH)
        val ebl = Account(id = 2, name = "Eastern Bank", type = AccountType.BANK)
        val pubali = Account(id = 3, name = "Pubali Bank", type = AccountType.BANK)
        val nrbc = Account(id = 4, name = "NRBC Bank", type = AccountType.BANK)
        val city = Account(id = 5, name = "City Bank", type = AccountType.BANK)
        val bkash = Account(id = 6, name = "bKash Personal", type = AccountType.BKASH)
        val nagad = Account(id = 7, name = "Nagad Main", type = AccountType.NAGAD)
        val rocket = Account(id = 8, name = "Rocket Wallet", type = AccountType.OTHER)
        val binance = Account(id = 9, name = "Binance Spot", type = AccountType.OTHER)
        val bybit = Account(id = 10, name = "Bybit Funding", type = AccountType.OTHER)

        assertEquals(WalletCategory.CASH, WalletHierarchyHelper.classifyCategory(cash))
        assertEquals(WalletCategory.BANK, WalletHierarchyHelper.classifyCategory(ebl))
        assertEquals(WalletCategory.BANK, WalletHierarchyHelper.classifyCategory(pubali))
        assertEquals(WalletCategory.BANK, WalletHierarchyHelper.classifyCategory(nrbc))
        assertEquals(WalletCategory.BANK, WalletHierarchyHelper.classifyCategory(city))
        assertEquals(WalletCategory.MFS, WalletHierarchyHelper.classifyCategory(bkash))
        assertEquals(WalletCategory.MFS, WalletHierarchyHelper.classifyCategory(nagad))
        assertEquals(WalletCategory.CRYPTO, WalletHierarchyHelper.classifyCategory(rocket))
        assertEquals(WalletCategory.CRYPTO, WalletHierarchyHelper.classifyCategory(binance))
        assertEquals(WalletCategory.CRYPTO, WalletHierarchyHelper.classifyCategory(bybit))
    }

    @Test
    fun walletHierarchy_groupsMultipleAccountsPerProviderAndTotalsExactPoysha() {
        val accounts = listOf(
            Account(id = 1, name = "Cash", type = AccountType.CASH, createdAt = 1_000L),
            Account(id = 2, name = "City Bank Salary", type = AccountType.BANK, last4Digits = "1234", createdAt = 2_000L),
            Account(id = 3, name = "City Bank Savings", type = AccountType.BANK, last4Digits = "5678", createdAt = 2_500L),
            Account(id = 4, name = "bKash Main", type = AccountType.BKASH, last4Digits = "9012", createdAt = 3_000L),
            Account(id = 5, name = "bKash Business", type = AccountType.BKASH, last4Digits = "3456", createdAt = 3_500L),
            Account(id = 6, name = "Binance USDT", type = AccountType.OTHER, createdAt = 4_000L)
        )
        val balances = mapOf(
            1L to 1000.25,
            2L to 20000.10,
            3L to 5000.40,
            4L to 1500.00,
            5L to 500.50,
            6L to 12000.75
        )
        val cryptoTxTime = 9_999_000L
        val transactions = listOf(
            Transaction(
                id = 101,
                type = TransactionType.INCOME,
                amount = 500.0,
                accountId = 6,
                categoryId = null,
                date = cryptoTxTime,
                note = "Spot credit"
            )
        )

        val overview = WalletHierarchyHelper.buildOverview(accounts, balances, transactions)

        assertEquals(1000_25L, overview.cashPoysha)
        assertEquals(25000_50L, overview.bankPoysha)
        assertEquals(2000_50L, overview.mfsPoysha)
        assertEquals(12000_75L, overview.cryptoPoysha)
        assertEquals(40002_00L, overview.totalPoysha)
        assertEquals(cryptoTxTime, overview.cryptoLastUpdatedAt)

        val bankSection = overview.categories.first { it.category == WalletCategory.BANK }
        assertEquals(1, bankSection.providers.size)
        assertEquals("City Bank", bankSection.providers.first().displayName)
        assertEquals(2, bankSection.providers.first().accounts.size)
        assertEquals(25000_50L, bankSection.providers.first().totalPoysha)

        val mfsSection = overview.categories.first { it.category == WalletCategory.MFS }
        assertEquals(1, mfsSection.providers.size)
        assertEquals("bKash", mfsSection.providers.first().displayName)
        assertEquals(2000_50L, mfsSection.providers.first().totalPoysha)
    }

    @Test
    fun maskAccountNumber_masksDigitsSafely() {
        assertEquals("**** 1234", WalletHierarchyHelper.maskAccountNumber("1234"))
        assertEquals("**** 5678", WalletHierarchyHelper.maskAccountNumber("01711-005678"))
        assertEquals("", WalletHierarchyHelper.maskAccountNumber(""))
        assertEquals("", WalletHierarchyHelper.maskAccountNumber("ABCD"))
    }

    @Test
    fun genericBankWallet_doesNotAutoLabelAsEasternBankFromKeywords() {
        val genericBank = Account(
            id = 99,
            name = "Bank",
            nameBn = "ব্যাংক একাউন্ট",
            type = AccountType.BANK,
            senderKeywords = "DBBL,City Bank,BRAC,EBL,Islami Bank,UCB,MTB,SCB",
            last4Digits = "4321"
        )
        val provider = WalletHierarchyHelper.resolveProvider(genericBank, WalletCategory.BANK)
        assertEquals("Bank", provider.second)
        assertEquals("**** 4321", WalletHierarchyHelper.maskAccountNumber(genericBank.last4Digits))
    }

    @Test
    fun themePreferenceManager_persistsThemeModeAndBalanceVisibility() {
        assertEquals(AppThemeMode.SYSTEM, ThemePreferenceManager.getThemeMode(context))
        assertFalse(ThemePreferenceManager.isBalanceHidden(context))

        ThemePreferenceManager.setThemeMode(context, AppThemeMode.DARK)
        ThemePreferenceManager.setBalanceHidden(context, true)

        assertEquals(AppThemeMode.DARK, ThemePreferenceManager.getThemeMode(context))
        assertTrue(ThemePreferenceManager.isBalanceHidden(context))

        ThemePreferenceManager.setThemeMode(context, AppThemeMode.LIGHT)
        assertEquals(AppThemeMode.LIGHT, ThemePreferenceManager.getThemeMode(context))
    }
}
