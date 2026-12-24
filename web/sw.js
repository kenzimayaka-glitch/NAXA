const shell=['./cup.mjs','./chat.mjs','./planner.mjs','./notice.mjs','./guest.mjs','./rtc.mjs','./','./index.html','./app.mjs','./catalog.mjs','./config.mjs','./manifest.webmanifest','./icon.svg']
self.oninstall=e=>e.waitUntil(caches.open('tv-shell-v6').then(c=>c.addAll(shell)))
self.onactivate=e=>e.waitUntil(caches.keys().then(names=>Promise.all(names.filter(n=>n.startsWith('tv-shell-')&&n!=='tv-shell-v6').map(n=>caches.delete(n)))))
self.onfetch=e=>{if(shell.some(s=>new URL(s,self.location.href).href===e.request.url))e.respondWith(fetch(e.request).catch(()=>caches.match(e.request)))}