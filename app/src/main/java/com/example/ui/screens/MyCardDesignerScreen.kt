package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Account
import com.example.ui.components.LocalSuccessToast
import com.example.ui.components.ThemedCardSurface
import com.example.ui.components.cardContentColor
import com.example.ui.components.cardSecondaryContentColor
import com.example.ui.theme.AdminThemeMode
import com.example.ui.theme.CardMaterialStyle
import com.example.ui.theme.DynamicThemeResolver
import com.example.ui.theme.ThemeStudioManager
import com.example.util.AppLanguage
import com.example.util.CurrencyFormatter

/**
 * Per-Account Card Branding screen ("My Card Designer").
 * Assigns a distinct tactile material per wallet/bank/MFS without touching balances or transactions.
 */
@Composable
fun MyCardDesignerScreen(
    accounts: List<Account>,
    accountBalances: Map<Long, Double>,
    hideBalances: Boolean,
    themeManager: ThemeStudioManager,
    language: AppLanguage,
    onCardStyleSaved: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isBn = language == AppLanguage.BN
    val toast = LocalSuccessToast.current
    val adminSettings by themeManager.adminSettings.collectAsStateWithLifecycle()
    val userPrefs by themeManager.userPrefs.collectAsStateWithLifecycle()
    val isLocked = adminSettings.lockGlobal || adminSettings.mode == AdminThemeMode.FORCE_GLOBAL

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("my_card_designer_screen"),
        contentPadding = PaddingValues(top = 12.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isLocked) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surface
                ),
                border = if (isLocked) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isLocked) Icons.Default.Lock else Icons.Default.CreditCard,
                        contentDescription = null,
                        tint = if (isLocked) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (isBn) "প্রতিটি অ্যাকাউন্টের আলাদা কার্ড ডিজাইন" else "Per-Account Card Branding",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isLocked) {
                                if (isBn) "গ্লোবাল লক চালু থাকা অবস্থায় ব্যক্তিগত কার্ড স্টাইল সংরক্ষিত থাকবে।"
                                else "Global Lock active: your custom card assignments stay saved until unlocked."
                            } else {
                                if (isBn) "প্রতিটি ব্যাংক, bKash, Nagad বা ক্যাশ ওয়ালেটে আলাদা স্টাইল দিন।"
                                else "Give each Bank, MFS, or Cash wallet its own distinctive material."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isLocked) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (accounts.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CreditCard,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (isBn) "কোনো ওয়ালেট পাওয়া যায়নি। প্রথমে একটি ওয়ালেট যোগ করুন।" else "No wallets yet. Add a wallet first to customize its card.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(accounts.filter { !it.isArchived }, key = { "designer-${it.id}" }) { account ->
                val resolved = DynamicThemeResolver.resolveTheme(
                    adminSettings = adminSettings,
                    userPrefs = userPrefs,
                    accountId = account.id
                )
                val assigned = userPrefs.accountCardStyles[account.id]
                val style = resolved.effectiveCardStyle
                val fg = cardContentColor(style)
                val subFg = cardSecondaryContentColor(style)
                val parsedTint = runCatching { Color(android.graphics.Color.parseColor(account.colorHex)) }.getOrNull()
                val balance = accountBalances[account.id] ?: 0.0

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemedCardSurface(
                        style = style,
                        gradientPreset = resolved.config.gradientPreset,
                        cornerRadius = resolved.config.roundnessDp.dp,
                        elevation = resolved.config.shadowDp.dp,
                        customTint = if (style == CardMaterialStyle.GRADIENT) parsedTint else null
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = if (isBn) account.nameBn.ifBlank { account.name } else account.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = fg
                                    )
                                    Text(
                                        text = if (account.last4Digits.isNotBlank()) "**** ${account.last4Digits.filter { it.isDigit() }.takeLast(4)}" else account.type.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = subFg
                                    )
                                }
                                Surface(
                                    color = fg.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = if (isBn) style.labelBn else style.labelEn,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = fg,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (hideBalances) "৳ •••••" else CurrencyFormatter.format(balance, isBn),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = fg
                            )
                        }
                    }

                    // Per-Account Style Picker Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = assigned == null,
                            onClick = {
                                if (!isLocked) {
                                    themeManager.setAccountCardStyle(account.id, null)
                                    onCardStyleSaved()
                                    toast?.show(if (isBn) "গ্লোবাল স্টাইল সেট হয়েছে" else "Card reset to global style")
                                }
                            },
                            label = { Text(if (isBn) "গ্লোবাল ব্যবহার" else "Use Global") },
                            modifier = Modifier.testTag("card_designer_${account.id}_global")
                        )
                        CardMaterialStyle.entries.forEach { candidate ->
                            val allowed = DynamicThemeResolver.isStyleSelectable(candidate, adminSettings)
                            FilterChip(
                                selected = assigned == candidate,
                                enabled = !isLocked && allowed,
                                onClick = {
                                    themeManager.setAccountCardStyle(account.id, candidate)
                                    onCardStyleSaved()
                                    toast?.show(
                                        if (isBn) "সফলভাবে সেভ হয়েছে" else "${candidate.labelEn} applied"
                                    )
                                },
                                label = { Text(if (isBn) candidate.labelBn else candidate.labelEn) },
                                leadingIcon = if (!allowed) {
                                    { Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                } else null,
                                modifier = Modifier.testTag("card_designer_${account.id}_${candidate.id}")
                            )
                        }
                    }
                }
            }
        }
    }
}
