package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SyncProblem
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.cloud.AuthUiState
import com.example.data.model.Account
import com.example.data.model.AllowanceRequest
import com.example.data.model.AllowanceRequestStatus
import com.example.data.model.FamilyMember
import com.example.data.model.FamilyRole
import com.example.data.model.MoneyRequest
import com.example.data.model.MoneyRequestStatus
import com.example.data.model.TransactionDetail
import com.example.data.model.WalletOwnershipMode
import com.example.domain.Money
import com.example.ui.components.ThemedCardSurface
import com.example.ui.components.cardContentColor
import com.example.ui.components.cardSecondaryContentColor
import com.example.ui.theme.CardMaterialStyle
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.LoanOrange
import com.example.ui.theme.LocalDynamicTheme
import com.example.ui.theme.TransferBlue
import com.example.util.AppLanguage
import com.example.util.CurrencyFormatter

@Composable
internal fun FamilyDashboardContent(
    language: AppLanguage,
    hasActiveFamily: Boolean,
    members: List<FamilyMember>,
    pendingInvitesCount: Int,
    accounts: List<Account>,
    accountBalances: Map<Long, Double> = emptyMap(),
    transactionDetails: List<TransactionDetail> = emptyList(),
    hideBalances: Boolean = false,
    activeGroupId: Long? = null,
    allowances: List<AllowanceRequest>,
    moneyRequests: List<MoneyRequest>,
    pendingOutboxCount: Int,
    conflictCount: Int,
    authState: AuthUiState,
    isCloudSyncEnabled: Boolean,
    canCreateFamily: Boolean = false,
    onCreateFamily: () -> Unit,
    onJoinFamily: () -> Unit,
    onGenerateInvite: () -> Unit,
    onSendAllowance: () -> Unit,
    onSyncNow: () -> Unit,
    onOpenTab: (Int) -> Unit
) {
    val isBn = language == AppLanguage.BN
    val activeMembers = members.filter { it.isActive }
    val activeAccounts = accounts.filter { !it.isArchived }
    val sharedCount = activeAccounts.count { it.ownershipMode != WalletOwnershipMode.PRIVATE }
    val privateCount = activeAccounts.count { it.ownershipMode == WalletOwnershipMode.PRIVATE }
    val pendingAllowances = allowances.filter { it.status == AllowanceRequestStatus.PENDING }
    val pendingMoneyReqs = moneyRequests.filter {
        it.status == MoneyRequestStatus.PENDING || it.status == MoneyRequestStatus.PARTIALLY_APPROVED
    }
    val pendingTotalCount = pendingAllowances.size + pendingMoneyReqs.size
    val monthReport = FamilyReportCalculator.compute(
        accounts = accounts,
        accountBalances = accountBalances,
        transactionDetails = transactionDetails,
        allowances = allowances,
        moneyRequests = moneyRequests,
        members = members,
        activeGroupId = activeGroupId,
        period = FamilyReportPeriod.THIS_MONTH,
        isBn = isBn
    )
    fun fmtFlow(poysha: Long): String =
        if (hideBalances) "৳ ••••" else CurrencyFormatter.format(Money.fromPoysha(poysha), isBn)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Conflict Alert Banner (only shown when conflicts exist)
        if (conflictCount > 0) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenTab(6) }
                    .testTag("family_conflict_alert"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Default.SyncProblem,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (isBn) "$conflictCount টি সিঙ্ক কনফ্লিক্ট" else "$conflictCount Sync Conflict(s)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = if (isBn) "পর্যালোচনা করতে ট্যাপ করুন" else "Tap to review & resolve",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }

        // 2x2 KPI Overview Grid
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FamilyKpiTile(
                icon = Icons.Default.Group,
                iconTint = EmeraldPrimary,
                value = if (isBn) CurrencyFormatter.toBengaliDigits(activeMembers.size.toString()) else activeMembers.size.toString(),
                label = if (isBn) "সক্রিয় সদস্য" else "Active Members",
                subtitle = if (pendingInvitesCount > 0) {
                    if (isBn) "$pendingInvitesCount টি আমন্ত্রণ চালু" else "$pendingInvitesCount invite(s) active"
                } else {
                    if (isBn) "সদস্য ব্যবস্থাপনা" else "Manage group"
                },
                onClick = { onOpenTab(2) },
                testTag = "family_kpi_members",
                modifier = Modifier.weight(1f)
            )
            FamilyKpiTile(
                icon = Icons.Default.AccountBalanceWallet,
                iconTint = TransferBlue,
                value = if (isBn) CurrencyFormatter.toBengaliDigits(sharedCount.toString()) else sharedCount.toString(),
                label = if (isBn) "শেয়ার্ড ওয়ালেট" else "Shared Wallets",
                subtitle = if (isBn) "$privateCount টি প্রাইভেট সুরক্ষিত" else "$privateCount private isolated",
                onClick = { onOpenTab(3) },
                testTag = "family_kpi_wallets",
                modifier = Modifier.weight(1f)
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FamilyKpiTile(
                icon = Icons.Default.NotificationsActive,
                iconTint = if (pendingTotalCount > 0) LoanOrange else IncomeGreen,
                value = if (isBn) CurrencyFormatter.toBengaliDigits(pendingTotalCount.toString()) else pendingTotalCount.toString(),
                label = if (isBn) "অপেক্ষমান অনুরোধ" else "Pending Requests",
                subtitle = if (pendingTotalCount > 0) {
                    if (isBn) "${pendingAllowances.size} অ্যালাউন্স • ${pendingMoneyReqs.size} অনুরোধ"
                    else "${pendingAllowances.size} allow • ${pendingMoneyReqs.size} req"
                } else {
                    if (isBn) "সব সম্পন্ন" else "All caught up"
                },
                onClick = { onOpenTab(4) },
                testTag = "family_kpi_requests",
                modifier = Modifier.weight(1f)
            )
            FamilyKpiTile(
                icon = if (pendingOutboxCount > 0) Icons.Default.CloudSync else Icons.Default.CloudDone,
                iconTint = if (pendingOutboxCount > 0) LoanOrange else IncomeGreen,
                value = if (isBn) CurrencyFormatter.toBengaliDigits(pendingOutboxCount.toString()) else pendingOutboxCount.toString(),
                label = if (isBn) "সিঙ্ক কিউ" else "Sync Queue",
                subtitle = if (isCloudSyncEnabled && authState is AuthUiState.SignedIn) {
                    if (isBn) "ক্লাউড সিঙ্ক চালু" else "Auto-sync ON"
                } else {
                    if (isBn) "অফলাইন নিরাপদ" else "Offline safe"
                },
                onClick = { onOpenTab(5) },
                testTag = "family_kpi_sync",
                modifier = Modifier.weight(1f)
            )
        }

        // This Month Inflow / Outflow & Reports Shortcut Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenTab(1) }
                .testTag("family_dashboard_report_card"),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isBn) "এই মাসের ইনফ্লো ও আউটফ্লো" else "This Month Inflow & Outflow",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = { onOpenTab(1) }) {
                        Text(if (isBn) "রিপোর্ট ও ইতিহাস" else "Full Report")
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(IncomeGreen.copy(alpha = 0.1f))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = if (isBn) "ইনফ্লো" else "Inflow",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = fmtFlow(monthReport.totalInflowPoysha),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = IncomeGreen
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ExpenseRed.copy(alpha = 0.1f))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = if (isBn) "আউটফ্লো" else "Outflow",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = fmtFlow(monthReport.totalOutflowPoysha),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = ExpenseRed
                        )
                    }
                }
                Text(
                    text = if (isBn) {
                        "নেট ফ্লো: ${fmtFlow(monthReport.netFlowPoysha)} • ${monthReport.historyEntries.size} টি লেনদেন (PRIVATE বাদে)"
                    } else {
                        "Net: ${fmtFlow(monthReport.netFlowPoysha)} • ${monthReport.historyEntries.size} family entries (PRIVATE excluded)"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Quick Actions Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (isBn) "দ্রুত কাজ" else "Quick Actions",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (canCreateFamily) {
                        FamilyQuickActionItem(
                            icon = Icons.Default.Add,
                            label = if (isBn) "তৈরি" else "Create",
                            tint = EmeraldPrimary,
                            onClick = onCreateFamily,
                            testTag = "family_qa_create",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    FamilyQuickActionItem(
                        icon = Icons.Default.QrCode2,
                        label = if (hasActiveFamily) {
                            if (isBn) "আমন্ত্রণ" else "Invite"
                        } else {
                            if (isBn) "যোগ দিন" else "Join"
                        },
                        tint = TransferBlue,
                        onClick = { if (hasActiveFamily) onGenerateInvite() else onJoinFamily() },
                        testTag = if (hasActiveFamily) "family_qa_invite" else "family_qa_join",
                        modifier = Modifier.weight(1f)
                    )
                    FamilyQuickActionItem(
                        icon = Icons.AutoMirrored.Filled.Send,
                        label = if (isBn) "অ্যালাউন্স" else "Allowance",
                        tint = LoanOrange,
                        onClick = { if (hasActiveFamily && activeMembers.isNotEmpty()) onSendAllowance() else onOpenTab(4) },
                        testTag = "family_qa_allowance",
                        modifier = Modifier.weight(1f)
                    )
                    FamilyQuickActionItem(
                        icon = Icons.Default.Refresh,
                        label = if (isBn) "সিঙ্ক" else "Sync",
                        tint = IncomeGreen,
                        onClick = onSyncNow,
                        testTag = "family_qa_sync",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Cloud Account Connection Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenTab(5) }
                .testTag("family_account_status_card"),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    val (acctIcon, acctTint, acctTitle, acctSubtitle) = when (authState) {
                        is AuthUiState.SignedIn -> AccountStripData(
                            Icons.Default.CheckCircle,
                            IncomeGreen,
                            authState.phoneMasked,
                            if (isCloudSyncEnabled) {
                                if (isBn) "সংযুক্ত • স্বয়ংক্রিয় সিঙ্ক চালু" else "Connected • Auto-sync enabled"
                            } else {
                                if (isBn) "সংযুক্ত • সিঙ্ক পজ করা" else "Connected • Auto-sync paused"
                            }
                        )
                        is AuthUiState.NotConfigured -> AccountStripData(
                            Icons.Default.CloudOff,
                            ExpenseRed,
                            if (isBn) "ক্লাউড কনফিগার নেই" else "Cloud Not Configured",
                            if (isBn) "অফলাইন মোডে নিরাপদে চলছে" else "Running safely offline"
                        )
                        else -> AccountStripData(
                            Icons.Default.ErrorOutline,
                            LoanOrange,
                            if (isBn) "ইমেইল দিয়ে সাইন ইন করুন" else "Sign in with Email",
                            if (isBn) "পরিবার ও ব্যাকআপ সিঙ্ক চালু করতে ট্যাপ করুন" else "Tap to connect cloud sync & family"
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(acctTint.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(acctIcon, contentDescription = null, tint = acctTint, modifier = Modifier.size(22.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = acctTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = acctSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Members Snapshot Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isBn) "পরিবারের সদস্যরা" else "Family Members",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = { onOpenTab(2) }) {
                        Text(if (isBn) "সব দেখুন" else "View All")
                    }
                }
                if (activeMembers.isEmpty()) {
                    Text(
                        text = if (canCreateFamily) {
                            if (isBn) {
                                "এখনো কোনো পরিবার গ্রুপ নেই। নতুন পরিবার তৈরি করুন অথবা আমন্ত্রণ কোড দিয়ে যোগ দিন।"
                            } else {
                                "No family group yet. Create a family or join using an invite code."
                            }
                        } else {
                            if (isBn) {
                                "এখনো কোনো পরিবারে যুক্ত হননি। শুধুমাত্র অ্যাডমিন নতুন পরিবার তৈরি করতে পারেন; আমন্ত্রণ কোড পেলে যোগ দিন।"
                            } else {
                                "No family assigned yet. Only Super Admin can create families; join using your invite code."
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (canCreateFamily) {
                            Button(
                                onClick = onCreateFamily,
                                modifier = Modifier.weight(1f).testTag("family_empty_create")
                            ) {
                                Text(if (isBn) "পরিবার তৈরি" else "Create Family")
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(24.dp))
                                .clickable(onClick = onJoinFamily),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isBn) "বিদ্যমান পরিবারে যোগ দিন" else "Join Existing Family",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                } else {
                    activeMembers.take(4).forEachIndexed { idx, member ->
                        if (idx > 0) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    val roleColor = when (member.role) {
                                        FamilyRole.OWNER -> EmeraldPrimary
                                        FamilyRole.ADMIN -> TransferBlue
                                        FamilyRole.MEMBER -> LoanOrange
                                        FamilyRole.VIEWER -> MaterialTheme.colorScheme.secondary
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(roleColor.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = member.displayName.take(1).uppercase(),
                                            fontWeight = FontWeight.Bold,
                                            color = roleColor
                                        )
                                    }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = member.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = member.phoneMasked.ifBlank { if (isBn) "পরিবার সদস্য" else "Family member" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                val memberMaterial = com.example.ui.theme.CardMaterialStyle.entries[
                                    idx % com.example.ui.theme.CardMaterialStyle.entries.size
                                ]
                                val activeMat = if (idx == 0) {
                                    com.example.ui.theme.LocalDynamicTheme.current.effectiveCardStyle
                                } else {
                                    memberMaterial
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = if (isBn) activeMat.labelBn else activeMat.labelEn,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = member.role.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (activeMembers.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    Text(
                        text = if (isBn) "সদস্যদের কার্ড থিম পছন্দসমূহ" else "Family Theme Preferences",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        activeMembers.take(6).forEachIndexed { idx, member ->
                            val mat = if (idx == 0) {
                                LocalDynamicTheme.current.effectiveCardStyle
                            } else {
                                CardMaterialStyle.entries[idx % CardMaterialStyle.entries.size]
                            }
                            val fg = cardContentColor(mat)
                            val subFg = cardSecondaryContentColor(mat)
                            Box(modifier = Modifier.width(126.dp)) {
                                ThemedCardSurface(
                                    style = mat,
                                    cornerRadius = 14.dp,
                                    elevation = 2.dp
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = member.displayName,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = fg,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (isBn) mat.labelBn else mat.labelEn,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = subFg,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = member.role.name,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = fg.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Pending Allowances & Requests Snapshot
        if (pendingTotalCount > 0) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isBn) "অপেক্ষমান লেনদেন" else "Pending Activity",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(onClick = { onOpenTab(4) }) {
                            Text(if (isBn) "দেখুন" else "Review")
                        }
                    }
                    pendingAllowances.take(2).forEach { allow ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = (if (isBn) "অ্যালাউন্স • " else "Allowance • ") +
                                    allow.note.ifBlank { if (isBn) "অনুমোদন বাকি" else "Awaiting acceptance" },
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = CurrencyFormatter.format(Money.fromPoysha(allow.amountPoysha), isBn),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = TransferBlue
                            )
                        }
                    }
                    pendingMoneyReqs.take(2).forEach { req ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = (if (isBn) "টাকার অনুরোধ • " else "Request • ") +
                                    req.note.ifBlank { req.status.name },
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = CurrencyFormatter.format(Money.fromPoysha(req.remainingAmountPoysha), isBn),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = LoanOrange
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class AccountStripData(
    val icon: ImageVector,
    val tint: Color,
    val title: String,
    val subtitle: String
)

@Composable
private fun FamilyKpiTile(
    icon: ImageVector,
    iconTint: Color,
    value: String,
    label: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(iconTint.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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

@Composable
private fun FamilyQuickActionItem(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 4.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
