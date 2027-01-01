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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Account
import com.example.data.model.Category
import com.example.data.model.CategoryType
import com.example.data.model.Transaction
import com.example.data.model.TransactionDetail
import com.example.data.model.TransactionType
import com.example.ui.MonthlySummary
import com.example.ui.components.AppDatePickerField
import com.example.ui.components.IconHelper
import com.example.ui.components.LocalSuccessToast
import com.example.ui.components.MonthlyIncomeExpenseRow
import com.example.ui.components.SmartIconButton
import com.example.ui.components.TransactionInvoiceDialog
import com.example.ui.components.TransactionRowItem
import com.example.ui.components.smartBounceClick
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.TransferBlue
import com.example.domain.LedgerEngine
import com.example.domain.Money
import com.example.util.AppLanguage
import com.example.util.CurrencyFormatter
import com.example.util.ReportExporter
import com.example.util.Strings
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class ReportPeriod {
    DAILY,
    WEEKLY,
    MONTHLY,
    YEARLY,
    CUSTOM
}

@Composable
fun ReportsScreen(
    monthlySummary: MonthlySummary,
    transactions: List<Transaction>,
    categories: List<Category>,
    accounts: List<Account>,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val toast = LocalSuccessToast.current
    val isBn = language == AppLanguage.BN

    val categoriesMap = remember(categories) { categories.associateBy { it.id } }
    val accountsMap = remember(accounts) { accounts.associateBy { it.id } }

    // 1. Period State
    var selectedPeriod by remember { mutableStateOf(ReportPeriod.MONTHLY) }
    var periodOffset by remember { mutableStateOf(0) } // 0 = current, -1 = previous, etc.
    var customStartDate by remember { mutableStateOf<Long?>(null) }
    var customEndDate by remember { mutableStateOf<Long?>(null) }
    var showCustomDateDialog by remember { mutableStateOf(false) }

    // 2. Search Query
    var searchQuery by remember { mutableStateOf("") }

    // 3. Single-Select Income vs Expense Filter (Mutual Exclusive)
    // null = show both, INCOME = show only Income, EXPENSE = show only Expense
    var selectedTypeFilter by remember { mutableStateOf<TransactionType?>(null) }

    // Invoice selection
    var selectedDetailForInvoice by remember { mutableStateOf<TransactionDetail?>(null) }

    // Compute effective date range and period title
    val (effectiveRange, periodTitle) = remember(selectedPeriod, periodOffset, customStartDate, customEndDate, isBn) {
        val cal = Calendar.getInstance()
        when (selectedPeriod) {
            ReportPeriod.DAILY -> {
                cal.add(Calendar.DAY_OF_YEAR, periodOffset)
                val start = getStartOfDay(cal.timeInMillis)
                val end = getEndOfDay(cal.timeInMillis)
                val title = CurrencyFormatter.formatDateDMY(start, isBn)
                Pair(Pair(start, end), if (isBn) "তারিখ: $title" else "Day: $title")
            }
            ReportPeriod.MONTHLY -> {
                cal.add(Calendar.MONTH, periodOffset)
                cal.set(Calendar.DAY_OF_MONTH, 1)
                val start = getStartOfDay(cal.timeInMillis)
                cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
                val end = getEndOfDay(cal.timeInMillis)

                val sdfMonth = SimpleDateFormat("yyyy-MM", Locale.US)
                val title = CurrencyFormatter.formatMonthYear(sdfMonth.format(Date(start)), isBn)
                Pair(Pair(start, end), title)
            }
            ReportPeriod.WEEKLY -> {
                cal.add(Calendar.WEEK_OF_YEAR, periodOffset)
                cal.set(Calendar.DAY_OF_WEEK, cal.firstDayOfWeek)
                val start = getStartOfDay(cal.timeInMillis)
                cal.add(Calendar.DAY_OF_WEEK, 6)
                val end = getEndOfDay(cal.timeInMillis)

                val sStr = CurrencyFormatter.formatDateDMY(start, isBn)
                val eStr = CurrencyFormatter.formatDateDMY(end, isBn)
                val title = if (isBn) "সপ্তাহ: $sStr - $eStr" else "Week: $sStr - $eStr"
                Pair(Pair(start, end), title)
            }
            ReportPeriod.YEARLY -> {
                cal.add(Calendar.YEAR, periodOffset)
                val yr = cal.get(Calendar.YEAR)
                cal.set(Calendar.DAY_OF_YEAR, 1)
                val start = getStartOfDay(cal.timeInMillis)
                cal.set(Calendar.DAY_OF_YEAR, cal.getActualMaximum(Calendar.DAY_OF_YEAR))
                val end = getEndOfDay(cal.timeInMillis)

                val title = if (isBn) "${CurrencyFormatter.toBengaliDigits(yr.toString())} সাল" else "Year $yr"
                Pair(Pair(start, end), title)
            }
            ReportPeriod.CUSTOM -> {
                val s = customStartDate ?: (System.currentTimeMillis() - 30L * 24 * 3600 * 1000)
                val e = customEndDate ?: System.currentTimeMillis()
                val start = getStartOfDay(s)
                val end = getEndOfDay(e)

                val sStr = CurrencyFormatter.formatDateDMY(start, isBn)
                val eStr = CurrencyFormatter.formatDateDMY(end, isBn)
                val title = "$sStr - $eStr"
                Pair(Pair(start, end), title)
            }
        }
    }

    // Filter transactions by Period, Search Query, and Selected Type
    val filteredTransactions by remember(
        transactions,
        effectiveRange,
        searchQuery,
        selectedTypeFilter,
        accountsMap,
        categoriesMap
    ) {
        derivedStateOf {
            val (startMs, endMs) = effectiveRange
            transactions.filter { tx ->
                // Date range check
                val inDateRange = tx.date in startMs..endMs

                // Type match
                val matchesType = selectedTypeFilter == null || tx.type == selectedTypeFilter

                // Search match
                val matchesSearch = if (searchQuery.isBlank()) {
                    true
                } else {
                    val q = searchQuery.trim().lowercase()
                    val englishQ = CurrencyFormatter.toEnglishDigits(q)
                    val noteMatch = tx.note.lowercase().contains(q) || tx.note.lowercase().contains(englishQ)
                    val cat = tx.categoryId?.let { categoriesMap[it] }
                    val catMatch = cat?.name?.lowercase()?.contains(q) == true ||
                            cat?.nameBn?.lowercase()?.contains(q) == true
                    val acc = accountsMap[tx.accountId]
                    val accMatch = acc?.name?.lowercase()?.contains(q) == true ||
                            acc?.nameBn?.lowercase()?.contains(q) == true
                    val amountMatch = tx.amount.toString().contains(englishQ) ||
                            CurrencyFormatter.format(tx.amount, false).lowercase().contains(q) ||
                            CurrencyFormatter.format(tx.amount, true).lowercase().contains(q)

                    noteMatch || catMatch || accMatch || amountMatch
                }

                inDateRange && matchesType && matchesSearch
            }
        }
    }

    // Exact integer-poysha totals for the filtered set (excludes Transfers & loan principal)
    val periodTotalsPoysha = remember(filteredTransactions) {
        LedgerEngine.calculatePeriodTotalsPoysha(filteredTransactions)
    }
    val totalIncome = Money.fromPoysha(periodTotalsPoysha.incomePoysha)
    val totalExpense = Money.fromPoysha(periodTotalsPoysha.expensePoysha)
    val netSavings = Money.fromPoysha(periodTotalsPoysha.netSavingsPoysha)

    // Account-wise summary (exact poysha)
    val accountBreakdownList = remember(filteredTransactions, accounts) {
        accounts.mapNotNull { acc ->
            var incP = 0L
            var expP = 0L
            var trfP = 0L
            for (tx in filteredTransactions) {
                if (tx.isLoanRelated) continue
                val amt = Money.toPoysha(tx.amount)
                when (tx.type) {
                    TransactionType.INCOME -> if (tx.accountId == acc.id) incP = Money.add(incP, amt)
                    TransactionType.EXPENSE -> if (tx.accountId == acc.id) expP = Money.add(expP, amt)
                    TransactionType.TRANSFER -> {
                        if (tx.accountId == acc.id || tx.toAccountId == acc.id) {
                            trfP = Money.add(trfP, amt)
                        }
                    }
                }
            }
            if (incP == 0L && expP == 0L && trfP == 0L) null
            else Triple(acc, incP to expP, trfP)
        }
    }

    // Category breakdown according to selected type (exact poysha)
    val categoryBreakdownList = remember(filteredTransactions, selectedTypeFilter) {
        val targetType = when (selectedTypeFilter) {
            TransactionType.INCOME -> TransactionType.INCOME
            else -> TransactionType.EXPENSE
        }
        val map = mutableMapOf<Long, Long>()
        for (tx in filteredTransactions) {
            if (tx.type == targetType && tx.categoryId != null && !tx.isLoanRelated) {
                map[tx.categoryId] = Money.add(map[tx.categoryId] ?: 0L, Money.toPoysha(tx.amount))
            }
        }
        map.toList().sortedByDescending { it.second }.map { it.first to Money.fromPoysha(it.second) }
    }

    val totalForBreakdown = if (selectedTypeFilter == TransactionType.INCOME) totalIncome else totalExpense

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 10.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Period Selector Chips & Period Navigation Bar
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Period Chips (Monthly, Weekly, Yearly, Custom)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = selectedPeriod == ReportPeriod.DAILY,
                        onClick = {
                            selectedPeriod = ReportPeriod.DAILY
                            periodOffset = 0
                        },
                        label = { Text(if (isBn) "দৈনিক" else "Daily") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.testTag("report_period_daily")
                    )

                    FilterChip(
                        selected = selectedPeriod == ReportPeriod.MONTHLY,
                        onClick = {
                            selectedPeriod = ReportPeriod.MONTHLY
                            periodOffset = 0
                        },
                        label = { Text(Strings.monthly(language)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )

                    FilterChip(
                        selected = selectedPeriod == ReportPeriod.WEEKLY,
                        onClick = {
                            selectedPeriod = ReportPeriod.WEEKLY
                            periodOffset = 0
                        },
                        label = { Text(Strings.weekly(language)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )

                    FilterChip(
                        selected = selectedPeriod == ReportPeriod.YEARLY,
                        onClick = {
                            selectedPeriod = ReportPeriod.YEARLY
                            periodOffset = 0
                        },
                        label = { Text(Strings.yearly(language)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )

                    FilterChip(
                        selected = selectedPeriod == ReportPeriod.CUSTOM,
                        onClick = {
                            selectedPeriod = ReportPeriod.CUSTOM
                            showCustomDateDialog = true
                        },
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text(Strings.custom(language)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Navigation Header for Period (< Title >)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (selectedPeriod != ReportPeriod.CUSTOM) {
                            SmartIconButton(
                                icon = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Previous Period",
                                onClick = { periodOffset-- },
                                iconSize = 20.dp
                            )
                        } else {
                            Spacer(modifier = Modifier.width(36.dp))
                        }

                        Text(
                            text = periodTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        if (selectedPeriod != ReportPeriod.CUSTOM) {
                            SmartIconButton(
                                icon = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Next Period",
                                onClick = { periodOffset++ },
                                iconSize = 20.dp
                            )
                        } else {
                            TextButton(onClick = { showCustomDateDialog = true }) {
                                Text(if (isBn) "পরিবর্তন" else "Change", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // 2. Real-time Search Bar for Reports
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = Strings.searchReportPlaceholder(language),
                        style = MaterialTheme.typography.bodySmall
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
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear Search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("report_search_input")
            )
        }

        // 3. Income vs Expense Single-Select Toggle (Mutual Exclusive Rule)
        // "Income and expenses jokhon jetay click korle sudu oitai show korbe 2tai show korbe na sudu jetay click korbe seta show korbe"
        item {
            MonthlyIncomeExpenseRow(
                income = totalIncome,
                expense = totalExpense,
                netSavings = netSavings,
                language = language,
                selectedType = selectedTypeFilter,
                onSelectType = { newType ->
                    selectedTypeFilter = newType
                }
            )
        }

        // 3.5 Animated Income vs Expense Comparison Chart
        item {
            com.example.ui.components.IncomeExpenseChartCard(
                income = totalIncome,
                expense = totalExpense,
                language = language,
                title = "$periodTitle • ${Strings.incomeVsExpense(language)}",
                modifier = Modifier.testTag("reports_income_expense_chart")
            )
        }

        // 4. Digital Multi-Format Export Section (PDF, JPG, Excel)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = if (isBn) "রিপোর্ট এক্সপোর্ট করুন (PDF • JPG • Excel)" else "Export Report (PDF • JPG • Excel)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isBn) "বর্তমান ফিল্টারকৃত ও সার্চকৃত তথ্য যেকোনো ফরম্যাটে ডাউনলোড করুন"
                        else "Download and share currently filtered records in your desired format",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // 1. Export PDF
                        ExportButton(
                            label = Strings.exportPdf(language),
                            icon = Icons.Default.Description,
                            color = Color(0xFFC62828), // Red
                            onClick = {
                                if (filteredTransactions.isEmpty()) {
                                    toast?.show(if (isBn) "এক্সপোর্ট করার জন্য কোনো তথ্য নেই" else "No transactions to export", isError = true)
                                } else {
                                    val res = ReportExporter.exportReportPdf(
                                        context = context,
                                        periodTitle = periodTitle,
                                        incomeTotal = totalIncome,
                                        expenseTotal = totalExpense,
                                        netSavings = netSavings,
                                        transactions = filteredTransactions,
                                        accountsMap = accountsMap,
                                        categoriesMap = categoriesMap,
                                        isBengali = isBn
                                    )
                                    toast?.show(res.message, isError = !res.success)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )

                        // 2. Export JPG (Image)
                        ExportButton(
                            label = Strings.exportJpg(language),
                            icon = Icons.Default.Image,
                            color = Color(0xFF1E88E5), // Blue
                            onClick = {
                                if (filteredTransactions.isEmpty()) {
                                    toast?.show(if (isBn) "এক্সপোর্ট করার জন্য কোনো তথ্য নেই" else "No transactions to export", isError = true)
                                } else {
                                    val res = ReportExporter.exportReportJpg(
                                        context = context,
                                        periodTitle = periodTitle,
                                        incomeTotal = totalIncome,
                                        expenseTotal = totalExpense,
                                        netSavings = netSavings,
                                        transactions = filteredTransactions,
                                        categoriesMap = categoriesMap,
                                        isBengali = isBn
                                    )
                                    toast?.show(res.message, isError = !res.success)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )

                        // 3. Export Excel (CSV)
                        ExportButton(
                            label = Strings.exportExcel(language),
                            icon = Icons.Default.TableChart,
                            color = Color(0xFF2E7D32), // Green
                            onClick = {
                                if (filteredTransactions.isEmpty()) {
                                    toast?.show(if (isBn) "এক্সপোর্ট করার জন্য কোনো তথ্য নেই" else "No transactions to export", isError = true)
                                } else {
                                    val res = ReportExporter.exportReportExcel(
                                        context = context,
                                        periodTitle = periodTitle,
                                        incomeTotal = totalIncome,
                                        expenseTotal = totalExpense,
                                        netSavings = netSavings,
                                        transactions = filteredTransactions,
                                        accountsMap = accountsMap,
                                        categoriesMap = categoriesMap,
                                        isBengali = isBn
                                    )
                                    toast?.show(res.message, isError = !res.success)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 5. Integrity Banner (Accurate Financial Accounting)
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isBn)
                            "অ্যাকাউন্টের মধ্যে ট্রান্সফার এবং ঋণের মূল পরিশোধ মোট আয় ও ব্যয়ে অন্তর্ভুক্ত নয়, যা আপনার আর্থিক হিসাবের নির্ভুলতা নিশ্চিত করে।"
                        else
                            "Transfers and loan principal repayments are strictly excluded from Total Income and Expense metrics to guarantee accurate financial tracking.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 6. Category Breakdown Section Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (selectedTypeFilter == TransactionType.INCOME)
                        (if (isBn) "আয়ের ক্যাটাগরি বিশ্লেষণ" else "Income Category Breakdown")
                    else
                        Strings.categoryBreakdown(language),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                if (selectedTypeFilter != null) {
                    TextButton(onClick = { selectedTypeFilter = null }) {
                        Text(if (isBn) "সব দেখুন" else "Reset Filter", fontSize = 12.sp)
                    }
                }
            }
        }

        // Category Breakdown Items
        if (categoryBreakdownList.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.BarChart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Text(
                            text = if (isBn) "নির্বাচিত পরিসীমায় কোনো তথ্য নেই" else "No category records found for this period",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(categoryBreakdownList) { (categoryId, amount) ->
                val category = categoriesMap[categoryId]
                val catName = category?.let { if (isBn) it.nameBn else it.name } ?: "Category"
                val catColor = try {
                    Color(android.graphics.Color.parseColor(category?.colorHex ?: "#006C4C"))
                } catch (_: Exception) {
                    MaterialTheme.colorScheme.primary
                }
                val percentage = if (totalForBreakdown > 0) ((amount / totalForBreakdown) * 100).toInt() else 0
                val progress = if (totalForBreakdown > 0) (amount / totalForBreakdown).toFloat() else 0f

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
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
                                        .background(catColor.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = IconHelper.getIcon(category?.iconName ?: "category"),
                                        contentDescription = null,
                                        tint = catColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = catName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = CurrencyFormatter.format(amount, isBn),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "$percentage%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = catColor,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }
            }
        }

        // 6.5 Account-wise Summary Breakdown
        if (accountBreakdownList.isNotEmpty()) {
            item {
                Text(
                    text = if (isBn) "অ্যাকাউন্ট-ভিত্তিক সারসংক্ষেপ" else "Account-wise Summary",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            items(accountBreakdownList, key = { "acc_${it.first.id}" }) { (acc, incExp, trfPoysha) ->
                val (incPoysha, expPoysha) = incExp
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (isBn) acc.nameBn else acc.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = (if (isBn) "আয়: " else "In: ") + Money.formatPoysha(incPoysha, isBn),
                                fontSize = 12.sp,
                                color = IncomeGreen,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = (if (isBn) "ব্যয়: " else "Out: ") + Money.formatPoysha(expPoysha, isBn),
                                fontSize = 12.sp,
                                color = ExpenseRed,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (trfPoysha > 0L) {
                                Text(
                                    text = (if (isBn) "ট্রান্সফার: " else "Trf: ") + Money.formatPoysha(trfPoysha, isBn),
                                    fontSize = 12.sp,
                                    color = TransferBlue,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        // 7. Filtered Transactions List Section Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isBn) "রিপোর্টভুক্ত লেনদেন তালিকা (${filteredTransactions.size}টি)"
                    else "Filtered Transactions (${filteredTransactions.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (filteredTransactions.isNotEmpty()) {
            items(filteredTransactions.take(20), key = { it.id }) { tx ->
                val detail = TransactionDetail(
                    transaction = tx,
                    category = tx.categoryId?.let { categoriesMap[it] },
                    account = accountsMap[tx.accountId],
                    toAccount = tx.toAccountId?.let { accountsMap[it] }
                )
                TransactionRowItem(
                    detail = detail,
                    language = language,
                    onClick = { selectedDetailForInvoice = detail }
                )
            }
        }
    }

    // Custom Date Range Dialog
    if (showCustomDateDialog) {
        var tempStart by remember { mutableStateOf(customStartDate ?: (System.currentTimeMillis() - 30L * 24 * 3600 * 1000)) }
        var tempEnd by remember { mutableStateOf(customEndDate ?: System.currentTimeMillis()) }
        var dateRangeError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showCustomDateDialog = false },
            title = { Text(Strings.customRange(language), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AppDatePickerField(
                        selectedDate = tempStart,
                        onDateSelected = {
                            tempStart = it
                            dateRangeError = if (tempEnd < it) Strings.invalidDateRange(language) else null
                        },
                        language = language,
                        label = Strings.startDate(language),
                        testTag = "report_custom_start_date"
                    )
                    AppDatePickerField(
                        selectedDate = tempEnd,
                        onDateSelected = {
                            tempEnd = it
                            dateRangeError = if (it < tempStart) Strings.invalidDateRange(language) else null
                        },
                        language = language,
                        label = Strings.endDate(language),
                        isError = dateRangeError != null,
                        errorMessage = dateRangeError,
                        testTag = "report_custom_end_date"
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (tempEnd < tempStart) {
                            dateRangeError = Strings.invalidDateRange(language)
                            return@Button
                        }
                        customStartDate = tempStart
                        customEndDate = tempEnd
                        selectedPeriod = ReportPeriod.CUSTOM
                        showCustomDateDialog = false
                    },
                    modifier = Modifier.testTag("report_apply_custom_date_button")
                ) {
                    Text(Strings.apply(language))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDateDialog = false }) {
                    Text(Strings.cancel(language))
                }
            }
        )
    }

    // Invoice View when tapping transaction
    selectedDetailForInvoice?.let { detail ->
        TransactionInvoiceDialog(
            detail = detail,
            language = language,
            onDismiss = { selectedDetailForInvoice = null }
        )
    }
}

@Composable
private fun ExportButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .smartBounceClick(scaleDown = 0.85f, onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.12f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = color,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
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
