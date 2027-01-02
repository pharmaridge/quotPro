// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
/**
 * SiteSabi Cloudflare R2 Media Upload & Delivery Worker (10 GB free, zero egress fees).
 *
 * Dual-Storage Routing:
 * - Cloudflare R2 (THIS worker): Shops, Sellers, Artisans, Engineers, Products, Tools, Flash Deals.
 * - Cloudinary Free (client unsigned upload): Advert banner images ONLY.
 *
 * Subscription Enforcement (Hard Server-Side Block):
 * - Admin: always allowed.
 * - Seller: requires active subscription + PAID (Featured Shop) or PREMIUM plan_tier.
 * - Artisan / Site Engineer: requires active subscription + PAID (Pro), PREMIUM, or active 30-day (1-month) trial.
 * - Free expired/post-trial accounts fall back to Freemium and are rejected with HTTP 403 for new uploads.
 */

const ALLOWED_TYPES = new Map([
    ["image/jpeg", "jpg"],
    ["image/png", "png"],
    ["image/webp", "webp"]
]);

// Adverts belong on Cloudinary Free; R2 serves shop, seller, artisan, engineer, product, tool & flash-deal images.
const ALLOWED_FOLDERS = new Set([
    "logos",
    "products",
    "tools",
    "flash-deals",
    "samples",
    "team",
    "misc"
]);

const MAX_BYTES = 5 * 1024 * 1024; // 5 MB

function corsHeaders(env, origin) {
    const allowed = String(env.ALLOWED_ORIGINS || "*").trim();
    const list = allowed === "*" ? [] : allowed.split(",").map((s) => s.trim()).filter(Boolean);
    const matched = list.length > 0 && origin && list.includes(origin);
    const allowOrigin = allowed === "*" ? "*" : (matched ? origin : list[0] || "");
    const headers = {
        "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
        "Access-Control-Allow-Headers": "Content-Type, x-user-id, x-session-token, x-folder",
        "Access-Control-Max-Age": "86400",
        "Vary": "Origin",
        "X-Content-Type-Options": "nosniff"
    };
    if (allowOrigin) headers["Access-Control-Allow-Origin"] = allowOrigin;
    return headers;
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

function hasValidImageMagicBytes(bytes, mimeType) {
    const u = new Uint8Array(bytes);
    if (u.length < 12) return false;
    if (mimeType === "image/jpeg") {
        return u[0] === 0xff && u[1] === 0xd8 && u[2] === 0xff;
    }
    if (mimeType === "image/png") {
        return u[0] === 0x89 && u[1] === 0x50 && u[2] === 0x4e && u[3] === 0x47
            && u[4] === 0x0d && u[5] === 0x0a && u[6] === 0x1a && u[7] === 0x0a;
    }
    if (mimeType === "image/webp") {
        return u[0] === 0x52 && u[1] === 0x49 && u[2] === 0x46 && u[3] === 0x46
            && u[8] === 0x57 && u[9] === 0x45 && u[10] === 0x42 && u[11] === 0x50;
    }
    return false;
}

function isSafeR2ObjectKey(rawKey) {
    if (!rawKey || rawKey.includes("..") || rawKey.includes("\\") || rawKey.includes("\0")) return false;
    let decoded = rawKey;
    try {
        decoded = decodeURIComponent(rawKey);
    } catch (_e) {
        return false;
    }
    if (decoded.includes("..") || decoded.includes("\\") || decoded.includes("\0") || decoded.startsWith("/")) return false;
    const firstSegment = decoded.split("/")[0].toLowerCase();
    return ALLOWED_FOLDERS.has(firstSegment);
}

function jsonResponse(body, status, headers) {
    return new Response(JSON.stringify(body), {
        status,
        headers: {
            "Content-Type": "application/json; charset=utf-8",
            "X-Content-Type-Options": "nosniff",
            "Referrer-Policy": "strict-origin-when-cross-origin",
            ...headers
        }
    });
}

function sanitizeFolder(raw) {
    const clean = String(raw || "misc")
        .trim()
        .toLowerCase()
        .replace(/^(sitesabi|buildahia)\//, "")
        .replace(/[^a-z0-9_-]/g, "");
    return ALLOWED_FOLDERS.has(clean) ? clean : "misc";
}

function canUploadMedia(user, folder) {
    const role = String(user.role || "").toUpperCase();
    const tier = String(user.plan_tier || "FREE").toUpperCase();
    if (role === "ADMIN") return { ok: true };

    if (!user.subscription_end || new Date(user.subscription_end).getTime() <= Date.now()) {
        return { ok: false, reason: "Your subscription has expired. Upgrade or renew to upload images." };
    }
    if (role === "SELLER") {
        if (tier !== "PAID" && tier !== "PREMIUM") {
            return { ok: false, reason: "Shop & product image uploads require Featured Shop or Premium plan." };
        }
        return { ok: true };
    }
    if (role === "ARTISAN" || role === "SITE_ENGINEER") {
        if (tier === "PAID" || tier === "PREMIUM") return { ok: true };
        if (user.subscription_start && (Date.now() - new Date(user.subscription_start).getTime() <= 30 * 86_400_000)) {
            return { ok: true };
        }
        return { ok: false, reason: `Uploading ${folder} images requires an active Pro plan (or active 1-month trial). Your account is on Freemium.` };
    }
    return { ok: false, reason: "Active subscription required to upload images." };
}

async function verifySupabaseSession(env, userId, sessionToken) {
    const supaUrl = String(env.SUPABASE_URL || "").trim().replace(/\/+$/, "");
    const supaKey = String(env.SUPABASE_ANON_KEY || "").trim();
    if (!supaUrl || !supaKey) {
        return { ok: false, reason: "Worker missing SUPABASE_URL or SUPABASE_ANON_KEY." };
    }
    if (isForbiddenServerKey(supaKey)) {
        return { ok: false, reason: "Worker misconfigured: use Supabase anon/publishable key, never a secret key." };
    }
    if (!userId || !sessionToken) {
        return { ok: false, reason: "Sign in required to upload images." };
    }
    const rpcHeaders = {
        "apikey": supaKey,
        "Content-Type": "application/json"
    };
    if (supaKey.split(".").length === 3) {
        rpcHeaders["Authorization"] = `Bearer ${supaKey}`;
    }
    const resp = await fetch(`${supaUrl}/rest/v1/rpc/refresh_my_profile`, {
        method: "POST",
        headers: rpcHeaders,
        body: JSON.stringify({
            p_user_id: userId,
            p_session_token: sessionToken
        })
    });
    if (!resp.ok) {
        return { ok: false, reason: "Invalid or expired session." };
    }
    const data = await resp.json().catch(() => null);
    const user = Array.isArray(data) ? data[0] : data;
    if (!user || !user.id || user.is_active === false) {
        return { ok: false, reason: "Account inactive or unauthorized." };
    }
    return { ok: true, user };
}

export default {
    async fetch(request, env) {
        const url = new URL(request.url);
        const origin = request.headers.get("Origin") || "*";
        const cors = corsHeaders(env, origin);

        if (request.method === "OPTIONS") {
            return new Response(null, { status: 204, headers: cors });
        }

        if (request.method === "POST" && url.pathname === "/upload") {
            const bucket = env.SITESABI_MEDIA_BUCKET || env.BUILDAHIA_MEDIA_BUCKET;
            if (!bucket) {
                return jsonResponse({ error: "R2 bucket binding SITESABI_MEDIA_BUCKET not configured." }, 500, cors);
            }

            const userId = (request.headers.get("x-user-id") || "").trim();
            const sessionToken = (request.headers.get("x-session-token") || "").trim();
            const auth = await verifySupabaseSession(env, userId, sessionToken);
            if (!auth.ok) {
                return jsonResponse({ error: auth.reason }, 401, cors);
            }

            const rawHeaderFolder = String(request.headers.get("x-folder") || "").toLowerCase();
            if (rawHeaderFolder.includes("advert")) {
                return jsonResponse({ error: "Advert banner images must be uploaded to Cloudinary Free." }, 400, cors);
            }

            const contentTypeHeader = (request.headers.get("Content-Type") || "").toLowerCase();
            let fileBytes = null;
            let mimeType = "";
            let folder = sanitizeFolder(rawHeaderFolder);

            if (contentTypeHeader.includes("multipart/form-data")) {
                const formData = await request.formData();
                const file = formData.get("file");
                if (!file || typeof file.arrayBuffer !== "function") {
                    return jsonResponse({ error: "Missing 'file' field." }, 400, cors);
                }
                const formFolder = String(formData.get("folder") || "");
                if (formFolder.toLowerCase().includes("advert")) {
                    return jsonResponse({ error: "Advert banner images must be uploaded to Cloudinary Free." }, 400, cors);
                }
                if (formFolder) folder = sanitizeFolder(formFolder);
                mimeType = String(file.type || "").toLowerCase();
                if (file.size > MAX_BYTES) {
                    return jsonResponse({ error: "Image must be 5 MB or smaller." }, 413, cors);
                }
                fileBytes = await file.arrayBuffer();
            } else {
                mimeType = contentTypeHeader.split(";")[0].trim();
                fileBytes = await request.arrayBuffer();
                if (fileBytes.byteLength > MAX_BYTES) {
                    return jsonResponse({ error: "Image must be 5 MB or smaller." }, 413, cors);
                }
            }

            // Hard subscription check before storing any byte in R2
            const mediaPerm = canUploadMedia(auth.user, folder);
            if (!mediaPerm.ok) {
                return jsonResponse({ error: mediaPerm.reason }, 403, cors);
            }

            const ext = ALLOWED_TYPES.get(mimeType);
            if (!ext || !fileBytes || fileBytes.byteLength === 0) {
                return jsonResponse({ error: "Only JPG, PNG, or WebP images are allowed." }, 400, cors);
            }
            if (!hasValidImageMagicBytes(fileBytes, mimeType)) {
                return jsonResponse({ error: "Uploaded file content does not match a valid JPG, PNG, or WebP image." }, 400, cors);
            }

            const safeUserId = String(auth.user.id || userId).replace(/[^a-zA-Z0-9_-]/g, "").slice(0, 64) || "user";
            const key = `${folder}/${safeUserId}/${Date.now()}-${crypto.randomUUID().slice(0, 8)}.${ext}`;
            await bucket.put(key, fileBytes, {
                httpMetadata: {
                    contentType: mimeType,
                    cacheControl: "public, max-age=31536000, immutable"
                },
                customMetadata: {
                    uploadedBy: safeUserId,
                    folder
                }
            });

            const publicBase = String(env.PUBLIC_BASE_URL || url.origin).trim().replace(/\/+$/, "");
            const publicUrl = `${publicBase}/${key}`;
            return jsonResponse({ url: publicUrl, key, bytes: fileBytes.byteLength }, 201, cors);
        }

        if (request.method === "GET" || request.method === "HEAD") {
            const bucket = env.SITESABI_MEDIA_BUCKET || env.BUILDAHIA_MEDIA_BUCKET;
            const key = url.pathname.replace(/^\/+/, "");
            if (!key || key === "health") {
                return jsonResFallback({ ok: true, service: "sitesabi-r2-media" }, 200, cors);
            }
            if (!isSafeR2ObjectKey(key)) {
                return jsonResponse({ error: "Invalid media path." }, 400, cors);
            }
            if (!bucket) {
                return jsonResponse({ error: "R2 bucket binding missing." }, 500, cors);
            }
            const obj = await bucket.get(key);
            if (!obj) {
                return jsonResponse({ error: "Image not found." }, 404, cors);
            }
            const headers = new Headers(cors);
            obj.writeHttpMetadata(headers);
            headers.set("etag", obj.httpEtag);
            headers.set("X-Content-Type-Options", "nosniff");
            headers.set("Content-Disposition", "inline");
            headers.set("Cache-Control", "public, max-age=31536000, immutable");
            if (request.method === "HEAD") {
                return new Response(null, { status: 200, headers });
            }
            return new Response(obj.body, { status: 200, headers });
        }

        return jsonResponse({ error: "Not found" }, 404, cors);
    }
};

function jsonResFallback(body, status, headers) {
    return jsonResponse(body, status, headers);
}
