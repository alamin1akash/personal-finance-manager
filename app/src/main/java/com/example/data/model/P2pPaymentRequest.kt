package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import org.json.JSONObject

/**
 * Persistent P2P payment request stored in Room SQLite (`personal_finance_manager.db`)
 * and mirrored in Supabase `public.p2p_payment_requests`.
 * Funds are ONLY moved after the payer explicitly accepts AND has sufficient wallet balance.
 */
@Entity(
    tableName = "p2p_payment_requests",
    indices = [
        Index(value = ["requestId"], unique = true),
        Index(value = ["payerUserId"]),
        Index(value = ["requesterUserId"]),
        Index(value = ["status"])
    ]
)
data class P2pPaymentRequest(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val requestId: String,
    val requesterUserId: String,
    val requesterName: String,
    val payerUserId: String,
    val payerName: String = "",
    val amountPoysha: Long,
    val note: String = "",
    val qrPayload: String = "",
    val status: String = STATUS_PENDING, // PENDING, ACCEPTED, DECLINED, CANCELLED
    val requesterAccountId: Long? = null,
    val payerAccountId: Long? = null,
    val settledTransactionId: Long? = null,
    val invoiceNumber: String? = null,
    val failureReason: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val resolvedAt: Long? = null
) {
    companion object {
        const val STATUS_PENDING = "PENDING"
        const val STATUS_ACCEPTED = "ACCEPTED"
        const val STATUS_DECLINED = "DECLINED"
        const val STATUS_CANCELLED = "CANCELLED"
    }
}

data class ParsedP2pQrPayload(
    val requestId: String,
    val requesterUserId: String,
    val requesterName: String,
    val payerUserId: String,
    val amountPoysha: Long,
    val note: String
)

/**
 * Encodes and validates My Finance P2P payment request QR payloads.
 */
object P2pQrHelper {
    private const val SCHEME_TYPE = "MY_FINANCE_P2P_REQUEST"
    private const val VERSION = 1

    fun buildPayload(
        requestId: String,
        requesterUserId: String,
        requesterName: String,
        payerUserId: String,
        amountPoysha: Long,
        note: String
    ): String = JSONObject().apply {
        put("t", SCHEME_TYPE)
        put("v", VERSION)
        put("rid", requestId.trim())
        put("from", requesterUserId.trim())
        put("name", requesterName.trim())
        put("to", payerUserId.trim())
        put("amt", amountPoysha)
        put("note", note.trim())
    }.toString()

    fun parsePayload(raw: String): ParsedP2pQrPayload? {
        val clean = raw.trim()
        if (!clean.startsWith("{")) return null
        return runCatching {
            val obj = JSONObject(clean)
            if (obj.optString("t") != SCHEME_TYPE) return null
            val requestId = obj.optString("rid").trim()
            val fromUid = obj.optString("from").trim()
            val amt = obj.optLong("amt", -1L)
            if (requestId.isEmpty() || fromUid.isEmpty() || amt <= 0L) return null
            ParsedP2pQrPayload(
                requestId = requestId,
                requesterUserId = fromUid,
                requesterName = obj.optString("name", fromUid).ifBlank { fromUid },
                payerUserId = obj.optString("to", "").trim(),
                amountPoysha = amt,
                note = obj.optString("note", "").trim()
            )
        }.getOrNull()
    }
}
