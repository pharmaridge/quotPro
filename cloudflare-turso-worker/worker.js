// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
/**
 * SiteSabi Turso DB (libSQL) Gateway Worker
 *
 * Stores ONLY Materials (`seller_products`), Ratings (`directory_ratings`),
 * and Price-Change Events (`material_price_change_events`) on Turso DB while
 * verifying all authenticated writes against Supabase `refresh_my_profile` RPC.
 *
 * Security:
 * - Never exposes TURSO_AUTH_TOKEN to Android or Web clients.
 * - Enforces subscription locks server-side:
 *     - Expired/suspended accounts blocked from writes.
 *     - Free Forever sellers blocked from bulk CSV import & attaching image_url.
 *     - Free post-trial Artisans/Engineers blocked from reading price-change alerts.
 * - NO instant reply endpoints — all communications use WhatsApp & Call numbers.
 */

function corsHeaders(env, origin) {
    const allowed = String(env.ALLOWED_ORIGINS || "*").trim();
    const list = allowed === "*" ? [] : allowed.split(",").map((s) => s.trim()).filter(Boolean);
    const matched = list.length > 0 && origin && list.includes(origin);
    const allowOrigin = allowed === "*" ? "*" : (matched ? origin : list[0] || "");
    const headers = {
        "Access-Control-Allow-Methods": "GET, POST, DELETE, OPTIONS",
        "Access-Control-Allow-Headers": "Content-Type, x-user-id, x-session-token",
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

function jsonRes(body, status, headers) {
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

function toTursoHttpUrl(rawUrl) {
    const clean = String(rawUrl || "").trim().replace(/\/+$/, "");
    if (!clean) return "";
    return clean.replace(/^libsql:\/\//i, "https://");
}

function toArg(val) {
    if (val === null || val === undefined) return { type: "null" };
    if (typeof val === "number") {
        if (Number.isInteger(val)) return { type: "integer", value: String(val) };
        return { type: "float", value: val };
    }
    if (typeof val === "boolean") return { type: "integer", value: val ? "1" : "0" };
    return { type: "text", value: String(val) };
}

function fromCell(cell) {
    if (!cell || cell.type === "null") return null;
    if (cell.type === "integer") return Number(cell.value);
    if (cell.type === "float") return Number(cell.value);
    return cell.value;
}

async function tursoExecute(env, statements) {
    const base = toTursoHttpUrl(env.TURSO_DATABASE_URL);
    const token = String(env.TURSO_AUTH_TOKEN || "").trim();
    if (!base || !token) {
        throw new Error("Turso Worker missing TURSO_DATABASE_URL or TURSO_AUTH_TOKEN.");
    }
    const requests = statements.map((s) => ({
        type: "execute",
        stmt: { sql: s.sql, args: (s.args || []).map(toArg) }
    }));
    requests.push({ type: "close" });

    const resp = await fetch(`${base}/v2/pipeline`, {
        method: "POST",
        headers: {
            "Authorization": `Bearer ${token}`,
            "Content-Type": "application/json"
        },
        body: JSON.stringify({ requests })
    });
    if (!resp.ok) {
        const text = await resp.text().catch(() => "");
        throw new Error(`Turso HTTP ${resp.status}: ${text.slice(0, 200)}`);
    }
    const data = await resp.json();
    const results = data.results || [];
    return statements.map((_, idx) => {
        const entry = results[idx];
        if (!entry || entry.type === "error") {
            throw new Error((entry && entry.error && entry.error.message) || "Turso query failed.");
        }
        const res = entry.response && entry.response.result;
        if (!res) return [];
        const cols = (res.cols || []).map((c) => c.name);
        return (res.rows || []).map((row) => {
            const obj = {};
            cols.forEach((col, cIdx) => {
                obj[col] = fromCell(row[cIdx]);
            });
            return obj;
        });
    });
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
        return { ok: false, reason: "Sign in required." };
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
        body: JSON.stringify({ p_user_id: userId, p_session_token: sessionToken })
    });
    if (!resp.ok) {
        return { ok: false, reason: "Invalid or expired session." };
    }
    const data = await resp.json().catch(() => null);
    const user = Array.isArray(data) ? data[0] : data;
    if (!user || !user.id || user.is_active === false) {
        return { ok: false, reason: "Account inactive or suspended." };
    }
    return { ok: true, user };
}

function isSubscriptionActive(user) {
    if (String(user.role || "").toUpperCase() === "ADMIN") return true;
    if (!user.subscription_end) return false;
    return new Date(user.subscription_end).getTime() > Date.now();
}

function hasFeaturedShopTier(user) {
    const role = String(user.role || "").toUpperCase();
    if (role === "ADMIN") return true;
    const tier = String(user.plan_tier || "FREE").toUpperCase();
    return role === "SELLER" && (tier === "PAID" || tier === "PREMIUM");
}

function hasProOrTrialAccess(user) {
    const role = String(user.role || "").toUpperCase();
    if (role === "ADMIN") return true;
    const tier = String(user.plan_tier || "FREE").toUpperCase();
    if (tier === "PAID" || tier === "PREMIUM") return true;
    if ((role === "ARTISAN" || role === "SITE_ENGINEER") && user.subscription_start) {
        const startMs = new Date(user.subscription_start).getTime();
        return Date.now() - startMs <= 30 * 86_400_000;
    }
    return false;
}

function tierRankSql(alias) {
    return `CASE UPPER(COALESCE(${alias}.plan_tier, 'FREE')) WHEN 'PREMIUM' THEN 0 WHEN 'PAID' THEN 1 ELSE 2 END`;
}

function isSafeHttpUrl(raw) {
    const s = String(raw || "").trim();
    if (!s) return true;
    try {
        const parsed = new URL(s);
        return parsed.protocol === "https:";
    } catch (_e) {
        return false;
    }
}

export default {
    async fetch(request, env) {
        const url = new URL(request.url);
        const origin = request.headers.get("Origin") || "*";
        const cors = corsHeaders(env, origin);

        if (request.method === "OPTIONS") {
            return new Response(null, { status: 204, headers: cors });
        }

        try {
            if (url.pathname === "/health" && request.method === "GET") {
                return jsonRes({ ok: true, service: "sitesabi-turso-api" }, 200, cors);
            }

            // 1. Public browse materials (with rating aggregates, PREMIUM > PAID > FREE)
            if (url.pathname === "/materials" && request.method === "GET") {
                const state = (url.searchParams.get("state") || "").trim();
                const lga = (url.searchParams.get("lga") || "").trim();
                const market = (url.searchParams.get("market") || "").trim();
                const category = (url.searchParams.get("category") || "").trim();
                const search = (url.searchParams.get("search") || "").trim();
                const sellerUserId = (url.searchParams.get("sellerUserId") || "").trim();
                const availableOnly = url.searchParams.get("availableOnly") === "true";
                const negotiableOnly = url.searchParams.get("negotiableOnly") === "true";
                const sortBy = (url.searchParams.get("sortBy") || "BEST").trim().toUpperCase();

                const where = ["1=1"];
                const args = [];
                if (sellerUserId) { where.push("sp.seller_user_id = ?"); args.push(sellerUserId); }
                if (state) { where.push("LOWER(sp.state) = LOWER(?)"); args.push(state); }
                if (lga) { where.push("LOWER(sp.lga) = LOWER(?)"); args.push(lga); }
                if (market) { where.push("sp.market_or_plaza LIKE ?"); args.push(`%${market}%`); }
                if (category) { where.push("LOWER(sp.category) = LOWER(?)"); args.push(category); }
                if (availableOnly) { where.push("(sp.is_available = 1 AND sp.stock_quantity > 0)"); }
                if (negotiableOnly) { where.push("sp.is_negotiable = 1"); }
                if (search) {
                    const like = `%${search}%`;
                    where.push("(sp.name LIKE ? OR sp.brand_or_spec LIKE ? OR sp.category LIKE ? OR sp.seller_business_name LIKE ? OR sp.market_or_plaza LIKE ?)");
                    args.push(like, like, like, like, like);
                }

                const secondaryOrder = sortBy === "CHEAPEST"
                    ? "sp.price_ngn ASC, product_avg_rating DESC"
                    : sortBy === "NEWEST"
                        ? "sp.updated_at DESC"
                        : "product_avg_rating DESC, sp.price_ngn ASC";

                const sql = `
                    SELECT sp.*,
                        COALESCE((SELECT ROUND(AVG(r.rating), 2) FROM directory_ratings r WHERE r.target_type = 'PRODUCT' AND r.target_id = sp.product_uid), 0) AS product_avg_rating,
                        COALESCE((SELECT COUNT(*) FROM directory_ratings r WHERE r.target_type = 'PRODUCT' AND r.target_id = sp.product_uid), 0) AS product_rating_count,
                        COALESCE((SELECT ROUND(AVG(r.rating), 2) FROM directory_ratings r WHERE r.target_type = 'SELLER' AND r.target_id = sp.seller_user_id), 0) AS seller_avg_rating,
                        COALESCE((SELECT COUNT(*) FROM directory_ratings r WHERE r.target_type = 'SELLER' AND r.target_id = sp.seller_user_id), 0) AS seller_rating_count
                    FROM seller_products sp
                    WHERE ${where.join(" AND ")}
                    ORDER BY ${tierRankSql("sp")} ASC,
                             (sp.is_available = 1 AND sp.stock_quantity > 0) DESC,
                             ${secondaryOrder},
                             sp.name ASC
                    LIMIT 250
                `;
                const [rows] = await tursoExecute(env, [{ sql, args }]);
                const normalized = rows.map((r) => ({
                    ...r,
                    is_available: Boolean(r.is_available),
                    is_negotiable: Boolean(r.is_negotiable)
                }));
                return jsonRes(normalized, 200, cors);
            }

            // 2. Public list ratings (NO reply fields)
            if (url.pathname === "/ratings" && request.method === "GET") {
                const targetType = (url.searchParams.get("targetType") || "").trim().toUpperCase();
                const targetId = (url.searchParams.get("targetId") || "").trim();
                const limit = Math.max(1, Math.min(Number(url.searchParams.get("limit") || 30), 100));
                if (!targetType || !targetId) {
                    return jsonRes({ error: "targetType and targetId are required." }, 400, cors);
                }
                const [statsRows, listRows] = await tursoExecute(env, [
                    {
                        sql: "SELECT COALESCE(ROUND(AVG(rating), 2), 0) AS avg_rating, COUNT(*) AS rating_count FROM directory_ratings WHERE target_type = ? AND target_id = ?",
                        args: [targetType, targetId]
                    },
                    {
                        sql: "SELECT id, target_type, target_id, rater_name, rater_role, SUBSTR(rater_device_id, 1, 6) AS rater_device_hint, rating, comment, updated_at FROM directory_ratings WHERE target_type = ? AND target_id = ? ORDER BY updated_at DESC LIMIT ?",
                        args: [targetType, targetId, limit]
                    }
                ]);
                const stats = statsRows[0] || { avg_rating: 0, rating_count: 0 };
                return jsonRes(listRows.map((r) => ({
                    ...r,
                    avg_rating: stats.avg_rating,
                    rating_count: stats.rating_count
                })), 200, cors);
            }

            // 2b. Single rating lookup for pre-fill (1 per device or signed-in user)
            if (url.pathname === "/ratings/me" && request.method === "GET") {
                const targetType = (url.searchParams.get("targetType") || "").trim().toUpperCase();
                const targetId = (url.searchParams.get("targetId") || "").trim();
                const deviceId = (url.searchParams.get("deviceId") || "").trim();
                if (!targetType || !targetId || (!deviceId && !request.headers.get("x-user-id"))) {
                    return jsonRes({ error: "targetType, targetId and deviceId are required." }, 400, cors);
                }
                let verifiedUser = null;
                const hdrUid = (request.headers.get("x-user-id") || "").trim();
                const hdrTok = (request.headers.get("x-session-token") || "").trim();
                if (hdrUid && hdrTok) {
                    const auth = await verifySupabaseSession(env, hdrUid, hdrTok);
                    if (auth.ok) verifiedUser = auth.user;
                }
                const [rows] = await tursoExecute(env, [{
                    sql: `SELECT id AS rating_id, target_type, target_id, rater_device_id, rater_user_id, rater_name, rater_role, rating, comment, updated_at
                          FROM directory_ratings
                          WHERE target_type = ? AND target_id = ?
                            AND (rater_device_id = ? OR (? IS NOT NULL AND rater_user_id = ?))
                          ORDER BY updated_at DESC
                          LIMIT 1`,
                    args: [targetType, targetId, deviceId, verifiedUser ? verifiedUser.id : null, verifiedUser ? verifiedUser.id : null]
                }]);
                const row = rows[0] || null;
                if (!row) return jsonRes([], 200, cors);
                const locked = Boolean(row.rater_user_id && (!verifiedUser || row.rater_user_id !== verifiedUser.id));
                return jsonRes([{ ...row, is_account_locked: locked }], 200, cors);
            }

            // 3. Submit / update single rating (strictly 1 per device or signed-in user)
            if (url.pathname === "/ratings" && request.method === "POST") {
                const body = await request.json().catch(() => ({}));
                const targetType = String(body.target_type || "").trim().toUpperCase();
                const targetId = String(body.target_id || "").trim();
                const deviceId = String(body.device_id || "").trim();
                const raterName = String(body.rater_name || "").trim();
                const rating = Math.round(Number(body.rating || 0));
                const comment = String(body.comment || "").trim().slice(0, 500);
                const targetLabel = String(body.target_label || "").trim().slice(0, 160);

                if (!["PROVIDER", "SELLER", "PRODUCT"].includes(targetType) || !targetId || !deviceId || !raterName) {
                    return jsonRes({ error: "Missing required rating fields." }, 400, cors);
                }
                if (rating < 1 || rating > 5) {
                    return jsonRes({ error: "Rating must be between 1 and 5 stars." }, 400, cors);
                }

                let verifiedUser = null;
                const hdrUid = (request.headers.get("x-user-id") || "").trim();
                const hdrTok = (request.headers.get("x-session-token") || "").trim();
                if (hdrUid && hdrTok) {
                    const auth = await verifySupabaseSession(env, hdrUid, hdrTok);
                    if (auth.ok) verifiedUser = auth.user;
                }
                if (verifiedUser && targetType === "SELLER" && targetId === verifiedUser.id) {
                    return jsonRes({ error: "You cannot rate your own shop." }, 403, cors);
                }
                if (verifiedUser && targetType === "PROVIDER" && targetId === verifiedUser.id) {
                    return jsonRes({ error: "You cannot rate your own profile." }, 403, cors);
                }

                const existingRows = (await tursoExecute(env, [{
                    sql: `SELECT id, rater_user_id FROM directory_ratings
                          WHERE target_type = ? AND target_id = ?
                            AND (rater_device_id = ? OR (? IS NOT NULL AND rater_user_id = ?))
                          LIMIT 1`,
                    args: [targetType, targetId, deviceId, verifiedUser ? verifiedUser.id : null, verifiedUser ? verifiedUser.id : null]
                }]))[0];
                const existing = existingRows[0];
                if (existing && existing.rater_user_id && (!verifiedUser || existing.rater_user_id !== verifiedUser.id)) {
                    return jsonRes({ error: "This rating is linked to another verified account on this device." }, 403, cors);
                }
                const nowIso = new Date().toISOString();
                const ratingId = existing ? existing.id : crypto.randomUUID();
                const raterRole = verifiedUser ? verifiedUser.role : "GUEST";

                if (existing) {
                    await tursoExecute(env, [{
                        sql: `UPDATE directory_ratings
                              SET rater_name = ?, rater_role = ?, rating = ?, comment = ?,
                                  rater_user_id = COALESCE(?, rater_user_id), updated_at = ?
                              WHERE id = ?`,
                        args: [raterName, raterRole, rating, comment, verifiedUser ? verifiedUser.id : null, nowIso, ratingId]
                    }]);
                } else {
                    await tursoExecute(env, [{
                        sql: `INSERT INTO directory_ratings (id, target_type, target_id, target_label, rater_device_id, rater_user_id, rater_name, rater_role, rating, comment, created_at, updated_at)
                              VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
                        args: [ratingId, targetType, targetId, targetLabel, deviceId, verifiedUser ? verifiedUser.id : null, raterName, raterRole, rating, comment, nowIso, nowIso]
                    }]);
                }

                const [statsRows] = await tursoExecute(env, [{
                    sql: "SELECT COALESCE(ROUND(AVG(rating), 2), 0) AS avg_rating, COUNT(*) AS rating_count FROM directory_ratings WHERE target_type = ? AND target_id = ?",
                    args: [targetType, targetId]
                }]);
                const stats = statsRows[0] || { avg_rating: rating, rating_count: 1 };
                return jsonRes({
                    rating_id: ratingId,
                    target_type: targetType,
                    target_id: targetId,
                    rater_device_id: deviceId,
                    rater_name: raterName,
                    rater_role: raterRole,
                    rating,
                    comment,
                    avg_rating: stats.avg_rating,
                    rating_count: stats.rating_count,
                    updated_at: nowIso,
                    is_updated: Boolean(existing)
                }, existing ? 200 : 201, cors);
            }

            // Authenticated routes below
            const userId = (request.headers.get("x-user-id") || "").trim();
            const sessionToken = (request.headers.get("x-session-token") || "").trim();
            const auth = await verifySupabaseSession(env, userId, sessionToken);
            if (!auth.ok) {
                return jsonRes({ error: auth.reason }, 401, cors);
            }
            const user = auth.user;
            const role = String(user.role || "").toUpperCase();

            // 4. Seller: List own products from Turso
            if (url.pathname === "/seller/products" && request.method === "GET") {
                if (role !== "SELLER" && role !== "ADMIN") {
                    return jsonRes({ error: "Seller account required." }, 403, cors);
                }
                const [rows] = await tursoExecute(env, [{
                    sql: "SELECT * FROM seller_products WHERE seller_user_id = ? ORDER BY updated_at DESC, name ASC",
                    args: [user.id]
                }]);
                return jsonRes(rows.map((r) => ({
                    ...r,
                    is_available: Boolean(r.is_available),
                    is_negotiable: Boolean(r.is_negotiable)
                })), 200, cors);
            }

            // 5. Seller: Upsert single product (locks image_url behind Featured Shop)
            if (url.pathname === "/seller/products" && request.method === "POST") {
                if (role !== "SELLER" && role !== "ADMIN") {
                    return jsonRes({ error: "Only Seller accounts can publish shop products." }, 403, cors);
                }
                if (!isSubscriptionActive(user)) {
                    return jsonRes({ error: "Subscription expired. Contact SiteSabi Admin to re-subscribe." }, 403, cors);
                }
                const b = await request.json().catch(() => ({}));
                const productUid = String(b.product_uid || crypto.randomUUID()).trim();
                const name = String(b.name || "").trim();
                if (!name) return jsonRes({ error: "Product name is required." }, 400, cors);

                const requestedImg = String(b.image_url || "").trim();
                if (!isSafeHttpUrl(requestedImg)) {
                    return jsonRes({ error: "Image URL must use HTTPS." }, 400, cors);
                }
                if (requestedImg && !hasFeaturedShopTier(user)) {
                    return jsonRes({ error: "Upgrade to Featured Shop to upload or attach product photos." }, 403, cors);
                }

                const existingRows = (await tursoExecute(env, [{
                    sql: "SELECT seller_user_id, price_ngn, image_url FROM seller_products WHERE product_uid = ? LIMIT 1",
                    args: [productUid]
                }]))[0];
                const existing = existingRows[0];
                if (existing && existing.seller_user_id !== user.id && role !== "ADMIN") {
                    return jsonRes({ error: "Product belongs to another seller." }, 403, cors);
                }

                const nowIso = new Date().toISOString();
                const newPrice = Math.max(0, Number(b.price_ngn || 0));
                const category = String(b.category || "General Building Materials").trim() || "General Building Materials";
                const unitLabel = String(b.unit_label || "piece").trim() || "piece";
                const finalImg = hasFeaturedShopTier(user) ? requestedImg : (existing ? existing.image_url : "");

                const stmts = [{
                    sql: `INSERT INTO seller_products (
                            product_uid, seller_user_id, seller_business_name, attendant_name, shop_number,
                            business_phone, whatsapp_number, contact_numbers, contact_email, business_address,
                            state, lga, market_or_plaza, latitude, longitude, plan_tier, seller_logo_url,
                            name, category, brand_or_spec, sku_code, description, unit_label,
                            price_ngn, stock_quantity, is_available, is_negotiable, min_order_quantity,
                            image_url, created_at, updated_at
                          ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                          ON CONFLICT(product_uid) DO UPDATE SET
                            seller_business_name = excluded.seller_business_name,
                            attendant_name = excluded.attendant_name,
                            shop_number = excluded.shop_number,
                            business_phone = excluded.business_phone,
                            whatsapp_number = excluded.whatsapp_number,
                            contact_numbers = excluded.contact_numbers,
                            contact_email = excluded.contact_email,
                            business_address = excluded.business_address,
                            state = excluded.state,
                            lga = excluded.lga,
                            market_or_plaza = excluded.market_or_plaza,
                            latitude = excluded.latitude,
                            longitude = excluded.longitude,
                            plan_tier = excluded.plan_tier,
                            seller_logo_url = excluded.seller_logo_url,
                            name = excluded.name,
                            category = excluded.category,
                            brand_or_spec = excluded.brand_or_spec,
                            sku_code = excluded.sku_code,
                            description = excluded.description,
                            unit_label = excluded.unit_label,
                            price_ngn = excluded.price_ngn,
                            stock_quantity = excluded.stock_quantity,
                            is_available = excluded.is_available,
                            is_negotiable = excluded.is_negotiable,
                            min_order_quantity = excluded.min_order_quantity,
                            image_url = excluded.image_url,
                            updated_at = excluded.updated_at`,
                    args: [
                        productUid, user.id, user.business_name || "", user.attendant_name || "", user.shop_number || "",
                        user.business_phone || "", user.whatsapp_number || user.business_phone || "",
                        user.contact_numbers || "", user.contact_email || "", user.business_address || "",
                        user.state || "", user.lga || "", user.market_or_plaza || "",
                        user.latitude ?? null, user.longitude ?? null,
                        String(user.plan_tier || "FREE").toUpperCase(), user.logo_url || "",
                        name, category, String(b.brand_or_spec || "").trim(), String(b.sku_code || "").trim(),
                        String(b.description || "").trim(), unitLabel, newPrice,
                        Math.max(0, Math.round(Number(b.stock_quantity || 0))),
                        b.is_available !== false ? 1 : 0, b.is_negotiable === true ? 1 : 0,
                        Math.max(1, Math.round(Number(b.min_order_quantity || 1))),
                        finalImg, nowIso, nowIso
                    ]
                }];

                if (existing && Math.abs(newPrice - Number(existing.price_ngn || 0)) >= 1) {
                    stmts.push({
                        sql: `INSERT INTO material_price_change_events (
                                id, product_uid, seller_user_id, seller_business_name, product_name,
                                category, state, lga, old_price_ngn, new_price_ngn, unit_label, changed_at
                              ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
                        args: [
                            crypto.randomUUID(), productUid, user.id, user.business_name || "", name,
                            category, user.state || "", user.lga || "",
                            Number(existing.price_ngn || 0), newPrice, unitLabel, nowIso
                        ]
                    });
                }

                await tursoExecute(env, stmts);
                return jsonRes({ product_uid: productUid, name, price_ngn: newPrice, image_url: finalImg, updated_at: nowIso }, 200, cors);
            }

            // 6. Seller: Bulk CSV import (Featured Shop / Premium / Admin ONLY)
            if (url.pathname === "/seller/products/bulk" && request.method === "POST") {
                if (!hasFeaturedShopTier(user)) {
                    return jsonRes({ error: "Upgrade to Featured Shop to use bulk CSV price import." }, 403, cors);
                }
                if (!isSubscriptionActive(user)) {
                    return jsonRes({ error: "Subscription expired." }, 403, cors);
                }
                const body = await request.json().catch(() => ({}));
                const items = Array.isArray(body.items) ? body.items : [];
                if (items.length === 0 || items.length > 200) {
                    return jsonRes({ error: "Provide 1 to 200 items per batch." }, 400, cors);
                }
                const nowIso = new Date().toISOString();
                const [existingAll] = await tursoExecute(env, [{
                    sql: "SELECT product_uid, price_ngn FROM seller_products WHERE seller_user_id = ?",
                    args: [user.id]
                }]);
                const existingPriceMap = new Map(existingAll.map((r) => [String(r.product_uid), Number(r.price_ngn || 0)]));
                let imported = 0;
                let updated = 0;
                let priceChangesLogged = 0;
                const stmts = [];
                for (const item of items) {
                    const name = String(item.name || "").trim();
                    if (!name) continue;
                    const uid = String(item.product_uid || crypto.randomUUID()).trim();
                    const category = String(item.category || "General Building Materials").trim() || "General Building Materials";
                    const unitLabel = String(item.unit_label || "piece").trim() || "piece";
                    const newPrice = Math.max(0, Number(item.price_ngn || 0));
                    const hadExisting = existingPriceMap.has(uid);
                    const prevPrice = hadExisting ? existingPriceMap.get(uid) : null;
                    stmts.push({
                        sql: `INSERT INTO seller_products (
                                product_uid, seller_user_id, seller_business_name, attendant_name, shop_number,
                                business_phone, whatsapp_number, contact_numbers, contact_email, business_address,
                                state, lga, market_or_plaza, latitude, longitude, plan_tier, seller_logo_url,
                                name, category, brand_or_spec, sku_code, unit_label, price_ngn,
                                stock_quantity, is_available, is_negotiable, min_order_quantity, created_at, updated_at
                              ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1, ?, ?)
                              ON CONFLICT(product_uid) DO UPDATE SET
                                seller_business_name = excluded.seller_business_name,
                                attendant_name = excluded.attendant_name,
                                shop_number = excluded.shop_number,
                                business_phone = excluded.business_phone,
                                whatsapp_number = excluded.whatsapp_number,
                                contact_numbers = excluded.contact_numbers,
                                contact_email = excluded.contact_email,
                                business_address = excluded.business_address,
                                state = excluded.state,
                                lga = excluded.lga,
                                market_or_plaza = excluded.market_or_plaza,
                                latitude = excluded.latitude,
                                longitude = excluded.longitude,
                                plan_tier = excluded.plan_tier,
                                seller_logo_url = excluded.seller_logo_url,
                                name = excluded.name, category = excluded.category,
                                brand_or_spec = excluded.brand_or_spec, sku_code = excluded.sku_code,
                                unit_label = excluded.unit_label, price_ngn = excluded.price_ngn,
                                stock_quantity = excluded.stock_quantity, is_available = excluded.is_available,
                                is_negotiable = excluded.is_negotiable, updated_at = excluded.updated_at`,
                        args: [
                            uid, user.id, user.business_name || "", user.attendant_name || "", user.shop_number || "",
                            user.business_phone || "", user.whatsapp_number || user.business_phone || "",
                            user.contact_numbers || "", user.contact_email || "", user.business_address || "",
                            user.state || "", user.lga || "", user.market_or_plaza || "",
                            user.latitude ?? null, user.longitude ?? null,
                            String(user.plan_tier || "FREE").toUpperCase(), user.logo_url || "",
                            name, category,
                            String(item.brand_or_spec || "").trim(), String(item.sku_code || "").trim(),
                            unitLabel, newPrice,
                            Math.max(0, Math.round(Number(item.stock_quantity || 0))),
                            item.is_available !== false ? 1 : 0,
                            item.is_negotiable === true ? 1 : 0,
                            nowIso, nowIso
                        ]
                    });
                    if (hadExisting) {
                        updated++;
                        if (Math.abs(newPrice - prevPrice) >= 1) {
                            stmts.push({
                                sql: `INSERT INTO material_price_change_events (
                                        id, product_uid, seller_user_id, seller_business_name, product_name,
                                        category, state, lga, old_price_ngn, new_price_ngn, unit_label, changed_at
                                      ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
                                args: [
                                    crypto.randomUUID(), uid, user.id, user.business_name || "", name,
                                    category, user.state || "", user.lga || "",
                                    prevPrice, newPrice, unitLabel, nowIso
                                ]
                            });
                            priceChangesLogged++;
                        }
                    } else {
                        imported++;
                    }
                }
                if (stmts.length > 0) await tursoExecute(env, stmts);
                return jsonRes({ imported_count: imported, updated_count: updated, price_changes_logged: priceChangesLogged }, 200, cors);
            }

            // 7. Seller: Delete product
            if (url.pathname.startsWith("/seller/products/") && request.method === "DELETE") {
                if (role !== "SELLER" && role !== "ADMIN") {
                    return jsonRes({ error: "Only Seller or Admin accounts can delete products." }, 403, cors);
                }
                let uid = "";
                try {
                    uid = decodeURIComponent(url.pathname.slice("/seller/products/".length)).trim();
                } catch (_e) {
                    return jsonRes({ error: "Invalid product identifier." }, 400, cors);
                }
                if (!uid || uid.includes("/")) return jsonRes({ error: "Product UID required." }, 400, cors);
                await tursoExecute(env, [{
                    sql: role === "ADMIN"
                        ? "DELETE FROM seller_products WHERE product_uid = ?"
                        : "DELETE FROM seller_products WHERE product_uid = ? AND seller_user_id = ?",
                    args: role === "ADMIN" ? [uid] : [uid, user.id]
                }]);
                return jsonRes({ deleted: true }, 200, cors);
            }

            // 8. Pro / Trial: Recent material price-change events
            if (url.pathname === "/price-changes" && request.method === "GET") {
                if (!hasProOrTrialAccess(user)) {
                    return jsonRes({ error: "Upgrade to Pro to view live material price-change alerts." }, 403, cors);
                }
                const keyword = (url.searchParams.get("keyword") || "").trim();
                const state = (url.searchParams.get("state") || "").trim();
                const limit = Math.max(1, Math.min(Number(url.searchParams.get("limit") || 50), 100));
                const where = ["1=1"];
                const args = [];
                if (keyword) {
                    where.push("(product_name LIKE ? OR category LIKE ?)");
                    args.push(`%${keyword}%`, `%${keyword}%`);
                }
                if (state) {
                    where.push("LOWER(state) = LOWER(?)");
                    args.push(state);
                }
                args.push(limit);
                const [rows] = await tursoExecute(env, [{
                    sql: `SELECT * FROM material_price_change_events WHERE ${where.join(" AND ")} ORDER BY changed_at DESC LIMIT ?`,
                    args
                }]);
                return jsonRes(rows, 200, cors);
            }

            return jsonRes({ error: "Not found" }, 404, cors);
        } catch (_err) {
            return jsonRes({ error: "Internal server error." }, 500, cors);
        }
    }
};
