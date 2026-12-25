import {createHash,randomUUID} from 'node:crypto'
import {client} from '../../integration/FAMILLE-NAXA/apps/web/grillad/src/connected-api.mjs'
import {handle} from '../../integration/FAMILLE-NAXA/supabase/functions/grillad/handler.mjs'

const {API_URL:url,ANON_KEY:key,SERVICE_ROLE_KEY:service}=process.env
const route='https://idupfjbkwjcavyisxteo.supabase.co/functions/v1/grillad'
const origin='https://fixture.example'
let phase='init', issued=0
const transport=globalThis.fetch
globalThis.fetch=async()=>{throw Error('Local transport required')}
function local(target,opts) {
  const u=new URL(target)
  if(u.origin!=='http://127.0.0.1:54321')throw Error('Non-local target')
  return transport(u,{...opts,redirect:'error'})
}
function check(ok,label) {
  phase=label
  if(!ok)throw Error('Failed check')
  console.log('PASS',label)
}
const env={url,key,service,origins:[origin],extendedRoutes:[]}
const send=client(route,'sb_publishable_fixture',async(target,options)=>{
  if(target!==route||options.method!=='POST')throw Error('Unexpected route')
  const request=new Request(target,{...options,headers:{...options.headers,origin}})
  const reply=await handle(request,env,local)
  if(reply.headers.get('cache-control')!=='no-store'||reply.headers.get('access-control-allow-origin')!==origin)throw Error('Transport')
  return reply
})
async function admin(path,body) {
  const r=await local(url+path,{method:'POST',headers:{apikey:service,authorization:'Bearer '+service,'content-type':'application/json'},body:JSON.stringify(body)})
  if(!r.ok)throw Error('Fixture')
  return r
}
async function provision(grant) {
  const request=randomUUID(), name='gr-'+request.replaceAll('-','').slice(0,20)
  const digest=createHash('sha256').update('grillad:internal:'+name).digest('hex')
  const password=randomUUID()+'A1!'
  const user=await (await admin('/auth/v1/admin/users',{
    email:'grillad-'+digest.slice(0,48)+'@accounts.grillad.invalid',email_confirm:true,password,
    app_metadata:{grillad_internal:true,grillad_username:name,control_client_request:request,grillad_central_phone_hash:digest}
  })).json()
  if(!user.id)throw Error('No user')
  if(grant)await admin('/rest/v1/grillad_grants_fixture',{uid:user.id,...grant})
  return {id:user.id,login:{action:'login',phone:name,password,installation:randomUUID(),platform:'web'}}
}
async function denied(request,status,code,label){
  phase=label
  let rejected=false
  try{await request()}catch(e){rejected=e.status===status&&e.message===code}
  check(rejected,label)
}
async function run(){
  check(url==='http://127.0.0.1:54321'&&key&&service,'disposable Auth and PostgREST')
  const org=randomUUID(),site=randomUUID(),foreign={org:randomUUID(),site:randomUUID()}
  phase='synthetic identities'
  const owner=await provision({org,site,role:'owner'})
  const seller=await provision({org,site,role:'seller'})
  const outsider=await provision({...foreign,role:'owner'})
  const unassigned=await provision()
  await denied(()=>send({action:'workspace'}),401,'SESSION','no anonymous workspace')
  await denied(()=>send(unassigned.login),403,'NO_WORKSPACE','no grant, session denied')
  const capability={action:'employee_delegation_capability',org,site}
  for(const [u,role,scope] of [[owner,'owner',{org,site}],[seller,'seller',{org,site}],[outsider,'owner',foreign]]){
    phase='login '+role
    const s=await send(u.login)
    check(s.user_id===u.id&&s.access&&s.refresh&&s.sites.length===1&&s.sites[0].uid===u.id&&s.sites[0].role===role&&s.sites[0].org===scope.org,'correct login scope '+role)
    const rows=await send({action:'workspace'},s.access)
    check(rows.length===1&&rows[0].uid===u.id&&rows[0].site===scope.site,'isolated workspace '+role)
    if(u===owner){
      const off=await send(capability,s.access)
      check(off.enabled===false,'provider unavailable by default')
      // Simulate readiness only. No real delegation or external request is allowed.
      env.employeeDelegationProvider={ready:async()=>true,issue:async()=>{issued++;throw Error('No issuance')}}
      const allowed=await send(capability,s.access)
      check(allowed.enabled&&allowed.roles.includes('seller')&&allowed.sites.length===1&&allowed.sites[0]===site,'owner can read delegation capability')
    } else {
      await denied(()=>send(capability,s.access),403,'DELEGATION_DENIED',u===seller?'seller cannot delegate':'owner from other organization denied')
    }
    phase='refresh '+role
    const fresh=await send({action:'refresh',refresh:s.refresh})
    check(fresh.user_id===u.id&&fresh.sites.length===1&&fresh.sites[0].role===role&&fresh.sites[0].site===scope.site,'renewed session retains scope '+role)
    check(await send({action:'logout'},fresh.access)===true,'local logout '+role)
  }
  check(issued===0,'no credential issued')
}
run().catch(error=>{
  console.error('Failed step',phase,Number.isInteger(error?.status)?error.status:'fixture')
  process.exitCode=1
})
