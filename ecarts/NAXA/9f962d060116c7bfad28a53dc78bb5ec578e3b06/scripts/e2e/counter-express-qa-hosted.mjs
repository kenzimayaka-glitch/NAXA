// Explicit, isolated hosted QA only. Real HTTPS, Auth and RLS; no real payment.
import assert from "node:assert/strict";
import {createClient} from "@supabase/supabase-js";
import {createHash,createHmac,randomBytes} from "node:crypto";
import {parsePromoteurPaymentSms,isPayerSmsEligibleForAutomaticMatch} from "../../src/lib/promoteurPaymentSms.ts";
function requireEnv(k){const v=process.env[k];if(!v)throw Error("Missing approved QA input: "+k);return v}
const ref=requireEnv("NAXA_COUNTER_QA_PROJECT_REF"),url=requireEnv("NAXA_COUNTER_QA_URL"),anon=requireEnv("NAXA_COUNTER_QA_ANON"),service=requireEnv("NAXA_COUNTER_QA_SERVICE_KEY"),
 origin=requireEnv("NAXA_COUNTER_QA_WORKER_URL"),gate=requireEnv("NAXA_COUNTER_QA_GATE");
assert.match(ref,/^[a-z]{20}$/);assert.notEqual(ref,"eouwtuusnsuxaejsxknf");assert.equal(ref,"pwfftcsjyeibxxqhwysw");
assert.equal(url,"https://"+ref+".supabase.co");
assert.equal(origin,"https://naxa-counter-express-qa-20261222.naxa-home.workers.dev");
assert.notEqual(service,anon);assert.ok(gate.length>=48);
const marker="counter-express-20261222";
const auth={persistSession:false,autoRefreshToken:false,detectSessionInUrl:false};
const admin=createClient(url,service,{auth,...(service.startsWith("sb_secret_")?{global:{fetch:(input,init)=>{const headers=new Headers(init?.headers);headers.delete("Authorization");headers.set("apikey",service);return fetch(input,{...init,headers,redirect:"error"})}}}:{})});
async function rpc(db,name,params={}){const x=await db.rpc(name,params);if(x.error)throw Error("QA RPC failed: "+name+" ["+x.error.code+"]");return x.data}
async function denied(db,name,params){const x=await db.rpc(name,params);assert.ok(x.error||x.data===false||x.data===null)}
async function login(label,id){
 const allowed={CASHIER:"22ce0000-0000-4000-8000-000000000001",CLIENT:"22ce0000-0000-4000-8000-000000000002",OUTSIDER:"22ce0000-0000-4000-8000-000000000003"};
 if(allowed[label]!==id)throw Error("Synthetic QA user not allowlisted");
 const current=await admin.auth.admin.getUserById(id);
 const email=current.data?.user?.email;
 if(current.error||current.data?.user?.id!==id||typeof email!=="string"||!email.endsWith(".invalid")||!current.data.user.email_confirmed_at)throw Error("Synthetic QA email not verified");
 // generateLink returns an OTP without sending any email. Never log it.
 const generated=await admin.auth.admin.generateLink({type:"magiclink",email});
 if(generated.error||generated.data?.user?.id!==id||!generated.data?.properties?.hashed_token)throw Error("Synthetic QA magiclink generation failed");
 const c=createClient(url,anon,{auth});
 const verified=await c.auth.verifyOtp({token_hash:generated.data.properties.hashed_token,type:"email"});
 if(verified.error||verified.data?.user?.id!==id||!verified.data.session)throw Error("Synthetic QA Auth verification failed");
 return {db:c,id,token:verified.data.session.access_token};
}
function signed(path,body,user=null,options={}){
 const payload=JSON.stringify(body);
 const bearer=user?"Bearer "+user.token:"";
 const ts=String(options.ts??Math.floor(Date.now()/1000));
 const nonce=options.nonce??randomBytes(16).toString("hex");
 const hash=v=>createHash("sha256").update(v).digest("hex");
 const mac=createHmac("sha256",gate).update([ts,nonce,"POST",path,hash(payload),hash(bearer)].join("\n")).digest("hex");
 const headers={"Content-Type":"application/json",...(bearer?{Authorization:bearer}:{}),...(options.unsigned?{}:{"X-Naxa-Counter-QA-Time":ts,"X-Naxa-Counter-QA-Nonce":nonce,"X-Naxa-Counter-QA-Signature":options.wrong?"0".repeat(64):mac})};
 return {method:"POST",headers,body:options.tamper?payload+" ":payload,redirect:"manual"};
}
const version="counter-express-hmac-v5";
const sourced=r=>r.headers.get("x-naxa-qa-version")===version;
async function rawRequest(path,params){return fetch(origin+path,{...params,signal:AbortSignal.timeout(20000)})}
async function request(path,params){const r=await rawRequest(path,params);if(!sourced(r)){console.log("QA_EDGE_RESPONSE_NOT_FROM_CANDIDATE",{http:r.status});throw Error("Unproven Worker response provenance; stop before retrying business mutation.");}return r;}
async function post(path,body,user=null,options={}){return request(path,signed(path,body,user,options))}
const hash=s=>createHash("sha256").update(s).digest("hex");
const markerDb=await rpc(admin,"naxa_counter_qa_environment_identity");
assert.deepEqual(markerDb,{marker,project_ref:ref,synthetic_only:true});
const probe="/__qa/counter/identity";
const pause=ms=>new Promise(r=>setTimeout(r,ms));
let stable=0;
// Route activation can propagate across the network. Generic 403/404 never
// qualifies: wait for three consecutive exact-version Worker refusals.
for(let attempt=1;attempt<=15&&stable<3;attempt++){
 const r=await rawRequest(probe,signed(probe,{},null,{unsigned:true}));
 const ours=sourced(r);
 let exact=false;if(ours&&r.status===403){try{exact=(await r.json()).error==="Denied"}catch{}}
 stable=exact?stable+1:0;
 console.log("QA_EDGE_READINESS",{attempt,http:r.status,workerVersion:ours,stable});
 if(stable<3)await pause(2500);
}
if(stable!==3)throw Error("Worker provenance not stable after bounded nonmutating probes");
async function proveNegative(options){
 for(let attempt=1;attempt<=3;attempt++){
  const r=await rawRequest(probe,signed(probe,{},null,options));
  if(sourced(r)){assert.equal(r.status,403);assert.equal((await r.json()).error,"Denied");return}
  console.log("QA_NEGATIVE_EDGE_PROPAGATION",{attempt,http:r.status});if(attempt<3)await pause(2000);
 }throw Error("Negative response never reached exact Worker version");
}
await proveNegative({unsigned:true});
await proveNegative({wrong:true});
await proveNegative({tamper:true});
await proveNegative({ts:Math.floor(Date.now()/1000)-120});
console.log("QA_EXACT_VERSION_NEGATIVE_GATE_PROVEN");
const once=signed(probe,{});
const ident=await rawRequest(probe,once);
if(!sourced(ident)){console.log("QA_SIGNED_EDGE_NOT_FROM_CANDIDATE",{http:ident.status});throw Error("Signed identity did not reach exact Worker");}
if(ident.status!==200){let detail={};try{const r=await ident.clone().json(); detail={stage:["body","marker_http","marker_decode","nonce_http","nonce_decode","application_route"].includes(r.stage)?r.stage:"unknown",upstream_status:Number.isInteger(r.upstream_status)?r.upstream_status:null,error:["QA unavailable","QA database not verified","QA nonce verification unavailable","QA not configured"].includes(r.error)?r.error:"unknown",failure:r.failure?{name:["TypeError","Error","DOMException","TimeoutError","AbortError","other"].includes(r.failure.name)?r.failure.name:"unknown",kind:["wrong_request_io","request_context","illegal_invocation","dns","tls","timeout","network","cpu","redirect","invalid_argument","header","url","fetch_load","internal","other"].includes(r.failure.kind)?r.failure.kind:"unknown",code:/^[A-Z0-9_]{2,32}$/.test(r.failure.code??"")?r.failure.code:null}:null};}catch{}console.log("QA_SIGNED_PROBE_DIAGNOSTIC",JSON.stringify({http:ident.status,...detail}));}
assert.equal(ident.status,200);
const identity=await ident.json();assert.equal(identity.marker,marker);assert.equal(identity.project_ref,ref);assert.equal(identity.candidate,"a6c6f211e3002aeddffdcc44b20bee2ae9ff1904");assert.equal(identity.mode,"signed-window-no-access");
assert.equal((await request(probe,once)).status,409);
console.log("HOSTED_QA_HMAC_MISSING_WRONG_TAMPER_STALE_REFUSED_AND_NONCE_REPLAY_REFUSED");
const deniedRoute=await post("/api/cron/validite",{});assert.equal(deniedRoute.status,404);
const unauthenticated=await post("/api/client/paiements/comptoir/share",{});assert.equal(unauthenticated.status,401);
const manifest=await rpc(admin,"naxa_counter_qa_fixture_manifest");
assert.equal(manifest.marker,marker);assert.equal(manifest.project_ref,ref);assert.equal(manifest.synthetic_only,true);
assert.equal(manifest.cashier_email,"counter-cashier-20261222@example.invalid");assert.equal(manifest.client_email,"counter-client-20261222@example.invalid");assert.equal(manifest.outsider_email,"counter-outsider-20261222@example.invalid");assert.equal(manifest.merchant_name,"QA MARCHAND FICTIF");assert.equal(manifest.merchant_phone,"237600000099");
const sessions=[];
try {
 const cashier=await login("CASHIER",manifest.cashier_id);sessions.push(cashier);
 const client=await login("CLIENT",manifest.client_id);sessions.push(client);
 const outsider=await login("OUTSIDER",manifest.outsider_id);sessions.push(outsider);
 assert.equal(new Set([cashier.id,client.id,outsider.id]).size,3);
 await denied(client.db,"naxa_counter_qa_environment_identity",{});
 await denied(client.db,"naxa_counter_qa_claim_http_nonce",{p_nonce:randomBytes(16).toString("hex"),p_ts:Math.floor(Date.now()/1000)});
const sales=manifest.sales;assert.ok(Array.isArray(sales)&&sales.length===2);assert.equal(new Set(sales.map(x=>x.sale_id)).size,2);
for(const row of sales){
 const {sale_id:sale,channel,pharmacie_id:pharmacy,device_id:device,product_id:product}=row;
 assert.ok(["orange_money","mtn_momo"].includes(channel));
 const check=async()=>{
   const res=await admin.from("stocks").select("quantite").eq("pharmacie_id",pharmacy).eq("produit_id",product);
   if(res.error)throw Error("Synthetic stock readback failed ["+res.error.code+"]");assert.ok(res.data.length>0);return res.data.reduce((s,x)=>s+Number(x.quantite),0);
 };
 const count=async()=>{const r=await admin.from("vente_paiements").select("id",{head:true,count:"exact"}).eq("vente_id",sale);if(r.error)throw Error("Synthetic payment count failed ["+r.error.code+"]");return r.count};
 const before=await check();assert.ok(before>0);assert.equal(await count(),0);
 const endpoint="/api/client/paiements/comptoir/share";
 let id,start,tx,date,receiver,credit,result;
 const existing=await admin.from("naxa_counter_sms_intents_qa").select("id,sale_id,channel,client_id,cashier_id,amount,claimed_at,payer_started_at,debit_proof,expires_at,settled_at,cancelled_at,operator_reference,review_status").eq("sale_id",sale).maybeSingle();
 if(existing.error)throw Error("Synthetic intent readback failed ["+existing.error.code+"]");
 if(existing.data){
   const i=existing.data;assert.equal(channel,"mtn_momo");assert.equal(sale,"22ce0000-0000-4000-8000-000000000041");assert.equal(i.id,"10f1d8d2-df59-4276-98be-1dad42b8e8b2");assert.equal(i.client_id,client.id);assert.equal(i.cashier_id,cashier.id);assert.equal(Number(i.amount),5750);assert.ok(i.claimed_at&&i.payer_started_at&&i.debit_proof&&!i.settled_at&&!i.cancelled_at&&!i.operator_reference);assert.equal(i.review_status,"prepared");
   assert.equal(i.debit_proof.reference,"qaexpress20261222mtnhttp3a3442c8");assert.equal(i.debit_proof.sha256,"0aa90d609e0d79ec25bda256ec2db8552caee8caa5271808df4454103b40bef3");assert.ok(Date.parse(i.expires_at)>Date.now()+30000,"Existing synthetic intent expired or insufficient time; no mutation");
   assert.equal(before,8);id=i.id;start={p_intent:id};tx=i.debit_proof.reference.toUpperCase();date=new Date(Date.parse(i.debit_proof.occurredAt)+3600000).toISOString().slice(0,19).replace("T"," ");
   const recovered=await rpc(cashier.db,"naxa_counter_qr_recover_qa",{p_sale:sale});assert.equal(recovered.id,id);assert.equal(recovered.status,"waiting_merchant");await denied(outsider.db,"naxa_counter_qr_status_qa",start);
   const absent=await admin.from("naxa_payment_evidence_intake").select("id",{head:true,count:"exact"}).eq("workspace_id",pharmacy).eq("transaction_reference",tx.toLowerCase());if(absent.error)throw Error("Synthetic credit preflight failed ["+absent.error.code+"]");assert.equal(absent.count,0);
   receiver=`Vous avez reçu 5750 XAF de Client fictif (237600000002) sur votre compte Mobile Money à ${date}. Identifiant de transaction financière : ${tx}`;
   credit=parsePromoteurPaymentSms(receiver,channel,"MobileMoney");assert.equal(credit?.direction,"merchant_credit");assert.equal(credit.success,true);assert.equal(credit.amount,5750);assert.equal(credit.reference,tx.toLowerCase());assert.equal(credit.payerNumber?.slice(-9),"600000002");if(channel==="orange_money")assert.equal(credit.merchantNumber?.slice(-9),"600000099");else assert.ok(credit.merchantNumber==null||credit.merchantNumber.slice(-9)==="600000099");
   console.log("QA_RESUME_EXACT_MTN_ALREADY_SHARED_NO_NEW_INTENT_NO_START_NO_DEBIT_REPLAY");
 }else{
   assert.equal(channel,"orange_money");assert.equal(sale,"22ce0000-0000-4000-8000-000000000042");
 tx=(channel==="mtn_momo"?"QAEXPRESS20261222MTNHTTP":"QAEXPRESS20261222OMHTTP")+randomBytes(4).toString("hex").toUpperCase();
 date=new Date(Date.now()+3600000).toISOString().slice(0,19).replace("T"," ");
 const payer=channel==="mtn_momo"?`Votre paiement de 5750 XAF à QA MARCHAND FICTIF (237600000099) a été finalisé à ${date}. Identifiant de transaction financière : ${tx}`:`Paiement de QA MARCHAND FICTIF réussi par 237600000002 confirmé. ID transaction: ${tx}, montant: 5750 FCFA`;
 receiver=channel==="mtn_momo"?`Vous avez reçu 5750 XAF de Client fictif (237600000002) sur votre compte Mobile Money à ${date}. Identifiant de transaction financière : ${tx}`:`Payment de 237600000099 QA MARCHAND FICTIF par 237600000002 Client fictif réussi. Informations détaillées: ID transaction: ${tx}, Montant transaction: 5750 FCFA`;
 const sender=channel==="mtn_momo"?"MobileMoney":"OrangeMoney";
 const debit=parsePromoteurPaymentSms(payer,channel,sender);credit=parsePromoteurPaymentSms(receiver,channel,sender);
 assert.ok(isPayerSmsEligibleForAutomaticMatch(debit));assert.equal(credit?.direction,"merchant_credit");assert.equal(credit.success,true);assert.equal(credit.amount,5750);assert.equal(credit.reference,tx.toLowerCase());assert.equal(credit.payerNumber?.slice(-9),"600000002");if(channel==="orange_money")assert.equal(credit.merchantNumber?.slice(-9),"600000099");else assert.ok(credit.merchantNumber==null||credit.merchantNumber.slice(-9)==="600000099");

const token=randomBytes(32).toString("hex");
 const quote=await rpc(cashier.db,"naxa_counter_qr_prepare_qa",{p_sale:sale,p_channel:channel,p_token:token});
 assert.equal(quote.sale_id,sale);assert.equal(quote.amount,5750);assert.ok(quote.merchant_code==null);id=quote.id;
 await denied(client.db,"naxa_counter_qr_claim_qa",{p_token:token,p_consent:false});
 const claim=await rpc(client.db,"naxa_counter_qr_claim_qa",{p_token:token,p_consent:true});assert.equal(claim.id,id);assert.equal(claim.amount,5750);assert.equal(claim.may_initiate_payment,true);
 await denied(outsider.db,"naxa_counter_qr_status_qa",{p_intent:id});
 await denied(outsider.db,"naxa_counter_qr_claim_qa",{p_token:token,p_consent:true});
 await denied(outsider.db,"naxa_counter_qr_start_qa",{p_intent:id});
 start={p_intent:id};assert.equal(await rpc(client.db,"naxa_counter_qr_start_qa",start),true);assert.equal(await rpc(client.db,"naxa_counter_qr_start_qa",start),false);
 assert.equal((await rpc(client.db,"naxa_counter_qr_status_qa",start)).status,"payment_started");
 await denied(cashier.db,"naxa_counter_qr_finalize_qa",start);assert.equal(await count(),0);

 const share={intentId:id,action:"share",consent:true,channel,smsText:payer};

 assert.equal((await post(endpoint,share,outsider)).status,403);
 assert.equal((await post(endpoint,{...share,consent:false},client)).status,400);
 assert.equal((await post(endpoint,{...share,smsText:"not payment"},client)).status,422);
 await denied(client.db,"naxa_counter_qr_share_qa",{p_intent:id,p_client:client.id,p_debit:debit});
 result=await post(endpoint,share,client);assert.equal(result.status,202);assert.equal((await result.json()).status,"waiting_merchant");
 result=await post(endpoint,share,client);assert.equal(result.status,202);assert.equal((await result.json()).status,"waiting_merchant");
 assert.equal(await count(),0);assert.equal(await check(),before);
 
 }
 // Synthetic merchant proof inserted only in the specifically attested QA project and fixture.
 const inserted=await admin.from("naxa_payment_evidence_intake").insert({device_id:device,actor_id:cashier.id,workspace_type:"pharmacie",workspace_id:pharmacy,canal:channel,source_type:"sms_receiver",direction:"merchant_credit",success:true,amount:5750,transaction_reference:credit.reference,source_payload_sha256:hash(receiver),match_status:"manual_review",payer_number_tail:credit.payerNumber?.slice(-9)??null,merchant_number_tail:credit.merchantNumber?.slice(-9)??null,received_at:new Date().toISOString()});
 if(inserted.error)throw Error("Synthetic merchant proof insertion denied ["+inserted.error.code+"]");
 result=await post(endpoint,{intentId:id,action:"refresh"},cashier);assert.equal(result.status,200);assert.equal((await result.json()).status,"paired_review_not_paid");
 assert.equal(await count(),0);
 const settlement=await rpc(cashier.db,"naxa_counter_qr_finalize_qa",start);assert.ok(settlement);
 assert.equal(await rpc(cashier.db,"naxa_counter_qr_finalize_qa",start),settlement);
 assert.equal(await count(),1);assert.equal(await check(),before-1);
 const ticket=await rpc(cashier.db,"vente_ticket",{p_vente:sale});
 assert.ok(Array.isArray(ticket)&&ticket.length>0);for(const t of ticket){assert.equal(t.statut,"payee");assert.equal(Number(t.total_net),5750);assert.equal(t.mode_paiement,channel);assert.equal(t.paiement_ref,tx.replace(/[^A-Za-z0-9]/g,"").toUpperCase())}
 assert.equal((await rpc(cashier.db,"naxa_counter_qr_status_qa",start)).status,"settled");
 console.log("HOSTED_COUNTER_SYNTHETIC_"+channel.toUpperCase()+"_AUTH_SHARE_NO_DOUBLE_PAYMENT_STOCK_RECEIPT_PASS");
}
console.log("HOSTED_QA_HMAC_WINDOW_AND_TWO_CHANNELS_PASS; NO_REAL_PAYMENT; NO_PROVIDER_API; NO PRODUCTION");
} finally { const revoked=await Promise.allSettled(sessions.map(s=>s.db.auth.signOut({scope:"global"}))); if(revoked.some(r=>r.status!=="fulfilled"||r.value.error))throw Error("One or more synthetic Auth session revocations failed"); console.log("QA_FIXTURE_AUTH_SESSIONS_REVOKED; IMMUTABLE_LEDGER_RETAINED_FOR_AUDIT"); }
