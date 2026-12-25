import test from 'node:test';
import assert from 'node:assert/strict';
import {execFileSync,execFile} from 'node:child_process';
import {promisify} from 'node:util';
import {createHash,randomUUID} from 'node:crypto';
import {readFileSync} from 'node:fs';
import {stripTypeScriptTypes} from 'node:module';

assert.equal(process.env.RUNNER_ENVIRONMENT,'github-hosted');
assert.equal(process.env.PGHOST,process.env.RUNNER_TEMP+'/pairs');
const read=p=>readFileSync('integration/'+p,'utf8');
const args=['-XAtq','-v','ON_ERROR_STOP=1'];
const db=input=>execFileSync('psql',args,{input,encoding:'utf8'}).trim();
const sql=v=>v==null?'null':"'"+String(v).replaceAll("'","''")+"'";
const payment=await import('data:text/javascript,'+encodeURIComponent(stripTypeScriptTypes(read("NAXA/src/lib/promoteurPaymentSms.ts"))));
function route(path,method,adapter){
 const s=read('NAXA/src/app/api/'+path+'/route.ts').replace(/^import .*?;\r?\n/gm,'');
 const deps={...payment,NextResponse:Response,createHash,...adapter};
 return Function(...Object.keys(deps),stripTypeScriptTypes(s).replace(/^export /gm,'')+'\nreturn '+method)(...Object.values(deps));
}
// Use the project matcher and arrival trigger as named function text only.
// No migration script is executed. Stand-in tables define the local laboratory.
function definition(name,file){
 const s=read('historique-valide/NAXA/'+file+'.sql');
 const start=s.indexOf('create or replace function '+name+'(');
 const end=s.indexOf('$function$;',start);
 assert.ok(start>=0&&end>start);
 const body=s.slice(start,end+11);
 assert.equal(body.split('$function$').length,3);
 return body;
}
const match=definition('public.naxa_match_delivery_payment_sms','20261114001318_20261113191614_delivery_dual_sms_financial_confirmation');
const arrival=definition('private.naxa_match_delivery_sms_on_arrival','20261114001249_20261113190601_delivery_sms_trigger_submits_intent_before_match');
db(`
 create schema auth;create schema private;
 create function auth.role() returns text language sql as $$select 'service_role'::text$$;
 create sequence naxa_delivery_payment_receipt_seq;
 create table naxa_delivery_payment_records(id uuid primary key default gen_random_uuid(),reservation_id uuid unique,client_id uuid,pharmacie_id uuid,status text,mode text,reference text,
  payer_number text,payment_intent_id uuid,sms_match_status text,updated_at timestamptz,proof_source text,sms_payload_sha256 text,
  expected_amount int,declared_amount int,payment_occurred_at timestamptz,declared_at timestamptz default now(),merchant_sms_evidence_id uuid,sms_matched_at timestamptz);
 create table naxa_payment_evidence_intake(id uuid primary key default gen_random_uuid(),workspace_type text,workspace_id uuid,canal text,source_type text,
  direction text,success boolean,match_status text,transaction_reference text,amount int,source_payload_sha256 text unique,
  payer_number_tail text,merchant_number_tail text,provider_occurred_at timestamptz,received_at timestamptz);
 create table naxa_delivery_payment_intents(id uuid primary key,reservation_id uuid,pharmacie_id uuid,canal text,expected_amount int,
  status text,destination_snapshot jsonb,matched_at timestamptz,updated_at timestamptz,submitted_at timestamptz);
 create table naxa_delivery_payment_confirmations(id uuid primary key default gen_random_uuid(),receipt_number text unique,payment_record_id uuid unique,
  reservation_id uuid unique,payment_intent_id uuid unique,merchant_evidence_id uuid unique,pharmacie_id uuid,client_id uuid,canal text,transaction_reference text,
  reference_normalisee text,amount_fcfa int,destination_snapshot jsonb,payer_sms_sha256 text,merchant_sms_sha256 text,payer_number_tail text,merchant_number_tail text,
  payer_occurred_at timestamptz,payer_declared_at timestamptz,merchant_occurred_at timestamptz,merchant_received_at timestamptz,
  confirmed_at timestamptz default now(),unique(canal,reference_normalisee));
 ${match}
 ${arrival}
 create trigger on_declaration after insert on naxa_delivery_payment_records for each row execute function private.naxa_match_delivery_sms_on_arrival();
 create trigger on_credit after insert on naxa_payment_evidence_intake for each row execute function private.naxa_match_delivery_sms_on_arrival();
`);
function scenario(){
 const reservationId=randomUUID(),client=randomUUID(),org=randomUUID(),intent=randomUUID(),ref='QA-'+randomUUID().slice(0,8);
 const now=new Date(),stamp=d=>new Date(+d+3600000).toISOString().slice(0,19).replace('T',' ');
 const text='Your payment of 5,000.00 XAF to Test (237650123456) was successful at '+stamp(now)+'. Financial Transaction ID: '+ref;
 const credit=(amount='5 000,00',time=now)=>'Vous avez reçu '+amount+' XAF de Test (237699000001) sur votre compte Mobile Money à '+stamp(time)+'. Identifiant de transaction financière: '+ref;
 const row={id:reservationId,mode:'commande',client_id:client,pharmacie_id:org,total:4500,frais_livraison:500,paiement_mode:'mtn_marchand',paiement_statut:'en_attente',commande_statut:'acceptee',livraison_confirmee_stock_at:now.toISOString()};
 const site=sql(org),order=sql(reservationId),user=sql(client);
 db("insert into naxa_delivery_payment_intents(id,reservation_id,pharmacie_id,canal,expected_amount,status,destination_snapshot) values("+[sql(intent),order,site,"'mtn_momo'",5000,"'active'","jsonb_build_object('merchant_phone','237650123456','merchant_code','123456')"].join(',')+");");
 const adapter={
  rpc:async(name,p)=>{
   if(name==='naxa_business_function')return {data:'client'};
   assert.equal(name,'naxa_client_declarer_paiement_livraison_v2');
   assert.equal(p.p_client,client);assert.equal(p.p_reservation,reservationId);
   db("insert into naxa_delivery_payment_records(reservation_id,client_id,pharmacie_id,status,mode,reference,payer_number,payment_intent_id,proof_source,sms_payload_sha256,expected_amount,declared_amount,payment_occurred_at) values("+
    [order,user,site,"'declared'","'mtn_marchand'",sql(p.p_reference),sql(p.p_payer_number),sql(intent),sql(p.p_proof_source),sql(p.p_sms_payload_sha256),5000,p.p_declared_amount,sql(p.p_payment_occurred_at)].join(',')+");");
   return {data:true};
  },
  from(name){
   const fields={};
   return {select(){return this},eq(k,v){fields[k]=v;return this},async maybeSingle(){
    if(name==='profiles')return {data:{id:client,role:'client',actif:true,age_verified:true}};
    if(name==='reservations')return {data:fields.id===reservationId&&fields.client_id===client?row:null};
    assert.ok(['naxa_delivery_payment_confirmations','naxa_delivery_payment_records'].includes(name));
    assert.deepEqual(fields,{reservation_id:reservationId,client_id:client});
    return {data:JSON.parse(db('select to_jsonb(r) from '+name+' r where reservation_id='+order+' and client_id='+user+';')||'null')};
   }};
  }
 };
 const auth={supabaseAdmin:()=>adapter,authenticateSupabaseBearer:async()=>({ok:true,user:{id:client},supabase:adapter})};
 const post=route('client/paiements/livraison/share','POST',auth);
 const get=route('client/paiements/livraison/confirmation/[reservationId]','GET',auth);
 const send=(patch={})=>post({json:async()=>({reservationId,canal:'mtn_momo',smsText:text,...patch})});
 const readStatus=async()=>{
  const r=await get({headers:new Headers({authorization:'Bearer fixture'})},{params:Promise.resolve({reservationId})});
  assert.equal(r.status,200);return r.json();
 };
 const receive=(raw=credit())=>{
  const p=payment.parsePromoteurPaymentSms(raw,'mtn_momo','MobileMoney');
  assert.equal(p.direction,'merchant_credit');assert.equal(p.quality,'complete');
  db("insert into naxa_payment_evidence_intake(workspace_type,workspace_id,canal,source_type,direction,success,match_status,transaction_reference,amount,source_payload_sha256,payer_number_tail,provider_occurred_at,received_at) values("+
    ["'pharmacie'",site,"'mtn_momo'","'sms_receiver'",sql(p.direction),"true","'manual_review'",sql(p.reference),p.amount,sql(createHash('sha256').update(raw).digest('hex')),sql(p.payerNumber.slice(-9)),sql(p.occurredAt),'now()'].join(',')+") on conflict do nothing;");
 };
 const replay=async()=>JSON.parse((await promisify(execFile)('psql',[...args,'-c','select naxa_match_delivery_payment_sms('+site+','+sql(ref)+');'])).stdout);
 const count=()=>Number(db('select count(*) from naxa_delivery_payment_confirmations where reservation_id='+order+';'));
 return {readStatus,send,receive,replay,count,credit,now,text};
}
for(const first of ['credit','debit'])test('real matcher, '+first+' arrives first, one receipt across four concurrent rechecks',async()=>{
 const s=scenario();
 if(first==='credit'){s.receive();s.receive();assert.equal((await s.readStatus()).status,'not_submitted')}
 else{assert.equal((await s.send()).status,202);assert.equal((await s.readStatus()).status,'awaiting_merchant_sms')}
 assert.equal(s.count(),0);
 if(first==='credit')assert.equal((await s.send()).status,202);else s.receive();
 const before=await s.readStatus();assert.equal(before.status,'financially_confirmed_waiting_pos');
 assert.equal(before.confirmation.amount,5000);assert.match(before.confirmation.receiptNumber,/^NAXA-LIV-/);
 const reads=await Promise.all(Array.from({length:4},s.replay));
 assert.ok(reads.every(r=>r.receipt_number===before.confirmation.receiptNumber));
 s.receive();assert.equal(s.count(),1);assert.deepEqual(await s.readStatus(),before);
});
for(const reason of ['amount','late','corrected','ambiguous','truncated'])test('no receipt for '+reason,async()=>{
 const s=scenario();
 if(reason==='truncated'){
  assert.equal((await s.send({smsText:s.text+' '.repeat(8000)+'ID transaction: ABC123'})).status,400);
  s.receive();assert.equal((await s.readStatus()).status,'not_submitted');
 }else{
  if(reason==='ambiguous'){s.receive();s.receive(s.credit('4999'))}
  const patch=reason==='corrected'?{fieldSources:{amount:'manual_entry'},amount:5000}:{};
  assert.equal((await s.send(patch)).status,202);
  if(reason!=='ambiguous')s.receive(s.credit(reason==='amount'?'4999':'5000',reason==='late'?new Date(+s.now-90000000):s.now));
  assert.equal((await s.readStatus()).status,'manual_review');
 }
 assert.equal(s.count(),0);
});
test('partner checkout requires a finite expiry and rejects truncation before any write',async()=>{
 const user={id:randomUUID()},reservationId=randomUUID();
 const auth={auth:{getUser:async()=>({data:{user}})},from(){return {select(){return this},eq(){return this},async maybeSingle(){return {data:{status:'ready',payment_mode:'mtn_momo',expires_at:'invalid'}}}}}};
 const post=route('client/paiements/univers/share','POST',{supabaseAdmin:()=>auth,deviceTokenFromRequest:()=> 'fixture'});
 const send=smsText=>post({json:async()=>({reservationId,canal:'mtn_momo',smsText})});
 assert.equal((await send('x'.repeat(8001))).status,400);
 assert.equal((await send('')).status,409);
});
