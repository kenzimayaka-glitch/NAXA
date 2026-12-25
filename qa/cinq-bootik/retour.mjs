import test from 'node:test';
import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import path from 'node:path';
import {build} from 'esbuild';
import pg from 'pg';
import {chromium} from 'playwright-core';

const read=p=>readFileSync(p,'utf8');
const id=n=>'00000000-0000-4000-8000-'+String(n).padStart(12,'0');
const org=id(1),app=id(2),user=id(3),activity=id(4),item=id(5),a=id(6),b=id(7);
const session={organization_id:org,app_id:'BOOTIK',member_id:user,role:'promoteur',
 sites:[{id:a},{id:b}],access_token:'synthetic',expires_at:Date.now()+600000};
const origin='https://bootik.invalid';
const db=new pg.Client({host:process.env.PGHOST,database:'postgres'});
async function scalar(sql,args){
 const {rows}=await db.query(sql,args);
 return Object.values(rows[0])[0];
}
const state=site=>scalar('select bootik.bk_return_state($1,$2,$3,$4,$5)',[org,app,user,site,activity]);
const action=(site,p)=>scalar('select bootik.bk_return_action($1,$2,$3,$4,$5,$6,$7::jsonb)',
 [org,app,user,site,activity,p.request_id,p]);
async function setup(){
 await db.query(read('fixture.sql'));
 // Execute ONLY these two unaltered security-invoker functions, no migration.
 const src=read('../../integration/historique-valide/FAMILLE-NAXA/20261204095451_bootik_qualified_isolated_native_schema_v1.sql');
 for(const name of ['bk_return_action','bk_return_state']){
  const marker='create function bootik.'+name+'(';
  const start=src.indexOf(marker),end=src.indexOf('end $$;',start);
  assert.ok(start>=0&&start===src.lastIndexOf(marker)&&end>start);
  const fn=src.slice(start,end+7);
  assert.equal(fn.split('$$').length,3);
  assert.match(fn,/security invoker/);
  await db.query(fn);
 }
 await db.query("insert into bk_members values($1,$2,$3,'promoteur')",[org,app,user]);
 await db.query("insert into bk_catalog_items values($1,$2,$3,$4,'piece','active','Sacs')",[item,org,app,activity]);
 for(const [site,n] of [[a,10],[b,20]]){
  await db.query('insert into bk_registers values($1,$2,$3,$4,$5)',[id(n),org,app,activity,site]);
  await db.query('insert into bk_cash_sessions values($1,$2)',[id(n+1),id(n)]);
  await db.query('insert into bk_cash_checkouts(id,session_id,noncash_fcfa,credit_fcfa,cash_fcfa,total_fcfa,sale_groups,receipt_snapshot) values($1,$2,0,0,4000,4000,$3,$4)',
   [id(n+2),id(n+1),JSON.stringify([id(n+3)]),{number:'BK-'+n}]);
  await db.query('insert into bk_item_sale_groups values($1,$2,$3)',[id(n+3),item,JSON.stringify([{sale_id:id(n+4)}])]);
  await db.query('insert into bk_sales values($1,$2,$3,$4,$5,$6,5,800,350)',[id(n+4),org,app,activity,site,id(n+5)]);
  await db.query('insert into bk_inventory_balances values($1,$2,$3,$4,$5,$6,$7,null,$8,0,350,now())',
   [id(n+5),org,app,activity,site,item,id(n+6),n]);
 }
}
test('Deux sites, un avoir et deux rattachements après perte de réponse',{timeout:75000},async t=>{
 assert.equal(process.env.RUNNER_ENVIRONMENT,'github-hosted');
 assert.equal(process.env.PGHOST,process.env.RUNNER_TEMP+'/bootik');
 await db.connect();
 t.after(()=>db.end());
 await setup();
 const bundle=await build({stdin:{loader:'tsx',resolveDir:process.cwd(),contents:[
  "import React from 'react';import {createRoot} from 'react-dom/client';",
  "import {ReturnsPanel} from '../../integration/FAMILLE-NAXA/apps/web/bootik/src/ReturnsPanel';",
  'const session='+JSON.stringify(session)+';',
  'const props={base:location.origin,session,site:location.pathname.slice(1),activity:'+JSON.stringify(activity)+'};',
  'createRoot(document.getElementById("app")).render(<ReturnsPanel {...props}/>);'
 ].join('\n')},bundle:true,write:false,nodePaths:[path.resolve('node_modules')]});
 const browser=await chromium.launch({executablePath:process.env.CHROME_BIN});
 t.after(()=>browser.close());
 const ctx=await browser.newContext({serviceWorkers:'block'});
 const calls=[],errors=[];
 let drop=true;
 // Local HTTP boundary. The real client and PostgreSQL functions process the data.
 await ctx.route('**/*',async route=>{
  const r=route.request(),u=new URL(r.url());
  if(u.origin!==origin)return route.abort();
  if(u.pathname==='/bundle.js')return route.fulfill({contentType:'text/javascript',body:bundle.outputFiles[0].text});
  if(r.method()==='GET')return route.fulfill({contentType:'text/html',body:'<!doctype html><meta charset="utf-8"><div id="app"></div><script src="/bundle.js"></script>'});
  try{
   const {app_id,site_id:site,action:name,payload:p}=r.postDataJSON();
   assert.equal(u.pathname,'/operation');assert.equal(app_id,'BOOTIK');
   assert.ok([a,b].includes(site));assert.equal(p.activity_id,activity);
   let result;
   if(name==='return-state')result=await state(site);
   else{
    assert.equal(name,'return-action');
    const {request_id,kind}=p;
    result={event_id:await action(site,p)};
    assert.equal(result.event_id,request_id);
    calls.push({site,kind,request_id});
    if(kind==='refund'&&drop){drop=false;return route.abort('connectionreset')}
   }
   return route.fulfill({json:{app_id,site_id:site,organization_id:org,member_id:user,action:name,state:'acknowledged',result}});
  }catch(e){console.error(e.message);errors.push(e.message);return route.abort()}
 });
 const click=(tab,name)=>tab.getByRole('button',{name,exact:true}).click();
 const choose=(tab,label,value)=>tab.getByLabel(label,{exact:true}).selectOption(value);
 const open=async(site,sale)=>{
  const tab=await ctx.newPage();tab.setDefaultTimeout(7000);
  tab.on('pageerror',e=>errors.push(e.message));
  await tab.goto(origin+'/'+site);
  await click(tab,'Charger les retours');
  await choose(tab,'Ligne de vente à retourner',sale);
  return tab;
 };
 const first=await open(a,id(14));
 await first.getByLabel('Quantité retournée').fill('2');
 await first.getByLabel('Motif du retour').fill('Défaut de couture');
 await click(first,'Confirmer le retour physique');
 await first.getByText(/Avoir 1600 · Restant 1600 FCFA/).waitFor();
 const note=(await state(a)).items[0];
 assert.equal(note.id,calls[0].request_id);
 const second=await open(b,id(24));
 assert.equal(await second.getByText(/Avoir 1600/).count(),0);
 await assert.rejects(action(b,{kind:'receive',request_id:id(50),checkout_id:id(12),sale_id:id(14),quantity:1,
  disposition:'blocked',reason:'Mauvais site'}),/BOOTIK_SCOPE_DENIED/);
 const stock=async()=> (await db.query('select quantity_on_hand::int as total,quantity_damaged::int as blocked from bk_inventory_balances order by location_id')).rows;
 assert.deepEqual(await stock(),[{total:12,blocked:2},{total:20,blocked:0}]);
 assert.equal(await scalar('select count(*)::int from bk_inventory_movements where movement_code=\'sale_return\''),1);
 t.diagnostic('One blocked return at site A. Same item at site B unchanged.');
 // Already-declared synthetic outflows, including an excessive amount and another site.
 for(const [n,sid,amount] of [[30,11,600],[31,11,1000],[32,11,1700],[33,21,300]])
  await db.query("insert into bk_cash_movements(id,session_id,kind,amount_fcfa,reason) values($1,$2,'out',$3,$4)",[id(n),id(sid),amount,'Remboursement '+note.number]);
 await assert.rejects(action(a,{kind:'refund',request_id:id(51),return_id:note.id,movement_id:id(33)}),/BOOTIK_REFUND_MOVEMENT_INVALID/);
 const attach='Rattacher le remboursement déclaré',selector='Sortie de caisse déjà enregistrée';
 const prepare=async()=>{
  const tab=await open(a,id(14));
  await choose(tab,'Avoir à rembourser',note.id);
  await choose(tab,selector,id(30));
  return tab;
 };
 const tab=await prepare(),retry=await prepare();
 const offered=await tab.getByLabel(selector,{exact:true}).locator('option').evaluateAll(list=>list.map(x=>x.value).sort());
 assert.deepEqual(offered,['',id(30),id(31)]);
 await click(tab,attach);await tab.getByText(/Opération non confirmée/).waitFor();
 assert.equal((await state(a)).items[0].due_fcfa,'1000');
 await tab.close();
 await click(retry,attach);
 await retry.getByText(/Avoir 1600 · Restant 1000 FCFA/).waitFor();
 assert.equal(calls[1].request_id,calls[2].request_id);
 assert.equal(await scalar('select count(*)::int from bk_return_refunds'),1);
 t.diagnostic('Committed partial cash link survived a lost response and a second tab.');
 await choose(retry,selector,id(31));await click(retry,attach);
 await retry.getByText(/Avoir 1600 · Restant 0 FCFA/).waitFor();
 assert.notEqual(calls[2].request_id,calls[3].request_id);
 assert.equal(calls.length,4);
 assert.equal((await state(a)).items[0].refunded_fcfa,'1600');
 assert.deepEqual((await state(b)).items,[]);
 assert.equal(await scalar('select count(*)::int from bk_return_refunds'),2);
 assert.equal(await scalar('select count(*)::int from bk_cash_movements'),4);
 assert.deepEqual(await stock(),[{total:12,blocked:2},{total:20,blocked:0}]);
 assert.doesNotMatch(await retry.evaluate(()=>JSON.stringify(localStorage)),/Défaut de couture|synthetic|sale_id|movement_id|return_id/);
 assert.deepEqual(errors,[]);
 t.diagnostic('Two links, total 1600 XAF. No extra movement, no residual due or cross-site credit.');
});
