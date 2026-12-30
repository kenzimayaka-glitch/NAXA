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
 const d=device(),personal=alias(),secret=password()
 assert((await activate(ack,personal,secret)).activated)
 const user=await login(personal,secret,d)
 const org=owner.org_id,site=owner.site_id
 assert.equal(user.account.role_code,'promoter')
 assert.equal(user.account.member_id,owner.member_id)
 assert.equal(user.account.organization_id,org)
 assert.deepEqual(user.account.active_site_ids,[site])
 assert(!user.require_password_change)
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
 const revoke=u=>({account_id:u.account_id,installation_id:u.phone.installation_id})
const role='workstation_manager'
assert.equal((await call(manager,'list_workstations',{site_id:site})).exclusive_assignment_version,1)
await grant(manager,role,[at(site)],400)
await grant(manager,role,[seat(site,post1),at(site)],400)
await grant(manager,role,[seat(site,post1),seat(site,post2)],400)
await grant(manager,role,[seat(site,post1),seat(site,post1)],400)
await grant(manager,role,[seat(site,randomUUID())],400)
await grant(manager,role,[seat(b,post1)],403)
mark('NS_POST_GRANT')
const own=await join(manager,role,[seat(site,post1)])
assert.deepEqual(own.account.active_site_ids,[])
const read=()=>call(own,'my_workstation')
assert.equal((await read()).workstation.id,post1)
const list=await call(own,'list_workstations',{site_id:site})
assert.equal(list.exclusive_assignment_version,0)
assert.deepEqual(list.workstations.map(x=>x.id),[post1])
await call(own,'my_workstation',{workstation_id:post2},403)
await call(manager,'my_workstation',{},403)
mark('NS_POST_OWN')
await q("update ns_workstations set status='inactive' where id=$1",[post1])
await call(own,'my_workstation',{},403)
await grant(manager,role,[seat(site,post1)],400)
await q("update ns_workstations set status='active' where id=$1",[post1])
assert.equal((await read()).workstation.id,post1)
mark('NS_POST_ACTIVE')
await q("update ns_sites set status='suspended' where id=$1",[site])
await call(own,'my_workstation',{},403)
await q("update ns_sites set status='active' where id=$1",[site])
assert.equal((await read()).workstation.id,post1)
mark('NS_POST_PARENT')
assert((await call(resume,'revoke_device',revoke(own))).revoked)
await call(own,'my_workstation',{},401)
mark('NS_POST_REVOKED')
}finally{await db.end()}
