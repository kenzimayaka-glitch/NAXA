import {chromium} from 'playwright'
import {createRequire} from 'node:module'
import {writeFileSync} from 'node:fs'
import assert from 'node:assert/strict'
const require=createRequire(import.meta.url)
const browser=await chromium.launch()
const records=[]
try{
 const page=await browser.newPage({serviceWorkers:'block'})
 page.setDefaultTimeout(8000)
 await page.route('**/config.mjs',r=>r.fulfill({contentType:'text/javascript',body:"export const endpoint='https://fixture.invalid',key='test'"}))
 await page.route('https://fixture.invalid/**',r=>{
  const name=new URL(r.request().url()).pathname.split('/').pop()
  const json=name==='token'?{access_token:'test',user:{id:'demo'}}:name==='tv_catalog'?[{id:'1',name:'Studio',kind:'tv',url:'https://fixture.invalid/v',valid_until:'2099-01-01T00:00:00Z'},...['radio','replay'].map(kind=>({id:kind,name:kind,kind,url:'https://fixture.invalid/media',valid_until:'2099-01-01T00:00:00Z'}))]:[]
  return r.fulfill({json})
 })
 await page.goto('http://localhost:8111')
 await page.addScriptTag({path:require.resolve('axe-core/axe.min.js')})
 for(const [width,height] of [[360,780],[960,600]]){
  await page.setViewportSize({width,height})
  for(let lang=0;lang<3;lang++){
   await page.selectOption('select',{index:lang})
   async function scan(view){
    const info=await page.evaluate(async()=>{
     const result=await window.axe.run({runOnly:{type:'tag',values:['wcag2a','wcag2aa','wcag21a','wcag21aa']}})
     return {overflow:document.documentElement.scrollWidth>innerWidth,violations:result.violations.map(v=>[v.id,v.nodes.map(n=>n.target)]),manual:result.incomplete.map(i=>i.id)}
    })
    records.push({width,lang,view,...info})
    await page.screenshot({path:'audit-'+width+'-'+lang+'-'+view+'.png',fullPage:true})
   }
   await scan('login')
   await page.click('#signup');await scan('signup');await page.click('#back')
   await page.click('#recover');await scan('recovery');await page.click('#back')
   await page.fill('[type=email]','sample@example.org');await page.fill('[type=password]','fixture')
   await page.locator('form button').first().press('Enter')
   await page.locator('section button').first().waitFor()
   await scan('home')
   for(const [index,view] of [[1,'replay'],[2,'tv'],[3,'radio']]){
    await page.locator('nav button').nth(index).click()
    await page.locator('section button').first().waitFor()
    await scan(view)
   }
   await page.fill('[type=search]','missing-record')
   assert.equal(await page.locator('section button').count(),0)
   await scan('empty-search')
   await page.locator('nav button').first().click()
   await page.click('#guide');await page.locator('#planning h2').first().waitFor()
   await scan('guide');await page.click('#guide')
   await page.click('#play');await page.locator('#cup code, #cup input').first().waitFor()
   await scan('cup')
   const summary=page.locator('#quiz summary')
   await summary.focus()
   await summary.press('Enter')
   const field=page.locator('#quiz input')
   await field.waitFor()
   assert.ok(await field.getAttribute('aria-label'))
   await scan('quiz-lobby')
   await summary.press('Enter')
   assert.equal(await field.isVisible(),false)
   await page.locator('nav button').last().click()
  }
 }
 assert.equal(records.length,66)
 assert.deepEqual(records.filter(r=>r.overflow||r.violations.length),[])
}finally{
 console.log(JSON.stringify(records.filter(r=>r.overflow||r.violations.length).slice(0,6)))
 writeFileSync('axe.json',JSON.stringify(records,null,2))
 await browser.close()
}