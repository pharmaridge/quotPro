// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
/**
 * Build-time config generator for Vercel, Netlify, Cloudflare Pages, and local dev.
 *
 * Reads public Supabase connection values from process.env (never service_role!)
 * and writes `website/config.js` safely via JSON.stringify.
 *
 * Supported env var names (first non-empty wins):
 *   URL: SUPABASE_URL | NEXT_PUBLIC_SUPABASE_URL | VITE_SUPABASE_URL | PUBLIC_SUPABASE_URL
 *   Key: SUPABASE_ANON_KEY | NEXT_PUBLIC_SUPABASE_ANON_KEY | VITE_SUPABASE_ANON_KEY | PUBLIC_SUPABASE_ANON_KEY
 */
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const outFile = path.join(__dirname, "config.js");

function pickEnv(names) {
    for (const name of names) {
        const val = String(process.env[name] || "").trim();
        if (val) return val;
    }
    return "";
}

const supabaseUrl = pickEnv([
    "SUPABASE_URL",
    "NEXT_PUBLIC_SUPABASE_URL",
    "VITE_SUPABASE_URL",
    "PUBLIC_SUPABASE_URL"
]);

const supabaseAnonKey = pickEnv([
    "SUPABASE_ANON_KEY",
    "NEXT_PUBLIC_SUPABASE_ANON_KEY",
    "VITE_SUPABASE_ANON_KEY",
    "PUBLIC_SUPABASE_ANON_KEY"
]);

const defaultCallPrefix = pickEnv(["DEFAULT_COUNTRY_CALL_PREFIX"]) || "+234";
const appNote = pickEnv(["APP_DOWNLOAD_NOTE"]) || "Powered by Quote Ridge";

const configObj = {
    SUPABASE_URL: supabaseUrl,
    SUPABASE_ANON_KEY: supabaseAnonKey,
    DEFAULT_COUNTRY_CALL_PREFIX: defaultCallPrefix,
    APP_DOWNLOAD_NOTE: appNote
};

const banner = [
    "// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.",
    "// Generated at build time by build-config.mjs from deployment environment variables.",
    "// Only public Supabase anon values belong here — never expose service_role.",
    `window.QUOTE_RIDGE_CONFIG = ${JSON.stringify(configObj, null, 4)};`,
    ""
].join("\n");

// When running locally with no env vars, keep an existing populated config.js intact.
if (!supabaseUrl && !supabaseAnonKey && fs.existsSync(outFile)) {
    const existing = fs.readFileSync(outFile, "utf8");
    if (existing.includes("https://")) {
        console.log("[build-config] No env vars set; preserving existing website/config.js.");
        process.exit(0);
    }
}

fs.writeFileSync(outFile, banner, "utf8");
console.log(
    supabaseUrl && supabaseAnonKey
        ? "[build-config] Generated config.js from deployment environment variables."
        : "[build-config] Warning: SUPABASE_URL or SUPABASE_ANON_KEY not found in env; generated blank config.js."
);
