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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Loan
import com.example.data.model.LoanStatus
import com.example.data.model.LoanType
import com.example.domain.Money
import com.example.ui.LoanMetrics
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.LoanOrange
import com.example.util.AppLanguage
import com.example.util.CurrencyFormatter
import com.example.util.Strings

@Composable
fun LoansScreen(
    loans: List<Loan>,
    loanMetrics: LoanMetrics,
    totalLiquidBalance: Double,
    language: AppLanguage,
    onAddLoanClick: () -> Unit,
    onPaymentClick: (Loan) -> Unit,
    onLoanClick: (Loan) -> Unit,
    onDeleteLoan: (Loan) -> Unit,
    modifier: Modifier = Modifier
) {
    val isBn = language == AppLanguage.BN
    var selectedTypeTab by remember { mutableStateOf(LoanType.LENT) }

    val filteredLoans = loans.filter { it.type == selectedTypeTab }
    val isLent = selectedTypeTab == LoanType.LENT

    val totalPrincipalPoysha = filteredLoans.fold(0L) { acc, loan ->
        Money.add(acc, Money.toPoysha(loan.principalAmount))
    }
    val totalPaidPoysha = filteredLoans.fold(0L) { acc, loan ->
        Money.add(acc, Money.toPoysha(loan.paidAmount))
    }
    val totalRemainingPoysha = (totalPrincipalPoysha - totalPaidPoysha).coerceAtLeast(0L)
    val totalPrincipal = Money.fromPoysha(totalPrincipalPoysha)
    val totalPaid = Money.fromPoysha(totalPaidPoysha)
    val totalRemaining = Money.fromPoysha(totalRemainingPoysha)

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddLoanClick,
                containerColor = if (isLent) LoanOrange else Color(0xFF512DA8),
                contentColor = Color.White,
                modifier = Modifier.testTag("fab_add_loan")
            ) {
                Icon(Icons.Default.Add, contentDescription = Strings.addLoan(language))
            }
        },
        modifier = modifier
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Net Worth Overview Hero Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(com.example.ui.theme.DeepNavy, com.example.ui.theme.EmeraldPrimary, com.example.ui.theme.EmeraldPrimaryBright)
                            )
                        )
                        .padding(16.dp)
                ) {
                    Column {
                        Text(
                            text = Strings.netWorth(language),
                            color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = CurrencyFormatter.format(loanMetrics.netWorth, isBn),
                            color = Color.White,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = Strings.liquidAssets(language),
                                    color = Color.White.copy(alpha = 0.75f),
                                    fontSize = 10.sp
                                )
                                Text(
                                    text = CurrencyFormatter.formatCompact(totalLiquidBalance, isBn),
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column {
                                Text(
                                    text = Strings.totalReceivables(language),
                                    color = Color.White.copy(alpha = 0.75f),
                                    fontSize = 10.sp
                                )
                                Text(
                                    text = "+${CurrencyFormatter.formatCompact(loanMetrics.totalLentRemaining, isBn)}",
                                    color = Color(0xFF86EFAC),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = Strings.totalLiabilities(language),
                                    color = Color.White.copy(alpha = 0.75f),
                                    fontSize = 10.sp
                                )
                                Text(
                                    text = "-${CurrencyFormatter.formatCompact(loanMetrics.totalBorrowedRemaining, isBn)}",
                                    color = Color(0xFFFCA5A5),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Switcher Tabs (Lent vs Borrowed)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .padding(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isLent) LoanOrange else Color.Transparent)
                        .clickable { selectedTypeTab = LoanType.LENT }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = Strings.lentMoney(language),
                        color = if (isLent) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (!isLent) Color(0xFF512DA8) else Color.Transparent)
                        .clickable { selectedTypeTab = LoanType.BORROWED }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = Strings.borrowedMoney(language),
                        color = if (!isLent) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Overview Summary Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = if (isLent)
                            (if (isBn) "মোট পাওনা (অন্যেরা আপনাকে দেবে)" else "Total Money Lent (Receivable)")
                        else
                            (if (isBn) "মোট দেনা (আপনার পরিশোধ করতে হবে)" else "Total Money Borrowed (Payable)"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = CurrencyFormatter.format(totalRemaining, isBn),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isLent) LoanOrange else Color(0xFF512DA8)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = Strings.principal(language),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = CurrencyFormatter.formatCompact(totalPrincipal, isBn),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (isLent) (if (isBn) "আদায় হয়েছে" else "Collected") else Strings.paid(language),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = CurrencyFormatter.formatCompact(totalPaid, isBn),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = IncomeGreen
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Loan List (grouped Active vs Settled)
            if (filteredLoans.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 60.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background((if (isLent) LoanOrange else Color(0xFF512DA8)).copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Handshake,
                                contentDescription = null,
                                tint = if (isLent) LoanOrange else Color(0xFF512DA8),
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Text(
                            text = if (isBn) "কোনো ধার বা ঋণ নেই" else "No loans or debts recorded",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isBn) "নতুন ঋণ বা ধার যোগ করতে + চাপুন" else "Tap + to add money lent or borrowed",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                val activeLoans = filteredLoans.filter { it.status != LoanStatus.SETTLED }
                val settledLoans = filteredLoans.filter { it.status == LoanStatus.SETTLED }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (activeLoans.isNotEmpty()) {
                        item {
                            Text(
                                text = if (isBn) {
                                    "চলমান (${CurrencyFormatter.toBengaliDigits(activeLoans.size.toString())})"
                                } else {
                                    "Active (${activeLoans.size})"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 2.dp)
                            )
                        }
                        items(activeLoans, key = { it.id }) { loan ->
                            LoanCard(
                                loan = loan,
                                language = language,
                                onClick = { onLoanClick(loan) },
                                onPaymentClick = { onPaymentClick(loan) },
                                onDelete = { onDeleteLoan(loan) }
                            )
                        }
                    }

                    if (settledLoans.isNotEmpty()) {
                        item {
                            Text(
                                text = if (isBn) {
                                    "পরিশোধিত (${CurrencyFormatter.toBengaliDigits(settledLoans.size.toString())})"
                                } else {
                                    "Settled (${settledLoans.size})"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = IncomeGreen,
                                modifier = Modifier.padding(start = 2.dp, top = if (activeLoans.isNotEmpty()) 6.dp else 0.dp)
                            )
                        }
                        items(settledLoans, key = { it.id }) { loan ->
                            LoanCard(
                                loan = loan,
                                language = language,
                                onClick = { onLoanClick(loan) },
                                onPaymentClick = { onPaymentClick(loan) },
                                onDelete = { onDeleteLoan(loan) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoanCard(
    loan: Loan,
    language: AppLanguage,
    onClick: () -> Unit,
    onPaymentClick: () -> Unit,
    onDelete: () -> Unit
) {
    val isBn = language == AppLanguage.BN
    val isLent = loan.type == LoanType.LENT
    val isSettled = loan.status == LoanStatus.SETTLED

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSettled) IncomeGreen.copy(alpha = 0.15f)
                                else if (isLent) LoanOrange.copy(alpha = 0.15f)
                                else Color(0xFF512DA8).copy(alpha = 0.15f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isSettled) Icons.Default.CheckCircle else Icons.Default.Payments,
                            contentDescription = null,
                            tint = if (isSettled) IncomeGreen else if (isLent) LoanOrange else Color(0xFF512DA8),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Text(
                            text = loan.personName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (loan.phone.isNotBlank()) {
                            Text(
                                text = loan.phone,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isSettled) IncomeGreen.copy(alpha = 0.15f)
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isSettled) Strings.settled(language) else Strings.active(language),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSettled) IncomeGreen else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Progress bar
            LinearProgressIndicator(
                progress = { loan.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = if (isSettled) IncomeGreen else if (isLent) LoanOrange else Color(0xFF512DA8),
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Financial details row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = Strings.principal(language),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = CurrencyFormatter.format(loan.principalAmount, isBn),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = Strings.paid(language),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = CurrencyFormatter.format(loan.paidAmount, isBn),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = IncomeGreen
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = Strings.remaining(language),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = CurrencyFormatter.format(loan.remainingAmount, isBn),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (loan.remainingAmount > 0) LoanOrange else IncomeGreen
                    )
                }
            }

            if (loan.note.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = loan.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Action button if not settled
            if (!isSettled) {
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onPaymentClick,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isLent) IncomeGreen else LoanOrange
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = if (isLent) Strings.collectPayment(language) else Strings.repay(language),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}
