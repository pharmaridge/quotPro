<!-- AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification. -->
# Quote Ridge Public Directory Website

A zero-build static web directory styled like the Quote Ridge Android app with guided card-by-card navigation, breadcrumbs, and a persistent **Back** button.

## Navigation Flows

### Landing Page
Two entry cards greet every visitor:
1. **Service Place** — Artisans & Site Engineers
2. **Market Place** — Building Material Shops & Live Inventory

### Service Place (3 Steps)
1. **Vertical Cards** — One card per trade vertical (25 verticals) showing Artisan & Site Engineer counts.
2. **Service Providers** — Clicking a vertical shows all providers in that trade, with role/state/LGA/area/search filters and quick `Call` / `WhatsApp` / `Email` buttons.
3. **Full Provider Details** — Clicking any provider card opens a dedicated full-detail page with all contact numbers, email, full location, address, clickable trade verticals, and last updated date.

### Market Place (5 Steps)
1. **Select State Cards** — All 36 Nigerian states + FCT Abuja with live shop, market, and product counts.
2. **LGA Dropdown & Market / Plaza Cards** — Filter LGAs via dropdown, pick any Market/Plaza card, choose **General / Unspecified Area** (if any shops lack a market name), or tap **View All Markets & Shops**.
3. **Category / Vertical Cards** — Pick a specific product category card or tap **View All Categories**.
4. **Seller Shop Cards** — Displays business/shop name, alphanumeric shop number, owner, sales attendant, phones, email, address, location, categories, stock summary, and quick contact actions.
5. **Full Shop Inventory** — Clicking any shop card opens its full inventory with hero shop header, KPI counters (`Total`, `In Stock`, `Out of Stock`, `Negotiable`), search/category/stock/negotiable filters, product pricing, MOQ, SKU, brand/spec, and product inquiry modal with prefilled WhatsApp message.

## Setup
1. Run `../supabase/schema.sql` in your Supabase SQL Editor to install/update the `artisan_accounts` columns, `seller_products` table, and read-only directory RPCs:
   - `public_directory_providers`
   - `public_directory_products` (updated with optional `p_seller_user_id` for exact shop inventory lookup; website also falls back cleanly if an older 7-param version is deployed)
   - `public_directory_locations`
2. Open `config.js` and fill in your Supabase **Project URL** and public **`anon` key** (never put your `service_role` key here).
3. Serve the `website/` folder with any static host (Netlify, Vercel, GitHub Pages, Cloudflare Pages, or `python3 -m http.server 8080`).

## Security Notes
- Directory RPCs are strictly read-only (`SECURITY DEFINER`), return only **active, non-expired** subscribers (`is_active = true and subscription_end > now()`), and never expose passwords, session tokens, admin notes, or subscription fees.
- `app.js` renders all server data via safe DOM APIs (`createElement` / `textContent`) with zero HTML string interpolation.
