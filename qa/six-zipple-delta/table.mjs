import assert from 'node:assert/strict';
import test from 'node:test';
import {execFileSync} from 'node:child_process';
import {createHash,randomUUID} from 'node:crypto';
import {readFileSync} from 'node:fs';
import {zippleLab} from '../jobly-liaison-caisse/zipple-lab.mjs';
import {createBusinessGateway} from '../../integration/FAMILLE-NAXA/supabase/functions/zipple-business/business-gateway.mjs';

assert.equal(process.env.RUNNER_ENVIRONMENT,'github-hosted');
assert.equal(process.env.PGHOST,process.env.RUNNER_TEMP+'/table');
globalThis.fetch=()=>{throw Error('No external requests')};
const origin='https://table.invalid',qr='a'.repeat(64),staff='b'.repeat(64);
const digest=value=>createHash('sha256').update(value).digest('hex');
const [org,site,actor,item,session,table,cash]=Array.from({length:7},()=>randomUUID());
const read=path=>readFileSync(path,'utf8');
const source=read('integration/historique-valide/FAMILLE-NAXA/20261203085412_zipple_business_filiere_initiale.sql').split('\n');
const names=['guest_open_guard','open_guest','can_operate','can_prepare','cash_desk_access','advance_line',
 'credit_status','split_lines','split_collect','table_bill','close_table','guest_receipt'];
function extract(name){
 const start=source.findLastIndex(l=>l.startsWith('create ')&&l.includes('function public.zp_'+name+'('));
 assert.ok(start>=0,name);
 const body=source.slice(start).join('\n');
 const opening=/\bas\s+(\$\w*\$)/i.exec(body);
 assert.ok(opening&&opening.index<500,name);
 const end=body.indexOf(opening[1]+';',opening.index+opening[0].length);
 assert.ok(end>0,name);
 const sql=body.slice(0,end+opening[1].length+1);
 assert.equal(sql.split(opening[1]).length,3,name);
 assert.match(sql,/security invoker/i);
 return sql;
}
function db(input){
 try{
  return execFileSync('psql',['-XAtq','-v','ON_ERROR_STOP=1','-v','qr='+digest(qr),'-v','cash='+cash],
    {input,encoding:'utf8',stdio:'pipe'}).trim();
 }catch(e){
  const message=String(e.stderr).match(/ERROR:\s+(.+)/)?.[1]??'psql failed';
  if(!/^[A-Z_]+$/.test(message)) console.error(message);
  throw Error(message);
 }
}
// Identity, plan, stock and open cash desk are local fixtures. Execute only
// selected product functions with the actual gateway, no migration or remote RPC.
db([zippleLab({org,site,actor,item,session,table,guestHash:digest('unused'),accessHash:digest(staff)}),
 read('qa/six-zipple-delta/fixture.sql'),...names.map(extract)].join('\n'));
const allowed=new Set([...names,'guest_menu','create_order'].map(n=>'zp_'+n));
const quote=v=>v==null?'null':"'"+(typeof v==='object'?JSON.stringify(v):String(v)).replaceAll("'","''")+"'";
const gateway=createBusinessGateway({origins:[origin],allowGuestOpen:true,rpc:async(name,args)=>{
 assert.ok(allowed.has(name),name);
 const params=Object.entries(args).map(([k,v])=>{
  assert.match(k,/^p_[a-z_]+$/);
  return k+'=>'+quote(v);
 });
 return JSON.parse(db('select to_jsonb(public.'+name+'('+params.join(',')+'));'));
}});
async function call(action,payload,token=staff,status=200){
 const headers={origin,'content-type':'application/json'};
 if(token) headers.authorization=(token===staff?'Bearer ':'Guest ')+token;
 const response=await gateway(new Request(origin+'/zipple-business/'+action,{
  method:'POST',headers,body:JSON.stringify({app_id:'ZIPPLE',...(token===staff?{site_id:site}:{}),...payload})
 }));
 const body=await response.json();
 assert.equal(response.status,status,action+' '+(body.error??'unexpected status'));
 return status!==200?body.error:(body.data??body);
}

test('ZIPPLE table via the guest and staff gateways',async t=>{
 const {guest_token:guest,menu}=await call('guest_open',{qr},null);
 assert.equal(menu.table_session_id,session);
 assert.equal(menu.site_id,site);
 assert.equal(menu.menu[0].post,'kitchen');
 const {guest_token:other}=await call('guest_open',{qr},null);
 assert.notEqual(guest,other);
 const tableScope={table_session_id:menu.table_session_id};
 const spec={...tableScope,site_id:menu.site_id,request_id:randomUUID(),lines:[{item_id:menu.menu[0].id,qty:3}]};
 const order=await call('guest_order_create',spec,guest);
 const scope={order_id:order.id};
 const receipt=()=>call('guest_receipt',scope,guest);
 const bill=()=>call('table_bill',tableScope);
 await t.test('Same QR table order, one stock movement and kitchen service',async()=>{
  assert.equal(order.total_xaf,1500);
  assert.equal((await call('guest_order_create',spec,guest)).id,order.id);
  assert.equal(db('select available_qty from zp_menu_items;'),'14');
  assert.equal(db('select post from zp_order_lines;'),'kitchen');
  for(const next of ['preparing','ready','served'])
   assert.equal(await call('line_advance',{...scope,item_id:item,next}),next);
  assert.equal((await bill()).unpaid_xaf,1500);
  assert.equal((await receipt()).available,false);
 });
 const part=(payer,qty)=>({...scope,cash_id:cash,request_id:randomUUID(),payer,amount_xaf:500*qty,
  method:'cash',allocations:[{line_no:1,qty}]});
 const first=part('Groupe A',1),second=part('Groupe B',2);
 const paid=await call('split_collect',first);
 await t.test('First instalment, lost acknowledgement, no early closure or receipt',async()=>{
  assert.equal(paid.balance_xaf,1000);
  assert.deepEqual(await call('split_collect',first),paid);
  assert.equal(await call('split_collect',{...first,payer:'Groupe C'},staff,409),'IDEMPOTENCY_CONFLICT');
  assert.equal(await call('split_collect',part('Groupe C',3),staff,409),'SPLIT_EXCEEDS_BALANCE');
  assert.equal(db('select count(*) from zp_credit_payments;'),'1');
  assert.equal((await bill()).unpaid_xaf,1000);
  assert.equal((await receipt()).available,false);
  assert.equal(await call('table_close',tableScope,staff,409),'TABLE_HAS_OPEN_ORDERS');
 });
 await t.test('Final instalment, one private receipt after closure and expiry denial',async()=>{
  const settled=await call('split_collect',second);
  assert.equal(settled.balance_xaf,0);
  assert.equal(settled.receipt_id,paid.receipt_id);
  assert.notEqual(settled.payment_id,paid.payment_id);
  assert.deepEqual(await call('split_collect',second),settled);
  assert.equal((await bill()).unpaid_xaf,0);
  const proof=await receipt();
  assert.equal(proof.available,true);
  assert.equal(proof.receipt_id,paid.receipt_id);
  assert.equal(proof.total_xaf,1500);
  assert.equal(proof.paid_xaf,1500);
  assert.deepEqual(proof.methods,[{method:'cash',amount_xaf:1500}]);
  assert.deepEqual(proof.lines,[{name:'Brochette',qty:3,price_xaf:500}]);
  assert.equal(await call('guest_receipt',scope,other,403),'DENIED');
  assert.equal(await call('table_close',tableScope),true);
  assert.deepEqual(await receipt(),proof);
  assert.equal(await call('guest_open',{qr},null,429),'GUEST_OPEN_LIMIT_OR_UNAVAILABLE');
  assert.equal(db('select count(*),sum(amount_xaf) from zp_credit_payments;'),'2|1500');
  assert.equal(db('select count(*) from zp_cash_receipts;'),'1');
  db("update zp_guest_sessions set expires_at=now()-interval '1 minute';");
  assert.equal(await call('guest_receipt',scope,guest,403),'DENIED');
 });
});
