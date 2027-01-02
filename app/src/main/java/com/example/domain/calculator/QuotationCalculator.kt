// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.domain.calculator

import com.example.domain.model.*
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.round
import kotlin.math.roundToInt

object QuotationCalculator {

    val defaultMarketRates: Map<String, Pair<String, Double>> = linkedMapOf(
        // Aluminum rates (NGN)
        "alum_outer_frame_6m" to ("Aluminum Outer Frame & Track (6.4m)" to 42000.0),
        "alum_sash_interlock_6m" to ("Aluminum Sash & Interlock Profile (6.4m)" to 38500.0),
        "alum_net_frame_6m" to ("Mosquito Net Profile & Bead (6.4m)" to 24000.0),
        "alum_glass_clear_sqm" to ("Clear Glass 5mm (per m²)" to 18500.0),
        "alum_glass_tinted_sqm" to ("Tinted/Frosted Glass 5mm (per m²)" to 23000.0),
        "alum_glass_reflective_sqm" to ("Reflective Stopsol Glass 6mm (per m²)" to 29500.0),
        "alum_rollers_locks_set" to ("Rollers, Locks & Handles (per unit)" to 8500.0),
        "alum_gasket_silicone_set" to ("Rubber Gasket, Wool Pile & Silicone (per unit)" to 5500.0),
        "alum_mosquito_mesh_sqm" to ("Fiberglass Mosquito Mesh (per m²)" to 4500.0),
        "alum_labor_per_unit" to ("Aluminum Fabrication & Installation Labor (per unit)" to 16000.0),

        // Welding rates (NGN)
        "weld_pipe_25_6m" to ("25×25mm Square Pipe (6.0m length)" to 13500.0),
        "weld_pipe_40_6m" to ("40×40mm Square Pipe (6.0m length)" to 21500.0),
        "weld_pipe_50_6m" to ("50×50mm Heavy Pipe (6.0m length)" to 29500.0),
        "weld_angle_40_6m" to ("40×40mm Angle Iron (6.0m length)" to 18500.0),
        "weld_infill_bar_6m" to ("16mm/20mm Infill Square/Flat Bar (6.0m)" to 9800.0),
        "weld_sheet_4x8" to ("Mild Steel Sheet 1.5mm (4ft×8ft)" to 58000.0),
        "weld_electrode_pkt" to ("Welding Electrodes Gauge 10/12 (Packet)" to 8500.0),
        "weld_disc_set" to ("Cutting & Grinding Discs (Set)" to 4500.0),
        "weld_primer_paint_tin" to ("Red Oxide Primer & Gloss Paint (4L Tin)" to 24000.0),
        "weld_hardware_set" to ("Heavy Hinges, Rollers & Gate Lock Set" to 28000.0),
        "weld_labor_per_unit" to ("Welding Fabrication & Site Fixing Labor (per unit)" to 45000.0),

        // Blockwork & Masonry rates (NGN)
        "block_9_inch" to ("9-Inch Vibrated Sandcrete Block" to 900.0),
        "block_6_inch" to ("6-Inch Vibrated Sandcrete Block" to 720.0),
        "block_5_inch" to ("5-Inch Sandcrete Partition Block" to 620.0),
        "cement_bag_50kg" to ("Portland Cement 50kg (Dangote/BUA)" to 9500.0),
        "sharp_sand_tonne" to ("Sharp River Sand (per Tonne)" to 14000.0),
        "granite_tonne" to ("Crushed Granite 3/4\" (per Tonne)" to 28000.0),
        "rebar_y12_12m" to ("Y12 High-Yield Iron Rod (12m length)" to 14500.0),
        "rebar_y8_12m" to ("Y8 / 8mm Stirrup Link Iron Rod (12m length)" to 7800.0),
        "binding_wire_roll" to ("Binding Wire (Roll)" to 16000.0),
        "lintel_formwork_12ft" to ("1×12 Lintel & Beam Formwork Plank (12ft)" to 8800.0),
        "setting_out_pegs_lot" to ("Setting-Out Timber Pegs, Profile Boards & Lines" to 18500.0),
        "diggers_trench_m" to ("Foundation Trench Diggers Labor (per center-line meter)" to 1500.0),
        "concrete_casting_gang_bag" to ("Concrete Mixing & Casting Gang Labor (per 50kg bag)" to 2400.0),
        "iron_bender_labor_m" to ("Iron Bender & Formwork Carpenter Labor (per meter)" to 1200.0),
        "mason_labor_per_block" to ("Bricklayer & Helper Labor (per block laid)" to 320.0),
        "plaster_labor_sqm" to ("Wall Rendering / Plastering Mason Labor (per m²)" to 1800.0),

        // Iron Bending & Rebar Fabrication rates (NGN)
        "iron_y10_12m" to ("Y10 High-Yield Iron Rod (12m length)" to 9800.0),
        "iron_y16_12m" to ("Y16 Heavy Structural Iron Rod (12m length)" to 24500.0),
        "iron_y20_12m" to ("Y20 Extra-Heavy Column Iron Rod (12m length)" to 38500.0),
        "iron_spacer_block_pkt" to ("Concrete Cover Spacer Biscuits 25–50mm (Pack of 50)" to 4500.0),
        "iron_cutting_disc_pkt" to ("Steel Rebar Cutting Discs 9\"/4\" (Pack)" to 9500.0),
        "iron_bender_bar_labor" to ("Iron Bender Cut, Bend & Tie Workmanship (per 12m length)" to 1800.0),

        // Woodwork & Roofing rates (NGN)
        "wood_2x6_12ft" to ("2×6 Hardwood/Obeche Timber (12ft / 3.66m)" to 6800.0),
        "wood_2x4_12ft" to ("2×4 Hardwood Timber (12ft / 3.66m)" to 4800.0),
        "wood_3x4_12ft" to ("3×4 Wall Plate Hardwood (12ft / 3.66m)" to 7200.0),
        "wood_2x3_12ft" to ("2×3 Purlin Timber (12ft / 3.66m)" to 3800.0),
        "wood_2x2_12ft" to ("2×2 Ceiling Noggin (12ft / 3.66m)" to 2600.0),
        "wood_fascia_1x12_12ft" to ("1×12 Fascia Board (12ft / 3.66m)" to 9200.0),
        "wood_marine_board_18mm" to ("18mm Film-Faced Marine Board (4ft×8ft Sheet)" to 42000.0),
        "wood_bamboo_prop" to ("Bamboo Shoring Prop / Bush Pole (4m)" to 2200.0),
        "wood_release_oil_4l" to ("Formwork Mould Release Oil (4L Keg)" to 9500.0),
        "roof_longspan_045_sqm" to ("Long-Span Aluminium 0.45mm (per m²)" to 9800.0),
        "roof_longspan_055_sqm" to ("Long-Span Aluminium 0.55mm Heavy (per m²)" to 12400.0),
        "roof_stone_coated_sqm" to ("Stone-Coated Roof Tiles (per m²)" to 18500.0),
        "roof_zinc_sqm" to ("Corrugated Zinc Sheet (per m²)" to 6200.0),
        "roof_ridge_cap_m" to ("Ridge Cap & Valley Flashing (per meter)" to 6500.0),
        "wood_nails_bag" to ("Assorted Wire & Roofing Nails (Bag/Kg)" to 18500.0),
        "wood_preservative_4l" to ("Anti-Termite Solignum Preservative (4L)" to 14000.0),
        "carpenter_labor_sqm" to ("Carpentry & Roofing Installation Labor (per m²)" to 3500.0),
        "carpenter_formwork_sqm" to ("Concrete Formwork Boxing & De-Shuttering Labor (per m²)" to 4800.0),

        // Electrical Installations rates (NGN)
        "elec_pvc_pipe_20mm" to ("20mm Heavy PVC Conduit Pipe (4m length)" to 1450.0),
        "elec_pvc_pipe_25mm" to ("25mm Heavy PVC Conduit Pipe (4m length)" to 1950.0),
        "elec_knockout_box_pack" to ("Knockout Boxes, Couplers & Bends (Pack)" to 8500.0),
        "elec_cable_1_5mm_coil" to ("1.5mm² Nigerian Copper Cable (100yd Coil)" to 42000.0),
        "elec_cable_2_5mm_coil" to ("2.5mm² Nigerian Copper Cable (100yd Coil)" to 68000.0),
        "elec_cable_4mm_coil" to ("4.0mm² AC/Heater Feeder Cable (100yd Coil)" to 108000.0),
        "elec_db_single_8way" to ("8-Way Single-Phase DB Box w/ MCB & RCCB" to 65000.0),
        "elec_db_three_12way" to ("12-Way Three-Phase TPN DB w/ Isolator" to 145000.0),
        "elec_changeover_earth" to ("Changeover Switch, Surge AVS & Copper Earth Kit" to 78000.0),
        "elec_switch_socket_avg" to ("Switches, 13A Sockets & 15A/20A Spurs (per pt)" to 5200.0),
        "elec_led_fitting_avg" to ("LED Panel Downlights & Batons (per point)" to 7500.0),
        "elec_labor_per_point" to ("Electrical Rough-In, Wiring & Fitting Labor (per pt)" to 4200.0),

        // Plumbing & Waterworks rates (NGN)
        "plumb_ppr_20_25_len" to ("PN20 PPR Cold/Hot Pipe 20/25mm (4m length)" to 4800.0),
        "plumb_ppr_32_riser" to ("PN20 PPR Main Riser Pipe 32mm (4m length)" to 8500.0),
        "plumb_pvc_waste_soil" to ("50/75/110mm Heavy PVC Waste/Soil Pipe (3m)" to 7200.0),
        "plumb_brass_fittings_set" to ("Brass Stop Valves, Elbows, Tees & Solvent Gum (Set)" to 18500.0),
        "plumb_wc_basin_set" to ("Ceramic WC Closet, Basin, Mixer & Angle Valves (Set)" to 145000.0),
        "plumb_kitchen_sink_set" to ("Double-Bowl Stainless Sink & Mixer Tap (Set)" to 85000.0),
        "plumb_water_heater_15l" to ("Thermostat Water Heater 15L-30L (Unit)" to 95000.0),
        "plumb_tank_2000l" to ("2,000L Geepee/Storex Overhead Tank + Fittings" to 265000.0),
        "plumb_booster_pump" to ("1HP Booster Pump + Float Switch & Check Valve" to 115000.0),
        "plumb_chamber_set" to ("Inspection Chamber Cover & Septic Tie-In Kit" to 22000.0),
        "plumb_labor_per_point" to ("Plumbing Piping, Rigging & Fixture Labor (per pt)" to 14000.0),

        // Solar & Inverter Systems rates (NGN)
        "solar_inverter_1_5kva" to ("1.5kVA / 12V MPPT Hybrid Inverter" to 240000.0),
        "solar_inverter_3_5kva" to ("3.5kVA / 24V MPPT Hybrid Inverter" to 460000.0),
        "solar_inverter_5kva" to ("5kVA / 48V MPPT Hybrid Inverter" to 720000.0),
        "solar_inverter_10kva" to ("10kVA / 48V Dual-MPPT Hybrid Inverter" to 1450000.0),
        "solar_battery_tubular_220ah" to ("220Ah 12V Deep-Cycle Tubular Battery" to 325000.0),
        "solar_battery_lithium_5kwh" to ("5kWh 48V LiFePO4 Lithium Battery Bank" to 1480000.0),
        "solar_panel_450w" to ("450W Monocrystalline Solar Panel" to 125000.0),
        "solar_panel_550w" to ("550W Monocrystalline N-Type Solar Panel" to 152000.0),
        "solar_roof_rail_set" to ("Aluminum Roof Mounting Rails & Clamps (2-panel set)" to 28000.0),
        "solar_pv_cable_6mm_m" to ("6mm² Twin Solar PV DC Cable (per meter)" to 3400.0),
        "solar_batt_cable_25mm_m" to ("25mm² Copper Battery Cable + Lugs (per meter)" to 14500.0),
        "solar_protection_spd_kit" to ("DC/AC Breakers, Dual SPD Arrestor, MC4 & Earth Kit" to 95000.0),
        "solar_battery_rack" to ("Heavy Steel Battery Rack / Cabinet" to 65000.0),
        "solar_labor_base" to ("Solar Array, Inverter & Earthing Installation Labor" to 95000.0),

        // Tiling & Floor Screeding rates (NGN)
        "tile_porcelain_60x60_ctn" to ("60×60cm Vitrified Porcelain Floor Tile (1.44m² Carton)" to 18500.0),
        "tile_porcelain_80x80_ctn" to ("80×80cm Royal Polished Floor Tile (1.92m² Carton)" to 32000.0),
        "tile_spanish_60x120_ctn" to ("60×120cm Spanish Big Slab Tile (1.44m² Carton)" to 42000.0),
        "tile_wall_30x60_ctn" to ("30×60cm Glazed Ceramic Wall Tile (1.44m² Carton)" to 14500.0),
        "tile_outdoor_40x40_ctn" to ("40×40cm Compound / Rustic Anti-Slip Tile (1.92m² Carton)" to 12500.0),
        "tile_adhesive_gum_20kg" to ("Polymer Tile Adhesive Gum / Cemfix (20kg Bag)" to 7500.0),
        "tile_white_cement_5kg" to ("White Grout Cement & Tile Pigment (5kg Pack)" to 4500.0),
        "tile_spacer_trim_set" to ("Tile Spacers, Leveling Wedges & Aluminum Edge Trim (Set)" to 3800.0),
        "tile_labor_per_sqm" to ("Tiling, Floor Screeding & Grouting Labor (per m²)" to 3500.0),

        // P.O.P. & Suspended Ceilings rates (NGN)
        "pop_casting_powder_40kg" to ("Original P.O.P. Casting Powder / Plaster (40kg Bag)" to 13500.0),
        "pop_filasse_fiber_kg" to ("Cast P.O.P. Filasse / Sisal Reinforcement Fiber (per kg)" to 4200.0),
        "pop_gypsum_board_4x8" to ("Gypsum Plasterboard Sheet 12.5mm (4ft×8ft Board)" to 14500.0),
        "pop_metal_channel_len" to ("Galvanized Furring / Stud Ceiling Channel (3m Length)" to 3800.0),
        "pop_screw_tape_set" to ("Drywall Screws, Anchor Bolts & Fiber Joint Tape (Set)" to 6500.0),
        "pop_binding_primer_set" to ("P.O.P. Binding Agent, Mold Oil & Sanding Paper (Set)" to 5500.0),
        "pop_labor_per_sqm" to ("P.O.P. Casting, Molding & Ceiling Fixing Labor (per m²)" to 4500.0),

        // Painting, Wall Screeding & Coatings rates (NGN)
        "paint_screed_putty_20kg" to ("POP Wall Screeding Putty / Filler (20kg Bag)" to 8500.0),
        "paint_topbond_4l" to ("Acrylic Top-Bond Screeding Binder (4L Keg)" to 14500.0),
        "paint_primer_20l" to ("Alkali-Resistant Primer / Undercoat (20L Bucket)" to 38000.0),
        "paint_emulsion_20l" to ("Standard Emulsion Wall Paint (20L Bucket)" to 36000.0),
        "paint_silk_20l" to ("Silk / Washable Vinyl Paint (20L Bucket)" to 78000.0),
        "paint_satin_20l" to ("Luxury Satin Interior Paint (20L Bucket)" to 105000.0),
        "paint_texcote_20l" to ("Textured Exterior Texcote Coat (20L Bucket)" to 64000.0),
        "paint_gloss_4l" to ("Wood & Metal Oil Gloss Enamel (4L Tin)" to 18500.0),
        "paint_roller_kit" to ("Rollers, Brushes, Sandpaper & Masking Tape (Set)" to 12500.0),
        "paint_labor_per_sqm" to ("Wall Screeding & Painting Workmanship (per m²)" to 1450.0),

        // Interlocking Pavers & Compound Kerbs rates (NGN)
        "interlock_stone_60mm_sqm" to ("60mm Walkway Interlocking Stones (per m²)" to 11500.0),
        "interlock_stone_80mm_sqm" to ("80mm Heavy Driveway Interlock Stones (per m²)" to 13800.0),
        "interlock_stone_100mm_sqm" to ("100mm Estate / Truck Interlock Stones (per m²)" to 16800.0),
        "interlock_stone_dust_tonne" to ("Granite Quarry Stone Dust (per Tonne)" to 22000.0),
        "interlock_kerb_unit" to ("Precast Concrete Compound Kerb (1m Piece)" to 4200.0),
        "interlock_compactor_lot" to ("Plate Compactor Hire, Fuel & Pressure Wash" to 38000.0),
        "interlock_labor_per_sqm" to ("Ground Grading & Interlock Laying Labor (per m²)" to 3200.0),

        // Air Conditioning & Split Cooling rates (NGN)
        "hvac_split_1hp_unit" to ("1.0 HP Inverter Split Air Conditioner" to 345000.0),
        "hvac_split_1_5hp_unit" to ("1.5 HP Inverter Split Air Conditioner" to 435000.0),
        "hvac_split_2hp_unit" to ("2.0 HP Heavy Split Air Conditioner" to 580000.0),
        "hvac_standing_3hp_unit" to ("3.0 HP Floor-Standing Cabinet AC" to 1150000.0),
        "hvac_copper_pipe_m" to ("Insulated Copper Pipe Pair + Control Cable (per m)" to 14500.0),
        "hvac_bracket_set" to ("Heavy-Gauge Outdoor Condenser Bracket & Bolts (Set)" to 18500.0),
        "hvac_isolator_avs_unit" to ("30A AC Isolator / Surge Protector AVS (Unit)" to 26000.0),
        "hvac_gas_vacuum_lot" to ("R410A / R32 Refrigerant Trim & Vacuum Sundries (per AC)" to 24000.0),
        "hvac_labor_per_unit" to ("AC Piping, Mounting & Commissioning Labor (per unit)" to 38000.0),

        // CCTV, Electric Fence & Gate Security rates (NGN)
        "sec_camera_hd_unit" to ("5MP Night-Vision Outdoor/Indoor CCTV Camera" to 34000.0),
        "sec_dvr_4ch_kit" to ("4-Channel HD DVR/NVR + 1TB Surveillance HDD" to 135000.0),
        "sec_dvr_8ch_kit" to ("8-Channel HD DVR/NVR + 2TB Surveillance HDD" to 195000.0),
        "sec_dvr_16ch_kit" to ("16-Channel NVR/DVR + 4TB Surveillance HDD" to 340000.0),
        "sec_cable_m" to ("Pure Copper Cat6 / RG59+Power CCTV Cable (per m)" to 850.0),
        "sec_psu_ups_set" to ("12V CCTV Power Box, Connectors & 1kVA Backup UPS" to 58000.0),
        "sec_fence_energizer_set" to ("Electric Fence Energizer, Siren, Battery & Earth Kit" to 185000.0),
        "sec_fence_pole_unit" to ("Insulated Galvanized / Square Fence Pole" to 7500.0),
        "sec_fence_ht_wire_roll" to ("Galvanized / Stainless High-Tensile Wire (100m Roll)" to 32000.0),
        "sec_gate_motor_kit" to ("Heavy Sliding Gate Motor Kit + Remotes + Video Bell" to 480000.0),
        "sec_labor_per_point" to ("CCTV, Electric Fence & Gate Security Labor (per point/zone)" to 18000.0),

        // Light-Gauge Steel Roof Truss rates (NGN)
        "roof_steel_truss_c_6m" to ("Galvanized C-Channel Steel Truss Section (6.0m)" to 28500.0),
        "roof_steel_batten_6m" to ("Galvanized Steel Z-Batten / Purlin (6.0m)" to 11500.0),
        "roof_steel_screws_pkt" to ("Self-Drilling Tek Screws & Rivets (Pack)" to 9500.0),

        // Excavation, Foundation & Concrete Casting rates (NGN)
        "excav_clear_sqm" to ("Manual Bush Clearing & Topsoil Strip (per m²)" to 450.0),
        "excav_trench_cum" to ("Foundation Trench Excavation Labor (per m³)" to 5200.0),
        "excav_hardcore_tonne" to ("Oversite Hardcore / Boulders Base (per Tonne)" to 24000.0),
        "excav_dpm_nylon_roll" to ("Heavy-Duty Damp-Proof Membrane Polythene (Roll)" to 38000.0),
        "excav_plant_day" to ("Concrete Mixer & Poker Vibrator Site Hire (per Day)" to 45000.0),
        "excav_cast_labor_cum" to ("Concrete Batching, Pouring & Vibrating Labor (per m³)" to 9500.0),

        // Plastering & Wall Rendering rates (NGN)
        "plaster_sand_tonne" to ("Screened Fine Plaster River Sand (per Tonne)" to 13500.0),
        "plaster_bead_3m" to ("Galvanized Plaster Corner Bead (3.0m length)" to 3200.0),
        "plaster_waterproof_5l" to ("Integral Waterproof Render Additive (5L Keg)" to 18500.0),
        "plaster_tyrolean_bag" to ("Textured Tyrolean Exterior Bagged Coat (25kg)" to 16500.0),
        "plaster_render_labor_sqm" to ("Wall Rendering & Float Finish Workmanship (per m²)" to 1950.0),

        // Furniture & Kitchen Cabinetry Joinery rates (NGN)
        "cab_mdf_board_4x8" to ("18mm High-Gloss / Melamine MDF Board (4ft×8ft)" to 52000.0),
        "cab_hdf_board_4x8" to ("18mm Water-Resistant HDF Cabinet Board (4ft×8ft)" to 68000.0),
        "cab_marine_ply_4x8" to ("18mm Marine Plywood + Formica Sheet (4ft×8ft)" to 74000.0),
        "cab_hardwood_door_slab" to ("Seasoned Iroko / Mahogany Panel Door + Frame" to 165000.0),
        "cab_edge_tape_roll" to ("2mm PVC Edge Banding + Contact Gum (Roll/Set)" to 14500.0),
        "cab_hinge_slide_set" to ("Soft-Close Hinges, Drawer Runners & Handles (Set)" to 12500.0),
        "cab_quartz_top_m" to ("Quartz Kitchen Worktop Slab Fabrication (per m)" to 95000.0),
        "cab_labor_per_unit" to ("Cabinetry Cutting, Assembly & Fitting Labor (per sheet/unit)" to 18000.0),

        // Glass & Shower Cubicles / Frameless Works rates (NGN)
        "glass_tempered_10mm_sqm" to ("10mm Clear Toughened Safety Glass (per m²)" to 62000.0),
        "glass_tempered_12mm_sqm" to ("12mm Heavy Clear / Frosted Tempered Glass (per m²)" to 78000.0),
        "glass_laminated_135mm_sqm" to ("13.52mm Toughened Laminated Safety Glass (per m²)" to 118000.0),
        "glass_spigot_patch_unit" to ("SS304 Balustrade Spigot / Spider / Patch Clamp" to 19500.0),
        "glass_u_channel_3m" to ("Heavy Aluminum Framing U-Channel (3.0m)" to 24000.0),
        "glass_handrail_3m" to ("SS304 Top Handrail Tube & Brackets (3.0m)" to 42000.0),
        "glass_hinge_kit" to ("SS304 Shower Hinge Pair, Knob & Magnetic Seal (Set)" to 48000.0),
        "glass_seal_kit" to ("Anti-Fungal Structural Silicone & EPDM Gaskets (Set)" to 9500.0),
        "glass_labor_per_sqm" to ("Frameless Glass Templating & Fixing Labor (per m²)" to 14000.0),

        // Smart Home & Access Control rates (NGN)
        "smart_gate_motor_kit" to ("Automated Sliding / Swing Gate Opener + Rack" to 495000.0),
        "smart_biometric_lock_unit" to ("WiFi Fingerprint / PIN Smart Mortise Door Lock" to 145000.0),
        "smart_wifi_switch_unit" to ("Touch WiFi Smart Wall Switch (2/3-Gang)" to 28000.0),
        "smart_video_bell_kit" to ("Smart HD Video Doorbell & Indoor Monitor Kit" to 135000.0),
        "smart_hub_surge_kit" to ("Tuya/Zigbee Gateway Hub & Surge Earth Arrestor Kit" to 85000.0),
        "smart_labor_per_point" to ("Smart Access & Automation Commissioning Labor (per pt)" to 22000.0),

        // Borehole Drilling & Water Treatment rates (NGN)
        "bore_geophysics_lot" to ("Hydro-Geophysical VES Water Survey (Lot)" to 95000.0),
        "bore_drill_sedimentary_m" to ("Rotary Borehole Drilling — Sedimentary (per meter)" to 16500.0),
        "bore_drill_rock_m" to ("Down-The-Hole Rock Borehole Drilling (per meter)" to 26000.0),
        "bore_casing_pvc_3m" to ("Thick-Wall UPVC Borehole Casing/Screen Pipe (3m)" to 24000.0),
        "bore_gravel_pack_lot" to ("Washed Quartz Gravel Pack & Bentonite Seal (Lot)" to 65000.0),
        "bore_pump_1hp_set" to ("1.0 HP Submersible Pump, Control Box & Riser Pipe" to 265000.0),
        "bore_pump_15hp_set" to ("1.5 HP Deep-Well Pump, Drop Cable & Riser Kit" to 345000.0),
        "bore_pump_2hp_set" to ("2.0 HP High-Head Submersible Pump + Starter Kit" to 465000.0),
        "bore_stanchion_lot" to ("Galvanized / Painted H-Beam Tank Stanchion Tower" to 420000.0),
        "bore_treatment_kit" to ("Dual FRP Sand/Carbon Water Treatment + UV Plant" to 580000.0),
        "bore_labor_lot" to ("Borehole Rigging, Air-Lift Flushing & Plant Labor" to 165000.0),

        // Scaffolding & Equipment Rental rates (NGN)
        "scaff_hframe_set_day" to ("H-Frame Steel Scaffold Set + Braces (per day)" to 2800.0),
        "scaff_catwalk_plank_day" to ("Steel Catwalk Scaffold Plank (per day)" to 950.0),
        "scaff_acrow_prop_day" to ("Adjustable Steel Acrow Shoring Prop (per day)" to 650.0),
        "scaff_mixer_day" to ("Concrete Drum Mixer w/ Operator/Engine (per day)" to 38000.0),
        "scaff_vibrator_day" to ("Concrete Poker Vibrator Machine (per day)" to 14000.0),
        "scaff_rig_labor_set" to ("Scaffold Erection, Alignment & Dismantle Crew (per set)" to 4500.0),

        // Landscaping & Horticulture rates (NGN)
        "land_topsoil_lot" to ("Enriched Loamy Topsoil & Organic Manure Bed (Lot)" to 65000.0),
        "land_carpet_grass_sqm" to ("Natural Port Harcourt / Carpet Grass Sod (per m²)" to 4800.0),
        "land_artificial_turf_sqm" to ("35mm UV-Protected Artificial Grass Turf (per m²)" to 16500.0),
        "land_palm_shrub_unit" to ("Ornamental Foxtail / Royal Palm & Hedge Cluster" to 18500.0),
        "land_bollard_light_unit" to ("IP65 Weatherproof Outdoor Garden Bollard Light" to 26000.0),
        "land_sprinkler_zone_kit" to ("Pop-Up Sprinkler Heads, Valve & HDPE Zone Pipe" to 68000.0),
        "land_edging_kerb_m" to ("Decorative Garden Border Edging Kerb (per meter)" to 4500.0),
        "land_labor_per_sqm" to ("Ground Prep, Turf Laying & Garden Setup Labor (per m²)" to 2200.0),

        // Architecture & Building Design rates (NGN)
        "arch_concept_sqm" to ("Architectural Concept & 2D Floor Plan Design (per m²)" to 1800.0),
        "arch_working_sheet_set" to ("A1/A3 Construction Working Drawing Sheet Set (Set)" to 45000.0),
        "arch_3d_render_view" to ("Photorealistic 3D Exterior / Interior Render (per view)" to 38000.0),
        "arch_approval_print_lot" to ("Building Approval Blueprint Copies & ARCON Seal (Lot)" to 65000.0),
        "arch_supervision_visit" to ("Architect Design Supervision Site Visit (per visit)" to 40000.0),
        "arch_labor_per_sqm" to ("Architectural CAD Drafting & Detailing Fee (per m²)" to 2200.0),

        // Site Engineer & Development Supervision rates (NGN)
        "eng_weekly_supervision" to ("Resident / Visiting Site Engineer Weekly Log & QA (per week)" to 65000.0),
        "eng_inspection_visit" to ("Structural Rebar & Formwork Pre-Pour Inspection (per visit)" to 35000.0),
        "eng_cube_test_batch" to ("Concrete Slump & 7/28-Day Lab Cube Test Batch (per batch)" to 45000.0),
        "eng_valuation_report" to ("Contractor Interim Work Valuation Certificate (per report)" to 40000.0),
        "eng_coren_signoff_lot" to ("COREN Site Engineer QA Dossier & Snag Sign-Off (Lot)" to 55000.0),
        "eng_labor_per_visit" to ("Site Engineering Supervision & QA Labor (per visit)" to 40000.0),

        // Land Surveying & Geotechnical Soil Testing rates (NGN)
        "surv_beacon_unit" to ("Stamped Precast Concrete Boundary Survey Beacon (Each)" to 22000.0),
        "surv_redcopy_chart_lot" to ("Registered Red-Copy Survey Plan & Charting Set (Lot)" to 110000.0),
        "surv_cpt_point" to ("2.5-Ton Dutch CPT / Geotechnical Soil Boring Point (per pt)" to 95000.0),
        "surv_geotech_report_lot" to ("Signed Geotechnical Soil Bearing & Foundation Report (Lot)" to 85000.0),
        "surv_labor_per_plot" to ("Survey Field Crew & Geotechnical Investigation Fee (per plot)" to 95000.0)
    )

    fun rate(rates: Map<String, Double>, key: String): Double {
        return rates[key] ?: defaultMarketRates[key]?.second ?: 0.0
    }

    private fun fmtNgn(v: Double): String {
        return if (v % 1.0 == 0.0) {
            String.format(Locale.US, "%,.0f", v)
        } else {
            String.format(Locale.US, "%,.2f", v)
        }
    }

    internal fun flexibleLaborLine(
        name: String,
        specification: String,
        rawUnits: Double,
        singularUnit: String,
        pluralUnit: String,
        defaultUnitRate: Double,
        rule: LaborRateRule,
        rateKey: String,
        rateBatchSpecs: Map<String, Pair<Double, Double>>,
        stageOrder: Int,
        stageName: String,
        stageShare: Double = 1.0
    ): LineItemDraft {
        val cleanUnits = rawUnits.coerceAtLeast(0.0)
        val share = stageShare.coerceIn(0.01, 1.0)
        val catalogBatch = rateBatchSpecs[rateKey]?.takeIf { it.second > 1.0 }

        return when {
            rule.billingBasis == LaborBillingBasis.CUSTOM_PER_UNIT -> {
                val baseUnitRate = rule.rateNgn.coerceAtLeast(0.0)
                val unitPrice = if (share == 1.0) baseUnitRate else round(baseUnitRate * share)
                LineItemDraft(
                    category = LineItemCategory.LABOR,
                    name = name,
                    specification = "$specification • Rate: ₦${fmtNgn(baseUnitRate)}/$singularUnit",
                    quantity = cleanUnits,
                    unit = pluralUnit,
                    unitPrice = unitPrice,
                    stageOrder = stageOrder,
                    stageName = stageName
                )
            }
            rule.billingBasis == LaborBillingBasis.CUSTOM_PER_BATCH -> {
                val batchSize = rule.safeBatchSize
                val batchRate = rule.rateNgn.coerceAtLeast(0.0)
                val lots = if (rule.roundUpToFullBatch) {
                    if (cleanUnits <= 0.0) 0.0 else ceil(cleanUnits / batchSize)
                } else {
                    cleanUnits / batchSize
                }
                val unitEq = batchRate / batchSize
                val stageLotPrice = if (share == 1.0) batchRate else round(batchRate * share)
                val roundNote = if (rule.roundUpToFullBatch) ", rounded up to full lot" else ""
                LineItemDraft(
                    category = LineItemCategory.LABOR,
                    name = name,
                    specification = "$specification • ${fmt(cleanUnits)} $pluralUnit @ ₦${fmtNgn(batchRate)} per ${fmt(batchSize)} $pluralUnit (₦${fmtNgn(unitEq)}/$singularUnit$roundNote)",
                    quantity = lots,
                    unit = "${fmt(batchSize)}-$singularUnit lot",
                    unitPrice = stageLotPrice,
                    stageOrder = stageOrder,
                    stageName = stageName
                )
            }
            catalogBatch != null -> {
                val (batchRate, batchSizeRaw) = catalogBatch
                val batchSize = batchSizeRaw.coerceAtLeast(1.0)
                val lots = cleanUnits / batchSize
                val unitEq = batchRate / batchSize
                val stageLotPrice = if (share == 1.0) batchRate else round(batchRate * share)
                LineItemDraft(
                    category = LineItemCategory.LABOR,
                    name = name,
                    specification = "$specification • ${fmt(cleanUnits)} $pluralUnit @ ₦${fmtNgn(batchRate)} per ${fmt(batchSize)} $pluralUnit (₦${fmtNgn(unitEq)}/$singularUnit)",
                    quantity = lots,
                    unit = "${fmt(batchSize)}-$singularUnit lot",
                    unitPrice = stageLotPrice,
                    stageOrder = stageOrder,
                    stageName = stageName
                )
            }
            else -> LineItemDraft(
                category = LineItemCategory.LABOR,
                name = name,
                specification = specification,
                quantity = cleanUnits,
                unit = pluralUnit,
                unitPrice = defaultUnitRate,
                stageOrder = stageOrder,
                stageName = stageName
            )
        }
    }

    // -------------------------------------------------------------------------
    // 1. ALUMINUM FABRICATION (STAGE-BY-STAGE)
    // -------------------------------------------------------------------------

    fun calculateAluminum(
        config: AluminumConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int = TradeType.ALUMINUM.defaultWorkers,
        customLaborFee: Double? = null,
        logisticsFee: Double = 25000.0,
        practitionerTier: PractitionerTier = PractitionerTier.MASTER_FOREMAN,
        rateBatchSpecs: Map<String, Pair<Double, Double>> = emptyMap()
    ): CalculatedQuoteDraft {
        val validEntries = config.entries.filter { it.widthMeters > 0 && it.heightMeters > 0 && it.quantity > 0 }
        val qty = MaterialQuantityEstimator.estimateAluminumFrameQuantities(config)
        val gaugeMult = config.gauge.priceMultiplier
        val glassUnitPrice = rate(rates, config.glassOption.rateKey) *
            if (config.glassOption == GlassOption.TEMPERED_6MM) 1.25 else 1.0

        val stages = buildStages(
            startDateEpoch = startDateEpoch,
            specs = when (config.approach) {
                AluminumApproach.LABOR_AND_ACCESSORIES_ONLY -> listOf(
                    Triple("Client Profile Verification & Precision Cutting", max(1, qty.totalUnits / 5 + 1), 35),
                    Triple("Workshop Assembly, Glazing & Mosquito Netting", max(1, qty.totalUnits / 4 + 1), 35),
                    Triple("Site Anchoring, Silicone Sealing & Handover", max(1, qty.totalUnits / 4 + 1), 30)
                )
                else -> listOf(
                    Triple("Site Measurement & Profile Cutting", max(1, qty.totalUnits / 4 + 1), 30),
                    Triple("Frame Assembly, Glazing & Netting", max(2, qty.totalUnits / 3 + 1), 40),
                    Triple("Site Installation, Silicone Sealing & Handover", max(1, qty.totalUnits / 4 + 1), 30)
                )
            }
        )
        val s1 = stages[0]
        val s2 = stages[1]
        val s3 = stages[2]

        val baseUnitLabor = rate(rates, "alum_labor_per_unit") * when (config.approach) {
            AluminumApproach.FULL_SUPPLY_AND_INSTALL -> 1.0
            AluminumApproach.PRE_CUT_BY_AREA_SQM -> 0.85
            AluminumApproach.LABOR_AND_ACCESSORIES_ONLY -> 1.15
        }

        val rawItems = mutableListOf<LineItemDraft>()

        // Stage 1: Measurement & Profile Cutting
        when (config.approach) {
            AluminumApproach.FULL_SUPPLY_AND_INSTALL -> {
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Aluminum Outer Frame & Track (${config.profileFinish})",
                        specification = "${config.gauge.label} • ${fmt(qty.standardProfileLengthMeters)}m full lengths (+${config.wastagePercent.toInt()}% offcut)" +
                            tierSpec(
                                practitionerTier,
                                " • Buy full 21ft/19ft Tower/Nigalex lengths",
                                " • Verify frame wall gauge & mitre corners",
                                " • Micrometer-verified wall gauge & wind-load stiffness"
                            ),
                        quantity = qty.outerFrameLengths,
                        unit = "lengths",
                        unitPrice = rate(rates, "alum_outer_frame_6m") * gaugeMult,
                        stageOrder = s1.stageOrder,
                        stageName = s1.stageName
                    )
                )
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Sash, Interlock & Stile Profiles",
                        specification = "${config.subtype.label} • ${fmt(qty.standardProfileLengthMeters)}m lengths",
                        quantity = qty.sashAndInterlockLengths,
                        unit = "lengths",
                        unitPrice = rate(rates, "alum_sash_interlock_6m") * gaugeMult,
                        stageOrder = s1.stageOrder,
                        stageName = s1.stageName
                    )
                )
            }
            AluminumApproach.PRE_CUT_BY_AREA_SQM -> {
                val packagedRatePerSqM = (rate(rates, "alum_outer_frame_6m") * 0.72 * gaugeMult) + glassUnitPrice
                val netArea = max(qty.netGlassAreaSqM, 1.0)
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "${config.subtype.label} — Pre-Cut Glazed Package (${config.profileFinish})",
                        specification = "Area-packaged profiles & ${config.glassOption.label} (${config.gauge.label})" +
                            tierSpec(
                                practitionerTier,
                                " • Priced straight per m² supply & fix",
                                " • Confirm track gauge & corner cleats",
                                " • Micrometer-verified wall gauge & EPDM compression"
                            ),
                        quantity = netArea,
                        unit = "m²",
                        unitPrice = packagedRatePerSqM,
                        stageOrder = s1.stageOrder,
                        stageName = s1.stageName
                    )
                )
            }
            AluminumApproach.LABOR_AND_ACCESSORIES_ONLY -> Unit
        }
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: Opening Survey, Profile Cutting & Mitre Prep",
                specification = "${config.subtype.label} • Millimeter sizing & angle mitre cutting" +
                    tierSpec(
                        practitionerTier,
                        " • Measure each window opening before cutting",
                        " • Check diagonal squareness & sash clearance",
                        " • Plumb/level survey <= 2mm tolerance before fabrication"
                    ),
                rawUnits = qty.totalUnits.toDouble(),
                singularUnit = "unit",
                pluralUnit = "units",
                defaultUnitRate = round(baseUnitLabor * 0.35),
                rule = config.laborRateRule,
                rateKey = "alum_labor_per_unit",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s1.stageOrder,
                stageName = s1.stageName,
                stageShare = 0.35
            )
        )

        // Stage 2: Frame Assembly, Glazing & Netting
        if (config.approach == AluminumApproach.FULL_SUPPLY_AND_INSTALL) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = config.glassOption.label,
                    specification = "Cut-to-size incl. 8% cutting allowance (${fmt(qty.netGlassAreaSqM)}m² net)" +
                        tierSpec(
                            practitionerTier,
                            " • Cut neat glass panes w/ rubber cushion",
                            " • Use setting blocks & keep spare offcut glass",
                            " • Arissed safety edges; 6mm tempered for floor-to-ceiling bays"
                        ),
                    quantity = qty.glassAreaWithAllowanceSqM,
                    unit = "m²",
                    unitPrice = glassUnitPrice,
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
        }
        val (alumHardwareName, alumHardwareSpec) = when (config.subtype) {
            AluminumWorkSubtype.SLIDING_WINDOW_2_TRACK,
            AluminumWorkSubtype.SLIDING_WINDOW_3_TRACK,
            AluminumWorkSubtype.SLIDING_PATIO_DOOR ->
                "Sliding Rollers, Flush Latch Locks, Guides & Corner Cleats" to
                    "Heavy-duty bogie rollers & sash locks for ${qty.totalUnits} unit(s)"
            AluminumWorkSubtype.CASEMENT_WINDOW,
            AluminumWorkSubtype.PROJECTED_WINDOW ->
                "Friction Stays, Cockspur / Espagnolette Handles & Corner Cleats" to
                    "Stainless friction hinges & multi-point handles for ${qty.totalUnits} unit(s)"
            AluminumWorkSubtype.HINGED_SWING_DOOR ->
                "Heavy Butt Hinges, Cylinder Lockset & Flush Bolts" to
                    "Commercial swing door lockset & hinges for ${qty.totalUnits} unit(s)"
            AluminumWorkSubtype.OFFICE_PARTITION ->
                "Perimeter Fixing Channels, Pivot Hinges & Patch Locks" to
                    "Partition floor/ceiling channels & door patch fittings for ${qty.totalUnits} unit(s)"
        }
        rawItems.add(
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = alumHardwareName,
                specification = alumHardwareSpec + tierSpec(
                    practitionerTier,
                    " • Smooth rollers & firm window latches",
                    " • Heavy-duty bogies & stainless friction stays",
                    " • Grade 304 stainless stays & multi-point espagnolette hardware"
                ),
                quantity = qty.hardwareSets,
                unit = "sets",
                unitPrice = rate(rates, "alum_rollers_locks_set"),
                stageOrder = s2.stageOrder,
                stageName = s2.stageName
            )
        )
        if (config.includeMosquitoNet) {
            if (config.approach == AluminumApproach.FULL_SUPPLY_AND_INSTALL) {
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Mosquito Net Frame Profile (${config.profileFinish})",
                        specification = "${fmt(qty.standardProfileLengthMeters)}m net sash lengths",
                        quantity = qty.mosquitoNetFrameLengths,
                        unit = "lengths",
                        unitPrice = rate(rates, "alum_net_frame_6m"),
                        stageOrder = s2.stageOrder,
                        stageName = s2.stageName
                    )
                )
            }
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Fiberglass Anti-Mosquito Netting",
                    specification = "Half-slider / casement net coverage",
                    quantity = qty.mosquitoMeshAreaSqM,
                    unit = "m²",
                    unitPrice = rate(rates, "alum_mosquito_mesh_sqm"),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
        }
        if (config.includeBurglaryBars) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Integrated 12mm Security Burglary Grille Bars & Anchor Pins",
                    specification = "Color-matched aluminum/steel security bars built behind sliding tracks",
                    quantity = qty.totalUnits.toDouble(),
                    unit = "sets",
                    unitPrice = round(rate(rates, "alum_rollers_locks_set") * 1.35),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
        }
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: Frame Assembly, Glazing & Net Fabrication",
                specification = "Corner crimping, roller/lock fitting & mosquito net tensioning",
                rawUnits = qty.totalUnits.toDouble(),
                singularUnit = "unit",
                pluralUnit = "units",
                defaultUnitRate = round(baseUnitLabor * 0.35),
                rule = config.laborRateRule,
                rateKey = "alum_labor_per_unit",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s2.stageOrder,
                stageName = s2.stageName,
                stageShare = 0.35
            )
        )

        // Stage 3: Site Installation, Sealing & Handover
        rawItems.add(
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = "Rubber Gasket, Wool Pile, Screws & Weather Silicone",
                specification = "Perimeter waterproofing & installation consumables" +
                    tierSpec(
                        practitionerTier,
                        " • Seal outer wall gaps cleanly",
                        " • Neutral-cure exterior silicone & full wool pile",
                        " • EPDM weatherseal compression & water-test perimeter bead"
                    ),
                quantity = qty.gasketAndSiliconeSets,
                unit = "sets",
                unitPrice = rate(rates, "alum_gasket_silicone_set"),
                stageOrder = s3.stageOrder,
                stageName = s3.stageName
            )
        )
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: Site Installation, Plumb Fixing & Silicone Sealing",
                specification = "Wall anchoring, sash track balancing & waterproofing",
                rawUnits = qty.totalUnits.toDouble(),
                singularUnit = "unit",
                pluralUnit = "units",
                defaultUnitRate = round(baseUnitLabor * 0.30),
                rule = config.laborRateRule,
                rateKey = "alum_labor_per_unit",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s3.stageOrder,
                stageName = s3.stageName,
                stageShare = 0.30
            )
        )

        val phaseMap = listOf(
            AluminumPhase.SURVEY_CUTTING,
            AluminumPhase.ASSEMBLY_GLAZING_NETTING,
            AluminumPhase.SITE_ANCHORING_SEALING
        )
        val (filteredStages, finalItems) = applyPhaseFilter(
            startDateEpoch = startDateEpoch,
            rawStages = stages,
            stagePhases = phaseMap,
            rawItems = rawItems,
            selectedPhases = config.customPhases,
            customLaborFee = customLaborFee
        )
        val totalLabor = finalItems.filter { it.category == LineItemCategory.LABOR }.sumOf { it.totalPrice }
        val dimSummary = validEntries.joinToString("; ") {
            "${it.label}: ${fmt(it.width)}${it.widthUnit.shortLabel} × ${fmt(it.height)}${it.heightUnit.shortLabel} (${fmt(it.widthMeters)}m×${fmt(it.heightMeters)}m) ×${it.quantity}"
        }
        val phaseNote = phaseSuffix(config.customPhases) { it.label }

        return CalculatedQuoteDraft(
            tradeType = TradeType.ALUMINUM,
            executionMode = if (config.approach == AluminumApproach.LABOR_AND_ACCESSORIES_ONLY) QuoteExecutionMode.LABOR_ONLY else QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            scopeSummary = "${config.approach.label} • ${config.subtype.label} • ${config.gauge.label}$phaseNote",
            dimensionSummary = dimSummary.ifBlank { "No dimensions entered" },
            lineItems = finalItems,
            stages = filteredStages,
            workerCount = workerCount,
            laborFee = totalLabor,
            logisticsFee = logisticsFee
        )
    }

    // -------------------------------------------------------------------------
    // 2. WELDING & METAL WORKS (STAGE-BY-STAGE)
    // -------------------------------------------------------------------------

    fun calculateWelding(
        config: WeldingConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int = TradeType.WELDING.defaultWorkers,
        customLaborFee: Double? = null,
        logisticsFee: Double = 30000.0,
        practitionerTier: PractitionerTier = PractitionerTier.MASTER_FOREMAN,
        rateBatchSpecs: Map<String, Pair<Double, Double>> = emptyMap()
    ): CalculatedQuoteDraft {
        val validEntries = config.entries.filter { it.widthMeters > 0 && it.heightMeters > 0 && it.quantity > 0 }
        val qty = MaterialQuantityEstimator.estimateWeldingQuantities(config)
        val stdLen = config.standardLengthMeters.coerceAtLeast(4.0)
        val steelGaugeMult = config.steelWallGauge.multiplier

        val stages = buildStages(
            startDateEpoch = startDateEpoch,
            specs = when (config.approach) {
                WeldingApproach.REPAIR_REHAB_REWORK -> listOf(
                    Triple("Rust Wire-Brushing & Damaged Bar Removal", max(1, qty.totalUnits), 35),
                    Triple("Patch Re-Welding, Hinge & Lock Alignment", max(1, qty.totalUnits), 40),
                    Triple("Anti-Rust Priming & Gloss Repainting", 1, 25)
                )
                else -> listOf(
                    Triple("Steel Cutting, Jig Setup & Main Framing", max(2, qty.totalUnits + 1), 35),
                    Triple("Infill Welding, Cladding & Seam Grinding", max(2, qty.totalUnits + 1), 35),
                    Triple("Site Anchoring, Red Oxide / Gloss Finish & Handover", max(1, qty.totalUnits), 30)
                )
            }
        )
        val s1 = stages[0]
        val s2 = stages[1]
        val s3 = stages[2]

        val baseUnitLabor = rate(rates, "weld_labor_per_unit") * when (config.approach) {
            WeldingApproach.HEAVY_CUSTOM_FULL_CLAD -> 1.0
            WeldingApproach.OPEN_GRILLE_LIGHTWEIGHT -> 0.82
            WeldingApproach.REPAIR_REHAB_REWORK -> 0.65
        }

        val rawItems = mutableListOf(
            // Stage 1: Cutting & Main Framing
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = if (config.approach == WeldingApproach.REPAIR_REHAB_REWORK) {
                    "Patch & Reinforcement Steel: ${config.steelSection.label}"
                } else {
                    "Primary Frame: ${config.steelSection.label}"
                },
                specification = "${config.steelWallGauge.label} • ${config.approach.label} (${fmt(stdLen)}m full lengths, +${config.wastagePercent.toInt()}% offcut)" +
                    tierSpec(
                        practitionerTier,
                        " • Count 20ft (6m) pipes directly at yard",
                        " • Check steel wall gauge & weld diagonal gate braces",
                        " • Vernier caliper gauge check & continuous E6013 bevel welding"
                    ),
                quantity = qty.frameLengths,
                unit = "lengths",
                unitPrice = round(rate(rates, config.steelSection.rateKey) * steelGaugeMult),
                stageOrder = s1.stageOrder,
                stageName = s1.stageName
            ),
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = "Infill Pickets / Crossbars (16/20mm Square Pipe)",
                specification = "Bar spacing ~${config.barSpacingMm.toInt()}mm • ${config.steelWallGauge.label} • ${config.designStyle}",
                quantity = qty.infillBarLengths,
                unit = "lengths",
                unitPrice = round(rate(rates, "weld_infill_bar_6m") * steelGaugeMult),
                stageOrder = s1.stageOrder,
                stageName = s1.stageName
            ),
            flexibleLaborLine(
                name = "Workmanship: Steel Marking, Cutting & Frame Jig Tack-Up",
                specification = "${config.subtype.label} • Diagonal squareness & cut preparation" +
                    tierSpec(
                        practitionerTier,
                        " • Measure clear gate opening on site first",
                        " • Jig-clamp frame flat to prevent gate warp",
                        " • Diagonal alignment <= 3mm; gusseted corner stiffeners"
                    ),
                rawUnits = qty.totalUnits.toDouble(),
                singularUnit = "unit",
                pluralUnit = "units",
                defaultUnitRate = round(baseUnitLabor * 0.30),
                rule = config.laborRateRule,
                rateKey = "weld_labor_per_unit",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s1.stageOrder,
                stageName = s1.stageName,
                stageShare = 0.30
            )
        )

        // Stage 2: Infill Welding, Cladding & Seam Grinding
        if (qty.sheetPanelsCount > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Mild Steel Sheet 1.5mm (4ft × 8ft)",
                    specification = "Gate/Door cladding panel (${config.steelWallGauge.label})" +
                        tierSpec(
                            practitionerTier,
                            " • Standard 4x8 mild steel sheet",
                            " • Stagger tack-welds to avoid sheet buckling",
                            " • Controlled-amp intermittent stitch weld & flat sheet bracing"
                        ),
                    quantity = qty.sheetPanelsCount,
                    unit = "sheets",
                    unitPrice = round(rate(rates, "weld_sheet_4x8") * steelGaugeMult),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
        }
        if (config.includeBodyFillerPutty) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Auto Body Filler Putty, Hardener & Abrasive Paper",
                    specification = "Flush weld-joint smoothing prior to red-oxide & spray gloss",
                    quantity = qty.totalUnits.toDouble(),
                    unit = "tins",
                    unitPrice = 7500.0,
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
        }
        rawItems.addAll(
            listOf(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Welding Electrodes (Gauge 10/12)",
                    specification = "Structural & tack welding",
                    quantity = qty.electrodePackets,
                    unit = "packets",
                    unitPrice = rate(rates, "weld_electrode_pkt"),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                ),
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Cutting & Grinding Discs",
                    specification = if (config.approach == WeldingApproach.REPAIR_REHAB_REWORK) "Heavy rust-stripping & cutting discs" else "4.5\" & 9\" abrasive discs",
                    quantity = qty.discSets,
                    unit = "sets",
                    unitPrice = rate(rates, "weld_disc_set"),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                ),
                flexibleLaborLine(
                    name = "Workmanship: Full Arc Welding, Sheet Cladding & Smooth Grinding",
                    specification = "Continuous seam welds & flush dressing on all joints" +
                        tierSpec(
                            practitionerTier,
                            " • Smooth out visible welds neatly",
                            " • Clean weld slag & grind joints flush before primer",
                            " • Calibrated E6013 amp control; flush dress & putty fairing"
                        ),
                    rawUnits = qty.totalUnits.toDouble(),
                    singularUnit = "unit",
                    pluralUnit = "units",
                    defaultUnitRate = round(baseUnitLabor * 0.42),
                    rule = config.laborRateRule,
                    rateKey = "weld_labor_per_unit",
                    rateBatchSpecs = rateBatchSpecs,
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName,
                    stageShare = 0.42
                )
            )
        )

        // Stage 3: Site Anchoring, Priming & Gloss Finish
        val (weldHardwareName, weldHardwareSpec, weldHardwarePrice) = when (config.subtype) {
            WeldingWorkSubtype.DOUBLE_SWING_GATE,
            WeldingWorkSubtype.SLIDING_GATE,
            WeldingWorkSubtype.STEEL_SECURITY_DOOR -> Triple(
                "Heavy Hinges, Gate Lock / Rollers & Track",
                "Heavy-duty hinges, bearing rollers & lockset for ${qty.totalUnits} unit(s)",
                rate(rates, "weld_hardware_set")
            )
            WeldingWorkSubtype.WINDOW_BURGLARY,
            WeldingWorkSubtype.STAIRCASE_RAILING,
            WeldingWorkSubtype.CARPORT_CANOPY -> Triple(
                "Wall Anchor Lugs, Rawl / Expansion Bolts & End Caps",
                "Masonry/concrete anchor brackets & finishing caps for ${qty.totalUnits} unit(s)",
                round(rate(rates, "weld_hardware_set") * 0.30)
            )
        }
        rawItems.add(
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = weldHardwareName,
                specification = weldHardwareSpec,
                quantity = qty.totalUnits.toDouble(),
                unit = "sets",
                unitPrice = weldHardwarePrice,
                stageOrder = s3.stageOrder,
                stageName = s3.stageName
            )
        )
        if (qty.paintTins > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Red Oxide Anti-Rust Primer & Gloss Finish",
                    specification = "4L primer/paint tins + thinner" +
                        tierSpec(
                            practitionerTier,
                            " • Apply red oxide first before final gloss",
                            " • Wire-brush rust scale & coat dry steel immediately",
                            " • Degrease mill scale, zinc/red-oxide barrier & dual gloss finish"
                        ),
                    quantity = qty.paintTins,
                    unit = "tins",
                    unitPrice = rate(rates, "weld_primer_paint_tin"),
                    stageOrder = s3.stageOrder,
                    stageName = s3.stageName
                )
            )
        }
        if (config.includeSiteGeneratorFuel) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Site Welding Generator Fuel & Oil Allowance",
                    specification = "Portable arc welding power support on un-electrified site",
                    quantity = qty.totalUnits.toDouble(),
                    unit = "days/pts",
                    unitPrice = 9500.0,
                    stageOrder = s3.stageOrder,
                    stageName = s3.stageName
                )
            )
        }
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: Site Anchoring, Lock Fitting & Anti-Rust Spray Finish",
                specification = "Concrete lug anchoring, hinge leveling & dual-coat finish",
                rawUnits = qty.totalUnits.toDouble(),
                singularUnit = "unit",
                pluralUnit = "units",
                defaultUnitRate = round(baseUnitLabor * 0.28),
                rule = config.laborRateRule,
                rateKey = "weld_labor_per_unit",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s3.stageOrder,
                stageName = s3.stageName,
                stageShare = 0.28
            )
        )

        val phaseMap = listOf(
            WeldingPhase.CUTTING_FRAMING,
            WeldingPhase.INFILL_WELDING_CLADDING,
            WeldingPhase.SITE_ANCHORING_PAINTING
        )
        val (filteredStages, finalItems) = applyPhaseFilter(
            startDateEpoch = startDateEpoch,
            rawStages = stages,
            stagePhases = phaseMap,
            rawItems = rawItems,
            selectedPhases = config.customPhases,
            customLaborFee = customLaborFee
        )
        val totalLabor = finalItems.filter { it.category == LineItemCategory.LABOR }.sumOf { it.totalPrice }
        val dimSummary = validEntries.joinToString("; ") {
            "${it.label}: ${fmt(it.width)}${it.widthUnit.shortLabel} × ${fmt(it.height)}${it.heightUnit.shortLabel} (${fmt(it.widthMeters)}m×${fmt(it.heightMeters)}m) ×${it.quantity}"
        }
        val phaseNote = phaseSuffix(config.customPhases) { it.label }

        return CalculatedQuoteDraft(
            tradeType = TradeType.WELDING,
            executionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            scopeSummary = "${config.approach.label} • ${config.subtype.label} • ${config.steelSection.label}$phaseNote",
            dimensionSummary = dimSummary.ifBlank { "No dimensions entered" },
            lineItems = finalItems,
            stages = filteredStages,
            workerCount = workerCount,
            laborFee = totalLabor,
            logisticsFee = logisticsFee
        )
    }

    // -------------------------------------------------------------------------
    // 3. BLOCKWORK & MASONRY (NIGERIAN STAGE-BY-STAGE EXECUTION)
    // -------------------------------------------------------------------------

    fun calculateBlockwork(
        config: BlockworkConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int = TradeType.BLOCKWORK.defaultWorkers,
        customLaborFee: Double? = null,
        logisticsFee: Double = 45000.0,
        practitionerTier: PractitionerTier = PractitionerTier.MASTER_FOREMAN,
        rateBatchSpecs: Map<String, Pair<Double, Double>> = emptyMap()
    ): CalculatedQuoteDraft {
        if (config.customPhases.isNotEmpty()) {
            return calculateBlockworkCustomPhases(
                config = config,
                rates = rates,
                startDateEpoch = startDateEpoch,
                workerCount = workerCount,
                customLaborFee = customLaborFee,
                logisticsFee = logisticsFee,
                practitionerTier = practitionerTier,
                rateBatchSpecs = rateBatchSpecs
            )
        }
        val qty = MaterialQuantityEstimator.estimateBlockworkQuantities(config)
        val blockUnitRate = rate(rates, config.blockSize.rateKey)
        val includeConcreteAndRebar = config.approach != BlockworkApproach.MASONRY_LAYING_ONLY &&
            config.includeFootingConcreteAndLintel

        val blocksPerDayPerMason = 95.0
        val masons = max(1, (workerCount + 1) / 2)
        val totalLayingDays = ceil(qty.netBlocksRequired / (blocksPerDayPerMason * masons)).toInt().coerceAtLeast(2)

        val stageSpecs = buildList {
            if (config.scope.includesFoundation) {
                add(Triple("Site Setting Out & Trench Excavation (Diggers)", max(2, totalLayingDays / 5), 12))
                if (includeConcreteAndRebar) {
                    add(Triple("Foundation Footing Concrete Mixing & Casting", max(1, totalLayingDays / 6), 14))
                }
                add(Triple("Foundation Blockwork & Backfilling", max(2, totalLayingDays / 3), 24))
            }
            if (config.scope.includesSuperstructure) {
                add(Triple("Superstructure Blockwork Raising", max(3, totalLayingDays / 2), 26))
                if (includeConcreteAndRebar) {
                    add(Triple("Lintel, Pillars & Roof-Beam Concrete Casting", max(2, totalLayingDays / 3), 14))
                }
            }
            if (config.approach == BlockworkApproach.FULL_BLOCKWORK_WITH_PLASTERING) {
                add(Triple("12mm Two-Face Wall Rendering / Plastering", max(3, totalLayingDays / 2), 10))
            }
        }
        val stages = buildStages(startDateEpoch, stageSpecs)
        var stageCursor = 0

        val rawItems = mutableListOf<LineItemDraft>()

        if (config.scope.includesFoundation) {
            // Stage 1: Setting Out & Diggers Trench Excavation (per center-line meter)
            val digStage = stages[stageCursor++]
            if (config.settingOutIncluded) {
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Setting-Out Timber Pegs, Profile Boards & Mason Lines",
                        specification = "3-4-5 squareness pegging & trench line marking (${fmt(qty.trenchCenterLineMeters)}m run)" +
                            tierSpec(
                                practitionerTier,
                                " • Peg corners squarely w/ nylon line",
                                " • Profile board datum & 3-4-5 diagonal check",
                                " • Theodolite/3-4-5 squareness & inverted trench datum"
                            ),
                        quantity = 1.0,
                        unit = "lot",
                        unitPrice = rate(rates, "setting_out_pegs_lot"),
                        stageOrder = digStage.stageOrder,
                        stageName = digStage.stageName
                    )
                )
            }
            rawItems.add(
                flexibleLaborLine(
                    name = "Foundation Trench Diggers Workmanship (Center-Line)",
                    specification = "Center-line run: ${fmt(qty.trenchCenterLineMeters)}m total length (${fmt(qty.trenchWidthMeters)}m wide × ${fmt(qty.foundationDepthMeters)}m deep)",
                    rawUnits = qty.trenchCenterLineMeters,
                    singularUnit = "meter",
                    pluralUnit = "meters",
                    defaultUnitRate = rate(rates, "diggers_trench_m"),
                    rule = LaborRateRule(),
                    rateKey = "diggers_trench_m",
                    rateBatchSpecs = rateBatchSpecs,
                    stageOrder = digStage.stageOrder,
                    stageName = digStage.stageName
                )
            )

            // Stage 2: Foundation Footing Concrete Mixing & Casting (before laying blocks)
            if (includeConcreteAndRebar) {
                val footStage = stages[stageCursor++]
                rawItems.addAll(
                    listOf(
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "Footing Portland Cement (50kg Bags)",
                            specification = "Strip footing concrete (${fmt(qty.trenchWidthMeters)}m × 150mm) • ${config.concreteMixGrade.specNote}" +
                                tierSpec(
                                    practitionerTier,
                                    " • Batch clean headpans onto damp trench",
                                    " • Level & ram trench bed before pouring concrete",
                                    " • COREN Grade C15/C20 controlled w/c <= 0.50 (42.5N)"
                                ),
                            quantity = qty.footingCementBags,
                            unit = "bags",
                            unitPrice = rate(rates, "cement_bag_50kg"),
                            stageOrder = footStage.stageOrder,
                            stageName = footStage.stageName
                        ),
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "Footing Sharp River Sand",
                            specification = "Washed sharp sand for foundation concrete base",
                            quantity = qty.footingSandTonnes,
                            unit = "tonnes",
                            unitPrice = rate(rates, "sharp_sand_tonne"),
                            stageOrder = footStage.stageOrder,
                            stageName = footStage.stageName
                        ),
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "Footing Crushed Granite (3/4 Inch)",
                            specification = "Strip footing aggregate pour before foundation block laying",
                            quantity = qty.footingGraniteTonnes,
                            unit = "tonnes",
                            unitPrice = rate(rates, "granite_tonne"),
                            stageOrder = footStage.stageOrder,
                            stageName = footStage.stageName
                        ),
                        flexibleLaborLine(
                            name = "Workmanship: Foundation Footing Concrete Mixing & Casting",
                            specification = "Batching cement, sharp sand & granite, trench leveling & compaction",
                            rawUnits = qty.footingCementBags,
                            singularUnit = "bag mixed",
                            pluralUnit = "bags mixed",
                            defaultUnitRate = rate(rates, "concrete_casting_gang_bag"),
                            rule = config.ancillaryLaborRule,
                            rateKey = "concrete_casting_gang_bag",
                            rateBatchSpecs = rateBatchSpecs,
                            stageOrder = footStage.stageOrder,
                            stageName = footStage.stageName
                        )
                    )
                )
            }

            // Stage 3: Foundation Blockwork & Backfilling
            val fdnBlockStage = stages[stageCursor++]
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "${config.blockSize.label} — Foundation Courses",
                    specification = "${fmt(qty.foundationWallAreaSqM)}m² substructure walling (${qty.foundationDepthMeters}m depth)" +
                        tierSpec(
                            practitionerTier,
                            " • Buy strong vibrated blocks for ground",
                            " • Inspect ring & vibration density before offload",
                            " • NIS 87 compliant (>= 3.45 N/mm² for 9\", >= 2.50 N/mm² for 6\")"
                        ),
                    quantity = qty.foundationBlocks.toDouble(),
                    unit = "blocks",
                    unitPrice = blockUnitRate,
                    stageOrder = fdnBlockStage.stageOrder,
                    stageName = fdnBlockStage.stageName
                )
            )
            if (qty.foundationPlusDamagesBlocks > 0) {
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.DAMAGES_PLUS,
                        name = "Foundation Block Breakage Buffer (+${fmt(config.plusDamagesPercent)}%)",
                        specification = "Offloading & foundation corner cut buffer",
                        quantity = qty.foundationPlusDamagesBlocks.toDouble(),
                        unit = "blocks",
                        unitPrice = blockUnitRate,
                        stageOrder = fdnBlockStage.stageOrder,
                        stageName = fdnBlockStage.stageName
                    )
                )
            }
            if (qty.foundationMinusDamagesBlocks > 0) {
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.DAMAGES_MINUS,
                        name = "Foundation Breakage Deduction (-${fmt(config.minusDamagesPercent)}%)",
                        specification = "Expected site breakage salvage allowance",
                        quantity = qty.foundationMinusDamagesBlocks.toDouble(),
                        unit = "blocks",
                        unitPrice = blockUnitRate,
                        stageOrder = fdnBlockStage.stageOrder,
                        stageName = fdnBlockStage.stageName
                    )
                )
            }
            rawItems.addAll(
                listOf(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Foundation Mortar Cement (50kg Bags)",
                        specification = "${config.mortarMixRatio.label} for foundation block laying",
                        quantity = qty.foundationMortarCementBags,
                        unit = "bags",
                        unitPrice = rate(rates, "cement_bag_50kg"),
                        stageOrder = fdnBlockStage.stageOrder,
                        stageName = fdnBlockStage.stageName
                    ),
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Foundation Mortar Sharp Sand",
                        specification = "Bedding & jointing mortar sand",
                        quantity = qty.foundationMortarSandTonnes,
                        unit = "tonnes",
                        unitPrice = rate(rates, "sharp_sand_tonne"),
                        stageOrder = fdnBlockStage.stageOrder,
                        stageName = fdnBlockStage.stageName
                    ),
                    flexibleLaborLine(
                        name = "Workmanship: Foundation Block Laying & Trench Backfilling",
                        specification = "Mason gang foundation courses to DPC level + earth backfill",
                        rawUnits = qty.foundationBlocks.toDouble(),
                        singularUnit = "block",
                        pluralUnit = "blocks",
                        defaultUnitRate = rate(rates, "mason_labor_per_block"),
                        rule = config.laborRateRule,
                        rateKey = "mason_labor_per_block",
                        rateBatchSpecs = rateBatchSpecs,
                        stageOrder = fdnBlockStage.stageOrder,
                        stageName = fdnBlockStage.stageName
                    )
                )
            )
            if (config.includeHardcoreDpmAndOversite) {
                val floorApproxSqM = ((qty.totalWallRunMeters * 2.2) * 10.0).toInt() / 10.0
                val dpmRolls = ceil(floorApproxSqM / 120.0).coerceAtLeast(1.0)
                val oversiteCementBags = ceil(floorApproxSqM / 2.6).coerceAtLeast(8.0)
                rawItems.addAll(
                    listOf(
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "Damp-Proof Membrane (DPM 1000G Polythene) & Oversite Hardcore",
                            specification = "Anti-rising damp polythene barrier & hardcore compacting (~${fmt(floorApproxSqM)}m²)",
                            quantity = dpmRolls,
                            unit = "rolls",
                            unitPrice = 38000.0,
                            stageOrder = fdnBlockStage.stageOrder,
                            stageName = fdnBlockStage.stageName
                        ),
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "German Floor / Oversite Blinding Concrete Cement (50kg)",
                            specification = "100mm thick oversite slab concrete over DPM",
                            quantity = oversiteCementBags,
                            unit = "bags",
                            unitPrice = rate(rates, "cement_bag_50kg"),
                            stageOrder = fdnBlockStage.stageOrder,
                            stageName = fdnBlockStage.stageName
                        )
                    )
                )
            }
        }

        if (config.scope.includesSuperstructure) {
            // Superstructure Blockwork Raising
            val supStage = stages[stageCursor++]
            rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "${config.blockSize.label} — Superstructure Raising",
                        specification = "${fmt(qty.netSuperstructureAreaSqM)}m² net walls (after ${fmt(config.openingsDeductionSqM)}m² doors/windows)" +
                            tierSpec(
                                practitionerTier,
                                " • Keep mason line tight & plumb per course",
                                " • Pre-wet blocks & hold clean half-bond joints",
                                " • Plumb <= 3mm/m; NIS 87 strength & 7-day curing"
                            ),
                        quantity = qty.superstructureBlocks.toDouble(),
                        unit = "blocks",
                        unitPrice = blockUnitRate,
                        stageOrder = supStage.stageOrder,
                        stageName = supStage.stageName
                    )
                )
            if (qty.superstructurePlusDamagesBlocks > 0) {
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.DAMAGES_PLUS,
                        name = "Superstructure Block Breakage Buffer (+${fmt(config.plusDamagesPercent)}%)",
                        specification = "Scaffolding & lintel-to-eaves cutting buffer",
                        quantity = qty.superstructurePlusDamagesBlocks.toDouble(),
                        unit = "blocks",
                        unitPrice = blockUnitRate,
                        stageOrder = supStage.stageOrder,
                        stageName = supStage.stageName
                    )
                )
            }
            if (qty.superstructureMinusDamagesBlocks > 0) {
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.DAMAGES_MINUS,
                        name = "Superstructure Breakage Deduction (-${fmt(config.minusDamagesPercent)}%)",
                        specification = "Expected handling breakage salvage adjustment",
                        quantity = qty.superstructureMinusDamagesBlocks.toDouble(),
                        unit = "blocks",
                        unitPrice = blockUnitRate,
                        stageOrder = supStage.stageOrder,
                        stageName = supStage.stageName
                    )
                )
            }
            rawItems.addAll(
                listOf(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Superstructure Mortar Cement (50kg Bags)",
                        specification = "${config.mortarMixRatio.label} for wall raising",
                        quantity = qty.superstructureMortarCementBags,
                        unit = "bags",
                        unitPrice = rate(rates, "cement_bag_50kg"),
                        stageOrder = supStage.stageOrder,
                        stageName = supStage.stageName
                    ),
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Superstructure Mortar Sharp Sand",
                        specification = "Walling mortar aggregate",
                        quantity = qty.superstructureMortarSandTonnes,
                        unit = "tonnes",
                        unitPrice = rate(rates, "sharp_sand_tonne"),
                        stageOrder = supStage.stageOrder,
                        stageName = supStage.stageName
                    ),
                    flexibleLaborLine(
                        name = "Workmanship: Superstructure Block Laying (Wall Raising)",
                        specification = "Plumb alignment from DPC through window sill & overhead courses",
                        rawUnits = qty.superstructureBlocks.toDouble(),
                        singularUnit = "block",
                        pluralUnit = "blocks",
                        defaultUnitRate = rate(rates, "mason_labor_per_block"),
                        rule = config.laborRateRule,
                        rateKey = "mason_labor_per_block",
                        rateBatchSpecs = rateBatchSpecs,
                        stageOrder = supStage.stageOrder,
                        stageName = supStage.stageName
                    )
                )
            )

            // Lintel, Pillars & Roof-Beam Concrete Casting (Before Roofing)
            if (includeConcreteAndRebar) {
                val lintelStage = stages[stageCursor++]
                rawItems.addAll(
                    listOf(
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "Lintel & Roof-Beam Portland Cement (50kg Bags)",
                            specification = "1:2:4 reinforced lintel, corner pillars & roof tie-beam before roofing" +
                                tierSpec(
                                    practitionerTier,
                                    " • 1:2:4 granite mix with Y12 bars & Y8 links",
                                    " • >= 150mm lintel wall bearing & strong plank props",
                                    " • Grade C20 1:2:4 poker-vibrated; 25mm cover, 7d cure"
                                ),
                            quantity = qty.lintelCementBags,
                            unit = "bags",
                            unitPrice = rate(rates, "cement_bag_50kg"),
                            stageOrder = lintelStage.stageOrder,
                            stageName = lintelStage.stageName
                        ),
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "Lintel & Beam Sharp River Sand",
                            specification = "Structural concrete casting sand",
                            quantity = qty.lintelSandTonnes,
                            unit = "tonnes",
                            unitPrice = rate(rates, "sharp_sand_tonne"),
                            stageOrder = lintelStage.stageOrder,
                            stageName = lintelStage.stageName
                        ),
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "Lintel & Beam Crushed Granite (3/4 Inch)",
                            specification = "Structural coarse aggregate for lintels & tie-beams",
                            quantity = qty.lintelGraniteTonnes,
                            unit = "tonnes",
                            unitPrice = rate(rates, "granite_tonne"),
                            stageOrder = lintelStage.stageOrder,
                            stageName = lintelStage.stageName
                        ),
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "Y12 High-Yield Reinforcement Rod (12m)",
                            specification = "4-bar continuous beam & column starter steel",
                            quantity = qty.rebarY12Lengths12m,
                            unit = "lengths",
                            unitPrice = rate(rates, "rebar_y12_12m"),
                            stageOrder = lintelStage.stageOrder,
                            stageName = lintelStage.stageName
                        ),
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "Y8 Stirrup Link Iron Rod (12m)",
                            specification = "Beam/pillar rings spaced @ 200mm centers",
                            quantity = qty.rebarY8Lengths12m,
                            unit = "lengths",
                            unitPrice = rate(rates, "rebar_y8_12m"),
                            stageOrder = lintelStage.stageOrder,
                            stageName = lintelStage.stageName
                        ),
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "Binding Wire",
                            specification = "Rebar cage & stirrup tying",
                            quantity = qty.bindingWireRolls,
                            unit = "rolls",
                            unitPrice = rate(rates, "binding_wire_roll"),
                            stageOrder = lintelStage.stageOrder,
                            stageName = lintelStage.stageName
                        ),
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "1×12 Lintel & Beam Formwork Planks (12ft)",
                            specification = "Carpentry shuttering boards before roof wall-plate",
                            quantity = qty.formworkPlanksCount,
                            unit = "lengths",
                            unitPrice = rate(rates, "lintel_formwork_12ft"),
                            stageOrder = lintelStage.stageOrder,
                            stageName = lintelStage.stageName
                        ),
                        flexibleLaborLine(
                            name = "Workmanship: Iron Bending & Lintel Formwork Shuttering",
                            specification = "Steel cage cutting/tying + carpentry props & formwork boarding",
                            rawUnits = qty.totalWallRunMeters,
                            singularUnit = "meter",
                            pluralUnit = "meters",
                            defaultUnitRate = rate(rates, "iron_bender_labor_m"),
                            rule = LaborRateRule(),
                            rateKey = "iron_bender_labor_m",
                            rateBatchSpecs = rateBatchSpecs,
                            stageOrder = lintelStage.stageOrder,
                            stageName = lintelStage.stageName
                        ),
                        flexibleLaborLine(
                            name = "Workmanship: Lintel & Roof-Beam Concrete Casting",
                            specification = "Concrete mixing, lifting, poker vibration & pouring before roofing",
                            rawUnits = qty.lintelCementBags,
                            singularUnit = "bag mixed",
                            pluralUnit = "bags mixed",
                            defaultUnitRate = rate(rates, "concrete_casting_gang_bag"),
                            rule = config.ancillaryLaborRule,
                            rateKey = "concrete_casting_gang_bag",
                            rateBatchSpecs = rateBatchSpecs,
                            stageOrder = lintelStage.stageOrder,
                            stageName = lintelStage.stageName
                        )
                    )
                )
            }
        }

        // Plastering Stage
        if (config.approach == BlockworkApproach.FULL_BLOCKWORK_WITH_PLASTERING && qty.plasterCementBags50Kg > 0) {
            val plasterStage = stages[stageCursor]
            rawItems.addAll(
                listOf(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Plastering Cement (50kg Bags)",
                        specification = "12mm two-face sand-cement rendering (${fmt(qty.plasterAreaSqM)}m²)" +
                            tierSpec(
                                practitionerTier,
                                " • Smooth screened plaster sand mix",
                                " • Pre-wet walls & set plumb screed dots",
                                " • 12-15mm 1:5 render; straight-edge <= 3mm flatness"
                            ),
                        quantity = qty.plasterCementBags50Kg,
                        unit = "bags",
                        unitPrice = rate(rates, "cement_bag_50kg"),
                        stageOrder = plasterStage.stageOrder,
                        stageName = plasterStage.stageName
                    ),
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Fine Plastering Sand",
                        specification = "Screened rendering sand",
                        quantity = qty.plasterSandTonnes,
                        unit = "tonnes",
                        unitPrice = rate(rates, "sharp_sand_tonne"),
                        stageOrder = plasterStage.stageOrder,
                        stageName = plasterStage.stageName
                    ),
                    flexibleLaborLine(
                        name = "Workmanship: 12mm Two-Face Wall Plastering & Rendering",
                        specification = "Plumb screed dots, float leveling & smooth sponge finish",
                        rawUnits = qty.plasterAreaSqM,
                        singularUnit = "m²",
                        pluralUnit = "m²",
                        defaultUnitRate = rate(rates, "plaster_labor_sqm"),
                        rule = config.ancillaryLaborRule,
                        rateKey = "plaster_labor_sqm",
                        rateBatchSpecs = rateBatchSpecs,
                        stageOrder = plasterStage.stageOrder,
                        stageName = plasterStage.stageName
                    )
                )
            )
        }

        val finalItems = applyCustomLaborOverride(rawItems, customLaborFee)
        val totalLabor = finalItems.filter { it.category == LineItemCategory.LABOR }.sumOf { it.totalPrice }

        val dimSummary = buildString {
            append("Total Center-Line: ${fmt(qty.totalWallRunMeters)}m")
            if (config.scope.includesFoundation) {
                append(" • Trench Digging: ${fmt(qty.trenchCenterLineMeters)}m (${fmt(qty.trenchWidthMeters)}m wide × ${fmt(qty.foundationDepthMeters)}m deep)")
            }
            if (config.scope.includesSuperstructure) {
                append(" • Wall Height: ${fmt(config.superstructureHeight)}${config.superstructureHeightUnit.shortLabel} (${fmt(qty.superstructureHeightMeters)}m)")
            }
        }

        return CalculatedQuoteDraft(
            tradeType = TradeType.BLOCKWORK,
            executionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            scopeSummary = "${config.approach.label} • ${config.scope.label} • ${config.blockSize.label}",
            dimensionSummary = dimSummary,
            lineItems = finalItems,
            stages = stages,
            workerCount = workerCount,
            laborFee = totalLabor,
            logisticsFee = logisticsFee,
            blockDamageSummary = qty.damageSummary
        )
    }

    // -------------------------------------------------------------------------
    // 3B. IRON BENDING & REBAR FABRICATION (STAGE-BY-STAGE)
    // -------------------------------------------------------------------------

    fun calculateIronBending(
        config: IronBendingConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int = TradeType.IRON_BENDING.defaultWorkers,
        customLaborFee: Double? = null,
        logisticsFee: Double = 30000.0,
        practitionerTier: PractitionerTier = PractitionerTier.MASTER_FOREMAN,
        rateBatchSpecs: Map<String, Pair<Double, Double>> = emptyMap()
    ): CalculatedQuoteDraft {
        val qty = MaterialQuantityEstimator.estimateIronBendingQuantities(config)
        val primaryRate = rate(rates, config.primaryGrade.rateKey)
        val stirrupRate = rate(rates, config.stirrupGrade.rateKey)
        val wireRate = rate(rates, "binding_wire_roll")
        val spacerRate = rate(rates, "iron_spacer_block_pkt")
        val discRate = rate(rates, "iron_cutting_disc_pkt")
        val baseLaborPerBar = rate(rates, "iron_bender_bar_labor")

        val stages = buildStages(
            startDateEpoch = startDateEpoch,
            specs = listOf(
                Triple("Footing Mats & Ground Beam Rebar Cage", max(1, (qty.footingPrimaryBars12m / 18.0).toInt() + 1), 25),
                Triple("Columns & Pillars Vertical Rebar Baskets", max(1, (qty.columnMainBars12m / 18.0).toInt() + 1), 30),
                Triple("Lintels, Ring Beams & Shear Links", max(1, (qty.lintelBeamMainBars12m / 16.0).toInt() + 1), 20),
                Triple("Decking Slab Steel Mat & Staircase Cage", max(1, (qty.slabAndStairBars12m / 24.0).toInt() + 1), 25)
            )
        )
        val rawItems = mutableListOf<LineItemDraft>()

        fun addBarStageItems(
            stage: StageEstimateDraft,
            primaryBars: Double,
            stirrupBars: Double,
            mainTitle: String,
            mainSpec: String,
            stirrupTitle: String,
            laborName: String,
            laborSpec: String
        ) {
            if (primaryBars > 0.0) {
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "${config.primaryGrade.shortCode} $mainTitle (12m lengths)",
                        specification = mainSpec + tierSpec(
                            practitionerTier,
                            " • Check clean full 12m bars at yard",
                            " • Verify SON stamp & ribbed deformation before cutting",
                            " • BS 4449 tensile test cert & 40d lap-length compliance"
                        ),
                        quantity = primaryBars,
                        unit = "lengths",
                        unitPrice = primaryRate,
                        stageOrder = stage.stageOrder,
                        stageName = stage.stageName
                    )
                )
            }
            if (stirrupBars > 0.0) {
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "${config.stirrupGrade.shortCode} $stirrupTitle (12m lengths)",
                        specification = "Stirrups bent @ ${config.stirrupSpacingMm.toInt()}mm c/c with 135° seismic hooks",
                        quantity = stirrupBars,
                        unit = "lengths",
                        unitPrice = stirrupRate,
                        stageOrder = stage.stageOrder,
                        stageName = stage.stageName
                    )
                )
            }
            val stageBars = primaryBars + stirrupBars
            if (stageBars > 0.0) {
                val stageWire = max(1.0, ceil(stageBars / 32.0))
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "16G Soft Annealed Binding Wire",
                        specification = "Double-twist wire tying for cage rigidity before concrete pour",
                        quantity = stageWire,
                        unit = "rolls",
                        unitPrice = wireRate,
                        stageOrder = stage.stageOrder,
                        stageName = stage.stageName
                    )
                )
                if (config.includeSpacerBlocksAndAntiRust) {
                    val stageSpacer = max(1.0, ceil(stageBars / 45.0))
                    rawItems.add(
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "Concrete Cover Spacer Biscuits (25–50mm)",
                            specification = "Maintains concrete cover gap inside carpenter's wood formwork",
                            quantity = stageSpacer,
                            unit = "packs",
                            unitPrice = spacerRate,
                            stageOrder = stage.stageOrder,
                            stageName = stage.stageName
                        )
                    )
                }
                val stageDiscs = max(1.0, ceil(stageBars / 60.0))
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Rebar Cutting Discs",
                        specification = "Steel cut-off consumables for bench fabrication",
                        quantity = stageDiscs,
                        unit = "packs",
                        unitPrice = discRate,
                        stageOrder = stage.stageOrder,
                        stageName = stage.stageName
                    )
                )
                rawItems.add(
                    flexibleLaborLine(
                        name = laborName,
                        specification = laborSpec,
                        rawUnits = stageBars,
                        singularUnit = "bar",
                        pluralUnit = "12m bars",
                        defaultUnitRate = baseLaborPerBar,
                        rule = config.laborRateRule,
                        rateKey = "iron_bender_bar_labor",
                        rateBatchSpecs = rateBatchSpecs,
                        stageOrder = stage.stageOrder,
                        stageName = stage.stageName,
                        stageShare = 1.0
                    )
                )
            }
        }

        addBarStageItems(
            stage = stages[0],
            primaryBars = qty.footingPrimaryBars12m,
            stirrupBars = qty.footingStirrupBars12m,
            mainTitle = "Footing Pad Mats & Ground Beam Main Bars",
            mainSpec = "${config.footingPadCount} pad mats + ${fmt(config.groundBeamMeters)}m ground beam",
            stirrupTitle = "Ground Beam Stirrup Links",
            laborName = "Workmanship: Footing Mesh & Ground Beam Cutting/Tying",
            laborSpec = "Cut, bend hooks & tie footing baskets"
        )
        addBarStageItems(
            stage = stages[1],
            primaryBars = qty.columnMainBars12m,
            stirrupBars = qty.columnStirrupBars12m,
            mainTitle = "Column / Pillar Vertical Bars",
            mainSpec = "${config.columnCount} columns × ${config.barsPerColumn} bars @ ${fmt(config.columnHeightMeters)}m",
            stirrupTitle = "Column Lateral Tie Stirrups",
            laborName = "Workmanship: Column / Pillar Cage Fabrication & Standing",
            laborSpec = "Splice column starters, tie links & align inside wood formwork"
        )
        addBarStageItems(
            stage = stages[2],
            primaryBars = qty.lintelBeamMainBars12m,
            stirrupBars = qty.lintelBeamStirrupBars12m,
            mainTitle = "Lintel & Ring Beam Longitudinal Bars",
            mainSpec = "${fmt(config.lintelAndRingBeamMeters)}m run across openings & tie beams",
            stirrupTitle = "Lintel / Ring Beam Stirrups",
            laborName = "Workmanship: Lintel & Ring Beam Bending & Fixing",
            laborSpec = "Assemble beam cages & drop into formwork channels"
        )
        addBarStageItems(
            stage = stages[3],
            primaryBars = qty.slabAndStairBars12m,
            stirrupBars = 0.0,
            mainTitle = "Decking Slab Two-Way Mat & Staircase Bars",
            mainSpec = "${fmt(config.deckingSlabAreaSqM)}m² slab @ ${config.slabBarSpacingMm.toInt()}mm c/c + ${config.staircaseFlights} flight(s)",
            stirrupTitle = "Slab Shear Links",
            laborName = "Workmanship: Decking Slab Mat & Stair Rebar Fixing",
            laborSpec = "Chalk bar grid on marine board deck, crank top steel & tie intersections"
        )

        val phaseMap = listOf(
            IronBendingPhase.FOOTING_GROUND_BEAM,
            IronBendingPhase.COLUMNS_PILLARS,
            IronBendingPhase.LINTELS_RING_BEAMS,
            IronBendingPhase.DECKING_SLAB_STAIRS
        )
        val (filteredStages, finalItems) = applyPhaseFilter(
            startDateEpoch = startDateEpoch,
            rawStages = stages,
            stagePhases = phaseMap,
            rawItems = rawItems,
            selectedPhases = config.customPhases,
            customLaborFee = customLaborFee
        )
        val totalLabor = finalItems.filter { it.category == LineItemCategory.LABOR }.sumOf { it.totalPrice }
        val phaseNote = phaseSuffix(config.customPhases) { it.label }
        val dimSummary = "${qty.totalPrimaryBars12m.toInt()}×${config.primaryGrade.shortCode} + ${qty.totalStirrupBars12m.toInt()}×${config.stirrupGrade.shortCode} bars (${fmt(qty.totalSteelWeightKg)} kg) • ${config.columnCount} cols • ${fmt(config.lintelAndRingBeamMeters)}m beams"

        return CalculatedQuoteDraft(
            tradeType = TradeType.IRON_BENDING,
            executionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            workCategory = QuoteWorkCategory.CONSTRUCTION,
            scopeSummary = "${config.primaryGrade.shortCode} Main / ${config.stirrupGrade.shortCode} Links • Stirrups @ ${config.stirrupSpacingMm.toInt()}mm$phaseNote",
            dimensionSummary = dimSummary,
            lineItems = finalItems,
            stages = filteredStages,
            workerCount = workerCount,
            laborFee = totalLabor,
            logisticsFee = logisticsFee
        )
    }

    // -------------------------------------------------------------------------
    // 4. WOODWORK, ROOFING & CONCRETE FORMWORK (STAGE-BY-STAGE)
    // -------------------------------------------------------------------------

    fun calculateRoofingWood(
        config: RoofingWoodConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int = TradeType.ROOFING_WOOD.defaultWorkers,
        customLaborFee: Double? = null,
        logisticsFee: Double = 35000.0,
        practitionerTier: PractitionerTier = PractitionerTier.MASTER_FOREMAN,
        rateBatchSpecs: Map<String, Pair<Double, Double>> = emptyMap()
    ): CalculatedQuoteDraft {
        val hasFormworkPhase = RoofingPhase.CONCRETE_FORMWORK_SHUTTERING in config.customPhases
        val nonFormworkSelected = config.customPhases.filter { it != RoofingPhase.CONCRETE_FORMWORK_SHUTTERING }
        val isPureFormwork = (config.customPhases == setOf(RoofingPhase.CONCRETE_FORMWORK_SHUTTERING)) ||
            (config.customPhases.isEmpty() && (
                config.approach == RoofingApproach.CONCRETE_FORMWORK_ONLY ||
                    config.scope == RoofingScope.CONCRETE_FORMWORK_SHUTTERING
                ))

        val needsFullRoofModel = config.customPhases.isNotEmpty() && !isPureFormwork && (
            (config.scope == RoofingScope.CEILING_WOODWORK_ONLY &&
                (RoofingPhase.TRUSS_ERECTION in nonFormworkSelected || RoofingPhase.ROOF_SHEETS_FLASHING in nonFormworkSelected)) ||
                (config.approach == RoofingApproach.RE_ROOF_SHEETS_ONLY &&
                    (RoofingPhase.WALL_PLATE_TREATMENT in nonFormworkSelected || RoofingPhase.TRUSS_ERECTION in nonFormworkSelected)) ||
                (config.approach == RoofingApproach.CONCRETE_FORMWORK_ONLY && nonFormworkSelected.isNotEmpty()) ||
                (config.scope == RoofingScope.CONCRETE_FORMWORK_SHUTTERING && nonFormworkSelected.isNotEmpty())
            )
        val effectiveConfig = if (needsFullRoofModel) {
            config.copy(
                approach = RoofingApproach.TIMBER_KINGPOST_TRUSS,
                scope = if (config.scope == RoofingScope.CEILING_WOODWORK_ONLY || config.scope == RoofingScope.CONCRETE_FORMWORK_SHUTTERING) {
                    RoofingScope.HIP_ROOF
                } else {
                    config.scope
                }
            )
        } else {
            config
        }

        val qty = MaterialQuantityEstimator.estimateRoofingWoodQuantities(effectiveConfig)
        val timberLen = qty.standardTimberLengthMeters
        val timberMult = effectiveConfig.timberGrade.priceMultiplier
        val sheetUnitRate = rate(rates, effectiveConfig.sheetType.rateKey) *
            if (effectiveConfig.sheetType == RoofingSheetType.LONGSPAN_070) 1.24 else 1.0
        val formworkLaborSqm = rate(rates, "carpenter_formwork_sqm")

        val stages = buildStages(
            startDateEpoch = startDateEpoch,
            specs = when {
                isPureFormwork -> listOf(
                    Triple("Formwork Board Prep & Release Oil Coating", 1, 25),
                    Triple("Pillar, Beam & Decking Shuttering Boxing", max(2, (qty.formworkContactAreaSqM / 25.0).toInt() + 1), 50),
                    Triple("Plumb Propping, Pour Watch & De-Shuttering", max(1, (qty.formworkContactAreaSqM / 45.0).toInt()), 25)
                )
                effectiveConfig.scope == RoofingScope.CEILING_WOODWORK_ONLY -> listOf(
                    Triple("Wall Plate Anchoring & Anti-Termite Treatment", 2, 30),
                    Triple("Ceiling Noggin Framing & Laser Leveling", 3, 45),
                    Triple("Fascia Board Installation & Handover", 2, 25)
                )
                effectiveConfig.approach == RoofingApproach.RE_ROOF_SHEETS_ONLY -> listOf(
                    Triple("Old Sheet Stripping & Purlin Inspection/Patch", 2, 30),
                    Triple("New Roofing Sheet Laying & Fastening", max(2, (qty.planAreaSqM / 65.0).toInt() + 1), 45),
                    Triple("Ridge Cap Flashing, Silicone & Cleanup", 1, 25)
                )
                effectiveConfig.approach == RoofingApproach.STEEL_TRUSS_CARCASS -> buildList {
                    add(Triple("Ring-Beam Layout & Steel Anchor Cleats", 2, 20))
                    add(Triple("Galvanized C-Channel Steel Truss Assembly", max(3, (qty.planAreaSqM / 45.0).toInt() + 1), 35))
                    add(Triple("Steel Z-Battens & Fascia Alignment", max(2, (qty.planAreaSqM / 55.0).toInt() + 1), 25))
                    add(Triple("Roofing Sheet Laying, Ridge Caps & Sealing", max(2, (qty.planAreaSqM / 60.0).toInt() + 1), 20))
                    if (hasFormworkPhase) {
                        add(Triple("Concrete Formwork Boxing & Propping", max(2, (qty.formworkContactAreaSqM / 25.0).toInt() + 1), 25))
                    }
                }
                else -> buildList {
                    add(Triple("Timber Treatment & Wall Plate Anchoring", 2, 20))
                    add(Triple("Truss Fabrication & Erection", max(3, (qty.planAreaSqM / 40.0).toInt() + 1), 35))
                    add(Triple("Purlins, Ceiling Noggin & Fascia Boards", max(2, (qty.planAreaSqM / 50.0).toInt() + 1), 25))
                    add(Triple("Roofing Sheet Laying, Ridge Caps & Sealing", max(2, (qty.planAreaSqM / 60.0).toInt() + 1), 20))
                    if (hasFormworkPhase) {
                        add(Triple("Concrete Formwork Boxing & Propping", max(2, (qty.formworkContactAreaSqM / 25.0).toInt() + 1), 25))
                    }
                }
            }
        )

        val basePerSqm = rate(rates, "carpenter_labor_sqm") * when (effectiveConfig.approach) {
            RoofingApproach.TIMBER_KINGPOST_TRUSS -> 1.0
            RoofingApproach.CLOSE_COUPLE_RIDGE_BEAM -> 0.88
            RoofingApproach.RE_ROOF_SHEETS_ONLY -> 0.45
            RoofingApproach.STEEL_TRUSS_CARCASS -> 1.15
            RoofingApproach.CONCRETE_FORMWORK_ONLY -> 1.0
        }
        val slopeArea = qty.roofSlopeAreaSqM.coerceAtLeast(10.0)
        val rawItems = mutableListOf<LineItemDraft>()

        fun appendFormworkItems(
            prepStage: StageEstimateDraft,
            boxingStage: StageEstimateDraft,
            stripStage: StageEstimateDraft?,
            splitShare: Boolean
        ) {
            val fwArea = qty.formworkContactAreaSqM.coerceAtLeast(8.0)
            if (qty.formworkHardwood1x12Planks > 0.0) {
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "1×12 Hardwood Formwork Planks (12ft / ${fmt(timberLen)}m)",
                        specification = "${effectiveConfig.timberGrade.label} • Reused ${effectiveConfig.formworkReuseCycles}× across RC pours",
                        quantity = qty.formworkHardwood1x12Planks,
                        unit = "planks",
                        unitPrice = round(rate(rates, "lintel_formwork_12ft") * timberMult),
                        stageOrder = prepStage.stageOrder,
                        stageName = prepStage.stageName
                    )
                )
            }
            if (qty.formworkMarineBoards18mm > 0.0) {
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "18mm Film-Faced Marine Board (4ft×8ft Sheet)",
                        specification = "Smooth fair-face concrete finish • Reused ${effectiveConfig.formworkReuseCycles}× cycles",
                        quantity = qty.formworkMarineBoards18mm,
                        unit = "sheets",
                        unitPrice = rate(rates, "wood_marine_board_18mm"),
                        stageOrder = prepStage.stageOrder,
                        stageName = prepStage.stageName
                    )
                )
            }
            if (qty.formworkReleaseOilTins4L > 0.0) {
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Formwork Mould Release Oil (4L Keg)",
                        specification = "Prevents concrete sticking so boards strip cleanly for reuse",
                        quantity = qty.formworkReleaseOilTins4L,
                        unit = "tins (4L)",
                        unitPrice = rate(rates, "wood_release_oil_4l"),
                        stageOrder = prepStage.stageOrder,
                        stageName = prepStage.stageName
                    )
                )
            }
            if (qty.formworkWaler2x4Lengths > 0.0) {
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "2×4 Formwork Walers, Cleats & Side Bracing (12ft)",
                        specification = "${effectiveConfig.timberGrade.label} • Clamps pillar/beam boxing against wet concrete bulge",
                        quantity = qty.formworkWaler2x4Lengths,
                        unit = "lengths",
                        unitPrice = round(rate(rates, "wood_2x4_12ft") * timberMult),
                        stageOrder = boxingStage.stageOrder,
                        stageName = boxingStage.stageName
                    )
                )
            }
            if (qty.formworkBambooProps > 0.0) {
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Bamboo Shoring Props / Bush Poles (4m)",
                        specification = "Vertical propping beneath beam/slab shuttering + tie wedges",
                        quantity = qty.formworkBambooProps,
                        unit = "poles",
                        unitPrice = rate(rates, "wood_bamboo_prop"),
                        stageOrder = boxingStage.stageOrder,
                        stageName = boxingStage.stageName
                    )
                )
            }
            if (qty.formworkNailBags > 0.0) {
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Wire Nails (2.5\", 3\", 4\") for Formwork Boxing",
                        specification = "Formwork nailing & shoring cleats",
                        quantity = qty.formworkNailBags,
                        unit = "bags",
                        unitPrice = rate(rates, "wood_nails_bag"),
                        stageOrder = boxingStage.stageOrder,
                        stageName = boxingStage.stageName
                    )
                )
            }
            if (splitShare && stripStage != null) {
                rawItems.add(
                    flexibleLaborLine(
                        name = "Workmanship: Formwork Board Sizing & Release Coating",
                        specification = "Cut panels to pillar/beam/deck dimensions & coat mould oil",
                        rawUnits = fwArea,
                        singularUnit = "m²",
                        pluralUnit = "m²",
                        defaultUnitRate = round(formworkLaborSqm * 0.25),
                        rule = config.laborRateRule,
                        rateKey = "carpenter_formwork_sqm",
                        rateBatchSpecs = rateBatchSpecs,
                        stageOrder = prepStage.stageOrder,
                        stageName = prepStage.stageName,
                        stageShare = 0.25
                    )
                )
                rawItems.add(
                    flexibleLaborLine(
                        name = "Workmanship: Rebar Boxing, Clamping & Shoring Erect",
                        specification = "Box around iron bender cages with concrete cover spacers & walers",
                        rawUnits = fwArea,
                        singularUnit = "m²",
                        pluralUnit = "m²",
                        defaultUnitRate = round(formworkLaborSqm * 0.50),
                        rule = config.laborRateRule,
                        rateKey = "carpenter_formwork_sqm",
                        rateBatchSpecs = rateBatchSpecs,
                        stageOrder = boxingStage.stageOrder,
                        stageName = boxingStage.stageName,
                        stageShare = 0.50
                    )
                )
                rawItems.add(
                    flexibleLaborLine(
                        name = "Workmanship: Plumb Check, Concrete Pour Watch & De-Shuttering",
                        specification = "Brace during vibration & strip props after cure",
                        rawUnits = fwArea,
                        singularUnit = "m²",
                        pluralUnit = "m²",
                        defaultUnitRate = round(formworkLaborSqm * 0.25),
                        rule = config.laborRateRule,
                        rateKey = "carpenter_formwork_sqm",
                        rateBatchSpecs = rateBatchSpecs,
                        stageOrder = stripStage.stageOrder,
                        stageName = stripStage.stageName,
                        stageShare = 0.25
                    )
                )
            } else {
                rawItems.add(
                    flexibleLaborLine(
                        name = "Workmanship: Concrete Formwork Boxing, Propping & De-Shuttering",
                        specification = "${fmt(fwArea)}m² shuttering around rebar cages",
                        rawUnits = fwArea,
                        singularUnit = "m²",
                        pluralUnit = "m²",
                        defaultUnitRate = formworkLaborSqm,
                        rule = config.laborRateRule,
                        rateKey = "carpenter_formwork_sqm",
                        rateBatchSpecs = rateBatchSpecs,
                        stageOrder = boxingStage.stageOrder,
                        stageName = boxingStage.stageName,
                        stageShare = 1.0
                    )
                )
            }
        }

        if (isPureFormwork) {
            appendFormworkItems(
                prepStage = stages[0],
                boxingStage = stages[1],
                stripStage = stages[2],
                splitShare = true
            )
        } else if (effectiveConfig.scope == RoofingScope.CEILING_WOODWORK_ONLY) {
            val s1 = stages[0]
            val s2 = stages[1]
            val s3 = stages[2]
            if (qty.wallPlate3x4Lengths > 0.0) {
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "3×4 Hardwood Wall Plate (12ft / ${fmt(timberLen)}m)",
                        specification = "${config.timberGrade.label} perimeter wall-top anchor timber",
                        quantity = qty.wallPlate3x4Lengths,
                        unit = "lengths",
                        unitPrice = round(rate(rates, "wood_3x4_12ft") * timberMult),
                        stageOrder = s1.stageOrder,
                        stageName = s1.stageName
                    )
                )
            }
            if (qty.preservativeTins4L > 0.0) {
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Solignum Anti-Termite Wood Preservative",
                        specification = "Timber dipping & brush protection",
                        quantity = qty.preservativeTins4L,
                        unit = "tins (4L)",
                        unitPrice = rate(rates, "wood_preservative_4l"),
                        stageOrder = s1.stageOrder,
                        stageName = s1.stageName
                    )
                )
            }
            rawItems.add(
                flexibleLaborLine(
                    name = "Workmanship: Wood Treatment & Wall-Plate Anchoring",
                    specification = "Solignum application & concrete tie-wire anchoring",
                    rawUnits = qty.planAreaSqM.coerceAtLeast(10.0),
                    singularUnit = "m²",
                    pluralUnit = "m²",
                    defaultUnitRate = round(basePerSqm * 0.30),
                    rule = config.laborRateRule,
                    rateKey = "carpenter_labor_sqm",
                    rateBatchSpecs = rateBatchSpecs,
                    stageOrder = s1.stageOrder,
                    stageName = s1.stageName,
                    stageShare = 0.30
                )
            )
            if (qty.ceilingNoggin2x2Lengths > 0.0) {
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "2×2 Ceiling Noggin Timber (12ft / ${fmt(timberLen)}m)",
                        specification = "${config.timberGrade.label} • 600×600mm ceiling grid framework",
                        quantity = qty.ceilingNoggin2x2Lengths,
                        unit = "lengths",
                        unitPrice = round(rate(rates, "wood_2x2_12ft") * timberMult),
                        stageOrder = s2.stageOrder,
                        stageName = s2.stageName
                    )
                )
            }
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Wire Nails (2\", 3\", 4\") & Fasteners",
                    specification = "Structural framing nails",
                    quantity = qty.nailBags,
                    unit = "bags",
                    unitPrice = rate(rates, "wood_nails_bag"),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
            rawItems.add(
                flexibleLaborLine(
                    name = "Workmanship: Ceiling Noggin Framing & Leveling",
                    specification = "600×600mm suspended noggin grid leveling",
                    rawUnits = qty.planAreaSqM.coerceAtLeast(10.0),
                    singularUnit = "m²",
                    pluralUnit = "m²",
                    defaultUnitRate = round(basePerSqm * 0.45),
                    rule = config.laborRateRule,
                    rateKey = "carpenter_labor_sqm",
                    rateBatchSpecs = rateBatchSpecs,
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName,
                    stageShare = 0.45
                )
            )
            if (qty.fascia1x12Lengths > 0.0) {
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "1×12 Fascia Board (12ft / ${fmt(timberLen)}m)",
                        specification = "${config.timberGrade.label} eaves perimeter fascia finish",
                        quantity = qty.fascia1x12Lengths,
                        unit = "lengths",
                        unitPrice = round(rate(rates, "wood_fascia_1x12_12ft") * timberMult),
                        stageOrder = s3.stageOrder,
                        stageName = s3.stageName
                    )
                )
            }
            rawItems.add(
                flexibleLaborLine(
                    name = "Workmanship: Fascia Board Installation & Alignment",
                    specification = "Straight-line eaves fascia fixing",
                    rawUnits = qty.planAreaSqM.coerceAtLeast(10.0),
                    singularUnit = "m²",
                    pluralUnit = "m²",
                    defaultUnitRate = round(basePerSqm * 0.25),
                    rule = config.laborRateRule,
                    rateKey = "carpenter_labor_sqm",
                    rateBatchSpecs = rateBatchSpecs,
                    stageOrder = s3.stageOrder,
                    stageName = s3.stageName,
                    stageShare = 0.25
                )
            )
        } else if (effectiveConfig.approach == RoofingApproach.RE_ROOF_SHEETS_ONLY) {
            val s1 = stages[0]
            val s2 = stages[1]
            val s3 = stages[2]
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "2×3 Purlin Replacement Allowance (12ft / ${fmt(timberLen)}m)",
                    specification = "${config.timberGrade.label} • Spaced @ ${config.purlinSpacingMm.toInt()}mm c/c (15% repair)",
                    quantity = qty.purlin2x3Lengths,
                    unit = "lengths",
                    unitPrice = round(rate(rates, "wood_2x3_12ft") * timberMult),
                    stageOrder = s1.stageOrder,
                    stageName = s1.stageName
                )
            )
            rawItems.add(
                flexibleLaborLine(
                    name = "Workmanship: Old Sheet Stripping & Purlin Repair",
                    specification = "Safe roof deck stripping & damaged purlin swap",
                    rawUnits = slopeArea,
                    singularUnit = "m²",
                    pluralUnit = "m²",
                    defaultUnitRate = round(basePerSqm * 0.30),
                    rule = config.laborRateRule,
                    rateKey = "carpenter_labor_sqm",
                    rateBatchSpecs = rateBatchSpecs,
                    stageOrder = s1.stageOrder,
                    stageName = s1.stageName,
                    stageShare = 0.30
                )
            )
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = config.sheetType.label,
                    specification = "Slope area incl. overlap & 8% offcut" + tierSpec(
                        practitionerTier,
                        " • Measure sheet lengths straight from ridge",
                        " • Verify gauge stamp before roof hoisting",
                        " • Caliper-tested coil thickness & 2-corrugation side-lap"
                    ),
                    quantity = qty.roofSlopeAreaSqM,
                    unit = "m²",
                    unitPrice = sheetUnitRate,
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
            val (reRoofNailName, reRoofNailSpec) = when (config.sheetType) {
                RoofingSheetType.STONE_COATED ->
                    "Stone-Coated Black-Head Roofing Nails & Repair Sealant" to "Chip-matched textured nails & touch-up granules"
                RoofingSheetType.CORRUGATED_ZINC ->
                    "Umbrella Roofing Nails & Lead Washers" to "Galvanized dome nails for corrugated zinc"
                else ->
                    "Wire Nails & EPDM Washer Roofing Screws" to "Weatherproof EPDM-sealed aluminum sheet fasteners"
            }
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = reRoofNailName,
                    specification = reRoofNailSpec,
                    quantity = qty.nailBags,
                    unit = "bags",
                    unitPrice = rate(rates, "wood_nails_bag"),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
            rawItems.add(
                flexibleLaborLine(
                    name = "Workmanship: New Sheet Laying & Fastening",
                    specification = "Aligned ${config.sheetType.label} installation",
                    rawUnits = slopeArea,
                    singularUnit = "m²",
                    pluralUnit = "m²",
                    defaultUnitRate = round(basePerSqm * 0.45),
                    rule = config.laborRateRule,
                    rateKey = "carpenter_labor_sqm",
                    rateBatchSpecs = rateBatchSpecs,
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName,
                    stageShare = 0.45
                )
            )
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Ridge Caps, Hip Flashing & Valley Gutters",
                    specification = "Weatherproof ridge/hip coverage",
                    quantity = qty.ridgeAndValleyMeters,
                    unit = "meters",
                    unitPrice = rate(rates, "roof_ridge_cap_m"),
                    stageOrder = s3.stageOrder,
                    stageName = s3.stageName
                )
            )
            rawItems.add(
                flexibleLaborLine(
                    name = "Workmanship: Ridge Flashing, Silicone Sealing & Cleanup",
                    specification = "Ridge/hip capping & leak-check sealing",
                    rawUnits = slopeArea,
                    singularUnit = "m²",
                    pluralUnit = "m²",
                    defaultUnitRate = round(basePerSqm * 0.25),
                    rule = config.laborRateRule,
                    rateKey = "carpenter_labor_sqm",
                    rateBatchSpecs = rateBatchSpecs,
                    stageOrder = s3.stageOrder,
                    stageName = s3.stageName,
                    stageShare = 0.25
                )
            )
        } else if (effectiveConfig.approach == RoofingApproach.STEEL_TRUSS_CARCASS) {
            val s1 = stages[0]
            val s2 = stages[1]
            val s3 = stages[2]
            val s4 = stages[3]

            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Galvanized Steel Anchor Cleats & Self-Drilling Tek Screws (Pack)",
                    specification = "Termite-proof steel roof fastening & ring-beam rawl anchor kit" +
                        tierSpec(
                            practitionerTier,
                            " • Heavy hex-washer Tek screws & anchor bolts",
                            " • Torque-check anchor bolts into cured concrete roof beam",
                            " • Hot-dip galvanized M10 anchor cleats & Class-3 Tek screws"
                        ),
                    quantity = qty.steelTekScrewPackets,
                    unit = "packets",
                    unitPrice = rate(rates, "roof_steel_screws_pkt"),
                    stageOrder = s1.stageOrder,
                    stageName = s1.stageName
                )
            )
            rawItems.add(
                flexibleLaborLine(
                    name = "Workmanship: Ring-Beam Datum & Steel Anchor Cleat Fixing",
                    specification = "Laser perimeter datum & steel base bracket anchoring",
                    rawUnits = slopeArea,
                    singularUnit = "m²",
                    pluralUnit = "m²",
                    defaultUnitRate = round(basePerSqm * 0.20),
                    rule = config.laborRateRule,
                    rateKey = "carpenter_labor_sqm",
                    rateBatchSpecs = rateBatchSpecs,
                    stageOrder = s1.stageOrder,
                    stageName = s1.stageName,
                    stageShare = 0.20
                )
            )

            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Light-Gauge Galvanized C-Channel Steel Truss Sections (6.0m)",
                    specification = "Non-combustible, termite-proof steel truss chords & webs (${qty.trussCount} bays @ ${config.pitchDegrees.toInt()}°)" +
                        tierSpec(
                            practitionerTier,
                            " • Buy straight 0.75–1.0mm galvanized C-channels",
                            " • Cross-brace ridge apex & eaves chords tightly",
                            " • AZ150 Galvalume G550 structural cold-formed steel truss schedule"
                        ),
                    quantity = qty.steelTrussCChannel6mLengths,
                    unit = "lengths (6m)",
                    unitPrice = rate(rates, "roof_steel_truss_c_6m"),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
            rawItems.add(
                flexibleLaborLine(
                    name = "Workmanship: Steel Truss Fabrication, Hoisting & Bracing",
                    specification = "${qty.trussCount} galvanized steel trusses @ ${config.pitchDegrees.toInt()}° pitch",
                    rawUnits = slopeArea,
                    singularUnit = "m²",
                    pluralUnit = "m²",
                    defaultUnitRate = round(basePerSqm * 0.35),
                    rule = config.laborRateRule,
                    rateKey = "carpenter_labor_sqm",
                    rateBatchSpecs = rateBatchSpecs,
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName,
                    stageShare = 0.35
                )
            )

            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Galvanized Steel Z-Battens / Purlins (6.0m)",
                    specification = "Spaced @ ${config.purlinSpacingMm.toInt()}mm c/c to match ${config.sheetType.label}",
                    quantity = qty.steelBatten6mLengths,
                    unit = "lengths (6m)",
                    unitPrice = rate(rates, "roof_steel_batten_6m"),
                    stageOrder = s3.stageOrder,
                    stageName = s3.stageName
                )
            )
            if (qty.fascia1x12Lengths > 0.0) {
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Eaves Perimeter Fascia Trim Board (${fmt(timberLen)}m)",
                        specification = "Weatherproof eaves fascia finish",
                        quantity = qty.fascia1x12Lengths,
                        unit = "lengths",
                        unitPrice = rate(rates, "wood_fascia_1x12_12ft"),
                        stageOrder = s3.stageOrder,
                        stageName = s3.stageName
                    )
                )
            }
            rawItems.add(
                flexibleLaborLine(
                    name = "Workmanship: Steel Z-Batten Spacing & Eaves Fascia",
                    specification = "Laser-aligned roof battening & eaves trim",
                    rawUnits = slopeArea,
                    singularUnit = "m²",
                    pluralUnit = "m²",
                    defaultUnitRate = round(basePerSqm * 0.25),
                    rule = config.laborRateRule,
                    rateKey = "carpenter_labor_sqm",
                    rateBatchSpecs = rateBatchSpecs,
                    stageOrder = s3.stageOrder,
                    stageName = s3.stageName,
                    stageShare = 0.25
                )
            )

            rawItems.addAll(
                listOf(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = config.sheetType.label,
                        specification = "Slope area incl. overlap & 8% offcut" + tierSpec(
                            practitionerTier,
                            " • Bundle lengths checked to eave overhang",
                            " • Inspect coil thickness before hoisting",
                            " • Caliper-tested coil thickness & 2-corrugation side-lap"
                        ),
                        quantity = qty.roofSlopeAreaSqM,
                        unit = "m²",
                        unitPrice = sheetUnitRate,
                        stageOrder = s4.stageOrder,
                        stageName = s4.stageName
                    ),
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Ridge Caps, Hip Flashing & Valley Gutters",
                        specification = "Weatherproof ridge/hip coverage",
                        quantity = qty.ridgeAndValleyMeters,
                        unit = "meters",
                        unitPrice = rate(rates, "roof_ridge_cap_m"),
                        stageOrder = s4.stageOrder,
                        stageName = s4.stageName
                    ),
                    flexibleLaborLine(
                        name = "Workmanship: Roofing Sheet Laying, Ridge Caps & Sealing",
                        specification = "${config.sheetType.label} fastening onto steel battens",
                        rawUnits = slopeArea,
                        singularUnit = "m²",
                        pluralUnit = "m²",
                        defaultUnitRate = round(basePerSqm * 0.20),
                        rule = config.laborRateRule,
                        rateKey = "carpenter_labor_sqm",
                        rateBatchSpecs = rateBatchSpecs,
                        stageOrder = s4.stageOrder,
                        stageName = s4.stageName,
                        stageShare = 0.20
                    )
                )
            )
        } else {
            val s1 = stages[0]
            val s2 = stages[1]
            val s3 = stages[2]
            val s4 = stages[3]

            // Stage 1: Timber Treatment & Wall Plate Anchoring
            if (qty.wallPlate3x4Lengths > 0.0) {
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "3×4 Hardwood Wall Plate (12ft / ${fmt(timberLen)}m)",
                        specification = "${config.timberGrade.label} perimeter wall-top anchor on cured roof-beam" +
                            tierSpec(
                                practitionerTier,
                                " • Straight dry hardwood around wall top",
                                " • Tie wall-plate down w/ hoop iron into concrete",
                                " • Seasoned Opepe/Iroko bedded over DPC membrane"
                            ),
                        quantity = qty.wallPlate3x4Lengths,
                        unit = "lengths",
                        unitPrice = round(rate(rates, "wood_3x4_12ft") * timberMult),
                        stageOrder = s1.stageOrder,
                        stageName = s1.stageName
                    )
                )
            }
            if (qty.preservativeTins4L > 0.0) {
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Solignum Anti-Termite Wood Preservative",
                        specification = "Timber treatment before truss erection" +
                            tierSpec(
                                practitionerTier,
                                " • Coat timber well against termites",
                                " • Soak cut timber ends & wall-bearing faces",
                                " • Full brush/spray anti-borer & termite preservation"
                            ),
                        quantity = qty.preservativeTins4L,
                        unit = "tins (4L)",
                        unitPrice = rate(rates, "wood_preservative_4l"),
                        stageOrder = s1.stageOrder,
                        stageName = s1.stageName
                    )
                )
            }
            rawItems.add(
                flexibleLaborLine(
                    name = "Workmanship: Timber Treatment & Wall-Plate Anchoring",
                    specification = "Solignum treatment & wall-plate bedding onto roof beam",
                    rawUnits = slopeArea,
                    singularUnit = "m²",
                    pluralUnit = "m²",
                    defaultUnitRate = round(basePerSqm * 0.20),
                    rule = config.laborRateRule,
                    rateKey = "carpenter_labor_sqm",
                    rateBatchSpecs = rateBatchSpecs,
                    stageOrder = s1.stageOrder,
                    stageName = s1.stageName,
                    stageShare = 0.20
                )
            )

            // Stage 2: Truss Fabrication & Erection
            if (qty.rafterAndTieBeam2x6Lengths > 0.0) {
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = if (config.approach == RoofingApproach.CLOSE_COUPLE_RIDGE_BEAM) {
                            "2×6 Ridge Board & Close-Couple Rafters (12ft / ${fmt(timberLen)}m)"
                        } else {
                            "2×6 Rafters & Tie Beams (12ft / ${fmt(timberLen)}m)"
                        },
                        specification = "${config.timberGrade.label} • ${qty.trussCount} bays @ ${config.trussSpacingMm.toInt()}mm c/c (${config.pitchDegrees.toInt()}° pitch)" +
                            tierSpec(
                                practitionerTier,
                                " • Count full 12ft/16ft timber lengths at yard",
                                " • Line up ridge height & brace kingpost webs tightly",
                                " • BS 5268 seasoned hardwood span & uplift wind bracing"
                            ),
                        quantity = qty.rafterAndTieBeam2x6Lengths,
                        unit = "lengths",
                        unitPrice = round(rate(rates, "wood_2x6_12ft") * timberMult),
                        stageOrder = s2.stageOrder,
                        stageName = s2.stageName
                    )
                )
            }
            if (qty.kingpostAndStrut2x4Lengths > 0.0) {
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "2×4 Kingposts & Web Struts (12ft / ${fmt(timberLen)}m)",
                        specification = if (config.approach == RoofingApproach.CLOSE_COUPLE_RIDGE_BEAM) "Minimal collar ties" else "Full internal truss bracing",
                        quantity = qty.kingpostAndStrut2x4Lengths,
                        unit = "lengths",
                        unitPrice = round(rate(rates, "wood_2x4_12ft") * timberMult),
                        stageOrder = s2.stageOrder,
                        stageName = s2.stageName
                    )
                )
            }
            val (nailName, nailSpec) = when (config.sheetType) {
                RoofingSheetType.STONE_COATED ->
                    "Wire Nails (2\", 3\", 4\") & Stone-Coated Black-Head Nails" to "Structural framing nails + stone-coated fastener kit"
                RoofingSheetType.CORRUGATED_ZINC ->
                    "Wire Nails (2\", 3\", 4\") & Umbrella Zinc Nails" to "Structural framing nails + galvanized umbrella nails"
                else ->
                    "Wire Nails (2\", 3\", 4\") & EPDM Washer Roofing Screws" to "Structural framing + EPDM weather-sealed screws"
            }
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = nailName,
                    specification = nailSpec,
                    quantity = qty.nailBags,
                    unit = "bags",
                    unitPrice = rate(rates, "wood_nails_bag"),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
            rawItems.add(
                flexibleLaborLine(
                    name = "Workmanship: Truss Fabrication, Hoisting & Bracing",
                    specification = "${qty.trussCount} trusses framed @ ${config.pitchDegrees.toInt()}° pitch",
                    rawUnits = slopeArea,
                    singularUnit = "m²",
                    pluralUnit = "m²",
                    defaultUnitRate = round(basePerSqm * 0.35),
                    rule = config.laborRateRule,
                    rateKey = "carpenter_labor_sqm",
                    rateBatchSpecs = rateBatchSpecs,
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName,
                    stageShare = 0.35
                )
            )

            // Stage 3: Purlins, Ceiling Noggin & Fascia Boards
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "2×3 Roof Purlins (12ft / ${fmt(timberLen)}m)",
                    specification = "${config.timberGrade.label} • Spaced @ ${config.purlinSpacingMm.toInt()}mm c/c" +
                        tierSpec(
                            practitionerTier,
                            " • Space roof battens evenly",
                            " • Reject wet sappy whitewood to prevent sheet sag",
                            " • Verified purlin spacing matched to tile/sheet module"
                        ),
                    quantity = qty.purlin2x3Lengths,
                    unit = "lengths",
                    unitPrice = round(rate(rates, "wood_2x3_12ft") * timberMult),
                    stageOrder = s3.stageOrder,
                    stageName = s3.stageName
                )
            )
            if (qty.ceilingNoggin2x2Lengths > 0.0) {
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "2×2 Ceiling Noggin Timber (12ft / ${fmt(timberLen)}m)",
                        specification = "600×600mm ceiling grid framework",
                        quantity = qty.ceilingNoggin2x2Lengths,
                        unit = "lengths",
                        unitPrice = round(rate(rates, "wood_2x2_12ft") * timberMult),
                        stageOrder = s3.stageOrder,
                        stageName = s3.stageName
                    )
                )
            }
            if (qty.fascia1x12Lengths > 0.0) {
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "1×12 Fascia Board (12ft / ${fmt(timberLen)}m)",
                        specification = "Eaves perimeter fascia finish",
                        quantity = qty.fascia1x12Lengths,
                        unit = "lengths",
                        unitPrice = round(rate(rates, "wood_fascia_1x12_12ft") * timberMult),
                        stageOrder = s3.stageOrder,
                        stageName = s3.stageName
                    )
                )
            }
            rawItems.add(
                flexibleLaborLine(
                    name = "Workmanship: Purlin Battening, Ceiling Noggins & Fascia",
                    specification = "Roof slope leveling, eaves fascia & ceiling grid",
                    rawUnits = slopeArea,
                    singularUnit = "m²",
                    pluralUnit = "m²",
                    defaultUnitRate = round(basePerSqm * 0.25),
                    rule = config.laborRateRule,
                    rateKey = "carpenter_labor_sqm",
                    rateBatchSpecs = rateBatchSpecs,
                    stageOrder = s3.stageOrder,
                    stageName = s3.stageName,
                    stageShare = 0.25
                )
            )

            // Stage 4: Roofing Sheet Laying, Ridge Caps & Sealing
            rawItems.addAll(
                listOf(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = config.sheetType.label,
                        specification = "Slope area incl. overlap & 8% offcut" + tierSpec(
                            practitionerTier,
                            " • Bundle lengths checked to eave overhang",
                            " • Inspect coil thickness before crane/manual hoisting",
                            " • Caliper-tested coil thickness & 2-corrugation side-lap"
                        ),
                        quantity = qty.roofSlopeAreaSqM,
                        unit = "m²",
                        unitPrice = sheetUnitRate,
                        stageOrder = s4.stageOrder,
                        stageName = s4.stageName
                    ),
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Ridge Caps, Hip Flashing & Valley Gutters",
                        specification = "Weatherproof ridge/hip coverage",
                        quantity = qty.ridgeAndValleyMeters,
                        unit = "meters",
                        unitPrice = rate(rates, "roof_ridge_cap_m"),
                        stageOrder = s4.stageOrder,
                        stageName = s4.stageName
                    ),
                    flexibleLaborLine(
                        name = "Workmanship: Roofing Sheet Laying, Ridge Caps & Sealing",
                        specification = "${config.sheetType.label} fastening & flash sealing",
                        rawUnits = slopeArea,
                        singularUnit = "m²",
                        pluralUnit = "m²",
                        defaultUnitRate = round(basePerSqm * 0.20),
                        rule = config.laborRateRule,
                        rateKey = "carpenter_labor_sqm",
                        rateBatchSpecs = rateBatchSpecs,
                        stageOrder = s4.stageOrder,
                        stageName = s4.stageName,
                        stageShare = 0.20
                    )
                )
            )
            if (config.customPhases.isNotEmpty() &&
                RoofingPhase.TRUSS_ERECTION !in config.customPhases &&
                RoofingPhase.ROOF_SHEETS_FLASHING in config.customPhases
            ) {
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = nailName,
                        specification = nailSpec,
                        quantity = qty.nailBags,
                        unit = "bags",
                        unitPrice = rate(rates, "wood_nails_bag"),
                        stageOrder = s4.stageOrder,
                        stageName = s4.stageName
                    )
                )
            }
        }

        if (!isPureFormwork && hasFormworkPhase && stages.size >= 5) {
            val fwStage = stages[4]
            appendFormworkItems(
                prepStage = fwStage,
                boxingStage = fwStage,
                stripStage = null,
                splitShare = false
            )
        }

        val phaseMap = when {
            isPureFormwork -> listOf(
                RoofingPhase.CONCRETE_FORMWORK_SHUTTERING,
                RoofingPhase.CONCRETE_FORMWORK_SHUTTERING,
                RoofingPhase.CONCRETE_FORMWORK_SHUTTERING
            )
            effectiveConfig.scope == RoofingScope.CEILING_WOODWORK_ONLY -> listOf(
                RoofingPhase.WALL_PLATE_TREATMENT,
                RoofingPhase.PURLINS_NOGGIN_FASCIA,
                RoofingPhase.PURLINS_NOGGIN_FASCIA
            )
            effectiveConfig.approach == RoofingApproach.RE_ROOF_SHEETS_ONLY -> listOf(
                RoofingPhase.PURLINS_NOGGIN_FASCIA,
                RoofingPhase.ROOF_SHEETS_FLASHING,
                RoofingPhase.ROOF_SHEETS_FLASHING
            )
            else -> buildList {
                add(RoofingPhase.WALL_PLATE_TREATMENT)
                add(RoofingPhase.TRUSS_ERECTION)
                add(RoofingPhase.PURLINS_NOGGIN_FASCIA)
                add(RoofingPhase.ROOF_SHEETS_FLASHING)
                if (hasFormworkPhase) add(RoofingPhase.CONCRETE_FORMWORK_SHUTTERING)
            }
        }
        val (filteredStages, finalItems) = applyPhaseFilter(
            startDateEpoch = startDateEpoch,
            rawStages = stages,
            stagePhases = phaseMap,
            rawItems = rawItems,
            selectedPhases = config.customPhases,
            customLaborFee = customLaborFee
        )
        val totalLabor = finalItems.filter { it.category == LineItemCategory.LABOR }.sumOf { it.totalPrice }
        val dimSummary = if (isPureFormwork) {
            "Formwork: ${fmt(qty.formworkContactAreaSqM)}m² contact (${config.formworkColumnCount} cols @ ${fmt(config.formworkColumnHeightMeters)}m • ${fmt(config.formworkBeamLintelMeters)}m beams • ${fmt(config.formworkDeckingAreaSqM)}m² deck)"
        } else {
            val fwAddon = if (hasFormworkPhase) " • +${fmt(qty.formworkContactAreaSqM)}m² Formwork" else ""
            "Plan: ${fmt(config.buildingWidth)}${config.buildingWidthUnit.shortLabel} × ${fmt(config.buildingLength)}${config.buildingLengthUnit.shortLabel} (${fmt(qty.buildingWidthMeters)}m × ${fmt(qty.buildingLengthMeters)}m) • Eaves: ${fmt(config.eavesOverhang)}${config.eavesOverhangUnit.shortLabel} • Pitch: ${config.pitchDegrees.toInt()}°$fwAddon"
        }
        val phaseNote = phaseSuffix(config.customPhases) { it.label }
        val scopeHeading = if (isPureFormwork) {
            "Concrete Formwork Boxing • ${config.formworkBoardMaterial.label} (Reuse ${config.formworkReuseCycles}×)$phaseNote"
        } else {
            "${effectiveConfig.approach.label} • ${effectiveConfig.scope.label} • ${effectiveConfig.sheetType.label}$phaseNote"
        }

        return CalculatedQuoteDraft(
            tradeType = TradeType.ROOFING_WOOD,
            executionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            workCategory = QuoteWorkCategory.CONSTRUCTION,
            scopeSummary = scopeHeading,
            dimensionSummary = dimSummary,
            lineItems = finalItems,
            stages = filteredStages,
            workerCount = workerCount,
            laborFee = totalLabor,
            logisticsFee = logisticsFee
        )
    }

    // -------------------------------------------------------------------------
    // 5. ELECTRICAL INSTALLATIONS (STAGE-BY-STAGE)
    // -------------------------------------------------------------------------

    fun calculateElectrical(
        config: ElectricalConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int = TradeType.ELECTRICAL.defaultWorkers,
        customLaborFee: Double? = null,
        logisticsFee: Double = 20000.0,
        practitionerTier: PractitionerTier = PractitionerTier.MASTER_FOREMAN,
        rateBatchSpecs: Map<String, Pair<Double, Double>> = emptyMap()
    ): CalculatedQuoteDraft {
        val effectiveApproach = if (config.customPhases.isNotEmpty() &&
            config.approach == ElectricalApproach.CONCEALED_CONDUIT_PIPING_ONLY &&
            config.customPhases.any { it != ElectricalWorkPhase.CONDUIT_PIPING }
        ) {
            ElectricalApproach.FULL_FIRST_AND_SECOND_FIX
        } else {
            config.approach
        }
        val effectiveConfig = if (effectiveApproach == config.approach) config else config.copy(approach = effectiveApproach)

        val qty = MaterialQuantityEstimator.estimateElectricalQuantities(effectiveConfig)
        val cableMult = effectiveConfig.cableTier.rateMultiplier
        val accessoryMult = effectiveConfig.accessoryTier.rateMultiplier
        val isPipingOnly = effectiveConfig.approach == ElectricalApproach.CONCEALED_CONDUIT_PIPING_ONLY
        val isSurface = effectiveConfig.approach == ElectricalApproach.SURFACE_TRUNKING_OR_REWIRING

        val stages = buildStages(
            startDateEpoch = startDateEpoch,
            specs = when (effectiveConfig.approach) {
                ElectricalApproach.CONCEALED_CONDUIT_PIPING_ONLY -> listOf(
                    Triple("Wall Marking, Chasing & Decking Pipe Drops", max(1, qty.totalPointsCount / 18 + 1), 50),
                    Triple("Knockout Boxes, Draw Wire & Continuity Check", max(1, qty.totalPointsCount / 22 + 1), 50)
                )
                ElectricalApproach.SURFACE_TRUNKING_OR_REWIRING -> listOf(
                    Triple("Strip Old Cables & Mount PVC Trunking", max(1, qty.totalPointsCount / 16 + 1), 40),
                    Triple("Pull Fresh Copper Cables & Upgrade DB Panel", max(2, qty.totalPointsCount / 15 + 1), 35),
                    Triple("Mount Accessories, Earth Test & Power Up", 1, 25)
                )
                else -> listOf(
                    Triple("First-Fix Chasing, Conduit Piping & Boxes", max(2, qty.totalPointsCount / 16 + 1), 35),
                    Triple("Second-Fix Cable Pulling & DB/Changeover Dressing", max(2, qty.totalPointsCount / 16 + 1), 35),
                    Triple("Fittings Mounting, Copper Earthing & Megger Test", max(1, qty.totalPointsCount / 20 + 1), 30)
                )
            }
        )

        val basePtRate = rate(rates, "elec_labor_per_point") * when (effectiveConfig.approach) {
            ElectricalApproach.FULL_FIRST_AND_SECOND_FIX -> 1.0
            ElectricalApproach.CONCEALED_CONDUIT_PIPING_ONLY -> 0.42
            ElectricalApproach.SURFACE_TRUNKING_OR_REWIRING -> 0.85
        } * (if (effectiveConfig.phase == ElectricalPhase.THREE_PHASE) 1.15 else 1.0)

        val s1 = stages[0]
        val s2 = stages[1]
        val rawItems = mutableListOf<LineItemDraft>()

        // Stage 1: Chasing / Conduit / Trunking
        rawItems.addAll(
            listOf(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = if (isSurface) "Surface PVC Mini-Trunking & Clips (20mm Eq.)" else "20mm Heavy PVC Conduit Pipes (4m)",
                    specification = "Lighting & branch circuit routing (${qty.lightingPoints} lights / ${qty.socketPoints13A} sockets)" +
                        tierSpec(
                            practitionerTier,
                            " • Use heavy PVC pipe w/ spring bender",
                            " • Deep wall chase below plaster face; pull draw wire",
                            " • IEC heavy-gauge PVC; max 3 bends per draw run"
                        ),
                    quantity = qty.conduitPipes20mm,
                    unit = "lengths",
                    unitPrice = rate(rates, "elec_pvc_pipe_20mm"),
                    stageOrder = s1.stageOrder,
                    stageName = s1.stageName
                ),
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "25mm Heavy PVC Feeder Conduit Pipes (4m)",
                    specification = "Main sub-feeds, AC & cooker circuits (${config.phase.label})",
                    quantity = qty.conduitPipes25mm,
                    unit = "lengths",
                    unitPrice = rate(rates, "elec_pvc_pipe_25mm"),
                    stageOrder = s1.stageOrder,
                    stageName = s1.stageName
                )
            )
        )

        if (isPipingOnly) {
            rawItems.add(
                flexibleLaborLine(
                    name = "Workmanship: Wall Chasing & Decking Pipe Drops",
                    specification = "20mm/25mm conduit chasing & slab drop laying",
                    rawUnits = qty.totalPointsCount.toDouble(),
                    singularUnit = "point",
                    pluralUnit = "points",
                    defaultUnitRate = round(basePtRate * 0.55),
                    rule = config.laborRateRule,
                    rateKey = "elec_labor_per_point",
                    rateBatchSpecs = rateBatchSpecs,
                    stageOrder = s1.stageOrder,
                    stageName = s1.stageName,
                    stageShare = 0.55
                )
            )
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Galvanized Knockout Boxes, Couplers, Tees & Draw Wire",
                    specification = "First-fix rough-in enclosures & conduit accessories",
                    quantity = qty.knockoutBoxesAndTees,
                    unit = "packs",
                    unitPrice = rate(rates, "elec_knockout_box_pack"),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
            rawItems.add(
                flexibleLaborLine(
                    name = "Workmanship: Knockout Box Setting, Draw-Wire & Continuity Test",
                    specification = "Plaster-flush box leveling & draw-line pulling",
                    rawUnits = qty.totalPointsCount.toDouble(),
                    singularUnit = "point",
                    pluralUnit = "points",
                    defaultUnitRate = round(basePtRate * 0.45),
                    rule = config.laborRateRule,
                    rateKey = "elec_labor_per_point",
                    rateBatchSpecs = rateBatchSpecs,
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName,
                    stageShare = 0.45
                )
            )
        } else {
            val s3 = stages[2]
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Galvanized Knockout Boxes, Couplers, Tees & Draw Wire",
                    specification = "First-fix rough-in enclosures & conduit accessories",
                    quantity = qty.knockoutBoxesAndTees,
                    unit = "packs",
                    unitPrice = rate(rates, "elec_knockout_box_pack"),
                    stageOrder = s1.stageOrder,
                    stageName = s1.stageName
                )
            )
            rawItems.add(
                flexibleLaborLine(
                    name = if (isSurface) "Workmanship: Old Cable Stripping & PVC Trunking Fixing" else "Workmanship: First-Fix Wall Chasing, Conduit & Boxes",
                    specification = "20mm/25mm conduit runs & flush knockout box setting",
                    rawUnits = qty.totalPointsCount.toDouble(),
                    singularUnit = "point",
                    pluralUnit = "points",
                    defaultUnitRate = round(basePtRate * 0.38),
                    rule = config.laborRateRule,
                    rateKey = "elec_labor_per_point",
                    rateBatchSpecs = rateBatchSpecs,
                    stageOrder = s1.stageOrder,
                    stageName = s1.stageName,
                    stageShare = 0.38
                )
            )

            // Stage 2: Cable Pulling & DB Panel Dressing
            rawItems.addAll(
                listOf(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "1.5mm² Nigerian Copper Cable (${config.cableTier.label})",
                        specification = "Lighting loops & switch drops (100-yard coil)" +
                            tierSpec(
                                practitionerTier,
                                " • Buy 100% pure copper coils",
                                " • Verify Coleman/Cutix seal & colour coding",
                                " • SONCAP/NIS pure copper; 6A-10A MCB protected"
                            ),
                        quantity = qty.cableCoils1_5mm,
                        unit = "coils",
                        unitPrice = rate(rates, "elec_cable_1_5mm_coil") * cableMult,
                        stageOrder = s2.stageOrder,
                        stageName = s2.stageName
                    ),
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "2.5mm² Nigerian Copper Cable (${config.cableTier.label})",
                        specification = "13A ring/radial socket outlets (100-yard coil)" +
                            tierSpec(
                                practitionerTier,
                                " • Pure copper wire for 13A wall sockets",
                                " • Continuous ring/radial loop w/ separate earth",
                                " • SONCAP 100% copper; 20A/32A MCB + 30mA RCCB"
                            ),
                        quantity = qty.cableCoils2_5mm,
                        unit = "coils",
                        unitPrice = rate(rates, "elec_cable_2_5mm_coil") * cableMult,
                        stageOrder = s2.stageOrder,
                        stageName = s2.stageName
                    )
                )
            )
            if (qty.cableCoils4mm > 0.0) {
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "4.0mm² Heavy Copper Cable (AC, Heater & Cooker)",
                        specification = "Dedicated 15A/20A/32A spur runs (${qty.heavyPoints15A} points)",
                        quantity = qty.cableCoils4mm,
                        unit = "coils",
                        unitPrice = rate(rates, "elec_cable_4mm_coil") * cableMult,
                        stageOrder = s2.stageOrder,
                        stageName = s2.stageName
                    )
                )
            }
            val dbKey = if (config.phase == ElectricalPhase.THREE_PHASE) "elec_db_three_12way" else "elec_db_single_8way"
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "${config.phase.dbWaysLabel} (Schneider / Hager / Chint)",
                    specification = "Populated w/ MCB breakers, RCCB & main isolator" +
                        tierSpec(
                            practitionerTier,
                            " • Label lights, sockets & ACs clearly inside box",
                            " • Fit 30mA RCCB & separate AC/water heater MCBs",
                            " • NEMSA-compliant MCB/RCCB discrimination & phase balance"
                        ),
                    quantity = qty.distributionBoardUnits,
                    unit = "unit",
                    unitPrice = rate(rates, dbKey),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
            if (config.includeInverterReadySplit) {
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Dedicated Inverter / Essential Load Sub-DB Split Busbar",
                        specification = "Isolates lighting & 13A sockets from ACs/water heaters for clean solar backup",
                        quantity = 1.0,
                        unit = "set",
                        unitPrice = 34000.0,
                        stageOrder = s2.stageOrder,
                        stageName = s2.stageName
                    )
                )
            }
            rawItems.add(
                flexibleLaborLine(
                    name = "Workmanship: Second-Fix Cable Pulling & DB Circuit Dressing",
                    specification = "${config.phase.dbWaysLabel} termination, phase balancing & changeover",
                    rawUnits = qty.totalPointsCount.toDouble(),
                    singularUnit = "point",
                    pluralUnit = "points",
                    defaultUnitRate = round(basePtRate * 0.37),
                    rule = config.laborRateRule,
                    rateKey = "elec_labor_per_point",
                    rateBatchSpecs = rateBatchSpecs,
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName,
                    stageShare = 0.37
                )
            )

            // Stage 3: Fittings, Changeover/Earthing & Megger Testing
            if (qty.changeoverAndEarthingSets > 0.0) {
                val baseChangeoverEarth = rate(rates, "elec_changeover_earth")
                val (itemName, itemSpec, itemUnitRate) = when {
                    config.includeChangeoverSwitch && config.includeCopperEarthingAndSurge -> Triple(
                        "Gen/PHCN Changeover, Surge AVS & Copper Earth Pit",
                        "Copper earth rod, 16mm² earth cable, charcoal/salt & changeover",
                        baseChangeoverEarth
                    )
                    config.includeChangeoverSwitch -> Triple(
                        "Gen/PHCN Changeover Switch & Surge AVS",
                        "Manual Gen/PHCN changeover switch & voltage surge protection",
                        round(baseChangeoverEarth * 0.45)
                    )
                    else -> Triple(
                        "Copper Earth Pit, Rod, Charcoal/Salt & 16mm² Earth Wire",
                        "Protective earthing rod, 16mm² copper earth lead & salt/charcoal pit",
                        round(baseChangeoverEarth * 0.55)
                    )
                }
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = itemName,
                        specification = itemSpec,
                        quantity = qty.changeoverAndEarthingSets,
                        unit = "set",
                        unitPrice = itemUnitRate,
                        stageOrder = s3.stageOrder,
                        stageName = s3.stageName
                    )
                )
            }
            rawItems.addAll(
                listOf(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Switches, 13A Sockets & 15A/20A AC/Heater Spurs",
                        specification = "${config.accessoryTier.label} across ${config.buildingPreset.label}",
                        quantity = qty.switchAndSocketAccessories.toDouble(),
                        unit = "pcs",
                        unitPrice = round(rate(rates, "elec_switch_socket_avg") * accessoryMult),
                        stageOrder = s3.stageOrder,
                        stageName = s3.stageName
                    ),
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "LED POP Downlights, Wall Brackets & Batons",
                        specification = "Surface/recessed lighting fittings",
                        quantity = qty.lightFittingsCount.toDouble(),
                        unit = "fittings",
                        unitPrice = rate(rates, "elec_led_fitting_avg"),
                        stageOrder = s3.stageOrder,
                        stageName = s3.stageName
                    ),
                    flexibleLaborLine(
                        name = "Workmanship: Accessories Mounting, Earthing Pit & Insulation Check",
                        specification = "Switches, lights, copper earth sinking & circuit safety verification" +
                            tierSpec(
                                practitionerTier,
                                " • Tighten all earth & live terminals cleanly",
                                " • Salt/charcoal copper earth pit & RCCB trip test",
                                " (Megger >= 1MOhm, earth <= 2Ohm)"
                            ),
                        rawUnits = qty.totalPointsCount.toDouble(),
                        singularUnit = "point",
                        pluralUnit = "points",
                        defaultUnitRate = round(basePtRate * 0.25),
                        rule = config.laborRateRule,
                        rateKey = "elec_labor_per_point",
                        rateBatchSpecs = rateBatchSpecs,
                        stageOrder = s3.stageOrder,
                        stageName = s3.stageName,
                        stageShare = 0.25
                    )
                )
            )
        }

        val phaseMap = if (isPipingOnly) {
            listOf(ElectricalWorkPhase.CONDUIT_PIPING, ElectricalWorkPhase.CONDUIT_PIPING)
        } else {
            listOf(
                ElectricalWorkPhase.CONDUIT_PIPING,
                ElectricalWorkPhase.CABLE_PULLING,
                ElectricalWorkPhase.DB_EARTHING_ACCESSORIES
            )
        }
        val (filteredStages, finalItems) = applyPhaseFilter(
            startDateEpoch = startDateEpoch,
            rawStages = stages,
            stagePhases = phaseMap,
            rawItems = rawItems,
            selectedPhases = config.customPhases,
            customLaborFee = customLaborFee
        )
        val totalLabor = finalItems.filter { it.category == LineItemCategory.LABOR }.sumOf { it.totalPrice }
        val dimSummary = "${config.buildingPreset.label} • ${qty.lightingPoints} Lights • ${qty.socketPoints13A} Sockets (13A) • ${qty.heavyPoints15A} Heavy AC/Heater Points"
        val phaseNote = phaseSuffix(config.customPhases) { it.label }

        return CalculatedQuoteDraft(
            tradeType = TradeType.ELECTRICAL,
            executionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            scopeSummary = "${effectiveConfig.approach.label} • ${config.phase.label} • ${config.cableTier.label}$phaseNote",
            dimensionSummary = dimSummary,
            lineItems = finalItems,
            stages = filteredStages,
            workerCount = workerCount,
            laborFee = totalLabor,
            logisticsFee = logisticsFee
        )
    }

    // -------------------------------------------------------------------------
    // 6. PLUMBING & WATERWORKS (STAGE-BY-STAGE)
    // -------------------------------------------------------------------------

    fun calculatePlumbing(
        config: PlumbingConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int = TradeType.PLUMBING.defaultWorkers,
        customLaborFee: Double? = null,
        logisticsFee: Double = 25000.0,
        practitionerTier: PractitionerTier = PractitionerTier.MASTER_FOREMAN,
        rateBatchSpecs: Map<String, Pair<Double, Double>> = emptyMap()
    ): CalculatedQuoteDraft {
        val effectiveApproach = if (config.customPhases.isNotEmpty() && config.approach != PlumbingApproach.FULL_FIRST_AND_SECOND_FIX) {
            PlumbingApproach.FULL_FIRST_AND_SECOND_FIX
        } else {
            config.approach
        }
        val effectiveConfig = if (effectiveApproach == config.approach) config else config.copy(approach = effectiveApproach)

        val qty = MaterialQuantityEstimator.estimatePlumbingQuantities(effectiveConfig)
        val pipeMult = effectiveConfig.pipeGrade.rateMultiplier

        val stages = buildStages(
            startDateEpoch = startDateEpoch,
            specs = when (effectiveConfig.approach) {
                PlumbingApproach.FIRST_FIX_ROUGH_IN_ONLY -> listOf(
                    Triple("Wall Chasing, PVC Drainage & Inspection Chambers", max(2, qty.bathroomsCount), 50),
                    Triple("PPR Hot-Fusion Piping & 6-Bar Pressure Test", max(2, qty.bathroomsCount), 50)
                )
                PlumbingApproach.SECOND_FIX_SANITARY_AND_TANK -> listOf(
                    Triple("Overhead Tank & Booster Pump Commissioning", 1, 35),
                    Triple("WC, Basins, Mixers & Water Heater Mounting", max(2, qty.bathroomsCount), 65)
                )
                else -> listOf(
                    Triple("First-Fix Chasing, PPR Piping & Drainage Stacks", max(2, qty.bathroomsCount + 1), 40),
                    Triple("Septic Inspection Chambers & Tank/Pump Rigging", max(1, qty.storeysCount), 25),
                    Triple("Sanitary Wares, Heaters & Final Leak Test", max(2, qty.bathroomsCount), 35)
                )
            }
        )

        val basePtRate = rate(rates, "plumb_labor_per_point") * when (effectiveConfig.approach) {
            PlumbingApproach.FULL_FIRST_AND_SECOND_FIX -> 1.0
            PlumbingApproach.FIRST_FIX_ROUGH_IN_ONLY -> 0.55
            PlumbingApproach.SECOND_FIX_SANITARY_AND_TANK -> 0.50
        }
        val hasCustomPlumb = config.laborRateRule.billingBasis != LaborBillingBasis.CATALOG_UNIT_DEFAULT ||
            (rateBatchSpecs["plumb_labor_per_point"]?.second ?: 1.0) > 1.0

        val rawItems = mutableListOf<LineItemDraft>()

        when (effectiveConfig.approach) {
            PlumbingApproach.FIRST_FIX_ROUGH_IN_ONLY -> {
                val s1 = stages[0]
                val s2 = stages[1]
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "50mm / 75mm / 110mm Heavy PVC Waste & Soil Pipes",
                        specification = "WC soil stacks, floor drains & vent risers" +
                            tierSpec(
                                practitionerTier,
                                " • Slope waste pipes evenly to soakaway",
                                " • Maintain 1:40 gradient fall & fit gully traps",
                                " • BS EN heavy PVC; 1:40 gradient & external air-vent stack"
                            ),
                        quantity = qty.pvcWasteSoilPipes,
                        unit = "lengths",
                        unitPrice = rate(rates, "plumb_pvc_waste_soil") * pipeMult,
                        stageOrder = s1.stageOrder,
                        stageName = s1.stageName
                    )
                )
                if (qty.inspectionChamberSets > 0.0) {
                    rawItems.add(
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "Inspection Chambers & Septic/Soakaway Tie-In",
                            specification = "External manhole covers, 110mm bends & sealing",
                            quantity = qty.inspectionChamberSets,
                            unit = "points",
                            unitPrice = rate(rates, "plumb_chamber_set"),
                            stageOrder = s1.stageOrder,
                            stageName = s1.stageName
                        )
                    )
                }
                rawItems.add(
                    flexibleLaborLine(
                        name = "Workmanship: Wall Chasing, Drainage & Chamber Rough-In",
                        specification = "Pipe trenching, floor traps & PVC stack gradients",
                        rawUnits = qty.totalWetPoints.toDouble(),
                        singularUnit = "point",
                        pluralUnit = "points",
                        defaultUnitRate = round(basePtRate * 0.50),
                        rule = config.laborRateRule,
                        rateKey = "plumb_labor_per_point",
                        rateBatchSpecs = rateBatchSpecs,
                        stageOrder = s1.stageOrder,
                        stageName = s1.stageName,
                        stageShare = 0.50
                    )
                )
                rawItems.addAll(
                    listOf(
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "${config.pipeGrade.label} — 20/25mm Supply Pipes (4m)",
                            specification = "Hot/cold bathroom & kitchen rough-in distribution" +
                                tierSpec(
                                    practitionerTier,
                                    " • Heat-weld PPR joints cleanly",
                                    " • Calibrated PPR fusion w/o squeezing pipe bore",
                                    " • PN20 thick-wall PPR; depth-gauge thermal fusion"
                                ),
                            quantity = qty.pprSupplyPipes20_25mm,
                            unit = "lengths",
                            unitPrice = rate(rates, "plumb_ppr_20_25_len") * pipeMult,
                            stageOrder = s2.stageOrder,
                            stageName = s2.stageName
                        ),
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "${config.pipeGrade.label} — 32mm Main Riser Pipes (4m)",
                            specification = "Overhead tank drop & pressure distribution (${qty.storeysCount} storey)",
                            quantity = qty.pprRiserPipes32mm,
                            unit = "lengths",
                            unitPrice = rate(rates, "plumb_ppr_32_riser") * pipeMult,
                            stageOrder = s2.stageOrder,
                            stageName = s2.stageName
                        ),
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "Brass Gate Valves, PPR Elbows, Tees & Tangit Gum",
                            specification = "Pressure manifolds, floor traps & jointing consumables",
                            quantity = qty.brassValvesAndFittingsSets,
                            unit = "sets",
                            unitPrice = rate(rates, "plumb_brass_fittings_set"),
                            stageOrder = s2.stageOrder,
                            stageName = s2.stageName
                        ),
                        flexibleLaborLine(
                            name = "Workmanship: PPR Hot-Fusion Piping & 6-Bar Pressure Test",
                            specification = "Thermal fusion welding & pressure gauge check" +
                                tierSpec(
                                    practitionerTier,
                                    " • Test water pressure before tiling wall pipes",
                                    " • Pump test all concealed PPR lines before plastering",
                                    " • Mandatory 6-bar 24-hour hydrostatic gauge hold"
                                ),
                            rawUnits = qty.totalWetPoints.toDouble(),
                            singularUnit = "point",
                            pluralUnit = "points",
                            defaultUnitRate = round(basePtRate * 0.50),
                            rule = config.laborRateRule,
                            rateKey = "plumb_labor_per_point",
                            rateBatchSpecs = rateBatchSpecs,
                            stageOrder = s2.stageOrder,
                            stageName = s2.stageName,
                            stageShare = 0.50
                        )
                    )
                )
            }

            PlumbingApproach.SECOND_FIX_SANITARY_AND_TANK -> {
                val s1 = stages[0]
                val s2 = stages[1]
                if (qty.overheadTankUnits > 0.0) {
                    rawItems.add(
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = config.tankCapacity.label,
                            specification = "Includes brass tank connectors, overflow & ball gauge",
                            quantity = qty.overheadTankUnits,
                            unit = "unit",
                            unitPrice = rate(rates, "plumb_tank_2000l") * config.tankCapacity.priceMultiplier,
                            stageOrder = s1.stageOrder,
                            stageName = s1.stageName
                        )
                    )
                    rawItems.add(
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "1HP Surface Booster Pump + Float Switch & Check Valve",
                            specification = "Automatic borehole-to-overhead tank pumping kit",
                            quantity = qty.boosterPumpSets,
                            unit = "set",
                            unitPrice = rate(rates, "plumb_booster_pump"),
                            stageOrder = s1.stageOrder,
                            stageName = s1.stageName
                        )
                    )
                    if (config.includeTankSteelTower) {
                        rawItems.add(
                            LineItemDraft(
                                category = LineItemCategory.MATERIAL,
                                name = "3m Heavy Steel Overhead Tank Stanchion Stand",
                                specification = "Angle-iron coated support tower anchored on concrete pads",
                                quantity = 1.0,
                                unit = "tower",
                                unitPrice = round(145000.0 * config.tankCapacity.priceMultiplier),
                                stageOrder = s1.stageOrder,
                                stageName = s1.stageName
                            )
                        )
                    }
                }
                rawItems.add(
                    if (hasCustomPlumb) {
                        flexibleLaborLine(
                            name = "Workmanship: Overhead Tank Rigging & Booster Pump Hookup",
                            specification = "Tank hoisting, float switch & non-return check-valve commissioning",
                            rawUnits = qty.totalWetPoints.toDouble(),
                            singularUnit = "point",
                            pluralUnit = "points",
                            defaultUnitRate = round(basePtRate * 0.35),
                            rule = config.laborRateRule,
                            rateKey = "plumb_labor_per_point",
                            rateBatchSpecs = rateBatchSpecs,
                            stageOrder = s1.stageOrder,
                            stageName = s1.stageName,
                            stageShare = 0.35
                        )
                    } else {
                        LineItemDraft(
                            category = LineItemCategory.LABOR,
                            name = "Workmanship: Overhead Tank Rigging & Booster Pump Hookup",
                            specification = "Tank hoisting, float switch & non-return check-valve commissioning",
                            quantity = 1.0,
                            unit = "system",
                            unitPrice = round(qty.totalWetPoints * basePtRate * 0.35),
                            stageOrder = s1.stageOrder,
                            stageName = s1.stageName
                        )
                    }
                )

                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Brass Gate Valves, Angle Valves & Silicone Sealants",
                        specification = "Fixture connection manifolds & jointing consumables",
                        quantity = qty.brassValvesAndFittingsSets,
                        unit = "sets",
                        unitPrice = rate(rates, "plumb_brass_fittings_set"),
                        stageOrder = s2.stageOrder,
                        stageName = s2.stageName
                    )
                )
                if (qty.wcAndBasinSets > 0.0) {
                    rawItems.add(
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "Ceramic WC Closet, Washbasin, Shower & Tap Mixers",
                            specification = "WC, washbasin, shower mixer, floor drain & angle valves (${qty.bathroomsCount} bathrooms)",
                            quantity = qty.wcAndBasinSets,
                            unit = "sets",
                            unitPrice = rate(rates, "plumb_wc_basin_set"),
                            stageOrder = s2.stageOrder,
                            stageName = s2.stageName
                        )
                    )
                }
                if (qty.kitchensCount > 0) {
                    rawItems.add(
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "Stainless Double-Bowl Kitchen Sink & Mixer Tap",
                            specification = "Includes bottle trap, flexible waste & angle valves",
                            quantity = qty.kitchensCount.toDouble(),
                            unit = "sets",
                            unitPrice = rate(rates, "plumb_kitchen_sink_set"),
                            stageOrder = s2.stageOrder,
                            stageName = s2.stageName
                        )
                    )
                }
                if (qty.waterHeatersCount > 0.0) {
                    rawItems.add(
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "Electric Water Heater (15L-30L) + Pressure Relief",
                            specification = "Bathroom hot water supply units",
                            quantity = qty.waterHeatersCount,
                            unit = "units",
                            unitPrice = rate(rates, "plumb_water_heater_15l"),
                            stageOrder = s2.stageOrder,
                            stageName = s2.stageName
                        )
                    )
                }
                rawItems.add(
                    flexibleLaborLine(
                        name = "Workmanship: WC, Basins, Mixers & Water Heater Mounting",
                        specification = "Sanitary ware installation, waxing & final leak testing",
                        rawUnits = qty.totalWetPoints.toDouble(),
                        singularUnit = "point",
                        pluralUnit = "points",
                        defaultUnitRate = round(basePtRate * 0.65),
                        rule = config.laborRateRule,
                        rateKey = "plumb_labor_per_point",
                        rateBatchSpecs = rateBatchSpecs,
                        stageOrder = s2.stageOrder,
                        stageName = s2.stageName,
                        stageShare = 0.65
                    )
                )
            }

            PlumbingApproach.FULL_FIRST_AND_SECOND_FIX -> {
                val s1 = stages[0]
                val s2 = stages[1]
                val s3 = stages[2]

                // Stage 1: First-Fix PPR & Drainage
                rawItems.addAll(
                    listOf(
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "${config.pipeGrade.label} — 20/25mm Supply Pipes (4m)",
                            specification = "Hot/cold bathroom & kitchen rough-in distribution" +
                                tierSpec(
                                    practitionerTier,
                                    " • Weld PPR joints clean",
                                    " • Hot-fusion depth w/o narrowing pipe bore",
                                    " • PN20 thick-wall PPR; 20s thermal fusion soak control"
                                ),
                            quantity = qty.pprSupplyPipes20_25mm,
                            unit = "lengths",
                            unitPrice = rate(rates, "plumb_ppr_20_25_len") * pipeMult,
                            stageOrder = s1.stageOrder,
                            stageName = s1.stageName
                        ),
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "${config.pipeGrade.label} — 32mm Main Riser Pipes (4m)",
                            specification = "Overhead tank drop & pressure distribution (${qty.storeysCount} storey)",
                            quantity = qty.pprRiserPipes32mm,
                            unit = "lengths",
                            unitPrice = rate(rates, "plumb_ppr_32_riser") * pipeMult,
                            stageOrder = s1.stageOrder,
                            stageName = s1.stageName
                        ),
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "50mm / 75mm / 110mm Heavy PVC Waste & Soil Pipes",
                            specification = "WC soil stacks, floor drains & vent risers" +
                                tierSpec(
                                    practitionerTier,
                                    " • Keep waste pipe slope toward soakaway",
                                    " • 1:40 slope fall & deep water-seal floor traps",
                                    " • BS EN heavy PVC; 1:40 gradient & external air-vent stack"
                                ),
                            quantity = qty.pvcWasteSoilPipes,
                            unit = "lengths",
                            unitPrice = rate(rates, "plumb_pvc_waste_soil") * pipeMult,
                            stageOrder = s1.stageOrder,
                            stageName = s1.stageName
                        ),
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "Brass Gate Valves, PPR Elbows, Tees & Tangit Gum",
                            specification = "Pressure manifolds, floor traps & jointing consumables",
                            quantity = qty.brassValvesAndFittingsSets,
                            unit = "sets",
                            unitPrice = rate(rates, "plumb_brass_fittings_set"),
                            stageOrder = s1.stageOrder,
                            stageName = s1.stageName
                        ),
                        flexibleLaborLine(
                            name = "Workmanship: First-Fix Chasing, PPR Fusion & Drainage Stacks",
                            specification = "Pipe routing, soil stack venting & pressure test" +
                                tierSpec(
                                    practitionerTier,
                                    " • Pressure-test wall pipes before tiling",
                                    " • Pump test all hidden PPR joints before screeding",
                                    " • 6-bar 24-hour hydrostatic gauge hold prior to tiling"
                                ),
                            rawUnits = qty.totalWetPoints.toDouble(),
                            singularUnit = "point",
                            pluralUnit = "points",
                            defaultUnitRate = round(basePtRate * 0.42),
                            rule = config.laborRateRule,
                            rateKey = "plumb_labor_per_point",
                            rateBatchSpecs = rateBatchSpecs,
                            stageOrder = s1.stageOrder,
                            stageName = s1.stageName,
                            stageShare = 0.42
                        )
                    )
                )

                // Stage 2: Septic Inspection Chambers & Overhead Tank/Pump
                if (qty.inspectionChamberSets > 0.0) {
                    rawItems.add(
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "Inspection Chambers & Septic/Soakaway Tie-In",
                            specification = "External manhole covers, 110mm bends & sealing",
                            quantity = qty.inspectionChamberSets,
                            unit = "points",
                            unitPrice = rate(rates, "plumb_chamber_set"),
                            stageOrder = s2.stageOrder,
                            stageName = s2.stageName
                        )
                    )
                }
                if (qty.overheadTankUnits > 0.0) {
                    rawItems.add(
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = config.tankCapacity.label,
                            specification = "Includes brass tank connectors, overflow & ball gauge" +
                                tierSpec(
                                    practitionerTier,
                                    " • Solid flat support under full tank bottom",
                                    " • Full base steel plate/concrete slab under tank",
                                    " • Dead-load sized pad + non-return backflow & air-release loop"
                                ),
                            quantity = qty.overheadTankUnits,
                            unit = "unit",
                            unitPrice = rate(rates, "plumb_tank_2000l") * config.tankCapacity.priceMultiplier,
                            stageOrder = s2.stageOrder,
                            stageName = s2.stageName
                        )
                    )
                    rawItems.add(
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "1HP Surface Booster Pump + Float Switch & Check Valve",
                            specification = "Automatic borehole-to-overhead tank pumping kit",
                            quantity = qty.boosterPumpSets,
                            unit = "set",
                            unitPrice = rate(rates, "plumb_booster_pump"),
                            stageOrder = s2.stageOrder,
                            stageName = s2.stageName
                        )
                    )
                    if (config.includeTankSteelTower) {
                        rawItems.add(
                            LineItemDraft(
                                category = LineItemCategory.MATERIAL,
                                name = "3m Heavy Steel Overhead Tank Stanchion Stand",
                                specification = "Angle-iron coated support tower anchored on concrete pads",
                                quantity = 1.0,
                                unit = "tower",
                                unitPrice = round(145000.0 * config.tankCapacity.priceMultiplier),
                                stageOrder = s2.stageOrder,
                                stageName = s2.stageName
                            )
                        )
                    }
                }
                rawItems.add(
                    if (hasCustomPlumb) {
                        flexibleLaborLine(
                            name = "Workmanship: Inspection Chambers & Tank/Pump Rigging",
                            specification = "External drainage gradient, overhead tank & pump hookup",
                            rawUnits = qty.totalWetPoints.toDouble(),
                            singularUnit = "point",
                            pluralUnit = "points",
                            defaultUnitRate = round(basePtRate * 0.25),
                            rule = config.laborRateRule,
                            rateKey = "plumb_labor_per_point",
                            rateBatchSpecs = rateBatchSpecs,
                            stageOrder = s2.stageOrder,
                            stageName = s2.stageName,
                            stageShare = 0.25
                        )
                    } else {
                        LineItemDraft(
                            category = LineItemCategory.LABOR,
                            name = "Workmanship: Inspection Chambers & Tank/Pump Rigging",
                            specification = "External drainage gradient, overhead tank & pump hookup",
                            quantity = max(1, qty.bathroomsCount).toDouble(),
                            unit = "zones",
                            unitPrice = round((qty.totalWetPoints * basePtRate * 0.25) / max(1, qty.bathroomsCount)),
                            stageOrder = s2.stageOrder,
                            stageName = s2.stageName
                        )
                    }
                )

                // Stage 3: Sanitary Wares, Heaters & Final Leak Test
                if (qty.wcAndBasinSets > 0.0) {
                    rawItems.add(
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "Ceramic WC Closet, Washbasin, Shower & Tap Mixers",
                            specification = "WC, washbasin, shower mixer, floor drain & angle valves (${qty.bathroomsCount} bathrooms)",
                            quantity = qty.wcAndBasinSets,
                            unit = "sets",
                            unitPrice = rate(rates, "plumb_wc_basin_set"),
                            stageOrder = s3.stageOrder,
                            stageName = s3.stageName
                        )
                    )
                }
                if (qty.kitchensCount > 0) {
                    rawItems.add(
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "Stainless Double-Bowl Kitchen Sink & Mixer Tap",
                            specification = "Includes bottle trap, flexible waste & angle valves",
                            quantity = qty.kitchensCount.toDouble(),
                            unit = "sets",
                            unitPrice = rate(rates, "plumb_kitchen_sink_set"),
                            stageOrder = s3.stageOrder,
                            stageName = s3.stageName
                        )
                    )
                }
                if (qty.waterHeatersCount > 0.0) {
                    rawItems.add(
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "Electric Water Heater (15L-30L) + Pressure Relief",
                            specification = "Bathroom hot water supply units",
                            quantity = qty.waterHeatersCount,
                            unit = "units",
                            unitPrice = rate(rates, "plumb_water_heater_15l"),
                            stageOrder = s3.stageOrder,
                            stageName = s3.stageName
                        )
                    )
                }
                rawItems.add(
                    flexibleLaborLine(
                        name = "Workmanship: Sanitary Wares, Heaters & Final Pressure Test",
                        specification = "WC/basin/sink mounting, silicone finish & leak certification",
                        rawUnits = qty.totalWetPoints.toDouble(),
                        singularUnit = "point",
                        pluralUnit = "points",
                        defaultUnitRate = round(basePtRate * 0.33),
                        rule = config.laborRateRule,
                        rateKey = "plumb_labor_per_point",
                        rateBatchSpecs = rateBatchSpecs,
                        stageOrder = s3.stageOrder,
                        stageName = s3.stageName,
                        stageShare = 0.33
                    )
                )
            }
        }

        val phaseMap = when (effectiveConfig.approach) {
            PlumbingApproach.FIRST_FIX_ROUGH_IN_ONLY -> listOf(PlumbingPhase.FIRST_FIX_PIPING, PlumbingPhase.FIRST_FIX_PIPING)
            PlumbingApproach.SECOND_FIX_SANITARY_AND_TANK -> listOf(PlumbingPhase.CHAMBERS_TANK_PUMP, PlumbingPhase.SANITARY_WARES_HEATERS)
            PlumbingApproach.FULL_FIRST_AND_SECOND_FIX -> listOf(
                PlumbingPhase.FIRST_FIX_PIPING,
                PlumbingPhase.CHAMBERS_TANK_PUMP,
                PlumbingPhase.SANITARY_WARES_HEATERS
            )
        }
        val (filteredStages, finalItems) = applyPhaseFilter(
            startDateEpoch = startDateEpoch,
            rawStages = stages,
            stagePhases = phaseMap,
            rawItems = rawItems,
            selectedPhases = config.customPhases,
            customLaborFee = customLaborFee
        )
        val totalLabor = finalItems.filter { it.category == LineItemCategory.LABOR }.sumOf { it.totalPrice }
        val dimSummary = "${qty.bathroomsCount} Bathroom(s) • ${qty.kitchensCount} Kitchen/Utility • ${qty.storeysCount} Storey(s) • ${qty.totalWetPoints} Wet Points"
        val phaseNote = phaseSuffix(config.customPhases) { it.label }

        return CalculatedQuoteDraft(
            tradeType = TradeType.PLUMBING,
            executionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            scopeSummary = "${effectiveConfig.approach.label} • ${config.pipeGrade.label}$phaseNote",
            dimensionSummary = dimSummary,
            lineItems = finalItems,
            stages = filteredStages,
            workerCount = workerCount,
            laborFee = totalLabor,
            logisticsFee = logisticsFee
        )
    }

    // -------------------------------------------------------------------------
    // 7. SOLAR & INVERTER SYSTEMS (STAGE-BY-STAGE)
    // -------------------------------------------------------------------------

    fun calculateSolar(
        config: SolarConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int = TradeType.SOLAR.defaultWorkers,
        customLaborFee: Double? = null,
        logisticsFee: Double = 25000.0,
        practitionerTier: PractitionerTier = PractitionerTier.MASTER_FOREMAN,
        rateBatchSpecs: Map<String, Pair<Double, Double>> = emptyMap()
    ): CalculatedQuoteDraft {
        val effectiveApproach = if (config.customPhases.isNotEmpty() && config.approach != SolarApproach.COMPLETE_HYBRID_SOLAR_SYSTEM) {
            SolarApproach.COMPLETE_HYBRID_SOLAR_SYSTEM
        } else {
            config.approach
        }
        val effectiveConfig = if (effectiveApproach == config.approach) config else config.copy(approach = effectiveApproach)

        val qty = MaterialQuantityEstimator.estimateSolarQuantities(effectiveConfig)
        val stages = buildStages(
            startDateEpoch = startDateEpoch,
            specs = when (effectiveConfig.approach) {
                SolarApproach.INVERTER_BATTERY_BACKUP_ONLY -> listOf(
                    Triple("Inverter & Battery Rack Mounting", 1, 50),
                    Triple("DB Essential Load Separation & Backup Test", 1, 50)
                )
                SolarApproach.SOLAR_PANEL_ARRAY_UPGRADE -> listOf(
                    Triple("Roof Rail Layout & Solar Panel Installation", 1, 55),
                    Triple("PV String Termination, SPD Protection & Charge Test", 1, 45)
                )
                else -> listOf(
                    Triple("Roof Survey, Rail Anchoring & Panel Mounting", 1, 35),
                    Triple("Inverter, Battery Bank, DC/AC SPD & Earthing Wiring", 1, 40),
                    Triple("Essential Circuit Separation & Load Commissioning", 1, 25)
                )
            }
        )

        val kvaScale = when (effectiveConfig.inverterCapacity) {
            SolarInverterCapacity.KVA_1_5_12V -> 0.70
            SolarInverterCapacity.KVA_3_5_24V -> 0.90
            SolarInverterCapacity.KVA_5_0_48V -> 1.15
            SolarInverterCapacity.KVA_10_0_48V -> 1.85
        }
        val approachMult = when (effectiveConfig.approach) {
            SolarApproach.COMPLETE_HYBRID_SOLAR_SYSTEM -> 1.0
            SolarApproach.INVERTER_BATTERY_BACKUP_ONLY -> 0.58
            SolarApproach.SOLAR_PANEL_ARRAY_UPGRADE -> 0.65
        }
        val baseLaborTotal = rate(rates, "solar_labor_base") * kvaScale * approachMult
        val hasCustomSolar = config.laborRateRule.billingBasis != LaborBillingBasis.CATALOG_UNIT_DEFAULT ||
            (rateBatchSpecs["solar_labor_base"]?.second ?: 1.0) > 1.0

        val rawItems = mutableListOf<LineItemDraft>()

        when (effectiveConfig.approach) {
            SolarApproach.INVERTER_BATTERY_BACKUP_ONLY -> {
                val s1 = stages[0]
                val s2 = stages[1]
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = config.inverterCapacity.label,
                        specification = "Pure sine-wave hybrid inverter w/ AC/Solar charger",
                        quantity = qty.inverterUnits.toDouble(),
                        unit = "unit",
                        unitPrice = rate(rates, config.inverterCapacity.rateKey),
                        stageOrder = s1.stageOrder,
                        stageName = s1.stageName
                    )
                )
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = config.batteryType.label,
                        specification = "Storage bank sized for ${config.inverterCapacity.label.substringBefore(" ")}",
                        quantity = qty.batteryCount.toDouble(),
                        unit = "units",
                        unitPrice = rate(rates, config.batteryType.rateKey),
                        stageOrder = s1.stageOrder,
                        stageName = s1.stageName
                    )
                )
                if (qty.batteryRackUnits > 0.0) {
                    rawItems.add(
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "Steel Battery Stand / Wall-Mount Enclosure",
                            specification = "Ventilated rack for ${qty.batteryCount} battery unit(s)",
                            quantity = qty.batteryRackUnits,
                            unit = "unit",
                            unitPrice = rate(rates, "solar_battery_rack"),
                            stageOrder = s1.stageOrder,
                            stageName = s1.stageName
                        )
                    )
                }
                rawItems.add(
                    if (hasCustomSolar) {
                        flexibleLaborLine(
                            name = "Workmanship: Inverter Wall Mounting & Battery Rack Assembly",
                            specification = "Ventilated placement & structural wall anchoring",
                            rawUnits = 1.0,
                            singularUnit = "system",
                            pluralUnit = "systems",
                            defaultUnitRate = round(baseLaborTotal * 0.50),
                            rule = config.laborRateRule,
                            rateKey = "solar_labor_base",
                            rateBatchSpecs = rateBatchSpecs,
                            stageOrder = s1.stageOrder,
                            stageName = s1.stageName,
                            stageShare = 0.50
                        )
                    } else {
                        LineItemDraft(
                            category = LineItemCategory.LABOR,
                            name = "Workmanship: Inverter Wall Mounting & Battery Rack Assembly",
                            specification = "Ventilated placement & structural wall anchoring",
                            quantity = 1.0,
                            unit = "system",
                            unitPrice = round(baseLaborTotal * 0.50),
                            stageOrder = s1.stageOrder,
                            stageName = s1.stageName
                        )
                    }
                )
                if (qty.batteryCable25mmMeters > 0.0) {
                    rawItems.add(
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "25mm² Pure Copper Battery Interconnect Cables + Lugs",
                            specification = "Crimped heavy-duty DC bus & inverter links",
                            quantity = qty.batteryCable25mmMeters,
                            unit = "meters",
                            unitPrice = rate(rates, "solar_batt_cable_25mm_m"),
                            stageOrder = s2.stageOrder,
                            stageName = s2.stageName
                        )
                    )
                }
                if (qty.protectionAndEarthingSets > 0.0) {
                    rawItems.add(
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "DC/AC Breakers, Dual SPD Surge Arrestor & Earth Kit",
                            specification = "AC changeover bypass, surge arrestor & earth rod",
                            quantity = qty.protectionAndEarthingSets,
                            unit = "kit",
                            unitPrice = rate(rates, "solar_protection_spd_kit"),
                            stageOrder = s2.stageOrder,
                            stageName = s2.stageName
                        )
                    )
                }
                rawItems.add(
                    if (hasCustomSolar) {
                        flexibleLaborLine(
                            name = "Workmanship: DB Essential Load Split, Earthing & Backup Test",
                            specification = "AC/DC breaker wiring, lug crimping & changeover test",
                            rawUnits = 1.0,
                            singularUnit = "system",
                            pluralUnit = "systems",
                            defaultUnitRate = round(baseLaborTotal * 0.50),
                            rule = config.laborRateRule,
                            rateKey = "solar_labor_base",
                            rateBatchSpecs = rateBatchSpecs,
                            stageOrder = s2.stageOrder,
                            stageName = s2.stageName,
                            stageShare = 0.50
                        )
                    } else {
                        LineItemDraft(
                            category = LineItemCategory.LABOR,
                            name = "Workmanship: DB Essential Load Split, Earthing & Backup Test",
                            specification = "AC/DC breaker wiring, lug crimping & changeover test",
                            quantity = 1.0,
                            unit = "system",
                            unitPrice = round(baseLaborTotal * 0.50),
                            stageOrder = s2.stageOrder,
                            stageName = s2.stageName
                        )
                    }
                )
            }

            SolarApproach.SOLAR_PANEL_ARRAY_UPGRADE -> {
                val s1 = stages[0]
                val s2 = stages[1]
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = config.panelWattage.label,
                        specification = "Total array power: ${fmt(qty.totalSolarWatts / 1000.0)} kWp",
                        quantity = qty.panelCount.toDouble(),
                        unit = "panels",
                        unitPrice = rate(rates, config.panelWattage.rateKey),
                        stageOrder = s1.stageOrder,
                        stageName = s1.stageName
                    )
                )
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Aluminum Roof Mounting Rails, Clamps & L-Feet",
                        specification = "Rust-free roof anchoring for ${qty.panelCount} panels",
                        quantity = qty.aluminumRailSets,
                        unit = "2-panel sets",
                        unitPrice = rate(rates, "solar_roof_rail_set"),
                        stageOrder = s1.stageOrder,
                        stageName = s1.stageName
                    )
                )
                if (config.includeRoofTiltBrackets) {
                    rawItems.add(
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "South-Facing Adjustable Angle Tilt Brackets",
                            specification = "Structural tilt frames for flat decking / east-west roofs",
                            quantity = qty.aluminumRailSets,
                            unit = "2-panel sets",
                            unitPrice = 24000.0,
                            stageOrder = s1.stageOrder,
                            stageName = s1.stageName
                        )
                    )
                }
                rawItems.add(
                    flexibleLaborLine(
                        name = "Workmanship: Roof Rail Anchoring & PV Panel String Mounting",
                        specification = "Sun-tilt alignment, flashing seal & panel clamping",
                        rawUnits = qty.panelCount.coerceAtLeast(1).toDouble(),
                        singularUnit = "panel",
                        pluralUnit = "panels",
                        defaultUnitRate = round((baseLaborTotal * 0.55) / max(1, qty.panelCount)),
                        rule = config.laborRateRule,
                        rateKey = "solar_labor_base",
                        rateBatchSpecs = rateBatchSpecs,
                        stageOrder = s1.stageOrder,
                        stageName = s1.stageName,
                        stageShare = 0.55
                    )
                )
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "6mm² Twin Solar PV DC Cable",
                        specification = "UV-resistant roof-to-inverter solar string feed",
                        quantity = qty.pvTwinCable6mmMeters,
                        unit = "meters",
                        unitPrice = rate(rates, "solar_pv_cable_6mm_m"),
                        stageOrder = s2.stageOrder,
                        stageName = s2.stageName
                    )
                )
                if (qty.protectionAndEarthingSets > 0.0) {
                    rawItems.add(
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "DC Isolator, Dual SPD Surge Arrestor, MC4 & Earth Kit",
                            specification = "PV DC arrestor, MC4 connectors & thunder earthing",
                            quantity = qty.protectionAndEarthingSets,
                            unit = "kit",
                            unitPrice = rate(rates, "solar_protection_spd_kit"),
                            stageOrder = s2.stageOrder,
                            stageName = s2.stageName
                        )
                    )
                }
                rawItems.add(
                    if (hasCustomSolar) {
                        flexibleLaborLine(
                            name = "Workmanship: PV String Termination, SPD & MPPT Charge Test",
                            specification = "Open-circuit voltage polarity check & MPPT yield test",
                            rawUnits = qty.panelCount.coerceAtLeast(1).toDouble(),
                            singularUnit = "panel",
                            pluralUnit = "panels",
                            defaultUnitRate = round((baseLaborTotal * 0.45) / max(1, qty.panelCount)),
                            rule = config.laborRateRule,
                            rateKey = "solar_labor_base",
                            rateBatchSpecs = rateBatchSpecs,
                            stageOrder = s2.stageOrder,
                            stageName = s2.stageName,
                            stageShare = 0.45
                        )
                    } else {
                        LineItemDraft(
                            category = LineItemCategory.LABOR,
                            name = "Workmanship: PV String Termination, SPD & MPPT Charge Test",
                            specification = "Open-circuit voltage polarity check & MPPT yield test",
                            quantity = 1.0,
                            unit = "array",
                            unitPrice = round(baseLaborTotal * 0.45),
                            stageOrder = s2.stageOrder,
                            stageName = s2.stageName
                        )
                    }
                )
            }

            SolarApproach.COMPLETE_HYBRID_SOLAR_SYSTEM -> {
                val s1 = stages[0]
                val s2 = stages[1]
                val s3 = stages[2]

                // Stage 1: Roof Survey, Rail Anchoring & Panel Mounting
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = config.panelWattage.label,
                        specification = "Total array power: ${fmt(qty.totalSolarWatts / 1000.0)} kWp" +
                            tierSpec(
                                practitionerTier,
                                " • Face open sun clear of shade",
                                " • Avoid parapet/tree shading 9am-4pm on roof",
                                " • MPPT Voc margin <= inverter max; 4.5-6.0 PSH yield"
                            ),
                        quantity = qty.panelCount.toDouble(),
                        unit = "panels",
                        unitPrice = rate(rates, config.panelWattage.rateKey),
                        stageOrder = s1.stageOrder,
                        stageName = s1.stageName
                    )
                )
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Aluminum Roof Mounting Rails, Clamps & L-Feet",
                        specification = "Rust-free roof anchoring for ${qty.panelCount} panels",
                        quantity = qty.aluminumRailSets,
                        unit = "2-panel sets",
                        unitPrice = rate(rates, "solar_roof_rail_set"),
                        stageOrder = s1.stageOrder,
                        stageName = s1.stageName
                    )
                )
                if (config.includeRoofTiltBrackets) {
                    rawItems.add(
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "South-Facing Adjustable Angle Tilt Brackets",
                            specification = "Structural tilt frames for flat decking / east-west roofs",
                            quantity = qty.aluminumRailSets,
                            unit = "2-panel sets",
                            unitPrice = 24000.0,
                            stageOrder = s1.stageOrder,
                            stageName = s1.stageName
                        )
                    )
                }
                rawItems.add(
                    flexibleLaborLine(
                        name = "Workmanship: Roof Survey, Rail Anchoring & PV Mounting",
                        specification = "Waterproof roof L-foot fixing & string cabling layout",
                        rawUnits = qty.panelCount.coerceAtLeast(1).toDouble(),
                        singularUnit = "panel",
                        pluralUnit = "panels",
                        defaultUnitRate = round((baseLaborTotal * 0.35) / max(1, qty.panelCount)),
                        rule = config.laborRateRule,
                        rateKey = "solar_labor_base",
                        rateBatchSpecs = rateBatchSpecs,
                        stageOrder = s1.stageOrder,
                        stageName = s1.stageName,
                        stageShare = 0.35
                    )
                )

                // Stage 2: Inverter, Battery Bank, DC/AC SPD & Earthing Wiring
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = config.inverterCapacity.label,
                        specification = "Pure sine-wave MPPT hybrid inverter w/ AC/Solar charger",
                        quantity = qty.inverterUnits.toDouble(),
                        unit = "unit",
                        unitPrice = rate(rates, config.inverterCapacity.rateKey),
                        stageOrder = s2.stageOrder,
                        stageName = s2.stageName
                    )
                )
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = config.batteryType.label,
                        specification = "Storage bank sized for ${config.inverterCapacity.label.substringBefore(" ")}" +
                            tierSpec(
                                practitionerTier,
                                " • Matched 12V/24V/48V battery bank",
                                " • Tubular 50% DoD / LiFePO4 80% DoD series strings",
                                " • Equalized strings; BMS CAN/RS485 closed-loop charge limits"
                            ),
                        quantity = qty.batteryCount.toDouble(),
                        unit = "units",
                        unitPrice = rate(rates, config.batteryType.rateKey),
                        stageOrder = s2.stageOrder,
                        stageName = s2.stageName
                    )
                )
                if (qty.batteryRackUnits > 0.0) {
                    rawItems.add(
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "Steel Battery Stand / Wall-Mount Enclosure",
                            specification = "Ventilated rack for ${qty.batteryCount} battery unit(s)",
                            quantity = qty.batteryRackUnits,
                            unit = "unit",
                            unitPrice = rate(rates, "solar_battery_rack"),
                            stageOrder = s2.stageOrder,
                            stageName = s2.stageName
                        )
                    )
                }
                val pvCableStage = stages[0]
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "6mm² Twin Solar PV DC Cable",
                        specification = "UV-resistant roof-to-inverter solar string feed",
                        quantity = qty.pvTwinCable6mmMeters,
                        unit = "meters",
                        unitPrice = rate(rates, "solar_pv_cable_6mm_m"),
                        stageOrder = pvCableStage.stageOrder,
                        stageName = pvCableStage.stageName
                    )
                )
                if (qty.batteryCable25mmMeters > 0.0) {
                    rawItems.add(
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "25mm² Pure Copper Battery Interconnect Cables + Lugs",
                            specification = "Crimped heavy-duty DC bus & inverter links",
                            quantity = qty.batteryCable25mmMeters,
                            unit = "meters",
                            unitPrice = rate(rates, "solar_batt_cable_25mm_m"),
                            stageOrder = s2.stageOrder,
                            stageName = s2.stageName
                        )
                    )
                }
                if (qty.protectionAndEarthingSets > 0.0) {
                    rawItems.add(
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "DC/AC Breakers, Dual SPD Surge Arrestor, MC4 & Earth Kit",
                            specification = "PV isolator, AC changeover bypass, thunder arrestor & earth rod" +
                                tierSpec(
                                    practitionerTier,
                                    " • Surge & lightning protection on roof + DB",
                                    " • Separate DC MCB + thunder SPD + earth pit",
                                    " • Dual Type-2 DC/AC SPD (< 5Ohm surge earth rod)"
                                ),
                            quantity = qty.protectionAndEarthingSets,
                            unit = "kit",
                            unitPrice = rate(rates, "solar_protection_spd_kit"),
                            stageOrder = s2.stageOrder,
                            stageName = s2.stageName
                        )
                    )
                }
                rawItems.add(
                    if (hasCustomSolar) {
                        flexibleLaborLine(
                            name = "Workmanship: Inverter, Battery Bank, DC/AC SPD & Earthing",
                            specification = "Lug crimping, breaker panel assembly & surge earthing",
                            rawUnits = qty.panelCount.coerceAtLeast(1).toDouble(),
                            singularUnit = "panel",
                            pluralUnit = "panels",
                            defaultUnitRate = round((baseLaborTotal * 0.45) / max(1, qty.panelCount)),
                            rule = config.laborRateRule,
                            rateKey = "solar_labor_base",
                            rateBatchSpecs = rateBatchSpecs,
                            stageOrder = s2.stageOrder,
                            stageName = s2.stageName,
                            stageShare = 0.45
                        )
                    } else {
                        LineItemDraft(
                            category = LineItemCategory.LABOR,
                            name = "Workmanship: Inverter, Battery Bank, DC/AC SPD & Earthing",
                            specification = "Lug crimping, breaker panel assembly & surge earthing",
                            quantity = 1.0,
                            unit = "system",
                            unitPrice = round(baseLaborTotal * 0.45),
                            stageOrder = s2.stageOrder,
                            stageName = s2.stageName
                        )
                    }
                )

                // Stage 3: Essential Circuit Separation & Load Commissioning
                rawItems.add(
                    if (hasCustomSolar) {
                        flexibleLaborLine(
                            name = "Workmanship: Essential Load Separation & System Commissioning",
                            specification = "DB bypass/heavy-load isolation & full load backup test" +
                                tierSpec(
                                    practitionerTier,
                                    " • Test lights, fans, TV & fridge backup changeover",
                                    " • Isolate heavy ACs/pumps off backup line",
                                    " • BMS handshake, cutoff thresholds & MPPT yield test"
                                ),
                            rawUnits = qty.panelCount.coerceAtLeast(1).toDouble(),
                            singularUnit = "panel",
                            pluralUnit = "panels",
                            defaultUnitRate = round((baseLaborTotal * 0.20) / max(1, qty.panelCount)),
                            rule = config.laborRateRule,
                            rateKey = "solar_labor_base",
                            rateBatchSpecs = rateBatchSpecs,
                            stageOrder = s3.stageOrder,
                            stageName = s3.stageName,
                            stageShare = 0.20
                        )
                    } else {
                        LineItemDraft(
                            category = LineItemCategory.LABOR,
                            name = "Workmanship: Essential Load Separation & System Commissioning",
                            specification = "DB bypass/heavy-load isolation & full load backup test" +
                                tierSpec(
                                    practitionerTier,
                                    " • Test lights, fans, TV & fridge backup changeover",
                                    " • Isolate heavy ACs/pumps off backup line",
                                    " • BMS handshake, cutoff thresholds & MPPT yield test"
                                ),
                            quantity = 1.0,
                            unit = "commissioning",
                            unitPrice = round(baseLaborTotal * 0.20),
                            stageOrder = s3.stageOrder,
                            stageName = s3.stageName
                        )
                    }
                )
            }
        }

        val phaseMap = when (effectiveConfig.approach) {
            SolarApproach.INVERTER_BATTERY_BACKUP_ONLY -> listOf(SolarPhase.INVERTER_BATTERY_SPD, SolarPhase.COMMISSIONING_LOAD_SPLIT)
            SolarApproach.SOLAR_PANEL_ARRAY_UPGRADE -> listOf(SolarPhase.PV_ARRAY_RAILS, SolarPhase.COMMISSIONING_LOAD_SPLIT)
            SolarApproach.COMPLETE_HYBRID_SOLAR_SYSTEM -> listOf(
                SolarPhase.PV_ARRAY_RAILS,
                SolarPhase.INVERTER_BATTERY_SPD,
                SolarPhase.COMMISSIONING_LOAD_SPLIT
            )
        }
        val (filteredStages, finalItems) = applyPhaseFilter(
            startDateEpoch = startDateEpoch,
            rawStages = stages,
            stagePhases = phaseMap,
            rawItems = rawItems,
            selectedPhases = config.customPhases,
            customLaborFee = customLaborFee
        )
        val totalLabor = finalItems.filter { it.category == LineItemCategory.LABOR }.sumOf { it.totalPrice }
        val dimSummary = buildString {
            if (qty.inverterUnits > 0) append("${config.inverterCapacity.label.substringBefore(" ")} Inverter")
            if (qty.batteryCount > 0) append(" • ${qty.batteryCount}× ${config.batteryType.unitDesc}")
            if (qty.panelCount > 0) append(" • ${qty.panelCount}× ${config.panelWattage.watts}W Panels (${fmt(qty.totalSolarWatts / 1000.0)}kWp)")
        }
        val phaseNote = phaseSuffix(config.customPhases) { it.label }

        return CalculatedQuoteDraft(
            tradeType = TradeType.SOLAR,
            executionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            scopeSummary = "${effectiveConfig.approach.label}$phaseNote",
            dimensionSummary = dimSummary.ifBlank { "Solar Configuration" },
            lineItems = finalItems,
            stages = filteredStages,
            workerCount = workerCount,
            laborFee = totalLabor,
            logisticsFee = logisticsFee
        )
    }

    // -------------------------------------------------------------------------
    // 8. TILING & FLOOR SCREEDING (STAGE-BY-STAGE)
    // -------------------------------------------------------------------------

    fun calculateTiling(
        config: TilingConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int = TradeType.TILING.defaultWorkers,
        customLaborFee: Double? = null,
        logisticsFee: Double = 30000.0,
        practitionerTier: PractitionerTier = PractitionerTier.MASTER_FOREMAN,
        rateBatchSpecs: Map<String, Pair<Double, Double>> = emptyMap()
    ): CalculatedQuoteDraft {
        val validEntries = config.entries.filter { it.widthMeters > 0 && it.heightMeters > 0 && it.quantity > 0 }
        val qty = MaterialQuantityEstimator.estimateTilingQuantities(config)
        val effectiveWastage = config.wastagePercent + config.layoutPattern.extraWastagePct
        val totalDaysBase = max(3, ceil(qty.netTileAreaSqM / 18.0).toInt())

        val stages = buildStages(
            startDateEpoch = startDateEpoch,
            specs = when (config.approach) {
                TilingApproach.FLOOR_TILING_ONLY -> listOf(
                    Triple("Sub-Floor Cleaning, Datum Leveling & Screeding Bed", max(1, totalDaysBase / 3), 30),
                    Triple("Floor Tile Layout, Wet/Adhesive Bedding & Cutting", max(1, totalDaysBase / 2), 50),
                    Triple("White Cement Grouting, Cleaning & Handover", 1, 20)
                )
                TilingApproach.BATHROOM_KITCHEN_WALL_TILING -> listOf(
                    Triple("Wall Hacking, Floor Slope Screeding & Wet-Zone Prep", max(1, totalDaysBase / 3), 25),
                    Triple("Wall & Anti-Slip Floor Tiling + Plumbing Cutouts", max(1, totalDaysBase / 2), 55),
                    Triple("Waterproof Grouting, Silicone Edge Trim & Handover", 1, 20)
                )
                TilingApproach.FULL_FLOOR_AND_WALL_TILING -> listOf(
                    Triple("Sub-Floor Leveling & Sand-Cement / Adhesive Screed Bed", max(1, totalDaysBase / 3), 30),
                    Triple("Main Floor Tile Laying & Perimeter Skirting Cutting", max(1, totalDaysBase / 2), 50),
                    Triple("Grouting, Aluminum Trims & Final Polishing", 1, 20)
                )
            }
        )
        val s1 = stages[0]
        val s2 = stages[1]
        val s3 = stages[2]

        val formatLaborFactor = when (config.tileFormat) {
            TileFormatOption.SPANISH_60X120 -> 1.28
            TileFormatOption.PORCELAIN_80X80 -> 1.15
            else -> 1.0
        }
        val approachLaborFactor = when (config.approach) {
            TilingApproach.BATHROOM_KITCHEN_WALL_TILING -> 1.18
            TilingApproach.FULL_FLOOR_AND_WALL_TILING -> 1.08
            TilingApproach.FLOOR_TILING_ONLY -> 1.0
        }
        val effectiveRatePerSqM = rate(rates, "tile_labor_per_sqm") * formatLaborFactor * approachLaborFactor

        val rawItems = mutableListOf<LineItemDraft>()

        // Stage 1: Floor Screeding / Adhesive Bedding Preparation
        rawItems.add(
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = "Portland Cement 50kg (${if (config.beddingMethod == TileBeddingMethod.TILE_ADHESIVE_GUM) "Leveling Screed" else "Floor Screed Bedding"})",
                specification = "${fmt(qty.netTileAreaSqM)}m² net area base screed prep",
                quantity = qty.cementBags50Kg,
                unit = "bags",
                unitPrice = rate(rates, "cement_bag_50kg"),
                stageOrder = s1.stageOrder,
                stageName = s1.stageName
            )
        )
        rawItems.add(
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = "Sharp River Sand (Screed & Mortar Bed)",
                specification = "Washed sharp sand for flat laser-level screed",
                quantity = qty.sharpSandTonnes,
                unit = "tonnes",
                unitPrice = rate(rates, "sharp_sand_tonne"),
                stageOrder = s1.stageOrder,
                stageName = s1.stageName
            )
        )
        if (qty.tileAdhesiveBags20Kg > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Polymer Tile Adhesive Gum / Cemfix (20kg Bag)",
                    specification = "High-bond notched trowel adhesive for heavy porcelain/walls" +
                        tierSpec(
                            practitionerTier,
                            " • Spread gum evenly w/ notched trowel",
                            " • Back-butter 60x60/80x80 porcelain slabs w/ Cemfix",
                            " • Polymer C2TE high-bond adhesive over <= 2mm/2m screed"
                        ),
                    quantity = qty.tileAdhesiveBags20Kg,
                    unit = "bags",
                    unitPrice = rate(rates, "tile_adhesive_gum_20kg"),
                    stageOrder = s1.stageOrder,
                    stageName = s1.stageName
                )
            )
        }
        if (config.includeWetZoneWaterproofing) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Wet-Zone Waterproof Tanking Slurry Membrane (20kg)",
                    specification = "Flexible damp-proof coating for toilets, baths & balconies before adhesive/screed",
                    quantity = ceil(qty.netTileAreaSqM / 14.0).coerceAtLeast(1.0),
                    unit = "buckets",
                    unitPrice = 28500.0,
                    stageOrder = s1.stageOrder,
                    stageName = s1.stageName
                )
            )
        }
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: Hacking, Laser Datum & Sub-Floor Screeding",
                specification = "${config.beddingMethod.label} across ${fmt(qty.floorAreaSqM)}m² floor" +
                    tierSpec(
                        practitionerTier,
                        " • Pull level lines cleanly before screeding",
                        " • Dampen slab & brush cement slurry before screed",
                        " • Laser datum <= 2mm/2m; 1:80 wet-zone fall to drains"
                    ),
                rawUnits = qty.floorAreaSqM,
                singularUnit = "m²",
                pluralUnit = "m²",
                defaultUnitRate = round(effectiveRatePerSqM * 0.35),
                rule = config.laborRateRule,
                rateKey = "tile_labor_per_sqm",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s1.stageOrder,
                stageName = s1.stageName,
                stageShare = 0.35
            )
        )

        // Stage 2: Tile Laying & Cutting
        rawItems.add(
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = "${config.tileFormat.label} (Main Floor)",
                specification = "${fmt(qty.floorAreaSqM)}m² net + ${fmt(effectiveWastage)}% cutting (${config.layoutPattern.label})" +
                    tierSpec(
                        practitionerTier,
                        " • Buy all cartons for each room at once",
                        " • Check carton color code & sort cut offcuts",
                        " • Same batch/caliber carton check"
                    ),
                quantity = qty.floorCartons,
                unit = "cartons",
                unitPrice = rate(rates, config.tileFormat.rateKey),
                stageOrder = s2.stageOrder,
                stageName = s2.stageName
            )
        )
        if (qty.wallOrSkirtingCartons > 0.0) {
            val wallRateKey = if (config.approach == TilingApproach.BATHROOM_KITCHEN_WALL_TILING) {
                TileFormatOption.WALL_30X60.rateKey
            } else {
                config.tileFormat.rateKey
            }
            val wallTileTitle = if (config.approach == TilingApproach.BATHROOM_KITCHEN_WALL_TILING) {
                "30×60cm Ceramic Wall Tiles (Wet Zones)"
            } else {
                "Floor Tile Allowance for Perimeter Skirting Drops"
            }
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = wallTileTitle,
                    specification = "${fmt(qty.skirtingOrWallAreaSqM)}m² net wall/skirting coverage",
                    quantity = qty.wallOrSkirtingCartons,
                    unit = "cartons",
                    unitPrice = rate(rates, wallRateKey),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
        }
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: Precision Tile Setting, Slope Control & Cutting",
                specification = "${config.tileFormat.label} • ${fmt(qty.netTileAreaSqM)}m² laid area" +
                    tierSpec(
                        practitionerTier,
                        " • Tap tiles solid w/ rubber mallet",
                        " • Check bathroom fall to drain & zero lippage",
                        " • Zero hollow acoustic voids; leveling clips & 1:80 bath slope"
                    ),
                rawUnits = qty.netTileAreaSqM,
                singularUnit = "m²",
                pluralUnit = "m²",
                defaultUnitRate = round(effectiveRatePerSqM * 0.48),
                rule = config.laborRateRule,
                rateKey = "tile_labor_per_sqm",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s2.stageOrder,
                stageName = s2.stageName,
                stageShare = 0.48
            )
        )

        // Stage 3: Grouting, Edge Trims & Handover
        rawItems.add(
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = "White Cement Grout & Pigmented Joint Sealer (5kg Pack)",
                specification = "Waterproof joint filling & stain-resistant grout seal",
                quantity = qty.whiteCementPacks5Kg,
                unit = "packs",
                unitPrice = rate(rates, "tile_white_cement_5kg"),
                stageOrder = s3.stageOrder,
                stageName = s3.stageName
            )
        )
        if (qty.spacerAndTrimSets > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Tile Leveling Spacers, Wedges & Aluminum Corner Trims",
                    specification = "Lippage-free alignment spacers & doorway/pillar trims",
                    quantity = qty.spacerAndTrimSets,
                    unit = "sets",
                    unitPrice = rate(rates, "tile_spacer_trim_set"),
                    stageOrder = s3.stageOrder,
                    stageName = s3.stageName
                )
            )
        }
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: Joint Grouting, Edge Trimming & Sponge Cleaning",
                specification = "Uniform 2mm joint grouting & cement film wash-down",
                rawUnits = qty.netTileAreaSqM,
                singularUnit = "m²",
                pluralUnit = "m²",
                defaultUnitRate = round(effectiveRatePerSqM * 0.17),
                rule = config.laborRateRule,
                rateKey = "tile_labor_per_sqm",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s3.stageOrder,
                stageName = s3.stageName,
                stageShare = 0.17
            )
        )

        val phaseMap = listOf(
            TilingPhase.SCREEDING_WATERPROOFING,
            TilingPhase.TILE_LAYING,
            TilingPhase.GROUTING_TRIMS
        )
        val (filteredStages, finalItems) = applyPhaseFilter(
            startDateEpoch = startDateEpoch,
            rawStages = stages,
            stagePhases = phaseMap,
            rawItems = rawItems,
            selectedPhases = config.customPhases,
            customLaborFee = customLaborFee
        )
        val totalLabor = finalItems.filter { it.category == LineItemCategory.LABOR }.sumOf { it.totalPrice }
        val dimSummary = buildString {
            append("${fmt(qty.floorAreaSqM)}m² floor")
            if (qty.skirtingOrWallAreaSqM > 0.0) append(" + ${fmt(qty.skirtingOrWallAreaSqM)}m² wall/skirting")
            append(" (${qty.totalCartons.toInt()} cartons)")
            if (validEntries.isNotEmpty()) {
                append(" • ")
                append(validEntries.joinToString("; ") {
                    "${it.label}: ${fmt(it.width)}${it.widthUnit.shortLabel}×${fmt(it.height)}${it.heightUnit.shortLabel} ×${it.quantity}"
                })
            }
        }
        val phaseNote = phaseSuffix(config.customPhases) { it.label }

        return CalculatedQuoteDraft(
            tradeType = TradeType.TILING,
            executionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            scopeSummary = "${config.approach.label} • ${config.tileFormat.label}$phaseNote",
            dimensionSummary = dimSummary,
            lineItems = finalItems,
            stages = filteredStages,
            workerCount = workerCount,
            laborFee = totalLabor,
            logisticsFee = logisticsFee
        )
    }

    // -------------------------------------------------------------------------
    // 9. P.O.P. & SUSPENDED CEILINGS (STAGE-BY-STAGE)
    // -------------------------------------------------------------------------

    fun calculatePop(
        config: PopConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int = TradeType.POP.defaultWorkers,
        customLaborFee: Double? = null,
        logisticsFee: Double = 25000.0,
        practitionerTier: PractitionerTier = PractitionerTier.MASTER_FOREMAN,
        rateBatchSpecs: Map<String, Pair<Double, Double>> = emptyMap()
    ): CalculatedQuoteDraft {
        val validEntries = config.entries.filter { it.widthMeters > 0 && it.heightMeters > 0 && it.quantity > 0 }
        val qty = MaterialQuantityEstimator.estimatePopQuantities(config)
        val totalWorkArea = (qty.ceilingAreaSqM + qty.wallSkimAreaSqM).coerceAtLeast(10.0)
        val totalDaysBase = max(3, ceil(totalWorkArea / 22.0).toInt())

        val stages = buildStages(
            startDateEpoch = startDateEpoch,
            specs = when (config.approach) {
                PopApproach.CLASSIC_CAST_POP_DESIGN -> listOf(
                    Triple("Scaffold Setup, Casting Bench & Ceiling Leveling", max(1, totalDaysBase / 3), 25),
                    Triple("Slab Casting, Filasse Hanging & Cove/Cornice Molding", max(1, totalDaysBase / 2), 55),
                    Triple("Joint Skimming, Spotlight Cutouts & Fine Sanding", 1, 20)
                )
                PopApproach.GYPSUM_BOARD_SUSPENDED -> listOf(
                    Triple("Laser Datum, Metal Furring Channel & Stud Framing", max(1, totalDaysBase / 3), 30),
                    Triple("Gypsum Board Fixing, Screw Setting & Drop Bulkheads", max(1, totalDaysBase / 2), 45),
                    Triple("Fiber Tape Jointing, Skim Coat & Lighting Cutouts", 1, 25)
                )
                PopApproach.WALL_SKIMMING_AND_CORNICE -> listOf(
                    Triple("Wall Scraping, Dust Priming & Surface Prep", 1, 25),
                    Triple("Two-Coat P.O.P. Satin Wall Skimming & Cornices", max(1, totalDaysBase / 2), 55),
                    Triple("Fine Grade Sanding & Paint-Ready Inspection", 1, 20)
                )
            }
        )
        val s1 = stages[0]
        val s2 = stages[1]
        val s3 = stages[2]

        val basePopLaborPerSqM = rate(rates, "pop_labor_per_sqm") * when (config.approach) {
            PopApproach.CLASSIC_CAST_POP_DESIGN -> config.complexity.materialAndLaborMultiplier
            PopApproach.GYPSUM_BOARD_SUSPENDED -> config.complexity.materialAndLaborMultiplier * 0.92
            PopApproach.WALL_SKIMMING_AND_CORNICE -> 0.55
        }

        val rawItems = mutableListOf<LineItemDraft>()

        // Stage 1: Framing / Bench / Primer Prep
        if (qty.metalChannelLengths > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Galvanized Ceiling Furring & Perimeter Channels (3m)",
                    specification = "Suspension grid framing for ${fmt(qty.ceilingAreaSqM)}m² ceiling",
                    quantity = qty.metalChannelLengths,
                    unit = "lengths",
                    unitPrice = rate(rates, "pop_metal_channel_len"),
                    stageOrder = s1.stageOrder,
                    stageName = s1.stageName
                )
            )
        }
        rawItems.add(
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = "P.O.P. Binding Agent, Mold Oil & Prep Sanding Set",
                specification = "Ceiling/wall adhesion prep & mold release consumables",
                quantity = qty.primerAndFinishingSets,
                unit = "sets",
                unitPrice = rate(rates, "pop_binding_primer_set"),
                stageOrder = s1.stageOrder,
                stageName = s1.stageName
            )
        )
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: Water-Level Datum, Hangers & Grid/Bench Prep",
                specification = "${config.complexity.label} • Setting ceiling drops & cove levels",
                rawUnits = totalWorkArea,
                singularUnit = "m²",
                pluralUnit = "m²",
                defaultUnitRate = round(basePopLaborPerSqM * 0.25),
                rule = config.laborRateRule,
                rateKey = "pop_labor_per_sqm",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s1.stageOrder,
                stageName = s1.stageName,
                stageShare = 0.25
            )
        )

        // Stage 2: Main Casting / Gypsum Boards & Hanging
        if (qty.popCastingBags40Kg > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Original P.O.P. Casting Powder (40kg Bag)",
                    specification = "Includes ceiling design drops, cornices & joint finishing" +
                        tierSpec(
                            practitionerTier,
                            " • Buy dry fresh 40kg POP bags without lumps",
                            " • Confirm roof leak test passes before POP casting",
                            " • Dry-stored unlumped gypsum; controlled water-plaster ratio"
                        ),
                    quantity = qty.popCastingBags40Kg,
                    unit = "bags",
                    unitPrice = rate(rates, "pop_casting_powder_40kg"),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
        }
        if (qty.filasseFiberKg > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Filasse / Sisal Fiber Reinforcement",
                    specification = "High-tensile fiber mesh for cast slabs & hangers" +
                        tierSpec(
                            practitionerTier,
                            " • Mix plenty filasse fiber so cast stays strong",
                            " • Double-twist filasse hangers into decking/noggins",
                            " • Sisal fiber ribs anchored @ 600mm galvanized hanger centers"
                        ),
                    quantity = qty.filasseFiberKg,
                    unit = "kg",
                    unitPrice = rate(rates, "pop_filasse_fiber_kg"),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
        }
        if (qty.gypsumBoards4x8 > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Gypsum Board Sheets 12.5mm (4ft×8ft)",
                    specification = "${fmt(qty.effectiveDesignAreaSqM)}m² effective suspended ceiling surface" +
                        tierSpec(
                            practitionerTier,
                            " • Stagger board joints & screw tight to metal frame",
                            " • Use galvanized channels @ 400-600mm & joint mesh tape",
                            " • 12.5mm BS EN board on galvanized channels w/ bugle screws"
                        ),
                    quantity = qty.gypsumBoards4x8,
                    unit = "boards",
                    unitPrice = rate(rates, "pop_gypsum_board_4x8"),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
        }
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: ${if (config.approach == PopApproach.GYPSUM_BOARD_SUSPENDED) "Board Fixing & Cove Drop Framing" else if (config.approach == PopApproach.WALL_SKIMMING_AND_CORNICE) "Two-Coat Satin Wall Skimming & Cornice" else "Cast Slab Hanging, Dome & Cove Molding"}",
                specification = "${config.approach.label} across ${fmt(totalWorkArea)}m²",
                rawUnits = totalWorkArea,
                singularUnit = "m²",
                pluralUnit = "m²",
                defaultUnitRate = round(basePopLaborPerSqM * 0.55),
                rule = config.laborRateRule,
                rateKey = "pop_labor_per_sqm",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s2.stageOrder,
                stageName = s2.stageName,
                stageShare = 0.55
            )
        )

        // Stage 3: Joint Finishing, Cutouts & Sanding
        if (qty.screwAndTapeSets > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Drywall Screws, Fisher Anchor Bolts & Fiber Joint Tape",
                    specification = "Anti-crack seam tape & mechanical suspension fasteners",
                    quantity = qty.screwAndTapeSets,
                    unit = "sets",
                    unitPrice = rate(rates, "pop_screw_tape_set"),
                    stageOrder = s3.stageOrder,
                    stageName = s3.stageName
                )
            )
        }
        if (config.includeShadowGapAndMoldTrim) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Perimeter Shadow-Gap Trim & Molded Cornice Corners",
                    specification = "Precision perimeter shadow-reveal channels & anti-damp edge seal",
                    quantity = ceil(qty.perimeterMeters / 3.0).coerceAtLeast(2.0),
                    unit = "lengths",
                    unitPrice = 4200.0,
                    stageOrder = s3.stageOrder,
                    stageName = s3.stageName
                )
            )
        }
        val spotlightSpec = if (config.includeSpotlightCutouts) {
            "LED rope-light lip finishing, spotlight hole coring & fine sanding" +
                tierSpec(
                    practitionerTier,
                    " • Sand ceiling clean & cut neat spotlight holes",
                    " • Keep rope-light lip level & driver vents accessible",
                    " • Laser datum <= 3mm tolerance & P240 sanding QC"
                )
        } else {
            "Fine joint blending, sanding & paint-ready inspection" +
                tierSpec(
                    practitionerTier,
                    " • Smooth fine-sand finish ready for emulsion paint",
                    " • Fiber-tape all joints & dress corners cleanly",
                    " • Laser datum <= 3mm tolerance & P240 sanding QC"
                )
        }
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: Skim Jointing, Cutouts & Fine Sanding",
                specification = spotlightSpec,
                rawUnits = totalWorkArea,
                singularUnit = "m²",
                pluralUnit = "m²",
                defaultUnitRate = round(basePopLaborPerSqM * 0.20),
                rule = config.laborRateRule,
                rateKey = "pop_labor_per_sqm",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s3.stageOrder,
                stageName = s3.stageName,
                stageShare = 0.20
            )
        )

        val phaseMap = listOf(
            PopPhase.DATUM_HANGERS_FRAMING,
            PopPhase.CASTING_OR_BOARDING,
            PopPhase.FINISHING_LIGHTS_SKIM
        )
        val (filteredStages, finalItems) = applyPhaseFilter(
            startDateEpoch = startDateEpoch,
            rawStages = stages,
            stagePhases = phaseMap,
            rawItems = rawItems,
            selectedPhases = config.customPhases,
            customLaborFee = customLaborFee
        )
        val totalLabor = finalItems.filter { it.category == LineItemCategory.LABOR }.sumOf { it.totalPrice }
        val dimSummary = buildString {
            if (qty.ceilingAreaSqM > 0.0) append("${fmt(qty.ceilingAreaSqM)}m² ceiling (${config.complexity.label})")
            if (qty.wallSkimAreaSqM > 0.0) {
                if (isNotEmpty()) append(" + ")
                append("${fmt(qty.wallSkimAreaSqM)}m² wall skim")
            }
            if (validEntries.isNotEmpty()) {
                append(" • ")
                append(validEntries.joinToString("; ") {
                    "${it.label}: ${fmt(it.width)}${it.widthUnit.shortLabel}×${fmt(it.height)}${it.heightUnit.shortLabel} ×${it.quantity}"
                })
            }
        }
        val phaseNote = phaseSuffix(config.customPhases) { it.label }

        return CalculatedQuoteDraft(
            tradeType = TradeType.POP,
            executionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            scopeSummary = "${config.approach.label} • ${config.complexity.label}$phaseNote",
            dimensionSummary = dimSummary,
            lineItems = finalItems,
            stages = filteredStages,
            workerCount = workerCount,
            laborFee = totalLabor,
            logisticsFee = logisticsFee
        )
    }

    // -------------------------------------------------------------------------
    // 9B. PAINTING, WALL SCREEDING & COATINGS (STAGE-BY-STAGE)
    // -------------------------------------------------------------------------

    fun calculatePainting(
        config: PaintingConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int = 2,
        customLaborFee: Double? = null,
        logisticsFee: Double = 18000.0,
        practitionerTier: PractitionerTier = PractitionerTier.MASTER_FOREMAN,
        rateBatchSpecs: Map<String, Pair<Double, Double>> = emptyMap()
    ): CalculatedQuoteDraft {
        val qty = MaterialQuantityEstimator.estimatePaintingQuantities(config)
        val isRepaintOnly = config.approach == PaintingApproach.REPAINT_AND_TOUCHUP_ONLY
        val rawStages = buildStages(
            startDateEpoch = startDateEpoch,
            specs = listOf(
                Triple("Wall Screeding, Putty & P120 Sanding Prep", if (isRepaintOnly) 1 else 2, 30),
                Triple("Alkali Primer Sealing & Masking Tape Protection", 1, 25),
                Triple("Final ${config.coatsCount}-Coat Finish Paint & Gloss Doors", 2, 45)
            )
        )
        val s1 = rawStages[0]
        val s2 = rawStages[1]
        val s3 = rawStages[2]
        val baseLaborRate = rate(rates, "paint_labor_per_sqm") * when (config.approach) {
            PaintingApproach.FULL_SCREED_PRIMER_AND_PAINT -> 1.15
            PaintingApproach.REPAINT_AND_TOUCHUP_ONLY -> 0.85
            PaintingApproach.EXTERIOR_TEXCOTE_WEATHERPROOF -> 1.25
        }
        val rawItems = mutableListOf<LineItemDraft>()

        if (qty.screedPuttyBags20Kg > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "POP Wall Screeding Putty (20kg Bag)",
                    specification = "Smooth mirror wall skim for ${fmt(qty.wallAreaSqM)}m² walls",
                    quantity = qty.screedPuttyBags20Kg,
                    unit = "bags",
                    unitPrice = rate(rates, "paint_screed_putty_20kg"),
                    stageOrder = s1.stageOrder,
                    stageName = s1.stageName
                )
            )
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Acrylic Top-Bond Screeding Binder (4L Keg)",
                    specification = "Locks putty grip so screed never flakes or bubbles",
                    quantity = ceil(qty.screedPuttyBags20Kg / 3.0).coerceAtLeast(1.0),
                    unit = "kegs (4L)",
                    unitPrice = rate(rates, "paint_topbond_4l"),
                    stageOrder = s1.stageOrder,
                    stageName = s1.stageName
                )
            )
        }
        rawItems.add(
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = "Paint Rollers, Brushes, Sandpaper & Masking Kit",
                specification = "Wool/microfiber sleeves, P120/P180 abrasive sheets & floor drop-cloth",
                quantity = qty.rollerBrushAndMaskingSets,
                unit = "sets",
                unitPrice = rate(rates, "paint_roller_kit"),
                stageOrder = s1.stageOrder,
                stageName = s1.stageName
            )
        )
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: Wall Scraping, Screed Putty & Sanding Prep",
                specification = tierSpec(
                    practitionerTier,
                    "Scrapes sand bumps & applies smooth wall putty",
                    "Floodlight grazing check & uniform sanding dust-down",
                    "Dual-skim putty coat with floodlight flatness QA"
                ),
                rawUnits = qty.wallAreaSqM,
                singularUnit = "m²",
                pluralUnit = "m²",
                defaultUnitRate = round(baseLaborRate * 0.35),
                rule = config.laborRateRule,
                rateKey = "paint_labor_per_sqm",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s1.stageOrder,
                stageName = s1.stageName,
                stageShare = 0.35
            )
        )

        rawItems.add(
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = "Alkali-Resistant Undercoat / Primer (20L Bucket)",
                specification = "Seals fresh cement & prevents damp efflorescence",
                quantity = qty.primerBuckets20L,
                unit = "buckets",
                unitPrice = rate(rates, "paint_primer_20l"),
                stageOrder = s2.stageOrder,
                stageName = s2.stageName
            )
        )
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: Surface Masking & Alkali Primer Coat",
                specification = "Masks switches, cornices & tiles before primer rolling",
                rawUnits = qty.wallAreaSqM,
                singularUnit = "m²",
                pluralUnit = "m²",
                defaultUnitRate = round(baseLaborRate * 0.25),
                rule = config.laborRateRule,
                rateKey = "paint_labor_per_sqm",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s2.stageOrder,
                stageName = s2.stageName,
                stageShare = 0.25
            )
        )

        rawItems.add(
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = config.finishGrade.label,
                specification = "${config.coatsCount} finish coats across ${fmt(qty.grossPaintAreaSqM)}m² (incl. ${config.wastagePercent.toInt()}% buffer)",
                quantity = qty.finishPaintBuckets20L,
                unit = "buckets",
                unitPrice = rate(rates, config.finishGrade.rateKey),
                stageOrder = s3.stageOrder,
                stageName = s3.stageName
            )
        )
        if (qty.glossDoorPaintTins4L > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Oil Gloss Enamel Paint (4L Tin) — Doors & Frames",
                    specification = "Covers ${config.doorsAndFramesCount} timber/metal doors & frames",
                    quantity = qty.glossDoorPaintTins4L,
                    unit = "tins (4L)",
                    unitPrice = rate(rates, "paint_gloss_4l"),
                    stageOrder = s3.stageOrder,
                    stageName = s3.stageName
                )
            )
        }
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: Final ${config.coatsCount}-Coat Cutting-In, Rolling & Trim",
                specification = "Crisp ceiling line cutting & roller finish across ${fmt(qty.wallAreaSqM)}m²",
                rawUnits = qty.wallAreaSqM,
                singularUnit = "m²",
                pluralUnit = "m²",
                defaultUnitRate = round(baseLaborRate * 0.40),
                rule = config.laborRateRule,
                rateKey = "paint_labor_per_sqm",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s3.stageOrder,
                stageName = s3.stageName,
                stageShare = 0.40
            )
        )

        val (filteredStages, finalItems) = applyPhaseFilter(
            startDateEpoch = startDateEpoch,
            rawStages = rawStages,
            stagePhases = listOf(
                PaintingPhase.WALL_SCREEDING_SANDING,
                PaintingPhase.PRIMER_FIRST_COAT,
                PaintingPhase.FINAL_FINISH_GLOSS
            ),
            rawItems = rawItems,
            selectedPhases = config.customPhases,
            customLaborFee = customLaborFee
        )
        val totalLabor = finalItems.filter { it.category == LineItemCategory.LABOR }.sumOf { it.totalPrice }
        val phaseNote = phaseSuffix(config.customPhases) { it.label }

        return CalculatedQuoteDraft(
            tradeType = TradeType.PAINTING,
            executionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            scopeSummary = "${config.approach.label} • ${config.finishGrade.label}$phaseNote",
            dimensionSummary = "${fmt(qty.wallAreaSqM)}m² walls • ${config.coatsCount} coats • ${config.doorsAndFramesCount} doors/frames",
            lineItems = finalItems,
            stages = filteredStages,
            workerCount = workerCount,
            laborFee = totalLabor,
            logisticsFee = logisticsFee
        )
    }

    // -------------------------------------------------------------------------
    // 9C. INTERLOCKING PAVERS & COMPOUND KERBS (STAGE-BY-STAGE)
    // -------------------------------------------------------------------------

    fun calculateInterlock(
        config: InterlockConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int = 3,
        customLaborFee: Double? = null,
        logisticsFee: Double = 35000.0,
        practitionerTier: PractitionerTier = PractitionerTier.MASTER_FOREMAN,
        rateBatchSpecs: Map<String, Pair<Double, Double>> = emptyMap()
    ): CalculatedQuoteDraft {
        val qty = MaterialQuantityEstimator.estimateInterlockQuantities(config)
        val rawStages = buildStages(
            startDateEpoch = startDateEpoch,
            specs = listOf(
                Triple("Site Clearing, Drainage Slope & Sub-Base Compaction", 2, 25),
                Triple("Stone Dust Screeding & Interlock Stone Laying", 3, 50),
                Triple("Precast Kerbs, Cement Edge Haunch & Joint Grout", 2, 25)
            )
        )
        val s1 = rawStages[0]
        val s2 = rawStages[1]
        val s3 = rawStages[2]
        val baseLaborSqm = rate(rates, "interlock_labor_per_sqm")
        val rawItems = mutableListOf<LineItemDraft>()

        if (qty.hardcoreGraniteTonnes > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Crushed Granite / Hardcore Base (per Tonne)",
                    specification = "Load-bearing sub-base under driveway & compound",
                    quantity = qty.hardcoreGraniteTonnes,
                    unit = "tonnes",
                    unitPrice = rate(rates, "granite_tonne"),
                    stageOrder = s1.stageOrder,
                    stageName = s1.stageName
                )
            )
        }
        if (config.includeVibroCompactorAndWash) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Plate Compactor Hire, Fuel & Joint Sand",
                    specification = "Mechanical ramming so heavy cars never sink pavers",
                    quantity = 1.0,
                    unit = "lot",
                    unitPrice = rate(rates, "interlock_compactor_lot"),
                    stageOrder = s1.stageOrder,
                    stageName = s1.stageName
                )
            )
        }
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: Compound Grading, Fall Slope & Compaction",
                specification = tierSpec(
                    practitionerTier,
                    "Levels soil & drains rainwater cleanly to gate channel",
                    "Sub-base stringline grading (1:60 drain fall) + plate ramming",
                    "Compacted sub-base >= 95% MDD slope verified to drain"
                ),
                rawUnits = qty.pavedAreaSqM,
                singularUnit = "m²",
                pluralUnit = "m²",
                defaultUnitRate = round(baseLaborSqm * 0.25),
                rule = config.laborRateRule,
                rateKey = "interlock_labor_per_sqm",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s1.stageOrder,
                stageName = s1.stageName,
                stageShare = 0.25
            )
        )

        rawItems.add(
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = "Granite Quarry Stone Dust Bed (per Tonne)",
                specification = "50mm screeded bedding layer beneath paving stones",
                quantity = qty.stoneDustTonnes,
                unit = "tonnes",
                unitPrice = rate(rates, "interlock_stone_dust_tonne"),
                stageOrder = s2.stageOrder,
                stageName = s2.stageName
            )
        )
        rawItems.add(
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = config.stoneType.label,
                specification = "~${qty.estimatedStonesCount} vibrated stones (incl. ${config.wastagePercent.toInt()}% edge cuts)",
                quantity = qty.paverOrderSqM,
                unit = "m²",
                unitPrice = rate(rates, config.stoneType.rateKey),
                stageOrder = s2.stageOrder,
                stageName = s2.stageName
            )
        )
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: Stone Dust Screeding, Pattern Laying & Edge Cuts",
                specification = "Stringline straight joints, diamond saw cuts & locking",
                rawUnits = qty.pavedAreaSqM,
                singularUnit = "m²",
                pluralUnit = "m²",
                defaultUnitRate = round(baseLaborSqm * 0.50),
                rule = config.laborRateRule,
                rateKey = "interlock_labor_per_sqm",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s2.stageOrder,
                stageName = s2.stageName,
                stageShare = 0.50
            )
        )

        if (qty.precastKerbs1mCount > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Precast Concrete Garden / Driveway Kerbs (1m)",
                    specification = "Perimeter retaining kerbs across ${fmt(config.kerbLinearMeters)}m border",
                    quantity = qty.precastKerbs1mCount,
                    unit = "pcs",
                    unitPrice = rate(rates, "interlock_kerb_unit"),
                    stageOrder = s3.stageOrder,
                    stageName = s3.stageName
                )
            )
        }
        rawItems.add(
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = "Portland Cement 50kg (Kerb Haunch & Edge Lock)",
                specification = "Secures perimeter kerbs and border stones against shifting",
                quantity = qty.cementBags50Kg,
                unit = "bags",
                unitPrice = rate(rates, "cement_bag_50kg"),
                stageOrder = s3.stageOrder,
                stageName = s3.stageName
            )
        )
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: Kerb Bedding, Edge Concreting & Final Compaction",
                specification = "Edge haunching, dry stone-dust sweeping & surface wash",
                rawUnits = qty.pavedAreaSqM,
                singularUnit = "m²",
                pluralUnit = "m²",
                defaultUnitRate = round(baseLaborSqm * 0.25),
                rule = config.laborRateRule,
                rateKey = "interlock_labor_per_sqm",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s3.stageOrder,
                stageName = s3.stageName,
                stageShare = 0.25
            )
        )

        val (filteredStages, finalItems) = applyPhaseFilter(
            startDateEpoch = startDateEpoch,
            rawStages = rawStages,
            stagePhases = listOf(
                InterlockPhase.SUBBASE_GRADING_COMPACTION,
                InterlockPhase.STONE_DUST_AND_LAYING,
                InterlockPhase.KERBS_GROUT_SEALING
            ),
            rawItems = rawItems,
            selectedPhases = config.customPhases,
            customLaborFee = customLaborFee
        )
        val totalLabor = finalItems.filter { it.category == LineItemCategory.LABOR }.sumOf { it.totalPrice }
        val phaseNote = phaseSuffix(config.customPhases) { it.label }

        return CalculatedQuoteDraft(
            tradeType = TradeType.INTERLOCK,
            executionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            scopeSummary = "${config.stoneType.label}$phaseNote",
            dimensionSummary = "${fmt(qty.pavedAreaSqM)}m² paved area (~${qty.estimatedStonesCount} stones) • ${fmt(qty.precastKerbs1mCount)}m kerbs",
            lineItems = finalItems,
            stages = filteredStages,
            workerCount = workerCount,
            laborFee = totalLabor,
            logisticsFee = logisticsFee
        )
    }

    // -------------------------------------------------------------------------
    // 9D. AIR CONDITIONING & SPLIT COOLING (STAGE-BY-STAGE)
    // -------------------------------------------------------------------------

    fun calculateHvacAc(
        config: HvacAcConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int = 2,
        customLaborFee: Double? = null,
        logisticsFee: Double = 18000.0,
        practitionerTier: PractitionerTier = PractitionerTier.MASTER_FOREMAN,
        rateBatchSpecs: Map<String, Pair<Double, Double>> = emptyMap()
    ): CalculatedQuoteDraft {
        val qty = MaterialQuantityEstimator.estimateHvacAcQuantities(config)
        val isPipingOnly = config.scope == HvacInstallationScope.PIPING_FIRST_FIX_ONLY
        val supplyMachines = config.scope == HvacInstallationScope.SUPPLY_AND_INSTALL_FULL
        val rawStages = buildStages(
            startDateEpoch = startDateEpoch,
            specs = listOf(
                Triple("Insulated Copper Piping, Drain PVC & Wall Brackets", 1, 35),
                Triple("Indoor Evaporator, Outdoor Condenser & AVS Isolator", 1, 40),
                Triple("Nitrogen/Vacuum Purge, Gas Check & Cooling Test Run", 1, 25)
            )
        )
        val s1 = rawStages[0]
        val s2 = rawStages[1]
        val s3 = rawStages[2]
        val baseLaborPerUnit = rate(rates, "hvac_labor_per_unit") * if (isPipingOnly) 0.55 else 1.0
        val rawItems = mutableListOf<LineItemDraft>()

        rawItems.add(
            LineItemDraft(
                category = LineItemCategory.MATERIAL,
                name = "Insulated Copper Pipe Pair + 4-Core Control Cable",
                specification = "${qty.unitsCount} AC point(s) × ${fmt(config.averagePipeRunMeters)}m average run w/ Armaflex foam",
                quantity = qty.totalCopperPipeMeters,
                unit = "meters",
                unitPrice = rate(rates, "hvac_copper_pipe_m"),
                stageOrder = s1.stageOrder,
                stageName = s1.stageName
            )
        )
        if (qty.drainPipeLengths > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "25mm Condensate Drain PVC Pipe & Elbows (4m)",
                    specification = "Chased sloped drain lines preventing indoor wall dampness",
                    quantity = qty.drainPipeLengths,
                    unit = "lengths",
                    unitPrice = rate(rates, "elec_pvc_pipe_25mm"),
                    stageOrder = s1.stageOrder,
                    stageName = s1.stageName
                )
            )
        }
        if (qty.outdoorBracketSets > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Heavy-Duty Outdoor Condenser Wall Brackets & Bolts",
                    specification = "Powder-coated L-brackets w/ rubber vibration dampers",
                    quantity = qty.outdoorBracketSets,
                    unit = "sets",
                    unitPrice = rate(rates, "hvac_bracket_set"),
                    stageOrder = s1.stageOrder,
                    stageName = s1.stageName
                )
            )
        }
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: Wall Chasing, Copper Piping & Bracket Fixing",
                specification = "Pressure-sealed copper bends, drain slope & bracket anchoring",
                rawUnits = qty.unitsCount.toDouble(),
                singularUnit = "AC",
                pluralUnit = "ACs",
                defaultUnitRate = round(baseLaborPerUnit * 0.35),
                rule = config.laborRateRule,
                rateKey = "hvac_labor_per_unit",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s1.stageOrder,
                stageName = s1.stageName,
                stageShare = 0.35
            )
        )

        if (!isPipingOnly) {
            if (supplyMachines) {
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "${config.unitCapacity.label} (${config.unitCapacity.btuLabel})",
                        specification = "Indoor blower, outdoor compressor, remote & warranty card",
                        quantity = qty.unitsCount.toDouble(),
                        unit = "units",
                        unitPrice = rate(rates, config.unitCapacity.rateKey),
                        stageOrder = s2.stageOrder,
                        stageName = s2.stageName
                    )
                )
            }
            if (qty.isolatorAndAvsUnits > 0.0) {
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "30A AC DP Isolator Switch + AVS Surge Guard",
                        specification = "Voltage spike protection against PHCN/generator fluctuations",
                        quantity = qty.isolatorAndAvsUnits,
                        unit = "units",
                        unitPrice = rate(rates, "hvac_isolator_avs_unit"),
                        stageOrder = s2.stageOrder,
                        stageName = s2.stageName
                    )
                )
            }
            rawItems.add(
                flexibleLaborLine(
                    name = "Workmanship: Indoor/Outdoor Mounting, Flaring & Wiring",
                    specification = "Laser level indoor backing plate, flare nut torque & isolator tie",
                    rawUnits = qty.unitsCount.toDouble(),
                    singularUnit = "AC",
                    pluralUnit = "ACs",
                    defaultUnitRate = round(baseLaborPerUnit * 0.40),
                    rule = config.laborRateRule,
                    rateKey = "hvac_labor_per_unit",
                    rateBatchSpecs = rateBatchSpecs,
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName,
                    stageShare = 0.40
                )
            )

            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "R410A / R32 Refrigerant Trim, Vacuum Pump & Leak Sundries",
                    specification = "Deep vacuuming & top-up for long copper pipe runs",
                    quantity = qty.gasAndSundrySets,
                    unit = "sets",
                    unitPrice = rate(rates, "hvac_gas_vacuum_lot"),
                    stageOrder = s3.stageOrder,
                    stageName = s3.stageName
                )
            )
            rawItems.add(
                flexibleLaborLine(
                    name = "Workmanship: Vacuuming, Gas Check & Cooling Performance Test",
                    specification = tierSpec(
                        practitionerTier,
                        "Verifies cold air temp & zero water drip",
                        "Leak-soaps all flares, drains test water & confirms amp draw",
                        "500-micron vacuum pull, Delta-T cooling check & current log"
                    ),
                    rawUnits = qty.unitsCount.toDouble(),
                    singularUnit = "AC",
                    pluralUnit = "ACs",
                    defaultUnitRate = round(baseLaborPerUnit * 0.25),
                    rule = config.laborRateRule,
                    rateKey = "hvac_labor_per_unit",
                    rateBatchSpecs = rateBatchSpecs,
                    stageOrder = s3.stageOrder,
                    stageName = s3.stageName,
                    stageShare = 0.25
                )
            )
        }

        val (filteredStages, finalItems) = applyPhaseFilter(
            startDateEpoch = startDateEpoch,
            rawStages = rawStages,
            stagePhases = listOf(
                HvacPhase.CONCEALED_PIPING_BRACKETS,
                HvacPhase.INDOOR_OUTDOOR_MOUNTING,
                HvacPhase.VACUUM_GAS_COMMISSIONING
            ),
            rawItems = rawItems,
            selectedPhases = if (isPipingOnly) setOf(HvacPhase.CONCEALED_PIPING_BRACKETS) else config.customPhases,
            customLaborFee = customLaborFee
        )
        val totalLabor = finalItems.filter { it.category == LineItemCategory.LABOR }.sumOf { it.totalPrice }
        val phaseNote = phaseSuffix(config.customPhases) { it.label }

        return CalculatedQuoteDraft(
            tradeType = TradeType.HVAC_AC,
            executionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            scopeSummary = "${config.scope.label} • ${config.unitCapacity.label}$phaseNote",
            dimensionSummary = "${qty.unitsCount} AC unit(s) • ${fmt(qty.totalCopperPipeMeters)}m copper pipe",
            lineItems = finalItems,
            stages = filteredStages,
            workerCount = workerCount,
            laborFee = totalLabor,
            logisticsFee = logisticsFee
        )
    }

    // -------------------------------------------------------------------------
    // 9E. CCTV, ELECTRIC FENCE & GATE SECURITY (STAGE-BY-STAGE)
    // -------------------------------------------------------------------------

    fun calculateSecurityCctv(
        config: SecurityCctvConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int = 2,
        customLaborFee: Double? = null,
        logisticsFee: Double = 18000.0,
        practitionerTier: PractitionerTier = PractitionerTier.MASTER_FOREMAN,
        rateBatchSpecs: Map<String, Pair<Double, Double>> = emptyMap()
    ): CalculatedQuoteDraft {
        val qty = MaterialQuantityEstimator.estimateSecurityCctvQuantities(config)
        val rawStages = buildStages(
            startDateEpoch = startDateEpoch,
            specs = listOf(
                Triple("Cabling Conduit, Fence Poles & High-Tensile Wire", 1, 35),
                Triple("Cameras, DVR/HDD, Energizer / Gate Motor Mounting", 2, 45),
                Triple("Phone App Sync, UPS Backup & Perimeter Test", 1, 20)
            )
        )
        val s1 = rawStages[0]
        val s2 = rawStages[1]
        val s3 = rawStages[2]
        val totalPoints = (qty.cameraCount + if (qty.fenceEnergizerSets > 0.0) 4 else 0 + if (qty.gateMotorUnits > 0.0) 2 else 0).coerceAtLeast(2)
        val basePointRate = rate(rates, "sec_labor_per_point")
        val rawItems = mutableListOf<LineItemDraft>()

        if (qty.cableRollsOrMeters > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Pure-Copper Cat6 / RG59+Power Security Cable",
                    specification = "Weather-protected cable run w/ PVC conduit clips",
                    quantity = qty.cableRollsOrMeters,
                    unit = "meters",
                    unitPrice = rate(rates, "sec_cable_m"),
                    stageOrder = s1.stageOrder,
                    stageName = s1.stageName
                )
            )
        }
        if (qty.fencePolesCount > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Insulated Security Fence Strainer & Intermediate Poles",
                    specification = "Spaced along ${fmt(config.fencePerimeterMeters)}m perimeter wall coping",
                    quantity = qty.fencePolesCount,
                    unit = "poles",
                    unitPrice = rate(rates, "sec_fence_pole_unit"),
                    stageOrder = s1.stageOrder,
                    stageName = s1.stageName
                )
            )
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "High-Tensile Electric Fence Wire & Tension Springs (100m)",
                    specification = "6-line/8-line perimeter shock barrier w/ warning tags",
                    quantity = qty.fenceHtWireRolls,
                    unit = "rolls",
                    unitPrice = rate(rates, "sec_fence_ht_wire_roll"),
                    stageOrder = s1.stageOrder,
                    stageName = s1.stageName
                )
            )
        }
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: Conduit Cabling, Wall Drilling & Pole Mounting",
                specification = "Concealed/trunked wiring & rawl-bolted fence pole alignment",
                rawUnits = totalPoints.toDouble(),
                singularUnit = "point",
                pluralUnit = "points",
                defaultUnitRate = round(basePointRate * 0.35),
                rule = config.laborRateRule,
                rateKey = "sec_labor_per_point",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s1.stageOrder,
                stageName = s1.stageName,
                stageShare = 0.35
            )
        )

        if (qty.cameraCount > 0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = config.channelPack.label,
                    specification = "DVR/NVR recorder pre-fitted with surveillance storage HDD",
                    quantity = 1.0,
                    unit = "kit",
                    unitPrice = rate(rates, config.channelPack.recorderRateKey),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "5MP Color-Night-Vision Weatherproof CCTV Camera",
                    specification = "Outdoor/indoor IP66 dome & bullet camera coverage",
                    quantity = qty.cameraCount.toDouble(),
                    unit = "cameras",
                    unitPrice = rate(rates, "sec_camera_hd_unit"),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
        }
        if (qty.fenceEnergizerSets > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "High-Voltage Fence Energizer, Siren, Backup Battery & Earth Kit",
                    specification = "12-hour battery backup + anti-tamper alarm siren",
                    quantity = 1.0,
                    unit = "set",
                    unitPrice = rate(rates, "sec_fence_energizer_set"),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
        }
        if (qty.gateMotorUnits > 0.0) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "Motorized Sliding Gate Opener Kit + Remotes + Video Intercom",
                    specification = "Gear rack, safety photocell beam, 2 remotes & gate bell",
                    quantity = 1.0,
                    unit = "kit",
                    unitPrice = rate(rates, "sec_gate_motor_kit"),
                    stageOrder = s2.stageOrder,
                    stageName = s2.stageName
                )
            )
        }
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: Device Mounting, Crimping & Hardware Integration",
                specification = "Weatherproof junction boxes, BNC/RJ45 crimping & energizer/motor fix",
                rawUnits = totalPoints.toDouble(),
                singularUnit = "point",
                pluralUnit = "points",
                defaultUnitRate = round(basePointRate * 0.45),
                rule = config.laborRateRule,
                rateKey = "sec_labor_per_point",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s2.stageOrder,
                stageName = s2.stageName,
                stageShare = 0.45
            )
        )

        if (config.includeMonitorAndBackupUps) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "12V PSU Distribution Box, Baluns & 1kVA Backup UPS",
                    specification = "Keeps cameras online through NEPA changeovers",
                    quantity = qty.powerBoxAndBalunSets.coerceAtLeast(1.0),
                    unit = "sets",
                    unitPrice = rate(rates, "sec_psu_ups_set"),
                    stageOrder = s3.stageOrder,
                    stageName = s3.stageName
                )
            )
        }
        rawItems.add(
            flexibleLaborLine(
                name = "Workmanship: Network Setup, Mobile Phone Live-View & Handover",
                specification = tierSpec(
                    practitionerTier,
                    "Sets angles & links mobile phone live camera app",
                    "Schedules motion recording, cleans blind spots & tests alarm siren",
                    "Static LAN/P2P app setup, IR glare tuning & earth spike <5 Ohm test"
                ),
                rawUnits = totalPoints.toDouble(),
                singularUnit = "point",
                pluralUnit = "points",
                defaultUnitRate = round(basePointRate * 0.20),
                rule = config.laborRateRule,
                rateKey = "sec_labor_per_point",
                rateBatchSpecs = rateBatchSpecs,
                stageOrder = s3.stageOrder,
                stageName = s3.stageName,
                stageShare = 0.20
            )
        )

        val (filteredStages, finalItems) = applyPhaseFilter(
            startDateEpoch = startDateEpoch,
            rawStages = rawStages,
            stagePhases = listOf(
                SecurityPhase.CONDUIT_CABLING_FENCE_POLES,
                SecurityPhase.CAMERAS_DVR_ENERGIZER,
                SecurityPhase.COMMISSIONING_PHONE_VIEW
            ),
            rawItems = rawItems,
            selectedPhases = config.customPhases,
            customLaborFee = customLaborFee
        )
        val totalLabor = finalItems.filter { it.category == LineItemCategory.LABOR }.sumOf { it.totalPrice }
        val dimSummary = buildList {
            if (qty.cameraCount > 0) add("${qty.cameraCount} cameras (${config.channelPack.label})")
            if (qty.fenceEnergizerSets > 0.0) add("${fmt(config.fencePerimeterMeters)}m electric fence")
            if (qty.gateMotorUnits > 0.0) add("1 sliding gate motor")
        }.joinToString(" • ")
        val phaseNote = phaseSuffix(config.customPhases) { it.label }

        return CalculatedQuoteDraft(
            tradeType = TradeType.SECURITY_CCTV,
            executionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            scopeSummary = "${config.scope.label}$phaseNote",
            dimensionSummary = dimSummary,
            lineItems = finalItems,
            stages = filteredStages,
            workerCount = workerCount,
            laborFee = totalLabor,
            logisticsFee = logisticsFee
        )
    }

    fun calculateExcavationConcrete(
        config: ExcavationConcreteConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int = TradeType.EXCAVATION_CONCRETE.defaultWorkers,
        customLaborFee: Double? = null,
        logisticsFee: Double = 45000.0,
        practitionerTier: PractitionerTier = PractitionerTier.MASTER_FOREMAN,
        rateBatchSpecs: Map<String, Pair<Double, Double>> = emptyMap()
    ): CalculatedQuoteDraft = ExtendedTradeCalculators.calculateExcavationConcrete(
        config, rates, startDateEpoch, workerCount, customLaborFee, logisticsFee, practitionerTier, rateBatchSpecs
    )

    fun calculatePlastering(
        config: PlasteringConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int = TradeType.PLASTERING.defaultWorkers,
        customLaborFee: Double? = null,
        logisticsFee: Double = 25000.0,
        practitionerTier: PractitionerTier = PractitionerTier.MASTER_FOREMAN,
        rateBatchSpecs: Map<String, Pair<Double, Double>> = emptyMap()
    ): CalculatedQuoteDraft = ExtendedTradeCalculators.calculatePlastering(
        config, rates, startDateEpoch, workerCount, customLaborFee, logisticsFee, practitionerTier, rateBatchSpecs
    )

    fun calculateCabinetryJoinery(
        config: CabinetryJoineryConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int = TradeType.CABINETRY_JOINERY.defaultWorkers,
        customLaborFee: Double? = null,
        logisticsFee: Double = 30000.0,
        practitionerTier: PractitionerTier = PractitionerTier.MASTER_FOREMAN,
        rateBatchSpecs: Map<String, Pair<Double, Double>> = emptyMap()
    ): CalculatedQuoteDraft = ExtendedTradeCalculators.calculateCabinetryJoinery(
        config, rates, startDateEpoch, workerCount, customLaborFee, logisticsFee, practitionerTier, rateBatchSpecs
    )

    fun calculateGlassCubicles(
        config: GlassCubiclesConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int = TradeType.GLASS_CUBICLES.defaultWorkers,
        customLaborFee: Double? = null,
        logisticsFee: Double = 35000.0,
        practitionerTier: PractitionerTier = PractitionerTier.MASTER_FOREMAN,
        rateBatchSpecs: Map<String, Pair<Double, Double>> = emptyMap()
    ): CalculatedQuoteDraft = ExtendedTradeCalculators.calculateGlassCubicles(
        config, rates, startDateEpoch, workerCount, customLaborFee, logisticsFee, practitionerTier, rateBatchSpecs
    )

    fun calculateSmartAccess(
        config: SmartAccessConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int = TradeType.SMART_ACCESS.defaultWorkers,
        customLaborFee: Double? = null,
        logisticsFee: Double = 22000.0,
        practitionerTier: PractitionerTier = PractitionerTier.MASTER_FOREMAN,
        rateBatchSpecs: Map<String, Pair<Double, Double>> = emptyMap()
    ): CalculatedQuoteDraft = ExtendedTradeCalculators.calculateSmartAccess(
        config, rates, startDateEpoch, workerCount, customLaborFee, logisticsFee, practitionerTier, rateBatchSpecs
    )

    fun calculateBoreholeWater(
        config: BoreholeWaterConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int = TradeType.BOREHOLE_WATER.defaultWorkers,
        customLaborFee: Double? = null,
        logisticsFee: Double = 65000.0,
        practitionerTier: PractitionerTier = PractitionerTier.MASTER_FOREMAN,
        rateBatchSpecs: Map<String, Pair<Double, Double>> = emptyMap()
    ): CalculatedQuoteDraft = ExtendedTradeCalculators.calculateBoreholeWater(
        config, rates, startDateEpoch, workerCount, customLaborFee, logisticsFee, practitionerTier, rateBatchSpecs
    )

    fun calculateScaffoldRental(
        config: ScaffoldRentalConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int = TradeType.SCAFFOLD_RENTAL.defaultWorkers,
        customLaborFee: Double? = null,
        logisticsFee: Double = 45000.0,
        practitionerTier: PractitionerTier = PractitionerTier.MASTER_FOREMAN,
        rateBatchSpecs: Map<String, Pair<Double, Double>> = emptyMap()
    ): CalculatedQuoteDraft = ExtendedTradeCalculators.calculateScaffoldRental(
        config, rates, startDateEpoch, workerCount, customLaborFee, logisticsFee, practitionerTier, rateBatchSpecs
    )

    fun calculateLandscaping(
        config: LandscapingConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int = TradeType.LANDSCAPING.defaultWorkers,
        customLaborFee: Double? = null,
        logisticsFee: Double = 30000.0,
        practitionerTier: PractitionerTier = PractitionerTier.MASTER_FOREMAN,
        rateBatchSpecs: Map<String, Pair<Double, Double>> = emptyMap()
    ): CalculatedQuoteDraft = ExtendedTradeCalculators.calculateLandscaping(
        config, rates, startDateEpoch, workerCount, customLaborFee, logisticsFee, practitionerTier, rateBatchSpecs
    )

    fun calculateArchitecture(
        config: ArchitectureConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int = TradeType.ARCHITECTURE.defaultWorkers,
        customLaborFee: Double? = null,
        logisticsFee: Double = 20000.0,
        practitionerTier: PractitionerTier = PractitionerTier.MASTER_FOREMAN,
        rateBatchSpecs: Map<String, Pair<Double, Double>> = emptyMap()
    ): CalculatedQuoteDraft = ExtendedTradeCalculators.calculateArchitecture(
        config, rates, startDateEpoch, workerCount, customLaborFee, logisticsFee, practitionerTier, rateBatchSpecs
    )

    fun calculateSiteEngineering(
        config: SiteEngineeringConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int = TradeType.SITE_ENGINEERING.defaultWorkers,
        customLaborFee: Double? = null,
        logisticsFee: Double = 25000.0,
        practitionerTier: PractitionerTier = PractitionerTier.MASTER_FOREMAN,
        rateBatchSpecs: Map<String, Pair<Double, Double>> = emptyMap()
    ): CalculatedQuoteDraft = ExtendedTradeCalculators.calculateSiteEngineering(
        config, rates, startDateEpoch, workerCount, customLaborFee, logisticsFee, practitionerTier, rateBatchSpecs
    )

    fun calculateSurveyGeotech(
        config: SurveyGeotechConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int = TradeType.SURVEY_GEOTECH.defaultWorkers,
        customLaborFee: Double? = null,
        logisticsFee: Double = 30000.0,
        practitionerTier: PractitionerTier = PractitionerTier.MASTER_FOREMAN,
        rateBatchSpecs: Map<String, Pair<Double, Double>> = emptyMap()
    ): CalculatedQuoteDraft = ExtendedTradeCalculators.calculateSurveyGeotech(
        config, rates, startDateEpoch, workerCount, customLaborFee, logisticsFee, practitionerTier, rateBatchSpecs
    )

    // -------------------------------------------------------------------------
    // 10. LABOR-ONLY CALCULATION (CLIENT SUPPLIES MATERIALS) — ALL 25 VERTICALS
    // -------------------------------------------------------------------------

    fun calculateLaborOnly(
        tradeType: TradeType,
        aluminumConfig: AluminumConfig,
        weldingConfig: WeldingConfig,
        blockworkConfig: BlockworkConfig,
        roofingWoodConfig: RoofingWoodConfig,
        electricalConfig: ElectricalConfig,
        plumbingConfig: PlumbingConfig,
        solarConfig: SolarConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int,
        customLaborFee: Double? = null,
        logisticsFee: Double,
        includeMinorConsumables: Boolean,
        tilingConfig: TilingConfig = TilingConfig(),
        popConfig: PopConfig = PopConfig(),
        practitionerTier: PractitionerTier = PractitionerTier.MASTER_FOREMAN,
        rateBatchSpecs: Map<String, Pair<Double, Double>> = emptyMap(),
        ironBendingConfig: IronBendingConfig = IronBendingConfig(),
        paintingConfig: PaintingConfig = PaintingConfig(),
        interlockConfig: InterlockConfig = InterlockConfig(),
        hvacAcConfig: HvacAcConfig = HvacAcConfig(),
        securityCctvConfig: SecurityCctvConfig = SecurityCctvConfig(),
        excavationConcreteConfig: ExcavationConcreteConfig = ExcavationConcreteConfig(),
        plasteringConfig: PlasteringConfig = PlasteringConfig(),
        cabinetryJoineryConfig: CabinetryJoineryConfig = CabinetryJoineryConfig(),
        glassCubiclesConfig: GlassCubiclesConfig = GlassCubiclesConfig(),
        smartAccessConfig: SmartAccessConfig = SmartAccessConfig(),
        boreholeWaterConfig: BoreholeWaterConfig = BoreholeWaterConfig(),
        scaffoldRentalConfig: ScaffoldRentalConfig = ScaffoldRentalConfig(),
        landscapingConfig: LandscapingConfig = LandscapingConfig(),
        architectureConfig: ArchitectureConfig = ArchitectureConfig(),
        siteEngineeringConfig: SiteEngineeringConfig = SiteEngineeringConfig(),
        surveyGeotechConfig: SurveyGeotechConfig = SurveyGeotechConfig()
    ): CalculatedQuoteDraft {
        val fullDraft = when (tradeType) {
            TradeType.ALUMINUM -> calculateAluminum(aluminumConfig, rates, startDateEpoch, workerCount, null, logisticsFee, practitionerTier, rateBatchSpecs)
            TradeType.WELDING -> calculateWelding(weldingConfig, rates, startDateEpoch, workerCount, null, logisticsFee, practitionerTier, rateBatchSpecs)
            TradeType.BLOCKWORK -> calculateBlockwork(blockworkConfig, rates, startDateEpoch, workerCount, null, logisticsFee, practitionerTier, rateBatchSpecs)
            TradeType.IRON_BENDING -> calculateIronBending(ironBendingConfig, rates, startDateEpoch, workerCount, null, logisticsFee, practitionerTier, rateBatchSpecs)
            TradeType.ROOFING_WOOD -> calculateRoofingWood(roofingWoodConfig, rates, startDateEpoch, workerCount, null, logisticsFee, practitionerTier, rateBatchSpecs)
            TradeType.EXCAVATION_CONCRETE -> calculateExcavationConcrete(excavationConcreteConfig, rates, startDateEpoch, workerCount, null, logisticsFee, practitionerTier, rateBatchSpecs)
            TradeType.PLASTERING -> calculatePlastering(plasteringConfig, rates, startDateEpoch, workerCount, null, logisticsFee, practitionerTier, rateBatchSpecs)
            TradeType.PAINTING -> calculatePainting(paintingConfig, rates, startDateEpoch, workerCount, null, logisticsFee, practitionerTier, rateBatchSpecs)
            TradeType.CABINETRY_JOINERY -> calculateCabinetryJoinery(cabinetryJoineryConfig, rates, startDateEpoch, workerCount, null, logisticsFee, practitionerTier, rateBatchSpecs)
            TradeType.GLASS_CUBICLES -> calculateGlassCubicles(glassCubiclesConfig, rates, startDateEpoch, workerCount, null, logisticsFee, practitionerTier, rateBatchSpecs)
            TradeType.ELECTRICAL -> calculateElectrical(electricalConfig, rates, startDateEpoch, workerCount, null, logisticsFee, practitionerTier, rateBatchSpecs)
            TradeType.PLUMBING -> calculatePlumbing(plumbingConfig, rates, startDateEpoch, workerCount, null, logisticsFee, practitionerTier, rateBatchSpecs)
            TradeType.BOREHOLE_WATER -> calculateBoreholeWater(boreholeWaterConfig, rates, startDateEpoch, workerCount, null, logisticsFee, practitionerTier, rateBatchSpecs)
            TradeType.SOLAR -> calculateSolar(solarConfig, rates, startDateEpoch, workerCount, null, logisticsFee, practitionerTier, rateBatchSpecs)
            TradeType.TILING -> calculateTiling(tilingConfig, rates, startDateEpoch, workerCount, null, logisticsFee, practitionerTier, rateBatchSpecs)
            TradeType.POP -> calculatePop(popConfig, rates, startDateEpoch, workerCount, null, logisticsFee, practitionerTier, rateBatchSpecs)
            TradeType.INTERLOCK -> calculateInterlock(interlockConfig, rates, startDateEpoch, workerCount, null, logisticsFee, practitionerTier, rateBatchSpecs)
            TradeType.LANDSCAPING -> calculateLandscaping(landscapingConfig, rates, startDateEpoch, workerCount, null, logisticsFee, practitionerTier, rateBatchSpecs)
            TradeType.HVAC_AC -> calculateHvacAc(hvacAcConfig, rates, startDateEpoch, workerCount, null, logisticsFee, practitionerTier, rateBatchSpecs)
            TradeType.SECURITY_CCTV -> calculateSecurityCctv(securityCctvConfig, rates, startDateEpoch, workerCount, null, logisticsFee, practitionerTier, rateBatchSpecs)
            TradeType.SMART_ACCESS -> calculateSmartAccess(smartAccessConfig, rates, startDateEpoch, workerCount, null, logisticsFee, practitionerTier, rateBatchSpecs)
            TradeType.SCAFFOLD_RENTAL -> calculateScaffoldRental(scaffoldRentalConfig, rates, startDateEpoch, workerCount, null, logisticsFee, practitionerTier, rateBatchSpecs)
            TradeType.ARCHITECTURE -> calculateArchitecture(architectureConfig, rates, startDateEpoch, workerCount, null, logisticsFee, practitionerTier, rateBatchSpecs)
            TradeType.SITE_ENGINEERING -> calculateSiteEngineering(siteEngineeringConfig, rates, startDateEpoch, workerCount, null, logisticsFee, practitionerTier, rateBatchSpecs)
            TradeType.SURVEY_GEOTECH -> calculateSurveyGeotech(surveyGeotechConfig, rates, startDateEpoch, workerCount, null, logisticsFee, practitionerTier, rateBatchSpecs)
        }

        val checklist = fullDraft.lineItems
            .filter { it.category == LineItemCategory.MATERIAL || it.category == LineItemCategory.DAMAGES_PLUS }
            .map {
                val stagePrefix = if (it.stageName.isNotBlank()) "Stage ${it.stageOrder} (${it.stageName}) — " else ""
                "$stagePrefix${fmt(it.quantity)} ${it.unit} — ${it.name}"
            }

        val stageOneName = fullDraft.stages.firstOrNull()?.stageName ?: "Mobilization"
        val items = mutableListOf<LineItemDraft>()

        if (includeMinorConsumables) {
            items.add(buildMinorSiteConsumablesItem(tradeType, stageOrder = 1, stageName = stageOneName))
        }

        val rawLaborItems = fullDraft.lineItems.filter { it.category == LineItemCategory.LABOR }
        val adjustedLaborItems = applyCustomLaborOverride(rawLaborItems, customLaborFee)
        items.addAll(adjustedLaborItems)
        val totalLabor = adjustedLaborItems.sumOf { it.totalPrice }

        return CalculatedQuoteDraft(
            tradeType = tradeType,
            executionMode = QuoteExecutionMode.LABOR_ONLY,
            workCategory = QuoteWorkCategory.CONSTRUCTION,
            scopeSummary = "LABOR-ONLY WORKMANSHIP (Client Supplies All Materials) • ${fullDraft.scopeSummary}",
            dimensionSummary = fullDraft.dimensionSummary,
            lineItems = items,
            stages = fullDraft.stages,
            workerCount = workerCount,
            laborFee = totalLabor,
            logisticsFee = logisticsFee,
            blockDamageSummary = if (tradeType == TradeType.BLOCKWORK) fullDraft.blockDamageSummary else null,
            clientSuppliedChecklist = checklist
        )
    }

    private fun buildMinorSiteConsumablesItem(
        tradeType: TradeType,
        stageOrder: Int,
        stageName: String
    ): LineItemDraft {
        val (name, spec, price) = when (tradeType) {
            TradeType.ALUMINUM -> Triple("Minor Site Consumables (Wall Plugs, Rivets & Silicone)", "Provided by artisan alongside client aluminum/glass", 12500.0)
            TradeType.WELDING -> Triple("Minor Site Consumables (Fastener Bolts, Primer & Masking)", "Provided by welder alongside client steel", 14500.0)
            TradeType.BLOCKWORK -> Triple("Minor Site Consumables (Mason Line, Plumb & Binding Ties)", "Site setting-out & tie consumables", 9500.0)
            TradeType.IRON_BENDING -> Triple("Minor Site Consumables (Chalk, Bending Keys & Tie Hooks)", "Site marking & bar-tying sundries", 9000.0)
            TradeType.ROOFING_WOOD -> Triple("Minor Site Consumables (Cap Washers, Silicone & Chalk Line)", "Fastener accessories during erection & shuttering", 11000.0)
            TradeType.EXCAVATION_CONCRETE -> Triple("Minor Site Consumables (Timber Pegs, Nylon Line & Shovel Wear)", "Trench datum & concrete pour sundry consumables", 12000.0)
            TradeType.PLASTERING -> Triple("Minor Site Consumables (Sponge Floats, Mason Line & Nail Ties)", "Wall plumb & smooth finishing consumables", 8500.0)
            TradeType.PAINTING -> Triple("Minor Site Consumables (Masking Tape, Drop Sheets & Abrasive Pads)", "Masking & surface prep sundries", 8500.0)
            TradeType.CABINETRY_JOINERY -> Triple("Minor Site Consumables (Wood Glue, Dowels, Wall Plugs & Screws)", "Carcass joining & wall anchoring consumables", 11000.0)
            TradeType.GLASS_CUBICLES -> Triple("Minor Site Consumables (Anchor Bolts, Clear Silicone & Shims)", "Waterproof sealing & stainless anchor sundries", 12500.0)
            TradeType.ELECTRICAL -> Triple("Minor Site Consumables (Insulation Tape, Cable Ties, Screws & Draw Wire)", "Termination & fixing sundry consumables", 12000.0)
            TradeType.PLUMBING -> Triple("Minor Site Consumables (PTFE Thread Tape, Tangit Gum & Clips)", "Joint sealing sundries", 11500.0)
            TradeType.BOREHOLE_WATER -> Triple("Minor Site Consumables (Joint Solvent, Cable Splice Tape & Thread Seal)", "Submersible riser & PVC joint sundries", 16000.0)
            TradeType.SOLAR -> Triple("Minor Site Consumables (MC4 Connectors, Cable Ties, Rawl Bolts & Ferrule)", "Roof waterproof & DC termination sundries", 16000.0)
            TradeType.TILING -> Triple("Minor Site Consumables (Tile Spacers, Diamond Blade Wear & Sponge)", "Alignment spacers & cutting disc consumables", 10500.0)
            TradeType.POP -> Triple("Minor Site Consumables (Cast Mold Oil, Sandpaper & Water-Level Hose)", "Casting bench & smoothing consumables", 9500.0)
            TradeType.INTERLOCK -> Triple("Minor Site Consumables (Mason Stringline, Pegs & Diamond Blade Wear)", "Alignment & paver edge-cut consumables", 10500.0)
            TradeType.LANDSCAPING -> Triple("Minor Site Consumables (Garden Twine, Stakes & PVC Joint Glue)", "Bed layout & sprinkler pipe sundries", 9000.0)
            TradeType.HVAC_AC -> Triple("Minor Site Consumables (Flare Tape, Rawl Bolts, Insulation Tape & Soap Leak Test)", "Piping & mounting sundries", 9500.0)
            TradeType.SECURITY_CCTV -> Triple("Minor Site Consumables (BNC/DC Plugs, Rawl Plugs, Cable Clips & Heat-Shrink)", "Termination & fixing sundries", 10000.0)
            TradeType.SMART_ACCESS -> Triple("Minor Site Consumables (Rawl Bolts, Cable Ferrule & Heat-Shrink)", "Gate & smart lock wiring sundries", 10500.0)
            TradeType.SCAFFOLD_RENTAL -> Triple("Minor Site Consumables (Base Jack Wedges, Tie Wire & Safety Tags)", "Scaffold locking pin & brace consumables", 8000.0)
            TradeType.ARCHITECTURE -> Triple("Minor Office Consumables (A3 Check Plots, Binding Spirals & Folder Sleeves)", "Draft review check-prints alongside client plotting budget", 8500.0)
            TradeType.SITE_ENGINEERING -> Triple("Minor Site Consumables (Vernier/Tape Checks, Cube Mould Oil & Log Forms)", "QA inspection checklists & concrete cube tag sundries", 9500.0)
            TradeType.SURVEY_GEOTECH -> Triple("Minor Field Consumables (Red Flagging Tape, Timber Pegs & Spray Paint)", "Boundary station marking & CPT grid pegging sundries", 9000.0)
        }
        return LineItemDraft(
            category = LineItemCategory.MATERIAL,
            name = name,
            specification = spec,
            quantity = 1.0,
            unit = "lot",
            unitPrice = price,
            stageOrder = stageOrder,
            stageName = stageName
        )
    }

    // -------------------------------------------------------------------------
    // 9. MAINTENANCE & REPAIRS SECTION — EVERY VERTICAL (STAGE-BY-STAGE)
    // -------------------------------------------------------------------------

    fun calculateMaintenance(
        tradeType: TradeType,
        config: MaintenanceConfig,
        startDateEpoch: Long,
        workerCount: Int = 2,
        customLaborFee: Double? = null,
        logisticsFee: Double = 15000.0,
        practitionerTier: PractitionerTier = PractitionerTier.MASTER_FOREMAN,
        supplyMode: QuoteExecutionMode = QuoteExecutionMode.MAINTENANCE,
        includeMinorConsumables: Boolean = false
    ): CalculatedQuoteDraft {
        val allTradeTasks = MaintenanceCatalog.tasksForTrade(tradeType)
        val selectedIds = config.selectedTaskIds.ifEmpty { MaintenanceCatalog.defaultSelectedIds(tradeType) }
        val activeTasks = allTradeTasks.filter { it.id in selectedIds }.ifEmpty { allTradeTasks.take(2) }
        val points = config.unitsOrPointsCount.coerceAtLeast(1)

        val stages = buildStages(
            startDateEpoch = startDateEpoch,
            specs = listOf(
                Triple("Site Fault Inspection & Root-Cause Isolation", 1, 30),
                Triple("Component Repair / Replacement & Servicing", 1, 50),
                Triple("Load/Leak Testing & Maintenance Sign-Off", 1, 20)
            )
        )
        val s1 = stages[0]
        val s2 = stages[1]
        val s3 = stages[2]

        val rawItems = mutableListOf<LineItemDraft>()
        val totalBaseLaborPerPoint = activeTasks.sumOf { it.defaultLaborPerPointNgn } * config.urgency.laborMultiplier

        // Stage 1: Diagnostics & Root-Cause Isolation
        val isMaterialsOnlyMode = supplyMode == QuoteExecutionMode.MATERIALS_ONLY
        val isClientSuppliedMode = supplyMode == QuoteExecutionMode.LABOR_ONLY
        if (isClientSuppliedMode && includeMinorConsumables) {
            rawItems.add(buildMinorSiteConsumablesItem(tradeType, stageOrder = s1.stageOrder, stageName = s1.stageName))
        }
        if (!isMaterialsOnlyMode) {
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.LABOR,
                    name = "Workmanship: Site Fault Diagnostics & Root-Cause Isolation",
                    specification = "${config.urgency.label} • Inspection across ${activeTasks.size} fault area(s)" +
                        tierSpec(
                            practitionerTier,
                            " • Check faulty point directly w/ client",
                            " • Trace root cause & isolate bad branch cleanly",
                            " • Instrumented root-cause isolation & safety lockout"
                        ),
                    quantity = points.toDouble(),
                    unit = "visits/pts",
                    unitPrice = round(totalBaseLaborPerPoint * 0.25),
                    stageOrder = s1.stageOrder,
                    stageName = s1.stageName
                )
            )
        }

        // Stage 2: Component Repair / Replacement & Servicing
        val includePartsInBill = !isClientSuppliedMode && (isMaterialsOnlyMode || config.includeReplacementParts)
        if (includePartsInBill) {
            activeTasks.forEach { task ->
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.MATERIAL,
                        name = "Spares / Repair Kit: ${task.title}",
                        specification = task.description,
                        quantity = points.toDouble(),
                        unit = task.unitLabel,
                        unitPrice = task.defaultPartsPriceNgn,
                        stageOrder = s2.stageOrder,
                        stageName = s2.stageName
                    )
                )
            }
        }
        if (!isMaterialsOnlyMode) {
            activeTasks.forEach { task ->
                rawItems.add(
                    LineItemDraft(
                        category = LineItemCategory.LABOR,
                        name = "Servicing & Repair Labor: ${task.title}",
                        specification = "${config.urgency.label} • ${task.description}",
                        quantity = points.toDouble(),
                        unit = task.unitLabel,
                        unitPrice = round(task.defaultLaborPerPointNgn * config.urgency.laborMultiplier * 0.55),
                        stageOrder = s2.stageOrder,
                        stageName = s2.stageName
                    )
                )
            }

            // Stage 3: Load/Leak Testing & Maintenance Sign-Off
            rawItems.add(
                LineItemDraft(
                    category = LineItemCategory.LABOR,
                    name = "Workmanship: Post-Repair Performance, Load/Leak Test & Sign-Off",
                    specification = "Operational safety check & warranty handover" +
                        tierSpec(
                            practitionerTier,
                            " • Test fixed points working before leaving",
                            " • Verify seal tightness, balance & safe load",
                            " • Post-repair compliance verification & QC sign-off"
                        ),
                    quantity = points.toDouble(),
                    unit = "checks",
                    unitPrice = round(totalBaseLaborPerPoint * 0.20),
                    stageOrder = s3.stageOrder,
                    stageName = s3.stageName
                )
            )
        }

        val checklist = if (!includePartsInBill) {
            activeTasks.map { task ->
                "Stage ${s2.stageOrder} (${s2.stageName}) — ${points} ${task.unitLabel} — Replacement Spares / Kit: ${task.title}"
            }
        } else emptyList()

        val finalItems = if (isMaterialsOnlyMode) rawItems else applyCustomLaborOverride(rawItems, customLaborFee)
        val totalLabor = if (isMaterialsOnlyMode) 0.0 else finalItems.filter { it.category == LineItemCategory.LABOR }.sumOf { it.totalPrice }

        val partsStatus = when {
            isMaterialsOnlyMode -> "Materials Only (Replacement Spares & Parts — No Labor Fee)"
            isClientSuppliedMode -> "Labor-Only Servicing (Client Supplies Replacement Parts)"
            includePartsInBill -> "Materials + Labor (Incl. Replacement Spares)"
            else -> "Diagnostics & Servicing Labor Only"
        }
        val faultNote = config.faultDescription.trim().takeIf { it.isNotBlank() }?.let { " • Fault: $it" }.orEmpty()

        return CalculatedQuoteDraft(
            tradeType = tradeType,
            executionMode = supplyMode,
            workCategory = QuoteWorkCategory.MAINTENANCE,
            scopeSummary = "MAINTENANCE & REPAIRS (${config.urgency.label}) • $partsStatus",
            dimensionSummary = "${activeTasks.size} Service Scope(s) × $points Unit(s)/Point(s)$faultNote",
            lineItems = finalItems,
            stages = stages,
            workerCount = if (isMaterialsOnlyMode) 0 else workerCount,
            laborFee = totalLabor,
            logisticsFee = logisticsFee,
            clientSuppliedChecklist = checklist
        )
    }

    // -------------------------------------------------------------------------
    // HELPERS
    // -------------------------------------------------------------------------

    fun applyCustomLaborOverride(
        items: List<LineItemDraft>,
        customLaborFee: Double?
    ): List<LineItemDraft> {
        if (customLaborFee == null) return items
        val laborItems = items.filter { it.category == LineItemCategory.LABOR }
        if (laborItems.isEmpty()) return items
        val rawSum = laborItems.sumOf { it.totalPrice }.coerceAtLeast(1.0)
        val factor = customLaborFee.coerceAtLeast(0.0) / rawSum
        return items.map { item ->
            if (item.category == LineItemCategory.LABOR) {
                item.copy(unitPrice = round(item.unitPrice * factor))
            } else {
                item
            }
        }
    }

    /**
     * Converts any calculated FULL_SUPPLY_AND_WORK draft into a MATERIALS_ONLY supply quotation
     * by removing workmanship/labor line items, zeroing laborFee, and keeping all materials,
     * consumables, buffers, and logistics intact.
     */
    fun convertToMaterialsOnly(draft: CalculatedQuoteDraft): CalculatedQuoteDraft {
        val materialItems = draft.lineItems.filter { it.category != LineItemCategory.LABOR }
        val activeStageOrders = materialItems.map { it.stageOrder }.toSet()
        val remainingStages = draft.stages.filter { it.stageOrder in activeStageOrders }
            .ifEmpty { draft.stages }
        val normalizedScope = if (draft.scopeSummary.contains("MATERIALS ONLY", ignoreCase = true)) {
            draft.scopeSummary
        } else {
            "MATERIALS ONLY • ${draft.scopeSummary}"
        }
        return draft.copy(
            executionMode = QuoteExecutionMode.MATERIALS_ONLY,
            scopeSummary = normalizedScope,
            lineItems = materialItems,
            stages = remainingStages,
            workerCount = 0,
            laborFee = 0.0,
            clientSuppliedChecklist = emptyList()
        )
    }

    internal fun <P : Enum<P>> applyPhaseFilter(
        startDateEpoch: Long,
        rawStages: List<StageEstimateDraft>,
        stagePhases: List<P>,
        rawItems: List<LineItemDraft>,
        selectedPhases: Set<P>,
        customLaborFee: Double?
    ): Pair<List<StageEstimateDraft>, List<LineItemDraft>> {
        if (selectedPhases.isEmpty()) {
            return rawStages to applyCustomLaborOverride(rawItems, customLaborFee)
        }
        val indexedSelected = rawStages.mapIndexedNotNull { idx, stage ->
            val phase = stagePhases.getOrNull(idx) ?: return@mapIndexedNotNull null
            if (phase in selectedPhases) stage else null
        }.ifEmpty { rawStages }

        val totalWeight = indexedSelected.sumOf { it.milestonePercent.coerceAtLeast(1) }.coerceAtLeast(1)
        var cumulativeDays = 0
        var runningPct = 0
        val oldToNew = LinkedHashMap<Int, StageEstimateDraft>()
        val normalizedStages = indexedSelected.mapIndexed { idx, oldStage ->
            cumulativeDays += oldStage.durationDays.coerceAtLeast(1)
            val pct = if (idx == indexedSelected.lastIndex) {
                (100 - runningPct).coerceAtLeast(1)
            } else {
                val p = ((oldStage.milestonePercent.coerceAtLeast(1).toDouble() / totalWeight) * 100.0)
                    .roundToInt()
                    .coerceAtLeast(1)
                runningPct += p
                p
            }
            val newStage = oldStage.copy(
                stageOrder = idx + 1,
                milestonePercent = pct,
                estimatedCompletionEpoch = startDateEpoch + TimeUnit.DAYS.toMillis(cumulativeDays.toLong())
            )
            oldToNew[oldStage.stageOrder] = newStage
            newStage
        }
        val filteredItems = rawItems.mapNotNull { item ->
            val mapped = oldToNew[item.stageOrder] ?: return@mapNotNull null
            item.copy(stageOrder = mapped.stageOrder, stageName = mapped.stageName)
        }
        return normalizedStages to applyCustomLaborOverride(filteredItems, customLaborFee)
    }

    internal fun <P : Enum<P>> phaseSuffix(
        selectedPhases: Set<P>,
        label: (P) -> String
    ): String {
        if (selectedPhases.isEmpty()) return ""
        return " • Custom Phases: ${selectedPhases.joinToString(" + ", transform = label)}"
    }

    private fun calculateBlockworkCustomPhases(
        config: BlockworkConfig,
        rates: Map<String, Double>,
        startDateEpoch: Long,
        workerCount: Int,
        customLaborFee: Double?,
        logisticsFee: Double,
        practitionerTier: PractitionerTier,
        rateBatchSpecs: Map<String, Pair<Double, Double>> = emptyMap()
    ): CalculatedQuoteDraft {
        val qty = MaterialQuantityEstimator.estimateBlockworkQuantities(config)
        val blockUnitRate = rate(rates, config.blockSize.rateKey)
        val masons = max(1, (workerCount + 1) / 2)
        val totalLayingDays = ceil(qty.netBlocksRequired / (95.0 * masons)).toInt().coerceAtLeast(2)

        val orderedPhases = BlockworkPhase.entries.filter { it in config.customPhases }
        val rawSpecs = orderedPhases.map { phase ->
            when (phase) {
                BlockworkPhase.SETTING_OUT_DIGGING ->
                    Triple("Site Setting Out & Trench Excavation (Diggers)", max(2, totalLayingDays / 5), 12)
                BlockworkPhase.FOOTING_CONCRETE ->
                    Triple("Foundation Footing Concrete Mixing & Casting", max(1, totalLayingDays / 6), 14)
                BlockworkPhase.FOUNDATION_BLOCKWORK ->
                    Triple("Foundation Blockwork & Backfilling", max(2, totalLayingDays / 3), 24)
                BlockworkPhase.COLUMNS_PILLARS ->
                    Triple(
                        "Reinforced Concrete Columns / Pillars (${config.pillarCount} pcs × ${fmt(config.pillarHeightMeters)}m)",
                        max(1, ceil(config.pillarCount / 4.0).toInt()),
                        16
                    )
                BlockworkPhase.SUPERSTRUCTURE_BLOCKWORK ->
                    Triple("Superstructure Blockwork Raising (DPC to Lintel)", max(3, totalLayingDays / 2), 26)
                BlockworkPhase.LINTEL_BEAM_CONCRETE ->
                    Triple("Lintel & Roof-Beam Concrete Casting", max(2, totalLayingDays / 3), 14)
                BlockworkPhase.UPPER_COURSES_ABOVE_LINTEL ->
                    Triple(
                        "Block Courses Above Lintel (${config.coursesAboveLintel} courses)",
                        max(1, ceil(qty.upperCoursesBlocks / (95.0 * masons)).toInt()),
                        12
                    )
                BlockworkPhase.PLASTERING ->
                    Triple("12mm Two-Face Wall Rendering / Plastering", max(3, totalLayingDays / 2), 10)
            }
        }

        val totalWeight = rawSpecs.sumOf { it.third }.coerceAtLeast(1)
        var pctRunning = 0
        val normalizedSpecs = rawSpecs.mapIndexed { idx, (name, days, weight) ->
            val pct = if (idx == rawSpecs.lastIndex) {
                (100 - pctRunning).coerceAtLeast(1)
            } else {
                val p = ((weight.toDouble() / totalWeight) * 100.0).roundToInt().coerceAtLeast(1)
                pctRunning += p
                p
            }
            Triple(name, days, pct)
        }
        val stages = buildStages(startDateEpoch, normalizedSpecs)
        val rawItems = mutableListOf<LineItemDraft>()

        orderedPhases.forEachIndexed { idx, phase ->
            val stage = stages[idx]
            when (phase) {
                BlockworkPhase.SETTING_OUT_DIGGING -> {
                    if (config.settingOutIncluded) {
                        rawItems.add(
                            LineItemDraft(
                                category = LineItemCategory.MATERIAL,
                                name = "Setting-Out Timber Pegs, Profile Boards & Mason Lines",
                                specification = "3-4-5 squareness pegging & trench line marking (${fmt(qty.trenchCenterLineMeters)}m run)" +
                                    tierSpec(
                                        practitionerTier,
                                        " • Peg corners squarely w/ nylon line",
                                        " • Profile board datum & 3-4-5 diagonal check",
                                        " • Theodolite/3-4-5 squareness & inverted trench datum"
                                    ),
                                quantity = 1.0,
                                unit = "lot",
                                unitPrice = rate(rates, "setting_out_pegs_lot"),
                                stageOrder = stage.stageOrder,
                                stageName = stage.stageName
                            )
                        )
                    }
                    rawItems.add(
                        flexibleLaborLine(
                            name = "Foundation Trench Diggers Workmanship (Center-Line)",
                            specification = "Center-line run: ${fmt(qty.trenchCenterLineMeters)}m total length (${fmt(qty.trenchWidthMeters)}m wide × ${fmt(qty.foundationDepthMeters)}m deep)",
                            rawUnits = qty.trenchCenterLineMeters,
                            singularUnit = "meter",
                            pluralUnit = "meters",
                            defaultUnitRate = rate(rates, "diggers_trench_m"),
                            rule = LaborRateRule(),
                            rateKey = "diggers_trench_m",
                            rateBatchSpecs = rateBatchSpecs,
                            stageOrder = stage.stageOrder,
                            stageName = stage.stageName
                        )
                    )
                }

                BlockworkPhase.FOOTING_CONCRETE -> {
                    rawItems.addAll(
                        listOf(
                            LineItemDraft(
                                category = LineItemCategory.MATERIAL,
                                name = "Footing Portland Cement (50kg Bags)",
                                specification = "Strip footing concrete (${fmt(qty.trenchWidthMeters)}m × 150mm) • ${config.concreteMixGrade.specNote}",
                                quantity = qty.footingCementBags,
                                unit = "bags",
                                unitPrice = rate(rates, "cement_bag_50kg"),
                                stageOrder = stage.stageOrder,
                                stageName = stage.stageName
                            ),
                            LineItemDraft(
                                category = LineItemCategory.MATERIAL,
                                name = "Footing Sharp River Sand",
                                specification = "Washed sharp sand for foundation concrete base",
                                quantity = qty.footingSandTonnes,
                                unit = "tonnes",
                                unitPrice = rate(rates, "sharp_sand_tonne"),
                                stageOrder = stage.stageOrder,
                                stageName = stage.stageName
                            ),
                            LineItemDraft(
                                category = LineItemCategory.MATERIAL,
                                name = "Footing Crushed Granite (3/4 Inch)",
                                specification = "Strip footing aggregate pour before foundation block laying",
                                quantity = qty.footingGraniteTonnes,
                                unit = "tonnes",
                                unitPrice = rate(rates, "granite_tonne"),
                                stageOrder = stage.stageOrder,
                                stageName = stage.stageName
                            ),
                            flexibleLaborLine(
                                name = "Workmanship: Foundation Footing Concrete Mixing & Casting",
                                specification = "Batching cement, sharp sand & granite, trench leveling & compaction",
                                rawUnits = qty.footingCementBags,
                                singularUnit = "bag mixed",
                                pluralUnit = "bags mixed",
                                defaultUnitRate = rate(rates, "concrete_casting_gang_bag"),
                                rule = config.ancillaryLaborRule,
                                rateKey = "concrete_casting_gang_bag",
                                rateBatchSpecs = rateBatchSpecs,
                                stageOrder = stage.stageOrder,
                                stageName = stage.stageName
                            )
                        )
                    )
                }

                BlockworkPhase.FOUNDATION_BLOCKWORK -> {
                    rawItems.add(
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "${config.blockSize.label} — Foundation Courses",
                            specification = "${fmt(qty.foundationWallAreaSqM)}m² substructure walling (${qty.foundationDepthMeters}m depth)" +
                                tierSpec(
                                    practitionerTier,
                                    " • Buy strong vibrated blocks for ground",
                                    " • Inspect ring & vibration density before offload",
                                    " • NIS 87 compliant (>= 3.45 N/mm² for 9\", >= 2.50 N/mm² for 6\")"
                                ),
                            quantity = qty.foundationBlocks.toDouble(),
                            unit = "blocks",
                            unitPrice = blockUnitRate,
                            stageOrder = stage.stageOrder,
                            stageName = stage.stageName
                        )
                    )
                    if (qty.foundationPlusDamagesBlocks > 0) {
                        rawItems.add(
                            LineItemDraft(
                                category = LineItemCategory.DAMAGES_PLUS,
                                name = "Foundation Block Breakage Buffer (+${fmt(config.plusDamagesPercent)}%)",
                                specification = "Offloading & foundation corner cut buffer",
                                quantity = qty.foundationPlusDamagesBlocks.toDouble(),
                                unit = "blocks",
                                unitPrice = blockUnitRate,
                                stageOrder = stage.stageOrder,
                                stageName = stage.stageName
                            )
                        )
                    }
                    if (qty.foundationMinusDamagesBlocks > 0) {
                        rawItems.add(
                            LineItemDraft(
                                category = LineItemCategory.DAMAGES_MINUS,
                                name = "Foundation Breakage Deduction (-${fmt(config.minusDamagesPercent)}%)",
                                specification = "Expected site breakage salvage allowance",
                                quantity = qty.foundationMinusDamagesBlocks.toDouble(),
                                unit = "blocks",
                                unitPrice = blockUnitRate,
                                stageOrder = stage.stageOrder,
                                stageName = stage.stageName
                            )
                        )
                    }
                    rawItems.addAll(
                        listOf(
                            LineItemDraft(
                                category = LineItemCategory.MATERIAL,
                                name = "Foundation Mortar Cement (50kg Bags)",
                                specification = "${config.mortarMixRatio.label} for foundation block laying",
                                quantity = qty.foundationMortarCementBags,
                                unit = "bags",
                                unitPrice = rate(rates, "cement_bag_50kg"),
                                stageOrder = stage.stageOrder,
                                stageName = stage.stageName
                            ),
                            LineItemDraft(
                                category = LineItemCategory.MATERIAL,
                                name = "Foundation Mortar Sharp Sand",
                                specification = "Bedding & jointing mortar sand",
                                quantity = qty.foundationMortarSandTonnes,
                                unit = "tonnes",
                                unitPrice = rate(rates, "sharp_sand_tonne"),
                                stageOrder = stage.stageOrder,
                                stageName = stage.stageName
                            ),
                            flexibleLaborLine(
                                name = "Workmanship: Foundation Block Laying & Trench Backfilling",
                                specification = "Mason gang foundation courses to DPC level + earth backfill",
                                rawUnits = qty.foundationBlocks.toDouble(),
                                singularUnit = "block",
                                pluralUnit = "blocks",
                                defaultUnitRate = rate(rates, "mason_labor_per_block"),
                                rule = config.laborRateRule,
                                rateKey = "mason_labor_per_block",
                                rateBatchSpecs = rateBatchSpecs,
                                stageOrder = stage.stageOrder,
                                stageName = stage.stageName
                            )
                        )
                    )
                    if (config.includeHardcoreDpmAndOversite) {
                        val floorApproxSqM = ((qty.totalWallRunMeters * 2.2) * 10.0).toInt() / 10.0
                        val dpmRolls = ceil(floorApproxSqM / 120.0).coerceAtLeast(1.0)
                        val oversiteCementBags = ceil(floorApproxSqM / 2.6).coerceAtLeast(8.0)
                        rawItems.addAll(
                            listOf(
                                LineItemDraft(
                                    category = LineItemCategory.MATERIAL,
                                    name = "Damp-Proof Membrane (DPM 1000G Polythene) & Oversite Hardcore",
                                    specification = "Anti-rising damp polythene barrier & hardcore compacting (~${fmt(floorApproxSqM)}m²)",
                                    quantity = dpmRolls,
                                    unit = "rolls",
                                    unitPrice = 38000.0,
                                    stageOrder = stage.stageOrder,
                                    stageName = stage.stageName
                                ),
                                LineItemDraft(
                                    category = LineItemCategory.MATERIAL,
                                    name = "German Floor / Oversite Blinding Concrete Cement (50kg)",
                                    specification = "100mm thick oversite slab concrete over DPM",
                                    quantity = oversiteCementBags,
                                    unit = "bags",
                                    unitPrice = rate(rates, "cement_bag_50kg"),
                                    stageOrder = stage.stageOrder,
                                    stageName = stage.stageName
                                )
                            )
                        )
                    }
                }

                BlockworkPhase.COLUMNS_PILLARS -> {
                    val totalPillarMeters = config.pillarCount.coerceAtLeast(1) * config.pillarHeightMeters.coerceIn(1.5, 6.0)
                    rawItems.addAll(
                        listOf(
                            LineItemDraft(
                                category = LineItemCategory.MATERIAL,
                                name = "RC Column / Pillar Portland Cement (50kg Bags)",
                                specification = "Grade C20 1:2:4 mix for ${config.pillarCount} pillars (${fmt(config.pillarHeightMeters)}m × 225×225mm)" +
                                    tierSpec(
                                        practitionerTier,
                                        " • Strong 1:2:4 granite concrete mix for pillars",
                                        " • Rod/poker vibrate pillars cleanly so no honeycombing",
                                        " • Grade C20 1:2:4 poker-vibrated; 25mm rebar cover, 7d cure"
                                    ),
                                quantity = qty.columnCementBags,
                                unit = "bags",
                                unitPrice = rate(rates, "cement_bag_50kg"),
                                stageOrder = stage.stageOrder,
                                stageName = stage.stageName
                            ),
                            LineItemDraft(
                                category = LineItemCategory.MATERIAL,
                                name = "RC Column / Pillar Sharp River Sand",
                                specification = "Washed structural sand for concrete pillars",
                                quantity = qty.columnSandTonnes,
                                unit = "tonnes",
                                unitPrice = rate(rates, "sharp_sand_tonne"),
                                stageOrder = stage.stageOrder,
                                stageName = stage.stageName
                            ),
                            LineItemDraft(
                                category = LineItemCategory.MATERIAL,
                                name = "RC Column / Pillar Crushed Granite (3/4 Inch)",
                                specification = "Coarse 3/4\" granite aggregate for concrete pillars",
                                quantity = qty.columnGraniteTonnes,
                                unit = "tonnes",
                                unitPrice = rate(rates, "granite_tonne"),
                                stageOrder = stage.stageOrder,
                                stageName = stage.stageName
                            ),
                            LineItemDraft(
                                category = LineItemCategory.MATERIAL,
                                name = "Y12 High-Yield Column Rebar (12m)",
                                specification = "4-bar vertical reinforcement cage per pillar (${config.pillarCount} pillars)",
                                quantity = qty.columnRebarY12Lengths12m,
                                unit = "lengths",
                                unitPrice = rate(rates, "rebar_y12_12m"),
                                stageOrder = stage.stageOrder,
                                stageName = stage.stageName
                            ),
                            LineItemDraft(
                                category = LineItemCategory.MATERIAL,
                                name = "Y8 Column Stirrup Link Rod (12m)",
                                specification = "Closed column links spaced @ 175mm centers",
                                quantity = qty.columnRebarY8Lengths12m,
                                unit = "lengths",
                                unitPrice = rate(rates, "rebar_y8_12m"),
                                stageOrder = stage.stageOrder,
                                stageName = stage.stageName
                            ),
                            LineItemDraft(
                                category = LineItemCategory.MATERIAL,
                                name = "Binding Wire (Columns)",
                                specification = "Stirrup & vertical Y12 tying",
                                quantity = qty.columnBindingWireRolls,
                                unit = "rolls",
                                unitPrice = rate(rates, "binding_wire_roll"),
                                stageOrder = stage.stageOrder,
                                stageName = stage.stageName
                            ),
                            LineItemDraft(
                                category = LineItemCategory.MATERIAL,
                                name = "1×12 Column Boxing Formwork Planks (12ft)",
                                specification = "Plumb column shuttering boards, battens & props",
                                quantity = qty.columnFormworkPlanksCount,
                                unit = "lengths",
                                unitPrice = rate(rates, "lintel_formwork_12ft"),
                                stageOrder = stage.stageOrder,
                                stageName = stage.stageName
                            ),
                            flexibleLaborLine(
                                name = "Workmanship: Column Rebar Basket & Formwork Boxing",
                                specification = "Iron-bender Y12/Y8 pillar cages + plumb column boarding",
                                rawUnits = totalPillarMeters,
                                singularUnit = "meter",
                                pluralUnit = "meters",
                                defaultUnitRate = rate(rates, "iron_bender_labor_m"),
                                rule = LaborRateRule(),
                                rateKey = "iron_bender_labor_m",
                                rateBatchSpecs = rateBatchSpecs,
                                stageOrder = stage.stageOrder,
                                stageName = stage.stageName
                            ),
                            flexibleLaborLine(
                                name = "Workmanship: RC Column / Pillar Concrete Mixing & Pouring",
                                specification = "Mixing, lifting, rodding/poker vibration & column pouring",
                                rawUnits = qty.columnCementBags,
                                singularUnit = "bag mixed",
                                pluralUnit = "bags mixed",
                                defaultUnitRate = rate(rates, "concrete_casting_gang_bag"),
                                rule = config.ancillaryLaborRule,
                                rateKey = "concrete_casting_gang_bag",
                                rateBatchSpecs = rateBatchSpecs,
                                stageOrder = stage.stageOrder,
                                stageName = stage.stageName
                            )
                        )
                    )
                }

                BlockworkPhase.SUPERSTRUCTURE_BLOCKWORK -> {
                    rawItems.add(
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "${config.blockSize.label} — Superstructure Raising",
                            specification = "${fmt(qty.netSuperstructureAreaSqM)}m² net walls (after ${fmt(config.openingsDeductionSqM)}m² doors/windows)" +
                                tierSpec(
                                    practitionerTier,
                                    " • Keep mason line tight & plumb per course",
                                    " • Pre-wet blocks & hold clean half-bond joints",
                                    " • Plumb <= 3mm/m; NIS 87 strength & 7-day curing"
                                ),
                            quantity = qty.superstructureBlocks.toDouble(),
                            unit = "blocks",
                            unitPrice = blockUnitRate,
                            stageOrder = stage.stageOrder,
                            stageName = stage.stageName
                        )
                    )
                    if (qty.superstructurePlusDamagesBlocks > 0) {
                        rawItems.add(
                            LineItemDraft(
                                category = LineItemCategory.DAMAGES_PLUS,
                                name = "Superstructure Block Breakage Buffer (+${fmt(config.plusDamagesPercent)}%)",
                                specification = "Scaffolding & lintel-to-eaves cutting buffer",
                                quantity = qty.superstructurePlusDamagesBlocks.toDouble(),
                                unit = "blocks",
                                unitPrice = blockUnitRate,
                                stageOrder = stage.stageOrder,
                                stageName = stage.stageName
                            )
                        )
                    }
                    if (qty.superstructureMinusDamagesBlocks > 0) {
                        rawItems.add(
                            LineItemDraft(
                                category = LineItemCategory.DAMAGES_MINUS,
                                name = "Superstructure Breakage Deduction (-${fmt(config.minusDamagesPercent)}%)",
                                specification = "Expected handling breakage salvage adjustment",
                                quantity = qty.superstructureMinusDamagesBlocks.toDouble(),
                                unit = "blocks",
                                unitPrice = blockUnitRate,
                                stageOrder = stage.stageOrder,
                                stageName = stage.stageName
                            )
                        )
                    }
                    rawItems.addAll(
                        listOf(
                            LineItemDraft(
                                category = LineItemCategory.MATERIAL,
                                name = "Superstructure Mortar Cement (50kg Bags)",
                                specification = "${config.mortarMixRatio.label} for wall raising",
                                quantity = qty.superstructureMortarCementBags,
                                unit = "bags",
                                unitPrice = rate(rates, "cement_bag_50kg"),
                                stageOrder = stage.stageOrder,
                                stageName = stage.stageName
                            ),
                            LineItemDraft(
                                category = LineItemCategory.MATERIAL,
                                name = "Superstructure Mortar Sharp Sand",
                                specification = "Walling mortar aggregate",
                                quantity = qty.superstructureMortarSandTonnes,
                                unit = "tonnes",
                                unitPrice = rate(rates, "sharp_sand_tonne"),
                                stageOrder = stage.stageOrder,
                                stageName = stage.stageName
                            ),
                            flexibleLaborLine(
                                name = "Workmanship: Superstructure Block Laying (Wall Raising)",
                                specification = "Plumb alignment from DPC through window sill & lintel level",
                                rawUnits = qty.superstructureBlocks.toDouble(),
                                singularUnit = "block",
                                pluralUnit = "blocks",
                                defaultUnitRate = rate(rates, "mason_labor_per_block"),
                                rule = config.laborRateRule,
                                rateKey = "mason_labor_per_block",
                                rateBatchSpecs = rateBatchSpecs,
                                stageOrder = stage.stageOrder,
                                stageName = stage.stageName
                            )
                        )
                    )
                }

                BlockworkPhase.LINTEL_BEAM_CONCRETE -> {
                    rawItems.addAll(
                        listOf(
                            LineItemDraft(
                                category = LineItemCategory.MATERIAL,
                                name = "Lintel & Roof-Beam Portland Cement (50kg Bags)",
                                specification = "1:2:4 reinforced lintel & roof tie-beam across ${fmt(qty.totalWallRunMeters)}m wall run" +
                                    tierSpec(
                                        practitionerTier,
                                        " • 1:2:4 granite mix with Y12 bars & Y8 links",
                                        " • >= 150mm lintel wall bearing & strong plank props",
                                        " • Grade C20 1:2:4 poker-vibrated; 25mm cover, 7d cure"
                                    ),
                                quantity = qty.lintelCementBags,
                                unit = "bags",
                                unitPrice = rate(rates, "cement_bag_50kg"),
                                stageOrder = stage.stageOrder,
                                stageName = stage.stageName
                            ),
                            LineItemDraft(
                                category = LineItemCategory.MATERIAL,
                                name = "Lintel & Beam Sharp River Sand",
                                specification = "Structural concrete casting sand",
                                quantity = qty.lintelSandTonnes,
                                unit = "tonnes",
                                unitPrice = rate(rates, "sharp_sand_tonne"),
                                stageOrder = stage.stageOrder,
                                stageName = stage.stageName
                            ),
                            LineItemDraft(
                                category = LineItemCategory.MATERIAL,
                                name = "Lintel & Beam Crushed Granite (3/4 Inch)",
                                specification = "Structural coarse aggregate for lintels & tie-beams",
                                quantity = qty.lintelGraniteTonnes,
                                unit = "tonnes",
                                unitPrice = rate(rates, "granite_tonne"),
                                stageOrder = stage.stageOrder,
                                stageName = stage.stageName
                            ),
                            LineItemDraft(
                                category = LineItemCategory.MATERIAL,
                                name = "Y12 High-Yield Reinforcement Rod (12m)",
                                specification = "4-bar continuous beam & lintel steel",
                                quantity = qty.rebarY12Lengths12m,
                                unit = "lengths",
                                unitPrice = rate(rates, "rebar_y12_12m"),
                                stageOrder = stage.stageOrder,
                                stageName = stage.stageName
                            ),
                            LineItemDraft(
                                category = LineItemCategory.MATERIAL,
                                name = "Y8 Stirrup Link Iron Rod (12m)",
                                specification = "Beam stirrup rings spaced @ 200mm centers",
                                quantity = qty.rebarY8Lengths12m,
                                unit = "lengths",
                                unitPrice = rate(rates, "rebar_y8_12m"),
                                stageOrder = stage.stageOrder,
                                stageName = stage.stageName
                            ),
                            LineItemDraft(
                                category = LineItemCategory.MATERIAL,
                                name = "Binding Wire",
                                specification = "Rebar cage & stirrup tying",
                                quantity = qty.bindingWireRolls,
                                unit = "rolls",
                                unitPrice = rate(rates, "binding_wire_roll"),
                                stageOrder = stage.stageOrder,
                                stageName = stage.stageName
                            ),
                            LineItemDraft(
                                category = LineItemCategory.MATERIAL,
                                name = "1×12 Lintel & Beam Formwork Planks (12ft)",
                                specification = "Carpentry shuttering boards before upper block courses / roof wall-plate",
                                quantity = qty.formworkPlanksCount,
                                unit = "lengths",
                                unitPrice = rate(rates, "lintel_formwork_12ft"),
                                stageOrder = stage.stageOrder,
                                stageName = stage.stageName
                            ),
                            flexibleLaborLine(
                                name = "Workmanship: Iron Bending & Lintel Formwork Shuttering",
                                specification = "Steel cage cutting/tying + carpentry props & formwork boarding",
                                rawUnits = qty.totalWallRunMeters,
                                singularUnit = "meter",
                                pluralUnit = "meters",
                                defaultUnitRate = rate(rates, "iron_bender_labor_m"),
                                rule = LaborRateRule(),
                                rateKey = "iron_bender_labor_m",
                                rateBatchSpecs = rateBatchSpecs,
                                stageOrder = stage.stageOrder,
                                stageName = stage.stageName
                            ),
                            flexibleLaborLine(
                                name = "Workmanship: Lintel & Roof-Beam Concrete Casting",
                                specification = "Concrete mixing, lifting, poker vibration & pouring",
                                rawUnits = qty.lintelCementBags,
                                singularUnit = "bag mixed",
                                pluralUnit = "bags mixed",
                                defaultUnitRate = rate(rates, "concrete_casting_gang_bag"),
                                rule = config.ancillaryLaborRule,
                                rateKey = "concrete_casting_gang_bag",
                                rateBatchSpecs = rateBatchSpecs,
                                stageOrder = stage.stageOrder,
                                stageName = stage.stageName
                            )
                        )
                    )
                }

                BlockworkPhase.UPPER_COURSES_ABOVE_LINTEL -> {
                    rawItems.add(
                        LineItemDraft(
                            category = LineItemCategory.MATERIAL,
                            name = "${config.blockSize.label} — Courses Above Lintel (${config.coursesAboveLintel} courses)",
                            specification = "Top wall courses from lintel soffit/top up to roof wall-plate across ${fmt(qty.totalWallRunMeters)}m" +
                                tierSpec(
                                    practitionerTier,
                                    " • Keep top beam level for carpenter wall plate",
                                    " • Level final course straight & grout top pocket cores",
                                    " • Laser-leveled soffit course; <= 3mm eaves tolerance"
                                ),
                            quantity = qty.upperCoursesBlocks.toDouble(),
                            unit = "blocks",
                            unitPrice = blockUnitRate,
                            stageOrder = stage.stageOrder,
                            stageName = stage.stageName
                        )
                    )
                    if (qty.upperCoursesPlusDamagesBlocks > 0) {
                        rawItems.add(
                            LineItemDraft(
                                category = LineItemCategory.DAMAGES_PLUS,
                                name = "Upper Courses Block Breakage Buffer (+${fmt(config.plusDamagesPercent)}%)",
                                specification = "Scaffold hoisting & gable cut allowance",
                                quantity = qty.upperCoursesPlusDamagesBlocks.toDouble(),
                                unit = "blocks",
                                unitPrice = blockUnitRate,
                                stageOrder = stage.stageOrder,
                                stageName = stage.stageName
                            )
                        )
                    }
                    if (qty.upperCoursesMinusDamagesBlocks > 0) {
                        rawItems.add(
                            LineItemDraft(
                                category = LineItemCategory.DAMAGES_MINUS,
                                name = "Upper Courses Breakage Deduction (-${fmt(config.minusDamagesPercent)}%)",
                                specification = "Expected handling breakage adjustment",
                                quantity = qty.upperCoursesMinusDamagesBlocks.toDouble(),
                                unit = "blocks",
                                unitPrice = blockUnitRate,
                                stageOrder = stage.stageOrder,
                                stageName = stage.stageName
                            )
                        )
                    }
                    rawItems.addAll(
                        listOf(
                            LineItemDraft(
                                category = LineItemCategory.MATERIAL,
                                name = "Upper Courses Mortar Cement (50kg Bags)",
                                specification = "${config.mortarMixRatio.label} for top block courses above lintel",
                                quantity = qty.upperCoursesMortarCementBags,
                                unit = "bags",
                                unitPrice = rate(rates, "cement_bag_50kg"),
                                stageOrder = stage.stageOrder,
                                stageName = stage.stageName
                            ),
                            LineItemDraft(
                                category = LineItemCategory.MATERIAL,
                                name = "Upper Courses Mortar Sharp Sand",
                                specification = "Walling mortar aggregate for courses above lintel",
                                quantity = qty.upperCoursesMortarSandTonnes,
                                unit = "tonnes",
                                unitPrice = rate(rates, "sharp_sand_tonne"),
                                stageOrder = stage.stageOrder,
                                stageName = stage.stageName
                            ),
                            flexibleLaborLine(
                                name = "Workmanship: High-Level Block Laying Above Lintel (${config.coursesAboveLintel} courses)",
                                specification = "Scaffold wall raising above lintel to roof eaves level",
                                rawUnits = qty.upperCoursesBlocks.toDouble(),
                                singularUnit = "block",
                                pluralUnit = "blocks",
                                defaultUnitRate = round(rate(rates, "mason_labor_per_block") * 1.10),
                                rule = config.laborRateRule,
                                rateKey = "mason_labor_per_block",
                                rateBatchSpecs = rateBatchSpecs,
                                stageOrder = stage.stageOrder,
                                stageName = stage.stageName
                            )
                        )
                    )
                }

                BlockworkPhase.PLASTERING -> {
                    rawItems.addAll(
                        listOf(
                            LineItemDraft(
                                category = LineItemCategory.MATERIAL,
                                name = "Plastering Cement (50kg Bags)",
                                specification = "12mm two-face sand-cement rendering (${fmt(qty.plasterAreaSqM)}m²)" +
                                    tierSpec(
                                        practitionerTier,
                                        " • Smooth screened plaster sand mix",
                                        " • Pre-wet walls & set plumb screed dots",
                                        " • 12-15mm 1:5 render; straight-edge <= 3mm flatness"
                                    ),
                                quantity = qty.plasterCementBags50Kg,
                                unit = "bags",
                                unitPrice = rate(rates, "cement_bag_50kg"),
                                stageOrder = stage.stageOrder,
                                stageName = stage.stageName
                            ),
                            LineItemDraft(
                                category = LineItemCategory.MATERIAL,
                                name = "Fine Plastering Sand",
                                specification = "Screened rendering sand",
                                quantity = qty.plasterSandTonnes,
                                unit = "tonnes",
                                unitPrice = rate(rates, "sharp_sand_tonne"),
                                stageOrder = stage.stageOrder,
                                stageName = stage.stageName
                            ),
                            flexibleLaborLine(
                                name = "Workmanship: 12mm Two-Face Wall Plastering & Rendering",
                                specification = "Plumb screed dots, float leveling & smooth sponge finish",
                                rawUnits = qty.plasterAreaSqM,
                                singularUnit = "m²",
                                pluralUnit = "m²",
                                defaultUnitRate = rate(rates, "plaster_labor_sqm"),
                                rule = config.ancillaryLaborRule,
                                rateKey = "plaster_labor_sqm",
                                rateBatchSpecs = rateBatchSpecs,
                                stageOrder = stage.stageOrder,
                                stageName = stage.stageName
                            )
                        )
                    )
                }
            }
        }

        val finalItems = applyCustomLaborOverride(rawItems, customLaborFee)
        val totalLabor = finalItems.filter { it.category == LineItemCategory.LABOR }.sumOf { it.totalPrice }

        val activeFdnBlocks = if (BlockworkPhase.FOUNDATION_BLOCKWORK in config.customPhases) qty.foundationBlocks else 0
        val activeSupBlocks = (if (BlockworkPhase.SUPERSTRUCTURE_BLOCKWORK in config.customPhases) qty.superstructureBlocks else 0) +
            (if (BlockworkPhase.UPPER_COURSES_ABOVE_LINTEL in config.customPhases) qty.upperCoursesBlocks else 0)
        val activeNetBlocks = activeFdnBlocks + activeSupBlocks
        val activeDamageSummary = if (activeNetBlocks > 0) {
            val plusCount = (if (BlockworkPhase.FOUNDATION_BLOCKWORK in config.customPhases) qty.foundationPlusDamagesBlocks else 0) +
                (if (BlockworkPhase.SUPERSTRUCTURE_BLOCKWORK in config.customPhases) qty.superstructurePlusDamagesBlocks else 0) +
                (if (BlockworkPhase.UPPER_COURSES_ABOVE_LINTEL in config.customPhases) qty.upperCoursesPlusDamagesBlocks else 0)
            val minusCount = (if (BlockworkPhase.FOUNDATION_BLOCKWORK in config.customPhases) qty.foundationMinusDamagesBlocks else 0) +
                (if (BlockworkPhase.SUPERSTRUCTURE_BLOCKWORK in config.customPhases) qty.superstructureMinusDamagesBlocks else 0) +
                (if (BlockworkPhase.UPPER_COURSES_ABOVE_LINTEL in config.customPhases) qty.upperCoursesMinusDamagesBlocks else 0)
            BlockDamageSummary(
                netBlocksRequired = activeNetBlocks,
                foundationBlocks = activeFdnBlocks,
                superstructureBlocks = activeSupBlocks,
                plusDamagesCount = plusCount,
                minusDamagesCount = minusCount,
                grossRecommendedPurchase = activeNetBlocks + plusCount,
                netUsableAfterDamage = (activeNetBlocks + plusCount - minusCount).coerceAtLeast(0)
            )
        } else {
            null
        }

        val dimSummary = buildString {
            append("Total Center-Line: ${fmt(qty.totalWallRunMeters)}m")
            if (BlockworkPhase.COLUMNS_PILLARS in config.customPhases) {
                append(" • Pillars: ${config.pillarCount}×${fmt(config.pillarHeightMeters)}m")
            }
            if (BlockworkPhase.UPPER_COURSES_ABOVE_LINTEL in config.customPhases) {
                append(" • Above Lintel: ${config.coursesAboveLintel} courses")
            }
            if (BlockworkPhase.SETTING_OUT_DIGGING in config.customPhases || BlockworkPhase.FOUNDATION_BLOCKWORK in config.customPhases) {
                append(" • Trench: ${fmt(qty.trenchWidthMeters)}m × ${fmt(qty.foundationDepthMeters)}m")
            }
        }
        val inferredScopeLabel = when {
            orderedPhases.size == BlockworkPhase.entries.size -> "Full Building Work + Two-Face Plastering"
            orderedPhases.toSet() == setOf(BlockworkPhase.FOUNDATION_BLOCKWORK, BlockworkPhase.SUPERSTRUCTURE_BLOCKWORK) ->
                "Block Laying + Mortar Only"
            orderedPhases.any {
                it == BlockworkPhase.FOOTING_CONCRETE || it == BlockworkPhase.LINTEL_BEAM_CONCRETE || it == BlockworkPhase.COLUMNS_PILLARS
            } && orderedPhases.any {
                it == BlockworkPhase.FOUNDATION_BLOCKWORK || it == BlockworkPhase.SUPERSTRUCTURE_BLOCKWORK
            } -> "Modular Blockwork + Reinforced Concrete"
            else -> "Targeted Phase Work"
        }
        val phaseNote = phaseSuffix(orderedPhases.toSet()) { it.label }

        return CalculatedQuoteDraft(
            tradeType = TradeType.BLOCKWORK,
            executionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            scopeSummary = "$inferredScopeLabel • ${config.blockSize.label}$phaseNote",
            dimensionSummary = dimSummary,
            lineItems = finalItems,
            stages = stages,
            workerCount = workerCount,
            laborFee = totalLabor,
            logisticsFee = logisticsFee,
            blockDamageSummary = activeDamageSummary
        )
    }

    fun calculateManualDraft(
        tradeType: TradeType,
        executionMode: QuoteExecutionMode,
        workCategory: QuoteWorkCategory,
        manualRows: List<ManualDraftRow>,
        startDateEpoch: Long,
        workerCount: Int,
        logisticsFee: Double,
        stageDurationOverrides: Map<Int, Int> = emptyMap(),
        existingStages: List<StageEstimateDraft> = emptyList()
    ): CalculatedQuoteDraft {
        val defaultStageNames = manualStageNamesFor(tradeType, workCategory)
        val stageNameLookup = mutableMapOf(
            0 to "Optional Site & Engineering Services",
            1 to defaultStageNames.first,
            2 to defaultStageNames.second,
            3 to defaultStageNames.third
        )
        existingStages.forEach { st ->
            if (st.stageOrder > 0 && st.stageName.isNotBlank()) {
                stageNameLookup[st.stageOrder] = st.stageName
            }
        }

        val activeItems = manualRows.mapNotNull { row ->
            val trimmedName = row.name.trim()
            if (trimmedName.isBlank() && row.unitPrice <= 0.0) return@mapNotNull null
            val resolvedName = trimmedName.ifBlank { "Manual ${row.category.label}" }
            val stageOrder = if (row.category == LineItemCategory.SERVICE && row.stageOrder !in 1..3) {
                0
            } else {
                row.stageOrder.coerceIn(0, 3)
            }
            val stageName = row.stageName.trim().ifBlank {
                stageNameLookup[stageOrder] ?: if (stageOrder == 0) "Optional Site & Engineering Services" else "Stage $stageOrder"
            }
            LineItemDraft(
                id = "manual::${row.id}",
                category = row.category,
                name = resolvedName,
                specification = row.specification.trim(),
                quantity = row.quantity.coerceAtLeast(0.0),
                unit = row.unit.trim().ifBlank { "unit" },
                unitPrice = row.unitPrice.coerceAtLeast(0.0),
                stageOrder = stageOrder,
                stageName = stageName,
                sellerUserId = row.sellerUserId,
                sellerName = row.sellerName,
                sellerShopNumber = row.sellerShopNumber,
                sellerProductUid = row.sellerProductUid,
                isPriceNegotiable = row.isPriceNegotiable,
                sellerRating = row.sellerRating
            )
        }

        val referencedPositiveStages = activeItems
            .map { it.stageOrder }
            .filter { it in 1..3 }
            .ifEmpty {
                if (existingStages.isNotEmpty()) existingStages.map { it.stageOrder } else listOf(1)
            }
            .distinct()
            .sorted()

        val stageSpecs = referencedPositiveStages.mapIndexed { idx, order ->
            val existing = existingStages.find { it.stageOrder == order }
            val days = stageDurationOverrides[order] ?: existing?.durationDays ?: 2
            val title = existing?.stageName?.takeIf { it.isNotBlank() }
                ?: stageNameLookup[order]
                ?: "Stage $order"
            val baseShare = 100 / referencedPositiveStages.size
            val remainder = 100 % referencedPositiveStages.size
            val pct = existing?.milestonePercent ?: (baseShare + if (idx == referencedPositiveStages.lastIndex) remainder else 0)
            Triple(order, title, days.coerceIn(1, 365) to pct)
        }

        var cumulativeDays = 0
        val builtStages = stageSpecs.map { (order, title, daysAndPct) ->
            val (days, pct) = daysAndPct
            cumulativeDays += days
            StageEstimateDraft(
                stageOrder = order,
                stageName = title,
                durationDays = days,
                milestonePercent = pct,
                estimatedCompletionEpoch = startDateEpoch + TimeUnit.DAYS.toMillis(cumulativeDays.toLong())
            )
        }

        val laborTotal = activeItems.filter { it.category == LineItemCategory.LABOR }.sumOf { it.totalPrice }
        val laborCount = activeItems.count { it.category == LineItemCategory.LABOR }
        val matCount = activeItems.count { it.category == LineItemCategory.MATERIAL }
        val svcCount = activeItems.count { it.category == LineItemCategory.SERVICE }
        val adjCount = activeItems.count { it.category == LineItemCategory.DAMAGES_PLUS || it.category == LineItemCategory.DAMAGES_MINUS }

        val dimParts = buildList {
            if (laborCount > 0) add("$laborCount workmanship")
            if (matCount > 0) add("$matCount materials")
            if (svcCount > 0) add("$svcCount services")
            if (adjCount > 0) add("$adjCount adjustments")
        }.joinToString(" • ").ifBlank { "Manual entry draft" }

        return CalculatedQuoteDraft(
            tradeType = tradeType,
            executionMode = executionMode,
            workCategory = workCategory,
            draftingMode = QuoteDraftingMode.MANUAL,
            scopeSummary = "Manual Entry • ${tradeType.shortTitle} (${executionMode.shortLabel} • ${workCategory.shortLabel})",
            dimensionSummary = dimParts,
            lineItems = activeItems,
            stages = builtStages,
            workerCount = workerCount.coerceAtLeast(1),
            laborFee = laborTotal,
            logisticsFee = logisticsFee.coerceAtLeast(0.0)
        )
    }

    internal fun buildStages(
        startDateEpoch: Long,
        specs: List<Triple<String, Int, Int>>
    ): List<StageEstimateDraft> {
        var cumulativeDays = 0
        return specs.mapIndexed { index, (name, days, pct) ->
            cumulativeDays += days.coerceAtLeast(1)
            val completionEpoch = startDateEpoch + TimeUnit.DAYS.toMillis(cumulativeDays.toLong())
            StageEstimateDraft(
                stageOrder = index + 1,
                stageName = name,
                durationDays = days.coerceAtLeast(1),
                milestonePercent = pct,
                estimatedCompletionEpoch = completionEpoch
            )
        }
    }

    internal fun tierSpec(
        tier: PractitionerTier,
        artisanCue: String,
        foremanCue: String,
        engineerSpec: String
    ): String = when (tier) {
        PractitionerTier.EXPRESS_ARTISAN -> artisanCue
        PractitionerTier.MASTER_FOREMAN -> foremanCue
        PractitionerTier.ENGINEER_QS_PRO -> engineerSpec
    }

    internal fun fmt(v: Double): String {
        return if (v % 1.0 == 0.0) v.toInt().toString() else String.format(Locale.US, "%.2f", v)
    }
}

