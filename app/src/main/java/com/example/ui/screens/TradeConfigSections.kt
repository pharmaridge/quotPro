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
            label = "Quotation / Fabrication Approach",
            selectedLabel = config.approach.label,
            options = AluminumApproach.entries,
            optionLabel = { it.label },
            onSelect = { onChange(config.copy(approach = it)) },
            testTag = "alum_approach_dropdown"
        )
        ApproachHintBanner(text = config.approach.summary)

        EnumDropdownField(
            label = "Window / Door Type",
            selectedLabel = config.subtype.label,
            options = AluminumWorkSubtype.entries,
            optionLabel = { it.label },
            onSelect = { onChange(config.copy(subtype = it)) },
            testTag = "alum_subtype_dropdown"
        )

        if (config.approach != AluminumApproach.LABOR_AND_ACCESSORIES_ONLY) {
            EnumDropdownField(
                label = "Aluminum Profile Gauge",
                selectedLabel = config.gauge.label,
                options = AluminumGauge.entries,
                optionLabel = { it.label },
                onSelect = { onChange(config.copy(gauge = it)) },
                testTag = "alum_gauge_dropdown"
            )
            EnumDropdownField(
                label = "Glass Specification",
                selectedLabel = config.glassOption.label,
                options = GlassOption.entries,
                optionLabel = { it.label },
                onSelect = { onChange(config.copy(glassOption = it)) },
                testTag = "alum_glass_dropdown"
            )
            val finishes = listOf("Powder-Coated Black", "Anodized Silver", "Champagne Gold", "Ivory White", "Wood-Grain")
            EnumDropdownField(
                label = "Profile Finish",
                selectedLabel = config.profileFinish,
                options = finishes,
                optionLabel = { it },
                onSelect = { onChange(config.copy(profileFinish = it)) },
                testTag = "alum_finish_dropdown"
            )
        }

        if (config.approach == AluminumApproach.FULL_SUPPLY_AND_INSTALL) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Standard Stock Bar Length", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(6.4 to "6.4m (21ft Standard)", 5.8 to "5.8m (19ft Short)").forEach { (len, lbl) ->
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
                    text = "Profile Cut Wastage Allowance: ${config.wastagePercent.toInt()}%",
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
                Text("Include Mosquito Net Frame & Mesh", style = MaterialTheme.typography.titleSmall)
                Text("Adds net profile lengths & fiberglass mesh", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = config.includeMosquitoNet,
                onCheckedChange = { onChange(config.copy(includeMosquitoNet = it)) },
                modifier = Modifier.testTag("alum_net_switch")
            )
        }

        HorizontalDivider()
        DimensionEntriesHeader(
            title = "Openings & Dimensions (Any Unit)",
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
            label = "Metalwork Execution Approach",
            selectedLabel = config.approach.label,
            options = WeldingApproach.entries,
            optionLabel = { it.label },
            onSelect = { onChange(config.copy(approach = it)) },
            testTag = "weld_approach_dropdown"
        )
        ApproachHintBanner(text = config.approach.summary)

        EnumDropdownField(
            label = "Metalwork Type",
            selectedLabel = config.subtype.label,
            options = WeldingWorkSubtype.entries,
            optionLabel = { it.label },
            onSelect = { onChange(config.copy(subtype = it)) },
            testTag = "weld_subtype_dropdown"
        )
        EnumDropdownField(
            label = "Primary Frame Steel Section",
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
            label = "Design & Pattern Style",
            selectedLabel = config.designStyle,
            options = designStyles,
            optionLabel = { it },
            onSelect = { onChange(config.copy(designStyle = it)) },
            testTag = "weld_design_dropdown"
        )

        if (config.approach != WeldingApproach.REPAIR_REHAB_REWORK) {
            Column {
                Text(
                    text = "Infill Bar Spacing: ${config.barSpacingMm.toInt()} mm",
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
                    text = "Steel Cut Wastage Allowance: ${config.wastagePercent.toInt()}%",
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
                Text("Include Red Oxide Primer & Gloss Paint", style = MaterialTheme.typography.titleSmall)
                Text("Adds anti-rust primer and topcoat spray finish", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = config.includeAntiRustAndPaint,
                onCheckedChange = { onChange(config.copy(includeAntiRustAndPaint = it)) },
                modifier = Modifier.testTag("weld_antirust_switch")
            )
        }

        HorizontalDivider()
        DimensionEntriesHeader(
            title = "Gates / Burglary / Railing Dimensions",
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
            label = "Masonry Work Approach",
            selectedLabel = config.approach.label,
            options = BlockworkApproach.entries,
            optionLabel = { it.label },
            onSelect = { onChange(config.copy(approach = it)) },
            testTag = "block_approach_dropdown"
        )
        ApproachHintBanner(text = config.approach.summary)

        EnumDropdownField(
            label = "Engineering Scope",
            selectedLabel = config.scope.label,
            options = BlockworkScope.entries,
            optionLabel = { it.label },
            onSelect = { onChange(config.copy(scope = it)) },
            testTag = "block_scope_dropdown"
        )
        EnumDropdownField(
            label = "Sandcrete Block Size",
            selectedLabel = config.blockSize.label,
            options = BlockSize.entries,
            optionLabel = { it.label },
            onSelect = { onChange(config.copy(blockSize = it)) },
            testTag = "block_size_dropdown"
        )
        EnumDropdownField(
            label = "Mortar Mix Ratio",
            selectedLabel = config.mortarMixRatio.label,
            options = MortarMixRatio.entries,
            optionLabel = { it.label },
            onSelect = { onChange(config.copy(mortarMixRatio = it)) },
            testTag = "block_mortar_dropdown"
        )

        if (config.scope.includesFoundation) {
            DimensionFieldWithUnit(
                label = "Foundation Depth / Height",
                value = config.foundationDepth,
                unit = config.foundationDepthUnit,
                onValueChange = { onChange(config.copy(foundationDepth = it)) },
                onUnitChange = { onChange(config.copy(foundationDepthUnit = it)) },
                testTagPrefix = "block_fdn_depth"
            )
            DimensionFieldWithUnit(
                label = "Trench Width (Diggers & Footing)",
                value = config.trenchWidth,
                unit = config.trenchWidthUnit,
                onValueChange = { onChange(config.copy(trenchWidth = it)) },
                onUnitChange = { onChange(config.copy(trenchWidthUnit = it)) },
                testTagPrefix = "block_trench_width"
            )
            ToggleSettingRow(
                title = "Include Setting-Out Pegs & Lines",
                subtitle = "Timber profile boards, pegs & mason lines before trench digging",
                checked = config.settingOutIncluded,
                onCheckedChange = { onChange(config.copy(settingOutIncluded = it)) },
                testTag = "block_setting_out_switch"
            )
        }

        if (config.scope.includesSuperstructure) {
            DimensionFieldWithUnit(
                label = "Superstructure Wall Height",
                value = config.superstructureHeight,
                unit = config.superstructureHeightUnit,
                onValueChange = { onChange(config.copy(superstructureHeight = it)) },
                onUnitChange = { onChange(config.copy(superstructureHeightUnit = it)) },
                testTagPrefix = "block_super_height"
            )
            var dedText by remember(config.openingsDeductionSqM) {
                mutableStateOf(config.openingsDeductionSqM.toString())
            }
            OutlinedTextField(
                value = dedText,
                onValueChange = { raw ->
                    dedText = raw
                    raw.toDoubleOrNull()?.let { v ->
                        if (v >= 0.0) onChange(config.copy(openingsDeductionSqM = v))
                    }
                },
                label = { Text("Doors & Windows Deduction Area (m²)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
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
                    Text("Include Footing Concrete & Lintel", style = MaterialTheme.typography.titleSmall)
                    Text("Adds granite, cement, sharp sand & Y12 rods", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                    text = "Block Purchase: Plus & Minus Damages (+/-)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "+ Breakage Purchase Buffer: +${config.plusDamagesPercent.toInt()}% (Extra bought for offloading/cuts)",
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
                    text = "- Expected Transit/Site Breakage Allowance: -${config.minusDamagesPercent.toInt()}%",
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
                            Text("Net Needed", style = MaterialTheme.typography.labelSmall)
                            Text("${blockDamageSummary.netBlocksRequired}", fontWeight = FontWeight.Bold)
                        }
                        Column {
                            Text("+Damages Buy", style = MaterialTheme.typography.labelSmall)
                            Text("+${blockDamageSummary.plusDamagesCount}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                        Column {
                            Text("Gross Order", style = MaterialTheme.typography.labelSmall)
                            Text("${blockDamageSummary.grossRecommendedPurchase}", fontWeight = FontWeight.Bold)
                        }
                        Column {
                            Text("-Est. Loss", style = MaterialTheme.typography.labelSmall)
                            Text("-${blockDamageSummary.minusDamagesCount}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        HorizontalDivider()
        DimensionEntriesHeader(
            title = "Wall Runs / Perimeter Segments",
            onAdd = {
                val next = config.wallSegments + WallSegmentEntry(
                    label = "Wall Segment ${config.wallSegments.size + 1}",
                    length = 12.0,
                    lengthUnit = DimensionUnit.M
                )
                onChange(config.copy(wallSegments = next))
            },
            addTag = "block_add_wall"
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
                            label = { Text("Wall Label") },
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
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Remove wall segment")
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DimensionFieldWithUnit(
                            label = "Wall Length",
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
                        var multText by remember(seg.multiplier) { mutableStateOf(seg.multiplier.toString()) }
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
                            label = { Text("Qty") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.width(76.dp)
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
            label = "Carpentry & Roofing Approach",
            selectedLabel = config.approach.label,
            options = RoofingApproach.entries,
            optionLabel = { it.label },
            onSelect = { onChange(config.copy(approach = it)) },
            testTag = "roof_approach_dropdown"
        )
        ApproachHintBanner(text = config.approach.summary)

        EnumDropdownField(
            label = "Roof / Woodwork Structure",
            selectedLabel = config.scope.label,
            options = RoofingScope.entries,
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
            label = "Building Span Width",
            value = config.buildingWidth,
            unit = config.buildingWidthUnit,
            onValueChange = { onChange(config.copy(buildingWidth = it)) },
            onUnitChange = { onChange(config.copy(buildingWidthUnit = it)) },
            testTagPrefix = "roof_width"
        )
        DimensionFieldWithUnit(
            label = "Building Length",
            value = config.buildingLength,
            unit = config.buildingLengthUnit,
            onValueChange = { onChange(config.copy(buildingLength = it)) },
            onUnitChange = { onChange(config.copy(buildingLengthUnit = it)) },
            testTagPrefix = "roof_length"
        )
        DimensionFieldWithUnit(
            label = "Eaves Overhang",
            value = config.eavesOverhang,
            unit = config.eavesOverhangUnit,
            onValueChange = { onChange(config.copy(eavesOverhang = it)) },
            onUnitChange = { onChange(config.copy(eavesOverhangUnit = it)) },
            testTagPrefix = "roof_eaves"
        )

        if (config.scope != RoofingScope.CEILING_WOODWORK_ONLY) {
            Column {
                Text("Roof Pitch Angle: ${config.pitchDegrees.toInt()}°", style = MaterialTheme.typography.titleSmall)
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
                    Text("Truss / Rafter Center Spacing: ${config.trussSpacingMm.toInt()} mm", style = MaterialTheme.typography.titleSmall)
                    Slider(
                        value = config.trussSpacingMm.toFloat(),
                        onValueChange = { onChange(config.copy(trussSpacingMm = it.roundToInt().toDouble())) },
                        valueRange = 600f..1200f,
                        steps = 11,
                        modifier = Modifier.testTag("roof_truss_spacing_slider")
                    )
                }
                Column {
                    Text("Purlin Center Spacing: ${config.purlinSpacingMm.toInt()} mm", style = MaterialTheme.typography.titleSmall)
                    Slider(
                        value = config.purlinSpacingMm.toFloat(),
                        onValueChange = { onChange(config.copy(purlinSpacingMm = it.roundToInt().toDouble())) },
                        valueRange = 600f..1000f,
                        steps = 7,
                        modifier = Modifier.testTag("roof_purlin_spacing_slider")
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Standard Timber Length", style = MaterialTheme.typography.titleSmall)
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
                Text("Timber & Sheet Offcut Wastage: ${config.wastagePercent.toInt()}%", style = MaterialTheme.typography.titleSmall)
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
            label = "Electrical Execution Scope",
            selectedLabel = config.approach.label,
            options = ElectricalApproach.entries,
            optionLabel = { it.label },
            onSelect = { onChange(config.copy(approach = it)) },
            testTag = "elec_approach_dropdown"
        )
        ApproachHintBanner(text = config.approach.summary)

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Building Quick Preset", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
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
                    label = "Power Phase / DB",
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
                label = "Cable Standard (Nigerian Market)",
                selectedLabel = config.cableTier.label,
                options = NigerianCableTier.entries,
                optionLabel = { it.label },
                onSelect = { onChange(config.copy(cableTier = it)) },
                testTag = "elec_cable_dropdown"
            )
        }

        HorizontalDivider()
        Text("Circuit Points Count", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        CountStepperRow(
            title = "Lighting Points & Fans",
            subtitle = "Switches, ceiling roses & POP downlights (1.5mm²)",
            value = config.lightingPoints,
            minValue = 1,
            maxValue = 150,
            onValueChange = { onChange(config.copy(lightingPoints = it)) },
            testTag = "elec_lighting_stepper"
        )
        CountStepperRow(
            title = "13A Wall Socket Outlets",
            subtitle = "Single & double power sockets (2.5mm²)",
            value = config.socketPoints13A,
            minValue = 1,
            maxValue = 150,
            onValueChange = { onChange(config.copy(socketPoints13A = it)) },
            testTag = "elec_socket_stepper"
        )
        CountStepperRow(
            title = "Heavy AC / Heater / Cooker (15A-32A)",
            subtitle = "Dedicated 4.0mm² heavy spur circuits",
            value = config.heavyPointsAcHeaterCooker,
            minValue = 0,
            maxValue = 60,
            onValueChange = { onChange(config.copy(heavyPointsAcHeaterCooker = it)) },
            testTag = "elec_heavy_stepper"
        )

        if (config.approach != ElectricalApproach.CONCEALED_CONDUIT_PIPING_ONLY) {
            HorizontalDivider()
            ToggleSettingRow(
                title = "Include Gen / PHCN Changeover & Earthing Pit",
                subtitle = "Adds changeover switch, surge protector, copper earth rod & salt/charcoal",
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
            label = "Plumbing Work Approach",
            selectedLabel = config.approach.label,
            options = PlumbingApproach.entries,
            optionLabel = { it.label },
            onSelect = { onChange(config.copy(approach = it)) },
            testTag = "plumb_approach_dropdown"
        )
        ApproachHintBanner(text = config.approach.summary)

        if (!isLaborOnly) {
            EnumDropdownField(
                label = "Pipe Grade & Pressure Rating",
                selectedLabel = config.pipeGrade.label,
                options = PlumbingPipeGrade.entries,
                optionLabel = { it.label },
                onSelect = { onChange(config.copy(pipeGrade = it)) },
                testTag = "plumb_grade_dropdown"
            )
        }

        HorizontalDivider()
        Text("Wet Areas & Building Rise", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        CountStepperRow(
            title = "Bathrooms / Toilets",
            subtitle = "WCs, washbasins, shower mixers & floor traps",
            value = config.bathroomsCount,
            minValue = 1,
            maxValue = 30,
            onValueChange = { onChange(config.copy(bathroomsCount = it)) },
            testTag = "plumb_bath_stepper"
        )
        CountStepperRow(
            title = "Kitchens & Laundry / Utility",
            subtitle = "Stainless sink drainage, washing machine & bib taps",
            value = config.kitchensAndUtilityCount,
            minValue = 0,
            maxValue = 10,
            onValueChange = { onChange(config.copy(kitchensAndUtilityCount = it)) },
            testTag = "plumb_kitchen_stepper"
        )
        CountStepperRow(
            title = "Building Floors (Storeys)",
            subtitle = "Sizes vertical 32mm risers & 110mm soil stacks",
            value = config.storeysCount,
            minValue = 1,
            maxValue = 6,
            onValueChange = { onChange(config.copy(storeysCount = it)) },
            testTag = "plumb_storey_stepper"
        )

        if (config.approach != PlumbingApproach.FIRST_FIX_ROUGH_IN_ONLY) {
            HorizontalDivider()
            ToggleSettingRow(
                title = "Include Overhead Geepee Tank & 1HP Pump",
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
                title = "Include Bathroom Water Heaters",
                subtitle = "15L–30L wall thermostat heaters & hot PPR lines",
                checked = config.includeWaterHeaters,
                onCheckedChange = { onChange(config.copy(includeWaterHeaters = it)) },
                testTag = "plumb_heater_switch"
            )
        }

        if (config.approach != PlumbingApproach.SECOND_FIX_SANITARY_AND_TANK) {
            ToggleSettingRow(
                title = "Include Inspection Chambers & Septic Tie-In",
                subtitle = "Heavy manhole covers & soakaway/septic drainage link",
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
            label = "Solar & Inverter Architecture",
            selectedLabel = config.approach.label,
            options = SolarApproach.entries,
            optionLabel = { it.label },
            onSelect = { onChange(config.copy(approach = it)) },
            testTag = "solar_approach_dropdown"
        )
        ApproachHintBanner(text = config.approach.summary)

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Inverter Capacity", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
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
                    label = "Battery Bank Chemistry",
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
                title = "Battery Units",
                subtitle = config.batteryType.unitDesc,
                value = config.batteryCount,
                minValue = 1,
                maxValue = 16,
                onValueChange = { onChange(config.copy(batteryCount = it)) },
                testTag = "solar_battery_stepper"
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
                title = "Solar Panels (${config.panelWattage.watts}W)",
                subtitle = "Array output: ${Formatters.formatQty((config.panelCount * config.panelWattage.watts) / 1000.0)} kWp",
                value = config.panelCount,
                minValue = 1,
                maxValue = 36,
                onValueChange = { onChange(config.copy(panelCount = it)) },
                testTag = "solar_panel_stepper"
            )
            Column {
                Text(
                    text = "Roof-to-Inverter PV Cable Run: ${config.panelCableRunMeters.toInt()} meters",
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

        if (!isLaborOnly) {
            HorizontalDivider()
            ToggleSettingRow(
                title = "Include DC/AC Breakers, Surge SPD & Earthing",
                subtitle = "Thunderstorm surge arrestor, PV isolator & earth rod",
                checked = config.includeDcAcProtectionAndEarthing,
                onCheckedChange = { onChange(config.copy(includeDcAcProtectionAndEarthing = it)) },
                testTag = "solar_spd_switch"
            )
            if (config.approach != SolarApproach.SOLAR_PANEL_ARRAY_UPGRADE) {
                ToggleSettingRow(
                    title = "Include Steel Battery Stand / Rack",
                    subtitle = "Ventilated steel floor rack or wall bracket",
                    checked = config.includeSteelBatteryRack,
                    onCheckedChange = { onChange(config.copy(includeSteelBatteryRack = it)) },
                    testTag = "solar_rack_switch"
                )
            }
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
            text = "Fault Diagnosis, Servicing & Repairs for ${tradeType.shortTitle}. Select faults found on site to compute replacement spares and call-out workmanship."
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Urgency / Response SLA", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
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
            title = "Fault Points / Units Affected",
            subtitle = "Applies per selected servicing item below",
            value = config.unitsOrPointsCount,
            minValue = 1,
            maxValue = 50,
            onValueChange = { onChange(config.copy(unitsOrPointsCount = it)) },
            testTag = "maint_units_stepper"
        )

        ToggleSettingRow(
            title = "Include Replacement Spares & Consumables",
            subtitle = "Turn off if client already bought spare parts",
            checked = config.includeReplacementParts,
            onCheckedChange = { onChange(config.copy(includeReplacementParts = it)) },
            testTag = "maint_parts_switch"
        )

        HorizontalDivider()
        Text("Maintenance & Repair Checklist", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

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
                        val partsStr = if (config.includeReplacementParts) " • Spares ${Formatters.formatNaira(task.defaultPartsPriceNgn)}" else ""
                        Text(
                            text = "Labor ${Formatters.formatNaira(task.defaultLaborPerPointNgn)}/${task.unitLabel}$partsStr",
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
            label = { Text("Inspection Findings / Site Notes (Optional)") },
            placeholder = { Text("e.g. Kitchen breaker tripping when pump starts") },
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
                    text = "Labor-Only Mode Active",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "Client supplies all major materials. Your dimensions auto-generate an itemized workmanship schedule and a $checklistCount-item Client Material Readiness Checklist on the PDF.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            ToggleSettingRow(
                title = "Include Minor Site Consumables",
                subtitle = "Tape, screws, rivets, PTFE tape, cable ties & rawl plugs provided by artisan",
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
            Text("Add Size")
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
                    label = { Text("Item Label") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                var qtyText by remember(entry.quantity) { mutableStateOf(entry.quantity.toString()) }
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
