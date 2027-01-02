# Module 5 — Projects & Client Directory ("Client Ops")

## 1. Scope & Ownership
- **UI**:
  - `app/src/main/java/com/example/ui/screens/PublicMarketplaceHomeScreen.kt`
  - `app/src/main/java/com/example/ui/components/QuickCommandSheet.kt`
  - `app/src/main/java/com/example/ui/screens/DashboardScreen.kt`
  - `app/src/main/java/com/example/ui/screens/MergeQuotationsScreen.kt`
  - `app/src/main/java/com/example/ui/screens/ProjectAndClientDialogs.kt`
- **Local DAOs & Utilities**:
  - `app/src/main/java/com/example/data/local/ProjectDao.kt`
  - `app/src/main/java/com/example/data/local/CustomerProfileDao.kt`
  - `app/src/main/java/com/example/util/Pagination.kt`

## 2. Invariants & UX Rules
1. **Role-Aware Dashboard**:
   - Artisans & Site Engineers see active subscription status badges, quote usage meter, warning/blocked subscription banners, vertical project shortcut cards, active local Room projects, and paginated quotation history (`PAGE_SIZE = 10`).
   - App Owner (`ADMIN`) sees platform administration entrypoints while still able to inspect sample workflow without clobbering subscriber personal business branding.
2. **Client & Project Persistence**:
   - `CustomerProfileEntity` stores full name, company/estate label, phone, email, site address, and notes locally in Room and links to `QuotationEntity` and `ProjectEntity`.
   - `ProjectEntity` links multiple quotations across stages/verticals under a shared site job (`PLANNING`, `IN_PROGRESS`, `ON_HOLD`, `COMPLETED`).
3. **Pagination Safety**:
   - Quote lists and Admin user lists paginate deterministically using `Pagination.kt` (`10` items per page), automatically clamping the current page index if deletions/filters shrink total pages.

## 3. Change Register
| Date | Summary | Files Changed | Root Cause / Context | Verdict |
|---|---|---|---|---|
| 2026-12-08 | Added top-of-file Agent Protocol directives to Dashboard & Project/Client dialogs | `DashboardScreen.kt`, `ProjectAndClientDialogs.kt` | Protocol rollout across M5 UI entrypoints | Worked |
| 2026-12-08 | Rendered Project start date, linked client & description, Client notes, and Quote site address / project tag on Dashboard cards | `DashboardScreen.kt` | Surface all persisted Room project, customer, and quotation fields cleanly in the UI | Worked |
| 2026-12-08 | Upgraded Dashboard workspace switcher (`Quotes` / `Projects` / `Clients`) to Material 3 `PrimaryTabRow` | `DashboardScreen.kt` | Provide clearer tabbed navigation while preserving pagination and existing `testTag` hooks | Worked |
| 2026-12-09 | Added independent per-tab search queries, `QuoteSortOrder` dropdown (`NEWEST`/`HIGHEST_TOTAL`/`LOWEST_TOTAL`/`CLIENT_AZ`), Quote & Project status filter chips, `SavedQuoteCard` quick-action menu (Open/Revise/Duplicate/Mark Status), 1-tap `"Quote for client"` action, and unit-tested `filterAndSortQuotations` / `filterProjectsList` | `DashboardScreen.kt`, `MainActivity.kt`, `QuotationCalculatorTest.kt` | Allow instant navigation, status workflow transitions, and filtering without deep sub-navigation | Worked |
| 2026-12-10 | Added `customerIdFilter` & `clientAddress` search to `filterAndSortQuotations`, clickable Client-to-Quotes cross-filtering with dismissible scope banner & delete cleanup, and exposed `Project Status` chips during project creation | `DashboardScreen.kt`, `ProjectAndClientDialogs.kt`, `QuoteViewModel.kt`, `MainActivity.kt`, `QuotationCalculatorTest.kt` | Bring Client directory navigation and `ProjectEntity.status` creation into full schema-to-UI parity with Projects | Worked |
| 2026-12-12 | Refactored `DashboardScreen` into Minimalist Home (Hero Card + `saved_workspace_card` + `draft_quotation_card`) with `showWorkspaceDirectory` toggle, `"Back to Home"` bar, `BackHandler`, and updated `"Fresh Work"` copy | `DashboardScreen.kt`, `MainActivity.kt` | Streamline home screen so artisans see only Hero summary, Saved Quotes/Projects/Clients card, and Draft Quotation guided launch card | Worked |
| 2026-12-13 | Routed Project and Client "Create Quote" shortcuts through `QuoteViewModel.startGuidedDraft(enabledTrades, project, customer)` so every draft entry point opens the seamless guided wizard with project/client/trade pre-filled | `QuoteViewModel.kt`, `MainActivity.kt` | Unify Project and Client shortcut flows with the guided quotation wizard | Worked |
| 2026-12-14 | Gated `fab_new_quote` to `showWorkspaceDirectory == true` so Minimalist Home shows no overlapping floating button, added `nextProjectStatus` 4-state cycle (`PLANNING -> IN_PROGRESS -> ON_HOLD -> COMPLETED`), and wired `pendingOfflineSyncCount` + 1-tap `Sync` action on `DashboardScreen` banner | `DashboardScreen.kt`, `CommonComponents.kt`, `MainActivity.kt`, `AdminDashboardLogicTest.kt` | Eliminate duplicate Home draft affordance, close `ON_HOLD` project status cycle gap, and expose offline queue sync on Home | Worked |
| 2026-12-14 | Removed dead `quickMode`/`quickCategory` remember state in `DashboardScreen` so Project/Client `+` shortcuts pass directly into the Guided Entry wizard without stale local classification flags | `DashboardScreen.kt` | Keep shortcut launches aligned with zero-repetition Guided Entry flow | Worked |
| 2026-12-16 | Added 3rd home card (`merge_quotations_card` — "Merge Quotations") directly under Draft Quotation, routing to `MergeQuotationsScreen` with sorted/filtered saved quotes, circular numeric order badges (`1`, `2`, `3`...), Move Up/Down controls, live Consolidated Final Bill summary bar, and master PDF preview/print/save/share; updated Dashboard hero badge & `subscription_low_banner` to reflect `effectiveQuotesUsed` & `quoteLimitPeriod` | `DashboardScreen.kt`, `MergeQuotationsScreen.kt`, `QuoteViewModel.kt`, `MainActivity.kt` | Provide streamlined 1-tap multi-quote ordering and consolidated master final billing directly from the home landing page | Worked |
| 2026-12-16 | Surfaced `CustomerProfileEntity.createdAt` & `updatedAt` timestamps on client directory cards in `ProjectAndClientDialogs.kt` | `ProjectAndClientDialogs.kt` | Complete end-to-end schema-to-UI column parity across `customer_profiles` | Worked |
| 2026-12-19 | Surfaced `ProjectEntity.createdAt` & `updatedAt` timestamps on project cards and added `Modifier.minimumInteractiveComponentSize()` to the clickable project status cycle badge | `DashboardScreen.kt` | Complete schema-to-UI display parity for `projects` and meet M3 48dp minimum touch target | Worked |
| 2027-01-02 | Added offline-first `QuickCommandSheet.kt` modal (`home_quick_command_btn`) and airy spacing (`20.dp` / `16.dp`, `maxWidth = 600.dp`) to `PublicMarketplaceHomeScreen.kt` synthesized from top-starred GitHub READMEs (`shadcn-ui/ui` `<Command />`, `android/nowinandroid`, `calcom/cal.com`, `dubinc/dub`, `twentyhq/twenty`, `chrisbanes/tivi`) | `QuickCommandSheet.kt`, `PublicMarketplaceHomeScreen.kt`, `AGENTS.md`, `module-5-projects-clients.md` | Progressive-disclosure zero-friction workspace & 25-trade jump flow while keeping all navigation contracts, Room v24, and existing `testTag`s intact | Worked |

## 4. Protected Fixes
- **Page Clamping Pagination**: `DashboardScreen` and `AdminUsersScreen` keep pagination controls interactive and clamp stale page numbers when filtered counts shrink.
- **Clean Quote State Reset on Navigation**: `MainActivity` clears `savedQuoteId` / `pendingOpenQuoteId` and `QuoteViewModel` resets builder state cleanly when opening or leaving projects.

## 5. Cross-Module Impact
- Uses `CustomerProfileEntity` and `ProjectEntity` headers when creating quotes in **M1** and stamping client details in **M3** PDFs.
- Queries quota/expiry banners from **M4/M6** `UserSession`.
