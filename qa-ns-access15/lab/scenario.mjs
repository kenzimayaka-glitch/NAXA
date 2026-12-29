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
 const raw=body()
 assert.equal((await current(opts)(request(admin,raw))).status,403)
 assert.equal((await provision(raw,tech)).status,403)
 assert.equal((await provision({...raw,customer_consent:false})).status,403)
 assert.equal((await q('select * from ns_control_private.promoter_requests')).length,0)
 const caps=await (await provision({action:'capabilities'})).json()
 assert(caps.applications.some(x=>x.code===app&&x.services_activation_version===1))
 mark('NS_STAFF_CONSENT_AND_FLAG')
 const {owner,ack}=await create()
 const d=device(),personal=alias(),secret=password()
 const other=await create()
 await activate({...ack,activation_code:ack.activation_code.replace(/^./,x=>(Number(x)+1)%10)},personal,secret,400)
 assert((await activate(ack,personal,secret)).activated)
 await activate(ack,personal,secret,400)
 const user=await login(personal,secret,d)
 const org=owner.org_id,site=owner.site_id
 assert.equal(user.account.role_code,'promoter')
 assert.equal(user.account.member_id,owner.member_id)
 assert.equal(user.account.organization_id,org)
 assert.deepEqual(user.account.active_site_ids,[site])
 assert(!user.require_password_change)
 const state=await (await provision({app,action:'status',request_id:ack.request_id,services_activation_version:1})).json()
 assert(state.status==='activation_unavailable'&&!state.activation_code&&!state.temporary_password)
 const revoked=await post('/rest/v1/rpc/ns_control_promoter_activation',{p_step:'revoke',p_login:other.ack.login_id,p_digest:null,p_claim:null},service,service)
 assert((await revoked.json()).ok)
 await activate(other.ack,alias(),password(),400)
 mark('NS_PROMOTER_ACTIVATED_ORG_SITE_REPLAY_REVOKED')
 await call(user,'update_organization_profile',{display_name:'Atelier QA',business_mode:'multi_site_network',default_locale:'fr'})
 const b=(await call(user,'create_site',{code:'SITE02',name:'Deux'},201)).site.id
 const resume=await refresh(user,d)
 assert.deepEqual(resume.account.active_site_ids.sort(),[site,b].sort())
 assert.equal(resume.account.organization_id,org)
 const station=async(code)=>(await call(resume,'create_workstation',{site_id:site,code,name:'Test',kind:'pressing_counter',capacity:1},201)).workstation.id
 const post1=await station('A01'),post2=await station('A02')
 const at=site_id=>({scope_type:'site',site_id})
 const seat=(site_id,workstation_id)=>({scope_type:'workstation',site_id,workstation_id})
 const grant=(by,role_code,scopes,expected=200)=>call(by,'provision_member',{role_code,scopes,display_name:'Test '+role_code},expected)
 await grant(resume,'promoter',[at(site)],403)
 await grant(resume,'cashier',[at(other.owner.site_id)],400)
 await grant(resume,'cashier',[seat(b,post1)],400)
 assert.equal((await call(resume,'list_staff_b1')).members.length,0)
 mark('NS_TWO_SITES_FOREIGN_AND_WRONG_STATION_DENIED')
 const join=async(by,role,scopes)=>{
   const access=await grant(by,role,scopes)
   assert(access.password_change_required&&access.account_created&&access.temporary_password)
   const name=alias(),pwd=password(),phone=device()
   const first=await login(access.login_id,access.temporary_password,phone)
   assert(first.require_password_change)
   await call(first,'list_own_devices',{},401)
   await call(first,'change_password',{current_password:access.temporary_password,new_password:pwd,personal_login:name,refresh_token:first.refresh_token})
   const result=await login(name,pwd,phone)
   assert(!result.require_password_change&&result.account.organization_id===org&&result.account.role_code===role)
   const [member]=await q('select account_id from ns_members where org_id=$1 and id=$2',[org,result.account.member_id])
   return {...result,name,pwd,phone,account_id:member.account_id,login_id:access.login_id}
 }
 const manager=await join(resume,'site_manager',[at(site)])
 await grant(manager,'site_manager',[at(site)],403)
 await grant(manager,'cashier',[at(b)],403)
 const cashier=await join(manager,'cashier',[at(site)])
 assert.deepEqual(cashier.account.active_site_ids,[site])
 await grant(cashier,'receptionist',[at(site)],403)
 await call(cashier,'list_workstations',{site_id:b},403)
 await call(manager,'suspend_staff_b1',{member_id:cashier.account.member_id},403)
 const operator=await join(manager,'pressing_operator',[seat(site,post1)])
 assert.deepEqual(operator.account.active_site_ids,[])
 assert.deepEqual((await call(operator,'list_workstations',{site_id:site})).workstations.map(x=>x.id),[post1])
 assert.notEqual(post1,post2)
 mark('NS_ASSIGNED_STAFF_CHANGE_ALIAS_ROLE_STATION')
 const multi=await join(resume,'accountant',[at(site),at(b)])
 assert.deepEqual(multi.account.active_site_ids.sort(),[site,b].sort())
 assert.equal((await call(resume,'list_staff_b1')).members.length,4)
 const revoke=u=>({account_id:u.account_id,installation_id:u.phone.installation_id})
 await call(null,'request_recovery',{identifier:multi.name})
 const before=await call(manager,'list_recovery_requests',{},200,previous)
 assert.equal(before.requests.length,1)
 assert.equal((await call(manager,'list_recovery_requests')).requests.length,0)
 const pending=(await call(resume,'list_recovery_requests')).requests
 assert.equal(pending.length,1)
 await call(manager,'complete_recovery',{recovery_request_id:pending[0].id,identity_check_method:'qa',identity_check_note:'Simulation de contrôle'},403)
 await call(manager,'revoke_device',revoke(multi),403)
 await call(manager,'revoke_device',{account_id:other.owner.account_id,installation_id:d.installation_id},403)
 assert.equal((await call(multi,'list_own_devices')).devices.length,1)
 mark('NS_MULTI_SCOPE_RECOVERY_AND_DEVICE_BEFORE_AFTER')
 await q("update ns_organizations set status='suspended' where id=$1",[org])
 await call(resume,'list_staff_b1',{},200,previous)
 await call(resume,'list_staff_b1',{},403)
 await grant(resume,'cashier',[at(site)],401)
 await login(personal,secret,device(),403)
 await refresh(operator,operator.phone,403)
 await q("update ns_organizations set status='active' where id=$1",[org])
 assert.equal((await call(resume,'list_staff_b1')).members.length,4)
 await q("update ns_sites set status='suspended' where id=$1",[site])
 await call(manager,'revoke_device',revoke(cashier),403)
 await call(cashier,'list_workstations',{site_id:site},404)
 await q("update ns_sites set status='active' where id=$1",[site])
 mark('NS_ORGANIZATION_SITE_SUSPENSION_BEFORE_AFTER')
 assert((await call(manager,'revoke_device',revoke(cashier))).revoked)
 await call(cashier,'list_own_devices',{},401)
 await refresh(cashier,cashier.phone,401)
 const [gone]=await q('select * from ns_devices where id=$1',[cashier.device_id])
 assert(gone.revoked_at&&!gone.remember_device&&!gone.session_id&&!gone.refresh_token_hash)
 const [audit]=await q("select * from ns_audit_events where action_code='device.revoked' and object_id=$1",[cashier.device_id])
 assert(audit.actor_member_id===manager.account.member_id&&audit.org_id===org)
 const back=await login(cashier.login_id,cashier.pwd,cashier.phone)
 assert.equal(back.account.member_id,cashier.account.member_id)
 await call(cashier,'list_own_devices',{},401)
 await q("update ns_members set status='suspended' where id=$1",[back.account.member_id])
 await call(back,'list_own_devices',{},401)
 await login(cashier.name,cashier.pwd,cashier.phone,403)
 await refresh(back,cashier.phone,403)
 assert.equal((await call(multi,'list_own_devices')).devices.length,1)
 mark('NS_REVOKED_DEVICE_AUDIT_RELOGIN_AND_MEMBER_SUSPENSION')
 const id=randomUUID()
 await call(resume,'subscription_admin_device_status',{device_id:id},403)
 const session=JSON.parse(Buffer.from(admin.token.split('.')[1],'base64url')).session_id
 await q("insert into ns_subscription_admin_devices values ($1,$2,'orange_money',$3,'QAONLY',true,true)",[id,admin.actor,session])
 const status=(actor,expected)=>call({access_token:actor.token},'subscription_admin_device_status',{device_id:id},expected)
 assert.deepEqual((await status(admin,200)).device_status,{id,channel:'orange_money'})
 await status(tech,403)
 await call(resume,'subscription_admin_device_status',{device_id:id},403)
 await q('update ns_subscription_admin_devices set active=false where id=$1',[id])
 await status(admin,403)
 mark('NS_BENEFICIARY_SEPARATION_STATUS_ONLY')
}finally{await db.end()}
