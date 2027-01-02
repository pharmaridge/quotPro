// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
/* SiteSabi Web Seller Price List & Discount Quote Studio.
 * Zero innerHTML / outerHTML / document.write / eval sinks — strict createElement / textContent.
 * Persists drafts per authenticated seller in localStorage, computes live per-item & order-level
 * discounts/reductions, delivery & loading fees, optional 7.5% VAT, savings %, WhatsApp share,
 * clipboard copy, JSON backup download, and clean A4 @media print PDF invoice output.
 */
(function () {
    "use strict";

    const DEFAULT_VAT_PERCENT = 7.5;
    const STORAGE_PREFIX = "sitesabi_price_lists_";

    function el(tag, cls, text) {
        const node = document.createElement(tag);
        if (cls) node.className = cls;
        if (text !== undefined && text !== null) node.textContent = String(text);
        return node;
    }

    function clearNode(node) {
        while (node && node.firstChild) node.removeChild(node.firstChild);
    }

    function fmtNaira(val) {
        const n = Number(val) || 0;
        return "₦" + n.toLocaleString("en-NG", { maximumFractionDigits: 2, minimumFractionDigits: 0 });
    }

    function uid() {
        return "pl_" + Date.now().toString(36) + "_" + Math.random().toString(36).slice(2, 8);
    }

    function storageKey(userId) {
        return STORAGE_PREFIX + String(userId || "anon");
    }

    function loadLists(userId) {
        try {
            const raw = window.localStorage.getItem(storageKey(userId));
            const parsed = raw ? JSON.parse(raw) : [];
            return Array.isArray(parsed) ? parsed : [];
        } catch (_e) {
            return [];
        }
    }

    function saveLists(userId, lists) {
        try {
            window.localStorage.setItem(storageKey(userId), JSON.stringify(Array.isArray(lists) ? lists : []));
            return true;
        } catch (_e) {
            return false;
        }
    }

    function showToast(msg, isError) {
        const existing = document.querySelector(".growth-toast");
        if (existing) existing.remove();
        const toast = el("div", "growth-toast" + (isError ? " is-error" : " is-success"), String(msg || ""));
        toast.setAttribute("role", isError ? "alert" : "status");
        toast.setAttribute("aria-live", "polite");
        document.body.appendChild(toast);
        window.requestAnimationFrame(() => toast.classList.add("is-visible"));
        window.setTimeout(() => {
            toast.classList.remove("is-visible");
            window.setTimeout(() => toast.remove(), 260);
        }, 3600);
    }

    function computeDiscount(base, mode, value) {
        const safeBase = Math.max(0, Number(base) || 0);
        const safeVal = Math.max(0, Number(value) || 0);
        if (safeBase <= 0 || safeVal <= 0) return 0;
        const m = String(mode || "NONE").toUpperCase();
        const raw = m === "PERCENT"
            ? safeBase * (Math.min(100, safeVal) / 100)
            : (m === "AMOUNT" ? safeVal : 0);
        return Math.min(safeBase, raw);
    }

    function computeTotals(draft) {
        const items = Array.isArray(draft.items) ? draft.items : [];
        const lines = items.map((item) => {
            const qty = Math.max(0, Number(item.quantity) || 0);
            const rate = Math.max(0, Number(item.unitPrice) || 0);
            const gross = qty * rate;
            const discountNgn = computeDiscount(gross, item.discountMode, item.discountValue);
            return { item, gross, discountNgn, net: Math.max(0, gross - discountNgn) };
        });

        const grossSubtotal = lines.reduce((a, l) => a + l.gross, 0);
        const lineDiscountTotal = lines.reduce((a, l) => a + l.discountNgn, 0);
        const afterLines = Math.max(0, grossSubtotal - lineDiscountTotal);
        const orderDiscountTotal = computeDiscount(afterLines, draft.orderDiscountMode, draft.orderDiscountValue);
        const netItems = Math.max(0, afterLines - orderDiscountTotal);
        const totalSavingsNgn = lineDiscountTotal + orderDiscountTotal;
        const totalSavingsPercent = grossSubtotal > 0 ? (totalSavingsNgn / grossSubtotal) * 100 : 0;

        const deliveryFee = Math.max(0, Number(draft.deliveryFee) || 0);
        const loadingFee = Math.max(0, Number(draft.loadingFee) || 0);
        const extraFees = deliveryFee + loadingFee;
        const vatRate = draft.vatEnabled ? Math.max(0, Math.min(50, Number(draft.vatRatePercent) || DEFAULT_VAT_PERCENT)) : 0;
        const vatAmount = draft.vatEnabled ? netItems * (vatRate / 100) : 0;
        const grandTotal = netItems + extraFees + vatAmount;

        return {
            lines,
            grossSubtotal,
            lineDiscountTotal,
            afterLines,
            orderDiscountTotal,
            netItems,
            totalSavingsNgn,
            totalSavingsPercent,
            deliveryFee,
            loadingFee,
            extraFees,
            vatRate,
            vatAmount,
            grandTotal
        };
    }

    function nextRefNumber(count) {
        const yr = new Date().getFullYear();
        return "SPL-" + yr + "-" + String((count || 0) + 1).padStart(4, "0");
    }

    function emptyDraft() {
        return {
            id: "",
            refNumber: "",
            title: "Shop Price List & Estimate",
            customerName: "",
            customerPhone: "",
            customerAddress: "",
            items: [],
            orderDiscountMode: "NONE",
            orderDiscountValue: 0,
            deliveryFee: 0,
            loadingFee: 0,
            vatEnabled: false,
            vatRatePercent: DEFAULT_VAT_PERCENT,
            validityDays: 7,
            paymentTerms: "Cash / Bank Transfer before dispatch",
            deliveryTerms: "Pickup at shop or arrange site delivery",
            notes: "Prices reflect current stock availability and may vary after the validity window.",
            updatedAt: new Date().toISOString()
        };
    }

    function formatWaDigits(raw) {
        let d = String(raw || "").replace(/\D+/g, "");
        if (!d) return "";
        if (d.startsWith("0") && d.length >= 10) d = "234" + d.slice(1);
        return d;
    }

    function buildShareText(draft, user) {
        const c = computeTotals(draft);
        const shopName = (user && (user.business_name || user.full_name)) || "SiteSabi Shop";
        const shopPhone = (user && (user.whatsapp_number || user.phone)) || "";
        const loc = user
            ? [user.shop_number ? "Shop " + user.shop_number : "", user.market_or_plaza || "", user.lga || "", user.state || ""].filter(Boolean).join(", ")
            : "";

        const lines = [];
        lines.push("*PRICE LIST / QUOTATION — " + shopName + "*");
        if (draft.refNumber) lines.push("Ref: " + draft.refNumber);
        if (draft.title) lines.push("Title: " + draft.title);
        if (loc) lines.push("Location: " + loc);
        if (shopPhone) lines.push("Contact: " + shopPhone);
        if (draft.customerName) {
            lines.push("Prepared for: " + draft.customerName + (draft.customerPhone ? " (" + draft.customerPhone + ")" : ""));
        }
        if (draft.customerAddress) lines.push("Delivery: " + draft.customerAddress);
        lines.push("------------------------");
        c.lines.forEach((l, idx) => {
            lines.push((idx + 1) + ". " + l.item.name + (l.item.specification ? " (" + l.item.specification + ")" : ""));
            let row = "   " + l.item.quantity + " " + (l.item.unit || "piece") + " × " + fmtNaira(l.item.unitPrice) + " = " + fmtNaira(l.gross);
            if (l.discountNgn > 0) row += " [Less " + fmtNaira(l.discountNgn) + " → " + fmtNaira(l.net) + "]";
            lines.push(row);
        });
        lines.push("------------------------");
        lines.push("Subtotal (Before Discount): " + fmtNaira(c.grossSubtotal));
        if (c.lineDiscountTotal > 0) lines.push("Item Discounts: -" + fmtNaira(c.lineDiscountTotal));
        if (c.orderDiscountTotal > 0) {
            const lbl = draft.orderDiscountMode === "PERCENT"
                ? "Order Reduction (" + draft.orderDiscountValue + "%)"
                : "Order Reduction";
            lines.push(lbl + ": -" + fmtNaira(c.orderDiscountTotal));
        }
        if (c.totalSavingsNgn > 0) {
            lines.push("*TOTAL SAVINGS: " + fmtNaira(c.totalSavingsNgn) + " (" + c.totalSavingsPercent.toFixed(1) + "%)*");
        }
        if (c.deliveryFee > 0) lines.push("Delivery Fee: " + fmtNaira(c.deliveryFee));
        if (c.loadingFee > 0) lines.push("Loading / Offloading: " + fmtNaira(c.loadingFee));
        if (draft.vatEnabled && c.vatAmount > 0) lines.push("VAT (" + c.vatRate + "%): " + fmtNaira(c.vatAmount));
        lines.push("*GRAND TOTAL: " + fmtNaira(c.grandTotal) + "*");
        lines.push("------------------------");
        lines.push("Valid for: " + (Number(draft.validityDays) || 7) + " day(s)");
        if (draft.paymentTerms) lines.push("Payment: " + draft.paymentTerms);
        if (draft.deliveryTerms) lines.push("Delivery: " + draft.deliveryTerms);
        if (draft.notes) lines.push("Note: " + draft.notes);
        lines.push("Generated with SiteSabi");
        return lines.join("\n");
    }

    function openPrintView(draft, user) {
        const existing = document.getElementById("sitesabiPrintSheet");
        if (existing) existing.remove();
        const c = computeTotals(draft);
        const shopName = (user && (user.business_name || user.full_name)) || "SiteSabi Shop";
        const shopPhone = (user && (user.whatsapp_number || user.phone)) || "";
        const shopLoc = user
            ? [user.shop_number ? "Shop " + user.shop_number : "", user.market_or_plaza || "", user.lga || "", user.state || ""].filter(Boolean).join(", ")
            : "";

        const sheet = el("section", "pl-print-sheet");
        sheet.id = "sitesabiPrintSheet";

        const head = el("div", "pl-print-head");
        const left = el("div");
        left.appendChild(el("h1", "", shopName));
        if (shopLoc) left.appendChild(el("p", "", shopLoc));
        if (shopPhone) left.appendChild(el("p", "", "Tel / WhatsApp: " + shopPhone));
        const right = el("div", "pl-print-meta");
        right.appendChild(el("strong", "", "PRICE LIST & ESTIMATE"));
        right.appendChild(el("span", "", "Ref: " + (draft.refNumber || "DRAFT")));
        right.appendChild(el("span", "", "Date: " + new Date().toLocaleDateString("en-NG")));
        head.appendChild(left);
        head.appendChild(right);
        sheet.appendChild(head);

        const cust = el("div", "pl-print-cust");
        cust.appendChild(el("strong", "", draft.title || "Shop Price List"));
        cust.appendChild(el("p", "", "Customer: " + (draft.customerName || "Walk-in / General Customer") + (draft.customerPhone ? " • " + draft.customerPhone : "")));
        if (draft.customerAddress) cust.appendChild(el("p", "", "Delivery: " + draft.customerAddress));
        sheet.appendChild(cust);

        const table = el("table", "pl-print-table");
        const thead = el("thead");
        const hr = el("tr");
        ["#", "Item / Specification", "Qty", "Rate", "Discount", "Net Total"].forEach((h, i) => {
            const th = el("th", i >= 2 ? "num" : "", h);
            hr.appendChild(th);
        });
        thead.appendChild(hr);
        table.appendChild(thead);

        const tbody = el("tbody");
        c.lines.forEach((l, idx) => {
            const tr = el("tr");
            tr.appendChild(el("td", "", String(idx + 1)));
            const desc = el("td");
            desc.appendChild(el("strong", "", l.item.name || "Item"));
            if (l.item.specification) desc.appendChild(el("div", "pl-print-spec", l.item.specification));
            tr.appendChild(desc);
            tr.appendChild(el("td", "num", l.item.quantity + " " + (l.item.unit || "pc")));
            tr.appendChild(el("td", "num", fmtNaira(l.item.unitPrice)));
            tr.appendChild(el("td", "num", l.discountNgn > 0 ? "-" + fmtNaira(l.discountNgn) : "—"));
            tr.appendChild(el("td", "num strong", fmtNaira(l.net)));
            tbody.appendChild(tr);
        });
        table.appendChild(tbody);
        sheet.appendChild(table);

        const totals = el("div", "pl-print-totals");
        const addRow = (k, v, cls) => {
            const r = el("div", "pl-print-total-row" + (cls ? " " + cls : ""));
            r.appendChild(el("span", "", k));
            r.appendChild(el("strong", "", v));
            totals.appendChild(r);
        };
        addRow("Subtotal (Before Discount)", fmtNaira(c.grossSubtotal));
        if (c.lineDiscountTotal > 0) addRow("Item Discounts", "-" + fmtNaira(c.lineDiscountTotal), "save");
        if (c.orderDiscountTotal > 0) addRow("Order Reduction", "-" + fmtNaira(c.orderDiscountTotal), "save");
        if (c.totalSavingsNgn > 0) addRow("Total Savings (" + c.totalSavingsPercent.toFixed(1) + "%)", fmtNaira(c.totalSavingsNgn), "savings-pill");
        if (c.deliveryFee > 0) addRow("Delivery Fee", fmtNaira(c.deliveryFee));
        if (c.loadingFee > 0) addRow("Loading / Offloading", fmtNaira(c.loadingFee));
        if (draft.vatEnabled && c.vatAmount > 0) addRow("VAT (" + c.vatRate + "%)", fmtNaira(c.vatAmount));
        addRow("GRAND TOTAL", fmtNaira(c.grandTotal), "grand");
        sheet.appendChild(totals);

        const terms = el("div", "pl-print-terms");
        terms.appendChild(el("p", "", "Valid for " + (Number(draft.validityDays) || 7) + " day(s) • Payment: " + (draft.paymentTerms || "—") + " • Delivery: " + (draft.deliveryTerms || "—")));
        if (draft.notes) terms.appendChild(el("p", "", draft.notes));
        sheet.appendChild(terms);

        document.body.appendChild(sheet);
        window.requestAnimationFrame(() => {
            window.print();
            window.setTimeout(() => sheet.remove(), 400);
        });
    }

    let currentDraft = emptyDraft();
    let activeSubTab = "builder"; // builder | saved
    let invFilter = "";

    function renderSellerPriceListsTab(container, ctx, session, inventory) {
        const user = session && session.user ? session.user : {};
        const saved = loadLists(user.id);
        const wrap = el("section", "pl-studio");

        const topHead = el("div", "pl-studio-head");
        const titleWrap = el("div");
        titleWrap.appendChild(el("span", "about-kicker", "SELLER QUOTING DESK"));
        titleWrap.appendChild(el("h3", "", "Price List & Discount Studio"));
        titleWrap.appendChild(el("p", "card-subtitle", "Build itemized Naira price lists with per-item or order-level reductions, save drafts offline in this browser, print A4 PDF, or send straight via WhatsApp."));
        topHead.appendChild(titleWrap);
        const newBtn = el("button", "btn btn-sm btn-outline", "+ New Blank List");
        newBtn.type = "button";
        newBtn.addEventListener("click", () => {
            currentDraft = emptyDraft();
            activeSubTab = "builder";
            ctx.render();
        });
        topHead.appendChild(newBtn);
        wrap.appendChild(topHead);

        const subTabs = el("div", "action-row pl-subtabs");
        [
            ["builder", "Builder (" + currentDraft.items.length + " items)"],
            ["saved", "Saved Lists (" + saved.length + ")"]
        ].forEach(([key, label]) => {
            const b = el("button", "btn btn-sm " + (activeSubTab === key ? "btn-primary" : "btn-outline"), label);
            b.type = "button";
            b.addEventListener("click", () => {
                activeSubTab = key;
                ctx.render();
            });
            subTabs.appendChild(b);
        });
        wrap.appendChild(subTabs);

        if (activeSubTab === "saved") {
            if (saved.length === 0) {
                wrap.appendChild(el("div", "empty-state-box", "No saved price lists yet. Switch to Builder, pick items from your shop inventory, add discounts, and save."));
                container.appendChild(wrap);
                return;
            }
            const grid = el("div", "pl-saved-grid");
            saved.forEach((entry) => {
                const c = computeTotals(entry);
                const card = el("article", "pl-saved-card");
                const top = el("div", "pl-saved-top");
                top.appendChild(el("strong", "", entry.title || "Shop Price List"));
                top.appendChild(el("span", "pl-saved-total", fmtNaira(c.grandTotal)));
                card.appendChild(top);
                card.appendChild(el("div", "card-subtitle", (entry.refNumber || "DRAFT") + " • " + (entry.items || []).length + " item(s) • " + (entry.customerName || "General Customer")));
                if (c.totalSavingsNgn > 0) {
                    card.appendChild(el("span", "pl-savings-chip", "Saved " + fmtNaira(c.totalSavingsNgn) + " (" + c.totalSavingsPercent.toFixed(1) + "%)"));
                }
                const acts = el("div", "action-row");
                const editBtn = el("button", "btn btn-sm btn-primary", "Edit / Open");
                editBtn.type = "button";
                editBtn.addEventListener("click", () => {
                    currentDraft = JSON.parse(JSON.stringify(entry));
                    activeSubTab = "builder";
                    ctx.render();
                });
                const dupBtn = el("button", "btn btn-sm btn-outline", "Duplicate");
                dupBtn.type = "button";
                dupBtn.addEventListener("click", () => {
                    const copy = JSON.parse(JSON.stringify(entry));
                    copy.id = "";
                    copy.refNumber = "";
                    copy.title = (copy.title || "Price List") + " (Copy)";
                    currentDraft = copy;
                    activeSubTab = "builder";
                    showToast("Duplicated into a new draft.");
                    ctx.render();
                });
                const waBtn = el("a", "btn btn-sm btn-whatsapp", "WhatsApp");
                const waDigits = formatWaDigits(entry.customerPhone);
                waBtn.href = "https://wa.me/" + (waDigits ? waDigits : "") + "?text=" + encodeURIComponent(buildShareText(entry, user));
                waBtn.target = "_blank";
                waBtn.rel = "noopener noreferrer";
                const delBtn = el("button", "btn btn-sm btn-danger", "Delete");
                delBtn.type = "button";
                delBtn.addEventListener("click", () => {
                    const next = loadLists(user.id).filter((x) => x.id !== entry.id);
                    saveLists(user.id, next);
                    showToast("Price list removed.");
                    ctx.render();
                });
                acts.appendChild(editBtn);
                acts.appendChild(dupBtn);
                acts.appendChild(waBtn);
                acts.appendChild(delBtn);
                card.appendChild(acts);
                grid.appendChild(card);
            });
            wrap.appendChild(grid);
            container.appendChild(wrap);
            return;
        }

        // BUILDER LAYOUT (Two-column desktop: Form left, Live Ledger Receipt right)
        const layout = el("div", "pl-builder-layout");
        const mainCol = el("div", "pl-builder-main");
        const sideCol = el("aside", "pl-ledger-sticky");

        function updateLedger() {
            clearNode(sideCol);
            const c = computeTotals(currentDraft);
            const box = el("div", "pl-ledger-card");
            box.appendChild(el("span", "pl-ledger-kicker", "LIVE LEDGER SUMMARY"));
            box.appendChild(el("h4", "", currentDraft.title || "Shop Price List"));
            const addRow = (lbl, val, cls) => {
                const r = el("div", "pl-ledger-row" + (cls ? " " + cls : ""));
                r.appendChild(el("span", "", lbl));
                r.appendChild(el("strong", "", val));
                box.appendChild(r);
            };
            addRow("Gross Subtotal", fmtNaira(c.grossSubtotal));
            if (c.lineDiscountTotal > 0) addRow("Item Discounts", "-" + fmtNaira(c.lineDiscountTotal), "is-save");
            if (c.orderDiscountTotal > 0) {
                const lbl = currentDraft.orderDiscountMode === "PERCENT"
                    ? "Order Reduction (" + currentDraft.orderDiscountValue + "%)"
                    : "Order Reduction";
                addRow(lbl, "-" + fmtNaira(c.orderDiscountTotal), "is-save");
            }
            if (c.totalSavingsNgn > 0) {
                addRow("Total Savings (" + c.totalSavingsPercent.toFixed(1) + "%)", fmtNaira(c.totalSavingsNgn), "is-savings-band");
            }
            if (c.deliveryFee > 0) addRow("Delivery Fee", fmtNaira(c.deliveryFee));
            if (c.loadingFee > 0) addRow("Loading Fee", fmtNaira(c.loadingFee));
            if (currentDraft.vatEnabled && c.vatAmount > 0) addRow("VAT (" + c.vatRate + "%)", fmtNaira(c.vatAmount));
            const grand = el("div", "pl-ledger-grand");
            grand.appendChild(el("span", "", "NET GRAND TOTAL"));
            grand.appendChild(el("strong", "", fmtNaira(c.grandTotal)));
            box.appendChild(grand);

            const acts = el("div", "pl-ledger-actions");
            const saveBtn = el("button", "btn btn-primary", "Save Price List");
            saveBtn.type = "button";
            saveBtn.addEventListener("click", () => {
                const cleanItems = (currentDraft.items || []).filter((i) => String(i.name || "").trim());
                if (cleanItems.length === 0) {
                    showToast("Add at least one item before saving.", true);
                    return;
                }
                const existing = loadLists(user.id);
                if (!currentDraft.id) {
                    currentDraft.id = uid();
                    currentDraft.refNumber = nextRefNumber(existing.length);
                }
                currentDraft.items = cleanItems;
                currentDraft.updatedAt = new Date().toISOString();
                const merged = [currentDraft, ...existing.filter((x) => x.id !== currentDraft.id)];
                saveLists(user.id, merged);
                showToast("Saved " + currentDraft.refNumber + " locally to your shop.");
                ctx.render();
            });
            const pdfBtn = el("button", "btn btn-outline", "Print / Save PDF");
            pdfBtn.type = "button";
            pdfBtn.addEventListener("click", () => {
                if (!currentDraft.items.length) {
                    showToast("Add at least one item first.", true);
                    return;
                }
                openPrintView(currentDraft, user);
            });
            const waBtn = el("a", "btn btn-whatsapp", "Send via WhatsApp");
            const waDigits = formatWaDigits(currentDraft.customerPhone);
            waBtn.href = "https://wa.me/" + (waDigits ? waDigits : "") + "?text=" + encodeURIComponent(buildShareText(currentDraft, user));
            waBtn.target = "_blank";
            waBtn.rel = "noopener noreferrer";
            const copyBtn = el("button", "btn btn-outline", "Copy Quote Text");
            copyBtn.type = "button";
            copyBtn.addEventListener("click", async () => {
                const txt = buildShareText(currentDraft, user);
                try {
                    await navigator.clipboard.writeText(txt);
                    showToast("Price list copied to clipboard.");
                } catch (_e) {
                    showToast("Copy blocked — use Print/PDF or WhatsApp.", true);
                }
            });
            const jsonBtn = el("button", "btn btn-ghost", "Download JSON Backup");
            jsonBtn.type = "button";
            jsonBtn.addEventListener("click", () => {
                const blob = new Blob([JSON.stringify(loadLists(user.id), null, 2)], { type: "application/json" });
                const url = URL.createObjectURL(blob);
                const a = document.createElement("a");
                a.href = url;
                a.download = "sitesabi-price-lists.json";
                a.click();
                window.setTimeout(() => URL.revokeObjectURL(url), 1000);
            });
            acts.appendChild(saveBtn);
            acts.appendChild(pdfBtn);
            acts.appendChild(waBtn);
            acts.appendChild(copyBtn);
            acts.appendChild(jsonBtn);
            box.appendChild(acts);
            sideCol.appendChild(box);
        }

        // Step 1: Header & Customer
        const sec1 = el("section", "pl-step-card");
        sec1.appendChild(el("h4", "pl-step-title", "1. Customer & Price List Details"));
        const titleIn = el("input", "input");
        titleIn.type = "text";
        titleIn.placeholder = "e.g. Cement & Steel Supply — Plot 14";
        titleIn.value = currentDraft.title;
        titleIn.addEventListener("input", () => { currentDraft.title = titleIn.value; updateLedger(); });
        sec1.appendChild(labelField("Price List Title", titleIn));

        const r1 = el("div", "pl-form-grid");
        const cName = el("input", "input");
        cName.type = "text";
        cName.placeholder = "Customer / Contractor name";
        cName.value = currentDraft.customerName;
        cName.addEventListener("input", () => { currentDraft.customerName = cName.value; updateLedger(); });
        const cPhone = el("input", "input");
        cPhone.type = "tel";
        cPhone.placeholder = "080... (for WhatsApp)";
        cPhone.value = currentDraft.customerPhone;
        cPhone.addEventListener("input", () => { currentDraft.customerPhone = cPhone.value; updateLedger(); });
        r1.appendChild(labelField("Customer Name", cName));
        r1.appendChild(labelField("Customer WhatsApp / Phone", cPhone));
        sec1.appendChild(r1);

        const cAddr = el("input", "input");
        cAddr.type = "text";
        cAddr.placeholder = "Delivery address or site location (optional)";
        cAddr.value = currentDraft.customerAddress;
        cAddr.addEventListener("input", () => { currentDraft.customerAddress = cAddr.value; });
        sec1.appendChild(labelField("Delivery Address", cAddr));
        mainCol.appendChild(sec1);

        // Step 2: Inventory Quick-Pick + Custom Item
        const sec2 = el("section", "pl-step-card");
        sec2.appendChild(el("h4", "pl-step-title", "2. Pick Shop Items or Add Custom Line"));
        const invSearch = el("input", "input");
        invSearch.type = "search";
        invSearch.placeholder = "Filter your shop inventory…";
        invSearch.value = invFilter;
        const chipsBox = el("div", "pl-inv-chips");
        function paintInvChips() {
            clearNode(chipsBox);
            const q = invFilter.trim().toLowerCase();
            const list = (Array.isArray(inventory) ? inventory : []).filter((p) => {
                if (!q) return true;
                return String(p.name || "").toLowerCase().includes(q) || String(p.category || "").toLowerCase().includes(q);
            }).slice(0, 18);
            if (list.length === 0) {
                chipsBox.appendChild(el("span", "card-subtitle", "No matching shop items — add a custom item below."));
                return;
            }
            list.forEach((p) => {
                const chip = el("button", "pl-inv-chip", "+ " + p.name + " • " + fmtNaira(p.price_ngn));
                chip.type = "button";
                chip.addEventListener("click", () => {
                    currentDraft.items.push({
                        id: uid(),
                        name: p.name || "",
                        specification: p.brand_or_spec || "",
                        unit: p.unit_label || "piece",
                        quantity: 1,
                        unitPrice: Number(p.price_ngn) || 0,
                        discountMode: "NONE",
                        discountValue: 0
                    });
                    paintItems();
                    updateLedger();
                });
                chipsBox.appendChild(chip);
            });
        }
        invSearch.addEventListener("input", () => { invFilter = invSearch.value; paintInvChips(); });
        sec2.appendChild(invSearch);
        sec2.appendChild(chipsBox);
        paintInvChips();

        const addCustomBtn = el("button", "btn btn-sm btn-outline", "+ Add Custom Item Line");
        addCustomBtn.type = "button";
        addCustomBtn.addEventListener("click", () => {
            currentDraft.items.push({
                id: uid(),
                name: "",
                specification: "",
                unit: "piece",
                quantity: 1,
                unitPrice: 0,
                discountMode: "NONE",
                discountValue: 0
            });
            paintItems();
            updateLedger();
        });
        sec2.appendChild(addCustomBtn);

        const itemsBox = el("div", "pl-items-list");
        function paintItems() {
            clearNode(itemsBox);
            if (currentDraft.items.length === 0) {
                itemsBox.appendChild(el("div", "empty-state-box", "Click any shop item chip above or '+ Add Custom Item Line' to begin."));
                return;
            }
            currentDraft.items.forEach((item) => {
                const row = el("div", "pl-item-row");
                const top = el("div", "pl-item-top");
                const nameIn = el("input", "input");
                nameIn.type = "text";
                nameIn.placeholder = "Item name (e.g. Dangote Cement 50kg)";
                nameIn.value = item.name;
                nameIn.addEventListener("input", () => { item.name = nameIn.value; updateLedger(); });
                const rmBtn = el("button", "btn btn-sm btn-danger", "Remove");
                rmBtn.type = "button";
                rmBtn.addEventListener("click", () => {
                    currentDraft.items = currentDraft.items.filter((x) => x.id !== item.id);
                    paintItems();
                    updateLedger();
                });
                top.appendChild(nameIn);
                top.appendChild(rmBtn);
                row.appendChild(top);

                const grid = el("div", "pl-item-grid");
                const qtyIn = el("input", "input");
                qtyIn.type = "number"; qtyIn.min = "0"; qtyIn.step = "0.5";
                qtyIn.value = String(item.quantity);
                const unitIn = el("input", "input");
                unitIn.type = "text"; unitIn.value = item.unit; unitIn.placeholder = "bag/pc";
                const rateIn = el("input", "input");
                rateIn.type = "number"; rateIn.min = "0"; rateIn.step = "100";
                rateIn.value = String(item.unitPrice);
                const discMode = el("select", "input");
                [["NONE", "No Disc."], ["PERCENT", "% Off"], ["AMOUNT", "₦ Off"]].forEach(([v, l]) => {
                    const opt = el("option", "", l); opt.value = v;
                    if (item.discountMode === v) opt.selected = true;
                    discMode.appendChild(opt);
                });
                const discVal = el("input", "input");
                discVal.type = "number"; discVal.min = "0"; discVal.step = "any";
                discVal.value = item.discountValue ? String(item.discountValue) : "";
                discVal.placeholder = item.discountMode === "PERCENT" ? "%" : "₦";
                discVal.disabled = item.discountMode === "NONE";

                const netOut = el("div", "pl-item-net");
                function refreshRowNet() {
                    const g = Math.max(0, Number(item.quantity) || 0) * Math.max(0, Number(item.unitPrice) || 0);
                    const d = computeDiscount(g, item.discountMode, item.discountValue);
                    netOut.textContent = d > 0
                        ? "Gross " + fmtNaira(g) + "  •  Less " + fmtNaira(d) + "  →  Net " + fmtNaira(g - d)
                        : "Line Total: " + fmtNaira(g);
                }

                qtyIn.addEventListener("input", () => { item.quantity = Number(qtyIn.value) || 0; refreshRowNet(); updateLedger(); });
                unitIn.addEventListener("input", () => { item.unit = unitIn.value; updateLedger(); });
                rateIn.addEventListener("input", () => { item.unitPrice = Number(rateIn.value) || 0; refreshRowNet(); updateLedger(); });
                discMode.addEventListener("change", () => {
                    item.discountMode = discMode.value;
                    discVal.disabled = item.discountMode === "NONE";
                    discVal.placeholder = item.discountMode === "PERCENT" ? "%" : "₦";
                    refreshRowNet(); updateLedger();
                });
                discVal.addEventListener("input", () => { item.discountValue = Number(discVal.value) || 0; refreshRowNet(); updateLedger(); });

                grid.appendChild(labelField("Qty", qtyIn));
                grid.appendChild(labelField("Unit", unitIn));
                grid.appendChild(labelField("Unit Rate (₦)", rateIn));
                grid.appendChild(labelField("Discount", discMode));
                grid.appendChild(labelField("Amount / %", discVal));
                row.appendChild(grid);
                refreshRowNet();
                row.appendChild(netOut);
                itemsBox.appendChild(row);
            });
        }
        paintItems();
        sec2.appendChild(itemsBox);
        mainCol.appendChild(sec2);

        // Step 3: Order Reduction, Delivery/Loading, VAT & Terms
        const sec3 = el("section", "pl-step-card");
        sec3.appendChild(el("h4", "pl-step-title", "3. Order Reduction, Fees, VAT & Terms"));
        const g3 = el("div", "pl-form-grid");
        const ordMode = el("select", "input");
        [["NONE", "No Order Reduction"], ["PERCENT", "Percent Reduction (%)"], ["AMOUNT", "Flat Reduction (₦)"]].forEach(([v, l]) => {
            const opt = el("option", "", l); opt.value = v;
            if (currentDraft.orderDiscountMode === v) opt.selected = true;
            ordMode.appendChild(opt);
        });
        const ordVal = el("input", "input");
        ordVal.type = "number"; ordVal.min = "0"; ordVal.step = "any";
        ordVal.value = currentDraft.orderDiscountValue ? String(currentDraft.orderDiscountValue) : "";
        ordVal.disabled = currentDraft.orderDiscountMode === "NONE";
        ordMode.addEventListener("change", () => {
            currentDraft.orderDiscountMode = ordMode.value;
            ordVal.disabled = ordMode.value === "NONE";
            updateLedger();
        });
        ordVal.addEventListener("input", () => { currentDraft.orderDiscountValue = Number(ordVal.value) || 0; updateLedger(); });
        g3.appendChild(labelField("Order Reduction Type", ordMode));
        g3.appendChild(labelField("Reduction Value", ordVal));

        const delIn = el("input", "input");
        delIn.type = "number"; delIn.min = "0"; delIn.step = "100";
        delIn.value = currentDraft.deliveryFee ? String(currentDraft.deliveryFee) : "";
        delIn.addEventListener("input", () => { currentDraft.deliveryFee = Number(delIn.value) || 0; updateLedger(); });
        const loadIn = el("input", "input");
        loadIn.type = "number"; loadIn.min = "0"; loadIn.step = "100";
        loadIn.value = currentDraft.loadingFee ? String(currentDraft.loadingFee) : "";
        loadIn.addEventListener("input", () => { currentDraft.loadingFee = Number(loadIn.value) || 0; updateLedger(); });
        g3.appendChild(labelField("Delivery / Transport (₦)", delIn));
        g3.appendChild(labelField("Loading / Offloading (₦)", loadIn));
        sec3.appendChild(g3);

        const vatLbl = el("label", "field-label checkbox-label");
        const vatChk = el("input");
        vatChk.type = "checkbox";
        vatChk.checked = Boolean(currentDraft.vatEnabled);
        vatChk.addEventListener("change", () => { currentDraft.vatEnabled = vatChk.checked; updateLedger(); });
        vatLbl.appendChild(vatChk);
        vatLbl.appendChild(el("span", "", "Include 7.5% Nigerian VAT on net items"));
        sec3.appendChild(vatLbl);

        const gTerms = el("div", "pl-form-grid");
        const valIn = el("input", "input");
        valIn.type = "number"; valIn.min = "1"; valIn.max = "365";
        valIn.value = String(currentDraft.validityDays || 7);
        valIn.addEventListener("input", () => { currentDraft.validityDays = Math.max(1, Number(valIn.value) || 7); });
        const payIn = el("input", "input");
        payIn.type = "text"; payIn.value = currentDraft.paymentTerms;
        payIn.addEventListener("input", () => { currentDraft.paymentTerms = payIn.value; });
        gTerms.appendChild(labelField("Valid For (days)", valIn));
        gTerms.appendChild(labelField("Payment Terms", payIn));
        sec3.appendChild(gTerms);

        const delTermsIn = el("input", "input");
        delTermsIn.type = "text"; delTermsIn.value = currentDraft.deliveryTerms;
        delTermsIn.addEventListener("input", () => { currentDraft.deliveryTerms = delTermsIn.value; });
        sec3.appendChild(labelField("Pickup / Delivery Terms", delTermsIn));

        const noteIn = el("textarea", "input");
        noteIn.rows = 2;
        noteIn.value = currentDraft.notes;
        noteIn.addEventListener("input", () => { currentDraft.notes = noteIn.value; });
        sec3.appendChild(labelField("Notes / Disclaimer", noteIn));
        mainCol.appendChild(sec3);

        updateLedger();
        layout.appendChild(mainCol);
        layout.appendChild(sideCol);
        wrap.appendChild(layout);
        container.appendChild(wrap);
    }

    function labelField(labelText, inputNode) {
        const lbl = el("label", "field-label");
        lbl.appendChild(el("span", "", labelText));
        lbl.appendChild(inputNode);
        return lbl;
    }

    window.SITESABI_PRICE_LIST = {
        renderSellerPriceListsTab,
        computeTotals,
        buildShareText
    };
})();
