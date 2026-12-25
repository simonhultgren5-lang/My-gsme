// Emberforge without internet. The page is asked for first and kept as a spare; pictures and sounds have their fingerprint in the name, so a kept one is always right.
const KEEP='emberforge-1';
self.addEventListener('install',e=>{self.skipWaiting();e.waitUntil(caches.open(KEEP).then(c=>c.addAll([self.registration.scope,'manifest.webmanifest','icon-192.png'])))});
self.addEventListener('activate',e=>e.waitUntil(self.clients.claim()));
self.addEventListener('message',e=>{if(e.data&&e.data.pics)e.waitUntil((async()=>{const c=await caches.open(KEEP),want=new Set(e.data.pics.map(p=>new URL(p,self.registration.scope).href));
for(const u of want)if(!await c.match(u))try{const r=await fetch(u);if(r.status===200)await c.put(u,r)}catch{}
for(const r of await c.keys())if(r.url.includes('/pics/')&&!want.has(r.url))await c.delete(r);
if(e.source)e.source.postMessage({ready:(await c.keys()).filter(r=>r.url.includes('/pics/')).length===want.size})})())});
self.addEventListener('fetch',e=>{const q=e.request,u=new URL(q.url);if(q.method!=='GET'||u.origin!==location.origin||!q.url.startsWith(self.registration.scope))return;
if(u.pathname.includes('/pics/')){e.respondWith(caches.match(q.url).then(r=>r||fetch(q).then(r=>{if(r.status===200){const k=r.clone();caches.open(KEEP).then(c=>c.put(q.url,k))}return r})));return}
e.respondWith((async()=>{const c=await caches.open(KEEP),key=q.mode==='navigate'?self.registration.scope:q.url;try{const r=await fetch(q);if(r.status===200)c.put(key,r.clone());return r}catch(x){return await c.match(key)||Promise.reject(x)}})())});
