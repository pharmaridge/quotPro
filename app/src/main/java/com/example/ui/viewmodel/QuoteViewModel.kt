// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.ArtisanServiceEntity
import com.example.data.local.CustomerProfileEntity
import com.example.data.local.CustomerWithQuotations
import com.example.data.local.MaterialRateEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.ProjectWithQuotations
import com.example.data.local.QuotationWithDetails
import com.example.data.local.UserSession
import com.example.data.repository.QuotationRepository
import com.example.domain.calculator.QuotationCalculator
import com.example.domain.model.*
import com.example.pdf.QuotationPdfPrintService
import com.example.util.Formatters
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.TimeUnit

data class SelectedArtisanService(
    val serviceId: Long,
    val name: String,
    val description: String,
    val unitLabel: String,
    val unitPrice: Double,
    val quantity: Double = 1.0
)

data class QuoteBuilderState(
    val selectedTrade: TradeType = TradeType.ALUMINUM,
    val executionMode: QuoteExecutionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
    val practitionerTier: PractitionerTier = PractitionerTier.MASTER_FOREMAN,
    val includeMinorConsumablesInLaborOnly: Boolean = false,
    val selectedCustomerId: Long? = null,
    val selectedProjectId: Long? = null,
    val title: String = "",
    val clientName: String = "",
    val clientPhone: String = "",
    val clientAddress: String = "",
    val projectStartDateEpoch: Long = System.currentTimeMillis(),
    val workerCount: Int = TradeType.ALUMINUM.defaultWorkers,
    val customLaborFee: Double? = null,
    val logisticsFee: Double = 25000.0,
    val notes: String = "",
    val aluminumConfig: AluminumConfig = AluminumConfig(),
    val weldingConfig: WeldingConfig = WeldingConfig(),
    val blockworkConfig: BlockworkConfig = BlockworkConfig(),
    val roofingWoodConfig: RoofingWoodConfig = RoofingWoodConfig(),
    val electricalConfig: ElectricalConfig = ElectricalConfig(),
    val plumbingConfig: PlumbingConfig = PlumbingConfig(),
    val solarConfig: SolarConfig = SolarConfig(),
    val tilingConfig: TilingConfig = TilingConfig(),
    val popConfig: PopConfig = PopConfig(),
    val maintenanceConfig: MaintenanceConfig = MaintenanceConfig(
        selectedTaskIds = MaintenanceCatalog.defaultSelectedIds(TradeType.ALUMINUM)
    ),
    val selectedServices: List<SelectedArtisanService> = emptyList(),
    val lineItemOverrides: Map<String, Pair<Double, Double>> = emptyMap(),
    val stageDurationOverrides: Map<Int, Int> = emptyMap(),
    val duplicatedDraftBase: CalculatedQuoteDraft? = null,
    val editableDraft: CalculatedQuoteDraft? = null,
    val isSaving: Boolean = false,
    val savedQuoteId: Long? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class QuoteViewModel(private val repository: QuotationRepository) : ViewModel() {

    private val activeUserId = MutableStateFlow("")

    val quotations: StateFlow<List<QuotationWithDetails>> = activeUserId
        .flatMapLatest { uid ->
            if (uid.isBlank()) flowOf(emptyList()) else repository.observeQuotationsForUser(uid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val projects: StateFlow<List<ProjectWithQuotations>> = activeUserId
        .flatMapLatest { uid ->
            if (uid.isBlank()) flowOf(emptyList()) else repository.observeProjectsForUser(uid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customers: StateFlow<List<CustomerProfileEntity>> = activeUserId
        .flatMapLatest { uid ->
            if (uid.isBlank()) flowOf(emptyList()) else repository.observeCustomersForUser(uid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customersWithQuotations: StateFlow<List<CustomerWithQuotations>> = activeUserId
        .flatMapLatest { uid ->
            if (uid.isBlank()) flowOf(emptyList()) else repository.observeCustomersWithQuotations(uid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val marketRates: StateFlow<List<MaterialRateEntity>> = activeUserId
        .flatMapLatest { uid ->
            if (uid.isBlank()) repository.observeAllMarketRates() else repository.observeMarketRatesForUser(uid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val artisanServices: StateFlow<List<ArtisanServiceEntity>> = activeUserId
        .flatMapLatest { uid ->
            repository.observeArtisanServicesForUser(uid.ifBlank { "SYSTEM" })
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val ratesMapFlow: StateFlow<Map<String, Double>> = activeUserId
        .flatMapLatest { uid ->
            if (uid.isBlank()) {
                repository.observeMarketRatesMap()
            } else {
                repository.observeMarketRatesForUser(uid).map { list ->
                    list.associate { it.rateKey to it.effectiveUnitPriceNgn() }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private val rateBatchSpecsFlow: StateFlow<Map<String, Pair<Double, Double>>> = activeUserId
        .flatMapLatest { uid ->
            if (uid.isBlank()) {
                repository.observeMarketRatesBatchSpecs()
            } else {
                repository.observeMarketRatesBatchSpecs(uid)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private val selectedQuoteId = MutableStateFlow<Long?>(null)

    private val _builderState = MutableStateFlow(QuoteBuilderState())
    val builderState: StateFlow<QuoteBuilderState> = _builderState.asStateFlow()

    private val _selectedQuote = MutableStateFlow<QuotationWithDetails?>(null)
    val selectedQuote: StateFlow<QuotationWithDetails?> = _selectedQuote.asStateFlow()

    private val _generatedPdf = MutableStateFlow<File?>(null)
    val generatedPdf: StateFlow<File?> = _generatedPdf.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureCatalogSeeded()
            recalculateDraft()
        }
        viewModelScope.launch {
            combine(ratesMapFlow, rateBatchSpecsFlow) { _, _ -> Unit }.collect {
                recalculateDraft()
            }
        }
        viewModelScope.launch {
            selectedQuoteId
                .filterNotNull()
                .flatMapLatest { id -> repository.observeQuotationById(id) }
                .collect { details -> _selectedQuote.value = details }
        }
    }

    fun setActiveUser(userId: String) {
        if (activeUserId.value != userId) {
            activeUserId.value = userId
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun clearSavedFlag() {
        _builderState.update { it.copy(savedQuoteId = null) }
    }

    fun defaultLogisticsFor(tradeType: TradeType, mode: QuoteExecutionMode): Double {
        if (mode == QuoteExecutionMode.MAINTENANCE) return 15000.0
        val base = when (tradeType) {
            TradeType.ALUMINUM -> 25000.0
            TradeType.WELDING -> 30000.0
            TradeType.BLOCKWORK -> 45000.0
            TradeType.ROOFING_WOOD -> 35000.0
            TradeType.ELECTRICAL -> 20000.0
            TradeType.PLUMBING -> 25000.0
            TradeType.SOLAR -> 25000.0
            TradeType.TILING -> 30000.0
            TradeType.POP -> 25000.0
        }
        return if (mode == QuoteExecutionMode.LABOR_ONLY) (base * 0.6).coerceAtLeast(15000.0) else base
    }

    fun startNewQuote(
        tradeType: TradeType,
        project: ProjectEntity? = null,
        mode: QuoteExecutionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK
    ) {
        val defaultLogistics = defaultLogisticsFor(tradeType, mode)
        _builderState.value = QuoteBuilderState(
            selectedTrade = tradeType,
            executionMode = mode,
            selectedProjectId = project?.id,
            selectedCustomerId = project?.customerId,
            title = project?.title.orEmpty(),
            clientAddress = project?.siteAddress.orEmpty(),
            projectStartDateEpoch = project?.startDateEpoch ?: System.currentTimeMillis(),
            workerCount = if (mode == QuoteExecutionMode.MAINTENANCE) 2 else tradeType.defaultWorkers,
            logisticsFee = defaultLogistics,
            maintenanceConfig = MaintenanceConfig(
                selectedTaskIds = MaintenanceCatalog.defaultSelectedIds(tradeType)
            )
        )
        recalculateDraft()
    }

    fun updateBuilder(transform: (QuoteBuilderState) -> QuoteBuilderState) {
        val prev = _builderState.value
        val next = transform(prev)
        val tradeChanged = prev.selectedTrade != next.selectedTrade
        val modeChanged = prev.executionMode != next.executionMode
        val cleaned = when {
            tradeChanged -> next.copy(
                lineItemOverrides = emptyMap(),
                stageDurationOverrides = emptyMap(),
                duplicatedDraftBase = null,
                customLaborFee = null,
                workerCount = if (next.workerCount == prev.workerCount) {
                    if (next.executionMode == QuoteExecutionMode.MAINTENANCE) 2 else next.selectedTrade.defaultWorkers
                } else {
                    next.workerCount
                },
                logisticsFee = defaultLogisticsFor(next.selectedTrade, next.executionMode),
                maintenanceConfig = next.maintenanceConfig.copy(
                    selectedTaskIds = MaintenanceCatalog.defaultSelectedIds(next.selectedTrade)
                )
            )
            modeChanged -> next.copy(
                lineItemOverrides = emptyMap(),
                stageDurationOverrides = emptyMap(),
                duplicatedDraftBase = null,
                customLaborFee = null,
                logisticsFee = defaultLogisticsFor(next.selectedTrade, next.executionMode),
                workerCount = if (next.executionMode == QuoteExecutionMode.MAINTENANCE) 2 else next.selectedTrade.defaultWorkers,
                maintenanceConfig = if (next.maintenanceConfig.selectedTaskIds.isEmpty()) {
                    next.maintenanceConfig.copy(
                        selectedTaskIds = MaintenanceCatalog.defaultSelectedIds(next.selectedTrade)
                    )
                } else next.maintenanceConfig
            )
            else -> next
        }
        _builderState.value = cleaned
        val calcInputsChanged = tradeChanged ||
            modeChanged ||
            prev.practitionerTier != cleaned.practitionerTier ||
            prev.includeMinorConsumablesInLaborOnly != cleaned.includeMinorConsumablesInLaborOnly ||
            prev.projectStartDateEpoch != cleaned.projectStartDateEpoch ||
            prev.workerCount != cleaned.workerCount ||
            prev.customLaborFee != cleaned.customLaborFee ||
            prev.logisticsFee != cleaned.logisticsFee ||
            prev.aluminumConfig != cleaned.aluminumConfig ||
            prev.weldingConfig != cleaned.weldingConfig ||
            prev.blockworkConfig != cleaned.blockworkConfig ||
            prev.roofingWoodConfig != cleaned.roofingWoodConfig ||
            prev.electricalConfig != cleaned.electricalConfig ||
            prev.plumbingConfig != cleaned.plumbingConfig ||
            prev.solarConfig != cleaned.solarConfig ||
            prev.tilingConfig != cleaned.tilingConfig ||
            prev.popConfig != cleaned.popConfig ||
            prev.maintenanceConfig != cleaned.maintenanceConfig ||
            prev.selectedServices != cleaned.selectedServices
        if (calcInputsChanged) {
            recalculateDraft()
        }
    }

    fun selectSavedCustomer(customer: CustomerProfileEntity) {
        _builderState.update {
            it.copy(
                selectedCustomerId = customer.id,
                clientName = customer.fullName,
                clientPhone = customer.phone,
                clientAddress = customer.siteAddress
            )
        }
    }

    fun selectSavedProject(project: ProjectWithQuotations?) {
        if (project == null) {
            updateBuilder { it.copy(selectedProjectId = null) }
            return
        }
        val p = project.project
        val customer = project.customerProfile
        val trade = TradeType.entries.find { it.name == p.tradeCategory } ?: _builderState.value.selectedTrade
        updateBuilder {
            it.copy(
                selectedProjectId = p.id,
                selectedTrade = trade,
                title = p.title,
                clientAddress = p.siteAddress.ifBlank { it.clientAddress },
                selectedCustomerId = customer?.id ?: p.customerId ?: it.selectedCustomerId,
                clientName = customer?.fullName ?: it.clientName,
                clientPhone = customer?.phone ?: it.clientPhone,
                projectStartDateEpoch = p.startDateEpoch
            )
        }
    }

    fun toggleArtisanService(service: ArtisanServiceEntity) {
        _builderState.update { state ->
            val exists = state.selectedServices.any { it.serviceId == service.id }
            val updated = if (exists) {
                state.selectedServices.filterNot { it.serviceId == service.id }
            } else {
                val formattedUnit = if (service.unitQuantity > 1.0) {
                    "${Formatters.formatQty(service.unitQuantity)}-${service.unitLabel} lot"
                } else {
                    service.unitLabel
                }
                state.selectedServices + SelectedArtisanService(
                    serviceId = service.id,
                    name = service.name,
                    description = service.description,
                    unitLabel = formattedUnit,
                    unitPrice = service.unitPriceNgn,
                    quantity = 1.0
                )
            }
            state.copy(selectedServices = updated)
        }
        recalculateDraft()
    }

    fun updateServiceQuantity(serviceId: Long, quantity: Double) {
        _builderState.update { state ->
            val updated = state.selectedServices.map {
                if (it.serviceId == serviceId) it.copy(quantity = quantity.coerceAtLeast(0.5)) else it
            }
            state.copy(selectedServices = updated)
        }
        recalculateDraft()
    }

    fun updateLineItemOverride(itemId: String, newQty: Double, newUnitPrice: Double) {
        _builderState.update { state ->
            val currentDraft = state.editableDraft ?: return@update state
            val cleanQty = newQty.coerceAtLeast(0.0)
            val cleanRate = newUnitPrice.coerceAtLeast(0.0)
            var overrideKey: String? = null
            val updatedItems = currentDraft.lineItems.map { item ->
                if (item.id == itemId) {
                    overrideKey = itemOverrideKey(item)
                    item.copy(quantity = cleanQty, unitPrice = cleanRate)
                } else item
            }
            val updatedOverrides = overrideKey?.let { key ->
                state.lineItemOverrides + (key to (cleanQty to cleanRate))
            } ?: state.lineItemOverrides
            state.copy(
                lineItemOverrides = updatedOverrides,
                editableDraft = currentDraft.copy(lineItems = updatedItems)
            )
        }
    }

    fun updateStageDuration(stageId: String, newDays: Int) {
        _builderState.update { state ->
            val currentDraft = state.editableDraft ?: return@update state
            val cleanDays = newDays.coerceIn(1, 180)
            var overrideOrder: Int? = null
            var cumulativeDays = 0
            val updatedStages = currentDraft.stages.map { stage ->
                val days = if (stage.id == stageId) {
                    overrideOrder = stage.stageOrder
                    cleanDays
                } else stage.durationDays
                cumulativeDays += days
                stage.copy(
                    durationDays = days,
                    estimatedCompletionEpoch = state.projectStartDateEpoch + TimeUnit.DAYS.toMillis(cumulativeDays.toLong())
                )
            }
            val updatedOverrides = overrideOrder?.let { order ->
                state.stageDurationOverrides + (order to cleanDays)
            } ?: state.stageDurationOverrides
            state.copy(
                stageDurationOverrides = updatedOverrides,
                editableDraft = currentDraft.copy(stages = updatedStages)
            )
        }
    }

    fun duplicateQuote(
        details: QuotationWithDetails,
        session: UserSession,
        authoritativeNowEpoch: Long = System.currentTimeMillis(),
        clockTampered: Boolean = false
    ): Boolean {
        if (!session.isSubscriptionValid(authoritativeNowEpoch, clockTampered)) {
            _toastMessage.value = "Subscription limit or expiry reached. Sync or re-subscribe before duplicating."
            return false
        }
        val q = details.quotation
        val trade = TradeType.entries.find { it.name == q.tradeType } ?: TradeType.ALUMINUM
        val parsedMode = try {
            val obj = q.blockSummaryJson?.takeIf { it.isNotBlank() }?.let { org.json.JSONObject(it) }
            val modeName = obj?.optString("executionMode").orEmpty()
            QuoteExecutionMode.entries.find { it.name == modeName } ?: QuoteExecutionMode.FULL_SUPPLY_AND_WORK
        } catch (_: Exception) {
            QuoteExecutionMode.FULL_SUPPLY_AND_WORK
        }
        val checklist = repository.parseClientChecklist(q.blockSummaryJson)
        val blockSummary = repository.parseBlockSummary(q.blockSummaryJson)
        val now = System.currentTimeMillis()

        val mappedItems = details.items.mapIndexed { idx, item ->
            val cat = LineItemCategory.entries.find { it.name == item.category } ?: LineItemCategory.MATERIAL
            LineItemDraft(
                id = "dup_${idx}_${item.id}",
                category = cat,
                name = item.name,
                specification = item.specification,
                quantity = item.quantity,
                unit = item.unit,
                unitPrice = item.unitPrice,
                stageOrder = item.stageOrder,
                stageName = item.stageName
            )
        }
        var cumulativeDays = 0
        val mappedStages = details.stages.sortedBy { it.stageOrder }.map { stage ->
            val d = stage.durationDays.coerceAtLeast(1)
            cumulativeDays += d
            StageEstimateDraft(
                stageOrder = stage.stageOrder,
                stageName = stage.stageName,
                durationDays = d,
                milestonePercent = stage.milestonePercent,
                estimatedCompletionEpoch = now + TimeUnit.DAYS.toMillis(cumulativeDays.toLong())
            )
        }

        val dupDraft = CalculatedQuoteDraft(
            tradeType = trade,
            executionMode = parsedMode,
            scopeSummary = q.scopeSummary,
            dimensionSummary = q.dimensionSummary,
            lineItems = mappedItems,
            stages = mappedStages,
            workerCount = q.workerCount,
            laborFee = q.laborFee,
            logisticsFee = q.logisticsFee,
            blockDamageSummary = blockSummary,
            clientSuppliedChecklist = checklist
        )

        _builderState.value = QuoteBuilderState(
            selectedTrade = trade,
            executionMode = parsedMode,
            selectedCustomerId = q.customerId,
            selectedProjectId = q.projectId,
            title = "${q.title} (Copy)",
            clientName = q.clientName,
            clientPhone = q.clientPhone,
            clientAddress = q.clientAddress,
            projectStartDateEpoch = now,
            workerCount = q.workerCount,
            logisticsFee = q.logisticsFee,
            notes = q.notes,
            duplicatedDraftBase = dupDraft,
            editableDraft = dupDraft
        )
        recalculateDraft()
        _toastMessage.value = "Loaded copy of ${q.quoteNumber}. Edit details and tap Save Quote."
        return true
    }

    fun recalculateDraft() {
        val state = _builderState.value
        val rates = ratesMapFlow.value
        val rateBatchSpecs = rateBatchSpecsFlow.value
        val baseDraft = state.duplicatedDraftBase?.copy(
            workerCount = state.workerCount,
            laborFee = state.customLaborFee ?: state.duplicatedDraftBase.laborFee,
            logisticsFee = state.logisticsFee
        ) ?: when (state.executionMode) {
            QuoteExecutionMode.MAINTENANCE -> QuotationCalculator.calculateMaintenance(
                tradeType = state.selectedTrade,
                config = state.maintenanceConfig,
                startDateEpoch = state.projectStartDateEpoch,
                workerCount = state.workerCount,
                customLaborFee = state.customLaborFee,
                logisticsFee = state.logisticsFee,
                practitionerTier = state.practitionerTier
            )
            QuoteExecutionMode.LABOR_ONLY -> QuotationCalculator.calculateLaborOnly(
                tradeType = state.selectedTrade,
                aluminumConfig = state.aluminumConfig,
                weldingConfig = state.weldingConfig,
                blockworkConfig = state.blockworkConfig,
                roofingWoodConfig = state.roofingWoodConfig,
                electricalConfig = state.electricalConfig,
                plumbingConfig = state.plumbingConfig,
                solarConfig = state.solarConfig,
                rates = rates,
                startDateEpoch = state.projectStartDateEpoch,
                workerCount = state.workerCount,
                customLaborFee = state.customLaborFee,
                logisticsFee = state.logisticsFee,
                includeMinorConsumables = state.includeMinorConsumablesInLaborOnly,
                tilingConfig = state.tilingConfig,
                popConfig = state.popConfig,
                practitionerTier = state.practitionerTier,
                rateBatchSpecs = rateBatchSpecs
            )
            QuoteExecutionMode.FULL_SUPPLY_AND_WORK -> when (state.selectedTrade) {
                TradeType.ALUMINUM -> QuotationCalculator.calculateAluminum(
                    config = state.aluminumConfig,
                    rates = rates,
                    startDateEpoch = state.projectStartDateEpoch,
                    workerCount = state.workerCount,
                    customLaborFee = state.customLaborFee,
                    logisticsFee = state.logisticsFee,
                    practitionerTier = state.practitionerTier,
                    rateBatchSpecs = rateBatchSpecs
                )
                TradeType.WELDING -> QuotationCalculator.calculateWelding(
                    config = state.weldingConfig,
                    rates = rates,
                    startDateEpoch = state.projectStartDateEpoch,
                    workerCount = state.workerCount,
                    customLaborFee = state.customLaborFee,
                    logisticsFee = state.logisticsFee,
                    practitionerTier = state.practitionerTier,
                    rateBatchSpecs = rateBatchSpecs
                )
                TradeType.BLOCKWORK -> QuotationCalculator.calculateBlockwork(
                    config = state.blockworkConfig,
                    rates = rates,
                    startDateEpoch = state.projectStartDateEpoch,
                    workerCount = state.workerCount,
                    customLaborFee = state.customLaborFee,
                    logisticsFee = state.logisticsFee,
                    practitionerTier = state.practitionerTier,
                    rateBatchSpecs = rateBatchSpecs
                )
                TradeType.ROOFING_WOOD -> QuotationCalculator.calculateRoofingWood(
                    config = state.roofingWoodConfig,
                    rates = rates,
                    startDateEpoch = state.projectStartDateEpoch,
                    workerCount = state.workerCount,
                    customLaborFee = state.customLaborFee,
                    logisticsFee = state.logisticsFee,
                    practitionerTier = state.practitionerTier,
                    rateBatchSpecs = rateBatchSpecs
                )
                TradeType.ELECTRICAL -> QuotationCalculator.calculateElectrical(
                    config = state.electricalConfig,
                    rates = rates,
                    startDateEpoch = state.projectStartDateEpoch,
                    workerCount = state.workerCount,
                    customLaborFee = state.customLaborFee,
                    logisticsFee = state.logisticsFee,
                    practitionerTier = state.practitionerTier,
                    rateBatchSpecs = rateBatchSpecs
                )
                TradeType.PLUMBING -> QuotationCalculator.calculatePlumbing(
                    config = state.plumbingConfig,
                    rates = rates,
                    startDateEpoch = state.projectStartDateEpoch,
                    workerCount = state.workerCount,
                    customLaborFee = state.customLaborFee,
                    logisticsFee = state.logisticsFee,
                    practitionerTier = state.practitionerTier,
                    rateBatchSpecs = rateBatchSpecs
                )
                TradeType.SOLAR -> QuotationCalculator.calculateSolar(
                    config = state.solarConfig,
                    rates = rates,
                    startDateEpoch = state.projectStartDateEpoch,
                    workerCount = state.workerCount,
                    customLaborFee = state.customLaborFee,
                    logisticsFee = state.logisticsFee,
                    practitionerTier = state.practitionerTier,
                    rateBatchSpecs = rateBatchSpecs
                )
                TradeType.TILING -> QuotationCalculator.calculateTiling(
                    config = state.tilingConfig,
                    rates = rates,
                    startDateEpoch = state.projectStartDateEpoch,
                    workerCount = state.workerCount,
                    customLaborFee = state.customLaborFee,
                    logisticsFee = state.logisticsFee,
                    practitionerTier = state.practitionerTier,
                    rateBatchSpecs = rateBatchSpecs
                )
                TradeType.POP -> QuotationCalculator.calculatePop(
                    config = state.popConfig,
                    rates = rates,
                    startDateEpoch = state.projectStartDateEpoch,
                    workerCount = state.workerCount,
                    customLaborFee = state.customLaborFee,
                    logisticsFee = state.logisticsFee,
                    practitionerTier = state.practitionerTier,
                    rateBatchSpecs = rateBatchSpecs
                )
            }
        }
        val serviceItems = state.selectedServices.map { svc ->
            LineItemDraft(
                id = "svc_${svc.serviceId}",
                category = LineItemCategory.SERVICE,
                name = svc.name,
                specification = svc.description.ifBlank { "Artisan / Engineering Service" },
                quantity = svc.quantity,
                unit = svc.unitLabel,
                unitPrice = svc.unitPrice,
                stageOrder = 0,
                stageName = "Optional Site & Engineering Services"
            )
        }
        val combinedItems = (baseDraft.lineItems + serviceItems).map { item ->
            val ov = state.lineItemOverrides[itemOverrideKey(item)]
            if (ov != null) item.copy(quantity = ov.first, unitPrice = ov.second) else item
        }
        var cumulativeDays = 0
        val adjustedStages = baseDraft.stages.map { stage ->
            val days = state.stageDurationOverrides[stage.stageOrder] ?: stage.durationDays
            cumulativeDays += days
            stage.copy(
                durationDays = days,
                estimatedCompletionEpoch = state.projectStartDateEpoch + TimeUnit.DAYS.toMillis(cumulativeDays.toLong())
            )
        }
        val combinedDraft = baseDraft.copy(
            lineItems = combinedItems,
            stages = adjustedStages
        )
        _builderState.update { it.copy(editableDraft = combinedDraft) }
    }

    private fun itemOverrideKey(item: LineItemDraft): String = "${item.category.name}|${item.name}"

    fun saveCurrentQuote(
        session: UserSession,
        authoritativeNowEpoch: Long = System.currentTimeMillis(),
        clockTampered: Boolean = false
    ) {
        if (!session.isSubscriptionValid(authoritativeNowEpoch, clockTampered)) {
            _toastMessage.value = when (session.blockReason(authoritativeNowEpoch, clockTampered)) {
                com.example.data.local.SubscriptionBlockReason.SUSPENDED ->
                    "Account suspended. Contact Admin to restore access."
                com.example.data.local.SubscriptionBlockReason.CLOCK_TAMPERED ->
                    "Device clock mismatch detected. Restore Automatic Date & Time in Settings."
                com.example.data.local.SubscriptionBlockReason.DAYS_EXPIRED ->
                    "Subscription days expired. Ask Admin to re-subscribe your account."
                com.example.data.local.SubscriptionBlockReason.QUOTA_REACHED ->
                    "Quotation limit (${session.maxQuotes}) reached. Ask Admin to re-subscribe your account."
                com.example.data.local.SubscriptionBlockReason.NONE -> "Subscription check failed."
            }
            return
        }
        val state = _builderState.value
        val draft = state.editableDraft ?: return
        if (state.clientName.isBlank()) {
            _toastMessage.value = "Please enter the client's name."
            return
        }
        viewModelScope.launch {
            _builderState.update { it.copy(isSaving = true) }
            val result = repository.saveQuoteFromDraft(
                session = session,
                title = state.title,
                clientName = state.clientName,
                clientPhone = state.clientPhone,
                clientAddress = state.clientAddress,
                selectedCustomerId = state.selectedCustomerId,
                selectedProjectId = state.selectedProjectId,
                projectStartDateEpoch = state.projectStartDateEpoch,
                notes = state.notes,
                draft = draft,
                authoritativeNowEpoch = authoritativeNowEpoch,
                clockTampered = clockTampered
            )
            result.fold(
                onSuccess = { newId ->
                    _builderState.update { it.copy(isSaving = false, savedQuoteId = newId) }
                    _toastMessage.value = "Quotation & project saved locally to device."
                },
                onFailure = { err ->
                    _builderState.update { it.copy(isSaving = false) }
                    _toastMessage.value = err.message ?: "Failed to save quotation."
                }
            )
        }
    }

    fun createProject(
        ownerUserId: String,
        title: String,
        siteAddress: String,
        tradeCategory: TradeType,
        description: String,
        customerId: Long? = null,
        startDateEpoch: Long = System.currentTimeMillis()
    ) {
        if (title.isBlank()) {
            _toastMessage.value = "Project title is required."
            return
        }
        viewModelScope.launch {
            repository.upsertProject(
                ProjectEntity(
                    ownerUserId = ownerUserId,
                    customerId = customerId,
                    title = title.trim(),
                    siteAddress = siteAddress.trim(),
                    tradeCategory = tradeCategory.name,
                    description = description.trim(),
                    startDateEpoch = startDateEpoch
                )
            )
            _toastMessage.value = "Project saved to local Room database."
        }
    }

    fun updateProject(project: ProjectEntity) {
        if (project.title.isBlank()) {
            _toastMessage.value = "Project title is required."
            return
        }
        viewModelScope.launch {
            repository.upsertProject(project.copy(title = project.title.trim(), siteAddress = project.siteAddress.trim(), description = project.description.trim()))
            _toastMessage.value = "Project updated."
        }
    }

    fun updateProjectStatus(projectId: Long, status: String) {
        viewModelScope.launch {
            repository.updateProjectStatus(projectId, status)
            _toastMessage.value = "Project marked ${status.replace('_', ' ')}"
        }
    }

    fun deleteProject(projectId: Long) {
        viewModelScope.launch {
            repository.deleteProject(projectId)
            _toastMessage.value = "Project deleted."
        }
    }

    fun saveCustomerProfile(
        ownerUserId: String,
        existingId: Long = 0L,
        fullName: String,
        phone: String,
        email: String,
        companyOrLabel: String,
        siteAddress: String,
        notes: String
    ) {
        if (fullName.isBlank()) {
            _toastMessage.value = "Client name is required."
            return
        }
        viewModelScope.launch {
            repository.upsertCustomerProfile(
                CustomerProfileEntity(
                    id = existingId,
                    ownerUserId = ownerUserId,
                    fullName = fullName.trim(),
                    phone = phone.trim(),
                    email = email.trim(),
                    siteAddress = siteAddress.trim(),
                    companyOrLabel = companyOrLabel.trim(),
                    notes = notes.trim()
                )
            )
            _toastMessage.value = if (existingId == 0L) "Client saved locally." else "Client profile updated."
        }
    }

    fun deleteCustomerProfile(customerId: Long) {
        viewModelScope.launch {
            repository.deleteCustomerProfile(customerId)
            _toastMessage.value = "Client removed."
        }
    }

    fun observeDetail(quoteId: Long) {
        _generatedPdf.value = null
        selectedQuoteId.value = quoteId
    }

    fun updateQuoteStatus(quoteId: Long, status: String) {
        viewModelScope.launch {
            repository.updateStatus(quoteId, status)
            _toastMessage.value = "Status updated to $status"
        }
    }

    fun updateSavedQuoteNotes(quoteId: Long, notes: String) {
        viewModelScope.launch {
            repository.updateQuotationNotes(quoteId, notes)
            _toastMessage.value = "Quotation notes updated."
        }
    }

    fun updateSavedLineItem(quotationId: Long, itemId: Long, newQuantity: Double, newUnitPrice: Double) {
        viewModelScope.launch {
            repository.updateSavedLineItem(quotationId, itemId, newQuantity, newUnitPrice)
            _toastMessage.value = "Line item & quotation total updated."
        }
    }

    fun deleteQuote(quoteId: Long) {
        viewModelScope.launch {
            repository.deleteQuotation(quoteId)
            _toastMessage.value = "Quotation deleted."
        }
    }

    fun generatePdfForSelected(context: Context, session: UserSession?) {
        val quoteId = _selectedQuote.value?.quotation?.id ?: return
        viewModelScope.launch {
            val file = QuotationPdfPrintService.generatePdfFromRoom(context, quoteId, session)
            if (file != null) {
                _generatedPdf.value = file
                _toastMessage.value = "Branded PDF ready: ${file.name}"
            } else {
                _toastMessage.value = "Could not load quotation from local database."
            }
        }
    }

    fun printSelectedQuote(context: Context, session: UserSession?) {
        val quote = _selectedQuote.value?.quotation ?: return
        val brandingTitle = if (session != null && !session.isAdmin) session.businessName else quote.businessName
        val started = QuotationPdfPrintService.printEstimateFromRoom(
            context = context,
            quotationId = quote.id,
            activeSession = session,
            fallbackTitle = "$brandingTitle ${quote.quoteNumber}"
        )
        if (!started) {
            _toastMessage.value = "Android Print Service is unavailable on this device."
        }
    }

    fun updateMarketRate(rate: MaterialRateEntity, newPrice: Double, newUnitQuantity: Double = 1.0) {
        viewModelScope.launch {
            repository.updateMarketRate(
                rate.copy(
                    unitPriceNgn = newPrice.coerceAtLeast(0.0),
                    unitQuantity = newUnitQuantity.coerceAtLeast(1.0)
                )
            )
            _toastMessage.value = "Updated ${rate.label}"
        }
    }

    fun addCustomMaterial(
        ownerUserId: String,
        label: String,
        category: String,
        unit: String,
        unitPriceNgn: Double,
        unitQuantity: Double = 1.0
    ) {
        if (label.isBlank()) return
        viewModelScope.launch {
            repository.addCustomMaterial(ownerUserId, label, category, unit, unitPriceNgn, unitQuantity)
            _toastMessage.value = "Added custom material: $label"
        }
    }

    fun deleteCustomMaterial(rateKey: String) {
        viewModelScope.launch {
            repository.deleteCustomMaterial(rateKey)
            _toastMessage.value = "Removed custom material."
        }
    }

    fun updateArtisanServicePrice(service: ArtisanServiceEntity, newPrice: Double, newUnitQuantity: Double = 1.0) {
        viewModelScope.launch {
            repository.saveArtisanService(
                service.copy(
                    unitPriceNgn = newPrice.coerceAtLeast(0.0),
                    unitQuantity = newUnitQuantity.coerceAtLeast(1.0)
                )
            )
            _toastMessage.value = "Updated service: ${service.name}"
        }
    }

    fun addCustomArtisanService(
        ownerUserId: String,
        name: String,
        tradeCategory: String,
        description: String,
        unitLabel: String,
        unitPriceNgn: Double,
        estimatedDays: Int,
        unitQuantity: Double = 1.0
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.addCustomArtisanService(
                ownerUserId = ownerUserId,
                name = name,
                tradeCategory = tradeCategory,
                description = description,
                unitLabel = unitLabel,
                unitPriceNgn = unitPriceNgn,
                estimatedDays = estimatedDays,
                unitQuantity = unitQuantity
            )
            _toastMessage.value = "Added service: $name"
        }
    }

    fun deleteCustomArtisanService(serviceId: Long) {
        viewModelScope.launch {
            repository.deleteCustomArtisanService(serviceId)
            _toastMessage.value = "Removed custom service."
        }
    }

    fun parseBlockSummary(json: String?): BlockDamageSummary? = repository.parseBlockSummary(json)

    class Factory(private val repository: QuotationRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return QuoteViewModel(repository) as T
        }
    }
}
