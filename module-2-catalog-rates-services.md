# Module 2 — Market Catalog, Services & Rates ("Warehouse")

## 1. Scope & Ownership
- **UI**: `app/src/main/java/com/example/ui/screens/MarketRatesScreen.kt`
- **Local Persistence & Seeders**:
  - `app/src/main/java/com/example/data/local/AppDatabase.kt` (`ensureSeededCatalog`)
  - `app/src/main/java/com/example/data/local/QuotationDao.kt` (market rate queries/updates)
  - `app/src/main/java/com/example/data/local/ArtisanServiceDao.kt` (custom site & maintenance services)
- **Repository Bridge**: `app/src/main/java/com/example/data/repository/QuotationRepository.kt`

## 2. Invariants & Domain Rules
1. **Default Seeded Nigerian Market Rates**:
   - Covers 100+ real Nigerian construction, electrical, plumbing, solar, glazing, aluminum, steel, carpentry, painting, and POP material rates in Naira (NGN), plus trade-specific maintenance rates.
   - `ensureSeededCatalog()` uses deterministic `itemKey` identifiers and merges newly introduced defaults on Room schema upgrades without clobbering artisan edits.
2. **Artisan / Site Services**:
   - Users can add, toggle, and re-price extra engineering/site services (`ArtisanServiceEntity`) scoped per `TradeType` and included dynamically in **M1** quotations.
3. **Inline Price Updates**:
   - Artisans/Engineers can inspect rates filtered by vertical, paginate cleanly, and adjust Naira unit costs on-device for offline quoting.

## 3. Change Register
| Date | Summary | Files Changed | Root Cause / Context | Verdict |
|---|---|---|---|---|
| 2026-12-08 | Added top-of-file Agent Protocol directive to MarketRatesScreen | `MarketRatesScreen.kt` | Protocol rollout across M2 UI entrypoint | Worked |

## 4. Protected Fixes
- **Non-Destructive Catalog Seeding**: `ensureSeededCatalog()` preserves user-modified unit prices when seeding missing catalog keys after schema upgrades.

## 5. Cross-Module Impact
- Provides live Naira prices to **M1** (`QuoteViewModel` -> `QuotationCalculator`).
- Persists inside **M6** (`AppDatabase` Room tables `market_material_rates` and `artisan_services`).
