// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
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
import com.example.pdf.PdfStylePreset
import com.example.pdf.QuotePdfGenerator
import com.example.pdf.QuotationPdfPrintService
import com.example.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit

data class SelectedArtisanService(
    val serviceId: Long,
    val name: String,
    val description: String,
    val unitLabel: String,
    val unitPrice: Double,
    val quantity: Double = 1.0,
    val categoryOverride: LineItemCategory? = null,
    val stageOrderOverride: Int? = null,
    val stageNameOverride: String? = null
)

data class LineItemTextEdit(
    val name: String,
    val specification: String,
    val unit: String,
    val category: LineItemCategory? = null,
    val stageOrder: Int? = null,
    val stageName: String? = null
)

data class QuoteBuilderState(
    val editingQuoteId: Long? = null,
    val editingQuoteNumber: String? = null,
    val lastSaveWasRevision: Boolean = false,
    val showGuidedEntry: Boolean = false,
    val guidedStep: Int = 0,
    val builderStepIndex: Int = 0,
    val draftingMode: QuoteDraftingMode = QuoteDraftingMode.AUTO,
    val selectedTrade: TradeType = TradeType.ALUMINUM,
    val executionMode: QuoteExecutionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
    val workCategory: QuoteWorkCategory = QuoteWorkCategory.CONSTRUCTION,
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
    val ironBendingConfig: IronBendingConfig = IronBendingConfig(),
    val roofingWoodConfig: RoofingWoodConfig = RoofingWoodConfig(),
    val electricalConfig: ElectricalConfig = ElectricalConfig(),
    val plumbingConfig: PlumbingConfig = PlumbingConfig(),
    val solarConfig: SolarConfig = SolarConfig(),
    val tilingConfig: TilingConfig = TilingConfig(),
    val popConfig: PopConfig = PopConfig(),
    val paintingConfig: PaintingConfig = PaintingConfig(),
    val interlockConfig: InterlockConfig = InterlockConfig(),
    val hvacAcConfig: HvacAcConfig = HvacAcConfig(),
    val securityCctvConfig: SecurityCctvConfig = SecurityCctvConfig(),
    val excavationConcreteConfig: ExcavationConcreteConfig = ExcavationConcreteConfig(),
    val plasteringConfig: PlasteringConfig = PlasteringConfig(),
    val cabinetryJoineryConfig: CabinetryJoineryConfig = CabinetryJoineryConfig(),
    val glassCubiclesConfig: GlassCubiclesConfig = GlassCubiclesConfig(),
    val smartAccessConfig: SmartAccessConfig = SmartAccessConfig(),
    val boreholeWaterConfig: BoreholeWaterConfig = BoreholeWaterConfig(),
    val scaffoldRentalConfig: ScaffoldRentalConfig = ScaffoldRentalConfig(),
    val landscapingConfig: LandscapingConfig = LandscapingConfig(),
    val architectureConfig: ArchitectureConfig = ArchitectureConfig(),
    val siteEngineeringConfig: SiteEngineeringConfig = SiteEngineeringConfig(),
    val surveyGeotechConfig: SurveyGeotechConfig = SurveyGeotechConfig(),
    val maintenanceConfig: MaintenanceConfig = MaintenanceConfig(
        selectedTaskIds = MaintenanceCatalog.defaultSelectedIds(TradeType.ALUMINUM)
    ),
    val selectedServices: List<SelectedArtisanService> = emptyList(),
    val customAddedItems: List<LineItemDraft> = emptyList(),
    val excludedItemKeys: Set<String> = emptySet(),
    val lineItemOverrides: Map<String, Pair<Double, Double>> = emptyMap(),
    val lineItemLabelOverrides: Map<String, LineItemTextEdit> = emptyMap(),
    val stageDurationOverrides: Map<Int, Int> = emptyMap(),
    val stageNameOverrides: Map<Int, String> = emptyMap(),
    val stageMilestoneOverrides: Map<Int, Int> = emptyMap(),
    val manualRows: List<ManualDraftRow> = defaultManualRowsFor(
        TradeType.ALUMINUM,
        QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
        QuoteWorkCategory.CONSTRUCTION
    ),
    val lengthTakeoffEntries: List<LengthDimensionEntry> = listOf(
        LengthDimensionEntry(label = "Section 1", length = 12.0, unit = DimensionUnit.M, quantity = 1),
        LengthDimensionEntry(label = "Section 2", length = 8.0, unit = DimensionUnit.M, quantity = 1)
    ),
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

    private val _mergedPdfFile = MutableStateFlow<File?>(null)
    val mergedPdfFile: StateFlow<File?> = _mergedPdfFile.asStateFlow()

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

    fun defaultLogisticsFor(
        tradeType: TradeType,
        mode: QuoteExecutionMode,
        workCategory: QuoteWorkCategory = QuoteWorkCategory.CONSTRUCTION
    ): Double {
        if (mode == QuoteExecutionMode.MAINTENANCE || workCategory == QuoteWorkCategory.MAINTENANCE) {
            return 15000.0
        }
        val base = when (tradeType) {
            TradeType.ALUMINUM -> 25000.0
            TradeType.WELDING -> 30000.0
            TradeType.BLOCKWORK -> 45000.0
            TradeType.IRON_BENDING -> 35000.0
            TradeType.ROOFING_WOOD -> 35000.0
            TradeType.PAINTING -> 20000.0
            TradeType.ELECTRICAL -> 20000.0
            TradeType.PLUMBING -> 25000.0
            TradeType.SOLAR -> 25000.0
            TradeType.TILING -> 30000.0
            TradeType.POP -> 25000.0
            TradeType.INTERLOCK -> 40000.0
            TradeType.HVAC_AC -> 22000.0
            TradeType.SECURITY_CCTV -> 20000.0
            TradeType.EXCAVATION_CONCRETE -> 45000.0
            TradeType.PLASTERING -> 30000.0
            TradeType.CABINETRY_JOINERY -> 32000.0
            TradeType.GLASS_CUBICLES -> 30000.0
            TradeType.BOREHOLE_WATER -> 55000.0
            TradeType.LANDSCAPING -> 30000.0
            TradeType.SMART_ACCESS -> 22000.0
            TradeType.SCAFFOLD_RENTAL -> 40000.0
            TradeType.ARCHITECTURE -> 20000.0
            TradeType.SITE_ENGINEERING -> 25000.0
            TradeType.SURVEY_GEOTECH -> 30000.0
        }
        return if (mode == QuoteExecutionMode.LABOR_ONLY) (base * 0.6).coerceAtLeast(15000.0) else base
    }

    fun startGuidedDraft(
        enabledTrades: List<TradeType>,
        project: ProjectEntity? = null,
        customer: CustomerProfileEntity? = null
    ) {
        val projectTrade = project?.tradeCategory?.let { code ->
            TradeType.entries.find { it.name == code }
        }
        val initialTrade = projectTrade?.takeIf { it in enabledTrades || enabledTrades.isEmpty() }
            ?: enabledTrades.firstOrNull()
            ?: TradeType.ALUMINUM
        val skipTradeSelection = enabledTrades.size <= 1 || projectTrade != null
        val initialGuidedStep = if (skipTradeSelection) 1 else 0
        val defaultLogistics = defaultLogisticsFor(
            tradeType = initialTrade,
            mode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            workCategory = QuoteWorkCategory.CONSTRUCTION
        )
        _builderState.value = QuoteBuilderState(
            showGuidedEntry = true,
            guidedStep = initialGuidedStep,
            draftingMode = QuoteDraftingMode.AUTO,
            selectedTrade = initialTrade,
            executionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            workCategory = QuoteWorkCategory.CONSTRUCTION,
            selectedProjectId = project?.id,
            selectedCustomerId = project?.customerId ?: customer?.id,
            title = project?.title.orEmpty(),
            clientName = customer?.fullName.orEmpty(),
            clientPhone = customer?.phone.orEmpty(),
            clientAddress = project?.siteAddress?.ifBlank { customer?.siteAddress.orEmpty() }
                ?: customer?.siteAddress.orEmpty(),
            projectStartDateEpoch = project?.startDateEpoch ?: System.currentTimeMillis(),
            workerCount = initialTrade.defaultWorkers,
            logisticsFee = defaultLogistics,
            manualRows = defaultManualRowsFor(
                initialTrade,
                QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
                QuoteWorkCategory.CONSTRUCTION
            ),
            maintenanceConfig = MaintenanceConfig(
                selectedTaskIds = MaintenanceCatalog.defaultSelectedIds(initialTrade)
            )
        )
        recalculateDraft()
    }

    fun setGuidedStep(step: Int) {
        _builderState.update { it.copy(guidedStep = step.coerceIn(0, 1)) }
    }

    fun setBuilderStepIndex(index: Int) {
        _builderState.update { it.copy(builderStepIndex = index.coerceAtLeast(0)) }
    }

    fun completeGuidedEntry() {
        _builderState.update { it.copy(showGuidedEntry = false, builderStepIndex = 0) }
        recalculateDraft()
    }

    fun startNewQuote(
        tradeType: TradeType,
        project: ProjectEntity? = null,
        mode: QuoteExecutionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
        workCategory: QuoteWorkCategory = QuoteWorkCategory.CONSTRUCTION,
        draftingMode: QuoteDraftingMode = QuoteDraftingMode.AUTO,
        allowedTrades: List<TradeType> = TradeType.entries
    ) {
        val safeTrade = if (allowedTrades.isEmpty() || tradeType in allowedTrades) {
            tradeType
        } else {
            allowedTrades.first()
        }
        val normalizedCategory = if (mode == QuoteExecutionMode.MAINTENANCE) QuoteWorkCategory.MAINTENANCE else workCategory
        val normalizedMode = if (mode == QuoteExecutionMode.MAINTENANCE) QuoteExecutionMode.FULL_SUPPLY_AND_WORK else mode
        val defaultLogistics = defaultLogisticsFor(safeTrade, normalizedMode, normalizedCategory)
        _builderState.value = QuoteBuilderState(
            showGuidedEntry = false,
            guidedStep = 0,
            builderStepIndex = 0,
            draftingMode = draftingMode,
            selectedTrade = safeTrade,
            executionMode = normalizedMode,
            workCategory = normalizedCategory,
            selectedProjectId = project?.id,
            selectedCustomerId = project?.customerId,
            title = project?.title.orEmpty(),
            clientAddress = project?.siteAddress.orEmpty(),
            projectStartDateEpoch = project?.startDateEpoch ?: System.currentTimeMillis(),
            workerCount = if (normalizedCategory == QuoteWorkCategory.MAINTENANCE) 2 else safeTrade.defaultWorkers,
            logisticsFee = defaultLogistics,
            manualRows = defaultManualRowsFor(safeTrade, normalizedMode, normalizedCategory),
            maintenanceConfig = MaintenanceConfig(
                selectedTaskIds = MaintenanceCatalog.defaultSelectedIds(safeTrade)
            )
        )
        recalculateDraft()
    }

    fun switchDraftingMode(targetMode: QuoteDraftingMode, copyAutoItems: Boolean = false) {
        val prev = _builderState.value
        if (prev.draftingMode == targetMode && !copyAutoItems) return
        if (targetMode == QuoteDraftingMode.MANUAL) {
            val nextRows = if (copyAutoItems && prev.editableDraft != null && prev.editableDraft.lineItems.isNotEmpty()) {
                prev.editableDraft.lineItems.map { item ->
                    ManualDraftRow(
                        id = UUID.randomUUID().toString(),
                        category = item.category,
                        name = item.name,
                        specification = item.specification,
                        quantity = item.quantity,
                        unit = item.unit,
                        unitPrice = item.unitPrice,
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
            } else if (prev.manualRows.isEmpty()) {
                defaultManualRowsFor(prev.selectedTrade, prev.executionMode, prev.workCategory)
            } else {
                prev.manualRows
            }
            _builderState.update {
                it.copy(
                    draftingMode = QuoteDraftingMode.MANUAL,
                    manualRows = nextRows
                )
            }
            if (copyAutoItems) {
                _toastMessage.value = "Copied items into editable Manual Entry rows."
            }
        } else {
            val clearManualDup = prev.duplicatedDraftBase?.draftingMode == QuoteDraftingMode.MANUAL
            _builderState.update {
                it.copy(
                    draftingMode = QuoteDraftingMode.AUTO,
                    duplicatedDraftBase = if (clearManualDup) null else it.duplicatedDraftBase
                )
            }
        }
        recalculateDraft()
    }

    fun addManualRow(category: LineItemCategory) {
        val state = _builderState.value
        val blueprint = manualCardBlueprintsFor(
            tradeType = state.selectedTrade,
            executionMode = state.executionMode,
            workCategory = state.workCategory
        ).find { it.category == category }
        val stages = manualStageNamesFor(state.selectedTrade, state.workCategory)
        val stageOrder = blueprint?.defaultStageOrder ?: if (category == LineItemCategory.SERVICE) 0 else 1
        val stageName = blueprint?.defaultStageName ?: when (stageOrder) {
            0 -> "Optional Site & Engineering Services"
            1 -> stages.first
            2 -> stages.second
            else -> stages.third
        }
        val newRow = ManualDraftRow(
            id = UUID.randomUUID().toString(),
            category = category,
            name = "",
            specification = "",
            quantity = 1.0,
            unit = blueprint?.defaultUnit ?: "unit",
            unitPrice = 0.0,
            stageOrder = stageOrder,
            stageName = stageName
        )
        _builderState.update { it.copy(manualRows = it.manualRows + newRow) }
        recalculateDraft()
    }

    fun updateManualRow(rowId: String, transform: (ManualDraftRow) -> ManualDraftRow) {
        _builderState.update { state ->
            state.copy(
                manualRows = state.manualRows.map { row ->
                    if (row.id == rowId) transform(row) else row
                }
            )
        }
        recalculateDraft()
    }

    fun removeManualRow(rowId: String) {
        _builderState.update { state ->
            state.copy(manualRows = state.manualRows.filterNot { it.id == rowId })
        }
        recalculateDraft()
    }

    fun addCatalogRateToManual(rate: MaterialRateEntity, stageOrder: Int = 1) {
        val state = _builderState.value
        val stages = manualStageNamesFor(state.selectedTrade, state.workCategory)
        val resolvedStageOrder = stageOrder.coerceIn(1, 3)
        val resolvedStageName = when (resolvedStageOrder) {
            1 -> stages.first
            2 -> stages.second
            else -> stages.third
        }
        val spec = if (rate.unitQuantity > 1.0) {
            "${rate.category} • Rate: ${Formatters.formatNaira(rate.unitPriceNgn)} / ${Formatters.formatQty(rate.unitQuantity)} ${rate.unit}"
        } else {
            "${rate.category} catalog rate"
        }
        val newRow = ManualDraftRow(
            id = UUID.randomUUID().toString(),
            category = LineItemCategory.MATERIAL,
            name = rate.label,
            specification = spec,
            quantity = 1.0,
            unit = rate.unit.ifBlank { "unit" },
            unitPrice = rate.effectiveUnitPriceNgn(),
            stageOrder = resolvedStageOrder,
            stageName = resolvedStageName
        )
        _builderState.update { it.copy(manualRows = it.manualRows + newRow) }
        recalculateDraft()
        _toastMessage.value = "Added rate: ${rate.label}"
    }

    fun addCatalogServiceToManual(service: ArtisanServiceEntity) {
        val unitLabel = if (service.unitQuantity > 1.0) {
            "${Formatters.formatQty(service.unitQuantity)}-${service.unitLabel} lot"
        } else {
            service.unitLabel.ifBlank { "service" }
        }
        val newRow = ManualDraftRow(
            id = UUID.randomUUID().toString(),
            category = LineItemCategory.SERVICE,
            name = service.name,
            specification = service.description.ifBlank { "${service.tradeCategory} service" },
            quantity = 1.0,
            unit = unitLabel,
            unitPrice = service.unitPriceNgn,
            stageOrder = 0,
            stageName = "Optional Site & Engineering Services"
        )
        _builderState.update { it.copy(manualRows = it.manualRows + newRow) }
        recalculateDraft()
        _toastMessage.value = "Added service: ${service.name}"
    }

    fun addMarketProductToManual(product: com.example.domain.model.DirectoryMarketProduct, stageOrder: Int = 1) {
        val state = _builderState.value
        val stages = manualStageNamesFor(state.selectedTrade, state.workCategory)
        val resolvedStageOrder = stageOrder.coerceIn(1, 3)
        val resolvedStageName = when (resolvedStageOrder) {
            1 -> stages.first
            2 -> stages.second
            else -> stages.third
        }
        val spec = listOf(product.category, product.brandOrSpec, product.description)
            .filter { it.isNotBlank() }
            .joinToString(" • ")
            .take(160)
        val newRow = ManualDraftRow(
            id = UUID.randomUUID().toString(),
            category = LineItemCategory.MATERIAL,
            name = product.name,
            specification = spec,
            quantity = product.minOrderQuantity.coerceAtLeast(1).toDouble(),
            unit = product.unitLabel.ifBlank { "unit" },
            unitPrice = product.priceNgn,
            stageOrder = resolvedStageOrder,
            stageName = resolvedStageName,
            sellerUserId = product.sellerUserId,
            sellerName = product.sellerBusinessName.ifBlank { "Verified Seller" },
            sellerShopNumber = product.shopNumber.takeIf { it.isNotBlank() },
            sellerProductUid = product.productUid,
            isPriceNegotiable = product.isNegotiable,
            sellerRating = product.effectiveRating.takeIf { it > 0.0 }
        )
        _builderState.update { it.copy(manualRows = it.manualRows + newRow) }
        recalculateDraft()
        val negTag = if (product.isNegotiable) "Negotiable" else "Fixed Price"
        _toastMessage.value = "Added ${product.name} from ${product.sellerDisplayWithShop} ($negTag)"
    }

    fun addMarketProductToDraft(product: com.example.domain.model.DirectoryMarketProduct, stageOrder: Int = 1) {
        val state = _builderState.value
        val stages = manualStageNamesFor(state.selectedTrade, state.workCategory)
        val resolvedStageOrder = stageOrder.coerceIn(1, 3)
        val resolvedStageName = state.editableDraft?.stages
            ?.find { it.stageOrder == resolvedStageOrder }
            ?.stageName
            ?.takeIf { it.isNotBlank() }
            ?: when (resolvedStageOrder) {
                1 -> stages.first
                2 -> stages.second
                else -> stages.third
            }
        val spec = listOf(product.category, product.brandOrSpec, product.description)
            .filter { it.isNotBlank() }
            .joinToString(" • ")
            .take(160)
        val newItem = LineItemDraft(
            id = "market_${UUID.randomUUID()}",
            category = LineItemCategory.MATERIAL,
            name = product.name,
            specification = spec,
            quantity = product.minOrderQuantity.coerceAtLeast(1).toDouble(),
            unit = product.unitLabel.ifBlank { "unit" },
            unitPrice = product.priceNgn,
            stageOrder = resolvedStageOrder,
            stageName = resolvedStageName,
            sellerUserId = product.sellerUserId,
            sellerName = product.sellerBusinessName.ifBlank { "Verified Seller" },
            sellerShopNumber = product.shopNumber.takeIf { it.isNotBlank() },
            sellerProductUid = product.productUid,
            isPriceNegotiable = product.isNegotiable,
            sellerRating = product.effectiveRating.takeIf { it > 0.0 }
        )
        _builderState.update { it.copy(customAddedItems = it.customAddedItems + newItem) }
        recalculateDraft()
        val negTag = if (product.isNegotiable) "Negotiable" else "Fixed Price"
        _toastMessage.value = "Added ${product.name} from ${product.sellerDisplayWithShop} ($negTag)"
    }

    fun updateBuilder(transform: (QuoteBuilderState) -> QuoteBuilderState) {
        val prev = _builderState.value
        val next = transform(prev)
        val tradeChanged = prev.selectedTrade != next.selectedTrade
        val modeChanged = prev.executionMode != next.executionMode
        val categoryChanged = prev.workCategory != next.workCategory
        val isMaint = next.workCategory == QuoteWorkCategory.MAINTENANCE || next.executionMode == QuoteExecutionMode.MAINTENANCE
        val manualRowsUntouched = prev.manualRows.all { row ->
            row.unitPrice == 0.0 && (row.category != LineItemCategory.MATERIAL || row.name.isBlank()) &&
                (row.category != LineItemCategory.LABOR || row.name == "${prev.selectedTrade.shortTitle} Workmanship")
        }
        val nextManualRows = if ((tradeChanged || modeChanged || categoryChanged) && manualRowsUntouched) {
            defaultManualRowsFor(next.selectedTrade, next.executionMode, next.workCategory)
        } else {
            next.manualRows
        }
        val cleaned = when {
            tradeChanged -> next.copy(
                selectedServices = emptyList(),
                customAddedItems = emptyList(),
                lineItemOverrides = emptyMap(),
                lineItemLabelOverrides = emptyMap(),
                excludedItemKeys = emptySet(),
                stageDurationOverrides = emptyMap(),
                stageNameOverrides = emptyMap(),
                stageMilestoneOverrides = emptyMap(),
                duplicatedDraftBase = null,
                customLaborFee = null,
                manualRows = nextManualRows,
                workerCount = if (next.workerCount == prev.workerCount) {
                    if (isMaint) 2 else next.selectedTrade.defaultWorkers
                } else {
                    next.workerCount
                },
                logisticsFee = defaultLogisticsFor(next.selectedTrade, next.executionMode, next.workCategory),
                maintenanceConfig = next.maintenanceConfig.copy(
                    selectedTaskIds = MaintenanceCatalog.defaultSelectedIds(next.selectedTrade)
                )
            )
            modeChanged || categoryChanged -> next.copy(
                lineItemOverrides = emptyMap(),
                lineItemLabelOverrides = emptyMap(),
                excludedItemKeys = emptySet(),
                stageDurationOverrides = emptyMap(),
                stageNameOverrides = emptyMap(),
                stageMilestoneOverrides = emptyMap(),
                duplicatedDraftBase = null,
                customLaborFee = null,
                manualRows = nextManualRows,
                logisticsFee = defaultLogisticsFor(next.selectedTrade, next.executionMode, next.workCategory),
                workerCount = if (isMaint) 2 else next.selectedTrade.defaultWorkers,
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
            categoryChanged ||
            prev.draftingMode != cleaned.draftingMode ||
            prev.manualRows != cleaned.manualRows ||
            prev.duplicatedDraftBase != cleaned.duplicatedDraftBase ||
            prev.practitionerTier != cleaned.practitionerTier ||
            prev.lengthTakeoffEntries != cleaned.lengthTakeoffEntries ||
            prev.includeMinorConsumablesInLaborOnly != cleaned.includeMinorConsumablesInLaborOnly ||
            prev.projectStartDateEpoch != cleaned.projectStartDateEpoch ||
            prev.workerCount != cleaned.workerCount ||
            prev.customLaborFee != cleaned.customLaborFee ||
            prev.logisticsFee != cleaned.logisticsFee ||
            prev.aluminumConfig != cleaned.aluminumConfig ||
            prev.weldingConfig != cleaned.weldingConfig ||
            prev.blockworkConfig != cleaned.blockworkConfig ||
            prev.ironBendingConfig != cleaned.ironBendingConfig ||
            prev.roofingWoodConfig != cleaned.roofingWoodConfig ||
            prev.electricalConfig != cleaned.electricalConfig ||
            prev.plumbingConfig != cleaned.plumbingConfig ||
            prev.solarConfig != cleaned.solarConfig ||
            prev.tilingConfig != cleaned.tilingConfig ||
            prev.popConfig != cleaned.popConfig ||
            prev.paintingConfig != cleaned.paintingConfig ||
            prev.interlockConfig != cleaned.interlockConfig ||
            prev.hvacAcConfig != cleaned.hvacAcConfig ||
            prev.securityCctvConfig != cleaned.securityCctvConfig ||
            prev.excavationConcreteConfig != cleaned.excavationConcreteConfig ||
            prev.plasteringConfig != cleaned.plasteringConfig ||
            prev.cabinetryJoineryConfig != cleaned.cabinetryJoineryConfig ||
            prev.glassCubiclesConfig != cleaned.glassCubiclesConfig ||
            prev.smartAccessConfig != cleaned.smartAccessConfig ||
            prev.boreholeWaterConfig != cleaned.boreholeWaterConfig ||
            prev.scaffoldRentalConfig != cleaned.scaffoldRentalConfig ||
            prev.landscapingConfig != cleaned.landscapingConfig ||
            prev.architectureConfig != cleaned.architectureConfig ||
            prev.siteEngineeringConfig != cleaned.siteEngineeringConfig ||
            prev.surveyGeotechConfig != cleaned.surveyGeotechConfig ||
            prev.maintenanceConfig != cleaned.maintenanceConfig ||
            prev.selectedServices != cleaned.selectedServices ||
            prev.customAddedItems != cleaned.customAddedItems ||
            prev.excludedItemKeys != cleaned.excludedItemKeys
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

    fun selectSavedProject(
        project: ProjectWithQuotations?,
        allowedTrades: List<TradeType> = TradeType.entries
    ) {
        if (project == null) {
            updateBuilder { it.copy(selectedProjectId = null) }
            return
        }
        val p = project.project
        val customer = project.customerProfile
        val requestedTrade = TradeType.entries.find { it.name == p.tradeCategory }
        val currentTrade = _builderState.value.selectedTrade
        val trade = if (requestedTrade != null && (allowedTrades.isEmpty() || requestedTrade in allowedTrades)) {
            requestedTrade
        } else {
            if (requestedTrade != null && requestedTrade != currentTrade) {
                _toastMessage.value = "Project linked. Keeping ${currentTrade.shortTitle} (${requestedTrade.shortTitle} is not enabled on your plan)."
            }
            currentTrade
        }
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
        updateLineItemDetails(
            itemId = itemId,
            newName = null,
            newSpecification = null,
            newQuantity = newQty,
            newUnit = null,
            newUnitPrice = newUnitPrice
        )
    }

    fun updateLineItemDetails(
        itemId: String,
        newName: String?,
        newSpecification: String?,
        newQuantity: Double,
        newUnit: String?,
        newUnitPrice: Double,
        newCategory: LineItemCategory? = null,
        newStageOrder: Int? = null,
        newStageName: String? = null
    ) {
        val cleanQty = newQuantity.coerceAtLeast(0.0)
        val cleanRate = newUnitPrice.coerceAtLeast(0.0)
        val trimmedName = newName?.trim()?.takeIf { it.isNotBlank() }
        val trimmedSpec = newSpecification?.trim()
        val trimmedUnit = newUnit?.trim()?.takeIf { it.isNotBlank() }
        val cleanStageName = newStageName?.trim()?.takeIf { it.isNotBlank() }

        when {
            itemId.startsWith("custom_") -> {
                _builderState.update { state ->
                    val updatedCustom = state.customAddedItems.map { item ->
                        if (item.id == itemId) {
                            item.copy(
                                category = newCategory ?: item.category,
                                name = trimmedName ?: item.name,
                                specification = trimmedSpec ?: item.specification,
                                unit = trimmedUnit ?: item.unit,
                                quantity = cleanQty,
                                unitPrice = cleanRate,
                                stageOrder = newStageOrder ?: item.stageOrder,
                                stageName = cleanStageName ?: item.stageName
                            )
                        } else item
                    }
                    state.copy(customAddedItems = updatedCustom)
                }
                recalculateDraft()
            }
            itemId.startsWith("svc_") -> {
                val svcId = itemId.removePrefix("svc_").toLongOrNull()
                _builderState.update { state ->
                    val updatedSvcs = state.selectedServices.map { svc ->
                        if (svc.serviceId == svcId) {
                            svc.copy(
                                name = trimmedName ?: svc.name,
                                description = trimmedSpec ?: svc.description,
                                unitLabel = trimmedUnit ?: svc.unitLabel,
                                quantity = cleanQty.coerceAtLeast(0.0),
                                unitPrice = cleanRate,
                                categoryOverride = newCategory ?: svc.categoryOverride,
                                stageOrderOverride = newStageOrder ?: svc.stageOrderOverride,
                                stageNameOverride = cleanStageName ?: svc.stageNameOverride
                            )
                        } else svc
                    }
                    state.copy(selectedServices = updatedSvcs)
                }
                recalculateDraft()
            }
            else -> {
                _builderState.update { state ->
                    val currentDraft = state.editableDraft ?: return@update state
                    val target = currentDraft.lineItems.find { it.id == itemId } ?: return@update state
                    val stableKey = resolveStableKey(target)
                    val updatedOverrides = state.lineItemOverrides + (stableKey to (cleanQty to cleanRate))
                    val hasTextOrMetaOverride = trimmedName != null ||
                        trimmedSpec != null ||
                        trimmedUnit != null ||
                        newCategory != null ||
                        newStageOrder != null ||
                        cleanStageName != null
                    val updatedTextOverrides = if (hasTextOrMetaOverride) {
                        state.lineItemLabelOverrides + (
                            stableKey to LineItemTextEdit(
                                name = trimmedName ?: target.name,
                                specification = trimmedSpec ?: target.specification,
                                unit = trimmedUnit ?: target.unit,
                                category = newCategory ?: target.category,
                                stageOrder = newStageOrder ?: target.stageOrder,
                                stageName = cleanStageName ?: target.stageName
                            )
                        )
                    } else {
                        state.lineItemLabelOverrides
                    }
                    val updatedItems = currentDraft.lineItems.map { item ->
                        if (item.id == itemId) {
                            item.copy(
                                category = newCategory ?: item.category,
                                name = trimmedName ?: item.name,
                                specification = trimmedSpec ?: item.specification,
                                unit = trimmedUnit ?: item.unit,
                                quantity = cleanQty,
                                unitPrice = cleanRate,
                                stageOrder = newStageOrder ?: item.stageOrder,
                                stageName = cleanStageName ?: item.stageName
                            )
                        } else item
                    }
                    val syncedLaborFee = if (updatedItems.any { it.category == LineItemCategory.LABOR }) {
                        updatedItems.filter { it.category == LineItemCategory.LABOR }.sumOf { it.totalPrice }
                    } else {
                        currentDraft.laborFee
                    }
                    state.copy(
                        lineItemOverrides = updatedOverrides,
                        lineItemLabelOverrides = updatedTextOverrides,
                        editableDraft = currentDraft.copy(
                            lineItems = updatedItems,
                            laborFee = syncedLaborFee
                        )
                    )
                }
            }
        }
    }

    fun addCustomLineItemToDraft(
        category: LineItemCategory,
        name: String,
        specification: String,
        quantity: Double,
        unit: String,
        unitPrice: Double,
        stageOrder: Int,
        stageName: String
    ) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return
        val newItem = LineItemDraft(
            id = "custom_${java.util.UUID.randomUUID()}",
            category = category,
            name = cleanName,
            specification = specification.trim(),
            quantity = quantity.coerceAtLeast(0.0),
            unit = unit.trim().ifBlank { "unit" },
            unitPrice = unitPrice.coerceAtLeast(0.0),
            stageOrder = stageOrder,
            stageName = stageName.trim().ifBlank {
                if (stageOrder == 0) "Optional Site & Engineering Services" else "Stage $stageOrder"
            }
        )
        _builderState.update { it.copy(customAddedItems = it.customAddedItems + newItem) }
        recalculateDraft()
        _toastMessage.value = "Added custom item: $cleanName"
    }

    fun removeLineItemFromDraft(item: LineItemDraft) {
        when {
            item.id.startsWith("custom_") -> {
                _builderState.update { state ->
                    state.copy(customAddedItems = state.customAddedItems.filterNot { it.id == item.id })
                }
            }
            item.id.startsWith("svc_") -> {
                val svcId = item.id.removePrefix("svc_").toLongOrNull()
                _builderState.update { state ->
                    state.copy(selectedServices = state.selectedServices.filterNot { it.serviceId == svcId })
                }
            }
            else -> {
                val stableKey = resolveStableKey(item)
                _builderState.update { state ->
                    state.copy(
                        excludedItemKeys = state.excludedItemKeys + stableKey,
                        lineItemOverrides = state.lineItemOverrides - stableKey,
                        lineItemLabelOverrides = state.lineItemLabelOverrides - stableKey
                    )
                }
            }
        }
        recalculateDraft()
        _toastMessage.value = "Removed ${item.name}"
    }

    fun resetLineItemOverride(item: LineItemDraft) {
        if (item.id.startsWith("custom_") || item.id.startsWith("svc_")) return
        val stableKey = resolveStableKey(item)
        _builderState.update { state ->
            state.copy(
                lineItemOverrides = state.lineItemOverrides - stableKey,
                lineItemLabelOverrides = state.lineItemLabelOverrides - stableKey
            )
        }
        recalculateDraft()
        _toastMessage.value = "Restored catalog rate for ${item.name}"
    }

    fun restoreAllExcludedItems() {
        _builderState.update { it.copy(excludedItemKeys = emptySet()) }
        recalculateDraft()
        _toastMessage.value = "Restored excluded catalog items."
    }

    fun recalculateFromMeasurements() {
        _builderState.update {
            it.copy(
                duplicatedDraftBase = null,
                lineItemOverrides = emptyMap(),
                lineItemLabelOverrides = emptyMap(),
                excludedItemKeys = emptySet(),
                customLaborFee = null
            )
        }
        recalculateDraft()
        _toastMessage.value = "Recalculated fresh BOQ from builder measurements."
    }

    fun applyTotalLengthToActiveTrade() {
        val state = _builderState.value
        val summary = computeLengthDimensionSummary(state.lengthTakeoffEntries)
        if (summary.totalLengthMeters <= 0.0) {
            _toastMessage.value = "Enter at least one length above 0 first."
            return
        }
        val totalM = summary.totalLengthMeters
        val validEntries = state.lengthTakeoffEntries.filter { it.length > 0.0 }
        val updatedState = when (state.selectedTrade) {
            TradeType.BLOCKWORK -> {
                val segments = validEntries.mapIndexed { idx, e ->
                    WallSegmentEntry(
                        label = e.label.ifBlank { "Wall ${idx + 1}" },
                        length = e.length,
                        lengthUnit = e.unit,
                        multiplier = e.safeQty
                    )
                }
                state.copy(blockworkConfig = state.blockworkConfig.copy(wallSegments = segments))
            }
            TradeType.IRON_BENDING -> state.copy(
                ironBendingConfig = state.ironBendingConfig.copy(
                    groundBeamMeters = totalM,
                    lintelAndRingBeamMeters = totalM
                )
            )
            TradeType.ROOFING_WOOD -> state.copy(
                roofingWoodConfig = state.roofingWoodConfig.copy(
                    buildingLength = totalM,
                    buildingLengthUnit = DimensionUnit.M,
                    formworkBeamLintelMeters = totalM
                )
            )
            TradeType.SOLAR -> state.copy(
                solarConfig = state.solarConfig.copy(panelCableRunMeters = totalM)
            )
            TradeType.HVAC_AC -> state.copy(
                hvacAcConfig = state.hvacAcConfig.copy(
                    averagePipeRunMeters = (totalM / state.hvacAcConfig.unitsCount.coerceAtLeast(1)).coerceAtLeast(1.0)
                )
            )
            TradeType.SECURITY_CCTV -> state.copy(
                securityCctvConfig = state.securityCctvConfig.copy(
                    cableRunMeters = totalM,
                    fencePerimeterMeters = totalM
                )
            )
            TradeType.ALUMINUM -> {
                val openings = validEntries.mapIndexed { idx, e ->
                    DimensionEntry(
                        label = e.label.ifBlank { "Opening ${idx + 1}" },
                        width = e.length,
                        widthUnit = e.unit,
                        height = if (e.width > 0.0) e.width else 1.2,
                        heightUnit = if (e.width > 0.0) e.widthUnit else DimensionUnit.M,
                        quantity = e.safeQty
                    )
                }
                state.copy(aluminumConfig = state.aluminumConfig.copy(entries = openings))
            }
            TradeType.WELDING -> {
                val openings = validEntries.mapIndexed { idx, e ->
                    DimensionEntry(
                        label = e.label.ifBlank { "Frame ${idx + 1}" },
                        width = e.length,
                        widthUnit = e.unit,
                        height = if (e.width > 0.0) e.width else 2.1,
                        heightUnit = if (e.width > 0.0) e.widthUnit else DimensionUnit.M,
                        quantity = e.safeQty
                    )
                }
                state.copy(weldingConfig = state.weldingConfig.copy(entries = openings))
            }
            TradeType.TILING -> {
                val areas = validEntries.mapIndexed { idx, e ->
                    DimensionEntry(
                        label = e.label.ifBlank { "Zone ${idx + 1}" },
                        width = e.length,
                        widthUnit = e.unit,
                        height = if (e.width > 0.0) e.width else 1.0,
                        heightUnit = if (e.width > 0.0) e.widthUnit else DimensionUnit.M,
                        quantity = e.safeQty
                    )
                }
                state.copy(
                    tilingConfig = state.tilingConfig.copy(
                        entries = areas,
                        skirtingOrWallMeters = totalM
                    )
                )
            }
            TradeType.POP -> {
                val areas = validEntries.mapIndexed { idx, e ->
                    DimensionEntry(
                        label = e.label.ifBlank { "Room ${idx + 1}" },
                        width = e.length,
                        widthUnit = e.unit,
                        height = if (e.width > 0.0) e.width else 3.6,
                        heightUnit = if (e.width > 0.0) e.widthUnit else DimensionUnit.M,
                        quantity = e.safeQty
                    )
                }
                state.copy(popConfig = state.popConfig.copy(entries = areas))
            }
            TradeType.PAINTING -> {
                val areas = validEntries.mapIndexed { idx, e ->
                    DimensionEntry(
                        label = e.label.ifBlank { "Wall ${idx + 1}" },
                        width = e.length,
                        widthUnit = e.unit,
                        height = if (e.width > 0.0) e.width else 3.0,
                        heightUnit = if (e.width > 0.0) e.widthUnit else DimensionUnit.M,
                        quantity = e.safeQty
                    )
                }
                state.copy(paintingConfig = state.paintingConfig.copy(entries = areas))
            }
            TradeType.INTERLOCK -> {
                val areas = validEntries.mapIndexed { idx, e ->
                    DimensionEntry(
                        label = e.label.ifBlank { "Area ${idx + 1}" },
                        width = e.length,
                        widthUnit = e.unit,
                        height = if (e.width > 0.0) e.width else 2.0,
                        heightUnit = if (e.width > 0.0) e.widthUnit else DimensionUnit.M,
                        quantity = e.safeQty
                    )
                }
                state.copy(
                    interlockConfig = state.interlockConfig.copy(
                        entries = areas,
                        kerbLinearMeters = totalM
                    )
                )
            }
            else -> state.copy(duplicatedDraftBase = null)
        }
        _builderState.value = updatedState
        recalculateDraft()
        _toastMessage.value = "Applied ${String.format(java.util.Locale.US, "%.2f", totalM)} m (${summary.totalPieces} pc) to ${state.selectedTrade.shortTitle} quote."
    }

    fun updateStageDuration(stageId: String, newDays: Int) {
        _builderState.update { state ->
            val currentDraft = state.editableDraft ?: return@update state
            val cleanDays = newDays.coerceIn(1, 365)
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

    fun updateStageDetails(
        stageOrder: Int,
        newStageName: String,
        newDurationDays: Int,
        newMilestonePercent: Int
    ) {
        val cleanName = newStageName.trim()
        if (cleanName.isBlank()) return
        val cleanDays = newDurationDays.coerceIn(1, 365)
        val cleanMilestone = newMilestonePercent.coerceIn(0, 100)
        _builderState.update { state ->
            val currentDraft = state.editableDraft ?: return@update state
            var cumulativeDays = 0
            val updatedStages = currentDraft.stages.map { stage ->
                val isTarget = stage.stageOrder == stageOrder
                val days = if (isTarget) cleanDays else stage.durationDays
                cumulativeDays += days
                stage.copy(
                    stageName = if (isTarget) cleanName else stage.stageName,
                    durationDays = days,
                    milestonePercent = if (isTarget) cleanMilestone else stage.milestonePercent,
                    estimatedCompletionEpoch = state.projectStartDateEpoch + TimeUnit.DAYS.toMillis(cumulativeDays.toLong())
                )
            }
            state.copy(
                stageDurationOverrides = state.stageDurationOverrides + (stageOrder to cleanDays),
                stageNameOverrides = state.stageNameOverrides + (stageOrder to cleanName),
                stageMilestoneOverrides = state.stageMilestoneOverrides + (stageOrder to cleanMilestone),
                editableDraft = currentDraft.copy(stages = updatedStages)
            )
        }
    }

    fun openSavedQuoteForEdit(
        details: QuotationWithDetails,
        session: UserSession? = null,
        authoritativeNowEpoch: Long = System.currentTimeMillis(),
        clockTampered: Boolean = false
    ): Boolean {
        val trade = TradeType.entries.find { it.name == details.quotation.tradeType } ?: TradeType.ALUMINUM
        if (session != null) {
            val blockReason = session.blockReason(authoritativeNowEpoch, clockTampered)
            val blocked = blockReason == com.example.data.local.SubscriptionBlockReason.SUSPENDED ||
                blockReason == com.example.data.local.SubscriptionBlockReason.CLOCK_TAMPERED ||
                blockReason == com.example.data.local.SubscriptionBlockReason.DAYS_EXPIRED
            if (blocked) {
                _toastMessage.value = when (blockReason) {
                    com.example.data.local.SubscriptionBlockReason.SUSPENDED ->
                        "Account suspended. Contact Admin to restore access before editing."
                    com.example.data.local.SubscriptionBlockReason.CLOCK_TAMPERED ->
                        "Device clock mismatch detected. Restore Automatic Date & Time in Settings."
                    com.example.data.local.SubscriptionBlockReason.DAYS_EXPIRED ->
                        "Subscription days expired. Ask Admin to re-subscribe before editing."
                    else -> "Subscription verification failed."
                }
                return false
            }
            if (!session.supportsTrade(trade)) {
                _toastMessage.value = "${trade.shortTitle} is not enabled on your current subscription plan."
                return false
            }
        }
        val loaded = buildStateFromSavedQuote(details, asDuplicate = false)
        _builderState.value = loaded
        recalculateDraft()
        _toastMessage.value = "Editing ${details.quotation.quoteNumber} in place (preserves quote quota)."
        return true
    }

    fun duplicateQuote(
        details: QuotationWithDetails,
        session: UserSession,
        authoritativeNowEpoch: Long = System.currentTimeMillis(),
        clockTampered: Boolean = false
    ): Boolean {
        val trade = TradeType.entries.find { it.name == details.quotation.tradeType } ?: TradeType.ALUMINUM
        val blockReason = session.blockReason(authoritativeNowEpoch, clockTampered)
        if (blockReason != com.example.data.local.SubscriptionBlockReason.NONE) {
            _toastMessage.value = when (blockReason) {
                com.example.data.local.SubscriptionBlockReason.SUSPENDED ->
                    "Account suspended. Contact Admin to restore access."
                com.example.data.local.SubscriptionBlockReason.CLOCK_TAMPERED ->
                    "Device clock mismatch detected. Restore Automatic Date & Time in Settings."
                com.example.data.local.SubscriptionBlockReason.DAYS_EXPIRED ->
                    "Subscription days expired. Ask Admin to re-subscribe before duplicating."
                com.example.data.local.SubscriptionBlockReason.QUOTA_REACHED ->
                    "Quotation limit (${session.maxQuotes}) reached. Ask Admin to re-subscribe before duplicating."
                com.example.data.local.SubscriptionBlockReason.NONE -> "Subscription verification failed."
            }
            return false
        }
        if (!session.supportsTrade(trade)) {
            _toastMessage.value = "${trade.shortTitle} is not enabled on your current subscription plan."
            return false
        }
        val loaded = buildStateFromSavedQuote(details, asDuplicate = true)
        _builderState.value = loaded
        recalculateDraft()
        _toastMessage.value = "Loaded copy of ${details.quotation.quoteNumber}. Edit details and tap Save Quote."
        return true
    }

    private fun buildStateFromSavedQuote(
        details: QuotationWithDetails,
        asDuplicate: Boolean
    ): QuoteBuilderState {
        val q = details.quotation
        val trade = TradeType.entries.find { it.name == q.tradeType } ?: TradeType.ALUMINUM
        val (parsedMode, parsedCategory) = QuotationRepository.parseQuoteClassification(
            blockSummaryJson = q.blockSummaryJson,
            materialsSubtotal = q.materialsSubtotal
        )
        val parsedDraftingMode = QuotationRepository.parseDraftingMode(q.blockSummaryJson)
        val checklist = repository.parseClientChecklist(q.blockSummaryJson)
        val blockSummary = repository.parseBlockSummary(q.blockSummaryJson)
        val anchorEpoch = if (asDuplicate) System.currentTimeMillis() else q.projectStartDateEpoch

        val mappedItems = details.items.mapIndexed { idx, item ->
            val cat = LineItemCategory.entries.find { it.name == item.category } ?: LineItemCategory.MATERIAL
            LineItemDraft(
                id = "${if (asDuplicate) "dup" else "edit"}_${idx}_${item.id}",
                category = cat,
                name = item.name,
                specification = item.specification,
                quantity = item.quantity,
                unit = item.unit,
                unitPrice = item.unitPrice,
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
        var cumulativeDays = 0
        val mappedStages = details.stages.sortedBy { it.stageOrder }.map { stage ->
            val d = stage.durationDays.coerceAtLeast(1)
            cumulativeDays += d
            StageEstimateDraft(
                stageOrder = stage.stageOrder,
                stageName = stage.stageName,
                durationDays = d,
                milestonePercent = stage.milestonePercent,
                estimatedCompletionEpoch = anchorEpoch + TimeUnit.DAYS.toMillis(cumulativeDays.toLong())
            )
        }

        val loadedManualRows = if (parsedDraftingMode == QuoteDraftingMode.MANUAL) {
            details.items.mapIndexed { idx, item ->
                val cat = LineItemCategory.entries.find { it.name == item.category } ?: LineItemCategory.MATERIAL
                ManualDraftRow(
                    id = "loaded_${idx}_${item.id}",
                    category = cat,
                    name = item.name,
                    specification = item.specification,
                    quantity = item.quantity,
                    unit = item.unit,
                    unitPrice = item.unitPrice,
                    stageOrder = item.stageOrder,
                    stageName = item.stageName,
                    sellerUserId = item.sellerUserId,
                    sellerName = item.sellerName,
                    sellerShopNumber = item.sellerShopNumber,
                    sellerProductUid = item.sellerProductUid,
                    isPriceNegotiable = item.isPriceNegotiable,
                    sellerRating = item.sellerRating
                )
            }.ifEmpty { defaultManualRowsFor(trade, parsedMode, parsedCategory) }
        } else {
            defaultManualRowsFor(trade, parsedMode, parsedCategory)
        }

        val baseDraft = CalculatedQuoteDraft(
            tradeType = trade,
            executionMode = parsedMode,
            workCategory = parsedCategory,
            draftingMode = parsedDraftingMode,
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

        return QuoteBuilderState(
            editingQuoteId = if (asDuplicate) null else q.id,
            editingQuoteNumber = if (asDuplicate) null else q.quoteNumber,
            builderStepIndex = 2,
            draftingMode = parsedDraftingMode,
            selectedTrade = trade,
            executionMode = parsedMode,
            workCategory = parsedCategory,
            selectedCustomerId = q.customerId,
            selectedProjectId = q.projectId,
            title = if (asDuplicate) "${q.title} (Copy)" else q.title,
            clientName = q.clientName,
            clientPhone = q.clientPhone,
            clientAddress = q.clientAddress,
            projectStartDateEpoch = anchorEpoch,
            workerCount = q.workerCount,
            logisticsFee = q.logisticsFee,
            notes = q.notes,
            stageDurationOverrides = mappedStages.associate { it.stageOrder to it.durationDays },
            manualRows = loadedManualRows,
            duplicatedDraftBase = baseDraft,
            editableDraft = baseDraft
        )
    }

    fun recalculateDraft() {
        val state = _builderState.value
        if (state.draftingMode == QuoteDraftingMode.MANUAL) {
            val manualDraft = QuotationCalculator.calculateManualDraft(
                tradeType = state.selectedTrade,
                executionMode = state.executionMode,
                workCategory = state.workCategory,
                manualRows = state.manualRows,
                startDateEpoch = state.projectStartDateEpoch,
                workerCount = state.workerCount,
                logisticsFee = state.logisticsFee,
                stageDurationOverrides = state.stageDurationOverrides,
                existingStages = state.duplicatedDraftBase?.stages.orEmpty()
            )
            val patchedStages = manualDraft.stages.map { stage ->
                stage.copy(
                    stageName = state.stageNameOverrides[stage.stageOrder] ?: stage.stageName,
                    milestonePercent = state.stageMilestoneOverrides[stage.stageOrder] ?: stage.milestonePercent
                )
            }
            _builderState.update { it.copy(editableDraft = manualDraft.copy(stages = patchedStages)) }
            return
        }
        val rates = ratesMapFlow.value
        val rateBatchSpecs = rateBatchSpecsFlow.value
        val dupBase = state.duplicatedDraftBase
        val baseDraft = if (dupBase != null) {
            val scaledItems = QuotationCalculator.applyCustomLaborOverride(dupBase.lineItems, state.customLaborFee)
            dupBase.copy(
                lineItems = scaledItems,
                workerCount = state.workerCount,
                laborFee = state.customLaborFee ?: dupBase.laborFee,
                logisticsFee = state.logisticsFee
            )
        } else if (state.workCategory == QuoteWorkCategory.MAINTENANCE || state.executionMode == QuoteExecutionMode.MAINTENANCE) {
            QuotationCalculator.calculateMaintenance(
                tradeType = state.selectedTrade,
                config = state.maintenanceConfig,
                startDateEpoch = state.projectStartDateEpoch,
                workerCount = state.workerCount,
                customLaborFee = state.customLaborFee,
                logisticsFee = state.logisticsFee,
                practitionerTier = state.practitionerTier,
                supplyMode = state.executionMode,
                includeMinorConsumables = state.includeMinorConsumablesInLaborOnly
            )
        } else when (state.executionMode) {
            QuoteExecutionMode.MAINTENANCE -> QuotationCalculator.calculateMaintenance(
                tradeType = state.selectedTrade,
                config = state.maintenanceConfig,
                startDateEpoch = state.projectStartDateEpoch,
                workerCount = state.workerCount,
                customLaborFee = state.customLaborFee,
                logisticsFee = state.logisticsFee,
                practitionerTier = state.practitionerTier,
                supplyMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
                includeMinorConsumables = state.includeMinorConsumablesInLaborOnly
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
                rateBatchSpecs = rateBatchSpecs,
                ironBendingConfig = state.ironBendingConfig,
                paintingConfig = state.paintingConfig,
                interlockConfig = state.interlockConfig,
                hvacAcConfig = state.hvacAcConfig,
                securityCctvConfig = state.securityCctvConfig,
                excavationConcreteConfig = state.excavationConcreteConfig,
                plasteringConfig = state.plasteringConfig,
                cabinetryJoineryConfig = state.cabinetryJoineryConfig,
                glassCubiclesConfig = state.glassCubiclesConfig,
                smartAccessConfig = state.smartAccessConfig,
                boreholeWaterConfig = state.boreholeWaterConfig,
                scaffoldRentalConfig = state.scaffoldRentalConfig,
                landscapingConfig = state.landscapingConfig,
                architectureConfig = state.architectureConfig,
                siteEngineeringConfig = state.siteEngineeringConfig,
                surveyGeotechConfig = state.surveyGeotechConfig
            )
            QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            QuoteExecutionMode.MATERIALS_ONLY -> {
                val supplyDraft = when (state.selectedTrade) {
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
                TradeType.IRON_BENDING -> QuotationCalculator.calculateIronBending(
                    config = state.ironBendingConfig,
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
                TradeType.PAINTING -> QuotationCalculator.calculatePainting(
                    config = state.paintingConfig,
                    rates = rates,
                    startDateEpoch = state.projectStartDateEpoch,
                    workerCount = state.workerCount,
                    customLaborFee = state.customLaborFee,
                    logisticsFee = state.logisticsFee,
                    practitionerTier = state.practitionerTier,
                    rateBatchSpecs = rateBatchSpecs
                )
                TradeType.INTERLOCK -> QuotationCalculator.calculateInterlock(
                    config = state.interlockConfig,
                    rates = rates,
                    startDateEpoch = state.projectStartDateEpoch,
                    workerCount = state.workerCount,
                    customLaborFee = state.customLaborFee,
                    logisticsFee = state.logisticsFee,
                    practitionerTier = state.practitionerTier,
                    rateBatchSpecs = rateBatchSpecs
                )
                TradeType.HVAC_AC -> QuotationCalculator.calculateHvacAc(
                    config = state.hvacAcConfig,
                    rates = rates,
                    startDateEpoch = state.projectStartDateEpoch,
                    workerCount = state.workerCount,
                    customLaborFee = state.customLaborFee,
                    logisticsFee = state.logisticsFee,
                    practitionerTier = state.practitionerTier,
                    rateBatchSpecs = rateBatchSpecs
                )
                TradeType.SECURITY_CCTV -> QuotationCalculator.calculateSecurityCctv(
                    config = state.securityCctvConfig,
                    rates = rates,
                    startDateEpoch = state.projectStartDateEpoch,
                    workerCount = state.workerCount,
                    customLaborFee = state.customLaborFee,
                    logisticsFee = state.logisticsFee,
                    practitionerTier = state.practitionerTier,
                    rateBatchSpecs = rateBatchSpecs
                )
                TradeType.EXCAVATION_CONCRETE -> QuotationCalculator.calculateExcavationConcrete(
                    config = state.excavationConcreteConfig,
                    rates = rates,
                    startDateEpoch = state.projectStartDateEpoch,
                    workerCount = state.workerCount,
                    customLaborFee = state.customLaborFee,
                    logisticsFee = state.logisticsFee,
                    practitionerTier = state.practitionerTier,
                    rateBatchSpecs = rateBatchSpecs
                )
                TradeType.PLASTERING -> QuotationCalculator.calculatePlastering(
                    config = state.plasteringConfig,
                    rates = rates,
                    startDateEpoch = state.projectStartDateEpoch,
                    workerCount = state.workerCount,
                    customLaborFee = state.customLaborFee,
                    logisticsFee = state.logisticsFee,
                    practitionerTier = state.practitionerTier,
                    rateBatchSpecs = rateBatchSpecs
                )
                TradeType.CABINETRY_JOINERY -> QuotationCalculator.calculateCabinetryJoinery(
                    config = state.cabinetryJoineryConfig,
                    rates = rates,
                    startDateEpoch = state.projectStartDateEpoch,
                    workerCount = state.workerCount,
                    customLaborFee = state.customLaborFee,
                    logisticsFee = state.logisticsFee,
                    practitionerTier = state.practitionerTier,
                    rateBatchSpecs = rateBatchSpecs
                )
                TradeType.GLASS_CUBICLES -> QuotationCalculator.calculateGlassCubicles(
                    config = state.glassCubiclesConfig,
                    rates = rates,
                    startDateEpoch = state.projectStartDateEpoch,
                    workerCount = state.workerCount,
                    customLaborFee = state.customLaborFee,
                    logisticsFee = state.logisticsFee,
                    practitionerTier = state.practitionerTier,
                    rateBatchSpecs = rateBatchSpecs
                )
                TradeType.BOREHOLE_WATER -> QuotationCalculator.calculateBoreholeWater(
                    config = state.boreholeWaterConfig,
                    rates = rates,
                    startDateEpoch = state.projectStartDateEpoch,
                    workerCount = state.workerCount,
                    customLaborFee = state.customLaborFee,
                    logisticsFee = state.logisticsFee,
                    practitionerTier = state.practitionerTier,
                    rateBatchSpecs = rateBatchSpecs
                )
                TradeType.LANDSCAPING -> QuotationCalculator.calculateLandscaping(
                    config = state.landscapingConfig,
                    rates = rates,
                    startDateEpoch = state.projectStartDateEpoch,
                    workerCount = state.workerCount,
                    customLaborFee = state.customLaborFee,
                    logisticsFee = state.logisticsFee,
                    practitionerTier = state.practitionerTier,
                    rateBatchSpecs = rateBatchSpecs
                )
                TradeType.SMART_ACCESS -> QuotationCalculator.calculateSmartAccess(
                    config = state.smartAccessConfig,
                    rates = rates,
                    startDateEpoch = state.projectStartDateEpoch,
                    workerCount = state.workerCount,
                    customLaborFee = state.customLaborFee,
                    logisticsFee = state.logisticsFee,
                    practitionerTier = state.practitionerTier,
                    rateBatchSpecs = rateBatchSpecs
                )
                TradeType.SCAFFOLD_RENTAL -> QuotationCalculator.calculateScaffoldRental(
                    config = state.scaffoldRentalConfig,
                    rates = rates,
                    startDateEpoch = state.projectStartDateEpoch,
                    workerCount = state.workerCount,
                    customLaborFee = state.customLaborFee,
                    logisticsFee = state.logisticsFee,
                    practitionerTier = state.practitionerTier,
                    rateBatchSpecs = rateBatchSpecs
                )
                TradeType.ARCHITECTURE -> QuotationCalculator.calculateArchitecture(
                    config = state.architectureConfig,
                    rates = rates,
                    startDateEpoch = state.projectStartDateEpoch,
                    workerCount = state.workerCount,
                    customLaborFee = state.customLaborFee,
                    logisticsFee = state.logisticsFee,
                    practitionerTier = state.practitionerTier,
                    rateBatchSpecs = rateBatchSpecs
                )
                TradeType.SITE_ENGINEERING -> QuotationCalculator.calculateSiteEngineering(
                    config = state.siteEngineeringConfig,
                    rates = rates,
                    startDateEpoch = state.projectStartDateEpoch,
                    workerCount = state.workerCount,
                    customLaborFee = state.customLaborFee,
                    logisticsFee = state.logisticsFee,
                    practitionerTier = state.practitionerTier,
                    rateBatchSpecs = rateBatchSpecs
                )
                TradeType.SURVEY_GEOTECH -> QuotationCalculator.calculateSurveyGeotech(
                    config = state.surveyGeotechConfig,
                    rates = rates,
                    startDateEpoch = state.projectStartDateEpoch,
                    workerCount = state.workerCount,
                    customLaborFee = state.customLaborFee,
                    logisticsFee = state.logisticsFee,
                    practitionerTier = state.practitionerTier,
                    rateBatchSpecs = rateBatchSpecs
                )
            }
                if (state.executionMode == QuoteExecutionMode.MATERIALS_ONLY) {
                    QuotationCalculator.convertToMaterialsOnly(supplyDraft)
                } else {
                    supplyDraft
                }
            }
        }
        val serviceItems = state.selectedServices.map { svc ->
            LineItemDraft(
                id = "svc_${svc.serviceId}",
                category = svc.categoryOverride ?: LineItemCategory.SERVICE,
                name = svc.name,
                specification = svc.description.ifBlank { "Artisan / Engineering Service" },
                quantity = svc.quantity,
                unit = svc.unitLabel,
                unitPrice = svc.unitPrice,
                stageOrder = svc.stageOrderOverride ?: 0,
                stageName = svc.stageNameOverride ?: "Optional Site & Engineering Services"
            )
        }
        val usedKeys = mutableMapOf<String, Int>()
        val processedBaseItems = baseDraft.lineItems.mapNotNull { rawItem ->
            val rawKey = itemOverrideKey(rawItem)
            val occ = usedKeys.getOrDefault(rawKey, 0)
            usedKeys[rawKey] = occ + 1
            val stableKey = if (occ == 0) rawKey else "$rawKey#$occ"
            if (stableKey in state.excludedItemKeys) return@mapNotNull null
            val ov = state.lineItemOverrides[stableKey]
            val textOv = state.lineItemLabelOverrides[stableKey]
            rawItem.copy(
                id = "stable::$stableKey",
                category = textOv?.category ?: rawItem.category,
                name = textOv?.name ?: rawItem.name,
                specification = textOv?.specification ?: rawItem.specification,
                unit = textOv?.unit ?: rawItem.unit,
                quantity = ov?.first ?: rawItem.quantity,
                unitPrice = ov?.second ?: rawItem.unitPrice,
                stageOrder = textOv?.stageOrder ?: rawItem.stageOrder,
                stageName = textOv?.stageName ?: rawItem.stageName
            )
        }
        val combinedItems = processedBaseItems + serviceItems + state.customAddedItems
        var cumulativeDays = 0
        val adjustedStages = baseDraft.stages.map { stage ->
            val days = state.stageDurationOverrides[stage.stageOrder] ?: stage.durationDays
            cumulativeDays += days
            stage.copy(
                stageName = state.stageNameOverrides[stage.stageOrder] ?: stage.stageName,
                durationDays = days,
                milestonePercent = state.stageMilestoneOverrides[stage.stageOrder] ?: stage.milestonePercent,
                estimatedCompletionEpoch = state.projectStartDateEpoch + TimeUnit.DAYS.toMillis(cumulativeDays.toLong())
            )
        }
        val baseHadLabor = baseDraft.lineItems.any { it.category == LineItemCategory.LABOR }
        val resolvedLaborFee = when {
            combinedItems.any { it.category == LineItemCategory.LABOR } ->
                combinedItems.filter { it.category == LineItemCategory.LABOR }.sumOf { it.totalPrice }
            baseHadLabor -> 0.0
            else -> baseDraft.laborFee
        }
        val currentTakeoff = _builderState.value.lengthTakeoffEntries
        val takeoffSummary = computeLengthDimensionSummary(currentTakeoff)
        val mergedDimSummary = if (takeoffSummary.totalLengthMeters > 0.0 && currentTakeoff.isNotEmpty() && state.draftingMode == QuoteDraftingMode.AUTO) {
            val baseDim = baseDraft.dimensionSummary
            val formattedTotal = String.format(java.util.Locale.US, "%.2f m (%.1f ft)", takeoffSummary.totalLengthMeters, takeoffSummary.totalLengthFeet)
            if (baseDim.contains("Total Length:")) baseDim else "$baseDim • Total Length: $formattedTotal [${takeoffSummary.breakdownText}]"
        } else {
            baseDraft.dimensionSummary
        }
        val combinedDraft = baseDraft.copy(
            lineItems = combinedItems,
            stages = adjustedStages,
            laborFee = resolvedLaborFee,
            dimensionSummary = mergedDimSummary
        )
        _builderState.update { it.copy(editableDraft = combinedDraft) }
    }

    private fun itemOverrideKey(item: LineItemDraft): String = "${item.category.name}|${item.stageOrder}|${item.name}"

    private fun resolveStableKey(item: LineItemDraft): String =
        if (item.id.startsWith("stable::")) item.id.removePrefix("stable::") else itemOverrideKey(item)

    fun saveCurrentQuote(
        session: UserSession,
        authoritativeNowEpoch: Long = System.currentTimeMillis(),
        clockTampered: Boolean = false,
        saveAsNewCopy: Boolean = false
    ) {
        val state = _builderState.value
        if (state.isSaving) return
        val targetExistingId = if (saveAsNewCopy) 0L else (state.editingQuoteId ?: 0L)
        val isRevision = targetExistingId > 0L

        val blockReason = session.blockReason(authoritativeNowEpoch, clockTampered)
        val blockedForSave = if (isRevision) {
            blockReason == com.example.data.local.SubscriptionBlockReason.SUSPENDED ||
                blockReason == com.example.data.local.SubscriptionBlockReason.CLOCK_TAMPERED ||
                blockReason == com.example.data.local.SubscriptionBlockReason.DAYS_EXPIRED
        } else {
            blockReason != com.example.data.local.SubscriptionBlockReason.NONE
        }
        if (blockedForSave) {
            _toastMessage.value = when (blockReason) {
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
        if (!session.supportsTrade(state.selectedTrade)) {
            _toastMessage.value = "${state.selectedTrade.shortTitle} is not enabled on your subscription plan."
            return
        }
        val draft = state.editableDraft ?: return
        if (state.clientName.isBlank()) {
            _builderState.update { it.copy(builderStepIndex = 2) }
            _toastMessage.value = "Please enter the client's name."
            return
        }
        if (state.draftingMode == QuoteDraftingMode.MANUAL && draft.lineItems.isEmpty() && draft.logisticsFee <= 0.0) {
            _toastMessage.value = "Add at least one workmanship, material, or service row before saving."
            return
        }
        viewModelScope.launch {
            _builderState.update { it.copy(isSaving = true) }
            val resolvedTitle = if (saveAsNewCopy && state.editingQuoteId != null && !state.title.contains("(Copy)", ignoreCase = true)) {
                "${state.title.ifBlank { draft.tradeType.shortTitle }} (Copy)"
            } else {
                state.title
            }
            val result = repository.saveQuoteFromDraft(
                session = session,
                title = resolvedTitle,
                clientName = state.clientName,
                clientPhone = state.clientPhone,
                clientAddress = state.clientAddress,
                selectedCustomerId = state.selectedCustomerId,
                selectedProjectId = state.selectedProjectId,
                projectStartDateEpoch = state.projectStartDateEpoch,
                notes = state.notes,
                draft = draft,
                existingQuoteId = targetExistingId,
                authoritativeNowEpoch = authoritativeNowEpoch,
                clockTampered = clockTampered
            )
            result.fold(
                onSuccess = { savedId ->
                    _builderState.update {
                        it.copy(
                            isSaving = false,
                            savedQuoteId = savedId,
                            lastSaveWasRevision = isRevision
                        )
                    }
                    _toastMessage.value = if (isRevision) {
                        "Updated ${state.editingQuoteNumber ?: "quotation"} in place."
                    } else {
                        "Quotation & project saved locally to device."
                    }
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
        startDateEpoch: Long = System.currentTimeMillis(),
        status: String = "PLANNING"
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
                    status = status.ifBlank { "PLANNING" },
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

    fun createProjectQuickInBuilder(
        ownerUserId: String,
        title: String,
        siteAddress: String,
        tradeCategory: TradeType,
        description: String,
        customerId: Long?,
        startDateEpoch: Long,
        status: String = "PLANNING",
        allowedTrades: List<TradeType> = TradeType.entries
    ) {
        if (title.isBlank()) {
            _toastMessage.value = "Project title is required."
            return
        }
        viewModelScope.launch {
            val currentTrade = _builderState.value.selectedTrade
            val resolvedTrade = if (allowedTrades.isEmpty() || tradeCategory in allowedTrades) tradeCategory else currentTrade
            val id = repository.upsertProject(
                ProjectEntity(
                    ownerUserId = ownerUserId,
                    customerId = customerId,
                    title = title.trim(),
                    siteAddress = siteAddress.trim(),
                    tradeCategory = resolvedTrade.name,
                    description = description.trim(),
                    status = status.ifBlank { "PLANNING" },
                    startDateEpoch = startDateEpoch
                )
            )
            updateBuilder {
                it.copy(
                    selectedProjectId = id,
                    selectedTrade = resolvedTrade,
                    title = title.trim(),
                    clientAddress = siteAddress.trim().ifBlank { it.clientAddress },
                    selectedCustomerId = customerId ?: it.selectedCustomerId,
                    projectStartDateEpoch = startDateEpoch
                )
            }
            _toastMessage.value = "Project \"${title.trim()}\" created & linked to quote."
        }
    }

    fun saveCustomerQuickInBuilder(
        ownerUserId: String,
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
            val newId = repository.upsertCustomerProfile(
                CustomerProfileEntity(
                    ownerUserId = ownerUserId,
                    fullName = fullName.trim(),
                    phone = phone.trim(),
                    email = email.trim(),
                    siteAddress = siteAddress.trim(),
                    companyOrLabel = companyOrLabel.trim(),
                    notes = notes.trim()
                )
            )
            _builderState.update {
                it.copy(
                    selectedCustomerId = newId,
                    clientName = fullName.trim(),
                    clientPhone = phone.trim(),
                    clientAddress = siteAddress.trim().ifBlank { it.clientAddress }
                )
            }
            _toastMessage.value = "Client \"${fullName.trim()}\" saved & selected."
        }
    }

    fun addAndSelectQuickServiceInBuilder(
        ownerUserId: String,
        name: String,
        tradeCategory: TradeType,
        description: String,
        unitLabel: String,
        unitPriceNgn: Double,
        estimatedDays: Int = 1,
        unitQuantity: Double = 1.0,
        tradeCategoryKey: String = tradeCategory.name
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val newId = repository.addCustomArtisanService(
                ownerUserId = ownerUserId,
                name = name,
                tradeCategory = normalizeCatalogCategory(tradeCategoryKey.ifBlank { tradeCategory.catalogCategory() }),
                description = description,
                unitLabel = unitLabel,
                unitPriceNgn = unitPriceNgn,
                estimatedDays = estimatedDays,
                unitQuantity = unitQuantity
            )
            val safeBatch = unitQuantity.coerceAtLeast(1.0)
            val cleanUnit = unitLabel.trim().ifBlank { "service" }
            val formattedUnit = if (safeBatch > 1.0) {
                "${Formatters.formatQty(safeBatch)}-$cleanUnit lot"
            } else cleanUnit
            _builderState.update { state ->
                state.copy(
                    selectedServices = state.selectedServices + SelectedArtisanService(
                        serviceId = newId,
                        name = name.trim(),
                        description = description.trim(),
                        unitLabel = formattedUnit,
                        unitPrice = unitPriceNgn.coerceAtLeast(0.0),
                        quantity = 1.0
                    )
                )
            }
            recalculateDraft()
            _toastMessage.value = "Added & attached service: ${name.trim()}"
        }
    }

    fun startNewQuoteForCustomer(
        customer: CustomerProfileEntity,
        tradeType: TradeType,
        mode: QuoteExecutionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
        workCategory: QuoteWorkCategory = QuoteWorkCategory.CONSTRUCTION
    ) {
        startNewQuote(tradeType = tradeType, project = null, mode = mode, workCategory = workCategory)
        selectSavedCustomer(customer)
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

    fun updateSavedQuoteHeaderAndLogistics(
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
        viewModelScope.launch {
            repository.updateSavedQuoteHeaderAndLogistics(
                quotationId = quotationId,
                title = title,
                clientName = clientName,
                clientPhone = clientPhone,
                clientAddress = clientAddress,
                logisticsFee = logisticsFee,
                workerCount = workerCount,
                startDateEpoch = startDateEpoch,
                scopeSummary = scopeSummary,
                dimensionSummary = dimensionSummary,
                updateLinks = updateLinks,
                newProjectId = newProjectId,
                newCustomerId = newCustomerId
            )
            _toastMessage.value = "Quotation details & transport updated."
        }
    }

    fun updateSavedStageDuration(quotationId: Long, stageId: Long, newDurationDays: Int) {
        viewModelScope.launch {
            repository.updateSavedStageDuration(quotationId, stageId, newDurationDays)
            _toastMessage.value = "Stage schedule recalculated."
        }
    }

    fun updateSavedStageDetails(
        quotationId: Long,
        stageId: Long,
        newStageName: String,
        newDurationDays: Int,
        newMilestonePercent: Int
    ) {
        viewModelScope.launch {
            repository.updateSavedStageDetails(
                quotationId = quotationId,
                stageId = stageId,
                newStageName = newStageName,
                newDurationDays = newDurationDays,
                newMilestonePercent = newMilestonePercent
            )
            _toastMessage.value = "Work stage & finish dates updated."
        }
    }

    fun updateSavedLineItem(
        quotationId: Long,
        itemId: Long,
        newQuantity: Double,
        newUnitPrice: Double,
        newName: String? = null,
        newSpecification: String? = null,
        newUnit: String? = null,
        newCategory: LineItemCategory? = null,
        newStageOrder: Int? = null,
        newStageName: String? = null
    ) {
        viewModelScope.launch {
            repository.updateSavedLineItem(
                quotationId = quotationId,
                itemId = itemId,
                newQuantity = newQuantity,
                newUnitPrice = newUnitPrice,
                newName = newName,
                newSpecification = newSpecification,
                newUnit = newUnit,
                newCategory = newCategory,
                newStageOrder = newStageOrder,
                newStageName = newStageName
            )
            _toastMessage.value = "Line item & quotation total updated."
        }
    }

    fun addSavedLineItem(
        quotationId: Long,
        category: LineItemCategory,
        name: String,
        specification: String,
        quantity: Double,
        unit: String,
        unitPrice: Double,
        stageOrder: Int,
        stageName: String
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.addSavedLineItem(
                quotationId = quotationId,
                category = category,
                name = name,
                specification = specification,
                quantity = quantity,
                unit = unit,
                unitPrice = unitPrice,
                stageOrder = stageOrder,
                stageName = stageName
            )
            _toastMessage.value = "Added line item: ${name.trim()}"
        }
    }

    fun addSavedLineItemFromMarket(
        quotationId: Long,
        product: com.example.domain.model.DirectoryMarketProduct,
        stageOrder: Int = 1,
        stageName: String = "Materials & Supply"
    ) {
        val spec = listOf(product.category, product.brandOrSpec, product.description)
            .filter { it.isNotBlank() }
            .joinToString(" • ")
            .take(160)
        viewModelScope.launch {
            repository.addSavedLineItem(
                quotationId = quotationId,
                category = LineItemCategory.MATERIAL,
                name = product.name,
                specification = spec,
                quantity = product.minOrderQuantity.coerceAtLeast(1).toDouble(),
                unit = product.unitLabel.ifBlank { "unit" },
                unitPrice = product.priceNgn,
                stageOrder = stageOrder,
                stageName = stageName,
                sellerUserId = product.sellerUserId,
                sellerName = product.sellerBusinessName.ifBlank { "Verified Seller" },
                sellerShopNumber = product.shopNumber.takeIf { it.isNotBlank() },
                sellerProductUid = product.productUid,
                isPriceNegotiable = product.isNegotiable,
                sellerRating = product.effectiveRating.takeIf { it > 0.0 }
            )
            val negTag = if (product.isNegotiable) "Negotiable" else "Fixed Price"
            _toastMessage.value = "Added ${product.name} from ${product.sellerDisplayWithShop} ($negTag)"
        }
    }

    fun deleteSavedLineItem(quotationId: Long, itemId: Long) {
        viewModelScope.launch {
            repository.deleteSavedLineItem(quotationId, itemId)
            _toastMessage.value = "Line item removed & total updated."
        }
    }

    fun deleteQuote(quoteId: Long) {
        viewModelScope.launch {
            repository.deleteQuotation(quoteId)
            _toastMessage.value = "Quotation deleted."
        }
    }

    fun generatePdfForSelected(
        context: Context,
        session: UserSession?,
        pdfStyle: PdfStylePreset = PdfStylePreset.CLASSIC_SLATE,
        onReady: ((File) -> Unit)? = null
    ) {
        val quoteId = _selectedQuote.value?.quotation?.id ?: return
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                QuotationPdfPrintService.generatePdfFromRoom(context, quoteId, session, pdfStyle)
            }
            if (file != null) {
                _generatedPdf.value = file
                _toastMessage.value = "PDF ready (${pdfStyle.shortLabel}): ${file.name}"
                onReady?.invoke(file)
            } else {
                _toastMessage.value = "Could not load quotation from local database."
            }
        }
    }

    fun savePdfToDevice(
        context: Context,
        session: UserSession?,
        pdfStyle: PdfStylePreset = PdfStylePreset.CLASSIC_SLATE
    ) {
        val quote = _selectedQuote.value?.quotation ?: return
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                val pdf = QuotationPdfPrintService.generatePdfFromRoom(context, quote.id, session, pdfStyle)
                    ?: return@withContext Result.failure<String>(IllegalStateException("Quotation not found."))
                _generatedPdf.value = pdf
                val safeRef = quote.quoteNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
                QuotePdfGenerator.saveExportToDevicePublicFolder(
                    context = context,
                    sourceFile = pdf,
                    displayFileName = "$safeRef.pdf",
                    mimeType = "application/pdf"
                )
            }
            res.fold(
                onSuccess = { msg -> _toastMessage.value = msg },
                onFailure = { err -> _toastMessage.value = err.message ?: "Failed to save PDF." }
            )
        }
    }

    fun printSelectedQuote(
        context: Context,
        session: UserSession?,
        pdfStyle: PdfStylePreset = PdfStylePreset.CLASSIC_SLATE
    ) {
        val quote = _selectedQuote.value?.quotation ?: return
        val brandingTitle = if (session != null && !session.isAdmin) session.businessName else quote.businessName
        val started = QuotationPdfPrintService.printEstimateFromRoom(
            context = context,
            quotationId = quote.id,
            activeSession = session,
            fallbackTitle = "$brandingTitle ${quote.quoteNumber}",
            pdfStyle = pdfStyle
        )
        if (!started) {
            _toastMessage.value = "Android Print Service is unavailable on this device."
        }
    }

    fun generateMergedPdf(
        context: Context,
        orderedQuotes: List<QuotationWithDetails>,
        mergedTitle: String,
        mergedNotes: String,
        session: UserSession?,
        pdfStyle: PdfStylePreset = PdfStylePreset.CLASSIC_SLATE,
        onReady: ((File) -> Unit)? = null
    ) {
        if (orderedQuotes.isEmpty()) {
            _toastMessage.value = "Select at least one quotation to merge."
            return
        }
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    QuotePdfGenerator.generateMergedPdf(
                        context = context,
                        orderedQuotes = orderedQuotes,
                        mergedTitle = mergedTitle,
                        mergedNotes = mergedNotes,
                        activeSession = session,
                        pdfStyle = pdfStyle
                    )
                }
            }
            res.fold(
                onSuccess = { file ->
                    _mergedPdfFile.value = file
                    _toastMessage.value = "Merged ${orderedQuotes.size} quotation(s) (${pdfStyle.shortLabel} style)."
                    onReady?.invoke(file)
                },
                onFailure = { err ->
                    _toastMessage.value = err.message ?: "Failed to build merged PDF."
                }
            )
        }
    }

    fun saveMergedPdfToDevice(
        context: Context,
        orderedQuotes: List<QuotationWithDetails>,
        mergedTitle: String,
        mergedNotes: String,
        session: UserSession?,
        pdfStyle: PdfStylePreset = PdfStylePreset.CLASSIC_SLATE
    ) {
        if (orderedQuotes.isEmpty()) {
            _toastMessage.value = "Select at least one quotation to merge."
            return
        }
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val file = QuotePdfGenerator.generateMergedPdf(
                        context = context,
                        orderedQuotes = orderedQuotes,
                        mergedTitle = mergedTitle,
                        mergedNotes = mergedNotes,
                        activeSession = session,
                        pdfStyle = pdfStyle
                    )
                    _mergedPdfFile.value = file
                    val safeName = mergedTitle
                        .replace(Regex("[^A-Za-z0-9_-]"), "_")
                        .ifBlank { "Consolidated_Bill" }
                    QuotePdfGenerator.saveExportToDevicePublicFolder(
                        context = context,
                        sourceFile = file,
                        displayFileName = "${safeName}_Final_Bill.pdf",
                        mimeType = "application/pdf"
                    ).getOrThrow()
                }
            }
            res.fold(
                onSuccess = { msg -> _toastMessage.value = msg },
                onFailure = { err -> _toastMessage.value = err.message ?: "Failed saving merged PDF." }
            )
        }
    }

    fun printMergedPdf(
        context: Context,
        orderedQuotes: List<QuotationWithDetails>,
        mergedTitle: String,
        mergedNotes: String,
        session: UserSession?,
        pdfStyle: PdfStylePreset = PdfStylePreset.CLASSIC_SLATE
    ) {
        generateMergedPdf(
            context = context,
            orderedQuotes = orderedQuotes,
            mergedTitle = mergedTitle,
            mergedNotes = mergedNotes,
            session = session,
            pdfStyle = pdfStyle
        ) { file ->
            val started = QuotationPdfPrintService.printPdfFile(
                context = context,
                pdfFile = file,
                jobTitle = mergedTitle.ifBlank { "SiteSabi Consolidated Bill" }
            )
            if (!started) {
                _toastMessage.value = "Android Print Service is unavailable on this device."
            }
        }
    }

    fun updateMarketRate(
        rate: MaterialRateEntity,
        newPrice: Double,
        newUnitQuantity: Double = 1.0,
        newLabel: String? = null,
        newCategory: String? = null,
        newUnit: String? = null
    ) {
        val updated = rate.copy(
            label = if (rate.isCustom) newLabel?.trim()?.takeIf { it.isNotBlank() } ?: rate.label else rate.label,
            category = if (rate.isCustom) {
                normalizeCatalogCategory(newCategory?.trim()?.takeIf { it.isNotBlank() } ?: rate.category)
            } else rate.category,
            unit = if (rate.isCustom) newUnit?.trim()?.takeIf { it.isNotBlank() } ?: rate.unit else rate.unit,
            unitPriceNgn = newPrice.coerceAtLeast(0.0),
            unitQuantity = newUnitQuantity.coerceAtLeast(1.0)
        )
        viewModelScope.launch {
            repository.updateMarketRate(updated)
            _toastMessage.value = "Updated ${updated.label}"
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
            repository.addCustomMaterial(
                ownerUserId = ownerUserId,
                label = label,
                category = normalizeCatalogCategory(category),
                unit = unit,
                unitPriceNgn = unitPriceNgn,
                unitQuantity = unitQuantity
            )
            _toastMessage.value = "Added custom material: $label"
        }
    }

    fun deleteCustomMaterial(rateKey: String) {
        viewModelScope.launch {
            repository.deleteCustomMaterial(rateKey)
            _toastMessage.value = "Removed custom material."
        }
    }

    fun updateArtisanServicePrice(
        service: ArtisanServiceEntity,
        newPrice: Double,
        newUnitQuantity: Double = 1.0,
        newName: String? = null,
        newTradeCategory: String? = null,
        newDescription: String? = null,
        newUnitLabel: String? = null,
        newEstimatedDays: Int? = null
    ) {
        val updated = service.copy(
            name = if (service.isCustom) newName?.trim()?.takeIf { it.isNotBlank() } ?: service.name else service.name,
            tradeCategory = if (service.isCustom) {
                normalizeCatalogCategory(newTradeCategory?.trim()?.takeIf { it.isNotBlank() } ?: service.tradeCategory)
            } else service.tradeCategory,
            description = newDescription?.trim() ?: service.description,
            unitLabel = if (service.isCustom) newUnitLabel?.trim()?.takeIf { it.isNotBlank() } ?: service.unitLabel else service.unitLabel,
            unitPriceNgn = newPrice.coerceAtLeast(0.0),
            unitQuantity = newUnitQuantity.coerceAtLeast(1.0),
            estimatedDays = (newEstimatedDays ?: service.estimatedDays).coerceIn(1, 365)
        )
        viewModelScope.launch {
            repository.saveArtisanService(updated)
            _toastMessage.value = "Updated service: ${updated.name}"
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
                tradeCategory = normalizeCatalogCategory(tradeCategory),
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
