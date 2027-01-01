package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Account
import com.example.data.model.BillFrequency
import com.example.data.model.Category
import com.example.data.model.RecurringBill
import com.example.data.repository.TransactionOperationResult
import com.example.ui.components.LocalSuccessToast
import com.example.ui.dialogs.AddRecurringBillDialog
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.LoanOrange
import com.example.util.AppLanguage
import com.example.util.CurrencyFormatter
import com.example.util.FinanceNotificationHelper

@Composable
fun RecurringBillsScreen(
    bills: List<RecurringBill>,
    accounts: List<Account>,
    categories: List<Category>,
    language: AppLanguage,
    onSaveBill: (RecurringBill) -> Unit,
    onDeleteBill: (RecurringBill) -> Unit,
    onToggleActive: (RecurringBill, Boolean) -> Unit,
    onMarkPaid: (RecurringBill, (TransactionOperationResult) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isBn = language == AppLanguage.BN
    val toast = LocalSuccessToast.current

    var hasNotifPermission by remember {
        mutableStateOf(FinanceNotificationHelper.hasNotificationPermission(context))
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
        toast?.show(
            if (granted) {
                if (isBn) "রিমাইন্ডার নোটিফিকেশন চালু হয়েছে" else "Reminder notifications enabled"
            } else {
                if (isBn) "নোটিফিকেশন অনুমতি দেওয়া হয়নি" else "Notification permission denied"
            },
            isError = !granted
        )
    }

    var showAddDialog by remember { mutableStateOf(false) }
    var billToEdit by remember { mutableStateOf<RecurringBill?>(null) }
    var billToDelete by remember { mutableStateOf<RecurringBill?>(null) }

    val accountMap = remember(accounts) { accounts.associateBy { it.id } }
    val categoryMap = remember(categories) { categories.associateBy { it.id } }

    val activeBills = remember(bills) { bills.filter { it.isActive } }
    val dueSoonCount = remember(activeBills) {
        val now = System.currentTimeMillis()
        activeBills.count { it.daysUntilDue(now) <= it.reminderDaysBefore }
    }
    val monthlyEstimate = remember(activeBills) {
        activeBills.sumOf { bill ->
            when (bill.frequency) {
                BillFrequency.WEEKLY -> bill.amount * 4.0
                BillFrequency.MONTHLY -> bill.amount
                BillFrequency.YEARLY -> bill.amount / 12.0
            }
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    showAddDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("fab_add_recurring_bill")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = if (isBn) "নতুন বিল যোগ করুন" else "Add recurring bill"
                )
            }
        },
        modifier = modifier
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
                .testTag("recurring_bills_screen"),
            contentPadding = PaddingValues(top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Summary Strip
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SummaryStat(
                            label = if (isBn) "সক্রিয় বিল" else "Active",
                            value = if (isBn) CurrencyFormatter.toBengaliDigits(activeBills.size.toString()) else activeBills.size.toString(),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryStat(
                            label = if (isBn) "আসন্ন / বাকি" else "Due Soon",
                            value = if (isBn) CurrencyFormatter.toBengaliDigits(dueSoonCount.toString()) else dueSoonCount.toString(),
                            color = if (dueSoonCount > 0) LoanOrange else IncomeGreen,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryStat(
                            label = if (isBn) "মাসিক আনুমানিক" else "Monthly Est.",
                            value = CurrencyFormatter.format(monthlyEstimate, isBn),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1.4f)
                        )
                    }
                }
            }

            // Notification permission hint banner (Android 13+)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, LoanOrange.copy(alpha = 0.45f)),
                        colors = CardDefaults.cardColors(containerColor = LoanOrange.copy(alpha = 0.1f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = LoanOrange,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isBn) "বিল রিমাইন্ডার নোটিফিকেশন বন্ধ আছে" else "Reminder notifications are off",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isBn) "সময়মতো অ্যালার্ট পেতে অনুমতি দিন" else "Allow notifications to get timely bill & budget alerts",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                modifier = Modifier.testTag("bills_enable_notifications_button")
                            ) {
                                Text(if (isBn) "চালু করুন" else "Allow", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            if (bills.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 64.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EventRepeat,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Text(
                                text = if (isBn) "কোনো বিল বা EMI যোগ করা হয়নি" else "No recurring bills or EMIs yet",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isBn) {
                                    "বাড়ি ভাড়া, ওয়াইফাই, বিদ্যুৎ বিল বা EMI যোগ করতে + চাপুন"
                                } else {
                                    "Tap + to schedule rent, WiFi, utility bills, or EMIs"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                val nowMs = System.currentTimeMillis()
                val dueSoonBills = bills.filter { it.isActive && it.daysUntilDue(nowMs) <= it.reminderDaysBefore }
                    .sortedBy { it.nextDueDateMillis }
                val upcomingBills = bills.filter { it.isActive && it.daysUntilDue(nowMs) > it.reminderDaysBefore }
                    .sortedBy { it.nextDueDateMillis }
                val pausedBills = bills.filter { !it.isActive }

                val renderBillCard: @androidx.compose.runtime.Composable (RecurringBill) -> Unit = { bill ->
                    val account = accountMap[bill.accountId]
                    val category = bill.categoryId?.let { categoryMap[it] }
                    RecurringBillCard(
                        bill = bill,
                        accountName = account?.let { if (isBn) it.nameBn else it.name } ?: "—",
                        categoryName = category?.let { if (isBn) it.nameBn else it.name },
                        language = language,
                        onMarkPaid = {
                            onMarkPaid(bill) { res ->
                                when (res) {
                                    is TransactionOperationResult.Success -> {
                                        toast?.show(
                                            if (isBn) "বিল পরিশোধিত ও পরবর্তী তারিখ আপডেট হয়েছে"
                                            else "Bill marked paid & next due date updated"
                                        )
                                    }
                                    is TransactionOperationResult.InsufficientFunds -> {
                                        toast?.show(
                                            if (isBn) "${res.accountName} ওয়ালেটে পর্যাপ্ত ব্যালেন্স নেই"
                                            else "Insufficient balance in ${res.accountName}",
                                            isError = true
                                        )
                                    }
                                    is TransactionOperationResult.Error -> {
                                        toast?.show(res.message, isError = true)
                                    }
                                }
                            }
                        },
                        onToggleActive = { active -> onToggleActive(bill, active) },
                        onEdit = { billToEdit = bill },
                        onDelete = { billToDelete = bill }
                    )
                }

                if (dueSoonBills.isNotEmpty()) {
                    item {
                        Text(
                            text = if (isBn) {
                                "আসন্ন / বাকি (${CurrencyFormatter.toBengaliDigits(dueSoonBills.size.toString())})"
                            } else {
                                "Due & Overdue (${dueSoonBills.size})"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = LoanOrange,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        )
                    }
                    items(dueSoonBills, key = { it.id }) { bill -> renderBillCard(bill) }
                }

                if (upcomingBills.isNotEmpty()) {
                    item {
                        Text(
                            text = if (isBn) {
                                "পরবর্তী বিল (${CurrencyFormatter.toBengaliDigits(upcomingBills.size.toString())})"
                            } else {
                                "Upcoming (${upcomingBills.size})"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 2.dp, top = if (dueSoonBills.isNotEmpty()) 6.dp else 0.dp)
                        )
                    }
                    items(upcomingBills, key = { it.id }) { bill -> renderBillCard(bill) }
                }

                if (pausedBills.isNotEmpty()) {
                    item {
                        Text(
                            text = if (isBn) {
                                "বিরত রাখা বিল (${CurrencyFormatter.toBengaliDigits(pausedBills.size.toString())})"
                            } else {
                                "Paused (${pausedBills.size})"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 2.dp, top = if (dueSoonBills.isNotEmpty() || upcomingBills.isNotEmpty()) 6.dp else 0.dp)
                        )
                    }
                    items(pausedBills, key = { it.id }) { bill -> renderBillCard(bill) }
                }
            }
        }
    }

    if (showAddDialog || billToEdit != null) {
        AddRecurringBillDialog(
            accounts = accounts,
            categories = categories,
            existingBill = billToEdit,
            language = language,
            onSave = { saved ->
                onSaveBill(saved)
                toast?.show(
                    if (billToEdit != null) {
                        if (isBn) "বিল আপডেট হয়েছে" else "Bill updated"
                    } else {
                        if (isBn) "নতুন বিল যোগ হয়েছে" else "Recurring bill added"
                    }
                )
                showAddDialog = false
                billToEdit = null
            },
            onDismiss = {
                showAddDialog = false
                billToEdit = null
            }
        )
    }

    billToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { billToDelete = null },
            title = { Text(if (isBn) "বিল মুছে ফেলবেন?" else "Delete Recurring Bill?") },
            text = {
                Text(
                    if (isBn) "\"${target.displayTitle(true)}\" রিমাইন্ডারটি মুছে ফেলা হবে।"
                    else "Remove \"${target.displayTitle(false)}\" from recurring reminders?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteBill(target)
                        billToDelete = null
                        toast?.show(if (isBn) "বিল মুছে ফেলা হয়েছে" else "Bill removed")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed),
                    modifier = Modifier.testTag("bill_confirm_delete_button")
                ) {
                    Text(if (isBn) "মুছুন" else "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { billToDelete = null }) {
                    Text(if (isBn) "বাতিল" else "Cancel")
                }
            }
        )
    }
}

@Composable
private fun SummaryStat(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun RecurringBillCard(
    bill: RecurringBill,
    accountName: String,
    categoryName: String?,
    language: AppLanguage,
    onMarkPaid: () -> Unit,
    onToggleActive: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isBn = language == AppLanguage.BN
    val days = bill.daysUntilDue()
    val statusColor = when {
        !bill.isActive -> MaterialTheme.colorScheme.onSurfaceVariant
        days < 0 -> ExpenseRed
        days == 0 -> LoanOrange
        days <= bill.reminderDaysBefore -> LoanOrange
        else -> IncomeGreen
    }
    val statusText = when {
        !bill.isActive -> if (isBn) "বিরত" else "Paused"
        days < 0 -> if (isBn) "${CurrencyFormatter.toBengaliDigits((-days).toString())} দিন বাকি ছিল" else "Overdue ${-days}d"
        days == 0 -> if (isBn) "আজ শেষ দিন" else "Due Today"
        else -> if (isBn) "${CurrencyFormatter.toBengaliDigits(days.toString())} দিন বাকি" else "Due in ${days}d"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("recurring_bill_card_${bill.id}"),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (bill.isActive && days <= 0) statusColor.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        ),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                            .background(statusColor.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when {
                                bill.isActive && days < 0 -> Icons.Default.Warning
                                bill.isActive && days <= bill.reminderDaysBefore -> Icons.Default.Schedule
                                else -> Icons.Default.EventRepeat
                            },
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = bill.displayTitle(isBn),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = listOfNotNull(
                                if (isBn) bill.frequency.labelBn else bill.frequency.labelEn,
                                accountName,
                                categoryName
                            ).joinToString(" • "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = CurrencyFormatter.format(bill.amount, isBn),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(statusColor.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "$statusText • ${CurrencyFormatter.formatDateDMY(bill.nextDueDateMillis, isBn)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = statusColor
                    )
                }

                Switch(
                    checked = bill.isActive,
                    onCheckedChange = onToggleActive,
                    modifier = Modifier.testTag("bill_toggle_${bill.id}")
                )
            }

            if (bill.note.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = bill.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onMarkPaid,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("bill_mark_paid_${bill.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isBn) "পরিশোধিত" else "Mark Paid",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("bill_edit_${bill.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = if (isBn) "সম্পাদনা" else "Edit bill",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("bill_delete_${bill.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = if (isBn) "মুছুন" else "Delete bill",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
