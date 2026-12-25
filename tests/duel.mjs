import {chromium} from 'playwright'
import {execFileSync} from 'node:child_process'
import assert from 'node:assert/strict'
const db=(sql,args=[])=>execFileSync('psql',['-XAtq','-v','ON_ERROR_STOP=1',...args],{input:sql,encoding:'utf8'}).trim()
import {readFileSync} from 'node:fs'
const browser=await chromium.launch()
try{
 async function client(id){
  const page=await browser.newPage({viewport:{width:390,height:800},serviceWorkers:'block'})
  page.setDefaultTimeout(30000)
  await page.route('**/config.mjs',r=>r.fulfill({contentType:'text/javascript',body:"export const endpoint='https://fixture.invalid',key='test'"}))
  const token=readFileSync('/tmp/player'+id,'utf8')
  await page.route('https://fixture.invalid/**',async r=>{
   const p=new URL(r.request().url()).pathname.split('/').pop()
   if(p==='token')return r.fulfill({json:{access_token:'fixture',user:{id}}})
   if(p!=='tv_quiz')return r.fulfill({json:[]})
   const body=r.request().postData()
   const response=await fetch('http://127.0.0.1:8931/rpc/tv_quiz',{method:'POST',body,headers:{Authorization:'Bearer '+token,'Content-Type':'application/json'}})
   return r.fulfill({status:response.status,json:await response.json()})
  })
  await page.goto('http://localhost:8111')
  await page.fill('[type=email]','fixture@example.org')
  await page.fill('[type=password]','test')
  await page.locator('form button').first().click()
  await page.click('#play')
  return page
 }
 const [a,b]=await Promise.all([client(1),client(2)])
 for(const page of [a,b])await page.click('#quiz summary')
 await a.getByText('Afrique et Cameroun',{exact:true}).click()
 const code=await a.locator('#quiz code').innerText()
 await b.getByPlaceholder('Code du duel').fill(code)
 await b.getByText('Rejoindre le duel',{exact:true}).click()
 const start=Date.now()
 for(let n=1;n<=5;n++){
  for(const page of [a,b]){
   await page.locator('#quiz h3').filter({hasText:n+'/5 ·'}).waitFor()
   assert.equal(await page.locator('#quiz article').count(),0)
  }
  assert.equal(await a.locator('#quiz h3').innerText(),await b.locator('#quiz h3').innerText())
  await Promise.all([a,b].map(async(page,index)=>{
   await page.locator('#quiz button').nth(index).click()
   await page.getByText('Réponse enregistrée',{exact:true}).waitFor()
   assert.equal(await page.locator('#quiz button:disabled').count(),3)
  }))
 }
 assert.equal(db('select count(*) from tv_internal.quiz_answers'),'10')
 for(const page of [a,b]){
  await page.getByText(/Votre score ·/).waitFor()
  assert.equal(await page.locator('#quiz article').count(),5)
 }
 assert.ok(Date.now()-start>=99000)
 const scores=await Promise.all([a,b].map(p=>p.locator('#quiz p').first().innerText()))
 assert.deepEqual(scores[0].match(/[0-5]/g),scores[1].match(/[0-5]/g).reverse())
 assert.notEqual(await a.locator('#quiz article').first().innerText(),await b.locator('#quiz article').first().innerText())
}finally{await browser.close()}