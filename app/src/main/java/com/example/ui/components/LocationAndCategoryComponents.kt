// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.ALL_SELLER_PRODUCT_CATEGORIES
import com.example.domain.model.MARKET_OR_PLAZA_SUGGESTIONS
import com.example.domain.model.NIGERIA_STATES
import com.example.domain.model.encodeCsvList
import com.example.domain.model.lgasForState
import com.example.domain.model.parseCsvList

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NigeriaLocationSelector(
    state: String,
    lga: String,
    marketOrPlaza: String,
    onStateChange: (String) -> Unit,
    onLgaChange: (String) -> Unit,
    onMarketOrPlazaChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Directory Location (State • LGA • Market / Plaza)",
    showMarketSuggestions: Boolean = true
) {
    var stateExpanded by remember { mutableStateOf(false) }
    var lgaExpanded by remember { mutableStateOf(false) }
    val lgaOptions = remember(state) { lgasForState(state) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.LocationOn,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        // State Dropdown
        ExposedDropdownMenuBox(
            expanded = stateExpanded,
            onExpandedChange = { stateExpanded = it }
        ) {
            OutlinedTextField(
                value = state,
                onValueChange = {},
                readOnly = true,
                label = { Text("State") },
                placeholder = { Text("Select State (e.g. Lagos, FCT)") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = stateExpanded) },
                modifier = Modifier
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth()
                    .testTag("location_state_field"),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )
            ExposedDropdownMenu(
                expanded = stateExpanded,
                onDismissRequest = { stateExpanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Clear state") },
                    onClick = {
                        onStateChange("")
                        onLgaChange("")
                        stateExpanded = false
                    }
                )
                NIGERIA_STATES.forEach { st ->
                    DropdownMenuItem(
                        text = { Text(st) },
                        onClick = {
                            if (!st.equals(state, ignoreCase = true)) {
                                onLgaChange("")
                            }
                            onStateChange(st)
                            stateExpanded = false
                        }
                    )
                }
            }
        }

        // LGA Dropdown (cascading from State) + editable fallback
        ExposedDropdownMenuBox(
            expanded = lgaExpanded && lgaOptions.isNotEmpty(),
            onExpandedChange = { if (lgaOptions.isNotEmpty()) lgaExpanded = it }
        ) {
            OutlinedTextField(
                value = lga,
                onValueChange = onLgaChange,
                label = { Text("LGA / Area Council") },
                placeholder = {
                    Text(if (state.isBlank()) "Select State first or type LGA" else "Choose or type LGA")
                },
                trailingIcon = {
                    if (lgaOptions.isNotEmpty()) {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = lgaExpanded)
                    }
                },
                modifier = Modifier
                    .menuAnchor(MenuAnchorType.PrimaryEditable)
                    .fillMaxWidth()
                    .testTag("location_lga_field"),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )
            ExposedDropdownMenu(
                expanded = lgaExpanded && lgaOptions.isNotEmpty(),
                onDismissRequest = { lgaExpanded = false }
            ) {
                val filteredLgas = remember(lga, lgaOptions) {
                    val q = lga.trim()
                    if (q.isEmpty() || lgaOptions.any { it.equals(q, ignoreCase = true) }) lgaOptions
                    else lgaOptions.filter { it.contains(q, ignoreCase = true) }.ifEmpty { lgaOptions }
                }
                filteredLgas.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option) },
                        onClick = {
                            onLgaChange(option)
                            lgaExpanded = false
                        }
                    )
                }
            }
        }

        // Market / Plaza / Estate / Complex
        OutlinedTextField(
            value = marketOrPlaza,
            onValueChange = onMarketOrPlazaChange,
            label = { Text("Market / Plaza / Estate (optional)") },
            placeholder = { Text("e.g. Dei-Dei Market, Alaba Intl, Odunade Plaza") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Storefront,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("location_market_field"),
            shape = RoundedCornerShape(12.dp),
            singleLine = true
        )

        if (showMarketSuggestions) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                MARKET_OR_PLAZA_SUGGESTIONS.take(6).forEach { suggestion ->
                    SuggestionChip(
                        onClick = { onMarketOrPlazaChange(suggestion) },
                        label = {
                            Text(
                                text = suggestion,
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductCategoryMultiSelector(
    selectedCsv: String,
    onSelectedCsvChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Product Categories Sold"
) {
    val selectedList = remember(selectedCsv) { parseCsvList(selectedCsv) }
    var customCategory by remember { mutableStateOf("") }
    val allOptions = remember(selectedList) {
        (ALL_SELLER_PRODUCT_CATEGORIES + selectedList).distinctBy { it.lowercase() }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${selectedList.size} selected",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            allOptions.forEach { category ->
                val isSelected = selectedList.any { it.equals(category, ignoreCase = true) }
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        val next = if (isSelected) {
                            selectedList.filterNot { it.equals(category, ignoreCase = true) }
                        } else {
                            selectedList + category
                        }
                        onSelectedCsvChange(encodeCsvList(next))
                    },
                    label = { Text(category, style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(FilterChipDefaults.IconSize)
                            )
                        }
                    } else null,
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = customCategory,
                onValueChange = { customCategory = it },
                label = { Text("Add custom category") },
                placeholder = { Text("e.g. Granite & Marble") },
                modifier = Modifier
                    .weight(1f)
                    .testTag("custom_product_category_input"),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )
            IconButton(
                onClick = {
                    val trimmed = customCategory.trim()
                    if (trimmed.isNotBlank()) {
                        onSelectedCsvChange(encodeCsvList(selectedList + trimmed))
                        customCategory = ""
                    }
                },
                modifier = Modifier
                    .padding(top = 4.dp)
                    .testTag("add_custom_category_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add custom category",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
