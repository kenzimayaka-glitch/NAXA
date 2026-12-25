import {chromium} from 'playwright'
import assert from 'node:assert/strict'
import {deliver} from '../my-naxa/dispatch.mjs'
const browser=await chromium.launchPersistentContext('',{channel:'chromium'})
try{
 const context=browser
 await context.grantPermissions(['notifications'],{origin:'http://localhost:8111'})
 const page=await context.newPage()
 await page.goto('http://localhost:8111/')
 await page.evaluate(()=>navigator.serviceWorker.ready.then(()=>true))
 const worker=context.serviceWorkers()[0]
 assert.ok(worker)
 assert.equal(await worker.evaluate(()=>Notification.permission),'granted')
 const job={code:3,lease:'test',device:'dev',subscription:{},notice:{version:'3.1',size:123456,locale:'fr',notes:{new:'Agenda',improved:'Guide',fixed:'Son'}}}
 let ack=''
 const db={query:async sql=>{if(sql.startsWith('select'))return {rows:[{task:job,active:true}]};ack=sql}}
 const info=await worker.evaluate(async data=>{
  const native=self.registration.showNotification.bind(self.registration)
  let result
  self.registration.showNotification=async(title,options)=>{
   await native(title,options)
   const [notice]=await self.registration.getNotifications({tag:options.tag})
   if(!notice)throw Error('Notification introuvable après showNotification')
   result=[notice.title,notice.body]
   notice.close()
  }
  try{
   const event=new PushEvent('push',{data})
   const tasks=[]
   event.waitUntil=p=>tasks.push(p)
   self.dispatchEvent(event)
   await Promise.all(tasks)
   return result
  }finally{self.registration.showNotification=native}
 },await (async()=>{
  let payload
  await deliver(db,async(_,data)=>{payload=data})
  assert.match(ack,/^update/)
  return payload
 })())
 assert.deepEqual(info,['NAXA TV 3.1 · 123456 octets','Agenda\nGuide\nSon'])
 await deliver(db,async()=>{throw {statusCode:410}})
 assert.match(ack,/^delete/)
}finally{await browser.close()}