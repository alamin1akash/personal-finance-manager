package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.LocalSuccessToast
import com.example.ui.components.ThemedCardSurface
import com.example.ui.components.cardContentColor
import com.example.ui.components.cardSecondaryContentColor
import com.example.ui.theme.AdminThemeMode
import com.example.ui.theme.AppIconBrandingManager
import com.example.ui.theme.CardMaterialStyle
import com.example.ui.theme.ThemeStudioManager
import com.example.util.AppLanguage

/**
 * Admin Theme Control Center rendered inside AdminConsoleScreen.
 * Supports all 3 governance modes, Global Theme Lock (preserving user prefs),
 * Default & Featured Theme pickers, Allowed Themes allow-list,
 * Force Update All Users, Reset All to Default, and App Icon & Logo Manager.
 */
@Composable
internal fun AdminThemeControlContent(
    themeManager: ThemeStudioManager,
    language: AppLanguage,
    onActionMessage: (String) -> Unit,
    brandingManager: AppIconBrandingManager? = null,
    onPolicyChanged: () -> Unit = {}
) {
    val isBn = language == AppLanguage.BN
    val settings by themeManager.adminSettings.collectAsStateWithLifecycle()
    val toast = LocalSuccessToast.current
    var showForceConfirm by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    fun notify(msgEn: String, msgBn: String) {
        val msg = if (isBn) msgBn else msgEn
        onActionMessage(msg)
        onPolicyChanged()
        toast?.show(msg)
    }

    val fg = cardContentColor(settings.defaultTheme.cardStyle)
    val subFg = cardSecondaryContentColor(settings.defaultTheme.cardStyle)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_theme_control_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Active System-Control Banner
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (settings.lockGlobal || settings.mode == AdminThemeMode.FORCE_GLOBAL) {
                    MaterialTheme.colorScheme.errorContainer
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                }
            )
        ) {
            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (settings.lockGlobal) Icons.Default.Lock else Icons.Default.Shield,
                    contentDescription = null,
                    tint = if (settings.lockGlobal || settings.mode == AdminThemeMode.FORCE_GLOBAL) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    }
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = if (isBn) "সক্রিয় মোড: ${settings.mode.labelBn}" else "Active Policy: ${settings.mode.labelEn}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (settings.lockGlobal) {
                            if (isBn) "গ্লোবাল থিম লক চালু — ব্যবহারকারীদের ব্যক্তিগত পছন্দ নিরাপদে সংরক্ষিত।"
                            else "Global Lock ON — user personal themes remain preserved for unlock."
                        } else {
                            settings.mode.descEn
                        },
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }

        // 3-Mode Radio Cards
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isBn) "থিম নিয়ন্ত্রণ মোড (৩টি)" else "Theme Governance Mode",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                AdminThemeMode.entries.forEach { mode ->
                    val selected = settings.mode == mode
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                themeManager.setAdminMode(mode)
                                notify("Theme mode updated to ${mode.labelEn}", "থিম মোড আপডেট: ${mode.labelBn}")
                            }
                            .testTag("admin_theme_mode_${mode.id}"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surface
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = {
                                    themeManager.setAdminMode(mode)
                                    notify("Theme mode updated to ${mode.labelEn}", "থিম মোড আপডেট: ${mode.labelBn}")
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isBn) mode.labelBn else mode.labelEn,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = mode.descEn,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Global Theme Lock Switch + Default Global Card Style Preview
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBn) "গ্লোবাল থিম লক" else "Global Theme Lock",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isBn) "লক খুললে প্রত্যেকের আগের থিম ফিরে আসবে।" else "Preserves each user's personal theme automatically.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.lockGlobal,
                        onCheckedChange = {
                            themeManager.setGlobalThemeLock(it)
                            notify(
                                if (it) "Global Theme Lock enabled" else "Global Theme Lock disabled",
                                if (it) "গ্লোবাল থিম লক চালু হয়েছে" else "গ্লোবাল থিম লক বন্ধ হয়েছে"
                            )
                        },
                        modifier = Modifier.testTag("admin_global_lock_switch")
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                Text(
                    text = if (isBn) "ডিফল্ট গ্লোবাল কার্ড স্টাইল" else "Default Global Card Style",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                ThemedCardSurface(
                    style = settings.defaultTheme.cardStyle,
                    gradientPreset = settings.defaultTheme.gradientPreset,
                    cornerRadius = settings.defaultTheme.roundnessDp.dp,
                    elevation = 3.dp
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("GLOBAL DEFAULT", style = MaterialTheme.typography.labelSmall, color = subFg)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isBn) settings.defaultTheme.cardStyle.labelBn else settings.defaultTheme.cardStyle.labelEn,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = fg
                        )
                        Text(
                            text = "Featured: ${settings.featuredTheme.labelEn}",
                            style = MaterialTheme.typography.labelSmall,
                            color = subFg
                        )
                    }
                }

                // Default Card Style Selector
                Text(if (isBn) "ডিফল্ট থিম নির্বাচন করুন" else "Select Default Card Material", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CardMaterialStyle.entries.forEach { style ->
                        FilterChip(
                            selected = settings.defaultTheme.cardStyle == style,
                            onClick = {
                                themeManager.setAdminDefaultTheme(settings.defaultTheme.copy(cardStyle = style))
                                notify("Default theme set to ${style.labelEn}", "ডিফল্ট থিম: ${style.labelBn}")
                            },
                            label = { Text(if (isBn) style.labelBn else style.labelEn) }
                        )
                    }
                }

                // Featured Theme Picker
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Star, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isBn) "ফিচার্ড থিম (প্রথমে দেখাবে)" else "Featured Theme (Shown First)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CardMaterialStyle.entries.forEach { style ->
                        FilterChip(
                            selected = settings.featuredTheme == style,
                            onClick = {
                                themeManager.setFeaturedTheme(style)
                                notify("Featured theme set to ${style.labelEn}", "ফিচার্ড থিম: ${style.labelBn}")
                            },
                            label = { Text(if (isBn) style.labelBn else style.labelEn) }
                        )
                    }
                }
            }
        }

        // Allowed Themes Checkboxes (used in SELECTIVE_ACCESS mode)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isBn) "অনুমোদিত কার্ড থিম (${settings.availableThemes.size}/10)" else "Available Themes (${settings.availableThemes.size}/10)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                CardMaterialStyle.entries.forEach { style ->
                    val checked = style in settings.availableThemes
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                themeManager.toggleAvailableTheme(style)
                                onPolicyChanged()
                            }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isBn) style.labelBn else style.labelEn,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = style.taglineEn,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Checkbox(
                            checked = checked,
                            onCheckedChange = {
                                themeManager.toggleAvailableTheme(style)
                                onPolicyChanged()
                            },
                            modifier = Modifier.testTag("admin_allow_theme_${style.id}")
                        )
                    }
                }
            }
        }

        // Force Update All Users & Reset All Buttons
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = { showResetConfirm = true },
                modifier = Modifier.weight(1f).testTag("admin_theme_reset_all")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isBn) "সব রিসেট" else "Reset All")
            }
            Button(
                onClick = { showForceConfirm = true },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.weight(1f).testTag("admin_theme_force_update")
            ) {
                Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isBn) "সবাইকে আপডেট" else "Force Update")
            }
        }

        // Section 10: Admin Dynamic App Icon & Brand Logo Manager
        if (brandingManager != null) {
            AdminAppIconManagerSection(
                brandingManager = brandingManager,
                language = language,
                onActionMessage = onActionMessage
            )
        }
    }

    if (showForceConfirm) {
        AlertDialog(
            onDismissRequest = { showForceConfirm = false },
            title = { Text(if (isBn) "সব ব্যবহারকারীর থিম আপডেট করবেন?" else "Force Update All Users?") },
            text = {
                Text(
                    if (isBn) {
                        "সব ব্যবহারকারী তাৎক্ষণিকভাবে গ্লোবাল ডিফল্ট থিম দেখবেন। তাদের ব্যক্তিগত পছন্দ নিরাপদে সংরক্ষিত থাকবে।"
                    } else {
                        "Switches mode to Force Global Theme and enables Global Lock. Users' previous personal themes remain safely preserved."
                    }
                )
            },
            confirmButton = {
                Button(onClick = {
                    themeManager.forceUpdateAllUsers()
                    showForceConfirm = false
                    notify(
                        "Forced global theme pushed to all users",
                        "সবাইকে গ্লোবাল থিম পাঠানো হয়েছে"
                    )
                }) { Text(if (isBn) "নিশ্চিত করুন" else "Confirm") }
            },
            dismissButton = {
                TextButton(onClick = { showForceConfirm = false }) { Text(if (isBn) "বাতিল" else "Cancel") }
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(if (isBn) "সব থিম ডিফল্টে রিসেট করবেন?" else "Reset All Themes to Default?") },
            text = {
                Text(
                    if (isBn) {
                        "অ্যাডমিন নীতি এবং বর্তমান ডিভাইসের থিম পরিষ্কার Emerald ডিফল্টে ফিরে যাবে। কোনো আর্থিক ডেটা প্রভাবিত হবে না।"
                    } else {
                        "Resets Admin theme policies and local overrides back to the clean Emerald default. Zero financial data is affected."
                    }
                )
            },
            confirmButton = {
                Button(onClick = {
                    themeManager.resetAllToDefault()
                    showResetConfirm = false
                    notify(
                        "All theme settings reset to default",
                        "সব থিম ডিফল্টে রিসেট হয়েছে"
                    )
                }) { Text(if (isBn) "রিসেট করুন" else "Reset") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text(if (isBn) "বাতিল" else "Cancel") }
            }
        )
    }
}
