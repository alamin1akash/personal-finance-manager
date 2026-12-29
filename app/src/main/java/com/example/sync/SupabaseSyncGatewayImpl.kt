package com.example.sync

import com.example.cloud.PhoneAuthManager
import com.example.cloud.SupabaseClient
import com.example.cloud.SupabaseConfig
import com.example.data.model.SyncOutboxItem
import com.example.data.model.SyncStatus
import com.example.data.repository.OutboxPushOutcome
import com.example.data.repository.SupabaseSyncGateway
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant

/**
 * Real Supabase implementation of [SupabaseSyncGateway].
 * Uses idempotent `sync_push_operations` RPC and delta cursor pulls.
 * Strictly refuses to upload raw notification/SMS entities.
 */
class SupabaseSyncGatewayImpl(
    private val authManager: PhoneAuthManager,
    private val client: SupabaseClient = SupabaseClient()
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
        val txUpdates = client.getUpdatedSince("transactions", token, isoUtc).getOrDefault(JSONArray())
        val reqUpdates = client.getUpdatedSince("transfer_requests", token, isoUtc).getOrDefault(JSONArray())
        txUpdates.length() + reqUpdates.length()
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
}
