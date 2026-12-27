// Node 24, PostgreSQL 17 jetable initialisé par la barrière technique, v1 à v8.
// Rejouer uniquement dans le service CI local. Aucune requête HTTP, aucun téléphone.
import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {spawn} from 'node:child_process';
import {createInterface} from 'node:readline';
import {createHash} from 'node:crypto';
import {stripTypeScriptTypes} from 'node:module';
import * as policy from '../../../../supabase/functions/naxa-services-auth/subscription_credit_contract.ts';

const {PGHOST,PGPORT,PGDATABASE,PGUSER,GITHUB_ACTIONS}=process.env;
assert.deepEqual([PGHOST,PGPORT,PGDATABASE,PGUSER,GITHUB_ACTIONS],['localhost','5432','naxa_services_ci','postgres','true']);
const read=p=>readFileSync('supabase/'+p,'utf8');
const fixture=read('tests/drafts/naxa_services_subscription_payment.sql');
const source=read('functions/naxa-services-auth/index.ts').match(/async function subscriptionAdminCapture\([\s\S]*?\n}/)?.[0];
assert.ok(source);
const pg=spawn('psql',['-XqAt','-v','ON_ERROR_STOP=1','-h','127.0.0.1','-p','5432','-U','postgres','-d','naxa_services_ci'],
  {env:{PATH:process.env.PATH,PGPASSWORD:'postgres',PGCLIENTENCODING:'UTF8'},stdio:['pipe','pipe','inherit']});
const lines=createInterface({input:pg.stdout})[Symbol.asyncIterator]();
async function sql(query){
  pg.stdin.write(query+'\n\\echo __NS_END__\n');
  const result=[];
  while(true){
    const {value,done}=await lines.next();
    assert.ok(!done,'Connexion PostgreSQL interrompue');
    if(value==='__NS_END__') return result;
    result.push(value);
  }
}
const literal=x=>"'"+String(x).replaceAll("'","''")+"'";
const scalar=async q=>{const lines=await sql(q);assert.equal(lines.length,1);return lines[0]};
const json=async q=>JSON.parse(await scalar(q));
const admin='10000000-0000-4000-8000-000000000072';
const org='20000000-0000-4000-8000-000000000071';
const session='admin-ci';
const token='session-synthetique';
let calls=0;
const io={
  ...policy,
  authCall:async (route,opts,t)=>({ok:route==='user'&&opts.method==='GET'&&t===token,data:{id:admin}}),
  verifiedTokenSessionId:t=>t===token?session:null,
  serviceHeaders:()=>({}),
  sha256:async x=>createHash('sha256').update(x).digest('hex'),
  async rest(path,options) {
    if(path.startsWith('ns_subscription_admin_devices?')){
      const q=new URLSearchParams(path.split('?')[1]);
      assert.equal(q.get('auth_user_id'),'eq.'+admin);
      assert.equal(q.get('session_id'),'eq.'+session);
      for(const k of ['active','sms_capture_allowed'])assert.equal(q.get(k),'eq.true');
      const id=q.get('id').slice(3);
      return json('select coalesce(json_agg(d),\'[]\'::json) from public.ns_subscription_admin_devices d where active and sms_capture_allowed and id='+literal(id)+' and auth_user_id='+literal(admin)+' and session_id='+literal(session)+';');
    }
    assert.equal(path,'rpc/ns_subscription_ingest_credit');
    assert.equal(options.method,'POST');
    const args=JSON.parse(options.body);
    assert.ok(!('sms' in args));
    const keys=['device','admin','session','channel','ref','destination','amount','payer','occurred','captured','sha','sender'].map(x=>'p_'+x);
    assert.deepEqual(Object.keys(args).sort(),[...keys].sort());
    calls++;
    return json('set local role service_role; select public.ns_subscription_ingest_credit('+keys.map(k=>k+'=>'+literal(args[k])).join(',')+'); reset role;');
  }
};
const handle=Function(...Object.keys(io),stripTypeScriptTypes(source)+'\nreturn subscriptionAdminCapture;')(...Object.values(io));
try {
  assert.equal(await scalar('select count(*) from public.ns_subscription_destinations;'),'0');
  const prefix=fixture.slice(0,fixture.indexOf('set local role authenticated;'));
  const orange=fixture.split('-- Orange: actual debit parser + independent beneficiary credit + receipt.')[1].split('set local role authenticated;')[0];
  assert.match(prefix,/\nbegin;/);
  assert.match(orange,/insert into public.ns_subscription_admin_devices/);
  await sql(prefix+orange);
  const payer=expr=>json('set local role authenticated; select public.'+expr+'; reset role;');
  for(const mtn of [true,false]){
    const channel=mtn?'mtn_momo':'orange_money';
    const device='80000000-0000-4000-8000-0000000000'+(mtn?'72':'73');
    const intent=await payer("ns_subscription_create('"+org+"','ACCESS',1,'"+channel+"')");
    assert.equal(intent.status,'pending');
    const amount=intent.amount_xaf;
    assert.ok(Number(amount)>0);
    const at=new Date();
    const local=new Date(+at+3600000).toISOString().slice(0,19).replace('T',' ');
    const credit=mtn?'Vous avez reçu '+amount+' FCFA de TEST (237690000071) sur votre compte Mobile Money à '+local+'. Financial transaction id: RENEWALTX71':
      'payment de 237690000073 TEST par 690000071 CLIENT reussi. informations detaillees: ID transaction: OR.FIXTURE71, montant transaction: '+amount+' fcfa';
    const debit=mtn?'Your payment of '+amount+' XAF to CI ONLY (237690000072) was completed at '+local+'. Financial transaction id: RENEWALTX71':
      'Paiement de CI ORANGE reussi par 237690000071 Fixture. ID transaction: OR.FIXTURE71, montant: '+amount+' FCFA';
    const declare=()=>payer('ns_subscription_declare_sms('+literal(intent.id)+','+literal(debit)+",'690000071',"+(mtn?'null':'now()')+')');
    const body={capture_source:'sms_receiver',device_id:device,sender_origin_id:mtn?'MobileMoney':'OrangeMoney',captured_at:at.toISOString(),sms:credit};
    const before=calls;
    for(const [patch,t,status] of [[{},'invalid',403],[{capture_source:'manual'},token,403],[{sender_origin_id:mtn?'OrangeMoney':'MobileMoney'},token,422],[{captured_at:'2000-01-01T00:00:00Z'},token,422],[{sms:credit+' '+credit},token,422]]){
      assert.equal((await handle({...body,...patch},t)).status,status);
    }
    await sql('update public.ns_subscription_admin_devices set sms_capture_allowed=false where id='+literal(device)+';');
    assert.equal((await handle(body,token)).status,403);
    await sql('update public.ns_subscription_admin_devices set sms_capture_allowed=true where id='+literal(device)+';');
    assert.equal(calls,before);
    if(!mtn)assert.equal((await declare()).status,'submitted');
    const first=await handle(body,token);
    assert.equal(first.status,200);
    assert.equal(first.body.capture_result.status,mtn?'pending':'matched');
    if(mtn)assert.equal((await declare()).status,'confirmed');
    const replay=await handle(body,token);
    assert.equal(replay.body.capture_result.intent_id,intent.id);
    assert.equal(replay.body.capture_result.status,'matched');
    assert.equal(await scalar("select count(*) from public.ns_subscription_intents where status='confirmed' and receipt_number is not null and id="+literal(intent.id)+';'),'1');
    assert.equal(await scalar('select count(*) from public.ns_subscription_credit_proofs where channel='+literal(channel)+';'),'1');
    console.log('PASS',channel,'6 refus avant ingestion, crédit et débit appariés, rejeu sans doublon');
  }
  const state=await payer("ns_subscription_access_state('"+org+"')");
  assert.equal(state.paid_access,true);
  assert.equal(await scalar('select count(*) from public.ns_payments;'),'0');
  await sql('rollback;');
  assert.equal(await scalar('select count(*) from public.ns_subscription_destinations;'),'0');
  console.log('PASS accès après rapprochement, caisse indépendante, rollback');
} finally { pg.stdin.end(); }
