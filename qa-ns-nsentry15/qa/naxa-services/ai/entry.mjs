import assert from "node:assert/strict"
import {randomUUID} from "node:crypto"
let handler, calls=0
globalThis.fetch=()=>{calls++;throw Error("unexpected")}
globalThis.Deno={env:{get:k=>k==="SUPABASE_URL"?"https://services.invalid":k.startsWith("SUPABASE_")?randomUUID():""},serve:cb=>{handler=cb}}
await import("../../../supabase/functions/naxa-services-auth/index.ts")
const req={action:"sample_review",app_code:"naxa-services",org:randomUUID(),consent:true}
const post=(body,auth=true)=>handler(new Request("https://services.invalid/auth",{method:"POST",headers:auth?{Authorization:"Bearer "+randomUUID()}:{},body:JSON.stringify(body)}))
const result=await post(req)
assert.equal(result.status,200)
assert.deepEqual(await result.json(),{status:"local_only",requiresHumanDecision:true})
assert.equal((await post(req,false)).status,403)
assert.equal((await post({...req,consent:false})).status,403)
assert.equal((await post({...req,audio:"synthetic"})).status,403)
assert.equal((await post({...req,app_code:"other"})).status,400)
assert.equal(calls,0)
console.log("PASS full Services handler, no remote binding, absent authorization, consent, audio and app denied; zero fetch")
