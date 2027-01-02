// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
/**
 * Free-tier Cloudinary unsigned image upload helper for SiteSabi advert banners ONLY.
 * Shop, seller, artisan, engineer, product, tool & flash-deal images use Cloudflare R2 (`r2-media.js`).
 *
 * Uses ONLY public unsigned upload settings (CLOUDINARY_CLOUD_NAME and
 * CLOUDINARY_UPLOAD_PRESET). Never place a Cloudinary API secret in the browser.
 * Safe-DOM compliant — zero innerHTML usage.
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

    function isCloudinaryConfigured() {
        const cfg = getCfg();
        return Boolean(cleanVal(cfg.CLOUDINARY_CLOUD_NAME) && cleanVal(cfg.CLOUDINARY_UPLOAD_PRESET));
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

    async function uploadImage(file, folder) {
        if (!file) {
            throw new Error("Please select an image file first.");
        }
        if (!String(file.type || "").startsWith("image/")) {
            throw new Error("Only image files (JPG, PNG, WebP) are supported.");
        }
        if (file.size > 5 * 1024 * 1024) {
            throw new Error("Image must be 5 MB or smaller for fast mobile loading.");
        }
        const cfg = getCfg();
        const cloud = String(cfg.CLOUDINARY_CLOUD_NAME || "").trim();
        const preset = String(cfg.CLOUDINARY_UPLOAD_PRESET || "").trim();
        if (!cloud || !preset) {
            throw new Error(
                "Cloudinary is not configured yet. Add CLOUDINARY_CLOUD_NAME and CLOUDINARY_UPLOAD_PRESET in your hosting Environment Variables (or paste an HTTPS image URL directly)."
            );
        }

        const safeFolder = String(folder || "sitesabi/adverts").replace(/[^a-z0-9/_-]/gi, "");
        const fd = new FormData();
        fd.append("file", file);
        fd.append("upload_preset", preset);
        if (safeFolder) fd.append("folder", safeFolder);

        const endpoint = "https://api.cloudinary.com/v1_1/" + encodeURIComponent(cloud) + "/image/upload";
        const res = await fetch(endpoint, { method: "POST", body: fd });
        let data = {};
        try {
            data = await res.json();
        } catch (_e) {
            data = {};
        }
        if (!res.ok || !data.secure_url) {
            const msg = (data && data.error && data.error.message) || ("Image upload failed (HTTP " + res.status + ").");
            throw new Error(msg);
        }
        return String(data.secure_url);
    }

    function createUploadField(opts) {
        const options = opts || {};
        const wrap = document.createElement("div");
        wrap.className = "media-upload-field";

        const label = document.createElement("label");
        label.textContent = options.label || "Image URL (HTTPS)";
        wrap.appendChild(label);

        const row = document.createElement("div");
        row.className = "media-upload-row";

        const urlInput = document.createElement("input");
        urlInput.type = "url";
        urlInput.placeholder = options.placeholder || "https://res.cloudinary.com/...";
        urlInput.value = String(options.initialUrl || "");
        row.appendChild(urlInput);

        const fileInput = document.createElement("input");
        fileInput.type = "file";
        fileInput.accept = "image/png,image/jpeg,image/webp";
        fileInput.hidden = true;
        wrap.appendChild(fileInput);

        const uploadBtn = document.createElement("button");
        uploadBtn.type = "button";
        uploadBtn.className = "btn btn-outline btn-sm";
        uploadBtn.textContent = isCloudinaryConfigured() ? "Upload Photo" : "Upload (Setup)";
        uploadBtn.addEventListener("click", () => {
            if (!isCloudinaryConfigured()) {
                status.className = "device-hint";
                status.textContent = "Set CLOUDINARY_CLOUD_NAME & CLOUDINARY_UPLOAD_PRESET in env vars, or paste an HTTPS image URL above.";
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
            status.textContent = "Uploading securely to Cloudinary…";
            try {
                const url = await uploadImage(file, options.folder || "sitesabi/adverts");
                urlInput.value = url;
                preview.src = url;
                preview.hidden = false;
                status.textContent = "Uploaded! Remember to save changes.";
                if (typeof options.onUploaded === "function") options.onUploaded(url);
            } catch (err) {
                status.textContent = err.message || "Upload failed.";
            } finally {
                uploadBtn.disabled = false;
                uploadBtn.textContent = isCloudinaryConfigured() ? "Upload Photo" : "Upload (Setup)";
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
        const raw = String(url || "").trim();
        if (!isSafeImageUrl(raw)) return "";
        const w = Math.max(80, Math.min(Number(width) || 480, 1600));
        if (raw.includes("res.cloudinary.com/") && raw.includes("/image/upload/") && !raw.includes("/image/upload/f_auto")) {
            return raw.replace("/image/upload/", "/image/upload/f_auto,q_auto,w_" + w + ",c_limit/");
        }
        return raw;
    }

    window.SITESABI_CLOUDINARY = {
        isCloudinaryConfigured,
        isSafeImageUrl,
        optimizedUrl,
        uploadImage,
        createUploadField
    };
})();
