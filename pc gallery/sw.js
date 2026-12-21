/* 相册架 Service Worker：只缓存应用外壳，图片/API 一律走网络（保证与 ComfyUI 实时同步） */
const CACHE = 'album-shelf-shell-v1';
const SHELL = [
  './',
  './index.html',
  './album-shelf-demo.html',
  './manifest.webmanifest',
  './icon-192.png',
  './icon-512.png',
  './apple-touch-icon.png'
];

self.addEventListener('install', e => {
  e.waitUntil(caches.open(CACHE).then(c => c.addAll(SHELL)).then(() => self.skipWaiting()));
});

self.addEventListener('activate', e => {
  e.waitUntil(
    caches.keys().then(keys => Promise.all(keys.filter(k => k !== CACHE).map(k => caches.delete(k))))
      .then(() => self.clients.claim())
  );
});

self.addEventListener('fetch', e => {
  const url = new URL(e.request.url);
  // 跨域到 ComfyUI 的 API 与图片：不缓存，直接网络
  if (url.origin !== location.origin) return;
  // 同源导航/外壳：cache-first
  if (e.request.mode === 'navigate' || SHELL.some(p => url.pathname.endsWith(p.replace('./', '')))) {
    e.respondWith(caches.match(e.request).then(hit => hit || fetch(e.request).then(res => {
      const copy = res.clone();
      caches.open(CACHE).then(c => c.put(e.request, copy));
      return res;
    })));
    return;
  }
});
