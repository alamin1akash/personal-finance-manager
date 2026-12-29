package com.example.ui.dialogs

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Account
import com.example.data.model.Loan
import com.example.data.model.LoanType
import com.example.data.repository.TransactionOperationResult
import com.example.domain.Money
import com.example.ui.components.AppDatePickerField
import com.example.ui.components.IconHelper
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.LoanOrange
import com.example.util.AppLanguage
import com.example.util.CurrencyFormatter
import com.example.util.Strings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoanPaymentDialog(
    loan: Loan,
    accounts: List<Account>,
    accountBalances: Map<Long, Double>,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSavePayment: (amount: Double, accountId: Long, date: Long, note: String, (TransactionOperationResult) -> Unit) -> Unit
) {
    val isBn = language == AppLanguage.BN
    val isLent = loan.type == LoanType.LENT
    var amountText by remember { mutableStateOf("") }
    var selectedAccountId by remember { mutableStateOf(loan.accountId) }
    // MANDATORY DATE FIELD: Defaults to today in local timezone
    var paymentDate by remember { mutableStateOf(CurrencyFormatter.getTodayLocalTimestamp()) }
    var noteText by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    LaunchedEffect(accounts) {
        if (selectedAccountId == 0L && accounts.isNotEmpty()) {
            selectedAccountId = accounts.first().id
        }
    }

    val selectedAccountBalance = accountBalances[selectedAccountId] ?: 0.0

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isLent) Strings.collectPayment(language) else Strings.repay(language),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Loan info card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = loan.personName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${Strings.principal(language)}: ${CurrencyFormatter.format(loan.principalAmount, isBn)}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "${Strings.remaining(language)}: ${CurrencyFormatter.format(loan.remainingAmount, isBn)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = LoanOrange
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Amount field + Quick Fill Full Remaining button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = Strings.amount(language),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )

                OutlinedButton(
                    onClick = {
                        amountText = Money.formatPlainDecimal(Money.toPoysha(loan.remainingAmount))
                    },
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = if (isBn) "সম্পূর্ণ বাকি (${CurrencyFormatter.formatCompact(loan.remainingAmount, isBn)})" else "Full Remaining",
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            OutlinedTextField(
                value = amountText,
                onValueChange = {
                    amountText = it.filter { ch -> ch.isDigit() || ch == '.' }
                    errorMessage = null
                },
                prefix = { Text("৳ ", fontWeight = FontWeight.Bold) },
                placeholder = { Text("0.00") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("payment_amount_input")
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Account selection with live available balance
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isLent)
                        (if (isBn) "টাকা জমা হবে:" else "Deposit Into Account:")
                    else
                        (if (isBn) "টাকা পরিশোধ হবে:" else "Pay From Account:"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )

                if (!isLent) {
                    Text(
                        text = "${Strings.availableBalance(language)}: ${CurrencyFormatter.format(selectedAccountBalance, isBn)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = if (selectedAccountBalance > 0) MaterialTheme.colorScheme.primary else ExpenseRed
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(accounts) { acc ->
                    val accBal = accountBalances[acc.id] ?: 0.0
                    FilterChip(
                        selected = acc.id == selectedAccountId,
                        onClick = {
                            selectedAccountId = acc.id
                            errorMessage = null
                        },
                        label = { Text("${if (isBn) acc.nameBn else acc.name} (${CurrencyFormatter.formatCompact(accBal, isBn)})") },
                        leadingIcon = {
                            Icon(
                                imageVector = IconHelper.getIcon(acc.iconName),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Mandatory Transaction Date Picker (DD/MM/YYYY)
            AppDatePickerField(
                selectedDate = paymentDate,
                onDateSelected = {
                    paymentDate = it
                    errorMessage = null
                },
                language = language,
                label = if (isLent)
                    (if (isBn) "আদায়ের তারিখ *" else "Collection Date *")
                else
                    (if (isBn) "পরিশোধের তারিখ *" else "Repayment Date *"),
                testTag = "loan_payment_date_picker"
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Note
            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                label = { Text(Strings.note(language)) },
                placeholder = { Text(if (isBn) "যেমন: ১ম কিস্তি বা আংশিক ফেরত" else "e.g. 1st installment or partial repayment") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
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

            Button(
                onClick = {
                    if (isSubmitting) return@Button
                    val amountPoysha = Money.parseToPoysha(amountText)
                    if (amountPoysha == null || amountPoysha <= 0L) {
                        errorMessage = if (isBn) "সঠিক পরিমাণ লিখুন" else "Enter valid amount"
                        return@Button
                    }
                    val amountVal = Money.fromPoysha(amountPoysha)
                    val remainingPoysha = (Money.toPoysha(loan.principalAmount) - Money.toPoysha(loan.paidAmount)).coerceAtLeast(0L)
                    if (amountPoysha > remainingPoysha) {
                        errorMessage = if (isBn)
                            "পরিশোধের পরিমাণ বাকি টাকার (${Money.formatPoysha(remainingPoysha, isBn)}) চেয়ে বেশি হতে পারে না"
                        else
                            "Payment amount cannot exceed outstanding principal (${Money.formatPoysha(remainingPoysha, isBn)})"
                        return@Button
                    }

                    // STRICT CHECK (exact poysha): Repaying borrowed money requires sufficient balance
                    val availablePoysha = Money.toPoysha(selectedAccountBalance)
                    if (!isLent && amountPoysha > availablePoysha) {
                        val acc = accounts.find { it.id == selectedAccountId }
                        val accName = acc?.let { if (isBn) it.nameBn else it.name } ?: "Account"
                        errorMessage = Strings.insufficientBalanceWarning(
                            accountName = accName,
                            available = Money.formatPoysha(availablePoysha, isBn),
                            requested = Money.formatPoysha(amountPoysha, isBn),
                            lang = language
                        )
                        return@Button
                    }

                    // MANDATORY DATE VALIDATION: Reject saving if date is missing or invalid
                    if (paymentDate <= 0L) {
                        errorMessage = Strings.invalidDateError(language)
                        return@Button
                    }

                    isSubmitting = true
                    onSavePayment(amountVal, selectedAccountId, paymentDate, noteText.trim()) { result ->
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
                    .testTag("save_payment_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isLent) IncomeGreen else LoanOrange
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
