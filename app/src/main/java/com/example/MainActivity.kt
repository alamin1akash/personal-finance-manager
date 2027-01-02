package com.example

import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.fragment.app.FragmentActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.data.model.Loan
import com.example.data.model.SavingsGoal
import com.example.data.model.TransactionDetail
import com.example.data.model.TransactionType
import com.example.ui.FinanceViewModel
import com.example.ui.components.WalletCategory
import com.example.ui.dialogs.AddAccountDialog
import com.example.ui.dialogs.AddEditTransactionSheet
import com.example.ui.dialogs.AddLoanDialog
import com.example.ui.dialogs.AddSavingsGoalDialog
import com.example.ui.dialogs.LoanPaymentDialog
import com.example.ui.dialogs.P2pRequestsSheet
import com.example.ui.dialogs.SetBudgetDialog
import com.example.ui.dialogs.TransferDialog
import com.example.ui.dialogs.WalletFlowDirection
import com.example.ui.dialogs.WalletSendReceiveSheet
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.cloud.AdminAuthState
import com.example.cloud.AuthUiState
import com.example.ui.components.BrandLogoView
import com.example.ui.components.LocalSuccessToast
import com.example.ui.components.SuccessToastController
import com.example.ui.components.SuccessToastHost
import com.example.sync.FinanceReminderWorker
import com.example.ui.dialogs.AppUpdateDialog
import com.example.ui.dialogs.AutoSyncDialog
import com.example.ui.dialogs.BackupRestoreDialog
import com.example.ui.dialogs.SecurityDialog
import com.example.ui.screens.AccountsScreen
import com.example.ui.screens.BiometricLockScreen
import com.example.ui.screens.BudgetsGoalsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LoansScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RecurringBillsScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.screens.UserAvatarCircle
import com.example.ui.theme.AppIconBrandingManager
import com.example.ui.theme.AppIconBrandingStore
import com.example.ui.theme.FinanceManagerTheme
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.LocalAppIconBranding
import com.example.util.AppLanguage
import com.example.util.AppReleaseInfo
import com.example.util.AppUpdateChecker
import com.example.util.AutoSyncManager
import com.example.util.BackgroundGraceTracker
import com.example.util.BiometricAuthManager
import com.example.util.LaunchDestination
import com.example.util.LaunchFlowController
import com.example.util.UpdateCheckResult
import com.example.util.UserProfileManager
import com.example.util.UserProfileStore
import com.example.util.UserRoleBadge
import com.example.ui.AdminViewModel
import com.example.ui.FamilySyncViewModel
import com.example.ui.screens.AdminConsoleScreen
import com.example.cloud.AppAccessRole
import com.example.util.RoleDashboardRoute
import com.example.ui.screens.FamilyHubScreen
import com.example.ui.screens.ManageWalletsScreen
import com.example.ui.screens.MyCardDesignerScreen
import com.example.ui.screens.ThemeStudioScreen
import com.example.ui.screens.WelcomeAccessScreen
import com.example.ui.theme.DynamicThemeStore
import com.example.ui.theme.ThemeStudioManager
import com.example.util.Strings
import com.example.BuildConfig

enum class AppScreen {
    WELCOME,
    ADMIN_CONSOLE,
    DASHBOARD,
    ACCOUNTS,
    TRANSACTIONS,
    BUDGETS_AND_REPORTS,
    SETTINGS,
    PROFILE,
    LOANS,
    FAMILY,
    THEME_STUDIO,
    MY_CARD_DESIGNER,
    RECURRING_BILLS,
    MANAGE_WALLETS
}

/**
 * Primary single-activity entry point for My Finance.
 */
class MainActivity : FragmentActivity() {

    private val viewModel: FinanceViewModel by viewModels()
    private val familyViewModel: FamilySyncViewModel by viewModels()
    private val adminViewModel: AdminViewModel by viewModels()

    private var openHomeAfterUpdateSignal by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (intent?.getBooleanExtra(AppUpdateChecker.EXTRA_OPEN_HOME_AFTER_UPDATE, false) == true ||
            AppUpdateChecker.consumeOpenHomeAfterUpdate(applicationContext)
        ) {
            openHomeAfterUpdateSignal = true
        }

        setContent {
            val themeManager = remember { ThemeStudioManager(DynamicThemeStore(applicationContext)) }
            val profileManager = remember { UserProfileManager(UserProfileStore(applicationContext)) }
            val brandingManager = remember { AppIconBrandingManager(AppIconBrandingStore(applicationContext)) }
            val toastController = remember { SuccessToastController() }

            val resolvedTheme by themeManager.resolvedTheme.collectAsStateWithLifecycle()
            val brandingConfig by brandingManager.config.collectAsStateWithLifecycle()
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            val language by viewModel.language.collectAsStateWithLifecycle()
            FinanceManagerTheme(
                themeMode = if (resolvedTheme.isPreviewActive || resolvedTheme.isLockedByAdmin) {
                    resolvedTheme.config.appMode
                } else {
                    themeMode
                },
                isBengali = language == AppLanguage.BN,
                resolvedTheme = resolvedTheme
            ) {
                CompositionLocalProvider(
                    LocalSuccessToast provides toastController,
                    LocalAppIconBranding provides brandingConfig
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        MainApp(
                            viewModel = viewModel,
                            familyViewModel = familyViewModel,
                            adminViewModel = adminViewModel,
                            themeManager = themeManager,
                            profileManager = profileManager,
                            brandingManager = brandingManager,
                            openHomeAfterUpdate = openHomeAfterUpdateSignal,
                            onConsumedOpenHomeAfterUpdate = { openHomeAfterUpdateSignal = false }
                        )
                        SuccessToastHost(
                            controller = toastController,
                            modifier = Modifier.align(Alignment.TopCenter)
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(AppUpdateChecker.EXTRA_OPEN_HOME_AFTER_UPDATE, false) ||
            AppUpdateChecker.consumeOpenHomeAfterUpdate(applicationContext)
        ) {
            openHomeAfterUpdateSignal = true
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainApp(
    viewModel: FinanceViewModel,
    familyViewModel: FamilySyncViewModel,
    adminViewModel: AdminViewModel,
    themeManager: ThemeStudioManager,
    profileManager: UserProfileManager,
    brandingManager: AppIconBrandingManager,
    openHomeAfterUpdate: Boolean = false,
    onConsumedOpenHomeAfterUpdate: () -> Unit = {}
) {
    var currentScreen by remember { mutableStateOf(AppScreen.WELCOME) }
    var reportsInitialSubTab by remember { mutableStateOf(0) }
    var familyInitialTab by remember { mutableStateOf(0) }
    var accountsCategoryFilter by remember { mutableStateOf<WalletCategory?>(null) }

    // Dialog state
    var showAddTxType by remember { mutableStateOf<TransactionType?>(null) }
    var transactionToEdit by remember { mutableStateOf<com.example.data.model.Transaction?>(null) }
    var showTransferDialog by remember { mutableStateOf(false) }
    var walletFlowDirection by remember { mutableStateOf<WalletFlowDirection?>(null) }
    var showP2pRequestsSheet by remember { mutableStateOf(false) }
    var showAddAccountDialog by remember { mutableStateOf(false) }
    var showAddLoanDialog by remember { mutableStateOf(false) }
    var loanToPay by remember { mutableStateOf<Loan?>(null) }
    var loanToViewDetails by remember { mutableStateOf<Loan?>(null) }
    var loanToEdit by remember { mutableStateOf<Loan?>(null) }
    var accountToViewDetails by remember { mutableStateOf<Account?>(null) }
    var accountToEdit by remember { mutableStateOf<Account?>(null) }
    var showSetBudgetDialog by remember { mutableStateOf(false) }
    var showAddGoalDialog by remember { mutableStateOf(false) }

    // Biometric Security & Splash Launch State Machine
    val context = LocalContext.current
    var showSplash by remember { mutableStateOf(true) }
    val graceTracker = remember { BackgroundGraceTracker() }
    var isBiometricEnabled by remember {
        mutableStateOf(BiometricAuthManager.isBiometricSecurityEnabled(context))
    }
    var isAppLocked by remember {
        mutableStateOf(false)
    }
    var showSecurityDialog by remember { mutableStateOf(false) }
    var showBackupRestoreDialog by remember { mutableStateOf(false) }
    var showAutoSyncDialog by remember { mutableStateOf(false) }
    var showAppUpdateDialog by remember { mutableStateOf(false) }
    var latestReleaseInfo by remember { mutableStateOf<AppReleaseInfo?>(null) }
    var hasAutoPromptedUpdate by remember { mutableStateOf(false) }
    var isListenerGranted by remember {
        mutableStateOf(AutoSyncManager.isNotificationListenerEnabled(context))
    }

    // Track background time and re-lock only after ~30s grace period
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, isBiometricEnabled) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                graceTracker.onBackgrounded()
            } else if (event == Lifecycle.Event.ON_RESUME) {
                isListenerGranted = AutoSyncManager.isNotificationListenerEnabled(context)
                val lockConfigured = BiometricAuthManager.isAppLockConfigured(context)
                if (!showSplash && graceTracker.shouldRelockOnResume(isLockConfigured = lockConfigured)) {
                    isAppLocked = true
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // State flows from ViewModel
    val language by viewModel.language.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val hideBalances by viewModel.hideBalances.collectAsStateWithLifecycle()
    val totalBalance by viewModel.totalLiquidBalance.collectAsStateWithLifecycle()
    val monthlySummary by viewModel.monthlyStats.collectAsStateWithLifecycle()
    val loanMetrics by viewModel.loanSummary.collectAsStateWithLifecycle()
    val accounts by viewModel.allAccounts.collectAsStateWithLifecycle()
    val archivedAccounts by viewModel.archivedAccounts.collectAsStateWithLifecycle()
    val accountBalances by viewModel.accountBalances.collectAsStateWithLifecycle()
    val categories by viewModel.allCategories.collectAsStateWithLifecycle()
    val allTransactions by viewModel.allTransactions.collectAsStateWithLifecycle()
    val transactionDetails by viewModel.transactionDetails.collectAsStateWithLifecycle()
    val loans by viewModel.allLoans.collectAsStateWithLifecycle()
    val allLoanPayments by viewModel.allLoanPayments.collectAsStateWithLifecycle()
    val budgets by viewModel.allBudgets.collectAsStateWithLifecycle()
    val savingsGoals by viewModel.allSavingsGoals.collectAsStateWithLifecycle()
    val recurringBills by viewModel.allRecurringBills.collectAsStateWithLifecycle()
    val upcomingBillsCount = remember(recurringBills) {
        val now = System.currentTimeMillis()
        recurringBills.count { it.isActive && it.daysUntilDue(now) <= it.reminderDaysBefore }
    }
    val budgetAlertEvent by viewModel.budgetAlertEvent.collectAsStateWithLifecycle()
    val pendingTransactions by viewModel.pendingTransactions.collectAsStateWithLifecycle()
    val allPendingTransactions by viewModel.allPendingTransactions.collectAsStateWithLifecycle()
    val pendingCount by viewModel.pendingCount.collectAsStateWithLifecycle()
    val allP2pRequests by viewModel.allP2pRequests.collectAsStateWithLifecycle()
    val pendingP2pRequestsCount = remember(allP2pRequests) {
        allP2pRequests.count { it.status == "PENDING" }
    }
    val authState by familyViewModel.authState.collectAsStateWithLifecycle()
    val adminAuthState by adminViewModel.authState.collectAsStateWithLifecycle()
    val familyGroups by familyViewModel.familyGroups.collectAsStateWithLifecycle()
    val activeProfile by profileManager.profile.collectAsStateWithLifecycle()
    val verifiedRole by familyViewModel.verifiedRole.collectAsStateWithLifecycle()
    val adminLoginError by adminViewModel.loginError.collectAsStateWithLifecycle()
    val toast = LocalSuccessToast.current

    // Sync global theme policy, refresh saved sessions, schedule bill reminders, and quietly check updates
    LaunchedEffect(Unit) {
        familyViewModel.refreshSessionIfNeeded()
        adminViewModel.refreshSessionIfNeeded()
        FinanceReminderWorker.schedule(context)
        if (com.example.cloud.SupabaseConfig.isConfigured) {
            themeManager.pullGlobalFromCloud(com.example.cloud.SupabaseClient())
        }
        val configuredRepo = AppUpdateChecker.getConfiguredRepo(context, BuildConfig.GITHUB_RELEASES_REPO)
        if (configuredRepo.isNotBlank()) {
            val installedVersion = AppUpdateChecker.getInstalledVersionName(context, BuildConfig.VERSION_NAME)
            val res = AppUpdateChecker.checkLatestRelease(
                context = context,
                currentVersion = installedVersion,
                buildConfigRepo = BuildConfig.GITHUB_RELEASES_REPO
            )
            if (res is UpdateCheckResult.Success) {
                latestReleaseInfo = res.info
                if (res.info.isUpdateAvailable && !hasAutoPromptedUpdate) {
                    hasAutoPromptedUpdate = true
                    showAppUpdateDialog = true
                }
            }
        }
    }

    LaunchedEffect(budgetAlertEvent) {
        budgetAlertEvent?.let { (message, isError) ->
            toast?.show(message, isError = isError)
            viewModel.clearBudgetAlertEvent()
        }
    }

    fun screenForRole(role: AppAccessRole): AppScreen = when (LaunchFlowController.resolveRoleDashboard(role)) {
        RoleDashboardRoute.ADMIN_CONSOLE -> AppScreen.ADMIN_CONSOLE
        RoleDashboardRoute.FAMILY_DASHBOARD -> {
            familyInitialTab = 0
            AppScreen.FAMILY
        }
        RoleDashboardRoute.MEMBER_DASHBOARD -> AppScreen.DASHBOARD
    }

    fun badgeForRole(role: AppAccessRole): UserRoleBadge = when (role) {
        AppAccessRole.SUPER_ADMIN -> UserRoleBadge.ADMIN
        AppAccessRole.FAMILY_OWNER -> UserRoleBadge.FAMILY
        AppAccessRole.FAMILY_MEMBER -> UserRoleBadge.MEMBER
    }

    fun resolveActiveScreen(): AppScreen = when {
        adminAuthState is AdminAuthState.Authorized -> AppScreen.ADMIN_CONSOLE
        verifiedRole != null -> screenForRole(verifiedRole!!)
        else -> AppScreen.DASHBOARD
    }

    // Promote cached member session cleanly to AdminConsole if server role was upgraded to SUPER_ADMIN
    val promotedAdminSession by familyViewModel.promotedAdminSession.collectAsStateWithLifecycle()
    LaunchedEffect(promotedAdminSession) {
        val promoted = promotedAdminSession ?: return@LaunchedEffect
        val (session, roleInfo) = promoted
        adminViewModel.authManager.authorizeVerifiedSession(session, roleInfo)
        val promotedContact = session.phoneMasked.trim()
        profileManager.switchUser(
            userId = session.userId,
            role = UserRoleBadge.ADMIN,
            emailHint = if (promotedContact.contains("@")) promotedContact else "",
            phoneHint = if (!promotedContact.contains("@") && com.example.util.UserProfile.isValidPhoneNumber(promotedContact)) promotedContact else "",
            displayNameHint = "Admin"
        )
        themeManager.switchUser(session.userId)
        viewModel.switchUserPreferences(session.userId)
        currentScreen = AppScreen.ADMIN_CONSOLE
        familyViewModel.consumePromotedAdminSession()
    }

    val canConfigureAutoSync = com.example.util.RoleAccessPolicy.canConfigureAutoSync(verifiedRole)
    val canManageBackups = com.example.util.RoleAccessPolicy.canManageSecurityBackups(verifiedRole)
    val canManageWallets = com.example.util.RoleAccessPolicy.canManageWallets(verifiedRole)
    val canCustomizeStudio = com.example.util.RoleAccessPolicy.canCustomizeStudio(verifiedRole)

    // Keep per-user Theme, Profile, and Language strictly isolated when cloud user signs in
    LaunchedEffect(authState, verifiedRole) {
        if (authState is AuthUiState.SignedIn) {
            val signedIn = authState as AuthUiState.SignedIn
            val role = verifiedRole?.let { badgeForRole(it) }
                ?: if (familyGroups.isNotEmpty()) UserRoleBadge.FAMILY else UserRoleBadge.MEMBER
            val signedInContact = signedIn.phoneMasked.trim()
            profileManager.switchUser(
                userId = signedIn.userId,
                role = role,
                emailHint = if (signedInContact.contains("@")) signedInContact else "",
                phoneHint = if (!signedInContact.contains("@") && com.example.util.UserProfile.isValidPhoneNumber(signedInContact)) signedInContact else ""
            )
            themeManager.switchUser(signedIn.userId)
            viewModel.switchUserPreferences(signedIn.userId)
            familyViewModel.pullUserThemeFromCloud(themeManager)
        }
    }

    val isBn = language == AppLanguage.BN

    fun handleLogout() {
        familyViewModel.signOut()
        if (adminAuthState is AdminAuthState.Authorized) {
            adminViewModel.signOut()
        } else {
            adminViewModel.clearLoginError()
        }
        // Theme, language, profile, and biometric preferences stay safely preserved per user
        currentScreen = AppScreen.WELCOME
        toast?.show(if (isBn) "সফলভাবে লগআউট হয়েছে" else "Logged out safely")
    }

    val isPortalScreen = currentScreen == AppScreen.WELCOME || currentScreen == AppScreen.ADMIN_CONSOLE

    // If app restarted automatically after an in-app update while already running, open Home directly
    LaunchedEffect(openHomeAfterUpdate, showSplash) {
        if (openHomeAfterUpdate && !showSplash) {
            val hasValidSession = authState is AuthUiState.SignedIn ||
                adminAuthState is AdminAuthState.Authorized
            if (hasValidSession) {
                currentScreen = AppScreen.DASHBOARD
                toast?.show(if (isBn) "অ্যাপ আপডেট সম্পন্ন হয়েছে" else "App updated successfully")
            }
            onConsumedOpenHomeAfterUpdate()
        }
    }

    if (showSplash) {
        SplashScreen(
            language = language,
            onFinished = {
                val hasValidSession = authState is AuthUiState.SignedIn ||
                    adminAuthState is AdminAuthState.Authorized
                val lockConfigured = BiometricAuthManager.isAppLockConfigured(context)
                val openHomeNow = openHomeAfterUpdate || AppUpdateChecker.consumeOpenHomeAfterUpdate(context)
                when (LaunchFlowController.resolveDestination(hasValidSession, lockConfigured)) {
                    LaunchDestination.BIOMETRIC_LOCK -> {
                        isAppLocked = true
                        currentScreen = if (openHomeNow) AppScreen.DASHBOARD else resolveActiveScreen()
                    }
                    LaunchDestination.DASHBOARD -> {
                        isAppLocked = false
                        currentScreen = if (openHomeNow) {
                            toast?.show(if (isBn) "অ্যাপ আপডেট সম্পন্ন হয়েছে" else "App updated successfully")
                            AppScreen.DASHBOARD
                        } else {
                            resolveActiveScreen()
                        }
                    }
                    LaunchDestination.LOGIN -> {
                        // Always land directly on the Login screen when signed out
                        isAppLocked = false
                        currentScreen = AppScreen.WELCOME
                    }
                }
                if (openHomeAfterUpdate) onConsumedOpenHomeAfterUpdate()
                showSplash = false
            }
        )
    } else if (isAppLocked) {
        BiometricLockScreen(
            language = language,
            onUnlocked = {
                graceTracker.reset()
                isAppLocked = false
            },
            onLogout = {
                graceTracker.reset()
                isAppLocked = false
                handleLogout()
            }
        )
    } else {
        // BackHandler: keep navigation predictable across Welcome, Admin Console, Settings sub-screens, and tabs
        if (currentScreen != AppScreen.DASHBOARD && currentScreen != AppScreen.WELCOME && currentScreen != AppScreen.ADMIN_CONSOLE) {
            BackHandler {
                currentScreen = when (currentScreen) {
                    AppScreen.MY_CARD_DESIGNER -> AppScreen.THEME_STUDIO
                    AppScreen.THEME_STUDIO, AppScreen.LOANS, AppScreen.BUDGETS_AND_REPORTS, AppScreen.PROFILE, AppScreen.RECURRING_BILLS, AppScreen.MANAGE_WALLETS -> AppScreen.SETTINGS
                    else -> AppScreen.DASHBOARD
                }
            }
        }

        Scaffold(
        topBar = {
            if (!isPortalScreen) {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BrandLogoView(
                            size = 28.dp,
                            cornerRadius = 8.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when (currentScreen) {
                                AppScreen.LOANS -> Strings.loansAndDebts(language)
                                AppScreen.FAMILY -> Strings.pick(language, en = "Family Hub", bn = "ফ্যামিলি হাব", hi = "फ़ैमिली हब", de = "Familien-Hub", fr = "Espace famille", it = "Hub Famiglia", es = "Centro familiar", ar = "مركز العائلة")
                                AppScreen.BUDGETS_AND_REPORTS -> Strings.reports(language)
                                AppScreen.RECURRING_BILLS -> Strings.pick(language, en = "Recurring Bills", bn = "বিল ও EMI রিমাইন্ডার", hi = "आवर्ती बिल", de = "Wiederkehrende Rechnungen", fr = "Factures récurrentes", it = "Bollette ricorrenti", es = "Facturas recurrentes", ar = "الفواتير المتكررة")
                                AppScreen.MANAGE_WALLETS -> Strings.pick(language, en = "Manage Wallets", bn = "ওয়ালেট ব্যবস্থাপনা", hi = "वॉलेट प्रबंधन", de = "Wallets verwalten", fr = "Gérer les portefeuilles", it = "Gestisci portafogli", es = "Gestionar carteras", ar = "إدارة المحافظ")
                                AppScreen.THEME_STUDIO -> Strings.pick(language, en = "Theme Studio", bn = "থিম স্টুডিও", hi = "थीम स्टूडियो", de = "Theme-Studio", fr = "Studio de thème", it = "Studio temi", es = "Estudio de temas", ar = "استوديو السمات")
                                AppScreen.MY_CARD_DESIGNER -> Strings.pick(language, en = "My Card Designer", bn = "মাই কার্ড ডিজাইনার", hi = "कार्ड डिज़ाइनर", de = "Karten-Designer", fr = "Créateur de cartes", it = "Designer carte", es = "Diseñador de tarjetas", ar = "مصمم البطاقات")
                                AppScreen.PROFILE -> Strings.pick(language, en = "Profile", bn = "প্রোফাইল", hi = "प्रोफ़ाइल", de = "Profil", fr = "Profil", it = "Profilo", es = "Perfil", ar = "الملف الشخصي")
                                else -> Strings.appName(language)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                },
                actions = {
                    if (canConfigureAutoSync) {
                        // Auto-Sync Hub button with live pending badge (restricted to Owner/Admin)
                        IconButton(
                            onClick = { showAutoSyncDialog = true },
                            modifier = Modifier.testTag("auto_sync_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (pendingCount > 0) {
                                        Badge {
                                            Text(
                                                text = if (pendingCount > 9) "9+" else pendingCount.toString(),
                                                fontSize = 10.sp
                                            )
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsActive,
                                    contentDescription = Strings.autoSyncTitle(language),
                                    tint = when {
                                        pendingCount > 0 -> MaterialTheme.colorScheme.primary
                                        isListenerGranted && AutoSyncManager.isEnabled(context) -> IncomeGreen
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    // Language Switcher button (48dp min touch target)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable {
                                val nextLang = AppLanguage.entries[(language.ordinal + 1) % AppLanguage.entries.size]
                                viewModel.setLanguage(nextLang)
                                toast?.show(nextLang.nativeName)
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                            .testTag("language_toggle_button")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Language,
                                contentDescription = Strings.language(language),
                                modifier = Modifier.size(15.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = language.shortBadge,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    // Per-User Profile Avatar Button
                    IconButton(
                        onClick = { currentScreen = AppScreen.PROFILE },
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .testTag("header_profile_button")
                    ) {
                        UserAvatarCircle(
                            profile = activeProfile,
                            sizeDp = 30
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
            }
        },
        bottomBar = {
            if (!isPortalScreen) {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp
            ) {
                val walletsSelected = currentScreen == AppScreen.ACCOUNTS
                NavigationBarItem(
                    selected = walletsSelected,
                    onClick = {
                        accountsCategoryFilter = null
                        currentScreen = AppScreen.ACCOUNTS
                    },
                    icon = {
                        Icon(
                            imageVector = if (walletsSelected) Icons.Default.AccountBalanceWallet else Icons.Outlined.AccountBalanceWallet,
                            contentDescription = Strings.navWallets(language)
                        )
                    },
                    label = { Text(Strings.navWallets(language), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("nav_accounts")
                )
                val txSelected = currentScreen == AppScreen.TRANSACTIONS
                NavigationBarItem(
                    selected = txSelected,
                    onClick = { currentScreen = AppScreen.TRANSACTIONS },
                    icon = {
                        Icon(
                            imageVector = if (txSelected) Icons.AutoMirrored.Filled.ReceiptLong else Icons.AutoMirrored.Outlined.ReceiptLong,
                            contentDescription = Strings.navTransactions(language)
                        )
                    },
                    label = { Text(Strings.navTransactions(language), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("nav_transactions")
                )
                val homeSelected = currentScreen == AppScreen.DASHBOARD
                NavigationBarItem(
                    selected = homeSelected,
                    onClick = { currentScreen = AppScreen.DASHBOARD },
                    icon = {
                        Icon(
                            imageVector = if (homeSelected) Icons.Default.Home else Icons.Outlined.Home,
                            contentDescription = Strings.navHome(language)
                        )
                    },
                    label = { Text(Strings.navHome(language), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("nav_dashboard")
                )
                val familySelected = currentScreen == AppScreen.FAMILY
                val familyNavLabel = Strings.pick(
                    language,
                    en = "Family",
                    bn = "ফ্যামিলি",
                    hi = "परिवार",
                    de = "Familie",
                    fr = "Famille",
                    it = "Famiglia",
                    es = "Familia",
                    ar = "العائلة"
                )
                NavigationBarItem(
                    selected = familySelected,
                    onClick = { currentScreen = AppScreen.FAMILY },
                    icon = {
                        Icon(
                            imageVector = if (familySelected) Icons.Default.Group else Icons.Outlined.Group,
                            contentDescription = familyNavLabel
                        )
                    },
                    label = { Text(familyNavLabel, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("nav_family")
                )
                val settingsSelected = currentScreen == AppScreen.SETTINGS ||
                    currentScreen == AppScreen.LOANS ||
                    currentScreen == AppScreen.BUDGETS_AND_REPORTS ||
                    currentScreen == AppScreen.RECURRING_BILLS ||
                    currentScreen == AppScreen.PROFILE ||
                    currentScreen == AppScreen.THEME_STUDIO ||
                    currentScreen == AppScreen.MY_CARD_DESIGNER ||
                    currentScreen == AppScreen.MANAGE_WALLETS
                NavigationBarItem(
                    selected = settingsSelected,
                    onClick = { currentScreen = AppScreen.SETTINGS },
                    icon = {
                        Icon(
                            imageVector = if (settingsSelected) Icons.Default.Settings else Icons.Outlined.Settings,
                            contentDescription = Strings.navSettings(language)
                        )
                    },
                    label = { Text(Strings.navSettings(language), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("nav_settings")
                )
            }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = if (isPortalScreen) Modifier.fillMaxSize()
                else Modifier.fillMaxSize().widthIn(max = 840.dp)
            ) {
            AnimatedContent(
                targetState = currentScreen,
                transitionSpec = {
                    fadeIn(animationSpec = tween(200)) togetherWith fadeOut(animationSpec = tween(150))
                },
                label = "main_screen_transition"
            ) { screen ->
                when (screen) {
                    AppScreen.WELCOME -> WelcomeAccessScreen(
                        adminViewModel = adminViewModel,
                        familyViewModel = familyViewModel,
                        language = language,
                        onToggleLanguage = { viewModel.toggleLanguage() },
                        onSelectLanguage = { lang -> viewModel.setLanguage(lang) },
                        onRoleSignedIn = { session, roleInfo ->
                            familyViewModel.applyUnifiedLogin(session, roleInfo)
                            val signedContact = session.phoneMasked.trim()
                            profileManager.switchUser(
                                userId = session.userId,
                                role = badgeForRole(roleInfo.role),
                                emailHint = if (signedContact.contains("@")) signedContact else "",
                                phoneHint = if (!signedContact.contains("@") && com.example.util.UserProfile.isValidPhoneNumber(signedContact)) signedContact else "",
                                displayNameHint = if (roleInfo.role == AppAccessRole.SUPER_ADMIN) "Admin" else ""
                            )
                            themeManager.switchUser(session.userId)
                            viewModel.switchUserPreferences(session.userId)
                            currentScreen = screenForRole(roleInfo.role)
                        },
                        onResumeActiveSession = {
                            currentScreen = resolveActiveScreen()
                        }
                    )

                    AppScreen.ADMIN_CONSOLE -> {
                        if (adminAuthState is AdminAuthState.Authorized ||
                            com.example.util.RoleAccessPolicy.canAccessAdminConsole(verifiedRole)
                        ) {
                            AdminConsoleScreen(
                                adminViewModel = adminViewModel,
                                language = language,
                                onExitToWelcome = { currentScreen = AppScreen.WELCOME },
                                themeManager = themeManager,
                                brandingManager = brandingManager,
                                superAdminOwnBalance = totalBalance
                            )
                        } else {
                            LaunchedEffect(Unit) { currentScreen = AppScreen.WELCOME }
                        }
                    }

                    AppScreen.DASHBOARD -> DashboardScreen(
                        totalBalance = totalBalance,
                        monthlySummary = monthlySummary,
                        loanMetrics = loanMetrics,
                        accounts = accounts,
                        accountBalances = accountBalances,
                        recentTransactions = transactionDetails,
                        allTransactions = allTransactions,
                        language = language,
                        onAddIncomeClick = { showAddTxType = TransactionType.INCOME },
                        onAddExpenseClick = { showAddTxType = TransactionType.EXPENSE },
                        onTransferClick = { showTransferDialog = true },
                        onAddLoanClick = { showAddLoanDialog = true },
                        onViewReportsClick = {
                            reportsInitialSubTab = 0
                            currentScreen = AppScreen.BUDGETS_AND_REPORTS
                        },
                        onViewAllTransactions = { currentScreen = AppScreen.TRANSACTIONS },
                        onViewAccounts = {
                            accountsCategoryFilter = null
                            currentScreen = AppScreen.ACCOUNTS
                        },
                        onViewAccountsCategory = { category ->
                            accountsCategoryFilter = category
                            currentScreen = AppScreen.ACCOUNTS
                        },
                        onViewLoans = { currentScreen = AppScreen.LOANS },
                        onDeleteTransaction = { viewModel.deleteTransaction(it.transaction) },
                        onEditTransaction = { transactionToEdit = it.transaction },
                        onAccountClick = { account -> accountToViewDetails = account },
                        pendingAutoSyncCount = if (canConfigureAutoSync) pendingCount else 0,
                        onAutoSyncClick = { if (canConfigureAutoSync) showAutoSyncDialog = true },
                        upcomingBillsCount = upcomingBillsCount,
                        onOpenRecurringBills = { currentScreen = AppScreen.RECURRING_BILLS },
                        hideBalances = hideBalances,
                        onToggleHideBalances = { viewModel.toggleHideBalances() },
                        onOpenFamily = {
                            familyInitialTab = 0
                            currentScreen = AppScreen.FAMILY
                        },
                        onInvoicePdfSaved = { inv, path -> viewModel.recordInvoicePdfPath(inv, path) }
                    )

                    AppScreen.TRANSACTIONS -> TransactionsScreen(
                        transactionDetails = transactionDetails,
                        accounts = accounts,
                        categories = categories,
                        language = language,
                        onAddTransactionClick = { showAddTxType = TransactionType.EXPENSE },
                        onDeleteTransaction = { viewModel.deleteTransaction(it.transaction) },
                        onEditTransaction = { transactionToEdit = it.transaction },
                        pendingAutoSyncCount = if (canConfigureAutoSync) pendingCount else 0,
                        onReviewInboxClick = { if (canConfigureAutoSync) showAutoSyncDialog = true },
                        onInvoicePdfSaved = { inv, path -> viewModel.recordInvoicePdfPath(inv, path) }
                    )

                    AppScreen.ACCOUNTS -> AccountsScreen(
                        accounts = accounts,
                        accountBalances = accountBalances,
                        totalBalance = totalBalance,
                        allTransactions = allTransactions,
                        language = language,
                        onSendClick = { walletFlowDirection = WalletFlowDirection.SEND },
                        onReceiveClick = { walletFlowDirection = WalletFlowDirection.RECEIVE },
                        onAccountClick = { account -> accountToViewDetails = account },
                        hideBalances = hideBalances,
                        onToggleHideBalances = { viewModel.toggleHideBalances() },
                        selectedCategoryFilter = accountsCategoryFilter,
                        onSelectCategoryFilter = { accountsCategoryFilter = it },
                        pendingP2pRequestsCount = pendingP2pRequestsCount,
                        onOpenP2pRequests = { showP2pRequestsSheet = true }
                    )

                    AppScreen.LOANS -> LoansScreen(
                        loans = loans,
                        loanMetrics = loanMetrics,
                        totalLiquidBalance = totalBalance,
                        language = language,
                        onAddLoanClick = { showAddLoanDialog = true },
                        onPaymentClick = { loan -> loanToPay = loan },
                        onLoanClick = { loan -> loanToViewDetails = loan },
                        onDeleteLoan = { loan -> viewModel.deleteLoan(loan) }
                    )

                    AppScreen.BUDGETS_AND_REPORTS -> {
                        BudgetsAndReportsCombinedScreen(
                            budgets = budgets,
                            savingsGoals = savingsGoals,
                            categories = categories,
                            transactions = allTransactions,
                            accounts = accounts,
                            monthlySummary = monthlySummary,
                            currentMonthYear = viewModel.currentMonthYear,
                            language = language,
                            initialSubTab = reportsInitialSubTab,
                            onSetBudgetClick = { showSetBudgetDialog = true },
                            onAddGoalClick = { showAddGoalDialog = true },
                            onAdjustGoal = { goal, delta -> viewModel.adjustSavingsGoal(goal, delta) },
                            onDeleteBudget = { budget -> viewModel.deleteBudget(budget) },
                            onDeleteGoal = { goal -> viewModel.deleteSavingsGoal(goal) }
                        )
                    }

                    AppScreen.RECURRING_BILLS -> RecurringBillsScreen(
                        bills = recurringBills,
                        accounts = accounts,
                        categories = categories,
                        language = language,
                        onSaveBill = { bill -> viewModel.saveRecurringBill(bill) },
                        onDeleteBill = { bill -> viewModel.deleteRecurringBill(bill) },
                        onToggleActive = { bill, active -> viewModel.toggleRecurringBillActive(bill, active) },
                        onMarkPaid = { bill, onResult -> viewModel.markRecurringBillPaid(bill, onResult) }
                    )

                    AppScreen.SETTINGS -> SettingsScreen(
                        language = language,
                        themeMode = themeMode,
                        hideBalances = hideBalances,
                        isBiometricEnabled = isBiometricEnabled,
                        isPinEnabled = BiometricAuthManager.isPinEnabled(context),
                        isListenerGranted = isListenerGranted,
                        pendingReviewCount = pendingCount,
                        upcomingBillsCount = upcomingBillsCount,
                        activeWalletsCount = accounts.size,
                        archivedWalletsCount = archivedAccounts.size,
                        updateAvailable = latestReleaseInfo?.isUpdateAvailable == true,
                        onSelectTheme = { mode ->
                            viewModel.setThemeMode(mode)
                            themeManager.syncAppThemeMode(mode)
                        },
                        onSelectLanguage = { lang -> viewModel.setLanguage(lang) },
                        onToggleHideBalances = { viewModel.toggleHideBalances() },
                        onOpenManageWallets = { if (canManageWallets) currentScreen = AppScreen.MANAGE_WALLETS },
                        onOpenLoans = { currentScreen = AppScreen.LOANS },
                        onOpenReports = {
                            reportsInitialSubTab = 0
                            currentScreen = AppScreen.BUDGETS_AND_REPORTS
                        },
                        onOpenBudgets = {
                            reportsInitialSubTab = 1
                            currentScreen = AppScreen.BUDGETS_AND_REPORTS
                        },
                        onOpenRecurringBills = { currentScreen = AppScreen.RECURRING_BILLS },
                        onOpenAppUpdates = { showAppUpdateDialog = true },
                        onOpenReviewInbox = { if (canConfigureAutoSync) showAutoSyncDialog = true },
                        onOpenFamily = {
                            familyInitialTab = 0
                            currentScreen = AppScreen.FAMILY
                        },
                        onOpenSecurity = { showSecurityDialog = true },
                        onOpenBackupRestore = { if (canManageBackups) showBackupRestoreDialog = true },
                        onOpenWelcome = {
                            currentScreen = if (adminAuthState is AdminAuthState.Authorized) {
                                AppScreen.ADMIN_CONSOLE
                            } else {
                                AppScreen.WELCOME
                            }
                        },
                        onOpenThemeStudio = { if (canCustomizeStudio) currentScreen = AppScreen.THEME_STUDIO },
                        onOpenCardDesigner = { if (canCustomizeStudio) currentScreen = AppScreen.MY_CARD_DESIGNER },
                        profile = activeProfile,
                        isSignedIn = authState is AuthUiState.SignedIn,
                        isSuperAdmin = adminAuthState is AdminAuthState.Authorized,
                        verifiedRole = verifiedRole,
                        onOpenProfile = { currentScreen = AppScreen.PROFILE },
                        onLogoutConfirmed = { handleLogout() }
                    )

                    AppScreen.MANAGE_WALLETS -> {
                        if (canManageWallets) {
                            ManageWalletsScreen(
                                accounts = accounts,
                                archivedAccounts = archivedAccounts,
                                accountBalances = accountBalances,
                                language = language,
                                onAddWalletClick = { showAddAccountDialog = true },
                                onEditWalletClick = { accountToEdit = it },
                                onArchiveWallet = { viewModel.archiveAccount(it) },
                                onRestoreWallet = { acc, onResult -> viewModel.restoreAccount(acc, onResult) },
                                onDeleteWallet = { viewModel.deleteAccount(it) },
                                countLinkedRecords = { id -> viewModel.countLinkedRecordsForAccount(id) }
                            )
                        } else {
                            LaunchedEffect(Unit) { currentScreen = AppScreen.DASHBOARD }
                        }
                    }

                    AppScreen.PROFILE -> ProfileScreen(
                        profileManager = profileManager,
                        accounts = accounts,
                        familyGroupName = familyGroups.firstOrNull()?.name,
                        language = language,
                        verifiedRole = verifiedRole,
                        onToggleLanguage = { viewModel.toggleLanguage() },
                        onSelectLanguage = { lang -> viewModel.setLanguage(lang) },
                        onOpenThemeStudio = { if (canCustomizeStudio) currentScreen = AppScreen.THEME_STUDIO },
                        onOpenCardDesigner = { if (canCustomizeStudio) currentScreen = AppScreen.MY_CARD_DESIGNER },
                        onOpenSecurity = { showSecurityDialog = true },
                        onLogoutConfirmed = { handleLogout() }
                    )

                    AppScreen.THEME_STUDIO -> {
                        if (canCustomizeStudio) {
                            ThemeStudioScreen(
                                themeManager = themeManager,
                                totalBalance = totalBalance,
                                language = language,
                                onApplyAppMode = { mode -> viewModel.setThemeMode(mode) },
                                onOpenCardDesigner = { if (canCustomizeStudio) currentScreen = AppScreen.MY_CARD_DESIGNER },
                                onThemeSaved = { familyViewModel.pushUserThemeToCloud(themeManager) }
                            )
                        } else {
                            LaunchedEffect(Unit) { currentScreen = AppScreen.DASHBOARD }
                        }
                    }

                    AppScreen.MY_CARD_DESIGNER -> {
                        if (canCustomizeStudio) {
                            MyCardDesignerScreen(
                                accounts = accounts,
                                accountBalances = accountBalances,
                                hideBalances = hideBalances,
                                themeManager = themeManager,
                                language = language,
                                onCardStyleSaved = { familyViewModel.pushUserThemeToCloud(themeManager) }
                            )
                        } else {
                            LaunchedEffect(Unit) { currentScreen = AppScreen.DASHBOARD }
                        }
                    }

                    AppScreen.FAMILY -> FamilyHubScreen(
                        familyViewModel = familyViewModel,
                        accounts = accounts,
                        accountBalances = accountBalances,
                        transactionDetails = transactionDetails,
                        hideBalances = hideBalances,
                        language = language,
                        initialTab = familyInitialTab,
                        canCreateFamily = adminAuthState is AdminAuthState.Authorized,
                        verifiedRole = verifiedRole,
                        loginError = adminLoginError,
                        onUnifiedSignIn = { email, password ->
                            adminViewModel.signInUnified(email, password) { session, roleInfo ->
                                familyViewModel.applyUnifiedLogin(session, roleInfo)
                                val hubContact = session.phoneMasked.trim()
                                profileManager.switchUser(
                                    userId = session.userId,
                                    role = badgeForRole(roleInfo.role),
                                    emailHint = if (hubContact.contains("@")) hubContact else "",
                                    phoneHint = if (!hubContact.contains("@") && com.example.util.UserProfile.isValidPhoneNumber(hubContact)) hubContact else "",
                                    displayNameHint = if (roleInfo.role == AppAccessRole.SUPER_ADMIN) "Admin" else ""
                                )
                                themeManager.switchUser(session.userId)
                                viewModel.switchUserPreferences(session.userId)
                                currentScreen = screenForRole(roleInfo.role)
                            }
                        }
                    )
                }
            }
            }
        }
    }

    // Modal Bottom Sheets & Dialogs

    // Add Income / Expense Sheet
    showAddTxType?.let { txType ->
        AddEditTransactionSheet(
            initialType = txType,
            accounts = accounts,
            accountBalances = accountBalances,
            categories = categories,
            language = language,
            onDismiss = { showAddTxType = null },
            onSave = { type, amount, accountId, categoryId, date, note, onResult ->
                viewModel.addTransaction(
                    type = type,
                    amount = amount,
                    accountId = accountId,
                    categoryId = categoryId,
                    date = date,
                    note = note,
                    onResult = { res ->
                        if (res is com.example.data.repository.TransactionOperationResult.Success) toast?.showSaved(isBn)
                        onResult(res)
                    }
                )
            }
        )
    }

    // Edit Existing Transaction Sheet (creates immutable revision + reversal journal)
    transactionToEdit?.let { existingTx ->
        AddEditTransactionSheet(
            initialType = existingTx.type,
            transactionToEdit = existingTx,
            accounts = accounts,
            accountBalances = accountBalances,
            categories = categories,
            language = language,
            onDismiss = { transactionToEdit = null },
            onSave = { type, amount, accountId, categoryId, date, note, onResult ->
                viewModel.updateTransaction(
                    transaction = existingTx.copy(
                        type = type,
                        amount = amount,
                        accountId = accountId,
                        categoryId = categoryId,
                        date = date,
                        note = note
                    ),
                    onResult = { res ->
                        if (res is com.example.data.repository.TransactionOperationResult.Success) toast?.showSaved(isBn)
                        onResult(res)
                    }
                )
            }
        )
    }

    // Scoped Wallet Send / Receive Sheet (Own Account, Others UID, Family)
    walletFlowDirection?.let { direction ->
        WalletSendReceiveSheet(
            direction = direction,
            accounts = accounts,
            accountBalances = accountBalances,
            language = language,
            onDismiss = { walletFlowDirection = null },
            onOwnTransfer = { fromId, toId, amount, date, note, onResult ->
                viewModel.transferMoney(
                    fromAccountId = fromId,
                    toAccountId = toId,
                    amount = amount,
                    date = date,
                    note = note,
                    onResult = { res ->
                        if (res is com.example.data.repository.TransactionOperationResult.Success) {
                            toast?.showSaved(isBn)
                        }
                        onResult(res)
                    }
                )
            },
            onExternalTransaction = { type, amount, accountId, date, note, onResult ->
                viewModel.addTransaction(
                    type = type,
                    amount = amount,
                    accountId = accountId,
                    categoryId = null,
                    date = date,
                    note = note,
                    onResult = { res ->
                        if (res is com.example.data.repository.TransactionOperationResult.Success) {
                            toast?.showSaved(isBn)
                        }
                        onResult(res)
                    }
                )
            },
            onOpenQrRequestSheet = {
                walletFlowDirection = null
                showP2pRequestsSheet = true
            }
        )
    }

    // Transfer Sheet
    if (showTransferDialog) {
        TransferDialog(
            accounts = accounts,
            accountBalances = accountBalances,
            language = language,
            onDismiss = { showTransferDialog = false },
            onTransfer = { fromId, toId, amount, date, note, onResult ->
                viewModel.transferMoney(
                    fromAccountId = fromId,
                    toAccountId = toId,
                    amount = amount,
                    date = date,
                    note = note,
                    onResult = { res ->
                        if (res is com.example.data.repository.TransactionOperationResult.Success) toast?.showSaved(isBn)
                        onResult(res)
                    }
                )
            }
        )
    }

    // Add Account Sheet (Single active Cash wallet enforced)
    if (showAddAccountDialog) {
        val hasActiveCashWallet = accounts.any { !it.isArchived && it.type == AccountType.CASH }
        AddAccountDialog(
            language = language,
            hasCashAccount = hasActiveCashWallet,
            onDismiss = { showAddAccountDialog = false },
            onSave = { name, nameBn, type, openingBalance, openingBalanceDate, colorHex, iconName, last4, keywords ->
                viewModel.addAccount(
                    name = name,
                    nameBn = nameBn,
                    type = type,
                    initialBalance = openingBalance,
                    openingBalanceDate = openingBalanceDate,
                    colorHex = colorHex,
                    iconName = iconName,
                    last4Digits = last4,
                    senderKeywords = keywords
                ) { res ->
                    if (res.isSuccess) toast?.showSaved(isBn)
                }
            }
        )
    }

    // Add Loan Sheet
    if (showAddLoanDialog) {
        AddLoanDialog(
            accounts = accounts,
            accountBalances = accountBalances,
            language = language,
            onDismiss = { showAddLoanDialog = false },
            onSave = { personName, phone, type, principal, accountId, date, note, onResult ->
                viewModel.addLoan(
                    personName = personName,
                    phone = phone,
                    type = type,
                    principalAmount = principal,
                    accountId = accountId,
                    date = date,
                    dueDate = null,
                    note = note,
                    onResult = { res ->
                        if (res is com.example.data.repository.TransactionOperationResult.Success) toast?.showSaved(isBn)
                        onResult(res)
                    }
                )
            }
        )
    }

    // Loan Payment Sheet
    loanToPay?.let { loan ->
        LoanPaymentDialog(
            loan = loan,
            accounts = accounts,
            accountBalances = accountBalances,
            language = language,
            onDismiss = { loanToPay = null },
            onSavePayment = { amount, accountId, date, note, onResult ->
                viewModel.recordLoanPayment(
                    loan = loan,
                    paymentAmount = amount,
                    accountId = accountId,
                    date = date,
                    note = note,
                    onResult = { res ->
                        if (res is com.example.data.repository.TransactionOperationResult.Success) toast?.showSaved(isBn)
                        onResult(res)
                    }
                )
            }
        )
    }

    // Loan Details Sheet (Payment History)
    loanToViewDetails?.let { loan ->
        val payments = allLoanPayments.filter { it.loanId == loan.id }
        com.example.ui.dialogs.LoanDetailsDialog(
            loan = loan,
            payments = payments,
            accounts = accounts,
            language = language,
            onDismiss = { loanToViewDetails = null },
            onRecordPaymentClick = { loanToPay = loan },
            onEditLoan = { loanToEdit = it }
        )
    }

    // Dedicated Wallet Statement / Details Sheet
    accountToViewDetails?.let { account ->
        val currentBalance = accountBalances[account.id] ?: 0.0
        com.example.ui.dialogs.AccountDetailsDialog(
            account = account,
            currentBalance = currentBalance,
            allTransactionDetails = transactionDetails,
            language = language,
            onDismiss = { accountToViewDetails = null },
            onEditAccount = { acc -> accountToEdit = acc },
            onTransferClick = { showTransferDialog = true },
            onAddIncomeClick = { showAddTxType = TransactionType.INCOME },
            onAddExpenseClick = { showAddTxType = TransactionType.EXPENSE },
            onDeleteTransaction = { detail -> viewModel.deleteTransaction(detail.transaction) },
            onEditTransaction = { detail -> transactionToEdit = detail.transaction },
            allLoans = loans,
            allLoanPayments = allLoanPayments,
            customCardStyle = themeManager.resolveForAccount(account.id).effectiveCardStyle,
            onCustomizeCardStyle = if (canCustomizeStudio) {
                {
                    accountToViewDetails = null
                    currentScreen = AppScreen.MY_CARD_DESIGNER
                }
            } else {
                null
            },
            onArchiveAccount = { acc ->
                viewModel.archiveAccount(acc)
                accountToViewDetails = null
                android.widget.Toast.makeText(
                    context,
                    if (isBn) "${acc.nameBn} আর্কাইভ করা হয়েছে" else "${acc.name} archived",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            },
            onDeleteAccount = { acc ->
                viewModel.deleteAccount(acc)
                accountToViewDetails = null
                android.widget.Toast.makeText(
                    context,
                    if (isBn) "${acc.name} মুছে ফেলা হয়েছে" else "${acc.name} deleted",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
        )
    }

    // Edit Wallet Dialog (Single active Cash wallet enforced)
    accountToEdit?.let { account ->
        val hasOtherActiveCash = accounts.any { !it.isArchived && it.type == AccountType.CASH && it.id != account.id }
        com.example.ui.dialogs.EditAccountDialog(
            account = account,
            language = language,
            hasCashAccount = hasOtherActiveCash,
            onDismiss = { accountToEdit = null },
            onSave = { updatedAccount ->
                viewModel.updateAccount(updatedAccount) { res ->
                    if (res.isSuccess) {
                        accountToEdit = null
                        if (accountToViewDetails?.id == updatedAccount.id) {
                            accountToViewDetails = updatedAccount
                        }
                    }
                }
            }
        )
    }

    // Edit Loan Dialog
    loanToEdit?.let { loan ->
        com.example.ui.dialogs.EditLoanDialog(
            loan = loan,
            language = language,
            onDismiss = { loanToEdit = null },
            onSave = { updatedLoan ->
                viewModel.updateLoan(updatedLoan)
                loanToEdit = null
                if (loanToViewDetails?.id == updatedLoan.id) {
                    loanToViewDetails = updatedLoan
                }
            }
        )
    }

    // Set Budget Sheet
    if (showSetBudgetDialog) {
        SetBudgetDialog(
            categories = categories,
            currentMonthYear = viewModel.currentMonthYear,
            language = language,
            onDismiss = { showSetBudgetDialog = false },
            onSave = { categoryId, amount ->
                viewModel.setBudget(
                    categoryId = categoryId,
                    monthYear = viewModel.currentMonthYear,
                    amount = amount
                )
                toast?.showSaved(isBn)
            }
        )
    }

    // Add Savings Goal Sheet
    if (showAddGoalDialog) {
        AddSavingsGoalDialog(
            language = language,
            onDismiss = { showAddGoalDialog = false },
            onSave = { name, nameBn, target ->
                viewModel.addSavingsGoal(
                    name = name,
                    nameBn = nameBn,
                    targetAmount = target
                )
                toast?.showSaved(isBn)
            }
        )
    }
    }

    // UID / QR P2P Payment Requests Sheet (generate QR with amount, import, balance-checked accept/decline)
    if (showP2pRequestsSheet) {
        P2pRequestsSheet(
            accounts = accounts,
            accountBalances = accountBalances,
            requests = allP2pRequests,
            myUserId = activeProfile.userId.ifBlank { "USR-LOCAL" },
            language = language,
            onDismiss = { showP2pRequestsSheet = false },
            onCreateRequest = { targetUid, amount, note, accountId, onComplete ->
                viewModel.createPaymentRequest(
                    targetUserId = targetUid,
                    amount = amount,
                    note = note,
                    accountId = accountId,
                    onComplete = onComplete
                )
            },
            onImportQrPayload = { rawQr, onComplete ->
                viewModel.importP2pQrRequest(rawQr, onComplete)
            },
            onAcceptRequest = { requestId, payerAccountId, note, onResult ->
                viewModel.acceptPaymentRequest(
                    requestId = requestId,
                    payerAccountId = payerAccountId,
                    note = note,
                    onResult = onResult
                )
            },
            onDeclineRequest = { requestId, reason, onComplete ->
                viewModel.declinePaymentRequest(
                    requestId = requestId,
                    reason = reason,
                    onComplete = onComplete
                )
            }
        )
    }

    // Security & Biometric Settings Dialog
    if (showSecurityDialog) {
        SecurityDialog(
            language = language,
            isBiometricEnabled = isBiometricEnabled,
            canManageBackups = canManageBackups,
            onBiometricToggled = { enabled ->
                isBiometricEnabled = enabled
                toast?.show(
                    if (enabled) {
                        if (isBn) "বায়োমেট্রিক লক চালু হয়েছে" else "Biometric lock enabled"
                    } else {
                        if (isBn) "বায়োমেট্রিক লক বন্ধ হয়েছে" else "Biometric lock disabled"
                    }
                )
            },
            onLockNow = {
                isAppLocked = true
            },
            onOpenBackupRestore = {
                if (canManageBackups) showBackupRestoreDialog = true
            },
            onSaveCredentialSecurity = { pw, ssh, onResult ->
                familyViewModel.saveCredentialSecurity(pw, ssh, onResult)
            },
            onDismiss = { showSecurityDialog = false }
        )
    }

    // Encrypted Local Backup & Restore Dialog
    if (showBackupRestoreDialog && canManageBackups) {
        BackupRestoreDialog(
            language = language,
            onCreateSnapshot = { viewModel.getBackupSnapshot() },
            onRestoreSnapshot = { snapshot -> viewModel.restoreBackupSnapshot(snapshot) },
            onDismiss = { showBackupRestoreDialog = false }
        )
    }

    // GitHub Releases In-App Update Checker Dialog
    if (showAppUpdateDialog) {
        AppUpdateDialog(
            language = language,
            initialRelease = latestReleaseInfo,
            buildConfigRepo = BuildConfig.GITHUB_RELEASES_REPO,
            onReleaseChecked = { info -> latestReleaseInfo = info },
            onDismiss = { showAppUpdateDialog = false }
        )
    }

    // Auto-Sync Hub (Real-time Bank/MFS Notification Sync)
    if (showAutoSyncDialog && canConfigureAutoSync) {
        AutoSyncDialog(
            language = language,
            isListenerGranted = isListenerGranted,
            pendingItems = pendingTransactions,
            allPendingItems = allPendingTransactions,
            accounts = accounts,
            accountBalances = accountBalances,
            categories = categories,
            onApprovePending = { pending, accountId, categoryId, toAccountId, bypass, onResult ->
                viewModel.approvePendingTransaction(
                    pending = pending,
                    accountId = accountId,
                    categoryId = categoryId,
                    toAccountId = toAccountId,
                    bypassBalanceCheck = bypass,
                    onResult = onResult
                )
            },
            onReconcilePending = { pending, accountId, categoryId, onResult ->
                viewModel.reconcileAndApprovePending(
                    pending = pending,
                    accountId = accountId,
                    categoryId = categoryId,
                    onResult = onResult
                )
            },
            onUndoPending = { pending, onDone ->
                viewModel.undoPendingTransaction(pending, onDone)
            },
            onDismissPending = { pending -> viewModel.dismissPendingTransaction(pending) },
            onApproveAllMatched = { onDone -> viewModel.approveAllMatchedPending(onDone) },
            onClearProcessed = { viewModel.clearProcessedPendingTransactions() },
            onIngestRawMessage = { sender, body, onResult ->
                viewModel.ingestRawBankMessage(sender, body, onResult)
            },
            onDismiss = { showAutoSyncDialog = false }
        )
    }
}

@Composable
fun BudgetsAndReportsCombinedScreen(
    budgets: List<com.example.data.model.Budget>,
    savingsGoals: List<SavingsGoal>,
    categories: List<com.example.data.model.Category>,
    transactions: List<com.example.data.model.Transaction>,
    accounts: List<Account>,
    monthlySummary: com.example.ui.MonthlySummary,
    currentMonthYear: String,
    language: AppLanguage,
    initialSubTab: Int = 0,
    onSetBudgetClick: () -> Unit,
    onAddGoalClick: () -> Unit,
    onAdjustGoal: (SavingsGoal, Double) -> Unit,
    onDeleteBudget: (com.example.data.model.Budget) -> Unit,
    onDeleteGoal: (SavingsGoal) -> Unit
) {
    var subTab by remember(initialSubTab) { mutableStateOf(initialSubTab) } // 0: Reports & CSV, 1: Budgets & Goals

    Column(modifier = Modifier.fillMaxSize()) {
        // Sub-tabs row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                .padding(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (subTab == 0) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .clickable { subTab = 0 }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = Strings.reports(language),
                    color = if (subTab == 0) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (subTab == 1) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .clickable { subTab = 1 }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = Strings.budgetsAndGoals(language),
                    color = if (subTab == 1) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
        }

        if (subTab == 0) {
            ReportsScreen(
                monthlySummary = monthlySummary,
                transactions = transactions,
                categories = categories,
                accounts = accounts,
                language = language
            )
        } else {
            BudgetsGoalsScreen(
                budgets = budgets,
                savingsGoals = savingsGoals,
                categories = categories,
                transactions = transactions,
                currentMonthYear = currentMonthYear,
                language = language,
                onSetBudgetClick = onSetBudgetClick,
                onAddGoalClick = onAddGoalClick,
                onAdjustGoal = onAdjustGoal,
                onDeleteBudget = onDeleteBudget,
                onDeleteGoal = onDeleteGoal
            )
        }
    }
}
