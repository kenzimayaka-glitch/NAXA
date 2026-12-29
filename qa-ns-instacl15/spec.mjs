import assert from "node:assert/strict"
import {spawnSync} from "node:child_process"
import {randomUUID as uuid} from "node:crypto"
import {handler} from "./adapter.mjs"
import {hasActiveDeviceSession,verifiedTokenSessionId} from "./session.ts"
import {sha} from "./drive.mjs"
if(process.env.PGHOST!==process.env.RUNNER_TEMP||process.env.PGDATABASE!=="ns_recovery_lab")throw Error()
function sql(command){
 const p=spawnSync("psql",["-X","-qAt","-v","ON_ERROR_STOP=1"],{input:command,encoding:"utf8"})
 if(p.status!==0)throw Error("denied")
 return p.stdout.trim()
}
const pair=async()=>crypto.subtle.generateKey({name:"RSA-OAEP",modulusLength:2048,publicExponent:new Uint8Array([1,0,1]),hash:"SHA-256"},true,["wrapKey","unwrapKey"])
const jwk=async k=>JSON.stringify(await crypto.subtle.exportKey("jwk",k))
const keys=await pair(),wrong=await pair()
const org=uuid(),site=uuid(),member=uuid(),account=uuid(),user=uuid(),device=uuid(),drive=uuid(),folder=uuid(),permission=uuid(),session=uuid()
let extra=[],alsoFile=false
const binding={permitted:[permission],org,site,member,drive,folder,permission,network:true,enabled:true,reviewed:true}
const source={site:{id:site,org_id:org,code:"Q",name:"SYNTHETIC-SITE"},stations:[{id:uuid(),org_id:org,site_id:site,code:"T",name:"SYNTHETIC-DESK",kind:"hair_chair",capacity:1,status:"active"}],
 services:[{id:uuid(),org_id:org,site_id:site,code:"X",name:"SYNTHETIC-SERVICE",activity:"hair",active:true,duration_minutes:30}]}
const saved=structuredClone(source)
const env={SUPABASE_URL:"https://fixtures.supabase.co",NS_ISOLATED_RESTORE_URL:"https://peer.supabase.co",
 SUPABASE_SERVICE_ROLE_KEY:uuid(),SUPABASE_ANON_KEY:uuid(),NS_ISOLATED_RESTORE_KEY:uuid(),
 NS_DRIVE_MANAGED:false,NS_MANAGED_DRIVE_BINDINGS:JSON.stringify([binding]),NS_MANAGED_DRIVE_TOKEN:uuid(),
 NS_RECOVERY_PUBLIC_JWK:await jwk(keys.publicKey),NS_RECOVERY_PRIVATE_JWK:await jwk(keys.privateKey)}
const files=new Map()
let role="promoter",sid=session,active=true,plan="PREMIUM",paid=true,manage=true,driveId=drive,who=permission
let mutation=false,truncate=false,denyAfterRead=false,readBack=false,owner=member,sourceCalls=0,commitCalls=0,sessionOrg=org
const respond=x=>Response.json(x)
const full=rows=>Response.json(rows,{headers:{"content-range":"0-0/"+(truncate?2:rows.length)}})
const literals=x=>"'"+String(x).replaceAll("'","''")+"'"
async function fake(target,o){
 const u=new URL(target),p=u.pathname
 assert.equal(o.redirect,"error")
 if(u.origin===env.NS_ISOLATED_RESTORE_URL){
   assert.equal(p,"/rest/v1/rpc/ns_isolated_backup_v1")
   assert.equal(o.headers.apikey,env.NS_ISOLATED_RESTORE_KEY)
   const {op,p:args}=JSON.parse(o.body)
   if(op==="restore")commitCalls++
   return respond(JSON.parse(sql("set role service_role;select public.ns_isolated_backup_v1("+literals(op)+","+literals(JSON.stringify(args))+");")))
 }
 if(u.origin===env.SUPABASE_URL){
  assert.notEqual(o.method,"DELETE")
  if(p==="/auth/v1/user")return respond({id:user})
  if(p.endsWith("/ns_subscription_access_state"))return respond({state:"active",paid_access:paid,access_reason:paid?"paid":"trial"})
  if(p.endsWith("/ns_subscription_list"))return respond({subscription:{plan_code:plan}})
  assert.equal(o.method,"GET")
  if(p.endsWith("/ns_accounts"))return respond([{id:account}])
  if(p.endsWith("/ns_devices"))return respond(active?[{id:device,account_id:account,session_id:sid,revoked_at:null}]:[])
  if(p.endsWith("/ns_members"))return respond([{id:owner,org_id:sessionOrg,role_code:role}])
  if(p.endsWith("/ns_member_scopes"))return respond(manage?[{member_id:owner}]:[])
  if(p.endsWith("/ns_organizations"))return respond([{id:org}])
  if(p.endsWith("/ns_sites"))return respond([source.site])
  if(p.endsWith("/ns_services")||p.endsWith("/ns_workstations")){
    sourceCalls++
    assert.equal(u.searchParams.get("site_id"),"eq."+site)
    assert.equal(u.searchParams.get("org_id"),"eq."+org)
    assert.doesNotMatch(u.searchParams.get("select"),/price|phone|password|email|customer|\*/)
    return full(p.endsWith("/ns_services")?source.services:source.stations)
  }
 }
 assert.equal(u.origin,"https://www.googleapis.com")
 assert.equal(o.headers.Authorization,"Bearer "+env.NS_MANAGED_DRIVE_TOKEN)
 if(p.endsWith("/permissions")){
  const isFolder=p==="/drive/v3/files/"+folder+"/permissions"
  const other=(isFolder!==alsoFile)?extra:[]
  return respond({permissions:[{id:permission,type:"user",role:"writer"},...other]})
 }
 if(p==="/drive/v3/about")return respond({user:{permissionId:who}})
 if(p==="/drive/v3/files/"+folder)return respond({id:folder,driveId,trashed:false,mimeType:"application/vnd.google-apps.folder",capabilities:{canAddChildren:true}})
 if(p==="/upload/drive/v3/files"){
   const parts=(await o.body.text()).split("\r\n")
   assert.deepEqual(JSON.parse(parts[3]).parents,[folder])
   const body=parts[7]
   for(const s of [org,site,member,session,"SYNTHETIC-",env.NS_RECOVERY_PRIVATE_JWK])assert(!body.includes(s))
   assert.equal(JSON.parse(body).v,1)
   const id=uuid()
   files.set(id,Buffer.from(body))
   return respond({id})
 }
 const id=p.split("/").pop(),file=files.get(id)
 assert(file)
 if(u.searchParams.get("alt")==="media"){
  if(denyAfterRead)active=false
  readBack=true
  const b=Buffer.from(file)
  if(mutation)b[90]^=1
  return new Response(b)
 }
 return respond({id,driveId,trashed:false,parents:[folder],mimeType:"application/octet-stream",capabilities:{canDownload:true},size:String(file.length)})
}
const route=handler(k=>env[k],hasActiveDeviceSession,verifiedTokenSessionId,fake)
async function run(action,extra={},expected=200,signal){
 const token="lab."+Buffer.from(JSON.stringify({session_id:sid})).toString("base64url")+".local"
 const response=await route(new Request("https://invalid.invalid",{method:"POST",signal,headers:{"Content-Type":"application/json",Authorization:"Bearer "+token},
 body:JSON.stringify({action,app:"naxa-services",site,...extra})}))
 assert.equal(response.status,expected,"unexpected status "+action+" "+response.status)
 const result=await response.json()
 if(expected!==200)assert.deepEqual(result,{error:"unavailable"})
 else assert.deepEqual([result.org,result.member,result.site],[org,member,site])
 return result
}
const fail=(action,extra={})=>run(action,extra,403)
for(role of ["cashier","network_manager","site_manager","hair_stylist","stock_manager","receptionist","pressing_operator","workstation_manager","accountant"])await fail("create")
role="promoter";manage=false;await fail("create");manage=true
active=false;await fail("create");active=true
paid=false;await fail("create");paid=true
plan="ACCESS";await fail("create");plan="PREMIUM"
owner=uuid();await fail("create");owner=member
sessionOrg=uuid();await fail("create");sessionOrg=org
await fail("create",{site:uuid()});await fail("create",{folder:uuid()})
driveId=undefined;await fail("create");driveId=drive
who=uuid();await fail("create");who=permission
const cancellation=new AbortController();cancellation.abort()
await run("create",{},403,cancellation.signal)
assert.equal(sourceCalls,0);assert.equal(files.size,0)
console.log("PASS 9 roles, account, site, org, revoked, trial, plan, scope, personal drive and cancelled request rejected before snapshot")
for(const type of ["anyone","domain","group","user"]){
 extra=[{id:uuid(),type,role:"reader"}];await fail("create")
}
assert.equal(files.size,0)
extra=[]
console.log("PASS unreviewed user, public, domain and group ACL rejected")
assert.equal((await run("access")).state,"authorized")
source.services[0].customer="invalid";await fail("create");delete source.services[0].customer
truncate=true;await fail("create");truncate=false
assert.equal(files.size,0)
mutation=true;await fail("create");mutation=false
assert.equal(sql("select count(*) from ns_isolated_restore.journal"),"0")
readBack=false
const created=await run("create")
assert(readBack&&created.state==="verified"&&created.stations===1&&created.services===1)
assert.equal(await sha([...files.values()].at(-1)),created.receipt)
console.log("PASS encrypted institutional multipart and read-back, deny extra data / incomplete query / damaged upload")
env.NS_RECOVERY_PRIVATE_JWK=await jwk(wrong.privateKey);await fail("preview");env.NS_RECOVERY_PRIVATE_JWK=await jwk(keys.privateKey)
mutation=true;await fail("preview");mutation=false
owner=uuid();await fail("preview");owner=member
const otherBinding={...binding,member:uuid()}
owner=otherBinding.member;env.NS_MANAGED_DRIVE_BINDINGS=JSON.stringify([otherBinding]);await fail("preview")
// Even substituting the foreign blob and its digest in the synthetic registry must fail GCM authentication.
const initialScope=sql("select scope from ns_isolated_restore.journal")
const foreignScope=await sha(Buffer.from(JSON.stringify({app:"naxa-services",v:1,org,site,member:owner,drive,folder,permission})))
sql("update ns_isolated_restore.journal set scope="+literals(foreignScope))
readBack=false
await fail("preview")
assert(readBack)
sql("update ns_isolated_restore.journal set scope="+literals(initialScope))
owner=member;env.NS_MANAGED_DRIVE_BINDINGS=JSON.stringify([binding])
alsoFile=true;extra=[{id:uuid(),type:"anyone",role:"reader"}];await fail("preview")
extra=[]
console.log("PASS shared file with wider access rejected")
const preview=await run("preview")
assert.equal(preview.state,"preview")
const confirm={confirm:true,receipt:preview.receipt}
const count=()=>sql("select count(*) from ns_isolated_restore.copies")
await fail("restore",{...confirm,confirm:false})
await fail("restore",{...confirm,receipt:created.receipt})
sid=uuid();await fail("restore",confirm);sid=session
denyAfterRead=true;const n=commitCalls;await fail("restore",confirm);assert.equal(commitCalls,n);active=true;denyAfterRead=false
assert.equal(count(),"0")
const broken=structuredClone(source)
broken.services[0].site_id=uuid()
const q=JSON.parse(sql("select json_build_object('file',j.file_id,'scope',j.scope,'digest',j.digest,'sid',p.sid,'receipt',p.receipt) from ns_isolated_restore.previews p join ns_isolated_restore.journal j on p.backup=j.seq where p.receipt="+literals(confirm.receipt)))
assert.throws(()=>sql("set role service_role;select public.ns_isolated_backup_v1('restore',"+literals(JSON.stringify({...q,data:broken}))+");"))
assert.equal(sql("select count(*) from ns_isolated_restore.sites"),"0")
assert.equal(sql("select count(*) from ns_isolated_restore.stations"),"0")
console.log("PASS cross-site service aborts complete transaction without residual site or station")
console.log("PASS wrong key, foreign archive scope, tampering, absent preview, switched device and revocation before commit rejected")
assert.equal((await run("restore",confirm)).state,"isolated")
assert.equal(count(),"1")
assert.deepEqual(JSON.parse(sql("select contents from ns_isolated_restore.copies")),saved)
await fail("restore",confirm)
const old=await run("preview")
sql("update ns_isolated_restore.previews set expires_at=now()-interval '1 second'")
await fail("restore",{confirm:true,receipt:old.receipt})
const stale=await run("preview")
await run("create")
await fail("restore",{confirm:true,receipt:stale.receipt})
assert.equal(count(),"1");assert.deepEqual(source,saved)
assert.equal(sql("select count(*) from ns_isolated_restore.sites s join ns_isolated_restore.stations w using(receipt) join ns_isolated_restore.services t using(receipt) where s.id=w.site_id and w.site_id=t.site_id"),"1")
console.log("PASS relational restore of site, station and service with referential integrity")
assert.equal(sql("select has_function_privilege('anon','public.ns_isolated_backup_v1(text,jsonb)','execute') or has_function_privilege('authenticated','public.ns_isolated_backup_v1(text,jsonb)','execute')"),"f")
console.log("PASS isolated PostgreSQL read-back equal, source unchanged, replay / expiry / newer backup denied, no user grants")
