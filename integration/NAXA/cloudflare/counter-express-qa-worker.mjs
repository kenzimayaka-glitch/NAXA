// QA-only entrypoint. Intentionally excludes production scheduler and email/AI imports.
import {handleCounterPaymentShare} from "../src/lib/counter-payment-share.ts";
import {createHash,createHmac,timingSafeEqual} from "node:crypto";
const marker="counter-express-20261222";
const responseVersion="counter-express-hmac-v5";
const approvedReplayRef="pwfftcsjyeibxxqhwysw";
const digest=s=>createHash("sha256").update(s).digest("hex");
function reply(body,status=200){return Response.json(body,{status,headers:{"Cache-Control":"no-store","X-Robots-Tag":"noindex","X-Content-Type-Options":"nosniff","X-Naxa-QA-Version":responseVersion}})}
function fetchFailureKind(e){
  const name=String(e?.name??"");const msg=String(e?.message??"").toLowerCase();
  const code=String(e?.cause?.code??e?.code??"");
  const categories=[["wrong_request_io",/cannot perform i\/o on behalf of a different request|i\/o objects.*different request/],["request_context",/request context|no context|async local storage/],["illegal_invocation",/illegal invocation/],["dns",/dns|enotfound|name resolution/],["tls",/tls|certificate|ssl/],["timeout",/timeout|timed out/],["network",/fetch failed|network error|connection|socket/],["cpu",/cpu time|resource limit/],["redirect",/redirect/],["invalid_argument",/invalid|unsupported|not implemented|not a function|cannot convert/],["header",/header/],["url",/url|scheme|port/],["fetch_load",/fetch api cannot load|failed to fetch/],["internal",/internal error|unimplemented/]];
  return {name:["TypeError","Error","DOMException","TimeoutError","AbortError"].includes(name)?name:"other",kind:categories.find(x=>x[1].test(msg))?.[0]??"other",code:/^[A-Z0-9_]{2,32}$/.test(code)?code:null};
}
function safeOrigin(env){
  const ref=env.NAXA_COUNTER_QA_PROJECT_REF;
  if(env.NAXA_QA_ONLY!==marker||ref!==approvedReplayRef||env.NAXA_COUNTER_QA_PRIVATE_MODE!=="signed-window-no-access")return null;
  const stop=Number(env.NAXA_COUNTER_QA_EXPIRES_AT);
  const now=Math.floor(Date.now()/1000);
  if(!Number.isSafeInteger(stop)||stop<=now||stop>now+1800)return null;
  if(env.NEXT_PUBLIC_SUPABASE_URL!=="https://"+ref+".supabase.co"||
     !env.NEXT_PUBLIC_SUPABASE_ANON_KEY||!env.SUPABASE_SECRET_KEY||
     !env.NAXA_COUNTER_QA_GATE||env.NAXA_COUNTER_QA_GATE.length<48||
     env.NAXA_EMAIL_CRON_ENABLED!=="false"||env.NAXA_EMAIL_PROBE_ENABLED!=="false"||
     env.NAXA_EMAIL_CANARY_ENABLED!=="false"||env.NAXA_SERVICE_AI_CRON_ENABLED!=="false")return null;
  // Reject accidental reuse of a production JWT-format anon key.
  if(env.NEXT_PUBLIC_SUPABASE_ANON_KEY.includes(".")){
    try{const claims=JSON.parse(Buffer.from(env.NEXT_PUBLIC_SUPABASE_ANON_KEY.split(".")[1],"base64url").toString("utf8"));
      if(claims.ref!==ref||claims.role!=="anon")return null;}catch{return null}
  }
  if(env.SUPABASE_SECRET_KEY.includes(".")){
    try{const claims=JSON.parse(Buffer.from(env.SUPABASE_SECRET_KEY.split(".")[1],"base64url").toString("utf8"));
      if(claims.ref!==ref||claims.role!=="service_role")return null;}catch{return null}
  }
  return env.NEXT_PUBLIC_SUPABASE_URL;
}
export default {
 async fetch(req,env,ctx){
  const origin=safeOrigin(env);
  if(!origin)return reply({error:"QA not configured"},503);
  const url=new URL(req.url);
  if(url.search||req.method!=="POST")return reply({error:"Denied"},404);
  if(url.pathname!=="/__qa/counter/identity" && url.pathname!=="/api/client/paiements/comptoir/share")return reply({error:"Denied"},404);
  const ts=req.headers.get("x-naxa-counter-qa-time");
  const nonce=req.headers.get("x-naxa-counter-qa-nonce");
  const sig=req.headers.get("x-naxa-counter-qa-signature");
  const now=Math.floor(Date.now()/1000);
  if(!ts||!/^[0-9]{10}$/.test(ts)||Math.abs(now-Number(ts))>60||
     !nonce||!/^[a-f0-9]{32}$/.test(nonce)||!sig||!/^[a-f0-9]{64}$/.test(sig))
    return reply({error:"Denied"},403);
  if(Number(req.headers.get("content-length")??0)>20000)return reply({error:"Denied"},413);
  let stage="body",signed=false;
  try {
    // Bound bytes before calculating signature; reject oversized streaming requests.
    const reader=req.body?.getReader();const chunks=[];let length=0;
    if(reader)while(true){const part=await reader.read();if(part.done)break;
      length+=part.value.byteLength;if(length>20000){await reader.cancel();return reply({error:"Denied"},413)}
      chunks.push(Buffer.from(part.value));}
    const body=Buffer.concat(chunks,length);
    const bearer=req.headers.get("authorization")??"";
    const message=[ts,nonce,req.method,url.pathname,digest(body),digest(bearer)].join("\n");
    const expected=createHmac("sha256",env.NAXA_COUNTER_QA_GATE).update(message).digest();
    if(!timingSafeEqual(Buffer.from(sig,"hex"),expected))return reply({error:"Denied"},403);
    signed=true;stage="marker_http";
  // Before every operation, verify the isolated database marker over actual hosted HTTPS.
  // The marker is inaccessible to anon/authenticated; only service role can read it.
  const db=await fetch(origin+"/rest/v1/rpc/naxa_counter_qa_environment_identity",{method:"POST",headers:{
      apikey:env.SUPABASE_SECRET_KEY,...(env.SUPABASE_SECRET_KEY.startsWith("sb_secret_")?{}:{Authorization:"Bearer "+env.SUPABASE_SECRET_KEY}),
      "Content-Type":"application/json"},body:"{}",redirect:"manual"});
  if(!db.ok)return reply({error:"QA database not verified",stage,upstream_status:db.status},503);
  stage="marker_decode";
  const identity=await db.json();
  if(identity?.marker!==marker||identity?.project_ref!==env.NAXA_COUNTER_QA_PROJECT_REF||identity?.synthetic_only!==true)return reply({error:"QA database not verified",stage},503);
  stage="nonce_http";
  const replay=await fetch(origin+"/rest/v1/rpc/naxa_counter_qa_claim_http_nonce",{method:"POST",headers:{
      apikey:env.SUPABASE_SECRET_KEY,...(env.SUPABASE_SECRET_KEY.startsWith("sb_secret_")?{}:{Authorization:"Bearer "+env.SUPABASE_SECRET_KEY}),
      "Content-Type":"application/json"},body:JSON.stringify({p_nonce:nonce,p_ts:Number(ts)}),redirect:"manual"});
  if(!replay.ok)return reply({error:"QA nonce verification unavailable",stage,upstream_status:replay.status},503);
  stage="nonce_decode";
  if(await replay.json()!==true)return reply({error:"Request expired, duplicated or rate limited"},409);
  if(url.pathname==="/__qa/counter/identity")return reply({marker,project_ref:identity.project_ref,candidate:env.NAXA_COUNTER_QA_CANDIDATE,mode:"signed-window-no-access"});
  if(url.pathname!=="/api/client/paiements/comptoir/share")return reply({error:"Denied"},404);
  stage="application_route";
  if(process.env.NEXT_PUBLIC_SUPABASE_URL!==env.NEXT_PUBLIC_SUPABASE_URL||process.env.NEXT_PUBLIC_SUPABASE_ANON_KEY!==env.NEXT_PUBLIC_SUPABASE_ANON_KEY||process.env.SUPABASE_SECRET_KEY!==env.SUPABASE_SECRET_KEY)return reply({error:"QA not configured",stage},503);
  const headers=new Headers(req.headers);
  for(const name of ["x-naxa-counter-qa-time","x-naxa-counter-qa-nonce","x-naxa-counter-qa-signature","x-naxa-counter-qa-gate","cf-access-client-id","cf-access-client-secret","cookie","cf-access-jwt-assertion"])headers.delete(name);
  // Both the Next.js route and this QA worker invoke the identical framework-neutral handler.
  const resp=await handleCounterPaymentShare(new Request(req.url,{method:req.method,headers,body}));
  const out=new Response(resp.body,resp);
  out.headers.set("Cache-Control","no-store");out.headers.set("X-Robots-Tag","noindex");out.headers.set("X-Naxa-QA-Version",responseVersion);
  return out;
  } catch(e) { return reply(signed?{error:"QA unavailable",stage,failure:fetchFailureKind(e)}:{error:"Denied"},signed?503:403); }
 }
 // No scheduled entrypoint, no production worker import, no e-mail/AI/push bindings.
};
