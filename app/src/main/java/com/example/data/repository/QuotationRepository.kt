// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.data.repository

import com.example.data.local.AppDatabase
import com.example.data.local.ArtisanServiceDao
import com.example.data.local.ArtisanServiceEntity
import com.example.data.local.CustomerProfileDao
import com.example.data.local.CustomerProfileEntity
import com.example.data.local.CustomerWithQuotations
import com.example.data.local.MaterialRateEntity
import com.example.data.local.ProjectDao
import com.example.data.local.ProjectEntity
import com.example.data.local.ProjectStageEntity
import com.example.data.local.ProjectWithQuotations
import com.example.data.local.QuotationDao
import com.example.data.local.QuotationEntity
import com.example.data.local.QuotationItemEntity
import com.example.data.local.QuotationWithDetails
import com.example.data.local.LimitPeriodType
import com.example.data.local.SubscriptionBlockReason
import com.example.data.local.UserSession
import com.example.data.local.parseAllowedVerticalsCsv
import com.example.domain.model.BlockDamageSummary
import com.example.domain.model.CalculatedQuoteDraft
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class SavedQuotationTotals(
    val materialsSubtotal: Double,
    val servicesSubtotal: Double,
    val damagesPlusTotal: Double,
    val damagesMinusTotal: Double,
    val laborFee: Double,
    val grandTotal: Double
)

class QuotationRepository(
    private val dao: QuotationDao,
    private val customerDao: CustomerProfileDao,
    private val projectDao: ProjectDao,
    private val artisanServiceDao: ArtisanServiceDao,
    private val authRepository: AuthRepository? = null
) {

    fun observeQuotationsForUser(userId: String): Flow<List<QuotationWithDetails>> {
        return dao.observeQuotationsForUser(userId).map { list ->
            list.filterNot { it.quotation.tradeType == com.example.domain.calculator.SELLER_PRICE_LIST_TRADE_TYPE }
        }
    }

    fun observeSellerPriceLists(userId: String): Flow<List<QuotationWithDetails>> {
        return dao.observeQuotationsForUser(userId).map { list ->
            list.filter { it.quotation.tradeType == com.example.domain.calculator.SELLER_PRICE_LIST_TRADE_TYPE }
        }
    }

    suspend fun saveSellerPriceList(
        draft: com.example.domain.calculator.PriceListDraft,
        session: UserSession
    ): Long {
        val existingCount = dao.countQuotationsForUser(session.userId)
        val (entity, items) = com.example.domain.calculator.SellerPriceListCalculator.toRoomRecords(
            draft = draft,
            session = session,
            existingCount = existingCount
        )
        return dao.saveFullQuotation(entity, items, emptyList())
    }

    suspend fun deleteSellerPriceList(localId: Long) {
        dao.deleteQuotationById(localId)
    }

    fun observeQuotationById(quotationId: Long): Flow<QuotationWithDetails?> {
        return dao.observeQuotationById(quotationId)
    }

    fun observeProjectsForUser(userId: String): Flow<List<ProjectWithQuotations>> {
        return projectDao.observeProjectsForUser(userId)
    }

    fun observeCustomersForUser(userId: String): Flow<List<CustomerProfileEntity>> {
        return customerDao.observeCustomersForUser(userId)
    }

    fun observeCustomersWithQuotations(userId: String): Flow<List<CustomerWithQuotations>> {
        return customerDao.observeCustomersWithQuotations(userId)
    }

    fun observeAllMarketRates(): Flow<List<MaterialRateEntity>> {
        return dao.observeAllRates()
    }

    fun observeMarketRatesForUser(userId: String): Flow<List<MaterialRateEntity>> {
        return dao.observeRatesForUser(userId)
    }

    fun observeMarketRatesMap(): Flow<Map<String, Double>> {
        return dao.observeAllRates().map { list ->
            list.associate { it.rateKey to it.effectiveUnitPriceNgn() }
        }
    }

    fun observeMarketRatesBatchSpecs(): Flow<Map<String, Pair<Double, Double>>> {
        return dao.observeAllRates().map { list ->
            list.filter { it.unitQuantity > 1.0 }
                .associate { it.rateKey to (it.unitPriceNgn to it.unitQuantity.coerceAtLeast(1.0)) }
        }
    }

    fun observeMarketRatesBatchSpecs(userId: String): Flow<Map<String, Pair<Double, Double>>> {
        return dao.observeRatesForUser(userId).map { list ->
            list.filter { it.unitQuantity > 1.0 }
                .associate { it.rateKey to (it.unitPriceNgn to it.unitQuantity.coerceAtLeast(1.0)) }
        }
    }

    fun observeArtisanServicesForUser(userId: String): Flow<List<ArtisanServiceEntity>> {
        return artisanServiceDao.observeServicesForUser(userId)
    }

    suspend fun ensureCatalogSeeded() {
        AppDatabase.ensureSeededCatalog(dao, artisanServiceDao)
    }

    suspend fun upsertCustomerProfile(customer: CustomerProfileEntity): Long {
        val now = System.currentTimeMillis()
        return if (customer.id == 0L) {
            customerDao.insertCustomer(customer.copy(createdAt = now, updatedAt = now))
        } else {
            customerDao.updateCustomer(customer.copy(updatedAt = now))
            customer.id
        }
    }

    suspend fun deleteCustomerProfile(customerId: Long) {
        customerDao.deleteCustomerById(customerId)
    }

    suspend fun upsertProject(project: ProjectEntity): Long {
        val now = System.currentTimeMillis()
        return if (project.id == 0L) {
            projectDao.insertProject(project.copy(createdAt = now, updatedAt = now))
        } else {
            projectDao.updateProject(project.copy(updatedAt = now))
            project.id
        }
    }

    suspend fun updateProjectStatus(projectId: Long, status: String) {
        projectDao.updateProjectStatus(projectId, status)
    }

    suspend fun deleteProject(projectId: Long) {
        projectDao.deleteProjectById(projectId)
    }

    suspend fun updateMarketRate(rate: MaterialRateEntity) {
        dao.upsertRate(rate.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun addCustomMaterial(
        ownerUserId: String,
        label: String,
        category: String,
        unit: String,
        unitPriceNgn: Double,
        unitQuantity: Double = 1.0
    ) {
        val key = "custom_mat_${UUID.randomUUID().toString().take(8)}"
        dao.upsertRate(
            MaterialRateEntity(
                rateKey = key,
                label = label.trim(),
                category = category,
                unitPriceNgn = unitPriceNgn.coerceAtLeast(0.0),
                unit = unit.trim().ifBlank { "unit" },
                unitQuantity = unitQuantity.coerceAtLeast(1.0),
                isCustom = true,
                ownerUserId = ownerUserId,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteCustomMaterial(rateKey: String) {
        dao.deleteCustomRate(rateKey)
    }

    suspend fun saveArtisanService(service: ArtisanServiceEntity): Long {
        val updated = service.copy(
            unitQuantity = service.unitQuantity.coerceAtLeast(1.0),
            updatedAt = System.currentTimeMillis()
        )
        return if (updated.id == 0L) {
            artisanServiceDao.insertService(updated)
        } else {
            artisanServiceDao.updateService(updated)
            updated.id
        }
    }

    suspend fun addCustomArtisanService(
        ownerUserId: String,
        name: String,
        tradeCategory: String,
        description: String,
        unitLabel: String,
        unitPriceNgn: Double,
        estimatedDays: Int,
        unitQuantity: Double = 1.0
    ): Long {
        val code = "svc_custom_${UUID.randomUUID().toString().take(8)}"
        return artisanServiceDao.insertService(
            ArtisanServiceEntity(
                ownerUserId = ownerUserId,
                serviceCode = code,
                name = name.trim(),
                tradeCategory = tradeCategory,
                description = description.trim(),
                unitLabel = unitLabel.trim().ifBlank { "service" },
                unitPriceNgn = unitPriceNgn.coerceAtLeast(0.0),
                unitQuantity = unitQuantity.coerceAtLeast(1.0),
                estimatedDays = estimatedDays.coerceAtLeast(1),
                isCustom = true,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteCustomArtisanService(serviceId: Long) {
        artisanServiceDao.deleteCustomServiceById(serviceId)
    }

    suspend fun saveQuoteFromDraft(
        session: UserSession,
        title: String,
        clientName: String,
        clientPhone: String,
        clientAddress: String,
        selectedCustomerId: Long? = null,
        selectedProjectId: Long? = null,
        projectStartDateEpoch: Long,
        notes: String,
        draft: CalculatedQuoteDraft,
        existingQuoteId: Long = 0L,
        authoritativeNowEpoch: Long = System.currentTimeMillis(),
        clockTampered: Boolean = false
    ): Result<Long> {
        var reservedOnline = false
        val generatedQuoteUid = UUID.randomUUID().toString()
        val cachedAccount = dao.getLocalAccountById(session.userId)

        val evaluatedClock = authRepository?.evaluateDeviceClock()
        val effectiveNow = evaluatedClock?.authoritativeNowEpoch ?: authoritativeNowEpoch
        val effectiveTampered = clockTampered || (evaluatedClock?.clockTampered == true)

        val resolvedStartEpoch = cachedAccount?.subscriptionStartEpoch ?: session.subscriptionStartEpoch
        val resolvedEndEpoch = cachedAccount?.subscriptionEndEpoch ?: session.subscriptionEndEpoch
        val resolvedPeriod = cachedAccount?.quoteLimitPeriod?.let { LimitPeriodType.fromRaw(it) } ?: session.quoteLimitPeriod
        val resolvedCustomDays = (cachedAccount?.quoteLimitCustomDays ?: session.quoteLimitCustomDays).coerceIn(1, 3650)
        val resolvedWindowStart = cachedAccount?.quoteWindowStartEpoch ?: session.quoteWindowStartEpoch
        val mergedRawUsed = maxOf(session.quotesUsed, cachedAccount?.quotesUsed ?: 0)
        val effectiveSession = session.copy(
            isActive = cachedAccount?.isActive ?: session.isActive,
            subscriptionStartEpoch = resolvedStartEpoch,
            subscriptionEndEpoch = resolvedEndEpoch,
            maxQuotes = cachedAccount?.maxQuotes ?: session.maxQuotes,
            quotesUsed = mergedRawUsed,
            maxDevices = cachedAccount?.maxDevices ?: session.maxDevices,
            activeDevicesCount = cachedAccount?.activeDevicesCount ?: session.activeDevicesCount,
            allowedVerticals = cachedAccount?.allowedVerticals?.let { parseAllowedVerticalsCsv(it) } ?: session.allowedVerticals,
            quoteLimitPeriod = resolvedPeriod,
            quoteLimitCustomDays = resolvedCustomDays,
            quoteWindowStartEpoch = resolvedWindowStart
        )
        val blockReason = effectiveSession.blockReason(effectiveNow, effectiveTampered)
        val blocked = if (existingQuoteId == 0L) {
            blockReason != SubscriptionBlockReason.NONE
        } else {
            blockReason == SubscriptionBlockReason.SUSPENDED ||
                blockReason == SubscriptionBlockReason.CLOCK_TAMPERED ||
                blockReason == SubscriptionBlockReason.DAYS_EXPIRED
        }
        if (blocked) {
            return Result.failure(
                IllegalStateException(
                    when (blockReason) {
                        SubscriptionBlockReason.SUSPENDED ->
                            "Your account is suspended. Contact SiteSabi Admin to restore access."
                        SubscriptionBlockReason.CLOCK_TAMPERED ->
                            "Device clock rollback detected. Turn on Automatic Date & Time and refresh your account."
                        SubscriptionBlockReason.DAYS_EXPIRED ->
                            "Your subscription days have expired. Ask the Admin to re-subscribe your account."
                        SubscriptionBlockReason.QUOTA_REACHED ->
                            "Subscription limit of ${effectiveSession.maxQuotes} quotation(s) (${effectiveSession.quoteLimitPeriod.displaySuffix(effectiveSession.quoteLimitCustomDays)}) reached. Ask the Admin to re-subscribe your account."
                        SubscriptionBlockReason.NONE -> "Subscription verification failed."
                    }
                )
            )
        }
        if (!effectiveSession.supportsTrade(draft.tradeType)) {
            return Result.failure(
                IllegalStateException("${draft.tradeType.shortTitle} is not enabled on your subscription plan.")
            )
        }

        if (existingQuoteId == 0L) {
            if (!effectiveSession.isAdmin && effectiveSession.authSource == "SUPABASE" && authRepository != null) {
                when (val outcome = authRepository.reserveServerQuoteForSave(generatedQuoteUid)) {
                    is QuoteReservationOutcome.ReservedOnline -> {
                        reservedOnline = true
                    }
                    is QuoteReservationOutcome.RejectedByServer -> {
                        return Result.failure(IllegalStateException(outcome.message))
                    }
                    QuoteReservationOutcome.OfflineFallback -> {
                        val currentPending = cachedAccount?.pendingQuotesDelta ?: 0
                        val offlineLimit = effectiveSession.offlineBufferLimit(currentPending, effectiveNow)
                        if (effectiveSession.maxQuotes >= 0 && currentPending >= offlineLimit) {
                            val serverRemainingAtSync = (effectiveSession.remainingQuotes(effectiveNow) + currentPending)
                                .coerceAtMost(effectiveSession.maxQuotes)
                            val msg = if (effectiveSession.activeDevicesCount > 1) {
                                "Offline multi-device quota guard: ${effectiveSession.activeDevicesCount} devices share $serverRemainingAtSync remaining quote(s). Connect to the internet to verify quota before creating this quote."
                            } else {
                                "Subscription limit reached (${effectiveSession.maxQuotes} quotes ${effectiveSession.quoteLimitPeriod.displaySuffix(effectiveSession.quoteLimitCustomDays)}). Connect online and contact Admin to re-subscribe."
                            }
                            return Result.failure(IllegalStateException(msg))
                        }
                    }
                }
            }
        }

        val existing = if (existingQuoteId > 0L) dao.getQuotationByIdOnce(existingQuoteId) else null
        val quoteNumber = existing?.quotation?.quoteNumber ?: generateQuoteNumber(draft.tradeType.shortTitle)
        val cleanName = clientName.trim()
        val cleanPhone = clientPhone.trim()
        val cleanAddress = clientAddress.trim()
        val now = System.currentTimeMillis()

        // Ensure a normalized CustomerProfileEntity exists and link it
        val resolvedCustomerId: Long = when {
            selectedCustomerId != null && selectedCustomerId > 0L -> {
                val existingCustomer = customerDao.getCustomerById(selectedCustomerId)
                if (existingCustomer != null) {
                    customerDao.updateCustomer(
                        existingCustomer.copy(
                            fullName = cleanName.ifBlank { existingCustomer.fullName },
                            phone = cleanPhone.ifBlank { existingCustomer.phone },
                            siteAddress = cleanAddress.ifBlank { existingCustomer.siteAddress },
                            updatedAt = now
                        )
                    )
                }
                selectedCustomerId
            }
            else -> {
                val matched = customerDao.findMatchingCustomer(session.userId, cleanName, cleanPhone)
                if (matched != null) {
                    customerDao.updateCustomer(
                        matched.copy(
                            siteAddress = cleanAddress.ifBlank { matched.siteAddress },
                            updatedAt = now
                        )
                    )
                    matched.id
                } else {
                    customerDao.insertCustomer(
                        CustomerProfileEntity(
                            ownerUserId = session.userId,
                            fullName = cleanName,
                            phone = cleanPhone,
                            siteAddress = cleanAddress,
                            createdAt = now,
                            updatedAt = now
                        )
                    )
                }
            }
        }

        val resolvedTitle = title.trim().ifBlank { "${draft.tradeType.shortTitle} Estimate for $cleanName" }

        // Ensure a local ProjectEntity exists in Room and link this quotation to it
        val resolvedProjectId: Long = when {
            selectedProjectId != null && selectedProjectId > 0L -> {
                val existingProject = projectDao.getProjectByIdOnce(selectedProjectId)
                if (existingProject != null) {
                    projectDao.updateProject(
                        existingProject.copy(
                            customerId = existingProject.customerId ?: resolvedCustomerId,
                            siteAddress = cleanAddress.ifBlank { existingProject.siteAddress },
                            updatedAt = now
                        )
                    )
                }
                selectedProjectId
            }
            else -> {
                val matchedProj = projectDao.findProjectByTitle(session.userId, resolvedTitle)
                if (matchedProj != null) {
                    projectDao.updateProject(
                        matchedProj.copy(
                            customerId = matchedProj.customerId ?: resolvedCustomerId,
                            updatedAt = now
                        )
                    )
                    matchedProj.id
                } else {
                    projectDao.insertProject(
                        ProjectEntity(
                            ownerUserId = session.userId,
                            customerId = resolvedCustomerId,
                            title = resolvedTitle,
                            siteAddress = cleanAddress,
                            tradeCategory = draft.tradeType.name,
                            description = draft.scopeSummary,
                            status = "PLANNING",
                            startDateEpoch = projectStartDateEpoch,
                            createdAt = now,
                            updatedAt = now
                        )
                    )
                }
            }
        }

        val metadataObj = JSONObject().apply {
            put("draftingMode", draft.draftingMode.name)
            put("executionMode", draft.executionMode.name)
            put("workCategory", draft.workCategory.name)
            if (draft.clientSuppliedChecklist.isNotEmpty()) {
                val arr = org.json.JSONArray()
                draft.clientSuppliedChecklist.forEach { arr.put(it) }
                put("clientChecklist", arr)
            }
            draft.blockDamageSummary?.let { b ->
                put("netBlocksRequired", b.netBlocksRequired)
                put("foundationBlocks", b.foundationBlocks)
                put("superstructureBlocks", b.superstructureBlocks)
                put("plusDamagesCount", b.plusDamagesCount)
                put("minusDamagesCount", b.minusDamagesCount)
                put("grossRecommendedPurchase", b.grossRecommendedPurchase)
                put("netUsableAfterDamage", b.netUsableAfterDamage)
            }
        }
        val blockJson = if (
            draft.blockDamageSummary != null ||
            draft.clientSuppliedChecklist.isNotEmpty() ||
            draft.draftingMode != com.example.domain.model.QuoteDraftingMode.AUTO ||
            draft.executionMode != com.example.domain.model.QuoteExecutionMode.FULL_SUPPLY_AND_WORK ||
            draft.workCategory != com.example.domain.model.QuoteWorkCategory.CONSTRUCTION
        ) {
            metadataObj.toString()
        } else null

        val quotationEntity = QuotationEntity(
            id = existingQuoteId,
            ownerUserId = session.userId,
            customerId = resolvedCustomerId,
            projectId = resolvedProjectId,
            quoteNumber = quoteNumber,
            quoteUid = existing?.quotation?.quoteUid ?: generatedQuoteUid,
            tradeType = draft.tradeType.name,
            title = resolvedTitle,
            scopeSummary = draft.scopeSummary,
            dimensionSummary = draft.dimensionSummary,
            clientName = cleanName,
            clientPhone = cleanPhone,
            clientAddress = cleanAddress,
            preparedByName = session.fullName,
            businessName = session.businessName,
            businessPhone = session.businessPhone,
            businessAddress = session.businessAddress,
            projectStartDateEpoch = projectStartDateEpoch,
            workerCount = draft.workerCount,
            materialsSubtotal = draft.materialsSubtotal,
            servicesSubtotal = draft.servicesSubtotal,
            damagesPlusTotal = draft.damagesPlusTotal,
            damagesMinusTotal = draft.damagesMinusTotal,
            laborFee = draft.effectiveLaborFee,
            logisticsFee = draft.logisticsFee,
            grandTotal = draft.grandTotal,
            blockSummaryJson = blockJson,
            notes = notes.trim(),
            status = existing?.quotation?.status ?: "DRAFT",
            createdAt = existing?.quotation?.createdAt ?: now,
            updatedAt = now
        )

        val items = draft.lineItems.map { item ->
            QuotationItemEntity(
                quotationId = existingQuoteId,
                category = item.category.name,
                name = item.name,
                specification = item.specification,
                quantity = item.quantity,
                unit = item.unit,
                unitPrice = item.unitPrice,
                totalPrice = item.totalPrice,
                stageOrder = item.stageOrder,
                stageName = item.stageName,
                sellerUserId = item.sellerUserId,
                sellerName = item.sellerName,
                sellerShopNumber = item.sellerShopNumber,
                sellerProductUid = item.sellerProductUid,
                isPriceNegotiable = item.isPriceNegotiable,
                sellerRating = item.sellerRating
            )
        }

        val stages = draft.stages.map { stage ->
            ProjectStageEntity(
                quotationId = existingQuoteId,
                stageOrder = stage.stageOrder,
                stageName = stage.stageName,
                durationDays = stage.durationDays,
                milestonePercent = stage.milestonePercent,
                estimatedCompletionEpoch = stage.estimatedCompletionEpoch
            )
        }

        val savedId = dao.saveFullQuotation(quotationEntity, items, stages)
        if (existingQuoteId == 0L && !reservedOnline) {
            val latestCached = dao.getLocalAccountById(session.userId)
            val updatedUids = (latestCached?.pendingQuoteUidsCsv
                .orEmpty()
                .split(',')
                .map { it.trim() }
                .filter { it.isNotBlank() } + quotationEntity.quoteUid)
                .distinct()
            val windowBounds = effectiveSession.activeLimitWindow(effectiveNow)
            val storedWinStart = latestCached?.quoteWindowStartEpoch ?: effectiveSession.quoteWindowStartEpoch
            val rolledOver = windowBounds.isRecurring && storedWinStart in 1L until windowBounds.windowStartEpoch
            dao.recordOfflineQuoteUsageInWindow(
                userId = session.userId,
                delta = 1,
                updatedPendingCsv = updatedUids.joinToString(","),
                windowStartEpoch = windowBounds.windowStartEpoch,
                resetWindow = if (rolledOver) 1 else 0
            )
        }
        return Result.success(savedId)
    }

    suspend fun updateStatus(quotationId: Long, status: String) {
        dao.updateQuotationStatus(quotationId, status)
    }

    suspend fun updateQuotationNotes(quotationId: Long, notes: String) {
        val current = dao.getQuotationByIdOnce(quotationId)?.quotation ?: return
        dao.updateQuotation(
            current.copy(
                notes = notes.trim(),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateSavedQuoteHeaderAndLogistics(
        quotationId: Long,
        title: String,
        clientName: String,
        clientPhone: String,
        clientAddress: String,
        logisticsFee: Double,
        workerCount: Int,
        startDateEpoch: Long,
        scopeSummary: String? = null,
        dimensionSummary: String? = null,
        updateLinks: Boolean = false,
        newProjectId: Long? = null,
        newCustomerId: Long? = null
    ) {
        val details = dao.getQuotationByIdOnce(quotationId) ?: return
        val q = details.quotation
        val cleanLogistics = logisticsFee.coerceAtLeast(0.0)
        val cleanWorkers = workerCount.coerceAtLeast(1)
        val totals = computeSavedQuotationTotals(
            items = details.items,
            fallbackLaborFee = q.laborFee,
            logisticsFee = cleanLogistics
        )
        val updatedQuote = q.copy(
            projectId = if (updateLinks) newProjectId else q.projectId,
            customerId = if (updateLinks) newCustomerId else q.customerId,
            title = title.trim().ifBlank { q.title },
            scopeSummary = scopeSummary?.trim()?.takeIf { it.isNotBlank() } ?: q.scopeSummary,
            dimensionSummary = dimensionSummary?.trim()?.takeIf { it.isNotBlank() } ?: q.dimensionSummary,
            clientName = clientName.trim().ifBlank { q.clientName },
            clientPhone = clientPhone.trim(),
            clientAddress = clientAddress.trim(),
            logisticsFee = cleanLogistics,
            workerCount = cleanWorkers,
            projectStartDateEpoch = startDateEpoch,
            materialsSubtotal = totals.materialsSubtotal,
            servicesSubtotal = totals.servicesSubtotal,
            damagesPlusTotal = totals.damagesPlusTotal,
            damagesMinusTotal = totals.damagesMinusTotal,
            laborFee = totals.laborFee,
            grandTotal = totals.grandTotal,
            updatedAt = System.currentTimeMillis()
        )
        dao.updateQuotation(updatedQuote)
        if (startDateEpoch != q.projectStartDateEpoch && details.stages.isNotEmpty()) {
            val recalculatedStages = recalculateSavedStageDates(details.stages, startDateEpoch)
            dao.deleteStagesByQuotation(quotationId)
            dao.insertStages(recalculatedStages.map { it.copy(id = 0L, quotationId = quotationId) })
        }
    }

    suspend fun updateSavedStageDuration(
        quotationId: Long,
        stageId: Long,
        newDurationDays: Int
    ) {
        val details = dao.getQuotationByIdOnce(quotationId) ?: return
        val q = details.quotation
        val cleanDays = newDurationDays.coerceIn(1, 365)
        val updatedStages = details.stages.map { st ->
            if (st.id == stageId) st.copy(durationDays = cleanDays) else st
        }
        val recalculated = recalculateSavedStageDates(updatedStages, q.projectStartDateEpoch)
        dao.deleteStagesByQuotation(quotationId)
        dao.insertStages(recalculated.map { it.copy(id = 0L, quotationId = quotationId) })
        dao.updateQuotation(q.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun updateSavedStageDetails(
        quotationId: Long,
        stageId: Long,
        newStageName: String,
        newDurationDays: Int,
        newMilestonePercent: Int
    ) {
        val details = dao.getQuotationByIdOnce(quotationId) ?: return
        val q = details.quotation
        val targetStage = details.stages.find { it.id == stageId } ?: return
        val cleanName = newStageName.trim().ifBlank { targetStage.stageName }
        val cleanDays = newDurationDays.coerceIn(1, 365)
        val cleanMilestone = newMilestonePercent.coerceIn(0, 100)
        val updatedStages = details.stages.map { st ->
            if (st.id == stageId) {
                st.copy(
                    stageName = cleanName,
                    durationDays = cleanDays,
                    milestonePercent = cleanMilestone
                )
            } else st
        }
        val recalculated = recalculateSavedStageDates(updatedStages, q.projectStartDateEpoch)
        dao.deleteStagesByQuotation(quotationId)
        dao.insertStages(recalculated.map { it.copy(id = 0L, quotationId = quotationId) })
        if (cleanName != targetStage.stageName) {
            details.items
                .filter { it.stageOrder == targetStage.stageOrder }
                .forEach { item ->
                    dao.updateItem(item.copy(stageName = cleanName))
                }
        }
        dao.updateQuotation(q.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun updateSavedLineItem(
        quotationId: Long,
        itemId: Long,
        newQuantity: Double,
        newUnitPrice: Double,
        newName: String? = null,
        newSpecification: String? = null,
        newUnit: String? = null,
        newCategory: com.example.domain.model.LineItemCategory? = null,
        newStageOrder: Int? = null,
        newStageName: String? = null
    ) {
        val details = dao.getQuotationByIdOnce(quotationId) ?: return
        val target = details.items.find { it.id == itemId } ?: return
        val wasLabor = target.category == com.example.domain.model.LineItemCategory.LABOR.name
        val cleanQty = newQuantity.coerceAtLeast(0.0)
        val cleanRate = newUnitPrice.coerceAtLeast(0.0)
        val updatedItem = target.copy(
            category = newCategory?.name ?: target.category,
            name = newName?.trim()?.takeIf { it.isNotBlank() } ?: target.name,
            specification = newSpecification?.trim() ?: target.specification,
            unit = newUnit?.trim()?.takeIf { it.isNotBlank() } ?: target.unit,
            quantity = cleanQty,
            unitPrice = cleanRate,
            totalPrice = cleanQty * cleanRate,
            stageOrder = newStageOrder ?: target.stageOrder,
            stageName = newStageName?.trim()?.takeIf { it.isNotBlank() } ?: target.stageName
        )
        dao.updateItem(updatedItem)

        val updatedItems = details.items.map { if (it.id == itemId) updatedItem else it }
        val zeroLabor = wasLabor && updatedItems.none { it.category == com.example.domain.model.LineItemCategory.LABOR.name }
        recomputeAndSaveTotals(details.quotation, updatedItems, zeroLaborWhenNoLaborItems = zeroLabor)
    }

    suspend fun addSavedLineItem(
        quotationId: Long,
        category: com.example.domain.model.LineItemCategory,
        name: String,
        specification: String,
        quantity: Double,
        unit: String,
        unitPrice: Double,
        stageOrder: Int,
        stageName: String,
        sellerUserId: String? = null,
        sellerName: String? = null,
        sellerShopNumber: String? = null,
        sellerProductUid: String? = null,
        isPriceNegotiable: Boolean? = null,
        sellerRating: Double? = null
    ) {
        val details = dao.getQuotationByIdOnce(quotationId) ?: return
        val cleanName = name.trim()
        if (cleanName.isBlank()) return
        val cleanQty = quantity.coerceAtLeast(0.0)
        val cleanRate = unitPrice.coerceAtLeast(0.0)
        val newItem = QuotationItemEntity(
            quotationId = quotationId,
            category = category.name,
            name = cleanName,
            specification = specification.trim(),
            quantity = cleanQty,
            unit = unit.trim().ifBlank { "unit" },
            unitPrice = cleanRate,
            totalPrice = cleanQty * cleanRate,
            stageOrder = stageOrder,
            stageName = stageName.trim().ifBlank {
                if (stageOrder == 0) "Optional Site & Engineering Services" else "Stage $stageOrder"
            },
            sellerUserId = sellerUserId,
            sellerName = sellerName,
            sellerShopNumber = sellerShopNumber,
            sellerProductUid = sellerProductUid,
            isPriceNegotiable = isPriceNegotiable,
            sellerRating = sellerRating
        )
        val insertedId = dao.insertItem(newItem)
        val updatedItems = details.items + newItem.copy(id = insertedId)
        recomputeAndSaveTotals(details.quotation, updatedItems)
    }

    suspend fun deleteSavedLineItem(quotationId: Long, itemId: Long) {
        val details = dao.getQuotationByIdOnce(quotationId) ?: return
        val target = details.items.find { it.id == itemId } ?: return
        val wasLabor = target.category == com.example.domain.model.LineItemCategory.LABOR.name
        dao.deleteItemById(itemId)
        val remaining = details.items.filterNot { it.id == itemId }
        val zeroLabor = wasLabor && remaining.none { it.category == com.example.domain.model.LineItemCategory.LABOR.name }
        recomputeAndSaveTotals(details.quotation, remaining, zeroLaborWhenNoLaborItems = zeroLabor)
    }

    private suspend fun recomputeAndSaveTotals(
        quotation: QuotationEntity,
        items: List<QuotationItemEntity>,
        zeroLaborWhenNoLaborItems: Boolean = false
    ) {
        val totals = computeSavedQuotationTotals(
            items = items,
            fallbackLaborFee = quotation.laborFee,
            logisticsFee = quotation.logisticsFee,
            zeroLaborWhenNoLaborItems = zeroLaborWhenNoLaborItems
        )
        dao.updateQuotation(
            quotation.copy(
                materialsSubtotal = totals.materialsSubtotal,
                servicesSubtotal = totals.servicesSubtotal,
                damagesPlusTotal = totals.damagesPlusTotal,
                damagesMinusTotal = totals.damagesMinusTotal,
                laborFee = totals.laborFee,
                grandTotal = totals.grandTotal,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteQuotation(quotationId: Long) {
        dao.deleteQuotationById(quotationId)
    }

    companion object {
        fun computeSavedQuotationTotals(
            items: List<QuotationItemEntity>,
            fallbackLaborFee: Double,
            logisticsFee: Double,
            zeroLaborWhenNoLaborItems: Boolean = false
        ): SavedQuotationTotals {
            val matSub = items
                .filter { it.category == com.example.domain.model.LineItemCategory.MATERIAL.name }
                .sumOf { it.totalPrice }
            val svcSub = items
                .filter { it.category == com.example.domain.model.LineItemCategory.SERVICE.name }
                .sumOf { it.totalPrice }
            val dmgPlus = items
                .filter { it.category == com.example.domain.model.LineItemCategory.DAMAGES_PLUS.name }
                .sumOf { it.totalPrice }
            val dmgMinus = items
                .filter { it.category == com.example.domain.model.LineItemCategory.DAMAGES_MINUS.name }
                .sumOf { it.totalPrice }
            val laborItems = items.filter { it.category == com.example.domain.model.LineItemCategory.LABOR.name }
            val resolvedLaborFee = when {
                laborItems.isNotEmpty() -> laborItems.sumOf { it.totalPrice }
                zeroLaborWhenNoLaborItems -> 0.0
                else -> fallbackLaborFee
            }
            val grand = (matSub + svcSub + (dmgPlus - dmgMinus) + resolvedLaborFee + logisticsFee).coerceAtLeast(0.0)
            return SavedQuotationTotals(
                materialsSubtotal = matSub,
                servicesSubtotal = svcSub,
                damagesPlusTotal = dmgPlus,
                damagesMinusTotal = dmgMinus,
                laborFee = resolvedLaborFee,
                grandTotal = grand
            )
        }

        fun recalculateSavedStageDates(
            stages: List<ProjectStageEntity>,
            startDateEpoch: Long
        ): List<ProjectStageEntity> {
            var cumulativeDays = 0
            return stages.sortedBy { it.stageOrder }.map { stage ->
                val d = stage.durationDays.coerceAtLeast(1)
                cumulativeDays += d
                stage.copy(
                    durationDays = d,
                    estimatedCompletionEpoch = startDateEpoch + java.util.concurrent.TimeUnit.DAYS.toMillis(cumulativeDays.toLong())
                )
            }
        }

        private val classificationMoshi = com.squareup.moshi.Moshi.Builder().build()
        private val classificationMapAdapter = classificationMoshi.adapter<Map<String, Any?>>(
            com.squareup.moshi.Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
        )

        fun parseQuoteClassification(
            blockSummaryJson: String?,
            materialsSubtotal: Double
        ): Pair<com.example.domain.model.QuoteExecutionMode, com.example.domain.model.QuoteWorkCategory> {
            var rawMode: String? = null
            var rawCategory: String? = null
            if (!blockSummaryJson.isNullOrBlank()) {
                try {
                    val map = classificationMapAdapter.fromJson(blockSummaryJson)
                    rawMode = (map?.get("executionMode") as? String)?.takeIf { it.isNotBlank() }
                    rawCategory = (map?.get("workCategory") as? String)?.takeIf { it.isNotBlank() }
                } catch (_: Exception) {
                }
            }
            val normalizedCategory = when (rawCategory?.uppercase(Locale.US)) {
                "MAINTENANCE" -> com.example.domain.model.QuoteWorkCategory.MAINTENANCE
                "CONSTRUCTION" -> com.example.domain.model.QuoteWorkCategory.CONSTRUCTION
                else -> if (rawMode.equals("MAINTENANCE", ignoreCase = true)) {
                    com.example.domain.model.QuoteWorkCategory.MAINTENANCE
                } else {
                    com.example.domain.model.QuoteWorkCategory.CONSTRUCTION
                }
            }
            val normalizedMode = when (rawMode?.uppercase(Locale.US)) {
                "LABOR_ONLY" -> com.example.domain.model.QuoteExecutionMode.LABOR_ONLY
                "MATERIALS_ONLY" -> com.example.domain.model.QuoteExecutionMode.MATERIALS_ONLY
                "FULL_SUPPLY_AND_WORK" -> com.example.domain.model.QuoteExecutionMode.FULL_SUPPLY_AND_WORK
                "MAINTENANCE" -> if (materialsSubtotal > 0.0) {
                    com.example.domain.model.QuoteExecutionMode.FULL_SUPPLY_AND_WORK
                } else {
                    com.example.domain.model.QuoteExecutionMode.LABOR_ONLY
                }
                else -> com.example.domain.model.QuoteExecutionMode.FULL_SUPPLY_AND_WORK
            }
            return normalizedMode to normalizedCategory
        }

        fun parseDraftingMode(blockSummaryJson: String?): com.example.domain.model.QuoteDraftingMode {
            if (blockSummaryJson.isNullOrBlank()) return com.example.domain.model.QuoteDraftingMode.AUTO
            return try {
                val map = classificationMapAdapter.fromJson(blockSummaryJson)
                val raw = (map?.get("draftingMode") as? String)?.uppercase(Locale.US)
                if (raw == com.example.domain.model.QuoteDraftingMode.MANUAL.name) {
                    com.example.domain.model.QuoteDraftingMode.MANUAL
                } else {
                    com.example.domain.model.QuoteDraftingMode.AUTO
                }
            } catch (_: Exception) {
                com.example.domain.model.QuoteDraftingMode.AUTO
            }
        }
    }

    fun parseBlockSummary(json: String?): BlockDamageSummary? {
        if (json.isNullOrBlank()) return null
        return try {
            val obj = JSONObject(json)
            if (!obj.has("netBlocksRequired")) return null
            BlockDamageSummary(
                netBlocksRequired = obj.getInt("netBlocksRequired"),
                foundationBlocks = obj.getInt("foundationBlocks"),
                superstructureBlocks = obj.getInt("superstructureBlocks"),
                plusDamagesCount = obj.getInt("plusDamagesCount"),
                minusDamagesCount = obj.getInt("minusDamagesCount"),
                grossRecommendedPurchase = obj.getInt("grossRecommendedPurchase"),
                netUsableAfterDamage = obj.getInt("netUsableAfterDamage")
            )
        } catch (_: Exception) {
            null
        }
    }

    fun parseClientChecklist(json: String?): List<String> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val obj = JSONObject(json)
            val arr = obj.optJSONArray("clientChecklist") ?: return emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val item = arr.optString(i)
                    if (item.isNotBlank()) add(item)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun generateQuoteNumber(tradeShort: String): String {
        val prefix = tradeShort.take(3).uppercase(Locale.US)
        val dateStr = SimpleDateFormat("yyMMdd-HHmm", Locale.US).format(Date())
        return "QR-$prefix-$dateStr"
    }
}
