import test from 'node:test';
import assert from 'node:assert/strict';
import {matchVerifiedCredit,processVerifiedCredit,prepareRentPayment,prepareSubscriptionPayment,proposeReceiver,ingestReceiverSms} from './collection-orchestrator.mjs';
const now='2026-12-07T12:00:00.000Z',paid='2026-12-07T11:00:00.000Z',verified='2026-12-07T11:01:00.000Z';
const intent={status:'submitted',purpose:'rent',receiverId:'r1',destinationId:'d1',destinationVersion:1,payerPhone:'699000001',provider:'mtn_momo',reference:'ref1',currency:'XAF',amountFcfa:5000,createdAt:'2026-12-07T10:00:00Z',expiresAt:'2026-12-07T13:00:00Z',dueId:'due1',leaseId:'lease1'};
const credit={...intent,status:'confirmed',direction:'merchant_credit',independentlyVerified:true,occurredAt:paid,verifiedAt:verified};
const paymentKey=JSON.stringify(['mtn_momo','ref1']);
test('independent credit only and exact receiver snapshot',()=>{assert.deepEqual(matchVerifiedCredit({intent,credit,now}),{state:'verified_match',paymentKey});for(const patch of [{independentlyVerified:false},{direction:'payer_debit'},{receiverId:'other'},{destinationVersion:2},{reference:'other'},{payerPhone:'other'},{amountFcfa:4999},{occurredAt:'2026-12-08T00:00:00Z'}])assert.equal(matchVerifiedCredit({intent,credit:{...credit,...patch},now}).state,'manual_review')});
test('rent native proof mandatory before finalization',async()=>{let writes=0;const store={claimVerifiedCredit:async()=>({state:'verified_match',intent,paymentKey}),finalizeRent:async()=>{writes++;return {state:'confirmed'}}};const args={store,session:'fixture',intentId:'i1',evidenceId:'e1',now};assert.equal((await processVerifiedCredit({...args,adapters:{rent:{applyConfirmedCredit:async()=>({status:'confirmed'})}}})).state,'paid_pending_activation');assert.equal(writes,0);assert.equal((await processVerifiedCredit({...args,adapters:{rent:{applyConfirmedCredit:async()=>({status:'confirmed',paymentKey,dueId:'due1',leaseId:'lease1',amountFcfa:5000,eventId:'event1'})}}})).state,'confirmed');assert.equal(writes,1)});
test('unknown product or KYC hold cannot apply native entitlement',async()=>{let calls=0;const s={product:'bootik',accountId:'a1',intentId:'i1',planId:'p1',expectedFcfa:5000,status:'matched'};const reconciliation={intent:s,matches:[{status:'confirmed',provider:'mtn_momo',reference:'ref1',intentId:'i1',amountFcfa:5000,occurredAt:paid,verifiedAt:verified}],kycValid:false,held:false};const store={claimVerifiedCredit:async()=>({state:'verified_match',intent:{...intent,purpose:'subscription',product:'bootik'},paymentKey,reconciliation})};const result=await processVerifiedCredit({store,adapters:{bootik:{applyConfirmedCredit:async()=>{calls++}}},session:'fixture',intentId:'i1',evidenceId:'e1',now});assert.equal(result.state,'payment_confirmed_held');assert.equal(calls,0)});
test('receiver proposal remains disabled',async()=>{const scope={purpose:'rent',receiverType:'landlord',receiverId:'r1'};const store={authorizeReceiverChange:async()=>({id:'actor',reauthenticated:true,authorizedScopes:[scope]}),createPendingReceiver:async x=>x.pending};const r=await proposeReceiver({store,session:'fixture',scope,requestId:'req1',input:{provider:'mtn_momo',mode:'wallet',phone:'699000001',beneficiary:'Fixture'}});assert.equal(r.enabled,false)});
test('rent quote uses scoped due and receiver',async()=>{const store={withRentDue:async(_s,_d,fn)=>fn({tenant:{id:'t1',activeLeaseIds:['lease1']},due:{id:'due1',leaseId:'lease1',landlordId:'r1',balanceFcfa:5000},activeReceiver:async()=>({id:'d1',purpose:'rent',receiverType:'landlord',receiverId:'r1',version:1,state:'verified',enabled:true,provider:'mtn_momo',mode:'wallet',phone:'699000001',beneficiary:'Fixture'}),saveIntent:async x=>x.snapshot})};const r=await prepareRentPayment({store,session:'fixture',dueId:'due1',provider:'mtn_momo',amountFcfa:5000,requestId:'req1'});assert.equal(r.receiverId,'r1');assert.equal(r.paymentConfirmed,false)});
test('all five subscriptions use native catalogue quote, never caller price',async()=>{for(const product of ['zipple','loyable','grillad','bootik','naxa-services']){const store={withSubscriptionQuote:async(_s,opts,fn)=>fn({quote:{...opts,tier:'access',amountFcfa:5000,currency:'XAF',status:'pending',expiresAt:'2026-12-07T13:00:00Z',destinationId:'d1'},destination:{id:'d1',version:1,purpose:'subscription',receiverType:'naxa',provider:'mtn_momo',merchantCode:'123456',enabled:true},saveIntent:async()=>({id:'i1'})})};const r=await prepareSubscriptionPayment({store,session:'fixture',product,planId:'p1',period:'monthly',provider:'mtn_momo',requestId:'req1',now:Date.parse(now),amountFcfa:1});assert.equal(r.amountFcfa,5000);assert.equal(r.paymentConfirmed,false)}});

test('receiver SMS candidate never confirms funds and debit ignored',async()=>{let saved=0;const store={authorizeReceiverDevice:async()=>({id:'d1',receiverId:'r1',active:true}),saveSmsCandidate:async x=>{saved++;return x}};const args={store,deviceSession:'fixture',messageId:'sms1',provider:'mtn_momo',body:'fixture payment notification',senderId:'fixture'};const result=await ingestReceiverSms({...args,parseSms:()=>({direction:'merchant_credit',success:true})});assert.equal(result.status,'pending_independent_verification');assert.equal((await ingestReceiverSms({...args,parseSms:()=>({direction:'payer_debit',success:true})})).state,'ignored');assert.equal(saved,1);await assert.rejects(ingestReceiverSms({...args,store:{authorizeReceiverDevice:async()=>({active:false})},parseSms:()=>null}),/RECEIVER_FORBIDDEN/)});

test('calendar errors, missing providers and blank references stay in manual review',()=>{
 for(const patch of [{provider:undefined},{purpose:undefined},{reference:' '},{createdAt:'2026-11-31T12:00:00Z'}])
  assert.equal(matchVerifiedCredit({intent:{...intent,...patch},credit:{...credit,...patch},now}).state,'manual_review');
});
for(const product of ['zipple','loyable','grillad','bootik','naxa-services']){
 test(product+' checks native scope before applying and reuses the same payment after a lost reply',async()=>{
  const quote={product,accountId:'site1',intentId:'i1',planId:'monthly1',expectedFcfa:5000,status:'matched'};
  const reconciliation={intent:quote,matches:[{status:'confirmed',provider:'mtn_momo',reference:'ref1',intentId:'i1',amountFcfa:5000,occurredAt:paid,verifiedAt:verified}],kycValid:true,held:false};
  const original={...intent,...quote,purpose:'subscription'};
  let current=original;
  const applied=new Map(),confirmed=new Map();
  let calls=0;
  const adapter={applyConfirmedCredit:async({paymentKey:key})=>{
   calls++;
   if(!applied.has(key)){
    applied.set(key,{...quote,paymentKey:key,status:'confirmed',eventId:'event1',appliedAt:now,paidUntil:'2027-01-07T12:00:00.000Z'});
    throw Error('lost reply');
   }
   return applied.get(key);
  }};
  const store={claimVerifiedCredit:async()=>({state:'verified_match',intent:current,paymentKey,reconciliation}),
   finalizeSubscription:async({result})=>{confirmed.set(result.eventKey,result);return result}};
  const run=()=>processVerifiedCredit({store,adapters:{[product]:adapter},session:'fixture',intentId:'i1',evidenceId:'e1',now});
  for(const patch of [{intentId:'other'},{product:'different'},{reference:'different'},{accountId:'site2'},{planId:'p2'},{amountFcfa:6000},{currency:'USD'},{planId:undefined}]){
   current={...original,...patch};
   assert.equal((await run()).state,'manual_review');
  }
  assert.equal(calls,0);
  current=original;
  assert.equal((await run()).state,'paid_pending_activation');
  assert.equal(confirmed.size,0);
  const success=await run();
  assert.equal(success.state,'first_activation_effective');
  assert.equal((await run()).eventKey,success.eventKey);
  assert.equal(applied.size,1);
  assert.equal(confirmed.size,1);
 });
}
test('missing lease or due cannot be confirmed by a response with missing identifiers',async()=>{
 for(const field of ['leaseId','dueId']){
  let calls=0;
  const store={claimVerifiedCredit:async()=>({state:'verified_match',intent:{...intent,[field]:undefined},paymentKey})};
  const adapters={rent:{applyConfirmedCredit:async()=>{calls++}}};
  const r=await processVerifiedCredit({store,adapters,intentId:'i1',evidenceId:'e1',now});
  assert.equal(r.state,'manual_review');
  assert.equal(calls,0);
 }
});
