import {randomUUID} from 'node:crypto'
import {login,logout} from './vigil.mjs'
import {onRequest} from './kiosk.mjs'

const {API_URL,ANON_KEY,SERVICE_ROLE_KEY}=process.env
const send=globalThis.fetch
const family='https://idupfjbkwjcavyisxteo.supabase.co'
const app='https://kiosko.example'
let phase='initialisation'
function check(ok,label){
  phase=label
  if(!ok) throw Error('fixture')
  console.log('PASS',label)
}
async function post(path,data,key){
  const r=await send(API_URL+path,{method:'POST',redirect:'error',headers:{apikey:key,authorization:'Bearer '+key,'Content-Type':'application/json'},body:JSON.stringify(data)})
  if(!r.ok)throw Error('local '+r.status)
  return r
}
async function run(){
  check(API_URL==='http://127.0.0.1:54321' && !!ANON_KEY && !!SERVICE_ROLE_KEY,'loopback')
  // Redirect only the expected public family client to the disposable server.
  globalThis.fetch=(input,opts)=>{
    const u=new URL(input), h=new Headers(opts.headers)
    if(u.origin!==family || h.get('apikey')!=='sb_publishable_local')throw Error('unexpected transport')
    h.set('apikey',ANON_KEY)
    return send(API_URL+u.pathname+u.search,{...opts,headers:h,redirect:'error'})
  }
  const users=[]
  for(const client of ['vigil','vigil','kiosko']){
    phase='create user '+users.length
    const email=randomUUID()+'@example.com',password='Az!'+randomUUID()
    const {id}=await (await post('/auth/v1/admin/users',{email,password,email_confirm:true,app_metadata:{client}},SERVICE_ROLE_KEY)).json()
    if(client==='vigil')await post('/rest/v1/sec_sites',{owner_id:id,name:'demo'},SERVICE_ROLE_KEY)
    users.push({id,email,password})
  }
  const env={KIOSKO_WEB_ORIGIN:app,VITE_KIOSKO_RPC_ORIGIN:family,VITE_KIOSKO_PUBLISHABLE_KEY:'sb_publishable_local'}
  function session(method,token,cookie=''){
    const headers={origin:app,'content-type':'application/json',cookie}
    return onRequest({request:new Request(app+'/api/session',{method,headers,body:token ? JSON.stringify({access_token:token}):undefined}),env})
  }
  for(const user of users.slice(0,2)){
    phase='Vigil authentication'
    const s=await login(user.email,user.password)
    check(s.sites.length===1 && s.sites[0].owner_id===user.id && s.userId===user.id,'Vigil isolated site')
    check((await session('POST',s.accessToken)).status===401,'Vigil session denied by Kiosko')
    await logout(s)
    check(true,'Vigil logout confirmed')
  }
  const {id,email,password}=users[2]
  phase='Kiosko authentication'
  const {access_token}=await (await post('/auth/v1/token?grant_type=password',{email,password},ANON_KEY)).json()
  const r=await session('POST',access_token)
  check(r.ok && (await r.json()).actor===id,'Kiosko identity verified')
  const cookie=r.headers.get('set-cookie')
  check(cookie && /HttpOnly; Secure; SameSite=Strict/.test(cookie),'Kiosko protected cookie')
  const me=await session('GET',null,cookie.split(';')[0])
  check(me.ok && (await me.json()).actor===id,'Kiosko session restored')
  let denied=false
  try{await login(email,password)}catch(e){denied=e.message==='SECURITY_ACCESS_DENIED'}
  check(denied,'Kiosko account refused by Vigil')
  const out=await session('DELETE',null,cookie.split(';')[0])
  check(out.ok && /Max-Age=0/.test(out.headers.get('set-cookie')),'Kiosko cookie expired')
}
run().catch(()=>{console.error('Failed step',phase);process.exitCode=1})
