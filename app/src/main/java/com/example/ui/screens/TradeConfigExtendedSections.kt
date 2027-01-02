// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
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
import com.example.domain.model.CctvChannelPack
import com.example.domain.model.DimensionEntry
import com.example.domain.model.DimensionUnit
import com.example.domain.model.HvacAcConfig
import com.example.domain.model.HvacInstallationScope
import com.example.domain.model.HvacPhase
import com.example.domain.model.HvacUnitCapacity
import com.example.domain.model.InterlockConfig
import com.example.domain.model.InterlockPhase
import com.example.domain.model.InterlockStoneType
import com.example.domain.model.PaintFinishGrade
import com.example.domain.model.PaintingApproach
import com.example.domain.model.PaintingConfig
import com.example.domain.model.PaintingPhase
import com.example.domain.model.PractitionerTier
import com.example.domain.model.SecurityCctvConfig
import com.example.domain.model.SecurityPhase
import com.example.domain.model.SecuritySystemScope
import com.example.domain.model.TradeType
import com.example.util.Formatters
import kotlin.math.roundToInt

@Composable
fun PaintingConfigSection(
    config: PaintingConfig,
    isLaborOnly: Boolean = false,
    practitionerTier: PractitionerTier = PractitionerTier.EXPRESS_ARTISAN,
    subTabFilter: Int = -1,
    onChange: (PaintingConfig) -> Unit
) {
    val qty = remember(config) { MaterialQuantityEstimator.estimatePaintingQuantities(config) }
    val showMaterialsAndSpecs = practitionerTier != PractitionerTier.EXPRESS_ARTISAN || isLaborOnly
    val showSpecsTab = subTabFilter != 1
    val showScopeTab = subTabFilter != 0

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (showSpecsTab) {
            NigerianTierFieldGuideCard(
                tradeType = TradeType.PAINTING,
                practitionerTier = practitionerTier
            )

            ModularPhaseSelectorCard(
                allPhases = PaintingPhase.entries,
                selectedPhases = config.customPhases,
                phaseLabel = { it.label },
                phaseHint = { it.shortHint },
                onSelectionChange = { onChange(config.copy(customPhases = it)) },
                testTagPrefix = "painting_phase"
            )

            WorkmanshipPricingCard(
                title = "Painter Workmanship Rate",
                singularUnit = "m²",
                pluralUnit = "m²",
                rule = config.laborRateRule,
                presets = listOf(
                    LaborRatePreset("₦950 / m²", 1.0, 950.0),
                    LaborRatePreset("₦1,250 / m² (Screed+Paint)", 1.0, 1250.0),
                    LaborRatePreset("₦55,000 / 50 m²", 50.0, 55000.0)
                ),
                onRuleChange = { onChange(config.copy(laborRateRule = it)) },
                testTagPrefix = "painting_labor"
            )

            EnumDropdownField(
                label = "Painting Work Type",
                selectedLabel = config.approach.label,
                options = PaintingApproach.entries,
                optionLabel = { it.label },
                onSelect = { selected ->
                    val defaultScreed = selected == PaintingApproach.FULL_SCREED_PRIMER_AND_PAINT
                    val defaultGrade = if (selected == PaintingApproach.EXTERIOR_TEXCOTE_WEATHERPROOF) {
                        PaintFinishGrade.TEXCOTE_WEATHERPROOF
                    } else {
                        config.finishGrade
                    }
                    onChange(
                        config.copy(
                            approach = selected,
                            includeWallScreeding = defaultScreed,
                            finishGrade = defaultGrade
                        )
                    )
                },
                testTag = "painting_approach_dropdown"
            )
            ApproachHintBanner(config.approach.summary)

            if (!isLaborOnly) {
                EnumDropdownField(
                    label = "Paint Grade & 20L Bucket Type",
                    selectedLabel = config.finishGrade.label,
                    options = PaintFinishGrade.entries,
                    optionLabel = { it.label },
                    onSelect = { onChange(config.copy(finishGrade = it)) },
                    testTag = "painting_grade_dropdown"
                )
            }
        }

        if (showScopeTab) {

        CountStepperRow(
            title = "Finish Coats Count",
            subtitle = "Standard 2 finish coats after primer (or 1–3 coats)",
            value = config.coatsCount,
            minValue = 1,
            maxValue = 3,
            onValueChange = { onChange(config.copy(coatsCount = it)) },
            testTag = "painting_coats_count"
        )

        ToggleSettingRow(
            title = "Include Full POP / Putty Wall Screeding",
            subtitle = "Skims rough sandcrete plaster smooth before priming",
            checked = config.includeWallScreeding,
            onCheckedChange = { onChange(config.copy(includeWallScreeding = it)) },
            testTag = "painting_screed_switch"
        )

        ToggleSettingRow(
            title = "Include Doors, Frames & Gloss Trim",
            subtitle = "Enamel gloss painting on timber/steel doors & frames",
            checked = config.includeGlossDoorsAndTrim,
            onCheckedChange = { onChange(config.copy(includeGlossDoorsAndTrim = it)) },
            testTag = "painting_gloss_switch"
        )

        if (config.includeGlossDoorsAndTrim) {
            CountStepperRow(
                title = "Doors & Frames to Gloss Paint",
                subtitle = "Number of door leaves & architrave frames",
                value = config.doorsAndFramesCount,
                minValue = 0,
                maxValue = 40,
                onValueChange = { onChange(config.copy(doorsAndFramesCount = it)) },
                testTag = "painting_doors_count"
            )
        }

        if (showMaterialsAndSpecs && !isLaborOnly) {
            Column {
                Text(
                    "Paint & Putty Wastage Buffer: ${config.wastagePercent.toInt()}%",
                    style = MaterialTheme.typography.titleSmall
                )
                Slider(
                    value = config.wastagePercent.toFloat(),
                    onValueChange = { onChange(config.copy(wastagePercent = it.roundToInt().toDouble())) },
                    valueRange = 0f..20f,
                    steps = 19,
                    modifier = Modifier.testTag("painting_wastage_slider")
                )
            }
        }

        LiveQuantitySummaryCard(
            title = "Live Wall Area & Paint Bucket Take-Off",
            practitionerTier = practitionerTier,
            metrics = listOf(
                QuantityMetricItem("Wall Area", "${Formatters.formatQty(qty.wallAreaSqM)} m²"),
                QuantityMetricItem("Screed Bags", "${qty.screedPuttyBags20Kg.toInt()}"),
                QuantityMetricItem("Primer 20L", "${qty.primerBuckets20L.toInt()}"),
                QuantityMetricItem("Finish 20L", "${qty.finishPaintBuckets20L.toInt()}")
            ),
            engineeringTip = "Verify wall moisture <12%, skim in 2 sanded passes, seal with alkali primer & apply ${config.coatsCount} wet finish coats.",
            artisanTip = "Quick count: ${qty.finishPaintBuckets20L.toInt()} bucket(s) of ${config.finishGrade.label.substringBefore(" (")} + ${qty.primerBuckets20L.toInt()} primer bucket(s)."
        )

        DimensionEntriesHeader(
            title = "Walls & Ceilings to Paint (Perimeter × Height)",
            onAdd = {
                onChange(
                    config.copy(
                        entries = config.entries + DimensionEntry(
                            label = "Room ${config.entries.size + 1}",
                            width = 12.0,
                            widthUnit = DimensionUnit.M,
                            height = 3.0,
                            heightUnit = DimensionUnit.M,
                            quantity = 1
                        )
                    )
                )
            },
            addTag = "painting_add_wall_btn"
        )

        config.entries.forEachIndexed { idx, entry ->
            DimensionEntryCard(
                entry = entry,
                canDelete = config.entries.size > 1,
                onUpdate = { updated ->
                    onChange(config.copy(entries = config.entries.mapIndexed { i, item -> if (i == idx) updated else item }))
                },
                onDelete = {
                    onChange(config.copy(entries = config.entries.filterIndexed { i, _ -> i != idx }))
                },
                tagPrefix = "painting_entry_$idx"
            )
        }
        }
    }
}

@Composable
fun InterlockConfigSection(
    config: InterlockConfig,
    isLaborOnly: Boolean = false,
    practitionerTier: PractitionerTier = PractitionerTier.EXPRESS_ARTISAN,
    subTabFilter: Int = -1,
    onChange: (InterlockConfig) -> Unit
) {
    val qty = remember(config) { MaterialQuantityEstimator.estimateInterlockQuantities(config) }
    val showSpecsTab = subTabFilter != 1
    val showScopeTab = subTabFilter != 0

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (showSpecsTab) {
            NigerianTierFieldGuideCard(
                tradeType = TradeType.INTERLOCK,
                practitionerTier = practitionerTier
            )

            ModularPhaseSelectorCard(
                allPhases = InterlockPhase.entries,
                selectedPhases = config.customPhases,
                phaseLabel = { it.label },
                phaseHint = { it.shortHint },
                onSelectionChange = { onChange(config.copy(customPhases = it)) },
                testTagPrefix = "interlock_phase"
            )

            WorkmanshipPricingCard(
                title = "Interlock Paving Labor Rule",
                singularUnit = "m²",
                pluralUnit = "m²",
                rule = config.laborRateRule,
                presets = listOf(
                    LaborRatePreset("₦2,200 / m²", 1.0, 2200.0),
                    LaborRatePreset("₦2,800 / m² (Heavy)", 1.0, 2800.0),
                    LaborRatePreset("₦220,000 / 100 m²", 100.0, 220000.0)
                ),
                onRuleChange = { onChange(config.copy(laborRateRule = it)) },
                testTagPrefix = "interlock_labor"
            )

            if (!isLaborOnly) {
                EnumDropdownField(
                    label = "Paver Thickness & Compound Load",
                    selectedLabel = config.stoneType.label,
                    options = InterlockStoneType.entries,
                    optionLabel = { it.label },
                    onSelect = { onChange(config.copy(stoneType = it)) },
                    testTag = "interlock_stone_dropdown"
                )
            }
        }

        if (showScopeTab) {

        ToggleSettingRow(
            title = "Include Crushed Granite Hardcore Subbase",
            subtitle = "Stabilizes compound driveway against mud & car tyre sinking",
            checked = config.includeGraniteHardcoreBase,
            onCheckedChange = { onChange(config.copy(includeGraniteHardcoreBase = it)) },
            testTag = "interlock_hardcore_switch"
        )

        ToggleSettingRow(
            title = "Include Precast Kerbs & Cement Edge Haunch",
            subtitle = "Locks outer interlock edges so stones never shift apart",
            checked = config.includePrecastKerbsAndCementHaunch,
            onCheckedChange = { onChange(config.copy(includePrecastKerbsAndCementHaunch = it)) },
            testTag = "interlock_kerbs_switch"
        )

        if (config.includePrecastKerbsAndCementHaunch) {
            var kerbFocused by remember { mutableStateOf(false) }
            var kerbText by remember { mutableStateOf(Formatters.formatQty(config.kerbLinearMeters)) }
            LaunchedEffect(config.kerbLinearMeters, kerbFocused) {
                if (!kerbFocused) kerbText = Formatters.formatQty(config.kerbLinearMeters)
            }
            OutlinedTextField(
                value = kerbText,
                onValueChange = { raw ->
                    kerbText = raw
                    raw.toDoubleOrNull()?.let { v ->
                        if (v >= 0.0) onChange(config.copy(kerbLinearMeters = v))
                    }
                },
                label = { Text("Precast Border Kerbs Length (meters)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { kerbFocused = it.isFocused }
                    .testTag("interlock_kerb_meters")
            )
        }

        ToggleSettingRow(
            title = "Include Plate Compactor Vibration & Joint Sand Wash",
            subtitle = "Vibrates stones flat and brushes fine sand into all joints",
            checked = config.includeVibroCompactorAndWash,
            onCheckedChange = { onChange(config.copy(includeVibroCompactorAndWash = it)) },
            testTag = "interlock_compactor_switch"
        )

        if (!isLaborOnly && practitionerTier != PractitionerTier.EXPRESS_ARTISAN) {
            Column {
                Text(
                    "Edge Cut & Breakage Allowance: ${config.wastagePercent.toInt()}%",
                    style = MaterialTheme.typography.titleSmall
                )
                Slider(
                    value = config.wastagePercent.toFloat(),
                    onValueChange = { onChange(config.copy(wastagePercent = it.roundToInt().toDouble())) },
                    valueRange = 3f..15f,
                    steps = 11,
                    modifier = Modifier.testTag("interlock_wastage_slider")
                )
            }
        }

        LiveQuantitySummaryCard(
            title = "Live Compound Paving & Subbase Take-Off",
            practitionerTier = practitionerTier,
            metrics = listOf(
                QuantityMetricItem("Paved Area", "${Formatters.formatQty(qty.pavedAreaSqM)} m²"),
                QuantityMetricItem("Order SqM", "${qty.paverOrderSqM.toInt()} m²"),
                QuantityMetricItem("Stone Dust", "${qty.stoneDustTonnes.toInt()} t"),
                QuantityMetricItem("Cement", "${qty.cementBags50Kg.toInt()} bags")
            ),
            engineeringTip = "Confirm >=1.5% storm drainage slope to gutter, compact hardcore base & haunch perimeter kerbs in 1:3 concrete.",
            artisanTip = "Yard order: ~${qty.estimatedStonesCount} interlocking stones (${qty.paverOrderSqM.toInt()} m²) + ${qty.stoneDustTonnes.toInt()}t granite dust."
        )

        DimensionEntriesHeader(
            title = "Driveway & Walkway Zones",
            onAdd = {
                onChange(
                    config.copy(
                        entries = config.entries + DimensionEntry(
                            label = "Compound Zone ${config.entries.size + 1}",
                            width = 8.0,
                            widthUnit = DimensionUnit.M,
                            height = 4.0,
                            heightUnit = DimensionUnit.M,
                            quantity = 1
                        )
                    )
                )
            },
            addTag = "interlock_add_zone_btn"
        )

        config.entries.forEachIndexed { idx, entry ->
            DimensionEntryCard(
                entry = entry,
                canDelete = config.entries.size > 1,
                onUpdate = { updated ->
                    onChange(config.copy(entries = config.entries.mapIndexed { i, item -> if (i == idx) updated else item }))
                },
                onDelete = {
                    onChange(config.copy(entries = config.entries.filterIndexed { i, _ -> i != idx }))
                },
                tagPrefix = "interlock_entry_$idx"
            )
        }
        }
    }
}

@Composable
fun HvacAcConfigSection(
    config: HvacAcConfig,
    isLaborOnly: Boolean = false,
    practitionerTier: PractitionerTier = PractitionerTier.EXPRESS_ARTISAN,
    subTabFilter: Int = -1,
    onChange: (HvacAcConfig) -> Unit
) {
    val qty = remember(config) { MaterialQuantityEstimator.estimateHvacAcQuantities(config) }
    val showSpecsTab = subTabFilter != 1
    val showScopeTab = subTabFilter != 0

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (showSpecsTab) {
            NigerianTierFieldGuideCard(
                tradeType = TradeType.HVAC_AC,
                practitionerTier = practitionerTier
            )

            ModularPhaseSelectorCard(
                allPhases = HvacPhase.entries,
                selectedPhases = config.customPhases,
                phaseLabel = { it.label },
                phaseHint = { it.shortHint },
                onSelectionChange = { onChange(config.copy(customPhases = it)) },
                testTagPrefix = "hvac_phase"
            )

            WorkmanshipPricingCard(
                title = "AC Installation Workmanship Rule",
                singularUnit = "AC unit",
                pluralUnit = "AC units",
                rule = config.laborRateRule,
                presets = listOf(
                    LaborRatePreset("₦28,000 / AC", 1.0, 28000.0),
                    LaborRatePreset("₦35,000 / AC (Concealed)", 1.0, 35000.0),
                    LaborRatePreset("₦90,000 / 3 ACs", 3.0, 90000.0)
                ),
                onRuleChange = { onChange(config.copy(laborRateRule = it)) },
                testTagPrefix = "hvac_labor"
            )

            EnumDropdownField(
                label = "AC Job Scope",
                selectedLabel = config.scope.label,
                options = HvacInstallationScope.entries,
                optionLabel = { it.label },
                onSelect = { onChange(config.copy(scope = it)) },
                testTag = "hvac_scope_dropdown"
            )
            ApproachHintBanner(config.scope.summary)

            if (!isLaborOnly && config.scope == HvacInstallationScope.SUPPLY_AND_INSTALL_FULL) {
                EnumDropdownField(
                    label = "AC Horsepower & Type (${config.unitCapacity.btuLabel})",
                    selectedLabel = config.unitCapacity.label,
                    options = HvacUnitCapacity.entries,
                    optionLabel = { it.label },
                    onSelect = { onChange(config.copy(unitCapacity = it)) },
                    testTag = "hvac_capacity_dropdown"
                )
            }
        }

        if (showScopeTab) {

        CountStepperRow(
            title = "Number of AC Units",
            subtitle = "Total rooms / halls receiving AC units or copper first-fix",
            value = config.unitsCount,
            minValue = 1,
            maxValue = 30,
            onValueChange = { onChange(config.copy(unitsCount = it)) },
            testTag = "hvac_units_count"
        )

        var pipeFocused by remember { mutableStateOf(false) }
        var pipeText by remember { mutableStateOf(Formatters.formatQty(config.averagePipeRunMeters)) }
        LaunchedEffect(config.averagePipeRunMeters, pipeFocused) {
            if (!pipeFocused) pipeText = Formatters.formatQty(config.averagePipeRunMeters)
        }
        OutlinedTextField(
            value = pipeText,
            onValueChange = { raw ->
                pipeText = raw
                raw.toDoubleOrNull()?.let { v ->
                    if (v in 2.0..30.0) onChange(config.copy(averagePipeRunMeters = v))
                }
            },
            label = { Text("Average Copper Pipe Distance per AC (m)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { pipeFocused = it.isFocused }
                .testTag("hvac_pipe_run_meters")
        )

        ToggleSettingRow(
            title = "Include 20A/32A AC Isolator & AVS Surge Guard",
            subtitle = "Protects compressor board from PHCN high/low voltage spikes",
            checked = config.includeAvsSurgeAndIsolator,
            onCheckedChange = { onChange(config.copy(includeAvsSurgeAndIsolator = it)) },
            testTag = "hvac_avs_switch"
        )

        ToggleSettingRow(
            title = "Include Concealed PVC Condensate Drain Piping",
            subtitle = "Sloped drain pipe so indoor AC never drips down painted walls",
            checked = config.includeDrainPiping,
            onCheckedChange = { onChange(config.copy(includeDrainPiping = it)) },
            testTag = "hvac_drain_switch"
        )

        LiveQuantitySummaryCard(
            title = "Live Cooling Pipe & Accessories Take-Off",
            practitionerTier = practitionerTier,
            metrics = listOf(
                QuantityMetricItem("AC Units", "${qty.unitsCount}"),
                QuantityMetricItem("Copper Run", "${qty.totalCopperPipeMeters.toInt()} m"),
                QuantityMetricItem("Drain PVC", "${qty.drainPipeLengths.toInt()} len"),
                QuantityMetricItem("Brackets", "${qty.outdoorBracketSets.toInt()} set")
            ),
            engineeringTip = "Insulate suction & liquid copper pipes independently, pressure-check concealed lines before plaster & pull <500-micron vacuum.",
            artisanTip = "Site pack: ${qty.totalCopperPipeMeters.toInt()}m copper + Armaflex insulation for ${qty.unitsCount} unit(s)."
        )
        }
    }
}

@Composable
fun SecurityCctvConfigSection(
    config: SecurityCctvConfig,
    isLaborOnly: Boolean = false,
    practitionerTier: PractitionerTier = PractitionerTier.EXPRESS_ARTISAN,
    subTabFilter: Int = -1,
    onChange: (SecurityCctvConfig) -> Unit
) {
    val qty = remember(config) { MaterialQuantityEstimator.estimateSecurityCctvQuantities(config) }
    val showSpecsTab = subTabFilter != 1
    val showScopeTab = subTabFilter != 0
    val hasCctv = config.scope == SecuritySystemScope.CCTV_FULL_KIT ||
        config.scope == SecuritySystemScope.CCTV_AND_ELECTRIC_FENCE
    val hasFence = config.scope == SecuritySystemScope.ELECTRIC_FENCE_PERIMETER ||
        config.scope == SecuritySystemScope.CCTV_AND_ELECTRIC_FENCE

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (showSpecsTab) {
            NigerianTierFieldGuideCard(
                tradeType = TradeType.SECURITY_CCTV,
                practitionerTier = practitionerTier
            )

            ModularPhaseSelectorCard(
                allPhases = SecurityPhase.entries,
                selectedPhases = config.customPhases,
                phaseLabel = { it.label },
                phaseHint = { it.shortHint },
                onSelectionChange = { onChange(config.copy(customPhases = it)) },
                testTagPrefix = "security_phase"
            )

            WorkmanshipPricingCard(
                title = "Security & CCTV Labor Rule",
                singularUnit = "camera/zone",
                pluralUnit = "points",
                rule = config.laborRateRule,
                presets = listOf(
                    LaborRatePreset("₦15,000 / point", 1.0, 15000.0),
                    LaborRatePreset("₦95,000 / 8-Cam Site", 8.0, 95000.0),
                    LaborRatePreset("₦65,000 / Fence Zone", 1.0, 65000.0)
                ),
                onRuleChange = { onChange(config.copy(laborRateRule = it)) },
                testTagPrefix = "security_labor"
            )

            EnumDropdownField(
                label = "Security System Scope",
                selectedLabel = config.scope.label,
                options = SecuritySystemScope.entries,
                optionLabel = { it.label },
                onSelect = { onChange(config.copy(scope = it)) },
                testTag = "security_scope_dropdown"
            )
            ApproachHintBanner(config.scope.summary)

            if (hasCctv && !isLaborOnly) {
                EnumDropdownField(
                    label = "DVR / NVR Recorder Capacity",
                    selectedLabel = config.channelPack.label,
                    options = CctvChannelPack.entries,
                    optionLabel = { it.label },
                    onSelect = { pack ->
                        onChange(config.copy(channelPack = pack, cameraCount = pack.defaultCameras))
                    },
                    testTag = "security_channel_dropdown"
                )
            }
        }

        if (showScopeTab) {
            if (hasCctv) {

            CountStepperRow(
                title = "Total CCTV Cameras (Outdoor & Indoor)",
                subtitle = "Night-vision HD / IP weatherproof bullet & dome cameras",
                value = config.cameraCount,
                minValue = 1,
                maxValue = 32,
                onValueChange = { onChange(config.copy(cameraCount = it)) },
                testTag = "security_camera_count"
            )

            var cableFocused by remember { mutableStateOf(false) }
            var cableText by remember { mutableStateOf(Formatters.formatQty(config.cableRunMeters)) }
            LaunchedEffect(config.cableRunMeters, cableFocused) {
                if (!cableFocused) cableText = Formatters.formatQty(config.cableRunMeters)
            }
            OutlinedTextField(
                value = cableText,
                onValueChange = { raw ->
                    cableText = raw
                    raw.toDoubleOrNull()?.let { v ->
                        if (v >= 10.0) onChange(config.copy(cableRunMeters = v))
                    }
                },
                label = { Text("Total Cat6 / RG59 Cable Run (meters)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { cableFocused = it.isFocused }
                    .testTag("security_cable_meters")
            )
        }

        if (hasFence) {
            var fenceFocused by remember { mutableStateOf(false) }
            var fenceText by remember { mutableStateOf(Formatters.formatQty(config.fencePerimeterMeters)) }
            LaunchedEffect(config.fencePerimeterMeters, fenceFocused) {
                if (!fenceFocused) fenceText = Formatters.formatQty(config.fencePerimeterMeters)
            }
            OutlinedTextField(
                value = fenceText,
                onValueChange = { raw ->
                    fenceText = raw
                    raw.toDoubleOrNull()?.let { v ->
                        if (v >= 10.0) onChange(config.copy(fencePerimeterMeters = v))
                    }
                },
                label = { Text("Compound Fence Wall Perimeter (meters)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { fenceFocused = it.isFocused }
                    .testTag("security_fence_meters")
            )
        }

        if (hasCctv) {
            ToggleSettingRow(
                title = "Include 24\" Display Monitor & Backup Mini-UPS",
                subtitle = "Keeps cameras & DVR recording during PHCN/gen switchover",
                checked = config.includeMonitorAndBackupUps,
                onCheckedChange = { onChange(config.copy(includeMonitorAndBackupUps = it)) },
                testTag = "security_ups_switch"
            )
        }

        ToggleSettingRow(
            title = "Include Mobile Phone Remote Viewing Setup",
            subtitle = "Pairs client Android/iPhone app for live monitoring anywhere",
            checked = config.includeRemotePhoneViewingSetup,
            onCheckedChange = { onChange(config.copy(includeRemotePhoneViewingSetup = it)) },
            testTag = "security_phone_switch"
        )

        LiveQuantitySummaryCard(
            title = "Live Security Hardware & Cable Take-Off",
            practitionerTier = practitionerTier,
            metrics = listOf(
                QuantityMetricItem("Cameras", "${qty.cameraCount}"),
                QuantityMetricItem("Cable Run", "${qty.cableRollsOrMeters.toInt()} m"),
                QuantityMetricItem("Fence Poles", "${qty.fencePolesCount.toInt()}"),
                QuantityMetricItem("HT Wire", "${qty.fenceHtWireRolls.toInt()} roll")
            ),
            engineeringTip = "Run segregated ELV PVC conduits, copper-earth fence lightning arrestors <5 Ohm & confirm 30-day HDD recording bitrate.",
            artisanTip = "Site checklist: ${qty.cameraCount} camera(s), ${qty.cableRollsOrMeters.toInt()}m cable, ${qty.fencePolesCount.toInt()} fence poles."
        )
        }
    }
}
