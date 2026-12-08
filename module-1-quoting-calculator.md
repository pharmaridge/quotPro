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
