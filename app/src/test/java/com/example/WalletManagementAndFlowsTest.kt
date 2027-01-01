package com.example

import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.data.model.WalletOwnershipMode
import com.example.ui.components.WalletCategory
import com.example.ui.components.WalletHierarchyHelper
import com.example.ui.dialogs.WalletFlowDirection
import com.example.ui.dialogs.WalletTransferHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for Wallet Management, Other -> Crypto reclassification,
 * and Send/Receive flow helper logic (Own Account, Others UID, Family).
 */
class WalletManagementAndFlowsTest {

    @Test
    fun otherAccountType_alwaysClassifiesAsCrypto() {
        val genericOther = Account(id = 1, name = "Custom Reserve", nameBn = "অন্যান্য", type = AccountType.OTHER)
        val rocketOther = Account(id = 2, name = "Rocket Personal", nameBn = "রকেট", type = AccountType.OTHER)
        val upayOther = Account(id = 3, name = "Upay", nameBn = "উপায়", type = AccountType.OTHER)
        val binance = Account(id = 4, name = "Binance", nameBn = "বাইনান্স", type = AccountType.OTHER)

        assertEquals(WalletCategory.CRYPTO, WalletHierarchyHelper.classifyCategory(genericOther))
        assertEquals(WalletCategory.CRYPTO, WalletHierarchyHelper.classifyCategory(rocketOther))
        assertEquals(WalletCategory.CRYPTO, WalletHierarchyHelper.classifyCategory(upayOther))
        assertEquals(WalletCategory.CRYPTO, WalletHierarchyHelper.classifyCategory(binance))

        assertEquals("Crypto Wallets", WalletHierarchyHelper.categoryLabel(WalletCategory.CRYPTO, isBn = false))
        assertEquals("ক্রিপ্টো ওয়ালেট", WalletHierarchyHelper.categoryLabel(WalletCategory.CRYPTO, isBn = true))
    }

    @Test
    fun remainingWalletsFor_excludesSelectedAndArchivedWallets() {
        val accounts = listOf(
            Account(id = 1, name = "Cash", type = AccountType.CASH),
            Account(id = 2, name = "bKash", type = AccountType.BKASH),
            Account(id = 3, name = "EBL", type = AccountType.BANK),
            Account(id = 4, name = "Old Card", type = AccountType.BANK, isArchived = true)
        )

        val remaining = WalletTransferHelper.remainingWalletsFor(accounts, selectedWalletId = 2L)

        assertEquals(listOf(1L, 3L), remaining.map { it.id })
        assertFalse(remaining.any { it.id == 2L })
        assertFalse(remaining.any { it.isArchived })
    }

    @Test
    fun familyWalletsFor_returnsOnlyActiveNonPrivateExcludingSelected() {
        val accounts = listOf(
            Account(id = 1, name = "My Cash", type = AccountType.CASH, ownershipMode = WalletOwnershipMode.PRIVATE),
            Account(id = 2, name = "Family Joint", type = AccountType.BANK, ownershipMode = WalletOwnershipMode.SHARED),
            Account(id = 3, name = "Home Expense", type = AccountType.BKASH, ownershipMode = WalletOwnershipMode.FAMILY),
            Account(id = 4, name = "Old Family", type = AccountType.BANK, ownershipMode = WalletOwnershipMode.SHARED, isArchived = true)
        )

        val availableFromPrivate = WalletTransferHelper.familyWalletsFor(accounts, excludedWalletId = 1L)
        assertEquals(listOf(2L, 3L), availableFromPrivate.map { it.id })

        val availableFromFamily = WalletTransferHelper.familyWalletsFor(accounts, excludedWalletId = 2L)
        assertEquals(listOf(3L), availableFromFamily.map { it.id })
    }

    @Test
    fun formatUidReferenceNote_formatsDirectionsAndTrimsInput() {
        assertEquals(
            "[To UID: USR-847291]",
            WalletTransferHelper.formatUidReferenceNote(WalletFlowDirection.SEND, "  USR-847291  ", "")
        )
        assertEquals(
            "[To UID: USR-847291] • Rent split",
            WalletTransferHelper.formatUidReferenceNote(WalletFlowDirection.SEND, "USR-847291", "  Rent split  ")
        )
        assertEquals(
            "[From UID: USR-100200]",
            WalletTransferHelper.formatUidReferenceNote(WalletFlowDirection.RECEIVE, "USR-100200", "   ")
        )
        assertEquals(
            "[From UID: USR-100200] • Freelance payment",
            WalletTransferHelper.formatUidReferenceNote(WalletFlowDirection.RECEIVE, "USR-100200", "Freelance payment")
        )
    }

    @Test
    fun formatFamilyReferenceNote_formatsDirectionsAndTrimsInput() {
        assertEquals(
            "[Family To: Mom]",
            WalletTransferHelper.formatFamilyReferenceNote(WalletFlowDirection.SEND, "  Mom  ", "")
        )
        assertEquals(
            "[Family To: Household] • Grocery",
            WalletTransferHelper.formatFamilyReferenceNote(WalletFlowDirection.SEND, "Household", "  Grocery ")
        )
        assertEquals(
            "[Family From: Brother]",
            WalletTransferHelper.formatFamilyReferenceNote(WalletFlowDirection.RECEIVE, "Brother", "")
        )
        val note = WalletTransferHelper.formatFamilyReferenceNote(WalletFlowDirection.RECEIVE, "Sister", "Gift")
        assertTrue(note.startsWith("[Family From: Sister]"))
        assertEquals("[Family From: Sister] • Gift", note)
    }
}
