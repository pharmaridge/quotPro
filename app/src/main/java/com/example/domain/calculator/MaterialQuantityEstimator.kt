// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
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
 * 8. Tiling & Floor Screeding
 * 9. P.O.P. & Suspended Ceilings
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
        val trenchWidthM = toMeters(config.trenchWidth, config.trenchWidthUnit).coerceAtLeast(0.30)
        val superH = toMeters(config.superstructureHeight, config.superstructureHeightUnit)

        val isCustomMode = config.customPhases.isNotEmpty()
        val includeFdnBlocks = if (isCustomMode) {
            BlockworkPhase.FOUNDATION_BLOCKWORK in config.customPhases
        } else {
            config.scope.includesFoundation
        }
        val includeSupBlocks = if (isCustomMode) {
            BlockworkPhase.SUPERSTRUCTURE_BLOCKWORK in config.customPhases
        } else {
            config.scope.includesSuperstructure
        }
        val includeFdnGeometry = if (isCustomMode) {
            BlockworkPhase.SETTING_OUT_DIGGING in config.customPhases ||
                BlockworkPhase.FOOTING_CONCRETE in config.customPhases ||
                includeFdnBlocks
        } else {
            config.scope.includesFoundation
        }
        val includeSupGeometry = if (isCustomMode) {
            includeSupBlocks ||
                BlockworkPhase.LINTEL_BEAM_CONCRETE in config.customPhases ||
                BlockworkPhase.PLASTERING in config.customPhases
        } else {
            config.scope.includesSuperstructure
        }

        val foundationArea = if (includeFdnGeometry) totalWallRunM * foundationH else 0.0
        val trenchCenterLineM = if (includeFdnGeometry) ((totalWallRunM * 100.0).roundToInt() / 100.0) else 0.0
        val trenchExcavationSqM = if (includeFdnGeometry) {
            ((totalWallRunM * (trenchWidthM + foundationH)) * 10.0).roundToInt() / 10.0
        } else 0.0
        val grossSuperArea = if (includeSupGeometry) totalWallRunM * superH else 0.0
        val netSuperArea = if (includeSupGeometry) {
            (grossSuperArea - config.openingsDeductionSqM).coerceAtLeast(0.0)
        } else 0.0

        val foundationBlocks = if (includeFdnBlocks) ceil(foundationArea * BLOCKS_PER_SQ_METER).toInt() else 0
        val superstructureBlocks = if (includeSupBlocks) ceil(netSuperArea * BLOCKS_PER_SQ_METER).toInt() else 0
        val rawBlockSum = foundationBlocks + superstructureBlocks
        val netBlocks = if (isCustomMode) rawBlockSum else rawBlockSum.coerceAtLeast(1)

        val plusDamagesCount = if (netBlocks > 0) {
            ceil(netBlocks * (config.plusDamagesPercent.coerceAtLeast(0.0) / 100.0)).toInt()
        } else 0
        val minusDamagesCount = if (netBlocks > 0) {
            ceil(netBlocks * (config.minusDamagesPercent.coerceAtLeast(0.0) / 100.0)).toInt()
        } else 0
        val grossPurchaseBlocks = netBlocks + plusDamagesCount
        val netUsableAfterBreakage = (grossPurchaseBlocks - minusDamagesCount).coerceAtLeast(0)

        val fdnPlusDamages = when {
            !includeFdnBlocks || netBlocks <= 0 -> 0
            !includeSupBlocks -> plusDamagesCount
            else -> ceil(plusDamagesCount * (foundationBlocks.toDouble() / netBlocks)).toInt().coerceAtMost(plusDamagesCount)
        }
        val supPlusDamages = if (includeSupBlocks && netBlocks > 0) (plusDamagesCount - fdnPlusDamages).coerceAtLeast(0) else 0

        val fdnMinusDamages = when {
            !includeFdnBlocks || netBlocks <= 0 -> 0
            !includeSupBlocks -> minusDamagesCount
            else -> ceil(minusDamagesCount * (foundationBlocks.toDouble() / netBlocks)).toInt().coerceAtMost(minusDamagesCount)
        }
        val supMinusDamages = if (includeSupBlocks && netBlocks > 0) (minusDamagesCount - fdnMinusDamages).coerceAtLeast(0) else 0

        val blocksPerBag = config.mortarMixRatio.blocksPerBag.coerceAtLeast(20.0)
        val fdnMortarCement = if (includeFdnBlocks && foundationBlocks > 0) {
            ceil(foundationBlocks / blocksPerBag)
        } else 0.0
        val fdnMortarSand = if (fdnMortarCement > 0.0) ceil(fdnMortarCement * 0.14).coerceAtLeast(1.0) else 0.0

        val supMortarCement = if (includeSupBlocks && superstructureBlocks > 0) {
            ceil(superstructureBlocks / blocksPerBag)
        } else 0.0
        val supMortarSand = if (supMortarCement > 0.0) ceil(supMortarCement * 0.14).coerceAtLeast(1.0) else 0.0

        var footingCement = 0.0
        var footingSand = 0.0
        var footingGranite = 0.0
        var lintelCement = 0.0
        var lintelSand = 0.0
        var lintelGranite = 0.0
        var rebarY12Lengths = 0.0
        var rebarY8Lengths = 0.0
        var formworkPlanks = 0.0

        val hasCustomFooting = BlockworkPhase.FOOTING_CONCRETE in config.customPhases
        val hasCustomLintel = BlockworkPhase.LINTEL_BEAM_CONCRETE in config.customPhases
        val hasCustomPillars = BlockworkPhase.COLUMNS_PILLARS in config.customPhases
        val hasCustomUpper = BlockworkPhase.UPPER_COURSES_ABOVE_LINTEL in config.customPhases
        val hasCustomPlaster = BlockworkPhase.PLASTERING in config.customPhases

        val includeFootingNow = if (isCustomMode) {
            hasCustomFooting
        } else {
            config.approach != BlockworkApproach.MASONRY_LAYING_ONLY &&
                config.includeFootingConcreteAndLintel &&
                config.scope.includesFoundation
        }
        val includeLintelNow = if (isCustomMode) {
            hasCustomLintel
        } else {
            config.approach != BlockworkApproach.MASONRY_LAYING_ONLY &&
                config.includeFootingConcreteAndLintel &&
                config.scope.includesSuperstructure
        }

        val cementGradeMult = config.concreteMixGrade.cementMultiplier
        if (includeFootingNow) {
            val footingVolM3 = totalWallRunM * trenchWidthM * 0.15
            footingCement = ceil(footingVolM3 * 6.5 * cementGradeMult).coerceAtLeast(2.0)
            footingSand = ceil(footingVolM3 * 0.75).coerceAtLeast(1.0)
            footingGranite = ceil(footingVolM3 * 1.15).coerceAtLeast(1.0)
        }
        if (includeLintelNow) {
            val lintelVolM3 = totalWallRunM * 0.225 * 0.225 * 1.15
            lintelCement = ceil(lintelVolM3 * 7.0 * cementGradeMult).coerceAtLeast(2.0)
            lintelSand = ceil(lintelVolM3 * 0.7).coerceAtLeast(1.0)
            lintelGranite = ceil(lintelVolM3 * 1.1).coerceAtLeast(1.0)
            rebarY12Lengths = ceil((totalWallRunM * 4.2) / 12.0).coerceAtLeast(2.0)
            rebarY8Lengths = ceil((totalWallRunM * 3.8) / 12.0).coerceAtLeast(2.0)
            formworkPlanks = ceil((totalWallRunM * 2.0) / 3.66).coerceAtLeast(4.0)
        }

        // RC Columns / Pillars (225x225mm Nigerian concrete column take-off)
        val pillarCnt = config.pillarCount.coerceAtLeast(1)
        val pillarH = config.pillarHeightMeters.coerceIn(1.5, 6.0)
        val colVolM3 = pillarCnt * 0.225 * 0.225 * pillarH * 1.10
        val colCement = ceil(colVolM3 * 7.2 * cementGradeMult).coerceAtLeast(1.0)
        val colSand = ceil(colVolM3 * 0.72).coerceAtLeast(1.0)
        val colGranite = ceil(colVolM3 * 1.15).coerceAtLeast(1.0)
        val colY12 = ceil((pillarCnt * (pillarH + 0.6) * 4.0) / 12.0).coerceAtLeast(2.0)
        val colY8 = ceil((pillarCnt * (pillarH / 0.175) * 0.85) / 12.0).coerceAtLeast(1.0)
        val colBindingWire = ceil(colY12 / 18.0).coerceAtLeast(1.0)
        val colFormworkPlanks = ceil((pillarCnt * pillarH * 2.0) / 3.66).coerceAtLeast(2.0)

        // Block courses above lintel (typical 1 to 6 courses before roof wall-plate)
        val coursesCnt = config.coursesAboveLintel.coerceIn(1, 6)
        val upperCoursesArea = totalWallRunM * (coursesCnt * 0.225)
        val upperCoursesBlocks = ceil(upperCoursesArea * BLOCKS_PER_SQ_METER).toInt().coerceAtLeast(1)
        val upperPlusDamages = ceil(upperCoursesBlocks * (config.plusDamagesPercent.coerceAtLeast(0.0) / 100.0)).toInt()
        val upperMinusDamages = ceil(upperCoursesBlocks * (config.minusDamagesPercent.coerceAtLeast(0.0) / 100.0)).toInt()
        val upperMortarCement = ceil(upperCoursesBlocks / blocksPerBag).coerceAtLeast(1.0)
        val upperMortarSand = ceil(upperMortarCement * 0.14).coerceAtLeast(1.0)

        var plasterArea = 0.0
        var plasterCement = 0.0
        var plasterSand = 0.0
        val includePlasterNow = if (isCustomMode) hasCustomPlaster else config.approach == BlockworkApproach.FULL_BLOCKWORK_WITH_PLASTERING
        if (includePlasterNow) {
            val baseWallForPlaster = max(netSuperArea, totalWallRunM * superH).coerceAtLeast(10.0)
            plasterArea = ((max(baseWallForPlaster * 2.0, foundationArea).coerceAtLeast(10.0)) * 10.0).roundToInt() / 10.0
            plasterCement = ceil(plasterArea / 11.5).coerceAtLeast(1.0)
            plasterSand = ceil(plasterCement * 0.16).coerceAtLeast(1.0)
        }

        val totalCementBags = if (isCustomMode) {
            fdnMortarCement + supMortarCement + footingCement + lintelCement +
                (if (hasCustomPillars) colCement else 0.0) +
                (if (hasCustomUpper) upperMortarCement else 0.0) +
                plasterCement
        } else {
            fdnMortarCement + supMortarCement + footingCement + lintelCement
        }
        val rawSand = fdnMortarSand + supMortarSand + footingSand + lintelSand +
            (if (isCustomMode && hasCustomPillars) colSand else 0.0) +
            (if (isCustomMode && hasCustomUpper) upperMortarSand else 0.0) +
            (if (isCustomMode) plasterSand else 0.0)
        val totalSharpSand = if (isCustomMode) {
            if (totalCementBags > 0.0) rawSand.coerceAtLeast(1.0) else 0.0
        } else {
            rawSand.coerceAtLeast(2.0)
        }
        val totalGranite = footingGranite + lintelGranite + (if (isCustomMode && hasCustomPillars) colGranite else 0.0)

        val bindingWireRolls = if (rebarY12Lengths > 0.0) ceil(rebarY12Lengths / 20.0).coerceAtLeast(1.0) else 0.0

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
            trenchWidthMeters = trenchWidthM,
            trenchCenterLineMeters = trenchCenterLineM,
            trenchExcavationAreaSqM = trenchExcavationSqM,
            superstructureHeightMeters = superH,
            foundationWallAreaSqM = foundationArea,
            grossSuperstructureAreaSqM = grossSuperArea,
            netSuperstructureAreaSqM = netSuperArea,
            foundationBlocks = foundationBlocks,
            superstructureBlocks = superstructureBlocks,
            netBlocksRequired = netBlocks,
            foundationPlusDamagesBlocks = fdnPlusDamages,
            foundationMinusDamagesBlocks = fdnMinusDamages,
            superstructurePlusDamagesBlocks = supPlusDamages,
            superstructureMinusDamagesBlocks = supMinusDamages,
            plusDamagesBlocks = plusDamagesCount,
            minusDamagesBlocks = minusDamagesCount,
            grossRecommendedPurchaseBlocks = grossPurchaseBlocks,
            netUsableAfterDamagesBlocks = netUsableAfterBreakage,
            footingCementBags = footingCement,
            footingSandTonnes = footingSand,
            footingGraniteTonnes = footingGranite,
            foundationMortarCementBags = fdnMortarCement,
            foundationMortarSandTonnes = fdnMortarSand,
            superstructureMortarCementBags = supMortarCement,
            superstructureMortarSandTonnes = supMortarSand,
            lintelCementBags = lintelCement,
            lintelSandTonnes = lintelSand,
            lintelGraniteTonnes = lintelGranite,
            cementBags50Kg = totalCementBags,
            sharpSandTonnes = totalSharpSand,
            graniteTonnes = totalGranite,
            rebarY12Lengths12m = rebarY12Lengths,
            rebarY8Lengths12m = rebarY8Lengths,
            bindingWireRolls = bindingWireRolls,
            formworkPlanksCount = formworkPlanks,
            plasterAreaSqM = plasterArea,
            plasterCementBags50Kg = plasterCement,
            plasterSandTonnes = plasterSand,
            columnCementBags = colCement,
            columnSandTonnes = colSand,
            columnGraniteTonnes = colGranite,
            columnRebarY12Lengths12m = colY12,
            columnRebarY8Lengths12m = colY8,
            columnBindingWireRolls = colBindingWire,
            columnFormworkPlanksCount = colFormworkPlanks,
            upperCoursesBlocks = upperCoursesBlocks,
            upperCoursesPlusDamagesBlocks = upperPlusDamages,
            upperCoursesMinusDamagesBlocks = upperMinusDamages,
            upperCoursesMortarCementBags = upperMortarCement,
            upperCoursesMortarSandTonnes = upperMortarSand,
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
        val isSteelTruss = config.approach == RoofingApproach.STEEL_TRUSS_CARCASS
        val isFormworkOnly = config.approach == RoofingApproach.CONCRETE_FORMWORK_ONLY ||
            config.scope == RoofingScope.CONCRETE_FORMWORK_SHUTTERING
        val includeRoofStructure = !isFormworkOnly && config.scope != RoofingScope.CEILING_WOODWORK_ONLY
        val isLeanCouple = config.approach == RoofingApproach.CLOSE_COUPLE_RIDGE_BEAM

        val wallPlateLengths = if (isReRoofOnly || isFormworkOnly || isSteelTruss) 0.0 else fullLengthsNeeded(perimeterM, timberLen, config.wastagePercent, 2.0)
        val nogginLinearM = ((ceil(widthM / 0.6) + 1.0) * lengthM) + ((ceil(lengthM / 0.6) + 1.0) * widthM)
        val nogginLengths = if (isReRoofOnly || isFormworkOnly || isSteelTruss) 0.0 else fullLengthsNeeded(nogginLinearM, timberLen, config.wastagePercent, 4.0)
        val fasciaLengths = if (isReRoofOnly || isFormworkOnly) 0.0 else fullLengthsNeeded(2.0 * (effectiveW + effectiveL), timberLen, config.wastagePercent, 4.0)

        var slopeFactor = 1.0
        var kingpostHeight = 0.0
        var trussCount = 0
        var lengths2x6 = 0.0
        var lengths2x4 = 0.0
        var lengths2x3 = 0.0
        var steelTrussCChannel6m = 0.0
        var steelBatten6m = 0.0
        var steelTekScrewPackets = 0.0
        var roofSlopeArea = if (includeRoofStructure) planAreaSqM else 0.0
        var ridgeMeters = 0.0

        if (includeRoofStructure) {
            val pitchRad = Math.toRadians(config.pitchDegrees.coerceIn(8.0, 45.0))
            slopeFactor = 1.0 / cos(pitchRad)
            val trusses = (ceil(effectiveL / (config.trussSpacingMm / 1000.0)) + 1.0).coerceAtLeast(3.0)
            trussCount = trusses.toInt()

            val rafterRunPerTruss = effectiveW * slopeFactor
            val tieBeamPerTruss = effectiveW
            kingpostHeight = (effectiveW / 2.0) * tan(pitchRad)

            val rafterHalfSlope = (effectiveW / 2.0) * slopeFactor
            val purlinRowsPerSide = ceil(rafterHalfSlope / (config.purlinSpacingMm / 1000.0)).coerceAtLeast(3.0)
            val purlinRowsTotal = if (config.scope == RoofingScope.MONO_PITCH) purlinRowsPerSide else purlinRowsPerSide * 2.0

            if (isSteelTruss) {
                val netSteelTrussM = trusses * (rafterRunPerTruss + tieBeamPerTruss + kingpostHeight + effectiveW * 0.55) * config.scope.pitchMultiplierFactor
                steelTrussCChannel6m = fullLengthsNeeded(netSteelTrussM, 6.0, config.wastagePercent, 4.0)
                val netBattenM = purlinRowsTotal * effectiveL * config.scope.pitchMultiplierFactor
                steelBatten6m = fullLengthsNeeded(netBattenM, 6.0, config.wastagePercent, 4.0)
                steelTekScrewPackets = ceil(planAreaSqM / 35.0).coerceAtLeast(2.0)
            } else {
                val net2x6LinearM = if (isReRoofOnly) {
                    0.0
                } else if (isLeanCouple) {
                    (trusses * rafterRunPerTruss * config.scope.pitchMultiplierFactor) + (effectiveL * 1.15)
                } else {
                    trusses * (rafterRunPerTruss + tieBeamPerTruss) * config.scope.pitchMultiplierFactor
                }
                lengths2x6 = if (isReRoofOnly) 0.0 else fullLengthsNeeded(net2x6LinearM, timberLen, config.wastagePercent, 4.0)

                val net2x4LinearM = if (isReRoofOnly) {
                    0.0
                } else if (isLeanCouple) {
                    trusses * (effectiveW * 0.28)
                } else {
                    trusses * (kingpostHeight + effectiveW * 0.65)
                }
                lengths2x4 = if (isReRoofOnly) 0.0 else fullLengthsNeeded(net2x4LinearM, timberLen, config.wastagePercent, 2.0)

                val net2x3LinearM = purlinRowsTotal * effectiveL * config.scope.pitchMultiplierFactor * (if (isReRoofOnly) 0.15 else 1.0)
                lengths2x3 = fullLengthsNeeded(net2x3LinearM, timberLen, config.wastagePercent, if (isReRoofOnly) 2.0 else 4.0)
            }

            roofSlopeArea = (planAreaSqM * slopeFactor * config.scope.pitchMultiplierFactor * 1.08 * 10.0).roundToInt() / 10.0
            ridgeMeters = ceil(if (config.scope == RoofingScope.HIP_ROOF) effectiveL + effectiveW else effectiveL)
        }

        val nailBags = if (isFormworkOnly || isSteelTruss) 0.0 else ceil(planAreaSqM / (if (isReRoofOnly) 75.0 else 45.0)).coerceAtLeast(1.0)
        val solignumTins = if (isReRoofOnly || isFormworkOnly || isSteelTruss) 0.0 else ceil(planAreaSqM / 55.0).coerceAtLeast(1.0)

        // Concrete Formwork Shuttering (supports iron benders' rebar cages for columns, lintels/beams, slabs & stairs)
        val fwColArea = config.formworkColumnCount.coerceAtLeast(0) * 0.90 * config.formworkColumnHeightMeters.coerceIn(1.2, 6.0)
        val fwBeamArea = config.formworkBeamLintelMeters.coerceAtLeast(0.0) * 0.55
        val fwDeckingArea = config.formworkDeckingAreaSqM.coerceAtLeast(0.0) * 1.08
        val fwStairArea = config.formworkStairFlights.coerceAtLeast(0) * 7.5
        val fwTotalRaw = fwColArea + fwBeamArea + fwDeckingArea + fwStairArea
        val fwActive = isFormworkOnly || RoofingPhase.CONCRETE_FORMWORK_SHUTTERING in config.customPhases
        val fwArea = if (fwTotalRaw > 0.0) {
            (fwTotalRaw * 10.0).roundToInt() / 10.0
        } else if (fwActive) {
            24.0
        } else {
            0.0
        }
        val fwReuse = config.formworkReuseCycles.coerceIn(1, 4)
        val fwWasteMult = 1.0 + (config.wastagePercent.coerceIn(4.0, 20.0) / 100.0)
        val fwEffectivePourArea = if (fwArea > 0.0) fwArea / fwReuse.toDouble() else 0.0
        val fwPlanks1x12 = if (fwArea > 0.0 && config.formworkBoardMaterial == FormworkBoardMaterial.HARDWOOD_PLANKS_1X12) {
            ceil((fwEffectivePourArea / 1.098) * fwWasteMult).coerceAtLeast(4.0)
        } else 0.0
        val fwMarineBoards = if (fwArea > 0.0 && config.formworkBoardMaterial == FormworkBoardMaterial.MARINE_BOARD_18MM) {
            ceil((fwEffectivePourArea / 2.9768) * fwWasteMult).coerceAtLeast(2.0)
        } else 0.0
        val fwWaler2x4 = if (fwArea > 0.0) {
            ceil(((fwEffectivePourArea * 1.45) / timberLen) * fwWasteMult).coerceAtLeast(3.0)
        } else 0.0
        val fwProps = if (fwArea > 0.0 && config.includeFormworkPropsAndOil) {
            ceil((config.formworkDeckingAreaSqM.coerceAtLeast(0.0) * 1.3) + (config.formworkBeamLintelMeters.coerceAtLeast(0.0) * 0.5) + (config.formworkColumnCount.coerceAtLeast(0) * 1.5))
                .coerceAtLeast(4.0)
        } else 0.0
        val fwNailBags = if (fwArea > 0.0) ceil(fwArea / 28.0).coerceAtLeast(1.0) else 0.0
        val fwReleaseOil = if (fwArea > 0.0 && config.includeFormworkPropsAndOil) ceil(fwArea / 45.0).coerceAtLeast(1.0) else 0.0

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
            preservativeTins4L = solignumTins,
            formworkContactAreaSqM = fwArea,
            formworkHardwood1x12Planks = fwPlanks1x12,
            formworkMarineBoards18mm = fwMarineBoards,
            formworkWaler2x4Lengths = fwWaler2x4,
            formworkBambooProps = fwProps,
            formworkNailBags = fwNailBags,
            formworkReleaseOilTins4L = fwReleaseOil,
            steelTrussCChannel6mLengths = steelTrussCChannel6m,
            steelBatten6mLengths = steelBatten6m,
            steelTekScrewPackets = steelTekScrewPackets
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

        val isCustom = config.customPhases.isNotEmpty()
        val isPipingOnly = if (isCustom) {
            config.customPhases == setOf(ElectricalWorkPhase.CONDUIT_PIPING)
        } else {
            config.approach == ElectricalApproach.CONCEALED_CONDUIT_PIPING_ONLY
        }
        val includeConduit = if (isCustom) ElectricalWorkPhase.CONDUIT_PIPING in config.customPhases else true
        val includeCables = if (isCustom) ElectricalWorkPhase.CABLE_PULLING in config.customPhases else !isPipingOnly
        val includeAccessories = if (isCustom) ElectricalWorkPhase.DB_EARTHING_ACCESSORIES in config.customPhases else !isPipingOnly
        val isSurface = config.approach == ElectricalApproach.SURFACE_TRUNKING_OR_REWIRING

        val conduit20 = if (!includeConduit) 0.0 else if (isSurface) ceil(totalPoints * 0.9) else ceil(totalPoints * 1.8)
        val conduit25 = if (!includeConduit) 0.0 else if (isSurface) ceil((heavy + 4) * 0.8) else ceil((heavy * 1.4 + 8.0) * config.phase.feederMultiplier)
        val boxesPacks = if (!includeConduit) 0.0 else ceil(totalPoints / 16.0).coerceAtLeast(1.0)

        val coils15 = if (!includeCables) 0.0 else ceil(lights / 11.0).coerceAtLeast(1.0)
        val coils25 = if (!includeCables) 0.0 else ceil(sockets / 8.0).coerceAtLeast(1.0)
        val coils40 = if (!includeCables || heavy == 0) 0.0 else ceil((heavy * config.phase.feederMultiplier) / 3.5).coerceAtLeast(1.0)

        val accessoriesCount = if (!includeAccessories) 0 else (sockets + heavy + max(4, lights / 2))
        val fittingsCount = if (!includeAccessories) 0 else lights
        val dbUnits = if (!includeCables) 0.0 else 1.0
        val changeoverSets = if ((!includeCables && !includeAccessories) || (!config.includeChangeoverSwitch && !config.includeCopperEarthingAndSurge)) 0.0 else 1.0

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

        val isCustom = config.customPhases.isNotEmpty()
        val isSecondFixOnly = !isCustom && config.approach == PlumbingApproach.SECOND_FIX_SANITARY_AND_TANK
        val isFirstFixOnly = !isCustom && config.approach == PlumbingApproach.FIRST_FIX_ROUGH_IN_ONLY
        val includeFirstFix = if (isCustom) PlumbingPhase.FIRST_FIX_PIPING in config.customPhases else true
        val includeChambersTank = if (isCustom) PlumbingPhase.CHAMBERS_TANK_PUMP in config.customPhases else true
        val includeSanitary = if (isCustom) PlumbingPhase.SANITARY_WARES_HEATERS in config.customPhases else !isFirstFixOnly

        val ppr20_25 = when {
            !includeFirstFix -> 0.0
            isSecondFixOnly -> ceil(baths * 1.5)
            else -> ceil((baths * 5.5 + kitchens * 3.0) * (1.0 + (storeys - 1) * 0.25))
        }
        val ppr32 = when {
            !includeFirstFix -> 0.0
            isSecondFixOnly -> ceil(storeys * 3.0)
            else -> ceil(5.0 + storeys * 4.0)
        }
        val pvcWaste = if (!includeFirstFix || isSecondFixOnly) 0.0 else ceil(baths * 4.0 + kitchens * 2.5 + storeys * 3.0)
        val brassSets = if (!includeFirstFix) 0.0 else ceil((baths + kitchens).toDouble() * 0.75).coerceAtLeast(1.0)

        val wcSets = if (includeSanitary) baths.toDouble() else 0.0
        val heaters = if (includeSanitary && config.includeWaterHeaters) baths.toDouble() else 0.0
        val tankUnits = if ((if (isCustom) includeChambersTank else !isFirstFixOnly) && config.includeOverheadTankAndPump) 1.0 else 0.0
        val pumpSets = if ((if (isCustom) includeChambersTank else !isFirstFixOnly) && config.includeOverheadTankAndPump) 1.0 else 0.0
        val chambers = if ((if (isCustom) includeChambersTank else !isSecondFixOnly) && config.includeSepticTieInAndChambers) max(2, baths).toDouble() else 0.0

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
        val isCustom = config.customPhases.isNotEmpty()
        val includePvArray = if (isCustom) {
            SolarPhase.PV_ARRAY_RAILS in config.customPhases
        } else {
            config.approach != SolarApproach.INVERTER_BATTERY_BACKUP_ONLY
        }
        val includeInverterAndBatt = if (isCustom) {
            SolarPhase.INVERTER_BATTERY_SPD in config.customPhases
        } else {
            config.approach != SolarApproach.SOLAR_PANEL_ARRAY_UPGRADE
        }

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

    fun estimateTilingQuantities(config: TilingConfig): TilingQuantityResult {
        val validEntries = config.entries.filter { it.widthMeters > 0 && it.heightMeters > 0 && it.quantity > 0 }
        val floorArea = validEntries.sumOf { it.areaSqMeters }.coerceAtLeast(1.0)
        val skirtingOrWallArea = when (config.approach) {
            TilingApproach.FLOOR_TILING_ONLY -> 0.0
            TilingApproach.FULL_FLOOR_AND_WALL_TILING -> (config.skirtingOrWallMeters.coerceAtLeast(0.0) * 0.15)
            TilingApproach.BATHROOM_KITCHEN_WALL_TILING ->
                config.skirtingOrWallMeters.coerceAtLeast(0.0) * config.wallHeightMeters.coerceIn(1.2, 3.6)
        }

        val effectiveWastagePct = config.wastagePercent.coerceAtLeast(0.0) + config.layoutPattern.extraWastagePct
        val wastageFactor = 1.0 + (effectiveWastagePct / 100.0)
        val netArea = floorArea + skirtingOrWallArea
        val grossFloorArea = floorArea * wastageFactor
        val grossWallArea = skirtingOrWallArea * wastageFactor
        val grossTotalArea = ((netArea * wastageFactor) * 10.0).roundToInt() / 10.0

        val coverage = config.tileFormat.coverageSqMPerCarton.coerceAtLeast(1.0)
        val floorCartons = ceil(grossFloorArea / coverage).coerceAtLeast(1.0)
        val wallCoverage = if (config.approach == TilingApproach.BATHROOM_KITCHEN_WALL_TILING) {
            TileFormatOption.WALL_30X60.coverageSqMPerCarton
        } else {
            coverage
        }
        val wallOrSkirtingCartons = if (grossWallArea > 0.0) ceil(grossWallArea / wallCoverage).coerceAtLeast(1.0) else 0.0
        val totalCartons = floorCartons + wallOrSkirtingCartons

        val useAdhesive = config.beddingMethod == TileBeddingMethod.TILE_ADHESIVE_GUM
        val screedCementBags = if (useAdhesive) {
            ceil(floorArea / 7.5).coerceAtLeast(1.0) // Base leveling screed before gum
        } else {
            ceil(netArea / 4.2).coerceAtLeast(2.0) // Full sand-cement wet bedding
        }
        val sharpSandTonnes = ceil(screedCementBags * 0.16).coerceAtLeast(1.0)
        val adhesiveBags20Kg = if (useAdhesive) ceil(netArea / 3.8).coerceAtLeast(2.0) else 0.0

        val whiteCementPacks = ceil(netArea / 22.0).coerceAtLeast(1.0)
        val spacerTrimSets = if (config.includeTileTrimsAndSpacers) {
            ceil(netArea / 18.0).coerceAtLeast(1.0)
        } else 0.0

        return TilingQuantityResult(
            floorAreaSqM = ((floorArea * 10.0).roundToInt()) / 10.0,
            skirtingOrWallAreaSqM = ((skirtingOrWallArea * 10.0).roundToInt()) / 10.0,
            netTileAreaSqM = ((netArea * 10.0).roundToInt()) / 10.0,
            grossTileAreaSqM = grossTotalArea,
            floorCartons = floorCartons,
            wallOrSkirtingCartons = wallOrSkirtingCartons,
            totalCartons = totalCartons,
            cementBags50Kg = screedCementBags,
            sharpSandTonnes = sharpSandTonnes,
            tileAdhesiveBags20Kg = adhesiveBags20Kg,
            whiteCementPacks5Kg = whiteCementPacks,
            spacerAndTrimSets = spacerTrimSets
        )
    }

    fun estimatePopQuantities(config: PopConfig): PopQuantityResult {
        val validEntries = config.entries.filter { it.widthMeters > 0 && it.heightMeters > 0 && it.quantity > 0 }
        val ceilingArea = if (config.approach == PopApproach.WALL_SKIMMING_AND_CORNICE) {
            0.0
        } else {
            validEntries.sumOf { it.areaSqMeters }.coerceAtLeast(1.0)
        }
        val perimeterM = validEntries.sumOf { 2.0 * (it.widthMeters + it.heightMeters) * it.quantity }.coerceAtLeast(4.0)
        val wallSkimArea = if (config.approach == PopApproach.WALL_SKIMMING_AND_CORNICE) {
            max(config.wallSkimAreaSqM, validEntries.sumOf { it.areaSqMeters } * 2.1).coerceAtLeast(10.0)
        } else {
            config.wallSkimAreaSqM.coerceAtLeast(0.0)
        }

        val wastageFactor = 1.0 + (config.wastagePercent.coerceAtLeast(0.0) / 100.0)
        val complexityMult = config.complexity.materialAndLaborMultiplier
        val effectiveDesignArea = ((ceilingArea * complexityMult * wastageFactor) * 10.0).roundToInt() / 10.0

        var popBags = 0.0
        var filasseKg = 0.0
        var gypsumBoards = 0.0
        var metalChannels = 0.0
        var screwSets = 0.0

        when (config.approach) {
            PopApproach.CLASSIC_CAST_POP_DESIGN -> {
                popBags = ceil((effectiveDesignArea + wallSkimArea * 0.45) / 3.4).coerceAtLeast(2.0)
                filasseKg = ceil(popBags * 1.1).coerceAtLeast(2.0)
            }
            PopApproach.GYPSUM_BOARD_SUSPENDED -> {
                val boardAreaSqM = 2.9768 // 4ft x 8ft sheet
                gypsumBoards = ceil((effectiveDesignArea * 0.92) / boardAreaSqM).coerceAtLeast(2.0)
                metalChannels = ceil((ceilingArea * 2.4 * complexityMult) / 3.0).coerceAtLeast(4.0)
                screwSets = ceil(gypsumBoards / 8.0).coerceAtLeast(1.0)
                popBags = ceil((ceilingArea * 0.25 + wallSkimArea * 0.45) / 3.4).coerceAtLeast(1.0)
            }
            PopApproach.WALL_SKIMMING_AND_CORNICE -> {
                popBags = ceil(((wallSkimArea * 0.50) + (perimeterM * 0.45)) / 3.5).coerceAtLeast(2.0)
                filasseKg = ceil((perimeterM * 0.35)).coerceAtLeast(1.0)
            }
        }

        val primerArea = ceilingArea + wallSkimArea
        val primerSets = ceil(primerArea / 40.0).coerceAtLeast(1.0)

        return PopQuantityResult(
            ceilingAreaSqM = ((ceilingArea * 10.0).roundToInt()) / 10.0,
            effectiveDesignAreaSqM = effectiveDesignArea,
            wallSkimAreaSqM = ((wallSkimArea * 10.0).roundToInt()) / 10.0,
            perimeterMeters = ((perimeterM * 10.0).roundToInt()) / 10.0,
            popCastingBags40Kg = popBags,
            filasseFiberKg = filasseKg,
            gypsumBoards4x8 = gypsumBoards,
            metalChannelLengths = metalChannels,
            screwAndTapeSets = screwSets,
            primerAndFinishingSets = primerSets
        )
    }

    /**
     * Interactive Nigerian Solar Load Sizing calculator:
     * - Power factor = 0.8 + 25% motor/surge headroom -> picks matching SolarInverterCapacity
     * - Backup battery sizing: LiFePO4 5kWh (80% DoD, 0.90 eff -> 3.6kWh usable) vs Tubular 220Ah 12V (50% DoD, 0.85 eff -> 1.12kWh usable)
     * - Nigerian Peak Sun Hours = 4.5 hrs/day @ 0.80 array efficiency
     */
    fun estimateSolarLoadFromAppliances(
        lightingAndFansCount: Int,
        tvAndRouterCount: Int,
        fridgeOrFreezerCount: Int,
        pumpingOrInverterAcCount: Int,
        backupHours: Int,
        batteryType: SolarBatteryType,
        panelWattage: SolarPanelWattage
    ): SolarLoadEstimate {
        val lightsW = lightingAndFansCount.coerceAtLeast(0) * 65
        val tvW = tvAndRouterCount.coerceAtLeast(0) * 140
        val fridgeW = fridgeOrFreezerCount.coerceAtLeast(0) * 220
        val heavyW = pumpingOrInverterAcCount.coerceAtLeast(0) * 1250
        val runningWatts = (lightsW + tvW + fridgeW + heavyW).coerceAtLeast(150)

        val requiredKva = ((runningWatts / (1000.0 * 0.80)) * 1.25 * 10.0).roundToInt() / 10.0
        val capacity = when {
            requiredKva <= 1.5 -> SolarInverterCapacity.KVA_1_5_12V
            requiredKva <= 3.5 -> SolarInverterCapacity.KVA_3_5_24V
            requiredKva <= 5.0 -> SolarInverterCapacity.KVA_5_0_48V
            else -> SolarInverterCapacity.KVA_10_0_48V
        }

        val hours = backupHours.coerceIn(2, 24)
        val dutyFactor = 0.65
        val backupKwhNeeded = ((runningWatts * hours * dutyFactor / 1000.0) * 10.0).roundToInt() / 10.0

        val suggestedBatt = when (batteryType) {
            SolarBatteryType.LIFEPO4_5KWH_48V -> {
                val usablePerPack = 5.0 * 0.80 * 0.90 // 3.6 kWh usable
                ceil(backupKwhNeeded / usablePerPack).toInt().coerceAtLeast(capacity.suggestedLithiumCount)
            }
            SolarBatteryType.TUBULAR_220AH_12V -> {
                val usablePerCell = (220.0 * 12.0 / 1000.0) * 0.50 * 0.85 // ~1.12 kWh usable
                val rawCount = ceil(backupKwhNeeded / usablePerCell).toInt()
                val stringVoltageCount = when (capacity) {
                    SolarInverterCapacity.KVA_1_5_12V -> 1
                    SolarInverterCapacity.KVA_3_5_24V -> 2
                    SolarInverterCapacity.KVA_5_0_48V, SolarInverterCapacity.KVA_10_0_48V -> 4
                }
                val strings = ceil(rawCount.coerceAtLeast(capacity.suggestedTubularCount).toDouble() / stringVoltageCount).toInt().coerceAtLeast(1)
                strings * stringVoltageCount
            }
        }

        val dailyEnergyWh = backupKwhNeeded * 1000.0 * 1.25
        val panelWattsNeeded = dailyEnergyWh / (4.5 * 0.80)
        val suggestedPanels = max(
            ceil(panelWattsNeeded / panelWattage.watts).toInt(),
            capacity.suggestedPanels550W
        ).coerceAtLeast(2)

        return SolarLoadEstimate(
            totalRunningWatts = runningWatts,
            requiredKvaWithSurge = requiredKva,
            suggestedCapacity = capacity,
            suggestedBatteryCount = suggestedBatt,
            suggestedPanelCount = suggestedPanels,
            backupEnergyKwhNeeded = backupKwhNeeded
        )
    }

    /**
     * Pure physical rebar, stirrup link, binding wire, and spacer take-off for Nigerian Iron Bending.
     * Uses 12m standard bar lengths and BS 4449 D^2 / 162 kg/m mass formula.
     */
    fun estimateIronBendingQuantities(config: IronBendingConfig): IronBendingQuantityResult {
        val isCustom = config.customPhases.isNotEmpty()
        val hasFooting = !isCustom || IronBendingPhase.FOOTING_GROUND_BEAM in config.customPhases
        val hasColumns = !isCustom || IronBendingPhase.COLUMNS_PILLARS in config.customPhases
        val hasLintels = !isCustom || IronBendingPhase.LINTELS_RING_BEAMS in config.customPhases
        val hasSlab = !isCustom || IronBendingPhase.DECKING_SLAB_STAIRS in config.customPhases

        val lapMult = 1.0 + (config.wastagePercent.coerceIn(3.0, 15.0) / 100.0)
        val stirrupGapM = config.stirrupSpacingMm.coerceIn(100.0, 250.0) / 1000.0
        val slabGapM = config.slabBarSpacingMm.coerceIn(125.0, 250.0) / 1000.0

        val footingPrimary = if (hasFooting) {
            val padLinearM = config.footingPadCount.coerceAtLeast(0) * 16.0 * 1.3
            val gbMainLinearM = config.groundBeamMeters.coerceAtLeast(0.0) * 4.25
            val raw = ((padLinearM + gbMainLinearM) * lapMult) / 12.0
            if (raw > 0.0) ceil(raw).coerceAtLeast(2.0) else 0.0
        } else 0.0

        val footingStirrup = if (hasFooting && config.groundBeamMeters > 0.0) {
            val linearM = (config.groundBeamMeters.coerceAtLeast(0.0) / stirrupGapM) * 0.85
            ceil((linearM * lapMult) / 12.0).coerceAtLeast(1.0)
        } else 0.0

        val colCount = config.columnCount.coerceAtLeast(0)
        val colH = config.columnHeightMeters.coerceIn(1.5, 6.0)
        val colMain = if (hasColumns && colCount > 0) {
            val linearM = colCount * config.barsPerColumn.coerceIn(4, 12) * (colH + 0.75)
            ceil((linearM * lapMult) / 12.0).coerceAtLeast(2.0)
        } else 0.0

        val colStirrup = if (hasColumns && colCount > 0) {
            val linearM = colCount * (colH / stirrupGapM) * 0.88
            ceil((linearM * lapMult) / 12.0).coerceAtLeast(1.0)
        } else 0.0

        val lintelRunM = config.lintelAndRingBeamMeters.coerceAtLeast(0.0)
        val lintelMain = if (hasLintels && lintelRunM > 0.0) {
            val linearM = lintelRunM * 4.28
            ceil((linearM * lapMult) / 12.0).coerceAtLeast(2.0)
        } else 0.0

        val lintelStirrup = if (hasLintels && lintelRunM > 0.0) {
            val linearM = (lintelRunM / stirrupGapM) * 0.82
            ceil((linearM * lapMult) / 12.0).coerceAtLeast(1.0)
        } else 0.0

        val slabAndStair = if (hasSlab) {
            val slabLinearM = if (config.deckingSlabAreaSqM > 0.0) {
                config.deckingSlabAreaSqM * ((2.0 / slabGapM) * 1.38)
            } else 0.0
            val stairLinearM = config.staircaseFlights.coerceAtLeast(0) * 48.0
            if (slabLinearM + stairLinearM > 0.0) {
                ceil(((slabLinearM + stairLinearM) * lapMult) / 12.0).coerceAtLeast(2.0)
            } else 0.0
        } else 0.0

        val totalPrimary = footingPrimary + colMain + lintelMain + slabAndStair
        val totalStirrup = footingStirrup + colStirrup + lintelStirrup
        val totalCombined = totalPrimary + totalStirrup
        val weightKg = ((totalPrimary * config.primaryGrade.kgPer12mBar +
            totalStirrup * config.stirrupGrade.kgPer12mBar) * 10.0).roundToInt() / 10.0

        val bindingWire = if (totalCombined > 0.0) ceil(totalCombined / 32.0).coerceAtLeast(1.0) else 0.0
        val spacers = if (config.includeSpacerBlocksAndAntiRust && totalCombined > 0.0) {
            ceil(totalCombined / 45.0).coerceAtLeast(1.0)
        } else 0.0
        val discs = if (totalCombined > 0.0) ceil(totalCombined / 55.0).coerceAtLeast(1.0) else 0.0

        return IronBendingQuantityResult(
            footingPrimaryBars12m = footingPrimary,
            footingStirrupBars12m = footingStirrup,
            columnMainBars12m = colMain,
            columnStirrupBars12m = colStirrup,
            lintelBeamMainBars12m = lintelMain,
            lintelBeamStirrupBars12m = lintelStirrup,
            slabAndStairBars12m = slabAndStair,
            totalPrimaryBars12m = totalPrimary,
            totalStirrupBars12m = totalStirrup,
            totalCombinedBars12m = totalCombined,
            totalSteelWeightKg = weightKg,
            bindingWireRolls = bindingWire,
            spacerCoverPacks = spacers,
            cuttingDiscPacks = discs
        )
    }

    /**
     * Physical material take-off for Painting, Wall Screeding & Coatings.
     */
    fun estimatePaintingQuantities(config: PaintingConfig): PaintingQuantityResult {
        val rawArea = config.entries.sumOf { it.areaSqMeters }.coerceAtLeast(15.0)
        val wallArea = (rawArea * 100.0).roundToInt() / 100.0
        val effectiveCoats = config.coatsCount.coerceIn(1, 3)
        val wasteMult = 1.0 + (config.wastagePercent.coerceIn(0.0, 25.0) / 100.0)
        val grossArea = ((wallArea * wasteMult) * 100.0).roundToInt() / 100.0

        val needsScreed = config.approach == PaintingApproach.FULL_SCREED_PRIMER_AND_PAINT && config.includeWallScreeding
        val screedBags = if (needsScreed) ceil((grossArea / 22.0)).coerceAtLeast(1.0) else 0.0
        val primerBuckets = ceil(grossArea / 140.0).coerceAtLeast(1.0)
        val coveragePerBucket = config.finishGrade.sqMPer20LBucket.coerceAtLeast(25.0)
        val finishBuckets = ceil((grossArea * effectiveCoats) / coveragePerBucket).coerceAtLeast(1.0)
        val glossTins = if (config.includeGlossDoorsAndTrim && config.doorsAndFramesCount > 0) {
            ceil(config.doorsAndFramesCount / 3.0).coerceAtLeast(1.0)
        } else 0.0
        val rollerSets = ceil(grossArea / 85.0).coerceAtLeast(1.0)

        return PaintingQuantityResult(
            wallAreaSqM = wallArea,
            grossPaintAreaSqM = grossArea,
            screedPuttyBags20Kg = screedBags,
            primerBuckets20L = primerBuckets,
            finishPaintBuckets20L = finishBuckets,
            glossDoorPaintTins4L = glossTins,
            rollerBrushAndMaskingSets = rollerSets
        )
    }

    /**
     * Physical material take-off for Interlocking Pavers & Compound Kerbs.
     */
    fun estimateInterlockQuantities(config: InterlockConfig): InterlockQuantityResult {
        val rawArea = config.entries.sumOf { it.areaSqMeters }.coerceAtLeast(10.0)
        val pavedArea = (rawArea * 100.0).roundToInt() / 100.0
        val wasteMult = 1.0 + (config.wastagePercent.coerceIn(0.0, 20.0) / 100.0)
        val orderSqM = ceil(pavedArea * wasteMult).coerceAtLeast(ceil(pavedArea))
        val stonesCount = ceil(orderSqM * 40.0).toInt()
        val stoneDustTonnes = ceil(pavedArea * 0.085).coerceAtLeast(1.0)
        val hardcoreGranite = if (config.includeGraniteHardcoreBase) {
            ceil(pavedArea * 0.095).coerceAtLeast(1.0)
        } else 0.0
        val kerbsCount = if (config.includePrecastKerbsAndCementHaunch && config.kerbLinearMeters > 0.0) {
            ceil(config.kerbLinearMeters).coerceAtLeast(1.0)
        } else 0.0
        val cementBags = ceil((pavedArea / 18.0) + (kerbsCount * 0.25)).coerceAtLeast(1.0)

        return InterlockQuantityResult(
            pavedAreaSqM = pavedArea,
            paverOrderSqM = orderSqM,
            estimatedStonesCount = stonesCount,
            stoneDustTonnes = stoneDustTonnes,
            hardcoreGraniteTonnes = hardcoreGranite,
            cementBags50Kg = cementBags,
            precastKerbs1mCount = kerbsCount
        )
    }

    /**
     * Physical material take-off for Air Conditioning & Split Cooling.
     */
    fun estimateHvacAcQuantities(config: HvacAcConfig): HvacAcQuantityResult {
        val count = config.unitsCount.coerceAtLeast(1)
        val pipeMeters = ceil(count * config.averagePipeRunMeters.coerceAtLeast(2.0))
        val drainLengths = if (config.includeDrainPiping) ceil((pipeMeters * 1.15) / 4.0).coerceAtLeast(1.0) else 0.0
        val brackets = if (config.scope != HvacInstallationScope.PIPING_FIRST_FIX_ONLY) count.toDouble() else 0.0
        val isolators = if (config.includeAvsSurgeAndIsolator && config.scope != HvacInstallationScope.PIPING_FIRST_FIX_ONLY) {
            count.toDouble()
        } else 0.0
        val gasAndSundries = count.toDouble()

        return HvacAcQuantityResult(
            unitsCount = count,
            totalCopperPipeMeters = pipeMeters,
            drainPipeLengths = drainLengths,
            outdoorBracketSets = brackets,
            isolatorAndAvsUnits = isolators,
            gasAndSundrySets = gasAndSundries
        )
    }

    /**
     * Physical material take-off for CCTV, Electric Fence & Gate Security.
     */
    fun estimateSecurityCctvQuantities(config: SecurityCctvConfig): SecurityCctvQuantityResult {
        val includesCctv = config.scope == SecuritySystemScope.CCTV_FULL_KIT ||
            config.scope == SecuritySystemScope.CCTV_AND_ELECTRIC_FENCE
        val includesFence = config.scope == SecuritySystemScope.ELECTRIC_FENCE_PERIMETER ||
            config.scope == SecuritySystemScope.CCTV_AND_ELECTRIC_FENCE
        val includesGate = config.scope == SecuritySystemScope.GATE_AUTOMATION_AND_INTERCOM

        val cams = if (includesCctv) config.cameraCount.coerceAtLeast(1) else 0
        val cableMeters = when {
            includesCctv -> config.cableRunMeters.coerceAtLeast(cams * 15.0)
            includesGate -> 35.0
            else -> 0.0
        }
        val psuSets = if (includesCctv) ceil(cams / 4.0).coerceAtLeast(1.0) else 0.0

        val fenceM = if (includesFence) config.fencePerimeterMeters.coerceAtLeast(10.0) else 0.0
        val poles = if (includesFence) ceil(fenceM / 2.8).coerceAtLeast(4.0) else 0.0
        val htRolls = if (includesFence) ceil((fenceM * 6.0) / 100.0).coerceAtLeast(1.0) else 0.0
        val energizers = if (includesFence) 1.0 else 0.0
        val gateMotors = if (includesGate) 1.0 else 0.0

        return SecurityCctvQuantityResult(
            cameraCount = cams,
            cableRollsOrMeters = cableMeters,
            powerBoxAndBalunSets = psuSets,
            fencePolesCount = poles,
            fenceHtWireRolls = htRolls,
            fenceEnergizerSets = energizers,
            gateMotorUnits = gateMotors
        )
    }

    fun estimateExcavationConcreteQuantities(config: ExcavationConcreteConfig): ExcavationConcreteQuantityResult =
        ExtendedQuantityEstimators.estimateExcavationConcrete(config)

    fun estimatePlasteringQuantities(config: PlasteringConfig): PlasteringQuantityResult =
        ExtendedQuantityEstimators.estimatePlastering(config)

    fun estimateCabinetryJoineryQuantities(config: CabinetryJoineryConfig): CabinetryJoineryQuantityResult =
        ExtendedQuantityEstimators.estimateCabinetryJoinery(config)

    fun estimateGlassCubiclesQuantities(config: GlassCubiclesConfig): GlassCubiclesQuantityResult =
        ExtendedQuantityEstimators.estimateGlassCubicles(config)

    fun estimateSmartAccessQuantities(config: SmartAccessConfig): SmartAccessQuantityResult =
        ExtendedQuantityEstimators.estimateSmartAccess(config)

    fun estimateBoreholeWaterQuantities(config: BoreholeWaterConfig): BoreholeWaterQuantityResult =
        ExtendedQuantityEstimators.estimateBoreholeWater(config)

    fun estimateScaffoldRentalQuantities(config: ScaffoldRentalConfig): ScaffoldRentalQuantityResult =
        ExtendedQuantityEstimators.estimateScaffoldRental(config)

    fun estimateLandscapingQuantities(config: LandscapingConfig): LandscapingQuantityResult =
        ExtendedQuantityEstimators.estimateLandscaping(config)

    fun estimateArchitectureQuantities(config: ArchitectureConfig): ArchitectureQuantityResult =
        ExtendedQuantityEstimators.estimateArchitecture(config)

    fun estimateSiteEngineeringQuantities(config: SiteEngineeringConfig): SiteEngineeringQuantityResult =
        ExtendedQuantityEstimators.estimateSiteEngineering(config)

    fun estimateSurveyGeotechQuantities(config: SurveyGeotechConfig): SurveyGeotechQuantityResult =
        ExtendedQuantityEstimators.estimateSurveyGeotech(config)
}

