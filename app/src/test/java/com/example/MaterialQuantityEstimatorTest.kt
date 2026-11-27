package com.example

import com.example.domain.calculator.MaterialQuantityEstimator
import com.example.domain.model.*
import org.junit.Assert.*
import org.junit.Test

class MaterialQuantityEstimatorTest {

    @Test
    fun unitConversionAndRectGeometryAreAccurate() {
        assertEquals(3.6576, MaterialQuantityEstimator.convertUnit(12.0, DimensionUnit.FT, DimensionUnit.M), 0.001)
        assertEquals(1.44, MaterialQuantityEstimator.rectAreaSqMeters(1200.0, DimensionUnit.MM, 1200.0, DimensionUnit.MM), 0.0001)
        assertEquals(4.8, MaterialQuantityEstimator.rectPerimeterMeters(120.0, DimensionUnit.CM, 120.0, DimensionUnit.CM), 0.0001)
    }

    @Test
    fun blockworkQuantitiesComputeFoundationSuperstructureAndDamages() {
        val cfg = BlockworkConfig(
            scope = BlockworkScope.WHOLE_BUILDING,
            wallSegments = listOf(WallSegmentEntry(label = "Perimeter", length = 40.0, lengthUnit = DimensionUnit.M)),
            foundationDepth = 0.9,
            foundationDepthUnit = DimensionUnit.M,
            superstructureHeight = 3.0,
            superstructureHeightUnit = DimensionUnit.M,
            openingsDeductionSqM = 10.0,
            plusDamagesPercent = 10.0,
            minusDamagesPercent = 5.0
        )
        val result = MaterialQuantityEstimator.estimateBlockworkQuantities(cfg)
        assertEquals(360, result.foundationBlocks) // 40 * 0.9 * 10
        assertEquals(1100, result.superstructureBlocks) // (40*3 - 10) * 10
        assertEquals(1460, result.netBlocksRequired)
        assertEquals(146, result.plusDamagesBlocks)
        assertEquals(1606, result.grossRecommendedPurchaseBlocks)
        assertTrue(result.cementBags50Kg > 30.0)
        assertTrue(result.graniteTonnes > 0.0)
        assertTrue(result.rebarY12Lengths12m > 0.0)
    }

    @Test
    fun roofingWoodQuantitiesComputeSlopeFactorAnd12ftTimberLengths() {
        val cfg = RoofingWoodConfig(
            scope = RoofingScope.HIP_ROOF,
            buildingWidth = 10.0,
            buildingWidthUnit = DimensionUnit.M,
            buildingLength = 15.0,
            buildingLengthUnit = DimensionUnit.M,
            eavesOverhang = 500.0,
            eavesOverhangUnit = DimensionUnit.MM,
            pitchDegrees = 30.0
        )
        val result = MaterialQuantityEstimator.estimateRoofingWoodQuantities(cfg)
        assertEquals(11.0, result.effectiveWidthMeters, 0.001)
        assertEquals(16.0, result.effectiveLengthMeters, 0.001)
        assertTrue(result.slopeFactor > 1.15)
        assertTrue(result.kingpostHeightMeters > 3.0)
        assertTrue(result.rafterAndTieBeam2x6Lengths >= 4.0)
        assertTrue(result.purlin2x3Lengths >= 4.0)
        assertTrue(result.roofSlopeAreaSqM > result.planAreaSqM)
    }

    @Test
    fun aluminumFrameQuantitiesCompute6400mmLengthsAndGlassArea() {
        val cfg = AluminumConfig(
            subtype = AluminumWorkSubtype.SLIDING_WINDOW_2_TRACK,
            includeMosquitoNet = true,
            standardLengthMeters = 6.4,
            entries = listOf(
                DimensionEntry(label = "W1", width = 1800.0, widthUnit = DimensionUnit.MM, height = 1200.0, heightUnit = DimensionUnit.MM, quantity = 2)
            )
        )
        val result = MaterialQuantityEstimator.estimateAluminumFrameQuantities(cfg)
        assertEquals(2, result.totalUnits)
        assertEquals(12.0, result.totalPerimeterMeters, 0.001)
        assertEquals(4.32, result.netGlassAreaSqM, 0.01)
        assertTrue(result.outerFrameLengths >= 2.0)
        assertTrue(result.sashAndInterlockLengths >= 2.0)
        assertTrue(result.mosquitoNetFrameLengths >= 1.0)
    }
}
