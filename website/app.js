// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
(function () {
    "use strict";

    const cfg = window.QUOTE_RIDGE_CONFIG || {};
    const ref = window.QUOTE_RIDGE_DATA || {
        TRADE_VERTICALS: [],
        PRODUCT_CATEGORIES: [],
        MARKET_SUGGESTIONS: [],
        STATE_LGAS: {}
    };

    const state = {
        tab: "providers",
        providerRole: "PROS",
        search: "",
        stateName: "",
        lga: "",
        market: "",
        category: "",
        availableOnly: false,
        negotiableOnly: false,
        dynamicMarkets: [],
        lastResults: [],
        loading: false,
        debounceTimer: null
    };

    const els = {
        setupBanner: document.getElementById("setupBanner"),
        errorBanner: document.getElementById("errorBanner"),
        tabButtons: Array.from(document.querySelectorAll(".tab-btn")),
        searchInput: document.getElementById("searchInput"),
        stateSelect: document.getElementById("stateSelect"),
        lgaSelect: document.getElementById("lgaSelect"),
        marketInput: document.getElementById("marketInput"),
        marketSuggestions: document.getElementById("marketSuggestions"),
        categoryLabel: document.getElementById("categoryLabel"),
        categorySelect: document.getElementById("categorySelect"),
        productToggles: document.getElementById("productToggles"),
        roleSubFilter: document.getElementById("roleSubFilter"),
        providerRoleSelect: document.getElementById("providerRoleSelect"),
        availableOnlyCheck: document.getElementById("availableOnlyCheck"),
        negotiableOnlyCheck: document.getElementById("negotiableOnlyCheck"),
        clearFiltersBtn: document.getElementById("clearFiltersBtn"),
        applyFiltersBtn: document.getElementById("applyFiltersBtn"),
        activeChips: document.getElementById("activeChips"),
        resultsCount: document.getElementById("resultsCount"),
        syncIndicator: document.getElementById("syncIndicator"),
        resultsGrid: document.getElementById("resultsGrid"),
        emptyState: document.getElementById("emptyState"),
        emptyTitle: document.getElementById("emptyTitle"),
        emptyDesc: document.getElementById("emptyDesc"),
        emptyClearBtn: document.getElementById("emptyClearBtn"),
        detailModal: document.getElementById("detailModal"),
        modalTitle: document.getElementById("modalTitle"),
        modalSubtitle: document.getElementById("modalSubtitle"),
        modalBody: document.getElementById("modalBody"),
        closeModalBtn: document.getElementById("closeModalBtn"),
        footerNote: document.getElementById("footerNote")
    };

    function isConfigured() {
        const url = String(cfg.SUPABASE_URL || "").trim();
        const key = String(cfg.SUPABASE_ANON_KEY || "").trim();
        return url.startsWith("https://") && key.length > 20;
    }

    function apiBaseUrl() {
        return String(cfg.SUPABASE_URL || "").trim().replace(/\/+$/, "");
    }

    async function callRpc(fnName, payload) {
        const endpoint = apiBaseUrl() + "/rest/v1/rpc/" + encodeURIComponent(fnName);
        const key = String(cfg.SUPABASE_ANON_KEY || "").trim();
        const res = await fetch(endpoint, {
            method: "POST",
            headers: {
                "Content-Type": "application/json",
                "apikey": key,
                "Authorization": "Bearer " + key
            },
            body: JSON.stringify(payload || {})
        });
        if (!res.ok) {
            let msg = "Request failed (" + res.status + ")";
            try {
                const err = await res.json();
                if (err && err.message) msg = err.message;
            } catch (_e) {
                // Keep generic HTTP error
            }
            throw new Error(msg);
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

    function formatNaira(amount) {
        const num = Number(amount);
        if (!Number.isFinite(num)) return "₦0";
        return "₦" + Math.round(num).toLocaleString("en-NG");
    }

    function formatLocation(stateName, lga, market) {
        return [market, lga, stateName]
            .map((v) => String(v || "").trim())
            .filter(Boolean)
            .join(", ");
    }

    function parseCsv(raw) {
        return String(raw || "")
            .split(",")
            .map((s) => s.trim())
            .filter(Boolean);
    }

    function tradeLabel(token) {
        const clean = String(token || "").trim().toUpperCase();
        const match = ref.TRADE_VERTICALS.find((t) => t.key === clean);
        return match ? match.label : String(token || "").trim();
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

    function populateStates() {
        const states = Object.keys(ref.STATE_LGAS || {});
        clearNode(els.stateSelect);
        els.stateSelect.appendChild(el("option", "", "All States")).value = "";
        states.forEach((st) => {
            const opt = el("option", "", st);
            opt.value = st;
            els.stateSelect.appendChild(opt);
        });
    }

    function populateLgas(selectedState, keepLga) {
        const lgas = selectedState ? (ref.STATE_LGAS[selectedState] || []) : [];
        clearNode(els.lgaSelect);
        els.lgaSelect.appendChild(el("option", "", selectedState ? "All LGAs in " + selectedState : "Select State or All LGAs")).value = "";
        lgas.forEach((lgaName) => {
            const opt = el("option", "", lgaName);
            opt.value = lgaName;
            els.lgaSelect.appendChild(opt);
        });
        if (keepLga && !lgas.includes(keepLga)) {
            const extraOpt = el("option", "", keepLga);
            extraOpt.value = keepLga;
            els.lgaSelect.appendChild(extraOpt);
        }
        els.lgaSelect.value = keepLga || "";
    }

    function populateMarketSuggestions() {
        clearNode(els.marketSuggestions);
        const merged = [];
        const seen = new Set();
        state.dynamicMarkets.concat(ref.MARKET_SUGGESTIONS || []).forEach((name) => {
            const clean = String(name || "").trim();
            if (!clean) return;
            const key = clean.toLowerCase();
            if (seen.has(key)) return;
            seen.add(key);
            merged.push(clean);
        });
        merged.forEach((name) => {
            const opt = document.createElement("option");
            opt.value = name;
            els.marketSuggestions.appendChild(opt);
        });
    }

    function populateCategories() {
        const prev = state.category;
        clearNode(els.categorySelect);
        if (state.tab === "providers") {
            els.categoryLabel.textContent = "Trade / Vertical";
            els.categorySelect.appendChild(el("option", "", "All Trades")).value = "";
            ref.TRADE_VERTICALS.forEach((t) => {
                const opt = el("option", "", t.label);
                opt.value = t.key;
                els.categorySelect.appendChild(opt);
            });
            const exists = ref.TRADE_VERTICALS.some((t) => t.key === prev);
            state.category = exists ? prev : "";
        } else {
            els.categoryLabel.textContent = "Product Category";
            els.categorySelect.appendChild(el("option", "", "All Categories")).value = "";
            ref.PRODUCT_CATEGORIES.forEach((cat) => {
                const opt = el("option", "", cat);
                opt.value = cat;
                els.categorySelect.appendChild(opt);
            });
            const exists = ref.PRODUCT_CATEGORIES.some((c) => c === prev);
            state.category = exists ? prev : "";
        }
        els.categorySelect.value = state.category;
    }

    function syncTabChrome() {
        els.tabButtons.forEach((btn) => {
            const active = btn.dataset.tab === state.tab;
            btn.classList.toggle("active", active);
            btn.setAttribute("aria-selected", active ? "true" : "false");
        });
        els.productToggles.classList.toggle("hidden", state.tab !== "products");
        els.roleSubFilter.classList.toggle("hidden", state.tab !== "providers");
        populateCategories();
    }

    function readUrlParams() {
        const params = new URLSearchParams(window.location.search);
        const tab = params.get("tab");
        if (tab === "providers" || tab === "sellers" || tab === "products") state.tab = tab;
        const role = params.get("role");
        if (role === "PROS" || role === "ARTISAN" || role === "SITE_ENGINEER") state.providerRole = role;
        state.search = params.get("q") || "";
        state.stateName = params.get("state") || "";
        state.lga = params.get("lga") || "";
        state.market = params.get("market") || "";
        state.category = params.get("cat") || "";
        state.availableOnly = params.get("avail") === "1";
        state.negotiableOnly = params.get("neg") === "1";

        els.searchInput.value = state.search;
        els.stateSelect.value = state.stateName;
        populateLgas(state.stateName, state.lga);
        els.marketInput.value = state.market;
        els.providerRoleSelect.value = state.providerRole;
        els.availableOnlyCheck.checked = state.availableOnly;
        els.negotiableOnlyCheck.checked = state.negotiableOnly;
        syncTabChrome();
    }

    function writeUrlParams() {
        const params = new URLSearchParams();
        if (state.tab !== "providers") params.set("tab", state.tab);
        if (state.tab === "providers" && state.providerRole !== "PROS") params.set("role", state.providerRole);
        if (state.search) params.set("q", state.search);
        if (state.stateName) params.set("state", state.stateName);
        if (state.lga) params.set("lga", state.lga);
        if (state.market) params.set("market", state.market);
        if (state.category) params.set("cat", state.category);
        if (state.tab === "products" && state.availableOnly) params.set("avail", "1");
        if (state.tab === "products" && state.negotiableOnly) params.set("neg", "1");
        const qs = params.toString();
        const nextUrl = qs ? window.location.pathname + "?" + qs : window.location.pathname;
        window.history.replaceState(null, "", nextUrl);
    }

    function renderActiveChips() {
        clearNode(els.activeChips);
        const items = [];
        if (state.stateName) items.push({ label: "State: " + state.stateName, clear: () => { state.stateName = ""; state.lga = ""; els.stateSelect.value = ""; populateLgas("", ""); } });
        if (state.lga) items.push({ label: "LGA: " + state.lga, clear: () => { state.lga = ""; els.lgaSelect.value = ""; } });
        if (state.market) items.push({ label: "Market/Plaza: " + state.market, clear: () => { state.market = ""; els.marketInput.value = ""; } });
        if (state.category) items.push({ label: (state.tab === "providers" ? "Trade: " + tradeLabel(state.category) : "Category: " + state.category), clear: () => { state.category = ""; els.categorySelect.value = ""; } });
        if (state.search) items.push({ label: "Search: \"" + state.search + "\"", clear: () => { state.search = ""; els.searchInput.value = ""; } });
        if (state.tab === "products" && state.availableOnly) items.push({ label: "In Stock Only", clear: () => { state.availableOnly = false; els.availableOnlyCheck.checked = false; } });
        if (state.tab === "products" && state.negotiableOnly) items.push({ label: "Negotiable Only", clear: () => { state.negotiableOnly = false; els.negotiableOnlyCheck.checked = false; } });

        items.forEach((it) => {
            const chip = el("span", "chip", it.label);
            const btn = el("button", "", "×");
            btn.type = "button";
            btn.setAttribute("aria-label", "Remove filter " + it.label);
            btn.addEventListener("click", () => {
                it.clear();
                loadDirectory();
            });
            chip.appendChild(btn);
            els.activeChips.appendChild(chip);
        });
    }

    async function refreshDynamicLocations() {
        if (!isConfigured()) return;
        try {
            const rows = await callRpc("public_directory_locations", {
                p_state: state.stateName || null,
                p_lga: state.lga || null
            });
            if (Array.isArray(rows)) {
                state.dynamicMarkets = rows
                    .map((r) => r && r.market_or_plaza ? String(r.market_or_plaza).trim() : "")
                    .filter(Boolean);
                populateMarketSuggestions();
            }
        } catch (_e) {
            // Non-blocking: static suggestions remain available
        }
    }

    function appendActionButtons(container, primaryPhone, extraPhones, email, labelPrefix) {
        const phone = extractFirstPhone(primaryPhone, extraPhones);
        const telHref = toTelHref(phone);
        if (telHref) {
            const callLink = el("a", "btn btn-primary", "Call");
            callLink.href = telHref;
            container.appendChild(callLink);
        }
        const waHref = toWhatsAppHref(phone, "Hello, I found " + labelPrefix + " on Quote Ridge Directory.");
        if (waHref) {
            const waLink = el("a", "btn btn-whatsapp", "WhatsApp");
            waLink.href = waHref;
            waLink.target = "_blank";
            waLink.rel = "noopener noreferrer";
            container.appendChild(waLink);
        }
        const mailHref = toMailHref(email, "Inquiry via Quote Ridge Directory - " + labelPrefix);
        if (mailHref) {
            const mailLink = el("a", "btn", "Email");
            mailLink.href = mailHref;
            container.appendChild(mailLink);
        }
    }

    function renderProviderCard(p) {
        const card = el("article", "card");
        const head = el("div", "card-head");
        const titleWrap = el("div");
        titleWrap.appendChild(el("h3", "card-title", p.business_name || p.full_name || "Listing"));
        const subText = p.role === "SELLER"
            ? (p.attendant_name ? "Attendant: " + p.attendant_name : (p.full_name || ""))
            : (p.full_name || "");
        if (subText) titleWrap.appendChild(el("p", "card-subtitle", subText));
        head.appendChild(titleWrap);
        head.appendChild(el("span", p.role === "SELLER" ? "chip brass" : "chip", roleLabel(p.role)));
        card.appendChild(head);

        if (p.shop_number) {
            const line = el("p", "meta-line");
            line.appendChild(el("strong", "", "Shop #: "));
            line.appendChild(document.createTextNode(p.shop_number));
            card.appendChild(line);
        }

        const loc = formatLocation(p.state, p.lga, p.market_or_plaza);
        if (loc) {
            const line = el("p", "meta-line");
            line.appendChild(el("strong", "", "Location: "));
            line.appendChild(document.createTextNode(loc));
            card.appendChild(line);
        }

        if (p.business_address) {
            card.appendChild(el("p", "meta-line", p.business_address));
        }

        if (p.role === "SELLER") {
            const countLine = el("p", "meta-line");
            countLine.appendChild(el("strong", "", "Products: "));
            countLine.appendChild(document.createTextNode((p.available_product_count || 0) + " in stock / " + (p.product_count || 0) + " listed"));
            card.appendChild(countLine);
        }

        const tagRow = el("div", "tag-row");
        const tags = p.role === "SELLER"
            ? parseCsv(p.product_categories)
            : parseCsv(p.allowed_verticals).map(tradeLabel);
        tags.slice(0, 5).forEach((t) => tagRow.appendChild(el("span", "chip neutral", t)));
        if (tags.length > 5) tagRow.appendChild(el("span", "chip neutral", "+" + (tags.length - 5) + " more"));
        if (tagRow.childNodes.length > 0) card.appendChild(tagRow);

        const actions = el("div", "card-actions");
        const detailBtn = el("button", "btn", "Details");
        detailBtn.type = "button";
        detailBtn.addEventListener("click", () => openProviderModal(p));
        actions.appendChild(detailBtn);
        appendActionButtons(actions, p.business_phone, p.contact_numbers, p.contact_email, p.business_name || p.full_name || "your listing");
        card.appendChild(actions);

        return card;
    }

    function renderProductCard(prod) {
        const card = el("article", "card");
        const head = el("div", "card-head");
        const titleWrap = el("div");
        titleWrap.appendChild(el("h3", "card-title", prod.name || "Product"));
        const shopBits = [prod.seller_business_name, prod.shop_number ? "Shop " + prod.shop_number : ""].filter(Boolean).join(" • ");
        if (shopBits) titleWrap.appendChild(el("p", "card-subtitle", shopBits));
        head.appendChild(titleWrap);
        head.appendChild(el("span", prod.is_available ? "chip" : "chip danger", prod.is_available ? "In Stock (" + (prod.stock_quantity || 0) + ")" : "Out of Stock"));
        card.appendChild(head);

        const priceRow = el("div", "tag-row");
        priceRow.style.alignItems = "center";
        priceRow.appendChild(el("span", "price-tag", formatNaira(prod.price_ngn) + " / " + (prod.unit_label || "unit")));
        priceRow.appendChild(el("span", prod.is_negotiable ? "chip brass" : "chip neutral", prod.is_negotiable ? "Negotiable" : "Fixed Price"));
        card.appendChild(priceRow);

        const metaTags = el("div", "tag-row");
        if (prod.category) metaTags.appendChild(el("span", "chip neutral", prod.category));
        if (prod.brand_or_spec) metaTags.appendChild(el("span", "chip neutral", prod.brand_or_spec));
        if ((prod.min_order_quantity || 1) > 1) metaTags.appendChild(el("span", "chip neutral", "Min Order: " + prod.min_order_quantity));
        if (metaTags.childNodes.length > 0) card.appendChild(metaTags);

        const loc = formatLocation(prod.state, prod.lga, prod.market_or_plaza);
        if (loc) {
            const line = el("p", "meta-line");
            line.appendChild(el("strong", "", "Location: "));
            line.appendChild(document.createTextNode(loc));
            card.appendChild(line);
        }

        if (prod.description) {
            card.appendChild(el("p", "meta-line", prod.description));
        }

        const actions = el("div", "card-actions");
        const detailBtn = el("button", "btn", "Shop & Details");
        detailBtn.type = "button";
        detailBtn.addEventListener("click", () => openProductModal(prod));
        actions.appendChild(detailBtn);
        appendActionButtons(
            actions,
            prod.business_phone,
            prod.contact_numbers,
            prod.contact_email,
            (prod.name || "product") + " at " + (prod.seller_business_name || "your shop")
        );
        card.appendChild(actions);

        return card;
    }

    function openModal(title, subtitle, sections) {
        els.modalTitle.textContent = title || "";
        els.modalSubtitle.textContent = subtitle || "";
        clearNode(els.modalBody);
        sections.forEach((sec) => els.modalBody.appendChild(sec));
        els.detailModal.hidden = false;
    }

    function closeModal() {
        els.detailModal.hidden = true;
    }

    function openProviderModal(p) {
        const infoSec = el("div", "modal-section");
        const pairs = [
            ["Role", roleLabel(p.role)],
            ["Owner / Full Name", p.full_name],
            ["Sales Attendant", p.attendant_name],
            ["Shop / Suite #", p.shop_number],
            ["Location", formatLocation(p.state, p.lga, p.market_or_plaza)],
            ["Address", p.business_address],
            ["Primary Phone", p.business_phone],
            ["Extra Numbers", p.contact_numbers],
            ["Email", p.contact_email]
        ];
        pairs.forEach(([k, v]) => {
            if (!v) return;
            const row = el("p", "meta-line");
            row.appendChild(el("strong", "", k + ": "));
            row.appendChild(document.createTextNode(v));
            infoSec.appendChild(row);
        });

        const tagSec = el("div", "modal-section");
        tagSec.appendChild(el("strong", "", p.role === "SELLER" ? "Product Categories" : "Assigned Trade Verticals"));
        const tagRow = el("div", "tag-row");
        const tags = p.role === "SELLER"
            ? parseCsv(p.product_categories)
            : parseCsv(p.allowed_verticals).map(tradeLabel);
        if (tags.length === 0) {
            tagRow.appendChild(el("span", "chip neutral", "Not specified"));
        } else {
            tags.forEach((t) => tagRow.appendChild(el("span", "chip neutral", t)));
        }
        tagSec.appendChild(tagRow);

        const actionsSec = el("div", "modal-section");
        const btnRow = el("div", "card-actions");
        btnRow.style.borderTop = "none";
        btnRow.style.paddingTop = "0";
        if (p.role === "SELLER") {
            const viewItemsBtn = el("button", "btn", "Browse Shop Products");
            viewItemsBtn.type = "button";
            viewItemsBtn.addEventListener("click", () => {
                closeModal();
                state.tab = "products";
                state.search = p.business_name || "";
                els.searchInput.value = state.search;
                syncTabChrome();
                loadDirectory();
            });
            btnRow.appendChild(viewItemsBtn);
        }
        appendActionButtons(btnRow, p.business_phone, p.contact_numbers, p.contact_email, p.business_name || p.full_name || "your listing");
        actionsSec.appendChild(btnRow);

        openModal(p.business_name || p.full_name, formatLocation(p.state, p.lga, p.market_or_plaza), [infoSec, tagSec, actionsSec]);
    }

    function openProductModal(prod) {
        const priceSec = el("div", "modal-section");
        priceSec.appendChild(el("div", "price-tag", formatNaira(prod.price_ngn) + " / " + (prod.unit_label || "unit")));
        const badges = el("div", "tag-row");
        badges.appendChild(el("span", prod.is_available ? "chip" : "chip danger", prod.is_available ? "In Stock • Qty: " + (prod.stock_quantity || 0) : "Out of Stock"));
        badges.appendChild(el("span", prod.is_negotiable ? "chip brass" : "chip neutral", prod.is_negotiable ? "Negotiable Price" : "Fixed Price"));
        if ((prod.min_order_quantity || 1) > 1) badges.appendChild(el("span", "chip neutral", "Min Order: " + prod.min_order_quantity));
        priceSec.appendChild(badges);
        if (prod.description) priceSec.appendChild(el("p", "meta-line", prod.description));

        const shopSec = el("div", "modal-section");
        shopSec.appendChild(el("strong", "", "Seller & Shop Details"));
        const pairs = [
            ["Shop / Business", prod.seller_business_name],
            ["Shop / Suite #", prod.shop_number],
            ["Attendant", prod.attendant_name],
            ["Category", prod.category],
            ["Brand / Spec", prod.brand_or_spec],
            ["SKU / Code", prod.sku_code],
            ["Location", formatLocation(prod.state, prod.lga, prod.market_or_plaza)],
            ["Address", prod.business_address],
            ["Primary Phone", prod.business_phone],
            ["Extra Numbers", prod.contact_numbers],
            ["Email", prod.contact_email]
        ];
        pairs.forEach(([k, v]) => {
            if (!v) return;
            const row = el("p", "meta-line");
            row.appendChild(el("strong", "", k + ": "));
            row.appendChild(document.createTextNode(v));
            shopSec.appendChild(row);
        });

        const actionsSec = el("div", "modal-section");
        const btnRow = el("div", "card-actions");
        btnRow.style.borderTop = "none";
        btnRow.style.paddingTop = "0";
        appendActionButtons(
            btnRow,
            prod.business_phone,
            prod.contact_numbers,
            prod.contact_email,
            (prod.name || "product") + " at " + (prod.seller_business_name || "your shop")
        );
        actionsSec.appendChild(btnRow);

        openModal(prod.name, prod.seller_business_name || "", [priceSec, shopSec, actionsSec]);
    }

    function renderResults(rows) {
        clearNode(els.resultsGrid);
        const list = Array.isArray(rows) ? rows : [];
        state.lastResults = list;

        if (list.length === 0) {
            els.resultsCount.textContent = "0 listings found";
            els.emptyState.hidden = false;
            return;
        }
        els.emptyState.hidden = true;
        const unitLabel = state.tab === "products" ? "product" : (state.tab === "sellers" ? "seller" : "provider");
        els.resultsCount.textContent = list.length + " " + unitLabel + (list.length === 1 ? "" : "s") + " found";

        list.forEach((row) => {
            els.resultsGrid.appendChild(state.tab === "products" ? renderProductCard(row) : renderProviderCard(row));
        });
    }

    async function loadDirectory() {
        writeUrlParams();
        renderActiveChips();
        els.errorBanner.hidden = true;

        if (!isConfigured()) {
            els.setupBanner.hidden = false;
            els.emptyState.hidden = false;
            els.emptyTitle.textContent = "Connect your Supabase database";
            els.emptyDesc.textContent = "Update website/config.js with your SUPABASE_URL and SUPABASE_ANON_KEY to load live Artisans, Engineers, Sellers, and Products.";
            els.resultsCount.textContent = "Directory not connected";
            clearNode(els.resultsGrid);
            return;
        }

        els.setupBanner.hidden = true;
        els.syncIndicator.textContent = "Loading…";
        state.loading = true;

        try {
            let rows = [];
            if (state.tab === "products") {
                rows = await callRpc("public_directory_products", {
                    p_state: state.stateName || null,
                    p_lga: state.lga || null,
                    p_market_or_plaza: state.market || null,
                    p_category: state.category || null,
                    p_available_only: Boolean(state.availableOnly),
                    p_negotiable_only: Boolean(state.negotiableOnly),
                    p_search: state.search || null
                });
            } else {
                const rpcRole = state.tab === "sellers"
                    ? "SELLER"
                    : (state.providerRole === "PROS" ? null : state.providerRole);
                const rawRows = await callRpc("public_directory_providers", {
                    p_role: rpcRole,
                    p_state: state.stateName || null,
                    p_lga: state.lga || null,
                    p_market_or_plaza: state.market || null,
                    p_category: state.category || null,
                    p_search: state.search || null
                });
                rows = Array.isArray(rawRows) ? rawRows : [];
                if (state.tab === "providers" && state.providerRole === "PROS") {
                    rows = rows.filter((r) => r.role !== "SELLER");
                }
            }
            renderResults(rows);
            els.syncIndicator.textContent = "Live directory";
        } catch (err) {
            els.errorBanner.hidden = false;
            els.errorBanner.textContent = "Could not load directory: " + (err && err.message ? err.message : "Network error");
            els.syncIndicator.textContent = "Offline / Error";
            renderResults([]);
        } finally {
            state.loading = false;
        }
    }

    function scheduleLoad() {
        window.clearTimeout(state.debounceTimer);
        state.debounceTimer = window.setTimeout(loadDirectory, 280);
    }

    function clearAllFilters() {
        state.search = "";
        state.stateName = "";
        state.lga = "";
        state.market = "";
        state.category = "";
        state.availableOnly = false;
        state.negotiableOnly = false;
        if (state.tab === "providers") state.providerRole = "PROS";

        els.searchInput.value = "";
        els.stateSelect.value = "";
        populateLgas("", "");
        els.marketInput.value = "";
        els.categorySelect.value = "";
        els.providerRoleSelect.value = state.providerRole;
        els.availableOnlyCheck.checked = false;
        els.negotiableOnlyCheck.checked = false;
        refreshDynamicLocations();
        loadDirectory();
    }

    function wireEvents() {
        els.tabButtons.forEach((btn) => {
            btn.addEventListener("click", () => {
                const next = btn.dataset.tab;
                if (next === state.tab) return;
                state.tab = next;
                syncTabChrome();
                loadDirectory();
            });
        });

        els.stateSelect.addEventListener("change", () => {
            state.stateName = els.stateSelect.value;
            state.lga = "";
            populateLgas(state.stateName, "");
            refreshDynamicLocations();
            loadDirectory();
        });

        els.lgaSelect.addEventListener("change", () => {
            state.lga = els.lgaSelect.value;
            refreshDynamicLocations();
            loadDirectory();
        });

        els.marketInput.addEventListener("input", () => {
            state.market = els.marketInput.value.trim();
            scheduleLoad();
        });

        els.searchInput.addEventListener("input", () => {
            state.search = els.searchInput.value.trim();
            scheduleLoad();
        });

        els.categorySelect.addEventListener("change", () => {
            state.category = els.categorySelect.value;
            loadDirectory();
        });

        els.providerRoleSelect.addEventListener("change", () => {
            state.providerRole = els.providerRoleSelect.value;
            loadDirectory();
        });

        els.availableOnlyCheck.addEventListener("change", () => {
            state.availableOnly = els.availableOnlyCheck.checked;
            loadDirectory();
        });

        els.negotiableOnlyCheck.addEventListener("change", () => {
            state.negotiableOnly = els.negotiableOnlyCheck.checked;
            loadDirectory();
        });

        els.clearFiltersBtn.addEventListener("click", clearAllFilters);
        els.emptyClearBtn.addEventListener("click", clearAllFilters);
        els.applyFiltersBtn.addEventListener("click", () => {
            refreshDynamicLocations();
            loadDirectory();
        });

        els.closeModalBtn.addEventListener("click", closeModal);
        els.detailModal.addEventListener("click", (e) => {
            if (e.target === els.detailModal) closeModal();
        });
        document.addEventListener("keydown", (e) => {
            if (e.key === "Escape" && !els.detailModal.hidden) closeModal();
        });
    }

    function init() {
        if (cfg.APP_DOWNLOAD_NOTE) {
            els.footerNote.textContent = String(cfg.APP_DOWNLOAD_NOTE);
        }
        populateStates();
        populateMarketSuggestions();
        readUrlParams();
        wireEvents();
        refreshDynamicLocations();
        loadDirectory();
    }

    init();
})();
