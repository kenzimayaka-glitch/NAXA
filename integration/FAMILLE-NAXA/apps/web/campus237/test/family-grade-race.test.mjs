// Synthetic records in a disposable SQLite file. No messaging provider or real school.
import test from 'node:test'
import assert from 'node:assert/strict'
import {once} from 'node:events'
import {Worker,isMainThread,parentPort,workerData} from 'node:worker_threads'
import {mkdtempSync,rmSync} from 'node:fs'
import {join} from 'node:path'
import {tmpdir} from 'node:os'
import {DatabaseSync} from 'node:sqlite'
import {openGradesP04Lab} from '../server/grades-p04-lab.mjs'
import {schoolNotification} from '../src/school-notification.mjs'
import {prepareCommittedSchoolNotices} from '../server/payment-notices.mjs'
import {familyConnectP04} from '../server/family-connect-p04.mjs'

const scope=schoolId=>({schoolId,classId:'C',sectionId:'S',levelId:'L',subjectId:'Math',periodId:'Q1',ruleVersion:'v1'})
const cohort=schoolId=>({...scope(schoolId),studentIds:['same',schoolId==='north'?'sibling':'other']})
const children=[{schoolId:'north',id:'same'},{schoolId:'north',id:'sibling'},{schoolId:'south',id:'same'}]
const grants=children.map(({schoolId,id})=>({parentId:'parent',studentId:id,childId:id,schoolId,active:true,
 permissions:['grades','academic_rank'],expiresAt:200}))
const family={userId:'parent',level:2,appId:'campus237',status:'active',expiresAt:200,grants}
const recipients=grants.map(grant=>({recipient:{id:'parent',status:'active'},grant}))
const assignment=schoolId=>({...scope(schoolId),active:true,teacherId:'T'})
const action=(schoolId,evaluationId)=>({schoolId,evaluationId,expectedVersion:1,eventId:'publish-'+evaluationId,
 actor:{schoolId,role:'teacher',id:'T',verified:true},recipients})
const correction=score=>({...action('north','A'),studentId:'same',
 request:{id:'adjust-'+score,resultId:'A:same',expectedVersion:1,newScore:score,reasonRef:'recheck'},
 approval:{schoolId:'north',requestId:'adjust-'+score,status:'approved',approverId:'director',authorityVerified:true,approvedScore:score,ref:'approved-'+score}})
function open(filename,config={}){
 return openGradesP04Lab({filename,clock:()=>100,resolveAssignment:({schoolId})=>assignment(schoolId),...config})
}
function seed(db,schoolId,id,scores){
 const expectedStudents=cohort(schoolId).studentIds
 db.seed({evaluation:{...scope(schoolId),id,status:'draft',weight:1,maximum:20,version:1},
  scope:scope(schoolId),assignment:assignment(schoolId),expectedStudents,
  results:expectedStudents.map((studentId,i)=>({studentId,evaluationId:id,score:scores[i],
    status:'validated',validatedBy:'T',validationId:'validated-'+studentId}))})
}
const view=(db,child,context=family)=>db.parentView({child,context,cohort:cohort(child.schoolId),expectedEvaluationIds:['A','B']})
function familyRead(db,context){
 return familyConnectP04({context,children,category:'published_grade',period:{from:0,until:99},now:100,
  resolveSources:child=>[{id:'school',kind:'campus237',verified:true,status:'active',schoolId:child.schoolId}],
  readSource:({child,category})=>{
   const value=view(db,child,context)
   assert.equal(value.status,'available')
   return {status:'available',records:value.grades.map(row=>({
    schoolId:child.schoolId,studentId:child.id,providerId:'school',category,sourceAt:80,receivedAt:90,freshness:'fresh',
    version:row.version,data:{evaluationRef:row.evaluationId,score:row.score,maximum:row.maximum}
   }))}
  }})
}
if(!isMainThread){
 const db=open(workerData.file)
 try{
  const gate=new Int32Array(workerData.gate)
  parentPort.postMessage('ready')
  assert.notEqual(Atomics.wait(gate,0,0,10000),'timed-out')
  parentPort.postMessage({score:workerData.score,result:db.correct(correction(workerData.score))})
 }finally{db.close()}
}else{
 test('two schools: interrupted publication, correction race and school-specific grades after reopen',{timeout:30000},async t=>{
  const dir=mkdtempSync(join(tmpdir(),'edu-families-')),file=join(dir,'edu.sqlite')
  let db=open(file)
  t.after(()=>{db?.close();rmSync(dir,{recursive:true,force:true})})
  for(const [school,a,b] of [['north',[8,12],[12,12]],['south',[17,15],[16,13]]]){
   seed(db,school,'A',a);seed(db,school,'B',b)
   assert.equal(db.publish(action(school,'A')).status,'committed')
   if(school==='south')assert.equal(db.publish(action(school,'B')).status,'committed')
  }
  const pending=action('north','B')
  db.close();db=open(file,{failBeforeNotice:true})
  assert.throws(()=>db.publish(pending),/INJECTED_NOTICE_FAILURE/)
  db.close();db=open(file)
  assert.deepEqual([db.inspect('north').grades.length,db.inspect('north').notices.length],[2,2])
  assert.equal(view(db,children[0]).rank.coveragePercent,50)
  assert.equal(db.publish(pending).status,'committed')
  assert.equal(view(db,children[0]).rank.rank,2)
  assert.equal(view(db,children[0]).rank.partial,false)
  assert.equal(db.correct({...correction(17),approval:{...correction(17).approval,schoolId:'south'}}).reason,'APPROVAL_REQUIRED')
  db.close();db=null
  const gate=new SharedArrayBuffer(4)
  const workers=[17,18].map(score=>new Worker(new URL(import.meta.url),{workerData:{file,gate,score}}))
  const exits=workers.map(w=>once(w,'exit'))
  assert.deepEqual(await Promise.all(workers.map(w=>once(w,'message'))),[['ready'],['ready']])
  const answers=workers.map(w=>once(w,'message'))
  Atomics.store(new Int32Array(gate),0,1);Atomics.notify(new Int32Array(gate),0)
  const results=(await Promise.all(answers)).flat()
  assert.deepEqual(await Promise.all(exits),[[0],[0]])
  assert.deepEqual(results.map(x=>x.result.status).sort(),['committed','rejected'])
  const winner=results.find(x=>x.result.status==='committed').score
  assert.equal(results.find(x=>x.result.status==='rejected').result.reason,'INVALID_CORRECTION')
  db=open(file)
  assert.equal(db.correct(correction(winner)).reason,'REPLAY')
  const latest=view(db,children[0])
  assert.equal(latest.rank.rank,1)
  assert.equal(latest.rank.comparableCount,2)
  assert.equal(view(db,children[1]).rank.rank,2)
  assert.equal(view(db,children[2]).rank.rank,1)
  assert.deepEqual(latest.grades.find(g=>g.evaluationId==='A'),{evaluationId:'A',score:winner,maximum:20,version:2})
  const records=context=>familyRead(db,context).entries.map(e=>[e.schoolId,e.childId,
   e.sources[0].records.map(row=>[row.data.evaluationRef,row.data.score,row.version]).sort()])
  const expected=[['north','same',[['A',winner,2],['B',12,1]]],['north','sibling',[['A',12,1],['B',12,1]]],['south','same',[['A',17,1],['B',16,1]]]]
  assert.deepEqual(records(family),expected)
  const changed=structuredClone(family);changed.grants[0].revokedAt=99
  assert.deepEqual(records(changed),expected.slice(1))
  const sql=new DatabaseSync(file,{readOnly:true})
  try{
   assert.deepEqual(sql.prepare('SELECT school,count(*) FROM events GROUP BY school ORDER BY school').all().map(Object.values),[['north',3],['south',2]])
   assert.deepEqual(sql.prepare("SELECT version,json_extract(body,'$.score') FROM grades WHERE school='north' AND evaluation='A' AND student='same' ORDER BY version").all().map(Object.values),[[1,8],[2,winner]])
   assert.deepEqual(sql.prepare('SELECT school,count(*) FROM notices GROUP BY school ORDER BY school').all().map(Object.values),[['north',5],['south',2]])
   assert(db.inspect('north').notices.every(x=>!x.containsSensitiveDetails&&!x.deliveryConfirmed))
  }finally{sql.close()}
  console.log('EDU_GRADE_RACE_PASS 2 schools, 3 children, 2 competing approvals, 1 appended correction, rank 2 to 1, 7 notices, no delivery')
 })
 test('revoked grant blocks both the grade and its notification after reopening',t=>{
  const dir=mkdtempSync(join(tmpdir(),'edu-revoke-')),file=join(dir,'edu.sqlite')
  let db=open(file)
  t.after(()=>{db.close();rmSync(dir,{recursive:true,force:true})})
  const current=structuredClone(family)
  current.grants[0].revokedAt=99
  const recipientSet=current.grants.map(grant=>({recipient:{id:'parent',status:'active'},grant}))
  seed(db,'north','A',[8,12])
  assert.equal(db.publish({...action('north','A'),recipients:recipientSet}).status,'committed')
  db.close();db=open(file)
  assert.equal(view(db,children[0],current).reason,'PARENT_SCOPE')
  assert.equal(view(db,children[1],current).status,'available')
  assert.deepEqual(db.inspect('north').notices.map(n=>n.eventId),['publish-A:sibling'])
 })

 const rights={grade_published:'grades',attendance_changed:'attendance',lesson_changed:'teacher_status',
  gate_changed:'gate_events',summons_changed:'convocations',school_message:'messages',payment_confirmed:'receipt'}
 for(const [type,permission] of Object.entries(rights)){
  test('revocation overrides an unchanged active flag for '+type,()=>{
   const event={id:'event',schoolId:'north',studentId:'same',type,status:'committed'}
   const recipient={id:'parent',status:'active'}
   const grant={...grants[0],permissions:[permission]}
   const check=change=>schoolNotification({event,recipient,grant:{...grant,...change},now:100})
   for(const change of [{},{revokedAt:null}]){
    const message=check(change)
    assert.equal(message.status,'ready_for_server_outbox')
    assert.equal(message.deliveryConfirmed,false)
    assert.equal(message.containsSensitiveDetails,false)
   }
   for(const change of [{revokedAt:99},{revokedAt:0},{revokedAt:'invalid'},{active:false},{expiresAt:100}]){
    assert.equal(check(change).status,'denied')
   }
   if(type==='payment_confirmed'){
    const payment={...event,receiptRef:'receipt'}
    const invoke=revokedAt=>prepareCommittedSchoolNotices({payment,now:100,
     recipients:[{recipient,grant:{...grant,revokedAt}}]})
    assert.equal(invoke(null).entries.length,1)
    assert.deepEqual(invoke(99).entries,[])
   }
  })
 }
}
