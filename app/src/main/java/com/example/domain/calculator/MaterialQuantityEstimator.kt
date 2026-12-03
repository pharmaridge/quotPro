package com.example.domain.calculator

import com.example.domain.model.*
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.tan

/**
 * Pure Kotlin geometric and material quantity estimation utility for Nigerian construction trades:
 * 1. Blockwork & Masonry
 * 2. Roofing Woodwork & Sheets
 * 3. Aluminum Frames & Glazing
 * 4. Welding & Metal Works
 * 5. Electrical Installations
 * 6. Plumbing & Waterworks
 * 7. Solar & Inverter Systems
 */
object MaterialQuantityEstimator {

    const val BLOCKS_PER_SQ_METER = 10.0
    const val BLOCKS_PER_CEMENT_BAG = 48.0

    fun toMeters(value: Double, unit: DimensionUnit): Double = unit.toMeters(value).coerceAtLeast(0.0)

    fun convertUnit(value: Double, from: DimensionUnit, to: DimensionUnit): Double {
        return to.fromMeters(from.toMeters(value))
    }

    fun rectAreaSqMeters(width: Double, widthUnit: DimensionUnit, height: Double, heightUnit: DimensionUnit): Double {
        return toMeters(width, widthUnit) * toMeters(height, heightUnit)
    }

    fun rectPerimeterMeters(width: Double, widthUnit: DimensionUnit, height: Double, heightUnit: DimensionUnit): Double {
        return 2.0 * (toMeters(width, widthUnit) + toMeters(height, heightUnit))
    }

    fun fullLengthsNeeded(
        netLinearMeters: Double,
        standardLengthMeters: Double,
        wastagePercent: Double,
        minimumLengths: Double = 1.0
    ): Double {
        val factor = 1.0 + (wastagePercent.coerceAtLeast(0.0) / 100.0)
        val stdLen = standardLengthMeters.coerceAtLeast(1.0)
        return ceil((netLinearMeters.coerceAtLeast(0.0) * factor) / stdLen).coerceAtLeast(minimumLengths)
    }

    fun estimateBlockworkQuantities(config: BlockworkConfig): BlockworkQuantityResult {
        val totalWallRunM = config.wallSegments.sumOf { it.totalLengthMeters }.coerceAtLeast(1.0)
        val foundationH = toMeters(config.foundationDepth, config.foundationDepthUnit)
        val superH = toMeters(config.superstructureHeight, config.superstructureHeightUnit)

        val foundationArea = if (config.scope.includesFoundation) totalWallRunM * foundationH else 0.0
        val grossSuperArea = if (config.scope.includesSuperstructure) totalWallRunM * superH else 0.0
        val netSuperArea = if (config.scope.includesSuperstructure) {
            (grossSuperArea - config.openingsDeductionSqM).coerceAtLeast(0.0)
        } else 0.0

        val foundationBlocks = ceil(foundationArea * BLOCKS_PER_SQ_METER).toInt()
        val superstructureBlocks = ceil(netSuperArea * BLOCKS_PER_SQ_METER).toInt()
        val netBlocks = (foundationBlocks + superstructureBlocks).coerceAtLeast(1)

        val plusDamagesCount = ceil(netBlocks * (config.plusDamagesPercent.coerceAtLeast(0.0) / 100.0)).toInt()
        val minusDamagesCount = ceil(netBlocks * (config.minusDamagesPercent.coerceAtLeast(0.0) / 100.0)).toInt()
        val grossPurchaseBlocks = netBlocks + plusDamagesCount
        val netUsableAfterBreakage = (grossPurchaseBlocks - minusDamagesCount).coerceAtLeast(0)

        val blocksPerBag = config.mortarMixRatio.blocksPerBag.coerceAtLeast(20.0)
        var cementBags = ceil(netBlocks / blocksPerBag)
        var sharpSandTonnes = ceil(cementBags * 0.14).coerceAtLeast(2.0)
        var graniteTonnes = 0.0
        var rebarLengths = 0.0

        val includeConcreteAndRebar = config.approach != BlockworkApproach.MASONRY_LAYING_ONLY &&
            config.includeFootingConcreteAndLintel

        if (includeConcreteAndRebar) {
            if (config.scope.includesFoundation) {
                val footingVolM3 = totalWallRunM * 0.101
                cementBags += ceil(footingVolM3 * 6.5)
                sharpSandTonnes += ceil(footingVolM3 * 0.75)
                graniteTonnes += ceil(footingVolM3 * 1.15)
            }
            if (config.scope.includesSuperstructure) {
                val lintelVolM3 = totalWallRunM * 0.225 * 0.225
                cementBags += ceil(lintelVolM3 * 7.0)
                sharpSandTonnes += ceil(lintelVolM3 * 0.7)
                graniteTonnes += ceil(lintelVolM3 * 1.1)
                rebarLengths = ceil((totalWallRunM * 4.2) / 12.0).coerceAtLeast(2.0)
            }
        }

        var plasterCement = 0.0
        var plasterSand = 0.0
        if (config.approach == BlockworkApproach.FULL_BLOCKWORK_WITH_PLASTERING) {
            val renderAreaSqM = (netSuperArea * 2.0).coerceAtLeast(foundationArea)
            plasterCement = ceil(renderAreaSqM / 11.5).coerceAtLeast(1.0)
            plasterSand = ceil(plasterCement * 0.16).coerceAtLeast(1.0)
        }

        val bindingWireRolls = if (rebarLengths > 0.0) ceil(rebarLengths / 20.0).coerceAtLeast(1.0) else 0.0

        val summary = BlockDamageSummary(
            netBlocksRequired = netBlocks,
            foundationBlocks = foundationBlocks,
            superstructureBlocks = superstructureBlocks,
            plusDamagesCount = plusDamagesCount,
            minusDamagesCount = minusDamagesCount,
            grossRecommendedPurchase = grossPurchaseBlocks,
            netUsableAfterDamage = netUsableAfterBreakage
        )

        return BlockworkQuantityResult(
            totalWallRunMeters = totalWallRunM,
            foundationDepthMeters = foundationH,
            superstructureHeightMeters = superH,
            foundationWallAreaSqM = foundationArea,
            grossSuperstructureAreaSqM = grossSuperArea,
            netSuperstructureAreaSqM = netSuperArea,
            foundationBlocks = foundationBlocks,
            superstructureBlocks = superstructureBlocks,
            netBlocksRequired = netBlocks,
            plusDamagesBlocks = plusDamagesCount,
            minusDamagesBlocks = minusDamagesCount,
            grossRecommendedPurchaseBlocks = grossPurchaseBlocks,
            netUsableAfterDamagesBlocks = netUsableAfterBreakage,
            cementBags50Kg = cementBags,
            sharpSandTonnes = sharpSandTonnes,
            graniteTonnes = graniteTonnes,
            rebarY12Lengths12m = rebarLengths,
            bindingWireRolls = bindingWireRolls,
            plasterCementBags50Kg = plasterCement,
            plasterSandTonnes = plasterSand,
            damageSummary = summary
        )
    }

    fun estimateRoofingWoodQuantities(config: RoofingWoodConfig): RoofingWoodQuantityResult {
        val widthM = toMeters(config.buildingWidth, config.buildingWidthUnit).coerceAtLeast(1.0)
        val lengthM = toMeters(config.buildingLength, config.buildingLengthUnit).coerceAtLeast(1.0)
        val eavesM = toMeters(config.eavesOverhang, config.eavesOverhangUnit)

        val effectiveW = widthM + 2.0 * eavesM
        val effectiveL = lengthM + 2.0 * eavesM
        val planAreaSqM = effectiveW * effectiveL
        val perimeterM = 2.0 * (widthM + lengthM)
        val timberLen = config.standardTimberLengthMeters.coerceAtLeast(3.0)

        val isReRoofOnly = config.approach == RoofingApproach.RE_ROOF_SHEETS_ONLY
        val isLeanCouple = config.approach == RoofingApproach.CLOSE_COUPLE_RIDGE_BEAM

        val wallPlateLengths = if (isReRoofOnly) 0.0 else fullLengthsNeeded(perimeterM, timberLen, config.wastagePercent, 2.0)
        val nogginLinearM = ((ceil(widthM / 0.6) + 1.0) * lengthM) + ((ceil(lengthM / 0.6) + 1.0) * widthM)
        val nogginLengths = if (isReRoofOnly) 0.0 else fullLengthsNeeded(nogginLinearM, timberLen, config.wastagePercent, 4.0)
        val fasciaLengths = if (isReRoofOnly) 0.0 else fullLengthsNeeded(2.0 * (effectiveW + effectiveL), timberLen, config.wastagePercent, 4.0)

        var slopeFactor = 1.0
        var kingpostHeight = 0.0
        var trussCount = 0
        var lengths2x6 = 0.0
        var lengths2x4 = 0.0
        var lengths2x3 = 0.0
        var roofSlopeArea = planAreaSqM
        var ridgeMeters = 0.0

        if (config.scope != RoofingScope.CEILING_WOODWORK_ONLY) {
            val pitchRad = Math.toRadians(config.pitchDegrees.coerceIn(8.0, 45.0))
            slopeFactor = 1.0 / cos(pitchRad)
            val trusses = (ceil(effectiveL / (config.trussSpacingMm / 1000.0)) + 1.0).coerceAtLeast(3.0)
            trussCount = trusses.toInt()

            val rafterRunPerTruss = effectiveW * slopeFactor
            val tieBeamPerTruss = effectiveW
            val net2x6LinearM = if (isReRoofOnly) {
                0.0
            } else if (isLeanCouple) {
                (trusses * rafterRunPerTruss * config.scope.pitchMultiplierFactor) + (effectiveL * 1.15)
            } else {
                trusses * (rafterRunPerTruss + tieBeamPerTruss) * config.scope.pitchMultiplierFactor
            }
            lengths2x6 = if (isReRoofOnly) 0.0 else fullLengthsNeeded(net2x6LinearM, timberLen, config.wastagePercent, 4.0)

            kingpostHeight = (effectiveW / 2.0) * tan(pitchRad)
            val net2x4LinearM = if (isReRoofOnly) {
                0.0
            } else if (isLeanCouple) {
                trusses * (effectiveW * 0.28)
            } else {
                trusses * (kingpostHeight + effectiveW * 0.65)
            }
            lengths2x4 = if (isReRoofOnly) 0.0 else fullLengthsNeeded(net2x4LinearM, timberLen, config.wastagePercent, 2.0)

            val rafterHalfSlope = (effectiveW / 2.0) * slopeFactor
            val purlinRowsPerSide = ceil(rafterHalfSlope / (config.purlinSpacingMm / 1000.0)).coerceAtLeast(3.0)
            val purlinRowsTotal = if (config.scope == RoofingScope.MONO_PITCH) purlinRowsPerSide else purlinRowsPerSide * 2.0
            val net2x3LinearM = purlinRowsTotal * effectiveL * config.scope.pitchMultiplierFactor * (if (isReRoofOnly) 0.15 else 1.0)
            lengths2x3 = fullLengthsNeeded(net2x3LinearM, timberLen, config.wastagePercent, if (isReRoofOnly) 2.0 else 4.0)

            roofSlopeArea = (planAreaSqM * slopeFactor * config.scope.pitchMultiplierFactor * 1.08 * 10.0).roundToInt() / 10.0
            ridgeMeters = ceil(if (config.scope == RoofingScope.HIP_ROOF) effectiveL + effectiveW else effectiveL)
        }

        val nailBags = ceil(planAreaSqM / (if (isReRoofOnly) 75.0 else 45.0)).coerceAtLeast(1.0)
        val solignumTins = if (isReRoofOnly) 0.0 else ceil(planAreaSqM / 55.0).coerceAtLeast(1.0)

        return RoofingWoodQuantityResult(
            buildingWidthMeters = widthM,
            buildingLengthMeters = lengthM,
            eavesOverhangMeters = eavesM,
            effectiveWidthMeters = effectiveW,
            effectiveLengthMeters = effectiveL,
            planAreaSqM = planAreaSqM,
            perimeterMeters = perimeterM,
            standardTimberLengthMeters = timberLen,
            slopeFactor = slopeFactor,
            kingpostHeightMeters = kingpostHeight,
            trussCount = trussCount,
            wallPlate3x4Lengths = wallPlateLengths,
            ceilingNoggin2x2Lengths = nogginLengths,
            fascia1x12Lengths = fasciaLengths,
            rafterAndTieBeam2x6Lengths = lengths2x6,
            kingpostAndStrut2x4Lengths = lengths2x4,
            purlin2x3Lengths = lengths2x3,
            roofSlopeAreaSqM = roofSlopeArea,
            ridgeAndValleyMeters = ridgeMeters,
            nailBags = nailBags,
            preservativeTins4L = solignumTins
        )
    }

    fun estimateAluminumFrameQuantities(config: AluminumConfig): AluminumFrameQuantityResult {
        val validEntries = config.entries.filter { it.widthMeters > 0 && it.heightMeters > 0 && it.quantity > 0 }
        val totalUnits = validEntries.sumOf { it.quantity }.coerceAtLeast(1)
        val totalPerimeterM = validEntries.sumOf { 2.0 * (it.widthMeters + it.heightMeters) * it.quantity }
        val netGlassArea = validEntries.sumOf { it.areaSqMeters }

        val stdLen = config.standardLengthMeters.coerceAtLeast(4.0)
        val outerLengths = fullLengthsNeeded(totalPerimeterM, stdLen, config.wastagePercent, 1.0)
        val sashNetM = totalPerimeterM * config.subtype.trackMultiplier * 0.65
        val sashLengths = fullLengthsNeeded(sashNetM, stdLen, config.wastagePercent, 1.0)

        val glassAreaWithAllowance = max(((netGlassArea * 1.08) * 10.0).roundToInt() / 10.0, 0.5)

        val netFrameLengths = if (config.includeMosquitoNet) {
            fullLengthsNeeded(totalPerimeterM * 0.6, stdLen, config.wastagePercent, 1.0)
        } else 0.0
        val meshArea = if (config.includeMosquitoNet) {
            max(((netGlassArea * 0.55) * 10.0).roundToInt() / 10.0, 0.5)
        } else 0.0

        return AluminumFrameQuantityResult(
            totalUnits = totalUnits,
            totalPerimeterMeters = totalPerimeterM,
            netGlassAreaSqM = netGlassArea,
            glassAreaWithAllowanceSqM = glassAreaWithAllowance,
            standardProfileLengthMeters = stdLen,
            outerFrameLengths = outerLengths,
            sashAndInterlockLengths = sashLengths,
            mosquitoNetFrameLengths = netFrameLengths,
            mosquitoMeshAreaSqM = meshArea,
            hardwareSets = totalUnits.toDouble(),
            gasketAndSiliconeSets = totalUnits.toDouble()
        )
    }

    fun estimateWeldingQuantities(config: WeldingConfig): WeldingQuantityResult {
        val validEntries = config.entries.filter { it.widthMeters > 0 && it.heightMeters > 0 && it.quantity > 0 }
        val totalUnits = validEntries.sumOf { it.quantity }.coerceAtLeast(1)
        val totalPerimeterM = validEntries.sumOf { 2.0 * (it.widthMeters + it.heightMeters) * it.quantity }
        val totalAreaSqM = validEntries.sumOf { it.areaSqMeters }.coerceAtLeast(0.5)

        val stdLen = config.standardLengthMeters.coerceAtLeast(4.0)
        val spacingM = (config.barSpacingMm / 1000.0).coerceIn(0.06, 0.40)

        val frameScale = when (config.approach) {
            WeldingApproach.HEAVY_CUSTOM_FULL_CLAD -> 1.45
            WeldingApproach.OPEN_GRILLE_LIGHTWEIGHT -> 1.20
            WeldingApproach.REPAIR_REHAB_REWORK -> 0.35
        }
        val frameLengths = fullLengthsNeeded(totalPerimeterM * frameScale, stdLen, config.wastagePercent, 1.0)

        val infillScale = if (config.approach == WeldingApproach.REPAIR_REHAB_REWORK) 0.40 else 1.0
        val infillLinearM = validEntries.sumOf { entry ->
            val vertBars = ceil(entry.widthMeters / spacingM) + 1.0
            val horizBars = max(2.0, ceil(entry.heightMeters / 0.6))
            ((vertBars * entry.heightMeters) + (horizBars * entry.widthMeters)) * entry.quantity
        } * infillScale
        val infillLengths = fullLengthsNeeded(infillLinearM, stdLen, config.wastagePercent, 1.0)

        val includeSheet = config.subtype.includesSheetPanel && config.approach == WeldingApproach.HEAVY_CUSTOM_FULL_CLAD
        val sheetPanels = if (includeSheet) {
            val sheetArea = 2.9768
            val factor = 1.0 + (config.wastagePercent.coerceAtLeast(0.0) / 100.0)
            ceil((totalAreaSqM * 0.65 * factor) / sheetArea).coerceAtLeast(1.0)
        } else 0.0

        val electrodePackets = ceil((frameLengths + infillLengths) / 7.0).coerceAtLeast(1.0)
        val discSets = ceil((totalAreaSqM / 4.0) * (if (config.approach == WeldingApproach.REPAIR_REHAB_REWORK) 1.5 else 1.0)).coerceAtLeast(1.0)
        val paintTins = if (config.includeAntiRustAndPaint) ceil(totalAreaSqM / 6.5).coerceAtLeast(1.0) else 0.0

        return WeldingQuantityResult(
            totalUnits = totalUnits,
            totalPerimeterMeters = totalPerimeterM,
            totalAreaSqM = totalAreaSqM,
            frameLengths = frameLengths,
            infillBarLengths = infillLengths,
            sheetPanelsCount = sheetPanels,
            electrodePackets = electrodePackets,
            discSets = discSets,
            paintTins = paintTins
        )
    }

    fun estimateElectricalQuantities(config: ElectricalConfig): ElectricalQuantityResult {
        val lights = config.lightingPoints.coerceAtLeast(1)
        val sockets = config.socketPoints13A.coerceAtLeast(1)
        val heavy = config.heavyPointsAcHeaterCooker.coerceAtLeast(0)
        val totalPoints = lights + sockets + heavy

        val isPipingOnly = config.approach == ElectricalApproach.CONCEALED_CONDUIT_PIPING_ONLY
        val isSurface = config.approach == ElectricalApproach.SURFACE_TRUNKING_OR_REWIRING

        val conduit20 = if (isSurface) ceil(totalPoints * 0.9) else ceil(totalPoints * 1.8)
        val conduit25 = if (isSurface) ceil((heavy + 4) * 0.8) else ceil((heavy * 1.4 + 8.0) * config.phase.feederMultiplier)
        val boxesPacks = ceil(totalPoints / 16.0).coerceAtLeast(1.0)

        val coils15 = if (isPipingOnly) 0.0 else ceil(lights / 11.0).coerceAtLeast(1.0)
        val coils25 = if (isPipingOnly) 0.0 else ceil(sockets / 8.0).coerceAtLeast(1.0)
        val coils40 = if (isPipingOnly || heavy == 0) 0.0 else ceil((heavy * config.phase.feederMultiplier) / 3.5).coerceAtLeast(1.0)

        val accessoriesCount = if (isPipingOnly) 0 else (sockets + heavy + max(4, lights / 2))
        val fittingsCount = if (isPipingOnly) 0 else lights
        val dbUnits = if (isPipingOnly) 0.0 else 1.0
        val changeoverSets = if (isPipingOnly || (!config.includeChangeoverSwitch && !config.includeCopperEarthingAndSurge)) 0.0 else 1.0

        return ElectricalQuantityResult(
            totalPointsCount = totalPoints,
            lightingPoints = lights,
            socketPoints13A = sockets,
            heavyPoints15A = heavy,
            conduitPipes20mm = conduit20,
            conduitPipes25mm = conduit25,
            knockoutBoxesAndTees = boxesPacks,
            cableCoils1_5mm = coils15,
            cableCoils2_5mm = coils25,
            cableCoils4mm = coils40,
            switchAndSocketAccessories = accessoriesCount,
            lightFittingsCount = fittingsCount,
            distributionBoardUnits = dbUnits,
            changeoverAndEarthingSets = changeoverSets
        )
    }

    fun estimatePlumbingQuantities(config: PlumbingConfig): PlumbingQuantityResult {
        val baths = config.bathroomsCount.coerceAtLeast(1)
        val kitchens = config.kitchensAndUtilityCount.coerceAtLeast(0)
        val storeys = config.storeysCount.coerceAtLeast(1)
        val wetPoints = (baths * 4) + (kitchens * 2)

        val isSecondFixOnly = config.approach == PlumbingApproach.SECOND_FIX_SANITARY_AND_TANK
        val isFirstFixOnly = config.approach == PlumbingApproach.FIRST_FIX_ROUGH_IN_ONLY

        val ppr20_25 = if (isSecondFixOnly) ceil(baths * 1.5) else ceil((baths * 5.5 + kitchens * 3.0) * (1.0 + (storeys - 1) * 0.25))
        val ppr32 = if (isSecondFixOnly) ceil(storeys * 3.0) else ceil(5.0 + storeys * 4.0)
        val pvcWaste = if (isSecondFixOnly) 0.0 else ceil(baths * 4.0 + kitchens * 2.5 + storeys * 3.0)
        val brassSets = ceil((baths + kitchens).toDouble() * 0.75).coerceAtLeast(1.0)

        val wcSets = if (isFirstFixOnly) 0.0 else baths.toDouble()
        val heaters = if (!isFirstFixOnly && config.includeWaterHeaters) baths.toDouble() else 0.0
        val tankUnits = if (!isFirstFixOnly && config.includeOverheadTankAndPump) 1.0 else 0.0
        val pumpSets = if (!isFirstFixOnly && config.includeOverheadTankAndPump) 1.0 else 0.0
        val chambers = if (!isSecondFixOnly && config.includeSepticTieInAndChambers) max(2, baths).toDouble() else 0.0

        return PlumbingQuantityResult(
            bathroomsCount = baths,
            kitchensCount = kitchens,
            storeysCount = storeys,
            totalWetPoints = wetPoints,
            pprSupplyPipes20_25mm = ppr20_25,
            pprRiserPipes32mm = ppr32,
            pvcWasteSoilPipes = pvcWaste,
            brassValvesAndFittingsSets = brassSets,
            wcAndBasinSets = wcSets,
            waterHeatersCount = heaters,
            overheadTankUnits = tankUnits,
            boosterPumpSets = pumpSets,
            inspectionChamberSets = chambers
        )
    }

    fun estimateSolarQuantities(config: SolarConfig): SolarQuantityResult {
        val includePvArray = config.approach != SolarApproach.INVERTER_BATTERY_BACKUP_ONLY
        val includeInverterAndBatt = config.approach != SolarApproach.SOLAR_PANEL_ARRAY_UPGRADE

        val panels = if (includePvArray) config.panelCount.coerceAtLeast(1) else 0
        val totalWatts = panels * config.panelWattage.watts
        val batteries = if (includeInverterAndBatt) config.batteryCount.coerceAtLeast(1) else 0
        val inverters = if (includeInverterAndBatt) 1 else 0

        val railSets = if (panels > 0) ceil(panels / 2.0) else 0.0
        val pvCableM = if (panels > 0) config.panelCableRunMeters.coerceAtLeast(10.0) * (if (panels > 6) 2.0 else 1.0) else 0.0
        val battCableM = if (batteries > 0) ceil(batteries * 1.5 + 3.0) else 0.0
        val protectionSets = if (config.includeDcAcProtectionAndEarthing) 1.0 else 0.0
        val rackUnits = if (includeInverterAndBatt && config.includeSteelBatteryRack && batteries > 0) 1.0 else 0.0

        return SolarQuantityResult(
            panelCount = panels,
            totalSolarWatts = totalWatts,
            batteryCount = batteries,
            inverterUnits = inverters,
            aluminumRailSets = railSets,
            pvTwinCable6mmMeters = pvCableM,
            batteryCable25mmMeters = battCableM,
            protectionAndEarthingSets = protectionSets,
            batteryRackUnits = rackUnits
        )
    }
}
