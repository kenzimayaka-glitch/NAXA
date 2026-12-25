// Only public key and short-lived access token supplied by the dedicated SECURITY auth boundary.
export const SECURITY_URL="https://idupfjbkwjcavyisxteo.supabase.co";
export const resources=["sec_organizations","sec_sites","sec_devices","sec_incidents","sec_work_orders","sec_attendance_drafts","sec_module_requests","sec_preferences","sec_service_register","sec_inbox","sec_support_messages","sec_payment_receipts","sec_device_observations","sec_media_grants","sec_payment_reconciliation","sec_patrols","sec_patrol_checks","sec_passage_logs","sec_internal_safety","sec_field_events","sec_observation_alerts","sec_site_admin_log","sec_subscriptions","sec_evidence_files","sec_preference_snapshots","sec_service_action_log","sec_fire_events","sec_fire_acknowledgments","sec_geofences","sec_geofence_assessments","sec_diagnostic_requests","sec_signal_correlations","sec_support_cases","sec_support_events","sec_incident_notes","sec_shifts","sec_maintenance_details","sec_erp_events","sec_visit_passes","sec_audit_timeline","sec_activity_notifications","sec_business_catalog","sec_alarm_events"] as const;
export type Resource=typeof resources[number];
export type SecuritySession={accessToken:string;publicKey:string;userId:string};
export async function request(session:SecuritySession,resource:Resource,options:{id?:string;method?:"GET"|"POST";body?:Record<string,unknown>;site?:string;organization?:string;record?:string;requestId?:string;order?:string;catalogKind?:string;catalogAfter?:string}={},transport:typeof fetch=fetch){
 if(!resources.includes(resource)||!session.accessToken||!session.publicKey||!session.userId)throw Error("SECURITY_SESSION_REQUIRED");
 if(session.publicKey.startsWith("sb_secret_")||session.publicKey===session.accessToken)throw Error("INVALID_PUBLIC_KEY");
 const url=new URL("/rest/v1/"+resource,SECURITY_URL);
 options={...options}
 const original={...session}
 const scopedRead=resource==="sec_patrols"||resource==="sec_patrol_checks"||resource==="sec_passage_logs"||resource==="sec_alarm_events"||resource==="sec_shifts"||resource==="sec_incident_notes"
 if(options.id!==undefined&&(!scopedRead||!uuid(options.id)||(options.record!==undefined&&options.id!==options.record)))throw Error("INVALID_REFERENCE")
 const record=options.record??options.id
 if(scopedRead){
  requireMembership(session,options.organization,options.site)
  if(options.method==="POST"||options.body)throw Error("READ_ONLY")
 }
 if(resource==="sec_visit_passes"){
  if(options.method==="POST"||!options.site||!options.organization)throw Error("VISIT_SCOPE_REQUIRED");
 }
 if(options.site){if(!/^[0-9a-f-]{36}$/i.test(options.site))throw Error("INVALID_SITE");url.searchParams.set("site_id","eq."+options.site)}
 for(const [field,value] of [["organization_id",options.organization],["id",record],["request_id",options.requestId]] as const){if(value&&!(resource==="sec_organizations"&&field==="organization_id")){if(!/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(value))throw Error("INVALID_SCOPE");url.searchParams.set(field,"eq."+value)}}
 if(options.method!=="POST"){url.searchParams.set("select",resource==="sec_visit_passes"?"id,organization_id,site_id,expires_at,revoked_at,used_at":"*");url.searchParams.set("limit","100");if(options.order){if(!["created_at.desc","observed_at.desc","recorded_at.desc","provider_confirmed_at.desc","occurred_at.desc"].includes(options.order))throw Error("INVALID_ORDER");url.searchParams.set("order",options.order)}}
 if(options.catalogKind!==undefined||options.catalogAfter!==undefined){if(resource!=="sec_business_catalog"||options.method==="POST"||options.record||options.requestId||options.order||!options.organization||!options.site||!["customer","contract","team","asset","part","partner","access_profile"].includes(options.catalogKind??""))throw Error("INVALID_CATALOG_PAGE");url.searchParams.set("kind","eq."+options.catalogKind);url.searchParams.set("order","id.asc");if(options.catalogAfter!==undefined){if(!/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(options.catalogAfter))throw Error("INVALID_CURSOR");url.searchParams.set("id","gt."+options.catalogAfter)}}
 const r=await transport(url,{method:options.method??"GET",headers:{apikey:session.publicKey,Authorization:"Bearer "+session.accessToken,"Content-Type":"application/json",Prefer:"return=representation"},body:options.body?JSON.stringify(options.body):undefined,cache:"no-store",credentials:"omit",redirect:"error"});
 if(!r.ok)throw Error("SECURITY_HTTP_"+r.status)
 const result=await r.json()
 if(scopedRead){
  requireMembership(session,options.organization,options.site)
  unchangedSession(original,session)
  if(!Array.isArray(result)||(record&&result.length!==1)||result.some(x=>!x||x.organization_id!==options.organization||x.site_id!==options.site||(record&&x.id!==record)))throw Error("READ_SCOPE")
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

export function browserAttendance(session:SecuritySession,organization_id:string,site_id:string,action:string,p:{lat:number;lon:number;accuracy:number;observed:number},request_id:string,now=Date.now()){
 if(!["arrival","departure","pause_start","pause_end"].includes(action)||!Number.isFinite(p.lat)||Math.abs(p.lat)>90||!Number.isFinite(p.lon)||Math.abs(p.lon)>180||!Number.isFinite(p.accuracy)||p.accuracy<=0||p.accuracy>100||!Number.isFinite(p.observed)||p.observed>now||now-p.observed>120000)throw Error("INVALID_ATTENDANCE");
 return {organization_id,site_id,reporter_id:session.userId,request_id,action,lat:p.lat,lon:p.lon,accuracy_m:p.accuracy,observed_at:new Date(p.observed).toISOString(),source:"browser",mock_reported:null};
}

// Review RPCs are deliberately allowlisted. Authorization is enforced again on the server.
export async function reviewRpc(session:SecuritySession,name:"sec_module_review_queue"|"sec_review_module_request"|"sec_read_inbox"|"sec_field_action"|"sec_site_members"|"sec_integration_list"|"sec_service_action"|"sec_evidence_download"|"sec_ack_fire"|"sec_create_geofence"|"sec_request_diagnostic"|"sec_authorize_diagnostic"|"sec_support_action"|"sec_case_action"|"sec_site_report"|"sec_org_report"|"sec_erp_action"|"sec_visit_pass"|"sec_read_activity"|"sec_set_activity_channel"|"sec_audit_page"|"sec_audit_export"|"sec_audit_retention"|"sec_catalog_action"|"sec_contract_assignments"|"sec_contract_budget"|"sec_attendance_pointer"|"sec_attendance_record"|"sec_activity_channels"|"sec_environment_policy"|"sec_control_snapshot"|"sec_media_manage"|"sec_media_open"|"sec_alarm_action"|"sec_evidence_share"|"sec_evidence_share_download"|"sec_billing_status"|"sec_tracker_manage"|"sec_tracker_history"|"sec_presence_report"|"sec_presence_period"|"sec_device_provision"|"sec_device_inventory"|"sec_support_attachment"|"sec_support_roster"|"sec_evidence_inventory"|"sec_presence_qr"|"sec_presence_exception"|"sec_presence_overtime"|"sec_evidence_site_policy"|"sec_visitor_lifecycle",body:Record<string,unknown>,transport:typeof fetch=fetch){
 if(!["sec_module_review_queue","sec_review_module_request","sec_read_inbox","sec_field_action","sec_site_members","sec_integration_list","sec_service_action","sec_evidence_download","sec_ack_fire","sec_create_geofence","sec_request_diagnostic","sec_authorize_diagnostic","sec_support_action","sec_case_action","sec_site_report","sec_org_report","sec_erp_action","sec_visit_pass","sec_read_activity","sec_set_activity_channel","sec_audit_page","sec_audit_export","sec_audit_retention","sec_catalog_action","sec_contract_assignments","sec_contract_budget","sec_attendance_pointer","sec_attendance_record","sec_activity_channels","sec_environment_policy","sec_control_snapshot","sec_media_manage","sec_media_open","sec_alarm_action","sec_evidence_share","sec_evidence_share_download","sec_billing_status","sec_tracker_manage","sec_tracker_history","sec_presence_report","sec_presence_period","sec_device_provision","sec_device_inventory","sec_support_attachment","sec_support_roster","sec_evidence_inventory","sec_presence_qr","sec_presence_exception","sec_presence_overtime","sec_evidence_site_policy","sec_visitor_lifecycle"].includes(name)||!session.userId||!session.accessToken||!session.publicKey||session.publicKey.startsWith("sb_secret_")||session.publicKey===session.accessToken)throw Error("INVALID_SESSION");
 if(name==="sec_visit_pass"&&(!body.p_org||!body.p_site||!session.publicKey.startsWith("sb_publishable_")))throw Error("VISIT_SCOPE_REQUIRED");
 if(name==="sec_field_action"&&String(body.p_operation).startsWith("patrol_")){
  const {p_org,p_site,p_event,p_operation,p_target}=body
  const before={...session}
  requireMembership(session,p_org,p_site)
  if(typeof p_operation!=="string"||!["patrol_create","patrol_start","patrol_check","patrol_submit","patrol_review","patrol_cancel","patrol_replace"].includes(p_operation)||
     !uuid(p_event)||(p_operation==="patrol_create"?p_target!==null:!uuid(p_target)))throw Error("PATROL_SCOPE")
  const response=await transport(new URL("/rest/v1/rpc/"+name,SECURITY_URL),{
   method:"POST",headers:{apikey:before.publicKey,Authorization:"Bearer "+before.accessToken,"Content-Type":"application/json"},
   body:JSON.stringify(body),cache:"no-store",credentials:"omit",redirect:"error"
  })
  if(!response.ok)throw Error("PATROL_NOT_CONFIRMED")
  const receipt=await response.json()
  unchangedSession(before,session)
  requireMembership(session,p_org,p_site)
  if(!receipt||receipt.organization_id!==p_org||receipt.site_id!==p_site||receipt.event_id!==p_event||
     receipt.operation!==p_operation||receipt.actor_id!==before.userId||(p_target!==null&&receipt.target_id!==p_target))
   throw Error("PATROL_RECEIPT")
  return receipt
 }
 if(name==="sec_alarm_action"||name==="sec_org_report"||name==="sec_site_report"||name==="sec_presence_report"||name==="sec_presence_period"){
  return scopedReview(session,name,body,transport)
 }
 const r=await transport(new URL("/rest/v1/rpc/"+name,SECURITY_URL),{method:"POST",headers:{apikey:session.publicKey,Authorization:"Bearer "+session.accessToken,"Content-Type":"application/json"},body:JSON.stringify(body),cache:"no-store",credentials:"omit",redirect:"error"});if(!r.ok)throw Error("SECURITY_HTTP_"+r.status);return await r.json();
}

const uuid=(x:unknown):x is string=>typeof x==="string"&&/^[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}$/i.test(x)
function requireMembership(session:SecuritySession,org:unknown,site:unknown,multi=false){
 const active=session as SecuritySession&{sites?:{id:string;organization_id:string}[];expiresAt?:number}
 if(!uuid(org)||(!multi&&!uuid(site))||!Number.isSafeInteger(active.expiresAt)||Number(active.expiresAt)<=Date.now()||
  !Array.isArray(active.sites)||!active.sites.some(s=>s.organization_id===org&&(multi||s.id===site)))throw Error("MEMBERSHIP_REQUIRED")
 return active.sites.filter(s=>s.organization_id===org)
}
function unchangedSession(original:SecuritySession,session:SecuritySession){
 if(session.userId!==original.userId||session.accessToken!==original.accessToken||
  session.publicKey!==original.publicKey)throw Error("SESSION_CHANGED")
}
type Review="sec_visit_pass"|"sec_alarm_action"|"sec_org_report"|"sec_site_report"|"sec_presence_report"|"sec_presence_period"
async function scopedReview(session:SecuritySession,name:Review,body:Record<string,unknown>,transport:typeof fetch=fetch){
 if(!["sec_visit_pass","sec_alarm_action","sec_org_report","sec_site_report","sec_presence_report","sec_presence_period"].includes(name)||
  !session.accessToken||!session.userId||!session.publicKey.startsWith("sb_publishable_")||session.accessToken===session.publicKey||!body.p_org||
  (name!=="sec_org_report"&&!body.p_site))throw Error("VISIT_SCOPE_REQUIRED")
 body={...body}
 const original={...session}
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
 unchangedSession(original,session)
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
