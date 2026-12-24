# Module 2 — Market Catalog, Services & Rates ("Warehouse")

## 1. Scope & Ownership
- **UI**: `app/src/main/java/com/example/ui/screens/MarketRatesScreen.kt`
- **Local Persistence & Seeders**:
  - `app/src/main/java/com/example/data/local/AppDatabase.kt` (`ensureSeededCatalog`)
  - `app/src/main/java/com/example/data/local/QuotationDao.kt` (market rate queries/updates)
  - `app/src/main/java/com/example/data/local/ArtisanServiceDao.kt` (custom site & maintenance services)
- **Domain Mapping**: `app/src/main/java/com/example/domain/model/TradeCatalogMapping.kt`
- **Repository Bridge**: `app/src/main/java/com/example/data/repository/QuotationRepository.kt`

## 2. Invariants & Domain Rules
1. **Default Seeded Nigerian Market Rates**:
   - Covers all 25 verticals: Architecture & Building Design, Site Engineer & Development Supervision, Land Surveying & Soil Testing, Aluminum, Welding, Blockwork, Iron Bending, Roofing/Carcass & Formwork (Carpenter incl. Light-Gauge Steel Truss rates), Excavation & Concrete, Plastering & Rendering, Painting, Furniture & Cabinetry Joinery, Glass & Shower Cubicles, Electrical, Plumbing, Borehole & Water Treatment, Solar, Tiling, P.O.P., Interlock, Landscaping & Horticulture, HVAC/AC, CCTV & Video Surveillance, Smart Home & Access Control, and Scaffolding & Equipment Rental (`AppDatabase` `version = 15`).
   - `ensureSeededCatalog()` uses deterministic `itemKey` / `rateKey` and `serviceCode` identifiers and merges newly introduced defaults on Room schema upgrades (`version = 15`) without clobbering artisan edits.
2. **Artisan / Site Services**:
   - Users can add, toggle, and re-price extra engineering/site services (`ArtisanServiceEntity`) scoped per `TradeType` and included dynamically in **M1** quotations.
3. **Inline & Batch Price Updates (`unitQuantity`)**:
   - `MaterialRateEntity` and `ArtisanServiceEntity` store `unitQuantity` (default `1.0`) and expose `effectiveUnitPriceNgn()` (`unitPriceNgn / unitQuantity`), allowing catalog items or labor rates to be priced either per 1 unit or per batch of N units (e.g., ₦17,000 per 150 blocks) via `MarketRatesScreen.kt` and synced into **M1** via `observeMarketRatesBatchSpecs`.

## 3. Change Register
| Date | Summary | Files Changed | Root Cause / Context | Verdict |
|---|---|---|---|---|
| 2026-12-08 | Added top-of-file Agent Protocol directive to MarketRatesScreen | `MarketRatesScreen.kt` | Protocol rollout across M2 UI entrypoint | Worked |
| 2026-12-08 | Seeded `Tiling` (`tile_*`) & `P.O.P. & Ceilings` (`pop_*`) market rates, 4 default artisan services, and dialog categories | `AppDatabase.kt`, `MarketRatesScreen.kt` | Support full rate overrides and custom catalog items for Tiling and P.O.P. | Worked |
| 2026-12-08 | Upgraded Materials / Extra Services switcher to Material 3 `PrimaryTabRow` | `MarketRatesScreen.kt` | Replace chip toggle row with accessible Material 3 tabbed navigation | Worked |
| 2026-12-09 | Added batch pricing `unitQuantity` (`For Every N units`) & `effectiveUnitPriceNgn()` across catalog rates, artisan services, Market Rates UI/dialogs, and `QuotationRepository.observeMarketRatesBatchSpecs` | `Entities.kt`, `AppDatabase.kt`, `QuotationRepository.kt`, `MainActivity.kt`, `MarketRatesScreen.kt`, `QuoteViewModel.kt`, `QuotationCalculatorTest.kt` | Allow rates and services to be priced per batch of N units end-to-end from schema to Market Rates UI and M1 calculator | Worked |
| 2026-12-10 | End-to-end schema-to-UI CRUD completion: full field editing for custom `MaterialRateEntity` (`label`, `category`, `unit`) & `ArtisanServiceEntity` (`name`, `tradeCategory`, `unitLabel`, `description`, `estimatedDays`), delete confirmation dialogs, `"Clear"` filter button on empty search states, scrollable dialogs, touch targets, & unit tests | `MarketRatesScreen.kt`, `QuoteViewModel.kt`, `MainActivity.kt`, `QuotationCalculatorTest.kt` | Close partial catalog update & unconfirmed delete gaps from Room entities to MarketRatesScreen UI | Worked |
| 2026-12-11 | Seeded Iron Bending (`iron_*`, `svc_iron_bbs`, `svc_iron_spacer_qa`) & Concrete Formwork (`wood_marine_board_18mm`, `wood_bamboo_prop`, `wood_release_oil_4l`, `carpenter_formwork_sqm`, `svc_roof_formwork_prop`) rates and category tabs for Room `version = 10` | `AppDatabase.kt`, `QuotationCalculator.kt`, `MarketRatesScreen.kt` | Support full market rate overrides and custom services for Iron Bending & Carpenter Formwork | Worked |
| 2026-12-12 | Updated catalog service filter & copy from `"Site Engineering"` to `"General Engineering"` (`MIGRATION_10_11` Room v11) and exposed saved rates/services directly inside Manual Quote Builder pickers | `AppDatabase.kt`, `MarketRatesScreen.kt`, `ManualQuoteBuilderSection.kt`, `QuotationCalculatorTest.kt` | Match unified Artisan & Engineer terminology and connect catalog inventory seamlessly to Manual drafting | Worked |
| 2026-12-12 | Seeded market rates & artisan services for `PAINTING`, `INTERLOCK`, `HVAC_AC`, and `SECURITY_CCTV` (`MIGRATION_11_12` Room v12) and added 4 matching catalog category chips | `AppDatabase.kt`, `MarketRatesScreen.kt` | Support full unit/batch rate overrides and extra services across all 14 building verticals | Worked |
| 2026-12-13 | Seeded steel truss (`roof_steel_*`) plus market rates, category unit mappings, and 8 default artisan services (`svc_excav_settingout`..`svc_scaff_safety_audit`) across all 8 new verticals (`MIGRATION_12_13`, Room v13) and expanded `MATERIAL_CATALOG_CATEGORIES` to 22 tabs | `AppDatabase.kt`, `QuotationCalculator.kt`, `MarketRatesScreen.kt` | Enable live Market Rates overrides and catalog services for all 22 Nigerian building ecosystem verticals without clobbering custom user edits | Worked |
| 2026-12-15 | Seeded default market rates & artisan services for `ARCHITECTURE`, `SITE_ENGINEERING`, and `SURVEY_GEOTECH` (`MIGRATION_14_15`, Room v15) and expanded `MATERIAL_CATALOG_CATEGORIES` to 25 trade tabs | `AppDatabase.kt`, `QuotationCalculator.kt`, `MarketRatesScreen.kt` | Enable live unit-rate overrides and engineering/survey catalog services across all 25 verticals | Worked |
| 2026-12-16 | Surfaced `MaterialRateEntity.updatedAt` and `ArtisanServiceEntity.updatedAt` timestamps on `MarketRatesScreen` rate & service cards | `MarketRatesScreen.kt` | Complete end-to-end Room v16 schema-to-UI display parity across catalog rate & service tables | Worked |
| 2026-12-19 | Enforced strict subscriber vertical-limit filtering across catalog rates, artisan services, chips, header scope subtitle, source badges (`Custom`/`Preset`), and add/edit dialogs via canonical `TradeCatalogMapping` (`enabledTrades` + legacy enum-name normalization + hiding `General Engineering` for restricted subscribers) | `TradeCatalogMapping.kt`, `MarketRatesScreen.kt`, `MainActivity.kt`, `QuoteViewModel.kt`, `QuotationCalculatorTest.kt` | Prevent restricted subscribers (e.g., Plumbing-only) from seeing unrelated verticals or `General Engineering` items in Market Rates & dialogs while keeping Room rate lookup intact | Worked |

## 4. Protected Fixes
- **Non-Destructive Catalog Seeding**: `ensureSeededCatalog()` preserves user-modified unit prices when seeding missing catalog keys after schema upgrades.

## 5. Cross-Module Impact
- Provides live Naira prices to **M1** (`QuoteViewModel` -> `QuotationCalculator`).
- Persists inside **M6** (`AppDatabase` Room tables `market_material_rates` and `artisan_services`).
