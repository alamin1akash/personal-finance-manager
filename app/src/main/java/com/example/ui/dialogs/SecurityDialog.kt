package com.example.ui.dialogs

import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storage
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.fragment.app.FragmentActivity
import com.example.ui.theme.IncomeGreen
import com.example.util.AppLanguage
import com.example.util.BiometricAuthManager
import com.example.util.BiometricCapability
import com.example.util.Strings

@Composable
fun SecurityDialog(
    language: AppLanguage,
    isBiometricEnabled: Boolean,
    canManageBackups: Boolean = true,
    onBiometricToggled: (Boolean) -> Unit,
    onLockNow: () -> Unit,
    onOpenBackupRestore: () -> Unit = {},
    onSaveCredentialSecurity: ((String?, String?, (Result<com.example.security.CredentialVaultSummary>) -> Unit) -> Unit)? = null,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isBn = language == AppLanguage.BN
    val activity = context as? FragmentActivity

    val capability = remember { BiometricAuthManager.checkCapability(context) }
    var currentEnabled by remember { mutableStateOf(isBiometricEnabled) }
    var pinConfigured by remember { mutableStateOf(BiometricAuthManager.isPinEnabled(context)) }
    var showSetPinDialog by remember { mutableStateOf(false) }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var pinDialogError by remember { mutableStateOf<String?>(null) }
    var showCredentialVaultDialog by remember { mutableStateOf(false) }
    var vaultSummary by remember {
        mutableStateOf(com.example.security.CredentialSecurityHelper.loadSummary(context))
    }
    var credPasswordInput by remember { mutableStateOf("") }
    var sshPublicKeyInput by remember { mutableStateOf("") }
    var credDialogError by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
                .testTag("security_settings_dialog"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = Strings.securitySettings(language),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = Strings.biometricLock(language),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_security_dialog_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = Strings.close(language),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Sensor Status Chip / Banner
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = when (capability) {
                        BiometricCapability.AVAILABLE -> IncomeGreen.copy(alpha = 0.12f)
                        BiometricCapability.NOT_ENROLLED -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f)
                        else -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = when (capability) {
                                BiometricCapability.AVAILABLE -> Icons.Default.CheckCircle
                                BiometricCapability.NOT_ENROLLED -> Icons.Default.Info
                                else -> Icons.Default.Shield
                            },
                            contentDescription = null,
                            tint = when (capability) {
                                BiometricCapability.AVAILABLE -> IncomeGreen
                                BiometricCapability.NOT_ENROLLED -> MaterialTheme.colorScheme.onTertiaryContainer
                                else -> MaterialTheme.colorScheme.error
                            },
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when (capability) {
                                BiometricCapability.AVAILABLE -> Strings.sensorReady(language)
                                BiometricCapability.NOT_ENROLLED -> Strings.biometricNotEnrolled(language)
                                else -> Strings.biometricNotAvailable(language)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = when (capability) {
                                BiometricCapability.AVAILABLE -> IncomeGreen
                                BiometricCapability.NOT_ENROLLED -> MaterialTheme.colorScheme.onTertiaryContainer
                                else -> MaterialTheme.colorScheme.error
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Switch Row: Enable Biometric Security
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = Strings.biometricLock(language),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = Strings.biometricLockDesc(language),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 16.sp
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Switch(
                            checked = currentEnabled,
                            onCheckedChange = { willEnable ->
                                if (willEnable) {
                                    // Verify biometric before enabling
                                    if (activity != null) {
                                        BiometricAuthManager.showBiometricPrompt(
                                            activity = activity,
                                            title = Strings.biometricPromptTitle(language),
                                            subtitle = Strings.biometricPromptSubtitle(language),
                                            negativeButtonText = Strings.biometricPromptNegative(language),
                                            onSuccess = {
                                                currentEnabled = true
                                                BiometricAuthManager.setBiometricSecurityEnabled(context, true)
                                                onBiometricToggled(true)
                                                Toast.makeText(
                                                    context,
                                                    Strings.biometricEnabledSuccess(language),
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            },
                                            onError = { _, err ->
                                                Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                            },
                                            onFailed = {
                                                Toast.makeText(
                                                    context,
                                                    Strings.biometricAuthFailed(language),
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        )
                                    } else {
                                        currentEnabled = true
                                        BiometricAuthManager.setBiometricSecurityEnabled(context, true)
                                        onBiometricToggled(true)
                                    }
                                } else {
                                    currentEnabled = false
                                    BiometricAuthManager.setBiometricSecurityEnabled(context, false)
                                    onBiometricToggled(false)
                                    Toast.makeText(
                                        context,
                                        Strings.biometricDisabledSuccess(language),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.primary,
                                checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            modifier = Modifier.testTag("biometric_security_switch")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                Spacer(modifier = Modifier.height(16.dp))

                // Actions: Test Biometric & Lock Now
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Test Biometric Button
                    OutlinedButton(
                        onClick = {
                            if (activity != null) {
                                BiometricAuthManager.showBiometricPrompt(
                                    activity = activity,
                                    title = Strings.testBiometrics(language),
                                    subtitle = Strings.biometricPromptSubtitle(language),
                                    negativeButtonText = Strings.biometricPromptNegative(language),
                                    onSuccess = {
                                        Toast.makeText(
                                            context,
                                            "✓ ${Strings.biometricAuthSuccess(language)}",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                    onError = { _, err ->
                                        Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                    },
                                    onFailed = {
                                        Toast.makeText(
                                            context,
                                            Strings.biometricAuthFailed(language),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("test_biometric_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fingerprint,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = Strings.testBiometrics(language),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // PIN Lock Setup / Change
                    OutlinedButton(
                        onClick = { showSetPinDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("manage_pin_lock_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Key,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (pinConfigured) {
                                if (isBn) "পিন লক পরিবর্তন / বন্ধ করুন" else "Change / Remove PIN Lock"
                            } else {
                                if (isBn) "পিন লক সেট করুন (৪–৮ ডিজিট)" else "Set App PIN Lock (4–8 digits)"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // SSH Key & Salted Password Hash Vault Button
                    OutlinedButton(
                        onClick = { showCredentialVaultDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("open_credential_vault_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isBn) "পাসওয়ার্ড হ্যাশ ও SSH কী ভল্ট" else "Password Hash & SSH Key Vault",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // Encrypted Backup & Restore Button (Owner/Admin only)
                    if (canManageBackups) {
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onOpenBackupRestore()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("open_backup_restore_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Storage,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isBn) "এনক্রিপ্টেড ব্যাকআপ ও রিস্টোর" else "Encrypted Backup & Restore",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    // Lock App Now Button
                    Button(
                        onClick = {
                            onDismiss()
                            onLockNow()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("lock_app_now_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = Strings.lockAppNow(language),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = if (isBn) "মাই ফাইন্যান্স • ১০০% অফলাইন ও সুরক্ষিত"
                    else "My Finance • 100% Offline & Secure",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        }
    }

    if (showSetPinDialog) {
        AlertDialog(
            onDismissRequest = {
                showSetPinDialog = false
                newPin = ""
                confirmPin = ""
                pinDialogError = null
            },
            title = { Text(if (isBn) "অ্যাপ পিন লক" else "App PIN Lock") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = {
                            if (it.length <= 8 && it.all { ch -> ch.isDigit() }) newPin = it
                            pinDialogError = null
                        },
                        label = { Text(if (isBn) "নতুন পিন (৪–৮ ডিজিট)" else "New PIN (4–8 digits)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("setup_pin_input")
                    )
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = {
                            if (it.length <= 8 && it.all { ch -> ch.isDigit() }) confirmPin = it
                            pinDialogError = null
                        },
                        label = { Text(if (isBn) "পিন নিশ্চিত করুন" else "Confirm PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        isError = pinDialogError != null,
                        supportingText = pinDialogError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                        modifier = Modifier.fillMaxWidth().testTag("setup_pin_confirm_input")
                    )
                    if (pinConfigured) {
                        TextButton(
                            onClick = {
                                BiometricAuthManager.clearPin(context)
                                pinConfigured = false
                                showSetPinDialog = false
                                newPin = ""
                                confirmPin = ""
                                Toast.makeText(
                                    context,
                                    if (isBn) "পিন লক বন্ধ করা হয়েছে" else "PIN lock removed",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        ) {
                            Text(
                                if (isBn) "পিন লক মুছে ফেলুন" else "Remove Existing PIN",
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            newPin.length < 4 -> {
                                pinDialogError = if (isBn) "কমপক্ষে ৪ ডিজিট দিন" else "Enter at least 4 digits"
                            }
                            newPin != confirmPin -> {
                                pinDialogError = if (isBn) "পিন মিলছে না" else "PINs do not match"
                            }
                            else -> {
                                BiometricAuthManager.setPin(context, newPin)
                                pinConfigured = true
                                showSetPinDialog = false
                                newPin = ""
                                confirmPin = ""
                                Toast.makeText(
                                    context,
                                    if (isBn) "পিন লক সংরক্ষিত হয়েছে" else "PIN lock saved securely",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    },
                    modifier = Modifier.testTag("save_pin_button")
                ) {
                    Text(Strings.save(language))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showSetPinDialog = false
                        newPin = ""
                        confirmPin = ""
                        pinDialogError = null
                    }
                ) {
                    Text(Strings.cancel(language))
                }
            }
        )
    }

    if (showCredentialVaultDialog) {
        AlertDialog(
            onDismissRequest = {
                showCredentialVaultDialog = false
                credPasswordInput = ""
                sshPublicKeyInput = ""
                credDialogError = null
            },
            title = {
                Text(if (isBn) "পাসওয়ার্ড হ্যাশ ও SSH কী" else "Password Hash & SSH Key")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isBn) {
                            "নিরাপত্তার স্বার্থে পাসওয়ার্ড কখনো প্লেইনটেক্সটে সংরক্ষণ হয় না—শুধুমাত্র সল্টেড PBKDF2-HMAC-SHA256 / bcrypt হ্যাশ এবং SSH SHA-256 ফিঙ্গারপ্রিন্ট সংরক্ষিত হয়।"
                        } else {
                            "Plaintext passwords are never stored. Only salted PBKDF2-HMAC-SHA256 / bcrypt hashes and OpenSSH SHA-256 fingerprints are persisted."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (vaultSummary.hasCredentialVerifierHash) {
                        Surface(
                            color = IncomeGreen.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Hash: ${vaultSummary.credentialVerifierPreview}",
                                style = MaterialTheme.typography.labelSmall,
                                color = IncomeGreen,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    if (vaultSummary.sshFingerprintSha256.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${vaultSummary.sshKeyType}: ${vaultSummary.sshFingerprintSha256}",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = credPasswordInput,
                        onValueChange = {
                            credPasswordInput = it
                            credDialogError = null
                        },
                        label = { Text(if (isBn) "পাসওয়ার্ড ভেরিফায়ার (হ্যাশ তৈরি)" else "Passphrase Verifier (hashed)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("cred_vault_password_input")
                    )
                    OutlinedTextField(
                        value = sshPublicKeyInput,
                        onValueChange = {
                            sshPublicKeyInput = it
                            credDialogError = null
                        },
                        label = { Text(if (isBn) "SSH পাবলিক কী (ssh-ed25519 / ssh-rsa)" else "SSH Public Key (ssh-ed25519 / ssh-rsa)") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("cred_vault_ssh_input")
                    )
                    if (!credDialogError.isNullOrBlank()) {
                        Text(
                            text = credDialogError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val pw = credPasswordInput.takeIf { it.isNotBlank() }
                        val ssh = sshPublicKeyInput.trim().takeIf { it.isNotBlank() }
                        if (pw == null && ssh == null) {
                            credDialogError = if (isBn) "কমপক্ষে একটি তথ্য দিন" else "Enter a passphrase or SSH public key"
                            return@Button
                        }
                        val handler = onSaveCredentialSecurity
                        if (handler != null) {
                            handler(pw, ssh) { res ->
                                res.onSuccess { updated ->
                                    vaultSummary = updated
                                    credPasswordInput = ""
                                    sshPublicKeyInput = ""
                                    showCredentialVaultDialog = false
                                    Toast.makeText(
                                        context,
                                        if (isBn) "হ্যাশ ও SSH কী সংরক্ষিত" else "Hash & SSH fingerprint saved",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }.onFailure { err ->
                                    credDialogError = err.message ?: "Save failed"
                                }
                            }
                        } else {
                            com.example.security.CredentialSecurityHelper.saveEncryptedCredentialMetadata(
                                context = context,
                                passwordForHash = pw,
                                sshPublicKey = ssh
                            ).onSuccess { updated ->
                                vaultSummary = updated
                                credPasswordInput = ""
                                sshPublicKeyInput = ""
                                showCredentialVaultDialog = false
                                Toast.makeText(
                                    context,
                                    if (isBn) "হ্যাশ ও SSH কী সংরক্ষিত" else "Hash & SSH fingerprint saved",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }.onFailure { err ->
                                credDialogError = err.message ?: "Save failed"
                            }
                        }
                    },
                    modifier = Modifier.testTag("save_credential_vault_button")
                ) {
                    Text(Strings.save(language))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showCredentialVaultDialog = false
                        credPasswordInput = ""
                        sshPublicKeyInput = ""
                        credDialogError = null
                    }
                ) {
                    Text(Strings.cancel(language))
                }
            }
        )
    }
}
