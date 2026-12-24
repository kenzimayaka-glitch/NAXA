import test from "node:test";
import assert from "node:assert/strict";
import {readFileSync} from "node:fs";
import vm from "node:vm";
const read=name=>readFileSync(new URL("../../../apps/web/loyable/"+name,import.meta.url),"utf8");
test("Owner shell keeps install identity offline without caching private requests",async()=>{
 const config=read("vite.config.ts");
 assert.ok(config.includes('.update(read("./public/loyable-pwa-route.js"))'));
 const files=JSON.parse(config.match(/const files=\[(.*?)\.\.\.shellAssets/)[1].replace(/,$/,"").replace(/^/,"[")+"]");
 assert.ok(files.includes("/loyable-pwa-route.js"));
 const events={},origin="https://loyable.naxa.cm";
 let cached;
 const cache={addAll:values=>{cached=Array.from(values)},match:path=>cached.includes(path)?path:null};
 vm.runInNewContext(read("src/sw-template.js"),{
  __LOYABLE_CACHE__:"loyable-shell-test",__LOYABLE_STATIC__:files,URL,
  self:{location:{origin},addEventListener:(key,fn)=>events[key]=fn},
  caches:{open:async()=>cache}
 });
 let pending;
 events.install({waitUntil:value=>{pending=value}});
 await pending;
 assert.deepEqual(cached,files);
 async function fetchRoute(path,options={}){
  let response;
  events.fetch({request:new Request(new URL(path,origin),options),respondWith:x=>{response=x}});
  return response;
 }
 assert.equal(await fetchRoute("/loyable-pwa-route.js"),"/loyable-pwa-route.js");
 for(const path of ["/session/refresh","/api/private","/?token=test","/marketplace","https://other.invalid/"])assert.equal(await fetchRoute(path),undefined);
 assert.equal(await fetchRoute("/",{headers:{Authorization:"fixture"}}),undefined);
 assert.equal(await fetchRoute("/",{method:"POST"}),undefined);
});
