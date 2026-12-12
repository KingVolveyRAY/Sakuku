const CACHE_NAME = "sakuku-pwa-v3.0.0";

const PRECACHE_ASSETS = [
  "./",
  "./index.html",
  "./styles.css",
  "./manifest.webmanifest",
  "./vendor/lenis.css",
  "./vendor/lenis.min.js",
  "./vendor/gsap.min.js",
  "./vendor/ScrollTrigger.min.js",
  "./vendor/motion.min.js",
  "./icons/apple-touch-icon.png",
  "./icons/icon-192.png",
  "./icons/icon-512.png",
  "./icons/icon-512-maskable.png",
  "./icons/mascot-avatar.png",
  "./src/main.js",
  "./src/domain/finance.js",
  "./src/data/storage.js",
  "./src/ui/icons.js",
  "./src/ui/views.js",
  "./src/ui/motionEngine.js",
  "./src/ui/skyEngine.js",
];

self.addEventListener("install", (event) => {
  event.waitUntil(
    caches.open(CACHE_NAME).then((cache) => cache.addAll(PRECACHE_ASSETS))
  );
  self.skipWaiting();
});

self.addEventListener("activate", (event) => {
  event.waitUntil(
    caches.keys().then((keys) =>
      Promise.all(
        keys.filter((key) => key !== CACHE_NAME).map((key) => caches.delete(key))
      )
    )
  );
  self.clients.claim();
});

self.addEventListener("fetch", (event) => {
  const req = event.request;
  if (req.method !== "GET") return;

  const url = new URL(req.url);
  if (url.origin !== self.location.origin) return;

  event.respondWith(
    caches.match(req).then((cached) => {
      if (cached) {
        if (self.navigator.onLine !== false) {
          event.waitUntil(
            fetch(req)
              .then((networkRes) => {
                if (networkRes && networkRes.status === 200 && networkRes.type === "basic") {
                  const clone = networkRes.clone();
                  return caches.open(CACHE_NAME).then((cache) => cache.put(req, clone));
                }
                return null;
              })
              .catch(() => null)
          );
        }
        return cached;
      }

      return fetch(req)
        .then((networkRes) => {
          if (networkRes && networkRes.status === 200 && networkRes.type === "basic") {
            const clone = networkRes.clone();
            caches.open(CACHE_NAME).then((cache) => cache.put(req, clone));
          }
          return networkRes;
        })
        .catch(() => caches.match("./index.html"));
    })
  );
});
