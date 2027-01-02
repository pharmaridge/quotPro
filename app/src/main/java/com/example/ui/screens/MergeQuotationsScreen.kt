// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.QuotationWithDetails
import com.example.data.local.UserSession
import com.example.domain.model.TradeType
import com.example.pdf.PdfStylePreset
import com.example.pdf.QuotePdfGenerator
import com.example.ui.components.PdfPreviewDialog
import com.example.ui.components.PdfStyleSelectorStrip
import com.example.ui.components.StatusPill
import com.example.ui.components.TradeAccentColor
import com.example.ui.components.tradeIconFor
import com.example.util.Formatters
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MergeQuotationsScreen(
    session: UserSession,
    quotations: List<QuotationWithDetails>,
    mergedPdfFile: File?,
    onBack: () -> Unit,
    onPreviewMergedPdf: (
        orderedQuotes: List<QuotationWithDetails>,
        title: String,
        notes: String,
        onReady: (File) -> Unit
    ) -> Unit,
    onSaveMergedPdf: (orderedQuotes: List<QuotationWithDetails>, title: String, notes: String) -> Unit,
    onPrintMergedPdf: (orderedQuotes: List<QuotationWithDetails>, title: String, notes: String) -> Unit,
    pdfStylePreset: PdfStylePreset = PdfStylePreset.CLASSIC_SLATE,
    onChangePdfStylePreset: (PdfStylePreset) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var searchQuery by remember { mutableStateOf("") }
    var tradeFilter by remember { mutableStateOf<TradeType?>(null) }
    var statusFilter by remember { mutableStateOf<String?>(null) }
    var sortOrder by remember { mutableStateOf(QuoteSortOrder.NEWEST) }
    var sortMenuExpanded by remember { mutableStateOf(false) }

    // Stores quotation IDs strictly in the numeric order tapped (1, 2, 3...)
    var selectedOrderIds by remember { mutableStateOf<List<Long>>(emptyList()) }
    var mergedTitle by remember { mutableStateOf("Consolidated Project Quotation & Final Bill") }
    var mergedNotes by remember {
        mutableStateOf(
            "Combined itemized BOQ schedule across all selected quotations, followed by the Consolidated Final Bill summary."
        )
    }
    var showMetaDialog by remember { mutableStateOf(false) }
    var showMergedPreview by remember { mutableStateOf(false) }

    BackHandler(enabled = !showMergedPreview && !showMetaDialog) {
        onBack()
    }

    val enabledTrades = remember(session) { session.enabledTrades() }
    val quoteById = remember(quotations) { quotations.associateBy { it.quotation.id } }

    // Prune any IDs that no longer exist if a quote was deleted
    LaunchedEffect(quotations) {
        val validIds = quotations.map { it.quotation.id }.toSet()
        val pruned = selectedOrderIds.filter { it in validIds }
        if (pruned != selectedOrderIds) {
            selectedOrderIds = pruned
        }
    }

    val sortedFilteredQuotes = remember(quotations, searchQuery, tradeFilter, statusFilter, sortOrder) {
        filterAndSortQuotations(
            quotations = quotations,
            searchQuery = searchQuery,
            tradeFilter = tradeFilter,
            statusFilter = statusFilter,
            projectIdFilter = null,
            sortOrder = sortOrder,
            customerIdFilter = null
        )
    }

    val selectedOrderedQuotes = remember(selectedOrderIds, quoteById) {
        selectedOrderIds.mapNotNull { quoteById[it] }
    }
    val finalBillTotals = remember(selectedOrderedQuotes) {
        QuotePdfGenerator.computeMergedQuoteTotals(selectedOrderedQuotes)
    }

    fun toggleSelection(quoteId: Long) {
        selectedOrderIds = if (quoteId in selectedOrderIds) {
            selectedOrderIds.filterNot { it == quoteId }
        } else {
            selectedOrderIds + quoteId
        }
    }

    fun moveSelectedOrder(quoteId: Long, delta: Int) {
        val idx = selectedOrderIds.indexOf(quoteId)
        val targetIdx = idx + delta
        if (idx < 0 || targetIdx !in selectedOrderIds.indices) return
        val mutable = selectedOrderIds.toMutableList()
        val item = mutable.removeAt(idx)
        mutable.add(targetIdx, item)
        selectedOrderIds = mutable
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Merge Quotations",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${selectedOrderedQuotes.size} of ${quotations.size} selected in PDF order",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("merge_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to home")
                    }
                },
                actions = {
                    if (sortedFilteredQuotes.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                val visibleIds = sortedFilteredQuotes.map { it.quotation.id }
                                val missing = visibleIds.filterNot { it in selectedOrderIds }
                                selectedOrderIds = selectedOrderIds + missing
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("merge_select_all_btn")
                        ) {
                            Text("Select All")
                        }
                    }
                    if (selectedOrderIds.isNotEmpty()) {
                        TextButton(
                            onClick = { selectedOrderIds = emptyList() },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("merge_clear_btn")
                        ) {
                            Text("Clear")
                        }
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 6.dp,
                shadowElevation = 10.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("merge_final_bill_bar")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "CONSOLIDATED FINAL BILL (${selectedOrderedQuotes.size} QUOTES)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = Formatters.formatNaira(finalBillTotals.grandTotalNgn),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("merge_final_bill_total")
                            )
                            if (selectedOrderedQuotes.isNotEmpty()) {
                                Text(
                                    text = "Mat ${Formatters.formatNaira(finalBillTotals.totalMaterialsNgn)} • Labor ${Formatters.formatNaira(finalBillTotals.totalWorkmanshipNgn)} • Srv ${Formatters.formatNaira(finalBillTotals.totalServicesNgn)} • Trans ${Formatters.formatNaira(finalBillTotals.totalLogisticsNgn)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Text(
                                    text = "Tap saved quotations above to assign PDF sequence 1, 2, 3...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { showMetaDialog = true },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("merge_edit_meta_btn")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Title")
                        }
                    }

                    Text(
                        text = "PDF Style: ${pdfStylePreset.label}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    PdfStyleSelectorStrip(
                        selectedStyle = pdfStylePreset,
                        onSelectStyle = onChangePdfStylePreset
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                onPreviewMergedPdf(selectedOrderedQuotes, mergedTitle, mergedNotes) {
                                    showMergedPreview = true
                                }
                            },
                            enabled = selectedOrderedQuotes.isNotEmpty(),
                            modifier = Modifier
                                .weight(1.45f)
                                .height(48.dp)
                                .testTag("merge_preview_pdf_btn")
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Merge & Preview", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { onPrintMergedPdf(selectedOrderedQuotes, mergedTitle, mergedNotes) },
                            enabled = selectedOrderedQuotes.isNotEmpty(),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .weight(0.85f)
                                .height(48.dp)
                                .testTag("merge_print_pdf_btn")
                        ) {
                            Icon(Icons.Default.Print, contentDescription = "Print merged PDF", modifier = Modifier.size(18.dp))
                        }
                        OutlinedButton(
                            onClick = { onSaveMergedPdf(selectedOrderedQuotes, mergedTitle, mergedNotes) },
                            enabled = selectedOrderedQuotes.isNotEmpty(),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .weight(0.85f)
                                .height(48.dp)
                                .testTag("merge_save_pdf_btn")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = "Save merged PDF", modifier = Modifier.size(18.dp))
                        }
                        OutlinedButton(
                            onClick = {
                                onPreviewMergedPdf(selectedOrderedQuotes, mergedTitle, mergedNotes) { file ->
                                    val intent = QuotePdfGenerator.createShareIntent(
                                        context = context,
                                        pdfFile = file,
                                        quoteTitle = mergedTitle
                                    )
                                    context.startActivity(Intent.createChooser(intent, "Share Consolidated Final Bill PDF"))
                                }
                            },
                            enabled = selectedOrderedQuotes.isNotEmpty(),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .weight(0.85f)
                                .height(48.dp)
                                .testTag("merge_share_pdf_btn")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "Share merged PDF", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FormatListNumbered,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Tap any saved quotation below to stamp its numeric PDF order (1, 2, 3...). The exported PDF writes each quotation in that exact order and ends with the Consolidated Final Bill.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                if (selectedOrderedQuotes.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "PDF Write Sequence",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(selectedOrderedQuotes.size) { index ->
                                    val q = selectedOrderedQuotes[index].quotation
                                    AssistChip(
                                        onClick = { toggleSelection(q.id) },
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primary),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "${index + 1}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        },
                                        trailingIcon = {
                                            Icon(Icons.Default.Close, contentDescription = "Remove from merge", modifier = Modifier.size(14.dp))
                                        },
                                        label = {
                                            Text(
                                                text = q.quoteNumber,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        modifier = Modifier.testTag("merge_sequence_chip_${index + 1}")
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search saved quotations by client, title, or ref...") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Default.Clear, contentDescription = "Clear search")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("merge_search_input")
                        )

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                Box {
                                    FilterChip(
                                        selected = sortOrder != QuoteSortOrder.NEWEST,
                                        onClick = { sortMenuExpanded = true },
                                        leadingIcon = {
                                            Icon(Icons.Default.Sort, contentDescription = null, modifier = Modifier.size(16.dp))
                                        },
                                        label = { Text("Sort: ${sortOrder.label}") },
                                        modifier = Modifier.testTag("merge_sort_btn")
                                    )
                                    DropdownMenu(
                                        expanded = sortMenuExpanded,
                                        onDismissRequest = { sortMenuExpanded = false }
                                    ) {
                                        QuoteSortOrder.entries.forEach { order ->
                                            DropdownMenuItem(
                                                text = { Text(order.label) },
                                                leadingIcon = if (sortOrder == order) {
                                                    { Icon(Icons.Default.Check, contentDescription = null) }
                                                } else null,
                                                onClick = {
                                                    sortOrder = order
                                                    sortMenuExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                            items(
                                listOf(
                                    null to "Any Status",
                                    "DRAFT" to "Draft",
                                    "SENT" to "Sent",
                                    "APPROVED" to "Approved"
                                )
                            ) { (key, label) ->
                                FilterChip(
                                    selected = statusFilter == key,
                                    onClick = {
                                        statusFilter = if (key != null && statusFilter == key) null else key
                                    },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("merge_status_${key?.lowercase() ?: "all"}")
                                )
                            }
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = tradeFilter == null,
                                    onClick = { tradeFilter = null },
                                    label = { Text("All Verticals (${quotations.size})") },
                                    modifier = Modifier.testTag("merge_filter_all")
                                )
                            }
                            items(enabledTrades) { trade ->
                                FilterChip(
                                    selected = tradeFilter == trade,
                                    onClick = { tradeFilter = if (tradeFilter == trade) null else trade },
                                    label = { Text(trade.shortTitle) },
                                    modifier = Modifier.testTag("merge_filter_${trade.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                if (sortedFilteredQuotes.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PostAdd,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = if (quotations.isEmpty()) "No Saved Quotations Yet" else "No Matching Quotations",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (quotations.isEmpty()) {
                                        "Create and save at least one quotation from Draft Quotation, then come back here to merge multiple quotes into a final bill."
                                    } else {
                                        "Clear search or status filters to see all saved quotations."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(sortedFilteredQuotes, key = { it.quotation.id }) { details ->
                        val q = details.quotation
                        val orderIndex = selectedOrderIds.indexOf(q.id)
                        val isSelected = orderIndex >= 0
                        val orderNumber = orderIndex + 1
                        val trade = TradeType.entries.find { it.name == q.tradeType } ?: TradeType.ALUMINUM
                        val accent = TradeAccentColor(trade)

                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                }
                            ),
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { toggleSelection(q.id) }
                                .testTag("merge_quote_card_${q.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Numeric selection badge (1, 2, 3...)
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                            .testTag("merge_order_badge_${q.id}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "$orderNumber",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                } else {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = "Select quotation for merge",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = tradeIconFor(trade),
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = q.quoteNumber,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        StatusPill(
                                            text = trade.shortTitle,
                                            containerColor = accent.copy(alpha = 0.14f),
                                            contentColor = accent
                                        )
                                        StatusPill(
                                            text = q.status,
                                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                    Text(
                                        text = q.title.ifBlank { "${trade.shortTitle} Quotation" },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${q.clientName.ifBlank { "Unnamed Client" }} • ${details.items.size} items • ${Formatters.formatDate(q.updatedAt)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = Formatters.formatNaira(q.grandTotal),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                if (isSelected) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        IconButton(
                                            onClick = { moveSelectedOrder(q.id, -1) },
                                            enabled = orderIndex > 0,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("merge_move_up_${q.id}")
                                        ) {
                                            Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Move up in PDF order")
                                        }
                                        IconButton(
                                            onClick = { moveSelectedOrder(q.id, +1) },
                                            enabled = orderIndex < selectedOrderIds.lastIndex,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("merge_move_down_${q.id}")
                                        ) {
                                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Move down in PDF order")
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

    if (showMetaDialog) {
        var draftTitle by remember(mergedTitle) { mutableStateOf(mergedTitle) }
        var draftNotes by remember(mergedNotes) { mutableStateOf(mergedNotes) }
        AlertDialog(
            onDismissRequest = { showMetaDialog = false },
            title = { Text("Consolidated PDF Header & Notes") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = draftTitle,
                        onValueChange = { draftTitle = it },
                        label = { Text("Consolidated Bill Title") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("merge_title_input")
                    )
                    OutlinedTextField(
                        value = draftNotes,
                        onValueChange = { draftNotes = it },
                        label = { Text("Final Bill Terms / Notes") },
                        minLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("merge_notes_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        mergedTitle = draftTitle.trim().ifBlank { "Consolidated Project Quotation & Final Bill" }
                        mergedNotes = draftNotes.trim()
                        showMetaDialog = false
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("merge_save_meta_btn")
                ) {
                    Text("Apply")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showMetaDialog = false },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showMergedPreview && mergedPdfFile != null) {
        PdfPreviewDialog(
            pdfFile = mergedPdfFile,
            title = "Merged Quotations & Final Bill",
            onDismiss = { showMergedPreview = false },
            onSavePdf = { onSaveMergedPdf(selectedOrderedQuotes, mergedTitle, mergedNotes) },
            onSharePdf = {
                val shareIntent = QuotePdfGenerator.createShareIntent(
                    context = context,
                    pdfFile = mergedPdfFile,
                    quoteTitle = mergedTitle
                )
                context.startActivity(Intent.createChooser(shareIntent, "Share Consolidated Final Bill PDF"))
            },
            onOpenExternal = {
                runCatching {
                    context.startActivity(QuotePdfGenerator.createViewIntent(context, mergedPdfFile))
                }.onFailure {
                    Toast.makeText(context, "No external PDF viewer installed.", Toast.LENGTH_SHORT).show()
                }
            },
            onPrintPdf = { onPrintMergedPdf(selectedOrderedQuotes, mergedTitle, mergedNotes) },
            selectedStyle = pdfStylePreset,
            onSelectStyle = { newStyle ->
                onChangePdfStylePreset(newStyle)
                onPreviewMergedPdf(selectedOrderedQuotes, mergedTitle, mergedNotes) {}
            }
        )
    }
}
