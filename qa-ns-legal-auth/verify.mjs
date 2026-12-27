// Isolated Supabase only. Caller supplies two freshly created synthetic sessions.
export async function verifyConsent({ base, admin, anon, users, call, gateway }) {
  const {strict:assert}=await import("node:assert");
  assert.equal(base,"http://127.0.0.1:54321");
  let handle;
  const env={SUPABASE_URL:base,SUPABASE_SERVICE_ROLE_KEY:admin,SUPABASE_ANON_KEY:anon};
  globalThis.Deno={env:{get:k=>env[k]},serve:f=>{ handle=f }};
  await import(gateway);
  const send=async (i,locale,type="terms",version="2026-11-v1")=>{
    const r=await handle(new Request(base+"/functions/v1/naxa-services-auth",{
      method:"POST",headers:{"content-type":"application/json",Authorization:"Bearer "+users[i].token},
      body:JSON.stringify({app_code:"naxa-services",action:"accept_legal_document",document_type:type,document_version:version,locale})
    }));
    const body=await r.json();
    return [r.status,body.locale,body.saved];
  };
  const receipts=()=>call("/rest/v1/ns_legal_acceptances?select=id,locale,member_id,document_type");
  const events=()=>call("/rest/v1/ns_audit_events?select=id,actor_member_id,object_id,reason&action_code=eq.legal.document_accepted");
  assert.equal((await receipts()).length,0);
  for (const value of [undefined,null,"",["en"],"EN","ff-CM","pt"]) assert.equal((await send(0,value))[0],400);
  assert.equal((await send(0,"fr","terms","2026-12-v0"))[0],400);
  assert.equal((await send(0,"fr","other"))[0],400);
  assert.equal((await receipts()).length,0);
  console.log("PASS invalid language, type and version refused without writes");
  assert.deepEqual(await send(0,"fr"),[200,"fr",true]);
  assert.deepEqual(await send(0,"en"),[200,"fr",true]);
  assert.deepEqual(await send(0,"fr"),[200,"fr",true]);
  assert.equal((await events()).length,1);
  console.log("PASS first locale retained on repeated and conflicting requests");
  const results=await Promise.all(["en","fr","en","fr"].map(tag=>send(1,tag)));
  const winner=results[0][1];
  assert(["en","fr"].includes(winner));
  for(const r of results)assert.deepEqual(r,[200,winner,true]);
  assert.equal((await receipts()).length,2);
  assert.equal((await events()).length,2);
  console.log("PASS concurrent requests, one event per owner");
  const transport=globalThis.fetch;
  try {
    let dropped=false;
    globalThis.fetch=async (url,init)=>{
      if(!dropped && init?.method==="POST" && String(url).includes("/ns_audit_events?")) {
        dropped=true;
        throw new Error("isolated transport interruption");
      }
      return transport(url,init);
    };
    assert.equal((await send(0,"en","privacy"))[0],503);
    assert(dropped);
  } finally {globalThis.fetch=transport}
  assert.deepEqual(await send(0,"fr","privacy"),[200,"en",true]);
  const rows=await receipts(),history=await events();
  assert.equal(rows.length,3);
  assert.equal(history.length,3);
  for(const r of rows){
    const matches=history.filter(e=>e.object_id===r.id && e.actor_member_id===r.member_id);
    assert.equal(matches.length,1);
    assert(matches[0].reason.endsWith(r.document_type+" ("+r.locale+")"));
  }
  console.log("PASS interrupted audit repaired using original locale");
  await call("/rest/v1/ns_devices?account_id=eq."+users[0].acct,admin,{revoked_at:new Date().toISOString()},"PATCH");
  assert.equal((await send(0,"fr"))[0],401);
  assert.equal((await events()).length,3);
  console.log("PASS revoked session rejected");
}
