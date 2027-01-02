package com.example.ui.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.Account
import com.example.data.model.FamilyInvitation
import com.example.data.model.FamilyMember
import com.example.data.model.FamilyRole
import com.example.data.model.MoneyRequest
import com.example.data.model.SyncOutboxItem
import com.example.data.model.WalletGranularPermission
import com.example.data.repository.ConflictResolution
import com.example.domain.Money
import com.example.ui.components.QrCodeView
import com.example.util.AppLanguage
import com.example.util.CurrencyFormatter

@Composable
fun CreateFamilyDialog(
    language: AppLanguage,
    onDismiss: () -> Unit,
    onConfirm: (familyName: String, ownerName: String) -> Unit
) {
    val isBn = language == AppLanguage.BN
    var familyName by remember { mutableStateOf("") }
    var ownerName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isBn) "নতুন পরিবার তৈরি করুন" else "Create Family") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = familyName,
                    onValueChange = { familyName = it },
                    label = { Text(if (isBn) "পরিবারের নাম" else "Family Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("create_family_name_input")
                )
                OutlinedTextField(
                    value = ownerName,
                    onValueChange = { ownerName = it },
                    label = { Text(if (isBn) "আপনার নাম (Owner)" else "Your Display Name (Owner)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("create_family_owner_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(familyName.trim(), ownerName.trim().ifBlank { "Owner" }) },
                enabled = familyName.trim().isNotEmpty(),
                modifier = Modifier.testTag("create_family_confirm_button")
            ) {
                Text(if (isBn) "তৈরি করুন" else "Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isBn) "বাতিল" else "Cancel") }
        }
    )
}

@Composable
fun InviteQrDialog(
    invitation: FamilyInvitation,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onRevoke: (() -> Unit)? = null
) {
    val isBn = language == AppLanguage.BN
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isBn) "আমন্ত্রণ কোড ও QR" else "Invite Code & QR") },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                QrCodeView(
                    content = invitation.qrPayload,
                    contentDescription = "Family invite QR code",
                    size = 190.dp
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = invitation.code,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isBn) {
                        "রোল: ${invitation.role.name} • একবার ব্যবহারযোগ্য"
                    } else {
                        "Role: ${invitation.role.name} • ${if (invitation.singleUse) "Single-use" else "Multi-use"}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text(if (isBn) "সম্পন্ন" else "Done") }
        },
        dismissButton = {
            if (onRevoke != null) {
                TextButton(onClick = {
                    onRevoke()
                    onDismiss()
                }) { Text(if (isBn) "বাতিল করুন" else "Revoke") }
            }
        }
    )
}

@Composable
fun AcceptInviteDialog(
    language: AppLanguage,
    onDismiss: () -> Unit,
    onJoin: (codeOrQr: String, displayName: String) -> Unit
) {
    val isBn = language == AppLanguage.BN
    var code by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isBn) "পরিবারে যোগ দিন" else "Join Family") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text(if (isBn) "আমন্ত্রণ কোড বা QR লিংক" else "Invite Code or QR Link") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("join_invite_code_input")
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(if (isBn) "আপনার নাম" else "Your Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("join_member_name_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onJoin(code.trim(), name.trim().ifBlank { "Member" }) },
                enabled = code.trim().length >= 6,
                modifier = Modifier.testTag("join_family_confirm_button")
            ) {
                Text(if (isBn) "যোগ দিন" else "Join")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isBn) "বাতিল" else "Cancel") }
        }
    )
}

@Composable
fun WalletPermissionEditorDialog(
    account: Account,
    member: FamilyMember,
    initial: WalletGranularPermission?,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (WalletGranularPermission) -> Unit
) {
    val isBn = language == AppLanguage.BN
    var viewBalance by remember { mutableStateOf(initial?.viewBalance ?: false) }
    var viewTransactions by remember { mutableStateOf(initial?.viewTransactions ?: false) }
    var addTransactions by remember { mutableStateOf(initial?.addTransactions ?: false) }
    var editTransactions by remember { mutableStateOf(initial?.editTransactions ?: false) }
    var approveTransactions by remember { mutableStateOf(initial?.approveTransactions ?: false) }
    var spend by remember { mutableStateOf(initial?.spend ?: false) }
    var transfer by remember { mutableStateOf(initial?.transfer ?: false) }
    var manageSharing by remember { mutableStateOf(initial?.manageSharing ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (isBn) "${account.name} — ${member.displayName}" else "${account.name} — ${member.displayName}")
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (isBn) {
                        "প্রতিটি অনুমতি স্বাধীনভাবে কাজ করে।"
                    } else {
                        "All 8 flags are strictly independent (e.g., View ≠ Spend)."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                PermissionToggleRow(if (isBn) "ব্যালেন্স দেখুন" else "View Balance", viewBalance) { viewBalance = it }
                PermissionToggleRow(if (isBn) "লেনদেন দেখুন" else "View Transactions", viewTransactions) { viewTransactions = it }
                PermissionToggleRow(if (isBn) "লেনদেন যোগ করুন" else "Add Transactions", addTransactions) { addTransactions = it }
                PermissionToggleRow(if (isBn) "লেনদেন সম্পাদনা" else "Edit Transactions", editTransactions) { editTransactions = it }
                PermissionToggleRow(if (isBn) "লেনদেন অনুমোদন" else "Approve Transactions", approveTransactions) { approveTransactions = it }
                PermissionToggleRow(if (isBn) "খরচ করুন (Spend)" else "Spend", spend) { spend = it }
                PermissionToggleRow(if (isBn) "ট্রান্সফার করুন" else "Transfer", transfer) { transfer = it }
                PermissionToggleRow(if (isBn) "শেয়ারিং পরিচালনা" else "Manage Sharing", manageSharing) { manageSharing = it }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        WalletGranularPermission(
                            id = initial?.id ?: 0L,
                            walletAccountId = account.id,
                            memberId = member.id,
                            viewBalance = viewBalance,
                            viewTransactions = viewTransactions,
                            addTransactions = addTransactions,
                            editTransactions = editTransactions,
                            approveTransactions = approveTransactions,
                            spend = spend,
                            transfer = transfer,
                            manageSharing = manageSharing,
                            isActive = true
                        )
                    )
                },
                modifier = Modifier.testTag("save_wallet_permissions_button")
            ) {
                Text(if (isBn) "সংরক্ষণ" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isBn) "বাতিল" else "Cancel") }
        }
    )
}

@Composable
private fun PermissionToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun SendAllowanceDialog(
    members: List<FamilyMember>,
    accounts: List<Account>,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onConfirm: (fromMemberId: Long, toMemberId: Long, amountPoysha: Long, note: String, srcWalletId: Long?, dstWalletId: Long?) -> Unit
) {
    val isBn = language == AppLanguage.BN
    val activeMembers = members.filter { it.isActive }
    var fromId by remember { mutableStateOf(activeMembers.firstOrNull()?.id ?: 0L) }
    var toId by remember { mutableStateOf(activeMembers.getOrNull(1)?.id ?: fromId) }
    var srcWalletId by remember { mutableStateOf(accounts.firstOrNull()?.id) }
    var dstWalletId by remember { mutableStateOf(accounts.getOrNull(1)?.id) }
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isBn) "অ্যালাউন্স পাঠান" else "Send Allowance") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (isBn) "পেন্ডিং অবস্থায় ব্যালেন্স বদলাবে না; গ্রহীতা গ্রহণ করলেই ট্রান্সফার হবে।"
                    else "Starts PENDING with zero balance change until accepted.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text(if (isBn) "পরিমাণ (৳)" else "Amount (BDT)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("allowance_amount_input")
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(if (isBn) "নোট" else "Note") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (activeMembers.size >= 2) {
                    Text(if (isBn) "প্রাপক:" else "Recipient:", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        activeMembers.take(3).forEach { m ->
                            FilterChip(
                                selected = toId == m.id,
                                onClick = { toId = m.id },
                                label = { Text(m.displayName) }
                            )
                        }
                    }
                }
                if (accounts.size >= 2) {
                    Text(if (isBn) "উৎস ওয়ালেট → গন্তব্য ওয়ালেট:" else "Source → Destination Wallet:", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        accounts.take(3).forEach { acc ->
                            FilterChip(
                                selected = srcWalletId == acc.id,
                                onClick = { srcWalletId = acc.id },
                                label = { Text(acc.name) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        accounts.take(3).forEach { acc ->
                            FilterChip(
                                selected = dstWalletId == acc.id,
                                onClick = { dstWalletId = acc.id },
                                label = { Text(acc.name) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = amountText.trim().toDoubleOrNull() ?: 0.0
                    val poysha = Money.toPoysha(parsed)
                    if (poysha > 0L) {
                        onConfirm(fromId, toId, poysha, note, srcWalletId, dstWalletId)
                    }
                },
                enabled = (amountText.toDoubleOrNull() ?: 0.0) > 0.0 && srcWalletId != dstWalletId,
                modifier = Modifier.testTag("send_allowance_confirm_button")
            ) {
                Text(if (isBn) "পাঠান" else "Send")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isBn) "বাতিল" else "Cancel") }
        }
    )
}

@Composable
fun RequestMoneyDialog(
    language: AppLanguage,
    onDismiss: () -> Unit,
    onConfirm: (amountPoysha: Long, note: String) -> Unit
) {
    val isBn = language == AppLanguage.BN
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isBn) "টাকার অনুরোধ" else "Request Money") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isBn) "অনুমোদনের আগে এটি আয় হিসেবে গণনা হবে না।"
                    else "Unfulfilled requests are never counted as income.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text(if (isBn) "পরিমাণ (৳)" else "Amount (BDT)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("request_money_amount_input")
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(if (isBn) "কারণ / নোট" else "Reason / Note") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val poysha = Money.toPoysha(amountText.toDoubleOrNull() ?: 0.0)
                    if (poysha > 0L) onConfirm(poysha, note)
                },
                enabled = (amountText.toDoubleOrNull() ?: 0.0) > 0.0,
                modifier = Modifier.testTag("request_money_confirm_button")
            ) {
                Text(if (isBn) "অনুরোধ পাঠান" else "Submit")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isBn) "বাতিল" else "Cancel") }
        }
    )
}

@Composable
fun PartialApproveDialog(
    request: MoneyRequest,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onApprove: (amountPoysha: Long) -> Unit
) {
    val isBn = language == AppLanguage.BN
    val remainingBdt = Money.fromPoysha(request.remainingAmountPoysha)
    var amountText by remember { mutableStateOf(remainingBdt.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isBn) "আংশিক বা পূর্ণ অনুমোদন" else "Approve Full or Partial") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = (if (isBn) "বাকি পরিমাণ: " else "Remaining: ") +
                        CurrencyFormatter.format(remainingBdt, isBn),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text(if (isBn) "অনুমোদনের পরিমাণ (৳)" else "Approval Amount (BDT)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("partial_approve_amount_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val poysha = Money.toPoysha(amountText.toDoubleOrNull() ?: 0.0)
                    if (poysha in 1..request.remainingAmountPoysha) onApprove(poysha)
                },
                enabled = run {
                    val p = Money.toPoysha(amountText.toDoubleOrNull() ?: 0.0)
                    p in 1..request.remainingAmountPoysha
                }
            ) {
                Text(if (isBn) "অনুমোদন" else "Approve")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isBn) "বাতিল" else "Cancel") }
        }
    )
}

@Composable
fun ConflictReviewDialog(
    item: SyncOutboxItem,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onResolve: (ConflictResolution) -> Unit
) {
    val isBn = language == AppLanguage.BN
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isBn) "সিঙ্ক কনফ্লিক্ট পর্যালোচনা" else "Resolve Sync Conflict") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${item.entityType} #${item.entityId}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = item.lastError ?: "Server version differs from your local copy.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
                Text(
                    text = if (isBn) {
                        "কোনো তথ্য স্বয়ংক্রিয়ভাবে মুছে ফেলা হবে না। আপনি কোনটি রাখবেন তা বেছে নিন।"
                    } else {
                        "My Finance never silently overwrites conflicting records. Choose explicitly:"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedButton(
                    onClick = { onResolve(ConflictResolution.KEEP_LOCAL) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isBn) "স্থানীয় কপি রাখুন (Retry Push)" else "Keep Local Version (Retry Push)")
                }
                OutlinedButton(
                    onClick = { onResolve(ConflictResolution.ACCEPT_SERVER) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isBn) "সার্ভার কপি গ্রহণ করুন" else "Accept Server Version")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(if (isBn) "বন্ধ করুন" else "Close") }
        }
    )
}
