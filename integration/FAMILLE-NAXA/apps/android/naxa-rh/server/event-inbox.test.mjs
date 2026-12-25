import {randomUUID} from 'node:crypto';
import {DatabaseSync} from 'node:sqlite';
import assert from 'node:assert/strict';
import {join} from 'node:path';
import {mkdtempSync,rmSync} from 'node:fs';
import {tmpdir} from 'node:os';
import {openReferenceInbox} from './event-inbox-lab.mjs';
const dir=mkdtempSync(join(tmpdir(),'rh-events-')),filename=join(dir,'candidate.sqlite');
const subject=randomUUID(),link=randomUUID();
const accepted={event_id:randomUUID(),schema_version:1,producer:'jobly',type:'employment.offer.accepted',
  occurred_at:'2026-12-25T08:00:00.000Z',tenant_link_id:link,subject_ref:subject,correlation_id:randomUUID(),
  causation_id:randomUUID(),idempotency_key:randomUUID(),sequence:1,payload:{request_ref:randomUUID(),authorization_ref:randomUUID()}};
const withdrawn={...accepted,event_id:randomUUID(),idempotency_key:randomUUID(),type:'employment.offer.withdrawn',sequence:2,payload:{}};
const activity={...accepted,event_id:randomUUID(),idempotency_key:randomUUID(),producer:'erp',type:'work.activity.recorded',
  tenant_link_id:randomUUID(),payload:{date:'2026-12-25',minutes:90}};
const a={tenant:'farm',site:'north',producer:'jobly',link,expires:9,active:true,enabled:false,
  types:[accepted.type,withdrawn.type]};
const b={...a,tenant:'coop',site:'south',link:randomUUID(),enabled:true};
const erp={...a,producer:'erp',link:activity.tenant_link_id,enabled:true,types:[activity.type]};
const open=interrupt=>openReferenceInbox({filename,interrupt,verify:t=>({a,b,erp})[t],clock:()=>1});
let db=open();
try{
  assert.equal(db.receive('a',accepted),403);
  a.enabled=true;
  assert.equal(db.receive('b',accepted),403);
  assert.equal(db.receive('a',withdrawn),409);
  assert.equal(db.receive('a',{...accepted,payload:{...accepted.payload,cv:'unexpected'}}),400);
  db.close();db=open(()=>{throw Error('STOP_BEFORE_COMMIT')});
  assert.throws(()=>db.receive('a',accepted),/STOP_BEFORE_COMMIT/);
  db.close();db=open();
  assert.equal(db.receive('a',accepted),202);
  assert.equal(db.receive('a',accepted),200);
  assert.equal(db.receive('a',accepted),200);
  assert.equal(db.receive('a',{...accepted,subject_ref:randomUUID()}),409);
  assert.equal(db.receive('a',{...accepted,event_id:randomUUID(),idempotency_key:randomUUID(),sequence:2}),409);
  assert.equal(db.receive('a',withdrawn),202);
  assert.equal(db.receive('a',accepted),200);
  assert.equal(db.receive('erp',accepted),403);
  assert.equal(db.receive('erp',{...activity,payload:{...activity.payload,minutes:1441}}),400);
  assert.equal(db.receive('b',withdrawn),403);
  assert.equal(db.receive('erp',{...activity,payload:{...activity.payload,customer:'forbidden'}}),400);
  db.close();db=open(()=>{erp.active=false});
  assert.equal(db.receive('erp',activity),403);
  db.close();db=open();erp.active=true;
  assert.equal(db.receive('erp',activity),202);
  const next=(minutes,date='2026-12-25')=>({...activity,event_id:randomUUID(),idempotency_key:randomUUID(),
   sequence:2,payload:{date,minutes}});
  const following=next(1350);
  assert.equal(db.receive('erp',{...following,occurred_at:'2026-12-24T23:59:59.000Z'}),409);
  assert.equal(db.receive('erp',next(1351)),409);
  assert.equal(db.receive('erp',following),202);
  db.close();db=open();
  assert.equal(db.receive('erp',following),200);
  assert.equal(db.receive('erp',{...next(1),sequence:3}),409);
  assert.equal(db.receive('erp',{...next(60,'2026-12-26'),sequence:3,occurred_at:'2026-12-26T08:00:00.000Z'}),202);
  let checks=0;
  db.close();
  db=openReferenceInbox({filename,verify:()=>({...erp,active:++checks===1}),clock:()=>1});
  assert.equal(db.receive('erp',activity),403);
  db.close();db=open();
  erp.active=false;
  assert.equal(db.receive('erp',activity),403);
  a.active=false;
  assert.equal(db.receive('a',accepted),403);
  const sql=new DatabaseSync(filename,{readOnly:true});
  assert.deepEqual(sql.prepare('SELECT status FROM incoming ORDER BY rowid').all().map(x=>x.status),
    ['pending_hr_review','withdrawn','pending_time_review','pending_time_review','pending_time_review']);
  assert.equal(sql.prepare("SELECT count(*) n FROM incoming WHERE tenant='coop'").get().n,0);
  assert.equal(sql.prepare("SELECT SUM(json_extract(body,'$.payload.minutes')) n FROM incoming WHERE producer='erp' AND json_extract(body,'$.payload.date')='2026-12-25'").get().n,1440);
  sql.close();
  console.log('RH_TIME_PASS · 1440 minutes, overflow rejected, next day, stale timestamp and revoked replay');
  console.log('RH_INBOX_PASS · isolated Jobly and ERP · opt-in, 2 replays, duplicate, wrong tenant, rollback, withdrawal and revocation');
}finally{db.close();rmSync(dir,{recursive:true,force:true})}
