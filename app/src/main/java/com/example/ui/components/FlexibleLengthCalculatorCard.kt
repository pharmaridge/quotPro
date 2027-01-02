// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.DimensionUnit
import com.example.domain.model.LengthDimensionEntry
import com.example.domain.model.computeLengthDimensionSummary
import java.util.Locale

/**
 * Simple, flexible multi-dimension length calculator for Auto Calculate.
 * Users add any number of length/dimension rows in mixed units (m, ft, cm, mm, in),
 * see the live combined total length (m & ft) and area (m²), and apply it straight to the quote.
 */
@Composable
fun FlexibleLengthCalculatorCard(
    entries: List<LengthDimensionEntry>,
    tradeShortTitle: String,
    onEntriesChange: (List<LengthDimensionEntry>) -> Unit,
    onApplyToTrade: () -> Unit,
    modifier: Modifier = Modifier
) {
    val summary = remember(entries) { computeLengthDimensionSummary(entries) }
    var expanded by remember { mutableStateOf(true) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("flexible_length_calculator_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Straighten,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Multi-Dimension Length Calculator",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Add lengths in any unit to auto-calculate total",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("length_calc_toggle_btn")
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Collapse length calculator" else "Expand length calculator"
                    )
                }
            }

            // Live Total Banner (always visible even when collapsed)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "TOTAL COMBINED LENGTH",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = String.format(Locale.US, "%.2f m  (%.1f ft)", summary.totalLengthMeters, summary.totalLengthFeet),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("length_calc_total_text")
                        )
                        Text(
                            text = if (summary.totalAreaSqMeters > 0.0) {
                                "${summary.totalPieces} pc(s) • Area: ${String.format(Locale.US, "%.2f m²", summary.totalAreaSqMeters)}"
                            } else {
                                "${summary.totalPieces} pc(s) • ${summary.breakdownText}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    FilledTonalButton(
                        onClick = onApplyToTrade,
                        enabled = summary.totalLengthMeters > 0.0,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("length_calc_apply_btn")
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Use Total", maxLines = 1)
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    entries.forEachIndexed { idx, entry ->
                        LengthDimensionRowCard(
                            index = idx,
                            entry = entry,
                            canRemove = entries.size > 1,
                            onChange = { updated ->
                                onEntriesChange(entries.map { if (it.id == entry.id) updated else it })
                            },
                            onRemove = {
                                onEntriesChange(entries.filterNot { it.id == entry.id })
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val nextIndex = entries.size + 1
                                onEntriesChange(
                                    entries + LengthDimensionEntry(
                                        label = "Section $nextIndex",
                                        length = 6.0,
                                        unit = entries.lastOrNull()?.unit ?: DimensionUnit.M,
                                        quantity = 1
                                    )
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("length_calc_add_row_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Dimension")
                        }
                        Button(
                            onClick = onApplyToTrade,
                            enabled = summary.totalLengthMeters > 0.0,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("length_calc_apply_full_btn")
                        ) {
                            Text("Apply to $tradeShortTitle", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LengthDimensionRowCard(
    index: Int,
    entry: LengthDimensionEntry,
    canRemove: Boolean,
    onChange: (LengthDimensionEntry) -> Unit,
    onRemove: () -> Unit
) {
    var lengthText by remember(entry.id) {
        mutableStateOf(if (entry.length == 0.0) "" else formatDimInput(entry.length))
    }
    var qtyText by remember(entry.id) {
        mutableStateOf(entry.safeQty.toString())
    }
    var widthText by remember(entry.id) {
        mutableStateOf(if (entry.width == 0.0) "" else formatDimInput(entry.width))
    }
    var unitExpanded by remember(entry.id) { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = entry.label,
                    onValueChange = { onChange(entry.copy(label = it)) },
                    label = { Text("Label") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("length_row_label_$index")
                )
                Text(
                    text = String.format(Locale.US, "= %.2f m", entry.totalLengthMeters),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (canRemove) {
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("length_row_remove_$index")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Remove dimension row",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = lengthText,
                    onValueChange = { raw ->
                        val cleaned = raw.filter { it.isDigit() || it == '.' }
                        lengthText = cleaned
                        onChange(entry.copy(length = cleaned.toDoubleOrNull() ?: 0.0))
                    },
                    label = { Text("Length") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1.1f)
                        .testTag("length_row_value_$index")
                )
                ExposedDropdownMenuBox(
                    expanded = unitExpanded,
                    onExpandedChange = { unitExpanded = !unitExpanded },
                    modifier = Modifier.weight(0.75f)
                ) {
                    OutlinedTextField(
                        value = entry.unit.shortLabel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Unit") },
                        singleLine = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = unitExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .testTag("length_row_unit_$index")
                    )
                    ExposedDropdownMenu(
                        expanded = unitExpanded,
                        onDismissRequest = { unitExpanded = false }
                    ) {
                        DimensionUnit.entries.forEach { u ->
                            DropdownMenuItem(
                                text = { Text("${u.shortLabel} (${u.label})") },
                                onClick = {
                                    onChange(entry.copy(unit = u))
                                    unitExpanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { raw ->
                        val cleaned = raw.filter { it.isDigit() }
                        qtyText = cleaned
                        val parsed = cleaned.toIntOrNull()?.coerceAtLeast(1) ?: 1
                        onChange(entry.copy(quantity = parsed))
                    },
                    label = { Text("Qty") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(0.65f)
                        .testTag("length_row_qty_$index")
                )
                OutlinedTextField(
                    value = widthText,
                    onValueChange = { raw ->
                        val cleaned = raw.filter { it.isDigit() || it == '.' }
                        widthText = cleaned
                        onChange(entry.copy(width = cleaned.toDoubleOrNull() ?: 0.0, widthUnit = entry.unit))
                    },
                    label = { Text("W (opt)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(0.85f)
                        .testTag("length_row_width_$index")
                )
            }
        }
    }
}

private fun formatDimInput(value: Double): String {
    return if (kotlin.math.abs(value - value.toLong().toDouble()) < 0.001) {
        value.toLong().toString()
    } else {
        String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
    }
}
