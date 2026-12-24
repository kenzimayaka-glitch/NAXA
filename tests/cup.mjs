import {chromium} from 'playwright'
import {execFileSync} from 'node:child_process'
import assert from 'node:assert/strict'
const db=(sql,args=[])=>execFileSync('psql',['-XAtq','-v','ON_ERROR_STOP=1',...args],{input:sql,encoding:'utf8'}).trim()
db("create role anon; create role authenticated;create role service_role;create schema auth;create schema tv_internal;create table auth.users(id uuid primary key);create function auth.uid() returns uuid language sql as $$select current_setting('app.viewer')::uuid$$;insert into auth.users select ('00000000-0000-4000-8000-00000000000'||i)::uuid from generate_series(1,3)i;\n\\i supabase/migrations/20261225000700_tv_play.sql\n")
const browser=await chromium.launch()
try{
 async function client(id){
  const page=await browser.newPage({viewport:{width:390,height:800},serviceWorkers:'block'})
  page.setDefaultTimeout(16000)
  await page.route('**/config.mjs',r=>r.fulfill({contentType:'text/javascript',body:"export const endpoint='https://fixture.invalid',key='test'"}))
  await page.route('https://fixture.invalid/**',r=>{
   const p=new URL(r.request().url()).pathname.split('/').pop()
   if(p==='token')return r.fulfill({json:{access_token:'fixture',user:{id}}})
   if(p!=='tv_play')return r.fulfill({json:[]})
   const body=r.request().postData()
   const value=db("set role authenticated; set app.viewer=:'viewer'; with args as (select :'body'::jsonb as v) select tv_play(v->>'p_action',(v->>'p_cup')::uuid,(v->>'p_game')::uuid,v->'p_data') from args;",['-v','viewer=00000000-0000-4000-8000-00000000000'+id,'-v','body='+body])
   return r.fulfill({json:JSON.parse(value)})
  })
  await page.goto('http://localhost:8111')
  await page.fill('[type=email]','fixture@example.org')
  await page.fill('[type=password]','test')
  await page.locator('form button').first().click()
  await page.click('#play')
  return page
 }
 const [a,b,ref]=await Promise.all([1,2,3].map(client))
 const press=(p,label)=>p.getByRole('button',{name:label,exact:true}).click()
 await ref.fill('#cup input:first-of-type','Tournoi de test')
 await press(ref,'Créer')
 const id=await ref.locator('#cup code').innerText()
 for(const [p,nick] of [[a,'Alice'],[b,'Boris']]){
  await p.getByPlaceholder('Code privé').fill(id)
  await p.getByPlaceholder('Pseudonyme').fill(nick)
  await press(p,'Rejoindre')
  await press(p,'Confirmer ma présence')
 }
 await press(ref,'Démarrer')
 for(const [p,cell] of [[a,1],[b,4],[a,2],[b,5],[a,3]])await press(p,'Case '+cell+' .')
 await press(a,'Confirmer')
 await press(b,'Confirmer')
 await press(ref,'Publier le palmarès')
 await ref.getByText(/Tournoi de test · Palmarès/).waitFor()
 assert.match(await ref.locator('#cup li').first().innerText(),/Alice.*3 pts/)
 await ref.screenshot({path:'palmares.png',fullPage:true})
}finally{await browser.close()}