import {chromium} from 'playwright'
import assert from 'node:assert/strict'

// Synthetic identities only. Stop every media request before any network access.
const browser=await chromium.launch()
try{
 for(const [lang,retry,removed] of [
  [0,'Revérifier mes accès','Programme indisponible'],
  [1,'Check access again','Programme unavailable'],
  [2,'إعادة التحقق من الوصول','البرنامج غير متاح']
 ]){
  const page=await browser.newPage({serviceWorkers:'block',viewport:{width:360,height:780}})
  page.setDefaultTimeout(7000)
  const errors=[]
  page.on('pageerror',error=>errors.push(error.message))
  await page.route('**/web/config.mjs',r=>r.fulfill({contentType:'text/javascript',body:"export const endpoint='https://mock.invalid',key='local'"}))
  await page.route('https://media.invalid/**',r=>r.abort())
  await page.addInitScript(()=>{
   const item={id:'c',name:'Direct',kind:'tv',stage_open:false,url:'https://media.invalid/synthetic',valid_until:'2099-01-01T00:00:00Z'}
   const grant={id:item.id,free:true,revoked:false,minimum_age:18,valid_until:item.valid_until}
   const limits={age_limit:18,adult_verified:true,unlocked_until:item.valid_until,grants:[grant]}
   const profile={id:'viewer',app_metadata:{tv_policy:limits}}
   const slot={id:'s',channel:'c',title:'Programme masqué',starts_at:'2039-06-25T08:00:00Z',ends_at:'2039-06-25T09:00:00Z'}
   const original=window.fetch
   const every=window.setInterval.bind(window)
   window.setInterval=(fn,ms,...args)=>{
    if(ms===15000){window.poll=fn;return 0}
    return every(fn,ms,...args)
   }
   window.mode='normal'
   window.played=0
   window.checks=0
   HTMLMediaElement.prototype.play=async()=>{window.played++}
   window.fetch=async(url,options)=>{
    if(!String(url).startsWith('https://mock.invalid/'))return original(url,options)
    if(url.includes('auth/v1/token'))return Response.json({access_token:'local-only',user:profile})
    if(url.includes('auth/v1/user')){
     window.checks++
     if(options.cache!=='no-store'||options.headers.Authorization!=='Bearer local-only')throw Error()
     if(window.mode==='offline')throw Error('offline')
     if(window.mode==='wrong')return Response.json({...profile,id:'another'})
     if(window.mode==='missing')return Response.json({id:'viewer',app_metadata:{}})
     if(window.mode==='child')return Response.json({id:'viewer',app_metadata:{tv_policy:{...limits,age_limit:12}}})
     return Response.json(profile)
    }
    if(url.includes('tv_catalog'))return Response.json([item])
    if(url.includes('tv_schedule'))return Response.json([slot])
    if(url.includes('tv_agenda'))return Response.json([{event:'s',title:slot.title,starts_at:slot.starts_at,kind:'reminder',status:'scheduled'}])
    return Response.json([])
   }
  })
  await page.goto('http://127.0.0.1:8123/web/')
  await page.selectOption('select',{index:lang})
  await page.fill('input[type=email]','viewer@example.invalid')
  await page.fill('input[type=password]','isolated-only')
  await page.locator('form button').first().click()
  const channel=page.getByRole('button',{name:'Direct',exact:true})
  const mode=value=>page.evaluate(v=>{window.mode=v},value)
  await channel.waitFor()
  assert.equal(await page.evaluate(()=>document.documentElement.dir),lang===2?'rtl':'ltr')
  for(const value of ['wrong','missing','offline']){
   await mode(value)
   await channel.click()
   const check=page.getByRole('button',{name:retry,exact:true})
   await check.waitFor()
   assert.equal(await channel.count(),0)
   assert.equal(await page.evaluate(()=>window.played),0)
   await mode('normal')
   await check.click()
   await channel.waitFor()
  }
  await channel.click()
  await page.waitForFunction(()=>window.played===1)
  await page.locator('#guide').click()
  await page.locator('#planning h3').filter({hasText:'Programme masqué'}).waitFor()
  await mode('child')
  await page.evaluate(()=>window.poll())
  await page.getByText(removed,{exact:false}).waitFor()
  assert.equal(await page.locator('video').getAttribute('src'),null)
  assert.equal(await channel.count(),0)
  assert.equal(await page.getByText('Programme masqué',{exact:false}).count(),0)
  assert.equal(await page.evaluate(()=>window.played),1)
  assert.equal(await page.evaluate(()=>window.checks),8)
  assert.deepEqual(errors,[])
  console.log('PASS profile, outage, retry, withdrawal while playing, agenda',lang)
  await page.close()
 }
}finally{await browser.close()}
