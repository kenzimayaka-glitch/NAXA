const {chromium,webkit}=require('playwright'),assert=require('node:assert/strict')
const host='http://localhost:8200/'
const password='Btp!Local-Test-7248'
let step='BOOT'
async function test(engine,size,dark,english,reduce) {
 let server
 const host=engine===webkit?'http://127.0.0.1:'+(size[0]+8300)+'/':'http://localhost:8200/'
 if(engine===webkit){
  const types={html:'text/html',png:'image/png',css:'text/css',svg:'image/svg+xml',webmanifest:'application/manifest+json',js:'application/javascript'}
  server=require('http').createServer((req,res)=>{
   const file=req.url==='/'?'index.html':req.url.slice(1)
   if(!/^[a-z0-9.-]+$/.test(file)||!require('fs').existsSync('web/'+file)){res.writeHead(404);res.end();return}
   res.writeHead(200,{'Content-Type':types[file.split('.').pop()],'Cache-Control':'no-store'})
   res.end(require('fs').readFileSync('web/'+file))
  })
  await new Promise(ok=>server.listen(size[0]+8300,'127.0.0.1',ok))
 }
 const browser=await engine.launch({headless:true})
 const context=await browser.newContext({viewport:{width:size[0],height:size[1]},locale:english?'en-US':'fr-FR',colorScheme:dark?'dark':'light',reducedMotion:reduce?'reduce':'no-preference'})
 let p=await context.newPage()
 p.setDefaultTimeout(6500)
 const errors=[], external=[]
 p.on('pageerror',e=>errors.push([e.name,e.message.slice(0,90)]))
 p.on('request',r=>{if(r.url().startsWith('http')&&!r.url().startsWith(host))external.push(r.resourceType())})
 const l=s=>p.locator(s), click=async s=>{await l(s).click()}, fill=async(s,v)=>l(s).fill(v), tab=t=>click('[data-tab='+t+']')
 const check=async name=>{
  await p.waitForTimeout(220)
  const over=await p.evaluate(()=>document.documentElement.scrollWidth-innerWidth)
  assert(over<=1,'OVERFLOW '+name+' '+over)
 }
 try{
  step='ENTRY'
  await p.goto(host)
  await l('#enter').waitFor()
  if(await p.locator('html').getAttribute('lang')!==(english?'en':'fr'))await click('#lang')
  await check('ENTRY')
  step='TERMS'
  await click('#terms')
  await l('#sheet').waitFor()
  await check('SHEET')
  await click('#close')
  await l('#pass').waitFor()
  step='VAULT'
  await fill('#pass',password)
  await click('#enter')
  await l('#newSite').waitFor()
  await p.evaluate(()=>navigator.serviceWorker.ready.then(()=>true))
  assert.equal(await l('nav [data-tab]').count(),5)
  await check('EMPTY')
  step='PROJECT'
  await click('#newSite')
  const post=async v=>{for(let [k,val] of Object.entries(v))await fill('#sheet [name='+k+']',val);await click('#save')}
  await post({name:'Atelier Lac QA',budget:'2550000',start:'2026-01-02',end:'2028-01-02'})
  await l('#sheet').waitFor({state:'hidden'})
  for(let t of ['home','sites','field','resources','space']){step='TAB_'+t;await tab(t);await check(t)}
  step='EXPENSE'
  await click('#expense')
  const exp={label:'Sable calibre QA',amount:'170500',ref:'BON-QA-01'}
  await post(exp)
  await l('#sheet').waitFor({state:'hidden'})
  step='DUPLICATE'
  await click('#expense')
  await post(exp)
  await l('#error').waitFor()
  assert((await l('#error').innerText()).length>4)
  await click('#close')
  step='FIELD'
  await tab('field')
  await click('#journal')
  await post({label:'Coffrage test QA',crew:'4',hours:'6'})
  await l('#sheet').waitFor({state:'hidden'})
  if(size[0]===412 || size[0]===1024){
   step='DQE'
   await tab('sites')
   await click('#measure')
   await post({label:'Semelle QA',qty:'4.5',price:'1000',ref:'PLAN-7'})
   await l('#sheet').waitFor({state:'hidden'})
   assert((await l('body').innerText()).replace(/[,\s]/g,'').includes('4500'))
   step='PLANNING'
   await click('#task')
   await post({label:'Cure QA',start:'2027-01-01',end:'2027-02-03'})
   await l('#sheet').waitFor({state:'hidden'})
   step='STOCK'
   await tab('resources')
   await click('#stock')
   await post({label:'Barre QA',qty:'8',ref:'BON-STOCK-1'})
   await l('#sheet').waitFor({state:'hidden'})
   await click('#stock')
   await l('[name=flow]').selectOption('out')
   await post({label:'Barre QA',qty:'10',ref:'BON-STOCK-2'})
   await l('#error').waitFor()
   assert((await l('#error').innerText()).length>5)
   await click('#close')
   step='REPORT'
   await tab('space')
   await click('#report')
   assert((await l('#sheet').innerText()).includes('Semelle QA'))
   await click('#close')
   step='BACKUP'
   const down=p.waitForEvent('download')
   await click('#export')
   const path=await (await down).path()
   const raw=require('node:fs').readFileSync(path,'utf-8')
   assert(!raw.includes(exp.label))
   const second=await browser.newContext()
   const page=await second.newPage()
   page.setDefaultTimeout(7000)
   await page.goto(host)
   await page.click('details summary')
   await page.locator('#backup').setInputFiles({name:'backup.json',mimeType:'application/json',buffer:Buffer.from(raw)})
   await page.fill('#pass',password)
   await page.click('#enter')
   await page.locator('nav [data-tab=space]').click()
   assert((await page.locator('body').innerText()).includes(exp.label))
   await second.close()
   console.log('BTP_BACKUP_OK',engine.name(),size.join('x'))
  }
  await tab('home')
  await check('POPULATED')
  if(size[0]===412||size[0]===1366)await p.screenshot({path:'BTP-'+size[0]+'.png',fullPage:false,animations:'disabled'})
  await click('#theme')
  await check('THEME')
  step='SECURITY'
  const storage=await p.evaluate(()=>JSON.stringify([localStorage,sessionStorage]))
  for(let key of [password,exp.label,exp.ref,'Atelier Lac QA','Coffrage test QA'])assert(!storage.includes(key))
  await click('#lock')
  await l('#pass').waitFor()
  await fill('#pass','Definitely-Wrong-742!')
  await click('#enter')
  await p.waitForTimeout(1000)
  assert(await l('#pass').isVisible())
  assert(!((await l('body').innerText()).includes('Atelier Lac QA')))
  step='OFFLINE'
  await p.waitForFunction(()=>navigator.serviceWorker.controller!=null)
  if(server){
   await new Promise(resolve=>{server.close(resolve);server.closeAllConnections()})
   assert(await fetch(host).then(()=>false,()=>true))
   console.log('BTP_SERVER_STOPPED',engine.name(),size[0])
  }else await context.setOffline(true)
  if(server){
   const original=p
   assert(await original.evaluate(async()=>!!(await caches.match(location.href))))
   p=await context.newPage()
   p.on('pageerror',e=>errors.push(e.name))
   p.on('requestfailed',r=>console.log("BTP_FAIL_REQUEST",r.resourceType(),r.failure().errorText.slice(0,65)))
   p.on('response',r=>console.log('BTP_RESPONSE',r.request().resourceType(),r.status(),r.fromServiceWorker()))
   await p.goto(host,{waitUntil:'domcontentloaded',timeout:30000})
   await l('#pass').waitFor({timeout:12000})
   await original.close()
   console.log('BTP_COLD_OPEN',size[0])
   await p.reload({waitUntil:'domcontentloaded',timeout:30000})
  }else await p.reload()
  await fill('#pass',password)
  await click('#enter')
  await tab('field')
  assert((await l('body').innerText()).includes('Coffrage test QA'))
  await tab('space')
  assert((await l('body').innerText()).includes(exp.label))
  await check('RESTORED')
  await click('#lock')
  assert.equal(errors.length,0)
  assert.equal(external.length,0)
  console.log('BTP_WEB_OK',engine.name(),size.join('x'),dark,english,reduce)
 }catch(e){
  console.log('BTP_WEB_FAIL',engine.name(),size.join('x'),step,e.name,e.message.split('\n')[0].slice(0,110),errors)
  process.exitCode=1
 }finally{if(server?.listening)server.close();await browser.close()}
}
;(async()=>{
 for(let x of [[chromium,[320,640],false,false,true],[chromium,[412,915],true,true,false],[chromium,[844,390],false,true,true],[chromium,[1366,768],true,false,false],[webkit,[390,844],true,false,true],[webkit,[1024,768],false,true,false]])await test(...x)
})().catch(e=>{console.log('BTP_BROWSER_FAIL',e.name,e.message.slice(0,110));process.exitCode=1})