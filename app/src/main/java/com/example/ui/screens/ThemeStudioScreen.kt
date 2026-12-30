package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.LocalSuccessToast
import com.example.ui.components.ThemedCardSurface
import com.example.ui.components.cardContentColor
import com.example.ui.components.cardSecondaryContentColor
import com.example.ui.theme.CardGradientPreset
import com.example.ui.theme.CardMaterialStyle
import com.example.ui.theme.DynamicThemeResolver
import com.example.ui.theme.ThemeAccent
import com.example.ui.theme.ThemeBackgroundStyle
import com.example.ui.theme.ThemeStudioManager
import com.example.util.AppLanguage
import com.example.util.AppThemeMode
import com.example.util.CurrencyFormatter

@Composable
fun ThemeStudioScreen(
    themeManager: ThemeStudioManager,
    totalBalance: Double,
    language: AppLanguage,
    onApplyAppMode: (AppThemeMode) -> Unit,
    onOpenCardDesigner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isBn = language == AppLanguage.BN
    val toast = LocalSuccessToast.current
    val adminSettings by themeManager.adminSettings.collectAsStateWithLifecycle()
    val userPrefs by themeManager.userPrefs.collectAsStateWithLifecycle()
    val isLockedByAdmin = adminSettings.lockGlobal ||
        adminSettings.mode == com.example.ui.theme.AdminThemeMode.FORCE_GLOBAL

    var draft by remember(userPrefs.personalTheme, adminSettings.defaultTheme) {
        mutableStateOf(userPrefs.personalTheme ?: adminSettings.defaultTheme)
    }
    var livePreview by remember { mutableStateOf(true) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }

    // Push live preview into root FinanceManagerTheme while toggle is ON; clear on exit
    DisposableEffect(draft, livePreview) {
        if (livePreview && !isLockedByAdmin) {
            themeManager.setPreviewOverride(draft)
        } else {
            themeManager.setPreviewOverride(null)
        }
        onDispose {
            themeManager.setPreviewOverride(null)
        }
    }

    // Order card styles with Featured theme first
    val orderedStyles = remember(adminSettings.featuredTheme) {
        val list = CardMaterialStyle.entries.toMutableList()
        list.remove(adminSettings.featuredTheme)
        listOf(adminSettings.featuredTheme) + list
    }

    val effectivePreviewStyle = if (isLockedByAdmin) adminSettings.defaultTheme.cardStyle else draft.cardStyle
    val effectivePreviewGradient = if (isLockedByAdmin) adminSettings.defaultTheme.gradientPreset else draft.gradientPreset
    val fg = cardContentColor(effectivePreviewStyle)
    val subFg = cardSecondaryContentColor(effectivePreviewStyle)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("theme_studio_screen"),
        contentPadding = PaddingValues(top = 12.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Admin Lock Banner
        if (isLockedByAdmin) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("theme_locked_banner"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (isBn) "অ্যাডমিন গ্লোবাল থিম লক চালু" else "Global Theme Lock Active",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = if (isBn) {
                                    "আপনার ব্যক্তিগত থিম নিরাপদে সংরক্ষিত আছে এবং লক খুললে ফিরে আসবে।"
                                } else {
                                    "Your personal theme is safely preserved and will restore when Admin unlocks."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
        }

        // Live Preview Toggle + Interactive Mini Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Visibility, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = if (isBn) "লাইভ প্রিভিউ" else "Live Preview",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isBn) "সাথে সাথে অ্যাপে পরিবর্তন দেখুন" else "Preview changes instantly across the app",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = livePreview,
                            onCheckedChange = { livePreview = it },
                            enabled = !isLockedByAdmin,
                            modifier = Modifier.testTag("theme_live_preview_switch")
                        )
                    }

                    // Mini Card Preview
                    ThemedCardSurface(
                        style = effectivePreviewStyle,
                        gradientPreset = effectivePreviewGradient,
                        cornerRadius = draft.roundnessDp.dp,
                        elevation = draft.shadowDp.dp
                    ) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isBn) "মাই ফাইন্যান্স কার্ড" else "My Finance Card",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = subFg
                                )
                                Surface(
                                    color = fg.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = if (isBn) effectivePreviewStyle.labelBn else effectivePreviewStyle.labelEn,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = fg,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = CurrencyFormatter.format(totalBalance, isBn),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = fg
                            )
                            Text(
                                text = if (isBn) "সর্বোচ্চ গোপনীয়তা • ব্যালেন্সে কোনো প্রভাব নেই" else "Zero data impact • Pure visual styling",
                                style = MaterialTheme.typography.labelSmall,
                                color = subFg
                            )
                        }
                    }
                }
            }
        }

        // Shortcut to My Card Designer
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenCardDesigner)
                    .testTag("open_my_card_designer"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.CreditCard, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (isBn) "মাই কার্ড ডিজাইনার" else "My Card Designer",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = if (isBn) "প্রতিটি ব্যাংক ও MFS অ্যাকাউন্টের জন্য আলাদা কার্ড" else "Assign a unique card material to each wallet",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        }

        // Card Materials 2-Column Grid (10 tactile materials, featured first)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isBn) "কার্ড ম্যাটেরিয়াল (১০টি স্টাইল)" else "Card Materials (10 Styles)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                orderedStyles.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { style ->
                            val isAllowed = DynamicThemeResolver.isStyleSelectable(style, adminSettings)
                            val isSelected = draft.cardStyle == style
                            val isFeatured = style == adminSettings.featuredTheme
                            CardMaterialSwatchTile(
                                style = style,
                                gradientPreset = draft.gradientPreset,
                                selected = isSelected,
                                locked = !isAllowed,
                                featured = isFeatured,
                                isBn = isBn,
                                onClick = {
                                    if (isAllowed) {
                                        draft = draft.copy(cardStyle = style)
                                        feedbackMessage = null
                                    } else {
                                        feedbackMessage = if (isBn) {
                                            "এই স্টাইলটি অ্যাডমিন দ্বারা লক করা আছে।"
                                        } else {
                                            "${style.labelEn} is restricted by Admin theme policy."
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Gradient Presets (when Gradient is selected)
        if (draft.cardStyle == CardMaterialStyle.GRADIENT) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isBn) "গ্রেডিয়েন্ট প্রিসেট" else "Gradient Presets",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CardGradientPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = draft.gradientPreset == preset,
                                onClick = { if (!isLockedByAdmin) draft = draft.copy(gradientPreset = preset) },
                                label = { Text(preset.labelEn) },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(preset.colors[1])
                                    )
                                },
                                modifier = Modifier.testTag("gradient_preset_${preset.id}")
                            )
                        }
                    }
                }
            }
        }

        // Tier 1 Controls: App Mode, Accent Color, Background Style, Sliders
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isBn) "অ্যাপ থিম ও অ্যাকসেন্ট" else "App Theme & Accent",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Light / Dark / System Segmented Row
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            AppThemeMode.LIGHT to (if (isBn) "লাইট" else "Light"),
                            AppThemeMode.DARK to (if (isBn) "ডার্ক" else "Dark"),
                            AppThemeMode.SYSTEM to (if (isBn) "সিস্টেম" else "System")
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = draft.appMode == mode,
                                onClick = { if (!isLockedByAdmin) draft = draft.copy(appMode = mode) },
                                label = { Text(label) },
                                modifier = Modifier.weight(1f).testTag("studio_mode_${mode.name.lowercase()}")
                            )
                        }
                    }

                    // Accent Color Dots
                    Text(
                        text = if (isBn) "অ্যাকসেন্ট রঙ" else "Accent Color",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ThemeAccent.entries.forEach { accent ->
                            val selected = draft.accent == accent
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(accent.brightLight)
                                    .border(
                                        width = if (selected) 3.dp else 0.dp,
                                        color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable(enabled = !isLockedByAdmin) { draft = draft.copy(accent = accent) }
                                    .testTag("studio_accent_${accent.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(Icons.Default.Check, contentDescription = accent.labelEn, tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }

                    // Background Style
                    Text(
                        text = if (isBn) "ব্যাকগ্রাউন্ড স্টাইল" else "Background Style",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeBackgroundStyle.entries.forEach { bg ->
                            FilterChip(
                                selected = draft.backgroundStyle == bg,
                                onClick = { if (!isLockedByAdmin) draft = draft.copy(backgroundStyle = bg) },
                                label = { Text(if (isBn) bg.labelBn else bg.labelEn) }
                            )
                        }
                    }

                    // Sliders: Roundness, Shadow Depth, Font Scale
                    StudioSliderRow(
                        label = if (isBn) "কার্ডের গোলাকার ভাব" else "Card Roundness",
                        valueText = "${draft.roundnessDp.toInt()} dp",
                        value = draft.roundnessDp,
                        range = 10f..32f,
                        enabled = !isLockedByAdmin,
                        onValueChange = { draft = draft.copy(roundnessDp = it) }
                    )
                    StudioSliderRow(
                        label = if (isBn) "শ্যাডো / গভীরতা" else "Shadow Depth",
                        valueText = "${draft.shadowDp.toInt()} dp",
                        value = draft.shadowDp,
                        range = 0f..12f,
                        enabled = !isLockedByAdmin,
                        onValueChange = { draft = draft.copy(shadowDp = it) }
                    )
                    StudioSliderRow(
                        label = if (isBn) "ফন্ট সাইজ" else "Font Size Scale",
                        valueText = "${(draft.fontScale * 100).toInt()}%",
                        value = draft.fontScale,
                        range = 0.9f..1.18f,
                        enabled = !isLockedByAdmin,
                        onValueChange = { draft = draft.copy(fontScale = it) }
                    )
                }
            }
        }

        if (!feedbackMessage.isNullOrBlank()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = feedbackMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        // Apply & Reset Buttons
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        themeManager.resetUserThemeToDefault()
                        draft = adminSettings.defaultTheme
                        onApplyAppMode(adminSettings.defaultTheme.appMode)
                        val msg = if (isBn) "ডিফল্ট থিমে ফিরে গেছে" else "Reset to default theme"
                        feedbackMessage = msg
                        toast?.show(msg)
                    },
                    enabled = !isLockedByAdmin,
                    modifier = Modifier.weight(1f).testTag("theme_studio_reset")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isBn) "রিসেট" else "Reset")
                }
                Button(
                    onClick = {
                        val applied = themeManager.applyUserTheme(draft)
                        if (applied) {
                            onApplyAppMode(draft.appMode)
                            val msg = if (isBn) "সফলভাবে সেভ হয়েছে" else "Theme applied"
                            feedbackMessage = if (isBn) "থিম সংরক্ষিত ও প্রয়োগ হয়েছে!" else "Theme applied & saved across sessions!"
                            toast?.show(msg)
                        } else {
                            val err = if (isBn) "গ্লোবাল লক চালু আছে" else "Blocked by Admin theme lock"
                            feedbackMessage = err
                            toast?.show(err, isError = true)
                        }
                    },
                    enabled = !isLockedByAdmin,
                    modifier = Modifier.weight(1f).testTag("theme_studio_apply")
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isBn) "থিম প্রয়োগ করুন" else "Apply Theme")
                }
            }
        }
    }
}

@Composable
private fun CardMaterialSwatchTile(
    style: CardMaterialStyle,
    gradientPreset: CardGradientPreset,
    selected: Boolean,
    locked: Boolean,
    featured: Boolean,
    isBn: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fg = cardContentColor(style)
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("card_style_${style.id}"),
        shape = RoundedCornerShape(16.dp),
        border = if (selected) BorderStroke(2.5.dp, MaterialTheme.colorScheme.primary) else null,
        color = Color.Transparent
    ) {
        ThemedCardSurface(
            style = style,
            gradientPreset = gradientPreset,
            cornerRadius = 15.dp,
            elevation = if (selected) 5.dp else 1.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .padding(11.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (featured) {
                        Surface(
                            color = Color(0xFFFDE047),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Star, contentDescription = "Featured", tint = Color(0xFF422006), modifier = Modifier.size(10.dp))
                                Spacer(modifier = Modifier.width(2.dp))
                                Text("TOP", fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF422006))
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }
                    when {
                        locked -> Icon(Icons.Default.Lock, contentDescription = "Locked", tint = fg, modifier = Modifier.size(16.dp))
                        selected -> Icon(Icons.Default.Check, contentDescription = "Selected", tint = fg, modifier = Modifier.size(18.dp))
                    }
                }
                Column {
                    Text(
                        text = if (isBn) style.labelBn else style.labelEn,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = style.taglineEn,
                        fontSize = 10.sp,
                        color = fg.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            enabled = enabled
        )
    }
}
