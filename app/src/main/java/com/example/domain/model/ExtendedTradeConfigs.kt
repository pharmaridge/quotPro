// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.domain.model

// --- 1. Excavation, Foundation & Concrete Casting Config ---
enum class ExcavationScope(val label: String, val summary: String) {
    SUBSTRUCTURE_FULL(
        "Site Clear + Digging + Blinding + Oversite",
        "Complete substructure preparation: clearing, trench excavation, 1:3:6 blinding, hardcore, DPM & oversite concrete slab."
    ),
    TRENCH_AND_FOOTING_ONLY(
        "Trench Digging & Foundation Footing Cast",
        "Centerline trench excavation, bottom compaction & 1:3:6/1:2:4 foundation concrete footing pour."
    ),
    DECKING_SLAB_CASTING(
        "Decking Slab & Staircase Concrete Pour",
        "Grade C20 (1:2:4) structural slab/column casting with cement, sharp sand, granite, mixer & poker vibrator hire."
    )
}

enum class ExcavationConcreteMix(val label: String, val cementPerCumBags: Double, val sandRatioFactor: Double, val graniteRatioFactor: Double) {
    C15_1_3_6("Grade C15 (1:3:6) Mass Blinding", 4.6, 0.50, 0.90),
    C20_1_2_4("Grade C20 (1:2:4) Structural Mix", 6.8, 0.44, 0.88)
}

enum class ExcavationPhase(val label: String, val shortHint: String) {
    SITE_CLEARING_SETTING_OUT("Clearing & Profile Pegs", "Bush clearing, topsoil strip & setting out"),
    TRENCH_EXCAVATION("Trench Digging", "Centerline excavation to bearing stratum"),
    BLINDING_FOOTING_CAST("Footing Concrete", "1:3:6 blinding & foundation concrete pour"),
    OVERSITE_SLAB_DECKING("Oversite / Decking Cast", "Hardcore, DPM nylon & concrete slab cast")
}

data class ExcavationConcreteConfig(
    val scope: ExcavationScope = ExcavationScope.SUBSTRUCTURE_FULL,
    val concreteMix: ExcavationConcreteMix = ExcavationConcreteMix.C20_1_2_4,
    val siteClearingAreaSqM: Double = 220.0,
    val trenchCenterLineMeters: Double = 68.0,
    val trenchWidthMeters: Double = 0.675,
    val trenchDepthMeters: Double = 0.90,
    val slabAreaSqM: Double = 120.0,
    val slabThicknessMm: Double = 150.0,
    val includeHardcoreAndDpm: Boolean = true,
    val includeMixerAndVibratorHire: Boolean = true,
    val wastagePercent: Double = 8.0,
    val customPhases: Set<ExcavationPhase> = emptySet(),
    val laborRateRule: LaborRateRule = LaborRateRule()
)

// --- 2. Plastering & Wall Rendering Config ---
enum class PlasteringScope(val label: String, val summary: String) {
    INTERNAL_AND_EXTERNAL(
        "Internal + External Two-Face Plastering",
        "Full inside and outside sand-cement rendering with sharp/plaster sand, corner beads & sponge float finish."
    ),
    INTERNAL_WALLS_ONLY(
        "Internal Rooms Only",
        "Smooth internal room wall plastering ready for POP screeding and primer."
    ),
    EXTERNAL_TYROLEAN_FACADE(
        "External Render + Textured Tyrolean",
        "Rich waterproof exterior rendering finished with sprayed Tyrolean coat."
    )
}

enum class PlasterThicknessSpec(val label: String, val thicknessMeters: Double) {
    MM_12_STANDARD("12mm Standard Plaster Coat", 0.012),
    MM_15_THICK("15mm Plumb Leveling Coat", 0.015),
    MM_20_HEAVY("20mm Heavy Exterior Coat", 0.020)
}

enum class PlasterMixGrade(val label: String, val bagsPerCubMeter: Double) {
    RATIO_1_5_STANDARD("1:5 Standard Smooth Render", 5.8),
    RATIO_1_4_RICH("1:4 Rich Waterproof Render", 7.2)
}

enum class PlasteringPhase(val label: String, val shortHint: String) {
    SURFACE_PREP_BULLSEYE("Prep & Plumb Dots", "Hack mortar snots, wet wall & corner beads"),
    SCRATCH_BASE_COAT("Base Render Coat", "Cement-sand dubbing out & straightedge rule"),
    FINAL_SMOOTH_RENDER("Sponge / Tyrolean Finish", "Smooth float dressing or Tyrolean spray")
}

data class PlasteringConfig(
    val scope: PlasteringScope = PlasteringScope.INTERNAL_AND_EXTERNAL,
    val thickness: PlasterThicknessSpec = PlasterThicknessSpec.MM_12_STANDARD,
    val mixGrade: PlasterMixGrade = PlasterMixGrade.RATIO_1_5_STANDARD,
    val entries: List<DimensionEntry> = listOf(
        DimensionEntry(label = "Main Walls", width = 12.0, widthUnit = DimensionUnit.M, height = 3.0, heightUnit = DimensionUnit.M, quantity = 6)
    ),
    val deductOpeningsPercent: Double = 12.0,
    val includeCornerBeadsAndMesh: Boolean = true,
    val includeWaterproofAdditive: Boolean = false,
    val wastagePercent: Double = 8.0,
    val customPhases: Set<PlasteringPhase> = emptySet(),
    val laborRateRule: LaborRateRule = LaborRateRule()
)

// --- 3. Furniture & Kitchen Cabinetry (Joinery) Config ---
enum class CabinetryScope(val label: String, val summary: String) {
    KITCHEN_CABINETS(
        "Fitted Kitchen Cabinets (Upper + Base)",
        "18mm water-resistant HDF/marine carcasses, high-gloss doors, edge banding, soft-close hinges & drawer runners."
    ),
    WARDROBE_UNITS(
        "Built-In Bedroom Wardrobes",
        "Full-height fitted wardrobes with hanging rails, shelf partitions, drawers & soft-close hinges."
    ),
    PANEL_FLUSH_DOORS(
        "Internal Flush & Panel Wooden Doors",
        "Precision hung HDF/hardwood door slabs, hardwood frames, architraves & mortise locksets."
    ),
    TV_CONSOLE_VANITY(
        "TV Consoles & Bathroom Vanities",
        "Floating media wall units and moisture-resistant vanity cabinets with drawer slides."
    )
}

enum class CabinetBoardGrade(val label: String, val rateKey: String) {
    MDF_MELAMINE_18MM("18mm High-Gloss / Melamine MDF", "cab_mdf_board_4x8"),
    HDF_LAMINATED_18MM("18mm Water-Resistant HDF Board", "cab_hdf_board_4x8"),
    MARINE_PLY_18MM("18mm Marine Plywood + Formica", "cab_marine_ply_4x8"),
    SOLID_HARDWOOD_DOORS("Seasoned Iroko / Mahogany Joinery", "cab_hardwood_door_slab")
}

enum class CabinetryPhase(val label: String, val shortHint: String) {
    CARCASS_BOARD_CUTTING("Board Cut & Carcass", "4x8 MDF/HDF/Marine sheets & carcass assembly"),
    EDGE_TAPING_HARDWARE("Edge Tape & Hinges", "PVC edge banding, soft-close hinges & runners"),
    SITE_FITTING_COUNTERTOP("Site Install & Finish", "Plumb wall anchoring, doors & quartz/trim")
}

data class CabinetryJoineryConfig(
    val scope: CabinetryScope = CabinetryScope.KITCHEN_CABINETS,
    val boardGrade: CabinetBoardGrade = CabinetBoardGrade.HDF_LAMINATED_18MM,
    val unitCount: Int = 1,
    val linearRunMeters: Double = 4.8,
    val doorLeafCount: Int = 4,
    val includeSoftCloseHardware: Boolean = true,
    val includeQuartzCountertop: Boolean = false,
    val wastagePercent: Double = 10.0,
    val customPhases: Set<CabinetryPhase> = emptySet(),
    val laborRateRule: LaborRateRule = LaborRateRule()
)

// --- 4. Glass & Shower Cubicles / Frameless Works Config ---
enum class GlassCubiclesScope(val label: String, val summary: String) {
    FRAMELESS_SHOWER_CUBICLE(
        "Frameless Tempered Shower Cubicle",
        "10mm toughened safety glass panels, 304 stainless wall hinges, door seal strips & silicone waterproofing."
    ),
    STAIR_BALCONY_BALUSTRADE(
        "Tempered Glass Stair / Balcony Balustrade",
        "12mm tempered/laminated balustrade panels mounted on heavy stainless spigots or aluminum U-channel + handrail."
    ),
    SPIDER_GLASS_FACADE(
        "Structural Spider Glass Facade",
        "Heavy architectural tempered/laminated storefront glazing with stainless spider fittings & structural silicone."
    ),
    OFFICE_FRAMELESS_PARTITION(
        "Frameless Glass Office Partition & Door",
        "10mm/12mm clear or frosted acoustic partitions with U-channel, floor spring & patch fittings."
    )
}

enum class TemperedGlassSpec(val label: String, val rateKey: String) {
    TEMPERED_10MM_CLEAR("10mm Clear Toughened Glass", "glass_tempered_10mm_sqm"),
    TEMPERED_12MM_CLEAR("12mm Heavy Clear Toughened Glass", "glass_tempered_12mm_sqm"),
    TEMPERED_12MM_TINTED("12mm Smoked / Frosted Toughened", "glass_tempered_12mm_sqm"),
    LAMINATED_13_52MM("13.52mm Toughened Laminated Safety", "glass_laminated_135mm_sqm")
}

enum class GlassHardwareFinish(val label: String, val priceMultiplier: Double) {
    SS304_BRUSHED_SILVER("SS304 Brushed Stainless", 1.0),
    MATTE_BLACK_ARCHITECTURAL("Matte Black Architectural", 1.15),
    BRUSHED_GOLD_LUXURY("Brushed Gold Luxury", 1.25)
}

enum class GlassCubiclesPhase(val label: String, val shortHint: String) {
    SITE_LASER_TEMPLATE("Template & Glass Order", "Laser plumb templating & factory tempering"),
    TEMPERED_GLASS_SUPPLY("Glass Panels & Channels", "Toughened glass panes, spigots & U-channels"),
    SPIGOTS_HARDWARE_SEAL("Hinges, Seal & Handover", "Shower hinges, patch locks & silicone seals")
}

data class GlassCubiclesConfig(
    val scope: GlassCubiclesScope = GlassCubiclesScope.FRAMELESS_SHOWER_CUBICLE,
    val glassSpec: TemperedGlassSpec = TemperedGlassSpec.TEMPERED_10MM_CLEAR,
    val hardwareFinish: GlassHardwareFinish = GlassHardwareFinish.SS304_BRUSHED_SILVER,
    val entries: List<DimensionEntry> = listOf(
        DimensionEntry(label = "Shower / Partition Panel", width = 1.6, widthUnit = DimensionUnit.M, height = 2.1, heightUnit = DimensionUnit.M, quantity = 2)
    ),
    val balustradeLinearMeters: Double = 8.0,
    val doorLeafCount: Int = 2,
    val includeStainlessHandrail: Boolean = true,
    val customPhases: Set<GlassCubiclesPhase> = emptySet(),
    val laborRateRule: LaborRateRule = LaborRateRule()
)

// --- 5. Smart Home & Access Control Config ---
enum class SmartAccessScope(val label: String, val summary: String) {
    FULL_SMART_SECURITY_SUITE(
        "Full Suite: Electric Fence + Gate Motor + Smart Locks",
        "Perimeter electric security fencing, automated sliding/swing gate opener, biometric locks, video bell & smart WiFi switches."
    ),
    ELECTRIC_FENCE_ONLY(
        "Perimeter Electric Security Fence",
        "High-voltage fence energizer, backup battery, warning siren, insulated poles & HT stainless/galvanized wire."
    ),
    AUTOMATED_GATE_MOTOR(
        "Automated Gate Opener & Video Intercom",
        "Heavy sliding/swing gate motor, steel gear rack, photocell safety beam, remote fobs & video doorbell."
    ),
    SMART_SWITCHES_AND_LOCKS(
        "Smart WiFi Switches, Biometric Locks & Hubs",
        "Touch WiFi light/AC switches, fingerprint/PIN smart door locks, video doorbell & home automation hub."
    )
}

enum class SmartSystemGrade(val label: String, val priceMultiplier: Double) {
    STANDARD_RELIABLE("Standard Commercial (Nemtek / Centurion / Tuya)", 1.0),
    PREMIUM_ARCHITECTURAL("Premium Brand (Beninca / Yale / Hikvision / Aqara)", 1.38)
}

enum class SmartAccessPhase(val label: String, val shortHint: String) {
    CABLING_PERIMETER_PREP("Cabling & Fence Poles", "Fence wall poles, HT wire & gate/bell conduits"),
    HARDWARE_ENERGIZER_MOTOR("Energizer, Gate & Locks", "Gate motor rack, biometric locks & switches"),
    APP_BIOMETRIC_COMMISSION("App & Safety Handover", "Phone control pairing, sirening & earthing test")
}

data class SmartAccessConfig(
    val scope: SmartAccessScope = SmartAccessScope.FULL_SMART_SECURITY_SUITE,
    val systemGrade: SmartSystemGrade = SmartSystemGrade.STANDARD_RELIABLE,
    val fencePerimeterMeters: Double = 60.0,
    val gateMotorsCount: Int = 1,
    val smartLockCount: Int = 2,
    val smartSwitchCount: Int = 8,
    val videoIntercomCount: Int = 1,
    val includeSurgeAndEarthProtection: Boolean = true,
    val customPhases: Set<SmartAccessPhase> = emptySet(),
    val laborRateRule: LaborRateRule = LaborRateRule()
)

// --- 6. Borehole Drilling & Water Treatment Config ---
enum class BoreholeScope(val label: String, val summary: String) {
    COMPLETE_BOREHOLE_AND_TREATMENT(
        "Complete Borehole + Submersible + Treatment + Tank Stand",
        "Geophysical survey, rotary drilling, PVC casing, gravel pack, submersible pump, elevated steel stanchion, Geepee tank & filtration."
    ),
    DRILLING_AND_SUBMERSIBLE_ONLY(
        "Borehole Drilling, Casing & Pump Only",
        "Drilling to water-bearing aquifer, screen/casing pipes, flushing & submersible pump installation."
    ),
    WATER_TREATMENT_PLANT_ONLY(
        "Water Treatment Plant & Tank Stanchion",
        "Sand/carbon/iron-removal FRP vessels, UV sterilizer, dosing pump, overhead tank & galvanized stand."
    )
}

enum class NigerianGeologyTerrain(val label: String, val drillRateKey: String) {
    SEDIMENTARY_COASTAL("Coastal / Sedimentary (Lagos, PH, Delta)", "bore_drill_sedimentary_m"),
    BASEMENT_HARD_ROCK("Hard Rock / Basement (Abuja, Ibadan, Enugu)", "bore_drill_rock_m")
}

enum class BoreholePumpSize(val label: String, val rateKey: String) {
    HP_1_0("1.0 HP Submersible Pump", "bore_pump_1hp_set"),
    HP_1_5("1.5 HP Deep-Well Submersible", "bore_pump_15hp_set"),
    HP_2_0("2.0 HP High-Head Submersible", "bore_pump_2hp_set")
}

enum class BoreholePhase(val label: String, val shortHint: String) {
    GEOPHYSICAL_DRILLING_CASING("Survey, Drilling & Casing", "Geophysical VES survey, boring & gravel pack"),
    PUMP_RISER_INSTALL("Submersible Pump & Flush", "Compressor air-lift flushing, pump & riser cable"),
    STANCHION_FILTRATION_PLANT("Tank Stand & Treatment", "Steel tank stanchion, Geepee tank & FRP filters")
}

data class BoreholeWaterConfig(
    val scope: BoreholeScope = BoreholeScope.COMPLETE_BOREHOLE_AND_TREATMENT,
    val terrain: NigerianGeologyTerrain = NigerianGeologyTerrain.SEDIMENTARY_COASTAL,
    val pumpSize: BoreholePumpSize = BoreholePumpSize.HP_1_5,
    val drillingDepthMeters: Double = 60.0,
    val includeGeophysicalSurvey: Boolean = true,
    val includeTankStanchionAndTank: Boolean = true,
    val includeWaterTreatmentPlant: Boolean = true,
    val customPhases: Set<BoreholePhase> = emptySet(),
    val laborRateRule: LaborRateRule = LaborRateRule()
)

// --- 7. Scaffolding & Equipment Rental Config ---
enum class ScaffoldRentalScope(val label: String, val summary: String) {
    HFRAME_SCAFFOLD_ONLY(
        "H-Frame Steel Scaffolding & Catwalk Planks",
        "Multi-bay H-frame steel scaffolds, cross-braces, base jacks & steel catwalk planks billed per day/week."
    ),
    CONCRETE_PLANT_HIRE(
        "Concrete Mixer, Poker Vibrator & Acrow Props",
        "Site concrete drum mixer, poker vibrator & adjustable steel acrow props for slab casting."
    ),
    FULL_SITE_ACCESS_AND_PLANT(
        "Combined H-Frame Scaffolds + Concrete Plant",
        "Full elevation H-frame scaffold tower sets alongside concrete mixer, vibrator & acrow props."
    )
}

enum class ScaffoldPhase(val label: String, val shortHint: String) {
    DELIVERY_RIGGING_SETUP("Delivery & Safe Rigging", "Haulage to site, base jacks & plumb erection"),
    EQUIPMENT_HIRE_PERIOD("Daily/Weekly Hire", "Active site hire period for scaffolds & machines"),
    STRIKE_AND_RETURN_HAULAGE("Dismantle & Return", "Controlled striking, tally count & return trip")
}

data class ScaffoldRentalConfig(
    val scope: ScaffoldRentalScope = ScaffoldRentalScope.FULL_SITE_ACCESS_AND_PLANT,
    val scaffoldSetsCount: Int = 12,
    val rentalDays: Int = 14,
    val includeCatwalkPlanks: Boolean = true,
    val includeConcreteMixer: Boolean = true,
    val includePokerVibrator: Boolean = true,
    val acrowPropsCount: Int = 20,
    val includeDeliveryAndRiggingCrew: Boolean = true,
    val customPhases: Set<ScaffoldPhase> = emptySet(),
    val laborRateRule: LaborRateRule = LaborRateRule()
)

// --- 8. Landscaping & Horticulture Config ---
enum class LandscapingScope(val label: String, val summary: String) {
    FULL_GARDEN_TURF_AND_LIGHTING(
        "Full Lawn Turfing, Palms & Garden Lighting",
        "Enriched topsoil grading, Port Harcourt carpet grass, ornamental palms/hedges, bollard lights & sprinkler prep."
    ),
    CARPET_GRASS_AND_HEDGE(
        "Carpet Grass Turfing & Perimeter Hedges",
        "Compound garden soil prep, rich manure bed, lawn sodding & manicured decorative hedge borders."
    ),
    GARDEN_LIGHTING_AND_SPRINKLER(
        "Outdoor Garden Lights, Kerbs & Irrigation",
        "Weatherproof garden bollard lights, garden edge kerbing & manual/timer sprinkler piping."
    )
}

enum class LawnTurfType(val label: String, val rateKey: String) {
    PORT_HARCOURT_CARPET_GRASS("Natural Port Harcourt / Carpet Grass", "land_carpet_grass_sqm"),
    ARTIFICIAL_TURF_35MM("35mm UV-Protected Artificial Turf", "land_artificial_turf_sqm")
}

enum class LandscapingPhase(val label: String, val shortHint: String) {
    SOIL_GRADING_MANURE("Topsoil & Garden Bed", "Loam/compost bed, slope fall & kerb edging"),
    TURF_PALMS_PLANTING("Grass Turf & Palms", "Lawn carpet laying, palm trees & hedge shrubs"),
    OUTDOOR_LIGHTS_IRRIGATION("Lights & Sprinklers", "Weatherproof bollard lights & watering zones")
}

data class LandscapingConfig(
    val scope: LandscapingScope = LandscapingScope.FULL_GARDEN_TURF_AND_LIGHTING,
    val turfType: LawnTurfType = LawnTurfType.PORT_HARCOURT_CARPET_GRASS,
    val entries: List<DimensionEntry> = listOf(
        DimensionEntry(label = "Front & Side Garden", width = 10.0, widthUnit = DimensionUnit.M, height = 6.0, heightUnit = DimensionUnit.M, quantity = 1)
    ),
    val ornamentalPalmsCount: Int = 6,
    val bollardLightsCount: Int = 8,
    val sprinklerZonesCount: Int = 2,
    val includeTopsoilAndManure: Boolean = true,
    val includeGardenEdgingKerbs: Boolean = true,
    val customPhases: Set<LandscapingPhase> = emptySet(),
    val laborRateRule: LaborRateRule = LaborRateRule()
)

// --- 9. Architecture & Building Design Config ---
enum class ArchitectureScope(val label: String, val summary: String) {
    FULL_ARCHITECTURAL_AND_WORKING_DRAWINGS(
        "Full Architectural Design + 3D + Approval Set",
        "Concept floor plans, elevations, sections, full CAD construction working drawings, 3D renders & stamped approval blueprints."
    ),
    FLOOR_PLAN_AND_WORKING_DRAWINGS(
        "2D Floor Plans & Working Construction Drawings",
        "Detailed dimensioned floor plans, roof plan, window/door schedule, sections & structural/MEP coordination sheets."
    ),
    THREED_VISUALIZATION_AND_RENDERS(
        "3D Exterior / Interior Visualization & Renders",
        "High-resolution photorealistic exterior, gatehouse, aerial & interior room 3D renders from client brief or CAD."
    ),
    BUILDING_APPROVAL_ASBUILT_SET(
        "Building Approval / As-Built Drawing Package",
        "Council-ready A1/A3 sealed blueprint sets, site layout plan & ARCON Architect seal documentation."
    )
}

enum class ArchitectureBuildingType(val label: String, val multiplier: Double) {
    BUNGALOW_RESIDENTIAL("Bungalow / Single-Storey Residential", 1.0),
    DUPLEX_SINGLE_FAMILY("Duplex / 2–3 Storey Residential", 1.18),
    TERRACE_APARTMENT_BLOCK("Terrace / Multi-Unit Block of Flats", 1.35),
    COMMERCIAL_MIXED_USE("Commercial / Plaza / Warehouse", 1.48)
}

enum class ArchitecturePhase(val label: String, val shortHint: String) {
    CONCEPT_FLOOR_PLAN("Concept & Floor Plans", "Site brief, zoning bubble & 2D spatial floor plans"),
    WORKING_CONSTRUCTION_DRAWINGS("Working Drawings", "A1/A3 sections, elevations, door/window & MEP sheets"),
    THREED_APPROVAL_SUPERVISION("3D Renders & Approval", "Photorealistic 3D views, ARCON seal & site visits")
}

data class ArchitectureConfig(
    val scope: ArchitectureScope = ArchitectureScope.FULL_ARCHITECTURAL_AND_WORKING_DRAWINGS,
    val buildingType: ArchitectureBuildingType = ArchitectureBuildingType.DUPLEX_SINGLE_FAMILY,
    val floorAreaSqM: Double = 240.0,
    val storeysCount: Int = 2,
    val threeDRendersCount: Int = 4,
    val includeApprovalStampAndMepCoord: Boolean = true,
    val includeSiteSupervisionVisits: Boolean = true,
    val supervisionVisitsCount: Int = 4,
    val customPhases: Set<ArchitecturePhase> = emptySet(),
    val laborRateRule: LaborRateRule = LaborRateRule()
)

// --- 10. Site Engineer & Development Supervision Config ---
enum class SiteEngineeringScope(val label: String, val summary: String) {
    FULL_SITE_DEVELOPMENT_SUPERVISION(
        "Full Site Development Supervision (Substructure to Finish)",
        "End-to-end resident/visiting site engineer supervision: setting out, rebar/formwork sign-off, concrete cube tests & stage valuations."
    ),
    STRUCTURAL_QA_AND_CONCRETE_TESTING(
        "Structural QA/QC, Rebar Audit & Concrete Cube Testing",
        "Pre-pour rebar Y10/Y12/Y16 checks, slump testing, 7/28-day crushing strength lab cubes & formwork plumb verification."
    ),
    SETTING_OUT_AND_VALUATION_AUDITS(
        "Setting-Out, BOQ Valuation & Completion Sign-Off",
        "Building profile alignment, interim contractor payment certificates, snag list audit & project handover sign-off."
    )
}

enum class SiteDevelopmentScale(val label: String, val complexityMultiplier: Double) {
    RESIDENTIAL_DUPLEX("Residential Bungalow / Duplex Plot", 1.0),
    MULTI_UNIT_ESTATE("Multi-Unit Terrace / Block of Flats", 1.35),
    COMMERCIAL_INDUSTRIAL("Commercial Plaza / Multi-Storey Frame", 1.65)
}

enum class SiteEngineeringPhase(val label: String, val shortHint: String) {
    SETOUT_AND_SUBSTRUCTURE_QA("Setting-Out & Substructure QA", "Profile boards, trench depth, blinding & starter rebar check"),
    SUPERSTRUCTURE_AND_CUBE_TESTS("Superstructure & Cube Tests", "Column/slab rebar audit, concrete slump & 7/28-day cube tests"),
    MEP_SNAG_AND_VALUATION("MEP Audit, Snag & Sign-Off", "Pressure/Megger witness, contractor valuations & final QA")
}

data class SiteEngineeringConfig(
    val scope: SiteEngineeringScope = SiteEngineeringScope.FULL_SITE_DEVELOPMENT_SUPERVISION,
    val developmentScale: SiteDevelopmentScale = SiteDevelopmentScale.RESIDENTIAL_DUPLEX,
    val floorAreaSqM: Double = 260.0,
    val supervisionWeeks: Int = 12,
    val scheduledInspectionsCount: Int = 16,
    val concreteCubeTestBatches: Int = 3,
    val includeMilestoneValuationReports: Boolean = true,
    val includeCorenAsBuiltLog: Boolean = true,
    val customPhases: Set<SiteEngineeringPhase> = emptySet(),
    val laborRateRule: LaborRateRule = LaborRateRule()
)

// --- 11. Land Surveying & Geotechnical Soil Testing Config ---
enum class SurveyGeotechScope(val label: String, val summary: String) {
    COMBINED_PERIMETER_SURVEY_AND_SOIL_TEST(
        "Beacon Survey Plan + Geotechnical Soil Bearing Test",
        "Boundary beacon demarcation, topographic spot levels, red-copy survey plan & CPT/borings soil bearing report for foundation design."
    ),
    BOUNDARY_AND_TOPO_SURVEY_ONLY(
        "Boundary Beacon & Topographic Survey Only",
        "GPS/Total Station perimeter picking, concrete corner beacons, drainage contours & registered survey charting."
    ),
    GEOTECHNICAL_CPT_SOIL_TEST_ONLY(
        "Geotechnical Soil Bearing / CPT Investigation Only",
        "2.5-ton Dutch Cone Penetrometer (CPT) or percussion boring points, groundwater table check & safe bearing capacity report."
    )
}

enum class SurveyTerrainComplexity(val label: String, val multiplier: Double) {
    DRY_BUILT_UP_PLOT("Dry / Accessible Urban Plot", 1.0),
    THICK_BUSH_OR_SLOPE("Overgrown / Sloping Terrain", 1.28),
    SWAMPY_WATERLOGGED("Waterlogged / Coastal Reclamation Zone", 1.45)
}

enum class SurveyGeotechPhase(val label: String, val shortHint: String) {
    FIELD_SURVEY_AND_BEACONS("Field Survey & Beacons", "Total Station/RTK picking, clearing & corner concrete beacons"),
    SOIL_CPT_OR_BORING("CPT / Borehole Soil Test", "Penetration soundings, soil lab sampling & water-table log"),
    CHARTING_AND_GEOTECH_REPORT("Charting & Soil Report", "Red-copy survey plan, contour CAD & foundation recommendation")
}

data class SurveyGeotechConfig(
    val scope: SurveyGeotechScope = SurveyGeotechScope.COMBINED_PERIMETER_SURVEY_AND_SOIL_TEST,
    val terrain: SurveyTerrainComplexity = SurveyTerrainComplexity.DRY_BUILT_UP_PLOT,
    val plotCountOrHalfPlots: Int = 2,
    val cptOrBoringPointsCount: Int = 3,
    val includeConcreteBeacons: Boolean = true,
    val includeRedCopyCharting: Boolean = true,
    val customPhases: Set<SurveyGeotechPhase> = emptySet(),
    val laborRateRule: LaborRateRule = LaborRateRule()
)

