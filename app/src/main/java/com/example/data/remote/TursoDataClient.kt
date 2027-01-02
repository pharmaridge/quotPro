// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.data.remote

import com.example.BuildConfig
import com.example.data.local.UserSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Optional zero-secret-leak Turso DB (libSQL) Gateway client via Cloudflare Worker (`sitesabi-turso-api`).
 * Route paths, query params, headers, and JSON payloads match `cloudflare-turso-worker/worker.js` 1:1:
 *  - GET  /materials?state=&lga=&market=&category=&search=&sellerUserId=&availableOnly=&negotiableOnly=&sortBy=
 *  - GET  /ratings?targetType=&targetId=&limit=
 *  - GET  /ratings/me?targetType=&targetId=&deviceId=
 *  - POST /ratings (body: target_type, target_id, device_id, rater_name, rating, comment, target_label)
 *  - GET  /price-changes?keyword=&state=&limit= (headers: x-user-id, x-session-token)
 *
 * When `BuildConfig.TURSO_API_ENDPOINT` is blank/placeholder, callers transparently fall back to Supabase RPCs.
 */
object TursoDataClient {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    internal fun cleanEndpoint(raw: String = BuildConfig.TURSO_API_ENDPOINT): String {
        val trimmed = raw.trim().trimEnd('/')
        return if (trimmed.isEmpty() || trimmed.startsWith("YOUR_", ignoreCase = true) || !trimmed.startsWith("https://", ignoreCase = true)) {
            ""
        } else {
            trimmed
        }
    }

    fun isConfigured(): Boolean = cleanEndpoint().isNotEmpty()

    private fun encodeParam(value: String?): String =
        URLEncoder.encode(value.orEmpty(), "UTF-8")

    private fun buildQuery(params: Map<String, String?>): String =
        params.entries
            .filter { !it.value.isNullOrBlank() }
            .joinToString("&") { "${it.key}=${encodeParam(it.value)}" }

    suspend fun getPublicProducts(
        state: String? = null,
        lga: String? = null,
        marketOrPlaza: String? = null,
        category: String? = null,
        search: String? = null,
        availableOnly: Boolean = false,
        negotiableOnly: Boolean = false,
        sellerUserId: String? = null,
        sortBy: String = "BEST"
    ): Result<JSONArray>? {
        val base = cleanEndpoint()
        if (base.isEmpty()) return null
        val qs = buildQuery(
            mapOf(
                "state" to state,
                "lga" to lga,
                "market" to marketOrPlaza,
                "category" to category,
                "search" to search,
                "availableOnly" to if (availableOnly) "true" else null,
                "negotiableOnly" to if (negotiableOnly) "true" else null,
                "sellerUserId" to sellerUserId,
                "sortBy" to sortBy.uppercase()
            )
        )
        return executeGetArray("$base/materials" + if (qs.isNotEmpty()) "?$qs" else "")
    }

    suspend fun getRatings(
        targetType: String,
        targetId: String,
        limit: Int = 30
    ): Result<JSONArray>? {
        val base = cleanEndpoint()
        if (base.isEmpty()) return null
        val qs = buildQuery(
            mapOf(
                "targetType" to targetType.uppercase(),
                "targetId" to targetId,
                "limit" to limit.coerceIn(1, 100).toString()
            )
        )
        return executeGetArray("$base/ratings?$qs")
    }

    suspend fun getMyRating(
        targetType: String,
        targetId: String,
        deviceId: String,
        session: UserSession? = null
    ): Result<JSONArray>? {
        val base = cleanEndpoint()
        if (base.isEmpty()) return null
        val qs = buildQuery(
            mapOf(
                "targetType" to targetType.uppercase(),
                "targetId" to targetId,
                "deviceId" to deviceId
            )
        )
        return executeGetArray("$base/ratings/me?$qs", session = session)
    }

    suspend fun submitRating(
        targetType: String,
        targetId: String,
        deviceId: String,
        raterName: String,
        rating: Int,
        comment: String,
        targetLabel: String = "",
        session: UserSession? = null
    ): Result<JSONObject>? {
        val base = cleanEndpoint()
        if (base.isEmpty()) return null
        val payload = JSONObject().apply {
            put("target_type", targetType.uppercase())
            put("target_id", targetId)
            put("device_id", deviceId)
            put("rater_name", raterName)
            put("rating", rating.coerceIn(1, 5))
            put("comment", comment.trim())
            put("target_label", targetLabel.trim())
        }
        return executePostObject("$base/ratings", payload, session = session)
    }

    suspend fun getMatchingPriceChanges(
        session: UserSession,
        keyword: String? = null,
        state: String? = null,
        limit: Int = 30
    ): Result<JSONArray>? {
        val base = cleanEndpoint()
        if (base.isEmpty()) return null
        val qs = buildQuery(
            mapOf(
                "keyword" to keyword,
                "state" to state,
                "limit" to limit.coerceIn(1, 100).toString()
            )
        )
        return executeGetArray(
            url = "$base/price-changes" + if (qs.isNotEmpty()) "?$qs" else "",
            session = session
        )
    }

    class TursoHttpException(val statusCode: Int, message: String) : IllegalStateException(message)

    private suspend fun executeGetArray(url: String, session: UserSession? = null): Result<JSONArray> =
        withContext(Dispatchers.IO) {
            runCatching {
                val reqBuilder = Request.Builder().url(url).get()
                if (session != null && session.userId.isNotBlank() && session.sessionToken.isNotBlank()) {
                    reqBuilder.header("x-user-id", session.userId)
                    reqBuilder.header("x-session-token", session.sessionToken)
                }
                httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        val msg = runCatching { JSONObject(raw).optString("error") }.getOrDefault("")
                        throw TursoHttpException(resp.code, msg.ifBlank { "Turso request failed (${resp.code})." })
                    }
                    val trimmed = raw.trim()
                    if (trimmed.startsWith("[")) {
                        JSONArray(trimmed)
                    } else {
                        JSONObject(trimmed).optJSONArray("items") ?: JSONArray()
                    }
                }
            }
        }

    private suspend fun executePostObject(
        url: String,
        body: JSONObject,
        session: UserSession?
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        runCatching {
            val reqBuilder = Request.Builder()
                .url(url)
                .post(body.toString().toRequestBody(jsonMediaType))
            if (session != null && session.userId.isNotBlank() && session.sessionToken.isNotBlank()) {
                reqBuilder.header("x-user-id", session.userId)
                reqBuilder.header("x-session-token", session.sessionToken)
            }
            httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val msg = runCatching { JSONObject(raw).optString("error") }.getOrDefault("")
                    throw TursoHttpException(resp.code, msg.ifBlank { "Turso write failed (${resp.code})." })
                }
                if (raw.isBlank()) JSONObject() else JSONObject(raw)
            }
        }
    }
}
