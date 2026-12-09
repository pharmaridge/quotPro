# Module 1 — Quoting & BOQ Calculator ("Front Office")

## 1. Scope & Ownership
- **Domain Models**:
  - `app/src/main/java/com/example/domain/model/TradeModels.kt`
  - `app/src/main/java/com/example/domain/model/GeometryQuantityModels.kt`
- **Calculators & Estimators**:
  - `app/src/main/java/com/example/domain/calculator/QuotationCalculator.kt`
  - `app/src/main/java/com/example/domain/calculator/MaterialQuantityEstimator.kt`
- **ViewModel & UI**:
  - `app/src/main/java/com/example/ui/viewmodel/QuoteViewModel.kt`
  - `app/src/main/java/com/example/ui/screens/QuoteBuilderScreen.kt`
  - `app/src/main/java/com/example/ui/screens/TradeConfigSections.kt`
  - `app/src/main/java/com/example/ui/screens/TradeConfigHelpers.kt`

## 2. Invariants & Nigerian Market Domain Rules
1. **Nine Construction & Maintenance Verticals (`TradeType`)**:
   - `BLOCKWORK` (Blockwork, Digging & Concrete — stages: Setting Out & Centerline Trench Digging per linear meter, Foundation Footing Concrete Mix, Foundation Blockwork (+/- breakage), Superstructure Blockwork, Lintel & Slab Concrete Casting, Plastering).
   - `ALUMINUM`, `WELDING`, `ROOFING_WOOD`, `ELECTRICAL`, `PLUMBING`, `SOLAR`, `TILING` (Tiling & Floor Screeding — screed/adhesive gum bedding, 60×60/80×80/60×120/30×60/40×40 cartons, grouting, spacers & trims), and `POP` (P.O.P. & Suspended Ceilings — classic 40kg POP + filasse fiber, gypsum board + furring channels, wall skimming, cove/spotlight prep).
2. **Execution Modes (`QuoteExecutionMode`)**:
   - `MATERIALS_AND_LABOR`: full BOQ (Materials + Site Services + Labor).
   - `LABOR_ONLY`: workmanship-only quotation (`materialsSubtotal == 0.0`, `damages` omitted) with generated Client-Supplied Materials Readiness Checklist stored cleanly in `blockSummaryJson` (rendered with vector squares, never literal `[]`).
3. **Stage Structure**:
   - Every item maps to `stageOrder` + `stageName`, plus stage metadata (`durationDays`, `milestonePercent`, `estimatedCompletionEpoch`) synced cleanly through `QuoteStageEntity`.
4. **Focus-Aware Numeric Inputs**:
   - Integer/decimal inputs use intermediate local string state + focus-sync so clearing a field does not snap back to `0` while typing (`TradeConfigSections.kt`, `QuoteBuilderScreen.kt`).

## 3. Change Register
| Date | Summary | Files Changed | Root Cause / Context | Verdict |
|---|---|---|---|---|
| 2026-12-08 | Added focus-aware numeric inputs across builder & vertical trade forms | `QuoteBuilderScreen.kt`, `TradeConfigSections.kt` | Immediate numeric coercion prevented clearing/retyping quantities | Worked |
| 2026-12-08 | Reset stale builder/saved-quote flags cleanly when switching projects | `QuoteViewModel.kt` | Re-opening a project retained old `lastSavedQuoteId` state | Worked |
| 2026-12-08 | Added top-of-file Agent Protocol directives to builder & calculator UI/VM | `QuoteViewModel.kt`, `QuoteBuilderScreen.kt`, `TradeConfigSections.kt` | Protocol rollout across all M1 presentation/VM entrypoints | Worked |
| 2026-12-08 | Added Tiling (`TILING`) & P.O.P. (`POP`) verticals across models, Nigerian estimators, stage BOQs, Labor-Only mode, Maintenance tasks, and Compose configurators | `TradeModels.kt`, `GeometryQuantityModels.kt`, `MaterialQuantityEstimator.kt`, `QuotationCalculator.kt`, `QuoteViewModel.kt`, `TradeConfigSections.kt`, `QuoteBuilderScreen.kt`, `QuotationCalculatorTest.kt`, `MaterialQuantityEstimatorTest.kt` | Expand platform from 7 to 9 Nigerian construction trades with full stage metadata and unit tests | Worked |
| 2026-12-08 | Tailored all 9 verticals to Nigerian artisan/foreman/site-engineer tiers (`PractitionerTier`), added market gauges/options, Solar Load Assistant, live quantity take-off cards, and M3 SecondaryTabRow organization | `TradeModels.kt`, `GeometryQuantityModels.kt`, `MaterialQuantityEstimator.kt`, `QuotationCalculator.kt`, `QuoteViewModel.kt`, `TradeConfigHelpers.kt`, `TradeConfigSections.kt`, `QuoteBuilderScreen.kt`, `MaterialQuantityEstimatorTest.kt`, `QuotationCalculatorTest.kt` | Align vertical specs and eliminate long scrolling across builder steps | Worked |
| 2026-12-08 | Researched & wired stage-by-stage low/mid/high Nigerian practitioner reasoning across all 9 trades + Maintenance (`tierSpec`), added expandable `NigerianTierFieldGuideCard` stage checkpoints, collapsible `SolarApplianceLoadAssistantCard`, and Step 1 M3 `SecondaryTabRow` (`Trade & Level` / `Client & Site`) | `QuotationCalculator.kt`, `TradeConfigHelpers.kt`, `TradeConfigSections.kt`, `QuoteBuilderScreen.kt`, `QuotationCalculatorTest.kt` | Deepen practitioner-level accuracy across all 9 verticals and remove long vertical scrolling | Worked |
| 2026-12-09 | Added modular phase-by-phase quoting (`customPhases` enums across all 9 trades + `BlockworkPhasePreset` presets, RC column/pillar quantities, `coursesAboveLintel` upper-course quantities, `applyPhaseFilter`, & `ModularPhaseSelectorCard` UI) while keeping empty `customPhases` 100% backward-compatible | `TradeModels.kt`, `GeometryQuantityModels.kt`, `MaterialQuantityEstimator.kt`, `QuotationCalculator.kt`, `TradeConfigHelpers.kt`, `TradeConfigSections.kt`, `QuotationCalculatorTest.kt` | Support Nigerian artisan single-phase callouts (e.g., Lintel Only, Pillars Only, Lintel + Subsequent Courses) and partial phases across every vertical | Worked |

## 4. Protected Fixes
- **Centerline Foundation Trench Formula**: Diggers charge per **linear centerline meter** (`totalCenterlineMeters * ratePerMeter`), separate from foundation footing concrete mixing and blockwork stages.
- **Focus-Aware Quantity Fields**: Users can backspace `"0"` or `"1"` cleanly before typing multi-digit dimensions; never revert to synchronous `toDoubleOrNull() ?: 0.0` string resets inside `onValueChange`.
- **Labor-Only Material Suppression**: Selecting `LABOR_ONLY` must zero out material charges while retaining full stage-by-stage workmanship pricing and client-supplied checklist items.

## 5. Cross-Module Impact
- Consumes unit rates from **M2** (`MarketMaterialRateEntity`, `ArtisanServiceEntity`).
- Emits saved `QuotationWithDetails` consumed by **M3** (`QuoteDetailScreen`, `QuotePdfGenerator`).
- Checks **M4/M6** `SessionPreferences` + `AuthRepository` quota limits before allowing quote saves (`consume_quote_quota`).

## 6. Research Notes
- Pure-JVM estimator & calculator contracts verified by `QuotationCalculatorTest.kt` and `MaterialQuantityEstimatorTest.kt` (baseline Nigerian sandcrete 6"/9", Portland cement 50kg bag mixes, sharp sand/granite trips, LiFePO4/tubular inverter sizing).
- **2026-12-08 (Nigerian Masonry & Concrete Mix Standards)**: Verified via `nigeriabuildingcost.ng` and `structville.com` (`search_web`, 2026-12-08): Grade C15 `1:3:6` mass concrete for foundation blinding/oversite vs Grade C20 `1:2:4` structural mix for columns, lintels, beams, and slabs; NIS 87 sandcrete block ratios `1:6` (9" load-bearing, 3.45 N/mm²) and `1:8` (6" partitions). Wired into `ConcreteMixGrade`, `MortarMixRatio`, and `includeHardcoreDpmAndOversite`.
- **2026-12-08 (Nigerian Solar Inverter & Battery Sizing)**: Verified via `solarhow.com.ng` and `mercurydirect.com.ng` (`search_web`, 2026-12-08): LiFePO4 safely supports 80% DoD (~0.90 efficiency), whereas 220Ah 12V Tubular banks are capped at 50% DoD (~0.85 efficiency) and grouped in voltage-matched series strings (`24V` x2, `48V` x4), using ~4.5–5.0 Peak Sun Hours for southern Nigeria charging arrays. Wired into `MaterialQuantityEstimator.estimateSolarLoadFromAppliances(...)` and `QuotationCalculator.calculateSolar(...)`.
- **2026-12-08 (Aluminum Extrusions & Glazing)**: Verified via `toweraig.com`, `worker.ng`, and `ogabuild.com` (`search_web`, 2026-12-08): Standard Nigerian Tower/Nigalex market lengths are 6.4m (21ft), with 1.2mm residential vs 1.5mm wind-load wall thickness, Vernier/micrometer check to reject 0.8–1.0mm under-gauge extrusions, 5mm vs 6mm tempered glass, heavy-duty friction stays/rollers, and perimeter EPDM/neutral silicone sealing.
- **2026-12-08 (Welding & Mild Steel Fabrication)**: Verified standard 6m RHS/SHS pipes (25×25, 40×40, 50×50mm) & 1.5mm 4×8 MS sheets; 1.2mm light internal vs 1.5mm residential driveway baseline vs 2.0mm heavy commercial wall thickness; E6013 SMAW rods (`Oerlikon`/`Afrox`); <=15cm burglary bar gap; wire-brushed slag removal, polyester body putty seam dressing, and Red Oxide primer before gloss coating.
- **2026-12-08 (Roofing & Structural Timber)**: Verified via `ogabuild.com`, `stocker.ng`, `mycivillinks.com`, `enormousbuildings.com`, `nigeriabuildingcost.ng`, `fabcom.com.ng`, and `realconstructionroofingshelter.com.ng` (`search_web`, 2026-12-08): Seasoned Opepe & Iroko hardwood vs Obeche whitewood; 2×3/2×4 purlins (<=900mm prevents sheet oil-canning), 2×6 rafters/tie beams, 3×4 wall plates, <=1200mm truss spacing, mandatory Solignum anti-termite wood preservation, and digital caliper coil checks on 0.55mm/0.70mm long-span aluminum & stone-coated tiles.
- **2026-12-08 (Electrical Installations & NEMSA/SONCAP Compliance)**: Verified via `nemsa.gov.ng`, `exports-to-nigeria.com`, `tikweld.com`, `gz-supplies.com`, `energymall.ng`, `megger.com`, and `electricaltechnology.org` (`search_web`, 2026-12-08): Coleman/Cutix/Nigerchin pure-copper conductors (1.5mm² lighting, 2.5mm² 13A sockets, 4.0mm² AC/heaters, 6.0mm² cookers), heavy PVC conduit protection, 30mA RCCB/ELCB + surge arrestors, copper earth pit (<5 Ohm, target <=2 Ohm), and 500V DC Megger insulation test (>=1 MOhm).
- **2026-12-08 (Plumbing, PPR Fusion & Storage Tanks)**: Verified via `geepee.com`, `ogabuild.com`, and `nigeriabuildingcost.ng` (`search_web`, 2026-12-08): PN20 PPR hot-fusion supply pipes + heavy PVC waste/soil lines, mandatory 6-bar 24-hour hydrostatic pressure test before wall concealment/tiling, UV-stabilized Geepee/Storex tanks on structural stanchions/slabs, and benched septic inspection chambers.
- **2026-12-08 (Tiling & P.O.P. / Suspended Ceilings)**: Verified via `costarchem.ng`, `tilesng.com`, `iffstore.com`, `jiji.ng`, and `me3energy.ng` (`search_web`, 2026-12-08): Low-porosity vitrified 60×60cm & 80×80cm porcelain requires polymer-modified EN 12004 tile gum (`Cemfix Porcelain`, `SikaCeram`, `Weber`) rather than raw cement slurry to stop hollow voids, wet-zone polymer tanking + 1:80 shower drain fall; 40kg unlumped POP casting plaster + combed sisal `filasse` fiber OR 12.5mm gypsum boards on galvanized furring channels @ 600mm centers under laser datum.
- **2026-12-09 (Modular Structural Blockwork, Columns & Lintels — BESMM4/NIQS/COREN)**: Verified via `nigeriabuildingcost.ng`, `structotag.com.ng`, and `enormousbuildings.com` (`search_web`, 2026-12-09): Standard Nigerian masonry & RC frames separate substructure trench/footing/foundation blocks, superstructure RC columns (`1:2:4` mix, main Y12 bars + Y8 stirrups, formwork), wall raising to lintel soffit, reinforced concrete lintels/beams over openings (`1:2:4` mix, Y12/Y8, side/soffit planks), and top courses above lintel prior to 12mm two-face rendering. Modeling each phase explicitly (`BlockworkPhase` + `BlockworkPhasePreset` + `ModularPhaseSelectorCard` across all 9 verticals) lets artisans quote isolated phases cleanly while retaining exact BESMM4/COREN quantities and zero regression when `customPhases` is empty.
