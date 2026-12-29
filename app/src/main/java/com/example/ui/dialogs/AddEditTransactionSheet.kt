package com.example.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Account
import com.example.data.model.Category
import com.example.data.model.CategoryType
import com.example.data.model.Transaction
import com.example.data.model.TransactionType
import com.example.data.repository.TransactionOperationResult
import com.example.domain.Money
import com.example.ui.components.AppDatePickerField
import com.example.ui.components.IconHelper
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.util.AppLanguage
import com.example.util.CurrencyFormatter
import com.example.util.Strings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditTransactionSheet(
    initialType: TransactionType = TransactionType.EXPENSE,
    transactionToEdit: Transaction? = null,
    accounts: List<Account>,
    accountBalances: Map<Long, Double>,
    categories: List<Category>,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (TransactionType, Double, Long, Long?, Long, String, (TransactionOperationResult) -> Unit) -> Unit
) {
    val isBn = language == AppLanguage.BN
    val isEditing = transactionToEdit != null

    var selectedType by remember {
        mutableStateOf(
            transactionToEdit?.type ?: if (initialType == TransactionType.TRANSFER) TransactionType.EXPENSE else initialType
        )
    }
    var amountText by remember {
        mutableStateOf(transactionToEdit?.amount?.toString() ?: "")
    }
    var noteText by remember {
        mutableStateOf(transactionToEdit?.note ?: "")
    }
    var selectedAccountId by remember {
        mutableStateOf(transactionToEdit?.accountId ?: accounts.firstOrNull()?.id ?: 0L)
    }

    // MANDATORY DATE FIELD: Defaults to today's date in local timezone, or preserves existing date when editing
    var transactionDate by remember {
        mutableStateOf(
            if (transactionToEdit != null && transactionToEdit.date > 0)
                transactionToEdit.date
            else
                CurrencyFormatter.getTodayLocalTimestamp()
        )
    }

    var isSubmitting by remember { mutableStateOf(false) }

    LaunchedEffect(accounts) {
        if (selectedAccountId == 0L && accounts.isNotEmpty()) {
            selectedAccountId = transactionToEdit?.accountId ?: accounts.first().id
        }
    }

    val filteredCategories = remember(categories, selectedType) {
        categories.filter {
            if (selectedType == TransactionType.INCOME) it.type == CategoryType.INCOME else it.type == CategoryType.EXPENSE
        }
    }
    var selectedCategoryId by remember {
        mutableStateOf(transactionToEdit?.categoryId ?: filteredCategories.firstOrNull()?.id)
    }
    LaunchedEffect(filteredCategories) {
        if (selectedCategoryId == null || filteredCategories.none { it.id == selectedCategoryId }) {
            selectedCategoryId = filteredCategories.firstOrNull()?.id
        }
    }

    val currentAccountBalance = accountBalances[selectedAccountId] ?: 0.0

    var errorMessage by remember { mutableStateOf<String?>(null) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEditing) {
                        Strings.editTransaction(language)
                    } else {
                        if (selectedType == TransactionType.INCOME) Strings.addIncome(language) else Strings.addExpense(language)
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Income / Expense Switcher Tabs (Only if creating new)
            if (!isEditing) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        .padding(4.dp)
                ) {
                    val isIncomeSelected = selectedType == TransactionType.INCOME
                    // Expense Tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (!isIncomeSelected) ExpenseRed else Color.Transparent)
                            .clickable {
                                selectedType = TransactionType.EXPENSE
                                errorMessage = null
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = Strings.expense(language),
                            color = if (!isIncomeSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Income Tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isIncomeSelected) IncomeGreen else Color.Transparent)
                            .clickable {
                                selectedType = TransactionType.INCOME
                                errorMessage = null
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = Strings.income(language),
                            color = if (isIncomeSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            // Amount Field
            OutlinedTextField(
                value = amountText,
                onValueChange = {
                    amountText = it.filter { ch -> ch.isDigit() || ch == '.' }
                    errorMessage = null
                },
                label = { Text("${Strings.amount(language)} (BDT ৳)") },
                placeholder = { Text("0.00") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("amount_input"),
                prefix = {
                    Text("৳ ", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            )

            // MANDATORY Transaction Date Picker Field
            Spacer(modifier = Modifier.height(14.dp))
            AppDatePickerField(
                selectedDate = transactionDate,
                onDateSelected = {
                    transactionDate = it
                    errorMessage = null
                },
                language = language,
                label = Strings.transactionDate(language),
                isError = transactionDate <= 0L,
                errorMessage = if (transactionDate <= 0L) Strings.invalidDateError(language) else null,
                testTag = "transaction_date_picker"
            )

            // Account Selector & Available Balance Display
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = Strings.selectAccount(language),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = "${Strings.availableBalance(language)}: ${CurrencyFormatter.format(currentAccountBalance, isBn)}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = if (currentAccountBalance > 0) MaterialTheme.colorScheme.primary else ExpenseRed
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(accounts) { acc ->
                    val isSelected = acc.id == selectedAccountId
                    val accBal = accountBalances[acc.id] ?: 0.0
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            selectedAccountId = acc.id
                            errorMessage = null
                        },
                        label = {
                            Text("${if (isBn) acc.nameBn else acc.name} (${CurrencyFormatter.formatCompact(accBal, isBn)})")
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = IconHelper.getIcon(acc.iconName),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Category Selector
            Text(
                text = Strings.selectCategory(language),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredCategories) { cat ->
                    val isSelected = cat.id == selectedCategoryId
                    val catColor = try {
                        Color(android.graphics.Color.parseColor(cat.colorHex))
                    } catch (_: Exception) {
                        MaterialTheme.colorScheme.primary
                    }

                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedCategoryId = cat.id },
                        label = {
                            Text(if (isBn) cat.nameBn else cat.name)
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = IconHelper.getIcon(cat.iconName),
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.colorScheme.primary else catColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Note Field
            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                label = { Text(Strings.note(language)) },
                placeholder = { Text(if (isBn) "যেমন: মাসিক মুদি সদাই বা বিদ্যুৎ বিল" else "e.g. Monthly groceries or electricity") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("note_input")
            )

            // Error banner if any
            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Card(
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = ExpenseRed.copy(alpha = 0.12f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = ExpenseRed,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = errorMessage!!,
                            color = ExpenseRed,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Save Button
            Button(
                onClick = {
                    if (isSubmitting) return@Button
                    val amountPoysha = Money.parseToPoysha(amountText)
                    if (amountPoysha == null || amountPoysha <= 0L) {
                        errorMessage = if (isBn) "অনুগ্রহ করে সঠিক পরিমাণ লিখুন (০ এর বেশি)" else "Please enter a valid amount greater than 0"
                        return@Button
                    }
                    val amountVal = Money.fromPoysha(amountPoysha)
                    if (selectedAccountId == 0L) {
                        errorMessage = if (isBn) "অনুগ্রহ করে একটি অ্যাকাউন্ট নির্বাচন করুন" else "Please select an account"
                        return@Button
                    }
                    // MANDATORY DATE VALIDATION: Reject saving if date is missing or <= 0
                    if (transactionDate <= 0L) {
                        errorMessage = Strings.invalidDateError(language)
                        return@Button
                    }

                    // STRICT ACCOUNT-LEVEL BALANCE ENFORCEMENT (exact poysha):
                    // When editing an existing expense on the same account, credit back its old amount first.
                    val baseBalancePoysha = Money.toPoysha(currentAccountBalance)
                    val previousCreditPoysha = if (
                        transactionToEdit != null &&
                        transactionToEdit.type == TransactionType.EXPENSE &&
                        transactionToEdit.accountId == selectedAccountId
                    ) {
                        Money.toPoysha(transactionToEdit.amount)
                    } else 0L
                    val effectiveAvailablePoysha = Money.add(baseBalancePoysha, previousCreditPoysha)

                    if (selectedType == TransactionType.EXPENSE && amountPoysha > effectiveAvailablePoysha) {
                        val acc = accounts.find { it.id == selectedAccountId }
                        val accName = acc?.let { if (isBn) it.nameBn else it.name } ?: "Account"
                        errorMessage = Strings.insufficientBalanceWarning(
                            accountName = accName,
                            available = Money.formatPoysha(effectiveAvailablePoysha, isBn),
                            requested = Money.formatPoysha(amountPoysha, isBn),
                            lang = language
                        )
                        return@Button
                    }

                    isSubmitting = true
                    onSave(
                        selectedType,
                        amountVal,
                        selectedAccountId,
                        selectedCategoryId,
                        transactionDate,
                        noteText.trim()
                    ) { result ->
                        isSubmitting = false
                        when (result) {
                            is TransactionOperationResult.Success -> {
                                onDismiss()
                            }
                            is TransactionOperationResult.InsufficientFunds -> {
                                errorMessage = Strings.insufficientBalanceWarning(
                                    accountName = result.accountName,
                                    available = CurrencyFormatter.format(result.availableBalance, isBn),
                                    requested = CurrencyFormatter.format(result.requestedAmount, isBn),
                                    lang = language
                                )
                            }
                            is TransactionOperationResult.Error -> {
                                errorMessage = result.message
                            }
                        }
                    }
                },
                enabled = !isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_transaction_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (selectedType == TransactionType.INCOME) IncomeGreen else ExpenseRed
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = Strings.save(language),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }
    }
}
