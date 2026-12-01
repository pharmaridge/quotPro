package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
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
