import {readFileSync} from 'node:fs'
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
create role gateway login password 'runner_only' noinherit;
grant anon,authenticated to gateway;
create or replace function auth.uid() returns uuid language sql stable as $$select (current_setting('request.jwt.claims',true)::jsonb->>'sub')::uuid$$;`)
execFileSync('bash',['-eu','-c',`export PGRST_JWT_SECRET=$(openssl rand -hex 32)
python3 -m venv /tmp/quiz-ci
/tmp/quiz-ci/bin/pip install -q PyJWT==2.10.1
/tmp/quiz-ci/bin/python - <<'PY'
import os,jwt,time
for i in (1,2,9):
 token=jwt.encode(dict(role="authenticated",sub=f"00000000-0000-4000-8000-00000000000{i}",exp=int(time.time())+1500),os.environ["PGRST_JWT_SECRET"],algorithm="HS256")
 open(f"/tmp/player{i}","w").write(token)
PY
docker run -d --name quiz-api --network host -e PGRST_JWT_SECRET -e PGRST_DB_URI=postgres://gateway:runner_only@127.0.0.1:5432/postgres -e PGRST_DB_ANON_ROLE=anon -e PGRST_SERVER_HOST=127.0.0.1 -e PGRST_SERVER_PORT=8931 postgrest/postgrest:v12.2.3
curl --retry 12 --retry-connrefused --retry-delay 2 -fsS http://127.0.0.1:8931/ >/dev/null || { docker logs quiz-api; exit 1; }
`],{stdio:'inherit'})
async function rpc(id,name,args){
 const token=readFileSync('/tmp/player'+id,'utf8')
 return fetch('http://127.0.0.1:8931/rpc/'+name,{method:'POST',headers:{Authorization:'Bearer '+token,'Content-Type':'application/json'},body:JSON.stringify(args)})
}
const direct=(id,p_command)=>rpc(id,'tv_direct',{p_room:room,p_command})
assert.equal((await direct(1,'open')).status,403)
assert.ok((await direct(9,'open')).ok)
assert.equal((await rpc(2,'tv_chat',{p_room:room,p_command:'queue'})).status,403)
const browser=await chromium.launch()
try{
 async function open(n){
  const page=await browser.newPage({serviceWorkers:'block'})
  page.setDefaultTimeout(13000)
  await page.goto('http://localhost:8111/')
  await page.exposeFunction('invoke',async args=>{
   const res=await rpc(n,'tv_chat',args)
   if(!res.ok)throw Error('chat '+res.status)
   return res.json()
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
 assert.equal((await direct(2,'stop')).status,403)
 assert.ok((await direct(9,'stop')).ok)
 db("delete from tv_internal.regisseur where account='"+account(9)+"'")
 assert.equal((await direct(9,'open')).status,403)
 await author.locator('#chat input').waitFor({state:'hidden'})
 assert.equal(db("select count(*) from tv_internal.messages"),'0')
}finally{
 await browser.close()
 execFileSync('docker',['rm','-f','quiz-api'])
 db("create or replace function auth.uid() returns uuid language sql stable as $$ select current_setting('app.viewer')::uuid $$;")
}