// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
/**
 * Free-tier Cloudflare R2 media upload & delivery helper for SiteSabi Web PWA
 * (10 GB free storage, zero egress fees). Used strictly for shop logos, sellers,
 * artisans, engineers, products, tools & flash deals. Advert banners use Cloudinary Free.
 *
 * Security:
 * - Never embeds R2 Access Key ID or Secret Access Key in the browser.
 * - Uploads authenticate against the SiteSabi Cloudflare R2 Worker using the active
 *   Supabase session (`x-user-id`, `x-session-token`).
 * - Safe-DOM compliant — zero innerHTML usage.
 */
(function () {
    "use strict";

    function getCfg() {
        return window.SITESABI_CONFIG || window.BUILDAHIA_CONFIG || window.QUOTE_RIDGE_CONFIG || {};
    }

    function cleanVal(raw) {
        const s = String(raw || "").trim();
        if (!s || /^YOUR_/i.test(s)) return "";
        return s;
    }

    function getUploadEndpoint() {
        return cleanVal(getCfg().R2_UPLOAD_ENDPOINT);
    }

    function getPublicBaseUrl() {
        return cleanVal(getCfg().R2_PUBLIC_BASE_URL).replace(/\/+$/, "");
    }

    function isR2Configured() {
        const ep = getUploadEndpoint();
        return /^https?:\/\//i.test(ep);
    }

    function isSafeImageUrl(url) {
        const raw = String(url || "").trim();
        if (!raw) return false;
        try {
            const parsed = new URL(raw);
            if (parsed.protocol === "https:") return true;
            return parsed.protocol === "http:" && (parsed.hostname === "localhost" || parsed.hostname === "127.0.0.1");
        } catch (_e) {
            return false;
        }
    }

    function resolveUrl(urlOrKey) {
        const raw = String(urlOrKey || "").trim();
        if (!raw) return "";
        if (isSafeImageUrl(raw)) return raw;
        const base = getPublicBaseUrl();
        if (!base) return "";
        return base + "/" + raw.replace(/^\/+/, "");
    }

    function sanitizeFolder(folder) {
        const clean = String(folder || "misc")
            .trim()
            .toLowerCase()
            .replace(/^(sitesabi|buildahia)\//, "")
            .replace(/[^a-z0-9_-]/g, "");
        return ["logos", "products", "tools", "flash-deals", "samples", "team", "misc"].includes(clean)
            ? clean
            : "misc";
    }

    async function uploadImage(file, folder, session) {
        if (!file) throw new Error("Please select an image file first.");
        if (!String(file.type || "").startsWith("image/")) {
            throw new Error("Only image files (JPG, PNG, WebP) are supported.");
        }
        if (file.size > 5 * 1024 * 1024) {
            throw new Error("Image must be 5 MB or smaller for fast loading.");
        }
        const endpoint = getUploadEndpoint();
        if (!endpoint) {
            throw new Error(
                "Cloudflare R2 is not configured yet. Set R2_UPLOAD_ENDPOINT and R2_PUBLIC_BASE_URL in your hosting Environment Variables (or paste an HTTPS image URL directly)."
            );
        }
        const activeSession = session || (window.QR_PORTAL && typeof window.QR_PORTAL.getSession === "function"
            ? window.QR_PORTAL.getSession()
            : null);
        if (!activeSession || !activeSession.user || !activeSession.user.id || !activeSession.sessionToken) {
            throw new Error("Please sign in before uploading images to Cloudflare R2.");
        }

        const safeFolder = sanitizeFolder(folder);
        const fd = new FormData();
        fd.append("folder", safeFolder);
        fd.append("file", file);

        const res = await fetch(endpoint, {
            method: "POST",
            headers: {
                "x-user-id": activeSession.user.id,
                "x-session-token": activeSession.sessionToken,
                "x-folder": safeFolder
            },
            body: fd
        });
        let data = {};
        try {
            data = await res.json();
        } catch (_e) {
            data = {};
        }
        if (!res.ok) {
            throw new Error((data && data.error) || ("R2 upload failed (HTTP " + res.status + ")."));
        }
        const resolved = resolveUrl(data.url || data.key || "");
        if (!isSafeImageUrl(resolved)) {
            throw new Error("R2 Worker did not return a valid HTTPS image URL.");
        }
        return resolved;
    }

    function createUploadField(opts) {
        const options = opts || {};
        const wrap = document.createElement("div");
        wrap.className = "media-upload-field";

        const label = document.createElement("label");
        label.textContent = options.label || "Image URL (Cloudflare R2 / HTTPS)";
        wrap.appendChild(label);

        const row = document.createElement("div");
        row.className = "media-upload-row";

        const lockedReason = String(options.lockedReason || "").trim();
        const urlInput = document.createElement("input");
        urlInput.type = "url";
        urlInput.placeholder = options.placeholder || (getPublicBaseUrl() ? getPublicBaseUrl() + "/..." : "https://media.sitesabi.com/...");
        urlInput.value = String(options.initialUrl || "");
        urlInput.disabled = Boolean(lockedReason);
        row.appendChild(urlInput);

        const fileInput = document.createElement("input");
        fileInput.type = "file";
        fileInput.accept = "image/png,image/jpeg,image/webp";
        fileInput.hidden = true;
        wrap.appendChild(fileInput);

        const uploadBtn = document.createElement("button");
        uploadBtn.type = "button";
        uploadBtn.className = "btn btn-outline btn-sm";
        uploadBtn.textContent = lockedReason ? "Locked (Upgrade)" : (isR2Configured() ? "Upload to R2" : "Upload (Setup)");
        uploadBtn.disabled = Boolean(lockedReason);
        uploadBtn.addEventListener("click", () => {
            if (lockedReason) {
                status.className = "device-hint";
                status.textContent = lockedReason;
                return;
            }
            if (!isR2Configured()) {
                status.className = "device-hint";
                status.textContent = "Set R2_UPLOAD_ENDPOINT & R2_PUBLIC_BASE_URL in env vars, or paste an HTTPS image URL above.";
                return;
            }
            fileInput.click();
        });
        row.appendChild(uploadBtn);
        wrap.appendChild(row);

        const preview = document.createElement("img");
        preview.className = "media-upload-preview";
        preview.alt = options.label || "Uploaded image preview";
        preview.loading = "lazy";
        preview.hidden = !isSafeImageUrl(urlInput.value);
        if (isSafeImageUrl(urlInput.value)) preview.src = urlInput.value.trim();
        wrap.appendChild(preview);

        const status = document.createElement("div");
        status.className = "device-hint";
        if (lockedReason) status.textContent = lockedReason;
        wrap.appendChild(status);

        urlInput.addEventListener("input", () => {
            const v = urlInput.value.trim();
            if (isSafeImageUrl(v)) {
                preview.src = v;
                preview.hidden = false;
            } else {
                preview.hidden = true;
            }
        });

        fileInput.addEventListener("change", async () => {
            const file = fileInput.files && fileInput.files[0];
            if (!file) return;
            uploadBtn.disabled = true;
            uploadBtn.textContent = "Uploading…";
            status.textContent = "Uploading to Cloudflare R2 (zero egress)…";
            try {
                const url = await uploadImage(file, options.folder || "misc", options.session);
                urlInput.value = url;
                preview.src = url;
                preview.hidden = false;
                status.textContent = "Uploaded to R2! Remember to save changes.";
                if (typeof options.onUploaded === "function") options.onUploaded(url);
            } catch (err) {
                status.textContent = err.message || "Upload failed.";
            } finally {
                uploadBtn.disabled = false;
                uploadBtn.textContent = isR2Configured() ? "Upload to R2" : "Upload (Setup)";
                fileInput.value = "";
            }
        });

        return {
            el: wrap,
            input: urlInput,
            getValue: () => urlInput.value.trim()
        };
    }

    function optimizedUrl(url, width) {
        const resolved = resolveUrl(url);
        if (!resolved) return "";
        if (resolved.includes("res.cloudinary.com/") && window.SITESABI_CLOUDINARY) {
            return window.SITESABI_CLOUDINARY.optimizedUrl(resolved, width);
        }
        return resolved;
    }

    const api = {
        isR2Configured,
        isSafeImageUrl,
        resolveUrl,
        optimizedUrl,
        uploadImage,
        createUploadField
    };
    window.SITESABI_MEDIA = api;
    window.BUILDAHIA_MEDIA = api;
})();
