# Quote Ridge — Offline-First Artisan & Site Engineer Quotations

## 1. Push from AI Studio to GitHub
1. Open the **Settings / Export menu** in Google AI Studio and choose **Push to GitHub** (or **Download ZIP** and push manually from your terminal).
2. `.env`, `debug.keystore`, and `*.jks` / `*.keystore` are excluded in `.gitignore` so secrets never enter Git.

## 2. Supabase Setup (App Owner Account Provisioning & Subscriptions)
Run `supabase/schema.sql` once in your Supabase **SQL Editor**. The Admin (App Owner) provisions Artisan and Site Engineer accounts and manages subscription limits, while projects, quotations, customer profiles, material rates, and artisan services stay offline-first on each device in Room. Printed PDFs carry the Artisan/Site Engineer's own business branding plus a `"Powered by Quote Ridge"` footer.

## 3. Pull & Build from Terminal (Debug, Staging, Release)
```bash
# Clone or pull latest changes
git clone https://github.com/<YOUR_ORG>/<YOUR_REPO>.git
cd <YOUR_REPO>
git pull origin main

# Configure Supabase secrets (read via Secrets Gradle Plugin into BuildConfig)
export SUPABASE_URL="https://YOUR_PROJECT_REF.supabase.co"
export SUPABASE_ANON_KEY="YOUR_SUPABASE_ANON_KEY"

# Optional release signing credentials (if omitted, setup_team.sh creates a local upload keystore)
export STORE_PASSWORD="your-store-password"
export KEY_PASSWORD="your-key-password"

# Automated setup: prepares .env, keystores, runs unit tests, and builds all variants
./scripts/setup_team.sh all
```

### Individual Variant Commands
```bash
gradle :app:assembleDebug                       # app/build/outputs/apk/debug/app-debug.apk
gradle :app:assembleStaging                     # app/build/outputs/apk/staging/app-staging.apk
gradle :app:assembleRelease :app:bundleRelease  # Release APK + Play Store AAB
```
