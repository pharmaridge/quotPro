# Module 4 — Auth, Admin, Subscriptions & Devices ("Governance")

## 1. Scope & Ownership
- **UI**:
  - `app/src/main/java/com/example/ui/screens/AuthScreens.kt`
  - `app/src/main/java/com/example/ui/screens/AdminUsersScreen.kt`
  - `app/src/main/java/com/example/ui/screens/AdminDashboardCards.kt`
  - `app/src/main/java/com/example/ui/screens/AdminUserDialogs.kt`
  - `app/src/main/java/com/example/ui/screens/ProfileSettingsScreen.kt`
- **ViewModel & Repository**:
  - `app/src/main/java/com/example/ui/viewmodel/AuthViewModel.kt`
  - `app/src/main/java/com/example/data/repository/AuthRepository.kt`

## 2. Invariants & Governance Rules
1. **Mutually Exclusive First-Run Owner Setup vs. Login Gate**:
   - When `has_any_admin` indicates `0` App Owners (`ADMIN`) exist: render **only** the Create Admin (App Owner) form (`needsFirstRunSetup == true`), with **no** Login toggle/tab.
   - Once an App Owner exists or finishes setup (`needsFirstRunSetup == false`): render **only** the Sign-In form (`login_email_input`, `login_password_input`, `login_submit_button`), with no Create Admin form.
   - `AuthUiState.isCheckingSetup` defaults to `true` on launch so the user sees a clean loading indicator (`"Checking account setup..."`) instead of a brief Login flash while `has_any_admin` runs.
   - Server-first truth: `checkFirstRunSetup()` always queries Supabase `api.hasAnyAdmin()` first when `SupabaseClient.api != null`, and clears any stale local `admin_setup_completed` DataStore flag if remote returns `false`. Offline local fallback runs **only** on network failure or missing Supabase credentials.
2. **Password Security & Visibility Toggles**:
   - All password fields (`AuthScreens`, `AdminUserDialogs`, `ProfileSettingsScreen`) use `PasswordOutlinedTextField` with an accessible visibility eye toggle (`Icons.Default.Visibility` / `VisibilityOff`).
   - Passwords are hashed client-side/RPC-side and checked securely via PostgreSQL `crypt(...)` in `SECURITY DEFINER` RPCs; never store plaintext passwords or log hashes/session tokens.
   - App Owner (`ADMIN`) can create subscribers, edit subscriber passwords (`admin_reset_user_password`), toggle active/paused access, adjust expiry dates, reset cycle `quotes_used`, and configure vertical stacks + device limits.
3. **Multi-Device Quota & Date Enforcement**:
   - Every sign-in binds `p_device_id` + `p_device_name` into `user_devices`, enforcing `max_devices`.
   - Subscriptions block both at sign-in and mid-session (`validateUserSession` / `consume_quote_quota`) when `is_active == false`, `now > subscription_end_epoch`, or `quotes_used >= max_quotes`, until the Admin re-subscribes the account.
4. **Supabase `login_user` Schema Compatibility**:
   - `login()` tries 4-param `LoginRpcRequest` (`p_email`, `p_password`, `p_device_id`, `p_device_name`) first, and if PostgREST returns schema-cache function-not-found (`HTTP 404` / `PGRST202`), automatically falls back to 2-param `loginUserWithParams(mapOf("p_email" to ..., "p_password" to ...))`.
   - If `login_user` is still absent from Supabase schema cache, `AuthViewModel.login()` surfaces `isSupabaseSchemaMissing = true` so `AuthScreens.kt` shows the SQL setup remediation card + `"Recheck Connection"` button.

## 3. Change Register
| Date | Summary | Files Changed | Root Cause / Context | Verdict |
|---|---|---|---|---|
| 2026-12-08 | Enforced strict Setup-Only (`0` admins) vs Login-Only (`>=1` admin) UI gating + `isCheckingSetup` state + server-first `has_any_admin` + `login_user` 2-param PGRST202 fallback | `AuthScreens.kt`, `AuthViewModel.kt`, `AuthRepository.kt`, `SupabaseApi.kt`, `SessionPreferences.kt` | Stale local `adminSetupCompleted` & 2-tab Setup/Login toggle allowed Login screen when 0 admins existed; 4-param `LoginRpcRequest` failed with `function login_user was not found` against older 2-param DB deployments | Worked |
| 2026-12-08 | Added password visibility toggles across setup/login/reset/profile & admin password editor + pagination controls | `AuthScreens.kt`, `AdminUserDialogs.kt`, `AdminUsersScreen.kt`, `ProfileSettingsScreen.kt` | Improve password entry UX and allow admin recovery of subscriber passwords | Worked |
| 2026-12-08 | Surfaced subscriber `businessAddress`, `subscriptionStartEpoch` window, and 9-vertical copy across Admin/Profile/Auth screens | `AuthScreens.kt`, `ProfileSettingsScreen.kt`, `AdminDashboardCards.kt`, `AdminUserDialogs.kt` | Complete end-to-end schema-to-UI parity across subscription & account governance | Worked |
| 2026-12-08 | Organized `ProfileSettingsScreen` with M3 `PrimaryTabRow` (`Account & Brand` / `Plan & Theme`) | `ProfileSettingsScreen.kt` | Reduce vertical scrolling while keeping branding edit, subscription sync, password update, theme mode, and sign-out accessible | Worked |
| 2026-12-08 | Organized `AdminUsersScreen` with M3 `PrimaryTabRow` (`Accounts` / `Overview & KPIs`) with KPI tile filter jump and 9-vertical health summary | `AdminUsersScreen.kt` | Eliminate stacked vertical scroll between KPI overview cards and paginated subscriber accounts | Worked |
| 2026-12-09 | Expanded Admin governance to increase/reduce subscriber trade verticals (with `AdminVerticalPreset` & live delta summary), quote limits (`adjustAdminQuoteLimit`), cycle usage (`adjustAdminCycleUsage`), device seats (`adjustAdminDeviceLimit`), relative expiry days (`adjustAdminExpiryEpoch`), subscriber role (`ARTISAN` <-> `SITE_ENGINEER`), and profile/PDF business identity | `AdminUserDialogs.kt`, `AdminUsersScreen.kt`, `AuthViewModel.kt`, `AuthRepository.kt`, `SupabaseApi.kt`, `SupabaseModels.kt`, `schema.sql`, `QuotationDao.kt`, `AdminDashboardLogicTest.kt` | Give platform Owner full bidirectional quota, role, device, expiry, and vertical stack controls with immediate UI & schema sync | Worked |
| 2026-12-10 | Aligned `CreateUserDialog` quote quota chips (`Block (0)`, `10`, `25`, `50`, `100`, `Unlimited`) and custom numeric input (`if (digits.isEmpty() || parsed == null) -1 else parsed.coerceAtLeast(0)`) with `ManageSubscriptionDialog` & `/supabase/schema.sql` | `AdminUserDialogs.kt` | Entering `0` in `CreateUserDialog` previously coerced to `-1` (Unlimited) instead of `0` (quota-blocked) | Worked |
| 2026-12-10 | Added `AdminVerticalPreset` quick bundles and `-1 Dev`/`+1 Dev` device cap steppers (`adjustAdminDeviceLimit`) to `CreateUserDialog` plus scrollable `EditBrandingDialog` with accessible touch targets & `testTag`s | `AdminUserDialogs.kt`, `ProfileSettingsScreen.kt` | Bring user creation & self-branding dialogs into 1:1 UX parity with `ManageSubscriptionDialog` and design guidelines | Worked |
| 2026-12-10 | Replaced sub-48dp (`32.dp`/`34.dp`) `-1 Dev`/`+1 Dev` and `-1 Used`/`+1 Used` button heights with `heightIn(min = 48.dp)` + `minimumInteractiveComponentSize()` during UI accessibility audit | `AdminUserDialogs.kt` | Ensure all admin subscription and device stepper controls meet Material 3 48dp accessibility touch-target floor | Worked |
| 2026-12-11 | Expanded Admin vertical governance, presets (`ALL_VERTICALS`, `STRUCTURAL_CIVIL`), `DEFAULT_VERTICALS_CSV`, KPI/stack copy, and `/supabase/schema.sql` subscriber defaults to 10 verticals with `IRON_BENDING` | `AuthRepository.kt`, `AdminUsersScreen.kt`, `AuthScreens.kt`, `schema.sql`, `AdminDashboardLogicTest.kt`, `SupabaseRpcSerializationTest.kt` | Keep Admin vertical provisioning, subscriber trade-stack filters, and Supabase RPC defaults synced with the new Nigerian `IRON_BENDING` vertical | Worked |
| 2026-12-12 | Unified user-facing role copy from `"Site Engineer"` to `"Engineer"` (`roleDisplayLabel()` & dialogs/cards while keeping wire token `'SITE_ENGINEER'` backward-compatible with Supabase RPCs) and updated in-app `QuoteRidgeBrandMark` logo across Auth, Admin & Profile | `SessionPreferences.kt`, `AuthRepository.kt`, `AuthScreens.kt`, `AdminUsersScreen.kt`, `AdminUserDialogs.kt`, `ProfileSettingsScreen.kt`, `QuotationCalculatorTest.kt` | Simplify terminology for all Nigerian artisans & engineers while preserving full database/RPC compatibility | Worked |
| 2026-12-12 | Expanded `AdminVerticalPreset` (`ALL_VERTICALS` = 14 trades, added `EXTERIOR_AND_SECURITY`, updated `MEP_AND_SOLAR` & `INTERIOR_FINISHES`) and Auth hero subtitle to cover all 14 verticals | `AuthRepository.kt`, `AuthScreens.kt`, `AdminDashboardLogicTest.kt` | Keep subscriber provisioning presets and Auth onboarding aligned with the 14-vertical ecosystem | Worked |
| 2026-12-13 | Expanded `AdminVerticalPreset` (`ALL_VERTICALS` = all 22 trades, distributed 8 new verticals across `STRUCTURAL_CIVIL`, `MEP_AND_SOLAR`, `INTERIOR_FINISHES`, and `EXTERIOR_AND_SECURITY`), updated `AuthScreens` hero copy to `"22 Building Trades: ..."`, and updated `AdminDashboardLogicTest` + `SupabaseRpcSerializationTest` | `AuthRepository.kt`, `AuthScreens.kt`, `SessionPreferences.kt`, `AdminDashboardLogicTest.kt`, `SupabaseRpcSerializationTest.kt` | Keep subscriber provisioning bundles, Auth onboarding, and RPC serialization checks synchronized with all 22 verticals | Worked |
| 2026-12-14 | Enabled reliable offline re-login after first online sign-in: preserved DataStore per-user `authSource`/`sessionToken` across sign-out/offline sign-in (clearing only on server revocation, password reset, or suspension), preserved `pendingQuotesDelta`/`pendingQuoteUidsCsv` in `cacheLocalPasswordAccount`, auto-synced queued quotes upon online sign-in, reduced `SupabaseClient` timeouts to `6s`/`12s`, and added `RememberedAccountHint` prefill chips + `SubscriptionExpiredScreen` sync notices | `SessionPreferences.kt`, `AuthRepository.kt`, `SupabaseClient.kt`, `AuthViewModel.kt`, `AuthScreens.kt`, `MainActivity.kt`, `AdminDashboardLogicTest.kt` | Previously offline sign-in downgraded `authSource` to `"LOCAL_OFFLINE"` (stalling reconnect sync) and online re-login wiped queued offline quote deltas | Worked |

## 4. Protected Fixes
- **Mutually Exclusive Auth Gate**: Never show a "Sign In" tab during first-run setup when `0` admins exist, and never allow creating a second Admin after setup is complete. Clear `admin_setup_completed` when live Supabase `has_any_admin` returns `false`.
- **Backward-Compatible `login_user` & `bootstrap_first_admin` Fallbacks**: Both RPCs handle PGRST202 schema-cache mismatches gracefully while surfacing `isSupabaseSchemaMissing` diagnostics if `/supabase/schema.sql` has not been applied at all.
- **Admin Password Edit & Device Revocation**: Keep `ResetUserPasswordDialog` and `"Sign Out All Active Devices"` wired to `admin_reset_user_password` and `admin_revoke_user_devices`.

## 5. Cross-Module Impact
- Calls **M6** (`SupabaseApi`, `SessionPreferences`, `AppDatabase.userDao`).
- Supplies `UserSession` (`enabledTrades`, quota & expiry status) to **M1, M2, M3, M5**.

## 6. Research Notes
- **2026-12-08 (PostgREST PGRST202 RPC Overload Resolution)**: Verified via Supabase/PostgREST documentation (`search_web` 2026-12-08): PostgREST resolves PostgreSQL functions by matching incoming JSON object keys strictly against SQL argument names (`p_*`). Sending extra keys (`p_device_id`, `p_device_name`) to a 2-argument SQL function `login_user(p_email text, p_password text)` triggers `PGRST202` ("Could not find the function public.login_user(...) in the schema cache"). Resolved via 2-param fallback + ensuring `/supabase/schema.sql` is applied and schema cache reloaded (`NOTIFY pgrst, 'reload schema'`).
- **2026-12-09 (SaaS RBAC Entitlement & Bidirectional Seat/Quota Management)**: Verified via `schematichq.com`, `stigg.io`, and `azuriyatech.com` (`search_web`, 2026-12-09): Separating role checks (`ARTISAN` / `SITE_ENGINEER` / `ADMIN`) from modular trade entitlements (`allowed_verticals`) and numeric quotas (`max_quotes`, `max_devices`, `subscription_end`) prevents hardcoded plan drift, shows explicit delta feedback on upgrades/downgrades, and preserves existing records when reducing access without destructive deletion.
