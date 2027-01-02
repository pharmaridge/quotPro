// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.calculator.MaterialQuantityEstimator
import com.example.domain.model.*
import com.example.ui.components.DimensionFieldWithUnit
import com.example.util.Formatters

internal data class QuantityMetricItem(
    val label: String,
    val value: String
)

private data class NigerianTierFieldGuide(
    val badge: String,
    val buyingFocus: String,
    val checkpoints: List<String>
)

@Composable
internal fun NigerianTierFieldGuideCard(
    tradeType: TradeType,
    @Suppress("UNUSED_PARAMETER") practitionerTier: PractitionerTier
) {
    val guide = remember(tradeType) {
        tierGuideFor(tradeType, PractitionerTier.MASTER_FOREMAN)
    }
    var expanded by remember(tradeType) { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.28f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Verified,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${tradeType.shortTitle} Quick Tip",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(
                    onClick = { expanded = !expanded },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("tier_guide_toggle_${tradeType.name.lowercase()}")
                ) {
                    Text(
                        text = if (expanded) "Hide Steps" else "Quick Steps",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Hide quick steps" else "Show quick steps",
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Text(
                text = guide.buyingFocus,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                    guide.checkpoints.forEachIndexed { idx, line ->
                        Text(
                            text = "${idx + 1}. $line",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

private fun tierGuideFor(
    trade: TradeType,
    tier: PractitionerTier
): NigerianTierFieldGuide = when (trade) {
    TradeType.ALUMINUM -> when (tier) {
        PractitionerTier.EXPRESS_ARTISAN -> NigerianTierFieldGuide(
            badge = "Artisan Aluminum Yard Rule",
            buyingFocus = "Buy full 21ft (6.4m) Tower/Nigalex lengths, matching EPDM rubber, silicone & 5mm/6mm panes.",
            checkpoints = listOf(
                "Stage 1: Count 21ft outer & sliding track bars; inspect finish before leaving shop.",
                "Stage 2: Cut panes with clearance and check friction stays/rollers operate smoothly.",
                "Stage 3: Anchor frame plumb to masonry and seal perimeter with neutral silicone."
            )
        )
        PractitionerTier.MASTER_FOREMAN -> NigerianTierFieldGuide(
            badge = "Foreman Aluminum QA",
            buyingFocus = "Check Tower/Nigalex gauge markings with hand sample, test 304 stainless casement arms & weatherseal fit.",
            checkpoints = listOf(
                "Stage 1 (Procurement): Confirm 1.2mm/1.5mm real wall thickness & color-matched aluminum cleats.",
                "Stage 2 (Shop Fab): Square miter corners within ±1mm & pre-drill weep drainage slots.",
                "Stage 3 (Site Fix): Shim plumb, silicone water-barrier around sills, and verify latch tension."
            )
        )
        PractitionerTier.ENGINEER_QS_PRO -> NigerianTierFieldGuide(
            badge = "QS / Engineer Facade Spec",
            buyingFocus = "Micrometer-verify >=1.2–1.5mm extruded alloy wall (reject 0.8mm under-gauge fakes), tempered/laminated glazing & BS/SON tolerances.",
            checkpoints = listOf(
                "Stage 1 (Submittal): Micrometer sample audit, anodizing/powder-coat micron check & BS EN 12150 glass stamp.",
                "Stage 2 (Shop QA): Hydraulic corner crimping, thermal-break/EPDM gasket compression & drainage routing.",
                "Stage 3 (Handover): Anchor bolt pull-check, perimeter polyurethane/silicone weatherproofing & water hose leakage test."
            )
        )
    }

    TradeType.WELDING -> when (tier) {
        PractitionerTier.EXPRESS_ARTISAN -> NigerianTierFieldGuide(
            badge = "Artisan Metalwork Yard Rule",
            buyingFocus = "Buy full 6m mild-steel lengths (1.5mm gate baseline), E6013 Oerlikon/Afrox rods, cutting discs & Red Oxide.",
            checkpoints = listOf(
                "Stage 1: Count 6m square pipes, 4x8ft steel sheets, bullet hinges & deadlock box.",
                "Stage 2: Weld level with steady amp so pipes don't pierce; chip slag & buff seams.",
                "Stage 3: Apply Red Oxide primer before gloss spray and weld anchor lugs deep into pillars."
            )
        )
        PractitionerTier.MASTER_FOREMAN -> NigerianTierFieldGuide(
            badge = "Foreman Fabrication QA",
            buyingFocus = "Reject light 1.0mm pipes for driveways; keep burglary spacing <=15cm, dress welds with body putty & Red Oxide.",
            checkpoints = listOf(
                "Stage 1 (Yard Pick): Weigh pipes / confirm 1.5mm–2.0mm gauge, E6013 packets & heavy bullet hinges.",
                "Stage 2 (Shop Fab): Tack square across diagonals, full seam welds, wire-brush slag & smooth putty joints.",
                "Stage 3 (Site Erection): Plumb anchor lugs in cement-granite pockets, clearance-check sweep & final two-coat spray."
            )
        )
        PractitionerTier.ENGINEER_QS_PRO -> NigerianTierFieldGuide(
            badge = "QS / Engineer Steel Spec",
            buyingFocus = "Vernier-verify RHS/SHS steel wall thickness (1.5–2.0mm), AWS A5.1 E6013 SMAW seams, zinc/red oxide barrier & diagonal bracing.",
            checkpoints = listOf(
                "Stage 1 (Mill Cert): Vernier gauge test on mild steel sections, MS plate flatness & hinge load rating.",
                "Stage 2 (AWS/Fabrication): Penetration seam welding, slag descaling, epoxy/polyester joint dressing & primer DFT.",
                "Stage 3 (Commissioning): Gate leaf plumb/hinge grease test, deadbolt alignment & baseplate grout cure verification."
            )
        )
    }

    TradeType.BLOCKWORK -> when (tier) {
        PractitionerTier.EXPRESS_ARTISAN -> NigerianTierFieldGuide(
            badge = "Mason & Digger Site Rule",
            buyingFocus = "Diggers measure total wall meters; buy vibrated 9\"/6\" blocks with +extra breakage buffer & sharp river sand.",
            checkpoints = listOf(
                "Stage 1 (Diggers): Peg out profile boards & pay diggers strictly per centerline meter.",
                "Stage 2 (Footing): Pour 1:3:6 blinding concrete flat along trench bottom before setting blocks.",
                "Stage 3–5 (Walls & Lintel): Keep 9\" corners plumb, fill cores at columns, and prop lintel planks 7+ days."
            )
        )
        PractitionerTier.MASTER_FOREMAN -> NigerianTierFieldGuide(
            badge = "Site Foreman Masonry Control",
            buyingFocus = "Check block ring & crisp corners on offloading; lock 1:6 cement ratio, 3/4\" washed granite & Y12 starter bars.",
            checkpoints = listOf(
                "Stage 1–2 (Setting Out & Trench): Square 3-4-5 corners, level trench depth, pour clean concrete footing.",
                "Stage 3 (Substructure): Lay damp-proof course/oversite hardcore + DPM nylon cleanly before damp rises.",
                "Stage 4–6 (Superstructure & Plaster): Stagger vertical joints half-bond, Y12/Y8 stirrup ties @ 200mm & 7-day curing."
            )
        )
        PractitionerTier.ENGINEER_QS_PRO -> NigerianTierFieldGuide(
            badge = "COREN / QS Structural Spec",
            buyingFocus = "NIS 87 vibrated sandcrete >= 2.5–3.45 N/mm², Grade C15 (1:3:6) blinding & Grade C20 (1:2:4) reinforced columns/lintels.",
            checkpoints = listOf(
                "Stage 1–2 (Subgrade): Theodolite/3-4-5 setting out, firm bearing stratum check & 1:3:6 trench blinding.",
                "Stage 3 (Substructure): NIS 87 block density check, 1000G polythene DPM, BRC/compacted hardcore oversite slab.",
                "Stage 4–6 (RC Elements): Y12/Y8 bar bending schedule inspection, concrete cube/slump checks & >= 7-day wet curing."
            )
        )
    }

    TradeType.IRON_BENDING -> when (tier) {
        PractitionerTier.EXPRESS_ARTISAN -> NigerianTierFieldGuide(
            badge = "Iron Bender Yard & Cage Rule",
            buyingFocus = "Count full 12m (40ft) Y10/Y12/Y16/Y20 main bars, Y8 stirrup links & full 25kg binding wire coils before cutting.",
            checkpoints = listOf(
                "Stage 1 (Cut & Stirrups): Bend Y8/Y10 rectangular rings tight to column/lintel size with 135° hooks.",
                "Stage 2 (Cage Tie): Bind Y12/Y16 main bars firmly with doubled binding wire and 25–50mm cement biscuit spacers.",
                "Stage 3 (Site Placement): Lower cages into carpenter formwork / footings cleanly before concrete pour starts."
            )
        )
        PractitionerTier.MASTER_FOREMAN -> NigerianTierFieldGuide(
            badge = "Foreman Rebar & Stirrup QA",
            buyingFocus = "Verify real TMT bar ribbing & nominal diameter; lock >=40D lap splices and keep Y8 stirrup spacing tight near supports.",
            checkpoints = listOf(
                "Stage 1 (Yard Audit): Separate Y12/Y16 high-tensile main steel from Y8 link coils; optimize 12m bar cut schedules.",
                "Stage 2 (Fabrication): Enforce 135° seismic hooks on Y8 stirrups, biscuit cover blocks & chair supports for top slab steel.",
                "Stage 3 (Pour Sign-Off): Check column starter alignment, clear cover inside formwork boxing & tie top/bottom slab mats."
            )
        )
        PractitionerTier.ENGINEER_QS_PRO -> NigerianTierFieldGuide(
            badge = "COREN / BS 4449 Rebar Spec",
            buyingFocus = "BS 4449 Grade B500B ribbed TMT steel (Y10–Y20), D²/162 kg/m mass audit, >=40D tension laps & concrete cover spacers.",
            checkpoints = listOf(
                "Stage 1 (BBS & Mill QA): Verify nominal rod diameter/mass (D²/162 kg/m), bend-rebend ductility & BS 8666 cut optimization.",
                "Stage 2 (Cage Assembly): 135° closed links @ specified c/c, stagger column starter laps >=40D & slab chairs @ 1.0m grid.",
                "Stage 3 (Pre-Pour Check): 25–50mm mortar spacer biscuits clear of wood formwork, wire tails bent inward & cleanliness check."
            )
        )
    }

    TradeType.ROOFING_WOOD -> when (tier) {
        PractitionerTier.EXPRESS_ARTISAN -> NigerianTierFieldGuide(
            badge = "Carpenter, Roof & Formwork Rule",
            buyingFocus = "Pick dry Opepe/Iroko (avoid wet whitewood), Solignum for roofs, or 1×12 planks / 18mm marine boards + bamboo props for concrete boxing.",
            checkpoints = listOf(
                "Stage 1 (Timber / Boards): Count 12ft/16ft roof wood OR 1×12/marine boards, 2×4 walers & bamboo props.",
                "Stage 2 (Erection / Boxing): Set roof trusses <=1200mm c/c OR plumb & brace concrete formwork tight around rebar cages.",
                "Stage 3–4 (Sheets / Pour Prep): Silicone ridge caps & check EPDM screws OR brush mould release oil & check wedges."
            )
        )
        PractitionerTier.MASTER_FOREMAN -> NigerianTierFieldGuide(
            badge = "Foreman Truss, Gauge & Shuttering QC",
            buyingFocus = "Inspect 0.55mm/0.70mm sheet stamp for roofs; for concrete formwork keep bamboo props <=900mm c/c and seal board joints.",
            checkpoints = listOf(
                "Stage 1 (Sawmill Pick): Straight seasoned hardwood, Solignum dip, OR flat 18mm marine boards & straight 2×4 walers.",
                "Stage 2 (Framing / Shuttering): Anchor hurricane straps into RC roof beam OR clamp column/beam boxes plumb against kickers.",
                "Stage 3–4 (Sign-Off): Micrometer sheet check OR level decking boards, wedge props & oil faces prior to concrete pour."
            )
        )
        PractitionerTier.ENGINEER_QS_PRO -> NigerianTierFieldGuide(
            badge = "QS / Engineer Timber & Formwork Spec",
            buyingFocus = "Digital-caliper verify 0.55–0.70mm sheet coil gauge; BS 5975 formwork bracing (2×4 walers, <=900mm props) for wet concrete load.",
            checkpoints = listOf(
                "Stage 1 (Material QA): BS 5268 hardwood grading OR 18mm film-faced marine plywood / 1×12 shuttering reuse audit.",
                "Stage 2 (Structural Carpentry): Gusseted kingpost joints & hurricane straps OR plumb verticality <=3mm & leak-tight joint taping.",
                "Stage 3–4 (Pre-Close / Pour QA): Laser purlin/ridge line OR prop wedge check, mould oil & 7–14 day soffit striking control."
            )
        )
    }

    TradeType.ELECTRICAL -> when (tier) {
        PractitionerTier.EXPRESS_ARTISAN -> NigerianTierFieldGuide(
            badge = "Electrician Market & Conduit Rule",
            buyingFocus = "Buy genuine Nigerian pure-copper coils (Coleman/Cutix/Nigerchin): 1.5mm lighting, 2.5mm sockets, 4.0mm AC/heater.",
            checkpoints = listOf(
                "Stage 1 (Piping): Bury heavy 20mm/25mm PVC pipes & metal/PVC knockout boxes cleanly before plastering.",
                "Stage 2 (Wiring): Fish 1.5mm/2.5mm/4.0mm pure-copper cables with clean color codes (no mixed joins inside pipes).",
                "Stage 3 (Earthing & Finish): Sink copper earth rod in salt/charcoal pit, wire DB breakers & test every socket."
            )
        )
        PractitionerTier.MASTER_FOREMAN -> NigerianTierFieldGuide(
            badge = "Electrical Foreman Wiring QC",
            buyingFocus = "Never allow 1.5mm on 13A sockets or 2.5mm on ACs/heaters; enforce 30mA RCCB shock breaker & essential inverter split DB.",
            checkpoints = listOf(
                "Stage 1 (First Fix): Heavy-gauge PVC conduit sweeps (no tight bends) & recessed DB enclosures sealed flush.",
                "Stage 2 (Cable Pull): Verify original Coleman/Cutix coil seals; balance red/yellow/blue phases cleanly at DB.",
                "Stage 3 (Test & Second Fix): Polarity check, RCCB trip button test, copper earth pit & changeover interlock."
            )
        )
        PractitionerTier.ENGINEER_QS_PRO -> NigerianTierFieldGuide(
            badge = "NEMSA / COREN Electrical Spec",
            buyingFocus = "SONCAP pure-copper BS/IEC 60227 conductors, 30mA RCCB + surge arrestor protection, copper earth pit < 5 Ohm & Megger test >= 1 MOhm.",
            checkpoints = listOf(
                "Stage 1 (Conduit & Containment): Heavy-wall IEC 61386 PVC conduit layout, draw-box spacing & bonding continuity.",
                "Stage 2 (Termination): SONCAP/NEMSA conductor sizing (1.5/2.5/4.0/6.0mm²), ferrule crimping & phase load balancing.",
                "Stage 3 (Commissioning): 500V DC Megger insulation test (>= 1 MOhm), earth loop impedance (< 2–5 Ohm) & RCCB < 30ms trip."
            )
        )
    }

    TradeType.PLUMBING -> when (tier) {
        PractitionerTier.EXPRESS_ARTISAN -> NigerianTierFieldGuide(
            badge = "Plumber Pipe & Pressure Rule",
            buyingFocus = "Use original PN20 PPR hot-fusion pipes (no cheap brittle pipes inside walls) + Tiger/heavy PVC soil & waste lines.",
            checkpoints = listOf(
                "Stage 1 (Rough-In): Chase walls, fuse PPR joints square without overheating, and slope waste pipes nicely to septic.",
                "Stage 2 (Pressure Check): Pump water into chased PPR lines & watch for drops BEFORE plasterer closes walls.",
                "Stage 3 (Fittings & Tank): Mount Geepee tank on flat stand/slab, connect pump check-valve & seal WCs leak-free."
            )
        )
        PractitionerTier.MASTER_FOREMAN -> NigerianTierFieldGuide(
            badge = "Plumbing Foreman Pressure QA",
            buyingFocus = "Separate hot & cold PN20 PPR manifolds, install ball isolation valves per bathroom, and test before tiler arrives.",
            checkpoints = listOf(
                "Stage 1 (Drainage Gradient): 110mm soil stack venting, rodding eyes at bends & inspection chambers before backfill.",
                "Stage 2 (Hydro Test): 6-bar 24-hour hand-pump test on all concealed PPR runs with pressure gauge sign-off.",
                "Stage 3 (Tank & Fixtures): 1HP pump non-return valve, tank float shut-off & silicone-sealed mixers/WCs."
            )
        )
        PractitionerTier.ENGINEER_QS_PRO -> NigerianTierFieldGuide(
            badge = "MEP Engineer Hydraulic Spec",
            buyingFocus = "PN20 PPR polyfusion supply, uPVC BS 4514/5255 drainage @ 1:40–1:60 fall, mandatory 6-bar 24hr hydrostatic test & structural tank stand.",
            checkpoints = listOf(
                "Stage 1 (Sub-Slab & Stacks): Bench-slope inspection chambers, vent stack termination & sleeve protection through slabs.",
                "Stage 2 (Pressure Sign-Off): 6-bar (90 PSI) 24-hour hydrostatic test certificate prior to screed/plaster concealment.",
                "Stage 3 (Storage & Commissioning): Anchor-bolted galvanized stanchion/slab, pump pressure switch calibration & flow/trap seal test."
            )
        )
    }

    TradeType.SOLAR -> when (tier) {
        PractitionerTier.EXPRESS_ARTISAN -> NigerianTierFieldGuide(
            badge = "Solar Installer Site Rule",
            buyingFocus = "Match battery bank to inverter voltage (24V = 2 batteries, 48V = 4 or Lithium), and NEVER skip DC breakers & earthing.",
            checkpoints = listOf(
                "Stage 1 (Roof Array): Bolt aluminum rails into rafters/trusses with silicone roof seal; face panels South (~15° tilt).",
                "Stage 2 (Cabling & Safety): Pull 4mm/6mm solar DC cable through conduit to DC SPD/breaker box & earth rod.",
                "Stage 3 (Inverter & Test): Torque battery lugs tightly, check DC polarity twice before powering MPPT, and test full load."
            )
        )
        PractitionerTier.MASTER_FOREMAN -> NigerianTierFieldGuide(
            badge = "Solar Foreman Commissioning QA",
            buyingFocus = "Keep tubular DoD <=50% or Lithium LiFePO4 DoD @ 80% with BMS cable; protect MPPT with DC/AC SPD arrestors.",
            checkpoints = listOf(
                "Stage 1 (Structure): Wind-rated roof rails, MC4 factory crimps (no twisted bare tape) & lightning arrestor earth path.",
                "Stage 2 (Battery & Busbar): Heavy 25mm²–50mm² copper lugs, steel rack ventilation & balanced series/parallel strings.",
                "Stage 3 (Commissioning): MPPT Voc window check, CAN/RS485 BMS handshake, change-over sync & night autonomy walk-test."
            )
        )
        PractitionerTier.ENGINEER_QS_PRO -> NigerianTierFieldGuide(
            badge = "Solar / Hybrid PV Engineer Spec",
            buyingFocus = "Size PV array for 4.5–5.0 PSH & 0.8 inverter PF; strict MPPT Voc cold-temp margin, 80% DoD LiFePO4 BMS link & <2 Ohm SPD earth.",
            checkpoints = listOf(
                "Stage 1 (Array Engineering): Tilt/azimuth shading audit, string Voc/Isc vs MPPT tolerance & corrosion-proof L-foot sealing.",
                "Stage 2 (DC/AC Protection): Type-2 DC & AC SPDs, dual-pole DC MCBs, copper busbar lugs & insulated battery rack.",
                "Stage 3 (IEC Commissioning): Open-circuit Voc/load-drop log, BMS SOC/cutoff calibration & islanding changeover safety check."
            )
        )
    }

    TradeType.TILING -> when (tier) {
        PractitionerTier.EXPRESS_ARTISAN -> NigerianTierFieldGuide(
            badge = "Tiler Floor & Glue Rule",
            buyingFocus = "Round up full cartons (60x60 = 1.44m²/box). Use tile gum (Cemfix/Sika) on 60x60 & 80x80 porcelain — never bare cement!",
            checkpoints = listOf(
                "Stage 1 (Screed): Brush floor clean, slope bathroom floors toward the floor drain, and screed flat before laying.",
                "Stage 2 (Laying): Back-butter large tiles, use plastic spacers/leveling clips, and tap rubber mallet to remove air gaps.",
                "Stage 3 (Grouting): Clean joints after 24 hours, press white/colored grout tight & wipe surface haze cleanly."
            )
        )
        PractitionerTier.MASTER_FOREMAN -> NigerianTierFieldGuide(
            badge = "Tiling Foreman Acoustic & Level QA",
            buyingFocus = "Waterproof wet-zone showers with brush-on tanking before adhesive, match batch dye-lot codes & knock-test every tile.",
            checkpoints = listOf(
                "Stage 1 (Substrate): Screed flatness <= 3mm under 2m straightedge, verified 1:80 shower drain slope & 2-coat tanking.",
                "Stage 2 (Adhesive Bed): Polymer-modified porcelain gum (not raw cement), 10mm notched trowel & 2–3mm spacer clips.",
                "Stage 3 (Handover): Knuckle/coin tap acoustic test for 0% hollow voids, clean mitered trims & sealed silicone wet edges."
            )
        )
        PractitionerTier.ENGINEER_QS_PRO -> NigerianTierFieldGuide(
            badge = "Finishing Engineer Ceramic Spec",
            buyingFocus = "BS 5385 / EN 12004 C2TE polymer adhesive for <=0.5% vitrified porcelain, two-coat polymer tanking in wet zones & dye-lot/caliber match.",
            checkpoints = listOf(
                "Stage 1 (Prep & Tanking): Screed moisture check, laser 1:80 bathroom fall & brush-on elastomeric membrane cure test.",
                "Stage 2 (Installation QA): EN 12004 adhesive full back-buttering (>=80–95% coverage), caliber matching & lippage leveling.",
                "Stage 3 (Sign-Off): Non-hollow acoustic percussion inspection, movement-joint perimeter gaps & stain-resistant grouting."
            )
        )
    }

    TradeType.POP -> when (tier) {
        PractitionerTier.EXPRESS_ARTISAN -> NigerianTierFieldGuide(
            badge = "P.O.P. Artisan Casting Rule",
            buyingFocus = "Check roof for ANY leak first! Use dry lump-free 40kg POP bags + combed sisal filasse fiber; mix small pans so it doesn't set fast.",
            checkpoints = listOf(
                "Stage 1 (Level & Framing): Snap chalk/water-hose ceiling level around every room & hang dense binding wires.",
                "Stage 2 (Casting/Boarding): Cast strong POP slabs with soaked filasse (or screw gypsum boards flush on metal channels).",
                "Stage 3 (Dressing & Lights): Join seams smooth, cut recessed spotlight holes neatly & sand cleanly for painter's primer."
            )
        )
        PractitionerTier.MASTER_FOREMAN -> NigerianTierFieldGuide(
            badge = "Ceiling Foreman Sag-Free QA",
            buyingFocus = "Confirm roof water test before casting; keep wire hangers <=600mm spacing and lock cove LED troughs straight.",
            checkpoints = listOf(
                "Stage 1 (Datum & Drops): Laser datum line around perimeter walls; concrete/noggin hanger anchors @ <=600mm grid.",
                "Stage 2 (Slabs / Channels): Full filasse reinforcement (or galvanized main-channel & furring stud grid for gypsum).",
                "Stage 3 (Finish & MEP): Joint-tape skimming, spotlight & AC grill cutouts framed & bright torch graze-light flatness check."
            )
        )
        PractitionerTier.ENGINEER_QS_PRO -> NigerianTierFieldGuide(
            badge = "Interior Engineer Ceiling Spec",
            buyingFocus = "BS EN 13279 casting plaster + continuous sisal mesh OR 12.5mm moisture-grade gypsum on galvanized channels; laser datum <=2mm/3m.",
            checkpoints = listOf(
                "Stage 1 (Leak & Datum): Verified water-tight roof slab/truss clearance & laser datum +/-2mm perimeter leveling.",
                "Stage 2 (Suspension Load): Galvanized wire/threaded rod hangers @ 600mm c/c, independent light/chandelier noggins.",
                "Stage 3 (Finishing QA): Shadow-gap trim alignment, perforated joint-taping, first-fix spotlight clearance & graze-light inspection."
            )
        )
    }

    TradeType.PAINTING -> when (tier) {
        PractitionerTier.EXPRESS_ARTISAN -> NigerianTierFieldGuide(
            badge = "Painter Screed & Bucket Rule",
            buyingFocus = "Check wall dampness first! Mix clean POP putty + top-bond for satin/silk skimming, sand twice and seal before topcoat.",
            checkpoints = listOf(
                "Stage 1 (Prep & Screed): Scrape loose sand, apply 2 thin coats of POP/acrylic screed putty & sand mirror-smooth.",
                "Stage 2 (Primer Coat): Roll alkali-resistant undercoat sealer so walls don't drink expensive silk/satin buckets.",
                "Stage 3 (Topcoat & Gloss): Cut ceiling corners clean, roll 2 full finish coats & spray/brush doors neatly."
            )
        )
        PractitionerTier.MASTER_FOREMAN -> NigerianTierFieldGuide(
            badge = "Painting Foreman Sheen & Mask QA",
            buyingFocus = "Mask aluminum windows, tiles & switches before rolling; keep exterior walls primed before heavy Texcote finish.",
            checkpoints = listOf(
                "Stage 1 (Moisture & Patch): Treat damp patches w/ anti-fungal sealer & touch-up POP/plaster cracks before full skim.",
                "Stage 2 (Sanding & Prime): Torch-light wall graze check after sanding; confirm uniform white primer base.",
                "Stage 3 (Final Coats): Maintain consistent roller nap & wet edge across rooms; inspect sheen under daylight."
            )
        )
        PractitionerTier.ENGINEER_QS_PRO -> NigerianTierFieldGuide(
            badge = "Finishing Engineer Coating Spec",
            buyingFocus = "Test plaster moisture < 12% before skimming; BS 6150 alkali primer + 2-coat acrylic emulsion/Texcote system & wet-film build.",
            checkpoints = listOf(
                "Stage 1 (Substrate QA): Wall alkalinity/moisture check, acrylic bonding primer & full 2-pass sanded skim putty.",
                "Stage 2 (Primer / Undercoat): Seal coat absorption control, masked junctions & aluminum/tile floor drop-sheet protection.",
                "Stage 3 (Final Inspection): 1.5m daylight & graze-light finish check, zero roller lap marks & clean enamel trim cuts."
            )
        )
    }

    TradeType.INTERLOCK -> when (tier) {
        PractitionerTier.EXPRESS_ARTISAN -> NigerianTierFieldGuide(
            badge = "Interlock & Paving Site Rule",
            buyingFocus = "NEVER lay interlocks on soft clay! Grade drainage slope toward gate/gutter, ram granite hardcore & lay on leveled stone dust.",
            checkpoints = listOf(
                "Stage 1 (Grade & Base): Clear topsoil, compact granite hardcore base & lock precast concrete kerbs along edges.",
                "Stage 2 (Stone Dust & Lay): Screed 50mm sharp stone dust evenly; tap stones tight with rubber mallet along string line.",
                "Stage 3 (Compactor & Wash): Vibrate paved stones with plate compactor, sweep dry fine sand into joints & wash clean."
            )
        )
        PractitionerTier.MASTER_FOREMAN -> NigerianTierFieldGuide(
            badge = "Compound Paving Foreman QA",
            buyingFocus = "Use 80mm heavy SUV stones on driveways; keep min 1:60 drainage fall toward soakaway/channel and haunch kerbs in mortar.",
            checkpoints = listOf(
                "Stage 1 (Subgrade & Fall): Verify gate threshold & soakaway levels with water-tube/laser; compact hardcore subbase.",
                "Stage 2 (Bedding & Pattern): Uniform screeded quarry dust bed (no footmarks before stone placement) & crisp mitered cuts.",
                "Stage 3 (Lock-Up): 1:3 concrete kerb edge haunching, plate compactor pass & polymer/sharp sand joint saturation."
            )
        )
        PractitionerTier.ENGINEER_QS_PRO -> NigerianTierFieldGuide(
            badge = "Civil Paving Engineer BS 7533 Spec",
            buyingFocus = "BS 7533 / NIS vibro-pressed concrete pavers (80mm vehicular / 60mm footway), CBR-compacted crushed stone base & 1:60 fall.",
            checkpoints = listOf(
                "Stage 1 (Subbase & Drainage): CBR-grade hardcore compaction, storm fall >=1.5% & concrete haunched perimeter kerbs.",
                "Stage 2 (Laying Course): 40–50mm screeded granite dust bedding course; uniform 2–4mm joint spacing & diamond edge cuts.",
                "Stage 3 (Compaction & Handover): Mechanical plate compaction w/ protective mat, joint sand refusal & ponding flood test."
            )
        )
    }

    TradeType.HVAC_AC -> when (tier) {
        PractitionerTier.EXPRESS_ARTISAN -> NigerianTierFieldGuide(
            badge = "AC Technician Pipe & Gas Rule",
            buyingFocus = "Use thick pure copper pipe + full black armaflex insulation (both pipes insulated separately) + clean PVC drain slope.",
            checkpoints = listOf(
                "Stage 1 (Piping & Drain): Run insulated copper pipes, 4-core cable & sloped PVC drain cleanly; tape pressure gauge.",
                "Stage 2 (Mount & Flare): Bolt indoor plate level & outdoor brackets solidly; flare brass nuts carefully & wire 20A/32A isolator.",
                "Stage 3 (Vacuum & Cool): Vacuum lines for 15+ mins (never skip!), release gas, check amps & verify chilled airflow + drain flow."
            )
        )
        PractitionerTier.MASTER_FOREMAN -> NigerianTierFieldGuide(
            badge = "HVAC Foreman First-Fix QA",
            buyingFocus = "Pressure-test concealed copper runs with nitrogen/gauge BEFORE mason closes chased walls; add AVS protector for PHCN surges.",
            checkpoints = listOf(
                "Stage 1 (Concealed First-Fix): Thick-wall 0.7mm+ soft copper insulated in separate sleeves + sloped >=1:50 drain trap.",
                "Stage 2 (Outdoor / Isolator): Heavy L-brackets w/ rubber anti-vibration pads, double-pole weatherproof isolator & AVS relay.",
                "Stage 3 (Vacuum & Subcool): 500-micron deep vacuum hold, weigh-in R410A/R32 charge & verify delta-T >=10°C across coil."
            )
        )
        PractitionerTier.ENGINEER_QS_PRO -> NigerianTierFieldGuide(
            badge = "MEP / HVAC Engineer Spec",
            buyingFocus = "ASTM B280 refrigeration-grade copper, nitrogen purge brazing & holding test, deep vacuum <500 microns & BS 7671 isolator spurs.",
            checkpoints = listOf(
                "Stage 1 (First-Fix Concealment): Pressure-hold copper manifolds @ 350–450 PSI before plastering; insulated condensate drain test.",
                "Stage 2 (Second-Fix Installation): Torque-wrench flared couplings, dedicated Type-C MCB + AVS surge protection & condenser clearance.",
                "Stage 3 (Commissioning Log): <500-micron evacuation, compressor running amps vs nameplate, condensate flood test & delta-T log."
            )
        )
    }

    TradeType.SECURITY_CCTV -> when (tier) {
        PractitionerTier.EXPRESS_ARTISAN -> NigerianTierFieldGuide(
            badge = "Security & CCTV Installer Rule",
            buyingFocus = "Always bury outdoor CCTV cables in PVC conduit, fit weatherproof junction boxes on joints & put DVR + fence on mini-UPS.",
            checkpoints = listOf(
                "Stage 1 (Conduit & Poles): Pull copper-clad/pure Cat6 or RG59 cleanly in PVC pipes; bolt electric fence poles straight on wall coping.",
                "Stage 2 (Devices & DVR): Mount cameras with waterproof BNC/RJ45 boxes, tension fence HT wire, connect energizer & 2TB HDD.",
                "Stage 3 (Phone & Test): Test night-vision angles, trip electric fence alarm zone & configure live remote viewing on client phone."
            )
        )
        PractitionerTier.MASTER_FOREMAN -> NigerianTierFieldGuide(
            badge = "Security Foreman Zero-Blindspot QA",
            buyingFocus = "Use pure copper Cat6/RG59 for clean night vision (no flickering), proper lightning diverter + separate copper earth pit for fence.",
            checkpoints = listOf(
                "Stage 1 (Cable & Fence Spec): Conduit armored runs, under-gate heavy duct sleeves & dedicated >=1.5m fence earth spike.",
                "Stage 2 (Equipment Rack): Lockable DVR/NVR steel cabinet w/ fan, stabilized 12V PSU / PoE switch & backup mini-UPS/battery.",
                "Stage 3 (Handover Test): Night IR reflection check, 24hr HDD playback verify, gate photocell safety test & phone QR pairing."
            )
        )
        PractitionerTier.ENGINEER_QS_PRO -> NigerianTierFieldGuide(
            badge = "ELV / Security Systems Engineer Spec",
            buyingFocus = "IEC 60335-2-76 electric fence energizer w/ lightning diverter (<5 Ohm independent earth), pure-copper Cat6/PoE & 30-day HDD retention.",
            checkpoints = listOf(
                "Stage 1 (ELV Containment): Segregated ELV PVC/galvanized conduits, surge protection & IEC-compliant fence warning signs @ <=10m.",
                "Stage 2 (System Architecture): NVR/DVR bitrate vs TB retention math, PoE/PSU load budget, gate motor obstacle-stop photocells.",
                "Stage 3 (Commissioning): Night lux lux/motion zone test, fence loop KV/alarm trip test, UPS autonomy & client admin password handover."
            )
        )
    }

    TradeType.EXCAVATION_CONCRETE -> when (tier) {
        PractitionerTier.EXPRESS_ARTISAN -> NigerianTierFieldGuide(
            badge = "Digging & Concrete Site Rule",
            buyingFocus = "Measure trench centerline cleanly before digging, use washed sharp sand + 3/4\" granite, and keep concrete poker vibrator ready for pour day.",
            checkpoints = listOf(
                "Stage 1 (Clearing & Pegs): Strip topsoil & grass cleanly; set out profile boards with square 3-4-5 diagonal check.",
                "Stage 2 (Trench & Blinding): Dig straight to firm stratum, compact base & cast 1:3:6 blinding before rebar cages enter.",
                "Stage 3 (Slab & Decking): Lay compacted hardcore + thick DPM nylon before oversite cast; vibrate & cure with water for 7 days."
            )
        )
        PractitionerTier.MASTER_FOREMAN -> NigerianTierFieldGuide(
            badge = "Substructure & Casting Foreman QA",
            buyingFocus = "Verify footing trench level & concrete headroom (no mud contamination); match 1:3:6 blinding vs 1:2:4 structural mix with site batching box.",
            checkpoints = listOf(
                "Stage 1 (Datum & Trench): Confirm corner pegs & bottom compaction; pump out seepage before footing pour.",
                "Stage 2 (Batching & Pour): Gauge sharp sand/granite cleanly, mix consistently with drum mixer & vibrate without segregating.",
                "Stage 3 (Curing & Strike): Cover fresh slab & pond with water for 7–14 days; log pour date on site diary."
            )
        )
        PractitionerTier.ENGINEER_QS_PRO -> NigerianTierFieldGuide(
            badge = "Civil Concrete Engineer BS 8110 Spec",
            buyingFocus = "BS EN 206 / BS 8110 Grade C15 (1:3:6) blinding & Grade C20 (1:2:4) structural cast, 150µm DPM sheet & mechanical poker vibration.",
            checkpoints = listOf(
                "Stage 1 (Geotech & Setting Out): Verify bearing stratum uniformity, trench depth tolerance & 3-4-5 diagonal check.",
                "Stage 2 (Concrete QC): Batch w/ calibrated headpan/gauge box, controlled W/C ratio, 100mm slump & full poker consolidation.",
                "Stage 3 (Curing & Cube QA): Continuous wet curing >=7 days, cold-joint keying & compressive cube tracking."
            )
        )
    }

    TradeType.PLASTERING -> when (tier) {
        PractitionerTier.EXPRESS_ARTISAN -> NigerianTierFieldGuide(
            badge = "Mason Rendering Site Rule",
            buyingFocus = "Soak dry sandcrete blocks with water first so walls don't suck water from plaster; sieve smooth plaster sand cleanly.",
            checkpoints = listOf(
                "Stage 1 (Prep & Dots): Hack off mortar bumps, soak walls thoroughly & fix metal corner beads plumb at pillar edges.",
                "Stage 2 (Base Render): Dash 1:5 sand-cement mix cleanly and rule straight vertically & horizontally with long aluminum rod.",
                "Stage 3 (Finish): Sponge-float smooth for painting OR apply uniform 1:4 waterproof coat + Tyrolean spray outside."
            )
        )
        PractitionerTier.MASTER_FOREMAN -> NigerianTierFieldGuide(
            badge = "Plastering Foreman Plumb QA",
            buyingFocus = "Never allow thick plaster (>20mm) in one pass—dub out hollows first, use chicken mesh over wall chases & protect window reveals.",
            checkpoints = listOf(
                "Stage 1 (Prep & Mesh): Clean dust, wire-mesh over electrical/plumbing chases & set plumb gauge dots at <=1.8m centers.",
                "Stage 2 (Scratch & Rule): Apply first dubbing coat where needed, keep 12–15mm true line with aluminum straightedge.",
                "Stage 3 (Curing & Check): Light water spray curing for 3 days to prevent shrinkage crazing; check diagonals under raking light."
            )
        )
        PractitionerTier.ENGINEER_QS_PRO -> NigerianTierFieldGuide(
            badge = "Building Finishes Engineer BS 5492",
            buyingFocus = "BS 5492 / EN 13914 12–15mm 1:5 internal & 1:4 waterproof external render, galvanized beads & alkali-mesh over service chases.",
            checkpoints = listOf(
                "Stage 1 (Substrate & Beads): Dampened blockwork, expanded metal lath across conduit chases & plumb galvanized angle beads.",
                "Stage 2 (Coat Thickness): Screed dots/battens checked <=3mm in 2m straightedge; double-coat where total >15mm.",
                "Stage 3 (Curing & Pull-Off): 72-hour mist curing, zero hollow tapping voids & crack-free handover for POP/painter."
            )
        )
    }

    TradeType.CABINETRY_JOINERY -> when (tier) {
        PractitionerTier.EXPRESS_ARTISAN -> NigerianTierFieldGuide(
            badge = "Cabinet & Joinery Workshop Rule",
            buyingFocus = "Use water-resistant HDF or Marine Ply around sink cabinets, PVC edge-tape every cut edge & fit soft-close hinges.",
            checkpoints = listOf(
                "Stage 1 (Cut & Tape): Cut 4×8 sheets cleanly with zero chipping and hot-press PVC edge band on all exposed edges.",
                "Stage 2 (Hardware Prep): Drill crisp 35mm hinge cups, align concealed drawer runners & pre-assemble carcass boxes.",
                "Stage 3 (Site Fit): Bolt cabinets level to wall studs, fit plinth/quartz top & adjust every door gap evenly."
            )
        )
        PractitionerTier.MASTER_FOREMAN -> NigerianTierFieldGuide(
            badge = "Joinery Foreman Moisture & Fit QA",
            buyingFocus = "Keep sink base carcass strictly Marine Ply or WBP HDF with aluminum foil drip tray; use solid hardwood cleats behind wall cabinets.",
            checkpoints = listOf(
                "Stage 1 (Sheet Inspection): Confirm 18mm full-thickness HDF/Marine core (reject swollen 15mm boards) & matching edge tape.",
                "Stage 2 (Dry Fit & Runners): Verify full-extension soft-close runners & heavy wall brackets cleared of concealed pipes.",
                "Stage 3 (Finish & Alignment): Adjust 3D hinges to uniform 2mm shadow gaps, silicone backsplash joints & test locks."
            )
        )
        PractitionerTier.ENGINEER_QS_PRO -> NigerianTierFieldGuide(
            badge = "Interior Fit-Out Engineer Spec",
            buyingFocus = "EN 312 moisture-resistant P3/P5 18mm HDF/WBP marine carcass, 2mm ABS edge banding, concealed 35mm damped hinges & quartz countertop.",
            checkpoints = listOf(
                "Stage 1 (Site Laser Survey): Measure finished tiled walls/plumb corners & confirm MEP sink/cooker/extractor rough-ins.",
                "Stage 2 (CNC / Shop QA): Sealed moisture edges, cam-lock/pocket-screw carcass rigidity & load-rated wall hanger rails.",
                "Stage 3 (Installation): Laser level plinths, torque countertop seam epoxy, check door reveal tolerances <=1.5mm."
            )
        )
    }

    TradeType.GLASS_CUBICLES -> when (tier) {
        PractitionerTier.EXPRESS_ARTISAN -> NigerianTierFieldGuide(
            badge = "Frameless Glass & Cubicle Rule",
            buyingFocus = "Wait for tiling to finish 100% before measuring! Tempered glass CANNOT be cut after factory heat-treatment.",
            checkpoints = listOf(
                "Stage 1 (Post-Tile Measure): Measure top, middle & bottom plumb widths after wall tiles dry; mark hinge cutouts accurately.",
                "Stage 2 (Glass & SS304): Inspect 10mm/12mm toughened panels for polished edges & confirm genuine 304 stainless hardware.",
                "Stage 3 (Seal & Handover): Fit magnetic/sweep door seals, anti-fungal neutral silicone & test smooth self-closing swing."
            )
        )
        PractitionerTier.MASTER_FOREMAN -> NigerianTierFieldGuide(
            badge = "Architectural Glass Foreman QA",
            buyingFocus = "Never use mild-steel/201 fittings in wet bathrooms—demand SS304 hardware & clear EPDM gaskets between all metal clamps and glass.",
            checkpoints = listOf(
                "Stage 1 (Laser Template): Check wall out-of-plumb & stair rake angles with digital angle gauge before tempering order.",
                "Stage 2 (Fixing & Gaskets): Anchor U-channels/spigots into solid slab/wall (never hollow tile) with nylon sleeves on bolts.",
                "Stage 3 (Water & Load Test): Flood-test shower floor sweep seals & push-test balustrade spigots + stainless handrail."
            )
        )
        PractitionerTier.ENGINEER_QS_PRO -> NigerianTierFieldGuide(
            badge = "Glazing Engineer BS 6206 / BS 6180",
            buyingFocus = "BS EN 12150 Class A tempered / BS 6180 laminated balustrade glazing, AISI 304/316 spigots & chemical anchor bolts >=0.74 kN/m line load.",
            checkpoints = listOf(
                "Stage 1 (Post-Finish Survey): Digital plumb/slope survey + rebar/pipe scan before drilling structural anchor holes.",
                "Stage 2 (Material Certs): Verify BS EN 12150 toughened stamp, 1.52mm PVB interlayer (balustrades) & SS304/316 hardware.",
                "Stage 3 (Handover Test): Uniform clearance gaps (3–4mm), structural silicone cure & static balustrade rigidity verify."
            )
        )
    }

    TradeType.BOREHOLE_WATER -> when (tier) {
        PractitionerTier.EXPRESS_ARTISAN -> NigerianTierFieldGuide(
            badge = "Borehole Drilling & Tank Rule",
            buyingFocus = "Always do geophysical survey before rigging! Use thick blue Tiger/pressure PVC casing, pea gravel pack & flush crystal clear before dropping pump.",
            checkpoints = listOf(
                "Stage 1 (Survey & Drill): Mark VES water point, bore cleanly to aquifer depth, insert slotted screens & pack washed gravel.",
                "Stage 2 (Air-Lift & Pump): Flush with compressor till water clears sand; lower pure-copper submersible pump on nylon safety rope.",
                "Stage 3 (Stand & Filters): Weld strong overhead tank stanchion, mount Geepee tank & wire float switch + FRP treatment vessels."
            )
        )
        PractitionerTier.MASTER_FOREMAN -> NigerianTierFieldGuide(
            badge = "Drilling Foreman Aquifer & Pump QA",
            buyingFocus = "Never skip bentonite/sanitary top seal (prevents septic seepage into borehole!) and install dry-run control box on submersible pump.",
            checkpoints = listOf(
                "Stage 1 (Drilling & Seal): Log lithology samples per 3m, set screen strictly at aquifer zone & grout top 6m against surface pollution.",
                "Stage 2 (Pump & Yield): Air-lift develop 3–4 hours, measure static/pumping water levels & fit check valve + waterproof splice kit.",
                "Stage 3 (Treatment & Stand): Pressure-test galvanized/angle-iron stanchion footings, media vessels (sand/carbon/iron) & UV lamp."
            )
        )
        PractitionerTier.ENGINEER_QS_PRO -> NigerianTierFieldGuide(
            badge = "Hydrogeological & Water Engineer Spec",
            buyingFocus = "VES resistivity survey log, uPVC Class D/E casing, sanitary bentonite seal, pump TDH/yield sizing & WHO-compliant media/UV treatment.",
            checkpoints = listOf(
                "Stage 1 (Geophysics & Bore): VES profile depth target, driller penetration log, gravel pack gradation & annular sanitary grout.",
                "Stage 2 (Hydro-Dev & Pump): Step-drawdown yield test, submersible TDH head curve match, IP68 resin splice & surge/dry-run panel.",
                "Stage 3 (Commissioning): Raw vs treated TDS/pH/iron/coliform lab check, backwash valve sequence & stanchion weld inspection."
            )
        )
    }

    TradeType.LANDSCAPING -> when (tier) {
        PractitionerTier.EXPRESS_ARTISAN -> NigerianTierFieldGuide(
            badge = "Garden & Lawn Site Rule",
            buyingFocus = "Strip builder's cement/rubble waste before laying topsoil! Grade lawn away from building wall & add sharp sand + cow dung/manure.",
            checkpoints = listOf(
                "Stage 1 (Clear & Grade): Remove cement debris 150mm deep, mix rich topsoil + manure and set concrete garden border kerbs.",
                "Stage 2 (Turf & Palms): Lay fresh green Port Harcourt grass plugs tight, roll flat & plant ornamental palms/hedges.",
                "Stage 3 (Lights & Water): Trench waterproof bollard cable in PVC conduit & test sprinkler spray reach over every corner."
            )
        )
        PractitionerTier.MASTER_FOREMAN -> NigerianTierFieldGuide(
            badge = "Horticulture & Outdoor Foreman QA",
            buyingFocus = "Check yard drainage slope before turfing (standing water rots carpet grass), and use IP65/IP67 armored cable runs for bollard lights.",
            checkpoints = listOf(
                "Stage 1 (Soil & Sub-Drain): Perforated drainage sock in clay zones, 100mm amended sandy-loam topsoil & haunched edge kerbs.",
                "Stage 2 (Planting & Turf): Healthy weed-free carpet sodding (or UV artificial turf w/ weed membrane) & staked rootballs for palms.",
                "Stage 3 (MEP & Finish): RCCB-protected outdoor lighting circuit, zone isolation valves on sprinklers & initial deep soak."
            )
        )
        PractitionerTier.ENGINEER_QS_PRO -> NigerianTierFieldGuide(
            badge = "Landscape Architect & Irrigation Spec",
            buyingFocus = "150mm screened sandy-loam + organic compost topsoil, 1:80 positive surface drainage, IP65 ELV/RCCB garden lighting & zoned pop-up irrigation.",
            checkpoints = listOf(
                "Stage 1 (Subgrade & Soil): Subsoil decompaction, geotextile/gravel sub-drainage & pH-balanced topsoil profile compaction.",
                "Stage 2 (Softscape & Turf): Verified turf density/UV backing warranty, root-flare palm planting & moisture retention mulch.",
                "Stage 3 (Irrigation & Lux): Hydraulic sprinkler head overlap uniformity, timer solenoid check & night bollard lux walk."
            )
        )
    }

    TradeType.SMART_ACCESS -> when (tier) {
        PractitionerTier.EXPRESS_ARTISAN -> NigerianTierFieldGuide(
            badge = "Electric Fence & Gate Automation Rule",
            buyingFocus = "Give electric fence its OWN deep copper earth rod (never share with NEPA/house earth!), and cast solid concrete pad for gate motor.",
            checkpoints = listOf(
                "Stage 1 (Poles & Gate Prep): Bolt fence brackets plumb on wall, string 6–8 lines of HT wire tight & weld steel rack straight on gate.",
                "Stage 2 (Motors & Locks): Bolt gate motor above flood level, align magnetic limit stops, mount smart door locks & WiFi switches.",
                "Stage 3 (App & Alarm): Test photocell reverse-on-obstacle safety, siren trigger on fence cut & pair mobile app for client."
            )
        )
        PractitionerTier.MASTER_FOREMAN -> NigerianTierFieldGuide(
            badge = "Smart Security Foreman QA",
            buyingFocus = "Always fit surge/lightning diverter + backup 12V/24V batteries on fence energizer and gate opener—PHCN surges burn boards fast.",
            checkpoints = listOf(
                "Stage 1 (Containment & Earth): Armored PVC conduits under driveway, independent <=5 Ohm fence earth pit & weatherproof gate base.",
                "Stage 2 (Hardware & Wiring): Smooth manual gate roll before motor mount, neutral wire verified at wall boxes for WiFi switches.",
                "Stage 3 (Fail-Safe Test): Gate pinch-stop photocell test, 7kV+ fence voltage check, manual key override & cloud app handover."
            )
        )
        PractitionerTier.ENGINEER_QS_PRO -> NigerianTierFieldGuide(
            badge = "ELV Smart Integration Engineer Spec",
            buyingFocus = "IEC 60335-2-76 compliant energizer (<5 Ohm independent earth + lightning choke), EN 12453 gate safety photocells & Zigbee/WiFi neutral-wired switches.",
            checkpoints = listOf(
                "Stage 1 (RF & Containment): Segregated high-voltage HT fence leads (>=50mm from LV Cat6), WiFi mesh coverage check at smart doors/switches.",
                "Stage 2 (Access & Fail-Safe): Battery autonomy calculation, biometric mortise template precision & surge arrestor bonding.",
                "Stage 3 (Commissioning): Full scene automation, remote gate/lock audit log, obstruction force trip test & admin credential transfer."
            )
        )
    }

    TradeType.SCAFFOLD_RENTAL -> when (tier) {
        PractitionerTier.EXPRESS_ARTISAN -> NigerianTierFieldGuide(
            badge = "Scaffolding & Plant Hire Site Rule",
            buyingFocus = "Inspect every H-frame lock pin & weld before loading lorry! Level base jacks on timber sole plates—never stand steel legs on soft mud.",
            checkpoints = listOf(
                "Stage 1 (Dispatch & Rig): Count frames, braces, base jacks & planks cleanly on waybill; erect plumb with full diagonal cross-braces.",
                "Stage 2 (Plant Check): Test concrete mixer drum belt/diesel engine & poker vibrator shaft/needle before pour day.",
                "Stage 3 (Strike & Return): Wash concrete splashes off mixer/props immediately after pour & tally every pin/plank on return waybill."
            )
        )
        PractitionerTier.MASTER_FOREMAN -> NigerianTierFieldGuide(
            badge = "Site Equipment & Access Foreman QA",
            buyingFocus = "Tie tall H-frame towers (>2 tiers) back to building columns/walls and keep full steel catwalk planks + guardrails on work deck.",
            checkpoints = listOf(
                "Stage 1 (Pre-Erect QA): Check zero bent legs or cracked welds, solid timber sole plates & plumb spirit-level tower checks.",
                "Stage 2 (Hire Monitoring): Daily mixer grease/fuel check, spare poker needle backup on decking pours & acrow prop spacing <=1.2m.",
                "Stage 3 (Off-Hire & Signoff): Controlled top-down dismantling (never throw frames!), joint damage check & client off-hire signoff."
            )
        )
        PractitionerTier.ENGINEER_QS_PRO -> NigerianTierFieldGuide(
            badge = "Temporary Works Engineer BS EN 12811",
            buyingFocus = "BS EN 12811 / TG20 safe scaffold loading (timber sole plates, wall ties @ <=4m, double guardrails + toe-boards) & signed plant inspection logs.",
            checkpoints = listOf(
                "Stage 1 (Design & Delivery): Bearing check on sole plates, rated acrow prop safe working load (kN) spacing & serialized hire manifest.",
                "Stage 2 (Erection & Tagging): Plumb tolerance <=15mm/tier, complete plan/facade bracing, work-deck edge protection & green Scafftag.",
                "Stage 3 (Off-Hire Audit): Post-curing prop striking sequence, mechanical plant hour log & damage-free return reconciliation."
            )
        )
    }

    TradeType.ARCHITECTURE -> when (tier) {
        PractitionerTier.EXPRESS_ARTISAN -> NigerianTierFieldGuide(
            badge = "Building Plan & Working Drawing Rule",
            buyingFocus = "Verify actual beacon-to-beacon plot setbacks before drafting rooms! Confirm clear stair headroom & toilet soil-pipe drops early.",
            checkpoints = listOf(
                "Stage 1 (Concept Brief): Confirm bedroom count, compound parking clearance & front/side building line setbacks cleanly.",
                "Stage 2 (Working Set): Dimension every room grid, door/window schedule & lintel/roof height clearly for site artisans.",
                "Stage 3 (3D & Prints): Deliver clean photorealistic 3D views + bound A3/A1 working prints ready for site execution."
            )
        )
        PractitionerTier.MASTER_FOREMAN -> NigerianTierFieldGuide(
            badge = "Lead Architectural Designer QA",
            buyingFocus = "Cross-check structural column locations against kitchen/wardrobe spans & verify cross-ventilation + rainwater roof fall on working sheets.",
            checkpoints = listOf(
                "Stage 1 (Spatial Zoning): Optimize plot setback compliance, natural daylight & wet-wall plumbing stack alignment.",
                "Stage 2 (Construction Detailing): Coordinate staircase risers (150–175mm), toilet falls, elevations & structural/MEP sheets.",
                "Stage 3 (Approval & Site Visits): Stamp approval blueprint set & inspect setting-out, first-floor slab & roof fascia proportions."
            )
        )
        PractitionerTier.ENGINEER_QS_PRO -> NigerianTierFieldGuide(
            badge = "ARCON Architect & Approval Compliance Spec",
            buyingFocus = "ARCON-sealed architectural working drawings, National Building Code setbacks/fire egress & coordinated Structural + MEP clash checks.",
            checkpoints = listOf(
                "Stage 1 (Pre-Design & Code): Zoning envelope, floor area ratio (FAR), setbacks & geotechnical foundation interface review.",
                "Stage 2 (BIM / CAD Coordination): Dimensioned floor/roof plans, 2+ cross-sections, 4 elevations, door/window & finish schedules.",
                "Stage 3 (Approval & Supervision): Town planning approval prints (5 copies), ARCON seal & milestone architectural QA sign-off."
            )
        )
    }

    TradeType.SITE_ENGINEERING -> when (tier) {
        PractitionerTier.EXPRESS_ARTISAN -> NigerianTierFieldGuide(
            badge = "Site Supervision & Development Control Rule",
            buyingFocus = "Never allow pouring concrete into wet/muddy trenches or without rebar spacer biscuits! Always check diagonal 3-4-5 squareness.",
            checkpoints = listOf(
                "Stage 1 (Setting Out & Trench): Check profile boards, trench width/depth & blinding mix before foundation block laying begins.",
                "Stage 2 (Rebar & Casting): Verify steel bar sizes (Y16/Y12/Y8), acrow prop bracing & poker vibration on every column and slab pour.",
                "Stage 3 (Finishing & Audit): Check wall plumb, plumbing pressure hold & certify contractor stage work before client pays."
            )
        )
        PractitionerTier.MASTER_FOREMAN -> NigerianTierFieldGuide(
            badge = "Resident Site Engineer Supervision QA",
            buyingFocus = "Keep a dated site instruction logbook, take concrete cubes for every structural pour & verify BS 4449 rebar overlaps prior to closing formwork.",
            checkpoints = listOf(
                "Stage 1 (Substructure QA): Audit foundation footing thickness, starter column cages, hardcore compaction & DPM overlap.",
                "Stage 2 (Superstructure & Cubes): Inspect column/beam/slab steel gauges, formwork plumbness, slump cone & 7/28-day cube tests.",
                "Stage 3 (Valuations & Snagging): Issue verified milestone payment certificates, witness MEP tests & compile final snag list."
            )
        )
        PractitionerTier.ENGINEER_QS_PRO -> NigerianTierFieldGuide(
            badge = "COREN Site Engineer & Structural QA/QC Spec",
            buyingFocus = "COREN daily QA inspection sheets, BS 8110 / Eurocode rebar cover & lap audit, 7/28-day cube crushing certificates & interim payment valuations.",
            checkpoints = listOf(
                "Stage 1 (Substructure Sign-Off): Bearing strata confirmation against geotech report, 50mm blinding, footing cage cover & datum benchmark.",
                "Stage 2 (Structural Pre-Pour Permits): Signed pre-pour checklist (Y-bar mill grade, stirrup spacing, prop load spacing) + slump & lab cube batching.",
                "Stage 3 (MEP & Practical Completion): Pressure/Megger witness sign-off, interim contractor valuations & COREN as-built QA dossier."
            )
        )
    }

    TradeType.SURVEY_GEOTECH -> when (tier) {
        PractitionerTier.EXPRESS_ARTISAN -> NigerianTierFieldGuide(
            badge = "Plot Survey & Soil Check Site Rule",
            buyingFocus = "Walk every corner beacon physically with the client and neighbor fence lines before casting! In soft/waterlogged plots, test soil depth first.",
            checkpoints = listOf(
                "Stage 1 (Beacons & Picking): Clear boundary sightlines, shoot corners accurately & plant stamped concrete boundary beacons firmly.",
                "Stage 2 (Soil Sounding): Run CPT/soil test holes across building footprint to find firm bearing strata & groundwater level.",
                "Stage 3 (Plan & Advice): Chart coordinates against ministry acquisition & deliver red-copy survey plan + clear foundation advice."
            )
        )
        PractitionerTier.MASTER_FOREMAN -> NigerianTierFieldGuide(
            badge = "Surveyor & Geotech Investigation QA",
            buyingFocus = "Tie RTK GPS / Total Station traverse to a verified state control point and confirm CPT penetration refusal depth across multiple building corners.",
            checkpoints = listOf(
                "Stage 1 (Boundary & Topo): Pick perimeter corners, spot heights & adjacent road invert levels for flood-safe DPC elevation.",
                "Stage 2 (Subsoil CPT / Boring): Log cone resistance qc / sleeve friction at 0.25m intervals & record seasonal groundwater depth.",
                "Stage 3 (Charting & Report): Supply Ministry red-copy confirmation + stamped safe bearing capacity & footing/raft depth report."
            )
        )
        PractitionerTier.ENGINEER_QS_PRO -> NigerianTierFieldGuide(
            badge = "SURCON Survey & COREN Geotechnical Spec",
            buyingFocus = "SURCON registered red-copy survey plan (WGS84/Minna datum closure) & BS 1377 / BS 5930 CPT soil bearing capacity report for structural design.",
            checkpoints = listOf(
                "Stage 1 (Cadastral & Topo): Closed-traverse RTK/Total Station survey linked to official control beacon + contoured CAD grid.",
                "Stage 2 (Geotechnical Sounding): 2.5-ton Dutch CPT / percussion boreholes to refusal, water-table log & subsoil lab classification.",
                "Stage 3 (Sealed Deliverables): Stamped SURCON red-copy charting dossier & COREN Geotechnical report (allowable kN/m² & foundation type)."
            )
        )
    }
}

@Composable
internal fun LiveQuantitySummaryCard(
    title: String,
    practitionerTier: PractitionerTier,
    metrics: List<QuantityMetricItem>,
    engineeringTip: String,
    artisanTip: String = "Quick count: rounded up for direct market purchase."
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Engineering,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = practitionerTier.shortLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                metrics.forEach { metric ->
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = metric.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = metric.value,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            val tierNote = when (practitionerTier) {
                PractitionerTier.EXPRESS_ARTISAN -> artisanTip
                PractitionerTier.MASTER_FOREMAN -> "Foreman QA: $engineeringTip"
                PractitionerTier.ENGINEER_QS_PRO -> "COREN / QS Spec: $engineeringTip"
            }
            Text(
                text = tierNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun SolarApplianceLoadAssistantCard(
    batteryType: SolarBatteryType,
    panelWattage: SolarPanelWattage,
    onApplyEstimate: (SolarLoadEstimate) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var lightsFans by remember { mutableIntStateOf(6) }
    var tvRouter by remember { mutableIntStateOf(2) }
    var fridgeFreezer by remember { mutableIntStateOf(1) }
    var heavyAcPump by remember { mutableIntStateOf(0) }
    var backupHours by remember { mutableIntStateOf(8) }

    val estimate = remember(
        lightsFans,
        tvRouter,
        fridgeFreezer,
        heavyAcPump,
        backupHours,
        batteryType,
        panelWattage
    ) {
        MaterialQuantityEstimator.estimateSolarLoadFromAppliances(
            lightingAndFansCount = lightsFans,
            tvAndRouterCount = tvRouter,
            fridgeOrFreezerCount = fridgeFreezer,
            pumpingOrInverterAcCount = heavyAcPump,
            backupHours = backupHours,
            batteryType = batteryType,
            panelWattage = panelWattage
        )
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "Home Appliance Load Calculator",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Est. ${estimate.totalRunningWatts}W • ${estimate.suggestedCapacity.label.substringBefore(" (")} • ${estimate.suggestedBatteryCount} bat.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                TextButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("solar_load_toggle")
                ) {
                    Text(if (expanded) "Hide" else "Size Load")
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Collapse load calculator" else "Expand load calculator",
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Tick client's appliances to auto-size inverter kVA (0.8 PF + surge), battery bank & panels:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    CountStepperRow(
                        title = "LED Lights & Ceiling Fans (~65W avg)",
                        subtitle = "Bulbs, standing & ceiling fans",
                        value = lightsFans,
                        minValue = 0,
                        maxValue = 30,
                        onValueChange = { lightsFans = it },
                        testTag = "solar_load_lights"
                    )
                    CountStepperRow(
                        title = "TVs, Decoder & Starlink / Router (~140W)",
                        subtitle = "Smart TV, DSTV & internet modem",
                        value = tvRouter,
                        minValue = 0,
                        maxValue = 10,
                        onValueChange = { tvRouter = it },
                        testTag = "solar_load_tv"
                    )
                    CountStepperRow(
                        title = "Inverter Fridge / Deep Freezer (~220W)",
                        subtitle = "Continuous compressor duty cycle",
                        value = fridgeFreezer,
                        minValue = 0,
                        maxValue = 6,
                        onValueChange = { fridgeFreezer = it },
                        testTag = "solar_load_fridge"
                    )
                    CountStepperRow(
                        title = "1HP Pump / 1.5HP Inverter AC (~1,250W)",
                        subtitle = "High-surge motor or inverter cooling load",
                        value = heavyAcPump,
                        minValue = 0,
                        maxValue = 6,
                        onValueChange = { heavyAcPump = it },
                        testTag = "solar_load_heavy"
                    )
                    CountStepperRow(
                        title = "Night Backup Duration (Hours)",
                        subtitle = "Usable Wh sized for ${if (batteryType == SolarBatteryType.LIFEPO4_5KWH_48V) "80% DoD LiFePO4" else "50% DoD Tubular"}",
                        value = backupHours,
                        minValue = 2,
                        maxValue = 24,
                        onValueChange = { backupHours = it },
                        testTag = "solar_load_hours"
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${estimate.totalRunningWatts}W load • Est. ${estimate.requiredKvaWithSurge} kVA peak",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Suggests ${estimate.suggestedCapacity.label.substringBefore(" (")} • ${estimate.suggestedBatteryCount} battery • ${estimate.suggestedPanelCount} panels (${Formatters.formatQty(estimate.backupEnergyKwhNeeded)} kWh)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(
                            onClick = { onApplyEstimate(estimate) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("solar_apply_load_btn")
                        ) {
                            Text("Apply")
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CountStepperRow(
    title: String,
    subtitle: String,
    value: Int,
    minValue: Int,
    maxValue: Int,
    onValueChange: (Int) -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilledTonalIconButton(
                    onClick = { if (value > minValue) onValueChange(value - 1) },
                    enabled = value > minValue,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("${testTag}_minus")
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "Decrease $title")
                }
                Text(
                    text = value.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
                FilledTonalIconButton(
                    onClick = { if (value < maxValue) onValueChange(value + 1) },
                    enabled = value < maxValue,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("${testTag}_plus")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Increase $title")
                }
            }
        }
    }
}

@Composable
internal fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag(testTag)
        )
    }
}

@Composable
internal fun ApproachHintBanner(text: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

@Composable
internal fun DimensionEntriesHeader(
    title: String,
    onAdd: () -> Unit,
    addTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        FilledTonalButton(
            onClick = onAdd,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag(addTag)
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Add Item")
        }
    }
}

@Composable
internal fun DimensionEntryCard(
    entry: DimensionEntry,
    canDelete: Boolean,
    onUpdate: (DimensionEntry) -> Unit,
    onDelete: () -> Unit,
    tagPrefix: String
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = entry.label,
                    onValueChange = { onUpdate(entry.copy(label = it)) },
                    label = { Text("Room / Item Name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                var qtyFocused by remember { mutableStateOf(false) }
                var qtyText by remember(entry.id) { mutableStateOf(entry.quantity.toString()) }
                LaunchedEffect(entry.quantity, qtyFocused) {
                    if (!qtyFocused) {
                        qtyText = entry.quantity.toString()
                    }
                }
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { raw ->
                        qtyText = raw
                        raw.toIntOrNull()?.let { q ->
                            if (q >= 1) onUpdate(entry.copy(quantity = q))
                        }
                    },
                    label = { Text("Qty") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .width(76.dp)
                        .onFocusChanged { qtyFocused = it.isFocused }
                        .testTag("${tagPrefix}_qty")
                )
                if (canDelete) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Remove dimension entry")
                    }
                }
            }

            DimensionFieldWithUnit(
                label = "Width / Length",
                value = entry.width,
                unit = entry.widthUnit,
                onValueChange = { onUpdate(entry.copy(width = it)) },
                onUnitChange = { onUpdate(entry.copy(widthUnit = it)) },
                testTagPrefix = "${tagPrefix}_w"
            )
            DimensionFieldWithUnit(
                label = "Height",
                value = entry.height,
                unit = entry.heightUnit,
                onValueChange = { onUpdate(entry.copy(height = it)) },
                onUnitChange = { onUpdate(entry.copy(heightUnit = it)) },
                testTagPrefix = "${tagPrefix}_h"
            )
        }
    }
}

@Composable
internal fun <P : Enum<P>> ModularPhaseSelectorCard(
    allPhases: List<P>,
    selectedPhases: Set<P>,
    phaseLabel: (P) -> String,
    phaseHint: (P) -> String,
    onSelectionChange: (Set<P>) -> Unit,
    testTagPrefix: String,
    title: String = "Quote Scope — Select Work Phases",
    autoModeSummary: String? = null,
    headerExtraContent: (@Composable () -> Unit)? = null
) {
    var expanded by remember(testTagPrefix) { mutableStateOf(true) }
    val statusBadge = if (selectedPhases.isEmpty()) {
        "All ${allPhases.size} phases active"
    } else {
        "${selectedPhases.size} of ${allPhases.size} selected"
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selectedPhases.isEmpty()) {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.40f)
        } else {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (selectedPhases.isEmpty()) {
                MaterialTheme.colorScheme.outlineVariant
            } else {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = statusBadge,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (selectedPhases.isEmpty()) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                TextButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("${testTagPrefix}_toggle")
                ) {
                    Text(if (expanded) "Hide" else "Pick Phase")
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Collapse phase selector" else "Expand phase selector",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!autoModeSummary.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = autoModeSummary,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                    if (headerExtraContent != null) {
                        headerExtraContent()
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item(key = "${testTagPrefix}_all") {
                            FilterChip(
                                selected = selectedPhases.isEmpty(),
                                onClick = { onSelectionChange(emptySet()) },
                                label = { Text("All Phases (Standard)") },
                                leadingIcon = if (selectedPhases.isEmpty()) {
                                    {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("${testTagPrefix}_all")
                            )
                        }
                        items(allPhases, key = { it.name }) { phase ->
                            val isSelected = phase in selectedPhases
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    val updated = if (isSelected) {
                                        selectedPhases - phase
                                    } else {
                                        selectedPhases + phase
                                    }
                                    onSelectionChange(updated)
                                },
                                label = { Text(phaseLabel(phase)) },
                                leadingIcon = if (isSelected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("${testTagPrefix}_${phase.name.lowercase()}")
                            )
                        }
                    }
                    val activeHints = if (selectedPhases.isEmpty()) {
                        "Full-scope quote: every phase of this trade is calculated in standard site sequence."
                    } else {
                        allPhases.filter { it in selectedPhases }
                            .joinToString(" • ") { "${phaseLabel(it)}: ${phaseHint(it)}" }
                    }
                    Text(
                        text = activeHints,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
internal fun BlockworkPhasePresetRow(
    selectedPhases: Set<BlockworkPhase>,
    onApplyPreset: (BlockworkPhasePreset) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = "Quick Artisan Callout Presets",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(BlockworkPhasePreset.entries, key = { it.name }) { preset ->
                val isCurrent = selectedPhases == preset.phases
                FilterChip(
                    selected = isCurrent,
                    onClick = { onApplyPreset(preset) },
                    label = { Text(preset.label) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("block_preset_${preset.name.lowercase()}")
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> EnumDropdownField(
    label: String,
    selectedLabel: String,
    options: List<T>,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    testTag: String
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = selectedLabel,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                .fillMaxWidth()
                .testTag(testTag)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(optionLabel(option)) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

internal data class LaborRatePreset(
    val label: String,
    val batchSize: Double,
    val rateNgn: Double
)

@Composable
internal fun WorkmanshipPricingCard(
    title: String = "Workmanship Pay Rule",
    singularUnit: String,
    pluralUnit: String,
    rule: LaborRateRule,
    presets: List<LaborRatePreset>,
    onRuleChange: (LaborRateRule) -> Unit,
    testTagPrefix: String
) {
    var expanded by remember(testTagPrefix) {
        mutableStateOf(rule.billingBasis != LaborBillingBasis.CATALOG_UNIT_DEFAULT)
    }

    val summaryText = when (rule.billingBasis) {
        LaborBillingBasis.CATALOG_UNIT_DEFAULT ->
            "Using Catalog / Market Rate (or Market Rates batch)"
        LaborBillingBasis.CUSTOM_PER_UNIT ->
            "${Formatters.formatNaira(rule.rateNgn)} per $singularUnit"
        LaborBillingBasis.CUSTOM_PER_BATCH ->
            "${Formatters.formatNaira(rule.rateNgn)} for every ${Formatters.formatQty(rule.safeBatchSize)} $pluralUnit"
    }

    val isCustomActive = rule.billingBasis != LaborBillingBasis.CATALOG_UNIT_DEFAULT

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isCustomActive) {
            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.34f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (isCustomActive) {
                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Engineering,
                        contentDescription = null,
                        tint = if (isCustomActive) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = summaryText,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isCustomActive) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                TextButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("${testTagPrefix}_toggle")
                ) {
                    Text(if (expanded) "Hide" else "Set Rate")
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Collapse workmanship rate rule" else "Expand workmanship rate rule",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item(key = "catalog") {
                            FilterChip(
                                selected = rule.billingBasis == LaborBillingBasis.CATALOG_UNIT_DEFAULT,
                                onClick = {
                                    onRuleChange(rule.copy(billingBasis = LaborBillingBasis.CATALOG_UNIT_DEFAULT))
                                },
                                label = { Text("Catalog Rate") },
                                leadingIcon = if (rule.billingBasis == LaborBillingBasis.CATALOG_UNIT_DEFAULT) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("${testTagPrefix}_mode_catalog")
                            )
                        }
                        item(key = "unit") {
                            FilterChip(
                                selected = rule.billingBasis == LaborBillingBasis.CUSTOM_PER_UNIT,
                                onClick = {
                                    val unitDefault = when (rule.billingBasis) {
                                        LaborBillingBasis.CATALOG_UNIT_DEFAULT ->
                                            presets.firstOrNull { it.batchSize <= 1.0 }?.rateNgn ?: rule.rateNgn
                                        LaborBillingBasis.CUSTOM_PER_BATCH ->
                                            kotlin.math.round(rule.equivalentPerUnitNgn)
                                                .takeIf { it > 0.0 }
                                                ?: (presets.firstOrNull { it.batchSize <= 1.0 }?.rateNgn ?: rule.rateNgn)
                                        LaborBillingBasis.CUSTOM_PER_UNIT -> rule.rateNgn
                                    }
                                    onRuleChange(
                                        rule.copy(
                                            billingBasis = LaborBillingBasis.CUSTOM_PER_UNIT,
                                            batchSize = 1.0,
                                            rateNgn = unitDefault
                                        )
                                    )
                                },
                                label = { Text("Per 1 $singularUnit") },
                                leadingIcon = if (rule.billingBasis == LaborBillingBasis.CUSTOM_PER_UNIT) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("${testTagPrefix}_mode_unit")
                            )
                        }
                        item(key = "batch") {
                            FilterChip(
                                selected = rule.billingBasis == LaborBillingBasis.CUSTOM_PER_BATCH,
                                onClick = {
                                    val defaultBatchPreset = presets.firstOrNull { it.batchSize > 1.0 }
                                    val nextRule = when (rule.billingBasis) {
                                        LaborBillingBasis.CATALOG_UNIT_DEFAULT ->
                                            if (defaultBatchPreset != null) {
                                                rule.copy(
                                                    billingBasis = LaborBillingBasis.CUSTOM_PER_BATCH,
                                                    batchSize = defaultBatchPreset.batchSize,
                                                    rateNgn = defaultBatchPreset.rateNgn
                                                )
                                            } else {
                                                rule.copy(billingBasis = LaborBillingBasis.CUSTOM_PER_BATCH)
                                            }
                                        LaborBillingBasis.CUSTOM_PER_UNIT -> {
                                            val targetSize = defaultBatchPreset?.batchSize ?: rule.safeBatchSize
                                            val computedRate = kotlin.math.round(rule.rateNgn * targetSize)
                                                .takeIf { it > 0.0 }
                                                ?: (defaultBatchPreset?.rateNgn ?: rule.rateNgn)
                                            rule.copy(
                                                billingBasis = LaborBillingBasis.CUSTOM_PER_BATCH,
                                                batchSize = targetSize,
                                                rateNgn = computedRate
                                            )
                                        }
                                        LaborBillingBasis.CUSTOM_PER_BATCH -> rule
                                    }
                                    onRuleChange(nextRule)
                                },
                                label = { Text("Every N $pluralUnit") },
                                leadingIcon = if (rule.billingBasis == LaborBillingBasis.CUSTOM_PER_BATCH) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("${testTagPrefix}_mode_batch")
                            )
                        }
                    }

                    if (presets.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Quick Market Pay Agreements",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(presets.size) { idx ->
                                    val preset = presets[idx]
                                    val isMatchingPreset = if (preset.batchSize <= 1.0) {
                                        rule.billingBasis == LaborBillingBasis.CUSTOM_PER_UNIT &&
                                            kotlin.math.abs(rule.rateNgn - preset.rateNgn) < 0.01
                                    } else {
                                        rule.billingBasis == LaborBillingBasis.CUSTOM_PER_BATCH &&
                                            kotlin.math.abs(rule.safeBatchSize - preset.batchSize) < 0.01 &&
                                            kotlin.math.abs(rule.rateNgn - preset.rateNgn) < 0.01
                                    }
                                    FilterChip(
                                        selected = isMatchingPreset,
                                        onClick = {
                                            onRuleChange(
                                                rule.copy(
                                                    billingBasis = if (preset.batchSize <= 1.0) {
                                                        LaborBillingBasis.CUSTOM_PER_UNIT
                                                    } else {
                                                        LaborBillingBasis.CUSTOM_PER_BATCH
                                                    },
                                                    batchSize = preset.batchSize,
                                                    rateNgn = preset.rateNgn
                                                )
                                            )
                                        },
                                        label = { Text(preset.label) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("${testTagPrefix}_preset_$idx")
                                    )
                                }
                            }
                        }
                    }

                    when (rule.billingBasis) {
                        LaborBillingBasis.CATALOG_UNIT_DEFAULT -> {
                            Text(
                                text = "Uses Market Rates price (supports single units or batches set in the Market Rates screen).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LaborBillingBasis.CUSTOM_PER_UNIT -> {
                            var unitRateFocused by remember { mutableStateOf(false) }
                            var unitRateText by remember(testTagPrefix) {
                                mutableStateOf(Formatters.formatQty(rule.rateNgn))
                            }
                            LaunchedEffect(rule.rateNgn, unitRateFocused) {
                                if (!unitRateFocused) {
                                    unitRateText = Formatters.formatQty(rule.rateNgn)
                                }
                            }
                            OutlinedTextField(
                                value = unitRateText,
                                onValueChange = { raw ->
                                    unitRateText = raw
                                    raw.toDoubleOrNull()?.let { v ->
                                        if (v >= 0.0) {
                                            onRuleChange(rule.copy(rateNgn = v, batchSize = 1.0))
                                        }
                                    }
                                },
                                label = { Text("Pay per 1 $singularUnit (₦)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { unitRateFocused = it.isFocused }
                                    .testTag("${testTagPrefix}_unit_rate_input")
                            )
                        }
                        LaborBillingBasis.CUSTOM_PER_BATCH -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                var batchFocused by remember { mutableStateOf(false) }
                                var batchText by remember(testTagPrefix) {
                                    mutableStateOf(Formatters.formatQty(rule.safeBatchSize))
                                }
                                LaunchedEffect(rule.batchSize, batchFocused) {
                                    if (!batchFocused) {
                                        batchText = Formatters.formatQty(rule.safeBatchSize)
                                    }
                                }
                                OutlinedTextField(
                                    value = batchText,
                                    onValueChange = { raw ->
                                        batchText = raw
                                        raw.toDoubleOrNull()?.let { v ->
                                            if (v >= 1.0) {
                                                onRuleChange(rule.copy(batchSize = v))
                                            }
                                        }
                                    },
                                    label = { Text("For Every ($pluralUnit)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(0.9f)
                                        .onFocusChanged { batchFocused = it.isFocused }
                                        .testTag("${testTagPrefix}_batch_input")
                                )

                                var rateFocused by remember { mutableStateOf(false) }
                                var rateText by remember(testTagPrefix) {
                                    mutableStateOf(Formatters.formatQty(rule.rateNgn))
                                }
                                LaunchedEffect(rule.rateNgn, rateFocused) {
                                    if (!rateFocused) {
                                        rateText = Formatters.formatQty(rule.rateNgn)
                                    }
                                }
                                OutlinedTextField(
                                    value = rateText,
                                    onValueChange = { raw ->
                                        rateText = raw
                                        raw.toDoubleOrNull()?.let { v ->
                                            if (v >= 0.0) {
                                                onRuleChange(rule.copy(rateNgn = v))
                                            }
                                        }
                                    },
                                    label = { Text("Pay for Batch (₦)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1.1f)
                                        .onFocusChanged { rateFocused = it.isFocused }
                                        .testTag("${testTagPrefix}_rate_input")
                                )
                            }

                            val eq = rule.equivalentPerUnitNgn
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.40f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Equivalent pay: ${Formatters.formatNaira(eq, includeDecimals = eq % 1.0 != 0.0)} per $singularUnit",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }

                            ToggleSettingRow(
                                title = "Round up partial batch to full pay lot",
                                subtitle = "Charges full batch pay once work starts a new ${Formatters.formatQty(rule.safeBatchSize)}-$singularUnit batch",
                                checked = rule.roundUpToFullBatch,
                                onCheckedChange = { onRuleChange(rule.copy(roundUpToFullBatch = it)) },
                                testTag = "${testTagPrefix}_roundup_switch"
                            )
                        }
                    }
                }
            }
        }
    }
}

