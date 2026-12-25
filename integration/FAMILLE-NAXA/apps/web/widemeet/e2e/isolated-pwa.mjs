import {chromium} from "playwright";
import assert from "node:assert/strict";
import {preview} from "vite";
const server=await preview({preview:{port:4288,host:"127.0.0.1",strictPort:true}});
const browser=await chromium.launch({headless:true});
try {
 const local="http://127.0.0.1:4288";
 const context=await browser.newContext({locale:'fr-FR',viewport:{width:360,height:800}});
 const errors=[],outbound=[];
 await context.route('**/*',route=>{
   const u=new URL(route.request().url());
   if(u.origin!==local||!['GET','HEAD'].includes(route.request().method())) {outbound.push(u.hostname);return route.abort()}
   return route.continue();
 });
 const page=await context.newPage();
 page.setDefaultTimeout(25000);
 page.on('pageerror',e=>errors.push(e.name));
 await page.goto(local+'/');
 await page.waitForSelector('#root > *');
 await page.evaluate(()=>navigator.serviceWorker.ready.then(()=>true));
 const keys=await page.evaluate(()=>caches.keys());
 assert.ok(keys.some(k=>k.startsWith("widemeet-shell-")));
 await page.reload();
 await page.waitForFunction(()=>!!navigator.serviceWorker.controller);
 await context.setOffline(true);
 await page.goto(local+'/meet/isolated-example');
 await page.waitForSelector('#root > *');
 assert.equal(await page.evaluate(()=>document.documentElement.scrollWidth>innerWidth+1),false);
 await page.emulateMedia({colorScheme:'dark',reducedMotion:'reduce'});
 await page.setViewportSize({width:1024,height:760});
 await page.reload();await page.waitForSelector('#root > *');
 assert.deepEqual(errors,[]);assert.deepEqual(outbound,[]);
 console.log("PASS service worker installed, app shell, offline deep route, reduced motion and no network dependency");
} finally {await browser.close();server.httpServer.close()}
