import {chromium} from 'playwright'
import assert from 'node:assert/strict'
import {deliver} from '../my-naxa/dispatch.mjs'
const browser=await chromium.launch()
try{
 const context=await browser.newContext({permissions:['notifications']})
 const page=await context.newPage()
 const client=await context.newCDPSession(page)
 let registrationId
 client.on('ServiceWorker.workerRegistrationUpdated',({registrations})=>{for(const reg of registrations)if(reg.scopeURL==='http://localhost:8111/')registrationId=reg.registrationId})
 await client.send('ServiceWorker.enable')
 await page.goto('http://localhost:8111/')
 await page.evaluate(()=>navigator.serviceWorker.ready.then(()=>true))
 assert.ok(registrationId)
 const job={code:3,lease:'test',device:'dev',subscription:{},notice:{version:'3.1',size:123456,locale:'fr',notes:{new:'Agenda',improved:'Guide',fixed:'Son'}}}
 let ack=''
 const db={query:async sql=>{if(sql.startsWith('select'))return {rows:[{task:job}]};ack=sql}}
 await deliver(db,async(_,data)=>client.send('ServiceWorker.deliverPushMessage',{origin:'http://localhost:8111',registrationId,data}))
 assert.match(ack,/^update/)
 const seen=await page.waitForFunction(async()=>{
  const [n]=await (await navigator.serviceWorker.ready).getNotifications()
  if(!n)return false
  const result=[n.title,n.body]
  n.close()
  return result
 },null,{timeout:10000,polling:25})
 const info=await seen.jsonValue()
 assert.deepEqual(info,['NAXA TV 3.1 · 123456 octets','Agenda\nGuide\nSon'])
 await deliver(db,async()=>{throw {statusCode:410}})
 assert.match(ack,/^delete/)
}finally{await browser.close()}