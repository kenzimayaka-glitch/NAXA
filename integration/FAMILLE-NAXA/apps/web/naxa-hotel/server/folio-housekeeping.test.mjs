// Synthetic post-check-in journey. No fiscal or payment service is called.
import assert from 'node:assert/strict';
import {mkdtempSync,rmSync} from 'node:fs';
import {join} from 'node:path';
import {tmpdir} from 'node:os';
import {DatabaseSync} from 'node:sqlite';
import {openFolioP04Lab} from './folio-p04-lab.mjs';
import {commercialDocument} from '../src/commercial-document.mjs';
import {hotelPermission} from './hotel-permissions-p04.mjs';

const dir=mkdtempSync(join(tmpdir(),'desk-cash-'));
const filename=join(dir,'reception.sqlite');
const lab=failBeforeOutbox=>openFolioP04Lab({filename,resolveContext:()=>null,failBeforeOutbox,cashControl:true});
const scope={organizationId:'org',siteId:'north'};
const stay={...scope,id:'stay-1',customerRef:'guest-1',status:'open',roomId:'101',version:1};
const room={...scope,id:'101',status:'occupied',version:2,assignedHousekeeperId:'worker'};
const actor={...scope,verified:true,id:'desk-manager',role:'manager'};
const key={...scope,stayId:stay.id,status:'returned'};
const session={...scope,id:'cashier',businessDate:'2027-04-06',state:'open',version:0};
const opening={...scope,status:'confirmed',ref:'o',verified:true,amountXaf:0,sessionId:session.id,businessDate:session.businessDate};
const document={...scope,kind:'invoice',id:'draft-1',date:session.businessDate,customerRef:stay.customerRef,
  stayId:stay.id,status:'draft',version:1,approvalRef:'example',sourceVerified:true,
  lines:[{id:'rooms',descriptionRef:'room-night',quantity:2,unitPriceXaf:15000,taxCode:'synthetic',priceVerified:true}]};
const policy={...scope,status:'approved',version:'fixture',from:'2027-01-01',until:'2027-12-31',rounding:'per_line_half_up',
  professionalApprovalRef:'synthetic-only',taxCodes:[{id:'synthetic',rateBps:500}]};
const invoice={stay,actor,document,policy,now:1};
const proof=(kind,amount,commandId)=>({...scope,kind,amount,commandId,stayId:stay.id,verified:true,
  method:kind==='payment'?'cash':'none',sessionId:session.id,businessDate:session.businessDate,
  expectedSessionVersion:0,reference:'ref-'+commandId});
const charge=proof('charge',31500,'fee');
const payment=proof('payment',31500,'payment');
const post=p=>({stay,actor,command:{id:p.commandId},proof:p});
const view={...scope,roomId:room.id,stayId:stay.id,actor};
const checkout={...view,event:{action:'checkout',id:'checkout-1',expectedVersion:1,roomVersion:2},key};
const cleaner={...scope,id:'worker',verified:true,role:'housekeeping'};
const clean={...scope,actor:cleaner,roomId:room.id,event:{id:'clean-1',action:'clean',expectedVersion:3}};
let db=lab(false);
try {
  assert.equal(hotelPermission({actor:{verified:true,id:'a',role:'manager'},row:{},action:'rate.write'}),false);
  assert.equal((await db.seedReception({stay,room})).status,'committed');
  assert.equal((await db.openCashSession({session,actor,opening})).status,'committed');
  const quote=commercialDocument(invoice);
  assert.deepEqual([quote.subtotalXaf,quote.taxXaf,quote.totalXaf],[30000,1500,31500]);
  assert.equal((await db.postCash({...post(charge),actor:{...actor,siteId:'other'}})).status,'rejected');
  assert.equal((await db.postCash(post(charge))).status,'committed');
  assert.equal((await db.checkout({...checkout,settlements:[{...payment,amount:31499}]})).status,'rejected');
  assert.equal(db.balance(stay).payments,0);
  db.close(); db=lab(true);
  await assert.rejects(db.postCash(post(payment)),/INJECTED_OUTBOX_FAILURE/);
  db.close(); db=lab(false);
  assert.equal(db.balance(stay).payments,0);
  const submitted=await Promise.all([db.postCash(post(payment)),db.postCash(post(payment))]);
  assert.deepEqual(submitted.map(x=>x.replayed),[false,true]);
  assert.equal(db.balance(stay).balance,0);
  assert.equal((await db.postCash(post({...payment,commandId:'other'}))).reason,'REFERENCE_COLLISION');
  assert.equal((await db.postCash({...post(payment),actor:{...actor,id:'other'}})).reason,'REFERENCE_COLLISION');
  assert.equal((await db.postCash(post({...payment,reason:'other'}))).reason,'REFERENCE_COLLISION');
  assert.equal(db.receptionView({...view,roomId:'102'}).reason,'STAY_ROOM_MISMATCH');
  assert.equal((await db.issueLabInvoice({...invoice,policy:{...policy,until:'2027-03-01'}})).status,'rejected');
  const forged={...invoice,stay:{...stay,customerRef:'other'},document:{...document,customerRef:'other'}};
  assert.equal((await db.issueLabInvoice(forged)).status,'rejected');
  const result=await db.issueLabInvoice(invoice);
  assert.equal(result.status,'committed');assert.equal(result.officialInvoiceIssued,false);
  assert.equal((await db.issueLabInvoice(invoice)).status,'rejected');
  assert.equal((await db.checkout(checkout)).roomStatus,'vacant_dirty');
  db.close(); db=lab(false);
  assert.equal((await db.checkout(checkout)).replayed,true);
  assert.equal(db.receptionView({...view,actor:{...actor,siteId:'other'}}).status,'rejected');
  assert.equal(db.receptionView(view).stay.status,'closed');
  for(const who of [{...cleaner,id:'unassigned'},{...cleaner,siteId:'other'},{...cleaner,verified:false}]){
    assert.equal((await db.completeRoomTask({...clean,actor:who})).status,'rejected');
  }
  db.close();db=lab(true);
  await assert.rejects(db.completeRoomTask(clean),/INJECTED_OUTBOX_FAILURE/);
  db.close();db=lab(false);
  assert.equal(db.receptionView(view).room.status,'vacant_dirty');
  assert.equal((await db.completeRoomTask(clean)).roomStatus,'vacant_clean');
  assert.equal((await db.completeRoomTask(clean)).replayed,true);
  const inspect={...clean,event:{id:'check-1',action:'inspect',expectedVersion:4}};
  assert.equal((await db.completeRoomTask(inspect)).status,'rejected');
  assert.equal((await db.completeRoomTask({...inspect,actor})).roomStatus,'inspected');
  const snapshot={...scope,siteName:'Hotel north',date:session.businessDate,status:'verified',asOf:90,
    arrivals:0,departures:1,sellableRooms:1,occupiedRooms:0,priorityCleaning:0,openFaults:0,unpaidXaf:0};
  const count={...opening,ref:'count',status:'verified',amountXaf:31500};
  const close={...scope,actor,count,businessDate:session.businessDate,snapshot,exceptions:[],expectedVersion:0,at:100,maxAgeMs:20};
  assert.equal((await db.closeCashSession({...close,count:{...count,amountXaf:31499}})).difference,-1);
  assert.equal((await db.closeCashSession({...close,exceptions:['outstanding']})).status,'review_required');
  const wrongHotel={...close,snapshot:{...snapshot,siteId:'south'}};
  assert.equal((await db.closeCashSession(wrongHotel)).reason,'REPORT_REVIEW');
  const live={...actor};
  const inFlight=db.closeCashSession({...close,actor:live});live.verified=false;
  assert.equal((await inFlight).reason,'SCOPE_OR_COUNT');
  db.close();db=lab(true);
  await assert.rejects(db.closeCashSession(close),/INJECTED_OUTBOX_FAILURE/);
  db.close();db=lab(false);
  const reports=await Promise.all([db.closeCashSession(close),db.closeCashSession(close)]);
  assert.deepEqual(reports.map(r=>r.status),['committed','rejected']);
  assert.equal(reports[0].expectedCash,31500);assert.equal(reports[0].movementCount,1);
  const report={...scope,actor:{...actor,siteIds:['north']},businessDate:session.businessDate};
  assert.equal(db.exportCashReport({...report,siteId:'south',format:'pdf'}).reason,'SCOPE');
  db.close();db=lab(false);
  for(const format of ['pdf','xlsx']){
   const exportResult=db.exportCashReport({...report,format});
   assert.equal(exportResult.status,'available');assert.equal(exportResult.containsGuestDetails,false);
   assert.ok(exportResult.bytes.length>100);
  }
  console.log('SUITE_CLOSURE_PASS · cash discrepancy, grant, rollback, two attempts, PDF and XLSX');
  const sql=new DatabaseSync(filename,{readOnly:true});
  for(const [table,count] of [['cash_reports',1],['cash_movements',1],['folio',2],['checkout_events',1],['invoices',1],['folio_outbox',5]]){
    assert.equal(sql.prepare('SELECT count(*) AS n FROM '+table).get().n,count);
  }
  assert.equal(JSON.parse(sql.prepare('SELECT body FROM reception_rooms').get().body).status,'inspected');
  sql.close();
  console.log('SUITE_LAB_PASS tax fixture, rollback, one cash movement, one test invoice, one checkout, assigned clean and inspection');
} finally {db.close();rmSync(dir,{force:true,recursive:true})}
