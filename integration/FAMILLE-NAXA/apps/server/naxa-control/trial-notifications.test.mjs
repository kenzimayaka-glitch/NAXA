import test from 'node:test';
import assert from 'node:assert/strict';
import {trialSnapshot,notificationCandidates} from './trial-notifications.mjs';
const start='2026-12-03T06:00:00.000Z',due='2026-12-06T06:00:00.000Z';
const at=(now,overrides={})=>trialSnapshot({product:'campus237',accountId:'fixture-school',firstAccessValidatedAt:start,kycValid:true,now,...overrides});
test('72 exact hours from first validated access, not first login',()=>{const s=at(start);assert.equal(s.firstPaymentDueAt,due);assert.equal(s.status,'trial_in_progress');assert.equal(s.activationEffective,false);assert.equal(s.events[0].type,'trial_access_validated');});
test('48-hour candidate prealert and exact 72-hour expiry',()=>{assert.equal(at('2026-12-05T05:59:59.999Z').events[0].type,'trial_access_validated');assert.equal(at('2026-12-05T06:00:00.000Z').events[0].type,'first_payment_prealarm');assert.equal(at('2026-12-06T05:59:59.999Z').trialAccessWindowOpen,true);const s=at(due);assert.equal(s.status,'trial_expired_unpaid');assert.equal(s.trialAccessWindowOpen,false);assert.equal(s.events[0].type,'first_payment_due');});
test('payment alone is not effective activation and suppresses unpaid alerts',()=>{const s=at(due,{firstPaymentConfirmedAt:'2026-12-04T06:00:00.000Z'});assert.equal(s.status,'paid_pending_activation');assert.equal(s.activationEffective,false);assert.equal(s.events[0].type,'paid_pending_activation');});
test('canonical paid entitlement makes first activation effective even before trial expiry',()=>{const t='2026-12-04T06:00:00.000Z',s=at(t,{firstPaymentConfirmedAt:t,paidEntitlementConfirmedAt:t});assert.equal(s.activationEffective,true);assert.equal(s.events[0].type,'first_activation_effective');});
test('administrative hold and invalid KYC are not overridden by payment',()=>{for(const change of [{administrativeHold:true},{kycValid:false}]){const s=at(due,{firstPaymentConfirmedAt:due,paidEntitlementConfirmedAt:due,...change});assert.equal(s.activationEffective,false);assert.equal(s.status,'held');assert.equal(s.events.length,0);}});
test('reject invalid and future timestamps, entitlement without valid payment',()=>{assert.throws(()=>at('2026-02-30T06:00:00.000Z'));assert.throws(()=>at('2026-12-02T06:00:00.000Z'));assert.throws(()=>at(due,{paidEntitlementConfirmedAt:due}));assert.throws(()=>at(due,{firstPaymentConfirmedAt:'2026-12-07T06:00:00.000Z'}));});
const recipient=(role,relation,userId,overrides={})=>({role,relation,userId,active:true,scopeAuthorized:true,...overrides});
test('due alert only assigned and authorized commercial or support, deterministic dedup keys',()=>{const e=at(due).events[0],r=[recipient('commercial','assigned','cso1'),recipient('commercial','assigned','cso1'),recipient('commercial','assigned','cso2',{scopeAuthorized:false}),recipient('support','assigned','s1'),recipient('finance','responsible','f1'),recipient('commercial','assigned','cso3',{active:false}),recipient('commercial','owner','cso4')];const n=notificationCandidates(e,r);assert.deepEqual(n.map(x=>x.recipientId),['cso1','s1']);assert.equal(n[0].key,notificationCandidates(at('2026-12-07T06:00:00.000Z').events[0],r)[0].key);assert.equal('email' in n[0],false);});
test('compliance, reports, finance, BA and BI isolate recipient roles',()=>{const base={product:'loyable',accountId:'fixture',occurredAt:due,eventId:'fixture-event'};const all=[recipient('administrator','responsible','admin'),recipient('commercial','owner','cso'),recipient('support','owner','support'),recipient('finance','responsible','finance'),recipient('technical','responsible','tech'),recipient('brand_ambassador','owner','ba')];for(const [type,expected] of [['kyc_submitted',['admin']],['kyc_complement_requested',['cso','support','ba']],['report_due',['cso','ba']],['payment_reconciliation_required',['finance']],['ba_inactivity_warning',['ba']],['bi_threshold_crossed',[]]])assert.deepEqual(notificationCandidates({...base,type},all).map(x=>x.recipientId),expected);assert.deepEqual(notificationCandidates({...base,type:'bi_threshold_crossed',aggregate:true},all).map(x=>x.recipientId),['tech']);assert.throws(()=>notificationCandidates({...base,type:'arbitrary'},all));});
test('normalizes the same trial timestamp and routes direct administrative accounts',()=>{const e=at(due).events[0], equivalent=at(due,{firstAccessValidatedAt:'2026-12-03T06:00:00Z'}).events[0];assert.equal(e.eventId,equivalent.eventId);const n=notificationCandidates(e,[recipient('administrator','assigned','admin-direct'),recipient('administrator','responsible','admin-other')]);assert.deepEqual(n.map(x=>x.recipientId),['admin-direct']);});

test('prealert and payment due stay bound to the selected product and account after reassignment',()=>{
 for (const time of ['2026-12-05T06:00:00.000Z',due]){
  const e=at(time).events[0];
  const target=recipient('support','assigned','s1',{product:e.product,accountId:e.accountId});
  const restored=notificationCandidates(e,[target,target]);
  assert.equal(restored.length,1);
  for(const change of [{active:false},{product:'bootik'},{accountId:'other'},{accountId:null},{scopeAuthorized:false}])
   assert.deepEqual(notificationCandidates(e,[{...target,...change}]),[]);
  assert.deepEqual(notificationCandidates(e,[target]),restored);
 }
});

import {reviewTrialReminders,recheckTrialReminder} from './trial-notifications.mjs';
const assigned=(facts,id)=>recipient('support','assigned',id,{product:facts.product,accountId:facts.accountId});
const facts={product:'bootik',accountId:'test',firstAccessValidatedAt:start,kycValid:true,now:due};
test('assignment changes between preview and hand-off suppress delayed reminders',()=>{
 const person=assigned(facts,'agent1'),other=assigned(facts,'agent2');
 const [old]=reviewTrialReminders(facts,[person,person,other]);
 assert.ok(old);assert.ok(Object.isFrozen(at(due).events[0]));
 for(const change of [{accountId:null},{product:'grillad'},{scopeAuthorized:false},{revokedAt:due},{expiresAt:due},{role:'finance'}]){
  assert.equal(recheckTrialReminder(old,facts,[other,{...person,...change}]),null);
 }
 assert.equal(recheckTrialReminder({...old,subjectId:'other'},facts,[person]),null);
 assert.equal(recheckTrialReminder(old,facts,[person],[old.key]),null);
 assert.deepEqual(recheckTrialReminder(old,facts,[person]),old);
});
test('the reminder expires on the next phase, confirmed payment, freeze or KYC withdrawal',()=>{
 const agent=assigned(facts,'agent');
 const [pre]=reviewTrialReminders({...facts,now:'2026-12-05T06:00:00Z'},[agent]);
 assert.equal(pre.type,'first_payment_prealarm');assert.equal(recheckTrialReminder(pre,facts,[agent]),null);
 const [expired]=reviewTrialReminders(facts,[agent]);
 assert.equal(expired.type,'first_payment_due');
 for(const change of [{firstPaymentConfirmedAt:due},{kycValid:false},{administrativeHold:true}])
   assert.equal(recheckTrialReminder(expired,{...facts,...change},[agent]),null);
});
test('local outbox across five products survives restart and two competing readers',async()=>{
 const {DatabaseSync}=await import('node:sqlite');
 const {mkdtempSync,rmSync}=await import('node:fs');
 const dir=mkdtempSync(process.env.RUNNER_TEMP+'/trial-');
 const open=()=>new DatabaseSync(dir+'/events.db');
 const a=open(),b=open();
 try{
  a.exec('create table pending(key text primary key, product text not null)');
  for(const product of ['grillad','bootik','loyable','naxa','zipple']){
   const f={...facts,product};const person=assigned(f,'staff');
   const [old]=reviewTrialReminders(f,[person]);
   for(const db of [a,b]){
    const confirmed=recheckTrialReminder(old,f,[person]);
    db.prepare('insert into pending values(?,?) on conflict(key) do nothing').run(confirmed.key,product);
   }
  }
  a.close();b.close();const reopened=open();
  try{assert.equal(reopened.prepare('select count(distinct product) as n from pending').get().n,5);
      assert.equal(reopened.prepare('select count(*) as n from pending').get().n,5)}
  finally{reopened.close()}
 }finally{if(a.isOpen)a.close();if(b.isOpen)b.close();rmSync(dir,{recursive:true,force:true})}
});
