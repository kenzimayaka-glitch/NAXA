// Services from ce9f8280a01e44d6e0757a7cb31f962f8ffb0f12, My NAXA 42905eb01538fd688e4eee1abafbab148b60c0c1, handler blob 963376add3103648ba8cd696a239b6a2ee781d43.
// Original generator, digest and receipt projection. No network, no hosted credentials.
function servicesActivationCode(){
 const a=new Uint32Array(1);
 do{ crypto.getRandomValues(a); }while(a[0]>=4294000000);
 return String(a[0]%1000000).padStart(6,'0');
}
async function servicesCodeDigest(key,request,code){
 const utf=new TextEncoder();
 const k=await crypto.subtle.importKey('raw',utf.encode(key),{name:'HMAC',hash:'SHA-256'},false,['sign']);
 const bytes=await crypto.subtle.sign('HMAC',k,utf.encode('naxa-services:promoter:v1:'+request+':'+code));
 return Array.from(new Uint8Array(bytes),b=>b.toString(16).padStart(2,'0')).join('');
}

export async function issue(service,scope,user,native){
 const reply=(status,body)=>({status,body})
 const uuid=/^[a-f0-9-]{36}$/
 const code=servicesActivationCode();
     const p_digest=await servicesCodeDigest(service,scope.p_request,code);
     const created=await native('finish_code',{...scope,p_user:user.id,p_digest});
     const expiry=Date.parse(created?.activation_expires_at);
     if(created?.status!=='onboarding_required'||created.created!==true||
       !/^NS-[0-9A-F]{12}$/.test(created.login_id??'')||!uuid.test(created.organization_id??'')||
       !Number.isFinite(expiry)||expiry<=Date.now()||expiry>Date.now()+600000)throw Error('REVIEW');
     return reply(200,{ok:true,status:created.status,login_id:created.login_id,activation_code:code,
       activation_expires_at:new Date(expiry).toISOString(),require_activation:true,request_id:scope.p_request});
}