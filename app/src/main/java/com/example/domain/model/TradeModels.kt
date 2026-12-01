package com.example.domain.model

import java.util.UUID

enum class DimensionUnit(val label: String, val shortLabel: String, val metersFactor: Double) {
    MM("Millimeters", "mm", 0.001),
    CM("Centimeters", "cm", 0.01),
    M("Meters", "m", 1.0),
    FT("Feet", "ft", 0.3048),
    IN("Inches", "in", 0.0254);

    fun toMeters(value: Double): Double = value * metersFactor
    fun fromMeters(meters: Double): Double = meters / metersFactor
}

data class DimensionEntry(
    val id: String = UUID.randomUUID().toString(),
    val label: String = "Opening 1",
    val width: Double = 1200.0,
    val widthUnit: DimensionUnit = DimensionUnit.MM,
    val height: Double = 1200.0,
    val heightUnit: DimensionUnit = DimensionUnit.MM,
    val quantity: Int = 1
) {
    val widthMeters: Double get() = widthUnit.toMeters(width).coerceAtLeast(0.0)
    val heightMeters: Double get() = heightUnit.toMeters(height).coerceAtLeast(0.0)
    val areaSqMeters: Double get() = widthMeters * heightMeters * quantity.coerceAtLeast(1)
}

enum class TradeType(
    val title: String,
    val shortTitle: String,
    val subtitle: String,
    val defaultWorkers: Int
) {
    ALUMINUM(
        title = "Aluminum Fabrication",
        shortTitle = "Aluminum",
        subtitle = "Windows, sliding doors, casements & partitions",
        defaultWorkers = 2
    ),
    WELDING(
        title = "Welding & Metal Works",
        shortTitle = "Welding",
        subtitle = "Gates, burglary proofs, railings & steel doors",
        defaultWorkers = 2
    ),
    BLOCKWORK(
        title = "Blockwork & Masonry",
        shortTitle = "Blockwork",
        subtitle = "Foundation, superstructure, +/- damages & labor",
        defaultWorkers = 4
    ),
    ROOFING_WOOD(
        title = "Woodwork & Roofing",
        shortTitle = "Roof & Wood",
        subtitle = "Timber trusses, purlins, noggins & roofing sheets",
        defaultWorkers = 4
    )
}

// --- Aluminum Config ---
enum class AluminumApproach(val label: String, val summary: String) {
    FULL_SUPPLY_AND_INSTALL(
        "Full Supply, Cut & Install (Full Bars)",
        "Calculates 6.4m/5.8m full aluminum lengths with cut wastage, glass sheets, hardware & installation."
    ),
    PRE_CUT_BY_AREA_SQM(
        "Area-Packaged Quote (Per m² Glazed)",
        "Commercial per-m² fabrication rate using net glazed surface area, hardware sets & sealing."
    ),
    LABOR_AND_ACCESSORIES_ONLY(
        "Workmanship & Accessories Only",
        "Client supplies aluminum profiles & glass; quotes rollers, locks, gaskets, net mesh & fabrication labor."
    )
}

enum class AluminumWorkSubtype(val label: String, val trackMultiplier: Double) {
    SLIDING_WINDOW_2_TRACK("Sliding Window (2-Track)", 2.0),
    SLIDING_WINDOW_3_TRACK("Sliding Window (3-Track + Net)", 2.6),
    CASEMENT_WINDOW("Casement Window", 2.2),
    PROJECTED_WINDOW("Projected / Top-Hung Window", 1.9),
    HINGED_SWING_DOOR("Hinged Aluminum Door", 2.4),
    SLIDING_PATIO_DOOR("Sliding Patio Door", 2.5),
    OFFICE_PARTITION("Glass Office Partition", 1.6)
}

enum class AluminumGauge(val label: String, val priceMultiplier: Double) {
    STANDARD_1_0("Standard 1.0mm Profile", 1.0),
    HEAVY_1_2("Heavy Duty 1.2mm (Tower/Nigalex)", 1.25),
    ULTRA_1_5("Architectural 1.5mm Profile", 1.5)
}

enum class GlassOption(val label: String, val rateKey: String) {
    CLEAR_5MM("Clear Glass 5mm", "alum_glass_clear_sqm"),
    TINTED_5MM("Tinted Glass 5mm (Green/Blue/Bronze)", "alum_glass_tinted_sqm"),
    REFLECTIVE_6MM("Reflective Stopsol 6mm", "alum_glass_reflective_sqm"),
    FROSTED_5MM("Frosted / Obscure 5mm", "alum_glass_tinted_sqm")
}

data class AluminumConfig(
    val approach: AluminumApproach = AluminumApproach.FULL_SUPPLY_AND_INSTALL,
    val subtype: AluminumWorkSubtype = AluminumWorkSubtype.SLIDING_WINDOW_2_TRACK,
    val gauge: AluminumGauge = AluminumGauge.HEAVY_1_2,
    val glassOption: GlassOption = GlassOption.TINTED_5MM,
    val profileFinish: String = "Powder-Coated Black",
    val includeMosquitoNet: Boolean = true,
    val standardLengthMeters: Double = 6.4, // Standard 21ft Nigerian aluminum length (or 5.8m)
    val wastagePercent: Double = 8.0,
    val entries: List<DimensionEntry> = listOf(
        DimensionEntry(label = "Living Room Window", width = 1800.0, widthUnit = DimensionUnit.MM, height = 1200.0, heightUnit = DimensionUnit.MM, quantity = 2),
        DimensionEntry(label = "Bedroom Window", width = 1200.0, widthUnit = DimensionUnit.MM, height = 1200.0, heightUnit = DimensionUnit.MM, quantity = 3)
    )
)

// --- Welding Config ---
enum class WeldingApproach(val label: String, val summary: String) {
    HEAVY_CUSTOM_FULL_CLAD(
        "Full Fabrication + Steel Sheet Cladding",
        "Primary frame pipes, infill bars, 1.5mm mild steel panels (gates/doors), welding consumables & finishing."
    ),
    OPEN_GRILLE_LIGHTWEIGHT(
        "Open Grille / Hollow Bar (No Steel Sheet)",
        "Lightweight ventilated bar layout omitting mild steel plate cladding; reduces consumables & fabrication cost."
    ),
    REPAIR_REHAB_REWORK(
        "Site Repair, Re-Welding & Repainting",
        "Refurbishes existing metalwork using 35% patch steel, new hinges/locks, grinding discs & anti-rust spray."
    )
}

enum class WeldingWorkSubtype(val label: String, val includesSheetPanel: Boolean) {
    DOUBLE_SWING_GATE("Double Swing Driveway Gate", true),
    SLIDING_GATE("Automated/Manual Sliding Gate", true),
    WINDOW_BURGLARY("Window Burglary Proof", false),
    STAIRCASE_RAILING("Staircase / Balcony Railing", false),
    STEEL_SECURITY_DOOR("Steel Security Door", true),
    CARPORT_CANOPY("Steel Carport Frame", false)
}

enum class SteelSectionType(val label: String, val rateKey: String) {
    SQUARE_PIPE_25("25×25mm Square Pipe (1.5mm)", "weld_pipe_25_6m"),
    SQUARE_PIPE_40("40×40mm Square Pipe (2.0mm)", "weld_pipe_40_6m"),
    SQUARE_PIPE_50("50×50mm Heavy Gate Pipe (2.0mm)", "weld_pipe_50_6m"),
    ANGLE_IRON_40("40×40mm Angle Iron", "weld_angle_40_6m")
}

data class WeldingConfig(
    val approach: WeldingApproach = WeldingApproach.HEAVY_CUSTOM_FULL_CLAD,
    val subtype: WeldingWorkSubtype = WeldingWorkSubtype.DOUBLE_SWING_GATE,
    val steelSection: SteelSectionType = SteelSectionType.SQUARE_PIPE_50,
    val barSpacingMm: Double = 125.0,
    val designStyle: String = "Modern Geometric + Anti-Rust",
    val includeAntiRustAndPaint: Boolean = true,
    val standardLengthMeters: Double = 6.0, // Standard 20ft steel length
    val wastagePercent: Double = 8.0,
    val entries: List<DimensionEntry> = listOf(
        DimensionEntry(label = "Main Driveway Gate", width = 12.0, widthUnit = DimensionUnit.FT, height = 7.0, heightUnit = DimensionUnit.FT, quantity = 1)
    )
)

// --- Blockwork & Masonry Config ---
enum class BlockworkApproach(val label: String, val summary: String) {
    STANDARD_MORTAR_WITH_REBAR(
        "Structural Blockwork + Footing & Lintel Concrete",
        "Full masonry blocks (+/- damages), mortar, strip footing/lintel concrete, and Y12 reinforcement rods."
    ),
    MASONRY_LAYING_ONLY(
        "Block Laying & Mortar Only (No Concrete Pour)",
        "Excludes footing concrete & lintel rebar; computes sandcrete blocks (+/- damages), mortar cement, sand & labor."
    ),
    FULL_BLOCKWORK_WITH_PLASTERING(
        "Blockwork + Two-Face Wall Plastering",
        "Includes structural blockwork PLUS cement, plaster sand & mason labor for 12mm sand-cement rendering."
    )
}

enum class MortarMixRatio(val label: String, val blocksPerBag: Double) {
    STANDARD_1_6("Standard 1:6 Mortar (48 blocks/bag)", 48.0),
    RICH_1_4("Rich 1:4 Structural (36 blocks/bag)", 36.0),
    LEAN_1_8("Economy 1:8 Partition (56 blocks/bag)", 56.0)
}

enum class BlockworkScope(val label: String, val includesFoundation: Boolean, val includesSuperstructure: Boolean) {
    FOUNDATION_ONLY("Foundation Only (Substructure)", true, false),
    SUPERSTRUCTURE_ONLY("Superstructure Only (Walling)", false, true),
    WHOLE_BUILDING("Whole Building (Foundation + Superstructure)", true, true)
}

enum class BlockSize(val label: String, val lengthM: Double, val heightM: Double, val thicknessM: Double, val rateKey: String) {
    NINE_INCH("9-Inch Hollow Block (225×225×450mm)", 0.45, 0.225, 0.225, "block_9_inch"),
    SIX_INCH("6-Inch Hollow Block (150×225×450mm)", 0.45, 0.225, 0.150, "block_6_inch"),
    FIVE_INCH("5-Inch Partition Block (125×225×450mm)", 0.45, 0.225, 0.125, "block_5_inch")
}

data class WallSegmentEntry(
    val id: String = UUID.randomUUID().toString(),
    val label: String = "Main Perimeter Walls",
    val length: Double = 48.0,
    val lengthUnit: DimensionUnit = DimensionUnit.M,
    val multiplier: Int = 1
) {
    val totalLengthMeters: Double get() = lengthUnit.toMeters(length).coerceAtLeast(0.0) * multiplier.coerceAtLeast(1)
}

data class BlockworkConfig(
    val approach: BlockworkApproach = BlockworkApproach.STANDARD_MORTAR_WITH_REBAR,
    val mortarMixRatio: MortarMixRatio = MortarMixRatio.STANDARD_1_6,
    val scope: BlockworkScope = BlockworkScope.WHOLE_BUILDING,
    val blockSize: BlockSize = BlockSize.NINE_INCH,
    val wallSegments: List<WallSegmentEntry> = listOf(
        WallSegmentEntry(label = "External Perimeter Wall Run", length = 42.0, lengthUnit = DimensionUnit.M),
        WallSegmentEntry(label = "Internal Partition Walls", length = 26.0, lengthUnit = DimensionUnit.M)
    ),
    val foundationDepth: Double = 900.0,
    val foundationDepthUnit: DimensionUnit = DimensionUnit.MM,
    val superstructureHeight: Double = 3.0,
    val superstructureHeightUnit: DimensionUnit = DimensionUnit.M,
    val openingsDeductionSqM: Double = 18.0, // Doors & Windows deduction
    val plusDamagesPercent: Double = 8.0,   // + Extra blocks bought for breakage/offcuts
    val minusDamagesPercent: Double = 3.0,  // - Expected transit/site damage deduction estimate
    val includeFootingConcreteAndLintel: Boolean = true
)

// --- Woodwork & Roofing Config ---
enum class RoofingApproach(val label: String, val summary: String) {
    TIMBER_KINGPOST_TRUSS(
        "Full Kingpost Truss Carcass + Roofing Sheets",
        "Complete hardwood roof framing (3×4, 2×6, 2×4, 2×3, 2×2, fascia), anti-termite treatment & sheets."
    ),
    CLOSE_COUPLE_RIDGE_BEAM(
        "Ridge-Beam & Close-Couple Rafters (Lean Timber)",
        "Uses continuous 2×6 ridge board & rafters with minimal 2×4 struts; reduces timber bracing & erection time."
    ),
    RE_ROOF_SHEETS_ONLY(
        "Re-Roofing / Sheet Replacement Only",
        "Existing roof trusses retained; quotes roofing sheets, ridge caps, purlin repair (15%), nails & installation."
    )
}

enum class RoofingScope(val label: String, val pitchMultiplierFactor: Double) {
    GABLE_ROOF("Gable Roof (Double Slope)", 1.0),
    HIP_ROOF("Hip Roof (4-Slope Nigerian Standard)", 1.15),
    MONO_PITCH("Mono-Pitch / Shed Roof", 0.95),
    CEILING_WOODWORK_ONLY("Ceiling Noggin & Fascia Woodwork Only", 0.0)
}

enum class RoofingSheetType(val label: String, val rateKey: String) {
    LONGSPAN_045("Long-Span Aluminium (0.45mm)", "roof_longspan_045_sqm"),
    LONGSPAN_055("Long-Span Aluminium (0.55mm Heavy)", "roof_longspan_055_sqm"),
    STONE_COATED("Stone-Coated Roof Tiles (Gerard/Milano)", "roof_stone_coated_sqm"),
    CORRUGATED_ZINC("Galvanized Corrugated Zinc", "roof_zinc_sqm")
}

data class RoofingWoodConfig(
    val approach: RoofingApproach = RoofingApproach.TIMBER_KINGPOST_TRUSS,
    val scope: RoofingScope = RoofingScope.HIP_ROOF,
    val sheetType: RoofingSheetType = RoofingSheetType.LONGSPAN_055,
    val buildingWidth: Double = 10.5,
    val buildingWidthUnit: DimensionUnit = DimensionUnit.M,
    val buildingLength: Double = 14.0,
    val buildingLengthUnit: DimensionUnit = DimensionUnit.M,
    val eavesOverhang: Double = 600.0,
    val eavesOverhangUnit: DimensionUnit = DimensionUnit.MM,
    val pitchDegrees: Double = 26.0,
    val trussSpacingMm: Double = 900.0,
    val purlinSpacingMm: Double = 750.0,
    val standardTimberLengthMeters: Double = 3.66, // Standard 12ft Nigerian timber
    val wastagePercent: Double = 10.0
)

// --- Shared Quote Output Draft ---
enum class LineItemCategory(val label: String) {
    MATERIAL("Materials"),
    SERVICE("Artisan Services"),
    DAMAGES_PLUS("Damages / Breakage Buffer (+)"),
    DAMAGES_MINUS("Damage Allowance / Deduction (-)"),
    LABOR("Labor & Workmanship"),
    LOGISTICS("Transport & Logistics")
}

data class LineItemDraft(
    val id: String = UUID.randomUUID().toString(),
    val category: LineItemCategory,
    val name: String,
    val specification: String,
    val quantity: Double,
    val unit: String,
    val unitPrice: Double
) {
    val totalPrice: Double get() = quantity * unitPrice
}

data class StageEstimateDraft(
    val id: String = UUID.randomUUID().toString(),
    val stageOrder: Int,
    val stageName: String,
    val durationDays: Int,
    val milestonePercent: Int,
    val estimatedCompletionEpoch: Long
)

data class BlockDamageSummary(
    val netBlocksRequired: Int,
    val foundationBlocks: Int,
    val superstructureBlocks: Int,
    val plusDamagesCount: Int,
    val minusDamagesCount: Int,
    val grossRecommendedPurchase: Int,
    val netUsableAfterDamage: Int
)

data class CalculatedQuoteDraft(
    val tradeType: TradeType,
    val scopeSummary: String,
    val dimensionSummary: String,
    val lineItems: List<LineItemDraft>,
    val stages: List<StageEstimateDraft>,
    val workerCount: Int,
    val laborFee: Double,
    val logisticsFee: Double,
    val blockDamageSummary: BlockDamageSummary? = null
) {
    val materialsSubtotal: Double
        get() = lineItems.filter { it.category == LineItemCategory.MATERIAL }.sumOf { it.totalPrice }
    val servicesSubtotal: Double
        get() = lineItems.filter { it.category == LineItemCategory.SERVICE }.sumOf { it.totalPrice }
    val damagesPlusTotal: Double
        get() = lineItems.filter { it.category == LineItemCategory.DAMAGES_PLUS }.sumOf { it.totalPrice }
    val damagesMinusTotal: Double
        get() = lineItems.filter { it.category == LineItemCategory.DAMAGES_MINUS }.sumOf { it.totalPrice }
    val damagesNetAdjustment: Double
        get() = damagesPlusTotal - damagesMinusTotal
    val grandTotal: Double
        get() = (materialsSubtotal + servicesSubtotal + damagesNetAdjustment + laborFee + logisticsFee).coerceAtLeast(0.0)
}
