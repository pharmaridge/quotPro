<!-- AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification. -->
# Quote Ridge Public Directory Website

A zero-build static web directory that lets prospective clients discover active **Artisans**, **Site Engineers**, **Building Material Sellers / Shops**, and **live Seller Products** registered in Quote Ridge.

## Features
- **3 Directory Views**:
  - **Artisans & Engineers** — filter by role (`Artisan` or `Site Engineer`) and trade vertical.
  - **Sellers & Shops** — browse shops with alphanumeric shop numbers, sales attendant names, extra phone numbers, email, location, and product categories.
  - **Products & Prices** — browse live product prices, stock quantities, availability (`In Stock Only`), and pricing terms (`Negotiable Only` / `Fixed Price`).
- **Cascading Nigeria Location Filter**: **State** (36 states + FCT) → **LGA / Area Council** → **Market / Plaza / Area** (suggestions combine live Supabase locations and common markets).
- **Direct Contact Links**: one-tap `Call`, `WhatsApp`, and `Email` buttons using each provider's/seller's registered contact details.
- **Shareable Filter URLs**: active tabs and filters stay synced in the browser URL query string.

## Setup
1. Run `../supabase/schema.sql` in your Supabase SQL Editor to install the `artisan_accounts` location/seller columns, `seller_products` table, and read-only directory RPCs:
   - `public_directory_providers`
   - `public_directory_products`
   - `public_directory_locations`
2. Open `config.js` and fill in your Supabase **Project URL** and public **`anon` key** (never use your `service_role` key).
3. Serve the `website/` folder with any static host (Netlify, Vercel, GitHub Pages, Cloudflare Pages, or `python3 -m http.server 8080`).

## Security Notes
- The directory RPCs are strictly read-only (`SECURITY DEFINER`), return only **active, non-expired** subscribers (`is_active = true and subscription_end > now()`), and never expose passwords, login session tokens, admin notes, or subscription fees.
- `app.js` renders all server data via safe DOM APIs (`createElement` / `textContent`) rather than HTML string interpolation.
