package com.example.domain.calculator

import com.example.domain.model.*
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt

object QuotationCalculator {

    val defaultMarketRates: Map<String, Pair<String, Double>> = linkedMapOf(
        // Aluminum rates (NGN)
        "alum_outer_frame_6m" to ("Aluminum Outer Frame / Track (6.4m)" to 42000.0),
        "alum_sash_interlock_6m" to ("Aluminum Sash & Interlock Profile (6.4m)" to 38500.0),
        "alum_net_frame_6m" to ("Mosquito Net Profile & Bead (6.4m)" to 24000.0),
        "alum_glass_clear_sqm" to ("Clear Glass 5mm (per m²)" to 18500.0),
        "alum_glass_tinted_sqm" to ("Tinted/Frosted Glass 5mm (per m²)" to 23000.0),
        "alum_glass_reflective_sqm" to ("Reflective Stopsol Glass 6mm (per m²)" to 29500.0),
        "alum_rollers_locks_set" to ("Rollers, Locks & Handles (per unit)" to 8500.0),
        "alum_gasket_silicone_set" to ("Rubber Gasket, Wool Pile & Silicone (per unit)" to 5500.0),
        "alum_mosquito_mesh_sqm" to ("Fiberglass Mosquito Mesh (per m²)" to 4500.0),
        "alum_labor_per_unit" to ("Aluminum Fabrication & Installation Labor (per unit)" to 16000.0),

        // Welding rates (NGN)
        "weld_pipe_25_6m" to ("25×25mm Square Pipe (6.0m length)" to 13500.0),
        "weld_pipe_40_6m" to ("40×40mm Square Pipe (6.0m length)" to 21500.0),
        "weld_pipe_50_6m" to ("50×50mm Heavy Pipe (6.0m length)" to 29500.0),
        "weld_angle_40_6m" to ("40×40mm Angle Iron (6.0m length)" to 18500.0),
        "weld_infill_bar_6m" to ("16mm/20mm Infill Square/Flat Bar (6.0m)" to 9800.0),
        "weld_sheet_4x8" to ("Mild Steel Sheet 1.5mm (4ft×8ft)" to 58000.0),
        "weld_electrode_pkt" to ("Welding Electrodes Gauge 10/12 (Packet)" to 8500.0),
        "weld_disc_set" to ("Cutting & Grinding Discs (Set)" to 4500.0),
        "weld_primer_paint_tin" to ("Red Oxide Primer & Gloss Paint (4L Tin)" to 24000.0),
        "weld_hardware_set" to ("Heavy Hinges, Rollers & Gate Lock Set" to 28000.0),
        "weld_labor_per_unit" to ("Welding Fabrication & Site Fixing Labor (per unit)" to 45000.0),

        // Blockwork & Masonry rates (NGN)
        "block_9_inch" to ("9-Inch Vibrated Sandcrete Block" to 900.0),
        "block_6_inch" to ("6-Inch Vibrated Sandcrete Block" to 720.0),
        "block_5_inch" to ("5-Inch Sandcrete Partition Block" to 620.0),
        "cement_bag_50kg" to ("Portland Cement 50kg (Dangote/BUA)" to 9500.0),
        "sharp_sand_tonne" to ("Sharp River Sand (per Tonne)" to 14000.0),
        "granite_tonne" to ("Crushed Granite 3/4\" (per Tonne)" to 28000.0),
        "rebar_y12_12m" to ("Y12 High-Yield Iron Rod (12m length)" to 14500.0),
        "binding_wire_roll" to ("Binding Wire (Roll)" to 16000.0),
        "mason_labor_per_block" to ("Bricklayer & Helper Labor (per block laid)" to 320.0),

        // Woodwork & Roofing rates (NGN)
        "wood_2x6_12ft" to ("2×6 Hardwood/Obeche Timber (12ft / 3.66m)" to 6800.0),
        "wood_2x4_12ft" to ("2×4 Hardwood Timber (12ft / 3.66m)" to 4800.0),
        "wood_3x4_12ft" to ("3×4 Wall Plate Hardwood (12ft / 3.66m)" to 7200.0),
        "wood_2x3_12ft" to ("2×3 Purlin Timber (12ft / 3.66m)" to 3800.0),
        "wood_2x2_12ft" to ("2×2 Ceiling Noggin (12ft / 3.66m)" to 2600.0),
        "wood_fascia_1x12_12ft" to ("1×12 Fascia Board (12ft / 3.66m)" to 9200.0),
        "roof_longspan_045_sqm" to ("Long-Span Aluminium 0.45mm (per m²)" to 9800.0),
        "roof_longspan_055_sqm" to ("Long-Span Aluminium 0.55mm (per m²)" to 12400.0),
        "roof_stone_coated_sqm" to ("Stone-Coated Roof Tiles (per m²)" to 18500.0),
        "roof_zinc_sqm" to ("Corrugated Zinc Sheet (per m²)" to 6200.0),
        "roof_ridge_cap_m" to ("Ridge Cap & Valley Flashing (per meter)" to 6500.0),
        "wood_nails_bag" to ("Assorted Wire & Roofing Nails (Bag/Kg)" to 18500.0),
        "wood_preservative_4l" to ("Anti-Termite Solignum Preservative (4L)" to 14000.0),
        "carpenter_labor_sqm" to ("Carpentry & Roofing Installation Labor (per m²)" to 3500.0)
    )

    fun rate(rates: Map<String, Double>, key: String): Double {
        return rates[key] ?: defaultMarketRates[key]?.second ?: 0.0
    }

    fun calculateAluminum(
        config: AluminumConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int = TradeType.ALUMINUM.defaultWorkers,
        customLaborFee: Double? = null,
        logisticsFee: Double = 25000.0
    ): CalculatedQuoteDraft {
        val validEntries = config.entries.filter { it.widthMeters > 0 && it.heightMeters > 0 && it.quantity > 0 }
        val qty = MaterialQuantityEstimator.estimateAluminumFrameQuantities(config)
        val gaugeMult = config.gauge.priceMultiplier

        val items = mutableListOf(
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = "Aluminum Outer Frame & Track (${config.profileFinish})",
                specification = "${config.gauge.label} • ${fmt(qty.standardProfileLengthMeters)}m full lengths (+${config.wastagePercent.toInt()}% offcut)",
                quantity = qty.outerFrameLengths,
                unit = "lengths",
                unitPrice = rate(rates, "alum_outer_frame_6m") * gaugeMult
            ),
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = "Sash, Interlock & Stile Profiles",
                specification = "${config.subtype.label} • ${fmt(qty.standardProfileLengthMeters)}m lengths",
                quantity = qty.sashAndInterlockLengths,
                unit = "lengths",
                unitPrice = rate(rates, "alum_sash_interlock_6m") * gaugeMult
            ),
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = config.glassOption.label,
                specification = "Cut-to-size incl. 8% cutting allowance (${fmt(qty.netGlassAreaSqM)}m² net)",
                quantity = qty.glassAreaWithAllowanceSqM,
                unit = "m²",
                unitPrice = rate(rates, config.glassOption.rateKey)
            ),
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = "Rollers, Handles, Locks & Corner Cleats",
                specification = "Complete hardware kit for ${qty.totalUnits} unit(s)",
                quantity = qty.hardwareSets,
                unit = "sets",
                unitPrice = rate(rates, "alum_rollers_locks_set")
            ),
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = "Rubber Gasket, Wool Pile, Screws & Silicone",
                specification = "Weather-seal & installation consumables",
                quantity = qty.gasketAndSiliconeSets,
                unit = "sets",
                unitPrice = rate(rates, "alum_gasket_silicone_set")
            )
        )

        if (config.includeMosquitoNet) {
            items.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Mosquito Net Frame Profile (${config.profileFinish})",
                    specification = "${fmt(qty.standardProfileLengthMeters)}m net sash lengths",
                    quantity = qty.mosquitoNetFrameLengths,
                    unit = "lengths",
                    unitPrice = rate(rates, "alum_net_frame_6m")
                )
            )
            items.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Fiberglass Anti-Mosquito Netting",
                    specification = "Half-slider / casement net coverage",
                    quantity = qty.mosquitoMeshAreaSqM,
                    unit = "m²",
                    unitPrice = rate(rates, "alum_mosquito_mesh_sqm")
                )
            )
        }

        val computedLabor = customLaborFee ?: (qty.totalUnits * rate(rates, "alum_labor_per_unit"))
        val stages = buildStages(
            startDateEpoch = startDateEpoch,
            specs = listOf(
                Triple("Site Measurement & Profile Cutting", max(1, qty.totalUnits / 4 + 1), 30),
                Triple("Frame Assembly, Glazing & Netting", max(2, qty.totalUnits / 3 + 1), 40),
                Triple("Site Installation, Sealing & Handover", max(1, qty.totalUnits / 4 + 1), 30)
            )
        )

        val dimSummary = validEntries.joinToString("; ") {
            "${it.label}: ${fmt(it.width)}${it.widthUnit.shortLabel} × ${fmt(it.height)}${it.heightUnit.shortLabel} (${fmt(it.widthMeters)}m×${fmt(it.heightMeters)}m) ×${it.quantity}"
        }

        return CalculatedQuoteDraft(
            tradeType = TradeType.ALUMINUM,
            scopeSummary = "${config.subtype.label} • ${config.gauge.label} • ${config.profileFinish}",
            dimensionSummary = dimSummary.ifBlank { "No dimensions entered" },
            lineItems = items,
            stages = stages,
            workerCount = workerCount,
            laborFee = computedLabor,
            logisticsFee = logisticsFee
        )
    }

    fun calculateWelding(
        config: WeldingConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int = TradeType.WELDING.defaultWorkers,
        customLaborFee: Double? = null,
        logisticsFee: Double = 30000.0
    ): CalculatedQuoteDraft {
        val validEntries = config.entries.filter { it.widthMeters > 0 && it.heightMeters > 0 && it.quantity > 0 }
        val totalUnits = validEntries.sumOf { it.quantity }.coerceAtLeast(1)
        val totalPerimeterM = validEntries.sumOf { 2.0 * (it.widthMeters + it.heightMeters) * it.quantity }
        val totalAreaSqM = validEntries.sumOf { it.areaSqMeters }

        val stdLen = config.standardLengthMeters.coerceAtLeast(4.0)
        val wastageFactor = 1.0 + (config.wastagePercent / 100.0)
        val spacingM = (config.barSpacingMm / 1000.0).coerceIn(0.06, 0.40)

        // Outer frame + intermediate bracing
        val frameLinearM = totalPerimeterM * 1.45 * wastageFactor
        val frameLengths = ceil(frameLinearM / stdLen).coerceAtLeast(1.0)

        // Infill bars (vertical + horizontal crossbars)
        val infillLinearM = validEntries.sumOf { entry ->
            val vertBars = ceil(entry.widthMeters / spacingM) + 1.0
            val horizBars = max(2.0, ceil(entry.heightMeters / 0.6))
            ((vertBars * entry.heightMeters) + (horizBars * entry.widthMeters)) * entry.quantity
        } * wastageFactor
        val infillLengths = ceil(infillLinearM / stdLen).coerceAtLeast(1.0)

        val items = mutableListOf(
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = "Primary Frame: ${config.steelSection.label}",
                specification = "Main frame & structural bracing (${fmt(stdLen)}m full lengths)",
                quantity = frameLengths,
                unit = "lengths",
                unitPrice = rate(rates, config.steelSection.rateKey)
            ),
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = "Infill Pickets / Crossbars (16/20mm Square Pipe)",
                specification = "Bar spacing ~${config.barSpacingMm.toInt()}mm • ${config.designStyle}",
                quantity = infillLengths,
                unit = "lengths",
                unitPrice = rate(rates, "weld_infill_bar_6m")
            )
        )

        if (config.subtype.includesSheetPanel) {
            val sheetArea = 2.9768 // 4ft x 8ft = 1.22m x 2.44m
            val sheetCount = ceil((totalAreaSqM * 0.65 * wastageFactor) / sheetArea).coerceAtLeast(1.0)
            items.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Mild Steel Sheet 1.5mm (4ft × 8ft)",
                    specification = "Gate/Door cladding panel",
                    quantity = sheetCount,
                    unit = "sheets",
                    unitPrice = rate(rates, "weld_sheet_4x8")
                )
            )
        }

        val electrodePkts = ceil((frameLengths + infillLengths) / 7.0).coerceAtLeast(1.0)
        val discSets = ceil(totalAreaSqM / 4.0).coerceAtLeast(1.0)
        val paintTins = ceil(totalAreaSqM / 6.5).coerceAtLeast(1.0)

        items.addAll(
            listOf(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Welding Electrodes (Gauge 10/12)",
                    specification = "Full structural & tack welding",
                    quantity = electrodePkts,
                    unit = "packets",
                    unitPrice = rate(rates, "weld_electrode_pkt")
                ),
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Cutting & Grinding Discs",
                    specification = "4.5\" & 9\" abrasive discs",
                    quantity = discSets,
                    unit = "sets",
                    unitPrice = rate(rates, "weld_disc_set")
                ),
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Red Oxide Anti-Rust Primer & Gloss Finish",
                    specification = "4L primer/paint tins + thinner",
                    quantity = paintTins,
                    unit = "tins",
                    unitPrice = rate(rates, "weld_primer_paint_tin")
                ),
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Heavy Hinges, Gate Lock / Rollers & Track",
                    specification = "Fixing & locking hardware for $totalUnits unit(s)",
                    quantity = totalUnits.toDouble(),
                    unit = "sets",
                    unitPrice = rate(rates, "weld_hardware_set")
                )
            )
        )

        val computedLabor = customLaborFee ?: (totalUnits * rate(rates, "weld_labor_per_unit"))
        val stages = buildStages(
            startDateEpoch = startDateEpoch,
            specs = listOf(
                Triple("Steel Cutting, Jig Setup & Framing", max(2, totalUnits + 1), 35),
                Triple("Infill Welding, Grinding & Red-Oxide Priming", max(2, totalUnits + 1), 35),
                Triple("Site Anchoring, Gloss Painting & Handover", max(1, totalUnits), 30)
            )
        )

        val dimSummary = validEntries.joinToString("; ") {
            "${it.label}: ${fmt(it.width)}${it.widthUnit.shortLabel} × ${fmt(it.height)}${it.heightUnit.shortLabel} (${fmt(it.widthMeters)}m×${fmt(it.heightMeters)}m) ×${it.quantity}"
        }

        return CalculatedQuoteDraft(
            tradeType = TradeType.WELDING,
            scopeSummary = "${config.subtype.label} • ${config.steelSection.label}",
            dimensionSummary = dimSummary.ifBlank { "No dimensions entered" },
            lineItems = items,
            stages = stages,
            workerCount = workerCount,
            laborFee = computedLabor,
            logisticsFee = logisticsFee
        )
    }

    fun calculateBlockwork(
        config: BlockworkConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int = TradeType.BLOCKWORK.defaultWorkers,
        customLaborFee: Double? = null,
        logisticsFee: Double = 45000.0
    ): CalculatedQuoteDraft {
        val qty = MaterialQuantityEstimator.estimateBlockworkQuantities(config)
        val blockUnitRate = rate(rates, config.blockSize.rateKey)

        val items = mutableListOf(
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = "${config.blockSize.label} (Net Wall Requirement)",
                specification = "Foundation: ${qty.foundationBlocks} pcs • Superstructure: ${qty.superstructureBlocks} pcs (after ${fmt(config.openingsDeductionSqM)}m² openings)",
                quantity = qty.netBlocksRequired.toDouble(),
                unit = "blocks",
                unitPrice = blockUnitRate
            ),
            LineItemDraft(
                category = LineItemCategory.DAMAGES_PLUS,
                name = "Block Breakage & Cutting Buffer (+${fmt(config.plusDamagesPercent)}%)",
                specification = "Recommended extra blocks to cover offloading & corner cuts",
                quantity = qty.plusDamagesBlocks.toDouble(),
                unit = "blocks",
                unitPrice = blockUnitRate
            ),
            LineItemDraft(
                category = LineItemCategory.DAMAGES_MINUS,
                name = "Estimated Damaged / Cracked Deduction (-${fmt(config.minusDamagesPercent)}%)",
                specification = "Expected site breakage credit / salvage adjustment (Net usable: ${qty.netUsableAfterDamagesBlocks} blocks)",
                quantity = qty.minusDamagesBlocks.toDouble(),
                unit = "blocks",
                unitPrice = blockUnitRate
            ),
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = "Portland Cement (50kg Bags)",
                specification = if (config.includeFootingConcreteAndLintel) "Block laying mortar + strip footing / lintel concrete" else "Block laying mortar only",
                quantity = qty.cementBags50Kg,
                unit = "bags",
                unitPrice = rate(rates, "cement_bag_50kg")
            ),
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = "Sharp River Sand",
                specification = "Plaster/mortar & concrete aggregate",
                quantity = qty.sharpSandTonnes,
                unit = "tonnes",
                unitPrice = rate(rates, "sharp_sand_tonne")
            )
        )

        if (qty.graniteTonnes > 0) {
            items.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Crushed Granite (3/4 Inch)",
                    specification = "Foundation strip footing & lintel casting",
                    quantity = qty.graniteTonnes,
                    unit = "tonnes",
                    unitPrice = rate(rates, "granite_tonne")
                )
            )
        }
        if (qty.rebarY12Lengths12m > 0) {
            items.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Y12 High-Yield Reinforcement Rod (12m)",
                    specification = "Lintel & column starter bars",
                    quantity = qty.rebarY12Lengths12m,
                    unit = "lengths",
                    unitPrice = rate(rates, "rebar_y12_12m")
                )
            )
            items.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Binding Wire",
                    specification = "Lintel reinforcement tying",
                    quantity = qty.bindingWireRolls,
                    unit = "rolls",
                    unitPrice = rate(rates, "binding_wire_roll")
                )
            )
        }

        val computedLabor = customLaborFee ?: (qty.netBlocksRequired * rate(rates, "mason_labor_per_block"))
        val blocksPerDayPerMason = 95.0
        val masons = max(1, (workerCount + 1) / 2)
        val totalLayingDays = ceil(qty.netBlocksRequired / (blocksPerDayPerMason * masons)).toInt().coerceAtLeast(2)

        val stageSpecs = buildList {
            if (config.scope.includesFoundation) {
                add(Triple("Site Setting Out, Trench Excavation & Blinding", max(2, totalLayingDays / 4), 20))
                add(Triple("Foundation Blockwork & Backfilling", max(2, totalLayingDays / 3), 25))
            }
            if (config.scope.includesSuperstructure) {
                add(Triple("Superstructure Blockwork to Lintel Level", max(3, totalLayingDays / 2), 35))
                add(Triple("Lintel Casting & Roof-Beam Courses", max(2, totalLayingDays / 3), 20))
            }
        }

        val dimSummary = buildString {
            append("Total Wall Run: ${fmt(qty.totalWallRunMeters)}m")
            if (config.scope.includesFoundation) append(" • Foundation Depth: ${fmt(config.foundationDepth)}${config.foundationDepthUnit.shortLabel} (${fmt(qty.foundationDepthMeters)}m)")
            if (config.scope.includesSuperstructure) append(" • Wall Height: ${fmt(config.superstructureHeight)}${config.superstructureHeightUnit.shortLabel} (${fmt(qty.superstructureHeightMeters)}m)")
        }

        return CalculatedQuoteDraft(
            tradeType = TradeType.BLOCKWORK,
            scopeSummary = "${config.scope.label} • ${config.blockSize.label}",
            dimensionSummary = dimSummary,
            lineItems = items,
            stages = buildStages(startDateEpoch, stageSpecs),
            workerCount = workerCount,
            laborFee = computedLabor,
            logisticsFee = logisticsFee,
            blockDamageSummary = qty.damageSummary
        )
    }

    fun calculateRoofingWood(
        config: RoofingWoodConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int = TradeType.ROOFING_WOOD.defaultWorkers,
        customLaborFee: Double? = null,
        logisticsFee: Double = 35000.0
    ): CalculatedQuoteDraft {
        val qty = MaterialQuantityEstimator.estimateRoofingWoodQuantities(config)
        val timberLen = qty.standardTimberLengthMeters

        val items = mutableListOf(
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = "3×4 Hardwood Wall Plate (12ft / ${fmt(timberLen)}m)",
                specification = "Perimeter wall-top anchor timber",
                quantity = qty.wallPlate3x4Lengths,
                unit = "lengths",
                unitPrice = rate(rates, "wood_3x4_12ft")
            ),
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = "2×2 Ceiling Noggin Timber (12ft / ${fmt(timberLen)}m)",
                specification = "600×600mm ceiling grid framework",
                quantity = qty.ceilingNoggin2x2Lengths,
                unit = "lengths",
                unitPrice = rate(rates, "wood_2x2_12ft")
            ),
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = "1×12 Fascia Board (12ft / ${fmt(timberLen)}m)",
                specification = "Eaves perimeter fascia finish",
                quantity = qty.fascia1x12Lengths,
                unit = "lengths",
                unitPrice = rate(rates, "wood_fascia_1x12_12ft")
            )
        )

        if (config.scope != RoofingScope.CEILING_WOODWORK_ONLY) {
            items.addAll(
                listOf(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "2×6 Rafters & Tie Beams (12ft / ${fmt(timberLen)}m)",
                        specification = "${qty.trussCount} roof trusses @ ${config.trussSpacingMm.toInt()}mm c/c (${config.pitchDegrees.toInt()}° pitch)",
                        quantity = qty.rafterAndTieBeam2x6Lengths,
                        unit = "lengths",
                        unitPrice = rate(rates, "wood_2x6_12ft")
                    ),
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "2×4 Kingposts & Web Struts (12ft / ${fmt(timberLen)}m)",
                        specification = "Internal truss bracing",
                        quantity = qty.kingpostAndStrut2x4Lengths,
                        unit = "lengths",
                        unitPrice = rate(rates, "wood_2x4_12ft")
                    ),
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "2×3 Roof Purlins (12ft / ${fmt(timberLen)}m)",
                        specification = "Spaced @ ${config.purlinSpacingMm.toInt()}mm c/c",
                        quantity = qty.purlin2x3Lengths,
                        unit = "lengths",
                        unitPrice = rate(rates, "wood_2x3_12ft")
                    ),
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = config.sheetType.label,
                        specification = "Slope area incl. overlap & 8% offcut",
                        quantity = qty.roofSlopeAreaSqM,
                        unit = "m²",
                        unitPrice = rate(rates, config.sheetType.rateKey)
                    ),
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Ridge Caps, Hip Flashing & Valley Gutters",
                        specification = "Weatherproof ridge/hip coverage",
                        quantity = qty.ridgeAndValleyMeters,
                        unit = "meters",
                        unitPrice = rate(rates, "roof_ridge_cap_m")
                    )
                )
            )
        }

        items.addAll(
            listOf(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Wire Nails (2\", 3\", 4\") & Roofing Screws",
                    specification = "Assorted structural + EPDM washer fasteners",
                    quantity = qty.nailBags,
                    unit = "bags",
                    unitPrice = rate(rates, "wood_nails_bag")
                ),
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Solignum Anti-Termite Wood Preservative",
                    specification = "Timber treatment before erection",
                    quantity = qty.preservativeTins4L,
                    unit = "tins (4L)",
                    unitPrice = rate(rates, "wood_preservative_4l")
                )
            )
        )

        val computedLabor = customLaborFee ?: (qty.roofSlopeAreaSqM * rate(rates, "carpenter_labor_sqm"))
        val stages = buildStages(
            startDateEpoch = startDateEpoch,
            specs = if (config.scope == RoofingScope.CEILING_WOODWORK_ONLY) {
                listOf(
                    Triple("Wall Plate Anchoring & Wood Treatment", 2, 30),
                    Triple("Ceiling Noggin Framing & Leveling", 3, 45),
                    Triple("Fascia Board Installation & Final Check", 2, 25)
                )
            } else {
                listOf(
                    Triple("Timber Treatment & Wall Plate Fixing", 2, 20),
                    Triple("Truss Fabrication & Erection", max(3, (qty.planAreaSqM / 40.0).toInt() + 1), 35),
                    Triple("Purlins, Ceiling Noggin & Fascia Boards", max(2, (qty.planAreaSqM / 50.0).toInt() + 1), 25),
                    Triple("Roofing Sheet Laying, Ridge Caps & Sealing", max(2, (qty.planAreaSqM / 60.0).toInt() + 1), 20)
                )
            }
        )

        val dimSummary = "Plan: ${fmt(config.buildingWidth)}${config.buildingWidthUnit.shortLabel} × ${fmt(config.buildingLength)}${config.buildingLengthUnit.shortLabel} (${fmt(qty.buildingWidthMeters)}m × ${fmt(qty.buildingLengthMeters)}m) • Eaves: ${fmt(config.eavesOverhang)}${config.eavesOverhangUnit.shortLabel} • Pitch: ${config.pitchDegrees.toInt()}°"

        return CalculatedQuoteDraft(
            tradeType = TradeType.ROOFING_WOOD,
            scopeSummary = "${config.scope.label} • ${config.sheetType.label}",
            dimensionSummary = dimSummary,
            lineItems = items,
            stages = stages,
            workerCount = workerCount,
            laborFee = computedLabor,
            logisticsFee = logisticsFee
        )
    }

    private fun buildStages(
        startDateEpoch: Long,
        specs: List<Triple<String, Int, Int>>
    ): List<StageEstimateDraft> {
        var cumulativeDays = 0
        return specs.mapIndexed { index, (name, days, pct) ->
            cumulativeDays += days.coerceAtLeast(1)
            val completionEpoch = startDateEpoch + TimeUnit.DAYS.toMillis(cumulativeDays.toLong())
            StageEstimateDraft(
                stageOrder = index + 1,
                stageName = name,
                durationDays = days.coerceAtLeast(1),
                milestonePercent = pct,
                estimatedCompletionEpoch = completionEpoch
            )
        }
    }

    private fun fmt(v: Double): String {
        return if (v % 1.0 == 0.0) v.toInt().toString() else String.format(Locale.US, "%.2f", v)
    }
}
