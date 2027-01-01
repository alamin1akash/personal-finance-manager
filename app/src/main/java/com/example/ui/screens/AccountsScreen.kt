package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CurrencyBitcoin
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Account
import com.example.data.model.Transaction
import com.example.domain.Money
import com.example.ui.components.AccountItemCard
import com.example.ui.components.NetBalanceHeroCard
import com.example.ui.components.WalletCategory
import com.example.ui.components.WalletCategorySummary
import com.example.ui.components.WalletHierarchyHelper
import com.example.ui.theme.BankBlue
import com.example.ui.theme.BKashPink
import com.example.ui.theme.CashGreen
import com.example.ui.theme.CryptoGold
import com.example.ui.theme.TransferBlue
import com.example.util.AppLanguage
import com.example.util.CurrencyFormatter
import com.example.util.Strings

@Composable
fun AccountsScreen(
    accounts: List<Account>,
    accountBalances: Map<Long, Double>,
    totalBalance: Double,
    allTransactions: List<Transaction> = emptyList(),
    language: AppLanguage,
    onAddAccountClick: () -> Unit,
    onTransferClick: () -> Unit,
    onAccountClick: (Account) -> Unit,
    hideBalances: Boolean = false,
    onToggleHideBalances: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isBn = language == AppLanguage.BN
    val overview = remember(accounts, accountBalances, allTransactions) {
        WalletHierarchyHelper.buildOverview(accounts, accountBalances, allTransactions)
    }

    // Track expanded/collapsed category sections (default all expanded)
    val expandedState = remember {
        mutableStateMapOf(
            WalletCategory.CASH to true,
            WalletCategory.BANK to true,
            WalletCategory.MFS to true,
            WalletCategory.CRYPTO to true
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Hero Total Balance Card
        item {
            NetBalanceHeroCard(
                balance = totalBalance,
                accountCount = accounts.size,
                language = language,
                hideBalance = hideBalances,
                onToggleHideBalance = onToggleHideBalances
            )
        }

        // 2. Primary Action Buttons (Transfer + Add Account)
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
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(imageVector = Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = Strings.transfer(language),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onAddAccountClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("accounts_add_account_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = Strings.addAccount(language),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 3. Compact 2x2 Combined Balance Overview (tap any tile to toggle its section)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("category_combined_balance_card"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (isBn) "ক্যাটাগরি সারসংক্ষেপ" else "Quick Overview",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    overview.categories.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { summary ->
                                val (accent, icon) = categoryStyle(summary.category)
                                val currentlyExpanded = expandedState[summary.category] ?: true
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(accent.copy(alpha = 0.08f))
                                        .clickable {
                                            expandedState[summary.category] = !currentlyExpanded
                                        }
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(accent.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${WalletHierarchyHelper.categoryLabel(summary.category, isBn)} (${summary.accounts.size})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (hideBalances) "৳ ••••" else Money.formatPoysha(summary.totalPoysha, isBn),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            if (rowItems.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Section Label above accordion list
        item {
            Text(
                text = if (isBn) "ক্যাটাগরি অনুযায়ী ওয়ালেট" else "Wallets by Category",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }

        // 4. Hierarchical Expandable Wallet Categories
        items(overview.categories, key = { it.category.name }) { catSummary ->
            val isExpanded = expandedState[catSummary.category] ?: true
            WalletCategorySection(
                summary = catSummary,
                accountBalances = accountBalances,
                isBn = isBn,
                language = language,
                hideBalances = hideBalances,
                isExpanded = isExpanded,
                onToggleExpand = {
                    expandedState[catSummary.category] = !isExpanded
                },
                onAccountClick = onAccountClick,
                onAddAccountClick = onAddAccountClick
            )
        }
    }
}

@Composable
private fun WalletCategorySection(
    summary: WalletCategorySummary,
    accountBalances: Map<Long, Double>,
    isBn: Boolean,
    language: AppLanguage,
    hideBalances: Boolean,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onAccountClick: (Account) -> Unit,
    onAddAccountClick: () -> Unit
) {
    val (accent, icon) = categoryStyle(summary.category)
    val categoryTitle = WalletHierarchyHelper.categoryLabel(summary.category, isBn)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wallet_category_${summary.category.name.lowercase()}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Section Header Row
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpand),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = categoryTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val countLabel = if (isBn) {
                            "${CurrencyFormatter.toBengaliDigits(summary.accounts.size.toString())}টি অ্যাকাউন্ট"
                        } else {
                            "${summary.accounts.size} ${if (summary.accounts.size == 1) "account" else "accounts"}"
                        }
                        val subText = if (summary.category == WalletCategory.CRYPTO && summary.lastUpdatedAt != null) {
                            val dateStr = CurrencyFormatter.formatDate(summary.lastUpdatedAt, isBn)
                            "$countLabel • ${if (isBn) "আপডেট: $dateStr" else "Updated $dateStr"}"
                        } else {
                            countLabel
                        }
                        Text(
                            text = subText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (hideBalances) "৳ ••••" else Money.formatPoysha(summary.totalPoysha, isBn),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (isExpanded) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = isExpanded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            if (summary.providers.isEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onAddAccountClick),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    val hint = when (summary.category) {
                        WalletCategory.CASH -> if (isBn) "ক্যাশ ওয়ালেট যোগ করতে ট্যাপ করুন" else "Tap to add a Cash wallet"
                        WalletCategory.BANK -> if (isBn) "Eastern, Pubali, NRBC বা City ব্যাংক যোগ করুন" else "Add Eastern, Pubali, NRBC, City or custom bank"
                        WalletCategory.MFS -> if (isBn) "bKash, Nagad বা Rocket যোগ করুন" else "Add bKash, Nagad, Rocket or custom MFS"
                        WalletCategory.CRYPTO -> if (isBn) "Binance, Bybit বা কাস্টম ক্রিপ্টো ওয়ালেট যোগ করুন" else "Add Binance, Bybit or custom crypto wallet"
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = hint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = Strings.addAccount(language),
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    summary.providers.forEach { provider ->
                        // Show provider subtotal row when multiple accounts belong to the same provider
                        if (provider.accounts.size > 1) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${if (isBn) provider.displayNameBn else provider.displayName} (${provider.accounts.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accent
                                )
                                Text(
                                    text = if (hideBalances) "৳ ••••" else Money.formatPoysha(provider.totalPoysha, isBn),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        provider.accounts.forEach { account ->
                            val bal = accountBalances[account.id] ?: 0.0
                            val subtitle = if (summary.category == WalletCategory.CASH) null
                            else if (isBn) provider.displayNameBn else provider.displayName
                            AccountItemCard(
                                account = account,
                                balance = bal,
                                language = language,
                                hideBalance = hideBalances,
                                subtitleOverride = subtitle,
                                onClick = { onAccountClick(account) },
                                onEditClick = { onAccountClick(account) }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun categoryStyle(category: WalletCategory): Pair<Color, ImageVector> = when (category) {
    WalletCategory.CASH -> CashGreen to Icons.Default.Payments
    WalletCategory.BANK -> BankBlue to Icons.Default.AccountBalance
    WalletCategory.MFS -> BKashPink to Icons.Default.PhoneAndroid
    WalletCategory.CRYPTO -> CryptoGold to Icons.Default.CurrencyBitcoin
}
