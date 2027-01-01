package com.example.ui.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Loan
import com.example.util.AppLanguage
import com.example.util.Strings

@Composable
fun EditLoanDialog(
    loan: Loan,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (Loan) -> Unit
) {
    val isBn = language == AppLanguage.BN

    var personName by remember { mutableStateOf(loan.personName) }
    var phone by remember { mutableStateOf(loan.phone) }
    var note by remember { mutableStateOf(loan.note) }
    var personNameError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = Strings.editLoan(language),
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
                // Person / Entity Name
                OutlinedTextField(
                    value = personName,
                    onValueChange = {
                        personName = it
                        personNameError = null
                    },
                    label = { Text(Strings.personName(language)) },
                    placeholder = { Text(if (isBn) "যেমন: ব্যক্তির নাম বা ব্যাংক" else "e.g. Person or Bank name") },
                    isError = personNameError != null,
                    supportingText = personNameError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Phone number
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(Strings.phone(language)) },
                    placeholder = { Text(if (isBn) "০১৭১১XXXXXX" else "01711XXXXXX") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Note
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(Strings.note(language)) },
                    placeholder = { Text(if (isBn) "ধার বা ঋণের বিবরণ..." else "Loan description / purpose...") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (personName.isBlank()) {
                        personNameError = if (isBn) "ব্যক্তির নাম আবশ্যক" else "Person name is required"
                        return@Button
                    }
                    onSave(
                        loan.copy(
                            personName = personName.trim(),
                            phone = phone.trim(),
                            note = note.trim()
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
