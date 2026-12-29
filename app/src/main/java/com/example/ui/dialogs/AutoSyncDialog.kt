package com.example.ui.dialogs

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.core.content.ContextCompat
import com.example.data.model.Account
import com.example.data.model.Category
import com.example.data.model.PendingTransaction
import com.example.data.model.PendingTxStatus
import com.example.data.model.TransactionType
import com.example.data.repository.TransactionOperationResult
import com.example.ui.MessageIngestResult
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.LoanOrange
import com.example.util.AppLanguage
import com.example.util.AutoSyncManager
import com.example.util.CurrencyFormatter
import com.example.util.Strings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutoSyncDialog(
    language: AppLanguage,
    isListenerGranted: Boolean,
    pendingItems: List<PendingTransaction>,
    allPendingItems: List<PendingTransaction>,
    accounts: List<Account>,
    accountBalances: Map<Long, Double>,
    categories: List<Category>,
    onApprovePending: (
        pending: PendingTransaction,
        accountId: Long,
        categoryId: Long?,
        toAccountId: Long?,
        bypassBalanceCheck: Boolean,
        onResult: (TransactionOperationResult) -> Unit
    ) -> Unit,
    onReconcilePending: (
        pending: PendingTransaction,
        accountId: Long,
        categoryId: Long?,
        onResult: (TransactionOperationResult) -> Unit
    ) -> Unit,
    onUndoPending: (pending: PendingTransaction, onDone: (Boolean) -> Unit) -> Unit,
    onDismissPending: (PendingTransaction) -> Unit,
    onApproveAllMatched: (onDone: (Int, Int) -> Unit) -> Unit,
    onClearProcessed: () -> Unit,
    onIngestRawMessage: (sender: String, body: String, onResult: (MessageIngestResult) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isBn = language == AppLanguage.BN
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedTab by remember { mutableIntStateOf(0) }
    var isEnabled by remember { mutableStateOf(AutoSyncManager.isEnabled(context)) }
    var isAutoPost by remember { mutableStateOf(AutoSyncManager.isAutoPostEnabled(context)) }
    var isInstantAlert by remember { mutableStateOf(AutoSyncManager.isInstantAlertEnabled(context)) }
    var isAutoPairTransfer by remember { mutableStateOf(AutoSyncManager.isAutoPairTransferEnabled(context)) }
    var isSeparateFee by remember { mutableStateOf(AutoSyncManager.isSeparateFeeEnabled(context)) }
    var hasPostNotifPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else true
        )
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPostNotifPermission = granted
        Toast.makeText(
            context,
            if (granted) {
                if (isBn) "অ্যালার্ট অনুমতি চালু হয়েছে" else "Instant alerts enabled"
            } else {
                if (isBn) "অ্যালার্ট অনুমতি দেওয়া হয়নি" else "Notification permission denied"
            },
            Toast.LENGTH_SHORT
        ).show()
    }

    val lastSyncTime = AutoSyncManager.getLastSyncTime(context)
    val lastSource = AutoSyncManager.getLastSource(context)
    val detectedTotal = AutoSyncManager.getDetectedTotal(context)
    val processedHistory = remember(allPendingItems) {
        allPendingItems.filter { it.status != PendingTxStatus.PENDING }.take(20)
    }

    val isLiveReady = isEnabled && isListenerGranted
    val statusColor = when {
        isLiveReady -> IncomeGreen
        !isListenerGranted -> LoanOrange
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val statusLabel = when {
        isLiveReady -> Strings.autoSyncActive(language)
        !isListenerGranted -> Strings.autoSyncNeedsAccess(language)
        else -> Strings.autoSyncPaused(language)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 680.dp)
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = Strings.autoSyncTitle(language),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = Strings.autoSyncSubtitle(language),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("autosync_close_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = Strings.close(language))
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Compact Live Status Card
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = statusColor.copy(alpha = 0.1f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(statusColor.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isLiveReady) Icons.Default.CheckCircle else Icons.Default.Warning,
                            contentDescription = statusLabel,
                            tint = statusColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = statusLabel,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = statusColor
                        )
                        val meta = if (lastSyncTime > 0L) {
                            val t = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(lastSyncTime))
                            if (isBn) "সর্বশেষ: $lastSource • $t • মোট $detectedTotal টি" else "Last: $lastSource • $t • $detectedTotal total"
                        } else {
                            if (isBn) "OTP ও প্রোমো মেসেজ স্বয়ংক্রিয়ভাবে বাদ দেওয়া হয়" else "OTP, PIN & promo alerts auto-blocked"
                        }
                        Text(
                            text = meta,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!isListenerGranted) {
                        TextButton(
                            onClick = { AutoSyncManager.openNotificationListenerSettings(context) },
                            modifier = Modifier.testTag("grant_notification_access_button")
                        ) {
                            Text(
                                text = if (isBn) "চালু করুন" else "Enable",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 3 Tabs: Pending | Paste SMS | Settings
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        val badge = if (pendingItems.isNotEmpty()) " (${pendingItems.size})" else ""
                        Text("${Strings.pendingQueue(language)}$badge", fontSize = 12.sp, maxLines = 1)
                    },
                    modifier = Modifier.testTag("autosync_tab_pending")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(Strings.pasteSmsTab(language), fontSize = 12.sp, maxLines = 1) },
                    modifier = Modifier.testTag("autosync_tab_paste")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text(Strings.settingsAndHistory(language), fontSize = 12.sp, maxLines = 1) },
                    modifier = Modifier.testTag("autosync_tab_settings")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (selectedTab) {
                    0 -> PendingQueueTab(
                        language = language,
                        pendingItems = pendingItems,
                        accounts = accounts,
                        accountBalances = accountBalances,
                        categories = categories,
                        onApprovePending = { pending, accId, catId, toAccId, bypass ->
                            onApprovePending(pending, accId, catId, toAccId, bypass) { res ->
                                val msg = when (res) {
                                    is TransactionOperationResult.Success -> if (isBn) "ওয়ালেট আপডেট হয়েছে!" else "Wallet updated!"
                                    is TransactionOperationResult.InsufficientFunds -> if (isBn) "অপর্যাপ্ত ব্যালেন্স" else "Insufficient balance"
                                    is TransactionOperationResult.Error -> res.message
                                }
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        },
                        onReconcilePending = { pending, accId, catId ->
                            onReconcilePending(pending, accId, catId) { res ->
                                val msg = if (res is TransactionOperationResult.Success) {
                                    if (isBn) "ব্যাংক ব্যালেন্সের সাথে মেলানো হয়েছে!" else "Synced with bank balance!"
                                } else {
                                    if (isBn) "আপডেট ব্যর্থ হয়েছে" else "Update failed"
                                }
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        },
                        onDismissPending = onDismissPending,
                        onApproveAllMatched = {
                            onApproveAllMatched { approved, skipped ->
                                val msg = if (isBn) {
                                    "${approved}টি যোগ হয়েছে, ${skipped}টি বাকি আছে"
                                } else {
                                    "Approved $approved, skipped $skipped"
                                }
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        }
                    )

                    1 -> PasteSmsTab(
                        language = language,
                        onIngestRawMessage = { sender, body ->
                            onIngestRawMessage(sender, body) { result ->
                                val msg = when (result) {
                                    is MessageIngestResult.Added -> {
                                        selectedTab = 0
                                        if (isBn) {
                                            "শনাক্ত হয়েছে: ${CurrencyFormatter.format(result.pending.amount, true)}" +
                                                (result.matchedWalletName?.let { " → $it" } ?: "")
                                        } else {
                                            "Detected: ${CurrencyFormatter.format(result.pending.amount, false)}" +
                                                (result.matchedWalletName?.let { " → $it" } ?: "")
                                        }
                                    }
                                    is MessageIngestResult.PairedTransfer -> {
                                        selectedTab = 0
                                        if (isBn) {
                                            "ট্রান্সফার হিসেবে অটো-পেয়ার হয়েছে: ${CurrencyFormatter.format(result.pending.amount, true)}"
                                        } else {
                                            "Auto-paired as Transfer: ${CurrencyFormatter.format(result.pending.amount, false)}"
                                        }
                                    }
                                    is MessageIngestResult.Duplicate -> {
                                        if (isBn) "এই লেনদেনটি আগেই যোগ করা হয়েছে" else "Duplicate transaction skipped"
                                    }
                                    MessageIngestResult.UnrecognizedOrBlocked -> {
                                        if (isBn) "OTP/প্রোমো অথবা অচেনা মেসেজ — বাদ দেওয়া হয়েছে" else "OTP, promo, or unrecognized message blocked"
                                    }
                                }
                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                            }
                        }
                    )

                    2 -> AutoSyncSettingsTab(
                        language = language,
                        accounts = accounts,
                        isEnabled = isEnabled,
                        isAutoPost = isAutoPost,
                        isInstantAlert = isInstantAlert,
                        isAutoPairTransfer = isAutoPairTransfer,
                        isSeparateFee = isSeparateFee,
                        isListenerGranted = isListenerGranted,
                        hasPostNotifPermission = hasPostNotifPermission,
                        processedHistory = processedHistory,
                        onToggleEnabled = { checked ->
                            isEnabled = checked
                            AutoSyncManager.setEnabled(context, checked)
                            if (checked && !isListenerGranted) {
                                AutoSyncManager.openNotificationListenerSettings(context)
                            }
                        },
                        onToggleAutoPost = { checked ->
                            isAutoPost = checked
                            AutoSyncManager.setAutoPostEnabled(context, checked)
                        },
                        onToggleInstantAlert = { checked ->
                            isInstantAlert = checked
                            AutoSyncManager.setInstantAlertEnabled(context, checked)
                            if (checked && !hasPostNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        onToggleAutoPairTransfer = { checked ->
                            isAutoPairTransfer = checked
                            AutoSyncManager.setAutoPairTransferEnabled(context, checked)
                        },
                        onToggleSeparateFee = { checked ->
                            isSeparateFee = checked
                            AutoSyncManager.setSeparateFeeEnabled(context, checked)
                        },
                        onOpenListenerSettings = { AutoSyncManager.openNotificationListenerSettings(context) },
                        onRequestNotifPermission = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        onUndoProcessed = { item ->
                            onUndoPending(item) { undone ->
                                Toast.makeText(
                                    context,
                                    if (undone) {
                                        if (isBn) "লেনদেন পূর্বাবস্থায় ফেরানো হয়েছে" else "Transaction undone & returned to queue"
                                    } else {
                                        if (isBn) "পূর্বাবস্থায় ফেরানো যায়নি" else "Could not undo"
                                    },
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        onClearProcessed = onClearProcessed
                    )
                }
            }
        }
    }
}

@Composable
private fun PendingQueueTab(
    language: AppLanguage,
    pendingItems: List<PendingTransaction>,
    accounts: List<Account>,
    accountBalances: Map<Long, Double>,
    categories: List<Category>,
    onApprovePending: (PendingTransaction, Long, Long?, Long?, Boolean) -> Unit,
    onReconcilePending: (PendingTransaction, Long, Long?) -> Unit,
    onDismissPending: (PendingTransaction) -> Unit,
    onApproveAllMatched: () -> Unit
) {
    val isBn = language == AppLanguage.BN
    if (pendingItems.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 28.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.NotificationsActive,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = Strings.noPendingTransactions(language),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = Strings.noPendingHint(language),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        // Pending Summary Strip
        val totalIn = pendingItems.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        val totalOut = pendingItems.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "+${CurrencyFormatter.formatCompact(totalIn, isBn)}",
                color = IncomeGreen,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
            Text(
                text = "${pendingItems.size} ${if (isBn) "টি অপেক্ষমাণ" else "pending"}",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp
            )
            Text(
                text = "-${CurrencyFormatter.formatCompact(totalOut, isBn)}",
                color = ExpenseRed,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }

        if (pendingItems.count { it.matchedAccountId != null } >= 2) {
            Button(
                onClick = onApproveAllMatched,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("approve_all_matched_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(Strings.approveAllMatched(language), fontWeight = FontWeight.Bold)
            }
        }
        pendingItems.forEach { item ->
            AutoSyncPendingCard(
                pending = item,
                accounts = accounts,
                accountBalances = accountBalances,
                categories = categories,
                language = language,
                onApprove = { accId, catId, toAccId, bypass ->
                    onApprovePending(item, accId, catId, toAccId, bypass)
                },
                onReconcileAndApprove = { accId, catId ->
                    onReconcilePending(item, accId, catId)
                },
                onDismiss = { onDismissPending(item) }
            )
        }
    }
}

@Composable
private fun PasteSmsTab(
    language: AppLanguage,
    onIngestRawMessage: (sender: String, body: String) -> Unit
) {
    val isBn = language == AppLanguage.BN
    var sender by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }

    val samples = remember {
        listOf(
            Triple("bKash +", "bKash", "You have received Tk 2,500.00 from 01712345678. Ref: Freelance. Fee Tk 0.00. Balance Tk 14,500.00. TrxID 9AB12CD34E at 29/12/2026."),
            Triple("DBBL -", "DBBL", "DBBL: Your A/C ****1234 debited by BDT 1,250.00 at Shwapno on 29-12-26. Avl Bal BDT 35,400.50. TxnID DB998877."),
            Triple("Pair Out", "DBBL", "DBBL: Your A/C ****1234 debited by BDT 5,000.00 on 29-12-26. Avl Bal BDT 30,000.00. TxnID TR111111."),
            Triple("Pair In", "bKash", "You have received Tk 5,000.00. Fee Tk 0.00. Balance Tk 19,500.00. TrxID BK222222."),
            Triple("Nagad -", "Nagad", "Cash Out Tk 1,000.00 successful. Fee Tk 11.49. Balance Tk 3,200.00. TrxID NG776655."),
            Triple("OTP Block", "bKash", "Your bKash verification code is 123456. Do not share this OTP with anyone.")
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = if (isBn) "দ্রুত টেস্ট স্যাম্পল:" else "Quick Test Samples:",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            samples.forEach { (label, s, b) ->
                FilterChip(
                    selected = sender == s && body == b,
                    onClick = {
                        sender = s
                        body = b
                    },
                    label = { Text(label, fontSize = 12.sp) }
                )
            }
        }

        OutlinedTextField(
            value = sender,
            onValueChange = { sender = it },
            label = { Text(Strings.senderLabel(language)) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("paste_sms_sender")
        )

        OutlinedTextField(
            value = body,
            onValueChange = { body = it },
            label = { Text(Strings.bankSmsHint(language)) },
            minLines = 3,
            maxLines = 5,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("paste_sms_body")
        )

        Button(
            onClick = {
                if (body.isNotBlank()) {
                    onIngestRawMessage(sender, body)
                }
            },
            enabled = body.isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("parse_sms_button"),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(Strings.parseAndQueue(language), fontWeight = FontWeight.Bold)
        }
    }
}
