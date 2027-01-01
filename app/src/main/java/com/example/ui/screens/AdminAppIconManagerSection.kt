package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AppShortcut
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.BrandLogoView
import com.example.ui.components.LocalSuccessToast
import com.example.ui.theme.AppIconBrandingConfig
import com.example.ui.theme.AppIconBrandingManager
import com.example.ui.theme.AppIconPreset
import com.example.util.AppLanguage

/**
 * Admin App Icon & Brand Logo Manager (Section 10).
 * Allows uploading a custom in-app logo (via zero-permission Photo Picker),
 * selecting among 5 built-in launcher icon presets (using Android activity-alias switching),
 * previewing Home Screen / Login / Header placements live, saving globally, and resetting.
 */
@Composable
internal fun AdminAppIconManagerSection(
    brandingManager: AppIconBrandingManager,
    language: AppLanguage,
    onActionMessage: (String) -> Unit
) {
    val isBn = language == AppLanguage.BN
    val currentConfig by brandingManager.config.collectAsStateWithLifecycle()
    val toast = LocalSuccessToast.current

    var draftPreset by remember(currentConfig.preset) { mutableStateOf(currentConfig.preset) }

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val saved = brandingManager.uploadCustomLogo(uri)
            if (saved) {
                val msg = if (isBn) "সফলভাবে সেভ হয়েছে" else "App icon updated"
                onActionMessage(msg)
                toast?.show(msg)
            } else {
                val err = if (isBn) "লোগো আপলোড ব্যর্থ হয়েছে" else "Could not save custom logo"
                onActionMessage(err)
                toast?.show(err, isError = true)
            }
        }
    }

    val previewBranding = remember(draftPreset, currentConfig.customLogoPath, currentConfig.logoVersion) {
        AppIconBrandingConfig(
            preset = draftPreset,
            customLogoPath = currentConfig.customLogoPath,
            logoVersion = currentConfig.logoVersion
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_app_icon_manager_section"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Section Title
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AppShortcut,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isBn) "অ্যাপ আইকন ও ব্র্যান্ড লোগো ম্যানেজার" else "App Icon & Logo Manager",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isBn) {
                            "কোনো আর্থিক ডেটা প্রভাবিত না করেই সবার জন্য লোগো ও আইকন আপডেট করুন"
                        } else {
                            "Updates global brand logo & launcher icon with zero data impact"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Custom In-App Logo Upload Row
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        BrandLogoView(
                            size = 44.dp,
                            cornerRadius = 12.dp,
                            branding = currentConfig
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (isBn) "ইন-অ্যাপ ব্র্যান্ড লোগো" else "In-App Brand Logo",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (currentConfig.customLogoPath != null) {
                                    if (isBn) "কাস্টম লোগো সক্রিয়" else "Custom logo active"
                                } else {
                                    if (isBn) "প্রিসেট আইকন ব্যবহৃত হচ্ছে" else "Using preset icon"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (currentConfig.customLogoPath != null) {
                            TextButton(
                                onClick = {
                                    brandingManager.removeCustomLogo()
                                    val msg = if (isBn) "কাস্টম লোগো সরানো হয়েছে" else "Custom logo removed"
                                    onActionMessage(msg)
                                    toast?.show(msg)
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("admin_remove_custom_logo")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = if (isBn) "মুছুন" else "Remove",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                logoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("admin_upload_logo_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isBn) "আপলোড" else "Upload", fontSize = 12.sp)
                        }
                    }
                }
            }

            // 5 Preset Launcher Icon Selector
            Text(
                text = if (isBn) "লঞ্চার আইকন প্রিসেট (৫টি)" else "Preset Launcher Icons (5 Styles)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AppIconPreset.entries.forEach { preset ->
                    val isSelected = draftPreset == preset
                    val isActiveSaved = currentConfig.preset == preset
                    Surface(
                        modifier = Modifier
                            .width(92.dp)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { draftPreset = preset }
                            .testTag("admin_icon_preset_${preset.id}"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box {
                                BrandLogoView(
                                    size = 44.dp,
                                    cornerRadius = 12.dp,
                                    branding = AppIconBrandingConfig(preset = preset, customLogoPath = null)
                                )
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .align(Alignment.TopEnd)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = if (isBn) preset.labelBn else preset.labelEn,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 13.sp
                            )
                            if (isActiveSaved) {
                                Text(
                                    text = if (isBn) "সক্রিয়" else "Active",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            // Appearance Strip: Home Screen Tile, Login Header, App Header
            Text(
                text = if (isBn) "আইকন রূপরেখা (হোম, লগইন ও হেডার)" else "Icon Appearance",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 1. Mobile Home Screen Tile Preview
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = if (isBn) "হোম স্ক্রিন" else "Home Tile",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        BrandLogoView(
                            size = 42.dp,
                            cornerRadius = 11.dp,
                            branding = AppIconBrandingConfig(preset = draftPreset, customLogoPath = null)
                        )
                        Text(
                            text = if (isBn) "মাই ফাইন্যান্স" else "My Finance",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // 2. Login Header Preview
                Box(
                    modifier = Modifier
                        .weight(1.1f)
                        .height(94.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(draftPreset.primaryColor, draftPreset.accentColor)
                            )
                        )
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (isBn) "লগইন" else "Login Screen",
                            fontSize = 9.sp,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        BrandLogoView(
                            size = 30.dp,
                            cornerRadius = 8.dp,
                            branding = previewBranding
                        )
                        Text(
                            text = if (isBn) "মাই ফাইন্যান্স" else "My Finance",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }

                // 3. App Header Bar Preview
                Surface(
                    modifier = Modifier
                        .weight(1.1f)
                        .height(94.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = if (isBn) "অ্যাপ হেডার" else "App Header",
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .padding(horizontal = 7.dp, vertical = 5.dp)
                        ) {
                            BrandLogoView(
                                size = 20.dp,
                                cornerRadius = 6.dp,
                                branding = previewBranding
                            )
                            Text(
                                text = if (isBn) "মাই ফাইন্যান্স" else "My Finance",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Action Buttons: Reset to Default & Save Icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        brandingManager.resetToDefault()
                        draftPreset = AppIconPreset.EMERALD_DEFAULT
                        val msg = if (isBn) "ডিফল্ট আইকন ফিরিয়ে আনা হয়েছে" else "Reset to default My Finance icon"
                        onActionMessage(msg)
                        toast?.show(if (isBn) "সফলভাবে সেভ হয়েছে" else "App icon updated")
                    },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("admin_reset_icon_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isBn) "ডিফল্ট আইকন" else "Reset Icon", fontSize = 12.sp)
                }
                Button(
                    onClick = {
                        brandingManager.saveIconPreset(draftPreset)
                        val msg = if (isBn) "সফলভাবে সেভ হয়েছে" else "App icon updated"
                        onActionMessage(msg)
                        toast?.show(msg)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("admin_save_icon_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isBn) "আইকন সেভ করুন" else "Save Icon", fontSize = 12.sp)
                }
            }
        }
    }
}
