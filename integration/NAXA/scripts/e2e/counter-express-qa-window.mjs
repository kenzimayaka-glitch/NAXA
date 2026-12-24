// Toggle the sole QA workers.dev endpoint; never register a custom route or preview.
import assert from "node:assert/strict";
const mode=process.argv[2],account=process.env.NAXA_COUNTER_QA_CF_ACCOUNT_ID,token=process.env.NAXA_COUNTER_QA_CF_API_TOKEN;
if(account!=="d36bf94078c26b43b0a70df395b601b6"||!token||!["open","close"].includes(mode))throw Error("QA_WORKER_ONLY");
const base="https://api.cloudflare.com/client/v4/accounts/"+account+"/workers/scripts/naxa-counter-express-qa-20261222/subdomain";
const headers={"Content-Type":"application/json",Authorization:"Bearer "+token};
const enabled=mode==="open";
if(enabled){
 const now=Math.floor(Date.now()/1000),end=Number(process.env.NAXA_COUNTER_QA_EXPIRES_AT);
 assert.ok(Number.isSafeInteger(end)&&end>now&&end<=now+1800);
 const origin=process.env.NAXA_COUNTER_QA_WORKER_URL;
 assert.equal(origin,"https://naxa-counter-express-qa-20261222.naxa-home.workers.dev");
}
const r=await fetch(base,{method:"POST",headers,body:JSON.stringify({enabled,previews_enabled:false}),redirect:"error",signal:AbortSignal.timeout(20000)});
if(!r.ok)throw Error("QA subdomain toggle denied: HTTP "+r.status);
const result=await r.json();assert.equal(result.success,true);
assert.equal(result.result.enabled,enabled);assert.equal(result.result.previews_enabled,false);
const read=await fetch(base,{headers,redirect:"error",signal:AbortSignal.timeout(20000)});
if(!read.ok)throw Error("QA subdomain readback denied");
const state=await read.json();assert.equal(state.success,true);assert.equal(state.result.enabled,enabled);assert.equal(state.result.previews_enabled,false);
console.log(enabled?"QA_SIGNED_WINDOW_ROUTE_ENABLED_PREVIEWS_OFF":"QA_WORKERS_DEV_AND_PREVIEWS_DISABLED_READBACK");
