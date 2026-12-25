import {createServer} from 'node:https'
import {readFileSync} from 'node:fs'
import {randomUUID as uuid,randomBytes} from 'node:crypto'
import {once} from 'node:events'
import pg from 'pg'
import {createBootikService,verifier} from './service.mjs'
import {createEdgeHandler} from './edge-handler.mjs'
import {login,authorizedRequest,permitsOffline} from './client/session.mjs'
import {operation} from './client/operations.mjs'

const origin='https://bootik.example'
const app=uuid()
let phase='local socket',pool,server
async function run(){
  if(process.env.PGHOST!==process.cwd())throw Error()
  pool=new pg.Pool({host:process.cwd(),database:'postgres',max:4})
  const query=(sql,args)=>pool.query(sql,args)
  const measured={query:async(...args)=>{try{return await pool.query(...args)}catch(e){if(/^[0-9A-Z]{5}$/.test(e.code))console.log("PostgreSQL",e.code);throw e}}}
  const service=createBootikService(measured,{requireLegalDocuments:true})
  const handler=createEdgeHandler({origin,enabled:true,getService:async()=>service})
  server=createServer({key:readFileSync('local.key'),cert:readFileSync('local.crt')},async (req,res)=>{
    try{
      let body=''
      for await(const chunk of req)body+=chunk
      const url='https://127.0.0.1:'+server.address().port+req.url
      const result=await handler(new Request(url,{method:req.method,headers:req.headers,body}))
      res.writeHead(result.status,Object.fromEntries(result.headers))
      res.end(await result.text())
    }catch{res.writeHead(500);res.end()}
  })
  server.listen(0,'127.0.0.1')
  await once(server,'listening')
  const base='https://127.0.0.1:'+server.address().port+'/functions/v1/bootik-gateway'
  async function local(url,options){
    if(!String(url).startsWith(base+'/')||new URL(url).origin!==new URL(base).origin)throw Error()
    return fetch(url,{...options,headers:{...options.headers,origin},redirect:'error'})
  }
  function check(ok,label){phase=label;if(!ok)throw Error();console.log('PASS',label)}
  async function seed(){
    const org=uuid(),id=uuid(),site=uuid(),identifier='bk-'+uuid(),password=uuid()+'Az!',salt=randomBytes(16).toString('hex')
    const values=[org,app,id]
    await query("insert into bootik.bk_members values($1,$2,$3,true,'manager')",values)
    await query("insert into bootik.bk_member_functions values($1,$2,$3,'site_manager')",values)
    await query("insert into bootik.bk_locations values($1,$2,$3,'Demo')",[site,org,app])
    await query("insert into bootik.bk_member_sites(organization_id,app_id,user_id,location_id) values($1,$2,$3,$4)",[...values,site])
    await query("insert into bootik.bk_member_resource_rules values($1,$2,$3,$4,'territory',array[]::uuid[])",[...values,site])
    await query("insert into bootik.bk_credentials values($1,$2,$3,$4,$5,$6)",[...values,identifier,salt,await verifier(password,salt)])
    await query("insert into bootik.bk_onboarding values($1,$2,$3,now(),now())",values)
    return {org,id,site,identifier,password}
  }
  phase='seed two organizations'
  const [a,b]=await Promise.all([seed(),seed()])
  phase='positive Web login'
  for(const x of [a,b]){
    x.session=await login(base,x.identifier,x.password,local)
    const s=x.session
    check(s.organization_id===x.org && s.member_id===x.id && s.sites.length===1 && s.sites[0].id===x.site,'authenticated member and single site')
    check(permitsOffline(s,x.site)&&!permitsOffline(s,x===a?b.site:a.site),'offline lease restricted to assigned site')
    const state=await authorizedRequest(base,'onboarding-state',{},s.access_token,local)
    check(state.discovery_completed&&state.tour_completed,'existing member session restored')
  }
  const update=(x,site,enabled)=>operation(base,x.session,site,'notification-preference',{approval_enabled:enabled},local)
  for(const [x,y,enabled] of [[a,b,true],[b,a,false]]){
    phase='own site preference'
    const result=await update(x,x.site,enabled)
    check(result.approval_enabled===enabled,'own preference acknowledged')
    let refused=false
    try{await update(x,y.site,!enabled)}catch(e){refused=e.message==='SCOPE_DENIED'}
    check(refused,'Web client refuses other site')
    const r=await local(base+'/operation',{method:'POST',headers:{'Content-Type':'application/json',Authorization:'Bearer '+x.session.access_token},body:JSON.stringify({app_id:'BOOTIK',site_id:y.site,action:'notification-preference',payload:{approval_enabled:!enabled}})})
    check(r.status===403 && (await r.json()).error==='REQUEST_REJECTED','server refuses cross-organization preference')
  }
  const rows=(await query('select * from bootik.bk_notification_preferences')).rows
  check(rows.length===2 && rows.some(r=>r.organization_id===a.org&&r.user_id===a.id&&r.approval_enabled) && rows.some(r=>r.organization_id===b.org&&r.user_id===b.id&&!r.approval_enabled),'PostgreSQL retained both independent values')
  phase='sign out'
  await authorizedRequest(base,'logout',{},a.session.access_token,local)
  let denied=false
  try{await authorizedRequest(base,'onboarding-state',{},a.session.access_token,local)}catch(e){denied=e.message==='REQUEST_REJECTED'}
  check(denied,'closed session rejected')
  check((await authorizedRequest(base,'onboarding-state',{},b.session.access_token,local)).tour_completed,'second organization still active')
  await authorizedRequest(base,'logout',{},b.session.access_token,local)
  const final=await query('select count(*)::int as n,count(revoked_at)::int as revoked from bootik.bk_sessions')
  check(final.rows[0].n===2&&final.rows[0].revoked===2,'both sessions closed in PostgreSQL')
}
run().catch(e=>{console.error('Failed phase',phase,/^[A-Z_]+$/.test(e.message)?e.message:'local prerequisite');process.exitCode=1}).finally(async()=>{server?.close();await pool?.end()})
