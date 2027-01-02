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
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CurrencyBitcoin
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.TransferBlue
import com.example.util.AppLanguage
import com.example.util.CurrencyFormatter

@Composable
fun AccountsScreen(
    accounts: List<Account>,
    accountBalances: Map<Long, Double>,
    totalBalance: Double,
    allTransactions: List<Transaction> = emptyList(),
    language: AppLanguage,
    onSendClick: () -> Unit,
    onReceiveClick: () -> Unit,
    onAccountClick: (Account) -> Unit,
    hideBalances: Boolean = false,
    onToggleHideBalances: (() -> Unit)? = null,
    selectedCategoryFilter: WalletCategory? = null,
    onSelectCategoryFilter: (WalletCategory?) -> Unit = {},
    pendingP2pRequestsCount: Int = 0,
    onOpenP2pRequests: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isBn = language == AppLanguage.BN
    val overview = remember(accounts, accountBalances, allTransactions) {
        WalletHierarchyHelper.buildOverview(accounts, accountBalances, allTransactions)
    }
    val visibleCategories = remember(overview, selectedCategoryFilter) {
        if (selectedCategoryFilter == null) overview.categories
        else overview.categories.filter { it.category == selectedCategoryFilter }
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
    LaunchedEffect(selectedCategoryFilter) {
        if (selectedCategoryFilter != null) {
            expandedState[selectedCategoryFilter] = true
        }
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

        // 2. Primary Action Buttons (Send + Receive; Add Wallet lives in Settings → Manage Wallets)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onSendClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("accounts_send_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = TransferBlue),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isBn) "সেন্ড" else "Send",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                Button(
                    onClick = onReceiveClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("accounts_receive_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = IncomeGreen),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.CallReceived,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isBn) "রিসিভ" else "Receive",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (onOpenP2pRequests != null) {
            item {
                OutlinedButton(
                    onClick = onOpenP2pRequests,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("accounts_p2p_requests_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.QrCode2,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isBn) "UID / QR পেমেন্ট রিকোয়েস্ট" else "UID / QR Payment Requests",
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (pendingP2pRequestsCount > 0) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Badge {
                            Text(pendingP2pRequestsCount.toString())
                        }
                    }
                }
            }
        }

        // 3. Compact 2x2 Combined Balance Overview (tap any tile to filter strictly to that category)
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isBn) "ক্যাটাগরি সারসংক্ষেপ" else "Quick Overview",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (selectedCategoryFilter != null) {
                            TextButton(
                                onClick = { onSelectCategoryFilter(null) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("accounts_clear_category_filter")
                            ) {
                                Text(if (isBn) "সব দেখুন" else "Show All")
                            }
                        }
                    }
                    overview.categories.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { summary ->
                                val (accent, icon) = categoryStyle(summary.category)
                                val isSelected = selectedCategoryFilter == summary.category
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(accent.copy(alpha = if (isSelected) 0.18f else 0.08f))
                                        .clickable {
                                            val next = if (isSelected) null else summary.category
                                            onSelectCategoryFilter(next)
                                            expandedState[summary.category] = true
                                        }
                                        .padding(horizontal = 10.dp, vertical = 10.dp)
                                        .testTag("accounts_overview_${summary.category.name.lowercase()}"),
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
                                            color = if (isSelected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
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

        // Category Filter Chips (All / Cash / Bank / MFS / Crypto)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCategoryFilter == null,
                    onClick = { onSelectCategoryFilter(null) },
                    label = { Text(if (isBn) "সব" else "All") },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("accounts_filter_all")
                )
                WalletCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategoryFilter == cat,
                        onClick = {
                            onSelectCategoryFilter(if (selectedCategoryFilter == cat) null else cat)
                            expandedState[cat] = true
                        },
                        label = {
                            Text(
                                text = when (cat) {
                                    WalletCategory.CASH -> if (isBn) "ক্যাশ" else "Cash"
                                    WalletCategory.BANK -> if (isBn) "ব্যাংক" else "Bank"
                                    WalletCategory.MFS -> "MFS"
                                    WalletCategory.CRYPTO -> if (isBn) "ক্রিপ্টো" else "Crypto"
                                },
                                maxLines = 1
                            )
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("accounts_filter_${cat.name.lowercase()}")
                    )
                }
            }
        }

        // Section Label above accordion list
        item {
            Text(
                text = if (selectedCategoryFilter == null) {
                    if (isBn) "ক্যাটাগরি অনুযায়ী ওয়ালেট" else "Wallets by Category"
                } else {
                    WalletHierarchyHelper.categoryLabel(selectedCategoryFilter, isBn)
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }

        // 4. Hierarchical Expandable Wallet Categories (strictly filtered when a category is selected)
        items(visibleCategories, key = { it.category.name }) { catSummary ->
            val isExpanded = if (selectedCategoryFilter != null) true else (expandedState[catSummary.category] ?: true)
            WalletCategorySection(
                summary = catSummary,
                accountBalances = accountBalances,
                isBn = isBn,
                language = language,
                hideBalances = hideBalances,
                isExpanded = isExpanded,
                onToggleExpand = {
                    if (selectedCategoryFilter == null) {
                        expandedState[catSummary.category] = !isExpanded
                    }
                },
                onAccountClick = onAccountClick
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
    onAccountClick: (Account) -> Unit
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
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    val hint = if (isBn) {
                        "এই ক্যাটাগরিতে কোনো ওয়ালেট নেই। সেটিংস → ওয়ালেট ব্যবস্থাপনা থেকে যোগ করুন।"
                    } else {
                        "No wallets in this category yet. Add one from Settings → Manage Wallets."
                    }
                    Text(
                        text = hint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    )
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
                            val maskedAcc = WalletHierarchyHelper.maskAccountNumber(account.last4Digits)
                            val subtitle = when (summary.category) {
                                WalletCategory.CASH -> null
                                WalletCategory.BANK -> maskedAcc.ifEmpty {
                                    if (isBn) "ব্যাংক হিসাব" else "Bank Account"
                                }
                                else -> if (isBn) provider.displayNameBn else provider.displayName
                            }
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
