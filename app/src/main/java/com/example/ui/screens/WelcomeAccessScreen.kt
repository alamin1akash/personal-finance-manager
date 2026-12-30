package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.cloud.AdminAuthState
import com.example.ui.AdminViewModel
import com.example.ui.components.BrandLogoView
import com.example.ui.components.LocalSuccessToast
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldPrimaryBright
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.LoanOrange
import com.example.ui.theme.TransferBlue
import com.example.ui.theme.LocalDynamicTheme
import com.example.ui.theme.ThemeAccent
import com.example.ui.theme.ThemeStudioManager
import com.example.util.AppLanguage
import com.example.util.BiometricAuthManager
import com.example.util.BiometricCapability
import com.example.util.Strings

enum class FamilyEntryAction {
    CREATE_FAMILY,
    OWNER_LOGIN,
    JOIN_FAMILY
}

@Composable
fun WelcomeAccessScreen(
    adminViewModel: AdminViewModel,
    language: AppLanguage,
    onToggleLanguage: () -> Unit,
    onFamilyAction: (FamilyEntryAction) -> Unit,
    onContinuePersonal: () -> Unit,
    onAdminAuthorized: () -> Unit,
    themeManager: ThemeStudioManager? = null,
    modifier: Modifier = Modifier
) {
    val isBn = language == AppLanguage.BN
    val context = LocalContext.current
    val toast = LocalSuccessToast.current
    val isBiometricEnabled = remember { BiometricAuthManager.isBiometricSecurityEnabled(context) }
    val adminAuthState by adminViewModel.authState.collectAsStateWithLifecycle()
    val isLoading by adminViewModel.isLoading.collectAsStateWithLifecycle()
    val hasRestorableAdmin = remember(adminAuthState) {
        adminAuthState is AdminAuthState.Authorized
    }

    var showAdminForm by remember { mutableStateOf(false) }
    var adminEmail by remember { mutableStateOf("") }
    var adminPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp)
            .testTag("welcome_access_screen"),
        contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Brand Hero Banner
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(DeepNavy, EmeraldPrimary, EmeraldPrimaryBright)))
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BrandLogoView(
                                size = 48.dp,
                                cornerRadius = 14.dp
                            )
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable(onClick = onToggleLanguage)
                                    .testTag("welcome_language_toggle"),
                                color = Color.White.copy(alpha = 0.18f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Language,
                                        contentDescription = "Language",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isBn) "EN" else "বাং",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = Strings.appName(language),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = if (isBn) {
                                    "ব্যক্তিগত ও পারিবারিক আর্থিক ব্যবস্থাপনা"
                                } else {
                                    "Personal & Family Finance Management"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AccessBadgePill(if (isBn) "৩-রোল নিরাপত্তা" else "3-Role RBAC")
                            AccessBadgePill(if (isBn) "সার্ভার অডিট লগ" else "Audited Admin")
                            AccessBadgePill(if (isBn) "নিখুঁত পয়সা" else "Exact Poysha")
                        }
                    }
                }
            }
        }

        // Section 1: Family Access
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (isBn) "ফ্যামিলি অ্যাক্সেস" else "Family Access",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isBn) {
                            "পরিবার তৈরি করুন, ওনার হিসেবে লগইন করুন অথবা আমন্ত্রণ কোডে যোগ দিন।"
                        } else {
                            "Create a family, sign in as Family Owner, or join with an invite code."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    WelcomeActionRow(
                        icon = Icons.Default.GroupAdd,
                        iconTint = EmeraldPrimary,
                        title = if (isBn) "নতুন পরিবার তৈরি করুন" else "Create New Family",
                        subtitle = if (isBn) "FAMILY_OWNER হিসেবে শুরু করুন" else "Start as FAMILY_OWNER",
                        onClick = { onFamilyAction(FamilyEntryAction.CREATE_FAMILY) },
                        testTag = "welcome_create_family"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    WelcomeActionRow(
                        icon = Icons.AutoMirrored.Filled.Login,
                        iconTint = TransferBlue,
                        title = if (isBn) "ফ্যামিলি ওনার লগইন" else "Family Owner Login",
                        subtitle = if (isBn) "নিজের পরিবার, আমন্ত্রণ ও অনুমতি পরিচালনা করুন" else "Manage your family, invites & permissions",
                        onClick = { onFamilyAction(FamilyEntryAction.OWNER_LOGIN) },
                        testTag = "welcome_owner_login"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    WelcomeActionRow(
                        icon = Icons.Default.QrCode2,
                        iconTint = LoanOrange,
                        title = if (isBn) "বিদ্যমান পরিবারে যোগ দিন" else "Join Existing Family",
                        subtitle = if (isBn) "কোড বা QR দিয়ে FAMILY_MEMBER হিসেবে যোগ দিন" else "Join as FAMILY_MEMBER via code or QR",
                        onClick = { onFamilyAction(FamilyEntryAction.JOIN_FAMILY) },
                        testTag = "welcome_join_family"
                    )
                }
            }
        }

        // Section 2: Dedicated Admin Login (Separate & Server-Verified)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showAdminForm = !showAdminForm }
                            .testTag("welcome_admin_toggle"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(DeepNavy),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = if (isBn) "অ্যাডমিন লগইন" else "Admin Login",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isBn) {
                                        "শুধু SUPER_ADMIN • প্রতিটি প্রবেশ লগ হয়"
                                    } else {
                                        "SUPER_ADMIN only • Server-verified & audited"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (hasRestorableAdmin) {
                        Button(
                            onClick = {
                                adminViewModel.refreshDashboard()
                                onAdminAuthorized()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DeepNavy),
                            modifier = Modifier.fillMaxWidth().testTag("welcome_resume_admin")
                        ) {
                            Icon(Icons.Default.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isBn) "অ্যাডমিন কনসোল খুলুন" else "Resume Admin Console")
                        }
                    }

                    AnimatedVisibility(visible = showAdminForm) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = DeepNavy,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isBn) {
                                            "আলাদা এনক্রিপ্টেড সেশন ভল্ট। সাধারণ সদস্য/ওনার অ্যাকাউন্ট এখানে বাতিল হবে।"
                                        } else {
                                            "Separate encrypted vault. Non-admin accounts are rejected by the server."
                                        },
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = adminEmail,
                                onValueChange = { adminEmail = it },
                                label = { Text(if (isBn) "অ্যাডমিন ইমেইল" else "Admin Email") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("admin_email_input")
                            )
                            OutlinedTextField(
                                value = adminPassword,
                                onValueChange = { adminPassword = it },
                                label = { Text(if (isBn) "পাসওয়ার্ড" else "Password") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                        Icon(
                                            imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = if (passwordVisible) "Hide password" else "Show password"
                                        )
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("admin_password_input")
                            )
                            if (adminAuthState is AdminAuthState.Denied) {
                                Text(
                                    text = (adminAuthState as AdminAuthState.Denied).message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ExpenseRed
                                )
                            } else if (adminAuthState is AdminAuthState.NotConfigured) {
                                Text(
                                    text = if (isBn) "সুপাবেস কনফিগার করা নেই।" else "Supabase backend is not configured.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ExpenseRed
                                )
                            }
                            Button(
                                onClick = {
                                    adminViewModel.signIn(adminEmail, adminPassword) {
                                        adminPassword = ""
                                        onAdminAuthorized()
                                    }
                                },
                                enabled = !isLoading && adminEmail.isNotBlank() && adminPassword.length >= 6,
                                colors = ButtonDefaults.buttonColors(containerColor = DeepNavy),
                                modifier = Modifier.fillMaxWidth().testTag("admin_login_submit")
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                Text(if (isBn) "অ্যাডমিন হিসেবে সাইন ইন" else "Verify & Sign In as Admin")
                            }
                        }
                    }
                }
            }
        }

        // Offline Personal Finance Entry & Biometric Login
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (isBiometricEnabled) {
                    Button(
                        onClick = {
                            val activity = context as? FragmentActivity
                            val capability = BiometricAuthManager.checkCapability(context)
                            if (activity != null && capability == BiometricCapability.AVAILABLE) {
                                BiometricAuthManager.showBiometricPrompt(
                                    activity = activity,
                                    title = Strings.biometricPromptTitle(language),
                                    subtitle = if (isBn) "My Finance-এ প্রবেশ করতে যাচাই করুন" else "Verify identity to enter My Finance",
                                    negativeButtonText = Strings.cancel(language),
                                    onSuccess = {
                                        toast?.show(if (isBn) "বায়োমেট্রিক লগইন সফল" else "Biometric login successful")
                                        onContinuePersonal()
                                    },
                                    onError = { _, err ->
                                        toast?.show(err.toString(), isError = true)
                                    }
                                )
                            } else {
                                toast?.show(
                                    if (isBn) "এই ডিভাইসে বায়োমেট্রিক প্রস্তুত নয়" else "Biometrics unavailable on this device",
                                    isError = true
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("welcome_biometric_login"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Default.Fingerprint, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isBn) "বায়োমেট্রিক লগইন" else "Biometric Login")
                    }
                }
                OutlinedButton(
                    onClick = onContinuePersonal,
                    modifier = Modifier.fillMaxWidth().testTag("welcome_continue_personal"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isBn) "ব্যক্তিগত অফলাইন ড্যাশবোর্ডে যান" else "Continue to Personal Dashboard")
                }
            }
        }

        // Subtle Quick Theme Preview Swatches
        if (themeManager != null) {
            item {
                val activeTheme = LocalDynamicTheme.current
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isBn) "থিম প্রিভিউ:" else "Theme:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    ThemeAccent.entries.forEach { accent ->
                        val selected = activeTheme.config.accent == accent
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .minimumInteractiveComponentSize()
                                .size(if (selected) 26.dp else 20.dp)
                                .clip(CircleShape)
                                .background(accent.brightLight)
                                .clickable {
                                    themeManager.setQuickWelcomeAccent(accent)
                                    toast?.show(
                                        if (isBn) "থিম প্রিভিউ: ${accent.labelEn}" else "Accent: ${accent.labelEn}"
                                    )
                                }
                                .testTag("welcome_theme_swatch_${accent.id}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AccessBadgePill(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.16f))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}

@Composable
private fun WelcomeActionRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(iconTint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}
