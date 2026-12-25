const shell=['./quiz.mjs','./push.mjs','./cup.mjs','./chat.mjs','./planner.mjs','./notice.mjs','./guest.mjs','./rtc.mjs','./','./index.html','./app.mjs','./catalog.mjs','./config.mjs','./manifest.webmanifest','./icon.svg']
self.oninstall=e=>e.waitUntil(caches.open('tv-shell-v12').then(c=>c.addAll(shell)))
self.onactivate=e=>e.waitUntil(caches.keys().then(names=>Promise.all(names.filter(n=>n.startsWith('tv-shell-')&&n!=='tv-shell-v12').map(n=>caches.delete(n)))))
self.onfetch=e=>{if(shell.some(s=>new URL(s,self.location.href).href===e.request.url))e.respondWith(fetch(e.request).catch(()=>caches.match(e.request)))}
self.addEventListener('push',event=>{
 let data
 try{data=event.data.json()}catch{return}
 const {locale,notes,size,version}=data||{}
 const lang=['fr','en','ar'].indexOf(locale)
 if(lang<0||typeof version!=='string'||!Number.isSafeInteger(size)||size<=0||!['new','improved','fixed'].every(k=>typeof notes?.[k]==='string'))return
 const t=(...s)=>s[lang]
 const options={lang:locale,dir:lang===2?'rtl':'ltr',tag:'tv-release',body:[notes.new,notes.improved,notes.fixed].join('\n'),actions:[
  {action:'download',title:t('Télécharger','Download','تنزيل')},
  {action:'later',title:t('Plus tard','Later','لاحقاً')}
 ]}
 event.waitUntil(self.registration.showNotification('NAXA TV '+version+' · '+size+t(' octets',' bytes',' بايت'),options))
})
self.addEventListener('notificationclick',event=>{
 event.notification.close()
 if(event.action==='later')return
 event.waitUntil((async()=>{
  const url=new URL('./#release',self.registration.scope)
  for(const c of await self.clients.matchAll({type:'window'})){
   if(new URL(c.url).pathname===url.pathname){await c.focus();c.postMessage('release');return}
  }
  return self.clients.openWindow(url.href)
 })())
})