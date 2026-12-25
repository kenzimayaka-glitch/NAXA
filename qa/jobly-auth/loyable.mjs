import {createServer} from 'node:https'
import {randomUUID} from 'node:crypto'
import {readFileSync} from 'node:fs'
import {chromium} from 'playwright-core'
import {onRequest} from './pages.mjs'
import {createLoyableAuth} from './upstream.mjs'

const {API_URL:url,ANON_KEY:anonKey,SERVICE_ROLE_KEY:serviceKey,CHROME_BIN}=process.env
const endpoint='https://idupfjbkwjcavyisxteo.supabase.co/functions/v1/loyable-auth'
const env={LOYABLE_AUTH_URL:endpoint,LOYABLE_PUBLIC_KEY:'sb_publishable_fixture'}
const rawFetch=globalThis.fetch
let phase='init',origin,browser,server,requests=0,last='',reason=''
function check(condition,label){
  phase=label
  if(!condition)throw Error('Unexpected result')
  console.log('PASS',label)
}
const local=(target,options)=>{
  if(new URL(target).origin!=='http://127.0.0.1:54321')throw Error('Non-local transport')
  return rawFetch(target,{...options,redirect:'error'})
}
async function api(path,body,key=serviceKey,token=key) {
  const r=await local(url+path,{method:'POST',headers:{apikey:key,Authorization:'Bearer '+token,'Content-Type':'application/json'},body:JSON.stringify(body)})
  if(!r.ok)throw Error('Fixture')
  return r.status===200?r.json():null
}
async function enroll(login,role){
  const org=randomUUID(),member=randomUUID(),site=randomUUID()
  const email='ly-'+randomUUID()+'@example.invalid',password=randomUUID()+'Aa1!'
  const user=await api('/auth/v1/admin/users',{email,password,email_confirm:true})
  await api('/rest/v1/ly_auth_orgs',{id:org,name:'Fixture'})
  await api('/rest/v1/ly_auth_sites',{id:site,org_id:org,name:'Fixture'})
  await api('/rest/v1/ly_auth_accounts',{id:member,auth_user_id:user.id,login_id:login,auth_alias:email,org_id:org,display_name:'Fixture',role_code:role,password_change_required:false})
  if(role==='manager')await api('/rest/v1/ly_auth_scopes',{account_id:member,org_id:org,site_id:site})
  return {login,password,role,org,member,site}
}
async function serve(req,res){
  if(req.url==='/'){res.writeHead(200,{'Content-Type':'text/html'});res.end('<!doctype html><title>CI</title>');return}
  if(req.url==='/session.mjs'){res.writeHead(200,{'Content-Type':'text/javascript'});res.end(readFileSync('session.mjs'));return}
  if(!['/session/login','/session/refresh','/session/logout'].includes(req.url)){res.writeHead(404);res.end();return}
  const parts=[]
  for await (const part of req)parts.push(part)
  const request=new Request(origin+req.url,{method:'POST',headers:req.headers,body:Buffer.concat(parts)})
  const response=await onRequest({request,env})
  if(response.headers.get('cache-control')!=='no-store'||response.headers.get('x-loyable-relay-revision')!=='cf-relay-v4')throw Error('Relay')
  const body=await response.text()
  if(/"(?:(?:refresh|access)_token|password)"\s*:/.test(body))throw Error('Unexpected disclosure')
  res.writeHead(response.status,{'Content-Type':'application/json','Cache-Control':'no-store','Set-Cookie':response.headers.getSetCookie()})
  res.end(body)
}
async function context(){
  const ctx=await browser.newContext({ignoreHTTPSErrors:true})
  await ctx.route('**/*',r=>new URL(r.request().url()).origin===origin?r.continue():r.abort())
  const page=await ctx.newPage()
  await page.goto(origin)
  return {ctx,page}
}
const post=(page,action,other={})=>page.evaluate(async({action,other})=>{
  const response=await fetch('/session/'+action,{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({action,app_code:'loyable',...other})})
  return response.status
},{action,other})
const valid=(s,u)=>s.member_id===u.member&&s.organization_id===u.org&&s.role===u.role&&s.sites.length===1&&s.sites[0].id===u.site
const refresh=cookies=>cookies.find(c=>c.name==='__Host-ly-refresh')?.value
async function run() {
  check(url==='http://127.0.0.1:54321'&&anonKey&&serviceKey,'local Supabase')
  const handler=createLoyableAuth({url,anonKey,serviceKey,fetcher:local,diagnostic:s=>{reason=/^[a-z_]+$/.test(s)?s:'upstream'}})
  // Keep the Pages endpoint guard intact and route only its expected URL to the real N1 adapter in process.
  globalThis.fetch=async(target,init)=>{
    if(String(target)!==endpoint||init.redirect!=='manual')throw Error('Unapproved transport')
    requests++
    const result=await handler(new Request(target,init))
    last=String(result.status)
    return result
  }
  phase='provision'
  const owner=await enroll('LY-CI1001','owner'),manager=await enroll('LY-CI1002','manager')
  server=createServer({key:readFileSync('ci.key'),cert:readFileSync('ci.crt')},(req,res)=>serve(req,res).catch(()=>{res.writeHead(500);res.end()}))
  await new Promise(resolve=>server.listen(0,'127.0.0.1',resolve))
  origin='https://127.0.0.1:'+server.address().port
  phase='Chrome'
  browser=await chromium.launch({executablePath:CHROME_BIN,headless:true})
  for(const [user,remember] of [[owner,false],[manager,true]]){
    phase='browser '+user.role
    const {ctx,page}=await context()
    const before=requests
    check(await post(page,'login',{app_code:'naxa-services'})===400&&requests===before,'foreign application refused by Pages')
    check(await post(page,'refresh')===401,'no anonymous refresh')
    phase='login '+user.role
    const s=await page.evaluate(async([id,pw,save])=>(await import('/session.mjs')).login(id,pw,save),[user.login,user.password,remember])
    check(valid(s,user),'client login and grant '+user.role)
    const first=await ctx.cookies()
    check(first.length===4&&first.every(c=>c.secure&&c.httpOnly&&c.sameSite==='Strict'&&c.path==='/'&&c.name.startsWith('__Host-ly-')&&(remember?c.expires>0:c.expires===-1)),'cookie isolation and lifetime '+user.role)
    check(await page.evaluate(()=>!document.cookie&&!localStorage.length&&!sessionStorage.length),'no browser-readable credentials')
    await page.reload()
    phase='restore '+user.role
    const resumed=await page.evaluate(async()=>(await import('/session.mjs')).restore())
    const second=await ctx.cookies()
    check(valid(resumed,user)&&resumed.device_id===s.device_id&&refresh(first)&&refresh(second)&&refresh(first)!==refresh(second),'refresh rotation and grant '+user.role)
    const old=await context()
    await old.ctx.addCookies(first)
    check(await post(old.page,'refresh')===401&&(await old.ctx.cookies()).length===0,'prior refresh rejected and stale cookies cleared')
    await old.ctx.close()
    const out=await page.evaluate(async()=>(await import('/session.mjs')).request('logout'))
    check(out.signed_out&&(await ctx.cookies()).length===0,'logout clears cookies '+user.role)
    await ctx.addCookies(second)
    check(await post(page,'refresh')===401,'revoked device cannot resume')
    await ctx.close()
  }
  phase='foreign account'
  // A real disposable Auth account from another app has no Loyable device or membership.
  const email=randomUUID()+'@example.invalid',password=randomUUID()+'Aa1!'
  await api('/auth/v1/admin/users',{email,password,email_confirm:true,app_metadata:{client:'naxa-services'}})
  const foreign=await api('/auth/v1/token?grant_type=password',{email,password},anonKey)
  const {ctx,page}=await context()
  await ctx.addCookies([
    {name:'__Host-ly-access',value:foreign.access_token},
    {name:'__Host-ly-refresh',value:foreign.refresh_token},
    {name:'__Host-ly-remember',value:'yes'},
    {name:'__Host-ly-device',value:randomUUID()}
  ].map(c=>({...c,url:origin+'/',secure:true,httpOnly:true,sameSite:'Strict'})))
  const before=requests
  check(await post(page,'refresh')===401&&requests===before+1&&(await ctx.cookies()).length===0,'valid Auth session from another application refused by N1')
  await api('/auth/v1/logout?scope=local',{},anonKey,foreign.access_token)
  await ctx.close()
}
try{await run()}catch{
  console.error('Failure',phase,'upstream status',last,'stage',reason)
  process.exitCode=1
}finally{
  await browser?.close()
  server?.closeAllConnections()
  server?.close()
}
