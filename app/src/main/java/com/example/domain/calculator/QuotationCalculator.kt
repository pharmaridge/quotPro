package com.example.domain.calculator

import com.example.domain.model.*
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.ceil
import kotlin.math.max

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
        "roof_longspan_055_sqm" to ("Long-Span Aluminium 0.55mm Heavy (per m²)" to 12400.0),
        "roof_stone_coated_sqm" to ("Stone-Coated Roof Tiles (per m²)" to 18500.0),
        "roof_zinc_sqm" to ("Corrugated Zinc Sheet (per m²)" to 6200.0),
        "roof_ridge_cap_m" to ("Ridge Cap & Valley Flashing (per meter)" to 6500.0),
        "wood_nails_bag" to ("Assorted Wire & Roofing Nails (Bag/Kg)" to 18500.0),
        "wood_preservative_4l" to ("Anti-Termite Solignum Preservative (4L)" to 14000.0),
        "carpenter_labor_sqm" to ("Carpentry & Roofing Installation Labor (per m²)" to 3500.0),

        // Electrical Installations rates (NGN)
        "elec_pvc_pipe_20mm" to ("20mm Heavy PVC Conduit Pipe (4m length)" to 1450.0),
        "elec_pvc_pipe_25mm" to ("25mm Heavy PVC Conduit Pipe (4m length)" to 1950.0),
        "elec_knockout_box_pack" to ("Knockout Boxes, Couplers & Bends (Pack)" to 8500.0),
        "elec_cable_1_5mm_coil" to ("1.5mm² Nigerian Copper Cable (100yd Coil)" to 42000.0),
        "elec_cable_2_5mm_coil" to ("2.5mm² Nigerian Copper Cable (100yd Coil)" to 68000.0),
        "elec_cable_4mm_coil" to ("4.0mm² AC/Heater Feeder Cable (100yd Coil)" to 108000.0),
        "elec_db_single_8way" to ("8-Way Single-Phase DB Box w/ MCB & RCCB" to 65000.0),
        "elec_db_three_12way" to ("12-Way Three-Phase TPN DB w/ Isolator" to 145000.0),
        "elec_changeover_earth" to ("Changeover Switch, Surge AVS & Copper Earth Kit" to 78000.0),
        "elec_switch_socket_avg" to ("Switches, 13A Sockets & 15A/20A Spurs (per pt)" to 5200.0),
        "elec_led_fitting_avg" to ("LED Panel Downlights & Batons (per point)" to 7500.0),
        "elec_labor_per_point" to ("Electrical Rough-In, Wiring & Fitting Labor (per pt)" to 4200.0),

        // Plumbing & Waterworks rates (NGN)
        "plumb_ppr_20_25_len" to ("PN20 PPR Cold/Hot Pipe 20/25mm (4m length)" to 4800.0),
        "plumb_ppr_32_riser" to ("PN20 PPR Main Riser Pipe 32mm (4m length)" to 8500.0),
        "plumb_pvc_waste_soil" to ("50/75/110mm Heavy PVC Waste/Soil Pipe (3m)" to 7200.0),
        "plumb_brass_fittings_set" to ("Brass Stop Valves, Elbows, Tees & Solvent Gum (Set)" to 18500.0),
        "plumb_wc_basin_set" to ("Ceramic WC Closet, Basin, Mixer & Angle Valves (Set)" to 145000.0),
        "plumb_kitchen_sink_set" to ("Double-Bowl Stainless Sink & Mixer Tap (Set)" to 85000.0),
        "plumb_water_heater_15l" to ("Thermostat Water Heater 15L-30L (Unit)" to 95000.0),
        "plumb_tank_2000l" to ("2,000L Geepee/Storex Overhead Tank + Fittings" to 265000.0),
        "plumb_booster_pump" to ("1HP Booster Pump + Float Switch & Check Valve" to 115000.0),
        "plumb_chamber_set" to ("Inspection Chamber Cover & Septic Tie-In Kit" to 22000.0),
        "plumb_labor_per_point" to ("Plumbing Piping, Rigging & Fixture Labor (per pt)" to 14000.0),

        // Solar & Inverter Systems rates (NGN)
        "solar_inverter_1_5kva" to ("1.5kVA / 12V MPPT Hybrid Inverter" to 240000.0),
        "solar_inverter_3_5kva" to ("3.5kVA / 24V MPPT Hybrid Inverter" to 460000.0),
        "solar_inverter_5kva" to ("5kVA / 48V MPPT Hybrid Inverter" to 720000.0),
        "solar_inverter_10kva" to ("10kVA / 48V Dual-MPPT Hybrid Inverter" to 1450000.0),
        "solar_battery_tubular_220ah" to ("220Ah 12V Deep-Cycle Tubular Battery" to 325000.0),
        "solar_battery_lithium_5kwh" to ("5kWh 48V LiFePO4 Lithium Battery Bank" to 1480000.0),
        "solar_panel_450w" to ("450W Monocrystalline Solar Panel" to 125000.0),
        "solar_panel_550w" to ("550W Monocrystalline N-Type Solar Panel" to 152000.0),
        "solar_roof_rail_set" to ("Aluminum Roof Mounting Rails & Clamps (2-panel set)" to 28000.0),
        "solar_pv_cable_6mm_m" to ("6mm² Twin Solar PV DC Cable (per meter)" to 3400.0),
        "solar_batt_cable_25mm_m" to ("25mm² Copper Battery Cable + Lugs (per meter)" to 14500.0),
        "solar_protection_spd_kit" to ("DC/AC Breakers, Dual SPD Arrestor, MC4 & Earth Kit" to 95000.0),
        "solar_battery_rack" to ("Heavy Steel Battery Rack / Cabinet" to 65000.0),
        "solar_labor_base" to ("Solar Array, Inverter & Earthing Installation Labor" to 95000.0)
    )

    fun rate(rates: Map<String, Double>, key: String): Double {
        return rates[key] ?: defaultMarketRates[key]?.second ?: 0.0
    }

    // -------------------------------------------------------------------------
    // FULL SUPPLY & WORK CALCULATIONS (ALL 7 TRADES)
    // -------------------------------------------------------------------------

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

        val items = mutableListOf<LineItemDraft>()
        when (config.approach) {
            AluminumApproach.FULL_SUPPLY_AND_INSTALL -> {
                items.addAll(
                    listOf(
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
                        )
                    )
                )
            }

            AluminumApproach.PRE_CUT_BY_AREA_SQM -> {
                val packagedRatePerSqM = (rate(rates, "alum_outer_frame_6m") * 0.72 * gaugeMult) +
                    rate(rates, config.glassOption.rateKey)
                val netArea = max(qty.netGlassAreaSqM, 1.0)
                items.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "${config.subtype.label} — Pre-Cut Glazed Package (${config.profileFinish})",
                        specification = "Area-packaged profiles & ${config.glassOption.label} (${config.gauge.label})",
                        quantity = netArea,
                        unit = "m²",
                        unitPrice = packagedRatePerSqM
                    )
                )
            }

            AluminumApproach.LABOR_AND_ACCESSORIES_ONLY -> {
                // Accessories and hardware included below
            }
        }

        items.addAll(
            listOf(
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
        )

        if (config.includeMosquitoNet) {
            if (config.approach == AluminumApproach.FULL_SUPPLY_AND_INSTALL) {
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
            }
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

        val laborMult = when (config.approach) {
            AluminumApproach.FULL_SUPPLY_AND_INSTALL -> 1.0
            AluminumApproach.PRE_CUT_BY_AREA_SQM -> 0.85
            AluminumApproach.LABOR_AND_ACCESSORIES_ONLY -> 1.15
        }
        val computedLabor = customLaborFee ?: (qty.totalUnits * rate(rates, "alum_labor_per_unit") * laborMult)
        val stages = buildStages(
            startDateEpoch = startDateEpoch,
            specs = when (config.approach) {
                AluminumApproach.LABOR_AND_ACCESSORIES_ONLY -> listOf(
                    Triple("Client Profile Verification & Cutting", max(1, qty.totalUnits / 5 + 1), 35),
                    Triple("Workshop Assembly & Netting", max(1, qty.totalUnits / 4 + 1), 35),
                    Triple("Site Fixing, Silicone Sealing & Handover", max(1, qty.totalUnits / 4 + 1), 30)
                )
                else -> listOf(
                    Triple("Site Measurement & Profile Cutting", max(1, qty.totalUnits / 4 + 1), 30),
                    Triple("Frame Assembly, Glazing & Netting", max(2, qty.totalUnits / 3 + 1), 40),
                    Triple("Site Installation, Sealing & Handover", max(1, qty.totalUnits / 4 + 1), 30)
                )
            }
        )

        val dimSummary = validEntries.joinToString("; ") {
            "${it.label}: ${fmt(it.width)}${it.widthUnit.shortLabel} × ${fmt(it.height)}${it.heightUnit.shortLabel} (${fmt(it.widthMeters)}m×${fmt(it.heightMeters)}m) ×${it.quantity}"
        }

        return CalculatedQuoteDraft(
            tradeType = TradeType.ALUMINUM,
            executionMode = if (config.approach == AluminumApproach.LABOR_AND_ACCESSORIES_ONLY) QuoteExecutionMode.LABOR_ONLY else QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            scopeSummary = "${config.approach.label} • ${config.subtype.label} • ${config.gauge.label}",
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
        val qty = MaterialQuantityEstimator.estimateWeldingQuantities(config)
        val stdLen = config.standardLengthMeters.coerceAtLeast(4.0)

        val items = mutableListOf(
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = if (config.approach == WeldingApproach.REPAIR_REHAB_REWORK) {
                    "Patch & Reinforcement Steel: ${config.steelSection.label}"
                } else {
                    "Primary Frame: ${config.steelSection.label}"
                },
                specification = "${config.approach.label} (${fmt(stdLen)}m full lengths, +${config.wastagePercent.toInt()}% offcut)",
                quantity = qty.frameLengths,
                unit = "lengths",
                unitPrice = rate(rates, config.steelSection.rateKey)
            ),
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = "Infill Pickets / Crossbars (16/20mm Square Pipe)",
                specification = "Bar spacing ~${config.barSpacingMm.toInt()}mm • ${config.designStyle}",
                quantity = qty.infillBarLengths,
                unit = "lengths",
                unitPrice = rate(rates, "weld_infill_bar_6m")
            )
        )

        if (qty.sheetPanelsCount > 0.0) {
            items.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Mild Steel Sheet 1.5mm (4ft × 8ft)",
                    specification = "Gate/Door cladding panel",
                    quantity = qty.sheetPanelsCount,
                    unit = "sheets",
                    unitPrice = rate(rates, "weld_sheet_4x8")
                )
            )
        }

        items.addAll(
            listOf(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Welding Electrodes (Gauge 10/12)",
                    specification = "Structural & tack welding",
                    quantity = qty.electrodePackets,
                    unit = "packets",
                    unitPrice = rate(rates, "weld_electrode_pkt")
                ),
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Cutting & Grinding Discs",
                    specification = if (config.approach == WeldingApproach.REPAIR_REHAB_REWORK) "Heavy rust-stripping & cutting discs" else "4.5\" & 9\" abrasive discs",
                    quantity = qty.discSets,
                    unit = "sets",
                    unitPrice = rate(rates, "weld_disc_set")
                )
            )
        )

        if (qty.paintTins > 0.0) {
            items.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Red Oxide Anti-Rust Primer & Gloss Finish",
                    specification = "4L primer/paint tins + thinner",
                    quantity = qty.paintTins,
                    unit = "tins",
                    unitPrice = rate(rates, "weld_primer_paint_tin")
                )
            )
        }

        items.add(
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = "Heavy Hinges, Gate Lock / Rollers & Track",
                specification = "Fixing & locking hardware for ${qty.totalUnits} unit(s)",
                quantity = qty.totalUnits.toDouble(),
                unit = "sets",
                unitPrice = rate(rates, "weld_hardware_set")
            )
        )

        val laborMult = when (config.approach) {
            WeldingApproach.HEAVY_CUSTOM_FULL_CLAD -> 1.0
            WeldingApproach.OPEN_GRILLE_LIGHTWEIGHT -> 0.82
            WeldingApproach.REPAIR_REHAB_REWORK -> 0.65
        }
        val computedLabor = customLaborFee ?: (qty.totalUnits * rate(rates, "weld_labor_per_unit") * laborMult)
        val stages = buildStages(
            startDateEpoch = startDateEpoch,
            specs = when (config.approach) {
                WeldingApproach.REPAIR_REHAB_REWORK -> listOf(
                    Triple("Rust Wire-Brushing & Damaged Bar Removal", max(1, qty.totalUnits), 35),
                    Triple("Patch Re-Welding, Hinge & Lock Alignment", max(1, qty.totalUnits), 40),
                    Triple("Anti-Rust Priming & Gloss Finishing", 1, 25)
                )
                else -> listOf(
                    Triple("Steel Cutting, Jig Setup & Framing", max(2, qty.totalUnits + 1), 35),
                    Triple("Infill Welding, Grinding & Red-Oxide Priming", max(2, qty.totalUnits + 1), 35),
                    Triple("Site Anchoring, Gloss Painting & Handover", max(1, qty.totalUnits), 30)
                )
            }
        )

        val dimSummary = validEntries.joinToString("; ") {
            "${it.label}: ${fmt(it.width)}${it.widthUnit.shortLabel} × ${fmt(it.height)}${it.heightUnit.shortLabel} (${fmt(it.widthMeters)}m×${fmt(it.heightMeters)}m) ×${it.quantity}"
        }

        return CalculatedQuoteDraft(
            tradeType = TradeType.WELDING,
            executionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            scopeSummary = "${config.approach.label} • ${config.subtype.label} • ${config.steelSection.label}",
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
                specification = "${config.mortarMixRatio.label}" +
                    if (qty.graniteTonnes > 0) " + footing/lintel concrete" else "",
                quantity = qty.cementBags50Kg,
                unit = "bags",
                unitPrice = rate(rates, "cement_bag_50kg")
            ),
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = "Sharp River Sand",
                specification = "Masonry mortar & aggregate",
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
        if (qty.plasterCementBags50Kg > 0) {
            items.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Plastering Cement (50kg Bags)",
                    specification = "12mm two-face wall rendering allowance",
                    quantity = qty.plasterCementBags50Kg,
                    unit = "bags",
                    unitPrice = rate(rates, "cement_bag_50kg")
                )
            )
            items.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Fine Plastering Sand",
                    specification = "Screened rendering sand",
                    quantity = qty.plasterSandTonnes,
                    unit = "tonnes",
                    unitPrice = rate(rates, "sharp_sand_tonne")
                )
            )
        }

        val laborMult = when (config.approach) {
            BlockworkApproach.STANDARD_MORTAR_WITH_REBAR -> 1.0
            BlockworkApproach.MASONRY_LAYING_ONLY -> 0.85
            BlockworkApproach.FULL_BLOCKWORK_WITH_PLASTERING -> 1.40
        }
        val computedLabor = customLaborFee ?: (qty.netBlocksRequired * rate(rates, "mason_labor_per_block") * laborMult)
        val blocksPerDayPerMason = 95.0
        val masons = max(1, (workerCount + 1) / 2)
        val totalLayingDays = ceil(qty.netBlocksRequired / (blocksPerDayPerMason * masons)).toInt().coerceAtLeast(2)

        val stageSpecs = buildList {
            if (config.scope.includesFoundation) {
                add(Triple("Site Setting Out, Trench Excavation & Blinding", max(2, totalLayingDays / 4), 20))
                add(Triple("Foundation Blockwork & Backfilling", max(2, totalLayingDays / 3), 25))
            }
            if (config.scope.includesSuperstructure) {
                add(Triple("Superstructure Blockwork to Lintel Level", max(3, totalLayingDays / 2), 30))
                if (config.approach != BlockworkApproach.MASONRY_LAYING_ONLY) {
                    add(Triple("Lintel Casting & Roof-Beam Courses", max(2, totalLayingDays / 3), 15))
                }
            }
            if (config.approach == BlockworkApproach.FULL_BLOCKWORK_WITH_PLASTERING) {
                add(Triple("12mm Two-Face Wall Rendering / Plastering", max(3, totalLayingDays / 2), 10))
            }
        }

        val dimSummary = buildString {
            append("Total Wall Run: ${fmt(qty.totalWallRunMeters)}m")
            if (config.scope.includesFoundation) append(" • Foundation Depth: ${fmt(config.foundationDepth)}${config.foundationDepthUnit.shortLabel} (${fmt(qty.foundationDepthMeters)}m)")
            if (config.scope.includesSuperstructure) append(" • Wall Height: ${fmt(config.superstructureHeight)}${config.superstructureHeightUnit.shortLabel} (${fmt(qty.superstructureHeightMeters)}m)")
        }

        return CalculatedQuoteDraft(
            tradeType = TradeType.BLOCKWORK,
            executionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            scopeSummary = "${config.approach.label} • ${config.scope.label} • ${config.blockSize.label}",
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

        val items = mutableListOf<LineItemDraft>()
        if (qty.wallPlate3x4Lengths > 0.0) {
            items.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "3×4 Hardwood Wall Plate (12ft / ${fmt(timberLen)}m)",
                    specification = "Perimeter wall-top anchor timber",
                    quantity = qty.wallPlate3x4Lengths,
                    unit = "lengths",
                    unitPrice = rate(rates, "wood_3x4_12ft")
                )
            )
        }
        if (qty.ceilingNoggin2x2Lengths > 0.0) {
            items.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "2×2 Ceiling Noggin Timber (12ft / ${fmt(timberLen)}m)",
                    specification = "600×600mm ceiling grid framework",
                    quantity = qty.ceilingNoggin2x2Lengths,
                    unit = "lengths",
                    unitPrice = rate(rates, "wood_2x2_12ft")
                )
            )
        }
        if (qty.fascia1x12Lengths > 0.0) {
            items.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "1×12 Fascia Board (12ft / ${fmt(timberLen)}m)",
                    specification = "Eaves perimeter fascia finish",
                    quantity = qty.fascia1x12Lengths,
                    unit = "lengths",
                    unitPrice = rate(rates, "wood_fascia_1x12_12ft")
                )
            )
        }

        if (config.scope != RoofingScope.CEILING_WOODWORK_ONLY) {
            if (qty.rafterAndTieBeam2x6Lengths > 0.0) {
                items.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = if (config.approach == RoofingApproach.CLOSE_COUPLE_RIDGE_BEAM) {
                            "2×6 Ridge Board & Close-Couple Rafters (12ft / ${fmt(timberLen)}m)"
                        } else {
                            "2×6 Rafters & Tie Beams (12ft / ${fmt(timberLen)}m)"
                        },
                        specification = "${qty.trussCount} bays @ ${config.trussSpacingMm.toInt()}mm c/c (${config.pitchDegrees.toInt()}° pitch)",
                        quantity = qty.rafterAndTieBeam2x6Lengths,
                        unit = "lengths",
                        unitPrice = rate(rates, "wood_2x6_12ft")
                    )
                )
            }
            if (qty.kingpostAndStrut2x4Lengths > 0.0) {
                items.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "2×4 Kingposts & Web Struts (12ft / ${fmt(timberLen)}m)",
                        specification = if (config.approach == RoofingApproach.CLOSE_COUPLE_RIDGE_BEAM) "Minimal collar ties" else "Full internal truss bracing",
                        quantity = qty.kingpostAndStrut2x4Lengths,
                        unit = "lengths",
                        unitPrice = rate(rates, "wood_2x4_12ft")
                    )
                )
            }
            items.addAll(
                listOf(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = if (config.approach == RoofingApproach.RE_ROOF_SHEETS_ONLY) {
                            "2×3 Purlin Replacement Allowance (12ft / ${fmt(timberLen)}m)"
                        } else {
                            "2×3 Roof Purlins (12ft / ${fmt(timberLen)}m)"
                        },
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

        items.add(
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = "Wire Nails (2\", 3\", 4\") & Roofing Screws",
                specification = "Assorted structural + EPDM washer fasteners",
                quantity = qty.nailBags,
                unit = "bags",
                unitPrice = rate(rates, "wood_nails_bag")
            )
        )
        if (qty.preservativeTins4L > 0.0) {
            items.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Solignum Anti-Termite Wood Preservative",
                    specification = "Timber treatment before erection",
                    quantity = qty.preservativeTins4L,
                    unit = "tins (4L)",
                    unitPrice = rate(rates, "wood_preservative_4l")
                )
            )
        }

        val laborMult = when (config.approach) {
            RoofingApproach.TIMBER_KINGPOST_TRUSS -> 1.0
            RoofingApproach.CLOSE_COUPLE_RIDGE_BEAM -> 0.88
            RoofingApproach.RE_ROOF_SHEETS_ONLY -> 0.45
        }
        val computedLabor = customLaborFee ?: (qty.roofSlopeAreaSqM * rate(rates, "carpenter_labor_sqm") * laborMult)
        val stages = buildStages(
            startDateEpoch = startDateEpoch,
            specs = when {
                config.scope == RoofingScope.CEILING_WOODWORK_ONLY -> listOf(
                    Triple("Wall Plate Anchoring & Wood Treatment", 2, 30),
                    Triple("Ceiling Noggin Framing & Leveling", 3, 45),
                    Triple("Fascia Board Installation & Final Check", 2, 25)
                )
                config.approach == RoofingApproach.RE_ROOF_SHEETS_ONLY -> listOf(
                    Triple("Old Sheet Stripping & Purlin Inspection/Patch", 2, 30),
                    Triple("New Roofing Sheet Laying & Fastening", max(2, (qty.planAreaSqM / 65.0).toInt() + 1), 45),
                    Triple("Ridge Cap Flashing, Silicone & Cleanup", 1, 25)
                )
                else -> listOf(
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
            executionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            scopeSummary = "${config.approach.label} • ${config.scope.label} • ${config.sheetType.label}",
            dimensionSummary = dimSummary,
            lineItems = items,
            stages = stages,
            workerCount = workerCount,
            laborFee = computedLabor,
            logisticsFee = logisticsFee
        )
    }

    fun calculateElectrical(
        config: ElectricalConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int = TradeType.ELECTRICAL.defaultWorkers,
        customLaborFee: Double? = null,
        logisticsFee: Double = 20000.0
    ): CalculatedQuoteDraft {
        val qty = MaterialQuantityEstimator.estimateElectricalQuantities(config)
        val cableMult = config.cableTier.rateMultiplier
        val isPipingOnly = config.approach == ElectricalApproach.CONCEALED_CONDUIT_PIPING_ONLY
        val isSurface = config.approach == ElectricalApproach.SURFACE_TRUNKING_OR_REWIRING

        val items = mutableListOf(
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = if (isSurface) "Surface PVC Mini-Trunking & Clips (20mm Eq.)" else "20mm Heavy PVC Conduit Pipes (4m)",
                specification = "Lighting & branch circuit routing (${qty.lightingPoints} lights / ${qty.socketPoints13A} sockets)",
                quantity = qty.conduitPipes20mm,
                unit = "lengths",
                unitPrice = rate(rates, "elec_pvc_pipe_20mm")
            ),
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = "25mm Heavy PVC Feeder Conduit Pipes (4m)",
                specification = "Main sub-feeds, AC & cooker circuits (${config.phase.label})",
                quantity = qty.conduitPipes25mm,
                unit = "lengths",
                unitPrice = rate(rates, "elec_pvc_pipe_25mm")
            ),
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = "Galvanized Knockout Boxes, Couplers, Tees & Draw Wire",
                specification = "First-fix rough-in enclosures & conduit accessories",
                quantity = qty.knockoutBoxesAndTees,
                unit = "packs",
                unitPrice = rate(rates, "elec_knockout_box_pack")
            )
        )

        if (!isPipingOnly) {
            items.addAll(
                listOf(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "1.5mm² Nigerian Copper Cable (${config.cableTier.label})",
                        specification = "Lighting loops & switch drops (100-yard coil)",
                        quantity = qty.cableCoils1_5mm,
                        unit = "coils",
                        unitPrice = rate(rates, "elec_cable_1_5mm_coil") * cableMult
                    ),
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "2.5mm² Nigerian Copper Cable (${config.cableTier.label})",
                        specification = "13A ring/radial socket outlets (100-yard coil)",
                        quantity = qty.cableCoils2_5mm,
                        unit = "coils",
                        unitPrice = rate(rates, "elec_cable_2_5mm_coil") * cableMult
                    )
                )
            )
            if (qty.cableCoils4mm > 0.0) {
                items.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "4.0mm² Heavy Copper Cable (AC, Heater & Cooker)",
                        specification = "Dedicated 15A/20A/32A spur runs (${qty.heavyPoints15A} points)",
                        quantity = qty.cableCoils4mm,
                        unit = "coils",
                        unitPrice = rate(rates, "elec_cable_4mm_coil") * cableMult
                    )
                )
            }
            val dbKey = if (config.phase == ElectricalPhase.THREE_PHASE) "elec_db_three_12way" else "elec_db_single_8way"
            items.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "${config.phase.dbWaysLabel} (Schneider / Hager / Chint)",
                    specification = "Populated w/ MCB breakers, RCCB & main isolator",
                    quantity = qty.distributionBoardUnits,
                    unit = "unit",
                    unitPrice = rate(rates, dbKey)
                )
            )
            if (qty.changeoverAndEarthingSets > 0.0) {
                items.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Gen/PHCN Changeover, Surge AVS & Copper Earth Pit",
                        specification = "Copper earth rod, 16mm² earth cable, charcoal/salt & changeover",
                        quantity = qty.changeoverAndEarthingSets,
                        unit = "set",
                        unitPrice = rate(rates, "elec_changeover_earth")
                    )
                )
            }
            items.addAll(
                listOf(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Switches, 13A Sockets & 15A/20A AC/Heater Spurs",
                        specification = "Original plate accessories across ${config.buildingPreset.label}",
                        quantity = qty.switchAndSocketAccessories.toDouble(),
                        unit = "pcs",
                        unitPrice = rate(rates, "elec_switch_socket_avg")
                    ),
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "LED POP Downlights, Wall Brackets & Batons",
                        specification = "Surface/recessed lighting fittings",
                        quantity = qty.lightFittingsCount.toDouble(),
                        unit = "fittings",
                        unitPrice = rate(rates, "elec_led_fitting_avg")
                    )
                )
            )
        }

        val laborMult = when (config.approach) {
            ElectricalApproach.FULL_FIRST_AND_SECOND_FIX -> 1.0
            ElectricalApproach.CONCEALED_CONDUIT_PIPING_ONLY -> 0.42
            ElectricalApproach.SURFACE_TRUNKING_OR_REWIRING -> 0.85
        } * config.phase.feederMultiplier.let { if (it > 1.2) 1.15 else 1.0 }

        val computedLabor = customLaborFee ?: (qty.totalPointsCount * rate(rates, "elec_labor_per_point") * laborMult)
        val stages = buildStages(
            startDateEpoch = startDateEpoch,
            specs = when (config.approach) {
                ElectricalApproach.CONCEALED_CONDUIT_PIPING_ONLY -> listOf(
                    Triple("Wall Marking, Chasing & Decking Pipe Drops", max(1, qty.totalPointsCount / 18 + 1), 50),
                    Triple("Knockout Boxes, Draw Wire & Continuity Check", max(1, qty.totalPointsCount / 22 + 1), 50)
                )
                ElectricalApproach.SURFACE_TRUNKING_OR_REWIRING -> listOf(
                    Triple("Strip Old Cables & Mount PVC Trunking", max(1, qty.totalPointsCount / 16 + 1), 40),
                    Triple("Pull Fresh Copper Cables & Upgrade DB Panel", max(2, qty.totalPointsCount / 15 + 1), 35),
                    Triple("Mount Accessories, Earth Test & Power Up", 1, 25)
                )
                else -> listOf(
                    Triple("First-Fix Chasing, Conduit Piping & Boxes", max(2, qty.totalPointsCount / 16 + 1), 35),
                    Triple("Second-Fix Cable Pulling & DB/Changeover Dressing", max(2, qty.totalPointsCount / 16 + 1), 35),
                    Triple("Fittings Mounting, Copper Earthing & Megger Test", max(1, qty.totalPointsCount / 20 + 1), 30)
                )
            }
        )

        val dimSummary = "${config.buildingPreset.label} • ${qty.lightingPoints} Lights • ${qty.socketPoints13A} Sockets (13A) • ${qty.heavyPoints15A} Heavy AC/Heater Points"

        return CalculatedQuoteDraft(
            tradeType = TradeType.ELECTRICAL,
            executionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            scopeSummary = "${config.approach.label} • ${config.phase.label} • ${config.cableTier.label}",
            dimensionSummary = dimSummary,
            lineItems = items,
            stages = stages,
            workerCount = workerCount,
            laborFee = computedLabor,
            logisticsFee = logisticsFee
        )
    }

    fun calculatePlumbing(
        config: PlumbingConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int = TradeType.PLUMBING.defaultWorkers,
        customLaborFee: Double? = null,
        logisticsFee: Double = 25000.0
    ): CalculatedQuoteDraft {
        val qty = MaterialQuantityEstimator.estimatePlumbingQuantities(config)
        val pipeMult = config.pipeGrade.rateMultiplier

        val items = mutableListOf<LineItemDraft>()
        if (config.approach != PlumbingApproach.SECOND_FIX_SANITARY_AND_TANK) {
            items.addAll(
                listOf(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "${config.pipeGrade.label} — 20/25mm Supply Pipes (4m)",
                        specification = "Hot/cold bathroom & kitchen rough-in distribution",
                        quantity = qty.pprSupplyPipes20_25mm,
                        unit = "lengths",
                        unitPrice = rate(rates, "plumb_ppr_20_25_len") * pipeMult
                    ),
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "PN20 PPR Main Riser Pipes 32mm (4m)",
                        specification = "Overhead tank drop & pressure distribution (${qty.storeysCount} storey)",
                        quantity = qty.pprRiserPipes32mm,
                        unit = "lengths",
                        unitPrice = rate(rates, "plumb_ppr_32_riser") * pipeMult
                    ),
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "50mm / 75mm / 110mm Heavy PVC Waste & Soil Pipes",
                        specification = "WC soil stacks, floor drains & vent risers",
                        quantity = qty.pvcWasteSoilPipes,
                        unit = "lengths",
                        unitPrice = rate(rates, "plumb_pvc_waste_soil") * pipeMult
                    )
                )
            )
        }

        items.add(
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = "Brass Gate Valves, PPR Elbows, Tees & Tangit Gum",
                specification = "Pressure manifolds, floor traps & jointing consumables",
                quantity = qty.brassValvesAndFittingsSets,
                unit = "sets",
                unitPrice = rate(rates, "plumb_brass_fittings_set")
            )
        )

        if (qty.wcAndBasinSets > 0.0) {
            items.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Ceramic WC Closet, Washbasin, Shower & Tap Mixers",
                    specification = "Complete bathroom sanitary package (${qty.bathroomsCount} bathrooms)",
                    quantity = qty.wcAndBasinSets,
                    unit = "sets",
                    unitPrice = rate(rates, "plumb_wc_basin_set")
                )
            )
            if (qty.kitchensCount > 0) {
                items.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Stainless Double-Bowl Kitchen Sink & Mixer Tap",
                        specification = "Includes bottle trap, flexible waste & angle valves",
                        quantity = qty.kitchensCount.toDouble(),
                        unit = "sets",
                        unitPrice = rate(rates, "plumb_kitchen_sink_set")
                    )
                )
            }
        }

        if (qty.waterHeatersCount > 0.0) {
            items.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Electric Water Heater (15L-30L) + Pressure Relief",
                    specification = "Bathroom hot water supply units",
                    quantity = qty.waterHeatersCount,
                    unit = "units",
                    unitPrice = rate(rates, "plumb_water_heater_15l")
                )
            )
        }

        if (qty.overheadTankUnits > 0.0) {
            items.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = config.tankCapacity.label,
                    specification = "Includes brass tank connectors, overflow & ball gauge",
                    quantity = qty.overheadTankUnits,
                    unit = "unit",
                    unitPrice = rate(rates, "plumb_tank_2000l") * config.tankCapacity.priceMultiplier
                )
            )
            items.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "1HP Surface Booster Pump + Float Switch & Check Valve",
                    specification = "Automatic borehole-to-overhead tank pumping kit",
                    quantity = qty.boosterPumpSets,
                    unit = "set",
                    unitPrice = rate(rates, "plumb_booster_pump")
                )
            )
        }

        if (qty.inspectionChamberSets > 0.0) {
            items.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Inspection Chambers & Septic/Soakaway Tie-In",
                    specification = "External manhole covers, 110mm bends & sealing",
                    quantity = qty.inspectionChamberSets,
                    unit = "points",
                    unitPrice = rate(rates, "plumb_chamber_set")
                )
            )
        }

        val laborMult = when (config.approach) {
            PlumbingApproach.FULL_FIRST_AND_SECOND_FIX -> 1.0
            PlumbingApproach.FIRST_FIX_ROUGH_IN_ONLY -> 0.55
            PlumbingApproach.SECOND_FIX_SANITARY_AND_TANK -> 0.50
        }
        val computedLabor = customLaborFee ?: (qty.totalWetPoints * rate(rates, "plumb_labor_per_point") * laborMult)
        val stages = buildStages(
            startDateEpoch = startDateEpoch,
            specs = when (config.approach) {
                PlumbingApproach.FIRST_FIX_ROUGH_IN_ONLY -> listOf(
                    Triple("Wall Chasing, PVC Drainage & Floor Drains", max(2, qty.bathroomsCount), 50),
                    Triple("PPR Hot-Fusion Piping & 6-Bar Pressure Test", max(2, qty.bathroomsCount), 50)
                )
                PlumbingApproach.SECOND_FIX_SANITARY_AND_TANK -> listOf(
                    Triple("Overhead Tank & Booster Pump Commissioning", 1, 35),
                    Triple("WC, Basins, Mixers & Water Heater Mounting", max(2, qty.bathroomsCount), 65)
                )
                else -> listOf(
                    Triple("First-Fix Chasing, PPR Piping & Drainage Stacks", max(2, qty.bathroomsCount + 1), 40),
                    Triple("Septic Inspection Chambers & Tank/Pump Rigging", max(1, qty.storeysCount), 25),
                    Triple("Sanitary Wares, Heaters & Final Leak Test", max(2, qty.bathroomsCount), 35)
                )
            }
        )

        val dimSummary = "${qty.bathroomsCount} Bathroom(s) • ${qty.kitchensCount} Kitchen/Utility • ${qty.storeysCount} Storey(s) • ${qty.totalWetPoints} Wet Points"

        return CalculatedQuoteDraft(
            tradeType = TradeType.PLUMBING,
            executionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            scopeSummary = "${config.approach.label} • ${config.pipeGrade.label}",
            dimensionSummary = dimSummary,
            lineItems = items,
            stages = stages,
            workerCount = workerCount,
            laborFee = computedLabor,
            logisticsFee = logisticsFee
        )
    }

    fun calculateSolar(
        config: SolarConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int = TradeType.SOLAR.defaultWorkers,
        customLaborFee: Double? = null,
        logisticsFee: Double = 25000.0
    ): CalculatedQuoteDraft {
        val qty = MaterialQuantityEstimator.estimateSolarQuantities(config)
        val items = mutableListOf<LineItemDraft>()

        if (qty.inverterUnits > 0) {
            items.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = config.inverterCapacity.label,
                    specification = "Pure sine-wave MPPT hybrid inverter w/ AC/Solar charger",
                    quantity = qty.inverterUnits.toDouble(),
                    unit = "unit",
                    unitPrice = rate(rates, config.inverterCapacity.rateKey)
                )
            )
        }
        if (qty.batteryCount > 0) {
            items.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = config.batteryType.label,
                    specification = "Storage bank sized for ${config.inverterCapacity.label.substringBefore(" ")}",
                    quantity = qty.batteryCount.toDouble(),
                    unit = "units",
                    unitPrice = rate(rates, config.batteryType.rateKey)
                )
            )
        }
        if (qty.panelCount > 0) {
            items.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = config.panelWattage.label,
                    specification = "Total array power: ${fmt(qty.totalSolarWatts / 1000.0)} kWp",
                    quantity = qty.panelCount.toDouble(),
                    unit = "panels",
                    unitPrice = rate(rates, config.panelWattage.rateKey)
                )
            )
            items.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Aluminum Roof Mounting Rails, Clamps & L-Feet",
                    specification = "Rust-free roof anchoring for ${qty.panelCount} panels",
                    quantity = qty.aluminumRailSets,
                    unit = "2-panel sets",
                    unitPrice = rate(rates, "solar_roof_rail_set")
                )
            )
            items.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "6mm² Twin Solar PV DC Cable",
                    specification = "UV-resistant roof-to-inverter solar string feed",
                    quantity = qty.pvTwinCable6mmMeters,
                    unit = "meters",
                    unitPrice = rate(rates, "solar_pv_cable_6mm_m")
                )
            )
        }
        if (qty.batteryCable25mmMeters > 0.0) {
            items.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "25mm² Pure Copper Battery Interconnect Cables + Lugs",
                    specification = "Crimped heavy-duty DC bus & inverter links",
                    quantity = qty.batteryCable25mmMeters,
                    unit = "meters",
                    unitPrice = rate(rates, "solar_batt_cable_25mm_m")
                )
            )
        }
        if (qty.protectionAndEarthingSets > 0.0) {
            items.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "DC/AC Breakers, Dual SPD Surge Arrestor, MC4 & Earth Kit",
                    specification = "PV isolator, AC changeover bypass, thunder arrestor & earth rod",
                    quantity = qty.protectionAndEarthingSets,
                    unit = "kit",
                    unitPrice = rate(rates, "solar_protection_spd_kit")
                )
            )
        }
        if (qty.batteryRackUnits > 0.0) {
            items.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Steel Battery Stand / Wall-Mount Enclosure",
                    specification = "Ventilated rack for ${qty.batteryCount} battery unit(s)",
                    quantity = qty.batteryRackUnits,
                    unit = "unit",
                    unitPrice = rate(rates, "solar_battery_rack")
                )
            )
        }

        val kvaScale = when (config.inverterCapacity) {
            SolarInverterCapacity.KVA_1_5_12V -> 0.70
            SolarInverterCapacity.KVA_3_5_24V -> 0.90
            SolarInverterCapacity.KVA_5_0_48V -> 1.15
            SolarInverterCapacity.KVA_10_0_48V -> 1.85
        }
        val approachMult = when (config.approach) {
            SolarApproach.COMPLETE_HYBRID_SOLAR_SYSTEM -> 1.0
            SolarApproach.INVERTER_BATTERY_BACKUP_ONLY -> 0.58
            SolarApproach.SOLAR_PANEL_ARRAY_UPGRADE -> 0.65
        }
        val computedLabor = customLaborFee ?: (rate(rates, "solar_labor_base") * kvaScale * approachMult)
        val stages = buildStages(
            startDateEpoch = startDateEpoch,
            specs = when (config.approach) {
                SolarApproach.INVERTER_BATTERY_BACKUP_ONLY -> listOf(
                    Triple("Inverter & Battery Rack Mounting", 1, 50),
                    Triple("DB Essential Load Separation & Backup Test", 1, 50)
                )
                SolarApproach.SOLAR_PANEL_ARRAY_UPGRADE -> listOf(
                    Triple("Roof Rail Layout & Solar Panel Installation", 1, 55),
                    Triple("PV String Termination, SPD Protection & Charge Test", 1, 45)
                )
                else -> listOf(
                    Triple("Roof Survey, Rail Anchoring & Panel Mounting", 1, 35),
                    Triple("Inverter, Battery Bank, DC/AC SPD & Earthing Wiring", 1, 40),
                    Triple("Essential Circuit Separation & Load Commissioning", 1, 25)
                )
            }
        )

        val dimSummary = buildString {
            if (qty.inverterUnits > 0) append("${config.inverterCapacity.label.substringBefore(" ")} Inverter")
            if (qty.batteryCount > 0) append(" • ${qty.batteryCount}× ${config.batteryType.unitDesc}")
            if (qty.panelCount > 0) append(" • ${qty.panelCount}× ${config.panelWattage.watts}W Panels (${fmt(qty.totalSolarWatts / 1000.0)}kWp)")
        }

        return CalculatedQuoteDraft(
            tradeType = TradeType.SOLAR,
            executionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            scopeSummary = config.approach.label,
            dimensionSummary = dimSummary.ifBlank { "Solar Configuration" },
            lineItems = items,
            stages = stages,
            workerCount = workerCount,
            laborFee = computedLabor,
            logisticsFee = logisticsFee
        )
    }

    // -------------------------------------------------------------------------
    // LABOR-ONLY CALCULATION (CLIENT SUPPLIES MATERIALS) — ALL 7 VERTICALS
    // -------------------------------------------------------------------------

    fun calculateLaborOnly(
        tradeType: TradeType,
        aluminumConfig: AluminumConfig,
        weldingConfig: WeldingConfig,
        blockworkConfig: BlockworkConfig,
        roofingWoodConfig: RoofingWoodConfig,
        electricalConfig: ElectricalConfig,
        plumbingConfig: PlumbingConfig,
        solarConfig: SolarConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int,
        customLaborFee: Double? = null,
        logisticsFee: Double,
        includeMinorConsumables: Boolean
    ): CalculatedQuoteDraft {
        val fullDraft = when (tradeType) {
            TradeType.ALUMINUM -> calculateAluminum(aluminumConfig, rates, startDateEpoch, workerCount, null, logisticsFee)
            TradeType.WELDING -> calculateWelding(weldingConfig, rates, startDateEpoch, workerCount, null, logisticsFee)
            TradeType.BLOCKWORK -> calculateBlockwork(blockworkConfig, rates, startDateEpoch, workerCount, null, logisticsFee)
            TradeType.ROOFING_WOOD -> calculateRoofingWood(roofingWoodConfig, rates, startDateEpoch, workerCount, null, logisticsFee)
            TradeType.ELECTRICAL -> calculateElectrical(electricalConfig, rates, startDateEpoch, workerCount, null, logisticsFee)
            TradeType.PLUMBING -> calculatePlumbing(plumbingConfig, rates, startDateEpoch, workerCount, null, logisticsFee)
            TradeType.SOLAR -> calculateSolar(solarConfig, rates, startDateEpoch, workerCount, null, logisticsFee)
        }

        val checklist = fullDraft.lineItems
            .filter { it.category == LineItemCategory.MATERIAL || it.category == LineItemCategory.DAMAGES_PLUS }
            .map { "${fmt(it.quantity)} ${it.unit} — ${it.name}" }

        val items = mutableListOf<LineItemDraft>()

        if (includeMinorConsumables) {
            items.add(buildMinorSiteConsumablesItem(tradeType))
        }

        val rawLaborItems = buildItemizedLaborSchedule(
            tradeType = tradeType,
            aluminumConfig = aluminumConfig,
            weldingConfig = weldingConfig,
            blockworkConfig = blockworkConfig,
            roofingWoodConfig = roofingWoodConfig,
            electricalConfig = electricalConfig,
            plumbingConfig = plumbingConfig,
            solarConfig = solarConfig,
            rates = rates
        )

        val rawLaborTotal = rawLaborItems.sumOf { it.totalPrice }.coerceAtLeast(1.0)
        val finalLaborItems = if (customLaborFee != null) {
            val factor = customLaborFee.coerceAtLeast(0.0) / rawLaborTotal
            rawLaborItems.map { it.copy(unitPrice = kotlin.math.round(it.unitPrice * factor)) }
        } else rawLaborItems

        items.addAll(finalLaborItems)
        val totalLabor = finalLaborItems.sumOf { it.totalPrice }

        return CalculatedQuoteDraft(
            tradeType = tradeType,
            executionMode = QuoteExecutionMode.LABOR_ONLY,
            scopeSummary = "LABOR-ONLY WORKMANSHIP (Client Supplies All Materials) • ${fullDraft.scopeSummary}",
            dimensionSummary = fullDraft.dimensionSummary,
            lineItems = items,
            stages = fullDraft.stages,
            workerCount = workerCount,
            laborFee = totalLabor,
            logisticsFee = logisticsFee,
            blockDamageSummary = if (tradeType == TradeType.BLOCKWORK) fullDraft.blockDamageSummary else null,
            clientSuppliedChecklist = checklist
        )
    }

    private fun buildItemizedLaborSchedule(
        tradeType: TradeType,
        aluminumConfig: AluminumConfig,
        weldingConfig: WeldingConfig,
        blockworkConfig: BlockworkConfig,
        roofingWoodConfig: RoofingWoodConfig,
        electricalConfig: ElectricalConfig,
        plumbingConfig: PlumbingConfig,
        solarConfig: SolarConfig,
        rates: Map<String, Double>
    ): List<LineItemDraft> = when (tradeType) {
        TradeType.ALUMINUM -> {
            val qty = MaterialQuantityEstimator.estimateAluminumFrameQuantities(aluminumConfig)
            val baseRate = rate(rates, "alum_labor_per_unit")
            buildList {
                add(
                    LineItemDraft(
                        category = LineItemCategory.LABOR,
                        name = "Workmanship: Precision Profile Cutting & Mitre Assembly",
                        specification = "${aluminumConfig.subtype.label} • Client profiles verified before cut",
                        quantity = qty.totalUnits.toDouble(),
                        unit = "units",
                        unitPrice = baseRate * 0.45
                    )
                )
                add(
                    LineItemDraft(
                        category = LineItemCategory.LABOR,
                        name = "Workmanship: Glazing, Roller & Lockset Fabrication",
                        specification = "Beading, gasket seating & sash hardware fitting",
                        quantity = qty.totalUnits.toDouble(),
                        unit = "units",
                        unitPrice = baseRate * 0.25
                    )
                )
                if (aluminumConfig.includeMosquitoNet) {
                    add(
                        LineItemDraft(
                            category = LineItemCategory.LABOR,
                            name = "Workmanship: Mosquito Net Framing & Meshing",
                            specification = "Net sash assembly & spline tensioning",
                            quantity = qty.totalUnits.toDouble(),
                            unit = "units",
                            unitPrice = baseRate * 0.15
                        )
                    )
                }
                add(
                    LineItemDraft(
                        category = LineItemCategory.LABOR,
                        name = "Workmanship: On-Site Anchoring & Weather Silicone Sealing",
                        specification = "Plumb alignment, wall plugging & waterproof sealing",
                        quantity = qty.totalUnits.toDouble(),
                        unit = "units",
                        unitPrice = baseRate * 0.30
                    )
                )
            }
        }

        TradeType.WELDING -> {
            val qty = MaterialQuantityEstimator.estimateWeldingQuantities(weldingConfig)
            val baseRate = rate(rates, "weld_labor_per_unit")
            listOf(
                LineItemDraft(
                    category = LineItemCategory.LABOR,
                    name = "Workmanship: Steel Marking, Cutting & Jig Square-Alignment",
                    specification = "${weldingConfig.subtype.label} • Client steel & sheet prep",
                    quantity = qty.totalUnits.toDouble(),
                    unit = "units",
                    unitPrice = baseRate * 0.30
                ),
                LineItemDraft(
                    category = LineItemCategory.LABOR,
                    name = "Workmanship: Full Structural Arc Welding & Grinding Finish",
                    specification = "Infill bars @ ${weldingConfig.barSpacingMm.toInt()}mm & smooth weld dressing",
                    quantity = qty.totalUnits.toDouble(),
                    unit = "units",
                    unitPrice = baseRate * 0.40
                ),
                LineItemDraft(
                    category = LineItemCategory.LABOR,
                    name = "Workmanship: Primer/Paint Spray & Site Anchoring/Track Fixing",
                    specification = "Gate pillar concreting, hinge/roller & lock commissioning",
                    quantity = qty.totalUnits.toDouble(),
                    unit = "units",
                    unitPrice = baseRate * 0.30
                )
            )
        }

        TradeType.BLOCKWORK -> {
            val qty = MaterialQuantityEstimator.estimateBlockworkQuantities(blockworkConfig)
            val perBlock = rate(rates, "mason_labor_per_block")
            buildList {
                add(
                    LineItemDraft(
                        category = LineItemCategory.LABOR,
                        name = "Workmanship: Sandcrete Block Laying & Plumb Alignment",
                        specification = "Foundation (${qty.foundationBlocks}) + Superstructure (${qty.superstructureBlocks}) net blocks",
                        quantity = qty.netBlocksRequired.toDouble(),
                        unit = "blocks",
                        unitPrice = perBlock
                    )
                )
                if (blockworkConfig.approach != BlockworkApproach.MASONRY_LAYING_ONLY && blockworkConfig.includeFootingConcreteAndLintel) {
                    add(
                        LineItemDraft(
                            category = LineItemCategory.LABOR,
                            name = "Workmanship: Strip Footing / Lintel Iron-Bending & Pouring",
                            specification = "Carpentry formwork boards & concrete compaction along ${fmt(qty.totalWallRunMeters)}m",
                            quantity = qty.totalWallRunMeters,
                            unit = "meters",
                            unitPrice = 1150.0
                        )
                    )
                }
                if (blockworkConfig.approach == BlockworkApproach.FULL_BLOCKWORK_WITH_PLASTERING) {
                    val renderArea = max(qty.netSuperstructureAreaSqM * 2.0, qty.foundationWallAreaSqM).coerceAtLeast(10.0)
                    add(
                        LineItemDraft(
                            category = LineItemCategory.LABOR,
                            name = "Workmanship: 12mm Two-Face Sand-Cement Wall Plastering",
                            specification = "Leveling screeds & sponge smooth finish",
                            quantity = renderArea,
                            unit = "m²",
                            unitPrice = 1800.0
                        )
                    )
                }
            }
        }

        TradeType.ROOFING_WOOD -> {
            val qty = MaterialQuantityEstimator.estimateRoofingWoodQuantities(roofingWoodConfig)
            val basePerSqm = rate(rates, "carpenter_labor_sqm")
            val area = qty.roofSlopeAreaSqM.coerceAtLeast(10.0)
            buildList {
                if (roofingWoodConfig.approach != RoofingApproach.RE_ROOF_SHEETS_ONLY) {
                    add(
                        LineItemDraft(
                            category = LineItemCategory.LABOR,
                            name = "Workmanship: Timber Treatment, Wall Plate & Ceiling Noggins",
                            specification = "Client hardwood treated & anchored (${qty.trussCount} bay layout)",
                            quantity = qty.planAreaSqM.coerceAtLeast(10.0),
                            unit = "m²",
                            unitPrice = basePerSqm * 0.35
                        )
                    )
                    add(
                        LineItemDraft(
                            category = LineItemCategory.LABOR,
                            name = "Workmanship: Truss Erection, Rafters, Purlins & Fascia",
                            specification = "${roofingWoodConfig.scope.label} @ ${roofingWoodConfig.pitchDegrees.toInt()}° pitch",
                            quantity = area,
                            unit = "m²",
                            unitPrice = basePerSqm * 0.40
                        )
                    )
                }
                if (roofingWoodConfig.scope != RoofingScope.CEILING_WOODWORK_ONLY) {
                    add(
                        LineItemDraft(
                            category = LineItemCategory.LABOR,
                            name = "Workmanship: Roofing Sheet Laying, Ridge Caps & Sealing",
                            specification = "${roofingWoodConfig.sheetType.label} fastening & alignment",
                            quantity = area,
                            unit = "m²",
                            unitPrice = basePerSqm * (if (roofingWoodConfig.approach == RoofingApproach.RE_ROOF_SHEETS_ONLY) 0.50 else 0.30)
                        )
                    )
                }
            }
        }

        TradeType.ELECTRICAL -> {
            val qty = MaterialQuantityEstimator.estimateElectricalQuantities(electricalConfig)
            val basePt = rate(rates, "elec_labor_per_point")
            val phaseMult = if (electricalConfig.phase == ElectricalPhase.THREE_PHASE) 1.15 else 1.0
            buildList {
                add(
                    LineItemDraft(
                        category = LineItemCategory.LABOR,
                        name = "Workmanship: First-Fix Wall Chasing, Piping & Knockout Boxes",
                        specification = "20mm/25mm conduit & draw-wire preparation",
                        quantity = qty.totalPointsCount.toDouble(),
                        unit = "points",
                        unitPrice = basePt * 0.38 * phaseMult
                    )
                )
                if (electricalConfig.approach != ElectricalApproach.CONCEALED_CONDUIT_PIPING_ONLY) {
                    add(
                        LineItemDraft(
                            category = LineItemCategory.LABOR,
                            name = "Workmanship: Second-Fix Cable Pulling, DB & Changeover Dressing",
                            specification = "${electricalConfig.phase.dbWaysLabel} circuit termination & copper earthing",
                            quantity = qty.totalPointsCount.toDouble(),
                            unit = "points",
                            unitPrice = basePt * 0.37 * phaseMult
                        )
                    )
                    add(
                        LineItemDraft(
                            category = LineItemCategory.LABOR,
                            name = "Workmanship: Switches, Sockets, Light Fittings & Megger Test",
                            specification = "Plate leveling, AC spur connection & final polarity test",
                            quantity = qty.totalPointsCount.toDouble(),
                            unit = "points",
                            unitPrice = basePt * 0.25 * phaseMult
                        )
                    )
                }
            }
        }

        TradeType.PLUMBING -> {
            val qty = MaterialQuantityEstimator.estimatePlumbingQuantities(plumbingConfig)
            val basePt = rate(rates, "plumb_labor_per_point")
            buildList {
                if (plumbingConfig.approach != PlumbingApproach.SECOND_FIX_SANITARY_AND_TANK) {
                    add(
                        LineItemDraft(
                            category = LineItemCategory.LABOR,
                            name = "Workmanship: Wall Chasing, PPR Fusion & PVC Drainage Rough-In",
                            specification = "${qty.bathroomsCount} bathroom(s) + ${qty.kitchensCount} kitchen + 6-bar pressure test",
                            quantity = qty.totalWetPoints.toDouble(),
                            unit = "points",
                            unitPrice = basePt * 0.50
                        )
                    )
                }
                if (plumbingConfig.approach != PlumbingApproach.FIRST_FIX_ROUGH_IN_ONLY) {
                    add(
                        LineItemDraft(
                            category = LineItemCategory.LABOR,
                            name = "Workmanship: Sanitary Wares, Mixers & Water Heater Mounting",
                            specification = "WC closets, basins, sink & angle valve sealing",
                            quantity = qty.totalWetPoints.toDouble(),
                            unit = "points",
                            unitPrice = basePt * 0.38
                        )
                    )
                    if (plumbingConfig.includeOverheadTankAndPump) {
                        add(
                            LineItemDraft(
                                category = LineItemCategory.LABOR,
                                name = "Workmanship: Overhead Tank Rigging & 1HP Booster Pump Plumbing",
                                specification = "Float switch wiring, check-valve & borehole feeder tie-in",
                                quantity = 1.0,
                                unit = "system",
                                unitPrice = 32000.0
                            )
                        )
                    }
                }
            }
        }

        TradeType.SOLAR -> {
            val qty = MaterialQuantityEstimator.estimateSolarQuantities(solarConfig)
            val kvaBase = rate(rates, "solar_labor_base") * when (solarConfig.inverterCapacity) {
                SolarInverterCapacity.KVA_1_5_12V -> 0.70
                SolarInverterCapacity.KVA_3_5_24V -> 0.90
                SolarInverterCapacity.KVA_5_0_48V -> 1.15
                SolarInverterCapacity.KVA_10_0_48V -> 1.85
            }
            buildList {
                if (qty.panelCount > 0) {
                    add(
                        LineItemDraft(
                            category = LineItemCategory.LABOR,
                            name = "Workmanship: Roof Rail Anchoring & PV Panel String Mounting",
                            specification = "Alignment, roof flashing & 6mm² twin PV string routing",
                            quantity = qty.panelCount.toDouble(),
                            unit = "panels",
                            unitPrice = max(5500.0, (kvaBase * 0.40) / qty.panelCount)
                        )
                    )
                }
                if (qty.inverterUnits > 0) {
                    add(
                        LineItemDraft(
                            category = LineItemCategory.LABOR,
                            name = "Workmanship: Inverter, Battery Bank & DC/AC SPD Wiring",
                            specification = "${solarConfig.inverterCapacity.label.substringBefore(" ")} termination, lug crimping & earthing",
                            quantity = 1.0,
                            unit = "system",
                            unitPrice = kvaBase * 0.45
                        )
                    )
                    add(
                        LineItemDraft(
                            category = LineItemCategory.LABOR,
                            name = "Workmanship: Essential Load Separation & System Commissioning",
                            specification = "DB changeover isolation, BMS sync & full load backup test",
                            quantity = 1.0,
                            unit = "test",
                            unitPrice = kvaBase * 0.20
                        )
                    )
                }
            }
        }
    }

    private fun buildMinorSiteConsumablesItem(tradeType: TradeType): LineItemDraft {
        val (name, spec, price) = when (tradeType) {
            TradeType.ALUMINUM -> Triple("Minor Site Consumables (Wall Plugs, Rivets & Silicone)", "Provided by artisan alongside client aluminum/glass", 12500.0)
            TradeType.WELDING -> Triple("Minor Site Consumables (Fastener Bolts, Primer & Masking)", "Provided by welder alongside client steel", 14500.0)
            TradeType.BLOCKWORK -> Triple("Minor Site Consumables (Mason Line, Plumb & Binding Ties)", "Site setting-out & tie consumables", 9500.0)
            TradeType.ROOFING_WOOD -> Triple("Minor Site Consumables (Cap Washers, Silicone & Chalk Line)", "Fastener accessories during erection", 11000.0)
            TradeType.ELECTRICAL -> Triple("Minor Site Consumables (Insulation Tape, Cable Ties, Screws & Draw Wire)", "Termination & fixing sundry consumables", 12000.0)
            TradeType.PLUMBING -> Triple("Minor Site Consumables (PTFE Thread Tape, Tangit Gum & Clips)", "Joint sealing sundries", 11500.0)
            TradeType.SOLAR -> Triple("Minor Site Consumables (MC4 Connectors, Cable Ties, Rawl Bolts & Ferrule)", "Roof waterproof & DC termination sundries", 16000.0)
        }
        return LineItemDraft(
            category = LineItemCategory.MATERIAL,
            name = name,
            specification = spec,
            quantity = 1.0,
            unit = "lot",
            unitPrice = price
        )
    }

    // -------------------------------------------------------------------------
    // MAINTENANCE & REPAIRS SECTION — EVERY VERTICAL
    // -------------------------------------------------------------------------

    fun calculateMaintenance(
        tradeType: TradeType,
        config: MaintenanceConfig,
        startDateEpoch: Long,
        workerCount: Int = 2,
        customLaborFee: Double? = null,
        logisticsFee: Double = 15000.0
    ): CalculatedQuoteDraft {
        val allTradeTasks = MaintenanceCatalog.tasksForTrade(tradeType)
        val selectedIds = config.selectedTaskIds.ifEmpty { MaintenanceCatalog.defaultSelectedIds(tradeType) }
        val activeTasks = allTradeTasks.filter { it.id in selectedIds }.ifEmpty { allTradeTasks.take(2) }
        val points = config.unitsOrPointsCount.coerceAtLeast(1)

        val items = mutableListOf<LineItemDraft>()

        if (config.includeReplacementParts) {
            activeTasks.forEach { task ->
                items.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Spares / Repair Kit: ${task.title}",
                        specification = task.description,
                        quantity = points.toDouble(),
                        unit = task.unitLabel,
                        unitPrice = task.defaultPartsPriceNgn
                    )
                )
            }
        }

        val rawLaborItems = activeTasks.map { task ->
            LineItemDraft(
                category = LineItemCategory.LABOR,
                name = "Servicing & Repair Labor: ${task.title}",
                specification = "${config.urgency.label} • ${task.description}",
                quantity = points.toDouble(),
                unit = task.unitLabel,
                unitPrice = kotlin.math.round(task.defaultLaborPerPointNgn * config.urgency.laborMultiplier)
            )
        }

        val rawLaborSum = rawLaborItems.sumOf { it.totalPrice }.coerceAtLeast(1.0)
        val finalLaborItems = if (customLaborFee != null) {
            val scale = customLaborFee.coerceAtLeast(0.0) / rawLaborSum
            rawLaborItems.map { it.copy(unitPrice = kotlin.math.round(it.unitPrice * scale)) }
        } else rawLaborItems

        items.addAll(finalLaborItems)
        val totalLabor = finalLaborItems.sumOf { it.totalPrice }

        val stages = buildStages(
            startDateEpoch = startDateEpoch,
            specs = listOf(
                Triple("Site Fault Inspection & Root-Cause Isolation", 1, 35),
                Triple("Component Repair / Replacement & Servicing", 1, 45),
                Triple("Load/Leak Testing & Maintenance Sign-Off", 1, 20)
            )
        )

        val partsStatus = if (config.includeReplacementParts) "Incl. Replacement Spares" else "Diagnostics & Servicing Labor Only"
        val faultNote = config.faultDescription.trim().takeIf { it.isNotBlank() }?.let { " • Fault: $it" }.orEmpty()

        return CalculatedQuoteDraft(
            tradeType = tradeType,
            executionMode = QuoteExecutionMode.MAINTENANCE,
            scopeSummary = "MAINTENANCE & REPAIRS (${config.urgency.label}) • $partsStatus",
            dimensionSummary = "${activeTasks.size} Service Scope(s) × $points Unit(s)/Point(s)$faultNote",
            lineItems = items,
            stages = stages,
            workerCount = workerCount,
            laborFee = totalLabor,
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
