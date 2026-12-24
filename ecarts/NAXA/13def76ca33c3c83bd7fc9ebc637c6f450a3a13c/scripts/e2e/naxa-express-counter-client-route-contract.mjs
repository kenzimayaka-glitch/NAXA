// Local-only contract test: real route, real bearer helper and shared SMS parser.
// Supabase network/auth/RPC responses are deliberately synthetic; no provider or actual client data.
import assert from "node:assert/strict";
import {registerHooks} from "node:module";
const id="11111111-1111-4111-8111-111111111111", client="bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb", actor="aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa";
const state={calls:[],manual:false};
globalThis.__counterRouteFixture=state;
process.env.NEXT_PUBLIC_SUPABASE_URL="https://example.invalid";
process.env.NEXT_PUBLIC_SUPABASE_ANON_KEY="qa-counter-anon";
process.env.SUPABASE_SECRET_KEY="qa-counter-local";
const url=(code)=>"data:text/javascript,"+encodeURIComponent(code);
const stub={
 "next/server":url("export const NextResponse={json:(value,options)=>Response.json(value,options)}"),
 "next/headers":url("export function cookies(){throw Error('Cookie fallback forbidden')}"),
 "@supabase/ssr":url("export function createServerClient(){throw Error('SSR fallback forbidden')}"),
 "@supabase/supabase-js":url(`
   const s=globalThis.__counterRouteFixture;
   export function createClient(origin,key,options){
     if(origin!=="https://example.invalid")throw Error("Only local fixture permitted");
     if(key==="qa-counter-anon"){
       const token=options.global.headers.Authorization.slice(7);
       const ids={"fixture-client":"${client}","fixture-actor":"${actor}","fixture-outsider":"cccccccc-cccc-4ccc-8ccc-cccccccccccc"};
       return {auth:{getUser:async(raw)=>({data:{user:raw===token&&ids[token]?{id:ids[token]}:null},error:ids[token]?null:{status:401}})},
         rpc:async(name,args)=>{s.calls.push({name,args,scope:token});return token==="fixture-outsider"?{error:{message:"scope"},data:null}:{error:null,data:{id:"${id}",status:"claimed",amount:5750}}}};
     }
     if(key!=="qa-counter-local")throw Error("Unexpected key");
     return {rpc:async(name,args)=>{s.calls.push({name,args,scope:"local-service"});return {error:null,data:s.manual?"manual_review":name.endsWith("share_qa")?"waiting_merchant":"paired_review_not_paid"}}};
   }`),
};
const aliases={
 "@/lib/supabase/bearer-auth":new URL("../../src/lib/supabase/bearer-auth.ts",import.meta.url).href,
 "@/lib/supabase/admin":new URL("../../src/lib/supabase/admin.ts",import.meta.url).href,
 "@/lib/counter-payment-share":new URL("../../src/lib/counter-payment-share.ts",import.meta.url).href,
 "@/lib/promoteurPaymentSms":new URL("../../src/lib/promoteurPaymentSms.ts",import.meta.url).href
};
const hooks=registerHooks({resolve(specifier,context,nextResolve){
 if(stub[specifier])return {url:stub[specifier],shortCircuit:true};
 if(aliases[specifier])return nextResolve(aliases[specifier],context);
 return nextResolve(specifier,context);
}});
try{
 const {POST}=await import("../../src/app/api/client/paiements/comptoir/share/route.ts");
 const request=(token,body)=>new Request("http://127.0.0.1/api/client/paiements/comptoir/share",{method:"POST",headers:{"Content-Type":"application/json",...(token?{Authorization:"Bearer "+token}:{})},body:JSON.stringify(body)});
 const sms="Paiement de Pharmacie fictive réussi par 237600000001 confirmé. ID transaction: QROM123456, montant: 5750 FCFA";
 const share={intentId:id,action:"share",consent:true,channel:"orange_money",smsText:sms};
 assert.equal((await POST(request(null,share))).status,401);
 assert.equal((await POST(request("fixture-outsider",share))).status,403);
 assert.equal((await POST(request("fixture-client",{...share,consent:false}))).status,400);
 assert.equal((await POST(request("fixture-client",{...share,smsText:"not a payment"}))).status,422);
 assert.equal(state.calls.filter(c=>c.scope==="local-service").length,0);
 const result=await POST(request("fixture-client",share));
 assert.equal(result.status,202);
 assert.equal((await result.json()).status,"waiting_merchant");
 const call=state.calls.find(c=>c.name==="naxa_counter_qr_share_qa");
 assert.equal(call.scope,"local-service");
 assert.equal(call.args.p_intent,id);assert.equal(call.args.p_client,client);
 assert.equal(call.args.p_debit.direction,"payer_debit");
 assert.equal(call.args.p_debit.amount,5750);
 assert.equal(call.args.p_debit.reference,"qrom123456");
 assert.equal(call.args.p_debit.source,"authenticated_voluntary_sms_share");
 assert.match(call.args.p_debit.sha256,/^[a-f0-9]{64}$/);
 assert.equal("smsText" in call.args,false);
 const refresh=await POST(request("fixture-actor",{intentId:id,action:"refresh"}));
 assert.equal(refresh.status,200);
 assert.equal((await refresh.json()).status,"paired_review_not_paid");
 const checked=state.calls.find(c=>c.name==="naxa_counter_qr_refresh_qa");
 assert.equal(checked.args.p_actor,actor);assert.equal(checked.args.p_intent,id);
 state.manual=true;
 assert.equal((await POST(request("fixture-client",share))).status,409);
 console.log("COUNTER_CLIENT_ROUTE_BEARER_CONSENT_SHARED_PARSER_AND_SCOPE_PASS_SYNTHETIC_ONLY");
} finally { hooks?.deregister(); delete globalThis.__counterRouteFixture; }
