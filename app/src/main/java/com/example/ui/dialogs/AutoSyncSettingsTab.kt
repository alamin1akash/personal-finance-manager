package com.example.ui.dialogs

import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Account
import com.example.data.model.PendingTransaction
import com.example.data.model.PendingTxStatus
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.LoanOrange
import com.example.util.AppLanguage
import com.example.util.AutoSyncManager
import com.example.util.CurrencyFormatter
import com.example.util.CustomSenderRule
import com.example.util.Strings

@Composable
fun AutoSyncSettingsTab(
    language: AppLanguage,
    accounts: List<Account>,
    isEnabled: Boolean,
    isAutoPost: Boolean,
    isInstantAlert: Boolean,
    isAutoPairTransfer: Boolean,
    isSeparateFee: Boolean,
    isListenerGranted: Boolean,
    hasPostNotifPermission: Boolean,
    processedHistory: List<PendingTransaction>,
    onToggleEnabled: (Boolean) -> Unit,
    onToggleAutoPost: (Boolean) -> Unit,
    onToggleInstantAlert: (Boolean) -> Unit,
    onToggleAutoPairTransfer: (Boolean) -> Unit,
    onToggleSeparateFee: (Boolean) -> Unit,
    onOpenListenerSettings: () -> Unit,
    onRequestNotifPermission: () -> Unit,
    onUndoProcessed: (PendingTransaction) -> Unit,
    onClearProcessed: () -> Unit
) {
    val context = LocalContext.current
    val isBn = language == AppLanguage.BN
    val isBatteryUnrestricted = remember { AutoSyncManager.isIgnoringBatteryOptimizations(context) }

    var customRules by remember { mutableStateOf(AutoSyncManager.getCustomRules(context)) }
    var learnedCount by remember { mutableStateOf(AutoSyncManager.getLearnedRulesCount(context)) }
    var newKeyword by remember { mutableStateOf("") }
    var selectedRuleWalletId by remember(accounts) { mutableStateOf<Long?>(accounts.firstOrNull()?.id) }
    var ruleWalletMenuOpen by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SettingsToggleRow(
            title = Strings.enableAutoSync(language),
            desc = Strings.enableAutoSyncDesc(language),
            checked = isEnabled,
            onCheckedChange = onToggleEnabled,
            testTag = "autosync_master_switch"
        )
        SettingsToggleRow(
            title = Strings.autoPairTransfers(language),
            desc = Strings.autoPairTransfersDesc(language),
            checked = isAutoPairTransfer,
            onCheckedChange = onToggleAutoPairTransfer,
            testTag = "autosync_autopair_switch"
        )
        SettingsToggleRow(
            title = Strings.separateFeeTracking(language),
            desc = Strings.separateFeeTrackingDesc(language),
            checked = isSeparateFee,
            onCheckedChange = onToggleSeparateFee,
            testTag = "autosync_separate_fee_switch"
        )
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = IncomeGreen.copy(alpha = 0.08f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Security,
                    contentDescription = null,
                    tint = IncomeGreen,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isBn) "রিভিউ ইনবক্স ফার্স্ট (সক্রিয়)" else "Review Inbox First (Enforced)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = IncomeGreen
                    )
                    Text(
                        text = if (isBn)
                            "নিরাপত্তার জন্য সব শনাক্তকৃত লেনদেন আগে রিভিউ ইনবক্সে যাবে। আপনার অনুমোদনের আগে ব্যালেন্স বদলাবে না।"
                        else
                            "Every detected alert enters Review Inbox first. Confirmed balances only update after your approval.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        SettingsToggleRow(
            title = Strings.instantActionAlerts(language),
            desc = Strings.instantActionAlertsDesc(language),
            checked = isInstantAlert,
            onCheckedChange = onToggleInstantAlert,
            testTag = "autosync_alert_switch"
        )

        // Access buttons
        OutlinedButton(
            onClick = onOpenListenerSettings,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(Strings.grantNotificationAccess(language), fontWeight = FontWeight.SemiBold)
        }

        if (!hasPostNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            OutlinedButton(
                onClick = onRequestNotifPermission,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(Strings.notificationPermissionBtn(language), fontWeight = FontWeight.SemiBold)
            }
        }

        // Battery Optimization Card
        val batColor = if (isBatteryUnrestricted) IncomeGreen else LoanOrange
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = batColor.copy(alpha = 0.1f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.BatteryChargingFull,
                    contentDescription = Strings.batteryReliabilityTitle(language),
                    tint = batColor,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = Strings.batteryReliabilityTitle(language),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = batColor
                    )
                    Text(
                        text = if (isBatteryUnrestricted) Strings.batteryUnrestrictedOk(language)
                        else Strings.batteryOptimizedWarning(language),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!isBatteryUnrestricted) {
                    TextButton(
                        onClick = { AutoSyncManager.openBatteryOptimizationSettings(context) },
                        modifier = Modifier.testTag("autosync_battery_settings_btn")
                    ) {
                        Text(Strings.openBatterySettings(language), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Custom Bank Sender Rules Section
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = Strings.customBankRules(language),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = Strings.customBankRulesHint(language),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = newKeyword,
                    onValueChange = { newKeyword = it },
                    placeholder = { Text("e.g. Midland, NRBC, Tap, CellFin") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("custom_rule_keyword_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        val wName = accounts.firstOrNull { it.id == selectedRuleWalletId }
                            ?.let { if (isBn) it.nameBn else it.name }
                            ?: Strings.selectAccount(language)
                        OutlinedButton(
                            onClick = { ruleWalletMenuOpen = true },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(wName, fontSize = 12.sp, maxLines = 1)
                        }
                        DropdownMenu(
                            expanded = ruleWalletMenuOpen,
                            onDismissRequest = { ruleWalletMenuOpen = false }
                        ) {
                            accounts.forEach { acc ->
                                DropdownMenuItem(
                                    text = { Text(if (isBn) acc.nameBn else acc.name) },
                                    onClick = {
                                        selectedRuleWalletId = acc.id
                                        ruleWalletMenuOpen = false
                                    }
                                )
                            }
                        }
                    }
                    Button(
                        onClick = {
                            val kw = newKeyword.trim()
                            if (kw.length >= 2) {
                                AutoSyncManager.addCustomRule(
                                    context,
                                    CustomSenderRule(keyword = kw, label = kw, walletId = selectedRuleWalletId)
                                )
                                customRules = AutoSyncManager.getCustomRules(context)
                                newKeyword = ""
                                Toast.makeText(
                                    context,
                                    if (isBn) "রুল যোগ করা হয়েছে: $kw" else "Added rule: $kw",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        enabled = newKeyword.trim().length >= 2,
                        modifier = Modifier.height(48.dp).testTag("add_custom_rule_button"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(Strings.addRule(language), fontSize = 12.sp)
                    }
                }
                customRules.forEach { rule ->
                    val targetName = accounts.firstOrNull { it.id == rule.walletId }?.name ?: "Auto"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(start = 10.dp, end = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${rule.keyword} → $targetName",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        IconButton(
                            onClick = {
                                AutoSyncManager.removeCustomRule(context, rule.keyword)
                                customRules = AutoSyncManager.getCustomRules(context)
                            }
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = Strings.delete(language),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Learned Merchant Rules Card
        if (learnedCount > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Psychology,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = Strings.learnedMerchantsLabel(learnedCount, language),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                TextButton(
                    onClick = {
                        AutoSyncManager.clearLearnedRules(context)
                        learnedCount = 0
                    }
                ) {
                    Text(Strings.clear(language), fontSize = 11.sp)
                }
            }
        }

        // Privacy Card
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Default.Security,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = Strings.autoSyncPrivacyNote(language),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        // Processed History with 1-Tap Undo
        if (processedHistory.isNotEmpty()) {
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isBn) "সাম্প্রতিক ইতিহাস (${processedHistory.size})" else "Recent History (${processedHistory.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onClearProcessed) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(Strings.clearHistory(language), fontSize = 12.sp)
                }
            }
            processedHistory.forEach { item ->
                val canUndo = item.postedTransactionId != null &&
                    (item.status == PendingTxStatus.APPROVED || item.status == PendingTxStatus.AUTO_POSTED)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                        .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.sourceApp, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        Text(
                            text = item.status.name.replace('_', ' '),
                            fontSize = 10.sp,
                            color = if (item.status == PendingTxStatus.DISMISSED) MaterialTheme.colorScheme.onSurfaceVariant else IncomeGreen
                        )
                    }
                    Text(
                        text = CurrencyFormatter.format(item.amount, isBn),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    if (canUndo) {
                        TextButton(
                            onClick = { onUndoProcessed(item) },
                            modifier = Modifier.testTag("undo_pending_${item.id}")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = Strings.undo(language), modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(Strings.undo(language), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    desc: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(desc, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
