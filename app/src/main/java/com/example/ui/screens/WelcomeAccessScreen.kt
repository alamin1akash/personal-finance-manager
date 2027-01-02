package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.cloud.AdminAuthState
import com.example.cloud.AuthUiState
import com.example.cloud.CloudSession
import com.example.cloud.SupabaseConfig
import com.example.cloud.VerifiedRoleInfo
import com.example.ui.AdminViewModel
import com.example.ui.FamilySyncViewModel
import com.example.ui.components.BrandLogoView
import com.example.ui.components.LocalSuccessToast
import com.example.ui.dialogs.LanguagePickerDialog
import com.example.util.AppLanguage
import com.example.util.BiometricAuthManager
import com.example.util.BiometricCapability
import com.example.util.Strings
import com.example.util.UserProfile

// Fixed obsidian-emerald vault palette so the Login Screen has a signature identity
// independent of in-app theme pickers.
private val VaultVoid = Color(0xFF050B11)
private val VaultDeep = Color(0xFF0B1822)
private val VaultSurface = Color(0xFF0E1D28)
private val VaultEmerald = Color(0xFF10B981)
private val VaultMint = Color(0xFF34D399)
private val VaultTeal = Color(0xFF0D9488)
private val VaultTextPrimary = Color(0xFFF3F8FA)
private val VaultTextMuted = Color(0xFF96ABB8)
private val VaultError = Color(0xFFFF6B6B)
private val VaultLoveRed = Color(0xFFEF233C)
private val SignatureScriptFont = FontFamily(
    Font(R.font.dancing_script, FontWeight.Bold)
)

/**
 * Signature Obsidian-Glass Login Screen shown when signed out.
 * - Strictly Login-only (single unified Email + Password form; no Theme selector, no Create Family,
 *   no Family Owner tab, no Join Existing Family, and no self-service Create Account).
 * - Automatically routes to the user's dashboard based on server-verified role after sign-in.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WelcomeAccessScreen(
    adminViewModel: AdminViewModel,
    familyViewModel: FamilySyncViewModel,
    language: AppLanguage,
    onToggleLanguage: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit = { onToggleLanguage() },
    onRoleSignedIn: (CloudSession, VerifiedRoleInfo) -> Unit,
    onResumeActiveSession: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isBn = language == AppLanguage.BN
    val context = LocalContext.current
    val toast = LocalSuccessToast.current
    val isBiometricEnabled = remember { BiometricAuthManager.isBiometricSecurityEnabled(context) }
    val isBackendConfigured = SupabaseConfig.isConfigured

    val adminAuthState by adminViewModel.authState.collectAsStateWithLifecycle()
    val isLoading by adminViewModel.isLoading.collectAsStateWithLifecycle()
    val loginError by adminViewModel.loginError.collectAsStateWithLifecycle()
    val memberAuthState by familyViewModel.authState.collectAsStateWithLifecycle()
    val hasActiveSession = adminAuthState is AdminAuthState.Authorized || memberAuthState is AuthUiState.SignedIn

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var contentVisible by remember { mutableStateOf(false) }
    var showLanguagePickerDialog by remember { mutableStateOf(false) }
    var emailValidationError by remember { mutableStateOf<String?>(null) }
    val scrollState = rememberScrollState()
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val emailBringIntoView = remember { BringIntoViewRequester() }
    val passwordBringIntoView = remember { BringIntoViewRequester() }
    val submitBringIntoView = remember { BringIntoViewRequester() }

    LaunchedEffect(Unit) {
        contentVisible = true
    }

    val ambientTransition = rememberInfiniteTransition(label = "vault_ambient")
    val orbDrift by ambientTransition.animateFloat(
        initialValue = -0.06f,
        targetValue = 0.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_drift"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(VaultVoid, VaultDeep, Color(0xFF07131A))
                )
            )
            .testTag("welcome_access_screen")
    ) {
        // Architectural ambient backdrop: luminous radial orbs + precision orbital rings
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Upper-left emerald aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        VaultEmerald.copy(alpha = 0.28f),
                        VaultTeal.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = Offset(w * (0.22f + orbDrift), h * 0.16f),
                    radius = w * 0.78f
                ),
                radius = w * 0.78f,
                center = Offset(w * (0.22f + orbDrift), h * 0.16f)
            )

            // Lower-right cool cyan/teal aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF0EA5E9).copy(alpha = 0.14f),
                        VaultTeal.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(w * (0.85f - orbDrift), h * 0.80f),
                    radius = w * 0.70f
                ),
                radius = w * 0.70f,
                center = Offset(w * (0.85f - orbDrift), h * 0.80f)
            )

            // Precision concentric rings around hero crest
            val crestCenter = Offset(w * 0.5f, h * 0.19f)
            drawCircle(
                color = Color.White.copy(alpha = 0.045f),
                radius = w * 0.34f,
                center = crestCenter,
                style = Stroke(width = 1.2f)
            )
            drawCircle(
                color = VaultMint.copy(alpha = 0.09f),
                radius = w * 0.48f,
                center = crestCenter,
                style = Stroke(
                    width = 1.2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 18f), 0f)
                )
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.03f),
                radius = w * 0.66f,
                center = crestCenter,
                style = Stroke(width = 1f)
            )

            // Subtle architectural diagonal hairline
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        VaultMint.copy(alpha = 0.14f),
                        Color.Transparent
                    )
                ),
                start = Offset(0f, h * 0.56f),
                end = Offset(w, h * 0.36f),
                strokeWidth = 1f
            )
        }

        // Keyboard-safe scrollable viewport: stays vertically balanced when closed,
        // and scrolls smoothly with full-size input fields when soft keyboard opens.
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
        ) {
            val minViewportHeight = maxHeight
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .heightIn(min = minViewportHeight)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
            // Top Minimal Utility Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = Color.White.copy(alpha = 0.06f),
                    modifier = Modifier.border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(99.dp)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (isBackendConfigured) VaultMint else Color(0xFFFBBF24))
                        )
                        Spacer(modifier = Modifier.width(7.dp))
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = VaultMint,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = Strings.pick(
                                language,
                                en = "ENCRYPTED ACCESS",
                                bn = "নিরাপদ প্রবেশ",
                                hi = "एन्क्रिप्टेड एक्सेस",
                                de = "VERSCHLÜSSELT",
                                fr = "ACCÈS CHIFFRÉ",
                                it = "ACCESSO CIFRATO",
                                es = "ACCESO CIFRADO",
                                ar = "وصول مشفر"
                            ),
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(99.dp))
                        .border(
                            width = 1.dp,
                            color = Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(99.dp)
                        )
                        .clickable { showLanguagePickerDialog = true }
                        .testTag("welcome_language_toggle"),
                    color = Color.White.copy(alpha = 0.07f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Language,
                            contentDescription = Strings.language(language),
                            tint = VaultMint,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = language.shortBadge,
                            color = VaultTextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Centerpiece Hero Crest + Floating Glass Sign-In Vault
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp)
                    .padding(vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AnimatedVisibility(
                    visible = contentVisible,
                    enter = fadeIn(tween(380)) + slideInVertically(tween(380)) { -it / 4 }
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Sculpted glowing logo medallion
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            VaultEmerald.copy(alpha = 0.25f),
                                            Color.White.copy(alpha = 0.05f)
                                        )
                                    )
                                )
                                .border(
                                    width = 1.2.dp,
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            VaultMint.copy(alpha = 0.55f),
                                            Color.White.copy(alpha = 0.12f),
                                            VaultEmerald.copy(alpha = 0.25f)
                                        )
                                    ),
                                    shape = RoundedCornerShape(24.dp)
                                )
                        ) {
                            BrandLogoView(
                                size = 52.dp,
                                cornerRadius = 15.dp
                            )
                        }

                        Text(
                            text = Strings.pick(
                                language,
                                en = "PRIVATE & FAMILY VAULT",
                                bn = "ব্যক্তিগত ও পারিবারিক ভল্ট",
                                hi = "निजी और पारिवारिक वॉल्ट",
                                de = "PRIVAT- & FAMILIENTRESOR",
                                fr = "COFFRE PRIVÉ & FAMILIAL",
                                it = "CASSAFORTE PRIVATA E FAMILIARE",
                                es = "BÓVEDA PRIVADA Y FAMILIAR",
                                ar = "خزنة شخصية وعائلية"
                            ),
                            color = VaultMint.copy(alpha = 0.90f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.8.sp
                        )

                        Text(
                            text = Strings.appName(language),
                            fontSize = 30.sp,
                            lineHeight = 34.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.5).sp,
                            color = VaultTextPrimary
                        )

                        Text(
                            text = Strings.pick(
                                language,
                                en = "Sign in to open your role-verified dashboard",
                                bn = "সাইন ইন করলেই আপনার রোল অনুযায়ী ড্যাশবোর্ড খুলবে",
                                hi = "अपना सत्यापित डैशबोर्ड खोलने के लिए साइन इन करें",
                                de = "Melden Sie sich an, um Ihr Dashboard zu öffnen",
                                fr = "Connectez-vous pour ouvrir votre tableau de bord",
                                it = "Accedi per aprire la tua dashboard verificata",
                                es = "Inicia sesión para abrir tu panel verificado",
                                ar = "سجل الدخول لفتح لوحة التحكم الخاصة بك"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = VaultTextMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Floating Glassmorphic Vault Card
                AnimatedVisibility(
                    visible = contentVisible,
                    enter = fadeIn(tween(460, delayMillis = 80)) + slideInVertically(tween(460, delayMillis = 80)) { it / 5 }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(
                                elevation = 24.dp,
                                shape = RoundedCornerShape(26.dp),
                                ambientColor = VaultEmerald.copy(alpha = 0.35f),
                                spotColor = Color.Black.copy(alpha = 0.65f)
                            )
                            .clip(RoundedCornerShape(26.dp))
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        VaultSurface.copy(alpha = 0.92f),
                                        Color(0xFF0A1620).copy(alpha = 0.95f)
                                    )
                                )
                            )
                            .border(
                                width = 1.dp,
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.22f),
                                        VaultMint.copy(alpha = 0.28f),
                                        Color.White.copy(alpha = 0.06f)
                                    )
                                ),
                                shape = RoundedCornerShape(26.dp)
                            )
                            .padding(18.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = Strings.pick(
                                            language,
                                            en = "Sign In",
                                            bn = "অ্যাকাউন্ট লগইন",
                                            hi = "साइन इन",
                                            de = "Anmelden",
                                            fr = "Connexion",
                                            it = "Accedi",
                                            es = "Iniciar sesión",
                                            ar = "تسجيل الدخول"
                                        ),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = VaultTextPrimary
                                    )
                                    Text(
                                        text = Strings.pick(
                                            language,
                                            en = "Enter your assigned credentials",
                                            bn = "আপনার ইমেইল ও পাসওয়ার্ড লিখুন",
                                            hi = "अपना ईमेल और पासवर्ड दर्ज करें",
                                            de = "Zugangsdaten eingeben",
                                            fr = "Entrez vos identifiants",
                                            it = "Inserisci le tue credenziali",
                                            es = "Ingresa tus credenciales",
                                            ar = "أدخل بيانات اعتمادك"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = VaultTextMuted
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(VaultEmerald.copy(alpha = 0.16f))
                                        .border(1.dp, VaultMint.copy(alpha = 0.35f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = VaultMint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            if (hasActiveSession) {
                                Button(
                                    onClick = onResumeActiveSession,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("welcome_resume_session"),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = VaultEmerald.copy(alpha = 0.20f),
                                        contentColor = VaultMint
                                    )
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isBn) "ড্যাশবোর্ডে ফিরে যান" else "Resume Your Dashboard",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            val fieldColors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = VaultTextPrimary,
                                unfocusedTextColor = VaultTextPrimary,
                                cursorColor = VaultMint,
                                focusedBorderColor = VaultMint,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                                focusedLabelColor = VaultMint,
                                unfocusedLabelColor = VaultTextMuted,
                                focusedLeadingIconColor = VaultMint,
                                unfocusedLeadingIconColor = VaultTextMuted,
                                focusedTrailingIconColor = VaultMint,
                                unfocusedTrailingIconColor = VaultTextMuted,
                                focusedContainerColor = Color.White.copy(alpha = 0.05f),
                                unfocusedContainerColor = Color.White.copy(alpha = 0.03f)
                            )

                            fun validateAndSignIn() {
                                val trimmedEmail = email.trim()
                                if (!UserProfile.isValidEmailAddress(trimmedEmail)) {
                                    emailValidationError = if (UserProfile.isValidPhoneNumber(trimmedEmail)) {
                                        Strings.pick(
                                            language,
                                            en = "Enter an email address here, not a phone number",
                                            bn = "এখানে ফোন নম্বর নয়, আপনার ইমেইল ঠিকানা লিখুন",
                                            hi = "यहाँ फ़ोन नंबर नहीं, अपना ईमेल दर्ज करें",
                                            de = "Bitte eine E-Mail-Adresse eingeben, keine Telefonnummer",
                                            fr = "Entrez une adresse e-mail ici, pas un numéro",
                                            it = "Inserisci un'email qui, non un numero di telefono",
                                            es = "Ingresa un correo aquí, no un teléfono",
                                            ar = "أدخل بريدًا إلكترونيًا هنا، وليس رقم هاتف"
                                        )
                                    } else {
                                        Strings.pick(
                                            language,
                                            en = "Please enter a valid email address (e.g. name@example.com)",
                                            bn = "সঠিক ইমেইল ঠিকানা লিখুন (যেমন name@example.com)",
                                            hi = "कृपया सही ईमेल पता दर्ज करें",
                                            de = "Bitte gültige E-Mail-Adresse eingeben",
                                            fr = "Veuillez entrer une adresse e-mail valide",
                                            it = "Inserisci un indirizzo e-mail valido",
                                            es = "Ingresa un correo electrónico válido",
                                            ar = "يرجى إدخال بريد إلكتروني صالح"
                                        )
                                    }
                                    return
                                }
                                emailValidationError = null
                                adminViewModel.signInUnified(trimmedEmail, password) { session, roleInfo ->
                                    password = ""
                                    toast?.show(if (isBn) "সফলভাবে লগইন হয়েছে" else "Signed in successfully")
                                    onRoleSignedIn(session, roleInfo)
                                }
                            }

                            OutlinedTextField(
                                value = email,
                                onValueChange = {
                                    email = it.replace(" ", "")
                                    emailValidationError = null
                                    if (loginError != null) adminViewModel.clearLoginError()
                                },
                                label = {
                                    Text(
                                        Strings.pick(
                                            language,
                                            en = "Email Address",
                                            bn = "ইমেইল ঠিকানা",
                                            hi = "ईमेल पता",
                                            de = "E-Mail-Adresse",
                                            fr = "Adresse e-mail",
                                            it = "Indirizzo e-mail",
                                            es = "Correo electrónico",
                                            ar = "البريد الإلكتروني"
                                        )
                                    )
                                },
                                placeholder = { Text("name@example.com") },
                                isError = emailValidationError != null,
                                leadingIcon = {
                                    Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(19.dp))
                                },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Email,
                                    imeAction = ImeAction.Next
                                ),
                                keyboardActions = KeyboardActions(
                                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                                ),
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = fieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bringIntoViewRequester(emailBringIntoView)
                                    .onFocusEvent { state ->
                                        if (state.isFocused) {
                                            coroutineScope.launch {
                                                delay(180)
                                                emailBringIntoView.bringIntoView()
                                            }
                                        }
                                    }
                                    .testTag("login_email_input")
                            )

                            OutlinedTextField(
                                value = password,
                                onValueChange = {
                                    password = it
                                    if (loginError != null) adminViewModel.clearLoginError()
                                },
                                label = {
                                    Text(
                                        Strings.pick(
                                            language,
                                            en = "Password",
                                            bn = "পাসওয়ার্ড",
                                            hi = "पासवर्ड",
                                            de = "Passwort",
                                            fr = "Mot de passe",
                                            it = "Password",
                                            es = "Contraseña",
                                            ar = "كلمة المرور"
                                        )
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(19.dp))
                                },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        focusManager.clearFocus()
                                        if (!isLoading && isBackendConfigured && email.isNotBlank() && password.length >= 6) {
                                            validateAndSignIn()
                                        }
                                    }
                                ),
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
                                shape = RoundedCornerShape(16.dp),
                                colors = fieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bringIntoViewRequester(passwordBringIntoView)
                                    .onFocusEvent { state ->
                                        if (state.isFocused) {
                                            coroutineScope.launch {
                                                delay(180)
                                                submitBringIntoView.bringIntoView()
                                            }
                                        }
                                    }
                                    .testTag("login_password_input")
                            )

                            val displayLoginError = emailValidationError ?: loginError
                            if (!isBackendConfigured) {
                                Surface(
                                    color = VaultError.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, VaultError.copy(alpha = 0.30f), RoundedCornerShape(12.dp))
                                ) {
                                    Text(
                                        text = if (isBn) {
                                            "ক্লাউড সার্ভার কনফিগার করা নেই। AI Studio Secrets-এ SUPABASE_URL ও SUPABASE_ANON_KEY যুক্ত করুন।"
                                        } else {
                                            "Cloud backend is not configured. Add SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = VaultError,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                    )
                                }
                            } else if (!displayLoginError.isNullOrBlank()) {
                                Surface(
                                    color = VaultError.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, VaultError.copy(alpha = 0.30f), RoundedCornerShape(12.dp))
                                ) {
                                    Text(
                                        text = displayLoginError,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = VaultError,
                                        modifier = Modifier
                                            .padding(horizontal = 12.dp, vertical = 9.dp)
                                            .testTag("login_error_text")
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            val canSubmit = !isLoading && isBackendConfigured && email.isNotBlank() && password.length >= 6
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .bringIntoViewRequester(submitBringIntoView)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (canSubmit) {
                                            Brush.horizontalGradient(listOf(VaultEmerald, VaultTeal, VaultMint))
                                        } else {
                                            Brush.horizontalGradient(
                                                listOf(
                                                    Color.White.copy(alpha = 0.10f),
                                                    Color.White.copy(alpha = 0.08f)
                                                )
                                            )
                                        }
                                    )
                            ) {
                                Button(
                                    onClick = { validateAndSignIn() },
                                    enabled = canSubmit,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.Transparent,
                                        disabledContainerColor = Color.Transparent,
                                        contentColor = VaultVoid,
                                        disabledContentColor = VaultTextMuted
                                    ),
                                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("login_submit_button")
                                ) {
                                    if (isLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = VaultVoid,
                                            strokeWidth = 2.4.dp
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                    }
                                    Text(
                                        text = Strings.pick(
                                            language,
                                            en = "Sign In",
                                            bn = "ভল্টে প্রবেশ করুন",
                                            hi = "साइन इन करें",
                                            de = "Anmelden",
                                            fr = "Se connecter",
                                            it = "Accedi",
                                            es = "Iniciar sesión",
                                            ar = "تسجيل الدخول"
                                        ),
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.3.sp
                                    )
                                    if (!isLoading) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            if (isBiometricEnabled && hasActiveSession) {
                                OutlinedButton(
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
                                                    onResumeActiveSession()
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
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = VaultMint),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, VaultMint.copy(alpha = 0.38f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("welcome_biometric_login")
                                ) {
                                    Icon(Icons.Default.Fingerprint, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isBn) "বায়োমেট্রিক আনলক" else "Biometric Unlock",
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Signature Footer — "made by alamin" flowing seamlessly from 'n' into a harmonized line-art heart
            val signatureText = remember {
                buildAnnotatedString {
                    append("made by alamin")
                    appendInlineContent("heart_flourish", "♥")
                }
            }
            val signatureInlineContent = remember {
                mapOf(
                    "heart_flourish" to InlineTextContent(
                        Placeholder(
                            width = 20.sp,
                            height = 18.sp,
                            placeholderVerticalAlign = PlaceholderVerticalAlign.AboveBaseline
                        )
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                        ) {
                            val w = size.width
                            val h = size.height
                            // Matched to lowercase 'alamin' x-height & baseline with zero visual break
                            val leadInPath = Path().apply {
                                // Start flush with the cursive exit tail of 'n'
                                moveTo(-1.dp.toPx(), h * 0.90f)
                                // Delicate lead-in curve rising into the left side of the heart
                                cubicTo(
                                    w * 0.14f, h * 0.90f,
                                    w * 0.24f, h * 0.72f,
                                    w * 0.26f, h * 0.56f
                                )
                            }
                            val heartPath = Path().apply {
                                moveTo(w * 0.26f, h * 0.56f)
                                // Left upper lobe matching lowercase x-height (~0.34f..0.44f)
                                cubicTo(
                                    w * 0.28f, h * 0.34f,
                                    w * 0.48f, h * 0.32f,
                                    w * 0.55f, h * 0.48f
                                )
                                // Right upper lobe
                                cubicTo(
                                    w * 0.62f, h * 0.32f,
                                    w * 0.84f, h * 0.34f,
                                    w * 0.86f, h * 0.56f
                                )
                                // Smooth downward sweep to baseline tip
                                cubicTo(
                                    w * 0.88f, h * 0.76f,
                                    w * 0.64f, h * 0.92f,
                                    w * 0.55f, h * 0.96f
                                )
                                // Closing left sweep back through the curve
                                cubicTo(
                                    w * 0.44f, h * 0.90f,
                                    w * 0.22f, h * 0.76f,
                                    w * 0.26f, h * 0.56f
                                )
                                close()
                            }
                            drawPath(
                                path = leadInPath,
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        VaultTextPrimary.copy(alpha = 0.85f),
                                        VaultLoveRed
                                    ),
                                    start = Offset(-1.dp.toPx(), h * 0.90f),
                                    end = Offset(w * 0.26f, h * 0.56f)
                                ),
                                style = Stroke(
                                    width = 1.25.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                            // Crisp red outline heart with zero fill
                            drawPath(
                                path = heartPath,
                                color = VaultLoveRed,
                                style = Stroke(
                                    width = 1.4.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                    }
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp)
                    .testTag("welcome_signature_footer"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = signatureText,
                    inlineContent = signatureInlineContent,
                    fontFamily = SignatureScriptFont,
                    fontSize = 18.sp,
                    lineHeight = 20.sp,
                    letterSpacing = 0.sp,
                    color = VaultTextPrimary.copy(alpha = 0.90f),
                    maxLines = 1
                )
            }
            }
        }

        if (showLanguagePickerDialog) {
            LanguagePickerDialog(
                selectedLanguage = language,
                onSelectLanguage = { selected ->
                    onSelectLanguage(selected)
                    toast?.show(selected.nativeName)
                },
                onDismiss = { showLanguagePickerDialog = false }
            )
        }
    }
}
