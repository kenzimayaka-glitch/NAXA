const assert=require("node:assert/strict");
const ts=require("typescript");
const fs=require("fs");
const out={};
new Function("exports",ts.transpileModule(fs.readFileSync("src/lib/pharmacies-gardes/published.ts","utf8"),
 {compilerOptions:{module:ts.ModuleKind.CommonJS,target:ts.ScriptTarget.ES2022}}).outputText)(out);
const now=new Date("2026-12-24T09:00:00+01:00");
const mock='<div class="mbp-garde-header"><p>Jeudi 24 décembre 2026</p></div><div class=mbp-garde-city><h3>📍 Ville <span>1</span></h3><p class=mbp-periode>Période de garde: 24/12 au 25/12/2026 (8h → 8h)</p></div><div class=mbp-pharm-card><p class=mbp-pharm-nom>Exemple</p><p class=mbp-pharm-adresse>Centre</p></div>';
assert.equal(out.parseDuty(mock,now).length,1);
assert.equal(out.parseDuty(mock,new Date("2026-12-24T06:59:00Z")).length,0);
assert.equal(out.parseDuty(mock,new Date("2026-12-25T07:00:00Z")).length,0);
assert.equal(out.parseDuty(mock.replace("24 décembre","23 décembre"),now).length,0);
assert.equal(out.parseDuty(mock.replace("25/12","31/02"),now).length,0);
assert.equal(out.parseDuty(mock.replace("8h → 8h","8h → 25h"),now).length,0);
assert.equal(out.parseDuty(mock,new Date("2026-12-25T06:59:59Z")).length,1);
assert.equal(out.parseDuty(mock.replace(" (8h → 8h)",""),new Date("2026-12-25T02:00:00Z")).length,0);
assert.equal(out.parseDuty(mock.replace("25/12","26/12"),new Date("2026-12-25T02:00:00Z")).length,0);
assert.equal(out.parseDuty(mock.replace("24 décembre 2026","31 décembre 2026")
  .replace("24/12 au 25/12/2026","31/12 au 01/01/2027"),new Date("2027-01-01T02:00:00Z")).length,1);
assert.equal(out.parseDuty(mock.replace("24 décembre","04 décembre").replace("24/12 au 25/12","04/12 au 05/12"),
  new Date("2026-12-04T08:00:00Z")).length,1);
console.log("Duty contract OK");
if(process.argv[2]){
 const items=out.parseDuty(fs.readFileSync(process.argv[2],"utf8"),new Date());
 console.log(items.length,items.filter(x=>x.telephone).length,[...new Set(items.map(r=>r.ville))]);
 assert.ok(items.length);
}

// A broken domestic schema must not hide a current published schedule.
const {NextResponse}=require("next/server");
const source=ts.transpileModule(fs.readFileSync("src/app/api/pharmacies/gardes/route.ts","utf8"),
 {compilerOptions:{module:ts.ModuleKind.CommonJS,target:ts.ScriptTarget.ES2022}}).outputText;
let fallback=out.parseDuty(mock,now);
const route={};
new Function("exports","require",source)(route,id=>({
 "next/server":{NextResponse},
 "@/lib/supabase/server":{supabasePublic:()=>{throw Error("offline")}},
 "@/lib/pharmacies-gardes/published":{publishedDuty:async()=>fallback}
})[id]);
(async()=>{
 const response=await route.GET();
 const body=await response.json();
 assert.equal(response.status,200);
 assert.equal(body.partnerScheduleAvailable,false);
 assert.equal(body.pharmacies[0].publisher,"MboaPHARMA");
 fallback=[];
 assert.equal((await route.GET()).status,503);
 console.log("Duty fallback OK");
})().catch(error=>{console.error(error);process.exitCode=1});

// Temporary network failures may reuse only the same day's unexpired public rows.
(async()=>{
 const original=global.fetch;
 let calls=0;
 try {
   global.fetch=async()=>{calls++;return new Response(mock,{headers:{"content-type":"text/html"}})};
   const batch=await Promise.all([out.publishedDuty(now),out.publishedDuty(now)]);
   assert.equal(calls,1);
   assert.equal(batch[0][0].gardeVerifieeLe,now.toISOString());
   global.fetch=async()=>{throw Error("unavailable")};
   assert.equal((await out.publishedDuty(new Date(+now+360000)))[0].gardeVerifieeLe,now.toISOString());
   assert.equal((await out.publishedDuty(new Date(+now+900000))).length,0);
   global.fetch=async()=>new Response(mock.replace("24 décembre","23 décembre"),{headers:{"content-type":"text/html"}});
   assert.equal((await out.publishedDuty(new Date(+now+960000))).length,0);
   console.log("Duty freshness OK");
 } finally {global.fetch=original}
})().catch(error=>{console.error(error);process.exitCode=1});
