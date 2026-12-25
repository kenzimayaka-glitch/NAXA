import {createClient} from '@supabase/supabase-js'
import {randomUUID} from 'node:crypto'
const origin='http://127.0.0.1:3100',url=process.env.NEXT_PUBLIC_SUPABASE_URL
function verify(ok,msg){if(!ok)throw Error(msg);console.log('PASS',msg)}
verify(url==='http://127.0.0.1:54321','isolated runtime')
const db=createClient(url,process.env.SUPABASE_SECRET_KEY,{auth:{autoRefreshToken:false,persistSession:false}})
const users=[]
for (const username of ['alpha','beta','inactive']){
  const password=randomUUID()+'Az!'
  const {data,error}=await db.auth.admin.createUser({email:username+'@example.com',password,email_confirm:true,user_metadata:{naxa_signup_completed:true}})
  verify(!error&&data.user,'create synthetic user '+username)
  const id=data.user.id
  const result=await db.from('profiles').insert({id,username,role:'client',actif:username!=='inactive'})
  verify(!result.error,'fixture '+username)
  users.push({username,password,id})
}
const login=(user,espace,remember=false)=>fetch(origin+'/api/auth/login',{method:'POST',body:JSON.stringify({username:user.username,password:user.password,remember,espace}),headers:{'Content-Type':'application/json'}})
const who=cookie=>fetch(origin+'/api/who',{headers:{cookie}})
verify((await who('')).status===401,'anonymous session refused')
verify((await login(users[2],'client')).status===403,'suspended profile refused')
verify((await login(users[0],'pharmacie')).status===403,'client cannot enter pharmacy')
for(const [i,user] of users.slice(0,2).entries()){
  const r=await login(user,'client',!!i)
  verify(r.ok&&(await r.json()).espace==='client','login '+i+' status '+r.status)
  const tokens=r.headers.getSetCookie().filter(v=>v.includes('auth-token'))
  verify(tokens.length>0 && tokens.some(t=>/max-age=\d+/i.test(t))===!!i,'cookie duration '+i)
  const cookie=tokens.map(t=>t.split(';')[0]).join('; ')
  const me=await (await who(cookie)).json()
  verify(me.own&&me.id===user.id,'session accepted with exact RLS owner '+i)
}