import {build} from 'esbuild';
import assert from 'node:assert/strict';
import {chromium} from 'playwright-core';
import path from 'node:path';

// Compile the actual React panels, operations and outbox. Only the HTTP
// server is a double. Exercise real tab closure, localStorage and Web Locks.
const source='../../integration/FAMILLE-NAXA/apps/web/bootik/src';
const id=n=>'00000000-0000-4000-8000-'+String(n).padStart(12,'0');
const org=id(1),user=id(2),site=id(3),activity=id(4),purchase=id(5),sale=id(6);
const session={app_id:'BOOTIK',role:'promoteur',organization_id:org,member_id:user,
 access_token:'synthetic-session-only',expires_at:Date.now()+600000,sites:[{id:site}]};
const bundle=await build({
 stdin:{loader:'tsx',resolveDir:process.cwd(),contents:`
 import React from 'react';
 import {createRoot} from 'react-dom/client';
 import {stockIntent} from '${source}/stock-intent.mjs';
 window.stockIntent=stockIntent;
 import {PurchasePanel} from '${source}/PurchasePanel';
 import {ReturnsPanel} from '${source}/ReturnsPanel';
 const props={base:location.origin,session:${JSON.stringify(session)},site:'${site}',activity:'${activity}'};
 const Panel=location.pathname==='/return'?ReturnsPanel:PurchasePanel;
 createRoot(document.getElementById('app')).render(<Panel {...props}/>);
 `},bundle:true,write:false,nodePaths:[path.resolve('node_modules')]
});
const inventory={available:9,blocked:0,received:0,debt:0,remaining:5,notes:[]};
const events=new Map(),seen=[],errors=[];
let fault='drop';
function operate({action,payload:p,app_id,site_id}){
 assert.equal(app_id,'BOOTIK');assert.equal(site_id,site);
 if(action==='partners')return {suppliers:[]};
 if(action==='catalog')return {items:[],next_cursor:null};
 if(action==='purchase-group-list')return {items:[]};
 if(action==='purchases')return {orders:[{id:purchase,reference:'BC-1',supplier_name:'Fournisseur',item_name:'Sacs',quantity:10,received_quantity:inventory.received,payable_fcfa:inventory.debt}]};
 if(action==='return-state')return {lines:[{sale_id:sale,checkout_id:id(7),remaining_quantity:inventory.remaining,receipt_number:'V-1',display_name:'Sacs'}],items:inventory.notes,movements:[]};
 assert.ok(['purchase-receive','return-action'].includes(action));
 const incoming=action==='purchase-receive';
 const key=incoming?p.receipt_id:p.request_id;
 assert.match(key,/^[a-f0-9-]{36}$/);seen.push(key);
 if(fault==='refused')return {approval_state:'refused'};
 if(events.has(key)){assert.deepEqual(events.get(key).request,p);return events.get(key).result}
 assert.equal(p.quantity,2);
 if(incoming){
  assert.equal(p.order_id,purchase);assert.equal(p.freight_fcfa,0);
  inventory.received+=2;inventory.available+=2;inventory.debt+=1000;
 }else{
  assert.equal(p.kind,'receive');assert.equal(p.sale_id,sale);assert.equal(p.checkout_id,id(7));
  assert.equal(p.disposition,'blocked');assert.equal(p.activity_id,activity);
  inventory.blocked+=2;inventory.remaining-=2;
  inventory.notes.push({id:id(9),number:'AV-1',quantity:2,amount_fcfa:1600,due_fcfa:1600,disposition:'blocked'});
 }
 const result=incoming?{receipt_id:key}:{event_id:key};
 events.set(key,{request:p,result});return result;
}
const browser=await chromium.launch({executablePath:process.env.CHROME_BIN});
try{
 const ctx=await browser.newContext({serviceWorkers:'block'});
 await ctx.route('**/*',async route=>{
  const r=route.request(),url=new URL(r.url());
  if(url.origin!=='https://bootik.invalid')return route.abort();
  if(url.pathname==='/bundle.js')return route.fulfill({contentType:'text/javascript',body:bundle.outputFiles[0].text});
  if(r.method()==='GET')return route.fulfill({contentType:'text/html',body:'<!doctype html><meta charset="utf-8"><div id="app"></div><script src="/bundle.js"></script>'});
  try{
   assert.equal(url.pathname,'/operation');
   const req=r.postDataJSON(),result=operate(req);
   const envelope={app_id:'BOOTIK',organization_id:org,member_id:user,site_id:site,action:req.action,state:'acknowledged',result};
   if(['purchase-receive','return-action'].includes(req.action)){
    const mode=fault;fault=null;
    if(mode==='drop')return route.abort('connectionreset');
    if(mode==='wrong')envelope.result={event_id:id(777)};
   }
   return route.fulfill({json:envelope});
  }catch(e){errors.push(e);return route.abort()}
 });
 async function open(flow){
  const tab=await ctx.newPage();tab.setDefaultTimeout(6000);
  tab.on('pageerror',e=>{errors.push(e);console.error(e.message)});await tab.goto('https://bootik.invalid/'+flow);
  const purchaseTab=flow==='purchase';
  await tab.getByRole('button',{name:purchaseTab?'Charger les achats':'Charger les retours'}).click();
  await tab.getByLabel(purchaseTab?'Commande fournisseur':'Ligne de vente à retourner',{exact:true}).selectOption(purchaseTab?purchase:sale);
  return tab;
 }
 async function receive(tab,qty='2'){
  await tab.getByLabel('Quantité réception achat').fill(qty);
  const button=tab.getByRole('button',{name:'Confirmer la réception fournisseur'});
  if(qty==='11'){assert.equal(await button.isDisabled(),true);return}
  await button.click();
 }
 async function returnGoods(tab){
  await tab.getByLabel('Quantité retournée').fill('2');
  await tab.getByLabel('Motif du retour').fill('Emballage de test endommagé');
  await tab.getByRole('button',{name:'Confirmer le retour physique'}).click();
 }
 let tab=await open('purchase');const stale=await open('purchase');
 await receive(tab,'11');assert.equal(seen.length,0);
 await receive(tab);await tab.getByText(/Opération non confirmée/).waitFor();
 await receive(stale,'3');
 await stale.getByText(/Réception en attente/).waitFor();
 assert.equal(seen.length,1);
 await tab.close();tab=await open('purchase');await receive(tab);
 await tab.getByText(/Opération confirmée par le serveur/).waitFor();
 await tab.getByText(/Reçu 2\/10 · Dette 1000/).waitFor();
 assert.equal(seen.length,2);assert.equal(seen[0],seen[1]);
 await receive(stale,'3');await stale.getByText(/Réception déjà confirmée/).waitFor();
 console.log('PASS 5 · modifier la quantité dans un onglet ancien ne crée pas de réception');
 assert.equal(seen.length,2);await stale.close();await tab.close();
 assert.deepEqual([inventory.received,inventory.available,inventory.debt],[2,11,1000]);
 console.log('PASS 1 · réception partielle, dépassement bloqué, réponse perdue, réouverture et onglet obsolète');
 tab=await open('return');fault='wrong';await returnGoods(tab);
 await tab.getByText(/Opération non confirmée/).waitFor();await tab.close();
 tab=await open('return');await returnGoods(tab);
 await tab.getByText(/Retour ou remboursement confirmé/).waitFor();
 await tab.getByText(/AV-1 · Qté 2 · Avoir 1600 · Restant 1600 FCFA · Bloqué/).waitFor();
 assert.equal(seen.length,4);assert.equal(seen[2],seen[3]);assert.notEqual(seen[0],seen[2]);
 assert.equal(events.size,2);assert.equal(inventory.notes.length,1);
 assert.deepEqual([inventory.available,inventory.blocked,inventory.remaining],[11,2,3]);
 console.log('PASS 2 · accusé étranger refusé, un avoir de gestion et deux unités bloquées, aucune remise en vente');
 const local=await tab.evaluate(()=>JSON.stringify(localStorage));
 assert.doesNotMatch(local,/Emballage|synthetic-session-only|checkout_id|sale_id|freight_fcfa/);
 assert.deepEqual(errors,[]);
 console.log('PASS 3 · aucun motif, accès ou contenu de mouvement dans localStorage');
 await tab.close();tab=await open('purchase');
 fault='refused';await receive(tab);
 await tab.getByText('Approbation refusée.').waitFor();
 await receive(tab);
 await tab.getByText(/Reçu 4\/10 · Dette 2000/).waitFor();
 assert.equal(seen.length,6);
 assert.notEqual(seen[4],seen[0]);
 assert.notEqual(seen[4],seen[5]);
 assert.equal(inventory.available,13);
 assert.equal(inventory.notes.length,1);
 console.log('PASS 4 · une nouvelle réception identique reste possible après refus explicite');
 const cross=await tab.evaluate(async({session,site,activity,purchase,sale})=>{
  const calls=[],confirm=async id=>{calls.push(id);return {event_id:id}};
  const payload={kind:'receive',sale_id:sale,quantity:1,reason:'Reprise de test'};
  const send=(location,data,fn)=>window.stockIntent(session,location,activity,'return-receive',data,3,fn);
  const errors=[];
  try{await send(site,payload,async id=>{calls.push(id);throw Error('offline')})}catch(e){errors.push(e.message)}
  try{await send(site,{...payload,reason:'Autre motif'},confirm)}catch(e){errors.push(e.message)}
  await send('other-site',payload,confirm);
  await send(site,payload,confirm);
  try{await send(site,{...payload,quantity:2},confirm)}catch(e){errors.push(e.message)}
  return {calls,errors,local:JSON.stringify(localStorage)};
 },{session,site,activity,purchase,sale});
 assert.deepEqual(cross.errors,['offline','STOCK_PENDING','STOCK_REFRESH']);
 assert.equal(cross.calls.length,3);assert.equal(cross.calls[0],cross.calls[2]);
 assert.notEqual(cross.calls[0],cross.calls[1]);
 assert.doesNotMatch(cross.local,/Reprise de test|Autre motif|other-site|synthetic-session-only/);
 assert.deepEqual(errors,[]);
 console.log('PASS 6 · deux sites, réponse perdue, reprise du même retour et refus d’un motif concurrent');
}finally{await browser.close()}
