function servicesActivationCode(){
 const a=new Uint32Array(1);
 do{ crypto.getRandomValues(a); }while(a[0]>=4294000000);
 return String(a[0]%1000000).padStart(6,'0');
}
function personalAlias(raw:unknown){
 if(typeof raw!=='string'||raw.length>128||/[\p{Cc}\p{Cf}]/u.test(raw))return null;
 const v=raw.normalize('NFKC').trim().toUpperCase();
 if(v.length<3||v.length>48||!/[A-Z]/.test(v)||!/^[A-Z0-9]+(?:[-._][A-Z0-9]+)*$/.test(v)||
 /^(ADMIN|ROOT|SUPPORT|KIOSKO|NAXA|MYNAXA|SYSTEM|NULL|ANONYMOUS|ANON|SERVICE|AUTHENTICATED|POSTGRES|PUBLIC|DEFAULT|NS|NX|NSEC|NH|GR|LY|BK|ZP|CT|WM|JB|CP|MN|N360|KS)([-._]|$)/.test(v))return null;
 return v;
}
async function personalStep(p_step:string,p_alias:string,p_native:string|null=null,p_lease:string|null=null){
 return await rest("rpc/ns_personal_login_step",{method:"POST",headers:serviceHeaders(),body:JSON.stringify({p_step,p_alias,p_native,p_lease})}) as {native?:string;lease?:string;ok?:boolean};
}
async function nativeLogin(value:unknown){
 const v=typeof value==="string"?value.trim().toUpperCase():"";
 if(/^NS-[A-Z0-9]{4,12}$/.test(v)&&await accountByLoginId(v))return v;
 const name=/^NS-[A-Z]+(?:-[A-Z0-9]+)*$/.test(v)&&v.length<=55?v:personalAlias(value);
 if(!name)return "";
 return (await personalStep('resolve',name)).native||"";
}
async function servicesCodeDigest(key:string,request:string,code:string){
 const utf=new TextEncoder();
 const k=await crypto.subtle.importKey('raw',utf.encode(key),{name:'HMAC',hash:'SHA-256'},false,['sign']);
 const bytes=await crypto.subtle.sign('HMAC',k,utf.encode('naxa-services:promoter:v1:'+request+':'+code));
 return Array.from(new Uint8Array(bytes),b=>b.toString(16).padStart(2,'0')).join('');
}
async function activationStep(p_step:string,p_login:string,p_digest:string|null=null,p_claim:string|null=null){
 return await rest("rpc/ns_control_promoter_activation",{method:"POST",headers:serviceHeaders(),body:JSON.stringify({p_step,p_login,p_digest,p_claim})}) as {ok:boolean; request_id?:string; user_id?:string; claim?:string};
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

import {execFileSync} from 'node:child_process'
import {randomUUID as uuid,randomBytes,createHash} from 'node:crypto'
const check=(v)=>{if(!v)throw Error("fixture assertion")}
const sql=q=>execFileSync('psql',['-qtAX','-v','ON_ERROR_STOP=1'],{input:q,encoding:'utf8'}).trim()
const call=(name,...args)=>JSON.parse(sql("set role service_role; select public.ns_control_promoter_"+name+"("+args.map(a=>a==null?'null':"'"+a+"'").join(',')+");"))
const SERVICE_ROLE_KEY=randomBytes(32).toString('base64')
const sha256=x=>createHash('sha256').update(x).digest("hex")
const SUPABASE_URL='https://fixture.invalid'
const serviceHeaders=()=>({})
const rest=async(path,opt)=>{
 if(path==="rpc/ns_personal_login_step"){
  const b=JSON.parse(opt.body)
  return JSON.parse(sql("set role service_role;select public.ns_personal_login_step("+[b.p_step,b.p_alias,b.p_native,b.p_lease].map(a=>a==null?'null':"'"+a+"'").join(',')+");"))
 }
 check(path==='rpc/ns_control_promoter_activation')
 const b=JSON.parse(opt.body)
 return call('activation',b.p_step,b.p_login,b.p_digest,b.p_claim)
}
let rotated=[],limited=false,attempts=[]
const isLimited=()=>limited,recordAttempt=(a,b,ok)=>attempts.push(ok)
const fetch=async(url,opt)=>{
 check(url.startsWith(SUPABASE_URL+'/auth/v1/admin/users/')&&opt.method==='PUT'&&JSON.parse(opt.body).password===personal)
 const id=url.split('/').pop()
 rotated.push(id)
 return Response.json({id})
}
const personal='P'+randomBytes(16).toString('hex')+'x4'
const req=new Request(SUPABASE_URL)
async function issue(){
 const r=uuid(),u=uuid(),code=servicesActivationCode()
 check(/^\d{6}$/.test(code))
 const digest=await servicesCodeDigest(SERVICE_ROLE_KEY,r,code)
 const o=call('finish_code',r,uuid(),uuid(),u,digest)
 check(o.activation_expires_at&&o.created)
 return {identifier:o.login_id,activation_code:code,new_password:personal,r,u}
}
const run=x=>activatePromoter(x,req).then(r=>r.status===200)
const a=await issue(),b=await issue(),c=await issue(),d=await issue()
check(a.activation_code!==b.activation_code||a.r!==b.r)
check(!await run({...a,new_password:'short'}))
limited=true; check(!await run(a)); limited=false
const other=String((Number(a.activation_code)+1)%1000000).padStart(6,'0')
check(!await run({...a,activation_code:other}))
check(!call('activation','claim',b.identifier,await servicesCodeDigest(SERVICE_ROLE_KEY,a.r,b.activation_code)).ok)
check(await run(a)&&!await run(a)&&rotated.length===1&&rotated[0]===a.u)
for(let i=0;i<4;i++)check(!await run({...b,activation_code:String((Number(b.activation_code)+1)%1000000).padStart(6,'0')}))
check(!await run(b))
sql("update ns_control_private.activation set expires_at=now()-interval '1 second' where request_id='"+c.r+"';")
check(!await run(c))
check(call('activation','revoke',d.identifier).ok&&!await run(d))
const e=await issue()
const outcomes=await Promise.all([run(e),run(e)])
check(outcomes.filter(Boolean).length===1&&rotated.length===2)
check(sql("select string_agg(phase,',' order by phase) from ns_control_private.activation;")==='activated,activated,expired,locked,revoked')
check(sql("select count(*) from ns_control_private.activation where digest is not null or claim is not null;")==='0')
check(sql("select count(*) from ns_control_private.activation_audit where event='activated';")==='2')
check(sql("select has_function_privilege('anon','public.ns_control_promoter_activation(text,text,text,uuid)','execute') or has_function_privilege('authenticated','public.ns_control_promoter_activation(text,text,text,uuid)','execute');")==='f')
console.log('PASS five isolated accounts, password policy, throttling, request binding, replay, lock, expiry, revoke, double submit, audit, privileges')

const accountByLoginId=async v=>sql("select count(*) from ns_control_private.promoter_requests where login_id='"+v+"';")==='1'
const g=await issue(),h=await issue()
check(!personalAlias('ROOT')&&!personalAlias('ns-abc')&&!personalAlias('A_')&&!personalAlias('a'.repeat(49))&&!personalAlias('ab..cd'))
check(await run({...g,personal_login:' Ａmina.test '}))
check(await nativeLogin('amina.TEST')===g.identifier&&await nativeLogin(g.identifier)===g.identifier)
check(!await run({...h,personal_login:'amina.test'}))
check(await run({...h,personal_login:'other_alias'}))
check(await nativeLogin('other_alias')===h.identifier)
console.log("PASS personal alias NFKC, canonical login, collision, retry and reserved names")
