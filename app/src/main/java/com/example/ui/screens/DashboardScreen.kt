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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.NotificationsActive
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Account
import com.example.data.model.TransactionDetail
import com.example.data.model.TransactionType
import com.example.ui.LoanMetrics
import com.example.ui.MonthlySummary
import com.example.ui.components.AccountCompactPill
import com.example.ui.components.MonthlyIncomeExpenseRow
import com.example.ui.components.NetBalanceHeroCard
import com.example.ui.components.TransactionInvoiceDialog
import com.example.ui.components.TransactionRowItem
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
    language: AppLanguage,
    onAddIncomeClick: () -> Unit,
    onAddExpenseClick: () -> Unit,
    onTransferClick: () -> Unit,
    onAddLoanClick: () -> Unit,
    onViewAllTransactions: () -> Unit,
    onViewAccounts: () -> Unit,
    onViewLoans: () -> Unit,
    onDeleteTransaction: (TransactionDetail) -> Unit,
    onEditTransaction: ((TransactionDetail) -> Unit)? = null,
    onAccountClick: ((Account) -> Unit)? = null,
    pendingAutoSyncCount: Int = 0,
    onAutoSyncClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isBn = language == AppLanguage.BN
    var selectedTransactionForInvoice by remember { mutableStateOf<TransactionDetail?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Net Balance Card
        item {
            NetBalanceHeroCard(
                balance = totalBalance,
                accountCount = accounts.size,
                language = language,
                modifier = Modifier.testTag("hero_net_balance_card")
            )
        }

        // Live Pending Auto-Sync Banner
        if (pendingAutoSyncCount > 0) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onAutoSyncClick)
                        .testTag("dashboard_autosync_banner"),
                    shape = RoundedCornerShape(16.dp),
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
                                contentDescription = Strings.autoSyncTitle(language),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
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

        // Quick Actions Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                QuickActionButton(
                    icon = Icons.Default.ArrowDownward,
                    label = Strings.income(language),
                    color = IncomeGreen,
                    onClick = onAddIncomeClick,
                    testTag = "quick_add_income"
                )
                QuickActionButton(
                    icon = Icons.Default.ArrowUpward,
                    label = Strings.expense(language),
                    color = ExpenseRed,
                    onClick = onAddExpenseClick,
                    testTag = "quick_add_expense"
                )
                QuickActionButton(
                    icon = Icons.Default.SwapHoriz,
                    label = Strings.transfer(language),
                    color = TransferBlue,
                    onClick = onTransferClick,
                    testTag = "quick_transfer"
                )
                QuickActionButton(
                    icon = Icons.Default.Handshake,
                    label = Strings.loansAndDebts(language),
                    color = LoanOrange,
                    onClick = onAddLoanClick,
                    testTag = "quick_loan"
                )
            }
        }

        // Monthly Income, Expense & Net Savings
        item {
            MonthlyIncomeExpenseRow(
                income = monthlySummary.income,
                expense = monthlySummary.expense,
                netSavings = monthlySummary.netSavings,
                language = language
            )
        }

        // Accounts Carousel / Row
        item {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = Strings.accounts(language),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = onViewAccounts) {
                        Text(Strings.viewAll(language), fontSize = 13.sp)
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(accounts) { account ->
                        val balance = accountBalances[account.id] ?: 0.0
                        AccountCompactPill(
                            account = account,
                            balance = balance,
                            language = language,
                            onClick = {
                                if (onAccountClick != null) onAccountClick(account) else onViewAccounts()
                            }
                        )
                    }
                }
            }
        }

        // Loan / Debt Summary Banner (if any loan exists)
        if (loanMetrics.totalLentRemaining > 0 || loanMetrics.totalBorrowedRemaining > 0) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onViewLoans),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = Strings.loansAndDebts(language),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row {
                                if (loanMetrics.totalLentRemaining > 0) {
                                    Text(
                                        text = "${if (isBn) "পাওনা" else "Lent"}: ${CurrencyFormatter.formatCompact(loanMetrics.totalLentRemaining, isBn)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = IncomeGreen,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                if (loanMetrics.totalLentRemaining > 0 && loanMetrics.totalBorrowedRemaining > 0) {
                                    Text(text = " • ", style = MaterialTheme.typography.bodySmall)
                                }
                                if (loanMetrics.totalBorrowedRemaining > 0) {
                                    Text(
                                        text = "${if (isBn) "দেনা" else "Borrowed"}: ${CurrencyFormatter.formatCompact(loanMetrics.totalBorrowedRemaining, isBn)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = LoanOrange,
                                        fontWeight = FontWeight.SemiBold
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
        }

        // Recent Transactions Section Header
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

        // Transactions List or Empty State
        if (recentTransactions.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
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
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (isBn) "নতুন আয়, ব্যয় বা ট্রান্সফার যোগ করতে উপরের বোতাম ব্যবহার করুন" else "Tap an action button above to log income, expense, or transfer",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        } else {
            items(recentTransactions.take(5)) { detail ->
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
private fun QuickActionButton(
    icon: ImageVector,
    label: String,
    color: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = color,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
