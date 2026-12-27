import {
  withCurrentPushBinding, retryablePushFailure, confirmPushBinding, revokeBoundPush, pendingBindingStillCurrent, confirmedPushSummary,
} from "./notification_contract.ts";

const actor = {orgId:"00000000-0000-4000-8000-000000000001", memberId:"00000000-0000-4000-8000-000000000002",
  deviceId:"00000000-0000-4000-8000-000000000003"};
const id = "00000000-0000-4000-8000-000000000004";
const encrypted = {token_fingerprint:"test-only-fingerprint", token_iv:"version-a"};
const live = { id, org_id:actor.orgId, member_id:actor.memberId, device_id:actor.deviceId,
  status:"active", revoked_at:null, platform:"android", ...encrypted };
const revoked = {...live, status:"revoked", revoked_at:"2026-12-25T07:30:00Z"};
function check(ok:boolean) { if (!ok) throw Error("ASSERTION_FAILED"); }
async function rejects(fn:()=>unknown, code:string) {
  try { await fn(); } catch (err) {
    if (err instanceof Error && err.message === code) return;
    throw err;
  }
  throw Error("DID_NOT_REJECT_" + code);
}
function scope(path:string) {
  const query = new URL(path, "https://fixture.invalid").searchParams;
  for (const field of ["id","org_id","member_id","device_id"] as const) check(query.get(field)==="eq."+live[field]);
  check(!path.includes(encrypted.token_fingerprint) && !path.includes(encrypted.token_iv));
  return query;
}
Deno.test("registration requires a UUID from the binding RPC", async()=>{
  for (const value of [null,true,[],{id}," ",id+"x"]) {
    await rejects(()=>confirmPushBinding(()=>{throw Error("unexpected read");},actor,value,"android",encrypted),"PUSH_BINDING_UNCONFIRMED");
  }
});
Deno.test("only the current device registration can be acknowledged", async()=>{
  await confirmPushBinding(path=>{scope(path);return Promise.resolve([live]);},actor,id,"android",encrypted);
  for (const rows of [[],null,[live,live],[revoked],[{...live,member_id:id}],[{...live,org_id:id}],
    [{...live,device_id:id}],[{...live,platform:"web"}],[{...live,token_iv:"version-b"}],
    [{...live,token_fingerprint:"changed"}],[{...live,revoked_at:revoked.revoked_at}]]) {
    await rejects(()=>confirmPushBinding(()=>Promise.resolve(rows),actor,id,"android",encrypted),"PUSH_BINDING_UNCONFIRMED");
  }
});
Deno.test("single conditional revocation includes all identity filters",async()=>{
  const ok=await revokeBoundPush((path,init)=>{
    const q=scope(path);
    check(init?.method==="PATCH" && q.get("status")==="eq.active" && q.get("revoked_at")==="is.null");
    check(!q.has("limit") && new Headers(init?.headers).get("Prefer")==="return=representation");
    return Promise.resolve([revoked]);
  },actor,id);
  check(ok);
});
Deno.test("revocation retries preserve first date and never touch a transferred binding",async()=>{
  for (const stillOwned of [true,false]) {
    const calls:string[]=[];
    const ok=await revokeBoundPush((path,init)=>{
      scope(path);calls.push(init?.method??"GET");
      return Promise.resolve(init || !stillOwned ? [] : [revoked]);
    },actor,id);
    check(ok===stillOwned && calls.join(",")==="PATCH,GET");
  }
});
Deno.test("unconfirmed or foreign writes never report success",async()=>{
  for (const row of [live,{...revoked,revoked_at:null}]) {
    await rejects(()=>revokeBoundPush(()=>Promise.resolve([row]),actor,id),"PUSH_REVOCATION_UNCONFIRMED");
  }
  await rejects(()=>revokeBoundPush(()=>Promise.resolve([{...revoked,device_id:id}]),actor,id),"PUSH_BINDING_UNCONFIRMED");
});
Deno.test("provider send rechecks claim expiry, rotation and duplicates",async()=>{
  const target={id,token_iv:"iv",token_ciphertext:"cipher"};
  const current=(rows:unknown)=>pendingBindingStillCurrent(rows,id,"iv","cipher");
  check(current([target]) && !current([]) && !current([{...target,id:actor.memberId}]));
  check(!current([{...target,token_iv:"changed"}]) && !current([{...target,token_ciphertext:"changed"}]));
  await rejects(()=>current([target,target]),"PUSH_TARGET_UNCONFIRMED");
  await rejects(()=>current(null),"PUSH_TARGET_UNCONFIRMED");
});
Deno.test("delivery counts require unambiguous provider receipts",async()=>{
  const summary={pending:0,accepted:1,rejected:0,provider_reference:"projects/test-erp/messages/1:2"};
  const parse=(q:unknown)=>confirmedPushSummary(q,"test-erp");
  check(parse(summary).reference===summary.provider_reference);
  check(parse({...summary,accepted:0,pending:1}).reference===null);
  for(const n of [-1,0.5,Number.MAX_SAFE_INTEGER+1,"1",null]) {
    await rejects(()=>parse({...summary,accepted:n}),"PUSH_SUMMARY_UNCONFIRMED");
  }
  for(const name of ["",null,"projects/foreign/messages/1:2"]) {
    await rejects(()=>parse({...summary,provider_reference:name}),"FCM_TEMPORARY_UNAVAILABLE");
  }
});

Deno.test("a failed lookup never records a provider rejection, even on the fifth attempt",async()=>{
  const row={id,token_iv:"iv",token_ciphertext:"cipher"};
  let sends=0, outcomes=0;
  const deliver=async()=>{sends++;outcomes++;};
  for (const attempt of [1,5]) {
    const code="NOTIFICATION_DATABASE_ERROR";
    await rejects(()=>withCurrentPushBinding(()=>Promise.reject(Error(code)),id,"iv","cipher",
      async()=>{sends++;if(attempt>=5)outcomes++;}),code);
    check(retryablePushFailure(code));
  }
  await withCurrentPushBinding(()=>Promise.resolve([]),id,"iv","cipher",deliver);
  check(sends===0 && outcomes===0);
  await withCurrentPushBinding(()=>Promise.resolve([row]),id,"iv","cipher",deliver);
  check(sends===1 && outcomes===1);
});
