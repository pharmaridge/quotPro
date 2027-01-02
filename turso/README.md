<!-- AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification. -->
# SiteSabi Turso DB Schema

Stores **Materials Place (`seller_products`)**, **Directory Ratings (`directory_ratings`)**, and **Price-Change Events (`material_price_change_events`)** on Turso DB (libSQL).

Supabase PostgreSQL keeps Auth, accounts, devices, subscriptions, tool leasing, flash deals, advert targeting, and quota enforcement.

## Apply Schema
```bash
turso db create sitesabi-market
turso db shell sitesabi-market < turso/schema.sql
```

Then deploy `/cloudflare-turso-worker/` and set `TURSO_API_ENDPOINT` on Android and Web.
