package com.example.ui.dialogs

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.repository.FinanceBackupSnapshot
import com.example.security.BackupRestorePreview
import com.example.security.BackupResult
import com.example.security.EncryptedBackupManager
import com.example.ui.theme.IncomeGreen
import com.example.util.AppLanguage
import com.example.util.Strings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BackupRestoreDialog(
    language: AppLanguage,
    onCreateSnapshot: suspend () -> FinanceBackupSnapshot,
    onRestoreSnapshot: suspend (FinanceBackupSnapshot) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isBn = language == AppLanguage.BN

    var exportPassword by remember { mutableStateOf("") }
    var exportConfirmPassword by remember { mutableStateOf("") }
    var exportError by remember { mutableStateOf<String?>(null) }

    var selectedRestoreContent by remember { mutableStateOf<String?>(null) }
    var selectedRestoreName by remember { mutableStateOf<String?>(null) }
    var restorePassword by remember { mutableStateOf("") }
    var restoreError by remember { mutableStateOf<String?>(null) }
    var preview by remember { mutableStateOf<BackupRestorePreview?>(null) }
    var isWorking by remember { mutableStateOf(false) }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }
                if (!text.isNullOrBlank()) {
                    selectedRestoreContent = text
                    selectedRestoreName = uri.lastPathSegment ?: "backup.fmbak"
                    restoreError = null
                } else {
                    restoreError = if (isBn) "ফাইল পড়া যায়নি" else "Could not read selected file"
                }
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("backup_restore_dialog"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isBn) "এনক্রিপ্টেড ব্যাকআপ ও রিস্টোর" else "Encrypted Backup & Restore",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = Strings.close(language))
                    }
                }

                Text(
                    text = if (isBn)
                        "AES-256-GCM এবং SHA-256 দিয়ে পাসওয়ার্ড-সুরক্ষিত অফলাইন ব্যাকআপ তৈরি বা রিস্টোর করুন।"
                    else
                        "Create or restore a password-protected offline backup encrypted with AES-256-GCM & SHA-256.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // --- Export Section ---
                Text(
                    text = if (isBn) "নতুন ব্যাকআপ তৈরি করুন" else "Export Encrypted Backup",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = exportPassword,
                    onValueChange = {
                        exportPassword = it
                        exportError = null
                    },
                    label = { Text(if (isBn) "পাসওয়ার্ড (কমপক্ষে ৬ অক্ষর)" else "Password (min 6 chars)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("backup_export_password")
                )
                OutlinedTextField(
                    value = exportConfirmPassword,
                    onValueChange = {
                        exportConfirmPassword = it
                        exportError = null
                    },
                    label = { Text(if (isBn) "পাসওয়ার্ড নিশ্চিত করুন" else "Confirm Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    isError = exportError != null,
                    supportingText = exportError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                    modifier = Modifier.fillMaxWidth().testTag("backup_export_confirm_password")
                )
                Button(
                    onClick = {
                        when {
                            exportPassword.length < 6 -> {
                                exportError = if (isBn) "কমপক্ষে ৬ অক্ষর দিন" else "Use at least 6 characters"
                            }
                            exportPassword != exportConfirmPassword -> {
                                exportError = if (isBn) "পাসওয়ার্ড মিলছে না" else "Passwords do not match"
                            }
                            else -> {
                                isWorking = true
                                scope.launch {
                                    val snapshot = onCreateSnapshot()
                                    val result = withContext(Dispatchers.Default) {
                                        EncryptedBackupManager.createEncryptedBackup(snapshot, exportPassword)
                                    }
                                    isWorking = false
                                    when (result) {
                                        is BackupResult.Success -> {
                                            val file = withContext(Dispatchers.IO) {
                                                EncryptedBackupManager.writeBackupToCacheFile(context, result.value)
                                            }
                                            EncryptedBackupManager.shareBackupFile(context, file)
                                            exportPassword = ""
                                            exportConfirmPassword = ""
                                        }
                                        is BackupResult.Error -> exportError = result.message
                                    }
                                }
                            }
                        }
                    },
                    enabled = !isWorking,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("export_encrypted_backup_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isBn) "এনক্রিপ্টেড ফাইল তৈরি ও শেয়ার" else "Create & Save Backup (.fmbak)")
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                // --- Restore Section ---
                Text(
                    text = if (isBn) "ব্যাকআপ রিস্টোর করুন" else "Restore from Encrypted Backup",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                OutlinedButton(
                    onClick = { openDocumentLauncher.launch(arrayOf("*/*")) },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pick_backup_file_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        selectedRestoreName
                            ?: if (isBn) "ব্যাকআপ ফাইল নির্বাচন করুন" else "Choose .fmbak Backup File"
                    )
                }

                if (selectedRestoreContent != null) {
                    OutlinedTextField(
                        value = restorePassword,
                        onValueChange = {
                            restorePassword = it
                            restoreError = null
                        },
                        label = { Text(if (isBn) "ব্যাকআপ পাসওয়ার্ড" else "Backup Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        isError = restoreError != null,
                        supportingText = restoreError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                        modifier = Modifier.fillMaxWidth().testTag("backup_restore_password")
                    )
                    Button(
                        onClick = {
                            val raw = selectedRestoreContent ?: return@Button
                            isWorking = true
                            scope.launch {
                                val res = withContext(Dispatchers.Default) {
                                    EncryptedBackupManager.decryptAndValidateBackup(raw, restorePassword)
                                }
                                isWorking = false
                                when (res) {
                                    is BackupResult.Success -> preview = res.value
                                    is BackupResult.Error -> restoreError = res.message
                                }
                            }
                        },
                        enabled = !isWorking && restorePassword.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("verify_backup_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IncomeGreen)
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isBn) "যাচাই ও প্রিভিউ দেখুন" else "Decrypt & Preview Backup")
                    }
                }
            }
        }
    }

    // Explicit Confirmation Dialog before overwriting existing data
    preview?.let { p ->
        val dateText = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US).format(Date(p.createdAt))
        AlertDialog(
            onDismissRequest = { preview = null },
            title = {
                Text(if (isBn) "রিস্টোর নিশ্চিত করুন" else "Confirm Data Restore")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        if (isBn) "এই ব্যাকআপ ফাইলটি যাচাই করা হয়েছে ($dateText)।"
                        else "Backup integrity verified ($dateText).",
                        fontWeight = FontWeight.SemiBold,
                        color = IncomeGreen
                    )
                    Text("• Wallets: ${p.accountCount}")
                    Text("• Transactions: ${p.transactionCount}")
                    Text("• Loans: ${p.loanCount}")
                    Text("• Budgets: ${p.budgetCount}  • Goals: ${p.goalCount}")
                    Text("• Journal Entries: ${p.journalEntryCount}")
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        if (isBn)
                            "সতর্কতা: রিস্টোর করলে বর্তমান ডেটা এই ব্যাকআপ দিয়ে প্রতিস্থাপিত হবে।"
                        else
                            "Warning: Continuing will replace your current local records with this backup.",
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            onRestoreSnapshot(p.snapshot)
                            preview = null
                            restorePassword = ""
                            selectedRestoreContent = null
                            selectedRestoreName = null
                            Toast.makeText(
                                context,
                                if (isBn) "ব্যাকআপ সফলভাবে রিস্টোর হয়েছে" else "Backup restored successfully",
                                Toast.LENGTH_LONG
                            ).show()
                            onDismiss()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_restore_overwrite_btn")
                ) {
                    Text(if (isBn) "হ্যাঁ, রিস্টোর করুন" else "Confirm Restore")
                }
            },
            dismissButton = {
                TextButton(onClick = { preview = null }) {
                    Text(Strings.cancel(language))
                }
            }
        )
    }
}
