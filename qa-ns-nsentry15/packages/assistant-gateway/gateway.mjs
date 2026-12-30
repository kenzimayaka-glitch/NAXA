// NAXA — candidate isolated server library. No HTTP endpoint, writes, or activation.
export const MODEL = "gemini-3.5-flash-lite";
export const WORKERS_AI_MODEL = "@cf/google/gemma-4-26b-a4b-it";
const REGISTRY = {
  "bootik": {
    "mode": "synthetic_pilot_only",
    "signals": [
      "stock_review",
      "supplier_review",
      "margin_review",
      "forecast_review"
    ]
  },
  "naxa-services": {
    "mode": "synthetic_pilot_only",
    "signals": [
      "booking_review",
      "stock_review",
      "margin_review",
      "objectives_review",
      "briefing_review"
    ]
  },
  "zipple": {
    "mode": "synthetic_pilot_only",
    "signals": [
      "stock_review",
      "waste_review",
      "margin_review",
      "forecast_review"
    ]
  },
  "grillad": {
    "mode": "synthetic_pilot_only",
    "signals": [
      "stock_review",
      "waste_review",
      "margin_review",
      "forecast_review"
    ]
  },
  "cotiz": {
    "mode": "synthetic_pilot_only",
    "signals": [
      "cycle_review",
      "anomaly_review",
      "report_review"
    ]
  },
  "widemeet": {
    "mode": "synthetic_pilot_only",
    "signals": [
      "summary_review",
      "action_review",
      "translation_review"
    ]
  },
  "suite": {
    "mode": "synthetic_pilot_only",
    "signals": [
      "occupancy_review",
      "price_review",
      "maintenance_review",
      "anomaly_review"
    ]
  },
  "naxa360": {
    "mode": "synthetic_pilot_only",
    "signals": [
      "performance_review",
      "crm_review",
      "forecast_review",
      "report_review"
    ]
  },
  "rh": {
    "mode": "synthetic_pilot_only",
    "signals": [
      "document_review",
      "training_review",
      "policy_review"
    ]
  },
  "finance": {
    "mode": "synthetic_pilot_only",
    "signals": [
      "document_review",
      "accounting_review",
      "anomaly_review"
    ]
  },
  "collect": {
    "mode": "synthetic_pilot_only",
    "signals": [
      "document_review",
      "collection_review",
      "anomaly_review"
    ]
  },
  "loyable": {
    "mode": "synthetic_pilot_only",
    "signals": [
      "rent_review",
      "vacancy_review",
      "maintenance_review"
    ]
  },
  "vigil": {
    "mode": "synthetic_pilot_only",
    "signals": [
      "incident_review",
      "maintenance_review",
      "report_review"
    ]
  },
  "agricolte": {
    "mode": "synthetic_pilot_only",
    "signals": [
      "crop_review",
      "weather_review",
      "resource_review",
      "training_review"
    ]
  },
  "naxa-plus": {
    "mode": "preserve_existing",
    "signals": []
  },
  "kiosko": {
    "mode": "preserve_existing",
    "signals": []
  },
  "jobly": {
    "mode": "preserve_existing",
    "signals": []
  },
  "edu": {
    "mode": "local_or_eligible_alternative",
    "signals": []
  },
  "tv": {
    "mode": "local_or_eligible_alternative",
    "signals": []
  },
  "my-naxa": {
    "mode": "control_plane",
    "signals": []
  },
  "btp": {
    "mode": "not_required",
    "signals": []
  },
  "logistics": {
    "mode": "not_required",
    "signals": []
  }
};
export const policy = Object.freeze(Object.fromEntries(Object.entries(REGISTRY).map(([k,v])=>[k,Object.freeze({mode:v.mode,signals:Object.freeze(v.signals)})])));
const own = (o,k)=>Object.prototype.hasOwnProperty.call(o,k);
const fallback=(codes,reason)=>({status:"local_only",provider:"local_rules",order:[...codes],reason,requiresHumanDecision:true});
function exactOrder(result, codes){
 return result && typeof result==="object" && !Array.isArray(result) &&
 Object.keys(result).length===1 && own(result,"order") && Array.isArray(result.order) &&
 result.order.length===codes.length && new Set(result.order).size===codes.length &&
 result.order.every(x=>typeof x==="string" && codes.includes(x));
}
function validCodes(codes,allow){
 return Array.isArray(codes)&&codes.length>0&&codes.length<=9&&new Set(codes).size===codes.length&&codes.every(c=>typeof c==="string"&&allow.includes(c));
}
// The host must enforce verified session, current app entitlement, tenant and consent in authorize;
// it must fetch data through loadSignals from an authorized snapshot; quota reservation must be durable.
// No user-provided prompt, identifier, document, model, URL, or API key is forwarded to provider.
export function createPilot({authorize,loadSignals,reserveQuota,rank,provider="gemini"}={}){
 if(!["gemini","workers_ai"].includes(provider))throw new TypeError("INVALID_PROVIDER");
 if([authorize,loadSignals,reserveQuota,rank].some(x=>typeof x!=="function"))throw new TypeError("ADAPTERS_REQUIRED");
 return async function run(request){
   if(!request||typeof request.app!=="string"||!own(policy,request.app))return {status:"denied",reason:"UNKNOWN_APP"};
   const rule=policy[request.app];
   if(rule.mode!=="synthetic_pilot_only")return {status:"excluded",reason:rule.mode};
   if(Object.keys(request).some(k=>!["app","operation","authorization"].includes(k))||request.operation!=="rank_known_signals")return {status:"denied",reason:"INVALID_REQUEST"};
   let ctx;try{ctx=await authorize(request)}catch{return {status:"denied",reason:"AUTH_REQUIRED"}}
   if(!ctx||ctx.app!==request.app||ctx.active!==true||ctx.entitled!==true||ctx.consent!==true||
      ctx.stage!=="synthetic"||ctx.audience!=="adult_professional"||ctx.regionEligible!==true||
      typeof ctx.tenant!=="string"||!ctx.tenant||typeof ctx.actor!=="string"||!ctx.actor)
      return {status:"denied",reason:"NOT_AUTHORIZED"};
   let snap;try{snap=await loadSignals(ctx)}catch{return {status:"denied",reason:"SOURCE_UNAVAILABLE"}}
   if(!snap||snap.app!==ctx.app||snap.tenant!==ctx.tenant||snap.classification!=="public_or_synthetic"||snap.current!==true||
      !validCodes(snap.codes,rule.signals))
      return {status:"denied",reason:"SOURCE_REJECTED"};
   let admitted=false;try{admitted=await reserveQuota({app:ctx.app,tenant:ctx.tenant,actor:ctx.actor,units:1})===true}catch{}
   if(!admitted)return fallback(snap.codes,"QUOTA_UNAVAILABLE");
   let response;try{response=await rank([...snap.codes])}catch{return fallback(snap.codes,"PROVIDER_UNAVAILABLE")}
   if(!exactOrder(response,snap.codes))return fallback(snap.codes,"INVALID_PROVIDER_RESULT");
   return {status:"pilot_result",provider,model:provider==="workers_ai"?WORKERS_AI_MODEL:MODEL,order:[...response.order],requiresHumanDecision:true};
 };
}
// Dedicated server-only adapter. A real call is disabled unless the operator explicitly sets enabled.
// Key comes from an approved secret store, never from a request or mobile application.
export function createGeminiRanker({apiKey,enabled=false,fetcher=fetch}={}){
 if(!enabled||typeof apiKey!=="string"||!apiKey.trim())return async()=>{throw new Error("PROVIDER_DISABLED")};
 const permitted=new Set(Object.values(policy).flatMap(x=>x.signals));
 return async codes=>{
  if(!Array.isArray(codes)||!codes.length||codes.length>9||new Set(codes).size!==codes.length||!codes.every(x=>permitted.has(x)))throw new Error("INVALID_CODES");
  const response=await fetcher("https://generativelanguage.googleapis.com/v1beta/models/"+MODEL+":generateContent",{
   method:"POST",redirect:"error",headers:{"x-goog-api-key":apiKey,"Content-Type":"application/json"},
   body:JSON.stringify({contents:[{role:"user",parts:[{text:"Rank these public or synthetic review signal identifiers by reasonable review priority. Return only JSON with the exact original identifiers, no advice or actions: "+JSON.stringify(codes)}]}],
    generationConfig:{responseMimeType:"application/json",maxOutputTokens:256,temperature:0}}),
   signal:AbortSignal.timeout(8000)
  });
  if(!response.ok)throw new Error("PROVIDER_UNAVAILABLE");
  const data=await response.json();
  if(data?.promptFeedback?.blockReason||!Array.isArray(data?.candidates)||data.candidates.length!==1)throw new Error("PROVIDER_INCOMPLETE");
  const candidate=data.candidates[0];const parts=candidate?.content?.parts;
  if(candidate?.finishReason!=="STOP"||!Array.isArray(parts)||parts.length!==1||typeof parts[0]?.text!=="string"||parts[0].text.length>2048)throw new Error("PROVIDER_INCOMPLETE");
  const result=JSON.parse(parts[0].text);
  if(!exactOrder(result,codes))throw new Error("PROVIDER_INVALID");
  return result;
 };
}

// Cloudflare Workers AI binding; no static key and no arbitrary user content.
export function createWorkersAiRanker({ai,enabled=false}={}){
 if(!enabled||typeof ai?.run!=="function")return async()=>{throw new Error("PROVIDER_DISABLED")};
 const permitted=new Set(Object.values(policy).flatMap(x=>x.signals));
 return async codes=>{
  if(!Array.isArray(codes)||!codes.length||codes.length>9||new Set(codes).size!==codes.length||!codes.every(x=>permitted.has(x)))throw new Error("INVALID_CODES");
  const data=await ai.run(WORKERS_AI_MODEL,{messages:[{role:"system",content:"Rank the supplied synthetic review identifiers. Return only JSON with a single order array, containing the exact original identifiers, no other text or actions."},{role:"user",content:JSON.stringify(codes)}],max_completion_tokens:256,temperature:0,store:false});
  const message=data?.choices?.[0]?.message;
  if(message?.tool_calls?.length||data?.choices?.[0]?.finish_reason==="length")throw new Error("PROVIDER_INCOMPLETE");
  const value=message?.content??data?.response;
  if(typeof value!=="string"||value.length>2048)throw new Error("PROVIDER_INCOMPLETE");
  const result=JSON.parse(value);
  if(!exactOrder(result,codes))throw new Error("PROVIDER_INVALID");
  return result;
 };
}
