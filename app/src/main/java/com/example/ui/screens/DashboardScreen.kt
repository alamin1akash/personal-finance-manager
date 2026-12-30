package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CurrencyBitcoin
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Account
import com.example.data.model.Transaction
import com.example.data.model.TransactionDetail
import com.example.domain.Money
import com.example.ui.LoanMetrics
import com.example.ui.MonthlySummary
import com.example.ui.components.AccountCompactPill
import com.example.ui.components.IncomeExpenseChartCard
import com.example.ui.components.MonthlyIncomeExpenseRow
import com.example.ui.components.NetBalanceHeroCard
import com.example.ui.components.TransactionInvoiceDialog
import com.example.ui.components.TransactionRowItem
import com.example.ui.components.WalletHierarchyHelper
import com.example.ui.components.smartBounceClick
import com.example.ui.theme.BankBlue
import com.example.ui.theme.BKashPink
import com.example.ui.theme.CashGreen
import com.example.ui.theme.CryptoGold
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.LoanOrange
import com.example.ui.theme.TransferBlue
import com.example.util.AppLanguage
import com.example.util.CurrencyFormatter
import com.example.util.Strings

@Composable
fun DashboardScreen(
    totalBalance: Double,
    monthlySummary: MonthlySummary,
    loanMetrics: LoanMetrics,
    accounts: List<Account>,
    accountBalances: Map<Long, Double>,
    recentTransactions: List<TransactionDetail>,
    allTransactions: List<Transaction> = remember(recentTransactions) { recentTransactions.map { it.transaction } },
    language: AppLanguage,
    onAddIncomeClick: () -> Unit,
    onAddExpenseClick: () -> Unit,
    onTransferClick: () -> Unit,
    onAddLoanClick: () -> Unit,
    onViewReportsClick: () -> Unit = {},
    onViewAllTransactions: () -> Unit,
    onViewAccounts: () -> Unit,
    onViewLoans: () -> Unit,
    onDeleteTransaction: (TransactionDetail) -> Unit,
    onEditTransaction: ((TransactionDetail) -> Unit)? = null,
    onAccountClick: ((Account) -> Unit)? = null,
    pendingAutoSyncCount: Int = 0,
    onAutoSyncClick: () -> Unit = {},
    hideBalances: Boolean = false,
    onToggleHideBalances: (() -> Unit)? = null,
    onOpenFamily: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isBn = language == AppLanguage.BN
    var selectedTransactionForInvoice by remember { mutableStateOf<TransactionDetail?>(null) }

    val walletOverview = remember(accounts, accountBalances, allTransactions) {
        WalletHierarchyHelper.buildOverview(accounts, accountBalances, allTransactions)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Hero Total Balance Card
        item {
            NetBalanceHeroCard(
                balance = totalBalance,
                accountCount = accounts.size,
                language = language,
                hideBalance = hideBalances,
                onToggleHideBalance = onToggleHideBalances,
                showTagline = true,
                modifier = Modifier.testTag("hero_net_balance_card")
            )
        }

        // 2. Review Inbox Pending Alert Banner
        if (pendingAutoSyncCount > 0) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onAutoSyncClick)
                        .testTag("dashboard_autosync_banner"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = Strings.reviewInbox(language),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = Strings.pendingBannerTitle(pendingAutoSyncCount, language),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = Strings.pendingBannerSubtitle(language),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        // 3. Five Quick Actions Row (Add Income, Add Expense, Transfer, Add Loan, View Reports)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                QuickActionButton(
                    icon = Icons.Default.ArrowDownward,
                    label = if (isBn) "আয়" else "Income",
                    color = IncomeGreen,
                    onClick = onAddIncomeClick,
                    testTag = "quick_add_income",
                    modifier = Modifier.weight(1f)
                )
                QuickActionButton(
                    icon = Icons.Default.ArrowUpward,
                    label = if (isBn) "ব্যয়" else "Expense",
                    color = ExpenseRed,
                    onClick = onAddExpenseClick,
                    testTag = "quick_add_expense",
                    modifier = Modifier.weight(1f)
                )
                QuickActionButton(
                    icon = Icons.Default.SwapHoriz,
                    label = Strings.transfer(language),
                    color = TransferBlue,
                    onClick = onTransferClick,
                    testTag = "quick_transfer",
                    modifier = Modifier.weight(1f)
                )
                QuickActionButton(
                    icon = Icons.Default.Handshake,
                    label = if (isBn) "ধার/ঋণ" else "Loan",
                    color = LoanOrange,
                    onClick = onAddLoanClick,
                    testTag = "quick_loan",
                    modifier = Modifier.weight(1f)
                )
                QuickActionButton(
                    icon = Icons.Default.BarChart,
                    label = Strings.viewReports(language),
                    color = MaterialTheme.colorScheme.primary,
                    onClick = onViewReportsClick,
                    testTag = "quick_reports",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 4. Cash / Bank / MFS / Crypto Breakdown Grid (2x2)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BalanceCategoryTile(
                        title = Strings.cashBalance(language),
                        amountPoysha = walletOverview.cashPoysha,
                        icon = Icons.Default.Payments,
                        accent = CashGreen,
                        isBn = isBn,
                        hideValue = hideBalances,
                        onClick = onViewAccounts,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_cash_balance")
                    )
                    BalanceCategoryTile(
                        title = Strings.bankBalance(language),
                        amountPoysha = walletOverview.bankPoysha,
                        icon = Icons.Default.AccountBalance,
                        accent = BankBlue,
                        isBn = isBn,
                        hideValue = hideBalances,
                        onClick = onViewAccounts,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_bank_balance")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BalanceCategoryTile(
                        title = Strings.mfsBalance(language),
                        amountPoysha = walletOverview.mfsPoysha,
                        icon = Icons.Default.PhoneAndroid,
                        accent = BKashPink,
                        isBn = isBn,
                        hideValue = hideBalances,
                        onClick = onViewAccounts,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_mfs_balance")
                    )
                    val cryptoSubtitle = walletOverview.cryptoLastUpdatedAt?.let { ts ->
                        val dateStr = CurrencyFormatter.formatDate(ts, isBn)
                        if (isBn) "আপডেট: $dateStr" else "Updated $dateStr"
                    }
                    BalanceCategoryTile(
                        title = Strings.cryptoValuation(language),
                        amountPoysha = walletOverview.cryptoPoysha,
                        icon = Icons.Default.CurrencyBitcoin,
                        accent = CryptoGold,
                        isBn = isBn,
                        hideValue = hideBalances,
                        subtitle = cryptoSubtitle,
                        onClick = onViewAccounts,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_crypto_balance")
                    )
                }
            }
        }

        // 5. Monthly Financial Summary (preserves exclusive Income / Expense toggle)
        item {
            MonthlyIncomeExpenseRow(
                income = monthlySummary.income,
                expense = monthlySummary.expense,
                netSavings = monthlySummary.netSavings,
                language = language,
                hideValues = hideBalances
            )
        }

        // 6. Income vs Expense Comparison Chart (real DB totals)
        item {
            IncomeExpenseChartCard(
                income = monthlySummary.income,
                expense = monthlySummary.expense,
                language = language,
                title = "${Strings.thisMonth(language)} • ${Strings.incomeVsExpense(language)}",
                hideValues = hideBalances,
                modifier = Modifier.testTag("dashboard_income_expense_chart")
            )
        }

        // 7. Wallets Carousel
        item {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = Strings.navWallets(language),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = onViewAccounts) {
                        Text(Strings.viewAll(language), fontSize = 13.sp)
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(accounts, key = { it.id }) { account ->
                        val balance = accountBalances[account.id] ?: 0.0
                        AccountCompactPill(
                            account = account,
                            balance = balance,
                            language = language,
                            hideBalance = hideBalances,
                            onClick = {
                                if (onAccountClick != null) onAccountClick(account) else onViewAccounts()
                            }
                        )
                    }
                }
            }
        }

        // 8. Loan / Debt Summary Shortcut Banner
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onViewLoans)
                    .testTag("dashboard_loans_banner"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(LoanOrange.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Handshake,
                                contentDescription = null,
                                tint = LoanOrange,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = Strings.loansAndDebts(language),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            if (loanMetrics.totalLentRemaining > 0 || loanMetrics.totalBorrowedRemaining > 0) {
                                Row {
                                    if (loanMetrics.totalLentRemaining > 0) {
                                        val valText = if (hideBalances) "••••" else CurrencyFormatter.formatCompact(loanMetrics.totalLentRemaining, isBn)
                                        Text(
                                            text = "${if (isBn) "পাওনা" else "Lent"}: $valText",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = IncomeGreen,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    if (loanMetrics.totalLentRemaining > 0 && loanMetrics.totalBorrowedRemaining > 0) {
                                        Text(text = "  •  ", style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (loanMetrics.totalBorrowedRemaining > 0) {
                                        val valText = if (hideBalances) "••••" else CurrencyFormatter.formatCompact(loanMetrics.totalBorrowedRemaining, isBn)
                                        Text(
                                            text = "${if (isBn) "দেনা" else "Borrowed"}: $valText",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = LoanOrange,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = if (isBn) "ধার দেওয়া ও ঋণ নেওয়ার হিসাব দেখুন" else "Track lent & borrowed money",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 8b. Family Hub Quick Shortcut Card
        if (onOpenFamily != null) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenFamily)
                        .testTag("dashboard_family_banner"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Group,
                                    contentDescription = if (isBn) "ফ্যামিলি হাব" else "Family Hub",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = if (isBn) "ফ্যামিলি হাব" else "Family Hub",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isBn) {
                                        "শেয়ার্ড ওয়ালেট, অনুমতি ও সদস্যদের থিম দেখুন"
                                    } else {
                                        "Shared wallets, permissions & member card themes"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 9. Recent Transactions Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = Strings.recentTransactions(language),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onViewAllTransactions) {
                    Text(Strings.viewAll(language), fontSize = 13.sp)
                }
            }
        }

        // 10. Transactions List or Empty State
        if (recentTransactions.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = Strings.noTransactions(language),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (isBn) "নতুন আয়, ব্যয় বা ট্রান্সফার যোগ করতে উপরের বোতাম ব্যবহার করুন"
                            else "Tap a quick action above to log income, expense, or transfer",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(recentTransactions.take(5), key = { it.transaction.id }) { detail ->
                TransactionRowItem(
                    detail = detail,
                    language = language,
                    onClick = { selectedTransactionForInvoice = detail },
                    onDelete = { onDeleteTransaction(detail) }
                )
            }
        }
    }

    selectedTransactionForInvoice?.let { detail ->
        TransactionInvoiceDialog(
            detail = detail,
            language = language,
            onDismiss = { selectedTransactionForInvoice = null },
            onEdit = onEditTransaction?.let { editCallback ->
                { editCallback(detail) }
            }
        )
    }
}

@Composable
private fun BalanceCategoryTile(
    title: String,
    amountPoysha: Long,
    icon: ImageVector,
    accent: Color,
    isBn: Boolean,
    hideValue: Boolean,
    subtitle: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.smartBounceClick(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (hideValue) "৳ ••••" else Money.formatPoysha(amountPoysha, isBn),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun QuickActionButton(
    icon: ImageVector,
    label: String,
    color: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 2.dp)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(color.copy(alpha = 0.13f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = color,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
