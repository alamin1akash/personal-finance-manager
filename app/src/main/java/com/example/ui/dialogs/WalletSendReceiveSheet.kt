package com.example.ui.dialogs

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Account
import com.example.data.model.TransactionType
import com.example.data.model.WalletOwnershipMode
import com.example.data.repository.TransactionOperationResult
import com.example.domain.Money
import com.example.ui.components.AppDatePickerField
import com.example.ui.components.IconHelper
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.TransferBlue
import com.example.util.AppLanguage
import com.example.util.CurrencyFormatter
import com.example.util.Strings

enum class WalletFlowDirection {
    SEND,
    RECEIVE
}

enum class WalletTransferScope {
    OWN_ACCOUNT,
    OTHERS,
    FAMILY
}

/**
 * Pure filtering and reference-formatting helpers for Wallet Send & Receive flows.
 * Covered directly by unit tests.
 */
object WalletTransferHelper {

    fun remainingWalletsFor(accounts: List<Account>, selectedWalletId: Long): List<Account> =
        accounts.filter { !it.isArchived && it.id != selectedWalletId }

    fun familyWalletsFor(accounts: List<Account>, excludedWalletId: Long): List<Account> =
        accounts.filter {
            !it.isArchived && it.ownershipMode != WalletOwnershipMode.PRIVATE && it.id != excludedWalletId
        }

    fun formatUidReferenceNote(direction: WalletFlowDirection, uid: String, note: String): String {
        val cleanUid = uid.trim()
        val prefix = when (direction) {
            WalletFlowDirection.SEND -> "[To UID: $cleanUid]"
            WalletFlowDirection.RECEIVE -> "[From UID: $cleanUid]"
        }
        val cleanNote = note.trim()
        return if (cleanNote.isEmpty()) prefix else "$prefix • $cleanNote"
    }

    fun formatFamilyReferenceNote(direction: WalletFlowDirection, label: String, note: String): String {
        val cleanLabel = label.trim()
        val prefix = when (direction) {
            WalletFlowDirection.SEND -> "[Family To: $cleanLabel]"
            WalletFlowDirection.RECEIVE -> "[Family From: $cleanLabel]"
        }
        val cleanNote = note.trim()
        return if (cleanNote.isEmpty()) prefix else "$prefix • $cleanNote"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletSendReceiveSheet(
    direction: WalletFlowDirection,
    accounts: List<Account>,
    accountBalances: Map<Long, Double>,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onOwnTransfer: (
        fromAccountId: Long,
        toAccountId: Long,
        amount: Double,
        date: Long,
        note: String,
        onResult: (TransactionOperationResult) -> Unit
    ) -> Unit,
    onExternalTransaction: (
        type: TransactionType,
        amount: Double,
        accountId: Long,
        date: Long,
        note: String,
        onResult: (TransactionOperationResult) -> Unit
    ) -> Unit,
    onOpenQrRequestSheet: (() -> Unit)? = null
) {
    val isBn = language == AppLanguage.BN
    val isSend = direction == WalletFlowDirection.SEND
    val accentColor = if (isSend) TransferBlue else IncomeGreen

    val activeAccounts = remember(accounts) { accounts.filter { !it.isArchived } }
    var scope by remember { mutableStateOf(WalletTransferScope.OWN_ACCOUNT) }
    var primaryWalletId by remember(activeAccounts) {
        mutableStateOf(activeAccounts.firstOrNull()?.id ?: 0L)
    }

    val remainingOwnWallets = remember(activeAccounts, primaryWalletId) {
        WalletTransferHelper.remainingWalletsFor(activeAccounts, primaryWalletId)
    }
    var pairedWalletId by remember { mutableStateOf(0L) }

    val familyWallets = remember(activeAccounts, primaryWalletId) {
        WalletTransferHelper.familyWalletsFor(activeAccounts, primaryWalletId)
    }
    var selectedFamilyWalletId by remember { mutableStateOf(0L) }
    var useExternalFamilyMember by remember { mutableStateOf(false) }
    var familyMemberLabel by remember { mutableStateOf("") }

    var recipientUid by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    var selectedDate by remember { mutableStateOf(CurrencyFormatter.getTodayLocalTimestamp()) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    // Automatically pick the first valid remaining wallet when primary wallet changes
    LaunchedEffect(remainingOwnWallets) {
        if (remainingOwnWallets.none { it.id == pairedWalletId }) {
            pairedWalletId = remainingOwnWallets.firstOrNull()?.id ?: 0L
        }
    }
    LaunchedEffect(familyWallets) {
        if (familyWallets.isEmpty()) {
            selectedFamilyWalletId = 0L
            useExternalFamilyMember = true
        } else if (familyWallets.none { it.id == selectedFamilyWalletId }) {
            selectedFamilyWalletId = familyWallets.first().id
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isSend) Icons.AutoMirrored.Filled.Send else Icons.AutoMirrored.Filled.CallReceived,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = if (isSend) {
                                if (isBn) "টাকা পাঠান (Send)" else "Send Money"
                            } else {
                                if (isBn) "টাকা গ্রহণ (Receive)" else "Receive Money"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isSend) {
                                if (isBn) "নিজের অ্যাকাউন্ট, অন্যজন (UID) বা পরিবারে" else "To own wallet, others (UID), or family"
                            } else {
                                if (isBn) "নিজের অ্যাকাউন্ট, অন্যজন (UID) বা পরিবার থেকে" else "From own wallet, others (UID), or family"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = Strings.cancel(language))
                }
            }

            if (!isSend && onOpenQrRequestSheet != null) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenQrRequestSheet()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("wallet_receive_open_qr_request"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f))
                ) {
                    Icon(
                        imageVector = Icons.Default.QrCode2,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isBn) "UID / QR কোড দিয়ে টাকার অনুরোধ করুন" else "Request Money via UID / QR Code",
                        color = accentColor,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Scope Chips: Own Account | Others (UID) | Family
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ScopeChip(
                    label = if (isBn) "নিজের অ্যাকাউন্ট" else "Own Account",
                    icon = Icons.Default.SwapHoriz,
                    selected = scope == WalletTransferScope.OWN_ACCOUNT,
                    accent = accentColor,
                    onClick = {
                        scope = WalletTransferScope.OWN_ACCOUNT
                        errorMessage = null
                    },
                    testTag = "wallet_scope_own",
                    modifier = Modifier.weight(1f)
                )
                ScopeChip(
                    label = if (isBn) "অন্যজন (UID)" else "Others",
                    icon = Icons.Default.Badge,
                    selected = scope == WalletTransferScope.OTHERS,
                    accent = accentColor,
                    onClick = {
                        scope = WalletTransferScope.OTHERS
                        errorMessage = null
                    },
                    testTag = "wallet_scope_others",
                    modifier = Modifier.weight(1f)
                )
                ScopeChip(
                    label = if (isBn) "পরিবার" else "Family",
                    icon = Icons.Default.Group,
                    selected = scope == WalletTransferScope.FAMILY,
                    accent = accentColor,
                    onClick = {
                        scope = WalletTransferScope.FAMILY
                        errorMessage = null
                    },
                    testTag = "wallet_scope_family",
                    modifier = Modifier.weight(1f)
                )
            }

            if (activeAccounts.isEmpty()) {
                InfoBanner(
                    text = if (isBn) {
                        "কোনো সক্রিয় ওয়ালেট নেই। সেটিংস → ওয়ালেট ব্যবস্থাপনা থেকে নতুন ওয়ালেট যোগ করুন।"
                    } else {
                        "No active wallets found. Add a wallet in Settings → Manage Wallets."
                    }
                )
                return@Column
            }

            // Primary Wallet Picker
            Text(
                text = when {
                    isSend -> if (isBn) "কোন ওয়ালেট থেকে পাঠাবেন *" else "From Wallet *"
                    else -> if (isBn) "কোন ওয়ালেটে গ্রহণ করবেন *" else "To Wallet *"
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            WalletPickerRow(
                wallets = activeAccounts,
                selectedId = primaryWalletId,
                accountBalances = accountBalances,
                accentColor = accentColor,
                isBn = isBn,
                onSelect = {
                    primaryWalletId = it
                    errorMessage = null
                },
                testTagPrefix = "primary_wallet"
            )

            // Scope-specific Destination / Source Section
            when (scope) {
                WalletTransferScope.OWN_ACCOUNT -> {
                    Text(
                        text = if (isSend) {
                            if (isBn) "কোন ওয়ালেটে পাঠাবেন (বাকি ওয়ালেটসমূহ) *" else "To Wallet (Remaining Wallets) *"
                        } else {
                            if (isBn) "কোন ওয়ালেট থেকে আনবেন (বাকি ওয়ালেটসমূহ) *" else "From Wallet (Remaining Wallets) *"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (remainingOwnWallets.isEmpty()) {
                        InfoBanner(
                            text = if (isBn) {
                                "নিজের অ্যাকাউন্টে পাঠাতে কমপক্ষে ২টি ওয়ালেট প্রয়োজন। সেটিংস → ওয়ালেট ব্যবস্থাপনা থেকে আরেকটি ওয়ালেট যোগ করুন।"
                            } else {
                                "Add at least one more wallet in Settings → Manage Wallets to transfer between own accounts."
                            }
                        )
                    } else {
                        WalletPickerRow(
                            wallets = remainingOwnWallets,
                            selectedId = pairedWalletId,
                            accountBalances = accountBalances,
                            accentColor = accentColor,
                            isBn = isBn,
                            onSelect = {
                                pairedWalletId = it
                                errorMessage = null
                            },
                            testTagPrefix = "paired_wallet"
                        )
                    }
                }

                WalletTransferScope.OTHERS -> {
                    OutlinedTextField(
                        value = recipientUid,
                        onValueChange = {
                            recipientUid = it
                            errorMessage = null
                        },
                        label = {
                            Text(
                                if (isSend) {
                                    if (isBn) "প্রাপকের UID *" else "Recipient UID *"
                                } else {
                                    if (isBn) "প্রেরকের UID *" else "Sender UID *"
                                }
                            )
                        },
                        placeholder = { Text(if (isBn) "যেমন: USR-847291" else "e.g. USR-847291") },
                        leadingIcon = {
                            Icon(Icons.Default.Badge, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wallet_uid_input")
                    )
                    Text(
                        text = if (isBn) {
                            "এই UID লোকাল লেনদেনের রেফারেন্স নোটে নিরাপদে সংরক্ষিত থাকবে।"
                        } else {
                            "This UID is saved locally in the transaction reference/note."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                WalletTransferScope.FAMILY -> {
                    if (familyWallets.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !useExternalFamilyMember,
                                onClick = { useExternalFamilyMember = false },
                                label = { Text(if (isBn) "ফ্যামিলি ওয়ালেট" else "Shared Wallet") }
                            )
                            FilterChip(
                                selected = useExternalFamilyMember,
                                onClick = { useExternalFamilyMember = true },
                                label = { Text(if (isBn) "সদস্যের নাম" else "Member Note") }
                            )
                        }
                    }
                    if (!useExternalFamilyMember && familyWallets.isNotEmpty()) {
                        WalletPickerRow(
                            wallets = familyWallets,
                            selectedId = selectedFamilyWalletId,
                            accountBalances = accountBalances,
                            accentColor = accentColor,
                            isBn = isBn,
                            onSelect = {
                                selectedFamilyWalletId = it
                                errorMessage = null
                            },
                            testTagPrefix = "family_wallet"
                        )
                    } else {
                        OutlinedTextField(
                            value = familyMemberLabel,
                            onValueChange = {
                                familyMemberLabel = it
                                errorMessage = null
                            },
                            label = {
                                Text(
                                    if (isSend) {
                                        if (isBn) "পরিবারের সদস্য / নাম *" else "Family Member / Label *"
                                    } else {
                                        if (isBn) "যার কাছ থেকে পেয়েছেন *" else "From Family Member *"
                                    }
                                )
                            },
                            placeholder = { Text(if (isBn) "যেমন: আম্মা, ভাই, বাসার খরচ" else "e.g. Mom, Brother, Household") },
                            leadingIcon = {
                                Icon(Icons.Default.Group, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wallet_family_label_input")
                        )
                    }
                }
            }

            // Amount Field
            val availableForCheck = when {
                isSend -> accountBalances[primaryWalletId] ?: 0.0
                scope == WalletTransferScope.OWN_ACCOUNT -> accountBalances[pairedWalletId] ?: 0.0
                scope == WalletTransferScope.FAMILY && !useExternalFamilyMember && selectedFamilyWalletId > 0L ->
                    accountBalances[selectedFamilyWalletId] ?: 0.0
                else -> null
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { input ->
                    amountText = input.filter { it.isDigit() || it == '.' }
                    errorMessage = null
                },
                label = { Text(Strings.amount(language) + " *") },
                prefix = { Text("৳ ") },
                supportingText = if (availableForCheck != null) {
                    {
                        Text(
                            text = if (isBn) {
                                "উপলব্ধ ব্যালেন্স: ${CurrencyFormatter.format(availableForCheck, true)}"
                            } else {
                                "Available: ${CurrencyFormatter.format(availableForCheck, false)}"
                            },
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                } else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wallet_flow_amount_input")
            )

            // Mandatory Date Field
            AppDatePickerField(
                selectedDate = selectedDate,
                onDateSelected = {
                    selectedDate = it
                    errorMessage = null
                },
                language = language,
                label = if (isBn) "তারিখ *" else "Date *",
                testTag = "wallet_flow_date_picker"
            )

            // Optional Note Field
            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                label = { Text(if (isBn) "নোট (ঐচ্ছিক)" else "Note (Optional)") },
                placeholder = { Text(if (isBn) "সংক্ষিপ্ত বিবরণ লিখুন" else "Add a short memo") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wallet_flow_note_input")
            )

            if (errorMessage != null) {
                Text(
                    text = errorMessage.orEmpty(),
                    color = ExpenseRed,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )
            }

            // Confirm Action Button
            Button(
                onClick = {
                    val poysha = Money.parseToPoysha(amountText.trim())
                    if (poysha == null || poysha <= 0L) {
                        errorMessage = if (isBn) "সঠিক টাকার পরিমাণ লিখুন" else "Enter a valid positive amount"
                        return@Button
                    }
                    val amount = Money.fromPoysha(poysha)

                    when (scope) {
                        WalletTransferScope.OWN_ACCOUNT -> {
                            if (remainingOwnWallets.isEmpty() || pairedWalletId == 0L || pairedWalletId == primaryWalletId) {
                                errorMessage = if (isBn) "অন্য একটি ওয়ালেট নির্বাচন করুন" else "Select another wallet"
                                return@Button
                            }
                            val fromId = if (isSend) primaryWalletId else pairedWalletId
                            val toId = if (isSend) pairedWalletId else primaryWalletId
                            isSubmitting = true
                            onOwnTransfer(fromId, toId, amount, selectedDate, noteText.trim()) { res ->
                                isSubmitting = false
                                handleResult(res, isBn, onDismiss) { errorMessage = it }
                            }
                        }

                        WalletTransferScope.OTHERS -> {
                            if (recipientUid.isBlank()) {
                                errorMessage = if (isBn) "অন্যজনের UID লিখুন" else "Please enter the UID"
                                return@Button
                            }
                            val finalNote = WalletTransferHelper.formatUidReferenceNote(direction, recipientUid, noteText)
                            val txType = if (isSend) TransactionType.EXPENSE else TransactionType.INCOME
                            isSubmitting = true
                            onExternalTransaction(txType, amount, primaryWalletId, selectedDate, finalNote) { res ->
                                isSubmitting = false
                                handleResult(res, isBn, onDismiss) { errorMessage = it }
                            }
                        }

                        WalletTransferScope.FAMILY -> {
                            if (!useExternalFamilyMember && familyWallets.isNotEmpty() && selectedFamilyWalletId > 0L) {
                                val fromId = if (isSend) primaryWalletId else selectedFamilyWalletId
                                val toId = if (isSend) selectedFamilyWalletId else primaryWalletId
                                val famNote = if (noteText.isBlank()) {
                                    if (isSend) "[Family Transfer]" else "[Family Received]"
                                } else {
                                    "[Family] ${noteText.trim()}"
                                }
                                isSubmitting = true
                                onOwnTransfer(fromId, toId, amount, selectedDate, famNote) { res ->
                                    isSubmitting = false
                                    handleResult(res, isBn, onDismiss) { errorMessage = it }
                                }
                            } else {
                                if (familyMemberLabel.isBlank()) {
                                    errorMessage = if (isBn) "পরিবারের সদস্যের নাম লিখুন" else "Enter family member name or label"
                                    return@Button
                                }
                                val finalNote = WalletTransferHelper.formatFamilyReferenceNote(direction, familyMemberLabel, noteText)
                                val txType = if (isSend) TransactionType.EXPENSE else TransactionType.INCOME
                                isSubmitting = true
                                onExternalTransaction(txType, amount, primaryWalletId, selectedDate, finalNote) { res ->
                                    isSubmitting = false
                                    handleResult(res, isBn, onDismiss) { errorMessage = it }
                                }
                            }
                        }
                    }
                },
                enabled = !isSubmitting && !(scope == WalletTransferScope.OWN_ACCOUNT && remainingOwnWallets.isEmpty()),
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("wallet_flow_submit_button")
            ) {
                Icon(
                    imageVector = if (isSend) Icons.AutoMirrored.Filled.Send else Icons.AutoMirrored.Filled.CallReceived,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isSend) {
                        if (isBn) "পাঠানো নিশ্চিত করুন" else "Confirm Send"
                    } else {
                        if (isBn) "গ্রহণ নিশ্চিত করুন" else "Confirm Receive"
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
        }
    }
}

private fun handleResult(
    res: TransactionOperationResult,
    isBn: Boolean,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    when (res) {
        is TransactionOperationResult.Success -> onSuccess()
        is TransactionOperationResult.InsufficientFunds -> {
            val avail = CurrencyFormatter.format(res.availableBalance, isBn)
            onError(
                if (isBn) "${res.accountName}-এ পর্যাপ্ত ব্যালেন্স নেই (উপলব্ধ: $avail)"
                else "Insufficient funds in ${res.accountName} (Available: $avail)"
            )
        }
        is TransactionOperationResult.Error -> onError(res.message)
    }
}

@Composable
private fun ScopeChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WalletPickerRow(
    wallets: List<Account>,
    selectedId: Long,
    accountBalances: Map<Long, Double>,
    accentColor: Color,
    isBn: Boolean,
    onSelect: (Long) -> Unit,
    testTagPrefix: String
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(wallets, key = { it.id }) { wallet ->
            val selected = wallet.id == selectedId
            val bal = accountBalances[wallet.id] ?: 0.0
            val walletColor = try {
                Color(android.graphics.Color.parseColor(wallet.colorHex))
            } catch (_: Exception) {
                accentColor
            }
            Surface(
                modifier = Modifier
                    .width(148.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelect(wallet.id) }
                    .testTag("${testTagPrefix}_${wallet.id}"),
                shape = RoundedCornerShape(14.dp),
                color = if (selected) accentColor.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) accentColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(walletColor.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = IconHelper.getIcon(wallet.iconName),
                                contentDescription = null,
                                tint = walletColor,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isBn) wallet.nameBn else wallet.name,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = CurrencyFormatter.formatCompact(bal, isBn),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoBanner(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
