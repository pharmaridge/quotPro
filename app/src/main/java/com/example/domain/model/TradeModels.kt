// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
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

enum class PractitionerTier(
    val shortLabel: String,
    val title: String,
    val subtitle: String,
    val siteNote: String
) {
    EXPRESS_ARTISAN(
        shortLabel = "Quick Artisan",
        title = "Express / Artisan Mode",
        subtitle = "Plain market counts (bags, bars, cartons, points) for fast quoting",
        siteNote = "Plain Nigerian market names & fast standard site defaults"
    ),
    MASTER_FOREMAN(
        shortLabel = "Master Foreman",
        title = "Site Foreman Standard",
        subtitle = "Nigerian site sequence, offcut/damage buffers & proven brands",
        siteNote = "Balances practical site offcuts, local market brands & clear milestones"
    ),
    ENGINEER_QS_PRO(
        shortLabel = "Engineer / QS Pro",
        title = "Engineer / QS BOQ",
        subtitle = "Full engineering specs: mix ratios, caliper gauges, hydro & Megger QC",
        siteNote = "COREN/NIOB tolerances, caliper check, 6-bar pressure, Megger & BMS CAN/RS485 specs"
    )
}

enum class QuoteWorkCategory(
    val shortLabel: String,
    val title: String,
    val subtitle: String
) {
    CONSTRUCTION(
        shortLabel = "Fresh Work",
        title = "Fresh Work & New Build",
        subtitle = "Fresh installation, structural framing, pouring prep & phase fabrication"
    ),
    MAINTENANCE(
        shortLabel = "Maintenance",
        title = "Maintenance & Repairs",
        subtitle = "Fault tracing, structural patching, parts replacement & servicing"
    )
}

enum class QuoteExecutionMode(
    val shortLabel: String,
    val title: String,
    val subtitle: String
) {
    FULL_SUPPLY_AND_WORK(
        shortLabel = "Materials + Labor",
        title = "Supply Materials + Do the Work",
        subtitle = "Complete list of materials, consumables and workmanship fee"
    ),
    LABOR_ONLY(
        shortLabel = "Labor",
        title = "Labor Only (Client Buys Materials)",
        subtitle = "Step-by-step workmanship price + buying list of materials for client"
    ),
    MATERIALS_ONLY(
        shortLabel = "Materials Only",
        title = "Materials Only (No Labor Fee)",
        subtitle = "Full materials, quantities & supply cost breakdown without workmanship fee"
    ),
    MAINTENANCE(
        shortLabel = "Repairs",
        title = "Repairs & Servicing",
        subtitle = "Fix faults, change bad parts, or service existing installations"
    )
}

enum class TradeType(
    val title: String,
    val shortTitle: String,
    val subtitle: String,
    val defaultWorkers: Int
) {
    ALUMINUM(
        title = "Aluminum Windows & Doors",
        shortTitle = "Aluminum",
        subtitle = "Sliding/casement windows, glass doors & office partitions",
        defaultWorkers = 2
    ),
    WELDING(
        title = "Welding & Metal Works",
        shortTitle = "Welding",
        subtitle = "Driveway gates, burglary proofs, railings & steel doors",
        defaultWorkers = 2
    ),
    BLOCKWORK(
        title = "Blockwork, Digging & Concrete",
        shortTitle = "Blockwork",
        subtitle = "Diggers (center-line m), footing concrete, blocks, lintels & plaster",
        defaultWorkers = 4
    ),
    IRON_BENDING(
        title = "Iron Bending & Rebar Fabrication",
        shortTitle = "Iron Bending",
        subtitle = "Cut, bend & tie Y10/Y12/Y16/Y20 rebar cages for footings, pillars, lintels & slabs",
        defaultWorkers = 3
    ),
    ROOFING_WOOD(
        title = "Roofing, Carcass & Formwork (Carpenter)",
        shortTitle = "Roof & Formwork",
        subtitle = "Timber/steel roof trusses, stone-coated & long-span sheets, fascia & concrete formwork",
        defaultWorkers = 4
    ),
    EXCAVATION_CONCRETE(
        title = "Excavation, Foundation & Concrete Casting",
        shortTitle = "Excavation & Concrete",
        subtitle = "Site clearing, trench digging, blinding, footing & decking slab concrete pours",
        defaultWorkers = 4
    ),
    PLASTERING(
        title = "Plastering & Wall Rendering",
        shortTitle = "Plastering",
        subtitle = "Internal/external 12–20mm sand-cement wall plaster, smooth plaster sand & Tyrolean",
        defaultWorkers = 3
    ),
    PAINTING(
        title = "Painting, Wall Screeding & Coatings",
        shortTitle = "Painting",
        subtitle = "POP wall screeding, primer, satin/silk/emulsion & exterior Texcote",
        defaultWorkers = 2
    ),
    CABINETRY_JOINERY(
        title = "Furniture & Kitchen Cabinetry (Joinery)",
        shortTitle = "Cabinetry & Joinery",
        subtitle = "Kitchen cabinets, wardrobes, panel/flush doors, 18mm MDF/HDF/marine boards & hardware",
        defaultWorkers = 2
    ),
    GLASS_CUBICLES(
        title = "Glass & Shower Cubicles / Frameless",
        shortTitle = "Glass & Cubicles",
        subtitle = "10/12mm tempered glass balustrades, frameless shower enclosures & spider facades",
        defaultWorkers = 2
    ),
    ELECTRICAL(
        title = "House Wiring & Electrical",
        shortTitle = "Electrical",
        subtitle = "Conduit piping, cables, DB panel, changeover, earthing & lights",
        defaultWorkers = 2
    ),
    PLUMBING(
        title = "Plumbing & Water Systems",
        shortTitle = "Plumbing",
        subtitle = "PPR piping, soakaway/chambers, WCs, Geepee tank & pump",
        defaultWorkers = 2
    ),
    BOREHOLE_WATER(
        title = "Borehole Drilling & Water Treatment",
        shortTitle = "Borehole & Water",
        subtitle = "Geophysical survey, deep rotary drilling, casing, submersible pump & filtration plant",
        defaultWorkers = 3
    ),
    SOLAR(
        title = "Solar & Inverter Power",
        shortTitle = "Solar & Power",
        subtitle = "Hybrid inverters, tubular/lithium batteries, panels & arrestor",
        defaultWorkers = 2
    ),
    TILING(
        title = "Tiling & Floor Screeding",
        shortTitle = "Tiling",
        subtitle = "Porcelain, Spanish & ceramic tiles, adhesive gum & screeding",
        defaultWorkers = 2
    ),
    POP(
        title = "P.O.P. & Suspended Ceilings",
        shortTitle = "P.O.P.",
        subtitle = "Cast POP designs, filasse fiber, cove lighting & gypsum board",
        defaultWorkers = 3
    ),
    INTERLOCK(
        title = "Interlocking Pavers & Compound Kerbs",
        shortTitle = "Interlock",
        subtitle = "60/80/100mm paving stones, stone dust bed, precast kerbs & grading",
        defaultWorkers = 3
    ),
    LANDSCAPING(
        title = "Landscaping & Horticulture",
        shortTitle = "Landscaping",
        subtitle = "Carpet/artificial grass turf, topsoil manure, palms, bollard lights & sprinklers",
        defaultWorkers = 3
    ),
    HVAC_AC(
        title = "Air Conditioning & Split Cooling",
        shortTitle = "HVAC & AC",
        subtitle = "Split/standing ACs, copper piping first-fix, isolators & gas charge",
        defaultWorkers = 2
    ),
    SECURITY_CCTV(
        title = "CCTV & Video Surveillance",
        shortTitle = "CCTV Cameras",
        subtitle = "HD/IP cameras, DVR/NVR storage, mobile remote view & backup UPS",
        defaultWorkers = 2
    ),
    SMART_ACCESS(
        title = "Smart Home & Access Control",
        shortTitle = "Smart & Access",
        subtitle = "Electric security fence, automated gate motors, video doorbells & biometric locks",
        defaultWorkers = 2
    ),
    SCAFFOLD_RENTAL(
        title = "Scaffolding & Equipment Rental",
        shortTitle = "Scaffolding & Hire",
        subtitle = "Daily/weekly hire of H-frame scaffolds, catwalk planks, concrete mixers & vibrators",
        defaultWorkers = 2
    ),
    ARCHITECTURE(
        title = "Architecture & Building Design",
        shortTitle = "Architecture",
        subtitle = "2D floor plans, working/approval drawings, 3D renders & design supervision",
        defaultWorkers = 2
    ),
    SITE_ENGINEERING(
        title = "Site Engineer & Development Supervision",
        shortTitle = "Site Engineer",
        subtitle = "Site supervision, setting out, rebar/formwork QA, cube tests & valuations",
        defaultWorkers = 2
    ),
    SURVEY_GEOTECH(
        title = "Land Surveying & Soil Testing",
        shortTitle = "Survey & Soil",
        subtitle = "Perimeter beacons, topographic survey charting & CPT geotechnical soil tests",
        defaultWorkers = 3
    )
}

enum class LaborBillingBasis(val shortLabel: String, val title: String) {
    CATALOG_UNIT_DEFAULT("Catalog Rate", "Saved Catalog Rate"),
    CUSTOM_PER_UNIT("Per 1 Unit", "Custom Rate per Single Unit"),
    CUSTOM_PER_BATCH("Per N Units", "Custom Rate per Batch (Every N Units)")
}

data class LaborRateRule(
    val billingBasis: LaborBillingBasis = LaborBillingBasis.CATALOG_UNIT_DEFAULT,
    val batchSize: Double = 150.0,
    val rateNgn: Double = 17000.0,
    val roundUpToFullBatch: Boolean = false
) {
    val safeBatchSize: Double get() = batchSize.coerceAtLeast(1.0)
    val equivalentPerUnitNgn: Double
        get() = when (billingBasis) {
            LaborBillingBasis.CUSTOM_PER_BATCH -> rateNgn.coerceAtLeast(0.0) / safeBatchSize
            else -> rateNgn.coerceAtLeast(0.0)
        }
}

// --- Aluminum Config ---
enum class AluminumApproach(val label: String, val summary: String) {
    FULL_SUPPLY_AND_INSTALL(
        "Buy Full Bars + Glass + Fix",
        "Counts full 21ft (6.4m) or 19ft (5.8m) aluminum bars with offcuts, glass, hardware & labor."
    ),
    PRE_CUT_BY_AREA_SQM(
        "Quote by Square Meter (Per m²)",
        "Calculates total cost per square meter of glazed window/door area, hardware & sealing."
    ),
    LABOR_AND_ACCESSORIES_ONLY(
        "Workmanship + Rollers/Locks Only",
        "Client buys aluminum bars & glass; quotes rollers, locks, rubber, net mesh & labor."
    )
}

enum class AluminumWorkSubtype(val label: String, val trackMultiplier: Double) {
    SLIDING_WINDOW_2_TRACK("Sliding Window (2-Track)", 2.0),
    SLIDING_WINDOW_3_TRACK("Sliding Window (3-Track + Net)", 2.6),
    CASEMENT_WINDOW("Casement Window (Side-Hung)", 2.2),
    PROJECTED_WINDOW("Projected / Top-Hung Window", 1.9),
    HINGED_SWING_DOOR("Hinged Aluminum Door", 2.4),
    SLIDING_PATIO_DOOR("Sliding Patio / Balcony Door", 2.5),
    OFFICE_PARTITION("Glass Office Partition", 1.6)
}

enum class AluminumGauge(val label: String, val priceMultiplier: Double) {
    STANDARD_1_0("Standard 1.0mm Gauge", 1.0),
    HEAVY_1_2("Heavy Duty 1.2mm (Tower / Nigalex)", 1.25),
    ULTRA_1_5("Extra Heavy 1.5mm Architectural", 1.5)
}

enum class GlassOption(val label: String, val rateKey: String) {
    CLEAR_5MM("Clear Glass 5mm", "alum_glass_clear_sqm"),
    TINTED_5MM("Tinted Glass 5mm (Green / Blue / Bronze)", "alum_glass_tinted_sqm"),
    REFLECTIVE_6MM("Reflective Stopsol Glass 6mm", "alum_glass_reflective_sqm"),
    FROSTED_5MM("Frosted / Obscure Glass 5mm (Toilet)", "alum_glass_tinted_sqm"),
    TEMPERED_6MM("Tempered / Toughened Safety Glass 6mm", "alum_glass_reflective_sqm")
}

enum class AluminumPhase(val label: String, val shortHint: String) {
    SURVEY_CUTTING("Survey & Frame Cut", "21ft outer/sash bars & cutting"),
    ASSEMBLY_GLAZING_NETTING("Glazing & Netting", "Glass panes, rollers, locks & mesh"),
    SITE_ANCHORING_SEALING("Site Fix & Silicone", "Wall anchoring, plumb balance & seal")
}

data class AluminumConfig(
    val approach: AluminumApproach = AluminumApproach.FULL_SUPPLY_AND_INSTALL,
    val subtype: AluminumWorkSubtype = AluminumWorkSubtype.SLIDING_WINDOW_2_TRACK,
    val gauge: AluminumGauge = AluminumGauge.HEAVY_1_2,
    val glassOption: GlassOption = GlassOption.TINTED_5MM,
    val profileFinish: String = "Powder-Coated Black",
    val includeMosquitoNet: Boolean = true,
    val includeBurglaryBars: Boolean = false,
    val standardLengthMeters: Double = 6.4,
    val wastagePercent: Double = 8.0,
    val entries: List<DimensionEntry> = listOf(
        DimensionEntry(label = "Parlour Window", width = 1800.0, widthUnit = DimensionUnit.MM, height = 1200.0, heightUnit = DimensionUnit.MM, quantity = 2),
        DimensionEntry(label = "Bedroom Window", width = 1200.0, widthUnit = DimensionUnit.MM, height = 1200.0, heightUnit = DimensionUnit.MM, quantity = 3)
    ),
    val customPhases: Set<AluminumPhase> = emptySet(),
    val laborRateRule: LaborRateRule = LaborRateRule()
)

// --- Welding Config ---
enum class WeldingApproach(val label: String, val summary: String) {
    HEAVY_CUSTOM_FULL_CLAD(
        "Full Gate / Door + Steel Sheet Cover",
        "Counts main pipes, infill bars, 1.5mm mild steel sheet plates, electrodes, paint & labor."
    ),
    OPEN_GRILLE_LIGHTWEIGHT(
        "Open Burglary / Bar Grille (No Steel Sheet)",
        "Open bar design without mild steel sheet cover; lighter weight & lower cost."
    ),
    REPAIR_REHAB_REWORK(
        "Site Repair, Re-Welding & Repainting",
        "Repairs old gates or doors using patch steel (35%), new hinges/locks, discs & paint."
    )
}

enum class WeldingWorkSubtype(val label: String, val includesSheetPanel: Boolean) {
    DOUBLE_SWING_GATE("Double Swing Driveway Gate", true),
    SLIDING_GATE("Sliding Gate (Manual or Motorized)", true),
    WINDOW_BURGLARY("Window Burglary Proof", false),
    STAIRCASE_RAILING("Staircase / Balcony Handrail", false),
    STEEL_SECURITY_DOOR("Heavy Steel Security Door", true),
    CARPORT_CANOPY("Steel Carport Frame", false)
}

enum class SteelSectionType(val label: String, val rateKey: String) {
    SQUARE_PIPE_25("25×25mm Square Pipe (1.5mm)", "weld_pipe_25_6m"),
    SQUARE_PIPE_40("40×40mm Square Pipe (2.0mm)", "weld_pipe_40_6m"),
    SQUARE_PIPE_50("50×50mm Heavy Gate Pipe (2.0mm)", "weld_pipe_50_6m"),
    ANGLE_IRON_40("40×40mm Angle Iron", "weld_angle_40_6m")
}

enum class SteelWallGauge(val label: String, val multiplier: Double) {
    LIGHT_1_2MM("1.2mm Light Market Gauge", 0.88),
    STANDARD_1_5MM("1.5mm Standard Fabrication Gauge", 1.0),
    HEAVY_2_0MM("2.0mm Heavy Full-Gauge Mill Steel", 1.18)
}

enum class WeldingPhase(val label: String, val shortHint: String) {
    CUTTING_FRAMING("Cut & Main Frame", "Pipes/angle iron cutting & frame jig"),
    INFILL_WELDING_CLADDING("Infill & Cladding", "Sheets, infill bars, electrodes & discs"),
    SITE_ANCHORING_PAINTING("Site Fix & Painting", "Hinges/locks, red oxide & gloss spray")
}

data class WeldingConfig(
    val approach: WeldingApproach = WeldingApproach.HEAVY_CUSTOM_FULL_CLAD,
    val subtype: WeldingWorkSubtype = WeldingWorkSubtype.DOUBLE_SWING_GATE,
    val steelSection: SteelSectionType = SteelSectionType.SQUARE_PIPE_50,
    val steelWallGauge: SteelWallGauge = SteelWallGauge.STANDARD_1_5MM,
    val barSpacingMm: Double = 125.0,
    val designStyle: String = "Modern Geometric + Anti-Rust",
    val includeAntiRustAndPaint: Boolean = true,
    val includeBodyFillerPutty: Boolean = false,
    val includeSiteGeneratorFuel: Boolean = false,
    val standardLengthMeters: Double = 6.0,
    val wastagePercent: Double = 8.0,
    val entries: List<DimensionEntry> = listOf(
        DimensionEntry(label = "Main Compound Gate", width = 12.0, widthUnit = DimensionUnit.FT, height = 7.0, heightUnit = DimensionUnit.FT, quantity = 1)
    ),
    val customPhases: Set<WeldingPhase> = emptySet(),
    val laborRateRule: LaborRateRule = LaborRateRule()
)

// --- Blockwork & Masonry Config ---
enum class BlockworkApproach(val label: String, val summary: String) {
    STANDARD_MORTAR_WITH_REBAR(
        "Full Building Work + Footing & Lintel Concrete",
        "Diggers (center-line m), footing concrete, blocks (+/- damages), lintels/pillars & iron rods."
    ),
    MASONRY_LAYING_ONLY(
        "Block Laying + Mortar Only (No Concrete Casting)",
        "Excludes footing concrete & lintel rebar; counts blocks (+/- damages), mortar cement, sand & bricklayer labor."
    ),
    FULL_BLOCKWORK_WITH_PLASTERING(
        "Full Building Work + Two-Face Plastering",
        "Includes digging, footing concrete, blocks, lintels/pillars PLUS sand-cement wall plastering."
    )
}

enum class MortarMixRatio(val label: String, val blocksPerBag: Double) {
    STANDARD_1_6("Normal Mix 1:6 (48 blocks per bag)", 48.0),
    RICH_1_4("Strong Mix 1:4 (36 blocks per bag)", 36.0),
    LEAN_1_8("Light Partition Mix 1:8 (56 blocks per bag)", 56.0)
}

enum class BlockworkScope(val label: String, val includesFoundation: Boolean, val includesSuperstructure: Boolean) {
    FOUNDATION_ONLY("Foundation Only (Setting Out to DPC)", true, false),
    SUPERSTRUCTURE_ONLY("Wall Raising Only (DPC to Roof Beam)", false, true),
    WHOLE_BUILDING("Complete Building (Foundation + Walls)", true, true)
}

enum class BlockSize(val label: String, val lengthM: Double, val heightM: Double, val thicknessM: Double, val rateKey: String) {
    NINE_INCH("9-Inch Hollow Block (225×225×450mm)", 0.45, 0.225, 0.225, "block_9_inch"),
    SIX_INCH("6-Inch Hollow Block (150×225×450mm)", 0.45, 0.225, 0.150, "block_6_inch"),
    FIVE_INCH("5-Inch Partition Block (125×225×450mm)", 0.45, 0.225, 0.125, "block_5_inch")
}

enum class ConcreteMixGrade(val label: String, val cementMultiplier: Double, val specNote: String) {
    STANDARD_1_3_6("Standard 1:3:6 Footing / 1:2:4 Lintel", 1.0, "1:3:6 footing blinding & 1:2:4 reinforced lintels (Grade 42.5 cement)"),
    STRUCTURAL_1_2_4("Heavy 1:2:4 Structural Concrete Mix", 1.18, "Rich 1:2:4 Grade C20 structural mix (<=0.5 w/c ratio, 42.5 cement)")
}

data class WallSegmentEntry(
    val id: String = UUID.randomUUID().toString(),
    val label: String = "Main Outside Walls",
    val length: Double = 48.0,
    val lengthUnit: DimensionUnit = DimensionUnit.M,
    val multiplier: Int = 1
) {
    val totalLengthMeters: Double get() = lengthUnit.toMeters(length).coerceAtLeast(0.0) * multiplier.coerceAtLeast(1)
}

enum class BlockworkPhase(val label: String, val shortHint: String) {
    SETTING_OUT_DIGGING("Setting Out & Diggers", "Profile boards & center-line trench"),
    FOOTING_CONCRETE("Footing Concrete", "Strip footing mix before blocks"),
    FOUNDATION_BLOCKWORK("Foundation Blocks", "Substructure blocks, mortar & DPM"),
    COLUMNS_PILLARS("Pillars / Columns Only", "RC concrete pillars, Y12/Y8 & boxing"),
    SUPERSTRUCTURE_BLOCKWORK("Wall Raising (to Lintel)", "DPC-to-lintel block laying & mortar"),
    LINTEL_BEAM_CONCRETE("Lintel / Beam Casting", "1:2:4 lintel concrete, rods & planks"),
    UPPER_COURSES_ABOVE_LINTEL("Courses Above Lintel", "Top block courses above lintel beam"),
    PLASTERING("Wall Plastering", "12mm two-face wall render")
}

enum class BlockworkPhasePreset(val label: String, val phases: Set<BlockworkPhase>) {
    FULL_STANDARD("Full + Concrete", emptySet()),
    BLOCKS_AND_MORTAR_ONLY("Blocks + Mortar Only", setOf(BlockworkPhase.FOUNDATION_BLOCKWORK, BlockworkPhase.SUPERSTRUCTURE_BLOCKWORK)),
    FULL_WITH_PLASTERING("Full + Plastering", BlockworkPhase.entries.toSet()),
    FOUNDATION_ONLY("Foundation Only", setOf(BlockworkPhase.SETTING_OUT_DIGGING, BlockworkPhase.FOOTING_CONCRETE, BlockworkPhase.FOUNDATION_BLOCKWORK)),
    WALL_RAISING_TO_LINTEL("Wall Raising + Lintel", setOf(BlockworkPhase.SUPERSTRUCTURE_BLOCKWORK, BlockworkPhase.LINTEL_BEAM_CONCRETE)),
    LINTEL_ONLY("Lintel Only", setOf(BlockworkPhase.LINTEL_BEAM_CONCRETE)),
    LINTEL_AND_COURSES("Lintel + Courses", setOf(BlockworkPhase.LINTEL_BEAM_CONCRETE, BlockworkPhase.UPPER_COURSES_ABOVE_LINTEL)),
    PILLARS_ONLY("Pillars Only", setOf(BlockworkPhase.COLUMNS_PILLARS)),
    PLASTERING_ONLY("Plastering Only", setOf(BlockworkPhase.PLASTERING))
}

data class BlockworkConfig(
    val approach: BlockworkApproach = BlockworkApproach.STANDARD_MORTAR_WITH_REBAR,
    val mortarMixRatio: MortarMixRatio = MortarMixRatio.STANDARD_1_6,
    val concreteMixGrade: ConcreteMixGrade = ConcreteMixGrade.STANDARD_1_3_6,
    val scope: BlockworkScope = BlockworkScope.WHOLE_BUILDING,
    val blockSize: BlockSize = BlockSize.NINE_INCH,
    val wallSegments: List<WallSegmentEntry> = listOf(
        WallSegmentEntry(label = "Outside Perimeter Walls", length = 42.0, lengthUnit = DimensionUnit.M),
        WallSegmentEntry(label = "Inside Room Partition Walls", length = 26.0, lengthUnit = DimensionUnit.M)
    ),
    val foundationDepth: Double = 900.0,
    val foundationDepthUnit: DimensionUnit = DimensionUnit.MM,
    val trenchWidth: Double = 675.0,
    val trenchWidthUnit: DimensionUnit = DimensionUnit.MM,
    val settingOutIncluded: Boolean = true,
    val superstructureHeight: Double = 3.0,
    val superstructureHeightUnit: DimensionUnit = DimensionUnit.M,
    val openingsDeductionSqM: Double = 18.0,
    val plusDamagesPercent: Double = 8.0,
    val minusDamagesPercent: Double = 3.0,
    val includeFootingConcreteAndLintel: Boolean = true,
    val includeHardcoreDpmAndOversite: Boolean = false,
    val pillarCount: Int = 6,
    val pillarHeightMeters: Double = 3.0,
    val coursesAboveLintel: Int = 2,
    val customPhases: Set<BlockworkPhase> = emptySet(),
    val laborRateRule: LaborRateRule = LaborRateRule(),
    val ancillaryLaborRule: LaborRateRule = LaborRateRule()
)

// --- Iron Bending & Rebar Fabrication Config (Nigerian Structural RC Frame) ---
enum class IronBendingPrimaryGrade(
    val label: String,
    val shortCode: String,
    val rateKey: String,
    val kgPer12mBar: Double
) {
    Y10_LIGHT("Y10 (10mm Light Lintels & Slab Mesh)", "Y10", "iron_y10_12m", 7.40),
    Y12_STANDARD("Y12 (12mm Nigerian Standard Columns/Beams)", "Y12", "rebar_y12_12m", 10.66),
    Y16_HEAVY("Y16 (16mm Structural Pillars & Transfer Beams)", "Y16", "iron_y16_12m", 18.94),
    Y20_EXTRA_HEAVY("Y20 (20mm Multi-Storey / Heavy Columns)", "Y20", "iron_y20_12m", 29.59)
}

enum class IronBendingStirrupGrade(
    val label: String,
    val shortCode: String,
    val rateKey: String,
    val kgPer12mBar: Double
) {
    Y8_STANDARD("Y8 / 8mm Stirrup Links", "Y8", "rebar_y8_12m", 4.74),
    Y10_HEAVY("Y10 / 10mm Heavy Shear Links", "Y10", "iron_y10_12m", 7.40)
}

enum class IronBendingPhase(val label: String, val shortHint: String) {
    FOOTING_GROUND_BEAM("Footing & Ground Beam", "Pad bases, strip footing mesh & starter bars"),
    COLUMNS_PILLARS("Columns & Pillars", "Vertical RC pillar rebar cages + stirrup rings"),
    LINTELS_RING_BEAMS("Lintels & Ring Beams", "Over-opening lintels, roof/tie beams & chairs"),
    DECKING_SLAB_STAIRS("Decking Slab & Stairs", "Two-way slab steel mat grid & staircase flights")
}

data class IronBendingConfig(
    val primaryGrade: IronBendingPrimaryGrade = IronBendingPrimaryGrade.Y12_STANDARD,
    val stirrupGrade: IronBendingStirrupGrade = IronBendingStirrupGrade.Y8_STANDARD,
    val footingPadCount: Int = 12,
    val groundBeamMeters: Double = 42.0,
    val columnCount: Int = 14,
    val columnHeightMeters: Double = 3.2,
    val barsPerColumn: Int = 4,
    val lintelAndRingBeamMeters: Double = 48.0,
    val deckingSlabAreaSqM: Double = 110.0,
    val slabBarSpacingMm: Double = 200.0,
    val staircaseFlights: Int = 1,
    val stirrupSpacingMm: Double = 175.0,
    val includeSpacerBlocksAndAntiRust: Boolean = true,
    val wastagePercent: Double = 7.0,
    val customPhases: Set<IronBendingPhase> = emptySet(),
    val laborRateRule: LaborRateRule = LaborRateRule()
)

// --- Woodwork, Roofing & Concrete Formwork Config ---
enum class RoofingApproach(val label: String, val summary: String) {
    TIMBER_KINGPOST_TRUSS(
        "Full Roof Woodwork (Kingpost Truss) + Sheets",
        "Complete hardwood roof frame (3×4, 2×6, 2×4, 2×3, 2×2, fascia), Solignum treatment & roofing sheets."
    ),
    CLOSE_COUPLE_RIDGE_BEAM(
        "Ridge-Beam & Rafters Only (Save Timber)",
        "Uses 2×6 ridge board & rafters with less 2×4 bracing; saves timber cost & faster to build."
    ),
    RE_ROOF_SHEETS_ONLY(
        "Change Roofing Sheets Only (Old Wood Stays)",
        "Keeps existing roof wood; quotes new roofing sheets, ridge caps, 15% purlin repair, nails & labor."
    ),
    STEEL_TRUSS_CARCASS(
        "Light-Gauge Steel Trusses & Carcass + Sheets",
        "Termite-proof galvanized C-channel steel trusses, Z-battens, Tek screws, fascia & roofing sheets."
    ),
    CONCRETE_FORMWORK_ONLY(
        "Concrete Formwork Carpentry Only (For Iron Bender & Pour)",
        "Builds wood shuttering boxing (1×12 planks or 18mm marine boards, 2×4 walers, bamboo props & release oil) around rebar cages."
    )
}

enum class RoofingScope(val label: String, val pitchMultiplierFactor: Double) {
    GABLE_ROOF("Gable Roof (2 Slopes)", 1.0),
    HIP_ROOF("Hip Roof (4-Slope Nigerian Standard)", 1.15),
    MONO_PITCH("Mono-Pitch / One-Way Slope Roof", 0.95),
    CEILING_WOODWORK_ONLY("Ceiling Noggin & Fascia Wood Only", 0.0),
    CONCRETE_FORMWORK_SHUTTERING("Concrete Formwork Boxing Only", 0.0)
}

enum class RoofingSheetType(val label: String, val rateKey: String) {
    LONGSPAN_045("Long-Span Aluminium (0.45mm Gauge)", "roof_longspan_045_sqm"),
    LONGSPAN_055("Long-Span Aluminium (0.55mm Heavy)", "roof_longspan_055_sqm"),
    LONGSPAN_070("Long-Span Aluminium (0.70mm Caliper Heavy)", "roof_longspan_055_sqm"),
    STONE_COATED("Stone-Coated Roof Tiles (Gerard / Milano)", "roof_stone_coated_sqm"),
    CORRUGATED_ZINC("Galvanized Corrugated Zinc Sheets", "roof_zinc_sqm")
}

enum class TimberSpeciesGrade(val label: String, val priceMultiplier: Double) {
    TREATED_OBECHE("Treated Obeche / Whitewood (Standard)", 1.0),
    HEAVY_IROKO_MAHOGANY("Seasoned Iroko / Mahogany Hardwood", 1.32)
}

enum class FormworkBoardMaterial(val label: String, val rateKey: String) {
    HARDWOOD_PLANKS_1X12("1×12 Hardwood Planks (3.66m / 12ft)", "lintel_formwork_12ft"),
    MARINE_BOARD_18MM("18mm Film-Faced Marine Board (4ft×8ft)", "wood_marine_board_18mm")
}

enum class RoofingPhase(val label: String, val shortHint: String) {
    WALL_PLATE_TREATMENT("Wall-Plate & Treatment", "3×4 hardwood wall plate & Solignum"),
    TRUSS_ERECTION("Trusses & Rafters", "2×6 rafters, 2×4 kingposts & nails"),
    PURLINS_NOGGIN_FASCIA("Purlins, Noggin & Fascia", "2×3 purlins, 2×2 noggin & fascia"),
    ROOF_SHEETS_FLASHING("Sheets & Ridge Caps", "Roofing sheets, ridge caps & flash"),
    CONCRETE_FORMWORK_SHUTTERING("Concrete Formwork Boxing", "1×12/marine boards & props for pillars, beams & slab")
}

data class RoofingWoodConfig(
    val approach: RoofingApproach = RoofingApproach.TIMBER_KINGPOST_TRUSS,
    val scope: RoofingScope = RoofingScope.HIP_ROOF,
    val sheetType: RoofingSheetType = RoofingSheetType.LONGSPAN_055,
    val timberGrade: TimberSpeciesGrade = TimberSpeciesGrade.TREATED_OBECHE,
    val buildingWidth: Double = 10.5,
    val buildingWidthUnit: DimensionUnit = DimensionUnit.M,
    val buildingLength: Double = 14.0,
    val buildingLengthUnit: DimensionUnit = DimensionUnit.M,
    val eavesOverhang: Double = 600.0,
    val eavesOverhangUnit: DimensionUnit = DimensionUnit.MM,
    val pitchDegrees: Double = 26.0,
    val trussSpacingMm: Double = 900.0,
    val purlinSpacingMm: Double = 750.0,
    val standardTimberLengthMeters: Double = 3.66,
    val wastagePercent: Double = 10.0,
    val formworkBoardMaterial: FormworkBoardMaterial = FormworkBoardMaterial.HARDWOOD_PLANKS_1X12,
    val formworkReuseCycles: Int = 2,
    val formworkColumnCount: Int = 14,
    val formworkColumnHeightMeters: Double = 3.0,
    val formworkBeamLintelMeters: Double = 48.0,
    val formworkDeckingAreaSqM: Double = 0.0,
    val formworkStairFlights: Int = 0,
    val includeFormworkPropsAndOil: Boolean = true,
    val customPhases: Set<RoofingPhase> = emptySet(),
    val laborRateRule: LaborRateRule = LaborRateRule()
)

// --- Electrical Installations Config (Nigerian Standard) ---
enum class ElectricalApproach(val label: String, val summary: String) {
    FULL_FIRST_AND_SECOND_FIX(
        "Full Work: Conduit Piping + Wiring + DB + Lights",
        "Wall/decking piping, Coleman/Cutix cables, DB box, changeover, earthing & all switches/lights."
    ),
    CONCEALED_CONDUIT_PIPING_ONLY(
        "Conduit Piping & Boxes Only (Before Plastering)",
        "Chasing walls, laying 20mm/25mm PVC pipes, couplers, knockout boxes & draw wire."
    ),
    SURFACE_TRUNKING_OR_REWIRING(
        "Surface PVC Trunking / Full Rewiring",
        "Surface trunking wiring or replacing old house wires with new DB box & surge protection."
    )
}

enum class ElectricalBuildingPreset(
    val label: String,
    val defaultRooms: Int,
    val defaultLightingPoints: Int,
    val defaultSockets13A: Int,
    val defaultAcWaterHeater15A: Int
) {
    TWO_BEDROOM_FLAT("2-Bed Flat", 4, 16, 14, 4),
    THREE_BEDROOM_BUNGALOW("3-Bed Bungalow", 6, 24, 22, 6),
    FOUR_BEDROOM_DUPLEX("4-Bed Duplex", 9, 38, 32, 9),
    SHOP_OR_OFFICE_SUITE("Shop / Office", 3, 18, 16, 4)
}

enum class ElectricalPhase(val label: String, val dbWaysLabel: String, val feederMultiplier: Double) {
    SINGLE_PHASE("Single-Phase (8-Way DB Box)", "8-Way Single-Phase DB", 1.0),
    THREE_PHASE("Three-Phase (12-Way TPN DB Box)", "12-Way Three-Phase TPN DB", 1.65)
}

enum class NigerianCableTier(val label: String, val rateMultiplier: Double) {
    COLEMAN_CUTIX_ORIGINAL("Original Coleman / Cutix / Nigerchin", 1.0),
    COMMERCIAL_STANDARD("Standard Nigerian Copper Coil", 0.86)
}

enum class ElectricalAccessoryTier(val label: String, val rateMultiplier: Double) {
    STANDARD_NIGERIAN("Standard Brass/PVC Plate (Sniper / Duravolt)", 1.0),
    EXECUTIVE_SCHNEIDER("Executive Brand (Schneider / Panasonic / Legrand)", 1.48)
}

enum class ElectricalWorkPhase(val label: String, val shortHint: String) {
    CONDUIT_PIPING("Conduit Piping & Boxes", "20mm/25mm PVC runs & knockout boxes"),
    CABLE_PULLING("Cable Pulling & DB Box", "1.5/2.5/4.0mm² copper coils & DB"),
    DB_EARTHING_ACCESSORIES("Earthing & Accessories", "Switches, sockets, lights & earth pit")
}

data class ElectricalConfig(
    val approach: ElectricalApproach = ElectricalApproach.FULL_FIRST_AND_SECOND_FIX,
    val buildingPreset: ElectricalBuildingPreset = ElectricalBuildingPreset.THREE_BEDROOM_BUNGALOW,
    val phase: ElectricalPhase = ElectricalPhase.SINGLE_PHASE,
    val cableTier: NigerianCableTier = NigerianCableTier.COLEMAN_CUTIX_ORIGINAL,
    val accessoryTier: ElectricalAccessoryTier = ElectricalAccessoryTier.STANDARD_NIGERIAN,
    val lightingPoints: Int = 24,
    val socketPoints13A: Int = 22,
    val heavyPointsAcHeaterCooker: Int = 6,
    val includeCopperEarthingAndSurge: Boolean = true,
    val includeChangeoverSwitch: Boolean = true,
    val includeInverterReadySplit: Boolean = false,
    val customPhases: Set<ElectricalWorkPhase> = emptySet(),
    val laborRateRule: LaborRateRule = LaborRateRule()
)

// --- Plumbing & Waterworks Config (Nigerian Standard) ---
enum class PlumbingApproach(val label: String, val summary: String) {
    FULL_FIRST_AND_SECOND_FIX(
        "Full Work: Piping + Toilets/Sinks + Tank & Pump",
        "PPR supply pipes, PVC waste/soil pipes, WC/basins/sinks, Geepee tank, 1HP pump & inspection chambers."
    ),
    FIRST_FIX_ROUGH_IN_ONLY(
        "First-Fix Piping & Pressure Test Only",
        "Wall chasing, hot/cold PPR piping, PVC drainage lines, brass valves & pressure check before tiling."
    ),
    SECOND_FIX_SANITARY_AND_TANK(
        "Install Toilets, Sinks, Tank & Pump Only",
        "Fixing WCs, washbasins, kitchen sinks, water heaters, Geepee tank & booster pump."
    )
}

enum class PlumbingPipeGrade(val label: String, val rateMultiplier: Double) {
    GERMAN_BLUE_PPR_PN20("German Blue / Wavin PPR (PN20 Heavy)", 1.0),
    STANDARD_PPR_NIGERIAN("Standard Green PPR + Tiger PVC", 0.84)
}

enum class TankCapacityOption(val label: String, val priceMultiplier: Double) {
    GEEPEE_1500L("1,500L Geepee / Storex Tank", 0.85),
    GEEPEE_2000L("2,000L Geepee / Storex Tank", 1.0),
    GEEPEE_3000L("3,000L Twin / Heavy Tank", 1.38),
    GEEPEE_5000L("5,000L Heavy Estate Tank", 1.95)
}

enum class PlumbingPhase(val label: String, val shortHint: String) {
    FIRST_FIX_PIPING("First-Fix PPR & Waste", "PPR supply pipes, PVC soil & pressure test"),
    CHAMBERS_TANK_PUMP("Chambers, Tank & Pump", "Inspection manholes, Geepee tank & pump"),
    SANITARY_WARES_HEATERS("Sanitary Wares & Finish", "WCs, washbasins, sinks & water heaters")
}

data class PlumbingConfig(
    val approach: PlumbingApproach = PlumbingApproach.FULL_FIRST_AND_SECOND_FIX,
    val pipeGrade: PlumbingPipeGrade = PlumbingPipeGrade.GERMAN_BLUE_PPR_PN20,
    val bathroomsCount: Int = 3,
    val kitchensAndUtilityCount: Int = 1,
    val storeysCount: Int = 1,
    val tankCapacity: TankCapacityOption = TankCapacityOption.GEEPEE_2000L,
    val includeOverheadTankAndPump: Boolean = true,
    val includeTankSteelTower: Boolean = false,
    val includeWaterHeaters: Boolean = true,
    val includeSepticTieInAndChambers: Boolean = true,
    val customPhases: Set<PlumbingPhase> = emptySet(),
    val laborRateRule: LaborRateRule = LaborRateRule()
)

// --- Solar & Inverter Installations Config (Nigerian Market) ---
enum class SolarApproach(val label: String, val summary: String) {
    COMPLETE_HYBRID_SOLAR_SYSTEM(
        "Full Solar Panels + Hybrid Inverter + Battery",
        "Complete solar panels, aluminum roof rails, hybrid inverter, battery bank, SPD breakers & earthing."
    ),
    INVERTER_BATTERY_BACKUP_ONLY(
        "Inverter + Battery Only (NEPA / Gen Charge)",
        "No solar panels or roof rails; sets up inverter, batteries, changeover breaker & surge protection."
    ),
    SOLAR_PANEL_ARRAY_UPGRADE(
        "Add Solar Panels Only (To Existing Inverter)",
        "Adds solar panels, roof rails, 6mm² PV cable & DC surge breaker to client's existing inverter."
    )
}

enum class SolarInverterCapacity(
    val label: String,
    val nominalWatts: Int,
    val suggestedPanels550W: Int,
    val suggestedTubularCount: Int,
    val suggestedLithiumCount: Int,
    val rateKey: String
) {
    KVA_1_5_12V("1.5kVA / 12V Hybrid (Lights, TV, Fans)", 1200, 2, 1, 1, "solar_inverter_1_5kva"),
    KVA_3_5_24V("3.5kVA / 24V Hybrid (Fridge, TV, Laptops)", 2800, 4, 2, 1, "solar_inverter_3_5kva"),
    KVA_5_0_48V("5kVA / 48V Hybrid (Home + Pumping/Inverter AC)", 4500, 8, 4, 1, "solar_inverter_5kva"),
    KVA_10_0_48V("10kVA / 48V Heavy Hybrid (Full Duplex + ACs)", 9000, 14, 8, 2, "solar_inverter_10kva")
}

enum class SolarBatteryType(val label: String, val unitDesc: String, val rateKey: String) {
    TUBULAR_220AH_12V("Tubular Battery 220Ah 12V (Luminous / Genus)", "220Ah 12V Tubular", "solar_battery_tubular_220ah"),
    LIFEPO4_5KWH_48V("Lithium Battery 5kWh 48V LiFePO4 (Felicity / SRNE)", "5kWh LiFePO4 Lithium", "solar_battery_lithium_5kwh")
}

enum class SolarPanelWattage(val label: String, val watts: Int, val rateKey: String) {
    MONO_450W("450W Mono Solar Panel (Jinko / Canadian)", 450, "solar_panel_450w"),
    MONO_550W("550W Monocrystalline Solar Panel (N-Type)", 550, "solar_panel_550w")
}

enum class SolarPhase(val label: String, val shortHint: String) {
    PV_ARRAY_RAILS("PV Array & Roof Rails", "Solar panels, aluminum rails & tilt"),
    INVERTER_BATTERY_SPD("Inverter, Battery & SPD", "Hybrid inverter, batteries, rack & arrestor"),
    COMMISSIONING_LOAD_SPLIT("Commissioning & Load Split", "Essential load DB separation & test")
}

data class SolarConfig(
    val approach: SolarApproach = SolarApproach.COMPLETE_HYBRID_SOLAR_SYSTEM,
    val inverterCapacity: SolarInverterCapacity = SolarInverterCapacity.KVA_5_0_48V,
    val batteryType: SolarBatteryType = SolarBatteryType.LIFEPO4_5KWH_48V,
    val batteryCount: Int = 1,
    val panelWattage: SolarPanelWattage = SolarPanelWattage.MONO_550W,
    val panelCount: Int = 8,
    val panelCableRunMeters: Double = 25.0,
    val includeDcAcProtectionAndEarthing: Boolean = true,
    val includeSteelBatteryRack: Boolean = true,
    val includeRoofTiltBrackets: Boolean = false,
    val customPhases: Set<SolarPhase> = emptySet(),
    val laborRateRule: LaborRateRule = LaborRateRule()
)

// --- Tiling & Floor Screeding Config (Nigerian Standard) ---
enum class TilingApproach(val label: String, val summary: String) {
    FULL_FLOOR_AND_WALL_TILING(
        "Full Floor Tiling + Skirting / Wall Drops",
        "Floor screeding or adhesive gum, floor tile cartons, perimeter skirting/walls, white cement grout & spacers."
    ),
    FLOOR_TILING_ONLY(
        "Floor Tiling Only (Parlour, Bedrooms & Passage)",
        "Floor preparation, screed or adhesive gum, vitrified floor cartons, grouting & aluminum trims."
    ),
    BATHROOM_KITCHEN_WALL_TILING(
        "Toilet, Bath & Kitchen Wall + Anti-Slip Floor",
        "Waterproofed wet-zone wall tiling (full height), anti-slip floor cartons, adhesive gum & silicone trim."
    )
}

enum class TileFormatOption(
    val label: String,
    val coverageSqMPerCarton: Double,
    val rateKey: String
) {
    PORCELAIN_60X60("60×60cm Vitrified Porcelain (1.44 m²/ctn)", 1.44, "tile_porcelain_60x60_ctn"),
    PORCELAIN_80X80("80×80cm Royal Floor Tile (1.92 m²/ctn)", 1.92, "tile_porcelain_80x80_ctn"),
    SPANISH_60X120("60×120cm Spanish Big Slab (1.44 m²/ctn)", 1.44, "tile_spanish_60x120_ctn"),
    WALL_30X60("30×60cm Ceramic Wall Tile (1.44 m²/ctn)", 1.44, "tile_wall_30x60_ctn"),
    OUTDOOR_40X40("40×40cm Compound / Rustic Floor (1.92 m²/ctn)", 1.92, "tile_outdoor_40x40_ctn")
}

enum class TileBeddingMethod(val label: String, val summary: String) {
    SAND_CEMENT_SCREED("Sand + Portland Cement Screeding", "Uses 50kg Portland cement + sharp sand wet screed bed."),
    TILE_ADHESIVE_GUM("Tile Adhesive Gum / Cemfix (Strong Hold)", "Uses 20kg polymer tile gum adhesive over leveled screed.")
}

enum class TileLayoutPattern(val label: String, val extraWastagePct: Double) {
    STRAIGHT_GRID("Straight Square Grid", 0.0),
    DIAGONAL_BRICKBOND("Diagonal / Herringbone (+4% Cuts)", 4.0)
}

enum class TilingPhase(val label: String, val shortHint: String) {
    SCREEDING_WATERPROOFING("Screeding & Waterproof", "Cement, sand, Cemfix gum & tanking"),
    TILE_LAYING("Tile Setting & Cuts", "Main floor & skirting/wet-wall cartons"),
    GROUTING_TRIMS("Grouting & Edge Trims", "White cement grout, spacers & trims")
}

data class TilingConfig(
    val approach: TilingApproach = TilingApproach.FULL_FLOOR_AND_WALL_TILING,
    val tileFormat: TileFormatOption = TileFormatOption.PORCELAIN_60X60,
    val beddingMethod: TileBeddingMethod = TileBeddingMethod.SAND_CEMENT_SCREED,
    val layoutPattern: TileLayoutPattern = TileLayoutPattern.STRAIGHT_GRID,
    val skirtingOrWallMeters: Double = 36.0,
    val wallHeightMeters: Double = 2.4,
    val includeTileTrimsAndSpacers: Boolean = true,
    val includeWetZoneWaterproofing: Boolean = false,
    val wastagePercent: Double = 10.0,
    val entries: List<DimensionEntry> = listOf(
        DimensionEntry(label = "Parlour & Dining", width = 6.0, widthUnit = DimensionUnit.M, height = 4.5, heightUnit = DimensionUnit.M, quantity = 1),
        DimensionEntry(label = "Bedroom", width = 3.6, widthUnit = DimensionUnit.M, height = 3.6, heightUnit = DimensionUnit.M, quantity = 2)
    ),
    val customPhases: Set<TilingPhase> = emptySet(),
    val laborRateRule: LaborRateRule = LaborRateRule()
)

// --- P.O.P. & Suspended Ceilings Config (Nigerian Standard) ---
enum class PopApproach(val label: String, val summary: String) {
    CLASSIC_CAST_POP_DESIGN(
        "Classic Cast P.O.P. Design (Bag + Filasse Fiber)",
        "Nigerian cast plaster ceiling with 40kg POP bags, filasse hemp fiber, binding primer & cove drops."
    ),
    GYPSUM_BOARD_SUSPENDED(
        "Gypsum Board / Drywall P.O.P. (Channels + Boards)",
        "Galvanized furring channels, 4ft×8ft gypsum boards, joint tape, screws & POP skim coat."
    ),
    WALL_SKIMMING_AND_CORNICE(
        "P.O.P. Satin Wall Skimming & Cornices Only",
        "Smooth mirror-finish interior wall screeding/skimming plus neat perimeter cornices."
    )
}

enum class PopDesignComplexity(val label: String, val materialAndLaborMultiplier: Double) {
    FLAT_SIMPLE_CORNICE("Neat Flat Ceiling + Perimeter Cornice", 1.0),
    COVE_ROPE_LIGHT_STEPPED("Stepped Cove Lighting Trough + Center Dome", 1.32),
    LUXURY_3D_COFFERED("3D Coffered Parlour Ceiling + Wall Mouldings", 1.58)
}

enum class PopPhase(val label: String, val shortHint: String) {
    DATUM_HANGERS_FRAMING("Datum & Channel Framing", "Leveling, primer & metal furring channels"),
    CASTING_OR_BOARDING("Cast Slabs / Gypsum Boards", "40kg POP + filasse or gypsum boards"),
    FINISHING_LIGHTS_SKIM("Jointing, Lights & Sanding", "Fiber tape, spotlights, trims & sanding")
}

data class PopConfig(
    val approach: PopApproach = PopApproach.CLASSIC_CAST_POP_DESIGN,
    val complexity: PopDesignComplexity = PopDesignComplexity.COVE_ROPE_LIGHT_STEPPED,
    val wallSkimAreaSqM: Double = 0.0,
    val includeSpotlightCutouts: Boolean = true,
    val includeShadowGapAndMoldTrim: Boolean = false,
    val wastagePercent: Double = 8.0,
    val entries: List<DimensionEntry> = listOf(
        DimensionEntry(label = "Living Room & Dining", width = 5.5, widthUnit = DimensionUnit.M, height = 4.2, heightUnit = DimensionUnit.M, quantity = 1),
        DimensionEntry(label = "Bedroom", width = 3.8, widthUnit = DimensionUnit.M, height = 3.6, heightUnit = DimensionUnit.M, quantity = 2)
    ),
    val customPhases: Set<PopPhase> = emptySet(),
    val laborRateRule: LaborRateRule = LaborRateRule()
)

// --- Painting, Wall Screeding & Coatings Config ---
enum class PaintingApproach(val label: String, val summary: String) {
    FULL_SCREED_PRIMER_AND_PAINT(
        "Full Wall Screeding + Primer + Finish Paint",
        "Skims rough plaster walls with POP putty/acrylic binder, sands smooth, primes & applies topcoats."
    ),
    REPAINT_AND_TOUCHUP_ONLY(
        "Direct Primer + Repainting (Already Smooth Walls)",
        "For previously painted or smooth walls: spot putty patching, undercoat & two finish coats."
    ),
    EXTERIOR_TEXCOTE_WEATHERPROOF(
        "Exterior Texcote / Weather-Shield Coating",
        "Roller-applied textured exterior coat + alkali-resistant primer for Nigerian rain & sun."
    )
}

enum class PaintFinishGrade(
    val label: String,
    val sqMPer20LBucket: Double,
    val rateKey: String
) {
    STANDARD_EMULSION("Standard Emulsion (20L Bucket)", 130.0, "paint_emulsion_20l"),
    SILK_WASHABLE("Silk / Washable Vinyl Paint (20L Bucket)", 120.0, "paint_silk_20l"),
    SATIN_LUXURY("Luxury Interior Satin Finish (20L Bucket)", 115.0, "paint_satin_20l"),
    TEXCOTE_WEATHERPROOF("Textured Texcote Exterior Coat (20L Bucket)", 45.0, "paint_texcote_20l")
}

enum class PaintingPhase(val label: String, val shortHint: String) {
    WALL_SCREEDING_SANDING("Wall Screeding & Sanding", "POP putty 20kg, top-bond & wall sanding"),
    PRIMER_FIRST_COAT("Alkali Primer & Undercoat", "Undercoat sealer & masking protection"),
    FINAL_FINISH_GLOSS("Topcoat & Wood/Door Gloss", "2-coat finish paint, rollers & gloss doors")
}

data class PaintingConfig(
    val approach: PaintingApproach = PaintingApproach.FULL_SCREED_PRIMER_AND_PAINT,
    val finishGrade: PaintFinishGrade = PaintFinishGrade.SILK_WASHABLE,
    val coatsCount: Int = 2,
    val doorsAndFramesCount: Int = 6,
    val includeWallScreeding: Boolean = true,
    val includeGlossDoorsAndTrim: Boolean = true,
    val wastagePercent: Double = 8.0,
    val entries: List<DimensionEntry> = listOf(
        DimensionEntry(label = "Living & Dining Walls", width = 20.0, widthUnit = DimensionUnit.M, height = 3.0, heightUnit = DimensionUnit.M, quantity = 1),
        DimensionEntry(label = "Bedroom Walls", width = 14.0, widthUnit = DimensionUnit.M, height = 3.0, heightUnit = DimensionUnit.M, quantity = 3)
    ),
    val customPhases: Set<PaintingPhase> = emptySet(),
    val laborRateRule: LaborRateRule = LaborRateRule()
)

// --- Interlocking Pavers & Compound Kerbs Config ---
enum class InterlockStoneType(
    val label: String,
    val rateKey: String
) {
    STANDARD_60MM("60mm Walkway / Compound Interlock Stone (per m²)", "interlock_stone_60mm_sqm"),
    HEAVY_80MM("80mm Heavy SUV Driveway Paver (per m²)", "interlock_stone_80mm_sqm"),
    COMMERCIAL_100MM("100mm Estate / Truck Load Paver (per m²)", "interlock_stone_100mm_sqm"),
    STAMPED_CONCRETE_PAVING("In-Situ Stamped Pattern Concrete Paving (per m²)", "interlock_stone_80mm_sqm")
}

enum class InterlockPhase(val label: String, val shortHint: String) {
    SUBBASE_GRADING_COMPACTION("Grading, Hardcore & Compaction", "Site cut/fill, hardcore & mechanical compactor"),
    STONE_DUST_AND_LAYING("Stone Dust Bed & Paver Laying", "Granite stone dust screed & interlocking stones"),
    KERBS_GROUT_SEALING("Kerbs, Grouting & Edge Haunch", "Precast garden kerbs, cement haunch & brush-in sand")
}

data class InterlockConfig(
    val stoneType: InterlockStoneType = InterlockStoneType.HEAVY_80MM,
    val kerbLinearMeters: Double = 36.0,
    val includeGraniteHardcoreBase: Boolean = true,
    val includePrecastKerbsAndCementHaunch: Boolean = true,
    val includeVibroCompactorAndWash: Boolean = true,
    val wastagePercent: Double = 7.0,
    val entries: List<DimensionEntry> = listOf(
        DimensionEntry(label = "Main Driveway & Car Park", width = 12.0, widthUnit = DimensionUnit.M, height = 7.5, heightUnit = DimensionUnit.M, quantity = 1),
        DimensionEntry(label = "Side Walkway Apron", width = 16.0, widthUnit = DimensionUnit.M, height = 1.5, heightUnit = DimensionUnit.M, quantity = 1)
    ),
    val customPhases: Set<InterlockPhase> = emptySet(),
    val laborRateRule: LaborRateRule = LaborRateRule()
)

// --- Air Conditioning & Split Cooling Systems Config ---
enum class HvacInstallationScope(val label: String, val summary: String) {
    SUPPLY_AND_INSTALL_FULL(
        "Supply AC Units + Copper Piping + Full Install",
        "Complete split/standing inverter AC units, copper pipe runs, brackets, 20A isolators & vacuuming."
    ),
    PIPING_FIRST_FIX_ONLY(
        "Concealed Copper Piping & Drain Rough-In Only",
        "Chases walls before plastering to bury insulated copper lines, control cable & drain PVC."
    ),
    INSTALL_CLIENT_AC_AND_PIPING(
        "Install Client-Provided ACs (With Pipe Kit & Brackets)",
        "Mounts indoor/outdoor client AC units using fresh copper pipe kits, steel brackets & gas check."
    )
}

enum class HvacUnitCapacity(
    val label: String,
    val rateKey: String,
    val btuLabel: String
) {
    SPLIT_1_0_HP("1.0 HP Inverter Split Unit (Bedroom)", "hvac_split_1hp_unit", "9,000 BTU"),
    SPLIT_1_5_HP("1.5 HP Inverter Split Unit (Standard Room)", "hvac_split_1_5hp_unit", "12,000 BTU"),
    SPLIT_2_0_HP("2.0 HP Heavy Split Unit (Parlour / Large Room)", "hvac_split_2hp_unit", "18,000 BTU"),
    STANDING_3_0_HP("3.0 HP Floor-Standing Cabinet AC (Hall / Lounge)", "hvac_standing_3hp_unit", "24,000 BTU")
}

enum class HvacPhase(val label: String, val shortHint: String) {
    CONCEALED_PIPING_BRACKETS("Copper Piping & Wall Brackets", "Insulated copper line, drain pipe & condenser bracket"),
    INDOOR_OUTDOOR_MOUNTING("Indoor / Outdoor Unit Fixing", "AC unit mounting, flaring & 20A/32A isolator"),
    VACUUM_GAS_COMMISSIONING("Vacuuming, Gas & Test Run", "Pressure/vacuum check, R410A/R32 trim & cooling audit")
}

data class HvacAcConfig(
    val scope: HvacInstallationScope = HvacInstallationScope.SUPPLY_AND_INSTALL_FULL,
    val unitCapacity: HvacUnitCapacity = HvacUnitCapacity.SPLIT_1_5_HP,
    val unitsCount: Int = 3,
    val averagePipeRunMeters: Double = 6.0,
    val includeAvsSurgeAndIsolator: Boolean = true,
    val includeDrainPiping: Boolean = true,
    val customPhases: Set<HvacPhase> = emptySet(),
    val laborRateRule: LaborRateRule = LaborRateRule()
)

// --- Security CCTV, Electric Fence & Gate Automation Config ---
enum class SecuritySystemScope(val label: String, val summary: String) {
    CCTV_FULL_KIT(
        "HD / IP CCTV Camera Surveillance System",
        "Cameras, 4/8/16-CH DVR/NVR, 2TB surveillance HDD, Cat6/RG59 cable, PSU & remote phone setup."
    ),
    ELECTRIC_FENCE_PERIMETER(
        "High-Voltage Security Electric Fence Only",
        "Energizer unit, tension/intermediate fence poles, HT wire runs, warning signs, siren & earth pit."
    ),
    CCTV_AND_ELECTRIC_FENCE(
        "Combined CCTV Cameras + Perimeter Electric Fence",
        "Complete compound camera coverage PLUS energized anti-intrusion perimeter fence protection."
    ),
    GATE_AUTOMATION_AND_INTERCOM(
        "Sliding Gate Motor Automation + Video Intercom",
        "Heavy sliding gate motor rack, remote transmitters, safety photocell beam & video gate bell."
    )
}

enum class CctvChannelPack(
    val label: String,
    val defaultCameras: Int,
    val recorderRateKey: String
) {
    CH_4_STARTER("4-Channel Home Kit (Up to 4 Cameras)", 4, "sec_dvr_4ch_kit"),
    CH_8_HOME("8-Channel Standard Residence (Up to 8 Cameras)", 8, "sec_dvr_8ch_kit"),
    CH_16_COMMERCIAL("16-Channel Estate / Office (Up to 16 Cameras)", 12, "sec_dvr_16ch_kit")
}

enum class SecurityPhase(val label: String, val shortHint: String) {
    CONDUIT_CABLING_FENCE_POLES("Cabling & Perimeter Poles", "Cat6/RG59 conduit, fence poles & HT wire"),
    CAMERAS_DVR_ENERGIZER("Devices, DVR & Energizer", "Cameras, DVR/HDD, fence energizer or gate motor"),
    COMMISSIONING_PHONE_VIEW("Setup & Mobile Phone App", "Phone remote view, siren/beam test & UPS check")
}

data class SecurityCctvConfig(
    val scope: SecuritySystemScope = SecuritySystemScope.CCTV_AND_ELECTRIC_FENCE,
    val channelPack: CctvChannelPack = CctvChannelPack.CH_8_HOME,
    val cameraCount: Int = 6,
    val cableRunMeters: Double = 140.0,
    val fencePerimeterMeters: Double = 60.0,
    val includeMonitorAndBackupUps: Boolean = true,
    val includeRemotePhoneViewingSetup: Boolean = true,
    val customPhases: Set<SecurityPhase> = emptySet(),
    val laborRateRule: LaborRateRule = LaborRateRule()
)

// --- Maintenance & Repairs Section for Every Vertical ---
enum class MaintenanceUrgency(val label: String, val laborMultiplier: Double) {
    STANDARD("Normal Schedule (1-2 Days)", 1.0),
    URGENT_SAME_DAY("Emergency / Same-Day Call", 1.25)
}

data class MaintenanceTaskSpec(
    val id: String,
    val tradeType: TradeType,
    val title: String,
    val description: String,
    val defaultPartsPriceNgn: Double,
    val defaultLaborPerPointNgn: Double,
    val unitLabel: String
)

object MaintenanceCatalog {
    private val allTasks: List<MaintenanceTaskSpec> = listOf(
        // ALUMINUM
        MaintenanceTaskSpec("m_alum_rollers", TradeType.ALUMINUM, "Sliding Rollers, Track & Lock Overhaul", "Replace worn wheels, wool pile, handles & align sash", 9500.0, 8500.0, "window"),
        MaintenanceTaskSpec("m_alum_glass", TradeType.ALUMINUM, "Broken Glass Pane Replacement + Silicone", "Cut & glaze replacement 5mm glass with weather silicone", 19500.0, 10000.0, "pane"),
        MaintenanceTaskSpec("m_alum_net", TradeType.ALUMINUM, "Torn Mosquito Net Re-Meshing", "Strip old rubber bead & install fresh fiberglass net", 5500.0, 4500.0, "net frame"),
        MaintenanceTaskSpec("m_alum_hinge", TradeType.ALUMINUM, "Casement Friction Stay & Leak Resealing", "Replace rusted hinges/friction stays & waterproof perimeter", 8000.0, 7500.0, "sash"),

        // WELDING
        MaintenanceTaskSpec("m_weld_hinge", TradeType.WELDING, "Heavy Gate Hinge, Pin & Roller Re-Welding", "Cut seized hinges/bearings & reweld aligned gate pins", 14000.0, 18000.0, "gate"),
        MaintenanceTaskSpec("m_weld_patch", TradeType.WELDING, "Rusted Frame / Sheet Patching & Brace Repair", "Cut corroded metal sections & weld fresh mild steel patch", 22000.0, 20000.0, "section"),
        MaintenanceTaskSpec("m_weld_paint", TradeType.WELDING, "Wire-Brushing, Red Oxide & Gloss Repaint", "Remove rust scale, apply anti-rust primer & dual-coat finish", 18000.0, 16000.0, "unit"),
        MaintenanceTaskSpec("m_weld_lock", TradeType.WELDING, "Security Door Lockset & Burglary Reinforcement", "Replace faulty mortise lock & add extra anchorage bars", 16500.0, 12000.0, "door"),

        // BLOCKWORK
        MaintenanceTaskSpec("m_block_crack", TradeType.BLOCKWORK, "Structural Wall Crack Stitching & Patching", "V-cut hairline/settlement cracks, wire mesh & rich 1:3 mortar", 11000.0, 15000.0, "wall zone"),
        MaintenanceTaskSpec("m_block_damp", TradeType.BLOCKWORK, "Rising Damp Hacking & Waterproof Plaster", "Hack damp-damaged render, apply waterproofing & re-plaster", 24000.0, 22000.0, "wall zone"),
        MaintenanceTaskSpec("m_block_fence", TradeType.BLOCKWORK, "Fallen Fence / Coping Block Rebuilding", "Rebuild damaged courses with fresh 9\" blocks & coping", 28000.0, 18000.0, "bay"),
        MaintenanceTaskSpec("m_block_lintel", TradeType.BLOCKWORK, "Spalled Lintel / Pillar Concrete Rehab", "Treat exposed rebar, bonding slurry & rich granite repair", 19000.0, 20000.0, "point"),

        // IRON BENDING
        MaintenanceTaskSpec("m_iron_rust", TradeType.IRON_BENDING, "Corroded Column / Beam Rebar Descaling & Splice", "Chip spalled cover, wire-brush rusted rods, anti-rust coat & lap new Y12/Y16 splice", 18500.0, 16000.0, "column/beam"),
        MaintenanceTaskSpec("m_iron_starter", TradeType.IRON_BENDING, "Bent / Short Starter Bar Extension & Ring Welding", "Cut & tie/splice replacement Y12/Y16 starter bars & add dense Y8 shear stirrups", 14500.0, 13500.0, "column"),
        MaintenanceTaskSpec("m_iron_lintel", TradeType.IRON_BENDING, "Failed Window/Door Lintel Rebar Cage Rebuild", "Fabricate & tie 4-bar Y12 cage with 150mm Y8 stirrups over cracked window/door spans", 16000.0, 14000.0, "opening"),
        MaintenanceTaskSpec("m_iron_stair", TradeType.IRON_BENDING, "Decking / Cantilever Balustrade Steel Reinforcement", "Anchor drilled dowel rods into slab edge & bind cantilevered Y12/Y10 tie mat", 21000.0, 18000.0, "bay"),

        // ROOFING & WOOD
        MaintenanceTaskSpec("m_roof_leak", TradeType.ROOFING_WOOD, "Roof Sheet Leak Trace, Flashing & Silicone Seal", "Trace capillary leaks, fix apron flashing & drive EPDM screws", 14000.0, 16000.0, "roof zone"),
        MaintenanceTaskSpec("m_roof_fascia", TradeType.ROOFING_WOOD, "Decayed Fascia Board & Eaves Wood Replacement", "Remove rotten fascia/wall-plate & fit Solignum-treated timber", 18500.0, 14000.0, "length"),
        MaintenanceTaskSpec("m_roof_ridge", TradeType.ROOFING_WOOD, "Storm-Damaged Ridge Cap & Sheet Re-Fastening", "Re-anchor lifted sheets, replace torn ridge caps & valley tray", 21000.0, 17500.0, "bay"),
        MaintenanceTaskSpec("m_roof_termite", TradeType.ROOFING_WOOD, "Roof Void Anti-Termite Chemical Spraying", "Inspect ceiling trusses & apply Solignum/termite barrier treatment", 15000.0, 14000.0, "void zone"),
        MaintenanceTaskSpec("m_roof_formwork_brace", TradeType.ROOFING_WOOD, "Emergency Decking / Beam Formwork Re-Shoring & Wedge Fix", "Plumb sagging marine boards, add twin bamboo props & tighten 2×4 walers before pour", 16000.0, 15000.0, "bay"),

        // ELECTRICAL
        MaintenanceTaskSpec("m_elec_fault", TradeType.ELECTRICAL, "Partial Power Loss / Tripping Breaker Tracing", "Megger insulation check, trace neutral/earth fault & balance DB", 9500.0, 15000.0, "circuit"),
        MaintenanceTaskSpec("m_elec_db", TradeType.ELECTRICAL, "Burnt DB / Changeover / Breaker Replacement", "Replace burnt MCB, RCCB or changeover switch & tighten lugs", 26000.0, 18000.0, "panel"),
        MaintenanceTaskSpec("m_elec_sw", TradeType.ELECTRICAL, "Faulty Sockets, AC Spurs & Light Fittings Swap", "Replace burnt 13A/15A outlets, switches or LED panels", 6500.0, 4500.0, "point"),
        MaintenanceTaskSpec("m_elec_earth", TradeType.ELECTRICAL, "Earthing Resistance Check & Salt/Charcoal Refresh", "Re-condition copper earth pit to stop casing shock", 16000.0, 14000.0, "pit"),

        // PLUMBING
        MaintenanceTaskSpec("m_plumb_leak", TradeType.PLUMBING, "Concealed PPR / Wall Pipe Burst Detection & Weld", "Chase wall leak point, hot-fusion PPR sleeve & pressure test", 12000.0, 18000.0, "leak point"),
        MaintenanceTaskSpec("m_plumb_wc", TradeType.PLUMBING, "WC Flushing Syphon, Cistern & Mixer Servicing", "Replace cistern float valve, flexible hose, angle valve & wax seal", 13500.0, 9500.0, "fixture"),
        MaintenanceTaskSpec("m_plumb_pump", TradeType.PLUMBING, "Booster Pump, Float Switch & Tank Washing", "Disinfect overhead Geepee tank, service non-return valve & pump", 14500.0, 16500.0, "system"),
        MaintenanceTaskSpec("m_plumb_drain", TradeType.PLUMBING, "Blocked Waste Drain / Chamber Unblocking", "Rod & flush blocked 110mm/75mm inspection chamber lines", 7500.0, 15000.0, "line"),

        // SOLAR
        MaintenanceTaskSpec("m_solar_clean", TradeType.SOLAR, "PV Array Washing, Tilt Check & MC4 Inspection", "Clean dust/harmattan film off panels & inspect roof connectors", 5000.0, 14000.0, "array"),
        MaintenanceTaskSpec("m_solar_batt", TradeType.SOLAR, "Battery Equalization, Acid/BMS Health Audit", "Top-up tubular electrolyte / BMS cell balancing & lug torque", 8500.0, 16000.0, "bank"),
        MaintenanceTaskSpec("m_solar_diag", TradeType.SOLAR, "Inverter Fault Code / Surge Protection Servicing", "Check DC/AC SPD cartridges, cooling fans & MPPT charging", 18000.0, 20000.0, "inverter"),
        MaintenanceTaskSpec("m_solar_cable", TradeType.SOLAR, "Battery Lug Crimping & 25mm² Terminal Upgrade", "Replace overheated battery terminals & heat-shrink insulation", 11500.0, 12000.0, "bank"),

        // TILING
        MaintenanceTaskSpec("m_tile_hollow", TradeType.TILING, "Hollow / Popped Floor Tile Lifting & Re-Bed", "Carefully lift loose tiles, chisel old screed & reset with adhesive gum", 12500.0, 14000.0, "zone"),
        MaintenanceTaskSpec("m_tile_grout", TradeType.TILING, "Bathroom Tile Regrouting & Waterproof Silicone Seal", "Scrape darkened grout lines, apply waterproof white cement & seal joints", 7500.0, 9500.0, "bathroom"),
        MaintenanceTaskSpec("m_tile_crack", TradeType.TILING, "Cracked Porcelain Slab Cut-Out & Replacement", "Diamond-cut damaged tile cleanly without cracking neighbours & fit new slab", 16000.0, 12000.0, "tile"),
        MaintenanceTaskSpec("m_tile_trim", TradeType.TILING, "Stair Nosing / Edge Trim & Threshold Re-Fixing", "Replace bent aluminum edge trims & level marble door thresholds", 9500.0, 10000.0, "edge"),

        // P.O.P.
        MaintenanceTaskSpec("m_pop_leak", TradeType.POP, "Water-Stained / Sagging P.O.P. Patch & Recasting", "Cut moisture-damaged section, re-anchor hangers & cast fresh POP blend", 16500.0, 18000.0, "zone"),
        MaintenanceTaskSpec("m_pop_crack", TradeType.POP, "Ceiling Joint Hairline Crack Tape & Skim Coat", "Open ceiling hairline cracks, fiber-tape joints & sand smooth for paint", 8500.0, 11000.0, "room"),
        MaintenanceTaskSpec("m_pop_cornice", TradeType.POP, "Broken Perimeter Cornice & Center Dome Molding", "Cast matching cornice profile lengths & blend invisible joints", 13000.0, 14500.0, "room"),
        MaintenanceTaskSpec("m_pop_light", TradeType.POP, "Spotlight Cutouts & Cove Rope-Light Trough Modification", "Core clean recessed LED holes & rebuild crooked cove LED lips", 7000.0, 12000.0, "room"),

        // PAINTING
        MaintenanceTaskSpec("m_paint_damp", TradeType.PAINTING, "Peeling Damp Wall Scrape, Anti-Damp Seal & Repaint", "Scrape blistered paint, treat damp stain w/ sealer, rescreed & apply 2 coats", 18500.0, 14500.0, "wall zone"),
        MaintenanceTaskSpec("m_paint_room", TradeType.PAINTING, "Full Room Touch-Up & Fresh 2-Coat Refresh", "Fill nail holes/hairline cracks, sand & roll fresh emulsion/silk coat", 24000.0, 16000.0, "room"),
        MaintenanceTaskSpec("m_paint_ext", TradeType.PAINTING, "Exterior Fence / Facade Algae Wash & Texcote Refresh", "Wire-brush green algae/dirt, primer seal & fresh exterior coat", 28000.0, 18000.0, "elevation"),
        MaintenanceTaskSpec("m_paint_door", TradeType.PAINTING, "Door, Frame & Burglary Wood/Metal Gloss Repaint", "Sand peeling enamel, prime bare spots & brush fresh gloss oil paint", 9500.0, 7500.0, "door"),

        // INTERLOCK
        MaintenanceTaskSpec("m_interlock_sink", TradeType.INTERLOCK, "Sunken Driveway Paver Lifting, Re-Compaction & Reset", "Lift settled paving stones, ram fresh granite/stone dust bed & relay level", 16000.0, 19500.0, "zone"),
        MaintenanceTaskSpec("m_interlock_kerb", TradeType.INTERLOCK, "Broken Precast Kerb & Edge Haunch Replacement", "Remove cracked edge kerbs & bed new kerbs in rich cement mortar", 14500.0, 12000.0, "length"),
        MaintenanceTaskSpec("m_interlock_weed", TradeType.INTERLOCK, "Compound Pressure Wash, Weed Clearing & Sand Re-Grout", "Wash oil/moss stains, clear weeds & sweep dry polymer/sharp sand into joints", 9000.0, 15000.0, "compound"),
        MaintenanceTaskSpec("m_interlock_drain", TradeType.INTERLOCK, "Drainage Fall Re-Grading Near Gate & Soakaway Grate", "Re-slope flat pooling patches toward compound channel drain", 17000.0, 21000.0, "zone"),

        // HVAC / AC
        MaintenanceTaskSpec("m_hvac_service", TradeType.HVAC_AC, "Split AC Deep Chemical Wash, Drain Flush & Filter Clean", "Pressure-wash indoor evaporator & outdoor condenser fins + clear blocked drain", 4500.0, 12000.0, "AC unit"),
        MaintenanceTaskSpec("m_hvac_gas", TradeType.HVAC_AC, "R410A / R32 Refrigerant Leak Trace, Flare & Gas Top-Up", "Soap/nitrogen test leaking flare nuts, re-flare copper pipe & recharge cooling gas", 19500.0, 15000.0, "AC unit"),
        MaintenanceTaskSpec("m_hvac_cap", TradeType.HVAC_AC, "Faulty Outdoor Compressor Capacitor / Contactor Swap", "Replace weak dual capacitor or burnt contactor stopping outdoor unit start", 14000.0, 11000.0, "AC unit"),
        MaintenanceTaskSpec("m_hvac_relocate", TradeType.HVAC_AC, "AC Uninstall, Flush & Relocate to New Wall/Room", "Pump down gas safely, unmount brackets, run copper pipe & recommission", 18000.0, 24000.0, "AC unit"),

        // SECURITY / CCTV
        MaintenanceTaskSpec("m_sec_cam", TradeType.SECURITY_CCTV, "Faulty Camera / Balun / PSU Replacement & Re-Focus", "Replace dead CCTV camera, BNC/DC balun or 12V power box & clean lens", 18500.0, 11000.0, "camera"),
        MaintenanceTaskSpec("m_sec_hdd", TradeType.SECURITY_CCTV, "DVR Hard Drive Swap & Mobile App Re-Connection", "Replace clicking 2TB HDD, format recording schedule & sync phones", 42000.0, 12000.0, "recorder"),
        MaintenanceTaskSpec("m_sec_fence", TradeType.SECURITY_CCTV, "Electric Fence False-Alarm Short Trace & HT Wire Tension", "Replace broken insulators, cut tree branches touching wires & tension springs", 11500.0, 16000.0, "zone"),
        MaintenanceTaskSpec("m_sec_gate", TradeType.SECURITY_CCTV, "Gate Motor Limit Switch, Gear Rack & Remote Programming", "Realign nylon/steel gear rack, replace limit sensor & code fresh remotes", 16000.0, 18000.0, "gate"),

        // EXCAVATION & CONCRETE
        MaintenanceTaskSpec("m_excav_sink", TradeType.EXCAVATION_CONCRETE, "Settled Oversite / Driveway Subbase Excavation & Re-Pour", "Break settled concrete slab, compact fresh granite hardcore & cast 1:2:4 slab", 26000.0, 18000.0, "bay"),
        MaintenanceTaskSpec("m_excav_drain", TradeType.EXCAVATION_CONCRETE, "Compound Storm-Drain Trench Clearing & Concrete Lining", "Excavate silted compound trench, lay blinding & cast concrete gutter invert", 14500.0, 15000.0, "bay"),
        MaintenanceTaskSpec("m_excav_underpin", TradeType.EXCAVATION_CONCRETE, "Undermined Wall Footing Pit Digging & Concrete Underpinning", "Excavate safely in alternate bays & pour rich 1:2:4 granite underpinning pad", 24000.0, 22000.0, "pit"),
        MaintenanceTaskSpec("m_excav_pump", TradeType.EXCAVATION_CONCRETE, "Waterlogged Trench Dewatering & Gravel Backfill", "Pump out groundwater seepage, lay crushed granite bedding & stabilize base", 12000.0, 16000.0, "trench"),

        // PLASTERING
        MaintenanceTaskSpec("m_plaster_hollow", TradeType.PLASTERING, "Hollow / Delaminated Wall Plaster Hacking & Re-Render", "Chip loose drummed render back to blockwork, wet wall & apply rich 1:4 plaster", 11000.0, 14500.0, "wall zone"),
        MaintenanceTaskSpec("m_plaster_bead", TradeType.PLASTERING, "Chipped Pillar / Reveal Corner Bead Reset & Skim", "Install galvanized corner bead plumb & dress reveal edge with sharp/plaster sand", 7500.0, 9500.0, "corner"),
        MaintenanceTaskSpec("m_plaster_tyrolean", TradeType.PLASTERING, "Flaking Exterior Tyrolean / Facade Render Patch", "Wire-brush chalky exterior patch, apply bonding coat & re-spray Tyrolean", 16500.0, 13000.0, "elevation"),
        MaintenanceTaskSpec("m_plaster_waterproof", TradeType.PLASTERING, "Bathroom / Fence Rising-Damp Waterproof Render Repair", "Apply cementitious waterproofing additive into 1:4 smooth exterior/wetwall coat", 18000.0, 15000.0, "wall zone"),

        // CABINETRY & JOINERY
        MaintenanceTaskSpec("m_cab_hinge", TradeType.CABINETRY_JOINERY, "Sagging Cabinet Door / Soft-Close Hinge & Drawer Slide Swap", "Replace stripped concealed hinges, soft-close pistons or telescopic drawer runners", 12500.0, 9500.0, "unit"),
        MaintenanceTaskSpec("m_cab_swollen", TradeType.CABINETRY_JOINERY, "Water-Swollen Under-Sink Kitchen Carcass Board Replacement", "Strip swollen MDF kickboard/sink cabinet & rebuild with 18mm marine ply", 32000.0, 22000.0, "bay"),
        MaintenanceTaskSpec("m_cab_door", TradeType.CABINETRY_JOINERY, "Jammed Wooden Door Planing, Hinge & Mortise Lock Swap", "Trim rubbing door leaf, pack loose hinge screws & fit fresh lever lockset", 16500.0, 12000.0, "door"),
        MaintenanceTaskSpec("m_cab_edge", TradeType.CABINETRY_JOINERY, "Peeling PVC Edge Tape & Wardrobe Rail Re-Anchoring", "Hot-press fresh 2mm PVC edge banding & reinforce heavy hanging rail brackets", 9000.0, 8500.0, "cabinet"),

        // GLASS & SHOWER CUBICLES
        MaintenanceTaskSpec("m_glass_seal", TradeType.GLASS_CUBICLES, "Leaking Shower Cubicle Silicone Strip & Water Barrier Swap", "Strip mouldy bottom sweep/magnetic seals, scrub track & apply anti-fungal silicone", 12000.0, 11000.0, "cubicle"),
        MaintenanceTaskSpec("m_glass_hinge", TradeType.GLASS_CUBICLES, "Dropped Frameless Glass Door Hinge / Patch Fitting Re-Align", "Replace worn SS304 wall-to-glass hinge gaskets & plumb swinging glass leaf", 24000.0, 15000.0, "door"),
        MaintenanceTaskSpec("m_glass_pane", TradeType.GLASS_CUBICLES, "Shattered 10mm/12mm Tempered Balustrade / Shower Panel Swap", "Site laser re-template & fit replacement factory-toughened safety glass panel", 68000.0, 22000.0, "panel"),
        MaintenanceTaskSpec("m_glass_spigot", TradeType.GLASS_CUBICLES, "Loose Balcony Glass Spigot / Handrail Anchor Tightening", "Re-anchor SS304 floor spigots with chemical resin bolts & rubber shims", 16000.0, 14000.0, "bay"),

        // SMART HOME & ACCESS
        MaintenanceTaskSpec("m_smart_fence", TradeType.SMART_ACCESS, "Electric Fence Energizer Battery & Short-Circuit Repair", "Replace weak 12V energizer backup battery, faulty HT jumper & broken bobbins", 22000.0, 15000.0, "zone"),
        MaintenanceTaskSpec("m_smart_gate", TradeType.SMART_ACCESS, "Automated Gate Motor PCB, Limit Sensor & Remote Servicing", "Clean gear rack, replace tripped photocell/limit switch & pair new remotes", 24000.0, 18000.0, "gate"),
        MaintenanceTaskSpec("m_smart_lock", TradeType.SMART_ACCESS, "Biometric Smart Door Lock Mortise & Sensor Servicing", "Realign striker plate, refresh fingerprint module & replace backup cylinder", 18000.0, 14000.0, "door"),
        MaintenanceTaskSpec("m_smart_switch", TradeType.SMART_ACCESS, "Offline Smart WiFi Switch / Video Bell Reset & Neutral Fix", "Stabilize neutral wire feed, upgrade smart capacitor & pair to home WiFi", 14500.0, 11000.0, "point"),

        // BOREHOLE & WATER TREATMENT
        MaintenanceTaskSpec("m_bore_pump", TradeType.BOREHOLE_WATER, "Burnt Submersible Pump Pulling, Replacement & Control Box Swap", "Hoist submersible pump up riser pipe, fit new pump/capacitor box & test yield", 95000.0, 45000.0, "borehole"),
        MaintenanceTaskSpec("m_bore_flush", TradeType.BOREHOLE_WATER, "Silted / Low-Yield Borehole Compressor Air-Lift Flushing", "Lower air hose & flush mud/sand silt out of borehole screen for clear flow", 15000.0, 65000.0, "borehole"),
        MaintenanceTaskSpec("m_bore_media", TradeType.BOREHOLE_WATER, "Water Treatment Plant Filter Media & UV Lamp Replacement", "Backwash FRP tanks, replace exhausted activated carbon/sand media & UV bulb", 65000.0, 28000.0, "plant"),
        MaintenanceTaskSpec("m_bore_stand", TradeType.BOREHOLE_WATER, "Rusted Overhead Tank Stanchion Welding Brace & Repaint", "Wire-brush rust scale, weld gusset braces & coat with anti-rust Red Oxide", 24000.0, 22000.0, "stand"),

        // SCAFFOLDING & EQUIPMENT RENTAL
        MaintenanceTaskSpec("m_scaff_brace", TradeType.SCAFFOLD_RENTAL, "Damaged Scaffold Cross-Brace / Base Jack Replacement", "Swap bent H-frame pins/braces & plumb adjustable screw jacks safely", 9500.0, 12000.0, "bay"),
        MaintenanceTaskSpec("m_scaff_mixer", TradeType.SCAFFOLD_RENTAL, "Site Concrete Mixer Belt, Starter & Drum Bearing Service", "Replace worn V-belt, grease drum bearings & service diesel/petrol engine", 18000.0, 16000.0, "machine"),
        MaintenanceTaskSpec("m_scaff_poker", TradeType.SCAFFOLD_RENTAL, "Concrete Poker Vibrator Flexible Shaft & Head Repair", "Swap seized vibrator poker needle or flexible drive cable", 22000.0, 14000.0, "unit"),
        MaintenanceTaskSpec("m_scaff_plank", TradeType.SCAFFOLD_RENTAL, "Catwalk Plank Locking Hook & Guardrail Safety Refit", "Weld/bolt loose galvanized plank hooks & fit toe-board rails", 11000.0, 10000.0, "set"),

        // LANDSCAPING & HORTICULTURE
        MaintenanceTaskSpec("m_land_lawn", TradeType.LANDSCAPING, "Patchy / Flooded Lawn Re-Leveling, Topdressing & Turf Patch", "Fill settled lawn hollows with rich topsoil/manure & lay fresh carpet grass rolls", 18500.0, 14000.0, "zone"),
        MaintenanceTaskSpec("m_land_prune", TradeType.LANDSCAPING, "Overgrown Palms, Hedges & Organic Fertilizer Feeding", "Prune tall palm fronds, shear hedges crisp & apply NPK/organic compost dressing", 12000.0, 16000.0, "compound"),
        MaintenanceTaskSpec("m_land_light", TradeType.LANDSCAPING, "Faulty Outdoor Garden Bollard Light & Underground Cable Repair", "Replace water-damaged LED bollard fitting & resin-seal IP67 underground joints", 24000.0, 14000.0, "point"),
        MaintenanceTaskSpec("m_land_sprink", TradeType.LANDSCAPING, "Blocked Pop-Up Sprinkler Nozzle & Drip Line Overhaul", "Flush clogged irrigation zones, swap cracked pop-up heads & calibrate timer", 11500.0, 13500.0, "zone"),

        // ARCHITECTURE & DESIGN REVISIONS
        MaintenanceTaskSpec("m_arch_asbuilt", TradeType.ARCHITECTURE, "As-Built Floor Plan Measurement & CAD Redraw", "Laser-measure completed/remodeled spaces & produce clean updated CAD drawings", 18000.0, 55000.0, "floor"),
        MaintenanceTaskSpec("m_arch_remodel", TradeType.ARCHITECTURE, "Renovation Partition Redesign & Facade Elevation Update", "Draft interior wall remodeling options, updated 3D facade & window schedule", 22000.0, 65000.0, "zone"),
        MaintenanceTaskSpec("m_arch_approval", TradeType.ARCHITECTURE, "Development Control / Town Planning Query Revision Set", "Update setback, parking or fire-exit annotations & reprint sealed approval sets", 25000.0, 45000.0, "set"),
        MaintenanceTaskSpec("m_arch_visit", TradeType.ARCHITECTURE, "Architect Periodic Site Design Compliance Inspection", "Compare on-site openings, ceiling drops & finishes against approved drawings", 8000.0, 35000.0, "visit"),

        // SITE ENGINEER & DEVELOPMENT REHABILITATION QA
        MaintenanceTaskSpec("m_eng_audit", TradeType.SITE_ENGINEERING, "Structural Crack / Settlement Assessment & Method Statement", "Inspect beam/slab/column cracks, deflection check & issue repair specification", 15000.0, 60000.0, "building"),
        MaintenanceTaskSpec("m_eng_ndt", TradeType.SITE_ENGINEERING, "Schmidt Hammer Rebound & Rebar Cover NDT Structural Check", "Non-destructive concrete strength test across columns/slabs & test report", 35000.0, 55000.0, "zone"),
        MaintenanceTaskSpec("m_eng_snag", TradeType.SITE_ENGINEERING, "Renovation Contractor QA Supervision & Valuation Sign-Off", "Verify repair mix ratios, waterproofing & certify contractor stage payment", 10000.0, 40000.0, "visit"),
        MaintenanceTaskSpec("m_eng_asbuilt", TradeType.SITE_ENGINEERING, "Post-Repair Structural Verification & Completion Certificate", "Final load-path inspection, drainage fall sign-off & COREN QA close-out log", 18000.0, 50000.0, "building"),

        // LAND SURVEYING & GEOTECH VERIFICATION
        MaintenanceTaskSpec("m_surv_repeg", TradeType.SURVEY_GEOTECH, "Missing Boundary Beacon Re-Establishment & Pegging", "Trace registered coordinates with RTK/Total Station & cast new corner beacons", 22000.0, 45000.0, "beacon"),
        MaintenanceTaskSpec("m_surv_chart", TradeType.SURVEY_GEOTECH, "Survey Plan Charting Check & Land Registry Verification", "Verify coordinates against state surveyor-general chart for setback/acquisition status", 18000.0, 40000.0, "plot"),
        MaintenanceTaskSpec("m_surv_drain", TradeType.SURVEY_GEOTECH, "Compound Flood Level / Spot-Height Re-Survey", "Measure finished ground levels & produce cut/fill stormwater drainage profile", 12000.0, 48000.0, "zone"),
        MaintenanceTaskSpec("m_surv_soil", TradeType.SURVEY_GEOTECH, "Additional Foundation Bearing CPT / Hand Auger Check", "Spot soil check prior to adding a storey extension or heavy retaining wall", 45000.0, 55000.0, "point")
    )

    fun tasksForTrade(tradeType: TradeType): List<MaintenanceTaskSpec> {
        return allTasks.filter { it.tradeType == tradeType }
    }

    fun defaultSelectedIds(tradeType: TradeType): Set<String> {
        return tasksForTrade(tradeType).take(2).map { it.id }.toSet()
    }
}

data class MaintenanceConfig(
    val selectedTaskIds: Set<String> = emptySet(),
    val unitsOrPointsCount: Int = 2,
    val urgency: MaintenanceUrgency = MaintenanceUrgency.STANDARD,
    val includeReplacementParts: Boolean = true,
    val faultDescription: String = ""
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
    val unitPrice: Double,
    val stageOrder: Int = 1,
    val stageName: String = "",
    val sellerUserId: String? = null,
    val sellerName: String? = null,
    val sellerShopNumber: String? = null,
    val sellerProductUid: String? = null,
    val isPriceNegotiable: Boolean? = null,
    val sellerRating: Double? = null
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

enum class QuoteDraftingMode(
    val shortLabel: String,
    val title: String,
    val subtitle: String
) {
    AUTO(
        shortLabel = "Auto",
        title = "Auto Calculator",
        subtitle = "Smart site formulas estimate materials, stages & labor from sizes"
    ),
    MANUAL(
        shortLabel = "Manual",
        title = "Manual Entry",
        subtitle = "Type your own workmanship, materials & service rows freely"
    )
}

data class ManualDraftRow(
    val id: String = UUID.randomUUID().toString(),
    val category: LineItemCategory,
    val name: String = "",
    val specification: String = "",
    val quantity: Double = 1.0,
    val unit: String = "unit",
    val unitPrice: Double = 0.0,
    val stageOrder: Int = 1,
    val stageName: String = "",
    val sellerUserId: String? = null,
    val sellerName: String? = null,
    val sellerShopNumber: String? = null,
    val sellerProductUid: String? = null,
    val isPriceNegotiable: Boolean? = null,
    val sellerRating: Double? = null
) {
    val totalPrice: Double get() = quantity.coerceAtLeast(0.0) * unitPrice.coerceAtLeast(0.0)
}

fun applyManualUnitPrice(row: ManualDraftRow, newUnitPrice: Double): ManualDraftRow {
    return row.copy(unitPrice = newUnitPrice.coerceAtLeast(0.0))
}

fun applyManualTotalPrice(row: ManualDraftRow, newTotalPrice: Double): ManualDraftRow {
    val safeTotal = newTotalPrice.coerceAtLeast(0.0)
    val effectiveQty = if (row.quantity > 0.0) row.quantity else 1.0
    return row.copy(quantity = effectiveQty, unitPrice = safeTotal / effectiveQty)
}

data class ManualCardBlueprint(
    val category: LineItemCategory,
    val cardTitle: String,
    val cardSubtitle: String,
    val addButtonLabel: String,
    val defaultUnit: String,
    val namePlaceholder: String,
    val specPlaceholder: String,
    val defaultStageOrder: Int,
    val defaultStageName: String
)

fun manualCardBlueprintsFor(
    tradeType: TradeType,
    executionMode: QuoteExecutionMode,
    workCategory: QuoteWorkCategory
): List<ManualCardBlueprint> {
    val isLaborOnly = executionMode == QuoteExecutionMode.LABOR_ONLY
    val isMaint = workCategory == QuoteWorkCategory.MAINTENANCE || executionMode == QuoteExecutionMode.MAINTENANCE

    val laborTitle = when (tradeType) {
        TradeType.ALUMINUM -> "Aluminum Fabrication & Installation Workmanship"
        TradeType.WELDING -> "Welding Fabrication & Site Fixing Workmanship"
        TradeType.BLOCKWORK -> "Mason, Diggers & Concrete Workmanship"
        TradeType.IRON_BENDING -> "Iron Bender Cut, Bend & Tie Workmanship"
        TradeType.ROOFING_WOOD -> "Carpentry, Truss & Formwork Workmanship"
        TradeType.EXCAVATION_CONCRETE -> "Excavation, Blinding & Concrete Pour Workmanship"
        TradeType.PLASTERING -> "Wall Plastering & Rendering Mason Workmanship"
        TradeType.PAINTING -> "Wall Screeding, Primer & Painting Workmanship"
        TradeType.CABINETRY_JOINERY -> "Cabinetry, Door Hanging & Joinery Workmanship"
        TradeType.GLASS_CUBICLES -> "Tempered Glass & Shower Cubicle Workmanship"
        TradeType.ELECTRICAL -> "Electrical Wiring, DB & Testing Workmanship"
        TradeType.PLUMBING -> "Plumbing Piping & Fixture Workmanship"
        TradeType.BOREHOLE_WATER -> "Borehole Drilling, Pump & Plant Workmanship"
        TradeType.SOLAR -> "Solar Array, Inverter & Earthing Workmanship"
        TradeType.TILING -> "Tiling, Screeding & Grouting Workmanship"
        TradeType.POP -> "P.O.P. Casting & Ceiling Workmanship"
        TradeType.INTERLOCK -> "Interlock Grading, Laying & Kerb Workmanship"
        TradeType.LANDSCAPING -> "Soil Grading, Lawn Turfing & Garden Workmanship"
        TradeType.HVAC_AC -> "AC Piping, Mounting & Gas Commissioning Workmanship"
        TradeType.SECURITY_CCTV -> "CCTV Camera & DVR Surveillance Workmanship"
        TradeType.SMART_ACCESS -> "Electric Fence, Gate Motor & Smart Access Workmanship"
        TradeType.SCAFFOLD_RENTAL -> "Scaffold Rigging, Strike & Machine Operator Pay"
        TradeType.ARCHITECTURE -> "Architectural Design, CAD Drafting & 3D Supervision Fees"
        TradeType.SITE_ENGINEERING -> "Site Engineering Supervision, QA & Valuation Fees"
        TradeType.SURVEY_GEOTECH -> "Land Surveying, Beacon Setting & Geotech Field Crew Fees"
    }
    val laborSpecHint = when (tradeType) {
        TradeType.BLOCKWORK -> "e.g. Laying 9\" blocks per 150 lot, trench digging, or plastering m²"
        TradeType.IRON_BENDING -> "e.g. Column Y12/Y8 cage tying or beam stirrup bending per meter/length"
        TradeType.ROOFING_WOOD -> "e.g. Timber/steel truss framing, marine-board decking boxing, or sheet laying"
        TradeType.EXCAVATION_CONCRETE -> "e.g. Site clearing, trench digging per m, or slab casting per m³"
        TradeType.PLASTERING -> "e.g. Internal/external 12mm sand-cement plastering or Tyrolean spray per m²"
        TradeType.PAINTING -> "e.g. Wall POP screeding, primer & 2 coats emulsion/silk per m² or room"
        TradeType.CABINETRY_JOINERY -> "e.g. Kitchen cabinet carcass assembly, door hanging & quartz fitting"
        TradeType.GLASS_CUBICLES -> "e.g. Laser templating, spigot bolting & frameless glass sealing"
        TradeType.ELECTRICAL -> "e.g. First-fix piping, cable drawing & DB dressing per point"
        TradeType.PLUMBING -> "e.g. PPR hot/cold piping, soakaway drain & WC fitting"
        TradeType.BOREHOLE_WATER -> "e.g. Rotary boring rig crew, pump lowering & treatment plant hookup"
        TradeType.SOLAR -> "e.g. Roof rail mounting, inverter commissioning & DC earthing"
        TradeType.INTERLOCK -> "e.g. Compound compaction, stone dust bed & paving per m²"
        TradeType.LANDSCAPING -> "e.g. Topsoil leveling, carpet grass laying & bollard light installation"
        TradeType.HVAC_AC -> "e.g. Concealed copper pipe run, AC mounting & vacuum charge per unit"
        TradeType.SECURITY_CCTV -> "e.g. Camera cabling, DVR phone sync & UPS backup setup"
        TradeType.SMART_ACCESS -> "e.g. Fence pole drilling, gate rack welding & biometric lock programming"
        TradeType.SCAFFOLD_RENTAL -> "e.g. Erecting/striking H-frame scaffold sets & running concrete mixer"
        TradeType.ARCHITECTURE -> "e.g. 2D floor plans per m², CAD working drawings, 3D views & ARCON seal"
        TradeType.SITE_ENGINEERING -> "e.g. Weekly site supervision, rebar QA checks & valuation certificates"
        TradeType.SURVEY_GEOTECH -> "e.g. Perimeter RTK survey per plot, red-copy charting & CPT soil points"
        else -> if (isMaint) "e.g. Fault tracing, dismantling & repair labor" else "e.g. Workshop fabrication & site fixing crew"
    }
    val laborUnit = when (tradeType) {
        TradeType.BLOCKWORK -> "lot"
        TradeType.IRON_BENDING -> "length"
        TradeType.ROOFING_WOOD, TradeType.PLASTERING, TradeType.PAINTING, TradeType.TILING, TradeType.POP, TradeType.INTERLOCK, TradeType.GLASS_CUBICLES, TradeType.LANDSCAPING, TradeType.ARCHITECTURE -> "m²"
        TradeType.EXCAVATION_CONCRETE -> "m³"
        TradeType.ELECTRICAL, TradeType.PLUMBING, TradeType.SECURITY_CCTV, TradeType.SMART_ACCESS -> "point"
        TradeType.SOLAR, TradeType.BOREHOLE_WATER -> "system"
        TradeType.ALUMINUM, TradeType.WELDING, TradeType.HVAC_AC, TradeType.CABINETRY_JOINERY -> "unit"
        TradeType.SCAFFOLD_RENTAL -> "set"
        TradeType.SITE_ENGINEERING -> "visit"
        TradeType.SURVEY_GEOTECH -> "plot"
    }
    val laborNameHint = when (tradeType) {
        TradeType.BLOCKWORK -> "e.g. Bricklayer Block Laying (Per 150 Blocks)"
        TradeType.IRON_BENDING -> "e.g. Lintel & Column Rebar Tying"
        TradeType.ROOFING_WOOD -> "e.g. Carpentry / Steel Truss Framing / Formwork"
        TradeType.EXCAVATION_CONCRETE -> "e.g. Trench Excavation & Decking Concrete Cast"
        TradeType.PLASTERING -> "e.g. Internal & External Wall Plastering"
        TradeType.PAINTING -> "e.g. Interior Wall Screeding & 2-Coat Silk Paint"
        TradeType.CABINETRY_JOINERY -> "e.g. Fitted Kitchen Cabinet Fabrication & Install"
        TradeType.GLASS_CUBICLES -> "e.g. Frameless Shower Cubicle & Balustrade Fitting"
        TradeType.ELECTRICAL -> "e.g. Point-by-Point House Wiring"
        TradeType.PLUMBING -> "e.g. Bathroom PPR & Sanitary Installation"
        TradeType.BOREHOLE_WATER -> "e.g. 60m Borehole Drilling, Pump & Filtration Hookup"
        TradeType.SOLAR -> "e.g. Hybrid Inverter & Array Installation"
        TradeType.ALUMINUM -> "e.g. Sliding Window Fabrication & Fixing"
        TradeType.WELDING -> "e.g. Gate Welding & Site Anchoring"
        TradeType.TILING -> "e.g. Floor Screeding & Porcelain Tiling"
        TradeType.POP -> "e.g. Cast POP Ceiling Molding"
        TradeType.INTERLOCK -> "e.g. Driveway Interlock Paving & Kerb Laying"
        TradeType.LANDSCAPING -> "e.g. Compound Grass Turfing, Palms & Garden Lights"
        TradeType.HVAC_AC -> "e.g. Split AC Copper Piping & Commissioning"
        TradeType.SECURITY_CCTV -> "e.g. 8-CH HD CCTV & Remote Phone Setup"
        TradeType.SMART_ACCESS -> "e.g. Electric Fence + Gate Motor + Biometric Lock"
        TradeType.SCAFFOLD_RENTAL -> "e.g. 14-Day H-Frame Scaffold & Mixer Hire"
        TradeType.ARCHITECTURE -> "e.g. Complete Duplex Architectural Design & Working Drawings"
        TradeType.SITE_ENGINEERING -> "e.g. Weekly Resident/Visiting Site Engineer QA Supervision"
        TradeType.SURVEY_GEOTECH -> "e.g. Beacon Boundary Survey & CPT Soil Bearing Investigation"
    }

    val materialsTitle = when {
        isLaborOnly -> "Minor Consumables & Fixings (Optional)"
        tradeType == TradeType.ALUMINUM -> "Aluminum Profiles, Glass, Net & Hardware"
        tradeType == TradeType.WELDING -> "Steel Pipes, Sheets, Electrodes & Paint"
        tradeType == TradeType.BLOCKWORK -> "Blocks, Cement, Sharp Sand & Granite"
        tradeType == TradeType.IRON_BENDING -> "Y10/Y12/Y16/Y20 Rebar, Y8 Rings & Binding Wire"
        tradeType == TradeType.ROOFING_WOOD -> "Timber / Steel Trusses, Marine Boards & Roof Sheets"
        tradeType == TradeType.EXCAVATION_CONCRETE -> "Cement Bags, Granite, Sharp Sand, Hardcore & DPM"
        tradeType == TradeType.PLASTERING -> "Cement Bags, Plaster Sand, Corner Beads & Tyrolean"
        tradeType == TradeType.PAINTING -> "Paint Buckets (20L), POP Putty, Primer & Rollers"
        tradeType == TradeType.CABINETRY_JOINERY -> "18mm MDF/HDF Boards, Edge Tape, Hinges & Runners"
        tradeType == TradeType.GLASS_CUBICLES -> "10/12mm Tempered Glass, Spigots, Hinges & Silicone"
        tradeType == TradeType.ELECTRICAL -> "PVC Pipes, Copper Cables, DB Box & Switches"
        tradeType == TradeType.PLUMBING -> "PPR / PVC Pipes, Fittings, Tank, Pump & WCs"
        tradeType == TradeType.BOREHOLE_WATER -> "PVC Casing, Submersible Pump, Tank, Stanchion & Filters"
        tradeType == TradeType.SOLAR -> "Inverter, Batteries, Solar Panels, Rails & Breakers"
        tradeType == TradeType.TILING -> "Porcelain / Wall Tiles, Cement, Gum & Grout"
        tradeType == TradeType.POP -> "40kg POP Bags, Filasse Fiber, Channels & Boards"
        tradeType == TradeType.INTERLOCK -> "Interlock Stones (m²), Stone Dust, Kerbs & Cement"
        tradeType == TradeType.LANDSCAPING -> "Topsoil, Carpet Grass, Palms, Bollard Lights & Sprinklers"
        tradeType == TradeType.HVAC_AC -> "AC Units, Insulated Copper Pipes, Brackets & Isolators"
        tradeType == TradeType.SECURITY_CCTV -> "Cameras, DVR/NVR, Surveillance HDD, Cable & UPS"
        tradeType == TradeType.SMART_ACCESS -> "Fence Energizer, Poles, Gate Motor, Smart Locks & Switches"
        tradeType == TradeType.SCAFFOLD_RENTAL -> "H-Frame Sets, Catwalk Planks, Acrow Props & Mixers"
        tradeType == TradeType.ARCHITECTURE -> "Blueprint Printing, A1/A3 Sets, 3D Renders & ARCON Stamp"
        tradeType == TradeType.SITE_ENGINEERING -> "Lab Concrete Cube Tests, Slump/NDT Kits & Site Logs"
        tradeType == TradeType.SURVEY_GEOTECH -> "Concrete Beacons, Charting Fees, CPT Rigs & Soil Lab Tests"
        else -> "Materials & Supplies"
    }
    val materialsUnit = when (tradeType) {
        TradeType.BLOCKWORK -> "blocks"
        TradeType.IRON_BENDING, TradeType.ROOFING_WOOD -> "lengths"
        TradeType.EXCAVATION_CONCRETE, TradeType.PLASTERING, TradeType.POP -> "bags"
        TradeType.PAINTING -> "buckets"
        TradeType.CABINETRY_JOINERY -> "sheets"
        TradeType.GLASS_CUBICLES, TradeType.INTERLOCK, TradeType.LANDSCAPING -> "m²"
        TradeType.ELECTRICAL -> "coils"
        TradeType.TILING -> "cartons"
        TradeType.HVAC_AC, TradeType.BOREHOLE_WATER -> "meters"
        TradeType.SECURITY_CCTV, TradeType.SMART_ACCESS -> "units"
        TradeType.SCAFFOLD_RENTAL -> "days"
        TradeType.ARCHITECTURE, TradeType.SITE_ENGINEERING -> "sets"
        TradeType.SURVEY_GEOTECH -> "points"
        else -> "pcs"
    }
    val materialsNameHint = when (tradeType) {
        TradeType.ALUMINUM -> "e.g. Heavy 1.2mm Aluminum Outer Frame 6.4m"
        TradeType.WELDING -> "e.g. 40×40mm Square Pipe 6m"
        TradeType.BLOCKWORK -> "e.g. 9-Inch Vibrated Blocks"
        TradeType.IRON_BENDING -> "e.g. Y12 High-Yield Iron Rod 12m"
        TradeType.ROOFING_WOOD -> "e.g. 2×6 Hardwood Timber / Steel C-Channel 6m"
        TradeType.EXCAVATION_CONCRETE -> "e.g. Portland Cement 50kg & Crushed Granite Tonne"
        TradeType.PLASTERING -> "e.g. Screened Smooth Plaster Sand & Cement"
        TradeType.PAINTING -> "e.g. Silk Washable Paint 20L Bucket"
        TradeType.CABINETRY_JOINERY -> "e.g. 18mm High-Gloss HDF Board (4ft×8ft)"
        TradeType.GLASS_CUBICLES -> "e.g. 12mm Clear Tempered Safety Glass (m²)"
        TradeType.ELECTRICAL -> "e.g. 2.5mm² Nigerian Copper Cable Coil"
        TradeType.PLUMBING -> "e.g. PN20 PPR Pipe 25mm + Brass Fittings"
        TradeType.BOREHOLE_WATER -> "e.g. 1.5HP Submersible Pump & FRP Filtration Kit"
        TradeType.SOLAR -> "e.g. 5kVA Hybrid Inverter + 5kWh Lithium"
        TradeType.TILING -> "e.g. 60×60cm Porcelain Floor Tile Carton"
        TradeType.POP -> "e.g. Original 40kg POP Casting Powder"
        TradeType.INTERLOCK -> "e.g. 80mm Heavy Driveway Interlock Stones"
        TradeType.LANDSCAPING -> "e.g. Natural Port Harcourt Carpet Grass (m²)"
        TradeType.HVAC_AC -> "e.g. 1.5HP Inverter Split AC / Copper Pipe Kit"
        TradeType.SECURITY_CCTV -> "e.g. 8-CH HD CCTV Kit + 2TB Surveillance HDD"
        TradeType.SMART_ACCESS -> "e.g. Sliding Gate Motor + Electric Fence Energizer"
        TradeType.SCAFFOLD_RENTAL -> "e.g. H-Frame Scaffold Set (Daily Rental Rate)"
        TradeType.ARCHITECTURE -> "e.g. A1 Approval Blueprint Sets + 4K 3D Renders"
        TradeType.SITE_ENGINEERING -> "e.g. Concrete Cube Crushing Lab Batch & Test Log"
        TradeType.SURVEY_GEOTECH -> "e.g. Cast Concrete Beacons & 2.5T CPT Soil Report"
    }

    val stageNames = manualStageNamesFor(tradeType, workCategory)
    return listOf(
        ManualCardBlueprint(
            category = LineItemCategory.LABOR,
            cardTitle = laborTitle,
            cardSubtitle = "Enter gang fees, per-block/per-point/per-m² charges or stage workmanship",
            addButtonLabel = "Add Workmanship Row",
            defaultUnit = laborUnit,
            namePlaceholder = laborNameHint,
            specPlaceholder = laborSpecHint,
            defaultStageOrder = 1,
            defaultStageName = stageNames.first
        ),
        ManualCardBlueprint(
            category = LineItemCategory.MATERIAL,
            cardTitle = materialsTitle,
            cardSubtitle = if (isLaborOnly) {
                "Optional small consumables (silicone, nails, wire, electrodes) if supplied by you"
            } else {
                "Enter materials & hardware manually or pick saved Market Rates"
            },
            addButtonLabel = if (isLaborOnly) "Add Consumable Row" else "Add Material Row",
            defaultUnit = materialsUnit,
            namePlaceholder = materialsNameHint,
            specPlaceholder = "Size, gauge, brand or specification note",
            defaultStageOrder = 1,
            defaultStageName = stageNames.first
        ),
        ManualCardBlueprint(
            category = LineItemCategory.SERVICE,
            cardTitle = "Site Services, Equipment & Extras",
            cardSubtitle = "Scaffolding hire, inspections, testing, hacking, delivery prep or extra visits",
            addButtonLabel = "Add Service Row",
            defaultUnit = "service",
            namePlaceholder = "e.g. Scaffolding Hire / Pressure Test / QA Visit",
            specPlaceholder = "Scope or hire duration note",
            defaultStageOrder = 0,
            defaultStageName = "Optional Site & Engineering Services"
        ),
        ManualCardBlueprint(
            category = LineItemCategory.DAMAGES_PLUS,
            cardTitle = "Wastage Buffer (+) & Deductions (-)",
            cardSubtitle = "Add breakage/offcut buffers (+) or agreed client discounts (-)",
            addButtonLabel = "Add Adjustment Row",
            defaultUnit = "lot",
            namePlaceholder = "e.g. Block Breakage Buffer or Client Discount",
            specPlaceholder = "Reason for addition or deduction",
            defaultStageOrder = 2,
            defaultStageName = stageNames.second
        )
    )
}

fun manualStageNamesFor(tradeType: TradeType, workCategory: QuoteWorkCategory): Triple<String, String, String> {
    if (workCategory == QuoteWorkCategory.MAINTENANCE) {
        return Triple(
            "Inspection & Fault Isolation",
            "Repairs, Parts & Replacement",
            "Testing, Cleanup & Handover"
        )
    }
    return when (tradeType) {
        TradeType.ALUMINUM -> Triple("Site Measurement & Profile Cutting", "Frame Assembly, Glazing & Netting", "Site Installation & Sealing")
        TradeType.WELDING -> Triple("Steel Cutting & Main Framing", "Infill Welding, Cladding & Grinding", "Site Fixing & Anti-Rust Finish")
        TradeType.BLOCKWORK -> Triple("Setting Out, Digging & Footing", "Block Laying, Columns & Lintels", "Plastering & Handover")
        TradeType.IRON_BENDING -> Triple("Cutting Schedule & Stirrup Bending", "Column & Footing Cage Tying", "Lintel, Beam & Decking Fixing")
        TradeType.ROOFING_WOOD -> Triple("Timber / Steel / Formwork Prep", "Truss Erection / Shuttering Boxing", "Roof Covering & Handover")
        TradeType.EXCAVATION_CONCRETE -> Triple("Site Clearing & Trench Digging", "Footing Blinding & Hardcore/DPM", "Slab Concrete Pour & Curing")
        TradeType.PLASTERING -> Triple("Wall Wetting, Prep & Corner Beads", "Base Sand-Cement Render Coat", "Smooth Float / Tyrolean Finish")
        TradeType.PAINTING -> Triple("Wall Screeding & Sanding", "Alkali Primer & Undercoat", "Topcoat Painting & Doors Gloss")
        TradeType.CABINETRY_JOINERY -> Triple("Board Cutting & Carcass Assembly", "Edge Taping, Hinges & Slides", "Site Fitting, Doors & Countertop")
        TradeType.GLASS_CUBICLES -> Triple("Laser Template & Factory Temper", "Tempered Panels & Channel Fit", "Stainless Hardware, Seal & Test")
        TradeType.ELECTRICAL -> Triple("First-Fix Conduit Piping", "Cable Drawing & DB Installation", "Switches, Fittings & Megger Test")
        TradeType.PLUMBING -> Triple("Piping Rough-In & Drainage", "Pressure Test & Tank Setup", "Sanitary Wares & Commissioning")
        TradeType.BOREHOLE_WATER -> Triple("Survey, Rotary Drilling & Casing", "Pump Installation & Bore Flushing", "Tank Stanchion & Water Treatment")
        TradeType.SOLAR -> Triple("Roof Array Mounting & Wiring", "Inverter, Battery & SPD Setup", "Earthing, Load Test & Handover")
        TradeType.TILING -> Triple("Floor Screeding & Waterproofing", "Tile Setting & Perimeter Cuts", "Grouting, Trims & Polishing")
        TradeType.POP -> Triple("Datum Leveling & Suspension Prep", "POP Casting / Board Installation", "Jointing, Lighting Cutouts & Sanding")
        TradeType.INTERLOCK -> Triple("Compound Grading & Compaction", "Stone Dust & Paver Laying", "Precast Kerbs & Joint Sand Sealing")
        TradeType.LANDSCAPING -> Triple("Soil Grading, Manure & Edging", "Carpet Grass & Palm Planting", "Bollard Lights & Sprinkler Setup")
        TradeType.HVAC_AC -> Triple("Concealed Copper Piping & Brackets", "AC Indoor & Outdoor Mounting", "Vacuuming, Gas Check & Test Run")
        TradeType.SECURITY_CCTV -> Triple("CCTV Cabling & Conduit Runs", "Cameras, DVR & HDD Setup", "Mobile App Live-View & UPS Test")
        TradeType.SMART_ACCESS -> Triple("Fence Poles & Conduits Prep", "Energizer, Gate Motor & Locks", "App Control Pairing & Safety Test")
        TradeType.SCAFFOLD_RENTAL -> Triple("Equipment Delivery & Rigging", "Active Site Hire Period", "Safe Dismantle & Return Haulage")
        TradeType.ARCHITECTURE -> Triple("Site Brief & 2D Concept Floor Plans", "Working CAD & Structural/MEP Coordination", "3D Renders, ARCON Approval & Site Visits")
        TradeType.SITE_ENGINEERING -> Triple("Setting-Out, Trench & Foundation QA", "Superstructure Rebar & Concrete Cube Tests", "MEP Snag Audits, Valuations & Sign-Off")
        TradeType.SURVEY_GEOTECH -> Triple("Site Clearing, RTK/Total Station & Beacons", "Geotechnical CPT / Soil Bearing Sounding", "Red-Copy Charting & Foundation Report")
    }
}

fun defaultManualRowsFor(
    tradeType: TradeType,
    executionMode: QuoteExecutionMode,
    workCategory: QuoteWorkCategory
): List<ManualDraftRow> {
    val blueprints = manualCardBlueprintsFor(tradeType, executionMode, workCategory)
    val stages = manualStageNamesFor(tradeType, workCategory)
    val laborBp = blueprints.first { it.category == LineItemCategory.LABOR }
    val matBp = blueprints.first { it.category == LineItemCategory.MATERIAL }
    val rows = mutableListOf<ManualDraftRow>()
    if (executionMode != QuoteExecutionMode.MATERIALS_ONLY) {
        rows.add(
            ManualDraftRow(
                category = LineItemCategory.LABOR,
                name = "${tradeType.shortTitle} Workmanship",
                specification = if (workCategory == QuoteWorkCategory.MAINTENANCE) "Repair & servicing workmanship" else "Skilled craft & site execution",
                quantity = 1.0,
                unit = laborBp.defaultUnit,
                unitPrice = 0.0,
                stageOrder = 1,
                stageName = stages.first
            )
        )
    }
    if (executionMode != QuoteExecutionMode.LABOR_ONLY) {
        rows.add(
            ManualDraftRow(
                category = LineItemCategory.MATERIAL,
                name = "",
                specification = "",
                quantity = 1.0,
                unit = matBp.defaultUnit,
                unitPrice = 0.0,
                stageOrder = 1,
                stageName = stages.first
            )
        )
    }
    return rows
}

data class CalculatedQuoteDraft(
    val tradeType: TradeType,
    val executionMode: QuoteExecutionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
    val workCategory: QuoteWorkCategory = QuoteWorkCategory.CONSTRUCTION,
    val draftingMode: QuoteDraftingMode = QuoteDraftingMode.AUTO,
    val scopeSummary: String,
    val dimensionSummary: String,
    val lineItems: List<LineItemDraft>,
    val stages: List<StageEstimateDraft>,
    val workerCount: Int,
    val laborFee: Double,
    val logisticsFee: Double,
    val blockDamageSummary: BlockDamageSummary? = null,
    val clientSuppliedChecklist: List<String> = emptyList()
) {
    val materialsSubtotal: Double
        get() = lineItems.filter { it.category == LineItemCategory.MATERIAL }.sumOf { it.totalPrice }
    val servicesSubtotal: Double
        get() = lineItems.filter { it.category == LineItemCategory.SERVICE }.sumOf { it.totalPrice }
    val itemizedLaborSubtotal: Double
        get() = lineItems.filter { it.category == LineItemCategory.LABOR }.sumOf { it.totalPrice }
    val damagesPlusTotal: Double
        get() = lineItems.filter { it.category == LineItemCategory.DAMAGES_PLUS }.sumOf { it.totalPrice }
    val damagesMinusTotal: Double
        get() = lineItems.filter { it.category == LineItemCategory.DAMAGES_MINUS }.sumOf { it.totalPrice }
    val damagesNetAdjustment: Double
        get() = damagesPlusTotal - damagesMinusTotal
    val effectiveLaborFee: Double
        get() = if (lineItems.any { it.category == LineItemCategory.LABOR }) itemizedLaborSubtotal else laborFee
    val grandTotal: Double
        get() = (materialsSubtotal + servicesSubtotal + damagesNetAdjustment + effectiveLaborFee + logisticsFee).coerceAtLeast(0.0)
}
