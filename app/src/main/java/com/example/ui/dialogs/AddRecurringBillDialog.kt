package com.example.ui.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.Account
import com.example.data.model.BillFrequency
import com.example.data.model.Category
import com.example.data.model.CategoryType
import com.example.data.model.RecurringBill
import com.example.ui.components.AppDatePickerField
import com.example.util.AppLanguage
import com.example.util.CurrencyFormatter
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddRecurringBillDialog(
    accounts: List<Account>,
    categories: List<Category>,
    existingBill: RecurringBill? = null,
    language: AppLanguage,
    onSave: (RecurringBill) -> Unit,
    onDismiss: () -> Unit
) {
    val isBn = language == AppLanguage.BN
    val expenseCategories = remember(categories) {
        categories.filter { it.type == CategoryType.EXPENSE }
    }
    val defaultDueMillis = remember {
        Calendar.getInstance().apply {
            add(Calendar.DAY_OF_MONTH, 7)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    var title by remember(existingBill) { mutableStateOf(existingBill?.title ?: "") }
    var titleBn by remember(existingBill) { mutableStateOf(existingBill?.titleBn ?: "") }
    var amountText by remember(existingBill) {
        mutableStateOf(
            existingBill?.amount?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            } ?: ""
        )
    }
    var selectedAccountId by remember(existingBill, accounts) {
        mutableLongStateOf(existingBill?.accountId ?: accounts.firstOrNull()?.id ?: 0L)
    }
    var selectedCategoryId by remember(existingBill, expenseCategories) {
        mutableStateOf(existingBill?.categoryId ?: expenseCategories.firstOrNull()?.id)
    }
    var frequency by remember(existingBill) { mutableStateOf(existingBill?.frequency ?: BillFrequency.MONTHLY) }
    var nextDueDateMillis by remember(existingBill) {
        mutableLongStateOf(existingBill?.nextDueDateMillis ?: defaultDueMillis)
    }
    var reminderDaysBefore by remember(existingBill) {
        mutableIntStateOf(existingBill?.reminderDaysBefore ?: 1)
    }
    var isActive by remember(existingBill) { mutableStateOf(existingBill?.isActive ?: true) }
    var note by remember(existingBill) { mutableStateOf(existingBill?.note ?: "") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var accountExpanded by remember { mutableStateOf(false) }
    var categoryExpanded by remember { mutableStateOf(false) }

    val selectedAccount = accounts.firstOrNull { it.id == selectedAccountId }
    val selectedCategory = expenseCategories.firstOrNull { it.id == selectedCategoryId }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = when {
                    existingBill != null && isBn -> "বিল / EMI সম্পাদনা"
                    existingBill != null -> "Edit Bill / EMI"
                    isBn -> "নতুন বিল / EMI যোগ করুন"
                    else -> "Add Recurring Bill / EMI"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        errorMessage = null
                    },
                    label = { Text(if (isBn) "বিলের নাম (ইংরেজি)" else "Bill / EMI Name") },
                    placeholder = { Text(if (isBn) "যেমন: House Rent, WiFi" else "e.g. House Rent, WiFi, EMI") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bill_title_input")
                )

                OutlinedTextField(
                    value = titleBn,
                    onValueChange = { titleBn = it },
                    label = { Text(if (isBn) "বাংলা নাম (ঐচ্ছিক)" else "Bengali Name (Optional)") },
                    placeholder = { Text("যেমন: বাড়ি ভাড়া, ওয়াইফাই") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bill_title_bn_input")
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it.filter { ch -> ch.isDigit() || ch == '.' }
                        errorMessage = null
                    },
                    label = { Text(if (isBn) "পরিমাণ (৳)" else "Amount (৳)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bill_amount_input")
                )

                ExposedDropdownMenuBox(
                    expanded = accountExpanded,
                    onExpandedChange = { accountExpanded = !accountExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedAccount?.let { if (isBn) it.nameBn else it.name }
                            ?: if (isBn) "ওয়ালেট নির্বাচন করুন" else "Select Wallet",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(if (isBn) "পেমেন্ট ওয়ালেট" else "Payment Wallet") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = accountExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                            .testTag("bill_account_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = accountExpanded,
                        onDismissRequest = { accountExpanded = false }
                    ) {
                        accounts.forEach { acc ->
                            DropdownMenuItem(
                                text = { Text(if (isBn) acc.nameBn else acc.name) },
                                onClick = {
                                    selectedAccountId = acc.id
                                    accountExpanded = false
                                }
                            )
                        }
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = categoryExpanded,
                    onExpandedChange = { categoryExpanded = !categoryExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedCategory?.let { if (isBn) it.nameBn else it.name }
                            ?: if (isBn) "ক্যাটাগরি নেই" else "No Category",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(if (isBn) "ক্যাটাগরি" else "Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                            .testTag("bill_category_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = categoryExpanded,
                        onDismissRequest = { categoryExpanded = false }
                    ) {
                        expenseCategories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(if (isBn) cat.nameBn else cat.name) },
                                onClick = {
                                    selectedCategoryId = cat.id
                                    categoryExpanded = false
                                }
                            )
                        }
                    }
                }

                Text(
                    text = if (isBn) "পুনরাবৃত্তি চক্র" else "Billing Cycle",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BillFrequency.entries.forEach { item ->
                        FilterChip(
                            selected = frequency == item,
                            onClick = { frequency = item },
                            label = { Text(if (isBn) item.labelBn else item.labelEn) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("bill_freq_${item.name.lowercase()}")
                        )
                    }
                }

                AppDatePickerField(
                    selectedDate = nextDueDateMillis,
                    onDateSelected = { nextDueDateMillis = it },
                    language = language,
                    label = if (isBn) "পরবর্তী পরিশোধের তারিখ" else "Next Due Date",
                    testTag = "bill_due_date_picker"
                )

                Text(
                    text = if (isBn) "কত দিন আগে রিমাইন্ডার পাবেন" else "Remind me before due date",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0, 1, 3, 7).forEach { days ->
                        val label = when {
                            days == 0 && isBn -> "সেদিন"
                            days == 0 -> "Same day"
                            isBn -> "${CurrencyFormatter.toBengaliDigits(days.toString())} দিন"
                            else -> "${days}d"
                        }
                        FilterChip(
                            selected = reminderDaysBefore == days,
                            onClick = { reminderDaysBefore = days },
                            label = { Text(label) },
                            modifier = Modifier.testTag("bill_reminder_${days}d")
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isBn) "রিমাইন্ডার চালু রাখুন" else "Reminder Active",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Switch(
                        checked = isActive,
                        onCheckedChange = { isActive = it },
                        modifier = Modifier.testTag("bill_active_switch")
                    )
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(if (isBn) "নোট (ঐচ্ছিক)" else "Note (Optional)") },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bill_note_input")
                )

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = errorMessage!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedTitle = title.trim()
                    val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
                    when {
                        trimmedTitle.isBlank() -> {
                            errorMessage = if (isBn) "বিলের নাম লিখুন" else "Please enter a bill name."
                        }
                        parsedAmount <= 0.0 -> {
                            errorMessage = if (isBn) "সঠিক টাকার পরিমাণ লিখুন" else "Please enter a valid amount."
                        }
                        selectedAccountId == 0L || accounts.isEmpty() -> {
                            errorMessage = if (isBn) "আগে একটি ওয়ালেট তৈরি করুন" else "Please select a wallet."
                        }
                        else -> {
                            val saved = (existingBill ?: RecurringBill(
                                title = trimmedTitle,
                                amount = parsedAmount,
                                accountId = selectedAccountId,
                                nextDueDateMillis = nextDueDateMillis
                            )).copy(
                                title = trimmedTitle,
                                titleBn = titleBn.trim(),
                                amount = parsedAmount,
                                accountId = selectedAccountId,
                                categoryId = selectedCategoryId,
                                frequency = frequency,
                                nextDueDateMillis = nextDueDateMillis,
                                reminderDaysBefore = reminderDaysBefore,
                                isActive = isActive,
                                note = note.trim()
                            )
                            onSave(saved)
                        }
                    }
                },
                modifier = Modifier.testTag("bill_save_button")
            ) {
                Text(if (isBn) "সেভ করুন" else "Save")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("bill_cancel_button")
            ) {
                Text(if (isBn) "বাতিল" else "Cancel")
            }
        }
    )
}
