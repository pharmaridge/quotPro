// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.data.repository

import com.example.data.local.AboutPageContentEntity
import com.example.data.local.AdvertPackageEntity
import com.example.data.local.PortfolioSampleEntity
import com.example.data.local.SiteSabiGrowthDao
import com.example.data.local.SubscriptionPlanEntity
import com.example.data.local.UserSession
import com.example.data.remote.AboutPageContentDto
import com.example.data.remote.AddPortfolioSampleRpcRequest
import com.example.data.remote.AdminDeleteAdvertPackageRpcRequest
import com.example.data.remote.AdminDeleteSubscriptionPlanRpcRequest
import com.example.data.remote.AdminUpdateAboutPageContentRpcRequest
import com.example.data.remote.AdminUpsertAdvertPackageRpcRequest
import com.example.data.remote.AdminUpsertSubscriptionPlanRpcRequest
import com.example.data.remote.AdvertPackageDto
import com.example.data.remote.DeletePortfolioSampleRpcRequest
import com.example.data.remote.ListAdvertPackagesRpcRequest
import com.example.data.remote.ListMyPortfolioSamplesRpcRequest
import com.example.data.remote.ListPublicPortfolioSamplesRpcRequest
import com.example.data.remote.ListSubscriptionPlansRpcRequest
import com.example.data.remote.PortfolioSampleDto
import com.example.data.remote.SubscriptionPlanDto
import com.example.data.remote.SupabaseClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/**
 * Offline-first repository powering:
 * - Admin-configurable Subscription Plans & Entitlements Matrix
 * - Portfolio / Work Sample gallery (persistent; blurred on Freemium fallback)
 * - Investor-grade, Admin-editable About Us CMS (featuring Founder mhyusuf)
 * - Multi-take Advert Subscription Packages (State / LGA / Market / Vertical)
 */
class SiteSabiGrowthRepository(
    private val dao: SiteSabiGrowthDao
) {
    fun observePlans(): Flow<List<SubscriptionPlanEntity>> = dao.observeSubscriptionPlans()
    fun observeAboutContent(): Flow<AboutPageContentEntity?> = dao.observeAboutPageContent()
    fun observeAdvertPackages(): Flow<List<AdvertPackageEntity>> = dao.observeAdvertPackages()
    fun observeSamplesForOwner(ownerUserId: String): Flow<List<PortfolioSampleEntity>> =
        dao.observeSamplesForOwner(ownerUserId)

    suspend fun ensureDefaultsSeeded() = withContext(Dispatchers.IO) {
        if (dao.getSubscriptionPlansOnce().isEmpty()) {
            dao.upsertSubscriptionPlans(defaultSubscriptionPlans())
        }
        if (dao.getAboutPageContentOnce() == null) {
            dao.upsertAboutPageContent(defaultAboutContent())
        }
        if (dao.getAdvertPackagesOnce().isEmpty()) {
            dao.upsertAdvertPackages(defaultAdvertPackages())
        }
    }

    suspend fun syncSubscriptionPlans(includeInactive: Boolean = false): Result<List<SubscriptionPlanEntity>> =
        withContext(Dispatchers.IO) {
            runCatching {
                ensureDefaultsSeeded()
                val api = SupabaseClient.api
                if (api == null) return@runCatching dao.getSubscriptionPlansOnce()
                val res = api.listSubscriptionPlans(ListSubscriptionPlansRpcRequest(includeInactive))
                if (res.isSuccessful) {
                    val mapped = res.body().orEmpty().map { it.toEntity() }
                    if (mapped.isNotEmpty()) {
                        dao.clearSubscriptionPlans()
                        dao.upsertSubscriptionPlans(mapped)
                        return@runCatching mapped
                    }
                }
                dao.getSubscriptionPlansOnce()
            }
        }

    suspend fun adminSavePlan(
        session: UserSession,
        plan: SubscriptionPlanEntity
    ): Result<SubscriptionPlanEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val api = SupabaseClient.api
            val saved = if (api != null && session.sessionToken.isNotBlank()) {
                val res = api.adminUpsertSubscriptionPlan(
                    AdminUpsertSubscriptionPlanRpcRequest(
                        adminId = session.userId,
                        sessionToken = session.sessionToken,
                        planUid = plan.planUid,
                        roleGroup = plan.roleGroup,
                        planTier = plan.planTier,
                        planName = plan.planName,
                        tagline = plan.tagline,
                        priceNgn = plan.priceNgn,
                        durationDays = plan.durationDays,
                        maxQuotes = plan.maxQuotes,
                        maxDevices = plan.maxDevices,
                        canEditDp = plan.canEditDp,
                        sampleImageSlots = plan.sampleImageSlots,
                        canBulkCsv = plan.canBulkCsv,
                        canFlashDeals = plan.canFlashDeals,
                        canPriceAlerts = plan.canPriceAlerts,
                        canListTools = plan.canListTools,
                        searchPriorityBoost = plan.searchPriorityBoost,
                        verifiedBadge = plan.verifiedBadge,
                        customPdfLogo = plan.customPdfLogo,
                        benefitsText = plan.benefitsText,
                        isTrialPlan = plan.isTrialPlan,
                        isDefaultFree = plan.isDefaultFree,
                        isActive = plan.isActive,
                        sortOrder = plan.sortOrder
                    )
                )
                if (!res.isSuccessful) {
                    throw IllegalStateException("Could not save plan (HTTP ${res.code()}).")
                }
                res.body()?.firstOrNull()?.toEntity() ?: plan
            } else {
                plan
            }
            dao.upsertSubscriptionPlans(listOf(saved))
            saved
        }
    }

    suspend fun adminDeletePlan(session: UserSession, planUid: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val api = SupabaseClient.api
                if (api != null && session.sessionToken.isNotBlank()) {
                    val res = api.adminDeleteSubscriptionPlan(
                        AdminDeleteSubscriptionPlanRpcRequest(session.userId, session.sessionToken, planUid)
                    )
                    if (!res.isSuccessful) {
                        throw IllegalStateException("Could not delete plan (HTTP ${res.code()}).")
                    }
                }
                dao.deleteSubscriptionPlan(planUid)
            }
        }

    suspend fun syncAboutContent(): Result<AboutPageContentEntity> = withContext(Dispatchers.IO) {
        runCatching {
            ensureDefaultsSeeded()
            val api = SupabaseClient.api
            if (api == null) return@runCatching dao.getAboutPageContentOnce() ?: defaultAboutContent()
            val res = api.getAboutPageContent()
            if (res.isSuccessful) {
                val dto = res.body()?.firstOrNull()
                if (dto != null) {
                    val entity = dto.toEntity()
                    dao.upsertAboutPageContent(entity)
                    return@runCatching entity
                }
            }
            dao.getAboutPageContentOnce() ?: defaultAboutContent()
        }
    }

    suspend fun adminSaveAboutContent(
        session: UserSession,
        content: AboutPageContentEntity
    ): Result<AboutPageContentEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val api = SupabaseClient.api
            val saved = if (api != null && session.sessionToken.isNotBlank()) {
                val res = api.adminUpdateAboutPageContent(
                    AdminUpdateAboutPageContentRpcRequest(
                        adminId = session.userId,
                        sessionToken = session.sessionToken,
                        companyName = content.companyName,
                        heroHeadline = content.heroHeadline,
                        heroSubheadline = content.heroSubheadline,
                        mission = content.mission,
                        vision = content.vision,
                        executiveStory = content.executiveStory,
                        marketOpportunity = content.marketOpportunity,
                        goalsJson = content.goalsJson,
                        coreValuesJson = content.coreValuesJson,
                        metricsJson = content.metricsJson,
                        teamJson = content.teamJson,
                        investorPitch = content.investorPitch,
                        partnerCtaHeadline = content.partnerCtaHeadline,
                        partnerCtaBody = content.partnerCtaBody,
                        officialWhatsapp = content.officialWhatsapp,
                        officialPhone = content.officialPhone,
                        officialEmail = content.officialEmail,
                        headquarters = content.headquarters
                    )
                )
                if (!res.isSuccessful) {
                    throw IllegalStateException("Could not update About Us page (HTTP ${res.code()}).")
                }
                res.body()?.firstOrNull()?.toEntity() ?: content
            } else {
                content
            }
            dao.upsertAboutPageContent(saved)
            saved
        }
    }

    suspend fun syncAdvertPackages(includeInactive: Boolean = false): Result<List<AdvertPackageEntity>> =
        withContext(Dispatchers.IO) {
            runCatching {
                ensureDefaultsSeeded()
                val api = SupabaseClient.api
                if (api == null) return@runCatching dao.getAdvertPackagesOnce()
                val res = api.listAdvertPackages(ListAdvertPackagesRpcRequest(includeInactive))
                if (res.isSuccessful) {
                    val mapped = res.body().orEmpty().map { it.toEntity() }
                    if (mapped.isNotEmpty()) {
                        dao.clearAdvertPackages()
                        dao.upsertAdvertPackages(mapped)
                        return@runCatching mapped
                    }
                }
                dao.getAdvertPackagesOnce()
            }
        }

    suspend fun adminSaveAdvertPackage(
        session: UserSession,
        pkg: AdvertPackageEntity
    ): Result<AdvertPackageEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val api = SupabaseClient.api
            val saved = if (api != null && session.sessionToken.isNotBlank()) {
                val res = api.adminUpsertAdvertPackage(
                    AdminUpsertAdvertPackageRpcRequest(
                        adminId = session.userId,
                        sessionToken = session.sessionToken,
                        packageUid = pkg.packageUid,
                        packageName = pkg.packageName,
                        adTier = pkg.adTier,
                        targetAudience = pkg.targetAudience,
                        scopeType = pkg.scopeType,
                        targetVertical = pkg.targetVertical,
                        description = pkg.description,
                        priceNgn = pkg.priceNgn,
                        durationDays = pkg.durationDays,
                        maxSlots = pkg.maxSlots,
                        benefitsText = pkg.benefitsText,
                        isActive = pkg.isActive,
                        sortOrder = pkg.sortOrder
                    )
                )
                if (!res.isSuccessful) {
                    throw IllegalStateException("Could not save advert package (HTTP ${res.code()}).")
                }
                res.body()?.firstOrNull()?.toEntity() ?: pkg
            } else {
                pkg
            }
            dao.upsertAdvertPackages(listOf(saved))
            saved
        }
    }

    suspend fun adminDeleteAdvertPackage(session: UserSession, packageUid: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val api = SupabaseClient.api
                if (api != null && session.sessionToken.isNotBlank()) {
                    val res = api.adminDeleteAdvertPackage(
                        AdminDeleteAdvertPackageRpcRequest(session.userId, session.sessionToken, packageUid)
                    )
                    if (!res.isSuccessful) {
                        throw IllegalStateException("Could not delete advert package (HTTP ${res.code()}).")
                    }
                }
                dao.deleteAdvertPackage(packageUid)
            }
        }

    suspend fun fetchPublicSamples(ownerUserId: String): Result<List<PortfolioSampleEntity>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val api = SupabaseClient.api
                if (api == null) return@runCatching dao.getSamplesForOwnerOnce(ownerUserId)
                val res = api.listPublicPortfolioSamples(ListPublicPortfolioSamplesRpcRequest(ownerUserId))
                if (res.isSuccessful) {
                    val mapped = res.body().orEmpty().map { it.toEntity() }
                    dao.clearSamplesForOwner(ownerUserId)
                    if (mapped.isNotEmpty()) dao.upsertSamples(mapped)
                    return@runCatching mapped
                }
                dao.getSamplesForOwnerOnce(ownerUserId)
            }
        }

    suspend fun syncMySamples(session: UserSession): Result<List<PortfolioSampleEntity>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val api = SupabaseClient.api
                if (api == null || session.sessionToken.isBlank()) {
                    return@runCatching dao.getSamplesForOwnerOnce(session.userId)
                }
                val res = api.listMyPortfolioSamples(
                    ListMyPortfolioSamplesRpcRequest(session.userId, session.sessionToken)
                )
                if (res.isSuccessful) {
                    val mapped = res.body().orEmpty().map { it.toEntity() }
                    dao.clearSamplesForOwner(session.userId)
                    if (mapped.isNotEmpty()) dao.upsertSamples(mapped)
                    return@runCatching mapped
                }
                dao.getSamplesForOwnerOnce(session.userId)
            }
        }

    suspend fun addPortfolioSample(
        session: UserSession,
        title: String,
        imageUrl: String,
        category: String = "WORK_SAMPLE",
        caption: String = ""
    ): Result<PortfolioSampleEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val api = SupabaseClient.api
                ?: throw IllegalStateException("Connect online to save work sample images.")
            val res = api.addPortfolioSample(
                AddPortfolioSampleRpcRequest(
                    userId = session.userId,
                    sessionToken = session.sessionToken,
                    title = title,
                    imageUrl = imageUrl,
                    category = category,
                    caption = caption
                )
            )
            if (!res.isSuccessful) {
                val errBody = res.errorBody()?.string().orEmpty()
                throw IllegalStateException(
                    extractRpcError(errBody) ?: "Could not add sample image (HTTP ${res.code()})."
                )
            }
            val saved = res.body()?.firstOrNull()?.toEntity()
                ?: throw IllegalStateException("Server did not return the saved sample.")
            dao.upsertSamples(listOf(saved))
            saved
        }
    }

    suspend fun deletePortfolioSample(session: UserSession, sampleUid: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val api = SupabaseClient.api
                if (api != null && session.sessionToken.isNotBlank()) {
                    val res = api.deletePortfolioSample(
                        DeletePortfolioSampleRpcRequest(session.userId, session.sessionToken, sampleUid)
                    )
                    if (!res.isSuccessful) {
                        throw IllegalStateException("Could not delete sample image (HTTP ${res.code()}).")
                    }
                }
                dao.deleteSample(sampleUid)
            }
        }

    private fun extractRpcError(raw: String): String? {
        if (raw.isBlank()) return null
        return runCatching {
            org.json.JSONObject(raw).optString("message").takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    private fun SubscriptionPlanDto.toEntity() = SubscriptionPlanEntity(
        planUid = planUid,
        roleGroup = roleGroup ?: "ARTISAN_ENGINEER",
        planTier = planTier ?: "FREE",
        planName = planName,
        tagline = tagline.orEmpty(),
        priceNgn = priceNgn,
        durationDays = durationDays,
        maxQuotes = maxQuotes,
        maxDevices = maxDevices,
        canEditDp = canEditDp,
        sampleImageSlots = sampleImageSlots,
        canBulkCsv = canBulkCsv,
        canFlashDeals = canFlashDeals,
        canPriceAlerts = canPriceAlerts,
        canListTools = canListTools,
        searchPriorityBoost = searchPriorityBoost,
        verifiedBadge = verifiedBadge,
        customPdfLogo = customPdfLogo,
        benefitsText = benefitsText.orEmpty(),
        isTrialPlan = isTrialPlan,
        isDefaultFree = isDefaultFree,
        isActive = isActive,
        sortOrder = sortOrder
    )

    private fun PortfolioSampleDto.toEntity() = PortfolioSampleEntity(
        sampleUid = sampleUid,
        ownerUserId = ownerUserId,
        title = title.orEmpty(),
        category = category ?: "WORK_SAMPLE",
        imageUrl = imageUrl,
        caption = caption.orEmpty(),
        isBlurred = isBlurred,
        sortOrder = sortOrder
    )

    private fun AboutPageContentDto.toEntity() = AboutPageContentEntity(
        id = 1,
        companyName = companyName ?: "SiteSabi",
        heroHeadline = heroHeadline.orEmpty(),
        heroSubheadline = heroSubheadline.orEmpty(),
        mission = mission.orEmpty(),
        vision = vision.orEmpty(),
        executiveStory = executiveStory.orEmpty(),
        marketOpportunity = marketOpportunity.orEmpty(),
        goalsJson = goalsJson ?: "[]",
        coreValuesJson = coreValuesJson ?: "[]",
        metricsJson = metricsJson ?: "[]",
        teamJson = teamJson ?: "[]",
        investorPitch = investorPitch.orEmpty(),
        partnerCtaHeadline = partnerCtaHeadline.orEmpty(),
        partnerCtaBody = partnerCtaBody.orEmpty(),
        officialWhatsapp = officialWhatsapp?.ifBlank { "07043979846" } ?: "07043979846",
        officialPhone = officialPhone?.ifBlank { "07019923947" } ?: "07019923947",
        officialEmail = officialEmail.orEmpty(),
        headquarters = headquarters?.ifBlank { "Nigeria" } ?: "Nigeria"
    )

    private fun AdvertPackageDto.toEntity() = AdvertPackageEntity(
        packageUid = packageUid,
        packageName = packageName,
        adTier = adTier ?: "ALL_USERS",
        targetAudience = targetAudience ?: "ALL",
        scopeType = scopeType ?: "STATE",
        targetVertical = targetVertical ?: "ALL",
        description = description.orEmpty(),
        priceNgn = priceNgn,
        durationDays = durationDays,
        maxSlots = maxSlots,
        benefitsText = benefitsText.orEmpty(),
        isActive = isActive,
        sortOrder = sortOrder
    )

    companion object {
        fun defaultSubscriptionPlans(): List<SubscriptionPlanEntity> = listOf(
            SubscriptionPlanEntity(
                planUid = "artisan-trial-30d",
                roleGroup = "ARTISAN_ENGINEER",
                planTier = "PAID",
                planName = "1-Month Free Trial (All Paid Features)",
                tagline = "Try every Pro feature free for 30 days — auto-falls back to Freemium after trial.",
                priceNgn = 0.0,
                durationDays = 30,
                maxQuotes = -1,
                maxDevices = 2,
                canEditDp = true,
                sampleImageSlots = 10,
                canPriceAlerts = true,
                canListTools = true,
                searchPriorityBoost = 10,
                verifiedBadge = true,
                customPdfLogo = true,
                benefitsText = "All paid Artisan & Engineer features unlocked for 30 days\nUnlimited quotations (Materials+Labor, Labor Only, Materials Only)\nEdit Display Picture + up to 10 unblurred work sample photos\nLive material price-change alerts & list tools for lease\nAuto-falls back to Forever Free (Freemium) after 30 days",
                isTrialPlan = true,
                sortOrder = 0
            ),
            SubscriptionPlanEntity(
                planUid = "artisan-freemium",
                roleGroup = "ARTISAN_ENGINEER",
                planTier = "FREE",
                planName = "Freemium (Forever Free)",
                tagline = "Stay searchable forever after your 1-month trial — DP stays visible, no edit button.",
                priceNgn = 0.0,
                durationDays = 3650,
                maxQuotes = 2,
                maxDevices = 1,
                canEditDp = false,
                sampleImageSlots = 0,
                benefitsText = "Public Service Space profile & client ratings\nDisplay Picture stays visible (Edit DP locked on Freemium)\nPreviously uploaded work samples remain stored (blurred until renewal)\nUp to 2 active quotes / month\nBrowse live prices & rent tools from others",
                isDefaultFree = true,
                sortOrder = 1
            ),
            SubscriptionPlanEntity(
                planUid = "artisan-pro",
                roleGroup = "ARTISAN_ENGINEER",
                planTier = "PAID",
                planName = "Pro Artisan & Engineer",
                tagline = "Priority search, unlimited quotes, DP editing & unblurred portfolio samples.",
                priceNgn = 3500.0,
                durationDays = 30,
                maxQuotes = -1,
                maxDevices = 2,
                canEditDp = true,
                sampleImageSlots = 10,
                canPriceAlerts = true,
                canListTools = true,
                searchPriorityBoost = 10,
                verifiedBadge = true,
                customPdfLogo = true,
                benefitsText = "Verified Pro Badge + priority placement above Free listings\nUnlimited quotes + custom business logo & PDF export\nEdit Display Picture anytime + 10 unblurred work sample slots\nReal-time material price-change alerts\nList your own tools & equipment for lease or sale",
                sortOrder = 2
            ),
            SubscriptionPlanEntity(
                planUid = "artisan-premium",
                roleGroup = "ARTISAN_ENGINEER",
                planTier = "PREMIUM",
                planName = "Premium Top Ranked",
                tagline = "Pinned FIRST in search lists before all other factors, plus maximum sample slots.",
                priceNgn = 8500.0,
                durationDays = 30,
                maxQuotes = -1,
                maxDevices = 4,
                canEditDp = true,
                sampleImageSlots = 24,
                canPriceAlerts = true,
                canListTools = true,
                searchPriorityBoost = 100,
                verifiedBadge = true,
                customPdfLogo = true,
                benefitsText = "ALWAYS ranked FIRST in Service Space search results\nAll Pro features + 24 unblurred work sample gallery slots\nEdit Display Picture & branding across up to 4 devices\nTop-tier Verified Badge + direct WhatsApp samples & hire CTA\nDedicated Admin onboarding support via WhatsApp",
                sortOrder = 3
            ),
            SubscriptionPlanEntity(
                planUid = "seller-free",
                roleGroup = "SELLER",
                planTier = "FREE",
                planName = "Free Shop (Forever)",
                tagline = "List your building materials shop on the map forever — zero monthly fee.",
                priceNgn = 0.0,
                durationDays = 3650,
                maxQuotes = -1,
                maxDevices = 1,
                canEditDp = false,
                sampleImageSlots = 0,
                benefitsText = "Standard map pin & Materials Market shop profile\nUnlimited individual live price updates\nDisplay Picture stays visible (Edit DP locked on Freemium)\nPreviously uploaded sample/catalog images stay blurred until renewal\nDirect client WhatsApp & Call contact buttons",
                isDefaultFree = true,
                sortOrder = 10
            ),
            SubscriptionPlanEntity(
                planUid = "seller-featured",
                roleGroup = "SELLER",
                planTier = "PAID",
                planName = "Featured Shop",
                tagline = "Highlighted pin, bulk CSV price imports, Flash Deals & unblurred catalog photos.",
                priceNgn = 5000.0,
                durationDays = 30,
                maxQuotes = -1,
                maxDevices = 2,
                canEditDp = true,
                sampleImageSlots = 12,
                canBulkCsv = true,
                canFlashDeals = true,
                canPriceAlerts = true,
                searchPriorityBoost = 20,
                verifiedBadge = true,
                customPdfLogo = true,
                benefitsText = "Highlighted map pin & priority placement above Free shops\nEdit shop Display Picture + 12 unblurred catalog/sample slots\nBulk CSV price list import (up to 200 items at once)\nPost time-limited Flash Deals (cement, rods, roofing promos)\nVerified Featured Shop badge + WhatsApp catalog CTA",
                sortOrder = 11
            ),
            SubscriptionPlanEntity(
                planUid = "seller-premium",
                roleGroup = "SELLER",
                planTier = "PREMIUM",
                planName = "Premium Flagship Shop",
                tagline = "Pinned #1 in local category & materials searches with maximum visibility.",
                priceNgn = 12000.0,
                durationDays = 30,
                maxQuotes = -1,
                maxDevices = 4,
                canEditDp = true,
                sampleImageSlots = 30,
                canBulkCsv = true,
                canFlashDeals = true,
                canPriceAlerts = true,
                searchPriorityBoost = 100,
                verifiedBadge = true,
                customPdfLogo = true,
                benefitsText = "ALWAYS ranked FIRST in Materials Market category searches\nEdit Display Picture + 30 unblurred catalog & showroom slots\nBulk CSV price updates + unlimited Flash Deals\nUse up to 4 shop attendant devices simultaneously\nDirect Admin spotlight & promo coordination on WhatsApp",
                sortOrder = 12
            )
        )

        fun defaultAboutContent(): AboutPageContentEntity = AboutPageContentEntity(
            id = 1,
            companyName = "SiteSabi",
            heroHeadline = "Building Africa's Most Trusted Digital Construction & Materials Operating System",
            heroSubheadline = "Connecting verified artisans, site engineers, building-material markets, and property owners with transparent BOQ quoting, live local pricing, and zero-friction WhatsApp commerce.",
            mission = "To digitize every construction site, trade workshop, and building-material plaza in Nigeria and across Africa — giving skilled professionals precision quoting tools and giving homeowners, developers, and diaspora clients transparent access to trusted talent and live material prices.",
            vision = "To become the default trust, discovery, and procurement layer powering multi-billion-dollar residential, commercial, and infrastructure construction across emerging markets.",
            executiveStory = "Construction in Nigeria is a multi-trillion-naira backbone economy, yet most projects still lose 18%–35% of budgets to opaque quotations, unverified tradesmen, fragmented material pricing, and zero digital record-keeping.\n\nSiteSabi solves this at the ground level — built specifically for how real Nigerian construction works. Our offline-first Android app empowers artisans and site engineers across 25+ trades to generate stage-by-stage bills of quantities (Materials + Labor, Labor Only, or Materials Only) in minutes, complete with branded PDF exports and real local price lookups. Simultaneously, our fast Web PWA connects property owners directly to ranked local professionals, material markets, equipment leases, and live flash deals via instant WhatsApp & call flows — eliminating middleman friction and fake listings.",
            marketOpportunity = "Across Nigeria's 36 states & FCT, millions of active residential builds, renovations, and commercial developments rely on informal networks. By combining a zero-cost Freemium growth magnet for material shops with a 1-month full-access trial for artisans and engineers, SiteSabi captures both supply and demand sides simultaneously — monetizing cleanly through tiered subscriptions, Top-Ranked search placements, and geo-targeted advert campaigns (by State, LGA, Market, and Trade Vertical).",
            goalsJson = """[{"title":"Scale to 100,000+ Verified Pros & Shops","detail":"Onboard artisans, COREN/NIOB-aligned engineers, and material plazas across all 36 states & FCT."},{"title":"Live National Material Price Index","detail":"Expand crowdsourced & shop-verified daily prices for cement, steel rods, roofing, solar, tiles, and finishing materials."},{"title":"Diaspora & Enterprise Project Assurance","detail":"Enable remote landlords and institutional developers to verify quotes, inspect portfolios, and hire safely."},{"title":"Embedded Financing & Bulk Logistics","detail":"Lay the digital foundation for trusted material-credit partnerships and hyper-local delivery coordination."}]""",
            coreValuesJson = """[{"title":"Radical Transparency","detail":"Every quote is broken down by stage, unit price, and mode (Materials+Labor, Labor Only, or Materials Only)."},{"title":"Offline-First Reliability","detail":"Built for active construction sites — works without data and syncs effortlessly when online."},{"title":"Merit + Verification","detail":"Ratings, real work samples, and clear tier badges help quality professionals stand out fairly."},{"title":"Direct Human Commerce","detail":"Zero forced chatbot barriers — clients call or open flow-specific WhatsApp chats straight with verified pros."}]""",
            metricsJson = """[{"label":"Supported Trades","value":"25+"},{"label":"Quote Modes","value":"3 Full Modes"},{"label":"Trial Onboarding","value":"1 Month Free"},{"label":"Geo Reach","value":"36 States + FCT"}]""",
            teamJson = """[{"name":"Mohammed Hayatudeen Yusuf (mhyusuf)","rank":"Founder & Chief Executive Officer","bio":"Visionary builder behind SiteSabi. Passionate about transforming Nigeria's construction and building-materials economy with practical, offline-first mobile engineering, transparent costing, and direct market trust.","photoUrl":"founder_mhyusuf","isFounder":true}]""",
            investorPitch = "Why Partner With or Invest in SiteSabi Now:\n• Capital-Efficient Dual Architecture: Engineered on ultra-lean cloud infrastructure (Supabase + Turso + Cloudflare R2 zero-egress storage + Cloudinary Free for ad banners), keeping operating costs remarkably low while scaling nationwide.\n• Sticky Utility Drives Organic Discovery: Unlike empty directory apps, artisans and engineers use SiteSabi daily to prepare real client quotes and PDFs — naturally powering supply and demand growth.\n• Multiple Clear Revenue Streams: Recurring Artisan/Engineer Pro & Premium plans, Featured/Premium Building-Material Shop subscriptions, and hyper-targeted Advert tiers segmented by Audience, State, LGA, Market, and Vertical.\n• Real Enforcement & Zero Leak: Subscription limits, automated Freemium fallback, DP edit locks, and blurred portfolio retention turn every active user into a high-converting renewal lead.\n\nWhether you are an angel investor, venture partner, building-material distributor, real-estate developer, trade association, or strategic individual — we invite you to join us in modernizing African construction.",
            partnerCtaHeadline = "Ready to Partner, Invest, or Scale With SiteSabi?",
            partnerCtaBody = "Reach the Founder directly on WhatsApp or phone to request our partnership brief, live traction walkthrough, or state-level rollout collaboration.",
            officialWhatsapp = "07043979846",
            officialPhone = "07019923947",
            officialEmail = "",
            headquarters = "Nigeria"
        )

        fun defaultAdvertPackages(): List<AdvertPackageEntity> = listOf(
            AdvertPackageEntity(
                packageUid = "ad-guest-vertical",
                packageName = "Guest Vertical Spotlight",
                adTier = "VERTICAL_GUEST",
                targetAudience = "UNREGISTERED",
                scopeType = "STATE",
                targetVertical = "SINGLE_VERTICAL",
                description = "Reach unregistered visitors actively browsing a single chosen trade vertical in your State.",
                priceNgn = 15000.0,
                durationDays = 30,
                maxSlots = 1,
                benefitsText = "Shown to guest visitors browsing your chosen vertical\nCloudinary-optimized high-speed banner display\nDirect WhatsApp & Call CTA to your sales line\nIdeal for focused trade promotions & clearance sales",
                sortOrder = 1
            ),
            AdvertPackageEntity(
                packageUid = "ad-guest-all-verticals",
                packageName = "Guest All-Verticals Takeover",
                adTier = "VERTICAL_GUEST",
                targetAudience = "UNREGISTERED",
                scopeType = "STATE",
                targetVertical = "ALL",
                description = "Capture every unregistered client browsing any vertical across your chosen State.",
                priceNgn = 28000.0,
                durationDays = 30,
                maxSlots = 2,
                benefitsText = "Appears across ALL verticals for unregistered browsers\nHigh top-of-funnel homeowner & developer reach\nGeo-scoped to your State with optional LGA focus",
                sortOrder = 2
            ),
            AdvertPackageEntity(
                packageUid = "ad-market-local",
                packageName = "Market / Plaza Hyper-Local Ad",
                adTier = "TARGETED_LOCAL",
                targetAudience = "CLIENT",
                scopeType = "MARKET",
                targetVertical = "ALL",
                description = "Dominate buyers searching inside a specific building-material market or plaza.",
                priceNgn = 18000.0,
                durationDays = 30,
                maxSlots = 1,
                benefitsText = "Targets active shoppers by exact Market / Plaza & LGA\nBest for cement, rods, tiles, plumbing & electrical plazas\nInstant WhatsApp catalog inquiry button",
                sortOrder = 3
            ),
            AdvertPackageEntity(
                packageUid = "ad-pros-trade",
                packageName = "Artisans & Engineers Pro Network",
                adTier = "TARGETED_LOCAL",
                targetAudience = "ARTISAN",
                scopeType = "LGA",
                targetVertical = "SINGLE_VERTICAL",
                description = "Sell tools, consumables, or wholesale materials directly to active artisans & engineers.",
                priceNgn = 22000.0,
                durationDays = 30,
                maxSlots = 1,
                benefitsText = "Shown exclusively to signed-in Artisans & Site Engineers\nFilter by State, LGA & specific trade vertical\nGreat for power tools, PPE, formwork & wholesale stock",
                sortOrder = 4
            ),
            AdvertPackageEntity(
                packageUid = "ad-sellers-b2b",
                packageName = "Shop Owners B2B Supply Campaign",
                adTier = "TARGETED_LOCAL",
                targetAudience = "SELLER",
                scopeType = "STATE",
                targetVertical = "ALL",
                description = "Distributors & manufacturers: reach building-material shop owners looking to restock.",
                priceNgn = 35000.0,
                durationDays = 30,
                maxSlots = 2,
                benefitsText = "Exclusive B2B reach to registered Shop Owners\nState-wide or multi-LGA targeting\nDirect wholesale WhatsApp ordering flow",
                sortOrder = 5
            ),
            AdvertPackageEntity(
                packageUid = "ad-all-national",
                packageName = "All-Users National Spotlight",
                adTier = "ALL_USERS",
                targetAudience = "ALL",
                scopeType = "NATIONAL",
                targetVertical = "ALL",
                description = "Maximum brand dominance across every user type, every vertical, and every Nigerian state.",
                priceNgn = 75000.0,
                durationDays = 30,
                maxSlots = 3,
                benefitsText = "Reaches Clients, Artisans, Engineers, Shop Owners & Guests\nHome Hero + Service Space + Materials Market + Tool Lease\nPriority rotation & dedicated campaign setup on WhatsApp",
                sortOrder = 6
            )
        )
    }
}
