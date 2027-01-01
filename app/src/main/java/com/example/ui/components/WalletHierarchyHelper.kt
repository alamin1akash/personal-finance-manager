package com.example.ui.components

import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.data.model.Transaction
import com.example.domain.Money

enum class WalletCategory {
    CASH,
    BANK,
    MFS,
    CRYPTO
}

data class ProviderGroup(
    val providerKey: String,
    val displayName: String,
    val displayNameBn: String,
    val accounts: List<Account>,
    val totalPoysha: Long
)

data class WalletCategorySummary(
    val category: WalletCategory,
    val accounts: List<Account>,
    val providers: List<ProviderGroup>,
    val totalPoysha: Long,
    val lastUpdatedAt: Long?
)

data class WalletHierarchyOverview(
    val cashPoysha: Long,
    val bankPoysha: Long,
    val mfsPoysha: Long,
    val cryptoPoysha: Long,
    val totalPoysha: Long,
    val cryptoLastUpdatedAt: Long?,
    val categories: List<WalletCategorySummary>
)

/**
 * Pure helper to derive hierarchical wallet organization (Cash, Bank, MFS, Crypto)
 * directly from existing Account entities without altering Room schema or financial math.
 */
object WalletHierarchyHelper {

    fun classifyCategory(account: Account): WalletCategory {
        val text = "${account.name} ${account.nameBn} ${account.senderKeywords}".lowercase()
        return when {
            isCryptoText(text) -> WalletCategory.CRYPTO
            account.type == AccountType.OTHER -> WalletCategory.CRYPTO
            account.type == AccountType.CASH -> WalletCategory.CASH
            account.type == AccountType.BKASH || account.type == AccountType.NAGAD || isMfsText(text) -> WalletCategory.MFS
            account.type == AccountType.BANK -> WalletCategory.BANK
            isBankText(text) -> WalletCategory.BANK
            else -> WalletCategory.CASH
        }
    }

    private fun isCryptoText(text: String): Boolean {
        val keywords = listOf(
            "binance", "bybit", "crypto", "usdt", "btc", "bitcoin", "eth", "ethereum",
            "coinbase", "okx", "kucoin", "metamask", "trust wallet", "ক্রীপ্টো", "ক্রিপ্টো", "বাইনান্স", "বাইবিট"
        )
        return keywords.any { text.contains(it) }
    }

    private fun isMfsText(text: String): Boolean {
        val keywords = listOf(
            "bkash", "nagad", "rocket", "upay", "tap", "surecash", "mcash", "ok wallet", "mfs",
            "বিকাশ", "নগদ", "রকেট", "উপায়"
        )
        return keywords.any { text.contains(it) }
    }

    private fun isBankText(text: String): Boolean {
        val keywords = listOf(
            "bank", "ebl", "eastern", "pubali", "nrbc", "nrb", "city", "dbbl", "dutch",
            "brac", "islami", "ibbl", "sonali", "janata", "agrani", "rupali", "scb", "hsbc",
            "mtb", "ucb", "prime", "trust", "ব্যাংক"
        )
        return keywords.any { text.contains(it) }
    }

    fun resolveProvider(account: Account, category: WalletCategory): Triple<String, String, String> {
        val nameText = "${account.name} ${account.nameBn}".lowercase()
        val text = "${account.name} ${account.nameBn} ${account.senderKeywords}".lowercase()
        return when (category) {
            WalletCategory.CASH -> Triple("cash", "Cash", "ক্যাশ")
            WalletCategory.BANK -> when {
                nameText.contains("eastern") || Regex("\\bebl\\b").containsMatchIn(nameText) ->
                    Triple("ebl", "Eastern Bank", "ইস্টার্ন ব্যাংক")
                nameText.contains("pubali") -> Triple("pubali", "Pubali Bank", "পূবালী ব্যাংক")
                nameText.contains("nrbc") || nameText.contains("nrb commercial") ->
                    Triple("nrbc", "NRBC Bank", "এনআরবিসি ব্যাংক")
                nameText.contains("city bank") || nameText.contains("citytouch") || nameText.contains("city") ->
                    Triple("city", "City Bank", "সিটি ব্যাংক")
                nameText.contains("dbbl") || nameText.contains("dutch") ->
                    Triple("dbbl", "DBBL", "ডাচ্-বাংলা ব্যাংক")
                nameText.contains("brac") -> Triple("brac", "BRAC Bank", "ব্র্যাক ব্যাংক")
                nameText.contains("islami") || nameText.contains("ibbl") ->
                    Triple("ibbl", "Islami Bank", "ইসলামী ব্যাংক")
                else -> Triple("bank_${account.name.trim().lowercase()}", account.name.trim(), account.nameBn.trim())
            }
            WalletCategory.MFS -> when {
                account.type == AccountType.BKASH || text.contains("bkash") || text.contains("বিকাশ") ->
                    Triple("bkash", "bKash", "বিকাশ")
                account.type == AccountType.NAGAD || text.contains("nagad") || text.contains("নগদ") ->
                    Triple("nagad", "Nagad", "নগদ")
                text.contains("rocket") || text.contains("রকেট") ->
                    Triple("rocket", "Rocket", "রকেট")
                text.contains("upay") || text.contains("উপায়") ->
                    Triple("upay", "Upay", "উপায়")
                else -> Triple("mfs_${account.name.trim().lowercase()}", account.name.trim(), account.nameBn.trim())
            }
            WalletCategory.CRYPTO -> when {
                text.contains("binance") || text.contains("বাইনান্স") ->
                    Triple("binance", "Binance", "বাইনান্স")
                text.contains("bybit") || text.contains("বাইবিট") ->
                    Triple("bybit", "Bybit", "বাইবিট")
                else -> Triple("crypto_${account.name.trim().lowercase()}", account.name.trim(), account.nameBn.trim())
            }
        }
    }

    fun maskAccountNumber(last4Digits: String): String {
        val cleaned = last4Digits.filter { it.isDigit() }.takeLast(4)
        return if (cleaned.isEmpty()) "" else "**** $cleaned"
    }

    fun buildOverview(
        accounts: List<Account>,
        accountBalances: Map<Long, Double>,
        transactions: List<Transaction> = emptyList()
    ): WalletHierarchyOverview {
        val latestTxByAccount = mutableMapOf<Long, Long>()
        for (tx in transactions) {
            val prevFrom = latestTxByAccount[tx.accountId] ?: 0L
            if (tx.date > prevFrom) latestTxByAccount[tx.accountId] = tx.date
            tx.toAccountId?.let { toId ->
                val prevTo = latestTxByAccount[toId] ?: 0L
                if (tx.date > prevTo) latestTxByAccount[toId] = tx.date
            }
        }

        val grouped = accounts.groupBy { classifyCategory(it) }

        fun buildCategorySummary(category: WalletCategory): WalletCategorySummary {
            val list = grouped[category].orEmpty()
            val providerGroups = list
                .groupBy { resolveProvider(it, category) }
                .map { (providerMeta, accList) ->
                    val sumPoysha = accList.fold(0L) { acc, wallet ->
                        Money.add(acc, Money.toPoysha(accountBalances[wallet.id] ?: 0.0))
                    }
                    ProviderGroup(
                        providerKey = providerMeta.first,
                        displayName = providerMeta.second,
                        displayNameBn = providerMeta.third,
                        accounts = accList,
                        totalPoysha = sumPoysha
                    )
                }
                .sortedByDescending { it.totalPoysha }

            val catTotal = providerGroups.fold(0L) { acc, pg -> Money.add(acc, pg.totalPoysha) }
            val latestTs = list.maxOfOrNull { acc ->
                val txTs = latestTxByAccount[acc.id] ?: 0L
                maxOf(txTs, acc.createdAt)
            }
            return WalletCategorySummary(
                category = category,
                accounts = list,
                providers = providerGroups,
                totalPoysha = catTotal,
                lastUpdatedAt = latestTs
            )
        }

        val cash = buildCategorySummary(WalletCategory.CASH)
        val bank = buildCategorySummary(WalletCategory.BANK)
        val mfs = buildCategorySummary(WalletCategory.MFS)
        val crypto = buildCategorySummary(WalletCategory.CRYPTO)
        val ordered = listOf(cash, bank, mfs, crypto)
        val total = ordered.fold(0L) { acc, item -> Money.add(acc, item.totalPoysha) }

        return WalletHierarchyOverview(
            cashPoysha = cash.totalPoysha,
            bankPoysha = bank.totalPoysha,
            mfsPoysha = mfs.totalPoysha,
            cryptoPoysha = crypto.totalPoysha,
            totalPoysha = total,
            cryptoLastUpdatedAt = crypto.lastUpdatedAt,
            categories = ordered
        )
    }

    fun categoryLabel(category: WalletCategory, isBn: Boolean): String = when (category) {
        WalletCategory.CASH -> if (isBn) "ক্যাশ" else "Cash"
        WalletCategory.BANK -> if (isBn) "ব্যাংক অ্যাকাউন্ট" else "Bank Accounts"
        WalletCategory.MFS -> if (isBn) "মোবাইল ব্যাংকিং (MFS)" else "Mobile Banking (MFS)"
        WalletCategory.CRYPTO -> if (isBn) "ক্রিপ্টো ওয়ালেট" else "Crypto Wallets"
    }
}
