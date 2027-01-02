// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.domain.calculator

import com.example.domain.calculator.QuotationCalculator.applyPhaseFilter
import com.example.domain.calculator.QuotationCalculator.buildStages
import com.example.domain.calculator.QuotationCalculator.flexibleLaborLine
import com.example.domain.calculator.QuotationCalculator.fmt
import com.example.domain.calculator.QuotationCalculator.phaseSuffix
import com.example.domain.calculator.QuotationCalculator.rate
import com.example.domain.calculator.QuotationCalculator.tierSpec
import com.example.domain.model.*
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.round

/**
 * Dedicated Nigerian stage-by-stage BOQ calculators for the 8 extended construction,
 * finishing, MEP/water & equipment rental verticals. Delegated by [QuotationCalculator].
 */
internal object ExtendedTradeCalculators {

    // -------------------------------------------------------------------------
    // 1. EXCAVATION, FOUNDATION & CONCRETE CASTING
    // -------------------------------------------------------------------------
    fun calculateExcavationConcrete(
        config: ExcavationConcreteConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int,
        customLaborFee: Double?,
        logisticsFee: Double,
        practitionerTier: PractitionerTier,
        rateBatchSpecs: Map<String, Pair<Double, Double>>
    ): CalculatedQuoteDraft {
        val qty = MaterialQuantityEstimator.estimateExcavationConcreteQuantities(config)
        val totalConcrVol = (qty.footingConcreteCuM + qty.slabConcreteCuM).coerceAtLeast(1.0)
        val castLaborRate = rate(rates, "excav_cast_labor_cum")

        val rawStages = buildStages(
            startDateEpoch = startDateEpoch,
            specs = listOf(
                Triple("Site Clearing, Profile Pegs & Setting Out", max(1, ceil(qty.clearingAreaSqM / 180.0).toInt()), 15),
                Triple("Foundation Trench Excavation & Bottom Ramming", max(2, ceil(qty.excavationVolumeCuM / 12.0).toInt()), 25),
                Triple("1:3:6 Blinding & Foundation Footing Concrete Pour", max(1, ceil(qty.footingConcreteCuM / 6.0).toInt()), 25),
                Triple("Hardcore, DPM Polythene & Structural Slab Pour", max(2, ceil(qty.slabConcreteCuM / 8.0).toInt()), 35)
            )
        )
        val s1 = rawStages[0]
        val s2 = rawStages[1]
        val s3 = rawStages[2]
        val s4 = rawStages[3]

        val rawItems = mutableListOf<LineItemDraft>()

        if (qty.clearingAreaSqM > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Setting-Out Timber Pegs, Profile Boards & Mason Lines",
                    specification = "3-4-5 corner triangulation & benchmark datum (${fmt(qty.clearingAreaSqM)}m² site)",
                    quantity = 1.0,
                    unit = "lot",
                    unitPrice = rate(rates, "setting_out_pegs_lot"),
                    stageOrder = s1.stageOrder,
                    stageName = s1.stageName
                )
            )
            rawItems.add(
                flexibleLaborLine(
                    name = "Workmanship: Bush Clearing, Topsoil Strip & Setting Out",
                    specification = tierSpec(
                        practitionerTier,
                        "Clears grass/debris & pegs trench corners squarely",
                        "Strips 150mm organic topsoil & verifies 3-4-5 diagonals",
                        "BS 8004 topsoil stripping, datum TBM & profile board survey"
                    ),
                    rawUnits = qty.clearingAreaSqM,
                    singularUnit = "m²",
                    pluralUnit = "m²",
                    defaultUnitRate = rate(rates, "excav_clear_sqm"),
                    rule = LaborRateRule(),
                    rateKey = "excav_clear_sqm",
                    rateBatchSpecs = rateBatchSpecs,
                    stageOrder = s1.stageOrder,
                    stageName = s1.stageName
                )
            )
        }

        if (qty.excavationVolumeCuM > 0.0) {
            rawItems.add(
                flexibleLaborLine(
                    name = "Workmanship: Foundation Trench Digging & Leveling",
                    specification = "${fmt(qty.trenchCenterLineMeters)}m centerline (${fmt(config.trenchWidthMeters)}m × ${fmt(config.trenchDepthMeters)}m) • ${fmt(qty.excavationVolumeCuM)}m³",
                    rawUnits = qty.excavationVolumeCuM,
                    singularUnit = "m³",
                    pluralUnit = "m³",
                    defaultUnitRate = rate(rates, "excav_trench_cum"),
                    rule = LaborRateRule(),
                    rateKey = "excav_trench_cum",
                    rateBatchSpecs = rateBatchSpecs,
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
        }

        if (qty.footingConcreteCuM > 0.0) {
            val fCement = ceil(qty.footingConcreteCuM * ExcavationConcreteMix.C15_1_3_6.cementPerCumBags)
            val fSand = ceil(qty.footingConcreteCuM * ExcavationConcreteMix.C15_1_3_6.sandRatioFactor * 1.55).coerceAtLeast(1.0)
            val fGranite = ceil(qty.footingConcreteCuM * ExcavationConcreteMix.C15_1_3_6.graniteRatioFactor * 1.45).coerceAtLeast(1.0)
            rawItems.addAll(
                listOf(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Footing & Blinding Portland Cement (50kg)",
                        specification = "1:3:6 Grade C15 concrete base (${fmt(qty.footingConcreteCuM)}m³)",
                        quantity = fCement,
                        unit = "bags",
                        unitPrice = rate(rates, "cement_bag_50kg"),
                        stageOrder = s3.stageOrder,
                        stageName = s3.stageName
                    ),
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Footing Washed Sharp River Sand",
                        specification = "Clean silt-free sand for footing concrete",
                        quantity = fSand,
                        unit = "tonnes",
                        unitPrice = rate(rates, "sharp_sand_tonne"),
                        stageOrder = s3.stageOrder,
                        stageName = s3.stageName
                    ),
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Footing Crushed Granite 3/4\"",
                        specification = "Coarse crushed granite aggregate",
                        quantity = fGranite,
                        unit = "tonnes",
                        unitPrice = rate(rates, "granite_tonne"),
                        stageOrder = s3.stageOrder,
                        stageName = s3.stageName
                    ),
                    flexibleLaborLine(
                        name = "Workmanship: Blinding & Footing Concrete Pouring",
                        specification = "Batching, placing & ramming ${fmt(qty.footingConcreteCuM)}m³ footing",
                        rawUnits = qty.footingConcreteCuM,
                        singularUnit = "m³",
                        pluralUnit = "m³",
                        defaultUnitRate = castLaborRate,
                        rule = config.laborRateRule,
                        rateKey = "excav_cast_labor_cum",
                        rateBatchSpecs = rateBatchSpecs,
                        stageOrder = s3.stageOrder,
                        stageName = s3.stageName,
                        stageShare = if (qty.slabConcreteCuM > 0.0) 0.40 else 1.0
                    )
                )
            )
        }

        if (qty.slabConcreteCuM > 0.0) {
            if (qty.hardcoreGraniteTonnes > 0.0) {
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Oversite Hardcore / Boulders Base",
                        specification = "150mm compacted capillary break sub-base",
                        quantity = qty.hardcoreGraniteTonnes,
                        unit = "tonnes",
                        unitPrice = rate(rates, "excav_hardcore_tonne"),
                        stageOrder = s4.stageOrder,
                        stageName = s4.stageName
                    )
                )
            }
            if (qty.dpmNylonRolls > 0.0) {
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Heavy-Duty 1000-Gauge DPM Polythene Nylon (Roll)",
                        specification = "Anti-rising-damp vapor barrier beneath oversite slab",
                        quantity = qty.dpmNylonRolls,
                        unit = "rolls",
                        unitPrice = rate(rates, "excav_dpm_nylon_roll"),
                        stageOrder = s4.stageOrder,
                        stageName = s4.stageName
                    )
                )
            }
            val sCement = ceil(qty.slabConcreteCuM * config.concreteMix.cementPerCumBags)
            val sSand = ceil(qty.slabConcreteCuM * config.concreteMix.sandRatioFactor * 1.55).coerceAtLeast(1.0)
            val sGranite = ceil(qty.slabConcreteCuM * config.concreteMix.graniteRatioFactor * 1.45).coerceAtLeast(1.0)
            rawItems.addAll(
                listOf(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Slab / Decking Portland Cement (50kg)",
                        specification = "${config.concreteMix.label} (${fmt(qty.slabConcreteCuM)}m³ @ ${config.slabThicknessMm.toInt()}mm)",
                        quantity = sCement,
                        unit = "bags",
                        unitPrice = rate(rates, "cement_bag_50kg"),
                        stageOrder = s4.stageOrder,
                        stageName = s4.stageName
                    ),
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Slab Sharp River Sand",
                        specification = "Washed river sand batched by volume box",
                        quantity = sSand,
                        unit = "tonnes",
                        unitPrice = rate(rates, "sharp_sand_tonne"),
                        stageOrder = s4.stageOrder,
                        stageName = s4.stageName
                    ),
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Slab Crushed Granite 3/4\"",
                        specification = "19mm structural granite chippings",
                        quantity = sGranite,
                        unit = "tonnes",
                        unitPrice = rate(rates, "granite_tonne"),
                        stageOrder = s4.stageOrder,
                        stageName = s4.stageName
                    )
                )
            )
            if (qty.plantHireDays > 0) {
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Concrete Drum Mixer & Poker Vibrator Site Hire",
                        specification = "Mechanical batching & internal concrete compaction",
                        quantity = qty.plantHireDays.toDouble(),
                        unit = "days",
                        unitPrice = rate(rates, "excav_plant_day"),
                        stageOrder = s4.stageOrder,
                        stageName = s4.stageName
                    )
                )
            }
            rawItems.add(
                flexibleLaborLine(
                    name = "Workmanship: Slab Concrete Batching, Pouring & Trowel Cure",
                    specification = tierSpec(
                        practitionerTier,
                        "Casts ${fmt(qty.slabConcreteCuM)}m³ slab flat & wets down for curing",
                        "Checks slab gauge screed levels, vibrates honeycombs out & ponds 7 days",
                        "BS EN 206 w/c <=0.50 slump check, poker compaction & 14-day curing regime"
                    ),
                    rawUnits = qty.slabConcreteCuM,
                    singularUnit = "m³",
                    pluralUnit = "m³",
                    defaultUnitRate = castLaborRate,
                    rule = config.laborRateRule,
                    rateKey = "excav_cast_labor_cum",
                    rateBatchSpecs = rateBatchSpecs,
                    stageOrder = s4.stageOrder,
                    stageName = s4.stageName,
                    stageShare = if (qty.footingConcreteCuM > 0.0) 0.60 else 1.0
                )
            )
        }

        val (filteredStages, finalItems) = applyPhaseFilter(
            startDateEpoch = startDateEpoch,
            rawStages = rawStages,
            stagePhases = listOf(
                ExcavationPhase.SITE_CLEARING_SETTING_OUT,
                ExcavationPhase.TRENCH_EXCAVATION,
                ExcavationPhase.BLINDING_FOOTING_CAST,
                ExcavationPhase.OVERSITE_SLAB_DECKING
            ),
            rawItems = rawItems,
            selectedPhases = config.customPhases,
            customLaborFee = customLaborFee
        )
        val totalLabor = finalItems.filter { it.category == LineItemCategory.LABOR }.sumOf { it.totalPrice }
        val phaseNote = phaseSuffix(config.customPhases) { it.label }

        return CalculatedQuoteDraft(
            tradeType = TradeType.EXCAVATION_CONCRETE,
            executionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            scopeSummary = "${config.scope.label} • ${config.concreteMix.label}$phaseNote",
            dimensionSummary = "Clear ${fmt(qty.clearingAreaSqM)}m² • Trench ${fmt(qty.excavationVolumeCuM)}m³ • Total Concrete ${fmt(totalConcrVol)}m³ (${qty.cementBags50Kg.toInt()} bags)",
            lineItems = finalItems,
            stages = filteredStages,
            workerCount = workerCount,
            laborFee = totalLabor,
            logisticsFee = logisticsFee
        )
    }

    // -------------------------------------------------------------------------
    // 2. PLASTERING & WALL RENDERING
    // -------------------------------------------------------------------------
    fun calculatePlastering(
        config: PlasteringConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int,
        customLaborFee: Double?,
        logisticsFee: Double,
        practitionerTier: PractitionerTier,
        rateBatchSpecs: Map<String, Pair<Double, Double>>
    ): CalculatedQuoteDraft {
        val qty = MaterialQuantityEstimator.estimatePlasteringQuantities(config)
        val area = qty.netPlasterAreaSqM.coerceAtLeast(10.0)
        val baseSqmRate = rate(rates, "plaster_render_labor_sqm") *
            if (config.scope == PlasteringScope.EXTERNAL_TYROLEAN_FACADE) 1.25 else 1.0

        val rawStages = buildStages(
            startDateEpoch = startDateEpoch,
            specs = listOf(
                Triple("Wall Hacking, Wetting, Corner Beads & Plumb Dots", max(1, ceil(area / 120.0).toInt()), 20),
                Triple("Base Sand-Cement Dubbing & Straightedge Rule Coat", max(2, ceil(area / 55.0).toInt()), 50),
                Triple("Smooth Sponge Float / Tyrolean Facade Finish", max(1, ceil(area / 75.0).toInt()), 30)
            )
        )
        val s1 = rawStages[0]
        val s2 = rawStages[1]
        val s3 = rawStages[2]
        val rawItems = mutableListOf<LineItemDraft>()

        if (qty.cornerBeads3mCount > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Galvanized Wall Corner Beads & Stop Strips (3.0m)",
                    specification = "Laser-plumbed reveal & pillar sharp arris protection",
                    quantity = qty.cornerBeads3mCount,
                    unit = "lengths",
                    unitPrice = rate(rates, "plaster_bead_3m"),
                    stageOrder = s1.stageOrder,
                    stageName = s1.stageName
                )
            )
        }
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: Surface Prep, Wall Wetting & Plumb Screed Dots",
                specification = "Chisel mortar snots, pre-wet blocks & set plumb gauge dots",
                rawUnits = area,
                singularUnit = "m²",
                pluralUnit = "m²",
                defaultUnitRate = round(baseSqmRate * 0.20),
                rule = config.laborRateRule,
                rateKey = "plaster_render_labor_sqm",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s1.stageOrder,
                stageName = s1.stageName,
                stageShare = 0.20
            )
        )

        rawItems.addAll(
            listOf(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Portland Cement 50kg (Grade 42.5)",
                    specification = "${config.mixGrade.label} @ ${config.thickness.label} (${fmt(area)}m² net)",
                    quantity = qty.cementBags50Kg,
                    unit = "bags",
                    unitPrice = rate(rates, "cement_bag_50kg"),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                ),
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Screened Fine Plaster Sand",
                    specification = "Sieved fine river sand for crack-free smooth finish",
                    quantity = qty.smoothPlasterSandTonnes,
                    unit = "tonnes",
                    unitPrice = rate(rates, "plaster_sand_tonne"),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                ),
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Washed Sharp River Sand (Base Grip Blend)",
                    specification = "Blended 30% for strength & reduced shrinkage crazing",
                    quantity = qty.sharpSandTonnes,
                    unit = "tonnes",
                    unitPrice = rate(rates, "sharp_sand_tonne"),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
        )
        if (qty.waterproofKegs5L > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Integral Damp-Proof Render Additive (5L)",
                    specification = "Added to external/wet-zone mortar against rising damp",
                    quantity = qty.waterproofKegs5L,
                    unit = "kegs (5L)",
                    unitPrice = rate(rates, "plaster_waterproof_5l"),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
        }
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: Sand-Cement Render Coating & Straightedge Rule",
                specification = "Plumb ruling across ${fmt(area)}m² wall faces",
                rawUnits = area,
                singularUnit = "m²",
                pluralUnit = "m²",
                defaultUnitRate = round(baseSqmRate * 0.50),
                rule = config.laborRateRule,
                rateKey = "plaster_render_labor_sqm",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s2.stageOrder,
                stageName = s2.stageName,
                stageShare = 0.50
            )
        )

        if (qty.tyroleanBags > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Textured Tyrolean Exterior Coat (25kg Bag)",
                    specification = "Machine/hand-sprayed durable facade texture",
                    quantity = qty.tyroleanBags,
                    unit = "bags",
                    unitPrice = rate(rates, "plaster_tyrolean_bag"),
                    stageOrder = s3.stageOrder,
                    stageName = s3.stageName
                )
            )
        }
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: Sponge Float Dressing & Reveal Squaring",
                specification = tierSpec(
                    practitionerTier,
                    "Floats walls smooth & squares window/door reveals",
                    "Checks 2.0m straightedge flatness <=3mm & squares reveals",
                    "BS EN 13914 tolerance <=3mm over 2m straightedge + 7-day mist cure"
                ),
                rawUnits = area,
                singularUnit = "m²",
                pluralUnit = "m²",
                defaultUnitRate = round(baseSqmRate * 0.30),
                rule = config.laborRateRule,
                rateKey = "plaster_render_labor_sqm",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s3.stageOrder,
                stageName = s3.stageName,
                stageShare = 0.30
            )
        )

        val (filteredStages, finalItems) = applyPhaseFilter(
            startDateEpoch = startDateEpoch,
            rawStages = rawStages,
            stagePhases = listOf(
                PlasteringPhase.SURFACE_PREP_BULLSEYE,
                PlasteringPhase.SCRATCH_BASE_COAT,
                PlasteringPhase.FINAL_SMOOTH_RENDER
            ),
            rawItems = rawItems,
            selectedPhases = config.customPhases,
            customLaborFee = customLaborFee
        )
        val totalLabor = finalItems.filter { it.category == LineItemCategory.LABOR }.sumOf { it.totalPrice }
        val phaseNote = phaseSuffix(config.customPhases) { it.label }

        return CalculatedQuoteDraft(
            tradeType = TradeType.PLASTERING,
            executionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            scopeSummary = "${config.scope.label} • ${config.thickness.label}$phaseNote",
            dimensionSummary = "Gross ${fmt(qty.grossWallAreaSqM)}m² • Net Render ${fmt(area)}m² (less ${config.deductOpeningsPercent.toInt()}% openings)",
            lineItems = finalItems,
            stages = filteredStages,
            workerCount = workerCount,
            laborFee = totalLabor,
            logisticsFee = logisticsFee
        )
    }

    // -------------------------------------------------------------------------
    // 3. FURNITURE & KITCHEN CABINETRY (JOINERY)
    // -------------------------------------------------------------------------
    fun calculateCabinetryJoinery(
        config: CabinetryJoineryConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int,
        customLaborFee: Double?,
        logisticsFee: Double,
        practitionerTier: PractitionerTier,
        rateBatchSpecs: Map<String, Pair<Double, Double>>
    ): CalculatedQuoteDraft {
        val qty = MaterialQuantityEstimator.estimateCabinetryJoineryQuantities(config)
        val workUnits = max(qty.boardSheets4x8, qty.doorSlabsCount.toDouble()).coerceAtLeast(2.0)
        val baseLaborPerUnit = rate(rates, "cab_labor_per_unit")

        val rawStages = buildStages(
            startDateEpoch = startDateEpoch,
            specs = listOf(
                Triple("Site Laser Check, Board Cutting & Carcass Assembly", max(2, ceil(workUnits / 6.0).toInt()), 35),
                Triple("PVC Edge Banding, Soft-Close Hinges & Drawer Slides", max(1, ceil(workUnits / 8.0).toInt()), 30),
                Triple("Wall Anchoring, Door Leveling & Countertop Fit", max(2, ceil(workUnits / 7.0).toInt()), 35)
            )
        )
        val s1 = rawStages[0]
        val s2 = rawStages[1]
        val s3 = rawStages[2]
        val rawItems = mutableListOf<LineItemDraft>()

        if (qty.boardSheets4x8 > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "${config.boardGrade.label} (4ft×8ft Sheet)",
                    specification = "${config.scope.label} • ${qty.unitCount} unit(s) @ ${fmt(qty.linearRunMeters)}m",
                    quantity = qty.boardSheets4x8,
                    unit = "sheets",
                    unitPrice = rate(rates, config.boardGrade.rateKey),
                    stageOrder = s1.stageOrder,
                    stageName = s1.stageName
                )
            )
        }
        if (qty.doorSlabsCount > 0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Seasoned Solid Hardwood Door Slab, Frame & Architrave",
                    specification = "Kiln-dried Iroko/Mahogany panel door assembly",
                    quantity = qty.doorSlabsCount.toDouble(),
                    unit = "doors",
                    unitPrice = rate(rates, "cab_hardwood_door_slab"),
                    stageOrder = s1.stageOrder,
                    stageName = s1.stageName
                )
            )
        }
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: Precision Cutting & Carcass Joinery",
                specification = "Plumb carcass framing & groove rebating",
                rawUnits = workUnits,
                singularUnit = "sheet",
                pluralUnit = "sheets",
                defaultUnitRate = round(baseLaborPerUnit * 0.35),
                rule = config.laborRateRule,
                rateKey = "cab_labor_per_unit",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s1.stageOrder,
                stageName = s1.stageName,
                stageShare = 0.35
            )
        )

        if (qty.edgeTapeRolls > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "2mm Color-Matched PVC Edge Tape & Contact Adhesive",
                    specification = "Moisture-seals raw MDF/HDF edges against kitchen steam",
                    quantity = qty.edgeTapeRolls,
                    unit = "rolls",
                    unitPrice = rate(rates, "cab_edge_tape_roll"),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
        }
        if (qty.softCloseHardwareSets > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Soft-Close Hinges, Telescopic Drawer Runners & Handles",
                    specification = "Hydraulic concealed hinges, locks & brushed handles",
                    quantity = qty.softCloseHardwareSets,
                    unit = "sets",
                    unitPrice = rate(rates, "cab_hinge_slide_set"),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
        }
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: Edge Banding, Hardware Boring & Drawer Build",
                specification = "35mm hinge cup boring, edge trimming & slide alignment",
                rawUnits = workUnits,
                singularUnit = "sheet",
                pluralUnit = "sheets",
                defaultUnitRate = round(baseLaborPerUnit * 0.30),
                rule = config.laborRateRule,
                rateKey = "cab_labor_per_unit",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s2.stageOrder,
                stageName = s2.stageName,
                stageShare = 0.30
            )
        )

        if (qty.quartzCountertopMeters > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "20mm Engineered Quartz Kitchen Countertop + Sink Cutout",
                    specification = "Polished bullnose edge & backsplash upstand (${fmt(qty.quartzCountertopMeters)}m)",
                    quantity = qty.quartzCountertopMeters,
                    unit = "meters",
                    unitPrice = rate(rates, "cab_quartz_top_m"),
                    stageOrder = s3.stageOrder,
                    stageName = s3.stageName
                )
            )
        }
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: Site Wall Anchoring, Alignment & Handover",
                specification = tierSpec(
                    practitionerTier,
                    "Anchors cabinets level, aligns doors & fits handles cleanly",
                    "Laser-levels upper carcasses, seals wet joints & tunes soft-close gaps",
                    "Spirit-plumbed anchor bolts, <=2mm uniform door shadow-gaps & silicone seal"
                ),
                rawUnits = workUnits,
                singularUnit = "sheet",
                pluralUnit = "sheets",
                defaultUnitRate = round(baseLaborPerUnit * 0.35),
                rule = config.laborRateRule,
                rateKey = "cab_labor_per_unit",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s3.stageOrder,
                stageName = s3.stageName,
                stageShare = 0.35
            )
        )

        val (filteredStages, finalItems) = applyPhaseFilter(
            startDateEpoch = startDateEpoch,
            rawStages = rawStages,
            stagePhases = listOf(
                CabinetryPhase.CARCASS_BOARD_CUTTING,
                CabinetryPhase.EDGE_TAPING_HARDWARE,
                CabinetryPhase.SITE_FITTING_COUNTERTOP
            ),
            rawItems = rawItems,
            selectedPhases = config.customPhases,
            customLaborFee = customLaborFee
        )
        val totalLabor = finalItems.filter { it.category == LineItemCategory.LABOR }.sumOf { it.totalPrice }
        val phaseNote = phaseSuffix(config.customPhases) { it.label }

        return CalculatedQuoteDraft(
            tradeType = TradeType.CABINETRY_JOINERY,
            executionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            scopeSummary = "${config.scope.label} • ${config.boardGrade.label}$phaseNote",
            dimensionSummary = "${qty.unitCount} unit(s) • ${fmt(qty.linearRunMeters)}m run • ${qty.boardSheets4x8.toInt()} boards / ${qty.doorSlabsCount} doors",
            lineItems = finalItems,
            stages = filteredStages,
            workerCount = workerCount,
            laborFee = totalLabor,
            logisticsFee = logisticsFee
        )
    }

    // -------------------------------------------------------------------------
    // 4. GLASS & SHOWER CUBICLES / FRAMELESS WORKS
    // -------------------------------------------------------------------------
    fun calculateGlassCubicles(
        config: GlassCubiclesConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int,
        customLaborFee: Double?,
        logisticsFee: Double,
        practitionerTier: PractitionerTier,
        rateBatchSpecs: Map<String, Pair<Double, Double>>
    ): CalculatedQuoteDraft {
        val qty = MaterialQuantityEstimator.estimateGlassCubiclesQuantities(config)
        val area = qty.orderGlassAreaSqM.coerceAtLeast(2.0)
        val hwMult = config.hardwareFinish.priceMultiplier
        val baseSqmLabor = rate(rates, "glass_labor_per_sqm")

        val rawStages = buildStages(
            startDateEpoch = startDateEpoch,
            specs = listOf(
                Triple("Site Laser Template & Factory Glass Tempering Order", 2, 25),
                Triple("Tempered Glass Delivery, U-Channel & Spigot Setting", 2, 45),
                Triple("SS304 Hinge / Handrail Fitting & Silicone Waterproofing", 1, 30)
            )
        )
        val s1 = rawStages[0]
        val s2 = rawStages[1]
        val s3 = rawStages[2]
        val rawItems = mutableListOf<LineItemDraft>()

        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: Site Laser Plumb Template & Cut-Out Detail",
                specification = "Checks tile plumb/drain slope before irreversible glass tempering",
                rawUnits = area,
                singularUnit = "m²",
                pluralUnit = "m²",
                defaultUnitRate = round(baseSqmLabor * 0.25),
                rule = config.laborRateRule,
                rateKey = "glass_labor_per_sqm",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s1.stageOrder,
                stageName = s1.stageName,
                stageShare = 0.25
            )
        )

        rawItems.add(
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = config.glassSpec.label,
                specification = "${config.scope.label} • Polished C-edge w/ CNC hinge/spigot holes (${fmt(area)}m²)",
                quantity = area,
                unit = "m²",
                unitPrice = rate(rates, config.glassSpec.rateKey) *
                    if (config.glassSpec == TemperedGlassSpec.TEMPERED_12MM_TINTED) 1.12 else 1.0,
                stageOrder = s2.stageOrder,
                stageName = s2.stageName
            )
        )
        if (qty.uChannelLengths3m > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Heavy Frameless Aluminum U-Channel Track (3.0m)",
                    specification = "${config.hardwareFinish.label} floor & wall glazing channel",
                    quantity = qty.uChannelLengths3m,
                    unit = "lengths",
                    unitPrice = round(rate(rates, "glass_u_channel_3m") * hwMult),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
        }
        if (qty.spigotOrPatchUnits > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "SS304 Heavy Glass Spigots / Spider & Patch Clamps",
                    specification = "${config.hardwareFinish.label} core-drilled anchor hardware",
                    quantity = qty.spigotOrPatchUnits,
                    unit = "pcs",
                    unitPrice = round(rate(rates, "glass_spigot_patch_unit") * hwMult),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
        }
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: Channel Anchoring & Tempered Panel Mounting",
                specification = "Careful two-man suction-cup glass hoisting & plumb shimming",
                rawUnits = area,
                singularUnit = "m²",
                pluralUnit = "m²",
                defaultUnitRate = round(baseSqmLabor * 0.45),
                rule = config.laborRateRule,
                rateKey = "glass_labor_per_sqm",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s2.stageOrder,
                stageName = s2.stageName,
                stageShare = 0.45
            )
        )

        if (qty.showerHingeSets > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "SS304 Shower Door Hinges, Pull Handle & Magnetic Seal",
                    specification = "${config.hardwareFinish.label} self-closing heavy-duty hinge set",
                    quantity = qty.showerHingeSets,
                    unit = "sets",
                    unitPrice = round(rate(rates, "glass_hinge_kit") * hwMult),
                    stageOrder = s3.stageOrder,
                    stageName = s3.stageName
                )
            )
        }
        if (qty.handrailLengths3m > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "SS304 Slotted Top Handrail Tube & End Caps (3.0m)",
                    specification = "${config.hardwareFinish.label} continuous balustrade tie rail",
                    quantity = qty.handrailLengths3m,
                    unit = "lengths",
                    unitPrice = round(rate(rates, "glass_handrail_3m") * hwMult),
                    stageOrder = s3.stageOrder,
                    stageName = s3.stageName
                )
            )
        }
        rawItems.add(
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = "Anti-Fungal Clear Silicone, PVC Sweep Seals & Shims",
                specification = "Watertight shower/balustrade perimeter joint seal",
                quantity = qty.siliconeAndSealSets,
                unit = "sets",
                unitPrice = rate(rates, "glass_seal_kit"),
                stageOrder = s3.stageOrder,
                stageName = s3.stageName
            )
        )
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: Hinges, Silicone Waterproofing & Leak Test",
                specification = tierSpec(
                    practitionerTier,
                    "Adjusts door swing, applies clear silicone & wipes glass clean",
                    "Aligns 3mm door sweep clearance & tests shower spray seal",
                    "BS 6262 safety glass compliance, torque-checked SS304 spigots & flood test"
                ),
                rawUnits = area,
                singularUnit = "m²",
                pluralUnit = "m²",
                defaultUnitRate = round(baseSqmLabor * 0.30),
                rule = config.laborRateRule,
                rateKey = "glass_labor_per_sqm",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s3.stageOrder,
                stageName = s3.stageName,
                stageShare = 0.30
            )
        )

        val (filteredStages, finalItems) = applyPhaseFilter(
            startDateEpoch = startDateEpoch,
            rawStages = rawStages,
            stagePhases = listOf(
                GlassCubiclesPhase.SITE_LASER_TEMPLATE,
                GlassCubiclesPhase.TEMPERED_GLASS_SUPPLY,
                GlassCubiclesPhase.SPIGOTS_HARDWARE_SEAL
            ),
            rawItems = rawItems,
            selectedPhases = config.customPhases,
            customLaborFee = customLaborFee
        )
        val totalLabor = finalItems.filter { it.category == LineItemCategory.LABOR }.sumOf { it.totalPrice }
        val phaseNote = phaseSuffix(config.customPhases) { it.label }

        return CalculatedQuoteDraft(
            tradeType = TradeType.GLASS_CUBICLES,
            executionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            scopeSummary = "${config.scope.label} • ${config.glassSpec.label}$phaseNote",
            dimensionSummary = "Net ${fmt(qty.netGlassAreaSqM)}m² • Tempered Order ${fmt(area)}m² • ${config.hardwareFinish.label}",
            lineItems = finalItems,
            stages = filteredStages,
            workerCount = workerCount,
            laborFee = totalLabor,
            logisticsFee = logisticsFee
        )
    }

    // -------------------------------------------------------------------------
    // 5. SMART HOME & ACCESS CONTROL
    // -------------------------------------------------------------------------
    fun calculateSmartAccess(
        config: SmartAccessConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int,
        customLaborFee: Double?,
        logisticsFee: Double,
        practitionerTier: PractitionerTier,
        rateBatchSpecs: Map<String, Pair<Double, Double>>
    ): CalculatedQuoteDraft {
        val qty = MaterialQuantityEstimator.estimateSmartAccessQuantities(config)
        val gradeMult = config.systemGrade.priceMultiplier
        val pts = qty.totalDevicePoints.toDouble()
        val basePtLabor = rate(rates, "smart_labor_per_point")

        val rawStages = buildStages(
            startDateEpoch = startDateEpoch,
            specs = listOf(
                Triple("Conduit Prep, Fence Poles & HT Wire Tensioning", 2, 30),
                Triple("Energizer, Gate Motor, Smart Locks & Switches", 2, 45),
                Triple("WiFi App Pairing, Safety Photocell & Earth Test", 1, 25)
            )
        )
        val s1 = rawStages[0]
        val s2 = rawStages[1]
        val s3 = rawStages[2]
        val rawItems = mutableListOf<LineItemDraft>()

        if (qty.fencePolesCount > 0.0) {
            rawItems.addAll(
                listOf(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Insulated Galvanized / Powder-Coated Fence Poles",
                        specification = "6-line/8-line wall coping poles along ${fmt(config.fencePerimeterMeters)}m perimeter",
                        quantity = qty.fencePolesCount,
                        unit = "poles",
                        unitPrice = rate(rates, "sec_fence_pole_unit"),
                        stageOrder = s1.stageOrder,
                        stageName = s1.stageName
                    ),
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "High-Tensile Electric Fence Wire & Tension Springs (100m)",
                        specification = "Anti-cut stainless/galvanized security lines",
                        quantity = qty.fenceHtWireRolls,
                        unit = "rolls",
                        unitPrice = rate(rates, "sec_fence_ht_wire_roll"),
                        stageOrder = s1.stageOrder,
                        stageName = s1.stageName
                    )
                )
            )
        } else {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "ELV Conduit, Armored Gate Control Cable & Deep Backboxes",
                    specification = "Concealed low-voltage & neutral-ready switch runs",
                    quantity = (pts * 4.0).coerceAtLeast(15.0),
                    unit = "meters",
                    unitPrice = rate(rates, "sec_cable_m"),
                    stageOrder = s1.stageOrder,
                    stageName = s1.stageName
                )
            )
        }
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: Perimeter Pole Drilling & Access Cabling",
                specification = "Plumb pole alignment, wire tensioning & control conduits",
                rawUnits = pts,
                singularUnit = "point",
                pluralUnit = "points",
                defaultUnitRate = round(basePtLabor * 0.30),
                rule = config.laborRateRule,
                rateKey = "smart_labor_per_point",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s1.stageOrder,
                stageName = s1.stageName,
                stageShare = 0.30
            )
        )

        if (qty.fenceEnergizerSets > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Dual-Zone Fence Energizer, 12V Battery & Siren Kit",
                    specification = "${config.systemGrade.label} • Tamper alarm + remote fob",
                    quantity = qty.fenceEnergizerSets,
                    unit = "set",
                    unitPrice = round(rate(rates, "sec_fence_energizer_set") * gradeMult),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
        }
        if (qty.gateMotorUnits > 0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Automated Gate Motor Kit + Steel Gear Rack + Photocells",
                    specification = "${config.systemGrade.label} • Backup battery & 4 remotes",
                    quantity = qty.gateMotorUnits.toDouble(),
                    unit = "kits",
                    unitPrice = round(rate(rates, "smart_gate_motor_kit") * gradeMult),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
        }
        if (qty.smartLockUnits > 0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "WiFi Fingerprint / PIN / NFC Smart Mortise Door Lock",
                    specification = "${config.systemGrade.label} • App passcodes & mechanical override key",
                    quantity = qty.smartLockUnits.toDouble(),
                    unit = "locks",
                    unitPrice = round(rate(rates, "smart_biometric_lock_unit") * gradeMult),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
        }
        if (qty.smartSwitchUnits > 0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Tempered-Glass WiFi Smart Touch Wall Switch",
                    specification = "Voice/App remote lighting & AC scene automation",
                    quantity = qty.smartSwitchUnits.toDouble(),
                    unit = "switches",
                    unitPrice = round(rate(rates, "smart_wifi_switch_unit") * gradeMult),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
        }
        if (qty.videoIntercomUnits > 0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "HD Video Doorbell & WiFi Gate Intercom Kit",
                    specification = "Two-way visitor audio & remote gate unlock trigger",
                    quantity = qty.videoIntercomUnits.toDouble(),
                    unit = "kits",
                    unitPrice = round(rate(rates, "smart_video_bell_kit") * gradeMult),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
        }
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: Gate Motor, Energizer & Smart Hardware Fit",
                specification = "Welding motor baseplate, mortise lock milling & wiring",
                rawUnits = pts,
                singularUnit = "point",
                pluralUnit = "points",
                defaultUnitRate = round(basePtLabor * 0.45),
                rule = config.laborRateRule,
                rateKey = "smart_labor_per_point",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s2.stageOrder,
                stageName = s2.stageName,
                stageShare = 0.45
            )
        )

        if (qty.surgeAndHubSets > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Smart Automation Gateway Hub & Lightning Earth Arrestor Kit",
                    specification = "Zigbee/WiFi bridge + independent copper fence earth spike",
                    quantity = qty.surgeAndHubSets,
                    unit = "kit",
                    unitPrice = rate(rates, "smart_hub_surge_kit"),
                    stageOrder = s3.stageOrder,
                    stageName = s3.stageName
                )
            )
        }
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: App Control Pairing, Safety Beam & Handover",
                specification = tierSpec(
                    practitionerTier,
                    "Pairs phones, enrolls fingerprints & tests fence siren",
                    "Verifies gate auto-reverse obstacle sensor & independent earth pit",
                    "IEC 60335-2-76 warning signage, <5 Ohm fence earth & mesh failover test"
                ),
                rawUnits = pts,
                singularUnit = "point",
                pluralUnit = "points",
                defaultUnitRate = round(basePtLabor * 0.25),
                rule = config.laborRateRule,
                rateKey = "smart_labor_per_point",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s3.stageOrder,
                stageName = s3.stageName,
                stageShare = 0.25
            )
        )

        val (filteredStages, finalItems) = applyPhaseFilter(
            startDateEpoch = startDateEpoch,
            rawStages = rawStages,
            stagePhases = listOf(
                SmartAccessPhase.CABLING_PERIMETER_PREP,
                SmartAccessPhase.HARDWARE_ENERGIZER_MOTOR,
                SmartAccessPhase.APP_BIOMETRIC_COMMISSION
            ),
            rawItems = rawItems,
            selectedPhases = config.customPhases,
            customLaborFee = customLaborFee
        )
        val totalLabor = finalItems.filter { it.category == LineItemCategory.LABOR }.sumOf { it.totalPrice }
        val phaseNote = phaseSuffix(config.customPhases) { it.label }

        return CalculatedQuoteDraft(
            tradeType = TradeType.SMART_ACCESS,
            executionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            scopeSummary = "${config.scope.label} • ${config.systemGrade.label}$phaseNote",
            dimensionSummary = "${qty.totalDevicePoints} device/zone points (${qty.gateMotorUnits} gate • ${qty.smartLockUnits} locks • ${qty.smartSwitchUnits} switches)",
            lineItems = finalItems,
            stages = filteredStages,
            workerCount = workerCount,
            laborFee = totalLabor,
            logisticsFee = logisticsFee
        )
    }

    // -------------------------------------------------------------------------
    // 6. BOREHOLE DRILLING & WATER TREATMENT
    // -------------------------------------------------------------------------
    fun calculateBoreholeWater(
        config: BoreholeWaterConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int,
        customLaborFee: Double?,
        logisticsFee: Double,
        practitionerTier: PractitionerTier,
        rateBatchSpecs: Map<String, Pair<Double, Double>>
    ): CalculatedQuoteDraft {
        val qty = MaterialQuantityEstimator.estimateBoreholeWaterQuantities(config)
        val baseLotLabor = rate(rates, "bore_labor_lot")

        val rawStages = buildStages(
            startDateEpoch = startDateEpoch,
            specs = listOf(
                Triple("Geophysical VES Survey, Rig Drilling & Casing", 3, 45),
                Triple("Submersible Pump Lowering & Compressor Flushing", 1, 25),
                Triple("Tank Stanchion Tower, Geepee Tank & Water Treatment", 2, 30)
            )
        )
        val s1 = rawStages[0]
        val s2 = rawStages[1]
        val s3 = rawStages[2]
        val rawItems = mutableListOf<LineItemDraft>()

        if (qty.drillingDepthMeters > 0.0) {
            if (config.includeGeophysicalSurvey) {
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Geophysical Hydro-Survey (Aquifer Depth Logging)",
                        specification = "Pinpoints productive aquifer fractures before rig mobilization",
                        quantity = 1.0,
                        unit = "lot",
                        unitPrice = rate(rates, "bore_geophysics_lot"),
                        stageOrder = s1.stageOrder,
                        stageName = s1.stageName
                    )
                )
            }
            rawItems.addAll(
                listOf(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Borehole Drilling Rig Operation (${config.terrain.label})",
                        specification = "${fmt(qty.drillingDepthMeters)}m rotary/DTH bore to clean aquifer",
                        quantity = qty.drillingDepthMeters,
                        unit = "meters",
                        unitPrice = rate(rates, config.terrain.drillRateKey),
                        stageOrder = s1.stageOrder,
                        stageName = s1.stageName
                    ),
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Thick-Wall UPVC Borehole Casing & Slotted Screen Pipes (3m)",
                        specification = "110mm/140mm pressure casing preventing wall collapse",
                        quantity = qty.pvcCasingLengths3m,
                        unit = "lengths",
                        unitPrice = rate(rates, "bore_casing_pvc_3m"),
                        stageOrder = s1.stageOrder,
                        stageName = s1.stageName
                    ),
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Washed Quartz Gravel Pack & Bentonite Sanitary Seal",
                        specification = "Filters fine aquifer sand & blocks surface contamination",
                        quantity = qty.gravelPackLots,
                        unit = "lot",
                        unitPrice = rate(rates, "bore_gravel_pack_lot"),
                        stageOrder = s1.stageOrder,
                        stageName = s1.stageName
                    )
                )
            )
            rawItems.add(
                flexibleLaborLine(
                    name = "Workmanship: Borehole Rigging, Logging & Sanitary Grouting",
                    specification = "Drilling rig supervision, casing jointing & gravel packing",
                    rawUnits = 1.0,
                    singularUnit = "borehole",
                    pluralUnit = "boreholes",
                    defaultUnitRate = round(baseLotLabor * 0.40),
                    rule = config.laborRateRule,
                    rateKey = "bore_labor_lot",
                    rateBatchSpecs = rateBatchSpecs,
                    stageOrder = s1.stageOrder,
                    stageName = s1.stageName,
                    stageShare = 0.40
                )
            )
        }

        if (qty.submersiblePumpUnits > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "${config.pumpSize.label}, Control Box & Submersible Cable Kit",
                    specification = "Pure copper submersible pump, 32mm riser pipe & safety rope",
                    quantity = qty.submersiblePumpUnits,
                    unit = "set",
                    unitPrice = rate(rates, config.pumpSize.rateKey),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
            rawItems.add(
                flexibleLaborLine(
                    name = "Workmanship: Air-Lift Borehole Flushing & Pump Lowering",
                    specification = "Compressor development until crystal-clear steady yield",
                    rawUnits = 1.0,
                    singularUnit = "borehole",
                    pluralUnit = "boreholes",
                    defaultUnitRate = round(baseLotLabor * 0.30),
                    rule = config.laborRateRule,
                    rateKey = "bore_labor_lot",
                    rateBatchSpecs = rateBatchSpecs,
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName,
                    stageShare = 0.30
                )
            )
        }

        if (qty.tankStanchionLots > 0.0) {
            rawItems.addAll(
                listOf(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Galvanized / Painted Heavy Steel Overhead Tank Stanchion",
                        specification = "Concrete pad anchors & structural steel tower frame",
                        quantity = qty.tankStanchionLots,
                        unit = "lot",
                        unitPrice = rate(rates, "bore_stanchion_lot"),
                        stageOrder = s3.stageOrder,
                        stageName = s3.stageName
                    ),
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "2,000L Geepee / Storex Overhead Water Tank + Float Kit",
                        specification = "UV-stabilized food-grade storage + PPR delivery manifold",
                        quantity = qty.overheadTankUnits,
                        unit = "unit",
                        unitPrice = rate(rates, "plumb_tank_2000l"),
                        stageOrder = s3.stageOrder,
                        stageName = s3.stageName
                    )
                )
            )
        }
        if (qty.treatmentPlantKits > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Dual FRP Sand/Activated-Carbon Water Treatment & UV Plant",
                    specification = "Removes iron rust, odor, turbidity & bacteria for potable use",
                    quantity = qty.treatmentPlantKits,
                    unit = "plant",
                    unitPrice = rate(rates, "bore_treatment_kit"),
                    stageOrder = s3.stageOrder,
                    stageName = s3.stageName
                )
            )
        }
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: Stanchion Setup, Filtration Plumbing & Yield Test",
                specification = tierSpec(
                    practitionerTier,
                    "Connects tank, float switch & tests water pump pressure",
                    "Backwashes FRP media vessels, checks non-return valve & TDS clarity",
                    "WHO potable pH/TDS/Iron water test, 4-hr pump drawdown & float calibration"
                ),
                rawUnits = 1.0,
                singularUnit = "plant",
                pluralUnit = "plants",
                defaultUnitRate = round(baseLotLabor * 0.30),
                rule = config.laborRateRule,
                rateKey = "bore_labor_lot",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s3.stageOrder,
                stageName = s3.stageName,
                stageShare = 0.30
            )
        )

        val (filteredStages, finalItems) = applyPhaseFilter(
            startDateEpoch = startDateEpoch,
            rawStages = rawStages,
            stagePhases = listOf(
                BoreholePhase.GEOPHYSICAL_DRILLING_CASING,
                BoreholePhase.PUMP_RISER_INSTALL,
                BoreholePhase.STANCHION_FILTRATION_PLANT
            ),
            rawItems = rawItems,
            selectedPhases = config.customPhases,
            customLaborFee = customLaborFee
        )
        val totalLabor = finalItems.filter { it.category == LineItemCategory.LABOR }.sumOf { it.totalPrice }
        val phaseNote = phaseSuffix(config.customPhases) { it.label }

        return CalculatedQuoteDraft(
            tradeType = TradeType.BOREHOLE_WATER,
            executionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            scopeSummary = "${config.scope.label} • ${config.terrain.label}$phaseNote",
            dimensionSummary = "Depth ${fmt(qty.drillingDepthMeters)}m • ${qty.pvcCasingLengths3m.toInt()} casings • ${config.pumpSize.label}",
            lineItems = finalItems,
            stages = filteredStages,
            workerCount = workerCount,
            laborFee = totalLabor,
            logisticsFee = logisticsFee
        )
    }

    // -------------------------------------------------------------------------
    // 7. SCAFFOLDING & EQUIPMENT RENTAL
    // -------------------------------------------------------------------------
    fun calculateScaffoldRental(
        config: ScaffoldRentalConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int,
        customLaborFee: Double?,
        logisticsFee: Double,
        practitionerTier: PractitionerTier,
        rateBatchSpecs: Map<String, Pair<Double, Double>>
    ): CalculatedQuoteDraft {
        val qty = MaterialQuantityEstimator.estimateScaffoldRentalQuantities(config)
        val rigUnits = qty.riggingSets.toDouble().coerceAtLeast(1.0)
        val rigRate = rate(rates, "scaff_rig_labor_set")

        val rawStages = buildStages(
            startDateEpoch = startDateEpoch,
            specs = listOf(
                Triple("Site Equipment Delivery, Base Jacks & Plumb Rigging", 1, 25),
                Triple("Active Site Hire Period (${qty.rentalDays} Days)", qty.rentalDays.coerceAtLeast(1), 50),
                Triple("Safe Dismantle, Piece Tally & Return Haulage", 1, 25)
            )
        )
        val s1 = rawStages[0]
        val s2 = rawStages[1]
        val s3 = rawStages[2]
        val rawItems = mutableListOf<LineItemDraft>()

        if (config.includeDeliveryAndRiggingCrew) {
            rawItems.add(
                flexibleLaborLine(
                    name = "Workmanship: Scaffold Delivery Unloading & Safe Rigging Crew",
                    specification = "Level base jacks, lock cross-braces & tie tower safely to structure",
                    rawUnits = rigUnits,
                    singularUnit = "set",
                    pluralUnit = "sets",
                    defaultUnitRate = round(rigRate * 0.60),
                    rule = config.laborRateRule,
                    rateKey = "scaff_rig_labor_set",
                    rateBatchSpecs = rateBatchSpecs,
                    stageOrder = s1.stageOrder,
                    stageName = s1.stageName,
                    stageShare = 0.60
                )
            )
        }

        if (qty.scaffoldSetDays > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "H-Frame Steel Scaffold Sets + Cross Braces & Pins",
                    specification = "${config.scaffoldSetsCount} full sets × ${qty.rentalDays} rental days",
                    quantity = qty.scaffoldSetDays,
                    unit = "set-days",
                    unitPrice = rate(rates, "scaff_hframe_set_day"),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
        }
        if (qty.catwalkPlankDays > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Galvanized Steel Catwalk Scaffold Planks",
                    specification = "Non-slip working deck platforms × ${qty.rentalDays} days",
                    quantity = qty.catwalkPlankDays,
                    unit = "plank-days",
                    unitPrice = rate(rates, "scaff_catwalk_plank_day"),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
        }
        if (qty.acrowPropDays > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Adjustable Steel Acrow Decking Props",
                    specification = "${config.acrowPropsCount} props × ${qty.rentalDays} days",
                    quantity = qty.acrowPropDays,
                    unit = "prop-days",
                    unitPrice = rate(rates, "scaff_acrow_prop_day"),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
        }
        if (qty.mixerHireDays > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Tilting Concrete Drum Mixer Hire",
                    specification = "Daily rental for ${qty.rentalDays} site day(s)",
                    quantity = qty.mixerHireDays,
                    unit = "days",
                    unitPrice = rate(rates, "scaff_mixer_day"),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
        }
        if (qty.vibratorHireDays > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "High-Frequency Concrete Poker Vibrator Hire",
                    specification = "Daily rental for ${qty.rentalDays} site day(s)",
                    quantity = qty.vibratorHireDays,
                    unit = "days",
                    unitPrice = rate(rates, "scaff_vibrator_day"),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
        }

        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: Equipment Handover, Striking & Return Check",
                specification = tierSpec(
                    practitionerTier,
                    "Counts pins/planks cleanly on dismantle & loads return pickup",
                    "Verifies intact scaffold frames, grease-checks mixer & signs waybill",
                    "BS EN 12811 load-tag inspection, controlled top-down strike & off-hire tally"
                ),
                rawUnits = rigUnits,
                singularUnit = "set",
                pluralUnit = "sets",
                defaultUnitRate = round(rigRate * 0.40),
                rule = config.laborRateRule,
                rateKey = "scaff_rig_labor_set",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s3.stageOrder,
                stageName = s3.stageName,
                stageShare = 0.40
            )
        )

        val (filteredStages, finalItems) = applyPhaseFilter(
            startDateEpoch = startDateEpoch,
            rawStages = rawStages,
            stagePhases = listOf(
                ScaffoldPhase.DELIVERY_RIGGING_SETUP,
                ScaffoldPhase.EQUIPMENT_HIRE_PERIOD,
                ScaffoldPhase.STRIKE_AND_RETURN_HAULAGE
            ),
            rawItems = rawItems,
            selectedPhases = config.customPhases,
            customLaborFee = customLaborFee
        )
        val totalLabor = finalItems.filter { it.category == LineItemCategory.LABOR }.sumOf { it.totalPrice }
        val phaseNote = phaseSuffix(config.customPhases) { it.label }

        return CalculatedQuoteDraft(
            tradeType = TradeType.SCAFFOLD_RENTAL,
            executionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            scopeSummary = "${config.scope.label} (${qty.rentalDays} Days)$phaseNote",
            dimensionSummary = "${qty.rentalDays} days • ${if (qty.scaffoldSetDays > 0) "${config.scaffoldSetsCount} scaffold sets" else "Plant only"} • ${config.acrowPropsCount} props",
            lineItems = finalItems,
            stages = filteredStages,
            workerCount = workerCount,
            laborFee = totalLabor,
            logisticsFee = logisticsFee
        )
    }

    // -------------------------------------------------------------------------
    // 8. LANDSCAPING & HORTICULTURE
    // -------------------------------------------------------------------------
    fun calculateLandscaping(
        config: LandscapingConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int,
        customLaborFee: Double?,
        logisticsFee: Double,
        practitionerTier: PractitionerTier,
        rateBatchSpecs: Map<String, Pair<Double, Double>>
    ): CalculatedQuoteDraft {
        val qty = MaterialQuantityEstimator.estimateLandscapingQuantities(config)
        val area = qty.lawnAreaSqM.coerceAtLeast(10.0)
        val baseSqmLabor = rate(rates, "land_labor_per_sqm")

        val rawStages = buildStages(
            startDateEpoch = startDateEpoch,
            specs = listOf(
                Triple("Topsoil Grading, Organic Manure Bed & Garden Edging", 2, 30),
                Triple("Grass Turfing, Ornamental Palms & Hedge Planting", max(2, ceil(area / 60.0).toInt()), 45),
                Triple("Garden Bollard Lights, Sprinklers & First Watering", 1, 25)
            )
        )
        val s1 = rawStages[0]
        val s2 = rawStages[1]
        val s3 = rawStages[2]
        val rawItems = mutableListOf<LineItemDraft>()

        if (qty.topsoilLots > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Enriched Black Loamy Topsoil & Organic Manure Bed",
                    specification = "Screened soil + poultry/compost manure bed over ${fmt(area)}m²",
                    quantity = qty.topsoilLots,
                    unit = "lots",
                    unitPrice = rate(rates, "land_topsoil_lot"),
                    stageOrder = s1.stageOrder,
                    stageName = s1.stageName
                )
            )
        }
        if (qty.gardenEdgingMeters > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Decorative Precast Garden Border Edging Kerbs",
                    specification = "Separates lawn/flower beds cleanly from compound driveway",
                    quantity = qty.gardenEdgingMeters,
                    unit = "meters",
                    unitPrice = rate(rates, "land_edging_kerb_m"),
                    stageOrder = s1.stageOrder,
                    stageName = s1.stageName
                )
            )
        }
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: Ground Grading, Manure Raking & Edging Set",
                specification = "Levels drainage slope away from building walls",
                rawUnits = area,
                singularUnit = "m²",
                pluralUnit = "m²",
                defaultUnitRate = round(baseSqmLabor * 0.30),
                rule = config.laborRateRule,
                rateKey = "land_labor_per_sqm",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s1.stageOrder,
                stageName = s1.stageName,
                stageShare = 0.30
            )
        )

        if (qty.turfOrderSqM > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = config.turfType.label,
                    specification = "Fresh-cut healthy sod/UV turf incl. 8% edge trim (${fmt(qty.turfOrderSqM)}m²)",
                    quantity = qty.turfOrderSqM,
                    unit = "m²",
                    unitPrice = rate(rates, config.turfType.rateKey),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
        }
        if (qty.palmsAndShrubsCount > 0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Ornamental Foxtail / Royal Palms & Border Shrubs",
                    specification = "Root-balled ornamental palms, ixora/ficus hedges & planter accents",
                    quantity = qty.palmsAndShrubsCount.toDouble(),
                    unit = "stands",
                    unitPrice = rate(rates, "land_palm_shrub_unit"),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
        }
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: Lawn Sodding, Rolling & Ornamental Planting",
                specification = "Staggered turf laying, root compaction & hedge shaping",
                rawUnits = area,
                singularUnit = "m²",
                pluralUnit = "m²",
                defaultUnitRate = round(baseSqmLabor * 0.45),
                rule = config.laborRateRule,
                rateKey = "land_labor_per_sqm",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s2.stageOrder,
                stageName = s2.stageName,
                stageShare = 0.45
            )
        )

        if (qty.bollardLightsCount > 0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "IP65 Weatherproof Outdoor LED Garden Bollard Lights",
                    specification = "Warm-white walkway & palm uplighting w/ resin cable joints",
                    quantity = qty.bollardLightsCount.toDouble(),
                    unit = "lights",
                    unitPrice = rate(rates, "land_bollard_light_unit"),
                    stageOrder = s3.stageOrder,
                    stageName = s3.stageName
                )
            )
        }
        if (qty.sprinklerZonesCount > 0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Pop-Up Lawn Sprinkler Heads, Control Valves & HDPE Zone",
                    specification = "Head-to-head lawn irrigation coverage (${qty.sprinklerZonesCount} zone)",
                    quantity = qty.sprinklerZonesCount.toDouble(),
                    unit = "zones",
                    unitPrice = rate(rates, "land_sprinkler_zone_kit"),
                    stageOrder = s3.stageOrder,
                    stageName = s3.stageName
                )
            )
        }
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: Lighting Trenching, Irrigation Test & Soak",
                specification = tierSpec(
                    practitionerTier,
                    "Tests garden lights, sprinkler reach & gives lawn deep initial soak",
                    "Checks IP65 waterproof cable seals & full-radius sprinkler overlap",
                    "1:50 compound stormwater run-off grade, ELCB outdoor lighting & zone pressure test"
                ),
                rawUnits = area,
                singularUnit = "m²",
                pluralUnit = "m²",
                defaultUnitRate = round(baseSqmLabor * 0.25),
                rule = config.laborRateRule,
                rateKey = "land_labor_per_sqm",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s3.stageOrder,
                stageName = s3.stageName,
                stageShare = 0.25
            )
        )

        val (filteredStages, finalItems) = applyPhaseFilter(
            startDateEpoch = startDateEpoch,
            rawStages = rawStages,
            stagePhases = listOf(
                LandscapingPhase.SOIL_GRADING_MANURE,
                LandscapingPhase.TURF_PALMS_PLANTING,
                LandscapingPhase.OUTDOOR_LIGHTS_IRRIGATION
            ),
            rawItems = rawItems,
            selectedPhases = config.customPhases,
            customLaborFee = customLaborFee
        )
        val totalLabor = finalItems.filter { it.category == LineItemCategory.LABOR }.sumOf { it.totalPrice }
        val phaseNote = phaseSuffix(config.customPhases) { it.label }

        return CalculatedQuoteDraft(
            tradeType = TradeType.LANDSCAPING,
            executionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            scopeSummary = "${config.scope.label} • ${config.turfType.label}$phaseNote",
            dimensionSummary = "Garden ${fmt(area)}m² • ${qty.palmsAndShrubsCount} palms/shrubs • ${qty.bollardLightsCount} lights",
            lineItems = finalItems,
            stages = filteredStages,
            workerCount = workerCount,
            laborFee = totalLabor,
            logisticsFee = logisticsFee
        )
    }

    // -------------------------------------------------------------------------
    // 9. ARCHITECTURE & BUILDING DESIGN
    // -------------------------------------------------------------------------
    fun calculateArchitecture(
        config: ArchitectureConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int,
        customLaborFee: Double?,
        logisticsFee: Double,
        practitionerTier: PractitionerTier,
        rateBatchSpecs: Map<String, Pair<Double, Double>>
    ): CalculatedQuoteDraft {
        val qty = MaterialQuantityEstimator.estimateArchitectureQuantities(config)
        val area = qty.grossFloorAreaSqM.coerceAtLeast(45.0)
        val mult = config.buildingType.multiplier
        val baseSqmLabor = round(rate(rates, "arch_labor_per_sqm") * mult)

        val rawStages = buildStages(
            startDateEpoch = startDateEpoch,
            specs = listOf(
                Triple("Site Brief, Spatial Zoning & 2D Concept Floor Plans", max(2, ceil(area / 90.0).toInt()), 30),
                Triple("Full Working Drawings, Elevations & Structural/MEP Sheet Set", max(3, qty.drawingSheetsCount / 4), 45),
                Triple("3D Renders, ARCON Approval Blueprints & Design Site Visits", max(2, qty.threeDRenderViews + qty.supervisionVisitsCount), 25)
            )
        )
        val s1 = rawStages[0]
        val s2 = rawStages[1]
        val s3 = rawStages[2]
        val rawItems = mutableListOf<LineItemDraft>()

        rawItems.add(
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = "Architectural Design Brief, CAD Plotting & Concept Package",
                specification = "${config.buildingType.label} • ${fmt(area)}m² (${config.storeysCount} floor level(s))",
                quantity = area,
                unit = "m²",
                unitPrice = round(rate(rates, "arch_concept_sqm") * mult),
                stageOrder = s1.stageOrder,
                stageName = s1.stageName
            )
        )
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: Architect Concept Modeling & 2D Floor Planning",
                specification = tierSpec(
                    practitionerTier,
                    "Drafts clean room layout, setbacks & natural ventilation flow",
                    "Produces dimensioned floor zoning, furniture layout & parking circulation",
                    "NIA/ARCON spatial code compliance, solar orientation & structural grid alignment"
                ),
                rawUnits = area,
                singularUnit = "m²",
                pluralUnit = "m²",
                defaultUnitRate = round(baseSqmLabor * 0.30),
                rule = config.laborRateRule,
                rateKey = "arch_labor_per_sqm",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s1.stageOrder,
                stageName = s1.stageName,
                stageShare = 0.30
            )
        )

        if (qty.workingDrawingSets > 0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "A1/A3 Bound Construction Working Drawing Sets (${qty.drawingSheetsCount} Sheets)",
                    specification = "Floor plans, roof plan, 4 elevations, 2 cross-sections & door/window schedule",
                    quantity = qty.workingDrawingSets.toDouble(),
                    unit = "sets",
                    unitPrice = round(rate(rates, "arch_working_sheet_set") * mult),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
        }
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: Detailed CAD Working Drawings & Section Detailing",
                specification = tierSpec(
                    practitionerTier,
                    "Dimensioned contractor working drawings ready for site mason/iron-bender",
                    "Full cross-sections, staircase/wet-wall schedules & lintel/roof coordination",
                    "ARCON-grade working drawings, thermal/drainage schedules & Structural/MEP clash check"
                ),
                rawUnits = area,
                singularUnit = "m²",
                pluralUnit = "m²",
                defaultUnitRate = round(baseSqmLabor * 0.45),
                rule = config.laborRateRule,
                rateKey = "arch_labor_per_sqm",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s2.stageOrder,
                stageName = s2.stageName,
                stageShare = 0.45
            )
        )

        if (qty.threeDRenderViews > 0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Photorealistic 3D Exterior / Interior Render Views",
                    specification = "High-res architectural visualization renders (${qty.threeDRenderViews} views)",
                    quantity = qty.threeDRenderViews.toDouble(),
                    unit = "views",
                    unitPrice = rate(rates, "arch_3d_render_view"),
                    stageOrder = s3.stageOrder,
                    stageName = s3.stageName
                )
            )
        }
        if (qty.approvalSetsCount > 0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Council Building Approval Blueprint Copies & ARCON Seal Set",
                    specification = "5× stamped A1/A3 approval prints + title block & site analysis plan",
                    quantity = qty.approvalSetsCount.toDouble(),
                    unit = "lot",
                    unitPrice = rate(rates, "arch_approval_print_lot"),
                    stageOrder = s3.stageOrder,
                    stageName = s3.stageName
                )
            )
        }
        if (qty.supervisionVisitsCount > 0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Scheduled Architect Design Compliance Site Visits",
                    specification = "${qty.supervisionVisitsCount} milestone inspection visit(s) during construction",
                    quantity = qty.supervisionVisitsCount.toDouble(),
                    unit = "visits",
                    unitPrice = rate(rates, "arch_supervision_visit"),
                    stageOrder = s3.stageOrder,
                    stageName = s3.stageName
                )
            )
        }
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: 3D Modeling, Approval Packaging & Design Review",
                specification = tierSpec(
                    practitionerTier,
                    "Exports crisp 3D views & compiles clean PDF + printed sheets",
                    "Coordinates facade materiality, approval print binding & site alignment check",
                    "ARCON sealed submission package, luminaire/material rendering & milestone design QA"
                ),
                rawUnits = area,
                singularUnit = "m²",
                pluralUnit = "m²",
                defaultUnitRate = round(baseSqmLabor * 0.25),
                rule = config.laborRateRule,
                rateKey = "arch_labor_per_sqm",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s3.stageOrder,
                stageName = s3.stageName,
                stageShare = 0.25
            )
        )

        val (filteredStages, finalItems) = applyPhaseFilter(
            startDateEpoch = startDateEpoch,
            rawStages = rawStages,
            stagePhases = listOf(
                ArchitecturePhase.CONCEPT_FLOOR_PLAN,
                ArchitecturePhase.WORKING_CONSTRUCTION_DRAWINGS,
                ArchitecturePhase.THREED_APPROVAL_SUPERVISION
            ),
            rawItems = rawItems,
            selectedPhases = config.customPhases,
            customLaborFee = customLaborFee
        )
        val totalLabor = finalItems.filter { it.category == LineItemCategory.LABOR }.sumOf { it.totalPrice }
        val phaseNote = phaseSuffix(config.customPhases) { it.label }

        return CalculatedQuoteDraft(
            tradeType = TradeType.ARCHITECTURE,
            executionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            scopeSummary = "${config.scope.label} • ${config.buildingType.label}$phaseNote",
            dimensionSummary = "${fmt(area)}m² GFA • ${config.storeysCount} storey(s) • ${qty.drawingSheetsCount} sheets • ${qty.threeDRenderViews} 3D view(s)",
            lineItems = finalItems,
            stages = filteredStages,
            workerCount = workerCount,
            laborFee = totalLabor,
            logisticsFee = logisticsFee
        )
    }

    // -------------------------------------------------------------------------
    // 10. SITE ENGINEER & DEVELOPMENT SUPERVISION
    // -------------------------------------------------------------------------
    fun calculateSiteEngineering(
        config: SiteEngineeringConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int,
        customLaborFee: Double?,
        logisticsFee: Double,
        practitionerTier: PractitionerTier,
        rateBatchSpecs: Map<String, Pair<Double, Double>>
    ): CalculatedQuoteDraft {
        val qty = MaterialQuantityEstimator.estimateSiteEngineeringQuantities(config)
        val scaleMult = config.developmentScale.complexityMultiplier
        val visits = qty.inspectionVisitsCount.coerceAtLeast(2)
        val visitLaborRate = round(rate(rates, "eng_labor_per_visit") * scaleMult)

        val rawStages = buildStages(
            startDateEpoch = startDateEpoch,
            specs = listOf(
                Triple("Setting-Out Verification & Substructure QA Supervision", max(2, qty.supervisionWeeks * 2), 30),
                Triple("Superstructure Rebar Audit, Decking Check & Concrete Cube Tests", max(3, qty.supervisionWeeks * 3), 45),
                Triple("MEP Witness Tests, Contractor Valuations & Final Handover QA", max(2, qty.supervisionWeeks * 2), 25)
            )
        )
        val s1 = rawStages[0]
        val s2 = rawStages[1]
        val s3 = rawStages[2]
        val rawItems = mutableListOf<LineItemDraft>()

        rawItems.add(
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = "Site Supervision Instrumentation, Datum Gauges & QA Daily Logbook",
                specification = "${config.developmentScale.label} • ${qty.supervisionWeeks} wk(s), ${fmt(qty.floorAreaSqM)}m²",
                quantity = qty.supervisionWeeks.toDouble(),
                unit = "weeks",
                unitPrice = round(rate(rates, "eng_weekly_supervision") * scaleMult),
                stageOrder = s1.stageOrder,
                stageName = s1.stageName
            )
        )
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: Setting-Out Audit & Foundation/Footing QA Inspection",
                specification = tierSpec(
                    practitionerTier,
                    "Checks plot boundaries, trench depths & clean blinding before block laying",
                    "Verifies 3-4-5 squareness, foundation starter bars & concrete 1:2:4 batching",
                    "COREN benchmark level check, soil bearing check & footing rebar cover verification"
                ),
                rawUnits = visits.toDouble(),
                singularUnit = "visit",
                pluralUnit = "visits",
                defaultUnitRate = round(visitLaborRate * 0.30),
                rule = config.laborRateRule,
                rateKey = "eng_labor_per_visit",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s1.stageOrder,
                stageName = s1.stageName,
                stageShare = 0.30
            )
        )

        rawItems.add(
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = "Scheduled Structural Supervision & Rebar/Formwork Pre-Pour Inspections",
                specification = "Formal site inspections before column, beam & decking slab pours",
                quantity = visits.toDouble(),
                unit = "visits",
                unitPrice = round(rate(rates, "eng_inspection_visit") * scaleMult),
                stageOrder = s2.stageOrder,
                stageName = s2.stageName
            )
        )
        if (qty.concreteCubeBatches > 0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Concrete Slump & 7/28-Day Crushing Strength Lab Cube Test Batches",
                    specification = "150mm cast steel cube moulds, curing & certified lab compression report",
                    quantity = qty.concreteCubeBatches.toDouble(),
                    unit = "batches",
                    unitPrice = rate(rates, "eng_cube_test_batch"),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
        }
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: Superstructure Rebar Count, Formwork Plumb & Pour Supervision",
                specification = tierSpec(
                    practitionerTier,
                    "Supervises iron-bender spacing, mixer ratios & poker vibration during casting",
                    "Counts Y16/Y12/Y10 bar sizes, checks acrow prop bracing & signs pour clearance",
                    "BS 8110/Eurocode rebar lap/stirrup audit, slump verification & cube test witnessing"
                ),
                rawUnits = visits.toDouble(),
                singularUnit = "visit",
                pluralUnit = "visits",
                defaultUnitRate = round(visitLaborRate * 0.45),
                rule = config.laborRateRule,
                rateKey = "eng_labor_per_visit",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s2.stageOrder,
                stageName = s2.stageName,
                stageShare = 0.45
            )
        )

        if (qty.valuationReportsCount > 0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Interim Contractor Work Valuation & Material Audit Certificates",
                    specification = "Milestone progress verification before client stage payments",
                    quantity = qty.valuationReportsCount.toDouble(),
                    unit = "reports",
                    unitPrice = rate(rates, "eng_valuation_report"),
                    stageOrder = s3.stageOrder,
                    stageName = s3.stageName
                )
            )
        }
        if (qty.qaSignOffPackages > 0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "COREN Site Engineer QA Dossier, Snag List & Handover Pack",
                    specification = "Compiled test certificates, MEP pressure/Megger witness logs & sign-off",
                    quantity = qty.qaSignOffPackages.toDouble(),
                    unit = "lot",
                    unitPrice = rate(rates, "eng_coren_signoff_lot"),
                    stageOrder = s3.stageOrder,
                    stageName = s3.stageName
                )
            )
        }
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: MEP Pressure/Earthing Witness, Snagging & Final Sign-Off",
                specification = tierSpec(
                    practitionerTier,
                    "Checks roof trusses, plumbing leak test & wall levels before painting",
                    "Witnesses plumbing pressure test, earthing ohms & room-by-room snag list",
                    "Formal COREN practical completion audit, snag closure sign-off & as-built dossier"
                ),
                rawUnits = visits.toDouble(),
                singularUnit = "visit",
                pluralUnit = "visits",
                defaultUnitRate = round(visitLaborRate * 0.25),
                rule = config.laborRateRule,
                rateKey = "eng_labor_per_visit",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s3.stageOrder,
                stageName = s3.stageName,
                stageShare = 0.25
            )
        )

        val (filteredStages, finalItems) = applyPhaseFilter(
            startDateEpoch = startDateEpoch,
            rawStages = rawStages,
            stagePhases = listOf(
                SiteEngineeringPhase.SETOUT_AND_SUBSTRUCTURE_QA,
                SiteEngineeringPhase.SUPERSTRUCTURE_AND_CUBE_TESTS,
                SiteEngineeringPhase.MEP_SNAG_AND_VALUATION
            ),
            rawItems = rawItems,
            selectedPhases = config.customPhases,
            customLaborFee = customLaborFee
        )
        val totalLabor = finalItems.filter { it.category == LineItemCategory.LABOR }.sumOf { it.totalPrice }
        val phaseNote = phaseSuffix(config.customPhases) { it.label }

        return CalculatedQuoteDraft(
            tradeType = TradeType.SITE_ENGINEERING,
            executionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            scopeSummary = "${config.scope.label} • ${config.developmentScale.label}$phaseNote",
            dimensionSummary = "${qty.supervisionWeeks} wks • $visits inspection visits • ${qty.concreteCubeBatches} cube batch(es) • ${fmt(qty.floorAreaSqM)}m²",
            lineItems = finalItems,
            stages = filteredStages,
            workerCount = workerCount,
            laborFee = totalLabor,
            logisticsFee = logisticsFee
        )
    }

    // -------------------------------------------------------------------------
    // 11. LAND SURVEYING & GEOTECHNICAL SOIL TESTING
    // -------------------------------------------------------------------------
    fun calculateSurveyGeotech(
        config: SurveyGeotechConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int,
        customLaborFee: Double?,
        logisticsFee: Double,
        practitionerTier: PractitionerTier,
        rateBatchSpecs: Map<String, Pair<Double, Double>>
    ): CalculatedQuoteDraft {
        val qty = MaterialQuantityEstimator.estimateSurveyGeotechQuantities(config)
        val mult = config.terrain.multiplier
        val plots = qty.plotUnitsCount.coerceAtLeast(1)
        val plotLaborRate = round(rate(rates, "surv_labor_per_plot") * mult)

        val rawStages = buildStages(
            startDateEpoch = startDateEpoch,
            specs = listOf(
                Triple("Field Perimeter Picking, Spot Levels & Concrete Corner Beacons", max(1, plots), 35),
                Triple("Geotechnical CPT Sounding / Subsoil Boring & Sample Logging", max(1, qty.cptSoilTestPoints), 35),
                Triple("NIS/SURCON Red-Copy Charting & Foundation Bearing Report", 2, 30)
            )
        )
        val s1 = rawStages[0]
        val s2 = rawStages[1]
        val s3 = rawStages[2]
        val rawItems = mutableListOf<LineItemDraft>()

        if (qty.concreteBeaconsCount > 0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Stamped Concrete Boundary Survey Beacons & Iron Pins",
                    specification = "Precast numbered corner boundary beacons cast in-situ (${qty.concreteBeaconsCount} pcs)",
                    quantity = qty.concreteBeaconsCount.toDouble(),
                    unit = "beacons",
                    unitPrice = rate(rates, "surv_beacon_unit"),
                    stageOrder = s1.stageOrder,
                    stageName = s1.stageName
                )
            )
        }
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: RTK GPS / Total Station Field Survey & Beacon Setting",
                specification = tierSpec(
                    practitionerTier,
                    "Picks plot corners, checks boundary lines & plants concrete beacons",
                    "Runs closed traverse RTK GPS + topographic grid spot levels cleanly",
                    "SURCON control tie-in, WGS84/Minna datum closure & contoured CAD grid"
                ),
                rawUnits = plots.toDouble(),
                singularUnit = "plot unit",
                pluralUnit = "plot units",
                defaultUnitRate = round(plotLaborRate * 0.40),
                rule = config.laborRateRule,
                rateKey = "surv_labor_per_plot",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s1.stageOrder,
                stageName = s1.stageName,
                stageShare = 0.40
            )
        )

        if (qty.cptSoilTestPoints > 0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "2.5-Ton Dutch Cone Penetrometer (CPT) / Shell & Auger Soil Soundings",
                    specification = "${config.terrain.label} • Cone resistance & soil strata logging per test point",
                    quantity = qty.cptSoilTestPoints.toDouble(),
                    unit = "points",
                    unitPrice = round(rate(rates, "surv_cpt_point") * mult),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
        }
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: Subsoil Testing Rig Crew, Groundwater & Bearing Log",
                specification = tierSpec(
                    practitionerTier,
                    "Drives CPT probes to refusal depth & notes water table",
                    "Records continuous 0.25m cone pressure readings & disturbed soil samples",
                    "BS 1377 soil stratigraphy logging, groundwater depth & shear/SPT correlation"
                ),
                rawUnits = plots.toDouble(),
                singularUnit = "plot unit",
                pluralUnit = "plot units",
                defaultUnitRate = round(plotLaborRate * 0.35),
                rule = config.laborRateRule,
                rateKey = "surv_labor_per_plot",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s2.stageOrder,
                stageName = s2.stageName,
                stageShare = 0.35
            )
        )

        if (qty.redCopyPlanSets > 0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Registered Red-Copy Survey Plan Prints & Surveyor-General Charting",
                    specification = "Sealed & stamped red-copy + cloth/CAD coordinate plans (${plots} unit(s))",
                    quantity = qty.redCopyPlanSets.toDouble(),
                    unit = "lot",
                    unitPrice = rate(rates, "surv_redcopy_chart_lot"),
                    stageOrder = s3.stageOrder,
                    stageName = s3.stageName
                )
            )
        }
        if (qty.geotechReportsCount > 0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Signed Geotechnical Soil Investigation & Foundation Design Report",
                    specification = "Safe bearing capacity (kN/m²), recommended footing/raft/pile depth",
                    quantity = qty.geotechReportsCount.toDouble(),
                    unit = "lot",
                    unitPrice = rate(rates, "surv_geotech_report_lot"),
                    stageOrder = s3.stageOrder,
                    stageName = s3.stageName
                )
            )
        }
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: CAD Coordinate Plotting, Charting Check & Report Seal",
                specification = tierSpec(
                    practitionerTier,
                    "Delivers printed survey copies & clear foundation soil advice",
                    "Cross-checks ministry acquisition overlaps & compiles clean soil graphs",
                    "Registered Surveyor (SURCON) seal + COREN Geotechnical foundation recommendations"
                ),
                rawUnits = plots.toDouble(),
                singularUnit = "plot unit",
                pluralUnit = "plot units",
                defaultUnitRate = round(plotLaborRate * 0.25),
                rule = config.laborRateRule,
                rateKey = "surv_labor_per_plot",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s3.stageOrder,
                stageName = s3.stageName,
                stageShare = 0.25
            )
        )

        val (filteredStages, finalItems) = applyPhaseFilter(
            startDateEpoch = startDateEpoch,
            rawStages = rawStages,
            stagePhases = listOf(
                SurveyGeotechPhase.FIELD_SURVEY_AND_BEACONS,
                SurveyGeotechPhase.SOIL_CPT_OR_BORING,
                SurveyGeotechPhase.CHARTING_AND_GEOTECH_REPORT
            ),
            rawItems = rawItems,
            selectedPhases = config.customPhases,
            customLaborFee = customLaborFee
        )
        val totalLabor = finalItems.filter { it.category == LineItemCategory.LABOR }.sumOf { it.totalPrice }
        val phaseNote = phaseSuffix(config.customPhases) { it.label }

        return CalculatedQuoteDraft(
            tradeType = TradeType.SURVEY_GEOTECH,
            executionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            scopeSummary = "${config.scope.label} • ${config.terrain.label}$phaseNote",
            dimensionSummary = "$plots plot unit(s) • ${qty.concreteBeaconsCount} beacons • ${qty.cptSoilTestPoints} CPT point(s)",
            lineItems = finalItems,
            stages = filteredStages,
            workerCount = workerCount,
            laborFee = totalLabor,
            logisticsFee = logisticsFee
        )
    }
}
