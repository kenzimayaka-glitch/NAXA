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
const {url}=await staff(a,'poster')
const browser=await chromium.launch({executablePath:'/usr/bin/google-chrome'})
try{
 const page=await browser.newPage({viewport:{width:360,height:640},colorScheme:'light'})
 page.setDefaultTimeout(6000)
 await page.goto(url)
 await page.waitForSelector('#create')
 await page.selectOption('#lang','en')
 await page.check('#agree');await page.check('#channel');await page.click('#join')
 await page.waitForSelector('#account')
 const card=await page.textContent('#code')
 await q('update card_qa.invite set revision=revision+1')
 await page.reload()
 await page.waitForSelector('#stop')
 assert(!await page.isVisible('#account')&&!await page.isVisible('#create'))
 await staff(b,'read',{card},409)
 await page.click('#stop');await page.waitForSelector('#stop',{state:'hidden'})
 assert.equal((await q("select granted from card_qa.choice where channel='card' order by seq desc limit 1"))[0].granted,false)
 await q('update public.ns_loyalty_programs set active=false')
 await staff(a,'read',{card},404)
 const stranger=await browser.newPage()
 await stranger.goto(url);await stranger.waitForSelector('#retry')
 assert(!await stranger.isVisible('#create'))
 await page.reload();await page.waitForSelector('#leave')
 assert.equal(await page.textContent('#leave'),'Leave program')
 await page.click('#leave');await page.click('#yes')
 await page.waitForFunction(()=>document.querySelector('#status').textContent==='Card closed')
 assert.equal((await q("select count(*) n from card_qa.choice where not granted"))[0].n,'2')
 assert.equal((await q('select count(*) n from card_qa.pass where revoked is not null'))[0].n,'1')
 console.log('PASS BRIDGE withdrawal after rule change and disabled program; EN persisted; stale read denied')
}finally{await browser.close();await db.end()}