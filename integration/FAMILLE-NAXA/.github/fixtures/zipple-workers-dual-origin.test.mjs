import test from "node:test";
import assert from "node:assert/strict";
import {sessionRoute} from "../../apps/web/zipple/public/_worker.js";

const pages="https://naxa-zipple.pages.dev";
const worker="https://naxa-zipple-workers.fixture-account.workers.dev";
const env={ZIPPLE_WORKER_PREVIEW_ORIGIN:worker};
const request=(base,origin,action="login",body={identifier:"fiction",password:"fiction"})=>new Request(base+"/session/"+action,{method:"POST",headers:{...(origin===null?{}:{origin}),"content-type":"application/json"},body:JSON.stringify(body)});
function upstream(calls){
 return async (url,options)=>{
  calls.push([url,options]); assert.equal(options.headers.Origin,pages); assert.equal(options.redirect,"manual");
  return Response.json({app_id:"ZIPPLE",refresh_token:"r".repeat(24),access_token:"a".repeat(24)});
 };
}
test("Pages unchanged with absent or configured preview",async()=>{
 for(const config of [undefined,env]){
  const calls=[]; const response=await sessionRoute(request(pages,pages),upstream(calls),config);
  assert.equal(response.status,200); assert.equal(calls.length,1);
 }
});
test("Only the configured exact preview can originate its own session",async()=>{
 const calls=[],response=await sessionRoute(request(worker,worker),upstream(calls),env);
 assert.equal(response.status,200); assert.equal(calls.length,1);
 const cookie=response.headers.get("set-cookie"); assert.match(cookie,/^__Host-zipple-refresh=/);
 assert.match(cookie,/Secure; HttpOnly; SameSite=Strict/); assert.doesNotMatch(cookie,/domain=/i);
 assert.equal((await response.json()).refresh_token,undefined);
});
test("Absent, malformed, mixed origins and lookalike hosts never contact the API",async()=>{
 for (const [url,origin,config] of [
  [worker,worker,undefined],[worker,pages,env],[pages,worker,env],[worker,null,env],
  [worker,worker,{ZIPPLE_WORKER_PREVIEW_ORIGIN:"*.workers.dev"}],
  [worker,worker,{ZIPPLE_WORKER_PREVIEW_ORIGIN:worker+"/"}],
  [worker+".example.test",worker+".example.test",env],
  ["https://naxa-zipple-workers.other.workers.dev","https://naxa-zipple-workers.other.workers.dev",env],
 ]){
   const calls=[]; const response=await sessionRoute(request(url,origin),upstream(calls),config);
   assert.equal(response.status,403); assert.equal(calls.length,0);
 }
});
