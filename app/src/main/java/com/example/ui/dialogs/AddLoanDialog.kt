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
import androidx.compose.material.icons.filled.Info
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
import com.example.data.model.LoanType
import com.example.data.repository.TransactionOperationResult
import com.example.domain.Money
import com.example.ui.components.AppDatePickerField
import com.example.ui.components.IconHelper
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.LoanOrange
import com.example.util.AppLanguage
import com.example.util.CurrencyFormatter
import com.example.util.Strings
import com.example.util.UserProfile

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddLoanDialog(
    accounts: List<Account>,
    accountBalances: Map<Long, Double>,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (personName: String, phone: String, type: LoanType, principalAmount: Double, accountId: Long, date: Long, note: String, (TransactionOperationResult) -> Unit) -> Unit
) {
    val isBn = language == AppLanguage.BN
    var selectedType by remember { mutableStateOf(LoanType.LENT) }
    var personName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var selectedAccountId by remember { mutableStateOf(accounts.firstOrNull()?.id ?: 0L) }

    // MANDATORY Loan Transaction Date Picker
    var loanDate by remember { mutableStateOf(CurrencyFormatter.getTodayLocalTimestamp()) }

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
                    text = Strings.addLoan(language),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Informational notice about non-inflation of income/expense and balance rules
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = LoanOrange,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isBn)
                            "ধার দিলে ক্যাশ/অ্যাকাউন্ট ব্যালেন্স কমে ও পাওনা বাড়ে (খরচ নয়)। ঋণ নিলে ক্যাশ/অ্যাকাউন্ট ব্যালেন্স বাড়ে ও দেনা বাড়ে (আয় নয়)।"
                        else
                            "Lending money decreases liquid cash and increases receivables (not expense). Borrowing increases liquid cash and increases liabilities (not income).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Lent vs Borrowed Switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .padding(4.dp)
            ) {
                val isLent = selectedType == LoanType.LENT

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isLent) LoanOrange else Color.Transparent)
                        .clickable {
                            selectedType = LoanType.LENT
                            errorMessage = null
                        }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = Strings.lentMoney(language),
                        color = if (isLent) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (!isLent) Color(0xFF512DA8) else Color.Transparent)
                        .clickable {
                            selectedType = LoanType.BORROWED
                            errorMessage = null
                        }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = Strings.borrowedMoney(language),
                        color = if (!isLent) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Person Name
            OutlinedTextField(
                value = personName,
                onValueChange = {
                    personName = it
                    errorMessage = null
                },
                label = { Text(Strings.personName(language)) },
                placeholder = { Text(if (isBn) "যেমন: রহিম বা করিম" else "e.g. Rahim or Karim") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("loan_person_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Phone
            OutlinedTextField(
                value = phone,
                onValueChange = { raw ->
                    phone = raw.filter { ch -> ch.isDigit() || ch in "+- ()" }
                    errorMessage = null
                },
                label = { Text(Strings.phone(language)) },
                placeholder = { Text("017XXXXXXXX") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("loan_phone_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Principal Amount
            OutlinedTextField(
                value = amountText,
                onValueChange = {
                    amountText = it.filter { ch -> ch.isDigit() || ch == '.' }
                    errorMessage = null
                },
                label = { Text("${Strings.principal(language)} (BDT ৳)") },
                prefix = { Text("৳ ", fontWeight = FontWeight.Bold) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("loan_amount_input")
            )

            // MANDATORY Loan Date Picker Field
            Spacer(modifier = Modifier.height(14.dp))
            AppDatePickerField(
                selectedDate = loanDate,
                onDateSelected = {
                    loanDate = it
                    errorMessage = null
                },
                language = language,
                label = Strings.transactionDate(language),
                isError = loanDate <= 0L,
                errorMessage = if (loanDate <= 0L) Strings.invalidDateError(language) else null,
                testTag = "loan_date_picker"
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Linked Account Selector with live available balance
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (selectedType == LoanType.LENT)
                        (if (isBn) "টাকা দেওয়া হবে (উৎস):" else "Disbursed From Account:")
                    else
                        (if (isBn) "টাকা জমা হবে (গন্তব্য):" else "Deposited Into Account:"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )

                if (selectedType == LoanType.LENT) {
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

            // Note
            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                label = { Text(Strings.note(language)) },
                placeholder = { Text(if (isBn) "শর্ত বা ফেরতের আনুমানিক তারিখ" else "Terms or expected return") },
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
                    if (personName.isBlank()) {
                        errorMessage = if (isBn) "ব্যক্তির নাম লিখুন" else "Enter person name"
                        return@Button
                    }
                    if (phone.isNotBlank() && !UserProfile.isValidPhoneNumber(phone)) {
                        errorMessage = Strings.pick(
                            language,
                            en = "Enter a valid phone number (digits only)",
                            bn = "সঠিক ফোন নম্বর দিন (শুধুমাত্র সংখ্যা)",
                            hi = "सही फ़ोन नंबर दर्ज करें",
                            de = "Gültige Telefonnummer eingeben",
                            fr = "Entrez un numéro de téléphone valide",
                            it = "Inserisci un numero di telefono valido",
                            es = "Ingresa un número de teléfono válido",
                            ar = "أدخل رقم هاتف صالحًا"
                        )
                        return@Button
                    }
                    val amountPoysha = Money.parseToPoysha(amountText)
                    if (amountPoysha == null || amountPoysha <= 0L) {
                        errorMessage = if (isBn) "সঠিক পরিমাণ লিখুন" else "Enter valid principal amount"
                        return@Button
                    }
                    val amountVal = Money.fromPoysha(amountPoysha)
                    if (selectedAccountId == 0L) {
                        errorMessage = if (isBn) "অ্যাকাউন্ট নির্বাচন করুন" else "Select an account"
                        return@Button
                    }
                    if (loanDate <= 0L) {
                        errorMessage = Strings.invalidDateError(language)
                        return@Button
                    }

                    // STRICT CHECK (exact poysha): Lending money requires sufficient balance
                    val availablePoysha = Money.toPoysha(selectedAccountBalance)
                    if (selectedType == LoanType.LENT && amountPoysha > availablePoysha) {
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

                    isSubmitting = true
                    onSave(
                        personName.trim(),
                        phone.trim(),
                        selectedType,
                        amountVal,
                        selectedAccountId,
                        loanDate,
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
                    .testTag("save_loan_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (selectedType == LoanType.LENT) LoanOrange else Color(0xFF512DA8)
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
