import test from 'node:test'
import assert from 'node:assert/strict'
import {openServicesP04Lab} from '../server/services-p04-lab.mjs'
import {mkdtempSync,rmSync} from 'node:fs'
import {tmpdir} from 'node:os'
import {join} from 'node:path'

function setup(t){
 const folder=mkdtempSync(join(tmpdir(),'edu-'))
 const filename=join(folder,'records.sqlite')
 let now=100,db=openServicesP04Lab({filename,clock:()=>now})
 t.after(()=>{db.close();rmSync(folder,{recursive:true,force:true})})
 const schoolId='A'
 const actor={id:'l',schoolId,verified:true,role:'librarian'}
 const student={id:'child',active:true,loanEligible:true,schoolId}
 const copy={id:'copy',titleId:'book',schoolId,version:0,status:'available',kind:'book_copy'}
 db.seed(copy)
 db.seed({...copy,schoolId:'B'})
 const write=(action,id,version,extra={})=>db.library({schoolId,actor,student,event:{action,id,resourceId:copy.id,studentId:student.id,expectedVersion:version,at:now,...extra}})
 const read=(scope=actor)=>db.libraryRecord({schoolId:scope.schoolId,actor:scope,copy:copy.id})
 const reopen=(failBeforeCommit=false)=>{db.close();db=openServicesP04Lab({filename,clock:()=>now,failBeforeCommit})}
 const queue=(pupil="second",key="hold")=>db.reserve({title:{id:'book',schoolId,status:'active'},actor,student:{...student,id:pupil},request:{id:key,titleId:'book',studentId:pupil}})
 assert.equal(write('lend_book','loan',0,{dueAt:200}).status,'committed')
 const scope={schoolId,actor,reservationId:'hold',titleId:'book',studentId:'second'};
 const find=extra=>db.reservationRecord({...scope,...extra})
 const cancel=extra=>db.cancelReservation({...scope,eventId:'cancel',...extra})
 return {write,read,actor,reopen,queue,find,cancel,setTime:v=>{now=v}}
}
test('loan lifecycle survives restart, history and overdue status stay in the right school',t=>{
 const {write,read,actor,reopen,setTime}=setup(t)
 assert.equal(write('renew_book','extension',1,{loanId:'loan',dueAt:300}).status,'committed')
 reopen();setTime(299)
 assert.equal(read().overdue,false)
 setTime(301)
 assert.equal(read().overdue,true)
 assert.equal(read({...actor,schoolId:'B'}).history.length,0)
 assert.equal(read({...actor,verified:false}).status,'rejected')
 assert.equal(read({...actor,role:'parent'}).status,'rejected')
 assert.equal(write('return_book','checkin',2).state,'available')
 assert.equal(write('return_book','checkin',2).reason,'REPLAY')
 reopen()
 const record=read()
 assert.equal(record.overdue,false)
 assert.equal(record.history[2].late,true)
 assert.deepEqual(record.history.map(x=>x.loanId),['loan','loan','loan'])
 assert.equal(record.resource.version,3)
})
test('stale versions, wrong loans and pending reservations prevent an extension',t=>{
 const {write,read,queue}=setup(t)
 for(const [version,loanId,dueAt] of [[0,'loan',400],[1,'other',400],[1,'loan',199]]){
  assert.equal(write('renew_book','extension',version,{dueAt,loanId}).status,'rejected')
 }
 assert.equal(queue().position,1)
 assert.equal(write('renew_book','extension',1,{loanId:'loan',dueAt:300}).reason,'QUEUE_PRIORITY')
 assert.equal(read().history.length,1)
})
test('extension cannot backdate and rollback is atomic',t=>{
 const {write,read,reopen,setTime}=setup(t)
 reopen(true)
 assert.throws(()=>write('renew_book','renew',1,{loanId:'loan',dueAt:300}),/INJECTED_FAILURE/)
 reopen()
 assert.equal(read().resource.dueAt,200)
 assert.equal(read().history.length,1)
 setTime(220)
 assert.equal(write('renew_book','renew',1,{loanId:'loan',dueAt:300,at:110}).reason,'DUE_DATE')
})

test('a scoped cancellation advances the queue without disclosing another pupil',t=>{
 const {queue,actor,reopen,find,cancel,write}=setup(t)
 const third={reservationId:'hold3',studentId:'third'}
 assert.equal(queue().position,1)
 assert.equal(queue('third','hold3').position,2)
 assert.deepEqual(find(third),{status:'read',state:'waiting',reservationId:'hold3',position:2})
 for(const invalid of [{schoolId:'B'},{studentId:'third'},{titleId:'other'},{actor:{...actor,role:'teacher'}},{actor:{...actor,verified:false}}]){
  assert.equal(cancel(invalid).status,'rejected')
  assert.equal(find(invalid).status,'rejected')
 }
 reopen(true)
 assert.throws(()=>cancel(),/INJECTED_FAILURE/)
 reopen()
 assert.equal(find().position,1)
 assert.equal(cancel().status,'committed')
 reopen()
 assert.equal(find().state,'cancelled')
 assert.equal(find().position,null)
 assert.equal(cancel().reason,'REPLAY')
 assert.equal(find(third).position,1)
 assert.equal(write('renew_book','renew',1,{loanId:'loan',dueAt:300}).reason,'QUEUE_PRIORITY')
 assert.equal(cancel({...third,eventId:'cancel3'}).state,'cancelled')
 assert.equal(write('renew_book','renew',1,{loanId:'loan',dueAt:300}).status,'committed')
})
test('a new loan cannot be backdated to mask an expired due date',t=>{
 const {write,read,setTime}=setup(t)
 assert.equal(write('return_book','back',1).status,'committed')
 setTime(400)
 assert.equal(write('lend_book','next',2,{at:100,dueAt:200}).reason,'LOAN_NOT_AUTHORIZED')
 assert.equal(read().history.length,2)
 assert.equal(write('lend_book','next',2,{dueAt:600}).status,'committed')
})
