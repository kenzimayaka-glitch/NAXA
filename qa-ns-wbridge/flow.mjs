import {chromium} from 'playwright-core'
import pg from 'pg'
import {randomUUID as id} from 'node:crypto'
import fs from 'node:fs'
import assert from 'node:assert/strict'
const {origin,org,site,program,actor,a,b,other,denied,sources}=JSON.parse(fs.readFileSync(process.env.RUNNER_TEMP+'/bridge.json'))
if(process.env.PGHOST!==process.env.RUNNER_TEMP||!origin.startsWith('http://127.0.0.1:'))throw Error()
const db=new pg.Client({host:process.env.PGHOST,database:'services_card_lab'})
await db.connect()
const q=async (s,p)=>(await db.query(s,p)).rows
const path=origin+'/api/services/card',app='naxa-services'
async function staff(token,action,args={},status=200){
 const r=await fetch(path,{method:'POST',headers:{authorization:'Bearer '+token,'content-type':'application/json'},body:JSON.stringify({app,org,site,program,action,...args})})
 assert.equal(r.status,status,action+' '+r.status)
 return r.json()
}
for(const key of [other,denied,id()])await staff(key,'poster',{},403)
await staff(a,'poster',{site:id()},403)
await staff(a,'poster',{org:id()},403)
const {url}=await staff(a,'poster')
const invite=url.split('#')[1]
const browser=await chromium.launch({executablePath:'/usr/bin/google-chrome'})
try{
 const page=await browser.newPage({viewport:{width:320,height:640},reducedMotion:'reduce',colorScheme:'dark'})
 page.setDefaultTimeout(6000)
 await page.route('**/*',route=>new URL(route.request().url()).origin===origin?route.continue():route.abort())
 await page.goto(url)
 await page.waitForSelector('#create')
 assert(await page.isDisabled('#join')&&!await page.isChecked('#channel'))
 assert.equal((await q('select * from card_qa.pass')).length,0)
 const guest=async(action,status=200,extra={})=>{
  const r=await page.request.post(path,{headers:{origin},data:{app,invite,action,...extra}})
  assert.equal(r.status(),status,action);return r.json()
 }
 await guest('join',400,{accept:true,revision:'1',reminders:true})
 await guest('join',400,{accept:false,revision:'2',reminders:false})
 await page.check('#agree');await page.check('#channel');await page.click('#join')
 await page.waitForSelector('#code')
 const card=await page.textContent('#code')
 assert(card&&card!==invite)
 assert(await page.locator('#qr').evaluate(img=>img.decode().then(()=>img.naturalWidth>0)))
 assert((await guest('join',200,{accept:true,revision:'2',reminders:false})).card===card)
 const stranger=await browser.newPage()
 await stranger.goto(url)
 await stranger.waitForSelector('#create')
 assert(!await stranger.isVisible('#code'))
 await page.selectOption('#lang','ar');await page.reload();await page.waitForSelector('#account')
 assert(await page.evaluate(()=>document.documentElement.dir==='rtl'&&document.documentElement.scrollWidth<=innerWidth))
 assert((await page.textContent('#code'))===card)
 const read=()=>staff(b,'read',{card})
 assert.equal((await read()).cumulative,'0')
 await page.click('#stop');await page.waitForSelector('#stop',{state:'hidden'})
 await guest('stop')
 assert.equal((await read()).reminders,false)
 const earn={card,kind:'sale',source:sources[0],confirm:true}
 await staff(a,'earn',{...earn,source:sources[7]},409)
 await staff(a,'earn',{...earn,confirm:false},400)
 await Promise.all([staff(a,'earn',earn),staff(b,'earn',earn)])
 const use={card,request:id(),cycle:'1',confirm:true}
 await Promise.all([staff(a,'redeem',use),staff(b,'redeem',use)])
 await staff(a,'redeem',{...use,request:id()},409)
 await q("select set_config('lab.actor',$1,false),set_config('lab.site',$2,false)",[actor,site])
 for(let i=0;i<2;i++){
  await q("update public.ns_payments set status='refunded' where sale_id=$1",[sources[0]])
  await q("update public.ns_sales set status='voided' where id=$1",[sources[0]])
 }
 const result=await read()
 assert.equal(result.review,'1');assert.equal(result.history.length,3)
 await page.click('#refresh');await page.waitForSelector('#history li:nth-child(3)')
 await page.click('#leave');await page.click('#no');assert(await page.isVisible('#code'))
 await page.click('#leave');await page.click('#yes');await page.waitForSelector('#account',{state:'hidden'})
 assert((await guest('leave')).closed);await staff(b,'read',{card},410)
 for(const [table,n] of Object.entries({choice:4,pass:1,use_log:1,credit:1,correction:1})){
  assert.equal((await q('select * from card_qa.'+table)).length,n,table)
 }
 console.log('PASS BRIDGE Chromium mobile AR RTL; scopes; no account; rollback and replay; 2 sessions')
}finally{await browser.close();await db.end()}