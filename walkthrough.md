<!-- AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification. -->
# Security Summary

**Reviewed Files**: 22 (Android manifest/backup/theme/components, Supabase PostgreSQL schema, Cloudflare R2/Turso/Website workers, Web PWA JS/HTML/CSS/headers)
**Issues Resolved**: 9

### Issues Resolved
| Area | File | Line | What Was Happening | Impact | Status | How It Was Fixed |
|---|---|---|---|---|---|---|
| Media Upload Integrity | `cloudflare-r2-worker/worker.js` | 190 | Upload checks relied only on the file's declared `Content-Type` header. | High | Fixed | Added file-header signature verification for real JPEG, PNG, and WebP bytes before writing to storage, and sanitized user folder IDs. |
| Media Path Confinement | `cloudflare-r2-worker/worker.js` | 212 | Download requests passed the URL path directly to storage lookup. | High | Fixed | Added traversal checks (`..`, encoded `%2e%2e`, backslashes, null bytes) and restricted lookups strictly to allowed media folders. |
| Trial Window Drift | `cloudflare-turso-worker/worker.js` | 162 | Price-change alert access still used a 60-day trial window instead of the 1-month (30-day) trial rule. | Medium | Fixed | Aligned the worker check to 30 days (`30 * 86_400_000`) to match Supabase, Android, and the Web PWA. |
| Unsafe Image URL Scheme | `cloudflare-turso-worker/worker.js` | 171 | Image URL validation accepted plaintext `http://` links despite returning an HTTPS-only error message. | Medium | Fixed | Updated URL checks in the Turso worker, `cloudinary.js`, and `r2-media.js` to require HTTPS in production (allowing HTTP only on localhost for dev). |
| Error Message Leakage | `cloudflare-turso-worker/worker.js` | 664 | Unhandled server errors returned raw internal error messages to callers. | Medium | Fixed | Replaced raw error reflection with a generic `"Internal server error."` response. |
| Delete Route Role Guard | `cloudflare-turso-worker/worker.js` | 624 | Product delete route checked ownership in SQL without an explicit role check or safe URL decoding. | Medium | Fixed | Added explicit Seller/Admin role check and safe decoding rejecting embedded slashes. |
| Config Endpoint Hardening | `website/worker.js` | 51 | `/config.js` accepted any HTTP method and did not sanitize URL environment values against unsafe schemes. | Medium | Fixed | Restricted `/config.js` to `GET`/`HEAD`, stripped non-HTTPS URLs and forbidden server keys, and emitted `nosniff`, `X-Frame-Options`, and `Referrer-Policy` headers. |
| Browser Security Headers | `website/_headers` | 4 | Static responses lacked `Content-Security-Policy`, `Strict-Transport-Security`, and `Cross-Origin-Opener-Policy`. | Medium | Fixed | Added enforcing CSP (allowing Leaflet CDN, Supabase, Cloudflare R2, Turso, Cloudinary, and OSM tiles), HSTS, and COOP headers. |
| Session Storage Hygiene | `website/portal.js` | 213 | Browser session save stored the full user object directly without stripping credential fields if ever returned. | Low | Fixed | Defensively strips `password_hash`, `passwordHash`, `salt`, and `password` before writing to browser storage. |

### Safeguards Verified
| Area | File | How It's Protected |
|---|---|---|
| Database Access Control | `supabase/schema.sql` | All 16 tables enforce Row Level Security, direct table grants are revoked, and all 60 `SECURITY DEFINER` RPCs pin `search_path = public, extensions`. |
| Server Key Boundaries | `SupabaseClient.kt`, `website/app.js`, `website/worker.js`, `cloudflare-r2-worker/worker.js`, `cloudflare-turso-worker/worker.js` | All clients accept modern publishable keys cleanly while blocking `sb_secret_` and `service_role` keys from browser or worker client configs. |
| Safe UI Rendering | `website/*.js` | Zero executable `innerHTML`, `outerHTML`, `document.write`, `eval`, or `new Function` sinks; all dynamic UI uses `createElement` and `textContent`. |
| Android Privacy & Backup | `AndroidManifest.xml`, `backup_rules.xml`, `data_extraction_rules.xml`, `file_paths.xml` | Zero prohibited Play Store permissions, `quoteridge_session` excluded from cloud backup and device transfer, and `FileProvider` scoped strictly to `quotes/`. |
| API Token Hygiene | Repository scan | Zero matches for the Cloudflare API token or private secret keys across source files. |

### Follow-Up Notes
- **Rotate pasted token**: If a Cloudflare API token was pasted earlier in chat, rotate it in your Cloudflare dashboard as a routine safeguard.
- **Public browser config**: `website/config.js` currently holds only your public Supabase URL and publishable key; prefer storing those under **Cloudflare Worker → Settings → Variables and Secrets** so `website/worker.js` injects them dynamically.

---

## PoC Verification

### Media Upload & Path Traversal Protection (`cloudflare-r2-worker/worker.js`)

#### Summary
| Field | Value |
|---|---|
| Issue Type | Spoofed Upload Content / Path Traversal |
| Impact | High |
| Affected File | `cloudflare-r2-worker/worker.js:66-225` |
| Test Scenario | `GET /logos/../../secret.txt`, `GET /logos/%2e%2e/secret.txt`, `GET /private/abc.png`, and unauthenticated `POST /upload` |

#### How It Was Fixed
Added strict folder-allowlist and traversal checks for media downloads, real file-header signature verification for JPEG/PNG/WebP uploads, and user ID sanitization when generating storage keys.

#### Step-by-Step Trace
| Step | What Happens in the Code | Outcome |
|---|---|---|
| 1 | Request arrives at `cloudflare-r2-worker/worker.js` `fetch()` handler | Path or upload enters guard |
| 2 | `isSafeR2ObjectKey()` decodes the path, rejects `..`, `\`, `\0`, and verifies the top folder is in `ALLOWED_FOLDERS` | Traversal & private paths return HTTP **400** |
| 3 | `hasValidImageMagicBytes()` inspects raw file bytes against JPEG/PNG/WebP signatures on `POST /upload` | Spoofed non-image files return HTTP **400** |
| 4 | Unauthenticated `POST /upload` hits `verifySupabaseSession()` | Rejected with HTTP **401** |

#### Conclusion
**Fix Verified** - Path traversal probes and unauthenticated uploads were directly probed with Node.js and returned HTTP 400/401 as expected.

---

### Config Endpoint & Worker Key Protection (`website/worker.js` & `cloudflare-turso-worker/worker.js`)

#### Summary
| Field | Value |
|---|---|
| Issue Type | Unsafe URL Scheme / Forbidden Server Key / Wrong HTTP Method |
| Impact | High |
| Affected File | `website/worker.js:51-175`, `cloudflare-turso-worker/worker.js:110-180` |
| Test Scenario | `POST /config.js`, `GET /config.js` with `SUPABASE_URL=javascript:alert(1)`, `SUPABASE_ANON_KEY=sb_secret_fake_test_key_value`, `R2_UPLOAD_ENDPOINT=http://evil.example.com/upload`, and Turso `DELETE` without auth or with `sb_secret_` |

#### How It Was Fixed
Enforced `GET`/`HEAD` on `/config.js`, required HTTPS on public URLs, stripped forbidden server keys in all workers, aligned Turso's trial check to 30 days, and masked raw internal exceptions.

#### Step-by-Step Trace
| Step | What Happens in the Code | Outcome |
|---|---|---|
| 1 | `POST /config.js` hits method check in `website/worker.js` | Rejected with HTTP **405** |
| 2 | `mergeConfig()` runs `cleanPublicUrl()` and `isForbiddenServerKey()` | `javascript:`, plaintext `http://`, and `sb_secret_` values are stripped to `""` |
| 3 | Response emits `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy` | Browser hardening headers confirmed |
| 4 | Turso worker rejects unauthenticated `DELETE` and `sb_secret_` key config | Returned HTTP **401**; source confirmed `30 * 86_400_000` |

#### Conclusion
**Fix Verified** - All 7 automated Node.js security probes passed (`ALL_RED_BLUE_WORKER_PROBES_PASSED=OK`).
