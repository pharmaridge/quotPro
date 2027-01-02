// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
/**
 * SiteSabi Web Account Portal
 * - Sign In page for Admin (Owner), Seller / Shop, Artisan, and Site Engineer
 * - Full schema-to-UI parity across all Supabase SECURITY DEFINER account,
 *   subscription governance, payment/rate settings, seller inventory, and
 *   profile/GPS RPCs.
 * - Zero innerHTML string interpolation (strict createElement / textContent)
 */
(function () {
    "use strict";

    const SESSION_KEY = "qr_portal_session";
    const DEFAULT_TRADES = [
        { key: "ALUMINUM", label: "Aluminum" },
        { key: "WELDING", label: "Welding" },
        { key: "BLOCKWORK", label: "Blockwork" },
        { key: "IRON_BENDING", label: "Iron Bending" },
        { key: "ROOFING_WOOD", label: "Roofing & Wood" },
        { key: "EXCAVATION_CONCRETE", label: "Excavation & Concrete" },
        { key: "PLASTERING", label: "Plastering" },
        { key: "PAINTING", label: "Painting" },
        { key: "CABINETRY_JOINERY", label: "Cabinetry & Joinery" },
        { key: "GLASS_CUBICLES", label: "Glass Cubicles" },
        { key: "ELECTRICAL", label: "Electrical" },
        { key: "PLUMBING", label: "Plumbing" },
        { key: "BOREHOLE_WATER", label: "Borehole & Water" },
        { key: "SOLAR", label: "Solar" },
        { key: "TILING", label: "Tiling" },
        { key: "POP", label: "P.O.P" },
        { key: "INTERLOCK", label: "Interlock" },
        { key: "LANDSCAPING", label: "Landscaping" },
        { key: "HVAC_AC", label: "HVAC / AC" },
        { key: "SECURITY_CCTV", label: "Security & CCTV" },
        { key: "SMART_ACCESS", label: "Smart Access" },
        { key: "SCAFFOLD_RENTAL", label: "Scaffold Rental" },
        { key: "ARCHITECTURE", label: "Architecture" },
        { key: "SITE_ENGINEERING", label: "Site Engineering" },
        { key: "SURVEY_GEOTECH", label: "Survey & Geotech" }
    ];
    const ALL_VERTICALS_CSV = DEFAULT_TRADES.map((t) => t.key).join(",");
    const LIMIT_PERIOD_OPTIONS = [
        ["ENTIRE_PLAN", "Entire Plan"],
        ["PER_WEEK", "Per Week (7 days)"],
        ["PER_MONTH", "Per Month (30 days)"],
        ["PER_YEAR", "Per Year (365 days)"],
        ["CUSTOM_DAYS", "Custom Days"]
    ];
    const RATE_TIME_UNIT_OPTIONS = [
        ["PER_DAY", "Per Day"],
        ["PER_WEEK", "Per Week (7 days)"],
        ["PER_MONTH", "Per Month (30 days)"],
        ["PER_YEAR", "Per Year (365 days)"],
        ["CUSTOM_DAYS", "Custom Days"]
    ];

    const state = {
        adminTab: "users", // users | create | adverts | owner
        adminUsers: [],
        adminUsersLoading: false,
        adminLoadedOnce: false,
        adminAdverts: [],
        adminAdvertsLoading: false,
        adminSearch: "",
        adminRoleFilter: "ALL",
        adminError: "",
        adminNotice: "",
        ownerSettings: null,
        ownerSettingsLoaded: false,
        ownerSettingsLoading: false,
        sellerTab: "inventory", // inventory | deals | profile | security
        sellerProducts: [],
        sellerLoading: false,
        sellerLoadedOnce: false,
        sellerDeals: [],
        sellerDealsLoadedOnce: false,
        sellerDealsLoading: false,
        sellerSearch: "",
        sellerError: "",
        sellerNotice: "",
        memberTab: "overview", // overview | alerts | tools | profile | security
        memberAlerts: [],
        memberPriceChanges: [],
        memberAlertsLoadedOnce: false,
        memberAlertsLoading: false,
        memberTools: [],
        memberToolsLoadedOnce: false,
        memberToolsLoading: false,
        memberError: "",
        memberNotice: ""
    };

    function isPlanActive(u) {
        if (!u) return false;
        if (String(u.role || "").toUpperCase() === "ADMIN") return true;
        if (!u.subscription_end) return false;
        const endMs = Date.parse(u.subscription_end);
        return Number.isFinite(endMs) && endMs > Date.now();
    }

    function hasFeaturedShopAccess(u) {
        if (!u) return false;
        const role = String(u.role || "").toUpperCase();
        if (role === "ADMIN") return true;
        const tier = String(u.plan_tier || "FREE").toUpperCase();
        return role === "SELLER" && (tier === "PAID" || tier === "PREMIUM");
    }

    function hasProOrTrialAccess(u) {
        if (!u) return false;
        const role = String(u.role || "").toUpperCase();
        if (role === "ADMIN") return true;
        const tier = String(u.plan_tier || "FREE").toUpperCase();
        if (tier === "PAID" || tier === "PREMIUM") return true;
        if ((role === "ARTISAN" || role === "SITE_ENGINEER") && u.subscription_start) {
            const startMs = Date.parse(u.subscription_start);
            if (Number.isFinite(startMs) && Date.now() < startMs + 30 * 86400000) return true;
        }
        return false;
    }

    function getMediaUploadLockReason(u) {
        if (!u) return "Sign in to upload images.";
        const role = String(u.role || "").toUpperCase();
        if (role === "ADMIN") return "";
        if (!isPlanActive(u)) {
            return "Subscription expired — you are on Forever Free (Freemium). Your DP stays visible (view-only) and sample photos stay blurred until renewal.";
        }
        const tier = String(u.plan_tier || "FREE").toUpperCase();
        if (tier === "PAID" || tier === "PREMIUM") return "";
        if (role === "SELLER") {
            return "Upgrade to Featured Shop to edit your display picture and upload unblurred shop/product/sample photos (Cloudflare R2).";
        }
        if (hasProOrTrialAccess(u)) return "";
        return "Your 1-month (30-day) free trial ended — you are on Forever Free (Freemium). Renew to edit your DP and unblur sample photos.";
    }

    function parseBulkPriceCsv(rawCsv) {
        const lines = String(rawCsv || "").split(/\r?\n/).map((l) => l.trim()).filter(Boolean);
        const out = [];
        for (let idx = 0; idx < lines.length && out.length < 200; idx++) {
            const cols = lines[idx].split(",").map((c) => c.trim().replace(/^"|"$/g, ""));
            if (!cols[0]) continue;
            const first = cols[0].toLowerCase();
            if (idx === 0 && (first === "name" || first === "product" || first === "item" || first === "material")) continue;
            const availRaw = String(cols[7] || "true").toLowerCase();
            const negRaw = String(cols[8] || "false").toLowerCase();
            out.push({
                name: cols[0],
                category: cols[1] || "General Building Materials",
                brand_or_spec: cols[2] || "",
                sku_code: cols[3] || "",
                unit_label: cols[4] || "piece",
                price_ngn: Math.max(0, Number(String(cols[5] || "0").replace(/,/g, "")) || 0),
                stock_quantity: Math.max(0, Math.round(Number(String(cols[6] || "0").replace(/,/g, "")) || 0)),
                is_available: !(availRaw === "false" || availRaw === "0" || availRaw === "no"),
                is_negotiable: negRaw === "true" || negRaw === "1" || negRaw === "yes"
            });
        }
        return out;
    }

    function el(tag, className, text) {
        const node = document.createElement(tag);
        if (className) node.className = className;
        if (text !== undefined && text !== null) node.textContent = String(text);
        return node;
    }

    function clearNode(node) {
        while (node && node.firstChild) node.removeChild(node.firstChild);
    }

    function getTradesList() {
        const ref = window.QUOTE_RIDGE_DATA || {};
        if (Array.isArray(ref.TRADE_VERTICALS) && ref.TRADE_VERTICALS.length > 0) {
            return ref.TRADE_VERTICALS;
        }
        return DEFAULT_TRADES;
    }

    function getCategoriesList() {
        const ref = window.QUOTE_RIDGE_DATA || {};
        if (Array.isArray(ref.PRODUCT_CATEGORIES) && ref.PRODUCT_CATEGORIES.length > 0) {
            return ref.PRODUCT_CATEGORIES;
        }
        return ["General Building Materials"];
    }

    function parseCsvSet(csv) {
        return new Set(
            String(csv || "")
                .split(",")
                .map((x) => x.trim())
                .filter(Boolean)
        );
    }

    function getSession() {
        try {
            const raw = window.localStorage.getItem(SESSION_KEY);
            if (!raw) return null;
            const parsed = JSON.parse(raw);
            if (!parsed || !parsed.user || !parsed.user.id || !parsed.sessionToken) return null;
            return parsed;
        } catch (_e) {
            return null;
        }
    }

    function saveSession(user, sessionToken) {
        try {
            const safeUser = user && typeof user === "object" ? { ...user } : {};
            delete safeUser.password_hash;
            delete safeUser.passwordHash;
            delete safeUser.salt;
            delete safeUser.password;
            const payload = {
                user: safeUser,
                sessionToken: sessionToken || safeUser.session_token || "",
                savedAt: new Date().toISOString()
            };
            window.localStorage.setItem(SESSION_KEY, JSON.stringify(payload));
            return payload;
        } catch (_e) {
            return { user, sessionToken };
        }
    }

    function clearSession() {
        try {
            window.localStorage.removeItem(SESSION_KEY);
        } catch (_e) {
            // ignore
        }
        state.adminUsers = [];
        state.adminUsersLoading = false;
        state.adminLoadedOnce = false;
        state.adminSearch = "";
        state.adminRoleFilter = "ALL";
        state.adminTab = "users";
        state.adminError = "";
        state.adminNotice = "";
        state.sellerProducts = [];
        state.sellerLoading = false;
        state.sellerLoadedOnce = false;
        state.sellerSearch = "";
        state.sellerTab = "inventory";
        state.sellerError = "";
        state.sellerNotice = "";
        state.memberTab = "overview";
        state.memberError = "";
        state.memberNotice = "";
        state.ownerSettings = null;
        state.ownerSettingsLoaded = false;
        state.ownerSettingsLoading = false;
    }

    function isLoggedIn() {
        return Boolean(getSession());
    }

    function roleLabel(role) {
        const r = String(role || "").toUpperCase();
        if (r === "ADMIN") return "Admin (Owner)";
        if (r === "SELLER") return "Seller / Shop";
        if (r === "SITE_ENGINEER") return "Engineer";
        if (r === "ARTISAN") return "Artisan";
        return "Member";
    }

    function roleShortLabel(role) {
        const r = String(role || "").toUpperCase();
        if (r === "ADMIN") return "Admin";
        if (r === "SELLER") return "Shop";
        if (r === "SITE_ENGINEER") return "Portal";
        if (r === "ARTISAN") return "Portal";
        return "Portal";
    }

    function limitPeriodLabel(period, customDays) {
        const p = String(period || "ENTIRE_PLAN").toUpperCase();
        if (p === "PER_WEEK") return "Per Week";
        if (p === "PER_MONTH") return "Per Month";
        if (p === "PER_YEAR") return "Per Year";
        if (p === "CUSTOM_DAYS") return "Every " + (Number(customDays) || 30) + " days";
        return "Entire Plan";
    }

    function formatDate(iso) {
        if (!iso) return "—";
        const d = new Date(iso);
        if (Number.isNaN(d.getTime())) return String(iso);
        return d.toLocaleDateString("en-NG", { year: "numeric", month: "short", day: "numeric" });
    }

    function toDateInputValue(iso) {
        if (!iso) {
            const d = new Date(Date.now() + 30 * 86400000);
            return d.toISOString().slice(0, 10);
        }
        const d = new Date(iso);
        if (Number.isNaN(d.getTime())) return new Date(Date.now() + 30 * 86400000).toISOString().slice(0, 10);
        return d.toISOString().slice(0, 10);
    }

    function formatNaira(val) {
        const n = Number(val) || 0;
        try {
            return new Intl.NumberFormat("en-NG", {
                style: "currency",
                currency: "NGN",
                maximumFractionDigits: 0
            }).format(n);
        } catch (_e) {
            return "₦" + Math.round(n).toLocaleString();
        }
    }

    function makeField(labelText, inputEl, hintText) {
        const wrap = el("div", "field");
        wrap.appendChild(el("label", "", labelText));
        wrap.appendChild(inputEl);
        if (hintText) wrap.appendChild(el("span", "field-hint", hintText));
        return wrap;
    }

    function makeDetailRow(labelText, valueText) {
        const row = el("div", "detail-row");
        row.appendChild(el("span", "", labelText));
        row.appendChild(el("strong", "", valueText));
        return row;
    }

    function makeSelect(options, selectedValue) {
        const sel = el("select");
        options.forEach(([val, label]) => {
            const opt = el("option", "", label);
            opt.value = val;
            if (String(val) === String(selectedValue)) opt.selected = true;
            sel.appendChild(opt);
        });
        return sel;
    }

    function makePasswordField(labelText, placeholder, autocomplete) {
        const wrap = el("div", "field");
        wrap.appendChild(el("label", "", labelText));
        const row = el("div", "pw-input-row");
        const input = el("input");
        input.type = "password";
        input.placeholder = placeholder || "Enter password";
        input.autocomplete = autocomplete || "current-password";
        const toggle = el("button", "pw-toggle-btn", "Show");
        toggle.type = "button";
        toggle.setAttribute("aria-label", "Show or hide password");
        toggle.addEventListener("click", () => {
            const show = input.type === "password";
            input.type = show ? "text" : "password";
            toggle.textContent = show ? "Hide" : "Show";
        });
        row.appendChild(input);
        row.appendChild(toggle);
        wrap.appendChild(row);
        return { wrap, input };
    }

    function makeFeedback() {
        const node = el("div", "rating-feedback");
        node.hidden = true;
        return {
            node,
            show(msg, isError) {
                node.className = isError ? "rating-feedback error" : "rating-feedback success";
                node.textContent = msg;
                node.hidden = false;
            },
            hide() {
                node.hidden = true;
            }
        };
    }

    function buildTabs(items, activeKey, onSelect) {
        const bar = el("div", "portal-tabs");
        items.forEach((item) => {
            const btn = el("button", activeKey === item.key ? "portal-tab active" : "portal-tab", item.label);
            btn.type = "button";
            btn.addEventListener("click", () => onSelect(item.key));
            bar.appendChild(btn);
        });
        return bar;
    }

    function buildStateSelect(currentState) {
        const ref = window.QUOTE_RIDGE_DATA || { STATE_LGAS: {} };
        const sel = el("select");
        sel.appendChild(el("option", "", "Select State…")).value = "";
        Object.keys(ref.STATE_LGAS || {}).forEach((st) => {
            const opt = el("option", "", st);
            opt.value = st;
            if (st.toLowerCase() === String(currentState || "").toLowerCase()) opt.selected = true;
            sel.appendChild(opt);
        });
        return sel;
    }

    function buildLgaSelect(stateSelect, currentLga) {
        const ref = window.QUOTE_RIDGE_DATA || { STATE_LGAS: {} };
        const lgaSelect = el("select");
        function populate(stateVal, selectedLga) {
            clearNode(lgaSelect);
            lgaSelect.appendChild(el("option", "", "Select LGA…")).value = "";
            const lgas = (stateVal && ref.STATE_LGAS[stateVal]) || [];
            lgas.forEach((l) => {
                const opt = el("option", "", l);
                opt.value = l;
                if (l.toLowerCase() === String(selectedLga || "").toLowerCase()) opt.selected = true;
                lgaSelect.appendChild(opt);
            });
            if (selectedLga && !lgas.some((l) => l.toLowerCase() === String(selectedLga).toLowerCase())) {
                const custom = el("option", "", selectedLga);
                custom.value = selectedLga;
                custom.selected = true;
                lgaSelect.appendChild(custom);
            }
        }
        populate(stateSelect.value, currentLga);
        stateSelect.addEventListener("change", () => populate(stateSelect.value, ""));
        return lgaSelect;
    }

    function buildMultiCheckPicker(title, items, selectedCsv, opts) {
        const options = opts || {};
        const selected = parseCsvSet(selectedCsv);
        const wrap = el("div", "field");
        const head = el("div", "picker-head-row");
        head.appendChild(el("label", "", title));
        const quick = el("div", "compact-actions");
        const allBtn = el("button", "btn btn-sm btn-ghost", "All");
        allBtn.type = "button";
        const noneBtn = el("button", "btn btn-sm btn-ghost", "None");
        noneBtn.type = "button";
        quick.appendChild(allBtn);
        quick.appendChild(noneBtn);
        head.appendChild(quick);
        wrap.appendChild(head);

        const grid = el("div", "vertical-check-grid");
        const checkboxes = [];
        const normalizedSelected = new Set(Array.from(selected).map((s) => s.toLowerCase()));

        items.forEach((item) => {
            const val = typeof item === "string" ? item : item.key;
            const lblText = typeof item === "string" ? item : item.label;
            const lbl = el("label", "vertical-check-item");
            const chk = el("input");
            chk.type = "checkbox";
            chk.value = val;
            chk.checked = normalizedSelected.has(String(val).toLowerCase());
            checkboxes.push(chk);
            lbl.appendChild(chk);
            lbl.appendChild(el("span", "", lblText));
            grid.appendChild(lbl);
        });

        allBtn.addEventListener("click", () => checkboxes.forEach((c) => { c.checked = true; }));
        noneBtn.addEventListener("click", () => checkboxes.forEach((c) => { c.checked = false; }));
        wrap.appendChild(grid);
        if (options.hint) wrap.appendChild(el("span", "field-hint", options.hint));

        return {
            wrap,
            getCsv() {
                return checkboxes.filter((c) => c.checked).map((c) => c.value).join(",");
            }
        };
    }

    function buildGpsFields(initialLat, initialLng, allowClear) {
        const wrap = el("div", "portal-sub-group");
        const g = el("div", "form-grid-2");
        const latIn = el("input");
        latIn.type = "number";
        latIn.step = "any";
        latIn.placeholder = "e.g. 6.524379";
        latIn.value = initialLat != null ? String(initialLat) : "";
        g.appendChild(makeField("Latitude (-90 to 90)", latIn));

        const lngIn = el("input");
        lngIn.type = "number";
        lngIn.step = "any";
        lngIn.placeholder = "e.g. 3.379206";
        lngIn.value = initialLng != null ? String(initialLng) : "";
        g.appendChild(makeField("Longitude (-180 to 180)", lngIn));
        wrap.appendChild(g);

        const controls = el("div", "compact-actions");
        const gpsBtn = el("button", "btn btn-sm btn-ghost", "◎ Use Current GPS");
        gpsBtn.type = "button";
        let clearChk = null;

        gpsBtn.addEventListener("click", () => {
            if (!navigator.geolocation) {
                gpsBtn.textContent = "◎ GPS Not Supported";
                return;
            }
            gpsBtn.disabled = true;
            gpsBtn.textContent = "Locating…";
            navigator.geolocation.getCurrentPosition(
                (pos) => {
                    latIn.value = pos.coords.latitude.toFixed(6);
                    lngIn.value = pos.coords.longitude.toFixed(6);
                    if (clearChk) clearChk.checked = false;
                    gpsBtn.disabled = false;
                    gpsBtn.textContent = "◎ GPS Updated";
                },
                () => {
                    gpsBtn.disabled = false;
                    gpsBtn.textContent = "◎ GPS Denied / Unavailable";
                },
                { enableHighAccuracy: true, timeout: 10000 }
            );
        });
        controls.appendChild(gpsBtn);

        if (allowClear) {
            const clrLbl = el("label", "check-row");
            clearChk = el("input");
            clearChk.type = "checkbox";
            clearChk.addEventListener("change", () => {
                if (clearChk.checked) {
                    latIn.value = "";
                    lngIn.value = "";
                }
            });
            clrLbl.appendChild(clearChk);
            clrLbl.appendChild(el("span", "", "Clear saved GPS pin"));
            controls.appendChild(clrLbl);
        }
        wrap.appendChild(controls);

        return {
            wrap,
            readAndValidate() {
                const clear = Boolean(clearChk && clearChk.checked);
                if (clear) return { ok: true, lat: null, lng: null, clear: true };
                const rawLat = latIn.value.trim();
                const rawLng = lngIn.value.trim();
                if (rawLat === "" && rawLng === "") return { ok: true, lat: null, lng: null, clear: false };
                if (rawLat === "" || rawLng === "") {
                    return { ok: false, error: "Enter both Latitude and Longitude, or leave both blank." };
                }
                const lat = Number(rawLat);
                const lng = Number(rawLng);
                if (!Number.isFinite(lat) || lat < -90 || lat > 90 || !Number.isFinite(lng) || lng < -180 || lng > 180) {
                    return { ok: false, error: "Latitude must be -90..90 and Longitude must be -180..180." };
                }
                return { ok: true, lat, lng, clear: false };
            }
        };
    }

    async function loadOwnerSettingsOnce(ctx) {
        if (!ctx.isConfigured() || state.ownerSettingsLoading || state.ownerSettingsLoaded) return state.ownerSettings;
        state.ownerSettingsLoading = true;
        try {
            const rows = await ctx.callRpc("get_subscription_payment_settings", {});
            state.ownerSettings = Array.isArray(rows) ? rows[0] || null : null;
            state.ownerSettingsLoaded = true;
        } catch (_err) {
            state.ownerSettingsLoaded = true;
        } finally {
            state.ownerSettingsLoading = false;
        }
        return state.ownerSettings;
    }

    function buildOwnerSupportCard(settings, ctxRef) {
        const s = settings || {};
        const card = el("div", "portal-panel");
        card.appendChild(el("h2", "panel-title", "Owner Contact & Payment Details"));
        const list = el("div", "detail-list");
        if (s.owner_contact_phone) list.appendChild(makeDetailRow("Call", s.owner_contact_phone));
        if (s.owner_whatsapp_number) list.appendChild(makeDetailRow("WhatsApp", s.owner_whatsapp_number));
        if (s.owner_bank_name) list.appendChild(makeDetailRow("Bank", s.owner_bank_name));
        if (s.owner_account_number) list.appendChild(makeDetailRow("Account No.", s.owner_account_number));
        if (s.owner_account_name) list.appendChild(makeDetailRow("Account Name", s.owner_account_name));
        if (Number(s.rate_per_day_ngn) > 0) list.appendChild(makeDetailRow("Base Rate / Day", formatNaira(s.rate_per_day_ngn)));
        if (Number(s.rate_per_vertical_ngn) > 0) list.appendChild(makeDetailRow("Rate / Vertical", formatNaira(s.rate_per_vertical_ngn)));
        if (Number(s.rate_per_quote_ngn) > 0) {
            list.appendChild(makeDetailRow(
                "Quote Pack Rate",
                formatNaira(s.rate_per_quote_ngn) + " / " + (s.quotes_per_rate_unit || 1) + " quotes (" + limitPeriodLabel(s.rate_quote_period, s.rate_quote_custom_days) + ")"
            ));
        }
        if (s.updated_at) list.appendChild(makeDetailRow("Last Updated", formatDate(s.updated_at)));
        if (list.childNodes.length === 0) {
            card.appendChild(el("p", "panel-sub", "Contact your SiteSabi Admin for account activation or renewal details."));
        } else {
            card.appendChild(list);
        }
        if (s.owner_payment_instructions) {
            card.appendChild(el("p", "device-hint", s.owner_payment_instructions));
        }
        const waNum = String(s.owner_whatsapp_number || s.owner_contact_phone || "").trim();
        const callNum = String(s.owner_contact_phone || s.owner_whatsapp_number || "").trim();
        const supportActions = el("div", "admin-contact-actions");
        if (waNum) {
            const waHref = (ctxRef && typeof ctxRef.toWhatsAppHref === "function")
                ? ctxRef.toWhatsAppHref(waNum, "Hello SiteSabi Admin, I need support or subscription renewal.")
                : "https://wa.me/" + waNum.replace(/\D/g, "");
            if (waHref) {
                const waBtn = el("a", "btn btn-whatsapp btn-with-icon");
                if (window.QR_ICONS && typeof window.QR_ICONS.create === "function") {
                    waBtn.appendChild(window.QR_ICONS.create("whatsapp", 15));
                }
                waBtn.appendChild(el("span", "", "WhatsApp Admin"));
                waBtn.href = waHref;
                waBtn.target = "_blank";
                waBtn.rel = "noopener noreferrer";
                supportActions.appendChild(waBtn);
            }
        }
        if (callNum) {
            const telHref = (ctxRef && typeof ctxRef.toTelHref === "function")
                ? ctxRef.toTelHref(callNum)
                : "tel:" + callNum.replace(/[^0-9+]/g, "");
            if (telHref) {
                const callBtn = el("a", "btn btn-primary btn-with-icon");
                if (window.QR_ICONS && typeof window.QR_ICONS.create === "function") {
                    callBtn.appendChild(window.QR_ICONS.create("phone", 15));
                }
                callBtn.appendChild(el("span", "", "Call Admin"));
                callBtn.href = telHref;
                supportActions.appendChild(callBtn);
            }
        }
        if (supportActions.childNodes.length > 0) {
            card.appendChild(supportActions);
        }
        return card;
    }

    function signOut(ctx) {
        clearSession();
        if (ctx && typeof ctx.onAuthChanged === "function") ctx.onAuthChanged(null);
        if (ctx && typeof ctx.navigate === "function") ctx.navigate({ view: "home" });
    }

    // ------------------------------------------------------------------
    // LOGIN PAGE (Admin, Seller, Artisan, Engineer)
    // ------------------------------------------------------------------
    function renderLoginView(container, ctx) {
        const existing = getSession();
        if (existing) {
            renderDashboardView(container, ctx);
            return;
        }

        const shell = el("div", "auth-shell");
        const card = el("div", "auth-card");

        const top = el("div", "auth-head");
        const logo = el("img", "auth-logo");
        logo.src = "icons/icon-192.png";
        logo.alt = "SiteSabi";
        logo.width = 48;
        logo.height = 48;
        top.appendChild(logo);
        const hWrap = el("div");
        hWrap.appendChild(el("h1", "auth-title", "Sign In to SiteSabi"));
        hWrap.appendChild(el("p", "auth-sub", "Admin, Sellers, Artisans & Engineers"));
        top.appendChild(hWrap);
        card.appendChild(top);

        const roles = el("div", "auth-role-chips");
        [
            ["Admin", "shield"],
            ["Seller / Shop", "market_stall"],
            ["Artisan", "TOOLS_HARDWARE"],
            ["Engineer", "SITE_ENGINEERING"]
        ].forEach(([r, iconKey]) => {
            const chip = el("span", "chip neutral chip-with-icon");
            if (window.QR_ICONS && typeof window.QR_ICONS.create === "function") {
                chip.appendChild(window.QR_ICONS.create(iconKey, 13));
            }
            chip.appendChild(document.createTextNode(r));
            roles.appendChild(chip);
        });
        card.appendChild(roles);

        if (!ctx.isConfigured()) {
            card.appendChild(
                el(
                    "div",
                    "rating-feedback error",
                    "Live Supabase credentials are missing. Add SUPABASE_URL and SUPABASE_ANON_KEY in your hosting Environment Variables (Vercel, Cloudflare, Netlify, etc.) and redeploy."
                )
            );
        }

        const form = el("form", "auth-form");
        const emailInput = el("input");
        emailInput.type = "email";
        emailInput.required = true;
        emailInput.autocomplete = "email";
        emailInput.placeholder = "you@example.com";
        form.appendChild(makeField("Email Address", emailInput));

        const pw = makePasswordField("Password", "Enter your account password", "current-password");
        pw.input.required = true;
        form.appendChild(pw.wrap);

        const fb = makeFeedback();
        form.appendChild(fb.node);

        const submitBtn = el("button", "btn btn-primary btn-block btn-lg", "Sign In");
        submitBtn.type = "submit";
        submitBtn.disabled = !ctx.isConfigured();
        form.appendChild(submitBtn);

        form.addEventListener("submit", async (e) => {
            e.preventDefault();
            const email = emailInput.value.trim().toLowerCase();
            const password = pw.input.value;
            if (!email || !password) {
                fb.show("Please enter both your email address and password.", true);
                return;
            }
            submitBtn.disabled = true;
            submitBtn.textContent = "Signing in…";
            fb.hide();
            try {
                const deviceId = ctx.getDeviceId();
                let rows;
                try {
                    rows = await ctx.callRpc("login_user", {
                        p_email: email,
                        p_password: password,
                        p_device_id: deviceId,
                        p_device_name: "SiteSabi Web PWA"
                    });
                } catch (err4) {
                    const msg4 = String((err4 && err4.message) || "").toLowerCase();
                    if ((err4 && err4.status === 404) || (err4 && err4.code === "PGRST202") || msg4.includes("could not find the function")) {
                        rows = await ctx.callRpc("login_user", {
                            p_email: email,
                            p_password: password
                        });
                    } else {
                        throw err4;
                    }
                }
                const user = Array.isArray(rows) ? rows[0] : rows;
                if (!user || !user.id) {
                    throw new Error("Invalid email or password.");
                }
                const session = saveSession(user, user.session_token || "");
                pw.input.value = "";
                if (typeof ctx.onAuthChanged === "function") ctx.onAuthChanged(session);
                ctx.navigate({ view: "portal" });
            } catch (err) {
                fb.show(err && err.message ? err.message : "Sign-in failed. Check your credentials.", true);
                submitBtn.disabled = !ctx.isConfigured();
                submitBtn.textContent = "Sign In";
            }
        });

        card.appendChild(form);

        const contactBox = el("div", "auth-admin-contact");
        const contactTitle = el("strong", "auth-admin-title", "Need to open an account or reset password?");
        contactBox.appendChild(contactTitle);
        const contactSub = el("p", "auth-foot-note", "Contact your SiteSabi Admin on WhatsApp or phone to get registered.");
        contactBox.appendChild(contactSub);
        const contactActions = el("div", "admin-contact-actions");
        contactBox.appendChild(contactActions);
        card.appendChild(contactBox);

        function paintLoginAdminContact(s) {
            clearNode(contactActions);
            const rawWa = String((s && s.owner_whatsapp_number) || "").trim();
            const rawPhone = String((s && s.owner_contact_phone) || "").trim();
            const waTarget = rawWa || rawPhone;
            const phoneTarget = rawPhone || rawWa;

            const parts = [];
            if (rawWa) parts.push("WhatsApp: " + rawWa);
            if (rawPhone && rawPhone !== rawWa) parts.push("Call: " + rawPhone);
            if (parts.length > 0) {
                contactSub.textContent = parts.join(" • ") + " — message or call Admin to open an account.";
            }

            if (waTarget) {
                const waHref = typeof ctx.toWhatsAppHref === "function"
                    ? ctx.toWhatsAppHref(waTarget, "Hello SiteSabi Admin, I would like to open an account (Seller / Artisan / Engineer).")
                    : "";
                if (waHref) {
                    const waBtn = el("a", "btn btn-whatsapp btn-with-icon");
                    if (window.QR_ICONS && typeof window.QR_ICONS.create === "function") {
                        waBtn.appendChild(window.QR_ICONS.create("whatsapp", 15));
                    }
                    waBtn.appendChild(el("span", "", "WhatsApp Admin"));
                    waBtn.href = waHref;
                    waBtn.target = "_blank";
                    waBtn.rel = "noopener noreferrer";
                    contactActions.appendChild(waBtn);
                }
            }
            if (phoneTarget) {
                const telHref = typeof ctx.toTelHref === "function" ? ctx.toTelHref(phoneTarget) : "";
                if (telHref) {
                    const callBtn = el("a", "btn btn-primary btn-with-icon");
                    if (window.QR_ICONS && typeof window.QR_ICONS.create === "function") {
                        callBtn.appendChild(window.QR_ICONS.create("phone", 15));
                    }
                    callBtn.appendChild(el("span", "", "Call Admin"));
                    callBtn.href = telHref;
                    contactActions.appendChild(callBtn);
                }
            }
        }

        const cachedContact = typeof ctx.getAdminContact === "function" ? ctx.getAdminContact() : null;
        if (cachedContact && (cachedContact.whatsapp || cachedContact.phone)) {
            paintLoginAdminContact({
                owner_whatsapp_number: cachedContact.rawWhatsapp || cachedContact.whatsapp,
                owner_contact_phone: cachedContact.rawPhone || cachedContact.phone
            });
        }
        if (ctx.isConfigured()) {
            loadOwnerSettingsOnce(ctx).then((s) => {
                if (!s) return;
                if (typeof ctx.onAdminContactUpdated === "function") ctx.onAdminContactUpdated(s);
                paintLoginAdminContact(s);
            });
        }

        shell.appendChild(card);
        container.appendChild(shell);
    }

    // ------------------------------------------------------------------
    // DASHBOARD ROUTER
    // ------------------------------------------------------------------
    function renderDashboardView(container, ctx) {
        const session = getSession();
        if (!session) {
            renderLoginView(container, ctx);
            return;
        }
        const user = session.user;
        const role = String(user.role || "").toUpperCase();

        const head = el("section", "portal-hero-card");
        const headLeft = el("div", "portal-hero-left");
        const heroBadge = el("div", "portal-hero-badge chip-with-icon");
        if (window.QR_ICONS && typeof window.QR_ICONS.create === "function") {
            const roleIcon = role === "ADMIN" ? "shield" : role === "SELLER" ? "market_stall" : role === "SITE_ENGINEER" ? "SITE_ENGINEERING" : "TOOLS_HARDWARE";
            heroBadge.appendChild(window.QR_ICONS.create(roleIcon, 14));
        }
        heroBadge.appendChild(document.createTextNode(roleLabel(role)));
        headLeft.appendChild(heroBadge);
        headLeft.appendChild(el("h1", "portal-hero-title", user.business_name || user.full_name || user.email));
        headLeft.appendChild(
            el("p", "portal-hero-sub", [user.full_name, user.email].filter(Boolean).join(" • "))
        );
        head.appendChild(headLeft);

        const headActions = el("div", "portal-hero-actions");
        const syncBtn = el("button", "btn btn-ghost", "↻ Sync");
        syncBtn.type = "button";
        syncBtn.addEventListener("click", async () => {
            syncBtn.disabled = true;
            syncBtn.textContent = "Syncing…";
            try {
                const rows = await ctx.callRpc("refresh_my_profile", {
                    p_user_id: user.id,
                    p_session_token: session.sessionToken
                });
                const fresh = Array.isArray(rows) ? rows[0] : null;
                if (!fresh) {
                    signOut(ctx);
                    return;
                }
                const nextSession = saveSession(fresh, fresh.session_token || session.sessionToken);
                if (typeof ctx.onAuthChanged === "function") ctx.onAuthChanged(nextSession);
                state.ownerSettingsLoaded = false;
                if (role === "ADMIN") await loadAdminData(ctx, nextSession);
                else if (role === "SELLER") await loadSellerProducts(ctx, nextSession);
                else {
                    await loadOwnerSettingsOnce(ctx);
                    state.memberNotice = "Account profile synced from server.";
                    ctx.render();
                }
            } catch (err) {
                const msg = (err && err.message) || "Could not sync account right now.";
                if (role === "ADMIN") state.adminError = msg;
                else if (role === "SELLER") state.sellerError = msg;
                else state.memberError = msg;
                ctx.render();
            }
        });
        const logoutBtn = el("button", "btn btn-danger-outline", "Sign Out");
        logoutBtn.type = "button";
        logoutBtn.addEventListener("click", () => signOut(ctx));
        headActions.appendChild(syncBtn);
        headActions.appendChild(logoutBtn);
        head.appendChild(headActions);
        container.appendChild(head);

        if (role === "ADMIN") {
            renderAdminDashboard(container, ctx, session);
        } else if (role === "SELLER") {
            renderSellerDashboard(container, ctx, session);
        } else {
            renderMemberDashboard(container, ctx, session);
        }
    }

    // ------------------------------------------------------------------
    // ADMIN DASHBOARD (100% Schema Parity)
    // ------------------------------------------------------------------
    async function loadAdminData(ctx, session) {
        if (!ctx.isConfigured() || state.adminUsersLoading) return;
        state.adminUsersLoading = true;
        try {
            const [users, settings] = await Promise.all([
                ctx.callRpc("admin_list_users", {
                    p_admin_id: session.user.id,
                    p_session_token: session.sessionToken
                }),
                ctx.callRpc("get_subscription_payment_settings", {}).catch(() => [])
            ]);
            state.adminUsers = Array.isArray(users) ? users : [];
            state.ownerSettings = Array.isArray(settings) ? settings[0] || null : null;
            state.ownerSettingsLoaded = true;
        } catch (err) {
            state.adminError = err && err.message ? err.message : "Could not load accounts.";
        } finally {
            state.adminUsersLoading = false;
            ctx.render();
        }
    }

    function renderAdminDashboard(container, ctx, session) {
        if (state.adminUsers.length === 0 && !state.adminUsersLoading && !state.adminLoadedOnce) {
            state.adminLoadedOnce = true;
            loadAdminData(ctx, session);
        }

        const total = state.adminUsers.length;
        const active = state.adminUsers.filter((u) => u.is_active && new Date(u.subscription_end) > new Date()).length;
        const sellers = state.adminUsers.filter((u) => u.role === "SELLER").length;
        const pros = state.adminUsers.filter((u) => u.role === "ARTISAN" || u.role === "SITE_ENGINEER").length;

        const kpis = el("div", "kpi-strip compact-kpis");
        [
            ["Total", total],
            ["Active", active],
            ["Pros", pros],
            ["Sellers", sellers]
        ].forEach(([lbl, val]) => {
            const box = el("div", "kpi-box");
            box.appendChild(el("div", "kpi-value", String(val)));
            box.appendChild(el("div", "kpi-label", lbl));
            kpis.appendChild(box);
        });
        container.appendChild(kpis);

        container.appendChild(
            buildTabs(
                [
                    { key: "users", label: "Accounts (" + total + ")" },
                    { key: "create", label: "+ Create User" },
                    { key: "adverts", label: "Adverts (" + state.adminAdverts.length + ")" },
                    { key: "owner", label: "Owner & Rates" },
                    { key: "profile", label: "My Profile" },
                    { key: "security", label: "Password" }
                ],
                state.adminTab,
                (key) => {
                    state.adminTab = key;
                    if (key === "adverts" && state.adminAdverts.length === 0 && !state.adminAdvertsLoading) {
                        loadAdminAdverts(ctx, session);
                    }
                    ctx.render();
                }
            )
        );

        if (state.adminNotice) {
            container.appendChild(el("div", "notice-banner success compact-banner", state.adminNotice));
            state.adminNotice = "";
        }
        if (state.adminError) {
            container.appendChild(el("div", "notice-banner error compact-banner", state.adminError));
            state.adminError = "";
        }

        if (state.adminTab === "create") {
            renderAdminCreateUser(container, ctx, session);
            return;
        }
        if (state.adminTab === "adverts") {
            renderAdminAdvertsTab(container, ctx, session);
            return;
        }
        if (state.adminTab === "owner") {
            renderAdminOwnerSettings(container, ctx, session);
            return;
        }
        if (state.adminTab === "profile") {
            renderProfileEditor(container, ctx, session, false);
            return;
        }
        if (state.adminTab === "security") {
            renderPasswordForm(container, ctx, session);
            return;
        }

        const tools = el("div", "compact-filter-row");
        const search = el("input");
        search.type = "search";
        search.placeholder = "Search name, business, email, shop, state…";
        search.value = state.adminSearch;
        search.addEventListener("input", () => {
            state.adminSearch = search.value;
            renderAdminUserList(listWrap, ctx, session);
        });
        tools.appendChild(search);

        const roleSel = makeSelect(
            [
                ["ALL", "All Roles"],
                ["ARTISAN", "Artisans"],
                ["SITE_ENGINEER", "Engineers"],
                ["SELLER", "Sellers"],
                ["ADMIN", "Admins"]
            ],
            state.adminRoleFilter
        );
        roleSel.addEventListener("change", () => {
            state.adminRoleFilter = roleSel.value;
            renderAdminUserList(listWrap, ctx, session);
        });
        tools.appendChild(roleSel);
        container.appendChild(tools);

        const listWrap = el("div", "compact-card-list");
        container.appendChild(listWrap);
        if (state.adminUsersLoading && state.adminUsers.length === 0) {
            listWrap.appendChild(window.SITESABI_SKELETON ? window.SITESABI_SKELETON("compact", 4, "Loading subscriber accounts…") : el("div", "loading-card", "Loading subscriber accounts…"));
        } else {
            renderAdminUserList(listWrap, ctx, session);
        }
    }

    function renderAdminUserList(listWrap, ctx, session) {
        clearNode(listWrap);
        const q = state.adminSearch.trim().toLowerCase();
        const rf = state.adminRoleFilter;
        const rows = state.adminUsers.filter((u) => {
            if (rf !== "ALL" && u.role !== rf) return false;
            if (!q) return true;
            const hay = [
                u.full_name, u.business_name, u.email, u.state, u.lga,
                u.market_or_plaza, u.shop_number, u.attendant_name, u.business_phone, u.contact_numbers
            ].join(" ").toLowerCase();
            return hay.includes(q);
        });

        if (rows.length === 0) {
            listWrap.appendChild(el("div", "empty-card", "No accounts match this filter."));
            return;
        }

        rows.forEach((u) => {
            const isExpired = u.role !== "ADMIN" && new Date(u.subscription_end) <= new Date();
            const card = el("article", "dir-card compact-row-card");
            const top = el("div", "dir-card-top");
            const info = el("div", "dir-card-info");
            info.appendChild(el("div", "dir-card-title", u.business_name || u.full_name || u.email));
            info.appendChild(
                el(
                    "div",
                    "dir-card-sub",
                    [roleLabel(u.role), u.full_name, u.email].filter(Boolean).join(" • ")
                )
            );
            const locText = [u.shop_number ? "Shop " + u.shop_number : "", u.market_or_plaza, u.lga, u.state].filter(Boolean).join(", ");
            if (locText) info.appendChild(el("div", "dir-card-sub", locText));
            top.appendChild(info);

            const statusText = !u.is_active ? "Paused" : isExpired ? "Expired" : "Active";
            top.appendChild(el("span", !u.is_active || isExpired ? "chip danger" : "chip", statusText));
            card.appendChild(top);

            const meta = el("div", "tag-row");
            if (u.role !== "ADMIN") {
                meta.appendChild(el("span", "chip neutral", formatDate(u.subscription_start) + " → " + formatDate(u.subscription_end)));
                if (u.role !== "SELLER") {
                    const maxQ = Number(u.max_quotes);
                    meta.appendChild(
                        el(
                            "span",
                            "chip neutral",
                            (maxQ < 0 ? (u.quotes_used || 0) + "/∞" : (u.quotes_used || 0) + "/" + maxQ) + " • " + limitPeriodLabel(u.quote_limit_period, u.quote_limit_custom_days)
                        )
                    );
                }
                const maxDev = Number(u.max_devices);
                meta.appendChild(
                    el("span", "chip neutral", (u.active_devices_count || 0) + "/" + (maxDev < 0 ? "∞" : (maxDev || 1)) + " dev")
                );
                if (u.custom_plan_price_ngn != null) {
                    meta.appendChild(el("span", "chip brass", "Fee " + formatNaira(u.custom_plan_price_ngn)));
                }
                if (u.role === "SELLER") {
                    const catCount = parseCsvSet(u.product_categories).size;
                    if (catCount > 0) meta.appendChild(el("span", "chip neutral", catCount + " categories"));
                } else {
                    const vCount = parseCsvSet(u.allowed_verticals).size;
                    meta.appendChild(el("span", "chip neutral", vCount + " verticals"));
                }
            }
            if (u.latitude != null && u.longitude != null) {
                meta.appendChild(el("span", "chip", "GPS Pinned"));
            }
            card.appendChild(meta);

            if (u.admin_notes) {
                card.appendChild(el("div", "dir-card-sub", "Note: " + u.admin_notes));
            }

            if (u.role !== "ADMIN") {
                const actions = el("div", "compact-actions");
                const curTier = String(u.plan_tier || "FREE").toUpperCase();
                const tierSel = makeSelect(
                    [
                        ["FREE", "Plan: FREE"],
                        ["PAID", "Plan: PAID"],
                        ["PREMIUM", "Plan: PREMIUM ★"]
                    ],
                    curTier === "PREMIUM" || curTier === "PAID" ? curTier : "FREE"
                );
                tierSel.className = "tier-select-inline";
                tierSel.addEventListener("change", async () => {
                    const nextTier = tierSel.value;
                    tierSel.disabled = true;
                    try {
                        await ctx.callRpc("admin_set_user_plan_tier", {
                            p_admin_id: session.user.id,
                            p_session_token: session.sessionToken,
                            p_target_user_id: u.id,
                            p_plan_tier: nextTier
                        });
                        u.plan_tier = nextTier;
                        state.adminNotice = (u.business_name || u.email) + " set to " + nextTier + " plan.";
                        if (typeof ctx.refreshDirectory === "function") ctx.refreshDirectory();
                        ctx.render();
                    } catch (err) {
                        state.adminError = err && err.message ? err.message : "Could not update plan tier.";
                        tierSel.value = curTier;
                        tierSel.disabled = false;
                        ctx.render();
                    }
                });
                const manageBtn = el("button", "btn btn-sm btn-primary", "Manage");
                manageBtn.type = "button";
                manageBtn.addEventListener("click", () => openAdminManageModal(u, ctx, session));
                const pwBtn = el("button", "btn btn-sm", "Reset PW");
                pwBtn.type = "button";
                pwBtn.addEventListener("click", () => openAdminResetPwModal(u, ctx, session));
                const revBtn = el("button", "btn btn-sm btn-ghost", "Revoke Dev");
                revBtn.type = "button";
                revBtn.addEventListener("click", async () => {
                    revBtn.disabled = true;
                    try {
                        await ctx.callRpc("admin_revoke_user_devices", {
                            p_admin_id: session.user.id,
                            p_session_token: session.sessionToken,
                            p_target_user_id: u.id
                        });
                        state.adminNotice = "All active devices revoked for " + (u.business_name || u.email) + ".";
                        await loadAdminData(ctx, session);
                    } catch (err) {
                        state.adminError = err && err.message ? err.message : "Could not revoke devices.";
                        ctx.render();
                    }
                });
                actions.appendChild(tierSel);
                actions.appendChild(manageBtn);
                actions.appendChild(pwBtn);
                actions.appendChild(revBtn);
                card.appendChild(actions);
            }
            listWrap.appendChild(card);
        });
    }

    function openAdminManageModal(u, ctx, session) {
        ctx.openSimpleModal("Manage Account", u.business_name || u.full_name || u.email, (body, close) => {
            const form = el("form", "portal-form");

            // Read-only context summary
            const ctxInfo = el("div", "device-hint");
            const ctxLines = [
                "Plan started: " + formatDate(u.subscription_start),
                "Cycle window: " + formatDate(u.quote_window_start),
                u.location_updated_at ? "GPS updated: " + formatDate(u.location_updated_at) : "GPS: Not pinned"
            ];
            ctxInfo.textContent = ctxLines.join(" • ");
            form.appendChild(ctxInfo);

            // Role & Identity
            const roleSel = makeSelect(
                [
                    ["ARTISAN", "Artisan"],
                    ["SITE_ENGINEER", "Engineer"],
                    ["SELLER", "Seller / Shop"]
                ],
                u.role
            );
            form.appendChild(makeField("Account Role", roleSel));

            const idGrid = el("div", "form-grid-2");
            const fullIn = el("input");
            fullIn.value = u.full_name || "";
            idGrid.appendChild(makeField("Full / Seller Name", fullIn));
            const bizIn = el("input");
            bizIn.value = u.business_name || "";
            idGrid.appendChild(makeField("Business / Shop Name", bizIn));
            form.appendChild(idGrid);

            const contactGrid = el("div", "form-grid-2");
            const phoneIn = el("input");
            phoneIn.value = u.business_phone || "";
            contactGrid.appendChild(makeField("Primary Phone", phoneIn));
            const extraPhoneIn = el("input");
            extraPhoneIn.value = u.contact_numbers || "";
            extraPhoneIn.placeholder = "Extra phones / WhatsApp";
            contactGrid.appendChild(makeField("Extra Numbers", extraPhoneIn));
            form.appendChild(contactGrid);

            const emailGrid = el("div", "form-grid-2");
            const contactEmailIn = el("input");
            contactEmailIn.value = u.contact_email || "";
            emailGrid.appendChild(makeField("Public Contact Email", contactEmailIn));
            const shopNoIn = el("input");
            shopNoIn.value = u.shop_number || "";
            emailGrid.appendChild(makeField("Shop Number (e.g. A-12B)", shopNoIn));
            form.appendChild(emailGrid);

            const attGrid = el("div", "form-grid-2");
            const attIn = el("input");
            attIn.value = u.attendant_name || "";
            attGrid.appendChild(makeField("Sales Attendant", attIn));
            const addrIn = el("input");
            addrIn.value = u.business_address || "";
            attGrid.appendChild(makeField("Street Address", addrIn));
            form.appendChild(attGrid);

            // Location
            const locGrid = el("div", "form-grid-2");
            const stateSel = buildStateSelect(u.state || "");
            locGrid.appendChild(makeField("State", stateSel));
            const lgaSel = buildLgaSelect(stateSel, u.lga || "");
            locGrid.appendChild(makeField("LGA", lgaSel));
            form.appendChild(locGrid);

            const marketIn = el("input");
            marketIn.value = u.market_or_plaza || "";
            form.appendChild(makeField("Market / Plaza / Area", marketIn));

            const gps = buildGpsFields(u.latitude, u.longitude, true);
            form.appendChild(gps.wrap);

            // Subscription & Quotas
            const endInput = el("input");
            endInput.type = "date";
            endInput.value = toDateInputValue(u.subscription_end);
            form.appendChild(makeField("Subscription Expiry Date", endInput));

            const qGrid = el("div", "form-grid-2");
            const maxQInput = el("input");
            maxQInput.type = "number";
            maxQInput.value = String(u.max_quotes ?? -1);
            qGrid.appendChild(makeField("Max Quotes (-1 = Unlimited)", maxQInput));

            const usedOverrideIn = el("input");
            usedOverrideIn.type = "number";
            usedOverrideIn.min = "0";
            usedOverrideIn.placeholder = "Keep current (" + (u.quotes_used || 0) + ")";
            qGrid.appendChild(makeField("Quotes Used Override", usedOverrideIn));
            form.appendChild(qGrid);

            const pGrid = el("div", "form-grid-2");
            const periodSel = makeSelect(LIMIT_PERIOD_OPTIONS, u.quote_limit_period || "ENTIRE_PLAN");
            pGrid.appendChild(makeField("Quote Limit Period", periodSel));
            const customDaysIn = el("input");
            customDaysIn.type = "number";
            customDaysIn.min = "1";
            customDaysIn.max = "3650";
            customDaysIn.value = String(u.quote_limit_custom_days || 30);
            pGrid.appendChild(makeField("Custom Period Days", customDaysIn));
            form.appendChild(pGrid);

            const dGrid = el("div", "form-grid-2");
            const maxDevInput = el("input");
            maxDevInput.type = "number";
            maxDevInput.value = String(u.max_devices ?? 1);
            dGrid.appendChild(makeField("Max Devices (-1 = Unlimited)", maxDevInput));

            const feeIn = el("input");
            feeIn.type = "number";
            feeIn.min = "0";
            feeIn.step = "any";
            feeIn.placeholder = "Standard rate";
            feeIn.value = u.custom_plan_price_ngn != null ? String(u.custom_plan_price_ngn) : "";
            dGrid.appendChild(makeField("Custom Plan Fee (NGN)", feeIn));
            form.appendChild(dGrid);

            const clearFeeLabel = el("label", "check-row");
            const clearFeeChk = el("input");
            clearFeeChk.type = "checkbox";
            clearFeeLabel.appendChild(clearFeeChk);
            clearFeeLabel.appendChild(el("span", "", "Clear custom plan fee"));
            form.appendChild(clearFeeLabel);

            const activeLabel = el("label", "check-row");
            const activeChk = el("input");
            activeChk.type = "checkbox";
            activeChk.checked = Boolean(u.is_active);
            activeLabel.appendChild(activeChk);
            activeLabel.appendChild(el("span", "", "Account Active (uncheck to pause access)"));
            form.appendChild(activeLabel);

            const resetLabel = el("label", "check-row");
            const resetChk = el("input");
            resetChk.type = "checkbox";
            resetLabel.appendChild(resetChk);
            resetLabel.appendChild(el("span", "", "Reset cycle quotes used to 0 (starts new window)"));
            form.appendChild(resetLabel);

            // Verticals & Categories
            const verticalPicker = buildMultiCheckPicker(
                "Allowed Trade Verticals (Pros)",
                getTradesList(),
                u.allowed_verticals || ALL_VERTICALS_CSV
            );
            const categoryPicker = buildMultiCheckPicker(
                "Shop Product Categories (Sellers)",
                getCategoriesList(),
                u.product_categories || ""
            );
            form.appendChild(verticalPicker.wrap);
            form.appendChild(categoryPicker.wrap);

            const notesInput = el("textarea");
            notesInput.rows = 2;
            notesInput.value = u.admin_notes || "";
            form.appendChild(makeField("Admin Notes (Internal only)", notesInput));

            const fb = makeFeedback();
            form.appendChild(fb.node);

            const saveBtn = el("button", "btn btn-primary btn-block", "Save All Changes");
            saveBtn.type = "submit";
            form.appendChild(saveBtn);

            form.addEventListener("submit", async (e) => {
                e.preventDefault();
                const gpsRes = gps.readAndValidate();
                if (!gpsRes.ok) {
                    fb.show(gpsRes.error, true);
                    return;
                }
                const rawMaxDev = Number(maxDevInput.value);
                const maxDevices = rawMaxDev < 0 ? -1 : Math.max(1, rawMaxDev || 1);
                const rawFee = feeIn.value.trim();
                const rawUsed = usedOverrideIn.value.trim();
                const endIso = new Date(endInput.value + "T23:59:59Z").toISOString();

                saveBtn.disabled = true;
                saveBtn.textContent = "Saving…";
                try {
                    await ctx.callRpc("admin_update_subscription", {
                        p_admin_id: session.user.id,
                        p_session_token: session.sessionToken,
                        p_target_user_id: u.id,
                        p_subscription_end_iso: endIso,
                        p_max_quotes: Number(maxQInput.value),
                        p_is_active: activeChk.checked,
                        p_allowed_verticals: verticalPicker.getCsv() || ALL_VERTICALS_CSV,
                        p_reset_quotes_used: resetChk.checked,
                        p_max_devices: maxDevices,
                        p_role: roleSel.value,
                        p_full_name: fullIn.value.trim(),
                        p_business_name: bizIn.value.trim(),
                        p_business_phone: phoneIn.value.trim(),
                        p_business_address: addrIn.value.trim(),
                        p_quotes_used_override: rawUsed !== "" ? Math.max(0, Number(rawUsed) || 0) : null,
                        p_custom_plan_price_ngn: !clearFeeChk.checked && rawFee !== "" ? Math.max(0, Number(rawFee) || 0) : null,
                        p_clear_custom_plan_price: clearFeeChk.checked,
                        p_admin_notes: notesInput.value.trim(),
                        p_quote_limit_period: periodSel.value,
                        p_quote_limit_custom_days: Math.max(1, Math.min(3650, Number(customDaysIn.value) || 30)),
                        p_attendant_name: attIn.value.trim(),
                        p_contact_numbers: extraPhoneIn.value.trim(),
                        p_contact_email: contactEmailIn.value.trim(),
                        p_shop_number: shopNoIn.value.trim(),
                        p_state: stateSel.value,
                        p_lga: lgaSel.value,
                        p_market_or_plaza: marketIn.value.trim(),
                        p_product_categories: categoryPicker.getCsv(),
                        p_latitude: gpsRes.lat,
                        p_longitude: gpsRes.lng,
                        p_clear_location_coordinates: gpsRes.clear
                    });
                    state.adminNotice = "Updated account: " + (bizIn.value.trim() || u.email);
                    close();
                    await loadAdminData(ctx, session);
                    if (typeof ctx.refreshDirectory === "function") ctx.refreshDirectory();
                } catch (err) {
                    fb.show(err.message || "Update failed.", true);
                    saveBtn.disabled = false;
                    saveBtn.textContent = "Save All Changes";
                }
            });
            body.appendChild(form);
        });
    }

    function openAdminResetPwModal(u, ctx, session) {
        ctx.openSimpleModal("Reset Password", u.email, (body, close) => {
            const form = el("form", "portal-form");
            const pw = makePasswordField("New Password (min 6 chars)", "Enter new password", "new-password");
            pw.input.minLength = 6;
            pw.input.required = true;
            form.appendChild(pw.wrap);
            const fb = makeFeedback();
            form.appendChild(fb.node);
            const btn = el("button", "btn btn-primary btn-block", "Update Password & Sign Out Devices");
            btn.type = "submit";
            form.appendChild(btn);
            form.addEventListener("submit", async (e) => {
                e.preventDefault();
                btn.disabled = true;
                try {
                    await ctx.callRpc("admin_reset_user_password", {
                        p_admin_id: session.user.id,
                        p_session_token: session.sessionToken,
                        p_target_user_id: u.id,
                        p_new_password: pw.input.value
                    });
                    fb.show("Password updated. All devices revoked.", false);
                    window.setTimeout(close, 900);
                } catch (err) {
                    fb.show(err.message || "Could not reset password.", true);
                    btn.disabled = false;
                }
            });
            body.appendChild(form);
        });
    }

    function renderAdminCreateUser(container, ctx, session) {
        const card = el("div", "portal-panel");
        card.appendChild(el("h2", "panel-title", "Create New Subscriber Account"));
        const form = el("form", "portal-form");

        const roleSel = makeSelect(
            [
                ["ARTISAN", "Artisan"],
                ["SITE_ENGINEER", "Engineer"],
                ["SELLER", "Seller / Shop"]
            ],
            "ARTISAN"
        );
        form.appendChild(makeField("Account Role", roleSel));

        const g1 = el("div", "form-grid-2");
        const emailIn = el("input");
        emailIn.type = "email";
        emailIn.required = true;
        emailIn.placeholder = "user@example.com";
        g1.appendChild(makeField("Login Email *", emailIn));
        const pw = makePasswordField("Password *", "Min 6 characters", "new-password");
        pw.input.minLength = 6;
        pw.input.required = true;
        g1.appendChild(pw.wrap);
        form.appendChild(g1);

        const g2 = el("div", "form-grid-2");
        const fullIn = el("input");
        fullIn.required = true;
        fullIn.placeholder = "Full Name / Seller Name";
        g2.appendChild(makeField("Full / Seller Name *", fullIn));
        const bizIn = el("input");
        bizIn.required = true;
        bizIn.placeholder = "Business or Shop Name";
        g2.appendChild(makeField("Business / Shop Name *", bizIn));
        form.appendChild(g2);

        const g3 = el("div", "form-grid-2");
        const phoneIn = el("input");
        phoneIn.placeholder = "08012345678";
        g3.appendChild(makeField("Primary Phone", phoneIn));
        const extraPhoneIn = el("input");
        extraPhoneIn.placeholder = "Extra / WhatsApp numbers";
        g3.appendChild(makeField("Extra Contact Numbers", extraPhoneIn));
        form.appendChild(g3);

        const g3b = el("div", "form-grid-2");
        const contactEmailIn = el("input");
        contactEmailIn.placeholder = "Public email for clients";
        g3b.appendChild(makeField("Public Contact Email", contactEmailIn));
        const shopNoIn = el("input");
        shopNoIn.placeholder = "e.g. A-12B (Seller)";
        g3b.appendChild(makeField("Shop / Suite Number", shopNoIn));
        form.appendChild(g3b);

        const g3c = el("div", "form-grid-2");
        const attIn = el("input");
        attIn.placeholder = "Sales attendant name";
        g3c.appendChild(makeField("Sales Attendant", attIn));
        const addrIn = el("input");
        addrIn.placeholder = "Street address or plaza";
        g3c.appendChild(makeField("Street Address", addrIn));
        form.appendChild(g3c);

        const g4 = el("div", "form-grid-2");
        const stateSel = buildStateSelect("");
        g4.appendChild(makeField("State", stateSel));
        const lgaSel = buildLgaSelect(stateSel, "");
        g4.appendChild(makeField("LGA", lgaSel));
        form.appendChild(g4);

        const marketIn = el("input");
        marketIn.placeholder = "e.g. Dei-Dei Building Materials Market";
        form.appendChild(makeField("Market / Plaza / Area", marketIn));

        const gps = buildGpsFields(null, null, false);
        form.appendChild(gps.wrap);

        const g5 = el("div", "form-grid-2");
        const endIn = el("input");
        endIn.type = "date";
        endIn.value = toDateInputValue("");
        g5.appendChild(makeField("Expiry Date *", endIn));
        const maxQIn = el("input");
        maxQIn.type = "number";
        maxQIn.value = "-1";
        g5.appendChild(makeField("Max Quotes (-1 = Unlimited)", maxQIn));
        form.appendChild(g5);

        const g6 = el("div", "form-grid-2");
        const periodSel = makeSelect(LIMIT_PERIOD_OPTIONS, "ENTIRE_PLAN");
        g6.appendChild(makeField("Quote Limit Period", periodSel));
        const customDaysIn = el("input");
        customDaysIn.type = "number";
        customDaysIn.min = "1";
        customDaysIn.max = "3650";
        customDaysIn.value = "30";
        g6.appendChild(makeField("Custom Period Days", customDaysIn));
        form.appendChild(g6);

        const g7 = el("div", "form-grid-2");
        const maxDevIn = el("input");
        maxDevIn.type = "number";
        maxDevIn.value = "1";
        g7.appendChild(makeField("Max Devices (-1 = Unlimited)", maxDevIn));
        const feeIn = el("input");
        feeIn.type = "number";
        feeIn.min = "0";
        feeIn.step = "any";
        feeIn.placeholder = "Optional custom fee";
        g7.appendChild(makeField("Custom Plan Fee (NGN)", feeIn));
        form.appendChild(g7);

        const verticalPicker = buildMultiCheckPicker("Allowed Trade Verticals", getTradesList(), ALL_VERTICALS_CSV);
        const categoryPicker = buildMultiCheckPicker("Shop Product Categories (for Sellers)", getCategoriesList(), "");
        form.appendChild(verticalPicker.wrap);
        form.appendChild(categoryPicker.wrap);

        const notesIn = el("textarea");
        notesIn.rows = 2;
        notesIn.placeholder = "Internal admin notes (never shown to clients)";
        form.appendChild(makeField("Admin Notes", notesIn));

        const fb = makeFeedback();
        form.appendChild(fb.node);
        const btn = el("button", "btn btn-primary btn-block", "Create Account");
        btn.type = "submit";
        form.appendChild(btn);

        form.addEventListener("submit", async (e) => {
            e.preventDefault();
            const gpsRes = gps.readAndValidate();
            if (!gpsRes.ok) {
                fb.show(gpsRes.error, true);
                return;
            }
            const rawMaxDev = Number(maxDevIn.value);
            const maxDevices = rawMaxDev < 0 ? -1 : Math.max(1, rawMaxDev || 1);
            const rawFee = feeIn.value.trim();

            btn.disabled = true;
            btn.textContent = "Creating…";
            try {
                await ctx.callRpc("admin_create_user", {
                    p_admin_id: session.user.id,
                    p_session_token: session.sessionToken,
                    p_email: emailIn.value.trim().toLowerCase(),
                    p_password: pw.input.value,
                    p_full_name: fullIn.value.trim(),
                    p_business_name: bizIn.value.trim(),
                    p_business_phone: phoneIn.value.trim(),
                    p_business_address: addrIn.value.trim(),
                    p_role: roleSel.value,
                    p_subscription_end_iso: new Date(endIn.value + "T23:59:59Z").toISOString(),
                    p_max_quotes: Number(maxQIn.value),
                    p_allowed_verticals: verticalPicker.getCsv() || ALL_VERTICALS_CSV,
                    p_max_devices: maxDevices,
                    p_custom_plan_price_ngn: rawFee !== "" ? Math.max(0, Number(rawFee) || 0) : null,
                    p_admin_notes: notesIn.value.trim(),
                    p_quote_limit_period: periodSel.value,
                    p_quote_limit_custom_days: Math.max(1, Math.min(3650, Number(customDaysIn.value) || 30)),
                    p_attendant_name: attIn.value.trim(),
                    p_contact_numbers: extraPhoneIn.value.trim(),
                    p_contact_email: contactEmailIn.value.trim(),
                    p_shop_number: shopNoIn.value.trim(),
                    p_state: stateSel.value,
                    p_lga: lgaSel.value,
                    p_market_or_plaza: marketIn.value.trim(),
                    p_product_categories: categoryPicker.getCsv(),
                    p_latitude: gpsRes.lat,
                    p_longitude: gpsRes.lng
                });
                state.adminNotice = "Account created for " + (bizIn.value.trim() || emailIn.value.trim()) + ".";
                state.adminTab = "users";
                await loadAdminData(ctx, session);
                if (typeof ctx.refreshDirectory === "function") ctx.refreshDirectory();
            } catch (err) {
                fb.show(err.message || "Could not create user.", true);
                btn.disabled = false;
                btn.textContent = "Create Account";
            }
        });

        card.appendChild(form);
        container.appendChild(card);
    }

    async function loadAdminAdverts(ctx, session) {
        if (!ctx.isConfigured() || state.adminAdvertsLoading) return;
        state.adminAdvertsLoading = true;
        try {
            const rows = await ctx.callRpc("admin_list_adverts", {
                p_admin_id: session.user.id,
                p_session_token: session.sessionToken
            });
            state.adminAdverts = Array.isArray(rows) ? rows : [];
        } catch (err) {
            state.adminError = err && err.message ? err.message : "Could not load advert subscriptions.";
        } finally {
            state.adminAdvertsLoading = false;
            ctx.render();
        }
    }

    function openAdvertEditorModal(advert, ctx, session) {
        const isEdit = Boolean(advert);
        ctx.openSimpleModal(isEdit ? "Edit Advert Subscription" : "New Advert Subscription", "Sponsored banner placement on Home, Service Space, Materials Market & Tool Market", (body, close) => {
            const form = el("form", "portal-form");
            const titleIn = el("input");
            titleIn.required = true;
            titleIn.value = (advert && advert.title) || "";
            form.appendChild(makeField("Advert Headline *", titleIn));

            const subIn = el("input");
            subIn.value = (advert && advert.subtitle) || "";
            form.appendChild(makeField("Short Subtitle / Offer", subIn));

            const advNameIn = el("input");
            advNameIn.required = true;
            advNameIn.value = (advert && advert.business_name) || "";
            form.appendChild(makeField("Advertiser / Business Name *", advNameIn));

            const g1 = el("div", "form-grid-2");
            const placementSel = makeSelect(
                [
                    ["ALL", "All Placements"],
                    ["HOME_HERO", "Home Hero"],
                    ["SERVICE_PLACE", "Service Space"],
                    ["MATERIALS_PLACE", "Materials Market"],
                    ["TOOL_MARKET", "Tool Market"]
                ],
                (advert && advert.placement) || "ALL"
            );
            g1.appendChild(makeField("Placement", placementSel));
            const priceIn = el("input");
            priceIn.type = "number";
            priceIn.min = "0";
            priceIn.value = advert ? String(advert.plan_price_ngn || 0) : "0";
            g1.appendChild(makeField("Fee (NGN)", priceIn));
            form.appendChild(g1);

            let bannerField = null;
            let fallbackBannerInput = null;
            const cloudHelper = window.SITESABI_CLOUDINARY;
            if (cloudHelper && typeof cloudHelper.createUploadField === "function") {
                bannerField = cloudHelper.createUploadField({
                    label: "Banner Image (Cloudinary Free / HTTPS URL)",
                    initialUrl: (advert && advert.banner_image_url) || "",
                    folder: "sitesabi/adverts"
                });
                form.appendChild(bannerField.el);
            } else {
                fallbackBannerInput = el("input");
                fallbackBannerInput.type = "url";
                fallbackBannerInput.value = (advert && advert.banner_image_url) || "";
                form.appendChild(makeField("Banner Image URL (HTTPS)", fallbackBannerInput));
            }

            const gTarget1 = el("div", "form-grid-2");
            const adTierSel = makeSelect(
                [
                    ["ALL_USERS", "All Users"],
                    ["VERTICAL_GUEST", "Guest Vertical"],
                    ["TARGETED_LOCAL", "Targeted Local"]
                ],
                (advert && advert.ad_tier) || "ALL_USERS"
            );
            gTarget1.appendChild(makeField("Advert Tier", adTierSel));
            const audienceSel = makeSelect(
                [
                    ["ALL", "All Audiences"],
                    ["UNREGISTERED", "Unregistered Guests"],
                    ["ARTISAN", "Artisans"],
                    ["SITE_ENGINEER", "Site Engineers"],
                    ["SELLER", "Shop Owners"],
                    ["CLIENT", "Clients"]
                ],
                (advert && advert.target_audience) || "ALL"
            );
            gTarget1.appendChild(makeField("Target Audience", audienceSel));
            form.appendChild(gTarget1);

            const gTarget2 = el("div", "form-grid-2");
            const targetVerticalIn = el("input");
            targetVerticalIn.placeholder = "blank = all verticals";
            targetVerticalIn.value = (advert && advert.target_vertical) || "";
            gTarget2.appendChild(makeField("Target Vertical", targetVerticalIn));
            const targetStateIn = el("input");
            targetStateIn.placeholder = "e.g. Lagos";
            targetStateIn.value = (advert && advert.target_state) || "";
            gTarget2.appendChild(makeField("Target State", targetStateIn));
            form.appendChild(gTarget2);

            const gTarget3 = el("div", "form-grid-2");
            const targetLgaIn = el("input");
            targetLgaIn.placeholder = "optional LGA";
            targetLgaIn.value = (advert && advert.target_lga) || "";
            gTarget3.appendChild(makeField("Target LGA", targetLgaIn));
            const targetPlaceIn = el("input");
            targetPlaceIn.placeholder = "optional market/place";
            targetPlaceIn.value = (advert && advert.target_place) || "";
            gTarget3.appendChild(makeField("Target Market / Place", targetPlaceIn));
            form.appendChild(gTarget3);

            const g2 = el("div", "form-grid-2");
            const targetUrlIn = el("input");
            targetUrlIn.type = "url";
            targetUrlIn.placeholder = "https://...";
            targetUrlIn.value = (advert && advert.target_url) || "";
            g2.appendChild(makeField("Target Link (Optional)", targetUrlIn));
            const phoneIn = el("input");
            phoneIn.value = (advert && advert.contact_phone) || "";
            g2.appendChild(makeField("Call Phone", phoneIn));
            form.appendChild(g2);

            const waIn = el("input");
            waIn.placeholder = "Defaults to Call Phone";
            waIn.value = (advert && advert.contact_whatsapp) || "";
            form.appendChild(makeField("WhatsApp Number", waIn));

            const g3 = el("div", "form-grid-2");
            const startIn = el("input");
            startIn.type = "date";
            startIn.value = advert && advert.start_at ? String(advert.start_at).slice(0, 10) : new Date().toISOString().slice(0, 10);
            g3.appendChild(makeField("Start Date", startIn));
            const endIn = el("input");
            endIn.type = "date";
            endIn.value = advert && advert.end_at ? String(advert.end_at).slice(0, 10) : new Date(Date.now() + 30 * 86400000).toISOString().slice(0, 10);
            g3.appendChild(makeField("End Date", endIn));
            form.appendChild(g3);

            const g4 = el("div", "form-grid-2");
            const prioIn = el("input");
            prioIn.type = "number";
            prioIn.value = advert ? String(advert.priority || 0) : "10";
            g4.appendChild(makeField("Priority (higher = first)", prioIn));
            const activeWrap = el("label", "check-row");
            activeWrap.style.marginTop = "22px";
            const activeChk = el("input");
            activeChk.type = "checkbox";
            activeChk.checked = advert ? Boolean(advert.is_active) : true;
            activeWrap.appendChild(activeChk);
            activeWrap.appendChild(el("span", "", "Active"));
            g4.appendChild(activeWrap);
            form.appendChild(g4);

            const notesIn = el("input");
            notesIn.value = (advert && advert.notes) || "";
            form.appendChild(makeField("Admin Notes (Optional)", notesIn));

            const fb = makeFeedback();
            form.appendChild(fb.node);
            const saveBtn = el("button", "btn btn-primary btn-block", isEdit ? "Update Advert" : "Create Advert");
            saveBtn.type = "submit";
            form.appendChild(saveBtn);

            form.addEventListener("submit", async (e) => {
                e.preventDefault();
                saveBtn.disabled = true;
                try {
                    const startIso = startIn.value ? new Date(startIn.value + "T00:00:00Z").toISOString() : new Date().toISOString();
                    const endIso = endIn.value ? new Date(endIn.value + "T23:59:59Z").toISOString() : new Date(Date.now() + 30 * 86400000).toISOString();
                    const callPhone = phoneIn.value.trim();
                    const waPhone = waIn.value.trim() || callPhone;
                    await ctx.callRpc("admin_upsert_advert", {
                        p_admin_id: session.user.id,
                        p_session_token: session.sessionToken,
                        p_advert_uid: isEdit ? advert.advert_uid : ("ad-" + Date.now() + "-" + Math.random().toString(16).slice(2, 7)),
                        p_owner_user_id: (advert && advert.owner_user_id) || null,
                        p_business_name: advNameIn.value.trim(),
                        p_title: titleIn.value.trim(),
                        p_subtitle: subIn.value.trim(),
                        p_placement: placementSel.value,
                        p_banner_image_url: bannerField ? bannerField.getValue() : fallbackBannerInput.value.trim(),
                        p_target_url: targetUrlIn.value.trim(),
                        p_contact_phone: callPhone,
                        p_plan_price_ngn: Math.max(0, Number(priceIn.value) || 0),
                        p_start_iso: startIso,
                        p_end_iso: endIso,
                        p_priority: Number(prioIn.value) || 0,
                        p_is_active: activeChk.checked,
                        p_notes: notesIn.value.trim(),
                        p_ad_tier: adTierSel.value,
                        p_target_audience: audienceSel.value,
                        p_target_vertical: targetVerticalIn.value.trim(),
                        p_target_state: targetStateIn.value.trim(),
                        p_target_lga: targetLgaIn.value.trim(),
                        p_target_place: targetPlaceIn.value.trim(),
                        p_contact_whatsapp: waPhone
                    });
                    state.adminNotice = isEdit ? "Advert subscription updated." : "Advert subscription created.";
                    close();
                    await loadAdminAdverts(ctx, session);
                } catch (err) {
                    fb.show(err.message || "Could not save advert.", true);
                    saveBtn.disabled = false;
                }
            });
            body.appendChild(form);
        });
    }

    function renderAdminAdvertsTab(container, ctx, session) {
        const topRow = el("div", "compact-filter-row");
        const addBtn = el("button", "btn btn-primary btn-sm", "+ New Advert Subscription");
        addBtn.type = "button";
        addBtn.addEventListener("click", () => openAdvertEditorModal(null, ctx, session));
        const refBtn = el("button", "btn btn-sm", "↻ Refresh");
        refBtn.type = "button";
        refBtn.addEventListener("click", () => loadAdminAdverts(ctx, session));
        topRow.appendChild(addBtn);
        topRow.appendChild(refBtn);
        container.appendChild(topRow);

        const list = el("div", "compact-card-list");
        if (state.adminAdvertsLoading && state.adminAdverts.length === 0) {
            list.appendChild(window.SITESABI_SKELETON ? window.SITESABI_SKELETON("compact", 3, "Loading advert subscriptions…") : el("div", "loading-card", "Loading advert subscriptions…"));
            container.appendChild(list);
            return;
        }
        if (state.adminAdverts.length === 0) {
            list.appendChild(el("div", "empty-card", "No advert subscriptions yet. Tap + New Advert Subscription to publish a banner."));
            container.appendChild(list);
            return;
        }
        state.adminAdverts.forEach((ad) => {
            const card = el("div", "compact-card");
            const head = el("div", "compact-card-top");
            const info = el("div");
            info.appendChild(el("strong", "", ad.title || "Advert"));
            info.appendChild(el("div", "dir-card-sub", [ad.business_name || "Sponsor", ad.placement || "ALL", formatNaira(ad.plan_price_ngn || 0)].join(" • ")));
            head.appendChild(info);
            head.appendChild(el("span", ad.is_active ? "chip" : "chip danger", ad.is_active ? "Active" : "Paused"));
            card.appendChild(head);
            const meta = el("div", "tag-row");
            meta.appendChild(el("span", "chip neutral", (ad.ad_tier || "ALL_USERS").replace(/_/g, " ")));
            if (ad.target_audience && ad.target_audience !== "ALL") meta.appendChild(el("span", "chip neutral", ad.target_audience));
            if (ad.target_vertical) meta.appendChild(el("span", "chip neutral", ad.target_vertical));
            if (ad.target_state) meta.appendChild(el("span", "chip neutral", [ad.target_state, ad.target_lga, ad.target_place].filter(Boolean).join(" • ")));
            meta.appendChild(el("span", "chip neutral", formatDate(ad.start_at) + " → " + formatDate(ad.end_at)));
            meta.appendChild(el("span", "chip neutral", "Priority " + (ad.priority || 0)));
            card.appendChild(meta);
            const actions = el("div", "compact-actions");
            const editBtn = el("button", "btn btn-sm btn-primary", "Edit");
            editBtn.type = "button";
            editBtn.addEventListener("click", () => openAdvertEditorModal(ad, ctx, session));
            const delBtn = el("button", "btn btn-sm btn-ghost", "Delete");
            delBtn.type = "button";
            delBtn.addEventListener("click", async () => {
                delBtn.disabled = true;
                try {
                    await ctx.callRpc("admin_delete_advert", {
                        p_admin_id: session.user.id,
                        p_session_token: session.sessionToken,
                        p_advert_uid: ad.advert_uid
                    });
                    state.adminNotice = "Advert deleted.";
                    await loadAdminAdverts(ctx, session);
                } catch (err) {
                    state.adminError = err && err.message ? err.message : "Could not delete advert.";
                    ctx.render();
                }
            });
            actions.appendChild(editBtn);
            actions.appendChild(delBtn);
            card.appendChild(actions);
            list.appendChild(card);
        });
        container.appendChild(list);
    }

    function renderAdminOwnerSettings(container, ctx, session) {
        const s = state.ownerSettings || {};
        const card = el("div", "portal-panel");
        card.appendChild(el("h2", "panel-title", "Owner Contact, Payment & Rate Schedule"));
        if (s.updated_at) {
            card.appendChild(el("p", "panel-sub", "Last updated: " + formatDate(s.updated_at)));
        }

        const form = el("form", "portal-form");

        const g1 = el("div", "form-grid-2");
        const phoneIn = el("input");
        phoneIn.value = s.owner_contact_phone || "";
        g1.appendChild(makeField("Owner Call Number", phoneIn));
        const waIn = el("input");
        waIn.value = s.owner_whatsapp_number || "";
        g1.appendChild(makeField("Owner WhatsApp Number", waIn));
        form.appendChild(g1);

        const g2 = el("div", "form-grid-2");
        const bankIn = el("input");
        bankIn.value = s.owner_bank_name || "";
        g2.appendChild(makeField("Bank Name", bankIn));
        const accNoIn = el("input");
        accNoIn.value = s.owner_account_number || "";
        g2.appendChild(makeField("Account Number", accNoIn));
        form.appendChild(g2);

        const accNameIn = el("input");
        accNameIn.value = s.owner_account_name || "";
        form.appendChild(makeField("Account Name", accNameIn));

        const instrIn = el("textarea");
        instrIn.rows = 3;
        instrIn.value = s.owner_payment_instructions || "";
        form.appendChild(makeField("Payment Instructions", instrIn));

        // Full Rate Schedule (preserves all 17 RPC params — never silently resets Android settings!)
        form.appendChild(el("h3", "modal-section-title", "Subscription Rate Schedule"));

        const r1 = el("div", "form-grid-2");
        const timeUnitSel = makeSelect(RATE_TIME_UNIT_OPTIONS, s.rate_time_unit || "PER_DAY");
        r1.appendChild(makeField("Time Rate Unit", timeUnitSel));
        const timeCustomDaysIn = el("input");
        timeCustomDaysIn.type = "number";
        timeCustomDaysIn.min = "1";
        timeCustomDaysIn.max = "3650";
        timeCustomDaysIn.value = String(s.rate_time_custom_days || 1);
        r1.appendChild(makeField("Custom Time Days", timeCustomDaysIn));
        form.appendChild(r1);

        const r2 = el("div", "form-grid-2");
        const timeAmountIn = el("input");
        timeAmountIn.type = "number";
        timeAmountIn.min = "0";
        timeAmountIn.step = "any";
        timeAmountIn.value = String(s.rate_time_amount_ngn || s.rate_per_day_ngn || 0);
        r2.appendChild(makeField("Amount per Time Unit (NGN)", timeAmountIn));
        const perDayIn = el("input");
        perDayIn.type = "number";
        perDayIn.min = "0";
        perDayIn.step = "any";
        perDayIn.value = String(s.rate_per_day_ngn || 0);
        r2.appendChild(makeField("Fallback Rate / Day (NGN)", perDayIn));
        form.appendChild(r2);

        const r3 = el("div", "form-grid-2");
        const perVertIn = el("input");
        perVertIn.type = "number";
        perVertIn.min = "0";
        perVertIn.step = "any";
        perVertIn.value = String(s.rate_per_vertical_ngn || 0);
        r3.appendChild(makeField("Rate per Vertical (NGN)", perVertIn));
        const perQuoteIn = el("input");
        perQuoteIn.type = "number";
        perQuoteIn.min = "0";
        perQuoteIn.step = "any";
        perQuoteIn.value = String(s.rate_per_quote_ngn || 0);
        r3.appendChild(makeField("Rate per Quote Pack (NGN)", perQuoteIn));
        form.appendChild(r3);

        const r4 = el("div", "form-grid-2");
        const quotesPerUnitIn = el("input");
        quotesPerUnitIn.type = "number";
        quotesPerUnitIn.min = "1";
        quotesPerUnitIn.value = String(s.quotes_per_rate_unit || 1);
        r4.appendChild(makeField("Quotes per Pack", quotesPerUnitIn));
        const quotePeriodSel = makeSelect(LIMIT_PERIOD_OPTIONS, s.rate_quote_period || "ENTIRE_PLAN");
        r4.appendChild(makeField("Quote Pack Window", quotePeriodSel));
        form.appendChild(r4);

        const quoteCustomDaysIn = el("input");
        quoteCustomDaysIn.type = "number";
        quoteCustomDaysIn.min = "1";
        quoteCustomDaysIn.max = "3650";
        quoteCustomDaysIn.value = String(s.rate_quote_custom_days || 30);
        form.appendChild(makeField("Quote Pack Custom Days", quoteCustomDaysIn));

        const fb = makeFeedback();
        form.appendChild(fb.node);
        const btn = el("button", "btn btn-primary btn-block", "Save Owner & Rate Settings");
        btn.type = "submit";
        form.appendChild(btn);

        form.addEventListener("submit", async (e) => {
            e.preventDefault();
            btn.disabled = true;
            btn.textContent = "Saving…";
            try {
                const updated = await ctx.callRpc("admin_update_subscription_settings", {
                    p_admin_id: session.user.id,
                    p_session_token: session.sessionToken,
                    p_owner_contact_phone: phoneIn.value.trim(),
                    p_owner_whatsapp_number: waIn.value.trim(),
                    p_owner_bank_name: bankIn.value.trim(),
                    p_owner_account_number: accNoIn.value.trim(),
                    p_owner_account_name: accNameIn.value.trim(),
                    p_owner_payment_instructions: instrIn.value.trim(),
                    p_rate_per_day_ngn: Math.max(0, Number(perDayIn.value) || 0),
                    p_rate_per_vertical_ngn: Math.max(0, Number(perVertIn.value) || 0),
                    p_rate_per_quote_ngn: Math.max(0, Number(perQuoteIn.value) || 0),
                    p_quotes_per_rate_unit: Math.max(1, Number(quotesPerUnitIn.value) || 1),
                    p_rate_time_unit: timeUnitSel.value,
                    p_rate_time_custom_days: Math.max(1, Math.min(3650, Number(timeCustomDaysIn.value) || 1)),
                    p_rate_time_amount_ngn: Math.max(0, Number(timeAmountIn.value) || 0),
                    p_rate_quote_period: quotePeriodSel.value,
                    p_rate_quote_custom_days: Math.max(1, Math.min(3650, Number(quoteCustomDaysIn.value) || 30))
                });
                state.ownerSettings = Array.isArray(updated) ? updated[0] : s;
                state.ownerSettingsLoaded = true;
                if (typeof ctx.onAdminContactUpdated === "function") {
                    ctx.onAdminContactUpdated(state.ownerSettings);
                }
                fb.show("Owner contact, payment & rate schedule saved.", false);
            } catch (err) {
                fb.show(err.message || "Could not save settings.", true);
            } finally {
                btn.disabled = false;
                btn.textContent = "Save Owner & Rate Settings";
            }
        });

        card.appendChild(form);
        container.appendChild(card);
    }

    // ------------------------------------------------------------------
    // SELLER DASHBOARD (100% Schema Parity)
    // ------------------------------------------------------------------
    async function loadSellerProducts(ctx, session) {
        if (!ctx.isConfigured() || state.sellerLoading) return;
        state.sellerLoading = true;
        try {
            const rows = await ctx.callRpc("list_my_seller_products", {
                p_user_id: session.user.id,
                p_session_token: session.sessionToken
            });
            state.sellerProducts = Array.isArray(rows) ? rows : [];
        } catch (err) {
            state.sellerError = err && err.message ? err.message : "Could not load shop products.";
        } finally {
            state.sellerLoading = false;
            ctx.render();
        }
    }

    function renderSellerDashboard(container, ctx, session) {
        if (state.sellerProducts.length === 0 && !state.sellerLoading && !state.sellerLoadedOnce) {
            state.sellerLoadedOnce = true;
            loadSellerProducts(ctx, session);
        }

        const total = state.sellerProducts.length;
        const inStock = state.sellerProducts.filter((p) => p.is_available && Number(p.stock_quantity) > 0).length;
        const neg = state.sellerProducts.filter((p) => p.is_negotiable).length;

        const kpis = el("div", "kpi-strip compact-kpis");
        [
            ["Products", total],
            ["In Stock", inStock],
            ["Negotiable", neg]
        ].forEach(([lbl, val]) => {
            const box = el("div", "kpi-box");
            box.appendChild(el("div", "kpi-value", String(val)));
            box.appendChild(el("div", "kpi-label", lbl));
            kpis.appendChild(box);
        });
        container.appendChild(kpis);

        container.appendChild(
            buildTabs(
                [
                    { key: "inventory", label: "Inventory (" + total + ")" },
                    { key: "pricelists", label: "Price Lists" },
                    { key: "deals", label: "Flash Deals" },
                    { key: "profile", label: "Shop Profile" },
                    { key: "security", label: "Password" }
                ],
                state.sellerTab,
                (key) => {
                    state.sellerTab = key;
                    ctx.render();
                }
            )
        );

        if (state.sellerNotice) {
            container.appendChild(el("div", "notice-banner success compact-banner", state.sellerNotice));
            state.sellerNotice = "";
        }
        if (state.sellerError) {
            container.appendChild(el("div", "notice-banner error compact-banner", state.sellerError));
            state.sellerError = "";
        }

        if (state.sellerTab === "pricelists") {
            if (window.SITESABI_PRICE_LIST && typeof window.SITESABI_PRICE_LIST.renderSellerPriceListsTab === "function") {
                window.SITESABI_PRICE_LIST.renderSellerPriceListsTab(container, ctx, session, state.sellerProducts);
            } else {
                container.appendChild(el("div", "notice-banner error compact-banner", "Price List Studio failed to load. Please refresh."));
            }
            return;
        }
        if (state.sellerTab === "deals") {
            renderSellerFlashDealsTab(container, ctx, session);
            return;
        }
        if (state.sellerTab === "profile") {
            renderProfileEditor(container, ctx, session, true);
            return;
        }
        if (state.sellerTab === "security") {
            renderPasswordForm(container, ctx, session);
            return;
        }

        const bar = el("div", "compact-filter-row");
        const search = el("input");
        search.type = "search";
        search.placeholder = "Search products, brand, SKU…";
        search.value = state.sellerSearch;
        search.addEventListener("input", () => {
            state.sellerSearch = search.value;
            renderSellerProductList(listWrap, ctx, session);
        });
        const csvBtn = el("button", "btn", hasFeaturedShopAccess(session.user) ? "Bulk CSV" : "Bulk CSV (Featured)");
        csvBtn.type = "button";
        csvBtn.addEventListener("click", () => openBulkCsvModal(ctx, session));
        const addBtn = el("button", "btn btn-primary", "+ Add Item");
        addBtn.type = "button";
        addBtn.addEventListener("click", () => openProductModal(null, ctx, session));
        bar.appendChild(search);
        bar.appendChild(csvBtn);
        bar.appendChild(addBtn);
        container.appendChild(bar);

        const listWrap = el("div", "compact-card-list");
        container.appendChild(listWrap);
        if (state.sellerLoading && state.sellerProducts.length === 0) {
            listWrap.appendChild(window.SITESABI_SKELETON ? window.SITESABI_SKELETON("grid", 4, "Loading your shop inventory…") : el("div", "loading-card", "Loading your shop inventory…"));
        } else {
            renderSellerProductList(listWrap, ctx, session);
        }
    }

    function renderSellerProductList(listWrap, ctx, session) {
        clearNode(listWrap);
        const q = state.sellerSearch.trim().toLowerCase();
        const rows = state.sellerProducts.filter((p) => {
            if (!q) return true;
            return [p.name, p.category, p.brand_or_spec, p.sku_code, p.description, p.unit_label].join(" ").toLowerCase().includes(q);
        });
        if (rows.length === 0) {
            listWrap.appendChild(el("div", "empty-card", "No products listed yet. Tap + Add Item to publish to Materials Market."));
            return;
        }
        rows.forEach((p) => {
            const card = el("article", "dir-card compact-row-card");
            const top = el("div", "dir-card-top");
            const info = el("div", "dir-card-info");
            info.appendChild(el("div", "dir-card-title", p.name));
            info.appendChild(
                el("div", "dir-card-sub", [p.category, p.brand_or_spec].filter(Boolean).join(" • "))
            );
            top.appendChild(info);
            top.appendChild(el("div", "price-pill", formatNaira(p.price_ngn) + "/" + (p.unit_label || "unit")));
            card.appendChild(top);

            if (p.description) {
                card.appendChild(el("div", "dir-card-sub", p.description));
            }

            const tags = el("div", "tag-row");
            tags.appendChild(
                el("span", p.is_available && Number(p.stock_quantity) > 0 ? "chip" : "chip danger",
                    p.is_available && Number(p.stock_quantity) > 0 ? "Qty " + p.stock_quantity : "Out of Stock")
            );
            tags.appendChild(el("span", p.is_negotiable ? "chip brass" : "chip neutral", p.is_negotiable ? "Negotiable" : "Fixed"));
            if ((Number(p.min_order_quantity) || 1) > 1) {
                tags.appendChild(el("span", "chip neutral", "MOQ " + p.min_order_quantity));
            }
            if (p.sku_code) {
                tags.appendChild(el("span", "chip neutral", "SKU " + p.sku_code));
            }
            if (p.updated_at) {
                tags.appendChild(el("span", "chip neutral", "Upd " + formatDate(p.updated_at)));
            }
            card.appendChild(tags);

            const actions = el("div", "compact-actions");
            const editBtn = el("button", "btn btn-sm btn-primary", "Edit");
            editBtn.type = "button";
            editBtn.addEventListener("click", () => openProductModal(p, ctx, session));
            const delBtn = el("button", "btn btn-sm btn-danger-outline", "Delete");
            delBtn.type = "button";
            delBtn.addEventListener("click", async () => {
                const confirmed = window.SITESABI_SAFE && typeof window.SITESABI_SAFE.confirmDialog === "function"
                    ? await window.SITESABI_SAFE.confirmDialog({
                        title: "Remove Product",
                        message: "Delete \"" + p.name + "\" from your shop? This cannot be undone.",
                        confirmLabel: "Delete",
                        cancelLabel: "Keep Item",
                        danger: true
                    })
                    : false;
                if (!confirmed) return;
                delBtn.disabled = true;
                try {
                    await ctx.callRpc("delete_my_seller_product", {
                        p_user_id: session.user.id,
                        p_session_token: session.sessionToken,
                        p_product_uid: p.product_uid
                    });
                    state.sellerProducts = state.sellerProducts.filter((x) => x.product_uid !== p.product_uid);
                    state.sellerNotice = "Removed \"" + p.name + "\" from your shop.";
                    ctx.render();
                    if (typeof ctx.refreshDirectory === "function") ctx.refreshDirectory();
                } catch (err) {
                    state.sellerError = err && err.message ? err.message : "Could not delete product.";
                    ctx.render();
                }
            });
            actions.appendChild(editBtn);
            actions.appendChild(delBtn);
            card.appendChild(actions);
            listWrap.appendChild(card);
        });
    }

    function openProductModal(product, ctx, session) {
        const isEdit = Boolean(product);
        const cats = getCategoriesList().slice();
        if (product && product.category && !cats.includes(product.category)) {
            cats.unshift(product.category);
        }

        ctx.openSimpleModal(isEdit ? "Edit Product" : "Add Product", session.user.business_name || "Shop Inventory", (body, close) => {
            const form = el("form", "portal-form");
            if (isEdit && (product.created_at || product.updated_at)) {
                form.appendChild(el("div", "device-hint", "Created: " + formatDate(product.created_at) + " • Updated: " + formatDate(product.updated_at)));
            }

            const nameIn = el("input");
            nameIn.required = true;
            nameIn.value = (product && product.name) || "";
            nameIn.placeholder = "e.g. Dangote Cement 50kg";
            form.appendChild(makeField("Product Name *", nameIn));

            const catSel = makeSelect(cats.map((c) => [c, c]), (product && product.category) || cats[0]);
            form.appendChild(makeField("Category", catSel));

            const g1 = el("div", "form-grid-2");
            const priceIn = el("input");
            priceIn.type = "number";
            priceIn.min = "0";
            priceIn.step = "any";
            priceIn.required = true;
            priceIn.value = product ? String(product.price_ngn) : "";
            g1.appendChild(makeField("Price (NGN) *", priceIn));
            const qtyIn = el("input");
            qtyIn.type = "number";
            qtyIn.min = "0";
            qtyIn.required = true;
            qtyIn.value = product ? String(product.stock_quantity) : "10";
            g1.appendChild(makeField("Stock Qty *", qtyIn));
            form.appendChild(g1);

            const g2 = el("div", "form-grid-2");
            const unitIn = el("input");
            unitIn.value = (product && product.unit_label) || "piece";
            unitIn.placeholder = "bag, length, piece";
            g2.appendChild(makeField("Unit Label", unitIn));
            const moqIn = el("input");
            moqIn.type = "number";
            moqIn.min = "1";
            moqIn.value = product ? String(product.min_order_quantity || 1) : "1";
            g2.appendChild(makeField("Min Order Qty", moqIn));
            form.appendChild(g2);

            const g3 = el("div", "form-grid-2");
            const brandIn = el("input");
            brandIn.value = (product && product.brand_or_spec) || "";
            brandIn.placeholder = "Brand / gauge / size";
            g3.appendChild(makeField("Brand / Spec", brandIn));
            const skuIn = el("input");
            skuIn.value = (product && product.sku_code) || "";
            g3.appendChild(makeField("SKU Code", skuIn));
            form.appendChild(g3);

            const availLabel = el("label", "check-row");
            const availChk = el("input");
            availChk.type = "checkbox";
            availChk.checked = product ? Boolean(product.is_available) : true;
            availLabel.appendChild(availChk);
            availLabel.appendChild(el("span", "", "Available for sale"));
            form.appendChild(availLabel);

            const negLabel = el("label", "check-row");
            const negChk = el("input");
            negChk.type = "checkbox";
            negChk.checked = product ? Boolean(product.is_negotiable) : false;
            negLabel.appendChild(negChk);
            negLabel.appendChild(el("span", "", "Price is negotiable"));
            form.appendChild(negLabel);

            const descIn = el("textarea");
            descIn.rows = 2;
            descIn.value = (product && product.description) || "";
            form.appendChild(makeField("Short Description", descIn));

            const prodLockReason = getMediaUploadLockReason(session.user);
            let imageField = null;
            let fallbackImageIn = null;
            const r2Media = window.SITESABI_MEDIA || window.BUILDAHIA_MEDIA;
            if (r2Media && typeof r2Media.createUploadField === "function") {
                imageField = r2Media.createUploadField({
                    label: "Product Photo (Cloudflare R2 / HTTPS URL)",
                    initialUrl: (product && product.image_url) || "",
                    folder: "products",
                    session: session,
                    lockedReason: prodLockReason
                });
                form.appendChild(imageField.el);
            } else {
                fallbackImageIn = el("input");
                fallbackImageIn.type = "url";
                fallbackImageIn.value = (product && product.image_url) || "";
                fallbackImageIn.disabled = Boolean(prodLockReason);
                form.appendChild(makeField("Product Photo URL (HTTPS)", fallbackImageIn));
            }

            const fb = makeFeedback();
            form.appendChild(fb.node);
            const btn = el("button", "btn btn-primary btn-block", isEdit ? "Update Product" : "Publish Product");
            btn.type = "submit";
            form.appendChild(btn);

            form.addEventListener("submit", async (e) => {
                e.preventDefault();
                btn.disabled = true;
                try {
                    const uid = (product && product.product_uid) || ("prod-" + Date.now() + "-" + Math.random().toString(16).slice(2, 7));
                    await ctx.callRpc("upsert_my_seller_product", {
                        p_user_id: session.user.id,
                        p_session_token: session.sessionToken,
                        p_product_uid: uid,
                        p_name: nameIn.value.trim(),
                        p_category: catSel.value,
                        p_brand_or_spec: brandIn.value.trim(),
                        p_sku_code: skuIn.value.trim(),
                        p_description: descIn.value.trim(),
                        p_unit_label: unitIn.value.trim() || "piece",
                        p_price_ngn: Math.max(0, Number(priceIn.value) || 0),
                        p_stock_quantity: Math.max(0, Number(qtyIn.value) || 0),
                        p_is_available: availChk.checked,
                        p_is_negotiable: negChk.checked,
                        p_min_order_quantity: Math.max(1, Number(moqIn.value) || 1)
                    });
                    const imgUrl = imageField ? imageField.getValue() : fallbackImageIn.value.trim();
                    if (imgUrl || (product && product.image_url)) {
                        await ctx.callRpc("update_seller_product_image", {
                            p_user_id: session.user.id,
                            p_session_token: session.sessionToken,
                            p_product_uid: uid,
                            p_image_url: imgUrl
                        });
                    }
                    state.sellerNotice = isEdit ? "Product updated." : "Product published to Materials Market.";
                    close();
                    await loadSellerProducts(ctx, session);
                    if (typeof ctx.refreshDirectory === "function") ctx.refreshDirectory();
                } catch (err) {
                    fb.show(err.message || "Could not save product.", true);
                    btn.disabled = false;
                }
            });
            body.appendChild(form);
        });
    }

    // ------------------------------------------------------------------
    // ARTISAN & ENGINEER DASHBOARD (100% Schema Parity)
    // ------------------------------------------------------------------
    function renderMemberDashboard(container, ctx, session) {
        if (!state.ownerSettingsLoaded && !state.ownerSettingsLoading && ctx.isConfigured()) {
            loadOwnerSettingsOnce(ctx).then(() => {
                if (state.memberTab === "overview") ctx.render();
            });
        }

        const u = session.user;
        const maxQ = Number(u.max_quotes);
        const maxDev = Number(u.max_devices);
        const daysLeft = Math.max(0, Math.ceil((new Date(u.subscription_end).getTime() - Date.now()) / 86400000));

        const kpis = el("div", "kpi-strip compact-kpis");
        [
            ["Days Left", daysLeft],
            ["Quotes", maxQ < 0 ? (u.quotes_used || 0) + "/∞" : (u.quotes_used || 0) + "/" + maxQ],
            ["Devices", (u.active_devices_count || 1) + "/" + (maxDev < 0 ? "∞" : (maxDev || 1))]
        ].forEach(([lbl, val]) => {
            const box = el("div", "kpi-box");
            box.appendChild(el("div", "kpi-value", String(val)));
            box.appendChild(el("div", "kpi-label", lbl));
            kpis.appendChild(box);
        });
        container.appendChild(kpis);

        container.appendChild(
            buildTabs(
                [
                    { key: "overview", label: "Overview" },
                    { key: "alerts", label: "Price Alerts" },
                    { key: "tools", label: "My Tools" },
                    { key: "profile", label: "Profile & GPS" },
                    { key: "security", label: "Password" }
                ],
                state.memberTab,
                (key) => {
                    state.memberTab = key;
                    ctx.render();
                }
            )
        );

        if (state.memberNotice) {
            container.appendChild(el("div", "notice-banner success compact-banner", state.memberNotice));
            state.memberNotice = "";
        }
        if (state.memberError) {
            container.appendChild(el("div", "notice-banner error compact-banner", state.memberError));
            state.memberError = "";
        }

        if (state.memberTab === "alerts") {
            renderMemberPriceAlertsTab(container, ctx, session);
            return;
        }
        if (state.memberTab === "tools") {
            renderMemberToolsTab(container, ctx, session);
            return;
        }
        if (state.memberTab === "profile") {
            renderProfileEditor(container, ctx, session, false);
            return;
        }
        if (state.memberTab === "security") {
            renderPasswordForm(container, ctx, session);
            return;
        }

        const card = el("div", "portal-panel");
        card.appendChild(el("h2", "panel-title", "Verified Member Account"));
        card.appendChild(
            el(
                "p",
                "panel-sub",
                "Your ratings inside Service Space and Materials Market are verified as " + roleLabel(u.role) + " (strictly 1 rating per user or device)."
            )
        );

        const quick = el("div", "compact-actions");
        const spBtn = el("button", "btn btn-primary", "Browse Service Space");
        spBtn.type = "button";
        spBtn.addEventListener("click", () => ctx.navigate({ view: "service-verticals" }));
        const mpBtn = el("button", "btn", "Browse Materials Market");
        mpBtn.type = "button";
        mpBtn.addEventListener("click", () => ctx.navigate({ view: "market-categories" }));
        quick.appendChild(spBtn);
        quick.appendChild(mpBtn);
        card.appendChild(quick);

        const info = el("div", "detail-list");
        info.appendChild(makeDetailRow("Account Status", u.is_active ? "Active" : "Paused"));
        info.appendChild(makeDetailRow("Plan Window", formatDate(u.subscription_start) + " → " + formatDate(u.subscription_end)));
        info.appendChild(makeDetailRow("Quote Limit Rule", limitPeriodLabel(u.quote_limit_period, u.quote_limit_custom_days)));
        info.appendChild(makeDetailRow("Cycle Start", formatDate(u.quote_window_start)));
        if (u.custom_plan_price_ngn != null) {
            info.appendChild(makeDetailRow("Agreed Plan Fee", formatNaira(u.custom_plan_price_ngn)));
        }
        info.appendChild(makeDetailRow("Primary Phone", u.business_phone || "—"));
        if (u.whatsapp_number) info.appendChild(makeDetailRow("WhatsApp Number", u.whatsapp_number));
        if (u.contact_numbers) info.appendChild(makeDetailRow("Extra Numbers", u.contact_numbers));
        info.appendChild(makeDetailRow("Public Email", u.contact_email || "—"));
        info.appendChild(makeDetailRow("Address", u.business_address || "—"));
        info.appendChild(makeDetailRow("Location", [u.market_or_plaza, u.lga, u.state].filter(Boolean).join(", ") || "Not set yet"));
        info.appendChild(
            makeDetailRow(
                "GPS Pin",
                u.latitude != null && u.longitude != null
                    ? Number(u.latitude).toFixed(5) + ", " + Number(u.longitude).toFixed(5) + (u.location_updated_at ? " (" + formatDate(u.location_updated_at) + ")" : "")
                    : "Not pinned yet"
            )
        );
        card.appendChild(info);

        const tradeSet = parseCsvSet(u.allowed_verticals);
        if (tradeSet.size > 0) {
            card.appendChild(el("h3", "modal-section-title", "Enabled Trade Verticals (" + tradeSet.size + ")"));
            const tradeChips = el("div", "tag-row");
            const labelMap = new Map(getTradesList().map((t) => [t.key, t.label]));
            tradeSet.forEach((k) => {
                tradeChips.appendChild(el("span", "chip neutral", labelMap.get(k) || k));
            });
            card.appendChild(tradeChips);
        }

        container.appendChild(card);
        container.appendChild(buildOwnerSupportCard(state.ownerSettings, ctx));
    }

    // ------------------------------------------------------------------
    // SHARED: PROFILE & PASSWORD FORMS (ALL 17 update_my_branding params)
    // ------------------------------------------------------------------
    function renderProfileEditor(container, ctx, session, isSeller) {
        const u = session.user;
        const gApi = window.SITESABI_GROWTH;
        const effTier = gApi && typeof gApi.effectivePlanTier === "function" ? gApi.effectivePlanTier(u) : String(u.plan_tier || "FREE").toUpperCase();
        const inTrial = gApi && typeof gApi.isIn30DayTrial === "function" ? gApi.isIn30DayTrial(u) : false;
        const isFreemium = gApi && typeof gApi.isAutoFallbackFreemium === "function" ? gApi.isAutoFallbackFreemium(u) : effTier === "FREE";
        const sampleSlots = gApi && typeof gApi.defaultSampleSlots === "function" ? gApi.defaultSampleSlots(u) : 0;

        // Live Account & Plan Status Strip (matches Android ProfileSettingsScreen)
        const statusCard = el("div", "portal-plan-strip");
        const sLeft = el("div", "portal-plan-strip-copy");
        sLeft.appendChild(el("span", "chip " + (effTier === "FREE" ? "neutral" : "brass"), inTrial ? "1-MONTH FREE TRIAL (PAID UNLOCKED)" : effTier + " PLAN"));
        sLeft.appendChild(el(
            "p",
            "panel-sub",
            isFreemium
                ? "Freemium active: Display Picture is view-only and uploaded samples stay blurred until you renew."
                : "Edit DP unlocked • Up to " + sampleSlots + " unblurred work/catalog sample slots synced across Android & Web."
        ));
        statusCard.appendChild(sLeft);
        if (String(u.role || "").toUpperCase() !== "ADMIN") {
            const upgBtn = el("button", "btn btn-sm btn-primary", isFreemium ? "Upgrade / Renew Plan" : "View Plans");
            upgBtn.type = "button";
            upgBtn.addEventListener("click", () => { if (ctx.navigate) ctx.navigate({ view: "plans" }); });
            statusCard.appendChild(upgBtn);
        }
        container.appendChild(statusCard);

        const card = el("div", "portal-panel");
        card.appendChild(el("h2", "panel-title", isSeller ? "Shop Profile & GPS Pin" : "Business Profile & GPS Pin"));
        if (u.location_updated_at) {
            card.appendChild(el("p", "panel-sub", "GPS pin last updated: " + formatDate(u.location_updated_at)));
        }
        const form = el("form", "portal-form");

        const g1 = el("div", "form-grid-2");
        const fullIn = el("input");
        fullIn.value = u.full_name || "";
        g1.appendChild(makeField(isSeller ? "Seller / Owner Name" : "Full Name", fullIn));
        const bizIn = el("input");
        bizIn.value = u.business_name || "";
        g1.appendChild(makeField(isSeller ? "Business / Shop Name" : "Business Name", bizIn));
        form.appendChild(g1);

        const g2 = el("div", "form-grid-2");
        const phoneIn = el("input");
        phoneIn.value = u.business_phone || "";
        g2.appendChild(makeField("Primary Phone", phoneIn));
        const waIn = el("input");
        waIn.value = u.whatsapp_number || "";
        waIn.placeholder = "e.g. 08012345678 or +234...";
        g2.appendChild(makeField("Direct WhatsApp Number", waIn));
        form.appendChild(g2);

        const extraPhoneIn = el("input");
        extraPhoneIn.value = u.contact_numbers || "";
        extraPhoneIn.placeholder = "Additional call numbers";
        form.appendChild(makeField("Extra Contact Numbers", extraPhoneIn));

        const emailIn = el("input");
        emailIn.value = u.contact_email || "";
        form.appendChild(makeField("Public Contact Email", emailIn));

        let shopNoIn = null;
        let attIn = null;
        let categoryPicker = null;
        if (isSeller) {
            const gS = el("div", "form-grid-2");
            shopNoIn = el("input");
            shopNoIn.value = u.shop_number || "";
            gS.appendChild(makeField("Shop Number (e.g. A-12B)", shopNoIn));
            attIn = el("input");
            attIn.value = u.attendant_name || "";
            gS.appendChild(makeField("Sales Attendant", attIn));
            form.appendChild(gS);
        }

        const addrIn = el("input");
        addrIn.value = u.business_address || "";
        form.appendChild(makeField("Street Address", addrIn));

        const g3 = el("div", "form-grid-2");
        const stateSel = buildStateSelect(u.state || "");
        g3.appendChild(makeField("State", stateSel));
        const lgaSel = buildLgaSelect(stateSel, u.lga || "");
        g3.appendChild(makeField("LGA", lgaSel));
        form.appendChild(g3);

        const marketIn = el("input");
        marketIn.value = u.market_or_plaza || "";
        form.appendChild(makeField("Market / Plaza / Area", marketIn));

        if (isSeller) {
            categoryPicker = buildMultiCheckPicker("Product Categories Sold", getCategoriesList(), u.product_categories || "");
            form.appendChild(categoryPicker.wrap);
        }

        const gps = buildGpsFields(u.latitude, u.longitude, true);
        form.appendChild(gps.wrap);

        const logoLockReason = getMediaUploadLockReason(u);
        const canEditDpNow = !logoLockReason;
        let logoField = null;
        let fallbackLogoIn = null;
        const r2LogoMedia = window.SITESABI_MEDIA || window.BUILDAHIA_MEDIA;
        if (!canEditDpNow) {
            // Freemium rule: keep Display Picture visible and sharp, WITHOUT the Edit button.
            const dpWrap = el("div", "dp-readonly-card");
            if (u.logo_url) {
                const dpImg = document.createElement("img");
                dpImg.src = u.logo_url;
                dpImg.alt = "Display Picture";
                dpImg.className = "dp-readonly-img";
                dpWrap.appendChild(dpImg);
            }
            const dpMeta = el("div", "");
            dpMeta.appendChild(el("strong", "", "Display Picture (View-Only on Freemium)"));
            dpMeta.appendChild(el("p", "muted", logoLockReason));
            dpWrap.appendChild(dpMeta);
            form.appendChild(dpWrap);
        } else if (r2LogoMedia && typeof r2LogoMedia.createUploadField === "function") {
            logoField = r2LogoMedia.createUploadField({
                label: "Display Picture / Business Logo (Cloudflare R2 / HTTPS URL)",
                initialUrl: u.logo_url || "",
                folder: "logos",
                session: session,
                lockedReason: ""
            });
            form.appendChild(logoField.el);
        } else {
            fallbackLogoIn = el("input");
            fallbackLogoIn.type = "url";
            fallbackLogoIn.value = u.logo_url || "";
            form.appendChild(makeField("Display Picture / Business Logo URL (HTTPS)", fallbackLogoIn));
        }

        const fb = makeFeedback();
        form.appendChild(fb.node);
        const saveBtn = el("button", "btn btn-primary btn-block", "Save Profile");
        saveBtn.type = "submit";
        form.appendChild(saveBtn);

        form.addEventListener("submit", async (e) => {
            e.preventDefault();
            const gpsRes = gps.readAndValidate();
            if (!gpsRes.ok) {
                fb.show(gpsRes.error, true);
                return;
            }
            saveBtn.disabled = true;
            try {
                const rows = await ctx.callRpc("update_my_branding", {
                    p_user_id: session.user.id,
                    p_session_token: session.sessionToken,
                    p_full_name: fullIn.value.trim(),
                    p_business_name: bizIn.value.trim(),
                    p_business_phone: phoneIn.value.trim(),
                    p_business_address: addrIn.value.trim(),
                    p_attendant_name: attIn ? attIn.value.trim() : (u.attendant_name || ""),
                    p_contact_numbers: extraPhoneIn.value.trim(),
                    p_contact_email: emailIn.value.trim(),
                    p_shop_number: shopNoIn ? shopNoIn.value.trim() : (u.shop_number || ""),
                    p_state: stateSel.value,
                    p_lga: lgaSel.value,
                    p_market_or_plaza: marketIn.value.trim(),
                    p_product_categories: categoryPicker ? categoryPicker.getCsv() : (u.product_categories || ""),
                    p_latitude: gpsRes.lat,
                    p_longitude: gpsRes.lng,
                    p_clear_location_coordinates: gpsRes.clear
                });
                const nextLogo = logoField ? logoField.getValue() : (fallbackLogoIn ? fallbackLogoIn.value.trim() : String(u.logo_url || ""));
                const nextWa = waIn.value.trim();
                let updated = Array.isArray(rows) ? rows[0] : null;
                if (updated) {
                    session = saveSession(updated, updated.session_token || session.sessionToken);
                    if (typeof ctx.onAuthChanged === "function") ctx.onAuthChanged(session);
                }
                const partialWarnings = [];
                if (canEditDpNow && nextLogo !== String(u.logo_url || "")) {
                    try {
                        await ctx.callRpc("update_my_logo", {
                            p_user_id: session.user.id,
                            p_session_token: session.sessionToken,
                            p_logo_url: nextLogo
                        });
                        if (updated) updated.logo_url = nextLogo;
                    } catch (logoErr) {
                        partialWarnings.push("Logo: " + (logoErr.message || "could not update"));
                    }
                }
                if (nextWa !== String(u.whatsapp_number || "")) {
                    try {
                        await ctx.callRpc("update_my_whatsapp_number", {
                            p_user_id: session.user.id,
                            p_session_token: session.sessionToken,
                            p_whatsapp_number: nextWa
                        });
                        if (updated) updated.whatsapp_number = nextWa;
                    } catch (waErr) {
                        partialWarnings.push("WhatsApp: " + (waErr.message || "could not update"));
                    }
                }
                if (updated) {
                    const nextSession = saveSession(updated, updated.session_token || session.sessionToken);
                    if (typeof ctx.onAuthChanged === "function") ctx.onAuthChanged(nextSession);
                }
                fb.show(
                    partialWarnings.length
                        ? "Business info saved, with note — " + partialWarnings.join(" • ")
                        : "Profile, WhatsApp, logo & GPS location saved live across Android & Web.",
                    partialWarnings.length > 0
                );
                if (typeof ctx.refreshDirectory === "function") ctx.refreshDirectory();
            } catch (err) {
                fb.show(err.message || "Could not update profile.", true);
            } finally {
                saveBtn.disabled = false;
            }
        });

        card.appendChild(form);
        container.appendChild(card);
        if (window.SITESABI_GROWTH && typeof window.SITESABI_GROWTH.renderPortfolioSamplesSection === "function") {
            window.SITESABI_GROWTH.renderPortfolioSamplesSection(container, ctx, u);
        }
    }

    // ------------------------------------------------------------------
    // SELLER: BULK CSV PRICE IMPORT & FLASH DEALS
    // ------------------------------------------------------------------
    function openBulkCsvModal(ctx, session) {
        if (!hasFeaturedShopAccess(session.user)) {
            ctx.openSimpleModal("Featured Shop Feature", "Bulk CSV Price Import", (body) => {
                body.appendChild(el("div", "notice-banner error", "Upgrade to Featured Shop (PAID) or Featured Top (PREMIUM) to bulk import prices via CSV."));
            });
            return;
        }
        ctx.openSimpleModal("Bulk CSV Price Import", "Up to 200 items per batch", (body, close) => {
            const form = el("form", "portal-form");
            form.appendChild(el("p", "panel-sub", "Format: name,category,brand_or_spec,sku_code,unit_label,price_ngn,stock_quantity,is_available,is_negotiable"));
            const ta = el("textarea");
            ta.rows = 7;
            ta.placeholder = "Dangote Cement 50kg,Cement & Aggregates,42.5R,DC50,bag,9500,120,true,false";
            form.appendChild(makeField("Paste CSV Rows", ta));
            const fb = makeFeedback();
            form.appendChild(fb.node);
            const btn = el("button", "btn btn-primary btn-block", "Import Prices");
            btn.type = "submit";
            form.appendChild(btn);
            form.addEventListener("submit", async (e) => {
                e.preventDefault();
                const items = parseBulkPriceCsv(ta.value);
                if (items.length === 0) {
                    fb.show("Paste at least one valid CSV product row.", true);
                    return;
                }
                btn.disabled = true;
                try {
                    const res = await ctx.callRpc("bulk_upsert_seller_products", {
                        p_user_id: session.user.id,
                        p_session_token: session.sessionToken,
                        p_items: items
                    });
                    if (window.SITESABI_TURSO && window.SITESABI_TURSO.isConfigured()) {
                        try { await window.SITESABI_TURSO.bulkUpsertSellerProducts(items, session); } catch (_te) {}
                    }
                    const row = Array.isArray(res) ? res[0] : (res || {});
                    state.sellerNotice = "Imported " + (row.imported_count || items.length) + " item(s), updated " + (row.updated_count || 0) + ", logged " + (row.price_changes_logged || 0) + " price change(s).";
                    close();
                    await loadSellerProducts(ctx, session);
                    if (typeof ctx.refreshDirectory === "function") ctx.refreshDirectory();
                } catch (err) {
                    fb.show(err.message || "Bulk import failed.", true);
                    btn.disabled = false;
                }
            });
            body.appendChild(form);
        });
    }

    async function loadSellerDeals(ctx, session) {
        if (!ctx.isConfigured() || state.sellerDealsLoading) return;
        state.sellerDealsLoading = true;
        try {
            const rows = await ctx.callRpc("list_my_flash_deals", {
                p_user_id: session.user.id,
                p_session_token: session.sessionToken
            });
            state.sellerDeals = Array.isArray(rows) ? rows : [];
        } catch (err) {
            state.sellerError = err && err.message ? err.message : "Could not load flash deals.";
        } finally {
            state.sellerDealsLoading = false;
            ctx.render();
        }
    }

    function renderSellerFlashDealsTab(container, ctx, session) {
        const card = el("div", "portal-panel");
        card.appendChild(el("h2", "panel-title", "Flash Deals & Promos"));
        if (!hasFeaturedShopAccess(session.user)) {
            card.appendChild(el("div", "notice-banner error", "Flash Deals require Featured Shop (PAID) or Featured Top (PREMIUM). Contact SiteSabi Admin to upgrade."));
            container.appendChild(card);
            return;
        }
        if (!state.sellerDealsLoadedOnce && !state.sellerDealsLoading) {
            state.sellerDealsLoadedOnce = true;
            loadSellerDeals(ctx, session);
        }
        const form = el("form", "portal-form");
        const titleIn = el("input");
        titleIn.required = true;
        titleIn.placeholder = "e.g. Weekend Dangote Cement Promo";
        form.appendChild(makeField("Promo Title *", titleIn));
        const catSel = makeSelect(getCategoriesList().map((c) => [c, c]), getCategoriesList()[0]);
        form.appendChild(makeField("Category", catSel));
        const g1 = el("div", "form-grid-2");
        const origIn = el("input");
        origIn.type = "number"; origIn.min = "0"; origIn.step = "any";
        g1.appendChild(makeField("Original Price (NGN)", origIn));
        const promoIn = el("input");
        promoIn.type = "number"; promoIn.min = "0"; promoIn.step = "any"; promoIn.required = true;
        g1.appendChild(makeField("Promo Price (NGN) *", promoIn));
        form.appendChild(g1);
        const g2 = el("div", "form-grid-2");
        const unitIn = el("input"); unitIn.value = "bag";
        g2.appendChild(makeField("Unit", unitIn));
        const daysIn = el("input"); daysIn.type = "number"; daysIn.min = "1"; daysIn.max = "90"; daysIn.value = "7";
        g2.appendChild(makeField("Duration (Days)", daysIn));
        form.appendChild(g2);
        const descIn = el("input"); descIn.placeholder = "Minimum order, pickup or delivery terms…";
        form.appendChild(makeField("Promo Notes", descIn));
        const lockReason = getMediaUploadLockReason(session.user);
        let imgField = null;
        let fallbackImg = null;
        const r2Media = window.SITESABI_MEDIA || window.BUILDAHIA_MEDIA;
        if (r2Media && typeof r2Media.createUploadField === "function") {
            imgField = r2Media.createUploadField({
                label: "Promo Photo (Cloudflare R2)",
                initialUrl: "",
                folder: "flash-deals",
                session,
                lockedReason: lockReason
            });
            form.appendChild(imgField.el);
        } else {
            fallbackImg = el("input"); fallbackImg.type = "url"; fallbackImg.disabled = Boolean(lockReason);
            form.appendChild(makeField("Promo Photo URL (HTTPS)", fallbackImg));
        }
        const fb = makeFeedback();
        form.appendChild(fb.node);
        const saveBtn = el("button", "btn btn-primary btn-block", "Publish Flash Deal");
        saveBtn.type = "submit";
        form.appendChild(saveBtn);
        form.addEventListener("submit", async (e) => {
            e.preventDefault();
            saveBtn.disabled = true;
            try {
                await ctx.callRpc("upsert_flash_deal", {
                    p_user_id: session.user.id,
                    p_session_token: session.sessionToken,
                    p_deal_uid: "",
                    p_title: titleIn.value.trim(),
                    p_category: catSel.value,
                    p_original_price_ngn: Math.max(0, Number(origIn.value) || 0),
                    p_promo_price_ngn: Math.max(0, Number(promoIn.value) || 0),
                    p_unit_label: unitIn.value.trim() || "unit",
                    p_description: descIn.value.trim(),
                    p_image_url: imgField ? imgField.getValue() : fallbackImg.value.trim(),
                    p_duration_days: Math.max(1, Math.min(90, Number(daysIn.value) || 7)),
                    p_is_active: true
                });
                state.sellerNotice = "Flash deal published!";
                await loadSellerDeals(ctx, session);
                if (typeof ctx.refreshDirectory === "function") ctx.refreshDirectory();
            } catch (err) {
                fb.show(err.message || "Could not publish flash deal.", true);
                saveBtn.disabled = false;
            }
        });
        card.appendChild(form);
        container.appendChild(card);

        const list = el("div", "compact-card-list");
        if (state.sellerDeals.length === 0) {
            list.appendChild(state.sellerDealsLoading && window.SITESABI_SKELETON
                ? window.SITESABI_SKELETON("compact", 2, "Loading flash deals…")
                : el("div", "empty-card", state.sellerDealsLoading ? "Loading flash deals…" : "No active flash deals yet."));
        } else {
            state.sellerDeals.forEach((d) => {
                const row = el("article", "dir-card compact-row-card");
                const top = el("div", "dir-card-top");
                const info = el("div", "dir-card-info");
                info.appendChild(el("div", "dir-card-title", d.title || "Flash Deal"));
                info.appendChild(el("div", "dir-card-sub", [d.category, d.description].filter(Boolean).join(" • ")));
                top.appendChild(info);
                top.appendChild(el("div", "price-pill", formatNaira(d.promo_price_ngn) + "/" + (d.unit_label || "unit")));
                row.appendChild(top);
                const delBtn = el("button", "btn btn-sm btn-danger-outline", "Delete Deal");
                delBtn.type = "button";
                delBtn.addEventListener("click", async () => {
                    delBtn.disabled = true;
                    try {
                        await ctx.callRpc("delete_flash_deal", {
                            p_user_id: session.user.id,
                            p_session_token: session.sessionToken,
                            p_deal_uid: d.deal_uid
                        });
                        state.sellerDeals = state.sellerDeals.filter((x) => x.deal_uid !== d.deal_uid);
                        state.sellerNotice = "Flash deal removed.";
                        ctx.render();
                    } catch (err) {
                        state.sellerError = err.message || "Could not delete deal.";
                        ctx.render();
                    }
                });
                const act = el("div", "compact-actions");
                act.appendChild(delBtn);
                row.appendChild(act);
                list.appendChild(row);
            });
        }
        container.appendChild(list);
    }

    // ------------------------------------------------------------------
    // ARTISAN / ENGINEER: PRICE-CHANGE ALERTS & TOOL LISTINGS
    // ------------------------------------------------------------------
    async function loadMemberAlerts(ctx, session) {
        if (!ctx.isConfigured() || state.memberAlertsLoading) return;
        state.memberAlertsLoading = true;
        try {
            const alerts = await ctx.callRpc("list_my_price_alerts", {
                p_user_id: session.user.id,
                p_session_token: session.sessionToken
            });
            state.memberAlerts = Array.isArray(alerts) ? alerts : [];
            let changes = null;
            if (window.SITESABI_TURSO && window.SITESABI_TURSO.isConfigured()) {
                try {
                    changes = await window.SITESABI_TURSO.listPriceChanges({ limit: 30 }, session);
                } catch (_te) {
                    changes = null;
                }
            }
            if (!changes) {
                changes = await ctx.callRpc("list_matching_price_changes", {
                    p_user_id: session.user.id,
                    p_session_token: session.sessionToken,
                    p_limit: 30
                });
            }
            state.memberPriceChanges = Array.isArray(changes) ? changes : [];
        } catch (err) {
            state.memberError = err && err.message ? err.message : "Could not load price alerts.";
        } finally {
            state.memberAlertsLoading = false;
            ctx.render();
        }
    }

    function renderMemberPriceAlertsTab(container, ctx, session) {
        const card = el("div", "portal-panel");
        card.appendChild(el("h2", "panel-title", "Live Material Price-Change Alerts"));
        if (!hasProOrTrialAccess(session.user)) {
            card.appendChild(el("div", "notice-banner error", "Your 1-month (30-day) free trial ended. Upgrade to Pro (PAID) or Pro Top (PREMIUM) for live price-change alerts."));
            container.appendChild(card);
            return;
        }
        if (!state.memberAlertsLoadedOnce && !state.memberAlertsLoading) {
            state.memberAlertsLoadedOnce = true;
            loadMemberAlerts(ctx, session);
        }
        const form = el("form", "portal-form");
        const g1 = el("div", "form-grid-2");
        const kwIn = el("input"); kwIn.required = true; kwIn.placeholder = "e.g. Cement, 12mm Rod";
        g1.appendChild(makeField("Material Keyword *", kwIn));
        const maxIn = el("input"); maxIn.type = "number"; maxIn.min = "0"; maxIn.placeholder = "Optional target NGN";
        g1.appendChild(makeField("Target Max Price", maxIn));
        form.appendChild(g1);
        const stateSel = buildStateSelect(session.user.state || "");
        form.appendChild(makeField("State Filter (optional)", stateSel));
        const fb = makeFeedback();
        form.appendChild(fb.node);
        const btn = el("button", "btn btn-primary btn-block", "Add Price Alert");
        btn.type = "submit";
        form.appendChild(btn);
        form.addEventListener("submit", async (e) => {
            e.preventDefault();
            btn.disabled = true;
            try {
                await ctx.callRpc("upsert_price_alert", {
                    p_user_id: session.user.id,
                    p_session_token: session.sessionToken,
                    p_alert_uid: "",
                    p_material_keyword: kwIn.value.trim(),
                    p_category: "",
                    p_state: stateSel.value,
                    p_lga: "",
                    p_target_max_price_ngn: maxIn.value ? Number(maxIn.value) : null,
                    p_is_active: true
                });
                state.memberNotice = "Price alert saved.";
                await loadMemberAlerts(ctx, session);
            } catch (err) {
                fb.show(err.message || "Could not save alert.", true);
                btn.disabled = false;
            }
        });
        card.appendChild(form);
        container.appendChild(card);

        const alertList = el("div", "compact-card-list");
        state.memberAlerts.forEach((a) => {
            const row = el("article", "dir-card compact-row-card");
            const top = el("div", "dir-card-top");
            top.appendChild(el("div", "dir-card-title", a.material_keyword + (a.state ? " • " + a.state : "")));
            if (a.target_max_price_ngn) top.appendChild(el("div", "price-pill", "≤ " + formatNaira(a.target_max_price_ngn)));
            row.appendChild(top);
            const delBtn = el("button", "btn btn-sm btn-danger-outline", "Delete");
            delBtn.type = "button";
            delBtn.addEventListener("click", async () => {
                await ctx.callRpc("delete_price_alert", {
                    p_user_id: session.user.id,
                    p_session_token: session.sessionToken,
                    p_alert_uid: a.alert_uid
                });
                state.memberAlerts = state.memberAlerts.filter((x) => x.alert_uid !== a.alert_uid);
                ctx.render();
            });
            row.appendChild(delBtn);
            alertList.appendChild(row);
        });
        container.appendChild(alertList);

        const chCard = el("div", "portal-panel");
        chCard.appendChild(el("h3", "modal-section-title", "Recent Matching Price Changes (" + state.memberPriceChanges.length + ")"));
        if (state.memberPriceChanges.length === 0) {
            chCard.appendChild(el("p", "panel-sub", "No recent price changes recorded yet."));
        } else {
            state.memberPriceChanges.forEach((ev) => {
                const diff = Number(ev.new_price_ngn || 0) - Number(ev.old_price_ngn || 0);
                chCard.appendChild(makeDetailRow(
                    ev.product_name + " (" + (ev.seller_business_name || "Shop") + ")",
                    formatNaira(ev.old_price_ngn) + " → " + formatNaira(ev.new_price_ngn) + " (" + (diff >= 0 ? "+" : "") + formatNaira(diff) + ")"
                ));
            });
        }
        container.appendChild(chCard);
    }

    async function loadMemberTools(ctx, session) {
        if (!ctx.isConfigured() || state.memberToolsLoading) return;
        state.memberToolsLoading = true;
        try {
            const rows = await ctx.callRpc("list_my_tool_listings", {
                p_user_id: session.user.id,
                p_session_token: session.sessionToken
            });
            state.memberTools = Array.isArray(rows) ? rows : [];
        } catch (err) {
            state.memberError = err && err.message ? err.message : "Could not load your tool listings.";
        } finally {
            state.memberToolsLoading = false;
            ctx.render();
        }
    }

    function renderMemberToolsTab(container, ctx, session) {
        const card = el("div", "portal-panel");
        card.appendChild(el("h2", "panel-title", "My Tool & Equipment Listings"));
        if (!hasProOrTrialAccess(session.user)) {
            card.appendChild(el("div", "notice-banner error", "Listing your own tools for lease or sale requires Pro (PAID), Pro Top (PREMIUM), or an active 1-month (30-day) trial."));
            container.appendChild(card);
            return;
        }
        if (!state.memberToolsLoadedOnce && !state.memberToolsLoading) {
            state.memberToolsLoadedOnce = true;
            loadMemberTools(ctx, session);
        }
        const form = el("form", "portal-form");
        const nameIn = el("input"); nameIn.required = true; nameIn.placeholder = "e.g. Bosch Rotary Hammer Drill";
        form.appendChild(makeField("Tool / Equipment Name *", nameIn));
        const g1 = el("div", "form-grid-2");
        const typeSel = makeSelect([["LEASE", "For Lease"], ["SALE", "For Sale"], ["BOTH", "Lease & Sale"]], "LEASE");
        g1.appendChild(makeField("Listing Type", typeSel));
        const condSel = makeSelect([["GOOD", "Good"], ["NEW", "New"], ["FAIR", "Fair"]], "GOOD");
        g1.appendChild(makeField("Condition", condSel));
        form.appendChild(g1);
        const g2 = el("div", "form-grid-2");
        const leaseIn = el("input"); leaseIn.type = "number"; leaseIn.min = "0"; leaseIn.placeholder = "NGN / day";
        g2.appendChild(makeField("Lease Rate (NGN)", leaseIn));
        const saleIn = el("input"); saleIn.type = "number"; saleIn.min = "0"; saleIn.placeholder = "Optional sale price";
        g2.appendChild(makeField("Sale Price (NGN)", saleIn));
        form.appendChild(g2);
        const phoneIn = el("input"); phoneIn.value = session.user.whatsapp_number || session.user.business_phone || "";
        form.appendChild(makeField("Contact Phone", phoneIn));
        const lockReason = getMediaUploadLockReason(session.user);
        let imgField = null;
        let fallbackImg = null;
        const r2Media = window.SITESABI_MEDIA || window.BUILDAHIA_MEDIA;
        if (r2Media && typeof r2Media.createUploadField === "function") {
            imgField = r2Media.createUploadField({
                label: "Tool Photo (Cloudflare R2)",
                initialUrl: "",
                folder: "tools",
                session,
                lockedReason: lockReason
            });
            form.appendChild(imgField.el);
        } else {
            fallbackImg = el("input"); fallbackImg.type = "url"; fallbackImg.disabled = Boolean(lockReason);
            form.appendChild(makeField("Tool Photo URL (HTTPS)", fallbackImg));
        }
        const fb = makeFeedback();
        form.appendChild(fb.node);
        const btn = el("button", "btn btn-primary btn-block", "Publish Tool Listing");
        btn.type = "submit";
        form.appendChild(btn);
        form.addEventListener("submit", async (e) => {
            e.preventDefault();
            btn.disabled = true;
            try {
                const uid = "tool-" + Date.now() + "-" + Math.random().toString(16).slice(2, 7);
                await ctx.callRpc("upsert_tool_listing", {
                    p_user_id: session.user.id,
                    p_session_token: session.sessionToken,
                    p_listing_uid: uid,
                    p_tool_name: nameIn.value.trim(),
                    p_category: "Tools & Hardware",
                    p_listing_type: typeSel.value,
                    p_tool_condition: condSel.value,
                    p_lease_rate_ngn: Math.max(0, Number(leaseIn.value) || 0),
                    p_lease_period: "DAY",
                    p_sale_price_ngn: Math.max(0, Number(saleIn.value) || 0),
                    p_deposit_ngn: 0,
                    p_quantity_available: 1,
                    p_is_available: true,
                    p_is_negotiable: true,
                    p_description: "",
                    p_location_state: session.user.state || "",
                    p_location_lga: session.user.lga || "",
                    p_location_area: session.user.market_or_plaza || "",
                    p_contact_phone: phoneIn.value.trim()
                });
                const imgUrl = imgField ? imgField.getValue() : fallbackImg.value.trim();
                if (imgUrl) {
                    await ctx.callRpc("update_tool_listing_image", {
                        p_user_id: session.user.id,
                        p_session_token: session.sessionToken,
                        p_listing_uid: uid,
                        p_image_url: imgUrl
                    });
                }
                state.memberNotice = "Tool listing published!";
                await loadMemberTools(ctx, session);
            } catch (err) {
                fb.show(err.message || "Could not publish tool.", true);
                btn.disabled = false;
            }
        });
        card.appendChild(form);
        container.appendChild(card);

        const list = el("div", "compact-card-list");
        state.memberTools.forEach((t) => {
            const row = el("article", "dir-card compact-row-card");
            const top = el("div", "dir-card-top");
            top.appendChild(el("div", "dir-card-title", t.tool_name));
            const priceLabel = t.listing_type === "SALE"
                ? formatNaira(t.sale_price_ngn)
                : formatNaira(t.lease_rate_ngn) + "/" + String(t.lease_period || "DAY").toLowerCase();
            top.appendChild(el("div", "price-pill", priceLabel));
            row.appendChild(top);
            const delBtn = el("button", "btn btn-sm btn-danger-outline", "Delete Tool");
            delBtn.type = "button";
            delBtn.addEventListener("click", async () => {
                await ctx.callRpc("delete_tool_listing", {
                    p_user_id: session.user.id,
                    p_session_token: session.sessionToken,
                    p_listing_uid: t.listing_uid
                });
                state.memberTools = state.memberTools.filter((x) => x.listing_uid !== t.listing_uid);
                ctx.render();
            });
            row.appendChild(delBtn);
            list.appendChild(row);
        });
        container.appendChild(list);
    }

    function renderPasswordForm(container, ctx, session) {
        const card = el("div", "portal-panel");
        card.appendChild(el("h2", "panel-title", "Change Password"));
        const form = el("form", "portal-form");
        const cur = makePasswordField("Current Password", "Enter current password", "current-password");
        cur.input.required = true;
        const next = makePasswordField("New Password (min 6 chars)", "Enter new password", "new-password");
        next.input.minLength = 6;
        next.input.required = true;
        form.appendChild(cur.wrap);
        form.appendChild(next.wrap);
        const fb = makeFeedback();
        form.appendChild(fb.node);
        const btn = el("button", "btn btn-primary btn-block", "Update Password");
        btn.type = "submit";
        form.appendChild(btn);

        form.addEventListener("submit", async (e) => {
            e.preventDefault();
            btn.disabled = true;
            try {
                await ctx.callRpc("change_my_password", {
                    p_user_id: session.user.id,
                    p_session_token: session.sessionToken,
                    p_current_password: cur.input.value,
                    p_new_password: next.input.value
                });
                cur.input.value = "";
                next.input.value = "";
                fb.show("Password changed. Other devices have been signed out.", false);
            } catch (err) {
                fb.show(err.message || "Could not change password.", true);
            } finally {
                btn.disabled = false;
            }
        });
        card.appendChild(form);
        container.appendChild(card);
    }

    window.QR_PORTAL = {
        getSession,
        clearSession,
        isLoggedIn,
        roleLabel,
        roleShortLabel,
        hasFeaturedShopAccess,
        hasProOrTrialAccess,
        getMediaUploadLockReason,
        renderLoginView,
        renderDashboardView,
        signOut
    };
})();
