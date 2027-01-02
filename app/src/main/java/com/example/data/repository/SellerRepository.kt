// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.data.repository

import com.example.data.local.SellerProductDao
import com.example.data.local.SellerProductEntity
import com.example.data.local.UserSession
import com.example.data.remote.DeleteSellerProductRpcRequest
import com.example.data.remote.ListSellerProductsRpcRequest
import com.example.data.remote.SellerProductDto
import com.example.data.remote.SupabaseClient
import com.example.data.remote.UpdateSellerProductImageRpcRequest
import com.example.data.remote.UpsertSellerProductRpcRequest
import kotlinx.coroutines.flow.Flow
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

enum class SellerProductFilter(val label: String) {
    ALL("All"),
    IN_STOCK("In Stock"),
    OUT_OF_STOCK("Out of Stock"),
    NEGOTIABLE("Negotiable"),
    FIXED_PRICE("Fixed Price"),
    UNSYNCED("Unsynced")
}

data class SellerInventoryStats(
    val totalProducts: Int = 0,
    val availableCount: Int = 0,
    val outOfStockCount: Int = 0,
    val negotiableCount: Int = 0,
    val unsyncedCount: Int = 0
)

fun computeSellerInventoryStats(products: List<SellerProductEntity>): SellerInventoryStats {
    var available = 0
    var outOfStock = 0
    var negotiable = 0
    var unsynced = 0
    for (p in products) {
        if (p.isAvailable && p.stockQuantity > 0) available++ else outOfStock++
        if (p.isNegotiable) negotiable++
        if (!p.isSynced) unsynced++
    }
    return SellerInventoryStats(
        totalProducts = products.size,
        availableCount = available,
        outOfStockCount = outOfStock,
        negotiableCount = negotiable,
        unsyncedCount = unsynced
    )
}

fun filterAndSortSellerProducts(
    products: List<SellerProductEntity>,
    query: String,
    filter: SellerProductFilter,
    categoryFilter: String = ""
): List<SellerProductEntity> {
    val q = query.trim()
    val cat = categoryFilter.trim()
    return products
        .asSequence()
        .filter { p ->
            when (filter) {
                SellerProductFilter.ALL -> true
                SellerProductFilter.IN_STOCK -> p.isAvailable && p.stockQuantity > 0
                SellerProductFilter.OUT_OF_STOCK -> !p.isAvailable || p.stockQuantity <= 0
                SellerProductFilter.NEGOTIABLE -> p.isNegotiable
                SellerProductFilter.FIXED_PRICE -> !p.isNegotiable
                SellerProductFilter.UNSYNCED -> !p.isSynced
            }
        }
        .filter { p ->
            cat.isEmpty() || p.category.equals(cat, ignoreCase = true)
        }
        .filter { p ->
            q.isEmpty() ||
                p.name.contains(q, ignoreCase = true) ||
                p.category.contains(q, ignoreCase = true) ||
                p.brandOrSpec.contains(q, ignoreCase = true) ||
                p.skuCode.contains(q, ignoreCase = true) ||
                p.description.contains(q, ignoreCase = true)
        }
        .sortedWith(compareByDescending<SellerProductEntity> { it.isAvailable && it.stockQuantity > 0 }
            .thenByDescending { it.updatedAt }
            .thenBy { it.name.lowercase(Locale.US) })
        .toList()
}

data class SellerProductDraft(
    val id: Long = 0L,
    val productUid: String = "",
    val name: String = "",
    val category: String = "General Building Materials",
    val brandOrSpec: String = "",
    val skuCode: String = "",
    val description: String = "",
    val unitLabel: String = "piece",
    val priceNgn: Double = 0.0,
    val stockQuantity: Int = 0,
    val isAvailable: Boolean = true,
    val isNegotiable: Boolean = false,
    val minOrderQuantity: Int = 1,
    val imageUrl: String = "",
    val createdAt: Long = 0L
)

class SellerRepository(private val dao: SellerProductDao) {

    fun observeProducts(sellerUserId: String): Flow<List<SellerProductEntity>> =
        dao.observeProductsForSeller(sellerUserId)

    suspend fun saveProduct(
        session: UserSession,
        draft: SellerProductDraft
    ): Result<SellerProductEntity> {
        val cleanName = draft.name.trim()
        if (cleanName.isBlank()) {
            return Result.failure(IllegalArgumentException("Product name is required."))
        }
        if (draft.priceNgn < 0.0 || draft.priceNgn.isNaN()) {
            return Result.failure(IllegalArgumentException("Enter a valid product price."))
        }
        val now = System.currentTimeMillis()
        val uid = draft.productUid.trim().ifBlank { UUID.randomUUID().toString() }
        val existing = if (draft.id > 0L) dao.getProductByUid(uid) else dao.getProductByUid(uid)
        val localEntity = SellerProductEntity(
            id = existing?.id ?: draft.id,
            productUid = uid,
            sellerUserId = session.userId,
            name = cleanName,
            category = draft.category.trim().ifBlank { "General Building Materials" },
            brandOrSpec = draft.brandOrSpec.trim(),
            skuCode = draft.skuCode.trim(),
            description = draft.description.trim(),
            unitLabel = draft.unitLabel.trim().ifBlank { "piece" },
            priceNgn = draft.priceNgn.coerceAtLeast(0.0),
            stockQuantity = draft.stockQuantity.coerceAtLeast(0),
            isAvailable = draft.isAvailable,
            isNegotiable = draft.isNegotiable,
            minOrderQuantity = draft.minOrderQuantity.coerceAtLeast(1),
            imageUrl = draft.imageUrl.trim().ifBlank { existing?.imageUrl.orEmpty() },
            createdAt = existing?.createdAt ?: if (draft.createdAt > 0L) draft.createdAt else now,
            updatedAt = now,
            isSynced = false
        )
        val insertedId = dao.upsertProduct(localEntity)
        val saved = localEntity.copy(id = if (localEntity.id > 0L) localEntity.id else insertedId)
        val synced = pushProductToSupabase(session, saved)
        return Result.success(synced)
    }

    suspend fun updateProductImage(
        session: UserSession,
        productUid: String,
        imageUrl: String
    ): Result<String> {
        val cleanUrl = imageUrl.trim()
        if (cleanUrl.isNotEmpty() && !cleanUrl.startsWith("https://", ignoreCase = true)) {
            return Result.failure(IllegalArgumentException("Image URL must start with https://"))
        }
        val now = System.currentTimeMillis()
        dao.updateProductImage(productUid, cleanUrl, now, isSynced = false)
        val api = SupabaseClient.api
        if (api != null && session.authSource == "SUPABASE" && session.sessionToken.isNotBlank()) {
            try {
                val resp = api.updateSellerProductImage(
                    UpdateSellerProductImageRpcRequest(
                        userId = session.userId,
                        sessionToken = session.sessionToken,
                        productUid = productUid,
                        imageUrl = cleanUrl
                    )
                )
                if (resp.isSuccessful) {
                    dao.markProductSynced(productUid, now)
                } else {
                    return Result.failure(IllegalStateException(parseError(resp.errorBody()?.string()).ifBlank { "Saved locally; cloud photo sync failed." }))
                }
            } catch (_: Exception) {
                return Result.success(cleanUrl)
            }
        }
        return Result.success(cleanUrl)
    }

    suspend fun quickUpdateProduct(
        session: UserSession,
        product: SellerProductEntity,
        priceNgn: Double,
        stockQuantity: Int,
        isAvailable: Boolean,
        isNegotiable: Boolean
    ): Result<SellerProductEntity> {
        if (priceNgn < 0.0 || priceNgn.isNaN()) {
            return Result.failure(IllegalArgumentException("Enter a valid price."))
        }
        val now = System.currentTimeMillis()
        val safeQty = stockQuantity.coerceAtLeast(0)
        dao.updatePriceAndAvailability(
            productUid = product.productUid,
            priceNgn = priceNgn,
            stockQuantity = safeQty,
            isAvailable = isAvailable,
            isNegotiable = isNegotiable,
            updatedAt = now
        )
        val updated = product.copy(
            priceNgn = priceNgn,
            stockQuantity = safeQty,
            isAvailable = isAvailable,
            isNegotiable = isNegotiable,
            updatedAt = now,
            isSynced = false
        )
        val synced = pushProductToSupabase(session, updated)
        return Result.success(synced)
    }

    suspend fun deleteProduct(session: UserSession, product: SellerProductEntity): Result<Boolean> {
        val api = SupabaseClient.api
        if (api != null && session.authSource == "SUPABASE" && session.sessionToken.isNotBlank()) {
            try {
                val resp = api.deleteMySellerProduct(
                    DeleteSellerProductRpcRequest(
                        userId = session.userId,
                        sessionToken = session.sessionToken,
                        productUid = product.productUid
                    )
                )
                if (!resp.isSuccessful && resp.code() in 400..499) {
                    val err = parseError(resp.errorBody()?.string())
                    if (!err.contains("not found", ignoreCase = true) && !err.contains("schema cache", ignoreCase = true)) {
                        return Result.failure(IllegalStateException(err.ifBlank { "Unable to remove product from directory." }))
                    }
                }
            } catch (_: Exception) {
                // Local removal proceeds; seller can re-sync later
            }
        }
        dao.deleteProductByUid(product.productUid)
        return Result.success(true)
    }

    suspend fun syncProductsFromServer(session: UserSession): Result<Int> {
        val api = SupabaseClient.api ?: return Result.success(0)
        if (session.authSource != "SUPABASE" || session.sessionToken.isBlank()) {
            return Result.success(0)
        }
        // Push local unsynced edits first so local price/stock changes are not overwritten
        val unsynced = dao.getUnsyncedProducts(session.userId)
        for (item in unsynced) {
            pushProductToSupabase(session, item)
        }
        return try {
            val resp = api.listMySellerProducts(
                ListSellerProductsRpcRequest(
                    userId = session.userId,
                    sessionToken = session.sessionToken
                )
            )
            val body = resp.body()
            if (resp.isSuccessful && body != null) {
                val localByUid = dao.getProductsForSellerOnce(session.userId).associateBy { it.productUid }
                val entities = body.map { dto ->
                    val existing = localByUid[dto.productUid]
                    dto.toEntity(existingId = existing?.id ?: 0L)
                }
                if (entities.isNotEmpty()) {
                    dao.upsertProducts(entities)
                }
                Result.success(entities.size)
            } else {
                val err = parseError(resp.errorBody()?.string())
                Result.failure(IllegalStateException(err.ifBlank { "Could not sync shop products (${resp.code()})." }))
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Offline mode — showing saved shop inventory (${e.message ?: "no network"})."))
        }
    }

    private suspend fun pushProductToSupabase(
        session: UserSession,
        product: SellerProductEntity
    ): SellerProductEntity {
        val api = SupabaseClient.api ?: return product
        if (session.authSource != "SUPABASE" || session.sessionToken.isBlank()) return product
        return try {
            val resp = api.upsertMySellerProduct(
                UpsertSellerProductRpcRequest(
                    userId = session.userId,
                    sessionToken = session.sessionToken,
                    productUid = product.productUid,
                    name = product.name,
                    category = product.category,
                    brandOrSpec = product.brandOrSpec,
                    skuCode = product.skuCode,
                    description = product.description,
                    unitLabel = product.unitLabel,
                    priceNgn = product.priceNgn,
                    stockQuantity = product.stockQuantity,
                    isAvailable = product.isAvailable,
                    isNegotiable = product.isNegotiable,
                    minOrderQuantity = product.minOrderQuantity
                )
            )
            val dto = resp.body()?.firstOrNull()
            if (resp.isSuccessful && dto != null) {
                val syncedAt = parseIsoUtc(dto.updatedAtIso) ?: product.updatedAt
                if (product.imageUrl.isNotBlank() && product.imageUrl != dto.imageUrl.orEmpty()) {
                    runCatching {
                        api.updateSellerProductImage(
                            UpdateSellerProductImageRpcRequest(
                                userId = session.userId,
                                sessionToken = session.sessionToken,
                                productUid = product.productUid,
                                imageUrl = product.imageUrl
                            )
                        )
                    }
                }
                dao.markProductSynced(product.productUid, syncedAt)
                product.copy(isSynced = true, updatedAt = syncedAt)
            } else {
                product
            }
        } catch (_: Exception) {
            product
        }
    }

    private fun SellerProductDto.toEntity(existingId: Long): SellerProductEntity {
        val now = System.currentTimeMillis()
        val created = parseIsoUtc(createdAtIso) ?: now
        val updated = parseIsoUtc(updatedAtIso) ?: created
        return SellerProductEntity(
            id = existingId,
            productUid = productUid,
            sellerUserId = sellerUserId,
            name = name,
            category = category,
            brandOrSpec = brandOrSpec.orEmpty(),
            skuCode = skuCode.orEmpty(),
            description = description.orEmpty(),
            unitLabel = unitLabel.orEmpty().ifBlank { "piece" },
            priceNgn = priceNgn.coerceAtLeast(0.0),
            stockQuantity = stockQuantity.coerceAtLeast(0),
            isAvailable = isAvailable,
            isNegotiable = isNegotiable,
            minOrderQuantity = minOrderQuantity.coerceAtLeast(1),
            imageUrl = imageUrl.orEmpty(),
            createdAt = created,
            updatedAt = updated,
            isSynced = true
        )
    }

    private fun parseError(rawBody: String?): String {
        if (rawBody.isNullOrBlank()) return ""
        return try {
            val obj = JSONObject(rawBody)
            obj.optString("message").ifBlank { obj.optString("error_description") }
        } catch (_: Exception) {
            rawBody.take(160)
        }
    }

    private fun parseIsoUtc(iso: String?): Long? {
        if (iso.isNullOrBlank()) return null
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSSSSXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'"
        )
        for (pattern in patterns) {
            try {
                val fmt = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val parsed = fmt.parse(iso)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
            }
        }
        return null
    }
}
