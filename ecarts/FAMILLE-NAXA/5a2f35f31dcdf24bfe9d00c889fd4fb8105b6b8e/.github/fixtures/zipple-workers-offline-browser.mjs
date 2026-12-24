import assert from 'node:assert/strict';
import { chromium } from '/tmp/zipple-playwright/node_modules/playwright/index.mjs';
const origin='http://127.0.0.1:8788';
const browser=await chromium.launch({headless:true,args:['--no-sandbox']});
try {
 const c=await browser.newContext({serviceWorkers:'allow'});
 await c.route('**/*', async route=>{
  const request=route.request();
  if (new URL(request.url()).origin!==origin || request.method()!=='GET') return route.abort();
  return route.continue();
 });
 const page=await c.newPage();
 await page.goto(origin+'/',{waitUntil:'load'});
 const coverage=await page.evaluate(async()=>{
   await Promise.race([navigator.serviceWorker.ready,new Promise((_,reject)=>setTimeout(()=>reject(Error('service worker not ready')),15000))]);
   if(!navigator.serviceWorker.controller) await new Promise((resolve,reject)=>{
     const timer=setTimeout(()=>reject(Error('service worker not controlling page')),12000);
     navigator.serviceWorker.addEventListener('controllerchange',()=>{clearTimeout(timer);resolve()},{once:true});
   });
   const paths=await (await fetch('/zipple-precache.json')).json();
   const cacheName=(await caches.keys()).find(x=>x.startsWith('zipple-shell-'));
   const cache=await caches.open(cacheName);
   const pathsOk=(await Promise.all(paths.map(p=>cache.match(p)))).every(Boolean);
   return {paths:paths.length,pathsOk,home:!!(await cache.match('/'))};
 });
 assert.ok(coverage.paths>0&&coverage.pathsOk&&coverage.home,JSON.stringify(coverage));
 await c.unroute('**/*');
 await c.setOffline(true);
 // The actual Service Worker, not Playwright, must return the previously cached shell.
 const response=await page.reload({waitUntil:'load'});
 assert.equal(response.fromServiceWorker(),true);
 assert.equal(response.status(),200);
 await page.waitForFunction(()=>document.getElementById('root')?.textContent?.trim().length>0);
 console.log('ZIPPLE_WORKERS_CHROMIUM_OFFLINE_SHELL_PASS',JSON.stringify(coverage));
} finally {await browser.close();}
