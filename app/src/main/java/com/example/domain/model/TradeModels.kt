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

enum class QuoteExecutionMode(
    val shortLabel: String,
    val title: String,
    val subtitle: String
) {
    FULL_SUPPLY_AND_WORK(
        shortLabel = "Full Supply",
        title = "Materials + Labor",
        subtitle = "Full bill of materials, consumables & workmanship"
    ),
    LABOR_ONLY(
        shortLabel = "Labor Only",
        title = "Client Supplies Materials",
        subtitle = "Detailed Nigerian workmanship schedule + materials readiness checklist"
    ),
    MAINTENANCE(
        shortLabel = "Maintenance",
        title = "Repairs & Servicing",
        subtitle = "Fault diagnostics, servicing checklist & optional spare parts"
    )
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
        subtitle = "Foundation, superstructure, +/- damages & plaster",
        defaultWorkers = 4
    ),
    ROOFING_WOOD(
        title = "Woodwork & Roofing",
        shortTitle = "Roof & Wood",
        subtitle = "Timber trusses, purlins, noggins & roofing sheets",
        defaultWorkers = 4
    ),
    ELECTRICAL(
        title = "Electrical Installations",
        shortTitle = "Electrical",
        subtitle = "Conduit piping, wiring, DB panels, earthing & fittings",
        defaultWorkers = 2
    ),
    PLUMBING(
        title = "Plumbing & Waterworks",
        shortTitle = "Plumbing",
        subtitle = "PPR piping, drainage, sanitary wares, tanks & pumps",
        defaultWorkers = 2
    ),
    SOLAR(
        title = "Solar & Inverter Systems",
        shortTitle = "Solar & Power",
        subtitle = "Inverters, lithium/tubular batteries, PV panels & SPD",
        defaultWorkers = 2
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
    val standardLengthMeters: Double = 6.4,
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
    val standardLengthMeters: Double = 6.0,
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
    val trenchWidth: Double = 675.0,
    val trenchWidthUnit: DimensionUnit = DimensionUnit.MM,
    val settingOutIncluded: Boolean = true,
    val superstructureHeight: Double = 3.0,
    val superstructureHeightUnit: DimensionUnit = DimensionUnit.M,
    val openingsDeductionSqM: Double = 18.0,
    val plusDamagesPercent: Double = 8.0,
    val minusDamagesPercent: Double = 3.0,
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
    val standardTimberLengthMeters: Double = 3.66,
    val wastagePercent: Double = 10.0
)

// --- Electrical Installations Config (Nigerian Standard) ---
enum class ElectricalApproach(val label: String, val summary: String) {
    FULL_FIRST_AND_SECOND_FIX(
        "Complete Conduit + Wiring + DB + Fittings",
        "Covers pipe chiseling/conduit, Coleman/Cutix cables, DB panel, changeover/earthing, and all switches/lights."
    ),
    CONCEALED_CONDUIT_PIPING_ONLY(
        "First-Fix Pipework & Knockout Boxes Only",
        "Decking/wall chasing with 20mm/25mm PVC pipes, couplers, boxes & draw wire before plastering."
    ),
    SURFACE_TRUNKING_OR_REWIRING(
        "Surface PVC Trunking / Complete Rewiring",
        "Surface mini-trunking wiring or full cable replacement with Schneider/Hager DB & surge protection."
    )
}

enum class ElectricalBuildingPreset(
    val label: String,
    val defaultRooms: Int,
    val defaultLightingPoints: Int,
    val defaultSockets13A: Int,
    val defaultAcWaterHeater15A: Int
) {
    TWO_BEDROOM_FLAT("2-Bedroom Flat", 4, 16, 14, 4),
    THREE_BEDROOM_BUNGALOW("3-Bedroom Bungalow", 6, 24, 22, 6),
    FOUR_BEDROOM_DUPLEX("4-Bedroom Duplex", 9, 38, 32, 9),
    SHOP_OR_OFFICE_SUITE("Commercial Office / Suite", 3, 18, 16, 4)
}

enum class ElectricalPhase(val label: String, val dbWaysLabel: String, val feederMultiplier: Double) {
    SINGLE_PHASE("Single-Phase (6/8-Way DB)", "8-Way Single-Phase DB", 1.0),
    THREE_PHASE("Three-Phase (12/18-Way TPN DB)", "12-Way Three-Phase TPN DB", 1.65)
}

enum class NigerianCableTier(val label: String, val rateMultiplier: Double) {
    COLEMAN_CUTIX_ORIGINAL("Original Coleman / Cutix / Nigerchin", 1.0),
    COMMERCIAL_STANDARD("Verified Standard Nigerian Coil", 0.86)
}

data class ElectricalConfig(
    val approach: ElectricalApproach = ElectricalApproach.FULL_FIRST_AND_SECOND_FIX,
    val buildingPreset: ElectricalBuildingPreset = ElectricalBuildingPreset.THREE_BEDROOM_BUNGALOW,
    val phase: ElectricalPhase = ElectricalPhase.SINGLE_PHASE,
    val cableTier: NigerianCableTier = NigerianCableTier.COLEMAN_CUTIX_ORIGINAL,
    val lightingPoints: Int = 24,
    val socketPoints13A: Int = 22,
    val heavyPointsAcHeaterCooker: Int = 6,
    val includeCopperEarthingAndSurge: Boolean = true,
    val includeChangeoverSwitch: Boolean = true
)

// --- Plumbing & Waterworks Config (Nigerian Standard) ---
enum class PlumbingApproach(val label: String, val summary: String) {
    FULL_FIRST_AND_SECOND_FIX(
        "Full First-Fix Piping + Sanitary Wares + Tank",
        "Cold/hot PPR piping, PVC soil/waste lines, WC/basins/mixers, Geepee tank, 1HP booster pump & inspection chambers."
    ),
    FIRST_FIX_ROUGH_IN_ONLY(
        "First-Fix Rough-In Piping & Pressure Test Only",
        "Wall/slab chasing, PN20 PPR hot/cold distribution, PVC drainage stacks, brass valves & pressure testing."
    ),
    SECOND_FIX_SANITARY_AND_TANK(
        "Second-Fix Wares, Overhead Tank & Booster Pump",
        "Installation & sealing of WCs, washbasins, heaters, overhead tank, pump float switch & tap mixers."
    )
}

enum class PlumbingPipeGrade(val label: String, val rateMultiplier: Double) {
    GERMAN_BLUE_PPR_PN20("German Blue / Wavin PPR (PN20 Heavy)", 1.0),
    STANDARD_PPR_NIGERIAN("Standard Green PPR + Tiger PVC", 0.84)
}

enum class TankCapacityOption(val label: String, val priceMultiplier: Double) {
    GEEPEE_1500L("1,500L Geepee / Storex Tank", 0.85),
    GEEPEE_2000L("2,000L Geepee / Storex Tank", 1.0),
    GEEPEE_3000L("3,000L Twin/Heavy Overhead Tank", 1.38)
}

data class PlumbingConfig(
    val approach: PlumbingApproach = PlumbingApproach.FULL_FIRST_AND_SECOND_FIX,
    val pipeGrade: PlumbingPipeGrade = PlumbingPipeGrade.GERMAN_BLUE_PPR_PN20,
    val bathroomsCount: Int = 3,
    val kitchensAndUtilityCount: Int = 1,
    val storeysCount: Int = 1,
    val tankCapacity: TankCapacityOption = TankCapacityOption.GEEPEE_2000L,
    val includeOverheadTankAndPump: Boolean = true,
    val includeWaterHeaters: Boolean = true,
    val includeSepticTieInAndChambers: Boolean = true
)

// --- Solar & Inverter Installations Config (Nigerian Market) ---
enum class SolarApproach(val label: String, val summary: String) {
    COMPLETE_HYBRID_SOLAR_SYSTEM(
        "Complete Solar + Hybrid Inverter + Battery Bank",
        "Turnkey PV panels, aluminum roof rails, hybrid inverter, battery bank, DC/AC SPD breakers & earthing."
    ),
    INVERTER_BATTERY_BACKUP_ONLY(
        "Inverter + Battery Backup (NEPA/Gen Charging Only)",
        "No solar panels or roof rails; equips inverter, battery bank, AC changeover, breaker & surge protection."
    ),
    SOLAR_PANEL_ARRAY_UPGRADE(
        "Solar Array + MPPT Upgrade (Existing Inverter)",
        "Adds monocrystalline panels, roof mounting rails, 6mm² twin PV cable & DC surge breaker to existing backup."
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
    TUBULAR_220AH_12V("Tubular Wet-Cell 220Ah 12V (Luminous/Genus)", "220Ah 12V Tubular", "solar_battery_tubular_220ah"),
    LIFEPO4_5KWH_48V("LiFePO4 Lithium Wall/Rack 5kWh (Felicity/SRNE)", "5kWh LiFePO4 Lithium", "solar_battery_lithium_5kwh")
}

enum class SolarPanelWattage(val label: String, val watts: Int, val rateKey: String) {
    MONO_450W("450W Mono Half-Cut (Jinko/Canadian)", 450, "solar_panel_450w"),
    MONO_550W("550W Monocrystalline (N-Type / Bifacial)", 550, "solar_panel_550w")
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
    val includeSteelBatteryRack: Boolean = true
)

// --- Maintenance & Repairs Section for Every Vertical ---
enum class MaintenanceUrgency(val label: String, val laborMultiplier: Double) {
    STANDARD("Scheduled (48h)", 1.0),
    URGENT_SAME_DAY("Urgent Same-Day", 1.25)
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

        // ROOFING & WOOD
        MaintenanceTaskSpec("m_roof_leak", TradeType.ROOFING_WOOD, "Roof Sheet Leak Trace, Flashing & Silicone Seal", "Trace capillary leaks, fix apron flashing & drive EPDM screws", 14000.0, 16000.0, "roof zone"),
        MaintenanceTaskSpec("m_roof_fascia", TradeType.ROOFING_WOOD, "Decayed Fascia Board & Eaves Wood Replacement", "Remove rotten fascia/wall-plate & fit Solignum-treated timber", 18500.0, 14000.0, "length"),
        MaintenanceTaskSpec("m_roof_ridge", TradeType.ROOFING_WOOD, "Storm-Damaged Ridge Cap & Sheet Re-Fastening", "Re-anchor lifted sheets, replace torn ridge caps & valley tray", 21000.0, 17500.0, "bay"),
        MaintenanceTaskSpec("m_roof_termite", TradeType.ROOFING_WOOD, "Roof Void Anti-Termite Chemical Spraying", "Inspect ceiling trusses & apply Solignum/termite barrier treatment", 15000.0, 14000.0, "void zone"),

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
        MaintenanceTaskSpec("m_solar_cable", TradeType.SOLAR, "Battery Lug Crimping & 25mm² Terminal Upgrade", "Replace overheated battery terminals & heat-shrink insulation", 11500.0, 12000.0, "bank")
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
    val stageName: String = ""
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
    val executionMode: QuoteExecutionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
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
        get() = if (itemizedLaborSubtotal > 0.0) itemizedLaborSubtotal else laborFee
    val grandTotal: Double
        get() = (materialsSubtotal + servicesSubtotal + damagesNetAdjustment + effectiveLaborFee + logisticsFee).coerceAtLeast(0.0)
}
