// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ArtisanServiceEntity
import com.example.data.local.CustomerProfileEntity
import com.example.data.local.MaterialRateEntity
import com.example.data.local.ProjectWithQuotations
import com.example.data.local.UserSession
import com.example.domain.model.LineItemCategory
import com.example.domain.model.LineItemDraft
import com.example.domain.model.ManualDraftRow
import com.example.domain.model.PractitionerTier
import com.example.domain.model.QuoteDraftingMode
import com.example.domain.model.QuoteExecutionMode
import com.example.domain.model.QuoteWorkCategory
import com.example.domain.model.StageEstimateDraft
import com.example.domain.model.TradeType
import com.example.domain.model.isMaterialCategoryAllowed
import com.example.domain.model.isServiceCategoryAllowed
import com.example.domain.model.normalizeCatalogCategory
import com.example.domain.model.tradeForCatalogCategory
import com.example.ui.components.AddCustomLineItemDialog
import com.example.ui.components.DatePickerField
import com.example.ui.components.EditLineItemFlexibleDialog
import com.example.ui.components.FlexibleLengthCalculatorCard
import com.example.ui.components.PaymentTermsPresetStrip
import com.example.ui.components.QuickSiteServiceDialog
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.QuoteBuilderState
import com.example.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuoteBuilderScreen(
    session: UserSession,
    state: QuoteBuilderState,
    savedCustomers: List<CustomerProfileEntity>,
    savedProjects: List<ProjectWithQuotations>,
    availableServices: List<ArtisanServiceEntity>,
    onBack: () -> Unit,
    onSelectTrade: (TradeType) -> Unit,
    onSelectCustomer: (CustomerProfileEntity) -> Unit,
    onSelectProject: (ProjectWithQuotations?) -> Unit,
    onToggleService: (ArtisanServiceEntity) -> Unit,
    onUpdateServiceQty: (Long, Double) -> Unit,
    onUpdateState: ((QuoteBuilderState) -> QuoteBuilderState) -> Unit,
    onEditLineItem: (String, Double, Double) -> Unit,
    onEditStageDays: (String, Int) -> Unit,
    onSave: () -> Unit,
    onEditLineItemDetails: (String, String?, String?, Double, String?, Double) -> Unit = { id, _, _, q, _, r ->
        onEditLineItem(id, q, r)
    },
    onAddCustomLineItem: (LineItemCategory, String, String, Double, String, Double, Int, String) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onRemoveLineItem: (LineItemDraft) -> Unit = {},
    onResetLineItem: (LineItemDraft) -> Unit = {},
    onRestoreExcludedItems: () -> Unit = {},
    onRecalculateFromMeasurements: () -> Unit = {},
    onApplyTotalLength: () -> Unit = {},
    onQuickCreateCustomer: (String, String, String, String, String, String) -> Unit = { _, _, _, _, _, _ -> },
    onQuickCreateProject: (String, String, TradeType, String, Long?, Long) -> Unit = { _, _, _, _, _, _ -> },
    onQuickAddService: (String, TradeType, String, String, Double, Int, Double) -> Unit = { _, _, _, _, _, _, _ -> },
    onSaveAsCopy: (() -> Unit)? = null,
    marketRates: List<MaterialRateEntity> = emptyList(),
    onSwitchDraftingMode: (QuoteDraftingMode, Boolean) -> Unit = { _, _ -> },
    onAddManualRow: (LineItemCategory) -> Unit = {},
    onUpdateManualRow: (String, (ManualDraftRow) -> ManualDraftRow) -> Unit = { _, _ -> },
    onRemoveManualRow: (String) -> Unit = {},
    onPickRateForManual: (MaterialRateEntity, Int) -> Unit = { _, _ -> },
    onPickServiceForManual: (ArtisanServiceEntity) -> Unit = {},
    onGuidedStepChange: (Int) -> Unit = {},
    onCompleteGuidedEntry: () -> Unit = {},
    onEditLineItemDetailsFull: (String, String?, String?, Double, String?, Double, LineItemCategory?, Int?, String?) -> Unit = { id, n, s, q, u, r, _, _, _ ->
        onEditLineItemDetails(id, n, s, q, u, r)
    },
    onEditStageDetails: (Int, String, Int, Int) -> Unit = { _, _, _, _ -> },
    onQuickCreateProjectWithStatus: ((String, String, TradeType, String, String, Long?, Long) -> Unit)? = null,
    onQuickAddServiceWithCategory: ((String, String, String, String, Double, Int, Double) -> Unit)? = null,
    onOpenMarketPicker: ((forManual: Boolean) -> Unit)? = null
) {
    val steps = remember(state.workCategory, state.executionMode, state.draftingMode) {
        autoGuideStepsFor(state.workCategory, state.executionMode, state.draftingMode)
    }
    val safeStepIndex = state.builderStepIndex.coerceIn(0, steps.lastIndex)
    val activeStep = steps[safeStepIndex]

    var editingItem by remember { mutableStateOf<LineItemDraft?>(null) }
    var editingDraftStage by remember { mutableStateOf<StageEstimateDraft?>(null) }
    var showAddCustomItemDialog by remember { mutableStateOf(false) }
    var showQuickClientDialog by remember { mutableStateOf(false) }
    var showQuickProjectDialog by remember { mutableStateOf(false) }
    var showQuickServiceDialog by remember { mutableStateOf(false) }
    var showQuickFinancialEditDialog by remember { mutableStateOf(false) }
    var servicesExpanded by remember { mutableStateOf(state.selectedServices.isNotEmpty()) }
    val scrollState = rememberScrollState()
    val enabledTrades = remember(session) { session.enabledTrades() }
    val includeGeneralEngineering = session.isAdmin || enabledTrades.size == TradeType.entries.size
    val allowedMarketRates = remember(marketRates, enabledTrades, session.userId, state.selectedTrade) {
        marketRates
            .filter { rate ->
                isMaterialCategoryAllowed(
                    rawCategory = rate.category,
                    enabledTrades = enabledTrades,
                    isUserCustomUnscoped = rate.isCustom && rate.ownerUserId == session.userId
                )
            }
            .sortedByDescending { tradeForCatalogCategory(it.category) == state.selectedTrade }
    }
    val allowedServices = remember(availableServices, enabledTrades, includeGeneralEngineering, session.userId, state.selectedTrade) {
        availableServices
            .filter { svc ->
                isServiceCategoryAllowed(
                    rawCategory = svc.tradeCategory,
                    enabledTrades = enabledTrades,
                    includeGeneralEngineering = includeGeneralEngineering,
                    isUserCustomUnscoped = svc.isCustom && svc.ownerUserId == session.userId
                )
            }
            .sortedByDescending { tradeForCatalogCategory(it.tradeCategory) == state.selectedTrade }
    }
    val isRevising = state.editingQuoteId != null
    val isManualMode = state.draftingMode == QuoteDraftingMode.MANUAL

    LaunchedEffect(steps.size, state.builderStepIndex) {
        if (state.builderStepIndex > steps.lastIndex) {
            onUpdateState { it.copy(builderStepIndex = steps.lastIndex) }
        }
    }

    val handleGuidedOrBuilderBack: () -> Unit = {
        when {
            state.showGuidedEntry -> {
                if (state.guidedStep >= 1 && enabledTrades.size > 1) {
                    onGuidedStepChange(0)
                } else {
                    onBack()
                }
            }
            safeStepIndex > 0 -> {
                onUpdateState { it.copy(builderStepIndex = (safeStepIndex - 1).coerceAtLeast(0)) }
            }
            !isRevising -> {
                onUpdateState {
                    it.copy(
                        showGuidedEntry = true,
                        guidedStep = 1
                    )
                }
            }
            else -> onBack()
        }
    }

    val handleGuidedOrBuilderNext: () -> Unit = {
        when {
            state.showGuidedEntry -> {
                if (state.guidedStep == 0) {
                    onGuidedStepChange(1)
                } else {
                    onCompleteGuidedEntry()
                }
            }
            safeStepIndex < steps.lastIndex -> {
                onUpdateState { it.copy(builderStepIndex = (safeStepIndex + 1).coerceAtMost(steps.lastIndex)) }
            }
        }
    }

    BackHandler(enabled = state.showGuidedEntry || !isRevising || safeStepIndex > 0) {
        handleGuidedOrBuilderBack()
    }

    LaunchedEffect(safeStepIndex, state.draftingMode, state.showGuidedEntry, state.guidedStep) {
        scrollState.scrollTo(0)
    }

    LaunchedEffect(enabledTrades, state.selectedTrade) {
        if (state.selectedTrade !in enabledTrades && enabledTrades.isNotEmpty()) {
            onSelectTrade(enabledTrades.first())
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (isRevising) "Revise ${state.editingQuoteNumber ?: "Quote"}" else "Draft Quotation",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (state.showGuidedEntry) {
                                if (state.guidedStep == 0) "Select Work Vertical" else "${state.selectedTrade.shortTitle} • Input Method"
                            } else {
                                state.selectedTrade.shortTitle
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = handleGuidedOrBuilderBack,
                        modifier = Modifier.testTag("builder_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (!state.showGuidedEntry) {
                        IconButton(
                            onClick = {
                                onUpdateState {
                                    it.copy(
                                        showGuidedEntry = true,
                                        guidedStep = if (enabledTrades.size <= 1) 1 else 0
                                    )
                                }
                            },
                            modifier = Modifier.testTag("reopen_quick_guide_btn")
                        ) {
                            Icon(Icons.Default.Tune, contentDescription = "Change vertical or mode")
                        }
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 6.dp,
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (state.showGuidedEntry) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = if (state.guidedStep == 0) "VERTICAL" else state.selectedTrade.shortTitle.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (state.guidedStep == 0) "Pick Trade" else state.draftingMode.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = handleGuidedOrBuilderBack,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("builder_prev_btn")
                                ) {
                                    Text("Back")
                                }
                                Button(
                                    onClick = handleGuidedOrBuilderNext,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("builder_next_btn")
                                ) {
                                    Text("Next", maxLines = 1)
                                    Spacer(Modifier.width(6.dp))
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    } else {
                        val grandTotal = state.editableDraft?.grandTotal ?: 0.0
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f, fill = false).padding(end = 8.dp)) {
                                Text(
                                    text = "TOTAL QUOTE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = Formatters.formatNaira(grandTotal),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = handleGuidedOrBuilderBack,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("builder_prev_btn")
                                ) {
                                    Text("Back")
                                }
                                if (safeStepIndex < steps.lastIndex) {
                                    Button(
                                        onClick = handleGuidedOrBuilderNext,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("builder_next_btn")
                                    ) {
                                        Text(autoNextButtonLabel(steps, safeStepIndex), maxLines = 1)
                                        Spacer(Modifier.width(6.dp))
                                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                } else {
                                    if (isRevising && onSaveAsCopy != null && !session.isAdmin && session.hasRemainingQuoteCapacity()) {
                                        OutlinedButton(
                                            onClick = onSaveAsCopy,
                                            enabled = !state.isSaving,
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("save_quote_copy_button")
                                        ) {
                                            Text("Save Copy")
                                        }
                                    }
                                    Button(
                                        onClick = { onSave() },
                                        enabled = !state.isSaving,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("save_quote_button")
                                    ) {
                                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (isRevising) "Update Quote" else "Save Quotation")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (state.showGuidedEntry) {
                    GuidedDraftWizardSection(
                        guidedStep = state.guidedStep,
                        enabledTrades = enabledTrades,
                        selectedTrade = state.selectedTrade,
                        draftingMode = state.draftingMode,
                        onSelectTradeAndNext = { trade ->
                            onSelectTrade(trade)
                            onGuidedStepChange(1)
                        },
                        onSelectDraftingModeAndNext = { mode ->
                            onSwitchDraftingMode(mode, false)
                            onCompleteGuidedEntry()
                        }
                    )
                } else {
                    if (isRevising) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = "Revising ${state.editingQuoteNumber ?: "saved quote"} in place",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = when {
                                            isManualMode -> "Entered rows preserved (does not use another quote slot)."
                                            state.duplicatedDraftBase != null -> "Saved line items preserved (does not use another quote slot)."
                                            else -> "Recalculating live from measurements."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                                if (!isManualMode && state.duplicatedDraftBase != null) {
                                    TextButton(
                                        onClick = onRecalculateFromMeasurements,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("builder_recalc_fresh_btn")
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Fresh Calc")
                                    }
                                }
                            }
                        }
                    }

                    // Compact Step-by-Step Progress Header for both Auto & Manual Calculate
                    val progressFraction = ((safeStepIndex + 1).toFloat() / steps.size.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "STEP ${safeStepIndex + 1} OF ${steps.size} • ${if (isManualMode) "MANUAL" else "AUTO"}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = state.selectedTrade.shortTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        Text(
                            text = activeStep.headline,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = activeStep.helperText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    when (activeStep) {
                        AutoGuideStep.EXECUTION_MODE -> BuilderExecutionModeCard(
                            executionMode = state.executionMode,
                            onSelect = { mode -> onUpdateState { it.copy(executionMode = mode) } }
                        )

                        AutoGuideStep.WORK_CATEGORY -> BuilderWorkCategoryCard(
                            workCategory = state.workCategory,
                            onSelect = { cat -> onUpdateState { it.copy(workCategory = cat) } }
                        )

                        AutoGuideStep.CLIENT_SITE -> BuilderStepOneClientCard(
                            state = state,
                            savedCustomers = savedCustomers,
                            savedProjects = savedProjects,
                            onSelectCustomer = onSelectCustomer,
                            onSelectProject = onSelectProject,
                            onQuickAddClient = { showQuickClientDialog = true },
                            onQuickAddProject = { showQuickProjectDialog = true },
                            onUpdateState = onUpdateState
                        )

                        AutoGuideStep.SPECS_AND_GRADE -> BuilderAutoTradeStepCard(
                            state = state,
                            subTabFilter = 0,
                            isMaintenance = false,
                            onUpdateState = onUpdateState
                        )

                        AutoGuideStep.MEASUREMENTS_AND_PHASES -> {
                            FlexibleLengthCalculatorCard(
                                entries = state.lengthTakeoffEntries,
                                tradeShortTitle = state.selectedTrade.shortTitle,
                                onEntriesChange = { updated ->
                                    onUpdateState { it.copy(lengthTakeoffEntries = updated) }
                                },
                                onApplyToTrade = onApplyTotalLength
                            )
                            BuilderAutoTradeStepCard(
                                state = state,
                                subTabFilter = 1,
                                isMaintenance = false,
                                onUpdateState = onUpdateState
                            )
                        }

                        AutoGuideStep.FAULTS_AND_SCOPE -> BuilderAutoTradeStepCard(
                            state = state,
                            subTabFilter = 0,
                            isMaintenance = true,
                            onUpdateState = onUpdateState
                        )

                        AutoGuideStep.CREW_SERVICES_TERMS -> BuilderAutoCrewAndTermsCard(
                            state = state,
                            availableServices = allowedServices,
                            servicesExpanded = servicesExpanded,
                            onToggleExpandServices = { servicesExpanded = !servicesExpanded },
                            onToggleService = onToggleService,
                            onUpdateServiceQty = onUpdateServiceQty,
                            onQuickAddService = { showQuickServiceDialog = true },
                            onUpdateState = onUpdateState
                        )

                        AutoGuideStep.REVIEW_AND_SAVE -> BuilderStepThreeReviewAndSave(
                            session = session,
                            state = state,
                            onJumpToClientStep = {
                                val clientIdx = steps.indexOf(AutoGuideStep.CLIENT_SITE).coerceAtLeast(0)
                                onUpdateState { it.copy(builderStepIndex = clientIdx) }
                            },
                            onEditLineItem = { editingItem = it },
                            onAddCustomLineItemClick = { showAddCustomItemDialog = true },
                            onOpenMarketPicker = onOpenMarketPicker?.let { opener -> { opener(false) } },
                            onRestoreExcludedItems = onRestoreExcludedItems,
                            onOpenQuickFinancialEdit = { showQuickFinancialEditDialog = true },
                            onEditStageDays = onEditStageDays,
                            onEditStageFull = { editingDraftStage = it }
                        )

                        AutoGuideStep.MANUAL_WORKMANSHIP,
                        AutoGuideStep.MANUAL_MATERIALS,
                        AutoGuideStep.MANUAL_SERVICES,
                        AutoGuideStep.MANUAL_ADJUSTMENTS,
                        AutoGuideStep.MANUAL_TRANSPORT_TERMS,
                        AutoGuideStep.MANUAL_REVIEW_SAVE -> ManualQuoteBuilderStepContent(
                            activeStep = activeStep,
                            state = state,
                            marketRates = allowedMarketRates,
                            availableServices = allowedServices,
                            onQuickAddService = { showQuickServiceDialog = true },
                            onUpdateState = onUpdateState,
                            onAddManualRow = onAddManualRow,
                            onUpdateManualRow = onUpdateManualRow,
                            onRemoveManualRow = onRemoveManualRow,
                            onPickRateForManual = onPickRateForManual,
                            onPickServiceForManual = onPickServiceForManual,
                            onEditStageDays = onEditStageDays,
                            onEditStageDetails = { editingDraftStage = it },
                            onJumpToClientStep = {
                                val clientIdx = steps.indexOf(AutoGuideStep.CLIENT_SITE).coerceAtLeast(0)
                                onUpdateState { it.copy(builderStepIndex = clientIdx) }
                            },
                            onShowMarketPicker = onOpenMarketPicker?.let { opener -> { opener(true) } }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }

    editingItem?.let { item ->
        val isCatalogOrBase = !item.id.startsWith("custom_") && !item.id.startsWith("svc_")
        val stableKey = item.id.removePrefix("stable::")
        val hasOverride = isCatalogOrBase && (
            state.lineItemOverrides.containsKey(stableKey) ||
                state.lineItemLabelOverrides.containsKey(stableKey)
            )
        val stageOptions = remember(state.editableDraft?.stages, item.stageOrder, item.stageName) {
            val base = state.editableDraft?.stages?.map { it.stageOrder to it.stageName }.orEmpty().toMutableList()
            if (base.none { it.first == 0 }) {
                base.add(0 to "Optional Site & Engineering Services")
            }
            if (base.none { it.first == item.stageOrder }) {
                base.add(item.stageOrder to item.stageName.ifBlank { "Stage ${item.stageOrder}" })
            }
            base
        }
        EditLineItemFlexibleDialog(
            title = "Adjust Line Item",
            initialName = item.name,
            initialSpecification = item.specification,
            initialQuantity = item.quantity,
            initialUnit = item.unit,
            initialUnitPrice = item.unitPrice,
            canResetOverride = hasOverride,
            initialCategory = item.category,
            categoryOptions = BUILDER_ITEM_CATEGORY_OPTIONS,
            initialStageOrder = item.stageOrder,
            stageOptions = stageOptions,
            onResetOverride = if (hasOverride) {
                {
                    onResetLineItem(item)
                    editingItem = null
                }
            } else null,
            onDelete = {
                onRemoveLineItem(item)
                editingItem = null
            },
            onDismiss = { editingItem = null },
            onApply = { newName, newSpec, newQty, newUnit, newRate ->
                onEditLineItemDetails(item.id, newName, newSpec, newQty, newUnit, newRate)
                editingItem = null
            },
            onApplyExtended = { newName, newSpec, newQty, newUnit, newRate, newCat, newStageOrder, newStageName ->
                onEditLineItemDetailsFull(item.id, newName, newSpec, newQty, newUnit, newRate, newCat, newStageOrder, newStageName)
                editingItem = null
            }
        )
    }

    editingDraftStage?.let { stage ->
        EditDraftStageDialog(
            stage = stage,
            onDismiss = { editingDraftStage = null },
            onSave = { newName, newDays, newMilestone ->
                onEditStageDetails(stage.stageOrder, newName, newDays, newMilestone)
                editingDraftStage = null
            }
        )
    }

    if (showAddCustomItemDialog) {
        val stageOptions = remember(state.editableDraft?.stages) {
            state.editableDraft?.stages?.map { it.stageOrder to it.stageName }.orEmpty()
        }
        AddCustomLineItemDialog(
            stageOptions = stageOptions,
            onDismiss = { showAddCustomItemDialog = false },
            onAdd = { cat, name, spec, qty, unit, rate, stageOrder, stageName ->
                onAddCustomLineItem(cat, name, spec, qty, unit, rate, stageOrder, stageName)
                showAddCustomItemDialog = false
            }
        )
    }

    if (showQuickClientDialog) {
        ClientEditorDialog(
            initial = null,
            onDismiss = { showQuickClientDialog = false },
            onSave = { name, phone, email, company, addr, notes ->
                onQuickCreateCustomer(name, phone, email, company, addr, notes)
                showQuickClientDialog = false
            }
        )
    }

    if (showQuickProjectDialog) {
        ProjectFormDialog(
            enabledTrades = enabledTrades,
            savedCustomers = savedCustomers,
            onDismiss = { showQuickProjectDialog = false },
            onSubmit = { title, addr, trade, desc, status, customerId, startEpoch ->
                if (onQuickCreateProjectWithStatus != null) {
                    onQuickCreateProjectWithStatus(title, addr, trade, desc, status, customerId, startEpoch)
                } else {
                    onQuickCreateProject(title, addr, trade, desc, customerId, startEpoch)
                }
                showQuickProjectDialog = false
            }
        )
    }

    if (showQuickServiceDialog) {
        QuickSiteServiceDialog(
            defaultTrade = state.selectedTrade,
            allowGeneralCategory = includeGeneralEngineering,
            onDismiss = { showQuickServiceDialog = false },
            onAdd = { name, trade, desc, unitLabel, price, days, batchQty ->
                onQuickAddService(name, trade, desc, unitLabel, price, days, batchQty)
                servicesExpanded = true
                showQuickServiceDialog = false
            },
            onAddWithCategory = if (onQuickAddServiceWithCategory != null) {
                { name, catKey, desc, unitLabel, price, days, batchQty ->
                    onQuickAddServiceWithCategory(name, catKey, desc, unitLabel, price, days, batchQty)
                    servicesExpanded = true
                    showQuickServiceDialog = false
                }
            } else null
        )
    }

    if (showQuickFinancialEditDialog) {
        QuickStep3FinancialEditDialog(
            state = state,
            onDismiss = { showQuickFinancialEditDialog = false },
            onApply = { workers, customLabor, logistics, notes ->
                onUpdateState {
                    it.copy(
                        workerCount = workers.coerceAtLeast(1),
                        customLaborFee = customLabor,
                        logisticsFee = logistics.coerceAtLeast(0.0),
                        notes = notes
                    )
                }
                showQuickFinancialEditDialog = false
            }
        )
    }
}

private val BUILDER_ITEM_CATEGORY_OPTIONS = listOf(
    LineItemCategory.MATERIAL to "Material",
    LineItemCategory.LABOR to "Labor",
    LineItemCategory.SERVICE to "Service",
    LineItemCategory.DAMAGES_PLUS to "+Buffer",
    LineItemCategory.DAMAGES_MINUS to "-Deduction"
)

@Composable
private fun BuilderExecutionModeCard(
    executionMode: QuoteExecutionMode,
    onSelect: (QuoteExecutionMode) -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Materials & Labor",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            GuidedClassificationChoiceRow(
                title = "Materials + Labor",
                subtitle = "Supply materials AND do the work",
                icon = Icons.Default.Inventory2,
                selected = executionMode == QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
                onClick = { onSelect(QuoteExecutionMode.FULL_SUPPLY_AND_WORK) },
                testTag = "guided_exec_full"
            )
            GuidedClassificationChoiceRow(
                title = "Labor",
                subtitle = "Client supplies materials — charge workmanship only",
                icon = Icons.Default.Engineering,
                selected = executionMode == QuoteExecutionMode.LABOR_ONLY,
                onClick = { onSelect(QuoteExecutionMode.LABOR_ONLY) },
                testTag = "guided_exec_labor"
            )
            GuidedClassificationChoiceRow(
                title = "Materials Only",
                subtitle = "Supply materials & consumables — no labor/workmanship fee",
                icon = Icons.Default.Inventory2,
                selected = executionMode == QuoteExecutionMode.MATERIALS_ONLY,
                onClick = { onSelect(QuoteExecutionMode.MATERIALS_ONLY) },
                testTag = "guided_exec_materials"
            )
        }
    }
}

@Composable
private fun BuilderWorkCategoryCard(
    workCategory: QuoteWorkCategory,
    onSelect: (QuoteWorkCategory) -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Fresh Work or Maintenance?",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            GuidedClassificationChoiceRow(
                title = "Fresh Work",
                subtitle = "New building design, supervision, or fresh installation",
                icon = Icons.Default.Build,
                selected = workCategory == QuoteWorkCategory.CONSTRUCTION,
                onClick = { onSelect(QuoteWorkCategory.CONSTRUCTION) },
                testTag = "guided_cat_fresh"
            )
            GuidedClassificationChoiceRow(
                title = "Maintenance",
                subtitle = "Repair, fault fixing, audit, or servicing existing work",
                icon = Icons.Default.Handyman,
                selected = workCategory == QuoteWorkCategory.MAINTENANCE,
                onClick = { onSelect(QuoteWorkCategory.MAINTENANCE) },
                testTag = "guided_cat_maintenance"
            )
        }
    }
}

@Composable
private fun BuilderStepOneClientCard(
    state: QuoteBuilderState,
    savedCustomers: List<CustomerProfileEntity>,
    savedProjects: List<ProjectWithQuotations>,
    onSelectCustomer: (CustomerProfileEntity) -> Unit,
    onSelectProject: (ProjectWithQuotations?) -> Unit,
    onQuickAddClient: () -> Unit,
    onQuickAddProject: () -> Unit,
    onUpdateState: ((QuoteBuilderState) -> QuoteBuilderState) -> Unit
) {
    var projectQuery by remember { mutableStateOf("") }
    var clientQuery by remember { mutableStateOf("") }

    val filteredProjects = remember(savedProjects, projectQuery) {
        val q = projectQuery.trim()
        if (q.isEmpty()) savedProjects else savedProjects.filter { pwq ->
            pwq.project.title.contains(q, ignoreCase = true) ||
                pwq.project.siteAddress.contains(q, ignoreCase = true)
        }
    }
    val filteredCustomers = remember(savedCustomers, clientQuery) {
        val q = clientQuery.trim()
        if (q.isEmpty()) savedCustomers else savedCustomers.filter { c ->
            c.fullName.contains(q, ignoreCase = true) ||
                c.phone.contains(q, ignoreCase = true) ||
                c.companyOrLabel.contains(q, ignoreCase = true) ||
                c.siteAddress.contains(q, ignoreCase = true)
        }
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Client & Job Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onQuickAddClient,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("builder_quick_add_client_btn")
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("New Client", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                FilledTonalButton(
                    onClick = onQuickAddProject,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("builder_quick_add_project_btn")
                ) {
                    Icon(Icons.Default.CreateNewFolder, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("New Project", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (savedProjects.isNotEmpty()) {
                Text(
                    text = "Add to Existing Project",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                if (savedProjects.size > 4) {
                    OutlinedTextField(
                        value = projectQuery,
                        onValueChange = { projectQuery = it },
                        placeholder = { Text("Search saved projects...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        trailingIcon = {
                            if (projectQuery.isNotEmpty()) {
                                IconButton(onClick = { projectQuery = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear search", modifier = Modifier.size(16.dp))
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = state.selectedProjectId == null,
                            onClick = { onSelectProject(null) },
                            label = { Text("Standalone Quote") },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                    items(filteredProjects, key = { it.project.id }) { pwq ->
                        FilterChip(
                            selected = state.selectedProjectId == pwq.project.id,
                            onClick = { onSelectProject(pwq) },
                            label = { Text(pwq.project.title) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
            }
            if (savedCustomers.isNotEmpty()) {
                Text(
                    text = "Pick Saved Client",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                if (savedCustomers.size > 4) {
                    OutlinedTextField(
                        value = clientQuery,
                        onValueChange = { clientQuery = it },
                        placeholder = { Text("Search saved clients...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        trailingIcon = {
                            if (clientQuery.isNotEmpty()) {
                                IconButton(onClick = { clientQuery = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear search", modifier = Modifier.size(16.dp))
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filteredCustomers, key = { it.id }) { customer ->
                        FilterChip(
                            selected = state.selectedCustomerId == customer.id,
                            onClick = { onSelectCustomer(customer) },
                            label = { Text(customer.fullName) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
            }
            OutlinedTextField(
                value = state.clientName,
                onValueChange = { v -> onUpdateState { it.copy(clientName = v, selectedCustomerId = null) } },
                label = { Text("Client Name *") },
                supportingText = if (state.clientName.isBlank()) {
                    { Text("Required to save & brand the quotation") }
                } else null,
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("builder_client_name")
            )
            OutlinedTextField(
                value = state.title,
                onValueChange = { v -> onUpdateState { it.copy(title = v) } },
                label = { Text("Job Title (Optional)") },
                placeholder = { Text("e.g. Lekki 4-Bed Solar & Inverter Setup") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("builder_project_title")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = state.clientPhone,
                    onValueChange = { v -> onUpdateState { it.copy(clientPhone = v) } },
                    label = { Text("Client Phone") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = state.clientAddress,
                    onValueChange = { v -> onUpdateState { it.copy(clientAddress = v) } },
                    label = { Text("Site Address") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            DatePickerField(
                label = "Work Start Date",
                dateEpoch = state.projectStartDateEpoch,
                onDateSelected = { epoch -> onUpdateState { it.copy(projectStartDateEpoch = epoch) } },
                testTag = "builder_start_date"
            )
        }
    }
}

@Composable
private fun BuilderAutoTradeStepCard(
    state: QuoteBuilderState,
    subTabFilter: Int,
    isMaintenance: Boolean,
    onUpdateState: ((QuoteBuilderState) -> QuoteBuilderState) -> Unit
) {
    val isLaborOnly = state.executionMode == QuoteExecutionMode.LABOR_ONLY

    if (isLaborOnly && (isMaintenance || subTabFilter == 0)) {
        LaborOnlyChecklistBanner(
            checklistCount = state.editableDraft?.clientSuppliedChecklist?.size ?: 0,
            includeMinorConsumables = state.includeMinorConsumablesInLaborOnly,
            onToggleMinorConsumables = { checked ->
                onUpdateState { it.copy(includeMinorConsumablesInLaborOnly = checked) }
            }
        )
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = when {
                    isMaintenance -> "${state.selectedTrade.shortTitle} Maintenance & Repairs"
                    subTabFilter == 0 -> "${state.selectedTrade.shortTitle} • Quality & Materials"
                    else -> "${state.selectedTrade.shortTitle} • Sizes & Scope"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            if (isMaintenance) {
                MaintenanceConfigSection(
                    tradeType = state.selectedTrade,
                    config = state.maintenanceConfig,
                    isLaborOnly = isLaborOnly,
                    practitionerTier = state.practitionerTier,
                    onChange = { cfg -> onUpdateState { it.copy(maintenanceConfig = cfg) } }
                )
            } else {
                when (state.selectedTrade) {
                    TradeType.ALUMINUM -> AluminumConfigSection(
                        config = state.aluminumConfig,
                        isLaborOnly = isLaborOnly,
                        practitionerTier = state.practitionerTier,
                        subTabFilter = subTabFilter,
                        onChange = { cfg -> onUpdateState { it.copy(aluminumConfig = cfg) } }
                    )
                    TradeType.WELDING -> WeldingConfigSection(
                        config = state.weldingConfig,
                        isLaborOnly = isLaborOnly,
                        practitionerTier = state.practitionerTier,
                        subTabFilter = subTabFilter,
                        onChange = { cfg -> onUpdateState { it.copy(weldingConfig = cfg) } }
                    )
                    TradeType.BLOCKWORK -> BlockworkConfigSection(
                        config = state.blockworkConfig,
                        blockDamageSummary = state.editableDraft?.blockDamageSummary,
                        isLaborOnly = isLaborOnly,
                        practitionerTier = state.practitionerTier,
                        subTabFilter = subTabFilter,
                        onChange = { cfg -> onUpdateState { it.copy(blockworkConfig = cfg) } }
                    )
                    TradeType.IRON_BENDING -> IronBendingConfigSection(
                        config = state.ironBendingConfig,
                        isLaborOnly = isLaborOnly,
                        practitionerTier = state.practitionerTier,
                        subTabFilter = subTabFilter,
                        onChange = { cfg -> onUpdateState { it.copy(ironBendingConfig = cfg) } }
                    )
                    TradeType.ROOFING_WOOD -> RoofingWoodConfigSection(
                        config = state.roofingWoodConfig,
                        isLaborOnly = isLaborOnly,
                        practitionerTier = state.practitionerTier,
                        subTabFilter = subTabFilter,
                        onChange = { cfg -> onUpdateState { it.copy(roofingWoodConfig = cfg) } }
                    )
                    TradeType.ELECTRICAL -> ElectricalConfigSection(
                        config = state.electricalConfig,
                        isLaborOnly = isLaborOnly,
                        practitionerTier = state.practitionerTier,
                        subTabFilter = subTabFilter,
                        onChange = { cfg -> onUpdateState { it.copy(electricalConfig = cfg) } }
                    )
                    TradeType.PLUMBING -> PlumbingConfigSection(
                        config = state.plumbingConfig,
                        isLaborOnly = isLaborOnly,
                        practitionerTier = state.practitionerTier,
                        subTabFilter = subTabFilter,
                        onChange = { cfg -> onUpdateState { it.copy(plumbingConfig = cfg) } }
                    )
                    TradeType.SOLAR -> SolarConfigSection(
                        config = state.solarConfig,
                        isLaborOnly = isLaborOnly,
                        practitionerTier = state.practitionerTier,
                        subTabFilter = subTabFilter,
                        onChange = { cfg -> onUpdateState { it.copy(solarConfig = cfg) } }
                    )
                    TradeType.TILING -> TilingConfigSection(
                        config = state.tilingConfig,
                        isLaborOnly = isLaborOnly,
                        practitionerTier = state.practitionerTier,
                        subTabFilter = subTabFilter,
                        onChange = { cfg -> onUpdateState { it.copy(tilingConfig = cfg) } }
                    )
                    TradeType.POP -> PopConfigSection(
                        config = state.popConfig,
                        isLaborOnly = isLaborOnly,
                        practitionerTier = state.practitionerTier,
                        subTabFilter = subTabFilter,
                        onChange = { cfg -> onUpdateState { it.copy(popConfig = cfg) } }
                    )
                    TradeType.PAINTING -> PaintingConfigSection(
                        config = state.paintingConfig,
                        isLaborOnly = isLaborOnly,
                        practitionerTier = state.practitionerTier,
                        subTabFilter = subTabFilter,
                        onChange = { cfg -> onUpdateState { it.copy(paintingConfig = cfg) } }
                    )
                    TradeType.INTERLOCK -> InterlockConfigSection(
                        config = state.interlockConfig,
                        isLaborOnly = isLaborOnly,
                        practitionerTier = state.practitionerTier,
                        subTabFilter = subTabFilter,
                        onChange = { cfg -> onUpdateState { it.copy(interlockConfig = cfg) } }
                    )
                    TradeType.HVAC_AC -> HvacAcConfigSection(
                        config = state.hvacAcConfig,
                        isLaborOnly = isLaborOnly,
                        practitionerTier = state.practitionerTier,
                        subTabFilter = subTabFilter,
                        onChange = { cfg -> onUpdateState { it.copy(hvacAcConfig = cfg) } }
                    )
                    TradeType.SECURITY_CCTV -> SecurityCctvConfigSection(
                        config = state.securityCctvConfig,
                        isLaborOnly = isLaborOnly,
                        practitionerTier = state.practitionerTier,
                        subTabFilter = subTabFilter,
                        onChange = { cfg -> onUpdateState { it.copy(securityCctvConfig = cfg) } }
                    )
                    TradeType.EXCAVATION_CONCRETE -> ExcavationConcreteConfigSection(
                        config = state.excavationConcreteConfig,
                        isLaborOnly = isLaborOnly,
                        practitionerTier = state.practitionerTier,
                        subTabFilter = subTabFilter,
                        onChange = { cfg -> onUpdateState { it.copy(excavationConcreteConfig = cfg) } }
                    )
                    TradeType.PLASTERING -> PlasteringConfigSection(
                        config = state.plasteringConfig,
                        isLaborOnly = isLaborOnly,
                        practitionerTier = state.practitionerTier,
                        subTabFilter = subTabFilter,
                        onChange = { cfg -> onUpdateState { it.copy(plasteringConfig = cfg) } }
                    )
                    TradeType.CABINETRY_JOINERY -> CabinetryJoineryConfigSection(
                        config = state.cabinetryJoineryConfig,
                        isLaborOnly = isLaborOnly,
                        practitionerTier = state.practitionerTier,
                        subTabFilter = subTabFilter,
                        onChange = { cfg -> onUpdateState { it.copy(cabinetryJoineryConfig = cfg) } }
                    )
                    TradeType.GLASS_CUBICLES -> GlassCubiclesConfigSection(
                        config = state.glassCubiclesConfig,
                        isLaborOnly = isLaborOnly,
                        practitionerTier = state.practitionerTier,
                        subTabFilter = subTabFilter,
                        onChange = { cfg -> onUpdateState { it.copy(glassCubiclesConfig = cfg) } }
                    )
                    TradeType.BOREHOLE_WATER -> BoreholeWaterConfigSection(
                        config = state.boreholeWaterConfig,
                        isLaborOnly = isLaborOnly,
                        practitionerTier = state.practitionerTier,
                        subTabFilter = subTabFilter,
                        onChange = { cfg -> onUpdateState { it.copy(boreholeWaterConfig = cfg) } }
                    )
                    TradeType.LANDSCAPING -> LandscapingConfigSection(
                        config = state.landscapingConfig,
                        isLaborOnly = isLaborOnly,
                        practitionerTier = state.practitionerTier,
                        subTabFilter = subTabFilter,
                        onChange = { cfg -> onUpdateState { it.copy(landscapingConfig = cfg) } }
                    )
                    TradeType.SMART_ACCESS -> SmartAccessConfigSection(
                        config = state.smartAccessConfig,
                        isLaborOnly = isLaborOnly,
                        practitionerTier = state.practitionerTier,
                        subTabFilter = subTabFilter,
                        onChange = { cfg -> onUpdateState { it.copy(smartAccessConfig = cfg) } }
                    )
                    TradeType.SCAFFOLD_RENTAL -> ScaffoldRentalConfigSection(
                        config = state.scaffoldRentalConfig,
                        isLaborOnly = isLaborOnly,
                        practitionerTier = state.practitionerTier,
                        subTabFilter = subTabFilter,
                        onChange = { cfg -> onUpdateState { it.copy(scaffoldRentalConfig = cfg) } }
                    )
                    TradeType.ARCHITECTURE -> ArchitectureConfigSection(
                        config = state.architectureConfig,
                        isLaborOnly = isLaborOnly,
                        practitionerTier = state.practitionerTier,
                        subTabFilter = subTabFilter,
                        onChange = { cfg -> onUpdateState { it.copy(architectureConfig = cfg) } }
                    )
                    TradeType.SITE_ENGINEERING -> SiteEngineeringConfigSection(
                        config = state.siteEngineeringConfig,
                        isLaborOnly = isLaborOnly,
                        practitionerTier = state.practitionerTier,
                        subTabFilter = subTabFilter,
                        onChange = { cfg -> onUpdateState { it.copy(siteEngineeringConfig = cfg) } }
                    )
                    TradeType.SURVEY_GEOTECH -> SurveyGeotechConfigSection(
                        config = state.surveyGeotechConfig,
                        isLaborOnly = isLaborOnly,
                        practitionerTier = state.practitionerTier,
                        subTabFilter = subTabFilter,
                        onChange = { cfg -> onUpdateState { it.copy(surveyGeotechConfig = cfg) } }
                    )
                }
            }
        }
    }
}

@Composable
private fun BuilderAutoCrewAndTermsCard(
    state: QuoteBuilderState,
    availableServices: List<ArtisanServiceEntity>,
    servicesExpanded: Boolean,
    onToggleExpandServices: () -> Unit,
    onToggleService: (ArtisanServiceEntity) -> Unit,
    onUpdateServiceQty: (Long, Double) -> Unit,
    onQuickAddService: () -> Unit,
    onUpdateState: ((QuoteBuilderState) -> QuoteBuilderState) -> Unit
) {
    // Collapsible Artisan Services + Inline Quick Add
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onToggleExpandServices),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Build, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Optional Extra Site Services", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (state.selectedServices.isEmpty()) "Tap to add extra jobs (${availableServices.size} available)" else "${state.selectedServices.size} added",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Icon(
                        imageVector = if (servicesExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (servicesExpanded) "Hide extra services" else "Show extra services"
                    )
                }
                Spacer(Modifier.width(8.dp))
                FilledTonalButton(
                    onClick = onQuickAddService,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("builder_quick_add_service_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Custom")
                }
            }

            AnimatedVisibility(visible = servicesExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (availableServices.isEmpty()) {
                        Text(
                            text = "Tap Custom above to create an extra service right now.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        availableServices.forEach { svc ->
                            val selected = state.selectedServices.find { it.serviceId == svc.id }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected != null) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleService(svc) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (selected != null) Icons.Default.CheckCircle else Icons.Default.Build,
                                        contentDescription = null,
                                        tint = if (selected != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(svc.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            text = "${normalizeCatalogCategory(svc.tradeCategory)} • ${Formatters.formatNaira(svc.unitPriceNgn)} / ${svc.unitLabel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    if (selected != null) {
                                        var qtyFocused by remember(selected.serviceId) { mutableStateOf(false) }
                                        var qtyStr by remember(selected.serviceId) {
                                            mutableStateOf(Formatters.formatQty(selected.quantity))
                                        }
                                        LaunchedEffect(selected.quantity, qtyFocused) {
                                            if (!qtyFocused) {
                                                qtyStr = Formatters.formatQty(selected.quantity)
                                            }
                                        }
                                        OutlinedTextField(
                                            value = qtyStr,
                                            onValueChange = { raw ->
                                                qtyStr = raw
                                                raw.toDoubleOrNull()?.let { q -> onUpdateServiceQty(svc.id, q) }
                                            },
                                            label = { Text("Qty") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true,
                                            modifier = Modifier
                                                .width(72.dp)
                                                .onFocusChanged { qtyFocused = it.isFocused }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Crew, Labor Fee & Transport
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Engineering, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Workers, Workmanship & Transport", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                var workersFocused by remember { mutableStateOf(false) }
                var workersText by remember { mutableStateOf(state.workerCount.toString()) }
                LaunchedEffect(state.workerCount, workersFocused) {
                    if (!workersFocused) {
                        workersText = state.workerCount.toString()
                    }
                }
                OutlinedTextField(
                    value = workersText,
                    onValueChange = { raw ->
                        workersText = raw
                        raw.toIntOrNull()?.let { w ->
                            if (w >= 1) onUpdateState { it.copy(workerCount = w) }
                        }
                    },
                    label = { Text("Workers on Site") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { workersFocused = it.isFocused }
                        .testTag("builder_workers_input")
                )

                val effectiveLabor = state.customLaborFee ?: state.editableDraft?.effectiveLaborFee ?: 0.0
                var laborFocused by remember { mutableStateOf(false) }
                var laborText by remember {
                    mutableStateOf(effectiveLabor.toLong().toString())
                }
                LaunchedEffect(effectiveLabor, laborFocused) {
                    if (!laborFocused) {
                        laborText = effectiveLabor.toLong().toString()
                    }
                }
                OutlinedTextField(
                    value = laborText,
                    onValueChange = { raw ->
                        laborText = raw
                        if (raw.isBlank()) {
                            onUpdateState { it.copy(customLaborFee = null) }
                        } else {
                            raw.toDoubleOrNull()?.let { f ->
                                if (f >= 0.0) onUpdateState { it.copy(customLaborFee = f) }
                            }
                        }
                    },
                    label = {
                        Text(
                            when (state.executionMode) {
                                QuoteExecutionMode.FULL_SUPPLY_AND_WORK -> "Workmanship Fee (₦)"
                                QuoteExecutionMode.MATERIALS_ONLY -> "Labor Fee (Excluded — ₦0)"
                                else -> "Total Labor Price (₦)"
                            }
                        )
                    },
                    trailingIcon = if (state.customLaborFee != null) {
                        {
                            TextButton(
                                onClick = {
                                    onUpdateState { it.copy(customLaborFee = null) }
                                    laborFocused = false
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp)
                            ) {
                                Text("Auto", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1.5f)
                        .onFocusChanged { laborFocused = it.isFocused }
                        .testTag("builder_labor_input")
                )
            }
            var logisticsFocused by remember { mutableStateOf(false) }
            var logisticsText by remember { mutableStateOf(state.logisticsFee.toLong().toString()) }
            LaunchedEffect(state.logisticsFee, logisticsFocused) {
                if (!logisticsFocused) {
                    logisticsText = state.logisticsFee.toLong().toString()
                }
            }
            OutlinedTextField(
                value = logisticsText,
                onValueChange = { raw ->
                    logisticsText = raw
                    if (raw.isEmpty()) {
                        onUpdateState { it.copy(logisticsFee = 0.0) }
                    } else {
                        raw.toDoubleOrNull()?.let { l ->
                            if (l >= 0.0) onUpdateState { it.copy(logisticsFee = l) }
                        }
                    }
                },
                label = { Text("Transport & Delivery Fee (₦)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { logisticsFocused = it.isFocused }
            )
            OutlinedTextField(
                value = state.notes,
                onValueChange = { v -> onUpdateState { it.copy(notes = v) } },
                label = { Text("Payment Terms / Client Note") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            PaymentTermsPresetStrip(
                currentNotes = state.notes,
                onSelectPreset = { preset -> onUpdateState { it.copy(notes = preset) } }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BuilderStepThreeReviewAndSave(
    session: UserSession,
    state: QuoteBuilderState,
    onJumpToClientStep: () -> Unit,
    onEditLineItem: (LineItemDraft) -> Unit,
    onAddCustomLineItemClick: () -> Unit,
    onOpenMarketPicker: (() -> Unit)? = null,
    onRestoreExcludedItems: () -> Unit,
    onOpenQuickFinancialEdit: () -> Unit,
    onEditStageDays: (String, Int) -> Unit,
    onEditStageFull: (StageEstimateDraft) -> Unit
) {
    val draft = state.editableDraft ?: return
    var step3Tab by remember { mutableIntStateOf(0) }
    var stageFilter by remember(state.selectedTrade, state.executionMode, state.workCategory) { mutableStateOf<Int?>(null) }

    if (state.clientName.isBlank()) {
        Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Client name is missing. Enter client details before saving this quotation.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onJumpToClientStep,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Enter Client")
                }
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    ) {
        SecondaryTabRow(selectedTabIndex = step3Tab) {
            Tab(
                selected = step3Tab == 0,
                onClick = { step3Tab = 0 },
                text = { Text("Summary & Dates", fontWeight = if (step3Tab == 0) FontWeight.Bold else FontWeight.Medium) },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("builder_tab_summary")
            )
            Tab(
                selected = step3Tab == 1,
                onClick = { step3Tab = 1 },
                text = { Text("Stage Prices (${draft.lineItems.size})", fontWeight = if (step3Tab == 1) FontWeight.Bold else FontWeight.Medium) },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("builder_tab_stages")
            )
        }
    }

    val stageLookup = remember(draft.stages) { draft.stages.associateBy { it.stageOrder } }
    val groupedStages = remember(draft.lineItems, draft.stages) {
        val grouped = draft.lineItems.groupBy { it.stageOrder }
        val orderedKeys = (draft.stages.map { it.stageOrder } + grouped.keys)
            .distinct()
            .sortedWith(compareBy { if (it <= 0) Int.MAX_VALUE else it })
        orderedKeys.mapNotNull { order ->
            val itemsForStage = grouped[order].orEmpty()
            if (itemsForStage.isEmpty()) null else order to itemsForStage
        }
    }

    if (step3Tab == 0) {
        // Financial Summary Card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Quote Cost Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    TextButton(
                        onClick = onOpenQuickFinancialEdit,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("builder_step3_quick_edit_fees_btn")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Edit Fees & Terms")
                    }
                }
                Text(
                    text = "Client: ${state.clientName.ifBlank { "(Not entered yet)" }} • Prepared by ${session.businessName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider()
                if (draft.materialsSubtotal > 0.0) {
                    SummaryRow(
                        if (draft.executionMode == QuoteExecutionMode.LABOR_ONLY) "Small Site Consumables" else "Materials / Parts",
                        Formatters.formatNaira(draft.materialsSubtotal)
                    )
                }
                if (draft.servicesSubtotal > 0.0) {
                    SummaryRow("Extra Site Services", Formatters.formatNaira(draft.servicesSubtotal))
                }
                if (draft.damagesNetAdjustment != 0.0) {
                    SummaryRow("Extra / Broken Blocks (+/-)", Formatters.formatNaira(draft.damagesNetAdjustment))
                }
                SummaryRow(
                    if (draft.executionMode == QuoteExecutionMode.MATERIALS_ONLY) {
                        "Workmanship (Excluded — Materials Only)"
                    } else {
                        "Workmanship (${draft.workerCount} worker(s))"
                    },
                    Formatters.formatNaira(draft.effectiveLaborFee)
                )
                SummaryRow("Transport & Delivery", Formatters.formatNaira(draft.logisticsFee))
                HorizontalDivider()
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("FINAL TOTAL", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = Formatters.formatNaira(draft.grandTotal),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Client-Supplied Readiness Checklist (Labor-Only)
        if (draft.clientSuppliedChecklist.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Checklist, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Materials Client Should Buy (${draft.clientSuppliedChecklist.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Printed automatically on your Labor-Only PDF so the client knows what to have ready on site:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    draft.clientSuppliedChecklist.forEachIndexed { idx, line ->
                        Text("${idx + 1}. $line", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        // Stage Schedule Card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Work Stages & Finish Dates (Tap stage to edit)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                draft.stages.forEach { stage ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable { onEditStageFull(stage) },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${stage.stageOrder}. ${stage.stageName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit stage ${stage.stageOrder}",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = "Finish Date: ${Formatters.formatDate(stage.estimatedCompletionEpoch)} (${stage.milestonePercent}%)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        var daysFocused by remember(stage.id) { mutableStateOf(false) }
                        var daysText by remember(stage.id) { mutableStateOf(stage.durationDays.toString()) }
                        LaunchedEffect(stage.durationDays, daysFocused) {
                            if (!daysFocused) {
                                daysText = stage.durationDays.toString()
                            }
                        }
                        OutlinedTextField(
                            value = daysText,
                            onValueChange = { raw ->
                                daysText = raw
                                raw.toIntOrNull()?.let { d -> if (d >= 1) onEditStageDays(stage.id, d) }
                            },
                            label = { Text("Days") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .width(74.dp)
                                .onFocusChanged { daysFocused = it.isFocused }
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                }
            }
        }
    } else {
        // Stage-by-Stage Itemized Breakdown Cards + Horizontal Stage Filter + Add Custom Item
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = "Price Breakdown by Stage",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Tap any row to edit, rename, or remove",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (onOpenMarketPicker != null) {
                    OutlinedButton(
                        onClick = onOpenMarketPicker,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("builder_pick_market_btn")
                    ) {
                        Icon(Icons.Default.Storefront, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Market")
                    }
                }
                FilledTonalButton(
                    onClick = onAddCustomLineItemClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("builder_add_custom_item_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Item")
                }
            }
        }
        if (state.excludedItemKeys.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${state.excludedItemKeys.size} catalog item(s) removed from BOQ",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = onRestoreExcludedItems,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("builder_restore_excluded_btn")
                    ) {
                        Text("Restore All")
                    }
                }
            }
        }
        if (groupedStages.size > 1) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = stageFilter == null,
                        onClick = { stageFilter = null },
                        label = { Text("All Stages") }
                    )
                }
                items(groupedStages, key = { it.first }) { (stageOrder, _) ->
                    val label = if (stageOrder == 0) "Services" else "Stage $stageOrder"
                    FilterChip(
                        selected = stageFilter == stageOrder,
                        onClick = { stageFilter = if (stageFilter == stageOrder) null else stageOrder },
                        label = { Text(label) }
                    )
                }
            }
        }

        val visibleStages = remember(groupedStages, stageFilter) {
            if (stageFilter == null) groupedStages else groupedStages.filter { it.first == stageFilter }
        }

        visibleStages.forEach { (stageOrder, stageItems) ->
            val stageMeta = stageLookup[stageOrder]
            val stageTitle = when {
                stageMeta != null -> "Stage ${stageMeta.stageOrder}: ${stageMeta.stageName}"
                stageOrder == 0 -> "Optional Site & Engineering Services"
                else -> stageItems.firstOrNull { it.stageName.isNotBlank() }?.stageName ?: "Stage $stageOrder"
            }
            val stageSubtotal = stageItems.sumOf { item ->
                if (item.category == LineItemCategory.DAMAGES_MINUS) -item.totalPrice else item.totalPrice
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = stageTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (stageMeta != null) {
                                Text(
                                    text = "${stageMeta.durationDays} day(s) • Est. ${Formatters.formatDate(stageMeta.estimatedCompletionEpoch)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = Formatters.formatNaira(stageSubtotal),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    stageItems.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (item.category == LineItemCategory.LABOR) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onEditLineItem(item) }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f, fill = false))
                                        when (item.category) {
                                            LineItemCategory.LABOR -> StatusPill(
                                                text = "Labor",
                                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                            LineItemCategory.SERVICE -> StatusPill(
                                                text = "Service",
                                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                            LineItemCategory.DAMAGES_PLUS -> StatusPill(
                                                text = "+Buffer",
                                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                            else -> Unit
                                        }
                                    }
                                    Text(item.specification, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    val sellerBadge = com.example.domain.model.formatLineItemSellerBadge(
                                        sellerName = item.sellerName,
                                        sellerShopNumber = item.sellerShopNumber,
                                        isPriceNegotiable = item.isPriceNegotiable,
                                        sellerRating = item.sellerRating
                                    )
                                    if (sellerBadge != null) {
                                        Text(
                                            text = sellerBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (item.isPriceNegotiable == true) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    Text(
                                        text = "${Formatters.formatQty(item.quantity)} ${item.unit} × ${Formatters.formatNaira(item.unitPrice)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    val prefix = if (item.category == LineItemCategory.DAMAGES_MINUS) "-" else ""
                                    Text(
                                        text = prefix + Formatters.formatNaira(item.totalPrice),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (item.category == LineItemCategory.DAMAGES_MINUS) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                                    )
                                    Icon(Icons.Default.Edit, contentDescription = "Edit item", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun QuickStep3FinancialEditDialog(
    state: QuoteBuilderState,
    onDismiss: () -> Unit,
    onApply: (workers: Int, customLaborFee: Double?, logisticsFee: Double, notes: String) -> Unit
) {
    val autoLabor = state.editableDraft?.effectiveLaborFee ?: 0.0
    var workersText by remember { mutableStateOf(state.workerCount.toString()) }
    var laborText by remember {
        mutableStateOf(
            state.customLaborFee?.toLong()?.toString() ?: autoLabor.toLong().toString()
        )
    }
    var laborOverridden by remember { mutableStateOf(state.customLaborFee != null) }
    var logisticsText by remember { mutableStateOf(state.logisticsFee.toLong().toString()) }
    var notesDraft by remember { mutableStateOf(state.notes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Quick Edit Fees & Terms") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = workersText,
                        onValueChange = { workersText = it },
                        label = { Text("Workers") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = laborText,
                        onValueChange = {
                            laborText = it
                            laborOverridden = it.isNotBlank()
                        },
                        label = { Text(if (laborOverridden) "Labor Override (₦)" else "Labor Auto (₦)") },
                        trailingIcon = if (laborOverridden) {
                            {
                                TextButton(
                                    onClick = {
                                        laborOverridden = false
                                        laborText = autoLabor.toLong().toString()
                                    }
                                ) {
                                    Text("Auto", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        } else null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1.5f)
                    )
                }
                OutlinedTextField(
                    value = logisticsText,
                    onValueChange = { logisticsText = it },
                    label = { Text("Transport & Delivery (₦)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notesDraft,
                    onValueChange = { notesDraft = it },
                    label = { Text("Payment Terms / Client Note") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                PaymentTermsPresetStrip(
                    currentNotes = notesDraft,
                    onSelectPreset = { notesDraft = it }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val w = workersText.toIntOrNull()?.coerceAtLeast(1) ?: state.workerCount
                    val customL = if (laborOverridden) laborText.toDoubleOrNull()?.coerceAtLeast(0.0) else null
                    val logFee = logisticsText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: state.logisticsFee
                    onApply(w, customL, logFee, notesDraft)
                },
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text("Update Summary")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text("Cancel")
            }
        }
    )
}
