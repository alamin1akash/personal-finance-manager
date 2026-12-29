package com.example.util

import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.data.model.Category
import com.example.data.model.CategoryType
import com.example.data.model.PendingTransaction
import com.example.data.model.TransactionType
import java.security.MessageDigest
import java.util.Locale
import kotlin.math.abs

data class ParsedBankMessage(
    val sourceApp: String,
    val senderTitle: String,
    val type: TransactionType,
    val amount: Double,
    val fee: Double = 0.0,
    val accountLast4: String = "",
    val trxId: String = "",
    val reportedBalance: Double? = null,
    val merchantOrParty: String = "",
    val suggestedCategoryKeyword: String = "",
    val snippet: String = "",
    val confidence: Int = 80,
    val dedupKey: String
)

/**
 * 100% offline, on-device parser for Bangladeshi bank & MFS (bKash, Nagad, Rocket, Upay,
 * DBBL, City Bank, BRAC Bank, EBL, Islami Bank, SCB, UCB, MTB, Prime, etc.) notifications and SMS.
 * Strictly ignores OTP, PIN, verification, and promotional messages.
 */
object BankMessageParser {

    // Messaging app packages whose notifications may contain bank SMS
    val SMS_APP_PACKAGES = setOf(
        "com.google.android.apps.messaging",
        "com.samsung.android.messaging",
        "com.android.mms",
        "com.textra",
        "com.android.messaging",
        "com.xiaomi.midrop",
        "com.oppo.mms",
        "com.vivo.mms",
        "com.oneplus.mms",
        "com.huawei.message"
    )

    // Known Bangladesh MFS & Banking app packages -> display name
    val KNOWN_BANK_PACKAGES = mapOf(
        "com.bKash.customerapp" to "bKash",
        "com.konasl.nagad" to "Nagad",
        "com.dbbl.mbs.apps.main" to "Rocket",
        "com.dbbl.nexus.pay" to "DBBL NexusPay",
        "com.upay.customer" to "Upay",
        "com.thecitybank.citytouch" to "City Bank",
        "com.bracbank.astha" to "BRAC Bank",
        "com.ebl.skybanking" to "EBL",
        "com.ibbl.cellfin" to "Islami Bank",
        "com.sc.mobilebanking.bd" to "Standard Chartered",
        "com.ucb.unet" to "UCB",
        "com.mtb.mtbsmartbanking" to "MTB",
        "com.primebank.myprime" to "Prime Bank",
        "com.bankasia.smart" to "Bank Asia",
        "com.easternbank.ebl" to "EBL"
    )

    // Strict OTP / security / promo rejection keywords
    private val OTP_KEYWORDS = listOf(
        "otp", "one time password", "one-time password", "verification code",
        "verify your", "security code", "login code", "do not share",
        "never share", "pin is", "your pin", "reset pin", "auth code",
        "2fa", "cvv", "ওটিপি", "ভেরিফিকেশন কোড", "পিন নম্বর", "কাউকে বলবেন না", "শেয়ার করবেন না"
    )

    private val PROMO_KEYWORDS = listOf(
        "cashback offer", "get up to", "discount up to", "win ", "bonus offer",
        "limited time offer", "apply now", "loan offer", "pre-approved",
        "enjoy ", "flat ", "% off", "% discount", "voucher", "promo code",
        "অফার", "ডিসকাউন্ট", "ক্যাশব্যাক অফার", "জিতে নিন", "বোনাস অফার"
    )

    private val INCOME_KEYWORDS = listOf(
        "received", "credited", "deposited", "cash in", "refund", "reversal",
        "salary", "bonus received", "inward", "money added", "add money successful",
        "পেয়েছেন", "জমা হয়েছে", "ক্যাশ ইন", "প্রাপ্ত", "বেতন", "রিফান্ড"
    )

    private val EXPENSE_KEYWORDS = listOf(
        "debited", "withdrawn", "cash out", "send money", "sent ", "payment",
        "paid", "purchase", "spent", "charged", "deducted", "bill pay",
        "mobile recharge", "recharged", "pos", "e-comm", "atm", "withdraw",
        "কেটে নেওয়া", "খরচ", "ক্যাশ আউট", "সেন্ড মানি", "পেমেন্ট", "রিচার্জ", "উত্তোলন"
    )

    private val TRANSFER_KEYWORDS = listOf(
        "add money from", "transferred from", "fund transfer to",
        "bank to bkash", "bkash to bank", "nagad to bank", "bank to nagad",
        "card to bkash", "npsb", "beftn", "rtgs", "own account", "self transfer",
        "অ্যাড মানি", "ট্রান্সফার সম্পন্ন"
    )

    private val SENDER_BRAND_MAP = listOf(
        "bkash" to "bKash",
        "বিকাশ" to "bKash",
        "nagad" to "Nagad",
        "নগদ" to "Nagad",
        "rocket" to "Rocket",
        "রকেট" to "Rocket",
        "upay" to "Upay",
        "উপায়" to "Upay",
        "dbbl" to "DBBL",
        "nexuspay" to "DBBL",
        "dutch-bangla" to "DBBL",
        "dutch bangla" to "DBBL",
        "citybank" to "City Bank",
        "city bank" to "City Bank",
        "citytouch" to "City Bank",
        "bracbank" to "BRAC Bank",
        "brac bank" to "BRAC Bank",
        "astha" to "BRAC Bank",
        "ebl" to "EBL",
        "eastern bank" to "EBL",
        "skybanking" to "EBL",
        "ibbl" to "Islami Bank",
        "islami bank" to "Islami Bank",
        "cellfin" to "Islami Bank",
        "scb" to "Standard Chartered",
        "standard chartered" to "Standard Chartered",
        "ucb" to "UCB",
        "mtb" to "MTB",
        "mutual trust" to "MTB",
        "prime bank" to "Prime Bank",
        "primebank" to "Prime Bank",
        "bank asia" to "Bank Asia",
        "sonali" to "Sonali Bank",
        "pubali" to "Pubali Bank",
        "nrbc" to "NRBC Bank",
        "nrb commercial" to "NRBC Bank",
        "nrb bank" to "NRBC Bank",
        "ab bank" to "AB Bank",
        "dhaka bank" to "Dhaka Bank",
        "southeast" to "Southeast Bank",
        "one bank" to "One Bank"
    )

    private val AMOUNT_REGEXES = listOf(
        Regex("""(?:bdt|tk\.?|taka|৳)\s*([\d,]+(?:\.\d{1,2})?)""", RegexOption.IGNORE_CASE),
        Regex("""([\d,]+(?:\.\d{1,2})?)\s*(?:bdt|tk\.?|taka|৳)""", RegexOption.IGNORE_CASE),
        Regex("""(?:amount|amt|debited\s+by|credited\s+by|paid|spent|received|sent)\s*(?:of|:)?\s*(?:bdt|tk\.?|taka|৳)?\s*([\d,]+(?:\.\d{1,2})?)""", RegexOption.IGNORE_CASE)
    )

    private val FEE_REGEX = Regex(
        """(?:fee|charge|vat|commission)\s*(?:is|:|of)?\s*(?:bdt|tk\.?|taka|৳)?\s*([\d,]+(?:\.\d{1,2})?)""",
        RegexOption.IGNORE_CASE
    )

    private val BALANCE_REGEX = Regex(
        """(?:avl\.?\s*bal(?:ance)?|available\s+balance|curr(?:ent)?\.?\s*bal(?:ance)?|new\s+balance|bal(?:ance)?|ব্যালেন্স)\s*(?:is|:|of|-)?\s*(?:bdt|tk\.?|taka|৳)?\s*([\d,]+(?:\.\d{1,2})?)""",
        RegexOption.IGNORE_CASE
    )

    private val TRX_ID_REGEX = Regex(
        """(?:trx\s*id|txn\s*id|txnid|trxid|trans(?:action)?\s*id|ref(?:erence)?\s*(?:no|id)?)\s*(?:is|:|#)?\s*([A-Za-z0-9]{6,20})""",
        RegexOption.IGNORE_CASE
    )

    private val ACCOUNT_LAST4_REGEXES = listOf(
        Regex("""(?:a/c|ac|acct|account|card)\s*(?:no\.?|number|ending|ends|with)?\s*[:#]?\s*[xX*\u2022\-]*(\d{3,4})\b""", RegexOption.IGNORE_CASE),
        Regex("""(?:[*xX\u2022]{2,})(\d{4})\b"""),
        Regex("""ending\s+(?:in|with)?\s*(\d{4})\b""", RegexOption.IGNORE_CASE)
    )

    private val PARTY_REGEXES = listOf(
        Regex("""(?:at|to|from)\s+([A-Za-z0-9][A-Za-z0-9\s.&'\-]{1,28}?)(?=\s+(?:on|at|trx|txn|ref|fee|bal|avl|dated|via|for|using|\d{2}[-/])|[.,;\n]|$)""", RegexOption.IGNORE_CASE)
    )

    fun isSupportedSource(
        packageName: String,
        senderTitle: String,
        bodyText: String,
        customRules: List<CustomSenderRule> = emptyList()
    ): Boolean {
        if (packageName in KNOWN_BANK_PACKAGES) return true
        val combined = "$senderTitle $bodyText".lowercase(Locale.US)
        if (customRules.any { rule -> combined.contains(rule.keyword.lowercase(Locale.US)) }) {
            return true
        }
        if (packageName in SMS_APP_PACKAGES) {
            return SENDER_BRAND_MAP.any { (key, _) -> combined.contains(key) }
        }
        // Fallback: if another banking/notification app matches a known brand keyword
        return SENDER_BRAND_MAP.any { (key, _) -> senderTitle.lowercase(Locale.US).contains(key) }
    }

    fun parse(
        senderTitle: String,
        bodyText: String,
        packageName: String = "",
        timestamp: Long = System.currentTimeMillis(),
        customRules: List<CustomSenderRule> = emptyList()
    ): ParsedBankMessage? {
        val rawCombined = "$senderTitle\n$bodyText".trim()
        if (rawCombined.length < 8) return null

        val normalizedText = CurrencyFormatter.toEnglishDigits(bodyText)
        val normalizedTitle = CurrencyFormatter.toEnglishDigits(senderTitle)
        val lowerCombined = "$normalizedTitle $normalizedText".lowercase(Locale.US)

        // 1. Strict OTP / PIN / Promo spam guard — NEVER store or parse these
        if (OTP_KEYWORDS.any { lowerCombined.contains(it) }) return null
        if (PROMO_KEYWORDS.any { lowerCombined.contains(it) } &&
            !lowerCombined.contains("trxid") &&
            !lowerCombined.contains("txnid") &&
            !lowerCombined.contains("avl bal") &&
            !lowerCombined.contains("balance tk")
        ) {
            return null
        }

        // 2. Detect source brand (custom rule -> known app -> BD brand map)
        val matchedCustomRule = customRules.firstOrNull { rule ->
            lowerCombined.contains(rule.keyword.lowercase(Locale.US))
        }
        val detectedBrand = detectSourceBrand(packageName, normalizedTitle, normalizedText)
        val sourceApp = if (detectedBrand == "Bank/SMS" && matchedCustomRule != null) {
            matchedCustomRule.label
        } else detectedBrand

        // 3. Detect transaction type (Transfer vs Income vs Expense)
        val type = detectTransactionType(lowerCombined, sourceApp) ?: return null

        // 4. Extract balance & fee first so we can exclude them from amount candidates
        val reportedBalance = extractFirstAmount(BALANCE_REGEX, normalizedText)
        val fee = extractFirstAmount(FEE_REGEX, normalizedText) ?: 0.0

        // 5. Extract primary transaction amount
        val amount = extractTransactionAmount(normalizedText) ?: return null
        if (amount <= 0.0) return null

        // 6. Extract account last 4 digits, TrxID, merchant/party
        val last4 = extractLast4(normalizedText)
        val trxId = TRX_ID_REGEX.find(normalizedText)?.groupValues?.getOrNull(1)?.uppercase(Locale.US).orEmpty()
        val party = extractMerchantOrParty(normalizedText)

        // 7. Compute confidence score
        var confidence = 55
        if (sourceApp != "Bank/SMS") confidence += 15
        if (trxId.isNotBlank()) confidence += 15
        if (last4.isNotBlank()) confidence += 10
        if (reportedBalance != null) confidence += 5
        confidence = confidence.coerceIn(0, 100)

        // 8. Build safe redacted snippet (mask phone numbers/account numbers)
        val snippet = redactSensitiveNumbers(bodyText.replace("\n", " ").trim()).take(140)

        // 9. Build deterministic deduplication key
        val dedupKey = buildDedupKey(
            sourceApp = sourceApp,
            type = type,
            amount = amount,
            last4 = last4,
            trxId = trxId,
            timestamp = timestamp
        )

        val categoryKeyword = detectCategoryKeyword(lowerCombined, type)

        return ParsedBankMessage(
            sourceApp = sourceApp,
            senderTitle = senderTitle.ifBlank { sourceApp },
            type = type,
            amount = amount,
            fee = fee,
            accountLast4 = last4,
            trxId = trxId,
            reportedBalance = reportedBalance,
            merchantOrParty = party,
            suggestedCategoryKeyword = categoryKeyword,
            snippet = snippet,
            confidence = confidence,
            dedupKey = dedupKey
        )
    }

    /**
     * Automatically matches the parsed message to the best-fitting user Account/Wallet.
     * Priority:
     * 1. Exact last 4 digits match (e.g. A/C *1234 -> Account.last4Digits == "1234")
     * 2. Custom sender keyword match (e.g. Account.senderKeywords contains "DBBL" or "bKash")
     * 3. Account name match against source brand
     * 4. AccountType match (only if unambiguous or single matching account)
     */
    fun matchWallet(
        parsed: ParsedBankMessage,
        accounts: List<Account>,
        customRules: List<CustomSenderRule> = emptyList()
    ): Account? {
        if (accounts.isEmpty()) return null

        val haystack = "${parsed.sourceApp} ${parsed.senderTitle} ${parsed.snippet}".lowercase(Locale.US)

        // 0. Exact user custom rule mapped to a wallet
        val ruleWalletId = customRules.firstOrNull { rule ->
            rule.walletId != null && haystack.contains(rule.keyword.lowercase(Locale.US))
        }?.walletId
        if (ruleWalletId != null) {
            accounts.firstOrNull { it.id == ruleWalletId }?.let { return it }
        }

        // 1. Exact last4 digits match
        if (parsed.accountLast4.isNotBlank()) {
            val byLast4 = accounts.firstOrNull { acc ->
                val stored = acc.last4Digits.trim()
                stored.isNotEmpty() && (
                    stored.endsWith(parsed.accountLast4) || parsed.accountLast4.endsWith(stored)
                )
            }
            if (byLast4 != null) return byLast4
        }

        // 2. User-configured sender keywords match
        val byKeyword = accounts.firstOrNull { acc ->
            acc.senderKeywords
                .split(",", ";", "|")
                .map { it.trim().lowercase(Locale.US) }
                .filter { it.length >= 2 }
                .any { kw -> haystack.contains(kw) }
        }
        if (byKeyword != null) return byKeyword

        // 3. Direct account name match against detected brand
        val brandLower = parsed.sourceApp.lowercase(Locale.US)
        if (brandLower != "bank/sms") {
            val byName = accounts.firstOrNull { acc ->
                val en = acc.name.lowercase(Locale.US)
                val bn = acc.nameBn.lowercase(Locale.US)
                en.contains(brandLower) || brandLower.contains(en) || bn.contains(brandLower)
            }
            if (byName != null) return byName
        }

        // 4. Fallback by AccountType
        val targetType = when (brandLower) {
            "bkash" -> AccountType.BKASH
            "nagad" -> AccountType.NAGAD
            "rocket", "upay" -> AccountType.OTHER
            "cash" -> AccountType.CASH
            else -> AccountType.BANK
        }
        val matchingTypeAccounts = accounts.filter { it.type == targetType }
        return if (matchingTypeAccounts.size == 1) matchingTypeAccounts.first() else null
    }

    /**
     * Suggests the best category for a detected transaction based on merchant/keywords.
     */
    fun suggestCategory(parsed: ParsedBankMessage, categories: List<Category>): Category? {
        if (parsed.type == TransactionType.TRANSFER) return null
        val targetType = if (parsed.type == TransactionType.INCOME) CategoryType.INCOME else CategoryType.EXPENSE
        val candidates = categories.filter { it.type == targetType }
        if (candidates.isEmpty()) return null

        val kw = parsed.suggestedCategoryKeyword.lowercase(Locale.US)
        if (kw.isNotBlank()) {
            val matched = candidates.firstOrNull { cat ->
                cat.name.lowercase(Locale.US).contains(kw) || cat.nameBn.contains(kw)
            }
            if (matched != null) return matched
        }
        return candidates.firstOrNull { it.name.lowercase(Locale.US).contains("other") }
            ?: candidates.firstOrNull()
    }

    /**
     * Normalizes a merchant/party name into a stable key for on-device category learning.
     */
    fun normalizeMerchantKey(merchantOrParty: String): String {
        val cleaned = merchantOrParty
            .lowercase(Locale.US)
            .replace(Regex("""[^a-z0-9\u0980-\u09ff\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
        if (cleaned.length < 2 || cleaned.all { it.isDigit() }) return ""
        return cleaned.take(32)
    }

    /**
     * Finds a matching pending alert in the opposite direction with the exact same amount
     * within a short window so Bank -> bKash moves are paired as a single TRANSFER.
     */
    fun findTransferPairCandidate(
        incoming: PendingTransaction,
        existingPending: List<PendingTransaction>,
        windowMs: Long = 600_000L
    ): PendingTransaction? {
        if (incoming.type == TransactionType.TRANSFER) return null
        val inAcc = incoming.matchedAccountId ?: return null
        val oppositeType = if (incoming.type == TransactionType.EXPENSE) {
            TransactionType.INCOME
        } else {
            TransactionType.EXPENSE
        }
        return existingPending.firstOrNull { candidate ->
            candidate.id != incoming.id &&
                candidate.type == oppositeType &&
                candidate.matchedAccountId != null &&
                candidate.matchedAccountId != inAcc &&
                abs(candidate.amount - incoming.amount) < 0.01 &&
                abs(candidate.detectedAt - incoming.detectedAt) <= windowMs
        }
    }

    private fun detectSourceBrand(packageName: String, title: String, body: String): String {
        KNOWN_BANK_PACKAGES[packageName]?.let { return it }
        val titleLower = title.lowercase(Locale.US)
        for ((key, brand) in SENDER_BRAND_MAP) {
            if (titleLower.contains(key)) return brand
        }
        val bodyLower = body.lowercase(Locale.US)
        for ((key, brand) in SENDER_BRAND_MAP) {
            if (bodyLower.contains(key)) return brand
        }
        return "Bank/SMS"
    }

    private fun detectTransactionType(lower: String, sourceApp: String): TransactionType? {
        val isMfs = sourceApp in setOf("bKash", "Nagad", "Rocket", "Upay")
        val hasTransferHint = TRANSFER_KEYWORDS.any { lower.contains(it) }
        val isBankTransferRail = lower.contains("npsb") || lower.contains("beftn") ||
            lower.contains("rtgs") || lower.contains("self transfer") ||
            lower.contains("own account")
        if (hasTransferHint && (isMfs || isBankTransferRail || lower.contains("bkash") || lower.contains("nagad"))) {
            return TransactionType.TRANSFER
        }

        val hasIncome = INCOME_KEYWORDS.any { lower.contains(it) }
        val hasExpense = EXPENSE_KEYWORDS.any { lower.contains(it) }

        return when {
            hasIncome && !hasExpense -> TransactionType.INCOME
            hasExpense && !hasIncome -> TransactionType.EXPENSE
            hasIncome && hasExpense -> {
                // Disambiguate common phrases like "received payment" vs "cash out fee"
                val incomeIdx = INCOME_KEYWORDS.map { lower.indexOf(it) }.filter { it >= 0 }.minOrNull() ?: Int.MAX_VALUE
                val expenseIdx = EXPENSE_KEYWORDS.map { lower.indexOf(it) }.filter { it >= 0 }.minOrNull() ?: Int.MAX_VALUE
                if (incomeIdx < expenseIdx) TransactionType.INCOME else TransactionType.EXPENSE
            }
            else -> null
        }
    }

    private fun extractTransactionAmount(text: String): Double? {
        // Remove balance/fee clauses first so we don't accidentally pick Avl Bal or Fee as the tx amount
        val cleaned = text
            .replace(BALANCE_REGEX, " ")
            .replace(FEE_REGEX, " ")

        for (regex in AMOUNT_REGEXES) {
            val match = regex.find(cleaned)
            val num = match?.groupValues?.getOrNull(1)?.replace(",", "")?.toDoubleOrNull()
            if (num != null && num > 0.0) return num
        }
        return null
    }

    private fun extractFirstAmount(regex: Regex, text: String): Double? {
        val match = regex.find(text) ?: return null
        return match.groupValues.getOrNull(1)?.replace(",", "")?.toDoubleOrNull()
    }

    private fun extractLast4(text: String): String {
        for (regex in ACCOUNT_LAST4_REGEXES) {
            val found = regex.find(text)?.groupValues?.getOrNull(1)
            if (!found.isNullOrBlank()) return found
        }
        return ""
    }

    private fun extractMerchantOrParty(text: String): String {
        for (regex in PARTY_REGEXES) {
            val raw = regex.find(text)?.groupValues?.getOrNull(1)?.trim() ?: continue
            val cleaned = raw.replace(Regex("""\s+"""), " ").trim('.', ',', ' ', '-')
            if (cleaned.length in 2..30 && !cleaned.equals("your", ignoreCase = true) && !cleaned.equals("a/c", ignoreCase = true)) {
                return cleaned
            }
        }
        return ""
    }

    private fun detectCategoryKeyword(lower: String, type: TransactionType): String {
        if (type == TransactionType.INCOME) {
            return when {
                lower.contains("salary") || lower.contains("payroll") || lower.contains("বেতন") -> "salary"
                lower.contains("upwork") || lower.contains("fiverr") || lower.contains("payoneer") || lower.contains("freelanc") -> "freelanc"
                lower.contains("dividend") || lower.contains("profit") || lower.contains("interest") -> "investment"
                lower.contains("bonus") || lower.contains("gift") -> "gift"
                lower.contains("business") || lower.contains("sales") -> "business"
                else -> "other"
            }
        }
        return when {
            listOf("foodpanda", "pathao food", "kfc", "pizza", "burger", "restaurant", "cafe", "coffee", "hungrynaki").any { lower.contains(it) } -> "food"
            listOf("shwapno", "meena bazar", "agora", "chaldal", "unimart", "grocery", "super shop", "bazar").any { lower.contains(it) } -> "grocer"
            listOf("uber", "pathao", "obhai", "cng", "bus", "train", "airline", "fuel", "petrol", "octane", "toll").any { lower.contains(it) } -> "transport"
            listOf("desco", "dpdc", "wasa", "titas", "nesco", "bpdb", "polli bidyut", "electricity", "bill pay", "internet", "carnival", "amberit", "link3", "recharge", "grameenphone", "robi", "banglalink", "airtel", "teletalk").any { lower.contains(it) } -> "utilit"
            listOf("hospital", "clinic", "pharmacy", "lazz pharma", "arogga", "medicine", "doctor", "diagnostic").any { lower.contains(it) } -> "health"
            listOf("university", "school", "college", "tuition", "coursera", "udemy", "book", "rokomari").any { lower.contains(it) } -> "education"
            listOf("daraz", "aarong", "yellow", "ecstasy", "apex", "bata", "shopping", "mall", "fashion").any { lower.contains(it) } -> "shopping"
            listOf("netflix", "spotify", "cineplex", "movie", "game", "youtube").any { lower.contains(it) } -> "entertainment"
            listOf("rent", "house rent", "flat", "ভাড়া").any { lower.contains(it) } -> "housing"
            else -> "other"
        }
    }

    private fun redactSensitiveNumbers(text: String): String {
        // Mask phone numbers like 01712345678 -> 017****5678
        return text.replace(Regex("""\b(01[3-9]\d)\d{4}(\d{3})\b""")) { m ->
            "${m.groupValues[1]}****${m.groupValues[2]}"
        }
    }

    private fun buildDedupKey(
        sourceApp: String,
        type: TransactionType,
        amount: Double,
        last4: String,
        trxId: String,
        timestamp: Long
    ): String {
        val raw = if (trxId.isNotBlank()) {
            "TRX|$sourceApp|$trxId"
        } else {
            // 2-minute bucket prevents duplicate alert fires from SMS + app notification for the same tx
            val bucket = timestamp / 120_000L
            "SIG|$sourceApp|${type.name}|${String.format(Locale.US, "%.2f", amount)}|$last4|$bucket"
        }
        val md = MessageDigest.getInstance("SHA-256")
        return md.digest(raw.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }.take(32)
    }
}
