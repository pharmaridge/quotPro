// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example

import com.example.data.local.ArtisanServiceEntity
import com.example.data.local.MaterialRateEntity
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
        assertEquals(5, draft.stages.size)
        assertTrue(draft.stages[0].stageName.contains("Diggers", ignoreCase = true))
        assertTrue(draft.stages[1].stageName.contains("Footing Concrete", ignoreCase = true))
        assertTrue(draft.stages[2].stageName.contains("Foundation Blockwork", ignoreCase = true))
        assertTrue(draft.stages[3].stageName.contains("Superstructure", ignoreCase = true))
        assertTrue(draft.stages[4].stageName.contains("Lintel", ignoreCase = true))
        assertTrue(draft.lineItems.any { it.stageOrder == 1 && it.category == LineItemCategory.LABOR && it.unit == "meters" })
        assertTrue(draft.lineItems.any { it.stageOrder == 2 && it.name.contains("Footing", ignoreCase = true) })
        assertTrue(draft.lineItems.any { it.stageOrder == 5 && it.name.contains("Formwork", ignoreCase = true) })
        assertTrue(draft.damagesPlusTotal > draft.damagesMinusTotal)
    }

    @Test
    fun blockworkDiggersFeeUsesTotalCenterLineMeters() {
        val cfg = BlockworkConfig(
            scope = BlockworkScope.WHOLE_BUILDING,
            wallSegments = listOf(
                WallSegmentEntry(label = "Outer Walls", length = 80.0, lengthUnit = DimensionUnit.M),
                WallSegmentEntry(label = "Inner Walls", length = 51.0, lengthUnit = DimensionUnit.M)
            )
        )
        val draft = QuotationCalculator.calculateBlockwork(cfg, defaultRates, startEpoch)
        val diggersItem = draft.lineItems.first { it.stageOrder == 1 && it.category == LineItemCategory.LABOR }
        assertEquals(131.0, diggersItem.quantity, 0.01)
        assertEquals("meters", diggersItem.unit)
        assertEquals(1500.0, diggersItem.unitPrice, 0.01)
        assertEquals(196500.0, diggersItem.totalPrice, 0.01)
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

    @Test
    fun aluminumApproachesAlterBomAndPricing() {
        val full = AluminumConfig(approach = AluminumApproach.FULL_SUPPLY_AND_INSTALL)
        val area = full.copy(approach = AluminumApproach.PRE_CUT_BY_AREA_SQM)
        val laborOnly = full.copy(approach = AluminumApproach.LABOR_AND_ACCESSORIES_ONLY)

        val fullDraft = QuotationCalculator.calculateAluminum(full, defaultRates, startEpoch)
        val areaDraft = QuotationCalculator.calculateAluminum(area, defaultRates, startEpoch)
        val laborOnlyDraft = QuotationCalculator.calculateAluminum(laborOnly, defaultRates, startEpoch)

        assertTrue(fullDraft.lineItems.any { it.name.contains("Outer Frame") })
        assertTrue(areaDraft.lineItems.any { it.name.contains("Pre-Cut Glazed Package") })
        assertFalse(laborOnlyDraft.lineItems.any { it.name.contains("Outer Frame") })
        assertFalse(laborOnlyDraft.lineItems.any { it.name.contains("Glass") })
        assertTrue(fullDraft.grandTotal > laborOnlyDraft.grandTotal)
    }

    @Test
    fun weldingApproachesTailorSteelCladdingAndRehab() {
        val clad = WeldingConfig(approach = WeldingApproach.HEAVY_CUSTOM_FULL_CLAD)
        val open = clad.copy(approach = WeldingApproach.OPEN_GRILLE_LIGHTWEIGHT)
        val rehab = clad.copy(approach = WeldingApproach.REPAIR_REHAB_REWORK)

        val cladDraft = QuotationCalculator.calculateWelding(clad, defaultRates, startEpoch)
        val openDraft = QuotationCalculator.calculateWelding(open, defaultRates, startEpoch)
        val rehabDraft = QuotationCalculator.calculateWelding(rehab, defaultRates, startEpoch)

        assertTrue(cladDraft.lineItems.any { it.name.contains("Mild Steel Sheet") })
        assertFalse(openDraft.lineItems.any { it.name.contains("Mild Steel Sheet") })
        assertTrue(rehabDraft.lineItems.any { it.name.contains("Patch") })
        assertTrue(cladDraft.grandTotal > openDraft.grandTotal)
        assertTrue(openDraft.grandTotal > rehabDraft.grandTotal)
    }

    @Test
    fun blockworkApproachesIncludePlasteringOrMasonryOnly() {
        val standard = BlockworkConfig(approach = BlockworkApproach.STANDARD_MORTAR_WITH_REBAR)
        val masonryOnly = standard.copy(approach = BlockworkApproach.MASONRY_LAYING_ONLY)
        val withPlaster = standard.copy(approach = BlockworkApproach.FULL_BLOCKWORK_WITH_PLASTERING)

        val stdDraft = QuotationCalculator.calculateBlockwork(standard, defaultRates, startEpoch)
        val masonryDraft = QuotationCalculator.calculateBlockwork(masonryOnly, defaultRates, startEpoch)
        val plasterDraft = QuotationCalculator.calculateBlockwork(withPlaster, defaultRates, startEpoch)

        assertTrue(stdDraft.lineItems.any { it.name.contains("Y12") })
        assertFalse(masonryDraft.lineItems.any { it.name.contains("Y12") })
        assertTrue(plasterDraft.lineItems.any { it.name.contains("Plastering") })
        assertTrue(plasterDraft.grandTotal > stdDraft.grandTotal)
        assertTrue(stdDraft.grandTotal > masonryDraft.grandTotal)
    }

    @Test
    fun roofingApproachesTailorTrussAndSheetReRoofing() {
        val kingpost = RoofingWoodConfig(approach = RoofingApproach.TIMBER_KINGPOST_TRUSS)
        val ridgeBeam = kingpost.copy(approach = RoofingApproach.CLOSE_COUPLE_RIDGE_BEAM)
        val reRoof = kingpost.copy(approach = RoofingApproach.RE_ROOF_SHEETS_ONLY)

        val kpDraft = QuotationCalculator.calculateRoofingWood(kingpost, defaultRates, startEpoch)
        val rbDraft = QuotationCalculator.calculateRoofingWood(ridgeBeam, defaultRates, startEpoch)
        val rrDraft = QuotationCalculator.calculateRoofingWood(reRoof, defaultRates, startEpoch)

        assertTrue(kpDraft.lineItems.any { it.name.contains("2×6 Rafters & Tie Beams") })
        assertTrue(rbDraft.lineItems.any { it.name.contains("2×6 Ridge Board") })
        assertFalse(rrDraft.lineItems.any { it.name.contains("3×4 Hardwood") })
        assertFalse(rrDraft.lineItems.any { it.name.contains("2×6") })
        assertTrue(rrDraft.lineItems.any { it.name.contains("Purlin Replacement Allowance") })
        assertTrue(kpDraft.grandTotal > rbDraft.grandTotal)
        assertTrue(rbDraft.grandTotal > rrDraft.grandTotal)
    }

    @Test
    fun stackedBusinessVerticalsAreParsedAndEnforcedPerAccount() {
        val future = System.currentTimeMillis() + 86_400_000L
        val stacked = com.example.data.local.UserSession(
            userId = "u2",
            email = "stack@example.com",
            fullName = "Bamidele Ade",
            businessName = "Ade Metal & Roof",
            businessPhone = "+2348000000002",
            businessAddress = "Abuja",
            role = "ARTISAN",
            subscriptionStartEpoch = 0L,
            subscriptionEndEpoch = future,
            maxQuotes = 10,
            allowedVerticals = listOf("WELDING", "ROOFING_WOOD"),
            isActive = true,
            sessionToken = "tok",
            authSource = "LOCAL_OFFLINE",
            lastSyncedEpoch = 0L
        )
        assertEquals(listOf(TradeType.WELDING, TradeType.ROOFING_WOOD), stacked.enabledTrades())
        assertTrue(stacked.supportsTrade(TradeType.WELDING))
        assertFalse(stacked.supportsTrade(TradeType.ALUMINUM))
        assertFalse(stacked.supportsTrade(TradeType.BLOCKWORK))
    }

    @Test
    fun electricalPlumbingAndSolarCalculationsProduceDetailedNigerianQuotes() {
        val elecDraft = QuotationCalculator.calculateElectrical(
            ElectricalConfig(approach = ElectricalApproach.FULL_FIRST_AND_SECOND_FIX),
            defaultRates,
            startEpoch
        )
        assertTrue(elecDraft.lineItems.any { it.name.contains("1.5mm") })
        assertTrue(elecDraft.lineItems.any { it.name.contains("DB") })
        assertTrue(elecDraft.grandTotal > 500_000.0)

        val pipingOnly = QuotationCalculator.calculateElectrical(
            ElectricalConfig(approach = ElectricalApproach.CONCEALED_CONDUIT_PIPING_ONLY),
            defaultRates,
            startEpoch
        )
        assertFalse(pipingOnly.lineItems.any { it.name.contains("1.5mm") })
        assertTrue(elecDraft.grandTotal > pipingOnly.grandTotal)

        val plumbDraft = QuotationCalculator.calculatePlumbing(
            PlumbingConfig(approach = PlumbingApproach.FULL_FIRST_AND_SECOND_FIX, includeOverheadTankAndPump = true),
            defaultRates,
            startEpoch
        )
        assertTrue(plumbDraft.lineItems.any { it.name.contains("Geepee") })
        assertTrue(plumbDraft.lineItems.any { it.name.contains("PPR") })
        assertTrue(plumbDraft.grandTotal > 500_000.0)

        val solarDraft = QuotationCalculator.calculateSolar(
            SolarConfig(approach = SolarApproach.COMPLETE_HYBRID_SOLAR_SYSTEM),
            defaultRates,
            startEpoch
        )
        assertTrue(solarDraft.lineItems.any { it.name.contains("Inverter") })
        assertTrue(solarDraft.lineItems.any { it.name.contains("Monocrystalline") })
        assertTrue(solarDraft.grandTotal > 1_500_000.0)
    }

    @Test
    fun laborOnlyModeGeneratesItemizedLaborScheduleAndClientMaterialChecklist() {
        val solarLaborOnly = QuotationCalculator.calculateLaborOnly(
            tradeType = TradeType.SOLAR,
            aluminumConfig = AluminumConfig(),
            weldingConfig = WeldingConfig(),
            blockworkConfig = BlockworkConfig(),
            roofingWoodConfig = RoofingWoodConfig(),
            electricalConfig = ElectricalConfig(),
            plumbingConfig = PlumbingConfig(),
            solarConfig = SolarConfig(),
            rates = defaultRates,
            startDateEpoch = startEpoch,
            workerCount = 2,
            customLaborFee = null,
            logisticsFee = 20000.0,
            includeMinorConsumables = false
        )
        assertEquals(QuoteExecutionMode.LABOR_ONLY, solarLaborOnly.executionMode)
        assertEquals(0.0, solarLaborOnly.materialsSubtotal, 0.01)
        assertTrue(solarLaborOnly.itemizedLaborSubtotal > 0.0)
        assertEquals(solarLaborOnly.itemizedLaborSubtotal + 20000.0, solarLaborOnly.grandTotal, 0.01)
        assertTrue(solarLaborOnly.clientSuppliedChecklist.isNotEmpty())
        assertTrue(solarLaborOnly.lineItems.all { it.category == LineItemCategory.LABOR })

        val elecWithSundries = QuotationCalculator.calculateLaborOnly(
            tradeType = TradeType.ELECTRICAL,
            aluminumConfig = AluminumConfig(),
            weldingConfig = WeldingConfig(),
            blockworkConfig = BlockworkConfig(),
            roofingWoodConfig = RoofingWoodConfig(),
            electricalConfig = ElectricalConfig(),
            plumbingConfig = PlumbingConfig(),
            solarConfig = SolarConfig(),
            rates = defaultRates,
            startDateEpoch = startEpoch,
            workerCount = 2,
            customLaborFee = null,
            logisticsFee = 15000.0,
            includeMinorConsumables = true
        )
        assertTrue(elecWithSundries.materialsSubtotal > 0.0)
        assertEquals(1, elecWithSundries.lineItems.count { it.category == LineItemCategory.MATERIAL })
        assertTrue(elecWithSundries.clientSuppliedChecklist.size >= 4)
    }

    @Test
    fun maintenanceCatalogAndCalculatorCoverAllSevenVerticals() {
        TradeType.entries.forEach { trade ->
            val tasks = MaintenanceCatalog.tasksForTrade(trade)
            assertTrue("Expected maintenance tasks for $trade", tasks.size >= 4)

            val withParts = QuotationCalculator.calculateMaintenance(
                tradeType = trade,
                config = MaintenanceConfig(
                    selectedTaskIds = setOf(tasks.first().id),
                    unitsOrPointsCount = 3,
                    urgency = MaintenanceUrgency.URGENT_SAME_DAY,
                    includeReplacementParts = true
                ),
                startDateEpoch = startEpoch
            )
            assertEquals(QuoteExecutionMode.MAINTENANCE, withParts.executionMode)
            assertTrue(withParts.materialsSubtotal > 0.0)
            assertTrue(withParts.effectiveLaborFee > 0.0)

            val serviceLaborOnly = QuotationCalculator.calculateMaintenance(
                tradeType = trade,
                config = MaintenanceConfig(
                    selectedTaskIds = setOf(tasks.first().id),
                    unitsOrPointsCount = 3,
                    urgency = MaintenanceUrgency.STANDARD,
                    includeReplacementParts = false
                ),
                startDateEpoch = startEpoch
            )
            assertEquals(0.0, serviceLaborOnly.materialsSubtotal, 0.01)
            assertTrue(withParts.grandTotal > serviceLaborOnly.grandTotal)
        }
    }

    @Test
    fun allVerticalsTagEveryItemAndLaborWithValidStageMetadata() {
        val plasterBlockwork = QuotationCalculator.calculateBlockwork(
            BlockworkConfig(
                scope = BlockworkScope.WHOLE_BUILDING,
                approach = BlockworkApproach.FULL_BLOCKWORK_WITH_PLASTERING
            ),
            defaultRates,
            startEpoch
        )
        assertEquals(6, plasterBlockwork.stages.size)

        val fullDrafts = listOf(
            QuotationCalculator.calculateAluminum(AluminumConfig(), defaultRates, startEpoch),
            QuotationCalculator.calculateWelding(WeldingConfig(), defaultRates, startEpoch),
            plasterBlockwork,
            QuotationCalculator.calculateRoofingWood(RoofingWoodConfig(), defaultRates, startEpoch),
            QuotationCalculator.calculateElectrical(ElectricalConfig(), defaultRates, startEpoch),
            QuotationCalculator.calculatePlumbing(PlumbingConfig(), defaultRates, startEpoch),
            QuotationCalculator.calculateSolar(SolarConfig(), defaultRates, startEpoch),
            QuotationCalculator.calculateTiling(TilingConfig(), defaultRates, startEpoch),
            QuotationCalculator.calculatePop(PopConfig(), defaultRates, startEpoch)
        )

        fullDrafts.forEach { draft ->
            val maxStage = draft.stages.size
            assertTrue("Expected multiple stages for ${draft.tradeType}", maxStage >= 2)
            assertTrue("Expected line items for ${draft.tradeType}", draft.lineItems.isNotEmpty())
            assertTrue(
                "Expected itemized stage LABOR lines for ${draft.tradeType}",
                draft.lineItems.any { it.category == LineItemCategory.LABOR }
            )
            draft.lineItems.forEach { item ->
                assertTrue(
                    "Invalid stageOrder ${item.stageOrder} for ${draft.tradeType} / ${item.name}",
                    item.stageOrder in 1..maxStage
                )
                assertTrue(
                    "Blank stageName for ${draft.tradeType} / ${item.name}",
                    item.stageName.isNotBlank()
                )
            }
        }

        TradeType.entries.forEach { trade ->
            val laborDraft = QuotationCalculator.calculateLaborOnly(
                tradeType = trade,
                aluminumConfig = AluminumConfig(),
                weldingConfig = WeldingConfig(),
                blockworkConfig = BlockworkConfig(),
                roofingWoodConfig = RoofingWoodConfig(),
                electricalConfig = ElectricalConfig(),
                plumbingConfig = PlumbingConfig(),
                solarConfig = SolarConfig(),
                rates = defaultRates,
                startDateEpoch = startEpoch,
                workerCount = trade.defaultWorkers,
                customLaborFee = null,
                logisticsFee = 10000.0,
                includeMinorConsumables = false
            )
            val maxStage = laborDraft.stages.size
            assertTrue("Expected stages for labor-only $trade", maxStage >= 2)
            laborDraft.lineItems.forEach { item ->
                assertTrue(
                    "Invalid labor-only stageOrder ${item.stageOrder} for $trade / ${item.name}",
                    item.stageOrder in 1..maxStage
                )
                assertTrue(item.stageName.isNotBlank())
            }
        }
    }

    @Test
    fun laborOnlyChecklistContainsNoSquareBracketsAndRespectsSolarToggles() {
        TradeType.entries.forEach { trade ->
            val draft = QuotationCalculator.calculateLaborOnly(
                tradeType = trade,
                aluminumConfig = AluminumConfig(),
                weldingConfig = WeldingConfig(),
                blockworkConfig = BlockworkConfig(),
                roofingWoodConfig = RoofingWoodConfig(),
                electricalConfig = ElectricalConfig(),
                plumbingConfig = PlumbingConfig(),
                solarConfig = SolarConfig(includeDcAcProtectionAndEarthing = true, includeSteelBatteryRack = true),
                rates = defaultRates,
                startDateEpoch = startEpoch,
                workerCount = trade.defaultWorkers,
                customLaborFee = null,
                logisticsFee = 10000.0,
                includeMinorConsumables = false
            )
            draft.clientSuppliedChecklist.forEach { entry ->
                assertFalse("Checklist entry must not contain '[': $entry", entry.contains('['))
                assertFalse("Checklist entry must not contain ']': $entry", entry.contains(']'))
            }
        }

        val solarWithoutExtras = QuotationCalculator.calculateLaborOnly(
            tradeType = TradeType.SOLAR,
            aluminumConfig = AluminumConfig(),
            weldingConfig = WeldingConfig(),
            blockworkConfig = BlockworkConfig(),
            roofingWoodConfig = RoofingWoodConfig(),
            electricalConfig = ElectricalConfig(),
            plumbingConfig = PlumbingConfig(),
            solarConfig = SolarConfig(includeDcAcProtectionAndEarthing = false, includeSteelBatteryRack = false),
            rates = defaultRates,
            startDateEpoch = startEpoch,
            workerCount = 2,
            customLaborFee = null,
            logisticsFee = 10000.0,
            includeMinorConsumables = false
        )
        assertFalse(solarWithoutExtras.clientSuppliedChecklist.any { it.contains("Battery Stand") })
        assertFalse(solarWithoutExtras.clientSuppliedChecklist.any { it.contains("SPD Surge") })
    }

    @Test
    fun verticalsTailorHardwareAndMaterialsToNigerianMarketSubtypes() {
        val casement = QuotationCalculator.calculateAluminum(
            AluminumConfig(subtype = AluminumWorkSubtype.CASEMENT_WINDOW),
            defaultRates,
            startEpoch
        )
        assertTrue(casement.lineItems.any { it.name.contains("Friction Stays") })

        val gate = QuotationCalculator.calculateWelding(
            WeldingConfig(subtype = WeldingWorkSubtype.DOUBLE_SWING_GATE),
            defaultRates,
            startEpoch
        )
        val burglary = QuotationCalculator.calculateWelding(
            WeldingConfig(subtype = WeldingWorkSubtype.WINDOW_BURGLARY),
            defaultRates,
            startEpoch
        )
        assertTrue(gate.lineItems.any { it.name.contains("Gate Lock") })
        assertTrue(burglary.lineItems.any { it.name.contains("Wall Anchor Lugs") })
        val gateHw = gate.lineItems.first { it.name.contains("Gate Lock") }.unitPrice
        val burgHw = burglary.lineItems.first { it.name.contains("Wall Anchor Lugs") }.unitPrice
        assertTrue(gateHw > burgHw)

        val stoneCoated = QuotationCalculator.calculateRoofingWood(
            RoofingWoodConfig(sheetType = RoofingSheetType.STONE_COATED),
            defaultRates,
            startEpoch
        )
        assertTrue(stoneCoated.lineItems.any { it.name.contains("Stone-Coated Black-Head") })

        val stdPpr = QuotationCalculator.calculatePlumbing(
            PlumbingConfig(pipeGrade = PlumbingPipeGrade.STANDARD_PPR_NIGERIAN),
            defaultRates,
            startEpoch
        )
        assertTrue(stdPpr.lineItems.any { it.name.contains("Standard Green PPR") && it.name.contains("32mm") })
    }

    @Test
    fun tilingAndPopCalculateStageWiseNigerianBoqAndLaborOnly() {
        val tilingDraft = QuotationCalculator.calculateTiling(
            TilingConfig(
                approach = TilingApproach.FULL_FLOOR_AND_WALL_TILING,
                tileFormat = TileFormatOption.PORCELAIN_80X80,
                beddingMethod = TileBeddingMethod.TILE_ADHESIVE_GUM
            ),
            defaultRates,
            startEpoch
        )
        assertEquals(TradeType.TILING, tilingDraft.tradeType)
        assertEquals(3, tilingDraft.stages.size)
        assertTrue(tilingDraft.lineItems.any { it.name.contains("Adhesive Gum") })
        assertTrue(tilingDraft.lineItems.any { it.name.contains("80×80cm Royal Floor Tile") })
        assertTrue(tilingDraft.grandTotal > 400_000.0)

        val popDraft = QuotationCalculator.calculatePop(
            PopConfig(
                approach = PopApproach.CLASSIC_CAST_POP_DESIGN,
                complexity = PopDesignComplexity.LUXURY_3D_COFFERED
            ),
            defaultRates,
            startEpoch
        )
        assertEquals(TradeType.POP, popDraft.tradeType)
        assertEquals(3, popDraft.stages.size)
        assertTrue(popDraft.lineItems.any { it.name.contains("Casting Powder") })
        assertTrue(popDraft.lineItems.any { it.name.contains("Filasse") })
        assertTrue(popDraft.grandTotal > 300_000.0)

        val popLaborOnly = QuotationCalculator.calculateLaborOnly(
            tradeType = TradeType.POP,
            aluminumConfig = AluminumConfig(),
            weldingConfig = WeldingConfig(),
            blockworkConfig = BlockworkConfig(),
            roofingWoodConfig = RoofingWoodConfig(),
            electricalConfig = ElectricalConfig(),
            plumbingConfig = PlumbingConfig(),
            solarConfig = SolarConfig(),
            tilingConfig = TilingConfig(),
            popConfig = PopConfig(),
            rates = defaultRates,
            startDateEpoch = startEpoch,
            workerCount = 3,
            customLaborFee = null,
            logisticsFee = 20000.0,
            includeMinorConsumables = false
        )
        assertEquals(0.0, popLaborOnly.materialsSubtotal, 0.01)
        assertTrue(popLaborOnly.clientSuppliedChecklist.any { it.contains("Casting Powder") })
        assertTrue(popLaborOnly.itemizedLaborSubtotal > 0.0)
    }

    @Test
    fun practitionerTiersEnrichEngineeringSpecsWithoutChangingStageTotals() {
        val artisanDraft = QuotationCalculator.calculateElectrical(
            config = ElectricalConfig(),
            rates = defaultRates,
            startDateEpoch = startEpoch,
            practitionerTier = PractitionerTier.EXPRESS_ARTISAN
        )
        val engineerDraft = QuotationCalculator.calculateElectrical(
            config = ElectricalConfig(),
            rates = defaultRates,
            startDateEpoch = startEpoch,
            practitionerTier = PractitionerTier.ENGINEER_QS_PRO
        )
        assertTrue(artisanDraft.lineItems.none { it.specification.contains("Megger") })
        assertTrue(engineerDraft.lineItems.any { it.specification.contains("Megger") })
        assertEquals(artisanDraft.grandTotal, engineerDraft.grandTotal, 0.01)
    }

    @Test
    fun newNigerianMarketGradesAndTogglesProduceExpectedBoqLinesAcrossAllNineVerticals() {
        val alumDraft = QuotationCalculator.calculateAluminum(
            AluminumConfig(glassOption = GlassOption.TEMPERED_6MM, includeBurglaryBars = true),
            defaultRates,
            startEpoch,
            practitionerTier = PractitionerTier.ENGINEER_QS_PRO
        )
        assertTrue(alumDraft.lineItems.any { it.name.contains("Burglary Grille Bars") })
        assertTrue(alumDraft.lineItems.any { it.specification.contains("Micrometer") })

        val weldStd = QuotationCalculator.calculateWelding(
            WeldingConfig(steelWallGauge = SteelWallGauge.STANDARD_1_5MM),
            defaultRates,
            startEpoch
        )
        val weldHeavy = QuotationCalculator.calculateWelding(
            WeldingConfig(
                steelWallGauge = SteelWallGauge.HEAVY_2_0MM,
                includeBodyFillerPutty = true,
                includeSiteGeneratorFuel = true
            ),
            defaultRates,
            startEpoch
        )
        assertTrue(weldHeavy.lineItems.any { it.name.contains("Body Filler Putty") })
        assertTrue(weldHeavy.lineItems.any { it.name.contains("Generator Fuel") })
        assertTrue(weldHeavy.grandTotal > weldStd.grandTotal)

        val blockOversite = QuotationCalculator.calculateBlockwork(
            BlockworkConfig(
                concreteMixGrade = ConcreteMixGrade.STRUCTURAL_1_2_4,
                includeHardcoreDpmAndOversite = true
            ),
            defaultRates,
            startEpoch
        )
        assertTrue(blockOversite.lineItems.any { it.name.contains("Hardcore") || it.name.contains("DPM") || it.name.contains("Oversite") })

        val roofHeavy = QuotationCalculator.calculateRoofingWood(
            RoofingWoodConfig(
                sheetType = RoofingSheetType.LONGSPAN_070,
                timberGrade = TimberSpeciesGrade.HEAVY_IROKO_MAHOGANY
            ),
            defaultRates,
            startEpoch,
            practitionerTier = PractitionerTier.ENGINEER_QS_PRO
        )
        val roofStd = QuotationCalculator.calculateRoofingWood(
            RoofingWoodConfig(
                sheetType = RoofingSheetType.LONGSPAN_045,
                timberGrade = TimberSpeciesGrade.TREATED_OBECHE
            ),
            defaultRates,
            startEpoch
        )
        assertTrue(roofHeavy.grandTotal > roofStd.grandTotal)
        assertTrue(roofHeavy.lineItems.any { it.specification.contains("Caliper") })

        val elecExec = QuotationCalculator.calculateElectrical(
            ElectricalConfig(
                accessoryTier = ElectricalAccessoryTier.EXECUTIVE_SCHNEIDER,
                includeInverterReadySplit = true
            ),
            defaultRates,
            startEpoch
        )
        assertTrue(elecExec.lineItems.any { it.name.contains("Split Busbar") })

        val plumbTower = QuotationCalculator.calculatePlumbing(
            PlumbingConfig(
                tankCapacity = TankCapacityOption.GEEPEE_5000L,
                includeTankSteelTower = true
            ),
            defaultRates,
            startEpoch
        )
        assertTrue(plumbTower.lineItems.any { it.name.contains("Tank Stanchion Stand") })

        val solarTilt = QuotationCalculator.calculateSolar(
            SolarConfig(includeRoofTiltBrackets = true),
            defaultRates,
            startEpoch
        )
        assertTrue(solarTilt.lineItems.any { it.name.contains("Tilt Brackets") })

        val tileWet = QuotationCalculator.calculateTiling(
            TilingConfig(
                layoutPattern = TileLayoutPattern.DIAGONAL_BRICKBOND,
                includeWetZoneWaterproofing = true
            ),
            defaultRates,
            startEpoch,
            practitionerTier = PractitionerTier.ENGINEER_QS_PRO
        )
        assertTrue(tileWet.lineItems.any { it.name.contains("Waterproof Tanking") })
        assertTrue(tileWet.lineItems.any { it.specification.contains("caliber") })

        val popShadow = QuotationCalculator.calculatePop(
            PopConfig(includeShadowGapAndMoldTrim = true),
            defaultRates,
            startEpoch,
            practitionerTier = PractitionerTier.ENGINEER_QS_PRO
        )
        assertTrue(popShadow.lineItems.any { it.name.contains("Shadow-Gap") })
        assertTrue(popShadow.lineItems.any { it.specification.contains("Laser datum") })
    }

    @Test
    fun allNineVerticalsDifferentiateLowMidHighNigerianReasoning() {
        val fullCalculators: List<Pair<TradeType, (PractitionerTier) -> CalculatedQuoteDraft>> = listOf(
            TradeType.ALUMINUM to { tier -> QuotationCalculator.calculateAluminum(AluminumConfig(), defaultRates, startEpoch, practitionerTier = tier) },
            TradeType.WELDING to { tier -> QuotationCalculator.calculateWelding(WeldingConfig(), defaultRates, startEpoch, practitionerTier = tier) },
            TradeType.BLOCKWORK to { tier -> QuotationCalculator.calculateBlockwork(BlockworkConfig(), defaultRates, startEpoch, practitionerTier = tier) },
            TradeType.ROOFING_WOOD to { tier -> QuotationCalculator.calculateRoofingWood(RoofingWoodConfig(), defaultRates, startEpoch, practitionerTier = tier) },
            TradeType.ELECTRICAL to { tier -> QuotationCalculator.calculateElectrical(ElectricalConfig(), defaultRates, startEpoch, practitionerTier = tier) },
            TradeType.PLUMBING to { tier -> QuotationCalculator.calculatePlumbing(PlumbingConfig(), defaultRates, startEpoch, practitionerTier = tier) },
            TradeType.SOLAR to { tier -> QuotationCalculator.calculateSolar(SolarConfig(), defaultRates, startEpoch, practitionerTier = tier) },
            TradeType.TILING to { tier -> QuotationCalculator.calculateTiling(TilingConfig(), defaultRates, startEpoch, practitionerTier = tier) },
            TradeType.POP to { tier -> QuotationCalculator.calculatePop(PopConfig(), defaultRates, startEpoch, practitionerTier = tier) }
        )

        fullCalculators.forEach { (trade, runCalc) ->
            val low = runCalc(PractitionerTier.EXPRESS_ARTISAN)
            val mid = runCalc(PractitionerTier.MASTER_FOREMAN)
            val high = runCalc(PractitionerTier.ENGINEER_QS_PRO)

            assertEquals("Total must remain invariant across tiers for $trade", low.grandTotal, mid.grandTotal, 0.01)
            assertEquals("Total must remain invariant across tiers for $trade", mid.grandTotal, high.grandTotal, 0.01)

            val lowSpecs = low.lineItems.map { it.specification }
            val midSpecs = mid.lineItems.map { it.specification }
            val highSpecs = high.lineItems.map { it.specification }

            assertNotEquals("Expected Artisan vs Foreman spec differentiation for $trade", lowSpecs, midSpecs)
            assertNotEquals("Expected Foreman vs Engineer spec differentiation for $trade", midSpecs, highSpecs)
            assertNotEquals("Expected Artisan vs Engineer spec differentiation for $trade", lowSpecs, highSpecs)
        }

        // Verify trade-specific Nigerian engineering benchmarks on high tier
        val elecHigh = QuotationCalculator.calculateElectrical(ElectricalConfig(), defaultRates, startEpoch, practitionerTier = PractitionerTier.ENGINEER_QS_PRO)
        val elecMid = QuotationCalculator.calculateElectrical(ElectricalConfig(), defaultRates, startEpoch, practitionerTier = PractitionerTier.MASTER_FOREMAN)
        assertTrue(elecHigh.lineItems.any { it.specification.contains("Megger") })
        assertTrue(elecMid.lineItems.none { it.specification.contains("Megger") })

        val blockHigh = QuotationCalculator.calculateBlockwork(BlockworkConfig(), defaultRates, startEpoch, practitionerTier = PractitionerTier.ENGINEER_QS_PRO)
        assertTrue(blockHigh.lineItems.any { it.specification.contains("NIS 87") })

        val plumbHigh = QuotationCalculator.calculatePlumbing(PlumbingConfig(), defaultRates, startEpoch, practitionerTier = PractitionerTier.ENGINEER_QS_PRO)
        assertTrue(plumbHigh.lineItems.any { it.specification.contains("6-bar") })

        val solarHigh = QuotationCalculator.calculateSolar(SolarConfig(), defaultRates, startEpoch, practitionerTier = PractitionerTier.ENGINEER_QS_PRO)
        assertTrue(solarHigh.lineItems.any { it.specification.contains("Voc") })

        val weldHigh = QuotationCalculator.calculateWelding(WeldingConfig(), defaultRates, startEpoch, practitionerTier = PractitionerTier.ENGINEER_QS_PRO)
        assertTrue(weldHigh.lineItems.any { it.specification.contains("Vernier") })

        // Verify Maintenance tier differentiation too
        val maintLow = QuotationCalculator.calculateMaintenance(
            tradeType = TradeType.ELECTRICAL,
            config = MaintenanceConfig(),
            startDateEpoch = startEpoch,
            practitionerTier = PractitionerTier.EXPRESS_ARTISAN
        )
        val maintHigh = QuotationCalculator.calculateMaintenance(
            tradeType = TradeType.ELECTRICAL,
            config = MaintenanceConfig(),
            startDateEpoch = startEpoch,
            practitionerTier = PractitionerTier.ENGINEER_QS_PRO
        )
        assertEquals(maintLow.grandTotal, maintHigh.grandTotal, 0.01)
        assertNotEquals(maintLow.lineItems.map { it.specification }, maintHigh.lineItems.map { it.specification })
        assertTrue(maintHigh.lineItems.any { it.specification.contains("compliance verification") || it.specification.contains("QC sign-off") })
    }

    @Test
    fun blockworkSupportsModularLintelOnlyPillarsOnlyAndLintelWithCourses() {
        val lintelOnly = QuotationCalculator.calculateBlockwork(
            config = BlockworkConfig(customPhases = setOf(BlockworkPhase.LINTEL_BEAM_CONCRETE)),
            rates = defaultRates,
            startDateEpoch = startEpoch
        )
        assertEquals(1, lintelOnly.stages.size)
        assertEquals(100, lintelOnly.stages.sumOf { it.milestonePercent })
        assertNull(lintelOnly.blockDamageSummary)
        assertTrue(lintelOnly.lineItems.any { it.name.contains("Lintel") || it.name.contains("Beam") })
        assertTrue(lintelOnly.lineItems.none { it.name.contains("Excavation") })
        assertTrue(lintelOnly.lineItems.none { it.name.contains("Hollow Block") || it.name.contains("Partition Block") })
        assertTrue(lintelOnly.grandTotal > 0.0)

        val pillarsOnly = QuotationCalculator.calculateBlockwork(
            config = BlockworkConfig(
                pillarCount = 10,
                pillarHeightMeters = 3.2,
                customPhases = setOf(BlockworkPhase.COLUMNS_PILLARS)
            ),
            rates = defaultRates,
            startDateEpoch = startEpoch
        )
        assertEquals(1, pillarsOnly.stages.size)
        assertEquals(100, pillarsOnly.stages.sumOf { it.milestonePercent })
        assertNull(pillarsOnly.blockDamageSummary)
        assertTrue(pillarsOnly.lineItems.any { it.name.contains("Column") || it.name.contains("Pillar") })
        assertTrue(pillarsOnly.grandTotal > 0.0)

        val lintelPlusCourses = QuotationCalculator.calculateBlockwork(
            config = BlockworkConfig(
                coursesAboveLintel = 3,
                customPhases = setOf(BlockworkPhase.LINTEL_BEAM_CONCRETE, BlockworkPhase.UPPER_COURSES_ABOVE_LINTEL)
            ),
            rates = defaultRates,
            startDateEpoch = startEpoch
        )
        assertEquals(2, lintelPlusCourses.stages.size)
        assertEquals(listOf(1, 2), lintelPlusCourses.stages.map { it.stageOrder })
        assertEquals(100, lintelPlusCourses.stages.sumOf { it.milestonePercent })
        assertNotNull(lintelPlusCourses.blockDamageSummary)
        assertTrue(lintelPlusCourses.grandTotal > lintelOnly.grandTotal)

        val lintelLaborOnly = QuotationCalculator.calculateLaborOnly(
            tradeType = TradeType.BLOCKWORK,
            aluminumConfig = AluminumConfig(),
            weldingConfig = WeldingConfig(),
            blockworkConfig = BlockworkConfig(customPhases = setOf(BlockworkPhase.LINTEL_BEAM_CONCRETE)),
            roofingWoodConfig = RoofingWoodConfig(),
            electricalConfig = ElectricalConfig(),
            plumbingConfig = PlumbingConfig(),
            solarConfig = SolarConfig(),
            rates = defaultRates,
            startDateEpoch = startEpoch,
            workerCount = 3,
            customLaborFee = null,
            logisticsFee = 15000.0,
            includeMinorConsumables = false
        )
        assertEquals(1, lintelLaborOnly.stages.size)
        assertEquals(0.0, lintelLaborOnly.materialsSubtotal, 0.01)
        assertTrue(lintelLaborOnly.itemizedLaborSubtotal > 0.0)
        assertTrue(lintelLaborOnly.clientSuppliedChecklist.none { it.contains("Block") })
    }

    @Test
    fun modularPhaseFilteringWorksAcrossAllOtherEightVerticals() {
        val alumSiteOnly = QuotationCalculator.calculateAluminum(
            AluminumConfig(customPhases = setOf(AluminumPhase.SITE_ANCHORING_SEALING)),
            defaultRates,
            startEpoch
        )
        assertEquals(1, alumSiteOnly.stages.size)
        assertEquals(100, alumSiteOnly.stages.sumOf { it.milestonePercent })
        assertTrue(alumSiteOnly.lineItems.all { it.stageOrder == 1 })

        val weldFrameOnly = QuotationCalculator.calculateWelding(
            WeldingConfig(customPhases = setOf(WeldingPhase.CUTTING_FRAMING)),
            defaultRates,
            startEpoch
        )
        assertEquals(1, weldFrameOnly.stages.size)
        assertTrue(weldFrameOnly.lineItems.all { it.stageOrder == 1 })

        val roofSheetsOnly = QuotationCalculator.calculateRoofingWood(
            RoofingWoodConfig(customPhases = setOf(RoofingPhase.ROOF_SHEETS_FLASHING)),
            defaultRates,
            startEpoch
        )
        assertEquals(1, roofSheetsOnly.stages.size)
        assertTrue(roofSheetsOnly.lineItems.any { it.name.contains("Sheet") || it.name.contains("Ridge") })

        val elecConduitOnly = QuotationCalculator.calculateElectrical(
            ElectricalConfig(customPhases = setOf(ElectricalWorkPhase.CONDUIT_PIPING)),
            defaultRates,
            startEpoch
        )
        assertEquals(1, elecConduitOnly.stages.size)
        assertTrue(elecConduitOnly.lineItems.any { it.name.contains("Conduit") })

        val plumbSanitaryOnly = QuotationCalculator.calculatePlumbing(
            PlumbingConfig(customPhases = setOf(PlumbingPhase.SANITARY_WARES_HEATERS)),
            defaultRates,
            startEpoch
        )
        assertEquals(1, plumbSanitaryOnly.stages.size)
        assertTrue(plumbSanitaryOnly.lineItems.all { it.stageOrder == 1 })

        val solarPvOnly = QuotationCalculator.calculateSolar(
            SolarConfig(customPhases = setOf(SolarPhase.PV_ARRAY_RAILS)),
            defaultRates,
            startEpoch
        )
        assertEquals(1, solarPvOnly.stages.size)
        assertTrue(solarPvOnly.lineItems.any { it.name.contains("Solar Panel") })

        val tileLayingOnly = QuotationCalculator.calculateTiling(
            TilingConfig(customPhases = setOf(TilingPhase.TILE_LAYING)),
            defaultRates,
            startEpoch
        )
        assertEquals(1, tileLayingOnly.stages.size)
        assertTrue(tileLayingOnly.lineItems.all { it.stageOrder == 1 })

        val popCastOnly = QuotationCalculator.calculatePop(
            PopConfig(customPhases = setOf(PopPhase.CASTING_OR_BOARDING)),
            defaultRates,
            startEpoch
        )
        assertEquals(1, popCastOnly.stages.size)
        assertTrue(popCastOnly.lineItems.all { it.stageOrder == 1 })
    }

    @Test
    fun bricklayerPer150BlocksBatchRuleCalculatesProRataAndRoundUpInFullAndLaborOnly() {
        val batchRule = LaborRateRule(
            billingBasis = LaborBillingBasis.CUSTOM_PER_BATCH,
            batchSize = 150.0,
            rateNgn = 17000.0,
            roundUpToFullBatch = false
        )
        // 7.5m x 3.0m = 22.5 m² => 225 blocks (1.5 lots of 150 blocks = ₦25,500 pro-rata; 2.0 lots = ₦34,000 rounded up)
        val wallCfg = BlockworkConfig(
            customPhases = setOf(BlockworkPhase.SUPERSTRUCTURE_BLOCKWORK),
            wallSegments = listOf(WallSegmentEntry(label = "Front Wall", length = 7.5, lengthUnit = DimensionUnit.M)),
            superstructureHeight = 3.0,
            superstructureHeightUnit = DimensionUnit.M,
            openingsDeductionSqM = 0.0,
            laborRateRule = batchRule
        )
        val draftProRata = QuotationCalculator.calculateBlockwork(wallCfg, defaultRates, startEpoch)
        val proRataLabor = draftProRata.lineItems.first { it.category == LineItemCategory.LABOR }
        assertEquals("150-block lot", proRataLabor.unit)
        assertEquals(17000.0, proRataLabor.unitPrice, 0.01)
        assertTrue(proRataLabor.quantity > 0.0)
        assertTrue(proRataLabor.specification.contains("₦17,000 per 150 blocks"))
        assertEquals(proRataLabor.quantity * 17000.0, proRataLabor.totalPrice, 0.5)

        val roundUpCfg = wallCfg.copy(laborRateRule = batchRule.copy(roundUpToFullBatch = true))
        val draftRoundUp = QuotationCalculator.calculateBlockwork(roundUpCfg, defaultRates, startEpoch)
        val roundUpLabor = draftRoundUp.lineItems.first { it.category == LineItemCategory.LABOR }
        assertEquals(kotlin.math.ceil(proRataLabor.quantity), roundUpLabor.quantity, 0.0001)
        assertEquals(roundUpLabor.quantity * 17000.0, roundUpLabor.totalPrice, 0.01)
        assertTrue(roundUpLabor.totalPrice >= proRataLabor.totalPrice)

        val upperCoursesLaborOnly = QuotationCalculator.calculateLaborOnly(
            tradeType = TradeType.BLOCKWORK,
            aluminumConfig = AluminumConfig(),
            weldingConfig = WeldingConfig(),
            blockworkConfig = BlockworkConfig(
                customPhases = setOf(BlockworkPhase.UPPER_COURSES_ABOVE_LINTEL),
                coursesAboveLintel = 3,
                laborRateRule = batchRule
            ),
            roofingWoodConfig = RoofingWoodConfig(),
            electricalConfig = ElectricalConfig(),
            plumbingConfig = PlumbingConfig(),
            solarConfig = SolarConfig(),
            rates = defaultRates,
            startDateEpoch = startEpoch,
            workerCount = 3,
            customLaborFee = null,
            logisticsFee = 10000.0,
            includeMinorConsumables = false
        )
        assertEquals(0.0, upperCoursesLaborOnly.materialsSubtotal, 0.01)
        val upperLabor = upperCoursesLaborOnly.lineItems.first { it.category == LineItemCategory.LABOR }
        assertEquals("150-block lot", upperLabor.unit)
        assertEquals(17000.0, upperLabor.unitPrice, 0.01)
    }

    @Test
    fun catalogBatchSpecsAndEntityNormalizationComputeBatchRatesWithoutCustomRule() {
        val rateEntity = MaterialRateEntity(
            rateKey = "mason_labor_per_block",
            label = "Bricklayer Labor",
            category = "Blockwork",
            unitPriceNgn = 17000.0,
            unit = "block",
            unitQuantity = 150.0
        )
        assertEquals(17000.0 / 150.0, rateEntity.effectiveUnitPriceNgn(), 0.0001)

        val serviceEntity = ArtisanServiceEntity(
            serviceCode = "svc_test",
            name = "Block Setting Extra",
            tradeCategory = "BLOCKWORK",
            unitLabel = "block",
            unitPriceNgn = 17000.0,
            unitQuantity = 150.0
        )
        assertEquals(17000.0 / 150.0, serviceEntity.effectiveUnitPriceNgn(), 0.0001)

        val batchRatesMap = defaultRates + ("mason_labor_per_block" to rateEntity.effectiveUnitPriceNgn())
        val batchSpecs = mapOf("mason_labor_per_block" to (17000.0 to 150.0))

        val draft = QuotationCalculator.calculateBlockwork(
            config = BlockworkConfig(customPhases = setOf(BlockworkPhase.SUPERSTRUCTURE_BLOCKWORK)),
            rates = batchRatesMap,
            startDateEpoch = startEpoch,
            rateBatchSpecs = batchSpecs
        )
        val laborLine = draft.lineItems.first { it.category == LineItemCategory.LABOR }
        assertEquals("150-block lot", laborLine.unit)
        assertEquals(17000.0, laborLine.unitPrice, 0.01)
    }

    @Test
    fun flexiblePerUnitAndPerBatchLaborRulesWorkAcrossAllNineVerticals() {
        val perUnit = LaborRateRule(LaborBillingBasis.CUSTOM_PER_UNIT, batchSize = 1.0, rateNgn = 5000.0)
        val perTen = LaborRateRule(LaborBillingBasis.CUSTOM_PER_BATCH, batchSize = 10.0, rateNgn = 45000.0)

        val drafts = listOf(
            QuotationCalculator.calculateAluminum(AluminumConfig(laborRateRule = perTen), defaultRates, startEpoch),
            QuotationCalculator.calculateWelding(WeldingConfig(laborRateRule = perUnit), defaultRates, startEpoch),
            QuotationCalculator.calculateBlockwork(BlockworkConfig(laborRateRule = perTen, ancillaryLaborRule = perUnit), defaultRates, startEpoch),
            QuotationCalculator.calculateRoofingWood(RoofingWoodConfig(laborRateRule = perTen), defaultRates, startEpoch),
            QuotationCalculator.calculateElectrical(ElectricalConfig(laborRateRule = perTen), defaultRates, startEpoch),
            QuotationCalculator.calculatePlumbing(PlumbingConfig(laborRateRule = perTen), defaultRates, startEpoch),
            QuotationCalculator.calculateSolar(SolarConfig(laborRateRule = perUnit), defaultRates, startEpoch),
            QuotationCalculator.calculateTiling(TilingConfig(laborRateRule = perTen), defaultRates, startEpoch),
            QuotationCalculator.calculatePop(PopConfig(laborRateRule = perTen), defaultRates, startEpoch)
        )

        drafts.forEach { draft ->
            val laborLines = draft.lineItems.filter { it.category == LineItemCategory.LABOR }
            assertTrue("Expected positive labor lines for ${draft.tradeType}", laborLines.isNotEmpty())
            assertTrue(
                "Expected positive itemized labor subtotal for ${draft.tradeType}",
                draft.itemizedLaborSubtotal > 0.0
            )
            assertTrue("Expected finite grandTotal for ${draft.tradeType}", draft.grandTotal.isFinite() && draft.grandTotal > 0.0)
        }
    }
}
