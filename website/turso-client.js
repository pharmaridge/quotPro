// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
/**
 * SiteSabi Turso DB Gateway Client (Web PWA)
 *
 * Route paths, query params, headers, and payloads match `cloudflare-turso-worker/worker.js` 1:1:
 *  - GET  /materials?state=&lga=&market=&category=&search=&sellerUserId=&availableOnly=&negotiableOnly=&sortBy=
 *  - GET  /ratings?targetType=&targetId=&limit=
 *  - GET  /ratings/me?targetType=&targetId=&deviceId=
 *  - POST /ratings
 *  - GET  /price-changes?keyword=&state=&limit= (x-user-id, x-session-token)
 *  - POST /seller/products, POST /seller/products/bulk (x-user-id, x-session-token)
 *
 * When blank or unreachable, callers fall back seamlessly to Supabase RPCs.
 * Zero innerHTML usage. Never embeds Turso auth tokens in the browser.
 */
(function () {
    "use strict";

    function getCfg() {
        return window.SITESABI_CONFIG || window.BUILDAHIA_CONFIG || window.QUOTE_RIDGE_CONFIG || {};
    }

    function cleanUrl(raw) {
        const s = String(raw || "").trim().replace(/\/+$/, "");
        if (!s || /^YOUR_/i.test(s) || !/^https?:\/\//i.test(s)) return "";
        return s;
    }

    function getEndpoint() {
        return cleanUrl(getCfg().TURSO_API_ENDPOINT);
    }

    function isConfigured() {
        return Boolean(getEndpoint());
    }

    function buildHeaders(session, isPost) {
        const headers = { "Accept": "application/json" };
        if (isPost) headers["Content-Type"] = "application/json";
        if (session && session.user && session.user.id && session.sessionToken) {
            headers["x-user-id"] = session.user.id;
            headers["x-session-token"] = session.sessionToken;
        }
        return headers;
    }

    async function getJson(path, params, session) {
        const base = getEndpoint();
        if (!base) return null;
        const url = new URL(base + path);
        if (params && typeof params === "object") {
            Object.entries(params).forEach(([k, v]) => {
                if (v !== undefined && v !== null && String(v).trim() !== "") {
                    url.searchParams.set(k, String(v).trim());
                }
            });
        }
        const res = await fetch(url.toString(), {
            method: "GET",
            headers: buildHeaders(session, false)
        });
        if (!res.ok) {
            let errMsg = "Turso API error (HTTP " + res.status + ")";
            try {
                const err = await res.json();
                if (err && err.error) errMsg = String(err.error);
            } catch (_e) {
                // ignore
            }
            const error = new Error(errMsg);
            error.status = res.status;
            throw error;
        }
        return res.json();
    }

    async function postJson(path, body, session) {
        const base = getEndpoint();
        if (!base) return null;
        const res = await fetch(base + path, {
            method: "POST",
            headers: buildHeaders(session, true),
            body: JSON.stringify(body || {})
        });
        if (!res.ok) {
            let errMsg = "Turso API error (HTTP " + res.status + ")";
            try {
                const err = await res.json();
                if (err && err.error) errMsg = String(err.error);
            } catch (_e) {
                // ignore
            }
            const error = new Error(errMsg);
            error.status = res.status;
            throw error;
        }
        return res.json();
    }

    async function listMaterials(params) {
        const p = params || {};
        const query = {
            state: p.state,
            lga: p.lga,
            market: p.market || p.market_or_plaza,
            category: p.category,
            search: p.search,
            sellerUserId: p.sellerUserId || p.seller_user_id,
            availableOnly: p.availableOnly === true || p.available_only === true ? "true" : "",
            negotiableOnly: p.negotiableOnly === true || p.negotiable_only === true ? "true" : "",
            sortBy: p.sortBy || p.sort_by || "BEST"
        };
        const data = await getJson("/materials", query, null);
        return Array.isArray(data) ? data : (data && Array.isArray(data.items) ? data.items : null);
    }

    async function listRatings(targetType, targetId, limit) {
        const data = await getJson("/ratings", {
            targetType: String(targetType || "").toUpperCase(),
            targetId: targetId,
            limit: Math.max(1, Math.min(Number(limit) || 30, 100))
        }, null);
        return Array.isArray(data) ? data : (data && Array.isArray(data.items) ? data.items : null);
    }

    async function getMyRating(targetType, targetId, deviceId, session) {
        const data = await getJson("/ratings/me", {
            targetType: String(targetType || "").toUpperCase(),
            targetId: targetId,
            deviceId: deviceId || ""
        }, session);
        return Array.isArray(data) ? data : null;
    }

    async function submitRating(payload, session) {
        return postJson("/ratings", payload, session);
    }

    async function listPriceChanges(params, session) {
        const p = params || {};
        const data = await getJson("/price-changes", {
            keyword: p.keyword || "",
            state: p.state || "",
            limit: Math.max(1, Math.min(Number(p.limit) || 30, 100))
        }, session);
        return Array.isArray(data) ? data : (data && Array.isArray(data.items) ? data.items : null);
    }

    async function upsertSellerProduct(payload, session) {
        return postJson("/seller/products", payload, session);
    }

    async function bulkUpsertSellerProducts(items, session) {
        return postJson("/seller/products/bulk", { items: items || [] }, session);
    }

    window.SITESABI_TURSO = {
        isConfigured,
        getEndpoint,
        listMaterials,
        listRatings,
        getMyRating,
        submitRating,
        listPriceChanges,
        upsertSellerProduct,
        bulkUpsertSellerProducts
    };
})();
