<!-- AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification. -->
# SiteSabi Market Place — Web App & PWA

A mobile-first, installable Progressive Web App (PWA) backed by **Supabase** (Auth, profiles, subscriptions, adverts, flash deals, tools) + **Turso DB** (materials & ratings via `sitesabi-turso-api` Worker, with automatic Supabase RPC fallback) and **dual free-tier media storage**:
- **Cloudinary Free** (unsigned) — Advert banners only.
- **Cloudflare R2** (10 GB free, zero egress fees via `sitesabi-r2-media` Worker) — Shop logos, sellers, artisans, engineers, products, tools & flash deals (locked behind active subscription).

Deploys cleanly to **Cloudflare Workers (Static Assets)** (Worker name: `sitesabi`), **Cloudflare Pages**, **Vercel**, **Netlify**, **Render**, **Firebase Hosting**, or **GitHub Pages** with `npm run build`.

## Key Features
- **Zero Instant Replies — WhatsApp & Call Only**: Direct review replies have been removed across SQL, Workers, Web, and Android. Every provider, material, flash deal, tool, and advert uses WhatsApp (`whatsapp_number` falling back to phone) and Call actions.
- **Tiered & Targeted Adverts**: `VERTICAL_GUEST`, `TARGETED_LOCAL`, and `ALL_USERS` tiers targeting `UNREGISTERED`, `ARTISAN`, `SITE_ENGINEER`, `SELLER`, `CLIENT`, or `ALL`, plus vertical, state, LGA, and market/place filters.
- **Hard Subscription Enforcement**: Free Artisans/Engineers (after 60-day trial) and Free Shops cannot upload R2 images (`lockedReason` + server check); Pro/Featured Shop unlocks R2 uploads, Flash Deals, bulk CSV import, branded PDF export, and tool leasing.

## Environment Variables (All Platforms)
See `website/.env.example`:
| Variable | Required | Purpose |
|---|---|---|
| `SUPABASE_URL` | Yes | Supabase Project URL |
| `SUPABASE_ANON_KEY` | Yes | Public `anon` key (never `service_role`) |
| `TURSO_API_ENDPOINT` | No | `sitesabi-turso-api` Worker URL for materials & ratings |
| `CLOUDINARY_CLOUD_NAME` | No | Cloudinary Free cloud name (advert banners only) |
| `CLOUDINARY_UPLOAD_PRESET` | No | Unsigned preset name (never API secret) |
| `R2_UPLOAD_ENDPOINT` | No | `sitesabi-r2-media` Worker URL (profile/shop/product/tool images) |
| `R2_PUBLIC_BASE_URL` | No | Public R2 custom domain / `r2.dev` base URL |
| `DEFAULT_COUNTRY_CALL_PREFIX` | No | Defaults to `+234` |
| `APP_DOWNLOAD_NOTE` | No | Defaults to `Powered by SiteSabi` |

## Security Notes
- Zero `innerHTML` / `outerHTML` / `document.write` across `app.js`, `portal.js`, `icons.js`, `cloudinary.js`, `r2-media.js`, and `turso-client.js`.
- `build-config.mjs` rejects any `service_role` JWT passed as `SUPABASE_ANON_KEY`.
- Never place Turso auth tokens, R2 secret keys, or Cloudinary API secrets in the browser.
