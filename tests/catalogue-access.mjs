import {chromium} from 'playwright'
import assert from 'node:assert/strict'
import {select,sameProgramme} from '../web/catalog.mjs'
const item={id:'test',name:'Programme',url:'https://media.invalid/studio',kind:'tv',valid_until:'2032-01-01T00:00:00Z',stage_open:false}
const now=Date.parse('2026-12-25T12:00:00Z')
const grant={id:item.id,minimum_age:18,free:true,revoked:false,valid_until:item.valid_until}
const limits={age_limit:18,adult_verified:true,unlocked_until:'2026-12-25T12:15:00Z',grants:[grant]}
assert.equal(select([item],'','',now,limits).length,1)
assert.equal(select([item],'','',Date.parse(limits.unlocked_until),limits).length,0)
for(const edge of [{age_limit:12},{adult_verified:false},{unlocked_until:null},{grants:[]},{grants:[grant,grant]}])
 assert.equal(select([item],'','',now,{...limits,...edge}).length,0)
for(const edge of [{id:'other'},{minimum_age:-1},{free:false},{revoked:true},{valid_until:'2025-01-01'}])
 assert.equal(select([item],'','',now,{...limits,grants:[{...grant,...edge}]}).length,0)
for(const edge of [{minimum_age:18},{free:false},{revoked:true},{stage_open:true},{kind:'radio'},{url:'https://media.invalid/other'}])
 assert.equal(sameProgramme(item,[{...item,...edge}],now),null)
assert.equal(sameProgramme(item,[item,item],now),null)
console.log('Catalogue: 19 cases confirmed')
const browser=await chromium.launch()
try{
 const page=await browser.newPage({serviceWorkers:'block'})
 page.setDefaultTimeout(7000)
 await page.route('**/web/config.mjs',route=>route.fulfill({contentType:'text/javascript',body:"export const endpoint='https://mock.invalid',key='test'"}))
 await page.addInitScript(({item})=>{
  const ordinary=window.fetch
  window.played=[];window.catalog=[item];window.waitOnNext=false
  HTMLMediaElement.prototype.play=async function(){window.played.push(this.src)}
  window.fetch=async(url,options)=>{
   if(!String(url).startsWith('https://mock.invalid/'))return ordinary(url,options)
   if(url.includes('auth/v1/token'))return Response.json({access_token:'mock',user:{id:'fixture'}})
   if(url.includes('auth/v1/user'))return Response.json({id:'fixture'})
   if(url.includes('tv_catalog')){
    if(window.waitOnNext){window.waitOnNext=false;return new Promise(r=>{window.release=()=>r(Response.json([item]))})}
    return Response.json(window.catalog)
   }
   return Response.json([])
  }
 },{item})
 await page.route('https://media.invalid/**',route=>route.abort())
 await page.goto('http://127.0.0.1:8123/web/')
 const login=async()=>{
  await page.locator('input[type=email]').fill('fixture@example.invalid')
  await page.locator('input[type=password]').fill('isolated-only')
  await page.locator('form button').first().click()
 }
 const programme=page.getByRole('button',{name:item.name,exact:true})
 await login();await programme.waitFor()
 await page.evaluate(()=>{window.waitOnNext=true})
 await programme.click()
 await page.waitForFunction(()=>typeof window.release==='function')
 await page.getByRole('button',{name:'Déconnexion'}).click()
 await page.evaluate(async()=>{window.release();await new Promise(r=>setTimeout(r,50))})
 assert.deepEqual(await page.evaluate(()=>window.played),[])
 await login();await programme.waitFor()
 await page.evaluate(()=>{window.catalog=[]})
 await programme.click()
 await page.getByText('Accès non confirmé').waitFor()
 assert.equal(await programme.count(),0)
 assert.deepEqual(await page.evaluate(()=>window.played),[])
 console.log('Catalogue: stale account and withdrawn programme blocked before playback')
}finally{await browser.close()}
