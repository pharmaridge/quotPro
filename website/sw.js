// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
const CACHE_NAME = "sitesabi-pwa-v19";
const APP_SHELL = [
    "./",
    "./index.html",
    "./styles.css",
    "./safe-guards.js",
    "./locations.js",
    "./icons.js",
    "./cloudinary.js",
    "./r2-media.js",
    "./turso-client.js",
    "./growth.js",
    "./price-list.js",
    "./portal.js",
    "./app.js",
    "./manifest.webmanifest",
    "./icons/favicon.png",
    "./icons/icon-192.png",
    "./icons/icon-512.png",
    "./icons/icon-maskable-512.png",
    "./icons/apple-touch-icon.png",
    "./assets/hero-service-space.jpg",
    "./assets/hero-materials-market.jpg",
    "./assets/hero-site-tools.jpg",
    "./assets/founder-mhyusuf.jpg",
    "./assets/og-image.png"
];

self.addEventListener("install", (event) => {
    event.waitUntil(
        caches.open(CACHE_NAME).then((cache) => cache.addAll(APP_SHELL)).catch(() => undefined)
    );
    self.skipWaiting();
});

self.addEventListener("activate", (event) => {
    event.waitUntil(
        caches.keys().then((keys) =>
            Promise.all(keys.filter((k) => k !== CACHE_NAME).map((k) => caches.delete(k)))
        )
    );
    self.clients.claim();
});

self.addEventListener("fetch", (event) => {
    const req = event.request;
    if (req.method !== "GET") return;

    const url = new URL(req.url);

    // Never cache live Supabase API calls, config.js, or external map tiles privately.
    if (url.pathname.endsWith("/config.js") || url.pathname.includes("/rest/v1/") || url.origin !== self.location.origin) {
        return;
    }

    // Navigation requests: network first with cached index.html fallback.
    if (req.mode === "navigate") {
        event.respondWith(
            fetch(req)
                .then((res) => {
                    if (res && res.ok) {
                        const copy = res.clone();
                        caches.open(CACHE_NAME).then((cache) => cache.put("./index.html", copy));
                    }
                    return res;
                })
                .catch(() => caches.match("./index.html"))
        );
        return;
    }

    // Static app shell assets: stale-while-revalidate for fast repeat loads.
    event.respondWith(
        caches.match(req).then((cached) => {
            const networkFetch = fetch(req)
                .then((res) => {
                    if (res && res.ok) {
                        const copy = res.clone();
                        caches.open(CACHE_NAME).then((cache) => cache.put(req, copy));
                    }
                    return res;
                })
                .catch(() => cached);
            return cached || networkFetch;
        })
    );
});
