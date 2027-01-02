package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SyncProblem
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.cloud.AuthUiState
import com.example.data.model.Account
import com.example.data.model.AllowanceRequestStatus
import com.example.data.model.FamilyInvitation
import com.example.data.model.FamilyMember
import com.example.data.model.FamilyRole
import com.example.data.model.MoneyRequest
import com.example.data.model.MoneyRequestStatus
import com.example.data.model.SyncOutboxItem
import com.example.data.model.TransactionDetail
import com.example.data.model.WalletGranularPermission
import com.example.data.model.WalletOwnershipMode
import com.example.domain.Money
import com.example.sync.SyncUiBadgeState
import com.example.ui.FamilySyncViewModel
import com.example.ui.dialogs.AcceptInviteDialog
import com.example.ui.dialogs.ConflictReviewDialog
import com.example.ui.dialogs.CreateFamilyDialog
import com.example.ui.dialogs.InviteQrDialog
import com.example.ui.dialogs.PartialApproveDialog
import com.example.ui.dialogs.RequestMoneyDialog
import com.example.ui.dialogs.SendAllowanceDialog
import com.example.ui.dialogs.WalletPermissionEditorDialog
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldPrimaryBright
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.LoanOrange
import com.example.ui.theme.TransferBlue
import com.example.util.AppLanguage
import com.example.util.CurrencyFormatter
import com.example.util.Strings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FamilyHubScreen(
    familyViewModel: FamilySyncViewModel,
    accounts: List<Account>,
    accountBalances: Map<Long, Double> = emptyMap(),
    transactionDetails: List<TransactionDetail> = emptyList(),
    hideBalances: Boolean = false,
    language: AppLanguage,
    initialTab: Int = 0,
    canCreateFamily: Boolean = false,
    verifiedRole: com.example.cloud.AppAccessRole? = null,
    onUnifiedSignIn: ((String, String) -> Unit)? = null,
    loginError: String? = null,
    modifier: Modifier = Modifier
) {
    val isBn = language == AppLanguage.BN
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }

    val authState by familyViewModel.authState.collectAsStateWithLifecycle()
    val syncBadge by familyViewModel.syncBadgeState.collectAsStateWithLifecycle()
    val isCloudSyncEnabled by familyViewModel.isCloudSyncEnabled.collectAsStateWithLifecycle()
    val pendingOutboxCount by familyViewModel.pendingOutboxCount.collectAsStateWithLifecycle()
    val statusMessage by familyViewModel.statusMessage.collectAsStateWithLifecycle()
    val familyGroups by familyViewModel.familyGroups.collectAsStateWithLifecycle()
    val selectedGroupId by familyViewModel.selectedGroupId.collectAsStateWithLifecycle()
    val granularPermissions by familyViewModel.granularPermissions.collectAsStateWithLifecycle()
    val auditLogs by familyViewModel.auditLogs.collectAsStateWithLifecycle()
    val allAllowances by familyViewModel.allAllowances.collectAsStateWithLifecycle()
    val allMoneyRequests by familyViewModel.allMoneyRequests.collectAsStateWithLifecycle()
    val invitations by familyViewModel.allInvitations.collectAsStateWithLifecycle()
    val devices by familyViewModel.registeredDevices.collectAsStateWithLifecycle()
    val conflicts by familyViewModel.conflictOutboxItems.collectAsStateWithLifecycle()

    val activeGroupId = selectedGroupId ?: familyGroups.firstOrNull()?.id
    val membersFlow = remember(activeGroupId) {
        activeGroupId?.let { familyViewModel.getMembers(it) }
    }
    val members by (membersFlow ?: remember { kotlinx.coroutines.flow.flowOf(emptyList<FamilyMember>()) })
        .collectAsStateWithLifecycle(initialValue = emptyList())

    // Dialog states
    var showCreateFamily by remember { mutableStateOf(false) }
    var showAcceptInvite by remember { mutableStateOf(false) }
    var inviteToDisplay by remember { mutableStateOf<FamilyInvitation?>(null) }
    var permEditorTarget by remember { mutableStateOf<Pair<Account, FamilyMember>?>(null) }
    var showSendAllowance by remember { mutableStateOf(false) }
    var showRequestMoney by remember { mutableStateOf(false) }
    var partialApproveTarget by remember { mutableStateOf<MoneyRequest?>(null) }
    var conflictToReview by remember { mutableStateOf<SyncOutboxItem?>(null) }

    val tabs = if (isBn) {
        listOf("ড্যাশবোর্ড", "রিপোর্ট", "সদস্য", "অনুমতি", "অ্যালাউন্স", "অ্যাকাউন্ট", "ডিভাইস")
    } else {
        listOf("Dashboard", "Reports", "Members", "Permissions", "Allowances", "Account", "Devices")
    }
    val activeGroup = familyGroups.firstOrNull { it.id == activeGroupId }
    val signedInMasked = (authState as? AuthUiState.SignedIn)?.phoneMasked.orEmpty()
    val currentActorMember = members.firstOrNull {
        it.isActive && signedInMasked.isNotBlank() && it.phoneMasked == signedInMasked
    }
    val canManageFamily = canCreateFamily ||
        com.example.util.RoleAccessPolicy.canManageFamily(verifiedRole) ||
        (verifiedRole == null && authState !is AuthUiState.SignedIn &&
            (currentActorMember?.role == FamilyRole.OWNER || currentActorMember?.role == FamilyRole.ADMIN))
    val canViewPrivateWallets = com.example.util.RoleAccessPolicy.canViewPrivateWalletsInFamily(verifiedRole)
    val canManageDevices = canManageFamily && com.example.util.RoleAccessPolicy.canManageDevices(verifiedRole)
    val activeMembersCount = members.count { it.isActive }
    val sharedBalance = accounts
        .filter { !it.isArchived && it.ownershipMode != WalletOwnershipMode.PRIVATE }
        .sumOf { accountBalances[it.id] ?: 0.0 }
    val pendingAllowanceTotalPoysha = allAllowances
        .filter { it.status == AllowanceRequestStatus.PENDING }
        .sumOf { it.amountPoysha } +
        allMoneyRequests
            .filter { it.status == MoneyRequestStatus.PENDING || it.status == MoneyRequestStatus.PARTIALLY_APPROVED }
            .sumOf { it.remainingAmountPoysha }
    val pendingInvitesCount = invitations.count { it.familyGroupId == activeGroupId && it.status.name == "PENDING" }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("family_hub_screen"),
        contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Redesigned Executive Family Dashboard Hero Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(DeepNavy, EmeraldPrimary, EmeraldPrimaryBright)))
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(Color.White.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Group, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = activeGroup?.name ?: if (isBn) "ফ্যামিলি হাব" else "Family Hub",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = if (activeGroup != null) {
                                            if (isBn) "$activeMembersCount জন সদস্য • ক্লাউড RLS" else "$activeMembersCount member(s) • Cloud RLS"
                                        } else {
                                            if (isBn) "শেয়ার্ড ওয়ালেট, অ্যালাউন্স ও সিঙ্ক" else "Shared wallets, allowances & sync"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                }
                            }
                            SyncStatusPill(state = syncBadge, language = language)
                        }

                        // Hero Financial Snapshot
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White.copy(alpha = 0.13f))
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isBn) "শেয়ার্ড ব্যালেন্স" else "Shared Balance",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (hideBalances) "৳ •••••" else CurrencyFormatter.format(sharedBalance, isBn),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (isBn) "অপেক্ষমান" else "Pending Flow",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (hideBalances) "৳ ••••" else CurrencyFormatter.format(Money.fromPoysha(pendingAllowanceTotalPoysha), isBn),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFDE68A)
                                )
                            }
                        }

                        if (!statusMessage.isNullOrBlank()) {
                            Surface(
                                color = Color.White.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = statusMessage.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = { familyViewModel.clearMessage() }) {
                                        Text(if (isBn) "ঠিক আছে" else "OK", color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Read-Only Admin Banner (FAMILY_OWNER can view own balance & family details, but cannot edit system/admin controls)
        if (com.example.util.RoleAccessPolicy.isAdminReadOnly(verifiedRole)) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("family_admin_readonly_banner"),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isBn) {
                                "অ্যাডমিন (Read-Only): আপনি নিজের ব্যালেন্স, অধীনস্থ পরিবারের তথ্য, অ্যাক্টিভিটি ও সেটিংস দেখতে পারবেন। সব পরিবর্তন শুধুমাত্র SUPER_ADMIN করতে পারবেন।"
                            } else {
                                "Admin (Read-Only): View your separate balance, family details under you, activity & settings. All editing controls belong exclusively to SUPER_ADMIN."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        // Scrollable Section Tabs
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val pendingAllowancesCount = allAllowances.count { it.status == AllowanceRequestStatus.PENDING } +
                    allMoneyRequests.count {
                        it.status == MoneyRequestStatus.PENDING || it.status == MoneyRequestStatus.PARTIALLY_APPROVED
                    }
                tabs.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        label = {
                            val badge = when (idx) {
                                2 -> if (pendingInvitesCount > 0) " ($pendingInvitesCount)" else ""
                                4 -> if (pendingAllowancesCount > 0) " ($pendingAllowancesCount)" else ""
                                5 -> if (conflicts.isNotEmpty()) " (${conflicts.size})" else ""
                                else -> ""
                            }
                            Text(label + badge)
                        },
                        modifier = Modifier.testTag("family_tab_$idx")
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> {
                item {
                    FamilyDashboardContent(
                        language = language,
                        hasActiveFamily = activeGroup != null,
                        members = members,
                        pendingInvitesCount = pendingInvitesCount,
                        accounts = accounts,
                        accountBalances = accountBalances,
                        transactionDetails = transactionDetails,
                        hideBalances = hideBalances,
                        activeGroupId = activeGroupId,
                        allowances = allAllowances,
                        moneyRequests = allMoneyRequests,
                        pendingOutboxCount = pendingOutboxCount,
                        conflictCount = conflicts.size,
                        authState = authState,
                        isCloudSyncEnabled = isCloudSyncEnabled,
                        canCreateFamily = canCreateFamily,
                        onCreateFamily = {
                            if (canCreateFamily) showCreateFamily = true
                        },
                        onJoinFamily = { showAcceptInvite = true },
                        onGenerateInvite = {
                            if (canManageFamily) {
                                activeGroup?.let { grp ->
                                    val ownerMember = currentActorMember ?: members.firstOrNull { it.role == FamilyRole.OWNER }
                                    familyViewModel.createInvitation(
                                        groupId = grp.id,
                                        createdByMemberId = ownerMember?.id,
                                        role = FamilyRole.MEMBER
                                    ) { created -> inviteToDisplay = created }
                                }
                            }
                        },
                        onSendAllowance = { if (canManageFamily) showSendAllowance = true },
                        onSyncNow = { familyViewModel.syncNow() },
                        onOpenTab = { selectedTab = it }
                    )
                }
            }

            1 -> {
                item {
                    FamilyReportsContent(
                        familyName = activeGroup?.name ?: if (isBn) "ফ্যামিলি" else "Family",
                        activeGroupId = activeGroupId,
                        accounts = accounts,
                        accountBalances = accountBalances,
                        transactionDetails = transactionDetails,
                        allowances = allAllowances,
                        moneyRequests = allMoneyRequests,
                        members = members,
                        hideBalances = hideBalances,
                        language = language
                    )
                }
            }

            5 -> {
                item {
                    EmailAuthCard(
                        authState = authState,
                        language = language,
                        externalError = loginError,
                        onSignIn = { email, password ->
                            if (onUnifiedSignIn != null) {
                                onUnifiedSignIn(email, password)
                            } else {
                                familyViewModel.signInWithEmail(email, password)
                            }
                        },
                        onSignOut = { familyViewModel.signOut() }
                    )
                }
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isBn) "স্বয়ংক্রিয় ব্যাকগ্রাউন্ড সিঙ্ক" else "Automatic Background Sync",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isBn) {
                                            "সব পরিবর্তন স্বয়ংক্রিয়ভাবে সার্ভারে সিঙ্ক হয় • অপেক্ষমান: $pendingOutboxCount"
                                        } else {
                                            "Changes sync automatically in the background • Queued: $pendingOutboxCount"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    color = if (isCloudSyncEnabled && authState is AuthUiState.SignedIn) {
                                        IncomeGreen.copy(alpha = 0.14f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = if (isCloudSyncEnabled && authState is AuthUiState.SignedIn) {
                                            if (isBn) "সক্রিয়" else "Auto"
                                        } else {
                                            if (isBn) "অফলাইন" else "Offline"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isCloudSyncEnabled && authState is AuthUiState.SignedIn) {
                                            IncomeGreen
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (isBn) {
                                    "গোপনীয়তা: ব্যাংক/MFS নোটিফিকেশন, SMS, OTP ও PIN কখনো ক্লাউডে আপলোড হয় না।"
                                } else {
                                    "Privacy: Raw notifications, SMS, OTPs, and PINs stay strictly on-device and are NEVER uploaded."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            2 -> {
                if (!canCreateFamily) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isBn) {
                                        "নতুন পরিবার শুধুমাত্র SUPER_ADMIN তৈরি করতে পারবেন। যোগ দিতে অ্যাডমিনের দেওয়া আমন্ত্রণ কোড ব্যবহার করুন।"
                                    } else {
                                        "Only Super Admin can create new families. Use an Admin-issued invite code to join."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (canCreateFamily) {
                            Button(
                                onClick = { showCreateFamily = true },
                                modifier = Modifier.weight(1f).testTag("open_create_family_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isBn) "পরিবার তৈরি" else "Create Family")
                            }
                        }
                        OutlinedButton(
                            onClick = { showAcceptInvite = true },
                            modifier = Modifier.weight(1f).testTag("open_join_family_button")
                        ) {
                            Text(if (isBn) "বিদ্যমান পরিবারে যোগ দিন" else "Join Existing Family")
                        }
                    }
                }
                if (familyGroups.isEmpty()) {
                    item {
                        EmptyHintCard(
                            text = if (canCreateFamily) {
                                if (isBn) "কোনো পরিবার গ্রুপ নেই। উপরে 'পরিবার তৈরি' বাটনে চাপুন।" else "No family groups yet. Create one or join using an invite code."
                            } else {
                                if (isBn) "এখনো কোনো পরিবারে যুক্ত হননি। অ্যাডমিন পরিবার তৈরি করে আমন্ত্রণ কোড দিলে 'কোডে যোগ দিন' ব্যবহার করুন।" else "No family assigned yet. Ask your Super Admin to create a family and share an invite code."
                            }
                        )
                    }
                } else {
                    item {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            familyGroups.forEach { g ->
                                FilterChip(
                                    selected = g.id == activeGroupId,
                                    onClick = { familyViewModel.selectGroup(g.id) },
                                    label = { Text(g.name) }
                                )
                            }
                        }
                    }
                    if (canManageFamily) {
                        item {
                            val activeGroup = familyGroups.firstOrNull { it.id == activeGroupId }
                            val ownerMember = currentActorMember ?: members.firstOrNull { it.role == FamilyRole.OWNER }
                            if (activeGroup != null) {
                                Button(
                                    onClick = {
                                        familyViewModel.createInvitation(
                                            groupId = activeGroup.id,
                                            createdByMemberId = ownerMember?.id,
                                            role = FamilyRole.MEMBER
                                        ) { created -> inviteToDisplay = created }
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("generate_invite_qr_button")
                                ) {
                                    Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isBn) "QR আমন্ত্রণ কোড তৈরি করুন (৪৮ ঘন্টা)" else "Generate QR Invite (Single-Use, 48h)")
                                }
                            }
                        }
                    }
                    items(members, key = { it.id }) { member ->
                        val actor = currentActorMember ?: members.firstOrNull { it.role == FamilyRole.OWNER }
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(member.displayName, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${member.role.name} • ${member.phoneMasked.ifBlank { "No phone" }} • ${if (member.isActive) "Active" else "Removed/Left"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (canManageFamily && member.isActive && member.role != FamilyRole.OWNER && activeGroupId != null && actor != null) {
                                    TextButton(
                                        onClick = { familyViewModel.removeMember(activeGroupId, actor.id, member.id) }
                                    ) {
                                        Text(if (isBn) "সরান" else "Remove", color = ExpenseRed)
                                    }
                                }
                            }
                        }
                    }
                    if (invitations.isNotEmpty()) {
                        item {
                            Text(
                                text = if (isBn) "সাম্প্রতিক আমন্ত্রণ" else "Invitations",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        items(invitations.filter { it.familyGroupId == activeGroupId }, key = { "inv-${it.id}" }) { inv ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(inv.code, fontWeight = FontWeight.Bold)
                                        Text("${inv.role.name} • ${inv.status.name}", style = MaterialTheme.typography.labelSmall)
                                    }
                                    TextButton(onClick = { inviteToDisplay = inv }) {
                                        Text(if (isBn) "QR দেখুন" else "Show QR")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                item {
                    Text(
                        text = if (isBn) {
                            "PRIVATE ওয়ালেট পরিবার OWNER বা ADMIN ও দেখতে পারবেন না।"
                        } else {
                            "PRIVATE wallets stay strictly isolated—even from Family Owner/Admin."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                val visiblePermissionWallets = accounts.filter {
                    !it.isArchived && (canViewPrivateWallets || it.ownershipMode != WalletOwnershipMode.PRIVATE)
                }
                items(visiblePermissionWallets, key = { "perm-acc-${it.id}" }) { acc ->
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
                                Column {
                                    Text(acc.name, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = if (acc.last4Digits.isNotBlank()) "**** ${acc.last4Digits.filter { it.isDigit() }.takeLast(4)}" else acc.type.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = acc.ownershipMode.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = when (acc.ownershipMode) {
                                        WalletOwnershipMode.PRIVATE -> MaterialTheme.colorScheme.primary
                                        WalletOwnershipMode.SHARED -> TransferBlue
                                        WalletOwnershipMode.FAMILY -> LoanOrange
                                    }
                                )
                            }
                            if (canManageFamily) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    WalletOwnershipMode.entries.forEach { mode ->
                                        FilterChip(
                                            selected = acc.ownershipMode == mode,
                                            onClick = { familyViewModel.updateWalletOwnershipMode(acc, mode) },
                                            label = { Text(mode.name) }
                                        )
                                    }
                                }
                                if (acc.ownershipMode != WalletOwnershipMode.PRIVATE) {
                                    val nonOwnerMembers = members.filter { it.isActive && it.role != FamilyRole.OWNER }
                                    if (nonOwnerMembers.isEmpty()) {
                                        Text(
                                            text = if (isBn) "অনুমতি দিতে প্রথমে সদস্য যোগ করুন।" else "Add a family member first to assign 8-flag permissions.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        nonOwnerMembers.forEach { m ->
                                            OutlinedButton(
                                                onClick = { permEditorTarget = acc to m },
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(if (isBn) "${m.displayName}-এর ৮-ফ্ল্যাগ অনুমতি সম্পাদনা" else "Edit 8-Flag Perms for ${m.displayName}")
                                            }
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    text = if (isBn) "শুধুমাত্র সুপার অ্যাডমিন অনুমতি পরিবর্তন করতে পারবেন।" else "Read-only: only Super Admin can modify sharing permissions.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                if (auditLogs.isNotEmpty()) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isBn) "অডিট লগ" else "Permission Audit Log", fontWeight = FontWeight.Bold)
                        }
                    }
                    items(auditLogs.take(15), key = { "audit-${it.id}" }) { log ->
                        Text(
                            text = "• [${log.action}] ${log.summary} (${formatShortTime(log.createdAt)})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            4 -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { showSendAllowance = true },
                            enabled = canManageFamily && activeGroupId != null && members.isNotEmpty(),
                            modifier = Modifier.weight(1f).testTag("open_send_allowance_button")
                        ) {
                            Text(if (isBn) "অ্যালাউন্স পাঠান" else "Send Allowance")
                        }
                        OutlinedButton(
                            onClick = { showRequestMoney = true },
                            enabled = activeGroupId != null && members.isNotEmpty(),
                            modifier = Modifier.weight(1f).testTag("open_request_money_button")
                        ) {
                            Text(if (isBn) "টাকার অনুরোধ" else "Request Money")
                        }
                    }
                }
                item {
                    Text(if (isBn) "অ্যালাউন্স তালিকা" else "Allowances", fontWeight = FontWeight.Bold)
                }
                if (allAllowances.isEmpty()) {
                    item { EmptyHintCard(if (isBn) "কোনো অ্যালাউন্স নেই।" else "No allowance requests yet.") }
                } else {
                    items(allAllowances, key = { "allow-${it.id}" }) { req ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(CurrencyFormatter.format(Money.fromPoysha(req.amountPoysha), isBn), fontWeight = FontWeight.Bold)
                                    Text(req.status.name, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = TransferBlue)
                                }
                                if (req.note.isNotBlank()) Text(req.note, style = MaterialTheme.typography.bodySmall)
                                if (canManageFamily && req.status == AllowanceRequestStatus.PENDING) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { familyViewModel.acceptAllowance(req.id, req.sourceWalletId, req.destinationWalletId) },
                                            modifier = Modifier.weight(1f)
                                        ) { Text(if (isBn) "গ্রহণ" else "Accept") }
                                        OutlinedButton(
                                            onClick = { familyViewModel.rejectAllowance(req) },
                                            modifier = Modifier.weight(1f)
                                        ) { Text(if (isBn) "প্রত্যাখ্যান" else "Reject") }
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    Text(if (isBn) "টাকার অনুরোধ তালিকা" else "Money Requests", fontWeight = FontWeight.Bold)
                }
                if (allMoneyRequests.isEmpty()) {
                    item { EmptyHintCard(if (isBn) "কোনো টাকার অনুরোধ নেই।" else "No money requests yet.") }
                } else {
                    items(allMoneyRequests, key = { "mreq-${it.id}" }) { req ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(CurrencyFormatter.format(Money.fromPoysha(req.requestedAmountPoysha), isBn), fontWeight = FontWeight.Bold)
                                    Text(req.status.name, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = LoanOrange)
                                }
                                Text(
                                    text = (if (isBn) "অনুমোদিত: " else "Approved: ") +
                                        CurrencyFormatter.format(Money.fromPoysha(req.approvedAmountPoysha), isBn) +
                                        (if (isBn) " • বাকি: " else " • Remaining: ") +
                                        CurrencyFormatter.format(Money.fromPoysha(req.remainingAmountPoysha), isBn),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (canManageFamily && (req.status == MoneyRequestStatus.PENDING || req.status == MoneyRequestStatus.PARTIALLY_APPROVED)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = { partialApproveTarget = req }, modifier = Modifier.weight(1f)) {
                                            Text(if (isBn) "আংশিক/পূর্ণ অনুমোদন" else "Approve")
                                        }
                                        OutlinedButton(
                                            onClick = { familyViewModel.respondMoneyRequest(req.id, 0L, reject = true) },
                                            modifier = Modifier.weight(1f)
                                        ) { Text(if (isBn) "বাতিল" else "Reject") }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            6 -> {
                if (conflicts.isNotEmpty()) {
                    item {
                        Text(if (isBn) "কনফ্লিক্ট পর্যালোচনা প্রয়োজন" else "Conflicts Needing Review", fontWeight = FontWeight.Bold, color = ExpenseRed)
                    }
                    items(conflicts, key = { "conflict-${it.id}" }) { item ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${item.entityType} #${item.entityId}", fontWeight = FontWeight.Bold)
                                    Text(item.lastError ?: "Version conflict", style = MaterialTheme.typography.bodySmall)
                                }
                                if (canManageFamily) {
                                    Button(onClick = { conflictToReview = item }) {
                                        Text(if (isBn) "সমাধান" else "Review")
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Devices, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isBn) "নিবন্ধিত ডিভাইস" else "Registered Devices", fontWeight = FontWeight.Bold)
                    }
                }
                items(devices, key = { "dev-${it.deviceId}" }) { dev ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(dev.deviceName + if (dev.isCurrentDevice) " (This Device)" else "", fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (dev.isRevoked) "REVOKED — sync blocked" else "Last sync: ${if (dev.lastSyncAt > 0) formatShortTime(dev.lastSyncAt) else "Never"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (dev.isRevoked) ExpenseRed else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (!dev.isRevoked && canManageDevices) {
                                TextButton(onClick = { familyViewModel.revokeDevice(dev.deviceId) }) {
                                    Text(if (isBn) "রিভোক" else "Revoke", color = ExpenseRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialogs
    if (showCreateFamily && canCreateFamily) {
        CreateFamilyDialog(
            language = language,
            onDismiss = { showCreateFamily = false },
            onConfirm = { name, owner ->
                familyViewModel.createFamily(name, owner, isSuperAdmin = canCreateFamily)
                showCreateFamily = false
            }
        )
    }
    if (showAcceptInvite) {
        AcceptInviteDialog(
            language = language,
            onDismiss = { showAcceptInvite = false },
            onJoin = { code, name ->
                familyViewModel.acceptInvitation(code, name)
                showAcceptInvite = false
            }
        )
    }
    inviteToDisplay?.let { inv ->
        InviteQrDialog(
            invitation = inv,
            language = language,
            onDismiss = { inviteToDisplay = null },
            onRevoke = if (canManageFamily) { { familyViewModel.revokeInvitation(inv.id) } } else null
        )
    }
    permEditorTarget?.let { (acc, member) ->
        val existing = granularPermissions.firstOrNull { it.walletAccountId == acc.id && it.memberId == member.id }
        WalletPermissionEditorDialog(
            account = acc,
            member = member,
            initial = existing,
            language = language,
            onDismiss = { permEditorTarget = null },
            onSave = { perm ->
                familyViewModel.saveGranularPermission(
                    permission = perm,
                    walletOwnershipMode = acc.ownershipMode,
                    actorName = "Owner",
                    familyGroupId = activeGroupId
                )
                permEditorTarget = null
            }
        )
    }
    if (showSendAllowance && activeGroupId != null) {
        SendAllowanceDialog(
            members = members,
            accounts = accounts.filter { !it.isArchived },
            language = language,
            onDismiss = { showSendAllowance = false },
            onConfirm = { fromId, toId, poysha, note, srcId, dstId ->
                familyViewModel.sendAllowance(activeGroupId, fromId, toId, poysha, note, srcId, dstId)
                showSendAllowance = false
            }
        )
    }
    if (showRequestMoney && activeGroupId != null) {
        val requesterId = currentActorMember?.id
            ?: members.firstOrNull { it.isActive }?.id
            ?: 0L
        val payerId = members.firstOrNull { it.isActive && it.role == FamilyRole.OWNER && it.id != requesterId }?.id
            ?: members.firstOrNull { it.isActive && it.id != requesterId }?.id
            ?: requesterId
        RequestMoneyDialog(
            language = language,
            onDismiss = { showRequestMoney = false },
            onConfirm = { poysha, note ->
                familyViewModel.createMoneyRequest(activeGroupId, requesterId, payerId, poysha, null, note)
                showRequestMoney = false
            }
        )
    }
    partialApproveTarget?.let { req ->
        PartialApproveDialog(
            request = req,
            language = language,
            onDismiss = { partialApproveTarget = null },
            onApprove = { poysha ->
                familyViewModel.respondMoneyRequest(req.id, poysha, reject = false)
                partialApproveTarget = null
            }
        )
    }
    conflictToReview?.let { item ->
        ConflictReviewDialog(
            item = item,
            language = language,
            onDismiss = { conflictToReview = null },
            onResolve = { resolution ->
                familyViewModel.resolveConflict(item.id, resolution)
                conflictToReview = null
            }
        )
    }
}

@Composable
private fun EmailAuthCard(
    authState: AuthUiState,
    language: AppLanguage,
    externalError: String? = null,
    onSignIn: (String, String) -> Unit,
    onSignOut: () -> Unit
) {
    val isBn = language == AppLanguage.BN
    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isBn) "ইমেইল অ্যাকাউন্ট" else "Cloud Account (Email)", fontWeight = FontWeight.Bold)
            }

            when (authState) {
                is AuthUiState.NotConfigured -> {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Warning, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isBn) "ক্লাউড ব্যাকএন্ড কনফিগার করা নেই" else "Cloud Backend Not Configured",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            Text(
                                text = if (isBn) {
                                    "AI Studio Secrets প্যানেলে SUPABASE_URL এবং SUPABASE_ANON_KEY যুক্ত করুন। ততক্ষণ সব ফ্যামিলি ফিচার নিরাপদে অফলাইনে চলবে।"
                                } else {
                                    "Add SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets (never service_role). All local data stays safe offline."
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
                is AuthUiState.SignedIn -> {
                    Text(
                        text = (if (isBn) "সাইন ইন আছেন: " else "Signed in as ") + authState.phoneMasked,
                        style = MaterialTheme.typography.bodyMedium,
                        color = IncomeGreen,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier.fillMaxWidth().testTag("sign_out_button")
                    ) {
                        Text(if (isBn) "সাইন আউট" else "Sign Out")
                    }
                }
                else -> {
                    if (authState is AuthUiState.ConfirmationSent) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (isBn) {
                                    "${authState.emailMasked}-এ কনফার্মেশন লিংক পাঠানো হয়েছে। ইমেইল নিশ্চিত করে সাইন ইন করুন।"
                                } else {
                                    "Confirmation link sent to ${authState.emailMasked}. Confirm your email, then sign in."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                    Text(
                        text = if (isBn) {
                            "অ্যাকাউন্ট শুধুমাত্র অ্যাডমিন তৈরি করতে পারবেন। আপনার ইমেইল ও পাসওয়ার্ড দিয়ে সাইন ইন করুন।"
                        } else {
                            "Accounts are provisioned by Admin only. Sign in with your assigned credentials."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val trimmedEmailInput = emailInput.trim()
                    val isPhoneInEmailField = trimmedEmailInput.isNotEmpty() &&
                        !trimmedEmailInput.contains("@") &&
                        com.example.util.UserProfile.isValidPhoneNumber(trimmedEmailInput)
                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = { emailInput = it.replace(" ", "") },
                        label = { Text(Strings.pick(language, en = "Email Address", bn = "ইমেইল ঠিকানা", hi = "ईमेल पता", de = "E-Mail-Adresse", fr = "Adresse e-mail", it = "Indirizzo e-mail", es = "Correo electrónico", ar = "البريد الإلكتروني")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        isError = isPhoneInEmailField,
                        supportingText = if (isPhoneInEmailField) {
                            {
                                Text(
                                    Strings.pick(
                                        language,
                                        en = "Enter your email address here, not a phone number",
                                        bn = "এখানে ফোন নম্বর নয়, আপনার ইমেইল লিখুন",
                                        hi = "यहाँ फ़ोन नंबर नहीं, अपना ईमेल दर्ज करें",
                                        de = "Bitte E-Mail-Adresse eingeben, keine Telefonnummer",
                                        fr = "Entrez votre e-mail ici, pas un numéro",
                                        it = "Inserisci la tua email, non il numero di telefono",
                                        es = "Ingresa tu correo aquí, no un teléfono",
                                        ar = "أدخل بريدك الإلكتروني هنا، وليس رقم هاتف"
                                    )
                                )
                            }
                        } else null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("email_auth_input")
                    )
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = { passwordInput = it },
                        label = { Text(if (isBn) "পাসওয়ার্ড (কমপক্ষে ৬ অক্ষর)" else "Password (min 6 chars)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (passwordVisible) "Hide password" else "Show password"
                                )
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("password_auth_input")
                    )
                    val errText = externalError?.takeIf { it.isNotBlank() }
                        ?: (authState as? AuthUiState.Error)?.message
                    if (!errText.isNullOrBlank()) {
                        Text(errText, style = MaterialTheme.typography.bodySmall, color = ExpenseRed)
                    }
                    Button(
                        onClick = { onSignIn(trimmedEmailInput, passwordInput) },
                        enabled = com.example.util.UserProfile.isValidEmailAddress(trimmedEmailInput) && passwordInput.length >= 6,
                        modifier = Modifier.fillMaxWidth().testTag("email_auth_submit_button")
                    ) {
                        Text(if (isBn) "সাইন ইন করুন" else "Sign In")
                    }
                }
            }
        }
    }
}

@Composable
private fun SyncStatusPill(state: SyncUiBadgeState, language: AppLanguage) {
    val isBn = language == AppLanguage.BN
    val (label, icon, bg) = when (state) {
        SyncUiBadgeState.NOT_CONFIGURED -> Triple(if (isBn) "অফলাইন" else "Not Configured", Icons.Default.CloudOff, Color(0xFF475569))
        SyncUiBadgeState.OFFLINE -> Triple(if (isBn) "অফলাইন" else "Offline", Icons.Default.CloudOff, Color(0xFF64748B))
        SyncUiBadgeState.PENDING -> Triple(if (isBn) "অপেক্ষমান" else "Pending", Icons.Default.CloudSync, Color(0xFFD97706))
        SyncUiBadgeState.SYNCING -> Triple(if (isBn) "সিঙ্ক হচ্ছে" else "Syncing", Icons.Default.CloudSync, TransferBlue)
        SyncUiBadgeState.SYNCED -> Triple(if (isBn) "সিঙ্কড" else "Synced", Icons.Default.CheckCircle, IncomeGreen)
        SyncUiBadgeState.FAILED -> Triple(if (isBn) "ব্যর্থ" else "Sync Failed", Icons.Default.ErrorOutline, ExpenseRed)
        SyncUiBadgeState.CONFLICT -> Triple(if (isBn) "কনফ্লিক্ট" else "Conflict", Icons.Default.SyncProblem, ExpenseRed)
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .testTag("sync_status_badge"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun EmptyHintCard(text: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
    }
}

private fun formatShortTime(epochMs: Long): String =
    SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date(epochMs))
