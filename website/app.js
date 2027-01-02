// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
(function () {
    "use strict";

    const MARKET_ALL = "ALL";
    const MARKET_UNSPECIFIED = "__UNSPECIFIED__";
    const CAT_ALL = "ALL";
    const DEVICE_ID_KEY = "qr_device_id";
    const RATER_NAME_KEY = "qr_rater_name";
    const RATED_TARGETS_KEY = "qr_rated_targets";
    const USER_LOCATION_KEY = "qr_user_location";
    const USER_LOCATION_TTL_MS = 30 * 60 * 1000;

    const cfg = window.SITESABI_CONFIG || window.BUILDAHIA_CONFIG || window.QUOTE_RIDGE_CONFIG || {};
    const ref = window.QUOTE_RIDGE_DATA || {
        TRADE_VERTICALS: [],
        PRODUCT_CATEGORIES: [],
        MARKET_SUGGESTIONS: [],
        STATE_LGAS: {}
    };

    const route = {
        view: "home", // home | service-verticals | service-providers | provider-detail | market-categories | market-shops | shop-inventory | login | portal
        vertical: "",
        providerId: "",
        stateName: "",
        lga: "",
        market: MARKET_ALL,
        category: CAT_ALL,
        sellerId: ""
    };

    const filters = {
        verticalSearch: "",
        activeVerticalsOnly: false,
        providerSearch: "",
        providerRole: "PROS", // PROS | ARTISAN | SITE_ENGINEER
        providerState: "",
        providerLga: "",
        providerMarket: "",
        providerSort: "DEFAULT", // DEFAULT | NEAREST
        showProvidersMap: false,
        stateSearch: "",
        activeStatesOnly: false,
        marketSearch: "",
        categorySearch: "",
        activeCategoriesOnly: false,
        shopSearch: "",
        shopState: "",
        shopLga: "",
        shopMarket: "",
        shopSort: "DEFAULT", // DEFAULT | NEAREST
        showShopsMap: false,
        invSearch: "",
        invCategory: "",
        invSort: "BEST", // BEST | CHEAPEST | HIGHEST_RATED | NEWEST
        invAvailableOnly: false,
        invNegotiableOnly: false
    };

    const activeMaps = [];

    const data = {
        loaded: false,
        loading: false,
        error: "",
        providers: [],
        pros: [],
        sellers: [],
        inventorySellerId: "",
        inventoryLoading: false,
        inventoryError: "",
        inventoryProducts: [],
        adverts: [],
        flashDeals: [],
        directoryLocations: [],
        deviceId: "",
        raterName: "",
        raterCount: 0,
        userLocation: null,
        userLocationStatus: "idle", // idle | loading | active | denied | error
        userLocationError: "",
        adminContact: {
            phone: String(cfg.ADMIN_PHONE || "07019923947").trim(),
            whatsapp: String(cfg.ADMIN_WHATSAPP || "07043979846").trim(),
            loaded: false
        }
    };

    const els = {
        brandHomeBtn: document.getElementById("brandHomeBtn"),
        headerAboutBtn: document.getElementById("headerAboutBtn"),
        pwaInstallPopup: document.getElementById("pwaInstallPopup"),
        pwaInstallDesc: document.getElementById("pwaInstallDesc"),
        pwaInstallActions: document.getElementById("pwaInstallActions"),
        pwaInstallNowBtn: document.getElementById("pwaInstallNowBtn"),
        pwaInstallLaterBtn: document.getElementById("pwaInstallLaterBtn"),
        pwaInstallDismissBtn: document.getElementById("pwaInstallDismissBtn"),
        ratingProfileBtn: document.getElementById("ratingProfileBtn"),
        ratingProfileLabel: document.getElementById("ratingProfileLabel"),
        accountNavBtn: document.getElementById("accountNavBtn"),
        accountNavLabel: document.getElementById("accountNavLabel"),
        connectionPill: document.getElementById("connectionPill"),
        setupBanner: document.getElementById("setupBanner"),
        offlineBanner: document.getElementById("offlineBanner"),
        errorBanner: document.getElementById("errorBanner"),
        navBar: document.getElementById("navBar"),
        backBtn: document.getElementById("backBtn"),
        stepBadge: document.getElementById("stepBadge"),
        refreshBtn: document.getElementById("refreshBtn"),
        breadcrumbList: document.getElementById("breadcrumbList"),
        viewRoot: document.getElementById("viewRoot"),
        mobileBottomNav: document.getElementById("mobileBottomNav"),
        mbnAccountLabel: document.getElementById("mbnAccountLabel"),
        detailModal: document.getElementById("detailModal"),
        modalTitle: document.getElementById("modalTitle"),
        modalSubtitle: document.getElementById("modalSubtitle"),
        modalBody: document.getElementById("modalBody"),
        closeModalBtn: document.getElementById("closeModalBtn"),
        ratingModal: document.getElementById("ratingModal"),
        ratingModalTitle: document.getElementById("ratingModalTitle"),
        ratingModalSubtitle: document.getElementById("ratingModalSubtitle"),
        ratingModalBody: document.getElementById("ratingModalBody"),
        closeRatingModalBtn: document.getElementById("closeRatingModalBtn"),
        footerAdminActions: document.getElementById("footerAdminActions"),
        footerNote: document.getElementById("footerNote")
    };

    let deferredInstallPrompt = null;
    let bootHydrating = false;
    let bootSafetyTimer = null;
    let pendingSoftReveal = false;

    function getOrCreateDeviceId() {
        try {
            const existing = String(window.localStorage.getItem(DEVICE_ID_KEY) || "").trim();
            if (existing.length >= 6) return existing;
            let generated = "";
            if (window.crypto && typeof window.crypto.randomUUID === "function") {
                generated = window.crypto.randomUUID();
            } else {
                const rand = () => Math.floor(Math.random() * 0x10000).toString(16).padStart(4, "0");
                generated = "qr-" + rand() + rand() + "-" + rand() + "-" + rand() + "-" + Date.now().toString(16);
            }
            window.localStorage.setItem(DEVICE_ID_KEY, generated);
            return generated;
        } catch (_e) {
            if (!data.deviceId) {
                data.deviceId = "qr-mem-" + Math.random().toString(16).slice(2, 14);
            }
            return data.deviceId;
        }
    }

    function getSavedRaterName() {
        try {
            return String(window.localStorage.getItem(RATER_NAME_KEY) || "").trim();
        } catch (_e) {
            return data.raterName || "";
        }
    }

    function saveRaterName(name) {
        const clean = String(name || "").trim().slice(0, 80);
        data.raterName = clean;
        try {
            window.localStorage.setItem(RATER_NAME_KEY, clean);
        } catch (_e) {
            // Storage unavailable; keep in memory
        }
        updateRatingProfilePill();
    }

    function shortDeviceId(deviceId) {
        const clean = String(deviceId || "");
        if (clean.length <= 10) return clean || "browser";
        return clean.slice(0, 6) + "…" + clean.slice(-4);
    }

    function updateRatingProfilePill() {
        if (!els.ratingProfileLabel) return;
        const name = data.raterName || getSavedRaterName();
        els.ratingProfileLabel.textContent = name ? name : "Set Rating Name";
    }

    function buildSkeletonLoader(kind, count, labelText) {
        const wrap = el("div", "skel-wrap");
        wrap.setAttribute("role", "status");
        wrap.setAttribute("aria-busy", "true");
        wrap.setAttribute("aria-label", labelText || "Loading content");

        if (labelText) {
            const status = el("div", "skel-status-line");
            status.appendChild(el("span", "skel-status-dot"));
            status.appendChild(document.createTextNode(labelText));
            wrap.appendChild(status);
        }

        const n = Math.max(1, Number(count) || 3);
        if (kind === "reviews") {
            for (let i = 0; i < n; i++) {
                const r = el("div", "skel-review-row");
                r.appendChild(el("div", "skel-block skel-line-md"));
                r.appendChild(el("div", "skel-block skel-line-lg"));
                wrap.appendChild(r);
            }
            return wrap;
        }

        const list = el("div", kind === "grid" ? "skel-grid" : "skel-wrap");
        for (let i = 0; i < n; i++) {
            const card = el("div", "skel-card");
            const head = el("div", "skel-row-head");
            head.appendChild(el("div", "skel-block " + (kind === "tools" ? "skel-thumb" : "skel-avatar")));
            const copy = el("div", "skel-copy");
            copy.appendChild(el("div", "skel-block skel-line-lg"));
            copy.appendChild(el("div", "skel-block skel-line-md"));
            if (kind === "tools") copy.appendChild(el("div", "skel-block skel-line-sm"));
            head.appendChild(copy);
            card.appendChild(head);

            if (kind !== "compact") {
                const chips = el("div", "skel-chips");
                chips.appendChild(el("div", "skel-block skel-chip"));
                chips.appendChild(el("div", "skel-block skel-chip"));
                card.appendChild(chips);
            }
            if (kind === "directory" || kind === "grid") {
                const acts = el("div", "skel-actions");
                acts.appendChild(el("div", "skel-block skel-btn"));
                acts.appendChild(el("div", "skel-block skel-btn"));
                card.appendChild(acts);
            }
            list.appendChild(card);
        }
        wrap.appendChild(list);
        return wrap;
    }
    window.SITESABI_SKELETON = buildSkeletonLoader;

    function buildBootStageSkeleton() {
        const stage = el("div", "boot-stage-shell");
        stage.setAttribute("role", "status");
        stage.setAttribute("aria-busy", "true");
        stage.setAttribute("aria-label", "Loading SiteSabi directory");

        const status = el("div", "skel-status-line boot-status-line");
        status.appendChild(el("span", "skel-status-dot"));
        status.appendChild(document.createTextNode("Preparing live marketplace, trades, and prices…"));
        stage.appendChild(status);

        // Hero aperture reservation (16:9 / 3:1 desktop capped)
        const hero = el("div", "skel-card boot-hero-skel");
        hero.appendChild(el("div", "skel-block skel-chip"));
        hero.appendChild(el("div", "skel-block boot-hero-title"));
        hero.appendChild(el("div", "skel-block boot-hero-sub"));
        hero.appendChild(el("div", "skel-block boot-hero-cta"));
        stage.appendChild(hero);

        // Golden ratio 1.618 : 1 launchpad reservation
        const launch = el("div", "boot-launchpad-skel");
        const primary = el("div", "skel-card boot-primary-skel");
        primary.appendChild(el("div", "skel-row-head"));
        primary.firstChild.appendChild(el("div", "skel-block skel-avatar"));
        const pCopy = el("div", "skel-copy");
        pCopy.appendChild(el("div", "skel-block skel-line-sm"));
        pCopy.appendChild(el("div", "skel-block skel-line-lg"));
        primary.firstChild.appendChild(pCopy);
        const pChips = el("div", "skel-chips");
        pChips.appendChild(el("div", "skel-block skel-chip"));
        pChips.appendChild(el("div", "skel-block skel-chip"));
        pChips.appendChild(el("div", "skel-block skel-chip"));
        primary.appendChild(pChips);
        primary.appendChild(el("div", "skel-block skel-btn"));

        const rail = el("div", "boot-rail-skel");
        for (let i = 0; i < 2; i++) {
            const tile = el("div", "skel-card boot-rail-tile");
            const rHead = el("div", "skel-row-head");
            rHead.appendChild(el("div", "skel-block skel-avatar"));
            const rCopy = el("div", "skel-copy");
            rCopy.appendChild(el("div", "skel-block skel-line-lg"));
            rCopy.appendChild(el("div", "skel-block skel-line-md"));
            rHead.appendChild(rCopy);
            tile.appendChild(rHead);
            rail.appendChild(tile);
        }
        launch.appendChild(primary);
        launch.appendChild(rail);
        stage.appendChild(launch);

        // Paired strip reservation
        const strip = el("div", "boot-strip-skel");
        for (let i = 0; i < 2; i++) {
            const card = el("div", "skel-card boot-strip-tile");
            const sHead = el("div", "skel-row-head");
            sHead.appendChild(el("div", "skel-block skel-avatar"));
            const sCopy = el("div", "skel-copy");
            sCopy.appendChild(el("div", "skel-block skel-line-md"));
            sCopy.appendChild(el("div", "skel-block skel-line-sm"));
            sHead.appendChild(sCopy);
            card.appendChild(sHead);
            strip.appendChild(card);
        }
        stage.appendChild(strip);

        return stage;
    }

    function formatRatingNumber(avg) {
        const num = Number(avg);
        if (!Number.isFinite(num) || num <= 0) return "0.0";
        return num.toFixed(1);
    }

    function buildRatingChip(avg, count, opts) {
        const o = opts || {};
        const c = Number(count) || 0;
        const a = Number(avg) || 0;
        const classes = ["rating-chip"];
        if (o.onDark) classes.push("on-dark");
        if (c <= 0 && !o.onDark) classes.push("muted");
        const label = c > 0
            ? "★ " + formatRatingNumber(a) + " (" + c + ")" + (o.suffix ? " " + o.suffix : "")
            : (o.emptyText || "☆ No ratings yet");
        return el("span", classes.join(" "), label);
    }

    function effectiveProductRating(prod) {
        const pCount = Number(prod.product_rating_count) || 0;
        const pAvg = Number(prod.product_avg_rating) || 0;
        if (pCount > 0 && pAvg > 0) return { avg: pAvg, count: pCount, isSellerFallback: false };
        const sCount = Number(prod.seller_rating_count) || 0;
        const sAvg = Number(prod.seller_avg_rating) || 0;
        if (sCount > 0 && sAvg > 0) return { avg: sAvg, count: sCount, isSellerFallback: true };
        return { avg: 0, count: 0, isSellerFallback: false };
    }

    function isPremiumTier(item) {
        return String((item && (item.plan_tier || item.seller_plan_tier || item.owner_plan_tier)) || "FREE").toUpperCase() === "PREMIUM";
    }

    function normalizedPlanTier(item) {
        const raw = String((item && (item.plan_tier || item.seller_plan_tier || item.owner_plan_tier)) || "FREE").toUpperCase();
        if (raw === "PREMIUM" || raw === "PAID") return raw;
        return "FREE";
    }

    function safeMediaUrl(url, width) {
        const raw = String(url || "").trim();
        if (!raw) return "";
        if (raw.includes("res.cloudinary.com/") && window.SITESABI_CLOUDINARY && typeof window.SITESABI_CLOUDINARY.optimizedUrl === "function") {
            return window.SITESABI_CLOUDINARY.optimizedUrl(raw, width || 240);
        }
        if (window.SITESABI_MEDIA && typeof window.SITESABI_MEDIA.optimizedUrl === "function") {
            return window.SITESABI_MEDIA.optimizedUrl(raw, width || 240);
        }
        try {
            const parsed = new URL(raw);
            return parsed.protocol === "https:" || parsed.protocol === "http:" ? raw : "";
        } catch (_e) {
            return "";
        }
    }

    function buildTierBadge(tier) {
        const t = String(tier || "FREE").toUpperCase();
        if (t === "PREMIUM") return el("span", "tier-pill tier-premium", "★ PREMIUM");
        if (t === "PAID") return el("span", "tier-pill tier-paid", "PAID");
        return null;
    }

    function buildMediaThumb(url, alt, width, className) {
        const safe = safeMediaUrl(url, width || 240);
        if (!safe) return null;
        const img = document.createElement("img");
        img.src = safe;
        img.alt = alt || "SiteSabi image";
        img.className = className || "brand-thumb";
        img.loading = "lazy";
        img.addEventListener("error", () => { img.hidden = true; });
        return img;
    }

    function adMatchesViewer(ad, placement, ctxOpts) {
        if (!ad || ad.is_active === false) return false;
        const target = String(placement || "ALL").toUpperCase();
        const p = String(ad.placement || "ALL").toUpperCase();
        if (p !== "ALL" && p !== target) return false;

        const sess = window.QR_PORTAL && typeof window.QR_PORTAL.getSession === "function" ? window.QR_PORTAL.getSession() : null;
        const isRegistered = Boolean(sess && sess.user && sess.user.id);
        const viewerRole = isRegistered ? String(sess.user.role || "").toUpperCase() : "UNREGISTERED";
        const opts = ctxOpts || {};
        const activeVertical = String(opts.vertical || route.vertical || route.category || "").trim().toLowerCase();
        const viewerState = String(opts.state || filters.state || (sess && sess.user && sess.user.state) || "").trim().toLowerCase();
        const viewerLga = String(opts.lga || filters.lga || (sess && sess.user && sess.user.lga) || "").trim().toLowerCase();
        const viewerPlace = String(opts.place || filters.market || (sess && sess.user && sess.user.market_or_plaza) || "").trim().toLowerCase();

        const tier = String(ad.ad_tier || "ALL_USERS").toUpperCase();
        const aud = String(ad.target_audience || "ALL").toUpperCase();
        if (tier === "VERTICAL_GUEST" && isRegistered) return false;
        if (aud === "UNREGISTERED" && isRegistered) return false;
        if (aud === "CLIENT" && isRegistered && viewerRole !== "CLIENT") return false;
        if (["ARTISAN", "SITE_ENGINEER", "SELLER"].includes(aud) && viewerRole !== aud) return false;

        const tv = String(ad.target_vertical || "").trim().toLowerCase();
        if (tv && activeVertical && !activeVertical.includes(tv) && !tv.includes(activeVertical)) return false;

        const ts = String(ad.target_state || "").trim().toLowerCase();
        if (ts && viewerState && ts !== viewerState) return false;

        const tl = String(ad.target_lga || "").trim().toLowerCase();
        if (tl && viewerLga && tl !== viewerLga) return false;

        const tp = String(ad.target_place || "").trim().toLowerCase();
        if (tp && viewerPlace && !viewerPlace.includes(tp)) return false;

        return true;
    }

    function adTierLabel(tier) {
        const t = String(tier || "ALL_USERS").toUpperCase();
        if (t === "VERTICAL_GUEST") return "Guest Vertical";
        if (t === "TARGETED_LOCAL") return "Local Target";
        return "Sponsored";
    }

    function buildAdvertStrip(placement, ctxOpts) {
        const matches = (data.adverts || []).filter((ad) => adMatchesViewer(ad, placement, ctxOpts));
        if (matches.length === 0) return null;
        const strip = el("div", "advert-banner-strip");
        matches.slice(0, 3).forEach((ad) => {
            const card = el("article", "advert-banner-card");
            const img = buildMediaThumb(ad.banner_image_url, ad.title || "Sponsored Banner", 960, "advert-banner-img");
            if (img) card.appendChild(img);
            const body = el("div", "advert-banner-body");
            const top = el("div", "advert-banner-meta");
            top.appendChild(el("span", "tier-pill tier-sponsored", adTierLabel(ad.ad_tier).toUpperCase()));
            if (ad.business_name) top.appendChild(el("span", "card-subtitle", ad.business_name));
            body.appendChild(top);
            body.appendChild(el("h3", "advert-banner-title", ad.title || "Featured Promotion"));
            if (ad.subtitle) body.appendChild(el("p", "advert-banner-sub", ad.subtitle));
            const acts = el("div", "card-actions");
            const rawTarget = String(ad.target_url || "").trim();
            if (rawTarget) {
                try {
                    const u = new URL(rawTarget);
                    if (u.protocol === "https:" || u.protocol === "http:") {
                        const open = el("a", "btn btn-sm btn-primary", "Learn More →");
                        open.href = u.href;
                        open.target = "_blank";
                        open.rel = "noopener noreferrer";
                        acts.appendChild(open);
                    }
                } catch (_e) {
                    // Ignore malformed advert link
                }
            }
            const waNum = String(ad.contact_whatsapp || ad.contact_phone || "").trim();
            const callNum = String(ad.contact_phone || ad.contact_whatsapp || "").trim();
            const waHref = waNum ? toWhatsAppHref(waNum, "Hello, I saw your advert '" + (ad.title || "") + "' on SiteSabi.") : "";
            if (waHref) {
                const wa = el("a", "btn btn-sm btn-whatsapp", "WhatsApp");
                wa.href = waHref;
                wa.target = "_blank";
                wa.rel = "noopener noreferrer";
                acts.appendChild(wa);
            }
            const telHref = callNum ? toTelHref(callNum) : "";
            if (telHref) {
                const call = el("a", "btn btn-sm btn-outline", "Call");
                call.href = telHref;
                acts.appendChild(call);
            }
            if (acts.childNodes.length > 0) body.appendChild(acts);
            card.appendChild(body);
            strip.appendChild(card);
        });
        return strip;
    }

    function sortMarketProducts(list, sortMode) {
        const copy = Array.isArray(list) ? list.slice() : [];
        const mode = String(sortMode || "BEST").toUpperCase();
        copy.sort((a, b) => {
            const aPrem = isPremiumTier(a) ? 1 : 0;
            const bPrem = isPremiumTier(b) ? 1 : 0;
            if (aPrem !== bPrem) return bPrem - aPrem;

            const aInStock = a.is_available && (Number(a.stock_quantity) || 0) > 0 ? 1 : 0;
            const bInStock = b.is_available && (Number(b.stock_quantity) || 0) > 0 ? 1 : 0;
            if (aInStock !== bInStock) return bInStock - aInStock;

            const aPrice = Number(a.price_ngn) || 0;
            const bPrice = Number(b.price_ngn) || 0;
            const aRate = effectiveProductRating(a);
            const bRate = effectiveProductRating(b);

            if (mode === "CHEAPEST") {
                if (aPrice !== bPrice) return aPrice - bPrice;
                if (aRate.avg !== bRate.avg) return bRate.avg - aRate.avg;
                return String(a.name || "").localeCompare(String(b.name || ""));
            }
            if (mode === "HIGHEST_RATED") {
                if (aRate.avg !== bRate.avg) return bRate.avg - aRate.avg;
                if (aRate.count !== bRate.count) return bRate.count - aRate.count;
                if (aPrice !== bPrice) return aPrice - bPrice;
                return String(a.name || "").localeCompare(String(b.name || ""));
            }
            if (mode === "NEWEST") {
                const aTime = Date.parse(a.updated_at || "") || 0;
                const bTime = Date.parse(b.updated_at || "") || 0;
                if (aTime !== bTime) return bTime - aTime;
                return String(a.name || "").localeCompare(String(b.name || ""));
            }
            // Default: BEST (highest rating, then cheapest price)
            if (Math.abs(aRate.avg - bRate.avg) > 0.001) return bRate.avg - aRate.avg;
            if (aPrice !== bPrice) return aPrice - bPrice;
            if (aRate.count !== bRate.count) return bRate.count - aRate.count;
            return String(a.name || "").localeCompare(String(b.name || ""));
        });
        return copy;
    }

    function updateLocalRatingCache(targetType, targetId, avg, count) {
        const type = String(targetType || "").toUpperCase();
        const id = String(targetId || "");
        const nextAvg = Number(avg) || 0;
        const nextCount = Number(count) || 0;

        if (type === "PROVIDER" || type === "SELLER") {
            [data.providers, data.pros, data.sellers].forEach((arr) => {
                arr.forEach((row) => {
                    if (String(row.id) === id) {
                        row.avg_rating = nextAvg;
                        row.rating_count = nextCount;
                    }
                });
            });
            if (type === "SELLER") {
                data.inventoryProducts.forEach((prod) => {
                    if (String(prod.seller_user_id) === id) {
                        prod.seller_avg_rating = nextAvg;
                        prod.seller_rating_count = nextCount;
                    }
                });
            }
        } else if (type === "PRODUCT") {
            data.inventoryProducts.forEach((prod) => {
                if (String(prod.product_uid) === id) {
                    prod.product_avg_rating = nextAvg;
                    prod.product_rating_count = nextCount;
                }
            });
        }
    }

    function renderStarText(count) {
        const n = Math.max(0, Math.min(5, Math.round(Number(count) || 0)));
        return "★".repeat(n) + "☆".repeat(5 - n);
    }

    async function syncDeviceRaterProfile() {
        if (!isConfigured()) return;
        const deviceId = data.deviceId || getOrCreateDeviceId();
        try {
            const rows = await callRpc("get_device_rater_profile", { p_device_id: deviceId });
            const profile = Array.isArray(rows) ? rows[0] : rows;
            if (profile && profile.display_name) {
                if (!getSavedRaterName()) {
                    saveRaterName(profile.display_name);
                }
                data.raterCount = Number(profile.ratings_count) || 0;
            }
        } catch (_e) {
            // Schema may not yet have ratings RPCs deployed; fail silently on startup
        }
    }

    function appendReviewList(container, reviews) {
        clearNode(container);
        if (!Array.isArray(reviews) || reviews.length === 0) {
            container.appendChild(el("p", "meta-line", "No ratings yet. Be the first to rate!"));
            return;
        }
        reviews.forEach((rev) => {
            const card = el("div", "review-card");
            const head = el("div", "review-head");
            const who = el("div");
            who.appendChild(el("span", "review-author", rev.rater_name || "Guest"));
            const roleBadge = rev.rater_role && rev.rater_role !== "GUEST" ? roleLabel(rev.rater_role) : "Guest Visitor";
            who.appendChild(document.createTextNode(" • " + roleBadge));
            head.appendChild(who);
            head.appendChild(el("span", "rating-chip", renderStarText(rev.rating) + " " + (rev.rating || 0) + "/5"));
            card.appendChild(head);
            if (rev.comment) {
                card.appendChild(el("p", "review-comment", rev.comment));
            }
            const metaParts = [];
            if (rev.rater_device_hint) metaParts.push("Device " + rev.rater_device_hint);
            const dt = formatDate(rev.updated_at);
            if (dt) metaParts.push(dt);
            if (metaParts.length > 0) {
                card.appendChild(el("span", "review-meta", metaParts.join(" • ")));
            }
            container.appendChild(card);
        });
    }

    let lastRatingModalFocus = null;
    let lastDetailModalFocus = null;

    function focusModalClose(btn) {
        if (!btn || typeof btn.focus !== "function") return;
        if (typeof window.requestAnimationFrame === "function") {
            window.requestAnimationFrame(() => btn.focus());
        } else {
            btn.focus();
        }
    }

    function closeRatingModal() {
        if (els.ratingModal) els.ratingModal.hidden = true;
        if (lastRatingModalFocus && typeof lastRatingModalFocus.focus === "function") {
            lastRatingModalFocus.focus();
        }
        lastRatingModalFocus = null;
    }

    function openRatingProfileModal() {
        lastRatingModalFocus = document.activeElement;
        const deviceId = data.deviceId || getOrCreateDeviceId();
        els.ratingModalTitle.textContent = "Guest Rating Profile";
        els.ratingModalSubtitle.textContent = "Rate artisans, engineers, shops & materials without creating an account.";
        clearNode(els.ratingModalBody);

        const sec = el("div", "modal-section rating-form");
        const hint = el(
            "div",
            "device-hint",
            "Browser Device ID: " + shortDeviceId(deviceId) + (data.raterCount > 0 ? " • " + data.raterCount + " rating" + (data.raterCount === 1 ? "" : "s") + " submitted" : " • Tied to your display name when you rate")
        );
        sec.appendChild(hint);

        const nameField = el("div", "field");
        nameField.appendChild(el("label", "", "Your Display Name (required to rate)"));
        const nameInput = el("input");
        nameInput.type = "text";
        nameInput.maxLength = 80;
        nameInput.placeholder = "e.g. Chinedu O., Amina K., Engr. Musa";
        nameInput.value = data.raterName || getSavedRaterName();
        nameField.appendChild(nameInput);
        sec.appendChild(nameField);

        const feedback = el("div", "rating-feedback");
        feedback.hidden = true;
        sec.appendChild(feedback);

        const actions = el("div", "card-actions");
        actions.style.borderTop = "none";
        actions.style.paddingTop = "0";
        const saveBtn = el("button", "btn btn-primary", "Save Rating Name");
        saveBtn.type = "button";
        saveBtn.addEventListener("click", () => {
            const cleaned = nameInput.value.trim();
            if (cleaned.length < 2) {
                feedback.className = "rating-feedback error";
                feedback.textContent = "Please enter at least 2 characters for your display name.";
                feedback.hidden = false;
                return;
            }
            saveRaterName(cleaned);
            feedback.className = "rating-feedback success";
            feedback.textContent = "Saved! Ratings from this browser will display as \"" + cleaned + "\".";
            feedback.hidden = false;
        });
        actions.appendChild(saveBtn);
        sec.appendChild(actions);

        els.ratingModalBody.appendChild(sec);
        els.ratingModal.hidden = false;
        focusModalClose(els.closeRatingModalBtn);
    }

    function ratedTargetKey(targetType, targetId) {
        return String(targetType || "").toUpperCase() + ":" + String(targetId || "");
    }

    function getLocalRatedTargets() {
        try {
            const raw = window.localStorage.getItem(RATED_TARGETS_KEY);
            if (!raw) return {};
            const parsed = JSON.parse(raw);
            return parsed && typeof parsed === "object" ? parsed : {};
        } catch (_e) {
            return {};
        }
    }

    function saveLocalRatedTarget(targetType, targetId, entry) {
        try {
            const map = getLocalRatedTargets();
            map[ratedTargetKey(targetType, targetId)] = entry;
            window.localStorage.setItem(RATED_TARGETS_KEY, JSON.stringify(map));
        } catch (_e) {
            // ignore storage quota / privacy mode errors
        }
    }

    function openRatingModal(opts) {
        const targetType = String(opts.targetType || "PROVIDER").toUpperCase();
        const targetId = String(opts.targetId || "");
        const targetLabel = String(opts.title || "").trim();
        const deviceId = data.deviceId || getOrCreateDeviceId();
        const localMap = getLocalRatedTargets();
        const localExisting = localMap[ratedTargetKey(targetType, targetId)] || null;
        let hasExistingRating = Boolean(localExisting);
        let isAccountLocked = false;

        els.ratingModalTitle.textContent = "Rate: " + (targetLabel || "Listing");
        els.ratingModalSubtitle.textContent = opts.subtitle || targetType;
        clearNode(els.ratingModalBody);

        const activeSession = window.QR_PORTAL && typeof window.QR_PORTAL.getSession === "function"
            ? window.QR_PORTAL.getSession()
            : null;
        const sessionUserId = activeSession && activeSession.user ? activeSession.user.id : null;
        const sessionToken = activeSession ? activeSession.sessionToken : null;
        const sessionDisplayName = activeSession && activeSession.user
            ? String(activeSession.user.full_name || activeSession.user.business_name || "").trim()
            : "";

        const summarySec = el("div", "modal-section");
        const summaryRow = el("div", "tag-row");
        const avgChip = buildRatingChip(opts.avg, opts.count);
        summaryRow.appendChild(avgChip);
        summaryRow.appendChild(el(
            "span",
            activeSession ? "chip" : "chip neutral",
            activeSession
                ? "Verified • " + window.QR_PORTAL.roleLabel(activeSession.user.role)
                : "Device " + shortDeviceId(deviceId)
        ));
        summarySec.appendChild(summaryRow);
        els.ratingModalBody.appendChild(summarySec);

        const formSec = el("div", "modal-section rating-form");
        if (!isConfigured()) {
            formSec.appendChild(el("div", "rating-feedback error", "Connect Supabase in your hosting env vars (Vercel, Cloudflare, Netlify, etc. — or website/config.js) and run supabase/schema.sql to submit and view live ratings."));
        }

        const existingNotice = el("div", "device-hint");
        formSec.appendChild(existingNotice);

        const nameField = el("div", "field");
        nameField.appendChild(el("label", "", activeSession ? "Display Name (Signed-in Account)" : "Your Name (Required — linked to this device)"));
        const nameInput = el("input");
        nameInput.type = "text";
        nameInput.maxLength = 80;
        nameInput.placeholder = "Enter your name (e.g. Tunde A.)";
        nameInput.value = sessionDisplayName || (localExisting && localExisting.raterName) || data.raterName || getSavedRaterName();
        nameField.appendChild(nameInput);
        formSec.appendChild(nameField);

        const starWrap = el("div", "field");
        starWrap.appendChild(el("label", "", "Your Star Rating"));
        const starPicker = el("div", "star-picker");
        let selectedStars = 0;
        const starBtns = [];
        const starStatus = el("span", "star-label", "Select 1 to 5 stars");
        const starWords = ["", "Poor", "Fair", "Good", "Very Good", "Excellent"];

        function paintStars(val) {
            selectedStars = val;
            starBtns.forEach((btn, idx) => {
                const active = idx < val;
                btn.className = active ? "star-btn active" : "star-btn";
                btn.setAttribute("aria-pressed", active ? "true" : "false");
            });
            starStatus.textContent = val > 0 ? val + "/5 — " + starWords[val] : "Select 1 to 5 stars";
        }

        for (let i = 1; i <= 5; i += 1) {
            const sb = el("button", "star-btn", "★");
            sb.type = "button";
            sb.setAttribute("aria-label", "Rate " + i + " star" + (i === 1 ? "" : "s"));
            sb.setAttribute("aria-pressed", "false");
            sb.addEventListener("click", () => {
                if (!isAccountLocked) paintStars(i);
            });
            starBtns.push(sb);
            starPicker.appendChild(sb);
        }
        starPicker.appendChild(starStatus);
        starWrap.appendChild(starPicker);
        formSec.appendChild(starWrap);

        const commentField = el("div", "field");
        commentField.appendChild(el("label", "", "Short Review (Optional)"));
        const commentInput = el("textarea");
        commentInput.maxLength = 500;
        commentInput.placeholder = "Share experience, pricing fairness, quality, or punctuality…";
        commentInput.value = (localExisting && localExisting.comment) || "";
        commentField.appendChild(commentInput);
        formSec.appendChild(commentField);

        const feedback = el("div", "rating-feedback");
        feedback.hidden = true;
        formSec.appendChild(feedback);

        const submitBtn = el("button", "btn btn-primary", "Submit Rating");
        submitBtn.type = "button";
        formSec.appendChild(submitBtn);
        els.ratingModalBody.appendChild(formSec);

        function applySingleRatingState(existingStars, locked) {
            isAccountLocked = Boolean(locked);
            nameInput.disabled = isAccountLocked || !isConfigured();
            commentInput.disabled = isAccountLocked || !isConfigured();
            starBtns.forEach((btn) => { btn.disabled = isAccountLocked || !isConfigured(); });

            if (isAccountLocked) {
                existingNotice.className = "rating-feedback error";
                existingNotice.textContent = "This browser already rated this item with a signed-in account. Tap Sign In to update your single rating.";
                submitBtn.disabled = true;
                submitBtn.textContent = "Sign In Required to Update";
            } else if (hasExistingRating && existingStars > 0) {
                existingNotice.className = "rating-feedback success";
                existingNotice.textContent = "Already rated " + existingStars + "★ from this browser • Updating your single rating (1 per user or device).";
                submitBtn.disabled = !isConfigured();
                submitBtn.textContent = "Update My Rating";
            } else {
                existingNotice.className = "device-hint";
                existingNotice.textContent = "Limit: 1 rating per user or device. Submitting again updates your previous rating.";
                submitBtn.disabled = !isConfigured();
                submitBtn.textContent = "Submit Rating";
            }
        }

        if (localExisting && Number(localExisting.rating) >= 1 && Number(localExisting.rating) <= 5) {
            paintStars(Number(localExisting.rating));
            applySingleRatingState(Number(localExisting.rating), false);
        } else {
            applySingleRatingState(0, false);
        }

        const reviewsSec = el("div", "modal-section");
        reviewsSec.appendChild(el("strong", "", "Recent Ratings & Reviews"));
        const reviewsList = el("div", "review-list");
        if (isConfigured()) {
            reviewsList.appendChild(buildSkeletonLoader("reviews", 2, "Loading reviews…"));
        } else {
            reviewsList.appendChild(el("p", "meta-line", "Connect Supabase to load reviews."));
        }
        reviewsSec.appendChild(reviewsList);
        els.ratingModalBody.appendChild(reviewsSec);

        async function loadMyExistingRating() {
            if (!isConfigured()) return;
            try {
                const rows = await callRpc("get_my_directory_rating", {
                    p_device_id: deviceId,
                    p_target_type: targetType,
                    p_target_id: targetId,
                    p_user_id: sessionUserId,
                    p_session_token: sessionToken
                });
                const row = Array.isArray(rows) ? rows[0] : null;
                if (row) {
                    hasExistingRating = true;
                    const rVal = Math.max(1, Math.min(5, Number(row.rating) || 1));
                    if (row.is_account_locked) {
                        paintStars(rVal);
                        applySingleRatingState(rVal, true);
                    } else {
                        if (row.rater_name) nameInput.value = row.rater_name;
                        commentInput.value = row.comment || "";
                        paintStars(rVal);
                        saveLocalRatedTarget(targetType, targetId, {
                            rating: rVal,
                            comment: row.comment || "",
                            raterName: row.rater_name || "",
                            updatedAt: row.updated_at || new Date().toISOString()
                        });
                        applySingleRatingState(rVal, false);
                    }
                }
            } catch (_err) {
                // Gracefully skip if older Supabase schema hasn't deployed get_my_directory_rating yet
            }
        }

        async function refreshReviews() {
            if (!isConfigured() && !(window.SITESABI_TURSO && window.SITESABI_TURSO.isConfigured())) return;
            try {
                let rows = null;
                if (window.SITESABI_TURSO && window.SITESABI_TURSO.isConfigured()) {
                    try {
                        rows = await window.SITESABI_TURSO.listRatings(targetType, targetId, 30);
                    } catch (_e) {
                        rows = null;
                    }
                }
                if (!rows && isConfigured()) {
                    rows = await callRpc("list_directory_ratings", {
                        p_target_type: targetType,
                        p_target_id: targetId,
                        p_limit: 30
                    });
                }
                const list = Array.isArray(rows) ? rows : [];
                appendReviewList(reviewsList, list);
                if (list.length > 0) {
                    const top = list[0];
                    const nextAvg = Number(top.avg_rating) || 0;
                    const nextCount = Number(top.rating_count) || list.length;
                    avgChip.className = "rating-chip";
                    avgChip.textContent = "★ " + formatRatingNumber(nextAvg) + " (" + nextCount + ")";
                    updateLocalRatingCache(targetType, targetId, nextAvg, nextCount);
                }
            } catch (err) {
                clearNode(reviewsList);
                reviewsList.appendChild(el("p", "meta-line", err && err.message ? err.message : "Could not load reviews yet."));
            }
        }

        submitBtn.addEventListener("click", async () => {
            if (isAccountLocked) return;
            const cleanName = nameInput.value.trim();
            if (cleanName.length < 2) {
                feedback.className = "rating-feedback error";
                feedback.textContent = "Please enter your name (at least 2 characters) to link with this device ID.";
                feedback.hidden = false;
                nameInput.focus();
                return;
            }
            if (selectedStars < 1 || selectedStars > 5) {
                feedback.className = "rating-feedback error";
                feedback.textContent = "Please select between 1 and 5 stars.";
                feedback.hidden = false;
                return;
            }
            const cleanComment = commentInput.value.trim();
            submitBtn.disabled = true;
            submitBtn.textContent = hasExistingRating ? "Updating…" : "Submitting…";
            feedback.hidden = true;
            try {
                let res = null;
                if (window.SITESABI_TURSO && window.SITESABI_TURSO.isConfigured()) {
                    try {
                        res = await window.SITESABI_TURSO.submitRating({
                            device_id: deviceId,
                            rater_name: cleanName,
                            target_type: targetType,
                            target_id: targetId,
                            rating: selectedStars,
                            comment: cleanComment,
                            target_label: targetLabel
                        }, window.QR_PORTAL && window.QR_PORTAL.getSession ? window.QR_PORTAL.getSession() : null);
                    } catch (tursoErr) {
                        if (tursoErr && tursoErr.status >= 400 && tursoErr.status < 500) {
                            throw tursoErr;
                        }
                        res = null;
                    }
                }
                if (!res) {
                    res = await callRpc("submit_directory_rating", {
                        p_device_id: deviceId,
                        p_rater_name: cleanName,
                        p_target_type: targetType,
                        p_target_id: targetId,
                        p_rating: selectedStars,
                        p_comment: cleanComment,
                        p_user_id: sessionUserId,
                        p_session_token: sessionToken,
                        p_target_label: targetLabel
                    });
                }
                const row = Array.isArray(res) ? res[0] : res;
                const wasUpdated = Boolean(row && row.is_updated) || hasExistingRating;
                saveRaterName(cleanName);
                saveLocalRatedTarget(targetType, targetId, {
                    rating: selectedStars,
                    comment: cleanComment,
                    raterName: cleanName,
                    updatedAt: (row && row.updated_at) || new Date().toISOString()
                });
                if (!wasUpdated) {
                    data.raterCount = (data.raterCount || 0) + 1;
                }
                hasExistingRating = true;
                if (row) {
                    const nextAvg = Number(row.avg_rating) || selectedStars;
                    const nextCount = Number(row.rating_count) || 1;
                    avgChip.className = "rating-chip";
                    avgChip.textContent = "★ " + formatRatingNumber(nextAvg) + " (" + nextCount + ")";
                    updateLocalRatingCache(targetType, targetId, nextAvg, nextCount);
                    if (typeof opts.onSaved === "function") opts.onSaved(nextAvg, nextCount);
                }
                feedback.className = "rating-feedback success";
                feedback.textContent = wasUpdated
                    ? "Updated your single rating for " + (targetLabel || "this listing") + " (" + selectedStars + "★)."
                    : (activeSession
                        ? "Thank you, " + cleanName + "! Your verified rating was saved."
                        : "Thank you, " + cleanName + "! Your rating was saved to this device ID.");
                feedback.hidden = false;
                applySingleRatingState(selectedStars, false);
                await refreshReviews();
                render();
            } catch (err) {
                feedback.className = "rating-feedback error";
                feedback.textContent = err && err.message ? err.message : "Could not submit rating. Ensure supabase/schema.sql is updated.";
                feedback.hidden = false;
                submitBtn.disabled = false;
                submitBtn.textContent = hasExistingRating ? "Update My Rating" : "Submit Rating";
            }
        });

        lastRatingModalFocus = document.activeElement;
        els.ratingModal.hidden = false;
        focusModalClose(els.closeRatingModalBtn);
        loadMyExistingRating();
        refreshReviews();
    }

    function isConfigured() {
        const url = String(cfg.SUPABASE_URL || "").trim();
        const key = String(cfg.SUPABASE_ANON_KEY || "").trim();
        if (!url.startsWith("https://") || key.length <= 20) return false;
        const uUp = url.toUpperCase();
        const kUp = key.toUpperCase();
        if (kUp.startsWith("SB_SECRET_")) return false;
        return !uUp.includes("YOUR_PROJECT_REF") && !kUp.includes("YOUR_SUPABASE_ANON_KEY");
    }

    function apiBaseUrl() {
        return String(cfg.SUPABASE_URL || "").trim().replace(/\/+$/, "");
    }

    async function callRpc(fnName, payload) {
        const endpoint = apiBaseUrl() + "/rest/v1/rpc/" + encodeURIComponent(fnName);
        const key = String(cfg.SUPABASE_ANON_KEY || "").trim();
        const headers = {
            "Content-Type": "application/json",
            "apikey": key
        };
        // Per Supabase docs: only pass Authorization: Bearer for legacy 3-part JWT keys, never for sb_publishable_ keys.
        if (key.split(".").length === 3) {
            headers["Authorization"] = "Bearer " + key;
        }
        const res = await fetch(endpoint, {
            method: "POST",
            headers,
            body: JSON.stringify(payload || {})
        });
        if (!res.ok) {
            let msg = "Request failed (" + res.status + ")";
            let code = "";
            try {
                const err = await res.json();
                if (err && err.message) msg = err.message;
                if (err && err.code) code = String(err.code);
            } catch (_e) {
                // Keep generic error message
            }
            const error = new Error(msg);
            error.status = res.status;
            error.code = code;
            throw error;
        }
        return res.json();
    }

    function el(tag, className, text) {
        const node = document.createElement(tag);
        if (className) node.className = className;
        if (text !== undefined && text !== null) node.textContent = String(text);
        return node;
    }

    function clearNode(node) {
        while (node.firstChild) node.removeChild(node.firstChild);
    }

    function makeInteractive(node, handler, ariaLabel) {
        node.setAttribute("role", "button");
        node.setAttribute("tabindex", "0");
        if (ariaLabel) node.setAttribute("aria-label", ariaLabel);
        node.addEventListener("click", (e) => {
            if (e.target.closest("a, button, input, select")) return;
            handler();
        });
        node.addEventListener("keydown", (e) => {
            if (e.key === "Enter" || e.key === " ") {
                e.preventDefault();
                handler();
            }
        });
        return node;
    }

    function formatNaira(amount) {
        const num = Number(amount);
        if (!Number.isFinite(num)) return "₦0";
        return "₦" + Math.round(num).toLocaleString("en-NG");
    }

    function formatDate(iso) {
        if (!iso) return "";
        const d = new Date(iso);
        if (Number.isNaN(d.getTime())) return "";
        return d.toLocaleDateString("en-NG", { day: "2-digit", month: "short", year: "numeric" });
    }

    function formatLocation(stateName, lga, market) {
        return [market, lga, stateName]
            .map((v) => String(v || "").trim())
            .filter(Boolean)
            .join(", ");
    }

    function parseCoord(val) {
        if (val === null || val === undefined || String(val).trim() === "") return null;
        const num = Number(val);
        return Number.isFinite(num) ? num : null;
    }

    function hasValidCoords(row) {
        if (!row) return false;
        const lat = parseCoord(row.latitude);
        const lng = parseCoord(row.longitude);
        return lat !== null && lng !== null && lat >= -90 && lat <= 90 && lng >= -180 && lng <= 180;
    }

    function formatCoords(lat, lng) {
        const a = parseCoord(lat);
        const b = parseCoord(lng);
        if (a === null || b === null) return "";
        return a.toFixed(6) + ", " + b.toFixed(6);
    }

    function osmUrl(lat, lng) {
        const a = parseCoord(lat);
        const b = parseCoord(lng);
        if (a === null || b === null) return "";
        return "https://www.openstreetmap.org/?mlat=" + encodeURIComponent(a.toFixed(6)) +
            "&mlon=" + encodeURIComponent(b.toFixed(6)) +
            "#map=16/" + encodeURIComponent(a.toFixed(6)) + "/" + encodeURIComponent(b.toFixed(6));
    }

    function hasUserLocation() {
        const u = data.userLocation;
        return !!(u && Number.isFinite(u.lat) && Number.isFinite(u.lng) && u.lat >= -90 && u.lat <= 90 && u.lng >= -180 && u.lng <= 180);
    }

    function loadCachedUserLocation() {
        try {
            const raw = window.sessionStorage.getItem(USER_LOCATION_KEY);
            if (!raw) return null;
            const parsed = JSON.parse(raw);
            if (!parsed || typeof parsed !== "object") return null;
            const lat = Number(parsed.lat);
            const lng = Number(parsed.lng);
            const updatedAt = Number(parsed.updatedAt) || 0;
            if (!Number.isFinite(lat) || !Number.isFinite(lng)) return null;
            if (Date.now() - updatedAt > USER_LOCATION_TTL_MS) {
                window.sessionStorage.removeItem(USER_LOCATION_KEY);
                return null;
            }
            return {
                lat,
                lng,
                accuracy: Number.isFinite(Number(parsed.accuracy)) ? Number(parsed.accuracy) : null,
                updatedAt
            };
        } catch (_e) {
            return null;
        }
    }

    (function hydrateLocation() {
        const cached = loadCachedUserLocation();
        if (cached) {
            data.userLocation = cached;
            data.userLocationStatus = "active";
        }
    })();

    function saveCachedUserLocation(loc) {
        try {
            if (!loc) {
                window.sessionStorage.removeItem(USER_LOCATION_KEY);
            } else {
                window.sessionStorage.setItem(USER_LOCATION_KEY, JSON.stringify(loc));
            }
        } catch (_e) {
            // Ignore private-browsing storage restrictions
        }
    }

    function clearUserLocation(onDone) {
        data.userLocation = null;
        data.userLocationStatus = "idle";
        data.userLocationError = "";
        saveCachedUserLocation(null);
        if (filters.providerSort === "NEAREST") filters.providerSort = "DEFAULT";
        if (filters.shopSort === "NEAREST") filters.shopSort = "DEFAULT";
        if (typeof onDone === "function") onDone();
    }

    function distanceKm(lat1, lng1, lat2, lng2) {
        const R = 6371;
        const toRad = (deg) => (deg * Math.PI) / 180;
        const dLat = toRad(lat2 - lat1);
        const dLng = toRad(lng2 - lng1);
        const a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
            Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) *
            Math.sin(dLng / 2) * Math.sin(dLng / 2);
        const c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(Math.max(0, 1 - a)));
        return R * c;
    }

    function distanceToItemKm(row) {
        if (!hasUserLocation() || !hasValidCoords(row)) return null;
        return distanceKm(data.userLocation.lat, data.userLocation.lng, parseCoord(row.latitude), parseCoord(row.longitude));
    }

    function formatDistance(km) {
        if (km === null || !Number.isFinite(km)) return "";
        if (km < 1) {
            const meters = Math.max(10, Math.round(km * 1000));
            return meters + " m away";
        }
        if (km < 100) return km.toFixed(1) + " km away";
        return Math.round(km).toLocaleString("en-NG") + " km away";
    }

    function distanceTier(km) {
        if (km <= 5) return "near";
        if (km <= 25) return "mid";
        return "far";
    }

    const icons = window.QR_ICONS || null;

    function makeIcon(name, size, extraClass) {
        return icons ? icons.create(name, size, extraClass) : null;
    }

    function makeIllus(kind, size) {
        return icons ? icons.illustration(kind, size) : null;
    }

    function setButtonIconLabel(btn, iconName, label, size) {
        clearNode(btn);
        btn.classList.add("btn-with-icon");
        const ic = makeIcon(iconName, size || 15);
        if (ic) btn.appendChild(ic);
        btn.appendChild(el("span", "", label));
        return btn;
    }

    function buildEmptyState(kind, title, subtitle) {
        const empty = el("div", "empty-state");
        const illus = makeIllus(kind, 56);
        if (illus) {
            const wrap = el("div", "empty-illus");
            wrap.appendChild(illus);
            empty.appendChild(wrap);
        }
        empty.appendChild(el("h3", "", title));
        empty.appendChild(el("p", "", subtitle));
        return empty;
    }

    function buildDistanceChip(row, options) {
        const km = distanceToItemKm(row);
        if (km === null) return null;
        const opts = options || {};
        const cls = opts.onDark ? "dist-chip on-dark" : "dist-chip " + distanceTier(km);
        const chip = el("span", cls);
        const ic = makeIcon("directions", 13);
        if (ic) chip.appendChild(ic);
        chip.appendChild(document.createTextNode(formatDistance(km)));
        return chip;
    }

    function requestUserLocation(onDone) {
        if (typeof navigator === "undefined" || !navigator.geolocation) {
            data.userLocationStatus = "error";
            data.userLocationError = "GPS location is not supported by this browser.";
            if (typeof onDone === "function") onDone(false);
            return;
        }
        data.userLocationStatus = "loading";
        data.userLocationError = "";
        if (typeof onDone === "function") onDone(null);
        navigator.geolocation.getCurrentPosition(
            (pos) => {
                const loc = {
                    lat: pos.coords.latitude,
                    lng: pos.coords.longitude,
                    accuracy: Number.isFinite(pos.coords.accuracy) ? Math.round(pos.coords.accuracy) : null,
                    updatedAt: Date.now()
                };
                data.userLocation = loc;
                data.userLocationStatus = "active";
                data.userLocationError = "";
                saveCachedUserLocation(loc);
                if (typeof onDone === "function") onDone(true);
            },
            (err) => {
                if (err && err.code === 1) {
                    data.userLocationStatus = "denied";
                    data.userLocationError = "Location access was denied. Enable GPS permission to see distance.";
                } else if (err && err.code === 3) {
                    data.userLocationStatus = "error";
                    data.userLocationError = "Location lookup timed out. Please try again.";
                } else {
                    data.userLocationStatus = "error";
                    data.userLocationError = "Could not detect your current position.";
                }
                if (typeof onDone === "function") onDone(false);
            },
            {
                enableHighAccuracy: true,
                timeout: 12000,
                maximumAge: 60000
            }
        );
    }

    function sortByDistanceIfEnabled(list, sortMode) {
        const useDistance = sortMode === "NEAREST" && hasUserLocation();
        return list
            .map((item, idx) => ({
                item,
                idx,
                prem: isPremiumTier(item) ? 1 : 0,
                dist: useDistance ? distanceToItemKm(item) : null
            }))
            .sort((a, b) => {
                if (a.prem !== b.prem) return b.prem - a.prem;
                if (useDistance) {
                    const aHas = a.dist !== null;
                    const bHas = b.dist !== null;
                    if (aHas && bHas) return a.dist - b.dist;
                    if (aHas) return -1;
                    if (bHas) return 1;
                }
                return a.idx - b.idx;
            })
            .map((entry) => entry.item);
    }

    function buildLocationBar(options) {
        const opts = options || {};
        const bar = el("div", "location-bar");
        const statusWrap = el("div", "location-bar-status");

        const pill = el("span", "location-pill");
        let label = "GPS distance off";
        if (data.userLocationStatus === "loading") {
            pill.classList.add("loading");
            label = "Finding your position…";
        } else if (hasUserLocation()) {
            pill.classList.add("active");
            const acc = data.userLocation.accuracy ? " (±" + Math.round(data.userLocation.accuracy) + "m)" : "";
            label = "Near Me Active" + acc;
        } else if (data.userLocationStatus === "denied" || data.userLocationStatus === "error") {
            pill.classList.add("warn");
            label = "Location unavailable";
        }
        pill.textContent = label;
        statusWrap.appendChild(pill);

        const hint = el("span", "location-bar-hint");
        if (data.userLocationError) {
            hint.textContent = data.userLocationError;
            hint.classList.add("warn");
        } else if (hasUserLocation()) {
            hint.textContent = "Distances & directions start from your current position.";
        } else {
            hint.textContent = "Tap Use My Location to see distances & nearest listings.";
        }
        statusWrap.appendChild(hint);
        bar.appendChild(statusWrap);

        const actions = el("div", "location-bar-actions");

        const locBtn = el("button", "btn btn-location");
        locBtn.type = "button";
        locBtn.disabled = data.userLocationStatus === "loading";
        setButtonIconLabel(
            locBtn,
            "locate",
            data.userLocationStatus === "loading"
                ? "Locating…"
                : (hasUserLocation() ? "Refresh GPS" : "Use My Location"),
            15
        );
        locBtn.addEventListener("click", () => {
            requestUserLocation(() => {
                if (typeof opts.onChange === "function") opts.onChange();
            });
        });
        actions.appendChild(locBtn);

        if (opts.sortKey) {
            const isNearest = filters[opts.sortKey] === "NEAREST" && hasUserLocation();
            const sortBtn = el("button", isNearest ? "btn btn-primary" : "btn");
            sortBtn.type = "button";
            setButtonIconLabel(sortBtn, isNearest ? "check" : "sort_near", isNearest ? "Sorted: Nearest" : "Sort Nearest", 15);
            sortBtn.addEventListener("click", () => {
                if (!hasUserLocation()) {
                    requestUserLocation((ok) => {
                        if (ok === true) filters[opts.sortKey] = "NEAREST";
                        if (typeof opts.onChange === "function") opts.onChange();
                    });
                    return;
                }
                filters[opts.sortKey] = filters[opts.sortKey] === "NEAREST" ? "DEFAULT" : "NEAREST";
                if (typeof opts.onChange === "function") opts.onChange();
            });
            actions.appendChild(sortBtn);
        }

        const manualToggleBtn = el("button", "btn");
        manualToggleBtn.type = "button";
        manualToggleBtn.textContent = "Lat/Lng";
        actions.appendChild(manualToggleBtn);

        if (hasUserLocation()) {
            const clrBtn = el("button", "btn", "Clear");
            clrBtn.type = "button";
            clrBtn.addEventListener("click", () => {
                clearUserLocation(() => {
                    if (typeof opts.onChange === "function") opts.onChange();
                });
            });
            actions.appendChild(clrBtn);
        }

        bar.appendChild(actions);

        const manualRow = el("div", "manual-coords-row");
        manualRow.hidden = true;
        const latIn = el("input");
        latIn.type = "number";
        latIn.step = "any";
        latIn.placeholder = "Latitude (e.g. 6.5244)";
        if (hasUserLocation()) latIn.value = String(Number(data.userLocation.lat).toFixed(5));
        const lngIn = el("input");
        lngIn.type = "number";
        lngIn.step = "any";
        lngIn.placeholder = "Longitude (e.g. 3.3792)";
        if (hasUserLocation()) lngIn.value = String(Number(data.userLocation.lng).toFixed(5));
        const applyBtn = el("button", "btn btn-primary", "Use Coordinates");
        applyBtn.type = "button";
        applyBtn.addEventListener("click", () => {
            const lat = Number(latIn.value);
            const lng = Number(lngIn.value);
            if (!Number.isFinite(lat) || !Number.isFinite(lng) || lat < -90 || lat > 90 || lng < -180 || lng > 180) {
                data.userLocationError = "Enter valid latitude (-90..90) and longitude (-180..180).";
                if (typeof opts.onChange === "function") opts.onChange();
                return;
            }
            data.userLocation = { lat, lng, accuracy: null, updatedAt: Date.now() };
            data.userLocationStatus = "active";
            data.userLocationError = "";
            if (opts.sortKey) filters[opts.sortKey] = "NEAREST";
            saveCachedUserLocation(data.userLocation);
            if (typeof opts.onChange === "function") opts.onChange();
        });
        manualRow.appendChild(latIn);
        manualRow.appendChild(lngIn);
        manualRow.appendChild(applyBtn);
        bar.appendChild(manualRow);

        manualToggleBtn.addEventListener("click", () => {
            manualRow.hidden = !manualRow.hidden;
        });

        return bar;
    }

    function gmapsDirectionsUrl(lat, lng) {
        const a = parseCoord(lat);
        const b = parseCoord(lng);
        if (a === null || b === null) return "";
        let url = "https://www.google.com/maps/dir/?api=1&destination=" +
            encodeURIComponent(a.toFixed(6) + "," + b.toFixed(6));
        if (hasUserLocation()) {
            url += "&origin=" + encodeURIComponent(data.userLocation.lat.toFixed(6) + "," + data.userLocation.lng.toFixed(6)) +
                "&travelmode=driving";
        }
        return url;
    }

    function destroyActiveMaps() {
        while (activeMaps.length > 0) {
            const m = activeMaps.pop();
            try {
                if (m && typeof m.remove === "function") m.remove();
            } catch (_e) {
                // Ignore already-detached Leaflet instances
            }
        }
    }

    function appendExternalMapLinks(container, lat, lng, stopProp) {
        const stop = (link) => {
            if (stopProp) link.addEventListener("click", (e) => e.stopPropagation());
            return link;
        };
        const gmaps = gmapsDirectionsUrl(lat, lng);
        if (gmaps) {
            const dirLink = stop(el("a", "btn btn-directions btn-with-icon"));
            const dIc = makeIcon("directions", 15);
            if (dIc) dirLink.appendChild(dIc);
            dirLink.appendChild(el("span", "", "Get Directions"));
            dirLink.href = gmaps;
            dirLink.target = "_blank";
            dirLink.rel = "noopener noreferrer";
            container.appendChild(dirLink);
        }
        const osm = osmUrl(lat, lng);
        if (osm) {
            const osmLink = stop(el("a", "btn btn-with-icon"));
            const mIc = makeIcon("map_pin_line", 15);
            if (mIc) osmLink.appendChild(mIc);
            osmLink.appendChild(el("span", "", "OpenStreetMap"));
            osmLink.href = osm;
            osmLink.target = "_blank";
            osmLink.rel = "noopener noreferrer";
            container.appendChild(osmLink);
        }
    }

    function createPopupNode(item, options) {
        const box = el("div", "map-popup");
        const title = item.business_name || item.full_name || "Location";
        box.appendChild(el("p", "map-popup-title", title));
        const subParts = [];
        if (item.shop_number) subParts.push("Shop " + item.shop_number);
        else if (item.role) subParts.push(roleLabel(item.role));
        const loc = formatLocation(item.state, item.lga, item.market_or_plaza);
        if (loc) subParts.push(loc);
        if (subParts.length > 0) box.appendChild(el("p", "map-popup-meta", subParts.join(" • ")));
        if (item.business_address) box.appendChild(el("p", "map-popup-meta", item.business_address));
        const km = distanceToItemKm(item);
        if (km !== null) {
            box.appendChild(el("p", "map-popup-dist", "↗ " + formatDistance(km) + " from you"));
        }
        box.appendChild(el("p", "map-popup-meta", "GPS: " + formatCoords(item.latitude, item.longitude)));

        const actions = el("div", "map-popup-actions");
        if (options && typeof options.onOpenItem === "function") {
            const openBtn = el("button", "btn btn-brass", options.openLabel || "View Details →");
            openBtn.type = "button";
            openBtn.addEventListener("click", () => options.onOpenItem(item));
            actions.appendChild(openBtn);
        }
        const dirHref = gmapsDirectionsUrl(item.latitude, item.longitude);
        if (dirHref) {
            const dir = el("a", "btn btn-directions btn-with-icon");
            const dIc = makeIcon("directions", 14);
            if (dIc) dir.appendChild(dIc);
            dir.appendChild(el("span", "", "Get Directions"));
            dir.href = dirHref;
            dir.target = "_blank";
            dir.rel = "noopener noreferrer";
            actions.appendChild(dir);
        }
        const phone = extractFirstPhone(item.business_phone, item.contact_numbers);
        const telHref = toTelHref(phone);
        if (telHref) {
            const call = el("a", "btn btn-primary", "Call");
            call.href = telHref;
            actions.appendChild(call);
        }
        box.appendChild(actions);
        return box;
    }

    function mountDirectoryMap(panelContainer, items, options) {
        const opts = options || {};
        clearNode(panelContainer);
        const pinned = (Array.isArray(items) ? items : []).filter(hasValidCoords);

        if (!opts.hideHeader) {
            const header = el("div", "map-header");
            header.appendChild(el("h3", "", opts.title || "Map View (OpenStreetMap)"));
            header.appendChild(el("span", "coord-chip", pinned.length + " pinned location" + (pinned.length === 1 ? "" : "s")));
            panelContainer.appendChild(header);
        }

        if (pinned.length === 0) {
            const fallback = el("div", "map-fallback", opts.emptyText || "None of the listed entries have GPS coordinates saved yet.");
            panelContainer.appendChild(fallback);
            return;
        }

        if (typeof window.L === "undefined") {
            const fallback = el("div", "map-fallback");
            fallback.appendChild(el("p", "meta-line", "Interactive OpenStreetMap tiles could not load offline. Use the coordinate links below:"));
            const linkRow = el("div", "coord-actions");
            linkRow.style.justifyContent = "center";
            linkRow.style.marginTop = "8px";
            pinned.slice(0, 5).forEach((item) => {
                const osm = osmUrl(item.latitude, item.longitude);
                if (!osm) return;
                const link = el("a", "btn", (item.business_name || item.full_name) + " (" + formatCoords(item.latitude, item.longitude) + ")");
                link.href = osm;
                link.target = "_blank";
                link.rel = "noopener noreferrer";
                linkRow.appendChild(link);
            });
            fallback.appendChild(linkRow);
            panelContainer.appendChild(fallback);
            return;
        }

        const canvas = el("div", opts.compact ? "map-canvas compact" : "map-canvas");
        panelContainer.appendChild(canvas);

        const firstLat = parseCoord(pinned[0].latitude);
        const firstLng = parseCoord(pinned[0].longitude);
        const map = window.L.map(canvas, { scrollWheelZoom: false }).setView([firstLat, firstLng], pinned.length === 1 ? 15 : 6);
        activeMaps.push(map);

        window.L.tileLayer("https://tile.openstreetmap.org/{z}/{x}/{y}.png", {
            maxZoom: 19,
            attribution: "&copy; OpenStreetMap contributors"
        }).addTo(map);

        const bounds = [];
        pinned.forEach((item) => {
            const lat = parseCoord(item.latitude);
            const lng = parseCoord(item.longitude);
            bounds.push([lat, lng]);
            const marker = window.L.marker([lat, lng]).addTo(map);
            marker.bindPopup(createPopupNode(item, opts));
        });

        if (hasUserLocation()) {
            const uLat = data.userLocation.lat;
            const uLng = data.userLocation.lng;
            if (typeof window.L.circle === "function" && data.userLocation.accuracy) {
                window.L.circle([uLat, uLng], {
                    radius: Math.min(data.userLocation.accuracy, 2500),
                    color: "#2563eb",
                    weight: 1,
                    fillColor: "#3b82f6",
                    fillOpacity: 0.12
                }).addTo(map);
            }
            if (typeof window.L.circleMarker === "function") {
                const me = window.L.circleMarker([uLat, uLng], {
                    radius: 8,
                    color: "#ffffff",
                    weight: 2.5,
                    fillColor: "#2563eb",
                    fillOpacity: 1
                }).addTo(map);
                me.bindPopup("Your current location");
            }
            const distToFirst = distanceKm(uLat, uLng, firstLat, firstLng);
            if (pinned.length === 1 && distToFirst <= 120) {
                bounds.push([uLat, uLng]);
            } else if (opts.includeUserInBounds && distToFirst <= 200) {
                bounds.push([uLat, uLng]);
            }
        }

        if (bounds.length === 1) {
            map.setView(bounds[0], 15);
        } else {
            map.fitBounds(bounds, { padding: [32, 32], maxZoom: 15 });
        }

        window.setTimeout(() => {
            try { map.invalidateSize(); } catch (_e) { /* ignore */ }
        }, 120);
    }

    function buildSinglePinCard(row, headingText) {
        const panel = el("section", "map-panel");

        function paintPinCard() {
            clearNode(panel);
            const header = el("div", "map-header");
            header.appendChild(el("h3", "", headingText || "Location Pin & Directions (OpenStreetMap)"));
            const headerChips = el("div", "tag-row");
            const distChip = buildDistanceChip(row);
            if (distChip) headerChips.appendChild(distChip);
            if (hasValidCoords(row)) {
                headerChips.appendChild(el("span", "coord-chip", formatCoords(row.latitude, row.longitude)));
            }
            if (headerChips.childNodes.length > 0) header.appendChild(headerChips);
            panel.appendChild(header);

            if (!hasValidCoords(row)) {
                panel.appendChild(el("div", "map-fallback", "No GPS coordinates have been pinned for this listing yet. Use the street address and phone actions above."));
                return;
            }

            const updatedLoc = formatDate(row.location_updated_at);
            if (updatedLoc) {
                panel.appendChild(el("p", "meta-line", "Pin updated: " + updatedLoc));
            }
            if (data.userLocationError) {
                panel.appendChild(el("p", "location-bar-hint warn", data.userLocationError));
            } else if (hasUserLocation()) {
                panel.appendChild(el("p", "meta-line", "Route & distance measured live from your current device position."));
            }

            const mapHolder = el("div");
            panel.appendChild(mapHolder);
            mountDirectoryMap(mapHolder, [row], {
                hideHeader: true,
                compact: true,
                includeUserInBounds: true
            });

            const btnRow = el("div", "coord-actions");
            appendExternalMapLinks(btnRow, row.latitude, row.longitude, false);
            const measureBtn = el("button", "btn btn-location");
            measureBtn.type = "button";
            measureBtn.disabled = data.userLocationStatus === "loading";
            setButtonIconLabel(
                measureBtn,
                "locate",
                data.userLocationStatus === "loading"
                    ? "Locating…"
                    : (hasUserLocation() ? "Refresh Distance" : "Distance From Me"),
                15
            );
            measureBtn.addEventListener("click", () => {
                requestUserLocation(() => {
                    destroyActiveMaps();
                    paintPinCard();
                });
            });
            btnRow.appendChild(measureBtn);
            panel.appendChild(btnRow);
        }

        paintPinCard();
        return panel;
    }

    function parseCsv(raw) {
        return String(raw || "")
            .split(",")
            .map((s) => s.trim())
            .filter(Boolean);
    }

    function norm(s) {
        return String(s || "").trim().toLowerCase();
    }

    function tradeLabel(token) {
        const clean = String(token || "").trim().toUpperCase();
        const match = ref.TRADE_VERTICALS.find((t) => t.key === clean);
        return match ? match.label : String(token || "").trim();
    }

    function initials(text) {
        const words = String(text || "")
            .replace(/[^A-Za-z0-9\s]/g, " ")
            .trim()
            .split(/\s+/)
            .filter(Boolean);
        if (words.length === 0) return "QR";
        if (words.length === 1) return words[0].slice(0, 2).toUpperCase();
        return (words[0][0] + words[1][0]).toUpperCase();
    }

    function roleLabel(role) {
        const upper = String(role || "").toUpperCase();
        if (upper === "SITE_ENGINEER") return "Site Engineer";
        if (upper === "SELLER") return "Seller / Shop";
        return "Artisan";
    }

    function extractFirstPhone(primary, extras) {
        const combined = [primary, extras].filter(Boolean).join(",");
        const parts = combined.split(/[,;/\n]+/).map((p) => p.trim()).filter(Boolean);
        return parts[0] || "";
    }

    function toTelHref(rawPhone) {
        const cleaned = String(rawPhone || "").replace(/[^0-9+]/g, "");
        return cleaned.length >= 7 ? "tel:" + cleaned : "";
    }

    function toWhatsAppHref(rawPhone, prefillText) {
        let digits = String(rawPhone || "").replace(/\D/g, "");
        if (digits.length < 7) return "";
        if (digits.startsWith("0") && digits.length === 11) {
            digits = "234" + digits.slice(1);
        }
        const query = prefillText ? "?text=" + encodeURIComponent(prefillText) : "";
        return "https://wa.me/" + digits + query;
    }

    function toMailHref(rawEmail, subject) {
        const clean = String(rawEmail || "").trim();
        if (!clean || !clean.includes("@")) return "";
        const q = subject ? "?subject=" + encodeURIComponent(subject) : "";
        return "mailto:" + clean + q;
    }

    function appendActionButtons(container, primaryPhone, extraPhones, email, labelPrefix, stopProp, whatsappNumber) {
        const stop = (link) => {
            if (stopProp) link.addEventListener("click", (e) => e.stopPropagation());
            return link;
        };
        const phone = extractFirstPhone(primaryPhone, extraPhones);
        const waPhone = String(whatsappNumber || "").trim() || phone;
        const telHref = toTelHref(phone);
        if (telHref) {
            const callLink = stop(el("a", "btn btn-primary btn-with-icon"));
            const cIc = makeIcon("phone", 15);
            if (cIc) callLink.appendChild(cIc);
            callLink.appendChild(el("span", "", "Call"));
            callLink.href = telHref;
            container.appendChild(callLink);
        }
        const waHref = toWhatsAppHref(waPhone, "Hello, I found " + labelPrefix + " on SiteSabi Directory.");
        if (waHref) {
            const waLink = stop(el("a", "btn btn-whatsapp btn-with-icon"));
            const wIc = makeIcon("whatsapp", 15);
            if (wIc) waLink.appendChild(wIc);
            waLink.appendChild(el("span", "", "WhatsApp"));
            waLink.href = waHref;
            waLink.target = "_blank";
            waLink.rel = "noopener noreferrer";
            container.appendChild(waLink);
        }
        const mailHref = toMailHref(email, "Inquiry via SiteSabi Directory - " + labelPrefix);
        if (mailHref) {
            const mailLink = stop(el("a", "btn btn-with-icon"));
            const eIc = makeIcon("mail", 15);
            if (eIc) mailLink.appendChild(eIc);
            mailLink.appendChild(el("span", "", "Email"));
            mailLink.href = mailHref;
            container.appendChild(mailLink);
        }
    }

    function marketDisplayLabel(marketVal) {
        if (!marketVal || marketVal === MARKET_ALL) return "All Markets & Plazas";
        if (marketVal === MARKET_UNSPECIFIED) return "General / Unspecified Area";
        return marketVal;
    }

    function categoryDisplayLabel(catVal) {
        if (!catVal || catVal === CAT_ALL) return "All Categories";
        return catVal;
    }

    function allNigeriaStates() {
        const list = Object.keys(ref.STATE_LGAS || {});
        const seen = new Set(list.map(norm));
        data.sellers.forEach((s) => {
            const st = String(s.state || "").trim();
            if (st && !seen.has(norm(st))) {
                seen.add(norm(st));
                list.push(st);
            }
        });
        return list;
    }

    function lgasForState(stateName) {
        const base = stateName ? (ref.STATE_LGAS[stateName] || []).slice() : [];
        const seen = new Set(base.map(norm));
        data.providers.forEach((p) => {
            if (norm(p.state) === norm(stateName)) {
                const l = String(p.lga || "").trim();
                if (l && !seen.has(norm(l))) {
                    seen.add(norm(l));
                    base.push(l);
                }
            }
        });
        return base;
    }

    function sellerMatchesMarketScope(seller, stateName, lga, marketVal) {
        if (stateName && norm(seller.state) !== norm(stateName)) return false;
        if (lga && norm(seller.lga) !== norm(lga)) return false;
        if (marketVal === MARKET_UNSPECIFIED) {
            return !String(seller.market_or_plaza || "").trim();
        }
        if (marketVal && marketVal !== MARKET_ALL) {
            return norm(seller.market_or_plaza) === norm(marketVal);
        }
        return true;
    }

    function sellerHasCategory(seller, category) {
        if (!category || category === CAT_ALL) return true;
        const cats = parseCsv(seller.product_categories);
        return cats.some((c) => norm(c) === norm(category));
    }

    function proHasVertical(provider, verticalKey) {
        if (!verticalKey) return true;
        const list = parseCsv(provider.allowed_verticals).map((v) => v.toUpperCase());
        return list.includes(verticalKey.toUpperCase());
    }

    function sellerCategoriesUniverse(scopedSellers) {
        const list = (ref.PRODUCT_CATEGORIES || []).slice();
        const seen = new Set(list.map(norm));
        scopedSellers.forEach((s) => {
            parseCsv(s.product_categories).forEach((cat) => {
                if (cat && !seen.has(norm(cat))) {
                    seen.add(norm(cat));
                    list.push(cat);
                }
            });
        });
        return list;
    }

    function updateConnectionPill() {
        els.connectionPill.classList.remove("live", "warn");
        if (!isConfigured()) {
            els.connectionPill.textContent = "Setup Required";
            els.connectionPill.classList.add("warn");
            els.setupBanner.hidden = false;
            return;
        }
        els.setupBanner.hidden = true;
        if (data.loading) {
            els.connectionPill.textContent = "Syncing…";
        } else if (data.error) {
            els.connectionPill.textContent = "Connection Error";
            els.connectionPill.classList.add("warn");
        } else {
            els.connectionPill.textContent = "Live Directory";
            els.connectionPill.classList.add("live");
        }
    }

    async function loadActiveAdverts(opts) {
        const silent = Boolean(opts && opts.silent);
        if (!isConfigured()) {
            data.adverts = [];
            return;
        }
        const sess = window.QR_PORTAL && typeof window.QR_PORTAL.getSession === "function" ? window.QR_PORTAL.getSession() : null;
        const isReg = Boolean(sess && sess.user && sess.user.id);
        const role = isReg ? String(sess.user.role || "") : "UNREGISTERED";
        try {
            let rows;
            try {
                rows = await callRpc("public_list_active_adverts", {
                    p_placement: null,
                    p_is_registered: isReg,
                    p_viewer_role: role,
                    p_vertical: null,
                    p_state: (sess && sess.user && sess.user.state) || null,
                    p_lga: (sess && sess.user && sess.user.lga) || null,
                    p_place: (sess && sess.user && sess.user.market_or_plaza) || null
                });
            } catch (_legacyErr) {
                rows = await callRpc("public_list_active_adverts", { p_placement: null });
            }
            data.adverts = Array.isArray(rows) ? rows : [];
        } catch (_err) {
            data.adverts = [];
        }
        if (!silent && !bootHydrating && ["home", "service-verticals", "market-categories"].includes(route.view)) {
            render();
        }
    }

    async function loadFlashDeals(opts) {
        const silent = Boolean(opts && opts.silent);
        if (!isConfigured()) {
            data.flashDeals = [];
            return;
        }
        try {
            const rows = await callRpc("public_list_active_flash_deals", {
                p_state: null,
                p_category: null,
                p_seller_user_id: null
            });
            data.flashDeals = Array.isArray(rows) ? rows : [];
        } catch (_err) {
            data.flashDeals = [];
        }
        if (!silent && !bootHydrating && ["home", "market-categories"].includes(route.view)) {
            render();
        }
    }

    function buildFlashDealsStrip() {
        if (!Array.isArray(data.flashDeals) || data.flashDeals.length === 0) return null;
        const wrap = el("section", "detail-panel");
        wrap.appendChild(el("h3", "", "Active Flash Deals (" + data.flashDeals.length + ")"));
        const grid = el("div", "choice-grid dense");
        data.flashDeals.slice(0, 8).forEach((d) => {
            const card = el("article", "dir-card compact-row-card");
            const top = el("div", "dir-card-top");
            const info = el("div", "dir-card-info");
            info.appendChild(el("div", "dir-card-title", d.title || "Flash Deal"));
            info.appendChild(el("div", "dir-card-sub", [d.seller_business_name, d.state, d.category].filter(Boolean).join(" • ")));
            top.appendChild(info);
            top.appendChild(el("div", "price-pill", formatNaira(d.promo_price_ngn) + "/" + (d.unit_label || "unit")));
            card.appendChild(top);
            if (d.description) card.appendChild(el("div", "dir-card-sub", d.description));
            const acts = el("div", "compact-actions");
            appendActionButtons(acts, d.seller_phone, "", "", d.title || "this Flash Deal", true, d.seller_whatsapp);
            card.appendChild(acts);
            grid.appendChild(card);
        });
        wrap.appendChild(grid);
        return wrap;
    }

    async function openToolMarketModal() {
        const modal = els.detailModal;
        if (!modal || !els.modalBody) return;
        if (els.modalTitle) els.modalTitle.textContent = "Tool & Equipment Exchange";
        if (els.modalSubtitle) els.modalSubtitle.textContent = "Browse tools for lease or sale from Artisans & Engineers";
        clearNode(els.modalBody);
        els.modalBody.appendChild(
            isConfigured()
                ? buildSkeletonLoader("tools", 3, "Loading peer tool listings…")
                : el("div", "loading-card", "Connect Supabase to browse peer tool listings.")
        );
        lastDetailModalFocus = document.activeElement;
        modal.hidden = false;
        focusModalClose(els.closeModalBtn);
        if (!isConfigured()) return;
        try {
            const rows = await callRpc("public_browse_tool_listings", {
                p_listing_type: null,
                p_category: null,
                p_state: null,
                p_lga: null,
                p_available_only: true,
                p_search: null
            });
            clearNode(els.modalBody);
            const items = Array.isArray(rows) ? rows : [];
            if (items.length === 0) {
                els.modalBody.appendChild(el("div", "empty-card", "No tools listed right now. Pro Artisans & Engineers can list tools inside their Portal."));
                return;
            }
            const list = el("div", "compact-card-list");
            items.forEach((t) => {
                const card = el("article", "dir-card compact-row-card");
                const top = el("div", "dir-card-top");
                const info = el("div", "dir-card-info");
                info.appendChild(el("div", "dir-card-title", t.tool_name || "Tool"));
                info.appendChild(el("div", "dir-card-sub", [t.owner_business_name || t.owner_full_name, t.location_lga, t.location_state, t.listing_type].filter(Boolean).join(" • ")));
                top.appendChild(info);
                const priceTxt = t.listing_type === "SALE"
                    ? formatNaira(t.sale_price_ngn)
                    : formatNaira(t.lease_rate_ngn) + "/" + String(t.lease_period || "DAY").toLowerCase();
                top.appendChild(el("div", "price-pill", priceTxt));
                card.appendChild(top);
                if (t.description) card.appendChild(el("div", "dir-card-sub", t.description));
                const acts = el("div", "compact-actions");
                appendActionButtons(
                    acts,
                    t.contact_phone || t.owner_phone,
                    "",
                    t.owner_email || "",
                    t.tool_name || "your tool listing",
                    true,
                    t.owner_whatsapp || t.contact_phone || t.owner_phone
                );
                card.appendChild(acts);
                list.appendChild(card);
            });
            els.modalBody.appendChild(list);
        } catch (err) {
            clearNode(els.modalBody);
            const msg = window.SITESABI_SAFE && typeof window.SITESABI_SAFE.friendlyError === "function"
                ? window.SITESABI_SAFE.friendlyError(err, "Could not load tools.")
                : ((err && err.message) || "Could not load tools.");
            els.modalBody.appendChild(el("div", "empty-card", msg));
        }
    }

    async function loadAllProviders(opts) {
        const silent = Boolean(opts && opts.silent);
        if (!isConfigured()) {
            data.loaded = true;
            data.error = "";
            data.providers = [];
            data.pros = [];
            data.sellers = [];
            if (!silent && !bootHydrating) {
                updateConnectionPill();
                render();
            }
            return;
        }
        data.loading = true;
        data.error = "";
        els.errorBanner.hidden = true;
        if (!silent && !bootHydrating) updateConnectionPill();
        try {
            const rows = await callRpc("public_directory_providers", {
                p_role: null,
                p_state: null,
                p_lga: null,
                p_market_or_plaza: null,
                p_category: null,
                p_search: null
            });
            const list = Array.isArray(rows) ? rows : [];
            data.providers = list;
            data.pros = list.filter((r) => r.role !== "SELLER");
            data.sellers = list.filter((r) => r.role === "SELLER");
            data.loaded = true;
        } catch (err) {
            data.error = err && err.message ? err.message : "Unable to load live directory.";
            els.errorBanner.textContent = "Could not load live directory: " + data.error;
            els.errorBanner.hidden = false;
        } finally {
            data.loading = false;
            if (!silent && !bootHydrating) {
                updateConnectionPill();
                render();
            }
        }
    }

    async function loadDirectoryLocations(opts) {
        const silent = Boolean(opts && opts.silent);
        if (!isConfigured()) {
            data.directoryLocations = [];
            return;
        }
        try {
            const rows = await callRpc("public_directory_locations", {
                p_state: null,
                p_lga: null
            });
            data.directoryLocations = Array.isArray(rows) ? rows : [];
            if (!silent && !bootHydrating && route.view === "home") render();
        } catch (_err) {
            // Non-blocking enrichment; fall back gracefully to loaded provider list
        }
    }

    async function loadShopInventory(sellerId, opts) {
        const silent = Boolean(opts && opts.silent);
        if (!sellerId) return;
        data.inventorySellerId = sellerId;
        data.inventoryError = "";
        if (!isConfigured()) {
            data.inventoryProducts = [];
            data.inventoryLoading = false;
            if (!silent && !bootHydrating && route.view === "shop-inventory") render();
            return;
        }
        data.inventoryLoading = true;
        data.inventoryProducts = [];
        if (!silent && !bootHydrating && route.view === "shop-inventory") render();
        try {
            let rows = null;
            const sortBy = String(filters.invSort || "BEST").toUpperCase();
            if (window.SITESABI_TURSO && window.SITESABI_TURSO.isConfigured()) {
                try {
                    rows = await window.SITESABI_TURSO.listMaterials({
                        sellerUserId: sellerId,
                        sortBy: sortBy
                    });
                } catch (_tursoErr) {
                    rows = null;
                }
            }
            if (!rows) {
                try {
                    rows = await callRpc("public_directory_products", {
                        p_state: null,
                        p_lga: null,
                        p_market_or_plaza: null,
                    p_category: null,
                    p_available_only: false,
                    p_negotiable_only: false,
                    p_search: null,
                    p_seller_user_id: sellerId,
                    p_sort_by: sortBy
                });
            } catch (err9) {
                const msg9 = String((err9 && err9.message) || "").toLowerCase();
                if ((err9 && err9.status === 404) || (err9 && err9.code === "PGRST202") || msg9.includes("could not find the function")) {
                    try {
                        // Fallback for 8-param Supabase schema deployments
                        rows = await callRpc("public_directory_products", {
                            p_state: null,
                            p_lga: null,
                            p_market_or_plaza: null,
                            p_category: null,
                            p_available_only: false,
                            p_negotiable_only: false,
                            p_search: null,
                            p_seller_user_id: sellerId
                        });
                    } catch (err8) {
                        const msg8 = String((err8 && err8.message) || "").toLowerCase();
                        if ((err8 && err8.status === 404) || (err8 && err8.code === "PGRST202") || msg8.includes("could not find the function")) {
                            // Fallback for older 7-param Supabase schema deployments
                            const allRows = await callRpc("public_directory_products", {
                                p_state: null,
                                p_lga: null,
                                p_market_or_plaza: null,
                                p_category: null,
                                p_available_only: false,
                                p_negotiable_only: false,
                                p_search: null
                            });
                            rows = Array.isArray(allRows)
                                ? allRows.filter((item) => String(item.seller_user_id) === String(sellerId))
                                : [];
                        } else {
                            throw err8;
                        }
                    }
                } else {
                    throw err9;
                }
            }
            }
            if (data.inventorySellerId === sellerId) {
                data.inventoryProducts = sortMarketProducts(Array.isArray(rows) ? rows : [], sortBy);
            }
        } catch (err) {
            if (data.inventorySellerId === sellerId) {
                data.inventoryError = err && err.message ? err.message : "Could not load shop inventory.";
            }
        } finally {
            if (data.inventorySellerId === sellerId) {
                data.inventoryLoading = false;
                if (!silent && !bootHydrating && route.view === "shop-inventory") render();
            }
        }
    }

    function navigate(nextPatch, options) {
        const opts = options || {};
        const patch = Object.assign({}, nextPatch);
        if (patch.view === "market-states" || patch.view === "market-markets") {
            if (patch.stateName !== undefined) filters.shopState = patch.stateName || "";
            if (patch.lga !== undefined) filters.shopLga = patch.lga || "";
            if (patch.market !== undefined) {
                filters.shopMarket = (patch.market && patch.market !== MARKET_ALL && patch.market !== MARKET_UNSPECIFIED) ? patch.market : "";
            }
            patch.view = "market-categories";
        }
        Object.assign(route, patch);
        if (opts.clearModal !== false) closeModal();
        syncUrl(opts.replace ? "replace" : "push");
        if (route.view === "shop-inventory" && route.sellerId) {
            loadShopInventory(route.sellerId);
        }
        render();
        if (opts.scrollTop !== false) {
            window.scrollTo({ top: 0, behavior: "smooth" });
        }
    }

    function goBack() {
        switch (route.view) {
            case "provider-detail":
                if (route.vertical) {
                    navigate({ view: "service-providers", providerId: "" });
                } else {
                    navigate({ view: "service-verticals", providerId: "" });
                }
                break;
            case "service-providers":
                navigate({ view: "service-verticals", vertical: "", providerId: "" });
                break;
            case "service-verticals":
                navigate({ view: "home", vertical: "", providerId: "" });
                break;
            case "shop-inventory":
                navigate({ view: "market-shops", sellerId: "" });
                break;
            case "market-shops":
                navigate({ view: "market-categories", sellerId: "" });
                break;
            case "market-categories":
                navigate({ view: "home", category: CAT_ALL, sellerId: "" });
                break;
            case "about":
            case "plans":
            case "adverts":
            case "login":
            case "portal":
            default:
                navigate({ view: "home", stateName: "", lga: "", market: MARKET_ALL, category: CAT_ALL, sellerId: "" });
                break;
        }
    }

    function syncUrl(mode) {
        const params = new URLSearchParams();
        if (route.view !== "home") params.set("view", route.view);
        if (route.vertical) params.set("vertical", route.vertical);
        if (route.providerId) params.set("provider", route.providerId);
        const effState = route.view === "market-shops" ? filters.shopState : route.stateName;
        const effLga = route.view === "market-shops" ? filters.shopLga : route.lga;
        const effMarket = route.view === "market-shops" ? (filters.shopMarket || "") : (route.market && route.market !== MARKET_ALL ? route.market : "");
        if (effState) params.set("state", effState);
        if (effLga) params.set("lga", effLga);
        if (effMarket) params.set("market", effMarket);
        if (route.category && route.category !== CAT_ALL) params.set("cat", route.category);
        if (route.sellerId) params.set("seller", route.sellerId);
        const qs = params.toString();
        const url = qs ? window.location.pathname + "?" + qs : window.location.pathname;
        if (mode === "replace") {
            window.history.replaceState(null, "", url);
        } else {
            window.history.pushState(null, "", url);
        }
    }

    function readUrlState() {
        const params = new URLSearchParams(window.location.search);
        const validViews = new Set([
            "home", "service-verticals", "service-providers", "provider-detail",
            "market-states", "market-markets", "market-categories", "market-shops", "shop-inventory",
            "about", "plans", "adverts",
            "login", "portal"
        ]);
        const v = params.get("view") || "home";
        route.view = validViews.has(v) ? v : "home";
        route.vertical = params.get("vertical") || "";
        route.providerId = params.get("provider") || "";
        route.stateName = params.get("state") || "";
        route.lga = params.get("lga") || "";
        route.market = params.get("market") || MARKET_ALL;
        route.category = params.get("cat") || CAT_ALL;
        route.sellerId = params.get("seller") || "";

        // Seed Materials Place location filters from URL params so legacy links keep working
        if (route.stateName) filters.shopState = route.stateName;
        if (route.lga) filters.shopLga = route.lga;
        if (route.market && route.market !== MARKET_ALL && route.market !== MARKET_UNSPECIFIED) {
            filters.shopMarket = route.market;
        }

        // Redirect removed state/market card steps directly to the Service-Place-style flow
        if (route.view === "market-states" || route.view === "market-markets") {
            route.view = (route.category && route.category !== CAT_ALL) ? "market-shops" : "market-categories";
        }

        // Keep legacy URL params working seamlessly
        if (route.view === "home") {
            const legacyTab = params.get("tab");
            if (legacyTab === "providers") route.view = "service-verticals";
            if (legacyTab === "sellers" || legacyTab === "products") {
                route.view = "market-categories";
            }
        }
    }

    function renderNavChrome() {
        if (route.view === "home") {
            els.navBar.hidden = true;
            return;
        }
        els.navBar.hidden = false;
        clearNode(els.breadcrumbList);

        const crumbs = [{ label: "Home", action: () => navigate({ view: "home" }) }];
        let stepLabel = "";

        if (route.view === "service-verticals") {
            stepLabel = "Service Space • Step 1 of 3";
            crumbs.push({ label: "Service Space" });
        } else if (route.view === "service-providers") {
            stepLabel = "Service Space • Step 2 of 3";
            crumbs.push({ label: "Service Space", action: () => navigate({ view: "service-verticals", vertical: "" }) });
            crumbs.push({ label: route.vertical ? tradeLabel(route.vertical) : "All Verticals" });
        } else if (route.view === "provider-detail") {
            stepLabel = "Service Space • Step 3 of 3";
            const pro = data.pros.find((p) => String(p.id) === String(route.providerId));
            crumbs.push({ label: "Service Space", action: () => navigate({ view: "service-verticals", vertical: "", providerId: "" }) });
            if (route.vertical) {
                crumbs.push({ label: tradeLabel(route.vertical), action: () => navigate({ view: "service-providers", providerId: "" }) });
            }
            crumbs.push({ label: pro ? (pro.business_name || pro.full_name) : "Provider Details" });
        } else if (route.view === "market-categories") {
            stepLabel = "Materials Market • Step 1 of 3";
            crumbs.push({ label: "Materials Market" });
        } else if (route.view === "market-shops") {
            stepLabel = "Materials Market • Step 2 of 3";
            crumbs.push({ label: "Materials Market", action: () => navigate({ view: "market-categories", category: CAT_ALL, sellerId: "" }) });
            crumbs.push({ label: categoryDisplayLabel(route.category) });
        } else if (route.view === "shop-inventory") {
            stepLabel = "Materials Market • Step 3 of 3";
            const seller = data.sellers.find((s) => String(s.id) === String(route.sellerId));
            crumbs.push({ label: "Materials Market", action: () => navigate({ view: "market-categories", category: CAT_ALL, sellerId: "" }) });
            crumbs.push({ label: categoryDisplayLabel(route.category), action: () => navigate({ view: "market-shops", sellerId: "" }) });
            crumbs.push({ label: seller ? (seller.business_name || seller.full_name) : "Shop Inventory" });
        } else if (route.view === "about") {
            stepLabel = "About SiteSabi";
            crumbs.push({ label: "About Us" });
        } else if (route.view === "plans") {
            stepLabel = "Plans & Pricing";
            crumbs.push({ label: "Plans & Pricing" });
        } else if (route.view === "adverts") {
            stepLabel = "Advertise With Us";
            crumbs.push({ label: "Adverts & Targeting" });
        } else if (route.view === "login") {
            stepLabel = "Account Sign In";
            crumbs.push({ label: "Sign In" });
        } else if (route.view === "portal") {
            const s = window.QR_PORTAL && window.QR_PORTAL.getSession();
            stepLabel = s ? window.QR_PORTAL.roleLabel(s.user.role) + " Portal" : "Account Sign In";
            crumbs.push({ label: s ? window.QR_PORTAL.roleShortLabel(s.user.role) + " Portal" : "Sign In" });
        }

        els.stepBadge.textContent = stepLabel;
        crumbs.forEach((c, idx) => {
            const li = el("li");
            if (idx === crumbs.length - 1 || !c.action) {
                li.appendChild(el("span", "crumb-current", c.label));
            } else {
                const btn = el("button", "crumb-btn", c.label);
                btn.type = "button";
                btn.addEventListener("click", c.action);
                li.appendChild(btn);
            }
            els.breadcrumbList.appendChild(li);
        });
    }

    function viewHeader(title, subtitle) {
        const wrap = el("div", "view-header");
        wrap.appendChild(el("h1", "view-title", title));
        if (subtitle) wrap.appendChild(el("p", "view-subtitle", subtitle));
        return wrap;
    }

    // ------------------------------------------------------------------
    // VIEW: HOME (Compact 3-Card Market Place Hub — Fits 1 Mobile Screen)
    // ------------------------------------------------------------------
    function getAdminNumbers() {
        const wa = String((data.adminContact && data.adminContact.whatsapp) || cfg.ADMIN_WHATSAPP || "").trim();
        const phone = String((data.adminContact && data.adminContact.phone) || cfg.ADMIN_PHONE || "").trim();
        return {
            whatsapp: wa || phone,
            phone: phone || wa,
            rawWhatsapp: wa,
            rawPhone: phone
        };
    }

    function updateFooterAdminContact() {
        if (!els.footerAdminActions) return;
        clearNode(els.footerAdminActions);
        const nums = getAdminNumbers();
        const waHref = toWhatsAppHref(nums.whatsapp, "Hello SiteSabi Admin, I would like to open an account (Seller / Artisan / Engineer).");
        const telHref = toTelHref(nums.phone);
        if (!waHref && !telHref) {
            els.footerAdminActions.hidden = true;
            return;
        }
        els.footerAdminActions.hidden = false;
        els.footerAdminActions.appendChild(el("span", "footer-admin-label", "Need an account? Contact Admin:"));
        if (waHref) {
            const waLink = el("a", "btn btn-sm btn-whatsapp btn-with-icon");
            const wIc = makeIcon("whatsapp", 14);
            if (wIc) waLink.appendChild(wIc);
            waLink.appendChild(el("span", "", "WhatsApp " + nums.whatsapp));
            waLink.href = waHref;
            waLink.target = "_blank";
            waLink.rel = "noopener noreferrer";
            els.footerAdminActions.appendChild(waLink);
        }
        if (telHref) {
            const callLink = el("a", "btn btn-sm btn-primary btn-with-icon");
            const cIc = makeIcon("phone", 14);
            if (cIc) callLink.appendChild(cIc);
            callLink.appendChild(el("span", "", "Call " + nums.phone));
            callLink.href = telHref;
            els.footerAdminActions.appendChild(callLink);
        }
    }

    function buildContactAdminCard(options) {
        const opts = options || {};
        const nums = getAdminNumbers();
        const waHref = toWhatsAppHref(nums.whatsapp, opts.message || "Hello SiteSabi Admin, I would like to open an account (Seller / Artisan / Engineer).");
        const telHref = toTelHref(nums.phone);

        const card = el("section", "admin-contact-card");
        const lead = el("div", "admin-contact-lead");
        const iconWrap = el("div", "admin-contact-icon");
        iconWrap.appendChild(makeIcon("shield", 22) || document.createTextNode("SS"));
        lead.appendChild(iconWrap);

        const textWrap = el("div", "admin-contact-text");
        textWrap.appendChild(el("h3", "", opts.title || "Want to open an account?"));
        let desc = "Sellers, Artisans & Engineers can contact Admin to register, activate, or list on SiteSabi.";
        const numParts = [];
        if (nums.rawWhatsapp) numParts.push("WhatsApp: " + nums.rawWhatsapp);
        if (nums.rawPhone && nums.rawPhone !== nums.rawWhatsapp) numParts.push("Call: " + nums.rawPhone);
        if (numParts.length > 0) desc = numParts.join(" • ") + " — " + desc;
        textWrap.appendChild(el("p", "", desc));
        lead.appendChild(textWrap);
        card.appendChild(lead);

        const actions = el("div", "admin-contact-actions");
        if (waHref) {
            const waBtn = el("a", "btn btn-whatsapp btn-with-icon");
            const wIc = makeIcon("whatsapp", 16);
            if (wIc) waBtn.appendChild(wIc);
            waBtn.appendChild(el("span", "", "WhatsApp Admin"));
            waBtn.href = waHref;
            waBtn.target = "_blank";
            waBtn.rel = "noopener noreferrer";
            actions.appendChild(waBtn);
        }
        if (telHref) {
            const callBtn = el("a", "btn btn-primary btn-with-icon");
            const cIc = makeIcon("phone", 16);
            if (cIc) callBtn.appendChild(cIc);
            callBtn.appendChild(el("span", "", "Call Admin"));
            callBtn.href = telHref;
            actions.appendChild(callBtn);
        }
        if (!waHref && !telHref) {
            const hint = el("span", "admin-contact-pending", data.adminContact.loaded
                ? "Admin contact number will appear here once set in Admin Settings."
                : (isConfigured() ? "Loading Admin contact number…" : "Connect Supabase to load Admin WhatsApp & phone."));
            actions.appendChild(hint);
        }
        card.appendChild(actions);
        return card;
    }

    async function loadAdminContact(opts) {
        const silent = Boolean(opts && opts.silent);
        if (!isConfigured()) {
            data.adminContact.loaded = true;
            if (!silent && !bootHydrating) updateFooterAdminContact();
            return;
        }
        try {
            const rows = await callRpc("get_subscription_payment_settings", {});
            const s = Array.isArray(rows) ? rows[0] || null : null;
            if (s) {
                data.adminContact = {
                    phone: String(s.owner_contact_phone || cfg.ADMIN_PHONE || "").trim(),
                    whatsapp: String(s.owner_whatsapp_number || cfg.ADMIN_WHATSAPP || "").trim(),
                    loaded: true
                };
            } else {
                data.adminContact.loaded = true;
            }
        } catch (_err) {
            data.adminContact.loaded = true;
        }
        if (!silent && !bootHydrating) {
            updateFooterAdminContact();
            if (route.view === "home") render();
        }
    }

    let heroCarouselTimer = null;

    function buildHeroCarousel() {
        const slides = [
            {
                img: "./assets/hero-service-space.jpg",
                alt: "Site engineer and artisan reviewing digital blueprints on site",
                badge: "SERVICE SPACE",
                tone: "tone-emerald",
                title: "Hire verified pros near you",
                desc: "Find Artisans & Site Engineers by trade vertical dropdown or nearest GPS coordinates.",
                meta: "GPS Nearest • 25 Trades • Verified Reviews",
                cta: "Open Service Space",
                onOpen: () => navigate({ view: "service-verticals", vertical: "", providerId: "" })
            },
            {
                img: "./assets/hero-materials-market.jpg",
                alt: "Organized modern building materials showroom and warehouse",
                badge: "MATERIALS MARKET",
                tone: "tone-brass",
                title: "Compare live shop prices",
                desc: "Filter building material shops by State, LGA, plaza or nearest GPS coordinate.",
                meta: "Live Naira Prices • Bulk & Retail Shops",
                cta: "Open Materials Market",
                onOpen: () => navigate({ view: "market-categories", category: CAT_ALL, sellerId: "" })
            },
            {
                img: "./assets/hero-site-tools.jpg",
                alt: "Precision architectural and engineering tools arranged for site work",
                badge: "PEER-TO-PEER TOOL LEASING",
                tone: "tone-teal",
                title: "Lease or buy site tools nearby",
                desc: "Rent drills, generators, scaffolds & survey gear directly from fellow artisans & engineers.",
                meta: "Artisans & Engineers • Lease or Sale",
                cta: "Browse Tool Leasing",
                onOpen: () => openToolMarketModal()
            },
            {
                img: "./assets/hero-materials-market.jpg",
                alt: "Building material depot promoted with targeted local reach",
                badge: "TARGETED ADVERTS",
                tone: "tone-amber",
                title: "Reach buyers where you sell",
                desc: "Promote your business by State, LGA, Market/Plaza, vertical & audience tier.",
                meta: "State • LGA • Plaza • Vertical",
                cta: "Explore Ad Packages",
                onOpen: () => navigate({ view: "adverts" })
            },
            {
                img: "./assets/hero-service-space.jpg",
                alt: "Construction team planning budgets with digital BOQ tools",
                badge: "PLANS & 30-DAY FREE TRIAL",
                tone: "tone-emerald",
                title: "Quote faster. Build smarter.",
                desc: "Unlock all Pro quoting, DP edit & unblurred portfolio slots free for 30 days, then Forever Free.",
                meta: "From ₦0 • 3-Mode BOQ Quotes",
                cta: "View Plans & Pricing",
                onOpen: () => navigate({ view: "plans" })
            },
            {
                img: "./assets/hero-site-tools.jpg",
                alt: "SiteSabi mission and architectural platform highlights",
                badge: "ABOUT SITESABI",
                tone: "tone-slate",
                title: "Built for Nigeria's builders",
                desc: "Meet founder mhyusuf, discover our vision, core values & partnership opportunity.",
                meta: "36 States + FCT Ready • Direct Commerce",
                cta: "Read About SiteSabi",
                onOpen: () => navigate({ view: "about" })
            }
        ];

        const wrap = el("section", "hero-carousel " + slides[0].tone);
        wrap.setAttribute("role", "button");
        wrap.tabIndex = 0;
        wrap.setAttribute("aria-label", slides[0].badge + " — " + slides[0].cta);
        const stage = el("div", "hero-slides");

        const slideNodes = slides.map((s, idx) => {
            const node = el("div", "hero-slide " + s.tone + (idx === 0 ? " active" : ""));
            const img = document.createElement("img");
            img.src = s.img;
            img.alt = s.alt;
            img.loading = idx === 0 ? "eager" : "lazy";
            node.appendChild(img);
            node.appendChild(el("div", "hero-scrim"));
            stage.appendChild(node);
            return node;
        });
        wrap.appendChild(stage);

        const topBar = el("div", "hero-top-bar");
        const badgeEl = el("span", "hero-badge-pill", slides[0].badge);
        const counterEl = el("span", "hero-counter-pill", "01 / " + String(slides.length).padStart(2, "0"));
        topBar.appendChild(badgeEl);
        topBar.appendChild(counterEl);
        wrap.appendChild(topBar);

        const overlay = el("div", "hero-glass-overlay");
        const titleEl = el("h1", "", slides[0].title);
        const descEl = el("p", "", slides[0].desc);
        overlay.appendChild(titleEl);
        overlay.appendChild(descEl);

        const ctaRow = el("div", "hero-cta-row");
        const ctaBtn = el("button", "hero-cta-btn");
        ctaBtn.type = "button";
        const ctaText = el("span", "", slides[0].cta);
        ctaBtn.appendChild(ctaText);
        ctaBtn.appendChild(makeIcon("arrow_right", 15) || document.createTextNode("→"));
        ctaRow.appendChild(ctaBtn);
        overlay.appendChild(ctaRow);

        const controls = el("div", "hero-controls-row");
        const metaEl = el("span", "hero-meta-tag", slides[0].meta);
        controls.appendChild(metaEl);

        const navGroup = el("div", "hero-nav-group");
        const prevBtn = el("button", "hero-arrow-btn", "‹");
        prevBtn.type = "button";
        prevBtn.setAttribute("aria-label", "Previous highlight");
        const dotsWrap = el("div", "hero-dots");
        const dotBtns = slides.map((s, idx) => {
            const dot = el("button", "hero-dot" + (idx === 0 ? " active" : ""));
            dot.type = "button";
            dot.setAttribute("aria-label", "Show slide " + (idx + 1) + ": " + s.badge);
            dotsWrap.appendChild(dot);
            return dot;
        });
        const nextBtn = el("button", "hero-arrow-btn", "›");
        nextBtn.type = "button";
        nextBtn.setAttribute("aria-label", "Next highlight");
        navGroup.appendChild(prevBtn);
        navGroup.appendChild(dotsWrap);
        navGroup.appendChild(nextBtn);
        controls.appendChild(navGroup);
        overlay.appendChild(controls);
        wrap.appendChild(overlay);

        let current = 0;
        function showSlide(nextIdx) {
            current = (nextIdx + slides.length) % slides.length;
            const active = slides[current];
            wrap.className = "hero-carousel " + active.tone;
            wrap.setAttribute("aria-label", active.badge + " — " + active.cta);
            slideNodes.forEach((n, i) => n.classList.toggle("active", i === current));
            dotBtns.forEach((d, i) => d.classList.toggle("active", i === current));
            badgeEl.textContent = active.badge;
            counterEl.textContent = String(current + 1).padStart(2, "0") + " / " + String(slides.length).padStart(2, "0");
            titleEl.textContent = active.title;
            descEl.textContent = active.desc;
            metaEl.textContent = active.meta;
            ctaText.textContent = active.cta;
        }

        function openActiveSlide() {
            const active = slides[current];
            if (active && typeof active.onOpen === "function") active.onOpen();
        }

        wrap.addEventListener("click", (e) => {
            if (e.target && e.target.closest && e.target.closest(".hero-nav-group, .hero-cta-btn")) return;
            openActiveSlide();
        });
        wrap.addEventListener("keydown", (e) => {
            if (e.target !== wrap) return;
            if (e.key === "Enter" || e.key === " ") {
                e.preventDefault();
                openActiveSlide();
            } else if (e.key === "ArrowLeft") {
                e.preventDefault();
                showSlide(current - 1);
            } else if (e.key === "ArrowRight") {
                e.preventDefault();
                showSlide(current + 1);
            }
        });
        ctaBtn.addEventListener("click", (e) => {
            e.stopPropagation();
            openActiveSlide();
        });
        prevBtn.addEventListener("click", (e) => {
            e.stopPropagation();
            showSlide(current - 1);
        });
        nextBtn.addEventListener("click", (e) => {
            e.stopPropagation();
            showSlide(current + 1);
        });
        dotBtns.forEach((d, i) => d.addEventListener("click", (e) => {
            e.stopPropagation();
            showSlide(i);
        }));

        if (heroCarouselTimer) clearInterval(heroCarouselTimer);
        let paused = false;
        wrap.addEventListener("mouseenter", () => { paused = true; });
        wrap.addEventListener("mouseleave", () => { paused = false; });
        wrap.addEventListener("focusin", () => { paused = true; });
        wrap.addEventListener("focusout", () => { paused = false; });
        const reduceMotion = window.matchMedia && window.matchMedia("(prefers-reduced-motion: reduce)").matches;
        if (!reduceMotion) {
            heroCarouselTimer = setInterval(() => {
                if (!document.body.contains(wrap)) {
                    clearInterval(heroCarouselTimer);
                    heroCarouselTimer = null;
                    return;
                }
                if (!paused) showSlide(current + 1);
            }, 4800);
        }

        return wrap;
    }

    function renderHome() {
        els.viewRoot.appendChild(buildHeroCarousel());
        const homeAds = buildAdvertStrip("HOME_HERO");
        if (homeAds) els.viewRoot.appendChild(homeAds);

        const activeVerticalCount = ref.TRADE_VERTICALS.filter((t) =>
            data.pros.some((p) => proHasVertical(p, t.key))
        ).length;
        const activeStateSet = new Set([
            ...data.sellers.map((s) => norm(s.state)),
            ...data.directoryLocations.map((loc) => norm(loc.state))
        ].filter(Boolean));
        const activePlazaCount = new Set(
            data.directoryLocations.map((loc) => norm(loc.market_or_plaza)).filter(Boolean)
        ).size;
        const totalListedProducts = data.sellers.reduce((acc, s) => acc + (Number(s.product_count) || 0), 0);
        const session = window.QR_PORTAL && typeof window.QR_PORTAL.getSession === "function"
            ? window.QR_PORTAL.getSession()
            : null;
        const isSeller = Boolean(session && session.user && session.user.role === "SELLER");

        // Zone 1: Asymmetric Architectural Workbench Launchpad
        const launchpadHeader = el("div", "wb-zone-head");
        const lTitleWrap = el("div", "wb-zone-copy");
        lTitleWrap.appendChild(el("span", "wb-zone-kicker", "SITE COMMAND LAUNCHPAD"));
        lTitleWrap.appendChild(el("h2", "wb-zone-title", "Start From Your Workday"));
        launchpadHeader.appendChild(lTitleWrap);
        const lActions = el("div", "wb-zone-actions");
        const cmdBtn = el("button", "wb-cmd-trigger");
        cmdBtn.type = "button";
        cmdBtn.setAttribute("aria-label", "Open quick jump command palette");
        cmdBtn.appendChild(makeIcon("search", 16) || document.createTextNode("⌕"));
        cmdBtn.appendChild(el("span", "wb-cmd-trigger-text", "Search trades, shops, tools…"));
        cmdBtn.appendChild(el("kbd", "wb-cmd-kbd", "⌘K"));
        cmdBtn.addEventListener("click", () => openCommandPalette());
        lActions.appendChild(cmdBtn);
        lActions.appendChild(
            el(
                "span",
                "wb-zone-stat",
                isConfigured()
                    ? activeStateSet.size + " states live" + (activePlazaCount > 0 ? " • " + activePlazaCount + " plazas" : "")
                    : "36 states + FCT ready"
            )
        );
        launchpadHeader.appendChild(lActions);
        els.viewRoot.appendChild(launchpadHeader);

        const launchpad = el("section", "site-launchpad");
        launchpad.setAttribute("aria-label", "Primary SiteSabi Workspaces");

        // Flagship Wide Card: Service Space (Blueprint Drafting Grid)
        const serviceCard = el("article", "workbench-card wb-service stagger-in");
        serviceCard.style.setProperty("--i", "1");
        const sTop = el("div", "wb-card-top");
        const sBadge = el("div", "wb-icon-box");
        sBadge.appendChild(makeIllus("service_hero", 48) || document.createTextNode("SS"));
        sTop.appendChild(sBadge);
        sTop.appendChild(el("span", "wb-live-pill", isConfigured() ? data.pros.length + " pros • " + activeVerticalCount + " trades" : ref.TRADE_VERTICALS.length + " trade verticals"));
        serviceCard.appendChild(sTop);

        const sCopy = el("div", "wb-card-copy");
        sCopy.appendChild(el("span", "wb-eyebrow", "FIELD CREWS & ENGINEERS"));
        sCopy.appendChild(el("h2", "", "Service Space"));
        sCopy.appendChild(el("p", "", "Hire vetted artisans & site engineers by trade vertical, nearest GPS pin, portfolio photos & direct WhatsApp."));
        serviceCard.appendChild(sCopy);

        const sQuickRow = el("div", "wb-quick-chips");
        [
            ["ELECTRICAL", "Electrical"],
            ["PLUMBING", "Plumbing"],
            ["POP", "P.O.P."],
            ["SOLAR", "Solar"]
        ].forEach(([key, label]) => {
            const chip = el("button", "wb-chip wb-chip-dark", label);
            chip.type = "button";
            chip.addEventListener("click", (ev) => {
                ev.stopPropagation();
                navigate({ view: "service-providers", vertical: key, providerId: "" });
            });
            sQuickRow.appendChild(chip);
        });
        serviceCard.appendChild(sQuickRow);

        const sFoot = el("div", "wb-card-foot");
        sFoot.appendChild(el("span", "wb-foot-hint", "Filter by State, LGA & Star Rating"));
        const sCta = el("span", "wb-cta-pill");
        sCta.appendChild(document.createTextNode("Open Directory "));
        sCta.appendChild(makeIcon("arrow_right", 15) || document.createTextNode("→"));
        sFoot.appendChild(sCta);
        serviceCard.appendChild(sFoot);
        makeInteractive(serviceCard, () => navigate({ view: "service-verticals", vertical: "", providerId: "" }), "Open Service Space");
        launchpad.appendChild(serviceCard);

        // Stacked Right Rail: Materials Yard + Account Keycard
        const rail = el("div", "wb-rail");

        const marketCard = el("article", "workbench-card wb-market stagger-in");
        marketCard.style.setProperty("--i", "2");
        const mTop = el("div", "wb-card-top");
        const mBadge = el("div", "wb-icon-box wb-icon-warm");
        mBadge.appendChild(makeIllus("materials_hero", 42) || document.createTextNode("MM"));
        mTop.appendChild(mBadge);
        mTop.appendChild(el("span", "wb-live-pill wb-pill-brass", isConfigured() ? data.sellers.length + " shops • " + totalListedProducts + " items" : ref.PRODUCT_CATEGORIES.length + " categories"));
        marketCard.appendChild(mTop);
        marketCard.appendChild(el("span", "wb-eyebrow wb-eyebrow-warm", "BUILDING DEPOTS & PRICING"));
        marketCard.appendChild(el("h2", "", "Materials Market"));
        marketCard.appendChild(el("p", "", "Compare live Naira prices across plazas, flash deals & wholesale yards before moving a truck."));

        const mQuickRow = el("div", "wb-quick-chips");
        [
            ["General Building Materials", "Cement & Base"],
            ["Iron Bending", "Iron Rods"],
            ["Tiling", "Tiles"],
            ["Electrical", "Cables"]
        ].forEach(([cat, label]) => {
            const chip = el("button", "wb-chip wb-chip-light", label);
            chip.type = "button";
            chip.addEventListener("click", (ev) => {
                ev.stopPropagation();
                navigate({ view: "market-shops", category: cat, sellerId: "" });
            });
            mQuickRow.appendChild(chip);
        });
        marketCard.appendChild(mQuickRow);

        const mFoot = el("div", "wb-card-foot");
        mFoot.appendChild(el("span", "wb-foot-hint wb-hint-warm", "Nearest GPS & Price Sorting"));
        const mCta = el("span", "wb-cta-link");
        mCta.appendChild(document.createTextNode("Browse Yards "));
        mCta.appendChild(makeIcon("arrow_right", 14) || document.createTextNode("→"));
        mFoot.appendChild(mCta);
        marketCard.appendChild(mFoot);
        makeInteractive(marketCard, () => navigate({ view: "market-categories", category: CAT_ALL, sellerId: "" }), "Open Materials Market");
        rail.appendChild(marketCard);

        const accountCard = el("article", "workbench-card wb-account stagger-in");
        accountCard.style.setProperty("--i", "3");
        const aRow = el("div", "wb-account-row");
        const aIcon = el("div", "wb-icon-box wb-icon-obsidian");
        aIcon.appendChild(makeIllus(session ? "account_active_hero" : "account_hero", 36) || document.createTextNode(session ? "✓" : "IN"));
        aRow.appendChild(aIcon);
        const aCopy = el("div", "wb-account-copy");
        aCopy.appendChild(el("span", "wb-eyebrow wb-eyebrow-obsidian", session ? "ACTIVE WORKSPACE" : "ADMIN • SELLER • PRO"));
        aCopy.appendChild(el("h3", "", session ? window.QR_PORTAL.roleLabel(session.user.role) + " Portal" : "Member Sign In"));
        aCopy.appendChild(el("p", "", session
            ? (isSeller ? "Price Lists, Discounts, Stock & DP" : (session.user.business_name || session.user.full_name || session.user.email))
            : "Update stock, build price lists with discounts & manage your profile."));
        aRow.appendChild(aCopy);
        const aArrow = el("span", "wb-account-arrow");
        aArrow.appendChild(makeIcon("arrow_right", 16) || document.createTextNode("→"));
        aRow.appendChild(aArrow);
        accountCard.appendChild(aRow);
        makeInteractive(accountCard, () => navigate({ view: session ? "portal" : "login" }), session ? "Open Account Dashboard" : "Open Sign In Page");
        rail.appendChild(accountCard);

        launchpad.appendChild(rail);
        els.viewRoot.appendChild(launchpad);

        // Zone 2: Paired Access Pass + Peer-to-Peer Tool Leasing Exchange Strip
        const accessStrip = el("section", "site-access-strip");
        accessStrip.setAttribute("aria-label", "Reviewer Pass and Tool Leasing Exchange");
        accessStrip.appendChild(buildIdentityPassCard(session));
        accessStrip.appendChild(buildToolsTicketCard());
        els.viewRoot.appendChild(accessStrip);

        // Zone 3: Growth & Platform Ledger Deck
        els.viewRoot.appendChild(buildGrowthHubCarousel());

        const homeDeals = buildFlashDealsStrip();
        if (homeDeals) els.viewRoot.appendChild(homeDeals);

        // Zone 4: Domain-specific workday & platform showcase
        els.viewRoot.appendChild(buildWebsiteShowcaseSections(session));

        if (!session) {
            els.viewRoot.appendChild(buildContactAdminCard());
        }
    }

    function buildToolsTicketCard() {
        const card = el("article", "tool-ticket-card stagger-in");
        card.style.setProperty("--i", "3");
        const iconBox = el("div", "tool-ticket-icon");
        iconBox.appendChild(makeIcon("box", 20) || document.createTextNode("TL"));
        card.appendChild(iconBox);

        const body = el("div", "tool-ticket-body");
        const kickerRow = el("div", "identity-pass-kicker-row");
        kickerRow.appendChild(el("span", "tool-ticket-kicker", "TOOLS FOR LEASE & SALE"));
        kickerRow.appendChild(el("span", "tool-ticket-pill", "Peer-to-Peer"));
        body.appendChild(kickerRow);
        body.appendChild(el("strong", "tool-ticket-name", "Rent or Buy Site Gear Nearby"));
        body.appendChild(el("p", "tool-ticket-sub", "Drills, generators, scaffolds & survey gear posted directly by fellow artisans and engineers."));
        card.appendChild(body);

        const btn = el("button", "btn btn-sm tool-ticket-btn", "Browse Tools");
        btn.type = "button";
        btn.addEventListener("click", (ev) => {
            ev.stopPropagation();
            openToolMarketModal();
        });
        card.appendChild(btn);
        makeInteractive(card, () => openToolMarketModal(), "Browse Tools for Lease");
        return card;
    }

    function buildIdentityPassCard(session) {
        const card = el("div", "identity-pass-card stagger-in" + (session ? " is-member" : (data.raterName ? " is-named" : "")));
        card.style.setProperty("--i", "2");

        const displayName = session
            ? (session.user.full_name || session.user.business_name || "SiteSabi Member")
            : (data.raterName || "");
        const initials = displayName
            ? displayName.split(/\s+/).map((w) => w[0] || "").join("").slice(0, 2).toUpperCase()
            : "";

        const avatar = el("div", "identity-pass-avatar");
        if (initials) {
            avatar.textContent = initials;
        } else {
            avatar.appendChild(makeIcon("user", 20) || document.createTextNode("ID"));
        }
        card.appendChild(avatar);

        const body = el("div", "identity-pass-body");
        const kickerRow = el("div", "identity-pass-kicker-row");
        kickerRow.appendChild(el("span", "identity-pass-kicker", session ? "VERIFIED MEMBER PASS" : "GUEST REVIEWER PASS"));
        kickerRow.appendChild(el("span", "identity-pass-pill", session ? window.QR_PORTAL.roleLabel(session.user.role) : (data.raterName ? "Ready to Rate" : "No Sign-Up Needed")));
        body.appendChild(kickerRow);

        body.appendChild(el("strong", "identity-pass-name", session
            ? displayName
            : (data.raterName ? data.raterName : "Set your display name to rate")));
        body.appendChild(el("p", "identity-pass-sub", session
            ? (session.user.business_name ? session.user.business_name + " • " : "") + "Manage your listings, quotes & public profile."
            : (data.raterName
                ? "Your name appears on fair 1-per-device reviews for artisans & shops."
                : "Rate artisans, engineers & material shops fairly — one review per device.")));
        card.appendChild(body);

        const actionBtn = el("button", "btn btn-sm " + (session ? "btn-primary" : (data.raterName ? "btn-outline" : "btn-brass")) + " identity-pass-btn",
            session ? "Open Portal" : (data.raterName ? "Edit Name" : "Set Name"));
        actionBtn.type = "button";
        actionBtn.addEventListener("click", () => {
            if (session) navigate({ view: "portal" });
            else openRatingProfileModal();
        });
        card.appendChild(actionBtn);
        return card;
    }

    function buildGrowthHubCarousel() {
        const section = el("section", "growth-hub-section growth-hub-ledger");
        section.setAttribute("aria-label", "Plans, Advertising, and About SiteSabi");

        const head = el("div", "growth-hub-head");
        const heading = el("div", "growth-hub-heading");
        heading.appendChild(el("span", "growth-hub-kicker", "Grow & Partner"));
        heading.appendChild(el("h2", "growth-hub-title", "Plans, Adverts & Our Story"));
        head.appendChild(heading);

        const controls = el("div", "growth-hub-controls");
        const prevBtn = el("button", "growth-nav-btn", "‹");
        prevBtn.type = "button";
        prevBtn.setAttribute("aria-label", "Previous card");
        const nextBtn = el("button", "growth-nav-btn", "›");
        nextBtn.type = "button";
        nextBtn.setAttribute("aria-label", "Next card");
        controls.appendChild(prevBtn);
        controls.appendChild(nextBtn);
        head.appendChild(controls);
        section.appendChild(head);

        const track = el("div", "growth-hub-track growth-hub-track-3");
        const cardsMeta = [
            {
                tone: "tone-emerald",
                icon: "star",
                badge: "1-Month Free Trial",
                title: "Plans & Pricing",
                desc: "Unlock all Pro quoting, DP edit & portfolio features free for 30 days, then stay live on Forever Free.",
                meta: "From ₦0 • Flexible Tiers",
                cta: "Explore Plans",
                onClick: () => navigate({ view: "plans" })
            },
            {
                tone: "tone-brass",
                icon: "tag",
                badge: "Targeted Reach",
                title: "Advertise",
                desc: "Promote your brand to guests, clients, artisans, or shop owners by State, LGA, Market/Plaza & Vertical.",
                meta: "State • LGA • Plaza",
                cta: "View Ad Packages",
                onClick: () => navigate({ view: "adverts" })
            },
            {
                tone: "tone-dual",
                icon: "shield",
                badge: "Founder & Vision",
                title: "About SiteSabi",
                desc: "Meet founder mhyusuf, discover our mission, core values, roadmap & partnership opportunity.",
                meta: "36 States + FCT Ready",
                cta: "Read Our Story",
                onClick: () => navigate({ view: "about" })
            }
        ];

        const dotsWrap = el("div", "growth-hub-dots");
        const dots = [];
        const cardEls = [];

        function setActiveDot(idx) {
            dots.forEach((d, i) => d.classList.toggle("is-active", i === idx));
        }

        function scrollToCard(idx) {
            const bounded = (idx + cardEls.length) % cardEls.length;
            const target = cardEls[bounded];
            if (!target) return;
            track.scrollTo({ left: target.offsetLeft - 2, behavior: "smooth" });
            setActiveDot(bounded);
        }

        cardsMeta.forEach((item, idx) => {
            const card = el("article", "growth-hub-card " + item.tone + " stagger-in");
            card.style.setProperty("--i", String(idx + 1));

            const top = el("div", "growth-hub-card-top");
            const iconBox = el("div", "growth-hub-icon");
            iconBox.appendChild(makeIcon(item.icon, 20) || document.createTextNode("•"));
            top.appendChild(iconBox);
            top.appendChild(el("span", "growth-hub-badge", item.badge));
            card.appendChild(top);

            card.appendChild(el("h3", "", item.title));
            card.appendChild(el("p", "", item.desc));

            const foot = el("div", "growth-hub-foot");
            foot.appendChild(el("span", "", item.meta));
            const arrow = el("span", "growth-hub-arrow");
            arrow.appendChild(document.createTextNode(item.cta + " "));
            arrow.appendChild(makeIcon("arrow_right", 15) || document.createTextNode("→"));
            foot.appendChild(arrow);
            card.appendChild(foot);

            makeInteractive(card, item.onClick, item.title);
            track.appendChild(card);
            cardEls.push(card);

            const dot = el("button", "growth-hub-dot" + (idx === 0 ? " is-active" : ""));
            dot.type = "button";
            dot.setAttribute("aria-label", "Show " + item.title + " card");
            dot.addEventListener("click", () => scrollToCard(idx));
            dotsWrap.appendChild(dot);
            dots.push(dot);
        });

        let activeIndex = 0;
        let scrollTick = null;
        track.addEventListener("scroll", () => {
            if (scrollTick) window.cancelAnimationFrame(scrollTick);
            scrollTick = window.requestAnimationFrame(() => {
                let nearest = 0;
                let bestDist = Infinity;
                const sl = track.scrollLeft;
                cardEls.forEach((c, i) => {
                    const dist = Math.abs(c.offsetLeft - sl);
                    if (dist < bestDist) { bestDist = dist; nearest = i; }
                });
                activeIndex = nearest;
                setActiveDot(nearest);
            });
        }, { passive: true });

        prevBtn.addEventListener("click", () => scrollToCard(activeIndex - 1));
        nextBtn.addEventListener("click", () => scrollToCard(activeIndex + 1));

        section.appendChild(track);
        section.appendChild(dotsWrap);
        return section;
    }

    function buildPhoneMockupScreen(badge, title, accentClass, rows, footerText) {
        const frame = el("div", "ws-phone-frame " + (accentClass || ""));
        const notch = el("div", "ws-phone-notch");
        frame.appendChild(notch);
        const screen = el("div", "ws-phone-screen");
        const top = el("div", "ws-screen-top");
        top.appendChild(el("span", "ws-screen-badge", badge));
        top.appendChild(el("strong", "ws-screen-title", title));
        screen.appendChild(top);
        const list = el("div", "ws-screen-rows");
        rows.forEach(([label, meta, pill, pillCls]) => {
            const r = el("div", "ws-screen-row");
            const left = el("div", "ws-screen-row-copy");
            left.appendChild(el("strong", "", label));
            left.appendChild(el("span", "", meta));
            r.appendChild(left);
            r.appendChild(el("span", "ws-screen-pill " + (pillCls || ""), pill));
            list.appendChild(r);
        });
        screen.appendChild(list);
        screen.appendChild(el("div", "ws-screen-foot", footerText));
        frame.appendChild(screen);
        return frame;
    }

    function buildWebsiteShowcaseSections(session) {
        const wrap = el("div", "ws-showcase-wrap");

        // 1. Key Platform Stats Strip
        const statsStrip = el("section", "ws-stats-strip");
        [
            ["25+", "Trade Verticals"],
            ["3", "Quote Modes"],
            ["36 + FCT", "States Covered"],
            ["30 Days", "Free Full Trial"]
        ].forEach(([val, lbl]) => {
            const box = el("div", "ws-stat-box");
            box.appendChild(el("strong", "", val));
            box.appendChild(el("span", "", lbl));
            statsStrip.appendChild(box);
        });
        wrap.appendChild(statsStrip);

        // 2. App Advantages Bento Grid
        const advHead = el("div", "ws-section-head");
        advHead.appendChild(el("span", "about-kicker", "WHY SITESABI"));
        advHead.appendChild(el("h2", "ws-section-title", "Everything You Need to Build Smarter & Faster"));
        advHead.appendChild(el("p", "ws-section-sub", "Built specifically for Nigeria's construction ecosystem — connecting clients, skilled artisans, site engineers, and building-material depots in one fast, transparent platform."));
        wrap.appendChild(advHead);

        const advGrid = el("div", "ws-advantages-grid");
        [
            ["SS", "Verified Service Space", "Browse Artisans & Site Engineers by trade vertical dropdown, nearest GPS distance, star ratings & work samples — no account required."],
            ["₦", "Live Materials Market", "Compare Dangote cement, iron rods, tiles, cables, plumbing & roofing prices across State, LGA & plaza before stepping out."],
            ["BOQ", "BOQ & Discount Price Lists", "Pros build 3-mode BOQs on Android; shop owners issue itemized Naira price lists with per-item & order discounts, optional 7.5% VAT & PDF export."],
            ["WA", "Direct WhatsApp & Call", "Every listing or quote opens a contextual WhatsApp message (catalog requests or itemized discount totals) straight to the owner."],
            ["OFF", "Offline-First Speed", "Works smoothly on building sites with weak network using local Room sync and lightweight zero-egress R2 photo delivery."],
            ["★", "Trusted 1-Per-Device Ratings", "Every visitor or member gets strictly 1 rating per provider, shop, or material to protect honest craftsmanship."]
        ].forEach(([glyph, title, desc]) => {
            const card = el("article", "ws-adv-card");
            card.appendChild(el("div", "ws-adv-glyph", glyph));
            card.appendChild(el("h3", "", title));
            card.appendChild(el("p", "", desc));
            advGrid.appendChild(card);
        });
        wrap.appendChild(advGrid);

        // 3. Interactive-Style App Screenshots Showcase (100% Nigerian Naira ₦!)
        const shotHead = el("div", "ws-section-head");
        shotHead.appendChild(el("span", "about-kicker gold", "INSIDE THE PLATFORM"));
        shotHead.appendChild(el("h2", "ws-section-title", "See SiteSabi in Action"));
        shotHead.appendChild(el("p", "ws-section-sub", "Clean, fast workflows across Android & Web PWA — built with real Nigerian trade categories and live Naira pricing."));
        wrap.appendChild(shotHead);

        const shotsGrid = el("div", "ws-shots-grid");
        shotsGrid.appendChild(buildPhoneMockupScreen(
            "SERVICE SPACE",
            "Nearest Verified Pros",
            "tone-emerald",
            [
                ["Electrical Engineer", "Wuse II, Abuja • 1.2 km", "4.9 ★", "pill-gold"],
                ["POP & Ceiling Pro", "Lekki Phase 1 • 2.8 km", "4.8 ★", "pill-emerald"],
                ["Solar & Inverter Tech", "Nassarawa, Kano • 3.4 km", "5.0 ★", "pill-gold"]
            ],
            "Tap to inspect samples or message on WhatsApp"
        ));
        shotsGrid.appendChild(buildPhoneMockupScreen(
            "MATERIALS MARKET",
            "Live Naira Prices",
            "tone-gold",
            [
                ["Dangote Cement 50kg", "42.5R • In stock", "₦9,500", "pill-emerald"],
                ["12mm Iron Rod (12m)", "BS 4449 • Wholesale", "₦11,800", "pill-emerald"],
                ["Porcelain Tile 60×60", "Carton • Flash Deal", "₦14,200", "pill-gold"]
            ],
            "Sort by cheapest, highest rated or nearest GPS"
        ));
        shotsGrid.appendChild(buildPhoneMockupScreen(
            "ANDROID BOQ STUDIO",
            "Instant Stage Quotation",
            "tone-slate",
            [
                ["Full Supply & Work", "Materials + Labor BOQ", "Active", "pill-emerald"],
                ["Labor Only Mode", "Client supplies items", "₦0 Mat.", "pill-gold"],
                ["Materials Only Mode", "Shop supply list", "₦2.48M", "pill-emerald"]
            ],
            "Export clean A4 PDF with your business logo"
        ));
        wrap.appendChild(shotsGrid);

        // 4. Built For Every Role
        const rolesHead = el("div", "ws-section-head");
        rolesHead.appendChild(el("span", "about-kicker", "FOR EVERY STAKEHOLDER"));
        rolesHead.appendChild(el("h2", "ws-section-title", "One Network, Three Growing Communities"));
        wrap.appendChild(rolesHead);

        const rolesGrid = el("div", "ws-roles-grid");
        const roleDefs = [
            {
                badge: "ARTISANS & ENGINEERS",
                title: "Win More Contracts Professionally",
                perks: ["Public PWA profile + Verified Pro badge", "Edit Display Picture & upload work samples", "Unlimited BOQ quotes & PDF export on Pro", "Lease out your own site tools & equipment"],
                cta: "Explore Service Space",
                onClick: () => navigate({ view: "service-verticals", vertical: "", providerId: "" })
            },
            {
                badge: "BUILDING-MATERIAL SHOPS",
                title: "Put Your Depot on Every Phone",
                perks: ["Forever Free map pin & live price updates", "Itemized Price Lists with discounts, VAT & A4 PDF", "Bulk CSV import & Flash Deal promos on Featured", "Upload shop catalog photos (R2 zero-egress)"],
                cta: "Open Materials Market",
                onClick: () => navigate({ view: "market-categories", category: CAT_ALL, sellerId: "" })
            },
            {
                badge: "CLIENTS & HOMEOWNERS",
                title: "Build With Confidence & Clear Prices",
                perks: ["Compare live cement, steel & finish prices", "Find vetted pros nearest to your site GPS", "Review real ratings before paying a kobo", "Message directly on WhatsApp or phone call"],
                cta: "View Plans & Pricing",
                onClick: () => navigate({ view: "plans" })
            }
        ];
        roleDefs.forEach((rd) => {
            const rc = el("article", "ws-role-card");
            rc.appendChild(el("span", "chip brass", rd.badge));
            rc.appendChild(el("h3", "", rd.title));
            const ul = el("ul", "ws-perk-list");
            rd.perks.forEach((p) => ul.appendChild(el("li", "", p)));
            rc.appendChild(ul);
            const btn = el("button", "btn btn-sm btn-primary", rd.cta);
            btn.type = "button";
            btn.addEventListener("click", rd.onClick);
            rc.appendChild(btn);
            rolesGrid.appendChild(rc);
        });
        wrap.appendChild(rolesGrid);

        // 5. How It Works (3 Steps)
        const stepsGrid = el("div", "ws-steps-grid");
        [
            ["01", "Browse & Pin", "Choose Service Space or Materials Market and filter by vertical, State, LGA, plaza or GPS coordinate."],
            ["02", "Quote or Connect", "Send a pre-filled WhatsApp message for samples/catalogs, or build an instant Full / Labor / Materials-Only BOQ quote."],
            ["03", "Build & Rate", "Deliver great work, renew your plan easily via WhatsApp receipt confirmation, and collect verified ratings."]
        ].forEach(([num, title, desc]) => {
            const sc = el("div", "ws-step-card");
            sc.appendChild(el("span", "ws-step-num", num));
            sc.appendChild(el("h4", "", title));
            sc.appendChild(el("p", "", desc));
            stepsGrid.appendChild(sc);
        });
        wrap.appendChild(stepsGrid);

        // 6. Executive Growth / Trial CTA Banner
        const cta = el("section", "ws-final-cta");
        cta.appendChild(el("span", "about-eyebrow-pill", "START WITH 1 MONTH FREE"));
        cta.appendChild(el("h2", "", "All Paid Features Unlocked for 30 Days — Zero Risk"));
        cta.appendChild(el("p", "", "After your first month, accounts smoothly stay on Forever Free with zero data loss — your profile and display picture stay live while you renew anytime via WhatsApp."));
        const ctaActions = el("div", "action-row about-hero-actions");
        const pBtn = el("button", "btn btn-gold-solid", "Explore Plans & Pricing");
        pBtn.type = "button";
        pBtn.addEventListener("click", () => navigate({ view: "plans" }));
        const abBtn = el("button", "btn btn-hero-outline", "About SiteSabi & Founder");
        abBtn.type = "button";
        abBtn.addEventListener("click", () => navigate({ view: "about" }));
        const adBtn = el("button", "btn btn-hero-outline", "Advertise on SiteSabi");
        adBtn.type = "button";
        adBtn.addEventListener("click", () => navigate({ view: "adverts" }));
        if (!session) {
            const signBtn = el("button", "btn btn-hero-outline", "Sign In to Portal");
            signBtn.type = "button";
            signBtn.addEventListener("click", () => navigate({ view: "login" }));
            ctaActions.appendChild(signBtn);
        }
        ctaActions.appendChild(pBtn);
        ctaActions.appendChild(abBtn);
        ctaActions.appendChild(adBtn);
        cta.appendChild(ctaActions);
        wrap.appendChild(cta);

        return wrap;
    }

    // ------------------------------------------------------------------
    // SERVICE SPACE — STEP 1: VERTICAL CARDS
    // ------------------------------------------------------------------
    function renderServiceVerticals() {
        els.viewRoot.appendChild(
            viewHeader(
                "Service Space — Choose a Vertical",
                "Select a trade from the dropdown or tap any card below to discover Artisans and Site Engineers near your coordinates."
            )
        );
        const serviceAds = buildAdvertStrip("SERVICE_PLACE");
        if (serviceAds) els.viewRoot.appendChild(serviceAds);

        const panel = el("section", "filter-panel");
        const row = el("div", "filter-bar-row");
        const searchField = el("div", "field");
        searchField.style.flex = "1";
        searchField.style.minWidth = "200px";
        searchField.appendChild(el("label", "", "Find Vertical"));
        const searchInput = el("input");
        searchInput.type = "search";
        searchInput.placeholder = "e.g. Plumbing, Electrical, Solar, Architecture…";
        searchInput.value = filters.verticalSearch;
        searchField.appendChild(searchInput);
        row.appendChild(searchField);

        const vJumpField = el("div", "field");
        vJumpField.style.flex = "1";
        vJumpField.style.minWidth = "200px";
        vJumpField.appendChild(el("label", "", "Vertical Dropdown"));
        const vJumpSelect = el("select");
        vJumpSelect.appendChild(el("option", "", "All Verticals (Browse Cards)")).value = "";
        const allOpt = el("option", "", "Show All Providers Across Verticals");
        allOpt.value = "__ALL__";
        vJumpSelect.appendChild(allOpt);
        ref.TRADE_VERTICALS.forEach((t) => {
            const opt = el("option", "", t.label);
            opt.value = t.key;
            vJumpSelect.appendChild(opt);
        });
        vJumpSelect.addEventListener("change", () => {
            const val = vJumpSelect.value;
            if (!val) return;
            filters.providerSearch = "";
            navigate({ view: "service-providers", vertical: val === "__ALL__" ? "" : val, providerId: "" });
        });
        vJumpField.appendChild(vJumpSelect);
        row.appendChild(vJumpField);

        const checkWrap = el("label", "check-label");
        checkWrap.style.marginTop = "18px";
        const activeCheck = el("input");
        activeCheck.type = "checkbox";
        activeCheck.checked = filters.activeVerticalsOnly;
        checkWrap.appendChild(activeCheck);
        checkWrap.appendChild(el("span", "", "Active verticals only"));
        row.appendChild(checkWrap);
        panel.appendChild(row);
        els.viewRoot.appendChild(panel);

        const locBarHolder = el("div");
        els.viewRoot.appendChild(locBarHolder);
        function renderVertLocBar() {
            clearNode(locBarHolder);
            locBarHolder.appendChild(buildLocationBar({ sortKey: "providerSort", onChange: () => { renderVertLocBar(); paintVerticals(); } }));
        }
        renderVertLocBar();

        const gridContainer = el("div", "choice-grid dense");
        const statusBar = el("div", "status-bar");
        const countSpan = el("span");
        statusBar.appendChild(countSpan);
        els.viewRoot.appendChild(statusBar);
        els.viewRoot.appendChild(gridContainer);

        function paintVerticals() {
            clearNode(gridContainer);
            const q = norm(filters.verticalSearch);
            const items = ref.TRADE_VERTICALS.map((t) => {
                const matched = data.pros.filter((p) => proHasVertical(p, t.key));
                const artisanCount = matched.filter((p) => p.role !== "SITE_ENGINEER").length;
                const engineerCount = matched.filter((p) => p.role === "SITE_ENGINEER").length;
                return { ...t, total: matched.length, artisanCount, engineerCount };
            })
                .filter((t) => !q || norm(t.label).includes(q) || norm(t.key).includes(q))
                .filter((t) => !filters.activeVerticalsOnly || t.total > 0)
                .sort((a, b) => (b.total - a.total) || a.label.localeCompare(b.label));

            countSpan.textContent = items.length + " vertical" + (items.length === 1 ? "" : "s") + " shown";
            if (items.length === 0) {
                const empty = buildEmptyState("empty_search", "No matching verticals", "Try clearing your vertical search or turn off 'Active verticals only'.");
                empty.style.gridColumn = "1 / -1";
                gridContainer.appendChild(empty);
                return;
            }

            items.forEach((v) => {
                const card = el("article", "choice-card" + (v.total === 0 && isConfigured() ? " muted-card" : ""));
                const top = el("div", "choice-top");
                const vIconWrap = el("div", "choice-icon");
                const vIconKey = icons ? icons.iconKeyForVertical(v.key) : "";
                vIconWrap.appendChild(makeIcon(vIconKey, 22) || document.createTextNode(initials(v.label)));
                top.appendChild(vIconWrap);
                top.appendChild(el("span", v.total > 0 ? "chip" : "chip neutral", v.total + (v.total === 1 ? " provider" : " providers")));
                card.appendChild(top);
                card.appendChild(el("h3", "choice-title", v.label));
                const sub = v.total > 0
                    ? v.artisanCount + " Artisan" + (v.artisanCount === 1 ? "" : "s") + " • " + v.engineerCount + " Engineer" + (v.engineerCount === 1 ? "" : "s")
                    : (isConfigured() ? "No active providers yet" : "Connect Supabase to view counts");
                card.appendChild(el("p", "choice-subtitle", sub));
                const foot = el("div", "choice-foot");
                foot.appendChild(el("span", "choice-arrow", "View providers →"));
                card.appendChild(foot);
                makeInteractive(card, () => {
                    filters.providerSearch = "";
                    navigate({ view: "service-providers", vertical: v.key, providerId: "" });
                }, "Browse " + v.label + " providers");
                gridContainer.appendChild(card);
            });
        }

        searchInput.addEventListener("input", () => {
            filters.verticalSearch = searchInput.value;
            paintVerticals();
        });
        activeCheck.addEventListener("change", () => {
            filters.activeVerticalsOnly = activeCheck.checked;
            paintVerticals();
        });
        paintVerticals();
    }

    // ------------------------------------------------------------------
    // SERVICE SPACE — STEP 2: PROVIDERS IN SELECTED VERTICAL
    // ------------------------------------------------------------------
    function renderServiceProviders() {
        const vLabel = route.vertical ? tradeLabel(route.vertical) : "All Verticals";
        els.viewRoot.appendChild(
            viewHeader(
                vLabel + " — Service Space Providers",
                "Switch verticals via the dropdown, filter by State/LGA/Plaza or use coordinates to find the nearest Artisans and Site Engineers."
            )
        );

        const panel = el("section", "filter-panel");
        const grid = el("div", "filter-grid cols-4");

        const vField = el("div", "field");
        vField.appendChild(el("label", "", "Vertical"));
        const vSelect = el("select");
        vSelect.appendChild(el("option", "", "All Verticals")).value = "";
        ref.TRADE_VERTICALS.forEach((t) => {
            const opt = el("option", "", t.label);
            opt.value = t.key;
            vSelect.appendChild(opt);
        });
        vSelect.value = route.vertical || "";
        vSelect.addEventListener("change", () => {
            navigate({ view: "service-providers", vertical: vSelect.value, providerId: "" });
        });
        vField.appendChild(vSelect);
        grid.appendChild(vField);

        const sField = el("div", "field");
        sField.appendChild(el("label", "", "Search Provider"));
        const sInput = el("input");
        sInput.type = "search";
        sInput.placeholder = "Business, name, phone, address…";
        sInput.value = filters.providerSearch;
        sField.appendChild(sInput);
        grid.appendChild(sField);

        const rField = el("div", "field");
        rField.appendChild(el("label", "", "Role"));
        const rSelect = el("select");
        [
            ["PROS", "All (Artisans & Engineers)"],
            ["ARTISAN", "Artisans Only"],
            ["SITE_ENGINEER", "Site Engineers Only"]
        ].forEach(([val, lbl]) => {
            const opt = el("option", "", lbl);
            opt.value = val;
            rSelect.appendChild(opt);
        });
        rSelect.value = filters.providerRole;
        rField.appendChild(rSelect);
        grid.appendChild(rField);

        const stField = el("div", "field");
        stField.appendChild(el("label", "", "State"));
        const stSelect = el("select");
        stSelect.appendChild(el("option", "", "All States")).value = "";
        allNigeriaStates().forEach((st) => {
            const opt = el("option", "", st);
            opt.value = st;
            stSelect.appendChild(opt);
        });
        stSelect.value = filters.providerState;
        stField.appendChild(stSelect);
        grid.appendChild(stField);

        const lgaField = el("div", "field");
        lgaField.appendChild(el("label", "", "LGA / Area Council"));
        const lgaSelect = el("select");
        lgaField.appendChild(lgaSelect);
        grid.appendChild(lgaField);
        panel.appendChild(grid);

        function refillProviderLgas() {
            clearNode(lgaSelect);
            lgaSelect.appendChild(el("option", "", filters.providerState ? "All LGAs in " + filters.providerState : "All LGAs")).value = "";
            if (filters.providerState) {
                lgasForState(filters.providerState).forEach((l) => {
                    const opt = el("option", "", l);
                    opt.value = l;
                    lgaSelect.appendChild(opt);
                });
            }
            lgaSelect.value = filters.providerLga;
        }
        refillProviderLgas();

        const bar = el("div", "filter-bar-row");
        const mktField = el("div", "field");
        mktField.style.minWidth = "220px";
        mktField.style.flex = "1";
        mktField.appendChild(el("label", "", "Area / Market / Plaza"));
        const mktInput = el("input");
        mktInput.type = "text";
        mktInput.placeholder = "Optional area, junction, or plaza filter";
        mktInput.value = filters.providerMarket;
        mktField.appendChild(mktInput);
        bar.appendChild(mktField);

        const clearBtn = el("button", "btn", "Clear Filters");
        clearBtn.type = "button";
        clearBtn.style.marginTop = "18px";
        bar.appendChild(clearBtn);
        panel.appendChild(bar);
        els.viewRoot.appendChild(panel);

        const locBarHolder = el("div");
        els.viewRoot.appendChild(locBarHolder);

        const statusBar = el("div", "status-bar");
        const countSpan = el("span");
        statusBar.appendChild(countSpan);
        const statusActions = el("div", "status-bar-actions");
        const mapToggleBtn = el("button", "btn", filters.showProvidersMap ? "Hide Map" : "Map View");
        mapToggleBtn.type = "button";
        statusActions.appendChild(mapToggleBtn);
        statusBar.appendChild(statusActions);
        els.viewRoot.appendChild(statusBar);

        const mapPanel = el("section", "map-panel");
        mapPanel.hidden = !filters.showProvidersMap;
        els.viewRoot.appendChild(mapPanel);

        const results = el("div", "results-grid");
        els.viewRoot.appendChild(results);

        function paintProviders() {
            clearNode(locBarHolder);
            locBarHolder.appendChild(buildLocationBar({ sortKey: "providerSort", onChange: paintProviders }));

            clearNode(results);
            const q = norm(filters.providerSearch);
            const mQ = norm(filters.providerMarket);
            const filtered = data.pros
                .filter((p) => !route.vertical || proHasVertical(p, route.vertical))
                .filter((p) => filters.providerRole === "PROS" || p.role === filters.providerRole)
                .filter((p) => !filters.providerState || norm(p.state) === norm(filters.providerState))
                .filter((p) => !filters.providerLga || norm(p.lga) === norm(filters.providerLga))
                .filter((p) => !mQ || norm(p.market_or_plaza).includes(mQ) || norm(p.business_address).includes(mQ))
                .filter((p) => {
                    if (!q) return true;
                    const blob = [p.business_name, p.full_name, p.business_phone, p.contact_numbers, p.contact_email, p.business_address, p.state, p.lga, p.market_or_plaza].join(" ").toLowerCase();
                    return blob.includes(q);
                });
            const list = sortByDistanceIfEnabled(filtered, filters.providerSort);

            const pinnedCount = list.filter(hasValidCoords).length;
            const sortNote = filters.providerSort === "NEAREST" && hasUserLocation() ? " • nearest first" : "";
            countSpan.textContent = list.length + " service provider" + (list.length === 1 ? "" : "s") + " in " + vLabel + sortNote;
            mapToggleBtn.textContent = (filters.showProvidersMap ? "Hide Map" : "Map View") + " (" + pinnedCount + " pin" + (pinnedCount === 1 ? "" : "s") + ")";
            mapPanel.hidden = !filters.showProvidersMap;
            if (filters.showProvidersMap) {
                destroyActiveMaps();
                mountDirectoryMap(mapPanel, list, {
                    title: vLabel + " Providers Map (OpenStreetMap)",
                    emptyText: "None of the filtered providers have GPS coordinates pinned yet.",
                    openLabel: "Full Details →",
                    onOpenItem: (item) => navigate({ view: "provider-detail", providerId: item.id })
                });
            }

            if (list.length === 0) {
                const empty = buildEmptyState(
                    "empty_search",
                    isConfigured() ? "No matching providers in " + vLabel : "Connect Supabase to view providers",
                    isConfigured() ? "Try clearing your state/LGA/search filters or choose another vertical." : "Configure website/config.js with your Supabase URL and public anon key."
                );
                empty.style.gridColumn = "1 / -1";
                results.appendChild(empty);
                return;
            }

            list.forEach((p, idx) => {
                const card = el("article", "card clickable stagger-in");
                card.style.setProperty("--i", String(Math.min(idx, 10)));
                const head = el("div", "card-head");
                const headLead = el("div", "card-head-lead");
                const logoThumb = buildMediaThumb(p.logo_url, p.business_name || p.full_name || "Provider logo", 160, "brand-thumb");
                if (logoThumb) {
                    headLead.appendChild(logoThumb);
                } else {
                    const avatar = el("div", "card-icon-badge" + (p.role === "SITE_ENGINEER" ? " engineer" : ""));
                    avatar.appendChild(makeIcon(p.role === "SITE_ENGINEER" ? "SITE_ENGINEERING" : (icons ? icons.iconKeyForVertical(route.vertical) : "user"), 20) || document.createTextNode(initials(p.business_name || p.full_name)));
                    headLead.appendChild(avatar);
                }
                const titleWrap = el("div");
                titleWrap.appendChild(el("h3", "card-title", p.business_name || p.full_name || "Service Provider"));
                if (p.full_name) titleWrap.appendChild(el("p", "card-subtitle", p.full_name));
                headLead.appendChild(titleWrap);
                head.appendChild(headLead);
                const chipGroup = el("div", "card-head-badges");
                const tierBadge = buildTierBadge(normalizedPlanTier(p));
                if (tierBadge) chipGroup.appendChild(tierBadge);
                chipGroup.appendChild(el("span", "chip", roleLabel(p.role)));
                head.appendChild(chipGroup);
                card.appendChild(head);

                const loc = formatLocation(p.state, p.lga, p.market_or_plaza);
                if (loc) {
                    const line = el("p", "meta-line");
                    line.appendChild(el("strong", "", "Location: "));
                    line.appendChild(document.createTextNode(loc));
                    card.appendChild(line);
                }
                if (p.business_address) {
                    const line = el("p", "meta-line");
                    line.appendChild(el("strong", "", "Address: "));
                    line.appendChild(document.createTextNode(p.business_address));
                    card.appendChild(line);
                }
                if (hasValidCoords(p)) {
                    const coordRow = el("div", "tag-row");
                    const dChip = buildDistanceChip(p);
                    if (dChip) coordRow.appendChild(dChip);
                    coordRow.appendChild(el("span", "coord-chip", "GPS: " + formatCoords(p.latitude, p.longitude)));
                    card.appendChild(coordRow);
                }
                const phones = [p.business_phone, p.contact_numbers].filter(Boolean).join(" • ");
                if (phones) {
                    const line = el("p", "meta-line");
                    line.appendChild(el("strong", "", "Phone: "));
                    line.appendChild(document.createTextNode(phones));
                    card.appendChild(line);
                }
                if (p.contact_email) {
                    const line = el("p", "meta-line");
                    line.appendChild(el("strong", "", "Email: "));
                    line.appendChild(document.createTextNode(p.contact_email));
                    card.appendChild(line);
                }

                const rateRow = el("div", "tag-row");
                rateRow.appendChild(buildRatingChip(p.avg_rating, p.rating_count));
                card.appendChild(rateRow);

                const tags = el("div", "tag-row");
                const verticals = parseCsv(p.allowed_verticals).map(tradeLabel);
                verticals.slice(0, 4).forEach((t) => tags.appendChild(el("span", "chip neutral", t)));
                if (verticals.length > 4) tags.appendChild(el("span", "chip neutral", "+" + (verticals.length - 4) + " more"));
                if (tags.childNodes.length > 0) card.appendChild(tags);

                const actions = el("div", "card-actions");
                const openBtn = el("button", "btn", "Full Details →");
                openBtn.type = "button";
                openBtn.addEventListener("click", (e) => {
                    e.stopPropagation();
                    navigate({ view: "provider-detail", providerId: p.id });
                });
                actions.appendChild(openBtn);
                if (hasValidCoords(p)) {
                    const dirHref = gmapsDirectionsUrl(p.latitude, p.longitude);
                    if (dirHref) {
                        const dirLink = el("a", "btn btn-directions btn-with-icon");
                        const dIc = makeIcon("directions", 15);
                        if (dIc) dirLink.appendChild(dIc);
                        dirLink.appendChild(el("span", "", "Get Directions"));
                        dirLink.href = dirHref;
                        dirLink.target = "_blank";
                        dirLink.rel = "noopener noreferrer";
                        dirLink.addEventListener("click", (e) => e.stopPropagation());
                        actions.appendChild(dirLink);
                    }
                }
                const rateBtn = el("button", "btn btn-rate", "★ Rate");
                rateBtn.type = "button";
                rateBtn.addEventListener("click", (e) => {
                    e.stopPropagation();
                    openRatingModal({
                        targetType: "PROVIDER",
                        targetId: p.id,
                        title: p.business_name || p.full_name || "Service Provider",
                        subtitle: roleLabel(p.role) + " • " + (formatLocation(p.state, p.lga, p.market_or_plaza) || "Service Space"),
                        avg: p.avg_rating,
                        count: p.rating_count
                    });
                });
                actions.appendChild(rateBtn);
                appendActionButtons(actions, p.business_phone, p.contact_numbers, p.contact_email, p.business_name || p.full_name || "your service", true, p.whatsapp_number);
                card.appendChild(actions);

                makeInteractive(card, () => navigate({ view: "provider-detail", providerId: p.id }), "View details for " + (p.business_name || p.full_name));
                results.appendChild(card);
            });
        }

        mapToggleBtn.addEventListener("click", () => {
            filters.showProvidersMap = !filters.showProvidersMap;
            if (!filters.showProvidersMap) destroyActiveMaps();
            paintProviders();
        });

        sInput.addEventListener("input", () => { filters.providerSearch = sInput.value; paintProviders(); });
        rSelect.addEventListener("change", () => { filters.providerRole = rSelect.value; paintProviders(); });
        stSelect.addEventListener("change", () => {
            filters.providerState = stSelect.value;
            filters.providerLga = "";
            refillProviderLgas();
            paintProviders();
        });
        lgaSelect.addEventListener("change", () => { filters.providerLga = lgaSelect.value; paintProviders(); });
        mktInput.addEventListener("input", () => { filters.providerMarket = mktInput.value; paintProviders(); });
        clearBtn.addEventListener("click", () => {
            filters.providerSearch = "";
            filters.providerRole = "PROS";
            filters.providerState = "";
            filters.providerLga = "";
            filters.providerMarket = "";
            sInput.value = "";
            rSelect.value = "PROS";
            stSelect.value = "";
            mktInput.value = "";
            refillProviderLgas();
            paintProviders();
        });

        paintProviders();
    }

    // ------------------------------------------------------------------
    // SERVICE SPACE — STEP 3: FULL PROVIDER DETAILS
    // ------------------------------------------------------------------
    function renderProviderDetail() {
        const p = data.pros.find((item) => String(item.id) === String(route.providerId));
        if (!p) {
            const empty = buildEmptyState("empty_pin", data.loading ? "Loading provider details…" : "Service provider not found", "This listing may have expired or been removed. Use Back to pick another provider.");
            els.viewRoot.appendChild(empty);
            return;
        }

        const hero = el("section", "detail-hero");
        const topRow = el("div", "tag-row");
        topRow.appendChild(el("span", "chip on-dark", roleLabel(p.role)));
        topRow.appendChild(buildRatingChip(p.avg_rating, p.rating_count, { onDark: true, emptyText: "☆ No ratings yet" }));
        const heroDistChip = buildDistanceChip(p, { onDark: true });
        if (heroDistChip) topRow.appendChild(heroDistChip);
        const updatedStr = formatDate(p.updated_at);
        if (updatedStr) topRow.appendChild(el("span", "chip on-dark", "Updated " + updatedStr));
        hero.appendChild(topRow);
        hero.appendChild(el("h2", "", p.business_name || p.full_name));
        if (p.full_name) hero.appendChild(el("p", "", "Lead / Owner: " + p.full_name));
        const locSummary = formatLocation(p.state, p.lga, p.market_or_plaza);
        if (locSummary) hero.appendChild(el("p", "", "Location: " + locSummary));
        const heroBtns = el("div", "tag-row");
        heroBtns.style.marginTop = "4px";
        if (hasValidCoords(p)) {
            const heroDirHref = gmapsDirectionsUrl(p.latitude, p.longitude);
            if (heroDirHref) {
                const heroDirLink = el("a", "btn btn-directions btn-with-icon");
                const dIc = makeIcon("directions", 15);
                if (dIc) heroDirLink.appendChild(dIc);
                heroDirLink.appendChild(el("span", "", "Get Directions"));
                heroDirLink.href = heroDirHref;
                heroDirLink.target = "_blank";
                heroDirLink.rel = "noopener noreferrer";
                heroBtns.appendChild(heroDirLink);
            }
        }
        const heroRateBtn = el("button", "btn btn-rate", "★ Rate This Provider");
        heroRateBtn.type = "button";
        heroRateBtn.addEventListener("click", () => {
            openRatingModal({
                targetType: "PROVIDER",
                targetId: p.id,
                title: p.business_name || p.full_name || "Service Provider",
                subtitle: roleLabel(p.role) + " • " + (locSummary || "Service Space"),
                avg: p.avg_rating,
                count: p.rating_count
            });
        });
        heroBtns.appendChild(heroRateBtn);
        appendActionButtons(heroBtns, p.business_phone, p.contact_numbers, p.contact_email, p.business_name || p.full_name || "your service", false, p.whatsapp_number);
        const samplesWaRaw = String(p.whatsapp_number || p.business_phone || "").trim();
        if (samplesWaRaw && window.SITESABI_GROWTH) {
            const sBtn = el("a", "btn btn-whatsapp", "Request More Samples WA");
            sBtn.href = window.SITESABI_GROWTH.whatsappHref(
                samplesWaRaw,
                window.SITESABI_GROWTH.providerRequestSamplesMessage({
                    providerName: p.business_name || p.full_name || "Provider",
                    roleLabel: roleLabel(p.role),
                    verticalLabel: p.allowed_verticals || "",
                    location: locSummary || ""
                })
            );
            sBtn.target = "_blank";
            sBtn.rel = "noopener noreferrer";
            heroBtns.appendChild(sBtn);
        }
        hero.appendChild(heroBtns);
        els.viewRoot.appendChild(hero);
        if (window.SITESABI_GROWTH && typeof window.SITESABI_GROWTH.renderPublicPortfolioSamples === "function") {
            window.SITESABI_GROWTH.renderPublicPortfolioSamples(els.viewRoot, getPortalContext(), p.id);
        }

        const grid = el("div", "detail-grid");

        const contactPanel = el("section", "detail-panel");
        contactPanel.appendChild(el("h3", "", "Contact & Location Details"));
        const infoList = el("div", "info-list");
        [
            ["Business / Practice Name", p.business_name],
            ["Full Name", p.full_name],
            ["Primary Phone", p.business_phone],
            ["Extra Contact / WhatsApp", p.contact_numbers],
            ["Public Email", p.contact_email],
            ["Street / Workshop Address", p.business_address],
            ["Market / Plaza / Area", p.market_or_plaza],
            ["LGA / Area Council", p.lga],
            ["State", p.state],
            ["GPS Coordinates", hasValidCoords(p) ? formatCoords(p.latitude, p.longitude) : ""],
            ["Location Pin Updated", formatDate(p.location_updated_at)],
            ["Last Updated", updatedStr]
        ].forEach(([lbl, val]) => {
            if (!val) return;
            const row = el("div", "info-row");
            row.appendChild(el("span", "info-label", lbl));
            row.appendChild(el("span", "info-value", val));
            infoList.appendChild(row);
        });
        contactPanel.appendChild(infoList);
        grid.appendChild(contactPanel);

        const vertPanel = el("section", "detail-panel");
        vertPanel.appendChild(el("h3", "", "Services & Verticals Covered"));
        vertPanel.appendChild(el("p", "meta-line", "Tap any trade vertical below to browse other providers offering that service."));
        const chipRow = el("div", "tag-row");
        const verts = parseCsv(p.allowed_verticals);
        if (verts.length === 0) {
            chipRow.appendChild(el("span", "chip neutral", "Not specified"));
        } else {
            verts.forEach((key) => {
                const chip = el("button", "chip clickable-chip", tradeLabel(key));
                chip.type = "button";
                chip.addEventListener("click", () => navigate({ view: "service-providers", vertical: key, providerId: "" }));
                chipRow.appendChild(chip);
            });
        }
        vertPanel.appendChild(chipRow);
        grid.appendChild(vertPanel);

        els.viewRoot.appendChild(grid);
        els.viewRoot.appendChild(buildSinglePinCard(p, "Workshop / Service Location Pin (OpenStreetMap)"));

        // Dedicated Ratings & Reviews panel
        const revPanel = el("section", "detail-panel");
        const revHead = el("div", "map-header");
        revHead.appendChild(el("h3", "", "Ratings & Reviews"));
        const addRevBtn = el("button", "btn btn-rate", "★ Write / Update Rating");
        addRevBtn.type = "button";
        addRevBtn.addEventListener("click", () => {
            openRatingModal({
                targetType: "PROVIDER",
                targetId: p.id,
                title: p.business_name || p.full_name || "Service Provider",
                subtitle: roleLabel(p.role) + " • " + (locSummary || "Service Space"),
                avg: p.avg_rating,
                count: p.rating_count
            });
        });
        revHead.appendChild(addRevBtn);
        revPanel.appendChild(revHead);
        const revList = el("div", "review-list");
        if (isConfigured()) {
            revList.appendChild(buildSkeletonLoader("reviews", 2, "Loading reviews…"));
        } else {
            revList.appendChild(el("p", "meta-line", "Connect Supabase to load and post guest device-ID reviews."));
        }
        revPanel.appendChild(revList);
        els.viewRoot.appendChild(revPanel);
        if (isConfigured() || (window.SITESABI_TURSO && window.SITESABI_TURSO.isConfigured())) {
            (async () => {
                let rows = null;
                if (window.SITESABI_TURSO && window.SITESABI_TURSO.isConfigured()) {
                    try {
                        rows = await window.SITESABI_TURSO.listRatings("PROVIDER", String(p.id), 20);
                    } catch (_e) {
                        rows = null;
                    }
                }
                if (!rows && isConfigured()) {
                    rows = await callRpc("list_directory_ratings", { p_target_type: "PROVIDER", p_target_id: String(p.id), p_limit: 20 });
                }
                appendReviewList(revList, Array.isArray(rows) ? rows : []);
            })().catch(() => {
                clearNode(revList);
                revList.appendChild(el("p", "meta-line", "Reviews will appear here once supabase/schema.sql is updated."));
            });
        }
    }

    // ------------------------------------------------------------------
    // MARKET PLACE — STEP 1: STATE CARDS
    // ------------------------------------------------------------------
    function renderMarketStates() {
        els.viewRoot.appendChild(
            viewHeader(
                "Materials Market — Select a State",
                "Choose a Nigerian state (or FCT) to filter LGAs, Markets & Plazas, product categories, and seller shops."
            )
        );

        const panel = el("section", "filter-panel");
        const row = el("div", "filter-bar-row");
        const searchField = el("div", "field");
        searchField.style.flex = "1";
        searchField.style.minWidth = "220px";
        searchField.appendChild(el("label", "", "Find State"));
        const searchInput = el("input");
        searchInput.type = "search";
        searchInput.placeholder = "e.g. Lagos, FCT, Rivers, Kano, Enugu…";
        searchInput.value = filters.stateSearch;
        searchField.appendChild(searchInput);
        row.appendChild(searchField);

        const checkWrap = el("label", "check-label");
        checkWrap.style.marginTop = "18px";
        const activeCheck = el("input");
        activeCheck.type = "checkbox";
        activeCheck.checked = filters.activeStatesOnly;
        checkWrap.appendChild(activeCheck);
        checkWrap.appendChild(el("span", "", "States with active shops only"));
        row.appendChild(checkWrap);
        panel.appendChild(row);
        els.viewRoot.appendChild(panel);

        const statusBar = el("div", "status-bar");
        const countSpan = el("span");
        statusBar.appendChild(countSpan);
        els.viewRoot.appendChild(statusBar);

        const grid = el("div", "choice-grid dense");
        els.viewRoot.appendChild(grid);

        function paintStates() {
            clearNode(grid);
            const q = norm(filters.stateSearch);
            const items = allNigeriaStates()
                .map((st) => {
                    const shops = data.sellers.filter((s) => norm(s.state) === norm(st));
                    const prodCount = shops.reduce((acc, s) => acc + (Number(s.product_count) || 0), 0);
                    const marketSet = new Set(shops.map((s) => norm(s.market_or_plaza)).filter(Boolean));
                    return { name: st, shopCount: shops.length, productCount: prodCount, marketCount: marketSet.size };
                })
                .filter((st) => !q || norm(st.name).includes(q))
                .filter((st) => !filters.activeStatesOnly || st.shopCount > 0)
                .sort((a, b) => (b.shopCount - a.shopCount) || a.name.localeCompare(b.name));

            countSpan.textContent = items.length + " state" + (items.length === 1 ? "" : "s") + " shown";
            if (items.length === 0) {
                const empty = buildEmptyState("empty_pin", "No matching states", "Clear your search or turn off 'States with active shops only'.");
                empty.style.gridColumn = "1 / -1";
                grid.appendChild(empty);
                return;
            }

            items.forEach((st) => {
                const card = el("article", "choice-card" + (st.shopCount === 0 && isConfigured() ? " muted-card" : ""));
                const top = el("div", "choice-top");
                const stIcon = el("div", "choice-icon brass");
                stIcon.appendChild(makeIcon("state_map", 21) || document.createTextNode(initials(st.name)));
                top.appendChild(stIcon);
                top.appendChild(el("span", st.shopCount > 0 ? "chip brass" : "chip neutral", st.shopCount + (st.shopCount === 1 ? " shop" : " shops")));
                card.appendChild(top);
                card.appendChild(el("h3", "choice-title", st.name));
                const sub = st.shopCount > 0
                    ? st.marketCount + " market" + (st.marketCount === 1 ? "" : "s") + " • " + st.productCount + " items"
                    : (isConfigured() ? "No active shops yet" : "Open to browse LGAs");
                card.appendChild(el("p", "choice-subtitle", sub));
                const foot = el("div", "choice-foot");
                foot.appendChild(el("span", "choice-arrow", "Select LGA & Markets →"));
                card.appendChild(foot);
                makeInteractive(card, () => {
                    filters.marketSearch = "";
                    navigate({ view: "market-markets", stateName: st.name, lga: "", market: MARKET_ALL, category: CAT_ALL });
                }, "Browse Materials Market in " + st.name);
                grid.appendChild(card);
            });
        }

        searchInput.addEventListener("input", () => { filters.stateSearch = searchInput.value; paintStates(); });
        activeCheck.addEventListener("change", () => { filters.activeStatesOnly = activeCheck.checked; paintStates(); });
        paintStates();
    }

    // ------------------------------------------------------------------
    // MARKET PLACE — STEP 2: LGA DROPDOWN + MARKET / PLAZA CARDS
    // ------------------------------------------------------------------
    function renderMarketMarkets() {
        els.viewRoot.appendChild(
            viewHeader(
                route.stateName + " — Markets & Plazas",
                "Filter by LGA using the dropdown below, then choose a specific Market/Plaza card or tap 'View All Markets & Shops'."
            )
        );

        const panel = el("section", "filter-panel");
        const grid = el("div", "filter-grid cols-2");

        const lgaField = el("div", "field");
        lgaField.appendChild(el("label", "", "Filter by LGA / Area Council"));
        const lgaSelect = el("select");
        lgaSelect.appendChild(el("option", "", "All LGAs in " + route.stateName)).value = "";
        lgasForState(route.stateName).forEach((l) => {
            const opt = el("option", "", l);
            opt.value = l;
            lgaSelect.appendChild(opt);
        });
        lgaSelect.value = route.lga;
        lgaField.appendChild(lgaSelect);
        grid.appendChild(lgaField);

        const searchField = el("div", "field");
        searchField.appendChild(el("label", "", "Find Market / Plaza"));
        const searchInput = el("input");
        searchInput.type = "search";
        searchInput.placeholder = "e.g. Dei-Dei, Alaba, Utako, Wuse…";
        searchInput.value = filters.marketSearch;
        searchField.appendChild(searchInput);
        grid.appendChild(searchField);
        panel.appendChild(grid);
        els.viewRoot.appendChild(panel);

        const statusBar = el("div", "status-bar");
        const countSpan = el("span");
        statusBar.appendChild(countSpan);
        els.viewRoot.appendChild(statusBar);

        const cardsGrid = el("div", "choice-grid");
        els.viewRoot.appendChild(cardsGrid);

        function paintMarkets() {
            clearNode(cardsGrid);
            const scopedSellers = data.sellers.filter((s) =>
                norm(s.state) === norm(route.stateName) &&
                (!route.lga || norm(s.lga) === norm(route.lga))
            );
            const totalProducts = scopedSellers.reduce((acc, s) => acc + (Number(s.product_count) || 0), 0);

            // Group sellers by market_or_plaza
            const byMarket = new Map();
            let unspecifiedCount = 0;
            let unspecifiedProducts = 0;
            scopedSellers.forEach((s) => {
                const mName = String(s.market_or_plaza || "").trim();
                if (!mName) {
                    unspecifiedCount += 1;
                    unspecifiedProducts += Number(s.product_count) || 0;
                    return;
                }
                const key = norm(mName);
                const cur = byMarket.get(key) || { name: mName, lgas: new Set(), shopCount: 0, productCount: 0 };
                if (s.lga) cur.lgas.add(s.lga);
                cur.shopCount += 1;
                cur.productCount += Number(s.product_count) || 0;
                byMarket.set(key, cur);
            });

            const q = norm(filters.marketSearch);
            const marketCards = Array.from(byMarket.values())
                .filter((m) => !q || norm(m.name).includes(q))
                .sort((a, b) => (b.shopCount - a.shopCount) || a.name.localeCompare(b.name));

            countSpan.textContent = marketCards.length + " market" + (marketCards.length === 1 ? "" : "s") + " • " + scopedSellers.length + " shop" + (scopedSellers.length === 1 ? "" : "s") + " in " + (route.lga ? route.lga + ", " : "") + route.stateName;

            // Featured "View All Markets & Shops" card (always shown first)
            const allCard = el("article", "choice-card featured brass");
            const allTop = el("div", "choice-top");
            const allIcWrap = el("div", "choice-icon");
            allIcWrap.appendChild(makeIcon("grid_all", 21) || document.createTextNode("ALL"));
            allTop.appendChild(allIcWrap);
            allTop.appendChild(el("span", "chip on-dark", scopedSellers.length + (scopedSellers.length === 1 ? " shop" : " shops")));
            allCard.appendChild(allTop);
            allCard.appendChild(el("h3", "choice-title", "View All Markets & Shops"));
            allCard.appendChild(el("p", "choice-subtitle", "Browse every category and shop across " + (route.lga ? route.lga : "all LGAs in " + route.stateName) + " (" + totalProducts + " listed products)."));
            const allFoot = el("div", "choice-foot");
            allFoot.appendChild(el("span", "choice-arrow", "Browse Categories →"));
            allCard.appendChild(allFoot);
            makeInteractive(allCard, () => {
                filters.categorySearch = "";
                navigate({ view: "market-categories", market: MARKET_ALL, category: CAT_ALL });
            }, "View all markets in " + route.stateName);
            cardsGrid.appendChild(allCard);

            marketCards.forEach((m) => {
                const card = el("article", "choice-card");
                const top = el("div", "choice-top");
                const mIcWrap = el("div", "choice-icon brass");
                mIcWrap.appendChild(makeIcon("market_stall", 21) || document.createTextNode(initials(m.name)));
                top.appendChild(mIcWrap);
                top.appendChild(el("span", "chip brass", m.shopCount + (m.shopCount === 1 ? " shop" : " shops")));
                card.appendChild(top);
                card.appendChild(el("h3", "choice-title", m.name));
                const lgaList = Array.from(m.lgas).join(", ");
                card.appendChild(el("p", "choice-subtitle", (lgaList ? lgaList + " • " : "") + m.productCount + " items listed"));
                const foot = el("div", "choice-foot");
                foot.appendChild(el("span", "choice-arrow", "Choose Category →"));
                card.appendChild(foot);
                makeInteractive(card, () => {
                    filters.categorySearch = "";
                    navigate({ view: "market-categories", market: m.name, category: CAT_ALL });
                }, "Browse " + m.name);
                cardsGrid.appendChild(card);
            });

            if (unspecifiedCount > 0 && (!q || "general unspecified other area".includes(q))) {
                const uCard = el("article", "choice-card");
                const top = el("div", "choice-top");
                const uIcWrap = el("div", "choice-icon");
                uIcWrap.appendChild(makeIcon("store", 21) || document.createTextNode("GEN"));
                top.appendChild(uIcWrap);
                top.appendChild(el("span", "chip neutral", unspecifiedCount + (unspecifiedCount === 1 ? " shop" : " shops")));
                uCard.appendChild(top);
                uCard.appendChild(el("h3", "choice-title", "General / Unspecified Area"));
                uCard.appendChild(el("p", "choice-subtitle", "Registered shops in this area without a market/plaza name • " + unspecifiedProducts + " items"));
                const foot = el("div", "choice-foot");
                foot.appendChild(el("span", "choice-arrow", "Choose Category →"));
                uCard.appendChild(foot);
                makeInteractive(uCard, () => {
                    filters.categorySearch = "";
                    navigate({ view: "market-categories", market: MARKET_UNSPECIFIED, category: CAT_ALL });
                }, "Browse general area shops");
                cardsGrid.appendChild(uCard);
            }

            if (marketCards.length === 0 && unspecifiedCount === 0) {
                const note = buildEmptyState(
                    "empty_shop",
                    isConfigured() ? "No active shops listed in this LGA yet" : "Connect Supabase to view markets",
                    isConfigured() ? "Select 'All LGAs' above or choose another state to explore registered shops." : "Once sellers add their State, LGA, and Market/Plaza in the app, each market card appears here automatically."
                );
                note.style.gridColumn = "1 / -1";
                cardsGrid.appendChild(note);
            }
        }

        lgaSelect.addEventListener("change", () => {
            route.lga = lgaSelect.value;
            syncUrl("replace");
            renderNavChrome();
            paintMarkets();
        });
        searchInput.addEventListener("input", () => {
            filters.marketSearch = searchInput.value;
            paintMarkets();
        });
        paintMarkets();
    }

    // ------------------------------------------------------------------
    // MATERIALS MARKET — STEP 1: PRODUCT CATEGORY CARDS
    // ------------------------------------------------------------------
    function renderMarketCategories() {
        els.viewRoot.appendChild(
            viewHeader(
                "Materials Market — Choose a Category",
                "Tap any product category card below (or View All Categories), then filter seller shops by State, LGA, plaza or nearest GPS coordinate."
            )
        );
        const marketAds = buildAdvertStrip("MATERIALS_PLACE");
        if (marketAds) els.viewRoot.appendChild(marketAds);
        const marketDeals = buildFlashDealsStrip();
        if (marketDeals) els.viewRoot.appendChild(marketDeals);

        const panel = el("section", "filter-panel");
        const row = el("div", "filter-bar-row");
        const searchField = el("div", "field");
        searchField.style.flex = "1";
        searchField.style.minWidth = "220px";
        searchField.appendChild(el("label", "", "Find Category / Vertical"));
        const searchInput = el("input");
        searchInput.type = "search";
        searchInput.placeholder = "e.g. Plumbing, Cement, Solar, Electrical, Tiles…";
        searchInput.value = filters.categorySearch;
        searchField.appendChild(searchInput);
        row.appendChild(searchField);

        const checkWrap = el("label", "check-label");
        checkWrap.style.marginTop = "18px";
        const activeCheck = el("input");
        activeCheck.type = "checkbox";
        activeCheck.checked = filters.activeCategoriesOnly;
        checkWrap.appendChild(activeCheck);
        checkWrap.appendChild(el("span", "", "Categories with shops only"));
        row.appendChild(checkWrap);
        panel.appendChild(row);
        els.viewRoot.appendChild(panel);

        const catLocHolder = el("div");
        els.viewRoot.appendChild(catLocHolder);
        function renderCatLocBar() {
            clearNode(catLocHolder);
            catLocHolder.appendChild(buildLocationBar({ sortKey: "shopSort", onChange: () => { renderCatLocBar(); paintCategories(); } }));
        }
        renderCatLocBar();

        const statusBar = el("div", "status-bar");
        const countSpan = el("span");
        statusBar.appendChild(countSpan);
        els.viewRoot.appendChild(statusBar);

        const grid = el("div", "choice-grid dense");
        els.viewRoot.appendChild(grid);

        function paintCategories() {
            clearNode(grid);
            const scopedSellers = data.sellers.filter((s) =>
                (!filters.shopState || norm(s.state) === norm(filters.shopState)) &&
                (!filters.shopLga || norm(s.lga) === norm(filters.shopLga))
            );
            const totalItems = scopedSellers.reduce((acc, s) => acc + (Number(s.product_count) || 0), 0);
            const q = norm(filters.categorySearch);

            // Featured "View All Categories" card
            const allCard = el("article", "choice-card featured");
            const top = el("div", "choice-top");
            const allCatIc = el("div", "choice-icon");
            allCatIc.appendChild(makeIcon("grid_all", 21) || document.createTextNode("ALL"));
            top.appendChild(allCatIc);
            top.appendChild(el("span", "chip on-dark", scopedSellers.length + (scopedSellers.length === 1 ? " shop" : " shops")));
            allCard.appendChild(top);
            allCard.appendChild(el("h3", "choice-title", "View All Categories"));
            allCard.appendChild(el("p", "choice-subtitle", "See all " + scopedSellers.length + " shop" + (scopedSellers.length === 1 ? "" : "s") + " and " + totalItems + " listed products, then filter by State & LGA."));
            const foot = el("div", "choice-foot");
            foot.appendChild(el("span", "choice-arrow", "View Shops →"));
            allCard.appendChild(foot);
            makeInteractive(allCard, () => {
                filters.shopSearch = "";
                navigate({ view: "market-shops", category: CAT_ALL });
            }, "View all categories and shops");
            grid.appendChild(allCard);

            const categories = sellerCategoriesUniverse(scopedSellers)
                .map((cat) => {
                    const matched = scopedSellers.filter((s) => sellerHasCategory(s, cat));
                    const items = matched.reduce((acc, s) => acc + (Number(s.product_count) || 0), 0);
                    return { name: cat, shopCount: matched.length, productCount: items };
                })
                .filter((c) => !q || norm(c.name).includes(q))
                .filter((c) => !filters.activeCategoriesOnly || c.shopCount > 0)
                .sort((a, b) => (b.shopCount - a.shopCount) || a.name.localeCompare(b.name));

            countSpan.textContent = categories.length + " categor" + (categories.length === 1 ? "y" : "ies") + " shown • " + scopedSellers.length + " shop" + (scopedSellers.length === 1 ? "" : "s") + " in scope";

            categories.forEach((cat) => {
                const card = el("article", "choice-card" + (cat.shopCount === 0 && isConfigured() ? " muted-card" : ""));
                const cTop = el("div", "choice-top");
                const cIcWrap = el("div", "choice-icon");
                const cKey = icons ? icons.iconKeyForCategory(cat.name) : "";
                cIcWrap.appendChild(makeIcon(cKey, 22) || document.createTextNode(initials(cat.name)));
                cTop.appendChild(cIcWrap);
                cTop.appendChild(el("span", cat.shopCount > 0 ? "chip" : "chip neutral", cat.shopCount + (cat.shopCount === 1 ? " shop" : " shops")));
                card.appendChild(cTop);
                card.appendChild(el("h3", "choice-title", cat.name));
                card.appendChild(el("p", "choice-subtitle", cat.shopCount > 0 ? cat.productCount + " products listed across shops" : (isConfigured() ? "No shops in this category yet" : "Open to view shops")));
                const cFoot = el("div", "choice-foot");
                cFoot.appendChild(el("span", "choice-arrow", "View Shops →"));
                card.appendChild(cFoot);
                makeInteractive(card, () => {
                    filters.shopSearch = "";
                    navigate({ view: "market-shops", category: cat.name });
                }, "View " + cat.name + " shops");
                grid.appendChild(card);
            });
        }

        searchInput.addEventListener("input", () => { filters.categorySearch = searchInput.value; paintCategories(); });
        activeCheck.addEventListener("change", () => { filters.activeCategoriesOnly = activeCheck.checked; paintCategories(); });
        paintCategories();
    }

    // ------------------------------------------------------------------
    // MATERIALS MARKET — STEP 2: SELLER SHOP CARDS
    // ------------------------------------------------------------------
    function renderMarketShops() {
        const title = categoryDisplayLabel(route.category) + " — Shops";
        const subtitle = "Filter building material shops by State, LGA, Market/Plaza or nearest GPS coordinate. Tap any shop card to open its full inventory, prices & stock quantities.";
        els.viewRoot.appendChild(viewHeader(title, subtitle));

        const panel = el("section", "filter-panel");
        const fGrid = el("div", "filter-grid cols-3");

        const searchField = el("div", "field");
        searchField.appendChild(el("label", "", "Search Shops"));
        const searchInput = el("input");
        searchInput.type = "search";
        searchInput.placeholder = "Shop name, shop #, attendant, owner, phone, address…";
        searchInput.value = filters.shopSearch;
        searchField.appendChild(searchInput);
        fGrid.appendChild(searchField);

        const stField = el("div", "field");
        stField.appendChild(el("label", "", "State"));
        const stSelect = el("select");
        stSelect.appendChild(el("option", "", "All States")).value = "";
        allNigeriaStates().forEach((st) => {
            const opt = el("option", "", st);
            opt.value = st;
            stSelect.appendChild(opt);
        });
        stSelect.value = filters.shopState;
        stField.appendChild(stSelect);
        fGrid.appendChild(stField);

        const lgaField = el("div", "field");
        lgaField.appendChild(el("label", "", "LGA / Area Council"));
        const lgaSelect = el("select");
        lgaField.appendChild(lgaSelect);
        fGrid.appendChild(lgaField);
        panel.appendChild(fGrid);

        function refillShopLgas() {
            clearNode(lgaSelect);
            lgaSelect.appendChild(el("option", "", filters.shopState ? "All LGAs in " + filters.shopState : "All LGAs")).value = "";
            if (filters.shopState) {
                lgasForState(filters.shopState).forEach((l) => {
                    const opt = el("option", "", l);
                    opt.value = l;
                    lgaSelect.appendChild(opt);
                });
            }
            lgaSelect.value = filters.shopLga;
        }
        refillShopLgas();

        const bar = el("div", "filter-bar-row");
        const mktField = el("div", "field");
        mktField.style.minWidth = "220px";
        mktField.style.flex = "1";
        mktField.appendChild(el("label", "", "Market / Plaza / Area"));
        const mktInput = el("input");
        mktInput.type = "text";
        mktInput.placeholder = "e.g. Dei-Dei, Alaba, Utako, Wuse…";
        mktInput.value = filters.shopMarket;
        mktField.appendChild(mktInput);
        bar.appendChild(mktField);

        const clearBtn = el("button", "btn", "Clear Filters");
        clearBtn.type = "button";
        clearBtn.style.marginTop = "18px";
        bar.appendChild(clearBtn);
        panel.appendChild(bar);
        els.viewRoot.appendChild(panel);

        const locBarHolder = el("div");
        els.viewRoot.appendChild(locBarHolder);

        const statusBar = el("div", "status-bar");
        const countSpan = el("span");
        statusBar.appendChild(countSpan);
        const statusActions = el("div", "status-bar-actions");
        const mapToggleBtn = el("button", "btn", filters.showShopsMap ? "Hide Map" : "Map View");
        mapToggleBtn.type = "button";
        statusActions.appendChild(mapToggleBtn);
        statusBar.appendChild(statusActions);
        els.viewRoot.appendChild(statusBar);

        const mapPanel = el("section", "map-panel");
        mapPanel.hidden = !filters.showShopsMap;
        els.viewRoot.appendChild(mapPanel);

        const results = el("div", "results-grid");
        els.viewRoot.appendChild(results);

        function paintShops() {
            clearNode(locBarHolder);
            locBarHolder.appendChild(buildLocationBar({ sortKey: "shopSort", onChange: paintShops }));

            clearNode(results);
            const q = norm(filters.shopSearch);
            const mQ = norm(filters.shopMarket);
            const filtered = data.sellers
                .filter((s) => sellerHasCategory(s, route.category))
                .filter((s) => !filters.shopState || norm(s.state) === norm(filters.shopState))
                .filter((s) => !filters.shopLga || norm(s.lga) === norm(filters.shopLga))
                .filter((s) => !mQ || norm(s.market_or_plaza).includes(mQ) || norm(s.business_address).includes(mQ))
                .filter((s) => {
                    if (!q) return true;
                    const blob = [s.business_name, s.full_name, s.attendant_name, s.shop_number, s.business_phone, s.contact_numbers, s.contact_email, s.business_address, s.market_or_plaza, s.lga, s.state, s.product_categories].join(" ").toLowerCase();
                    return blob.includes(q);
                });
            const list = sortByDistanceIfEnabled(filtered, filters.shopSort);

            const pinnedCount = list.filter(hasValidCoords).length;
            const sortNote = filters.shopSort === "NEAREST" && hasUserLocation() ? " • nearest first" : "";
            const locNote = filters.shopState ? " in " + (filters.shopLga ? filters.shopLga + ", " : "") + filters.shopState : "";
            countSpan.textContent = list.length + " seller shop" + (list.length === 1 ? "" : "s") + " found" + locNote + sortNote;
            mapToggleBtn.textContent = (filters.showShopsMap ? "Hide Map" : "Map View") + " (" + pinnedCount + " pin" + (pinnedCount === 1 ? "" : "s") + ")";
            mapPanel.hidden = !filters.showShopsMap;
            if (filters.showShopsMap) {
                destroyActiveMaps();
                mountDirectoryMap(mapPanel, list, {
                    title: categoryDisplayLabel(route.category) + " Shops Map (OpenStreetMap)",
                    emptyText: "None of the filtered shops have GPS coordinates pinned yet.",
                    openLabel: "Open Full Inventory →",
                    onOpenItem: (item) => openShopInventory(item)
                });
            }

            if (list.length === 0) {
                const empty = buildEmptyState(
                    "empty_shop",
                    isConfigured() ? "No matching shops found" : "Connect Supabase to view shops",
                    isConfigured() ? "Try another category or clear your search query." : "Configure website/config.js with your Supabase URL and public anon key."
                );
                empty.style.gridColumn = "1 / -1";
                results.appendChild(empty);
                return;
            }

            list.forEach((s, idx) => {
                const card = el("article", "card clickable stagger-in");
                card.style.setProperty("--i", String(Math.min(idx, 10)));
                const head = el("div", "card-head");
                const headLead = el("div", "card-head-lead");
                const sLogoThumb = buildMediaThumb(s.logo_url, s.business_name || s.full_name || "Shop logo", 160, "brand-thumb");
                if (sLogoThumb) {
                    headLead.appendChild(sLogoThumb);
                } else {
                    const sAvatar = el("div", "card-icon-badge shop");
                    sAvatar.appendChild(makeIcon("market_stall", 20) || document.createTextNode(initials(s.business_name || s.full_name)));
                    headLead.appendChild(sAvatar);
                }
                const titleWrap = el("div");
                titleWrap.appendChild(el("h3", "card-title", s.business_name || s.full_name || "Shop"));
                const subParts = [];
                if (s.full_name) subParts.push("Owner: " + s.full_name);
                if (s.attendant_name && norm(s.attendant_name) !== norm(s.full_name)) {
                    subParts.push("Attendant: " + s.attendant_name);
                }
                if (subParts.length > 0) titleWrap.appendChild(el("p", "card-subtitle", subParts.join(" • ")));
                headLead.appendChild(titleWrap);
                head.appendChild(headLead);
                const sBadges = el("div", "card-head-badges");
                const sTier = buildTierBadge(normalizedPlanTier(s));
                if (sTier) sBadges.appendChild(sTier);
                sBadges.appendChild(el("span", "chip brass", s.shop_number ? "Shop " + s.shop_number : "Seller"));
                head.appendChild(sBadges);
                card.appendChild(head);

                const loc = formatLocation(s.state, s.lga, s.market_or_plaza);
                if (loc) {
                    const line = el("p", "meta-line");
                    line.appendChild(el("strong", "", "Location: "));
                    line.appendChild(document.createTextNode(loc));
                    card.appendChild(line);
                }
                if (s.business_address) {
                    const line = el("p", "meta-line");
                    line.appendChild(el("strong", "", "Address: "));
                    line.appendChild(document.createTextNode(s.business_address));
                    card.appendChild(line);
                }
                if (hasValidCoords(s)) {
                    const coordRow = el("div", "tag-row");
                    const dChip = buildDistanceChip(s);
                    if (dChip) coordRow.appendChild(dChip);
                    coordRow.appendChild(el("span", "coord-chip", "GPS: " + formatCoords(s.latitude, s.longitude)));
                    card.appendChild(coordRow);
                }
                const phones = [s.business_phone, s.contact_numbers].filter(Boolean).join(" • ");
                if (phones) {
                    const line = el("p", "meta-line");
                    line.appendChild(el("strong", "", "Phone: "));
                    line.appendChild(document.createTextNode(phones));
                    card.appendChild(line);
                }
                if (s.contact_email) {
                    const line = el("p", "meta-line");
                    line.appendChild(el("strong", "", "Email: "));
                    line.appendChild(document.createTextNode(s.contact_email));
                    card.appendChild(line);
                }

                const invRow = el("div", "tag-row");
                invRow.appendChild(buildRatingChip(s.avg_rating, s.rating_count));
                invRow.appendChild(el("span", "chip", (s.available_product_count || 0) + " in stock / " + (s.product_count || 0) + " listed"));
                const updated = formatDate(s.updated_at);
                if (updated) invRow.appendChild(el("span", "chip neutral", "Updated " + updated));
                card.appendChild(invRow);

                const cats = parseCsv(s.product_categories);
                if (cats.length > 0) {
                    const catRow = el("div", "tag-row");
                    cats.slice(0, 4).forEach((c) => catRow.appendChild(el("span", "chip neutral", c)));
                    if (cats.length > 4) catRow.appendChild(el("span", "chip neutral", "+" + (cats.length - 4) + " more"));
                    card.appendChild(catRow);
                }

                const actions = el("div", "card-actions");
                const invBtn = el("button", "btn btn-brass", "Open Full Inventory →");
                invBtn.type = "button";
                invBtn.addEventListener("click", (e) => {
                    e.stopPropagation();
                    openShopInventory(s);
                });
                actions.appendChild(invBtn);
                if (hasValidCoords(s)) {
                    const dirHref = gmapsDirectionsUrl(s.latitude, s.longitude);
                    if (dirHref) {
                        const dirLink = el("a", "btn btn-directions btn-with-icon");
                        const dIc = makeIcon("directions", 15);
                        if (dIc) dirLink.appendChild(dIc);
                        dirLink.appendChild(el("span", "", "Get Directions"));
                        dirLink.href = dirHref;
                        dirLink.target = "_blank";
                        dirLink.rel = "noopener noreferrer";
                        dirLink.addEventListener("click", (e) => e.stopPropagation());
                        actions.appendChild(dirLink);
                    }
                }
                const rateShopBtn = el("button", "btn btn-rate", "★ Rate Shop");
                rateShopBtn.type = "button";
                rateShopBtn.addEventListener("click", (e) => {
                    e.stopPropagation();
                    openRatingModal({
                        targetType: "SELLER",
                        targetId: s.id,
                        title: s.business_name || s.full_name || "Shop",
                        subtitle: [s.shop_number ? "Shop " + s.shop_number : "", formatLocation(s.state, s.lga, s.market_or_plaza)].filter(Boolean).join(" • "),
                        avg: s.avg_rating,
                        count: s.rating_count
                    });
                });
                actions.appendChild(rateShopBtn);
                appendActionButtons(actions, s.business_phone, s.contact_numbers, s.contact_email, s.business_name || s.full_name || "your shop", true, s.whatsapp_number);
                card.appendChild(actions);

                makeInteractive(card, () => openShopInventory(s), "Open inventory for " + (s.business_name || s.full_name));
                results.appendChild(card);
            });
        }

        function openShopInventory(seller) {
            filters.invSearch = "";
            filters.invCategory = route.category && route.category !== CAT_ALL ? route.category : "";
            filters.invAvailableOnly = false;
            filters.invNegotiableOnly = false;
            navigate({
                view: "shop-inventory",
                sellerId: seller.id,
                stateName: route.stateName || seller.state || "",
                lga: route.lga || seller.lga || ""
            });
        }

        mapToggleBtn.addEventListener("click", () => {
            filters.showShopsMap = !filters.showShopsMap;
            if (!filters.showShopsMap) destroyActiveMaps();
            paintShops();
        });
        searchInput.addEventListener("input", () => { filters.shopSearch = searchInput.value; paintShops(); });
        stSelect.addEventListener("change", () => {
            filters.shopState = stSelect.value;
            filters.shopLga = "";
            refillShopLgas();
            syncUrl("replace");
            paintShops();
        });
        lgaSelect.addEventListener("change", () => {
            filters.shopLga = lgaSelect.value;
            syncUrl("replace");
            paintShops();
        });
        mktInput.addEventListener("input", () => {
            filters.shopMarket = mktInput.value;
            paintShops();
        });
        clearBtn.addEventListener("click", () => {
            filters.shopSearch = "";
            filters.shopState = "";
            filters.shopLga = "";
            filters.shopMarket = "";
            filters.shopSort = "DEFAULT";
            searchInput.value = "";
            stSelect.value = "";
            refillShopLgas();
            mktInput.value = "";
            syncUrl("replace");
            paintShops();
        });
        paintShops();
    }

    // ------------------------------------------------------------------
    // MATERIALS PLACE — STEP 3: FULL SHOP INVENTORY
    // ------------------------------------------------------------------
    function renderShopInventory() {
        const seller = data.sellers.find((s) => String(s.id) === String(route.sellerId));
        if (route.sellerId && data.inventorySellerId !== route.sellerId && !data.inventoryLoading && isConfigured()) {
            loadShopInventory(route.sellerId);
        }

        // Hero shop profile card
        const hero = el("section", "detail-hero");
        const topBadges = el("div", "tag-row");
        if (seller && seller.shop_number) topBadges.appendChild(el("span", "chip on-dark", "Shop " + seller.shop_number));
        topBadges.appendChild(el("span", "chip on-dark", "Seller / Shop"));
        if (seller) {
            topBadges.appendChild(buildRatingChip(seller.avg_rating, seller.rating_count, { onDark: true, emptyText: "☆ No shop ratings yet" }));
            const sDistChip = buildDistanceChip(seller, { onDark: true });
            if (sDistChip) topBadges.appendChild(sDistChip);
        }
        const updated = seller ? formatDate(seller.updated_at) : "";
        if (updated) topBadges.appendChild(el("span", "chip on-dark", "Updated " + updated));
        hero.appendChild(topBadges);

        hero.appendChild(el("h2", "", seller ? (seller.business_name || seller.full_name) : "Shop Inventory"));
        if (seller) {
            const people = [];
            if (seller.full_name) people.push("Owner: " + seller.full_name);
            if (seller.attendant_name) people.push("Attendant: " + seller.attendant_name);
            if (people.length) hero.appendChild(el("p", "", people.join(" • ")));
            const loc = formatLocation(seller.state, seller.lga, seller.market_or_plaza);
            if (loc || seller.business_address) {
                hero.appendChild(el("p", "", [loc, seller.business_address].filter(Boolean).join(" — ")));
            }
            const contactLine = [seller.business_phone, seller.contact_numbers, seller.contact_email].filter(Boolean).join(" • ");
            if (contactLine) hero.appendChild(el("p", "", contactLine));
            const heroBtns = el("div", "tag-row");
            heroBtns.style.marginTop = "4px";
            if (hasValidCoords(seller)) {
                const sDirHref = gmapsDirectionsUrl(seller.latitude, seller.longitude);
                if (sDirHref) {
                    const sDirLink = el("a", "btn btn-directions btn-with-icon");
                    const dIc = makeIcon("directions", 15);
                    if (dIc) sDirLink.appendChild(dIc);
                    sDirLink.appendChild(el("span", "", "Get Directions"));
                    sDirLink.href = sDirHref;
                    sDirLink.target = "_blank";
                    sDirLink.rel = "noopener noreferrer";
                    heroBtns.appendChild(sDirLink);
                }
            }
            const rateHeroShopBtn = el("button", "btn btn-rate", "★ Rate This Shop");
            rateHeroShopBtn.type = "button";
            rateHeroShopBtn.addEventListener("click", () => {
                openRatingModal({
                    targetType: "SELLER",
                    targetId: seller.id,
                    title: seller.business_name || seller.full_name || "Shop",
                    subtitle: [seller.shop_number ? "Shop " + seller.shop_number : "", loc].filter(Boolean).join(" • "),
                    avg: seller.avg_rating,
                    count: seller.rating_count
                });
            });
            heroBtns.appendChild(rateHeroShopBtn);
            appendActionButtons(heroBtns, seller.business_phone, seller.contact_numbers, seller.contact_email, seller.business_name || seller.full_name || "your shop", false, seller.whatsapp_number);
            hero.appendChild(heroBtns);
        }
        els.viewRoot.appendChild(hero);
        if (seller) {
            els.viewRoot.appendChild(buildSinglePinCard(seller, "Shop Location Pin & Directions (OpenStreetMap)"));
        }

        if (data.inventoryError) {
            const err = el("div", "notice-banner error", "Could not load inventory: " + data.inventoryError);
            els.viewRoot.appendChild(err);
        }

        if (data.inventoryLoading) {
            els.viewRoot.appendChild(buildSkeletonLoader("grid", 4, "Loading live shop inventory…"));
            return;
        }

        const products = Array.isArray(data.inventoryProducts) ? data.inventoryProducts : [];
        const inStockCount = products.filter((p) => p.is_available && (Number(p.stock_quantity) || 0) > 0).length;
        const outCount = products.length - inStockCount;
        const negCount = products.filter((p) => p.is_negotiable).length;

        const kpiStrip = el("div", "kpi-strip");
        [
            ["Total Listed", products.length],
            ["In Stock", inStockCount],
            ["Out of Stock", outCount],
            ["Negotiable", negCount]
        ].forEach(([lbl, val]) => {
            const tile = el("div", "kpi-tile");
            tile.appendChild(el("div", "kpi-value", String(val)));
            tile.appendChild(el("div", "kpi-label", lbl));
            kpiStrip.appendChild(tile);
        });
        els.viewRoot.appendChild(kpiStrip);

        // Inventory filter bar
        const panel = el("section", "filter-panel");
        const fGrid = el("div", "filter-grid cols-3");

        const sField = el("div", "field");
        sField.appendChild(el("label", "", "Search Inventory"));
        const sInput = el("input");
        sInput.type = "search";
        sInput.placeholder = "Product name, brand, spec, SKU, description…";
        sInput.value = filters.invSearch;
        sField.appendChild(sInput);
        fGrid.appendChild(sField);

        const cField = el("div", "field");
        cField.appendChild(el("label", "", "Category Inside Shop"));
        const cSelect = el("select");
        cSelect.appendChild(el("option", "", "All Shop Categories")).value = "";
        const shopCats = Array.from(new Set(products.map((p) => String(p.category || "").trim()).filter(Boolean))).sort();
        shopCats.forEach((cat) => {
            const opt = el("option", "", cat);
            opt.value = cat;
            cSelect.appendChild(opt);
        });
        if (filters.invCategory && !shopCats.some((c) => norm(c) === norm(filters.invCategory))) {
            filters.invCategory = "";
        }
        cSelect.value = filters.invCategory;
        cField.appendChild(cSelect);
        fGrid.appendChild(cField);

        const sortField = el("div", "field");
        sortField.appendChild(el("label", "", "Sort Products"));
        const sortSelect = el("select");
        [
            ["BEST", "Best (Highest Rated + Cheapest)"],
            ["CHEAPEST", "Cheapest Price First"],
            ["HIGHEST_RATED", "Highest Rated First"],
            ["NEWEST", "Recently Updated"]
        ].forEach(([val, lbl]) => {
            const opt = el("option", "", lbl);
            opt.value = val;
            sortSelect.appendChild(opt);
        });
        sortSelect.value = filters.invSort || "BEST";
        sortField.appendChild(sortSelect);
        fGrid.appendChild(sortField);
        panel.appendChild(fGrid);

        const toggles = el("div", "filter-bar-row");
        const tGroup = el("div", "toggle-group");
        const availLbl = el("label", "check-label");
        const availChk = el("input");
        availChk.type = "checkbox";
        availChk.checked = filters.invAvailableOnly;
        availLbl.appendChild(availChk);
        availLbl.appendChild(el("span", "", "In Stock Only"));
        tGroup.appendChild(availLbl);

        const negLbl = el("label", "check-label");
        const negChk = el("input");
        negChk.type = "checkbox";
        negChk.checked = filters.invNegotiableOnly;
        negLbl.appendChild(negChk);
        negLbl.appendChild(el("span", "", "Negotiable Only"));
        tGroup.appendChild(negLbl);
        toggles.appendChild(tGroup);

        const resetBtn = el("button", "btn", "Clear Filters");
        resetBtn.type = "button";
        toggles.appendChild(resetBtn);
        panel.appendChild(toggles);
        els.viewRoot.appendChild(panel);

        const statusBar = el("div", "status-bar");
        const countSpan = el("span");
        statusBar.appendChild(countSpan);
        els.viewRoot.appendChild(statusBar);

        const results = el("div", "results-grid");
        els.viewRoot.appendChild(results);

        function paintInventory() {
            clearNode(results);
            const q = norm(filters.invSearch);
            const filtered = sortMarketProducts(products.filter((prod) => {
                if (filters.invCategory && norm(prod.category) !== norm(filters.invCategory)) return false;
                const reallyInStock = prod.is_available && (Number(prod.stock_quantity) || 0) > 0;
                if (filters.invAvailableOnly && !reallyInStock) return false;
                if (filters.invNegotiableOnly && !prod.is_negotiable) return false;
                if (!q) return true;
                const blob = [prod.name, prod.category, prod.brand_or_spec, prod.sku_code, prod.description, prod.unit_label].join(" ").toLowerCase();
                return blob.includes(q);
            }), filters.invSort);

            countSpan.textContent = filtered.length + " of " + products.length + " product" + (products.length === 1 ? "" : "s") + " shown";

            if (filtered.length === 0) {
                const empty = buildEmptyState(
                    "empty_shop",
                    products.length === 0 ? "No products listed in this shop yet" : "No matching products",
                    products.length === 0 ? "This seller has not synced any products yet. You can still call or message them directly above." : "Try clearing your search or stock/negotiable toggles."
                );
                empty.style.gridColumn = "1 / -1";
                results.appendChild(empty);
                return;
            }

            filtered.forEach((prod, idx) => {
                const reallyInStock = prod.is_available && (Number(prod.stock_quantity) || 0) > 0;
                const eff = effectiveProductRating(prod);
                const card = el("article", "card clickable stagger-in");
                card.style.setProperty("--i", String(Math.min(idx, 10)));
                const head = el("div", "card-head");
                const headLead = el("div", "card-head-lead");
                const pImgThumb = buildMediaThumb(prod.image_url, prod.name || "Product photo", 160, "product-thumb");
                if (pImgThumb) {
                    headLead.appendChild(pImgThumb);
                } else {
                    const pAvatar = el("div", "card-icon-badge product");
                    const pKey = icons ? icons.iconKeyForCategory(prod.category || prod.name) : "box";
                    pAvatar.appendChild(makeIcon(pKey, 19) || document.createTextNode(initials(prod.name)));
                    headLead.appendChild(pAvatar);
                }
                const titleWrap = el("div");
                titleWrap.appendChild(el("h3", "card-title", prod.name || "Product"));
                if (prod.category) titleWrap.appendChild(el("p", "card-subtitle", prod.category));
                headLead.appendChild(titleWrap);
                head.appendChild(headLead);
                const pBadges = el("div", "card-head-badges");
                const pTier = buildTierBadge(normalizedPlanTier(prod));
                if (pTier) pBadges.appendChild(pTier);
                pBadges.appendChild(el("span", reallyInStock ? "chip" : "chip danger", reallyInStock ? "In Stock (" + (prod.stock_quantity || 0) + ")" : "Out of Stock"));
                head.appendChild(pBadges);
                card.appendChild(head);

                const priceRow = el("div", "tag-row");
                priceRow.appendChild(el("span", "price-tag", formatNaira(prod.price_ngn) + " / " + (prod.unit_label || "unit")));
                priceRow.appendChild(el("span", prod.is_negotiable ? "chip brass" : "chip neutral", prod.is_negotiable ? "Negotiable" : "Fixed Price"));
                priceRow.appendChild(buildRatingChip(eff.avg, eff.count, eff.isSellerFallback ? { suffix: "(Shop)" } : {}));
                card.appendChild(priceRow);

                const metaTags = el("div", "tag-row");
                if (prod.brand_or_spec) metaTags.appendChild(el("span", "chip neutral", prod.brand_or_spec));
                if (prod.sku_code) metaTags.appendChild(el("span", "chip neutral", "SKU: " + prod.sku_code));
                if ((prod.min_order_quantity || 1) > 1) metaTags.appendChild(el("span", "chip neutral", "MOQ: " + prod.min_order_quantity));
                if (metaTags.childNodes.length > 0) card.appendChild(metaTags);

                if (prod.description) {
                    card.appendChild(el("p", "meta-line", prod.description));
                }

                const upd = formatDate(prod.updated_at);
                if (upd) card.appendChild(el("p", "meta-line", "Updated: " + upd));

                const actions = el("div", "card-actions");
                const detailsBtn = el("button", "btn", "Product Details");
                detailsBtn.type = "button";
                detailsBtn.addEventListener("click", (e) => {
                    e.stopPropagation();
                    openProductModal(prod, seller);
                });
                actions.appendChild(detailsBtn);
                const rateProdBtn = el("button", "btn btn-rate", "★ Rate");
                rateProdBtn.type = "button";
                rateProdBtn.addEventListener("click", (e) => {
                    e.stopPropagation();
                    openRatingModal({
                        targetType: "PRODUCT",
                        targetId: prod.product_uid,
                        title: prod.name || "Product",
                        subtitle: [prod.seller_business_name || (seller && seller.business_name), formatNaira(prod.price_ngn) + " / " + (prod.unit_label || "unit")].filter(Boolean).join(" • "),
                        avg: prod.product_avg_rating,
                        count: prod.product_rating_count
                    });
                });
                actions.appendChild(rateProdBtn);
                const phone = String(prod.whatsapp_number || (seller && seller.whatsapp_number) || "").trim() ||
                    extractFirstPhone(prod.business_phone || (seller && seller.business_phone), prod.contact_numbers || (seller && seller.contact_numbers));
                const waMsg = window.SITESABI_GROWTH
                    ? window.SITESABI_GROWTH.sellerCatalogPhotosMessage({
                        shopName: prod.seller_business_name || (seller && seller.business_name) || "your shop",
                        productName: prod.name || "",
                        category: prod.category || "",
                        priceText: formatNaira(prod.price_ngn) + "/" + (prod.unit_label || "unit"),
                        location: prod.shop_number ? "Shop " + prod.shop_number : ""
                    })
                    : "Hello, I'm interested in " + prod.name + " (" + formatNaira(prod.price_ngn) + "/" + (prod.unit_label || "unit") + ") at " + (prod.seller_business_name || (seller && seller.business_name) || "your shop") + (prod.shop_number ? ", Shop " + prod.shop_number : "") + ".";
                const waHref = toWhatsAppHref(phone, waMsg);
                if (waHref) {
                    const wa = el("a", "btn btn-whatsapp", "Photos / Ask");
                    wa.href = waHref;
                    wa.target = "_blank";
                    wa.rel = "noopener noreferrer";
                    wa.addEventListener("click", (e) => e.stopPropagation());
                    actions.appendChild(wa);
                }
                card.appendChild(actions);

                makeInteractive(card, () => openProductModal(prod, seller), "View details for " + prod.name);
                results.appendChild(card);
            });
        }

        sInput.addEventListener("input", () => { filters.invSearch = sInput.value; paintInventory(); });
        cSelect.addEventListener("change", () => { filters.invCategory = cSelect.value; paintInventory(); });
        sortSelect.addEventListener("change", () => { filters.invSort = sortSelect.value; paintInventory(); });
        availChk.addEventListener("change", () => { filters.invAvailableOnly = availChk.checked; paintInventory(); });
        negChk.addEventListener("change", () => { filters.invNegotiableOnly = negChk.checked; paintInventory(); });
        resetBtn.addEventListener("click", () => {
            filters.invSearch = "";
            filters.invCategory = "";
            filters.invSort = "BEST";
            filters.invAvailableOnly = false;
            filters.invNegotiableOnly = false;
            sInput.value = "";
            cSelect.value = "";
            sortSelect.value = "BEST";
            availChk.checked = false;
            negChk.checked = false;
            paintInventory();
        });
        paintInventory();
    }

    // ------------------------------------------------------------------
    // MODAL: PRODUCT DETAIL & INQUIRY
    // ------------------------------------------------------------------
    function openProductModal(prod, seller) {
        const reallyInStock = prod.is_available && (Number(prod.stock_quantity) || 0) > 0;
        els.modalTitle.textContent = prod.name || "Product";
        els.modalSubtitle.textContent = [prod.seller_business_name || (seller && seller.business_name), prod.shop_number ? "Shop " + prod.shop_number : ""].filter(Boolean).join(" • ");
        clearNode(els.modalBody);

        const priceSec = el("div", "modal-section");
        priceSec.appendChild(el("div", "price-tag", formatNaira(prod.price_ngn) + " / " + (prod.unit_label || "unit")));
        const badges = el("div", "tag-row");
        badges.appendChild(el("span", reallyInStock ? "chip" : "chip danger", reallyInStock ? "In Stock • Qty: " + (prod.stock_quantity || 0) : "Out of Stock"));
        badges.appendChild(el("span", prod.is_negotiable ? "chip brass" : "chip neutral", prod.is_negotiable ? "Negotiable Price" : "Fixed Price"));
        if ((prod.min_order_quantity || 1) > 1) badges.appendChild(el("span", "chip neutral", "Min Order: " + prod.min_order_quantity));
        priceSec.appendChild(badges);
        if (prod.description) priceSec.appendChild(el("p", "meta-line", prod.description));
        els.modalBody.appendChild(priceSec);

        const detailsSec = el("div", "modal-section");
        detailsSec.appendChild(el("strong", "", "Product & Shop Details"));
        const locSource = hasValidCoords(prod) ? prod : (hasValidCoords(seller) ? seller : null);
        const modalDistKm = locSource ? distanceToItemKm(locSource) : null;
        [
            ["Category", prod.category],
            ["Brand / Spec", prod.brand_or_spec],
            ["SKU / Shelf Code", prod.sku_code],
            ["Shop / Business", prod.seller_business_name || (seller && seller.business_name)],
            ["Shop / Suite #", prod.shop_number || (seller && seller.shop_number)],
            ["Attendant", prod.attendant_name || (seller && seller.attendant_name)],
            ["Location", formatLocation(prod.state || (seller && seller.state), prod.lga || (seller && seller.lga), prod.market_or_plaza || (seller && seller.market_or_plaza))],
            ["Address", prod.business_address || (seller && seller.business_address)],
            ["Distance from You", modalDistKm !== null ? formatDistance(modalDistKm) : ""],
            ["GPS Coordinates", locSource ? formatCoords(locSource.latitude, locSource.longitude) : ""],
            ["Primary Phone", prod.business_phone || (seller && seller.business_phone)],
            ["Extra Numbers", prod.contact_numbers || (seller && seller.contact_numbers)],
            ["Email", prod.contact_email || (seller && seller.contact_email)],
            ["Last Updated", formatDate(prod.updated_at)]
        ].forEach(([k, v]) => {
            if (!v) return;
            const row = el("p", "meta-line");
            row.appendChild(el("strong", "", k + ": "));
            row.appendChild(document.createTextNode(v));
            detailsSec.appendChild(row);
        });
        els.modalBody.appendChild(detailsSec);

        const actionsSec = el("div", "modal-section");
        const rateRow = el("div", "tag-row");
        rateRow.appendChild(buildRatingChip(prod.product_avg_rating, prod.product_rating_count, { emptyText: "☆ No material ratings yet" }));
        rateRow.appendChild(buildRatingChip(prod.seller_avg_rating || (seller && seller.avg_rating), prod.seller_rating_count || (seller && seller.rating_count), { suffix: "(Shop)", emptyText: "☆ No shop ratings yet" }));
        actionsSec.appendChild(rateRow);

        const btnRow = el("div", "card-actions");
        btnRow.style.borderTop = "none";
        btnRow.style.paddingTop = "4px";
        const rateMatBtn = el("button", "btn btn-rate", "★ Rate Material");
        rateMatBtn.type = "button";
        rateMatBtn.addEventListener("click", () => {
            openRatingModal({
                targetType: "PRODUCT",
                targetId: prod.product_uid,
                title: prod.name || "Product",
                subtitle: [prod.seller_business_name || (seller && seller.business_name), formatNaira(prod.price_ngn) + " / " + (prod.unit_label || "unit")].filter(Boolean).join(" • "),
                avg: prod.product_avg_rating,
                count: prod.product_rating_count
            });
        });
        btnRow.appendChild(rateMatBtn);
        if (prod.seller_user_id || (seller && seller.id)) {
            const rateSellerBtn = el("button", "btn btn-rate", "★ Rate Shop");
            rateSellerBtn.type = "button";
            rateSellerBtn.addEventListener("click", () => {
                openRatingModal({
                    targetType: "SELLER",
                    targetId: prod.seller_user_id || seller.id,
                    title: prod.seller_business_name || (seller && seller.business_name) || "Shop",
                    subtitle: [prod.shop_number ? "Shop " + prod.shop_number : "", formatLocation(prod.state || (seller && seller.state), prod.lga || (seller && seller.lga), prod.market_or_plaza || (seller && seller.market_or_plaza))].filter(Boolean).join(" • "),
                    avg: prod.seller_avg_rating || (seller && seller.avg_rating),
                    count: prod.seller_rating_count || (seller && seller.rating_count)
                });
            });
            btnRow.appendChild(rateSellerBtn);
        }
        appendActionButtons(
            btnRow,
            prod.business_phone || (seller && seller.business_phone),
            prod.contact_numbers || (seller && seller.contact_numbers),
            prod.contact_email || (seller && seller.contact_email),
            prod.name + " (" + formatNaira(prod.price_ngn) + "/" + (prod.unit_label || "unit") + ") at " + (prod.seller_business_name || (seller && seller.business_name) || "your shop"),
            false,
            prod.whatsapp_number || (seller && seller.whatsapp_number)
        );
        if (locSource) {
            appendExternalMapLinks(btnRow, locSource.latitude, locSource.longitude, false);
        }
        actionsSec.appendChild(btnRow);
        els.modalBody.appendChild(actionsSec);

        lastDetailModalFocus = document.activeElement;
        els.detailModal.hidden = false;
        focusModalClose(els.closeModalBtn);
    }

    function closeModal() {
        els.detailModal.hidden = true;
        if (lastDetailModalFocus && typeof lastDetailModalFocus.focus === "function") {
            lastDetailModalFocus.focus();
        }
        lastDetailModalFocus = null;
    }

    function openSimpleModal(title, subtitle, builderFn) {
        lastDetailModalFocus = document.activeElement;
        els.modalTitle.textContent = String(title || "");
        els.modalSubtitle.textContent = String(subtitle || "");
        clearNode(els.modalBody);
        if (typeof builderFn === "function") builderFn(els.modalBody, closeModal);
        els.detailModal.hidden = false;
        focusModalClose(els.closeModalBtn);
    }

    function updateAuthUi(session) {
        const s = session !== undefined
            ? session
            : (window.QR_PORTAL && typeof window.QR_PORTAL.getSession === "function" ? window.QR_PORTAL.getSession() : null);
        const signedIn = Boolean(s && s.user);
        const label = signedIn ? window.QR_PORTAL.roleShortLabel(s.user.role) : "Sign In";
        if (els.accountNavLabel) els.accountNavLabel.textContent = label;
        if (els.accountNavBtn) {
            els.accountNavBtn.classList.toggle("signed-in", signedIn);
        }
        if (els.mbnAccountLabel) els.mbnAccountLabel.textContent = label;
    }

    function updateMobileBottomNav() {
        if (!els.mobileBottomNav) return;
        let activeTab = "home";
        if (route.view.startsWith("service-") || route.view === "provider-detail") {
            activeTab = "service";
        } else if (route.view.startsWith("market-") || route.view === "shop-inventory") {
            activeTab = "materials";
        } else if (route.view === "login" || route.view === "portal") {
            activeTab = "account";
        }
        els.mobileBottomNav.querySelectorAll(".mbn-item").forEach((btn) => {
            btn.classList.toggle("active", btn.getAttribute("data-nav") === activeTab);
        });
    }

    function getPortalContext() {
        return {
            isConfigured,
            callRpc,
            getSession: () => (window.QR_PORTAL && typeof window.QR_PORTAL.getSession === "function" ? window.QR_PORTAL.getSession() : null),
            getDeviceId: () => data.deviceId || getOrCreateDeviceId(),
            toWhatsAppHref,
            toTelHref,
            getAdminContact: () => getAdminNumbers(),
            onAdminContactUpdated: (settings) => {
                if (!settings) return;
                data.adminContact = {
                    phone: String(settings.owner_contact_phone || cfg.ADMIN_PHONE || "").trim(),
                    whatsapp: String(settings.owner_whatsapp_number || cfg.ADMIN_WHATSAPP || "").trim(),
                    loaded: true
                };
                updateFooterAdminContact();
            },
            navigate,
            render,
            refreshDirectory: loadAllProviders,
            openSimpleModal,
            onAuthChanged: (session) => {
                updateAuthUi(session);
            }
        };
    }

    function updateOfflineBanner() {
        if (!els.offlineBanner) return;
        els.offlineBanner.hidden = navigator.onLine !== false;
    }

    function setupPwa() {
        const DISMISS_KEY = "sitesabi_pwa_install_dismissed_v1";
        let installPopupTimer = null;

        function isStandaloneInstalled() {
            try {
                if (window.matchMedia && window.matchMedia("(display-mode: standalone)").matches) return true;
                if (window.navigator && window.navigator.standalone === true) return true;
            } catch (_e) {
                // ignore
            }
            return false;
        }

        function isDismissed() {
            try {
                return window.sessionStorage.getItem(DISMISS_KEY) === "1";
            } catch (_e) {
                return false;
            }
        }

        function markDismissed() {
            try {
                window.sessionStorage.setItem(DISMISS_KEY, "1");
            } catch (_e) {
                // ignore
            }
        }

        function hideInstallPopup() {
            if (installPopupTimer) {
                clearTimeout(installPopupTimer);
                installPopupTimer = null;
            }
            if (els.pwaInstallPopup) {
                els.pwaInstallPopup.classList.remove("is-visible");
                els.pwaInstallPopup.hidden = true;
            }
        }

        function showInstallPopup(mode) {
            if (!els.pwaInstallPopup || isStandaloneInstalled() || isDismissed()) return;
            if (mode === "ios") {
                if (els.pwaInstallDesc) {
                    els.pwaInstallDesc.textContent = "On iPhone/iPad: tap Share in Safari, then choose Add to Home Screen for instant app access.";
                }
                if (els.pwaInstallNowBtn) els.pwaInstallNowBtn.hidden = true;
                if (els.pwaInstallLaterBtn) els.pwaInstallLaterBtn.textContent = "Got it";
            } else {
                if (els.pwaInstallDesc) {
                    els.pwaInstallDesc.textContent = "Fast offline access to Service Space, Materials Market & live Nigerian prices.";
                }
                if (els.pwaInstallNowBtn) els.pwaInstallNowBtn.hidden = false;
                if (els.pwaInstallLaterBtn) els.pwaInstallLaterBtn.textContent = "Not now";
            }
            els.pwaInstallPopup.hidden = false;
            window.requestAnimationFrame(() => {
                if (els.pwaInstallPopup) els.pwaInstallPopup.classList.add("is-visible");
            });
        }

        window.addEventListener("beforeinstallprompt", (e) => {
            e.preventDefault();
            deferredInstallPrompt = e;
            if (isStandaloneInstalled() || isDismissed()) return;
            if (installPopupTimer) clearTimeout(installPopupTimer);
            installPopupTimer = setTimeout(() => showInstallPopup("prompt"), 1200);
        });

        window.addEventListener("appinstalled", () => {
            deferredInstallPrompt = null;
            hideInstallPopup();
        });

        if (els.pwaInstallNowBtn) {
            els.pwaInstallNowBtn.addEventListener("click", async () => {
                if (!deferredInstallPrompt) {
                    hideInstallPopup();
                    return;
                }
                const promptEvent = deferredInstallPrompt;
                deferredInstallPrompt = null;
                try {
                    promptEvent.prompt();
                    const choice = await promptEvent.userChoice;
                    if (choice && choice.outcome !== "accepted") {
                        markDismissed();
                    }
                } catch (_e) {
                    markDismissed();
                }
                hideInstallPopup();
            });
        }

        if (els.pwaInstallLaterBtn) {
            els.pwaInstallLaterBtn.addEventListener("click", () => {
                markDismissed();
                hideInstallPopup();
            });
        }

        if (els.pwaInstallDismissBtn) {
            els.pwaInstallDismissBtn.addEventListener("click", () => {
                markDismissed();
                hideInstallPopup();
            });
        }

        // iOS Safari compatibility hint (no beforeinstallprompt support on WebKit).
        const ua = String(window.navigator.userAgent || "");
        const isIos = /iPad|iPhone|iPod/.test(ua);
        const isSafari = /Safari/.test(ua) && !/CriOS|FxiOS|EdgiOS|OPiOS/.test(ua);
        if (isIos && isSafari && !isStandaloneInstalled() && !isDismissed()) {
            installPopupTimer = setTimeout(() => showInstallPopup("ios"), 2200);
        }

        window.addEventListener("online", updateOfflineBanner);
        window.addEventListener("offline", updateOfflineBanner);
        updateOfflineBanner();

        if ("serviceWorker" in navigator) {
            const isLocal = window.location.hostname === "localhost" || window.location.hostname === "127.0.0.1";
            if (window.location.protocol === "https:" || isLocal) {
                navigator.serviceWorker.register("./sw.js").catch(() => {
                    // ignore SW registration failure in restricted environments
                });
            }
        }
    }

    function updateDocumentTitle() {
        const titles = {
            home: "SiteSabi — Nigerian Construction Artisans, Engineers & Building Materials Market",
            about: "About SiteSabi — Mission, Founder & Investor Vision",
            plans: "Plans & Pricing — 1-Month Free Trial | SiteSabi",
            adverts: "Advertise With Us — Targeted State, LGA & Vertical Ads | SiteSabi",
            "service-verticals": "Service Space — Verified Artisans & Engineers | SiteSabi",
            "service-providers": "Browse Service Providers | SiteSabi",
            "provider-detail": "Provider Profile | SiteSabi",
            "market-categories": "Materials Market — Live Nigerian Building Material Prices | SiteSabi",
            "market-shops": "Material Shops | SiteSabi",
            "shop-inventory": "Shop Inventory | SiteSabi",
            login: "Sign In — SiteSabi Portal",
            portal: "Account Portal — SiteSabi"
        };
        document.title = titles[route.view] || titles.home;
    }

    function updateHeaderActiveStates() {
        if (els.headerAboutBtn) {
            const onAbout = route.view === "about";
            els.headerAboutBtn.classList.toggle("is-active", onAbout);
            if (onAbout) els.headerAboutBtn.setAttribute("aria-current", "page");
            else els.headerAboutBtn.removeAttribute("aria-current");
        }
    }

    function performRender() {
        destroyActiveMaps();
        renderNavChrome();
        updateAuthUi();
        updateHeaderActiveStates();
        updateMobileBottomNav();
        updateDocumentTitle();
        clearNode(els.viewRoot);

        if (bootHydrating && isConfigured()) {
            els.viewRoot.classList.remove("ui-reveal-ready");
            els.viewRoot.setAttribute("aria-busy", "true");
            els.viewRoot.appendChild(buildBootStageSkeleton());
            return;
        }
        els.viewRoot.removeAttribute("aria-busy");

        const nonBlockingViews = new Set(["home", "service-verticals", "market-categories", "about", "plans", "adverts", "login", "portal"]);
        if (data.loading && !nonBlockingViews.has(route.view)) {
            els.viewRoot.appendChild(buildSkeletonLoader("directory", 4, "Loading live directory listings…"));
            return;
        }

        switch (route.view) {
            case "service-verticals": renderServiceVerticals(); break;
            case "service-providers": renderServiceProviders(); break;
            case "provider-detail": renderProviderDetail(); break;
            case "market-states":
            case "market-markets":
            case "market-categories": renderMarketCategories(); break;
            case "market-shops": renderMarketShops(); break;
            case "shop-inventory": renderShopInventory(); break;
            case "login":
                if (window.QR_PORTAL) window.QR_PORTAL.renderLoginView(els.viewRoot, getPortalContext());
                else renderHome();
                break;
            case "portal":
                if (window.QR_PORTAL) window.QR_PORTAL.renderDashboardView(els.viewRoot, getPortalContext());
                else renderHome();
                break;
            case "about":
                if (window.SITESABI_GROWTH) window.SITESABI_GROWTH.renderAboutView(els.viewRoot, getPortalContext());
                else renderHome();
                break;
            case "plans":
                if (window.SITESABI_GROWTH) window.SITESABI_GROWTH.renderPlansView(els.viewRoot, getPortalContext());
                else renderHome();
                break;
            case "adverts":
                if (window.SITESABI_GROWTH) window.SITESABI_GROWTH.renderAdvertsView(els.viewRoot, getPortalContext());
                else renderHome();
                break;
            case "home":
            default: renderHome(); break;
        }

        if (pendingSoftReveal) {
            pendingSoftReveal = false;
            els.viewRoot.classList.remove("ui-reveal-ready");
            if (typeof window.requestAnimationFrame === "function") {
                window.requestAnimationFrame(() => {
                    els.viewRoot.classList.add("ui-reveal-ready");
                });
            } else {
                els.viewRoot.classList.add("ui-reveal-ready");
            }
        }
    }

    function render() {
        const prefersReduced = window.matchMedia && window.matchMedia("(prefers-reduced-motion: reduce)").matches;
        if (!bootHydrating && !pendingSoftReveal && !prefersReduced && typeof document.startViewTransition === "function") {
            try {
                document.startViewTransition(() => performRender());
                return;
            } catch (_e) {
                // fallback to instant render
            }
        }
        performRender();
    }

    function wireEvents() {
        els.brandHomeBtn.addEventListener("click", () => {
            navigate({ view: "home", vertical: "", providerId: "", stateName: "", lga: "", market: MARKET_ALL, category: CAT_ALL, sellerId: "" });
        });
        if (els.headerAboutBtn) {
            els.headerAboutBtn.addEventListener("click", () => {
                navigate({ view: "about" });
            });
        }
        if (els.ratingProfileBtn) {
            els.ratingProfileBtn.addEventListener("click", openRatingProfileModal);
        }
        if (els.accountNavBtn) {
            els.accountNavBtn.addEventListener("click", () => {
                const signedIn = window.QR_PORTAL && window.QR_PORTAL.isLoggedIn();
                navigate({ view: signedIn ? "portal" : "login" });
            });
        }
        if (els.mobileBottomNav) {
            els.mobileBottomNav.querySelectorAll(".mbn-item").forEach((btn) => {
                btn.addEventListener("click", () => {
                    const target = btn.getAttribute("data-nav");
                    if (target === "home") {
                        navigate({ view: "home", vertical: "", providerId: "", stateName: "", lga: "", market: MARKET_ALL, category: CAT_ALL, sellerId: "" });
                    } else if (target === "service") {
                        navigate({ view: "service-verticals", vertical: "", providerId: "" });
                    } else if (target === "materials") {
                        navigate({ view: "market-categories", category: CAT_ALL, sellerId: "" });
                    } else if (target === "account") {
                        const signedIn = window.QR_PORTAL && window.QR_PORTAL.isLoggedIn();
                        navigate({ view: signedIn ? "portal" : "login" });
                    }
                });
            });
        }
        els.backBtn.addEventListener("click", goBack);
        els.refreshBtn.addEventListener("click", async () => {
            const refreshTasks = [
                loadAllProviders({ silent: true }),
                loadActiveAdverts({ silent: true }),
                loadFlashDeals({ silent: true }),
                loadDirectoryLocations({ silent: true })
            ];
            if (route.view === "shop-inventory" && route.sellerId) {
                refreshTasks.push(loadShopInventory(route.sellerId, { silent: true }));
            }
            await Promise.allSettled(refreshTasks);
            updateConnectionPill();
            pendingSoftReveal = true;
            render();
        });
        els.closeModalBtn.addEventListener("click", closeModal);
        els.detailModal.addEventListener("click", (e) => {
            if (e.target === els.detailModal) closeModal();
        });
        if (els.closeRatingModalBtn) {
            els.closeRatingModalBtn.addEventListener("click", closeRatingModal);
        }
        if (els.ratingModal) {
            els.ratingModal.addEventListener("click", (e) => {
                if (e.target === els.ratingModal) closeRatingModal();
            });
        }
        document.addEventListener("keydown", (e) => {
            const keyLower = (e.key || "").toLowerCase();
            if ((e.metaKey || e.ctrlKey) && keyLower === "k") {
                e.preventDefault();
                if (cmdPaletteState.open) closeCommandPalette();
                else openCommandPalette();
                return;
            }
            if (e.key === "/" && !e.metaKey && !e.ctrlKey && !e.altKey && !cmdPaletteState.open) {
                const tag = (e.target && e.target.tagName) ? e.target.tagName.toUpperCase() : "";
                const editable = Boolean(e.target && e.target.isContentEditable);
                const otherModalOpen = (els.ratingModal && !els.ratingModal.hidden) || (els.detailModal && !els.detailModal.hidden);
                if (tag !== "INPUT" && tag !== "TEXTAREA" && tag !== "SELECT" && !editable && !otherModalOpen) {
                    e.preventDefault();
                    openCommandPalette();
                    return;
                }
            }
            if (e.key === "Tab" && window.SITESABI_SAFE && typeof window.SITESABI_SAFE.trapFocus === "function") {
                if (cmdPaletteState.open) {
                    window.SITESABI_SAFE.trapFocus(cmdPaletteState.backdrop, e);
                    return;
                }
                if (els.ratingModal && !els.ratingModal.hidden) {
                    window.SITESABI_SAFE.trapFocus(els.ratingModal, e);
                    return;
                }
                if (els.detailModal && !els.detailModal.hidden) {
                    window.SITESABI_SAFE.trapFocus(els.detailModal, e);
                    return;
                }
            }
            if (e.key !== "Escape") return;
            if (cmdPaletteState.open) {
                closeCommandPalette();
            } else if (els.ratingModal && !els.ratingModal.hidden) {
                closeRatingModal();
            } else if (!els.detailModal.hidden) {
                closeModal();
            }
        });
        window.addEventListener("popstate", () => {
            readUrlState();
            if (route.view === "shop-inventory" && route.sellerId) {
                loadShopInventory(route.sellerId);
            }
            render();
        });
    }

    function init() {
        if (cfg.APP_DOWNLOAD_NOTE) {
            els.footerNote.textContent = String(cfg.APP_DOWNLOAD_NOTE);
        }
        data.deviceId = getOrCreateDeviceId();
        data.raterName = getSavedRaterName();
        updateRatingProfilePill();
        updateAuthUi();
        updateFooterAdminContact();
        readUrlState();
        wireEvents();
        setupPwa();

        if (!isConfigured()) {
            bootHydrating = false;
            data.loaded = true;
            updateConnectionPill();
            pendingSoftReveal = true;
            render();
            return;
        }

        // Zero-twitch coordinated async hydration: hold calm blueprint stage until all startup RPCs settle
        bootHydrating = true;
        render();

        let bootFinished = false;
        const finishBootHydration = () => {
            if (bootFinished) return;
            bootFinished = true;
            if (bootSafetyTimer) {
                window.clearTimeout(bootSafetyTimer);
                bootSafetyTimer = null;
            }
            bootHydrating = false;
            updateRatingProfilePill();
            updateFooterAdminContact();
            updateConnectionPill();
            pendingSoftReveal = true;
            render();
        };

        bootSafetyTimer = window.setTimeout(finishBootHydration, 4500);

        const startupTasks = [
            syncDeviceRaterProfile(),
            loadAdminContact({ silent: true }),
            loadActiveAdverts({ silent: true }),
            loadFlashDeals({ silent: true }),
            loadDirectoryLocations({ silent: true }),
            loadAllProviders({ silent: true }).then(() => {
                if (route.view === "shop-inventory" && route.sellerId) {
                    return loadShopInventory(route.sellerId, { silent: true });
                }
                return undefined;
            })
        ];

        Promise.allSettled(startupTasks).then(finishBootHydration, finishBootHydration);
    }

    // =========================================================================
    // QUICK JUMP COMMAND PALETTE (Ctrl+K / Cmd+K / /)
    // Inspired by shadcn-ui/ui <Command />, twentyhq/twenty & calcom/cal.com.
    // Built exclusively with safe DOM APIs (zero innerHTML).
    // =========================================================================
    const cmdPaletteState = {
        open: false,
        activeIndex: 0,
        items: [],
        backdrop: null,
        input: null,
        list: null,
        countBadge: null,
        lastFocus: null
    };

    function buildCommandPaletteEntries() {
        const signedIn = window.QR_PORTAL && window.QR_PORTAL.isLoggedIn();
        const entries = [
            {
                id: "ws-services",
                group: "WORKSPACES & ACTIONS",
                title: "Service Space",
                subtitle: "Verified artisans & site engineers by GPS & ratings",
                badge: "Directory",
                keywords: "artisan engineer hire pro electrical plumbing solar pop masonry",
                action: () => navigate({ view: "service-verticals", vertical: "", providerId: "" })
            },
            {
                id: "ws-materials",
                group: "WORKSPACES & ACTIONS",
                title: "Materials Market",
                subtitle: "Compare live shop prices by State, LGA & plaza",
                badge: "Live Prices",
                keywords: "shop cement rod price market plaza buy materials",
                action: () => navigate({ view: "market-categories", category: CAT_ALL, sellerId: "" })
            },
            {
                id: "ws-tools",
                group: "WORKSPACES & ACTIONS",
                title: "Tools for Lease & Sale",
                subtitle: "Peer-to-peer drills, generators, scaffolds & survey gear",
                badge: "Exchange",
                keywords: "rent lease hire tool generator drill scaffold equipment",
                action: () => openToolMarketModal()
            },
            {
                id: "ws-plans",
                group: "WORKSPACES & ACTIONS",
                title: "Plans & Pricing",
                subtitle: "1-month free Pro trial, then Forever Free",
                badge: "From ₦0",
                keywords: "pricing subscription plan trial free pro upgrade",
                action: () => navigate({ view: "plans" })
            },
            {
                id: "ws-adverts",
                group: "WORKSPACES & ACTIONS",
                title: "Advertise With SiteSabi",
                subtitle: "Target guests, clients, pros & shops by State & LGA",
                badge: "Adverts",
                keywords: "ads advert sponsor banner promote campaign reach",
                action: () => navigate({ view: "adverts" })
            },
            {
                id: "ws-about",
                group: "WORKSPACES & ACTIONS",
                title: "About SiteSabi",
                subtitle: "Founder mhyusuf, mission & Nigeria-wide coverage",
                badge: "Vision",
                keywords: "about founder mhyusuf mission investor vision sitesabi",
                action: () => navigate({ view: "about" })
            },
            {
                id: "ws-account",
                group: "WORKSPACES & ACTIONS",
                title: signedIn ? "Open Account Portal" : "Sign In / Portal",
                subtitle: signedIn ? "Manage listings, quotations & price lists" : "Admin, Seller, Artisan & Engineer workspace",
                badge: signedIn ? "Portal" : "Account",
                keywords: "login sign in account portal seller quote price list",
                action: () => navigate({ view: signedIn ? "portal" : "login" })
            },
            {
                id: "ws-rate-name",
                group: "WORKSPACES & ACTIONS",
                title: "Set Guest Rating Name",
                subtitle: "Manage your display name & device ID for reviews",
                badge: "Guest ID",
                keywords: "rate name guest review rating profile device id",
                action: () => openRatingProfileModal()
            }
        ];

        (ref.TRADE_VERTICALS || []).forEach((t) => {
            entries.push({
                id: "tr-" + t.key,
                group: "TRADE VERTICALS (" + ref.TRADE_VERTICALS.length + ")",
                title: t.label,
                subtitle: "Browse " + t.label + " pros & site engineers",
                badge: "Trade",
                keywords: t.key + " " + t.label + " service artisan engineer",
                action: () => navigate({ view: "service-providers", vertical: t.key, providerId: "" })
            });
        });

        (ref.PRODUCT_CATEGORIES || []).forEach((cat) => {
            entries.push({
                id: "cat-" + cat,
                group: "MATERIAL CATEGORIES (" + ref.PRODUCT_CATEGORIES.length + ")",
                title: cat,
                subtitle: "Compare shops stocking " + cat,
                badge: "Category",
                keywords: cat + " materials shop price buy",
                action: () => navigate({ view: "market-shops", category: cat, sellerId: "" })
            });
        });

        (data.pros || []).slice(0, 60).forEach((p) => {
            const label = p.business_name || p.full_name || "Service Provider";
            const loc = [p.lga, p.state].filter(Boolean).join(", ");
            entries.push({
                id: "pro-" + p.id,
                group: "LIVE PROS & ENGINEERS",
                title: label,
                subtitle: loc || "Verified Service Space provider",
                badge: p.role === "SITE_ENGINEER" ? "Engineer" : "Artisan",
                keywords: [label, p.full_name, p.state, p.lga, p.market_or_plaza, p.primary_trade].filter(Boolean).join(" "),
                action: () => navigate({ view: "provider-detail", providerId: String(p.id) })
            });
        });

        (data.sellers || []).slice(0, 60).forEach((s) => {
            const label = s.business_name || s.full_name || "Material Shop";
            const loc = [s.market_or_plaza, s.lga, s.state].filter(Boolean).join(" • ");
            entries.push({
                id: "shop-" + s.id,
                group: "LIVE MATERIAL SHOPS",
                title: label,
                subtitle: loc || "Verified Materials Market shop",
                badge: (Number(s.product_count) > 0 ? Number(s.product_count) + " items" : "Shop"),
                keywords: [label, s.full_name, s.state, s.lga, s.market_or_plaza].filter(Boolean).join(" "),
                action: () => navigate({ view: "shop-inventory", sellerId: String(s.id) })
            });
        });

        return entries;
    }

    function ensureCommandPaletteDom() {
        if (cmdPaletteState.backdrop) return;
        const backdrop = el("div", "cmd-backdrop");
        backdrop.id = "commandPalette";
        backdrop.setAttribute("role", "dialog");
        backdrop.setAttribute("aria-modal", "true");
        backdrop.setAttribute("aria-label", "Quick jump command palette");
        backdrop.hidden = true;

        const dialog = el("div", "cmd-dialog");

        const head = el("div", "cmd-head");
        const iconSpan = el("span", "cmd-search-icon");
        iconSpan.appendChild(makeIcon("search", 18) || document.createTextNode("⌕"));
        head.appendChild(iconSpan);

        const input = document.createElement("input");
        input.type = "search";
        input.className = "cmd-search-input";
        input.placeholder = "Jump to trades, material categories, tools, or shops…";
        input.setAttribute("aria-label", "Search SiteSabi quick jump");
        input.setAttribute("autocomplete", "off");
        head.appendChild(input);

        const countBadge = el("span", "cmd-count-badge", "0");
        head.appendChild(countBadge);

        const escBtn = el("button", "cmd-esc-btn", "ESC");
        escBtn.type = "button";
        escBtn.setAttribute("aria-label", "Close quick jump");
        escBtn.addEventListener("click", closeCommandPalette);
        head.appendChild(escBtn);

        dialog.appendChild(head);

        const list = el("div", "cmd-list");
        list.setAttribute("role", "listbox");
        list.setAttribute("aria-label", "Quick jump results");
        dialog.appendChild(list);

        const foot = el("div", "cmd-foot");
        const hints = el("div", "cmd-foot-hints");
        hints.appendChild(el("span", "cmd-foot-hint", "↑↓ Navigate"));
        hints.appendChild(el("span", "cmd-foot-hint", "↵ Open"));
        hints.appendChild(el("span", "cmd-foot-hint", "ESC Close"));
        foot.appendChild(hints);
        foot.appendChild(el("span", "cmd-foot-mode", navigator.onLine ? "Live + Offline Ready" : "Offline Cache Ready"));
        dialog.appendChild(foot);

        backdrop.appendChild(dialog);
        backdrop.addEventListener("click", (ev) => {
            if (ev.target === backdrop) closeCommandPalette();
        });

        input.addEventListener("input", () => {
            const safeVal = window.SITESABI_SAFE && typeof window.SITESABI_SAFE.sanitizeText === "function"
                ? window.SITESABI_SAFE.sanitizeText(input.value, 80)
                : input.value;
            if (safeVal !== input.value) input.value = safeVal;
            cmdPaletteState.activeIndex = 0;
            renderCommandPaletteList(safeVal);
        });

        input.addEventListener("keydown", (ev) => {
            const total = cmdPaletteState.items.length;
            if (ev.key === "ArrowDown") {
                ev.preventDefault();
                if (total > 0) {
                    cmdPaletteState.activeIndex = (cmdPaletteState.activeIndex + 1) % total;
                    updateCommandPaletteActiveItem();
                }
            } else if (ev.key === "ArrowUp") {
                ev.preventDefault();
                if (total > 0) {
                    cmdPaletteState.activeIndex = (cmdPaletteState.activeIndex - 1 + total) % total;
                    updateCommandPaletteActiveItem();
                }
            } else if (ev.key === "Enter") {
                ev.preventDefault();
                const active = cmdPaletteState.items[cmdPaletteState.activeIndex];
                if (active && typeof active.action === "function") {
                    closeCommandPalette();
                    active.action();
                }
            }
        });

        document.body.appendChild(backdrop);
        cmdPaletteState.backdrop = backdrop;
        cmdPaletteState.input = input;
        cmdPaletteState.list = list;
        cmdPaletteState.countBadge = countBadge;
    }

    function updateCommandPaletteActiveItem() {
        if (!cmdPaletteState.list) return;
        const rows = cmdPaletteState.list.querySelectorAll(".cmd-item");
        rows.forEach((row, idx) => {
            const isActive = idx === cmdPaletteState.activeIndex;
            row.classList.toggle("is-active", isActive);
            row.setAttribute("aria-selected", isActive ? "true" : "false");
            if (isActive && typeof row.scrollIntoView === "function") {
                row.scrollIntoView({ block: "nearest" });
            }
        });
    }

    function renderCommandPaletteList(rawQuery) {
        if (!cmdPaletteState.list) return;
        clearNode(cmdPaletteState.list);
        const needle = String(rawQuery || "").trim().toLowerCase();
        const all = buildCommandPaletteEntries();
        const filtered = needle
            ? all.filter((item) =>
                (item.title || "").toLowerCase().includes(needle) ||
                (item.subtitle || "").toLowerCase().includes(needle) ||
                (item.badge || "").toLowerCase().includes(needle) ||
                (item.keywords || "").toLowerCase().includes(needle)
            )
            : all.filter((item) => item.group !== "LIVE PROS & ENGINEERS" && item.group !== "LIVE MATERIAL SHOPS").slice(0, 26);

        cmdPaletteState.items = filtered;
        if (cmdPaletteState.activeIndex >= filtered.length) cmdPaletteState.activeIndex = 0;
        if (cmdPaletteState.countBadge) {
            cmdPaletteState.countBadge.textContent = filtered.length + (filtered.length === 1 ? " match" : " matches");
        }

        if (filtered.length === 0) {
            const empty = el("div", "cmd-empty");
            empty.appendChild(el("strong", "", "No quick-jump matches for \"" + String(rawQuery || "").trim() + "\""));
            empty.appendChild(el("p", "", "Try \"cement\", \"electrical\", \"tools\", \"plans\", or a State name."));
            cmdPaletteState.list.appendChild(empty);
            return;
        }

        const groups = new Map();
        filtered.forEach((item) => {
            if (!groups.has(item.group)) groups.set(item.group, []);
            groups.get(item.group).push(item);
        });

        let runningIdx = 0;
        groups.forEach((groupItems, groupLabel) => {
            cmdPaletteState.list.appendChild(el("div", "cmd-group-label", groupLabel));
            groupItems.forEach((item) => {
                const idx = runningIdx++;
                const row = el("button", "cmd-item" + (idx === cmdPaletteState.activeIndex ? " is-active" : ""));
                row.type = "button";
                row.setAttribute("role", "option");
                row.setAttribute("aria-selected", idx === cmdPaletteState.activeIndex ? "true" : "false");

                const copy = el("span", "cmd-item-copy");
                copy.appendChild(el("span", "cmd-item-title", item.title));
                copy.appendChild(el("span", "cmd-item-sub", item.subtitle));
                row.appendChild(copy);

                row.appendChild(el("span", "cmd-item-badge", item.badge));
                row.addEventListener("mouseenter", () => {
                    cmdPaletteState.activeIndex = idx;
                    updateCommandPaletteActiveItem();
                });
                row.addEventListener("click", () => {
                    closeCommandPalette();
                    item.action();
                });
                cmdPaletteState.list.appendChild(row);
            });
        });
    }

    function openCommandPalette() {
        ensureCommandPaletteDom();
        cmdPaletteState.lastFocus = document.activeElement;
        cmdPaletteState.open = true;
        cmdPaletteState.activeIndex = 0;
        cmdPaletteState.backdrop.hidden = false;
        cmdPaletteState.input.value = "";
        renderCommandPaletteList("");
        document.body.classList.add("cmd-open");
        window.requestAnimationFrame(() => {
            if (cmdPaletteState.input) cmdPaletteState.input.focus();
        });
    }

    function closeCommandPalette() {
        if (!cmdPaletteState.backdrop) return;
        cmdPaletteState.open = false;
        cmdPaletteState.backdrop.hidden = true;
        document.body.classList.remove("cmd-open");
        if (cmdPaletteState.lastFocus && typeof cmdPaletteState.lastFocus.focus === "function") {
            cmdPaletteState.lastFocus.focus();
        }
        cmdPaletteState.lastFocus = null;
    }

    init();
})();
