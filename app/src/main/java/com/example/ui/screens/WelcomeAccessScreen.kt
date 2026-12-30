package com.example.ui.screens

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
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.example.cloud.AuthUiState
import com.example.ui.AdminViewModel
import com.example.ui.FamilySyncViewModel
import com.example.ui.components.BrandLogoView
import com.example.ui.components.LocalSuccessToast
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldPrimaryBright
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.LoanOrange
import com.example.ui.theme.LocalDynamicTheme
import com.example.ui.theme.ThemeAccent
import com.example.ui.theme.ThemeStudioManager
import com.example.util.AppLanguage
import com.example.util.BiometricAuthManager
import com.example.util.BiometricCapability
import com.example.util.Strings

enum class FamilyEntryAction {
    OWNER_LOGIN,
    JOIN_FAMILY
}

/**
 * Primary launch Login Screen shown immediately after Splash when signed out.
 * Families and privileged accounts are created strictly by verified SUPER_ADMIN;
 * no self-service Create Family or Create Account options are exposed here.
 */
@Composable
fun WelcomeAccessScreen(
    adminViewModel: AdminViewModel,
    familyViewModel: FamilySyncViewModel,
    language: AppLanguage,
    onToggleLanguage: () -> Unit,
    onFamilyAction: (FamilyEntryAction) -> Unit,
    onMemberSignedIn: () -> Unit,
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
    val adminLoading by adminViewModel.isLoading.collectAsStateWithLifecycle()
    val memberAuthState by familyViewModel.authState.collectAsStateWithLifecycle()
    val hasRestorableAdmin = adminAuthState is AdminAuthState.Authorized

    // 0: Family / Member Login, 1: Admin Login (SUPER_ADMIN only)
    var loginTab by remember { mutableIntStateOf(0) }

    var memberEmail by remember { mutableStateOf("") }
    var memberPassword by remember { mutableStateOf("") }
    var memberPasswordVisible by remember { mutableStateOf(false) }

    var adminEmail by remember { mutableStateOf("") }
    var adminPassword by remember { mutableStateOf("") }
    var adminPasswordVisible by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp)
            .testTag("welcome_access_screen"),
        contentPadding = PaddingValues(top = 20.dp, bottom = 32.dp),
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
                                    "নিরাপদ লগইন • পরিবার শুধুমাত্র অ্যাডমিন তৈরি করতে পারবেন"
                                } else {
                                    "Secure Login • Admin-managed families & access"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AccessBadgePill(if (isBn) "অ্যাডমিন নিয়ন্ত্রিত" else "Admin Managed")
                            AccessBadgePill(if (isBn) "সার্ভার অডিট লগ" else "Audited")
                            AccessBadgePill(if (isBn) "নিখুঁত পয়সা" else "Exact Poysha")
                        }
                    }
                }
            }
        }

        // Primary Login Card (User Login vs Admin Login)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (isBn) "লগইন করুন" else "Sign In",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = loginTab == 0,
                            onClick = { loginTab = 0 },
                            leadingIcon = {
                                Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text(if (isBn) "সদস্য / ওনার" else "User Login") },
                            modifier = Modifier.weight(1f).testTag("login_tab_user")
                        )
                        FilterChip(
                            selected = loginTab == 1,
                            onClick = { loginTab = 1 },
                            leadingIcon = {
                                Icon(Icons.Default.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text(if (isBn) "অ্যাডমিন" else "Admin Login") },
                            modifier = Modifier.weight(1f).testTag("login_tab_admin")
                        )
                    }

                    if (loginTab == 0) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isBn) {
                                        "নতুন পরিবার ও অ্যাকাউন্ট শুধুমাত্র অ্যাডমিন তৈরি করতে পারেন। অ্যাডমিনের দেওয়া তথ্য দিয়ে লগইন করুন।"
                                    } else {
                                        "New families and accounts are created by Admin only. Sign in with your assigned account."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (memberAuthState is AuthUiState.SignedIn) {
                            Button(
                                onClick = onMemberSignedIn,
                                modifier = Modifier.fillMaxWidth().testTag("welcome_resume_member"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isBn) "ড্যাশবোর্ডে প্রবেশ করুন" else "Continue as ${(memberAuthState as AuthUiState.SignedIn).phoneMasked}"
                                )
                            }
                        } else {
                            OutlinedTextField(
                                value = memberEmail,
                                onValueChange = { memberEmail = it },
                                label = { Text(if (isBn) "ইমেইল" else "Email Address") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("member_email_input")
                            )
                            OutlinedTextField(
                                value = memberPassword,
                                onValueChange = { memberPassword = it },
                                label = { Text(if (isBn) "পাসওয়ার্ড" else "Password") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                visualTransformation = if (memberPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { memberPasswordVisible = !memberPasswordVisible }) {
                                        Icon(
                                            imageVector = if (memberPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = if (memberPasswordVisible) "Hide password" else "Show password"
                                        )
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("member_password_input")
                            )
                            if (memberAuthState is AuthUiState.Error) {
                                Text(
                                    text = (memberAuthState as AuthUiState.Error).message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ExpenseRed
                                )
                            } else if (memberAuthState is AuthUiState.NotConfigured) {
                                Text(
                                    text = if (isBn) "সুপাবেস কনফিগার করা নেই।" else "Cloud backend is not configured.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ExpenseRed
                                )
                            }
                            Button(
                                onClick = {
                                    familyViewModel.signInWithEmail(memberEmail, memberPassword) {
                                        memberPassword = ""
                                        toast?.show(if (isBn) "সফলভাবে লগইন হয়েছে" else "Signed in successfully")
                                        onMemberSignedIn()
                                    }
                                },
                                enabled = memberEmail.isNotBlank() && memberPassword.length >= 6,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("welcome_member_login_submit"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (isBn) "লগইন করুন" else "Sign In")
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                        // Invite Code Row (for Admin-created families)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onFamilyAction(FamilyEntryAction.JOIN_FAMILY) }
                                .padding(vertical = 8.dp, horizontal = 4.dp)
                                .testTag("welcome_join_family"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(LoanOrange.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.QrCode2, contentDescription = null, tint = LoanOrange, modifier = Modifier.size(20.dp))
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = if (isBn) "আমন্ত্রণ কোড আছে?" else "Have an Invite Code?",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isBn) "অ্যাডমিন তৈরি করা পরিবারে কোড দিয়ে যোগ দিন" else "Join an Admin-created family with code or QR",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else {
                        // Dedicated Admin Login (Separate Encrypted Vault + Server-Side Role Check)
                        Surface(
                            color = DeepNavy.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = DeepNavy,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isBn) {
                                        "শুধুমাত্র SUPER_ADMIN। প্রতিটি প্রবেশ ও পরিবার তৈরি সার্ভার অডিট লগে সংরক্ষিত হয়।"
                                    } else {
                                        "SUPER_ADMIN only. Separate encrypted vault; every access and family creation is logged."
                                    },
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }

                        if (hasRestorableAdmin) {
                            Button(
                                onClick = {
                                    adminViewModel.refreshDashboard()
                                    onAdminAuthorized()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = DeepNavy),
                                modifier = Modifier.fillMaxWidth().testTag("welcome_resume_admin"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Default.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isBn) "অ্যাডমিন কনসোল খুলুন" else "Open Admin Console")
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
                            visualTransformation = if (adminPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { adminPasswordVisible = !adminPasswordVisible }) {
                                    Icon(
                                        imageVector = if (adminPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (adminPasswordVisible) "Hide password" else "Show password"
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
                                    toast?.show(if (isBn) "অ্যাডমিন যাচাই সম্পন্ন" else "Admin verified")
                                    onAdminAuthorized()
                                }
                            },
                            enabled = !adminLoading && adminEmail.isNotBlank() && adminPassword.length >= 6,
                            colors = ButtonDefaults.buttonColors(containerColor = DeepNavy),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("admin_login_submit"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (adminLoading) {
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

        // Biometric Login (only when enabled in Settings)
        if (isBiometricEnabled) {
            item {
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
        }

        // Subtle Quick Theme Preview Swatches
        if (themeManager != null) {
            item {
                val activeTheme = LocalDynamicTheme.current
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isBn) "থিম:" else "Theme:",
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
                                .size(if (selected) 24.dp else 18.dp)
                                .clip(CircleShape)
                                .background(accent.brightLight)
                                .clickable {
                                    themeManager.setQuickWelcomeAccent(accent)
                                    toast?.show(
                                        if (isBn) "থিম: ${accent.labelEn}" else "Accent: ${accent.labelEn}"
                                    )
                                }
                                .testTag("welcome_theme_swatch_${accent.id}")
                        )
                    }
                }
            }
        }

        // Quiet Offline Personal Mode link (local-only, no family creation or admin access)
        item {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                TextButton(
                    onClick = onContinuePersonal,
                    modifier = Modifier.testTag("welcome_continue_personal")
                ) {
                    Text(
                        text = if (isBn) {
                            "অফলাইন ব্যক্তিগত মোডে চালিয়ে যান (শুধুমাত্র লোকাল)"
                        } else {
                            "Continue Offline (Local Personal Data Only)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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
