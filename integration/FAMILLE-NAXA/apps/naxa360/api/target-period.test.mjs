import assert from 'node:assert/strict';
import {createCalculationHandler} from './service.mjs';
import {targetPeriodFacts} from './target-period.mjs';

const at=day=>'2026-12-'+day+'T00:00:00.000Z';
const period={start:'2026-12-21',end:'2026-12-25',status:'published',version:1,id:'week',
  days:[21,22,23,24].map(d=>({date:at(d).slice(0,10),working:d!==23}))};
const scope={unitId:'north'};
const policies=tenantId=>[1,2].map(version=>({tenantId,type:'target',policyId:'quota',scope,version,
  status:'published',priority:0,validFrom:at(version===1?21:23),validTo:at(version===1?23:25),
  payload:{target:version===1?100:200,direction:'higher'}}));
let time=0,expires=2,other=false,missing=false,fail=false,reads=0;
const facts=targetPeriodFacts(async(q,p)=>{
  ++reads;
  assert.equal(p.version,q.asOf<at(23)?1:2);
  if(fail)throw Error('SERVICE_DOWN');
  const localDay=q.asOf.slice(0,10);
  const fact={tenantId:other?'foreign':q.tenantId,subjectId:q.subjectId,status:'VERIFIED',coverageId:'ledger-'+p.version,
    calendarId:period.id,calendarVersion:1,periodStart:period.start,throughExclusive:localDay,
    asOf:q.asOf,actual:q.tenantId==='farm'?70:94};
  time++;
  return {fact:missing?null:fact,calendar:{...period,tenantId:q.tenantId},localDay};
});
const handle=createCalculationHandler({
  clock:()=>new Date(at(26)),
  authenticate:t=>time>=expires?null:{subject:t+'-user',tenantId:t},
  repository:{
    membership:(actorId,tenantId)=>({actorId,tenantId,active:true,
      grants:[{subjectId:'north',scope,types:['target'],capabilities:['preview']}]}),
    policies:q=>policies(q.tenantId),facts,
    recordOnce(){throw Error('PREVIEW_ONLY')}
  }
});
async function preview(tenant,day,as=tenant) {
  time=0;
  const r=await handle(new Request('http://127.0.0.1/v1/tenants/'+tenant+'/calculations/preview',{
    method:'POST',headers:{authorization:'Bearer '+as,'content-type':'application/json'},
    body:JSON.stringify({type:'target',scope,subjectId:'north',asOf:at(day)})}));
  return [r.status,await r.json()];
}
for(const [tenant,day,bps,version] of [['farm',22,'7000',1],['farm',23,'3500',2],['coop',24,'4700',2]]){
  const [status,value]=await preview(tenant,day);
  assert.equal(status,200);assert.equal(value.policyVersion,version);
  assert.equal(value.calculation.achievementBps,bps);
}
assert.equal((await preview('farm',25))[1].status,'CONFIGURATION_REQUIRED');
assert.equal((await preview('farm',23,'coop'))[0],403);
assert.equal(reads,3);
missing=true;assert.equal((await preview('farm',23))[1].status,'DATA_UNAVAILABLE');missing=false;
other=true;assert.equal((await preview('farm',23))[0],503);other=false;
fail=true;assert.equal((await preview('farm',23))[0],503);fail=false;
assert.equal((await preview('farm',23))[1].calculation.achievementBps,'3500');
expires=1;
assert.deepEqual(await preview('farm',23),[403,{status:'FORBIDDEN'}]);
expires=0;
assert.equal((await preview('farm',23))[0],401);
console.log('NAXA360_PERIOD_PASS · 2 tenants, target 100 then 200, end exclusive, incomplete facts, retry, grant expires mid-read');

for(const stage of ['lookup','facts','refresh']){
 let revoked=false,writes=0,existing=false;
 const handler=createCalculationHandler({
  clock:()=>new Date(at(26)),
  authenticate:()=>revoked&&stage==='refresh'?null:{subject:'user',tenantId:'farm'},
  repository:{
   membership:(actorId,tenantId)=>({actorId,tenantId,active:true,grants:[{
    scope,subjectId:'north',types:['target'],capabilities:revoked?['preview']:['record','preview']}]}),
   lookupRecord:()=>{if(stage==='lookup')revoked=true;return existing?{status:'REPLAYED',snapshotId:'snap'}:null},
   policies:()=>policies('farm'),
   facts:async(q,p)=>{const value=await facts(q,p);revoked=true;return value},
   recordOnce:()=>{writes++;return {status:'CREATED',snapshotId:'snap'}}
  }
 });
 const submit=async()=>{const response=await handler(new Request('http://127.0.0.1/v1/tenants/farm/calculations/record',{
  method:'POST',headers:{authorization:'Bearer test','content-type':'application/json'},
  body:JSON.stringify({requestId:'one',type:'target',scope,subjectId:'north',asOf:at(23)})}));
  return [response.status,await response.json()]};
 existing=stage==='lookup';
 assert.deepEqual(await submit(),[403,{status:'FORBIDDEN'}]);
 assert.equal(writes,0);
 if(stage!=='lookup'){
  revoked=false;existing=true;
  assert.deepEqual(await submit(),[200,{status:'REPLAYED',snapshotId:'snap'}]);
  assert.equal(writes,0);
 }
}
console.log('NAXA360_RECORD_PASS · suspended session, lost write grant, replay and restored read');
