// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
/* SiteSabi Growth & Engagement Module (Zero innerHTML sinks — strict createElement/textContent).
 * Provides:
 * - Official contact defaults (WA 07043979846, Call 07019923947)
 * - 30-day (1-month) Free Trial -> Auto-fallback to Forever Free (Freemium) entitlement helpers
 * - Flow-specific contextual WhatsApp message builders (3-step receipt flow for subscriptions)
 * - Investor-grade, Admin-editable About Us page featuring Founder Mohammed Hayatudeen Yusuf (mhyusuf)
 * - Dynamic Subscription Plans & Entitlements Matrix + Admin CRUD
 * - Multi-take Advert Subscriptions (State / LGA / Market / Vertical) + Admin CRUD
 * - Portfolio Work Samples Manager with BLUR overlay on Freemium fallback (DP stays crisp)
 */
(function () {
    "use strict";

    const OFFICIAL_WA = "07043979846";
    const OFFICIAL_CALL = "07019923947";
    const TRIAL_DAYS = 30;
    const TRIAL_MS = TRIAL_DAYS * 86400000;
    let cachedAboutContent = null;
    let viewRenderSeq = 0;

    function showGrowthToast(message, isError) {
        const existing = document.querySelector(".growth-toast");
        if (existing) existing.remove();
        const toast = el("div", "growth-toast" + (isError ? " is-error" : " is-success"), String(message || ""));
        toast.setAttribute("role", isError ? "alert" : "status");
        toast.setAttribute("aria-live", "polite");
        document.body.appendChild(toast);
        window.requestAnimationFrame(() => toast.classList.add("is-visible"));
        window.setTimeout(() => {
            toast.classList.remove("is-visible");
            window.setTimeout(() => toast.remove(), 260);
        }, 3800);
    }

    function parseBenefitsList(row) {
        if (!row) return [];
        if (Array.isArray(row.benefits)) return row.benefits;
        if (row.benefits_text && String(row.benefits_text).trim()) {
            return String(row.benefits_text).split("\n").map((s) => s.trim()).filter(Boolean);
        }
        return parseJsonArray(row.benefits_json);
    }

    function el(tag, cls, text) {
        const node = document.createElement(tag);
        if (cls) node.className = cls;
        if (text !== undefined && text !== null) node.textContent = String(text);
        return node;
    }

    function clearNode(node) {
        while (node && node.firstChild) node.removeChild(node.firstChild);
    }

    function formatWaDigits(raw) {
        const digits = String(raw || OFFICIAL_WA).replace(/[^0-9]/g, "");
        if (!digits) return "2347043979846";
        if (digits.startsWith("234")) return digits;
        if (digits.startsWith("0") && digits.length >= 10) return "234" + digits.slice(1);
        return digits;
    }

    function formatNaira(val) {
        const num = Number(val) || 0;
        if (num <= 0) return "Free";
        return "₦" + num.toLocaleString("en-NG", { maximumFractionDigits: 0 });
    }

    function whatsappHref(phone, message) {
        const digits = formatWaDigits(phone || OFFICIAL_WA);
        return "https://wa.me/" + digits + "?text=" + encodeURIComponent(String(message || ""));
    }

    function callHref(phone) {
        const clean = String(phone || OFFICIAL_CALL).replace(/[^0-9+]/g, "");
        return "tel:" + (clean || OFFICIAL_CALL);
    }

    function safeImageUrl(raw) {
        const s = String(raw || "").trim();
        if (!s) return "";
        if (s === "founder_mhyusuf") return "./assets/founder-mhyusuf.jpg";
        if (s.startsWith("./") || s.startsWith("https://")) return s;
        return "";
    }

    // ------------------------------------------------------------------
    // TRIAL & FREEMIUM FALLBACK ENTITLEMENTS
    // ------------------------------------------------------------------
    function isIn30DayTrial(user) {
        if (!user) return false;
        const role = String(user.role || "").toUpperCase();
        if (role === "ADMIN") return false;
        const tier = String(user.plan_tier || "FREE").toUpperCase();
        if (tier !== "FREE") return false;
        const startMs = Date.parse(user.subscription_start || "");
        if (!Number.isFinite(startMs)) return false;
        const elapsed = Date.now() - startMs;
        return elapsed >= 0 && elapsed <= TRIAL_MS;
    }

    function effectivePlanTier(user) {
        if (!user) return "FREE";
        const role = String(user.role || "").toUpperCase();
        if (role === "ADMIN") return "PREMIUM";
        const endMs = Date.parse(user.subscription_end || "");
        const isExpired = Number.isFinite(endMs) && endMs <= Date.now();
        const maxQ = Number(user.max_quotes);
        const usedQ = Number(user.quotes_used || 0);
        const limitHit = role !== "SELLER" && Number.isFinite(maxQ) && maxQ >= 0 && usedQ >= maxQ;
        if (isExpired || limitHit) return "FREE";
        const tier = String(user.plan_tier || "FREE").toUpperCase();
        if (tier === "PREMIUM") return "PREMIUM";
        if (tier === "PAID") return "PAID";
        if (isIn30DayTrial(user)) return "PAID";
        return "FREE";
    }

    function isAutoFallbackFreemium(user) {
        if (!user) return false;
        if (String(user.role || "").toUpperCase() === "ADMIN") return false;
        return effectivePlanTier(user) === "FREE";
    }

    function canEditDisplayPicture(user) {
        if (!user) return false;
        if (String(user.role || "").toUpperCase() === "ADMIN") return true;
        return effectivePlanTier(user) !== "FREE";
    }

    function shouldBlurPortfolioImages(user) {
        if (!user) return false;
        if (String(user.role || "").toUpperCase() === "ADMIN") return false;
        return effectivePlanTier(user) === "FREE";
    }

    function defaultSampleSlots(user) {
        const eff = effectivePlanTier(user);
        if (String(user && user.role || "").toUpperCase() === "ADMIN") return 50;
        if (eff === "PREMIUM") return 24;
        if (eff === "PAID") return 10;
        return 0;
    }

    // ------------------------------------------------------------------
    // CONTEXTUAL WHATSAPP MESSAGE BUILDERS
    // ------------------------------------------------------------------
    function providerRequestSamplesMessage(opts) {
        const o = opts || {};
        return [
            "Hello " + (o.providerName || "Provider") + ",",
            "I found your " + (o.roleLabel || "service") + " profile on SiteSabi Service Space" + (o.location ? " (" + o.location + ")" : "") + ".",
            o.verticalLabel ? "Trade / Vertical: " + o.verticalLabel : "",
            "",
            "Please share MORE SAMPLE PHOTOS of your recent completed works so I can review your workmanship before requesting a quotation.",
            o.clientName ? "From: " + o.clientName : ""
        ].filter(Boolean).join("\n");
    }

    function sellerCatalogPhotosMessage(opts) {
        const o = opts || {};
        return [
            "Hello " + (o.shopName || "Shop") + ",",
            "I found your listing on SiteSabi Materials Market" + (o.location ? " (" + o.location + ")" : "") + ".",
            o.productName ? "Material: " + o.productName + (o.priceText ? " (" + o.priceText + ")" : "") : "",
            o.category ? "Category: " + o.category : "",
            "",
            "Please send CATALOG PHOTOS / live pictures of this material, current stock availability, and delivery options.",
            o.buyerName ? "From: " + o.buyerName : ""
        ].filter(Boolean).join("\n");
    }

    function subscriptionPlanMessage(plan, user) {
        const benefits = Array.isArray(plan.benefits) ? plan.benefits : parseJsonArray(plan.benefits_json);
        const lines = [
            "Hello SiteSabi Admin,",
            "I would like to SUBSCRIBE / RENEW this SiteSabi plan:",
            "",
            "• Plan: " + (plan.plan_name || "SiteSabi Plan") + " (" + (plan.plan_tier || "PAID") + ")",
            "• Role Group: " + (plan.role_group || "ALL"),
            "• Price: " + formatNaira(plan.price_ngn) + " / " + (plan.duration_days || 30) + " days",
            "• Key Benefits:",
            ...benefits.slice(0, 5).map((b) => "  - " + String(b)),
            "",
            "My Account Details:",
            user ? "• Name: " + (user.full_name || "Member") : "• Name: (New Visitor)",
            user && user.business_name ? "• Business: " + user.business_name : "",
            user && user.email ? "• Email: " + user.email : "",
            user && user.role ? "• Role: " + user.role : "",
            "",
            "3-Step Receipt Confirmation Flow:",
            "1. Please acknowledge this subscription request here on WhatsApp.",
            "2. I will transfer and post my payment receipt in this chat.",
            "3. Once confirmed, please activate my plan entitlements."
        ];
        return lines.filter(Boolean).join("\n");
    }

    function advertPackageMessage(pkg, targeting, user) {
        const t = targeting || {};
        return [
            "Hello SiteSabi Admin,",
            "I would like to BOOK an Advert Subscription:",
            "",
            "• Package: " + (pkg.package_name || "Advert Package"),
            "• Audience Take: " + (pkg.target_audience || "ALL"),
            "• Scope: " + (pkg.scope_level || "STATE") + " — " + ([t.state, t.lga, t.market].filter(Boolean).join(", ") || "To be confirmed"),
            "• Target Vertical: " + (t.vertical || pkg.target_vertical || "ALL"),
            "• Duration & Price: " + (pkg.duration_days || 30) + " days — " + formatNaira(pkg.price_ngn),
            "",
            "Advertiser Details:",
            user ? "• Name: " + (user.full_name || user.business_name || "Member") : "• Name: (Visitor / Sponsor)",
            user && user.email ? "• Email: " + user.email : "",
            "",
            "Please acknowledge my booking on WhatsApp. I will send my ad banner and payment receipt next for confirmation & go-live."
        ].filter(Boolean).join("\n");
    }

    function partnershipInquiryMessage(topic) {
        return [
            "Hello Mohammed Hayatudeen Yusuf (SiteSabi Founder & Team),",
            "I just read the SiteSabi About Us page and would love to discuss: " + (topic || "Partnership / Investment") + ".",
            "Please share a convenient time to connect."
        ].join("\n");
    }

    function parseJsonArray(raw) {
        if (Array.isArray(raw)) return raw;
        try {
            const p = JSON.parse(String(raw || "[]"));
            return Array.isArray(p) ? p : [];
        } catch (_e) {
            return [];
        }
    }

    // ------------------------------------------------------------------
    // DEFAULT SEEDS (MATCH supabase/schema.sql SECTION 24)
    // ------------------------------------------------------------------
    function defaultPlans() {
        return [
            {
                plan_uid: "artisan-trial", role_group: "ARTISAN_ENGINEER", plan_tier: "PAID",
                plan_name: "1-Month Free Trial", price_ngn: 0, duration_days: 30, sort_order: 1,
                tagline: "Every new Artisan & Site Engineer starts with 30 days of ALL paid features unlocked.",
                max_quotes: -1, max_devices: 2, can_edit_dp: true, sample_image_slots: 10,
                can_list_tools: true, can_price_alerts: true, verified_badge: true, custom_pdf_logo: true,
                search_priority_boost: 1, is_active: true,
                benefits: ["All Pro features unlocked for 30 days", "Edit Display Picture & upload up to 10 work samples", "Unlimited quotes + custom PDF logo export", "Priority placement & Verified Pro badge", "Auto-falls back to Forever Free after 30 days"]
            },
            {
                plan_uid: "artisan-free", role_group: "ARTISAN_ENGINEER", plan_tier: "FREE",
                plan_name: "Forever Free (Freemium)", price_ngn: 0, duration_days: 3650, sort_order: 2,
                tagline: "Keep your public profile live forever after your 1-month trial.",
                max_quotes: 2, max_devices: 1, can_edit_dp: false, sample_image_slots: 0,
                can_list_tools: false, can_price_alerts: false, verified_badge: false, custom_pdf_logo: false,
                search_priority_boost: 0, is_active: true,
                benefits: ["Public PWA profile & ratings included", "Display picture remains visible (view-only, no edit button)", "Previously uploaded work samples remain stored (blurred until renewal)", "Up to 2 active quotations per month", "Browse live material prices & rent tools"]
            },
            {
                plan_uid: "artisan-pro", role_group: "ARTISAN_ENGINEER", plan_tier: "PAID",
                plan_name: "Pro Artisan / Engineer", price_ngn: 5000, duration_days: 30, sort_order: 3,
                tagline: "Built for active professionals winning weekly site contracts.",
                max_quotes: -1, max_devices: 2, can_edit_dp: true, sample_image_slots: 10,
                can_list_tools: true, can_price_alerts: true, verified_badge: true, custom_pdf_logo: true,
                search_priority_boost: 1, is_active: true,
                benefits: ["Verified Pro badge & priority search placement", "Unlimited quotes (Full, Labor Only, Materials Only) + custom PDF logo", "Update Display Picture anytime + 10 unblurred work sample slots", "List your own tools & equipment for lease", "Live price-change alerts"]
            },
            {
                plan_uid: "artisan-premium", role_group: "ARTISAN_ENGINEER", plan_tier: "PREMIUM",
                plan_name: "Pro Top (First in Search)", price_ngn: 12000, duration_days: 30, sort_order: 4,
                tagline: "Always ranked FIRST in your trade vertical before ratings.",
                max_quotes: -1, max_devices: 4, can_edit_dp: true, sample_image_slots: 24,
                can_list_tools: true, can_price_alerts: true, verified_badge: true, custom_pdf_logo: true,
                search_priority_boost: 2, is_active: true,
                benefits: ["Always pinned FIRST above Pro & Free listings", "24 unblurred portfolio sample photo slots", "4 synced devices + unlimited quotes & branded PDF export", "VIP WhatsApp support & renewal priority"]
            },
            {
                plan_uid: "seller-free", role_group: "SELLER", plan_tier: "FREE",
                plan_name: "Free Shop (Forever)", price_ngn: 0, duration_days: 3650, sort_order: 1,
                tagline: "Growth magnet — put your shop pin on the live Nigeria materials map.",
                max_quotes: -1, max_devices: 1, can_edit_dp: false, sample_image_slots: 0,
                can_bulk_csv: false, can_flash_deals: false, verified_badge: false,
                search_priority_boost: 0, is_active: true,
                benefits: ["Shop map pin & public profile included forever", "Unlimited live price updates", "Display picture visible (no edit button on Freemium)", "Uploaded catalog/sample photos stay blurred after fallback"]
            },
            {
                plan_uid: "seller-featured", role_group: "SELLER", plan_tier: "PAID",
                plan_name: "Featured Shop", price_ngn: 7500, duration_days: 30, sort_order: 2,
                tagline: "Stand out in local LGA & plaza searches with promos and bulk uploads.",
                max_quotes: -1, max_devices: 2, can_edit_dp: true, sample_image_slots: 12,
                can_bulk_csv: true, can_flash_deals: true, verified_badge: true,
                search_priority_boost: 1, is_active: true,
                benefits: ["Highlighted map pin & priority local category placement", "Edit Shop Display Picture + 12 unblurred catalog/sample photos", "Post Flash Deals (cement, rods, tiles promos)", "Bulk CSV price import"]
            },
            {
                plan_uid: "seller-top", role_group: "SELLER", plan_tier: "PREMIUM",
                plan_name: "Featured Top Sponsor", price_ngn: 18000, duration_days: 30, sort_order: 3,
                tagline: "Own the #1 slot across your market plaza before distance or ratings.",
                max_quotes: -1, max_devices: 4, can_edit_dp: true, sample_image_slots: 30,
                can_bulk_csv: true, can_flash_deals: true, verified_badge: true,
                search_priority_boost: 2, is_active: true,
                benefits: ["Pinned FIRST above every shop in local category searches", "30 unblurred catalog & warehouse photo slots", "Unlimited Flash Deals & Bulk CSV updates", "Dedicated onboarding via WhatsApp"]
            }
        ];
    }

    function defaultAdvertPackages() {
        return [
            { package_uid: "ad-guest-single", package_name: "Guest Single Vertical Banner", target_audience: "UNREGISTERED", scope_level: "STATE", target_vertical: "ELECTRICAL", price_ngn: 15000, duration_days: 30, sort_order: 1, tagline: "Reach unregistered visitors browsing one specific trade vertical.", is_active: true, benefits: ["Shown only to non-registered guests in 1 chosen vertical", "State-level targeting", "Direct WhatsApp & Call CTA", "Cloudinary-hosted HD banner"] },
            { package_uid: "ad-guest-all", package_name: "Guest All-Verticals Takeover", target_audience: "UNREGISTERED", scope_level: "NATIONAL", target_vertical: "ALL", price_ngn: 35000, duration_days: 30, sort_order: 2, tagline: "Capture every unregistered visitor across all 25 trade verticals.", is_active: true, benefits: ["Home hero + Service Space + Materials Market", "National reach to first-time visitors", "Click straight to your WhatsApp"] },
            { package_uid: "ad-local-lga", package_name: "LGA / Market Hyper-Local Promo", target_audience: "CLIENT", scope_level: "LGA", target_vertical: "ALL", price_ngn: 20000, duration_days: 30, sort_order: 3, tagline: "Laser-target homeowners & buyers inside one LGA or building market plaza.", is_active: true, benefits: ["Choose State, LGA, or exact Market / Plaza", "Ideal for cement depots, granite yards & showrooms", "Zero wasted impressions"] },
            { package_uid: "ad-pros", package_name: "Artisans & Engineers Network Ad", target_audience: "ARTISAN", scope_level: "STATE", target_vertical: "ALL", price_ngn: 25000, duration_days: 30, sort_order: 4, tagline: "Sell tools, safety gear, software, or bulk materials straight to working pros.", is_active: true, benefits: ["Reaches verified Artisans & Site Engineers in-app", "State or National targeting", "Includes Tool Market placement"] },
            { package_uid: "ad-sellers", package_name: "Building-Material Shop Owners B2B Ad", target_audience: "SELLER", scope_level: "STATE", target_vertical: "ALL", price_ngn: 28000, duration_days: 30, sort_order: 5, tagline: "Distributors & manufacturers: reach active retail shop owners directly.", is_active: true, benefits: ["Seen by registered Shop Owners", "Promote wholesale container loads & factory deals", "Direct B2B WhatsApp lead flow"] },
            { package_uid: "ad-all-national", package_name: "All-Users National Brand Spotlight", target_audience: "ALL", scope_level: "NATIONAL", target_vertical: "ALL", price_ngn: 60000, duration_days: 30, sort_order: 6, tagline: "Maximum visibility across Clients, Guests, Artisans, Engineers & Shop Owners.", is_active: true, benefits: ["Top-of-feed across Web PWA & Android app", "All roles, all verticals, all 36 states + FCT", "Priority campaign review & swap support"] }
        ];
    }

    function defaultAbout() {
        return {
            company_name: "SiteSabi",
            hero_title: "Powering Transparent Construction Across Nigeria",
            hero_subtitle: "Connecting verified Artisans, Site Engineers, and Building-Material Shops with instant quotations, live GPS pricing, and direct WhatsApp commerce.",
            mission: "Eliminate guesswork, hidden markups, and unreliable sourcing in African construction by giving every tradesperson and material supplier a trusted digital storefront and quoting engine.",
            vision: "To become Africa’s most trusted construction intelligence and commerce rail — where every brick, cable, bag of cement, and skilled hand is verifiable, fairly priced, and one tap away.",
            story: "Founded by Mohammed Hayatudeen Yusuf (mhyusuf), SiteSabi grew out of firsthand experience watching homeowners, contractors, and shop owners lose time and capital to scattered price lists, unverifiable contacts, and slow manual quotations. Built for real Nigerian sites — offline-first on Android and zero-install on the Web PWA — SiteSabi pairs structured Full / Labor / Materials-Only quoting with live plaza-level price discovery.",
            investor_pitch: "Nigeria’s construction and building-materials market moves tens of billions of dollars annually, yet remains overwhelmingly informal and fragmented. SiteSabi captures both supply (building-material shops) and demand (artisans, engineers, homeowners) with a capital-efficient freemium wedge: a 1-month full trial followed by Forever Free retention, recurring Pro/Featured Shop subscriptions, and hyper-local State/LGA/Market advert inventory.",
            contact_whatsapp: OFFICIAL_WA,
            contact_phone: OFFICIAL_CALL,
            contact_email: "partners@sitesabi.com",
            headquarters: "Abuja & Lagos, Nigeria (Serving 36 States + FCT)",
            metrics: [
                { label: "Trade Verticals", value: "25+" },
                { label: "States + FCT Ready", value: "37" },
                { label: "Free Trial Access", value: "30 Days" },
                { label: "Quote Modes", value: "3 Modes" }
            ],
            goals: [
                { title: "Radical Price Transparency", detail: "Live GPS-indexed material prices updated directly by verified shops across plazas and LGAs." },
                { title: "Trusted Craftsmanship", detail: "Work sample portfolios, star ratings, and Verified Pro badges so clients hire with confidence." },
                { title: "Direct Human Commerce", detail: "Zero middleman delays — every inquiry routes directly to verified WhatsApp and Call numbers." },
                { title: "Capital-Efficient Growth", detail: "Hybrid Supabase + Turso + Cloudflare R2 + Cloudinary architecture engineered to scale cleanly." }
            ],
            core_values: [
                { title: "Integrity First", detail: "Every price, badge, and rating reflects real work and verifiable accounts." },
                { title: "Built for the Site", detail: "Offline-resilient, low-data, fast on budget Android phones and field networks." },
                { title: "Win-Win Marketplace", detail: "Forever Free keeps shops and pros reachable; paid tiers reward serious growth." }
            ],
            team: [
                {
                    name: "Mohammed Hayatudeen Yusuf (mhyusuf)",
                    rank: "Founder & Chief Executive Officer",
                    bio: "Builder, product architect, and visionary behind SiteSabi — dedicated to modernizing construction quoting, supply-chain transparency, and skilled trade discovery across Nigeria and Africa.",
                    photo_url: "./assets/founder-mhyusuf.jpg",
                    is_founder: true
                }
            ]
        };
    }

    // ------------------------------------------------------------------
    // ABOUT US VIEW + ADMIN EDITOR
    // ------------------------------------------------------------------
    function paintAboutView(container, ctx, content, isAdmin) {
        clearNode(container);
        const shell = el("div", "about-exec-shell");

        // 1. Executive Hero Banner
        const hero = el("section", "about-exec-hero stagger-in");
        const heroInner = el("div", "about-exec-hero-inner");
        const heroLeft = el("div", "about-exec-hero-copy");
        heroLeft.appendChild(el("span", "about-eyebrow-pill", "ABOUT " + String(content.company_name).toUpperCase() + "  •  " + String(content.headquarters || "Nigeria").toUpperCase()));
        heroLeft.appendChild(el("h1", "about-exec-title", content.hero_title));
        heroLeft.appendChild(el("p", "about-exec-sub", content.hero_subtitle));
        const ctaRow = el("div", "action-row about-hero-actions");
        const waBtn = el("a", "btn btn-gold-solid", "Partner via WhatsApp");
        waBtn.href = whatsappHref(content.contact_whatsapp, partnershipInquiryMessage("Partnership / Investment"));
        waBtn.target = "_blank"; waBtn.rel = "noopener noreferrer";
        const callBtn = el("a", "btn btn-hero-outline", "Call " + content.contact_phone);
        callBtn.href = callHref(content.contact_phone);
        ctaRow.appendChild(waBtn);
        ctaRow.appendChild(callBtn);
        if (isAdmin) {
            const editBtn = el("button", "btn btn-hero-outline", "Edit About Page");
            editBtn.type = "button";
            editBtn.addEventListener("click", () => openAboutEditor(container, ctx, content));
            ctaRow.appendChild(editBtn);
        }
        heroLeft.appendChild(ctaRow);
        heroInner.appendChild(heroLeft);

        // Right-side brand badge frame
        const heroMark = el("div", "about-exec-brand-panel");
        const logoImg = document.createElement("img");
        logoImg.src = "./icons/icon-192.png";
        logoImg.alt = content.company_name + " Brand Emblem";
        logoImg.className = "about-hero-logo";
        heroMark.appendChild(logoImg);
        heroMark.appendChild(el("strong", "", content.company_name));
        heroMark.appendChild(el("span", "", "Nigeria's Construction Trust Engine"));
        heroInner.appendChild(heroMark);
        hero.appendChild(heroInner);
        shell.appendChild(hero);

        // 2. Floating Key Metrics Strip
        if (content.metrics.length) {
            const metricsRow = el("div", "about-metrics-exec");
            content.metrics.forEach((m) => {
                const mc = el("div", "about-metric-exec-card");
                mc.appendChild(el("strong", "about-metric-val", m.value || ""));
                mc.appendChild(el("span", "about-metric-lbl", m.label || ""));
                metricsRow.appendChild(mc);
            });
            shell.appendChild(metricsRow);
        }

        // 3. Mission & Vision Split
        const mvGrid = el("div", "about-two-col about-mv-grid");
        const missionCard = el("article", "about-glass-card about-accent-emerald");
        missionCard.appendChild(el("span", "about-kicker", "OUR MISSION"));
        missionCard.appendChild(el("h3", "", "Transparency From Foundation to Finish"));
        missionCard.appendChild(el("p", "", content.mission));
        const visionCard = el("article", "about-glass-card about-accent-gold");
        visionCard.appendChild(el("span", "about-kicker gold", "OUR VISION"));
        visionCard.appendChild(el("h3", "", "Africa's Trusted Building Infrastructure"));
        visionCard.appendChild(el("p", "", content.vision));
        mvGrid.appendChild(missionCard);
        mvGrid.appendChild(visionCard);
        shell.appendChild(mvGrid);

        // 4. Founder Spotlight & Leadership Ranks
        const founder = content.team.find((m) => m.is_founder) || content.team[0];
        const otherMembers = content.team.filter((m) => m !== founder);

        if (founder) {
            const spotHead = el("div", "ws-section-head");
            spotHead.appendChild(el("span", "about-kicker", "LEADERSHIP & FOUNDER"));
            spotHead.appendChild(el("h2", "ws-section-title", "Built by Builders, Engineered for Scale"));
            shell.appendChild(spotHead);

            const fCard = el("article", "founder-spotlight-card");
            const imgSrc = safeImageUrl(founder.photo_url || "founder_mhyusuf");
            const photoWrap = el("div", "founder-photo-frame");
            if (imgSrc) {
                const img = document.createElement("img");
                img.src = imgSrc;
                img.alt = founder.name || "Founder";
                img.className = "founder-spotlight-img";
                img.loading = "lazy";
                photoWrap.appendChild(img);
            }
            photoWrap.appendChild(el("span", "founder-verified-tag", "Verified Founder"));
            fCard.appendChild(photoWrap);

            const fInfo = el("div", "founder-spotlight-body");
            fInfo.appendChild(el("span", "chip brass", founder.rank || "Founder & CEO"));
            fInfo.appendChild(el("h3", "founder-spotlight-name", founder.name || "Mohammed Hayatudeen Yusuf (mhyusuf)"));
            fInfo.appendChild(el("p", "founder-spotlight-bio", founder.bio || ""));
            const fActions = el("div", "action-row founder-actions");
            const fWa = el("a", "btn btn-sm btn-whatsapp", "Connect with Founder on WhatsApp");
            fWa.href = whatsappHref(content.contact_whatsapp, partnershipInquiryMessage("Direct Founder & Partnership Inquiry"));
            fWa.target = "_blank"; fWa.rel = "noopener noreferrer";
            const fPlans = el("button", "btn btn-sm", "View Plans & Pricing");
            fPlans.type = "button";
            fPlans.addEventListener("click", () => { if (ctx.navigate) ctx.navigate({ view: "plans" }); });
            fActions.appendChild(fWa);
            fActions.appendChild(fPlans);
            fInfo.appendChild(fActions);
            fCard.appendChild(fInfo);
            shell.appendChild(fCard);
        }

        if (otherMembers.length) {
            const teamGrid = el("div", "about-team-grid");
            otherMembers.forEach((member) => {
                const card = el("article", "about-glass-card team-rank-card");
                const imgSrc = safeImageUrl(member.photo_url || "");
                if (imgSrc) {
                    const img = document.createElement("img");
                    img.src = imgSrc;
                    img.alt = member.name || "Team Member";
                    img.className = "founder-avatar";
                    img.loading = "lazy";
                    card.appendChild(img);
                } else {
                    const initials = String(member.name || "TM").split(/\s+/).map((w) => w[0] || "").join("").slice(0, 2).toUpperCase();
                    card.appendChild(el("div", "team-initials-avatar", initials));
                }
                const info = el("div", "founder-info");
                info.appendChild(el("span", "chip brass", member.rank || "Leadership"));
                info.appendChild(el("h3", "", member.name || ""));
                info.appendChild(el("p", "", member.bio || ""));
                card.appendChild(info);
                teamGrid.appendChild(card);
            });
            shell.appendChild(teamGrid);
        }

        // 5. Executive Story
        const storyCard = el("article", "about-glass-card about-story-panel");
        storyCard.appendChild(el("span", "about-kicker", "OUR STORY & MARKET REALITY"));
        storyCard.appendChild(el("h3", "", "Why Nigeria Needs SiteSabi Now"));
        storyCard.appendChild(el("p", "about-story-lead", content.story));
        shell.appendChild(storyCard);

        // 6. Core Values Grid (closes previously unrendered core_values parity gap!)
        if (content.core_values.length) {
            const cvHead = el("div", "ws-section-head");
            cvHead.appendChild(el("span", "about-kicker gold", "WHAT GUIDES US"));
            cvHead.appendChild(el("h2", "ws-section-title", "Our Core Values"));
            shell.appendChild(cvHead);

            const cvGrid = el("div", "about-values-grid");
            content.core_values.forEach((v, idx) => {
                const vc = el("article", "about-value-card");
                vc.appendChild(el("span", "about-value-index", "0" + (idx + 1)));
                vc.appendChild(el("h4", "", v.title || ""));
                vc.appendChild(el("p", "", v.detail || ""));
                cvGrid.appendChild(vc);
            });
            shell.appendChild(cvGrid);
        }

        // 7. Strategic Goals & Roadmap
        if (content.goals.length) {
            const goalsCard = el("article", "about-glass-card");
            goalsCard.appendChild(el("span", "about-kicker", "GROWTH ROADMAP"));
            goalsCard.appendChild(el("h3", "", "Strategic Goals & Milestones"));
            const goalsGrid = el("div", "about-roadmap-grid");
            content.goals.forEach((g, idx) => {
                const item = el("div", "about-roadmap-item");
                item.appendChild(el("div", "roadmap-step-badge", "0" + (idx + 1)));
                const body = el("div", "");
                body.appendChild(el("strong", "", g.title || ""));
                body.appendChild(el("p", "", g.detail || ""));
                item.appendChild(body);
                goalsGrid.appendChild(item);
            });
            goalsCard.appendChild(goalsGrid);
            shell.appendChild(goalsCard);
        }

        // 8. Platform Architecture & Trust Strip
        const trustGrid = el("div", "about-trust-grid");
        [
            ["Offline-First Android", "Room v24 keeps quotes, clients & rates working with zero signal on any building site."],
            ["Zero-Egress Media", "Cloudflare R2 serves shop, tool, sample & team photos fast at minimal cost."],
            ["Direct WhatsApp Flow", "Clients message providers directly for samples or catalogs — zero spammy intermediaries."],
            ["1-Rating-Per-Device", "Server-verified integrity prevents fake reviews and protects honest builders."]
        ].forEach(([t, d]) => {
            const tc = el("div", "about-trust-card");
            tc.appendChild(el("strong", "", t));
            tc.appendChild(el("p", "", d));
            trustGrid.appendChild(tc);
        });
        shell.appendChild(trustGrid);

        // 9. Investor & Partner CTA Card
        const investCard = el("article", "about-investor-exec-card");
        investCard.appendChild(el("span", "about-eyebrow-pill", "FOR INVESTORS, DISTRIBUTORS & PARTNERS"));
        investCard.appendChild(el("h2", "", "Partner in Nigeria's Most Practical Construction Network"));
        investCard.appendChild(el("p", "", content.investor_pitch));
        investCard.appendChild(el("p", "about-hq-meta", content.headquarters + "  •  " + content.contact_email + "  •  WhatsApp: " + content.contact_whatsapp + "  •  Call: " + content.contact_phone));
        const invActions = el("div", "action-row about-hero-actions");
        const invBtn = el("a", "btn btn-gold-solid", "Request Investor Deck on WhatsApp");
        invBtn.href = whatsappHref(content.contact_whatsapp, partnershipInquiryMessage("Investor Pitch Deck & Strategic Partnership"));
        invBtn.target = "_blank"; invBtn.rel = "noopener noreferrer";
        const advBtn = el("button", "btn btn-hero-outline", "Advertise With Us");
        advBtn.type = "button";
        advBtn.addEventListener("click", () => { if (ctx.navigate) ctx.navigate({ view: "adverts" }); });
        const homeBtn = el("button", "btn btn-hero-outline", "Back to Marketplace");
        homeBtn.type = "button";
        homeBtn.addEventListener("click", () => { if (ctx.navigate) ctx.navigate({ view: "home" }); });
        invActions.appendChild(invBtn);
        invActions.appendChild(advBtn);
        invActions.appendChild(homeBtn);
        investCard.appendChild(invActions);
        shell.appendChild(investCard);

        container.appendChild(shell);
    }

    async function renderAboutView(container, ctx) {
        const mySeq = ++viewRenderSeq;
        const session = ctx.getSession ? ctx.getSession() : null;
        const isAdmin = Boolean(session && session.user && String(session.user.role || "").toUpperCase() === "ADMIN");
        const initial = cachedAboutContent || defaultAbout();
        paintAboutView(container, ctx, initial, isAdmin);

        if (!ctx || typeof ctx.callRpc !== "function") return;
        try {
            const rows = await ctx.callRpc("get_about_page_content", {});
            if (mySeq !== viewRenderSeq) return; // User navigated away; do not overwrite!
            const r = Array.isArray(rows) ? rows[0] : rows;
            if (r && r.company_name) {
                const fresh = {
                    company_name: r.company_name,
                    hero_title: r.hero_headline || r.hero_title || initial.hero_title,
                    hero_subtitle: r.hero_subheadline || r.hero_subtitle || initial.hero_subtitle,
                    mission: r.mission || initial.mission,
                    vision: r.vision || initial.vision,
                    story: r.executive_story || r.story || initial.story,
                    market_opportunity: r.market_opportunity || "",
                    investor_pitch: r.investor_pitch || initial.investor_pitch,
                    partner_cta_headline: r.partner_cta_headline || "Partner in Nigeria's Most Practical Construction Network",
                    partner_cta_body: r.partner_cta_body || "",
                    contact_whatsapp: r.official_whatsapp || r.contact_whatsapp || OFFICIAL_WA,
                    contact_phone: r.official_phone || r.contact_phone || OFFICIAL_CALL,
                    contact_email: r.official_email || r.contact_email || initial.contact_email,
                    headquarters: r.headquarters || initial.headquarters,
                    metrics: parseJsonArray(r.metrics_json).length ? parseJsonArray(r.metrics_json) : initial.metrics,
                    goals: parseJsonArray(r.goals_json).length ? parseJsonArray(r.goals_json) : initial.goals,
                    core_values: parseJsonArray(r.core_values_json).length ? parseJsonArray(r.core_values_json) : initial.core_values,
                    team: parseJsonArray(r.team_json).length ? parseJsonArray(r.team_json) : initial.team
                };
                cachedAboutContent = fresh;
                paintAboutView(container, ctx, fresh, isAdmin);
            }
        } catch (_e) { /* keep instant default/cached render */ }
    }

    function openAboutEditor(container, ctx, current) {
        const modal = el("div", "modal-backdrop");
        const card = el("div", "modal-card");
        card.appendChild(el("h2", "modal-title", "Edit About Us Page (Full Admin CMS)"));
        card.appendChild(el("p", "card-subtitle", "Every headline, founder bio, team rank, metric, core value, strategic goal & investor pitch updates live across Android & Web."));
        const fields = {};
        const defs = [
            ["company_name", "Company Name", "text"],
            ["hero_title", "Hero Headline", "text"],
            ["hero_subtitle", "Hero Subtitle", "textarea"],
            ["mission", "Mission", "textarea"],
            ["vision", "Vision", "textarea"],
            ["story", "Executive Story", "textarea"],
            ["investor_pitch", "Investor & Partner Pitch", "textarea"],
            ["contact_whatsapp", "WhatsApp Number", "text"],
            ["contact_phone", "Call Number", "text"],
            ["contact_email", "Partner Email", "text"],
            ["headquarters", "Headquarters", "text"]
        ];
        defs.forEach(([key, label, type]) => {
            const lbl = el("label", "field-label", label);
            const input = type === "textarea" ? document.createElement("textarea") : document.createElement("input");
            input.className = "input";
            if (type === "textarea") input.rows = 3;
            input.value = String(current[key] || "");
            lbl.appendChild(input);
            card.appendChild(lbl);
            fields[key] = input;
        });

        const makeJsonField = (label, data, rows) => {
            const lbl = el("label", "field-label", label);
            const ta = document.createElement("textarea");
            ta.className = "input";
            ta.rows = rows || 4;
            ta.value = JSON.stringify(data || [], null, 2);
            lbl.appendChild(ta);
            card.appendChild(lbl);
            return ta;
        };

        const metricsTa = makeJsonField("Key Metrics JSON ([{ value, label }])", current.metrics, 4);
        const valuesTa = makeJsonField("Core Values JSON ([{ title, detail }])", current.core_values, 5);
        const goalsTa = makeJsonField("Strategic Goals JSON ([{ title, detail }])", current.goals, 5);
        const teamTa = makeJsonField("Team Ranks JSON ([{ name, rank, bio, photo_url, is_founder }])", current.team, 6);

        const row = el("div", "action-row");
        const cancel = el("button", "btn", "Cancel");
        cancel.type = "button";
        cancel.addEventListener("click", () => modal.remove());
        const save = el("button", "btn btn-primary", "Save Changes");
        save.type = "button";
        save.addEventListener("click", async () => {
            const safeParse = (ta, fallback) => {
                try {
                    const p = JSON.parse(ta.value);
                    return Array.isArray(p) ? p : fallback;
                } catch (_e) {
                    return fallback;
                }
            };
            const session = ctx.getSession ? ctx.getSession() : null;
            if (!session || !session.user || !session.sessionToken) {
                showGrowthToast("Please sign in as Admin to save About Us changes.", true);
                return;
            }
            try {
                await ctx.callRpc("admin_update_about_page_content", {
                    p_admin_id: session.user.id,
                    p_session_token: session.sessionToken,
                    p_company_name: fields.company_name.value.trim(),
                    p_hero_headline: fields.hero_title.value.trim(),
                    p_hero_subheadline: fields.hero_subtitle.value.trim(),
                    p_mission: fields.mission.value.trim(),
                    p_vision: fields.vision.value.trim(),
                    p_executive_story: fields.story.value.trim(),
                    p_market_opportunity: String(current.market_opportunity || fields.investor_pitch.value.trim()),
                    p_goals_json: JSON.stringify(safeParse(goalsTa, current.goals || [])),
                    p_core_values_json: JSON.stringify(safeParse(valuesTa, current.core_values || [])),
                    p_metrics_json: JSON.stringify(safeParse(metricsTa, current.metrics || [])),
                    p_team_json: JSON.stringify(safeParse(teamTa, current.team || [])),
                    p_investor_pitch: fields.investor_pitch.value.trim(),
                    p_partner_cta_headline: String(current.partner_cta_headline || "Partner in Nigeria's Most Practical Construction Network"),
                    p_partner_cta_body: String(current.partner_cta_body || fields.investor_pitch.value.trim()),
                    p_official_whatsapp: fields.contact_whatsapp.value.trim(),
                    p_official_phone: fields.contact_phone.value.trim(),
                    p_official_email: fields.contact_email.value.trim(),
                    p_headquarters: fields.headquarters.value.trim()
                });
                cachedAboutContent = null;
                modal.remove();
                showGrowthToast("About Us page saved and synced live.", false);
                renderAboutView(container, ctx);
            } catch (err) {
                showGrowthToast("Save failed: " + (err && err.message ? err.message : err), true);
            }
        });
        row.appendChild(cancel);
        row.appendChild(save);
        card.appendChild(row);
        modal.appendChild(card);
        document.body.appendChild(modal);
    }

    // ------------------------------------------------------------------
    // SUBSCRIPTION PLANS VIEW + ADMIN CRUD
    // ------------------------------------------------------------------
    async function renderPlansView(container, ctx) {
        const mySeq = ++viewRenderSeq;
        clearNode(container);
        const session = ctx.getSession ? ctx.getSession() : null;
        const user = session ? session.user : null;
        const isAdmin = Boolean(user && String(user.role || "").toUpperCase() === "ADMIN");
        const waNum = (ctx.getAdminContact && ctx.getAdminContact().whatsapp) || OFFICIAL_WA;

        let plans = defaultPlans();
        try {
            const rows = await ctx.callRpc("list_subscription_plans", { p_include_inactive: isAdmin });
            if (mySeq !== viewRenderSeq) return;
            if (Array.isArray(rows) && rows.length) {
                plans = rows.map((r) => ({ ...r, benefits: parseBenefitsList(r) }));
            }
        } catch (_e) { /* offline default */ }
        if (mySeq !== viewRenderSeq) return;

        const head = el("section", "card plans-hero-card");
        head.appendChild(el("h1", "", "SiteSabi Plans & Pricing"));
        head.appendChild(el("p", "muted", "Start with 1 Month Free (ALL paid features unlocked). After 30 days or when a limit is hit, your account auto-falls back to Forever Free: DP stays visible (no Edit button) and work sample photos stay stored with a blur overlay until renewed."));
        const receiptBox = el("div", "receipt-flow-banner");
        receiptBox.appendChild(el("strong", "", "3-Step WhatsApp Activation & Receipt Flow"));
        receiptBox.appendChild(el("p", "", "1) Tap a plan card to send your account & plan details on WhatsApp → 2) Admin acknowledges & shares payment details; you post your receipt → 3) Admin confirms receipt & activates your plan."));
        head.appendChild(receiptBox);

        const tabs = el("div", "action-row plans-tabs-row");
        let roleTab = user && String(user.role || "").toUpperCase() === "SELLER" ? "SELLER" : "ARTISAN_ENGINEER";
        const proTabBtn = el("button", "btn btn-sm", "Artisans & Engineers");
        const shopTabBtn = el("button", "btn btn-sm", "Material Shop Owners");
        tabs.appendChild(proTabBtn);
        tabs.appendChild(shopTabBtn);
        if (isAdmin) {
            const addPlanBtn = el("button", "btn btn-sm btn-primary", "+ Add Plan");
            addPlanBtn.type = "button";
            addPlanBtn.addEventListener("click", () => openPlanEditor(container, ctx, {
                plan_uid: "plan-" + Date.now(), role_group: roleTab, plan_tier: "PAID",
                plan_name: "", price_ngn: 5000, duration_days: 30, sort_order: 10,
                max_quotes: -1, max_devices: 2, can_edit_dp: true, sample_image_slots: 10,
                is_active: true, benefits: []
            }));
            tabs.appendChild(addPlanBtn);
        }
        head.appendChild(tabs);
        container.appendChild(head);

        const list = el("div", "growth-cards-grid");
        container.appendChild(list);

        function drawCards() {
            clearNode(list);
            proTabBtn.className = "btn btn-sm" + (roleTab === "ARTISAN_ENGINEER" ? " btn-primary" : "");
            shopTabBtn.className = "btn btn-sm" + (roleTab === "SELLER" ? " btn-primary" : "");
            const items = plans.filter((p) => (isAdmin || p.is_active !== false) && (p.role_group === roleTab || p.role_group === "ALL"))
                .sort((a, b) => (Number(a.sort_order) || 0) - (Number(b.sort_order) || 0));
            items.forEach((p) => {
                const c = el("article", "card plan-card tier-" + String(p.plan_tier || "FREE").toLowerCase());
                const top = el("div", "plan-card-top");
                top.appendChild(el("span", "chip " + (p.plan_tier === "PREMIUM" ? "brass" : ""), p.plan_tier || "FREE"));
                top.appendChild(el("strong", "plan-price", formatNaira(p.price_ngn) + (Number(p.price_ngn) > 0 ? " / " + (p.duration_days || 30) + "d" : "")));
                c.appendChild(top);
                c.appendChild(el("h3", "", p.plan_name || "SiteSabi Plan"));
                if (p.tagline) c.appendChild(el("p", "muted", p.tagline));

                const caps = el("div", "take-chips");
                caps.appendChild(el("span", "chip neutral", "DP Edit: " + (p.can_edit_dp ? "Yes" : "No (View-only)")));
                caps.appendChild(el("span", "chip neutral", "Samples: " + (Number(p.sample_image_slots) || 0) + " slots"));
                caps.appendChild(el("span", "chip neutral", "Devices: " + (Number(p.max_devices) || 1)));
                caps.appendChild(el("span", "chip neutral", "Quotes: " + (Number(p.max_quotes) < 0 ? "Unlimited" : (p.max_quotes || 0))));
                c.appendChild(caps);

                const ul = el("ul", "plan-benefits");
                (Array.isArray(p.benefits) ? p.benefits : []).forEach((b) => ul.appendChild(el("li", "", b)));
                c.appendChild(ul);

                const actions = el("div", "action-row");
                const wa = el("a", "btn btn-whatsapp", Number(p.price_ngn) > 0 ? "Subscribe via WhatsApp" : "Ask Admin on WhatsApp");
                wa.href = whatsappHref(waNum, subscriptionPlanMessage(p, user));
                wa.target = "_blank"; wa.rel = "noopener noreferrer";
                actions.appendChild(wa);
                if (isAdmin) {
                    const edit = el("button", "btn btn-sm", "Edit");
                    edit.type = "button";
                    edit.addEventListener("click", () => openPlanEditor(container, ctx, p));
                    actions.appendChild(edit);
                }
                c.appendChild(actions);
                list.appendChild(c);
            });
        }

        proTabBtn.addEventListener("click", () => { roleTab = "ARTISAN_ENGINEER"; drawCards(); });
        shopTabBtn.addEventListener("click", () => { roleTab = "SELLER"; drawCards(); });
        drawCards();
    }

    function openPlanEditor(container, ctx, plan) {
        const modal = el("div", "modal-backdrop");
        const card = el("div", "modal-card");
        card.appendChild(el("h2", "modal-title", "Admin Plan Configuration"));
        const nameIn = el("input", "input"); nameIn.value = plan.plan_name || "";
        const priceIn = el("input", "input"); priceIn.type = "number"; priceIn.value = String(plan.price_ngn || 0);
        const daysIn = el("input", "input"); daysIn.type = "number"; daysIn.value = String(plan.duration_days || 30);
        const slotsIn = el("input", "input"); slotsIn.type = "number"; slotsIn.value = String(plan.sample_image_slots || 0);
        const quotesIn = el("input", "input"); quotesIn.type = "number"; quotesIn.value = String(plan.max_quotes !== undefined ? plan.max_quotes : -1);
        const editDpChk = document.createElement("input"); editDpChk.type = "checkbox"; editDpChk.checked = Boolean(plan.can_edit_dp);
        const benefitsTa = document.createElement("textarea"); benefitsTa.className = "input"; benefitsTa.rows = 4;
        benefitsTa.value = (Array.isArray(plan.benefits) ? plan.benefits : []).join("\n");

        [["Plan Name", nameIn], ["Price (NGN)", priceIn], ["Duration (days)", daysIn], ["Sample Image Slots", slotsIn], ["Max Quotes (-1 = Unlimited)", quotesIn]].forEach(([l, i]) => {
            const lbl = el("label", "field-label", l); lbl.appendChild(i); card.appendChild(lbl);
        });
        const chkLbl = el("label", "field-label checkbox-label"); chkLbl.appendChild(editDpChk); chkLbl.appendChild(document.createTextNode(" Allow Edit Display Picture")); card.appendChild(chkLbl);
        const bLbl = el("label", "field-label", "Card Benefits (one per line)"); bLbl.appendChild(benefitsTa); card.appendChild(bLbl);

        const row = el("div", "action-row");
        const cancel = el("button", "btn", "Cancel"); cancel.type = "button"; cancel.addEventListener("click", () => modal.remove());
        const save = el("button", "btn btn-primary", "Save Plan"); save.type = "button";
        save.addEventListener("click", async () => {
            const session = ctx.getSession ? ctx.getSession() : null;
            if (!session || !session.user || !session.sessionToken) {
                showGrowthToast("Please sign in as Admin to save plans.", true);
                return;
            }
            try {
                await ctx.callRpc("admin_upsert_subscription_plan", {
                    p_admin_id: session.user.id, p_session_token: session.sessionToken,
                    p_plan_uid: plan.plan_uid, p_role_group: plan.role_group, p_plan_tier: plan.plan_tier,
                    p_plan_name: nameIn.value.trim(), p_tagline: plan.tagline || "",
                    p_price_ngn: Number(priceIn.value) || 0, p_duration_days: Number(daysIn.value) || 30,
                    p_max_quotes: Number(quotesIn.value), p_max_devices: Number(plan.max_devices) || 1,
                    p_can_edit_dp: editDpChk.checked, p_sample_image_slots: Number(slotsIn.value) || 0,
                    p_can_bulk_csv: Boolean(plan.can_bulk_csv), p_can_flash_deals: Boolean(plan.can_flash_deals),
                    p_can_price_alerts: Boolean(plan.can_price_alerts), p_can_list_tools: Boolean(plan.can_list_tools),
                    p_search_priority_boost: Number(plan.search_priority_boost) || 0,
                    p_verified_badge: Boolean(plan.verified_badge), p_custom_pdf_logo: Boolean(plan.custom_pdf_logo),
                    p_benefits_text: benefitsTa.value.split("\n").map((s) => s.trim()).filter(Boolean).join("\n"),
                    p_is_trial_plan: Boolean(plan.is_trial_plan),
                    p_is_default_free: Boolean(plan.is_default_free),
                    p_sort_order: Number(plan.sort_order) || 10, p_is_active: true
                });
                modal.remove();
                showGrowthToast("Subscription plan saved.", false);
                renderPlansView(container, ctx);
            } catch (err) {
                showGrowthToast("Save failed: " + (err && err.message ? err.message : err), true);
            }
        });
        row.appendChild(cancel);
        if (isAdminPlanExisting(plan)) {
            const del = el("button", "btn btn-sm", "Delete");
            del.type = "button";
            del.addEventListener("click", async () => {
                const session = ctx.getSession ? ctx.getSession() : null;
                if (!session || !session.user || !session.sessionToken) {
                    showGrowthToast("Please sign in as Admin to delete plans.", true);
                    return;
                }
                try {
                    await ctx.callRpc("admin_delete_subscription_plan", {
                        p_admin_id: session.user.id, p_session_token: session.sessionToken,
                        p_plan_uid: plan.plan_uid
                    });
                    modal.remove();
                    showGrowthToast("Subscription plan deleted.", false);
                    renderPlansView(container, ctx);
                } catch (err) {
                    showGrowthToast("Delete failed: " + (err && err.message ? err.message : err), true);
                }
            });
            row.appendChild(del);
        }
        row.appendChild(save); card.appendChild(row);
        modal.appendChild(card); document.body.appendChild(modal);
    }

    function isAdminPlanExisting(plan) {
        return Boolean(plan && plan.plan_uid && !String(plan.plan_uid).startsWith("plan-"));
    }

    // ------------------------------------------------------------------
    // ADVERT SUBSCRIPTIONS VIEW (MULTI-TAKE + STATE/LGA/MARKET/VERTICAL + ADMIN CRUD)
    // ------------------------------------------------------------------
    async function renderAdvertsView(container, ctx) {
        const mySeq = ++viewRenderSeq;
        clearNode(container);
        const session = ctx.getSession ? ctx.getSession() : null;
        const user = session ? session.user : null;
        const isAdmin = Boolean(user && String(user.role || "").toUpperCase() === "ADMIN");
        const waNum = (ctx.getAdminContact && ctx.getAdminContact().whatsapp) || OFFICIAL_WA;

        let packages = defaultAdvertPackages();
        try {
            const rows = await ctx.callRpc("list_advert_packages", { p_include_inactive: isAdmin });
            if (mySeq !== viewRenderSeq) return;
            if (Array.isArray(rows) && rows.length) {
                packages = rows.map((r) => ({
                    ...r,
                    scope_level: r.scope_type || r.scope_level || "STATE",
                    tagline: r.description || r.tagline || "",
                    benefits: parseBenefitsList(r)
                }));
            }
        } catch (_e) { /* offline default */ }
        if (mySeq !== viewRenderSeq) return;

        const head = el("section", "card advert-hero-card");
        head.appendChild(el("h1", "", "Advert Subscriptions & Targeting"));
        head.appendChild(el("p", "muted", "Choose your audience take (Unregistered Guests, Clients/Market, Artisans & Engineers, Shop Owners, or All Users), narrow by State, LGA, Market/Plaza, and Vertical — then book directly on WhatsApp."));

        const targetPanel = el("div", "advert-target-panel");
        const targetHead = el("div", "advert-target-head");
        targetHead.appendChild(el("strong", "", "Target Campaign Scope"));
        targetHead.appendChild(el("span", "", "Your selections automatically fill into your WhatsApp booking message."));
        targetPanel.appendChild(targetHead);

        let selectedTake = "ALL";
        const stateIn = el("input", "input"); stateIn.placeholder = "e.g. Lagos, FCT Abuja, Kano";
        const lgaIn = el("input", "input"); lgaIn.placeholder = "e.g. Ikeja, Municipal (optional)";
        const marketIn = el("input", "input"); marketIn.placeholder = "e.g. Dei-Dei, Alaba (optional)";
        const vertIn = el("input", "input"); vertIn.value = "ALL"; vertIn.placeholder = "e.g. ALL, ELECTRICAL, TILING";

        const targetRow = el("div", "filter-grid cols-2 advert-target-grid");
        [["State", stateIn], ["LGA", lgaIn], ["Market / Plaza", marketIn], ["Vertical", vertIn]].forEach(([l, i]) => {
            const lbl = el("label", "field-label", l); lbl.appendChild(i); targetRow.appendChild(lbl);
        });
        targetPanel.appendChild(targetRow);

        const chipsRow = el("div", "take-chips advert-takes-row");
        const takes = [["ALL", "All Takes"], ["UNREGISTERED", "Guests"], ["CLIENT", "Clients / Market"], ["ARTISAN", "Artisans & Eng."], ["SELLER", "Shop Owners"]];
        const takeBtns = {};
        takes.forEach(([k, label]) => {
            const b = el("button", "btn btn-sm", label);
            b.type = "button";
            b.addEventListener("click", () => { selectedTake = k; drawPackages(); });
            takeBtns[k] = b;
            chipsRow.appendChild(b);
        });
        if (isAdmin) {
            const addPkgBtn = el("button", "btn btn-sm btn-primary", "+ Add Package");
            addPkgBtn.type = "button";
            addPkgBtn.addEventListener("click", () => openAdvertPackageEditor(container, ctx, {
                package_uid: "ad-" + Date.now(), package_name: "", target_audience: selectedTake,
                scope_level: "STATE", target_vertical: "ALL", price_ngn: 20000, duration_days: 30,
                sort_order: 10, tagline: "", benefits: [], is_active: true
            }, true));
            chipsRow.appendChild(addPkgBtn);
        }
        targetPanel.appendChild(chipsRow);
        head.appendChild(targetPanel);
        container.appendChild(head);

        const grid = el("div", "growth-cards-grid");
        container.appendChild(grid);

        function drawPackages() {
            clearNode(grid);
            Object.keys(takeBtns).forEach((k) => {
                takeBtns[k].className = "btn btn-sm" + (selectedTake === k ? " btn-primary" : "");
            });
            const items = packages.filter((p) => (isAdmin || p.is_active !== false) && (selectedTake === "ALL" || p.target_audience === selectedTake || p.target_audience === "ALL"));
            items.forEach((p) => {
                const c = el("article", "card plan-card");
                const top = el("div", "plan-card-top");
                top.appendChild(el("span", "chip brass", p.target_audience || "ALL"));
                top.appendChild(el("strong", "plan-price", formatNaira(p.price_ngn) + " / " + (p.duration_days || 30) + "d"));
                c.appendChild(top);
                c.appendChild(el("h3", "", p.package_name || "Advert Package"));
                c.appendChild(el("p", "muted", "Scope: " + (p.scope_level || "STATE") + " • Vertical: " + (p.target_vertical || "ALL")));
                if (p.tagline) c.appendChild(el("p", "", p.tagline));
                const ul = el("ul", "plan-benefits");
                (Array.isArray(p.benefits) ? p.benefits : []).forEach((b) => ul.appendChild(el("li", "", b)));
                c.appendChild(ul);
                const actions = el("div", "action-row");
                const wa = el("a", "btn btn-whatsapp", "Book Ad on WhatsApp");
                wa.href = "#";
                wa.addEventListener("click", (e) => {
                    e.preventDefault();
                    const rawHref = whatsappHref(waNum, advertPackageMessage(p, {
                        state: stateIn.value.trim(), lga: lgaIn.value.trim(),
                        market: marketIn.value.trim(), vertical: vertIn.value.trim() || "ALL"
                    }, user));
                    const safeHref = window.SITESABI_SAFE && typeof window.SITESABI_SAFE.safeUrl === "function"
                        ? window.SITESABI_SAFE.safeUrl(rawHref, { allowRelative: false })
                        : rawHref;
                    if (safeHref) window.open(safeHref, "_blank", "noopener,noreferrer");
                });
                actions.appendChild(wa);
                if (isAdmin) {
                    const edit = el("button", "btn btn-sm", "Edit");
                    edit.type = "button";
                    edit.addEventListener("click", () => openAdvertPackageEditor(container, ctx, p, false));
                    actions.appendChild(edit);
                }
                c.appendChild(actions);
                grid.appendChild(c);
            });
        }
        drawPackages();
    }

    function openAdvertPackageEditor(container, ctx, pkg, isNew) {
        const modal = el("div", "modal-backdrop");
        const card = el("div", "modal-card");
        card.appendChild(el("h2", "modal-title", isNew ? "Add Advert Package" : "Edit Advert Package"));
        const nameIn = el("input", "input"); nameIn.value = pkg.package_name || "";
        const audienceIn = el("input", "input"); audienceIn.value = pkg.target_audience || "ALL";
        const scopeIn = el("input", "input"); scopeIn.value = pkg.scope_level || "STATE";
        const vertIn = el("input", "input"); vertIn.value = pkg.target_vertical || "ALL";
        const priceIn = el("input", "input"); priceIn.type = "number"; priceIn.value = String(pkg.price_ngn || 20000);
        const daysIn = el("input", "input"); daysIn.type = "number"; daysIn.value = String(pkg.duration_days || 30);
        const tagIn = el("input", "input"); tagIn.value = pkg.tagline || "";
        const benTa = document.createElement("textarea"); benTa.className = "input"; benTa.rows = 3;
        benTa.value = (Array.isArray(pkg.benefits) ? pkg.benefits : []).join("\n");

        [["Package Name", nameIn], ["Audience (ALL/UNREGISTERED/CLIENT/ARTISAN/SELLER)", audienceIn], ["Scope (NATIONAL/STATE/LGA/MARKET)", scopeIn], ["Vertical", vertIn], ["Price (NGN)", priceIn], ["Duration (days)", daysIn], ["Tagline", tagIn]].forEach(([l, i]) => {
            const lbl = el("label", "field-label", l); lbl.appendChild(i); card.appendChild(lbl);
        });
        const bLbl = el("label", "field-label", "Benefits (one per line)"); bLbl.appendChild(benTa); card.appendChild(bLbl);

        const row = el("div", "action-row");
        const cancel = el("button", "btn", "Cancel"); cancel.type = "button"; cancel.addEventListener("click", () => modal.remove());
        const save = el("button", "btn btn-primary", "Save Package"); save.type = "button";
        save.addEventListener("click", async () => {
            const session = ctx.getSession ? ctx.getSession() : null;
            if (!session || !session.user || !session.sessionToken) {
                showGrowthToast("Please sign in as Admin to save advert packages.", true);
                return;
            }
            try {
                await ctx.callRpc("admin_upsert_advert_package", {
                    p_admin_id: session.user.id, p_session_token: session.sessionToken,
                    p_package_uid: pkg.package_uid, p_package_name: nameIn.value.trim(),
                    p_ad_tier: String(pkg.ad_tier || "TARGETED_LOCAL").toUpperCase(),
                    p_target_audience: audienceIn.value.trim().toUpperCase() || "ALL",
                    p_scope_type: scopeIn.value.trim().toUpperCase() || "STATE",
                    p_target_vertical: vertIn.value.trim().toUpperCase() || "ALL",
                    p_description: tagIn.value.trim(),
                    p_price_ngn: Number(priceIn.value) || 0, p_duration_days: Number(daysIn.value) || 30,
                    p_max_slots: Number(pkg.max_slots) || 1,
                    p_benefits_text: benTa.value.split("\n").map((s) => s.trim()).filter(Boolean).join("\n"),
                    p_sort_order: Number(pkg.sort_order) || 10, p_is_active: true
                });
                modal.remove();
                showGrowthToast("Advert package saved.", false);
                renderAdvertsView(container, ctx);
            } catch (err) {
                showGrowthToast("Save failed: " + (err && err.message ? err.message : err), true);
            }
        });
        row.appendChild(cancel);
        if (!isNew) {
            const del = el("button", "btn btn-sm", "Delete");
            del.type = "button";
            del.addEventListener("click", async () => {
                const session = ctx.getSession ? ctx.getSession() : null;
                if (!session || !session.user || !session.sessionToken) {
                    showGrowthToast("Please sign in as Admin to delete advert packages.", true);
                    return;
                }
                try {
                    await ctx.callRpc("admin_delete_advert_package", {
                        p_admin_id: session.user.id, p_session_token: session.sessionToken,
                        p_package_uid: pkg.package_uid
                    });
                    modal.remove();
                    showGrowthToast("Advert package deleted.", false);
                    renderAdvertsView(container, ctx);
                } catch (err) {
                    showGrowthToast("Delete failed: " + (err && err.message ? err.message : err), true);
                }
            });
            row.appendChild(del);
        }
        row.appendChild(save); card.appendChild(row);
        modal.appendChild(card); document.body.appendChild(modal);
    }

    // ------------------------------------------------------------------
    // PORTFOLIO WORK SAMPLES MANAGER (BLURRED ON FREEMIUM FALLBACK)
    // ------------------------------------------------------------------
    async function renderPortfolioSamplesSection(container, ctx, ownerUser) {
        const wrap = el("section", "card");
        const isBlurred = shouldBlurPortfolioImages(ownerUser);
        const slots = defaultSampleSlots(ownerUser);
        const session = ctx.getSession ? ctx.getSession() : null;

        wrap.appendChild(el("h3", "", isBlurred ? "Work Samples & Portfolio (Blurred on Freemium)" : "Work Samples & Portfolio"));
        wrap.appendChild(el("p", "muted", isBlurred
            ? "Your Display Picture stays sharp, while previously uploaded work samples remain stored and covered with a blur overlay until you renew your subscription."
            : "Upload completed work samples or catalog images (" + slots + " slots on your plan)."));

        const grid = el("div", "samples-grid");
        wrap.appendChild(grid);
        container.appendChild(wrap);

        async function loadSamples() {
            clearNode(grid);
            let rows = [];
            try {
                rows = await ctx.callRpc("list_my_portfolio_samples", {
                    p_user_id: session.user.id, p_session_token: session.sessionToken
                });
            } catch (_e) { rows = []; }
            if (!Array.isArray(rows) || !rows.length) {
                grid.appendChild(el("p", "muted", "No work samples uploaded yet."));
                return;
            }
            rows.forEach((s) => {
                const tile = el("div", "sample-tile");
                const imgBox = el("div", "sample-img-wrap");
                const img = document.createElement("img");
                img.src = safeImageUrl(s.image_url);
                img.alt = s.title || "Work Sample";
                img.className = "sample-img" + ((isBlurred || s.is_blurred) ? " blurred-sample" : "");
                imgBox.appendChild(img);
                if (isBlurred || s.is_blurred) {
                    const overlay = el("div", "sample-lock-overlay");
                    overlay.appendChild(el("span", "", "Locked • Renew Plan"));
                    imgBox.appendChild(overlay);
                }
                tile.appendChild(imgBox);
                tile.appendChild(el("span", "sample-caption", s.title || "Work Sample"));
                if (session && s.sample_uid) {
                    const delBtn = el("button", "btn btn-sm", "Remove");
                    delBtn.type = "button";
                    delBtn.addEventListener("click", async () => {
                        try {
                            await ctx.callRpc("delete_portfolio_sample", {
                                p_user_id: session.user.id, p_session_token: session.sessionToken,
                                p_sample_uid: s.sample_uid
                            });
                            loadSamples();
                        } catch (err) {
                            showGrowthToast("Could not remove sample: " + (err && err.message ? err.message : err), true);
                        }
                    });
                    tile.appendChild(delBtn);
                }
                grid.appendChild(tile);
            });
        }

        if (!isBlurred && slots > 0 && window.SITESABI_MEDIA && typeof window.SITESABI_MEDIA.createUploadField === "function") {
            const titleIn = el("input", "input"); titleIn.placeholder = "Sample title (e.g. Modern POP Living Room)";
            wrap.appendChild(titleIn);
            const uploader = window.SITESABI_MEDIA.createUploadField({
                label: "Upload Work Sample (Cloudflare R2)",
                initialUrl: "", folder: "samples", session: session, lockedReason: ""
            });
            wrap.appendChild(uploader.el);
            const addBtn = el("button", "btn btn-primary btn-sm", "Save Work Sample");
            addBtn.type = "button";
            addBtn.addEventListener("click", async () => {
                const url = uploader.getValue();
                if (!url) return;
                try {
                    await ctx.callRpc("add_portfolio_sample", {
                        p_user_id: session.user.id, p_session_token: session.sessionToken,
                        p_title: titleIn.value.trim() || "Work Sample",
                        p_image_url: url, p_category: "WORK_SAMPLE", p_caption: ""
                    });
                    titleIn.value = "";
                    showGrowthToast("Work sample saved.", false);
                    loadSamples();
                } catch (err) {
                    showGrowthToast(err && err.message ? err.message : "Upload failed", true);
                }
            });
            wrap.appendChild(addBtn);
        }
        loadSamples();
    }

    async function renderPublicPortfolioSamples(container, ctx, ownerUserId) {
        if (!ownerUserId || !ctx || typeof ctx.callRpc !== "function") return;
        let rows = [];
        try {
            rows = await ctx.callRpc("list_public_portfolio_samples", { p_owner_user_id: ownerUserId });
        } catch (_e) { return; }
        if (!Array.isArray(rows) || !rows.length) return;
        const card = el("section", "card");
        card.appendChild(el("h3", "", "Completed Work Samples"));
        const grid = el("div", "samples-grid");
        rows.forEach((s) => {
            const tile = el("div", "sample-tile");
            const imgBox = el("div", "sample-img-wrap");
            const img = document.createElement("img");
            img.src = safeImageUrl(s.image_url);
            img.alt = s.title || "Work Sample";
            img.loading = "lazy";
            img.className = "sample-img" + (s.is_blurred ? " blurred-sample" : "");
            imgBox.appendChild(img);
            if (s.is_blurred) {
                const overlay = el("div", "sample-lock-overlay");
                overlay.appendChild(el("span", "", "Locked • Ask via WA"));
                imgBox.appendChild(overlay);
            }
            tile.appendChild(imgBox);
            tile.appendChild(el("span", "sample-caption", s.title || "Work Sample"));
            grid.appendChild(tile);
        });
        card.appendChild(grid);
        container.appendChild(card);
    }

    window.SITESABI_GROWTH = {
        OFFICIAL_WA,
        OFFICIAL_CALL,
        TRIAL_DAYS,
        isIn30DayTrial,
        effectivePlanTier,
        isAutoFallbackFreemium,
        canEditDisplayPicture,
        shouldBlurPortfolioImages,
        defaultSampleSlots,
        whatsappHref,
        callHref,
        providerRequestSamplesMessage,
        sellerCatalogPhotosMessage,
        subscriptionPlanMessage,
        advertPackageMessage,
        partnershipInquiryMessage,
        renderAboutView,
        renderPlansView,
        renderAdvertsView,
        renderPortfolioSamplesSection,
        renderPublicPortfolioSamples
    };
})();
