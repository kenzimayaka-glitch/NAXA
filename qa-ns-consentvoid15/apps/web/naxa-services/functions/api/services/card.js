// Pages forwards only the public holder actions. Never pass a staff session or other cookies.
export async function onRequestPost({request,env}){
 const headers=new Headers({'Cache-Control':'no-store','Content-Type':'application/json'})
 const refuse=()=>new Response('{"error":"unavailable"}',{status:403,headers})
 try{
   const origin='https://services.naxa.cm'
   if(new URL(request.url).origin!==origin||request.headers.get('origin')!==origin||
      !/^application\/json(?:;|$)/i.test(request.headers.get('content-type')||''))return refuse()
   const target=new URL(env.NS_CARDS_URL)
   if(target.protocol!=='https:'||!target.hostname.endsWith('.supabase.co')||
      target.pathname!=='/functions/v1/naxa-services-cards'||!env.NS_CARDS_ANON_KEY)return refuse()
   const len=Number(request.headers.get('content-length')||0)
   if(!(len>0&&len<=4096))return refuse()
   const raw=await request.text()
   if(raw.length>4096||!['preview','join','refresh','stop','leave','approve','decline'].includes(JSON.parse(raw).action))return refuse()
   const cookie=request.headers.get('cookie')?.split(/; */).find(s=>s.startsWith('__Host-nsCard='))||''
   const r=await fetch(target,{method:'POST',redirect:'error',body:raw,signal:AbortSignal.timeout(10000),
    headers:{'Content-Type':'application/json',Origin:origin,Cookie:cookie,apikey:env.NS_CARDS_ANON_KEY,Authorization:'Bearer '+env.NS_CARDS_ANON_KEY}})
   if(!r.ok)return refuse()
   const set=r.headers.get('set-cookie')
   if(set&&/^__Host-nsCard=[a-f0-9-]{36}; Secure; HttpOnly; SameSite=Strict; Path=\/; Max-Age=2592000$/.test(set))headers.set('Set-Cookie',set)
   return new Response(r.body,{status:200,headers})
 }catch{return refuse()}
}
