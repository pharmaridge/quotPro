// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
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
        assertEquals(result.plusDamagesBlocks, result.foundationPlusDamagesBlocks + result.superstructurePlusDamagesBlocks)
        assertEquals(40.0, result.trenchCenterLineMeters, 0.01)
        assertTrue(result.trenchExcavationAreaSqM > 0.0)
        assertTrue(result.footingCementBags > 0.0)
        assertTrue(result.footingGraniteTonnes > 0.0)
        assertTrue(result.foundationMortarCementBags > 0.0)
        assertTrue(result.superstructureMortarCementBags > 0.0)
        assertTrue(result.lintelCementBags > 0.0)
        assertTrue(result.lintelGraniteTonnes > 0.0)
        assertTrue(result.cementBags50Kg > 30.0)
        assertTrue(result.graniteTonnes > 0.0)
        assertTrue(result.rebarY12Lengths12m > 0.0)
        assertTrue(result.rebarY8Lengths12m > 0.0)
        assertTrue(result.formworkPlanksCount >= 4.0)
    }

    @Test
    fun blockworkTrenchCenterLineSumsMultipleWallSegments() {
        val cfg = BlockworkConfig(
            scope = BlockworkScope.WHOLE_BUILDING,
            wallSegments = listOf(
                WallSegmentEntry(label = "External Walls", length = 86.0, lengthUnit = DimensionUnit.M),
                WallSegmentEntry(label = "Internal Partitions", length = 45.0, lengthUnit = DimensionUnit.M)
            )
        )
        val result = MaterialQuantityEstimator.estimateBlockworkQuantities(cfg)
        assertEquals(131.0, result.trenchCenterLineMeters, 0.01)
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

    @Test
    fun electricalQuantitiesComputeConduitsCablesAndAccessories() {
        val cfg = ElectricalConfig(
            approach = ElectricalApproach.FULL_FIRST_AND_SECOND_FIX,
            buildingPreset = ElectricalBuildingPreset.FOUR_BEDROOM_DUPLEX,
            phase = ElectricalPhase.THREE_PHASE,
            lightingPoints = 36,
            socketPoints13A = 30,
            heavyPointsAcHeaterCooker = 8,
            includeCopperEarthingAndSurge = true,
            includeChangeoverSwitch = true
        )
        val qty = MaterialQuantityEstimator.estimateElectricalQuantities(cfg)
        assertEquals(74, qty.totalPointsCount)
        assertTrue(qty.conduitPipes20mm > 20.0)
        assertTrue(qty.conduitPipes25mm > 5.0)
        assertTrue(qty.cableCoils1_5mm >= 2.0)
        assertTrue(qty.cableCoils2_5mm >= 2.0)
        assertTrue(qty.cableCoils4mm >= 2.0)
        assertEquals(1.0, qty.changeoverAndEarthingSets, 0.01)
    }

    @Test
    fun plumbingQuantitiesScaleWithBathroomsStoreysAndTankOptions() {
        val cfg = PlumbingConfig(
            approach = PlumbingApproach.FULL_FIRST_AND_SECOND_FIX,
            bathroomsCount = 4,
            kitchensAndUtilityCount = 2,
            storeysCount = 2,
            includeOverheadTankAndPump = true,
            includeWaterHeaters = true,
            includeSepticTieInAndChambers = true
        )
        val qty = MaterialQuantityEstimator.estimatePlumbingQuantities(cfg)
        assertTrue(qty.totalWetPoints >= 14)
        assertEquals(4.0, qty.wcAndBasinSets, 0.01)
        assertEquals(2, qty.kitchensCount)
        assertEquals(4.0, qty.waterHeatersCount, 0.01)
        assertEquals(1.0, qty.overheadTankUnits, 0.01)
        assertEquals(1.0, qty.boosterPumpSets, 0.01)
        assertTrue(qty.pprRiserPipes32mm >= 4.0)
        assertTrue(qty.inspectionChamberSets >= 3.0)
    }

    @Test
    fun solarQuantitiesHonorApproachScopes() {
        val backupOnly = SolarConfig(
            approach = SolarApproach.INVERTER_BATTERY_BACKUP_ONLY,
            inverterCapacity = SolarInverterCapacity.KVA_3_5_24V,
            batteryType = SolarBatteryType.TUBULAR_220AH_12V,
            batteryCount = 2,
            panelCount = 6
        )
        val backupQty = MaterialQuantityEstimator.estimateSolarQuantities(backupOnly)
        assertEquals(1, backupQty.inverterUnits)
        assertEquals(2, backupQty.batteryCount)
        assertEquals(0, backupQty.panelCount)
        assertEquals(0.0, backupQty.aluminumRailSets, 0.01)

        val upgrade = SolarConfig(
            approach = SolarApproach.SOLAR_PANEL_ARRAY_UPGRADE,
            panelWattage = SolarPanelWattage.MONO_550W,
            panelCount = 8,
            panelCableRunMeters = 30.0
        )
        val upgradeQty = MaterialQuantityEstimator.estimateSolarQuantities(upgrade)
        assertEquals(0, upgradeQty.inverterUnits)
        assertEquals(0, upgradeQty.batteryCount)
        assertEquals(8, upgradeQty.panelCount)
        assertEquals(4400, upgradeQty.totalSolarWatts)
        assertEquals(4.0, upgradeQty.aluminumRailSets, 0.01)
    }

    @Test
    fun tilingQuantitiesCalculateCartonsAdhesiveAndWhiteCement() {
        val floorWithGum = TilingConfig(
            approach = TilingApproach.FULL_FLOOR_AND_WALL_TILING,
            tileFormat = TileFormatOption.PORCELAIN_60X60,
            beddingMethod = TileBeddingMethod.TILE_ADHESIVE_GUM,
            skirtingOrWallMeters = 40.0,
            includeTileTrimsAndSpacers = true,
            wastagePercent = 10.0,
            entries = listOf(
                DimensionEntry(label = "Parlour", width = 6.0, widthUnit = DimensionUnit.M, height = 5.0, heightUnit = DimensionUnit.M, quantity = 1)
            )
        )
        val floorQty = MaterialQuantityEstimator.estimateTilingQuantities(floorWithGum)
        assertEquals(30.0, floorQty.floorAreaSqM, 0.01)
        assertEquals(6.0, floorQty.skirtingOrWallAreaSqM, 0.01) // 40m * 0.15m
        assertEquals(36.0, floorQty.netTileAreaSqM, 0.01)
        assertTrue(floorQty.floorCartons >= 23.0)
        assertTrue(floorQty.wallOrSkirtingCartons >= 5.0)
        assertEquals(floorQty.floorCartons + floorQty.wallOrSkirtingCartons, floorQty.totalCartons, 0.01)
        assertTrue(floorQty.tileAdhesiveBags20Kg >= 9.0)
        assertTrue(floorQty.whiteCementPacks5Kg >= 2.0)
        assertTrue(floorQty.spacerAndTrimSets >= 2.0)

        val wetWall = TilingConfig(
            approach = TilingApproach.BATHROOM_KITCHEN_WALL_TILING,
            tileFormat = TileFormatOption.WALL_30X60,
            beddingMethod = TileBeddingMethod.SAND_CEMENT_SCREED,
            skirtingOrWallMeters = 10.0,
            wallHeightMeters = 2.4,
            entries = listOf(DimensionEntry(label = "Bath", width = 2.5, widthUnit = DimensionUnit.M, height = 2.0, heightUnit = DimensionUnit.M, quantity = 1))
        )
        val wetQty = MaterialQuantityEstimator.estimateTilingQuantities(wetWall)
        assertEquals(24.0, wetQty.skirtingOrWallAreaSqM, 0.01)
        assertEquals(0.0, wetQty.tileAdhesiveBags20Kg, 0.01)
        assertTrue(wetQty.cementBags50Kg >= 5.0)
    }

    @Test
    fun popQuantitiesSupportCastPopAndGypsumBoard() {
        val castPop = PopConfig(
            approach = PopApproach.CLASSIC_CAST_POP_DESIGN,
            complexity = PopDesignComplexity.COVE_ROPE_LIGHT_STEPPED,
            wallSkimAreaSqM = 12.0,
            entries = listOf(
                DimensionEntry(label = "Living Room", width = 6.0, widthUnit = DimensionUnit.M, height = 5.0, heightUnit = DimensionUnit.M, quantity = 1)
            )
        )
        val castQty = MaterialQuantityEstimator.estimatePopQuantities(castPop)
        assertEquals(30.0, castQty.ceilingAreaSqM, 0.01)
        assertTrue(castQty.popCastingBags40Kg >= 10.0)
        assertTrue(castQty.filasseFiberKg >= 10.0)
        assertEquals(0.0, castQty.gypsumBoards4x8, 0.01)

        val gypsum = PopConfig(
            approach = PopApproach.GYPSUM_BOARD_SUSPENDED,
            complexity = PopDesignComplexity.FLAT_SIMPLE_CORNICE,
            entries = listOf(
                DimensionEntry(label = "Office", width = 6.0, widthUnit = DimensionUnit.M, height = 5.0, heightUnit = DimensionUnit.M, quantity = 1)
            )
        )
        val gypsumQty = MaterialQuantityEstimator.estimatePopQuantities(gypsum)
        assertTrue(gypsumQty.gypsumBoards4x8 >= 10.0)
        assertTrue(gypsumQty.metalChannelLengths >= 20.0)
        assertTrue(gypsumQty.screwAndTapeSets >= 2.0)
        assertEquals(0.0, gypsumQty.filasseFiberKg, 0.01)
    }

    @Test
    fun solarApplianceLoadCalculatorSizesInverterBatteriesAndPanels() {
        val midSizing = MaterialQuantityEstimator.estimateSolarLoadFromAppliances(
            lightingAndFansCount = 8,
            tvAndRouterCount = 2,
            fridgeOrFreezerCount = 1,
            pumpingOrInverterAcCount = 1,
            backupHours = 8,
            batteryType = SolarBatteryType.LIFEPO4_5KWH_48V,
            panelWattage = SolarPanelWattage.MONO_550W
        )
        assertEquals(2270, midSizing.totalRunningWatts)
        assertEquals(3.5, midSizing.requiredKvaWithSurge, 0.01)
        assertEquals(SolarInverterCapacity.KVA_3_5_24V, midSizing.suggestedCapacity)

        val lithiumSizing = MaterialQuantityEstimator.estimateSolarLoadFromAppliances(
            lightingAndFansCount = 8,
            tvAndRouterCount = 4,
            fridgeOrFreezerCount = 2,
            pumpingOrInverterAcCount = 1,
            backupHours = 10,
            batteryType = SolarBatteryType.LIFEPO4_5KWH_48V,
            panelWattage = SolarPanelWattage.MONO_550W
        )
        assertEquals(2770, lithiumSizing.totalRunningWatts)
        assertTrue(lithiumSizing.requiredKvaWithSurge > 3.5)
        assertEquals(SolarInverterCapacity.KVA_5_0_48V, lithiumSizing.suggestedCapacity)
        assertTrue(lithiumSizing.suggestedBatteryCount >= 1)
        assertTrue(lithiumSizing.suggestedPanelCount >= 8)

        val tubularSizing = MaterialQuantityEstimator.estimateSolarLoadFromAppliances(
            lightingAndFansCount = 8,
            tvAndRouterCount = 4,
            fridgeOrFreezerCount = 2,
            pumpingOrInverterAcCount = 1,
            backupHours = 10,
            batteryType = SolarBatteryType.TUBULAR_220AH_12V,
            panelWattage = SolarPanelWattage.MONO_550W
        )
        assertEquals(0, tubularSizing.suggestedBatteryCount % 4)
        assertTrue(tubularSizing.suggestedBatteryCount > lithiumSizing.suggestedBatteryCount)
    }

    @Test
    fun diagonalTileLayoutAndStructuralConcreteMixScaleQuantities() {
        val straight = MaterialQuantityEstimator.estimateTilingQuantities(
            TilingConfig(layoutPattern = TileLayoutPattern.STRAIGHT_GRID)
        )
        val diagonal = MaterialQuantityEstimator.estimateTilingQuantities(
            TilingConfig(layoutPattern = TileLayoutPattern.DIAGONAL_BRICKBOND)
        )
        assertTrue(diagonal.grossTileAreaSqM > straight.grossTileAreaSqM)
        assertTrue(diagonal.totalCartons >= straight.totalCartons)

        val standardMix = MaterialQuantityEstimator.estimateBlockworkQuantities(
            BlockworkConfig(concreteMixGrade = ConcreteMixGrade.STANDARD_1_3_6)
        )
        val richMix = MaterialQuantityEstimator.estimateBlockworkQuantities(
            BlockworkConfig(concreteMixGrade = ConcreteMixGrade.STRUCTURAL_1_2_4)
        )
        assertTrue(richMix.footingCementBags > standardMix.footingCementBags)
        assertTrue(richMix.lintelCementBags >= standardMix.lintelCementBags)
    }

    @Test
    fun tilingWallApproachUsesWallTileCartonCoverageEvenWithLargeFloorTileFormat() {
        val qty = MaterialQuantityEstimator.estimateTilingQuantities(
            TilingConfig(
                approach = TilingApproach.BATHROOM_KITCHEN_WALL_TILING,
                tileFormat = TileFormatOption.PORCELAIN_80X80,
                skirtingOrWallMeters = 10.0,
                wallHeightMeters = 2.4,
                wastagePercent = 10.0,
                layoutPattern = TileLayoutPattern.STRAIGHT_GRID,
                entries = listOf(DimensionEntry(label = "Bath", width = 2.5, widthUnit = DimensionUnit.M, height = 2.0, heightUnit = DimensionUnit.M, quantity = 1))
            )
        )
        // Gross wall area = 24 * 1.10 = 26.4 m²; WALL_30X60 coverage = 1.44 -> ceil(26.4/1.44) = 19 cartons (vs 14 if wrongly using 1.92)
        assertEquals(19.0, qty.wallOrSkirtingCartons, 0.01)
    }

    @Test
    fun customPhasesStrictlyGateQuantitiesAcrossBlockworkElectricalPlumbingAndSolar() {
        val mortarOnly = MaterialQuantityEstimator.estimateBlockworkQuantities(
            BlockworkConfig(
                wallSegments = listOf(WallSegmentEntry(label = "Walls", length = 40.0, lengthUnit = DimensionUnit.M)),
                customPhases = BlockworkPhasePreset.BLOCKS_AND_MORTAR_ONLY.phases
            )
        )
        assertTrue(mortarOnly.foundationBlocks > 0)
        assertTrue(mortarOnly.superstructureBlocks > 0)
        assertEquals(0.0, mortarOnly.footingCementBags, 0.01)
        assertEquals(0.0, mortarOnly.lintelCementBags, 0.01)
        assertEquals(0.0, mortarOnly.rebarY12Lengths12m, 0.01)
        assertEquals(0.0, mortarOnly.plasterAreaSqM, 0.01)

        val plasterOnly = MaterialQuantityEstimator.estimateBlockworkQuantities(
            BlockworkConfig(
                wallSegments = listOf(WallSegmentEntry(label = "Walls", length = 30.0, lengthUnit = DimensionUnit.M)),
                customPhases = setOf(BlockworkPhase.PLASTERING)
            )
        )
        assertEquals(0, plasterOnly.netBlocksRequired)
        assertTrue(plasterOnly.plasterAreaSqM > 0.0)
        assertEquals(plasterOnly.plasterCementBags50Kg, plasterOnly.cementBags50Kg, 0.01)

        val elecConduitOnly = MaterialQuantityEstimator.estimateElectricalQuantities(
            ElectricalConfig(customPhases = setOf(ElectricalWorkPhase.CONDUIT_PIPING))
        )
        assertTrue(elecConduitOnly.conduitPipes20mm > 0.0)
        assertEquals(0.0, elecConduitOnly.cableCoils1_5mm, 0.01)
        assertEquals(0.0, elecConduitOnly.distributionBoardUnits, 0.01)
        assertEquals(0, elecConduitOnly.switchAndSocketAccessories)

        val plumbSanitaryOnly = MaterialQuantityEstimator.estimatePlumbingQuantities(
            PlumbingConfig(customPhases = setOf(PlumbingPhase.SANITARY_WARES_HEATERS))
        )
        assertEquals(0.0, plumbSanitaryOnly.pprSupplyPipes20_25mm, 0.01)
        assertEquals(0.0, plumbSanitaryOnly.overheadTankUnits, 0.01)
        assertTrue(plumbSanitaryOnly.wcAndBasinSets > 0.0)

        val solarPvOnly = MaterialQuantityEstimator.estimateSolarQuantities(
            SolarConfig(customPhases = setOf(SolarPhase.PV_ARRAY_RAILS), panelCount = 6)
        )
        assertEquals(6, solarPvOnly.panelCount)
        assertEquals(0, solarPvOnly.batteryCount)
        assertEquals(0, solarPvOnly.inverterUnits)
        assertTrue(solarPvOnly.pvTwinCable6mmMeters > 0.0)
    }

    @Test
    fun ironBendingQuantitiesCalculateD2Over162WeightAndRespectCustomPhases() {
        val full = MaterialQuantityEstimator.estimateIronBendingQuantities(
            IronBendingConfig(
                primaryGrade = IronBendingPrimaryGrade.Y12_STANDARD,
                stirrupGrade = IronBendingStirrupGrade.Y8_STANDARD,
                footingPadCount = 10,
                groundBeamMeters = 40.0,
                columnCount = 12,
                columnHeightMeters = 3.2,
                barsPerColumn = 4,
                lintelAndRingBeamMeters = 48.0,
                deckingSlabAreaSqM = 100.0,
                slabBarSpacingMm = 200.0,
                staircaseFlights = 1,
                stirrupSpacingMm = 175.0
            )
        )
        assertTrue(full.footingPrimaryBars12m > 0.0)
        assertTrue(full.columnMainBars12m > 0.0)
        assertTrue(full.lintelBeamMainBars12m > 0.0)
        assertTrue(full.slabAndStairBars12m > 0.0)
        assertTrue(full.totalPrimaryBars12m > 40.0)
        assertTrue(full.totalStirrupBars12m > 10.0)
        assertTrue(full.bindingWireRolls >= 1.0)
        val expectedWeight = (full.totalPrimaryBars12m * IronBendingPrimaryGrade.Y12_STANDARD.kgPer12mBar) +
            (full.totalStirrupBars12m * IronBendingStirrupGrade.Y8_STANDARD.kgPer12mBar)
        assertEquals(expectedWeight, full.totalSteelWeightKg, 1.0)

        val pillarsOnly = MaterialQuantityEstimator.estimateIronBendingQuantities(
            IronBendingConfig(
                primaryGrade = IronBendingPrimaryGrade.Y16_HEAVY,
                customPhases = setOf(IronBendingPhase.COLUMNS_PILLARS),
                columnCount = 8,
                barsPerColumn = 6
            )
        )
        assertEquals(0.0, pillarsOnly.footingPrimaryBars12m, 0.01)
        assertEquals(0.0, pillarsOnly.lintelBeamMainBars12m, 0.01)
        assertEquals(0.0, pillarsOnly.slabAndStairBars12m, 0.01)
        assertTrue(pillarsOnly.columnMainBars12m > 0.0)
        assertTrue(pillarsOnly.columnStirrupBars12m > 0.0)
    }

    @Test
    fun roofingWoodFormworkQuantitiesSupport1x12PlanksAnd18mmMarineBoard() {
        val plankQty = MaterialQuantityEstimator.estimateRoofingWoodQuantities(
            RoofingWoodConfig(
                approach = RoofingApproach.CONCRETE_FORMWORK_ONLY,
                scope = RoofingScope.CONCRETE_FORMWORK_SHUTTERING,
                formworkBoardMaterial = FormworkBoardMaterial.HARDWOOD_PLANKS_1X12,
                formworkReuseCycles = 1,
                formworkColumnCount = 12,
                formworkColumnHeightMeters = 3.0,
                formworkBeamLintelMeters = 45.0,
                formworkDeckingAreaSqM = 80.0,
                formworkStairFlights = 1,
                includeFormworkPropsAndOil = true
            )
        )
        assertTrue(plankQty.formworkContactAreaSqM > 100.0)
        assertTrue(plankQty.formworkHardwood1x12Planks > 20.0)
        assertEquals(0.0, plankQty.formworkMarineBoards18mm, 0.01)
        assertTrue(plankQty.formworkBambooProps > 10.0)
        assertTrue(plankQty.formworkReleaseOilTins4L >= 1.0)

        val marineReusedQty = MaterialQuantityEstimator.estimateRoofingWoodQuantities(
            RoofingWoodConfig(
                approach = RoofingApproach.CONCRETE_FORMWORK_ONLY,
                scope = RoofingScope.CONCRETE_FORMWORK_SHUTTERING,
                formworkBoardMaterial = FormworkBoardMaterial.MARINE_BOARD_18MM,
                formworkReuseCycles = 3,
                formworkColumnCount = 12,
                formworkColumnHeightMeters = 3.0,
                formworkBeamLintelMeters = 45.0,
                formworkDeckingAreaSqM = 80.0,
                formworkStairFlights = 1
            )
        )
        assertEquals(0.0, marineReusedQty.formworkHardwood1x12Planks, 0.01)
        assertTrue(marineReusedQty.formworkMarineBoards18mm >= 10.0)
        assertEquals(plankQty.formworkContactAreaSqM, marineReusedQty.formworkContactAreaSqM, 0.01)
    }

    @Test
    fun paintingInterlockHvacAndSecurityEstimatorsProduceAccurateNigerianQuantities() {
        val paintQty = MaterialQuantityEstimator.estimatePaintingQuantities(
            PaintingConfig(
                includeWallScreeding = true,
                coatsCount = 2,
                doorsAndFramesCount = 5,
                entries = listOf(
                    DimensionEntry(label = "Walls", width = 25.0, widthUnit = DimensionUnit.M, height = 3.0, heightUnit = DimensionUnit.M, quantity = 4)
                )
            )
        )
        assertTrue(paintQty.screedPuttyBags20Kg > 0.0)
        assertTrue(paintQty.primerBuckets20L > 0.0)
        assertTrue(paintQty.finishPaintBuckets20L > 0.0)
        assertTrue(paintQty.glossDoorPaintTins4L >= 1.0)

        val interlockQty = MaterialQuantityEstimator.estimateInterlockQuantities(
            InterlockConfig(
                kerbLinearMeters = 50.0,
                includeGraniteHardcoreBase = true,
                entries = listOf(
                    DimensionEntry(label = "Driveway", width = 20.0, widthUnit = DimensionUnit.M, height = 10.0, heightUnit = DimensionUnit.M, quantity = 1)
                )
            )
        )
        assertTrue(interlockQty.paverOrderSqM >= 200.0)
        assertTrue(interlockQty.estimatedStonesCount > 0)
        assertTrue(interlockQty.stoneDustTonnes > 0.0)
        assertTrue(interlockQty.hardcoreGraniteTonnes > 0.0)
        assertTrue(interlockQty.precastKerbs1mCount >= 50.0)

        val hvacQty = MaterialQuantityEstimator.estimateHvacAcQuantities(
            HvacAcConfig(
                scope = HvacInstallationScope.SUPPLY_AND_INSTALL_FULL,
                unitsCount = 3,
                averagePipeRunMeters = 6.0
            )
        )
        assertEquals(3, hvacQty.unitsCount)
        assertEquals(18.0, hvacQty.totalCopperPipeMeters, 0.01)
        assertTrue(hvacQty.isolatorAndAvsUnits >= 3.0)

        val secQty = MaterialQuantityEstimator.estimateSecurityCctvQuantities(
            SecurityCctvConfig(
                scope = SecuritySystemScope.CCTV_AND_ELECTRIC_FENCE,
                cameraCount = 6,
                fencePerimeterMeters = 50.0
            )
        )
        assertEquals(6, secQty.cameraCount)
        assertTrue(secQty.cableRollsOrMeters > 0.0)
        assertTrue(secQty.fencePolesCount > 0.0)
        assertEquals(1.0, secQty.fenceEnergizerSets, 0.01)

        val gateQty = MaterialQuantityEstimator.estimateSecurityCctvQuantities(
            SecurityCctvConfig(scope = SecuritySystemScope.GATE_AUTOMATION_AND_INTERCOM)
        )
        assertEquals(1.0, gateQty.gateMotorUnits, 0.01)
    }

    @Test
    fun steelRoofTrussesAndEightExtendedVerticalEstimatorsProduceAccurateTakeOffs() {
        val steelRoofQty = MaterialQuantityEstimator.estimateRoofingWoodQuantities(
            RoofingWoodConfig(
                approach = RoofingApproach.STEEL_TRUSS_CARCASS,
                scope = RoofingScope.HIP_ROOF,
                buildingLength = 15.0,
                buildingLengthUnit = DimensionUnit.M,
                buildingWidth = 10.0,
                buildingWidthUnit = DimensionUnit.M
            )
        )
        assertEquals(0.0, steelRoofQty.wallPlate3x4Lengths, 0.01)
        assertEquals(0.0, steelRoofQty.rafterAndTieBeam2x6Lengths, 0.01)
        assertEquals(0.0, steelRoofQty.kingpostAndStrut2x4Lengths, 0.01)
        assertEquals(0.0, steelRoofQty.purlin2x3Lengths, 0.01)
        assertTrue(steelRoofQty.steelTrussCChannel6mLengths > 0.0)
        assertTrue(steelRoofQty.steelBatten6mLengths > 0.0)
        assertTrue(steelRoofQty.steelTekScrewPackets > 0.0)

        val excavQty = MaterialQuantityEstimator.estimateExcavationConcreteQuantities(ExcavationConcreteConfig())
        assertTrue(excavQty.excavationVolumeCuM > 0.0)
        assertTrue(excavQty.cementBags50Kg > 0.0)
        assertTrue(excavQty.graniteTonnes > 0.0)

        val plasterQty = MaterialQuantityEstimator.estimatePlasteringQuantities(PlasteringConfig())
        assertTrue(plasterQty.netPlasterAreaSqM > 0.0)
        assertTrue(plasterQty.smoothPlasterSandTonnes > 0.0)

        val cabQty = MaterialQuantityEstimator.estimateCabinetryJoineryQuantities(
            CabinetryJoineryConfig(includeQuartzCountertop = true)
        )
        assertTrue(cabQty.boardSheets4x8 > 0.0)
        assertTrue(cabQty.quartzCountertopMeters > 0.0)

        val glassQty = MaterialQuantityEstimator.estimateGlassCubiclesQuantities(GlassCubiclesConfig())
        assertTrue(glassQty.orderGlassAreaSqM > glassQty.netGlassAreaSqM)
        assertTrue(glassQty.showerHingeSets > 0.0)

        val smartQty = MaterialQuantityEstimator.estimateSmartAccessQuantities(SmartAccessConfig())
        assertTrue(smartQty.fencePolesCount > 0.0)
        assertTrue(smartQty.gateMotorUnits > 0)
        assertTrue(smartQty.smartSwitchUnits > 0)

        val boreQty = MaterialQuantityEstimator.estimateBoreholeWaterQuantities(BoreholeWaterConfig())
        assertTrue(boreQty.pvcCasingLengths3m > 0.0)
        assertEquals(1.0, boreQty.submersiblePumpUnits, 0.01)
        assertEquals(1.0, boreQty.treatmentPlantKits, 0.01)

        val scaffQty = MaterialQuantityEstimator.estimateScaffoldRentalQuantities(ScaffoldRentalConfig())
        assertTrue(scaffQty.scaffoldSetDays > 0.0)
        assertTrue(scaffQty.acrowPropDays > 0.0)

        val landQty = MaterialQuantityEstimator.estimateLandscapingQuantities(LandscapingConfig())
        assertTrue(landQty.turfOrderSqM > landQty.lawnAreaSqM)
        assertTrue(landQty.gardenEdgingMeters > 0.0)
    }

    @Test
    fun architectureSiteEngineeringAndSurveyGeotechEstimatorsProduceAccurateTakeOffs() {
        val archQty = MaterialQuantityEstimator.estimateArchitectureQuantities(
            ArchitectureConfig(
                scope = ArchitectureScope.FULL_ARCHITECTURAL_AND_WORKING_DRAWINGS,
                floorAreaSqM = 280.0,
                storeysCount = 2,
                threeDRendersCount = 5,
                includeApprovalStampAndMepCoord = true,
                includeSiteSupervisionVisits = true,
                supervisionVisitsCount = 6
            )
        )
        assertEquals(280.0, archQty.grossFloorAreaSqM, 0.01)
        assertTrue(archQty.drawingSheetsCount >= 16)
        assertEquals(2, archQty.workingDrawingSets)
        assertEquals(5, archQty.threeDRenderViews)
        assertEquals(1, archQty.approvalSetsCount)
        assertEquals(6, archQty.supervisionVisitsCount)

        val engQty = MaterialQuantityEstimator.estimateSiteEngineeringQuantities(
            SiteEngineeringConfig(
                scope = SiteEngineeringScope.FULL_SITE_DEVELOPMENT_SUPERVISION,
                floorAreaSqM = 300.0,
                supervisionWeeks = 10,
                scheduledInspectionsCount = 14,
                concreteCubeTestBatches = 4,
                includeMilestoneValuationReports = true,
                includeCorenAsBuiltLog = true
            )
        )
        assertEquals(300.0, engQty.floorAreaSqM, 0.01)
        assertEquals(10, engQty.supervisionWeeks)
        assertEquals(14, engQty.inspectionVisitsCount)
        assertEquals(4, engQty.concreteCubeBatches)
        assertTrue(engQty.valuationReportsCount >= 2)
        assertEquals(1, engQty.qaSignOffPackages)

        val survQty = MaterialQuantityEstimator.estimateSurveyGeotechQuantities(
            SurveyGeotechConfig(
                scope = SurveyGeotechScope.COMBINED_PERIMETER_SURVEY_AND_SOIL_TEST,
                plotCountOrHalfPlots = 3,
                cptOrBoringPointsCount = 4,
                includeConcreteBeacons = true,
                includeRedCopyCharting = true
            )
        )
        assertEquals(3, survQty.plotUnitsCount)
        assertEquals(8, survQty.concreteBeaconsCount)
        assertEquals(4, survQty.cptSoilTestPoints)
        assertEquals(1, survQty.redCopyPlanSets)
        assertEquals(1, survQty.geotechReportsCount)
    }
}



