// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
/**
 * SiteSabi Cloudflare Worker Entry Point (Static Assets + Runtime Config Injection).
 *
 * Why this exists:
 * On Cloudflare Workers Static Assets, variables added under
 *   Worker → Settings → Variables and Secrets
 * are exposed to the Worker's runtime `env` object — NOT to `build.command`!
 *
 * This worker intercepts ONLY `/config.js` (via `run_worker_first: ["/config.js"]`)
 * so that setting SUPABASE_URL & SUPABASE_ANON_KEY in EITHER:
 *   1) Worker Runtime Variables/Secrets (`env`), OR
 *   2) Build Variables (`build-config.mjs` -> `dist/config.js`)
 * connects the live PWA immediately with zero secrets exposed.
 */

function pick(env, names) {
    if (!env) return "";
    for (const name of names) {
        const val = String(env[name] || "").trim();
        if (val) return val;
    }
    return "";
}

function isPlaceholder(val) {
    if (!val) return true;
    const upper = val.toUpperCase();
    return upper.includes("YOUR_PROJECT_REF") ||
        upper.includes("YOUR_SUPABASE_ANON_KEY") ||
        upper.includes("YOUR_TURSO_") ||
        upper.includes("YOUR_CLOUDINARY_") ||
        upper.includes("YOUR_R2_");
}

function isForbiddenServerKey(key) {
    if (!key) return false;
    if (String(key).trim().toLowerCase().startsWith("sb_secret_")) return true;
    const parts = key.split(".");
    if (parts.length !== 3) return false;
    try {
        const b64 = parts[1].replace(/-/g, "+").replace(/_/g, "/");
        const padded = b64 + "=".repeat((4 - (b64.length % 4)) % 4);
        const payload = JSON.parse(atob(padded));
        return String(payload && payload.role ? payload.role : "").toLowerCase() === "service_role";
    } catch (_e) {
        return false;
    }
}

function isSafePublicUrl(val) {
    if (!val) return false;
    try {
        const parsed = new URL(val);
        if (parsed.protocol === "https:") return true;
        if (parsed.protocol === "http:" && (parsed.hostname === "localhost" || parsed.hostname === "127.0.0.1")) return true;
        return false;
    } catch (_e) {
        return false;
    }
}

function cleanPublicValue(env, names) {
    const val = pick(env, names);
    return isPlaceholder(val) ? "" : val;
}

function cleanPublicUrl(env, names, fallback) {
    const val = cleanPublicValue(env, names);
    if (isSafePublicUrl(val)) return val.replace(/\/+$/, "");
    const fb = String(fallback || "").trim();
    return isSafePublicUrl(fb) ? fb.replace(/\/+$/, "") : "";
}

function buildConfigScript(configObj) {
    const json = JSON.stringify(configObj, null, 4);
    return [
        "// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.",
        "// Served dynamically by SiteSabi Cloudflare Worker (runtime env merged with build-time config).",
        "// Only public Supabase anon, Turso gateway, Cloudinary unsigned & Cloudflare R2 Worker endpoints belong here.",
        `window.SITESABI_CONFIG = ${json};`,
        "window.BUILDAHIA_CONFIG = window.SITESABI_CONFIG;",
        "window.QUOTE_RIDGE_CONFIG = window.SITESABI_CONFIG;",
        ""
    ].join("\n");
}

function parseBuildTimeConfig(scriptText) {
    if (!scriptText) return {};
    const match = scriptText.match(/window\.SITESABI_CONFIG\s*=\s*(\{[\s\S]*?\})\s*;/);
    if (!match) return {};
    try {
        const parsed = JSON.parse(match[1]);
        return parsed && typeof parsed === "object" ? parsed : {};
    } catch (_e) {
        return {};
    }
}

function mergeConfig(env, fallbackCfg) {
    const fb = fallbackCfg && typeof fallbackCfg === "object" ? fallbackCfg : {};
    const rawUrl = cleanPublicUrl(env, [
        "SUPABASE_URL",
        "NEXT_PUBLIC_SUPABASE_URL",
        "VITE_SUPABASE_URL",
        "PUBLIC_SUPABASE_URL",
        "NUXT_PUBLIC_SUPABASE_URL",
        "REACT_APP_SUPABASE_URL",
        "CF_PAGES_SUPABASE_URL"
    ], isPlaceholder(String(fb.SUPABASE_URL || "")) ? "" : fb.SUPABASE_URL);

    const rawAnonKey = cleanPublicValue(env, [
        "SUPABASE_ANON_KEY",
        "NEXT_PUBLIC_SUPABASE_ANON_KEY",
        "VITE_SUPABASE_ANON_KEY",
        "PUBLIC_SUPABASE_ANON_KEY",
        "NUXT_PUBLIC_SUPABASE_ANON_KEY",
        "REACT_APP_SUPABASE_ANON_KEY",
        "CF_PAGES_SUPABASE_ANON_KEY"
    ]) || (isPlaceholder(String(fb.SUPABASE_ANON_KEY || "")) ? "" : String(fb.SUPABASE_ANON_KEY || "").trim());

    // Security guard: NEVER serve a Supabase service_role JWT or sb_secret_ key to browsers.
    const safeAnonKey = isForbiddenServerKey(rawAnonKey) ? "" : rawAnonKey;

    return {
        SITE_URL: cleanPublicUrl(env, ["SITE_URL", "PUBLIC_SITE_URL", "VITE_SITE_URL", "CF_PAGES_URL"], fb.SITE_URL || "https://sitesabi.com") || "https://sitesabi.com",
        SUPABASE_URL: rawUrl,
        SUPABASE_ANON_KEY: safeAnonKey,
        TURSO_API_ENDPOINT: cleanPublicUrl(env, [
            "TURSO_API_ENDPOINT",
            "NEXT_PUBLIC_TURSO_API_ENDPOINT",
            "VITE_TURSO_API_ENDPOINT",
            "PUBLIC_TURSO_API_ENDPOINT"
        ], fb.TURSO_API_ENDPOINT),
        CLOUDINARY_CLOUD_NAME: cleanPublicValue(env, [
            "CLOUDINARY_CLOUD_NAME",
            "NEXT_PUBLIC_CLOUDINARY_CLOUD_NAME",
            "VITE_CLOUDINARY_CLOUD_NAME",
            "PUBLIC_CLOUDINARY_CLOUD_NAME"
        ]) || String(fb.CLOUDINARY_CLOUD_NAME || "").trim(),
        CLOUDINARY_UPLOAD_PRESET: cleanPublicValue(env, [
            "CLOUDINARY_UPLOAD_PRESET",
            "NEXT_PUBLIC_CLOUDINARY_UPLOAD_PRESET",
            "VITE_CLOUDINARY_UPLOAD_PRESET",
            "PUBLIC_CLOUDINARY_UPLOAD_PRESET"
        ]) || String(fb.CLOUDINARY_UPLOAD_PRESET || "").trim(),
        R2_UPLOAD_ENDPOINT: cleanPublicUrl(env, [
            "R2_UPLOAD_ENDPOINT",
            "NEXT_PUBLIC_R2_UPLOAD_ENDPOINT",
            "VITE_R2_UPLOAD_ENDPOINT",
            "PUBLIC_R2_UPLOAD_ENDPOINT"
        ], fb.R2_UPLOAD_ENDPOINT),
        R2_PUBLIC_BASE_URL: cleanPublicUrl(env, [
            "R2_PUBLIC_BASE_URL",
            "NEXT_PUBLIC_R2_PUBLIC_BASE_URL",
            "VITE_R2_PUBLIC_BASE_URL",
            "PUBLIC_R2_PUBLIC_BASE_URL"
        ], fb.R2_PUBLIC_BASE_URL),
        DEFAULT_COUNTRY_CALL_PREFIX: cleanPublicValue(env, ["DEFAULT_COUNTRY_CALL_PREFIX"])
            || String(fb.DEFAULT_COUNTRY_CALL_PREFIX || "+234").trim(),
        APP_DOWNLOAD_NOTE: cleanPublicValue(env, ["APP_DOWNLOAD_NOTE"])
            || String(fb.APP_DOWNLOAD_NOTE || "Powered by SiteSabi").trim(),
        ADMIN_PHONE: cleanPublicValue(env, ["ADMIN_PHONE"])
            || String(fb.ADMIN_PHONE || "07019923947").trim(),
        ADMIN_WHATSAPP: cleanPublicValue(env, ["ADMIN_WHATSAPP"])
            || String(fb.ADMIN_WHATSAPP || "07043979846").trim()
    };
}

export default {
    async fetch(request, env) {
        const url = new URL(request.url);
        if (url.pathname === "/config.js" || url.pathname.endsWith("/config.js")) {
            if (request.method !== "GET" && request.method !== "HEAD") {
                return new Response("Method Not Allowed", { status: 405, headers: { "Allow": "GET, HEAD" } });
            }
            let fallbackCfg = {};
            if (env && env.ASSETS && typeof env.ASSETS.fetch === "function") {
                try {
                    const assetRes = await env.ASSETS.fetch(request);
                    if (assetRes && assetRes.ok) {
                        fallbackCfg = parseBuildTimeConfig(await assetRes.text());
                    }
                } catch (_e) {
                    fallbackCfg = {};
                }
            }
            const merged = mergeConfig(env, fallbackCfg);
            return new Response(request.method === "HEAD" ? null : buildConfigScript(merged), {
                status: 200,
                headers: {
                    "Content-Type": "application/javascript; charset=utf-8",
                    "Cache-Control": "no-cache, no-store, must-revalidate",
                    "X-Content-Type-Options": "nosniff",
                    "X-Frame-Options": "DENY",
                    "Referrer-Policy": "strict-origin-when-cross-origin"
                }
            });
        }

        if (env && env.ASSETS && typeof env.ASSETS.fetch === "function") {
            return env.ASSETS.fetch(request);
        }
        return new Response("Not Found", { status: 404 });
    }
};
