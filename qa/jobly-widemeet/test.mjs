import {login,refreshSession,authorizedRequest,workspaceAccess} from './session.mjs'
import {randomUUID} from 'node:crypto'
const api=process.env.SUPABASE_URL
const service=process.env.SUPABASE_SERVICE_ROLE_KEY
const edge='http://127.0.0.1:8000'
const origin='https://widemeet.example'
const base='https://idupfjbkwjcavyisxteo.supabase.co/functions/v1/widemeet-auth'
let stage='loopback'
function check(test,name){
 stage=name
 if(!test)throw Error('failed')
 console.log('PASS',name)
}
async function write(path,body,method='POST'){
 stage='seed '+path.split('?')[0]
 const r=await fetch(api+path,{method,redirect:'error',headers:{apikey:service,authorization:'Bearer '+service,'content-type':'application/json'},body:JSON.stringify(body)})
 if(!r.ok)throw Error('fixture')
 return r
}
async function provision(n){
 const id=randomUUID(),workspace=randomUUID(),installation=randomUUID(),password=randomUUID()+'!aA',email='qa'+n+'@example.com',identifier='WM-TEST000'+n
 const auth=await write('/auth/v1/admin/users',{email,password,email_confirm:true})
 const user=(await auth.json()).id
 await write('/rest/v1/wm_accounts',{id,auth_user_id:user,login_id:identifier,auth_alias:email,display_name:'Demo'})
 await write('/rest/v1/wm_workspaces',{id:workspace,kind:'individual',name:'Demo '+n})
 await write('/rest/v1/wm_memberships',{account_id:id,workspace_id:workspace,role:'owner'})
 return {id,workspace,installation,password,identifier}
}
function route(cookie=''){
 let current=cookie
 const send=async(url,options)=>{
   const path=String(url)
   if(!path.startsWith(base+'/'))throw Error('scope')
   const headers=new Headers(options.headers)
   headers.set('origin',origin)
   if(current)headers.set('cookie',current)
   const r=await fetch(edge+'/widemeet-auth'+path.slice(base.length),{...options,headers,redirect:'error'})
   console.log('HTTP',path.slice(base.length),r.status)
   const next=r.headers.get('set-cookie')
   if(next){
     if(!next.includes('Secure; HttpOnly; SameSite=Strict')||!next.startsWith('__Host-widemeet_refresh='))throw Error('cookie')
     current=next.split(';')[0]
   }
   if(r.status!==204 && 'refresh_token' in await r.clone().json())throw Error('web refresh material')
   return r
 }
 return {send,read:()=>current}
}
async function main(){
 check(api==='http://127.0.0.1:54321','isolated auth and SQL')
 const a=await provision(1),b=await provision(2)
 const first=route(),second=route()
 stage='web login'
 const signIn=(u,client)=>login(base,u.identifier,u.password,client.send,()=>u.installation,true)
 const sa=await signIn(a,first),sb=await signIn(b,second)
 check(sa.member_id===a.id&&sb.member_id===b.id&&sa.workspaces.length===1&&sb.workspaces.length===1,'two real web logins')
 check(!!workspaceAccess(sa,a.workspace)&&!workspaceAccess(sa,b.workspace)&&!!workspaceAccess(sb,b.workspace)&&!workspaceAccess(sb,a.workspace),'separate workspaces')
 check(sa.refresh_available&&!!first.read()&&sa.access_token.length===64,'opaque access with protected cookie')
 const renew=(c,device)=>refreshSession(base,c.send,()=>device)
 const denied=async p=>p.then(()=>false,e=>e.message==='REFRESH_REJECTED')
 check(await denied(renew(route(first.read()),b.installation)),'different installation refused')
 const prior=first.read(),x=route(prior),y=route(prior)
 const results=await Promise.allSettled([renew(x,a.installation),renew(y,a.installation)])
 const winner=results.findIndex(r=>r.status==='fulfilled')
 check(winner!==-1&&results[1-winner].reason?.message==='REFRESH_REJECTED','one winner for two concurrent renewals')
 const active=results[winner].value,client=[x,y][winner]
 check(active.device_id!==sa.device_id&&active.member_id===a.id&&client.read()!==prior,'rotation bound to the same member')
 check(await denied(renew(route(prior),a.installation)),'old cookie refused')
 const last=client.read()
 await authorizedRequest(base,'logout',{},active.access_token,client.send)
 check(await denied(renew(route(last),a.installation)),'logout terminates renewal')
 const good=await renew(second,b.installation)
 check(good.member_id===b.id,'other account still active')
 await write('/rest/v1/wm_memberships?account_id=eq.'+b.id,{enabled:false},'PATCH')
 check(await denied(renew(second,b.installation)),'membership revocation effective')
}
main().catch(()=>{console.error('Failed phase',stage);process.exitCode=1})
