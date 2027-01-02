package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.ui.components.LocalSuccessToast
import com.example.ui.dialogs.LanguagePickerDialog
import com.example.ui.theme.BKashPink
import com.example.ui.theme.BankBlue
import com.example.ui.theme.CashGreen
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldPrimaryBright
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.LocalDynamicTheme
import com.example.ui.theme.TransferBlue
import com.example.util.AppLanguage
import com.example.util.CurrencyFormatter
import com.example.util.Strings
import com.example.util.UserProfile
import com.example.util.UserProfileManager
import com.example.util.UserRoleBadge
import java.io.File

@Composable
fun ProfileScreen(
    profileManager: UserProfileManager,
    accounts: List<Account>,
    familyGroupName: String?,
    language: AppLanguage,
    verifiedRole: com.example.cloud.AppAccessRole? = null,
    onToggleLanguage: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit = { onToggleLanguage() },
    onOpenThemeStudio: () -> Unit,
    onOpenCardDesigner: () -> Unit,
    onOpenSecurity: () -> Unit,
    onLogoutConfirmed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val canCustomizeStudio = com.example.util.RoleAccessPolicy.canCustomizeStudio(verifiedRole)
    val isBn = language == AppLanguage.BN
    val profile by profileManager.profile.collectAsStateWithLifecycle()
    val resolvedTheme = LocalDynamicTheme.current
    val toast = LocalSuccessToast.current

    var showEditDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showLanguagePickerDialog by remember { mutableStateOf(false) }
    var avatarVersion by remember { mutableStateOf(0) }

    // Zero-permission Android Photo Picker for avatar upload
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val saved = profileManager.updateAvatarFromUri(uri)
            if (saved != null) {
                avatarVersion++
                toast?.show(if (isBn) "প্রোফাইল ছবি আপডেট হয়েছে" else "Profile photo updated")
            } else {
                toast?.show(if (isBn) "ছবি সংরক্ষণ করা যায়নি" else "Could not save photo", isError = true)
            }
        }
    }

    val activeAccounts = remember(accounts) { accounts.filter { !it.isArchived } }
    val bankCount = remember(activeAccounts) { activeAccounts.count { it.type == AccountType.BANK } }
    val mfsCount = remember(activeAccounts) { activeAccounts.count { it.type == AccountType.BKASH || it.type == AccountType.NAGAD } }
    val cashCount = remember(activeAccounts) { activeAccounts.count { it.type == AccountType.CASH } }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("profile_screen"),
        contentPadding = PaddingValues(top = 12.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Profile Identity Hero Card
        item {
            ProfileIdentityHeroCard(
                profile = profile,
                isBn = isBn,
                avatarVersion = avatarVersion,
                avatarSizeDp = 72,
                showCameraBadge = true,
                onAvatarClick = {
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onEditClick = { showEditDialog = true }
            )
        }

        // My Finance Snapshot Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isBn) "মাই ফাইন্যান্স স্ন্যাপশট" else "My Finance Snapshot",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (isBn) resolvedTheme.effectiveCardStyle.labelBn
                                else resolvedTheme.effectiveCardStyle.labelEn,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SnapshotMetricBox(
                            icon = Icons.Default.AccountBalance,
                            tint = BankBlue,
                            label = if (isBn) "ব্যাংক" else "Bank",
                            value = if (isBn) CurrencyFormatter.toBengaliDigits(bankCount.toString()) else bankCount.toString(),
                            modifier = Modifier.weight(1f)
                        )
                        SnapshotMetricBox(
                            icon = Icons.Default.PhoneAndroid,
                            tint = BKashPink,
                            label = "MFS",
                            value = if (isBn) CurrencyFormatter.toBengaliDigits(mfsCount.toString()) else mfsCount.toString(),
                            modifier = Modifier.weight(1f)
                        )
                        SnapshotMetricBox(
                            icon = Icons.Default.Payments,
                            tint = CashGreen,
                            label = if (isBn) "ক্যাশ" else "Cash",
                            value = if (isBn) CurrencyFormatter.toBengaliDigits(cashCount.toString()) else cashCount.toString(),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Group, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isBn) "ফ্যামিলি হাব স্ট্যাটাস" else "Family Hub Status",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = familyGroupName ?: if (isBn) "ব্যক্তিগত মোড" else "Personal Mode",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // Personal Preferences Shortcuts
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = Strings.pick(
                            language,
                            en = "Personal Preferences",
                            bn = "ব্যক্তিগত পছন্দসমূহ",
                            hi = "व्यक्तिगत प्राथमिकताएं",
                            de = "Persönliche Einstellungen",
                            fr = "Préférences personnelles",
                            it = "Preferenze personali",
                            es = "Preferencias personales",
                            ar = "التفضيلات الشخصية"
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (canCustomizeStudio) {
                        ProfileShortcutRow(
                            icon = Icons.Default.Palette,
                            tint = MaterialTheme.colorScheme.primary,
                            title = if (isBn) "থিম স্টুডিও" else "Theme Studio",
                            subtitle = if (isBn) "আপনার ব্যক্তিগত থিম ও ম্যাটেরিয়াল" else "Customize app theme & card textures",
                            onClick = onOpenThemeStudio,
                            testTag = "profile_open_theme_studio"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        ProfileShortcutRow(
                            icon = Icons.Default.CreditCard,
                            tint = TransferBlue,
                            title = if (isBn) "মাই কার্ড ডিজাইনার" else "My Card Designer",
                            subtitle = if (isBn) "প্রতিটি অ্যাকাউন্টের আলাদা কার্ড স্টাইল" else "Unique card style per bank & MFS",
                            onClick = onOpenCardDesigner,
                            testTag = "profile_open_card_designer"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    }
                    ProfileShortcutRow(
                        icon = Icons.Default.Language,
                        tint = EmeraldPrimary,
                        title = Strings.language(language),
                        subtitle = language.nativeName,
                        onClick = { showLanguagePickerDialog = true },
                        testTag = "profile_toggle_language"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    ProfileShortcutRow(
                        icon = Icons.Default.Security,
                        tint = MaterialTheme.colorScheme.tertiary,
                        title = if (isBn) "নিরাপত্তা ও বায়োমেট্রিক" else "Security & Biometrics",
                        subtitle = if (isBn) "ফিঙ্গারপ্রিন্ট, ফেস আনলক ও পিন" else "Fingerprint, Face Unlock & PIN lock",
                        onClick = onOpenSecurity,
                        testTag = "profile_open_security"
                    )
                }
            }
        }

        // Edit & Logout Buttons
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { showEditDialog = true },
                    modifier = Modifier.weight(1f).testTag("profile_edit_outline_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Badge, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isBn) "প্রোফাইল সম্পাদনা" else "Edit Profile")
                }
                Button(
                    onClick = { showLogoutDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed),
                    modifier = Modifier.weight(1f).testTag("profile_logout_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isBn) "লগআউট" else "Logout")
                }
            }
        }
    }

    if (showEditDialog) {
        EditProfileDialog(
            profile = profile,
            language = language,
            onPickAvatar = {
                photoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onRemoveAvatar = {
                profileManager.clearAvatar()
                avatarVersion++
                toast?.show(if (isBn) "প্রোফাইল ছবি সরানো হয়েছে" else "Avatar removed")
            },
            onSave = { name, username, email, phone ->
                profileManager.updateProfile(
                    fullName = name,
                    username = username,
                    email = email,
                    phone = phone
                )
                showEditDialog = false
                toast?.showSaved(isBn)
            },
            onDismiss = { showEditDialog = false }
        )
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

    if (showLogoutDialog) {
        LogoutConfirmDialog(
            isBn = isBn,
            onConfirm = {
                showLogoutDialog = false
                onLogoutConfirmed()
            },
            onDismiss = { showLogoutDialog = false }
        )
    }
}

@Composable
fun ProfileIdentityHeroCard(
    profile: UserProfile,
    isBn: Boolean,
    avatarVersion: Int = 0,
    avatarSizeDp: Int = 72,
    showCameraBadge: Boolean = false,
    onCardClick: (() -> Unit)? = null,
    onAvatarClick: (() -> Unit)? = null,
    onEditClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .let { base -> if (onCardClick != null) base.clickable(onClick = onCardClick) else base },
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            DeepNavy,
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.82f)
                        )
                    )
                )
                .padding(if (avatarSizeDp >= 70) 20.dp else 18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(avatarSizeDp.dp)
                                .let { base ->
                                    if (onAvatarClick != null) {
                                        base
                                            .clickable(onClick = onAvatarClick)
                                            .testTag("profile_avatar_upload")
                                    } else {
                                        base
                                    }
                                }
                        ) {
                            UserAvatarCircle(
                                profile = profile,
                                avatarVersion = avatarVersion,
                                sizeDp = avatarSizeDp,
                                background = Color.White.copy(alpha = 0.22f),
                                contentColor = Color.White
                            )
                            if (showCameraBadge) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .align(Alignment.BottomEnd)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                        .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CameraAlt,
                                        contentDescription = if (isBn) "ছবি পরিবর্তন করুন" else "Upload Avatar",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = profile.fullName,
                                style = if (avatarSizeDp >= 70) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "@${profile.username}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    color = Color.White.copy(alpha = 0.22f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = if (isBn) profile.role.labelBn else profile.role.labelEn,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                Surface(
                                    color = Color.White.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = if (isBn) "সদস্য: ${profile.formattedMemberSince(true)}"
                                        else "Since ${profile.formattedMemberSince(false)}",
                                        fontSize = 10.sp,
                                        color = Color.White.copy(alpha = 0.92f),
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    if (onEditClick != null) {
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(onClick = onEditClick)
                                .testTag("profile_edit_button"),
                            color = Color.White.copy(alpha = 0.2f)
                        ) {
                            Box(
                                modifier = Modifier.padding(10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = if (isBn) "প্রোফাইল সম্পাদনা" else "Edit Profile",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    } else if (onCardClick != null) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.18f)
                        ) {
                            Box(
                                modifier = Modifier.padding(8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = if (isBn) "প্রোফাইল খুলুন" else "Open Profile",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Contact Info Strip
                HorizontalDivider(color = Color.White.copy(alpha = 0.2f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Email,
                            contentDescription = null,
                            tint = Color.White.copy(0.85f),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = profile.email.ifBlank { if (isBn) "ইমেইল যুক্ত নেই" else "Add email" },
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.92f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = null,
                            tint = Color.White.copy(0.85f),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = profile.phone.ifBlank { if (isBn) "ফোন যুক্ত নেই" else "Add phone" },
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.92f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun UserAvatarCircle(
    profile: UserProfile,
    avatarVersion: Int = 0,
    sizeDp: Int = 40,
    background: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(profile.avatarPath, avatarVersion) {
        profile.avatarPath?.let { path ->
            runCatching {
                val f = File(path)
                if (f.exists()) BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() else null
            }.getOrNull()
        }
    }
    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(background),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = profile.fullName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = profile.initials,
                fontWeight = FontWeight.ExtraBold,
                fontSize = (sizeDp * 0.36f).sp,
                color = contentColor
            )
        }
    }
}

@Composable
private fun SnapshotMetricBox(
    icon: ImageVector,
    tint: Color,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(tint.copy(alpha = 0.1f))
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ProfileShortcutRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun EditProfileDialog(
    profile: UserProfile,
    language: AppLanguage,
    onPickAvatar: () -> Unit,
    onRemoveAvatar: () -> Unit,
    onSave: (fullName: String, username: String, email: String, phone: String) -> Unit,
    onDismiss: () -> Unit
) {
    val isBn = language == AppLanguage.BN
    val (initEmail, initPhone) = remember(profile.email, profile.phone) {
        UserProfile.sanitizeContactPair(profile.email, profile.phone)
    }
    var fullName by remember(profile.fullName) { mutableStateOf(profile.fullName) }
    var username by remember(profile.username) { mutableStateOf(profile.username) }
    var email by remember(initEmail) { mutableStateOf(initEmail) }
    var phone by remember(initPhone) { mutableStateOf(initPhone) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var phoneError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                Strings.pick(
                    language,
                    en = "Edit Profile",
                    bn = "প্রোফাইল সম্পাদনা করুন",
                    hi = "प्रोफ़ाइल संपादित करें",
                    de = "Profil bearbeiten",
                    fr = "Modifier le profil",
                    it = "Modifica profilo",
                    es = "Editar perfil",
                    ar = "تعديل الملف الشخصي"
                )
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onPickAvatar, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isBn) "ছবি" else "Upload Photo")
                    }
                    if (profile.avatarPath != null) {
                        TextButton(onClick = onRemoveAvatar) {
                            Text(if (isBn) "মুছুন" else "Remove", color = ExpenseRed)
                        }
                    }
                }
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text(if (isBn) "পূর্ণ নাম" else "Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_profile_name")
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text(if (isBn) "ইউজারনেম" else "Username") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_profile_username")
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        email = it.replace(" ", "")
                        emailError = null
                    },
                    label = { Text(if (isBn) "ইমেইল ঠিকানা" else "Email Address") },
                    placeholder = { Text("name@example.com") },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next
                    ),
                    isError = emailError != null,
                    supportingText = emailError?.let { err -> { Text(err, color = ExpenseRed) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_profile_email")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { raw ->
                        phone = raw.filter { ch -> ch.isDigit() || ch in "+- ()" }
                        phoneError = null
                    },
                    label = { Text(Strings.phone(language)) },
                    placeholder = { Text("+880 17XXXXXXXX") },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone,
                        imeAction = ImeAction.Done
                    ),
                    isError = phoneError != null,
                    supportingText = phoneError?.let { err -> { Text(err, color = ExpenseRed) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_profile_phone")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedEmail = email.trim()
                    val trimmedPhone = phone.trim()
                    var valid = true
                    if (trimmedEmail.isNotEmpty() && !UserProfile.isValidEmailAddress(trimmedEmail)) {
                        emailError = if (UserProfile.isValidPhoneNumber(trimmedEmail)) {
                            Strings.pick(
                                language,
                                en = "Enter an email address here, not a phone number",
                                bn = "এখানে ফোন নম্বর নয়, সঠিক ইমেইল দিন",
                                hi = "यहाँ फ़ोन नंबर नहीं, सही ईमेल दर्ज करें",
                                de = "Bitte eine E-Mail-Adresse eingeben, keine Telefonnummer",
                                fr = "Entrez une adresse e-mail ici, pas un numéro",
                                it = "Inserisci un'email qui, non un numero di telefono",
                                es = "Ingresa un correo aquí, no un número de teléfono",
                                ar = "أدخل بريدًا إلكترونيًا هنا، وليس رقم هاتف"
                            )
                        } else {
                            Strings.pick(
                                language,
                                en = "Enter a valid email address (e.g. name@example.com)",
                                bn = "সঠিক ইমেইল ঠিকানা দিন (যেমন name@example.com)",
                                hi = "सही ईमेल पता दर्ज करें (उदा. name@example.com)",
                                de = "Gültige E-Mail-Adresse eingeben (z. B. name@example.com)",
                                fr = "Entrez une adresse e-mail valide (ex. nom@exemple.com)",
                                it = "Inserisci un'email valida (es. nome@esempio.com)",
                                es = "Ingresa un correo válido (ej. nombre@ejemplo.com)",
                                ar = "أدخل بريدًا إلكترونيًا صالحًا"
                            )
                        }
                        valid = false
                    }
                    if (trimmedPhone.isNotEmpty() && !UserProfile.isValidPhoneNumber(trimmedPhone)) {
                        phoneError = Strings.pick(
                            language,
                            en = "Enter a valid phone number (digits only)",
                            bn = "সঠিক ফোন নম্বর দিন (শুধুমাত্র সংখ্যা)",
                            hi = "सही फ़ोन नंबर दर्ज करें (केवल अंक)",
                            de = "Gültige Telefonnummer eingeben (nur Ziffern)",
                            fr = "Entrez un numéro de téléphone valide",
                            it = "Inserisci un numero di telefono valido",
                            es = "Ingresa un número de teléfono válido",
                            ar = "أدخل رقم هاتف صالحًا"
                        )
                        valid = false
                    }
                    if (valid) {
                        onSave(fullName, username, trimmedEmail, trimmedPhone)
                    }
                },
                enabled = fullName.isNotBlank(),
                modifier = Modifier.testTag("edit_profile_save")
            ) {
                Text(Strings.save(language))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(Strings.cancel(language))
            }
        }
    )
}

@Composable
fun LogoutConfirmDialog(
    isBn: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isBn) "লগআউট করবেন?" else "Logout of My Finance?") },
        text = {
            Text(
                if (isBn) {
                    "আপনি কি নিশ্চিতভাবে লগআউট করতে চান? আপনার থিম, ভাষা ও বায়োমেট্রিক পছন্দ নিরাপদে সংরক্ষিত থাকবে।"
                } else {
                    "Are you sure you want to log out? Your saved Theme, Language, and Biometric preferences will be preserved."
                }
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed),
                modifier = Modifier.testTag("confirm_logout_button")
            ) {
                Text(if (isBn) "লগআউট" else "Logout")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isBn) "বাতিল" else "Cancel")
            }
        }
    )
}
