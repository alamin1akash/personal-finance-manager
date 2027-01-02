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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Account
import com.example.data.model.P2pPaymentRequest
import com.example.data.repository.TransactionOperationResult
import com.example.domain.Money
import com.example.ui.components.LocalSuccessToast
import com.example.ui.components.QrCodeView
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.LoanOrange
import com.example.ui.theme.TransferBlue
import com.example.util.AppLanguage
import com.example.util.CurrencyFormatter

/**
 * Modal sheet for UID / QR P2P payment requests:
 *  - Tab 0: Create a Receive/Request QR & UID payload encoded with the exact amount (persisted in Room).
 *  - Tab 1: Import/paste a QR payload and Accept (strict balance check + atomic ledger + invoice) or Decline.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun P2pRequestsSheet(
    accounts: List<Account>,
    accountBalances: Map<Long, Double>,
    requests: List<P2pPaymentRequest>,
    myUserId: String,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onCreateRequest: (
        targetUserId: String,
        amount: Double,
        note: String,
        accountId: Long?,
        onComplete: (P2pPaymentRequest?) -> Unit
    ) -> Unit,
    onImportQrPayload: (
        rawQrPayload: String,
        onComplete: (P2pPaymentRequest?) -> Unit
    ) -> Unit,
    onAcceptRequest: (
        requestId: String,
        payerAccountId: Long,
        note: String,
        onResult: (TransactionOperationResult) -> Unit
    ) -> Unit,
    onDeclineRequest: (
        requestId: String,
        reason: String,
        onComplete: (Boolean) -> Unit
    ) -> Unit
) {
    val isBn = language == AppLanguage.BN
    val clipboard = LocalClipboardManager.current
    val toast = LocalSuccessToast.current
    val activeAccounts = remember(accounts) { accounts.filter { !it.isArchived } }

    var activeTab by remember { mutableIntStateOf(0) } // 0 = Request / QR, 1 = Pending / Pay
    var targetUid by remember { mutableStateOf("") }
    var requestAmountText by remember { mutableStateOf("") }
    var requestNote by remember { mutableStateOf("") }
    var destinationAccountId by remember(activeAccounts) {
        mutableStateOf(activeAccounts.firstOrNull()?.id)
    }
    var generatedRequest by remember { mutableStateOf<P2pPaymentRequest?>(null) }

    var importQrText by remember { mutableStateOf("") }
    var selectedPayerAccountId by remember(activeAccounts) {
        mutableStateOf(activeAccounts.firstOrNull()?.id ?: 0L)
    }
    var feedbackMessage by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var isBusy by remember { mutableStateOf(false) }

    val pendingCount = remember(requests) { requests.count { it.status == "PENDING" } }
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Default.QrCode2,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (isBn) "UID / QR পেমেন্ট রিকোয়েস্ট" else "UID / QR Payment Requests",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isBn) "আপনার UID: $myUserId" else "Your UID: $myUserId",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = activeTab == 0,
                    onClick = {
                        activeTab = 0
                        feedbackMessage = null
                    },
                    label = { Text(if (isBn) "রিকোয়েস্ট / QR তৈরি" else "Request / QR") },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("p2p_tab_request")
                )
                FilterChip(
                    selected = activeTab == 1,
                    onClick = {
                        activeTab = 1
                        feedbackMessage = null
                    },
                    label = {
                        val suffix = if (pendingCount > 0) " ($pendingCount)" else ""
                        Text((if (isBn) "পেন্ডিং / পরিশোধ" else "Pending / Pay") + suffix)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("p2p_tab_pending")
                )
            }

            feedbackMessage?.let { (msg, isError) ->
                Surface(
                    color = if (isError) ExpenseRed.copy(alpha = 0.12f) else IncomeGreen.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg,
                        color = if (isError) ExpenseRed else IncomeGreen,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (activeTab == 0) {
                OutlinedTextField(
                    value = requestAmountText,
                    onValueChange = { input ->
                        requestAmountText = input.filter { it.isDigit() || it == '.' }
                        feedbackMessage = null
                    },
                    label = { Text(if (isBn) "টাকার পরিমাণ *" else "Requested Amount *") },
                    prefix = { Text("৳ ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("p2p_request_amount_input")
                )

                OutlinedTextField(
                    value = targetUid,
                    onValueChange = { targetUid = it },
                    label = { Text(if (isBn) "প্রেরকের UID (ঐচ্ছিক)" else "Payer UID (Optional)") },
                    placeholder = { Text("e.g. USR-847291") },
                    leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("p2p_target_uid_input")
                )

                OutlinedTextField(
                    value = requestNote,
                    onValueChange = { requestNote = it },
                    label = { Text(if (isBn) "নোট (ঐচ্ছিক)" else "Note (Optional)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("p2p_request_note_input")
                )

                if (activeAccounts.isNotEmpty()) {
                    Text(
                        text = if (isBn) "টাকা গ্রহণের ওয়ালেট (ঐচ্ছিক)" else "Receive Into Wallet (Optional)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(activeAccounts, key = { it.id }) { acc ->
                            val selected = destinationAccountId == acc.id
                            FilterChip(
                                selected = selected,
                                onClick = { destinationAccountId = acc.id },
                                label = { Text(if (isBn) acc.nameBn else acc.name, maxLines = 1) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        val poysha = Money.parseToPoysha(requestAmountText.trim())
                        if (poysha == null || poysha <= 0L) {
                            feedbackMessage = (if (isBn) "সঠিক টাকার পরিমাণ দিন" else "Enter a valid positive amount") to true
                            return@Button
                        }
                        isBusy = true
                        onCreateRequest(
                            targetUid.trim(),
                            Money.fromPoysha(poysha),
                            requestNote.trim(),
                            destinationAccountId
                        ) { created ->
                            isBusy = false
                            if (created != null) {
                                generatedRequest = created
                                feedbackMessage = (if (isBn) "রিকোয়েস্ট ও QR তৈরি হয়েছে এবং ডেটাবেসে সংরক্ষিত।" else "Request & QR saved to database.") to false
                            } else {
                                feedbackMessage = (if (isBn) "রিকোয়েস্ট তৈরি করা যায়নি।" else "Could not create payment request.") to true
                            }
                        }
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("p2p_generate_qr_button")
                ) {
                    Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isBn) "রিকোয়েস্ট ও QR তৈরি করুন" else "Generate Request & QR", fontWeight = FontWeight.Bold)
                }

                generatedRequest?.let { req ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("p2p_generated_qr_card"),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QrCodeView(
                                content = req.qrPayload,
                                contentDescription = "Payment request QR code for ${Money.formatPoysha(req.amountPoysha, isBn)}",
                                size = 188.dp
                            )
                            Text(
                                text = Money.formatPoysha(req.amountPoysha, isBn),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "ID: ${req.requestId}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(req.requestId))
                                        toast?.show(if (isBn) "রিকোয়েস্ট আইডি কপি হয়েছে" else "Request ID copied")
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("ID", maxLines = 1)
                                }
                                Button(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(req.qrPayload))
                                        toast?.show(if (isBn) "QR পেলোড কপি হয়েছে" else "QR payload copied")
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (isBn) "QR কপি" else "Copy QR", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            } else {
                // Import QR payload
                OutlinedTextField(
                    value = importQrText,
                    onValueChange = {
                        importQrText = it
                        feedbackMessage = null
                    },
                    label = { Text(if (isBn) "QR কোড পেলোড পেস্ট করুন" else "Paste QR Payment Payload") },
                    placeholder = { Text("{\"t\":\"MY_FINANCE_P2P_REQUEST\",...}") },
                    leadingIcon = { Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("p2p_import_qr_input")
                )
                OutlinedButton(
                    onClick = {
                        if (importQrText.isBlank()) {
                            feedbackMessage = (if (isBn) "QR পেলোড লিখুন বা পেস্ট করুন" else "Paste a valid QR payload first") to true
                            return@OutlinedButton
                        }
                        isBusy = true
                        onImportQrPayload(importQrText.trim()) { imported ->
                            isBusy = false
                            if (imported != null) {
                                importQrText = ""
                                feedbackMessage = (if (isBn) "রিকোয়েস্ট যুক্ত হয়েছে: ${Money.formatPoysha(imported.amountPoysha, true)}" else "Imported request: ${Money.formatPoysha(imported.amountPoysha, false)}") to false
                            } else {
                                feedbackMessage = (if (isBn) "অবৈধ QR পেলোড" else "Invalid P2P QR payload") to true
                            }
                        }
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("p2p_import_qr_button")
                ) {
                    Text(if (isBn) "QR রিকোয়েস্ট লোড করুন" else "Load QR Request")
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                if (activeAccounts.isNotEmpty()) {
                    Text(
                        text = if (isBn) "পরিশোধের ওয়ালেট নির্বাচন করুন" else "Pay From Wallet (Balance Checked)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(activeAccounts, key = { it.id }) { acc ->
                            val bal = accountBalances[acc.id] ?: 0.0
                            val selected = selectedPayerAccountId == acc.id
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedPayerAccountId = acc.id },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) TransferBlue.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) TransferBlue else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    Text(if (isBn) acc.nameBn else acc.name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
                                    Text(CurrencyFormatter.format(bal, isBn), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                if (requests.isEmpty()) {
                    Text(
                        text = if (isBn) "কোনো পেমেন্ট রিকোয়েস্ট নেই।" else "No payment requests yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    requests.forEach { req ->
                        val statusColor = when (req.status) {
                            "ACCEPTED" -> IncomeGreen
                            "DECLINED" -> ExpenseRed
                            else -> LoanOrange
                        }
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("p2p_request_card_${req.requestId}"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${req.requesterName} (${req.requesterUserId})",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (req.note.isNotBlank()) {
                                            Text(req.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = Money.formatPoysha(req.amountPoysha, isBn),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = req.status,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = statusColor
                                        )
                                    }
                                }

                                if (req.status == "PENDING") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        TextButton(
                                            onClick = {
                                                isBusy = true
                                                onDeclineRequest(req.requestId, "Declined by user") { ok ->
                                                    isBusy = false
                                                    if (ok) {
                                                        feedbackMessage = (if (isBn) "রিকোয়েস্ট প্রত্যাখ্যান করা হয়েছে" else "Request declined") to false
                                                    }
                                                }
                                            },
                                            enabled = !isBusy,
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Text(if (isBn) "প্রত্যাখ্যান" else "Decline", color = ExpenseRed)
                                        }
                                        Button(
                                            onClick = {
                                                if (selectedPayerAccountId <= 0L) {
                                                    feedbackMessage = (if (isBn) "প্রথমে একটি ওয়ালেট নির্বাচন করুন" else "Select a payer wallet first") to true
                                                    return@Button
                                                }
                                                isBusy = true
                                                onAcceptRequest(req.requestId, selectedPayerAccountId, req.note) { res ->
                                                    isBusy = false
                                                    when (res) {
                                                        is TransactionOperationResult.Success -> {
                                                            feedbackMessage = (if (isBn) "পরিশোধ সম্পন্ন ও ইনভয়েস সংরক্ষিত!" else "Paid successfully & invoice saved!") to false
                                                            toast?.showSaved(isBn)
                                                        }
                                                        is TransactionOperationResult.InsufficientFunds -> {
                                                            val avail = CurrencyFormatter.format(res.availableBalance, isBn)
                                                            feedbackMessage = (if (isBn) {
                                                                "${res.accountName}-এ পর্যাপ্ত ব্যালেন্স নেই (উপলব্ধ: $avail)"
                                                            } else {
                                                                "Insufficient funds in ${res.accountName} (Available: $avail)"
                                                            }) to true
                                                        }
                                                        is TransactionOperationResult.Error -> {
                                                            feedbackMessage = res.message to true
                                                        }
                                                    }
                                                }
                                            },
                                            enabled = !isBusy && activeAccounts.isNotEmpty(),
                                            colors = ButtonDefaults.buttonColors(containerColor = IncomeGreen),
                                            modifier = Modifier
                                                .weight(1.4f)
                                                .height(48.dp)
                                                .testTag("p2p_accept_${req.requestId}")
                                        ) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(if (isBn) "গ্রহণ ও পরিশোধ" else "Accept & Pay", maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
