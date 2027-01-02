package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.CurrencyBitcoin
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import java.util.Calendar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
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
import com.example.ui.components.WalletCategory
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
import com.example.util.WeatherKind
import com.example.util.WeatherManager
import com.example.util.WeatherUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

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
    onViewAccountsCategory: ((WalletCategory) -> Unit)? = null,
    onViewLoans: () -> Unit,
    onDeleteTransaction: (TransactionDetail) -> Unit,
    onEditTransaction: ((TransactionDetail) -> Unit)? = null,
    onAccountClick: ((Account) -> Unit)? = null,
    pendingAutoSyncCount: Int = 0,
    onAutoSyncClick: () -> Unit = {},
    upcomingBillsCount: Int = 0,
    onOpenRecurringBills: () -> Unit = {},
    hideBalances: Boolean = false,
    onToggleHideBalances: (() -> Unit)? = null,
    onOpenFamily: (() -> Unit)? = null,
    onInvoicePdfSaved: ((invoiceNumber: String, pdfPath: String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isBn = language == AppLanguage.BN
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var selectedTransactionForInvoice by remember { mutableStateOf<TransactionDetail?>(null) }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (isActive) {
            nowMillis = System.currentTimeMillis()
            val millisIntoSecond = nowMillis % 1000L
            val secondsIntoMinute = (nowMillis / 1000L) % 60L
            val waitMillis = ((60L - secondsIntoMinute) * 1000L - millisIntoSecond).coerceIn(1000L, 60_000L)
            delay(waitMillis)
        }
    }

    var weatherState by remember {
        mutableStateOf<WeatherUiState>(
            WeatherManager.readCachedWeather(context)?.let { WeatherUiState.Ready(it) }
                ?: WeatherUiState.Loading
        )
    }
    var promptedCoarseLocationThisSession by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        weatherState = WeatherManager.fetchCurrentWeather(context, forceRefresh = false)
    }

    val coarseLocationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        coroutineScope.launch {
            weatherState = WeatherUiState.Loading
            weatherState = WeatherManager.fetchCurrentWeather(context, forceRefresh = true)
        }
    }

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
        // 0. Compact Greeting & Live Time / Date / Real Weather Strip
        item {
            val greeting = remember(language, nowMillis / 60_000L) {
                val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
                val hour = cal.get(Calendar.HOUR_OF_DAY)
                when {
                    hour < 12 -> Strings.pick(
                        language,
                        en = "Good morning",
                        bn = "সুপ্রভাত",
                        hi = "सुप्रभात",
                        de = "Guten Morgen",
                        fr = "Bonjour",
                        it = "Buongiorno",
                        es = "Buenos días",
                        ar = "صباح الخير"
                    )
                    hour < 17 -> Strings.pick(
                        language,
                        en = "Good afternoon",
                        bn = "শুভ অপরাহ্ণ",
                        hi = "शुभ दोपहर",
                        de = "Guten Tag",
                        fr = "Bon après-midi",
                        it = "Buon pomeriggio",
                        es = "Buenas tardes",
                        ar = "مساء الخير"
                    )
                    else -> Strings.pick(
                        language,
                        en = "Good evening",
                        bn = "শুভ সন্ধ্যা",
                        hi = "शुभ संध्या",
                        de = "Guten Abend",
                        fr = "Bonsoir",
                        it = "Buonasera",
                        es = "Buenas noches",
                        ar = "مساء الخير"
                    )
                }
            }
            val liveTimeLabel = remember(isBn, nowMillis / 60_000L) {
                WeatherManager.formatCurrentTime(nowMillis, isBn)
            }
            val todayLabel = remember(isBn, nowMillis / 60_000L) {
                CurrencyFormatter.formatDate(nowMillis, isBn)
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = Strings.pick(
                            language,
                            en = "Your financial overview",
                            bn = "আপনার আর্থিক সারসংক্ষেপ",
                            hi = "आपका वित्तीय सारांश",
                            de = "Ihre Finanzübersicht",
                            fr = "Votre aperçu financier",
                            it = "Il tuo riepilogo finanziario",
                            es = "Tu resumen financiero",
                            ar = "ملخصك المالي"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            if (!WeatherManager.hasCoarseLocationPermission(context) && !promptedCoarseLocationThisSession) {
                                promptedCoarseLocationThisSession = true
                                coarseLocationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                            } else {
                                coroutineScope.launch {
                                    weatherState = WeatherUiState.Loading
                                    weatherState = WeatherManager.fetchCurrentWeather(context, forceRefresh = true)
                                }
                            }
                        }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    // 1. Live Time above Today's Date
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = if (isBn) "বর্তমান সময়" else "Current time",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = liveTimeLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.testTag("home_live_time")
                        )
                    }

                    // 2. Today's Date in the middle
                    Text(
                        text = todayLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("home_today_date")
                    )

                    // 3. Real Weather Temp below Today's Date
                    when (val currentWeather = weatherState) {
                        is WeatherUiState.Ready -> {
                            val data = currentWeather.data
                            val tempLabel = WeatherManager.formatTemperature(data.temperatureCelsius, isBn)
                            val detailSuffix = if (data.city.isNotBlank()) {
                                data.city
                            } else {
                                if (isBn) data.conditionBn else data.conditionEn
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                        .testTag("home_weather_temp"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = weatherKindIcon(data.kind),
                                        contentDescription = if (isBn) data.conditionBn else data.conditionEn,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "$tempLabel • $detailSuffix",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        WeatherUiState.Loading -> {
                            Text(
                                text = if (isBn) "আবহাওয়া লোড হচ্ছে..." else "Loading weather...",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.testTag("home_weather_temp")
                            )
                        }
                        is WeatherUiState.Unavailable -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.testTag("home_weather_temp")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudQueue,
                                    contentDescription = if (isBn) currentWeather.messageBn else currentWeather.messageEn,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = if (isBn) "${currentWeather.messageBn} • ট্যাপ করুন" else "${currentWeather.messageEn} • Tap",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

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

        // 2b. Upcoming / Overdue Recurring Bills Alert Banner
        if (upcomingBillsCount > 0) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenRecurringBills)
                        .testTag("dashboard_recurring_bills_banner"),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, LoanOrange.copy(alpha = 0.45f)),
                    colors = CardDefaults.cardColors(
                        containerColor = LoanOrange.copy(alpha = 0.1f)
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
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
                                .background(LoanOrange.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.EventRepeat,
                                contentDescription = if (isBn) "বিল রিমাইন্ডার" else "Recurring bills due",
                                tint = LoanOrange,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isBn) {
                                    "${CurrencyFormatter.toBengaliDigits(upcomingBillsCount.toString())}টি বিল / EMI পরিশোধের সময় হয়েছে"
                                } else {
                                    "$upcomingBillsCount recurring bill(s) due soon"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isBn) "দেখতে ও পরিশোধিত করতে ট্যাপ করুন" else "Tap to review and mark paid",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = LoanOrange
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
                DashboardSectionHeader(
                    title = if (isBn) "ব্যালেন্সের বিবরণ" else "Balance Breakdown",
                    actionLabel = Strings.viewAll(language),
                    onAction = onViewAccounts
                )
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
                        onClick = { onViewAccountsCategory?.invoke(WalletCategory.CASH) ?: onViewAccounts() },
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
                        onClick = { onViewAccountsCategory?.invoke(WalletCategory.BANK) ?: onViewAccounts() },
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
                        onClick = { onViewAccountsCategory?.invoke(WalletCategory.MFS) ?: onViewAccounts() },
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
                        onClick = { onViewAccountsCategory?.invoke(WalletCategory.CRYPTO) ?: onViewAccounts() },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_crypto_balance")
                    )
                }
            }
        }

        // 5. Monthly Financial Summary (preserves exclusive Income / Expense toggle)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DashboardSectionHeader(
                    title = Strings.thisMonth(language),
                    actionLabel = Strings.viewReports(language),
                    onAction = onViewReportsClick
                )
                MonthlyIncomeExpenseRow(
                    income = monthlySummary.income,
                    expense = monthlySummary.expense,
                    netSavings = monthlySummary.netSavings,
                    language = language,
                    hideValues = hideBalances
                )
            }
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

        // 8. Grouped Hub & Tools Card (Loans, Recurring Bills, Family Hub)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DashboardSectionHeader(
                    title = if (isBn) "টুলস ও হাব" else "Hub & Tools"
                )
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column {
                        // Loans & Debts row
                        val loanSubtitle = if (loanMetrics.totalLentRemaining > 0 || loanMetrics.totalBorrowedRemaining > 0) {
                            buildList {
                                if (loanMetrics.totalLentRemaining > 0) {
                                    val valText = if (hideBalances) "••••" else CurrencyFormatter.formatCompact(loanMetrics.totalLentRemaining, isBn)
                                    add("${if (isBn) "পাওনা" else "Lent"}: $valText")
                                }
                                if (loanMetrics.totalBorrowedRemaining > 0) {
                                    val valText = if (hideBalances) "••••" else CurrencyFormatter.formatCompact(loanMetrics.totalBorrowedRemaining, isBn)
                                    add("${if (isBn) "দেনা" else "Borrowed"}: $valText")
                                }
                            }.joinToString(" • ")
                        } else {
                            if (isBn) "ধার দেওয়া ও ঋণ নেওয়ার হিসাব দেখুন" else "Track lent & borrowed money"
                        }
                        DashboardHubRow(
                            icon = Icons.Default.Handshake,
                            accent = LoanOrange,
                            title = Strings.loansAndDebts(language),
                            subtitle = loanSubtitle,
                            onClick = onViewLoans,
                            testTag = "dashboard_loans_banner"
                        )

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        )

                        // Recurring Bills & EMI row
                        DashboardHubRow(
                            icon = Icons.Default.EventRepeat,
                            accent = MaterialTheme.colorScheme.primary,
                            title = if (isBn) "পুনরাবৃত্ত বিল ও EMI" else "Recurring Bills & EMI",
                            subtitle = if (upcomingBillsCount > 0) {
                                if (isBn) "${CurrencyFormatter.toBengaliDigits(upcomingBillsCount.toString())}টি বিল বাকি আছে"
                                else "$upcomingBillsCount bill(s) due soon"
                            } else {
                                if (isBn) "মাসিক ভাড়া, ইউটিলিটি ও কিস্তির রিমাইন্ডার"
                                else "Scheduled rent, utilities & EMI reminders"
                            },
                            onClick = onOpenRecurringBills,
                            testTag = "dashboard_hub_recurring_bills"
                        )

                        if (onOpenFamily != null) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            )
                            DashboardHubRow(
                                icon = Icons.Default.Group,
                                accent = TransferBlue,
                                title = if (isBn) "ফ্যামিলি হাব" else "Family Hub",
                                subtitle = if (isBn) "শেয়ার্ড ওয়ালেট, সদস্য ও অ্যালাউন্স" else "Shared wallets, members & allowances",
                                onClick = onOpenFamily,
                                testTag = "dashboard_family_banner"
                            )
                        }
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
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = Strings.noTransactions(language),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isBn) "প্রথম আয় বা ব্যয় যোগ করে শুরু করুন"
                            else "Log your first income or expense to start tracking",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onAddIncomeClick,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(if (isBn) "+ আয়" else "+ Income")
                            }
                            OutlinedButton(
                                onClick = onAddExpenseClick,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(if (isBn) "+ ব্যয়" else "+ Expense")
                            }
                        }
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
            },
            onInvoicePdfSaved = onInvoicePdfSaved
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
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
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
private fun DashboardSectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun DashboardHubRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag(testTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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

private fun weatherKindIcon(kind: WeatherKind): ImageVector {
    return when (kind) {
        WeatherKind.SUNNY -> Icons.Default.WbSunny
        WeatherKind.CLEAR_NIGHT -> Icons.Default.NightsStay
        WeatherKind.PARTLY_CLOUDY -> Icons.Default.CloudQueue
        WeatherKind.CLOUDY -> Icons.Default.Cloud
        WeatherKind.FOG -> Icons.Default.CloudQueue
        WeatherKind.DRIZZLE -> Icons.Default.Grain
        WeatherKind.RAIN -> Icons.Default.WaterDrop
        WeatherKind.STORM -> Icons.Default.Thunderstorm
        WeatherKind.SNOW -> Icons.Default.AcUnit
    }
}

