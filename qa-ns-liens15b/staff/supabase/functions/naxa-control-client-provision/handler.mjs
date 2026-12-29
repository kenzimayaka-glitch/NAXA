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
