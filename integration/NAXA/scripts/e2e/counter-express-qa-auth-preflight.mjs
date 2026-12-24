// Real Replay-2 hosted Auth/REST preflight; no payment or intent is created.
import assert from "node:assert/strict";
import {createClient} from "@supabase/supabase-js";
const ref="pwfftcsjyeibxxqhwysw",url="https://"+ref+".supabase.co",marker="counter-express-20261222";
const env=process.env,anon=env.NAXA_COUNTER_QA_ANON,service=env.NAXA_COUNTER_QA_SERVICE_KEY;
if(env.NAXA_COUNTER_QA_PROJECT_REF!==ref||env.NAXA_COUNTER_QA_URL!==url||!anon||!service||anon===service)throw Error("REPLAY2_ONLY");
function checkKey(key,role){
 if(key.includes(".")){const p=JSON.parse(Buffer.from(key.split(".")[1],"base64url"));if(p.ref!==ref||p.role!==role)throw Error("QA key claims refused")}
 else if(!key.startsWith(role==="anon"?"sb_publishable_":"sb_secret_"))throw Error("QA key format refused");
}
checkKey(anon,"anon");checkKey(service,"service_role");
const auth={persistSession:false,autoRefreshToken:false,detectSessionInUrl:false};
const admin=createClient(url,service,{auth,...(service.startsWith("sb_secret_")?{global:{fetch:(input,init)=>{
 const headers=new Headers(init?.headers);headers.delete("Authorization");headers.set("apikey",service);return fetch(input,{...init,headers,redirect:"error"});
}}}:{})});
const anonymous=createClient(url,anon,{auth});
const ids={cashier:"22ce0000-0000-4000-8000-000000000001",client:"22ce0000-0000-4000-8000-000000000002",outsider:"22ce0000-0000-4000-8000-000000000003"};
const emails={cashier:"counter-cashier-20261222@example.invalid",client:"counter-client-20261222@example.invalid",outsider:"counter-outsider-20261222@example.invalid"};
const moneySales=["22ce0000-0000-4000-8000-000000000041","22ce0000-0000-4000-8000-000000000042"];
const sessions=[];
async function rpc(db,name,params={}){const x=await db.rpc(name,params);if(x.error)throw Error("QA RPC "+name+" failed ["+x.error.code+"]");return x.data}
async function denied(db,name,params={}){const x=await db.rpc(name,params);assert.ok(x.error,"Unprivileged RPC unexpectedly accepted");}
async function login(label){
 const uid=ids[label],email=emails[label];
 const current=await admin.auth.admin.getUserById(uid);
 if(current.error||current.data?.user?.id!==uid||current.data.user.email!==email||!current.data.user.email_confirmed_at)throw Error("Only existing synthetic confirmed account is allowed: "+label);
 const generated=await admin.auth.admin.generateLink({type:"magiclink",email});
 if(generated.error||generated.data?.user?.id!==uid||!generated.data?.properties?.hashed_token)throw Error("Synthetic magiclink generation denied: "+label);
 const db=createClient(url,anon,{auth});
 const verified=await db.auth.verifyOtp({token_hash:generated.data.properties.hashed_token,type:"email"});
 if(verified.error||verified.data?.user?.id!==uid||!verified.data.session)throw Error("Synthetic hosted auth verify failed: "+label);
 sessions.push(db);
 const revalidated=await db.auth.getUser(verified.data.session.access_token);
 if(revalidated.error||revalidated.data?.user?.id!==uid)throw Error("Synthetic Auth bearer readback denied: "+label);
 return db;
}
async function verifyUnmodified(){
 const sales=await admin.from("ventes").select("id,statut,total_net,client_id").in("id",moneySales);
 if(sales.error)throw Error("QA draft readback failed ["+sales.error.code+"]");
 assert.equal(sales.data.length,2);
 assert.ok(sales.data.every(r=>r.statut==="brouillon"&&Number(r.total_net)===5750&&r.client_id===null));
 const pay=await admin.from("vente_paiements").select("id",{head:true,count:"exact"}).in("vente_id",moneySales);
 if(pay.error)throw Error("QA payment count failed ["+pay.error.code+"]");assert.equal(pay.count,0);
 const stocks=await admin.from("stocks").select("quantite").eq("pharmacie_id","22ce0000-0000-4000-8000-000000000010").eq("produit_id","22ce0000-0000-4000-8000-000000000030");
 if(stocks.error)throw Error("QA stock readback failed ["+stocks.error.code+"]");assert.equal(stocks.data.reduce((s,r)=>s+Number(r.quantite),0),8);
}
try{
 const identity=await rpc(admin,"naxa_counter_qa_environment_identity");assert.deepEqual(identity,{marker,project_ref:ref,synthetic_only:true});
 const manifest=await rpc(admin,"naxa_counter_qa_fixture_manifest");
 assert.equal(manifest.marker,marker);assert.equal(manifest.project_ref,ref);assert.equal(manifest.synthetic_only,true);
 for(const label of Object.keys(ids)){assert.equal(manifest[label+"_id"],ids[label]);assert.equal(manifest[label+"_email"],emails[label]);}
 assert.deepEqual(manifest.sales.map(x=>x.sale_id).sort(),[...moneySales].sort());
 assert.equal(manifest.merchant_name,"QA MARCHAND FICTIF");assert.equal(manifest.merchant_phone,"237600000099");
 await verifyUnmodified();
 await denied(anonymous,"naxa_counter_qa_environment_identity");await denied(anonymous,"naxa_counter_qa_fixture_manifest");
 const cashier=await login("cashier"),client=await login("client"),outsider=await login("outsider");
 console.log("REPLAY2_REAL_AUTH_THREE_SYNTHETIC_ACCOUNTS_PASS_NO_EMAIL");
 for(const db of [cashier,client,outsider]){await denied(db,"naxa_counter_qa_environment_identity");await denied(db,"naxa_counter_qa_fixture_manifest");}
 for(const sale of moneySales){
   const exact=await rpc(cashier,"vente_ticket",{p_vente:sale});
   assert.ok(Array.isArray(exact)&&exact.length>0&&exact.every(row=>row.vente_id===sale&&row.statut==="brouillon"&&Number(row.total_net)===5750));
   const foreign=await outsider.rpc("vente_ticket",{p_vente:sale});assert.ok(foreign.error||(Array.isArray(foreign.data)&&foreign.data.length===0));
   const anonymousTicket=await anonymous.rpc("vente_ticket",{p_vente:sale});assert.ok(anonymousTicket.error||(Array.isArray(anonymousTicket.data)&&anonymousTicket.data.length===0));
   await denied(client,"naxa_counter_qr_share_qa",{p_intent:sale,p_client:ids.client,p_debit:{}}); // sale ID is never an intent
   await denied(outsider,"naxa_counter_qr_refresh_qa",{p_intent:sale,p_actor:ids.outsider});
 }
 await verifyUnmodified();
 console.log("REPLAY2_REAL_REST_AUTH_RLS_TICKET_REFUSALS_AND_UNCHANGED_STOCK_PASS");
} catch(e){console.error("REPLAY2_PREFLIGHT_FAILED",String(e?.message??"unexpected").slice(0,500));process.exitCode=1;}
finally{
 const revoked=await Promise.allSettled(sessions.map(db=>db.auth.signOut({scope:"global"})));
 if(revoked.some(x=>x.status!=="fulfilled"||x.value.error)){console.error("REPLAY2_SYNTHETIC_SESSION_REVOKE_FAILED");process.exitCode=1;}
 else if(sessions.length)console.log("REPLAY2_SYNTHETIC_SESSIONS_REVOKED");
 console.log("NO_PAYMENT_NO_INTENT_NO_MAIL_NO_WORKER_DEPLOY");
}
