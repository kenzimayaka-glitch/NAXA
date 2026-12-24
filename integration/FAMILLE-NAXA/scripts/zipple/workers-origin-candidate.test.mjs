import test from "node:test";
import {readFileSync} from "node:fs";
import assert from "node:assert/strict";
import {packageOriginPatch,baselines,PAGES,WORKER,FLAG} from "./workers-origin-candidate.mjs";
import {createSupabaseZipple} from "../../docs/apps/zipple/n1/backend/adapter.mjs";
import {createBusinessGateway} from "../../docs/apps/zipple/n2-n5/business-gateway.mjs";
const N1="zipple-n1", BUSINESS="zipple-business";
const fixtureOrigins='const origins=env("ZIPPLE_ALLOWED_ORIGINS").split(",").map(s=>s.trim()).filter(Boolean);';
const owner='const ownerOnboarding=origins.includes("https://naxa-zipple.pages.dev")&&env("ZIPPLE_OWNER_ONBOARDING_EMERGENCY_STOP")!=="true";';
const n1=readFileSync("docs/apps/zipple/n1/backend/local-index.ts","utf8").replace("const handler=",fixtureOrigins+"\n"+owner+"\nconst handler=").replace("origins:env(\"ZIPPLE_ALLOWED_ORIGINS\").split(\",\").map(s=>s.trim()).filter(Boolean)","origins,ownerOnboarding");
const business=readFileSync("docs/apps/zipple/n2-n5/local-index.ts","utf8").replace('origins:["https://zipple.test"]','origins:["https://naxa-zipple.pages.dev"]');
function source(slug){return slug===N1?n1:business;}
const throws=()=>{throw Error("OPTIONS must not invoke outside APIs");};
function run(slug,flag,extra={}){
 const original=source(slug);
 const patched=packageOriginPatch({slug,...baselines[slug],source:original});
 const iv={ZIPPLE_ALLOWED_ORIGINS:PAGES+",https://old-pilot.example.test",ZIPPLE_WORKER_ORIGIN_ENABLED:flag,...extra};
 const cut=patched.slice(patched.indexOf("const origins="));
 const body=cut.replace(/Deno\.serve[\s\S]*/,"");
 // Execute the actual patched origin expression, not a parallel test implementation.
 const {origins,ownerOnboarding}=Function("env","createSupabaseZipple",body+"\nreturn {origins,ownerOnboarding:"+ (slug===N1?"ownerOnboarding":"false")+"};")(
   k=>iv[k]??"", (...args)=>args
 );
 return {ownerOnboarding, handler:slug===N1?createSupabaseZipple({url:"https://fixture.invalid",anonKey:"fixture",serviceKey:"fixture",origins,ownerOnboarding,fetcher:throws}):createBusinessGateway({rpc:throws,origins,allowGuestOpen:true})};
}
async function probe(fn,origin,path){
 const r=await fn(new Request("https://fixture.invalid/"+path,{method:"OPTIONS",headers:{origin,"access-control-request-method":"POST","access-control-request-headers":"authorization,content-type"}}));
 return [r.status,r.headers.get("access-control-allow-origin"),r.headers.get("access-control-allow-methods"),r.headers.get("access-control-allow-headers")];
}
for (const slug of [N1,BUSINESS]) test(slug+" authorizes only explicit origin and defaults off",async()=>{
 for (const flag of [undefined,"false","TRUE","true",WORKER,"*"]){
  const {handler}=run(slug,flag), path=slug===N1?"login":"";
  assert.deepEqual(await probe(handler,PAGES,path),[204,PAGES,"POST,OPTIONS","authorization,content-type"]);
  const worker=await probe(handler,WORKER,path);
  if(flag==="true") assert.deepEqual(worker,[204,WORKER,"POST,OPTIONS","authorization,content-type"]);
  else {assert.equal(worker[0],403);assert.equal(worker[1],null);}
  for(const other of [WORKER+".example.test","http://naxa-zipple-workers.naxa-home.workers.dev","https://other.naxa-home.workers.dev"]){
   const result=await probe(handler,other,path);assert.equal(result[0],403);assert.equal(result[1],null);
  }
  if(slug===N1) assert.equal((await probe(handler,"https://old-pilot.example.test",path))[1],"https://old-pilot.example.test");
 }
});
test("N1 owner-onboarding condition preserved and exact pin required",()=>{
 assert.equal(run(N1,"true").ownerOnboarding,true);
 assert.equal(run(N1,"true",{ZIPPLE_OWNER_ONBOARDING_EMERGENCY_STOP:"true"}).ownerOnboarding,false);
 assert.equal(run(N1,"true",{ZIPPLE_ALLOWED_ORIGINS:""}).ownerOnboarding,false);
 assert.throws(()=>packageOriginPatch({slug:N1,...baselines[N1],version:47,source:n1}));
 assert.throws(()=>packageOriginPatch({slug:BUSINESS,...baselines[BUSINESS],source:"wrong"}));
});
