package com.example.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Account
import com.example.data.model.AllowanceRequest
import com.example.data.model.AllowanceRequestStatus
import com.example.data.model.FamilyMember
import com.example.data.model.MoneyRequest
import com.example.data.model.MoneyRequestStatus
import com.example.data.model.TransactionDetail
import com.example.data.model.TransactionType
import com.example.data.model.WalletOwnershipMode
import com.example.domain.Money
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.LoanOrange
import com.example.ui.theme.TransferBlue
import com.example.util.AppLanguage
import com.example.util.CurrencyFormatter
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class FamilyReportPeriod {
    THIS_MONTH,
    LAST_MONTH,
    ALL_TIME
}

enum class FamilyFlowFilter {
    ALL,
    INFLOW,
    OUTFLOW,
    TRANSFERS,
    ALLOWANCES
}

enum class FamilyFlowKind {
    INFLOW,
    OUTFLOW,
    TRANSFER,
    ALLOWANCE,
    MONEY_REQUEST
}

data class FamilyHistoryEntry(
    val id: String,
    val kind: FamilyFlowKind,
    val title: String,
    val subtitle: String,
    val walletLabel: String,
    val amountPoysha: Long,
    val timestamp: Long,
    val countsAsInflow: Boolean,
    val countsAsOutflow: Boolean
)

data class FamilyCategoryBreakdown(
    val categoryName: String,
    val amountPoysha: Long,
    val shareFraction: Float,
    val colorHex: String?
)

data class FamilyWalletFlowBreakdown(
    val walletId: Long,
    val walletName: String,
    val ownershipMode: WalletOwnershipMode,
    val inflowPoysha: Long,
    val outflowPoysha: Long,
    val balancePoysha: Long
)

data class FamilyReportSummary(
    val sharedWalletCount: Int,
    val privateWalletCount: Int,
    val totalInflowPoysha: Long,
    val totalOutflowPoysha: Long,
    val netFlowPoysha: Long,
    val totalTransferVolumePoysha: Long,
    val totalAllowanceAcceptedPoysha: Long,
    val totalApprovedRequestsPoysha: Long,
    val categoryBreakdown: List<FamilyCategoryBreakdown>,
    val walletBreakdown: List<FamilyWalletFlowBreakdown>,
    val historyEntries: List<FamilyHistoryEntry>
)

/**
 * Pure integer-poysha analytics engine for shared/family wallets.
 * Guarantees private wallet isolation, excludes transfers from inflow/outflow,
 * and avoids double-counting allowances already linked to a posted transaction.
 */
object FamilyReportCalculator {

    fun periodRange(period: FamilyReportPeriod, nowMillis: Long = System.currentTimeMillis()): Pair<Long, Long> {
        if (period == FamilyReportPeriod.ALL_TIME) return 0L to Long.MAX_VALUE
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val startOfThisMonth = cal.timeInMillis
        return if (period == FamilyReportPeriod.THIS_MONTH) {
            cal.add(Calendar.MONTH, 1)
            startOfThisMonth to (cal.timeInMillis - 1L)
        } else {
            cal.add(Calendar.MONTH, -1)
            val startOfLastMonth = cal.timeInMillis
            startOfLastMonth to (startOfThisMonth - 1L)
        }
    }

    fun compute(
        accounts: List<Account>,
        accountBalances: Map<Long, Double>,
        transactionDetails: List<TransactionDetail>,
        allowances: List<AllowanceRequest>,
        moneyRequests: List<MoneyRequest>,
        members: List<FamilyMember>,
        activeGroupId: Long?,
        period: FamilyReportPeriod,
        isBn: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): FamilyReportSummary {
        val (startMs, endMs) = periodRange(period, nowMillis)
        val activeAccounts = accounts.filter { !it.isArchived }
        val sharedAccounts = activeAccounts.filter { it.ownershipMode != WalletOwnershipMode.PRIVATE }
        val privateCount = activeAccounts.count { it.ownershipMode == WalletOwnershipMode.PRIVATE }
        val sharedAccountMap = sharedAccounts.associateBy { it.id }
        val memberNames = members.associate { it.id to it.displayName }

        var totalInflow = 0L
        var totalOutflow = 0L
        var totalTransfer = 0L
        var totalAllowances = 0L
        var totalRequests = 0L

        val categoryTotals = mutableMapOf<String, Pair<Long, String?>>()
        val walletInflows = mutableMapOf<Long, Long>()
        val walletOutflows = mutableMapOf<Long, Long>()
        val history = mutableListOf<FamilyHistoryEntry>()
        val includedTxIds = mutableSetOf<Long>()

        for (detail in transactionDetails) {
            val tx = detail.transaction
            if (tx.date !in startMs..endMs) continue

            val srcShared = sharedAccountMap[tx.accountId]
            val dstShared = tx.toAccountId?.let { sharedAccountMap[it] }
            if (srcShared == null && dstShared == null) continue

            val amountPoysha = Money.toPoysha(tx.amount)
            includedTxIds.add(tx.id)

            when (tx.type) {
                TransactionType.INCOME -> {
                    if (srcShared != null) {
                        totalInflow += amountPoysha
                        walletInflows[srcShared.id] = (walletInflows[srcShared.id] ?: 0L) + amountPoysha
                        val catName = if (isBn) {
                            detail.category?.nameBn?.ifBlank { detail.category.name } ?: "অন্যান্য আয়"
                        } else {
                            detail.category?.name ?: "Other Income"
                        }
                        history.add(
                            FamilyHistoryEntry(
                                id = "tx-${tx.id}",
                                kind = FamilyFlowKind.INFLOW,
                                title = tx.note.ifBlank { catName },
                                subtitle = catName,
                                walletLabel = if (isBn) srcShared.nameBn.ifBlank { srcShared.name } else srcShared.name,
                                amountPoysha = amountPoysha,
                                timestamp = tx.date,
                                countsAsInflow = true,
                                countsAsOutflow = false
                            )
                        )
                    }
                }

                TransactionType.EXPENSE -> {
                    if (srcShared != null) {
                        totalOutflow += amountPoysha
                        walletOutflows[srcShared.id] = (walletOutflows[srcShared.id] ?: 0L) + amountPoysha
                        val catName = if (isBn) {
                            detail.category?.nameBn?.ifBlank { detail.category.name } ?: "অন্যান্য খরচ"
                        } else {
                            detail.category?.name ?: "Other Expense"
                        }
                        val prev = categoryTotals[catName]
                        categoryTotals[catName] = ((prev?.first ?: 0L) + amountPoysha) to (detail.category?.colorHex ?: prev?.second)
                        history.add(
                            FamilyHistoryEntry(
                                id = "tx-${tx.id}",
                                kind = FamilyFlowKind.OUTFLOW,
                                title = tx.note.ifBlank { catName },
                                subtitle = catName,
                                walletLabel = if (isBn) srcShared.nameBn.ifBlank { srcShared.name } else srcShared.name,
                                amountPoysha = amountPoysha,
                                timestamp = tx.date,
                                countsAsInflow = false,
                                countsAsOutflow = true
                            )
                        )
                    }
                }

                TransactionType.TRANSFER -> {
                    // Transfers between wallets are tracked for audit history but excluded from inflow/outflow totals.
                    totalTransfer += amountPoysha
                    val fromLabel = detail.account?.let { if (isBn) it.nameBn.ifBlank { it.name } else it.name }
                        ?: (if (isBn) "ওয়ালেট" else "Wallet")
                    val toLabel = detail.toAccount?.let { if (isBn) it.nameBn.ifBlank { it.name } else it.name }
                        ?: (if (isBn) "ওয়ালেট" else "Wallet")
                    history.add(
                        FamilyHistoryEntry(
                            id = "tx-${tx.id}",
                            kind = FamilyFlowKind.TRANSFER,
                            title = tx.note.ifBlank { if (isBn) "ওয়ালেট ট্রান্সফার" else "Wallet Transfer" },
                            subtitle = if (isBn) "ইনফ্লো/আউটফ্লোতে গণনা হয় না" else "Excluded from inflow/outflow",
                            walletLabel = "$fromLabel → $toLabel",
                            amountPoysha = amountPoysha,
                            timestamp = tx.date,
                            countsAsInflow = false,
                            countsAsOutflow = false
                        )
                    )
                }
            }
        }

        // Accepted allowances scoped to active family (skip if already posted as a shared wallet tx)
        allowances
            .filter { activeGroupId == null || it.familyGroupId == activeGroupId }
            .filter { it.status == AllowanceRequestStatus.APPROVED }
            .forEach { allow ->
                val ts = allow.resolvedAt ?: allow.createdAt
                if (ts !in startMs..endMs) return@forEach
                totalAllowances += allow.amountPoysha
                val alreadyCountedInTx = allow.postedTransactionId != null && includedTxIds.contains(allow.postedTransactionId)
                val fromName = memberNames[allow.fromMemberId] ?: (if (isBn) "সদস্য" else "Member")
                val toName = memberNames[allow.toMemberId] ?: (if (isBn) "সদস্য" else "Member")
                if (!alreadyCountedInTx) {
                    totalOutflow += allow.amountPoysha
                }
                history.add(
                    FamilyHistoryEntry(
                        id = "allow-${allow.id}",
                        kind = FamilyFlowKind.ALLOWANCE,
                        title = allow.note.ifBlank { if (isBn) "পারিবারিক অ্যালাউন্স" else "Family Allowance" },
                        subtitle = "$fromName → $toName",
                        walletLabel = if (alreadyCountedInTx) {
                            if (isBn) "লেজারে পোস্ট হয়েছে" else "Posted in ledger"
                        } else {
                            if (isBn) "অ্যালাউন্স" else "Allowance"
                        },
                        amountPoysha = allow.amountPoysha,
                        timestamp = ts,
                        countsAsInflow = false,
                        countsAsOutflow = !alreadyCountedInTx
                    )
                )
            }

        // Approved / Partially Approved money requests (never pending/rejected!)
        moneyRequests
            .filter { activeGroupId == null || it.familyGroupId == activeGroupId }
            .filter {
                (it.status == MoneyRequestStatus.APPROVED || it.status == MoneyRequestStatus.PARTIALLY_APPROVED) &&
                    it.approvedAmountPoysha > 0L
            }
            .forEach { req ->
                val ts = req.resolvedAt ?: req.updatedAt
                if (ts !in startMs..endMs) return@forEach
                totalRequests += req.approvedAmountPoysha
                val requester = memberNames[req.requesterMemberId] ?: (if (isBn) "সদস্য" else "Member")
                val payer = memberNames[req.payerMemberId] ?: (if (isBn) "সদস্য" else "Member")
                history.add(
                    FamilyHistoryEntry(
                        id = "mreq-${req.id}",
                        kind = FamilyFlowKind.MONEY_REQUEST,
                        title = req.note.ifBlank { if (isBn) "অনুমোদিত টাকার অনুরোধ" else "Approved Money Request" },
                        subtitle = "$payer → $requester (${req.status.name})",
                        walletLabel = if (isBn) "ফ্যামিলি অনুরোধ" else "Money Request",
                        amountPoysha = req.approvedAmountPoysha,
                        timestamp = ts,
                        countsAsInflow = false,
                        countsAsOutflow = false
                    )
                )
            }

        val totalExpenseForShare = categoryTotals.values.sumOf { it.first }.coerceAtLeast(1L)
        val categories = categoryTotals.entries
            .sortedByDescending { it.value.first }
            .map { (name, pair) ->
                FamilyCategoryBreakdown(
                    categoryName = name,
                    amountPoysha = pair.first,
                    shareFraction = (pair.first.toFloat() / totalExpenseForShare.toFloat()).coerceIn(0f, 1f),
                    colorHex = pair.second
                )
            }

        val walletBreakdown = sharedAccounts
            .map { acc ->
                FamilyWalletFlowBreakdown(
                    walletId = acc.id,
                    walletName = if (isBn) acc.nameBn.ifBlank { acc.name } else acc.name,
                    ownershipMode = acc.ownershipMode,
                    inflowPoysha = walletInflows[acc.id] ?: 0L,
                    outflowPoysha = walletOutflows[acc.id] ?: 0L,
                    balancePoysha = Money.toPoysha(accountBalances[acc.id] ?: 0.0)
                )
            }
            .sortedByDescending { it.outflowPoysha + it.inflowPoysha }

        history.sortByDescending { it.timestamp }

        return FamilyReportSummary(
            sharedWalletCount = sharedAccounts.size,
            privateWalletCount = privateCount,
            totalInflowPoysha = totalInflow,
            totalOutflowPoysha = totalOutflow,
            netFlowPoysha = totalInflow - totalOutflow,
            totalTransferVolumePoysha = totalTransfer,
            totalAllowanceAcceptedPoysha = totalAllowances,
            totalApprovedRequestsPoysha = totalRequests,
            categoryBreakdown = categories,
            walletBreakdown = walletBreakdown,
            historyEntries = history
        )
    }

    fun filterHistory(entries: List<FamilyHistoryEntry>, filter: FamilyFlowFilter): List<FamilyHistoryEntry> =
        when (filter) {
            FamilyFlowFilter.ALL -> entries
            FamilyFlowFilter.INFLOW -> entries.filter { it.kind == FamilyFlowKind.INFLOW }
            FamilyFlowFilter.OUTFLOW -> entries.filter { it.kind == FamilyFlowKind.OUTFLOW }
            FamilyFlowFilter.TRANSFERS -> entries.filter { it.kind == FamilyFlowKind.TRANSFER }
            FamilyFlowFilter.ALLOWANCES -> entries.filter {
                it.kind == FamilyFlowKind.ALLOWANCE || it.kind == FamilyFlowKind.MONEY_REQUEST
            }
        }

    fun buildCsv(familyName: String, period: FamilyReportPeriod, summary: FamilyReportSummary, entries: List<FamilyHistoryEntry>): String {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val sb = StringBuilder()
        sb.appendLine("Family Report,${escapeCsv(familyName)}")
        sb.appendLine("Period,${period.name}")
        sb.appendLine("Total Inflow (BDT),${Money.formatPlainDecimal(summary.totalInflowPoysha)}")
        sb.appendLine("Total Outflow (BDT),${Money.formatPlainDecimal(summary.totalOutflowPoysha)}")
        sb.appendLine("Net Flow (BDT),${Money.formatPlainDecimal(summary.netFlowPoysha)}")
        sb.appendLine("Transfers Excluded (BDT),${Money.formatPlainDecimal(summary.totalTransferVolumePoysha)}")
        sb.appendLine("Accepted Allowances (BDT),${Money.formatPlainDecimal(summary.totalAllowanceAcceptedPoysha)}")
        sb.appendLine()
        sb.appendLine("Date,Type,Title,Category/Participants,Wallet,Amount (BDT)")
        entries.forEach { e ->
            sb.appendLine(
                listOf(
                    dateFmt.format(Date(e.timestamp)),
                    e.kind.name,
                    escapeCsv(e.title),
                    escapeCsv(e.subtitle),
                    escapeCsv(e.walletLabel),
                    Money.formatPlainDecimal(e.amountPoysha)
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    private fun escapeCsv(raw: String): String {
        val neutralized = if (raw.isNotEmpty() && raw.first() in charArrayOf('=', '+', '-', '@', '\t', '\r')) {
            "'$raw"
        } else {
            raw
        }
        val escaped = neutralized.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}

@Composable
internal fun FamilyReportsContent(
    familyName: String,
    activeGroupId: Long?,
    accounts: List<Account>,
    accountBalances: Map<Long, Double>,
    transactionDetails: List<TransactionDetail>,
    allowances: List<AllowanceRequest>,
    moneyRequests: List<MoneyRequest>,
    members: List<FamilyMember>,
    hideBalances: Boolean,
    language: AppLanguage
) {
    val isBn = language == AppLanguage.BN
    val context = LocalContext.current
    var selectedPeriod by remember { mutableStateOf(FamilyReportPeriod.THIS_MONTH) }
    var selectedFilter by remember { mutableStateOf(FamilyFlowFilter.ALL) }

    val summary = remember(accounts, accountBalances, transactionDetails, allowances, moneyRequests, members, activeGroupId, selectedPeriod, isBn) {
        FamilyReportCalculator.compute(
            accounts = accounts,
            accountBalances = accountBalances,
            transactionDetails = transactionDetails,
            allowances = allowances,
            moneyRequests = moneyRequests,
            members = members,
            activeGroupId = activeGroupId,
            period = selectedPeriod,
            isBn = isBn
        )
    }

    val filteredHistory = remember(summary.historyEntries, selectedFilter) {
        FamilyReportCalculator.filterHistory(summary.historyEntries, selectedFilter)
    }

    fun fmtAmount(poysha: Long): String =
        if (hideBalances) "৳ •••••" else CurrencyFormatter.format(Money.fromPoysha(poysha), isBn)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("family_reports_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Period Selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedPeriod == FamilyReportPeriod.THIS_MONTH,
                onClick = { selectedPeriod = FamilyReportPeriod.THIS_MONTH },
                label = { Text(if (isBn) "এই মাস" else "This Month") },
                modifier = Modifier.testTag("family_report_period_month")
            )
            FilterChip(
                selected = selectedPeriod == FamilyReportPeriod.LAST_MONTH,
                onClick = { selectedPeriod = FamilyReportPeriod.LAST_MONTH },
                label = { Text(if (isBn) "গত মাস" else "Last Month") },
                modifier = Modifier.testTag("family_report_period_last_month")
            )
            FilterChip(
                selected = selectedPeriod == FamilyReportPeriod.ALL_TIME,
                onClick = { selectedPeriod = FamilyReportPeriod.ALL_TIME },
                label = { Text(if (isBn) "সব সময়" else "All Time") },
                modifier = Modifier.testTag("family_report_period_all")
            )
        }

        // Inflow / Outflow / Net Summary Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.PieChart,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isBn) "ফ্যামিলি ইনফ্লো ও আউটফ্লো" else "Family Inflow & Outflow",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (isBn) "${summary.sharedWalletCount} শেয়ার্ড" else "${summary.sharedWalletCount} Shared",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                // Inflow & Outflow Metric Tiles
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FlowMetricBox(
                        label = if (isBn) "মোট ইনফ্লো" else "Total Inflow",
                        value = fmtAmount(summary.totalInflowPoysha),
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        accent = IncomeGreen,
                        modifier = Modifier.weight(1f)
                    )
                    FlowMetricBox(
                        label = if (isBn) "মোট আউটফ্লো" else "Total Outflow",
                        value = fmtAmount(summary.totalOutflowPoysha),
                        icon = Icons.AutoMirrored.Filled.TrendingDown,
                        accent = ExpenseRed,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Inflow vs Outflow Proportion Bar
                val totalFlow = (summary.totalInflowPoysha + summary.totalOutflowPoysha).coerceAtLeast(1L)
                val inflowRatio = if (summary.totalInflowPoysha + summary.totalOutflowPoysha == 0L) 0.5f
                else (summary.totalInflowPoysha.toFloat() / totalFlow.toFloat()).coerceIn(0.05f, 0.95f)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(8.dp))
                    ) {
                        if (summary.totalInflowPoysha + summary.totalOutflowPoysha == 0L) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .weight(inflowRatio)
                                    .height(10.dp)
                                    .background(IncomeGreen)
                            )
                            Box(
                                modifier = Modifier
                                    .weight((1f - inflowRatio).coerceAtLeast(0.05f))
                                    .height(10.dp)
                                    .background(ExpenseRed)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isBn) "নেট ফ্লো" else "Net Flow",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = (if (summary.netFlowPoysha > 0L) "+" else "") + fmtAmount(summary.netFlowPoysha),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (summary.netFlowPoysha >= 0L) IncomeGreen else ExpenseRed
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                // Auxiliary Flow Stats
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(
                            text = if (isBn) "ট্রান্সফার (আলাদা)" else "Transfers (Excluded)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = fmtAmount(summary.totalTransferVolumePoysha),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = TransferBlue
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = if (isBn) "গৃহীত অ্যালাউন্স" else "Accepted Allowances",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = fmtAmount(summary.totalAllowanceAcceptedPoysha),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = LoanOrange
                        )
                    }
                }

                // Privacy Isolation Note
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isBn) {
                            "${summary.privateWalletCount} টি PRIVATE ওয়ালেট এই রিপোর্ট থেকে সম্পূর্ণ বাদ রাখা হয়েছে।"
                        } else {
                            "${summary.privateWalletCount} PRIVATE wallet(s) are strictly excluded from this family report."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Export CSV Button
                Button(
                    onClick = { shareFamilyReportCsv(context, familyName, selectedPeriod, summary, filteredHistory) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("family_report_export_csv")
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isBn) "ফ্যামিলি CSV রিপোর্ট এক্সপোর্ট" else "Export Family CSV Report")
                }
            }
        }

        // Category Expense Breakdown
        if (summary.categoryBreakdown.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Category, contentDescription = null, tint = ExpenseRed, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isBn) "খরচের খাতভিত্তিক বিশ্লেষণ" else "Expense by Category",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    summary.categoryBreakdown.take(6).forEach { cat ->
                        val barColor = parseSafeColor(cat.colorHex, ExpenseRed)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = cat.categoryName,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${fmtAmount(cat.amountPoysha)} (${(cat.shareFraction * 100).toInt()}%)",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            LinearProgressIndicator(
                                progress = { cat.shareFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(6.dp)),
                                color = barColor,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Shared Wallet Breakdown
        if (summary.walletBreakdown.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = TransferBlue, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isBn) "শেয়ার্ড ওয়ালেট সারসংক্ষেপ" else "Shared Wallet Breakdown",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    summary.walletBreakdown.forEachIndexed { idx, w ->
                        if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = w.walletName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${w.ownershipMode.name} • +${fmtAmount(w.inflowPoysha)} / -${fmtAmount(w.outflowPoysha)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = fmtAmount(w.balancePoysha),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Expense & Flow History Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.History, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isBn) "ফ্যামিলি খরচের ইতিহাস" else "Family Expense & Flow History",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = if (isBn) "${CurrencyFormatter.toBengaliDigits(filteredHistory.size.toString())} টি" else "${filteredHistory.size}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Flow Filter Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val filters = listOf(
                        FamilyFlowFilter.ALL to (if (isBn) "সব" else "All"),
                        FamilyFlowFilter.OUTFLOW to (if (isBn) "খরচ" else "Outflow"),
                        FamilyFlowFilter.INFLOW to (if (isBn) "আয়" else "Inflow"),
                        FamilyFlowFilter.TRANSFERS to (if (isBn) "ট্রান্সফার" else "Transfers"),
                        FamilyFlowFilter.ALLOWANCES to (if (isBn) "অ্যালাউন্স" else "Allowances")
                    )
                    filters.forEach { (filter, label) ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = { Text(label) },
                            modifier = Modifier.testTag("family_history_filter_${filter.name.lowercase()}")
                        )
                    }
                }

                if (summary.sharedWalletCount == 0 && filteredHistory.isEmpty()) {
                    Text(
                        text = if (isBn) {
                            "কোনো SHARED বা FAMILY ওয়ালেট এখনো নির্বাচন করা হয়নি। 'অনুমতি' ট্যাব থেকে একটি ওয়ালেট শেয়ার্ড করুন, তারপর এখানে ইনফ্লো/আউটফ্লো ও খরচের ইতিহাস দেখা যাবে।"
                        } else {
                            "No SHARED or FAMILY wallets yet. Switch any wallet to SHARED/FAMILY in the Permissions tab to track family inflow, outflow, expense history, and reports here."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (filteredHistory.isEmpty()) {
                    Text(
                        text = if (isBn) "এই সময়কালে কোনো লেনদেন পাওয়া যায়নি।" else "No family entries found for this period and filter.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val dateFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.US) }
                    filteredHistory.take(40).forEachIndexed { idx, entry ->
                        if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        FamilyHistoryRow(
                            entry = entry,
                            formattedAmount = fmtAmount(entry.amountPoysha),
                            formattedDate = dateFmt.format(Date(entry.timestamp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FlowMetricBox(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(accent.copy(alpha = 0.1f))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun FamilyHistoryRow(
    entry: FamilyHistoryEntry,
    formattedAmount: String,
    formattedDate: String
) {
    val (icon, tint, sign) = when (entry.kind) {
        FamilyFlowKind.INFLOW -> Triple(Icons.AutoMirrored.Filled.TrendingUp, IncomeGreen, "+")
        FamilyFlowKind.OUTFLOW -> Triple(Icons.AutoMirrored.Filled.TrendingDown, ExpenseRed, "-")
        FamilyFlowKind.TRANSFER -> Triple(Icons.Default.SwapHoriz, TransferBlue, "")
        FamilyFlowKind.ALLOWANCE -> Triple(Icons.AutoMirrored.Filled.CompareArrows, LoanOrange, "")
        FamilyFlowKind.MONEY_REQUEST -> Triple(Icons.Default.AccountBalanceWallet, EmeraldPrimary, "")
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = entry.kind.name, tint = tint, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${entry.subtitle} • ${entry.walletLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "$sign$formattedAmount",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = tint
        )
    }
}

private fun parseSafeColor(hex: String?, fallback: Color): Color {
    if (hex.isNullOrBlank()) return fallback
    return runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrDefault(fallback)
}

private fun shareFamilyReportCsv(
    context: Context,
    familyName: String,
    period: FamilyReportPeriod,
    summary: FamilyReportSummary,
    entries: List<FamilyHistoryEntry>
) {
    val csv = FamilyReportCalculator.buildCsv(familyName, period, summary, entries)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(Intent.EXTRA_SUBJECT, "Family Finance Report - $familyName")
        putExtra(Intent.EXTRA_TEXT, csv)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, "Export Family Report"))
    }
}
