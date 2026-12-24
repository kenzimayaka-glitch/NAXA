import assert from 'node:assert/strict';
import {createServer} from 'node:http';
import {readFileSync} from 'node:fs';
import {stripTypeScriptTypes} from 'node:module';
import {chromium} from 'playwright';
const A='5ff70dfa-fd9b-40a7-996c-2000dffcc8aa', B='a2c56a07-a736-4eed-a72c-d840307b1311';
const WEB='cef866a6-18b5-410e-b2de-fa2909a72b10', NATIVE='b1a9a071-b7c9-403a-bf0a-960cc7e0f393';
const rows=new Map();
const source=stripTypeScriptTypes(readFileSync('src/lib/favoris-client.ts','utf8')).replace(/^import .*;$/m,'');
const adapter=`const supabaseBrowser=()=>({
 auth:{getUser:async()=>({data:{user:{id:window.sessionUser}}}),onAuthStateChange:()=>{}},
 from(table){
  async function req(method, uid, ref, body){
   const q=new URLSearchParams(); if(uid)q.set('user_id','eq.'+uid); if(ref)q.set('produit_ref','eq.'+ref);
   const r=await fetch('/rest/v1/'+table+'?'+q,{method,headers:{authorization:'Bearer '+window.sessionUser,'content-type':'application/json'},body:body&&JSON.stringify(body)});
   return r.ok?{data:await r.json()}:{error:new Error('HTTP '+r.status)};
  }
  return {select:()=>({eq:(_,id)=>({order:()=>({limit:()=>req('GET',id)})})}),
   upsert:row=>req('POST',null,null,row),delete:()=>({eq:(_,id)=>({eq:(_,ref)=>req('DELETE',id,ref)})})};
 }
});`;
if(process.argv[2]==='serve'){
 const server=createServer(async (req,res)=>{
  const reply=(status,data,type='application/json')=>{res.writeHead(status,{'content-type':type});res.end(type==='application/json'?JSON.stringify(data):data);};
  const url=new URL(req.url,'http://localhost');
  if(url.pathname==='/'){reply(200,'<!doctype html><meta charset=utf-8><title>Favoris QA</title>','text/html');return;}
  if(url.pathname==='/module.js'){reply(200,adapter+'\n'+source,'text/javascript');return;}
  if(url.pathname!=='/rest/v1/favoris_client'){reply(404,{});return;}
  const auth=req.headers.authorization?.replace(/^Bearer /,'');
  const uid=url.searchParams.get('user_id')?.replace(/^eq\./,'');
  const ref=url.searchParams.get('produit_ref')?.replace(/^eq\./,'');
  if(![A,B].includes(auth)||uid&&uid!==auth){reply(403,{});return;}
  if(req.method==='GET'){reply(200,[...rows.values()].filter(r=>r.user_id===auth&&(!ref||r.produit_ref===ref)));return;}
  if(req.method==='DELETE'){if(!ref){reply(400,{});return;} rows.delete(auth+':'+ref);reply(200,[]);return;}
  if(req.method==='POST'){
   let s='';for await(const chunk of req)s+=chunk;const row=JSON.parse(s);
   if(row.user_id!==auth){reply(403,{});return;}
   rows.set(auth+':'+row.produit_ref,{saved_at:new Date().toISOString(),...row});reply(201,[]);return;
  }
  reply(405,{});
 });
 server.listen(34579,'127.0.0.1');
} else {
 const stage=process.argv[2];assert.ok(['web-before','web-after'].includes(stage));
 const browser=await chromium.launch({headless:true});
 try {
  const page=await browser.newPage();await page.goto('http://127.0.0.1:34579/');
  const result=await page.evaluate(async ({A,B,WEB,NATIVE,stage})=>{
   window.sessionUser=A;
   const api=await import('/module.js');
   if(stage==='web-before'){
    const rows=await api.basculerFavori({id:WEB,nom:'Produit Web QA',dosage:'5 mg',prix:175,pharmacie:'Officine QA',photo_url:null,demo:false},true);
    return {rows};
   }
   const rows=await api.synchroniserFavorisCompte();window.sessionUser=B;
   const rejected=await fetch('/rest/v1/favoris_client?user_id=eq.'+A,{headers:{authorization:'Bearer '+B}});
   const other=await api.synchroniserFavorisCompte();
   return {rows,rejected:rejected.status,other};
  },{A,B,WEB,NATIVE,stage});
  assert.equal(result.rows.length,1);
  const row=result.rows[0];
  if(stage==='web-before'){assert.equal(row.id,WEB);assert.equal(row.nom,'Produit Web QA');}
  else{
   assert.equal(row.id,NATIVE);assert.equal(row.nom,'Produit Android QA');assert.equal(row.dosage,'10 mg');
   assert.equal(result.rejected,403);assert.deepEqual(result.other,[]);
  }
  console.log('FAVORITES_PARITY_PASS '+stage);
 }finally{await browser.close();}
}
