package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.ArtisanServiceEntity
import com.example.data.local.CustomerProfileEntity
import com.example.data.local.MaterialRateEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.ProjectWithQuotations
import com.example.data.local.QuotationWithDetails
import com.example.data.local.UserSession
import com.example.data.repository.QuotationRepository
import com.example.domain.calculator.QuotationCalculator
import com.example.domain.model.*
import com.example.pdf.QuotationPdfPrintService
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
    val selectedServices: List<SelectedArtisanService> = emptyList(),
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
                    list.associate { it.rateKey to it.unitPriceNgn }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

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
            ratesMapFlow.collect {
                recalculateDraft()
            }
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

    fun startNewQuote(tradeType: TradeType, project: ProjectEntity? = null) {
        val defaultLogistics = when (tradeType) {
            TradeType.ALUMINUM -> 25000.0
            TradeType.WELDING -> 30000.0
            TradeType.BLOCKWORK -> 45000.0
            TradeType.ROOFING_WOOD -> 35000.0
        }
        _builderState.value = QuoteBuilderState(
            selectedTrade = tradeType,
            selectedProjectId = project?.id,
            selectedCustomerId = project?.customerId,
            title = project?.title.orEmpty(),
            clientAddress = project?.siteAddress.orEmpty(),
            projectStartDateEpoch = project?.startDateEpoch ?: System.currentTimeMillis(),
            workerCount = tradeType.defaultWorkers,
            logisticsFee = defaultLogistics
        )
        recalculateDraft()
    }

    fun updateBuilder(transform: (QuoteBuilderState) -> QuoteBuilderState) {
        _builderState.update(transform)
        recalculateDraft()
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
            _builderState.update { it.copy(selectedProjectId = null) }
            return
        }
        val p = project.project
        val customer = project.customerProfile
        val trade = TradeType.entries.find { it.name == p.tradeCategory } ?: _builderState.value.selectedTrade
        _builderState.update {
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
        recalculateDraft()
    }

    fun toggleArtisanService(service: ArtisanServiceEntity) {
        _builderState.update { state ->
            val exists = state.selectedServices.any { it.serviceId == service.id }
            val updated = if (exists) {
                state.selectedServices.filterNot { it.serviceId == service.id }
            } else {
                state.selectedServices + SelectedArtisanService(
                    serviceId = service.id,
                    name = service.name,
                    description = service.description,
                    unitLabel = service.unitLabel,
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
            val updatedItems = currentDraft.lineItems.map { item ->
                if (item.id == itemId) {
                    item.copy(quantity = newQty.coerceAtLeast(0.0), unitPrice = newUnitPrice.coerceAtLeast(0.0))
                } else item
            }
            state.copy(editableDraft = currentDraft.copy(lineItems = updatedItems))
        }
    }

    fun updateStageDuration(stageId: String, newDays: Int) {
        _builderState.update { state ->
            val currentDraft = state.editableDraft ?: return@update state
            var cumulativeDays = 0
            val updatedStages = currentDraft.stages.map { stage ->
                val days = if (stage.id == stageId) newDays.coerceIn(1, 180) else stage.durationDays
                cumulativeDays += days
                stage.copy(
                    durationDays = days,
                    estimatedCompletionEpoch = state.projectStartDateEpoch + TimeUnit.DAYS.toMillis(cumulativeDays.toLong())
                )
            }
            state.copy(editableDraft = currentDraft.copy(stages = updatedStages))
        }
    }

    fun recalculateDraft() {
        val state = _builderState.value
        val rates = ratesMapFlow.value
        val baseDraft = when (state.selectedTrade) {
            TradeType.ALUMINUM -> QuotationCalculator.calculateAluminum(
                config = state.aluminumConfig,
                rates = rates,
                startDateEpoch = state.projectStartDateEpoch,
                workerCount = state.workerCount,
                customLaborFee = state.customLaborFee,
                logisticsFee = state.logisticsFee
            )
            TradeType.WELDING -> QuotationCalculator.calculateWelding(
                config = state.weldingConfig,
                rates = rates,
                startDateEpoch = state.projectStartDateEpoch,
                workerCount = state.workerCount,
                customLaborFee = state.customLaborFee,
                logisticsFee = state.logisticsFee
            )
            TradeType.BLOCKWORK -> QuotationCalculator.calculateBlockwork(
                config = state.blockworkConfig,
                rates = rates,
                startDateEpoch = state.projectStartDateEpoch,
                workerCount = state.workerCount,
                customLaborFee = state.customLaborFee,
                logisticsFee = state.logisticsFee
            )
            TradeType.ROOFING_WOOD -> QuotationCalculator.calculateRoofingWood(
                config = state.roofingWoodConfig,
                rates = rates,
                startDateEpoch = state.projectStartDateEpoch,
                workerCount = state.workerCount,
                customLaborFee = state.customLaborFee,
                logisticsFee = state.logisticsFee
            )
        }
        val serviceItems = state.selectedServices.map { svc ->
            LineItemDraft(
                id = "svc_${svc.serviceId}",
                category = LineItemCategory.SERVICE,
                name = svc.name,
                specification = svc.description.ifBlank { "Artisan / Engineering Service" },
                quantity = svc.quantity,
                unit = svc.unitLabel,
                unitPrice = svc.unitPrice
            )
        }
        val combinedDraft = baseDraft.copy(lineItems = baseDraft.lineItems + serviceItems)
        _builderState.update { it.copy(editableDraft = combinedDraft) }
    }

    fun saveCurrentQuote(session: UserSession) {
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
                draft = draft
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
        description: String
    ) {
        if (title.isBlank()) {
            _toastMessage.value = "Project title is required."
            return
        }
        viewModelScope.launch {
            repository.upsertProject(
                ProjectEntity(
                    ownerUserId = ownerUserId,
                    title = title.trim(),
                    siteAddress = siteAddress.trim(),
                    tradeCategory = tradeCategory.name,
                    description = description.trim()
                )
            )
            _toastMessage.value = "Project saved to local Room database."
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

    fun observeDetail(quoteId: Long) {
        _generatedPdf.value = null
        viewModelScope.launch {
            repository.observeQuotationById(quoteId).collect { details ->
                _selectedQuote.value = details
            }
        }
    }

    fun updateQuoteStatus(quoteId: Long, status: String) {
        viewModelScope.launch {
            repository.updateStatus(quoteId, status)
            _toastMessage.value = "Status updated to $status"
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

    fun updateMarketRate(rate: MaterialRateEntity, newPrice: Double) {
        viewModelScope.launch {
            repository.updateMarketRate(rate.copy(unitPriceNgn = newPrice.coerceAtLeast(0.0)))
            _toastMessage.value = "Updated ${rate.label}"
        }
    }

    fun addCustomMaterial(
        ownerUserId: String,
        label: String,
        category: String,
        unit: String,
        unitPriceNgn: Double
    ) {
        if (label.isBlank()) return
        viewModelScope.launch {
            repository.addCustomMaterial(ownerUserId, label, category, unit, unitPriceNgn)
            _toastMessage.value = "Added custom material: $label"
        }
    }

    fun deleteCustomMaterial(rateKey: String) {
        viewModelScope.launch {
            repository.deleteCustomMaterial(rateKey)
            _toastMessage.value = "Removed custom material."
        }
    }

    fun updateArtisanServicePrice(service: ArtisanServiceEntity, newPrice: Double) {
        viewModelScope.launch {
            repository.saveArtisanService(service.copy(unitPriceNgn = newPrice.coerceAtLeast(0.0)))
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
        estimatedDays: Int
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
                estimatedDays = estimatedDays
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
