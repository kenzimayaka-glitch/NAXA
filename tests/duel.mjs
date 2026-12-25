import {chromium} from 'playwright'
import {execFileSync} from 'node:child_process'
import assert from 'node:assert/strict'
const db=(sql,args=[])=>execFileSync('psql',['-XAtq','-v','ON_ERROR_STOP=1',...args],{input:sql,encoding:'utf8'}).trim()
db("create role anon; create role authenticated;create role service_role;create schema auth;create schema tv_internal;create table auth.users(id uuid primary key);create function auth.uid() returns uuid language sql as $$select current_setting('app.viewer')::uuid$$;insert into auth.users select ('00000000-0000-4000-8000-00000000000'||i)::uuid from generate_series(1,3)i;\n\\i supabase/migrations/20261225001000_tv_quiz.sql\n")
const browser=await chromium.launch()
try{
 async function client(id){
  const page=await browser.newPage({viewport:{width:390,height:800},serviceWorkers:'block'})
  page.setDefaultTimeout(16000)
  await page.route('**/config.mjs',r=>r.fulfill({contentType:'text/javascript',body:"export const endpoint='https://fixture.invalid',key='test'"}))
  await page.route('https://fixture.invalid/**',r=>{
   const p=new URL(r.request().url()).pathname.split('/').pop()
   if(p==='token')return r.fulfill({json:{access_token:'fixture',user:{id}}})
   if(p!=='tv_quiz')return r.fulfill({json:[]})
   const body=r.request().postData()
   const value=db("set role authenticated; set app.viewer=:'viewer'; with args as (select :'body'::jsonb as v) select tv_quiz(v->>'p_action',coalesce((v->>'p_game')::int,6),(v->>'p_room')::uuid,(v->>'p_round')::int,(v->>'p_pick')::int) from args;",['-v','viewer=00000000-0000-4000-8000-00000000000'+id,'-v','body='+body])
   return r.fulfill({json:JSON.parse(value)})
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
 for(const page of [a,b])await page.locator('#quiz h3').waitFor()
 assert.equal(await a.locator('#quiz h3').innerText(),await b.locator('#quiz h3').innerText())
 await Promise.all([a,b].map(async page=>{
  await page.locator('#quiz button').first().click()
  await page.getByText('Réponse enregistrée',{exact:true}).waitFor()
  assert.equal(await page.locator('#quiz button:disabled').count(),3)
 }))
 assert.equal(db('select count(*) from tv_internal.quiz_answers'),'2')
 db("update tv_internal.quiz_rooms set started=clock_timestamp()-interval '101 seconds'")
 for(const page of [a,b])await page.getByText(/Votre score · (0 \/ 0|1 \/ 1)/).waitFor()
}finally{await browser.close()}