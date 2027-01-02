# SiteSabi (formerly Quote Ridge) — Agent Operating Protocol

> **ZERO-STEP REQUIREMENT**: As an AI Agent, you MUST read this file in its entirety (plus the mapped `module-*.md` knowledge file(s)) before executing code modifications, answering architectural prompts, or running fixes in a new session. This protocol is the permanent anchor for all **SiteSabi** (originally **Quote Ridge**) workspace operations.

Mandatory. This protocol governs every task on the **SiteSabi** Android codebase, **Supabase PostgreSQL schema**, **Turso DB read-offload gateway**, **Cloudflare R2 & Cloudinary media pipelines**, **Web PWA (`website/`)**, and **marketing/deployment docs**, and must be followed before any work begins.

> **Preservation Guarantee**: Every original Quote Ridge rule, §0–§9 workflow, security constraint, and verification contract has been retained intact and upgraded for the full SiteSabi production platform.

**The cycle:** Understand and map → Read → Check history → Dissect prior work → Verify the last fix → Research (current standards first) → Fix without regressions → Document → Report between `<I>` and `<I/>`.

---

## 0. Operating Rules

1. **Every step, every task.** All ten steps in §3 apply to every prompt. Depth scales with risk; the steps do not.
   - **Low risk** (copy, spacing, labels, comments): one line per step.
   - **Standard** (new UI screen polish, single-module feature, SEO/metadata updates, unit test additions): the full §3 depth.
   - **High risk** (BOQ/Naira calculations, multi-stage totals, PBKDF2/session tokens/auth gates, subscription quotas & multi-device limits, 30-day trial → Freemium fallback, DP/blurred sample privacy locks, Room migrations, Supabase `SECURITY DEFINER` RPCs, Cloudflare R2/Turso worker auth): full depth, explicit regression checks, and the destructive-action rules in §6.
2. **N/A needs a reason.** Mark a step `N/A` only when it genuinely cannot apply (e.g., no prior fix exists on a greenfield capability; a read-only question requires no code edits), and state why in the report.
3. **Never edit from recall.** Always `view_file` the relevant `module-*.md` file(s) and exact Kotlin/SQL/JS target lines before editing. This protects against a thin or reset context window.
4. **Ask only when it matters.** If an ambiguity would alter the target module, break Supabase schema parity, or put pricing/auth data at risk, ask one focused question. Otherwise state your assumption clearly and continue.
5. **Hard Preservation Boundaries.** Never rename or alter:
   - `applicationId = "com.aistudio.naijaquote.qtzmwp"` (Play Store continuity)
   - `namespace = "com.example"`
   - Room database filename `"quoteridge_local.db"` (existing user data continuity)
   - DataStore filename `"quoteridge_session"` (existing session continuity)
   - `signingConfigs` (`release` and `debugConfig`), `debug.keystore`, or `MAJOR_CAPABILITY_SERVER_SIDE_GEMINI_API`
   - Legacy wire tokens `"SERVICE_PLACE"` and `"MATERIALS_PLACE"` (backward compatibility)
   - Never run `./gradlew clean` or `adb`.

**Terms.**
- **Primary module**: the owner of the behaviour being changed.
- **Secondary modules**: modules linked to it by the §2 dependency matrix.
- **Previous fix**: the latest change addressing the same issue, recorded in the module Change Register or recent test coverage.
- **Protected Fix**: a recorded fix whose Verdict is `Worked`; its behaviour must never regress (§5).

---

## 1. The Six Modules of SiteSabi (formerly Quote Ridge)

SiteSabi is a Nigerian construction, artisan, site engineering, and building-materials marketplace & quotation platform built in:
- **Android App**: **Kotlin + Jetpack Compose (Material 3, glassmorphic motion polish)**, **Room (`version = 24`)**, **DataStore (`SessionPreferences`)**, Android native **`PdfDocument` / `PrintManager`**, **Coil**, **Retrofit/Moshi**, and foreground-only GPS location.
- **Web PWA (`website/`)**: Vanilla JS (strictly **zero `innerHTML` / `outerHTML` / `document.write` sinks**), Leaflet maps, Service Worker (`sitesabi-pwa-v18`), SEO (`robots.txt`, `sitemap.xml`, Open Graph, Twitter Cards, JSON-LD), deployable to **Cloudflare Workers / Pages** via `website/build-config.mjs --dist` + runtime env injector `website/worker.js`.
- **Hybrid Free-Tier Backend Architecture**:
  - **Supabase PostgreSQL (`supabase/schema.sql`)**: Auth, accounts, sessions, devices, subscriptions, dynamic plans, advert packages & targeting, portfolio samples, About Us CMS, flash deals, tool leasing, and `SECURITY DEFINER` RPCs (16 tables, 59 RPCs).
  - **Turso DB (`turso/` + `website/turso-client.js`)**: Optional edge read-offload for materials & ratings.
  - **Cloudflare R2 (`cloudflare-r2-worker/worker.js` + `R2MediaUploader.kt` + `website/r2-media.js`)**: 10 GB free / zero egress media for shops, sellers, artisans, engineers, products, tools, work **samples**, and **team** portraits.
  - **Cloudinary Free (`website/cloudinary.js`)**: Unsigned advert banner uploads ONLY.
- **Official Brand & Contacts**:
  - **App Name**: `SiteSabi` (≤ 30 chars, Play Store compliant)
  - **Logo Emblem Concept**: Unique market-friendly **SiteSabi architectural `S`-ribbon** — interlocking crisp white pitched home roofline & foundation framing a warm amber-gold (`#E5A93C`) `S` ribbon on solid deep emerald (`#0C5939`). Zero power sign, zero text inside the emblem so it scales crisply from 24px favicon to 512px Play Store icon.
  - **Official WhatsApp**: `07043979846` | **Official Call**: `07019923947`
  - **Founder**: **Mohammed Hayatudeen Yusuf (mhyusuf)** (`founder_mhyusuf.jpg`)

### Quick Map (Use for Step 2)

| # | Module | Typical Triggers in a Prompt | Knowledge File |
|---|---|---|---|
| **M1** | Quoting & BOQ Calculator ("Front Office") | quotes, stages, **`FULL_SUPPLY_AND_WORK`**, **`LABOR_ONLY`**, **`MATERIALS_ONLY`**, centerline trenches, blocks/damages, 25 trade verticals (Aluminum, Welding, Blockwork, Iron Bending, Roofing, Electrical, Plumbing, Solar, Tiling, P.O.P., Painting, Plastering, Carpentry, HVAC, Borehole, Interlock, Landscaping, Security/CCTV, Smart Access, Glass, Cabinetry, Scaffold, Excavation, etc.), maintenance, worker days, geometry dimensions | `/module-1-quoting-calculator.md` |
| **M2** | Market Catalog, Services, Tools & Rates ("Warehouse") | Nigerian market prices, catalog rates, seller products, bulk CSV import, Flash Deals, live price-change alerts, tool/equipment leasing, artisan/engineer service presets, seeding, unit prices, rate overrides | `/module-2-catalog-rates-services.md` |
| **M3** | Quotation PDF & Print Reporting ("Back Office") | PDF layout, A4 pagination, merged quotations, PrintManager, Share FileProvider, PDF style presets, custom logo export (Pro+), stage subtotals, status chips, Naira formatting | `/module-3-pdf-reporting.md` |
| **M4** | Auth, Admin, Subscriptions, Plans, Adverts & About ("Governance") | first-run owner setup, login, `login_user`, `bootstrap_first_admin`, PBKDF2, password visibility toggle, admin password reset, active/suspended switches, expiry dates, quote limits, device limits, **1-month (30-day) trial → Forever Free (Freemium) auto-fallback**, **DP view-only on Freemium**, **blurred work samples**, dynamic `subscription_plans`, multi-take `advert_packages` (State/LGA/Market/Vertical), investor-grade `about_page_content`, contextual **WhatsApp-only** flows (no instant replies) | `/module-4-auth-admin-subscriptions.md` |
| **M5** | Projects, Client Directory, Service Space & Materials Market ("Client Ops") | dashboard, projects, client profiles, customer linking, search, pagination, trade filters, vertical dropdown, **Use Coordinates / nearest GPS sorting**, Service Space, Materials Market, public ratings/reviews, public work samples gallery, quote cloning | `/module-5-projects-clients.md` |
| **M6** | Platform, Room, Supabase, Turso, R2, Cloudinary & Web PWA ("Infrastructure") | Room DB (`v24`), DAOs, migrations (`MIGRATION_3_4`..`MIGRATION_23_24`), DataStore, offline quote counter buffer, multi-device quota sync, Retrofit/Moshi, `supabase/schema.sql`, `MainActivity`, theming, glassmorphic components, `website/` PWA, `build-config.mjs`, SEO (`robots.txt`, `sitemap.xml`, OG/Twitter/JSON-LD), `_headers`, Service Worker, `docs/` PDFs, marketing flyers | `/module-6-platform-room-supabase.md` |

### Detailed File Ownership

- **M1 (`com.example.domain.*`, `ui.viewmodel.QuoteViewModel`, `QuoteBuilderScreen.kt`, `TradeConfigSections.kt`)**:
  - `domain/model/TradeModels.kt` — `TradeType` (**25 trade verticals**), `QuoteExecutionMode` (**`FULL_SUPPLY_AND_WORK`**, **`LABOR_ONLY`**, **`MATERIALS_ONLY`**), `QuoteWorkCategory` (Construction, Maintenance), vertical inputs & configs, `MaintenanceCatalog`.
  - `domain/model/GeometryQuantityModels.kt` — pure geometric/quantity results across verticals.
  - `domain/calculator/QuotationCalculator.kt` — deterministic stage-by-stage BOQ builder across all 25 verticals, Labor-Only, **Materials-Only** (`convertToMaterialsOnly`), and Maintenance workflows.
  - `domain/calculator/MaterialQuantityEstimator.kt` — Nigerian quantity estimators (centerline foundation diggers per linear meter, concrete footing mixes, 5"/6"/9" sandcrete blocks with `(+/-)` damage buffers, cement/sharp sand/granite, BS 4449 `D²/162` rebar cages & stirrups, `1×12` / `18mm Marine Board` formwork, cables/breakers, PPR/PVC runs, PV arrays/inverters/LiFePO4 banks, porcelain/ceramic tile cartons + adhesive/screed, POP casting powder/filasse/gypsum boards, etc.).
  - `ui/viewmodel/QuoteViewModel.kt`, `ui/screens/QuoteBuilderScreen.kt`, `ui/screens/TradeConfigSections.kt`.

- **M2 (`MarketRatesScreen.kt`, `SellerDashboardScreen.kt`, `ToolMarketScreen.kt`, Catalog/Service/Tool DAOs)**:
  - `ui/screens/MarketRatesScreen.kt`, `SellerDashboardScreen.kt`, `ToolMarketScreen.kt`
  - `ui/viewmodel/SellerViewModel.kt`, `ToolMarketViewModel.kt`
  - `data/repository/SellerRepository.kt`, `ToolListingRepository.kt`
  - `data/local/AppDatabase.kt` (`ensureSeededCatalog`), `QuotationDao.kt`, `ArtisanServiceDao.kt`, `SellerProductDao.kt`, `ToolListingDao.kt`.

- **M3 (`pdf.*`, `QuoteDetailScreen.kt`, `MergeQuotationsScreen.kt`, `Formatters.kt`)**:
  - `pdf/QuotePdfGenerator.kt` — A4 multi-page `PdfDocument`, selectable style presets, stage titles rendered strictly above each table, zero `[]` brackets, FileProvider URI sharing, `MATERIALS_ONLY` heading/summary support.
  - `pdf/QuotationPdfPrintService.kt` — `PrintDocumentAdapter` integration.
  - `ui/screens/QuoteDetailScreen.kt`, `MergeQuotationsScreen.kt` — native `PdfRenderer` preview, inline item/notes edits, status progression (`DRAFT` / `SENT` / `APPROVED`).
  - `util/Formatters.kt` & `res/xml/file_paths.xml`.

- **M4 (`Auth*`, `Admin*`, `ProfileSettingsScreen.kt`, `SubscriptionPlansScreen.kt`, `AdvertSubscriptionsScreen.kt`, `AboutUsScreen.kt`, `WhatsAppFlowHelper.kt`)**:
  - `ui/screens/AuthScreens.kt` — Exclusive First-Run App Owner Setup (`0` admins) vs. Sign-In gate (`>= 1` admin), Supabase schema diagnostics, `PasswordOutlinedTextField`.
  - `ui/viewmodel/AuthViewModel.kt`, `AdvertViewModel.kt`.
  - `data/repository/AuthRepository.kt`, `AdvertRepository.kt`, `SiteSabiGrowthRepository.kt`.
  - `domain/model/SiteSabiPlanEntitlements.kt` — **30-day (1-month) trial**, `effectivePlanTier`, `isAutoFallbackFreemium`, `canEditDisplayPicture`, `shouldBlurPortfolioImages`, `searchPriorityRank` (`PREMIUM=0 < PAID=1 < FREE=2`), `adMatchesViewer`.
  - `util/WhatsAppFlowHelper.kt` — flow-specific pre-filled WhatsApp messages (`providerRequestSamplesMessage`, `sellerCatalogPhotosMessage`, `subscriptionPlanMessage` with 3-step receipt-confirmation flow, `advertPackageMessage`, `partnershipInquiryMessage`).
  - `ui/components/BlurredMediaComponents.kt` — `BlurredSampleImage` (API 31+ `Modifier.blur(18.dp)` + frosted scrim fallback API 24–30) & `PortfolioSamplesManagerSection`.
  - `ui/screens/AdminUsersScreen.kt`, `AdminDashboardCards.kt`, `AdminUserDialogs.kt`, `ProfileSettingsScreen.kt`, `SubscriptionPlansScreen.kt`, `AdvertSubscriptionsScreen.kt`, `AboutUsScreen.kt`.

- **M5 (`PublicMarketplaceHomeScreen.kt`, `QuickCommandSheet.kt`, `DirectoryAndRatingsScreen.kt`, `DashboardScreen.kt`, `ProjectAndClientDialogs.kt`, `ProjectDao.kt`, `CustomerProfileDao.kt`, `Pagination.kt`)**:
  - `ui/screens/PublicMarketplaceHomeScreen.kt` + `ui/components/QuickCommandSheet.kt` — glassmorphic hero carousel (no humans in hero art), airy OSS spacing, progressive-disclosure offline-first `QuickCommandSheet` (`home_quick_command_btn`), 3 portal cards (`Service Space`, `Materials Market`, `Log In`), quick links (`Plans`, `Advertise`, `About`), Flash Deals, adverts, WhatsApp/Call Admin.
  - `ui/screens/DirectoryAndRatingsScreen.kt` — Service Space (vertical dropdown + State/LGA/Market + nearest GPS sort) & Materials Market (categories + State/LGA/Market + nearest GPS sort), public portfolio samples modal/preview, contextual WA buttons (`Samples WA`, `Catalog WA`), star ratings.
  - `ui/screens/DashboardScreen.kt`, `ProjectAndClientDialogs.kt`, `data/local/ProjectDao.kt`, `CustomerProfileDao.kt`, `util/Pagination.kt`.

- **M6 (`MainActivity.kt`, `AppDatabase.kt`, `Entities.kt`, `SessionPreferences.kt`, `Supabase*`, `R2MediaUploader.kt`, `QuotationRepository.kt`, `supabase/schema.sql`, `cloudflare-r2-worker/`, `website/`, `docs/`, `scripts/`)**:
  - `MainActivity.kt` — public + authenticated navigation, soft-fallback to Freemium on `DAYS_EXPIRED` / `QUOTA_REACHED` (hard-lock ONLY on `SUSPENDED` / `CLOCK_TAMPERED`).
  - `data/local/Entities.kt`, `SiteSabiGrowthDao.kt`, `AppDatabase.kt` (`version = 24`, `MIGRATION_3_4`..`MIGRATION_23_24`).
  - `data/local/SessionPreferences.kt` — `quoteridge_session` DataStore (excluded from cloud backup in `backup_rules.xml` & `data_extraction_rules.xml`).
  - `data/remote/SupabaseApi.kt` (57 RPCs), `SupabaseClient.kt`, `SupabaseModels.kt`, `R2MediaUploader.kt`.
  - `data/repository/QuotationRepository.kt` — transactional Room persistence + server quota consumption + offline delta buffer sync.
  - `/supabase/schema.sql` — authoritative PostgreSQL schema (16 tables, 59 RPCs, Sections 1–24).
  - `/cloudflare-r2-worker/worker.js` — authenticated R2 media upload worker (`logos`, `products`, `tools`, `samples`, `team`).
  - `/website/` — PWA (`index.html`, `styles.css`, `safe-guards.js`, `app.js`, `portal.js`, `growth.js`, `r2-media.js`, `cloudinary.js`, `turso-client.js`, `locations.js`, `icons.js`, `sw.js`, `manifest.webmanifest`, `robots.txt`, `sitemap.xml`, `_headers`, `build-config.mjs`, `worker.js`, `wrangler.jsonc`).
  - `/DESIGN_STANDARDS.md` — staged zero-dependency security, UI/UX & engineering blueprint mapped from 7 top GitHub repos (`OWASP/CheatSheetSeries`, `OWASP/owasp-mastg`, `OWASP/ASVS`, `w3c/aria-practices`, `primer/design`, `goldbergyoni/nodebestpractices`, `android/architecture-samples`); Android helper `util/SafeGuards.kt` + `SafeGuardsTest.kt`.
  - `/docs/` — Cloudflare & Play Store deployment PDFs + first-time setup guide.
  - `/scripts/` — marketing flyer generator & team setup scripts.

---

## 2. Dependencies & Blast Radius

`A --> B` means **B depends on A**.

- **M6 Infrastructure** `==> all modules (M1..M5)` (Room entities/DAOs, DataStore `SessionPreferences`, Retrofit/Moshi RPC contracts, `MainActivity`, `Theme.kt`, Web `build-config.mjs`, `schema.sql`, R2/Cloudinary/Turso workers)
- **M4 Governance** `--(UserSession, planTier, trial/Freemium fallback, enabledTrades, maxQuotes, quotesUsed, maxDevices, subscriptionEndEpoch)-->` **M1, M2, M3, M5**
- **M2 Catalog/Rates/Tools** `--(MarketMaterialRateEntity, ArtisanServiceEntity, SellerProductEntity, ToolListingEntity)-->` **M1, M5**
- **M5 Client Ops** `--(ProjectEntity, CustomerProfileEntity, QuotationEntity summaries)-->` **M1, M3**
- **M1 Calculator** `--(QuotationWithDetails, QuoteStageEntity, QuotationItemEntity, blockSummaryJson)-->` **M3**

**Blast radius (highest → lowest):** `M6 > M4 > M2 > M5 > M1 > M3`.
Shared database/DTO/auth/worker/build-config changes can cascade across Android, SQL, Cloudflare, and Web. Inspect callers across the entire codebase via `grep` before modifying M6 or M4 contracts.

---

## 3. The Ten Steps

### Step 1 — Understand & Map
- Restate the exact goal and constraints in one clear sentence.
- Classify risk: **Low**, **Standard**, or **High**.
- Identify **Primary module** + **Secondary modules** using §1 and §2.

### Step 2 — Read
- Read `/AGENTS.md` (if not already read this session) and **read the full `module-*.md`** for the primary module and every secondary module.
- Read the exact source files around every edit target (`view_file` without truncation when possible).

### Step 3 — Check History
- Check the Change Register and **Protected Fixes** in the mapped `module-*.md` files.
- If a `.git` repository exists, inspect recent commits (`git log -n 15 --oneline`).
- Search for active markers (`grep -rInE "TODO|FIXME|XXX|HACK" app/src website supabase scripts`).
- Read the existing tests for the target module(s) in `app/src/test/java/com/example/`.

### Step 4 — Dissect Prior Work
If any previous fix or related mechanism exists:
- **Where**: exact file paths, classes, and functions.
- **How**: data flow from UI → ViewModel → Repository → Room/Supabase/Turso/R2/Web.
- **Strengths**: what worked and should be kept (`Protected Fixes`).
- **Weaknesses**: gaps, stale caches, parameter mismatches, missing `RUNTIME_FILES` in `build-config.mjs`, or edge cases.

### Step 5 — Verify the Last Fix
Check whether previous work on this area was marked `Worked`, `Partial`, or `Failed` against the actual code currently on disk and test results. Never treat an unverified memory claim as passing.

### Step 6 — Research
- Consult official Android / Kotlin / Jetpack Compose / Supabase / PostgREST / Cloudflare / Google Play documentation or `search_web` when integrating APIs, RPC parameter matching, `PdfDocument`, `PdfRenderer`, SEO structured data, or Nigerian construction sizing norms.
- Record every source URL and verification date in the mapped `module-*.md` file.

### Step 7 — Fix Without Regressions
- Re-read the target file sections before editing.
- Keep edits scoped cleanly to the task; preserve all `testTag` attributes, Hard Preservation Boundaries (§0.5), and Protected Fixes.
- **When creating any new file** (Kotlin source, test, SQL script, JS module, Gradle config, or helper script), **ensure the new file immediately carries the top-of-file commented instruction** (§9) directing agents to read `/AGENTS.md` and mapped `module-*.md` knowledge files before making fixes or modifications.
- Keep Kotlin compiling cleanly, pure-JVM tests passing, and Web JS passing `node --check` + `node website/build-config.mjs --dist`.

### Step 8 — Document
- Update the mapped `module-*.md` file(s):
  - **Change Register**: Date, prompt/summary, files changed, root cause, **Verdict** (`Worked`, `Partial`, `Failed`).
  - **Impact Notes** if secondary modules, Supabase SQL signatures, or Web `RUNTIME_FILES` changed.
  - **Protected Fixes** table for verified working fixes.

### Step 9 — Report
Output the concise user-facing verification report strictly between `<I>` and `<I/>` (§4).

### Step 10 — Pre-Check Verification Gate
Before writing the final `<I>...</I/>` output, confirm:
1. All mapped existing files AND any newly created files carry the `// AGENT PROTOCOL:` (or language-appropriate) top-of-file directive and are consistent with `module-*.md`.
2. `./gradlew` / `compile_applet` succeeded and unit tests ran after the final edit.
3. For Web/Worker edits: `node --check` passed on every modified `.js` file, zero executable `innerHTML` / `outerHTML` / `document.write` sinks exist, and `node website/build-config.mjs --dist` emitted all runtime files (incl. `growth.js`, `robots.txt`, `sitemap.xml`).
4. For Android Play Store / Policy edits: zero prohibited permissions (`READ_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`, `ACCESS_BACKGROUND_LOCATION`), zero 3P ad SDKs, `app_name` ≤ 30 chars, custom adaptive **SiteSabi** architectural `S`-ribbon icon configured with sampled `#0C5939` background, and backup rules exclude `quoteridge_session`.
5. All `Protected Fixes` remained intact and no secrets/passwords/tokens were printed or hardcoded.
6. **Red Team / Blue Team Gate (§10)** passed across SQL/RLS/RPCs, Cloudflare workers, Web PWA, and Android manifest/backup rules, including smart compatible-device PWA install popup (not cluttering the top bar) and `About Us` top-bar access.
7. **Distinctive UI Gate (§11)** verified: SiteSabi keeps its unmistakable Nigerian architectural blueprint/drafting identity (`#0C5939`, `#E5A93C`, `#F4F2EC`, `tabular-nums`, crisp corner registration rules) with zero generic purple/gray AI templates.

---

## 4. Final Report Contract (`<I>` ... `<I/>`)

Every response after completing work on SiteSabi must be wrapped cleanly between `<I>` and `<I/>` using this structure:

```text
<I>
Goal: <one sentence>
Module: Primary = M<n> (<name>) | Secondary = M<k> (<name>) | Risk = <Low/Standard/High>

1. Understand & Map: ...
2. Read: ...
3. Check History: ...
4. Dissect Prior Work: ...
5. Verify Last Fix: ...
6. Research: ...
7. Fix Without Regressions: ...
8. Document: ...
9. Build & Tests: ...
10. Gate Check: ...

Modified Files:
- path/to/file — concise change summary

Regression Check:
- Protected Fix status + pure-JVM test result
<I/>
```

Rules:
- Only cite file paths, function names, test names, and command outputs actually observed in the current session.
- If a step is `N/A`, include a short factual reason.

---

## 5. Knowledge Files & Protected Fixes

Each of `module-1-quoting-calculator.md` through `module-6-platform-room-supabase.md` maintains:
1. **Architecture & Key Entrypoints**
2. **Invariants & Business Rules**
3. **Change Register** (`YYYY-MM-DD | Fix | Files | Root Cause | Verdict`)
4. **Impact & Cross-Module Contracts**
5. **Research Notes** (with URLs & dates)
6. **Protected Fixes** (behaviours verified as `Worked` that future sessions must explicitly re-verify if adjacent code changes).

---

## 6. Destructive-Action & Domain Integrity Rules

Never ship silent corruption or regressions in high-risk paths:
1. **Auth, Admin Governance & First-Time Setup (M4)**:
   - Never expose plaintext passwords, `passwordHash`, `service_role` JWTs, or `sessionToken` in logs, Room tables outside `SessionPreferences`, `config.js`, UI text, or docs.
   - Never allow anonymous/unauthenticated bypass when the backend has `0` admins or when an admin exists; first-run Owner creation (`0` admins) and Login (`>= 1` admin) are strictly mutually exclusive UI states.
   - Multi-device subscription expiry (`subscription_end_epoch`), quote limits (`max_quotes`), and device limits (`max_devices`) must be enforced server-side in Supabase RPCs (`login_user`, `consume_quote_quota`, `validate_user_session`, `increment_my_quote_usage`) without double-counting offline buffered quotes.
2. **1-Month Trial, Freemium Auto-Fallback & Blurred Samples (M4/M5/M6)**:
   - All new users receive **1 month (30 days)** free access with paid features unlocked.
   - On trial end, expiry, or quota limit hit (non-suspended, non-clock-tampered), users **auto-fall back to Forever Free (Freemium)** instead of being hard-locked out of their account.
   - On Freemium: **Display Picture stays visible & sharp WITHOUT the Edit DP button**; **all previously uploaded portfolio/work sample images remain stored and visible with a BLUR overlay** pending renewal.
   - Direct communication uses **WhatsApp / Call only** (contextual pre-filled messages, zero instant-reply chats).
3. **Pricing & Quantities (M1/M2)**:
   - Centerline trench digging (`totalLengthMeters * pricePerMeter`) and stage-by-stage BOQ subtotals must remain consistent across UI preview, Room persistence, and `QuotePdfGenerator`.
   - Maintain clear separation between **`FULL_SUPPLY_AND_WORK`** (Materials + Labor), **`LABOR_ONLY`** (materials subtotal `= 0.0`, client-supplied checklist intact), and **`MATERIALS_ONLY`** (labor fee `= 0.0`, zero labor rows).
4. **PDF Fidelity (M3)**:
   - Render Artisan/Site Engineer personal business branding on PDFs (never the App Owner admin branding unless explicitly owned).
   - Stage titles must appear strictly **above** their respective tables, with zero literal `[]` checkbox artifacts.
5. **Web Security & Play Store Compliance (M6)**:
   - Zero executable `innerHTML`, `outerHTML`, or `document.write` sinks in `website/*.js` or `cloudflare-r2-worker/*.js`.
   - Never expose `SUPABASE_SERVICE_ROLE_KEY`, R2 secret keys, or Cloudinary API secrets in client code or `config.js` (`build-config.mjs` enforces `assertNotServiceRoleKey`).
   - Play Store / Creator Program: foreground location only, zero-permission Photo Picker only, zero prohibited media/storage permissions, zero 3P ad SDKs, `backup_rules.xml` & `data_extraction_rules.xml` exclude `quoteridge_session`.
6. **Media Storage Split (M6)**:
   - **Cloudflare R2** stores shops, sellers, artisans, engineers, products, tools, work **samples**, and **team** portraits.
   - **Cloudinary Free** stores Admin-managed **advert banners** only.

---

## 7. Verification Commands (Workspace Environment)

The cloud build container runs offline during verification. Robolectric tests may attempt external Maven downloads and fail offline, whereas **pure-JVM unit tests run cleanly and fast**:

- **Compile Kotlin**: `compile_applet` tool (or `./gradlew :app:compileDebugKotlin`)
- **Run Pure-JVM Unit Tests**:
  ```bash
  ./gradlew :app:testDebugUnitTest \
    --tests com.example.QuotationCalculatorTest \
    --tests com.example.MaterialQuantityEstimatorTest \
    --tests com.example.AdminDashboardLogicTest \
    --tests com.example.DirectoryRatingLogicTest \
    --tests com.example.ToolListingLogicTest \
    --tests com.example.SiteSabiTierAdvertTest \
    --tests com.example.SiteSabiGrowthLogicTest \
    --tests com.example.SupabaseRpcSerializationTest \
    --tests com.example.ExampleUnitTest
  ```
- **Verify Web PWA & Worker Bundle**:
  ```bash
  node --check website/growth.js && node --check website/app.js && \
    node --check website/portal.js && node --check website/sw.js && \
    node --check website/r2-media.js && node --check cloudflare-r2-worker/worker.js && \
    node website/build-config.mjs --dist
  ```
- **Pre-push convenience script**: `scripts/setup_team.sh`

---

## 8. Supabase SQL, SEO & Schema Sync

- `/supabase/schema.sql` is idempotent and must be executed in the Supabase SQL Editor whenever RPC signatures, table columns, or RLS policies change (currently **16 tables, 59 RPCs, Sections 1–24**).
- **PostgREST RPC Matching Rule (PGRST202)**: PostgREST resolves RPC overloads strictly by matching JSON body parameter names (`p_*`) to SQL function argument names. When adding optional parameters to SQL RPCs (`login_user`, `bootstrap_first_admin`), provide backward-compatible fallback parameter maps in `SupabaseApi.kt` / `AuthRepository.kt` until all deployments re-run `supabase/schema.sql`.
- **Web Deploy & SEO Checklist**: Every runtime file added to `website/` MUST be registered in **both** `website/sw.js` (`APP_SHELL`) **and** `website/build-config.mjs` (`RUNTIME_FILES`), alongside `robots.txt`, `sitemap.xml`, Open Graph (`og-image.png`), Twitter Card, and JSON-LD structured data in `website/index.html`.

---

## 9. Top-of-File Agent Directive

Every existing AND **newly created** functional source, schema, build/team script, and test file must carry the Agent Protocol commented instruction at the very top of the file (above `package ...` in Kotlin files, line 1 in SQL/PowerShell/Gradle/HTML/YAML/TOML files, or immediately below `#!/usr/bin/env bash` in shell scripts), directing agents to read `/AGENTS.md` and mapped `module-*.md` knowledge files before making fixes or modifications:

```kotlin
// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
```

> **New File Creation Rule:** Whenever creating a new file in this repository, you MUST insert this exact top-of-file commented directive before writing any declarations or code, and register the new file under the appropriate `module-*.md` §1 Scope & Ownership table.

---

## 10. Red Team / Blue Team Security Check Protocol

Every Standard/High-risk change and every pre-release audit MUST run both adversarial (**Red Team**) and defensive (**Blue Team**) checks before marking work complete:

### Red Team (Attacker Perspective — Try to Break It)
1. **Auth & Privilege Escalation**: Can a guest or `FREE` user invoke Admin RPCs, spoof `role`, tamper with `plan_tier`/`subscription_end`, bypass the **30-day (1-month) trial → Freemium fallback**, or upload media without an active paid/trial session?
2. **Secret & Key Exposure**: Are any `service_role` JWTs, `sb_secret_` keys, `TURSO_AUTH_TOKEN`, R2 secret keys, API tokens, or `password_hash`/`salt` values committed, logged, echoed in `config.js`, persisted in `localStorage`, or returned in HTTP 500 error strings?
3. **Injection & Unsafe Rendering**: Can untrusted text execute scripts via `innerHTML`/`outerHTML`/`document.write`, `eval`, or `javascript:`/`data:` URLs? Does any SQL/libSQL query concatenate raw user input instead of using parameterized bindings?
4. **File Upload & Path Traversal**: Can an attacker upload a spoofed SVG/HTML file by faking `Content-Type: image/png` on the R2 worker, inject `../` or `%2e%2e` into object keys, or write to restricted folders (`adverts` belong on Cloudinary only)?
5. **Transport, CORS & Browser Hardening**: Are plaintext `http://` URLs rejected in production? Does CORS avoid reflecting untrusted origins on authenticated worker endpoints? Are `Content-Security-Policy`, `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy`, and `Strict-Transport-Security` enforced?
6. **Mobile Storage & Permissions**: Are `quoteridge_session` tokens excluded from Android cloud backups & device transfers? Are banned/unnecessary permissions absent from `AndroidManifest.xml`? Is `FileProvider` scoped strictly to `quotes/` and non-exported?

### Blue Team (Defender Perspective — Enforce & Verify)
1. **Database Defense**: Every table in `supabase/schema.sql` MUST enable Row Level Security with direct table access revoked from `anon`/`authenticated`; every `SECURITY DEFINER` function MUST pin `set search_path = public, extensions` and re-verify session token + role server-side.
2. **Worker Defense**:
   - `cloudflare-r2-worker/worker.js`: verify real image magic bytes (JPEG/PNG/WebP), sanitize `userId` in keys, validate `GET`/`HEAD` keys against `ALLOWED_FOLDERS` and block traversal sequences, emit `X-Content-Type-Options: nosniff`.
   - `cloudflare-turso-worker/worker.js`: enforce the exact **30-day** trial window (never 60 days), require `https://` for image URLs, enforce role checks on `DELETE`, return generic 500 errors (no stack/SQL leakage), and reject `sb_secret_`/`service_role` keys.
   - `website/worker.js`: allow `GET`/`HEAD` only on `/config.js`, validate URL env vars against `javascript:`/`data:`, block forbidden server keys, emit `no-store` + security headers.
3. **Client Defense**: Zero executable `innerHTML`/`outerHTML`/`document.write`, strip `password_hash`/`salt` before storing session summaries, gate PWA install prompts cleanly behind device compatibility (`beforeinstallprompt` or non-standalone iOS Safari), and verify **all checks** with automated script assertions before reporting.
4. **External Follow-Up**: When a user pastes any cloud API token, key, or password in chat, never commit it and remind them to rotate it in the provider dashboard.

---

## 11. Distinctive SiteSabi UI & Anti-Generic Aesthetic Protocol

SiteSabi MUST look unmistakably like a **purpose-built Nigerian construction, surveying, and materials-trading platform** — never like a generic AI-generated template (no purple-on-white gradients, no flat sterile gray card lists, no unstyled default buttons):

1. **Signature Identity — Architectural Blueprint & Drafting Studio**:
   - **Core Palette**: Deep Brand Emerald **`#0C5939`** (structural trust), Cast Brass Gold **`#E5A93C`** (craftsmanship & verified highlights), Warm Limestone Drafting Paper **`#F4F2EC`** (light canvas), Terracotta **`#B84528`** (alerts/accents), Deep Obsidian Workshop **`#0B120F`** (dark mode).
   - **Texture & Depth**: Ultra-subtle architectural blueprint grid hairlines (`rgba(12, 89, 57, 0.045)`) on Web body/backdrops and Android `AmbientGlassBackdrop`, paired with frosted translucent glass surfaces and crisp directional specular borders.
   - **Typography & Numerals**: Use `font-variant-numeric: tabular-nums` on every Naira (`₦`) price, distance, metric, and rating so columns align like an engineering BOQ sheet. Use crisp uppercase section indices (`01`, `02`, `03`…) with wide letter-spacing above headlines.
   - **Architectural Detailing**: Asymmetric top-edge accent bars, subtle drafting corner ticks on executive/featured panels, and generous editorial whitespace.
2. **PWA Chrome Discipline**:
   - Keep the **top header clean and trustworthy**: include **`About Us`**, `Rate Name`, `Sign In`, and live connection status.
   - **Do NOT permanently park an Install button in the top bar.** Show the sleek floating **`#pwaInstallPopup`** install card ONLY when the browser/device is compatible (`beforeinstallprompt` on Android/Chromium desktop, or non-standalone iOS Safari) and dismissible per session.
3. **Currency & Domain Authenticity**:
   - Every showcase preview, BOQ mockup, price, and marketing figure MUST use **Nigerian Naira (`₦`)** and authentic Nigerian states, LGAs, markets, and trades (never `$` dollar placeholders).
4. **Accessibility & Touch Ergonomics**:
   - Maintain `48.dp` minimum touch targets on Android and `>= 44px` interactive controls on Web, crisp high-contrast ink on limestone/emerald surfaces, and smooth spring/staggered motion under 450ms.

---

## 12. Proactive Self-Upgrading Audit & Continuous Improvement Protocol

Every audit cycle MUST go beyond repeating previously run checks. Before finishing any Standard/High-risk task or full audit, agents MUST proactively look for **new, uncovered failure classes**, merge them into the standing audit suite, fix every real gap found, and upgrade `/AGENTS.md` when a durable protocol improvement is discovered — **without removing any previous §0–§11 protocol** and without waiting to be asked.

### Mandatory Merged Audit Matrix (Run Together)
1. **Asset, SW Cache & Runtime Parity**: Verify every `website/sw.js` `APP_SHELL` file exists in `website/dist/`, every `build-config.mjs` `RUNTIME_FILES` source exists, zero broken `./assets/` or `./icons/` references exist in HTML/CSS/JS, and zero orphaned image assets clutter `website/assets/`.
2. **RPC Parameter-Name & Column-Name Parity**: Never check RPC *function names* alone. Extract every `p_*` key sent by Web `callRpc(...)` and Kotlin `@Json(name = "p_*")` DTOs and verify every key exists in the matching `supabase/schema.sql` function signature (preventing silent PostgREST `PGRST202` errors), AND verify read views consume canonical SQL column names (`hero_headline`, `benefits_text`, `scope_type`, `description`, `official_whatsapp`, etc.).
3. **Room Migration Continuity Chain**: Parse every `Migration(a, b)` in `AppDatabase.kt` and assert an unbroken step-by-step chain from `3→4` through `(v-1)→v` with zero gaps.
4. **Cross-Platform Business-Rule Drift**: Confirm identical single-source constants across Android, Web, SQL, and Workers (`TRIAL_DAYS = 30`, `07043979846` WhatsApp, `07019923947` Call, 3 quote modes `FULL_SUPPLY_AND_WORK` / `LABOR_ONLY` / `MATERIALS_ONLY`, brand emerald `#0C5939` & brass `#E5A93C`, and legacy wire tokens `SERVICE_PLACE` / `MATERIALS_PLACE`).
5. **Accessibility, WCAG Contrast & Dead-Control Check**: Verify WCAG AA contrast (`>= 4.5:1`) on primary palette combinations, flag any empty `onClick = {}` interactive chip/button stubs in Compose, confirm `testTag` / `contentDescription` / `aria-label` presence, and prefer non-blocking inline toasts over `window.alert(...)` on Web.
6. **Direct CSS Usage & Hygiene Check**: Verify balanced CSS braces, **0** undefined or ancestor-only utility classes across `website/*.js` (`.action-row`, `.input`, `.field-label`, `.btn-outline`, etc.), **0** `TODO`/`FIXME`/`HACK`/`XXX` markers, **0** `.env` files inside `website/dist/`, and **0** leaked secrets or tokens.

### Continuous Self-Upgrade Rule
- Whenever a task exposes a bug or blind spot that existing checks missed (e.g., RPC parameter mismatches, unstyled missing utility classes, empty `onClick = {}` chips, or unreferenced assets), the agent MUST:
  1. Fix the root cause cleanly across all affected platforms (Web + Android + SQL/Workers where applicable).
  2. Add that new check permanently to §12 (and the mapped `module-*.md` file).
  3. Record the finding, root cause, and verification result in the module Change Register before reporting.

