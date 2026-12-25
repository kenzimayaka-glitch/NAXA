import {chromium} from 'playwright'
import {execFileSync} from 'node:child_process'
import assert from 'node:assert/strict'
const db=(sql,args=[])=>execFileSync('psql',['-XAtq','-v','ON_ERROR_STOP=1',...args],{input:sql,encoding:'utf8'}).trim()
db("\\i tests/stage.sql\n")
const room=db("select id from tv_catalog where valid_until>now() and worldwide_family_free and kind='tv' order by valid_until limit 1")
const account=n=>'00000000-0000-4000-8000-00000000000'+n
db(`insert into tv_internal.licenses(programme,source_url,kind,reference,proof_sha256,reviewed_by,begins,expires,family_worldwide)
select id,url,kind,rights_reference,repeat('f',64),'${account(9)}',valid_from,valid_until,true from tv_catalog where id='${room}';
update tv_catalog set published=true where id='${room}';
set role authenticated;set app.viewer='${account(9)}';select tv_direct('${room}','open');`)
const browser=await chromium.launch()
try{
 async function open(n){
  const page=await browser.newPage({serviceWorkers:'block'})
  page.setDefaultTimeout(13000)
  await page.goto('http://localhost:8111/')
  await page.exposeFunction('invoke',args=>{
   const value=db("set role authenticated;set app.viewer=:'id';with data as (select :'args'::jsonb v) select tv_chat((v->>'p_room')::uuid,v->>'p_command',(v->>'p_message')::uuid,v->>'p_body') from data;",['-v','id='+account(n),'-v','args='+JSON.stringify(args)])
   return JSON.parse(value)
  })
  await page.evaluate(async ([room,operator])=>{
   const {chat}=await import('/chat.mjs')
   document.querySelector('main').hidden=false
   chat(document.querySelector('#chat'),room,(_,args)=>window.invoke(args),0,operator)
  },[room,n===9])
  return page
 }
 const [author,viewer,operator]=await Promise.all([1,2,9].map(open))
 await viewer.locator('#chat input').waitFor()
 await author.locator('#chat input').fill('Bienvenue')
 const click=(p,name)=>p.getByRole('button',{name,exact:true}).click()
 await click(author,'Envoyer')
 await author.getByText('En attente',{exact:false}).waitFor()
 await operator.getByText('Bienvenue').waitFor()
 assert.deepEqual(await viewer.evaluate(room=>invoke({p_room:room,p_command:'list'}),room),[])
 await click(operator,'Approuver')
 await viewer.getByText('Bienvenue').waitFor()
 await click(viewer,'Signaler')
 await operator.getByText('Signalé',{exact:false}).waitFor()
 await click(operator,'Masquer')
 await viewer.getByText('Bienvenue').waitFor({state:'detached'})
 db(`set role authenticated;set app.viewer='${account(9)}';select tv_direct('${room}','stop');`)
 await author.locator('#chat input').waitFor({state:'hidden'})
 assert.equal(db("select count(*) from tv_internal.messages"),'0')
}finally{await browser.close()}