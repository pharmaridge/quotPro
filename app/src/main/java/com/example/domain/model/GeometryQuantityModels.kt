// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.domain.model

/**
 * Pure geometric & physical material quantity output for Blockwork & Masonry estimation.
 * Decoupled from currency pricing so engineering quantities can be reused across UI, PDFs, and tests.
 */
data class BlockworkQuantityResult(
    val totalWallRunMeters: Double,
    val foundationDepthMeters: Double,
    val trenchWidthMeters: Double = 0.675,
    val trenchCenterLineMeters: Double = 0.0,
    val trenchExcavationAreaSqM: Double = 0.0,
    val superstructureHeightMeters: Double,
    val foundationWallAreaSqM: Double,
    val grossSuperstructureAreaSqM: Double,
    val netSuperstructureAreaSqM: Double,
    val foundationBlocks: Int,
    val superstructureBlocks: Int,
    val netBlocksRequired: Int,
    val foundationPlusDamagesBlocks: Int = 0,
    val foundationMinusDamagesBlocks: Int = 0,
    val superstructurePlusDamagesBlocks: Int = 0,
    val superstructureMinusDamagesBlocks: Int = 0,
    val plusDamagesBlocks: Int,
    val minusDamagesBlocks: Int,
    val grossRecommendedPurchaseBlocks: Int,
    val netUsableAfterDamagesBlocks: Int,
    val footingCementBags: Double = 0.0,
    val footingSandTonnes: Double = 0.0,
    val footingGraniteTonnes: Double = 0.0,
    val foundationMortarCementBags: Double = 0.0,
    val foundationMortarSandTonnes: Double = 0.0,
    val superstructureMortarCementBags: Double = 0.0,
    val superstructureMortarSandTonnes: Double = 0.0,
    val lintelCementBags: Double = 0.0,
    val lintelSandTonnes: Double = 0.0,
    val lintelGraniteTonnes: Double = 0.0,
    val cementBags50Kg: Double,
    val sharpSandTonnes: Double,
    val graniteTonnes: Double,
    val rebarY12Lengths12m: Double,
    val rebarY8Lengths12m: Double = 0.0,
    val bindingWireRolls: Double,
    val formworkPlanksCount: Double = 0.0,
    val plasterAreaSqM: Double = 0.0,
    val plasterCementBags50Kg: Double = 0.0,
    val plasterSandTonnes: Double = 0.0,
    val columnCementBags: Double = 0.0,
    val columnSandTonnes: Double = 0.0,
    val columnGraniteTonnes: Double = 0.0,
    val columnRebarY12Lengths12m: Double = 0.0,
    val columnRebarY8Lengths12m: Double = 0.0,
    val columnBindingWireRolls: Double = 0.0,
    val columnFormworkPlanksCount: Double = 0.0,
    val upperCoursesBlocks: Int = 0,
    val upperCoursesPlusDamagesBlocks: Int = 0,
    val upperCoursesMinusDamagesBlocks: Int = 0,
    val upperCoursesMortarCementBags: Double = 0.0,
    val upperCoursesMortarSandTonnes: Double = 0.0,
    val damageSummary: BlockDamageSummary
)

/**
 * Pure geometric & physical material quantity output for Roofing Woodwork & Sheet estimation.
 */
data class RoofingWoodQuantityResult(
    val buildingWidthMeters: Double,
    val buildingLengthMeters: Double,
    val eavesOverhangMeters: Double,
    val effectiveWidthMeters: Double,
    val effectiveLengthMeters: Double,
    val planAreaSqM: Double,
    val perimeterMeters: Double,
    val standardTimberLengthMeters: Double,
    val slopeFactor: Double,
    val kingpostHeightMeters: Double,
    val trussCount: Int,
    val wallPlate3x4Lengths: Double,
    val ceilingNoggin2x2Lengths: Double,
    val fascia1x12Lengths: Double,
    val rafterAndTieBeam2x6Lengths: Double,
    val kingpostAndStrut2x4Lengths: Double,
    val purlin2x3Lengths: Double,
    val roofSlopeAreaSqM: Double,
    val ridgeAndValleyMeters: Double,
    val nailBags: Double,
    val preservativeTins4L: Double,
    val formworkContactAreaSqM: Double = 0.0,
    val formworkHardwood1x12Planks: Double = 0.0,
    val formworkMarineBoards18mm: Double = 0.0,
    val formworkWaler2x4Lengths: Double = 0.0,
    val formworkBambooProps: Double = 0.0,
    val formworkNailBags: Double = 0.0,
    val formworkReleaseOilTins4L: Double = 0.0,
    val steelTrussCChannel6mLengths: Double = 0.0,
    val steelBatten6mLengths: Double = 0.0,
    val steelTekScrewPackets: Double = 0.0
)

/**
 * Physical quantity output for Nigerian Iron Bending & Rebar Fabrication estimation.
 */
data class IronBendingQuantityResult(
    val footingPrimaryBars12m: Double,
    val footingStirrupBars12m: Double,
    val columnMainBars12m: Double,
    val columnStirrupBars12m: Double,
    val lintelBeamMainBars12m: Double,
    val lintelBeamStirrupBars12m: Double,
    val slabAndStairBars12m: Double,
    val totalPrimaryBars12m: Double,
    val totalStirrupBars12m: Double,
    val totalCombinedBars12m: Double,
    val totalSteelWeightKg: Double,
    val bindingWireRolls: Double,
    val spacerCoverPacks: Double,
    val cuttingDiscPacks: Double
)

/**
 * Pure geometric & physical material quantity output for Aluminum Window/Door Frame estimation.
 */
data class AluminumFrameQuantityResult(
    val totalUnits: Int,
    val totalPerimeterMeters: Double,
    val netGlassAreaSqM: Double,
    val glassAreaWithAllowanceSqM: Double,
    val standardProfileLengthMeters: Double,
    val outerFrameLengths: Double,
    val sashAndInterlockLengths: Double,
    val mosquitoNetFrameLengths: Double,
    val mosquitoMeshAreaSqM: Double,
    val hardwareSets: Double,
    val gasketAndSiliconeSets: Double
)

/**
 * Pure geometric & physical material quantity output for Welding & Metal Works estimation.
 */
data class WeldingQuantityResult(
    val totalUnits: Int,
    val totalPerimeterMeters: Double,
    val totalAreaSqM: Double,
    val frameLengths: Double,
    val infillBarLengths: Double,
    val sheetPanelsCount: Double,
    val electrodePackets: Double,
    val discSets: Double,
    val paintTins: Double
)

/**
 * Physical quantity output for Nigerian Electrical Installation estimation.
 */
data class ElectricalQuantityResult(
    val totalPointsCount: Int,
    val lightingPoints: Int,
    val socketPoints13A: Int,
    val heavyPoints15A: Int,
    val conduitPipes20mm: Double,
    val conduitPipes25mm: Double,
    val knockoutBoxesAndTees: Double,
    val cableCoils1_5mm: Double,
    val cableCoils2_5mm: Double,
    val cableCoils4mm: Double,
    val switchAndSocketAccessories: Int,
    val lightFittingsCount: Int,
    val distributionBoardUnits: Double,
    val changeoverAndEarthingSets: Double
)

/**
 * Physical quantity output for Nigerian Plumbing & Waterworks estimation.
 */
data class PlumbingQuantityResult(
    val bathroomsCount: Int,
    val kitchensCount: Int,
    val storeysCount: Int,
    val totalWetPoints: Int,
    val pprSupplyPipes20_25mm: Double,
    val pprRiserPipes32mm: Double,
    val pvcWasteSoilPipes: Double,
    val brassValvesAndFittingsSets: Double,
    val wcAndBasinSets: Double,
    val waterHeatersCount: Double,
    val overheadTankUnits: Double,
    val boosterPumpSets: Double,
    val inspectionChamberSets: Double
)

/**
 * Physical quantity output for Nigerian Solar & Inverter System estimation.
 */
data class SolarQuantityResult(
    val panelCount: Int,
    val totalSolarWatts: Int,
    val batteryCount: Int,
    val inverterUnits: Int,
    val aluminumRailSets: Double,
    val pvTwinCable6mmMeters: Double,
    val batteryCable25mmMeters: Double,
    val protectionAndEarthingSets: Double,
    val batteryRackUnits: Double
)

/**
 * Physical quantity output for Nigerian Tiling & Floor Screeding estimation.
 */
data class TilingQuantityResult(
    val floorAreaSqM: Double,
    val skirtingOrWallAreaSqM: Double,
    val netTileAreaSqM: Double,
    val grossTileAreaSqM: Double,
    val floorCartons: Double,
    val wallOrSkirtingCartons: Double,
    val totalCartons: Double,
    val cementBags50Kg: Double,
    val sharpSandTonnes: Double,
    val tileAdhesiveBags20Kg: Double,
    val whiteCementPacks5Kg: Double,
    val spacerAndTrimSets: Double
)

/**
 * Physical quantity output for Nigerian P.O.P. & Suspended Ceiling estimation.
 */
data class PopQuantityResult(
    val ceilingAreaSqM: Double,
    val effectiveDesignAreaSqM: Double,
    val wallSkimAreaSqM: Double,
    val perimeterMeters: Double,
    val popCastingBags40Kg: Double,
    val filasseFiberKg: Double,
    val gypsumBoards4x8: Double,
    val metalChannelLengths: Double,
    val screwAndTapeSets: Double,
    val primerAndFinishingSets: Double
)

/**
 * Physical quantity output for Nigerian Painting, Wall Screeding & Coatings estimation.
 */
data class PaintingQuantityResult(
    val wallAreaSqM: Double,
    val grossPaintAreaSqM: Double,
    val screedPuttyBags20Kg: Double,
    val primerBuckets20L: Double,
    val finishPaintBuckets20L: Double,
    val glossDoorPaintTins4L: Double,
    val rollerBrushAndMaskingSets: Double
)

/**
 * Physical quantity output for Nigerian Interlocking Pavers & Compound Kerbs estimation.
 */
data class InterlockQuantityResult(
    val pavedAreaSqM: Double,
    val paverOrderSqM: Double,
    val estimatedStonesCount: Int,
    val stoneDustTonnes: Double,
    val hardcoreGraniteTonnes: Double,
    val cementBags50Kg: Double,
    val precastKerbs1mCount: Double
)

/**
 * Physical quantity output for Nigerian Air Conditioning & Split Cooling estimation.
 */
data class HvacAcQuantityResult(
    val unitsCount: Int,
    val totalCopperPipeMeters: Double,
    val drainPipeLengths: Double,
    val outdoorBracketSets: Double,
    val isolatorAndAvsUnits: Double,
    val gasAndSundrySets: Double
)

/**
 * Physical quantity output for Nigerian CCTV, Electric Fence & Gate Security estimation.
 */
data class SecurityCctvQuantityResult(
    val cameraCount: Int,
    val cableRollsOrMeters: Double,
    val powerBoxAndBalunSets: Double,
    val fencePolesCount: Double,
    val fenceHtWireRolls: Double,
    val fenceEnergizerSets: Double,
    val gateMotorUnits: Double
)

/**
 * Interactive Nigerian Solar Appliance Load Sizing Assistant output.
 * Sizes inverter capacity (0.8 PF + 25% surge), battery bank (80% DoD LiFePO4 vs 50% Tubular),
 * and PV panel count (4.5 peak sun hours @ 0.80 system efficiency).
 */
data class SolarLoadEstimate(
    val totalRunningWatts: Int,
    val requiredKvaWithSurge: Double,
    val suggestedCapacity: SolarInverterCapacity,
    val suggestedBatteryCount: Int,
    val suggestedPanelCount: Int,
    val backupEnergyKwhNeeded: Double
)

/**
 * Physical quantity output for Nigerian Excavation, Foundation & Concrete Casting estimation.
 */
data class ExcavationConcreteQuantityResult(
    val clearingAreaSqM: Double,
    val trenchCenterLineMeters: Double,
    val excavationVolumeCuM: Double,
    val footingConcreteCuM: Double,
    val slabConcreteCuM: Double,
    val cementBags50Kg: Double,
    val sharpSandTonnes: Double,
    val graniteTonnes: Double,
    val hardcoreGraniteTonnes: Double,
    val dpmNylonRolls: Double,
    val plantHireDays: Int
)

/**
 * Physical quantity output for Nigerian Plastering & Wall Rendering estimation.
 */
data class PlasteringQuantityResult(
    val grossWallAreaSqM: Double,
    val netPlasterAreaSqM: Double,
    val cementBags50Kg: Double,
    val smoothPlasterSandTonnes: Double,
    val sharpSandTonnes: Double,
    val cornerBeads3mCount: Double,
    val waterproofKegs5L: Double,
    val tyroleanBags: Double
)

/**
 * Physical quantity output for Nigerian Furniture & Kitchen Cabinetry (Joinery) estimation.
 */
data class CabinetryJoineryQuantityResult(
    val unitCount: Int,
    val linearRunMeters: Double,
    val boardSheets4x8: Double,
    val doorSlabsCount: Int,
    val edgeTapeRolls: Double,
    val softCloseHardwareSets: Double,
    val quartzCountertopMeters: Double
)

/**
 * Physical quantity output for Nigerian Glass & Shower Cubicles / Frameless Works estimation.
 */
data class GlassCubiclesQuantityResult(
    val netGlassAreaSqM: Double,
    val orderGlassAreaSqM: Double,
    val spigotOrPatchUnits: Double,
    val uChannelLengths3m: Double,
    val handrailLengths3m: Double,
    val showerHingeSets: Double,
    val siliconeAndSealSets: Double
)

/**
 * Physical quantity output for Nigerian Smart Home & Access Control estimation.
 */
data class SmartAccessQuantityResult(
    val fencePolesCount: Double,
    val fenceHtWireRolls: Double,
    val fenceEnergizerSets: Double,
    val gateMotorUnits: Int,
    val smartLockUnits: Int,
    val smartSwitchUnits: Int,
    val videoIntercomUnits: Int,
    val surgeAndHubSets: Double,
    val totalDevicePoints: Int
)

/**
 * Physical quantity output for Nigerian Borehole Drilling & Water Treatment estimation.
 */
data class BoreholeWaterQuantityResult(
    val drillingDepthMeters: Double,
    val pvcCasingLengths3m: Double,
    val gravelPackLots: Double,
    val submersiblePumpUnits: Double,
    val tankStanchionLots: Double,
    val overheadTankUnits: Double,
    val treatmentPlantKits: Double
)

/**
 * Physical quantity output for Nigerian Scaffolding & Equipment Rental estimation.
 */
data class ScaffoldRentalQuantityResult(
    val rentalDays: Int,
    val scaffoldSetDays: Double,
    val catwalkPlankDays: Double,
    val acrowPropDays: Double,
    val mixerHireDays: Double,
    val vibratorHireDays: Double,
    val riggingSets: Int
)

/**
 * Physical quantity output for Nigerian Landscaping & Horticulture estimation.
 */
data class LandscapingQuantityResult(
    val lawnAreaSqM: Double,
    val topsoilLots: Double,
    val turfOrderSqM: Double,
    val palmsAndShrubsCount: Int,
    val bollardLightsCount: Int,
    val sprinklerZonesCount: Int,
    val gardenEdgingMeters: Double
)

/**
 * Physical deliverable & visit output for Architecture & Building Design estimation.
 */
data class ArchitectureQuantityResult(
    val grossFloorAreaSqM: Double,
    val drawingSheetsCount: Int,
    val workingDrawingSets: Int,
    val threeDRenderViews: Int,
    val approvalSetsCount: Int,
    val supervisionVisitsCount: Int
)

/**
 * Physical deliverable & QA output for Site Engineer & Development Supervision estimation.
 */
data class SiteEngineeringQuantityResult(
    val floorAreaSqM: Double,
    val supervisionWeeks: Int,
    val inspectionVisitsCount: Int,
    val concreteCubeBatches: Int,
    val valuationReportsCount: Int,
    val qaSignOffPackages: Int
)

/**
 * Physical deliverable output for Land Surveying & Geotechnical Soil Testing estimation.
 */
data class SurveyGeotechQuantityResult(
    val plotUnitsCount: Int,
    val concreteBeaconsCount: Int,
    val cptSoilTestPoints: Int,
    val redCopyPlanSets: Int,
    val geotechReportsCount: Int
)



