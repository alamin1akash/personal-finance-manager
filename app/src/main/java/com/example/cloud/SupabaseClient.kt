package com.example.cloud

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

sealed interface EmailSignUpResult {
    data class SignedIn(val session: CloudSession) : EmailSignUpResult
    data class ConfirmationRequired(val emailMasked: String) : EmailSignUpResult
}

/**
 * Lightweight, real HTTPS client for Supabase Auth (Email + Password & Phone OTP),
 * PostgREST RPCs, and Realtime invalidation notifications.
 *
 * Security notes:
 *  - NEVER logs OTP codes, access tokens, refresh tokens, or sensitive financial bodies.
 *  - Fails honestly when Supabase is not configured in BuildConfig / AI Studio Secrets.
 *  - Realtime messages are treated strictly as invalidation hints to trigger Room delta pulls.
 */
class SupabaseClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    val isConfigured: Boolean
        get() = SupabaseConfig.isConfigured

    private fun requireConfig(): SupabaseConfig.ConfigValidation {
        val cfg = SupabaseConfig.current
        if (!cfg.isConfigured) {
            throw IllegalStateException(cfg.reason ?: "Supabase backend is not configured.")
        }
        return cfg
    }

    suspend fun sendPhoneOtp(e164Phone: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cfg = requireConfig()
            val bodyJson = JSONObject()
                .put("phone", e164Phone)
                .toString()
            val request = Request.Builder()
                .url("${cfg.url}/auth/v1/otp")
                .addHeader("apikey", cfg.anonKey)
                .addHeader("Content-Type", "application/json")
                .post(bodyJson.toRequestBody(jsonMediaType))
                .build()
            executeVoid(request)
        }
    }

    suspend fun verifyPhoneOtp(e164Phone: String, otpCode: String): Result<CloudSession> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cfg = requireConfig()
                val bodyJson = JSONObject()
                    .put("phone", e164Phone)
                    .put("token", otpCode)
                    .put("type", "sms")
                    .toString()
                val request = Request.Builder()
                    .url("${cfg.url}/auth/v1/verify")
                    .addHeader("apikey", cfg.anonKey)
                    .addHeader("Content-Type", "application/json")
                    .post(bodyJson.toRequestBody(jsonMediaType))
                    .build()
                val responseBody = executeString(request)
                parseSessionResponse(responseBody, PhoneAuthManager.maskPhone(e164Phone))
            }
        }

    suspend fun signUpWithEmail(email: String, password: String): Result<EmailSignUpResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cfg = requireConfig()
                val bodyJson = JSONObject()
                    .put("email", email)
                    .put("password", password)
                    .toString()
                val request = Request.Builder()
                    .url("${cfg.url}/auth/v1/signup")
                    .addHeader("apikey", cfg.anonKey)
                    .addHeader("Content-Type", "application/json")
                    .post(bodyJson.toRequestBody(jsonMediaType))
                    .build()
                val responseBody = executeString(request)
                val obj = JSONObject(responseBody)
                val accessToken = obj.optString("access_token", "")
                if (accessToken.isNotBlank()) {
                    EmailSignUpResult.SignedIn(
                        parseSessionResponse(responseBody, PhoneAuthManager.maskEmail(email))
                    )
                } else {
                    EmailSignUpResult.ConfirmationRequired(PhoneAuthManager.maskEmail(email))
                }
            }
        }

    suspend fun signInWithEmail(email: String, password: String): Result<CloudSession> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cfg = requireConfig()
                val bodyJson = JSONObject()
                    .put("email", email)
                    .put("password", password)
                    .toString()
                val request = Request.Builder()
                    .url("${cfg.url}/auth/v1/token?grant_type=password")
                    .addHeader("apikey", cfg.anonKey)
                    .addHeader("Content-Type", "application/json")
                    .post(bodyJson.toRequestBody(jsonMediaType))
                    .build()
                val responseBody = executeString(request)
                parseSessionResponse(responseBody, PhoneAuthManager.maskEmail(email))
            }
        }

    suspend fun refreshSession(refreshToken: String, phoneMasked: String): Result<CloudSession> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cfg = requireConfig()
                val bodyJson = JSONObject()
                    .put("refresh_token", refreshToken)
                    .toString()
                val request = Request.Builder()
                    .url("${cfg.url}/auth/v1/token?grant_type=refresh_token")
                    .addHeader("apikey", cfg.anonKey)
                    .addHeader("Content-Type", "application/json")
                    .post(bodyJson.toRequestBody(jsonMediaType))
                    .build()
                val responseBody = executeString(request)
                parseSessionResponse(responseBody, phoneMasked)
            }
        }

    suspend fun logout(accessToken: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cfg = requireConfig()
            val request = Request.Builder()
                .url("${cfg.url}/auth/v1/logout")
                .addHeader("apikey", cfg.anonKey)
                .addHeader("Authorization", "Bearer $accessToken")
                .post("{}".toRequestBody(jsonMediaType))
                .build()
            executeVoid(request)
        }
    }

    suspend fun callRpcJson(
        rpcName: String,
        accessToken: String,
        payload: JSONObject
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cfg = requireConfig()
            val request = Request.Builder()
                .url("${cfg.url}/rest/v1/rpc/$rpcName")
                .addHeader("apikey", cfg.anonKey)
                .addHeader("Authorization", "Bearer $accessToken")
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            executeString(request)
        }
    }

    suspend fun getUpdatedSince(
        tableName: String,
        accessToken: String,
        sinceIsoUtc: String,
        limit: Int = 100
    ): Result<JSONArray> = withContext(Dispatchers.IO) {
        runCatching {
            val cfg = requireConfig()
            val url = "${cfg.url}/rest/v1/$tableName?updated_at=gt.$sinceIsoUtc&order=updated_at.asc&limit=$limit"
            val request = Request.Builder()
                .url(url)
                .addHeader("apikey", cfg.anonKey)
                .addHeader("Authorization", "Bearer $accessToken")
                .get()
                .build()
            JSONArray(executeString(request))
        }
    }

    /**
     * Subscribes to Supabase Realtime postgres_changes as a lightweight invalidation signal.
     * Emits the table name whenever a remote update arrives so the app schedules a delta pull.
     */
    fun observeInvalidations(accessToken: String, familyId: String? = null): Flow<String> = callbackFlow {
        val cfg = SupabaseConfig.current
        if (!cfg.isConfigured) {
            close()
            return@callbackFlow
        }

        val wsUrl = SupabaseConfig.realtimeWebSocketUrl(cfg.url)
        val request = Request.Builder().url(wsUrl).build()
        val socket = httpClient.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                val filterObj = JSONObject().put("event", "*").put("schema", "public")
                if (!familyId.isNullOrBlank()) {
                    filterObj.put("filter", "family_id=eq.$familyId")
                }
                val joinMsg = JSONObject()
                    .put("topic", "realtime:public")
                    .put("event", "phx_join")
                    .put(
                        "payload",
                        JSONObject()
                            .put("config", JSONObject().put("postgres_changes", JSONArray().put(filterObj)))
                            .put("access_token", accessToken)
                    )
                    .put("ref", "1")
                webSocket.send(joinMsg.toString())
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    val obj = JSONObject(text)
                    val event = obj.optString("event", "")
                    if (event == "postgres_changes") {
                        val table = obj.optJSONObject("payload")
                            ?.optJSONObject("data")
                            ?.optString("table", "")
                            .orEmpty()
                        if (table.isNotBlank()) trySend(table)
                    }
                } catch (_: Exception) {
                    // Ignore malformed heartbeat frames
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                close()
            }
        })

        awaitClose {
            socket.close(1000, "Lifecycle closed")
        }
    }

    private fun executeVoid(request: Request) {
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                val msg = extractSafeErrorMessage(response.code, response.body?.string().orEmpty())
                throw IOException(msg)
            }
        }
    }

    private fun executeString(request: Request): String {
        httpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException(extractSafeErrorMessage(response.code, raw))
            }
            return raw
        }
    }

    private fun parseSessionResponse(raw: String, fallbackPhoneMasked: String): CloudSession {
        val obj = JSONObject(raw)
        val accessToken = obj.optString("access_token", "")
        val refreshToken = obj.optString("refresh_token", "")
        val expiresIn = obj.optLong("expires_in", 3600L)
        val userObj = obj.optJSONObject("user")
        val userId = userObj?.optString("id", "").orEmpty()
        val rawPhone = userObj?.optString("phone", "").orEmpty()
        val rawEmail = userObj?.optString("email", "").orEmpty()
        val masked = when {
            rawPhone.isNotBlank() -> PhoneAuthManager.maskPhone(rawPhone)
            rawEmail.isNotBlank() -> PhoneAuthManager.maskEmail(rawEmail)
            else -> fallbackPhoneMasked
        }
        if (accessToken.isBlank() || userId.isBlank()) {
            throw IOException("Invalid auth response from Supabase.")
        }
        return CloudSession(
            accessToken = accessToken,
            refreshToken = refreshToken,
            userId = userId,
            phoneMasked = masked,
            expiresAtEpochSec = (System.currentTimeMillis() / 1000L) + expiresIn
        )
    }

    private fun extractSafeErrorMessage(code: Int, rawBody: String): String {
        val parsed = try {
            val obj = JSONObject(rawBody)
            obj.optString("msg")
                .ifBlank { obj.optString("error_description") }
                .ifBlank { obj.optString("message") }
                .ifBlank { obj.optString("error") }
        } catch (_: Exception) {
            ""
        }
        return when {
            code == 401 -> "Session expired or unauthorized (401)."
            code == 403 -> "Access denied by server security policy (403)."
            code == 429 -> "Too many requests. Please wait before retrying (429)."
            parsed.isNotBlank() -> parsed.take(180)
            else -> "Cloud request failed (HTTP $code)."
        }
    }
}
