// Only public key and short-lived access token supplied by the dedicated SECURITY auth boundary.
export const SECURITY_URL="https://idupfjbkwjcavyisxteo.supabase.co";
export const resources=["sec_organizations","sec_sites","sec_devices","sec_incidents","sec_work_orders","sec_visit_passes"] as const;
export type Resource=typeof resources[number];
export type SecuritySession={accessToken:string;publicKey:string;userId:string};
export async function request(session:SecuritySession,resource:Resource|"sec_alarm_events"|"sec_shifts"|"sec_incident_notes",options:{order?:string;id?:string;method?:"GET"|"POST";body?:Record<string,unknown>;site?:string;organization?:string}={},transport:typeof fetch=fetch){
 if(![...resources,"sec_alarm_events","sec_shifts","sec_incident_notes"].includes(resource)||!session.accessToken||!session.publicKey||!session.userId)throw Error("SECURITY_SESSION_REQUIRED");
 if(session.publicKey.startsWith("sb_secret_")||session.publicKey===session.accessToken)throw Error("INVALID_PUBLIC_KEY");
 const url=new URL("/rest/v1/"+resource,SECURITY_URL);
 const scopedRead=resource==="sec_alarm_events"||resource==="sec_shifts"||resource==="sec_incident_notes"
 if(scopedRead){
  requireMembership(session,options.organization,options.site)
  if(options.method==="POST"||options.body)throw Error("READ_ONLY")
  url.searchParams.set("organization_id","eq."+options.organization)
  if(options.id){if(!uuid(options.id))throw Error("INVALID_REFERENCE");url.searchParams.set("id","eq."+options.id)}
  if(options.order){
   if(!["observed_at.desc","created_at.desc"].includes(options.order))throw Error("INVALID_ORDER")
   url.searchParams.set("order",options.order)
  }
 }
 if(resource==="sec_visit_passes"){
  if(options.method==="POST"||!options.site||!options.organization||!/^[0-9a-f-]{36}$/i.test(options.organization))throw Error("VISIT_SCOPE_REQUIRED");
  url.searchParams.set("organization_id","eq."+options.organization);
 }
 if(options.site){if(!/^[0-9a-f-]{36}$/i.test(options.site))throw Error("INVALID_SITE");url.searchParams.set("site_id","eq."+options.site)}
 if(options.method!=="POST"){url.searchParams.set("select",resource==="sec_visit_passes"?"id,organization_id,site_id,expires_at,revoked_at,used_at":"*");url.searchParams.set("limit","100")}
 const r=await transport(url,{method:options.method??"GET",headers:{apikey:session.publicKey,Authorization:"Bearer "+session.accessToken,"Content-Type":"application/json",Prefer:"return=representation"},body:options.body?JSON.stringify(options.body):undefined,cache:"no-store",credentials:"omit",redirect:"error"});
 if(!r.ok)throw Error("SECURITY_HTTP_"+r.status);const result=await r.json()
 if(scopedRead){
  requireMembership(session,options.organization,options.site)
  if(!Array.isArray(result)||result.some(x=>!x||x.organization_id!==options.organization||x.site_id!==options.site||(options.id&&x.id!==options.id)))throw Error("READ_SCOPE")
 }
 return result;
}
export function manualReport(session:SecuritySession,organization_id:string,site_id:string,subject:string,priority:string,request_id:string){
 if(!subject.trim()||subject.trim().length>500||!["P2","P3","P4"].includes(priority))throw Error("INVALID_MANUAL_REPORT");
 return {organization_id,site_id,subject:subject.trim(),priority,state:"new",reporter_id:session.userId,request_id};
}
export function maintenanceRequest(session:SecuritySession,organization_id:string,site_id:string,subject:string,kind:string,request_id:string){
 if(!subject.trim()||subject.trim().length>500||!["preventive","corrective","inspection"].includes(kind))throw Error("INVALID_WORK_REQUEST");
 return {organization_id,site_id,subject:subject.trim(),kind,reporter_id:session.userId,request_id};
}

const uuid=(x:unknown):x is string=>typeof x==="string"&&/^[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}$/i.test(x)
function requireMembership(session:SecuritySession,org:unknown,site:unknown,multi=false){
 const active=session as SecuritySession&{sites?:{id:string;organization_id:string}[];expiresAt?:number}
 if(!uuid(org)||(!multi&&!uuid(site))||!Number.isSafeInteger(active.expiresAt)||Number(active.expiresAt)<=Date.now()||
  !Array.isArray(active.sites)||!active.sites.some(s=>s.organization_id===org&&(multi||s.id===site)))throw Error("MEMBERSHIP_REQUIRED")
 return active.sites.filter(s=>s.organization_id===org)
}
type Review="sec_visit_pass"|"sec_alarm_action"|"sec_org_report"|"sec_site_report"|"sec_presence_report"|"sec_presence_period"
export async function reviewRpc(session:SecuritySession,name:Review,body:Record<string,unknown>,transport:typeof fetch=fetch){
 if(!["sec_visit_pass","sec_alarm_action","sec_org_report","sec_site_report","sec_presence_report","sec_presence_period"].includes(name)||
  !session.accessToken||!session.userId||!session.publicKey.startsWith("sb_publishable_")||session.accessToken===session.publicKey||!body.p_org||
  (name!=="sec_org_report"&&!body.p_site))throw Error("VISIT_SCOPE_REQUIRED")
 const multi=name==="sec_org_report"
 if(name!=="sec_visit_pass")requireMembership(session,body.p_org,body.p_site,multi)
 if(name==="sec_alarm_action"){
  if(!uuid(body.p_event)||!uuid(body.p_alarm)||!["ack","escalate","review"].includes(String(body.p_op))||
   typeof body.p_reason!=="string"||!body.p_reason.trim()||Object.keys(body).some(k=>!["p_org","p_site","p_event","p_alarm","p_op","p_reason"].includes(k)))throw Error("ALARM_SCOPE")
 }else if(name==="sec_presence_report"){
  if(!uuid(body.p_shift))throw Error("SHIFT_REQUIRED")
 }else if(name!=="sec_visit_pass"){
  const start=Date.parse(String(body.p_start)),end=Date.parse(String(body.p_end))
  if(!(end>start)||end-start>365*86400000||(multi&&body.p_site!==undefined))throw Error("REPORT_PERIOD")
 }
 const response=await transport(SECURITY_URL+"/rest/v1/rpc/"+name,{
  method:"POST",headers:{apikey:session.publicKey,Authorization:"Bearer "+session.accessToken,"Content-Type":"application/json"},
  body:JSON.stringify(body),credentials:"omit",redirect:"error",cache:"no-store"
 })
 if(!response.ok)throw Error("VISIT_NOT_CONFIRMED")
 const value=await response.json()
 if(name==="sec_visit_pass")return value
 const sites=requireMembership(session,body.p_org,body.p_site,multi)
 if(!value||value.organization_id!==body.p_org||(!multi&&value.site_id!==body.p_site))throw Error("RESPONSE_SCOPE")
 if(multi){
  const seen=new Set()
  if(!Array.isArray(value.sites))throw Error("REPORT_SCOPE")
  for(const row of value.sites){
   if(row?.organization_id!==body.p_org||seen.has(row.site_id)||!sites.some(s=>s.id===row.site_id))throw Error("REPORT_SCOPE")
   seen.add(row.site_id)
  }
 }
 if(name==="sec_alarm_action"&&(value.actor_id!==session.userId||value.operation!==body.p_op||value.alarm_id!==body.p_alarm||
  value.event_id!==body.p_event||value.physical_action!==false))throw Error("ALARM_RECEIPT")
 return value
}
