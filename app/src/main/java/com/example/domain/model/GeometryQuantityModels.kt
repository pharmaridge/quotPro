package com.example.domain.model

/**
 * Pure geometric & physical material quantity output for Blockwork & Masonry estimation.
 * Decoupled from currency pricing so engineering quantities can be reused across UI, PDFs, and tests.
 */
data class BlockworkQuantityResult(
    val totalWallRunMeters: Double,
    val foundationDepthMeters: Double,
    val superstructureHeightMeters: Double,
    val foundationWallAreaSqM: Double,
    val grossSuperstructureAreaSqM: Double,
    val netSuperstructureAreaSqM: Double,
    val foundationBlocks: Int,
    val superstructureBlocks: Int,
    val netBlocksRequired: Int,
    val plusDamagesBlocks: Int,
    val minusDamagesBlocks: Int,
    val grossRecommendedPurchaseBlocks: Int,
    val netUsableAfterDamagesBlocks: Int,
    val cementBags50Kg: Double,
    val sharpSandTonnes: Double,
    val graniteTonnes: Double,
    val rebarY12Lengths12m: Double,
    val bindingWireRolls: Double,
    val plasterCementBags50Kg: Double = 0.0,
    val plasterSandTonnes: Double = 0.0,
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
    val preservativeTins4L: Double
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
