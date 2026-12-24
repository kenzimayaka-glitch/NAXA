const shell=['./guest.mjs','./rtc.mjs','./','./index.html','./app.mjs','./catalog.mjs','./config.mjs','./manifest.webmanifest','./icon.svg']
self.oninstall=e=>e.waitUntil(caches.open('tv-shell-v2').then(c=>c.addAll(shell)))
self.onfetch=e=>{if(shell.some(s=>new URL(s,self.location.href).href===e.request.url))e.respondWith(fetch(e.request).catch(()=>caches.match(e.request)))}