import test from 'node:test';
import assert from 'node:assert/strict';
import {familyConnectP04} from '../server/family-connect-p04.mjs';
import {openGradesP04Lab} from '../server/grades-p04-lab.mjs';

function family(){
 const children=['north','south'].map(schoolId=>({id:'same',schoolId}));
 const context={appId:'campus237',userId:'parent',level:2,status:'active',expiresAt:60,
  grants:children.map(c=>({childId:c.id,schoolId:c.schoolId,active:true,permissions:['grades']}))};
 const query={context,children,category:'published_grade',period:{from:1,until:35},now:40,
  resolveSources:c=>[{id:'school',kind:'campus237',verified:true,status:'active',schoolId:c.schoolId}],
  readSource:({child,category})=>({status:'available',records:[{studentId:child.id,schoolId:child.schoolId,category,
   providerId:'school',sourceAt:20,receivedAt:25,freshness:'fresh',data:{evaluationRef:'math',score:child.schoolId==='north'?16:11,staffMemo:'private'}}]})};
 return query;
}
test('one family, two schools and the same pupil identifier',()=>{
 const x=family();x.children.push(x.children[0]);
 const result=familyConnectP04(x);
 assert.deepEqual(result.entries.map(c=>[c.schoolId,c.sources[0].records[0].data]),[
  ['north',{evaluationRef:'math',score:16}],['south',{evaluationRef:'math',score:11}]]);
 assert.equal(result.additionalParentFee,false);
});
test('a grant on one school does not open the other or contact that source',()=>{
 const x=family();x.context.grants.pop();const seen=[];
 const route=x.resolveSources;x.resolveSources=c=>(seen.push(c.schoolId),route(c));
 assert.equal(familyConnectP04(x).entries.length,1);assert.deepEqual(seen,['north']);
});
test('revocation during routing prevents any read',()=>{
 const x=family();const fresh=structuredClone(x.context);let calls=0;
 const route=x.resolveSources;x.resolveSources=c=>(fresh.status='suspended',route(c));
 x.refreshContext=()=>fresh;x.readSource=()=>calls++;
 assert.deepEqual(familyConnectP04(x),{status:'unavailable'});assert.equal(calls,0);
});
test('withdrawn sibling grant discards earlier results',()=>{
 const x=family();const live=structuredClone(x.context);const read=x.readSource;
 x.refreshContext=()=>live;x.readSource=q=>{if(q.child.schoolId==='south')live.grants[0].active=false;return read(q)};
 assert.deepEqual(familyConnectP04(x),{status:'unavailable'});
});
test('family expires during provider wait',()=>{
 const x=family();let time=40;x.clock=()=>time;
 const read=x.readSource;x.readSource=q=>(time=60,read(q));
 assert.deepEqual(familyConnectP04(x),{status:'unavailable'});
});
test('different authenticated parent, unavailable directory or routing failure return no payload',()=>{
 for(const override of [{refreshContext:()=>({...family().context,userId:'other'})},{refreshContext:()=>{throw Error()}},{resolveSources:()=>{throw Error()}}]){
  assert.deepEqual(familyConnectP04({...family(),...override}),{status:'unavailable'});
 }
});
const scope={schoolId:'north',classId:'C',subjectId:'Math',periodId:'Q1'};
const assignment={...scope,active:true,teacherId:'T'};
const action={schoolId:'north',evaluationId:'E',eventId:'event',expectedVersion:1,
 actor:{verified:true,role:'teacher',schoolId:'north',id:'T'}};
function grades(t,resolveAssignment){
 const app=openGradesP04Lab({filename:':memory:',clock:()=>40,resolveAssignment});
 t.after(()=>app.close());
 app.seed({scope:{...scope,sectionId:'s',levelId:'l',ruleVersion:'v1'},evaluation:{...scope,id:'E',weight:1,maximum:20,version:1,status:'draft'},
  assignment,expectedStudents:['same'],results:[{studentId:'same',evaluationId:'E',status:'validated',score:14,validatedBy:'T',validationId:'v'}]});
 return app;
}
test('school, subject, class, teacher, period, expiry and suspension checked on publication',t=>{
 let live=assignment;
 const app=grades(t,()=>live);
 for(const diff of [{schoolId:'south'},{subjectId:'Art'},{classId:'B'},{teacherId:'R'},{periodId:'Q2'},{expiresAt:40},{active:false}]){
  live={...assignment,...diff};assert.equal(app.publish(action).reason,'ASSIGNMENT_REQUIRED');
 }
 assert.deepEqual(app.inspect('north'),{grades:[],notices:[]});
 live=assignment;assert.equal(app.publish(action).status,'committed');
});
test('revocation during publication rolls back and leaves event reusable',t=>{
 let count=0;const app=grades(t,()=>++count===2?null:assignment);
 assert.equal(app.publish(action).reason,'ASSIGNMENT_REQUIRED');
 assert.deepEqual(app.inspect('north'),{grades:[],notices:[]});
 assert.equal(app.publish(action).status,'committed');
 assert.equal(app.publish(action).reason,'REPLAY');
});
test('approved correction also needs current assignment, including at commit',t=>{
 let live=()=>assignment;const app=grades(t,()=>live());
 assert.equal(app.publish(action).status,'committed');
 const correction={...action,studentId:'same',request:{id:'r',resultId:'E:same',expectedVersion:1,newScore:15,reasonRef:'change'},
 approval:{schoolId:'north',requestId:'r',status:'approved',approverId:'director',authorityVerified:true,approvedScore:15,ref:'ok'}};
 for(const lookup of [()=>{throw Error()},()=>null,()=>({...assignment,schoolId:'south'})]){
  live=lookup;assert.equal(app.correct(correction).reason,'ASSIGNMENT_REQUIRED');
 }
 let count=0;live=()=>++count===1?assignment:null;
 assert.equal(app.correct(correction).reason,'ASSIGNMENT_REQUIRED');
 assert.deepEqual(app.inspect('north').grades.map(g=>g.score),[14]);
 live=()=>assignment;assert.equal(app.correct(correction).status,'committed');
 assert.deepEqual(app.inspect('north').grades.map(g=>g.score),[14,15]);
});

test('two siblings at one school, a third child at another: expired grants never reach a provider',()=>{
 const x=family();
 x.children.push({id:'sibling',schoolId:'north'});
 x.context.grants.push({...x.context.grants[0],childId:'sibling',expiresAt:41});
 x.context.grants[0].expiresAt=40;
 const called=[];const read=x.readSource;
 x.readSource=q=>{called.push([q.child.schoolId,q.child.id]);return read(q)};
 const result=familyConnectP04(x);
 assert.deepEqual(called,[['south','same'],['north','sibling']]);
 assert.deepEqual(result.entries.map(e=>[e.schoolId,e.childId]),called);
 assert.equal(result.additionalParentFee,false);
});
test('expiry or explicit revocation of one child during the other school read discards the response',()=>{
 for(const edit of [{expiresAt:40},{expiresAt:'pending'},{revokedAt:39}]){
  const x=family();const active=structuredClone(x.context);const read=x.readSource;
  x.refreshContext=()=>active;
  x.readSource=q=>{if(q.child.schoolId==='south')Object.assign(active.grants[0],edit);return read(q)};
  assert.deepEqual(familyConnectP04(x),{status:'unavailable'});
  active.grants[0]={...x.context.grants[0],expiresAt:50};
  x.readSource=read;assert.equal(familyConnectP04(x).entries.length,2);
 }
});
