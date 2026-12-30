package com.example.sync

import com.example.cloud.PhoneAuthManager
import com.example.cloud.SupabaseClient
import com.example.cloud.SupabaseConfig
import com.example.data.dao.FinanceDao
import com.example.data.dao.LedgerDao
import com.example.data.model.MoneyRequest
import com.example.data.model.MoneyRequestStatus
import com.example.data.model.SyncOutboxItem
import com.example.data.model.SyncStatus
import com.example.data.model.Transaction
import com.example.data.model.TransactionType
import com.example.data.repository.OutboxPushOutcome
import com.example.data.repository.SupabaseSyncGateway
import com.example.domain.Money
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant

/**
 * Real Supabase implementation of [SupabaseSyncGateway].
 * Uses idempotent `sync_push_operations` RPC and delta cursor pulls that merge
 * remote `transactions` and `transfer_requests` directly into Room.
 * Strictly refuses to upload raw notification/SMS entities.
 */
class SupabaseSyncGatewayImpl(
    private val authManager: PhoneAuthManager,
    private val client: SupabaseClient = SupabaseClient(),
    private val financeDao: FinanceDao? = null,
    private val ledgerDao: LedgerDao? = null
) : SupabaseSyncGateway {

    override val isEnabled: Boolean
        get() = SupabaseConfig.isConfigured && authManager.getCurrentSession() != null

    override suspend fun pushOutboxBatch(items: List<SyncOutboxItem>): Result<List<Long>> {
        return pushOutboxDetailed(
            deviceId = items.firstOrNull()?.deviceId ?: "android-device",
            items = items
        ).map { outcomes ->
            val syncedOps = outcomes.filter { it.status == SyncStatus.SYNCED }.map { it.operationId }.toSet()
            items.filter { it.operationId in syncedOps }.map { it.id }
        }
    }

    override suspend fun pushOutboxDetailed(
        deviceId: String,
        items: List<SyncOutboxItem>
    ): Result<List<OutboxPushOutcome>> = runCatching {
        val token = authManager.getValidAccessToken()
            ?: throw IllegalStateException("Sign in required before syncing.")

        val operations = JSONArray()
        for (item in items) {
            // Hard client-side privacy guard
            if (item.entityType == "PENDING_TRANSACTION" || item.entityType == "NOTIFICATION_SNIPPET" || item.entityType == "RAW_SMS") {
                continue
            }
            operations.put(
                JSONObject()
                    .put("operationId", item.operationId)
                    .put("entityType", item.entityType)
                    .put("entityId", item.entityId.toString())
                    .put("operation", item.operation)
                    .put("localVersion", item.localVersion)
                    .put("payload", item.payloadJson)
            )
        }

        val rpcBody = JSONObject()
            .put("p_device_id", deviceId)
            .put("p_operations", operations)

        val responseRaw = client.callRpcJson("sync_push_operations", token, rpcBody).getOrThrow()
        val resultsArray = JSONObject(responseRaw).optJSONArray("results") ?: JSONArray()

        buildList {
            for (i in 0 until resultsArray.length()) {
                val obj = resultsArray.optJSONObject(i) ?: continue
                val opId = obj.optString("operationId", "")
                val statusStr = obj.optString("status", "FAILED")
                val serverVer = if (obj.has("serverVersion") && !obj.isNull("serverVersion")) {
                    obj.optInt("serverVersion")
                } else null
                val mappedStatus = when (statusStr) {
                    "SYNCED" -> SyncStatus.SYNCED
                    "CONFLICT" -> SyncStatus.CONFLICT
                    else -> SyncStatus.FAILED
                }
                add(
                    OutboxPushOutcome(
                        operationId = opId,
                        status = mappedStatus,
                        serverVersion = serverVer,
                        conflictJson = obj.optString("conflict").takeIf { it.isNotBlank() },
                        error = obj.optString("error").takeIf { it.isNotBlank() }
                    )
                )
            }
        }
    }

    override suspend fun pullRemoteChanges(sinceEpochMs: Long): Result<Int> = runCatching {
        val token = authManager.getValidAccessToken()
            ?: throw IllegalStateException("Sign in required before pulling updates.")
        val isoUtc = Instant.ofEpochMilli(sinceEpochMs.coerceAtLeast(0L)).toString()
        val txResult = client.getUpdatedSince("transactions", token, isoUtc)
        val reqResult = client.getUpdatedSince("transfer_requests", token, isoUtc)

        if (txResult.isFailure && reqResult.isFailure) {
            throw txResult.exceptionOrNull() ?: reqResult.exceptionOrNull()
                ?: IllegalStateException("Failed to pull remote updates.")
        }

        var mergedCount = 0
        val fDao = financeDao
        val lDao = ledgerDao

        val txUpdates = txResult.getOrDefault(JSONArray())
        if (fDao != null && txUpdates.length() > 0) {
            val localAccounts = fDao.getAllAccountsSnapshot()
            val defaultAccountId = localAccounts.firstOrNull { !it.isArchived }?.id
            val existingByNoteAndDate = fDao.getAllTransactionsSnapshot()
                .associateBy { "${it.date}:${it.type.name}:${Money.toPoysha(it.amount)}:${it.note.trim()}" }

            for (i in 0 until txUpdates.length()) {
                val obj = txUpdates.optJSONObject(i) ?: continue
                if (obj.optBoolean("is_deleted", false)) continue
                val remoteId = obj.optString("id", "").trim()
                val type = runCatching {
                    TransactionType.valueOf(obj.optString("type", "EXPENSE").uppercase())
                }.getOrNull() ?: continue
                val amountPoysha = when {
                    obj.has("amount_poysha") && !obj.isNull("amount_poysha") -> obj.optLong("amount_poysha", 0L)
                    obj.has("amount") && !obj.isNull("amount") -> Money.toPoysha(obj.optDouble("amount", 0.0))
                    else -> 0L
                }
                if (amountPoysha <= 0L) continue

                val localAccountId = obj.optLong("local_account_id", 0L)
                    .takeIf { id -> id > 0L && localAccounts.any { it.id == id } }
                    ?: defaultAccountId
                    ?: continue
                val txDateMs = parseIsoToEpochMs(obj.optString("occurred_at").ifBlank { obj.optString("updated_at") })
                val note = obj.optString("note", "").trim()
                val marker = if (remoteId.isNotBlank()) " [sync:${remoteId.take(8)}]" else ""
                val fullNote = if (marker.isNotBlank() && !note.contains(marker)) (note + marker).trim() else note
                val dedupKey = "$txDateMs:${type.name}:$amountPoysha:$fullNote"
                if (existingByNoteAndDate.containsKey(dedupKey)) continue

                fDao.insertTransaction(
                    Transaction(
                        type = type,
                        amount = Money.fromPoysha(amountPoysha),
                        accountId = localAccountId,
                        toAccountId = obj.optLong("local_to_account_id", 0L).takeIf { id ->
                            id > 0L && localAccounts.any { it.id == id }
                        },
                        categoryId = obj.optLong("local_category_id", 0L).takeIf { it > 0L },
                        date = txDateMs,
                        note = fullNote
                    )
                )
                mergedCount++
            }
        }

        val reqUpdates = reqResult.getOrDefault(JSONArray())
        if (lDao != null && reqUpdates.length() > 0) {
            val existingRequests = lDao.getAllMoneyRequests().first()
            val byRemoteId = existingRequests.filter { !it.remoteId.isNullOrBlank() }.associateBy { it.remoteId }
            val activeGroups = lDao.getAllFamilyGroups().first()
            val fallbackGroupId = activeGroups.firstOrNull()?.id

            for (i in 0 until reqUpdates.length()) {
                val obj = reqUpdates.optJSONObject(i) ?: continue
                val remoteId = obj.optString("id", "").trim()
                if (remoteId.isBlank()) continue
                val requestedPoysha = obj.optLong("requested_amount_poysha", obj.optLong("amount_poysha", 0L))
                if (requestedPoysha <= 0L) continue
                val approvedPoysha = obj.optLong("approved_amount_poysha", 0L).coerceIn(0L, requestedPoysha)
                val remainingPoysha = (requestedPoysha - approvedPoysha).coerceAtLeast(0L)
                val status = runCatching {
                    MoneyRequestStatus.valueOf(obj.optString("status", "PENDING").uppercase())
                }.getOrDefault(MoneyRequestStatus.PENDING)
                val updatedAtMs = parseIsoToEpochMs(obj.optString("updated_at"))
                val note = obj.optString("note", "").trim()

                val existing = byRemoteId[remoteId]
                if (existing != null) {
                    if (updatedAtMs > existing.updatedAt) {
                        lDao.updateMoneyRequest(
                            existing.copy(
                                approvedAmountPoysha = approvedPoysha,
                                remainingAmountPoysha = remainingPoysha,
                                status = status,
                                note = note.ifBlank { existing.note },
                                updatedAt = updatedAtMs
                            )
                        )
                        mergedCount++
                    }
                } else if (fallbackGroupId != null) {
                    lDao.insertMoneyRequest(
                        MoneyRequest(
                            familyGroupId = fallbackGroupId,
                            requesterMemberId = 0L,
                            payerMemberId = 0L,
                            requestedAmountPoysha = requestedPoysha,
                            approvedAmountPoysha = approvedPoysha,
                            remainingAmountPoysha = remainingPoysha,
                            note = note,
                            status = status,
                            remoteId = remoteId,
                            updatedAt = updatedAtMs
                        )
                    )
                    mergedCount++
                }
            }
        }

        mergedCount
    }

    override suspend fun revokeDeviceRemote(deviceId: String): Result<Unit> = runCatching {
        val token = authManager.getValidAccessToken()
            ?: throw IllegalStateException("Sign in required.")
        client.callRpcJson(
            "revoke_sync_device",
            token,
            JSONObject().put("p_device_id", deviceId)
        ).getOrThrow()
    }

    private fun parseIsoToEpochMs(raw: String?): Long {
        if (raw.isNullOrBlank()) return System.currentTimeMillis()
        return runCatching { Instant.parse(raw).toEpochMilli() }
            .getOrElse { System.currentTimeMillis() }
    }
}
