import test from "node:test";
import assert from "node:assert/strict";
import {createHash} from "node:crypto";
import {readFileSync} from "node:fs";
import {makeZippleOrderPush} from "../../integration/FAMILLE-NAXA/supabase/functions/zipple-order-push/index.ts";
import {zippleOrderMessage} from "../../integration/FAMILLE-NAXA/supabase/functions/zipple-order-push/fcm-contract.mjs";

const root = "https://idupfjbkwjcavyisxteo.supabase.co";
const register = root+"/functions/v1/zipple-order-push?action=register";
const session = "ab".repeat(32);
const legacy = {"x-zipple-session":session};
const android = {Authorization:"Bearer "+session};
const device = "synthetic-device-only-for-ci";
const hash = text => createHash("sha256").update(text).digest("hex");
const eventId = "00000000-0000-4000-8000-000000000007";
globalThis.fetch = async () => { throw Error("No external network in this test"); };

function setup({enabled=true,permit=true,fail=false}={}) {
  const calls=[];
  const env = key => ({
    ZIPPLE_ORDER_PUSH_ENABLED:String(enabled),
    ZIPPLE_ORDER_PUSH_DISPATCH_ENABLED:"false",
    SUPABASE_URL:root, SUPABASE_SERVICE_ROLE_KEY:"non-production-fixture"
  })[key];
  const network = async (url,options) => {
    calls.push({url:String(url),method:options.method,data:JSON.parse(options.body),redirect:options.redirect});
    return Response.json(permit,{status:fail?503:200});
  };
  const fn = makeZippleOrderPush({env,network,oauth:async()=>{throw Error("No FCM in register");}});
  return {calls, send:(headers,token=device) => fn(new Request(register,{
      method:"POST",headers:{"Content-Type":"application/json",...headers},body:JSON.stringify({token})
  }))};
}

test("the Android pilot only targets the configured N1 project and register envelope",()=>{
  const dir = "integration/FAMILLE-NAXA/apps/android/zipple/src/main/java/cm/naxa/zipple/";
  const source = readFileSync(dir+"ZippleOrderPushEnrollment.kt","utf8");
  assert.ok(source.includes('private const val HOST = "' + new URL(root).hostname + '"'));
  assert.ok(source.includes('"/functions/v1/zipple-n1"'));
  assert.ok(source.includes('return "https://$HOST/functions/v1/zipple-order-push?action=register"'));
  assert.ok(source.includes('connection.requestMethod = "POST"'));
  assert.ok(source.includes('connection.setRequestProperty("Authorization", "Bearer " + session.token)'));
  assert.ok(source.includes('JSONObject().put("token", deviceToken)'));
  assert.ok(source.includes('!session.permits(selectedSite)'));
  assert.ok(source.includes('session.role !in setOf("manager", "promoteur")'));
  assert.ok(source.includes('connection.instanceFollowRedirects = false'));
  assert.ok(readFileSync(dir+"ZippleFirebasePilot.kt","utf8").includes("BuildConfig.DEBUG && BuildConfig.ZIPPLE_FIREBASE_PILOT"));
});

for (const [shape,headers] of [["Android",android],["historical",legacy],["both matching",{...legacy,...android}]]) {
  test(shape+" requires a positive RPC decision for the same exact session digest", async()=>{
    const {calls,send}=setup();
    const response = await send(headers);
    assert.equal(response.status,200);
    assert.deepEqual(await response.json(),{registered:true});
    assert.deepEqual(calls,[{url:root+"/rest/v1/rpc/zp_order_push_register",method:"POST",
      data:{p_token:device,p_access_hash:hash(session)},redirect:"error"}]);
  });
}

test("no authority inferred from malformed, repeated, contradictory or missing credentials",async()=>{
  const {calls,send}=setup();
  const duplicate=new Headers(android); duplicate.append("Authorization",android.Authorization);
  for(const headers of [{}, {Authorization:"Bearer " + session.slice(1)}, {Authorization:"Basic "+session},
      {Authorization:"Bearer "+session+","+session}, {...legacy,Authorization:""},
      {...legacy,Authorization:"Bearer "+"f".repeat(64)}, {...android,"x-zipple-session":"bad"},
      {...legacy,Authorization:"Bearer "+session.toUpperCase()}, Object.fromEntries(duplicate)]) {
    assert.equal((await send(headers)).status,401);
  }
  assert.equal((await send(android,"bad")).status,400);
  assert.equal(calls.length,0);
});

test("disabled pilot and RPC refusals never produce an Android registration receipt",async()=>{
  const closed = setup({enabled:false});
  assert.equal((await closed.send(android)).status,503);
  assert.equal(closed.calls.length,0);
  for(const [options,status] of [[{permit:false},403],[{permit:{registered:true}},403],[{fail:true},503]]) {
    const {send,calls}=setup(options);
    const response=await send(android);
    assert.equal(response.status,status);
    assert.equal((await response.json()).registered,undefined);
    assert.equal(calls.length,1);
  }
});

test("notification tags remain private opaque events, dispatch needs separate authorization",()=>{
  const target={token:device,eventId};
  const value=zippleOrderMessage(target);
  assert.equal(value.validate_only,true);
  assert.equal(value.message.android.notification.tag,"zipple-order-"+eventId);
  assert.equal(value.message.android.notification.visibility,"PRIVATE");
  assert.equal(value.message.data,undefined);
  assert.throws(()=>zippleOrderMessage(target,{validateOnly:false}),/DISPATCH_DISABLED/);
});
