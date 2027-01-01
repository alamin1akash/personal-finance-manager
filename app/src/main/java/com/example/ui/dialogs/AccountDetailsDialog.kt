package com.example.ui.dialogs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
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
import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.data.model.Loan
import com.example.data.model.LoanPayment
import com.example.data.model.LoanType
import com.example.data.model.TransactionDetail
import com.example.data.model.TransactionType
import com.example.domain.Money
import com.example.ui.components.IconHelper
import com.example.ui.components.SmartIconButton
import com.example.ui.components.TransactionInvoiceDialog
import com.example.ui.components.TransactionRowItem
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.TransferBlue
import com.example.util.AppLanguage
import com.example.util.CurrencyFormatter
import com.example.util.Strings

import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.OutlinedButton
import androidx.compose.material.icons.filled.Palette
import com.example.ui.components.ThemedCardSurface
import com.example.ui.components.cardContentColor
import com.example.ui.components.cardSecondaryContentColor
import com.example.ui.theme.CardMaterialStyle
import com.example.ui.theme.LocalDynamicTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountDetailsDialog(
    account: Account,
    currentBalance: Double,
    allTransactionDetails: List<TransactionDetail>,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onEditAccount: (Account) -> Unit,
    onTransferClick: () -> Unit,
    onAddIncomeClick: () -> Unit,
    onAddExpenseClick: () -> Unit,
    onDeleteTransaction: (TransactionDetail) -> Unit,
    onDeleteAccount: ((Account) -> Unit)? = null,
    onArchiveAccount: ((Account) -> Unit)? = null,
    onEditTransaction: ((TransactionDetail) -> Unit)? = null,
    allLoans: List<Loan> = emptyList(),
    allLoanPayments: List<LoanPayment> = emptyList(),
    customCardStyle: CardMaterialStyle? = null,
    onCustomizeCardStyle: (() -> Unit)? = null
) {
    val isBn = language == AppLanguage.BN
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var searchQuery by remember { mutableStateOf("") }
    var selectedTypeFilter by remember { mutableStateOf<TransactionType?>(null) }
    var selectedTransactionForInvoice by remember { mutableStateOf<TransactionDetail?>(null) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    var showArchiveConfirmation by remember { mutableStateOf(false) }

    val accountColor = try {
        Color(android.graphics.Color.parseColor(account.colorHex))
    } catch (_: Exception) {
        MaterialTheme.colorScheme.primary
    }

    // Filter transactions strictly belonging to this wallet
    val walletTransactions = remember(allTransactionDetails, account.id) {
        allTransactionDetails.filter { detail ->
            detail.transaction.accountId == account.id || detail.transaction.toAccountId == account.id
        }
    }

    val walletHasLoans = remember(allLoans, allLoanPayments, account.id) {
        allLoans.any { it.accountId == account.id } || allLoanPayments.any { it.accountId == account.id }
    }

    // Exact integer-poysha Inflow & Outflow (includes loan disbursements & repayments so it reconciles with currentBalance)
    val (totalInflowPoysha, totalOutflowPoysha) = remember(walletTransactions, allLoans, allLoanPayments, account.id) {
        var inflow = 0L
        var outflow = 0L
        for (detail in walletTransactions) {
            val tx = detail.transaction
            val amt = Money.toPoysha(tx.amount)
            when {
                tx.type == TransactionType.INCOME && tx.accountId == account.id -> inflow = Money.add(inflow, amt)
                tx.type == TransactionType.TRANSFER && tx.toAccountId == account.id -> inflow = Money.add(inflow, amt)
                tx.type == TransactionType.EXPENSE && tx.accountId == account.id -> outflow = Money.add(outflow, amt)
                tx.type == TransactionType.TRANSFER && tx.accountId == account.id -> outflow = Money.add(outflow, amt)
            }
        }
        val loanMap = allLoans.associateBy { it.id }
        for (loan in allLoans) {
            if (loan.accountId != account.id) continue
            val principal = Money.toPoysha(loan.principalAmount)
            if (loan.type == LoanType.BORROWED) {
                inflow = Money.add(inflow, principal)
            } else {
                outflow = Money.add(outflow, principal)
            }
        }
        for (pmt in allLoanPayments) {
            if (pmt.accountId != account.id) continue
            val loan = loanMap[pmt.loanId] ?: continue
            val amt = Money.toPoysha(pmt.amount)
            if (loan.type == LoanType.LENT) {
                inflow = Money.add(inflow, amt)
            } else {
                outflow = Money.add(outflow, amt)
            }
        }
        inflow to outflow
    }
    val totalInflow = Money.fromPoysha(totalInflowPoysha)
    val totalOutflow = Money.fromPoysha(totalOutflowPoysha)

    // Search and type filtering
    val filteredTransactions by remember(walletTransactions, searchQuery, selectedTypeFilter) {
        derivedStateOf {
            walletTransactions.filter { detail ->
                val tx = detail.transaction
                val matchesType = selectedTypeFilter == null || tx.type == selectedTypeFilter

                val matchesSearch = if (searchQuery.isBlank()) {
                    true
                } else {
                    val q = searchQuery.trim().lowercase()
                    val englishQ = CurrencyFormatter.toEnglishDigits(q)
                    val noteMatch = tx.note.lowercase().contains(q) || tx.note.lowercase().contains(englishQ)
                    val catMatch = detail.category?.name?.lowercase()?.contains(q) == true ||
                            detail.category?.nameBn?.lowercase()?.contains(q) == true
                    val amountMatch = tx.amount.toString().contains(englishQ) ||
                            CurrencyFormatter.format(tx.amount, false).lowercase().contains(q) ||
                            CurrencyFormatter.format(tx.amount, true).lowercase().contains(q)
                    noteMatch || catMatch || amountMatch
                }

                matchesType && matchesSearch
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            // Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(accountColor.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = IconHelper.getIcon(account.iconName),
                            contentDescription = null,
                            tint = accountColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (isBn) account.nameBn else account.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = when (account.type) {
                                AccountType.BANK -> if (isBn) "ব্যাংক হিসাব" else "Bank Account"
                                AccountType.CASH -> if (isBn) "ক্যাশ ওয়ালেট" else "Cash Wallet"
                                AccountType.BKASH -> "bKash"
                                AccountType.NAGAD -> "Nagad"
                                AccountType.OTHER -> if (isBn) "ক্রিপ্টো ওয়ালেট" else "Crypto Wallet"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Edit Wallet Button with smart bounce
                    SmartIconButton(
                        icon = Icons.Default.Edit,
                        contentDescription = Strings.editWallet(language),
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = { onEditAccount(account) }
                    )
                    if (onArchiveAccount != null) {
                        SmartIconButton(
                            icon = Icons.Default.Archive,
                            contentDescription = if (isBn) "ওয়ালেট আর্কাইভ করুন" else "Archive Wallet",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = { showArchiveConfirmation = true }
                        )
                    }
                    if (onDeleteAccount != null) {
                        SmartIconButton(
                            icon = Icons.Default.DeleteOutline,
                            contentDescription = Strings.delete(language),
                            tint = MaterialTheme.colorScheme.error,
                            onClick = { showDeleteConfirmation = true }
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Dedicated Top Balance Hero Card (with per-account Theme Studio material!)
            val dynamicTheme = LocalDynamicTheme.current
            val heroStyle = customCardStyle ?: dynamicTheme.effectiveCardStyle
            val heroFg = cardContentColor(heroStyle)
            val heroSubFg = cardSecondaryContentColor(heroStyle)
            ThemedCardSurface(
                style = heroStyle,
                gradientPreset = dynamicTheme.config.gradientPreset,
                cornerRadius = dynamicTheme.config.roundnessDp.dp,
                elevation = dynamicTheme.config.shadowDp.dp,
                customTint = if (heroStyle == CardMaterialStyle.GRADIENT) accountColor else null
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = Strings.availableBalance(language),
                                color = heroSubFg,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Medium
                            )

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(heroFg.copy(alpha = 0.2f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (isBn) "প্রারম্ভিক: ${CurrencyFormatter.formatCompact(account.initialBalance, isBn)}"
                                    else "Opening: ${CurrencyFormatter.formatCompact(account.initialBalance, isBn)}",
                                    color = heroFg,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = CurrencyFormatter.format(currentBalance, isBn),
                            color = heroFg,
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Inflow vs Outflow Row
                        val inflowTint = if (heroStyle.isDarkText) Color(0xFF047857) else Color(0xFF86EFAC)
                        val outflowTint = if (heroStyle.isDarkText) Color(0xFFB91C1C) else Color(0xFFFCA5A5)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = Strings.totalInflow(language),
                                    color = heroSubFg,
                                    fontSize = 10.sp
                                )
                                Text(
                                    text = "+${CurrencyFormatter.format(totalInflow, isBn)}",
                                    color = inflowTint,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = Strings.totalOutflow(language),
                                    color = heroSubFg,
                                    fontSize = 10.sp
                                )
                                Text(
                                    text = "-${CurrencyFormatter.format(totalOutflow, isBn)}",
                                    color = outflowTint,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            if (onCustomizeCardStyle != null) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onCustomizeCardStyle,
                    modifier = Modifier.fillMaxWidth().testTag("account_customize_card_style"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isBn) "কার্ড স্টাইল পরিবর্তন (${heroStyle.labelBn})" else "Customize Card Style (${heroStyle.labelEn})",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Action Buttons Row (Transfer, Add Income, Add Expense)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onAddIncomeClick,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = IncomeGreen),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(vertical = 6.dp)
                ) {
                    Icon(imageVector = Icons.Default.ArrowDownward, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = Strings.income(language), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onAddExpenseClick,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(vertical = 6.dp)
                ) {
                    Icon(imageVector = Icons.Default.ArrowUpward, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = Strings.expense(language), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onTransferClick,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = TransferBlue),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(vertical = 6.dp)
                ) {
                    Icon(imageVector = Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = Strings.transfer(language), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Search Bar for this Wallet
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = if (isBn) "এই ওয়ালেটের লেনদেন খুঁজুন..." else "Search transactions in this wallet...",
                        style = MaterialTheme.typography.bodySmall
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = accountColor,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Type filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = selectedTypeFilter == null,
                    onClick = { selectedTypeFilter = null },
                    label = { Text(Strings.all(language), fontSize = 12.sp) }
                )
                FilterChip(
                    selected = selectedTypeFilter == TransactionType.INCOME,
                    onClick = { selectedTypeFilter = if (selectedTypeFilter == TransactionType.INCOME) null else TransactionType.INCOME },
                    label = { Text(Strings.income(language), fontSize = 12.sp) }
                )
                FilterChip(
                    selected = selectedTypeFilter == TransactionType.EXPENSE,
                    onClick = { selectedTypeFilter = if (selectedTypeFilter == TransactionType.EXPENSE) null else TransactionType.EXPENSE },
                    label = { Text(Strings.expense(language), fontSize = 12.sp) }
                )
                FilterChip(
                    selected = selectedTypeFilter == TransactionType.TRANSFER,
                    onClick = { selectedTypeFilter = if (selectedTypeFilter == TransactionType.TRANSFER) null else TransactionType.TRANSFER },
                    label = { Text(Strings.transfer(language), fontSize = 12.sp) }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Title: Every single transaction related to this wallet
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = Strings.walletStatement(language),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isBn) "${filteredTransactions.size}টি লেনদেন" else "${filteredTransactions.size} Records",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Transactions List
            if (filteredTransactions.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isBn) "এই ওয়ালেটে কোনো মেলানো লেনদেন নেই" else "No matching transactions for this wallet",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredTransactions, key = { it.transaction.id }) { detail ->
                        TransactionRowItem(
                            detail = detail,
                            language = language,
                            onClick = { selectedTransactionForInvoice = detail },
                            onDelete = { onDeleteTransaction(detail) }
                        )
                    }
                }
            }
        }
    }

    // Invoice View when user taps any transaction in wallet statement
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

    // Archive Wallet Confirmation Dialog
    if (showArchiveConfirmation) {
        AlertDialog(
            onDismissRequest = { showArchiveConfirmation = false },
            title = {
                Text(
                    text = if (isBn) "ওয়ালেট আর্কাইভ করুন" else "Archive Wallet",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (isBn)
                        "\"${account.nameBn}\" আর্কাইভ করলে এটি সক্রিয় তালিকা থেকে সরে যাবে, কিন্তু অতীতের সমস্ত লেনদেন ও লেজার ইতিহাস নিরাপদ থাকবে।"
                    else
                        "Archiving \"${account.name}\" hides it from active wallets while preserving all historical transactions and ledger records."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showArchiveConfirmation = false
                        onDismiss()
                        onArchiveAccount?.invoke(account)
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("confirm_archive_wallet_button")
                ) {
                    Text(if (isBn) "আর্কাইভ করুন" else "Archive", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showArchiveConfirmation = false }) {
                    Text(Strings.cancel(language))
                }
            }
        )
    }

    // Delete Wallet Confirmation Dialog
    if (showDeleteConfirmation) {
        val hasHistory = walletTransactions.isNotEmpty() || walletHasLoans
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = {
                Text(
                    text = if (hasHistory) {
                        if (isBn) "ওয়ালেটে লেনদেনের ইতিহাস আছে" else "Wallet Has History"
                    } else {
                        if (isBn) "ওয়ালেট মুছে ফেলুন" else "Delete Wallet"
                    },
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (hasHistory) {
                        if (isBn)
                            "\"${account.nameBn}\" ওয়ালেটে লেনদেন বা ঋণের রেকর্ড রয়েছে। হিসাবের নির্ভুলতা বজায় রাখতে মুছে ফেলার পরিবর্তে আর্কাইভ করার পরামর্শ দেওয়া হচ্ছে।"
                        else
                            "\"${account.name}\" has linked transactions or loans. Archiving is strongly recommended instead of permanent deletion to preserve financial history."
                    } else {
                        if (isBn)
                            "আপনি কি নিশ্চিতভাবে \"${account.nameBn}\" ওয়ালেটটি মুছে ফেলতে চান?"
                        else
                            "Are you sure you want to delete \"${account.name}\" wallet?"
                    }
                )
            },
            confirmButton = {
                if (hasHistory && onArchiveAccount != null) {
                    Button(
                        onClick = {
                            showDeleteConfirmation = false
                            onDismiss()
                            onArchiveAccount.invoke(account)
                        },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(if (isBn) "আর্কাইভ করুন" else "Archive Instead", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = {
                            showDeleteConfirmation = false
                            onDismiss()
                            onDeleteAccount?.invoke(account)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(Strings.delete(language), color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }) {
                    Text(Strings.cancel(language))
                }
            }
        )
    }
}
