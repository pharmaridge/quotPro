package com.example.data.repository

import com.example.data.local.AppDatabase
import com.example.data.local.CustomerProfileDao
import com.example.data.local.CustomerProfileEntity
import com.example.data.local.CustomerWithQuotations
import com.example.data.local.MaterialRateEntity
import com.example.data.local.ProjectStageEntity
import com.example.data.local.QuotationDao
import com.example.data.local.QuotationEntity
import com.example.data.local.QuotationItemEntity
import com.example.data.local.QuotationWithDetails
import com.example.data.local.UserSession
import com.example.domain.model.BlockDamageSummary
import com.example.domain.model.CalculatedQuoteDraft
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class QuotationRepository(
    private val dao: QuotationDao,
    private val customerDao: CustomerProfileDao
) {

    fun observeQuotationsForUser(userId: String): Flow<List<QuotationWithDetails>> {
        return dao.observeQuotationsForUser(userId)
    }

    fun observeQuotationById(quotationId: Long): Flow<QuotationWithDetails?> {
        return dao.observeQuotationById(quotationId)
    }

    fun observeCustomersForUser(userId: String): Flow<List<CustomerProfileEntity>> {
        return customerDao.observeCustomersForUser(userId)
    }

    fun observeCustomersWithQuotations(userId: String): Flow<List<CustomerWithQuotations>> {
        return customerDao.observeCustomersWithQuotations(userId)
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

    fun observeAllMarketRates(): Flow<List<MaterialRateEntity>> {
        return dao.observeAllRates()
    }

    fun observeMarketRatesMap(): Flow<Map<String, Double>> {
        return dao.observeAllRates().map { list ->
            list.associate { it.rateKey to it.unitPriceNgn }
        }
    }

    suspend fun ensureRatesSeeded() {
        AppDatabase.ensureSeededRates(dao)
    }

    suspend fun updateMarketRate(rate: MaterialRateEntity) {
        dao.upsertRate(rate.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun saveQuoteFromDraft(
        session: UserSession,
        title: String,
        clientName: String,
        clientPhone: String,
        clientAddress: String,
        selectedCustomerId: Long? = null,
        projectStartDateEpoch: Long,
        notes: String,
        draft: CalculatedQuoteDraft,
        existingQuoteId: Long = 0L
    ): Long {
        val existing = if (existingQuoteId > 0L) dao.getQuotationByIdOnce(existingQuoteId) else null
        val quoteNumber = existing?.quotation?.quoteNumber ?: generateQuoteNumber(draft.tradeType.shortTitle)
        val cleanName = clientName.trim()
        val cleanPhone = clientPhone.trim()
        val cleanAddress = clientAddress.trim()
        val now = System.currentTimeMillis()

        // Ensure a normalized CustomerProfileEntity exists and link it to this quotation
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

        val blockJson = draft.blockDamageSummary?.let { b ->
            JSONObject().apply {
                put("netBlocksRequired", b.netBlocksRequired)
                put("foundationBlocks", b.foundationBlocks)
                put("superstructureBlocks", b.superstructureBlocks)
                put("plusDamagesCount", b.plusDamagesCount)
                put("minusDamagesCount", b.minusDamagesCount)
                put("grossRecommendedPurchase", b.grossRecommendedPurchase)
                put("netUsableAfterDamage", b.netUsableAfterDamage)
            }.toString()
        }

        val quotationEntity = QuotationEntity(
            id = existingQuoteId,
            ownerUserId = session.userId,
            customerId = resolvedCustomerId,
            quoteNumber = quoteNumber,
            tradeType = draft.tradeType.name,
            title = title.ifBlank { "${draft.tradeType.shortTitle} Estimate for $cleanName" },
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
            damagesPlusTotal = draft.damagesPlusTotal,
            damagesMinusTotal = draft.damagesMinusTotal,
            laborFee = draft.laborFee,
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
                totalPrice = item.totalPrice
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

        return dao.saveFullQuotation(quotationEntity, items, stages)
    }

    suspend fun updateStatus(quotationId: Long, status: String) {
        dao.updateQuotationStatus(quotationId, status)
    }

    suspend fun deleteQuotation(quotationId: Long) {
        dao.deleteQuotationById(quotationId)
    }

    fun parseBlockSummary(json: String?): BlockDamageSummary? {
        if (json.isNullOrBlank()) return null
        return try {
            val obj = JSONObject(json)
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

    private fun generateQuoteNumber(tradeShort: String): String {
        val prefix = tradeShort.take(3).uppercase(Locale.US)
        val dateStr = SimpleDateFormat("yyMMdd-HHmm", Locale.US).format(Date())
        return "NQ-$prefix-$dateStr"
    }
}
