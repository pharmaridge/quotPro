package com.example

import com.example.domain.calculator.QuotationCalculator
import com.example.domain.model.*
import org.junit.Assert.*
import org.junit.Test

class QuotationCalculatorTest {

    private val defaultRates = QuotationCalculator.defaultMarketRates.mapValues { it.value.second }
    private val startEpoch = 1764240000000L

    @Test
    fun dimensionUnitConversionWorksAcrossAllUnits() {
        assertEquals(1.0, DimensionUnit.MM.toMeters(1000.0), 0.0001)
        assertEquals(1.5, DimensionUnit.CM.toMeters(150.0), 0.0001)
        assertEquals(2.5, DimensionUnit.M.toMeters(2.5), 0.0001)
        assertEquals(3.6576, DimensionUnit.FT.toMeters(12.0), 0.001)
        assertEquals(0.3048, DimensionUnit.IN.toMeters(12.0), 0.001)
    }

    @Test
    fun aluminumQuoteComputesFullLengthsGlassAndStages() {
        val cfg = AluminumConfig(
            subtype = AluminumWorkSubtype.SLIDING_WINDOW_2_TRACK,
            includeMosquitoNet = true,
            entries = listOf(
                DimensionEntry(label = "Parlour", width = 6.0, widthUnit = DimensionUnit.FT, height = 4.0, heightUnit = DimensionUnit.FT, quantity = 2)
            )
        )
        val draft = QuotationCalculator.calculateAluminum(cfg, defaultRates, startEpoch)
        assertTrue(draft.lineItems.any { it.name.contains("Outer Frame") && it.quantity >= 1.0 })
        assertTrue(draft.lineItems.any { it.name.contains("Mosquito Net") })
        assertEquals(3, draft.stages.size)
        assertTrue(draft.grandTotal > 0.0)
    }

    @Test
    fun weldingQuoteCalculatesSteelLengthsAndHardware() {
        val cfg = WeldingConfig(
            subtype = WeldingWorkSubtype.DOUBLE_SWING_GATE,
            entries = listOf(
                DimensionEntry(label = "Gate", width = 12.0, widthUnit = DimensionUnit.FT, height = 7.0, heightUnit = DimensionUnit.FT, quantity = 1)
            )
        )
        val draft = QuotationCalculator.calculateWelding(cfg, defaultRates, startEpoch)
        assertTrue(draft.lineItems.any { it.name.contains("Mild Steel Sheet") })
        assertTrue(draft.lineItems.any { it.name.contains("Welding Electrodes") })
        assertTrue(draft.grandTotal > 0.0)
    }

    @Test
    fun blockworkWholeBuildingCalculatesFoundationSuperstructureAndPlusMinusDamages() {
        val cfg = BlockworkConfig(
            scope = BlockworkScope.WHOLE_BUILDING,
            blockSize = BlockSize.NINE_INCH,
            wallSegments = listOf(WallSegmentEntry(label = "Perimeter", length = 50.0, lengthUnit = DimensionUnit.M)),
            foundationDepth = 900.0,
            foundationDepthUnit = DimensionUnit.MM,
            superstructureHeight = 3.0,
            superstructureHeightUnit = DimensionUnit.M,
            openingsDeductionSqM = 15.0,
            plusDamagesPercent = 10.0,
            minusDamagesPercent = 4.0
        )
        val draft = QuotationCalculator.calculateBlockwork(cfg, defaultRates, startEpoch)
        val summary = draft.blockDamageSummary
        assertNotNull(summary)
        assertTrue(summary!!.foundationBlocks > 0)
        assertTrue(summary.superstructureBlocks > 0)
        assertEquals(summary.foundationBlocks + summary.superstructureBlocks, summary.netBlocksRequired)
        assertTrue(summary.plusDamagesCount > 0)
        assertTrue(summary.minusDamagesCount > 0)
        assertEquals(summary.netBlocksRequired + summary.plusDamagesCount, summary.grossRecommendedPurchase)
        assertEquals(4, draft.stages.size)
        assertTrue(draft.damagesPlusTotal > draft.damagesMinusTotal)
    }

    @Test
    fun roofingWoodQuoteCalculatesTimberAndRoofingSheets() {
        val cfg = RoofingWoodConfig(
            scope = RoofingScope.HIP_ROOF,
            sheetType = RoofingSheetType.LONGSPAN_055,
            buildingWidth = 36.0,
            buildingWidthUnit = DimensionUnit.FT,
            buildingLength = 48.0,
            buildingLengthUnit = DimensionUnit.FT
        )
        val draft = QuotationCalculator.calculateRoofingWood(cfg, defaultRates, startEpoch)
        assertTrue(draft.lineItems.any { it.name.contains("2×6 Rafters") })
        assertTrue(draft.lineItems.any { it.name.contains("Long-Span Aluminium") })
        assertEquals(4, draft.stages.size)
        assertTrue(draft.grandTotal > 0.0)
    }
}
