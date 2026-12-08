// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.model.*
import com.example.ui.components.DimensionFieldWithUnit
import com.example.util.Formatters
import kotlin.math.roundToInt

@Composable
fun AluminumConfigSection(
    config: AluminumConfig,
    onChange: (AluminumConfig) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        EnumDropdownField(
            label = "How to Quote This Job",
            selectedLabel = config.approach.label,
            options = AluminumApproach.entries,
            optionLabel = { it.label },
            onSelect = { onChange(config.copy(approach = it)) },
            testTag = "alum_approach_dropdown"
        )
        ApproachHintBanner(text = config.approach.summary)

        EnumDropdownField(
            label = "Window or Door Style",
            selectedLabel = config.subtype.label,
            options = AluminumWorkSubtype.entries,
            optionLabel = { it.label },
            onSelect = { onChange(config.copy(subtype = it)) },
            testTag = "alum_subtype_dropdown"
        )

        if (config.approach != AluminumApproach.LABOR_AND_ACCESSORIES_ONLY) {
            EnumDropdownField(
                label = "Profile Thickness (Gauge)",
                selectedLabel = config.gauge.label,
                options = AluminumGauge.entries,
                optionLabel = { it.label },
                onSelect = { onChange(config.copy(gauge = it)) },
                testTag = "alum_gauge_dropdown"
            )
            EnumDropdownField(
                label = "Glass Type",
                selectedLabel = config.glassOption.label,
                options = GlassOption.entries,
                optionLabel = { it.label },
                onSelect = { onChange(config.copy(glassOption = it)) },
                testTag = "alum_glass_dropdown"
            )
            val finishes = listOf("Powder-Coated Black", "Anodized Silver", "Champagne Gold", "Ivory White", "Wood-Grain")
            EnumDropdownField(
                label = "Frame Color / Finish",
                selectedLabel = config.profileFinish,
                options = finishes,
                optionLabel = { it },
                onSelect = { onChange(config.copy(profileFinish = it)) },
                testTag = "alum_finish_dropdown"
            )
        }

        if (config.approach == AluminumApproach.FULL_SUPPLY_AND_INSTALL) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Aluminum Bar Length at Market", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(6.4 to "6.4m (21ft Full)", 5.8 to "5.8m (19ft Short)").forEach { (len, lbl) ->
                        FilterChip(
                            selected = kotlin.math.abs(config.standardLengthMeters - len) < 0.05,
                            onClick = { onChange(config.copy(standardLengthMeters = len)) },
                            label = { Text(lbl) }
                        )
                    }
                }
            }
            Column {
                Text(
                    text = "Extra Offcut Allowance: ${config.wastagePercent.toInt()}%",
                    style = MaterialTheme.typography.titleSmall
                )
                Slider(
                    value = config.wastagePercent.toFloat(),
                    onValueChange = { onChange(config.copy(wastagePercent = it.roundToInt().toDouble())) },
                    valueRange = 4f..18f,
                    steps = 13,
                    modifier = Modifier.testTag("alum_wastage_slider")
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Add Mosquito Net Frame & Mesh", style = MaterialTheme.typography.titleSmall)
                Text("Includes net profile bars & fiberglass mosquito net", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = config.includeMosquitoNet,
                onCheckedChange = { onChange(config.copy(includeMosquitoNet = it)) },
                modifier = Modifier.testTag("alum_net_switch")
            )
        }

        HorizontalDivider()
        DimensionEntriesHeader(
            title = "Window & Door Sizes (Any Unit)",
            onAdd = {
                val next = config.entries + DimensionEntry(
                    label = "Opening ${config.entries.size + 1}",
                    width = 1200.0,
                    widthUnit = DimensionUnit.MM,
                    height = 1200.0,
                    heightUnit = DimensionUnit.MM,
                    quantity = 1
                )
                onChange(config.copy(entries = next))
            },
            addTag = "alum_add_opening"
        )

        config.entries.forEachIndexed { idx, entry ->
            DimensionEntryCard(
                entry = entry,
                canDelete = config.entries.size > 1,
                onUpdate = { updated ->
                    val list = config.entries.toMutableList().apply { set(idx, updated) }
                    onChange(config.copy(entries = list))
                },
                onDelete = {
                    val list = config.entries.toMutableList().apply { removeAt(idx) }
                    onChange(config.copy(entries = list))
                },
                tagPrefix = "alum_entry_$idx"
            )
        }
    }
}

@Composable
fun WeldingConfigSection(
    config: WeldingConfig,
    onChange: (WeldingConfig) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        EnumDropdownField(
            label = "How to Quote This Job",
            selectedLabel = config.approach.label,
            options = WeldingApproach.entries,
            optionLabel = { it.label },
            onSelect = { onChange(config.copy(approach = it)) },
            testTag = "weld_approach_dropdown"
        )
        ApproachHintBanner(text = config.approach.summary)

        EnumDropdownField(
            label = "Metalwork Item",
            selectedLabel = config.subtype.label,
            options = WeldingWorkSubtype.entries,
            optionLabel = { it.label },
            onSelect = { onChange(config.copy(subtype = it)) },
            testTag = "weld_subtype_dropdown"
        )
        EnumDropdownField(
            label = "Main Frame Pipe / Angle Iron",
            selectedLabel = config.steelSection.label,
            options = SteelSectionType.entries,
            optionLabel = { it.label },
            onSelect = { onChange(config.copy(steelSection = it)) },
            testTag = "weld_section_dropdown"
        )

        val designStyles = listOf(
            "Modern Geometric + Anti-Rust",
            "Vertical Picket Minimalist",
            "Laser-Cut Floral Motif",
            "Heavy Industrial Grille"
        )
        EnumDropdownField(
            label = "Design Style",
            selectedLabel = config.designStyle,
            options = designStyles,
            optionLabel = { it },
            onSelect = { onChange(config.copy(designStyle = it)) },
            testTag = "weld_design_dropdown"
        )

        if (config.approach != WeldingApproach.REPAIR_REHAB_REWORK) {
            Column {
                Text(
                    text = "Gap Between Burglary Bars: ${config.barSpacingMm.toInt()} mm",
                    style = MaterialTheme.typography.titleSmall
                )
                Slider(
                    value = config.barSpacingMm.toFloat(),
                    onValueChange = { onChange(config.copy(barSpacingMm = it.roundToInt().toDouble())) },
                    valueRange = 80f..220f,
                    steps = 13,
                    modifier = Modifier.testTag("weld_spacing_slider")
                )
            }
            Column {
                Text(
                    text = "Steel Offcut Allowance: ${config.wastagePercent.toInt()}%",
                    style = MaterialTheme.typography.titleSmall
                )
                Slider(
                    value = config.wastagePercent.toFloat(),
                    onValueChange = { onChange(config.copy(wastagePercent = it.roundToInt().toDouble())) },
                    valueRange = 4f..18f,
                    steps = 13,
                    modifier = Modifier.testTag("weld_wastage_slider")
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Add Red Oxide Anti-Rust & Gloss Paint", style = MaterialTheme.typography.titleSmall)
                Text("Includes anti-rust primer and final spray paint", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = config.includeAntiRustAndPaint,
                onCheckedChange = { onChange(config.copy(includeAntiRustAndPaint = it)) },
                modifier = Modifier.testTag("weld_antirust_switch")
            )
        }

        HorizontalDivider()
        DimensionEntriesHeader(
            title = "Gate, Burglary & Railing Sizes",
            onAdd = {
                val next = config.entries + DimensionEntry(
                    label = "Unit ${config.entries.size + 1}",
                    width = 4.0,
                    widthUnit = DimensionUnit.FT,
                    height = 4.0,
                    heightUnit = DimensionUnit.FT,
                    quantity = 1
                )
                onChange(config.copy(entries = next))
            },
            addTag = "weld_add_opening"
        )

        config.entries.forEachIndexed { idx, entry ->
            DimensionEntryCard(
                entry = entry,
                canDelete = config.entries.size > 1,
                onUpdate = { updated ->
                    val list = config.entries.toMutableList().apply { set(idx, updated) }
                    onChange(config.copy(entries = list))
                },
                onDelete = {
                    val list = config.entries.toMutableList().apply { removeAt(idx) }
                    onChange(config.copy(entries = list))
                },
                tagPrefix = "weld_entry_$idx"
            )
        }
    }
}

@Composable
fun BlockworkConfigSection(
    config: BlockworkConfig,
    blockDamageSummary: BlockDamageSummary?,
    onChange: (BlockworkConfig) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        EnumDropdownField(
            label = "How to Quote This Work",
            selectedLabel = config.approach.label,
            options = BlockworkApproach.entries,
            optionLabel = { it.label },
            onSelect = { onChange(config.copy(approach = it)) },
            testTag = "block_approach_dropdown"
        )
        ApproachHintBanner(text = config.approach.summary)

        EnumDropdownField(
            label = "Part of Building",
            selectedLabel = config.scope.label,
            options = BlockworkScope.entries,
            optionLabel = { it.label },
            onSelect = { onChange(config.copy(scope = it)) },
            testTag = "block_scope_dropdown"
        )
        EnumDropdownField(
            label = "Block Size",
            selectedLabel = config.blockSize.label,
            options = BlockSize.entries,
            optionLabel = { it.label },
            onSelect = { onChange(config.copy(blockSize = it)) },
            testTag = "block_size_dropdown"
        )
        EnumDropdownField(
            label = "Cement & Sand Mix Ratio",
            selectedLabel = config.mortarMixRatio.label,
            options = MortarMixRatio.entries,
            optionLabel = { it.label },
            onSelect = { onChange(config.copy(mortarMixRatio = it)) },
            testTag = "block_mortar_dropdown"
        )

        if (config.scope.includesFoundation) {
            DimensionFieldWithUnit(
                label = "Foundation Depth (Trench Depth)",
                value = config.foundationDepth,
                unit = config.foundationDepthUnit,
                onValueChange = { onChange(config.copy(foundationDepth = it)) },
                onUnitChange = { onChange(config.copy(foundationDepthUnit = it)) },
                testTagPrefix = "block_fdn_depth"
            )
            DimensionFieldWithUnit(
                label = "Trench Width (For Concrete Footing)",
                value = config.trenchWidth,
                unit = config.trenchWidthUnit,
                onValueChange = { onChange(config.copy(trenchWidth = it)) },
                onUnitChange = { onChange(config.copy(trenchWidthUnit = it)) },
                testTagPrefix = "block_trench_width"
            )
            ToggleSettingRow(
                title = "Add Setting-Out Pegs, Profile Boards & Lines",
                subtitle = "Includes pegs & nylon lines for marking foundation trenches",
                checked = config.settingOutIncluded,
                onCheckedChange = { onChange(config.copy(settingOutIncluded = it)) },
                testTag = "block_setting_out_switch"
            )
        }

        if (config.scope.includesSuperstructure) {
            DimensionFieldWithUnit(
                label = "Wall Height (DPC to Roof Beam)",
                value = config.superstructureHeight,
                unit = config.superstructureHeightUnit,
                onValueChange = { onChange(config.copy(superstructureHeight = it)) },
                onUnitChange = { onChange(config.copy(superstructureHeightUnit = it)) },
                testTagPrefix = "block_super_height"
            )
            var dedFocused by remember { mutableStateOf(false) }
            var dedText by remember {
                mutableStateOf(
                    if (config.openingsDeductionSqM % 1.0 == 0.0) {
                        config.openingsDeductionSqM.toInt().toString()
                    } else {
                        config.openingsDeductionSqM.toString()
                    }
                )
            }
            LaunchedEffect(config.openingsDeductionSqM, dedFocused) {
                if (!dedFocused) {
                    dedText = if (config.openingsDeductionSqM % 1.0 == 0.0) {
                        config.openingsDeductionSqM.toInt().toString()
                    } else {
                        config.openingsDeductionSqM.toString()
                    }
                }
            }
            OutlinedTextField(
                value = dedText,
                onValueChange = { raw ->
                    dedText = raw
                    if (raw.isEmpty()) {
                        onChange(config.copy(openingsDeductionSqM = 0.0))
                    } else {
                        raw.toDoubleOrNull()?.let { v ->
                            if (v >= 0.0) onChange(config.copy(openingsDeductionSqM = v))
                        }
                    }
                },
                label = { Text("Minus Door & Window Spaces (m²)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { dedFocused = it.isFocused }
                    .testTag("block_openings_deduction")
            )
        }

        if (config.approach != BlockworkApproach.MASONRY_LAYING_ONLY) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Add Footing, Pillars & Lintel Concrete", style = MaterialTheme.typography.titleSmall)
                    Text("Includes cement, sand, 3/4\" granite, Y12/Y8 iron rods & planks", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = config.includeFootingConcreteAndLintel,
                    onCheckedChange = { onChange(config.copy(includeFootingConcreteAndLintel = it)) },
                    modifier = Modifier.testTag("block_concrete_switch")
                )
            }
        }

        // + and - Damages Controls
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Extra & Broken Blocks (+/- Allowance)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "+ Extra Blocks to Buy: +${config.plusDamagesPercent.toInt()}% (Covers offloading & cuts)",
                    style = MaterialTheme.typography.bodySmall
                )
                Slider(
                    value = config.plusDamagesPercent.toFloat(),
                    onValueChange = { onChange(config.copy(plusDamagesPercent = it.roundToInt().toDouble())) },
                    valueRange = 0f..20f,
                    steps = 19,
                    modifier = Modifier.testTag("block_plus_damage_slider")
                )
                Text(
                    text = "- Expected Site Breakage: -${config.minusDamagesPercent.toInt()}%",
                    style = MaterialTheme.typography.bodySmall
                )
                Slider(
                    value = config.minusDamagesPercent.toFloat(),
                    onValueChange = { onChange(config.copy(minusDamagesPercent = it.roundToInt().toDouble())) },
                    valueRange = 0f..15f,
                    steps = 14,
                    modifier = Modifier.testTag("block_minus_damage_slider")
                )
                if (blockDamageSummary != null) {
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Exact Needed", style = MaterialTheme.typography.labelSmall)
                            Text("${blockDamageSummary.netBlocksRequired}", fontWeight = FontWeight.Bold)
                        }
                        Column {
                            Text("+Extra Buy", style = MaterialTheme.typography.labelSmall)
                            Text("+${blockDamageSummary.plusDamagesCount}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                        Column {
                            Text("Total to Buy", style = MaterialTheme.typography.labelSmall)
                            Text("${blockDamageSummary.grossRecommendedPurchase}", fontWeight = FontWeight.Bold)
                        }
                        Column {
                            Text("-Est. Broken", style = MaterialTheme.typography.labelSmall)
                            Text("-${blockDamageSummary.minusDamagesCount}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        HorizontalDivider()
        val totalCenterLineM = remember(config.wallSegments) {
            config.wallSegments.sumOf { it.totalLengthMeters }
        }
        DimensionEntriesHeader(
            title = "Wall Center-Line Lengths (Diggers & Blocks)",
            onAdd = {
                val next = config.wallSegments + WallSegmentEntry(
                    label = "Wall Line ${config.wallSegments.size + 1}",
                    length = 12.0,
                    lengthUnit = DimensionUnit.M
                )
                onChange(config.copy(wallSegments = next))
            },
            addTag = "block_add_wall"
        )
        ApproachHintBanner(
            text = "Total Center-Line Length: ${Formatters.formatQty(totalCenterLineM)} meters. Diggers trench fee (per meter) and block counts calculate directly from this total."
        )

        config.wallSegments.forEachIndexed { idx, seg ->
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = seg.label,
                            onValueChange = { lbl ->
                                val list = config.wallSegments.toMutableList().apply { set(idx, seg.copy(label = lbl)) }
                                onChange(config.copy(wallSegments = list))
                            },
                            label = { Text("Wall / Line Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        if (config.wallSegments.size > 1) {
                            IconButton(
                                onClick = {
                                    val list = config.wallSegments.toMutableList().apply { removeAt(idx) }
                                    onChange(config.copy(wallSegments = list))
                                }
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Remove wall line")
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DimensionFieldWithUnit(
                            label = "Length",
                            value = seg.length,
                            unit = seg.lengthUnit,
                            onValueChange = { v ->
                                val list = config.wallSegments.toMutableList().apply { set(idx, seg.copy(length = v)) }
                                onChange(config.copy(wallSegments = list))
                            },
                            onUnitChange = { u ->
                                val list = config.wallSegments.toMutableList().apply { set(idx, seg.copy(lengthUnit = u)) }
                                onChange(config.copy(wallSegments = list))
                            },
                            modifier = Modifier.weight(1f),
                            testTagPrefix = "block_wall_$idx"
                        )
                        var multFocused by remember { mutableStateOf(false) }
                        var multText by remember(seg.id) { mutableStateOf(seg.multiplier.toString()) }
                        LaunchedEffect(seg.multiplier, multFocused) {
                            if (!multFocused) {
                                multText = seg.multiplier.toString()
                            }
                        }
                        OutlinedTextField(
                            value = multText,
                            onValueChange = { raw ->
                                multText = raw
                                raw.toIntOrNull()?.let { q ->
                                    if (q >= 1) {
                                        val list = config.wallSegments.toMutableList().apply { set(idx, seg.copy(multiplier = q)) }
                                        onChange(config.copy(wallSegments = list))
                                    }
                                }
                            },
                            label = { Text("Times") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .width(76.dp)
                                .onFocusChanged { multFocused = it.isFocused }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RoofingWoodConfigSection(
    config: RoofingWoodConfig,
    onChange: (RoofingWoodConfig) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        EnumDropdownField(
            label = "How to Quote This Roof",
            selectedLabel = config.approach.label,
            options = RoofingApproach.entries,
            optionLabel = { it.label },
            onSelect = { approach ->
                val adjustedScope = if (approach == RoofingApproach.RE_ROOF_SHEETS_ONLY && config.scope == RoofingScope.CEILING_WOODWORK_ONLY) {
                    RoofingScope.HIP_ROOF
                } else {
                    config.scope
                }
                onChange(config.copy(approach = approach, scope = adjustedScope))
            },
            testTag = "roof_approach_dropdown"
        )
        ApproachHintBanner(text = config.approach.summary)

        val availableScopes = if (config.approach == RoofingApproach.RE_ROOF_SHEETS_ONLY) {
            RoofingScope.entries.filter { it != RoofingScope.CEILING_WOODWORK_ONLY }
        } else {
            RoofingScope.entries
        }
        EnumDropdownField(
            label = "Roof Shape",
            selectedLabel = config.scope.label,
            options = availableScopes,
            optionLabel = { it.label },
            onSelect = { onChange(config.copy(scope = it)) },
            testTag = "roof_scope_dropdown"
        )
        if (config.scope != RoofingScope.CEILING_WOODWORK_ONLY) {
            EnumDropdownField(
                label = "Roofing Sheet Type",
                selectedLabel = config.sheetType.label,
                options = RoofingSheetType.entries,
                optionLabel = { it.label },
                onSelect = { onChange(config.copy(sheetType = it)) },
                testTag = "roof_sheet_dropdown"
            )
        }

        DimensionFieldWithUnit(
            label = "Building Width (Front-to-Back)",
            value = config.buildingWidth,
            unit = config.buildingWidthUnit,
            onValueChange = { onChange(config.copy(buildingWidth = it)) },
            onUnitChange = { onChange(config.copy(buildingWidthUnit = it)) },
            testTagPrefix = "roof_width"
        )
        DimensionFieldWithUnit(
            label = "Building Length (Side-to-Side)",
            value = config.buildingLength,
            unit = config.buildingLengthUnit,
            onValueChange = { onChange(config.copy(buildingLength = it)) },
            onUnitChange = { onChange(config.copy(buildingLengthUnit = it)) },
            testTagPrefix = "roof_length"
        )
        DimensionFieldWithUnit(
            label = "Eaves Overhang (Roof Extension)",
            value = config.eavesOverhang,
            unit = config.eavesOverhangUnit,
            onValueChange = { onChange(config.copy(eavesOverhang = it)) },
            onUnitChange = { onChange(config.copy(eavesOverhangUnit = it)) },
            testTagPrefix = "roof_eaves"
        )

        if (config.scope != RoofingScope.CEILING_WOODWORK_ONLY) {
            Column {
                Text("Roof Steepness (Pitch): ${config.pitchDegrees.toInt()}°", style = MaterialTheme.typography.titleSmall)
                Slider(
                    value = config.pitchDegrees.toFloat(),
                    onValueChange = { onChange(config.copy(pitchDegrees = it.roundToInt().toDouble())) },
                    valueRange = 12f..40f,
                    steps = 27,
                    modifier = Modifier.testTag("roof_pitch_slider")
                )
            }
            if (config.approach != RoofingApproach.RE_ROOF_SHEETS_ONLY) {
                Column {
                    Text("Space Between Trusses: ${config.trussSpacingMm.toInt()} mm", style = MaterialTheme.typography.titleSmall)
                    Slider(
                        value = config.trussSpacingMm.toFloat(),
                        onValueChange = { onChange(config.copy(trussSpacingMm = it.roundToInt().toDouble())) },
                        valueRange = 600f..1200f,
                        steps = 11,
                        modifier = Modifier.testTag("roof_truss_spacing_slider")
                    )
                }
                Column {
                    Text("Space Between Purlins: ${config.purlinSpacingMm.toInt()} mm", style = MaterialTheme.typography.titleSmall)
                    Slider(
                        value = config.purlinSpacingMm.toFloat(),
                        onValueChange = { onChange(config.copy(purlinSpacingMm = it.roundToInt().toDouble())) },
                        valueRange = 600f..1000f,
                        steps = 7,
                        modifier = Modifier.testTag("roof_purlin_spacing_slider")
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Timber Length Bought at Market", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(3.66 to "3.66m (12ft)", 4.88 to "4.88m (16ft)").forEach { (len, lbl) ->
                            FilterChip(
                                selected = kotlin.math.abs(config.standardTimberLengthMeters - len) < 0.05,
                                onClick = { onChange(config.copy(standardTimberLengthMeters = len)) },
                                label = { Text(lbl) }
                            )
                        }
                    }
                }
            }
            Column {
                Text("Wood & Sheet Offcut Allowance: ${config.wastagePercent.toInt()}%", style = MaterialTheme.typography.titleSmall)
                Slider(
                    value = config.wastagePercent.toFloat(),
                    onValueChange = { onChange(config.copy(wastagePercent = it.roundToInt().toDouble())) },
                    valueRange = 5f..20f,
                    steps = 14,
                    modifier = Modifier.testTag("roof_wastage_slider")
                )
            }
        }
    }
}

@Composable
fun ElectricalConfigSection(
    config: ElectricalConfig,
    isLaborOnly: Boolean = false,
    onChange: (ElectricalConfig) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        EnumDropdownField(
            label = "How to Quote This Wiring",
            selectedLabel = config.approach.label,
            options = ElectricalApproach.entries,
            optionLabel = { it.label },
            onSelect = { onChange(config.copy(approach = it)) },
            testTag = "elec_approach_dropdown"
        )
        ApproachHintBanner(text = config.approach.summary)

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Quick House Size", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ElectricalBuildingPreset.entries) { preset ->
                    FilterChip(
                        selected = config.buildingPreset == preset,
                        onClick = {
                            onChange(
                                config.copy(
                                    buildingPreset = preset,
                                    lightingPoints = preset.defaultLightingPoints,
                                    socketPoints13A = preset.defaultSockets13A,
                                    heavyPointsAcHeaterCooker = preset.defaultAcWaterHeater15A
                                )
                            )
                        },
                        label = { Text(preset.label) },
                        modifier = Modifier.testTag("elec_preset_${preset.name.lowercase()}")
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.weight(1f)) {
                EnumDropdownField(
                    label = "Power Phase & DB Box",
                    selectedLabel = config.phase.label,
                    options = ElectricalPhase.entries,
                    optionLabel = { it.label },
                    onSelect = { onChange(config.copy(phase = it)) },
                    testTag = "elec_phase_dropdown"
                )
            }
        }

        if (!isLaborOnly && config.approach != ElectricalApproach.CONCEALED_CONDUIT_PIPING_ONLY) {
            EnumDropdownField(
                label = "Cable Brand Quality",
                selectedLabel = config.cableTier.label,
                options = NigerianCableTier.entries,
                optionLabel = { it.label },
                onSelect = { onChange(config.copy(cableTier = it)) },
                testTag = "elec_cable_dropdown"
            )
        }

        HorizontalDivider()
        Text("Number of Electrical Points", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        CountStepperRow(
            title = "Lights & Ceiling Fans",
            subtitle = "Switches, ceiling roses & POP lights (1.5mm² cable)",
            value = config.lightingPoints,
            minValue = 1,
            maxValue = 150,
            onValueChange = { onChange(config.copy(lightingPoints = it)) },
            testTag = "elec_lighting_stepper"
        )
        CountStepperRow(
            title = "13A Wall Sockets",
            subtitle = "Single & double power sockets (2.5mm² cable)",
            value = config.socketPoints13A,
            minValue = 1,
            maxValue = 150,
            onValueChange = { onChange(config.copy(socketPoints13A = it)) },
            testTag = "elec_socket_stepper"
        )
        CountStepperRow(
            title = "AC / Water Heater / Cooker Points",
            subtitle = "Heavy 15A/20A/32A lines (4.0mm² cable)",
            value = config.heavyPointsAcHeaterCooker,
            minValue = 0,
            maxValue = 60,
            onValueChange = { onChange(config.copy(heavyPointsAcHeaterCooker = it)) },
            testTag = "elec_heavy_stepper"
        )

        if (config.approach != ElectricalApproach.CONCEALED_CONDUIT_PIPING_ONLY) {
            HorizontalDivider()
            ToggleSettingRow(
                title = "Add Gen / PHCN Changeover & Copper Earth Pit",
                subtitle = "Includes changeover switch, surge protector, copper rod & salt/charcoal",
                checked = config.includeChangeoverSwitch && config.includeCopperEarthingAndSurge,
                onCheckedChange = {
                    onChange(config.copy(includeChangeoverSwitch = it, includeCopperEarthingAndSurge = it))
                },
                testTag = "elec_earth_changeover_switch"
            )
        }
    }
}

@Composable
fun PlumbingConfigSection(
    config: PlumbingConfig,
    isLaborOnly: Boolean = false,
    onChange: (PlumbingConfig) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        EnumDropdownField(
            label = "How to Quote This Plumbing",
            selectedLabel = config.approach.label,
            options = PlumbingApproach.entries,
            optionLabel = { it.label },
            onSelect = { onChange(config.copy(approach = it)) },
            testTag = "plumb_approach_dropdown"
        )
        ApproachHintBanner(text = config.approach.summary)

        if (!isLaborOnly) {
            EnumDropdownField(
                label = "Pipe Quality / Brand",
                selectedLabel = config.pipeGrade.label,
                options = PlumbingPipeGrade.entries,
                optionLabel = { it.label },
                onSelect = { onChange(config.copy(pipeGrade = it)) },
                testTag = "plumb_grade_dropdown"
            )
        }

        HorizontalDivider()
        Text("Toilets, Kitchens & Floors", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        CountStepperRow(
            title = "Bathrooms / Toilets",
            subtitle = "WCs, washbasins, shower mixers & floor drains",
            value = config.bathroomsCount,
            minValue = 1,
            maxValue = 30,
            onValueChange = { onChange(config.copy(bathroomsCount = it)) },
            testTag = "plumb_bath_stepper"
        )
        CountStepperRow(
            title = "Kitchens & Washing Areas",
            subtitle = "Kitchen sinks, washing machine & outdoor taps",
            value = config.kitchensAndUtilityCount,
            minValue = 0,
            maxValue = 10,
            onValueChange = { onChange(config.copy(kitchensAndUtilityCount = it)) },
            testTag = "plumb_kitchen_stepper"
        )
        CountStepperRow(
            title = "Number of Floors (Storeys)",
            subtitle = "Sizes vertical 32mm riser & 110mm waste pipes",
            value = config.storeysCount,
            minValue = 1,
            maxValue = 6,
            onValueChange = { onChange(config.copy(storeysCount = it)) },
            testTag = "plumb_storey_stepper"
        )

        if (config.approach != PlumbingApproach.FIRST_FIX_ROUGH_IN_ONLY) {
            HorizontalDivider()
            ToggleSettingRow(
                title = "Add Overhead Geepee Tank & 1HP Pump",
                subtitle = "Includes tank rigging, float switch & non-return check valve",
                checked = config.includeOverheadTankAndPump,
                onCheckedChange = { onChange(config.copy(includeOverheadTankAndPump = it)) },
                testTag = "plumb_tank_switch"
            )
            if (config.includeOverheadTankAndPump && !isLaborOnly) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TankCapacityOption.entries) { cap ->
                        FilterChip(
                            selected = config.tankCapacity == cap,
                            onClick = { onChange(config.copy(tankCapacity = cap)) },
                            label = { Text(cap.label) }
                        )
                    }
                }
            }
            ToggleSettingRow(
                title = "Add Bathroom Water Heaters",
                subtitle = "15L–30L wall water heaters & hot PPR pipes",
                checked = config.includeWaterHeaters,
                onCheckedChange = { onChange(config.copy(includeWaterHeaters = it)) },
                testTag = "plumb_heater_switch"
            )
        }

        if (config.approach != PlumbingApproach.SECOND_FIX_SANITARY_AND_TANK) {
            ToggleSettingRow(
                title = "Add Inspection Chambers & Septic Link",
                subtitle = "Manhole covers & soakaway/septic pipe connection",
                checked = config.includeSepticTieInAndChambers,
                onCheckedChange = { onChange(config.copy(includeSepticTieInAndChambers = it)) },
                testTag = "plumb_septic_switch"
            )
        }
    }
}

@Composable
fun SolarConfigSection(
    config: SolarConfig,
    isLaborOnly: Boolean = false,
    onChange: (SolarConfig) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        EnumDropdownField(
            label = "What Are You Installing?",
            selectedLabel = config.approach.label,
            options = SolarApproach.entries,
            optionLabel = { it.label },
            onSelect = { onChange(config.copy(approach = it)) },
            testTag = "solar_approach_dropdown"
        )
        ApproachHintBanner(text = config.approach.summary)

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Inverter Size", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SolarInverterCapacity.entries) { cap ->
                    FilterChip(
                        selected = config.inverterCapacity == cap,
                        onClick = {
                            val suggestedBat = if (config.batteryType == SolarBatteryType.LIFEPO4_5KWH_48V) {
                                cap.suggestedLithiumCount
                            } else {
                                cap.suggestedTubularCount
                            }
                            onChange(
                                config.copy(
                                    inverterCapacity = cap,
                                    panelCount = cap.suggestedPanels550W,
                                    batteryCount = suggestedBat
                                )
                            )
                        },
                        label = { Text(cap.label.substringBefore(" (")) },
                        modifier = Modifier.testTag("solar_cap_${cap.name.lowercase()}")
                    )
                }
            }
            Text(
                text = config.inverterCapacity.label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        if (config.approach != SolarApproach.SOLAR_PANEL_ARRAY_UPGRADE) {
            if (!isLaborOnly) {
                EnumDropdownField(
                    label = "Battery Type",
                    selectedLabel = config.batteryType.label,
                    options = SolarBatteryType.entries,
                    optionLabel = { it.label },
                    onSelect = { type ->
                        val suggestedBat = if (type == SolarBatteryType.LIFEPO4_5KWH_48V) {
                            config.inverterCapacity.suggestedLithiumCount
                        } else {
                            config.inverterCapacity.suggestedTubularCount
                        }
                        onChange(config.copy(batteryType = type, batteryCount = suggestedBat))
                    },
                    testTag = "solar_battery_dropdown"
                )
            }
            CountStepperRow(
                title = "Number of Batteries",
                subtitle = config.batteryType.unitDesc,
                value = config.batteryCount,
                minValue = 1,
                maxValue = 16,
                onValueChange = { onChange(config.copy(batteryCount = it)) },
                testTag = "solar_battery_stepper"
            )
            Text(
                text = "Voltage rule: 12V uses 1+ battery • 24V uses pairs of 12V (2, 4) • 48V uses 4× 12V tubular (4, 8) or 48V Lithium",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (config.approach != SolarApproach.INVERTER_BATTERY_BACKUP_ONLY) {
            if (!isLaborOnly) {
                EnumDropdownField(
                    label = "Solar Panel Wattage",
                    selectedLabel = config.panelWattage.label,
                    options = SolarPanelWattage.entries,
                    optionLabel = { it.label },
                    onSelect = { onChange(config.copy(panelWattage = it)) },
                    testTag = "solar_panel_dropdown"
                )
            }
            CountStepperRow(
                title = "Number of Solar Panels (${config.panelWattage.watts}W)",
                subtitle = "Total power: ${Formatters.formatQty((config.panelCount * config.panelWattage.watts) / 1000.0)} kW",
                value = config.panelCount,
                minValue = 1,
                maxValue = 36,
                onValueChange = { onChange(config.copy(panelCount = it)) },
                testTag = "solar_panel_stepper"
            )
            Column {
                Text(
                    text = "Cable Distance (Roof Panels to Inverter): ${config.panelCableRunMeters.toInt()} meters",
                    style = MaterialTheme.typography.titleSmall
                )
                Slider(
                    value = config.panelCableRunMeters.toFloat(),
                    onValueChange = { onChange(config.copy(panelCableRunMeters = it.roundToInt().toDouble())) },
                    valueRange = 10f..80f,
                    steps = 13,
                    modifier = Modifier.testTag("solar_cable_slider")
                )
            }
        }

        HorizontalDivider()
        ToggleSettingRow(
            title = "Add DC/AC Breakers, Thunder Arrestor & Earthing",
            subtitle = "Protects inverter from lightning, surges & reverse current",
            checked = config.includeDcAcProtectionAndEarthing,
            onCheckedChange = { onChange(config.copy(includeDcAcProtectionAndEarthing = it)) },
            testTag = "solar_spd_switch"
        )
        if (config.approach != SolarApproach.SOLAR_PANEL_ARRAY_UPGRADE) {
            ToggleSettingRow(
                title = "Add Steel Battery Stand / Rack",
                subtitle = "Strong metal stand or wall cabinet for batteries",
                checked = config.includeSteelBatteryRack,
                onCheckedChange = { onChange(config.copy(includeSteelBatteryRack = it)) },
                testTag = "solar_rack_switch"
            )
        }
    }
}

@Composable
fun TilingConfigSection(
    config: TilingConfig,
    isLaborOnly: Boolean = false,
    onChange: (TilingConfig) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        EnumDropdownField(
            label = "Type of Tiling Job",
            selectedLabel = config.approach.label,
            options = TilingApproach.entries,
            optionLabel = { it.label },
            onSelect = { onChange(config.copy(approach = it)) },
            testTag = "tile_approach_dropdown"
        )
        ApproachHintBanner(text = config.approach.summary)

        EnumDropdownField(
            label = "Tile Size & Carton Coverage",
            selectedLabel = config.tileFormat.label,
            options = TileFormatOption.entries,
            optionLabel = { it.label },
            onSelect = { onChange(config.copy(tileFormat = it)) },
            testTag = "tile_format_dropdown"
        )

        EnumDropdownField(
            label = "Floor Bedding Method",
            selectedLabel = config.beddingMethod.label,
            options = TileBeddingMethod.entries,
            optionLabel = { it.label },
            onSelect = { onChange(config.copy(beddingMethod = it)) },
            testTag = "tile_bedding_dropdown"
        )

        if (config.approach != TilingApproach.FLOOR_TILING_ONLY) {
            val lengthLabel = if (config.approach == TilingApproach.BATHROOM_KITCHEN_WALL_TILING) {
                "Wet-Zone Wall Perimeter Length (meters)"
            } else {
                "Skirting Perimeter Length (meters)"
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                var periFocused by remember { mutableStateOf(false) }
                var periText by remember { mutableStateOf(Formatters.formatQty(config.skirtingOrWallMeters)) }
                LaunchedEffect(config.skirtingOrWallMeters, periFocused) {
                    if (!periFocused) periText = Formatters.formatQty(config.skirtingOrWallMeters)
                }
                OutlinedTextField(
                    value = periText,
                    onValueChange = { raw ->
                        periText = raw
                        raw.toDoubleOrNull()?.let { v ->
                            if (v >= 0.0) onChange(config.copy(skirtingOrWallMeters = v))
                        }
                    },
                    label = { Text(lengthLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { periFocused = it.isFocused }
                        .testTag("tile_skirting_input")
                )

                if (config.approach == TilingApproach.BATHROOM_KITCHEN_WALL_TILING) {
                    var wallHFocused by remember { mutableStateOf(false) }
                    var wallHText by remember { mutableStateOf(Formatters.formatQty(config.wallHeightMeters)) }
                    LaunchedEffect(config.wallHeightMeters, wallHFocused) {
                        if (!wallHFocused) wallHText = Formatters.formatQty(config.wallHeightMeters)
                    }
                    OutlinedTextField(
                        value = wallHText,
                        onValueChange = { raw ->
                            wallHText = raw
                            raw.toDoubleOrNull()?.let { v ->
                                if (v >= 0.5) onChange(config.copy(wallHeightMeters = v.coerceIn(1.2, 3.6)))
                            }
                        },
                        label = { Text("Wall Height (m)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .width(128.dp)
                            .onFocusChanged { wallHFocused = it.isFocused }
                            .testTag("tile_wall_height_input")
                    )
                }
            }
        }

        if (!isLaborOnly) {
            Column {
                Text(
                    text = "Cutting & Breakage Allowance: ${config.wastagePercent.toInt()}%",
                    style = MaterialTheme.typography.titleSmall
                )
                Slider(
                    value = config.wastagePercent.toFloat(),
                    onValueChange = { onChange(config.copy(wastagePercent = it.roundToInt().toDouble())) },
                    valueRange = 5f..20f,
                    steps = 14,
                    modifier = Modifier.testTag("tile_wastage_slider")
                )
            }
        }

        ToggleSettingRow(
            title = "Add Tile Spacers, Wedges & Edge Trims",
            subtitle = "Includes leveling spacers & aluminum pillar/doorway trims",
            checked = config.includeTileTrimsAndSpacers,
            onCheckedChange = { onChange(config.copy(includeTileTrimsAndSpacers = it)) },
            testTag = "tile_trims_switch"
        )

        HorizontalDivider()
        DimensionEntriesHeader(
            title = "Rooms & Floor Areas (Any Unit)",
            onAdd = {
                val next = config.entries + DimensionEntry(
                    label = "Room ${config.entries.size + 1}",
                    width = 3.6,
                    widthUnit = DimensionUnit.M,
                    height = 3.6,
                    heightUnit = DimensionUnit.M,
                    quantity = 1
                )
                onChange(config.copy(entries = next))
            },
            addTag = "tile_add_room"
        )

        config.entries.forEachIndexed { idx, entry ->
            DimensionEntryCard(
                entry = entry,
                canDelete = config.entries.size > 1,
                onUpdate = { updated ->
                    val list = config.entries.toMutableList().apply { set(idx, updated) }
                    onChange(config.copy(entries = list))
                },
                onDelete = {
                    val list = config.entries.toMutableList().apply { removeAt(idx) }
                    onChange(config.copy(entries = list))
                },
                tagPrefix = "tile_entry_$idx"
            )
        }
    }
}

@Composable
fun PopConfigSection(
    config: PopConfig,
    isLaborOnly: Boolean = false,
    onChange: (PopConfig) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        EnumDropdownField(
            label = "Type of P.O.P. Job",
            selectedLabel = config.approach.label,
            options = PopApproach.entries,
            optionLabel = { it.label },
            onSelect = { onChange(config.copy(approach = it)) },
            testTag = "pop_approach_dropdown"
        )
        ApproachHintBanner(text = config.approach.summary)

        if (config.approach != PopApproach.WALL_SKIMMING_AND_CORNICE) {
            EnumDropdownField(
                label = "Ceiling Design & Cove Pattern",
                selectedLabel = config.complexity.label,
                options = PopDesignComplexity.entries,
                optionLabel = { it.label },
                onSelect = { onChange(config.copy(complexity = it)) },
                testTag = "pop_complexity_dropdown"
            )
        }

        var skimFocused by remember { mutableStateOf(false) }
        var skimText by remember { mutableStateOf(Formatters.formatQty(config.wallSkimAreaSqM)) }
        LaunchedEffect(config.wallSkimAreaSqM, skimFocused) {
            if (!skimFocused) skimText = Formatters.formatQty(config.wallSkimAreaSqM)
        }
        OutlinedTextField(
            value = skimText,
            onValueChange = { raw ->
                skimText = raw
                raw.toDoubleOrNull()?.let { v ->
                    if (v >= 0.0) onChange(config.copy(wallSkimAreaSqM = v))
                }
            },
            label = {
                Text(
                    if (config.approach == PopApproach.WALL_SKIMMING_AND_CORNICE) {
                        "Wall Skimming Area (m²) — 0 auto-estimates from room perimeter"
                    } else {
                        "Extra Wall Skimming Area (m², Optional)"
                    }
                )
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { skimFocused = it.isFocused }
                .testTag("pop_wall_skim_input")
        )

        if (!isLaborOnly) {
            Column {
                Text(
                    text = "Mix & Board Offcut Allowance: ${config.wastagePercent.toInt()}%",
                    style = MaterialTheme.typography.titleSmall
                )
                Slider(
                    value = config.wastagePercent.toFloat(),
                    onValueChange = { onChange(config.copy(wastagePercent = it.roundToInt().toDouble())) },
                    valueRange = 4f..18f,
                    steps = 13,
                    modifier = Modifier.testTag("pop_wastage_slider")
                )
            }
        }

        ToggleSettingRow(
            title = "Include Spotlight Cutouts & Cove LED Lips",
            subtitle = "Includes recessed lighting coring & hidden rope-light troughs",
            checked = config.includeSpotlightCutouts,
            onCheckedChange = { onChange(config.copy(includeSpotlightCutouts = it)) },
            testTag = "pop_spotlight_switch"
        )

        HorizontalDivider()
        DimensionEntriesHeader(
            title = if (config.approach == PopApproach.WALL_SKIMMING_AND_CORNICE) {
                "Rooms for Cornices & Wall Skimming (Any Unit)"
            } else {
                "Rooms & Ceilings to Cast (Any Unit)"
            },
            onAdd = {
                val next = config.entries + DimensionEntry(
                    label = "Room ${config.entries.size + 1}",
                    width = 3.8,
                    widthUnit = DimensionUnit.M,
                    height = 3.6,
                    heightUnit = DimensionUnit.M,
                    quantity = 1
                )
                onChange(config.copy(entries = next))
            },
            addTag = "pop_add_room"
        )

        config.entries.forEachIndexed { idx, entry ->
            DimensionEntryCard(
                entry = entry,
                canDelete = config.entries.size > 1,
                onUpdate = { updated ->
                    val list = config.entries.toMutableList().apply { set(idx, updated) }
                    onChange(config.copy(entries = list))
                },
                onDelete = {
                    val list = config.entries.toMutableList().apply { removeAt(idx) }
                    onChange(config.copy(entries = list))
                },
                tagPrefix = "pop_entry_$idx"
            )
        }
    }
}

@Composable
fun MaintenanceConfigSection(
    tradeType: TradeType,
    config: MaintenanceConfig,
    onChange: (MaintenanceConfig) -> Unit
) {
    val tasks = remember(tradeType) { MaintenanceCatalog.tasksForTrade(tradeType) }
    val selectedIds = remember(config.selectedTaskIds, tradeType) {
        config.selectedTaskIds.ifEmpty { MaintenanceCatalog.defaultSelectedIds(tradeType) }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ApproachHintBanner(
            text = "Repairs & Servicing for ${tradeType.shortTitle}. Tick the faults or repair jobs below to calculate replacement parts and workmanship."
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("How Urgent Is This Repair?", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MaintenanceUrgency.entries.forEach { urgency ->
                    FilterChip(
                        selected = config.urgency == urgency,
                        onClick = { onChange(config.copy(urgency = urgency)) },
                        label = { Text(urgency.label) },
                        modifier = Modifier.testTag("maint_urgency_${urgency.name.lowercase()}")
                    )
                }
            }
        }

        CountStepperRow(
            title = "Number of Faulty Points / Units",
            subtitle = "Multiplies each ticked repair item below",
            value = config.unitsOrPointsCount,
            minValue = 1,
            maxValue = 50,
            onValueChange = { onChange(config.copy(unitsOrPointsCount = it)) },
            testTag = "maint_units_stepper"
        )

        ToggleSettingRow(
            title = "Include Spare Parts & Materials",
            subtitle = "Switch off if client already bought replacement parts",
            checked = config.includeReplacementParts,
            onCheckedChange = { onChange(config.copy(includeReplacementParts = it)) },
            testTag = "maint_parts_switch"
        )

        HorizontalDivider()
        Text("Tick Faults or Repairs Needed", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

        tasks.forEach { task ->
            val checked = task.id in selectedIds
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        val updated = if (checked) {
                            if (selectedIds.size <= 1) selectedIds else selectedIds - task.id
                        } else {
                            selectedIds + task.id
                        }
                        onChange(config.copy(selectedTaskIds = updated))
                    }
                    .testTag("maint_task_${task.id}")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (checked) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(task.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(task.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val partsStr = if (config.includeReplacementParts) " • Parts ${Formatters.formatNaira(task.defaultPartsPriceNgn)}" else ""
                        Text(
                            text = "Workmanship ${Formatters.formatNaira(task.defaultLaborPerPointNgn)}/${task.unitLabel}$partsStr",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = config.faultDescription,
            onValueChange = { onChange(config.copy(faultDescription = it)) },
            label = { Text("Notes from Site Check (Optional)") },
            placeholder = { Text("e.g. Kitchen breaker tripping when pumping machine starts") },
            maxLines = 2,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("maint_fault_input")
        )
    }
}

@Composable
fun LaborOnlyChecklistBanner(
    checklistCount: Int,
    includeMinorConsumables: Boolean,
    onToggleMinorConsumables: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Checklist, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = "Labor-Only Quote (Client Buys Materials)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "Your sizes automatically calculate your stage-by-stage workmanship pay plus a $checklistCount-item buying list on the PDF so the client knows what to buy.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            ToggleSettingRow(
                title = "Add Small Site Consumables",
                subtitle = "Tape, screws, rivets, PTFE tape, gum & cable ties brought by artisan",
                checked = includeMinorConsumables,
                onCheckedChange = onToggleMinorConsumables,
                testTag = "labor_only_consumables_switch"
            )
        }
    }
}

@Composable
private fun CountStepperRow(
    title: String,
    subtitle: String,
    value: Int,
    minValue: Int,
    maxValue: Int,
    onValueChange: (Int) -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilledTonalIconButton(
                    onClick = { if (value > minValue) onValueChange(value - 1) },
                    enabled = value > minValue,
                    modifier = Modifier
                        .size(40.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("${testTag}_minus")
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "Decrease $title")
                }
                Text(
                    text = value.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
                FilledTonalIconButton(
                    onClick = { if (value < maxValue) onValueChange(value + 1) },
                    enabled = value < maxValue,
                    modifier = Modifier
                        .size(40.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("${testTag}_plus")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Increase $title")
                }
            }
        }
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag(testTag)
        )
    }
}

@Composable
private fun ApproachHintBanner(text: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun DimensionEntriesHeader(
    title: String,
    onAdd: () -> Unit,
    addTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        FilledTonalButton(
            onClick = onAdd,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag(addTag)
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Add Item")
        }
    }
}

@Composable
private fun DimensionEntryCard(
    entry: DimensionEntry,
    canDelete: Boolean,
    onUpdate: (DimensionEntry) -> Unit,
    onDelete: () -> Unit,
    tagPrefix: String
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = entry.label,
                    onValueChange = { onUpdate(entry.copy(label = it)) },
                    label = { Text("Room / Item Name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                var qtyFocused by remember { mutableStateOf(false) }
                var qtyText by remember(entry.id) { mutableStateOf(entry.quantity.toString()) }
                LaunchedEffect(entry.quantity, qtyFocused) {
                    if (!qtyFocused) {
                        qtyText = entry.quantity.toString()
                    }
                }
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { raw ->
                        qtyText = raw
                        raw.toIntOrNull()?.let { q ->
                            if (q >= 1) onUpdate(entry.copy(quantity = q))
                        }
                    },
                    label = { Text("Qty") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .width(76.dp)
                        .onFocusChanged { qtyFocused = it.isFocused }
                        .testTag("${tagPrefix}_qty")
                )
                if (canDelete) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Remove dimension entry")
                    }
                }
            }

            DimensionFieldWithUnit(
                label = "Width / Length",
                value = entry.width,
                unit = entry.widthUnit,
                onValueChange = { onUpdate(entry.copy(width = it)) },
                onUnitChange = { onUpdate(entry.copy(widthUnit = it)) },
                testTagPrefix = "${tagPrefix}_w"
            )
            DimensionFieldWithUnit(
                label = "Height",
                value = entry.height,
                unit = entry.heightUnit,
                onValueChange = { onUpdate(entry.copy(height = it)) },
                onUnitChange = { onUpdate(entry.copy(heightUnit = it)) },
                testTagPrefix = "${tagPrefix}_h"
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> EnumDropdownField(
    label: String,
    selectedLabel: String,
    options: List<T>,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    testTag: String
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = selectedLabel,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                .fillMaxWidth()
                .testTag(testTag)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(optionLabel(option)) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}
