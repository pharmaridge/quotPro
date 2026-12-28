// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
/**
 * Safe-DOM inline SVG icon & illustration library for Quote Ridge Market Place.
 * Strictly uses document.createElementNS (zero innerHTML / string injection).
 */
(function () {
    "use strict";

    const SVG_NS = "http://www.w3.org/2000/svg";

    function svgEl(tag, attrs) {
        const node = document.createElementNS(SVG_NS, tag);
        if (attrs) {
            Object.keys(attrs).forEach((k) => node.setAttribute(k, String(attrs[k])));
        }
        return node;
    }

    function appendShapes(svg, shapes) {
        shapes.forEach(([tag, attrs]) => svg.appendChild(svgEl(tag, attrs)));
        return svg;
    }

    // 24x24 crisp stroke icons (all paths/shapes validated safe geometry)
    const ICONS = {
        // Core UI & Navigation
        home: [
            ["path", { d: "M3 10.5L12 3l9 7.5" }],
            ["path", { d: "M5 9.5V20a1 1 0 001 1h12a1 1 0 001-1V9.5" }],
            ["path", { d: "M9.5 21v-6h5v6" }]
        ],
        grid_all: [
            ["rect", { x: "3", y: "3", width: "7", height: "7", rx: "1.8" }],
            ["rect", { x: "14", y: "3", width: "7", height: "7", rx: "1.8" }],
            ["rect", { x: "3", y: "14", width: "7", height: "7", rx: "1.8" }],
            ["rect", { x: "14", y: "14", width: "7", height: "7", rx: "1.8" }]
        ],
        arrow_right: [
            ["path", { d: "M5 12h14" }],
            ["path", { d: "M13 6l6 6-6 6" }]
        ],
        directions: [
            ["path", { d: "M12 2L22 12 12 22 2 12z" }],
            ["path", { d: "M9.5 14.5v-3a1.5 1.5 0 011.5-1.5h4" }],
            ["path", { d: "M13.2 8l2 2-2 2" }]
        ],
        locate: [
            ["circle", { cx: "12", cy: "12", r: "3.2" }],
            ["circle", { cx: "12", cy: "12", r: "7.5" }],
            ["path", { d: "M12 2v2.5M12 19.5V22M2 12h2.5M19.5 12H22" }]
        ],
        map_pin: [
            ["path", { d: "M12 21s7-5.9 7-11a7 7 0 10-14 0c0 5.1 7 11 7 11z" }],
            ["circle", { cx: "12", cy: "10", r: "2.5" }]
        ],
        map_pin_line: [
            ["path", { d: "M3 6l6-2 6 2 6-2v14l-6 2-6-2-6 2V6z" }],
            ["path", { d: "M9 4v14M15 6v14" }]
        ],
        state_map: [
            ["path", { d: "M12 21s6.5-5.6 6.5-10.5a6.5 6.5 0 10-13 0C5.5 15.4 12 21 12 21z" }],
            ["path", { d: "M9.5 10.5h5M12 8v5" }]
        ],
        market_stall: [
            ["path", { d: "M4 9l1.2-4.5h13.6L20 9" }],
            ["path", { d: "M3 9h18v1.5a2.5 2.5 0 01-5 0 2.5 2.5 0 01-5 0 2.5 2.5 0 01-5 0 2.5 2.5 0 01-3 2.4V9z" }],
            ["path", { d: "M5 13v7h14v-7" }],
            ["path", { d: "M10 20v-4h4v4" }]
        ],
        store: [
            ["path", { d: "M4 10h16v10H4z" }],
            ["path", { d: "M3 10l2-5h14l2 5" }],
            ["path", { d: "M9 20v-5h6v5" }],
            ["path", { d: "M4 13h16" }]
        ],
        phone: [
            ["path", { d: "M6.5 3.5h3l1.5 4.2-2 1.4a13 13 0 005.9 5.9l1.4-2 4.2 1.5v3A2 2 0 0118.5 19.5C10.5 19.5 4.5 13.5 4.5 5.5A2 2 0 016.5 3.5z" }]
        ],
        whatsapp: [
            ["path", { d: "M12 3.2a8.8 8.8 0 00-7.6 13.2L3 21l4.8-1.3A8.8 8.8 0 1012 3.2z" }],
            ["path", { d: "M9.3 8.8c.2-.4.5-.4.8-.4h.5c.2 0 .4.1.5.4l.7 1.6c.1.2.1.4-.1.6l-.5.6c.5.9 1.3 1.7 2.2 2.2l.6-.5c.2-.2.4-.2.6-.1l1.6.7c.3.1.4.3.4.5v.5c0 .3 0 .6-.4.8-.5.3-1.4.5-2.6 0-1.6-.7-3.4-2.5-4.1-4.1-.5-1.2-.3-2.1 0-2.6z" }]
        ],
        mail: [
            ["rect", { x: "3", y: "5", width: "18", height: "14", rx: "2.2" }],
            ["path", { d: "M3.5 6.5l8.5 6.2 8.5-6.2" }]
        ],
        star: [
            ["path", { d: "M12 3l2.6 5.4 5.9.8-4.3 4.2 1 5.9L12 16.5 6.8 19.3l1-5.9-4.3-4.2 5.9-.8L12 3z" }]
        ],
        search: [
            ["circle", { cx: "11", cy: "11", r: "6.5" }],
            ["path", { d: "M16 16l4.5 4.5" }]
        ],
        shield: [
            ["path", { d: "M12 3l7.5 3v5.8c0 4.6-3.2 8.2-7.5 9.2-4.3-1-7.5-4.6-7.5-9.2V6L12 3z" }],
            ["path", { d: "M8.8 12.2l2.1 2.1 4.4-4.4" }]
        ],
        user: [
            ["circle", { cx: "12", cy: "8", r: "4" }],
            ["path", { d: "M4.5 20a7.5 7.5 0 0115 0" }]
        ],
        box: [
            ["path", { d: "M12 3l8 4.5v9L12 21l-8-4.5v-9L12 3z" }],
            ["path", { d: "M12 12l8-4.5M12 12v9M12 12L4 7.5" }]
        ],
        sort_near: [
            ["path", { d: "M12 2l3 8 8 3-8 3-3 8-3-8-8-3 8-3 3-8z" }]
        ],
        check: [
            ["path", { d: "M5 12.5l4.5 4.5L19 7.5" }]
        ],
        tag: [
            ["path", { d: "M3.5 11.5V4.5a1 1 0 011-1h7L20.5 12.5a1.5 1.5 0 010 2.1l-5.9 5.9a1.5 1.5 0 01-2.1 0L3.5 11.5z" }],
            ["circle", { cx: "8.2", cy: "8.2", r: "1.3" }]
        ],

        // 25 Building Trade Verticals + 3 Product Categories
        ALUMINUM: [
            ["rect", { x: "3.5", y: "4", width: "17", height: "16", rx: "1.5" }],
            ["path", { d: "M12 4v16M3.5 12h17" }],
            ["path", { d: "M6.5 7l2 2M15.5 7l2 2M6.5 15l2 2" }]
        ],
        WELDING: [
            ["path", { d: "M12 3c1.8 3.2 5.2 5.4 5.2 9.4a5.2 5.2 0 11-10.4 0c0-2.1 1-3.8 2.2-5.1.2 1.7 1.1 2.7 2.2 2.9-.5-2.6-.1-5 .8-7.2z" }],
            ["path", { d: "M5 4l1.5 1.5M19 4l-1.5 1.5M4 11h1.5M18.5 11H20" }]
        ],
        BLOCKWORK: [
            ["rect", { x: "3", y: "4", width: "18", height: "16", rx: "1.2" }],
            ["path", { d: "M3 9.3h18M3 14.7h18M12 4v5.3M7.5 9.3v5.4M16.5 9.3v5.4M12 14.7V20" }]
        ],
        IRON_BENDING: [
            ["path", { d: "M4 7h11a3 3 0 010 6H9a3 3 0 000 6h11" }],
            ["path", { d: "M7 5.5v3M17 17.5v3" }]
        ],
        ROOFING_WOOD: [
            ["path", { d: "M2.5 12.5L12 4l9.5 8.5" }],
            ["path", { d: "M5 10.5V20h14v-9.5" }],
            ["path", { d: "M9 12.5h6M12 4v8.5" }]
        ],
        EXCAVATION_CONCRETE: [
            ["path", { d: "M14.5 4.5l5 5-7.5 7.5a3.5 3.5 0 01-5-5l7.5-7.5z" }],
            ["path", { d: "M4 20l4.5-4.5M3 17l4 4" }]
        ],
        PLASTERING: [
            ["path", { d: "M4 14l9-9 4 4-9 9H4v-4z" }],
            ["path", { d: "M15 7l4-3 2 2-3 4" }],
            ["path", { d: "M3 20h18" }]
        ],
        PAINTING: [
            ["rect", { x: "4", y: "4", width: "13", height: "5.5", rx: "1.5" }],
            ["path", { d: "M17 6.8h2a1.5 1.5 0 011.5 1.5v2a1.5 1.5 0 01-1.5 1.5h-7a1.5 1.5 0 00-1.5 1.5v1.5" }],
            ["rect", { x: "9", y: "14.8", width: "3", height: "6", rx: "1.2" }]
        ],
        CABINETRY_JOINERY: [
            ["rect", { x: "4", y: "3.5", width: "16", height: "17", rx: "1.8" }],
            ["path", { d: "M4 10h16M4 15.5h16M12 10v10.5" }],
            ["path", { d: "M10 6.8h4M8.5 12.8h1M14.5 12.8h1" }]
        ],
        GLASS_CUBICLES: [
            ["rect", { x: "4", y: "3.5", width: "16", height: "17", rx: "1.5" }],
            ["path", { d: "M12 3.5v17" }],
            ["path", { d: "M7 7.5l2.5 2.5M6.8 10.5L8.3 12M15 7.5l2 2" }]
        ],
        ELECTRICAL: [
            ["path", { d: "M13 2.5L5.5 13h6L10.5 21.5 18.5 11h-6L13 2.5z" }]
        ],
        PLUMBING: [
            ["path", { d: "M4 9h9a3 3 0 013 3v3" }],
            ["path", { d: "M4 5v8M12 15h8" }],
            ["path", { d: "M16 18.5c0 1.3 1 2.2 2 2.2s2-.9 2-2.2c0-1.1-2-3.2-2-3.2s-2 2.1-2 3.2z" }]
        ],
        BOREHOLE_WATER: [
            ["path", { d: "M12 3.5c3.5 4.2 6.2 7.5 6.2 10.6a6.2 6.2 0 11-12.4 0C5.8 11 8.5 7.7 12 3.5z" }],
            ["path", { d: "M8.8 14.5a3.5 3.5 0 003.5 3" }]
        ],
        SOLAR: [
            ["rect", { x: "3", y: "10", width: "18", height: "9", rx: "1.4" }],
            ["path", { d: "M3 14.5h18M9 10v9M15 10v9" }],
            ["path", { d: "M12 3.5v2.2M6.8 5.2l1.4 1.4M17.2 5.2l-1.4 1.4M9 7.8a3 3 0 016 0" }]
        ],
        TILING: [
            ["rect", { x: "3.5", y: "3.5", width: "17", height: "17", rx: "1.4" }],
            ["path", { d: "M12 3.5v17M3.5 12h17M3.5 7.75h8.5M12 16.25h8.5" }]
        ],
        POP: [
            ["path", { d: "M3 8h18" }],
            ["path", { d: "M5 8v2.5a7 7 0 0014 0V8" }],
            ["path", { d: "M12 17.5v3M8.5 20.5h7" }]
        ],
        INTERLOCK: [
            ["path", { d: "M4 6h7v5H4zM13 6h7v5h-7zM4 13h4v5H4zM10 13h10v5H10z" }],
            ["path", { d: "M7.5 11v2M16.5 11v2" }]
        ],
        LANDSCAPING: [
            ["path", { d: "M12 20V10" }],
            ["path", { d: "M12 11c0-4 3.2-7 7.5-7 0 4.3-3 7-7.5 7z" }],
            ["path", { d: "M12 14c0-3.5-2.8-6-6.5-6 0 3.7 2.5 6 6.5 6z" }],
            ["path", { d: "M6 20h12" }]
        ],
        HVAC_AC: [
            ["path", { d: "M12 3v18M3 12h18" }],
            ["path", { d: "M5.8 5.8l12.4 12.4M18.2 5.8L5.8 18.2" }],
            ["path", { d: "M9.8 4.8L12 7l2.2-2.2M9.8 19.2L12 17l2.2 2.2" }]
        ],
        SECURITY_CCTV: [
            ["path", { d: "M3.5 9.5l12.5-4 2.5 6.8-12.5 4z" }],
            ["path", { d: "M18.5 11.2l2.5-1.5v5l-3.2-.6" }],
            ["path", { d: "M7 15.8V20h5" }]
        ],
        SMART_ACCESS: [
            ["rect", { x: "6", y: "10.5", width: "12", height: "9.5", rx: "2" }],
            ["path", { d: "M8.5 10.5V7.8a3.5 3.5 0 017 0v2.7" }],
            ["circle", { cx: "12", cy: "15.2", r: "1.4" }]
        ],
        SCAFFOLD_RENTAL: [
            ["path", { d: "M5 3.5v17M19 3.5v17" }],
            ["path", { d: "M5 7h14M5 13h14M5 18.5h14" }],
            ["path", { d: "M5 7l14 6M19 7L5 13" }]
        ],
        ARCHITECTURE: [
            ["path", { d: "M4 19.5L18 5.5l1.8 1.8L5.8 21.3H4v-1.8z" }],
            ["path", { d: "M4 19.5V7.5L16 19.5H4z" }]
        ],
        SITE_ENGINEERING: [
            ["path", { d: "M4.5 14a7.5 7.5 0 0115 0" }],
            ["path", { d: "M2.5 14.5h19a1 1 0 011 1v1H1.5v-1a1 1 0 011-1z" }],
            ["path", { d: "M10.5 6.5V10M13.5 6.5V10" }]
        ],
        SURVEY_GEOTECH: [
            ["rect", { x: "8", y: "4.5", width: "8", height: "5", rx: "1" }],
            ["path", { d: "M12 9.5V15M12 12l-5 8M12 12l5 8" }],
            ["circle", { cx: "12", cy: "7", r: "1.2" }]
        ],
        TOOLS_HARDWARE: [
            ["path", { d: "M14.7 6.3a4 4 0 00-5.4 5.4L4 17l3 3 5.3-5.3a4 4 0 005.4-5.4l-2.3 2.3-2.5-2.5 1.8-2.8z" }]
        ],
        SAFETY_PPE: [
            ["path", { d: "M12 3l7.5 3v5.8c0 4.6-3.2 8.2-7.5 9.2-4.3-1-7.5-4.6-7.5-9.2V6L12 3z" }],
            ["path", { d: "M12 8.5v7M8.5 12h7" }]
        ],
        GENERAL_MATERIALS: [
            ["path", { d: "M12 3l8 4.5v9L12 21l-8-4.5v-9L12 3z" }],
            ["path", { d: "M12 12l8-4.5M12 12v9M12 12L4 7.5" }]
        ]
    };

    const CATEGORY_MAP = {
        "aluminum": "ALUMINUM",
        "welding": "WELDING",
        "blockwork & masonry": "BLOCKWORK",
        "iron bending": "IRON_BENDING",
        "woodwork & roofing": "ROOFING_WOOD",
        "excavation & concrete": "EXCAVATION_CONCRETE",
        "plastering & rendering": "PLASTERING",
        "painting": "PAINTING",
        "cabinetry & joinery": "CABINETRY_JOINERY",
        "glass & cubicles": "GLASS_CUBICLES",
        "electrical": "ELECTRICAL",
        "plumbing": "PLUMBING",
        "borehole & water": "BOREHOLE_WATER",
        "solar & power": "SOLAR",
        "tiling": "TILING",
        "p.o.p. & ceilings": "POP",
        "interlocking & paving": "INTERLOCK",
        "landscaping & garden": "LANDSCAPING",
        "hvac & ac": "HVAC_AC",
        "cctv & security": "SECURITY_CCTV",
        "smart & access": "SMART_ACCESS",
        "scaffolding & hire": "SCAFFOLD_RENTAL",
        "architecture": "ARCHITECTURE",
        "site engineering": "SITE_ENGINEERING",
        "survey & geotech": "SURVEY_GEOTECH",
        "general building materials": "GENERAL_MATERIALS",
        "tools & hardware": "TOOLS_HARDWARE",
        "safety & ppe": "SAFETY_PPE"
    };

    function create(name, size, extraClass) {
        const px = Number(size) || 20;
        const key = ICONS[name] ? name : "box";
        const svg = svgEl("svg", {
            width: px,
            height: px,
            viewBox: "0 0 24 24",
            fill: "none",
            stroke: "currentColor",
            "stroke-width": "1.9",
            "stroke-linecap": "round",
            "stroke-linejoin": "round",
            "aria-hidden": "true",
            class: "svg-icon" + (extraClass ? " " + extraClass : "")
        });
        return appendShapes(svg, ICONS[key]);
    }

    function iconKeyForVertical(verticalKey) {
        const upper = String(verticalKey || "").trim().toUpperCase();
        if (ICONS[upper]) return upper;
        const mapped = CATEGORY_MAP[String(verticalKey || "").trim().toLowerCase()];
        return mapped || "SITE_ENGINEERING";
    }

    function iconKeyForCategory(categoryName) {
        const clean = String(categoryName || "").trim().toLowerCase();
        if (CATEGORY_MAP[clean]) return CATEGORY_MAP[clean];
        if (clean.includes("paint")) return "PAINTING";
        if (clean.includes("electr")) return "ELECTRICAL";
        if (clean.includes("plumb") || clean.includes("pipe")) return "PLUMBING";
        if (clean.includes("solar") || clean.includes("invert")) return "SOLAR";
        if (clean.includes("tile") || clean.includes("ceram")) return "TILING";
        if (clean.includes("roof") || clean.includes("wood") || clean.includes("timber")) return "ROOFING_WOOD";
        if (clean.includes("cement") || clean.includes("block") || clean.includes("brick")) return "BLOCKWORK";
        if (clean.includes("iron") || clean.includes("steel") || clean.includes("rod")) return "IRON_BENDING";
        if (clean.includes("glass")) return "GLASS_CUBICLES";
        if (clean.includes("alumin")) return "ALUMINUM";
        if (clean.includes("weld")) return "WELDING";
        if (clean.includes("tool") || clean.includes("hardware")) return "TOOLS_HARDWARE";
        if (clean.includes("safe") || clean.includes("ppe")) return "SAFETY_PPE";
        return "GENERAL_MATERIALS";
    }

    // 48x48 multi-tone SVG illustrations for hero portal cards & empty states
    function illustration(kind, size) {
        const px = Number(size) || 44;
        const svg = svgEl("svg", {
            width: px,
            height: px,
            viewBox: "0 0 48 48",
            fill: "none",
            "aria-hidden": "true",
            class: "svg-illus"
        });

        if (kind === "service_hero") {
            return appendShapes(svg, [
                ["circle", { cx: "24", cy: "24", r: "21", fill: "#d9efe5" }],
                ["path", { d: "M12 28a12 12 0 0124 0", fill: "#c9972c" }],
                ["path", { d: "M24 14v11", stroke: "#fdf4df", "stroke-width": "2.6", "stroke-linecap": "round" }],
                ["path", { d: "M18.5 18.5v7M29.5 18.5v7", stroke: "#fdf4df", "stroke-width": "2", "stroke-linecap": "round", opacity: "0.75" }],
                ["rect", { x: "9.5", y: "27.5", width: "29", height: "4.5", rx: "2.25", fill: "#0b3b2c" }],
                ["path", { d: "M16 36.5h16", stroke: "#0f513c", "stroke-width": "2.6", "stroke-linecap": "round" }],
                ["circle", { cx: "16", cy: "36.5", r: "2", fill: "#c9972c" }],
                ["circle", { cx: "32", cy: "36.5", r: "2", fill: "#c9972c" }]
            ]);
        }

        if (kind === "materials_hero") {
            return appendShapes(svg, [
                ["circle", { cx: "24", cy: "24", r: "21", fill: "#fbf0d3" }],
                ["rect", { x: "11", y: "21", width: "26", height: "16", rx: "2", fill: "#ffffff", stroke: "#8b6208", "stroke-width": "2" }],
                ["path", { d: "M9 20l2.8-7.5h24.4L39 20", fill: "#0f513c" }],
                ["path", { d: "M9 20c0 2.5 2 4.2 4.5 4.2S18 22.5 18 20c0 2.5 2.7 4.2 6 4.2s6-1.7 6-4.2c0 2.5 2 4.2 4.5 4.2S39 22.5 39 20", fill: "#c9972c" }],
                ["rect", { x: "15.5", y: "28", width: "7", height: "9", rx: "1", fill: "#0f513c" }],
                ["rect", { x: "26", y: "28", width: "7.5", height: "5.5", rx: "1", fill: "#d9efe5", stroke: "#0f513c", "stroke-width": "1.6" }],
                ["path", { d: "M12 13h24", stroke: "#f3d997", "stroke-width": "1.5", "stroke-linecap": "round" }]
            ]);
        }

        if (kind === "account_hero" || kind === "account_active_hero") {
            const bg = kind === "account_active_hero" ? "#d9efe5" : "#dceafb";
            const accent = kind === "account_active_hero" ? "#0f513c" : "#1f4f82";
            const badge = kind === "account_active_hero" ? "#18a566" : "#c9972c";
            return appendShapes(svg, [
                ["circle", { cx: "24", cy: "24", r: "21", fill: bg }],
                ["circle", { cx: "24", cy: "18.5", r: "6.5", fill: accent }],
                ["path", { d: "M12.5 36.5c1.2-6 5.8-9.2 11.5-9.2s10.3 3.2 11.5 9.2", fill: accent }],
                ["circle", { cx: "34.5", cy: "32.5", r: "6.5", fill: badge, stroke: "#ffffff", "stroke-width": "2" }],
                ["path", kind === "account_active_hero"
                    ? { d: "M31.6 32.6l2 2 3.8-3.8", stroke: "#ffffff", "stroke-width": "2", "stroke-linecap": "round", "stroke-linejoin": "round" }
                    : { d: "M34.5 29.8v5.4M31.8 32.5h5.4", stroke: "#ffffff", "stroke-width": "2", "stroke-linecap": "round" }]
            ]);
        }

        if (kind === "empty_search") {
            return appendShapes(svg, [
                ["circle", { cx: "24", cy: "24", r: "20", fill: "#edf4f0" }],
                ["circle", { cx: "21.5", cy: "21.5", r: "8.5", fill: "#ffffff", stroke: "#0f513c", "stroke-width": "2.4" }],
                ["path", { d: "M27.8 27.8l6.2 6.2", stroke: "#c9972c", "stroke-width": "3.4", "stroke-linecap": "round" }],
                ["path", { d: "M18.5 21.5h6", stroke: "#8aa097", "stroke-width": "2", "stroke-linecap": "round" }]
            ]);
        }

        if (kind === "empty_shop") {
            return appendShapes(svg, [
                ["circle", { cx: "24", cy: "24", r: "20", fill: "#fbf0d3" }],
                ["rect", { x: "13", y: "18", width: "22", height: "16", rx: "2.2", fill: "#ffffff", stroke: "#8b6208", "stroke-width": "2" }],
                ["path", { d: "M13 23.5h22", stroke: "#c9972c", "stroke-width": "2" }],
                ["path", { d: "M19 18l2-4.5h6l2 4.5", stroke: "#0f513c", "stroke-width": "2", "stroke-linejoin": "round" }],
                ["path", { d: "M19 28.5h10", stroke: "#9fb0a9", "stroke-width": "2", "stroke-linecap": "round" }]
            ]);
        }

        // Fallback: empty_pin
        return appendShapes(svg, [
            ["circle", { cx: "24", cy: "24", r: "20", fill: "#e7f0fb" }],
            ["path", { d: "M24 37s10-8.2 10-15.2a10 10 0 10-20 0C14 28.8 24 37 24 37z", fill: "#1f4f82" }],
            ["circle", { cx: "24", cy: "21.5", r: "4", fill: "#ffffff" }]
        ]);
    }

    function buttonWithIcon(className, iconName, label, iconSize) {
        const btn = document.createElement("button");
        btn.type = "button";
        btn.className = className + " btn-with-icon";
        btn.appendChild(create(iconName, iconSize || 16));
        const span = document.createElement("span");
        span.textContent = label;
        btn.appendChild(span);
        return btn;
    }

    function linkWithIcon(className, iconName, label, href, iconSize) {
        const link = document.createElement("a");
        link.className = className + " btn-with-icon";
        link.href = href;
        link.appendChild(create(iconName, iconSize || 16));
        const span = document.createElement("span");
        span.textContent = label;
        link.appendChild(span);
        return link;
    }

    window.QR_ICONS = {
        create,
        illustration,
        iconKeyForVertical,
        iconKeyForCategory,
        buttonWithIcon,
        linkWithIcon
    };
})();
