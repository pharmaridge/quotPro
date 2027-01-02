// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.data.repository

import com.example.data.local.UserSession
import com.example.data.remote.BulkSellerProductItemDto
import com.example.data.remote.BulkUpsertSellerProductsResponseDto
import com.example.data.remote.BulkUpsertSellerProductsRpcRequest
import com.example.data.remote.DeleteFlashDealRpcRequest
import com.example.data.remote.DeletePriceAlertRpcRequest
import com.example.data.remote.FlashDealDto
import com.example.data.remote.ListMatchingPriceChangesRpcRequest
import com.example.data.remote.ListMyFlashDealsRpcRequest
import com.example.data.remote.ListMyPriceAlertsRpcRequest
import com.example.data.remote.PriceAlertDto
import com.example.data.remote.PriceChangeEventDto
import com.example.data.remote.PublicListActiveFlashDealsRpcRequest
import com.example.data.remote.SupabaseClient
import com.example.data.remote.TursoDataClient
import com.example.data.remote.UpsertFlashDealRpcRequest
import com.example.data.remote.UpsertPriceAlertRpcRequest
import com.example.domain.model.SiteSabiPlanEntitlements
import org.json.JSONObject

class PlanEntitlementRepository {

    private fun parseError(raw: String?, fallback: String): String {
        if (raw.isNullOrBlank()) return fallback
        return runCatching {
            val obj = JSONObject(raw)
            obj.optString("message").takeIf { it.isNotBlank() }
                ?: obj.optString("error").takeIf { it.isNotBlank() }
                ?: fallback
        }.getOrDefault(fallback)
    }

    suspend fun bulkImportSellerCsv(
        session: UserSession,
        rawCsv: String
    ): Result<BulkUpsertSellerProductsResponseDto> {
        val api = SupabaseClient.api ?: return Result.failure(IllegalStateException("Cloud server is not connected."))
        val parsed = SiteSabiPlanEntitlements.parseBulkPriceCsv(rawCsv)
        if (parsed.isEmpty()) {
            return Result.failure(IllegalArgumentException("No valid product rows found in CSV."))
        }
        val dtoItems = parsed.map { row ->
            BulkSellerProductItemDto(
                name = row.name,
                category = row.category,
                brandOrSpec = row.brandOrSpec,
                skuCode = row.skuCode,
                unitLabel = row.unitLabel,
                priceNgn = row.priceNgn,
                stockQuantity = row.stockQuantity,
                isAvailable = row.isAvailable,
                isNegotiable = row.isNegotiable
            )
        }
        return runCatching {
            val res = api.bulkUpsertSellerProducts(
                BulkUpsertSellerProductsRpcRequest(
                    userId = session.userId,
                    sessionToken = session.sessionToken,
                    items = dtoItems
                )
            )
            if (!res.isSuccessful) {
                throw IllegalStateException(parseError(res.errorBody()?.string(), "Bulk import failed."))
            }
            res.body()?.firstOrNull() ?: BulkUpsertSellerProductsResponseDto()
        }
    }

    suspend fun listMyPriceAlerts(session: UserSession): Result<List<PriceAlertDto>> {
        val api = SupabaseClient.api ?: return Result.failure(IllegalStateException("Cloud server is not connected."))
        return runCatching {
            val res = api.listMyPriceAlerts(
                ListMyPriceAlertsRpcRequest(session.userId, session.sessionToken)
            )
            if (!res.isSuccessful) {
                throw IllegalStateException(parseError(res.errorBody()?.string(), "Could not load price alerts."))
            }
            res.body().orEmpty()
        }
    }

    suspend fun upsertPriceAlert(
        session: UserSession,
        alertUid: String = "",
        keyword: String,
        category: String = "",
        state: String = "",
        lga: String = "",
        targetMaxPriceNgn: Double? = null
    ): Result<PriceAlertDto> {
        val api = SupabaseClient.api ?: return Result.failure(IllegalStateException("Cloud server is not connected."))
        return runCatching {
            val res = api.upsertPriceAlert(
                UpsertPriceAlertRpcRequest(
                    userId = session.userId,
                    sessionToken = session.sessionToken,
                    alertUid = alertUid,
                    materialKeyword = keyword.trim(),
                    category = category.trim(),
                    state = state.trim(),
                    lga = lga.trim(),
                    targetMaxPriceNgn = targetMaxPriceNgn
                )
            )
            if (!res.isSuccessful) {
                throw IllegalStateException(parseError(res.errorBody()?.string(), "Could not save price alert."))
            }
            res.body()?.firstOrNull() ?: throw IllegalStateException("Price alert was not saved.")
        }
    }

    suspend fun deletePriceAlert(session: UserSession, alertUid: String): Result<Boolean> {
        val api = SupabaseClient.api ?: return Result.failure(IllegalStateException("Cloud server is not connected."))
        return runCatching {
            val res = api.deletePriceAlert(
                DeletePriceAlertRpcRequest(session.userId, session.sessionToken, alertUid)
            )
            if (!res.isSuccessful) {
                throw IllegalStateException(parseError(res.errorBody()?.string(), "Could not delete alert."))
            }
            res.body() ?: true
        }
    }

    suspend fun listMatchingPriceChanges(session: UserSession, limit: Int = 30): Result<List<PriceChangeEventDto>> {
        if (TursoDataClient.isConfigured()) {
            val tursoRes = TursoDataClient.getMatchingPriceChanges(session, limit = limit)
            if (tursoRes != null) {
                val err = tursoRes.exceptionOrNull()
                if (err is TursoDataClient.TursoHttpException && err.statusCode in 400..499) {
                    return Result.failure(IllegalStateException(err.message ?: "Upgrade to Pro to view price-change alerts."))
                }
                val arr = tursoRes.getOrNull()
                if (arr != null) {
                    val items = buildList {
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            add(
                                PriceChangeEventDto(
                                    id = o.optString("id"),
                                    productUid = o.optString("product_uid"),
                                    sellerUserId = o.optString("seller_user_id"),
                                    sellerBusinessName = o.optString("seller_business_name"),
                                    productName = o.optString("product_name"),
                                    category = o.optString("category"),
                                    state = o.optString("state"),
                                    lga = o.optString("lga"),
                                    oldPriceNgn = o.optDouble("old_price_ngn", 0.0),
                                    newPriceNgn = o.optDouble("new_price_ngn", 0.0),
                                    unitLabel = o.optString("unit_label", "piece"),
                                    changedAtIso = o.optString("changed_at")
                                )
                            )
                        }
                    }
                    return Result.success(items)
                }
            }
        }
        val api = SupabaseClient.api ?: return Result.failure(IllegalStateException("Cloud server is not connected."))
        return runCatching {
            val res = api.listMatchingPriceChanges(
                ListMatchingPriceChangesRpcRequest(session.userId, session.sessionToken, limit)
            )
            if (!res.isSuccessful) {
                throw IllegalStateException(parseError(res.errorBody()?.string(), "Could not load price changes."))
            }
            res.body().orEmpty()
        }
    }

    suspend fun listMyFlashDeals(session: UserSession): Result<List<FlashDealDto>> {
        val api = SupabaseClient.api ?: return Result.failure(IllegalStateException("Cloud server is not connected."))
        return runCatching {
            val res = api.listMyFlashDeals(
                ListMyFlashDealsRpcRequest(session.userId, session.sessionToken)
            )
            if (!res.isSuccessful) {
                throw IllegalStateException(parseError(res.errorBody()?.string(), "Could not load flash deals."))
            }
            res.body().orEmpty()
        }
    }

    suspend fun upsertFlashDeal(
        session: UserSession,
        dealUid: String = "",
        title: String,
        category: String,
        originalPriceNgn: Double,
        promoPriceNgn: Double,
        unitLabel: String,
        description: String,
        imageUrl: String,
        durationDays: Int = 7,
        isActive: Boolean = true
    ): Result<FlashDealDto> {
        val api = SupabaseClient.api ?: return Result.failure(IllegalStateException("Cloud server is not connected."))
        return runCatching {
            val res = api.upsertFlashDeal(
                UpsertFlashDealRpcRequest(
                    userId = session.userId,
                    sessionToken = session.sessionToken,
                    dealUid = dealUid,
                    title = title.trim(),
                    category = category.trim().ifEmpty { "General Building Materials" },
                    originalPriceNgn = originalPriceNgn.coerceAtLeast(0.0),
                    promoPriceNgn = promoPriceNgn.coerceAtLeast(0.0),
                    unitLabel = unitLabel.trim().ifEmpty { "unit" },
                    description = description.trim(),
                    imageUrl = imageUrl.trim(),
                    durationDays = durationDays.coerceIn(1, 90),
                    isActive = isActive
                )
            )
            if (!res.isSuccessful) {
                throw IllegalStateException(parseError(res.errorBody()?.string(), "Could not save flash deal."))
            }
            res.body()?.firstOrNull() ?: throw IllegalStateException("Flash deal was not saved.")
        }
    }

    suspend fun deleteFlashDeal(session: UserSession, dealUid: String): Result<Boolean> {
        val api = SupabaseClient.api ?: return Result.failure(IllegalStateException("Cloud server is not connected."))
        return runCatching {
            val res = api.deleteFlashDeal(
                DeleteFlashDealRpcRequest(session.userId, session.sessionToken, dealUid)
            )
            if (!res.isSuccessful) {
                throw IllegalStateException(parseError(res.errorBody()?.string(), "Could not delete flash deal."))
            }
            res.body() ?: true
        }
    }

    suspend fun listActiveFlashDeals(
        state: String? = null,
        category: String? = null,
        sellerUserId: String? = null
    ): Result<List<FlashDealDto>> {
        val api = SupabaseClient.api ?: return Result.success(emptyList())
        return runCatching {
            val res = api.publicListActiveFlashDeals(
                PublicListActiveFlashDealsRpcRequest(
                    state = state?.takeIf { it.isNotBlank() },
                    category = category?.takeIf { it.isNotBlank() },
                    sellerUserId = sellerUserId?.takeIf { it.isNotBlank() }
                )
            )
            if (!res.isSuccessful) {
                throw IllegalStateException(parseError(res.errorBody()?.string(), "Could not load active flash deals."))
            }
            res.body().orEmpty()
        }
    }
}
