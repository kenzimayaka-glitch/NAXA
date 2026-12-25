import {chromium} from 'playwright'
import assert from 'node:assert/strict'
import {deliver} from '../my-naxa/dispatch.mjs'
const browser=await chromium.launchPersistentContext('',{channel:'chromium'})
try{
 const context=browser
 await context.grantPermissions(['notifications'],{origin:'http://localhost:8111'})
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
 const info=await page.evaluate(async()=>{
  const registration=await navigator.serviceWorker.ready
  for(let i=0;i<200;i++){
  const [n]=await registration.getNotifications()
  if(!n){await new Promise(resolve=>setTimeout(resolve,50));continue}
  const result=[n.title,n.body]
  n.close()
  return result
  }
  throw Error('Push notification absent')
 })
 assert.deepEqual(info,['NAXA TV 3.1 · 123456 octets','Agenda\nGuide\nSon'])
 await deliver(db,async()=>{throw {statusCode:410}})
 assert.match(ack,/^delete/)
}finally{await browser.close()}