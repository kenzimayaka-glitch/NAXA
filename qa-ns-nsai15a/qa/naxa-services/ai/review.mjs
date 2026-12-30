import { reviewSample } from '../../../supabase/functions/naxa-services-auth/review-sample.mjs'
import { policy, WORKERS_AI_MODEL } from '../../../packages/assistant-gateway/gateway.mjs'
import {randomUUID as id} from 'node:crypto'
import {execFileSync,execFile} from 'node:child_process'
import {promisify} from 'node:util'
import assert from 'node:assert/strict'
if(process.env.PGHOST!==process.env.RUNNER_TEMP||process.env.PGDATABASE!=='services_ai_lab'||process.env.RUNNER_ENVIRONMENT!=='github-hosted')throw Error()
const sql=s=>execFileSync("psql",["-XqAt","-v","ON_ERROR_STOP=1","-c",s],{encoding:"utf8"}).trim()
const org=id(),acct=id(),member=id(),uid=id(),site=id(),a=id(),dev=id(),b=id(),other=id(),ident='NS-'+id().replaceAll('-','').slice(0,12).toUpperCase()
sql(`insert into auth.users values('${uid}');
insert into ns_accounts(id,auth_user_id,login_id,auth_alias,password_change_required) values('${acct}','${uid}','${ident}','test',false);
insert into ns_organizations(id,display_name,business_mode) values('${org}','QA','solo');
insert into ns_members(id,org_id,account_id,display_name,role_code) values('${member}','${org}','${acct}','QA','promoter');
insert into ns_sites(id,org_id,code,name) values('${site}','${org}','S','Nord');
insert into ns_member_scopes(org_id,member_id,scope_type,scope_id,can_operate,can_manage) values('${org}','${member}','organization','${org}',true,true);
insert into ns_devices(id,account_id,installation_id,platform,session_id) values('${dev}','${acct}','A','android','${a}'),('${other}','${acct}','B','android','${b}');
insert into paid values('${org}',true);
insert into ns_review_private.eligibility values('${org}','${member}',true,true,true,now()+interval '1 hour');
insert into ns_review_private.daily_budget values('${org}',(now() at time zone 'UTC')::date,10);`)
const body={app_code:'naxa-services',action:'sample_review',org,consent:true}
let calls=0,lookups=0
const codes=policy[body.app_code].signals
const ai={async run(model,input){
 calls++
 assert.equal(model,WORKERS_AI_MODEL)
 assert.equal(input.store,false)
 assert.equal(input.messages[1].content,JSON.stringify(codes))
 for(const k of [org,uid,member,ident,a,b])assert(!JSON.stringify(input).includes(k))
 return {response:JSON.stringify({order:codes.toReversed()})}
}}
const rpc=async(tenant,token,reserve)=>{
 lookups++
 const q=`set lab.uid='${uid}'; set lab.session='${token}'; set role authenticated; select public.ns_review_gate_v1('${tenant}',${reserve})`
 const {stdout}=await promisify(execFile)('psql',['-XqAt','-v','ON_ERROR_STOP=1','-c',q])
 return JSON.parse(stdout)
}
const run=(arg=body,port=ai,token=a)=>reviewSample(arg,token,rpc,port)
assert.equal((await run(body,null)).body.status,'local_only')
for(const extra of [{consent:false},{app_code:'other'},{text:'example'},{audio:'example'},{prompt:'example'},{tenant:id()}])assert.equal((await run({...body,...extra})).status,403)
assert.equal(lookups,0)
assert.equal((await run({...body,org:id()})).status,403)
for(const [t,col,bad,good] of [['ns_members','role_code',"'cashier'","'promoter'"],['paid','enabled',false,true],['ns_sites','status',"'suspended'","'active'"],['ns_devices','revoked_at','now()','null'],...['synthetic','professional_adult','region_eligible'].map(c=>['ns_review_private.eligibility',c,false,true])]){
 sql('update '+t+' set '+col+'='+bad)
 assert.equal((await run()).status,403,col)
 sql('update '+t+' set '+col+'='+good)
}
assert.equal(calls,0)
console.log('PASS opt-in, disabled, no text/audio, scope, active site, professional adult, region, stage, role, plan and revocation')
assert.deepEqual((await run()).body,{order:codes.toReversed(),status:'pilot_result',requiresHumanDecision:true})
assert.equal(calls,1)
for(const port of [{run:()=>({response:'{}'})},{run:()=>{throw Error()}},{run:()=>({response:JSON.stringify({order:codes,action:'forbidden'})})}])assert.equal((await run(body,port)).body.status,'local_only')
console.log('PASS exact Workers AI synthetic rank, only allowed codes, output rejection and local fallback')
sql('update ns_review_private.daily_budget set remaining=1')
const batch=await Promise.all(Array.from({length:8},(_,i)=>run(body,ai,i%2?a:b)))
assert.equal(batch.filter(x=>x.body.status==='pilot_result').length,1)
assert.equal(batch.filter(x=>x.body.status==='local_only').length,7)
assert.equal(calls,2)
assert.equal(sql('select remaining from ns_review_private.daily_budget'),'0')
assert.equal((await run()).body.status,'local_only')
console.log('PASS durable PostgreSQL quota 8 simultaneous sessions across two devices, one accepted, seven local, no restart reset')
