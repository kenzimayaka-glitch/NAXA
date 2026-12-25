// Targeted subset of FAMILLE-NAXA 06d76350 scripts/widemeet/replay.mjs.
// Synthetic users and actual GoTrue, PostgREST and Deno. No hosted endpoints or payment.
import assert from "node:assert/strict";
import {randomUUID,randomBytes} from "node:crypto";
import {spawn} from "node:child_process";
const base=process.env.SUPABASE_URL,service=process.env.SUPABASE_SERVICE_ROLE_KEY,anon=process.env.SUPABASE_ANON_KEY;
assert.equal(base,"http://127.0.0.1:54321");assert.ok(service&&anon);
const wait=ms=>new Promise(r=>setTimeout(r,ms));
const children=[];
const pass=s=>console.log("PASS "+s);
async function json(url,body,token=service,key=service,method="POST"){
 const r=await fetch(url,{method,headers:{apikey:key,Authorization:"Bearer "+token,"Content-Type":"application/json",Prefer:"return=representation"},...(body===undefined?{}:{body:JSON.stringify(body)})});
 const data=await r.json().catch(()=>null);return {status:r.status,data};
}
async function success(url,body,token=service,key=service,method="POST"){
 const r=await json(url,body,token,key,method);assert.ok(r.status>=200&&r.status<300,"HTTP "+r.status+" at "+new URL(url).pathname);return r.data;
}
const rest=(table,body)=>success(base+"/rest/v1/"+table,body);
async function createWorkspace(name){
 const [w]=await rest("wm_workspaces",{kind:"enterprise",name});await rest("wm_room_entitlements",{workspace_id:w.id,plan:"premium",valid_until:new Date(Date.now()+7200000).toISOString(),enabled:true});return w.id;
}
async function fixture(w,role){
 const email="wm-replay-"+randomUUID()+"@example.test",password="Qa7!"+randomBytes(18).toString("hex"),login="WM-"+randomBytes(8).toString("hex").toUpperCase();
 const user=await success(base+"/auth/v1/admin/users",{email,password,email_confirm:true,app_metadata:{app_code:"widemeet"}});
 const [a]=await rest("wm_accounts",{auth_user_id:user.id,login_id:login,auth_alias:email,display_name:"Replay "+role});
 await rest("wm_memberships",{account_id:a.id,workspace_id:w,role});return{id:a.id,login,password};
}
async function launch(file,port){
 const child=spawn("deno",["run","--allow-env","--allow-net=127.0.0.1:54321,0.0.0.0:"+port+",127.0.0.1:"+port,file],{stdio:["ignore","ignore","inherit"]});children.push(child);
 for(let i=0;i<60;i++){try{if((await fetch("http://127.0.0.1:"+port,{method:"OPTIONS"})).ok)return;}catch{}if(child.exitCode!==null)break;await wait(250)}
 throw Error("GATEWAY_START_FAILED_"+port);
}
const auth="http://127.0.0.1:8000";
const request=(url,body,token)=>json(url,{...body,app_id:"WIDEMEET"},token??anon,anon);
async function ok(url,body,token){const r=await request(url,body,token);assert.ok(r.status>=200&&r.status<300,"HTTP "+r.status+" "+new URL(url).pathname+" "+String(r.data?.error??""));return r.data}
async function login(f){return ok(auth+"/login",{identifier:f.login,password:f.password,installation_id:randomUUID(),platform:"web"});}
try{
 const w=await createWorkspace("Replay A"),other=await createWorkspace("Replay B");
 const h=await fixture(w,"promoteur"),g=await fixture(w,"staff"),o=await fixture(other,"promoteur");
 const suite=process.env.WM_REPLAY_SUITE??"centers";
 assert.ok(["centers","enterprise","media"].includes(suite));
 process.env.WM_DIRECT_CALL_SIGNAL_QUALIFIED="true";
 if(suite==="enterprise") Object.assign(process.env,{
   WM_BILLING_TEST:"true", WM_CHAT_MEDIA_QUALIFIED:"true", WM_SUPPORT_QUALIFIED:"true",
   WM_NOTICES_QUALIFIED:"true", WM_MINUTES_QUALIFIED:"true", WM_REPORTS_QUALIFIED:"true",
   WM_SUPPORT_MEDIA_QUALIFIED:"false",
 });
 await launch("supabase/functions/widemeet-auth/index.ts",8000);
 const hs=await login(h),gs=await login(g),os=await login(o);
 assert.equal(hs.member_id,h.id);assert.equal(gs.member_id,g.id);assert.equal(os.active_workspace_id,other);
 if(suite==="media"){
   const {directMedia}=await import("./direct-media-replay.mjs");
   await directMedia({auth,base,service,request,ok,login,pass,h,g,hs,gs,os});
 }else if(suite==="enterprise"){
   const {enterprise}=await import("./enterprise-replay.mjs");
   await enterprise({auth,base,anon,service,rest,success,createWorkspace,fixture,
     request,ok,login,pass,launch,h,g,o,hs,gs,os,other});
 }else{
 const centerReq=(token,action,data={})=>request(auth+"/identity",{action:"center-"+action,data},token);
 const centerOk=(token,action,data={})=>ok(auth+"/identity",{action:"center-"+action,data},token);
 const privateData={peer_id:g.id,message_id:randomUUID(),body:"Synthetic private workspace message"};
 assert.ok((await centerOk(hs.access_token,"contacts",{query:"staff"})).items.some(x=>x.member_id===g.id));
 assert.deepEqual((await centerOk(hs.access_token,"contacts",{query:"not present"})).items,[]);
 assert.equal((await centerReq(hs.access_token,"contacts",{query:"x".repeat(101)})).status,403);
 // V2-02.4: presence is private by default, opt-in is tenant/member scoped and the server owns the TTL.
 const wmOnline=async(token,id,onlineOnly=false)=>(await centerOk(token,"contacts",{online_only:onlineOnly})).items.find(x=>x.member_id===id);
 assert.equal((await centerOk(gs.access_token,"presence",{})).visible,false);
 assert.equal((await centerOk(gs.access_token,"presence-beat",{})).visible,false);
 assert.equal((await wmOnline(hs.access_token,g.id)).online,false);
 assert.equal(await wmOnline(hs.access_token,g.id,true),undefined);
 assert.equal((await centerReq(gs.access_token,"presence-save",{visible:true,member_id:h.id})).status,403);
 assert.equal((await centerReq(hs.access_token,"contacts",{online_only:"true"})).status,403);
 assert.equal((await centerOk(gs.access_token,"presence-save",{visible:true})).visible,true);
 const wmVisibleContact=await wmOnline(hs.access_token,g.id,true);
 assert.equal(wmVisibleContact.online,true);assert.equal("presence_at" in wmVisibleContact,false);assert.equal("presence_visible" in wmVisibleContact,false);
 assert.equal(await wmOnline(os.access_token,g.id,true),undefined);
 // Only disposable service-role fixtures can age timestamps; avoid waiting 90 seconds or altering a production database.
 const wmPresenceSecond=await login(g);
 assert.equal((await centerOk(wmPresenceSecond.access_token,"presence-beat",{})).visible,true);
 const wmAgePresence=async id=>success(base+"/rest/v1/wm_device_sessions?id=eq."+id,{presence_at:new Date(Date.now()-120000).toISOString()},service,service,"PATCH");
 await wmAgePresence(gs.device_id);assert.equal((await wmOnline(hs.access_token,g.id)).online,true);
 await wmAgePresence(wmPresenceSecond.device_id);assert.equal((await wmOnline(hs.access_token,g.id)).online,false);
 assert.equal((await centerOk(wmPresenceSecond.access_token,"presence-beat",{})).visible,true);
 assert.equal((await wmOnline(hs.access_token,g.id)).online,true);
 assert.equal((await request(auth+"/logout",{},wmPresenceSecond.access_token)).status,204);
 assert.equal((await centerReq(wmPresenceSecond.access_token,"presence-beat",{})).status,403);
 assert.equal((await wmOnline(hs.access_token,g.id)).online,false);
 assert.equal((await centerOk(gs.access_token,"presence-beat",{})).visible,true);
 assert.equal((await wmOnline(hs.access_token,g.id)).online,true);
 assert.equal((await centerOk(gs.access_token,"presence-save",{visible:false})).visible,false);
 assert.equal((await centerOk(gs.access_token,"presence-beat",{})).visible,false);
 assert.equal((await wmOnline(hs.access_token,g.id)).online,false);
 assert.equal(await wmOnline(hs.access_token,g.id,true),undefined);
 pass("V2 Edge presence opt-in, hidden heartbeat, server filter and tenant isolation");
 // V2-02.2: signaling lifecycle only; no media transport or device capture.
 {
 const callH=hs.access_token,callG=gs.access_token,callO=os.access_token;
 const directCall={call_id:randomUUID(),peer_id:g.id,kind:"video"},callId={call_id:directCall.call_id};
 assert.equal((await centerReq(callH,"call-request",{...directCall,peer_id:o.id})).status,403);
 assert.equal((await centerReq(callH,"call-request",{...directCall,peer_id:h.id})).status,403);
 assert.equal((await centerReq(callH,"call-request",{...directCall,kind:"screen"})).status,403);
 assert.equal((await centerReq(callH,"call-request",{...directCall,caller_id:g.id})).status,403);
 const signal=await centerOk(callH,"call-request",directCall);
 assert.equal(signal.state,"requested");assert.equal(signal.direction,"outgoing");assert.equal(signal.kind,"video");
 assert.deepEqual(await centerOk(callH,"call-request",directCall),signal);
 assert.equal((await centerReq(callH,"call-request",{...directCall,kind:"audio"})).status,403);
 assert.equal((await centerReq(callG,"call-request",{call_id:randomUUID(),peer_id:h.id,kind:"audio"})).status,403);
 assert.equal((await centerReq(callO,"call-read",callId)).status,403);
 assert.equal((await centerReq(callO,"call-accept",callId)).status,403);
 assert.deepEqual((await centerOk(callO,"call-list",{})).items,[]);
 assert.equal((await centerReq(callH,"call-accept",callId)).status,403);
 const incoming=(await centerOk(callG,"call-list",{})).items.find(x=>x.id===directCall.call_id);
 assert.equal(incoming.direction,"incoming");assert.equal(incoming.peer_id,h.id);assert.equal(incoming.state,"requested");
 for(const key of ["caller_session","callee_session","workspace_id","token","url"])assert.equal(key in incoming,false);
 assert.equal((await centerOk(callG,"call-accept",callId)).state,"accepted");
 assert.equal((await centerOk(callG,"call-accept",callId)).state,"accepted");
 assert.equal((await centerOk(callH,"call-read",callId)).state,"accepted");
 assert.equal((await centerReq(callH,"call-cancel",callId)).status,403);
 assert.equal((await centerOk(callG,"call-end",callId)).state,"ended");
 assert.equal((await centerOk(callG,"call-end",callId)).state,"ended");
 const declined={call_id:randomUUID(),peer_id:g.id,kind:"audio"};
 await centerOk(callH,"call-request",declined);assert.equal((await centerOk(callG,"call-decline",{call_id:declined.call_id})).state,"declined");
 const cancelled={call_id:randomUUID(),peer_id:g.id,kind:"audio"};
 await centerOk(callH,"call-request",cancelled);assert.equal((await centerOk(callH,"call-cancel",{call_id:cancelled.call_id})).state,"cancelled");
 const expired={call_id:randomUUID(),peer_id:g.id,kind:"audio"};
 await centerOk(callH,"call-request",expired);
 await success(base+"/rest/v1/wm_direct_calls?id=eq."+expired.call_id,{created_at:new Date(Date.now()-120000).toISOString(),deadline:new Date(Date.now()-60000).toISOString()},service,service,"PATCH");
 assert.equal((await centerOk(callG,"call-read",{call_id:expired.call_id})).state,"expired");
 assert.equal((await centerReq(callG,"call-accept",{call_id:expired.call_id})).status,403);
 assert.equal((await centerOk(callH,"call-list",{})).items.length,4);
 assert.ok((await json(base+"/rest/v1/wm_direct_calls",undefined,anon,anon,"GET")).status>=400);
 pass("V2 direct call signaling: scoped request, accept, decline, cancel, end, expiration and history; no media");
 }
 await centerOk(hs.access_token,"send",privateData);await centerOk(hs.access_token,"send",privateData);
 assert.equal((await centerReq(hs.access_token,"send",{...privateData,body:"changed"})).status,403);
 assert.equal((await centerReq(hs.access_token,"send",{...privateData,peer_id:o.id})).status,403);
 assert.equal((await centerReq(os.access_token,"thread",{peer_id:g.id})).status,403);
 assert.equal((await centerOk(gs.access_token,"thread",{peer_id:h.id})).items.length,1);
 assert.equal((await centerReq(hs.access_token,"seen",{peer_id:g.id,message_id:privateData.message_id})).status,403);
 await centerOk(gs.access_token,"seen",{peer_id:h.id,message_id:privateData.message_id});
 assert.ok((await centerOk(hs.access_token,"thread",{peer_id:g.id,query:"workspace"})).items[0].read_at);
 assert.deepEqual((await centerOk(gs.access_token,"thread",{peer_id:h.id,query:"not present"})).items,[]);
 assert.equal((await centerReq(gs.access_token,"statistics",{days:30})).status,403);
 const consolidated=await centerOk(hs.access_token,"statistics",{days:30});assert.equal(consolidated.scope,"enterprise");assert.ok(Number.isInteger(consolidated.polls_closed)&&consolidated.polls_closed>=0);assert.ok(Number.isInteger(consolidated.tasks_done)&&consolidated.tasks_done>=0);
 assert.equal((await centerReq(hs.access_token,"statistics",{days:999})).status,403);
 for(const period of ["daily","weekly","monthly","quarterly","yearly"]){const m=await centerOk(hs.access_token,"statistics",{period});assert.equal(m.period,period);assert.ok(Number.isSafeInteger(m.start_ms)&&m.start_ms<=m.end_ms);assert.ok(m.polls_effectively_closed>=m.polls_closed);}
 assert.equal((await centerReq(gs.access_token,"statistics",{period:"monthly"})).status,403);
 assert.equal((await centerReq(hs.access_token,"statistics",{period:"invalid"})).status,403);
 assert.equal((await centerReq(hs.access_token,"statistics",{period:"weekly",days:7})).status,403);
  // Regression: the real Edge router must reach the specialized, service-only periodic RPC.
  const periodicInitial=await centerOk(hs.access_token,"periodic-list");assert.equal(periodicInitial.timezone,"Africa/Douala");assert.equal(periodicInitial.scope,"enterprise");
  assert.equal((await centerReq(gs.access_token,"periodic-list")).status,403);
  assert.equal((await centerReq(gs.access_token,"periodic-save",{cadence:"weekly",enabled:true})).status,403);
  assert.equal((await centerReq(hs.access_token,"periodic-save",{cadence:"invalid",enabled:true})).status,403);
  assert.equal((await centerReq(hs.access_token,"periodic-save",{cadence:"weekly",enabled:"true"})).status,403);
  const periodicOn=await centerOk(hs.access_token,"periodic-save",{cadence:"weekly",enabled:true});assert.ok(periodicOn.preferences.some(p=>p.cadence==="weekly"&&p.enabled===true));
  const periodicOff=await centerOk(hs.access_token,"periodic-save",{cadence:"weekly",enabled:false});assert.ok(periodicOff.preferences.some(p=>p.cadence==="weekly"&&p.enabled===false));
  pass("B4 Edge periodic route: list, explicit consent, disable, invalid input and staff denial");
 pass("B4 actual calendar statistics and scope");
 const page=await centerOk(gs.access_token,"thread",{peer_id:h.id,query:"workspace",page_size:1});assert.equal(page.items[0].id,privateData.message_id);assert.equal(page.next_before,null);
 assert.deepEqual((await centerOk(gs.access_token,"thread",{peer_id:h.id,query:"workspace",page_size:1,before_id:privateData.message_id})).items,[]);
 assert.equal((await centerReq(os.access_token,"thread",{peer_id:g.id,before_id:privateData.message_id})).status,403);
 assert.equal((await centerReq(gs.access_token,"thread",{peer_id:h.id,before_id:"invalid"})).status,403);
 pass("B2 actual direct chat scoped keyset page and invalid cursor denial");
 const directReply={peer_id:h.id,message_id:randomUUID(),body:"Synthetic threaded answer",reply_to:privateData.message_id};
 await centerOk(gs.access_token,"send",directReply);await centerOk(gs.access_token,"send",directReply);
 const answer=(await centerOk(hs.access_token,"thread",{peer_id:g.id,query:"threaded answer"})).items;
 assert.equal(answer.length,1);assert.equal(answer[0].reply_to,privateData.message_id);assert.equal(answer[0].reply_excerpt,privateData.body);
 assert.equal((await centerReq(gs.access_token,"send",{...directReply,reply_to:directReply.message_id})).status,403);
 const {reply_to,...noReply}=directReply;assert.equal((await centerReq(gs.access_token,"send",noReply)).status,403);
 assert.equal((await centerReq(hs.access_token,"send",{peer_id:o.id,message_id:randomUUID(),body:"forbidden reference",reply_to:privateData.message_id})).status,403);
 assert.equal((await centerReq(gs.access_token,"send",{...directReply,message_id:randomUUID(),reply_to:randomUUID()})).status,403);
 pass("B2 actual direct reply source excerpt, exact retry and forbidden reference denial");
 pass("workspace private chat exact retry, peer/tenant denial, search, explicit read acknowledgement and role-scoped summary");
 // V2-02.3: private deletion is per account; withdrawal belongs to the sender.
 const deletionFixture={peer_id:g.id,message_id:randomUUID(),body:"V2 synthetic deletion fixture"};
 await centerOk(hs.access_token,"send",deletionFixture);
 const deletionReply={peer_id:h.id,message_id:randomUUID(),body:"V2 synthetic deletion reply",reply_to:deletionFixture.message_id};
 await centerOk(gs.access_token,"send",deletionReply);
 const recipientDeletion={peer_id:h.id,message_id:deletionFixture.message_id};
 const senderDeletion={peer_id:g.id,message_id:deletionFixture.message_id};
 assert.equal((await centerReq(gs.access_token,"delete-all",recipientDeletion)).status,403);
 assert.equal((await centerReq(os.access_token,"delete-self",senderDeletion)).status,403);
 await centerOk(gs.access_token,"delete-self",recipientDeletion);
 await centerOk(gs.access_token,"delete-self",recipientDeletion);
 assert.deepEqual((await centerOk(gs.access_token,"thread",{peer_id:h.id,query:deletionFixture.body})).items,[]);
 assert.equal((await centerOk(hs.access_token,"thread",{peer_id:g.id,query:deletionFixture.body})).items.length,1);
 assert.equal((await centerOk(gs.access_token,"thread",{peer_id:h.id,query:deletionReply.body})).items[0].reply_excerpt,null);
 assert.equal((await centerReq(gs.access_token,"seen",recipientDeletion)).status,403);
 await centerOk(hs.access_token,"delete-all",senderDeletion);
 await centerOk(hs.access_token,"delete-all",senderDeletion);
 await centerOk(hs.access_token,"send",deletionFixture);
 assert.deepEqual((await centerOk(hs.access_token,"thread",{peer_id:g.id,query:deletionFixture.body})).items,[]);
 assert.equal((await centerOk(hs.access_token,"thread",{peer_id:g.id,query:deletionReply.body})).items[0].reply_excerpt,null);
 assert.equal((await centerReq(gs.access_token,"send",{...deletionReply,message_id:randomUUID()})).status,403);
 // Hide the extra reply on both accounts to preserve historical fixture counts.
 await centerOk(gs.access_token,"delete-all",{peer_id:h.id,message_id:deletionReply.message_id});
 pass("V2 private chat deletion: self isolation, sender withdrawal, retry, search, reply excerpt and tenant denial");

 // New regression: only the accepting session may end an accepted call.
 // Revoking that session must invalidate the call even if the peer has another device.
 const alt=await login(g);
 const req={call_id:randomUUID(),peer_id:g.id,kind:"audio"};
 const id={call_id:req.call_id};
 await centerOk(hs.access_token,"call-request",req);
 const racing=await Promise.all([gs.access_token,alt.access_token].map(t=>centerReq(t,"call-accept",id)));
 assert.deepEqual(racing.map(r=>r.status).sort(),[200,403]);
 const winner=racing[0].status===200?gs:alt;
 const loser=winner===gs?alt:gs;
 assert.equal((await centerReq(loser.access_token,"call-end",id)).status,403);
 assert.equal((await request(auth+"/logout",{},winner.access_token)).status,204);
 assert.equal((await centerReq(winner.access_token,"call-read",id)).status,403);
 assert.equal((await centerOk(hs.access_token,"call-read",id)).state,"expired");
 assert.equal((await centerReq(loser.access_token,"call-accept",id)).status,403);
 pass("Signaling: concurrent acceptance, per-device ownership, logout and forced expiry");
 }
}finally{
 for(const child of children)if(child.exitCode===null && child.signalCode===null){
   const done=new Promise(resolve=>child.once("exit",resolve));
   child.kill("SIGTERM");
   await done;
 }
}
