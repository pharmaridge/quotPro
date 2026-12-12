# Quote Ridge — Agent Operating Protocol

> **ZERO-STEP REQUIREMENT**: As an AI Agent, you MUST read this file in its entirety (plus the mapped `module-*.md` knowledge file(s)) before executing code modifications, answering architectural prompts, or running fixes in a new session. This protocol is the permanent anchor for all Quote Ridge workspace operations.

Mandatory. This protocol governs every task on the **Quote Ridge** Android codebase and must be followed before any work begins.

**The cycle:** Understand and map → Read → Check history → Dissect prior work → Verify the last fix → Research (current standards first) → Fix without regressions → Document → Report between `<I>` and `<I/>`.

---

## 0. Operating Rules

1. **Every step, every task.** All ten steps in §3 apply to every prompt. Depth scales with risk; the steps do not.
   - **Low risk** (copy, spacing, labels, comments): one line per step.
   - **Standard** (new UI screen polish, single-module feature, unit test additions): the full §3 depth.
   - **High risk** (BOQ/Naira calculations, multi-stage totals, PBKDF2/session tokens/auth gates, subscription quotas & multi-device limits, Room migrations, Supabase `SECURITY DEFINER` RPCs): full depth, explicit regression checks, and the destructive-action rules in §6.
2. **N/A needs a reason.** Mark a step `N/A` only when it genuinely cannot apply (e.g., no prior fix exists on a greenfield capability; a read-only question requires no code edits), and state why in the report.
3. **Never edit from recall.** Always `view_file` the relevant `module-*.md` file(s) and exact Kotlin/SQL target lines before editing. This protects against a thin or reset context window.
4. **Ask only when it matters.** If an ambiguity would alter the target module, break Supabase schema parity, or put pricing/auth data at risk, ask one focused question. Otherwise state your assumption clearly and continue.

**Terms.**
- **Primary module**: the owner of the behaviour being changed.
- **Secondary modules**: modules linked to it by the §2 dependency matrix.
- **Previous fix**: the latest change addressing the same issue, recorded in the module Change Register or recent test coverage.
- **Protected Fix**: a recorded fix whose Verdict is `Worked`; its behaviour must never regress (§5).

---

## 1. The Six Modules of Quote Ridge

Quote Ridge is a Nigerian construction, artisan, and engineering quotation platform built in **Kotlin + Jetpack Compose (Material 3)** with **Room (`version = 10`)**, **DataStore (`SessionPreferences`)**, Android native **`PdfDocument` / `PrintManager`**, and **Supabase PostgreSQL `SECURITY DEFINER` RPCs (Retrofit/Moshi)**.

### Quick Map (Use for Step 2)

| # | Module | Typical Triggers in a Prompt | Knowledge File |
|---|---|---|---|
| **M1** | Quoting & BOQ Calculator ("Front Office") | quotes, stages, labor-only, centerline trenches, blocks/damages, aluminum, welding, blockwork, roofing, electrical, plumbing, solar, tiling, P.O.P., maintenance, worker days, geometry dimensions | `/module-1-quoting-calculator.md` |
| **M2** | Market Catalog, Services & Rates ("Warehouse") | Nigerian market prices, catalog rates, artisan/engineer service presets, seeding, unit prices, rate overrides | `/module-2-catalog-rates-services.md` |
| **M3** | Quotation PDF & Print Reporting ("Back Office") | PDF layout, A4 pagination, PrintManager, Share FileProvider, monochrome slate styling, stage subtotals, status chips, Naira formatting | `/module-3-pdf-reporting.md` |
| **M4** | Auth, Admin, Subscriptions & Devices ("Governance") | first-run owner setup, login, `login_user`, `bootstrap_first_admin`, PBKDF2, password visibility toggle, admin password reset, active/suspended switches, expiry dates, quote limits, device limits | `/module-4-auth-admin-subscriptions.md` |
| **M5** | Projects & Client Directory ("Client Ops") | dashboard, projects, client profiles, customer linking, search, pagination, trade filters, quote cloning | `/module-5-projects-clients.md` |
| **M6** | Platform, Room & Supabase Sync ("Infrastructure") | Room DB, DAOs, migrations, DataStore, offline quote counter buffer, multi-device quota sync, Retrofit/Moshi, `supabase/schema.sql`, `MainActivity`, theming, reusable UI components | `/module-6-platform-room-supabase.md` |

### Detailed File Ownership

- **M1 (`com.example.domain.*`, `ui.viewmodel.QuoteViewModel`, `QuoteBuilderScreen.kt`, `TradeConfigSections.kt`)**:
  - `domain/model/TradeModels.kt` — `TradeType` (10 verticals: Aluminum, Welding, Blockwork, Iron Bending, Roofing & Wood / Concrete Formwork, Electrical, Plumbing, Solar, Tiling, P.O.P.), `QuoteExecutionMode` (Materials + Labor, Labor), `QuoteWorkCategory` (Construction, Maintenance), vertical inputs & configs, `MaintenanceCatalog`.
  - `domain/model/GeometryQuantityModels.kt` — pure geometric/quantity results for Blockwork, Iron Bending, Roofing & Wood (incl. Concrete Formwork), Aluminum, Welding, Electrical, Plumbing, Solar, Tiling, and P.O.P.
  - `domain/calculator/QuotationCalculator.kt` — deterministic stage-by-stage BOQ builder across all 10 verticals, Labor-Only, and Maintenance workflows (`Materials + Labor` & `Labor Only`).
  - `domain/calculator/MaterialQuantityEstimator.kt` — Nigerian quantity estimators (centerline foundation diggers per linear meter, concrete footing mixes, 5"/6"/9" sandcrete blocks with `(+/-)` damage buffers, cement/sharp sand/granite, BS 4449 `D²/162` Y8/Y10/Y12/Y16/Y20 rebar cages & stirrups, `1×12` / `18mm Marine Board` concrete formwork boxing & shoring props, cables/breakers, PPR/PVC runs, PV arrays/inverters/LiFePO4 banks, porcelain/ceramic tile cartons + adhesive/screed, POP casting powder/filasse/gypsum boards).
  - `ui/viewmodel/QuoteViewModel.kt`, `ui/screens/QuoteBuilderScreen.kt`, `ui/screens/TradeConfigSections.kt`.

- **M2 (`MarketRatesScreen.kt`, Catalog & Service DAOs)**:
  - `ui/screens/MarketRatesScreen.kt`
  - `data/local/AppDatabase.kt` (`ensureSeededCatalog`)
  - `data/local/QuotationDao.kt` (material/rate catalog queries & updates)
  - `data/local/ArtisanServiceDao.kt` (vertical maintenance/extra site services).

- **M3 (`pdf.*`, `QuoteDetailScreen.kt`, `Formatters.kt`)**:
  - `pdf/QuotePdfGenerator.kt` — A4 multi-page `PdfDocument`, restrained monochrome slate palette, stage titles rendered strictly above each table, zero `[]` brackets, FileProvider URI sharing.
  - `pdf/QuotationPdfPrintService.kt` — `PrintDocumentAdapter` integration.
  - `ui/screens/QuoteDetailScreen.kt` — native `PdfRenderer` preview, inline item/notes edits, status progression (`DRAFT` / `SENT` / `APPROVED`).
  - `util/Formatters.kt` & `res/xml/file_paths.xml`.

- **M4 (`Auth*`, `Admin*`, `ProfileSettingsScreen.kt`)**:
  - `ui/screens/AuthScreens.kt` — Exclusive First-Run App Owner Setup vs. Sign-In gate, Supabase schema diagnostics, `PasswordOutlinedTextField`.
  - `ui/viewmodel/AuthViewModel.kt` — `AuthUiState`, initial owner check, session refresh, admin CRUD, password resets, device revocations.
  - `data/repository/AuthRepository.kt` — Server-first `has_any_admin` + `login_user` RPC (with backward-compatible param fallback), `bootstrap_first_admin` fallback, session validation, admin quota/expiry management.
  - `ui/screens/AdminUsersScreen.kt`, `ui/screens/AdminDashboardCards.kt`, `ui/screens/AdminUserDialogs.kt`, `ui/screens/ProfileSettingsScreen.kt`.

- **M5 (`DashboardScreen.kt`, `ProjectAndClientDialogs.kt`, `ProjectDao.kt`, `CustomerProfileDao.kt`, `Pagination.kt`)**:
  - `ui/screens/DashboardScreen.kt` — overview cards, quota/expiry warning banners, project hub, paginated quotation history (`PAGE_SIZE = 10`).
  - `ui/screens/ProjectAndClientDialogs.kt` — Room project & client CRUD dialogs.
  - `data/local/ProjectDao.kt`, `data/local/CustomerProfileDao.kt`, `util/Pagination.kt`.

- **M6 (`MainActivity.kt`, `AppDatabase.kt`, `Entities.kt`, `SessionPreferences.kt`, `Supabase*`, `QuotationRepository.kt`, `supabase/schema.sql`, `ui/theme/*`, `ui/components/*`)**:
  - `MainActivity.kt` — root navigation state (`Screen`), `BackHandler`, offline/quota enforcement dialog triggers, theme mode wiring.
  - `data/local/Entities.kt` & `AppDatabase.kt` (`version = 10`, `MIGRATION_3_4` through `MIGRATION_9_10`, `fallbackToDestructiveMigration`).
  - `data/local/SessionPreferences.kt` — `user_id`, `session_token`, `is_admin`, `quotes_used`, `pending_offline_quote_count`, `admin_setup_completed`, `dark_theme`.
  - `data/remote/SupabaseApi.kt`, `data/remote/SupabaseClient.kt`, `data/remote/SupabaseModels.kt`.
  - `data/repository/QuotationRepository.kt` — transactional Room persistence + server quota consumption (`consume_quote_quota`) + offline delta buffer sync.
  - `/supabase/schema.sql` — authoritative PostgreSQL tables, indexes, RLS lockdowns, and `SECURITY DEFINER` RPCs.
  - `ui/theme/*`, `ui/components/CommonComponents.kt`.

---

## 2. Dependencies & Blast Radius

`A --> B` means **B depends on A**.

- **M6 Infrastructure** `==> all modules (M1..M5)` (Room entities/DAOs, DataStore `SessionPreferences`, Retrofit/Moshi RPC contracts, `MainActivity`, `Theme.kt`)
- **M4 Governance** `--(UserSession, enabledTrades, maxQuotes, quotesUsed, maxDevices, subscriptionEndEpoch)-->` **M1, M2, M3, M5**
- **M2 Catalog/Rates** `--(MarketMaterialRateEntity, ArtisanServiceEntity)-->` **M1** (unit prices fed into `QuotationCalculator`)
- **M5 Client Ops** `--(ProjectEntity, CustomerProfileEntity, QuotationEntity summaries)-->` **M1, M3** (linking project/client headers onto quotes and PDFs)
- **M1 Calculator** `--(QuotationWithDetails, QuoteStageEntity, QuotationItemEntity, blockSummaryJson)-->` **M3** (PDF rendering and detail review)

**Blast radius (highest → lowest):** `M6 > M4 > M2 > M5 > M1 > M3`.
Shared database/DTO/auth changes can cascade across all upper layers. Inspect callers across the entire codebase via `grep` before modifying M6 or M4 contracts.

---

## 3. The Ten Steps

### Step 1 — Understand & Map
- Restate the exact goal and constraints in one clear sentence.
- Classify risk: **Low**, **Standard**, or **High**.
- Identify **Primary module** + **Secondary modules** using §1 and §2.

### Step 2 — Read
- Read `/agent.md` (if not already read this session) and **read the full `module-*.md`** for the primary module and every secondary module.
- Read the exact source files around every edit target (`view_file` without truncation when possible).

### Step 3 — Check History
- Check the Change Register and **Protected Fixes** in the mapped `module-*.md` files.
- If a `.git` repository exists, inspect recent commits (`git log -n 15 --oneline`).
- Search for active markers (`grep -rInE "TODO|FIXME|XXX|HACK" app/src supabase scripts`).
- Read the existing tests for the target module(s) in `app/src/test/java/com/example/`.

### Step 4 — Dissect Prior Work
If any previous fix or related mechanism exists:
- **Where**: exact file paths, classes, and functions.
- **How**: data flow from UI → ViewModel → Repository → Room/Supabase.
- **Strengths**: what worked and should be kept (`Protected Fixes`).
- **Weaknesses**: gaps, stale caches, parameter mismatches, or edge cases.

### Step 5 — Verify the Last Fix
Check whether previous work on this area was marked `Worked`, `Partial`, or `Failed` against the actual code currently on disk and test results. Never treat an unverified memory claim as passing.

### Step 6 — Research
- Consult official Android / Kotlin / Jetpack Compose / Supabase / PostgREST documentation or `search_web` when integrating APIs, RPC parameter matching, `PdfDocument`, `PdfRenderer`, or Nigerian construction/electrical/plumbing/solar sizing norms.
- Record every source URL and verification date in the mapped `module-*.md` file.

### Step 7 — Fix Without Regressions
- Re-read the target file sections before editing.
- Keep edits scoped cleanly to the task; preserve all `testTag` attributes and Protected Fixes.
- **When creating any new file** (Kotlin source, test, SQL script, Gradle config, or helper script), **ensure the new file immediately carries the top-of-file commented instruction** (§9) directing agents to read `/agent.md` and mapped `module-*.md` knowledge files before making fixes or modifications.
- Make sure Kotlin compiles cleanly and pure-JVM tests pass.

### Step 8 — Document
- Update the mapped `module-*.md` file(s):
  - **Change Register**: Date, prompt/summary, files changed, root cause, **Verdict** (`Worked`, `Partial`, `Failed`).
  - **Impact Notes** if secondary modules or Supabase SQL signatures changed.
  - **Protected Fixes** table for verified working fixes.

### Step 9 — Report
Output the concise user-facing verification report strictly between `<I>` and `<I/>` (§4).

### Step 10 — Pre-Check Verification Gate
Before writing the final `<I>...</I/>` output, confirm:
1. All mapped existing files AND any newly created files carry the `// AGENT PROTOCOL:` (or language-appropriate) top-of-file directive and are consistent with `module-*.md`.
2. `./gradlew` / `gradle` compilation succeeded and unit tests ran after the final edit.
3. All `Protected Fixes` remained intact and no secrets/passwords/tokens were printed or hardcoded.

---

## 4. Final Report Contract (`<I>` ... `<I/>`)

Every response after completing work on Quote Ridge must be wrapped cleanly between `<I>` and `<I/>` using this structure:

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
1. **Auth & Admin Governance (M4)**:
   - Never expose plaintext passwords, `passwordHash`, or `sessionToken` in logs, Room tables outside `SessionPreferences`, UI text, or docs.
   - Never allow anonymous/unauthenticated bypass when the backend has `0` admins or when an admin exists; first-run Owner creation (`0` admins) and Login (`>= 1` admin) are strictly mutually exclusive UI states.
   - Multi-device subscription expiry (`subscription_end_epoch`), quote limits (`max_quotes`), and device limits (`max_devices`) must be enforced server-side in Supabase RPCs (`login_user`, `consume_quote_quota`, `validate_user_session`) without double-counting offline buffered quotes.
2. **Pricing & Quantities (M1/M2)**:
   - Centerline trench digging (`totalLengthMeters * pricePerMeter`) and stage-by-stage BOQ subtotals must remain consistent across UI preview, Room persistence, and `QuotePdfGenerator`.
   - Maintain clear separation between `MATERIALS_AND_LABOR` and `LABOR_ONLY` execution modes (materials subtotal `= 0.0` in labor-only mode; client-supplied material checklist intact).
3. **PDF Fidelity (M3)**:
   - Render Artisan/Site Engineer personal business branding on PDFs (never the App Owner admin branding unless explicitly owned).
   - Stage titles must appear strictly **above** their respective tables, with zero literal `[]` checkbox artifacts.

---

## 7. Verification Commands (Workspace Environment)

The cloud build container runs offline during verification. Robolectric tests attempt external Maven downloads and fail offline, whereas **pure-JVM unit tests run cleanly and fast**:

- **Compile Kotlin**: `compile_applet` tool (or `./gradlew :app:compileDebugKotlin`)
- **Run Pure-JVM Unit Tests**:
  ```bash
  gradle :app:testDebugUnitTest \
    --tests com.example.QuotationCalculatorTest \
    --tests com.example.MaterialQuantityEstimatorTest \
    --tests com.example.AdminDashboardLogicTest \
    --tests com.example.SupabaseRpcSerializationTest \
    --tests com.example.ExampleUnitTest
  ```
- **Pre-push convenience script**: `scripts/setup_team.sh`

---

## 8. Supabase SQL & Schema Sync

- `/supabase/schema.sql` is idempotent and must be executed in the Supabase SQL Editor whenever RPC signatures, table columns, or RLS policies change.
- **PostgREST RPC Matching Rule (PGRST202)**: PostgREST resolves RPC overloads strictly by matching JSON body parameter names (`p_*`) to SQL function argument names. When adding optional parameters to SQL RPCs (`login_user`, `bootstrap_first_admin`), provide backward-compatible fallback parameter maps in `SupabaseApi.kt` / `AuthRepository.kt` until all deployments re-run `supabase/schema.sql`.

---

## 9. Top-of-File Agent Directive

Every existing AND **newly created** functional source, schema, build/team script, and test file must carry the Agent Protocol commented instruction at the very top of the file (above `package ...` in Kotlin files, line 1 in SQL/PowerShell/Gradle files, or immediately below `#!/usr/bin/env bash` in shell scripts), directing agents to read `/agent.md` and mapped `module-*.md` knowledge files before making fixes or modifications:

```kotlin
// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
```

> **New File Creation Rule:** Whenever creating a new file in this repository, you MUST insert this exact top-of-file commented directive before writing any declarations or code, and register the new file under the appropriate `module-*.md` §1 Scope & Ownership table.
