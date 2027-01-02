# SiteSabi — Staged Security, UI/UX & Engineering Design Standards

> **AGENT PROTOCOL**: Read `/AGENTS.md` and mapped `module-*.md` knowledge files alongside this staged blueprint before applying or extending any stage.
> **Zero-Dependency Mandate**: Every pattern below MUST be replicated using **pure Kotlin / Jetpack Compose stdlib** on Android and **pure Vanilla JavaScript / Web Platform APIs** on the Web PWA (`website/`) wherever possible — zero extra third-party libraries or framework bloat.

---

## 1. Top 7 Authoritative GitHub Repositories Studied

| # | Repository | Domain | Core README Principles Extracted | Pure Zero-Dependency Replication Strategy |
|---|---|---|---|---|
| 1 | **`OWASP/CheatSheetSeries`** | Application Security | Allowlist input validation (syntax + length bounds), safe DOM assignment (`textContent` over `innerHTML`), scheme-checked URLs, safe error handling | `SafeGuards.kt` (Android) + `website/safe-guards.js` (`window.SITESABI_SAFE`) with allowlisted `https:`/`tel:`/`mailto:`, control-char stripping, length caps, and zero executable HTML sinks |
| 2 | **`OWASP/owasp-mastg`** | Mobile Security (Android) | MASVS/MASTG checks (`MASTG-TEST-0002`): validate all inputs crossing Intent/URI/storage boundaries, avoid leaking sensitive tokens or raw stack traces in UI/logs, fail-closed auth | Route Android `Intent.ACTION_VIEW` / `Intent.ACTION_DIAL` through `SafeGuards.buildSafeWhatsAppUrl` & `buildSafeTelUri`; redact raw errors via `friendlyOperationalError` |
| 3 | **`OWASP/ASVS`** | Verification Standard | Baseline verification levels, fail-closed defaults, defense-in-depth on external redirects/links, bounded numeric parsing | `parseNonNegativeFinite`, `sanitizeFilename`, CSP + `_headers`, Red/Blue Worker fail-closed `401`/`400`/`404` probes, and `rel="noopener noreferrer"` on every `_blank` anchor |
| 4 | **`w3c/aria-practices`** | UI/UX & Accessibility | Authoring patterns for dialogs/alertdialogs/comboboxes: focus trap (`Tab`/`Shift+Tab`), `Escape` cancel, focus restoration, `aria-live="polite"` updates, roving keyboard nav | `SITESABI_SAFE.trapFocus`, `SITESABI_SAFE.confirmDialog` (`role="alertdialog"`, `aria-modal="true"`), Command Palette `Arrow`/`Enter`/`Escape`/`Tab` handling, Compose `LiveRegionMode.Polite` match counts |
| 5 | **`primer/design`** | Design Systems & UX | Semantic color/spacing tokens, visible focus rings, `≥44px` / `48.dp` touch targets, calm confirmation modals instead of jarring browser dialogs, WCAG AA contrast | SiteSabi limestone (`#F4F2EC`) / emerald (`#0C5939`) / brass (`#E5A93C`) tokens, hairline quiet cards, replacing native `window.confirm(...)` with in-app `.sg-confirm-*` alertdialog |
| 6 | **`goldbergyoni/nodebestpractices`** | Resilience & Error Handling | Separate operational errors from programmer errors, never silently swallow failures, explicit async error boundaries, layered config validation | `SITESABI_SAFE.friendlyError` (Web) + `SafeGuards.friendlyOperationalError` (Kotlin), `Promise.allSettled` coordinated boot gate, fail-closed Worker env guards |
| 7 | **`android/architecture-samples`** | Android Architecture | Layered UI/Data separation, Unidirectional Data Flow (UDF), stateless hoisted Composables, single source of truth, fast JVM unit testability | Pure JVM `SafeGuardsTest.kt` (no emulator/Robolectric needed), hoisted stateless `QuickCommandSheet` & `GuidedDraftWizardSection` preserving the simple step-by-step guided flow |

*Supplementary reference context*: `donnemartin/system-design-primer` (~380k★ — caching/edge read-offload alignment with Turso/R2/SW) and `google/eng-practices` (~23k★ — small, verifiable, health-improving changes).

---

## 2. Hard Preservation Rules (Applies to Every Stage)
- Keep **`applicationId = "com.aistudio.naijaquote.qtzmwp"`**, **`namespace = "com.example"`**, Room **`"quoteridge_local.db"` v24**, DataStore **`"quoteridge_session"`**, `signingConfigs`, `debug.keystore`, `MAJOR_CAPABILITY_SERVER_SIDE_GEMINI_API`, `"SERVICE_PLACE"`, `"MATERIALS_PLACE"`.
- **Never** remove or complicate Android's simple step-by-step guided drafting flow (`GuidedDraftWizardSection`, `PublicMarketplaceHomeScreen`, `QuickCommandSheet`).
- **Zero** executable `innerHTML` / `outerHTML` / `document.write` / `eval` / `new Function` sinks.
- **Zero** added third-party dependencies for any control listed below.

---

## 3. Staged Rollout Roadmap

### Stage 1 — Pure Security Guards, Accessible Dialogs & Simple Flow Hardening *(Current Turn — IMPLEMENTING)*
- [x] **Kotlin (`app/src/main/java/com/example/util/SafeGuards.kt`)**: Zero-dependency allowlist URI validator (`https://`, `http://`, `tel:`, `mailto:` — blocks `javascript:`, `data:`, `file:`, `intent:`), control-char & length sanitizer, digit-only WhatsApp sanitizer, dial-string sanitizer, finite non-negative numeric parser, safe filename sanitizer, and operational error redactor.
- [x] **Pure JVM Test Suite (`app/src/test/java/com/example/SafeGuardsTest.kt`)**: Deterministic tests covering every `SafeGuards` contract (12th JUnit suite).
- [x] **Android Guided & Marketplace Flows**:
  - `PublicMarketplaceHomeScreen.kt`, `DirectoryAndRatingsScreen.kt`, `ToolMarketScreen.kt`: route external WhatsApp & dial intents through `SafeGuards`.
  - `GuidedDraftWizardSection.kt` & `QuickCommandSheet.kt`: **keep simple step-by-step guided flow completely intact** while adding bounded input sanitization (`SafeGuards.sanitizePlainText`), `ImeAction.Search`, and polite screen-reader live-region match counts (`LiveRegionMode.Polite`).
- [x] **Web PWA (`website/safe-guards.js`)**: Pure zero-dependency `window.SITESABI_SAFE` registered in `index.html`, `build-config.mjs` (`RUNTIME_FILES`), and `sw.js` (`APP_SHELL`, **`sitesabi-pwa-v18`**).
- [x] **Web Dialog & Focus Hardening**:
  - Replace the last native `window.confirm(...)` in `website/portal.js:2257` with accessible pure-DOM `SITESABI_SAFE.confirmDialog(...)` (`role="alertdialog"`, focus trap, `Escape` cancel, focus restore, `≥44px` buttons).
  - Add `SITESABI_SAFE.trapFocus(...)` on `Tab` / `Shift+Tab` inside the Command Palette and sanitize palette search text via `SITESABI_SAFE.sanitizeText`.

### Stage 2 — Full Modal Focus Trap & URI Sweep *(Next)*
- [ ] Extend `SITESABI_SAFE.trapFocus(...)` to `#detailModal` and `#ratingModal` in `website/app.js` plus product/tool editors in `website/portal.js`.
- [ ] Route remaining dynamic `href` / `window.open` calls across `website/app.js`, `website/growth.js`, `website/price-list.js`, and `website/portal.js` through `SITESABI_SAFE.safeUrl(...)`.
- [ ] Audit `SellerPriceListSheet.kt` and `QuoteDetailScreen.kt` external `Intent.ACTION_VIEW` calls to route through `SafeGuards`.

### Stage 3 — Operational Error Taxonomy & Schema Input Bounds *(Planned)*
- [ ] Standardize operational vs. programmer error messages across Kotlin repositories (`AuthRepository`, `SellerRepository`, `ToolListingRepository`) using `SafeGuards.friendlyOperationalError(...)`.
- [ ] Align Web form `maxlength` attributes and JS payload validation in `portal.js` / `growth.js` with `supabase/schema.sql` column constraints.
- [ ] Add pure JS unit check (via `node --input-type=module`) testing `safe-guards.js` edge cases directly during §12 audits.

### Stage 4 — Guided Flow Resilience & Automated Static Gates *(Planned)*
- [ ] Add optional gentle in-progress draft-recovery hint on Android guided quoting & Web Price List studio (no extra clicks required).
- [ ] Add WAI-ARIA roving `tabindex` keyboard support to hero carousel controls and horizontal pill filters.
- [ ] Bundle a reusable zero-dependency static verification script under `scripts/` verifying: `rel="noopener noreferrer"`, zero `window.confirm`/`window.alert`, zero executable DOM XSS sinks, zero `Intent.parseUri` misuse, balanced CSS braces, and `AGENT PROTOCOL` headers.

---

## 4. Verification Contract (Every Stage)
- `compile_applet` passes with zero errors.
- `./gradlew :app:testDebugUnitTest --quiet` passes 100% of JVM suites (**12/12** starting Stage 1).
- All Web/Worker JS files pass `node --check`.
- `node website/build-config.mjs --dist` succeeds and includes every `SW` `APP_SHELL` file.
- Red/Blue Worker probes pass **7/7** fail-closed checks.
- Zero executable `innerHTML` / `outerHTML` / `document.write` / `eval` / `new Function` sinks.
