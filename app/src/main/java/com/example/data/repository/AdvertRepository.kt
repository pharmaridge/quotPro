// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.data.repository

import com.example.data.local.AdvertDao
import com.example.data.local.AdvertSubscriptionEntity
import com.example.data.local.UserSession
import com.example.data.remote.AdminDeleteAdvertRpcRequest
import com.example.data.remote.AdminListAdvertsRpcRequest
import com.example.data.remote.AdminUpsertAdvertRpcRequest
import com.example.data.remote.AdvertSubscriptionDto
import com.example.data.remote.PublicListActiveAdvertsRpcRequest
import com.example.data.remote.SupabaseClient
import kotlinx.coroutines.flow.Flow
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

enum class SubscriptionPlanTier(
    val wireValue: String,
    val label: String,
    val shortLabel: String,
    val description: String
) {
    FREE(
        "FREE",
        "Free Plan",
        "FREE",
        "Admin-configured starter access for specific users."
    ),
    PAID(
        "PAID",
        "Paid Plan",
        "PAID",
        "Admin-configured paid subscription for specific users."
    ),
    PREMIUM(
        "PREMIUM",
        "Premium (Top Listed)",
        "PREMIUM",
        "Always ranked FIRST in search results ahead of ratings, price, or distance."
    );

    val isPremium: Boolean get() = this == PREMIUM

    companion object {
        fun fromWire(raw: String?): SubscriptionPlanTier =
            entries.firstOrNull { it.wireValue.equals(raw?.trim(), ignoreCase = true) } ?: FREE
    }
}

enum class AdvertPlacement(val wireValue: String, val label: String) {
    ALL("ALL", "All Screens"),
    HOME_HERO("HOME_HERO", "Home Screen"),
    SERVICE_PLACE("SERVICE_PLACE", "Service Space"),
    MATERIALS_PLACE("MATERIALS_PLACE", "Materials Market"),
    TOOL_MARKET("TOOL_MARKET", "Tool Market");

    companion object {
        fun fromWire(raw: String?): AdvertPlacement =
            entries.firstOrNull { it.wireValue.equals(raw?.trim(), ignoreCase = true) } ?: ALL
    }
}

data class AdvertDraft(
    val id: String = "",
    val advertiserUserId: String? = null,
    val advertiserBusinessName: String = "",
    val title: String = "",
    val subtitle: String = "",
    val bannerImageUrl: String = "",
    val targetUrl: String = "",
    val contactPhone: String = "",
    val contactWhatsapp: String = "",
    val placement: String = AdvertPlacement.ALL.wireValue,
    val adTier: String = "ALL_USERS",
    val targetAudience: String = "ALL",
    val targetVertical: String = "",
    val targetState: String = "",
    val targetLga: String = "",
    val targetPlace: String = "",
    val priceNgn: Double = 0.0,
    val startEpoch: Long = System.currentTimeMillis(),
    val endEpoch: Long = System.currentTimeMillis() + 30L * 86_400_000L,
    val priority: Int = 0,
    val isActive: Boolean = true,
    val notes: String = ""
)

fun validateAdvertDraft(draft: AdvertDraft): String? {
    if (draft.title.trim().isBlank()) return "Advert title is required."
    if (draft.priceNgn < 0.0 || draft.priceNgn.isNaN()) return "Enter a valid advert fee."
    if (draft.endEpoch <= draft.startEpoch) return "Advert end date must be after start date."
    val banner = draft.bannerImageUrl.trim()
    if (banner.isNotEmpty() && !banner.startsWith("https://", ignoreCase = true)) {
        return "Banner image URL must start with https://"
    }
    val target = draft.targetUrl.trim()
    if (target.isNotEmpty() && !target.startsWith("https://", ignoreCase = true) && !target.startsWith("http://", ignoreCase = true)) {
        return "Target link must start with https:// or http://"
    }
    return null
}

fun isAdvertActiveNow(
    advert: AdvertSubscriptionEntity,
    placement: String = "ALL",
    nowEpoch: Long = System.currentTimeMillis()
): Boolean {
    if (!advert.isActive) return false
    if (advert.startEpoch > nowEpoch || advert.endEpoch < nowEpoch) return false
    val p = placement.trim().uppercase(Locale.US)
    val ap = advert.placement.trim().uppercase(Locale.US)
    return p.isEmpty() || p == "ALL" || ap == "ALL" || ap == p
}

fun <T> sortPremiumFirst(
    items: List<T>,
    tierSelector: (T) -> String?,
    secondaryComparator: Comparator<T>
): List<T> {
    return items.sortedWith(
        compareBy<T> {
            when (SubscriptionPlanTier.fromWire(tierSelector(it))) {
                SubscriptionPlanTier.PREMIUM -> 0
                SubscriptionPlanTier.PAID -> 1
                SubscriptionPlanTier.FREE -> 2
            }
        }.then(secondaryComparator)
    )
}

fun formatIsoUtc(epochMs: Long): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return fmt.format(Date(epochMs))
}

class AdvertRepository(private val dao: AdvertDao) {

    fun observeAll(): Flow<List<AdvertSubscriptionEntity>> = dao.observeAll()

    fun observeActiveForPlacement(placement: String): Flow<List<AdvertSubscriptionEntity>> =
        dao.observeActiveForPlacement(placement)

    fun observeAllActive(): Flow<List<AdvertSubscriptionEntity>> = dao.observeAllActive()

    suspend fun refreshPublicAdverts(placement: String? = null): Result<List<AdvertSubscriptionEntity>> {
        val api = SupabaseClient.api ?: return Result.success(emptyList())
        return try {
            val resp = api.publicListActiveAdverts(
                PublicListActiveAdvertsRpcRequest(
                    placement = placement?.takeIf { it.isNotBlank() && !it.equals("ALL", true) }
                )
            )
            if (resp.isSuccessful) {
                val list = resp.body().orEmpty().map { it.toEntity() }
                if (placement.isNullOrBlank() || placement.equals("ALL", true)) {
                    dao.clearAll()
                }
                if (list.isNotEmpty()) dao.upsertAll(list)
                Result.success(list)
            } else {
                Result.failure(IllegalStateException(parseError(resp.errorBody()?.string()).ifBlank { "Unable to load adverts (${resp.code()})." }))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun adminListAdverts(session: UserSession): Result<List<AdvertSubscriptionEntity>> {
        val api = SupabaseClient.api
            ?: return Result.failure(IllegalStateException("Cloud backend is not configured."))
        if (!session.isAdmin) {
            return Result.failure(IllegalStateException("Admin access required."))
        }
        return try {
            val resp = api.adminListAdverts(
                AdminListAdvertsRpcRequest(
                    adminId = session.userId,
                    sessionToken = session.sessionToken
                )
            )
            if (resp.isSuccessful) {
                val items = resp.body().orEmpty().map { it.toEntity() }
                dao.clearAll()
                if (items.isNotEmpty()) dao.upsertAll(items)
                Result.success(items)
            } else {
                Result.failure(IllegalStateException(parseError(resp.errorBody()?.string()).ifBlank { "Could not load advert subscriptions." }))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun adminUpsertAdvert(
        session: UserSession,
        draft: AdvertDraft
    ): Result<AdvertSubscriptionEntity> {
        val validationError = validateAdvertDraft(draft)
        if (validationError != null) {
            return Result.failure(IllegalArgumentException(validationError))
        }
        val api = SupabaseClient.api
            ?: return Result.failure(IllegalStateException("Cloud backend is not configured."))
        if (!session.isAdmin) {
            return Result.failure(IllegalStateException("Admin access required."))
        }
        val advertId = draft.id.trim().ifBlank { UUID.randomUUID().toString() }
        return try {
            val resp = api.adminUpsertAdvert(
                AdminUpsertAdvertRpcRequest(
                    adminId = session.userId,
                    sessionToken = session.sessionToken,
                    id = advertId,
                    advertiserUserId = draft.advertiserUserId?.takeIf { it.isNotBlank() },
                    advertiserBusinessName = draft.advertiserBusinessName.trim(),
                    title = draft.title.trim(),
                    subtitle = draft.subtitle.trim(),
                    bannerImageUrl = draft.bannerImageUrl.trim(),
                    targetUrl = draft.targetUrl.trim(),
                    contactPhone = draft.contactPhone.trim(),
                    contactWhatsapp = draft.contactWhatsapp.trim().ifEmpty { draft.contactPhone.trim() },
                    placement = AdvertPlacement.fromWire(draft.placement).wireValue,
                    adTier = draft.adTier.trim().uppercase(Locale.US).ifEmpty { "ALL_USERS" },
                    targetAudience = draft.targetAudience.trim().uppercase(Locale.US).ifEmpty { "ALL" },
                    targetVertical = draft.targetVertical.trim(),
                    targetState = draft.targetState.trim(),
                    targetLga = draft.targetLga.trim(),
                    targetPlace = draft.targetPlace.trim(),
                    priceNgn = draft.priceNgn.coerceAtLeast(0.0),
                    startIso = formatIsoUtc(draft.startEpoch),
                    endIso = formatIsoUtc(draft.endEpoch),
                    priority = draft.priority,
                    isActive = draft.isActive,
                    notes = draft.notes.trim()
                )
            )
            val dto = resp.body()?.firstOrNull()
            if (resp.isSuccessful && dto != null) {
                val entity = dto.toEntity()
                dao.upsert(entity)
                Result.success(entity)
            } else {
                Result.failure(IllegalStateException(parseError(resp.errorBody()?.string()).ifBlank { "Unable to save advert subscription." }))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun adminDeleteAdvert(
        session: UserSession,
        advertId: String
    ): Result<Boolean> {
        val api = SupabaseClient.api
            ?: return Result.failure(IllegalStateException("Cloud backend is not configured."))
        if (!session.isAdmin) {
            return Result.failure(IllegalStateException("Admin access required."))
        }
        return try {
            val resp = api.adminDeleteAdvert(
                AdminDeleteAdvertRpcRequest(
                    adminId = session.userId,
                    sessionToken = session.sessionToken,
                    id = advertId
                )
            )
            if (resp.isSuccessful) {
                dao.deleteById(advertId)
                Result.success(true)
            } else {
                Result.failure(IllegalStateException(parseError(resp.errorBody()?.string()).ifBlank { "Unable to delete advert." }))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun AdvertSubscriptionDto.toEntity(): AdvertSubscriptionEntity {
        val now = System.currentTimeMillis()
        return AdvertSubscriptionEntity(
            id = id,
            advertiserUserId = advertiserUserId,
            advertiserBusinessName = advertiserBusinessName.orEmpty(),
            title = title,
            subtitle = subtitle.orEmpty(),
            bannerImageUrl = bannerImageUrl.orEmpty(),
            targetUrl = targetUrl.orEmpty(),
            contactPhone = contactPhone.orEmpty(),
            contactWhatsapp = contactWhatsapp.orEmpty().ifBlank { contactPhone.orEmpty() },
            placement = AdvertPlacement.fromWire(placement).wireValue,
            adTier = adTier.orEmpty().ifBlank { "ALL_USERS" }.uppercase(Locale.US),
            targetAudience = targetAudience.orEmpty().ifBlank { "ALL" }.uppercase(Locale.US),
            targetVertical = targetVertical.orEmpty(),
            targetState = targetState.orEmpty(),
            targetLga = targetLga.orEmpty(),
            targetPlace = targetPlace.orEmpty(),
            priceNgn = priceNgn.coerceAtLeast(0.0),
            startEpoch = parseIsoUtc(startIso) ?: now,
            endEpoch = parseIsoUtc(endIso) ?: (now + 30L * 86_400_000L),
            priority = priority,
            isActive = isActive,
            notes = notes.orEmpty(),
            updatedAt = parseIsoUtc(updatedAtIso) ?: now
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
