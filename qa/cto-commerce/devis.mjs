import {build} from 'esbuild';
import assert from 'node:assert/strict';
import {chromium} from 'playwright-core';
import path from 'node:path';
import {readFileSync} from 'node:fs';
import {execFileSync} from 'node:child_process';

const family='../../integration/FAMILLE-NAXA';
const qualify=family+'/docs/loyable/qualification/';
const read=file=>readFileSync(file,'utf8');
assert.equal(process.env.RUNNER_ENVIRONMENT,'github-hosted');
assert.equal(process.env.PGHOST,process.env.RUNNER_TEMP+'/missions');
function db(input){
 return execFileSync('psql',['-XAtq','-v','ON_ERROR_STOP=1'],{input,encoding:'utf8'}).trim();
}
const sql=s=>"'"+String(s).replaceAll("'","''")+"'";
const draft=read(family+'/supabase/drafts/naxa_services_v1.sql');
assert.match(draft,/rollback;\s*$/);
const seed=read(qualify+'n6/services-bridge-test.sql').split('-- Bidirectional message persistence')[0];
assert.ok(seed.includes("raise exception 'accept %'")&&!seed.includes("end $test$;"));
db([
 "create role anon; create role authenticated; create role service_role; create schema auth; create table auth.users(id uuid primary key);",
 "create function auth.uid() returns uuid language sql stable as $$select null::uuid$$;",
 "create function auth.jwt() returns jsonb language sql stable as $$select '{}'::jsonb$$;",
 ...['n1-auth','n2','n3','n4','n5','n6'].map(level=>read(qualify+level+'/schema.sql')),
 draft.replace(/rollback;\s*$/,'commit;'),
 read(qualify+'n6/naxa-services-receiver.sql'),
 'create table fixture_ids(info jsonb);',
 seed,
 "insert into fixture_ids values(jsonb_build_object('owner',a,'org',o,'device',ad,'provider',au,'request',req,'mission',mid,'account',na)); end $test$; commit;"
].join('\n'));
const ids=JSON.parse(db('select info from fixture_ids;'));
const owner=[ids.owner,ids.org,ids.device].map(sql).join(',');
function rpc(provider,op,input){
 const fn=provider?"ly_bridge_ns_workspace("+sql(ids.provider)+",'fixture-session','fixture-install',":"ly_n6_maintenance_review("+owner+",";
 const value=db('select public.'+fn+sql(op)+','+sql(JSON.stringify(input))+'::jsonb);');
 return value?JSON.parse(value):null;
}
function relay(toOwner){
 const job=JSON.parse(db(toOwner?"select public.ly_bridge_ns_return_claim();":"select public.ly_n6_external_claim('naxa_services');"));
 const id=sql(job.id);
 const payload=sql(JSON.stringify(toOwner?job.payload:{kind:job.kind,...job.payload}))+'::jsonb';
 const confirm=toOwner?"select public.ly_n6_remote_receive('naxa_services',"+id+","+payload+");":"select public.ly_bridge_ns_receive("+id+","+payload+");";
 const received=toOwner?'t':ids.mission;
 assert.equal(db(confirm),received);
 // Simulate a lost transport acknowledgement after the receiver committed.
 assert.equal(db(confirm),received);
 const finish=toOwner?'ly_bridge_ns_return_finish':'ly_n6_external_finish';
 assert.equal(db('select public.'+finish+'('+id+",'acknowledged',"+sql(toOwner?job.id:ids.mission)+");"),'t');
}
const bundle=await build({stdin:{loader:'tsx',resolveDir:process.cwd(),contents:`
 import React from 'react';
 import {createRoot} from 'react-dom/client';
 import {MaintenanceReview} from '${family}/apps/web/loyable/src/maintenance-review';
 import Missions from '${family}/apps/web/naxa-services/src/erp/loyable-missions';
 const call=async(operation,input)=>{
  const r=await fetch('/missions',{method:'POST',body:JSON.stringify({operation,input})});
  if(!r.ok)throw Error();return r.json();
 };
 createRoot(document.getElementById('app')).render(location.pathname==='/provider'
 ?<Missions call={call} locale="fr"/>:<MaintenanceReview id="${ids.request}" role="owner" locale="fr"/>);
`},bundle:true,write:false,nodePaths:[path.resolve('node_modules')]});
const browser=await chromium.launch({executablePath:process.env.CHROME_BIN,headless:true});
const writes=[],failures=[];
async function client(provider){
 const ctx=await browser.newContext({timezoneId:'Africa/Douala'});
 const page=await ctx.newPage();
 page.on('pageerror',e=>failures.push(e.message));
 page.setDefaultTimeout(6000);
 const origin='https://'+(provider?'services':'loyable')+'.invalid';
 await page.route('**/*',async route=>{
  const req=route.request(),url=new URL(req.url());
  if(url.origin!==origin)return route.abort();
  if(req.resourceType()==='document')return route.fulfill({contentType:'text/html',body:'<meta charset="utf-8"><main id="app"></main>'});
  if(req.method()!=='POST')return route.abort();
  const {operation,input}=JSON.parse(req.postData());
  try{
   assert.equal(url.pathname,provider?'/missions':'/session/property_workspace');
   if(!provider)assert.equal(input.request_id,ids.request);
   const data=rpc(provider,operation,input);
   if(!data)return route.fulfill({status:403,json:{}});
   if(['quote','n6_maintenance_quote_decide'].includes(operation)){
    writes.push({operation,input,data});
    assert.equal(data.transmission,'queued');
    // An unbound response from another operation must not mark a write confirmed.
    if(provider)return route.fulfill({json:{...data,id:ids.request}});
    return route.abort('connectionreset');
   }
   return route.fulfill({json:provider?data:{ok:true,data}});
  }catch(e){failures.push(e.message);return route.abort()}
 });
 await page.goto(origin+(provider?'/provider':'/owner'));
 await page.addScriptTag({content:bundle.outputFiles[0].text});
 return page;
}
const button=(p,name)=>p.getByRole('button',{name,exact:typeof name==='string'});
const click=(p,name)=>button(p,name).click();
const field=(p,name)=>p.getByLabel(name,{exact:true});
try{
 const [p,o]=await Promise.all([client(true),client(false)]);
 await click(p,'Actualiser les missions');
 await click(p,/Repair leak fixture/);
 for(const [name,value] of [['Diagnostic','Fuite robinet'],['Travaux','Remplacer le joint'],['Délai','1 jour'],['Garantie','30 jours'],['Validité','2020-03-01T12:00']]){
  await field(p,name).fill(value);
 }
 async function line(qty,price){
  await field(p,'Désignation').fill('Joint');
  await field(p,'Quantité').fill(qty);
  await field(p,'Prix unitaire (FCFA)').fill(price);
  await click(p,'Ajouter la ligne');
 }
 const send=button(p,'Transmettre le devis');
 await line('2','5000');
 assert.ok(await send.isDisabled());
 await field(p,'Validité').fill(new Date(Date.now()+86400000).toISOString().slice(0,16));
 await line('2','600000000');
 assert.ok(await send.isDisabled());
 await button(p,'Retirer').last().click();
 await send.click();
 await p.getByText(/Opération non confirmée/).waitFor();
 assert.equal(writes.length,1);
 assert.equal(writes[0].input.event_id,writes[0].data.id);
 assert.equal(db("select count(*) from ly_bridge_ns_quote;"),'1');
 console.log('PASS 1 | invalid expiry, total ceiling and foreign receipt');
 relay(true);
 assert.equal(db("select amount from ly_n5_quote;"),'10000');
 await click(p,'Actualiser les missions');
 await click(p,/Repair leak fixture/);
 await p.getByText(/10000 FCFA/).waitFor();
 assert.equal(await field(p,'Diagnostic').inputValue(),'');
 await click(o,'Actualiser les devis');
 await o.getByText(/Remplacer le joint/).waitFor();
 await click(o,'Décision');
 await field(o,'Décision').selectOption('approved');
 await field(o,'Motif').fill('Accord après contrôle');
 await click(o,'Confirmer');
 await o.getByText('Service indisponible',{exact:true}).first().waitFor();
 assert.equal(writes.length,2);
 assert.equal(writes[1].input.quote_id,writes[0].data.id);
 assert.equal(db("select count(*) from ly_n6_external_outbox where kind='quote_decision';"),'1');
 await click(o,'Actualiser les devis');
 await o.getByText(/Remplacer le joint/).waitFor();
 assert.equal(await button(o,'Décision').count(),0);
 console.log('PASS 2 | decision persisted once despite loss of response');
 relay(false);
 await click(p,'Actualiser les missions');
 await p.getByText(/10000 FCFA · approved/).waitFor();
 assert.equal(db("select count(*) from ly_bridge_ns_quote_decision;"),'1');
 assert.equal(db("select count(*) from ly_n5_quote where state='approved';"),'1');
 console.log('PASS 3 | approval visible at origin after duplicate deliveries');
 db('update ns_devices set revoked_at=now() where account_id='+sql(ids.account)+';');
 await click(p,'Actualiser les missions');
 await p.getByText(/Opération non confirmée/).waitFor();
 assert.equal(await p.getByText(/10000 FCFA/).count(),0);
 assert.equal(writes.length,2);
 assert.deepEqual(failures,[]);
 console.log('PASS 4 | device revocation removes the provider view');
}finally{await browser.close();if(failures.length)console.error(failures)}
