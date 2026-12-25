import {test} from 'node:test'
import assert from 'node:assert/strict'
import {readFileSync} from 'node:fs'
import {stripTypeScriptTypes,createRequire} from 'node:module'
const {chromium}=createRequire(import.meta.url)(process.env.RUNNER_TEMP+'/qa-browser/node_modules/playwright-core')
const source=stripTypeScriptTypes(readFileSync('integration/FAMILLE-NAXA/apps/web/cotiz/src/offline.ts','utf8'))
const id=n=>'0000000a-0000-4000-8000-'+String(n).padStart(12,'0')
const payload={group_id:id(1),cycle_id:id(2),amount_xaf:300,method:'mtn_momo',reference:'DEMO-10',
 allocations:[{obligation_id:id(3),amount_xaf:100},{obligation_id:id(4),amount_xaf:200}]}
test('grouped allocation rejects duplicate UUIDs and unexpected nested data before saving',async()=>{
 const {validateDraftScope}=await import('data:text/javascript,'+encodeURIComponent(source))
 const validate=p=>validateDraftScope('member','device',id(1),'b2_declare_grouped',p)
 validate(payload)
 for(const patch of [{obligation_id:id(3).toUpperCase()},{obligation_id:[id(4)]},{method:'bank'},{amount_xaf:199}]){
  const data=structuredClone(payload)
  Object.assign(data.allocations[1],patch)
  assert.throws(()=>validate(data),/scope/)
 }
})
test('persisted grouped draft survives a closed tab, incomplete receipt and session change',async t=>{
 const browser=await chromium.launch({executablePath:process.env.CHROME_BIN})
 t.after(()=>browser.close())
 const context=await browser.newContext()
 await context.route('**/*',route=>route.request().url()==='https://cotiz.invalid/offline.js'
  ?route.fulfill({contentType:'text/javascript',body:source})
  :route.fulfill({contentType:'text/html',body:'<p>Fixture</p>'}))
 async function open(){
  const page=await context.newPage()
  await page.goto('https://cotiz.invalid/')
  await page.evaluate(async()=>{window.app=await import('/offline.js')})
  return page
 }
 const first=await open()
 const key=await first.evaluate(async p=>{
  const pending=app.saveDraft('member','device',p.group_id,'b2_declare_grouped',p)
  p.allocations[0].amount_xaf=299
  const id=await pending
  void app.syncDrafts('member','device',async(a,p,id)=>{
   window.submission={a,p,id}
   return new Promise(()=>{})
  })
  return id
 },payload)
 await first.waitForFunction(()=>!!window.submission)
 assert.deepEqual(await first.evaluate(()=>window.submission),{a:'b2_declare_grouped',p:payload,id:key})
 await first.close()
 const resumed=await open()
 const check=await resumed.evaluate(async receiptId=>{
  const rows=async(m='member',d='device')=>(await app.listDrafts(m,d)).map(x=>[x.id,x.state])
  const hidden=[await rows('other'),await rows('member','other')]
  const snapshots=[await rows()]
  const attempts=[]
  let active=true
  for(const receipt of [{state:'acknowledged'},{state:'acknowledged',id:'malformed'},{state:'acknowledged',id:receiptId}]){
   await app.syncDrafts('member','device',async(a,p,id)=>{
    attempts.push(id)
    if(receipt.id===receiptId)active=false
    return receipt
   },()=>active)
   snapshots.push(await rows())
  }
  const sent=[]
  const retry=()=>app.syncDrafts('member','device',async(a,p,id)=>{
   sent.push({a,p,id})
   return {state:'acknowledged',id:receiptId}
  })
  const counts=await Promise.all([retry(),retry()])
  return {hidden,snapshots,attempts,counts,sent,final:await rows()}
 },id(7))
 assert.deepEqual(check.hidden,[[],[]])
 assert.deepEqual(check.attempts,[key,key,key])
 assert.deepEqual(check.snapshots,Array(4).fill([[key,'pending']]))
 assert.deepEqual(check.counts,[1,1])
 assert.deepEqual(check.sent,[{a:'b2_declare_grouped',p:payload,id:key}])
 assert.deepEqual(check.final,[])
})
