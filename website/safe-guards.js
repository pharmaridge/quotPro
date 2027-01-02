// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
/**
 * Pure zero-dependency security, input validation, operational error redaction,
 * and WAI-ARIA dialog/focus-trap helpers for the SiteSabi Web PWA.
 *
 * Implements principles from:
 *  - OWASP/CheatSheetSeries (allowlist URLs, bounded plain text, safe DOM APIs)
 *  - OWASP/ASVS (fail-closed validation defaults)
 *  - w3c/aria-practices (alertdialog focus trap, Escape cancel, focus restore)
 *  - primer/design (calm accessible confirmation dialog replacing window.confirm)
 *  - goldbergyoni/nodebestpractices (operational vs. programmer error redaction)
 *
 * Strictly zero innerHTML / outerHTML / document.write / eval / new Function sinks.
 */
(function (global) {
    "use strict";

    const CONTROL_CHARS_RE = /[\u0000-\u001F\u007F]/g;
    const SENSITIVE_ERROR_RE = /(service_role|sb_secret_|bearer\s+[a-z0-9._-]+|eyJ[a-zA-Z0-9._-]{10,}|sqlstate|postgres:\/\/|libsql:\/\/|stack trace)/i;
    const FOCUSABLE_SELECTOR = [
        "button:not([disabled])",
        "a[href]",
        "input:not([disabled]):not([type='hidden'])",
        "select:not([disabled])",
        "textarea:not([disabled])",
        "[tabindex]:not([tabindex='-1'])"
    ].join(",");

    function sanitizeText(raw, maxLength) {
        const limit = typeof maxLength === "number" && maxLength > 0 ? maxLength : 160;
        if (raw === null || raw === undefined) return "";
        const normalized = String(raw).replace(/\r|\n/g, " ");
        const cleaned = normalized.replace(CONTROL_CHARS_RE, "");
        return cleaned.length > limit ? cleaned.slice(0, limit) : cleaned;
    }

    function sanitizeDigits(raw, maxLength) {
        const limit = typeof maxLength === "number" && maxLength > 0 ? maxLength : 15;
        const digits = String(raw || "").replace(/[^0-9]/g, "");
        if (!digits) return "";
        if (digits.length === 11 && digits.startsWith("0")) {
            return ("234" + digits.slice(1)).slice(0, limit);
        }
        if (digits.length === 10) {
            return ("234" + digits).slice(0, limit);
        }
        return digits.slice(0, limit);
    }

    function sanitizeDial(raw) {
        const trimmed = String(raw || "").trim();
        if (!trimmed || CONTROL_CHARS_RE.test(trimmed)) return "";
        const withoutPrefix = /^tel:/i.test(trimmed) ? trimmed.slice(4) : trimmed;
        if (/[A-Za-z:]/.test(withoutPrefix)) return "";
        const cleaned = withoutPrefix.replace(/[^0-9+()\-\s]/g, "").trim();
        const digits = cleaned.replace(/[^0-9]/g, "");
        return digits.length >= 3 ? cleaned.slice(0, 24) : "";
    }

    function safeUrl(raw, options) {
        const opts = options || {};
        const allowRelative = opts.allowRelative !== false;
        const allowTel = Boolean(opts.allowTel);
        const allowMailto = Boolean(opts.allowMailto);
        const trimmed = String(raw || "").trim();
        if (!trimmed || CONTROL_CHARS_RE.test(trimmed)) return "";
        if (allowRelative && (trimmed.startsWith("./") || (trimmed.startsWith("/") && !trimmed.startsWith("//")))) {
            return trimmed;
        }
        try {
            const parsed = new URL(trimmed, global.location && global.location.origin ? global.location.origin : "https://sitesabi.com");
            const protocol = String(parsed.protocol || "").toLowerCase();
            if (protocol === "https:" || protocol === "http:") {
                return parsed.href;
            }
            if (allowTel && protocol === "tel:") {
                return "tel:" + sanitizeDial(trimmed.slice(4)).replace(/\s+/g, "");
            }
            if (allowMailto && protocol === "mailto:") {
                return trimmed;
            }
            return "";
        } catch (_err) {
            return "";
        }
    }

    function friendlyError(err, fallback) {
        const safeFallback = fallback || "Something went wrong. Please try again.";
        const raw = typeof err === "string"
            ? err
            : (err && typeof err.message === "string" ? err.message : "");
        const cleaned = sanitizeText(raw, 220).trim();
        if (!cleaned || SENSITIVE_ERROR_RE.test(cleaned)) {
            return safeFallback;
        }
        return cleaned;
    }

    function trapFocus(container, event) {
        if (!container || !event || event.key !== "Tab") return;
        const nodes = Array.from(container.querySelectorAll(FOCUSABLE_SELECTOR)).filter((el) => {
            if (el.hidden) return false;
            const style = global.getComputedStyle ? global.getComputedStyle(el) : null;
            return !style || (style.display !== "none" && style.visibility !== "hidden");
        });
        if (nodes.length === 0) return;
        const first = nodes[0];
        const last = nodes[nodes.length - 1];
        const active = document.activeElement;
        if (event.shiftKey) {
            if (active === first || !container.contains(active)) {
                event.preventDefault();
                last.focus();
            }
        } else if (active === last || !container.contains(active)) {
            event.preventDefault();
            first.focus();
        }
    }

    let activeConfirmClose = null;

    function confirmDialog(opts) {
        const cfg = opts || {};
        if (typeof activeConfirmClose === "function") {
            activeConfirmClose(false);
        }
        return new Promise((resolve) => {
            const lastFocus = document.activeElement;
            const backdrop = document.createElement("div");
            backdrop.className = "sg-confirm-backdrop";
            backdrop.setAttribute("role", "alertdialog");
            backdrop.setAttribute("aria-modal", "true");

            const titleId = "sgConfirmTitle_" + Date.now();
            const descId = "sgConfirmDesc_" + Date.now();
            backdrop.setAttribute("aria-labelledby", titleId);
            backdrop.setAttribute("aria-describedby", descId);

            const card = document.createElement("div");
            card.className = "sg-confirm-card";

            const heading = document.createElement("h3");
            heading.id = titleId;
            heading.className = "sg-confirm-title";
            heading.textContent = sanitizeText(cfg.title || "Please confirm", 90);
            card.appendChild(heading);

            const desc = document.createElement("p");
            desc.id = descId;
            desc.className = "sg-confirm-message";
            desc.textContent = sanitizeText(cfg.message || "Do you want to continue?", 320);
            card.appendChild(desc);

            const actions = document.createElement("div");
            actions.className = "sg-confirm-actions";

            const cancelBtn = document.createElement("button");
            cancelBtn.type = "button";
            cancelBtn.className = "btn btn-ghost sg-confirm-btn";
            cancelBtn.textContent = sanitizeText(cfg.cancelLabel || "Cancel", 32);

            const okBtn = document.createElement("button");
            okBtn.type = "button";
            okBtn.className = cfg.danger
                ? "btn btn-danger-outline sg-confirm-btn sg-confirm-danger"
                : "btn btn-primary sg-confirm-btn";
            okBtn.textContent = sanitizeText(cfg.confirmLabel || "Confirm", 32);

            actions.appendChild(cancelBtn);
            actions.appendChild(okBtn);
            card.appendChild(actions);
            backdrop.appendChild(card);

            let settled = false;
            const finish = (result) => {
                if (settled) return;
                settled = true;
                activeConfirmClose = null;
                document.removeEventListener("keydown", onKeyDown, true);
                if (backdrop.parentNode) backdrop.parentNode.removeChild(backdrop);
                if (lastFocus && typeof lastFocus.focus === "function") {
                    lastFocus.focus();
                }
                resolve(Boolean(result));
            };

            const onKeyDown = (e) => {
                if (e.key === "Escape") {
                    e.preventDefault();
                    e.stopPropagation();
                    finish(false);
                } else if (e.key === "Tab") {
                    trapFocus(backdrop, e);
                }
            };

            activeConfirmClose = finish;
            cancelBtn.addEventListener("click", () => finish(false));
            okBtn.addEventListener("click", () => finish(true));
            backdrop.addEventListener("click", (e) => {
                if (e.target === backdrop) finish(false);
            });
            document.addEventListener("keydown", onKeyDown, true);
            document.body.appendChild(backdrop);
            cancelBtn.focus();
        });
    }

    global.SITESABI_SAFE = Object.freeze({
        sanitizeText,
        sanitizeDigits,
        sanitizeDial,
        safeUrl,
        friendlyError,
        trapFocus,
        confirmDialog
    });
})(typeof window !== "undefined" ? window : globalThis);
