package com.example

import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.data.model.Category
import com.example.data.model.CategoryType
import com.example.data.model.PendingTransaction
import com.example.data.model.PendingTxStatus
import com.example.data.model.TransactionType
import com.example.util.BankMessageParser
import com.example.util.CustomSenderRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BankMessageParserTest {

    @Test
    fun parse_bkashReceived_extractsAmountFeeBalanceTrxIdAndRedactsPhone() {
        val sms = "You have received Tk 2,500.00 from 01712345678. Fee Tk 0.00. Balance Tk 14,500.00. TrxID 9AB12CD34E at 29/12/2026."
        val parsed = BankMessageParser.parse(senderTitle = "bKash", bodyText = sms)

        assertNotNull(parsed)
        parsed!!
        assertEquals("bKash", parsed.sourceApp)
        assertEquals(TransactionType.INCOME, parsed.type)
        assertEquals(2500.0, parsed.amount, 0.001)
        assertEquals(0.0, parsed.fee, 0.001)
        assertEquals(14500.0, parsed.reportedBalance!!, 0.001)
        assertEquals("9AB12CD34E", parsed.trxId)
        assertTrue(parsed.confidence >= 80)
        assertTrue(!parsed.snippet.contains("01712345678"))
        assertTrue(parsed.snippet.contains("****"))
    }

    @Test
    fun parse_nagadCashOut_extractsFeeAndType() {
        val sms = "Cash Out Tk 1,000.00 successful. Fee Tk 11.49. Balance Tk 3,200.00. TrxID NG776655."
        val parsed = BankMessageParser.parse(senderTitle = "Nagad", bodyText = sms)

        assertNotNull(parsed)
        parsed!!
        assertEquals("Nagad", parsed.sourceApp)
        assertEquals(TransactionType.EXPENSE, parsed.type)
        assertEquals(1000.0, parsed.amount, 0.001)
        assertEquals(11.49, parsed.fee, 0.001)
        assertEquals(3200.0, parsed.reportedBalance!!, 0.001)
        assertEquals("NG776655", parsed.trxId)
    }

    @Test
    fun parse_dbblDebit_extractsLast4AndBalance() {
        val sms = "DBBL: Your A/C ****1234 debited by BDT 1,250.00 at Shwapno on 29-12-26. Avl Bal BDT 35,400.50. TxnID DB998877."
        val parsed = BankMessageParser.parse(senderTitle = "DBBL", bodyText = sms)

        assertNotNull(parsed)
        parsed!!
        assertEquals("DBBL", parsed.sourceApp)
        assertEquals(TransactionType.EXPENSE, parsed.type)
        assertEquals(1250.0, parsed.amount, 0.001)
        assertEquals("1234", parsed.accountLast4)
        assertEquals(35400.50, parsed.reportedBalance!!, 0.001)
        assertEquals("grocer", parsed.suggestedCategoryKeyword)
    }

    @Test
    fun parse_cityBankPos_extractsCardLast4AndFoodCategory() {
        val sms = "City Bank: Card ending 4321 spent Tk 850.00 at Foodpanda. Avl Bal Tk 22,100.00."
        val parsed = BankMessageParser.parse(senderTitle = "City Bank", bodyText = sms)

        assertNotNull(parsed)
        parsed!!
        assertEquals("City Bank", parsed.sourceApp)
        assertEquals(TransactionType.EXPENSE, parsed.type)
        assertEquals(850.0, parsed.amount, 0.001)
        assertEquals("4321", parsed.accountLast4)
        assertEquals("food", parsed.suggestedCategoryKeyword)
    }

    @Test
    fun parse_bengaliDigits_normalizedProperly() {
        val sms = "আপনি বিকাশ-এ ৳১,৫০০.০০ পেয়েছেন। ব্যালেন্স ৳৫,২০০.০০। TrxID BN123456"
        val parsed = BankMessageParser.parse(senderTitle = "বিকাশ", bodyText = sms)

        assertNotNull(parsed)
        parsed!!
        assertEquals("bKash", parsed.sourceApp)
        assertEquals(TransactionType.INCOME, parsed.type)
        assertEquals(1500.0, parsed.amount, 0.001)
        assertEquals(5200.0, parsed.reportedBalance!!, 0.001)
    }

    @Test
    fun parse_otpAndPromoMessages_areStrictlyBlocked() {
        val otp = "Your bKash verification code is 123456. Do not share this OTP with anyone."
        val bnOtp = "আপনার ওটিপি কোড ৪৫৬৭৮৯। কাউকে বলবেন না।"
        val promo = "Get up to 20% cashback offer on Tk 500 recharge this weekend!"

        assertNull(BankMessageParser.parse("bKash", otp))
        assertNull(BankMessageParser.parse("Nagad", bnOtp))
        assertNull(BankMessageParser.parse("bKash", promo))
    }

    @Test
    fun dedupKey_sameTrxIdMatches_differentTrxIdDiffers() {
        val m1 = BankMessageParser.parse("bKash", "Received Tk 500.00 TrxID AB12CD34 Balance Tk 1000.00", timestamp = 1_000_000L)!!
        val m2 = BankMessageParser.parse("bKash", "Received Tk 500.00 TrxID AB12CD34 Balance Tk 1000.00", timestamp = 9_000_000L)!!
        val m3 = BankMessageParser.parse("bKash", "Received Tk 500.00 TrxID XY99ZW88 Balance Tk 1500.00", timestamp = 1_000_000L)!!

        assertEquals(m1.dedupKey, m2.dedupKey)
        assertNotEquals(m1.dedupKey, m3.dedupKey)
    }

    @Test
    fun matchWallet_prioritizesLast4ThenKeywordsThenBrand() {
        val dbbl1 = Account(id = 1, name = "DBBL Salary", nameBn = "ডিবিবিএল বেতন", type = AccountType.BANK, last4Digits = "1234", senderKeywords = "DBBL")
        val dbbl2 = Account(id = 2, name = "DBBL Savings", nameBn = "ডিবিবিএল সঞ্চয়", type = AccountType.BANK, last4Digits = "5678", senderKeywords = "DBBL")
        val city = Account(id = 3, name = "City Bank", nameBn = "সিটি ব্যাংক", type = AccountType.BANK, last4Digits = "4321", senderKeywords = "Citytouch")
        val bkash = Account(id = 4, name = "bKash", nameBn = "বিকাশ", type = AccountType.BKASH, senderKeywords = "bKash")
        val accounts = listOf(dbbl1, dbbl2, city, bkash)

        val parsedSavings = BankMessageParser.parse("DBBL", "A/C ****5678 debited Tk 400.00. Avl Bal Tk 9000.00.")!!
        assertEquals(2L, BankMessageParser.matchWallet(parsedSavings, accounts)?.id)

        val parsedCitytouch = BankMessageParser.parse("Citytouch", "Payment Tk 600.00 successful at Daraz.")!!
        assertEquals(3L, BankMessageParser.matchWallet(parsedCitytouch, accounts)?.id)

        val parsedBkash = BankMessageParser.parse("bKash", "Cash In Tk 1000.00 successful. TrxID BK112233.")!!
        assertEquals(4L, BankMessageParser.matchWallet(parsedBkash, accounts)?.id)
    }

    @Test
    fun suggestCategory_mapsKeywordsToMatchingCategoryType() {
        val categories = listOf(
            Category(id = 1, name = "Food & Dining", nameBn = "খাবার", type = CategoryType.EXPENSE, iconName = "restaurant", colorHex = "#E65100"),
            Category(id = 2, name = "Groceries", nameBn = "বাজার", type = CategoryType.EXPENSE, iconName = "shopping_cart", colorHex = "#2E7D32"),
            Category(id = 3, name = "Salary", nameBn = "বেতন", type = CategoryType.INCOME, iconName = "payments", colorHex = "#0F5132"),
            Category(id = 4, name = "Other Expense", nameBn = "অন্যান্য ব্যয়", type = CategoryType.EXPENSE, iconName = "category", colorHex = "#607D8B")
        )
        val food = BankMessageParser.parse("City Bank", "Card ending 1111 spent Tk 500 at KFC.")!!
        val salary = BankMessageParser.parse("DBBL", "Salary credited Tk 50,000.00 to A/C *1234.")!!

        assertEquals(1L, BankMessageParser.suggestCategory(food, categories)?.id)
        assertEquals(3L, BankMessageParser.suggestCategory(salary, categories)?.id)
    }

    @Test
    fun customSenderRule_matchesUnlistedBankAndWallet() {
        val rules = listOf(CustomSenderRule(keyword = "Midland", label = "Midland Bank", walletId = 7L))
        val accounts = listOf(
            Account(id = 7, name = "Midland Salary", nameBn = "মিডল্যান্ড", type = AccountType.BANK)
        )
        assertTrue(BankMessageParser.isSupportedSource("com.android.mms", "Midland", "Debited Tk 500", rules))
        val parsed = BankMessageParser.parse("Midland", "Your account debited Tk 500.00 today.", customRules = rules)
        assertNotNull(parsed)
        assertEquals("Midland Bank", parsed!!.sourceApp)
        assertEquals(7L, BankMessageParser.matchWallet(parsed, accounts, rules)?.id)
    }

    @Test
    fun normalizeMerchantKey_cleansAndIgnoresDigitsOnly() {
        assertEquals("foodpanda bd", BankMessageParser.normalizeMerchantKey("Foodpanda.BD!"))
        assertEquals("", BankMessageParser.normalizeMerchantKey("01712345678"))
        assertEquals("", BankMessageParser.normalizeMerchantKey(" "))
    }

    @Test
    fun findTransferPairCandidate_pairsOppositeDirectionSameAmountWithinWindow() {
        val now = 1_000_000L
        val dbblOut = PendingTransaction(
            id = 1, sourceApp = "DBBL", senderTitle = "DBBL", type = TransactionType.EXPENSE,
            amount = 5000.0, matchedAccountId = 1L, dedupKey = "k1", detectedAt = now
        )
        val bkashIn = PendingTransaction(
            id = 2, sourceApp = "bKash", senderTitle = "bKash", type = TransactionType.INCOME,
            amount = 5000.0, matchedAccountId = 2L, dedupKey = "k2", detectedAt = now + 90_000L
        )
        val unrelated = PendingTransaction(
            id = 3, sourceApp = "Nagad", senderTitle = "Nagad", type = TransactionType.INCOME,
            amount = 2000.0, matchedAccountId = 3L, dedupKey = "k3", detectedAt = now + 10_000L
        )
        val pair = BankMessageParser.findTransferPairCandidate(bkashIn, listOf(dbblOut, unrelated))
        assertNotNull(pair)
        assertEquals(1L, pair!!.id)

        // Too far apart (>10 min) should NOT pair
        val tooLate = bkashIn.copy(detectedAt = now + 900_000L)
        assertNull(BankMessageParser.findTransferPairCandidate(tooLate, listOf(dbblOut)))
    }
}
