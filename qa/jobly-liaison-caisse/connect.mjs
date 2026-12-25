import test from 'node:test';
import {zippleLab} from './zipple-lab.mjs';
import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {execFileSync} from 'node:child_process';
import {createHash} from 'node:crypto';
import {chromium} from 'playwright-core';
import {createBusinessGateway} from '../../integration/FAMILLE-NAXA/supabase/functions/zipple-business/business-gateway.mjs';
import {handle} from '../../integration/FAMILLE-NAXA/supabase/functions/grillad/handler.mjs';
import {client} from '../../integration/FAMILLE-NAXA/apps/web/grillad/src/connected-api.mjs';

// Injected local transports only. No Supabase runtime, accounts, credentials,
// migration, hosted data, real order or external HTTP request.
globalThis.fetch=()=>{throw Error('External transport disabled')};
assert.equal(process.env.RUNNER_ENVIRONMENT,'github-hosted');
assert.equal(process.env.PGHOST,process.env.RUNNER_TEMP+'/liaison');
const content=path=>readFileSync('integration/FAMILLE-NAXA/'+path,'utf8');
const db=input=>execFileSync('psql',['-XAtq','-v','ON_ERROR_STOP=1'],{
  input,encoding:'utf8',stdio:['pipe','pipe','pipe']
}).trim();
const quote=value=>value==null?'null':"'"+(typeof value==='object'?JSON.stringify(value):String(value)).replaceAll("'","''")+"'";
const digest=text=>createHash('sha256').update(text).digest('hex');
const id=n=>'00000000-0000-4000-8000-'+String(n).padStart(12,'0');
const org=id(1),site=id(2),link=id(3),item=id(4),actor=id(5),order=id(6),other=id(7);
const guest='a'.repeat(64),ticket='b'.repeat(64),table=digest(ticket);
const guestHash=digest(guest),origin='https://table.invalid';
const endpoint='https://fixture.invalid/functions/v1/grillad';
const json=(value,status=200)=>new Response(JSON.stringify(value),{status,headers:{'Content-Type':'application/json'}});
const identity={url:'https://storage.invalid',key:'fixture-public',service:'fixture-laboratory',origins:[origin]};
const lines=[{item,qty:2}];
const zipItem=id(30),zipSession=id(31),zipTable=id(32),zipAccess='d'.repeat(64),accessHash=digest(zipAccess);

// Select only the business functions by name. Never load a complete SQL
// draft. Views of identity, scope, partner availability
// are fixtures. The GrillaD order, stock and replay code is the project code.
function business(file,name){
 const source=content('supabase/drafts/grillad_connect_'+file+'.sql');
 const pattern='function grillad_private.'+name+'(';
 const lines=source.split('\n'), start=lines.findIndex(s=>s.startsWith('create ') && s.includes(pattern));
 assert.ok(start>=0,name);
 const end=lines.findIndex((s,i)=>i>=start&&s.includes('$$;'));
 assert.ok(end>=start);
 return lines.slice(start,end+1).join('\n');
}
const baseline=[
 'create schema auth;create schema grillad_private;create schema famille_core;',
 "create function auth.uid() returns uuid language sql as $$select '"+actor+"'::uuid$$;",
 "create function grillad_private.scope(uuid,uuid) returns text language sql as $$select 'owner'::text$$;",
 'create table famille_core.locations(id uuid,organization_id uuid,name text);',
 'create table grillad_private.connect_links(id uuid primary key,org uuid,site uuid,token_hash text,enabled boolean);',
 'create function grillad_private.connect_active(uuid) returns boolean language sql as $$select exists(select 1 from grillad_private.connect_links where id=$1 and enabled)$$;',
 'create table grillad_private.connect_table_pairs(link uuid,zipple_hash text,enabled boolean);',
 'create table grillad_private.items(id uuid primary key,org uuid,site uuid,active boolean,name text,family text,price bigint,cost bigint,prepared bigint,sold bigint,connect_reserved bigint check(connect_reserved>=0));',
 'create table grillad_private.connect_catalog(link uuid,item uuid,org uuid,site uuid);',
 "create table grillad_private.connect_orders(id uuid primary key,link uuid,org uuid,site uuid,request jsonb,total bigint,status text default 'submitted',created_at timestamptz default now(),updated_at timestamptz default now());",
 'create table grillad_private.connect_lines(order_id uuid,org uuid,site uuid,item uuid,qty bigint,price bigint,cost bigint);',
 'create table grillad_private.connect_history(order_id uuid,event uuid,actor uuid,status text,request jsonb,primary key(order_id,event));',
 'create table grillad_private.cash(id uuid,org uuid,site uuid,closed_at timestamptz);',
 zippleLab({org,site,actor,item:zipItem,guestHash,accessHash,session:zipSession,table:zipTable}),
 "insert into famille_core.locations values('"+site+"','"+org+"','Partenaire test');",
 "insert into grillad_private.connect_links values('"+link+"','"+org+"','"+site+"','fixture-link',true);",
 "insert into grillad_private.connect_table_pairs values('"+link+"','"+table+"',true);",
 "insert into grillad_private.items values('"+item+"','"+org+"','"+site+"',true,'Brochette','Tests',1500,400,3,1,0);",
 "insert into grillad_private.connect_catalog values('"+link+"','"+item+"','"+org+"','"+site+"');",
 ...['connect_qr','connect_public_catalog','connect_submit','connect_public_status'].map(n=>business('v1',n)),
 ...['connect_transition_method','connect_transition'].map(n=>business('tenders_v1',n)),
 ...['market_link','market_list','market_request'].map(n=>business('multi_partner_v1',n))
];
function inventory(){
 return JSON.parse(db("select json_build_array(prepared-sold-connect_reserved,connect_reserved,sold,(select available_qty from zp_menu_items),(select count(*) from grillad_private.connect_orders),(select count(*) from grillad_private.connect_history)) from grillad_private.items;"));
}
let replyMode='normal',ticketMode='normal';
const zipple=createBusinessGateway({origins:[origin],allowGuestOpen:true,rpc:async(name,args)=>{
 if(name==='zp_create_order'||name==='zp_cancel_unprepared_order'||name==='zp_guest_menu'){
  const fields={zp_create_order:['p_access','p_guest_hash','p_site','p_channel','p_table_session','p_request','p_lines'],
   zp_cancel_unprepared_order:['p_access','p_site','p_order','p_reason'],zp_guest_menu:['p_guest_hash']}[name];
  assert.deepEqual(Object.keys(args).sort(),[...fields].sort());
  try{
   const value=db('select to_jsonb(public.'+name+'('+fields.map(f=>quote(args[f])).join(',')+'));');
   return value?JSON.parse(value):null;
  }catch(e){
   const code=e.stderr.match(/ERROR:\s+(DENIED|ITEM_UNAVAILABLE|IDEMPOTENCY_CONFLICT)\b/)?.[1];
   if(code)throw Error(code);
   console.error(e.stderr.slice(0,320));throw e;
  }
 }
 assert.deepEqual(args,{p_guest_hash:guestHash});
 assert.equal(name,'grillad_zipple_issue_ticket');
 return {ticket:ticketMode==='alias'?args.p_guest_hash:ticket,expires_at:new Date(Date.now()+300000).toISOString(),partner_count:1};
}});
const zip=(action,payload={})=>zipple(new Request(origin+'/zipple-business/'+action,{
 method:'POST',headers:{origin,authorization:'Guest '+guest,'Content-Type':'application/json'},
 body:JSON.stringify({app_id:'ZIPPLE',...payload})
}));
async function zipStock(){
 const r=await zip('guest_menu');assert.equal(r.status,200);
 const menu=(await r.json()).data;
 assert.equal(menu.site_id,site);assert.equal(menu.table_session_id,zipSession);
 assert.equal(menu.menu.length,1);assert.equal(menu.menu[0].id,zipItem);
 const remaining=Number(db("select zp_sellable_channel_qty("+quote(zipItem)+",'table');"));
 assert.equal(menu.menu[0].available,remaining>0);
 return remaining;
}
const adapters={
 grillad_market_list:['p_table'],
 grillad_market_request:['p_table','p_link','p_action','p_order','p_lines'],
 grillad_connect_transition:['p_org','p_site','p_order','p_event','p_next','p_received','p_reason']
};
async function rpc(url,init){
 const operation=url.split('/').at(-1),params=JSON.parse(init.body),names=adapters[operation];
 assert.ok(names);assert.deepEqual(Object.keys(params).sort(),[...names].sort());
 if(operation.startsWith('grillad_market')){
  assert.equal(init.headers.Authorization,'Bearer '+identity.service);
  assert.equal(params.p_table,table);
 }else assert.equal(init.headers.Authorization,'Bearer test-seller');
 let response;
 try{
  response=JSON.parse(db('select grillad_private.'+operation.slice('grillad_'.length)+'('+names.map(n=>quote(params[n])).join(',')+');'));
 }catch(e){
  if(/GRILLAD_(ORDER_DENIED|PAIR_DENIED)/.test(e.stderr))return json({code:'42501'},403);
  if(/GRILLAD_(STATUS|REASON|STOCK_OR_PRICE_CHANGED|REPLAY_CONFLICT|NOT_AVAILABLE)/.test(e.stderr))return json({code:'22023'},400);
  console.error(String(e.stderr).slice(0,300));throw e;
 }
 // Lose the HTTP reply after the SQL transaction reached COMMIT.
 const mode=replyMode;replyMode='normal';
 if(mode==='drop')throw Error('Disconnected after commit');
 if(mode==='wrong')return json({...response,id:other});
 if(mode==='stale')return json({...response,status:'accepted'});
 return json(response);
}
const transport=async(_url,init)=>handle(new Request(endpoint,{...init,headers:{...init.headers,origin}}),identity,rpc);
// The production URL parser requires the provider suffix. The injected
// function above receives the call in memory and never sends a network request.
const api=client('https://fixture.supabase.co/functions/v1/grillad','sb_publishable_fixture',transport);
const seller=(body)=>api(body,'test-seller');
const step=(next,event,more={})=>({action:'connect_transition',org,site,order,event:id(event),next,...more});
const grab=async(page,key)=>page.evaluate(key=>window.resume.readDurableResume(key),key);

test('ZIPPLE to GrillaD: explicit sharing, interrupted submit, cancellation and replay',async t=>{
 db(baseline.join('\n'));
 let qr;
 await t.test('reject a credential digest passed as a ticket, then open the dedicated link',async()=>{
  assert.equal(await zipStock(),17);
  ticketMode='alias';assert.equal((await zip('guest_grillad_ticket',{consent:true})).status,503);
  ticketMode='normal';assert.equal((await zip('guest_grillad_ticket',{consent:false})).status,400);
  const r=await zip('guest_grillad_ticket',{consent:true});assert.equal(r.status,200);
  const issued=(await r.json()).data;
  assert.equal(issued.url,'https://grillad.pages.dev/#table='+ticket);
  assert.ok(!JSON.stringify(issued).includes(guestHash));
  qr=new URL(issued.url).hash.slice(7);
  const partners=await api({action:'market_list',table:qr});
  assert.deepEqual(partners.partners.map(p=>p.id),[link]);
  assert.deepEqual(inventory(),[2,0,1,17,0,0]);
 });
 const market=(operation,params={})=>api({action:'market_request',table:qr,link,operation,...params});
 const browser=await chromium.launch({executablePath:process.env.CHROME_BIN,headless:true});
 try{
  const context=await browser.newContext({serviceWorkers:'block'});
  await context.route('**/*',route=>{
   const u=new URL(route.request().url());
   if(u.origin!==origin)return route.abort();
   if(u.pathname==='/resume.mjs')return route.fulfill({contentType:'text/javascript',body:content('apps/web/grillad/src/connect-resume.mjs')});
   return route.fulfill({contentType:'text/html',body:'<!doctype html><title>Partenaire test</title>'});
  });
  async function open(){
   const page=await context.newPage();await page.goto(origin);
   await page.evaluate(async()=>{window.resume=await import('/resume.mjs')});
   return page;
  }
  let tab=await open();
  const key=await tab.evaluate(pair=>window.resume.resumeKey(pair),qr+'_'+link);
  assert.ok(!key.includes(qr));
  await t.test('tab reopening after submission loses the reply but not the request',async()=>{
   assert.equal((await market('catalog')).items[0].available,true);
   await assert.rejects(market('submit',{link:id(99),order,lines}),{status:403});
   const pending={state:'pending',order,lines};
   await tab.evaluate(([k,v])=>window.resume.saveDurableResume(k,v),[key,pending]);
   replyMode='drop';await assert.rejects(market('submit',{order,lines}),{status:503});
   await tab.close();tab=await open();
   const saved=await grab(tab,key);assert.deepEqual(saved,pending);
   const receipt=await market('submit',{order:saved.order,lines:saved.lines});
   assert.deepEqual([receipt.id,receipt.status,receipt.total],[order,'submitted',3000]);
   await tab.evaluate(([k,order])=>window.resume.saveDurableResume(k,{state:'confirmed',order}),[key,order]);
   await assert.rejects(market('submit',{order,lines:[{item,qty:1}]}),{status:400});
   assert.deepEqual(inventory(),[2,0,1,17,1,0]);
  });
  await t.test('reserve once and reject another order when no portions are available',async()=>{
   await market('submit',{order:other,lines});
   const accept=step('accepted',10);
   await assert.rejects(seller({...accept,site:id(99)}),{status:403});
   assert.equal((await seller(accept)).status,'accepted');
   assert.equal((await seller(accept)).status,'accepted');
   await assert.rejects(seller({...accept,order:other,event:id(95)}),{status:400});
   assert.deepEqual(inventory(),[0,2,1,17,2,1]);
   assert.equal((await market('catalog')).items[0].available,false);
   assert.equal(await zipStock(),17);
   await assert.rejects(seller(step('cancelled',11,{reason:' '})),{status:400});
   assert.deepEqual(inventory(),[0,2,1,17,2,1]);
  });
  await t.test('ZIPPLE order, lost reply, retry and cancellation preserve the active GrillaD reservation',async()=>{
   const body={site_id:site,table_session_id:zipSession,request_id:id(33),lines:[{item_id:zipItem,qty:3}]};
   const create=payload=>zip('guest_order_create',payload);
   assert.equal((await create({...body,site_id:id(99)})).status,403);
   assert.equal((await create(body)).status,200); // First HTTP body lost after commit.
   const retry=await create(body);
   assert.equal(retry.status,200);
   const saved=(await retry.json()).data;
   assert.equal(saved.status,'received');assert.equal(saved.total_xaf,1500);
   assert.equal((await create({...body,lines:[{item_id:zipItem,qty:1}]})).status,409);
   assert.equal(await zipStock(),14);
   assert.deepEqual(inventory(),[0,2,1,14,2,1]);
   assert.equal(db("select count(*) from zp_orders;"),"1");
   const cancel=()=>zipple(new Request(origin+'/zipple-business/cancel',{
    method:'POST',headers:{origin,authorization:'Bearer '+zipAccess,'Content-Type':'application/json'},
    body:JSON.stringify({app_id:'ZIPPLE',site_id:site,order_id:saved.id,reason:'Annulation de test'})
   }));
   assert.equal((await (await cancel()).json()).data,true);
   assert.equal((await (await cancel()).json()).data,false);
   assert.equal(db("select count(*) from zp_order_events where event_type='cancel';"),"1");
   assert.equal(await zipStock(),17);assert.deepEqual(inventory(),[0,2,1,17,2,1]);
   console.log('PASS · deux stocks SQL, ZIPPLE 17 → 14 → 17, GrillaD reste réservé');
  });
  await t.test('lost cancellation, wrong and stale receipts: only one stock release',async()=>{
   const cancel=step('cancelled',12,{reason:'Demande de test'});
   for(const mode of ['drop','wrong','stale']){
    replyMode=mode;
    await assert.rejects(seller(cancel),mode==='drop'?{status:503}:{status:503,message:'CONNECT_TRANSITION_UNCONFIRMED'});
    assert.deepEqual(inventory(),[2,0,1,17,2,2]);
   }
   const receipt=await seller(cancel);
   assert.deepEqual(receipt,{id:order,status:'cancelled'});
   await assert.rejects(seller({...cancel,reason:'Autre intention'}),{status:400});
   assert.deepEqual(inventory(),[2,0,1,17,2,2]);
  });
  await t.test('an older gateway cannot acknowledge another order or transition',async()=>{
   for(const result of [null,{id:other,status:'cancelled'},{id:order,status:'ready'}]){
    const legacy=client('https://fixture.supabase.co/functions/v1/grillad','sb_publishable_fixture',async()=>json({result}));
    await assert.rejects(legacy(step('cancelled',12),'test-seller'),{message:'CONNECT_RECEIPT_UNCONFIRMED'});
   }
  });
  await t.test('reread the two inventories and discard only the confirmed browser record',async()=>{
   await tab.close();tab=await open();
   assert.deepEqual(await grab(tab,key),{state:'confirmed',order});
   assert.equal((await market('status',{order})).status,'cancelled');
   assert.equal((await market('status',{order:other})).status,'submitted');
   assert.equal((await market('catalog')).items[0].available,true);
   assert.equal(await zipStock(),17);
   await tab.evaluate(([k,order])=>window.resume.clearDurableResume(k,order),[key,order]);
   assert.equal(await grab(tab,key),null);
   db('update grillad_private.connect_table_pairs set enabled=false');
   await assert.rejects(market('status',{order}),{status:403});
   assert.deepEqual(inventory(),[2,0,1,17,2,2]);
  });
 }finally{await browser.close()}

 console.log('PASS · 2 commandes GrillaD, 1 commande ZIPPLE, annulations et restitutions uniques');
});
