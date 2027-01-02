package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.cloud.AdminAuthState
import com.example.domain.Money
import com.example.ui.AdminViewModel
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldPrimaryBright
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.LoanOrange
import com.example.ui.theme.TransferBlue
import com.example.util.AppLanguage
import com.example.util.CurrencyFormatter

import com.example.ui.components.LocalSuccessToast
import com.example.ui.theme.AppIconBrandingManager
import com.example.ui.theme.ThemeStudioManager

@Composable
fun AdminConsoleScreen(
    adminViewModel: AdminViewModel,
    language: AppLanguage,
    onExitToWelcome: () -> Unit,
    themeManager: ThemeStudioManager? = null,
    brandingManager: AppIconBrandingManager? = null,
    superAdminOwnBalance: Double = 0.0,
    modifier: Modifier = Modifier
) {
    val isBn = language == AppLanguage.BN
    val authState by adminViewModel.authState.collectAsStateWithLifecycle()
    val isLoading by adminViewModel.isLoading.collectAsStateWithLifecycle()
    val statusMessage by adminViewModel.statusMessage.collectAsStateWithLifecycle()
    val systemStatus by adminViewModel.systemStatus.collectAsStateWithLifecycle()
    val families by adminViewModel.families.collectAsStateWithLifecycle()
    val selectedOverview by adminViewModel.selectedOverview.collectAsStateWithLifecycle()
    val auditLogs by adminViewModel.auditLogs.collectAsStateWithLifecycle()
    val users by adminViewModel.users.collectAsStateWithLifecycle()
    val latestInviteCode by adminViewModel.latestInviteCode.collectAsStateWithLifecycle()
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current

    var activeTab by remember { mutableIntStateOf(0) } // 0: Overview, 1: Families, 2: Audit Log, 3: Themes (optional), 4/3: Users
    var localThemeBanner by remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    var showCreateFamilyDialog by remember { androidx.compose.runtime.mutableStateOf(false) }
    var showExitConfirmDialog by remember { androidx.compose.runtime.mutableStateOf(false) }
    var newFamilyName by remember { androidx.compose.runtime.mutableStateOf("") }
    var newFamilyCurrency by remember { androidx.compose.runtime.mutableStateOf("BDT") }
    val toast = LocalSuccessToast.current

    LaunchedEffect(Unit) {
        adminViewModel.refreshDashboard()
    }

    BackHandler {
        if (selectedOverview != null) {
            adminViewModel.clearSelectedFamily()
        } else if (authState is AdminAuthState.Authorized) {
            showExitConfirmDialog = true
        } else {
            onExitToWelcome()
        }
    }

    val tabs = if (isBn) {
        if (themeManager != null) listOf("ওভারভিউ", "পরিবার", "অডিট লগ", "থিম কন্ট্রোল", "ইউজার")
        else listOf("সিস্টেম ওভারভিউ", "সব পরিবার", "অডিট লগ", "ইউজার")
    } else {
        if (themeManager != null) listOf("Overview", "Families", "Audit Log", "Themes", "Users")
        else listOf("Overview", "Families", "Audit Log", "Users")
    }
    val usersTabIndex = if (themeManager != null) 4 else 3

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp)
            .testTag("admin_console_screen"),
        contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Super Admin Header Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(DeepNavy, Color(0xFF1E3A5F), EmeraldPrimary)))
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                IconButton(
                                    onClick = {
                                        if (authState is AdminAuthState.Authorized) {
                                            showExitConfirmDialog = true
                                        } else {
                                            onExitToWelcome()
                                        }
                                    }
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (isBn) "সুপার অ্যাডমিন কনসোল" else "Super Admin",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    val emailLabel = (authState as? AdminAuthState.Authorized)?.emailMasked ?: "Verifying..."
                                    Text(
                                        text = "SUPER_ADMIN • $emailLabel",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Row {
                                IconButton(onClick = { adminViewModel.refreshDashboard() }, modifier = Modifier.testTag("admin_refresh_button")) {
                                    Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color.White)
                                }
                                IconButton(
                                    onClick = { adminViewModel.signOut(onSignedOut = onExitToWelcome) },
                                    modifier = Modifier.testTag("admin_signout_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign Out", tint = Color.White)
                                }
                            }
                        }

                        Surface(
                            color = Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Shield, contentDescription = null, tint = Color(0xFFFDE68A), modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isBn) {
                                        "স্বচ্ছতা নীতি: প্রতিটি অ্যাডমিন প্রবেশ ও পরিবর্তন অপরিবর্তনীয় অডিট লগে সংরক্ষিত হয়।"
                                    } else {
                                        "All admin views & changes are recorded in immutable server audit logs."
                                    },
                                    fontSize = 11.sp,
                                    color = Color.White
                                )
                            }
                        }

                        if (!statusMessage.isNullOrBlank()) {
                            Surface(
                                color = Color.White.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(statusMessage.orEmpty(), color = Color.White, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                    TextButton(onClick = { adminViewModel.clearMessage() }) {
                                        Text("OK", color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isLoading) {
            item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
        }

        if (authState !is AdminAuthState.Authorized) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (isBn) "অ্যাডমিন অনুমোদন নেই" else "Admin Authorization Required",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            text = when (val s = authState) {
                                is AdminAuthState.Denied -> s.message
                                is AdminAuthState.NotConfigured -> s.reason
                                else -> if (isBn) "অনুগ্রহ করে SUPER_ADMIN হিসেবে পুনরায় লগইন করুন।" else "Please sign in with a verified SUPER_ADMIN account."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Button(onClick = onExitToWelcome) {
                            Text(if (isBn) "লগইন স্ক্রিনে ফিরুন" else "Return to Welcome Screen")
                        }
                    }
                }
            }
        } else {
            // Console Tabs
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tabs.forEachIndexed { idx, label ->
                        FilterChip(
                            selected = activeTab == idx,
                            onClick = {
                                activeTab = idx
                                if (idx != 1) adminViewModel.clearSelectedFamily()
                            },
                            label = { Text(label) },
                            modifier = Modifier.testTag("admin_tab_$idx")
                        )
                    }
                }
            }

            if (activeTab == 3 && themeManager != null) {
                if (!localThemeBanner.isNullOrBlank()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = localThemeBanner.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
                item {
                    AdminThemeControlContent(
                        themeManager = themeManager,
                        language = language,
                        onActionMessage = { localThemeBanner = it },
                        brandingManager = brandingManager,
                        onPolicyChanged = { adminViewModel.pushGlobalTheme(themeManager) }
                    )
                }
            }

            when (activeTab) {
                0 -> {
                    item {
                        val s = systemStatus
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                AdminKpiCard(Icons.Default.Group, EmeraldPrimary, (s?.totalFamilies ?: 0L).toString(), if (isBn) "নিবন্ধিত পরিবার" else "Families", Modifier.weight(1f))
                                AdminKpiCard(Icons.Default.CheckCircle, TransferBlue, (s?.totalProfiles ?: 0L).toString(), if (isBn) "ইউজার প্রোফাইল" else "Profiles", Modifier.weight(1f))
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                AdminKpiCard(Icons.Default.Devices, IncomeGreen, (s?.activeDevices ?: 0L).toString(), if (isBn) "সক্রিয় ডিভাইস" else "Active Devices", Modifier.weight(1f))
                                AdminKpiCard(Icons.Default.Block, ExpenseRed, (s?.revokedDevices ?: 0L).toString(), if (isBn) "রিভোকড ডিভাইস" else "Revoked Devices", Modifier.weight(1f))
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                AdminKpiCard(Icons.Default.AccountBalanceWallet, LoanOrange, ((s?.pendingAllowances ?: 0L) + (s?.pendingRequests ?: 0L)).toString(), if (isBn) "অপেক্ষমান অনুরোধ" else "Pending Flow", Modifier.weight(1f))
                                AdminKpiCard(Icons.Default.History, MaterialTheme.colorScheme.primary, (s?.adminAuditCount ?: 0L).toString(), if (isBn) "অডিট রেকর্ড" else "Audit Records", Modifier.weight(1f))
                            }
                        }
                    }
                    // Strictly separated balances: Super Admin's own balance vs each Admin/Family Owner balance
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_separate_balances_card"),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = if (isBn) "আলাদা ব্যালেন্সের হিসাব (সংযুক্ত নয়)" else "Separate Balances (Not Merged)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isBn) {
                                        "সুপার অ্যাডমিনের নিজস্ব ব্যালেন্স এবং প্রতিটি অ্যাডমিন/পরিবারের ব্যালেন্স সম্পূর্ণ আলাদা রাখা হয়।"
                                    } else {
                                        "Super Admin's personal balance and each Admin/Family Owner's balance are kept strictly separate."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Surface(
                                    color = EmeraldPrimary.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (isBn) "সুপার অ্যাডমিনের নিজস্ব ব্যালেন্স" else "Super Admin Own Balance",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = EmeraldPrimary
                                            )
                                            Text(
                                                text = if (isBn) "অন্য কোনো অ্যাডমিনের ব্যালেন্স যোগ করা হয়নি" else "Isolated from all family/admin balances",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = CurrencyFormatter.format(superAdminOwnBalance, isBn),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = EmeraldPrimary,
                                            modifier = Modifier.testTag("super_admin_own_balance_value")
                                        )
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                if (families.isEmpty()) {
                                    Text(
                                        text = if (isBn) "কোনো অ্যাডমিন/পরিবার নিবন্ধিত নেই।" else "No separate Admin/Family accounts registered yet.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    families.forEach { fam ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    activeTab = 1
                                                    adminViewModel.openFamilyOverview(fam.id)
                                                }
                                                .padding(horizontal = 8.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${fam.ownerName} • ${fam.name}",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = if (isBn) "আলাদা ব্যালেন্স • ${fam.activeMemberCount} সদস্য" else "Separate • ${fam.activeMemberCount} member(s)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = CurrencyFormatter.format(Money.fromPoysha(fam.sharedBalancePoysha), isBn),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = TransferBlue
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    val overview = selectedOverview
                    if (overview == null) {
                        item {
                            Button(
                                onClick = { showCreateFamilyDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_open_create_family_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isBn) "নতুন পরিবার তৈরি করুন (Admin)" else "Create New Family (Admin Only)")
                            }
                        }
                        if (families.isEmpty()) {
                            item {
                                Text(
                                    text = if (isBn) "কোনো নিবন্ধিত পরিবার পাওয়া যায়নি। উপরে 'নতুন পরিবার তৈরি করুন' চাপুন।" else "No registered families yet. Tap Create New Family above.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        } else {
                            items(families, key = { it.id }) { fam ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { adminViewModel.openFamilyOverview(fam.id) }
                                        .testTag("admin_family_${fam.id}"),
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(fam.name, fontWeight = FontWeight.Bold)
                                            Text(
                                                text = "Owner: ${fam.ownerName} • ${fam.activeMemberCount} member(s) • ${fam.sharedWalletCount} wallet(s)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = CurrencyFormatter.format(Money.fromPoysha(fam.sharedBalancePoysha), isBn),
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        item {
                            OutlinedButton(onClick = { adminViewModel.clearSelectedFamily() }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isBn) "সব পরিবারে ফিরুন" else "All Families")
                            }
                        }
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(overview.familyName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "Tx: ${overview.transactionCount} • Pending Allowances: ${overview.pendingAllowances} • Requests: ${overview.pendingRequests}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = { adminViewModel.createFamilyInvite(overview.familyId, role = "OWNER", expiresInHours = 48) },
                                            enabled = !isLoading,
                                            modifier = Modifier.weight(1f).testTag("admin_invite_owner_button")
                                        ) {
                                            Text(if (isBn) "ওনার আমন্ত্রণ" else "Invite Owner", maxLines = 1)
                                        }
                                        OutlinedButton(
                                            onClick = { adminViewModel.createFamilyInvite(overview.familyId, role = "MEMBER", expiresInHours = 48) },
                                            enabled = !isLoading,
                                            modifier = Modifier.weight(1f).testTag("admin_invite_member_button")
                                        ) {
                                            Text(if (isBn) "সদস্য আমন্ত্রণ" else "Invite Member", maxLines = 1)
                                        }
                                    }
                                    latestInviteCode?.let { (role, code) ->
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = if (isBn) "$role এককালীন আমন্ত্রণ কোড (৪৮ ঘন্টা)" else "$role Single-Use Code (48h)",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                                    )
                                                    Text(
                                                        text = code,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.testTag("admin_generated_invite_code")
                                                    )
                                                }
                                                TextButton(
                                                    onClick = {
                                                        clipboard.setText(androidx.compose.ui.text.AnnotatedString(code))
                                                        toast?.show(if (isBn) "কোড কপি হয়েছে" else "Invite code copied")
                                                    },
                                                    modifier = Modifier.testTag("admin_copy_invite_code_button")
                                                ) {
                                                    Text(if (isBn) "কপি" else "Copy")
                                                }
                                                TextButton(onClick = { adminViewModel.clearLatestInviteCode() }) {
                                                    Text(if (isBn) "বন্ধ" else "Dismiss")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            Text(if (isBn) "সদস্য ব্যবস্থাপনা" else "Members & Access Restrictions", fontWeight = FontWeight.Bold)
                        }
                        items(overview.members, key = { it.memberId }) { m ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(m.displayName, fontWeight = FontWeight.Bold)
                                            Text(
                                                text = "${m.role} • ${m.status}${if (m.isRestricted) " • RESTRICTED" else ""}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (m.isRestricted) ExpenseRed else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    if (m.status == "ACTIVE") {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf("OWNER", "ADMIN", "MEMBER").forEach { role ->
                                                FilterChip(
                                                    selected = m.role == role,
                                                    onClick = { adminViewModel.updateMemberRole(overview.familyId, m.userId, role) },
                                                    label = { Text(role, fontSize = 11.sp) }
                                                )
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = {
                                                    adminViewModel.setUserRestriction(
                                                        familyId = overview.familyId,
                                                        targetUserId = m.userId,
                                                        restricted = !m.isRestricted,
                                                        reason = if (m.isRestricted) "Restored by SUPER_ADMIN" else "Restricted by SUPER_ADMIN"
                                                    )
                                                },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(if (m.isRestricted) "Restore Access" else "Restrict User")
                                            }
                                            TextButton(
                                                onClick = { adminViewModel.removeMember(overview.familyId, m.userId) }
                                            ) {
                                                Text("Remove", color = ExpenseRed)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            Text(if (isBn) "অনুমোদিত পরিবার ওয়ালেট" else "Authorized Family Wallets", fontWeight = FontWeight.Bold)
                        }
                        items(overview.wallets, key = { it.id }) { w ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(w.name, fontWeight = FontWeight.SemiBold)
                                        Text("${w.accountType} • ${w.ownershipMode}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(
                                        text = CurrencyFormatter.format(Money.fromPoysha(w.balancePoysha), isBn),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                2 -> {
                    if (auditLogs.isEmpty()) {
                        item {
                            Text(
                                text = if (isBn) "এখনো কোনো অ্যাডমিন অডিট লগ নেই।" else "No admin audit logs recorded yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    } else {
                        items(auditLogs, key = { it.id }) { log ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(log.action, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        Text(log.createdAt.take(16).replace("T", " "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(log.summary, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        text = "By: ${log.adminName}" + if (log.targetFamilyName.isNotBlank()) " • Family: ${log.targetFamilyName}" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                usersTabIndex -> {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (isBn) {
                                    "সকল নিবন্ধিত ইউজার, রোল ও ক্রিপ্টোগ্রাফিক নিরাপত্তা (bcrypt পাসওয়ার্ড হ্যাশ ও SSH SHA-256)।"
                                } else {
                                    "Registered accounts, server roles & cryptographic security status (bcrypt password hashes & SSH SHA-256 fingerprints)."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                    if (users.isEmpty()) {
                        item {
                            Text(
                                text = if (isBn) "কোনো নিবন্ধিত ইউজার পাওয়া যায়নি।" else "No user records returned yet. Run migration 006 on Supabase if needed.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    } else {
                        val currentAdminUserId = (authState as? AdminAuthState.Authorized)?.userId.orEmpty()
                        items(users, key = { it.userId }) { user ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_user_card_${user.userId}"),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = user.displayName,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = user.email.ifBlank { user.userId },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Surface(
                                            color = when (user.role) {
                                                "SUPER_ADMIN" -> EmeraldPrimary.copy(alpha = 0.16f)
                                                "FAMILY_OWNER" -> TransferBlue.copy(alpha = 0.16f)
                                                else -> MaterialTheme.colorScheme.surfaceVariant
                                            },
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = user.role + if (user.isRestricted) " • RESTRICTED" else "",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (user.isRestricted) ExpenseRed else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            color = if (user.hasPasswordHash) IncomeGreen.copy(alpha = 0.12f) else ExpenseRed.copy(alpha = 0.12f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = if (user.hasPasswordHash) {
                                                    "Password: ${user.passwordAlgo} ✓"
                                                } else {
                                                    "No Password Hash"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (user.hasPasswordHash) IncomeGreen else ExpenseRed,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                        if (user.sshFingerprintSha256.isNotBlank()) {
                                            Surface(
                                                color = TransferBlue.copy(alpha = 0.12f),
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.weight(1f, fill = false)
                                            ) {
                                                Text(
                                                    text = "SSH: ${user.sshFingerprintSha256.take(20)}…",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TransferBlue,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf("SUPER_ADMIN", "FAMILY_OWNER", "FAMILY_MEMBER").forEach { candidateRole ->
                                            val isSelfDemote = user.userId == currentAdminUserId && candidateRole != "SUPER_ADMIN"
                                            FilterChip(
                                                selected = user.role == candidateRole,
                                                enabled = !isLoading && !isSelfDemote,
                                                onClick = { adminViewModel.updateUserAppRole(user.userId, candidateRole) },
                                                label = {
                                                    Text(
                                                        text = when (candidateRole) {
                                                            "SUPER_ADMIN" -> "Admin"
                                                            "FAMILY_OWNER" -> "Owner"
                                                            else -> "Member"
                                                        },
                                                        fontSize = 11.sp
                                                    )
                                                }
                                            )
                                        }
                                    }

                                    if (user.userId != currentAdminUserId) {
                                        OutlinedButton(
                                            onClick = {
                                                adminViewModel.setAccountRestriction(
                                                    targetUserId = user.userId,
                                                    restricted = !user.isRestricted,
                                                    reason = if (user.isRestricted) "Restored by SUPER_ADMIN" else "Restricted by SUPER_ADMIN"
                                                )
                                            },
                                            enabled = !isLoading,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(if (user.isRestricted) "Restore Access" else "Restrict Account")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateFamilyDialog && authState is AdminAuthState.Authorized) {
        AlertDialog(
            onDismissRequest = { showCreateFamilyDialog = false },
            title = {
                Text(if (isBn) "নতুন পরিবার তৈরি করুন" else "Create New Family")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isBn) {
                            "শুধুমাত্র যাচাইকৃত SUPER_ADMIN নতুন পরিবার তৈরি করতে পারেন। এই কাজটি অডিট লগে সংরক্ষিত হবে।"
                        } else {
                            "Only verified SUPER_ADMIN can create families. This action is recorded in the immutable audit log."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = newFamilyName,
                        onValueChange = { newFamilyName = it },
                        label = { Text(if (isBn) "পরিবারের নাম" else "Family Name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_create_family_name_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("BDT", "USD", "EUR").forEach { code ->
                            FilterChip(
                                selected = newFamilyCurrency == code,
                                onClick = { newFamilyCurrency = code },
                                label = { Text(code) },
                                modifier = Modifier.testTag("admin_currency_$code")
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val nameToCreate = newFamilyName.trim()
                        val currencyToUse = newFamilyCurrency
                        showCreateFamilyDialog = false
                        adminViewModel.createFamily(nameToCreate, currencyToUse) { created ->
                            newFamilyName = ""
                            toast?.show(
                                if (isBn) "'${created.name}' সফলভাবে তৈরি হয়েছে" else "Family '${created.name}' created"
                            )
                        }
                    },
                    enabled = !isLoading && newFamilyName.trim().length >= 2,
                    modifier = Modifier.testTag("admin_create_family_confirm_button")
                ) {
                    Text(if (isBn) "তৈরি করুন" else "Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateFamilyDialog = false }) {
                    Text(if (isBn) "বাতিল" else "Cancel")
                }
            }
        )
    }

    if (showExitConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showExitConfirmDialog = false },
            title = { Text(if (isBn) "অ্যাডমিন সেশন থেকে বের হবেন?" else "Sign Out of Admin Console?") },
            text = {
                Text(
                    if (isBn) {
                        "লগইন স্ক্রিনে ফিরতে হলে নিরাপত্তা রক্ষার্থে বর্তমান SUPER_ADMIN সেশনটি সাইন আউট করা হবে।"
                    } else {
                        "For security, returning to the login screen will sign out your active SUPER_ADMIN session."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showExitConfirmDialog = false
                        adminViewModel.signOut(onSignedOut = onExitToWelcome)
                    },
                    modifier = Modifier.testTag("admin_confirm_exit_signout_button")
                ) {
                    Text(if (isBn) "সাইন আউট" else "Sign Out")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirmDialog = false }) {
                    Text(if (isBn) "থাকুন" else "Stay")
                }
            }
        )
    }
}

@Composable
private fun AdminKpiCard(
    icon: ImageVector,
    tint: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier.size(34.dp).clip(CircleShape).background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
