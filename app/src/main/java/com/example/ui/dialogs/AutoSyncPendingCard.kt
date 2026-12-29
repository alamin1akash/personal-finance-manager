package com.example.ui.dialogs

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Account
import com.example.data.model.Category
import com.example.data.model.CategoryType
import com.example.data.model.PendingTransaction
import com.example.data.model.TransactionType
import com.example.ui.theme.BKashPink
import com.example.ui.theme.BankBlue
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.NagadOrange
import com.example.ui.theme.TransferBlue
import com.example.util.AppLanguage
import com.example.util.CurrencyFormatter
import com.example.util.Strings
import kotlin.math.abs

@Composable
fun AutoSyncPendingCard(
    pending: PendingTransaction,
    accounts: List<Account>,
    accountBalances: Map<Long, Double>,
    categories: List<Category>,
    language: AppLanguage,
    onApprove: (accountId: Long, categoryId: Long?, toAccountId: Long?, bypassBalanceCheck: Boolean) -> Unit,
    onReconcileAndApprove: (accountId: Long, categoryId: Long?) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isBn = language == AppLanguage.BN
    var selectedAccountId by remember(pending.id, accounts) {
        mutableStateOf(pending.matchedAccountId ?: accounts.firstOrNull()?.id)
    }
    var selectedToAccountId by remember(pending.id, accounts) {
        mutableStateOf(
            pending.matchedToAccountId
                ?: accounts.firstOrNull { it.id != selectedAccountId }?.id
        )
    }
    val eligibleCategories = remember(pending.type, categories) {
        when (pending.type) {
            TransactionType.INCOME -> categories.filter { it.type == CategoryType.INCOME }
            TransactionType.EXPENSE -> categories.filter { it.type == CategoryType.EXPENSE }
            TransactionType.TRANSFER -> emptyList()
        }
    }
    var selectedCategoryId by remember(pending.id, eligibleCategories) {
        mutableStateOf(
            pending.suggestedCategoryId?.takeIf { sid -> eligibleCategories.any { it.id == sid } }
                ?: eligibleCategories.firstOrNull()?.id
        )
    }

    var accountMenuOpen by remember { mutableStateOf(false) }
    var toAccountMenuOpen by remember { mutableStateOf(false) }
    var categoryMenuOpen by remember { mutableStateOf(false) }

    val selectedAccount = accounts.firstOrNull { it.id == selectedAccountId }
    val selectedToAccount = accounts.firstOrNull { it.id == selectedToAccountId }
    val selectedCategory = eligibleCategories.firstOrNull { it.id == selectedCategoryId }

    val currentWalletBal = selectedAccountId?.let { accountBalances[it] } ?: 0.0
    val insufficientBalance = pending.type != TransactionType.INCOME && currentWalletBal < pending.amount

    val badgeColor = when {
        pending.sourceApp.contains("bkash", ignoreCase = true) -> BKashPink
        pending.sourceApp.contains("nagad", ignoreCase = true) -> NagadOrange
        else -> BankBlue
    }
    val amountColor = when (pending.type) {
        TransactionType.INCOME -> IncomeGreen
        TransactionType.EXPENSE -> ExpenseRed
        TransactionType.TRANSFER -> TransferBlue
    }
    val amountPrefix = when (pending.type) {
        TransactionType.INCOME -> "+"
        TransactionType.EXPENSE -> "-"
        TransactionType.TRANSFER -> "↔ "
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pending_tx_card_${pending.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header row: source badge + confidence + amount
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(badgeColor.copy(alpha = 0.14f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = pending.sourceApp,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${pending.confidence}%",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    if (pending.accountLast4.isNotBlank()) {
                        Text(
                            text = "••${pending.accountLast4}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = "$amountPrefix${CurrencyFormatter.format(pending.amount, isBn)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = amountColor
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Note / TrxID / Snippet
            if (pending.note.isNotBlank()) {
                Text(
                    text = pending.note,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (pending.snippet.isNotBlank()) {
                Text(
                    text = pending.snippet,
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Reported Bank Balance vs Wallet Balance comparison
            if (pending.reportedBalance != null && selectedAccount != null) {
                val expectedAfterTx = when (pending.type) {
                    TransactionType.INCOME -> currentWalletBal + pending.amount
                    TransactionType.EXPENSE -> currentWalletBal - pending.amount
                    TransactionType.TRANSFER -> currentWalletBal - pending.amount
                }
                val diff = pending.reportedBalance - expectedAfterTx
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isBn) {
                        "ব্যাংক ব্যালেন্স: ${CurrencyFormatter.format(pending.reportedBalance, true)}" +
                            if (abs(diff) >= 1.0) " (পার্থক্য ${CurrencyFormatter.format(abs(diff), true)})" else " (মিলেছে)"
                    } else {
                        "Bank Bal: ${CurrencyFormatter.format(pending.reportedBalance, false)}" +
                            if (abs(diff) >= 1.0) " (diff ${CurrencyFormatter.format(abs(diff), false)})" else " (matches)"
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (abs(diff) >= 1.0) MaterialTheme.colorScheme.tertiary else IncomeGreen
                )
            }

            if (insufficientBalance && pending.reportedBalance == null && selectedAccount != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isBn) {
                        "ওয়ালেটে ব্যালেন্স কম (${CurrencyFormatter.format(currentWalletBal, true)}) — তবুও যোগ করতে নিচের বোতামে ট্যাপ করুন।"
                    } else {
                        "Wallet balance is low (${CurrencyFormatter.format(currentWalletBal, false)}) — approve below to force-record."
                    },
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Wallet & Category Selector Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    SelectorPill(
                        icon = Icons.Default.AccountBalanceWallet,
                        label = selectedAccount?.let { if (isBn) it.nameBn else it.name }
                            ?: Strings.selectAccount(language),
                        onClick = { accountMenuOpen = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                    DropdownMenu(
                        expanded = accountMenuOpen,
                        onDismissRequest = { accountMenuOpen = false }
                    ) {
                        accounts.forEach { acc ->
                            DropdownMenuItem(
                                text = {
                                    Text("${if (isBn) acc.nameBn else acc.name} (${CurrencyFormatter.formatCompact(accountBalances[acc.id] ?: 0.0, isBn)})")
                                },
                                onClick = {
                                    selectedAccountId = acc.id
                                    accountMenuOpen = false
                                }
                            )
                        }
                    }
                }

                if (pending.type == TransactionType.TRANSFER) {
                    Box(modifier = Modifier.weight(1f)) {
                        SelectorPill(
                            icon = Icons.Default.AccountBalanceWallet,
                            label = selectedToAccount?.let { "→ ${if (isBn) it.nameBn else it.name}" }
                                ?: Strings.toAccount(language),
                            onClick = { toAccountMenuOpen = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                        DropdownMenu(
                            expanded = toAccountMenuOpen,
                            onDismissRequest = { toAccountMenuOpen = false }
                        ) {
                            accounts.filter { it.id != selectedAccountId }.forEach { acc ->
                                DropdownMenuItem(
                                    text = { Text(if (isBn) acc.nameBn else acc.name) },
                                    onClick = {
                                        selectedToAccountId = acc.id
                                        toAccountMenuOpen = false
                                    }
                                )
                            }
                        }
                    }
                } else {
                    Box(modifier = Modifier.weight(1f)) {
                        SelectorPill(
                            icon = Icons.Default.Category,
                            label = selectedCategory?.let { if (isBn) it.nameBn else it.name }
                                ?: Strings.selectCategory(language),
                            onClick = { categoryMenuOpen = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                        DropdownMenu(
                            expanded = categoryMenuOpen,
                            onDismissRequest = { categoryMenuOpen = false }
                        ) {
                            eligibleCategories.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(if (isBn) cat.nameBn else cat.name) },
                                    onClick = {
                                        selectedCategoryId = cat.id
                                        categoryMenuOpen = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Actions row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("pending_dismiss_${pending.id}"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = Strings.dismiss(language),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(Strings.dismiss(language), fontSize = 12.sp)
                }

                if (pending.reportedBalance != null && pending.type != TransactionType.TRANSFER && selectedAccountId != null) {
                    Button(
                        onClick = { onReconcileAndApprove(selectedAccountId!!, selectedCategoryId) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pending_reconcile_${pending.id}"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.tertiary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Sync,
                            contentDescription = Strings.reconcileAndAdd(language),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = Strings.reconcileAndAdd(language),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Button(
                        onClick = {
                            val accId = selectedAccountId ?: return@Button
                            onApprove(accId, selectedCategoryId, selectedToAccountId, insufficientBalance)
                        },
                        enabled = selectedAccountId != null &&
                            (pending.type != TransactionType.TRANSFER || selectedToAccountId != null),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pending_approve_${pending.id}"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = Strings.approveAndAdd(language),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = Strings.approveAndAdd(language),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectorPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
