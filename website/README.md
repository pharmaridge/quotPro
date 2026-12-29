<!-- AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification. -->
# BuildAhia Market Place — Web App & PWA

A mobile-first, installable Progressive Web App (PWA) wired to Supabase RPCs with **one unified build** (`npm run build`) that deploys cleanly to **Vercel**, **Cloudflare Pages**, **Cloudflare Workers (Static Assets)**, **Netlify**, **Render**, **Firebase Hosting**, or **GitHub Pages** — zero bundler required.

## Landing Screen (Market Place Hub)
Three compact cards under **BuildAhia Market Place**, live **Advert Subscription Banners**, plus a live **Contact Admin** card (WhatsApp & Call from `get_subscription_payment_settings`):
1. **Service Place** — Artisans & Site Engineers by trade vertical (25 trades), phone, distance, directions, ratings, and map pin.
2. **Materials Place** — Building material shops filtered by category, search, State, cascading LGA, Market/Plaza, distance, directions, and OpenStreetMap pin.
3. **Account Sign In / My Portal** — Sign in as Admin (Owner), Seller / Shop, Artisan, or Engineer.

## Navigation Flows

### Service Place (3 Steps)
1. **Vertical Cards** — One card per trade vertical (25 verticals) with live Artisan & Engineer counts.
2. **Service Providers** — Filtered by role, state, LGA, area, and search, with GPS distance, **Nearest First** sort, **Get Directions**, toggleable **OpenStreetMap + Leaflet** map view, and `Call` / `WhatsApp` / `Email` actions.
3. **Full Provider Details** — Contact details, address, GPS pin card, directions link, ratings/reviews panel, and clickable trade verticals.

### Materials Place (3 Steps)
1. **Category / Vertical Cards** — Pick a building material category or view all categories.
2. **Seller Shops & Filters** — Unified filter panel matching Service Place (Search, State, cascading LGA, Market/Plaza, Clear Filters), GPS distance, **Nearest First** sort, **Get Directions**, and toggleable OpenStreetMap view.
3. **Full Shop Inventory** — Hero shop header, embedded OpenStreetMap pin card, KPI counters (`Total`, `In Stock`, `Out of Stock`, `Negotiable`), search/category/stock/negotiable filters, **Best (Highest Rated + Cheapest)** default ranking, product ratings, and inquiry modal.

### Account Sign In & Role Dashboards (`portal.js`)
- **Admin (Owner)** — View/filter accounts, configure per-user **`FREE` / `PAID` / `PREMIUM`** plan tiers (`PREMIUM` always ranks first across search & directory results), manage **Advert Subscriptions** (banners, placements, schedule, priority), create new users, update subscriptions, reset passwords, revoke user devices, and update owner payment/pricing/contact settings.
- **Seller / Shop** — Manage live shop inventory with **Cloudinary product photo uploads**, edit shop profile + logo + GPS pin, and change password.
- **Artisan & Engineer** — View subscription/plan status KPIs, jump into Service Place or Materials Place, edit profile + business logo + GPS pin, and change password.

## Environment Variables (All Platforms)
Set these in your host's Environment Variables dashboard (see `.env.example`):

| Variable (any one supported prefix) | Required | Purpose |
|---|---|---|
| `SUPABASE_URL` (or `NEXT_PUBLIC_SUPABASE_URL` / `VITE_SUPABASE_URL` / `PUBLIC_SUPABASE_URL` / `NUXT_PUBLIC_SUPABASE_URL` / `REACT_APP_SUPABASE_URL` / `CF_PAGES_SUPABASE_URL`) | Yes | Your Supabase Project URL |
| `SUPABASE_ANON_KEY` (or matching `*_ANON_KEY` variant above) | Yes | Your Supabase public **`anon`** key (never `service_role`) |
| `CLOUDINARY_CLOUD_NAME` | No | Cloudinary free-tier cloud name for unsigned image uploads (logos, products, tools, advert banners) |
| `CLOUDINARY_UPLOAD_PRESET` | No | Cloudinary **unsigned** upload preset name (never put an API secret here) |
| `DEFAULT_COUNTRY_CALL_PREFIX` | No | Defaults to `+234` |
| `APP_DOWNLOAD_NOTE` | No | Defaults to `Powered by BuildAhia` |
| `ADMIN_PHONE` / `ADMIN_WHATSAPP` | No | Optional fallback before live Admin settings load |

`npm run build` runs `node build-config.mjs --dist`, which:
1. Validates the key is **not** a `service_role` JWT (aborts build if accidentally passed).
2. Writes `website/config.js` safely via `JSON.stringify`.
3. Emits a clean deploy-only bundle into `website/dist/` (runtime web files, `icons/`, `config.js`, and `_headers` — no build scripts or config files exposed).

## Deploy Anywhere (Root Directory = `website`)

| Platform | Config File Included | Build Command | Output / Publish Dir |
|---|---|---|---|
| **Vercel** | `vercel.json` | `npm run build` | `dist` |
| **Cloudflare Pages** | `_headers` | `npm run build` | `dist` |
| **Cloudflare Workers (Static Assets)** | `wrangler.jsonc` + `_headers` | `npm run build` (`npx wrangler deploy`) | `./dist` |
| **Netlify** | `netlify.toml` + `_headers` | `npm run build` | `dist` |
| **Render (Static Site)** | — | `npm run build` | `dist` |
| **Firebase Hosting** | `firebase.json` | `npm run build` (`firebase deploy --only hosting`) | `dist` |
| **GitHub Pages** | — | `npm run build` in Actions | `website/dist` |

### Quick Platform Notes
- **Vercel**: Connect your GitHub repo, set **Root Directory** to `website`, add `SUPABASE_URL` & `SUPABASE_ANON_KEY`, deploy. `vercel.json` handles build, output (`dist`), headers, and SPA fallback automatically.
- **Cloudflare Pages**: Connect your GitHub repo, set **Root directory** to `website`, **Framework preset** `None`, **Build command** `npm run build`, **Build output directory** `dist`, add `SUPABASE_URL` & `SUPABASE_ANON_KEY` under **Settings → Environment variables**, and deploy. `_headers` is applied automatically.
- **Cloudflare Workers (Static Assets)**: From `website/`, run `npx wrangler deploy` (Worker name: `buildahia`, or connect GitHub to Workers Builds with Root directory `website`). Add `SUPABASE_URL`, `SUPABASE_ANON_KEY`, `CLOUDINARY_CLOUD_NAME`, and `CLOUDINARY_UPLOAD_PRESET` as Build Variables in Cloudflare so `npm run build` bakes `dist/config.js` at deploy time.
- **Netlify**: Connect your GitHub repo, set **Base directory** to `website` (auto-reads `netlify.toml`), add `SUPABASE_URL` & `SUPABASE_ANON_KEY`, deploy.
- **Render**: Create a **Static Site**, Root Directory `website`, Build Command `npm run build`, Publish Directory `dist`, add env vars, deploy.
- **Firebase Hosting**: From `website/`, run `SUPABASE_URL=... SUPABASE_ANON_KEY=... npm run build && firebase deploy --only hosting`.
- **Database prerequisite**: Run `../supabase/schema.sql` in your Supabase SQL Editor first.

### Local Testing
Fill `website/config.js` locally (never commit real keys), then run `python3 -m http.server 8080` inside `website/` (or run `npm run build` and serve `website/dist/`).

## Security Notes
- Never put your Supabase `service_role` key in client env vars or `config.js` — `build-config.mjs` explicitly rejects `service_role` JWTs.
- `app.js`, `portal.js`, and `icons.js` render all server data and SVG icons via safe DOM APIs (`createElement` / `createElementNS` / `textContent`) with zero `innerHTML` string interpolation.
- `/sw.js` and `/config.js` are served with `no-cache, no-store, must-revalidate` across all configured hosts so new deploys update immediately.
