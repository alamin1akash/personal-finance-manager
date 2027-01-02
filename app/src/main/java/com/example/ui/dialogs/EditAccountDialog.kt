package com.example.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.CurrencyBitcoin
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.ui.components.IconHelper
import com.example.util.AppLanguage
import com.example.util.Strings

private val ACCOUNT_COLORS = listOf(
    "#006C4C", "#00629E", "#7D5260", "#6750A4",
    "#B3261E", "#E65100", "#1E3A8A", "#0D9488",
    "#D97706", "#4F46E5", "#0284C7", "#16A34A"
)

private val ACCOUNT_ICONS = listOf(
    "account_balance" to Icons.Default.AccountBalance,
    "wallet" to Icons.Default.AccountBalanceWallet,
    "currency_bitcoin" to Icons.Default.CurrencyBitcoin,
    "phone_android" to Icons.Default.PhoneAndroid,
    "credit_card" to Icons.Default.CreditCard,
    "savings" to Icons.Default.Savings,
    "payments" to Icons.Default.Payments
)

@Composable
fun EditAccountDialog(
    account: Account,
    language: AppLanguage,
    hasCashAccount: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (Account) -> Unit
) {
    val isBn = language == AppLanguage.BN

    var name by remember { mutableStateOf(account.name) }
    var nameBn by remember { mutableStateOf(account.nameBn) }
    var selectedType by remember { mutableStateOf(account.type) }
    var selectedColor by remember { mutableStateOf(account.colorHex) }
    var selectedIcon by remember { mutableStateOf(account.iconName) }
    var last4Digits by remember { mutableStateOf(account.last4Digits) }
    var senderKeywords by remember { mutableStateOf(account.senderKeywords) }
    var nameError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = Strings.editWallet(language),
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // English Name / Bank Name (e.g. Dutch Bangla Bank, City Bank)
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        nameError = null
                    },
                    label = { Text(Strings.bankName(language)) },
                    placeholder = { Text("e.g. Dutch-Bangla Bank / City Bank") },
                    isError = nameError != null,
                    supportingText = nameError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Bengali Name (e.g. ডিবিবিএল, ব্র্যাক ব্যাংক)
                OutlinedTextField(
                    value = nameBn,
                    onValueChange = { nameBn = it },
                    label = { Text(Strings.bankNameBn(language)) },
                    placeholder = { Text("যেমন: ডাচ-বাংলা ব্যাংক, সিটি ব্যাংক") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Auto-Sync Matching: Last 4 Digits
                OutlinedTextField(
                    value = last4Digits,
                    onValueChange = { input ->
                        last4Digits = input.filter { it.isDigit() }.take(4)
                    },
                    label = { Text(Strings.last4DigitsLabel(language)) },
                    placeholder = { Text("e.g. 1234") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Auto-Sync Matching: Sender Keywords
                OutlinedTextField(
                    value = senderKeywords,
                    onValueChange = { senderKeywords = it },
                    label = { Text(Strings.senderKeywordsLabel(language)) },
                    placeholder = { Text("e.g. DBBL, NexusPay, Citytouch") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Account Type Chips
                Text(
                    text = Strings.accountType(language),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )

                val editableTypes = remember(account.type, hasCashAccount) {
                    if (account.type == AccountType.CASH) {
                        listOf(AccountType.CASH)
                    } else {
                        AccountType.values().filter { !hasCashAccount || it != AccountType.CASH }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    editableTypes.forEach { type ->
                        val isSelected = selectedType == type
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedType = type },
                            label = {
                                Text(
                                    when (type) {
                                        AccountType.BANK -> if (isBn) "ব্যাংক" else "Bank"
                                        AccountType.CASH -> if (isBn) "ক্যাশ" else "Cash"
                                        AccountType.BKASH -> "bKash"
                                        AccountType.NAGAD -> "Nagad"
                                        AccountType.OTHER -> if (isBn) "ক্রিপ্টো" else "Crypto"
                                    }
                                )
                            }
                        )
                    }
                }

                // Color Selection
                Text(
                    text = if (isBn) "রঙ নির্বাচন করুন" else "Select Color",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ACCOUNT_COLORS.forEach { hex ->
                        val color = try { Color(android.graphics.Color.parseColor(hex)) } catch (_: Exception) { Color.Gray }
                        val isSelected = selectedColor.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(color)
                                .clickable { selectedColor = hex }
                                .border(
                                    width = if (isSelected) 3.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Icon Selection
                Text(
                    text = if (isBn) "আইকন নির্বাচন করুন" else "Select Icon",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ACCOUNT_ICONS.forEach { (iconKey, vector) ->
                        val isSelected = selectedIcon == iconKey
                        val activeColor = try { Color(android.graphics.Color.parseColor(selectedColor)) } catch (_: Exception) { MaterialTheme.colorScheme.primary }
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) activeColor.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { selectedIcon = iconKey }
                                .border(
                                    width = if (isSelected) 2.dp else 0.dp,
                                    color = if (isSelected) activeColor else Color.Transparent,
                                    shape = RoundedCornerShape(10.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = vector,
                                contentDescription = null,
                                tint = if (isSelected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        nameError = if (isBn) "নাম আবশ্যক" else "Name is required"
                        return@Button
                    }
                    onSave(
                        account.copy(
                            name = name.trim(),
                            nameBn = if (nameBn.isNotBlank()) nameBn.trim() else name.trim(),
                            type = selectedType,
                            colorHex = selectedColor,
                            iconName = selectedIcon,
                            last4Digits = last4Digits.trim(),
                            senderKeywords = senderKeywords.trim()
                        )
                    )
                },
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(Strings.save(language), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(Strings.cancel(language))
            }
        }
    )
}
