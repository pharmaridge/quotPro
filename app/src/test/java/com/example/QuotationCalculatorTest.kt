// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example

import com.example.data.local.ArtisanServiceEntity
import com.example.data.local.CustomerProfileEntity
import com.example.data.local.MaterialRateEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.ProjectStageEntity
import com.example.data.local.ProjectWithQuotations
import com.example.data.local.QuotationEntity
import com.example.data.local.QuotationItemEntity
import com.example.data.local.QuotationWithDetails
import com.example.data.repository.QuotationRepository
import com.example.domain.calculator.QuotationCalculator
import com.example.domain.model.*
import com.example.ui.screens.AutoGuideStep
import com.example.ui.screens.QuoteSortOrder
import com.example.ui.screens.autoGuideStepsFor
import com.example.ui.screens.autoNextButtonLabel
import com.example.ui.screens.filterAndSortQuotations
import com.example.ui.screens.filterProjectsList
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
        assertEquals("Engineer", engineer.roleDisplayLabel())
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
    fun maintenanceCatalogAndCalculatorCoverAllTenVerticalsAndSupplyModes() {
        TradeType.entries.forEach { trade ->
            val tasks = MaintenanceCatalog.tasksForTrade(trade)
            assertTrue("Expected maintenance tasks for $trade", tasks.size >= 4)

            val materialsAndLabor = QuotationCalculator.calculateMaintenance(
                tradeType = trade,
                config = MaintenanceConfig(
                    selectedTaskIds = setOf(tasks.first().id),
                    unitsOrPointsCount = 3,
                    urgency = MaintenanceUrgency.URGENT_SAME_DAY,
                    includeReplacementParts = true
                ),
                startDateEpoch = startEpoch,
                supplyMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK
            )
            assertEquals(QuoteExecutionMode.FULL_SUPPLY_AND_WORK, materialsAndLabor.executionMode)
            assertEquals(QuoteWorkCategory.MAINTENANCE, materialsAndLabor.workCategory)
            assertTrue(materialsAndLabor.materialsSubtotal > 0.0)
            assertTrue(materialsAndLabor.effectiveLaborFee > 0.0)
            assertTrue(materialsAndLabor.clientSuppliedChecklist.isEmpty())

            val laborOnlyMaint = QuotationCalculator.calculateMaintenance(
                tradeType = trade,
                config = MaintenanceConfig(
                    selectedTaskIds = setOf(tasks.first().id),
                    unitsOrPointsCount = 3,
                    urgency = MaintenanceUrgency.STANDARD,
                    includeReplacementParts = true
                ),
                startDateEpoch = startEpoch,
                supplyMode = QuoteExecutionMode.LABOR_ONLY
            )
            assertEquals(QuoteExecutionMode.LABOR_ONLY, laborOnlyMaint.executionMode)
            assertEquals(QuoteWorkCategory.MAINTENANCE, laborOnlyMaint.workCategory)
            assertEquals(0.0, laborOnlyMaint.materialsSubtotal, 0.01)
            assertTrue(laborOnlyMaint.clientSuppliedChecklist.isNotEmpty())
            assertTrue(materialsAndLabor.grandTotal > laborOnlyMaint.grandTotal)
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
            QuotationCalculator.calculateIronBending(IronBendingConfig(), defaultRates, startEpoch),
            QuotationCalculator.calculateRoofingWood(RoofingWoodConfig(), defaultRates, startEpoch),
            QuotationCalculator.calculateExcavationConcrete(ExcavationConcreteConfig(), defaultRates, startEpoch),
            QuotationCalculator.calculatePlastering(PlasteringConfig(), defaultRates, startEpoch),
            QuotationCalculator.calculatePainting(PaintingConfig(), defaultRates, startEpoch),
            QuotationCalculator.calculateCabinetryJoinery(CabinetryJoineryConfig(), defaultRates, startEpoch),
            QuotationCalculator.calculateGlassCubicles(GlassCubiclesConfig(), defaultRates, startEpoch),
            QuotationCalculator.calculateElectrical(ElectricalConfig(), defaultRates, startEpoch),
            QuotationCalculator.calculatePlumbing(PlumbingConfig(), defaultRates, startEpoch),
            QuotationCalculator.calculateBoreholeWater(BoreholeWaterConfig(), defaultRates, startEpoch),
            QuotationCalculator.calculateSolar(SolarConfig(), defaultRates, startEpoch),
            QuotationCalculator.calculateTiling(TilingConfig(), defaultRates, startEpoch),
            QuotationCalculator.calculatePop(PopConfig(), defaultRates, startEpoch),
            QuotationCalculator.calculateInterlock(InterlockConfig(), defaultRates, startEpoch),
            QuotationCalculator.calculateLandscaping(LandscapingConfig(), defaultRates, startEpoch),
            QuotationCalculator.calculateHvacAc(HvacAcConfig(), defaultRates, startEpoch),
            QuotationCalculator.calculateSecurityCctv(SecurityCctvConfig(), defaultRates, startEpoch),
            QuotationCalculator.calculateSmartAccess(SmartAccessConfig(), defaultRates, startEpoch),
            QuotationCalculator.calculateScaffoldRental(ScaffoldRentalConfig(), defaultRates, startEpoch),
            QuotationCalculator.calculateArchitecture(ArchitectureConfig(), defaultRates, startEpoch),
            QuotationCalculator.calculateSiteEngineering(SiteEngineeringConfig(), defaultRates, startEpoch),
            QuotationCalculator.calculateSurveyGeotech(SurveyGeotechConfig(), defaultRates, startEpoch)
        )
        assertEquals(TradeType.entries.size, fullDrafts.size)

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
    fun allTwentyFiveVerticalsDifferentiateLowMidHighNigerianReasoning() {
        val fullCalculators: List<Pair<TradeType, (PractitionerTier) -> CalculatedQuoteDraft>> = listOf(
            TradeType.ALUMINUM to { tier -> QuotationCalculator.calculateAluminum(AluminumConfig(), defaultRates, startEpoch, practitionerTier = tier) },
            TradeType.WELDING to { tier -> QuotationCalculator.calculateWelding(WeldingConfig(), defaultRates, startEpoch, practitionerTier = tier) },
            TradeType.BLOCKWORK to { tier -> QuotationCalculator.calculateBlockwork(BlockworkConfig(), defaultRates, startEpoch, practitionerTier = tier) },
            TradeType.IRON_BENDING to { tier -> QuotationCalculator.calculateIronBending(IronBendingConfig(), defaultRates, startEpoch, practitionerTier = tier) },
            TradeType.ROOFING_WOOD to { tier -> QuotationCalculator.calculateRoofingWood(RoofingWoodConfig(), defaultRates, startEpoch, practitionerTier = tier) },
            TradeType.EXCAVATION_CONCRETE to { tier -> QuotationCalculator.calculateExcavationConcrete(ExcavationConcreteConfig(), defaultRates, startEpoch, practitionerTier = tier) },
            TradeType.PLASTERING to { tier -> QuotationCalculator.calculatePlastering(PlasteringConfig(), defaultRates, startEpoch, practitionerTier = tier) },
            TradeType.PAINTING to { tier -> QuotationCalculator.calculatePainting(PaintingConfig(), defaultRates, startEpoch, practitionerTier = tier) },
            TradeType.CABINETRY_JOINERY to { tier -> QuotationCalculator.calculateCabinetryJoinery(CabinetryJoineryConfig(), defaultRates, startEpoch, practitionerTier = tier) },
            TradeType.GLASS_CUBICLES to { tier -> QuotationCalculator.calculateGlassCubicles(GlassCubiclesConfig(), defaultRates, startEpoch, practitionerTier = tier) },
            TradeType.ELECTRICAL to { tier -> QuotationCalculator.calculateElectrical(ElectricalConfig(), defaultRates, startEpoch, practitionerTier = tier) },
            TradeType.PLUMBING to { tier -> QuotationCalculator.calculatePlumbing(PlumbingConfig(), defaultRates, startEpoch, practitionerTier = tier) },
            TradeType.BOREHOLE_WATER to { tier -> QuotationCalculator.calculateBoreholeWater(BoreholeWaterConfig(), defaultRates, startEpoch, practitionerTier = tier) },
            TradeType.SOLAR to { tier -> QuotationCalculator.calculateSolar(SolarConfig(), defaultRates, startEpoch, practitionerTier = tier) },
            TradeType.TILING to { tier -> QuotationCalculator.calculateTiling(TilingConfig(), defaultRates, startEpoch, practitionerTier = tier) },
            TradeType.POP to { tier -> QuotationCalculator.calculatePop(PopConfig(), defaultRates, startEpoch, practitionerTier = tier) },
            TradeType.INTERLOCK to { tier -> QuotationCalculator.calculateInterlock(InterlockConfig(), defaultRates, startEpoch, practitionerTier = tier) },
            TradeType.LANDSCAPING to { tier -> QuotationCalculator.calculateLandscaping(LandscapingConfig(), defaultRates, startEpoch, practitionerTier = tier) },
            TradeType.HVAC_AC to { tier -> QuotationCalculator.calculateHvacAc(HvacAcConfig(), defaultRates, startEpoch, practitionerTier = tier) },
            TradeType.SECURITY_CCTV to { tier -> QuotationCalculator.calculateSecurityCctv(SecurityCctvConfig(), defaultRates, startEpoch, practitionerTier = tier) },
            TradeType.SMART_ACCESS to { tier -> QuotationCalculator.calculateSmartAccess(SmartAccessConfig(), defaultRates, startEpoch, practitionerTier = tier) },
            TradeType.SCAFFOLD_RENTAL to { tier -> QuotationCalculator.calculateScaffoldRental(ScaffoldRentalConfig(), defaultRates, startEpoch, practitionerTier = tier) },
            TradeType.ARCHITECTURE to { tier -> QuotationCalculator.calculateArchitecture(ArchitectureConfig(), defaultRates, startEpoch, practitionerTier = tier) },
            TradeType.SITE_ENGINEERING to { tier -> QuotationCalculator.calculateSiteEngineering(SiteEngineeringConfig(), defaultRates, startEpoch, practitionerTier = tier) },
            TradeType.SURVEY_GEOTECH to { tier -> QuotationCalculator.calculateSurveyGeotech(SurveyGeotechConfig(), defaultRates, startEpoch, practitionerTier = tier) }
        )
        assertEquals(25, TradeType.entries.size)
        assertEquals(TradeType.entries.size, fullCalculators.size)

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
    fun flexiblePerUnitAndPerBatchLaborRulesWorkAcrossAllVerticals() {
        val perUnit = LaborRateRule(LaborBillingBasis.CUSTOM_PER_UNIT, batchSize = 1.0, rateNgn = 5000.0)
        val perTen = LaborRateRule(LaborBillingBasis.CUSTOM_PER_BATCH, batchSize = 10.0, rateNgn = 45000.0)

        val drafts = listOf(
            QuotationCalculator.calculateAluminum(AluminumConfig(laborRateRule = perTen), defaultRates, startEpoch),
            QuotationCalculator.calculateWelding(WeldingConfig(laborRateRule = perUnit), defaultRates, startEpoch),
            QuotationCalculator.calculateBlockwork(BlockworkConfig(laborRateRule = perTen, ancillaryLaborRule = perUnit), defaultRates, startEpoch),
            QuotationCalculator.calculateIronBending(IronBendingConfig(laborRateRule = perTen), defaultRates, startEpoch),
            QuotationCalculator.calculateRoofingWood(RoofingWoodConfig(laborRateRule = perTen), defaultRates, startEpoch),
            QuotationCalculator.calculateExcavationConcrete(ExcavationConcreteConfig(laborRateRule = perTen), defaultRates, startEpoch),
            QuotationCalculator.calculatePlastering(PlasteringConfig(laborRateRule = perTen), defaultRates, startEpoch),
            QuotationCalculator.calculatePainting(PaintingConfig(laborRateRule = perTen), defaultRates, startEpoch),
            QuotationCalculator.calculateCabinetryJoinery(CabinetryJoineryConfig(laborRateRule = perTen), defaultRates, startEpoch),
            QuotationCalculator.calculateGlassCubicles(GlassCubiclesConfig(laborRateRule = perTen), defaultRates, startEpoch),
            QuotationCalculator.calculateElectrical(ElectricalConfig(laborRateRule = perTen), defaultRates, startEpoch),
            QuotationCalculator.calculatePlumbing(PlumbingConfig(laborRateRule = perTen), defaultRates, startEpoch),
            QuotationCalculator.calculateBoreholeWater(BoreholeWaterConfig(laborRateRule = perTen), defaultRates, startEpoch),
            QuotationCalculator.calculateSolar(SolarConfig(laborRateRule = perUnit), defaultRates, startEpoch),
            QuotationCalculator.calculateTiling(TilingConfig(laborRateRule = perTen), defaultRates, startEpoch),
            QuotationCalculator.calculatePop(PopConfig(laborRateRule = perTen), defaultRates, startEpoch),
            QuotationCalculator.calculateInterlock(InterlockConfig(laborRateRule = perTen), defaultRates, startEpoch),
            QuotationCalculator.calculateLandscaping(LandscapingConfig(laborRateRule = perTen), defaultRates, startEpoch),
            QuotationCalculator.calculateHvacAc(HvacAcConfig(laborRateRule = perUnit), defaultRates, startEpoch),
            QuotationCalculator.calculateSecurityCctv(SecurityCctvConfig(laborRateRule = perUnit), defaultRates, startEpoch),
            QuotationCalculator.calculateSmartAccess(SmartAccessConfig(laborRateRule = perUnit), defaultRates, startEpoch),
            QuotationCalculator.calculateScaffoldRental(ScaffoldRentalConfig(laborRateRule = perTen), defaultRates, startEpoch),
            QuotationCalculator.calculateArchitecture(ArchitectureConfig(laborRateRule = perTen), defaultRates, startEpoch),
            QuotationCalculator.calculateSiteEngineering(SiteEngineeringConfig(laborRateRule = perTen), defaultRates, startEpoch),
            QuotationCalculator.calculateSurveyGeotech(SurveyGeotechConfig(laborRateRule = perUnit), defaultRates, startEpoch)
        )
        assertEquals(TradeType.entries.size, drafts.size)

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

    @Test
    fun savedQuotationTotalsAndStageDatesRecalculateAccuratelyForFlexibleEdits() {
        val itemsWithLabor = listOf(
            QuotationItemEntity(
                id = 1L,
                quotationId = 10L,
                category = LineItemCategory.MATERIAL.name,
                name = "Portland Cement",
                specification = "50kg",
                quantity = 10.0,
                unit = "bag",
                unitPrice = 9500.0,
                totalPrice = 95000.0,
                stageOrder = 1
            ),
            QuotationItemEntity(
                id = 2L,
                quotationId = 10L,
                category = LineItemCategory.SERVICE.name,
                name = "Soil Check",
                specification = "Site test",
                quantity = 1.0,
                unit = "visit",
                unitPrice = 20000.0,
                totalPrice = 20000.0,
                stageOrder = 0
            ),
            QuotationItemEntity(
                id = 3L,
                quotationId = 10L,
                category = LineItemCategory.DAMAGES_PLUS.name,
                name = "Breakage Buffer",
                specification = "Plus",
                quantity = 5.0,
                unit = "block",
                unitPrice = 1000.0,
                totalPrice = 5000.0,
                stageOrder = 1
            ),
            QuotationItemEntity(
                id = 4L,
                quotationId = 10L,
                category = LineItemCategory.DAMAGES_MINUS.name,
                name = "Trade Discount",
                specification = "Credit",
                quantity = 1.0,
                unit = "lot",
                unitPrice = 3000.0,
                totalPrice = 3000.0,
                stageOrder = 1
            ),
            QuotationItemEntity(
                id = 5L,
                quotationId = 10L,
                category = LineItemCategory.LABOR.name,
                name = "Mason Workmanship",
                specification = "Lot",
                quantity = 2.0,
                unit = "150-block lot",
                unitPrice = 17000.0,
                totalPrice = 34000.0,
                stageOrder = 1
            )
        )

        val totals = QuotationRepository.computeSavedQuotationTotals(
            items = itemsWithLabor,
            fallbackLaborFee = 50000.0,
            logisticsFee = 15000.0
        )
        assertEquals(95000.0, totals.materialsSubtotal, 0.01)
        assertEquals(20000.0, totals.servicesSubtotal, 0.01)
        assertEquals(5000.0, totals.damagesPlusTotal, 0.01)
        assertEquals(3000.0, totals.damagesMinusTotal, 0.01)
        assertEquals(34000.0, totals.laborFee, 0.01)
        // 95,000 + 20,000 + (5,000 - 3,000) + 34,000 + 15,000 = 166,000
        assertEquals(166000.0, totals.grandTotal, 0.01)

        // When no LABOR line items exist & last labor line was explicitly deleted:
        val nonLaborOnly = itemsWithLabor.filterNot { it.category == LineItemCategory.LABOR.name }
        val zeroedTotals = QuotationRepository.computeSavedQuotationTotals(
            items = nonLaborOnly,
            fallbackLaborFee = 50000.0,
            logisticsFee = 15000.0,
            zeroLaborWhenNoLaborItems = true
        )
        assertEquals(0.0, zeroedTotals.laborFee, 0.01)
        assertEquals(132000.0, zeroedTotals.grandTotal, 0.01)

        // When no LABOR line items exist (lump-sum quote) & non-labor item is deleted, keep fallbackLaborFee:
        val preservedLumpTotals = QuotationRepository.computeSavedQuotationTotals(
            items = nonLaborOnly,
            fallbackLaborFee = 50000.0,
            logisticsFee = 15000.0,
            zeroLaborWhenNoLaborItems = false
        )
        assertEquals(50000.0, preservedLumpTotals.laborFee, 0.01)
        assertEquals(182000.0, preservedLumpTotals.grandTotal, 0.01)

        // Stage schedule cascade verification:
        val oneDayMs = 86_400_000L
        val cascaded = QuotationRepository.recalculateSavedStageDates(
            stages = listOf(
                ProjectStageEntity(id = 2L, quotationId = 10L, stageOrder = 2, stageName = "Lintel", durationDays = 4, milestonePercent = 50, estimatedCompletionEpoch = 0L),
                ProjectStageEntity(id = 1L, quotationId = 10L, stageOrder = 1, stageName = "Substructure", durationDays = 3, milestonePercent = 50, estimatedCompletionEpoch = 0L)
            ),
            startDateEpoch = startEpoch
        )
        assertEquals(1, cascaded[0].stageOrder)
        assertEquals(startEpoch + 3 * oneDayMs, cascaded[0].estimatedCompletionEpoch)
        assertEquals(2, cascaded[1].stageOrder)
        assertEquals(startEpoch + 7 * oneDayMs, cascaded[1].estimatedCompletionEpoch)
    }

    @Test
    fun dashboardQuoteAndProjectFilterAndSortHelpersWorkAccurately() {
        fun sampleQuote(id: Long, client: String, trade: TradeType, status: String, total: Double, updated: Long, projectId: Long?): QuotationWithDetails {
            return QuotationWithDetails(
                quotation = QuotationEntity(
                    id = id,
                    ownerUserId = "u1",
                    projectId = projectId,
                    quoteNumber = "QR-00$id",
                    tradeType = trade.name,
                    title = "Job $id",
                    scopeSummary = "Scope",
                    dimensionSummary = "Dim",
                    clientName = client,
                    clientPhone = "0801",
                    clientAddress = "Lagos",
                    preparedByName = "Engr",
                    businessName = "Biz",
                    businessPhone = "0802",
                    businessAddress = "Abuja",
                    projectStartDateEpoch = startEpoch,
                    workerCount = 2,
                    materialsSubtotal = total,
                    damagesPlusTotal = 0.0,
                    damagesMinusTotal = 0.0,
                    laborFee = 0.0,
                    logisticsFee = 0.0,
                    grandTotal = total,
                    status = status,
                    updatedAt = updated
                ),
                items = emptyList(),
                stages = emptyList()
            )
        }

        val q1 = sampleQuote(1L, "Zainab Musa", TradeType.BLOCKWORK, "DRAFT", 250_000.0, 1000L, 11L)
        val q2 = sampleQuote(2L, "Ada Obi", TradeType.SOLAR, "SENT", 950_000.0, 3000L, 12L)
        val q3 = sampleQuote(3L, "Bola Ade", TradeType.SOLAR, "APPROVED", 450_000.0, 2000L, 12L)
        val all = listOf(q1, q2, q3)

        // Highest total first
        assertEquals(listOf(2L, 3L, 1L), filterAndSortQuotations(all, "", null, null, null, QuoteSortOrder.HIGHEST_TOTAL).map { it.quotation.id })
        // Lowest total first
        assertEquals(listOf(1L, 3L, 2L), filterAndSortQuotations(all, "", null, null, null, QuoteSortOrder.LOWEST_TOTAL).map { it.quotation.id })
        // Client A-Z
        assertEquals(listOf(2L, 3L, 1L), filterAndSortQuotations(all, "", null, null, null, QuoteSortOrder.CLIENT_AZ).map { it.quotation.id })
        // Combined trade + status + project filter
        assertEquals(listOf(3L), filterAndSortQuotations(all, "bola", TradeType.SOLAR, "APPROVED", 12L, QuoteSortOrder.NEWEST).map { it.quotation.id })

        val projects = listOf(
            ProjectWithQuotations(
                project = ProjectEntity(id = 11L, ownerUserId = "u1", title = "Lekki Duplex", siteAddress = "Lekki Phase 1", tradeCategory = TradeType.BLOCKWORK.name, status = "IN_PROGRESS"),
                quotations = emptyList(),
                customerProfile = CustomerProfileEntity(id = 5L, ownerUserId = "u1", fullName = "Chief Okafor")
            ),
            ProjectWithQuotations(
                project = ProjectEntity(id = 12L, ownerUserId = "u1", title = "Gwarinpa Inverter", siteAddress = "Abuja", tradeCategory = TradeType.SOLAR.name, status = "COMPLETED"),
                quotations = emptyList(),
                customerProfile = null
            )
        )
        assertEquals(listOf(11L), filterProjectsList(projects, "Okafor", "IN_PROGRESS").map { it.project.id })
        assertEquals(listOf(12L), filterProjectsList(projects, "Abuja", null).map { it.project.id })
    }

    @Test
    fun roofingTimberGradeMultiplierAppliesInCeilingWoodworkAndReRoofModes() {
        val ceilingStandard = QuotationCalculator.calculateRoofingWood(
            RoofingWoodConfig(
                scope = RoofingScope.CEILING_WOODWORK_ONLY,
                timberGrade = TimberSpeciesGrade.TREATED_OBECHE
            ),
            defaultRates,
            startEpoch
        )
        val ceilingHardwood = QuotationCalculator.calculateRoofingWood(
            RoofingWoodConfig(
                scope = RoofingScope.CEILING_WOODWORK_ONLY,
                timberGrade = TimberSpeciesGrade.HEAVY_IROKO_MAHOGANY
            ),
            defaultRates,
            startEpoch
        )
        assertTrue(ceilingHardwood.materialsSubtotal > ceilingStandard.materialsSubtotal)

        val reRoofStandard = QuotationCalculator.calculateRoofingWood(
            RoofingWoodConfig(
                approach = RoofingApproach.RE_ROOF_SHEETS_ONLY,
                scope = RoofingScope.GABLE_ROOF,
                timberGrade = TimberSpeciesGrade.TREATED_OBECHE
            ),
            defaultRates,
            startEpoch
        )
        val reRoofHardwood = QuotationCalculator.calculateRoofingWood(
            RoofingWoodConfig(
                approach = RoofingApproach.RE_ROOF_SHEETS_ONLY,
                scope = RoofingScope.GABLE_ROOF,
                timberGrade = TimberSpeciesGrade.HEAVY_IROKO_MAHOGANY
            ),
            defaultRates,
            startEpoch
        )
        val purlinStandard = reRoofStandard.lineItems.first { it.name.contains("Purlin") }
        val purlinHardwood = reRoofHardwood.lineItems.first { it.name.contains("Purlin") }
        assertTrue(purlinHardwood.unitPrice > purlinStandard.unitPrice)
    }

    @Test
    fun electricalChangeoverAndCopperEarthingToggleIndependently() {
        val both = QuotationCalculator.calculateElectrical(
            ElectricalConfig(includeChangeoverSwitch = true, includeCopperEarthingAndSurge = true),
            defaultRates,
            startEpoch
        )
        val changeoverOnly = QuotationCalculator.calculateElectrical(
            ElectricalConfig(includeChangeoverSwitch = true, includeCopperEarthingAndSurge = false),
            defaultRates,
            startEpoch
        )
        val earthOnly = QuotationCalculator.calculateElectrical(
            ElectricalConfig(includeChangeoverSwitch = false, includeCopperEarthingAndSurge = true),
            defaultRates,
            startEpoch
        )
        val neither = QuotationCalculator.calculateElectrical(
            ElectricalConfig(includeChangeoverSwitch = false, includeCopperEarthingAndSurge = false),
            defaultRates,
            startEpoch
        )

        val bothPrice = both.lineItems.first { it.name.contains("Changeover") && it.name.contains("Earth") }.totalPrice
        val chgPrice = changeoverOnly.lineItems.first { it.name.contains("Changeover") }.totalPrice
        val earthPrice = earthOnly.lineItems.first { it.name.contains("Copper Earth") }.totalPrice

        assertEquals(bothPrice, chgPrice + earthPrice, 1.0)
        assertTrue(earthPrice > chgPrice)
        assertFalse(neither.lineItems.any { it.name.contains("Changeover") || it.name.contains("Copper Earth") })
    }

    @Test
    fun effectiveLaborFeeRespectsZeroedLaborItemsAndDuplicatedDraftLaborOverride() {
        val mat = LineItemDraft(
            category = LineItemCategory.MATERIAL,
            name = "Tiles",
            specification = "60x60",
            quantity = 10.0,
            unit = "cartons",
            unitPrice = 10000.0
        )
        val zeroedLabor = LineItemDraft(
            category = LineItemCategory.LABOR,
            name = "Tiling Labor",
            specification = "Custom",
            quantity = 0.0,
            unit = "m²",
            unitPrice = 3000.0
        )
        val zeroLaborDraft = CalculatedQuoteDraft(
            tradeType = TradeType.TILING,
            scopeSummary = "Test",
            dimensionSummary = "Test",
            lineItems = listOf(mat, zeroedLabor),
            stages = emptyList(),
            workerCount = 2,
            laborFee = 35000.0,
            logisticsFee = 5000.0
        )
        // When itemized LABOR rows are explicitly present and equal 0, effectiveLaborFee must be 0 (not ghost fallback 35000)
        assertEquals(0.0, zeroLaborDraft.effectiveLaborFee, 0.01)
        assertEquals(105000.0, zeroLaborDraft.grandTotal, 0.01)

        // Duplicated draft labor override must scale LABOR line items cleanly
        val dupItems = listOf(
            mat,
            LineItemDraft(
                category = LineItemCategory.LABOR,
                name = "Stage 1 Labor",
                specification = "Prep",
                quantity = 2.0,
                unit = "m²",
                unitPrice = 10000.0,
                stageOrder = 1
            ),
            LineItemDraft(
                category = LineItemCategory.LABOR,
                name = "Stage 2 Labor",
                specification = "Install",
                quantity = 3.0,
                unit = "m²",
                unitPrice = 10000.0,
                stageOrder = 2
            )
        )
        val scaled = QuotationCalculator.applyCustomLaborOverride(dupItems, 100_000.0)
        assertEquals(100_000.0, scaled.filter { it.category == LineItemCategory.LABOR }.sumOf { it.totalPrice }, 5.0)
        assertEquals(10_000.0, scaled.first { it.category == LineItemCategory.MATERIAL }.unitPrice, 0.01)
    }

    @Test
    fun dashboardFilterSupportsCustomerIdAndClientAddressSearch() {
        fun sampleQuote(id: Long, customerId: Long?, client: String, address: String) = QuotationWithDetails(
            quotation = QuotationEntity(
                id = id,
                ownerUserId = "u1",
                customerId = customerId,
                projectId = 10L,
                quoteNumber = "QR-00$id",
                tradeType = TradeType.BLOCKWORK.name,
                title = "Work $id",
                scopeSummary = "Scope",
                dimensionSummary = "Dim",
                clientName = client,
                clientPhone = "0801",
                clientAddress = address,
                preparedByName = "Engr",
                businessName = "Biz",
                businessPhone = "0802",
                businessAddress = "Abuja",
                projectStartDateEpoch = startEpoch,
                workerCount = 2,
                materialsSubtotal = 100_000.0,
                damagesPlusTotal = 0.0,
                damagesMinusTotal = 0.0,
                laborFee = 50_000.0,
                logisticsFee = 10_000.0,
                grandTotal = 160_000.0,
                status = "DRAFT",
                updatedAt = 1000L + id
            ),
            items = emptyList(),
            stages = emptyList()
        )

        val q1 = sampleQuote(1L, 101L, "Chinedu Okoro", "Plot 12 Wuse II, Abuja")
        val q2 = sampleQuote(2L, 102L, "Amina Bello", "45 Admiralty Way, Lekki")
        val all = listOf(q1, q2)

        assertEquals(
            listOf(1L),
            filterAndSortQuotations(all, "", null, null, null, QuoteSortOrder.NEWEST, customerIdFilter = 101L)
                .map { it.quotation.id }
        )
        assertEquals(
            listOf(2L),
            filterAndSortQuotations(all, "lekki", null, null, null, QuoteSortOrder.NEWEST)
                .map { it.quotation.id }
        )
    }

    @Test
    fun catalogEntityFullUpdateAndBatchEffectiveUnitRateCalculationsMatchSchema() {
        val customRate = MaterialRateEntity(
            rateKey = "custom_block_mason_1",
            label = "9-inch Hollow Block Laying",
            category = "Blockwork & Masonry",
            unitPriceNgn = 17_000.0,
            unit = "block",
            unitQuantity = 150.0,
            isCustom = true
        )
        val editedRate = customRate.copy(
            label = "9-inch Superstructure Block Laying",
            category = "Blockwork & Masonry",
            unit = "pcs",
            unitPriceNgn = 18_000.0,
            unitQuantity = 150.0
        )
        assertEquals(120.0, editedRate.effectiveUnitPriceNgn(), 0.001)
        assertEquals("pcs", editedRate.unit)

        val customService = ArtisanServiceEntity(
            id = 42L,
            serviceCode = "custom_svc_42",
            name = "Scaffold Hire & Setup",
            tradeCategory = "General Engineering",
            description = "Double lift steel scaffold",
            unitLabel = "bay",
            unitPriceNgn = 30_000.0,
            unitQuantity = 2.0,
            estimatedDays = 3,
            isCustom = true
        )
        val editedService = customService.copy(
            description = "Triple lift facade scaffold",
            unitPriceNgn = 45_000.0,
            unitQuantity = 3.0,
            estimatedDays = 5
        )
        assertEquals(15_000.0, editedService.effectiveUnitPriceNgn(), 0.001)
        assertEquals(5, editedService.estimatedDays)
        assertEquals("Triple lift facade scaffold", editedService.description)
    }

    @Test
    fun savedItemReclassificationAndStageDetailsPreserveTotalsAndSchedule() {
        // Simulates switching the only LABOR item to SERVICE -> laborFee drops to 0 and servicesSubtotal gains total
        val reclassifiedItem = QuotationItemEntity(
            id = 5L,
            quotationId = 99L,
            category = LineItemCategory.SERVICE.name,
            name = "Lintel Setting Supervision",
            specification = "Reassigned to Engineering Service",
            quantity = 1.0,
            unit = "visit",
            unitPrice = 40_000.0,
            totalPrice = 40_000.0,
            stageOrder = 2,
            stageName = "Lintel & Tie Beam"
        )
        val materialItem = QuotationItemEntity(
            id = 6L,
            quotationId = 99L,
            category = LineItemCategory.MATERIAL.name,
            name = "Cement",
            specification = "42.5N",
            quantity = 10.0,
            unit = "bags",
            unitPrice = 9_500.0,
            totalPrice = 95_000.0,
            stageOrder = 2,
            stageName = "Lintel & Tie Beam"
        )
        val totals = QuotationRepository.computeSavedQuotationTotals(
            items = listOf(reclassifiedItem, materialItem),
            fallbackLaborFee = 40_000.0,
            logisticsFee = 15_000.0,
            zeroLaborWhenNoLaborItems = true
        )
        assertEquals(95_000.0, totals.materialsSubtotal, 0.01)
        assertEquals(40_000.0, totals.servicesSubtotal, 0.01)
        assertEquals(0.0, totals.laborFee, 0.01)
        assertEquals(150_000.0, totals.grandTotal, 0.01)

        val stages = listOf(
            ProjectStageEntity(id = 1L, quotationId = 99L, stageOrder = 1, stageName = "Setting Out", durationDays = 2, milestonePercent = 35, estimatedCompletionEpoch = startEpoch),
            ProjectStageEntity(id = 2L, quotationId = 99L, stageOrder = 2, stageName = "Lintel & Beam", durationDays = 4, milestonePercent = 65, estimatedCompletionEpoch = startEpoch)
        )
        val recalculated = QuotationRepository.recalculateSavedStageDates(stages, startEpoch)
        assertEquals("Setting Out", recalculated[0].stageName)
        assertEquals(35, recalculated[0].milestonePercent)
        assertEquals(startEpoch + java.util.concurrent.TimeUnit.DAYS.toMillis(2), recalculated[0].estimatedCompletionEpoch)
        assertEquals(startEpoch + java.util.concurrent.TimeUnit.DAYS.toMillis(6), recalculated[1].estimatedCompletionEpoch)
    }

    @Test
    fun phaseFirstSeparatedPresetsAndSinglePhaseQuotesInferScopeAndKeepRequiredMaterials() {
        val mortarOnly = QuotationCalculator.calculateBlockwork(
            config = BlockworkConfig(customPhases = BlockworkPhasePreset.BLOCKS_AND_MORTAR_ONLY.phases),
            rates = defaultRates,
            startDateEpoch = startEpoch
        )
        assertEquals(2, mortarOnly.stages.size)
        assertTrue(mortarOnly.scopeSummary.contains("Block Laying + Mortar Only"))
        assertTrue(mortarOnly.lineItems.any { it.name.contains("Block") })
        assertTrue(mortarOnly.lineItems.none { it.name.contains("Y12") || it.name.contains("Granite") || it.name.contains("Excavation") })

        val fullPlaster = QuotationCalculator.calculateBlockwork(
            config = BlockworkConfig(customPhases = BlockworkPhasePreset.FULL_WITH_PLASTERING.phases),
            rates = defaultRates,
            startDateEpoch = startEpoch
        )
        assertTrue(fullPlaster.scopeSummary.contains("Two-Face Plastering"))
        assertTrue(fullPlaster.lineItems.any { it.name.contains("Plastering") })

        val roofSheetsOnly = QuotationCalculator.calculateRoofingWood(
            config = RoofingWoodConfig(customPhases = setOf(RoofingPhase.ROOF_SHEETS_FLASHING)),
            rates = defaultRates,
            startDateEpoch = startEpoch
        )
        assertEquals(1, roofSheetsOnly.stages.size)
        assertTrue(roofSheetsOnly.lineItems.any { it.name.contains("Roofing Nails") || it.name.contains("Screws") })

        val solarPvOnly = QuotationCalculator.calculateSolar(
            config = SolarConfig(customPhases = setOf(SolarPhase.PV_ARRAY_RAILS)),
            rates = defaultRates,
            startDateEpoch = startEpoch
        )
        assertEquals(1, solarPvOnly.stages.size)
        assertTrue(solarPvOnly.lineItems.any { it.name.contains("Solar Panel") || it.name.contains("Monocrystalline") })
        assertTrue(solarPvOnly.lineItems.any { it.name.contains("6mm² Twin Solar PV DC Cable") })
    }

    @Test
    fun ironBendingCalculatesFourStageRebarBoqSinglePhasesAndLaborOnly() {
        val fullIron = QuotationCalculator.calculateIronBending(
            config = IronBendingConfig(
                primaryGrade = IronBendingPrimaryGrade.Y16_HEAVY,
                stirrupGrade = IronBendingStirrupGrade.Y8_STANDARD,
                includeSpacerBlocksAndAntiRust = true
            ),
            rates = defaultRates,
            startDateEpoch = startEpoch
        )
        assertEquals(TradeType.IRON_BENDING, fullIron.tradeType)
        assertEquals(QuoteExecutionMode.FULL_SUPPLY_AND_WORK, fullIron.executionMode)
        assertEquals(QuoteWorkCategory.CONSTRUCTION, fullIron.workCategory)
        assertEquals(4, fullIron.stages.size)
        assertTrue(fullIron.lineItems.any { it.name.contains("Y16") })
        assertTrue(fullIron.lineItems.any { it.name.contains("Y8") })
        assertTrue(fullIron.lineItems.any { it.name.contains("Spacer Biscuits") })
        assertTrue(fullIron.lineItems.any { it.name.contains("Binding Wire") })
        assertTrue(fullIron.grandTotal > 500_000.0)

        val lintelBeamOnly = QuotationCalculator.calculateIronBending(
            config = IronBendingConfig(customPhases = setOf(IronBendingPhase.LINTELS_RING_BEAMS)),
            rates = defaultRates,
            startDateEpoch = startEpoch
        )
        assertEquals(1, lintelBeamOnly.stages.size)
        assertEquals(100, lintelBeamOnly.stages.sumOf { it.milestonePercent })
        assertTrue(lintelBeamOnly.lineItems.any { it.name.contains("Lintel & Ring Beam") })
        assertTrue(lintelBeamOnly.lineItems.none { it.name.contains("Footing Pad") })

        val pillarsLaborOnly = QuotationCalculator.calculateLaborOnly(
            tradeType = TradeType.IRON_BENDING,
            aluminumConfig = AluminumConfig(),
            weldingConfig = WeldingConfig(),
            blockworkConfig = BlockworkConfig(),
            roofingWoodConfig = RoofingWoodConfig(),
            electricalConfig = ElectricalConfig(),
            plumbingConfig = PlumbingConfig(),
            solarConfig = SolarConfig(),
            ironBendingConfig = IronBendingConfig(customPhases = setOf(IronBendingPhase.COLUMNS_PILLARS)),
            rates = defaultRates,
            startDateEpoch = startEpoch,
            workerCount = 3,
            logisticsFee = 15000.0,
            includeMinorConsumables = false
        )
        assertEquals(QuoteExecutionMode.LABOR_ONLY, pillarsLaborOnly.executionMode)
        assertEquals(0.0, pillarsLaborOnly.materialsSubtotal, 0.01)
        assertTrue(pillarsLaborOnly.itemizedLaborSubtotal > 0.0)
        assertTrue(pillarsLaborOnly.clientSuppliedChecklist.any { it.contains("Column") })
        assertTrue(pillarsLaborOnly.clientSuppliedChecklist.any { it.contains("Binding Wire") })
    }

    @Test
    fun carpenterFormworkBoxingQuotesStandaloneAndCombinedWithRoofing() {
        val pureFormworkPlanks = QuotationCalculator.calculateRoofingWood(
            config = RoofingWoodConfig(
                approach = RoofingApproach.CONCRETE_FORMWORK_ONLY,
                scope = RoofingScope.CONCRETE_FORMWORK_SHUTTERING,
                formworkBoardMaterial = FormworkBoardMaterial.HARDWOOD_PLANKS_1X12,
                formworkDeckingAreaSqM = 60.0,
                formworkStairFlights = 1
            ),
            rates = defaultRates,
            startDateEpoch = startEpoch
        )
        assertEquals(3, pureFormworkPlanks.stages.size)
        assertTrue(pureFormworkPlanks.lineItems.any { it.name.contains("1×12 Hardwood Formwork Planks") })
        assertTrue(pureFormworkPlanks.lineItems.any { it.name.contains("Bamboo Shoring Props") })
        assertTrue(pureFormworkPlanks.lineItems.any { it.name.contains("Release Oil") })
        assertTrue(pureFormworkPlanks.lineItems.none { it.name.contains("Roofing Sheet") || it.name.contains("2×6 Rafters") })

        val marineBoardFormwork = QuotationCalculator.calculateRoofingWood(
            config = RoofingWoodConfig(
                customPhases = setOf(RoofingPhase.CONCRETE_FORMWORK_SHUTTERING),
                formworkBoardMaterial = FormworkBoardMaterial.MARINE_BOARD_18MM,
                formworkDeckingAreaSqM = 60.0
            ),
            rates = defaultRates,
            startDateEpoch = startEpoch
        )
        assertEquals(3, marineBoardFormwork.stages.size)
        assertTrue(marineBoardFormwork.lineItems.any { it.name.contains("18mm Film-Faced Marine Board") })
        assertTrue(marineBoardFormwork.grandTotal > pureFormworkPlanks.grandTotal)

        val combinedRoofAndFormwork = QuotationCalculator.calculateRoofingWood(
            config = RoofingWoodConfig(
                customPhases = setOf(RoofingPhase.TRUSS_ERECTION, RoofingPhase.CONCRETE_FORMWORK_SHUTTERING),
                formworkDeckingAreaSqM = 40.0
            ),
            rates = defaultRates,
            startDateEpoch = startEpoch
        )
        assertEquals(2, combinedRoofAndFormwork.stages.size)
        assertTrue(combinedRoofAndFormwork.lineItems.any { it.name.contains("2×6 Rafters") })
        assertTrue(combinedRoofAndFormwork.lineItems.any { it.name.contains("Formwork") })

        val formworkLaborOnly = QuotationCalculator.calculateLaborOnly(
            tradeType = TradeType.ROOFING_WOOD,
            aluminumConfig = AluminumConfig(),
            weldingConfig = WeldingConfig(),
            blockworkConfig = BlockworkConfig(),
            roofingWoodConfig = RoofingWoodConfig(
                approach = RoofingApproach.CONCRETE_FORMWORK_ONLY,
                scope = RoofingScope.CONCRETE_FORMWORK_SHUTTERING
            ),
            electricalConfig = ElectricalConfig(),
            plumbingConfig = PlumbingConfig(),
            solarConfig = SolarConfig(),
            rates = defaultRates,
            startDateEpoch = startEpoch,
            workerCount = 3,
            logisticsFee = 15000.0,
            includeMinorConsumables = false
        )
        assertEquals(0.0, formworkLaborOnly.materialsSubtotal, 0.01)
        assertTrue(formworkLaborOnly.clientSuppliedChecklist.any { it.contains("Formwork Planks") })
        assertTrue(formworkLaborOnly.clientSuppliedChecklist.any { it.contains("Bamboo Shoring Props") })
    }

    @Test
    fun quoteClassificationParserSupportsTwoLevelModesAndLegacyMaintenanceRows() {
        val matMaint = QuotationRepository.parseQuoteClassification(
            blockSummaryJson = """{"executionMode":"FULL_SUPPLY_AND_WORK","workCategory":"MAINTENANCE"}""",
            materialsSubtotal = 55000.0
        )
        assertEquals(QuoteExecutionMode.FULL_SUPPLY_AND_WORK, matMaint.first)
        assertEquals(QuoteWorkCategory.MAINTENANCE, matMaint.second)

        val laborMaint = QuotationRepository.parseQuoteClassification(
            blockSummaryJson = """{"executionMode":"LABOR_ONLY","workCategory":"MAINTENANCE"}""",
            materialsSubtotal = 0.0
        )
        assertEquals(QuoteExecutionMode.LABOR_ONLY, laborMaint.first)
        assertEquals(QuoteWorkCategory.MAINTENANCE, laborMaint.second)

        val legacyWithParts = QuotationRepository.parseQuoteClassification(
            blockSummaryJson = """{"executionMode":"MAINTENANCE"}""",
            materialsSubtotal = 25000.0
        )
        assertEquals(QuoteExecutionMode.FULL_SUPPLY_AND_WORK, legacyWithParts.first)
        assertEquals(QuoteWorkCategory.MAINTENANCE, legacyWithParts.second)

        val legacyLaborOnly = QuotationRepository.parseQuoteClassification(
            blockSummaryJson = """{"executionMode":"MAINTENANCE"}""",
            materialsSubtotal = 0.0
        )
        assertEquals(QuoteExecutionMode.LABOR_ONLY, legacyLaborOnly.first)
        assertEquals(QuoteWorkCategory.MAINTENANCE, legacyLaborOnly.second)

        val defaultFallback = QuotationRepository.parseQuoteClassification(null, 100000.0)
        assertEquals(QuoteExecutionMode.FULL_SUPPLY_AND_WORK, defaultFallback.first)
        assertEquals(QuoteWorkCategory.CONSTRUCTION, defaultFallback.second)
    }

    @Test
    fun manualDraftCalculationAndPersistenceModeRoundTripWorkAccurately() {
        val rows = listOf(
            ManualDraftRow(
                id = "m1",
                category = LineItemCategory.LABOR,
                name = "Bricklayer 150-Block Laying",
                specification = "Per 150 block lot",
                quantity = 4.0,
                unit = "lot",
                unitPrice = 17_000.0,
                stageOrder = 1,
                stageName = "Setting Out, Digging & Footing"
            ),
            ManualDraftRow(
                id = "m2",
                category = LineItemCategory.MATERIAL,
                name = "9-Inch Vibrated Blocks",
                specification = "Standard 225mm hollow",
                quantity = 600.0,
                unit = "blocks",
                unitPrice = 750.0,
                stageOrder = 2,
                stageName = "Block Laying, Columns & Lintels"
            ),
            ManualDraftRow(
                id = "m3",
                category = LineItemCategory.SERVICE,
                name = "Water Tanker Supply",
                specification = "1000L refill",
                quantity = 2.0,
                unit = "trip",
                unitPrice = 10_000.0,
                stageOrder = 0,
                stageName = "Optional Site & Engineering Services"
            ),
            ManualDraftRow(
                id = "m4",
                category = LineItemCategory.DAMAGES_PLUS,
                name = "Breakage Allowance",
                specification = "Transit & cuts",
                quantity = 1.0,
                unit = "lot",
                unitPrice = 15_000.0,
                stageOrder = 2,
                stageName = "Block Laying, Columns & Lintels"
            ),
            ManualDraftRow(
                id = "m5",
                category = LineItemCategory.DAMAGES_MINUS,
                name = "Client Bulk Discount",
                specification = "Direct yard payment",
                quantity = 1.0,
                unit = "lot",
                unitPrice = 5_000.0,
                stageOrder = 2,
                stageName = "Block Laying, Columns & Lintels"
            ),
            ManualDraftRow(
                id = "m_blank",
                category = LineItemCategory.MATERIAL,
                name = "",
                specification = "",
                quantity = 1.0,
                unit = "pcs",
                unitPrice = 0.0
            )
        )

        val draft = QuotationCalculator.calculateManualDraft(
            tradeType = TradeType.BLOCKWORK,
            executionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            workCategory = QuoteWorkCategory.CONSTRUCTION,
            manualRows = rows,
            startDateEpoch = startEpoch,
            workerCount = 4,
            logisticsFee = 25_000.0,
            stageDurationOverrides = mapOf(1 to 4, 2 to 6)
        )

        assertEquals(QuoteDraftingMode.MANUAL, draft.draftingMode)
        assertEquals(5, draft.lineItems.size)
        assertEquals(68_000.0, draft.effectiveLaborFee, 0.01)
        assertEquals(450_000.0, draft.materialsSubtotal, 0.01)
        assertEquals(20_000.0, draft.servicesSubtotal, 0.01)
        assertEquals(15_000.0, draft.damagesPlusTotal, 0.01)
        assertEquals(5_000.0, draft.damagesMinusTotal, 0.01)
        assertEquals(10_000.0, draft.damagesNetAdjustment, 0.01)
        assertEquals(573_000.0, draft.grandTotal, 0.01)
        assertEquals(2, draft.stages.size)
        assertEquals(100, draft.stages.sumOf { it.milestonePercent })
        assertEquals(4, draft.stages.first().durationDays)

        val ironBlueprints = manualCardBlueprintsFor(
            TradeType.IRON_BENDING,
            QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            QuoteWorkCategory.CONSTRUCTION
        )
        assertTrue(ironBlueprints.any { it.cardTitle.contains("Iron Bender") })
        assertTrue(ironBlueprints.any { it.cardTitle.contains("Rebar") })

        val woodBlueprints = manualCardBlueprintsFor(
            TradeType.ROOFING_WOOD,
            QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            QuoteWorkCategory.CONSTRUCTION
        )
        assertTrue(woodBlueprints.any { it.cardTitle.contains("Formwork") })

        assertEquals(QuoteDraftingMode.MANUAL, QuotationRepository.parseDraftingMode("""{"draftingMode":"MANUAL"}"""))
        assertEquals(QuoteDraftingMode.AUTO, QuotationRepository.parseDraftingMode("""{"draftingMode":"AUTO"}"""))
        assertEquals(QuoteDraftingMode.AUTO, QuotationRepository.parseDraftingMode(null))
    }

    @Test
    fun bidirectionalManualUnitPriceAndTotalPriceSyncRelatesThroughQuantity() {
        val baseRow = ManualDraftRow(
            id = "bi1",
            category = LineItemCategory.MATERIAL,
            name = "20L Satin Emulsion Paint",
            quantity = 4.0,
            unit = "bucket",
            unitPrice = 38_000.0
        )
        assertEquals(152_000.0, baseRow.totalPrice, 0.01)

        val afterUnitEdit = applyManualUnitPrice(baseRow, 45_000.0)
        assertEquals(45_000.0, afterUnitEdit.unitPrice, 0.01)
        assertEquals(180_000.0, afterUnitEdit.totalPrice, 0.01)

        val afterTotalEdit = applyManualTotalPrice(afterUnitEdit, 200_000.0)
        assertEquals(4.0, afterTotalEdit.quantity, 0.01)
        assertEquals(50_000.0, afterTotalEdit.unitPrice, 0.01)
        assertEquals(200_000.0, afterTotalEdit.totalPrice, 0.01)

        // Zero-quantity fallback safely uses 1.0 so division by zero never happens
        val zeroQtyRow = baseRow.copy(quantity = 0.0, unitPrice = 0.0)
        val afterZeroTotal = applyManualTotalPrice(zeroQtyRow, 75_000.0)
        assertEquals(1.0, afterZeroTotal.quantity, 0.01)
        assertEquals(75_000.0, afterZeroTotal.unitPrice, 0.01)
    }

    @Test
    fun fourNewEcosystemVerticalsComputeValidStageBoqsAndBlueprints() {
        val painting = QuotationCalculator.calculatePainting(
            config = PaintingConfig(
                includeWallScreeding = true,
                doorsAndFramesCount = 6,
                entries = listOf(
                    DimensionEntry(label = "Hall Walls", width = 40.0, widthUnit = DimensionUnit.M, height = 3.0, heightUnit = DimensionUnit.M, quantity = 3)
                )
            ),
            rates = defaultRates,
            startDateEpoch = startEpoch
        )
        assertTrue(painting.lineItems.any { it.name.contains("Screeding", ignoreCase = true) || it.name.contains("Putty", ignoreCase = true) })
        assertTrue(painting.lineItems.any { it.name.contains("Paint", ignoreCase = true) })
        assertEquals(100, painting.stages.sumOf { it.milestonePercent })
        assertTrue(painting.grandTotal > 0.0)

        val interlock = QuotationCalculator.calculateInterlock(
            config = InterlockConfig(
                kerbLinearMeters = 45.0,
                includeGraniteHardcoreBase = true,
                entries = listOf(
                    DimensionEntry(label = "Compound", width = 18.0, widthUnit = DimensionUnit.M, height = 10.0, heightUnit = DimensionUnit.M, quantity = 1)
                )
            ),
            rates = defaultRates,
            startDateEpoch = startEpoch
        )
        assertTrue(interlock.lineItems.any { it.name.contains("Interlock", ignoreCase = true) || it.name.contains("Paver", ignoreCase = true) })
        assertTrue(interlock.lineItems.any { it.name.contains("Kerb", ignoreCase = true) })
        assertEquals(100, interlock.stages.sumOf { it.milestonePercent })
        assertTrue(interlock.grandTotal > 0.0)

        val hvac = QuotationCalculator.calculateHvacAc(
            config = HvacAcConfig(
                scope = HvacInstallationScope.SUPPLY_AND_INSTALL_FULL,
                unitsCount = 4,
                averagePipeRunMeters = 6.0
            ),
            rates = defaultRates,
            startDateEpoch = startEpoch
        )
        assertTrue(hvac.lineItems.any { it.name.contains("Copper", ignoreCase = true) })
        assertTrue(hvac.lineItems.any { it.name.contains("AC", ignoreCase = true) || it.name.contains("Split", ignoreCase = true) })
        assertEquals(100, hvac.stages.sumOf { it.milestonePercent })
        assertTrue(hvac.grandTotal > 0.0)

        val cctv = QuotationCalculator.calculateSecurityCctv(
            config = SecurityCctvConfig(
                scope = SecuritySystemScope.CCTV_AND_ELECTRIC_FENCE,
                cameraCount = 8,
                fencePerimeterMeters = 60.0
            ),
            rates = defaultRates,
            startDateEpoch = startEpoch
        )
        assertTrue(cctv.lineItems.any { it.name.contains("Camera", ignoreCase = true) })
        assertTrue(cctv.lineItems.any { it.name.contains("Fence", ignoreCase = true) })
        assertEquals(100, cctv.stages.sumOf { it.milestonePercent })
        assertTrue(cctv.grandTotal > 0.0)

        val gateMotor = QuotationCalculator.calculateSecurityCctv(
            config = SecurityCctvConfig(
                scope = SecuritySystemScope.GATE_AUTOMATION_AND_INTERCOM
            ),
            rates = defaultRates,
            startDateEpoch = startEpoch
        )
        assertTrue(gateMotor.lineItems.any { it.name.contains("Gate", ignoreCase = true) })
        assertTrue(gateMotor.grandTotal > 0.0)

        // Manual card blueprints exist for all 22 verticals
        TradeType.entries.forEach { trade ->
            val bps = manualCardBlueprintsFor(trade, QuoteExecutionMode.FULL_SUPPLY_AND_WORK, QuoteWorkCategory.CONSTRUCTION)
            assertTrue("Expected non-empty manual blueprints for $trade", bps.isNotEmpty())
        }
    }

    @Test
    fun steelRoofTrussAndEightExtendedEcosystemVerticalsCalculateEndToEnd() {
        val steelRoof = QuotationCalculator.calculateRoofingWood(
            config = RoofingWoodConfig(
                approach = RoofingApproach.STEEL_TRUSS_CARCASS,
                scope = RoofingScope.HIP_ROOF,
                sheetType = RoofingSheetType.STONE_COATED
            ),
            rates = defaultRates,
            startDateEpoch = startEpoch
        )
        assertTrue(steelRoof.lineItems.any { it.name.contains("C-Channel", ignoreCase = true) })
        assertTrue(steelRoof.lineItems.any { it.name.contains("Z-Batten", ignoreCase = true) })
        assertTrue(steelRoof.lineItems.none { it.name.contains("2×6 Rafters", ignoreCase = true) })
        assertEquals(100, steelRoof.stages.sumOf { it.milestonePercent })
        assertTrue(steelRoof.grandTotal > 0.0)

        val excav = QuotationCalculator.calculateExcavationConcrete(ExcavationConcreteConfig(), defaultRates, startEpoch)
        assertTrue(excav.lineItems.any { it.name.contains("Cement", ignoreCase = true) })
        assertEquals(100, excav.stages.sumOf { it.milestonePercent })
        assertTrue(excav.grandTotal > 0.0)

        val plaster = QuotationCalculator.calculatePlastering(PlasteringConfig(), defaultRates, startEpoch)
        assertTrue(plaster.lineItems.any { it.name.contains("Plaster Sand", ignoreCase = true) })
        assertEquals(100, plaster.stages.sumOf { it.milestonePercent })
        assertTrue(plaster.grandTotal > 0.0)

        val cabinetry = QuotationCalculator.calculateCabinetryJoinery(
            CabinetryJoineryConfig(includeQuartzCountertop = true),
            defaultRates,
            startEpoch
        )
        assertTrue(cabinetry.lineItems.any { it.name.contains("Quartz", ignoreCase = true) })
        assertEquals(100, cabinetry.stages.sumOf { it.milestonePercent })
        assertTrue(cabinetry.grandTotal > 0.0)

        val glass = QuotationCalculator.calculateGlassCubicles(
            GlassCubiclesConfig(scope = GlassCubiclesScope.STAIR_BALCONY_BALUSTRADE),
            defaultRates,
            startEpoch
        )
        assertTrue(glass.lineItems.any { it.name.contains("Tempered", ignoreCase = true) || it.name.contains("Toughened", ignoreCase = true) })
        assertTrue(glass.lineItems.any { it.name.contains("Handrail", ignoreCase = true) })
        assertEquals(100, glass.stages.sumOf { it.milestonePercent })
        assertTrue(glass.grandTotal > 0.0)

        val borehole = QuotationCalculator.calculateBoreholeWater(BoreholeWaterConfig(), defaultRates, startEpoch)
        assertTrue(borehole.lineItems.any { it.name.contains("Submersible", ignoreCase = true) })
        assertTrue(borehole.lineItems.any { it.name.contains("Treatment", ignoreCase = true) })
        assertEquals(100, borehole.stages.sumOf { it.milestonePercent })
        assertTrue(borehole.grandTotal > 0.0)

        val landscaping = QuotationCalculator.calculateLandscaping(LandscapingConfig(), defaultRates, startEpoch)
        assertTrue(landscaping.lineItems.any { it.name.contains("Grass", ignoreCase = true) || it.name.contains("Turf", ignoreCase = true) })
        assertEquals(100, landscaping.stages.sumOf { it.milestonePercent })
        assertTrue(landscaping.grandTotal > 0.0)

        val smart = QuotationCalculator.calculateSmartAccess(SmartAccessConfig(), defaultRates, startEpoch)
        assertTrue(smart.lineItems.any { it.name.contains("Gate", ignoreCase = true) })
        assertTrue(smart.lineItems.any { it.name.contains("Smart Mortise Door Lock", ignoreCase = true) })
        assertEquals(100, smart.stages.sumOf { it.milestonePercent })
        assertTrue(smart.grandTotal > 0.0)

        val scaffold = QuotationCalculator.calculateScaffoldRental(ScaffoldRentalConfig(), defaultRates, startEpoch)
        assertTrue(scaffold.lineItems.any { it.name.contains("H-Frame", ignoreCase = true) })
        assertEquals(100, scaffold.stages.sumOf { it.milestonePercent })
        assertTrue(scaffold.grandTotal > 0.0)

        val newTrades = listOf(
            TradeType.EXCAVATION_CONCRETE,
            TradeType.PLASTERING,
            TradeType.CABINETRY_JOINERY,
            TradeType.GLASS_CUBICLES,
            TradeType.BOREHOLE_WATER,
            TradeType.LANDSCAPING,
            TradeType.SMART_ACCESS,
            TradeType.SCAFFOLD_RENTAL,
            TradeType.ARCHITECTURE,
            TradeType.SITE_ENGINEERING,
            TradeType.SURVEY_GEOTECH
        )

        val arch = QuotationCalculator.calculateArchitecture(ArchitectureConfig(), defaultRates, startEpoch)
        assertTrue(arch.lineItems.any { it.name.contains("Architectural", ignoreCase = true) || it.name.contains("Working Drawing", ignoreCase = true) })
        assertEquals(100, arch.stages.sumOf { it.milestonePercent })
        assertTrue(arch.grandTotal > 0.0)

        val eng = QuotationCalculator.calculateSiteEngineering(SiteEngineeringConfig(), defaultRates, startEpoch)
        assertTrue(eng.lineItems.any { it.name.contains("Cube", ignoreCase = true) || it.name.contains("Supervision", ignoreCase = true) })
        assertEquals(100, eng.stages.sumOf { it.milestonePercent })
        assertTrue(eng.grandTotal > 0.0)

        val surv = QuotationCalculator.calculateSurveyGeotech(SurveyGeotechConfig(), defaultRates, startEpoch)
        assertTrue(surv.lineItems.any { it.name.contains("Beacon", ignoreCase = true) || it.name.contains("Survey", ignoreCase = true) })
        assertTrue(surv.lineItems.any { it.name.contains("CPT", ignoreCase = true) || it.name.contains("Geotechnical", ignoreCase = true) })
        assertEquals(100, surv.stages.sumOf { it.milestonePercent })
        assertTrue(surv.grandTotal > 0.0)

        newTrades.forEach { trade ->
            val laborOnly = QuotationCalculator.calculateLaborOnly(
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
                logisticsFee = 15000.0,
                includeMinorConsumables = false
            )
            assertEquals("Expected zero materials subtotal in Labor-Only for $trade", 0.0, laborOnly.materialsSubtotal, 0.01)
            assertTrue("Expected positive laborFee in Labor-Only for $trade", laborOnly.laborFee > 0.0)
            assertTrue("Expected client-supplied checklist in Labor-Only for $trade", laborOnly.clientSuppliedChecklist.isNotEmpty())

            val tasks = MaintenanceCatalog.tasksForTrade(trade)
            assertTrue("Expected maintenance tasks for $trade", tasks.isNotEmpty())
            val maintDraft = QuotationCalculator.calculateMaintenance(
                tradeType = trade,
                config = MaintenanceConfig(selectedTaskIds = MaintenanceCatalog.defaultSelectedIds(trade)),
                startDateEpoch = startEpoch
            )
            assertTrue("Expected positive Maintenance grandTotal for $trade", maintDraft.grandTotal > 0.0)
        }
    }

    @Test
    fun autoGuideProgressionCoversEveryStageWithoutHiddenTabsAndManualBlueprintsKeepSequentialTransportHeading() {
        val constructionSteps = autoGuideStepsFor(
            workCategory = QuoteWorkCategory.CONSTRUCTION,
            executionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            draftingMode = QuoteDraftingMode.AUTO
        )
        assertEquals(
            listOf(
                AutoGuideStep.EXECUTION_MODE,
                AutoGuideStep.WORK_CATEGORY,
                AutoGuideStep.CLIENT_SITE,
                AutoGuideStep.SPECS_AND_GRADE,
                AutoGuideStep.MEASUREMENTS_AND_PHASES,
                AutoGuideStep.CREW_SERVICES_TERMS,
                AutoGuideStep.REVIEW_AND_SAVE
            ),
            constructionSteps
        )
        assertEquals("Next: Work Type", autoNextButtonLabel(constructionSteps, 0))
        assertEquals("Next: Client Details", autoNextButtonLabel(constructionSteps, 1))
        assertEquals("Next: Materials", autoNextButtonLabel(constructionSteps, 2))
        assertEquals("Next: Lengths", autoNextButtonLabel(constructionSteps, 3))
        assertEquals("Next: Workmanship", autoNextButtonLabel(constructionSteps, 4))
        assertEquals("Check Total", autoNextButtonLabel(constructionSteps, 5))
        assertEquals("Save Quotation", autoNextButtonLabel(constructionSteps, 6))

        val laborConstructionSteps = autoGuideStepsFor(
            workCategory = QuoteWorkCategory.CONSTRUCTION,
            executionMode = QuoteExecutionMode.LABOR_ONLY,
            draftingMode = QuoteDraftingMode.AUTO
        )
        assertEquals(constructionSteps, laborConstructionSteps)

        val maintenanceSteps = autoGuideStepsFor(
            workCategory = QuoteWorkCategory.MAINTENANCE,
            executionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            draftingMode = QuoteDraftingMode.AUTO
        )
        assertEquals(
            listOf(
                AutoGuideStep.EXECUTION_MODE,
                AutoGuideStep.WORK_CATEGORY,
                AutoGuideStep.CLIENT_SITE,
                AutoGuideStep.FAULTS_AND_SCOPE,
                AutoGuideStep.CREW_SERVICES_TERMS,
                AutoGuideStep.REVIEW_AND_SAVE
            ),
            maintenanceSteps
        )
        assertEquals("Next: Work Type", autoNextButtonLabel(maintenanceSteps, 0))
        assertEquals("Next: Client Details", autoNextButtonLabel(maintenanceSteps, 1))
        assertEquals("Next: Repairs", autoNextButtonLabel(maintenanceSteps, 2))
        assertEquals("Next: Workmanship", autoNextButtonLabel(maintenanceSteps, 3))

        val manualSteps = autoGuideStepsFor(
            workCategory = QuoteWorkCategory.CONSTRUCTION,
            executionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            draftingMode = QuoteDraftingMode.MANUAL
        )
        assertEquals(
            listOf(
                AutoGuideStep.EXECUTION_MODE,
                AutoGuideStep.WORK_CATEGORY,
                AutoGuideStep.CLIENT_SITE,
                AutoGuideStep.MANUAL_WORKMANSHIP,
                AutoGuideStep.MANUAL_MATERIALS,
                AutoGuideStep.MANUAL_SERVICES,
                AutoGuideStep.MANUAL_ADJUSTMENTS,
                AutoGuideStep.MANUAL_TRANSPORT_TERMS,
                AutoGuideStep.MANUAL_REVIEW_SAVE
            ),
            manualSteps
        )
        assertEquals("Next: Workmanship", autoNextButtonLabel(manualSteps, 2))
        assertEquals("Next: Materials", autoNextButtonLabel(manualSteps, 3))
        assertEquals("Next: Services", autoNextButtonLabel(manualSteps, 4))
        assertEquals("Next: Adjustments", autoNextButtonLabel(manualSteps, 5))
        assertEquals("Next: Terms", autoNextButtonLabel(manualSteps, 6))
        assertEquals("Review Quote", autoNextButtonLabel(manualSteps, 7))
        assertEquals("Save Quotation", autoNextButtonLabel(manualSteps, 8))

        val fullBlueprints = manualCardBlueprintsFor(
            tradeType = TradeType.BLOCKWORK,
            executionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            workCategory = QuoteWorkCategory.CONSTRUCTION
        )
        val laborBlueprints = manualCardBlueprintsFor(
            tradeType = TradeType.BLOCKWORK,
            executionMode = QuoteExecutionMode.LABOR_ONLY,
            workCategory = QuoteWorkCategory.CONSTRUCTION
        )
        assertEquals(4, fullBlueprints.size)
        assertEquals(4, laborBlueprints.size)
        assertTrue(laborBlueprints.any { it.cardTitle.contains("Minor Consumables") })
        assertEquals(6, fullBlueprints.size + 2)
        assertEquals(6, laborBlueprints.size + 2)
    }

    @Test
    fun mergedQuoteTotalsAndTwoFaceFlyerCoverAllVerticalsAndContacts() {
        val q1 = com.example.data.local.QuotationEntity(
            id = 1L,
            ownerUserId = "u1",
            quoteNumber = "QR-101",
            tradeType = TradeType.BLOCKWORK.name,
            title = "Perimeter Fence",
            scopeSummary = "Scope 1",
            dimensionSummary = "20m",
            clientName = "Chief Obi",
            clientPhone = "0801",
            clientAddress = "Lekki",
            preparedByName = "Obi",
            businessName = "Obi Works",
            businessPhone = "0801",
            businessAddress = "Lagos",
            projectStartDateEpoch = startEpoch,
            workerCount = 3,
            materialsSubtotal = 200_000.0,
            servicesSubtotal = 25_000.0,
            damagesPlusTotal = 0.0,
            damagesMinusTotal = 0.0,
            laborFee = 80_000.0,
            logisticsFee = 15_000.0,
            grandTotal = 320_000.0
        )
        val q2 = com.example.data.local.QuotationEntity(
            id = 2L,
            ownerUserId = "u1",
            quoteNumber = "QR-102",
            tradeType = TradeType.ARCHITECTURE.name,
            title = "Architectural Design",
            scopeSummary = "Scope 2",
            dimensionSummary = "300 sqm",
            clientName = "Chief Obi",
            clientPhone = "0801",
            clientAddress = "Lekki",
            preparedByName = "Obi",
            businessName = "Obi Works",
            businessPhone = "0801",
            businessAddress = "Lagos",
            projectStartDateEpoch = startEpoch,
            workerCount = 2,
            materialsSubtotal = 50_000.0,
            servicesSubtotal = 100_000.0,
            damagesPlusTotal = 0.0,
            damagesMinusTotal = 0.0,
            laborFee = 120_000.0,
            logisticsFee = 10_000.0,
            grandTotal = 280_000.0
        )
        val d1 = com.example.data.local.QuotationWithDetails(q1, emptyList(), emptyList(), null, null)
        val d2 = com.example.data.local.QuotationWithDetails(q2, emptyList(), emptyList(), null, null)

        val mergedTotals = com.example.pdf.QuotePdfGenerator.computeMergedQuoteTotals(listOf(d1, d2))
        assertEquals(2, mergedTotals.quoteCount)
        assertEquals(250_000.0, mergedTotals.totalMaterialsNgn, 0.01)
        assertEquals(125_000.0, mergedTotals.totalServicesNgn, 0.01)
        assertEquals(200_000.0, mergedTotals.totalWorkmanshipNgn, 0.01)
        assertEquals(25_000.0, mergedTotals.totalLogisticsNgn, 0.01)
        assertEquals(600_000.0, mergedTotals.grandTotalNgn, 0.01)

        // Ensure all 25 trade verticals remain intact across Quote Ridge
        assertEquals(25, TradeType.entries.size)
    }

    @Test
    fun multiDimensionLengthSummaryAndSevenPdfStylesAndNineThemesAreValid() {
        val entries = listOf(
            LengthDimensionEntry(label = "Front Wall", length = 10.0, unit = DimensionUnit.M, quantity = 1, width = 3.0, widthUnit = DimensionUnit.M),
            LengthDimensionEntry(label = "Side Run", length = 10.0, unit = DimensionUnit.FT, quantity = 2),
            LengthDimensionEntry(label = "Trim Strip", length = 150.0, unit = DimensionUnit.CM, quantity = 2),
            LengthDimensionEntry(label = "Door Span", length = 1200.0, unit = DimensionUnit.MM, quantity = 1)
        )
        val summary = computeLengthDimensionSummary(entries)
        assertEquals(4, summary.rowCount)
        assertEquals(6, summary.totalPieces)
        // 10.0 + (2 * 3.048) + (2 * 1.5) + 1.2 = 20.296 m
        assertEquals(20.296, summary.totalLengthMeters, 0.001)
        assertEquals(30.0, summary.totalAreaSqMeters, 0.001)
        assertTrue(summary.breakdownText.contains("10m"))
        assertTrue(summary.breakdownText.contains("2×10ft"))

        // 7 distinct final PDF format styles (current + 6 new)
        val styles = com.example.pdf.PdfStylePreset.entries
        assertEquals(7, styles.size)
        assertEquals(7, styles.map { it.primaryHex }.toSet().size)
        assertEquals(com.example.pdf.PdfStylePreset.CLASSIC_SLATE, styles.first())

        // Expanded theme collection beyond System, Light, Dark
        val themes = com.example.data.local.AppThemeMode.entries
        assertTrue(themes.size >= 9)
        assertTrue(com.example.data.local.AppThemeMode.SYSTEM.isDarkPalette(true))
        assertFalse(com.example.data.local.AppThemeMode.SYSTEM.isDarkPalette(false))
        assertFalse(com.example.data.local.AppThemeMode.OCEAN_BLUE.isDarkPalette(true))
        assertTrue(com.example.data.local.AppThemeMode.MIDNIGHT_NAVY.isDarkPalette(false))
        assertFalse(com.example.data.local.AppThemeMode.WARM_SAND.isDarkPalette(true))
        assertTrue(com.example.data.local.AppThemeMode.FOREST_DUSK.isDarkPalette(false))
        assertFalse(com.example.data.local.AppThemeMode.ROYAL_GRAPHITE.isDarkPalette(true))
        assertTrue(com.example.data.local.AppThemeMode.AMBER_CHARCOAL.isDarkPalette(false))
    }

    @Test
    fun catalogVerticalLimitFilteringEnforcesEnabledTradesStrictly() {
        // Every one of the 25 TradeType verticals maps to a unique catalog category label
        assertEquals(25, ALL_MATERIAL_CATALOG_CATEGORIES.toSet().size)
        assertEquals(26, ALL_SERVICE_CATALOG_CATEGORIES.toSet().size)
        TradeType.entries.forEach { trade ->
            assertEquals(trade, tradeForCatalogCategory(trade.catalogCategory()))
            assertEquals(trade, tradeForCatalogCategory(trade.name))
            assertEquals(trade.catalogCategory(), normalizeCatalogCategory(trade.name))
        }

        // Plumbing-only subscriber sees ONLY Plumbing materials & services (no other vertical, no General Engineering)
        val plumbingOnly = listOf(TradeType.PLUMBING)
        assertEquals(listOf("Plumbing"), allowedMaterialCategoriesFor(plumbingOnly))
        assertEquals(listOf("Plumbing"), allowedServiceCategoriesFor(plumbingOnly, includeGeneralEngineering = false))
        assertTrue(isMaterialCategoryAllowed("Plumbing", plumbingOnly))
        assertTrue(isServiceCategoryAllowed("PLUMBING", plumbingOnly, includeGeneralEngineering = false))
        assertFalse(isMaterialCategoryAllowed("Aluminum", plumbingOnly))
        assertFalse(isMaterialCategoryAllowed("Electrical", plumbingOnly))
        assertFalse(isMaterialCategoryAllowed("Blockwork & Masonry", plumbingOnly))
        assertFalse(isServiceCategoryAllowed("General Engineering", plumbingOnly, includeGeneralEngineering = false))
        assertFalse(isServiceCategoryAllowed("ROOFING_WOOD", plumbingOnly, includeGeneralEngineering = false))

        // Multi-vertical subscriber sees exactly their assigned verticals
        val mepSubset = listOf(TradeType.PLUMBING, TradeType.ELECTRICAL)
        assertEquals(listOf("Plumbing", "Electrical"), allowedMaterialCategoriesFor(mepSubset))
        assertTrue(isMaterialCategoryAllowed("Electrical", mepSubset))
        assertFalse(isMaterialCategoryAllowed("Solar & Power", mepSubset))
        assertFalse(isServiceCategoryAllowed("General Engineering", mepSubset, includeGeneralEngineering = false))

        // Admin / full-access sees all 25 verticals plus General Engineering
        assertTrue(isServiceCategoryAllowed("General Engineering", TradeType.entries, includeGeneralEngineering = true))
        assertEquals("Woodwork & Roofing", normalizeCatalogCategory("ROOFING_WOOD"))
        assertEquals("Blockwork & Masonry", normalizeCatalogCategory("BLOCKWORK"))

        // Every seeded market rate key in QuotationCalculator maps into one of the 25 canonical categories
        val validCategories = ALL_MATERIAL_CATALOG_CATEGORIES.toSet()
        QuotationCalculator.defaultMarketRates.keys.forEach { key ->
            val cat = when {
                key.startsWith("alum_") -> "Aluminum"
                key.startsWith("weld_") -> "Welding"
                key.startsWith("iron_") -> "Iron Bending"
                key.startsWith("wood_") || key.startsWith("roof_") || key.startsWith("carpenter_") -> "Woodwork & Roofing"
                key.startsWith("excav_") -> "Excavation & Concrete"
                key.startsWith("plaster_") -> "Plastering & Rendering"
                key.startsWith("paint_") -> "Painting"
                key.startsWith("cab_") -> "Cabinetry & Joinery"
                key.startsWith("glass_") -> "Glass & Cubicles"
                key.startsWith("elec_") -> "Electrical"
                key.startsWith("plumb_") -> "Plumbing"
                key.startsWith("bore_") -> "Borehole & Water"
                key.startsWith("solar_") -> "Solar & Power"
                key.startsWith("tile_") -> "Tiling"
                key.startsWith("pop_") -> "P.O.P. & Ceilings"
                key.startsWith("interlock_") -> "Interlocking & Paving"
                key.startsWith("land_") -> "Landscaping & Garden"
                key.startsWith("hvac_") -> "HVAC & AC"
                key.startsWith("sec_") -> "CCTV & Security"
                key.startsWith("smart_") -> "Smart & Access"
                key.startsWith("scaff_") -> "Scaffolding & Hire"
                key.startsWith("arch_") -> "Architecture"
                key.startsWith("eng_") -> "Site Engineering"
                key.startsWith("surv_") -> "Survey & Geotech"
                else -> "Blockwork & Masonry"
            }
            assertTrue("Unmapped category $cat for key $key", cat in validCategories)
        }
    }
}





