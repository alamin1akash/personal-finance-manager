package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.FilterListOff
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Account
import com.example.data.model.Category
import com.example.data.model.TransactionDetail
import com.example.data.model.TransactionType
import com.example.domain.LedgerEngine
import com.example.domain.Money
import com.example.ui.components.AppDatePickerField
import com.example.ui.components.IconHelper
import com.example.ui.components.TransactionInvoiceDialog
import com.example.ui.components.TransactionRowItem
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.util.AppLanguage
import com.example.util.CurrencyFormatter
import com.example.util.Strings
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class DateFilterPreset {
    ALL_TIME,
    TODAY,
    THIS_MONTH,
    LAST_30_DAYS,
    CUSTOM
}

@Composable
fun TransactionsScreen(
    transactionDetails: List<TransactionDetail>,
    accounts: List<Account>,
    categories: List<Category>,
    language: AppLanguage,
    onAddTransactionClick: () -> Unit,
    onDeleteTransaction: (TransactionDetail) -> Unit,
    onEditTransaction: ((TransactionDetail) -> Unit)? = null,
    pendingAutoSyncCount: Int = 0,
    onReviewInboxClick: (() -> Unit)? = null,
    onInvoicePdfSaved: ((invoiceNumber: String, pdfPath: String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isBn = language == AppLanguage.BN

    // Search and filter states
    var searchQuery by remember { mutableStateOf("") }
    var selectedTypeFilter by remember { mutableStateOf<TransactionType?>(null) } // null = All
    var selectedCategoryIdFilter by remember { mutableStateOf<Long?>(null) } // null = All
    var selectedAccountIdFilter by remember { mutableStateOf<Long?>(null) } // null = All
    var datePreset by remember { mutableStateOf(DateFilterPreset.ALL_TIME) }
    var customStartDate by remember { mutableStateOf<Long?>(null) }
    var customEndDate by remember { mutableStateOf<Long?>(null) }

    // Dialog states
    var showDateRangeDialog by remember { mutableStateOf(false) }
    var showAdvancedFilters by remember { mutableStateOf(false) }
    var transactionToDelete by remember { mutableStateOf<TransactionDetail?>(null) }
    var selectedTransactionForInvoice by remember { mutableStateOf<TransactionDetail?>(null) }

    // Compute effective date range
    val (effectiveStartDate, effectiveEndDate) = remember(datePreset, customStartDate, customEndDate) {
        when (datePreset) {
            DateFilterPreset.ALL_TIME -> Pair(null, null)
            DateFilterPreset.TODAY -> {
                val now = System.currentTimeMillis()
                Pair(getStartOfDay(now), getEndOfDay(now))
            }
            DateFilterPreset.THIS_MONTH -> {
                val cal = Calendar.getInstance()
                cal.set(Calendar.DAY_OF_MONTH, 1)
                val start = getStartOfDay(cal.timeInMillis)
                cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
                val end = getEndOfDay(cal.timeInMillis)
                Pair(start, end)
            }
            DateFilterPreset.LAST_30_DAYS -> {
                val now = System.currentTimeMillis()
                val end = getEndOfDay(now)
                val cal = Calendar.getInstance().apply {
                    timeInMillis = now
                    add(Calendar.DAY_OF_YEAR, -29)
                }
                val start = getStartOfDay(cal.timeInMillis)
                Pair(start, end)
            }
            DateFilterPreset.CUSTOM -> {
                val start = customStartDate?.let { getStartOfDay(it) }
                val end = customEndDate?.let { getEndOfDay(it) }
                Pair(start, end)
            }
        }
    }

    // Active filters count
    val activeFilterCount by remember(
        searchQuery,
        selectedTypeFilter,
        selectedCategoryIdFilter,
        selectedAccountIdFilter,
        datePreset
    ) {
        derivedStateOf {
            var count = 0
            if (searchQuery.isNotBlank()) count++
            if (selectedTypeFilter != null) count++
            if (selectedCategoryIdFilter != null) count++
            if (selectedAccountIdFilter != null) count++
            if (datePreset != DateFilterPreset.ALL_TIME) count++
            count
        }
    }

    // Filtered and sorted transactions
    val filteredTransactions by remember(
        transactionDetails,
        searchQuery,
        selectedTypeFilter,
        selectedCategoryIdFilter,
        selectedAccountIdFilter,
        effectiveStartDate,
        effectiveEndDate
    ) {
        derivedStateOf {
            transactionDetails.filter { detail ->
                // Type match
                val matchesType = selectedTypeFilter == null || detail.transaction.type == selectedTypeFilter

                // Category match
                val matchesCategory = selectedCategoryIdFilter == null || detail.transaction.categoryId == selectedCategoryIdFilter

                // Account match
                val matchesAccount = selectedAccountIdFilter == null ||
                        detail.transaction.accountId == selectedAccountIdFilter ||
                        detail.transaction.toAccountId == selectedAccountIdFilter

                // Date range match
                val txDate = detail.transaction.date
                val afterStart = effectiveStartDate == null || txDate >= effectiveStartDate
                val beforeEnd = effectiveEndDate == null || txDate <= effectiveEndDate
                val matchesDate = afterStart && beforeEnd

                // Keyword search match
                val matchesSearch = if (searchQuery.isBlank()) {
                    true
                } else {
                    val query = searchQuery.trim().lowercase()
                    val englishQuery = CurrencyFormatter.toEnglishDigits(query)

                    // Note / description match
                    val noteMatch = detail.transaction.note.lowercase().contains(query) ||
                            detail.transaction.note.lowercase().contains(englishQuery)

                    // Category name match
                    val catMatch = detail.category?.name?.lowercase()?.contains(query) == true ||
                            detail.category?.nameBn?.lowercase()?.contains(query) == true

                    // Account name match
                    val accMatch = detail.account?.name?.lowercase()?.contains(query) == true ||
                            detail.account?.nameBn?.lowercase()?.contains(query) == true ||
                            detail.toAccount?.name?.lowercase()?.contains(query) == true ||
                            detail.toAccount?.nameBn?.lowercase()?.contains(query) == true

                    // Amount match (supports both English and Bengali numerals)
                    val amountRaw = detail.transaction.amount.toString()
                    val amountInt = detail.transaction.amount.toLong().toString()
                    val amountMatch = amountRaw.contains(englishQuery) ||
                            amountInt.contains(englishQuery) ||
                            CurrencyFormatter.format(detail.transaction.amount, false).lowercase().contains(query) ||
                            CurrencyFormatter.format(detail.transaction.amount, true).lowercase().contains(query)

                    noteMatch || catMatch || accMatch || amountMatch
                }

                matchesType && matchesCategory && matchesAccount && matchesDate && matchesSearch
            }
        }
    }

    // Grouping by Date formatted string
    val groupedTransactions by remember(filteredTransactions, isBn) {
        derivedStateOf {
            val dateKeyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            filteredTransactions.groupBy { detail ->
                dateKeyFormat.format(Date(detail.transaction.date))
            }
        }
    }

    // Reset all filters function
    val resetAllFilters = {
        searchQuery = ""
        selectedTypeFilter = null
        selectedCategoryIdFilter = null
        selectedAccountIdFilter = null
        datePreset = DateFilterPreset.ALL_TIME
        customStartDate = null
        customEndDate = null
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddTransactionClick,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("fab_add_transaction")
            ) {
                Icon(Icons.Default.Add, contentDescription = Strings.addExpense(language))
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

            // 0. Review Inbox quick banner when alerts are pending or shortcut available
            if (onReviewInboxClick != null && pendingAutoSyncCount > 0) {
                Surface(
                    onClick = onReviewInboxClick,
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .testTag("transactions_review_inbox_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = Strings.pendingBannerTitle(pendingAutoSyncCount, language),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = Strings.reviewInbox(language),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // 1. Search Bar with Clear Button
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = Strings.searchTransactions(language),
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.testTag("clear_search_button")
                        ) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear Search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("transaction_search_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            val advancedFilterCount = (if (selectedCategoryIdFilter != null) 1 else 0) +
                (if (selectedAccountIdFilter != null) 1 else 0)

            // 2. Primary Filter Bar (Filters toggle + Type + Date Range)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = showAdvancedFilters || advancedFilterCount > 0,
                    onClick = { showAdvancedFilters = !showAdvancedFilters },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.FilterAlt,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        val suffix = if (advancedFilterCount > 0) " ($advancedFilterCount)" else ""
                        Text((if (isBn) "ফিল্টার" else "Filters") + suffix)
                    },
                    modifier = Modifier.testTag("toggle_advanced_filters_chip")
                )

                // Type: All
                FilterChip(
                    selected = selectedTypeFilter == null,
                    onClick = { selectedTypeFilter = null },
                    label = { Text(Strings.all(language)) },
                    modifier = Modifier.testTag("filter_type_all")
                )

                // Type: Income
                FilterChip(
                    selected = selectedTypeFilter == TransactionType.INCOME,
                    onClick = {
                        selectedTypeFilter = if (selectedTypeFilter == TransactionType.INCOME) null else TransactionType.INCOME
                    },
                    label = { Text(Strings.income(language)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = IncomeGreen.copy(alpha = 0.2f),
                        selectedLabelColor = IncomeGreen
                    ),
                    modifier = Modifier.testTag("filter_type_income")
                )

                // Type: Expense
                FilterChip(
                    selected = selectedTypeFilter == TransactionType.EXPENSE,
                    onClick = {
                        selectedTypeFilter = if (selectedTypeFilter == TransactionType.EXPENSE) null else TransactionType.EXPENSE
                    },
                    label = { Text(Strings.expense(language)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ExpenseRed.copy(alpha = 0.2f),
                        selectedLabelColor = ExpenseRed
                    ),
                    modifier = Modifier.testTag("filter_type_expense")
                )

                // Type: Transfer
                FilterChip(
                    selected = selectedTypeFilter == TransactionType.TRANSFER,
                    onClick = {
                        selectedTypeFilter = if (selectedTypeFilter == TransactionType.TRANSFER) null else TransactionType.TRANSFER
                    },
                    label = { Text(Strings.transfer(language)) },
                    modifier = Modifier.testTag("filter_type_transfer")
                )

                // Date Range Chip with Dialog trigger
                val dateChipLabel = when (datePreset) {
                    DateFilterPreset.ALL_TIME -> Strings.dateRange(language)
                    DateFilterPreset.TODAY -> Strings.today(language)
                    DateFilterPreset.THIS_MONTH -> Strings.thisMonth(language)
                    DateFilterPreset.LAST_30_DAYS -> Strings.last30Days(language)
                    DateFilterPreset.CUSTOM -> {
                        val s = customStartDate?.let { CurrencyFormatter.formatDateDMY(it, isBn) } ?: "?"
                        val e = customEndDate?.let { CurrencyFormatter.formatDateDMY(it, isBn) } ?: "?"
                        "$s - $e"
                    }
                }

                FilterChip(
                    selected = datePreset != DateFilterPreset.ALL_TIME,
                    onClick = { showDateRangeDialog = true },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.DateRange,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(dateChipLabel) },
                    modifier = Modifier.testTag("filter_date_range_chip")
                )
            }

            // 3. Collapsible Advanced Filters Card (Category & Account)
            val filteredCategories = remember(categories, selectedTypeFilter) {
                when (selectedTypeFilter) {
                    TransactionType.INCOME -> categories.filter { it.type == com.example.data.model.CategoryType.INCOME }
                    TransactionType.EXPENSE -> categories.filter { it.type == com.example.data.model.CategoryType.EXPENSE }
                    else -> categories
                }
            }

            AnimatedVisibility(visible = showAdvancedFilters || advancedFilterCount > 0) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (isBn) "ক্যাটাগরি" else "Category",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = selectedCategoryIdFilter == null,
                                onClick = { selectedCategoryIdFilter = null },
                                label = { Text(Strings.allCategories(language)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Category,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier.testTag("filter_category_all")
                            )

                            filteredCategories.forEach { cat ->
                                val isCatSelected = selectedCategoryIdFilter == cat.id
                                FilterChip(
                                    selected = isCatSelected,
                                    onClick = {
                                        selectedCategoryIdFilter = if (isCatSelected) null else cat.id
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = IconHelper.getIcon(cat.iconName),
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text(if (isBn) cat.nameBn else cat.name) },
                                    modifier = Modifier.testTag("filter_category_${cat.id}")
                                )
                            }
                        }

                        Text(
                            text = if (isBn) "অ্যাকাউন্ট" else "Account",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = selectedAccountIdFilter == null,
                                onClick = { selectedAccountIdFilter = null },
                                label = { Text(Strings.allAccounts(language)) },
                                modifier = Modifier.testTag("filter_account_all")
                            )

                            accounts.forEach { acc ->
                                val isAccSelected = selectedAccountIdFilter == acc.id
                                FilterChip(
                                    selected = isAccSelected,
                                    onClick = {
                                        selectedAccountIdFilter = if (isAccSelected) null else acc.id
                                    },
                                    label = { Text(if (isBn) acc.nameBn else acc.name) },
                                    modifier = Modifier.testTag("filter_account_${acc.id}")
                                )
                            }
                        }
                    }
                }
            }

            // Active filters bar (if any active)
            AnimatedVisibility(visible = activeFilterCount > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = Strings.activeFilters(activeFilterCount, language),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    TextButton(
                        onClick = resetAllFilters,
                        modifier = Modifier.testTag("clear_all_filters_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = Strings.clearFilters(language),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 5. Transactions grouped list or Empty State
            if (filteredTransactions.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 60.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (activeFilterCount > 0) {
                        // Filter yielded 0 results
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FilterListOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = Strings.noMatchingTransactions(language),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = Strings.noMatchingTransactionsHint(language),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            OutlinedButton(
                                onClick = resetAllFilters,
                                modifier = Modifier.testTag("empty_state_clear_filters_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(Strings.clearFilters(language))
                            }
                        }
                    } else {
                        // Truly empty database
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = Strings.noTransactions(language),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (isBn) "লেনদেন যুক্ত করতে নিচের + বোতাম চাপুন" else "Record your first income, expense, or transfer",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = onAddTransactionClick,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("transactions_empty_add_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isBn) "লেনদেন যোগ করুন" else "Add Transaction")
                            }
                        }
                    }
                }
            } else {
                val filteredTotals = remember(filteredTransactions) {
                    LedgerEngine.calculatePeriodTotalsPoysha(filteredTransactions.map { it.transaction })
                }
                val filteredNet = Money.fromPoysha(filteredTotals.netSavingsPoysha)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .testTag("transactions_filtered_summary_strip")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isBn) {
                                "${CurrencyFormatter.toBengaliDigits(filteredTransactions.size.toString())}টি লেনদেন"
                            } else {
                                "${filteredTransactions.size} items"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "+${CurrencyFormatter.formatCompact(Money.fromPoysha(filteredTotals.incomePoysha), isBn)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = IncomeGreen,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "-${CurrencyFormatter.formatCompact(Money.fromPoysha(filteredTotals.expensePoysha), isBn)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = ExpenseRed,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${if (filteredNet >= 0) "+" else ""}${CurrencyFormatter.formatCompact(filteredNet, isBn)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (filteredNet >= 0) MaterialTheme.colorScheme.primary else ExpenseRed,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("transactions_list"),
                    contentPadding = PaddingValues(bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    groupedTransactions.forEach { (_, details) ->
                        val firstTimestamp = details.firstOrNull()?.transaction?.date ?: System.currentTimeMillis()
                        val headerLabel = CurrencyFormatter.formatDate(firstTimestamp, isBn)

                        // Calculate day total in exact poysha (excludes transfers & loan principal)
                        val dayTotals = LedgerEngine.calculatePeriodTotalsPoysha(details.map { it.transaction })
                        val dayIncome = Money.fromPoysha(dayTotals.incomePoysha)
                        val dayExpense = Money.fromPoysha(dayTotals.expensePoysha)

                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = headerLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )

                                Row {
                                    if (dayIncome > 0) {
                                        Text(
                                            text = "+${CurrencyFormatter.formatCompact(dayIncome, isBn)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = IncomeGreen,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (dayIncome > 0 && dayExpense > 0) {
                                        Text("  ", style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (dayExpense > 0) {
                                        Text(
                                            text = "-${CurrencyFormatter.formatCompact(dayExpense, isBn)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ExpenseRed,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        items(details, key = { it.transaction.id }) { detail ->
                            TransactionRowItem(
                                detail = detail,
                                language = language,
                                onClick = { selectedTransactionForInvoice = detail },
                                onDelete = { transactionToDelete = detail }
                            )
                        }
                    }
                }
            }
        }
    }

    // Date Range Selection Dialog
    if (showDateRangeDialog) {
        var tempPreset by remember { mutableStateOf(datePreset) }
        var tempStartDate by remember {
            mutableStateOf(customStartDate ?: (effectiveStartDate ?: System.currentTimeMillis()))
        }
        var tempEndDate by remember {
            mutableStateOf(customEndDate ?: (effectiveEndDate ?: System.currentTimeMillis()))
        }
        var validationError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showDateRangeDialog = false },
            title = {
                Text(
                    text = Strings.selectDateRange(language),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Quick Preset Buttons
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = tempPreset == DateFilterPreset.ALL_TIME,
                            onClick = {
                                tempPreset = DateFilterPreset.ALL_TIME
                                validationError = null
                            },
                            label = { Text(Strings.allTime(language)) },
                            modifier = Modifier.testTag("date_preset_all")
                        )
                        FilterChip(
                            selected = tempPreset == DateFilterPreset.TODAY,
                            onClick = {
                                tempPreset = DateFilterPreset.TODAY
                                validationError = null
                            },
                            label = { Text(Strings.today(language)) },
                            modifier = Modifier.testTag("date_preset_today")
                        )
                        FilterChip(
                            selected = tempPreset == DateFilterPreset.THIS_MONTH,
                            onClick = {
                                tempPreset = DateFilterPreset.THIS_MONTH
                                validationError = null
                            },
                            label = { Text(Strings.thisMonth(language)) },
                            modifier = Modifier.testTag("date_preset_this_month")
                        )
                        FilterChip(
                            selected = tempPreset == DateFilterPreset.LAST_30_DAYS,
                            onClick = {
                                tempPreset = DateFilterPreset.LAST_30_DAYS
                                validationError = null
                            },
                            label = { Text(Strings.last30Days(language)) },
                            modifier = Modifier.testTag("date_preset_last_30_days")
                        )
                        FilterChip(
                            selected = tempPreset == DateFilterPreset.CUSTOM,
                            onClick = {
                                tempPreset = DateFilterPreset.CUSTOM
                                validationError = null
                            },
                            label = { Text(Strings.customRange(language)) },
                            modifier = Modifier.testTag("date_preset_custom")
                        )
                    }

                    // Custom Date Pickers (visible if CUSTOM is selected)
                    if (tempPreset == DateFilterPreset.CUSTOM) {
                        Spacer(modifier = Modifier.height(4.dp))

                        AppDatePickerField(
                            selectedDate = tempStartDate,
                            onDateSelected = {
                                tempStartDate = it
                                if (tempEndDate < it) {
                                    validationError = Strings.invalidDateRange(language)
                                } else {
                                    validationError = null
                                }
                            },
                            language = language,
                            label = Strings.startDate(language),
                            testTag = "custom_start_date_field"
                        )

                        AppDatePickerField(
                            selectedDate = tempEndDate,
                            onDateSelected = {
                                tempEndDate = it
                                if (it < tempStartDate) {
                                    validationError = Strings.invalidDateRange(language)
                                } else {
                                    validationError = null
                                }
                            },
                            language = language,
                            label = Strings.endDate(language),
                            isError = validationError != null,
                            errorMessage = validationError,
                            testTag = "custom_end_date_field"
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (tempPreset == DateFilterPreset.CUSTOM && tempEndDate < tempStartDate) {
                            validationError = Strings.invalidDateRange(language)
                            return@Button
                        }
                        datePreset = tempPreset
                        if (tempPreset == DateFilterPreset.CUSTOM) {
                            customStartDate = tempStartDate
                            customEndDate = tempEndDate
                        } else {
                            customStartDate = null
                            customEndDate = null
                        }
                        showDateRangeDialog = false
                    },
                    modifier = Modifier.testTag("apply_date_filter_button")
                ) {
                    Text(Strings.apply(language))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        datePreset = DateFilterPreset.ALL_TIME
                        customStartDate = null
                        customEndDate = null
                        showDateRangeDialog = false
                    },
                    modifier = Modifier.testTag("clear_date_filter_button")
                ) {
                    Text(Strings.clear(language))
                }
            }
        )
    }

    // Delete Confirmation Dialog
    if (transactionToDelete != null) {
        AlertDialog(
            onDismissRequest = { transactionToDelete = null },
            title = { Text(Strings.delete(language)) },
            text = {
                Text(
                    if (isBn)
                        "আপনি কি এই লেনদেনটি মুছে ফেলতে চান?"
                    else
                        "Are you sure you want to delete this transaction?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        transactionToDelete?.let { onDeleteTransaction(it) }
                        transactionToDelete = null
                    }
                ) {
                    Text(Strings.delete(language), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { transactionToDelete = null }) {
                    Text(Strings.cancel(language))
                }
            }
        )
    }

    // Transaction Invoice Dialog
    selectedTransactionForInvoice?.let { detail ->
        TransactionInvoiceDialog(
            detail = detail,
            language = language,
            onDismiss = { selectedTransactionForInvoice = null },
            onEdit = onEditTransaction?.let { editCallback ->
                { editCallback(detail) }
            },
            onInvoicePdfSaved = onInvoicePdfSaved
        )
    }
}

private fun getStartOfDay(timestamp: Long): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = timestamp
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
}

private fun getEndOfDay(timestamp: Long): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = timestamp
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }
    return cal.timeInMillis
}
