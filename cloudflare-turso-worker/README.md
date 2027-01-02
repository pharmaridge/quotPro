<!-- AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification. -->
# SiteSabi Turso DB Gateway Worker

Zero-secret-leak Cloudflare Worker bridging Android & Web PWA clients to **Turso DB (libSQL)** for **Materials (`seller_products`)**, **Ratings (`directory_ratings`)**, and **Price-Change Events (`material_price_change_events`)**.

Auth, accounts, subscriptions, adverts, flash deals, and tool leasing stay on **Supabase PostgreSQL**.

## Setup Steps

1. Create a Turso database:
   ```bash
   turso db create sitesabi-market
   turso db shell sitesabi-market < ../turso/schema.sql
   turso db show sitesabi-market --url
   turso db tokens create sitesabi-market
   ```
2. Configure secrets in Cloudflare (never commit them):
   ```bash
   cd cloudflare-turso-worker
   npx wrangler secret put TURSO_DATABASE_URL   # convert libsql://... to https://...
   npx wrangler secret put TURSO_AUTH_TOKEN
   npx wrangler secret put SUPABASE_URL
   npx wrangler secret put SUPABASE_ANON_KEY
   ```
3. Deploy:
   ```bash
   npx wrangler deploy
   ```
4. Add the deployed Worker URL as `TURSO_API_ENDPOINT` in:
   - Root `.env` / AI Studio Secrets panel (Android `BuildConfig.TURSO_API_ENDPOINT`)
   - Web hosting Environment Variables (`TURSO_API_ENDPOINT`)

If `TURSO_API_ENDPOINT` is blank, Android & Web automatically fall back to the matching Supabase RPCs so the app works immediately.
