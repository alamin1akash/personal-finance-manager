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
import androidx.compose.material3.Button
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
import com.example.data.model.AccountType
import com.example.domain.Money
import com.example.ui.components.AppDatePickerField
import com.example.ui.components.IconHelper
import com.example.util.AppLanguage
import com.example.util.CurrencyFormatter
import com.example.util.Strings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddAccountDialog(
    language: AppLanguage,
    hasCashAccount: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        nameBn: String,
        type: AccountType,
        openingBalance: Double,
        openingBalanceDate: Long,
        colorHex: String,
        iconName: String,
        last4Digits: String,
        senderKeywords: String
    ) -> Unit
) {
    val isBn = language == AppLanguage.BN
    val availableTypes = remember(hasCashAccount) {
        AccountType.values().filter { !hasCashAccount || it != AccountType.CASH }
    }
    var nameEn by remember { mutableStateOf("") }
    var nameBn by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(AccountType.BANK) }
    var openingBalanceText by remember { mutableStateOf("0") }
    var last4Digits by remember { mutableStateOf("") }
    var senderKeywords by remember { mutableStateOf("") }
    // MANDATORY opening balance date: Defaults to today in local timezone
    var openingBalanceDate by remember { mutableStateOf(CurrencyFormatter.getTodayLocalTimestamp()) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val colorAndIcon = when (selectedType) {
        AccountType.CASH -> Pair("#1B5E20", "payments")
        AccountType.BANK -> Pair("#0D47A1", "account_balance")
        AccountType.BKASH -> Pair("#D12053", "phone_android")
        AccountType.NAGAD -> Pair("#F57C00", "account_balance_wallet")
        AccountType.OTHER -> Pair("#D97706", "currency_bitcoin")
    }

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
                    text = Strings.addAccount(language),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Account Type
            Text(
                text = Strings.accountType(language),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(availableTypes) { type ->
                    val label = when (type) {
                        AccountType.CASH -> if (isBn) "ক্যাশ" else "Cash"
                        AccountType.BANK -> if (isBn) "ব্যাংক" else "Bank"
                        AccountType.BKASH -> "bKash"
                        AccountType.NAGAD -> "Nagad"
                        AccountType.OTHER -> if (isBn) "ক্রিপ্টো" else "Crypto"
                    }
                    FilterChip(
                        selected = type == selectedType,
                        onClick = { selectedType = type },
                        label = { Text(label) }
                    )
                }
            }
            if (hasCashAccount) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = Strings.pick(
                        language,
                        en = "Cash is a single wallet option and does not have sub-accounts.",
                        bn = "ক্যাশ একটি একক ওয়ালেট — এর কোনো সাব-অ্যাকাউন্ট যোগ করা যাবে না।",
                        hi = "कैश केवल एक ही वॉलेट है; इसका कोई सब-अकाउंट नहीं होगा।",
                        de = "Bargeld ist eine einzelne Wallet ohne Unterkonten.",
                        fr = "Les espèces sont un portefeuille unique sans sous-comptes.",
                        it = "Contanti è un portafoglio singolo senza sottoconti."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Name EN
            OutlinedTextField(
                value = nameEn,
                onValueChange = {
                    nameEn = it
                    errorMessage = null
                },
                label = { Text("${Strings.accountName(language)} (English)") },
                placeholder = { Text("e.g. Dutch Bangla Bank, Binance") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("account_name_en")
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Name BN
            OutlinedTextField(
                value = nameBn,
                onValueChange = { nameBn = it },
                label = { Text("${Strings.accountName(language)} (বাংলা - ঐচ্ছিক)") },
                placeholder = { Text("যেমন: ডাচ বাংলা ব্যাংক, রকেট") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Opening Balance
            OutlinedTextField(
                value = openingBalanceText,
                onValueChange = {
                    openingBalanceText = it.filter { ch -> ch.isDigit() || ch == '.' }
                },
                label = { Text(Strings.openingBalance(language)) },
                prefix = { Text("৳ ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("account_opening_balance")
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Mandatory Opening Balance Date Picker (DD/MM/YYYY)
            AppDatePickerField(
                selectedDate = openingBalanceDate,
                onDateSelected = {
                    openingBalanceDate = it
                    errorMessage = null
                },
                language = language,
                label = if (isBn) "প্রারম্ভিক ব্যালেন্সের তারিখ *" else "Opening Balance Date *",
                testTag = "account_opening_date_picker"
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Optional Auto-Sync mapping fields
            OutlinedTextField(
                value = last4Digits,
                onValueChange = { input ->
                    last4Digits = input.filter { it.isDigit() }.take(4)
                },
                label = { Text(Strings.last4DigitsLabel(language)) },
                placeholder = { Text("e.g. 1234") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("account_last4_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = senderKeywords,
                onValueChange = { senderKeywords = it },
                label = { Text(Strings.senderKeywordsLabel(language)) },
                placeholder = { Text("e.g. DBBL, NexusPay, Citytouch") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("account_keywords_input")
            )

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = errorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    if (nameEn.isBlank()) {
                        errorMessage = if (isBn) "অ্যাকাউন্টের নাম লিখুন" else "Please enter account name"
                        return@Button
                    }
                    if (openingBalanceDate <= 0L) {
                        errorMessage = Strings.invalidDateError(language)
                        return@Button
                    }
                    val trimmedBalance = openingBalanceText.trim()
                    val balancePoysha = if (trimmedBalance.isEmpty()) 0L else Money.parseToPoysha(trimmedBalance)
                    if (balancePoysha == null || balancePoysha < 0L) {
                        errorMessage = if (isBn) "সঠিক প্রারম্ভিক ব্যালেন্স লিখুন" else "Please enter a valid opening balance"
                        return@Button
                    }
                    val balance = Money.fromPoysha(balancePoysha)
                    onSave(
                        nameEn.trim(),
                        if (nameBn.isBlank()) nameEn.trim() else nameBn.trim(),
                        selectedType,
                        balance,
                        openingBalanceDate,
                        colorAndIcon.first,
                        colorAndIcon.second,
                        last4Digits.trim(),
                        senderKeywords.trim()
                    )
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_account_button"),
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
