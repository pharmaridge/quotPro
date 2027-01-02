// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.data.repository

import com.example.data.local.DirectoryRatingDao
import com.example.data.local.DirectoryRatingEntity
import com.example.data.local.SessionPreferences
import com.example.data.local.UserSession
import com.example.data.remote.GetDeviceRaterProfileRpcRequest
import com.example.data.remote.GetMyDirectoryRatingRpcRequest
import com.example.data.remote.ListDirectoryRatingsRpcRequest
import com.example.data.remote.PublicDirectoryProductDto
import com.example.data.remote.PublicDirectoryProductsRpcRequest
import com.example.data.remote.PublicDirectoryProviderDto
import com.example.data.remote.PublicDirectoryProvidersRpcRequest
import com.example.data.remote.SubmitDirectoryRatingRpcRequest
import com.example.data.remote.SupabaseClient
import com.example.data.remote.TursoDataClient
import com.example.domain.model.DirectoryMarketProduct
import com.example.domain.model.DirectoryProvider
import com.example.domain.model.DirectoryRatingReview
import com.example.domain.model.MarketProductSortMode
import com.example.domain.model.MyExistingRating
import com.example.domain.model.RatingSubmissionResult
import com.example.domain.model.RatingTargetType
import com.example.domain.model.checkSingleRatingOwnershipConflict
import com.example.domain.model.ratingTargetKey
import com.example.domain.model.sortMarketProductsForPicker
import com.example.domain.model.validateRatingSubmission
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

class DirectoryRatingRepository(
    private val ratingDao: DirectoryRatingDao,
    private val sessionPrefs: SessionPreferences
) {

    suspend fun getOrCreateDeviceId(): String = sessionPrefs.getOrCreateDeviceId()

    suspend fun getSavedRaterName(): String {
        val local = sessionPrefs.getRaterDisplayName().trim()
        if (local.isNotBlank()) return local
        val api = SupabaseClient.api ?: return ""
        return try {
            val deviceId = sessionPrefs.getOrCreateDeviceId()
            val response = api.getDeviceRaterProfile(GetDeviceRaterProfileRpcRequest(deviceId = deviceId))
            val remoteName = response.body()?.firstOrNull()?.displayName?.trim().orEmpty()
            if (response.isSuccessful && remoteName.isNotBlank()) {
                sessionPrefs.saveRaterDisplayName(remoteName)
            }
            remoteName
        } catch (_: Exception) {
            ""
        }
    }

    suspend fun fetchDirectoryLocations(
        state: String? = null,
        lga: String? = null
    ): List<com.example.data.remote.DirectoryLocationSummaryDto> {
        val api = SupabaseClient.api ?: return emptyList()
        return runCatching {
            val response = api.publicDirectoryLocations(
                com.example.data.remote.PublicDirectoryLocationsRpcRequest(
                    state = state?.trim()?.takeIf { it.isNotEmpty() },
                    lga = lga?.trim()?.takeIf { it.isNotEmpty() }
                )
            )
            if (response.isSuccessful) response.body().orEmpty() else emptyList()
        }.getOrDefault(emptyList())
    }

    suspend fun fetchProviders(
        roleFilter: String = "ALL",
        state: String? = null,
        lga: String? = null,
        marketOrPlaza: String? = null,
        category: String? = null,
        search: String? = null
    ): Pair<List<DirectoryProvider>, Boolean> {
        val api = SupabaseClient.api
        if (api != null) {
            try {
                val response = api.publicDirectoryProviders(
                    PublicDirectoryProvidersRpcRequest(
                        role = roleFilter.takeIf { it.isNotBlank() && !it.equals("ALL", true) },
                        state = state?.trim()?.takeIf { it.isNotEmpty() },
                        lga = lga?.trim()?.takeIf { it.isNotEmpty() },
                        marketOrPlaza = marketOrPlaza?.trim()?.takeIf { it.isNotEmpty() },
                        category = category?.trim()?.takeIf { it.isNotEmpty() },
                        search = search?.trim()?.takeIf { it.isNotEmpty() }
                    )
                )
                if (response.isSuccessful) {
                    val items = response.body().orEmpty()
                        .map { it.toDomain() }
                        .sortedWith(
                            compareBy<DirectoryProvider> { if (it.isPremium) 0 else 1 }
                                .thenByDescending { it.avgRating }
                                .thenByDescending { it.ratingCount }
                                .thenBy { it.displayTitle.lowercase(Locale.getDefault()) }
                        )
                    return items to true
                }
            } catch (_: Exception) {
                // Fall back to local offline accounts below
            }
        }

        val cachedRatings = ratingDao.getAllCachedRatingsOnce()
        val localAccounts = ratingDao.getLocalDirectoryAccounts()
        val needle = search?.trim()?.lowercase(Locale.getDefault()).orEmpty()
        val stateNorm = state?.trim()?.lowercase(Locale.getDefault()).orEmpty()
        val lgaNorm = lga?.trim()?.lowercase(Locale.getDefault()).orEmpty()
        val marketNorm = marketOrPlaza?.trim()?.lowercase(Locale.getDefault()).orEmpty()
        val catNorm = category?.trim()?.lowercase(Locale.getDefault()).orEmpty()
        val roleNorm = roleFilter.trim().uppercase(Locale.US)
        val localProducts = ratingDao.getAllLocalSellerProducts()

        val mapped = localAccounts.mapNotNull { account ->
            val roleMatches = when (roleNorm) {
                "", "ALL" -> true
                "PRO" -> account.role == "ARTISAN" || account.role == "SITE_ENGINEER"
                else -> account.role.equals(roleNorm, ignoreCase = true)
            }
            if (!roleMatches) return@mapNotNull null
            if (stateNorm.isNotEmpty() && !account.state.equals(stateNorm, ignoreCase = true)) return@mapNotNull null
            if (lgaNorm.isNotEmpty() && !account.lga.equals(lgaNorm, ignoreCase = true)) return@mapNotNull null
            if (marketNorm.isNotEmpty() && !account.marketOrPlaza.lowercase(Locale.getDefault()).contains(marketNorm)) return@mapNotNull null
            if (catNorm.isNotEmpty()) {
                val haystack = if (account.role == "SELLER") account.productCategories else account.allowedVerticals
                if (!haystack.lowercase(Locale.getDefault()).contains(catNorm)) return@mapNotNull null
            }
            if (needle.isNotEmpty()) {
                val combined = listOf(
                    account.businessName,
                    account.fullName,
                    account.attendantName,
                    account.shopNumber,
                    account.businessAddress,
                    account.marketOrPlaza,
                    account.lga,
                    account.state,
                    account.allowedVerticals,
                    account.productCategories
                ).joinToString(" ").lowercase(Locale.getDefault())
                if (!combined.contains(needle)) return@mapNotNull null
            }

            val targetType = if (account.role == "SELLER") "SELLER" else "PROVIDER"
            val ratingRows = cachedRatings.filter { it.targetType == targetType && it.targetId == account.id }
            val avg = if (ratingRows.isNotEmpty()) ratingRows.map { it.rating }.average() else 0.0
            val count = ratingRows.size
            val sellerItems = if (account.role == "SELLER") localProducts.filter { it.sellerUserId == account.id } else emptyList()

            DirectoryProvider(
                id = account.id,
                role = account.role,
                fullName = account.fullName,
                attendantName = account.attendantName,
                businessName = account.businessName,
                shopNumber = account.shopNumber,
                businessPhone = account.businessPhone,
                contactNumbers = account.contactNumbers,
                contactEmail = account.contactEmail,
                businessAddress = account.businessAddress,
                state = account.state,
                lga = account.lga,
                marketOrPlaza = account.marketOrPlaza,
                allowedVerticals = if (account.role == "SELLER") "" else account.allowedVerticals,
                productCategories = account.productCategories,
                latitude = account.latitude,
                longitude = account.longitude,
                productCount = sellerItems.size,
                availableProductCount = sellerItems.count { it.isAvailable && it.stockQuantity > 0 },
                avgRating = avg,
                ratingCount = count,
                planTier = account.planTier,
                logoUrl = account.logoUrl,
                whatsappNumber = account.whatsappNumber.ifBlank { account.businessPhone }
            )
        }.sortedWith(
            compareBy<DirectoryProvider> { if (it.isPremium) 0 else 1 }
                .thenByDescending { it.avgRating }
                .thenByDescending { it.ratingCount }
                .thenBy { it.displayTitle.lowercase(Locale.getDefault()) }
        )
        return mapped to false
    }

    suspend fun fetchMarketProducts(
        state: String? = null,
        lga: String? = null,
        marketOrPlaza: String? = null,
        category: String? = null,
        availableOnly: Boolean = false,
        negotiableOnly: Boolean = false,
        search: String? = null,
        sellerUserId: String? = null,
        sortMode: MarketProductSortMode = MarketProductSortMode.BEST_VALUE
    ): Pair<List<DirectoryMarketProduct>, Boolean> {
        if (TursoDataClient.isConfigured()) {
            val tursoRes = TursoDataClient.getPublicProducts(
                state = state,
                lga = lga,
                marketOrPlaza = marketOrPlaza,
                category = category,
                search = search,
                availableOnly = availableOnly,
                negotiableOnly = negotiableOnly,
                sellerUserId = sellerUserId,
                sortBy = sortMode.wireValue
            )
            val tursoArr = tursoRes?.getOrNull()
            if (tursoArr != null) {
                val mapped = buildList {
                    for (i in 0 until tursoArr.length()) {
                        val obj = tursoArr.optJSONObject(i) ?: continue
                        val prodUid = obj.optString("product_uid").trim()
                        val prodName = obj.optString("name").trim()
                        if (prodUid.isEmpty() || prodName.isEmpty()) continue
                        val phone = obj.optString("business_phone").trim()
                        add(
                            DirectoryMarketProduct(
                                productUid = prodUid,
                                sellerUserId = obj.optString("seller_user_id").trim(),
                                sellerBusinessName = obj.optString("seller_business_name").trim(),
                                attendantName = obj.optString("attendant_name").trim(),
                                shopNumber = obj.optString("shop_number").trim(),
                                businessPhone = phone,
                                contactNumbers = obj.optString("contact_numbers").trim(),
                                contactEmail = obj.optString("contact_email").trim(),
                                businessAddress = obj.optString("business_address").trim(),
                                state = obj.optString("state").trim(),
                                lga = obj.optString("lga").trim(),
                                marketOrPlaza = obj.optString("market_or_plaza").trim(),
                                latitude = if (obj.isNull("latitude")) null else obj.optDouble("latitude"),
                                longitude = if (obj.isNull("longitude")) null else obj.optDouble("longitude"),
                                name = prodName,
                                category = obj.optString("category", "General Building Materials").trim(),
                                brandOrSpec = obj.optString("brand_or_spec").trim(),
                                skuCode = obj.optString("sku_code").trim(),
                                description = obj.optString("description").trim(),
                                unitLabel = obj.optString("unit_label", "piece").trim().ifBlank { "piece" },
                                priceNgn = obj.optDouble("price_ngn", 0.0),
                                stockQuantity = obj.optInt("stock_quantity", 0),
                                isAvailable = obj.optBoolean("is_available", true),
                                isNegotiable = obj.optBoolean("is_negotiable", false),
                                minOrderQuantity = obj.optInt("min_order_quantity", 1).coerceAtLeast(1),
                                productAvgRating = obj.optDouble("product_avg_rating", 0.0),
                                productRatingCount = obj.optInt("product_rating_count", 0),
                                sellerAvgRating = obj.optDouble("seller_avg_rating", 0.0),
                                sellerRatingCount = obj.optInt("seller_rating_count", 0),
                                updatedAtEpoch = parseIsoEpoch(obj.optString("updated_at").takeIf { it.isNotBlank() }),
                                planTier = SubscriptionPlanTier.fromWire(obj.optString("plan_tier")).wireValue,
                                sellerLogoUrl = obj.optString("seller_logo_url").trim(),
                                imageUrl = obj.optString("image_url").trim(),
                                whatsappNumber = obj.optString("whatsapp_number").trim().ifBlank { phone }
                            )
                        )
                    }
                }
                return sortMarketProductsForPicker(mapped, sortMode) to true
            }
        }

        val api = SupabaseClient.api
        if (api != null) {
            try {
                val request = PublicDirectoryProductsRpcRequest(
                    state = state?.trim()?.takeIf { it.isNotEmpty() },
                    lga = lga?.trim()?.takeIf { it.isNotEmpty() },
                    marketOrPlaza = marketOrPlaza?.trim()?.takeIf { it.isNotEmpty() },
                    category = category?.trim()?.takeIf { it.isNotEmpty() },
                    availableOnly = availableOnly,
                    negotiableOnly = negotiableOnly,
                    search = search?.trim()?.takeIf { it.isNotEmpty() },
                    sellerUserId = sellerUserId?.trim()?.takeIf { it.isNotEmpty() },
                    sortBy = sortMode.wireValue
                )
                var response = api.publicDirectoryProducts(request)
                // Graceful fallback if Supabase database hasn't been upgraded to 9-param signature yet
                if (!response.isSuccessful && response.code() == 404) {
                    val legacyParams = buildMap<String, Any?> {
                        put("p_state", request.state)
                        put("p_lga", request.lga)
                        put("p_market_or_plaza", request.marketOrPlaza)
                        put("p_category", request.category)
                        put("p_available_only", request.availableOnly)
                        put("p_negotiable_only", request.negotiableOnly)
                        put("p_search", request.search)
                        put("p_seller_user_id", request.sellerUserId)
                    }
                    response = api.publicDirectoryProductsWithParams(legacyParams)
                }
                if (response.isSuccessful) {
                    val mapped = response.body().orEmpty().map { it.toDomain() }
                    return sortMarketProductsForPicker(mapped, sortMode) to true
                }
            } catch (_: Exception) {
                // Fall back to local Room cache below
            }
        }

        val cachedRatings = ratingDao.getAllCachedRatingsOnce()
        val accountsById = ratingDao.getLocalDirectoryAccounts().associateBy { it.id }
        val products = ratingDao.getAllLocalSellerProducts()
        val needle = search?.trim()?.lowercase(Locale.getDefault()).orEmpty()
        val stateNorm = state?.trim()?.lowercase(Locale.getDefault()).orEmpty()
        val lgaNorm = lga?.trim()?.lowercase(Locale.getDefault()).orEmpty()
        val marketNorm = marketOrPlaza?.trim()?.lowercase(Locale.getDefault()).orEmpty()
        val catNorm = category?.trim()?.lowercase(Locale.getDefault()).orEmpty()

        val mapped = products.mapNotNull { sp ->
            val seller = accountsById[sp.sellerUserId]
            if (sellerUserId != null && sellerUserId.isNotBlank() && sp.sellerUserId != sellerUserId) return@mapNotNull null
            if (availableOnly && !(sp.isAvailable && sp.stockQuantity > 0)) return@mapNotNull null
            if (negotiableOnly && !sp.isNegotiable) return@mapNotNull null
            if (catNorm.isNotEmpty() && !sp.category.equals(catNorm, ignoreCase = true)) return@mapNotNull null
            if (stateNorm.isNotEmpty() && !(seller?.state.orEmpty().equals(stateNorm, ignoreCase = true))) return@mapNotNull null
            if (lgaNorm.isNotEmpty() && !(seller?.lga.orEmpty().equals(lgaNorm, ignoreCase = true))) return@mapNotNull null
            if (marketNorm.isNotEmpty() && !seller?.marketOrPlaza.orEmpty().lowercase(Locale.getDefault()).contains(marketNorm)) return@mapNotNull null
            if (needle.isNotEmpty()) {
                val combined = listOf(
                    sp.name,
                    sp.brandOrSpec,
                    sp.skuCode,
                    sp.description,
                    sp.category,
                    seller?.businessName.orEmpty(),
                    seller?.marketOrPlaza.orEmpty()
                ).joinToString(" ").lowercase(Locale.getDefault())
                if (!combined.contains(needle)) return@mapNotNull null
            }

            val prodRows = cachedRatings.filter { it.targetType == "PRODUCT" && it.targetId == sp.productUid }
            val sellerRows = cachedRatings.filter { it.targetType == "SELLER" && it.targetId == sp.sellerUserId }
            val prodAvg = if (prodRows.isNotEmpty()) prodRows.map { it.rating }.average() else 0.0
            val sellerAvg = if (sellerRows.isNotEmpty()) sellerRows.map { it.rating }.average() else 0.0

            DirectoryMarketProduct(
                productUid = sp.productUid,
                sellerUserId = sp.sellerUserId,
                sellerBusinessName = seller?.businessName?.ifBlank { seller.fullName } ?: "Local Seller",
                attendantName = seller?.attendantName.orEmpty(),
                shopNumber = seller?.shopNumber.orEmpty(),
                businessPhone = seller?.businessPhone.orEmpty(),
                contactNumbers = seller?.contactNumbers.orEmpty(),
                contactEmail = seller?.contactEmail.orEmpty(),
                businessAddress = seller?.businessAddress.orEmpty(),
                state = seller?.state.orEmpty(),
                lga = seller?.lga.orEmpty(),
                marketOrPlaza = seller?.marketOrPlaza.orEmpty(),
                latitude = seller?.latitude,
                longitude = seller?.longitude,
                name = sp.name,
                category = sp.category,
                brandOrSpec = sp.brandOrSpec,
                skuCode = sp.skuCode,
                description = sp.description,
                unitLabel = sp.unitLabel,
                priceNgn = sp.priceNgn,
                stockQuantity = sp.stockQuantity,
                isAvailable = sp.isAvailable,
                isNegotiable = sp.isNegotiable,
                minOrderQuantity = sp.minOrderQuantity,
                productAvgRating = prodAvg,
                productRatingCount = prodRows.size,
                sellerAvgRating = sellerAvg,
                sellerRatingCount = sellerRows.size,
                updatedAtEpoch = sp.updatedAt,
                planTier = seller?.planTier ?: "FREE",
                sellerLogoUrl = seller?.logoUrl.orEmpty(),
                imageUrl = sp.imageUrl,
                whatsappNumber = seller?.whatsappNumber?.ifBlank { seller.businessPhone }.orEmpty()
            )
        }
        return sortMarketProductsForPicker(mapped, sortMode) to false
    }

    suspend fun fetchRatingsForTarget(
        targetType: RatingTargetType,
        targetId: String
    ): List<DirectoryRatingReview> {
        if (TursoDataClient.isConfigured()) {
            val tursoArr = TursoDataClient.getRatings(targetType.wireValue, targetId, limit = 40)?.getOrNull()
            if (tursoArr != null) {
                ratingDao.clearSyncedRatingsForTarget(targetType.wireValue, targetId)
                val entities = buildList {
                    for (i in 0 until tursoArr.length()) {
                        val o = tursoArr.optJSONObject(i) ?: continue
                        val id = o.optString("id").trim()
                        if (id.isEmpty()) continue
                        add(
                            DirectoryRatingEntity(
                                id = id,
                                targetType = o.optString("target_type", targetType.wireValue),
                                targetId = o.optString("target_id", targetId),
                                raterDeviceHint = o.optString("rater_device_hint").trim(),
                                raterName = o.optString("rater_name").trim(),
                                raterRole = o.optString("rater_role").trim().ifBlank { "GUEST" },
                                rating = o.optInt("rating", 0),
                                comment = o.optString("comment").trim(),
                                avgRating = o.optDouble("avg_rating", 0.0),
                                ratingCount = o.optInt("rating_count", 0),
                                updatedAt = parseIsoEpoch(o.optString("updated_at").takeIf { it.isNotBlank() }),
                                isSynced = true
                            )
                        )
                    }
                }
                if (entities.isNotEmpty()) {
                    ratingDao.upsertRatings(entities)
                }
                return entities.map { entity ->
                    DirectoryRatingReview(
                        id = entity.id,
                        targetType = RatingTargetType.fromRaw(entity.targetType),
                        targetId = entity.targetId,
                        raterName = entity.raterName,
                        raterRole = entity.raterRole,
                        raterDeviceHint = entity.raterDeviceHint,
                        rating = entity.rating,
                        comment = entity.comment,
                        avgRating = entity.avgRating,
                        ratingCount = entity.ratingCount,
                        updatedAtEpoch = entity.updatedAt
                    )
                }
            }
        }

        val api = SupabaseClient.api
        if (api != null) {
            try {
                val response = api.listDirectoryRatings(
                    ListDirectoryRatingsRpcRequest(
                        targetType = targetType.wireValue,
                        targetId = targetId,
                        limit = 40
                    )
                )
                if (response.isSuccessful) {
                    val remote = response.body().orEmpty()
                    ratingDao.clearSyncedRatingsForTarget(targetType.wireValue, targetId)
                    if (remote.isNotEmpty()) {
                        ratingDao.upsertRatings(
                            remote.map { dto ->
                                DirectoryRatingEntity(
                                    id = dto.id,
                                    targetType = dto.targetType,
                                    targetId = dto.targetId,
                                    raterDeviceHint = dto.raterDeviceHint.orEmpty(),
                                    raterName = dto.raterName,
                                    raterRole = dto.raterRole.orEmpty().ifBlank { "GUEST" },
                                    rating = dto.rating,
                                    comment = dto.comment.orEmpty(),
                                    avgRating = dto.avgRating,
                                    ratingCount = dto.ratingCount,
                                    updatedAt = parseIsoEpoch(dto.updatedAtIso),
                                    isSynced = true
                                )
                            }
                        )
                    }
                    return remote.map { dto ->
                        DirectoryRatingReview(
                            id = dto.id,
                            targetType = RatingTargetType.fromRaw(dto.targetType),
                            targetId = dto.targetId,
                            raterName = dto.raterName,
                            raterRole = dto.raterRole.orEmpty().ifBlank { "GUEST" },
                            raterDeviceHint = dto.raterDeviceHint.orEmpty(),
                            rating = dto.rating,
                            comment = dto.comment.orEmpty(),
                            avgRating = dto.avgRating,
                            ratingCount = dto.ratingCount,
                            updatedAtEpoch = parseIsoEpoch(dto.updatedAtIso)
                        )
                    }
                }
            } catch (_: Exception) {
                // Fall back to Room cache
            }
        }

        return ratingDao.getRatingsForTargetOnce(targetType.wireValue, targetId).map { entity ->
            DirectoryRatingReview(
                id = entity.id,
                targetType = RatingTargetType.fromRaw(entity.targetType),
                targetId = entity.targetId,
                raterName = entity.raterName,
                raterRole = entity.raterRole,
                raterDeviceHint = entity.raterDeviceHint.ifBlank { entity.raterDeviceId.take(6) },
                rating = entity.rating,
                comment = entity.comment,
                avgRating = entity.avgRating,
                ratingCount = entity.ratingCount,
                updatedAtEpoch = entity.updatedAt
            )
        }
    }

    suspend fun getMyRatingsMap(session: UserSession?): Map<String, MyExistingRating> {
        val deviceId = sessionPrefs.getOrCreateDeviceId()
        return ratingDao.getMyRatingsByRater(deviceId, session?.userId)
            .associate { entity ->
                val targetType = RatingTargetType.fromRaw(entity.targetType)
                ratingTargetKey(targetType, entity.targetId) to MyExistingRating(
                    ratingId = entity.id,
                    targetType = targetType,
                    targetId = entity.targetId,
                    raterName = entity.raterName,
                    raterRole = entity.raterRole,
                    rating = entity.rating,
                    comment = entity.comment,
                    updatedAtEpoch = entity.updatedAt,
                    isAccountLocked = checkSingleRatingOwnershipConflict(entity.raterUserId, session?.userId) != null
                )
            }
    }

    suspend fun fetchMyRatingForTarget(
        session: UserSession?,
        targetType: RatingTargetType,
        targetId: String
    ): MyExistingRating? {
        val deviceId = sessionPrefs.getOrCreateDeviceId()
        if (TursoDataClient.isConfigured()) {
            val tursoArr = TursoDataClient.getMyRating(targetType.wireValue, targetId, deviceId, session)?.getOrNull()
            if (tursoArr != null) {
                val o = tursoArr.optJSONObject(0)
                if (o != null && o.optString("rating_id").isNotBlank()) {
                    val rid = o.optString("rating_id")
                    val rType = o.optString("target_type", targetType.wireValue)
                    val rTargetId = o.optString("target_id", targetId)
                    val rDeviceId = o.optString("rater_device_id", deviceId)
                    val rUserId = o.optString("rater_user_id").takeIf { it.isNotBlank() && it != "null" }
                    val updatedAt = parseIsoEpoch(o.optString("updated_at").takeIf { it.isNotBlank() })
                    ratingDao.deleteDuplicateRatingsForRater(rType, rTargetId, deviceId, session?.userId, rid)
                    ratingDao.upsertRating(
                        DirectoryRatingEntity(
                            id = rid,
                            targetType = rType,
                            targetId = rTargetId,
                            raterDeviceId = rDeviceId,
                            raterUserId = rUserId,
                            raterDeviceHint = rDeviceId.take(6),
                            raterName = o.optString("rater_name").trim(),
                            raterRole = o.optString("rater_role").trim().ifBlank { "GUEST" },
                            rating = o.optInt("rating", 0),
                            comment = o.optString("comment").trim(),
                            updatedAt = updatedAt,
                            isSynced = true
                        )
                    )
                    return MyExistingRating(
                        ratingId = rid,
                        targetType = RatingTargetType.fromRaw(rType),
                        targetId = rTargetId,
                        raterName = o.optString("rater_name").trim(),
                        raterRole = o.optString("rater_role").trim().ifBlank { "GUEST" },
                        rating = o.optInt("rating", 0),
                        comment = o.optString("comment").trim(),
                        updatedAtEpoch = updatedAt,
                        isAccountLocked = o.optBoolean("is_account_locked", false)
                    )
                }
                return null
            }
        }
        val api = SupabaseClient.api
        if (api != null) {
            try {
                val response = api.getMyDirectoryRating(
                    GetMyDirectoryRatingRpcRequest(
                        deviceId = deviceId,
                        targetType = targetType.wireValue,
                        targetId = targetId,
                        userId = session?.userId,
                        sessionToken = session?.sessionToken?.takeIf { it.isNotBlank() }
                    )
                )
                if (response.isSuccessful) {
                    val row = response.body()?.firstOrNull()
                    if (row != null) {
                        val updatedAt = parseIsoEpoch(row.updatedAtIso)
                        ratingDao.deleteDuplicateRatingsForRater(
                            targetType = row.targetType,
                            targetId = row.targetId,
                            deviceId = deviceId,
                            userId = session?.userId,
                            keepId = row.ratingId
                        )
                        ratingDao.upsertRating(
                            DirectoryRatingEntity(
                                id = row.ratingId,
                                targetType = row.targetType,
                                targetId = row.targetId,
                                raterDeviceId = row.raterDeviceId,
                                raterUserId = row.raterUserId,
                                raterDeviceHint = row.raterDeviceId.take(6),
                                raterName = row.raterName,
                                raterRole = row.raterRole.orEmpty().ifBlank { "GUEST" },
                                rating = row.rating,
                                comment = row.comment.orEmpty(),
                                updatedAt = updatedAt,
                                isSynced = true
                            )
                        )
                        return MyExistingRating(
                            ratingId = row.ratingId,
                            targetType = RatingTargetType.fromRaw(row.targetType),
                            targetId = row.targetId,
                            raterName = row.raterName,
                            raterRole = row.raterRole.orEmpty().ifBlank { "GUEST" },
                            rating = row.rating,
                            comment = row.comment.orEmpty(),
                            updatedAtEpoch = updatedAt,
                            isAccountLocked = row.isAccountLocked
                        )
                    }
                    return null
                }
            } catch (_: Exception) {
                // Fall back to local Room lookup below
            }
        }

        val local = ratingDao.getMyRatingForTarget(targetType.wireValue, targetId, deviceId, session?.userId)
            ?: return null
        return MyExistingRating(
            ratingId = local.id,
            targetType = RatingTargetType.fromRaw(local.targetType),
            targetId = local.targetId,
            raterName = local.raterName,
            raterRole = local.raterRole,
            rating = local.rating,
            comment = local.comment,
            updatedAtEpoch = local.updatedAt,
            isAccountLocked = checkSingleRatingOwnershipConflict(local.raterUserId, session?.userId) != null
        )
    }

    suspend fun submitRating(
        session: UserSession?,
        raterName: String,
        targetType: RatingTargetType,
        targetId: String,
        targetLabel: String,
        ratingStars: Int,
        comment: String
    ): Result<RatingSubmissionResult> {
        val deviceId = sessionPrefs.getOrCreateDeviceId()
        val cleanName = raterName.trim()
        val cleanComment = comment.trim()
        val validationError = validateRatingSubmission(deviceId, cleanName, ratingStars, cleanComment)
        if (validationError != null) {
            return Result.failure(IllegalArgumentException(validationError))
        }

        sessionPrefs.saveRaterDisplayName(cleanName)

        if (TursoDataClient.isConfigured()) {
            val tursoRes = TursoDataClient.submitRating(
                targetType = targetType.wireValue,
                targetId = targetId,
                deviceId = deviceId,
                raterName = cleanName,
                rating = ratingStars,
                comment = cleanComment,
                targetLabel = targetLabel.trim(),
                session = session
            )
            if (tursoRes != null) {
                val err = tursoRes.exceptionOrNull()
                if (err is TursoDataClient.TursoHttpException && err.statusCode in 400..499) {
                    return Result.failure(IllegalStateException(err.message ?: "Rating rejected."))
                }
                val saved = tursoRes.getOrNull()
                if (saved != null && saved.optString("rating_id").isNotBlank()) {
                    val rid = saved.optString("rating_id")
                    val rType = saved.optString("target_type", targetType.wireValue)
                    val rTargetId = saved.optString("target_id", targetId)
                    val rDeviceId = saved.optString("rater_device_id", deviceId)
                    val rName = saved.optString("rater_name", cleanName)
                    val rRole = saved.optString("rater_role").ifBlank { session?.role ?: "GUEST" }
                    val rStars = saved.optInt("rating", ratingStars)
                    val rComment = saved.optString("comment", cleanComment)
                    val avg = saved.optDouble("avg_rating", rStars.toDouble())
                    val count = saved.optInt("rating_count", 1)
                    val updatedAt = parseIsoEpoch(saved.optString("updated_at").takeIf { it.isNotBlank() })
                    val isUpdated = saved.optBoolean("is_updated", false)
                    ratingDao.deleteDuplicateRatingsForRater(rType, rTargetId, deviceId, session?.userId, rid)
                    ratingDao.upsertRating(
                        DirectoryRatingEntity(
                            id = rid,
                            targetType = rType,
                            targetId = rTargetId,
                            targetLabel = targetLabel.trim(),
                            raterDeviceId = rDeviceId,
                            raterUserId = session?.userId,
                            raterDeviceHint = rDeviceId.take(6),
                            raterName = rName,
                            raterRole = rRole,
                            rating = rStars,
                            comment = rComment,
                            avgRating = avg,
                            ratingCount = count,
                            updatedAt = updatedAt,
                            isSynced = true
                        )
                    )
                    val msg = if (isUpdated) {
                        "Updated your single rating for $targetLabel (${rStars}★)."
                    } else {
                        "Rating saved for $targetLabel (${rStars}★)."
                    }
                    return Result.success(
                        RatingSubmissionResult(
                            ratingId = rid,
                            targetType = RatingTargetType.fromRaw(rType),
                            targetId = rTargetId,
                            raterName = rName,
                            raterRole = rRole,
                            rating = rStars,
                            comment = rComment,
                            avgRating = avg,
                            ratingCount = count,
                            updatedAtEpoch = updatedAt,
                            syncedToCloud = true,
                            isUpdated = isUpdated,
                            message = msg
                        )
                    )
                }
            }
        }

        val api = SupabaseClient.api
        if (api != null) {
            try {
                val response = api.submitDirectoryRating(
                    SubmitDirectoryRatingRpcRequest(
                        deviceId = deviceId,
                        raterName = cleanName,
                        targetType = targetType.wireValue,
                        targetId = targetId,
                        rating = ratingStars,
                        comment = cleanComment,
                        userId = session?.userId,
                        sessionToken = session?.sessionToken?.takeIf { it.isNotBlank() },
                        targetLabel = targetLabel.trim()
                    )
                )
                if (response.isSuccessful) {
                    val saved = response.body()?.firstOrNull()
                    if (saved != null) {
                        val updatedAt = parseIsoEpoch(saved.updatedAtIso)
                        ratingDao.deleteDuplicateRatingsForRater(
                            targetType = saved.targetType,
                            targetId = saved.targetId,
                            deviceId = deviceId,
                            userId = session?.userId,
                            keepId = saved.ratingId
                        )
                        ratingDao.upsertRating(
                            DirectoryRatingEntity(
                                id = saved.ratingId,
                                targetType = saved.targetType,
                                targetId = saved.targetId,
                                targetLabel = targetLabel.trim(),
                                raterDeviceId = saved.raterDeviceId,
                                raterUserId = session?.userId,
                                raterDeviceHint = saved.raterDeviceId.take(6),
                                raterName = saved.raterName,
                                raterRole = saved.raterRole.orEmpty().ifBlank { session?.role ?: "GUEST" },
                                rating = saved.rating,
                                comment = saved.comment.orEmpty(),
                                avgRating = saved.avgRating,
                                ratingCount = saved.ratingCount,
                                updatedAt = updatedAt,
                                isSynced = true
                            )
                        )
                        val msg = if (saved.isUpdated) {
                            "Updated your single rating for $targetLabel (${saved.rating}★)."
                        } else {
                            "Rating saved for $targetLabel (${saved.rating}★)."
                        }
                        return Result.success(
                            RatingSubmissionResult(
                                ratingId = saved.ratingId,
                                targetType = RatingTargetType.fromRaw(saved.targetType),
                                targetId = saved.targetId,
                                raterName = saved.raterName,
                                raterRole = saved.raterRole.orEmpty().ifBlank { session?.role ?: "GUEST" },
                                rating = saved.rating,
                                comment = saved.comment.orEmpty(),
                                avgRating = saved.avgRating,
                                ratingCount = saved.ratingCount,
                                updatedAtEpoch = updatedAt,
                                syncedToCloud = true,
                                isUpdated = saved.isUpdated,
                                message = msg
                            )
                        )
                    }
                } else {
                    val errText = response.errorBody()?.string().orEmpty()
                    val cleanMsg = extractSupabaseMessage(errText) ?: "Could not save rating to server."
                    return Result.failure(IllegalStateException(cleanMsg))
                }
            } catch (_: Exception) {
                // Fall through to local offline cache save
            }
        }

        val now = System.currentTimeMillis()
        val existingMine = ratingDao.getMyRatingForTarget(targetType.wireValue, targetId, deviceId, session?.userId)
        val conflictError = checkSingleRatingOwnershipConflict(existingMine?.raterUserId, session?.userId)
        if (conflictError != null) {
            return Result.failure(IllegalStateException(conflictError))
        }
        val isUpdated = existingMine != null
        val localId = existingMine?.id ?: UUID.randomUUID().toString()
        val role = session?.role ?: "GUEST"
        val others = ratingDao.getRatingsForTargetOnce(targetType.wireValue, targetId)
            .filterNot {
                it.id == localId ||
                    (it.raterDeviceId.isNotBlank() && it.raterDeviceId == deviceId) ||
                    (!session?.userId.isNullOrBlank() && it.raterUserId == session?.userId)
            }
        val newAvg = ((others.sumOf { it.rating } + ratingStars).toDouble() / (others.size + 1))
        val newCount = others.size + 1
        ratingDao.deleteDuplicateRatingsForRater(
            targetType = targetType.wireValue,
            targetId = targetId,
            deviceId = deviceId,
            userId = session?.userId,
            keepId = localId
        )
        ratingDao.upsertRating(
            DirectoryRatingEntity(
                id = localId,
                targetType = targetType.wireValue,
                targetId = targetId,
                targetLabel = targetLabel.trim(),
                raterDeviceId = deviceId,
                raterUserId = session?.userId ?: existingMine?.raterUserId,
                raterDeviceHint = deviceId.take(6),
                raterName = cleanName,
                raterRole = role,
                rating = ratingStars,
                comment = cleanComment,
                avgRating = newAvg,
                ratingCount = newCount,
                updatedAt = now,
                isSynced = false
            )
        )
        return Result.success(
            RatingSubmissionResult(
                ratingId = localId,
                targetType = targetType,
                targetId = targetId,
                raterName = cleanName,
                raterRole = role,
                rating = ratingStars,
                comment = cleanComment,
                avgRating = newAvg,
                ratingCount = newCount,
                updatedAtEpoch = now,
                syncedToCloud = false,
                isUpdated = isUpdated,
                message = if (isUpdated) {
                    "Updated your single rating offline. Connect to sync live."
                } else {
                    "Saved offline on this device. Connect to sync ratings live."
                }
            )
        )
    }

    private fun PublicDirectoryProviderDto.toDomain(): DirectoryProvider = DirectoryProvider(
        id = id,
        role = role,
        fullName = fullName.orEmpty(),
        attendantName = attendantName.orEmpty(),
        businessName = businessName.orEmpty(),
        shopNumber = shopNumber.orEmpty(),
        businessPhone = businessPhone.orEmpty(),
        contactNumbers = contactNumbers.orEmpty(),
        contactEmail = contactEmail.orEmpty(),
        businessAddress = businessAddress.orEmpty(),
        state = state.orEmpty(),
        lga = lga.orEmpty(),
        marketOrPlaza = marketOrPlaza.orEmpty(),
        allowedVerticals = allowedVerticals.orEmpty(),
        productCategories = productCategories.orEmpty(),
        latitude = latitude,
        longitude = longitude,
        locationUpdatedAtIso = locationUpdatedAtIso,
        productCount = productCount,
        availableProductCount = availableProductCount,
        avgRating = avgRating,
        ratingCount = ratingCount,
        planTier = SubscriptionPlanTier.fromWire(planTier).wireValue,
        logoUrl = logoUrl.orEmpty(),
        whatsappNumber = whatsappNumber.orEmpty().ifBlank { businessPhone.orEmpty() }
    )

    private fun PublicDirectoryProductDto.toDomain(): DirectoryMarketProduct = DirectoryMarketProduct(
        productUid = productUid,
        sellerUserId = sellerUserId,
        sellerBusinessName = sellerBusinessName.orEmpty(),
        attendantName = attendantName.orEmpty(),
        shopNumber = shopNumber.orEmpty(),
        businessPhone = businessPhone.orEmpty(),
        contactNumbers = contactNumbers.orEmpty(),
        contactEmail = contactEmail.orEmpty(),
        businessAddress = businessAddress.orEmpty(),
        state = state.orEmpty(),
        lga = lga.orEmpty(),
        marketOrPlaza = marketOrPlaza.orEmpty(),
        latitude = latitude,
        longitude = longitude,
        name = name,
        category = category,
        brandOrSpec = brandOrSpec.orEmpty(),
        skuCode = skuCode.orEmpty(),
        description = description.orEmpty(),
        unitLabel = unitLabel.orEmpty().ifBlank { "unit" },
        priceNgn = priceNgn,
        stockQuantity = stockQuantity,
        isAvailable = isAvailable,
        isNegotiable = isNegotiable,
        minOrderQuantity = minOrderQuantity.coerceAtLeast(1),
        productAvgRating = productAvgRating,
        productRatingCount = productRatingCount,
        sellerAvgRating = sellerAvgRating,
        sellerRatingCount = sellerRatingCount,
        updatedAtEpoch = parseIsoEpoch(updatedAtIso),
        planTier = SubscriptionPlanTier.fromWire(planTier).wireValue,
        sellerLogoUrl = sellerLogoUrl.orEmpty(),
        imageUrl = imageUrl.orEmpty(),
        whatsappNumber = whatsappNumber.orEmpty().ifBlank { businessPhone.orEmpty() }
    )

    private fun extractSupabaseMessage(rawJson: String): String? {
        if (rawJson.isBlank()) return null
        val match = Regex("\"message\"\\s*:\\s*\"([^\"]+)\"").find(rawJson)
        return match?.groupValues?.getOrNull(1)?.replace("\\n", " ")?.trim()
    }

    private fun parseIsoEpoch(iso: String?): Long {
        if (iso.isNullOrBlank()) return System.currentTimeMillis()
        val cleaned = iso.replace("Z", "+0000")
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSSSSZ",
            "yyyy-MM-dd'T'HH:mm:ss.SSSZ",
            "yyyy-MM-dd'T'HH:mm:ssZ",
            "yyyy-MM-dd'T'HH:mm:ss"
        )
        for (pattern in patterns) {
            try {
                val fmt = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val parsed = fmt.parse(cleaned)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
                // try next pattern
            }
        }
        return System.currentTimeMillis()
    }
}
