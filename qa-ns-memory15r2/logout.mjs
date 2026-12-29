// Disposable Jobly test only. All HTTP destinations locked to the local CLI.
import assert from 'node:assert/strict'
import {randomUUID,randomBytes} from 'node:crypto'
import {appendFileSync} from 'node:fs'
import pg from 'pg'
import {createClientProvisionHandler as current} from '../supabase/functions/naxa-control-client-provision/handler.mjs'
const {API_URL:url,ANON_KEY:anon,SERVICE_ROLE_KEY:service,DB_URL}=process.env
assert.equal(process.env.GITHUB_REPOSITORY,'kenzimayaka-glitch/NAXA')
assert.equal(url,'http://127.0.0.1:54321')
assert.equal(new URL(DB_URL).host,'127.0.0.1:54322')
assert(anon && service && service!==anon)
const db=new pg.Client({connectionString:DB_URL})
await db.connect()
const q=async(sql,args=[]) => (await db.query(sql,args)).rows
const mark=x=>appendFileSync('events',x+'\n')
const network=globalThis.fetch
globalThis.fetch=async (path,init)=>{
 const u=new URL(path)
 assert.equal(u.origin,url)
 const res=await network(u,{...init,redirect:'error'})
 if (!res.ok) {
   mark('HTTP_'+res.status)
   const category=u.pathname.split('/').pop()
   if(/^ns_[a-z_]+$/.test(category))mark('MN_HTTP_'+category.toUpperCase()+'_'+res.status)
   if (u.pathname.endsWith('kiosko_owner_request_v1')) {
      const err=await res.clone().json().catch(()=>({}))
      if (/^[0-9A-Z]{5}$/.test(err.code||'')) mark('KIOSKO_'+err.code+'_DIAGNOSTIC')
   }
 }
 return res
}
const post=async(path,body,token,key=anon)=>fetch(url+path,{method:'POST',headers:{apikey:key,authorization:'Bearer '+token,'content-type':'application/json'},body:JSON.stringify(body)})
const password=()=>randomBytes(20).toString('hex')+'Aa9!'
async function staff(role){
 const email=randomUUID()+'@example.invalid', secret=password()
 const res=await post('/auth/v1/admin/users',{email,password:secret,email_confirm:true,app_metadata:{app_code:'naxa-control'}},service,service)
 assert(res.ok)
 const actor=(await res.json()).id
 await q('insert into naxa_control_private.operators(user_id,role_code,active) values($1,$2,true)',[actor,role])
 const login=await post('/auth/v1/token?grant_type=password',{email,password:secret},anon)
 assert(login.ok)
 return {actor,token:(await login.json()).access_token}
}


// All requests forced through the disposable localhost transport above.
try{
 const app='naxa-services'
 const admin=await staff('administrator'),tech=await staff('technical')
 const env={NS_AUTH_ALIAS_DOMAIN:'example.invalid',SUPABASE_URL:url,SUPABASE_ANON_KEY:anon,SUPABASE_SERVICE_ROLE_KEY:service}
 let auth
 globalThis.Deno={env:{get:k=>env[k]},serve:fn=>{auth=fn}}
 await import('../supabase/functions/naxa-services-auth/baseline.ts')
 const previous=auth
 await import('../supabase/functions/naxa-services-auth/index.ts')
 const opts={url,anon,service,enabledApps:[app]}
 const body=()=>({action:'create',app,request_id:randomUUID(),services_activation_version:1,identity_verified:true,customer_consent:true,owner:'Synthetic Owner',organization:'Synthetic Services'})
 const request=(actor,payload)=>new Request(url+'/functions/v1/naxa-control-client-provision',{method:'POST',headers:{authorization:'Bearer '+actor.token},body:JSON.stringify(payload)})
 const my=current({...opts,servicesActivationVersion:1})
 const provision=(b,who=admin)=>my(request(who,b))
 const device=()=>({installation_id:randomUUID(),platform:'android',label:'Atelier QA'})
 const call=async(user,action,data={},expected=200,gateway=auth)=>{
   const r=await gateway(request({token:user?.access_token??anon},{app_code:app,action,...data}))
   if (r.status!==expected) mark('NS_'+action.toUpperCase()+'_'+r.status+'_EXPECTED_'+expected)
   assert.equal(r.status,expected)
   const out=await r.json()
   if(expected>=400) assert(!out.access_token&&!out.refresh_token&&!out.activation_code&&!out.temporary_password)
   return out
 }
 const login=(identifier,secret,d,expected=200)=>call(null,'login',{identifier,password:secret,device:d,remember_device:true},expected)
 const refresh=(user,device,expected=200)=>call(null,'refresh',{refresh_token:user.refresh_token,device,remember_device:true},expected)
 const activate=(ack,personal_login,new_password,expected=200)=>call(null,'activate_promoter',{identifier:ack.login_id,activation_code:ack.activation_code,personal_login,new_password},expected)
 const alias=()=> 'atelier.'+randomBytes(5).toString('hex')
 const create=async()=>{
   const draft=body()
   const r=await provision(draft)
   assert.equal(r.status,200)
   const ack=await r.json()
   assert(ack.ok && ack.require_activation && !ack.temporary_password && ack.request_id===draft.request_id)
   assert(/^\d{6}$/.test(ack.activation_code)&&Date.parse(ack.activation_expires_at)>Date.now())
   const [owner]=await q('select * from ns_control_private.promoter_requests where id=$1',[draft.request_id])
   assert(owner.org_id&&owner.member_id&&owner.site_id&&owner.account_id&&owner.login_id===ack.login_id)
   return {owner,ack}
 }
 const {owner,ack}=await create()
 const one=device(),two=device(),name=alias(),secret=password()
 assert((await activate(ack,name,secret)).activated)
 const first=await login(name,secret,one)
 const second=await login(name,secret,two)
 const updated=await refresh(first,one)
 assert.equal(updated.device_id,first.device_id)
 const receipt=await call(updated,'logout',{device:one})
 assert.equal(receipt.signed_out,true)
 const [record]=await q('select revoked_at,remember_device from ns_devices where id=$1',[updated.device_id])
 assert(record.revoked_at && !record.remember_device)
 const [audit]=await q("select actor_member_id,org_id from ns_audit_events where action_code='session.logout' and object_id=$1",[updated.device_id])
 assert.equal(audit.actor_member_id,owner.member_id)
 assert.equal(audit.org_id,owner.org_id)
 mark('NS_SIGNOUT_RECEIPT_DEVICE_AUDIT')
 await call(updated,'list_own_devices',{},401)
 await refresh(updated,one,401)
 const live=await refresh(second,two)
 assert.equal(live.account.member_id,owner.member_id)
 assert.equal(live.device_id,second.device_id)
 const devices=(await call(live,'list_own_devices')).devices
 assert.equal(devices.filter(row=>!row.revoked_at).length,1)
 assert.equal(devices.filter(row=>row.current).length,1)
 mark('NS_SIGNOUT_LOCAL_SCOPE_REPLAY_DENIED_SECOND_ACTIVE')
}finally{await db.end()}
