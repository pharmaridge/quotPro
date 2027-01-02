<!-- AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification. -->
# SiteSabi Cloudflare R2 Media Worker

Stores **Shop, Seller, Artisan, Engineer, Product, Tool, and Flash Deal** images on Cloudflare R2 (10 GB free, zero egress fees) with **hard server-side subscription enforcement**.

Advert banner images are **rejected** here and routed to **Cloudinary Free** instead.

## Deploy
```bash
cd cloudflare-r2-worker
npx wrangler r2 bucket create sitesabi-media
npx wrangler deploy
```

Set `PUBLIC_BASE_URL`, `SUPABASE_URL`, and `SUPABASE_ANON_KEY` in Cloudflare Worker Variables/Secrets, then set `R2_UPLOAD_ENDPOINT` and `R2_PUBLIC_BASE_URL` in Android Secrets and Web hosting env vars.
