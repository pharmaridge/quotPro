<!-- AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification. -->
# Quote Ridge Market Place — Web App & PWA

A mobile-first, installable Progressive Web App (PWA) wired to Supabase RPCs with automatic **Vercel environment-variable builds**, compact cards sized so 2–3 cards fit on a mobile screen without scrolling, and a built-in **Sign In & Role Portal** for **Admin**, **Sellers**, **Artisans**, and **Site Engineers**.

## Landing Screen (Market Place Hub)
Three compact horizontal cards on mobile (3-column grid on desktop) all fit cleanly on one screen under **Quote Ridge Market Place**:
1. **Service Place** — Artisans & Site Engineers by trade vertical (25 trades), phone, and map pin.
2. **Materials Place** — Building material shops filtered State → LGA → Market/Plaza → Category → Inventory & negotiable prices.
3. **Account Sign In / My Portal** — Sign in as Admin (Owner), Seller / Shop, Artisan, or Site Engineer.

A compact mobile bottom navigation bar (`Market`, `Services`, `Materials`, `Sign In` / role) and persistent sticky branded header (`+ Install`, `★ Rate Name`, `Sign In`) make navigation effortless.

## Navigation Flows

### Service Place (3 Steps)
1. **Vertical Cards** — One card per trade vertical (25 verticals) showing Artisan & Site Engineer counts.
2. **Service Providers** — Filtered by role, state, LGA, area, and search, with toggleable **OpenStreetMap + Leaflet** map view and quick `Call` / `WhatsApp` / `Email` actions.
3. **Full Provider Details** — Contact details, address, GPS coordinates, embedded free-tier OpenStreetMap pin card, directions link, ratings/reviews panel, and clickable trade verticals.

### Materials Place (5 Steps)
1. **Select State Cards** — All 36 Nigerian states + FCT Abuja with live shop, market, and item counts.
2. **LGA Dropdown & Market / Plaza Cards** — Filter LGAs via dropdown, pick any Market/Plaza card, or view all markets & shops.
3. **Category / Vertical Cards** — Pick a specific product category card or view all categories.
4. **Seller Shop Cards** — Business/shop name, alphanumeric shop number, owner, sales attendant, phones, email, address, GPS coordinates, map view toggle, categories, stock summary, and quick contact actions.
5. **Full Shop Inventory** — Hero shop header, embedded OpenStreetMap pin card, KPI counters (`Total`, `In Stock`, `Out of Stock`, `Negotiable`), search/category/stock/negotiable filters, **Best (Highest Rated + Cheapest)** default ranking, product ratings, and inquiry modal.

### Account Sign In & Role Dashboards (`portal.js`)
- **Admin (Owner)** — View/filter accounts, create new users, update subscriptions & plan status, reset passwords, revoke user devices, and update owner payment/pricing settings.
- **Seller / Shop** — Manage live shop inventory (`list_my_seller_products`, `upsert_my_seller_product`, `delete_my_seller_product`), edit shop profile + GPS pin, and change password.
- **Artisan & Site Engineer** — View subscription/plan status KPIs, jump into Service Place or Materials Place, edit profile + GPS pin, and change password.

## Ratings (Guest Device-ID & Verified Accounts)
- Visitors without an account can rate Service Providers, Seller Shops, and Materials using their persistent browser Device ID (`qr_device_id`) and required display name (`qr_rater_name`).
- Signed-in users automatically rate as **Verified** accounts (`p_user_id` + `p_session_token`), strictly enforcing **1 rating per user and 1 rating per device** (`get_my_directory_rating` + `submit_directory_rating`).

## Progressive Web App (PWA)
- Branded icons in `website/icons/` (`icon-192.png`, `icon-512.png`, `icon-maskable-512.png`, `apple-touch-icon.png`).
- `manifest.webmanifest` + `sw.js` caches the app shell for fast loads and offline access while **never caching** `config.js`, `/rest/v1/`, or external map tiles.
- Native **+ Install** prompt button appears automatically in the header on supported browsers.

## Vercel Deployment (Environment Variables)
`website/vercel.json` and `website/package.json` run `node build-config.mjs` automatically on every deploy to generate `website/config.js` safely from Vercel Environment Variables:

| Variable (any one supported prefix) | Purpose |
|---|---|
| `SUPABASE_URL` (or `NEXT_PUBLIC_SUPABASE_URL` / `VITE_SUPABASE_URL` / `PUBLIC_SUPABASE_URL`) | Your Supabase Project URL |
| `SUPABASE_ANON_KEY` (or `NEXT_PUBLIC_SUPABASE_ANON_KEY` / `VITE_SUPABASE_ANON_KEY` / `PUBLIC_SUPABASE_ANON_KEY`) | Your Supabase public **`anon`** key (never `service_role`) |

1. Set the Vercel Project **Root Directory** to `website`.
2. Add `SUPABASE_URL` and `SUPABASE_ANON_KEY` in Vercel → **Settings → Environment Variables**.
3. Push to GitHub — Vercel runs `npm run build` (`node build-config.mjs`) and deploys automatically.
4. Ensure `../supabase/schema.sql` has been executed in your Supabase SQL Editor.

For local testing without Vercel, you may fill in `website/config.js` locally (do not commit real keys) and run `python3 -m http.server 8080` inside `website/`.

## Security Notes
- Never put your Supabase `service_role` key in Vercel client env vars or `config.js`.
- `build-config.mjs` serializes values via `JSON.stringify` and skips overwriting a populated local `config.js` when env vars are unset.
- `app.js` and `portal.js` render all server data, reviews, and popups via safe DOM APIs (`createElement` / `textContent`) with zero `innerHTML` string interpolation.
- `vercel.json` disables caching on `/sw.js` and `/config.js` so deploys update immediately.
