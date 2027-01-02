// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.data.repository

import com.example.data.local.ToolListingDao
import com.example.data.local.ToolListingEntity
import com.example.data.local.UserSession
import com.example.data.remote.DeleteToolListingRpcRequest
import com.example.data.remote.ListMyToolListingsRpcRequest
import com.example.data.remote.PublicBrowseToolListingsRpcRequest
import com.example.data.remote.PublicToolListingDto
import com.example.data.remote.SupabaseClient
import com.example.data.remote.ToolListingDto
import com.example.data.remote.UpdateToolListingImageRpcRequest
import com.example.data.remote.UpsertToolListingRpcRequest
import kotlinx.coroutines.flow.Flow
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

enum class ToolListingType(val wireValue: String, val label: String) {
    LEASE("LEASE", "For Lease"),
    SALE("SALE", "For Sale"),
    LEASE_OR_SALE("LEASE_OR_SALE", "Lease or Sale");

    companion object {
        fun fromWire(raw: String?): ToolListingType =
            entries.firstOrNull { it.wireValue.equals(raw?.trim(), ignoreCase = true) } ?: LEASE
    }
}

enum class ToolCondition(val wireValue: String, val label: String) {
    NEW("NEW", "Brand New"),
    LIKE_NEW("LIKE_NEW", "Like New"),
    GOOD("GOOD", "Good"),
    FAIR("FAIR", "Fair");

    companion object {
        fun fromWire(raw: String?): ToolCondition =
            entries.firstOrNull { it.wireValue.equals(raw?.trim(), ignoreCase = true) } ?: GOOD
    }
}

enum class ToolLeasePeriod(val wireValue: String, val shortLabel: String) {
    HOUR("HOUR", "hr"),
    DAY("DAY", "day"),
    WEEK("WEEK", "week"),
    MONTH("MONTH", "month");

    companion object {
        fun fromWire(raw: String?): ToolLeasePeriod =
            entries.firstOrNull { it.wireValue.equals(raw?.trim(), ignoreCase = true) } ?: DAY
    }
}

val TOOL_LISTING_CATEGORIES: List<String> = listOf(
    "Tools & Hardware",
    "Power Tools",
    "Scaffolding & Access",
    "Concrete & Masonry",
    "Welding & Fabrication",
    "Electrical & Testing",
    "Plumbing & Pipework",
    "Surveying & Leveling",
    "Generators & Compactors",
    "Safety & PPE",
    "Hand Tools",
    "Other Equipment"
)

data class PublicToolListingItem(
    val listingUid: String,
    val ownerUserId: String,
    val ownerBusinessName: String,
    val ownerFullName: String,
    val ownerRole: String,
    val ownerPhone: String,
    val ownerEmail: String,
    val ownerMarketOrPlaza: String,
    val ownerLatitude: Double?,
    val ownerLongitude: Double?,
    val toolName: String,
    val category: String,
    val listingType: String,
    val toolCondition: String,
    val leaseRateNgn: Double,
    val leasePeriod: String,
    val salePriceNgn: Double,
    val depositNgn: Double,
    val quantityAvailable: Int,
    val isAvailable: Boolean,
    val isNegotiable: Boolean,
    val description: String,
    val locationState: String,
    val locationLga: String,
    val locationArea: String,
    val contactPhone: String,
    val updatedAtEpoch: Long,
    val planTier: String = "FREE",
    val ownerLogoUrl: String = "",
    val imageUrl: String = "",
    val ownerWhatsapp: String = ""
) {
    val isPremium: Boolean get() = planTier.equals("PREMIUM", ignoreCase = true)
    val ownerDisplayName: String
        get() = ownerBusinessName.ifBlank { ownerFullName.ifBlank { "Peer Provider" } }

    val effectivePhone: String
        get() = contactPhone.ifBlank { ownerPhone }

    val effectiveWhatsapp: String
        get() = ownerWhatsapp.trim().ifBlank { effectivePhone }

    val locationLine: String
        get() = listOf(locationArea, locationLga, locationState)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString(", ")

    val typeEnum: ToolListingType get() = ToolListingType.fromWire(listingType)
    val conditionEnum: ToolCondition get() = ToolCondition.fromWire(toolCondition)
    val leasePeriodEnum: ToolLeasePeriod get() = ToolLeasePeriod.fromWire(leasePeriod)
}

data class ToolListingDraft(
    val id: Long = 0L,
    val listingUid: String = "",
    val toolName: String = "",
    val category: String = "Tools & Hardware",
    val listingType: String = ToolListingType.LEASE.wireValue,
    val toolCondition: String = ToolCondition.GOOD.wireValue,
    val leaseRateNgn: Double = 0.0,
    val leasePeriod: String = ToolLeasePeriod.DAY.wireValue,
    val salePriceNgn: Double = 0.0,
    val depositNgn: Double = 0.0,
    val quantityAvailable: Int = 1,
    val isAvailable: Boolean = true,
    val isNegotiable: Boolean = false,
    val description: String = "",
    val locationState: String = "",
    val locationLga: String = "",
    val locationArea: String = "",
    val contactPhone: String = "",
    val imageUrl: String = "",
    val createdAt: Long = 0L
)

fun validateToolListingDraft(draft: ToolListingDraft): String? {
    if (draft.toolName.trim().isBlank()) return "Tool name is required."
    val type = ToolListingType.fromWire(draft.listingType)
    if (draft.leaseRateNgn < 0.0 || draft.leaseRateNgn.isNaN()) return "Enter a valid lease rate."
    if (draft.salePriceNgn < 0.0 || draft.salePriceNgn.isNaN()) return "Enter a valid sale price."
    if (draft.depositNgn < 0.0 || draft.depositNgn.isNaN()) return "Enter a valid refundable deposit."
    if (draft.quantityAvailable < 0) return "Quantity cannot be negative."
    if ((type == ToolListingType.LEASE || type == ToolListingType.LEASE_OR_SALE) && draft.leaseRateNgn <= 0.0) {
        return "Enter a lease rate greater than ₦0 for tools listed for lease."
    }
    if ((type == ToolListingType.SALE || type == ToolListingType.LEASE_OR_SALE) && draft.salePriceNgn <= 0.0) {
        return "Enter a sale price greater than ₦0 for tools listed for sale."
    }
    return null
}

fun filterPublicToolListings(
    items: List<PublicToolListingItem>,
    listingTypeFilter: String = "ALL",
    categoryFilter: String = "",
    stateFilter: String = "",
    lgaFilter: String = "",
    availableOnly: Boolean = true,
    query: String = ""
): List<PublicToolListingItem> {
    val q = query.trim().lowercase(Locale.getDefault())
    val tFilter = listingTypeFilter.trim().uppercase(Locale.US)
    val cFilter = categoryFilter.trim()
    val sFilter = stateFilter.trim()
    val lFilter = lgaFilter.trim()
    return items
        .asSequence()
        .filter { !availableOnly || (it.isAvailable && it.quantityAvailable > 0) }
        .filter {
            tFilter.isEmpty() || tFilter == "ALL" ||
                it.listingType.equals(tFilter, ignoreCase = true) ||
                it.listingType.equals("LEASE_OR_SALE", ignoreCase = true)
        }
        .filter { cFilter.isEmpty() || it.category.equals(cFilter, ignoreCase = true) }
        .filter { sFilter.isEmpty() || it.locationState.equals(sFilter, ignoreCase = true) }
        .filter { lFilter.isEmpty() || it.locationLga.equals(lFilter, ignoreCase = true) }
        .filter { item ->
            q.isEmpty() ||
                item.toolName.lowercase(Locale.getDefault()).contains(q) ||
                item.category.lowercase(Locale.getDefault()).contains(q) ||
                item.description.lowercase(Locale.getDefault()).contains(q) ||
                item.locationArea.lowercase(Locale.getDefault()).contains(q) ||
                item.ownerDisplayName.lowercase(Locale.getDefault()).contains(q)
        }
        .sortedWith(
            compareBy<PublicToolListingItem> { if (it.isPremium) 0 else 1 }
                .thenByDescending { it.isAvailable && it.quantityAvailable > 0 }
                .thenByDescending { it.updatedAtEpoch }
                .thenBy { it.toolName.lowercase(Locale.getDefault()) }
        )
        .toList()
}

class ToolListingRepository(private val dao: ToolListingDao) {

    fun observeMyTools(ownerUserId: String): Flow<List<ToolListingEntity>> =
        dao.observeMyTools(ownerUserId)

    suspend fun saveTool(
        session: UserSession,
        draft: ToolListingDraft
    ): Result<ToolListingEntity> {
        val validationError = validateToolListingDraft(draft)
        if (validationError != null) {
            return Result.failure(IllegalArgumentException(validationError))
        }
        val now = System.currentTimeMillis()
        val uid = draft.listingUid.trim().ifBlank { UUID.randomUUID().toString() }
        val existing = dao.getToolByUid(uid)
        val type = ToolListingType.fromWire(draft.listingType)
        val entity = ToolListingEntity(
            id = existing?.id ?: draft.id,
            listingUid = uid,
            ownerUserId = session.userId,
            toolName = draft.toolName.trim(),
            category = draft.category.trim().ifBlank { "Tools & Hardware" },
            listingType = type.wireValue,
            toolCondition = ToolCondition.fromWire(draft.toolCondition).wireValue,
            leaseRateNgn = if (type == ToolListingType.SALE) 0.0 else draft.leaseRateNgn.coerceAtLeast(0.0),
            leasePeriod = ToolLeasePeriod.fromWire(draft.leasePeriod).wireValue,
            salePriceNgn = if (type == ToolListingType.LEASE) 0.0 else draft.salePriceNgn.coerceAtLeast(0.0),
            depositNgn = draft.depositNgn.coerceAtLeast(0.0),
            quantityAvailable = draft.quantityAvailable.coerceAtLeast(0),
            isAvailable = draft.isAvailable,
            isNegotiable = draft.isNegotiable,
            description = draft.description.trim(),
            locationState = draft.locationState.trim().ifBlank { session.state },
            locationLga = draft.locationLga.trim().ifBlank { session.lga },
            locationArea = draft.locationArea.trim().ifBlank { session.marketOrPlaza },
            contactPhone = draft.contactPhone.trim().ifBlank { session.businessPhone },
            imageUrl = draft.imageUrl.trim().ifBlank { existing?.imageUrl.orEmpty() },
            createdAt = existing?.createdAt ?: if (draft.createdAt > 0L) draft.createdAt else now,
            updatedAt = now,
            isSynced = false
        )
        val rowId = dao.upsertTool(entity)
        val saved = entity.copy(id = if (entity.id > 0L) entity.id else rowId)
        val synced = pushToolToSupabase(session, saved)
        return Result.success(synced)
    }

    suspend fun updateToolImage(
        session: UserSession,
        listingUid: String,
        imageUrl: String
    ): Result<String> {
        val cleanUrl = imageUrl.trim()
        if (cleanUrl.isNotEmpty() && !cleanUrl.startsWith("https://", ignoreCase = true)) {
            return Result.failure(IllegalArgumentException("Image URL must start with https://"))
        }
        val now = System.currentTimeMillis()
        dao.updateToolImage(listingUid, cleanUrl, now, isSynced = false)
        val api = SupabaseClient.api
        if (api != null && session.authSource == "SUPABASE" && session.sessionToken.isNotBlank()) {
            try {
                val resp = api.updateToolListingImage(
                    UpdateToolListingImageRpcRequest(
                        userId = session.userId,
                        sessionToken = session.sessionToken,
                        listingUid = listingUid,
                        imageUrl = cleanUrl
                    )
                )
                if (resp.isSuccessful) {
                    dao.markToolSynced(listingUid, now)
                } else {
                    return Result.failure(IllegalStateException(parseError(resp.errorBody()?.string()).ifBlank { "Saved locally; cloud photo sync failed." }))
                }
            } catch (_: Exception) {
                return Result.success(cleanUrl)
            }
        }
        return Result.success(cleanUrl)
    }

    suspend fun toggleAvailability(
        session: UserSession,
        tool: ToolListingEntity,
        available: Boolean
    ): Result<ToolListingEntity> {
        val now = System.currentTimeMillis()
        dao.updateAvailability(tool.listingUid, available, now, isSynced = false)
        val updated = tool.copy(isAvailable = available, updatedAt = now, isSynced = false)
        val synced = pushToolToSupabase(session, updated)
        return Result.success(synced)
    }

    suspend fun deleteTool(
        session: UserSession,
        tool: ToolListingEntity
    ): Result<Boolean> {
        val api = SupabaseClient.api
        if (api != null && session.authSource == "SUPABASE" && session.sessionToken.isNotBlank()) {
            try {
                val resp = api.deleteToolListing(
                    DeleteToolListingRpcRequest(
                        userId = session.userId,
                        sessionToken = session.sessionToken,
                        listingUid = tool.listingUid
                    )
                )
                if (!resp.isSuccessful && resp.code() in 400..499) {
                    val err = parseError(resp.errorBody()?.string())
                    if (!err.contains("not found", ignoreCase = true) && !err.contains("schema cache", ignoreCase = true)) {
                        return Result.failure(IllegalStateException(err.ifBlank { "Unable to delete tool listing." }))
                    }
                }
            } catch (_: Exception) {
                // Local deletion proceeds offline
            }
        }
        dao.deleteToolByUid(tool.listingUid)
        return Result.success(true)
    }

    suspend fun syncMyToolsFromServer(session: UserSession): Result<Int> {
        val api = SupabaseClient.api ?: return Result.success(0)
        if (session.authSource != "SUPABASE" || session.sessionToken.isBlank()) {
            return Result.success(0)
        }
        val unsynced = dao.getUnsyncedTools(session.userId)
        for (item in unsynced) {
            pushToolToSupabase(session, item)
        }
        return try {
            val resp = api.listMyToolListings(
                ListMyToolListingsRpcRequest(
                    userId = session.userId,
                    sessionToken = session.sessionToken
                )
            )
            val body = resp.body()
            if (resp.isSuccessful && body != null) {
                val localByUid = dao.getMyToolsOnce(session.userId).associateBy { it.listingUid }
                val entities = body.map { dto ->
                    dto.toEntity(existingId = localByUid[dto.listingUid]?.id ?: 0L)
                }
                if (entities.isNotEmpty()) {
                    dao.upsertTools(entities)
                }
                Result.success(entities.size)
            } else {
                val err = parseError(resp.errorBody()?.string())
                Result.failure(IllegalStateException(err.ifBlank { "Could not sync tools (${resp.code()})." }))
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Offline mode — showing saved tools (${e.message ?: "no network"})."))
        }
    }

    suspend fun browsePublicTools(
        listingType: String? = null,
        category: String? = null,
        state: String? = null,
        lga: String? = null,
        availableOnly: Boolean = true,
        search: String? = null
    ): Pair<List<PublicToolListingItem>, Boolean> {
        val api = SupabaseClient.api
        if (api != null) {
            try {
                val resp = api.publicBrowseToolListings(
                    PublicBrowseToolListingsRpcRequest(
                        listingType = listingType?.takeIf { it.isNotBlank() && !it.equals("ALL", true) },
                        category = category?.takeIf { it.isNotBlank() },
                        state = state?.takeIf { it.isNotBlank() },
                        lga = lga?.takeIf { it.isNotBlank() },
                        availableOnly = availableOnly,
                        search = search?.trim()?.takeIf { it.isNotEmpty() }
                    )
                )
                if (resp.isSuccessful) {
                    val items = resp.body().orEmpty()
                        .map { it.toPublicItem() }
                        .sortedWith(
                            compareBy<PublicToolListingItem> { if (it.isPremium) 0 else 1 }
                                .thenByDescending { it.isAvailable && it.quantityAvailable > 0 }
                                .thenByDescending { it.updatedAtEpoch }
                                .thenBy { it.toolName.lowercase(Locale.getDefault()) }
                        )
                    return items to true
                }
            } catch (_: Exception) {
                // Fall back to local Room cache below
            }
        }

        val accountsById = dao.getActiveLocalAccounts().associateBy { it.id }
        val localItems = dao.getAllCachedToolsOnce().map { entity ->
            val owner = accountsById[entity.ownerUserId]
            PublicToolListingItem(
                listingUid = entity.listingUid,
                ownerUserId = entity.ownerUserId,
                ownerBusinessName = owner?.businessName.orEmpty(),
                ownerFullName = owner?.fullName.orEmpty(),
                ownerRole = owner?.role ?: "ARTISAN",
                ownerPhone = entity.contactPhone.ifBlank { owner?.businessPhone.orEmpty() },
                ownerEmail = owner?.contactEmail.orEmpty(),
                ownerMarketOrPlaza = owner?.marketOrPlaza.orEmpty(),
                ownerLatitude = owner?.latitude,
                ownerLongitude = owner?.longitude,
                toolName = entity.toolName,
                category = entity.category,
                listingType = entity.listingType,
                toolCondition = entity.toolCondition,
                leaseRateNgn = entity.leaseRateNgn,
                leasePeriod = entity.leasePeriod,
                salePriceNgn = entity.salePriceNgn,
                depositNgn = entity.depositNgn,
                quantityAvailable = entity.quantityAvailable,
                isAvailable = entity.isAvailable,
                isNegotiable = entity.isNegotiable,
                description = entity.description,
                locationState = entity.locationState.ifBlank { owner?.state.orEmpty() },
                locationLga = entity.locationLga.ifBlank { owner?.lga.orEmpty() },
                locationArea = entity.locationArea.ifBlank { owner?.marketOrPlaza.orEmpty() },
                contactPhone = entity.contactPhone.ifBlank { owner?.businessPhone.orEmpty() },
                updatedAtEpoch = entity.updatedAt,
                planTier = owner?.planTier ?: "FREE",
                ownerLogoUrl = owner?.logoUrl.orEmpty(),
                imageUrl = entity.imageUrl
            )
        }
        return filterPublicToolListings(
            items = localItems,
            listingTypeFilter = listingType.orEmpty().ifBlank { "ALL" },
            categoryFilter = category.orEmpty(),
            stateFilter = state.orEmpty(),
            lgaFilter = lga.orEmpty(),
            availableOnly = availableOnly,
            query = search.orEmpty()
        ) to false
    }

    private suspend fun pushToolToSupabase(
        session: UserSession,
        tool: ToolListingEntity
    ): ToolListingEntity {
        val api = SupabaseClient.api ?: return tool
        if (session.authSource != "SUPABASE" || session.sessionToken.isBlank()) return tool
        return try {
            val resp = api.upsertToolListing(
                UpsertToolListingRpcRequest(
                    userId = session.userId,
                    sessionToken = session.sessionToken,
                    listingUid = tool.listingUid,
                    toolName = tool.toolName,
                    category = tool.category,
                    listingType = tool.listingType,
                    toolCondition = tool.toolCondition,
                    leaseRateNgn = tool.leaseRateNgn,
                    leasePeriod = tool.leasePeriod,
                    salePriceNgn = tool.salePriceNgn,
                    depositNgn = tool.depositNgn,
                    quantityAvailable = tool.quantityAvailable,
                    isAvailable = tool.isAvailable,
                    isNegotiable = tool.isNegotiable,
                    description = tool.description,
                    locationState = tool.locationState,
                    locationLga = tool.locationLga,
                    locationArea = tool.locationArea,
                    contactPhone = tool.contactPhone
                )
            )
            val dto = resp.body()?.firstOrNull()
            if (resp.isSuccessful && dto != null) {
                val syncedAt = parseIsoUtc(dto.updatedAtIso) ?: tool.updatedAt
                if (tool.imageUrl.isNotBlank() && tool.imageUrl != dto.imageUrl.orEmpty()) {
                    runCatching {
                        api.updateToolListingImage(
                            UpdateToolListingImageRpcRequest(
                                userId = session.userId,
                                sessionToken = session.sessionToken,
                                listingUid = tool.listingUid,
                                imageUrl = tool.imageUrl
                            )
                        )
                    }
                }
                dao.markToolSynced(tool.listingUid, syncedAt)
                tool.copy(isSynced = true, updatedAt = syncedAt)
            } else {
                tool
            }
        } catch (_: Exception) {
            tool
        }
    }

    private fun ToolListingDto.toEntity(existingId: Long): ToolListingEntity {
        val now = System.currentTimeMillis()
        val created = parseIsoUtc(createdAtIso) ?: now
        val updated = parseIsoUtc(updatedAtIso) ?: created
        return ToolListingEntity(
            id = existingId,
            listingUid = listingUid,
            ownerUserId = ownerUserId,
            toolName = toolName,
            category = category.orEmpty().ifBlank { "Tools & Hardware" },
            listingType = ToolListingType.fromWire(listingType).wireValue,
            toolCondition = ToolCondition.fromWire(toolCondition).wireValue,
            leaseRateNgn = leaseRateNgn.coerceAtLeast(0.0),
            leasePeriod = ToolLeasePeriod.fromWire(leasePeriod).wireValue,
            salePriceNgn = salePriceNgn.coerceAtLeast(0.0),
            depositNgn = depositNgn.coerceAtLeast(0.0),
            quantityAvailable = quantityAvailable.coerceAtLeast(0),
            isAvailable = isAvailable,
            isNegotiable = isNegotiable,
            description = description.orEmpty(),
            locationState = locationState.orEmpty(),
            locationLga = locationLga.orEmpty(),
            locationArea = locationArea.orEmpty(),
            contactPhone = contactPhone.orEmpty(),
            imageUrl = imageUrl.orEmpty(),
            createdAt = created,
            updatedAt = updated,
            isSynced = true
        )
    }

    private fun PublicToolListingDto.toPublicItem(): PublicToolListingItem = PublicToolListingItem(
        listingUid = listingUid,
        ownerUserId = ownerUserId,
        ownerBusinessName = ownerBusinessName.orEmpty(),
        ownerFullName = ownerFullName.orEmpty(),
        ownerRole = ownerRole.orEmpty().ifBlank { "ARTISAN" },
        ownerPhone = ownerPhone.orEmpty(),
        ownerEmail = ownerEmail.orEmpty(),
        ownerMarketOrPlaza = ownerMarketOrPlaza.orEmpty(),
        ownerLatitude = ownerLatitude,
        ownerLongitude = ownerLongitude,
        toolName = toolName,
        category = category.orEmpty().ifBlank { "Tools & Hardware" },
        listingType = ToolListingType.fromWire(listingType).wireValue,
        toolCondition = ToolCondition.fromWire(toolCondition).wireValue,
        leaseRateNgn = leaseRateNgn.coerceAtLeast(0.0),
        leasePeriod = ToolLeasePeriod.fromWire(leasePeriod).wireValue,
        salePriceNgn = salePriceNgn.coerceAtLeast(0.0),
        depositNgn = depositNgn.coerceAtLeast(0.0),
        quantityAvailable = quantityAvailable.coerceAtLeast(0),
        isAvailable = isAvailable,
        isNegotiable = isNegotiable,
        description = description.orEmpty(),
        locationState = locationState.orEmpty(),
        locationLga = locationLga.orEmpty(),
        locationArea = locationArea.orEmpty(),
        contactPhone = contactPhone.orEmpty(),
        updatedAtEpoch = parseIsoUtc(updatedAtIso) ?: System.currentTimeMillis(),
        planTier = SubscriptionPlanTier.fromWire(planTier).wireValue,
        ownerLogoUrl = ownerLogoUrl.orEmpty(),
        imageUrl = imageUrl.orEmpty(),
        ownerWhatsapp = ownerWhatsapp.orEmpty().ifBlank { contactPhone.orEmpty().ifBlank { ownerPhone.orEmpty() } }
    )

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
