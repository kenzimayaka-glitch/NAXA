const {chromium,webkit}=require('playwright'),assert=require('node:assert/strict')
const host='http://localhost:8200/'
const password='Btp!Local-Test-7248'
let step='BOOT'
async function test(engine,size,dark,english,reduce) {
 const browser=await engine.launch({headless:true})
 const context=await browser.newContext({viewport:{width:size[0],height:size[1]},locale:english?'en-US':'fr-FR',colorScheme:dark?'dark':'light',reducedMotion:reduce?'reduce':'no-preference'})
 const p=await context.newPage()
 p.setDefaultTimeout(6500)
 const errors=[], external=[]
 p.on('pageerror',e=>errors.push(e.name))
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
  await tab('home')
  await check('POPULATED')
  if(size[0]===412||size[0]===1366)await p.screenshot({path:'BTP-'+size[0]+'.png',fullPage:true,animations:'disabled'})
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
  await context.setOffline(true)
  await p.reload()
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
 }finally{await browser.close()}
}
;(async()=>{
 for(let x of [[chromium,[320,640],false,false,true],[chromium,[412,915],true,true,false],[chromium,[844,390],false,true,true],[chromium,[1366,768],true,false,false],[webkit,[390,844],true,false,true],[webkit,[1024,768],false,true,false]])await test(...x)
})().catch(e=>{console.log('BTP_BROWSER_FAIL',e.name,e.message.slice(0,110));process.exitCode=1})