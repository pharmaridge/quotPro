// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
/**
 * SiteSabi cross-platform build-time config & static bundle generator.
 * Works on Vercel, Cloudflare Pages, Cloudflare Workers (Static Assets),
 * Netlify, Render, Firebase Hosting, GitHub Pages, and local dev.
 *
 * Reads ONLY public values from process.env (never service_role or API secrets!)
 * and writes `website/config.js` safely via JSON.stringify.
 * Pass `--dist` to emit a clean deploy-only bundle in `website/dist/`.
 */
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const outFile = path.join(__dirname, "config.js");
const distDir = path.join(__dirname, "dist");
const emitDist = process.argv.includes("--dist");

const RUNTIME_FILES = [
    "index.html",
    "styles.css",
    "locations.js",
    "icons.js",
    "cloudinary.js",
    "r2-media.js",
    "turso-client.js",
    "growth.js",
    "price-list.js",
    "portal.js",
    "app.js",
    "config.js",
    "safe-guards.js",
    "manifest.webmanifest",
    "robots.txt",
    "sitemap.xml",
    "sw.js",
    "_headers"
];
const RUNTIME_DIRS = ["icons", "assets"];

function pickEnv(names) {
    for (const name of names) {
        const val = String(process.env[name] || "").trim();
        if (val) return val;
    }
    return "";
}

function assertNotServiceRoleKey(key) {
    if (!key) return;
    if (String(key).trim().toLowerCase().startsWith("sb_secret_")) {
        throw new Error(
            "Refusing to build: SUPABASE_ANON_KEY contains an sb_secret_ key. " +
            "Use the public anon/publishable key only."
        );
    }
    const parts = key.split(".");
    if (parts.length !== 3) return;
    try {
        const b64 = parts[1].replace(/-/g, "+").replace(/_/g, "/");
        const padded = b64 + "=".repeat((4 - (b64.length % 4)) % 4);
        const payload = JSON.parse(Buffer.from(padded, "base64").toString("utf8"));
        if (String(payload?.role || "").toLowerCase() === "service_role") {
            throw new Error(
                "Refusing to build: SUPABASE_ANON_KEY contains a service_role JWT. " +
                "Use the public anon key only."
            );
        }
    } catch (err) {
        if (err && String(err.message || "").startsWith("Refusing to build:")) {
            throw err;
        }
    }
}

function copyDirRecursive(srcDir, destDir) {
    fs.mkdirSync(destDir, { recursive: true });
    for (const entry of fs.readdirSync(srcDir, { withFileTypes: true })) {
        const srcPath = path.join(srcDir, entry.name);
        const destPath = path.join(destDir, entry.name);
        if (entry.isDirectory()) {
            copyDirRecursive(srcPath, destPath);
        } else if (entry.isFile()) {
            fs.copyFileSync(srcPath, destPath);
        }
    }
}

function buildDistBundle() {
    fs.rmSync(distDir, { recursive: true, force: true });
    fs.mkdirSync(distDir, { recursive: true });

    for (const file of RUNTIME_FILES) {
        const src = path.join(__dirname, file);
        if (fs.existsSync(src)) {
            fs.copyFileSync(src, path.join(distDir, file));
        }
    }
    for (const dir of RUNTIME_DIRS) {
        const src = path.join(__dirname, dir);
        if (fs.existsSync(src)) {
            copyDirRecursive(src, path.join(distDir, dir));
        }
    }
    console.log("[build-config] Emitted clean static bundle in website/dist/.");
}

function isPlaceholder(val) {
    if (!val) return true;
    const upper = String(val).trim().toUpperCase();
    return upper.includes("YOUR_PROJECT_REF") ||
        upper.includes("YOUR_SUPABASE_ANON_KEY") ||
        upper.includes("YOUR_TURSO_") ||
        upper.includes("YOUR_CLOUDINARY_") ||
        upper.includes("YOUR_R2_");
}

function loadDotEnvIfPresent(filePath) {
    if (!fs.existsSync(filePath)) return;
    const raw = fs.readFileSync(filePath, "utf8");
    for (const line of raw.split(/\r?\n/)) {
        const trimmed = line.trim();
        if (!trimmed || trimmed.startsWith("#")) continue;
        const eqIdx = trimmed.indexOf("=");
        if (eqIdx <= 0) continue;
        const key = trimmed.slice(0, eqIdx).trim();
        if (!key || (process.env[key] && String(process.env[key]).trim() !== "")) continue;
        let value = trimmed.slice(eqIdx + 1).trim();
        if ((value.startsWith("\"") && value.endsWith("\"")) || (value.startsWith("'") && value.endsWith("'"))) {
            value = value.slice(1, -1);
        }
        if (value && !isPlaceholder(value)) {
            process.env[key] = value;
        }
    }
}

// Automatically load local .env files (website/.env.local, website/.env, repo .env) without overriding CI/host env vars.
loadDotEnvIfPresent(path.join(__dirname, ".env.local"));
loadDotEnvIfPresent(path.join(__dirname, ".env"));
loadDotEnvIfPresent(path.join(__dirname, "..", ".env"));

const supabaseUrl = (() => {
    const v = pickEnv([
        "SUPABASE_URL",
        "NEXT_PUBLIC_SUPABASE_URL",
        "VITE_SUPABASE_URL",
        "PUBLIC_SUPABASE_URL",
        "NUXT_PUBLIC_SUPABASE_URL",
        "REACT_APP_SUPABASE_URL",
        "CF_PAGES_SUPABASE_URL"
    ]);
    return isPlaceholder(v) ? "" : v;
})();

const supabaseAnonKey = (() => {
    const v = pickEnv([
        "SUPABASE_ANON_KEY",
        "NEXT_PUBLIC_SUPABASE_ANON_KEY",
        "VITE_SUPABASE_ANON_KEY",
        "PUBLIC_SUPABASE_ANON_KEY",
        "NUXT_PUBLIC_SUPABASE_ANON_KEY",
        "REACT_APP_SUPABASE_ANON_KEY",
        "CF_PAGES_SUPABASE_ANON_KEY"
    ]);
    return isPlaceholder(v) ? "" : v;
})();

assertNotServiceRoleKey(supabaseAnonKey);

const r2UploadEndpoint = (() => {
    const v = pickEnv([
        "R2_UPLOAD_ENDPOINT",
        "NEXT_PUBLIC_R2_UPLOAD_ENDPOINT",
        "VITE_R2_UPLOAD_ENDPOINT",
        "PUBLIC_R2_UPLOAD_ENDPOINT"
    ]);
    return isPlaceholder(v) ? "" : v;
})();
const r2PublicBaseUrl = (() => {
    const v = pickEnv([
        "R2_PUBLIC_BASE_URL",
        "NEXT_PUBLIC_R2_PUBLIC_BASE_URL",
        "VITE_R2_PUBLIC_BASE_URL",
        "PUBLIC_R2_PUBLIC_BASE_URL"
    ]);
    return isPlaceholder(v) ? "" : v;
})();

const cloudinaryCloudName = (() => {
    const v = pickEnv([
        "CLOUDINARY_CLOUD_NAME",
        "NEXT_PUBLIC_CLOUDINARY_CLOUD_NAME",
        "VITE_CLOUDINARY_CLOUD_NAME",
        "PUBLIC_CLOUDINARY_CLOUD_NAME"
    ]);
    return isPlaceholder(v) ? "" : v;
})();
const cloudinaryUploadPreset = (() => {
    const v = pickEnv([
        "CLOUDINARY_UPLOAD_PRESET",
        "NEXT_PUBLIC_CLOUDINARY_UPLOAD_PRESET",
        "VITE_CLOUDINARY_UPLOAD_PRESET",
        "PUBLIC_CLOUDINARY_UPLOAD_PRESET"
    ]);
    return isPlaceholder(v) ? "" : v;
})();
const tursoApiEndpoint = (() => {
    const v = pickEnv([
        "TURSO_API_ENDPOINT",
        "NEXT_PUBLIC_TURSO_API_ENDPOINT",
        "VITE_TURSO_API_ENDPOINT",
        "PUBLIC_TURSO_API_ENDPOINT"
    ]);
    return isPlaceholder(v) ? "" : v;
})();

const defaultCallPrefix = pickEnv(["DEFAULT_COUNTRY_CALL_PREFIX"]) || "+234";
const appNote = pickEnv(["APP_DOWNLOAD_NOTE"]) || "Powered by SiteSabi";
const siteUrl = pickEnv(["SITE_URL", "PUBLIC_SITE_URL", "VITE_SITE_URL", "CF_PAGES_URL"]) || "https://sitesabi.com";
const adminPhone = pickEnv(["ADMIN_PHONE"]) || "07019923947";
const adminWhatsApp = pickEnv(["ADMIN_WHATSAPP"]) || "07043979846";

const configObj = {
    SITE_URL: siteUrl,
    SUPABASE_URL: supabaseUrl,
    SUPABASE_ANON_KEY: supabaseAnonKey,
    TURSO_API_ENDPOINT: tursoApiEndpoint,
    CLOUDINARY_CLOUD_NAME: cloudinaryCloudName,
    CLOUDINARY_UPLOAD_PRESET: cloudinaryUploadPreset,
    R2_UPLOAD_ENDPOINT: r2UploadEndpoint,
    R2_PUBLIC_BASE_URL: r2PublicBaseUrl,
    DEFAULT_COUNTRY_CALL_PREFIX: defaultCallPrefix,
    APP_DOWNLOAD_NOTE: appNote,
    ADMIN_PHONE: adminPhone,
    ADMIN_WHATSAPP: adminWhatsApp
};

const json = JSON.stringify(configObj, null, 4);
const banner = [
    "// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.",
    "// Generated at build time by build-config.mjs from deployment environment variables.",
    "// Only public Supabase anon, Turso gateway, Cloudinary unsigned & Cloudflare R2 Worker endpoints belong here — never expose secrets.",
    `window.SITESABI_CONFIG = ${json};`,
    "window.BUILDAHIA_CONFIG = window.SITESABI_CONFIG;",
    "window.QUOTE_RIDGE_CONFIG = window.SITESABI_CONFIG;",
    ""
].join("\n");

let preservedExisting = false;
if (!supabaseUrl && !supabaseAnonKey && fs.existsSync(outFile)) {
    const existing = fs.readFileSync(outFile, "utf8");
    if (existing.includes("https://")) {
        console.log("[build-config] No env vars set; preserving existing website/config.js.");
        preservedExisting = true;
    }
}

if (!preservedExisting) {
    fs.writeFileSync(outFile, banner, "utf8");
    const keyKind = !supabaseAnonKey
        ? "EMPTY"
        : supabaseAnonKey.toLowerCase().startsWith("sb_publishable_")
            ? "SET (sb_publishable)"
            : supabaseAnonKey.split(".").length === 3
                ? "SET (legacy JWT)"
                : "SET (custom)";
    console.log(
        `[build-config] SUPABASE_URL=${supabaseUrl ? "SET" : "EMPTY"} | SUPABASE_ANON_KEY=${keyKind} | SITE_URL=${siteUrl}`
    );
    if (!supabaseUrl || !supabaseAnonKey) {
        console.log("[build-config] Warning: SUPABASE_URL or SUPABASE_ANON_KEY not found in build env; generated blank config.js.");
    }
}

if (emitDist) {
    buildDistBundle();
}
