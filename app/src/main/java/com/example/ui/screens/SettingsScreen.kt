package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import com.example.BuildConfig
import com.example.ui.components.LocalSuccessToast
import com.example.ui.dialogs.LanguagePickerDialog
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.LoanOrange
import com.example.ui.theme.TransferBlue
import com.example.util.AppLanguage
import com.example.util.AppThemeMode
import com.example.util.CurrencyFormatter
import com.example.util.Strings
import com.example.util.UserProfile

@Composable
fun SettingsScreen(
    language: AppLanguage,
    themeMode: AppThemeMode,
    hideBalances: Boolean,
    isBiometricEnabled: Boolean,
    isPinEnabled: Boolean,
    isListenerGranted: Boolean,
    pendingReviewCount: Int,
    upcomingBillsCount: Int = 0,
    activeWalletsCount: Int = 0,
    archivedWalletsCount: Int = 0,
    updateAvailable: Boolean = false,
    onSelectTheme: (AppThemeMode) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleHideBalances: () -> Unit,
    onOpenManageWallets: () -> Unit = {},
    onOpenLoans: () -> Unit,
    onOpenReports: () -> Unit = {},
    onOpenBudgets: () -> Unit,
    onOpenRecurringBills: () -> Unit = {},
    onOpenAppUpdates: () -> Unit = {},
    onOpenReviewInbox: () -> Unit,
    onOpenFamily: () -> Unit = {},
    onOpenSecurity: () -> Unit,
    onOpenBackupRestore: () -> Unit,
    onOpenWelcome: () -> Unit = {},
    onOpenThemeStudio: () -> Unit = {},
    onOpenCardDesigner: () -> Unit = {},
    profile: UserProfile? = null,
    isSignedIn: Boolean = false,
    isSuperAdmin: Boolean = false,
    verifiedRole: com.example.cloud.AppAccessRole? = null,
    onOpenProfile: () -> Unit = {},
    onLogoutConfirmed: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isBn = language == AppLanguage.BN
    val toast = LocalSuccessToast.current
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showLanguagePickerDialog by remember { mutableStateOf(false) }

    val isMemberRestricted = com.example.util.RoleAccessPolicy.isMemberRestricted(verifiedRole)
    val canCustomizeStudio = com.example.util.RoleAccessPolicy.canCustomizeStudio(verifiedRole)
    val canManageWallets = com.example.util.RoleAccessPolicy.canManageWallets(verifiedRole)
    val canConfigureAutoSync = com.example.util.RoleAccessPolicy.canConfigureAutoSync(verifiedRole)
    val canManageBackups = com.example.util.RoleAccessPolicy.canManageSecurityBackups(verifiedRole)
    val showAccessPortal = com.example.util.RoleAccessPolicy.canViewAdminPortalShortcut(isSignedIn, isSuperAdmin)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("settings_screen"),
        contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Account / Profile Hero Card (matches the Profile screen header; tap to open full profile & edit)
        if (profile != null) {
            item {
                ProfileIdentityHeroCard(
                    profile = profile,
                    isBn = isBn,
                    avatarSizeDp = 62,
                    showCameraBadge = false,
                    onCardClick = onOpenProfile,
                    modifier = Modifier.testTag("settings_open_profile")
                )
            }
        }

        if (com.example.util.RoleAccessPolicy.isAdminReadOnly(verifiedRole)) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("settings_admin_readonly_banner"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (isBn) {
                                "অ্যাডমিন রোল (Read-Only): আপনি নিজের ব্যালেন্স, পরিবারের তথ্য, অ্যাক্টিভিটি ও ব্যক্তিগত সেটিংস দেখতে পারবেন। সিস্টেম, ওয়ালেট ও রোল পরিবর্তন শুধুমাত্র SUPER_ADMIN করতে পারবেন।"
                            } else {
                                "Admin Role (Read-Only): You can view your separate balance, family details, activity & personal settings. Editing controls are reserved exclusively for SUPER_ADMIN."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        } else if (isMemberRestricted) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("settings_member_role_banner"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (isBn) {
                                "সদস্য রোল (Member): আপনি অনুমোদিত ড্যাশবোর্ড, লেনদেন ও ফ্যামিলি হাব ব্যবহার করতে পারবেন। ওয়ালেট ব্যবস্থাপনা, থিম স্টুডিও, অটো-সিঙ্ক ও ব্যাকআপ শুধুমাত্র SUPER_ADMIN-এর জন্য সীমাবদ্ধ।"
                            } else {
                                "Member Role: Scoped to personal dashboard, transactions & Family Hub. Wallet admin, Theme Studio, Auto-Sync & Backup export are restricted to SUPER_ADMIN."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        // 2. Preferences (Theme Mode, Language, Privacy)
        item {
            SettingsSectionCard(
                title = Strings.pick(
                    language,
                    en = "Preferences",
                    bn = "পছন্দ ও ডিসপ্লে",
                    hi = "प्राथमिकताएं",
                    de = "Einstellungen",
                    fr = "Préférences",
                    it = "Preferenze",
                    es = "Preferencias",
                    ar = "التفضيلات"
                ),
                icon = Icons.Default.SettingsBrightness
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeModeOption(
                        label = Strings.themeSystem(language),
                        icon = Icons.Default.SettingsBrightness,
                        selected = themeMode == AppThemeMode.SYSTEM,
                        onClick = {
                            onSelectTheme(AppThemeMode.SYSTEM)
                            toast?.show(if (isBn) "সিস্টেম থিম সক্রিয়" else "System theme applied")
                        },
                        testTag = "theme_system_button",
                        modifier = Modifier.weight(1f)
                    )
                    ThemeModeOption(
                        label = Strings.themeLight(language),
                        icon = Icons.Default.LightMode,
                        selected = themeMode == AppThemeMode.LIGHT,
                        onClick = {
                            onSelectTheme(AppThemeMode.LIGHT)
                            toast?.show(if (isBn) "লাইট থিম সক্রিয়" else "Light theme applied")
                        },
                        testTag = "theme_light_button",
                        modifier = Modifier.weight(1f)
                    )
                    ThemeModeOption(
                        label = Strings.themeDark(language),
                        icon = Icons.Default.DarkMode,
                        selected = themeMode == AppThemeMode.DARK,
                        onClick = {
                            onSelectTheme(AppThemeMode.DARK)
                            toast?.show(if (isBn) "ডার্ক থিম সক্রিয়" else "Dark theme applied")
                        },
                        testTag = "theme_dark_button",
                        modifier = Modifier.weight(1f)
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                )

                // Multi-language selector (Bangla, English, Hindi, German, French, Italian, Spanish, Arabic)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showLanguagePickerDialog = true }
                            .padding(vertical = 4.dp)
                            .testTag("settings_open_language_picker"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Language,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = Strings.pick(
                                    language,
                                    en = "Language",
                                    bn = "ভাষা",
                                    hi = "भाषा",
                                    de = "Sprache",
                                    fr = "Langue",
                                    it = "Lingua",
                                    es = "Idioma",
                                    ar = "اللغة"
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = language.nativeName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AppLanguage.entries.forEach { langOption ->
                            LanguagePill(
                                text = langOption.nativeName,
                                selected = language == langOption,
                                onClick = {
                                    onSelectLanguage(langOption)
                                    toast?.show(
                                        Strings.pick(
                                            langOption,
                                            en = "Language set to ${langOption.englishName}",
                                            bn = "ভাষা বাংলায় সেভ হয়েছে",
                                            hi = "भाषा हिन्दी पर सेट की गई",
                                            de = "Sprache auf Deutsch eingestellt",
                                            fr = "Langue définie sur Français",
                                            it = "Lingua impostata su Italiano",
                                            es = "Idioma cambiado a Español",
                                            ar = "تم تعيين اللغة إلى العربية"
                                        )
                                    )
                                },
                                testTag = "settings_lang_${langOption.code}"
                            )
                        }
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                )

                // Hide balances privacy switch
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onToggleHideBalances),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (hideBalances) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (isBn) "ব্যালেন্স গোপন রাখুন" else "Hide Balances",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (isBn) "ড্যাশবোর্ড ও ওয়ালেটে টাকার পরিমাণ লুকান" else "Mask amounts on Dashboard & Wallets",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = hideBalances,
                        onCheckedChange = {
                            onToggleHideBalances()
                            toast?.show(
                                if (!hideBalances) {
                                    if (isBn) "ব্যালেন্স গোপন করা হয়েছে" else "Balances hidden"
                                } else {
                                    if (isBn) "ব্যালেন্স দৃশ্যমান" else "Balances visible"
                                }
                            )
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("settings_hide_balances_switch")
                    )
                }
            }
        }

        // 3. Personalization (Theme Studio & Card Designer — hidden for FAMILY_MEMBER)
        if (canCustomizeStudio) {
            item {
                SettingsSectionCard(
                    title = Strings.appearance(language),
                    icon = Icons.Default.Palette
                ) {
                    SettingsRowItem(
                        icon = Icons.Default.Palette,
                        iconTint = MaterialTheme.colorScheme.primary,
                        title = if (isBn) "থিম স্টুডিও" else "Theme Studio",
                        subtitle = if (isBn) "কার্ড ম্যাটেরিয়াল, অ্যাকসেন্ট, রাউন্ডনেস ও ফন্ট সাইজ" else "Card materials, accents, roundness & font scale",
                        onClick = onOpenThemeStudio,
                        testTag = "settings_open_theme_studio"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    SettingsRowItem(
                        icon = Icons.Default.CreditCard,
                        iconTint = TransferBlue,
                        title = if (isBn) "মাই কার্ড ডিজাইনার" else "My Card Designer",
                        subtitle = if (isBn) "প্রতিটি ব্যাংক ও MFS অ্যাকাউন্টের আলাদা কার্ড স্টাইল" else "Custom card styling per bank, MFS & cash wallet",
                        onClick = onOpenCardDesigner,
                        testTag = "settings_open_card_designer"
                    )
                }
            }
        }

        // 4. Finance Tools
        item {
            SettingsSectionCard(
                title = if (isBn) "ফাইন্যান্স টুলস" else "Finance Tools",
                icon = Icons.Default.PieChart
            ) {
                if (canManageWallets) {
                    SettingsRowItem(
                        icon = Icons.Default.AccountBalanceWallet,
                        iconTint = EmeraldPrimary,
                        title = if (isBn) "ওয়ালেট ব্যবস্থাপনা" else "Manage Wallets",
                        subtitle = if (isBn) {
                            val archSuffix = if (archivedWalletsCount > 0) " • ${CurrencyFormatter.toBengaliDigits(archivedWalletsCount.toString())} আর্কাইভ" else ""
                            "যোগ, সম্পাদনা, আর্কাইভ বা মুছুন (${CurrencyFormatter.toBengaliDigits(activeWalletsCount.toString())} সক্রিয়$archSuffix)"
                        } else {
                            val archSuffix = if (archivedWalletsCount > 0) " • $archivedWalletsCount archived" else ""
                            "Add, edit, archive or remove wallets ($activeWalletsCount active$archSuffix)"
                        },
                        onClick = onOpenManageWallets,
                        testTag = "settings_open_manage_wallets"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                }
                SettingsRowItem(
                    icon = Icons.Default.EventRepeat,
                    iconTint = LoanOrange,
                    title = if (isBn) "পুনরাবৃত্ত বিল ও EMI রিমাইন্ডার" else "Recurring Bills & EMI",
                    subtitle = if (isBn) "ভাড়া, ইউটিলিটি ও কিস্তির অটো রিমাইন্ডার" else "Rent, utilities & EMI due-date reminders",
                    badgeCount = upcomingBillsCount,
                    onClick = onOpenRecurringBills,
                    testTag = "settings_open_recurring_bills"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                SettingsRowItem(
                    icon = Icons.Default.PieChart,
                    iconTint = MaterialTheme.colorScheme.primary,
                    title = Strings.budgetsAndGoals(language),
                    subtitle = if (isBn) "মাসিক বাজেট, সতর্কতা ও সঞ্চয় লক্ষ্য" else "Monthly limits, alerts & savings goals",
                    onClick = onOpenBudgets,
                    testTag = "settings_open_budgets"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                SettingsRowItem(
                    icon = Icons.Default.Handshake,
                    iconTint = LoanOrange,
                    title = Strings.loansAndDebts(language),
                    subtitle = if (isBn) "ধার দেওয়া, ঋণ ও কিস্তি পরিশোধ" else "Track money lent, borrowed & repayments",
                    onClick = onOpenLoans,
                    testTag = "settings_open_loans"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                SettingsRowItem(
                    icon = Icons.Default.BarChart,
                    iconTint = TransferBlue,
                    title = Strings.reports(language),
                    subtitle = if (isBn) "চার্ট, মাসিক বিশ্লেষণ, PDF ও CSV এক্সপোর্ট" else "Charts, analytics, PDF & CSV exports",
                    onClick = onOpenReports,
                    testTag = "settings_open_reports"
                )
                if (canConfigureAutoSync) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    SettingsRowItem(
                        icon = Icons.Default.NotificationsActive,
                        iconTint = if (isListenerGranted) IncomeGreen else TransferBlue,
                        title = Strings.reviewInbox(language),
                        subtitle = if (isListenerGranted) {
                            if (isBn) "নোটিফিকেশন অ্যাক্সেস চালু • অফলাইন পার্সিং" else "Listener active • On-device alert parsing"
                        } else {
                            if (isBn) "অনুমতি দিলে ব্যাংক ও MFS অ্যালার্ট আসবে" else "Enable access to detect bank & MFS alerts"
                        },
                        badgeCount = pendingReviewCount,
                        onClick = onOpenReviewInbox,
                        testTag = "settings_open_review_inbox"
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                SettingsRowItem(
                    icon = Icons.Default.Group,
                    iconTint = EmeraldPrimary,
                    title = if (isBn) "ফ্যামিলি হাব" else "Family Hub",
                    subtitle = if (isBn) "শেয়ার্ড ওয়ালেট, সদস্য ও অ্যালাউন্স (অটো-সিঙ্ক চালু)" else "Shared wallets, members & allowances (auto-synced)",
                    onClick = onOpenFamily,
                    testTag = "settings_open_family"
                )
            }
        }

        // 5. Security & Data
        item {
            SettingsSectionCard(
                title = if (isBn) "নিরাপত্তা ও ব্যাকআপ" else "Security & Data",
                icon = Icons.Default.Security
            ) {
                val lockStatus = when {
                    isBiometricEnabled && isPinEnabled -> if (isBn) "বায়োমেট্রিক ও পিন সক্রিয়" else "Biometric & PIN enabled"
                    isBiometricEnabled -> if (isBn) "বায়োমেট্রিক লক সক্রিয়" else "Biometric lock enabled"
                    isPinEnabled -> if (isBn) "পিন লক সক্রিয়" else "PIN lock enabled"
                    else -> if (isBn) "লক বন্ধ আছে" else "App lock disabled"
                }
                SettingsRowItem(
                    icon = if (isBiometricEnabled || isPinEnabled) Icons.Default.Lock else Icons.Default.Security,
                    iconTint = if (isBiometricEnabled || isPinEnabled) IncomeGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                    title = Strings.securitySettings(language),
                    subtitle = lockStatus,
                    onClick = onOpenSecurity,
                    testTag = "settings_open_security"
                )
                if (canManageBackups) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    SettingsRowItem(
                        icon = Icons.Default.Storage,
                        iconTint = TransferBlue,
                        title = if (isBn) "এনক্রিপ্টেড ব্যাকআপ ও রিস্টোর" else "Encrypted Backup & Restore",
                        subtitle = if (isBn) "AES-256-GCM পাসওয়ার্ড-সুরক্ষিত অফলাইন ফাইল" else "AES-256-GCM encrypted offline .fmbak file",
                        onClick = onOpenBackupRestore,
                        testTag = "settings_open_backup"
                    )
                }
                if (showAccessPortal) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    SettingsRowItem(
                        icon = Icons.Default.AdminPanelSettings,
                        iconTint = EmeraldPrimary,
                        title = if (isSuperAdmin) {
                            if (isBn) "সুপার অ্যাডমিন কনসোল" else "Super Admin Console"
                        } else {
                            if (isBn) "অ্যাক্সেস পোর্টাল ও লগইন" else "Access Portal & Sign In"
                        },
                        subtitle = if (isSuperAdmin) {
                            if (isBn) "অ্যাপ আইকন, থিম ও ফ্যামিলি ম্যানেজমেন্ট" else "App icon, global theme & family controls"
                        } else {
                            if (isBn) "সাইন ইন করে ক্লাউড ও রোল অ্যাক্সেস চালু করুন" else "Sign in for cloud sync and role dashboard"
                        },
                        onClick = onOpenWelcome,
                        testTag = "settings_open_welcome"
                    )
                }
            }
        }

        // 6. App Updates (About My Finance section removed per user request)
        item {
            SettingsSectionCard(
                title = if (isBn) "অ্যাপ আপডেট" else "App Updates",
                icon = Icons.Default.SystemUpdate
            ) {
                val versionLabel = if (isBn) {
                    "v${CurrencyFormatter.toBengaliDigits(BuildConfig.VERSION_NAME)}"
                } else {
                    "v${BuildConfig.VERSION_NAME}"
                }
                SettingsRowItem(
                    icon = Icons.Default.SystemUpdate,
                    iconTint = if (updateAvailable) IncomeGreen else MaterialTheme.colorScheme.primary,
                    title = if (isBn) "আপডেট চেক করুন" else "Check for Updates",
                    subtitle = if (updateAvailable) {
                        if (isBn) "নতুন সংস্করণ ইন-অ্যাপ ডাউনলোডের জন্য প্রস্তুত (বর্তমান: $versionLabel)"
                        else "New version ready for in-app update (current: $versionLabel)"
                    } else {
                        if (isBn) "বর্তমান সংস্করণ: $versionLabel" else "Current version: $versionLabel"
                    },
                    badgeCount = if (updateAvailable) 1 else 0,
                    onClick = onOpenAppUpdates,
                    testTag = "settings_open_app_updates"
                )
            }
        }
        // Logout Action
        item {
            Button(
                onClick = { showLogoutDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("settings_logout_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isBn) "লগআউট করুন" else "Log Out",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (showLanguagePickerDialog) {
        LanguagePickerDialog(
            selectedLanguage = language,
            onSelectLanguage = { chosen ->
                onSelectLanguage(chosen)
                toast?.show(
                    Strings.pick(
                        chosen,
                        en = "Language set to ${chosen.englishName}",
                        bn = "ভাষা বাংলায় সেভ হয়েছে",
                        hi = "भाषा हिन्दी पर सेट की गई",
                        de = "Sprache auf Deutsch eingestellt",
                        fr = "Langue définie sur Français",
                        it = "Lingua impostata su Italiano",
                        es = "Idioma cambiado a Español",
                        ar = "تم تعيين اللغة إلى العربية"
                    )
                )
            },
            onDismiss = { showLanguagePickerDialog = false }
        )
    }

    if (showLogoutDialog) {
        LogoutConfirmDialog(
            isBn = isBn,
            onConfirm = {
                showLogoutDialog = false
                onLogoutConfirmed()
            },
            onDismiss = { showLogoutDialog = false }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun ThemeModeOption(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val bg = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    val fg = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 6.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = fg,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = fg,
            maxLines = 1
        )
    }
}

@Composable
private fun LanguagePill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsRowItem(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    badgeCount: Int = 0,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(iconTint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (badgeCount > 0) {
                Badge {
                    Text(if (badgeCount > 9) "9+" else badgeCount.toString())
                }
                Spacer(modifier = Modifier.width(6.dp))
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
