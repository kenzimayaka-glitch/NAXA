import {randomUUID} from 'node:crypto';
import assert from 'node:assert/strict';
import {Worker, isMainThread, workerData, parentPort} from 'node:worker_threads';
import {openBookingP04Lab} from './booking-p04-lab.mjs';
import {createReservationGateway} from './reservation-gateway.mjs';
import {mkdtempSync,rmSync} from 'node:fs';
import {tmpdir} from 'node:os';
import {join} from 'node:path';

const id=n=>'00000000-0000-4000-8000-'+String(n).padStart(12,'0');
export const room={id:id(3),organizationId:id(1),siteId:id(2),roomType:'standard',inventoryStatus:'active',capacity:2};
const actor={organizationId:id(1),siteId:id(2),id:id(4),role:'reception',verified:true};
const rates=[{id:'base',roomType:'standard',from:'2027-01-01',until:'2028-01-01',priority:0,amount:15000,minNights:1,
  weekdays:[0,1,2,3,4,5,6],siteId:id(2),organizationId:id(1)}];
const input={action:'availability',roomId:id(3),organizationId:id(1),siteId:id(2),arrival:'2027-01-07',departure:'2027-01-09',guests:1};
export const make=calendar=>createReservationGateway({resolve:t=>t==='android-isolated-fixture'?actor:t==='android-other-desk'?{...actor,id:id(9)}:null,inventory:()=>({room,rates}),calendar});
const call=(handle,data,token='android-isolated-fixture')=>handle(new Request('http://localhost/api/hotel/reservation',{
 method:'POST',headers:{'content-type':'application/json',authorization:'Bearer '+token},body:JSON.stringify(data)}));
if(!isMainThread){
 const db=openBookingP04Lab({filename:workerData.filename});
 const gate=new Int32Array(workerData.gate);
 parentPort.postMessage('ready');Atomics.wait(gate,0,0,20000);
 const result=await call(make(db),workerData.body);
 parentPort.postMessage({status:result.status,data:await result.json()});db.close();
}else if(process.argv[1]===new URL(import.meta.url).pathname){
 const dir=mkdtempSync(join(tmpdir(),'suite-booking-'));
 const filename=join(dir,'suite.sqlite');
 const db=openBookingP04Lab({filename}),gateway=make(db);
 try {
   const preview=await call(gateway,input);
   assert.equal(preview.status,200);
   assert.equal((await preview.json()).baseTotal,30000);
   assert.equal((await call(gateway,{...input,siteId:id(7)})).status,403);
   assert.equal((await call(gateway,{...input,actor})).status,400);
   assert.equal((await call(gateway,input,'revoked')).status,403);
   assert.equal((await call(gateway,{...input,guests:3})).status,409);
   const confirm={...input,action:'confirm',expectedTotal:30000};
   assert.equal((await call(gateway,{...confirm,expectedTotal:50,requestId:randomUUID()})).status,409);
   assert.equal(db.inspect(id(1),id(2)).nights.length,0);
   const gate=new SharedArrayBuffer(4),control=new Int32Array(gate);
   let waiting=0;
   const results=await Promise.all([0,1].map(()=>new Promise((resolve,reject)=>{
     const body={...confirm,requestId:randomUUID()};
     const w=new Worker(new URL(import.meta.url),{workerData:{filename,gate,body}});
     w.on('message',r=>{
       if(r==='ready'){
         if(++waiting===2){Atomics.store(control,0,1);Atomics.notify(control,0);}
       }else resolve({...r,body});
     });
     w.on('error',reject);
   })));
   assert.deepEqual(results.map(r=>r.status).sort(),[200,409]);
   const winner=results.find(r=>r.status===200);
   assert.equal(winner.data.confirmed,true);
   assert.equal(winner.data.bookingId,winner.body.requestId);
   const retry=await call(gateway,winner.body);
   assert.equal((await retry.json()).replayed,true);
   assert.equal((await call(gateway,{...winner.body,guests:2})).status,409);
   assert.equal(db.inspect(id(1),id(2)).nights.length,2);
   assert.equal((await call(gateway,input)).status,409);
   assert.equal((await call(gateway,{...input,arrival:input.departure,departure:'2027-01-11'})).status,200);
   console.log('SUITE_CONCURRENCY_PASS: two independent connections, one booking, no double nights');
 } finally {db.close();rmSync(dir,{recursive:true,force:true})}
}
