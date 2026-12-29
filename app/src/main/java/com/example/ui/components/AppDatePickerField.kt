package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.util.AppLanguage
import com.example.util.CurrencyFormatter
import com.example.util.Strings
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDatePickerField(
    selectedDate: Long,
    onDateSelected: (Long) -> Unit,
    language: AppLanguage,
    label: String = Strings.transactionDate(language),
    isError: Boolean = false,
    errorMessage: String? = null,
    modifier: Modifier = Modifier,
    testTag: String = "date_picker_field"
) {
    val isBn = language == AppLanguage.BN
    var showModal by remember { mutableStateOf(false) }

    val formattedDisplayDate = remember(selectedDate, isBn) {
        CurrencyFormatter.formatDateDMY(selectedDate, isBn)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = formattedDisplayDate,
                onValueChange = {},
                readOnly = true,
                label = { Text(label) },
                placeholder = { Text("DD/MM/YYYY") },
                trailingIcon = {
                    IconButton(
                        onClick = { showModal = true },
                        modifier = Modifier.testTag("${testTag}_calendar_icon")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = Strings.selectDate(language),
                            tint = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                    }
                },
                isError = isError,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(testTag)
            )

            // Transparent overlay to intercept clicks on the entire field
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        showModal = true
                    }
            )
        }

        if (isError && errorMessage != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }

    if (showModal) {
        val initialUtcMillis = remember(selectedDate) {
            if (selectedDate > 0) selectedDate else System.currentTimeMillis()
        }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialUtcMillis
        )

        DatePickerDialog(
            onDismissRequest = { showModal = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val utcMillis = datePickerState.selectedDateMillis
                        if (utcMillis != null && utcMillis > 0) {
                            // Convert UTC midnight to local timezone midday to prevent day-shift
                            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = utcMillis
                            }
                            val localCal = Calendar.getInstance().apply {
                                set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
                                set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
                                set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
                                set(Calendar.HOUR_OF_DAY, 12)
                                set(Calendar.MINUTE, 0)
                                set(Calendar.SECOND, 0)
                                set(Calendar.MILLISECOND, 0)
                            }
                            onDateSelected(localCal.timeInMillis)
                        }
                        showModal = false
                    },
                    modifier = Modifier.testTag("${testTag}_confirm_button")
                ) {
                    Text(
                        text = if (isBn) "নিশ্চিত করুন" else "OK",
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showModal = false },
                    modifier = Modifier.testTag("${testTag}_cancel_button")
                ) {
                    Text(Strings.cancel(language))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
