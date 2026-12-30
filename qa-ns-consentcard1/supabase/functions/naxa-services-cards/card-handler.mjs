// Services Android and same-origin membership. No claims are taken from the request body.
const uuid=(v)=>typeof v==='string'&&/^[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$/.test(v)
const cookie='__Host-nsCard'
export function cardHandler({url,anon,service,qr,send=fetch}){
 return async request=>{
  const headers=new Headers({'Cache-Control':'private, no-store','Content-Type':'application/json','X-Content-Type-Options':'nosniff'})
  const reply=(status,data={error:'unavailable'})=>new Response(JSON.stringify(data),{status,headers})
  try{
    if(request.method!=='POST'||!/^application\/json(?:;|$)/i.test(request.headers.get('content-type')||''))return reply(400)
    if(!url||new URL(url).protocol!=='https:'||new URL(url).origin!==url||!anon)return reply(503)
    const reader=request.body.getReader(),decoder=new TextDecoder('utf-8',{fatal:true})
    let raw='',size=0
    for(;;){const part=await reader.read();if(part.done)break
      if((size+=part.value.length)>4096){await reader.cancel();return reply(413)}
      raw+=decoder.decode(part.value,{stream:true})}
    const b=JSON.parse(raw+decoder.decode())
    if(b.app!=='naxa-services')return reply(400)
    const staff=['poster','read','earn','redeem'].includes(b.action)
    let auth,key,rpc,params
    if(staff){
      auth=request.headers.get('authorization')
      if(!/^Bearer [^\s]+$/.test(auth||'')||!uuid(b.org)||!uuid(b.site)||!uuid(b.program))return reply(403)
      key=anon;rpc='ns_cards_staff_v1';params={p_org:b.org,payload:b}
    }else{
      if(!['preview','join','refresh','stop','leave','approve','decline'].includes(b.action)||!uuid(b.invite)||
         request.headers.get('origin')!=='https://services.naxa.cm'||!service)return reply(403)
      let token=request.headers.get('cookie')?.split(/; */).find(s=>s.startsWith(cookie+'='))?.slice(cookie.length+1)
      if(!uuid(token)){
         if(b.action!=='preview')return reply(403)
         token=crypto.randomUUID()
         headers.set('Set-Cookie',cookie+'='+token+'; Secure; HttpOnly; SameSite=Strict; Path=/; Max-Age=2592000')
      }
      const digest=await crypto.subtle.digest('SHA-256',new TextEncoder().encode(token))
      params={p_owner:Array.from(new Uint8Array(digest),x=>x.toString(16).padStart(2,'0')).join(''),p_invite:b.invite,payload:b}
      rpc='ns_cards_holder_v1';key=service;auth='Bearer '+service
    }
    const result=await send(url+'/rest/v1/rpc/'+rpc,{method:'POST',redirect:'error',signal:AbortSignal.timeout(8000),
      headers:{apikey:key,Authorization:auth,'Content-Type':'application/json'},body:JSON.stringify(params)})
    if(!result.ok)return reply(result.status>=500?503:403)
    const view=await result.json()
    if(!view||typeof view!=='object'||Array.isArray(view))return reply(503)
    if(!staff&&view.card){
      if(!uuid(view.card))return reply(503)
      view.qr=await qr('NSC1:'+view.card,{margin:4,width:320})
    }
    return reply(200,view)
  }catch{return reply(503)}
 }
}
