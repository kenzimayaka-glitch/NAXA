// Institution-controlled recovery. Only encrypted bytes go to the managed drive.
const enc=new TextEncoder(),max=4*1024*1024
const ok=x=>{if(!x)throw Error("unavailable")}
const id=x=>typeof x==='string'&&/^[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}$/.test(x)
const validId=x=>typeof x==='string'&&/^[a-zA-Z0-9_-]{1,180}$/.test(x)
const hex=x=>typeof x==='string'&&/^[a-f0-9]{64}$/.test(x)
const bytes=x=>enc.encode(JSON.stringify(x))
export async function sha(b){
 return Array.from(new Uint8Array(await crypto.subtle.digest("SHA-256",b)),x=>x.toString(16).padStart(2,"0")).join("")
}
const text=b=>new TextDecoder("utf-8",{fatal:true}).decode(b)
const unpack=s=>Uint8Array.from(atob(s),c=>c.charCodeAt(0))
function pack(b){
 let s=""
 for(let i=0;i<b.length;i+=8192)s+=String.fromCharCode(...b.subarray(i,i+8192))
 return btoa(s)
}
function validate(data,scope){
 const closed=(x,fields)=>ok(x&&Object.keys(x).sort().join(" ")===fields.split(" ").sort().join(" "))
 const label=x=>typeof x==='string'&&x.trim()&&x.length<=256
 closed(data,"site stations services")
 closed(data.site,"id org_id name code")
 ok(data.site.id===scope.site&&data.site.org_id===scope.org&&label(data.site.name)&&label(data.site.code))
 for(const k of ["stations","services"]){
  const seen=new Set()
  ok(Array.isArray(data[k])&&data[k].length<=10000)
  for(const r of data[k]){
   closed(r,"id org_id site_id name code "+(k==="stations"?"kind capacity status":"activity duration_minutes active"))
   ok(r.org_id===scope.org&&r.site_id===scope.site&&id(r.id)&&!seen.has(r.id)&&label(r.code)&&label(r.name))
   if(k==="stations")ok(["hair_chair","pressing_counter","pressing_workshop","reception","cashier","other"].includes(r.kind)&&
    Number.isSafeInteger(r.capacity)&&r.capacity>0&&["active","inactive"].includes(r.status))
   else ok(["hair","pressing","retail"].includes(r.activity)&&typeof r.active==="boolean"&&
    (r.duration_minutes===null||Number.isSafeInteger(r.duration_minutes)&&r.duration_minutes>0))
   seen.add(r.id)
  }
 }
}
async function seal(scope,data,publicKey){
 validate(data,scope)
 const raw=bytes({created:Date.now(),data})
 ok(raw.length<max/2)
 const iv=crypto.getRandomValues(new Uint8Array(12))
 const key=await crypto.subtle.generateKey({name:"AES-GCM",length:256},true,["encrypt","decrypt"])
 try{
  const wrapped=await crypto.subtle.wrapKey("raw",key,publicKey,{name:"RSA-OAEP"})
  const cipher=await crypto.subtle.encrypt({name:"AES-GCM",iv,additionalData:bytes(scope)},key,raw)
  return bytes({v:1,iv:pack(iv),key:pack(new Uint8Array(wrapped)),cipher:pack(new Uint8Array(cipher))})
 }finally{raw.fill(0)}
}
async function decrypt(scope,archive,privateKey){
 const e=JSON.parse(text(archive))
 ok(e.v===1&&unpack(e.iv).length===12)
 const key=await crypto.subtle.unwrapKey("raw",unpack(e.key),privateKey,{name:"RSA-OAEP"},{name:"AES-GCM"},false,["decrypt"])
 const raw=new Uint8Array(await crypto.subtle.decrypt({name:"AES-GCM",iv:unpack(e.iv),additionalData:bytes(scope)},key,unpack(e.cipher)))
 try{
  const snapshot=JSON.parse(text(raw))
  ok(Number.isSafeInteger(snapshot.created)&&snapshot.created>0&&snapshot.created<=Date.now())
  validate(snapshot.data,scope)
  return snapshot
 }finally{raw.fill(0)}
}
export function sharedDrive(binding,token,send=fetch){
 const {drive,folder,permission}=binding
 ok([drive,folder,permission].every(validId)&&token)
 async function request(path,init={},upload=false){
  const r=await send("https://www.googleapis.com/"+(upload?"upload/":"")+"drive/v3/"+path,{
   ...init,headers:{...init.headers,Authorization:"Bearer "+token},redirect:"error",signal:AbortSignal.timeout(6500)})
  ok(r.ok)
  return r
 }
 async function metadata(file){
  ok(validId(file))
  return (await request("files/"+file+"?supportsAllDrives=true&fields=id,driveId,trashed,parents,mimeType,capabilities(canAddChildren,canDownload),size")).json()
 }
 async function allowed(file){
  const acl=await (await request("files/"+file+"/permissions?supportsAllDrives=true&pageSize=100&fields=nextPageToken,permissions(id,type,deleted,role)")).json()
  const permitted=binding.permitted
  ok(Array.isArray(permitted)&&permitted.every(validId)&&permitted.includes(permission))
  ok(!acl.nextPageToken&&Array.isArray(acl.permissions)&&acl.permissions.length>0&&
    acl.permissions.every(p=>p.type==="user"&&p.deleted!==true&&permitted.includes(p.id))&&
    acl.permissions.some(p=>p.id===permission&&["organizer","fileOrganizer","writer"].includes(p.role)))
 }
 async function verify(){
  const who=await (await request("about?fields=user(permissionId)")).json()
  ok(who.user?.permissionId===permission)
  const [d]=await Promise.all([metadata(folder),allowed(folder)])
  ok(d.id===folder&&d.driveId===drive&&d.trashed===false&&d.mimeType==="application/vnd.google-apps.folder"&&d.capabilities?.canAddChildren===true)
 }
 return {verify,async create(b){
  ok(b.length>0&&b.length<=max)
  const name="ns-"+crypto.randomUUID()+".bin",boundary=crypto.randomUUID()
  const meta={name,parents:[folder],mimeType:"application/octet-stream"}
  const body=new Blob(["--"+boundary+"\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n",JSON.stringify(meta),
    "\r\n--"+boundary+"\r\nContent-Type: application/octet-stream\r\n\r\n",b,"\r\n--"+boundary+"--\r\n"])
  const r=await request("files?uploadType=multipart&supportsAllDrives=true&fields=id",{method:"POST",body,
    headers:{"Content-Type":"multipart/related; boundary="+boundary}},true)
  const file=(await r.json()).id
  ok(validId(file))
  return file
 },async read(file){
  ok(validId(file))
  const [m]=await Promise.all([metadata(file),allowed(file)])
  ok(m.id===file&&m.driveId===drive&&m.trashed===false&&m.parents?.length===1&&m.parents[0]===folder&&
   m.mimeType==="application/octet-stream"&&m.capabilities?.canDownload===true&&Number(m.size)>0&&Number(m.size)<=max)
  const r=await request("files/"+file+"?alt=media&supportsAllDrives=true")
  const out=new Uint8Array(Number(m.size)),reader=r.body.getReader()
  let offset=0
  try{
   for(;;){
    const {value,done}=await reader.read()
    if(done)break
    ok(value?.length>0&&offset+value.length<=out.length)
    out.set(value,offset);offset+=value.length
   }
   ok(offset===out.length)
   return out
  }finally{await reader.cancel().catch(()=>{})}
 }}
}
export async function execute(body,ports,signal){
 const {binding,drive,keys,authorize,snapshot,ledger}=ports
 const action=body.action
 ok(["access","create","preview","restore"].includes(action)&&body.app==="naxa-services"&&id(body.site))
 ok(Object.keys(body).every(k=>["action","site","app"].includes(k)||action==="restore"&&["confirm","receipt"].includes(k)))
 ok(binding.network===true&&body.site===binding.site&&id(binding.org)&&id(binding.member))
 if(action==="restore")ok(body.confirm===true&&hex(body.receipt))
 const scope={app:body.app,v:1,org:binding.org,site:body.site,member:binding.member,drive:binding.drive,folder:binding.folder,permission:binding.permission}
 const scopeHash=await sha(bytes(scope))
 const check=async()=>{
  signal?.throwIfAborted()
  const a=await authorize()
  ok(a&&a.role==="promoter"&&a.member===scope.member&&a.org===scope.org&&a.site===scope.site&&
    a.manage===true&&a.plan==="PREMIUM"&&a.paid===true&&id(a.session))
  signal?.throwIfAborted()
  return a.session
 }
 const session=await check()
 const fresh=async()=>{ok(await check()===session)}
 await drive.verify()
 const answer={org:scope.org,site:scope.site,member:scope.member}
 if(action==="access"){await fresh();return {...answer,state:"authorized"}}
 const sid=await sha(bytes([scopeHash,session]))
 let handle
 if(action==="create"){
  const archive=await seal(scope,await snapshot(scope),keys.publicKey)
  await fresh()
  await drive.verify()
  await fresh()
  const file=await drive.create(archive)
  handle={file,digest:await sha(archive)}
 }else{
  handle=await ledger("latest",{scope:scopeHash})
 }
 ok(handle&&validId(handle.file)&&hex(handle.digest))
 const data=await drive.read(handle.file)
 ok(data.length<=max&&await sha(data)===handle.digest)
 const decoded=await decrypt(scope,data,keys.privateKey)
 await fresh()
 const meta={scope:scopeHash,file:handle.file,digest:handle.digest}
 const stats={...answer,created:decoded.created,stations:decoded.data.stations.length,services:decoded.data.services.length}
 if(action==="create"){
  ok(await ledger("register",meta)===true)
  return {...stats,state:"verified",receipt:handle.digest}
 }
 if(action==="preview"){
  const receipt=await sha(crypto.getRandomValues(new Uint8Array(32)))
  ok(await ledger("preview",{...meta,sid,receipt})===true)
  return {...stats,state:"preview",receipt}
 }
 const receipt=body.receipt
 ok(await ledger("restore",{...meta,sid,receipt,data:decoded.data})===true)
 return {...stats,state:"isolated",receipt}
}
