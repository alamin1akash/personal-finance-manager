package com.example.ui.screens

import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.example.ui.components.BrandLogoView
import com.example.ui.theme.ExpenseRed
import com.example.util.AppLanguage
import com.example.util.BiometricAuthManager
import com.example.util.BiometricCapability
import com.example.util.Strings

@Composable
fun BiometricLockScreen(
    language: AppLanguage,
    onUnlocked: () -> Unit,
    onLogout: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isBn = language == AppLanguage.BN

    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showBackupPinDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }

    val capability = remember { BiometricAuthManager.checkCapability(context) }

    fun triggerPrompt() {
        val activity = context as? FragmentActivity
        if (activity != null) {
            errorMessage = null
            BiometricAuthManager.showBiometricPrompt(
                activity = activity,
                title = Strings.biometricPromptTitle(language),
                subtitle = Strings.biometricPromptSubtitle(language),
                negativeButtonText = Strings.biometricPromptNegative(language),
                onSuccess = {
                    onUnlocked()
                },
                onError = { errorCode, errString ->
                    // Code 10 = canceled by user, Code 13 = negative button
                    if (errorCode != 10 && errorCode != 13) {
                        errorMessage = errString.toString()
                    }
                },
                onFailed = {
                    errorMessage = Strings.biometricAuthFailed(language)
                }
            )
        }
    }

    // Auto-prompt on launch if biometrics are available
    LaunchedEffect(Unit) {
        if (capability == BiometricCapability.AVAILABLE) {
            triggerPrompt()
        }
    }

    // Soft pulsating animation for the lock icon
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                    )
                )
            )
            .testTag("biometric_lock_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // App Branding Badge
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BrandLogoView(
                        size = 20.dp,
                        cornerRadius = 6.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = Strings.appName(language),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = Strings.tagline(language),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Glowing Animated Biometric Hero Icon
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(130.dp)
                    .scale(pulseScale)
            ) {
                // Outer glow halo
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                )

                // Middle ring
                Box(
                    modifier = Modifier
                        .size(105.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                )

                // Center icon container
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(76.dp),
                    shadowElevation = 8.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Fingerprint,
                            contentDescription = Strings.biometricSecurity(language),
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Title & Subtitle
            Text(
                text = Strings.appLocked(language),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = Strings.appLockedSubtitle(language),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            // Error feedback if failed
            AnimatedVisibility(visible = errorMessage != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                    ) {
                        Text(
                            text = errorMessage ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(36.dp))

            // Action: Unlock with Biometrics Button
            Button(
                onClick = { triggerPrompt() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("unlock_app_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Fingerprint,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = Strings.unlockWithBiometrics(language),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Secondary Option: Backup Unlock PIN
            OutlinedButton(
                onClick = { showBackupPinDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("backup_unlock_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Key,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = Strings.backupUnlock(language),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // If biometric not enrolled on device, offer device settings button
            if (capability == BiometricCapability.NOT_ENROLLED) {
                Spacer(modifier = Modifier.height(16.dp))
                TextButton(
                    onClick = {
                        try {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                context.startActivity(Intent(Settings.ACTION_BIOMETRIC_ENROLL))
                            } else {
                                context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
                            }
                        } catch (e: Exception) {
                            Toast.makeText(context, Strings.biometricNotEnrolled(language), Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Icon(imageVector = Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isBn) "ডিভাইস সেটিংসে বায়োমেট্রিক যুক্ত করুন" else "Enroll Biometrics in Device Settings",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
            // Optional Logout button so locked users can switch accounts safely
            if (onLogout != null) {
                Spacer(modifier = Modifier.height(10.dp))
                TextButton(
                    onClick = { showLogoutDialog = true },
                    modifier = Modifier.testTag("lock_screen_logout_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        tint = ExpenseRed,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isBn) "লগআউট করুন" else "Log Out",
                        color = ExpenseRed,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }

    if (showLogoutDialog && onLogout != null) {
        LogoutConfirmDialog(
            isBn = isBn,
            onConfirm = {
                showLogoutDialog = false
                onLogout()
            },
            onDismiss = { showLogoutDialog = false }
        )
    }

    // Backup PIN Dialog
    if (showBackupPinDialog) {
        AlertDialog(
            onDismissRequest = {
                showBackupPinDialog = false
                pinInput = ""
                pinError = null
            },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(Strings.backupUnlock(language))
                }
            },
            text = {
                Column {
                    Text(
                        text = if (BiometricAuthManager.isPinEnabled(context)) {
                            if (isBn) "আপনার সংরক্ষিত পিন কোডটি প্রবেশ করান:"
                            else "Enter your configured PIN code:"
                        } else {
                            if (isBn) "এখনও কোনো পিন সেট করা হয়নি। বায়োমেট্রিক দিয়ে আনলক করে সেটিংস থেকে পিন সেট করুন।"
                            else "No PIN is configured yet. Unlock with biometrics and set a PIN in Security settings."
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = {
                            if (it.length <= 8 && it.all { ch -> ch.isDigit() }) pinInput = it
                            pinError = null
                        },
                        label = { Text("PIN") },
                        enabled = BiometricAuthManager.isPinEnabled(context),
                        isError = pinError != null,
                        supportingText = pinError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("backup_pin_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when (val result = BiometricAuthManager.verifyPin(context, pinInput)) {
                            is com.example.util.PinVerifyResult.Success -> {
                                showBackupPinDialog = false
                                pinInput = ""
                                pinError = null
                                onUnlocked()
                            }
                            is com.example.util.PinVerifyResult.Invalid -> {
                                pinError = if (isBn) {
                                    "ভুল পিন কোড (বাকি চেষ্টা: ${result.remainingAttempts})"
                                } else {
                                    "Invalid PIN (${result.remainingAttempts} attempts left)"
                                }
                            }
                            is com.example.util.PinVerifyResult.LockedOut -> {
                                pinError = if (isBn) {
                                    "অনেকবার ভুল চেষ্টা। ${result.remainingSeconds} সেকেন্ড পর চেষ্টা করুন।"
                                } else {
                                    "Too many attempts. Try again in ${result.remainingSeconds}s."
                                }
                            }
                            is com.example.util.PinVerifyResult.NotConfigured -> {
                                pinError = if (isBn) "কোনো পিন সেট করা নেই" else "No PIN configured"
                            }
                        }
                    },
                    enabled = BiometricAuthManager.isPinEnabled(context),
                    modifier = Modifier.testTag("submit_pin_button")
                ) {
                    Text(Strings.apply(language))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showBackupPinDialog = false
                        pinInput = ""
                        pinError = null
                    }
                ) {
                    Text(Strings.cancel(language))
                }
            }
        )
    }
}
