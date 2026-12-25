import assert from 'node:assert/strict'
import test from 'node:test'
import {mkdtempSync,rmSync} from 'node:fs'
import {join} from 'node:path'
import {tmpdir} from 'node:os'
import {randomUUID} from 'node:crypto'
import {openReferenceInbox} from '../../integration/FAMILLE-NAXA/apps/android/naxa-rh/server/event-inbox-lab.mjs'
test('time review survives a restart, isolates two employers and rejects a revoked read',t=>{
 const dir=mkdtempSync(join(tmpdir(),'rh-review-')),filename=join(dir,'db')
 const type='work.activity.recorded'
 const claims={active:true,enabled:true,site:'desk',link:'same',producer:'erp',expires:10,types:[type],timeReviewSubjects:['worker']}
 let revoked=false,reads=0
 const open=()=>openReferenceInbox({filename,clock:()=>1,verify:tenant=>({...claims,tenant,
  revokedAt:revoked&&++reads>1?1:null})})
 let db=open()
 t.after(()=>{db.close();rmSync(dir,{recursive:true,force:true})})
 const event=(sequence,date,minutes)=>({event_id:randomUUID(),type,schema_version:1,producer:'erp',occurred_at:date+'T20:00:00.000Z',
 tenant_link_id:'same',subject_ref:'worker',correlation_id:'c',causation_id:'t',idempotency_key:randomUUID(),sequence,payload:{date,minutes}})
 const q={subject:'worker',from:'2026-12-01',until:'2026-12-03'}
 const first=event(1,q.from,75)
 assert.equal(db.receive('a',first),202)
 assert.equal(db.receive('a',first),200)
 assert.equal(db.receive('b',event(1,q.from,30)),202)
 assert.equal(db.receive('a',event(2,q.from,20)),202)
 assert.equal(db.receive('a',event(3,'2026-12-02',55)),202)
 assert.equal(db.receive('a',event(4,q.until,10)),202)
 db.close();db=open()
 const a=db.timeReview('a',q)
 assert.equal(a.totalMinutes,150)
 assert.equal(a.approved,false)
 assert.deepEqual(a.days.map(r=>[r.day,r.minutes,r.entries]),[[q.from,95,2],['2026-12-02',55,1]])
 assert.equal(db.timeReview('b',q).totalMinutes,30)
 assert.deepEqual(db.timeReview('a',{...q,subject:'other'}),{status:403})
 assert.equal(db.timeReview('a',{...q,from:'2026-02-29'}).status,400)
 revoked=true
 assert.deepEqual(db.timeReview('a',q),{status:403})
 assert.equal(db.receive('a',first),403)
 revoked=false;assert.equal(db.timeReview('a',q).totalMinutes,150)
})
