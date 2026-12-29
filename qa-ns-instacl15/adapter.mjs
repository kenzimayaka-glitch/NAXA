import {execute,sharedDrive} from "./drive.mjs"
const need=x=>{if(!x)throw Error("unavailable");return x}
const one=rows=>need(Array.isArray(rows)&&rows.length===1&&rows[0])
const url=s=>need(/^https:\/\/[a-z0-9-]+\.supabase\.co$/.test(s)&&s)
export function handler(env,deviceSession,sessionId,send=fetch){
 return async req=>{
  const reply=(status,x={error:"unavailable"})=>Response.json(x,{status,headers:{"Cache-Control":"no-store"}})
  try{
   if(req.method!=="POST")return reply(405)
   const header=req.headers.get("authorization")||""
   need(/^Bearer [^\s]+$/.test(header)&&req.headers.get("content-type")?.startsWith("application/json"))
   const token=header.slice(7)
   const reader=req.body.getReader(),decoder=new TextDecoder("utf-8",{fatal:true})
   let raw="",size=0
   for(;;){
    const part=await reader.read()
    if(part.done)break
    if((size+=part.value.length)>1600){await reader.cancel();return reply(413)}
    raw+=decoder.decode(part.value,{stream:true})
   }
   raw+=decoder.decode()
   const body=JSON.parse(raw)
   const source=url(env('SUPABASE_URL')),peer=url(env("NS_ISOLATED_RESTORE_URL"))
   need(peer!==source)
   const service=need(env("SUPABASE_SERVICE_ROLE_KEY")),anon=need(env("SUPABASE_ANON_KEY"))
   const isolated=need(env("NS_ISOLATED_RESTORE_KEY"))
   need(isolated!==service)
   const bindings=JSON.parse(need(env("NS_MANAGED_DRIVE_BINDINGS")))
   const b=one(bindings.filter(r=>r.site===body.site&&r.network===true))
   need(typeof b.site==="string"&&b.enabled===true&&b.reviewed===true&&b.drive&&b.folder&&b.permission)
   async function json(base,path,key,bearer,post,full=false){
    const r=await send(base+path,{method:post?"POST":"GET",redirect:"error",signal:AbortSignal.timeout(4000),
      headers:{apikey:key,Authorization:"Bearer "+bearer,"Content-Type":"application/json",...(full?{Prefer:"count=exact",Range:"0-9999"}:{})},
      body:post?JSON.stringify(post):undefined})
    need(r.ok)
    const result=await r.json()
    if(full)need(Array.isArray(result)&&String(result.length)===r.headers.get('content-range')?.split('/')[1])
    return result
   }
   const db=(path,full=false)=>json(source,"/rest/v1/"+path,service,service,null,full)
   const rpc=name=>json(source,"/rest/v1/rpc/"+name,anon,token,{p_org:b.org})
   async function authorize(){
    const user=await json(source,"/auth/v1/user",anon,token)
    const account=one(await db("ns_accounts?select=id&status=eq.active&password_change_required=eq.false&auth_user_id=eq."+encodeURIComponent(need(user.id))+"&limit=2"))
    need(await deviceSession(token,account.id,db))
    const member=one(await db("ns_members?select=id,org_id,role_code&status=eq.active&account_id=eq."+encodeURIComponent(account.id)+"&limit=2"))
    need(member.id===b.member&&member.org_id===b.org&&member.role_code==="promoter")
    const [access,plan,org,site,scope]=await Promise.all([
      rpc("ns_subscription_access_state"),rpc("ns_subscription_list"),
      db("ns_organizations?select=id&id=eq."+b.org+"&status=eq.active"),
      db("ns_sites?select=id&id=eq."+b.site+"&org_id=eq."+b.org+"&status=eq.active"),
      db("ns_member_scopes?select=member_id&org_id=eq."+b.org+"&member_id=eq."+b.member+
         "&scope_type=eq.organization&scope_id=eq."+b.org+"&can_manage=eq.true&can_read=eq.true&limit=2")])
    return {role:member.role_code,member:member.id,org:one(org).id,site:one(site).id,manage:one(scope).member_id===member.id,
      session:sessionId(token),plan:plan.subscription?.plan_code,
      paid:access.state==="active"&&access.paid_access===true&&(!("access_reason" in access)||access.access_reason==="paid")}
   }
   const snapshot=async()=>{
    const filter="&org_id=eq."+b.org+"&site_id=eq."+b.site+"&order=id"
    const [site,stations,services]=await Promise.all([
      db("ns_sites?select=id,org_id,code,name&id=eq."+b.site+"&org_id=eq."+b.org+"&status=eq.active"),
      db("ns_workstations?select=id,org_id,site_id,code,name,kind,status,capacity"+filter,true),
      db("ns_services?select=id,org_id,site_id,code,name,activity,duration_minutes,active"+filter,true)])
    return {site:one(site),stations,services}
   }
   const alg={name:"RSA-OAEP",hash:"SHA-256"}
   const keys={publicKey:await crypto.subtle.importKey("jwk",JSON.parse(need(env("NS_RECOVERY_PUBLIC_JWK"))),alg,false,["wrapKey"]),
     privateKey:await crypto.subtle.importKey("jwk",JSON.parse(need(env("NS_RECOVERY_PRIVATE_JWK"))),alg,false,["unwrapKey"])}
   need(keys.publicKey.algorithm.modulusLength>=2048&&keys.privateKey.algorithm.modulusLength>=2048)
   const drive=sharedDrive(b,need(env("NS_MANAGED_DRIVE_TOKEN")),send)
   const ledger=(op,p)=>json(peer,"/rest/v1/rpc/ns_isolated_backup_v1",isolated,isolated,{op,p})
   return reply(200,await execute(body,{binding:b,keys,drive,authorize,snapshot,ledger},req.signal))
  }catch{return reply(403)}
 }
}
