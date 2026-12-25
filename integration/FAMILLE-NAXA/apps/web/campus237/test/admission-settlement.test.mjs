import test from 'node:test';
import assert from 'node:assert/strict';
import {openSchoolPaymentLab} from '../server/payment-local-repository.mjs';
import {reconcileSchoolPayment} from '../server/payment-transaction.mjs';
import {openEnrolmentP04Lab} from '../server/enrolment-p04-lab.mjs';

const command={id:'payment',schoolId:'north',studentId:'pupil',yearId:'26',claimId:'claim',expectedVersion:1};
const claim={id:'claim',schoolId:'north',studentId:'pupil',yearId:'26',feeId:'fee',feeStatementId:'statement',
 provider:'Minesecpay',transactionRef:'settlement',beneficiaryRef:'school-account',amountXaf:500};
const proof={source:'authoritative_channel',settlementConfirmed:true,settlementId:'settlement',
 paymentId:'payment',receiptRef:'lab-receipt:payment',amountXaf:500};
function ledger(t,override={}){
 const authorized={authorized:true,actor:{schoolId:'north',id:'accountant',role:'accountant',deviceId:'desk'}};
 const db=openSchoolPaymentLab(':memory:',{authorize:async()=>authorized,clock:()=>100});
 t.after(()=>db.close());
 db.seedFee({id:'fee',schoolId:'north',studentId:'pupil',yearId:'26',outstanding:500,version:1});
 db.seedContext(command,{claim,source:{...claim,status:'settled',kind:'official_statement',verified:true,evidenceRef:'provider-statement',...override}});
 return db;
}
function admission(t,read){
 const schoolId='north',recordId='entry',actor=role=>({id:'staff',schoolId,verified:true,role});
 let data,version=0;
 const db=openEnrolmentP04Lab({filename:':memory:',clock:()=>100,
  resolveIdentity:()=>({verified:true,conflict:false,schoolId,studentId:'pupil',transferRequired:true}),
  resolveProof:({proofRef})=>({...data,verified:true,schoolId,recordId,reference:proofRef}),resolveSettlement:read});
 t.after(()=>db.close());
 assert.equal(db.open({schoolId,recordId,yearId:'26',identityRef:'id',actor:actor('admissions')}).status,'committed');
 function change(action,role='admissions',evidence={}){
  data=evidence;
  const result=db.transition({schoolId,recordId,actor:actor(role),event:{action,expectedVersion:version,id:'event'+version,proofRef:'ref'+version}});
  if(result.status==='committed')version++;
  return result;
 }
 assert.equal(change('open').state,'ENR-01');
 return change;
}
const ocr={reviewed:true,reviewerId:'staff',schoolId:'north',recordId:'entry',studentId:'pupil',sourceRef:'scan',conflict:false};
function prepare(t,read){
 const move=admission(t,read);
 assert.equal(move('complete_identity','admissions',{requiredFieldsComplete:true,ocr}).state,'ENR-03');
 assert.equal(move('resolve_identity').reason,'OFFICIAL_TRANSFER_REQUIRED');
 assert.equal(move('official_pending').state,'ENR-04');
 assert.equal(move('resolve_official','director',{officialRequired:true,duplicateResolved:true,officialTransferVerified:true,officialReference:'approved'}).state,'ENR-05');
 assert.equal(move('admit','director',{classId:'class',capacityVerified:true,feeStatementId:'statement'}).state,'ENR-06');
 assert.equal(move('declare_payment','admissions',{provider:'Minesecpay'}).state,'ENR-07');
 assert.equal(move('review_payment','finance').state,'ENR-08');
 return move;
}
test('OCR review belongs to the current school, record and pupil',t=>{
 const move=admission(t);
 for(const override of [{reviewed:false},{conflict:true},{schoolId:'south'},{studentId:'other'},{recordId:'other'},{reviewerId:''}]){
  assert.equal(move('complete_identity','admissions',{requiredFieldsComplete:true,ocr:{...ocr,...override}}).reason,'OCR_REVIEW_REQUIRED');
 }
 assert.equal(move('complete_identity','admissions',{requiredFieldsComplete:true,ocr}).state,'ENR-03');
});
test('provider, OCR-only extract and another bill are rejected before allocation',async t=>{
 for(const override of [{provider:'other'},{extractionOnly:true},{feeStatementId:'other'}]){
  const repository=ledger(t,override);
  assert.equal((await reconcileSchoolPayment({command,repository})).reason,'PROVIDER_STATEMENT_REQUIRED');
  assert.equal(repository.readReceipt(command),null);assert.equal(repository.readFee('north','fee').outstanding,500);
 }
});
test('admission, official transfer and unique reconciled receipt permit final enrolment',async t=>{
 const repository=ledger(t);
 const move=prepare(t,({schoolId,paymentId})=>repository.readReceipt({schoolId,id:paymentId}));
 assert.equal(move('confirm_payment','finance',proof).reason,'SETTLEMENT_RECEIPT_MISMATCH');
 const first=await reconcileSchoolPayment({command,repository});
 assert.equal(first.status,'committed');
 const again=await reconcileSchoolPayment({command,repository});
 assert.equal(again.replayed,true);assert.equal(again.receiptRef,first.receiptRef);
 assert.equal(move('confirm_payment','finance',proof).state,'ENR-09');
 assert.equal(move('confirm_enrolment','director',{conditionsSatisfied:true,settlementId:'other'}).reason,'SETTLEMENT_MISMATCH');
 assert.equal(move('confirm_enrolment','director',{conditionsSatisfied:true,settlementId:'settlement'}).state,'ENR-10');
});
test('no provider downgrade or mismatched receipt accepted at admission',async t=>{
 const repository=ledger(t);await reconcileSchoolPayment({command,repository});
 const valid=repository.readReceipt(command);let value;
 const move=prepare(t,()=>value);
 for(const override of [{schoolId:'south'},{studentId:'other'},{yearId:'25'},{feeStatementId:'wrong'},{amountXaf:501},
  {paymentId:'other'},{receiptRef:'other'},{currency:'USD'},{dueAfter:100},{transactionRef:'wrong'},{status:'pending'}]){
  value={...valid,...override};
  assert.equal(move('confirm_payment','finance',{...proof,provider:'manual'}).reason,'SETTLEMENT_RECEIPT_MISMATCH');
 }
 value=valid;assert.equal(move('confirm_payment','finance',proof).state,'ENR-09');
});
test('ledger outage never advances the admission',t=>{
 const move=prepare(t,()=>{throw Error('offline')});
 assert.equal(move('confirm_payment','finance',proof).reason,'SETTLEMENT_READ_REQUIRED');
});
