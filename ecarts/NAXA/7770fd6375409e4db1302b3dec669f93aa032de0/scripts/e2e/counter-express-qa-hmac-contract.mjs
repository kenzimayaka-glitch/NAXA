// Exercise real QA wrapper gate and forwarding without a Cloudflare deployment.
import assert from "node:assert/strict";
import {createHash,createHmac,randomBytes} from "node:crypto";
import {registerHooks} from "node:module";
const ref="pwfftcsjyeibxxqhwysw",marker="counter-express-20261222",gate="fixture-only-hmac-key-never-real-".repeat(3);
const state={dbCalls:0,routeCalls:0,seen:new Set(),forceQuota:false};
globalThis.__qaCounterTest=state;
const fake=encodeURIComponent(`export async function handleCounterPaymentShare(req){const s=globalThis.__qaCounterTest;s.routeCalls++;s.forwarded={body:await req.text(),authorization:req.headers.get("authorization"),signature:req.headers.get("x-naxa-counter-qa-signature"),cookie:req.headers.get("cookie")};return Response.json({route:true},{status:202});}`);
const hooks=registerHooks({resolve(specifier,context,next){if(specifier==="../src/lib/counter-payment-share.ts")return {url:"data:text/javascript,"+fake,shortCircuit:true};return next(specifier,context)}});
const realFetch=globalThis.fetch;
globalThis.fetch=async(input,init)=>{
 assert.equal(String(input).startsWith("https://"+ref+".supabase.co/rest/v1/rpc/"),true);
 state.dbCalls++;
 if(String(input).endsWith("naxa_counter_qa_environment_identity"))return Response.json({marker,project_ref:ref,synthetic_only:true});
 if(String(input).endsWith("naxa_counter_qa_claim_http_nonce")){const p=JSON.parse(init.body);if(state.seen.has(p.p_nonce)||state.forceQuota)return Response.json(false);state.seen.add(p.p_nonce);return Response.json(true)}
 throw Error("Unexpected outbound fetch");
};
const digest=s=>createHash("sha256").update(s).digest("hex");
const env={NAXA_COUNTER_QA_PROJECT_REF:ref,NAXA_COUNTER_QA_PRIVATE_MODE:"signed-window-no-access",NAXA_QA_ONLY:marker,
 NAXA_COUNTER_QA_EXPIRES_AT:String(Math.floor(Date.now()/1000)+600),NEXT_PUBLIC_SUPABASE_URL:"https://"+ref+".supabase.co",NEXT_PUBLIC_SUPABASE_ANON_KEY:"fixture-public",SUPABASE_SECRET_KEY:"fixture-service",NAXA_COUNTER_QA_GATE:gate,NAXA_EMAIL_CRON_ENABLED:"false",NAXA_EMAIL_PROBE_ENABLED:"false",NAXA_EMAIL_CANARY_ENABLED:"false",NAXA_SERVICE_AI_CRON_ENABLED:"false",NAXA_COUNTER_QA_CANDIDATE:"app-sha-fixture"};
const savedEnv=Object.fromEntries(["NEXT_PUBLIC_SUPABASE_URL","NEXT_PUBLIC_SUPABASE_ANON_KEY","SUPABASE_SECRET_KEY"].map(k=>[k,process.env[k]]));
for(const k of Object.keys(savedEnv))process.env[k]=env[k];
const path="/api/client/paiements/comptoir/share",probe="/__qa/counter/identity";
function req(p,options={}){
 const ts=String(options.ts??Math.floor(Date.now()/1000)),nonce=options.nonce??randomBytes(16).toString("hex"),body=options.body??'{"consent":true}',auth=options.auth??"Bearer fixture-token";
 const sig=createHmac("sha256",gate).update([ts,nonce,"POST",p,digest(body),digest(auth)].join("\n")).digest("hex");
 const headers={Authorization:options.changedAuth??auth,Cookie:"fixture-should-be-removed","Content-Type":"application/json",...(options.unsigned?{}:{"X-Naxa-Counter-QA-Time":ts,"X-Naxa-Counter-QA-Nonce":nonce,"X-Naxa-Counter-QA-Signature":options.invalid?"0".repeat(64):sig})};
 return new Request("https://qa.example.invalid"+p,{method:"POST",body:options.tamper?body+" ":body,headers});
}
try{
 const worker=(await import("../../cloudflare/counter-express-qa-worker.mjs")).default;
 const call=(request,bindings=env)=>worker.fetch(request,bindings,{});
 for(const options of [{unsigned:true},{invalid:true},{tamper:true},{changedAuth:"Bearer changed"},{ts:Math.floor(Date.now()/1000)-61}])assert.equal((await call(req(path,options))).status,403);
 assert.equal((await call(req("/api/cron/validite"))).status,404);
 assert.equal((await call(req(path,{body:"a".repeat(20001)}))).status,413);
 assert.equal((await call(req(path),{...env,NAXA_COUNTER_QA_PROJECT_REF:"eouwtuusnsuxaejsxknf"})).status,503);
 assert.equal((await call(req(path),{...env,NAXA_COUNTER_QA_EXPIRES_AT:"1"})).status,503);
 assert.equal(state.dbCalls,0);assert.equal(state.routeCalls,0);
 const nonce=randomBytes(16).toString("hex");
 const good=await call(req(probe,{nonce}));assert.equal(good.status,200);assert.equal(good.headers.get("x-naxa-qa-version"),"counter-express-hmac-v5");assert.equal((await good.json()).mode,"signed-window-no-access");
 const replay=await call(req(probe,{nonce}));assert.equal(replay.status,409);
 const pass=await call(req(path));assert.equal(pass.status,202);assert.equal(pass.headers.get("x-naxa-qa-version"),"counter-express-hmac-v5");assert.deepEqual(state.forwarded,{body:'{"consent":true}',authorization:"Bearer fixture-token",signature:null,cookie:null});assert.equal(state.routeCalls,1);
 state.forceQuota=true;assert.equal((await call(req(path))).status,409);assert.equal(state.routeCalls,1);
 // Reject redirects without following them or forwarding credentials; still do not invoke the app.
 state.forceQuota=false;const stub=globalThis.fetch;globalThis.fetch=async()=>new Response(null,{status:302,headers:{Location:"https://untrusted.example.invalid/"}});
 const redir=await call(req(probe));assert.equal(redir.status,503);assert.equal((await redir.json()).upstream_status,302);assert.equal(state.routeCalls,1);
 globalThis.fetch=stub;const r2=await call(req(probe));assert.equal(r2.status,200);
 process.env.NEXT_PUBLIC_SUPABASE_URL="https://wrong.example.invalid";assert.equal((await call(req(path))).status,503);assert.equal(state.routeCalls,1);
 console.log("QA_REAL_WORKER_HMAC_CONTRACT_PASS_LOCAL_SYNTHETIC_DEPENDENCIES_ONLY");
}finally{hooks.deregister();globalThis.fetch=realFetch;delete globalThis.__qaCounterTest;for(const [k,v] of Object.entries(savedEnv)){if(v===undefined)delete process.env[k];else process.env[k]=v;}}
