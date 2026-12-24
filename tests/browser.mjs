import {chromium} from 'playwright'
import assert from 'node:assert/strict'
const browser=await chromium.launch()
try{
 const page=await browser.newPage({viewport:{width:360,height:780}})
 await page.goto('http://localhost:8111')
 await page.getByText('Connexion',{exact:true}).waitFor()
 await page.evaluate(()=>navigator.serviceWorker.ready.then(()=>true))
 for(const [i,label] of ['Connexion','Sign in','دخول'].entries()){
  await page.selectOption('select',{index:i})
  await page.getByText(label,{exact:true}).waitFor()
  assert.equal(await page.evaluate(()=>document.documentElement.dir),i===2?'rtl':'ltr')
  assert.ok(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth))
  await page.screenshot({path:'language-'+i+'.png'})
 }
 await page.context().setOffline(true)
 await page.reload()
 await page.getByText('Connexion',{exact:true}).waitFor({timeout:8000})
}finally{await browser.close()}