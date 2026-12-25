import assert from 'node:assert/strict'
import {readFileSync} from 'node:fs'
import {execFileSync,execFile} from 'node:child_process'
import {promisify} from 'node:util'
import net from 'node:net'
import {once} from 'node:events'

// Reuse the verified Web fixture for the two apps and N6 SQL. No network endpoint.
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

const invoke=promisify(execFile)
const errors=[]
let phase='provider',approvals=0,quotes=0,reads=0,quoteId
const server=net.createServer(c=>{
 let buffer=''
 c.setTimeout(15000,()=>c.destroy())
 c.setEncoding('utf8')
 c.on('error',err=>errors.push(err))
 c.on('data',chunk=>{
  buffer+=chunk
  if(buffer.length>65536){c.destroy();return}
  if(!buffer.includes('\n'))return
  try{
   const {op,p}=JSON.parse(buffer)
   const provider=phase!=='owner'
   assert.ok((provider?['missions','quote']:['n6_maintenance_quote_list','n6_maintenance_quote_decide']).includes(op))
   if(!provider)assert.equal(p.request_id,ids.request)
   if(phase==='return'&&++reads===2)db('update ns_devices set revoked_at=now() where account_id='+sql(ids.account)+';')
   const data=rpc(provider,op,p)
   if(phase==='return'&&reads===2)assert.equal(data,null)
   else assert.ok(data)
   if(op==='quote'){
    ++quotes
    assert.equal(p.mission_id,ids.mission)
    assert.equal(data.id,p.event_id)
    quoteId=data.id
    assert.equal(data.transmission,'queued')
    assert.equal(db('select count(*) from ly_bridge_ns_quote;'),'1')
    assert.deepEqual(rpc(true,op,p),data)
    relay(true)
    assert.equal(db('select amount from ly_n5_quote;'),'10000')
    data.id=ids.request
   }else if(op==='n6_maintenance_quote_decide'){
    ++approvals
    assert.equal(p.quote_id,quoteId)
    assert.equal(data.id,quoteId)
    assert.equal(data.transmission,'queued')
    assert.deepEqual(rpc(false,op,p),data)
    assert.equal(db("select count(*) from ly_n6_external_outbox where kind='quote_decision';"),'1')
    relay(false)
    assert.equal(db("select count(*) from ly_n5_quote where state='approved';"),'1')
    assert.equal(db("select count(*) from ly_bridge_ns_quote_decision;"),'1')
    data.id=ids.request
   }
   c.end(JSON.stringify(data)+'\n')
  }catch(e){
   errors.push(e);console.error(e.message);c.end('null\n')
  }
 })
})
async function instrument(pkg,target,n=1){
 const {stdout}=await invoke('adb',['shell','am','instrument','-w','-e','request',ids.request,'-e','class',pkg+'.'+target,pkg+'.test/androidx.test.runner.AndroidJUnitRunner'],{timeout:145000})
 console.log(stdout.slice(-2600))
 assert.ok(stdout.includes('OK ('+n+' test'+(n===1?'':'s')+')'))
 assert.deepEqual(errors,[])
}
server.listen(28765,'127.0.0.1')
await once(server,'listening')
try{
 execFileSync('adb',['reverse','tcp:28765','tcp:28765'])
 const s='cm.naxa.naxaservices',l='cm.naxa.loyable'
 await instrument(s,'DuoProvider#submit')
 assert.equal(quotes,1)
 console.log('PASS SERVICES_QUOTE 2 x 5000. Over-limit disabled, duplicate delivery, cross-ack rejected.')
 phase='owner'
 await instrument(l,'DuoOwner#approve')
 assert.equal(approvals,1)
 console.log('PASS LOYABLE_APPROVAL quote and state read back once after a foreign receipt.')
 phase='return'
 await instrument(s,'DuoProvider#readAndRevoke')
 assert.equal(reads,2)
 assert.equal(db('select count(*) from ly_bridge_ns_quote;'),'1')
 assert.equal(db('select count(*) from ly_bridge_ns_quote_decision;'),'1')
 console.log('PASS SERVICES_REOPEN approval received, revoked session hidden.')
 await instrument(l,'MaintenanceDecisionTest',2)
 await instrument(s,'MissionIsolationTest',2)
 console.log('PASS DUO_ANDROID_N6 3 interactions + 4 dependent regressions')
}finally{server.close();execFileSync('adb',['reverse','--remove','tcp:28765'])}
