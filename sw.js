/* Casa de Puntos — service worker. Sólo guarda la cáscara de la app para que abra sin conexión.
   Los datos van por Firestore (que tiene su propia caché). Si cambia algo de SHELL, sube VERSION. */
const VERSION = 'casapuntos-shell-v44';
const SHELL = ['./', 'index.html', 'manifest.json', 'icono-192.png', 'icono-512.png', 'icono-512-maskable.png', 'apple-touch-icon.png', 'conector-1.js', 'disco-1.js', 'trilhas-1.js', 'musica-1.js'];
const EXTERNOS = ['www.gstatic.com', 'fonts.googleapis.com', 'fonts.gstatic.com'];

self.addEventListener('install', (e) => {
  e.waitUntil(caches.open(VERSION).then((c) => c.addAll(SHELL)).then(() => self.skipWaiting()));
});
self.addEventListener('activate', (e) => {
  e.waitUntil(caches.keys().then((ks) => Promise.all(ks.filter((k) => k !== VERSION).map((k) => caches.delete(k)))).then(() => self.clients.claim()));
});
self.addEventListener('fetch', (e) => {
  const req = e.request;
  if (req.method !== 'GET') return;
  const url = new URL(req.url);
  const propio = url.origin === location.origin;
  if (!propio && !EXTERNOS.includes(url.hostname)) return; // Firestore y Authentication pasan sin tocar
  e.respondWith((async () => {
    const cache = await caches.open(VERSION);
    const guardada = await cache.match(req, { ignoreSearch: propio });
    const red = fetch(req).then((r) => { if (r && (r.ok || r.type === 'opaque')) cache.put(req, r.clone()); return r; }).catch(() => null);
    // Lo propio (la página y el conector): primero la red, así una versión nueva llega entera y nunca mezclada con una copia vieja.
    if (propio) return (await red) || guardada || (req.mode === 'navigate' ? cache.match('index.html') : Response.error());
    return guardada || (await red) || Response.error();               // lo de afuera (Firebase, fuentes): primero la copia
  })());
});
