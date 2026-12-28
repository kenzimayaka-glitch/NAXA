// Test doubles for infrastructure only. Loopback, no external access.
import {randomUUID,randomInt} from "node:crypto"
import assert from "node:assert/strict"
const SERVICE_ROLE_KEY=randomUUID(),SUPABASE_URL="https://invalid.invalid"
const serviceHeaders=()=>({})
const cases=new Map()
const isLimited=async()=>false
const recordAttempt=async()=>{}
function issue(){
    const identifier="NS-"+randomUUID().replaceAll("-","").slice(0,12).toUpperCase()
    const code=String(randomInt(100000,1000000))
    const request_id=randomUUID()
    return servicesCodeDigest(SERVICE_ROLE_KEY,request_id,code).then(digest=>{
        cases.set(identifier,{request_id,digest,user_id:randomUUID()})
        return {login_id:identifier,activation_code:code}
    })
}
async function activationStep(mode,id,digest,claim){
    const item=cases.get(id)
    if(!item||item.consumed)return {}
    if(mode==="scope")return {ok:true,request_id:item.request_id}
    if(mode==="claim"&&digest===item.digest&&!item.claim){
        item.claim=randomUUID()
        return {ok:true,user_id:item.user_id,claim:item.claim}
    }
    if(mode==="finish"&&item.claim===claim&&item.updated&&item.alias){
        item.consumed=true
        return {ok:true}
    }
    return {}
}
async function personalStep(mode,alias,id,lease){
    const item=cases.get(id)
    if(mode==="reserve"&&!item.lease){item.lease=randomUUID();return {lease:item.lease}}
    if(lease!==item.lease)return {}
    if(mode==="cancel")delete item.lease
    if(mode==="finish")item.alias=alias
    return {ok:true}
}
async function fetch(url,options){
    const item=[...cases.values()].find(m=>url===SUPABASE_URL+"/auth/v1/admin/users/"+m.user_id)
    assert(item?.claim&&!item.consumed&&!item.updated&&options.method==="PUT"&&options.redirect==="error")
    item.updated=true
    return {ok:true,json:async()=>({id:item.user_id})}
}
export async function verify(req,res){
    try{
        res.setHeader('cache-control','no-store')
        if(req.method!=="POST")throw Error()
        if(req.url==="/fixture/issue")return res.end(JSON.stringify(await issue()))
        let raw=""
        for await(const chunk of req){raw+=chunk;if(raw.length>4096)throw Error()}
        const body=JSON.parse(raw)
        assert(body.app_code==="naxa-services"&&body.action==="activate_promoter")
        const result=await activatePromoter(body,new Request("http://127.0.0.1/activation"))
        res.statusCode=result.status
        res.end(JSON.stringify(result.body))
    }catch{res.statusCode=500;res.end("{}")}
}

async function activatePromoter(body:Record<string,unknown>,request:Request) {
 const identifier=String(body.identifier??'').trim().toUpperCase();
 const code=body.activation_code, personal=body.new_password;
 const denied={status:400,body:{message:"Activation impossible. Vérifiez les données ou contactez votre responsable."}};
 if(!/^NS-[0-9A-F]{12}$/.test(identifier)||typeof code!=="string"||!/^\d{6}$/.test(code)||typeof personal!=="string"||
   Array.from(personal).length<8 || Array.from(personal).length>64 || new TextEncoder().encode(personal).length>72 ||
   !/[a-z]/.test(personal)||!/[A-Z]/.test(personal)||!/[0-9]/.test(personal))return denied;
 const ip=request.headers.get("x-forwarded-for")?.split(",")[0]?.trim()??"unknown";
 const id=await sha256("naxa-services-activate:"+identifier),addr=await sha256("naxa-services-ip:"+ip);
 if(await isLimited(id,addr))return denied;
 const scope=await activationStep('scope',identifier);
 if(!scope?.ok||!scope.request_id){await recordAttempt(id,addr,false);return denied;}
 const digest=await servicesCodeDigest(SERVICE_ROLE_KEY,scope.request_id,code);
 const alias=body.personal_login?personalAlias(body.personal_login):"";
 if(alias===null)return denied;
 const lease=alias?(await personalStep("reserve",alias,identifier)).lease:null;
 if(alias&&!lease)return denied;
 const claim=await activationStep('claim',identifier,digest);
 if(!claim?.ok||!claim.user_id||!claim.claim){if(alias&&lease)await personalStep("cancel",alias,identifier,lease);await recordAttempt(id,addr,false);return denied;}
 const updated=await fetch(SUPABASE_URL+"/auth/v1/admin/users/"+encodeURIComponent(claim.user_id),{
  method:"PUT",headers:serviceHeaders(),redirect:"error",body:JSON.stringify({password:personal})
 });
 if(!updated.ok||(await updated.json()).id!==claim.user_id)throw Error('ACTIVATION_REVIEW');
 if(alias&&lease&&!(await personalStep("finish",alias,identifier,lease)).ok)throw Error("ALIAS_REVIEW");
 const done=await activationStep('finish',identifier,null,claim.claim);
 if(!done?.ok)throw Error('ACTIVATION_REVIEW');
 await recordAttempt(id,addr,true);
 return {status:200,body:{activated:true}};
}
async function servicesCodeDigest(key:string,request:string,code:string){
 const utf=new TextEncoder();
 const k=await crypto.subtle.importKey('raw',utf.encode(key),{name:'HMAC',hash:'SHA-256'},false,['sign']);
 const bytes=await crypto.subtle.sign('HMAC',k,utf.encode('naxa-services:promoter:v1:'+request+':'+code));
 return Array.from(new Uint8Array(bytes),b=>b.toString(16).padStart(2,'0')).join('');
}
async function sha256(value: string) {
  const digest = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(value));
  return Array.from(new Uint8Array(digest)).map((b) => b.toString(16).padStart(2, "0")).join("");
}
function personalAlias(raw:unknown){
 if(typeof raw!=='string'||raw.length>128||/[\p{Cc}\p{Cf}]/u.test(raw))return null;
 const v=raw.normalize('NFKC').trim().toUpperCase();
 if(v.length<3||v.length>48||!/[A-Z]/.test(v)||!/^[A-Z0-9]+(?:[-._][A-Z0-9]+)*$/.test(v)||
 /^(ADMIN|ROOT|SUPPORT|KIOSKO|NAXA|MYNAXA|SYSTEM|NULL|ANONYMOUS|ANON|SERVICE|AUTHENTICATED|POSTGRES|PUBLIC|DEFAULT|NS|NX|NSEC|NH|GR|LY|BK|ZP|CT|WM|JB|CP|MN|N360|KS)([-._]|$)/.test(v))return null;
 return v;
}