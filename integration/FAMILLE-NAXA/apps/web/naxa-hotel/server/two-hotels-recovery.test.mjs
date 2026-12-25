// Test-only server processes, loopback HTTP and a runner-local SQLite file.
// Existing Android recovery and the race with two different IDs are separate proofs.
import assert from 'node:assert/strict'
import {fork} from 'node:child_process'
import {once} from 'node:events'
import {mkdtempSync,rmSync} from 'node:fs'
import {createServer} from 'node:http'
import {tmpdir} from 'node:os'
import {join} from 'node:path'
import {DatabaseSync} from 'node:sqlite'
import {room} from './reservation-concurrency.test.mjs'
import {openBookingP04Lab} from './booking-p04-lab.mjs'
import {createReservationGateway} from './reservation-gateway.mjs'

const id=n=>'00000000-0000-4000-8000-'+String(n).padStart(12,'0')
const org=room.organizationId, north=room.siteId, south=id(7), reference=id(11)
const nights=['2027-04-18','2027-04-19']
const rate=site=>site===north?15000:24000
const request=(siteId,action='confirm')=>({
 action,organizationId:org,siteId,roomId:room.id,requestId:reference,
 ...(action==='confirm'?{arrival:nights[0],departure:'2027-04-20',guests:1,expectedTotal:2*rate(siteId)}:{})
})
function serverProcess(filename,hold){
 const db=openBookingP04Lab({filename})
 const inventory=({siteId})=>({
  room:{...room,siteId},
  rates:[{id:'base',roomType:room.roomType,from:'2027-01-01',until:'2028-01-01',priority:0,
   amount:rate(siteId),minNights:1,weekdays:[0,1,2,3,4,5,6],siteId,organizationId:org}]
 })
 // Both hotels deliberately reuse the room, employee and operation identifiers.
 const server=createServer(async(req,res)=>{
  try{
   const chunks=[]
   for await(const chunk of req)chunks.push(chunk)
   const raw=Buffer.concat(chunks)
   if(hold){
    process.send({step:'waiting'})
    await once(process,'message')
   }
   let lookups=0
   const resolve=token=>{
    if(!['north','south','moved','relief'].includes(token))return null
    const siteId=token==='south'||(token==='moved'&&++lookups===2)?south:north
    return {verified:true,organizationId:org,siteId,id:id(token==='relief'?9:4),role:'reception'}
   }
   const handle=createReservationGateway({resolve,inventory,calendar:db})
   const result=await handle(new Request('http://127.0.0.1'+req.url,{method:req.method,headers:req.headers,body:raw}))
   if(hold){
    // Dedicated test observer, never an HTTP reply. No reference is forwarded.
    const value=await result.json()
    process.send({step:'before_response',status:result.status,replay:value.replayed===true,confirmed:value.confirmed===true})
    return
   }
   res.writeHead(result.status,Object.fromEntries(result.headers))
   res.end(await result.text())
  }catch(e){console.error(e);process.exitCode=1;res.destroy()}
 })
 server.listen(0,'127.0.0.1',()=>process.send({step:'ready',port:server.address().port}))
 process.on('SIGTERM',()=>{server.closeAllConnections();server.close(()=>{db.close();process.exit(0)})})
}

async function run(){
 const dir=mkdtempSync(join(tmpdir(),'suite-two-sites-')),file=join(dir,'booking.sqlite')
 const children=new Set()
 async function next(p,step){
  const [msg]=await once(p,'message',{signal:AbortSignal.timeout(15000)})
  assert.equal(msg.step,step)
  return msg
 }
 async function start(mode){
  const p=fork(new URL(import.meta.url),['server',file,mode],{stdio:['ignore','inherit','inherit','ipc']})
  children.add(p)
  const {port}=await next(p,'ready')
  const call=async(token,body)=>{
   const response=await fetch('http://127.0.0.1:'+port+'/api/hotel/reservation',{
    method:'POST',headers:{'content-type':'application/json',authorization:'Bearer '+token},
    body:JSON.stringify(body),signal:AbortSignal.timeout(20000)})
   return {status:response.status,data:await response.json()}
  }
  const stop=async signal=>{
   const ended=once(p,'exit',{signal:AbortSignal.timeout(7000)})
   assert(p.kill(signal))
   const [code,cause]=await ended
   children.delete(p)
   if(signal==='SIGKILL')assert.deepEqual([code,cause],[null,signal])
   else assert.deepEqual([code,cause],[0,null])
  }
  return {p,call,stop}
 }
 function read(){
  const sql=new DatabaseSync(file,{readOnly:true})
  try{
   assert.equal(sql.prepare('PRAGMA integrity_check').get().integrity_check,'ok')
   return {
    bookings:sql.prepare('SELECT org,site,id,room,state,json_extract(body,\'$.baseTotal\') AS total FROM bookings ORDER BY site').all().map(Object.values),
    nights:sql.prepare('SELECT org,site,room,day,booking FROM nights ORDER BY site,day').all().map(Object.values)
   }
  }finally{sql.close()}
 }
 try{
  const initial=await start('serve')
  // Fail on the second occupied night, not before the transaction starts.
  const control=new DatabaseSync(file)
  try{
   control.exec("CREATE TRIGGER stop_second_night AFTER INSERT ON nights WHEN NEW.day='2027-04-19' BEGIN SELECT RAISE(ABORT,'injected interruption'); END")
   assert.equal((await initial.call('north',request(north))).status,503)
   assert.deepEqual(read(),{bookings:[],nights:[]})
   control.exec('DROP TRIGGER stop_second_night')
  }finally{control.close()}
  await initial.stop('SIGTERM')
  console.log('SUITE_PARTIAL_NIGHT_ROLLBACK_PASS: 503, zero bookings, zero nights')
  const inputs=[['north',north],['north',north],['south',south]]
  const desks=await Promise.all(inputs.map(()=>start('hold')))
  const waiting=desks.map(d=>next(d.p,'waiting'))
  const calls=desks.map((d,i)=>d.call(inputs[i][0],request(inputs[i][1])).then(
   ()=>({received:true}),e=>({received:false,reason:e.cause?.code})))
  await Promise.all(waiting)
  const observed=desks.map(d=>next(d.p,'before_response'))
  for(const {p} of desks)p.send('go')
  const committed=await Promise.all(observed)
  for(const c of committed){assert.equal(c.status,200);assert.equal(c.confirmed,true)}
  assert.deepEqual(committed.slice(0,2).map(c=>c.replay).sort(),[false,true])
  assert.equal(committed[2].replay,false)
  const pids=desks.map(d=>d.p.pid)
  assert.equal(new Set(pids).size,3)
  await Promise.all(desks.map(d=>d.stop('SIGKILL')))
  for(const c of await Promise.all(calls)){
   assert.equal(c.received,false)
   assert.ok(['UND_ERR_SOCKET','ECONNRESET'].includes(c.reason),c.reason)
  }
  const expected={
   bookings:[north,south].map(site=>[org,site,reference,room.id,'confirmed',2*rate(site)]),
   nights:[north,south].flatMap(site=>nights.map(day=>[org,site,room.id,day,reference]))
  }
  assert.deepEqual(read(),expected)
  console.log('SUITE_SERVER_KILL_PASS: 3 overlapping HTTP calls, 1 concurrent replay, 3 SIGKILL before any reply, pids',pids)
  const fresh=await start('serve')
  assert(!pids.includes(fresh.p.pid))
  for(const [site,token,other] of [[north,'north','south'],[south,'south','north']]){
   for(const action of ['confirm','receipts']){
    const denied=await fresh.call(other,request(site,action))
    assert.deepEqual(denied,{status:403,data:{}})
   }
   const {status,data}=await fresh.call(token,request(site,'receipts'))
   assert.equal(status,200)
   assert.deepEqual(data,{organizationId:org,siteId:site,roomId:room.id,receipts:[{
    bookingId:reference,arrival:nights[0],departure:'2027-04-20',guests:1,confirmed:true,
    baseTotal:2*rate(site),taxesIncluded:false}]})
   const replay=await fresh.call(token,request(site))
   assert.equal(replay.status,200);assert.equal(replay.data.bookingId,reference)
   assert.equal(replay.data.replayed,true);assert.equal(replay.data.siteId,site)
   assert.equal(replay.data.baseTotal,2*rate(site))
  }
  assert.deepEqual(await fresh.call('moved',request(north,'receipts')),{status:403,data:{}})
  assert.equal((await fresh.call('relief',request(north))).status,409)
  assert.equal((await fresh.call('north',{...request(north),expectedTotal:2*rate(south)})).status,409)
  assert.deepEqual(read(),expected)
  await fresh.stop('SIGTERM')
  assert.deepEqual(read(),expected)
  console.log('SUITE_TWO_HOTELS_RECOVERY_PASS: fresh pid',fresh.p.pid,'same room and request IDs, 30000 and 48000 XAF, 2 bookings, 4 nights, cross-site reads and confirms rejected, reassignment denied')
 }finally{
  for(const p of children)p.kill('SIGKILL')
  rmSync(dir,{force:true,recursive:true})
 }
}
if(process.argv[2]==='server')serverProcess(process.argv[3],process.argv[4]==='hold')
else await run()
