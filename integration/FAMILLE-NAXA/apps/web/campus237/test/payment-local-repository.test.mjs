import test from 'node:test';import assert from 'node:assert/strict';
import {mkdtempSync,rmSync} from 'node:fs';import {tmpdir} from 'node:os';import {join} from 'node:path';
import {openSchoolPaymentLab} from '../server/payment-local-repository.mjs';import {reconcileSchoolPayment} from '../server/payment-transaction.mjs';
const command={id:'p',schoolId:'s',studentId:'st',yearId:'y',claimId:'cl',expectedVersion:1},claim={id:'cl',schoolId:'s',studentId:'st',yearId:'y',feeId:'f',beneficiaryRef:'b',transactionRef:'t',amountXaf:500},actor={id:'a',deviceId:'d',schoolId:'s',role:'accountant'};
const context={claim,source:{...claim,status:'settled',kind:'official_statement',verified:true,evidenceRef:'statement'},recipients:[{recipient:{id:'parent',status:'active'},grant:{parentId:'parent',schoolId:'s',studentId:'st',active:true,permissions:['receipt'],expiresAt:200}}]};
const options={authorize:async()=>({authorized:true,actor}),clock:()=>100};
function seed(db){db.seedFee({id:'f',schoolId:'s',studentId:'st',yearId:'y',outstanding:1000,version:1});db.seedContext(command,context)}
test('payment receipt and notification persist across reopen and replay',async()=>{const dir=mkdtempSync(join(tmpdir(),'duo-pay-'));let db=openSchoolPaymentLab(join(dir,'lab.db'),options);try{seed(db);assert.equal((await reconcileSchoolPayment({command,repository:db})).status,'committed');db.close();db=openSchoolPaymentLab(join(dir,'lab.db'),options);assert.equal(db.readFee('s','f').outstanding,500);assert.equal(db.readReceipt(command).dueAfter,500);assert.equal(db.readNotices(command).length,1);assert.equal((await reconcileSchoolPayment({command,repository:db})).replayed,true);assert.equal(db.readNotices(command).length,1)}finally{db.close();rmSync(dir,{recursive:true,force:true})}});
test('fee receipt and outbox roll back together',async()=>{const db=openSchoolPaymentLab(':memory:',{...options,failAfterFeeWrite:true});try{seed(db);await assert.rejects(reconcileSchoolPayment({command,repository:db}),/SYNTHETIC_ROLLBACK/);assert.equal(db.readFee('s','f').outstanding,1000);assert.equal(db.readReceipt(command),null);assert.deepEqual(db.readNotices(command),[])}finally{db.close()}});
test('different command cannot reuse settled provider reference',async()=>{const db=openSchoolPaymentLab(':memory:',options);try{seed(db);await reconcileSchoolPayment({command,repository:db});const c={...command,id:'second',expectedVersion:2};db.seedContext(c,context);assert.equal((await reconcileSchoolPayment({command:c,repository:db})).reason,'SCOPE_OR_DUPLICATE');assert.equal(db.readFee('s','f').outstanding,500)}finally{db.close()}});
test('unauthorized parent never gets notice',async()=>{const db=openSchoolPaymentLab(':memory:',options);try{db.seedFee({id:'f',schoolId:'s',studentId:'st',yearId:'y',outstanding:1000,version:1});db.seedContext(command,{...context,recipients:[{...context.recipients[0],grant:{...context.recipients[0].grant,active:false}}]});assert.equal((await reconcileSchoolPayment({command,repository:db})).status,'committed');assert.equal(db.readNotices(command).length,0)}finally{db.close()}});

test('withdrawn accounting mandate rolls back fee, receipt and notice and also blocks a late replay',async t=>{
 const current={...actor};let count=0,withdraw=true;
 const db=openSchoolPaymentLab(':memory:',{...options,authorize:async()=>{
  count++;if(withdraw&&count===2)current.role='teacher';
  return {authorized:true,actor:current};
 }});
 t.after(()=>db.close());seed(db);
 const submit=()=>reconcileSchoolPayment({command,repository:db});
 assert.equal((await submit()).reason,'SCOPE_REQUIRED');
 assert.equal(db.readFee('s','f').outstanding,1000);
 assert.equal(db.readReceipt(command),null);assert.equal(db.readNotices(command).length,0);
 current.role='accountant';withdraw=false;
 assert.equal((await submit()).status,'committed');
 count=0;withdraw=true;
 assert.deepEqual(await submit(),{status:'review_required',reason:'SCOPE_REQUIRED'});
 current.role='accountant';withdraw=false;
 assert.equal((await submit()).replayed,true);
 assert.equal(db.readFee('s','f').outstanding,500);assert.equal(db.readNotices(command).length,1);
});
