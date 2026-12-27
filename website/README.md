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
2. **Service Providers** — Clicking a vertical shows all providers in that trade, with role/state/LGA/area/search filters, toggleable **Map View (OpenStreetMap + Leaflet)** showing pinned providers, GPS chips, and quick `Call` / `WhatsApp` / `Email` buttons.
3. **Full Provider Details** — Clicking any provider card opens a dedicated full-detail page with all contact numbers, email, full location, address, GPS coordinates, embedded free-tier OpenStreetMap pin card with `Open in OpenStreetMap` & `Directions` links, clickable trade verticals, and last updated date.

### Market Place (5 Steps)
1. **Select State Cards** — All 36 Nigerian states + FCT Abuja with live shop, market, and product counts.
2. **LGA Dropdown & Market / Plaza Cards** — Filter LGAs via dropdown, pick any Market/Plaza card, choose **General / Unspecified Area** (if any shops lack a market name), or tap **View All Markets & Shops**.
3. **Category / Vertical Cards** — Pick a specific product category card or tap **View All Categories**.
4. **Seller Shop Cards** — Displays business/shop name, alphanumeric shop number, owner, sales attendant, phones, email, address, location, GPS coordinates, toggleable **Map View (OpenStreetMap + Leaflet)** for pinned shops, categories, stock summary, and quick contact actions.
5. **Full Shop Inventory** — Clicking any shop card opens its full inventory with hero shop header, embedded OpenStreetMap pin card (`Open in OpenStreetMap` & `Directions`), KPI counters (`Total`, `In Stock`, `Out of Stock`, `Negotiable`), search/category/stock/negotiable filters, product pricing, MOQ, SKU, brand/spec, and product inquiry modal with GPS links & prefilled WhatsApp message.

## Free-Tier Maps (Zero API Key)
- Uses **Leaflet 1.9.4** + **OpenStreetMap** raster tiles (`© OpenStreetMap contributors`) — no paid key, no billing setup, and no secrets in `config.js`.
- If a device is offline or the Leaflet CDN is unreachable, maps degrade gracefully to direct `Open in OpenStreetMap` and Google Maps `Directions` links.

## Setup
1. Run `../supabase/schema.sql` in your Supabase SQL Editor to install/update the `artisan_accounts` columns (including `latitude`, `longitude`, `location_updated_at`), `seller_products` table, and read-only directory RPCs:
   - `public_directory_providers` (returns `latitude`, `longitude`, `location_updated_at`)
   - `public_directory_products` (returns shop coordinates + optional `p_seller_user_id` for exact shop inventory lookup; website also falls back cleanly if an older 7-param version is deployed)
   - `public_directory_locations`
2. Open `config.js` and fill in your Supabase **Project URL** and public **`anon` key** (never put your `service_role` key here).
3. Serve the `website/` folder with any static host (Netlify, Vercel, GitHub Pages, Cloudflare Pages, or `python3 -m http.server 8080`).

## Security Notes
- Directory RPCs are strictly read-only (`SECURITY DEFINER`), return only **active, non-expired** subscribers (`is_active = true and subscription_end > now()`), and never expose passwords, session tokens, admin notes, or subscription fees.
- `app.js` renders all server data and Leaflet popups via safe DOM APIs (`createElement` / `textContent`) with zero `innerHTML` string interpolation.
