<!-- AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification. -->
# SiteSabi — First-Time Production Setup Checklist

Complete these steps once when launching **SiteSabi** (`com.aistudio.naijaquote.qtzmwp`) on Supabase, Cloudflare, Turso, Cloudinary, and Google Play Store.

## 1. Supabase PostgreSQL Setup (Required)
1. Create a new Supabase project.
2. Open **SQL Editor → New Query**.
3. Paste and run the entire **`/supabase/schema.sql`** (idempotent — sets up **16 tables** and **59 `SECURITY DEFINER` RPCs**, including Section 24: `subscription_plans`, `portfolio_samples`, `about_page_content`, `advert_packages`).
4. Copy **Project URL** (`SUPABASE_URL`) and **anon public key** (`SUPABASE_ANON_KEY`). **Never** use `service_role` in Android or Web.

## 2. First-Run App Owner (Admin) Bootstrap
- Launch the **SiteSabi Android app** while connected to Supabase.
- Because the database starts with **`0` admin accounts**, the app automatically shows the exclusive **First-Run App Owner Setup** screen (`has_any_admin` → `bootstrap_first_admin`).
- Create your Owner account (`role = ADMIN`). As soon as 1 admin exists, the setup screen locks permanently and all future launches go straight to the public Marketplace Home & Sign In screen.
- From **Owner → Plans / Adverts / About Us**, verify official contacts (**WhatsApp: `07043979846`**, **Call: `07019923947`**), pricing, team ranks (Founder **Mohammed Hayatudeen Yusuf (mhyusuf)**), and payment bank details.

## 3. Cloudflare R2 Media Worker (Shop, Artisan, Product, Tool, Sample & Team Photos)
1. Create a free Cloudflare R2 bucket (10 GB free, zero egress fees) and connect a public domain / `r2.dev` URL (`R2_PUBLIC_BASE_URL`).
2. Deploy **`cloudflare-r2-worker/worker.js`** with Wrangler (`npx wrangler deploy`) and configure its R2 binding + `SUPABASE_URL` / `SUPABASE_ANON_KEY` vars.
3. Save the deployed worker URL as `R2_UPLOAD_ENDPOINT`.
4. Allowed upload folders: `logos`, `products`, `tools`, `samples`, `team`.

## 4. Cloudinary Free (Advert Banners ONLY)
1. Create a free Cloudinary account and copy your `CLOUDINARY_CLOUD_NAME`.
2. Create an **Unsigned Upload Preset** (`CLOUDINARY_UPLOAD_PRESET`) restricted to images (`jpg/png/webp`) for Admin-managed advert banners only.

## 5. Turso DB Read-Offload (Optional)
1. Deploy your Turso edge database & gateway worker (`turso/`) for materials & ratings read offload.
2. Save the public worker URL as `TURSO_API_ENDPOINT`.

## 6. Web PWA Deploy & SEO (Cloudflare Pages / Workers Static Assets)
1. Set environment variables in Cloudflare dashboard (mirroring `website/.env.example`): `SUPABASE_URL`, `SUPABASE_ANON_KEY`, `SITE_URL`, `ADMIN_WHATSAPP=07043979846`, `ADMIN_PHONE=07019923947`, plus optional `R2_*`, `CLOUDINARY_*`, `TURSO_API_ENDPOINT`.
2. Build command: **`node website/build-config.mjs --dist`** (or `npm run build` inside `website/`).
3. Publish directory: **`website/dist`**.
4. Verify live SEO files:
   - `https://<your-domain>/robots.txt`
   - `https://<your-domain>/sitemap.xml`
   - `https://<your-domain>/assets/og-image.png`
   - `https://<your-domain>/manifest.webmanifest`
5. Submit `https://<your-domain>/sitemap.xml` in **Google Search Console** and update canonical URLs in `website/index.html`, `robots.txt`, and `sitemap.xml` if your live domain differs from `https://sitesabi.com`.

## 7. Google Play Store Release Checklist
- **Secrets Panel**: Add `SUPABASE_URL`, `SUPABASE_ANON_KEY`, and optional `R2_*`, `CLOUDINARY_*`, `TURSO_API_ENDPOINT` in AI Studio **Secrets** (never commit `.env` or use `local.properties`).
- **Signing**: Configure `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD` in CI for release AAB builds (never modify `debug.keystore` or `signingConfigs`).
- **App Identity**: `app_name = SiteSabi` (≤ 30 chars, clean), `applicationId = com.aistudio.naijaquote.qtzmwp`, custom adaptive power-sign (`1` in `0`) launcher icon on `#0A452F`.
- **Policy Verified**: Zero broad storage/media permissions, foreground location only, zero 3P ad SDKs, `quoteridge_session` excluded from Auto Backup & Device Transfer.
- **Full Guides**: See `docs/SiteSabi_Cloudflare_Deployment_Guide.pdf` and `docs/SiteSabi_PlayStore_Deployment_Guide.pdf`.
