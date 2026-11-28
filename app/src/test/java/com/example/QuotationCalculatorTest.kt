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

    @Test
    fun artisanServiceItemsContributeToServicesSubtotalAndGrandTotal() {
        val serviceItem = LineItemDraft(
            category = LineItemCategory.SERVICE,
            name = "Site Measurement & Laser Survey",
            specification = "On-site technical inspection",
            quantity = 2.0,
            unit = "visit",
            unitPrice = 15000.0
        )
        val materialItem = LineItemDraft(
            category = LineItemCategory.MATERIAL,
            name = "9-Inch Hollow Block",
            specification = "Sandcrete block",
            quantity = 100.0,
            unit = "blocks",
            unitPrice = 600.0
        )
        val draft = CalculatedQuoteDraft(
            tradeType = TradeType.BLOCKWORK,
            scopeSummary = "Test",
            dimensionSummary = "Test",
            lineItems = listOf(materialItem, serviceItem),
            stages = emptyList(),
            workerCount = 2,
            laborFee = 20000.0,
            logisticsFee = 5000.0
        )
        assertEquals(60000.0, draft.materialsSubtotal, 0.01)
        assertEquals(30000.0, draft.servicesSubtotal, 0.01)
        assertEquals(115000.0, draft.grandTotal, 0.01)
    }

    @Test
    fun userSessionRolesAndSubscriptionQuoteLimitsBehaveCorrectly() {
        val future = System.currentTimeMillis() + 86_400_000L
        val artisan = com.example.data.local.UserSession(
            userId = "u1",
            email = "artisan@example.com",
            fullName = "Chinedu Okafor",
            businessName = "Okafor Metal & Glass",
            businessPhone = "+2348000000001",
            businessAddress = "Lagos",
            role = "ARTISAN",
            subscriptionStartEpoch = 0L,
            subscriptionEndEpoch = future,
            maxQuotes = 5,
            isActive = true,
            sessionToken = "tok",
            authSource = "SUPABASE",
            lastSyncedEpoch = 0L
        )
        assertFalse(artisan.isAdmin)
        assertFalse(artisan.isSiteEngineer)
        assertEquals("Artisan", artisan.roleDisplayLabel())
        assertTrue(artisan.hasRemainingQuoteCapacity(4))
        assertFalse(artisan.hasRemainingQuoteCapacity(5))

        val engineer = artisan.copy(role = "SITE_ENGINEER", maxQuotes = -1)
        assertTrue(engineer.isSiteEngineer)
        assertEquals("Site Engineer", engineer.roleDisplayLabel())
        assertTrue(engineer.hasRemainingQuoteCapacity(500))

        val owner = artisan.copy(role = "ADMIN")
        assertTrue(owner.isAdmin)
        assertEquals("App Owner (Admin)", owner.roleDisplayLabel())
    }
}
