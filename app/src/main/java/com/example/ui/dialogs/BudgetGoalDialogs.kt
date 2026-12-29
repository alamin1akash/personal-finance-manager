package com.example.ui.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.example.data.model.Category
import com.example.data.model.CategoryType
import com.example.data.model.SavingsGoal
import com.example.ui.components.IconHelper
import com.example.util.AppLanguage
import com.example.util.CurrencyFormatter
import com.example.util.Strings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetBudgetDialog(
    categories: List<Category>,
    currentMonthYear: String,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (categoryId: Long, amount: Double) -> Unit
) {
    val isBn = language == AppLanguage.BN
    val expenseCategories = categories.filter { it.type == CategoryType.EXPENSE }
    var selectedCategoryId by remember { mutableStateOf(expenseCategories.firstOrNull()?.id ?: 0L) }
    var amountText by remember { mutableStateOf("") }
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = Strings.setBudget(language),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "${Strings.thisMonth(language)} (${CurrencyFormatter.formatMonthYear(currentMonthYear, isBn)})",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = Strings.selectCategory(language),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(expenseCategories) { cat ->
                    FilterChip(
                        selected = cat.id == selectedCategoryId,
                        onClick = { selectedCategoryId = cat.id },
                        label = { Text(if (isBn) cat.nameBn else cat.name) },
                        leadingIcon = {
                            Icon(
                                imageVector = IconHelper.getIcon(cat.iconName),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = amountText,
                onValueChange = {
                    amountText = it.filter { ch -> ch.isDigit() || ch == '.' }
                    errorMessage = null
                },
                label = { Text("${Strings.amount(language)} (BDT ৳)") },
                prefix = { Text("৳ ", fontWeight = FontWeight.Bold) },
                placeholder = { Text("5000") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("budget_amount_input")
            )

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = errorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    val amountVal = amountText.toDoubleOrNull()
                    if (amountVal == null || amountVal <= 0.0) {
                        errorMessage = if (isBn) "সঠিক পরিমাণ লিখুন" else "Enter a valid amount"
                        return@Button
                    }
                    if (selectedCategoryId == 0L) {
                        errorMessage = if (isBn) "ক্যাটাগরি নির্বাচন করুন" else "Select a category"
                        return@Button
                    }
                    onSave(selectedCategoryId, amountVal)
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_budget_button"),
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSavingsGoalDialog(
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (name: String, nameBn: String, targetAmount: Double) -> Unit
) {
    val isBn = language == AppLanguage.BN
    var nameEn by remember { mutableStateOf("") }
    var nameBn by remember { mutableStateOf("") }
    var targetAmountText by remember { mutableStateOf("") }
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = Strings.addGoal(language),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = nameEn,
                onValueChange = {
                    nameEn = it
                    errorMessage = null
                },
                label = { Text(if (isBn) "লক্ষ্যের নাম (ইংরেজি)" else "Goal Name") },
                placeholder = { Text("e.g. Emergency Fund, Laptop, Eid Shopping") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("goal_name_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = nameBn,
                onValueChange = { nameBn = it },
                label = { Text(if (isBn) "লক্ষ্যের নাম (বাংলা - ঐচ্ছিক)" else "Goal Name (Bengali - Optional)") },
                placeholder = { Text("যেমন: জরুরি তহবিল, নতুন ল্যাপটপ") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = targetAmountText,
                onValueChange = {
                    targetAmountText = it.filter { ch -> ch.isDigit() || ch == '.' }
                    errorMessage = null
                },
                label = { Text("${Strings.targetAmount(language)} (BDT ৳)") },
                prefix = { Text("৳ ", fontWeight = FontWeight.Bold) },
                placeholder = { Text("50000") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("goal_target_input")
            )

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(4.dp))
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
                        errorMessage = if (isBn) "লক্ষ্যের নাম লিখুন" else "Enter goal name"
                        return@Button
                    }
                    val targetVal = targetAmountText.toDoubleOrNull()
                    if (targetVal == null || targetVal <= 0.0) {
                        errorMessage = if (isBn) "সঠিক পরিমাণ লিখুন" else "Enter valid target amount"
                        return@Button
                    }
                    onSave(
                        nameEn.trim(),
                        if (nameBn.isBlank()) nameEn.trim() else nameBn.trim(),
                        targetVal
                    )
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_goal_button"),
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
