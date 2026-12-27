// Node 24. Objets, sessions, crédits et périphériques synthétiques en mémoire.
import {test} from 'node:test';
import assert from 'node:assert/strict';
import {randomUUID as uid} from 'node:crypto';
import {readFileSync,existsSync} from 'node:fs';
import {stripTypeScriptTypes} from 'node:module';
import {cleanup} from '../../../../supabase/functions/naxa-services-attendance-cleanup/contract.ts';
import {enrolledCreditDevice,parseSubscriptionCredit,captureResult} from '../../../../supabase/functions/naxa-services-auth/subscription_credit_contract.ts';
import {normalizeAtomicSyncEvent as normalize,normalizeSyncPullRequest as pull} from '../../../../supabase/functions/naxa-services-accounting/sync_contract.ts';

test('S01-07 · reprise après purge partielle et restauration des objets témoins en mémoire',async()=>{
 const env={url:'https://qa.example.invalid',key:'fixture-service-key-not-real',secret:'fixture-worker-secret-not-real-at-least-32',enabled:true};
 const req=()=>new Request('https://worker.invalid',{method:'POST',headers:{'x-ns-cleanup-secret':env.secret}});
 const [protectedFile,a,b]=Array.from({length:3},()=>[uid(),uid(),uid(),uid()].join('/')+'.jpg');
 const backup=new Map([[protectedFile,'active'],[a,'orphan A'],[b,'orphan B']]);
 const files=new Map(backup),deletes=[];
 const transport=async(url,init)=>{
   assert.equal(init.redirect,'error');
   if(url.endsWith('/ns_attendance_orphan_candidates'))return Response.json([a,b,b].filter(id=>files.has(id)).map(object_name=>({object_name})));
   if(url.endsWith('/ns_purge_expired_attendance_staging'))return Response.json(0);
   assert.equal(url,env.url+'/storage/v1/object/ns-attendance-selfies');
   assert.equal(init.method,'DELETE');
   const {prefixes}=JSON.parse(init.body);deletes.push(prefixes);
   const [name]=prefixes;files.delete(name);
   return Response.json([{name}]);
 };
 const run=(observeOnly=false)=>cleanup(req(),{...env,observeOnly},transport);
 assert.equal((await (await run(true)).json()).candidate_count,2);
 assert.deepEqual(files,backup);
 const partial=await run();assert.equal(partial.status,502);assert.equal((await partial.json()).removed_files,1);
 assert.equal((await run()).status,200);assert.equal((await (await run()).json()).removed_files,0);
 assert.deepEqual(deletes,[[a,b],[b]]);assert.deepEqual([...files],[[protectedFile,'active']]);
 for(const [name,body] of backup)if(!files.has(name))files.set(name,body);
 assert.deepEqual(files,backup);assert.equal((await (await run(true)).json()).candidate_count,2);
 assert.equal(deletes.length,2);
});

for(const [channel,sms] of [
 ['mtn_momo','Vous avez recu 1 000 FCFA de TEST (600000002) sur votre compte Mobile Money a 2026-12-01 10:00:00. Financial transaction id: TEST1234'],
 ['orange_money','payment de 600000001 CLIENT par 600000002 AUTRE reussi. informations detaillees: ID transaction: TEST1234, montant transaction: 1 000 fcfa']
])test('S02 · '+channel+' simulé, rotation de session, retrait et rapprochement incomplet',()=>{
 const row={id:uid(),auth_user_id:uid(),session_id:uid(),active:true,sms_capture_allowed:true,channel,destination_reference:'600000001'};
 const auth=(rows,session=row.session_id)=>enrolledCreditDevice(rows,row.id,row.auth_user_id,session);
 assert.equal(auth([row,row]),null);
 for(const mod of [{active:false},{sms_capture_allowed:false},{auth_user_id:uid()},{id:uid()},{session_id:uid()}])assert.equal(auth([{...row,...mod}]),null);
 const next={...row,session_id:uid()};
 assert.equal(auth([next]),null);const d=auth([next],next.session_id);assert.equal(d.channel,channel);
 const parsed=parseSubscriptionCredit(sms,d.channel,d.destination,'2026-12-01T09:00:01Z');
 assert.equal(parsed.ref,'TEST1234');assert.equal(parsed.amount,1000);assert.equal(parsed.destination,row.destination_reference);
 assert.equal(captureResult({status:'matched',intent_id:null}),null);
 assert.equal(captureResult({status:'review',intent_id:null}).status,'review');
});

test('S03 · enveloppes de reprise sur deux postes, huit actions et curseurs indépendants',()=>{
 const org_id=uid(),site_id=uid();
 for(const device_id of [uid(),uid()]){
  let device_sequence=0;
  for(const [action_code,aggregate_type,id] of [
    ['sale.created','sale','sale_id'],['sale.mobile_money_cancelled','sale','sale_id'],
    ['cash_session.closed','cash_session','cash_session_id'],['appointment.rescheduled','appointment','appointment_id'],
    ['inventory_movement.created','inventory_movement','movement_id'],['invoice.created','invoice','record_id'],
    ['staff_commission.created','staff_commission','record_id'],['credit_note.created','credit_note','record_id']
  ]){
    const aggregate_id=uid(),payload={org_id,site_id,[id]:aggregate_id};
    const ev={org_id,site_id,device_id,event_id:uid(),device_sequence:++device_sequence,aggregate_type,aggregate_id,action_code,payload};
    const valid=normalize(ev);
    assert.deepEqual(normalize(JSON.parse(JSON.stringify(valid))),valid);
    assert.equal(valid.device_id,device_id);
    for(const [key,re] of [['org_id',/ORGANIZATION_MISMATCH/],['site_id',/SITE_SCOPE_MISMATCH/],[id,/AGGREGATE_ID_MISMATCH/]]){
     assert.throws(()=>normalize({...ev,payload:{...payload,[key]:uid()}}),re);
    }
    const req={org_id,device_id,after_cursor:device_sequence,limit:200};
    assert.deepEqual(pull(req),req);
    assert.throws(()=>pull({...req,limit:201}),/PULL_LIMIT/);
    assert.throws(()=>pull({...req,after_cursor:-1}),/PULL_CURSOR/);
  }
 }
});

const web=ext=>new URL('../../../../apps/web/naxa-services/src/erp/daily-briefing.'+ext,import.meta.url);
const source=readFileSync(existsSync(web('tsx'))?web('tsx'):web('txt'),'utf8');
function slice(a,b){
 const i=source.indexOf(a),j=source.indexOf(b,i+1);assert.ok(i>=0&&j>i);
 return stripTypeScriptTypes(source.slice(i,j).replaceAll('export function','function'));
}
const speech=[slice('const copy:','export function briefingDateBounds('),slice(' function stop(){if(audio.current)',' async function load('),slice(' function speak(r:Report)',' if(!siteId)return null;')].join('\n');
for(const lang of ['fr','en','ff-CM','es','it','zh-CN'])test('S04 · '+lang+' confidentialité, voix distante refusée, arrêt et retour tardif',()=>{
 let error,playing,hide,unmount,aborted=0,cancel=0,cleared=false;
 const utterances=[],voices=[{lang,localService:false},{lang:'zz',localService:true}];
 const api={window:{speechSynthesis:{getVoices:()=>voices,speak:u=>utterances.push(u),cancel:()=>cancel++}},
  SpeechSynthesisUtterance:class{constructor(text){this.text=text;}},
  document:{visibilityState:'visible',addEventListener:(type,f)=>{assert.equal(type,'visibilitychange');hide=f;},removeEventListener:(type,f)=>assert.equal(hide,f)},
  mounted:{current:false},audio:{current:null},controller:{current:{abort:()=>aborted++}},lang,detailed:true,speed:1,
  setPlaying:v=>playing=v,setPaused:()=>{},setError:v=>error=v,setReport:v=>cleared=v===null,setLoading:()=>{},useEffect:f=>unmount=f()};
 const {speak,validateBriefing}=new Function(...Object.keys(api),speech+'\nreturn {speak,validateBriefing}')( ...Object.values(api));
 const day='2026-12-25',r={day,generated_at:'2026-12-25T15:00:00Z',coverage:'partial_confirmed_server_facts',scope:'personal',appointments:{scheduled_count:4,completed_count:2},finance:null,personal_clock_events:{event_count:3},details:{tomorrow_shifts:12}};
 for(const extra of [{finance:{revenue_xaf:456,confirmed_sales_count:1,uncosted_sales_count:0}},{details:{receipts_xaf:456}},{details:{network_revenue_xaf:456}}])
   assert.throws(()=>validateBriefing({...r,...extra},day),/INVALID_BRIEFING/);
 const data=validateBriefing(r,day);speak(data);assert.equal(error,true);assert.equal(utterances.length,0);
 voices.push({lang,localService:true});speak(data);
 assert.equal(error,false);assert.equal(playing,true);assert.equal(utterances[0].voice,voices[2]);
 assert.match(utterances[0].text,/12\./);assert.doesNotMatch(utterances[0].text,/undefined/);
 const stale=utterances[0].onerror;api.document.visibilityState='hidden';hide();
 assert.equal(cancel,1);assert.equal(aborted,1);assert.equal(cleared,true);assert.equal(playing,false);
 speak(data);assert.equal(utterances.length,1);
 api.document.visibilityState='visible';speak(data);stale();assert.equal(error,false);assert.equal(playing,true);
 unmount();assert.equal(cancel,2);speak(data);assert.equal(utterances.length,2);
});
