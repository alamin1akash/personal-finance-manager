package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.ui.theme.ExpenseRed
import com.example.util.AppLanguage
import com.example.util.CurrencyFormatter

@Composable
fun AccountItemCard(
    account: Account,
    balance: Double,
    language: AppLanguage,
    onClick: () -> Unit = {},
    onEditClick: (() -> Unit)? = null,
    hideBalance: Boolean = false,
    subtitleOverride: String? = null,
    modifier: Modifier = Modifier
) {
    val isBn = language == AppLanguage.BN
    val accountColor = try {
        Color(android.graphics.Color.parseColor(account.colorHex))
    } catch (_: Exception) {
        MaterialTheme.colorScheme.primary
    }
    val masked = WalletHierarchyHelper.maskAccountNumber(account.last4Digits)
    val defaultTypeLabel = when (account.type) {
        AccountType.CASH -> if (isBn) "ক্যাশ ওয়ালেট" else "Cash Wallet"
        AccountType.BANK -> if (isBn) "ব্যাংক হিসাব" else "Bank Account"
        AccountType.BKASH -> "bKash"
        AccountType.NAGAD -> "Nagad"
        AccountType.OTHER -> if (isBn) "ক্রিপ্টো ওয়ালেট" else "Crypto Wallet"
    }
    val subtitle = when {
        subtitleOverride != null && subtitleOverride == masked -> masked
        subtitleOverride != null -> buildString {
            append(subtitleOverride)
            if (masked.isNotEmpty()) {
                append(" • ")
                append(masked)
            }
        }
        else -> buildString {
            append(defaultTypeLabel)
            if (masked.isNotEmpty()) {
                append(" • ")
                append(masked)
            }
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = if (onEditClick != null) 4.dp else 14.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(accountColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = IconHelper.getIcon(account.iconName),
                        contentDescription = null,
                        tint = accountColor,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isBn) account.nameBn else account.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (hideBalance) "৳ ••••" else CurrencyFormatter.format(balance, isBn),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (balance >= 0) MaterialTheme.colorScheme.onSurface else ExpenseRed,
                    maxLines = 1
                )

                if (onEditClick != null) {
                    IconButton(onClick = onEditClick) {
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "View Statement",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AccountCompactPill(
    account: Account,
    balance: Double,
    language: AppLanguage,
    onClick: () -> Unit = {},
    hideBalance: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isBn = language == AppLanguage.BN
    val accountColor = try {
        Color(android.graphics.Color.parseColor(account.colorHex))
    } catch (_: Exception) {
        MaterialTheme.colorScheme.primary
    }
    val masked = WalletHierarchyHelper.maskAccountNumber(account.last4Digits)

    Card(
        modifier = modifier
            .width(156.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(accountColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = IconHelper.getIcon(account.iconName),
                        contentDescription = null,
                        tint = accountColor,
                        modifier = Modifier.size(18.dp)
                    )
                }

                val categoryTag = when (WalletHierarchyHelper.classifyCategory(account)) {
                    WalletCategory.CASH -> "CASH"
                    WalletCategory.BANK -> "BANK"
                    WalletCategory.MFS -> "MFS"
                    WalletCategory.CRYPTO -> "CRYPTO"
                }
                Text(
                    text = categoryTag,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = if (isBn) account.nameBn else account.name,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (masked.isNotEmpty()) {
                Text(
                    text = masked,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            } else {
                Spacer(modifier = Modifier.height(2.dp))
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = if (hideBalance) "৳ ••••" else CurrencyFormatter.formatCompact(balance, isBn),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
