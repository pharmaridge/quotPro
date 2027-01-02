// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.calculator.MaterialQuantityEstimator
import com.example.domain.model.BoreholePhase
import com.example.domain.model.BoreholePumpSize
import com.example.domain.model.BoreholeScope
import com.example.domain.model.BoreholeWaterConfig
import com.example.domain.model.CabinetBoardGrade
import com.example.domain.model.CabinetryJoineryConfig
import com.example.domain.model.CabinetryPhase
import com.example.domain.model.CabinetryScope
import com.example.domain.model.DimensionEntry
import com.example.domain.model.DimensionUnit
import com.example.domain.model.ExcavationConcreteConfig
import com.example.domain.model.ExcavationConcreteMix
import com.example.domain.model.ExcavationPhase
import com.example.domain.model.ExcavationScope
import com.example.domain.model.GlassCubiclesConfig
import com.example.domain.model.GlassCubiclesPhase
import com.example.domain.model.GlassCubiclesScope
import com.example.domain.model.GlassHardwareFinish
import com.example.domain.model.LandscapingConfig
import com.example.domain.model.LandscapingPhase
import com.example.domain.model.LandscapingScope
import com.example.domain.model.LawnTurfType
import com.example.domain.model.NigerianGeologyTerrain
import com.example.domain.model.PlasterMixGrade
import com.example.domain.model.PlasterThicknessSpec
import com.example.domain.model.PlasteringConfig
import com.example.domain.model.PlasteringPhase
import com.example.domain.model.PlasteringScope
import com.example.domain.model.PractitionerTier
import com.example.domain.model.ScaffoldPhase
import com.example.domain.model.ScaffoldRentalConfig
import com.example.domain.model.ScaffoldRentalScope
import com.example.domain.model.SmartAccessConfig
import com.example.domain.model.SmartAccessPhase
import com.example.domain.model.SmartAccessScope
import com.example.domain.model.SmartSystemGrade
import com.example.domain.model.TemperedGlassSpec
import com.example.domain.model.TradeType
import com.example.domain.model.ArchitectureBuildingType
import com.example.domain.model.ArchitectureConfig
import com.example.domain.model.ArchitecturePhase
import com.example.domain.model.ArchitectureScope
import com.example.domain.model.SiteDevelopmentScale
import com.example.domain.model.SiteEngineeringConfig
import com.example.domain.model.SiteEngineeringPhase
import com.example.domain.model.SiteEngineeringScope
import com.example.domain.model.SurveyGeotechConfig
import com.example.domain.model.SurveyGeotechPhase
import com.example.domain.model.SurveyGeotechScope
import com.example.domain.model.SurveyTerrainComplexity
import com.example.util.Formatters
import kotlin.math.roundToInt

@Composable
private fun FocusAwareDecimalField(
    label: String,
    value: Double,
    minValue: Double,
    maxValue: Double = Double.MAX_VALUE,
    onValidChange: (Double) -> Unit,
    testTag: String
) {
    var focused by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf(Formatters.formatQty(value)) }
    LaunchedEffect(value, focused) {
        if (!focused) text = Formatters.formatQty(value)
    }
    OutlinedTextField(
        value = text,
        onValueChange = { raw ->
            text = raw
            raw.toDoubleOrNull()?.let { parsed ->
                if (parsed >= minValue && parsed <= maxValue) {
                    onValidChange(parsed)
                }
            }
        },
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused }
            .testTag(testTag)
    )
}

@Composable
fun ExcavationConcreteConfigSection(
    config: ExcavationConcreteConfig,
    isLaborOnly: Boolean = false,
    practitionerTier: PractitionerTier = PractitionerTier.EXPRESS_ARTISAN,
    subTabFilter: Int = -1,
    onChange: (ExcavationConcreteConfig) -> Unit
) {
    val qty = remember(config) { MaterialQuantityEstimator.estimateExcavationConcreteQuantities(config) }
    val showSpecsTab = subTabFilter != 1
    val showScopeTab = subTabFilter != 0
    val isCustom = config.customPhases.isNotEmpty()
    val hasClearing = if (isCustom) ExcavationPhase.SITE_CLEARING_SETTING_OUT in config.customPhases else config.scope != ExcavationScope.DECKING_SLAB_CASTING
    val hasTrenchOrFooting = if (isCustom) {
        ExcavationPhase.TRENCH_EXCAVATION in config.customPhases || ExcavationPhase.BLINDING_FOOTING_CAST in config.customPhases
    } else {
        config.scope != ExcavationScope.DECKING_SLAB_CASTING
    }
    val hasSlab = if (isCustom) ExcavationPhase.OVERSITE_SLAB_DECKING in config.customPhases else config.scope != ExcavationScope.TRENCH_AND_FOOTING_ONLY

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (showSpecsTab) {
            NigerianTierFieldGuideCard(
                tradeType = TradeType.EXCAVATION_CONCRETE,
                practitionerTier = practitionerTier
            )

            ModularPhaseSelectorCard(
                allPhases = ExcavationPhase.entries,
                selectedPhases = config.customPhases,
                phaseLabel = { it.label },
                phaseHint = { it.shortHint },
                onSelectionChange = { onChange(config.copy(customPhases = it)) },
                testTagPrefix = "excavation_phase"
            )

            WorkmanshipPricingCard(
                title = "Concrete Casting Labor Rate",
                singularUnit = "m³",
                pluralUnit = "m³",
                rule = config.laborRateRule,
                presets = listOf(
                    LaborRatePreset("₦14,000 / m³", 1.0, 14000.0),
                    LaborRatePreset("₦16,500 / m³ (Deck)", 1.0, 16500.0),
                    LaborRatePreset("₦120k / 10 m³", 10.0, 120000.0)
                ),
                onRuleChange = { onChange(config.copy(laborRateRule = it)) },
                testTagPrefix = "excavation_labor"
            )

            EnumDropdownField(
                label = "Excavation & Concrete Scope",
                selectedLabel = config.scope.label,
                options = ExcavationScope.entries,
                optionLabel = { it.label },
                onSelect = { onChange(config.copy(scope = it)) },
                testTag = "excavation_scope_dropdown"
            )
            ApproachHintBanner(config.scope.summary)

            if (!isLaborOnly) {
                EnumDropdownField(
                    label = "Structural Slab Concrete Mix",
                    selectedLabel = config.concreteMix.label,
                    options = ExcavationConcreteMix.entries,
                    optionLabel = { it.label },
                    onSelect = { onChange(config.copy(concreteMix = it)) },
                    testTag = "excavation_mix_dropdown"
                )
            }
        }

        if (showScopeTab) {
            if (hasClearing) {
                FocusAwareDecimalField(
                    label = "Site Clearing Area (m²)",
                    value = config.siteClearingAreaSqM,
                    minValue = 10.0,
                    onValidChange = { onChange(config.copy(siteClearingAreaSqM = it)) },
                    testTag = "excavation_clearing_sqm"
                )
            }

            if (hasTrenchOrFooting) {
                FocusAwareDecimalField(
                    label = "Foundation Trench Centerline Length (m)",
                    value = config.trenchCenterLineMeters,
                    minValue = 5.0,
                    onValidChange = { onChange(config.copy(trenchCenterLineMeters = it)) },
                    testTag = "excavation_trench_length"
                )
                FocusAwareDecimalField(
                    label = "Trench Width (m) — e.g. 0.675m",
                    value = config.trenchWidthMeters,
                    minValue = 0.45,
                    maxValue = 2.0,
                    onValidChange = { onChange(config.copy(trenchWidthMeters = it)) },
                    testTag = "excavation_trench_width"
                )
                FocusAwareDecimalField(
                    label = "Trench Depth (m) — e.g. 0.90m",
                    value = config.trenchDepthMeters,
                    minValue = 0.45,
                    maxValue = 3.0,
                    onValidChange = { onChange(config.copy(trenchDepthMeters = it)) },
                    testTag = "excavation_trench_depth"
                )
            }

            if (hasSlab) {
                FocusAwareDecimalField(
                    label = "Oversite / Decking Slab Area (m²)",
                    value = config.slabAreaSqM,
                    minValue = 10.0,
                    onValidChange = { onChange(config.copy(slabAreaSqM = it)) },
                    testTag = "excavation_slab_sqm"
                )
                FocusAwareDecimalField(
                    label = "Slab Concrete Thickness (mm) — e.g. 150mm",
                    value = config.slabThicknessMm,
                    minValue = 75.0,
                    maxValue = 350.0,
                    onValidChange = { onChange(config.copy(slabThicknessMm = it)) },
                    testTag = "excavation_slab_thickness"
                )
                if (config.scope != ExcavationScope.DECKING_SLAB_CASTING) {
                    ToggleSettingRow(
                        title = "Include Hardcore Boulders & 1000g DPM Nylon",
                        subtitle = "150mm capillary break + anti-damp barrier beneath slab",
                        checked = config.includeHardcoreAndDpm,
                        onCheckedChange = { onChange(config.copy(includeHardcoreAndDpm = it)) },
                        testTag = "excavation_dpm_switch"
                    )
                }
            }

            ToggleSettingRow(
                title = "Include Concrete Mixer & Poker Vibrator Hire",
                subtitle = "Mechanical batching & internal vibration for zero honeycombs",
                checked = config.includeMixerAndVibratorHire,
                onCheckedChange = { onChange(config.copy(includeMixerAndVibratorHire = it)) },
                testTag = "excavation_plant_switch"
            )

            if (!isLaborOnly) {
                Column(modifier = Modifier.padding(top = 4.dp)) {
                    Text(
                        text = "Concrete Batching & Compaction Allowance: ${config.wastagePercent.roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Slider(
                        value = config.wastagePercent.toFloat().coerceIn(3f, 20f),
                        onValueChange = { onChange(config.copy(wastagePercent = it.roundToInt().toDouble())) },
                        valueRange = 3f..20f,
                        modifier = Modifier.testTag("excavation_waste_slider")
                    )
                }
            }

            LiveQuantitySummaryCard(
                title = "Live Concrete & Earthworks Take-Off",
                practitionerTier = practitionerTier,
                metrics = listOf(
                    QuantityMetricItem("Excavation", "${Formatters.formatQty(qty.excavationVolumeCuM)} m³"),
                    QuantityMetricItem("Concrete", "${Formatters.formatQty(qty.footingConcreteCuM + qty.slabConcreteCuM)} m³"),
                    QuantityMetricItem("Cement", "${qty.cementBags50Kg.toInt()} bags"),
                    QuantityMetricItem("Granite", "${qty.graniteTonnes.toInt()} t")
                ),
                engineeringTip = "Batch structural concrete strictly with calibrated gauge box, verify 150µm DPM continuity, vibrate with poker & water-cure >=7 days.",
                artisanTip = "Site buying guide: ${qty.cementBags50Kg.toInt()} cement bags, ${qty.sharpSandTonnes.toInt()}t sand, ${qty.graniteTonnes.toInt()}t granite."
            )
        }
    }
}

@Composable
fun PlasteringConfigSection(
    config: PlasteringConfig,
    isLaborOnly: Boolean = false,
    practitionerTier: PractitionerTier = PractitionerTier.EXPRESS_ARTISAN,
    subTabFilter: Int = -1,
    onChange: (PlasteringConfig) -> Unit
) {
    val qty = remember(config) { MaterialQuantityEstimator.estimatePlasteringQuantities(config) }
    val showSpecsTab = subTabFilter != 1
    val showScopeTab = subTabFilter != 0

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (showSpecsTab) {
            NigerianTierFieldGuideCard(
                tradeType = TradeType.PLASTERING,
                practitionerTier = practitionerTier
            )

            ModularPhaseSelectorCard(
                allPhases = PlasteringPhase.entries,
                selectedPhases = config.customPhases,
                phaseLabel = { it.label },
                phaseHint = { it.shortHint },
                onSelectionChange = { onChange(config.copy(customPhases = it)) },
                testTagPrefix = "plastering_phase"
            )

            WorkmanshipPricingCard(
                title = "Mason Plastering Labor Rate",
                singularUnit = "m²",
                pluralUnit = "m²",
                rule = config.laborRateRule,
                presets = listOf(
                    LaborRatePreset("₦1,350 / m²", 1.0, 1350.0),
                    LaborRatePreset("₦1,600 / m² (Thick)", 1.0, 1600.0),
                    LaborRatePreset("₦120k / 100 m²", 100.0, 120000.0)
                ),
                onRuleChange = { onChange(config.copy(laborRateRule = it)) },
                testTagPrefix = "plastering_labor"
            )

            EnumDropdownField(
                label = "Plastering & Rendering Scope",
                selectedLabel = config.scope.label,
                options = PlasteringScope.entries,
                optionLabel = { it.label },
                onSelect = { onChange(config.copy(scope = it)) },
                testTag = "plastering_scope_dropdown"
            )
            ApproachHintBanner(config.scope.summary)

            EnumDropdownField(
                label = "Coat Thickness",
                selectedLabel = config.thickness.label,
                options = PlasterThicknessSpec.entries,
                optionLabel = { it.label },
                onSelect = { onChange(config.copy(thickness = it)) },
                testTag = "plastering_thickness_dropdown"
            )

            if (!isLaborOnly) {
                EnumDropdownField(
                    label = "Sand-Cement Mortar Ratio",
                    selectedLabel = config.mixGrade.label,
                    options = PlasterMixGrade.entries,
                    optionLabel = { it.label },
                    onSelect = { onChange(config.copy(mixGrade = it)) },
                    testTag = "plastering_mix_dropdown"
                )
            }
        }

        if (showScopeTab) {
            ToggleSettingRow(
                title = "Include Galvanized Corner Beads & Wire Mesh",
                subtitle = "Sharp straight pillar edges & anti-crack mesh on wall chases",
                checked = config.includeCornerBeadsAndMesh,
                onCheckedChange = { onChange(config.copy(includeCornerBeadsAndMesh = it)) },
                testTag = "plastering_beads_switch"
            )

            ToggleSettingRow(
                title = "Include Waterproof Concrete Admixture",
                subtitle = "Protects exterior facades, bathrooms & damp fence walls",
                checked = config.includeWaterproofAdditive,
                onCheckedChange = { onChange(config.copy(includeWaterproofAdditive = it)) },
                testTag = "plastering_waterproof_switch"
            )

            Column(modifier = Modifier.padding(top = 2.dp)) {
                Text(
                    text = "Window / Door Openings Deduction: ${config.deductOpeningsPercent.roundToInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Slider(
                    value = config.deductOpeningsPercent.toFloat().coerceIn(0f, 35f),
                    onValueChange = { onChange(config.copy(deductOpeningsPercent = it.roundToInt().toDouble())) },
                    valueRange = 0f..35f,
                    modifier = Modifier.testTag("plastering_deduct_slider")
                )
            }

            if (!isLaborOnly) {
                Column(modifier = Modifier.padding(top = 2.dp)) {
                    Text(
                        text = "Plastering Wastage & Rebound Buffer: ${config.wastagePercent.roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Slider(
                        value = config.wastagePercent.toFloat().coerceIn(0f, 20f),
                        onValueChange = { onChange(config.copy(wastagePercent = it.roundToInt().toDouble())) },
                        valueRange = 0f..20f,
                        steps = 19,
                        modifier = Modifier.testTag("plastering_waste_slider")
                    )
                }
            }

            DimensionEntriesHeader(
                title = "Wall Elevations & Room Surfaces",
                onAdd = {
                    val idx = config.entries.size + 1
                    onChange(
                        config.copy(
                            entries = config.entries + DimensionEntry(
                                label = "Wall Zone $idx",
                                width = 6.0,
                                widthUnit = DimensionUnit.M,
                                height = 3.0,
                                heightUnit = DimensionUnit.M,
                                quantity = 2
                            )
                        )
                    )
                },
                addTag = "plastering_add_entry"
            )

            config.entries.forEachIndexed { index, entry ->
                DimensionEntryCard(
                    entry = entry,
                    canDelete = config.entries.size > 1,
                    onUpdate = { updated ->
                        onChange(config.copy(entries = config.entries.map { if (it.id == entry.id) updated else it }))
                    },
                    onDelete = {
                        onChange(config.copy(entries = config.entries.filterNot { it.id == entry.id }))
                    },
                    tagPrefix = "plaster_entry_$index"
                )
            }

            LiveQuantitySummaryCard(
                title = "Live Rendering & Mortar Take-Off",
                practitionerTier = practitionerTier,
                metrics = listOf(
                    QuantityMetricItem("Net Area", "${qty.netPlasterAreaSqM.toInt()} m²"),
                    QuantityMetricItem("Cement", "${qty.cementBags50Kg.toInt()} bags"),
                    QuantityMetricItem("Plaster Sand", "${qty.smoothPlasterSandTonnes.toInt()} t"),
                    QuantityMetricItem("Beads", "${qty.cornerBeads3mCount.toInt()} len")
                ),
                engineeringTip = "Pre-wet masonry, reinforce conduit chases with expanded metal lath & check 2m straightedge <=3mm flatness.",
                artisanTip = "Buying list: ${qty.cementBags50Kg.toInt()} cement bags + ${qty.smoothPlasterSandTonnes.toInt()}t plaster sand + ${qty.sharpSandTonnes.toInt()}t sharp sand."
            )
        }
    }
}

@Composable
fun CabinetryJoineryConfigSection(
    config: CabinetryJoineryConfig,
    isLaborOnly: Boolean = false,
    practitionerTier: PractitionerTier = PractitionerTier.EXPRESS_ARTISAN,
    subTabFilter: Int = -1,
    onChange: (CabinetryJoineryConfig) -> Unit
) {
    val qty = remember(config) { MaterialQuantityEstimator.estimateCabinetryJoineryQuantities(config) }
    val showSpecsTab = subTabFilter != 1
    val showScopeTab = subTabFilter != 0
    val isDoorScope = config.scope == CabinetryScope.PANEL_FLUSH_DOORS ||
        config.boardGrade == CabinetBoardGrade.SOLID_HARDWOOD_DOORS

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (showSpecsTab) {
            NigerianTierFieldGuideCard(
                tradeType = TradeType.CABINETRY_JOINERY,
                practitionerTier = practitionerTier
            )

            ModularPhaseSelectorCard(
                allPhases = CabinetryPhase.entries,
                selectedPhases = config.customPhases,
                phaseLabel = { it.label },
                phaseHint = { it.shortHint },
                onSelectionChange = { onChange(config.copy(customPhases = it)) },
                testTagPrefix = "cabinetry_phase"
            )

            WorkmanshipPricingCard(
                title = "Joiner / Cabinetmaker Labor Rate",
                singularUnit = "board/door",
                pluralUnit = "units",
                rule = config.laborRateRule,
                presets = listOf(
                    LaborRatePreset("₦14,500 / sheet", 1.0, 14500.0),
                    LaborRatePreset("₦18,000 / door", 1.0, 18000.0),
                    LaborRatePreset("₦140k / 10 boards", 10.0, 140000.0)
                ),
                onRuleChange = { onChange(config.copy(laborRateRule = it)) },
                testTagPrefix = "cabinetry_labor"
            )

            EnumDropdownField(
                label = "Cabinetry & Joinery Scope",
                selectedLabel = config.scope.label,
                options = CabinetryScope.entries,
                optionLabel = { it.label },
                onSelect = { onChange(config.copy(scope = it)) },
                testTag = "cabinetry_scope_dropdown"
            )
            ApproachHintBanner(config.scope.summary)

            if (!isLaborOnly) {
                EnumDropdownField(
                    label = "Board / Timber Specification",
                    selectedLabel = config.boardGrade.label,
                    options = CabinetBoardGrade.entries,
                    optionLabel = { it.label },
                    onSelect = { onChange(config.copy(boardGrade = it)) },
                    testTag = "cabinetry_grade_dropdown"
                )
            }
        }

        if (showScopeTab) {
            if (isDoorScope) {
                CountStepperRow(
                    title = "Total Wooden Door Leaves",
                    subtitle = "Internal flush HDF or solid seasoned hardwood panel doors",
                    value = config.doorLeafCount,
                    minValue = 1,
                    maxValue = 40,
                    onValueChange = { onChange(config.copy(doorLeafCount = it)) },
                    testTag = "cabinetry_door_count"
                )
            } else {
                CountStepperRow(
                    title = "Number of Kitchens / Wardrobes / Units",
                    subtitle = "Repeated room sets of identical cabinet run",
                    value = config.unitCount,
                    minValue = 1,
                    maxValue = 20,
                    onValueChange = { onChange(config.copy(unitCount = it)) },
                    testTag = "cabinetry_unit_count"
                )
                FocusAwareDecimalField(
                    label = "Linear Cabinet Run per Unit (meters)",
                    value = config.linearRunMeters,
                    minValue = 1.0,
                    onValidChange = { onChange(config.copy(linearRunMeters = it)) },
                    testTag = "cabinetry_linear_meters"
                )
            }

            ToggleSettingRow(
                title = "Include Soft-Close Hinges, Runners & Handles",
                subtitle = "Hydraulic 3D concealed hinges, telescopic runners & locks",
                checked = config.includeSoftCloseHardware,
                onCheckedChange = { onChange(config.copy(includeSoftCloseHardware = it)) },
                testTag = "cabinetry_hardware_switch"
            )

            if (config.scope == CabinetryScope.KITCHEN_CABINETS) {
                ToggleSettingRow(
                    title = "Include Engineered Quartz Worktop (Marble)",
                    subtitle = "Bullnosed waterproof kitchen countertop + sink cut-out",
                    checked = config.includeQuartzCountertop,
                    onCheckedChange = { onChange(config.copy(includeQuartzCountertop = it)) },
                    testTag = "cabinetry_quartz_switch"
                )
            }

            if (!isLaborOnly) {
                Column(modifier = Modifier.padding(top = 4.dp)) {
                    Text(
                        text = "Board Cutting & Offcut Buffer: ${config.wastagePercent.roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Slider(
                        value = config.wastagePercent.toFloat().coerceIn(5f, 20f),
                        onValueChange = { onChange(config.copy(wastagePercent = it.roundToInt().toDouble())) },
                        valueRange = 5f..20f,
                        modifier = Modifier.testTag("cabinetry_waste_slider")
                    )
                }
            }

            LiveQuantitySummaryCard(
                title = "Live Boards & Joinery Take-Off",
                practitionerTier = practitionerTier,
                metrics = listOf(
                    QuantityMetricItem("4x8 Boards", "${qty.boardSheets4x8.toInt()}"),
                    QuantityMetricItem("Door Slabs", "${qty.doorSlabsCount}"),
                    QuantityMetricItem("Edge Tape", "${qty.edgeTapeRolls.toInt()} roll"),
                    QuantityMetricItem("Hardware", "${qty.softCloseHardwareSets.toInt()} set")
                ),
                engineeringTip = "Use 18mm WBP HDF/Marine carcass for wet sink cabinets, seal all cut edges with 2mm ABS banding & laser-level wall cleats.",
                artisanTip = "Shop list: ${qty.boardSheets4x8.toInt()} sheets + ${qty.edgeTapeRolls.toInt()} edge tape roll(s) + ${qty.softCloseHardwareSets.toInt()} hardware sets."
            )
        }
    }
}

@Composable
fun GlassCubiclesConfigSection(
    config: GlassCubiclesConfig,
    isLaborOnly: Boolean = false,
    practitionerTier: PractitionerTier = PractitionerTier.EXPRESS_ARTISAN,
    subTabFilter: Int = -1,
    onChange: (GlassCubiclesConfig) -> Unit
) {
    val qty = remember(config) { MaterialQuantityEstimator.estimateGlassCubiclesQuantities(config) }
    val showSpecsTab = subTabFilter != 1
    val showScopeTab = subTabFilter != 0

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (showSpecsTab) {
            NigerianTierFieldGuideCard(
                tradeType = TradeType.GLASS_CUBICLES,
                practitionerTier = practitionerTier
            )

            ModularPhaseSelectorCard(
                allPhases = GlassCubiclesPhase.entries,
                selectedPhases = config.customPhases,
                phaseLabel = { it.label },
                phaseHint = { it.shortHint },
                onSelectionChange = { onChange(config.copy(customPhases = it)) },
                testTagPrefix = "glass_phase"
            )

            WorkmanshipPricingCard(
                title = "Glazier Tempered Install Labor",
                singularUnit = "m²",
                pluralUnit = "m²",
                rule = config.laborRateRule,
                presets = listOf(
                    LaborRatePreset("₦12,000 / m²", 1.0, 12000.0),
                    LaborRatePreset("₦15,500 / m² (Balustrade)", 1.0, 15500.0),
                    LaborRatePreset("₦55k / Cubicle", 4.0, 55000.0)
                ),
                onRuleChange = { onChange(config.copy(laborRateRule = it)) },
                testTagPrefix = "glass_labor"
            )

            EnumDropdownField(
                label = "Frameless Glass Scope",
                selectedLabel = config.scope.label,
                options = GlassCubiclesScope.entries,
                optionLabel = { it.label },
                onSelect = { onChange(config.copy(scope = it)) },
                testTag = "glass_scope_dropdown"
            )
            ApproachHintBanner(config.scope.summary)

            if (!isLaborOnly) {
                EnumDropdownField(
                    label = "Tempered / Laminated Glass Spec",
                    selectedLabel = config.glassSpec.label,
                    options = TemperedGlassSpec.entries,
                    optionLabel = { it.label },
                    onSelect = { onChange(config.copy(glassSpec = it)) },
                    testTag = "glass_spec_dropdown"
                )
                EnumDropdownField(
                    label = "Stainless Hardware Finish",
                    selectedLabel = config.hardwareFinish.label,
                    options = GlassHardwareFinish.entries,
                    optionLabel = { it.label },
                    onSelect = { onChange(config.copy(hardwareFinish = it)) },
                    testTag = "glass_finish_dropdown"
                )
            }
        }

        if (showScopeTab) {
            if (config.scope == GlassCubiclesScope.STAIR_BALCONY_BALUSTRADE ||
                config.scope == GlassCubiclesScope.SPIDER_GLASS_FACADE
            ) {
                FocusAwareDecimalField(
                    label = "Balustrade / Handrail Linear Run (m)",
                    value = config.balustradeLinearMeters,
                    minValue = 1.5,
                    onValidChange = { onChange(config.copy(balustradeLinearMeters = it)) },
                    testTag = "glass_balustrade_meters"
                )
                ToggleSettingRow(
                    title = "Include 304 Stainless Top Handrail",
                    subtitle = "Brushed round/square cap rail over toughened balustrade panels",
                    checked = config.includeStainlessHandrail,
                    onCheckedChange = { onChange(config.copy(includeStainlessHandrail = it)) },
                    testTag = "glass_handrail_switch"
                )
            }

            if (config.scope == GlassCubiclesScope.FRAMELESS_SHOWER_CUBICLE ||
                config.scope == GlassCubiclesScope.OFFICE_FRAMELESS_PARTITION
            ) {
                CountStepperRow(
                    title = "Swing / Sliding Glass Door Leaves",
                    subtitle = "Each leaf includes SS304 hinges or hydraulic floor patch lock",
                    value = config.doorLeafCount,
                    minValue = 1,
                    maxValue = 16,
                    onValueChange = { onChange(config.copy(doorLeafCount = it)) },
                    testTag = "glass_door_count"
                )
            }

            if (config.scope != GlassCubiclesScope.STAIR_BALCONY_BALUSTRADE) {
                DimensionEntriesHeader(
                    title = "Glass Panels & Enclosures",
                    onAdd = {
                        val idx = config.entries.size + 1
                        onChange(
                            config.copy(
                                entries = config.entries + DimensionEntry(
                                    label = "Glass Panel $idx",
                                    width = 1.2,
                                    widthUnit = DimensionUnit.M,
                                    height = 2.1,
                                    heightUnit = DimensionUnit.M,
                                    quantity = 1
                                )
                            )
                        )
                    },
                    addTag = "glass_add_entry"
                )

                config.entries.forEachIndexed { index, entry ->
                    DimensionEntryCard(
                        entry = entry,
                        canDelete = config.entries.size > 1,
                        onUpdate = { updated ->
                            onChange(config.copy(entries = config.entries.map { if (it.id == entry.id) updated else it }))
                        },
                        onDelete = {
                            onChange(config.copy(entries = config.entries.filterNot { it.id == entry.id }))
                        },
                        tagPrefix = "glass_entry_$index"
                    )
                }
            }

            LiveQuantitySummaryCard(
                title = "Live Tempered Glass & Fittings Take-Off",
                practitionerTier = practitionerTier,
                metrics = listOf(
                    QuantityMetricItem("Glass Order", "${Formatters.formatQty(qty.orderGlassAreaSqM)} m²"),
                    QuantityMetricItem("Spigots/Patch", "${qty.spigotOrPatchUnits.toInt()}"),
                    QuantityMetricItem("U-Channel", "${qty.uChannelLengths3m.toInt()} len"),
                    QuantityMetricItem("Seals", "${qty.siliconeAndSealSets.toInt()} set")
                ),
                engineeringTip = "Template strictly AFTER final tiling/plaster; specify BS EN 12150 tempered stamp & AISI 304/316 hardware with EPDM gaskets.",
                artisanTip = "Factory glass order: ${Formatters.formatQty(qty.orderGlassAreaSqM)} m² (${config.glassSpec.label})."
            )
        }
    }
}

@Composable
fun SmartAccessConfigSection(
    config: SmartAccessConfig,
    isLaborOnly: Boolean = false,
    practitionerTier: PractitionerTier = PractitionerTier.EXPRESS_ARTISAN,
    subTabFilter: Int = -1,
    onChange: (SmartAccessConfig) -> Unit
) {
    val qty = remember(config) { MaterialQuantityEstimator.estimateSmartAccessQuantities(config) }
    val showSpecsTab = subTabFilter != 1
    val showScopeTab = subTabFilter != 0
    val hasFence = config.scope == SmartAccessScope.ELECTRIC_FENCE_ONLY ||
        config.scope == SmartAccessScope.FULL_SMART_SECURITY_SUITE
    val hasGate = config.scope == SmartAccessScope.AUTOMATED_GATE_MOTOR ||
        config.scope == SmartAccessScope.FULL_SMART_SECURITY_SUITE
    val hasSmart = config.scope == SmartAccessScope.SMART_SWITCHES_AND_LOCKS ||
        config.scope == SmartAccessScope.FULL_SMART_SECURITY_SUITE

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (showSpecsTab) {
            NigerianTierFieldGuideCard(
                tradeType = TradeType.SMART_ACCESS,
                practitionerTier = practitionerTier
            )

            ModularPhaseSelectorCard(
                allPhases = SmartAccessPhase.entries,
                selectedPhases = config.customPhases,
                phaseLabel = { it.label },
                phaseHint = { it.shortHint },
                onSelectionChange = { onChange(config.copy(customPhases = it)) },
                testTagPrefix = "smart_phase"
            )

            WorkmanshipPricingCard(
                title = "Smart & ELV Access Labor Rate",
                singularUnit = "point",
                pluralUnit = "points",
                rule = config.laborRateRule,
                presets = listOf(
                    LaborRatePreset("₦15,500 / pt", 1.0, 15500.0),
                    LaborRatePreset("₦95k / Gate Motor", 2.0, 95000.0),
                    LaborRatePreset("₦185k / Full Site", 12.0, 185000.0)
                ),
                onRuleChange = { onChange(config.copy(laborRateRule = it)) },
                testTagPrefix = "smart_labor"
            )

            EnumDropdownField(
                label = "Access & Smart Security Scope",
                selectedLabel = config.scope.label,
                options = SmartAccessScope.entries,
                optionLabel = { it.label },
                onSelect = { onChange(config.copy(scope = it)) },
                testTag = "smart_scope_dropdown"
            )
            ApproachHintBanner(config.scope.summary)

            if (!isLaborOnly) {
                EnumDropdownField(
                    label = "Hardware Brand & Tier",
                    selectedLabel = config.systemGrade.label,
                    options = SmartSystemGrade.entries,
                    optionLabel = { it.label },
                    onSelect = { onChange(config.copy(systemGrade = it)) },
                    testTag = "smart_grade_dropdown"
                )
            }
        }

        if (showScopeTab) {
            if (hasFence) {
                FocusAwareDecimalField(
                    label = "Compound Fence Perimeter (meters)",
                    value = config.fencePerimeterMeters,
                    minValue = 10.0,
                    onValidChange = { onChange(config.copy(fencePerimeterMeters = it)) },
                    testTag = "smart_fence_meters"
                )
            }

            if (hasGate) {
                CountStepperRow(
                    title = "Automated Sliding / Swing Gate Motors",
                    subtitle = "Includes 4m steel rack, photocell sensors & 2 remotes",
                    value = config.gateMotorsCount,
                    minValue = 1,
                    maxValue = 6,
                    onValueChange = { onChange(config.copy(gateMotorsCount = it)) },
                    testTag = "smart_gate_count"
                )
            }

            if (hasSmart) {
                CountStepperRow(
                    title = "Biometric / PIN Smart Door Locks",
                    subtitle = "Fingerprint, keypad, RFID & emergency mechanical key",
                    value = config.smartLockCount,
                    minValue = 0,
                    maxValue = 16,
                    onValueChange = { onChange(config.copy(smartLockCount = it)) },
                    testTag = "smart_lock_count"
                )
                CountStepperRow(
                    title = "Smart WiFi Touch Wall Switches",
                    subtitle = "App & voice-controlled light/AC glass touch gangs",
                    value = config.smartSwitchCount,
                    minValue = 0,
                    maxValue = 60,
                    onValueChange = { onChange(config.copy(smartSwitchCount = it)) },
                    testTag = "smart_switch_count"
                )
            }

            if (hasGate || hasSmart) {
                CountStepperRow(
                    title = "Video Doorbell / Intercom Sets",
                    subtitle = "HD outdoor call unit + indoor touchscreen / phone alert",
                    value = config.videoIntercomCount,
                    minValue = 0,
                    maxValue = 8,
                    onValueChange = { onChange(config.copy(videoIntercomCount = it)) },
                    testTag = "smart_intercom_count"
                )
            }

            ToggleSettingRow(
                title = "Include Copper Earth Pit, Surge & Smart Hub",
                subtitle = "Dedicated <5 Ohm fence earth rod, lightning choke & gateway",
                checked = config.includeSurgeAndEarthProtection,
                onCheckedChange = { onChange(config.copy(includeSurgeAndEarthProtection = it)) },
                testTag = "smart_surge_switch"
            )

            LiveQuantitySummaryCard(
                title = "Live Smart Security & Automation Take-Off",
                practitionerTier = practitionerTier,
                metrics = listOf(
                    QuantityMetricItem("Fence Poles", "${qty.fencePolesCount.toInt()}"),
                    QuantityMetricItem("Gate Motors", "${qty.gateMotorUnits}"),
                    QuantityMetricItem("Smart Locks", "${qty.smartLockUnits}"),
                    QuantityMetricItem("Switches", "${qty.smartSwitchUnits}")
                ),
                engineeringTip = "Bond electric fence to an independent <=5 Ohm copper earth pit, keep HT leads >=50mm from LV Cat6 & verify neutral wire at switch boxes.",
                artisanTip = "Site checklist: ${qty.fencePolesCount.toInt()} fence poles, ${qty.gateMotorUnits} gate motor(s), ${qty.smartLockUnits} lock(s), ${qty.smartSwitchUnits} switch(es)."
            )
        }
    }
}

@Composable
fun BoreholeWaterConfigSection(
    config: BoreholeWaterConfig,
    isLaborOnly: Boolean = false,
    practitionerTier: PractitionerTier = PractitionerTier.EXPRESS_ARTISAN,
    subTabFilter: Int = -1,
    onChange: (BoreholeWaterConfig) -> Unit
) {
    val qty = remember(config) { MaterialQuantityEstimator.estimateBoreholeWaterQuantities(config) }
    val showSpecsTab = subTabFilter != 1
    val showScopeTab = subTabFilter != 0

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (showSpecsTab) {
            NigerianTierFieldGuideCard(
                tradeType = TradeType.BOREHOLE_WATER,
                practitionerTier = practitionerTier
            )

            ModularPhaseSelectorCard(
                allPhases = BoreholePhase.entries,
                selectedPhases = config.customPhases,
                phaseLabel = { it.label },
                phaseHint = { it.shortHint },
                onSelectionChange = { onChange(config.copy(customPhases = it)) },
                testTagPrefix = "borehole_phase"
            )

            WorkmanshipPricingCard(
                title = "Driller Rig & Rigging Crew Fee",
                singularUnit = "meter",
                pluralUnit = "meters",
                rule = config.laborRateRule,
                presets = listOf(
                    LaborRatePreset("₦4,500 / m (Coastal)", 1.0, 4500.0),
                    LaborRatePreset("₦7,500 / m (Rock)", 1.0, 7500.0),
                    LaborRatePreset("₦270k / 60m Hole", 60.0, 270000.0)
                ),
                onRuleChange = { onChange(config.copy(laborRateRule = it)) },
                testTagPrefix = "borehole_labor"
            )

            EnumDropdownField(
                label = "Borehole & Treatment Scope",
                selectedLabel = config.scope.label,
                options = BoreholeScope.entries,
                optionLabel = { it.label },
                onSelect = { onChange(config.copy(scope = it)) },
                testTag = "borehole_scope_dropdown"
            )
            ApproachHintBanner(config.scope.summary)

            EnumDropdownField(
                label = "Nigerian Geology / Rock Formation",
                selectedLabel = config.terrain.label,
                options = NigerianGeologyTerrain.entries,
                optionLabel = { it.label },
                onSelect = { onChange(config.copy(terrain = it)) },
                testTag = "borehole_terrain_dropdown"
            )

            if (!isLaborOnly) {
                EnumDropdownField(
                    label = "Submersible Pump Capacity",
                    selectedLabel = config.pumpSize.label,
                    options = BoreholePumpSize.entries,
                    optionLabel = { it.label },
                    onSelect = { onChange(config.copy(pumpSize = it)) },
                    testTag = "borehole_pump_dropdown"
                )
            }
        }

        if (showScopeTab) {
            FocusAwareDecimalField(
                label = "Target Borehole Drilling Depth (meters)",
                value = config.drillingDepthMeters,
                minValue = 25.0,
                maxValue = 220.0,
                onValidChange = { onChange(config.copy(drillingDepthMeters = it)) },
                testTag = "borehole_depth_meters"
            )

            ToggleSettingRow(
                title = "Include Geophysical VES Water Survey",
                subtitle = "Locates deepest clean aquifer before rig setup",
                checked = config.includeGeophysicalSurvey,
                onCheckedChange = { onChange(config.copy(includeGeophysicalSurvey = it)) },
                testTag = "borehole_survey_switch"
            )

            ToggleSettingRow(
                title = "Include Steel Tank Stanchion & 2000L Geepee Tank",
                subtitle = "3.6m elevated galvanized/angle-iron stand + overhead tank",
                checked = config.includeTankStanchionAndTank,
                onCheckedChange = { onChange(config.copy(includeTankStanchionAndTank = it)) },
                testTag = "borehole_stanchion_switch"
            )

            ToggleSettingRow(
                title = "Include FRP Water Treatment & UV Plant",
                subtitle = "Removes iron rust, odor, hardness & bacteria",
                checked = config.includeWaterTreatmentPlant,
                onCheckedChange = { onChange(config.copy(includeWaterTreatmentPlant = it)) },
                testTag = "borehole_treatment_switch"
            )

            LiveQuantitySummaryCard(
                title = "Live Borehole Casing & Plant Take-Off",
                practitionerTier = practitionerTier,
                metrics = listOf(
                    QuantityMetricItem("Depth", "${qty.drillingDepthMeters.toInt()} m"),
                    QuantityMetricItem("PVC Casing", "${qty.pvcCasingLengths3m.toInt()} len"),
                    QuantityMetricItem("Pump", "${qty.submersiblePumpUnits.toInt()} set"),
                    QuantityMetricItem("Treatment", "${qty.treatmentPlantKits.toInt()} kit")
                ),
                engineeringTip = "Grouting top 6m sanitary bentonite seal blocks septic contamination; match submersible TDH head to total lift + tank height.",
                artisanTip = "Site checklist: ${qty.drillingDepthMeters.toInt()}m drilling, ${qty.pvcCasingLengths3m.toInt()} blue casing lengths + gravel pack."
            )
        }
    }
}

@Composable
fun ScaffoldRentalConfigSection(
    config: ScaffoldRentalConfig,
    isLaborOnly: Boolean = false,
    practitionerTier: PractitionerTier = PractitionerTier.EXPRESS_ARTISAN,
    subTabFilter: Int = -1,
    onChange: (ScaffoldRentalConfig) -> Unit
) {
    val qty = remember(config) { MaterialQuantityEstimator.estimateScaffoldRentalQuantities(config) }
    val showSpecsTab = subTabFilter != 1
    val showScopeTab = subTabFilter != 0
    val hasScaffolds = config.scope != ScaffoldRentalScope.CONCRETE_PLANT_HIRE
    val hasPlant = config.scope != ScaffoldRentalScope.HFRAME_SCAFFOLD_ONLY

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (showSpecsTab) {
            NigerianTierFieldGuideCard(
                tradeType = TradeType.SCAFFOLD_RENTAL,
                practitionerTier = practitionerTier
            )

            ModularPhaseSelectorCard(
                allPhases = ScaffoldPhase.entries,
                selectedPhases = config.customPhases,
                phaseLabel = { it.label },
                phaseHint = { it.shortHint },
                onSelectionChange = { onChange(config.copy(customPhases = it)) },
                testTagPrefix = "scaffold_phase"
            )

            WorkmanshipPricingCard(
                title = "Rigging & Plant Operator Crew Rate",
                singularUnit = "set/crew",
                pluralUnit = "sets",
                rule = config.laborRateRule,
                presets = listOf(
                    LaborRatePreset("₦3,500 / set", 1.0, 3500.0),
                    LaborRatePreset("₦45,000 / 12 sets", 12.0, 45000.0),
                    LaborRatePreset("₦85,000 / 25 sets", 25.0, 85000.0)
                ),
                onRuleChange = { onChange(config.copy(laborRateRule = it)) },
                testTagPrefix = "scaffold_labor"
            )

            EnumDropdownField(
                label = "Equipment & Scaffolding Hire Scope",
                selectedLabel = config.scope.label,
                options = ScaffoldRentalScope.entries,
                optionLabel = { it.label },
                onSelect = { onChange(config.copy(scope = it)) },
                testTag = "scaffold_scope_dropdown"
            )
            ApproachHintBanner(config.scope.summary)
        }

        if (showScopeTab) {
            CountStepperRow(
                title = "Total Hire Duration (Days)",
                subtitle = "Active site rental period (e.g. 7 days = 1 wk, 14 days = 2 wks)",
                value = config.rentalDays,
                minValue = 1,
                maxValue = 120,
                onValueChange = { onChange(config.copy(rentalDays = it)) },
                testTag = "scaffold_days_count"
            )

            if (hasScaffolds) {
                CountStepperRow(
                    title = "H-Frame Steel Scaffold Sets",
                    subtitle = "2 H-frames + cross-braces + base jacks per set",
                    value = config.scaffoldSetsCount,
                    minValue = 2,
                    maxValue = 100,
                    onValueChange = { onChange(config.copy(scaffoldSetsCount = it)) },
                    testTag = "scaffold_sets_count"
                )
                ToggleSettingRow(
                    title = "Include Steel Catwalk Planks (2 per Set)",
                    subtitle = "Anti-slip galvanized working platforms for safe elevation",
                    checked = config.includeCatwalkPlanks,
                    onCheckedChange = { onChange(config.copy(includeCatwalkPlanks = it)) },
                    testTag = "scaffold_planks_switch"
                )
            }

            if (hasPlant) {
                ToggleSettingRow(
                    title = "Include Diesel / Electric Concrete Mixer",
                    subtitle = "Tilting drum concrete mixer for slab/column pours",
                    checked = config.includeConcreteMixer,
                    onCheckedChange = { onChange(config.copy(includeConcreteMixer = it)) },
                    testTag = "scaffold_mixer_switch"
                )
                ToggleSettingRow(
                    title = "Include Concrete Poker Vibrator",
                    subtitle = "Drive unit + flexible vibrating needle shaft",
                    checked = config.includePokerVibrator,
                    onCheckedChange = { onChange(config.copy(includePokerVibrator = it)) },
                    testTag = "scaffold_vibrator_switch"
                )
                CountStepperRow(
                    title = "Adjustable Steel Acrow Props",
                    subtitle = "Heavy-duty telescopic slab/beam decking shores",
                    value = config.acrowPropsCount,
                    minValue = 0,
                    maxValue = 200,
                    onValueChange = { onChange(config.copy(acrowPropsCount = it)) },
                    testTag = "scaffold_props_count"
                )
            }

            ToggleSettingRow(
                title = "Include Safe Erection & Dismantling Crew",
                subtitle = "Plumb erection, wall ties & post-hire striking crew",
                checked = config.includeDeliveryAndRiggingCrew,
                onCheckedChange = { onChange(config.copy(includeDeliveryAndRiggingCrew = it)) },
                testTag = "scaffold_crew_switch"
            )

            LiveQuantitySummaryCard(
                title = "Live Rental & Equipment Manifest",
                practitionerTier = practitionerTier,
                metrics = listOf(
                    QuantityMetricItem("Hire Days", "${qty.rentalDays} d"),
                    QuantityMetricItem("Set-Days", "${qty.scaffoldSetDays.toInt()}"),
                    QuantityMetricItem("Prop-Days", "${qty.acrowPropDays.toInt()}"),
                    QuantityMetricItem("Mixer", "${qty.mixerHireDays.toInt()} d")
                ),
                engineeringTip = "Inspect lock pins, set timber sole plates under jacks, tie towers >=2 tiers back to frame & verify BS EN 12811 guardrails.",
                artisanTip = "Waybill count: ${qty.scaffoldSetDays.toInt()} H-frame set-days across ${qty.rentalDays} days."
            )
        }
    }
}

@Composable
fun LandscapingConfigSection(
    config: LandscapingConfig,
    isLaborOnly: Boolean = false,
    practitionerTier: PractitionerTier = PractitionerTier.EXPRESS_ARTISAN,
    subTabFilter: Int = -1,
    onChange: (LandscapingConfig) -> Unit
) {
    val qty = remember(config) { MaterialQuantityEstimator.estimateLandscapingQuantities(config) }
    val showSpecsTab = subTabFilter != 1
    val showScopeTab = subTabFilter != 0
    val includeTurf = config.scope != LandscapingScope.GARDEN_LIGHTING_AND_SPRINKLER
    val includeLights = config.scope != LandscapingScope.CARPET_GRASS_AND_HEDGE

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (showSpecsTab) {
            NigerianTierFieldGuideCard(
                tradeType = TradeType.LANDSCAPING,
                practitionerTier = practitionerTier
            )

            ModularPhaseSelectorCard(
                allPhases = LandscapingPhase.entries,
                selectedPhases = config.customPhases,
                phaseLabel = { it.label },
                phaseHint = { it.shortHint },
                onSelectionChange = { onChange(config.copy(customPhases = it)) },
                testTagPrefix = "landscaping_phase"
            )

            WorkmanshipPricingCard(
                title = "Landscaper & Garden Crew Rate",
                singularUnit = "m²",
                pluralUnit = "m²",
                rule = config.laborRateRule,
                presets = listOf(
                    LaborRatePreset("₦1,650 / m²", 1.0, 1650.0),
                    LaborRatePreset("₦2,200 / m² (Full)", 1.0, 2200.0),
                    LaborRatePreset("₦150k / 100 m²", 100.0, 150000.0)
                ),
                onRuleChange = { onChange(config.copy(laborRateRule = it)) },
                testTagPrefix = "landscaping_labor"
            )

            EnumDropdownField(
                label = "Landscaping & Horticulture Scope",
                selectedLabel = config.scope.label,
                options = LandscapingScope.entries,
                optionLabel = { it.label },
                onSelect = { onChange(config.copy(scope = it)) },
                testTag = "landscaping_scope_dropdown"
            )
            ApproachHintBanner(config.scope.summary)

            if (includeTurf && !isLaborOnly) {
                EnumDropdownField(
                    label = "Lawn Grass / Artificial Turf Grade",
                    selectedLabel = config.turfType.label,
                    options = LawnTurfType.entries,
                    optionLabel = { it.label },
                    onSelect = { onChange(config.copy(turfType = it)) },
                    testTag = "landscaping_turf_dropdown"
                )
            }
        }

        if (showScopeTab) {
            if (includeTurf) {
                CountStepperRow(
                    title = "Ornamental Palms & Garden Shrubs",
                    subtitle = "Royal/Foxtail palms, trimmed ixora/ficus hedges",
                    value = config.ornamentalPalmsCount,
                    minValue = 0,
                    maxValue = 80,
                    onValueChange = { onChange(config.copy(ornamentalPalmsCount = it)) },
                    testTag = "landscaping_palms_count"
                )
                ToggleSettingRow(
                    title = "Include Loamy Topsoil & Organic Manure",
                    subtitle = "Strips cement rubble & lays fertile rooting bed",
                    checked = config.includeTopsoilAndManure,
                    onCheckedChange = { onChange(config.copy(includeTopsoilAndManure = it)) },
                    testTag = "landscaping_soil_switch"
                )
            }

            if (includeLights) {
                CountStepperRow(
                    title = "Weatherproof Garden Bollard Lights",
                    subtitle = "IP65 LED pathway bollards wired in buried conduit",
                    value = config.bollardLightsCount,
                    minValue = 0,
                    maxValue = 50,
                    onValueChange = { onChange(config.copy(bollardLightsCount = it)) },
                    testTag = "landscaping_lights_count"
                )
            }

            CountStepperRow(
                title = "Garden Sprinkler Watering Zones",
                subtitle = "Pop-up rotary spray heads + PVC manifold valves",
                value = config.sprinklerZonesCount,
                minValue = 0,
                maxValue = 16,
                onValueChange = { onChange(config.copy(sprinklerZonesCount = it)) },
                testTag = "landscaping_sprinkler_count"
            )

            ToggleSettingRow(
                title = "Include Precast Garden Border Edging Kerbs",
                subtitle = "Crisp concrete edging separating grass & interlock drive",
                checked = config.includeGardenEdgingKerbs,
                onCheckedChange = { onChange(config.copy(includeGardenEdgingKerbs = it)) },
                testTag = "landscaping_edging_switch"
            )

            DimensionEntriesHeader(
                title = "Lawn & Garden Zones",
                onAdd = {
                    val idx = config.entries.size + 1
                    onChange(
                        config.copy(
                            entries = config.entries + DimensionEntry(
                                label = "Garden Zone $idx",
                                width = 8.0,
                                widthUnit = DimensionUnit.M,
                                height = 4.0,
                                heightUnit = DimensionUnit.M,
                                quantity = 1
                            )
                        )
                    )
                },
                addTag = "landscaping_add_entry"
            )

            config.entries.forEachIndexed { index, entry ->
                DimensionEntryCard(
                    entry = entry,
                    canDelete = config.entries.size > 1,
                    onUpdate = { updated ->
                        onChange(config.copy(entries = config.entries.map { if (it.id == entry.id) updated else it }))
                    },
                    onDelete = {
                        onChange(config.copy(entries = config.entries.filterNot { it.id == entry.id }))
                    },
                    tagPrefix = "land_entry_$index"
                )
            }

            LiveQuantitySummaryCard(
                title = "Live Garden Turf & Irrigation Take-Off",
                practitionerTier = practitionerTier,
                metrics = listOf(
                    QuantityMetricItem("Turf Order", "${qty.turfOrderSqM.toInt()} m²"),
                    QuantityMetricItem("Palms", "${qty.palmsAndShrubsCount}"),
                    QuantityMetricItem("Bollards", "${qty.bollardLightsCount}"),
                    QuantityMetricItem("Edging", "${qty.gardenEdgingMeters.toInt()} m")
                ),
                engineeringTip = "Excavate builder's cement rubble 150mm deep, grade 1:80 away from foundation walls & wire IP65 bollards via 30mA RCCB.",
                artisanTip = "Site pack: ${qty.turfOrderSqM.toInt()} m² grass, ${qty.palmsAndShrubsCount} palms/shrubs, ${qty.gardenEdgingMeters.toInt()}m border kerbs."
            )
        }
    }
}

@Composable
fun ArchitectureConfigSection(
    config: ArchitectureConfig,
    isLaborOnly: Boolean = false,
    practitionerTier: PractitionerTier = PractitionerTier.EXPRESS_ARTISAN,
    subTabFilter: Int = -1,
    onChange: (ArchitectureConfig) -> Unit
) {
    val qty = remember(config) { MaterialQuantityEstimator.estimateArchitectureQuantities(config) }
    val showSpecsTab = subTabFilter != 1
    val showScopeTab = subTabFilter != 0
    val include3d = config.scope == ArchitectureScope.FULL_ARCHITECTURAL_AND_WORKING_DRAWINGS ||
        config.scope == ArchitectureScope.THREED_VISUALIZATION_AND_RENDERS
    val includeVisitsAndStamp = config.scope != ArchitectureScope.THREED_VISUALIZATION_AND_RENDERS

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (showSpecsTab) {
            NigerianTierFieldGuideCard(
                tradeType = TradeType.ARCHITECTURE,
                practitionerTier = practitionerTier
            )

            ModularPhaseSelectorCard(
                allPhases = ArchitecturePhase.entries,
                selectedPhases = config.customPhases,
                phaseLabel = { it.label },
                phaseHint = { it.shortHint },
                onSelectionChange = { onChange(config.copy(customPhases = it)) },
                testTagPrefix = "arch_phase"
            )

            WorkmanshipPricingCard(
                title = "Architect Design & CAD Fee Rule",
                singularUnit = "m²",
                pluralUnit = "m²",
                rule = config.laborRateRule,
                presets = listOf(
                    LaborRatePreset("₦1,800 / m²", 1.0, 1800.0),
                    LaborRatePreset("₦2,200 / m² (Full)", 1.0, 2200.0),
                    LaborRatePreset("₦220k / 100 m²", 100.0, 220000.0)
                ),
                onRuleChange = { onChange(config.copy(laborRateRule = it)) },
                testTagPrefix = "arch_labor"
            )

            EnumDropdownField(
                label = "Architectural Design Scope",
                selectedLabel = config.scope.label,
                options = ArchitectureScope.entries,
                optionLabel = { it.label },
                onSelect = { onChange(config.copy(scope = it)) },
                testTag = "arch_scope_dropdown"
            )
            ApproachHintBanner(config.scope.summary)

            EnumDropdownField(
                label = "Building Typology / Complexity",
                selectedLabel = config.buildingType.label,
                options = ArchitectureBuildingType.entries,
                optionLabel = { it.label },
                onSelect = { onChange(config.copy(buildingType = it)) },
                testTag = "arch_type_dropdown"
            )
        }

        if (showScopeTab) {
            FocusAwareDecimalField(
                label = "Total Gross Floor Area (m²)",
                value = config.floorAreaSqM,
                minValue = 45.0,
                maxValue = 25000.0,
                onValidChange = { onChange(config.copy(floorAreaSqM = it)) },
                testTag = "arch_area_input"
            )

            CountStepperRow(
                title = "Number of Floor Levels (Storeys)",
                subtitle = "Ground = 1, Duplex = 2, G+2 = 3 etc.",
                value = config.storeysCount,
                minValue = 1,
                maxValue = 10,
                onValueChange = { onChange(config.copy(storeysCount = it)) },
                testTag = "arch_storeys_count"
            )

            if (include3d) {
                CountStepperRow(
                    title = "3D Exterior / Interior Render Views",
                    subtitle = "High-resolution visualization perspectives",
                    value = config.threeDRendersCount,
                    minValue = 1,
                    maxValue = 20,
                    onValueChange = { onChange(config.copy(threeDRendersCount = it)) },
                    testTag = "arch_renders_count"
                )
            }

            if (includeVisitsAndStamp) {
                if (!isLaborOnly) {
                    ToggleSettingRow(
                        title = "Include Approval Blueprint Set & ARCON Seal",
                        subtitle = "5× A1/A3 stamped council submission sheets + MEP/structural coordination",
                        checked = config.includeApprovalStampAndMepCoord,
                        onCheckedChange = { onChange(config.copy(includeApprovalStampAndMepCoord = it)) },
                        testTag = "arch_approval_switch"
                    )
                }
                ToggleSettingRow(
                    title = "Include Architect Site Design Visits",
                    subtitle = "Periodic compliance checks during setting out, lintel & roofing",
                    checked = config.includeSiteSupervisionVisits,
                    onCheckedChange = { onChange(config.copy(includeSiteSupervisionVisits = it)) },
                    testTag = "arch_visits_switch"
                )
                if (config.includeSiteSupervisionVisits) {
                    CountStepperRow(
                        title = "Scheduled Design Inspection Visits",
                        subtitle = "Key structural & facade alignment checks",
                        value = config.supervisionVisitsCount,
                        minValue = 1,
                        maxValue = 30,
                        onValueChange = { onChange(config.copy(supervisionVisitsCount = it)) },
                        testTag = "arch_visits_count"
                    )
                }
            }

            LiveQuantitySummaryCard(
                title = "Live Architectural Deliverables",
                practitionerTier = practitionerTier,
                metrics = listOf(
                    QuantityMetricItem("Floor Area", "${qty.grossFloorAreaSqM.toInt()} m²"),
                    QuantityMetricItem("Sheets", "${qty.drawingSheetsCount}"),
                    QuantityMetricItem("3D Views", "${qty.threeDRenderViews}"),
                    QuantityMetricItem("Site Visits", "${qty.supervisionVisitsCount}")
                ),
                engineeringTip = "Verify actual perimeter survey setbacks & coordinate Structural + MEP riser chases on working drawings before approval submission.",
                artisanTip = "Deliverable pack: ${qty.drawingSheetsCount} CAD sheets, ${qty.threeDRenderViews} 3D view(s), ${qty.supervisionVisitsCount} design visit(s)."
            )
        }
    }
}

@Composable
fun SiteEngineeringConfigSection(
    config: SiteEngineeringConfig,
    isLaborOnly: Boolean = false,
    practitionerTier: PractitionerTier = PractitionerTier.EXPRESS_ARTISAN,
    subTabFilter: Int = -1,
    onChange: (SiteEngineeringConfig) -> Unit
) {
    val qty = remember(config) { MaterialQuantityEstimator.estimateSiteEngineeringQuantities(config) }
    val showSpecsTab = subTabFilter != 1
    val showScopeTab = subTabFilter != 0
    val includeCubes = config.scope != SiteEngineeringScope.SETTING_OUT_AND_VALUATION_AUDITS

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (showSpecsTab) {
            NigerianTierFieldGuideCard(
                tradeType = TradeType.SITE_ENGINEERING,
                practitionerTier = practitionerTier
            )

            ModularPhaseSelectorCard(
                allPhases = SiteEngineeringPhase.entries,
                selectedPhases = config.customPhases,
                phaseLabel = { it.label },
                phaseHint = { it.shortHint },
                onSelectionChange = { onChange(config.copy(customPhases = it)) },
                testTagPrefix = "eng_phase"
            )

            WorkmanshipPricingCard(
                title = "Site Engineer Supervision Rate",
                singularUnit = "visit",
                pluralUnit = "visits",
                rule = config.laborRateRule,
                presets = listOf(
                    LaborRatePreset("₦35,000 / visit", 1.0, 35000.0),
                    LaborRatePreset("₦40,000 / visit (QA)", 1.0, 40000.0),
                    LaborRatePreset("₦160k / 4 visits", 4.0, 160000.0)
                ),
                onRuleChange = { onChange(config.copy(laborRateRule = it)) },
                testTagPrefix = "eng_labor"
            )

            EnumDropdownField(
                label = "Site Supervision Scope",
                selectedLabel = config.scope.label,
                options = SiteEngineeringScope.entries,
                optionLabel = { it.label },
                onSelect = { onChange(config.copy(scope = it)) },
                testTag = "eng_scope_dropdown"
            )
            ApproachHintBanner(config.scope.summary)

            EnumDropdownField(
                label = "Development Scale / Complexity",
                selectedLabel = config.developmentScale.label,
                options = SiteDevelopmentScale.entries,
                optionLabel = { it.label },
                onSelect = { onChange(config.copy(developmentScale = it)) },
                testTag = "eng_scale_dropdown"
            )
        }

        if (showScopeTab) {
            FocusAwareDecimalField(
                label = "Supervised Building Footprint (m²)",
                value = config.floorAreaSqM,
                minValue = 60.0,
                maxValue = 30000.0,
                onValidChange = { onChange(config.copy(floorAreaSqM = it)) },
                testTag = "eng_area_input"
            )

            CountStepperRow(
                title = "Active Supervision Duration (Weeks)",
                subtitle = "Duration from setting out through finishes & snagging",
                value = config.supervisionWeeks,
                minValue = 1,
                maxValue = 104,
                onValueChange = { onChange(config.copy(supervisionWeeks = it)) },
                testTag = "eng_weeks_count"
            )

            CountStepperRow(
                title = "Scheduled QA Site Inspection Visits",
                subtitle = "Pre-pour steel checks, slump tests & stage audits",
                value = config.scheduledInspectionsCount,
                minValue = 2,
                maxValue = 150,
                onValueChange = { onChange(config.copy(scheduledInspectionsCount = it)) },
                testTag = "eng_visits_count"
            )

            if (includeCubes) {
                CountStepperRow(
                    title = "Concrete 7/28-Day Lab Cube Test Batches",
                    subtitle = "150mm cube moulds crushed at accredited lab per pour",
                    value = config.concreteCubeTestBatches,
                    minValue = 0,
                    maxValue = 30,
                    onValueChange = { onChange(config.copy(concreteCubeTestBatches = it)) },
                    testTag = "eng_cubes_count"
                )
            }

            if (!isLaborOnly) {
                ToggleSettingRow(
                    title = "Include Interim Contractor Valuation Reports",
                    subtitle = "Audit completed work & certify milestone stage payments",
                    checked = config.includeMilestoneValuationReports,
                    onCheckedChange = { onChange(config.copy(includeMilestoneValuationReports = it)) },
                    testTag = "eng_valuation_switch"
                )
                ToggleSettingRow(
                    title = "Include COREN Site QA Dossier & Snag Log",
                    subtitle = "Compiled test sheets, rebar cover logs & completion sign-off",
                    checked = config.includeCorenAsBuiltLog,
                    onCheckedChange = { onChange(config.copy(includeCorenAsBuiltLog = it)) },
                    testTag = "eng_coren_switch"
                )
            }

            LiveQuantitySummaryCard(
                title = "Live Site Supervision & QA Plan",
                practitionerTier = practitionerTier,
                metrics = listOf(
                    QuantityMetricItem("Duration", "${qty.supervisionWeeks} wks"),
                    QuantityMetricItem("QA Visits", "${qty.inspectionVisitsCount}"),
                    QuantityMetricItem("Cube Sets", "${qty.concreteCubeBatches}"),
                    QuantityMetricItem("Valuations", "${qty.valuationReportsCount}")
                ),
                engineeringTip = "Mandate pre-pour rebar cover/lap sign-off & take 150mm cube moulds for footing, columns & suspended slab pours.",
                artisanTip = "Site schedule: ${qty.supervisionWeeks} weeks, ${qty.inspectionVisitsCount} site checks & ${qty.concreteCubeBatches} concrete cube batch(es)."
            )
        }
    }
}

@Composable
fun SurveyGeotechConfigSection(
    config: SurveyGeotechConfig,
    isLaborOnly: Boolean = false,
    practitionerTier: PractitionerTier = PractitionerTier.EXPRESS_ARTISAN,
    subTabFilter: Int = -1,
    onChange: (SurveyGeotechConfig) -> Unit
) {
    val qty = remember(config) { MaterialQuantityEstimator.estimateSurveyGeotechQuantities(config) }
    val showSpecsTab = subTabFilter != 1
    val showScopeTab = subTabFilter != 0
    val hasSurvey = config.scope != SurveyGeotechScope.GEOTECHNICAL_CPT_SOIL_TEST_ONLY
    val hasSoil = config.scope != SurveyGeotechScope.BOUNDARY_AND_TOPO_SURVEY_ONLY

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (showSpecsTab) {
            NigerianTierFieldGuideCard(
                tradeType = TradeType.SURVEY_GEOTECH,
                practitionerTier = practitionerTier
            )

            ModularPhaseSelectorCard(
                allPhases = SurveyGeotechPhase.entries,
                selectedPhases = config.customPhases,
                phaseLabel = { it.label },
                phaseHint = { it.shortHint },
                onSelectionChange = { onChange(config.copy(customPhases = it)) },
                testTagPrefix = "surv_phase"
            )

            WorkmanshipPricingCard(
                title = "Survey & Geotech Field Crew Rate",
                singularUnit = "plot",
                pluralUnit = "plots",
                rule = config.laborRateRule,
                presets = listOf(
                    LaborRatePreset("₦85,000 / plot", 1.0, 85000.0),
                    LaborRatePreset("₦95,000 / plot (Std)", 1.0, 95000.0),
                    LaborRatePreset("₦180k / 2 plots", 2.0, 180000.0)
                ),
                onRuleChange = { onChange(config.copy(laborRateRule = it)) },
                testTagPrefix = "surv_labor"
            )

            EnumDropdownField(
                label = "Survey & Soil Investigation Scope",
                selectedLabel = config.scope.label,
                options = SurveyGeotechScope.entries,
                optionLabel = { it.label },
                onSelect = { onChange(config.copy(scope = it)) },
                testTag = "surv_scope_dropdown"
            )
            ApproachHintBanner(config.scope.summary)

            EnumDropdownField(
                label = "Site Terrain & Accessibility",
                selectedLabel = config.terrain.label,
                options = SurveyTerrainComplexity.entries,
                optionLabel = { it.label },
                onSelect = { onChange(config.copy(terrain = it)) },
                testTag = "surv_terrain_dropdown"
            )
        }

        if (showScopeTab) {
            CountStepperRow(
                title = "Land Size (Standard Plot Units)",
                subtitle = "1 = half/single plot (~450–650m²), 2 = full/double plot etc.",
                value = config.plotCountOrHalfPlots,
                minValue = 1,
                maxValue = 50,
                onValueChange = { onChange(config.copy(plotCountOrHalfPlots = it)) },
                testTag = "surv_plots_count"
            )

            if (hasSoil) {
                CountStepperRow(
                    title = "Geotechnical CPT / Boring Test Points",
                    subtitle = "Sounding holes across proposed building footprint",
                    value = config.cptOrBoringPointsCount,
                    minValue = 1,
                    maxValue = 20,
                    onValueChange = { onChange(config.copy(cptOrBoringPointsCount = it)) },
                    testTag = "surv_cpt_count"
                )
            }

            if (hasSurvey && !isLaborOnly) {
                ToggleSettingRow(
                    title = "Include Cast Concrete Corner Beacons",
                    subtitle = "Numbered perimeter boundary beacons planted in-situ",
                    checked = config.includeConcreteBeacons,
                    onCheckedChange = { onChange(config.copy(includeConcreteBeacons = it)) },
                    testTag = "surv_beacons_switch"
                )
                ToggleSettingRow(
                    title = "Include Red-Copy Survey & Charting Set",
                    subtitle = "Registered SURCON plan + Ministry charting verification",
                    checked = config.includeRedCopyCharting,
                    onCheckedChange = { onChange(config.copy(includeRedCopyCharting = it)) },
                    testTag = "surv_redcopy_switch"
                )
            }

            LiveQuantitySummaryCard(
                title = "Live Survey & Geotech Deliverables",
                practitionerTier = practitionerTier,
                metrics = listOf(
                    QuantityMetricItem("Plots", "${qty.plotUnitsCount}"),
                    QuantityMetricItem("Beacons", "${qty.concreteBeaconsCount}"),
                    QuantityMetricItem("CPT Pts", "${qty.cptSoilTestPoints}"),
                    QuantityMetricItem("Reports", "${qty.redCopyPlanSets + qty.geotechReportsCount}")
                ),
                engineeringTip = "Tie RTK traverse to verified state control beacon, verify zero acquisition overlap & log groundwater level on CPT soundings.",
                artisanTip = "Field pack: ${qty.concreteBeaconsCount} corner beacons, ${qty.cptSoilTestPoints} soil test point(s) across ${qty.plotUnitsCount} plot unit(s)."
            )
        }
    }
}
