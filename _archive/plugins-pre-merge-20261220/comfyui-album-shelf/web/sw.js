/* 相册架 SW：只缓存外壳；/houtai/* 与 /view 图片一律走网络，保证实时同步 */
const CACHE='album-shelf-v2';
const SHELL=['./','./index.html','./style.css','./app.js','./manifest.webmanifest',
  './icon-192.png','./icon-512.png','./apple-touch-icon.png'];

self.addEventListener('install',e=>{
  e.waitUntil(caches.open(CACHE).then(c=>c.addAll(SHELL)).then(()=>self.skipWaiting()));
});
self.addEventListener('activate',e=>{
  e.waitUntil(caches.keys().then(keys=>Promise.all(keys.filter(k=>k!==CACHE).map(k=>caches.delete(k)))).then(()=>self.clients.claim()));
});
self.addEventListener('fetch',e=>{
  const url=new URL(e.request.url);
  if(url.pathname.startsWith('/houtai/')||url.pathname==='/view')return;  // 实时数据不缓存
  if(SHELL.some(p=>url.pathname.endsWith(p.replace('./','')))||e.request.mode==='navigate'){
    e.respondWith(caches.match(e.request).then(hit=>hit||fetch(e.request).then(res=>{
      const copy=res.clone();caches.open(CACHE).then(c=>c.put(e.request,copy));return res;
    })));
  }
});
