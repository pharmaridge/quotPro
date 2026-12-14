// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.QuoteDraftingMode
import com.example.domain.model.QuoteExecutionMode
import com.example.domain.model.QuoteWorkCategory
import com.example.domain.model.TradeType
import com.example.ui.components.StatusPill
import com.example.ui.components.TradeAccentColor
import com.example.ui.components.tradeIconFor

enum class TradeCategoryGroup(val label: String) {
    ALL("All"),
    BUILDING("Building"),
    FINISHES("Finishes"),
    MEP_SOLAR("MEP & Solar"),
    OUTDOOR_HIRE("Outdoor & Hire")
}

internal fun tradeGroupFor(trade: TradeType): TradeCategoryGroup = when (trade) {
    TradeType.EXCAVATION_CONCRETE,
    TradeType.BLOCKWORK,
    TradeType.IRON_BENDING,
    TradeType.ROOFING_WOOD,
    TradeType.PLASTERING,
    TradeType.WELDING,
    TradeType.ALUMINUM -> TradeCategoryGroup.BUILDING

    TradeType.PAINTING,
    TradeType.TILING,
    TradeType.POP,
    TradeType.CABINETRY_JOINERY,
    TradeType.GLASS_CUBICLES -> TradeCategoryGroup.FINISHES

    TradeType.ELECTRICAL,
    TradeType.PLUMBING,
    TradeType.BOREHOLE_WATER,
    TradeType.SOLAR,
    TradeType.HVAC_AC,
    TradeType.SECURITY_CCTV,
    TradeType.SMART_ACCESS -> TradeCategoryGroup.MEP_SOLAR

    TradeType.INTERLOCK,
    TradeType.LANDSCAPING,
    TradeType.SCAFFOLD_RENTAL -> TradeCategoryGroup.OUTDOOR_HIRE
}

@Composable
fun GuidedDraftWizardSection(
    guidedStep: Int,
    enabledTrades: List<TradeType>,
    selectedTrade: TradeType,
    draftingMode: QuoteDraftingMode,
    executionMode: QuoteExecutionMode,
    workCategory: QuoteWorkCategory,
    onSelectTradeAndNext: (TradeType) -> Unit,
    onSelectDraftingModeAndNext: (QuoteDraftingMode) -> Unit,
    onSelectExecutionMode: (QuoteExecutionMode) -> Unit,
    onSelectWorkCategory: (QuoteWorkCategory) -> Unit,
    onCompleteGuidedEntry: () -> Unit
) {
    val showTradeStep = enabledTrades.size > 1
    val totalSteps = if (showTradeStep) 3 else 2
    val displayStepNumber = if (showTradeStep) guidedStep + 1 else guidedStep.coerceAtLeast(1)

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Simple high-contrast guided progress pill strip
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Quick Quote Guide",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                StatusPill(
                    text = "Step $displayStepNumber of $totalSteps",
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            }
        }

        when (guidedStep) {
            0 -> {
                var tradeQuery by remember { mutableStateOf("") }
                var selectedGroup by remember { mutableStateOf(TradeCategoryGroup.ALL) }

                Text(
                    text = "What type of work is this?",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Tap the trade you want to quote",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (enabledTrades.size > 6) {
                    val availableGroups = remember(enabledTrades) {
                        val present = enabledTrades.map { tradeGroupFor(it) }.toSet()
                        listOf(TradeCategoryGroup.ALL) + TradeCategoryGroup.entries.filter {
                            it != TradeCategoryGroup.ALL && it in present
                        }
                    }
                    OutlinedTextField(
                        value = tradeQuery,
                        onValueChange = { tradeQuery = it },
                        placeholder = { Text("Search trade (e.g. Painting, Roofing, Solar)...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = if (tradeQuery.isNotEmpty()) {
                            {
                                IconButton(
                                    onClick = { tradeQuery = "" },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear trade search")
                                }
                            }
                        } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("guided_trade_search_input")
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(availableGroups, key = { it.name }) { group ->
                            FilterChip(
                                selected = selectedGroup == group,
                                onClick = { selectedGroup = group },
                                label = { Text(group.label) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("guided_trade_group_${group.name.lowercase()}")
                            )
                        }
                    }
                }

                val filteredTrades = remember(enabledTrades, tradeQuery, selectedGroup) {
                    val q = tradeQuery.trim()
                    enabledTrades.filter { trade ->
                        val matchesGroup = selectedGroup == TradeCategoryGroup.ALL || tradeGroupFor(trade) == selectedGroup
                        val matchesQuery = q.isEmpty() ||
                            trade.shortTitle.contains(q, ignoreCase = true) ||
                            trade.title.contains(q, ignoreCase = true) ||
                            trade.subtitle.contains(q, ignoreCase = true)
                        matchesGroup && matchesQuery
                    }
                }

                if (filteredTrades.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "No matching trade found.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = {
                                    tradeQuery = ""
                                    selectedGroup = TradeCategoryGroup.ALL
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("Show All")
                            }
                        }
                    }
                } else {
                    val rows = filteredTrades.chunked(2)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        rows.forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { trade ->
                                    GuidedTradeGridCard(
                                        trade = trade,
                                        isSelected = trade == selectedTrade,
                                        onClick = { onSelectTradeAndNext(trade) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                Text(
                    text = "How do you want to draft it?",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${selectedTrade.shortTitle} • Tap one option to continue",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                GuidedBigOptionCard(
                    title = "Auto Calculate",
                    subtitle = "Enter room sizes, blocks, or points — app calculates all materials, stages & labor automatically",
                    badge = "Easy • Recommended",
                    icon = Icons.Default.AutoAwesome,
                    selected = draftingMode == QuoteDraftingMode.AUTO,
                    onClick = { onSelectDraftingModeAndNext(QuoteDraftingMode.AUTO) },
                    testTag = "guided_mode_auto"
                )

                GuidedBigOptionCard(
                    title = "Manual Input",
                    subtitle = "Type your own item names, quantity, unit price or total price row by row",
                    badge = "Full Freedom",
                    icon = Icons.Default.EditNote,
                    selected = draftingMode == QuoteDraftingMode.MANUAL,
                    onClick = { onSelectDraftingModeAndNext(QuoteDraftingMode.MANUAL) },
                    testTag = "guided_mode_manual"
                )
            }

            else -> {
                Text(
                    text = "Who supplies & what job?",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${selectedTrade.shortTitle} • ${draftingMode.title}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )

                // Card 1: Materials + Labor vs Labor
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "1. Materials & Labor",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        GuidedClassificationChoiceRow(
                            title = "Materials + Labor",
                            subtitle = "Supply materials AND do the work",
                            icon = Icons.Default.Inventory2,
                            selected = executionMode == QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
                            onClick = { onSelectExecutionMode(QuoteExecutionMode.FULL_SUPPLY_AND_WORK) },
                            testTag = "guided_exec_full"
                        )
                        GuidedClassificationChoiceRow(
                            title = "Labor",
                            subtitle = "Client buys materials — charge workmanship only",
                            icon = Icons.Default.Engineering,
                            selected = executionMode == QuoteExecutionMode.LABOR_ONLY,
                            onClick = { onSelectExecutionMode(QuoteExecutionMode.LABOR_ONLY) },
                            testTag = "guided_exec_labor"
                        )
                    }
                }

                // Card 2 Directly Under: Fresh Work vs Maintenance
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "2. Fresh Work or Maintenance?",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        GuidedClassificationChoiceRow(
                            title = "Fresh Work",
                            subtitle = "New building work or brand-new installation",
                            icon = Icons.Default.Build,
                            selected = workCategory == QuoteWorkCategory.CONSTRUCTION,
                            onClick = { onSelectWorkCategory(QuoteWorkCategory.CONSTRUCTION) },
                            testTag = "guided_cat_fresh"
                        )
                        GuidedClassificationChoiceRow(
                            title = "Maintenance",
                            subtitle = "Repair, fault fixing, or servicing old work",
                            icon = Icons.Default.Handyman,
                            selected = workCategory == QuoteWorkCategory.MAINTENANCE,
                            onClick = { onSelectWorkCategory(QuoteWorkCategory.MAINTENANCE) },
                            testTag = "guided_cat_maintenance"
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))

                Button(
                    onClick = onCompleteGuidedEntry,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("guided_start_inputs_btn")
                ) {
                    Text(
                        text = if (draftingMode == QuoteDraftingMode.MANUAL) {
                            "Start Manual Input"
                        } else {
                            "Start Auto Calculator"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null
                    )
                }
            }
        }
    }
}

@Composable
private fun GuidedTradeGridCard(
    trade: TradeType,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = TradeAccentColor(trade)
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else accent.copy(alpha = 0.4f)
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("guided_trade_${trade.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accent.copy(alpha = 0.14f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = tradeIconFor(trade),
                            contentDescription = trade.title,
                            tint = accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Selected",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Text(
                text = trade.shortTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = trade.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GuidedBigOptionCard(
    title: String,
    subtitle: String,
    badge: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    StatusPill(
                        text = badge,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Choose $title",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun GuidedClassificationChoiceRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f)
        },
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
