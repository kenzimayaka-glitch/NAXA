import {test} from 'node:test';
import assert from 'node:assert/strict';
import {privateConferences} from '../server/private-conference.mjs';
import {conferenceClock} from '../src/conference-window.mjs';

const start=Date.parse('2026-12-28T12:00:00Z');
function identity(role) {
  return {actor:role+'Actor',session:role+'Session',grant:role+'Grant',device:role+'Device',
    id:role+'Context',epoch:'one',school:'labA',role,child:role==='student'?'sample':null,ticket:'sampleTicket',
    expiresAt:start+30000,expiry:start+40000};
}
const teacher=identity('teacher'),student=identity('student');
function open(authorise=async()=>true) {
  let clock=start;
  const service=privateConferences({authorise,clock:()=>clock});
  const launch=(p={})=>service.create({student,teacher,until:start+50000,...p});
  const room=launch();
  const call=(record,operation,target=record)=>service.conference(record,target,{room,operation});
  return {launch,call,setTime:t=>{clock=t}};
}
test('no cross-school seat, reused device, personal invitation relay or parent as learner',async()=>{
  const {launch,call}=open();
  await call(student,'close');
  for(const key of ['school','ticket','actor','device','session','grant','role']){
    const value=key==='school'||key==='ticket'?'foreign':key==='role'?'parent':teacher[key];
    assert.throws(()=>launch({student:{...student,[key]:value}}));
  }
  for(const key of ['expiry','expiresAt'])assert.throws(()=>launch({teacher:{...teacher,[key]:start}}));
  const next=open();
  for(const key of ['epoch','school','child','actor','id','role'])await assert.rejects(next.call(student,'wait',{...student,[key]:'foreign'}));
  for(const key of ['session','device','grant','actor'])await assert.rejects(next.call({...student,[key]:'foreign'},'wait',student));
  assert.equal((await next.call(student,'wait')).phase,'waiting');
  await assert.rejects(next.call(student,'admit'));
  assert.equal((await next.call(teacher,'admit')).until,start+30000);
  await next.call(teacher,'close');
});
test('shortest mandate binds both peers and delayed authorisation cannot reopen the room',async()=>{
  let active=true;
  const {call,setTime}=open(async()=>active);
  await call(student,'wait');
  const admission=await call(teacher,'admit',{...teacher,expiresAt:start+800});
  assert.equal(admission.serverNow,start);assert.equal(admission.until,start+800);
  assert.equal((await call(student,'poll')).until,start+800);
  setTime(start+800);
  await assert.rejects(call(student,'poll'));
  setTime(start+801);
  await assert.rejects(call(teacher,'poll'));
  const second=open(async()=>active);
  await second.call(student,'wait');
  active=false;
  await assert.rejects(second.call(teacher,'admit'));
  active=true;
  await assert.rejects(second.call(student,'poll'));
  let resume;
  const late=open(()=>new Promise(resolve=>{resume=resolve}));
  const pending=late.call(student,'wait');
  await late.call(teacher,'close');
  resume(true);
  await assert.rejects(pending);
});
test('device offset never grants time, waiting and stale or missing server samples fail closed',()=>{
  const good={phase:'admitted',until:start+6000,serverNow:start};
  for(const change of [{phase:'waiting'},{serverNow:null},{until:start},{until:start+7200001},{until:undefined}]){
    const lease=conferenceClock(()=>10);
    assert.throws(()=>lease.confirm({...good,...change},lease.begin()));
    assert.throws(()=>lease.begin());
  }
  for(const rtt of [6000,8000,9001]){
    let tick=20;
    const lease=conferenceClock(()=>tick);
    const sent=lease.begin();tick+=rtt;
    assert.throws(()=>lease.confirm(good,sent));
  }
  for(const bad of [0,NaN,Infinity,6100]){
    let tick=100;
    const lease=conferenceClock(()=>tick);
    const sent=lease.begin();tick+=150;
    assert.equal(lease.confirm(good,sent),5850);
    tick=bad;
    assert.throws(()=>lease.current());
  }
  let tick=100;
  const lease=conferenceClock(()=>tick);
  lease.confirm(good,lease.begin());
  tick=200;
  assert.throws(()=>lease.confirm({...good,serverNow:start-1},lease.begin()));
  const slow=conferenceClock(()=>tick);
  assert.equal(slow.confirm({...good,until:start+20000},slow.begin()),8000);
  tick+=8000;
  assert.throws(()=>slow.current());
});
