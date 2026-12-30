import {cardHandler} from './card-handler.mjs'
import {onRequestPost} from './card.mjs'
import {randomUUID as id} from 'node:crypto'
import {spawnSync} from 'node:child_process'
import assert from 'node:assert/strict'
import {servicesActivationCode,servicesCodeDigest as issueDigest} from './issuer.mjs'
if(process.env.PGHOST!==process.env.RUNNER_TEMP||process.env.PGDATABASE!=='services_link_lab')throw Error()
const SERVICE_ROLE_KEY=id(),ANON_KEY=id(),SUPABASE_URL='https://synthetic.supabase.co'
const member=id(),org=id(),site=id(),program=id(),invite=id(),acct=id(),uid=id(),dev=id(),other=id(),sale=id(),payment=id(),requestId=id()
const app='naxa-services',a=id(),b=id(),origin='https://services.naxa.cm'
const sql=input=>{
 const r=spawnSync('psql',['-X','-qAt','-v','ON_ERROR_STOP=1'],{input,encoding:'utf8'})
 if(r.status!==0)throw Error('database '+r.stderr.split('\n')[0].replace(/[a-f0-9-]{10,}/gi,'#'))
 return r.stdout.trim()
}
const ident='NS-'+id().replaceAll('-','').slice(0,12).toUpperCase()
const raw=servicesActivationCode(),expected=await issueDigest(SERVICE_ROLE_KEY,requestId,raw)
const personal='QAa9'+id()
let claim,lease,alias,consumed=false,updated=false
const isLimited=async()=>false,recordAttempt=async()=>{},isNaxaBusinessMode=x=>x==='solo'
const serviceHeaders=()=>({}),accountByLoginId=async()=>null
const activeMember=async()=>({id:member,org_id:org,role_code:'promoter',display_name:'QA'})
const activeSiteIds=async()=>[site]
function bearer(session){return 'lab.'+Buffer.from(JSON.stringify({session_id:session})).toString('base64url')+'.local'}
const access=[a,b].map(bearer)
const literal=value=>"'"+String(value).replaceAll("'","''")+"'"
function invoke(name,data,auth){
 const holder=name==='ns_cards_holder_v1'
 const index=access.indexOf(auth.slice(7))
 if(holder?auth!=='Bearer '+SERVICE_ROLE_KEY:index===-1)throw Error('unauthorized')
 const args=holder?[data.p_invite,data.p_owner]:[data.p_org]
 const cmd="begin;set local role "+(holder?"service_role":"authenticated")+";set local lab.uid="+literal(uid)+";set local lab.session="+literal(index===0?a:b)+";select public."+name+"("+[...args,JSON.stringify(data.payload)].map(literal).join(',')+");commit;"
 return JSON.parse(sql(cmd))
}
async function rest(path,init){
 const data=JSON.parse(init.body||'{}')
 if(path==='rpc/ns_control_promoter_activation'){
  if(consumed||data.p_login!==ident)return {}
  if(data.p_step==='scope')return {ok:true,request_id:requestId}
  if(data.p_step==='claim'&&data.p_digest===expected&&!claim){claim=id();return {ok:true,claim,user_id:uid}}
  if(data.p_step==='finish'&&claim===data.p_claim&&updated&&alias){consumed=true;return {ok:true}}
  return {}
 }
 if(path==='rpc/ns_personal_login_step'){
  if(data.p_step==='reserve'&&!lease){lease=id();return {lease}}
  if(data.p_step==='finish'&&lease&&data.p_lease===lease){alias=data.p_alias;return {ok:true}}
  if(data.p_step==='resolve'&&data.p_alias===alias)return {native:ident}
  return {}
 }
 if(path.startsWith('ns_sites?'))return [{id:site,name:'Nord'}]
 if(path.startsWith('ns_organizations?'))return [{business_mode:'solo',display_name:'QA'}]
 if(path.startsWith('ns_devices?'))return [{id:path.includes(a)?dev:other}]
 if(path.startsWith('ns_legal_acceptances?'))return []
 if(path==='rpc/ns_cards_staff_v1')return invoke('ns_cards_staff_v1',data,init.headers.Authorization)
 throw Error('unexpected call')
}
async function fetch(url,init){
 if(url!==SUPABASE_URL+'/auth/v1/admin/users/'+uid||init.method!=='PUT'||!claim||updated||JSON.parse(init.body).password!==personal)throw Error()
 updated=true;return Response.json({id:uid})
}
