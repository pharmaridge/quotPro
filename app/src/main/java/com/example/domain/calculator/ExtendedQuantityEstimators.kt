// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.domain.calculator

import com.example.domain.model.*
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Dedicated Nigerian physical BOQ estimators for the 8 extended construction, finishing & specialist verticals.
 * Delegated by [MaterialQuantityEstimator] so each vertical remains cleanly testable and modular.
 */
internal object ExtendedQuantityEstimators {

    fun estimateExcavationConcrete(config: ExcavationConcreteConfig): ExcavationConcreteQuantityResult {
        val phases = config.customPhases
        val isCustom = phases.isNotEmpty()
        val hasClear = if (isCustom) ExcavationPhase.SITE_CLEARING_SETTING_OUT in phases else config.scope != ExcavationScope.DECKING_SLAB_CASTING
        val hasTrench = if (isCustom) ExcavationPhase.TRENCH_EXCAVATION in phases else config.scope != ExcavationScope.DECKING_SLAB_CASTING
        val hasFooting = if (isCustom) ExcavationPhase.BLINDING_FOOTING_CAST in phases else config.scope != ExcavationScope.DECKING_SLAB_CASTING
        val hasSlab = if (isCustom) ExcavationPhase.OVERSITE_SLAB_DECKING in phases else config.scope != ExcavationScope.TRENCH_AND_FOOTING_ONLY

        val clearSqM = if (hasClear) config.siteClearingAreaSqM.coerceAtLeast(20.0) else 0.0
        val trenchRun = if (hasTrench || hasFooting) config.trenchCenterLineMeters.coerceAtLeast(10.0) else 0.0
        val trenchW = config.trenchWidthMeters.coerceIn(0.45, 1.50)
        val trenchD = config.trenchDepthMeters.coerceIn(0.45, 2.50)
        val excavVol = if (hasTrench) ((trenchRun * trenchW * trenchD) * 10.0).roundToInt() / 10.0 else 0.0

        val wasteMult = 1.0 + (config.wastagePercent.coerceIn(3.0, 20.0) / 100.0)
        val footingVol = if (hasFooting) {
            ((trenchRun * trenchW * 0.20 * wasteMult) * 10.0).roundToInt() / 10.0
        } else 0.0

        val slabArea = config.slabAreaSqM.coerceAtLeast(15.0)
        val slabThickM = (config.slabThicknessMm.coerceIn(75.0, 300.0) / 1000.0)
        val slabVol = if (hasSlab) {
            ((slabArea * slabThickM * wasteMult) * 10.0).roundToInt() / 10.0
        } else 0.0

        // Blinding/footing typically uses 1:3:6 while oversite/decking uses selected mix
        val footingCement = if (footingVol > 0.0) ceil(footingVol * ExcavationConcreteMix.C15_1_3_6.cementPerCumBags) else 0.0
        val slabCement = if (slabVol > 0.0) ceil(slabVol * config.concreteMix.cementPerCumBags) else 0.0
        val totalCement = footingCement + slabCement

        val totalSand = ((footingVol * ExcavationConcreteMix.C15_1_3_6.sandRatioFactor * 1.55) +
            (slabVol * config.concreteMix.sandRatioFactor * 1.55)).let { if (it > 0.0) ceil(it).coerceAtLeast(1.0) else 0.0 }
        val totalGranite = ((footingVol * ExcavationConcreteMix.C15_1_3_6.graniteRatioFactor * 1.45) +
            (slabVol * config.concreteMix.graniteRatioFactor * 1.45)).let { if (it > 0.0) ceil(it).coerceAtLeast(1.0) else 0.0 }

        val hardcoreTonnes = if (hasSlab && config.scope != ExcavationScope.DECKING_SLAB_CASTING && config.includeHardcoreAndDpm) {
            ceil((slabArea * 0.15) * 1.45).coerceAtLeast(2.0)
        } else 0.0
        val dpmRolls = if (hasSlab && config.scope != ExcavationScope.DECKING_SLAB_CASTING && config.includeHardcoreAndDpm) {
            ceil(slabArea / 85.0).coerceAtLeast(1.0)
        } else 0.0
        val plantDays = if ((hasFooting || hasSlab) && config.includeMixerAndVibratorHire) {
            ceil((footingVol + slabVol) / 12.0).toInt().coerceIn(1, 10)
        } else 0

        return ExcavationConcreteQuantityResult(
            clearingAreaSqM = clearSqM,
            trenchCenterLineMeters = if (hasTrench) trenchRun else 0.0,
            excavationVolumeCuM = excavVol,
            footingConcreteCuM = footingVol,
            slabConcreteCuM = slabVol,
            cementBags50Kg = totalCement,
            sharpSandTonnes = totalSand,
            graniteTonnes = totalGranite,
            hardcoreGraniteTonnes = hardcoreTonnes,
            dpmNylonRolls = dpmRolls,
            plantHireDays = plantDays
        )
    }

    fun estimatePlastering(config: PlasteringConfig): PlasteringQuantityResult {
        val valid = config.entries.filter { it.widthMeters > 0 && it.heightMeters > 0 && it.quantity > 0 }
        val baseGross = valid.sumOf { it.areaSqMeters }.coerceAtLeast(10.0)
        val faceFactor = if (config.scope == PlasteringScope.INTERNAL_AND_EXTERNAL) 2.0 else 1.0
        val grossArea = ((baseGross * faceFactor) * 10.0).roundToInt() / 10.0
        val deductRatio = 1.0 - (config.deductOpeningsPercent.coerceIn(0.0, 35.0) / 100.0)
        val netArea = ((grossArea * deductRatio) * 10.0).roundToInt() / 10.0

        val wasteMult = 1.0 + (config.wastagePercent.coerceIn(3.0, 20.0) / 100.0)
        val mortarVolCuM = netArea * config.thickness.thicknessMeters * wasteMult
        val cementBags = ceil(mortarVolCuM * config.mixGrade.bagsPerCubMeter).coerceAtLeast(2.0)
        val plasterSand = ceil(mortarVolCuM * 1.45 * 0.70).coerceAtLeast(1.0)
        val sharpSand = ceil(mortarVolCuM * 1.45 * 0.35).coerceAtLeast(1.0)

        val cornerBeads = if (config.includeCornerBeadsAndMesh) ceil(netArea / 14.0).coerceAtLeast(4.0) else 0.0
        val waterproofKegs = if (config.includeWaterproofAdditive) ceil(cementBags / 8.0).coerceAtLeast(1.0) else 0.0
        val tyroleanBags = if (config.scope == PlasteringScope.EXTERNAL_TYROLEAN_FACADE) {
            ceil(netArea / 9.5).coerceAtLeast(2.0)
        } else 0.0

        return PlasteringQuantityResult(
            grossWallAreaSqM = grossArea,
            netPlasterAreaSqM = netArea,
            cementBags50Kg = cementBags,
            smoothPlasterSandTonnes = plasterSand,
            sharpSandTonnes = sharpSand,
            cornerBeads3mCount = cornerBeads,
            waterproofKegs5L = waterproofKegs,
            tyroleanBags = tyroleanBags
        )
    }

    fun estimateCabinetryJoinery(config: CabinetryJoineryConfig): CabinetryJoineryQuantityResult {
        val units = config.unitCount.coerceAtLeast(1)
        val runM = config.linearRunMeters.coerceAtLeast(1.2)
        val doors = config.doorLeafCount.coerceAtLeast(1)
        val wasteMult = 1.0 + (config.wastagePercent.coerceIn(5.0, 20.0) / 100.0)

        val isDoorMode = config.scope == CabinetryScope.PANEL_FLUSH_DOORS ||
            config.boardGrade == CabinetBoardGrade.SOLID_HARDWOOD_DOORS

        val boardSheets = if (isDoorMode) {
            if (config.boardGrade == CabinetBoardGrade.SOLID_HARDWOOD_DOORS) 0.0
            else ceil(doors * 1.25 * wasteMult).coerceAtLeast(2.0)
        } else {
            val sheetsPerMeter = when (config.scope) {
                CabinetryScope.KITCHEN_CABINETS -> 2.15
                CabinetryScope.WARDROBE_UNITS -> 2.65
                CabinetryScope.TV_CONSOLE_VANITY -> 1.35
                CabinetryScope.PANEL_FLUSH_DOORS -> 1.25
            }
            ceil(units * runM * sheetsPerMeter * wasteMult).coerceAtLeast(2.0)
        }

        val doorSlabs = if (isDoorMode && config.boardGrade == CabinetBoardGrade.SOLID_HARDWOOD_DOORS) {
            doors
        } else 0

        val edgeTape = if (boardSheets > 0.0) ceil(boardSheets / 6.0).coerceAtLeast(1.0) else 0.0
        val hardwareSets = if (!config.includeSoftCloseHardware) 0.0 else if (isDoorMode) doors.toDouble() else ceil(units * runM * 1.1).coerceAtLeast(2.0)
        val quartzMeters = if (config.includeQuartzCountertop && config.scope == CabinetryScope.KITCHEN_CABINETS) {
            ((units * runM * 1.05) * 10.0).roundToInt() / 10.0
        } else 0.0

        return CabinetryJoineryQuantityResult(
            unitCount = units,
            linearRunMeters = runM,
            boardSheets4x8 = boardSheets,
            doorSlabsCount = doorSlabs,
            edgeTapeRolls = edgeTape,
            softCloseHardwareSets = hardwareSets,
            quartzCountertopMeters = quartzMeters
        )
    }

    fun estimateGlassCubicles(config: GlassCubiclesConfig): GlassCubiclesQuantityResult {
        val valid = config.entries.filter { it.widthMeters > 0 && it.heightMeters > 0 && it.quantity > 0 }
        val entryArea = valid.sumOf { it.areaSqMeters }
        val balustradeM = config.balustradeLinearMeters.coerceAtLeast(1.0)
        val netArea = when (config.scope) {
            GlassCubiclesScope.STAIR_BALCONY_BALUSTRADE -> ((balustradeM * 1.05) * 10.0).roundToInt() / 10.0
            else -> if (entryArea > 0.0) ((entryArea) * 10.0).roundToInt() / 10.0 else 4.2
        }
        val orderArea = ((netArea * 1.08) * 10.0).roundToInt() / 10.0
        val doorLeaves = config.doorLeafCount.coerceAtLeast(1)

        val spigotsOrPatches = when (config.scope) {
            GlassCubiclesScope.STAIR_BALCONY_BALUSTRADE -> ceil(balustradeM * 2.0).coerceAtLeast(4.0)
            GlassCubiclesScope.SPIDER_GLASS_FACADE -> ceil(netArea * 1.4).coerceAtLeast(6.0)
            GlassCubiclesScope.OFFICE_FRAMELESS_PARTITION -> (doorLeaves * 4.0)
            GlassCubiclesScope.FRAMELESS_SHOWER_CUBICLE -> 0.0
        }
        val uChannels = when (config.scope) {
            GlassCubiclesScope.FRAMELESS_SHOWER_CUBICLE -> ceil((netArea * 1.4) / 3.0).coerceAtLeast(2.0)
            GlassCubiclesScope.OFFICE_FRAMELESS_PARTITION -> ceil((netArea * 1.2) / 3.0).coerceAtLeast(3.0)
            GlassCubiclesScope.SPIDER_GLASS_FACADE -> ceil((netArea * 0.8) / 3.0).coerceAtLeast(2.0)
            GlassCubiclesScope.STAIR_BALCONY_BALUSTRADE -> 0.0
        }
        val handrails = if (config.includeStainlessHandrail &&
            (config.scope == GlassCubiclesScope.STAIR_BALCONY_BALUSTRADE || config.scope == GlassCubiclesScope.SPIDER_GLASS_FACADE)
        ) {
            ceil(balustradeM / 3.0).coerceAtLeast(1.0)
        } else 0.0
        val showerHinges = if (config.scope == GlassCubiclesScope.FRAMELESS_SHOWER_CUBICLE) doorLeaves.toDouble() else 0.0
        val sealSets = ceil(orderArea / 4.5).coerceAtLeast(1.0)

        return GlassCubiclesQuantityResult(
            netGlassAreaSqM = netArea,
            orderGlassAreaSqM = orderArea,
            spigotOrPatchUnits = spigotsOrPatches,
            uChannelLengths3m = uChannels,
            handrailLengths3m = handrails,
            showerHingeSets = showerHinges,
            siliconeAndSealSets = sealSets
        )
    }

    fun estimateSmartAccess(config: SmartAccessConfig): SmartAccessQuantityResult {
        val includesFence = config.scope == SmartAccessScope.ELECTRIC_FENCE_ONLY ||
            config.scope == SmartAccessScope.FULL_SMART_SECURITY_SUITE
        val includesGate = config.scope == SmartAccessScope.AUTOMATED_GATE_MOTOR ||
            config.scope == SmartAccessScope.FULL_SMART_SECURITY_SUITE
        val includesSmart = config.scope == SmartAccessScope.SMART_SWITCHES_AND_LOCKS ||
            config.scope == SmartAccessScope.FULL_SMART_SECURITY_SUITE

        val perimeterM = if (includesFence) config.fencePerimeterMeters.coerceAtLeast(10.0) else 0.0
        val fencePoles = if (includesFence) ceil(perimeterM / 3.0).coerceAtLeast(6.0) else 0.0
        val fenceRolls = if (includesFence) ceil((perimeterM * 6.0) / 100.0).coerceAtLeast(2.0) else 0.0
        val energizers = if (includesFence) 1.0 else 0.0

        val gateUnits = if (includesGate) config.gateMotorsCount.coerceAtLeast(1) else 0
        val lockUnits = if (includesSmart) config.smartLockCount.coerceAtLeast(0) else 0
        val switchUnits = if (includesSmart) config.smartSwitchCount.coerceAtLeast(0) else 0
        val bellUnits = if (includesGate || includesSmart) config.videoIntercomCount.coerceAtLeast(0) else 0
        val hubSets = if (config.includeSurgeAndEarthProtection) 1.0 else 0.0
        val totalPts = ((if (includesFence) 4 else 0) + gateUnits * 2 + lockUnits + switchUnits + bellUnits).coerceAtLeast(2)

        return SmartAccessQuantityResult(
            fencePolesCount = fencePoles,
            fenceHtWireRolls = fenceRolls,
            fenceEnergizerSets = energizers,
            gateMotorUnits = gateUnits,
            smartLockUnits = lockUnits,
            smartSwitchUnits = switchUnits,
            videoIntercomUnits = bellUnits,
            surgeAndHubSets = hubSets,
            totalDevicePoints = totalPts
        )
    }

    fun estimateBoreholeWater(config: BoreholeWaterConfig): BoreholeWaterQuantityResult {
        val phases = config.customPhases
        val isCustom = phases.isNotEmpty()
        val hasDrill = if (isCustom) BoreholePhase.GEOPHYSICAL_DRILLING_CASING in phases else config.scope != BoreholeScope.WATER_TREATMENT_PLANT_ONLY
        val hasPump = if (isCustom) BoreholePhase.PUMP_RISER_INSTALL in phases else config.scope != BoreholeScope.WATER_TREATMENT_PLANT_ONLY
        val hasPlant = if (isCustom) BoreholePhase.STANCHION_FILTRATION_PLANT in phases else config.scope != BoreholeScope.DRILLING_AND_SUBMERSIBLE_ONLY

        val depthM = if (hasDrill) config.drillingDepthMeters.coerceIn(25.0, 200.0) else 0.0
        val casing3m = if (hasDrill) ceil((depthM * 1.05) / 3.0).coerceAtLeast(8.0) else 0.0
        val gravelLots = if (hasDrill) 1.0 else 0.0
        val pumps = if (hasPump) 1.0 else 0.0
        val stanchionLots = if (hasPlant && config.includeTankStanchionAndTank) 1.0 else 0.0
        val tanks = if (hasPlant && config.includeTankStanchionAndTank) 1.0 else 0.0
        val treatmentKits = if (hasPlant && config.includeWaterTreatmentPlant) 1.0 else 0.0

        return BoreholeWaterQuantityResult(
            drillingDepthMeters = depthM,
            pvcCasingLengths3m = casing3m,
            gravelPackLots = gravelLots,
            submersiblePumpUnits = pumps,
            tankStanchionLots = stanchionLots,
            overheadTankUnits = tanks,
            treatmentPlantKits = treatmentKits
        )
    }

    fun estimateScaffoldRental(config: ScaffoldRentalConfig): ScaffoldRentalQuantityResult {
        val days = config.rentalDays.coerceIn(1, 180)
        val hasScaffolds = config.scope != ScaffoldRentalScope.CONCRETE_PLANT_HIRE
        val hasPlant = config.scope != ScaffoldRentalScope.HFRAME_SCAFFOLD_ONLY

        val sets = if (hasScaffolds) config.scaffoldSetsCount.coerceAtLeast(2) else 0
        val setDays = (sets * days).toDouble()
        val plankDays = if (hasScaffolds && config.includeCatwalkPlanks) (sets * 2 * days).toDouble() else 0.0
        val propDays = if (hasPlant && config.acrowPropsCount > 0) (config.acrowPropsCount * days).toDouble() else 0.0
        val mixerDays = if (hasPlant && config.includeConcreteMixer) days.toDouble() else 0.0
        val vibratorDays = if (hasPlant && config.includePokerVibrator) days.toDouble() else 0.0
        val riggingSets = sets.coerceAtLeast(if (hasPlant) 2 else 1)

        return ScaffoldRentalQuantityResult(
            rentalDays = days,
            scaffoldSetDays = setDays,
            catwalkPlankDays = plankDays,
            acrowPropDays = propDays,
            mixerHireDays = mixerDays,
            vibratorHireDays = vibratorDays,
            riggingSets = riggingSets
        )
    }

    fun estimateLandscaping(config: LandscapingConfig): LandscapingQuantityResult {
        val valid = config.entries.filter { it.widthMeters > 0 && it.heightMeters > 0 && it.quantity > 0 }
        val area = valid.sumOf { it.areaSqMeters }.coerceAtLeast(10.0)
        val includeTurf = config.scope != LandscapingScope.GARDEN_LIGHTING_AND_SPRINKLER
        val includeLights = config.scope != LandscapingScope.CARPET_GRASS_AND_HEDGE

        val turfOrder = if (includeTurf) ((area * 1.08) * 10.0).roundToInt() / 10.0 else 0.0
        val topsoilLots = if (includeTurf && config.includeTopsoilAndManure) ceil(area / 45.0).coerceAtLeast(1.0) else 0.0
        val palms = if (includeTurf) config.ornamentalPalmsCount.coerceAtLeast(0) else 0
        val lights = if (includeLights) config.bollardLightsCount.coerceAtLeast(0) else 0
        val sprinklers = if (includeLights || config.scope == LandscapingScope.FULL_GARDEN_TURF_AND_LIGHTING) {
            config.sprinklerZonesCount.coerceAtLeast(0)
        } else 0
        val edgingM = if (config.includeGardenEdgingKerbs) ceil(kotlin.math.sqrt(area) * 4.0) else 0.0

        return LandscapingQuantityResult(
            lawnAreaSqM = area,
            topsoilLots = topsoilLots,
            turfOrderSqM = turfOrder,
            palmsAndShrubsCount = palms,
            bollardLightsCount = lights,
            sprinklerZonesCount = sprinklers,
            gardenEdgingMeters = edgingM
        )
    }

    fun estimateArchitecture(config: ArchitectureConfig): ArchitectureQuantityResult {
        val phases = config.customPhases
        val isCustom = phases.isNotEmpty()
        val hasConcept = if (isCustom) ArchitecturePhase.CONCEPT_FLOOR_PLAN in phases else true
        val hasWorking = if (isCustom) ArchitecturePhase.WORKING_CONSTRUCTION_DRAWINGS in phases else config.scope != ArchitectureScope.THREED_VISUALIZATION_AND_RENDERS
        val has3dApproval = if (isCustom) ArchitecturePhase.THREED_APPROVAL_SUPERVISION in phases else true

        val area = config.floorAreaSqM.coerceAtLeast(45.0)
        val storeys = config.storeysCount.coerceIn(1, 10)
        val sheets = if (hasWorking) {
            (8 + storeys * 4 + (if (config.includeApprovalStampAndMepCoord) 4 else 0)).coerceAtLeast(6)
        } else if (hasConcept) {
            4
        } else 0
        val workingSets = if (hasWorking && config.scope != ArchitectureScope.THREED_VISUALIZATION_AND_RENDERS) {
            storeys.coerceAtLeast(1)
        } else 0
        val renders = if (has3dApproval &&
            (config.scope == ArchitectureScope.FULL_ARCHITECTURAL_AND_WORKING_DRAWINGS ||
                config.scope == ArchitectureScope.THREED_VISUALIZATION_AND_RENDERS)
        ) {
            config.threeDRendersCount.coerceIn(1, 20)
        } else 0
        val approvalSets = if (has3dApproval &&
            config.includeApprovalStampAndMepCoord &&
            config.scope != ArchitectureScope.THREED_VISUALIZATION_AND_RENDERS
        ) 1 else 0
        val visits = if (has3dApproval &&
            config.includeSiteSupervisionVisits &&
            config.scope != ArchitectureScope.THREED_VISUALIZATION_AND_RENDERS
        ) {
            config.supervisionVisitsCount.coerceIn(1, 30)
        } else 0

        return ArchitectureQuantityResult(
            grossFloorAreaSqM = area,
            drawingSheetsCount = sheets,
            workingDrawingSets = workingSets,
            threeDRenderViews = renders,
            approvalSetsCount = approvalSets,
            supervisionVisitsCount = visits
        )
    }

    fun estimateSiteEngineering(config: SiteEngineeringConfig): SiteEngineeringQuantityResult {
        val phases = config.customPhases
        val isCustom = phases.isNotEmpty()
        val hasSuper = if (isCustom) SiteEngineeringPhase.SUPERSTRUCTURE_AND_CUBE_TESTS in phases else config.scope != SiteEngineeringScope.SETTING_OUT_AND_VALUATION_AUDITS
        val hasMepVal = if (isCustom) SiteEngineeringPhase.MEP_SNAG_AND_VALUATION in phases else config.scope != SiteEngineeringScope.STRUCTURAL_QA_AND_CONCRETE_TESTING

        val area = config.floorAreaSqM.coerceAtLeast(60.0)
        val weeks = config.supervisionWeeks.coerceIn(1, 104)
        val visits = config.scheduledInspectionsCount.coerceIn(2, 150)
        val cubeBatches = if (hasSuper && config.scope != SiteEngineeringScope.SETTING_OUT_AND_VALUATION_AUDITS) {
            config.concreteCubeTestBatches.coerceIn(0, 30)
        } else 0
        val valuations = if (hasMepVal && config.includeMilestoneValuationReports) {
            kotlin.math.max(2, ceil(weeks / 4.0).toInt())
        } else 0
        val qaPackages = if (hasMepVal && config.includeCorenAsBuiltLog) 1 else 0

        return SiteEngineeringQuantityResult(
            floorAreaSqM = area,
            supervisionWeeks = weeks,
            inspectionVisitsCount = visits,
            concreteCubeBatches = cubeBatches,
            valuationReportsCount = valuations,
            qaSignOffPackages = qaPackages
        )
    }

    fun estimateSurveyGeotech(config: SurveyGeotechConfig): SurveyGeotechQuantityResult {
        val phases = config.customPhases
        val isCustom = phases.isNotEmpty()
        val hasField = if (isCustom) SurveyGeotechPhase.FIELD_SURVEY_AND_BEACONS in phases else config.scope != SurveyGeotechScope.GEOTECHNICAL_CPT_SOIL_TEST_ONLY
        val hasSoil = if (isCustom) SurveyGeotechPhase.SOIL_CPT_OR_BORING in phases else config.scope != SurveyGeotechScope.BOUNDARY_AND_TOPO_SURVEY_ONLY
        val hasReport = if (isCustom) SurveyGeotechPhase.CHARTING_AND_GEOTECH_REPORT in phases else true

        val plots = config.plotCountOrHalfPlots.coerceIn(1, 50)
        val beacons = if (hasField && config.includeConcreteBeacons) {
            (4 + ((plots - 1) * 2)).coerceAtLeast(4)
        } else 0
        val cptPts = if (hasSoil) config.cptOrBoringPointsCount.coerceIn(1, 20) else 0
        val redCopies = if (hasReport && config.includeRedCopyCharting && config.scope != SurveyGeotechScope.GEOTECHNICAL_CPT_SOIL_TEST_ONLY) 1 else 0
        val geoReports = if (hasReport && config.scope != SurveyGeotechScope.BOUNDARY_AND_TOPO_SURVEY_ONLY) 1 else 0

        return SurveyGeotechQuantityResult(
            plotUnitsCount = plots,
            concreteBeaconsCount = beacons,
            cptSoilTestPoints = cptPts,
            redCopyPlanSets = redCopies,
            geotechReportsCount = geoReports
        )
    }
}
