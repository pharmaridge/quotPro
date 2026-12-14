# Module 6 — Platform, Room & Supabase Sync ("Infrastructure")

## 1. Scope & Ownership
- **App Entrypoint & Theme**:
  - `app/src/main/java/com/example/MainActivity.kt`
  - `app/src/main/java/com/example/ui/theme/*`
  - `app/src/main/java/com/example/ui/components/CommonComponents.kt`
  - `app/src/main/java/com/example/ui/components/QuoteLineItemDialogs.kt`
- **Local Database & Preferences**:
  - `app/src/main/java/com/example/data/local/AppDatabase.kt` (`version = 13`, `MIGRATION_3_4` through `MIGRATION_12_13`)
  - `app/src/main/java/com/example/data/local/Entities.kt`
  - `app/src/main/java/com/example/data/local/SessionPreferences.kt`
- **Remote Supabase API & Schema**:
  - `app/src/main/java/com/example/data/remote/SupabaseApi.kt`
  - `app/src/main/java/com/example/data/remote/SupabaseClient.kt`
  - `app/src/main/java/com/example/data/remote/SupabaseModels.kt`
  - `supabase/schema.sql`
- **Repositories**:
  - `app/src/main/java/com/example/data/repository/QuotationRepository.kt`
  - `app/src/main/java/com/example/data/repository/AuthRepository.kt`

## 2. Invariants & Sync Rules
1. **Multi-Device Quota Sync Without Double-Counting**:
   - `SessionPreferences` tracks `quotes_used` (confirmed server baseline) separately from `pending_offline_quote_count` (quotes saved locally while offline).
   - `QuotationRepository.syncPendingOfflineQuota()`:
     - When online, reconciles queued offline increments via `consume_quote_quota` (`delta`), drains `pending_offline_quote_count`, and calls `persistQuotesUsedFromServer(...)`.
     - If online `consume_quote_quota` succeeds immediately during `saveQuotation()`, updates the server total without leaving a duplicate entry in `pending_offline_quote_count`.
2. **First-Run Admin Setup Flag Hygiene**:
   - `SessionPreferences.clearAdminSetupCompleted()` clears `admin_setup_completed` whenever live Supabase `has_any_admin` returns `false`, preventing stale local DataStore state from masking an empty database.
3. **Supabase Schema Security Model**:
   - `/supabase/schema.sql` revokes direct `anon` / `authenticated` table access to `app_users`, `user_devices`, and `quote_usage_log`, routing all reads/writes through `SECURITY DEFINER` RPCs (`has_any_admin`, `bootstrap_first_admin`, `login_user`, `validate_user_session`, `consume_quote_quota`, `admin_*`) and runs `NOTIFY pgrst, 'reload schema'`.
4. **Build & Key Safety**:
   - Supabase URL and anon key load exclusively via `BuildConfig.SUPABASE_URL` and `BuildConfig.SUPABASE_ANON_KEY` (managed via Secrets / `.env`). Never hardcode keys in Kotlin or docs.

## 3. Change Register
| Date | Summary | Files Changed | Root Cause / Context | Verdict |
|---|---|---|---|---|
| 2026-12-08 | Prevented multi-device offline buffer double-counting | `SessionPreferences.kt`, `QuotationRepository.kt`, `AdminDashboardLogicTest.kt` | Re-syncing cached offline deltas doubled `quotesUsed` when server total had already incremented | Worked |
| 2026-12-08 | Added `clearAdminSetupCompleted()` and `loginUserWithParams` RPC overload fallback + `SupabaseRpcSerializationTest` coverage | `SessionPreferences.kt`, `SupabaseApi.kt`, `AuthRepository.kt`, `SupabaseRpcSerializationTest.kt` | Ensure fresh Supabase DBs reset local setup lock & support 2-param `login_user` RPCs cleanly | Worked |
| 2026-12-08 | Updated `scripts/setup_team.sh` to include all 5 pure-JVM unit test suites | `scripts/setup_team.sh` | Two test files (`AdminDashboardLogicTest`, `SupabaseRpcSerializationTest`) were omitted from pre-push check | Worked |
| 2026-12-08 | Added top-of-file `AGENT PROTOCOL` directives across all functional Kotlin, test, Gradle, SQL, and team script files | All 38 main `.kt`, 6 test `.kt`, `*.gradle.kts`, `supabase/schema.sql`, `scripts/setup_team.{sh,ps1}` | Enforce `/agent.md` & `module-*.md` read-first rule on every functional file | Worked |
| 2026-12-08 | Upgraded `DEFAULT_VERTICALS_CSV`, `SupabaseModels`, `supabase/schema.sql` (+ backfill), `AppDatabase` (`version = 8`, `MIGRATION_7_8`), `Color.kt`, & `CommonComponents.kt` for 9 verticals (`TILING` & `POP`) and enforced new-file directive in `/agent.md` | `agent.md`, `SessionPreferences.kt`, `SupabaseModels.kt`, `supabase/schema.sql`, `AppDatabase.kt`, `Color.kt`, `CommonComponents.kt`, `AdminDashboardLogicTest.kt`, `SupabaseRpcSerializationTest.kt` | Sync full schema, migration, theme accents, and protocol enforcement for new files end-to-end | Worked |
| 2026-12-09 | Extended `admin_update_subscription` RPC, `AdminUpdateSubscriptionRpcRequest`, PGRST202 legacy fallback, and `UserDao.updateSubscriptionAndIdentity` for optional `p_role`, `p_full_name`, `p_business_name`, `p_business_phone`, `p_business_address`, `p_quotes_used_override` | `schema.sql`, `SupabaseModels.kt`, `SupabaseApi.kt`, `AuthRepository.kt`, `QuotationDao.kt`, `SupabaseRpcSerializationTest.kt` | Keep Supabase and local Room mirror synchronized for extended admin edits while remaining backward-compatible with older SQL RPC deployments | Worked |
| 2026-12-09 | Upgraded Room `AppDatabase` to `version = 9` (`MIGRATION_8_9` adding `unitQuantity` `REAL NOT NULL DEFAULT 1.0` to `material_rates` and `artisan_services`), updated `QuotationRepository.observeMarketRatesMap()` & added `observeMarketRatesBatchSpecs` | `Entities.kt`, `AppDatabase.kt`, `QuotationRepository.kt`, `MainActivity.kt` | Non-destructive schema migration for batch rate quantities (`For Every N units`) across local persistence and M1/M2 repository flows | Worked |
| 2026-12-09 | Added `QuotationRepository.computeSavedQuotationTotals`, `recalculateSavedStageDates`, `updateSavedQuoteHeaderAndLogistics`, `updateSavedStageDuration`, `addSavedLineItem`, `deleteSavedLineItem`, extended `updateSavedLineItem`, & updated `MainActivity` to guard `onLocalQuoteCreated()` with `!lastSaveWasRevision` | `QuotationRepository.kt`, `QuoteLineItemDialogs.kt`, `MainActivity.kt`, `QuotationCalculatorTest.kt` | Support full in-place saved quote editing and header/stage recalculation without double-counting quote quota | Worked |
| 2026-12-10 | Completed end-to-end schema-to-UI audit across Room v9 repositories: synced `ProjectEntity.customerId` on quote save/update, extended `updateSavedQuoteHeaderAndLogistics` (project/client relinking + scope/dimensions), added `updateSavedStageDetails` with item `stageName` sync, and extended `updateSavedLineItem` with category/stage reassignment + `zeroLaborWhenNoLaborItems` recomputation | `QuotationRepository.kt`, `QuoteViewModel.kt`, `MainActivity.kt`, `QuotationCalculatorTest.kt` | Close remaining Room FK & column update gaps verified across all tables, DAOs, and Supabase RPCs | Worked |
| 2026-12-11 | Upgraded Room `AppDatabase` to `version = 10` (`MIGRATION_9_10` backfilling `IRON_BENDING` for default/admin accounts), synced `DEFAULT_VERTICALS_CSV` & `supabase/schema.sql` (+ `AdminVerticalPreset`), added `TradeIronBendingColor`/`Dark` & `Icons.Outlined.Hardware` in `CommonComponents.kt`, added `workCategory` persistence in `blockSummaryJson`, and switched `QuotationRepository.parseQuoteClassification` to pure-JVM Moshi parsing | `AppDatabase.kt`, `SessionPreferences.kt`, `AuthRepository.kt`, `QuotationRepository.kt`, `supabase/schema.sql`, `Color.kt`, `CommonComponents.kt`, `AdminDashboardLogicTest.kt`, `SupabaseRpcSerializationTest.kt` | Sync full 10-vertical schema/theme/migration and backward-compatible Two-Level quote classification across Room, DataStore, and Supabase | Worked |
| 2026-12-12 | Upgraded Room `AppDatabase` to `version = 11` (`MIGRATION_10_11` updating `"Site Engineering"` labels), refined Light & Dark Artisan/Engineer color system (`EmeraldDeep`, `LimestoneBg`, `ObsidianBg`, `CharcoalSurface`), installed custom catchy adaptive app logo (`ic_launcher_badge_1797081889124.jpg` + `mipmap-*` + deleted unused `ic_quote_ridge_logo.xml`), persisted `draftingMode` (`AUTO`/`MANUAL`) via `QuotationRepository`, and completed full schema-to-UI audit | `AppDatabase.kt`, `Color.kt`, `Theme.kt`, `QuotationRepository.kt`, `MainActivity.kt`, `strings.xml`, `ic_launcher_*`, `mipmap-*/*`, `QuotationCalculatorTest.kt` | Deliver artisan/engineer-friendly light & dark themes, market-friendly branding, schema-safe Room migration, and seamless Manual/Auto mode persistence | Worked |
| 2026-12-12 | Upgraded Room `AppDatabase` to `version = 12` (`MIGRATION_11_12` backfilling `PAINTING,INTERLOCK,HVAC_AC,SECURITY_CCTV` on default/admin accounts and mapping new trade categories/rates), synced `DEFAULT_VERTICALS_CSV` & `supabase/schema.sql`, and added accent colors & Material icons in `Color.kt` + `CommonComponents.kt` | `AppDatabase.kt`, `SessionPreferences.kt`, `supabase/schema.sql`, `Color.kt`, `CommonComponents.kt`, `SupabaseRpcSerializationTest.kt` | Keep local Room schema, Supabase defaults, and M3 theme tokens aligned across all 14 building verticals | Worked |
| 2026-12-13 | Upgraded Room `AppDatabase` to `version = 13` (`MIGRATION_12_13` backfilling all 22 verticals across admins and legacy 7/9/10/14-trade accounts), updated `DEFAULT_VERTICALS_CSV` & `supabase/schema.sql` (+ `p_allowed_verticals` defaults/coalesces/backfill), and added light/dark trade accent colors & `Icons.Outlined.*` icons for all 8 new trades | `AppDatabase.kt`, `SessionPreferences.kt`, `supabase/schema.sql`, `Color.kt`, `CommonComponents.kt`, `QuoteViewModel.kt`, `SupabaseRpcSerializationTest.kt` | Keep Room migrations, Supabase schema defaults, DataStore entitlements, and M3 accent tokens synchronized across all 22 building verticals | Worked |
| 2026-12-13 | Surfaced `LocalAccountEntity.pendingQuotesDelta` end-to-end via `QuotationDao.observeLocalAccountById`, `AuthRepository.observePendingOfflineSyncCount`, `AuthViewModel`, `OfflineStorageBanner`, and `ProfileSettingsScreen` | `QuotationDao.kt`, `AuthRepository.kt`, `AuthViewModel.kt`, `CommonComponents.kt`, `ProfileSettingsScreen.kt`, `MainActivity.kt` | Close Room schema-to-UI visibility gap for queued offline quote sync deltas | Worked |
| 2026-12-14 | Added DataStore per-user cached Supabase auth helpers (`saveCachedSupabaseAuth`/`getCachedSupabaseAuth`/`clearCachedSupabaseAuth`), Moshi-backed `RememberedAccountHint` prefill ledger, reduced `SupabaseClient` timeouts (`6s`/`12s`), and added 1-tap `offline_banner_sync_btn` on `OfflineStorageBanner` | `SessionPreferences.kt`, `SupabaseClient.kt`, `AuthRepository.kt`, `CommonComponents.kt`, `ProfileSettingsScreen.kt`, `DashboardScreen.kt`, `MainActivity.kt`, `AdminDashboardLogicTest.kt` | Ensure DataStore remains the sole token store (never Room), accelerate offline fallback, and allow seamless offline re-sign-in and reconnect sync | Worked |

## 4. Protected Fixes
- **Offline Delta Accounting**: `pending_offline_quote_count` only increments when a quote is actually saved without network confirmation and decrements atomically per synced quote.
- **No `fallback` Double-Writes**: `MainActivity` keeps `savedQuoteId` and `pendingOpenQuoteId` synchronized so returning from QuoteDetail does not re-open stale quotes.
- **Test Tags & Theme Support**: Preserve `DarkMode` toggle via `SessionPreferences.isDarkModeFlow` and `CommonComponents.kt` (`PasswordOutlinedTextField`, `StatusPill`, `DatePickerField`, `PaginationBar`).

## 5. Cross-Module Impact
- Bedrock dependency for **M1, M2, M3, M4, M5**. Every Room entity change or RPC parameter change requires cross-checking `AppDatabase` version, `SupabaseApi`, and `supabase/schema.sql`.
