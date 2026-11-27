package com.example.domain.calculator

import com.example.domain.model.*
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.tan

/**
 * Pure Kotlin geometric and material quantity estimation utility for Nigerian construction trades:
 * 1. Blockwork & Masonry (Foundation, Superstructure, Whole Building + / - Damages)
 * 2. Roofing Woodwork & Sheet Coverage (12ft standard timber lengths & slope trigonometry)
 * 3. Aluminum Frame & Glazing (6.4m / 5.8m standard profile lengths & glass/mesh area)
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

        var cementBags = ceil(netBlocks / BLOCKS_PER_CEMENT_BAG)
        var sharpSandTonnes = ceil(cementBags * 0.14).coerceAtLeast(2.0)
        var graniteTonnes = 0.0
        var rebarLengths = 0.0

        if (config.includeFootingConcreteAndLintel) {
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

        val wallPlateLengths = fullLengthsNeeded(perimeterM, timberLen, config.wastagePercent, 2.0)
        val nogginLinearM = ((ceil(widthM / 0.6) + 1.0) * lengthM) + ((ceil(lengthM / 0.6) + 1.0) * widthM)
        val nogginLengths = fullLengthsNeeded(nogginLinearM, timberLen, config.wastagePercent, 4.0)
        val fasciaLengths = fullLengthsNeeded(2.0 * (effectiveW + effectiveL), timberLen, config.wastagePercent, 4.0)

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
            val net2x6LinearM = trusses * (rafterRunPerTruss + tieBeamPerTruss) * config.scope.pitchMultiplierFactor
            lengths2x6 = fullLengthsNeeded(net2x6LinearM, timberLen, config.wastagePercent, 4.0)

            kingpostHeight = (effectiveW / 2.0) * tan(pitchRad)
            val net2x4LinearM = trusses * (kingpostHeight + effectiveW * 0.65)
            lengths2x4 = fullLengthsNeeded(net2x4LinearM, timberLen, config.wastagePercent, 4.0)

            val rafterHalfSlope = (effectiveW / 2.0) * slopeFactor
            val purlinRowsPerSide = ceil(rafterHalfSlope / (config.purlinSpacingMm / 1000.0)).coerceAtLeast(3.0)
            val purlinRowsTotal = if (config.scope == RoofingScope.MONO_PITCH) purlinRowsPerSide else purlinRowsPerSide * 2.0
            val net2x3LinearM = purlinRowsTotal * effectiveL * config.scope.pitchMultiplierFactor
            lengths2x3 = fullLengthsNeeded(net2x3LinearM, timberLen, config.wastagePercent, 4.0)

            roofSlopeArea = (planAreaSqM * slopeFactor * config.scope.pitchMultiplierFactor * 1.08 * 10.0).roundToInt() / 10.0
            ridgeMeters = ceil(if (config.scope == RoofingScope.HIP_ROOF) effectiveL + effectiveW else effectiveL)
        }

        val nailBags = ceil(planAreaSqM / 45.0).coerceAtLeast(1.0)
        val solignumTins = ceil(planAreaSqM / 55.0).coerceAtLeast(1.0)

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
}
