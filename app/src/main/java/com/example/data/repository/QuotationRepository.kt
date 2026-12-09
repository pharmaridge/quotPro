// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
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

class QuotationRepository(
    private val dao: QuotationDao,
    private val customerDao: CustomerProfileDao,
    private val projectDao: ProjectDao,
    private val artisanServiceDao: ArtisanServiceDao,
    private val authRepository: AuthRepository? = null
) {

    fun observeQuotationsForUser(userId: String): Flow<List<QuotationWithDetails>> {
        return dao.observeQuotationsForUser(userId)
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

        if (existingQuoteId == 0L) {
            val evaluatedClock = authRepository?.evaluateDeviceClock()
            val effectiveNow = evaluatedClock?.authoritativeNowEpoch ?: authoritativeNowEpoch
            val effectiveTampered = clockTampered || (evaluatedClock?.clockTampered == true)

            val effectiveSession = session.copy(
                isActive = cachedAccount?.isActive ?: session.isActive,
                subscriptionEndEpoch = cachedAccount?.subscriptionEndEpoch ?: session.subscriptionEndEpoch,
                maxQuotes = cachedAccount?.maxQuotes ?: session.maxQuotes,
                quotesUsed = maxOf(session.quotesUsed, cachedAccount?.quotesUsed ?: 0),
                maxDevices = cachedAccount?.maxDevices ?: session.maxDevices,
                activeDevicesCount = cachedAccount?.activeDevicesCount ?: session.activeDevicesCount,
                allowedVerticals = cachedAccount?.allowedVerticals?.let { parseAllowedVerticalsCsv(it) } ?: session.allowedVerticals
            )
            when (effectiveSession.blockReason(effectiveNow, effectiveTampered)) {
                SubscriptionBlockReason.SUSPENDED -> {
                    return Result.failure(
                        IllegalStateException("Your account is suspended. Contact Quote Ridge Admin to restore access.")
                    )
                }
                SubscriptionBlockReason.CLOCK_TAMPERED -> {
                    return Result.failure(
                        IllegalStateException("Device clock rollback detected. Turn on Automatic Date & Time and refresh your account.")
                    )
                }
                SubscriptionBlockReason.DAYS_EXPIRED -> {
                    return Result.failure(
                        IllegalStateException("Your subscription days have expired. Ask the Admin to re-subscribe your account.")
                    )
                }
                SubscriptionBlockReason.QUOTA_REACHED -> {
                    return Result.failure(
                        IllegalStateException("Subscription limit of ${effectiveSession.maxQuotes} quotation(s) reached. Ask the Admin to re-subscribe your account.")
                    )
                }
                SubscriptionBlockReason.NONE -> Unit
            }
            if (!effectiveSession.supportsTrade(draft.tradeType)) {
                return Result.failure(
                    IllegalStateException("${draft.tradeType.shortTitle} is not enabled on your subscription plan.")
                )
            }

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
                        val offlineLimit = effectiveSession.offlineBufferLimit(currentPending)
                        if (effectiveSession.maxQuotes >= 0 && currentPending >= offlineLimit) {
                            val serverRemainingAtSync = (effectiveSession.remainingQuotes() + currentPending)
                                .coerceAtMost(effectiveSession.maxQuotes)
                            val msg = if (effectiveSession.activeDevicesCount > 1) {
                                "Offline multi-device quota guard: ${effectiveSession.activeDevicesCount} devices share $serverRemainingAtSync remaining quote(s). Connect to the internet to verify quota before creating this quote."
                            } else {
                                "Subscription limit reached (${effectiveSession.maxQuotes} quotes). Connect online and contact Admin to re-subscribe."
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
                    projectDao.updateProject(matchedProj.copy(updatedAt = now))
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
            put("executionMode", draft.executionMode.name)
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
        val blockJson = if (draft.blockDamageSummary != null || draft.clientSuppliedChecklist.isNotEmpty() || draft.executionMode != com.example.domain.model.QuoteExecutionMode.FULL_SUPPLY_AND_WORK) {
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
                stageName = item.stageName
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
            dao.recordOfflineQuoteUsage(
                userId = session.userId,
                delta = 1,
                updatedPendingCsv = updatedUids.joinToString(",")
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

    suspend fun updateSavedLineItem(
        quotationId: Long,
        itemId: Long,
        newQuantity: Double,
        newUnitPrice: Double
    ) {
        val details = dao.getQuotationByIdOnce(quotationId) ?: return
        val target = details.items.find { it.id == itemId } ?: return
        val cleanQty = newQuantity.coerceAtLeast(0.0)
        val cleanRate = newUnitPrice.coerceAtLeast(0.0)
        val updatedItem = target.copy(
            quantity = cleanQty,
            unitPrice = cleanRate,
            totalPrice = cleanQty * cleanRate
        )
        dao.updateItem(updatedItem)

        val updatedItems = details.items.map { if (it.id == itemId) updatedItem else it }
        val matSub = updatedItems.filter { it.category == com.example.domain.model.LineItemCategory.MATERIAL.name }.sumOf { it.totalPrice }
        val svcSub = updatedItems.filter { it.category == com.example.domain.model.LineItemCategory.SERVICE.name }.sumOf { it.totalPrice }
        val dmgPlus = updatedItems.filter { it.category == com.example.domain.model.LineItemCategory.DAMAGES_PLUS.name }.sumOf { it.totalPrice }
        val dmgMinus = updatedItems.filter { it.category == com.example.domain.model.LineItemCategory.DAMAGES_MINUS.name }.sumOf { it.totalPrice }
        val laborItems = updatedItems.filter { it.category == com.example.domain.model.LineItemCategory.LABOR.name }
        val q = details.quotation
        val resolvedLaborFee = if (laborItems.isNotEmpty()) laborItems.sumOf { it.totalPrice } else q.laborFee
        val grand = (matSub + svcSub + (dmgPlus - dmgMinus) + resolvedLaborFee + q.logisticsFee).coerceAtLeast(0.0)
        dao.updateQuotation(
            q.copy(
                materialsSubtotal = matSub,
                servicesSubtotal = svcSub,
                damagesPlusTotal = dmgPlus,
                damagesMinusTotal = dmgMinus,
                laborFee = resolvedLaborFee,
                grandTotal = grand,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteQuotation(quotationId: Long) {
        dao.deleteQuotationById(quotationId)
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
