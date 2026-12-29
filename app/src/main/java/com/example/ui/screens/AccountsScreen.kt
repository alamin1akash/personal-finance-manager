package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.domain.Money
import com.example.ui.components.AccountItemCard
import com.example.ui.components.NetBalanceHeroCard
import com.example.ui.theme.TransferBlue
import com.example.util.AppLanguage
import com.example.util.Strings

@Composable
fun AccountsScreen(
    accounts: List<Account>,
    accountBalances: Map<Long, Double>,
    totalBalance: Double,
    language: AppLanguage,
    onAddAccountClick: () -> Unit,
    onTransferClick: () -> Unit,
    onAccountClick: (Account) -> Unit,
    modifier: Modifier = Modifier
) {
    val isBn = language == AppLanguage.BN

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            NetBalanceHeroCard(
                balance = totalBalance,
                accountCount = accounts.size,
                language = language
            )
        }

        // Action Buttons Row (Transfer + Add Account)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onTransferClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("accounts_transfer_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = TransferBlue),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.SwapHoriz, contentDescription = null)
                    Spacer(modifier = Modifier.height(0.dp))
                    Text(
                        text = " " + Strings.transfer(language),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                OutlinedButton(
                    onClick = onAddAccountClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("accounts_add_account_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null)
                    Text(
                        text = " " + Strings.addAccount(language),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }

        // Category-wise combined balance summary (exact poysha)
        if (accounts.isNotEmpty()) {
            item {
                val categoryTotals = remember(accounts, accountBalances) {
                    AccountType.entries.mapNotNull { type ->
                        val matching = accounts.filter { it.type == type }
                        if (matching.isEmpty()) null
                        else {
                            val totalPoysha = matching.fold(0L) { acc, wallet ->
                                Money.add(acc, Money.toPoysha(accountBalances[wallet.id] ?: 0.0))
                            }
                            Triple(type, matching.size, totalPoysha)
                        }
                    }
                }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("category_combined_balance_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (isBn) "ক্যাটাগরি-ভিত্তিক মোট ব্যালেন্স" else "Combined Balance by Category",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        categoryTotals.forEachIndexed { idx, (type, count, totalPoysha) ->
                            val typeLabel = when (type) {
                                AccountType.CASH -> if (isBn) "ক্যাশ" else "Cash"
                                AccountType.BANK -> if (isBn) "ব্যাংক" else "Bank"
                                AccountType.BKASH -> "bKash"
                                AccountType.NAGAD -> "Nagad"
                                AccountType.OTHER -> if (isBn) "অন্যান্য" else "Other"
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$typeLabel ($count)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = Money.formatPoysha(totalPoysha, isBn),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (idx < categoryTotals.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = if (isBn) "আপনার সমস্ত অ্যাকাউন্ট ও ওয়ালেট" else "All Accounts & Wallets",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        items(accounts) { account ->
            val balance = accountBalances[account.id] ?: 0.0
            AccountItemCard(
                account = account,
                balance = balance,
                language = language,
                onClick = { onAccountClick(account) },
                onEditClick = { onAccountClick(account) }
            )
        }
    }
}
