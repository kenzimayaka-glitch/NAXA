import {test} from 'node:test';
import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {execFile,execFileSync} from 'node:child_process';
import {promisify} from 'node:util';
import {createHash} from 'node:crypto';
import {stripTypeScriptTypes} from 'node:module';
assert.equal(process.env.RUNNER_ENVIRONMENT,'github-hosted');
assert.equal(process.env.PGHOST,process.env.RUNNER_TEMP+'/pairs');
assert.equal(process.env.PGDATABASE,'postgres');
const read=p=>readFileSync('integration/NAXA/'+p,'utf8');
const args=['-XAtq','-v','ON_ERROR_STOP=1'];
const db=input=>execFileSync('psql',args,{input,encoding:'utf8',stdio:'pipe'}).trim();
assert.equal(db('show listen_addresses;'),'');
const quote=x=>"'"+String(x).replaceAll("'","''")+"'";
function section(s,a,b){
 const start=s.indexOf(a),end=s.indexOf(b,start);
 assert.ok(start>=0&&end>start,a);
 return s.slice(start,end+b.length);
}
// Synthetic schema from the family lab. Only the named POS primitives are
// extracted, never run a migration, launch a Worker or access a remote database.
const stock=read("supabase/migration_215_pos_debit_at_finalization.sql");
const sms=read("scripts/e2e/naxa-express-counter-sms-lab.sql").split('-- Real existing stock')[0];
const qr=read("scripts/e2e/naxa-express-counter-qr-lab.sql").split('\\i ')[0];
assert.doesNotMatch(sms+qr,/\\i /);
db([
 sms,qr,
 'alter table public.ventes add column numero_vente text;update public.ventes set numero_vente=concat(\'QA-\',id);',
 section(stock,'create or replace function public.marketplace_offre_stock_disponible(','grant execute on function public.marketplace_offre_stock_disponible(uuid,uuid) to anon,authenticated;'),
 section(read('supabase/migration_219_pos_preserve_frozen_cost_fix.sql'),'create or replace function private.naxa_pos_debit_stock(','$function$;'),
 section(stock,'create or replace function public.naxa_pos_debit_before_sale_paid()','execute function public.naxa_pos_debit_before_sale_paid();'),
 section(read('supabase/migration_059_pos_ticket.sql'),'create or replace function public.vente_ticket(','$ticket$;'),
 read('supabase/drafts/20261222_naxa_counter_sms_pair_qa.sql'),
 read('supabase/drafts/20261222_naxa_counter_qr_claim_qa.sql')
].join('\n'));
const actor='aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',client='bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb';
const claims=(user,role='authenticated')=>"set request.jwt.claim.sub="+quote(user)+";set request.jwt.claim.role="+quote(role)+";";
const actorSession=claims(actor),clientSession=claims(client),service=claims(client,'service_role');
const parser=await import('data:text/javascript,'+encodeURIComponent(stripTypeScriptTypes(read('src/lib/promoteurPaymentSms.ts'))));
let serviceCalls=0;
function route(mode='ok'){
 const src=read('src/lib/counter-payment-share.ts').replace(/^import .*?;\r?\n/gm,'');
 const deps={...parser,createHash,
  authenticateSupabaseBearer:async()=>({ok:true,user:{id:client},supabase:{rpc:async(name,p)=>{
    assert.equal(name,'naxa_counter_qr_status_qa');
    let data=JSON.parse(db(clientSession+'select public.naxa_counter_qr_status_qa('+quote(p.p_intent)+');'));
    if(mode==='crossed')data.id=client;
    if(mode==='amount')data.amount=5749;
    if(mode==='expired')data.status='expired';
    return {data};
  }}}),
  supabaseAdmin:()=>({rpc:async(name,p)=>{
    serviceCalls++;
    if(mode==='missing')return {data:null};
    if(mode==='unknown')return {data:'approved'};
    if(mode==='manual')return {data:'manual_review'};
    if(name==='naxa_counter_qr_refresh_qa')return {data:db(service+'select public.naxa_counter_qr_refresh_qa('+[quote(p.p_intent),quote(p.p_actor)].join(',')+');')};
    assert.equal(name,'naxa_counter_qr_share_qa');
    assert.equal(p.p_client,client);
    return {data:db(service+'select public.naxa_counter_qr_share_qa('+[quote(p.p_intent),quote(client),quote(JSON.stringify(p.p_debit))].join(',')+');')};
  }})
 };
 return Function(...Object.keys(deps),stripTypeScriptTypes(src).replace(/^export /gm,'')+'\nreturn handleCounterPaymentShare')(...Object.values(deps));
}
const call=(mode,payload)=>route(mode)(new Request('http://127.0.0.1/api/client/paiements/comptoir/share',{method:'POST',body:JSON.stringify(payload)}));
const clock="timestamptz '2026-12-25T12:00:00Z'";
test('strict age limits and timestamp-free Orange debit',()=>{
 const window=(age,merchant,debit,channel='mtn_momo')=>db("select private.naxa_counter_windows_qa("+clock+"-interval '"+age+" seconds',"+clock+"+interval '1 minute',"+quote(channel)+","+(debit==null?"'{}'::jsonb":"jsonb_build_object('occurredAt',"+clock+"-interval '"+debit+" seconds')")+","+clock+"-interval '"+merchant+" seconds',"+clock+");");
 assert.equal(window(599,300,600),'t');
 assert.equal(window(599,300.001,590),'f');
 assert.equal(window(599,270,600.001),'f');
 assert.equal(window(600,270,580),'f');
 assert.equal(window(599,270,null),'f');
 assert.equal(window(599,270,null,'orange_money'),'t');
 assert.equal(window(599,301,null,'orange_money'),'f');
});
for(const [index,channel] of ['mtn_momo','orange_money'].entries()){
 test(channel+' · QR, debit, credit, delayed refresh, two cashiers on same session and ticket',async()=>{
 const sale='11111111-1111-4111-8111-11111111111'+(3+index);
 const token=(index?'f':'e').repeat(64);
 const intent= db(actorSession+"select public.naxa_counter_qr_prepare_qa("+[sale,channel,token].map(quote).join(',')+")->>'id';");
 assert.equal(db(clientSession+"select public.naxa_counter_qr_claim_qa("+quote(token)+",true)->>'id';"),intent);
 assert.equal(db(clientSession+"select public.naxa_counter_qr_start_qa("+quote(intent)+");"),'t');
 const date=new Date(Date.now()+3600000).toISOString().slice(0,19).replace("T"," ");
 const text=index?"Paiement de Pharmacie fictive réussi par 237600000001 confirmé. ID transaction: QROM123456, montant: 5750 FCFA":"Votre paiement de 5750 XAF à Pharmacie fictive (237600000002) a été finalisé à "+date+". Identifiant de transaction financière : QR-MTN-123456";
 const received=index?"Payment de 237600000002 Pharmacie fictive par 237600000001 Client fictif réussi. Informations détaillées: ID transaction: QROM123456, Montant transaction: 5750 FCFA":"Vous avez reçu 5750 XAF de Client fictif (237600000001) sur votre compte Mobile Money à "+date+". Identifiant de transaction financière : QR-MTN-123456";
 const post={intentId:intent,action:'share',channel,smsText:text,consent:true},refresh={intentId:intent,action:'refresh'};
 const start=serviceCalls;
 for(const [mode,status] of [['crossed',403],['expired',409],['amount',422]])assert.equal((await call(mode,post)).status,status);
 assert.equal(serviceCalls,start);
 for(const mode of ['missing','unknown','manual'])for(const request of [post,refresh]){
  const r=await call(mode,request);
  assert.equal(r.status,409);assert.equal(r.headers.get('Cache-Control'),'no-store');
 }
 const debit=await call('ok',post);
 assert.equal(debit.status,202);assert.equal((await debit.json()).status,'waiting_merchant');
 const c=parser.parsePromoteurPaymentSms(received,channel,index?'OrangeMoney':'MobileMoney');
 assert.equal(c.direction,'merchant_credit');assert.equal(c.amount,5750);
 const ref=c.reference.toUpperCase().replace(/[^A-Z0-9]/g,'');
 const creditSql="insert into public.naxa_payment_evidence_intake(device_id,actor_id,workspace_type,workspace_id,canal,source_type,direction,success,amount,transaction_reference,source_payload_sha256,match_status,payer_number_tail,merchant_number_tail,received_at) values('ffffffff-ffff-4fff-8fff-ffffffffffff',"+quote(actor)+",'pharmacie','22222222-2222-4222-8222-222222222222',"+quote(channel)+",'sms_receiver','merchant_credit',true,5750,"+quote(c.reference)+","+quote(createHash('sha256').update(received).digest('hex'))+",'manual_review',"+(c.payerNumber?quote(c.payerNumber.slice(-9)):"null")+","+(c.merchantNumber?quote(c.merchantNumber.slice(-9)):"null")+",clock_timestamp())";
 const credit=db(creditSql+" returning id;");
 const state=async()=>{const r=await call('ok',refresh);return [r.status,(await r.json()).status]};
 assert.deepEqual(await state(),[200,'paired_review_not_paid']);
 const finalize=actorSession+'select public.naxa_counter_qr_finalize_qa('+quote(intent)+');';
 const view="select count(*) from public.vente_paiements where vente_id="+quote(sale)+";";
 const stocks='select quantite from public.stocks;';
 const merchant=' where id='+quote(credit)+';',qrWhere=' where id='+quote(intent)+';';
 // A valid credit when it first arrived can expire while the app is offline.
 db("update public.naxa_counter_sms_intents_qa set created_at=clock_timestamp()-interval '6 minutes'"+qrWhere+
   "update public.naxa_payment_evidence_intake set received_at=clock_timestamp()-interval '301 seconds'"+merchant);
 assert.deepEqual(await state(),[409,undefined]);
 const denied=()=>{assert.throws(()=>db(finalize),/renewed review required|evidence unavailable|cash desk ended/);assert.equal(db(view),'0');assert.equal(db(stocks),String(10-index))};
 denied();
 db("update public.naxa_payment_evidence_intake set received_at=clock_timestamp()-interval '285 seconds'"+merchant);
 assert.deepEqual(await state(),[200,'already_paired_review']);
 const second=db(creditSql+" returning id;");
 denied();db('delete from public.naxa_payment_evidence_intake where id='+quote(second)+';');
 db("update public.profiles set actif=false where id="+quote(client)+";");denied();
 db("update public.profiles set actif=true where id="+quote(client)+";");
 db("update public.naxa_merchant_payment_destinations set is_active=false;");denied();
 db("update public.naxa_merchant_payment_destinations set is_active=true;");
 db("update public.naxa_payment_notification_devices set is_active=false;");denied();
 db("update public.naxa_payment_notification_devices set is_active=true;");
 const payments=await Promise.all([0,1].map(()=>promisify(execFile)('psql',[...args,'-c',finalize]).then(x=>x.stdout.trim())));
 assert.match(payments[0],/^[0-9a-f-]{36}$/);assert.equal(payments[0],payments[1]);assert.equal(db(view),'1');
 assert.equal(db(stocks),String(9-index));assert.equal(db("select quantite from public.stocks_lots order by date_peremption asc limit 1;"),String(4-index));
 db("update public.naxa_counter_sms_intents_qa set expires_at=clock_timestamp()-interval '1 second'"+qrWhere);
 assert.deepEqual(await state(),[200,'settled']);assert.equal(db(finalize),payments[0]);assert.equal(db(stocks),String(9-index));
 const ticket=actorSession+"select numero_vente||'|'||total_net||'|'||paiement_ref||'|'||mode_paiement::text from public.vente_ticket("+quote(sale)+") where statut='payee';";
 for(let i=0;i<2;i++)assert.equal(db(ticket),['QA-'+sale,5750,ref,channel].join('|'));
 console.log(channel,'5750 XAF fixture, one ledger row, one unit FEFO, stable readback, no external flow');
 });
}
