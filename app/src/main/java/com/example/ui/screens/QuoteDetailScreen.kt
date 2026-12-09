// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.local.QuotationItemEntity
import com.example.data.local.QuotationWithDetails
import com.example.data.local.UserSession
import com.example.domain.model.BlockDamageSummary
import com.example.domain.model.LineItemCategory
import com.example.domain.model.TradeType
import com.example.pdf.QuotePdfGenerator
import com.example.ui.components.AddCustomLineItemDialog
import com.example.ui.components.DatePickerField
import com.example.ui.components.EditLineItemFlexibleDialog
import com.example.ui.components.PaymentTermsPresetStrip
import com.example.ui.components.StatusPill
import com.example.ui.theme.BrassGold
import com.example.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuoteDetailScreen(
    details: QuotationWithDetails?,
    session: UserSession,
    generatedPdf: File?,
    blockSummary: BlockDamageSummary?,
    onBack: () -> Unit,
    onUpdateStatus: (Long, String) -> Unit,
    onUpdateNotes: (Long, String) -> Unit,
    onUpdateSavedLineItem: (Long, Long, Double, Double) -> Unit,
    onDuplicateQuote: (QuotationWithDetails) -> Unit = {},
    onGeneratePdf: () -> Unit,
    onPrintPdf: () -> Unit,
    onEditInBuilder: (QuotationWithDetails) -> Unit = {},
    onUpdateHeaderAndLogistics: (Long, String, String, String, String, Double, Int, Long) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onUpdateSavedLineItemFull: (Long, Long, String?, String?, Double, String?, Double) -> Unit = { qId, iId, _, _, qty, _, rate ->
        onUpdateSavedLineItem(qId, iId, qty, rate)
    },
    onAddSavedLineItem: (Long, LineItemCategory, String, String, Double, String, Double, Int, String) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onDeleteSavedLineItem: (Long, Long) -> Unit = { _, _ -> },
    onUpdateStageDuration: (Long, Long, Int) -> Unit = { _, _, _ -> }
) {
    val context = LocalContext.current
    var showPdfPreview by remember { mutableStateOf(false) }
    var showEditNotesDialog by remember { mutableStateOf(false) }
    var showEditHeaderDialog by remember { mutableStateOf(false) }
    var showAddSavedItemDialog by remember { mutableStateOf(false) }
    var editingSavedItem by remember { mutableStateOf<QuotationItemEntity?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(details?.quotation?.quoteNumber ?: "Quotation Detail") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (details != null) {
                        if (!session.isAdmin) {
                            IconButton(
                                onClick = { onEditInBuilder(details) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("detail_edit_in_builder_btn")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Revise quote in builder")
                            }
                        }
                        if (!session.isAdmin && session.hasRemainingQuoteCapacity()) {
                            IconButton(
                                onClick = { onDuplicateQuote(details) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("detail_duplicate_quote_btn")
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate quotation")
                            }
                        }
                        IconButton(
                            onClick = { showEditNotesDialog = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("detail_edit_notes_btn")
                        ) {
                            Icon(Icons.Default.EditNote, contentDescription = "Edit quotation notes")
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (details != null) {
                Surface(tonalElevation = 6.dp, shadowElevation = 8.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    onGeneratePdf()
                                    showPdfPreview = true
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("generate_pdf_btn")
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Preview PDF")
                            }
                            FilledTonalButton(
                                onClick = onPrintPdf,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("print_pdf_btn")
                            ) {
                                Icon(Icons.Default.Print, contentDescription = "Print or Save PDF")
                                Spacer(Modifier.width(6.dp))
                                Text("Print / Save")
                            }
                            if (generatedPdf != null) {
                                OutlinedButton(
                                    onClick = {
                                        val shareIntent = QuotePdfGenerator.createShareIntent(
                                            context,
                                            generatedPdf,
                                            details.quotation.title
                                        )
                                        context.startActivity(
                                            android.content.Intent.createChooser(shareIntent, "Share Branded PDF")
                                        )
                                    },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("share_pdf_btn")
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = "Share PDF")
                                }
                            }
                        }
                    }
                }
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        if (details == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            val q = details.quotation
            val tradeTitle = TradeType.entries.find { it.name == q.tradeType }?.title ?: q.tradeType
            val useSessionBrand = !session.isAdmin
            val activeBrandBiz = if (useSessionBrand) session.businessName.ifBlank { q.businessName } else q.businessName
            val activeBrandName = if (useSessionBrand) session.fullName.ifBlank { q.preparedByName } else q.preparedByName
            val clientChecklist = remember(q.blockSummaryJson) { parseChecklistFromJson(q.blockSummaryJson) }
            val stageLookup = remember(details.stages) { details.stages.associateBy { it.stageOrder } }
            val groupedStageItems = remember(details.items, details.stages) {
                val grouped = details.items.groupBy { it.stageOrder }
                val orderedKeys = (details.stages.map { it.stageOrder } + grouped.keys)
                    .distinct()
                    .sortedWith(compareBy { if (it <= 0) Int.MAX_VALUE else it })
                orderedKeys.mapNotNull { order ->
                    val list = grouped[order].orEmpty()
                    if (list.isEmpty()) null else order to list
                }
            }

            var detailTab by remember(q.id) { mutableIntStateOf(0) }
            var stageFilter by remember(q.id) { mutableStateOf<Int?>(null) }
            val filteredGroupedStageItems = remember(groupedStageItems, stageFilter) {
                if (stageFilter == null) groupedStageItems
                else groupedStageItems.filter { it.first == stageFilter }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp)
                ) {
                    // Consistent Artisan / Engineer Personal Branding Header (compact, stays pinned above tabs)
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = com.example.ui.theme.EmeraldDeep),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = activeBrandBiz.uppercase(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = BrassGold,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                )
                                Text(
                                    text = Formatters.formatNaira(q.grandTotal),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = BrassGold,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = q.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Prepared by: $activeBrandName • $tradeTitle • Powered by Quote Ridge",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("DRAFT", "SENT", "APPROVED").forEach { statusOpt ->
                                    FilterChip(
                                        selected = q.status == statusOpt,
                                        onClick = { onUpdateStatus(q.id, statusOpt) },
                                        label = { Text(statusOpt) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = BrassGold,
                                            selectedLabelColor = Color(0xFF211600),
                                            labelColor = Color.White
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // Material 3 Tab Organization (Overview | Stage BOQ | Timeline & Notes)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        PrimaryTabRow(selectedTabIndex = detailTab) {
                            Tab(
                                selected = detailTab == 0,
                                onClick = { detailTab = 0 },
                                text = {
                                    Text(
                                        text = "Overview",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = if (detailTab == 0) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("detail_tab_overview")
                            )
                            Tab(
                                selected = detailTab == 1,
                                onClick = { detailTab = 1 },
                                text = {
                                    Text(
                                        text = "Stage BOQ (${details.items.size})",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = if (detailTab == 1) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("detail_tab_boq")
                            )
                            Tab(
                                selected = detailTab == 2,
                                onClick = { detailTab = 2 },
                                text = {
                                    Text(
                                        text = "Timeline & Notes",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = if (detailTab == 2) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("detail_tab_timeline")
                            )
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        when (detailTab) {
                            0 -> {
                                // Client & Scope Card
                                item {
                                    Card(shape = RoundedCornerShape(16.dp)) {
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text("Client & Job Sizes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                                TextButton(
                                                    onClick = { showEditHeaderDialog = true },
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("detail_edit_header_btn")
                                                ) {
                                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Edit Details")
                                                }
                                            }
                                            details.project?.let { proj ->
                                                Text(
                                                    "Project: ${proj.title} (${proj.status.replace('_', ' ')})",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                            val customer = details.customerProfile
                                            val displayClient = customer?.fullName?.takeIf { it.isNotBlank() } ?: q.clientName
                                            Text("Client: $displayClient", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                            customer?.companyOrLabel?.takeIf { it.isNotBlank() }?.let {
                                                Text("Organization: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                            }
                                            if (q.clientPhone.isNotBlank()) Text("Phone: ${q.clientPhone}", style = MaterialTheme.typography.bodySmall)
                                            customer?.email?.takeIf { it.isNotBlank() }?.let {
                                                Text("Email: $it", style = MaterialTheme.typography.bodySmall)
                                            }
                                            if (q.clientAddress.isNotBlank()) Text("Site: ${q.clientAddress}", style = MaterialTheme.typography.bodySmall)
                                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                            Text("Scope: ${q.scopeSummary}", style = MaterialTheme.typography.bodySmall)
                                            Text("Dimensions: ${q.dimensionSummary}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("Team: ${q.workerCount} worker(s) • Start: ${Formatters.formatDate(q.projectStartDateEpoch)}", style = MaterialTheme.typography.bodySmall)
                                            if (q.notes.isNotBlank()) {
                                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                                Text("Notes: ${q.notes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }

                                // Blockwork (+/-) Damages Summary
                                if (blockSummary != null) {
                                    item {
                                        Card(
                                            shape = RoundedCornerShape(16.dp),
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(16.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text("Block Count & (+/-) Damages Breakdown", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Column {
                                                        Text("Net Wall Blocks", style = MaterialTheme.typography.labelSmall)
                                                        Text("${blockSummary.netBlocksRequired}", fontWeight = FontWeight.Bold)
                                                        Text("Fdn ${blockSummary.foundationBlocks} / Sup ${blockSummary.superstructureBlocks}", style = MaterialTheme.typography.bodySmall)
                                                    }
                                                    Column {
                                                        Text("+Damages Buffer", style = MaterialTheme.typography.labelSmall)
                                                        Text("+${blockSummary.plusDamagesCount}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                                        Text("Gross: ${blockSummary.grossRecommendedPurchase}", style = MaterialTheme.typography.bodySmall)
                                                    }
                                                    Column {
                                                        Text("-Est. Breakage", style = MaterialTheme.typography.labelSmall)
                                                        Text("-${blockSummary.minusDamagesCount}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                                                        Text("Usable: ${blockSummary.netUsableAfterDamage}", style = MaterialTheme.typography.bodySmall)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Client-Supplied Materials Readiness Checklist (Labor-Only quotes)
                                if (clientChecklist.isNotEmpty()) {
                                    item {
                                        Card(
                                            shape = RoundedCornerShape(16.dp),
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f))
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(16.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    "Client-Supplied Materials Readiness Checklist",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    "Ensure these items are on site before commencement:",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                clientChecklist.forEach { entry ->
                                                    Text("• $entry", style = MaterialTheme.typography.bodySmall)
                                                }
                                            }
                                        }
                                    }
                                }

                                // Stage-by-Stage Totals & Final Financial Summary
                                item {
                                    val itemizedLaborSum = details.items
                                        .filter { it.category == LineItemCategory.LABOR.name }
                                        .sumOf { it.totalPrice }
                                    val allStagesSubtotal = groupedStageItems.sumOf { (_, stageItems) ->
                                        stageItems.sumOf { entry ->
                                            if (entry.category == LineItemCategory.DAMAGES_MINUS.name) -entry.totalPrice else entry.totalPrice
                                        }
                                    }
                                    val laborAdj = q.laborFee - itemizedLaborSum

                                    Card(
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text("Stage Totals & Final Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            groupedStageItems.forEach { (stageOrder, stageItems) ->
                                                val stageMeta = stageLookup[stageOrder]
                                                val stageTitle = when {
                                                    stageMeta != null -> "Stage ${stageMeta.stageOrder}: ${stageMeta.stageName}"
                                                    stageOrder == 0 -> "Extra Site Services"
                                                    else -> stageItems.firstOrNull { it.stageName.isNotBlank() }?.stageName ?: "Stage $stageOrder"
                                                }
                                                val stageSub = stageItems.sumOf { entry ->
                                                    if (entry.category == LineItemCategory.DAMAGES_MINUS.name) -entry.totalPrice else entry.totalPrice
                                                }
                                                SummaryRow(stageTitle, Formatters.formatNaira(stageSub))
                                            }
                                            HorizontalDivider()
                                            SummaryRow("All Stages Combined Total", Formatters.formatNaira(allStagesSubtotal))
                                            SummaryRow("Materials Portion", Formatters.formatNaira(q.materialsSubtotal))
                                            if (q.servicesSubtotal > 0) {
                                                SummaryRow("Extra Services Portion", Formatters.formatNaira(q.servicesSubtotal))
                                            }
                                            if (q.damagesPlusTotal > 0 || q.damagesMinusTotal > 0) {
                                                val net = q.damagesPlusTotal - q.damagesMinusTotal
                                                SummaryRow("Damages (+/-) Adjustment", (if (net >= 0) "+" else "-") + Formatters.formatNaira(kotlin.math.abs(net)))
                                            }
                                            SummaryRow("Workmanship Portion (${q.workerCount} workers)", Formatters.formatNaira(q.laborFee))
                                            if (kotlin.math.abs(laborAdj) >= 1.0) {
                                                SummaryRow(
                                                    "Custom Labor Rate Adjustment",
                                                    (if (laborAdj >= 0) "+" else "-") + Formatters.formatNaira(kotlin.math.abs(laborAdj))
                                                )
                                            }
                                            SummaryRow("Transport & Logistics", Formatters.formatNaira(q.logisticsFee))
                                            HorizontalDivider()
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text("FINAL GRAND TOTAL", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                                Text(
                                                    text = Formatters.formatNaira(q.grandTotal),
                                                    style = MaterialTheme.typography.titleLarge,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            1 -> {
                                // Stage-by-Stage Materials, Workmanship & Services Breakdown
                                item {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                Text(
                                                    if (clientChecklist.isNotEmpty() && q.materialsSubtotal <= 0.0) {
                                                        "Stage-by-Stage Workmanship Price List"
                                                    } else {
                                                        "Stage-by-Stage Price List"
                                                    },
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "Tap any row to edit, rename, or remove.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            FilledTonalButton(
                                                onClick = { showAddSavedItemDialog = true },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("detail_add_item_btn")
                                            ) {
                                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Add Item")
                                            }
                                        }
                                        if (groupedStageItems.size > 1) {
                                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                item {
                                                    FilterChip(
                                                        selected = stageFilter == null,
                                                        onClick = { stageFilter = null },
                                                        label = { Text("All Stages (${details.items.size})") },
                                                        modifier = Modifier.testTag("detail_stage_filter_all")
                                                    )
                                                }
                                                items(groupedStageItems) { (order, sItems) ->
                                                    val label = if (order == 0) "Services (${sItems.size})" else "Stage $order (${sItems.size})"
                                                    FilterChip(
                                                        selected = stageFilter == order,
                                                        onClick = { stageFilter = if (stageFilter == order) null else order },
                                                        label = { Text(label) },
                                                        modifier = Modifier.testTag("detail_stage_filter_$order")
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                filteredGroupedStageItems.forEach { (stageOrder, stageItems) ->
                                    val stageMeta = stageLookup[stageOrder]
                                    val stageTitle = when {
                                        stageMeta != null -> "Stage ${stageMeta.stageOrder}: ${stageMeta.stageName}"
                                        stageOrder == 0 -> "Optional Site & Engineering Services"
                                        else -> stageItems.firstOrNull { it.stageName.isNotBlank() }?.stageName ?: "Stage $stageOrder"
                                    }
                                    val stageSubtotal = stageItems.sumOf { entry ->
                                        if (entry.category == LineItemCategory.DAMAGES_MINUS.name) -entry.totalPrice else entry.totalPrice
                                    }
                                    item(key = "stage_header_$stageOrder") {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                    Text(
                                                        text = stageTitle,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                                    )
                                                    if (stageMeta != null) {
                                                        Text(
                                                            text = "${stageMeta.durationDays} day(s) • Est. ${Formatters.formatDate(stageMeta.estimatedCompletionEpoch)}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = Formatters.formatNaira(stageSubtotal),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                            }
                                        }
                                    }
                                    items(stageItems, key = { it.id }) { item ->
                                        val isMinus = item.category == LineItemCategory.DAMAGES_MINUS.name
                                        val isService = item.category == LineItemCategory.SERVICE.name
                                        val isLabor = item.category == LineItemCategory.LABOR.name
                                        val isPlus = item.category == LineItemCategory.DAMAGES_PLUS.name
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(
                                                1.dp,
                                                when {
                                                    isLabor -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                                    isService -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
                                                    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                                }
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { editingSavedItem = item }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Text(
                                                            text = item.name,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.SemiBold,
                                                            modifier = Modifier.weight(1f, fill = false)
                                                        )
                                                        if (isService) {
                                                            StatusPill(
                                                                text = "Service",
                                                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                                            )
                                                        } else if (isLabor) {
                                                            StatusPill(
                                                                text = "Labor",
                                                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                            )
                                                        } else if (isPlus) {
                                                            StatusPill(
                                                                text = "+Buffer",
                                                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                                            )
                                                        }
                                                    }
                                                    if (item.specification.isNotBlank()) {
                                                        Text(item.specification, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    }
                                                    Text(
                                                        text = "${Formatters.formatQty(item.quantity)} ${item.unit} × ${Formatters.formatNaira(item.unitPrice)}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                                Text(
                                                    text = (if (isMinus) "-" else "") + Formatters.formatNaira(item.totalPrice),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isMinus) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            else -> {
                                // Stages Timeline & Dedicated Notes Card
                                item {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("Work Stages & Finish Dates", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "Adjust stage durations below to automatically recalculate milestone finish dates.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                items(details.stages.sortedBy { it.stageOrder }, key = { it.id }) { stage ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                Text("${stage.stageOrder}. ${stage.stageName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                                Text("${stage.durationDays} day(s) • ${stage.milestonePercent}% milestone", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Spacer(Modifier.height(4.dp))
                                                StatusPill(
                                                    text = "Est. ${Formatters.formatDate(stage.estimatedCompletionEpoch)}",
                                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                IconButton(
                                                    onClick = {
                                                        if (stage.durationDays > 1) {
                                                            onUpdateStageDuration(q.id, stage.id, stage.durationDays - 1)
                                                        }
                                                    },
                                                    enabled = stage.durationDays > 1,
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("stage_dec_${stage.id}")
                                                ) {
                                                    Icon(Icons.Default.Remove, contentDescription = "Decrease stage days")
                                                }
                                                Text(
                                                    text = "${stage.durationDays}d",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                IconButton(
                                                    onClick = {
                                                        onUpdateStageDuration(q.id, stage.id, stage.durationDays + 1)
                                                    },
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("stage_inc_${stage.id}")
                                                ) {
                                                    Icon(Icons.Default.Add, contentDescription = "Increase stage days")
                                                }
                                            }
                                        }
                                    }
                                }
                                item {
                                    Card(
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "Quotation Notes & Terms",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                TextButton(
                                                    onClick = { showEditNotesDialog = true },
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("detail_notes_card_edit_btn")
                                                ) {
                                                    Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Edit Notes")
                                                }
                                            }
                                            HorizontalDivider()
                                            Text(
                                                text = q.notes.ifBlank { "No custom payment terms or site notes added yet. Tap Edit Notes to include mobilization terms and quotation validity." },
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = if (q.notes.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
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
    }

    if (showPdfPreview && generatedPdf != null) {
        PdfPreviewDialog(
            pdfFile = generatedPdf,
            onDismiss = { showPdfPreview = false },
            onShare = {
                val shareIntent = QuotePdfGenerator.createShareIntent(
                    context,
                    generatedPdf,
                    details?.quotation?.title ?: "Quotation"
                )
                context.startActivity(android.content.Intent.createChooser(shareIntent, "Share Branded PDF"))
            },
            onOpenExternal = {
                val viewIntent = QuotePdfGenerator.createViewIntent(context, generatedPdf)
                try {
                    context.startActivity(viewIntent)
                } catch (_: Exception) {
                    val shareIntent = QuotePdfGenerator.createShareIntent(context, generatedPdf, "Quotation")
                    context.startActivity(android.content.Intent.createChooser(shareIntent, "Open PDF With"))
                }
            }
        )
    }

    if (showEditNotesDialog && details != null) {
        var notesDraft by remember(details.quotation.id) { mutableStateOf(details.quotation.notes) }
        AlertDialog(
            onDismissRequest = { showEditNotesDialog = false },
            title = { Text("Quotation Notes & Terms") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = notesDraft,
                        onValueChange = { notesDraft = it },
                        label = { Text("Notes shown on PDF & detail view") },
                        maxLines = 4,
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
                        onUpdateNotes(details.quotation.id, notesDraft)
                        showEditNotesDialog = false
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Save Notes")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showEditNotesDialog = false },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showEditHeaderDialog && details != null) {
        EditSavedQuoteHeaderDialog(
            details = details,
            onDismiss = { showEditHeaderDialog = false },
            onSave = { title, clientName, phone, address, logisticsFee, workers, startDate ->
                onUpdateHeaderAndLogistics(
                    details.quotation.id,
                    title,
                    clientName,
                    phone,
                    address,
                    logisticsFee,
                    workers,
                    startDate
                )
                showEditHeaderDialog = false
            }
        )
    }

    if (showAddSavedItemDialog && details != null) {
        val stageOptions = remember(details.stages) {
            val base = details.stages.sortedBy { it.stageOrder }.map { it.stageOrder to it.stageName }
            if (base.isEmpty()) listOf(1 to "Main Work") else base
        }
        AddCustomLineItemDialog(
            stageOptions = stageOptions,
            onDismiss = { showAddSavedItemDialog = false },
            onAdd = { cat, name, spec, qty, unit, rate, stageOrder, stageName ->
                onAddSavedLineItem(
                    details.quotation.id,
                    cat,
                    name,
                    spec,
                    qty,
                    unit,
                    rate,
                    stageOrder,
                    stageName
                )
                showAddSavedItemDialog = false
            }
        )
    }

    editingSavedItem?.let { item ->
        EditLineItemFlexibleDialog(
            title = "Edit Saved Line Item",
            initialName = item.name,
            initialSpecification = item.specification,
            initialQuantity = item.quantity,
            initialUnit = item.unit,
            initialUnitPrice = item.unitPrice,
            canResetOverride = false,
            onDelete = {
                onDeleteSavedLineItem(item.quotationId, item.id)
                editingSavedItem = null
            },
            onDismiss = { editingSavedItem = null },
            onApply = { newName, newSpec, newQty, newUnit, newRate ->
                onUpdateSavedLineItemFull(item.quotationId, item.id, newName, newSpec, newQty, newUnit, newRate)
                editingSavedItem = null
            }
        )
    }
}

@Composable
private fun EditSavedQuoteHeaderDialog(
    details: QuotationWithDetails,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        clientName: String,
        clientPhone: String,
        clientAddress: String,
        logisticsFee: Double,
        workerCount: Int,
        startDateEpoch: Long
    ) -> Unit
) {
    val q = details.quotation
    var title by remember(q.id) { mutableStateOf(q.title) }
    var clientName by remember(q.id) { mutableStateOf(q.clientName) }
    var clientPhone by remember(q.id) { mutableStateOf(q.clientPhone) }
    var clientAddress by remember(q.id) { mutableStateOf(q.clientAddress) }
    var logisticsText by remember(q.id) { mutableStateOf(q.logisticsFee.toLong().toString()) }
    var workersText by remember(q.id) { mutableStateOf(q.workerCount.toString()) }
    var startDateEpoch by remember(q.id) { mutableStateOf(q.projectStartDateEpoch) }
    var errMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Job & Transport") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                errMsg?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errMsg = null },
                    label = { Text("Job Title *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = clientName,
                    onValueChange = { clientName = it; errMsg = null },
                    label = { Text("Client Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = clientPhone,
                    onValueChange = { clientPhone = it },
                    label = { Text("Client Phone") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = clientAddress,
                    onValueChange = { clientAddress = it },
                    label = { Text("Site Address") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = workersText,
                        onValueChange = { workersText = it },
                        label = { Text("Workers") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.9f)
                    )
                    OutlinedTextField(
                        value = logisticsText,
                        onValueChange = { logisticsText = it; errMsg = null },
                        label = { Text("Transport Fee (₦)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1.5f)
                            .testTag("detail_header_logistics_input")
                    )
                }
                DatePickerField(
                    label = "Work Start Date",
                    dateEpoch = startDateEpoch,
                    onDateSelected = { startDateEpoch = it }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val logistics = logisticsText.toDoubleOrNull()
                    val workers = workersText.toIntOrNull() ?: q.workerCount
                    when {
                        title.isBlank() -> errMsg = "Job title cannot be blank."
                        clientName.isBlank() -> errMsg = "Client name cannot be blank."
                        logistics == null || logistics < 0.0 -> errMsg = "Enter a valid transport fee."
                        else -> onSave(
                            title,
                            clientName,
                            clientPhone,
                            clientAddress,
                            logistics,
                            workers.coerceAtLeast(1),
                            startDateEpoch
                        )
                    }
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("confirm_detail_header_btn")
            ) {
                Text("Save Changes")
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

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun PdfPreviewDialog(
    pdfFile: File,
    onDismiss: () -> Unit,
    onShare: () -> Unit,
    onOpenExternal: () -> Unit
) {
    var pages by remember(pdfFile) { mutableStateOf<List<Bitmap>>(emptyList()) }

    LaunchedEffect(pdfFile) {
        pages = withContext(Dispatchers.IO) {
            val bitmaps = mutableListOf<Bitmap>()
            try {
                ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        for (i in 0 until renderer.pageCount) {
                            renderer.openPage(i).use { page ->
                                val bmp = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                                bmp.eraseColor(android.graphics.Color.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                bitmaps.add(bmp)
                            }
                        }
                    }
                }
            } catch (_: Exception) {
            }
            bitmaps
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Branded PDF Preview", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close preview")
                    }
                }
                HorizontalDivider()
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .background(Color(0xFFE2E0D8)),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (pages.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(260.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    } else {
                        itemsIndexed(pages) { index, bmp ->
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Page ${index + 1} of ${pages.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF334155)
                                )
                                Card(elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "PDF page ${index + 1} of ${pages.size}",
                                        contentScale = ContentScale.FillWidth,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
                HorizontalDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = onOpenExternal, modifier = Modifier.weight(1f)) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open")
                    }
                    Button(onClick = onShare, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share PDF")
                    }
                }
            }
        }
    }
}

private fun parseChecklistFromJson(json: String?): List<String> {
    if (json.isNullOrBlank()) return emptyList()
    return try {
        val obj = org.json.JSONObject(json)
        val arr = obj.optJSONArray("clientChecklist") ?: return emptyList()
        buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optString(i)
                    .replace("[", "")
                    .replace("]", "")
                    .replace(Regex("\\s{2,}"), " ")
                    .trim()
                if (item.isNotBlank()) add(item)
            }
        }
    } catch (_: Exception) {
        emptyList()
    }
}
