package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Account
import com.example.ui.components.IconHelper
import com.example.ui.components.LocalSuccessToast
import com.example.ui.components.WalletHierarchyHelper
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.util.AppLanguage
import com.example.util.CurrencyFormatter
import com.example.util.Strings

/**
 * Dedicated Settings sub-screen for full wallet lifecycle management:
 * Add, Edit, Archive, Restore, and Permanent Delete with linked-record warning.
 */
@Composable
fun ManageWalletsScreen(
    accounts: List<Account>,
    archivedAccounts: List<Account>,
    accountBalances: Map<Long, Double>,
    language: AppLanguage,
    onAddWalletClick: () -> Unit,
    onEditWalletClick: (Account) -> Unit,
    onArchiveWallet: (Account) -> Unit,
    onRestoreWallet: (Account, (Result<Unit>) -> Unit) -> Unit,
    onDeleteWallet: (Account) -> Unit,
    countLinkedRecords: suspend (Long) -> Int,
    modifier: Modifier = Modifier
) {
    val isBn = language == AppLanguage.BN
    val toast = LocalSuccessToast.current

    var showArchived by remember { mutableStateOf(false) }
    var walletToDelete by remember { mutableStateOf<Account?>(null) }
    var linkedRecordCount by remember { mutableStateOf<Int?>(null) }
    var walletToArchive by remember { mutableStateOf<Account?>(null) }

    LaunchedEffect(walletToDelete?.id) {
        val target = walletToDelete
        if (target != null) {
            linkedRecordCount = null
            linkedRecordCount = countLinkedRecords(target.id)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("manage_wallets_screen"),
        contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Summary + Add Wallet CTA
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isBn) "ওয়ালেট ব্যবস্থাপনা" else "Manage Wallets",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isBn) {
                                    "সক্রিয়: ${CurrencyFormatter.toBengaliDigits(accounts.size.toString())} • আর্কাইভ: ${CurrencyFormatter.toBengaliDigits(archivedAccounts.size.toString())}"
                                } else {
                                    "Active: ${accounts.size} • Archived: ${archivedAccounts.size}"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountBalanceWallet,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Button(
                        onClick = onAddWalletClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("manage_wallets_add_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isBn) "নতুন ওয়ালেট যোগ করুন" else "Add New Wallet",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Active Wallets Section
        item {
            Text(
                text = if (isBn) "সক্রিয় ওয়ালেটসমূহ" else "Active Wallets",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        if (accounts.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = if (isBn) {
                            "কোনো সক্রিয় ওয়ালেট নেই। উপরে 'নতুন ওয়ালেট যোগ করুন' বাটনে চাপুন।"
                        } else {
                            "No active wallets yet. Tap Add New Wallet above to create one."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(accounts, key = { it.id }) { wallet ->
                ManageWalletRow(
                    wallet = wallet,
                    balance = accountBalances[wallet.id] ?: 0.0,
                    isBn = isBn,
                    onEdit = { onEditWalletClick(wallet) },
                    onArchive = { walletToArchive = wallet },
                    onDelete = { walletToDelete = wallet }
                )
            }
        }

        // Archived Wallets Collapsible Section
        if (archivedAccounts.isNotEmpty()) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showArchived = !showArchived }
                        .testTag("manage_wallets_archived_toggle"),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isBn) {
                                "আর্কাইভ করা ওয়ালেট (${CurrencyFormatter.toBengaliDigits(archivedAccounts.size.toString())})"
                            } else {
                                "Archived Wallets (${archivedAccounts.size})"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = if (showArchived) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (showArchived) "Collapse" else "Expand"
                        )
                    }
                }
            }

            item {
                AnimatedVisibility(
                    visible = showArchived,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        archivedAccounts.forEach { archived ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("archived_wallet_${archived.id}"),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isBn) archived.nameBn else archived.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val catLabel = WalletHierarchyHelper.categoryLabel(
                                            WalletHierarchyHelper.classifyCategory(archived),
                                            isBn
                                        )
                                        Text(
                                            text = "$catLabel • ${if (isBn) "আর্কাইভ করা" else "Archived"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    TextButton(
                                        onClick = {
                                            onRestoreWallet(archived) { res ->
                                                if (res.isSuccess) {
                                                    toast?.show(
                                                        if (isBn) "${archived.nameBn} পুনরুদ্ধার হয়েছে" else "${archived.name} restored"
                                                    )
                                                } else {
                                                    toast?.show(
                                                        res.exceptionOrNull()?.message
                                                            ?: if (isBn) "আরেকটি সক্রিয় ক্যাশ ওয়ালেট ইতিমধ্যেই আছে।" else "Another active Cash wallet already exists."
                                                    )
                                                }
                                            }
                                        },
                                        modifier = Modifier.testTag("restore_wallet_${archived.id}")
                                    ) {
                                        Icon(Icons.Default.Restore, contentDescription = null, tint = IncomeGreen, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (isBn) "ফিরিয়ে আনুন" else "Restore", color = IncomeGreen, fontWeight = FontWeight.SemiBold)
                                    }
                                    IconButton(
                                        onClick = { walletToDelete = archived },
                                        modifier = Modifier.testTag("delete_archived_wallet_${archived.id}")
                                    ) {
                                        Icon(
                                            Icons.Default.DeleteForever,
                                            contentDescription = if (isBn) "স্থায়ীভাবে মুছুন" else "Delete permanently",
                                            tint = ExpenseRed,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Archive Confirmation Dialog
    walletToArchive?.let { target ->
        AlertDialog(
            onDismissRequest = { walletToArchive = null },
            title = { Text(if (isBn) "ওয়ালেট আর্কাইভ করবেন?" else "Archive Wallet?") },
            text = {
                Text(
                    if (isBn) {
                        "'${target.nameBn}' ড্যাশবোর্ড ও ওয়ালেট তালিকা থেকে লুকানো হবে, তবে পুরোনো সব লেনদেন ও রিপোর্ট অক্ষত থাকবে। যেকোনো সময় ফিরিয়ে আনতে পারবেন।"
                    } else {
                        "'${target.name}' will be hidden from active balances, while keeping all past transactions and reports intact. You can restore it anytime."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onArchiveWallet(target)
                        walletToArchive = null
                        toast?.show(if (isBn) "${target.nameBn} আর্কাইভ হয়েছে" else "${target.name} archived")
                    },
                    modifier = Modifier.testTag("confirm_archive_wallet_button")
                ) {
                    Text(if (isBn) "আর্কাইভ" else "Archive")
                }
            },
            dismissButton = {
                TextButton(onClick = { walletToArchive = null }) {
                    Text(Strings.cancel(language))
                }
            }
        )
    }

    // Delete Warning Dialog (offers BOTH Archive AND Permanent Delete)
    walletToDelete?.let { target ->
        val count = linkedRecordCount
        AlertDialog(
            onDismissRequest = { walletToDelete = null },
            icon = {
                Icon(Icons.Default.Warning, contentDescription = null, tint = ExpenseRed)
            },
            title = {
                Text(if (isBn) "ওয়ালেট মুছে ফেলবেন?" else "Remove Wallet?")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (count == null) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Text(if (isBn) "যুক্ত লেনদেন গণনা করা হচ্ছে..." else "Checking linked records...")
                        }
                    } else {
                        Text(
                            if (isBn) {
                                "'${target.nameBn}'-এর সাথে $count টি লেনদেন/ঋণের রেকর্ড যুক্ত আছে।"
                            } else {
                                "'${target.name}' has $count linked transaction/loan record(s)."
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            if (isBn) {
                                "স্থায়ীভাবে মুছলে এই ওয়ালেটটি ফিরিয়ে আনা যাবে না। ইতিহাস ঠিক রাখতে চাইলে 'আর্কাইভ করুন' বেছে নিন।"
                            } else {
                                "Permanent deletion cannot be undone. Choose Archive to hide the wallet safely while keeping history and reports accurate."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!target.isArchived) {
                        OutlinedButton(
                            onClick = {
                                onArchiveWallet(target)
                                walletToDelete = null
                                toast?.show(if (isBn) "${target.nameBn} আর্কাইভ হয়েছে" else "${target.name} archived safely")
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("delete_dialog_archive_instead")
                        ) {
                            Icon(Icons.Default.Archive, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isBn) "আর্কাইভ করুন (প্রস্তাবিত)" else "Archive Instead (Recommended)")
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteWallet(target)
                        walletToDelete = null
                        toast?.show(if (isBn) "${target.nameBn} মুছে ফেলা হয়েছে" else "${target.name} deleted")
                    },
                    enabled = count != null,
                    colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed),
                    modifier = Modifier.testTag("confirm_delete_wallet_permanent")
                ) {
                    Text(if (isBn) "স্থায়ীভাবে মুছুন" else "Delete Permanently")
                }
            },
            dismissButton = {
                TextButton(onClick = { walletToDelete = null }) {
                    Text(Strings.cancel(language))
                }
            }
        )
    }
}

@Composable
private fun ManageWalletRow(
    wallet: Account,
    balance: Double,
    isBn: Boolean,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit
) {
    val accentColor = try {
        Color(android.graphics.Color.parseColor(wallet.colorHex))
    } catch (_: Exception) {
        MaterialTheme.colorScheme.primary
    }
    val categoryLabel = WalletHierarchyHelper.categoryLabel(
        WalletHierarchyHelper.classifyCategory(wallet),
        isBn
    )
    val masked = WalletHierarchyHelper.maskAccountNumber(wallet.last4Digits)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("manage_wallet_row_${wallet.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = IconHelper.getIcon(wallet.iconName),
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isBn) wallet.nameBn else wallet.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append(categoryLabel)
                        if (masked.isNotEmpty()) append(" • $masked")
                        append(" • ")
                        append(CurrencyFormatter.formatCompact(balance, isBn))
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("manage_wallet_edit_${wallet.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = if (isBn) "সম্পাদনা" else "Edit wallet",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = onArchive,
                modifier = Modifier.testTag("manage_wallet_archive_${wallet.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.Archive,
                    contentDescription = if (isBn) "আর্কাইভ" else "Archive wallet",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("manage_wallet_delete_${wallet.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteForever,
                    contentDescription = if (isBn) "মুছে ফেলুন" else "Delete wallet",
                    tint = ExpenseRed,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
