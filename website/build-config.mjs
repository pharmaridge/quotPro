// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
/**
 * Cross-platform build-time config & static bundle generator.
 * Works on Vercel, Cloudflare Pages, Cloudflare Workers (Static Assets),
 * Netlify, Render, Firebase Hosting, GitHub Pages, and local dev.
 *
 * Reads public Supabase values from process.env (never service_role!)
 * and writes `website/config.js` safely via JSON.stringify.
 * Pass `--dist` to also emit a clean deploy-only bundle in `website/dist/`.
 *
 * Supported env var names (first non-empty wins):
 *   URL: SUPABASE_URL | NEXT_PUBLIC_SUPABASE_URL | VITE_SUPABASE_URL |
 *        PUBLIC_SUPABASE_URL | NUXT_PUBLIC_SUPABASE_URL |
 *        REACT_APP_SUPABASE_URL | CF_PAGES_SUPABASE_URL
 *   Key: SUPABASE_ANON_KEY | NEXT_PUBLIC_SUPABASE_ANON_KEY | VITE_SUPABASE_ANON_KEY |
 *        PUBLIC_SUPABASE_ANON_KEY | NUXT_PUBLIC_SUPABASE_ANON_KEY |
 *        REACT_APP_SUPABASE_ANON_KEY | CF_PAGES_SUPABASE_ANON_KEY
 *   Optional: DEFAULT_COUNTRY_CALL_PREFIX, APP_DOWNLOAD_NOTE, ADMIN_PHONE, ADMIN_WHATSAPP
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
    "portal.js",
    "app.js",
    "config.js",
    "manifest.webmanifest",
    "sw.js",
    "_headers"
];
const RUNTIME_DIRS = ["icons"];

function pickEnv(names) {
    for (const name of names) {
        const val = String(process.env[name] || "").trim();
        if (val) return val;
    }
    return "";
}

function assertNotServiceRoleKey(key) {
    if (!key) return;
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

const supabaseUrl = pickEnv([
    "SUPABASE_URL",
    "NEXT_PUBLIC_SUPABASE_URL",
    "VITE_SUPABASE_URL",
    "PUBLIC_SUPABASE_URL",
    "NUXT_PUBLIC_SUPABASE_URL",
    "REACT_APP_SUPABASE_URL",
    "CF_PAGES_SUPABASE_URL"
]);

const supabaseAnonKey = pickEnv([
    "SUPABASE_ANON_KEY",
    "NEXT_PUBLIC_SUPABASE_ANON_KEY",
    "VITE_SUPABASE_ANON_KEY",
    "PUBLIC_SUPABASE_ANON_KEY",
    "NUXT_PUBLIC_SUPABASE_ANON_KEY",
    "REACT_APP_SUPABASE_ANON_KEY",
    "CF_PAGES_SUPABASE_ANON_KEY"
]);

assertNotServiceRoleKey(supabaseAnonKey);

const defaultCallPrefix = pickEnv(["DEFAULT_COUNTRY_CALL_PREFIX"]) || "+234";
const appNote = pickEnv(["APP_DOWNLOAD_NOTE"]) || "Powered by Quote Ridge";
const adminPhone = pickEnv(["ADMIN_PHONE"]);
const adminWhatsApp = pickEnv(["ADMIN_WHATSAPP"]);

const configObj = {
    SUPABASE_URL: supabaseUrl,
    SUPABASE_ANON_KEY: supabaseAnonKey,
    DEFAULT_COUNTRY_CALL_PREFIX: defaultCallPrefix,
    APP_DOWNLOAD_NOTE: appNote
};
if (adminPhone) configObj.ADMIN_PHONE = adminPhone;
if (adminWhatsApp) configObj.ADMIN_WHATSAPP = adminWhatsApp;

const banner = [
    "// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.",
    "// Generated at build time by build-config.mjs from deployment environment variables.",
    "// Only public Supabase anon values belong here — never expose service_role.",
    `window.QUOTE_RIDGE_CONFIG = ${JSON.stringify(configObj, null, 4)};`,
    ""
].join("\n");

// When running locally with no env vars, keep an existing populated config.js intact.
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
    console.log(
        supabaseUrl && supabaseAnonKey
            ? "[build-config] Generated config.js from deployment environment variables."
            : "[build-config] Warning: SUPABASE_URL or SUPABASE_ANON_KEY not found in env; generated blank config.js."
    );
}

if (emitDist) {
    buildDistBundle();
}
