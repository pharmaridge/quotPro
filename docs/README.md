<!-- AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification. -->
# SiteSabi Documentation & Marketing Kit

This folder contains printable PDF runbooks you can view offline right after pulling the repository.

## Deployment Guides (`/docs/`)

| File | Pages | Contents |
|---|---|---|
| [`SiteSabi_Cloudflare_Deployment_Guide.pdf`](./SiteSabi_Cloudflare_Deployment_Guide.pdf) | 4 (A4) | Full terminal-first guide for Supabase SQL, Turso DB + `sitesabi-turso-api`, Cloudflare R2 + `sitesabi-r2-media`, Cloudinary Free, Web PWA on Cloudflare Workers Static Assets & Cloudflare Pages, env vars, custom domain DNS, CORS hardening, logs & rollback. |
| [`SiteSabi_PlayStore_Deployment_Guide.pdf`](./SiteSabi_PlayStore_Deployment_Guide.pdf) | 4 (A4) | Full Android release guide: `applicationId` & SDK specs, upload keystore generation, signed `.aab` build commands, Play Policy & permission audit, Data Safety table, Store Listing copy, Internal → Closed (12 testers / 14 days) → Production rollout, updates & troubleshooting. |

### Regenerate These PDFs

```bash
python3 scripts/generate_deployment_docs.py
```

## Marketing Flyers Suite (`/public/flyers/`)

All flyers use the **SiteSabi** Emerald (`#0C5939`) & Brass (`#E5A93C`) identity, human-free architectural imagery, consistent **Service Space**, **Materials Market**, **Peer-to-Peer Tool Leasing**, and **Seller Price Lists & Discount Quote Studio** (optional 7.5% VAT + A4 PDF), all 25 verticals, 30-day free trial → Forever Free / Pro & Free Forever / Featured Shop plans, Tiered Adverts, `sitesabi.com`, and direct WhatsApp/Call CTAs.

| File | Size / Format | Best Use |
|---|---|---|
| `public/SiteSabi_Marketing_Flyer.pdf` | A5 (148 × 210 mm, 2-sided) | Primary handout copy |
| `public/flyers/SiteSabi_Flyer_A4_Master.pdf` | A4 (210 × 297 mm, 2-sided) | Wall poster, office brochure & pitch deck |
| `public/flyers/SiteSabi_Flyer_A5_TwoSided.pdf` | A5 (148 × 210 mm, 2-sided) | Field distributor flyer |
| `public/flyers/SiteSabi_Flyer_A6_Pocket.pdf` | A6 (105 × 148 mm, 2-sided) | Shop counter card & pocket handout |
| `public/flyers/SiteSabi_Flyer_Square_1080x1080.{pdf,png}` | 1:1 (1080 × 1080 px) | Instagram, Facebook & WhatsApp feed posts |
| `public/flyers/SiteSabi_Flyer_Story_9x16.{pdf,png}` | 9:16 (1080 × 1920 px) | WhatsApp Status, Instagram Stories & Reels |
| `public/flyers/SiteSabi_Flyer_Banner_1200x628.{pdf,png}` | Landscape (1200 × 628 px) | Link previews, web banners & Play Store feature graphic source |

### Regenerate All Flyers

```bash
python3 scripts/generate_marketing_flyers_suite.py
```
